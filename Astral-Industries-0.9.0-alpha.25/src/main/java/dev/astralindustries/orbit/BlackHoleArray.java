package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.IndustrialConfig;
import dev.astralindustries.orbit.DysonArray.Readiness;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class BlackHoleArray extends SavedData {
    public static final int ORBITS = 5;
    public static final int PAIRS_PER_ORBIT = 10;
    public static final int MAX_PAIRS = ORBITS * PAIRS_PER_ORBIT;
    public static final int FULL_ORBIT_WORK_BONUS = 5;
    private static final int LEGACY_SECTORS = 6;
    private static final int LEGACY_SLOTS_PER_SECTOR = 2;

    public enum Part implements StringRepresentable {
        COLLECTOR("collector", 24, 600), STABILIZER("stabilizer", 32, 800);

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
            return this == COLLECTOR ? IndustrialConfig.BLACK_HOLE_COLLECTOR_FUEL.get()
                    : IndustrialConfig.BLACK_HOLE_STABILIZER_FUEL.get();
        }
        public int duration() {
            return this == COLLECTOR ? IndustrialConfig.BLACK_HOLE_COLLECTOR_DURATION.get()
                    : IndustrialConfig.BLACK_HOLE_STABILIZER_DURATION.get();
        }
    }

    private record Shipment(Part part, long arrival, int count) {
        private static final Codec<Shipment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(Part::values).fieldOf("part").forGetter(Shipment::part),
                Codec.LONG.fieldOf("arrival").forGetter(Shipment::arrival),
                Codec.intRange(1, 4).optionalFieldOf("count", 1).forGetter(Shipment::count)
        ).apply(instance, Shipment::new));
    }

    private record Pair(boolean collector, boolean stabilizer, Optional<Shipment> pending) {
        private static final Pair EMPTY = new Pair(false, false, Optional.empty());
        private static final Codec<Pair> CODEC = RecordCodecBuilder.<Pair>create(instance -> instance.group(
                Codec.BOOL.fieldOf("collector").forGetter(Pair::collector),
                Codec.BOOL.fieldOf("stabilizer").forGetter(Pair::stabilizer),
                Shipment.CODEC.optionalFieldOf("pending").forGetter(Pair::pending)
        ).apply(instance, Pair::new)).validate(Pair::validate);

        boolean accepts(Part part) {
            return part == Part.COLLECTOR ? !collector : collector && !stabilizer;
        }

        private DataResult<Pair> validate() {
            if (stabilizer && !collector || pending.filter(shipment -> !accepts(shipment.part())).isPresent()) {
                return DataResult.error(() -> "Invalid accretion ring pair");
            }
            return DataResult.success(this);
        }
    }

    private record LegacySector(int collectors, int stabilizers, Optional<Shipment> pending) {
        private static final Codec<LegacySector> CODEC = RecordCodecBuilder.<LegacySector>create(instance -> instance.group(
                Codec.intRange(0, LEGACY_SLOTS_PER_SECTOR).fieldOf("collectors").forGetter(LegacySector::collectors),
                Codec.intRange(0, LEGACY_SLOTS_PER_SECTOR).fieldOf("stabilizers").forGetter(LegacySector::stabilizers),
                Shipment.CODEC.optionalFieldOf("pending").forGetter(LegacySector::pending)
        ).apply(instance, LegacySector::new)).validate(LegacySector::validate);

        private DataResult<LegacySector> validate() {
            if (stabilizers > 0 && collectors < LEGACY_SLOTS_PER_SECTOR
                    || pending.filter(shipment -> shipment.part() == Part.COLLECTOR
                            ? collectors == LEGACY_SLOTS_PER_SECTOR
                            : collectors < LEGACY_SLOTS_PER_SECTOR || stabilizers == LEGACY_SLOTS_PER_SECTOR).isPresent()) {
                return DataResult.error(() -> "Invalid legacy accretion ring sector");
            }
            return DataResult.success(this);
        }
    }

    private record LegacyArray(List<LegacySector> sectors, boolean commissioned) {
        private static final Codec<LegacyArray> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                LegacySector.CODEC.listOf(LEGACY_SECTORS, LEGACY_SECTORS).fieldOf("sectors").forGetter(LegacyArray::sectors),
                Codec.BOOL.fieldOf("commissioned").forGetter(LegacyArray::commissioned)
        ).apply(instance, LegacyArray::new));

        private BlackHoleArray migrate() {
            List<Pair> pairs = new ArrayList<>(Collections.nCopies(MAX_PAIRS, Pair.EMPTY));
            for (int index = 0; index < sectors.size(); index++) {
                var sector = sectors.get(index);
                int orbit = orbitFromLegacySector(index);
                // Keep the first five destinations and place the sixth sector next to the fifth.
                int offset = orbit * PAIRS_PER_ORBIT + (index - orbit) * LEGACY_SLOTS_PER_SECTOR;
                int pendingSlot = sector.pending().map(shipment -> shipment.part() == Part.COLLECTOR
                        ? sector.collectors() : sector.stabilizers()).orElse(-1);
                for (int slot = 0; slot < LEGACY_SLOTS_PER_SECTOR; slot++) {
                    pairs.set(offset + slot, new Pair(slot < sector.collectors(), slot < sector.stabilizers(),
                            slot == pendingSlot ? sector.pending() : Optional.empty()));
                }
            }
            var array = new BlackHoleArray(pairs, commissioned ? legacyOrbitMask(pairs) : 0);
            array.setDirty();
            return array;
        }
    }

    private static final Codec<BlackHoleArray> PAIR_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Pair.CODEC.listOf(MAX_PAIRS, MAX_PAIRS).fieldOf("pairs").forGetter(array -> array.pairs),
            Codec.BOOL.optionalFieldOf("commissioned", false).forGetter(array -> array.commissionedOrbits != 0),
            Codec.intRange(-1, (1 << ORBITS) - 1).optionalFieldOf("commissioned_orbits", -1).forGetter(array -> array.commissionedOrbits)
    ).apply(instance, (pairs, legacy, mask) -> new BlackHoleArray(pairs, mask < 0 ? (legacy ? legacyOrbitMask(pairs) : 0) : mask)));
    static final Codec<BlackHoleArray> CODEC = PAIR_CODEC.withAlternative(LegacyArray.CODEC, LegacyArray::migrate)
            .validate(array -> array.commissionedOrbits != 0 && array.activePairs() == 0
                    ? DataResult.error(() -> "Commissioned accretion ring has no completed pair") : DataResult.success(array));
    private static final SavedDataType<BlackHoleArray> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "black_hole_array"), BlackHoleArray::new, CODEC);

    private final List<Pair> pairs;
    private int pairedCount;
    private int commissionedOrbits;
    private long deliveriesCheckedAt = Long.MIN_VALUE;
    private long workTick = Long.MIN_VALUE;
    private int claimedWork;

    BlackHoleArray() {
        this(Collections.nCopies(MAX_PAIRS, Pair.EMPTY), 0);
    }

    private BlackHoleArray(List<Pair> pairs, int commissionedOrbits) {
        this.pairs = new ArrayList<>(pairs);
        pairedCount = (int) pairs.stream().filter(Pair::stabilizer).count();
        this.commissionedOrbits = commissionedOrbits;
    }

    public static BlackHoleArray get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static int orbitFromLegacySector(int sector) {
        return Math.clamp(sector, 0, ORBITS - 1);
    }

    private void deliver(long now) {
        if (deliveriesCheckedAt == now) return;
        deliveriesCheckedAt = now;
        for (int index = 0; index < MAX_PAIRS; index++) {
            Pair pair = pairs.get(index);
            Shipment shipment = pair.pending().orElse(null);
            if (shipment == null || shipment.arrival() > now) continue;
            pairs.set(index, new Pair(pair.collector(), pair.stabilizer(), Optional.empty()));
            int remaining = shipment.count();
            int orbitEnd = (index / PAIRS_PER_ORBIT + 1) * PAIRS_PER_ORBIT;
            for (int slot = index; slot < orbitEnd && remaining > 0; slot++) {
                Pair target = pairs.get(slot);
                if (!target.accepts(shipment.part())) continue;
                pairs.set(slot, new Pair(target.collector() || shipment.part() == Part.COLLECTOR,
                        target.stabilizer() || shipment.part() == Part.STABILIZER, Optional.empty()));
                if (shipment.part() == Part.STABILIZER) pairedCount++;
                remaining--;
            }
            setDirty();
        }
    }

    private int acceptingCount(int orbit, Part part) {
        int count = 0;
        for (Pair pair : orbitPairs(orbit)) if (pair.accepts(part)) count++;
        return count;
    }

    /** Accepting pairs in an orbit (0 while a shipment is in transit there). */
    public int acceptingPairs(int orbit, Part part, long now) {
        deliver(now);
        if (orbit < 0 || orbit >= ORBITS || pendingCount(orbit) > 0) return 0;
        return acceptingCount(orbit, part);
    }

    public Readiness readiness(int orbit, Part part, long now) {
        return readiness(orbit, part, 1, now);
    }

    /** Batch readiness: the orbit must accept the whole batch and hold no pending shipment. */
    public Readiness readiness(int orbit, Part part, int count, long now) {
        if (orbit < 0 || orbit >= ORBITS || part == null) return Readiness.FULL;
        deliver(now);
        if (pendingCount(orbit) > 0) return Readiness.BUSY;
        if (!orbitPairs(orbit).stream().anyMatch(pair -> pair.accepts(part))) {
            return part == Part.STABILIZER && stabilizers(orbit) < PAIRS_PER_ORBIT ? Readiness.NEEDS_COLLECTORS : Readiness.FULL;
        }
        if (acceptingCount(orbit, part) < Math.clamp(count, 1, 4)) return Readiness.FULL;
        return Readiness.READY;
    }

    public boolean dispatch(int orbit, Part part, long now) {
        return dispatch(orbit, part, 1, now);
    }

    /** One flight delivering `count` identical parts across the orbit's pairs (fuel × count). */
    public boolean dispatch(int orbit, Part part, int count, long now) {
        count = Math.clamp(count, 1, 4);
        if (readiness(orbit, part, count, now) != Readiness.READY) return false;
        var orbitPairs = orbitPairs(orbit);
        for (int slot = 0; slot < PAIRS_PER_ORBIT; slot++) {
            Pair pair = orbitPairs.get(slot);
            if (!pair.accepts(part)) continue;
            orbitPairs.set(slot, new Pair(pair.collector(), pair.stabilizer(),
                    Optional.of(new Shipment(part, now + part.duration(), count))));
            setDirty();
            return true;
        }
        return false;
    }

    private static int legacyOrbitMask(List<Pair> pairs) {
        // Preserve already operating and incoming stabilization shipments from global commissioning.
        int mask = 0;
        for (int orbit = 0; orbit < ORBITS; orbit++) {
            int start = orbit * PAIRS_PER_ORBIT;
            if (pairs.subList(start, start + PAIRS_PER_ORBIT).stream().anyMatch(pair ->
                    pair.stabilizer() || pair.pending().filter(shipment -> shipment.part() == Part.STABILIZER).isPresent()))
                mask |= 1 << orbit;
        }
        return mask;
    }

    public static int requiredPairs(int orbit) { return Math.clamp(orbit + 1, 1, ORBITS); }

    public boolean orbitCommissioned(int orbit) {
        return orbit >= 0 && orbit < ORBITS && (commissionedOrbits & (1 << orbit)) != 0;
    }

    public boolean canCommission(int orbit, long now) {
        deliver(now);
        return orbit >= 0 && orbit < ORBITS && !orbitCommissioned(orbit) && stabilizers(orbit) >= requiredPairs(orbit);
    }

    public boolean isCommissioned(long now) {
        deliver(now);
        return commissionedOrbits != 0;
    }

    public boolean commission(int orbit, long now) {
        if (!canCommission(orbit, now)) return false;
        commissionedOrbits |= 1 << orbit;
        setDirty();
        return true;
    }

    public int pairedCount() { return pairedCount; }

    /** A06 projection: collectors still missing to fill every pair. */
    public int remainingCollectors() {
        int installed = 0;
        for (Pair pair : pairs) if (pair.collector()) installed++;
        return MAX_PAIRS - installed;
    }

    /** A06 projection: stabilizers still missing to fill every pair. */
    public int remainingStabilizers() {
        int installed = 0;
        for (Pair pair : pairs) if (pair.stabilizer()) installed++;
        return MAX_PAIRS - installed;
    }

    /** A06 projection: fuel still needed to finish the ring at current costs. */
    public int remainingFuel() {
        return remainingCollectors() * Part.COLLECTOR.fuel() + remainingStabilizers() * Part.STABILIZER.fuel();
    }

    /** A06 bottleneck: a stabilizer can only join a pair that already has its collector. */
    public boolean awaitingCollectors() {
        int collectors = 0;
        int stabilizers = 0;
        for (Pair pair : pairs) {
            if (pair.collector()) collectors++;
            if (pair.stabilizer()) stabilizers++;
        }
        return collectors > stabilizers;
    }

    public int activePairs() {
        int count = 0;
        for (int orbit = 0; orbit < ORBITS; orbit++) if (orbitCommissioned(orbit)) count += stabilizers(orbit);
        return count;
    }

    public int workRate() {
        int rate = activePairs();
        for (int orbit = 0; orbit < ORBITS; orbit++) if (orbitCommissioned(orbit) && stabilizers(orbit) == PAIRS_PER_ORBIT)
            rate += FULL_ORBIT_WORK_BONUS;
        return rate;
    }

    public int claimWork(long now, int limit) {
        if (limit <= 0 || !isCommissioned(now)) return 0;
        if (workTick != now) {
            workTick = now;
            claimedWork = 0;
        }
        int work = Math.clamp(workRate() - claimedWork, 0, limit);
        claimedWork += work;
        return work;
    }

    private List<Pair> orbitPairs(int orbit) {
        int first = orbit * PAIRS_PER_ORBIT;
        return pairs.subList(first, first + PAIRS_PER_ORBIT);
    }

    int collectors(int orbit) { return (int) orbitPairs(orbit).stream().filter(Pair::collector).count(); }
    int stabilizers(int orbit) { return (int) orbitPairs(orbit).stream().filter(Pair::stabilizer).count(); }
    int pendingCount(int orbit) { return (int) orbitPairs(orbit).stream().filter(pair -> pair.pending().isPresent()).count(); }

    private Optional<Shipment> nextShipment(int orbit) {
        return orbitPairs(orbit).stream().flatMap(pair -> pair.pending().stream())
                .min(Comparator.comparingLong(Shipment::arrival));
    }

    Part pending(int orbit) { return nextShipment(orbit).map(Shipment::part).orElse(null); }

    int remainingSeconds(int orbit, long now) {
        return nextShipment(orbit).map(shipment ->
                (int) Math.clamp(Math.ceilDiv(shipment.arrival() - now, 20), 0, shipment.part().duration() / 20)).orElse(0);
    }
}
