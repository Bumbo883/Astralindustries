package dev.astralindustries.orbit;

import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class OrbitalStation {
    public static final BlockPos DOCK = new BlockPos(5, 80, 5);
    private static final int DOCK_RADIUS = 3;
    static final BlockPos WING_START = new BlockPos(2, 79, 15);
    public static final BlockPos SOLAR_RECEIVER = WING_START.offset(11, 3, 9);
    private static final BlockPos CORE = new BlockPos(1, 79, 1);
    private static final BlockPos END = new BlockPos(14, 84, 14);
    private static final BlockPos BATTERY = new BlockPos(13, 82, 11);

    /** Provision the initial station only on an untouched site inside a single chunk. */
    public static BlockPos prepare(ServerLevel level) { return prepare(level, false); }

    static BlockPos preparePlanetary(ServerLevel level) { return prepare(level, true); }

    public static BlockPos prepareDock(ServerLevel level, boolean planetary, int requiredSide) {
        BlockPos pos = planetary ? DOCK : prepare(level);
        if (pos != null && requiredSide > 3 && level.getBlockState(CORE).is(Blocks.BEDROCK)) {
            expandLegacyDock(level, planetary);
        }
        return pos;
    }

    private static void expandLegacyDock(ServerLevel level, boolean planetary) {
        var pad = Machines.ROCKET_LAUNCH_PAD.get();
        for (BlockPos pos : BlockPos.betweenClosed(DOCK.offset(-1, 0, -1), DOCK.offset(1, 0, 1))) {
            if (!level.getBlockState(pos).is(pad)) return;
        }
        BlockPos oldFixture = planetary ? DOCK.offset(-3, 0, 2) : DOCK.south(3);
        BlockPos newFixture = planetary ? StationModule.STORAGE.mount() : DOCK.south(4);
        var originalFixture = level.getBlockState(oldFixture);
        boolean moveFixture = originalFixture.is(planetary ? Blocks.IRON_BLOCK : Machines.STATION_REFUELER.get());
        if (moveFixture && !level.getBlockState(newFixture).isAir()) return;

        // Only fill unused deck space and relocate the one known fixture in the original layout.
        for (BlockPos pos : BlockPos.betweenClosed(DOCK.offset(-DOCK_RADIUS, 0, -DOCK_RADIUS),
                DOCK.offset(DOCK_RADIUS, 0, DOCK_RADIUS))) {
            var state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(pad) && !(moveFixture && pos.equals(oldFixture))) return;
            if (!level.getBlockState(pos.above()).isAir()) return;
        }
        if (moveFixture) place(level, newFixture, originalFixture);
        fillDock(level);
    }

    private static void fillDock(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(DOCK.offset(-DOCK_RADIUS, 0, -DOCK_RADIUS),
                DOCK.offset(DOCK_RADIUS, 0, DOCK_RADIUS))) {
            if (!level.getBlockState(pos).is(Machines.ROCKET_LAUNCH_PAD.get())) {
                place(level, pos, Machines.ROCKET_LAUNCH_PAD.get().defaultBlockState());
            }
        }
    }

    private static BlockPos prepare(ServerLevel level, boolean planetary) {
        if (level.getBlockState(CORE).is(Blocks.BEDROCK)) {
            return level.getBlockState(DOCK).is(Machines.ROCKET_LAUNCH_PAD.get()) ? DOCK : null;
        }
        if (!free(level, CORE, END)) return null;

        for (BlockPos pos : BlockPos.betweenClosed(CORE, new BlockPos(14, 79, 14))) {
            boolean perimeter = pos.getX() == 1 || pos.getX() == 14 || pos.getZ() == 1 || pos.getZ() == 14;
            place(level, pos, perimeter ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                    : Blocks.SMOOTH_STONE.defaultBlockState());
        }
        fillDock(level);
        if (planetary) {
            for (var module : StationModule.values()) place(level, module.mount(), Blocks.IRON_BLOCK.defaultBlockState());
            for (BlockPos light : new BlockPos[]{new BlockPos(3, 79, 3), new BlockPos(7, 79, 3), new BlockPos(10, 79, 8)}) {
                place(level, light, Blocks.SEA_LANTERN.defaultBlockState());
            }
        } else {
            place(level, DOCK.south(DOCK_RADIUS + 1), Machines.STATION_REFUELER.get().defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(8, 80, 9), new BlockPos(12, 84, 13))) {
            boolean rim = pos.getX() == 8 || pos.getX() == 12 || pos.getZ() == 9 || pos.getZ() == 13;
            if (pos.getY() == 80 || pos.getY() == 84 || rim) {
                place(level, pos, rim && pos.getY() == 82 ? Blocks.CYAN_STAINED_GLASS.defaultBlockState()
                        : Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        place(level, new BlockPos(10, 83, 11), Blocks.SEA_LANTERN.defaultBlockState());
        place(level, new BlockPos(12, 82, 11), Machines.PRESSURE_CONTROLLER.get().defaultBlockState());
        place(level, BATTERY, Machines.BATTERY.get().defaultBlockState());
        if (level.getBlockEntity(BATTERY) instanceof MachineEntity battery) {
            int remaining = 16_000;
            while (remaining > 0) {
                try (Transaction tx = Transaction.openRoot()) {
                    int inserted = battery.energy().insert(remaining, tx);
                    if (inserted <= 0) break;
                    tx.commit();
                    remaining -= inserted;
                }
            }
        }
        installDoor(level, new BlockPos(10, 81, 9));
        place(level, CORE, Blocks.BEDROCK.defaultBlockState());
        return DOCK;
    }

    static boolean buildWing(ServerLevel level, BlockPos anchor) {
        BlockPos end = anchor.offset(11, 5, 13);
        if (!free(level, anchor, end)) return false;

        for (BlockPos pos : BlockPos.betweenClosed(anchor, anchor.offset(11, 0, 13))) {
            boolean edge = pos.getX() == anchor.getX() || pos.getX() == end.getX() || pos.getZ() == end.getZ();
            place(level, pos, edge ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(2, 1, 8), anchor.offset(4, 1, 10))) {
            place(level, pos, Machines.ROCKET_LAUNCH_PAD.get().defaultBlockState());
        }
        place(level, anchor.offset(3, 1, 12), Machines.STATION_REFUELER.get().defaultBlockState());
        place(level, anchor.offset(8, 1, 3), Machines.PLANETARY_CONTROLLER.get().defaultBlockState());

        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(6, 1, 6), anchor.offset(10, 5, 10))) {
            int x = pos.getX() - anchor.getX();
            int y = pos.getY() - anchor.getY();
            int z = pos.getZ() - anchor.getZ();
            boolean rim = x == 6 || x == 10 || z == 6 || z == 10;
            if (y == 1 || y == 5 || rim) {
                place(level, pos, rim && y == 3 ? Blocks.CYAN_STAINED_GLASS.defaultBlockState()
                        : Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        place(level, anchor.offset(8, 4, 8), Blocks.SEA_LANTERN.defaultBlockState());
        installDoor(level, anchor.offset(8, 2, 6));
        place(level, anchor.offset(10, 3, 8), Machines.PRESSURE_CONTROLLER.get().defaultBlockState());
        for (int z = 8; z <= 9; z++) {
            place(level, anchor.offset(11, 1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            place(level, anchor.offset(11, 2, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        place(level, anchor.offset(11, 3, 8), Machines.BATTERY.get().defaultBlockState());
        place(level, anchor.offset(11, 3, 9), Machines.ORBITAL_RECEIVER.get().defaultBlockState());
        place(level, anchor, Blocks.IRON_BLOCK.defaultBlockState());
        return true;
    }

    private static void installDoor(ServerLevel level, BlockPos door) {
        BlockState closed = Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        place(level, door, closed);
        place(level, door.above(), closed.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        place(level, door.offset(-1, 0, -1), button(Direction.NORTH));
        place(level, door.offset(-1, 0, 1), button(Direction.SOUTH));
    }

    private static BlockState button(Direction direction) {
        return Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }

    static boolean free(ServerLevel level, BlockPos start, BlockPos end) {
        if (!level.getWorldBorder().isWithinBounds(start) || !level.getWorldBorder().isWithinBounds(end)
                || level.isOutsideBuildHeight(start) || level.isOutsideBuildHeight(end)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(start, end)) {
            if (!level.getBlockState(pos).isAir()) return false;
        }
        return true;
    }

    static void place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    private OrbitalStation() {}
}
