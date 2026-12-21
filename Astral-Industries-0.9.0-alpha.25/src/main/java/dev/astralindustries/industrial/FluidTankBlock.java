package dev.astralindustries.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class FluidTankBlock extends Block implements EntityBlock {
    public FluidTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidTankEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidTankEntity tank) {
            var contents = tank.contents();
            int amount = contents.getAmountAsInt(0);
            if (amount == 0) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.fluid_tank_empty",
                        FluidTankEntity.CAPACITY));
            } else {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.fluid_tank_contents",
                        contents.getResource(0).toStack(amount).getHoverName(), amount, FluidTankEntity.CAPACITY));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
