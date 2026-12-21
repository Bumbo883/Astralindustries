package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Marker/tick entity for the mine panel (stateless: objective is per player). */
public final class MinePanelEntity extends BlockEntity {
    public MinePanelEntity(BlockPos pos, BlockState state) { super(dev.astralindustries.registry.Machines.MINE_PANEL_ENTITY.get(), pos, state); }
}
