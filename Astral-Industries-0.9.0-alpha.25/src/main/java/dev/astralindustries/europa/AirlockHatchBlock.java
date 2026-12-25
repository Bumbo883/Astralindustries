package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.tags.FluidTags;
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

/** Europa airlock hatch (1x2 in the chamber floor): opens only through panel validation (R2), closes freely.
 *  Waterloggable: while open inside the flooded chamber, flowing water WATERLOGS the cell instead of
 *  destroying the block (empty collision makes a plain block fluid-replaceable). Collision stays empty
 *  when open so the 1x2 gap remains swimmable; the interaction shape stays clickable so the player can close it. */
public final class AirlockHatchBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape CLOSED = Block.box(0, 12, 0, 16, 16, 16); // flush with adjacent walking floor

    public AirlockHatchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, WATERLOGGED);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : CLOSED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CLOSED; // interaction outline stays reachable in both states
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** Accept flowing/source water only while the hatch is OPEN: a closed hatch seals the aperture,
     *  so water in the shaft below can never cross into the chamber (even after a reload). */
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
        BlockPos base = level.getBlockState(pos.north()).getBlock() instanceof AirlockHatchBlock ? pos.north() : pos;
        BlockState baseState = level.getBlockState(base);
        boolean opening = !baseState.getValue(OPEN);
        if (opening) {
            AirlockPanelEntity panel = AirlockSupport.findPanel(level, base);
            if (panel == null || !panel.canOpenHatch()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.airlock_doors_open"));
                return InteractionResult.FAIL;
            }
        }
        for (int dz = 0; dz <= 1; dz++) {
            BlockPos p = base.south(dz);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof AirlockHatchBlock) {
                BlockState next = s.setValue(OPEN, opening);
                if (!opening) next = next.setValue(WATERLOGGED, false); // closing clears the aperture water
                level.setBlock(p, next, 3);
            }
        }
        return InteractionResult.SUCCESS;
    }
}

