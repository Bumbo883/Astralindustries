package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class PlanetaryMissionData extends SavedData {
    public enum MissionType implements StringRepresentable {
        SATELLITE("satellite"), ROVER("rover"), DRONE("drone");

        private static final Codec<MissionType> CODEC = StringRepresentable.fromEnum(MissionType::values);
        private final String name;

        MissionType(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public enum MissionStatus {
        IDLE, SATELLITE_IN_FLIGHT, SATELLITE_READY, ROVER_IN_FLIGHT, ROVER_READY, DRONE_IN_FLIGHT, DRONE_READY
    }

    public record PlanetState(int activeSatellites, int surfaceRovers, int mappedSectors, int droneRuns, int relayIndex) {
        public static final int MAX_ASSETS = 4;
        public static final int TOTAL_SECTORS = 12;
        public static final int SECTORS_PER_SATELLITE = 3;
        public static final int ROVER_COVERAGE = 3;
        public static final int DRONE_COVERAGE = 4;
        private static final int LEGACY_TOTAL_SECTORS = 4;
        private static final PlanetState EMPTY = new PlanetState(0, 0, 0, 0, 0);
        private record Stored(int satellites, int rovers, int sectors, int droneRuns, int relayIndex, int scale) {}
        private static final Codec<PlanetState> CODEC = RecordCodecBuilder.<Stored>create(instance -> instance.group(
                Codec.intRange(0, MAX_ASSETS).fieldOf("satellites").forGetter(Stored::satellites),
                Codec.intRange(0, MAX_ASSETS).fieldOf("rovers").forGetter(Stored::rovers),
                Codec.intRange(0, TOTAL_SECTORS).fieldOf("sectors").forGetter(Stored::sectors),
                Codec.intRange(0, 32767).optionalFieldOf("drone_runs", 0).forGetter(Stored::droneRuns),
                Codec.intRange(0, 63).optionalFieldOf("relay_index", 0).forGetter(Stored::relayIndex),
                Codec.intRange(LEGACY_TOTAL_SECTORS, TOTAL_SECTORS).optionalFieldOf("sector_scale", LEGACY_TOTAL_SECTORS)
                        .forGetter(Stored::scale)
        ).apply(instance, Stored::new)).xmap(
                stored -> new PlanetState(stored.satellites(), stored.rovers(),
                        stored.scale() == TOTAL_SECTORS ? stored.sectors() : stored.sectors() * TOTAL_SECTORS / stored.scale(),
                        stored.droneRuns(), stored.relayIndex()),
                planet -> new Stored(planet.activeSatellites(), planet.surfaceRovers(), planet.mappedSectors(),
                        planet.droneRuns(), planet.relayIndex(), TOTAL_SECTORS));

        public int mappedPercent() { return mappedSectors * 100 / TOTAL_SECTORS; }
        public int discoveryTier() { return Math.min(mappedSectors * 3 / TOTAL_SECTORS, 3); }

        public static int coverageRemaining(int mappedSectors, int required) { return Math.max(0, required - mappedSectors); }

        public static int discoveryRemaining(int mappedSectors) {
            int tier = Math.min(mappedSectors * 3 / TOTAL_SECTORS, 3);
            return tier >= 3 ? 0 : (tier + 1) * TOTAL_SECTORS / 3 - mappedSectors;
        }

        private PlanetState deploy(MissionStatus mission, int payloadTier) {
            return switch (mission) {
                case SATELLITE_READY -> new PlanetState(Math.min(activeSatellites + 1, MAX_ASSETS), surfaceRovers,
                        Math.min(mappedSectors + SECTORS_PER_SATELLITE, TOTAL_SECTORS), droneRuns, relayIndex);
                case ROVER_READY -> new PlanetState(activeSatellites, Math.min(surfaceRovers + 1, MAX_ASSETS),
                        Math.min(mappedSectors + payloadTier, TOTAL_SECTORS), droneRuns, relayIndex);
                case DRONE_READY -> new PlanetState(activeSatellites, surfaceRovers, mappedSectors, Math.min(32767, droneRuns + 1), relayIndex);
                default -> this;
            };
        }
    }

    private record Mission(MissionType type, long readyAt, int payloadTier) {
        private static final Codec<Mission> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MissionType.CODEC.fieldOf("type").forGetter(Mission::type),
                Codec.LONG.fieldOf("ready_at").forGetter(Mission::readyAt),
                Codec.intRange(1, 3).optionalFieldOf("payload_tier", 1).forGetter(Mission::payloadTier)
        ).apply(instance, Mission::new));
    }

    private static final Codec<Map<UUID, Mission>> MISSIONS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Mission.CODEC);
    private static final Codec<Map<UUID, PlanetState>> PLANETS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, PlanetState.CODEC);

    private record Destination(Map<UUID, Mission> missions, Map<UUID, PlanetState> planets) {
        private static final Codec<Destination> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MISSIONS.fieldOf("missions").forGetter(Destination::missions),
                PLANETS.fieldOf("planets").forGetter(Destination::planets)
        ).apply(instance, Destination::new));

        private Destination {
            missions = new HashMap<>(missions);
            planets = new HashMap<>(planets);
        }

        private Destination() { this(Map.of(), Map.of()); }
    }

    private record Operations(Map<UUID, Mission> active, Map<UUID, PlanetState> planets, Map<SurveyTarget, Destination> destinations) {
        private static final Codec<Operations> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MISSIONS.fieldOf("missions").forGetter(Operations::active),
                PLANETS.fieldOf("planets").forGetter(Operations::planets),
                Codec.unboundedMap(SurveyTarget.CODEC, Destination.CODEC)
                        .optionalFieldOf("destinations", Map.of()).forGetter(Operations::destinations)
        ).apply(instance, Operations::new));
    }

    public static final Codec<PlanetaryMissionData> CODEC = Operations.CODEC.xmap(PlanetaryMissionData::new,
            data -> new Operations(data.moon.missions, data.moon.planets, data.destinations));
    public static final SavedDataType<PlanetaryMissionData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_missions"), PlanetaryMissionData::new, CODEC);

    private final Destination moon;
    private final Map<SurveyTarget, Destination> destinations = new EnumMap<>(SurveyTarget.class);

    private PlanetaryMissionData() { this(new Operations(Map.of(), Map.of(), Map.of())); }

    private PlanetaryMissionData(Operations operations) {
        moon = new Destination(operations.active(), operations.planets());
        destinations.putAll(operations.destinations());
        destinations.remove(SurveyTarget.MOON);
    }

    private Destination destination(SurveyTarget target) {
        return target == SurveyTarget.MOON ? moon : destinations.get(target);
    }

    private Mission mission(SurveyTarget target, UUID owner) {
        var data = destination(target);
        return data == null ? null : data.missions.get(owner);
    }


    public static PlanetaryMissionData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public MissionStatus view(UUID owner, long now) { return view(SurveyTarget.MOON, owner, now); }

    public MissionStatus view(SurveyTarget target, UUID owner, long now) {
        Mission mission = mission(target, owner);
        if (mission == null) return MissionStatus.IDLE;
        boolean ready = now >= mission.readyAt();
        return switch (mission.type()) {
            case SATELLITE -> ready ? MissionStatus.SATELLITE_READY : MissionStatus.SATELLITE_IN_FLIGHT;
            case ROVER -> ready ? MissionStatus.ROVER_READY : MissionStatus.ROVER_IN_FLIGHT;
            case DRONE -> ready ? MissionStatus.DRONE_READY : MissionStatus.DRONE_IN_FLIGHT;
        };
    }

    public long remaining(SurveyTarget target, UUID owner, long now) {
        Mission mission = mission(target, owner);
        return mission == null ? 0 : Math.max(0, mission.readyAt() - now);
    }

    public PlanetState planet(UUID owner) { return planet(SurveyTarget.MOON, owner); }

    public PlanetState planet(SurveyTarget target, UUID owner) {
        var data = destination(target);
        return data == null ? PlanetState.EMPTY : data.planets.getOrDefault(owner, PlanetState.EMPTY);
    }

    public boolean hasSatellite(UUID owner) { return planet(owner).activeSatellites() > 0; }
    public int payloadTier(UUID owner) { return payloadTier(SurveyTarget.MOON, owner); }

    public int payloadTier(SurveyTarget target, UUID owner) {
        Mission mission = mission(target, owner);
        return mission == null ? 0 : mission.payloadTier();
    }

    boolean start(UUID owner, MissionType type, long readyAt, int payloadTier) {
        return start(SurveyTarget.MOON, owner, type, readyAt, payloadTier);
    }

    boolean start(SurveyTarget target, UUID owner, MissionType type, long readyAt, int payloadTier) {
        Destination data = target == SurveyTarget.MOON ? moon : destinations.computeIfAbsent(target, key -> new Destination());
        if (data.missions.putIfAbsent(owner, new Mission(type, readyAt, payloadTier)) != null) return false;
        setDirty();
        return true;
    }

    boolean nextRelay(SurveyTarget target, UUID owner) {
        var data = destination(target);
        var planet = planet(target, owner);
        if (data == null || planet.surfaceRovers() == 0) return false;
        data.planets.put(owner, new PlanetState(planet.activeSatellites(), planet.surfaceRovers(),
                planet.mappedSectors(), planet.droneRuns(), (planet.relayIndex() + 1) % 64));
        setDirty();
        return true;
    }

    void complete(UUID owner, MissionStatus status) { complete(SurveyTarget.MOON, owner, status); }

    void complete(SurveyTarget target, UUID owner, MissionStatus status) {
        Destination data = destination(target);
        if (data == null) return;
        Mission mission = data.missions.remove(owner);
        if (mission == null) return;
        data.planets.put(owner, planet(target, owner).deploy(status, mission.payloadTier()));
        setDirty();
    }
}
