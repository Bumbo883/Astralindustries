package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A05 inc. 4: orbital observatory buffer (cheaper scans, orbit-only placement). */
public final class OrbitalObservatoryEntity extends RadioObservatoryEntity {
    public static final int SCAN_COST_FE = 1_000;

    public OrbitalObservatoryEntity(BlockPos pos, BlockState state) {
        super(Machines.ORBITAL_OBSERVATORY_ENTITY.get(), pos, state);
    }
}
