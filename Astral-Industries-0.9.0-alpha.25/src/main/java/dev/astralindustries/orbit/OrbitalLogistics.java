package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

@net.neoforged.fml.common.EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class OrbitalLogistics extends SavedData {
    public enum Payload implements StringRepresentable {
        HABITAT("habitat"), COMMUNICATIONS("communications"), SURVEY("survey"), SOLAR("solar"), SURVEY_TIER_2("survey_tier_2"), SURVEY_TIER_3("survey_tier_3");

        private static final Codec<Payload> CODEC = StringRepresentable.fromEnum(Payload::values);
        private final String name;

        Payload(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }

        public static Payload of(ItemStack stack) {
            if (stack.is(AstralContent.STATION_EXPANSION_KIT.get())) return HABITAT;
            if (stack.is(AstralContent.COMMUNICATION_SATELLITE.get())) return COMMUNICATIONS;
            if (stack.is(AstralContent.SURVEY_SATELLITE.get())) return SURVEY;
            if (stack.is(AstralContent.SURVEY_SATELLITE_TIER_2.get())) return SURVEY_TIER_2;
            if (stack.is(AstralContent.SURVEY_SATELLITE_TIER_3.get())) return SURVEY_TIER_3;
            if (stack.is(AstralContent.SOLAR_COLLECTOR.get())) return SOLAR;
            return null;
        }
    }

    public static final int FUEL = 12;
    public static final int MAX_SATELLITES = 4;
    private static final int TRANSIT_TICKS = 240;
    private static final int FE_PER_COLLECTOR = 2;
    private static final int MAX_FLIGHTS = 1 + MAX_SATELLITES * 5;

    private record Shipment(Payload payload, long arrival) {
        private static final Codec<Shipment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Payload.CODEC.fieldOf("payload").forGetter(Shipment::payload),
                Codec.LONG.fieldOf("arrival").forGetter(Shipment::arrival)
        ).apply(instance, Shipment::new));
    }

    private record State(Map<UUID, Shipment> shipments, Map<Payload, Integer> satellites, boolean habitat) {
        private static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Shipment.CODEC).fieldOf("shipments").forGetter(State::shipments),
                Codec.unboundedMap(Payload.CODEC, Codec.intRange(0, MAX_SATELLITES)).fieldOf("satellites")
                        .forGetter(State::satellites),
                Codec.BOOL.fieldOf("habitat").forGetter(State::habitat)
        ).apply(instance, State::new));
    }

    static final Codec<OrbitalLogistics> CODEC = State.CODEC.xmap(OrbitalLogistics::new,
            data -> new State(data.shipments, data.satellites, data.habitat));
    private static final SavedDataType<OrbitalLogistics> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "orbital_logistics"), OrbitalLogistics::new, CODEC);

    private final Map<UUID, Shipment> shipments;
    private final Map<Payload, Integer> satellites = new EnumMap<>(Payload.class);
    private boolean habitat;

    OrbitalLogistics() { this(new State(Map.of(), Map.of(), false)); }

    private OrbitalLogistics(State state) {
        shipments = new HashMap<>(state.shipments());
        satellites.putAll(state.satellites());
        habitat = state.habitat();
    }

    public static OrbitalLogistics get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static long clock(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    boolean dispatch(UUID sender, Payload payload, long now) {
        update(now);
        if (shipments.containsKey(sender) || !hasSlot(payload)) return false;
        long arrival = now + TRANSIT_TICKS - 25L * count(Payload.COMMUNICATIONS);
        shipments.put(sender, new Shipment(payload, arrival));
        setDirty();
        return true;
    }

    boolean hasSlot(Payload payload) {
        int reserved = count(payload);
        for (Shipment shipment : shipments.values()) {
            if (shipment.payload() == payload) reserved++;
        }
        int limit = payload == Payload.HABITAT ? 1 : MAX_SATELLITES;
        return reserved < limit && shipments.size() < MAX_FLIGHTS;
    }

    public void update(long now) {
        var pending = shipments.values().iterator();
        while (pending.hasNext()) {
            Shipment shipment = pending.next();
            if (shipment.payload() == Payload.HABITAT || shipment.arrival() > now) continue;
            satellites.merge(shipment.payload(), 1, (current, one) -> Math.min(MAX_SATELLITES, current + one));
            pending.remove();
            setDirty();
        }
    }

    public boolean foundationInTransit() {
        return shipments.values().stream().anyMatch(s -> s.payload() == Payload.HABITAT);
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void establishFoundation(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        ServerLevel earth = event.getServer().overworld();
        long now = clock(earth);
        if (now % 20 != 0) return;
        var data = get(earth);
        for (var entry : data.shipments.entrySet()) {
            if (entry.getValue().payload() != Payload.HABITAT || entry.getValue().arrival() > now) continue;
            var orbit = event.getServer().getLevel(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.DIMENSION, dev.astralindustries.rocket.FlightSite.STATION.dimension()));
            if (orbit == null || OrbitalStation.exists(orbit, OrbitalStation.DEFAULT)) return;
            if (OrbitalStation.prepare(orbit) != null) {
                EarthStationRegistry.get(earth).adopt(entry.getKey());
                var player = event.getServer().getPlayerList().getPlayer(entry.getKey());
                if (player != null) player.sendSystemMessage(Component.translatable("message.astral_industries.earth_station_online"));
            }
            break;
        }
    }

    public int count(Payload payload) {
        return payload == Payload.HABITAT ? (habitat ? 1 : 0) : satellites.getOrDefault(payload, 0);
    }

    public int oilSurveyTier() {
        if (count(Payload.SURVEY_TIER_3) > 0) return 3;
        if (count(Payload.SURVEY_TIER_2) > 0) return 2;
        return count(Payload.SURVEY) > 0 ? 1 : 0;
    }

    public int surveySatellites() {
        return count(Payload.SURVEY) + count(Payload.SURVEY_TIER_2) + count(Payload.SURVEY_TIER_3);
    }

    public int solarRate() { return count(Payload.SOLAR) * FE_PER_COLLECTOR; }

    public Payload pending(UUID owner) {
        Shipment shipment = shipments.get(owner);
        return shipment == null ? null : shipment.payload();
    }

    public int secondsRemaining(UUID owner, long now) {
        Shipment shipment = shipments.get(owner);
        return shipment == null ? 0 : (int) Math.clamp((shipment.arrival() - now + 19) / 20, 0, 60);
    }

    public InteractionResult receive(ServerLevel level, Player player) {
        long now = clock(level);
        if (pending(player.getUUID()) != Payload.HABITAT) return message(player, "no_delivery");
        if (secondsRemaining(player.getUUID(), now) > 0) return message(player, "in_transit",
                secondsRemaining(player.getUUID(), now));
        if (!install(level, player.getUUID(), now, OrbitalStation.WING_START)) return message(player, "site_blocked");
        player.sendSystemMessage(Component.translatable("message.astral_industries.station_installed"));
        return InteractionResult.SUCCESS_SERVER;
    }

    boolean install(ServerLevel level, UUID owner, long now, BlockPos anchor) {
        Shipment shipment = shipments.get(owner);
        if (habitat || shipment == null || shipment.payload() != Payload.HABITAT || shipment.arrival() > now
                || !OrbitalStation.buildWing(level, anchor)) return false;
        shipments.remove(owner);
        habitat = true;
        setDirty();
        return true;
    }

    private static InteractionResult message(Player player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("message.astral_industries.station_" + key, args));
        return InteractionResult.FAIL;
    }
}
