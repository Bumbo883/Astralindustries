package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * A03/TA-07 inc. 2: stable identity for the Earth orbital station (owner + dock position).
 * The physical layout stays at the legacy fixed position; this registry only records
 * who adopted the station so later increments can gate expansion per player.
 * Absent in legacy saves, which therefore adopt the first docking pilot without migration.
 */
public final class EarthStationRegistry extends SavedData {
    private UUID owner;
    private BlockPos dock = OrbitalStation.DOCK;
    private int modules;
    private java.util.Map<UUID, Integer> slots = new java.util.LinkedHashMap<>();

    private static final Codec<EarthStationRegistry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter(registry -> Optional.ofNullable(registry.owner)),
            BlockPos.CODEC.fieldOf("dock").forGetter(registry -> registry.dock),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("slots")
                    .forGetter(registry -> Optional.of(registry.slots)),
            Codec.INT.optionalFieldOf("modules", 0).forGetter(registry -> registry.modules)
    ).apply(instance, (owner, dock, slots, modules) -> {
        var registry = new EarthStationRegistry();
        registry.owner = owner.orElse(null);
        registry.dock = dock;
        registry.modules = modules;
        registry.slots = new java.util.LinkedHashMap<>(slots.orElse(java.util.Map.of()));
        return registry;
    }));

    private static final SavedDataType<EarthStationRegistry> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "earth_station"),
            EarthStationRegistry::new, CODEC);

    public static EarthStationRegistry get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public UUID owner() { return owner; }
    public BlockPos dock() { return dock; }

    public boolean owns(UUID id) { return owner != null && owner.equals(id); }

    /** First pilot to dock adopts the station; later claims never steal ownership. */
    public boolean adopt(UUID id) {
        if (owner != null || id == null) return false;
        owner = id;
        slots.putIfAbsent(id, 0);
        setDirty();
        return true;
    }

    /** A03 inc. 4: per-player station slot. Slot 0 is the legacy layout; others are offset along +X. */
    public int slotOf(UUID id) {
        if (id == null) return 0;
        if (id.equals(owner)) {
            if (!slots.containsKey(id)) { slots.put(id, 0); setDirty(); }
            return 0;
        }
        Integer slot = slots.get(id);
        if (slot != null) return slot;
        int next = slots.values().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1;
        if (owner == null && next == 0) { owner = id; }
        slots.put(id, next);
        setDirty();
        return next;
    }

    public OrbitalStation.Layout assignedLayout(UUID id) {
        Integer slot = slots.get(id);
        return slot == null ? OrbitalStation.DEFAULT : new OrbitalStation.Layout(OrbitalStation.DEFAULT.origin().offset(slot * 64, 0, 0));
    }

    public static OrbitalStation.Layout readyLayout(ServerLevel source, UUID id) {
        var orbit = source.getServer().getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION, dev.astralindustries.rocket.FlightSite.STATION.dimension()));
        if (orbit == null) return null;
        var assigned = get(source).assignedLayout(id);
        if (OrbitalStation.exists(orbit, assigned)) return assigned;
        return OrbitalStation.exists(orbit, OrbitalStation.DEFAULT) ? OrbitalStation.DEFAULT : null;
    }

    PlanetaryStations.ModuleResult installModule(ServerLevel level, UUID installer, StationModule module, BlockPos mount, net.minecraft.core.Direction direction) {
        if (readyLayout(level, installer) == null) return PlanetaryStations.ModuleResult.NO_STATION;
        if (owner == null) adopt(installer);
        var gate = PlanetaryStations.moduleGate(owner, true, modules, installer, module);
        if (gate != null) return gate;
        var layout = readyLayout(level, installer);
        var standard = module.earthMount(layout);
        boolean built = mount.equals(standard) ? module.build(level, layout, module.earthOrigin(layout), module.earthAxis()) :
                module.build(level, layout, mount, direction);
        if (!built) return PlanetaryStations.ModuleResult.BLOCKED;
        modules |= module.mask();
        setDirty();
        return PlanetaryStations.ModuleResult.SUCCESS;
    }

    public OrbitalStation.Layout layoutOf(UUID id) {
        return new OrbitalStation.Layout(OrbitalStation.DEFAULT.origin().offset(slotOf(id) * 64, 0, 0));
    }
}
