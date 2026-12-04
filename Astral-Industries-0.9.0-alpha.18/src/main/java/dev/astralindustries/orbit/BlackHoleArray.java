package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.DysonArray.Readiness;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class BlackHoleArray extends SavedData {
    public static final int SECTORS = 6;
    public static final int COLLECTORS_PER_SECTOR = 2;
    public static final int STABILIZERS_PER_SECTOR = 2;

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
        public int fuel() { return fuel; }
        public int duration() { return duration; }
    }

    private record Shipment(Part part, long arrival) {
        private static final Codec<Shipment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(Part::values).fieldOf("part").forGetter(Shipment::part),
                Codec.LONG.fieldOf("arrival").forGetter(Shipment::arrival)
        ).apply(instance, Shipment::new));
    }

    private record Sector(int collectors, int stabilizers, Optional<Shipment> pending) {
        private static final Codec<Sector> CODEC = RecordCodecBuilder.<Sector>create(instance -> instance.group(
                Codec.intRange(0, COLLECTORS_PER_SECTOR).fieldOf("collectors").forGetter(Sector::collectors),
                Codec.intRange(0, STABILIZERS_PER_SECTOR).fieldOf("stabilizers").forGetter(Sector::stabilizers),
                Shipment.CODEC.optionalFieldOf("pending").forGetter(Sector::pending)
        ).apply(instance, Sector::new)).validate(Sector::validate);

        boolean complete() {
            return collectors == COLLECTORS_PER_SECTOR && stabilizers == STABILIZERS_PER_SECTOR;
        }

        Readiness capacityFor(Part part) {
            if (part == Part.COLLECTOR) return collectors < COLLECTORS_PER_SECTOR ? Readiness.READY : Readiness.FULL;
            if (collectors < COLLECTORS_PER_SECTOR) return Readiness.NEEDS_COLLECTORS;
            return stabilizers < STABILIZERS_PER_SECTOR ? Readiness.READY : Readiness.FULL;
        }

        private DataResult<Sector> validate() {
            if (stabilizers > 0 && collectors < COLLECTORS_PER_SECTOR) {
                return DataResult.error(() -> "Accretion sector has stabilizers without both collectors");
            }
            if (pending.isPresent() && capacityFor(pending.get().part()) != Readiness.READY) {
                return DataResult.error(() -> "Accretion sector cannot accept its pending shipment");
            }
            return DataResult.success(this);
        }
    }

    static final Codec<BlackHoleArray> CODEC = RecordCodecBuilder.<BlackHoleArray>create(instance -> instance.group(
            Sector.CODEC.listOf(SECTORS, SECTORS).fieldOf("sectors").forGetter(array -> List.copyOf(array.sectors)),
            Codec.BOOL.fieldOf("commissioned").forGetter(array -> array.commissioned)
    ).apply(instance, BlackHoleArray::new)).validate(array -> array.commissioned && !array.complete()
            ? DataResult.error(() -> "Commissioned accretion ring has incomplete sectors") : DataResult.success(array));
    private static final SavedDataType<BlackHoleArray> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "black_hole_array"), BlackHoleArray::new, CODEC);

    private final List<Sector> sectors;
    private boolean commissioned;

    BlackHoleArray() {
        this(Collections.nCopies(SECTORS, new Sector(0, 0, Optional.empty())), false);
    }

    private BlackHoleArray(List<Sector> sectors, boolean commissioned) {
        this.sectors = new ArrayList<>(sectors);
        this.commissioned = commissioned;
    }

    public static BlackHoleArray get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private void deliver(long now) {
        for (int index = 0; index < SECTORS; index++) {
            Sector sector = sectors.get(index);
            Shipment shipment = sector.pending().orElse(null);
            if (shipment == null || shipment.arrival() > now) continue;
            int collectors = sector.collectors() + (shipment.part() == Part.COLLECTOR ? 1 : 0);
            int stabilizers = sector.stabilizers() + (shipment.part() == Part.STABILIZER ? 1 : 0);
            sectors.set(index, new Sector(collectors, stabilizers, Optional.empty()));
            setDirty();
        }
    }

    public Readiness readiness(int index, Part part, long now) {
        if (index < 0 || index >= SECTORS || part == null) return Readiness.FULL;
        deliver(now);
        Sector sector = sectors.get(index);
        return sector.pending().isPresent() ? Readiness.BUSY : sector.capacityFor(part);
    }

    public boolean dispatch(int index, Part part, long now) {
        if (readiness(index, part, now) != Readiness.READY) return false;
        Sector sector = sectors.get(index);
        sectors.set(index, new Sector(sector.collectors(), sector.stabilizers(),
                Optional.of(new Shipment(part, now + part.duration()))));
        setDirty();
        return true;
    }

    public boolean isCommissioned(long now) {
        deliver(now);
        return commissioned;
    }

    public boolean commission(long now) {
        if (isCommissioned(now) || !complete()) return false;
        commissioned = true;
        setDirty();
        return true;
    }

    private boolean complete() { return sectors.stream().allMatch(Sector::complete); }

    int collectors(int sector) { return sectors.get(sector).collectors(); }
    int stabilizers(int sector) { return sectors.get(sector).stabilizers(); }
    Part pending(int sector) { return sectors.get(sector).pending().map(Shipment::part).orElse(null); }

    int remainingSeconds(int sector, long now) {
        return sectors.get(sector).pending().map(shipment ->
                (int) Math.clamp((shipment.arrival() - now + 19) / 20, 0, shipment.part().duration() / 20)).orElse(0);
    }
}
