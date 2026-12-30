package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-06.1 generation: deterministic anchoring, survey-site margin, biome injection and walkability. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaFissureGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        registerTest(event, "europa_fissure_anchor", EuropaFissureGameTest::anchor);
        registerTest(event, "europa_observatory_submerged", EuropaFissureGameTest::submerged);
        registerTest(event, "europa_fissure_biome_injection", EuropaFissureGameTest::biomeInjection);
        registerTest(event, "europa_fissure_walk", EuropaFissureGameTest::walk);
        registerTest(event, "europa_fissure_steps9", EuropaFissureGameTest::steps9);
        registerTest(event, "europa_fissure_reject", EuropaFissureGameTest::reject);
    }

    private static void registerTest(RegisterEvent event, String name, Consumer<GameTestHelper> fn) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, name), fn));
    }

    /** The new natural generator itself, not the legacy staircase layout. */
    private static void submerged(GameTestHelper helper){
        var level=helper.getLevel();BlockPos o=helper.absolutePos(new BlockPos(0,0,0));
        int W=o.getY()+32,base=W-10;
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=base-6;y<=W+7;y++)
            level.setBlock(at(o,x,y,z),y<=W+4?Blocks.PACKED_ICE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
        for(int dx:new int[]{0,15})for(int dz:new int[]{0,15})Heightmap.primeHeightmaps(level.getChunkAt(o.offset(dx,0,dz)),java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
        helper.assertTrue(EuropaFissureFeature.buildSubmergedLayout(level,o,W),"new capsule generated");
        for(int x=6;x<=14;x++)for(int z=6;z<=(x<=10?10:11);z++)
            helper.assertTrue(level.getFluidState(at(o,x,base+6,z)).is(net.minecraft.tags.FluidTags.WATER),"crown fully under water");
        for(int y=base+1;y<=W+4;y++)assertBlock(helper,at(o,2,y,8),Blocks.LADDER,"entry ladder");
        for(int x=3;x<=5;x++)for(int y=base+1;y<=base+2;y++)helper.assertTrue(level.getBlockState(at(o,x,y,8)).isAir(),"dry entry tube unobstructed");
        assertBlock(helper,at(o,12,base+1,8),Blocks.CHEST,"observatory loot");
        var sensor=(ObservatoryShelterBlock.ShelterEntity)level.getBlockEntity(at(o,12,base+3,9));
        helper.assertTrue(sensor!=null&&sensor.sealedAirCells()!=null,"dry room sealed");
        var panel=(AirlockPanelEntity)level.getBlockEntity(at(o,8,base+1,6));
        helper.assertTrue(panel.volumesClear()&&panel.canOpenDoor(),"initial dry gate");
        var hatchPos=at(o,7,base,8); helper.assertTrue(level.getBlockState(hatchPos).getCollisionShape(level,hatchPos).max(net.minecraft.core.Direction.Axis.Y)==1.0,"closed hatch flush with walking floor");
        panel.handleUse(null);helper.assertTrue(panel.isFlooded()&&!panel.canOpenDoor()&&panel.canOpenHatch(),"flood interlock");
        helper.assertTrue(sensor.sealedAirCells()!=null,"flooded chamber leaves dry room sealed");
        panel.handleUse(null);helper.assertTrue(!panel.isFlooded()&&panel.canOpenDoor()&&panel.volumesClear(),"drain cycle");
        helper.succeed();
    }
    private static void anchor(GameTestHelper helper) {
        long seed = 42L;
        for (int cellX = -3; cellX <= 3; cellX++)
            for (int cellZ = -3; cellZ <= 3; cellZ++) {
                int matches = 0;
                for (int ox = 0; ox < EuropaFissureFeature.MACRO_CELL_CHUNKS; ox++)
                    for (int oz = 0; oz < EuropaFissureFeature.MACRO_CELL_CHUNKS; oz++) {
                        int chunkX = cellX * EuropaFissureFeature.MACRO_CELL_CHUNKS + ox;
                        int chunkZ = cellZ * EuropaFissureFeature.MACRO_CELL_CHUNKS + oz;
                        if (EuropaFissureFeature.isAnchorChunk(seed, chunkX, chunkZ)) matches++;
                    }
                helper.assertTrue(matches == 1,
                        "exactly one anchor chunk per macro-cell in cell " + cellX + "," + cellZ);
            }
        var center = SurveyTarget.EUROPA.siteCenter(seed, 0, 0);
        int nearChunkX = center.getX() >> 4, nearChunkZ = center.getZ() >> 4;
        helper.assertTrue(EuropaFissureFeature.nearestSiteDistance(seed, nearChunkX, nearChunkZ)
                        < EuropaFissureFeature.MIN_SITE_DISTANCE,
                "chunks near a Europa survey site must score below the floor");
        int worst = Integer.MAX_VALUE;
        for (long s : new long[]{42L, 517L, -29395L})
            for (int cx = -4; cx <= 4; cx++)
                for (int cz = -4; cz <= 4; cz++) {
                    int best = EuropaFissureFeature.bestAnchor(s, cx, cz);
                    helper.assertTrue(best >= 0, "every macro-cell must have a viable anchor (seed " + s + ")");
                    int ax = cx * EuropaFissureFeature.MACRO_CELL_CHUNKS + best / EuropaFissureFeature.MACRO_CELL_CHUNKS;
                    int az = cz * EuropaFissureFeature.MACRO_CELL_CHUNKS + best % EuropaFissureFeature.MACRO_CELL_CHUNKS;
                    worst = Math.min(worst, EuropaFissureFeature.nearestSiteDistance(s, ax, az));
                }
        helper.assertTrue(worst >= EuropaFissureFeature.MIN_SITE_DISTANCE,
                "the measured floor distance must hold across seeds/cells (worst=" + worst + ")");
        helper.assertTrue(worst < EuropaFissureFeature.SITE_MARGIN,
                "evidence: a literal " + EuropaFissureFeature.SITE_MARGIN + "-block margin is unsatisfiable (worst=" + worst + ")");
        helper.succeed();
    }

    private static void biomeInjection(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var placed = registries.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(
                ResourceKey.create(Registries.PLACED_FEATURE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "europa_fissure")));
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        for (String id : new String[]{"europa", "europa_salt_fields"}) {
            var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).value();
            helper.assertTrue(biome.getGenerationSettings().hasFeature(placed.value()),
                    id + " must run the Europa fissure feature");
        }
        helper.succeed();
    }

    /** Walkability over the exact generated layout: natural surface -> staircase -> catwalk -> airlock
     *  -> module chest, and back, with both doors opened by hand; shelter seal phases in between. */
    private static void walk(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos o = helper.absolutePos(new BlockPos(0, 0, 0));
        int slab = 30; // deterministic platform: flat ice at o.y+30..33 (entry flush, steps = 1)
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++)
                for (int dy = slab - 4; dy <= slab + 24; dy++)
                    level.setBlock(new BlockPos(o.getX() + cx, o.getY() + dy, o.getZ() + cz),
                            dy <= slab - 1 && dy >= slab - 4 ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        for (int dx : new int[]{0, 15})
            for (int dz : new int[]{0, 15})
                Heightmap.primeHeightmaps(level.getChunkAt(o.offset(dx, 0, dz)),
                        java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
        int W = o.getY() + slab - 5;
        int entry = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ() + 2) - 1;
        int steps = Math.max(1, entry - (W + 3));
        EuropaFissureFeature.buildLayout(level, o, W);
        assertBlock(helper, at(o, 8, W + 4, 6), Machines.AIRLOCK_PANEL.get(), "panel");
        assertBlock(helper, at(o, 6, W + 4, 8), Machines.AIRLOCK_DOOR_WEST.get(), "walkway door");
        assertBlock(helper, at(o, 10, W + 4, 8), Machines.AIRLOCK_DOOR_EAST.get(), "dry door");
        // The fixed east/west generated chamber uses paired two-block pressure doors.
        for (int x : new int[]{6, 10}) {
            var lower = at(o, x, W + 4, 8);
            var upper = lower.above();
            helper.assertFalse(level.getBlockState(lower).getValue(AirlockDoorBlock.UPPER), "Generated lower door half");
            helper.assertTrue(level.getBlockState(upper).is(level.getBlockState(lower).getBlock()), "Generated upper door belongs to same door");
            helper.assertTrue(level.getBlockState(upper).getValue(AirlockDoorBlock.UPPER), "Generated upper door half");
        }
        assertBlock(helper, at(o, 7, W + 3, 8), Machines.AIRLOCK_HATCH.get(), "hatch");
        assertBlock(helper, at(o, 9, W + 6, 6), Blocks.SEA_LANTERN, "chamber light on the wall");
        assertBlock(helper, at(o, 12, W + 4, 8), Blocks.CHEST, "module chest");
        assertBlock(helper, at(o, 12, W + 6, 9), Machines.OBSERVATORY_SHELTER.get(), "shelter sensor");
        var panelBe = level.getBlockEntity(at(o, 8, W + 4, 6));
        helper.assertTrue(panelBe instanceof AirlockPanelEntity, "panel block entity present");
        var entity = (AirlockPanelEntity) panelBe;
        helper.assertTrue(entity.volumesClear(), "the whole chamber volume stays clear (light fix)");
        // shelter phases: sealed -> open dry door leaks -> closed seals again
        var sensorBe = level.getBlockEntity(at(o, 12, W + 6, 9));
        helper.assertTrue(sensorBe instanceof ObservatoryShelterBlock.ShelterEntity, "shelter sensor entity");
        var sensor = (ObservatoryShelterBlock.ShelterEntity) sensorBe;
        helper.assertTrue(sensor.sealedAirCells() != null, "the dry room is sealed with both doors closed");
        level.setBlock(at(o, 10, W + 4, 8),
                level.getBlockState(at(o, 10, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, true), 3);
        helper.assertTrue(sensor.sealedAirCells() == null, "an open dry door breaks the seal");
        level.setBlock(at(o, 10, W + 4, 8),
                level.getBlockState(at(o, 10, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, false), 3);
        helper.assertTrue(sensor.sealedAirCells() != null, "closing the door seals the room again");
        // both doors open by hand: the dry walk works from the natural surface to the chest and back
        level.setBlock(at(o, 6, W + 4, 8),
                level.getBlockState(at(o, 6, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, true), 3);
        level.setBlock(at(o, 10, W + 4, 8),
                level.getBlockState(at(o, 10, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, true), 3);
        java.util.List<int[]> route = new java.util.ArrayList<>();
        route.add(new int[]{0, entry + 1, 1});
        route.add(new int[]{0, entry + 1, 2});
        route.add(new int[]{1, entry + 1, 2});
        for (int cz = 3; cz <= 2 + steps; cz++) route.add(new int[]{1, entry - (cz - 3), cz});
        for (int cz = Math.max(3, 2 + steps); cz <= 7; cz++) route.add(new int[]{1, W + 4, cz});
        for (int cz = Math.min(7, 2 + steps); cz <= Math.max(7, 2 + steps); cz++) route.add(new int[]{2, W + 4, cz});
        route.add(new int[]{2, W + 4, 7});
        for (int cx = 2; cx <= 5; cx++) route.add(new int[]{cx, W + 4, 8});
        route.add(new int[]{6, W + 4, 8});
        for (int cx = 7; cx <= 9; cx++) route.add(new int[]{cx, W + 4, 8});
        route.add(new int[]{10, W + 4, 8});
        route.add(new int[]{11, W + 4, 8});
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < route.size(); i++) {
                int[] cell = route.get(pass == 0 ? i : route.size() - 1 - i);
                BlockPos feet = at(o, cell[0], cell[1], cell[2]);
                BlockState at = level.getBlockState(feet);
                if (at.getBlock() instanceof AirlockDoorBlock) {
                    if (!at.getValue(AirlockDoorBlock.OPEN))
                        helper.fail("route door closed at " + cell[0] + "," + cell[1] + "," + cell[2]);
                } else {
                    if (!level.getBlockState(feet.below()).blocksMotion())
                        helper.fail("route lacks floor at " + cell[0] + "," + cell[1] + "," + cell[2]);
                    if (!at.isAir()) helper.fail("route feet blocked at " + cell[0] + "," + cell[1] + "," + cell[2]);
                    if (!level.getBlockState(feet.above()).isAir())
                        helper.fail("route head blocked at " + cell[0] + "," + cell[1] + "," + cell[2]);
                }
            }
        }
        // close both doors (as the player would) and fill: the old light cell now floods
        level.setBlock(at(o, 6, W + 4, 8),
                level.getBlockState(at(o, 6, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, false), 3);
        level.setBlock(at(o, 10, W + 4, 8),
                level.getBlockState(at(o, 10, W + 4, 8)).setValue(AirlockDoorBlock.OPEN, false), 3);
        entity.handleUse(null);
        helper.assertTrue(entity.isFlooded(), "fill works on the generated layout");
        if (!level.getBlockState(at(o, 8, W + 6, 8)).is(Blocks.WATER)) helper.fail("former light cell floods");
        helper.succeed();
    }

    /** Absolute-Y position helper (mirrors the feature builder). */
    private static BlockPos at(BlockPos o, int cx, int y, int cz) {
        return new BlockPos(o.getX() + cx, y, o.getZ() + cz);
    }

    /** 9-step entry: a high natural slope must still yield a connected staircase to the catwalk.
     *  The slab writes require a WORLD_SURFACE_WG heightmap prime (Codex-verified fix). */
    private static void steps9(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos o = helper.absolutePos(new BlockPos(0, 8, 0)); // same chunk as the walk test (loaded), own y-level slab
        int slab = 30; // deterministic platform: ice at o.y+30..33 (raised entry column up to o.y+41)
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++) {
                int top = (cx == 0 && cz == 2) ? 37 : 33;
                for (int dy = slab - 4; dy <= slab + 24; dy++)
                    level.setBlock(new BlockPos(o.getX() + cx, o.getY() + dy, o.getZ() + cz),
                            dy <= top && dy >= slab - 4 ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        for (int dx : new int[]{0, 15})
            for (int dz : new int[]{0, 15})
                Heightmap.primeHeightmaps(level.getChunkAt(o.offset(dx, 0, dz)),
                        java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
        int W = o.getY() + slab - 5;
        int entry = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ() + 2) - 1;
        int steps = Math.max(1, entry - (W + 3));
        helper.assertTrue(steps >= 9 && steps <= 11, "forced entry must give 9..11 steps (got " + steps + ")");
        helper.assertTrue(EuropaFissureFeature.buildLayout(level, o, W), "9-step entry must be accepted");
        // full path down and back up: staircase cells in both directions, ledge, plank
        for (int pass = 0; pass < 2; pass++)
            for (int cz = 3; cz <= 2 + steps; cz++) {
                int idx = pass == 0 ? cz : 2 + steps - (cz - 3);
                BlockPos feet = at(o, 1, entry - (idx - 3), idx);
                if (!level.getBlockState(feet).isAir()) helper.fail("step feet blocked at cz=" + idx);
                if (!level.getBlockState(feet.above()).isAir()) helper.fail("step head blocked at cz=" + idx);
                if (!level.getBlockState(feet.below()).blocksMotion()) helper.fail("step lacks floor at cz=" + idx);
            }
        for (int cz = Math.min(7, 2 + steps); cz <= Math.max(7, 2 + steps); cz++)
            if (!level.getBlockState(at(o, 2, W + 4, cz)).isAir())
                helper.fail("side link blocked at cz=" + cz + " state=" + level.getBlockState(at(o, 2, W + 4, cz)));
        if (!level.getBlockState(at(o, 2, W + 3, 7)).is(Machines.EUROPA_ICE.get()))
            helper.fail("catwalk entry plank missing");
        // cleanup: the shared test level must not keep structure-like blocks near other tests
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++)
                for (int dy = W - 12; dy <= W + 30; dy++)
                    level.setBlock(new BlockPos(o.getX() + cx, dy, o.getZ() + cz), Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }

    /** A rejected slope must leave the terrain untouched (no partial carving). */
    private static void reject(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos o = helper.absolutePos(new BlockPos(8, 16, 0)); // shifted cell, independent terrain
        StringBuilder before = new StringBuilder();
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++)
                for (int dy = 0; dy <= 8; dy++)
                    before.append(level.getBlockState(new BlockPos(o.getX() + cx, o.getY() + dy, o.getZ() + cz))).append('|');
        // force an impossible slope: a tall entry column makes the staircase exceed 11 steps
        for (int y = o.getY() + 40; y < o.getY() + 60; y++)
            level.setBlock(new BlockPos(o.getX(), y, o.getZ() + 2), Blocks.PACKED_ICE.defaultBlockState(), 3);
        int minH = Integer.MAX_VALUE;
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++)
                minH = Math.min(minH, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX() + cx, o.getZ() + cz));
        int W = minH - 5;
        int entry = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ() + 2) - 1;
        helper.assertTrue(entry - (W + 3) > 11, "forced slope must exceed 11 steps");
        helper.assertFalse(EuropaFissureFeature.buildLayout(level, o, W), "an impossible slope must be rejected");
        StringBuilder after = new StringBuilder();
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++)
                for (int dy = 0; dy <= 8; dy++)
                    after.append(level.getBlockState(new BlockPos(o.getX() + cx, o.getY() + dy, o.getZ() + cz))).append('|');
        helper.assertTrue(before.toString().contentEquals(after), "rejected terrain must be unchanged");
        // cleanup: remove the forcing column
        for (int y = o.getY() + 40; y < o.getY() + 60; y++)
            level.setBlock(new BlockPos(o.getX(), y, o.getZ() + 2), Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }

    private static void assertBlock(GameTestHelper helper, BlockPos pos, net.minecraft.world.level.block.Block block, String label) {
        if (!helper.getLevel().getBlockState(pos).is(block)) helper.fail(label + " missing at " + pos);
    }

    private EuropaFissureGameTest() {}
}


