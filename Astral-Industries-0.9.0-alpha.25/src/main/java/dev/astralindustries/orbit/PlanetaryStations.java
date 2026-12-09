package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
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

    static final Codec<PlanetaryStations> CODEC = Codec.unboundedMap(SurveyTarget.CODEC, Station.CODEC)
            .xmap(PlanetaryStations::new, data -> data.stations);
    private static final SavedDataType<PlanetaryStations> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_stations"),
            () -> new PlanetaryStations(Map.of()), CODEC);

    private final Map<SurveyTarget, Station> stations = new EnumMap<>(SurveyTarget.class);

    private PlanetaryStations(Map<SurveyTarget, Station> stations) { this.stations.putAll(stations); }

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

    public boolean commissioned(FlightSite orbit) {
        Station station = stations.get(SurveyTarget.at(orbit.surface()));
        return station != null && station.commissioned();
    }

    public boolean inTransit(FlightSite orbit) {
        Station station = stations.get(SurveyTarget.at(orbit.surface()));
        return station != null && !station.commissioned();
    }

    boolean reserved(SurveyTarget target) { return stations.containsKey(target); }

    boolean dispatch(SurveyTarget target, UUID sender, long arrival) {
        if (reserved(target)) return false;
        stations.put(target, new Station(sender, arrival, false, 0));
        setDirty();
        return true;
    }

    boolean finishDelivery(SurveyTarget target, long now, ServerLevel level) {
        Station station = stations.get(target);
        if (station == null || station.commissioned() || station.arrival() > now || FlightSite.at(level) != target.site().orbit()
                || OrbitalStation.preparePlanetary(level) == null) return false;
        stations.put(target, station.commissionedStation());
        setDirty();
        ServerPlayer sender = level.getServer().getPlayerList().getPlayer(station.sender());
        if (sender != null) sender.sendSystemMessage(Component.translatable("message.astral_industries.planetary_station_online", target.label()));
        return true;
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
        Station station = stations.get(target);
        return station != null && station.sender().equals(player);
    }

    ModuleResult installModule(ServerLevel level, UUID installer, StationModule module) {
        var orbit = FlightSite.at(level);
        var target = orbit == null ? null : SurveyTarget.at(orbit.surface());
        var station = target == null ? null : stations.get(target);
        if (station == null) return ModuleResult.NO_STATION;
        var gate = moduleGate(station.sender(), station.commissioned(), station.modules(), installer, module);
        if (gate != null) return gate;
        if (!module.build(level)) return ModuleResult.BLOCKED;
        stations.put(target, station.with(module));
        setDirty();
        return ModuleResult.SUCCESS;
    }

    @SubscribeEvent
    public static void completeDeliveries(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long now = OrbitalLogistics.clock(overworld);
        if (now % 20 != 0) return;
        var data = get(overworld);
        for (SurveyTarget target : SurveyTarget.values()) {
            Station station = data.stations.get(target);
            if (station == null || station.commissioned() || station.arrival() > now) continue;
            var level = event.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, target.site().orbit().dimension()));
            if (level != null && !data.finishDelivery(target, now, level) && now % 200 == 0) {
                ServerPlayer sender = event.getServer().getPlayerList().getPlayer(station.sender());
                if (sender != null) sender.sendOverlayMessage(Component.translatable(
                        "message.astral_industries.planetary_station_blocked", target.label()));
            }
        }
    }
}
