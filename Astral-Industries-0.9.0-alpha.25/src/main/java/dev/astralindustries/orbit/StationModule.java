package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public enum StationModule {
    STORAGE(1, 1, 6, Direction.WEST),
    FUEL(12, 1, 6, Direction.EAST),
    LABORATORY(6, 1, 12, Direction.SOUTH);

    private final int dx;
    private final int dy;
    private final int dz;
    private final Direction axis;

    StationModule(int dx, int dy, int dz, Direction axis) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.axis = axis;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    BlockPos origin(OrbitalStation.Layout layout) { return layout.origin().offset(dx, dy, dz); }
    BlockPos origin() { return origin(OrbitalStation.DEFAULT); }

    // The storage mount moved to the edge of the station so the expansion keeps its original footprint.
    BlockPos mount(OrbitalStation.Layout layout) {
        BlockPos origin = origin(layout);
        return this == STORAGE ? origin.relative(axis) : origin;
    }
    BlockPos mount() { return mount(OrbitalStation.DEFAULT); }
    boolean isMount(BlockPos pos, OrbitalStation.Layout layout) {
        return mount(layout).equals(pos) || origin(layout).equals(pos);
    }
    boolean isMount(BlockPos pos) { return isMount(pos, OrbitalStation.DEFAULT); }
    int mask() { return 1 << ordinal(); }
    Direction earthAxis() { return this == LABORATORY ? Direction.NORTH : axis; }
    BlockPos earthOrigin(OrbitalStation.Layout layout) {
        return this == LABORATORY ? layout.origin().offset(10, 1, 1) : origin(layout);
    }
    BlockPos earthMount(OrbitalStation.Layout layout) {
        return earthOrigin(layout).relative(earthAxis());
    }

    private BlockPos at(BlockPos origin, Direction axis, int ahead, int across, int height) {
        return origin.relative(axis, ahead).relative(axis.getClockWise(), across).above(height);
    }

    boolean build(ServerLevel level) { return build(level, OrbitalStation.DEFAULT); }

    boolean build(ServerLevel level, OrbitalStation.Layout layout) {
        return build(level, layout, origin(layout), axis);
    }

    /** Free placement (A03 inc. 5): build extending from an arbitrary mount along the given axis. */
    boolean build(ServerLevel level, OrbitalStation.Layout layout, BlockPos origin, Direction axis) {
        var near = at(origin, axis, 2, -3, -1);
        var far = at(origin, axis, 9, 3, 4);
        if (!OrbitalStation.free(level, near, far)) return false;
        if (!level.getBlockState(at(origin, axis, 1, 0, -1)).isFaceSturdy(level, at(origin, axis, 1, 0, -1), Direction.UP)) return false;

        for (int forward = 2; forward <= 9; forward++) {
            for (int side = -3; side <= 3; side++) {
                boolean edge = Math.abs(side) == 3 || forward == 9;
                var pos = at(origin, axis, forward, side, -1);
                OrbitalStation.place(level, pos, (edge ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE).defaultBlockState());
                if (edge) OrbitalStation.place(level, pos.above(), Blocks.IRON_BARS.defaultBlockState());
            }
        }
        OrbitalStation.place(level, at(origin, axis, 8, 0, 0), Blocks.SEA_LANTERN.defaultBlockState());
        // Collar at the module mouth, with an unobstructed three-wide walkway.
        for (int side : new int[]{-2, 2}) {
            OrbitalStation.place(level, at(origin, axis, 2, side, 0), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            OrbitalStation.place(level, at(origin, axis, 2, side, 1), Blocks.CYAN_STAINED_GLASS.defaultBlockState());
            OrbitalStation.place(level, at(origin, axis, 2, side, 2), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        for (int side = -1; side <= 1; side++)
            OrbitalStation.place(level, at(origin, axis, 2, side, 2), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        // Barrel-like cross section: rounded roof, narrow ends and continuous observation band.
        for (int forward = 3; forward <= 9; forward++) for (int side = -3; side <= 3; side++) {
            boolean end = forward == 3 || forward == 9;
            if (end && Math.abs(side) == 3) continue;
            boolean rim = Math.abs(side) == 3 || end;
            if (rim) for (int h = 0; h <= 2; h++) {
                if (forward == 3 && Math.abs(side) <= 1 && h <= 1) continue;
                var material = h == 1 && !end && Math.abs(side) == 3
                        ? (this == LABORATORY ? Blocks.CYAN_STAINED_GLASS : this == FUEL ? Blocks.ORANGE_STAINED_GLASS : Blocks.GRAY_STAINED_GLASS)
                        : h == 0 && Math.abs(side) == 3 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_QUARTZ;
                OrbitalStation.place(level, at(origin, axis, forward, side, h), material.defaultBlockState());
            }
            if (Math.abs(side) == 3)
                OrbitalStation.place(level, at(origin, axis, forward, side, 3), OrbitalStation.stair(side < 0 ? axis.getClockWise() : axis.getCounterClockWise()));
            else if (end)
                OrbitalStation.place(level, at(origin, axis, forward, side, 3), OrbitalStation.stair(forward == 3 ? axis : axis.getOpposite()));
            else
                OrbitalStation.place(level, at(origin, axis, forward, side, 3), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            if (Math.abs(side) <= 1 && forward >= 4 && forward <= 8)
                OrbitalStation.place(level, at(origin, axis, forward, side, 4), (this == FUEL ? Blocks.CUT_COPPER_SLAB : this == STORAGE ? Blocks.POLISHED_DEEPSLATE_SLAB : Blocks.SMOOTH_QUARTZ_SLAB).defaultBlockState());
        }
        switch (this) {
            case STORAGE -> {
                for (int side : new int[]{-2, 2}) {
                    for (int forward = 4; forward <= 7; forward++) {
                        OrbitalStation.place(level, at(origin, axis, forward, side, 0), Blocks.BARREL.defaultBlockState()
                                .setValue(BlockStateProperties.FACING, side < 0 ? axis.getClockWise() : axis.getCounterClockWise()));
                    }
                }
            }
            case FUEL -> {
                OrbitalStation.place(level, at(origin, axis, 5, -2, 0), Machines.STATION_REFUELER.get().defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 5, 2, 0), Machines.CRYOGENIC_REFUELER.get().defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 7, -2, 0), Blocks.BARREL.defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 7, 2, 0), Blocks.BARREL.defaultBlockState());
            }
            case LABORATORY -> {
                OrbitalStation.place(level, at(origin, axis, 6, -2, 0), Machines.ORBITAL_REFINER.get().defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 6, -1, 0), Machines.CABLE.get().defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 6, 0, 0), Machines.GENERATOR.get().defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 6, 2, 0), Blocks.BARREL.defaultBlockState());
                OrbitalStation.place(level, at(origin, axis, 4, -2, 0), Blocks.CRAFTING_TABLE.defaultBlockState());
            }
        }
        return true;
    }
}
