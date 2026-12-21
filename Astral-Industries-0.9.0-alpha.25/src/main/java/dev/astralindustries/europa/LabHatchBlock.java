package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Frozen Laboratory external hatch (1x2 ceiling aperture over the antechamber): opens only
 *  through the lab panel interlock (internal barrier closed), closes freely. Waterloggable:
 *  while open, tunnel water held in the shaft waterlogs the cell instead of destroying the
 *  block; a closed hatch refuses liquid so shaft water can never cross into the antechamber. */
public final class LabHatchBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape CLOSED = Block.box(0, 12, 0, 16, 16, 16);
    private static final VoxelShape OPEN_FLUID_STOP = Block.box(0, 0, 0, 16, 1, 16);

    public LabHatchBlock(Properties properties) {
        super(properties.dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, WATERLOGGED);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(OPEN)) return CLOSED;
        // Fluid queries use the empty context: block the lower face without blocking swimmers.
        return context == CollisionContext.empty() ? OPEN_FLUID_STOP : Shapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CLOSED;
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
        if (!state.getValue(WATERLOGGED) && fluidState.is(FluidTags.WATER)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(WATERLOGGED, true), 3);
                level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
            }
            return true;
        }
        return false;
    }

    @Override
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks,
                                  BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState,
                                  net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos base = level.getBlockState(pos.north()).getBlock() instanceof LabHatchBlock ? pos.north() : pos;
        BlockState baseState = level.getBlockState(base);
        boolean opening = !baseState.getValue(OPEN);
        if (opening) {
            LabAirlockPanelEntity panel = LabAirlockPanelEntity.findPanel(level, base);
            if (panel == null || !panel.canOpenHatch()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.lab_airlock_barrier_open"));
                return InteractionResult.FAIL;
            }
        }
        for (int dz = 0; dz <= 1; dz++) {
            BlockPos p = base.south(dz);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabHatchBlock) {
                BlockState next = s.setValue(OPEN, opening);
                if (!opening) next = next.setValue(WATERLOGGED, false);
                level.setBlock(p, next, 3);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
