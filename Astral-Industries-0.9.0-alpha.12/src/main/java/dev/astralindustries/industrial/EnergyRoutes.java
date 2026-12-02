package dev.astralindustries.industrial;

import dev.astralindustries.registry.Machines;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

final class EnergyRoutes {
    private static final int MAX_CABLES = 128;

    record Target(BlockPos pos, Direction face) {}

    static Set<Target> find(ServerLevel level, BlockPos source) {
        var targets = new LinkedHashSet<Target>();
        var visitedCables = new HashSet<BlockPos>();
        var frontier = new ArrayDeque<BlockPos>();
        frontier.add(source);
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.remove();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (next.equals(source) || !level.hasChunkAt(next)) continue;
                if (level.getBlockState(next).is(Machines.CABLE.get())) {
                    if (visitedCables.size() < MAX_CABLES && visitedCables.add(next)) frontier.add(next);
                } else if (!level.getBlockState(next).isAir()) {
                    targets.add(new Target(next, direction.getOpposite()));
                }
            }
        }
        return targets;
    }
}
