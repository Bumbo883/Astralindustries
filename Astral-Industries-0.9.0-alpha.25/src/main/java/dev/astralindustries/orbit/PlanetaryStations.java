package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetaryStations extends SavedData {
    private record Station(UUID sender, long arrival, boolean commissioned, int modules) {
        static final Codec<Station> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("sender").forGetter(Station::sender),
                Codec.LONG.fieldOf("arrival").forGetter(Station::arrival),
                Codec.BOOL.fieldOf("commissioned").forGetter(Station::commissioned),
                Codec.intRange(0, 7).fieldOf("modules").forGetter(Station::modules)
        ).apply(instance, Station::new));

        Station commissionedStation() { return new Station(sender, arrival, true, modules); }
        Station with(StationModule module) { return new Station(sender, arrival, true, modules | module.mask()); }
    }

    /** A03 inc. 4: station identity is (target, owner); owner null is the legacy shared station. */
    record StationKey(SurveyTarget target, UUID owner) {
        static final Codec<StationKey> CODEC = Codec.STRING.xmap(StationKey::parse, StationKey::format);

        static StationKey parse(String text) {
            int split = text.indexOf(':');
            String name = split < 0 ? text : text.substring(0, split);
            for (var target : SurveyTarget.values()) {
                if (target.getSerializedName().equals(name)) {
                    return new StationKey(target, split < 0 ? null : UUID.fromString(text.substring(split + 1)));
                }
            }
            throw new IllegalArgumentException("Unknown station key: " + text);
        }

        static String format(StationKey key) {
            return key.owner == null ? key.target.getSerializedName()
                    : key.target.getSerializedName() + ":" + key.owner;
        }

        static StationKey legacy(SurveyTarget target) { return new StationKey(target, null); }
        static StationKey own(SurveyTarget target, UUID owner) { return new StationKey(target, owner); }
    }

    static final Codec<PlanetaryStations> CODEC = Codec.unboundedMap(StationKey.CODEC, Station.CODEC)
            .xmap(PlanetaryStations::new, data -> data.stations);
    private static final SavedDataType<PlanetaryStations> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_stations"),
            () -> new PlanetaryStations(Map.of()), CODEC);

    private final Map<StationKey, Station> stations = new LinkedHashMap<>();

    private PlanetaryStations(Map<StationKey, Station> stations) { this.stations.putAll(stations); }

    public static PlanetaryStations get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static String visitKey(FlightSite surface) { return "astral_visited_" + surface.dimension().getPath(); }

    public static void recordLanding(ServerPlayer pilot, FlightSite site) {
        if (SurveyTarget.at(site) == null) return;
        var data = pilot.getPersistentData();
        var saved = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        saved.putBoolean(visitKey(site), true);
        data.put(Player.PERSISTED_NBT_TAG, saved);
    }

    static boolean hasVisited(Player owner, SurveyTarget target) {
        var saved = owner.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        return saved.getBooleanOr(visitKey(target.site()), false);
    }

    private Station stationFor(SurveyTarget target, UUID owner) {
        Station own = stations.get(StationKey.own(target, owner));
        return own != null ? own : stations.get(StationKey.legacy(target));
    }

    public boolean commissioned(FlightSite orbit, UUID player) {
        var target = SurveyTarget.at(orbit.surface());
        Station own = target == null ? null : stations.get(StationKey.own(target, player));
        if (own != null && own.commissioned()) return true;
        Station legacy = target == null ? null : stations.get(StationKey.legacy(target));
        return legacy != null && legacy.commissioned();
    }

    public boolean inTransit(FlightSite orbit, UUID player) {
        var target = SurveyTarget.at(orbit.surface());
        if (target == null) return false;
        Station own = stations.get(StationKey.own(target, player));
        if (own != null) return !own.commissioned();
        Station legacy = stations.get(StationKey.legacy(target));
        return legacy != null && !legacy.commissioned() && legacy.sender().equals(player);
    }

    boolean reserved(SurveyTarget target, UUID owner) {
        if (stations.containsKey(StationKey.own(target, owner))) return true;
        Station legacy = stations.get(StationKey.legacy(target));
        return legacy != null && legacy.sender().equals(owner);
    }

    boolean dispatch(SurveyTarget target, UUID sender, long arrival) {
        if (target.site().orbit() == null || reserved(target, sender)) return false;
        var key = stations.containsKey(StationKey.legacy(target)) ? StationKey.own(target, sender) : StationKey.legacy(target);
        stations.put(key, new Station(sender, arrival, false, 0));
        setDirty();
        return true;
    }

    boolean finishDelivery(StationKey key, long now, ServerLevel level) {
        Station station = stations.get(key);
        if (station == null || station.commissioned() || station.arrival() > now
                || FlightSite.at(level) != key.target().site().orbit()
                || OrbitalStation.preparePlanetary(level, layoutFor(key, level)) == null) return false;
        stations.put(key, station.commissionedStation());
        setDirty();
        ServerPlayer sender = level.getServer().getPlayerList().getPlayer(station.sender());
        if (sender != null) sender.sendSystemMessage(Component.translatable("message.astral_industries.planetary_station_online", key.target().label()));
        return true;
    }

    OrbitalStation.Layout layoutFor(StationKey key, ServerLevel level) {
        return key.owner() == null ? OrbitalStation.DEFAULT : EarthStationRegistry.get(level).layoutOf(key.owner());
    }

    /** Arrival layout for a player: own slot once their station is commissioned, otherwise the legacy shared dock. */
    public OrbitalStation.Layout layoutFor(ServerLevel level, UUID player, SurveyTarget target) {
        Station own = stations.get(StationKey.own(target, player));
        if (own != null && own.commissioned()) return EarthStationRegistry.get(level).layoutOf(player);
        return OrbitalStation.DEFAULT;
    }

    enum ModuleResult { NO_STATION, NOT_OWNER, INSTALLED, BLOCKED, SUCCESS }

    /** TA-07/A03: only the player who dispatched the station kit may expand it. Null means building may proceed. */
    static ModuleResult moduleGate(UUID sender, boolean commissioned, int modules, UUID installer, StationModule module) {
        if (!commissioned) return ModuleResult.NO_STATION;
        if (!sender.equals(installer)) return ModuleResult.NOT_OWNER;
        if ((modules & module.mask()) != 0) return ModuleResult.INSTALLED;
        return null;
    }

    boolean ownsStation(UUID player, SurveyTarget target) {
        Station station = stationFor(target, player);
        return station != null && station.sender().equals(player);
    }

    ModuleResult installModule(ServerLevel level, UUID installer, StationModule module, BlockPos mountPos, Direction mountAxis) {
        var orbit = FlightSite.at(level);
        var target = orbit == null ? null : SurveyTarget.at(orbit.surface());
        if (target == null) return ModuleResult.NO_STATION;
        var key = stations.containsKey(StationKey.own(target, installer))
                ? StationKey.own(target, installer) : StationKey.legacy(target);
        var station = stations.get(key);
        if (station == null) return ModuleResult.NO_STATION;
        var gate = moduleGate(station.sender(), station.commissioned(), station.modules(), installer, module);
        if (gate != null) return gate;
        var layout = layoutFor(key, level);
        boolean built = module.isMount(mountPos, layout)
                ? module.build(level, layout)
                : module.build(level, layout, mountPos, mountAxis);
        if (!built) return ModuleResult.BLOCKED;
        stations.put(key, station.with(module));
        setDirty();
        return ModuleResult.SUCCESS;
    }

    @SubscribeEvent
    public static void completeDeliveries(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long now = OrbitalLogistics.clock(overworld);
        if (now % 20 != 0) return;
        var data = get(overworld);
        for (var entry : List.copyOf(data.stations.entrySet())) {
            Station station = entry.getValue();
            if (station.commissioned() || station.arrival() > now) continue;
            var key = entry.getKey();
            var level = event.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, key.target().site().orbit().dimension()));
            if (level != null && !data.finishDelivery(key, now, level) && now % 200 == 0) {
                ServerPlayer sender = event.getServer().getPlayerList().getPlayer(station.sender());
                if (sender != null) sender.sendOverlayMessage(Component.translatable(
                        "message.astral_industries.planetary_station_blocked", key.target().label()));
            }
        }
    }
}
