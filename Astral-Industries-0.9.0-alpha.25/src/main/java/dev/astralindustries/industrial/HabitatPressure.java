package dev.astralindustries.industrial;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;

final class HabitatPressure {
    static final int FE_PER_TICK = 1;
    private static final int HORIZONTAL_RADIUS = 4;
    private static final int VERTICAL_RADIUS = 2;
    private static final int MAX_AIR_CELLS = 147;
    private static final Volume LEAKING = new Volume(false, Set.of());

    record Volume(boolean sealed, Set<BlockPos> airCells) {}

    static Volume scan(ServerLevel level, BlockPos controller) {
        int minX = controller.getX() - HORIZONTAL_RADIUS;
        int maxX = controller.getX() + HORIZONTAL_RADIUS;
        int minY = controller.getY() - VERTICAL_RADIUS;
        int maxY = controller.getY() + VERTICAL_RADIUS;
        int minZ = controller.getZ() - HORIZONTAL_RADIUS;
        int maxZ = controller.getZ() + HORIZONTAL_RADIUS;

        var frontier = new ArrayDeque<BlockPos>();
        var airCells = new HashSet<BlockPos>();
        for (Direction direction : Direction.values()) {
            BlockPos adjacent = controller.relative(direction);
            if (!level.hasChunkAt(adjacent)) return LEAKING;
            BlockState state = level.getBlockState(adjacent);
            if (!isAirtight(level, adjacent, state)) frontier.add(adjacent);
        }
        if (frontier.isEmpty()) return LEAKING;

        while (!frontier.isEmpty()) {
            BlockPos current = frontier.remove();
            if (current.getX() <= minX || current.getX() >= maxX
                    || current.getY() <= minY || current.getY() >= maxY
                    || current.getZ() <= minZ || current.getZ() >= maxZ) return LEAKING;
            if (!airCells.add(current)) continue;
            if (airCells.size() > MAX_AIR_CELLS) return LEAKING;
            if (!level.getFluidState(current).isEmpty()) return LEAKING;

            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!level.hasChunkAt(next)) return LEAKING;
                BlockState state = level.getBlockState(next);
                if (!airCells.contains(next) && !isAirtight(level, next, state)) {
                    frontier.add(next);
                }
            }
        }
        return new Volume(true, Set.copyOf(airCells));
    }

    private static boolean isAirtight(ServerLevel level, BlockPos pos, BlockState state) {
        if ((state.is(Blocks.IRON_DOOR) || state.is(dev.astralindustries.mars.MarsDecor.DOOR.get())) && !state.getValue(DoorBlock.OPEN)) {
            boolean bottom = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
            BlockPos otherPos = bottom ? pos.above() : pos.below();
            if (!level.hasChunkAt(otherPos)) return false;
            BlockState other = level.getBlockState(otherPos);
            return other.is(state.getBlock()) && !other.getValue(DoorBlock.OPEN)
                    && other.getValue(DoorBlock.HALF) != state.getValue(DoorBlock.HALF)
                    && other.getValue(DoorBlock.FACING) == state.getValue(DoorBlock.FACING)
                    && other.getValue(DoorBlock.HINGE) == state.getValue(DoorBlock.HINGE);
        }
        return state.getFluidState().isEmpty() && Block.isShapeFullBlock(state.getCollisionShape(level, pos));
    }

    private HabitatPressure() {}
}

