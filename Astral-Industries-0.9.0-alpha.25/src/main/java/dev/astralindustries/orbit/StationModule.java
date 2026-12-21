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
