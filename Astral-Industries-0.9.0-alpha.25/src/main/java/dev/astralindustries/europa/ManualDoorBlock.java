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

/** 2x3 manual door leaves: opens from both sides at 0 FE; toggles the connected 2x3 cluster. */
public final class ManualDoorBlock extends Block implements SimpleWaterloggedBlock {
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty STATION_PANEL = net.minecraft.world.level.block.state.properties.IntegerProperty.create("station_panel",0,15);
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty SEAL_SOUTH = BooleanProperty.create("seal_south");
    // Only the laboratory corridor door opts into a dry south face.
    private static final VoxelShape SOUTH_FLUID_STOP = Block.box(0, 0, 15, 16, 16, 16);
    public ManualDoorBlock(Properties properties) {
        super(properties.dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(WATERLOGGED, false).setValue(SEAL_SOUTH, false).setValue(STATION_PANEL,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN, WATERLOGGED, SEAL_SOUTH, STATION_PANEL); }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        if (!s.getValue(OPEN)) return Shapes.block();
        return s.getValue(SEAL_SOUTH) && c == CollisionContext.empty() ? SOUTH_FLUID_STOP : Shapes.empty();
    }
    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Override public boolean canPlaceLiquid(net.minecraft.world.entity.LivingEntity user, BlockGetter level,
            BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return state.getValue(OPEN) && !state.getValue(WATERLOGGED) && fluid.isSame(Fluids.WATER);
    }
    @Override public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!state.getValue(OPEN) || state.getValue(WATERLOGGED) || !fluidState.is(FluidTags.WATER)) return false;
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(WATERLOGGED, true), 3);
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return true;
    }
    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level,
            net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        boolean open = !state.getValue(OPEN);
        BlockPos base = pos;
        for (int dy = -3; dy <= 3; dy++) {
            BlockPos p = pos.offset(0, dy, 0);
            if (level.getBlockState(p).getBlock() instanceof ManualDoorBlock) base = p;
        }
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -3; dy <= 3; dy++)
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (s.getBlock() instanceof ManualDoorBlock) {
                        BlockState next = s.setValue(OPEN, open);
                        if (!open) next = next.setValue(WATERLOGGED, false);
                        level.setBlock(p, next, 3);
                    }
                }
        return InteractionResult.SUCCESS;
    }
}
