package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.IndustrialConfig;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class DysonArray extends SavedData {
    public static final int SECTORS = 6;
    public static final int COLLECTORS_PER_SECTOR = 2;
    public static final int SEGMENTS_PER_SECTOR = 2;
    public static final int STANDARD_CAPACITY = 64;
    public static final int ADVANCED_CAPACITY = 1000;
    public static final int CALIBRATION_FE = 8000;
    public static final int CALIBRATION_TICKS = 200;
    private static final int FE_PER_COLLECTOR = 8;
    private static final int FE_PER_SECTOR = 144;
    private static final int COMPLETION_BONUS = 40;

    public enum Part implements StringRepresentable {
        COLLECTOR("collector", 14, 240), SEGMENT("segment", 20, 360);
        private final String id;
        private final int fuel;
        private final int duration;

        Part(String id, int fuel, int duration) {
            this.id = id;
            this.fuel = fuel;
            this.duration = duration;
        }

        @Override public String getSerializedName() { return id; }
        public int fuel() {
            return this == COLLECTOR ? IndustrialConfig.DYSON_COLLECTOR_FUEL.get()
                    : IndustrialConfig.DYSON_SEGMENT_FUEL.get();
        }
        public int duration() {
            return this == COLLECTOR ? IndustrialConfig.DYSON_COLLECTOR_DURATION.get()
                    : IndustrialConfig.DYSON_SEGMENT_DURATION.get();
        }
    }

    public enum Readiness { READY, BUSY, FULL, NEEDS_COLLECTORS }

    private record Shipment(Part part, long arrival, int count) {
        private static final Codec<Shipment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(Part::values).fieldOf("part").forGetter(Shipment::part),
                Codec.LONG.fieldOf("arrival").forGetter(Shipment::arrival),
                Codec.intRange(1, 4).optionalFieldOf("count", 1).forGetter(Shipment::count)
        ).apply(instance, Shipment::new));
    }

    private record Sector(int collectors, int segments, Optional<Shipment> pending, boolean calibrated, long calibrationReadyAt) {
        private Sector {
            // Legacy completed sectors remain commissioned; incomplete sectors cannot be commissioned.
            if (collectors != COLLECTORS_PER_SECTOR || segments != SEGMENTS_PER_SECTOR) {
                calibrated = false;
                calibrationReadyAt = 0;
            }
            if (calibrated) calibrationReadyAt = 0;
        }
        private static final Codec<Sector> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, COLLECTORS_PER_SECTOR).fieldOf("collectors").forGetter(Sector::collectors),
                Codec.intRange(0, SEGMENTS_PER_SECTOR).fieldOf("segments").forGetter(Sector::segments),
                Shipment.CODEC.optionalFieldOf("pending").forGetter(Sector::pending),
                Codec.BOOL.optionalFieldOf("calibrated", true).forGetter(Sector::calibrated),
                Codec.LONG.optionalFieldOf("calibration_ready_at", 0L).forGetter(Sector::calibrationReadyAt)
        ).apply(instance, Sector::new));

        boolean complete() { return collectors == COLLECTORS_PER_SECTOR && segments == SEGMENTS_PER_SECTOR; }
    }

    static final Codec<DysonArray> CODEC = Sector.CODEC.listOf(SECTORS, SECTORS).fieldOf("sectors").codec()
            .xmap(DysonArray::new, array -> List.copyOf(array.sectors));
    private static final SavedDataType<DysonArray> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "dyson_array"),
            DysonArray::new, CODEC);

    private final List<Sector> sectors;

    DysonArray() { this(Collections.nCopies(SECTORS, new Sector(0, 0, Optional.empty(), false, 0))); }
    private DysonArray(List<Sector> sectors) { this.sectors = new ArrayList<>(sectors); }

    public static DysonArray get(ServerLevel source) {
        return source.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public void deliver(long now) {
        for (int index = 0; index < SECTORS; index++) {
            Sector sector = sectors.get(index);
            if (!sector.calibrated() && sector.calibrationReadyAt() > 0 && sector.calibrationReadyAt() <= now) {
                sectors.set(index, new Sector(sector.collectors(), sector.segments(), sector.pending(), true, 0));
                setDirty();
                continue;
            }
            Shipment payload = sector.pending().orElse(null);
            if (payload == null || payload.arrival() > now) continue;
            int collectors = sector.collectors() + (payload.part() == Part.COLLECTOR ? payload.count() : 0);
            int segments = sector.segments() + (payload.part() == Part.SEGMENT ? payload.count() : 0);
            sectors.set(index, new Sector(collectors, segments, Optional.empty(), false, 0));
            setDirty();
        }
    }

    Readiness readiness(int index, Part part, long now) {
        return readiness(index, part, 1, now);
    }

    /** Batch readiness: the whole batch must fit the sector's remaining slots. */
    Readiness readiness(int index, Part part, int count, long now) {
        deliver(now);
        if (index < 0 || index >= SECTORS) return Readiness.FULL;
        Sector sector = sectors.get(index);
        if (sector.pending().isPresent()) return Readiness.BUSY;
        int room = part == Part.COLLECTOR
                ? COLLECTORS_PER_SECTOR - sector.collectors()
                : SEGMENTS_PER_SECTOR - sector.segments();
        if (room < Math.clamp(count, 1, 4)) return Readiness.FULL;
        if (part == Part.COLLECTOR) return Readiness.READY;
        if (sector.collectors() < COLLECTORS_PER_SECTOR) return Readiness.NEEDS_COLLECTORS;
        return Readiness.READY;
    }

    boolean dispatch(int index, Part part, long now) {
        return dispatch(index, part, 1, now);
    }

    /** One flight delivering `count` identical parts (fuel × count); capped at 4 per flight. */
    boolean dispatch(int index, Part part, int count, long now) {
        count = Math.clamp(count, 1, 4);
        if (readiness(index, part, count, now) != Readiness.READY) return false;
        Sector sector = sectors.get(index);
        int room = part == Part.COLLECTOR
                ? COLLECTORS_PER_SECTOR - sector.collectors()
                : SEGMENTS_PER_SECTOR - sector.segments();
        if (count > room) return false;
        sectors.set(index, new Sector(sector.collectors(), sector.segments(),
                Optional.of(new Shipment(part, now + part.duration(), count)), false, 0));
        setDirty();
        return true;
    }

    public int calibrationState(int index) {
        Sector sector = sectors.get(index);
        return sector.calibrated() ? 3 : sector.calibrationReadyAt() > 0 ? 2 : sector.complete() ? 1 : 0;
    }

    public boolean canCalibrate(int index, long now) {
        deliver(now);
        return index >= 0 && index < SECTORS && calibrationState(index) == 1;
    }

    boolean startCalibration(int index, long now) {
        if (!canCalibrate(index, now)) return false;
        Sector sector = sectors.get(index);
        sectors.set(index, new Sector(sector.collectors(), sector.segments(), sector.pending(), false,
                now + CALIBRATION_TICKS));
        setDirty();
        return true;
    }

    public int calibratedSectors() { return (int) sectors.stream().filter(Sector::calibrated).count(); }

    public int collectors(int index) { return sectors.get(index).collectors(); }
    public int segments(int index) { return sectors.get(index).segments(); }

    /** Remaining slots for `part` in a sector (0 when a shipment is already in transit there). */
    public int remainingSlots(int index, Part part, long now) {
        deliver(now);
        if (index < 0 || index >= SECTORS) return 0;
        Sector sector = sectors.get(index);
        if (sector.pending().isPresent()) return 0;
        return part == Part.COLLECTOR
                ? COLLECTORS_PER_SECTOR - sector.collectors()
                : SEGMENTS_PER_SECTOR - sector.segments();
    }

    public int remainingSeconds(int index, long now) {
        Sector sector = sectors.get(index);
        if (sector.calibrationReadyAt() > 0) return (int) Math.clamp((sector.calibrationReadyAt() - now + 19) / 20, 0, 60);
        return sector.pending().map(shipment -> (int) Math.clamp((shipment.arrival() - now + 19) / 20, 0, 60)).orElse(0);
    }

    public int collectorCount() { return sectors.stream().mapToInt(Sector::collectors).sum(); }

    // A06: shared authoritative per-tick budget. Receivers draw from one pool, so extra
    // receivers split the output instead of multiplying it. In-memory only (resets each tick).
    private long budgetTick = Long.MIN_VALUE;
    private int budgetRemaining;

    /** Draws up to `request` FE from this tick's shared sphere output; sum of draws never exceeds it. */
    public int drawSolar(long now, int legacyRate, int request) {
        if (budgetTick != now) {
            budgetTick = now;
            budgetRemaining = generation(legacyRate);
        }
        int granted = Math.min(Math.max(request, 0), Math.max(budgetRemaining, 0));
        budgetRemaining -= granted;
        return granted;
    }
    public int completedSectors() { return (int) sectors.stream().filter(Sector::complete).count(); }

    /** A06 projection: parts still missing to finish the sphere. */
    public int remainingParts() {
        int remaining = 0;
        for (Sector sector : sectors) {
            remaining += COLLECTORS_PER_SECTOR - sector.collectors();
            remaining += SEGMENTS_PER_SECTOR - sector.segments();
        }
        return remaining;
    }

    /** A06 projection: fuel still needed to finish the sphere at current costs. */
    public int remainingFuel() {
        int fuel = 0;
        for (Sector sector : sectors) {
            fuel += (COLLECTORS_PER_SECTOR - sector.collectors()) * Part.COLLECTOR.fuel();
            fuel += (SEGMENTS_PER_SECTOR - sector.segments()) * Part.SEGMENT.fuel();
        }
        return fuel;
    }

    /** A06 bottleneck: next requirement blocking progress, if any. */
    public boolean awaitingCollectors() {
        return sectors.stream().anyMatch(sector -> sector.collectors() < COLLECTORS_PER_SECTOR
                && sector.segments() < SEGMENTS_PER_SECTOR);
    }

    public boolean anyInTransit() {
        return sectors.stream().anyMatch(sector -> sector.pending().isPresent());
    }
    public int generation(int legacy) {
        return legacy + FE_PER_COLLECTOR * collectorCount() + FE_PER_SECTOR * calibratedSectors()
                + (calibratedSectors() == SECTORS ? COMPLETION_BONUS : 0);
    }

    public static int receiverCapacity(ServerLevel source) {
        var station = source.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.STATION.dimension()));
        if (station == null) return 0;
        var port = OrbitalStation.SOLAR_RECEIVER;
        if (station.getChunkSource().getChunkNow(port.getX() >> 4, port.getZ() >> 4) == null) return -1;
        return receiverCapacityAtStation(station);
    }

    public static int receiverCapacityAtStation(ServerLevel station) {
        var pos = OrbitalStation.SOLAR_RECEIVER;
        var state = station.getBlockState(pos);
        if (!state.is(Machines.ORBITAL_RECEIVER.get()) && !state.is(Machines.DYSON_RECEIVER.get())) return 0;
        if (station.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1) return 0;
        return state.is(Machines.DYSON_RECEIVER.get()) ? ADVANCED_CAPACITY : STANDARD_CAPACITY;
    }
}
