package dev.astralindustries.orbit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A05 inc. 4: orbital observatory block; placement gating lives in its item. */
public final class OrbitalObservatoryBlock extends RadioObservatoryBlock {
    public OrbitalObservatoryBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrbitalObservatoryEntity(pos, state);
    }
}
