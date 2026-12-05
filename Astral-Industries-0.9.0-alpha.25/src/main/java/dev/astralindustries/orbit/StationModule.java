package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public enum StationModule {
    STORAGE(2, 7, Direction.WEST),
    FUEL(13, 7, Direction.EAST),
    LABORATORY(7, 13, Direction.SOUTH);

    private final BlockPos origin;
    private final Direction axis;

    StationModule(int x, int z, Direction axis) {
        origin = new BlockPos(x, OrbitalStation.DOCK.getY(), z);
        this.axis = axis;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    // The storage mount moved to the edge of the station so the expansion keeps its original footprint.
    BlockPos mount() { return this == STORAGE ? origin.relative(axis) : origin; }
    boolean isMount(BlockPos pos) { return mount().equals(pos) || origin.equals(pos); }
    int mask() { return 1 << ordinal(); }

    private BlockPos at(int ahead, int across, int height) {
        return origin.relative(axis, ahead).relative(axis.getClockWise(), across).above(height);
    }

    boolean build(ServerLevel level) {
        var near = at(2, -3, -1);
        var far = at(9, 3, 4);
        if (!OrbitalStation.free(level, near, far)) return false;
        if (!level.getBlockState(at(1, 0, -1)).isFaceSturdy(level, at(1, 0, -1), Direction.UP)) return false;

        for (int forward = 2; forward <= 9; forward++) {
            for (int side = -3; side <= 3; side++) {
                boolean edge = Math.abs(side) == 3 || forward == 9;
                var pos = at(forward, side, -1);
                OrbitalStation.place(level, pos, (edge ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE).defaultBlockState());
                if (edge) OrbitalStation.place(level, pos.above(), Blocks.IRON_BARS.defaultBlockState());
            }
        }
        OrbitalStation.place(level, at(8, 0, 0), Blocks.SEA_LANTERN.defaultBlockState());
        switch (this) {
            case STORAGE -> {
                for (int side : new int[]{-2, 2}) {
                    for (int forward = 4; forward <= 7; forward++) {
                        OrbitalStation.place(level, at(forward, side, 0), Blocks.BARREL.defaultBlockState()
                                .setValue(BlockStateProperties.FACING, side < 0 ? axis.getClockWise() : axis.getCounterClockWise()));
                    }
                }
            }
            case FUEL -> {
                OrbitalStation.place(level, at(5, -2, 0), Machines.STATION_REFUELER.get().defaultBlockState());
                OrbitalStation.place(level, at(5, 2, 0), Machines.CRYOGENIC_REFUELER.get().defaultBlockState());
                OrbitalStation.place(level, at(7, -2, 0), Blocks.BARREL.defaultBlockState());
                OrbitalStation.place(level, at(7, 2, 0), Blocks.BARREL.defaultBlockState());
            }
            case LABORATORY -> {
                OrbitalStation.place(level, at(6, -2, 0), Machines.ORBITAL_REFINER.get().defaultBlockState());
                OrbitalStation.place(level, at(6, -1, 0), Machines.CABLE.get().defaultBlockState());
                OrbitalStation.place(level, at(6, 0, 0), Machines.GENERATOR.get().defaultBlockState());
                OrbitalStation.place(level, at(6, 2, 0), Blocks.BARREL.defaultBlockState());
                OrbitalStation.place(level, at(4, -2, 0), Blocks.CRAFTING_TABLE.defaultBlockState());
            }
        }
        return true;
    }
}
