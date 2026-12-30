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
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LEVEL=net.minecraft.world.level.block.state.properties.IntegerProperty.create("fill_level",0,8);
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty FLUID=net.minecraft.world.level.block.state.properties.IntegerProperty.create("fluid_type",0,6);
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(LEVEL,FLUID);}
    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (level.getBlockEntity(pos) instanceof FluidTankEntity tank) tank.refreshVisual();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state,level,pos,oldState,movedByPiston);
        if(!level.isClientSide() && oldState.getBlock()!=this) level.scheduleTick(pos,this,1);
    }
    public FluidTankBlock(Properties properties) {
        super(properties); registerDefaultState(defaultBlockState().setValue(LEVEL,0).setValue(FLUID,0));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidTankEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack held, BlockState state,
            Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // A bucket may contain a foreign fluid, but a mob bucket carries an entity
        // as well. Do not treat entity buckets or arbitrary partial canisters as fluid-only.
        if (held.getItem() instanceof net.minecraft.world.item.BucketItem
                && !(held.getItem() instanceof net.minecraft.world.item.MobBucketItem)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return InteractionResult.FAIL;
            if (net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
                if (level.getBlockEntity(pos) instanceof FluidTankEntity tank) tank.refreshVisual();
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bucket_transfer_failed"));
            return InteractionResult.FAIL;
        }
        return super.useItemOn(held, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidTankEntity tank) {
            var contents = tank.contents();
            int amount = contents.getAmountAsInt(0);
            if (amount == 0) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.fluid_tank_empty",
                        tank.capacity()));
            } else {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.fluid_tank_contents",
                        contents.getResource(0).toStack(amount).getHoverName(), amount, tank.capacity()));
            }
        }
        return InteractionResult.SUCCESS;
    }
}

