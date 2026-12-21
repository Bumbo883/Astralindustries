package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

record LandingApproach(BlockPos pos, boolean module) {
    static final int HEIGHT = 52;

    Vec3 touchdown() {
        return Vec3.atBottomCenterOf(pos).add(0, module ? 0.01 : RocketLaunchPadBlock.DECK_HEIGHT + 0.01, 0);
    }

    boolean canTouchDown(ServerLevel level, BoardableRocketEntity vehicle) {
        return module ? validSurface(level, pos) && !occupied(level, pos, vehicle)
                : deck(level, pos, RocketItem.profile(vehicle.getItem()), vehicle) != null;
    }

    static LandingApproach deck(ServerLevel level, BlockPos pos, RocketProfile profile) {
        return deck(level, pos, profile, null);
    }

    private static LandingApproach deck(ServerLevel level, BlockPos pos, RocketProfile profile, BoardableRocketEntity vehicle) {
        if (pos == null || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos).is(Machines.ROCKET_LAUNCH_PAD.get())) return null;
        int radius = Math.max(1, RocketLaunchPadBlock.deckSize(profile) / 2);
        // A recorded deck can cross a chunk boundary in an otherwise unloaded destination.
        for (int dx : new int[]{-radius, radius}) {
            for (int dz : new int[]{-radius, radius}) level.getChunkAt(pos.offset(dx, 0, dz));
        }
        if (!RocketLaunchPadBlock.hasLaunchDeck(level, pos, profile)
                || !RocketLaunchPadBlock.hasCrewedClearance(level, pos, HEIGHT + 6, profile)
                || occupied(level, pos, vehicle, radius)) return null;
        return new LandingApproach(pos, false);
    }

    static LandingApproach alternateDeck(ServerLevel level, BlockPos blockedPad, BoardableRocketEntity vehicle) {
        RocketProfile profile = vehicle == null ? null : RocketItem.profile(vehicle.getItem());
        for (BlockPos pos : BlockPos.spiralAround(blockedPad, 6, Direction.EAST, Direction.SOUTH)) {
            LandingApproach candidate = deck(level, pos.immutable(), profile, vehicle);
            if (candidate != null) return candidate;
        }
        return null;
    }

    static BlockPos legacyPad(ServerLevel level) {
        BlockPos moonDeck = new BlockPos(0, 80, 0);
        if (FlightSite.at(level) == FlightSite.MOON && level.getBlockState(moonDeck).is(Machines.ROCKET_LAUNCH_PAD.get())) {
            return moonDeck;
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO).below();
    }

    static LandingApproach surface(ServerLevel level, BlockPos anchor) {
        return surface(level, anchor, null);
    }

    static LandingApproach surface(ServerLevel level, BlockPos anchor, BoardableRocketEntity vehicle) {
        // Spread probes near the target without loading an entire region.
        BlockPos flatAnchor = new BlockPos(anchor.getX(), 0, anchor.getZ());
        for (BlockPos probe : BlockPos.spiralAround(flatAnchor, 8, Direction.EAST, Direction.SOUTH)) {
            BlockPos column = flatAnchor.offset((probe.getX() - anchor.getX()) * 4, 0, (probe.getZ() - anchor.getZ()) * 4);
            if (!level.getWorldBorder().isWithinBounds(column)) continue;
            // On a first visit, a height query on its own can see an unloaded destination as empty.
            int top = level.getChunkAt(column).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            BlockPos pos = column.atY(top + 1);
            if (pos.getY() > level.getMinY() && validSurface(level, pos) && !occupied(level, pos, vehicle)) {
                return new LandingApproach(pos, true);
            }
        }
        return null;
    }

    static boolean validSurface(ServerLevel level, BlockPos pos) {
        if (pos.getY() <= level.getMinY() || !level.getBlockState(pos).isAir()
                || !RocketLaunchPadBlock.hasCrewedClearance(level, pos, HEIGHT + 4)) return false;
        for (BlockPos foot : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, -1, 1))) {
            var state = level.getBlockState(foot);
            if (!level.getWorldBorder().isWithinBounds(foot) || !state.isFaceSturdy(level, foot, Direction.UP)
                    || !state.getFluidState().isEmpty() || state.is(Blocks.MAGMA_BLOCK)
                    || state.is(Blocks.CACTUS) || !level.getBlockState(foot.above()).isAir()) return false;
        }
        return true;
    }

    private static boolean occupied(ServerLevel level, BlockPos pos, BoardableRocketEntity vehicle) {
        return occupied(level, pos, vehicle, 1);
    }

    private static boolean occupied(ServerLevel level, BlockPos pos, BoardableRocketEntity vehicle, int radius) {
        return !level.getEntitiesOfClass(BoardableRocketEntity.class, new AABB(pos).inflate(radius).expandTowards(0, HEIGHT, 0),
                rocket -> rocket != vehicle).isEmpty();
    }
}
