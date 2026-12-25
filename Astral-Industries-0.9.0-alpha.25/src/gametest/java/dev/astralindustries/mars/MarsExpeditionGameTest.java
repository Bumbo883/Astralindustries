package dev.astralindustries.mars;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.OrbitalProgress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-05 Mars R1: registry/objective wiring plus one on-foot route test per expedition site. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class MarsExpeditionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_expeditions"),
                    (Consumer<GameTestHelper>) MarsExpeditionGameTest::verify);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_station_route"),
                    (Consumer<GameTestHelper>) helper -> verifyRoute(helper, MarsExpeditions.Site.RESEARCH));
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_colony_route"),
                    (Consumer<GameTestHelper>) helper -> verifyRoute(helper, MarsExpeditions.Site.COLONY));
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_observatory_route"),
                    (Consumer<GameTestHelper>) helper -> verifyRoute(helper, MarsExpeditions.Site.OBSERVATORY));
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_excavation_route"),
                    (Consumer<GameTestHelper>) helper -> verifyRoute(helper, MarsExpeditions.Site.EXCAVATION));
        });
    }

    private static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var structures = registries.lookupOrThrow(Registries.STRUCTURE);
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var marsHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars")));
        var fieldsHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_hematite_fields")));
        var resources = level.getServer().getResourceManager();

        for (var site : MarsExpeditions.Site.values()) {
            var structure = structures.getOrThrow(site.key()).value();
            helper.assertTrue(structure.biomes().contains(marsHolder) && structure.biomes().contains(fieldsHolder),
                    site.key().identifier() + " must generate in both Mars biomes");
            var set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, site.key().identifier())).value();
            helper.assertTrue(set.structures().stream()
                            .anyMatch(entry -> site.key().equals(entry.structure().unwrapKey().orElse(null))),
                    site.key().identifier() + " must be listed in its structure set");
            helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
                            "structure/" + site.key().identifier().getPath() + "_r1.nbt")).isPresent(),
                    site.key().identifier() + " template resource must exist");
        }

        // New ores: diamond tier tag plus Silk Touch / Fortune loot.
        var diamondTag = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("needs_diamond_tool"));
        var tagged = registries.lookupOrThrow(Registries.BLOCK).getTagOrEmpty(diamondTag);
        for (String ore : List.of("martian_silica_ore", "martian_titanium_ore")) {
            var oreId = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, ore);
            boolean found = false;
            for (var h : tagged) {
                if (h.unwrapKey().isPresent() && oreId.equals(h.unwrapKey().get().identifier())) found = true;
            }
            helper.assertTrue(found, ore + " must require diamond tier");
            var loot = resources.getResource(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
                    "loot_table/blocks/" + ore + ".json"));
            helper.assertTrue(loot.isPresent(), ore + " loot table must exist");
            String content;
            try {
                content = new String(loot.get().open().readAllBytes(), StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Could not read " + ore + " loot table", e);
            }
            helper.assertTrue(content.contains("silk_touch") && content.contains("ore_drops"),
                    ore + " loot must support Silk Touch and Fortune");
        }

        // Objective bits persist per player.
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 4; i++) OrbitalProgress.completeMars(player, i);
        helper.assertValueEqual(OrbitalProgress.marsBitmask(player), 0b1111, "All four Mars expedition bits must persist");
        helper.assertValueEqual(MarsJourney.next(0), MarsJourney.SURVEY, "Survey is first");
        helper.assertValueEqual(MarsJourney.next(0b1111), MarsJourney.SURVEY, "Original bits survive and only survey remains");
        helper.assertTrue(!MarsJourney.completed(0b1111), "Four bits are not the entire new journey");
        OrbitalProgress.completeMars(player, MarsJourney.SURVEY);
        OrbitalProgress.completeMars(player, MarsJourney.SURVEY);
        helper.assertValueEqual(OrbitalProgress.marsBitmask(player), MarsJourney.ALL, "Survey is idempotent");
        helper.assertTrue(MarsJourney.completed(OrbitalProgress.marsBitmask(player)), "Five objectives complete the journey");
        helper.assertValueEqual(MarsJourney.next(MarsJourney.ALL), -1, "No next destination after completion");
        helper.assertValueEqual(MarsJourney.next(1<<MarsJourney.SURVEY),0,"Research follows survey");

        verifyConsoleBinding(helper, MarsExpeditions.Site.RESEARCH);
        helper.succeed();
    }

    private static void verifyConsoleBinding(GameTestHelper helper, MarsExpeditions.Site site) {
        var level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, 0, 0));
        var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(site.key()).value();
        var element = StructurePoolElement.single(AstralIndustries.MOD_ID + ":"
                        + site.key().identifier().getPath() + "_r1")
                .apply(StructureTemplatePool.Projection.RIGID);
        var box = element.getBoundingBox(level.getStructureManager(), origin, Rotation.NONE);
        var piece = new PoolElementStructurePiece(level.getStructureManager(), element, origin, 1, Rotation.NONE, box,
                JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        var start = new StructureStart(structure, ChunkPos.containing(origin), 0,
                new PiecesContainer(List.of(piece)));
        int[] console = site.consoleCells[0];
        BlockPos consolePos = origin.offset(console[0], console[1], console[2]);
        helper.assertTrue(site.isConsole(start, consolePos), "Research console cell must bind to its structure start");
        helper.assertFalse(site.isConsole(start, consolePos.offset(2, 0, 0)),
                "A neighbouring block must not bind as the research console");
    }

    private static int[] startOf(MarsExpeditions.Site site) {
        return switch (site) {
            case RESEARCH -> new int[]{12, 1, 16};
            case COLONY -> new int[]{16, 16, 38};
            case OBSERVATORY -> new int[]{11, 4, 25};
            case EXCAVATION -> new int[]{10, 28, 13};
        };
    }

    private static int[] chestOf(MarsExpeditions.Site site) {
        return switch (site) {
            case RESEARCH -> new int[]{5, 3, 9};
            case COLONY -> new int[]{21, 3, 12};
            case OBSERVATORY -> new int[]{19, 11, 12};
            case EXCAVATION -> new int[]{19, 4, 19};
        };
    }

    private static void verifyRoute(GameTestHelper helper, MarsExpeditions.Site site) {
        var level = helper.getLevel();
        var templates = level.getStructureManager();
        BlockPos origin = helper.absolutePos(new BlockPos(0, 0, 0));
        var template = templates.getOrCreate(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
                site.key().identifier().getPath() + "_r1"));
        var templateSize = template.getSize();
        // Test areas pack tightly: clear the footprint before and after so neighbours cannot
        // stomp this route (or be stomped by it).
        clearBox(helper, origin.offset(-1, -1, -1), origin.offset(templateSize.getX(), templateSize.getY(), templateSize.getZ()));
        boolean placed = template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.getRandom(), 2);
        helper.assertTrue(placed, site.key().identifier() + " template must place into the world");

        int[] console = site.consoleCells[0];
        BlockPos consolePos = origin.offset(console[0], console[1], console[2]);
        helper.assertTrue(level.getBlockState(consolePos).is(site.console),
                site.key().identifier() + " console block must sit at its template cell");
        int[] chestCell = chestOf(site);
        BlockPos chestPos = origin.offset(chestCell[0], chestCell[1], chestCell[2]);
        helper.assertTrue(level.getBlockState(chestPos).is(Blocks.CHEST),
                site.key().identifier() + " chest block must sit at its template cell");
        var chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        helper.assertValueEqual(chest.getLootTable(), ResourceKey.create(Registries.LOOT_TABLE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
                                "chests/" + site.key().identifier().getPath())),
                site.key().identifier() + " chest must bind its Mars loot table");

        if (site == MarsExpeditions.Site.RESEARCH) {
            helper.assertTrue(level.getBlockState(origin.offset(13, 3, 14)).is(Blocks.POLISHED_DEEPSLATE),
                    "Station airlock side column must be sealed");
            helper.assertTrue(level.getBlockState(origin.offset(11, 3, 14)).is(Blocks.IRON_DOOR),
                    "Station airlock doors must exist");
        }
        if (site == MarsExpeditions.Site.OBSERVATORY) {
            helper.assertTrue(level.getBlockState(origin.offset(11, 11, 19)).isAir(),
                    "Observatory stair headroom at the platform must be open");
            helper.assertTrue(level.getBlockState(origin.offset(11, 5, 25)).isAir(),
                    "Observatory stair foot headroom must be open");
            for (int[] cell : new int[][]{{11, 10, 19}, {11, 11, 18}, {11, 11, 16}, {11, 11, 15}}) {
                BlockPos p = origin.offset(cell[0], cell[1], cell[2]);
                helper.assertTrue(standable(helper, p),
                        "Observatory route cell " + p + " must be standable " + describe(helper, p));
            }
        }
        if (site == MarsExpeditions.Site.COLONY) {
            helper.assertTrue(level.getBlockState(origin.offset(16, 15, 38)).is(Blocks.POLISHED_ANDESITE),
                    "Colony patio slab must sit at portal level");
            helper.assertTrue(level.getBlockState(origin.offset(16, 17, 38)).isAir(),
                    "Colony patio walking space must be open");
        }
        if (site == MarsExpeditions.Site.EXCAVATION) {
            helper.assertTrue(level.getBlockState(origin.offset(16, 26, 27)).is(Blocks.POLISHED_ANDESITE),
                    "Excavation south apron slab must sit at terrain level");
            helper.assertTrue(level.getBlockState(origin.offset(13, 29, 24)).is(Blocks.OCHRE_FROGLIGHT),
                    "Excavation patio gate lamp must sit on the railing");
        }

        var size = template.getSize();
        int[] start = startOf(site);
        var visited = walk(helper, origin, size.getX(), size.getY(), size.getZ(),
                origin.offset(start[0], start[1], start[2]));
        helper.assertTrue(near(visited, consolePos), site.key().identifier() + " console must be reachable on foot");
        helper.assertTrue(near(visited, chestPos), site.key().identifier() + " chest must be reachable on foot");
        if (site == MarsExpeditions.Site.EXCAVATION) {
            helper.assertTrue(near(visited, origin.offset(20, 11, 20)),
                    "Excavation middle level must be reachable on the three-level route");
        }
        clearBox(helper, origin.offset(-1, -1, -1), origin.offset(templateSize.getX(), templateSize.getY(), templateSize.getZ()));
        helper.succeed();
    }

    private static void clearBox(GameTestHelper helper, BlockPos from, BlockPos to) {
        var level = helper.getLevel();
        var air = Blocks.AIR.defaultBlockState();
        for (int x = from.getX(); x <= to.getX(); x++) {
            for (int y = from.getY(); y <= to.getY(); y++) {
                for (int z = from.getZ(); z <= to.getZ(); z++) {
                    level.setBlock(new BlockPos(x, y, z), air, 2);
                }
            }
        }
    }

    private static String describe(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var reg = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        return "feet=" + reg.getKey(level.getBlockState(pos).getBlock())
                + " below=" + reg.getKey(level.getBlockState(pos.below()).getBlock())
                + " above=" + reg.getKey(level.getBlockState(pos.above()).getBlock());
    }

    private static boolean standable(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var feet = level.getBlockState(pos);
        var above = level.getBlockState(pos.above());
        boolean feetPass = feet.getCollisionShape(level, pos).isEmpty() || feet.is(Blocks.IRON_DOOR);
        boolean stairOrSlab = feet.getBlock() instanceof StairBlock || feet.getBlock() instanceof SlabBlock;
        boolean ground = !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() || stairOrSlab;
        boolean headPass = above.getCollisionShape(level, pos.above()).isEmpty() || above.is(Blocks.IRON_DOOR);
        return (feetPass || stairOrSlab) && ground && headPass;
    }

    private static Set<BlockPos> walk(GameTestHelper helper, BlockPos origin, int sx, int sy, int sz, BlockPos start) {
        helper.assertTrue(standable(helper, start), "Route start cell must be standable at " + start + " " + describe(helper, start));
        var min = origin.offset(-2, -2, -2);
        var max = origin.offset(sx + 1, sy + 1, sz + 1);
        var visited = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        visited.add(start);
        queue.add(start);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            BlockPos cur = queue.poll();
            for (int[] dir : dirs) {
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos next = cur.offset(dir[0], dy, dir[1]);
                    if (next.getX() < min.getX() || next.getY() < min.getY() || next.getZ() < min.getZ()
                            || next.getX() > max.getX() || next.getY() > max.getY() || next.getZ() > max.getZ()) continue;
                    if (visited.contains(next) || !standable(helper, next)) continue;
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private static boolean near(Set<BlockPos> visited, BlockPos target) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= 1 && visited.contains(target.offset(dx, dy, dz))) return true;
        }
        return false;
    }
}

