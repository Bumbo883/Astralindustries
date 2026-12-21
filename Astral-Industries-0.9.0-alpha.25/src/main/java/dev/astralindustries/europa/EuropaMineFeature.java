package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** PE-06.1 Ice Mining Facility, one chunk, flat ice verified before any write. */
public final class EuropaMineFeature extends Feature<NoneFeatureConfiguration> {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("europa_mine", EuropaMineFeature::new); }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private EuropaMineFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var level = ctx.level();
        if (dev.astralindustries.rocket.FlightSite.at(level.getLevel()) != dev.astralindustries.rocket.FlightSite.EUROPA) return false;
        if (level.getLevel() instanceof ServerLevel server && !server.structureManager().shouldGenerateStructures()) return false;
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        if (!EuropaStructureSites.isMineChunk(level.getSeed(), cx, cz)) return false;
        int base = EuropaStructureSites.flatBase(level, o, 13, 11);
        if (base < 0) return false;
        // entrance profile from heights captured before any write (verify-then-build stays atomic)
        int[][] heights = new int[13][4];
        for (int x = 4; x <= 8; x++)
            for (int z = 11; z <= 14; z++)
                heights[x][z - 11] = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, o.getX() + x, o.getZ() + z);
        if (!EuropaStructureSites.entranceWalkable(base, heights, 5, 7)) return false;
        buildLayout(level, o, base, heights);
        LOGGER.info("Europa mine generated at {} (base {}, seed {})", o.toShortString(), base, level.getSeed());
        return true;
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base) {
        buildLayout(level, o, base, null);
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base, int[][] apronHeights) {
        var pb = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        var dark = Blocks.DEEPSLATE.defaultBlockState();
        // platform + interior floor
        for (int x = 0; x < 13; x++)
            for (int z = 0; z < 11; z++)
                set(level, o, x, base, z, (x == 0 || x == 12 || z == 0 || z == 10) ? Blocks.PACKED_ICE.defaultBlockState() : pb);
        // hall walls (4 high), south door 3x3
        for (int y = base + 1; y <= base + 4; y++) {
            for (int x = 0; x <= 12; x++)
                for (int z : new int[]{0, 10}) {
                    if (z == 10 && x >= 5 && x <= 7 && y <= base + 3) continue;
                    set(level, o, x, y, z, (y == base + 4) ? Blocks.COPPER_BLOCK.defaultBlockState() : pb);
                }
            for (int z = 1; z <= 9; z++)
                for (int x : new int[]{0, 12})
                    set(level, o, x, y, z, (y == base + 4) ? Blocks.COPPER_BLOCK.defaultBlockState() : pb);
        }
        for (int x = 0; x <= 12; x++)
            for (int z = 0; z <= 10; z++) set(level, o, x, base + 5, z, Blocks.COPPER_BLOCK.defaultBlockState());
        // vestibule 5x4
        for (int x = 4; x <= 8; x++)
            for (int z = 6; z <= 9; z++)
                for (int y = base + 1; y <= base + 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
        chest(level, new BlockPos(o.getX() + 4, base + 1, o.getZ() + 8), Direction.WEST, "chests/europa_mine_supplies");
        set(level, o, 8, base + 1, 6, Machines.MINE_PANEL.get().defaultBlockState());
        set(level, o, 6, base + 4, 7, Blocks.SEA_LANTERN.defaultBlockState());
        // facade letreiro + flanking lantern posts (R8 boards 1-2)
        EuropaStructureSites.wallSign(level, new BlockPos(o.getX() + 6, base + 4, o.getZ() + 10), Direction.SOUTH,
                new String[]{"MINA", "DE GELO"}, net.minecraft.world.item.DyeColor.WHITE);
        for (int x : new int[]{4, 8}) {
            set(level, o, x, base, 11, Blocks.IRON_BLOCK.defaultBlockState());
            set(level, o, x, base + 1, 11, Blocks.SEA_LANTERN.defaultBlockState());
        }
        // entrance ice apron from the pre-captured heights: 3 one-block bands (z 11..13)
        apron(level, o, base, 4, 8, 11, apronHeights);
        // seven one-block steps: z8 top at base, z2 at base-6 (x=8 stays solid: it is the
        // ramp's west wall; the vestibule and the extraction room already open the path)
        for (int i = 0; i < 7; i++) {
            int z = 8 - i;
            int walk = base - i;
            for (int x = 9; x <= 10; x++) {
                set(level, o, x, walk - 1, z, Blocks.IRON_BLOCK.defaultBlockState());
                for (int y = walk; y <= base + 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
        // extraction room 7x6, floor top base-6
        for (int x = 2; x <= 8; x++)
            for (int z = 0; z <= 5; z++) {
                set(level, o, x, base - 7, z, pb);
                for (int y = base - 6; y <= base - 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
                set(level, o, x, base - 2, z, Blocks.PACKED_ICE.defaultBlockState());
            }
        for (int y = base - 9; y <= base - 8; y++)
            for (int x = 2; x <= 8; x++)
                for (int z = 0; z <= 5; z++) set(level, o, x, y, z, dark);
        // drill, chest, exposed cryolite vein (4 blocks, diamond)
        set(level, o, 5, base - 6, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        set(level, o, 5, base - 5, 1, Blocks.IRON_BLOCK.defaultBlockState());
        chest(level, new BlockPos(o.getX() + 7, base - 6, o.getZ() + 1), Direction.WEST, "chests/europa_mine_extraction");
        for (int x = 4; x <= 5; x++)
            for (int y = base - 6; y <= base - 5; y++)
                set(level, o, x, y, 0, Machines.CRYOLITE_ORE.get().defaultBlockState());
        set(level, o, 6, base - 4, 1, Blocks.SEA_LANTERN.defaultBlockState());
        // tower/beacon 3x3, 14 tall: continuous IRON uprights at the four corners; per 3-row
        // section the dedicated brace blocks (one per face, oriented outward) draw the X of the
        // R8 boards with two thin inclined elements reaching the uprights; base ring and lantern
        // cap unchanged
        for (int y = base + 1; y <= base + 14; y++)
            for (int x : new int[]{10, 12})
                for (int z : new int[]{0, 2}) set(level, o, x, y, z, Blocks.IRON_BLOCK.defaultBlockState());
        for (int x = 10; x <= 12; x++) {
            set(level, o, x, base + 1, 0, Blocks.IRON_BLOCK.defaultBlockState());
            set(level, o, x, base + 1, 2, Blocks.IRON_BLOCK.defaultBlockState());
        }
        set(level, o, 10, base + 1, 1, Blocks.IRON_BLOCK.defaultBlockState());
        set(level, o, 12, base + 1, 1, Blocks.IRON_BLOCK.defaultBlockState());
        // dedicated brace blocks: one per face centre, oriented outward — the model's two thin
        // inclined elements draw the X across the section's face at its outer plane, four ends on
        // the uprights; the X's stack tip-to-tip every two rows (the R8 board's rhythm) and the
        // top brace reaches base+12, narrowing the gap under the lantern
        for (int row = base + 2; row <= base + 12; row += 2) {
            set(level, o, 11, row, 2, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.SOUTH));
            set(level, o, 11, row, 0, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.NORTH));
            set(level, o, 10, row, 1, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.WEST));
            set(level, o, 12, row, 1, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.EAST));
        }
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 2; z++) set(level, o, x, base + 15, z, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, o, 11, base + 16, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 2; z++) set(level, o, x, base + 15, z, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, o, 11, base + 16, 1, Blocks.COPPER_BLOCK.defaultBlockState());
    }

    private static void set(WorldGenLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(o.getX() + x, y, o.getZ() + z), s, 3);
    }

    /** Entrance ice apron: three one-block bands descending outward, filled from the natural
     *  surface heights captured before any write (fills only, never carves; heights == null in
     *  test fixtures means the flat slab already is the apron). */
    private static void apron(WorldGenLevel level, BlockPos o, int base, int x0, int x1, int z0, int[][] heights) {
        if (heights == null) return;
        for (int x = x0; x <= x1; x++)
            for (int band = 0; band < 3; band++) {
                int top = base - band - 1;
                int h = heights[x][band];
                int z = z0 + band;
                for (int y = top; y >= h; y--)
                    if (level.getBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z)).isAir())
                        set(level, o, x, y, z, Blocks.PACKED_ICE.defaultBlockState());
            }
    }

    private static void chest(WorldGenLevel level, BlockPos p, Direction dir, String table) {
        level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir), 2);
        if (level.getBlockEntity(p) instanceof ChestBlockEntity c)
            c.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, table)), level.getRandom().nextLong());
    }
}
