package dev.astralindustries.rocket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Use an eligible deck or existing dry ground, never modify an Eventide save to land. */
final class EventideQaLanding {
    private static final BlockPos ROCK = new BlockPos(0,dev.astralindustries.eventide.EventideOutcrop.LANDING_Y,0);
    private static final BlockPos LEGACY = new BlockPos(0,97,0);
    private static final int LOCAL_RADIUS = 8;

    static LandingApproach prepare(ServerLevel level, BlockPos preferred, RocketProfile profile, BoardableRocketEntity vehicle) {
        if (FlightSite.at(level) != FlightSite.EVENTIDE) return null;
        // Explicit/owner-registered pads use the same deck, clearance and occupancy checks as all other worlds.
        LandingApproach deck = LandingApproach.deck(level, preferred, profile, vehicle);
        if (deck != null) return deck;
        for (int x : new int[]{-1,1}) for (int z : new int[]{-1,1}) level.getChunkAt(ROCK.offset(x,0,z));
        LandingApproach center = moduleAt(level, ROCK, vehicle);
        if (center != null) return center;
        if (level.getBlockState(LEGACY.below()).is(Blocks.POLISHED_DEEPSLATE)) {
            LandingApproach legacy = moduleAt(level, LEGACY, vehicle);
            if (legacy != null) return legacy;
        }
        LandingApproach nearby = localSurface(level, ROCK, vehicle);
        if (nearby != null) return nearby;
        // Existing bounded surface search: at most 32 blocks from the original outcrop.
        return LandingApproach.surface(level, ROCK, vehicle);
    }

    static LandingApproach localSurface(ServerLevel level, BlockPos anchor, BoardableRocketEntity vehicle) {
        // The dry outcrop is only a few blocks wide in places. Probe each column in the four
        // already loaded center chunks rather than skipping over an otherwise valid 3x3 berth.
        for (BlockPos probe : BlockPos.spiralAround(anchor, LOCAL_RADIUS, Direction.EAST, Direction.SOUTH)) {
            if (!level.getWorldBorder().isWithinBounds(probe)) continue;
            int top = level.getChunkAt(probe).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, probe.getX(), probe.getZ());
            LandingApproach nearby = moduleAt(level, probe.atY(top + 1), vehicle);
            if (nearby != null) return nearby;
        }
        return null;
    }

    private static LandingApproach moduleAt(ServerLevel level, BlockPos pos, BoardableRocketEntity vehicle) {
        LandingApproach approach = new LandingApproach(pos, true);
        return approach.canTouchDown(level, vehicle) ? approach : null;
    }
}

