package dev.astralindustries.industrial;

import dev.astralindustries.registry.Machines;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Cable route discovery for machine energy distribution (TA-02).
 *
 * <p>Each search is a breadth-first walk bounded by {@link IndustrialConfig#CABLE_SEARCH_LIMIT} cable
 * blocks, so one emitter can never scan an unbounded network per tick. Lightweight counters are kept so
 * the search cost can be measured in tests/profiling before any topology caching is introduced.
 */
final class EnergyRoutes {
    record Target(BlockPos pos, Direction face) {}

    /** Cumulative route-search counters since the last {@link #resetStats()}. */
    record Stats(long searches, long cableVisits, long targetsFound, int maxCablesVisited) {}

    private static final AtomicLong SEARCHES = new AtomicLong();
    private static final AtomicLong CABLE_VISITS = new AtomicLong();
    private static final AtomicLong TARGETS_FOUND = new AtomicLong();
    private static final AtomicLong MAX_CABLES_VISITED = new AtomicLong();

    static Stats snapshot() {
        return new Stats(SEARCHES.get(), CABLE_VISITS.get(), TARGETS_FOUND.get(),
                (int) MAX_CABLES_VISITED.get());
    }

    static void resetStats() {
        SEARCHES.set(0);
        CABLE_VISITS.set(0);
        TARGETS_FOUND.set(0);
        MAX_CABLES_VISITED.set(0);
    }

    record Search(Set<Target> targets,Map<BlockPos,BlockPos> parents,Set<BlockPos> pulsed) { void pulse(ServerLevel level,Target target){BlockPos p=target.pos().relative(target.face());while(parents.containsKey(p)&&pulsed.add(p)){ConduitVisual.pulse(level,p,1);p=parents.get(p);}} }
    static Search find(ServerLevel level, BlockPos source) {
        int maxCables = IndustrialConfig.CABLE_SEARCH_LIMIT.get();
        var targets = new LinkedHashSet<Target>();
        var visitedCables = new HashSet<BlockPos>();
        var frontier = new ArrayDeque<BlockPos>(); var parents=new HashMap<BlockPos,BlockPos>();
        frontier.add(source);
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.remove();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (next.equals(source) || !level.hasChunkAt(next)) continue;
                if (level.getBlockState(next).is(Machines.CABLE.get())) {
                    if (visitedCables.size() < maxCables && visitedCables.add(next)) {frontier.add(next);parents.put(next,current);}
                } else if (!level.getBlockState(next).isAir()) {
                    targets.add(new Target(next, direction.getOpposite()));
                }
            }
        }
        SEARCHES.incrementAndGet();
        CABLE_VISITS.addAndGet(visitedCables.size());
        TARGETS_FOUND.addAndGet(targets.size());
        MAX_CABLES_VISITED.accumulateAndGet(visitedCables.size(), Math::max);
        return new Search(targets,parents,new HashSet<>());
    }
}
