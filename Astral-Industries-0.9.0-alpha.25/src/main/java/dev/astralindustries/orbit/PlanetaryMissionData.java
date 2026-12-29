package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.world.item.ItemStack;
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

    public record PlanetState(int activeSatellites, int surfaceRovers, int mappedSectors, int droneRuns, int relayIndex, int sensorTier, int commonMined, int intermediateMined, int rareMined, int surveyCampaign) {
        public PlanetState(int satellites,int rovers,int sectors,int runs,int relay,int sensor,int common,int intermediate,int rare){this(satellites,rovers,sectors,runs,relay,sensor,common,intermediate,rare,0);}
        public static final int MAX_ASSETS = 4;
        public static final int TOTAL_SECTORS = 12;
        public static final int SECTORS_PER_SATELLITE = 3;
        public static final int ROVER_COVERAGE = 3;
        public static final int DRONE_COVERAGE = 4;
        private static final int LEGACY_TOTAL_SECTORS = 4;
        private static final PlanetState EMPTY = new PlanetState(0, 0, 0, 0, 0, 0, 0, 0, 0);
        private record Stored(int satellites, int rovers, int sectors, int droneRuns, int relayIndex, int scale, int sensorTier, int commonMined, int intermediateMined, int rareMined, int surveyCampaign) {}
        private static final Codec<PlanetState> CODEC = RecordCodecBuilder.<Stored>create(instance -> instance.group(
                Codec.intRange(0, MAX_ASSETS).fieldOf("satellites").forGetter(Stored::satellites),
                Codec.intRange(0, MAX_ASSETS).fieldOf("rovers").forGetter(Stored::rovers),
                Codec.intRange(0, TOTAL_SECTORS).fieldOf("sectors").forGetter(Stored::sectors),
                Codec.intRange(0, 32767).optionalFieldOf("drone_runs", 0).forGetter(Stored::droneRuns),
                Codec.intRange(0, 63).optionalFieldOf("relay_index", 0).forGetter(Stored::relayIndex),
                Codec.intRange(LEGACY_TOTAL_SECTORS, TOTAL_SECTORS).optionalFieldOf("sector_scale", LEGACY_TOTAL_SECTORS)
                        .forGetter(Stored::scale),
                Codec.intRange(-1, 3).optionalFieldOf("sensor_tier", -1).forGetter(Stored::sensorTier),
                Codec.intRange(0, 576).optionalFieldOf("common_mined", 0).forGetter(Stored::commonMined),
                Codec.intRange(0, 144).optionalFieldOf("intermediate_mined", 0).forGetter(Stored::intermediateMined),
                Codec.intRange(0, 48).optionalFieldOf("rare_mined", 0).forGetter(Stored::rareMined),
                Codec.intRange(0,Integer.MAX_VALUE).optionalFieldOf("survey_campaign",0).forGetter(Stored::surveyCampaign)
        ).apply(instance, Stored::new)).xmap(
                stored -> {
                    int sectors = Math.min(TOTAL_SECTORS, stored.scale() == TOTAL_SECTORS ? stored.sectors() : stored.sectors() * TOTAL_SECTORS / stored.scale());
                    // Alpha 34 did not store satellite grades; preserve every previously discovered tier.
                    int sensor = stored.sensorTier() >= 0 ? stored.sensorTier()
                            : Math.max(stored.satellites() > 0 ? 1 : 0, Math.min(3, sectors * 3 / TOTAL_SECTORS));
                    return new PlanetState(stored.satellites(), stored.rovers(), sectors, stored.droneRuns(), stored.relayIndex(), sensor, stored.commonMined(), stored.intermediateMined(), stored.rareMined(),stored.surveyCampaign());
                },
                planet -> new Stored(planet.activeSatellites(), planet.surfaceRovers(), planet.mappedSectors(),
                        planet.droneRuns(), planet.relayIndex(), TOTAL_SECTORS, planet.sensorTier(), planet.commonMined(), planet.intermediateMined(), planet.rareMined(),planet.surveyCampaign()));

        public record MiningYield(int common, int intermediate, int rare) {
            public boolean empty() { return common == 0 && intermediate == 0 && rare == 0; }
        }

        // Remote reserves represent surveyed resources, not naturally generated world blocks.
        public int remainingMineral(int resourceTier) {
            if (discoveryTier() < resourceTier) return 0;
            return switch (resourceTier) {
                case 1 -> Math.max(0, mappedSectors * 48 - commonMined);
                case 2 -> Math.max(0, mappedSectors * 12 - intermediateMined);
                case 3 -> Math.max(0, mappedSectors * 4 - rareMined);
                default -> 0;
            };
        }

        public int remainingMineral(SurveyTarget target,int tier){return target==SurveyTarget.EVENTIDE&&tier==2?0:remainingMineral(tier);}
        public boolean canReprospectEventide(){return mappedSectors==TOTAL_SECTORS&&sensorTier==3&&remainingMineral(1)==0&&remainingMineral(3)==0&&surveyCampaign<Integer.MAX_VALUE;}
        public MiningYield miningYield(int droneTier) { return miningYield(SurveyTarget.MOON, droneTier); }

        public MiningYield miningYield(SurveyTarget target, int droneTier) {
            if (droneTier < 1 || droneTier > 3) return new MiningYield(0, 0, 0);
            if(target==SurveyTarget.EVENTIDE)return droneTier<3?new MiningYield(0,0,0):new MiningYield(Math.min(32,remainingMineral(1)),0,Math.min(3,remainingMineral(3)));
            int distanceBonus = target == null ? 0 : target.fuelSurcharge() * 2;
            // Keep mapped reserves finite and legacy extraction counters unchanged.
            return new MiningYield(Math.min(Math.min(64, 8 + 8 * droneTier + distanceBonus), remainingMineral(1)),
                    droneTier >= 2 ? Math.min(4 * (droneTier - 1), remainingMineral(2)) : 0,
                    droneTier == 3 ? Math.min(3, remainingMineral(3)) : 0);
        }

        public int mappedPercent() { return mappedSectors * 100 / TOTAL_SECTORS; }
        public int discoveryTier() { return discoveryTier(mappedSectors, sensorTier); }
        public static int satelliteCoverage(int tier) {
            return switch (tier) { case 1 -> 3; case 2 -> 5; case 3 -> 8; default -> 0; };
        }
        public static int discoveryTier(int sectors, int sensor) {
            int coverage = sectors >= 8 ? 3 : sectors >= 5 ? 2 : sectors >= 3 ? 1 : 0;
            return Math.min(sensor, coverage);
        }

        public static int coverageRemaining(int mappedSectors, int required) { return Math.max(0, required - mappedSectors); }

        public static int discoveryRemaining(int mappedSectors) {
            return mappedSectors >= 8 ? 0 : mappedSectors >= 5 ? 8 - mappedSectors : mappedSectors >= 3 ? 5 - mappedSectors : 3 - mappedSectors;
        }

        private PlanetState deploy(SurveyTarget target, MissionStatus mission, int payloadTier) {
            if(target==SurveyTarget.EVENTIDE&&mission==MissionStatus.SATELLITE_READY&&payloadTier==3&&canReprospectEventide())return new PlanetState(activeSatellites,surfaceRovers,satelliteCoverage(payloadTier),droneRuns,relayIndex,3,0,0,0,surveyCampaign+1);
            return switch (mission) {
                case SATELLITE_READY -> new PlanetState(Math.min(activeSatellites + 1, MAX_ASSETS), surfaceRovers,
                        Math.min(mappedSectors + satelliteCoverage(payloadTier), TOTAL_SECTORS), droneRuns, relayIndex, Math.max(sensorTier, payloadTier), commonMined, intermediateMined, rareMined,surveyCampaign);
                case ROVER_READY -> new PlanetState(activeSatellites, Math.min(surfaceRovers + 1, MAX_ASSETS),
                        Math.min(mappedSectors + payloadTier, TOTAL_SECTORS), droneRuns, relayIndex, sensorTier, commonMined, intermediateMined, rareMined,surveyCampaign);
                case DRONE_READY -> {
                    MiningYield mined = miningYield(target, payloadTier);
                    yield new PlanetState(activeSatellites, surfaceRovers, mappedSectors, Math.min(32767, droneRuns + 1),
                            relayIndex, sensorTier, commonMined + mined.common(), intermediateMined + mined.intermediate(),
                            rareMined + mined.rare(),surveyCampaign);
                }
                default -> this;
            };
        }
    }

    private record Mission(MissionType type, long readyAt, int payloadTier, ItemStack recoverableDrone) {
        private static final Codec<Mission> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MissionType.CODEC.fieldOf("type").forGetter(Mission::type),
                Codec.LONG.fieldOf("ready_at").forGetter(Mission::readyAt),
                Codec.intRange(1, 3).optionalFieldOf("payload_tier", 1).forGetter(Mission::payloadTier),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("recoverable_drone", ItemStack.EMPTY).forGetter(Mission::recoverableDrone)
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

    public ItemStack recoverableDrone(SurveyTarget target, UUID owner) {
        Mission mission = mission(target, owner);
        if (mission == null || mission.type() != MissionType.DRONE || mission.payloadTier() != 3
                || !mission.recoverableDrone().is(AstralContent.MINING_DRONE_TIER_3.get())) return ItemStack.EMPTY;
        return mission.recoverableDrone().copyWithCount(1);
    }

    boolean start(SurveyTarget target, UUID owner, MissionType type, long readyAt, int payloadTier) {
        return start(target, owner, type, readyAt, payloadTier, ItemStack.EMPTY);
    }

    boolean start(SurveyTarget target, UUID owner, MissionType type, long readyAt, int payloadTier, ItemStack payload) {
        // Only a real dispatched MK III payload can be recovered. Legacy missions retain their original behavior.
        ItemStack recoverable = type == MissionType.DRONE && payloadTier == 3
                && payload.is(AstralContent.MINING_DRONE_TIER_3.get()) ? payload.copyWithCount(1) : ItemStack.EMPTY;
        Destination data = target == SurveyTarget.MOON ? moon : destinations.computeIfAbsent(target, key -> new Destination());
        if (data.missions.putIfAbsent(owner, new Mission(type, readyAt, payloadTier, recoverable)) != null) return false;
        setDirty();
        return true;
    }

    boolean nextRelay(SurveyTarget target, UUID owner) {
        var data = destination(target);
        var planet = planet(target, owner);
        if (data == null || planet.surfaceRovers() == 0) return false;
        data.planets.put(owner, new PlanetState(planet.activeSatellites(), planet.surfaceRovers(),
                planet.mappedSectors(), planet.droneRuns(), (planet.relayIndex() + 1) % 64, planet.sensorTier(), planet.commonMined(), planet.intermediateMined(), planet.rareMined(),planet.surveyCampaign()));
        setDirty();
        return true;
    }

    void complete(UUID owner, MissionStatus status) { complete(SurveyTarget.MOON, owner, status); }

    void complete(SurveyTarget target, UUID owner, MissionStatus status) {
        Destination data = destination(target);
        if (data == null) return;
        Mission mission = data.missions.remove(owner);
        if (mission == null) return;
        if (status != MissionStatus.DRONE_READY || mission.payloadTier() >= PlanetaryMiningRules.requiredModuleTier(target)) {
            data.planets.put(owner, planet(target, owner).deploy(target, status, mission.payloadTier()));
        }
        setDirty();
    }
}
