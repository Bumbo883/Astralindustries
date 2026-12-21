package dev.astralindustries.industrial;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class FluidPipeBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final int MAX_PIPES = 64;
    private static final int TRANSFER_INTERVAL = 5;
    private static final int TRANSFER_AMOUNT = PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 5, 5, 16, 11, 11),
            Block.box(5, 0, 5, 11, 16, 11),
            Block.box(5, 5, 0, 11, 11, 16));

    public FluidPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, TRANSFER_INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, TRANSFER_INTERVAL);
        Direction output = state.getValue(FACING);
        BlockPos targetPos = pos.relative(output);
        if (!level.isLoaded(targetPos) || level.getBlockState(targetPos).is(this)) return;
        ResourceHandler<FluidResource> target = level.getCapability(Capabilities.Fluid.BLOCK, targetPos, output.getOpposite());
        if (target == null) return;

        // A pipe has one outgoing edge. Upstream paths reaching this terminal cannot form a cycle.
        ArrayDeque<Pipe> upstream = new ArrayDeque<>();
        upstream.add(new Pipe(pos, output));
        int remaining = TRANSFER_AMOUNT;
        int discovered = 1;
        while (remaining > 0 && !upstream.isEmpty()) {
            Pipe pipe = upstream.remove();
            for (Direction face : Direction.values()) {
                if (face == pipe.output()) continue;
                BlockPos neighborPos = pipe.pos().relative(face);
                if (!level.isLoaded(neighborPos) || neighborPos.equals(targetPos)) continue;
                Direction opposite = face.getOpposite();
                BlockState neighbor = level.getBlockState(neighborPos);
                if (neighbor.is(this)) {
                    if (discovered < MAX_PIPES && neighbor.getValue(FACING) == opposite) {
                        upstream.add(new Pipe(neighborPos, opposite));
                        discovered++;
                    }
                    continue;
                }
                ResourceHandler<FluidResource> source = level.getCapability(Capabilities.Fluid.BLOCK, neighborPos, opposite);
                if (source == null || source == target) continue;
                remaining -= ResourceHandlerUtil.move(source, target, fluid -> true, remaining, null);
                if (remaining == 0) break;
            }
        }
    }

    private record Pipe(BlockPos pos, Direction output) {}
}
