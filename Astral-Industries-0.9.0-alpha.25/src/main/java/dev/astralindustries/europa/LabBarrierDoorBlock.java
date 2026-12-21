package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Frozen Laboratory internal barrier (antechamber <-> flooded corridor): opens only through the
 *  lab panel interlock (external hatch closed), closes freely; locked while the hatch is open. */
public final class LabBarrierDoorBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    // Fixed north face faces the dry antechamber; collision for swimmers remains open.
    private static final VoxelShape OPEN_FLUID_STOP = Block.box(0, 0, 0, 16, 16, 1);

    public LabBarrierDoorBlock(Properties properties) {
        super(properties.dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(LOCKED, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, LOCKED, WATERLOGGED);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(OPEN)) return Shapes.block();
        return context == CollisionContext.empty() ? OPEN_FLUID_STOP : Shapes.empty();
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean canPlaceLiquid(net.minecraft.world.entity.LivingEntity user, BlockGetter level, BlockPos pos,
                                  BlockState state, net.minecraft.world.level.material.Fluid type) {
        return state.getValue(OPEN) && !state.getValue(WATERLOGGED) && type.isSame(Fluids.WATER);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!state.getValue(OPEN) || state.getValue(WATERLOGGED) || !fluidState.is(FluidTags.WATER)) return false;
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(WATERLOGGED, true), 3);
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return true;
    }

    @Override
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level,
                                  net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                  BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos base = level.getBlockState(pos.below()).getBlock() instanceof LabBarrierDoorBlock ? pos.below() : pos;
        BlockState baseState = level.getBlockState(base);
        boolean opening = !baseState.getValue(OPEN);
        if (opening) {
            LabAirlockPanelEntity panel = LabAirlockPanelEntity.findPanel(level, base);
            if (baseState.getValue(LOCKED) || panel == null || !panel.canOpenInternalDoor()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.lab_airlock_hatch_open"));
                return InteractionResult.FAIL;
            }
        }
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos p = base.above(dy);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabBarrierDoorBlock) {
                BlockState next = s.setValue(OPEN, opening);
                if (!opening) next = next.setValue(WATERLOGGED, false);
                level.setBlock(p, next, 3);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
