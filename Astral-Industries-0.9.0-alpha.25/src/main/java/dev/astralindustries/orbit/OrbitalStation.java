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
    /** A03 inc. 3: station layout relative to an origin; DEFAULT reproduces the legacy fixed station exactly. */
    public record Layout(BlockPos origin) {
        public BlockPos core() { return origin; }
        public BlockPos dock() { return origin.offset(4, 1, 4); }
        public BlockPos end() { return origin.offset(13, 8, 13); }
        public BlockPos battery() { return origin.offset(12, 3, 10); }
        public BlockPos wingStart() { return origin.offset(1, 0, 14); }
        public BlockPos solarReceiver() { return wingStart().offset(11, 3, 9); }
    }

    public static boolean exists(ServerLevel level, Layout layout) {
        return level.getBlockState(layout.core()).is(Blocks.BEDROCK)
                && level.getBlockState(layout.dock()).is(Machines.ROCKET_LAUNCH_PAD.get());
    }
    public static final Layout DEFAULT = new Layout(new BlockPos(1, 79, 1));
    public static final BlockPos DOCK = DEFAULT.dock();
    private static final int DOCK_RADIUS = 3;
    static final BlockPos WING_START = DEFAULT.wingStart();
    public static final BlockPos SOLAR_RECEIVER = DEFAULT.solarReceiver();

    /** Provision the initial station only on an untouched site inside a single chunk. */
    public static BlockPos prepare(ServerLevel level) { return prepare(level, false); }

    static BlockPos preparePlanetary(ServerLevel level) { return prepare(level, true); }

    static BlockPos preparePlanetary(ServerLevel level, Layout layout) { return prepare(level, true, layout); }

    public static BlockPos prepareDock(ServerLevel level, boolean planetary, int requiredSide) {
        return prepareDock(level, planetary, requiredSide, DEFAULT);
    }

    public static BlockPos prepareDock(ServerLevel level, boolean planetary, int requiredSide, Layout layout) {
        BlockPos pos = planetary ? layout.dock() : prepare(level, layout);
        if (pos != null && requiredSide > 3 && level.getBlockState(layout.core()).is(Blocks.BEDROCK)) {
            expandLegacyDock(level, planetary, layout);
        }
        return pos;
    }

    private static void expandLegacyDock(ServerLevel level, boolean planetary, Layout layout) {
        var pad = Machines.ROCKET_LAUNCH_PAD.get();
        BlockPos dock = layout.dock();
        for (BlockPos pos : BlockPos.betweenClosed(dock.offset(-1, 0, -1), dock.offset(1, 0, 1))) {
            if (!level.getBlockState(pos).is(pad)) return;
        }
        BlockPos oldFixture = planetary ? dock.offset(-3, 0, 2) : dock.south(3);
        BlockPos newFixture = planetary ? StationModule.STORAGE.mount(layout) : dock.south(4);
        var originalFixture = level.getBlockState(oldFixture);
        boolean moveFixture = originalFixture.is(planetary ? Blocks.IRON_BLOCK : Machines.STATION_REFUELER.get());
        if (moveFixture && !level.getBlockState(newFixture).isAir()) return;

        // Only fill unused deck space and relocate the one known fixture in the original layout.
        for (BlockPos pos : BlockPos.betweenClosed(dock.offset(-DOCK_RADIUS, 0, -DOCK_RADIUS),
                dock.offset(DOCK_RADIUS, 0, DOCK_RADIUS))) {
            var state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(pad) && !(moveFixture && pos.equals(oldFixture))) return;
            if (!level.getBlockState(pos.above()).isAir()) return;
        }
        if (moveFixture) place(level, newFixture, originalFixture);
        fillDock(level, layout);
    }

    private static void fillDock(ServerLevel level, Layout layout) {
        BlockPos dock = layout.dock();
        for (BlockPos pos : BlockPos.betweenClosed(dock.offset(-DOCK_RADIUS, 0, -DOCK_RADIUS),
                dock.offset(DOCK_RADIUS, 0, DOCK_RADIUS))) {
            if (!level.getBlockState(pos).is(Machines.ROCKET_LAUNCH_PAD.get())) {
                place(level, pos, Machines.ROCKET_LAUNCH_PAD.get().defaultBlockState());
            }
        }
    }

    private static BlockPos prepare(ServerLevel level, boolean planetary) {
        return prepare(level, planetary, DEFAULT);
    }

    private static BlockPos prepare(ServerLevel level, Layout layout) {
        return prepare(level, false, layout);
    }

    private static BlockPos prepare(ServerLevel level, boolean planetary, Layout layout) {
        BlockPos origin = layout.origin();
        if (level.getBlockState(layout.core()).is(Blocks.BEDROCK)) {
            return level.getBlockState(layout.dock()).is(Machines.ROCKET_LAUNCH_PAD.get()) ? layout.dock() : null;
        }
        if (!free(level, layout.core(), layout.end())) return null;

        for (BlockPos pos : BlockPos.betweenClosed(layout.core(), origin.offset(13, 0, 13))) {
            int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ();
            if ((dx == 13 && (dz == 0 || dz == 13)) || (dx == 0 && dz == 13)) continue;
            boolean perimeter = pos.getX() == origin.getX() || pos.getX() == origin.getX() + 13
                    || pos.getZ() == origin.getZ() || pos.getZ() == origin.getZ() + 13;
            place(level, pos, perimeter ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                    : Blocks.SMOOTH_STONE.defaultBlockState());
        }
        fillDock(level, layout);
        if (planetary) {
            for (var module : StationModule.values()) place(level, module.mount(layout), Blocks.IRON_BLOCK.defaultBlockState());
            for (BlockPos light : new BlockPos[]{origin.offset(2, 0, 2), origin.offset(6, 0, 2), origin.offset(9, 0, 9)}) {
                place(level, light, Blocks.SEA_LANTERN.defaultBlockState());
            }
        } else {
            place(level, layout.dock().south(DOCK_RADIUS + 1), Machines.STATION_REFUELER.get().defaultBlockState());
            for (var module : StationModule.values()) place(level, module.earthMount(layout), Blocks.IRON_BLOCK.defaultBlockState());
        }
        // Chamfered six-by-seven habitat with a continuous panoramic belt, full airtight blocks.
        for (int x = 7; x <= 13; x++) for (int z = 8; z <= 13; z++) {
            boolean xEdge = x == 7 || x == 13;
            boolean zEdge = z == 8 || z == 13;
            if (xEdge && zEdge) continue;
            boolean bevel = (x == 8 || x == 12) && (z == 9 || z == 12);
            boolean rim = xEdge || zEdge || bevel;
            for (int y = 1; y <= 5; y++) {
                if (y == 1 || y == 5 || rim) {
                    var material = bevel ? Blocks.POLISHED_DEEPSLATE
                            : rim && (y == 3 || y == 4) ? Blocks.CYAN_STAINED_GLASS : Blocks.SMOOTH_QUARTZ;
                    place(level, origin.offset(x, y, z), material.defaultBlockState());
                }
            }
        }
        // Continuous corner seals make the octagonal outline an airtight room, not decorative holes.
        place(level, origin.offset(9, 4, 10), Blocks.SEA_LANTERN.defaultBlockState());
        place(level, origin.offset(11, 3, 10), Machines.PRESSURE_CONTROLLER.get().defaultBlockState());
        place(level, layout.battery(), Machines.BATTERY.get().defaultBlockState());
        if (level.getBlockEntity(layout.battery()) instanceof MachineEntity battery) {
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
        installDoor(level, origin.offset(9, 2, 8));
        crown(level, origin.offset(7, 5, 8), 7, 6);
        for (int x : new int[]{9, 12}) {
            place(level, origin.offset(x, 1, 3), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            place(level, origin.offset(x, 2, 3), Blocks.IRON_BARS.defaultBlockState());
            for (int z = 2; z <= 4; z++) place(level, origin.offset(x, 3, z), Machines.ORBITAL_SOLAR_PANEL.get().defaultBlockState());
        }
        for (int z : new int[]{1, 12}) for (int x : new int[]{1, 12})
            place(level, origin.offset(x, 0, z), Blocks.SEA_LANTERN.defaultBlockState());
        place(level, layout.core(), Blocks.BEDROCK.defaultBlockState());
        return layout.dock();
    }

    static boolean buildWing(ServerLevel level, BlockPos anchor) {
        BlockPos end = anchor.offset(11, 8, 13);
        if (!free(level, anchor, end)
                || !free(level, anchor.offset(-7, 1, 6), anchor.offset(-1, 3, 12))
                || !free(level, anchor.offset(12, 1, 6), anchor.offset(18, 3, 12))) return false;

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
        crown(level, anchor.offset(6, 5, 6), 5, 5);
        place(level, anchor.offset(10, 3, 8), Machines.PRESSURE_CONTROLLER.get().defaultBlockState());
        for (int z = 8; z <= 9; z++) {
            place(level, anchor.offset(11, 1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            place(level, anchor.offset(11, 2, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        place(level, anchor.offset(11, 3, 8), Machines.BATTERY.get().defaultBlockState());
        place(level, anchor.offset(11, 3, 9), Machines.ORBITAL_RECEIVER.get().defaultBlockState());
        // A roofed glazed passage from initial deck to the expansion dock.
        for (int z = 0; z <= 5; z++) {
            for (int x : new int[]{2, 5}) {
                place(level, anchor.offset(x, 1, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                place(level, anchor.offset(x, 2, z), Blocks.CYAN_STAINED_GLASS.defaultBlockState());
                place(level, anchor.offset(x, 3, z), stair(x == 2 ? Direction.EAST : Direction.WEST));
            }
            for (int x = 3; x <= 4; x++) place(level, anchor.offset(x, 3, z), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        }
        solarWing(level, anchor, -1);
        solarWing(level, anchor, 1);
        place(level, anchor, Blocks.IRON_BLOCK.defaultBlockState());
        return true;
    }

    private static void solarWing(ServerLevel level, BlockPos anchor, int sign) {
        int side = sign < 0 ? 0 : 11;
        for (int n = 1; n <= 7; n++) {
            int x = side + sign * n;
            place(level, anchor.offset(x, 2, 9), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            if (n < 2) continue;
            for (int z = 6; z <= 12; z++) {
                boolean frame = z == 6 || z == 12 || n == 2 || n == 7 || z == 9;
                place(level, anchor.offset(x, 3, z), frame ? Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState()
                        : Machines.ORBITAL_SOLAR_PANEL.get().defaultBlockState());
            }
            for (int z : new int[]{7, 11})
                place(level, anchor.offset(x, 2, z), Blocks.IRON_BARS.defaultBlockState());
        }
    }

    static BlockState stair(Direction toward) {
        return Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, toward);
    }

    // A full inner roof maintains pressure; the external stepped/stair shell gives a softer curve.
    private static void crown(ServerLevel level, BlockPos roof, int width, int depth) {
        for (int x = 0; x < width; x++) for (int z = 0; z < depth; z++) {
            boolean xEdge = x == 0 || x == width - 1;
            boolean zEdge = z == 0 || z == depth - 1;
            if (xEdge && zEdge) continue;
            BlockState material = xEdge ? stair(x == 0 ? Direction.EAST : Direction.WEST)
                    : zEdge ? stair(z == 0 ? Direction.SOUTH : Direction.NORTH)
                    : Blocks.SMOOTH_QUARTZ.defaultBlockState();
            place(level, roof.offset(x, 1, z), material);
        }
        for (int x = 2; x < width - 2; x++) for (int z = 2; z < depth - 2; z++)
            place(level, roof.offset(x, 2, z), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        place(level, roof.offset(width / 2, 2, depth / 2), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        place(level, roof.offset(width / 2, 3, depth / 2), Blocks.LIGHTNING_ROD.defaultBlockState());
        // Compact photoelectric surfaces integrated into both flanks.
        for (int x : new int[]{1, width - 2}) for (int z = 1; z < depth - 1; z++)
            place(level, roof.offset(x, 2, z), Machines.ORBITAL_SOLAR_PANEL.get().defaultBlockState());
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
