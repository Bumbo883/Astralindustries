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

    private static final Codec<EarthStationRegistry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter(registry -> Optional.ofNullable(registry.owner)),
            BlockPos.CODEC.fieldOf("dock").forGetter(registry -> registry.dock)
    ).apply(instance, (owner, dock) -> {
        var registry = new EarthStationRegistry();
        registry.owner = owner.orElse(null);
        registry.dock = dock;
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
        setDirty();
        return true;
    }
}
