package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Europa airlock: fill/drain cycle, interlock rules, volume loss recovery and door validation (PE-06.1). */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaAirlockGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        registerTest(event, "airlock_fill_drain", EuropaAirlockGameTest::fillDrain);
        registerTest(event, "airlock_locks", EuropaAirlockGameTest::locks);
        registerTest(event, "airlock_reload_recovery", EuropaAirlockGameTest::reloadRecovery);
        registerTest(event, "airlock_door_validation", EuropaAirlockGameTest::doorValidation);
        registerTest(event, "europa_shelter_scan", EuropaAirlockGameTest::shelterScan);
        registerTest(event, "europa_shelter_hold", EuropaAirlockGameTest::shelterHold);
        registerTest(event, "airlock_hatch_water", EuropaAirlockGameTest::hatchWater);
        registerTest(event, "airlock_reflood", EuropaAirlockGameTest::reflood);
    }

    private static void registerTest(RegisterEvent event, String name, Consumer<GameTestHelper> fn) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, name), fn));
    }

    private static BlockPos build(GameTestHelper helper) {
        BlockPos base = new BlockPos(4, 4, 4);
        helper.setBlock(base, Machines.AIRLOCK_PANEL.get().defaultBlockState());
        for (int dy = 0; dy <= 1; dy++) {
            helper.setBlock(base.offset(-2, dy, 2), Machines.AIRLOCK_DOOR_WEST.get().defaultBlockState());
            helper.setBlock(base.offset(2, dy, 2), Machines.AIRLOCK_DOOR_EAST.get().defaultBlockState());
        }
        for (int dz = 2; dz <= 3; dz++)
            helper.setBlock(base.offset(-1, -1, dz), Machines.AIRLOCK_HATCH.get().defaultBlockState());
        return base;
    }

    private static AirlockPanelEntity panel(GameTestHelper helper, BlockPos base) {
        return helper.getBlockEntity(base, AirlockPanelEntity.class);
    }

    private static void setHatch(GameTestHelper helper, BlockPos base, boolean open) {
        for (int dz = 2; dz <= 3; dz++) {
            BlockState s = helper.getBlockState(base.offset(-1, -1, dz));
            helper.setBlock(base.offset(-1, -1, dz), s.setValue(AirlockHatchBlock.OPEN, open));
        }
    }

    private static void assertWater(GameTestHelper helper, BlockPos pos, String label) {
        if (!helper.getBlockState(pos).is(Blocks.WATER)) helper.fail(label + " should be water");
    }

    private static void assertAir(GameTestHelper helper, BlockPos pos, String label) {
        if (!helper.getBlockState(pos).isAir()) helper.fail(label + " should be air");
    }

    /** Full cycle: fill with doors+hatch closed, open hatch, dive attempt, close hatch, drain. */
    private static void fillDrain(GameTestHelper helper) {
        BlockPos base = build(helper);
        // water OUTSIDE the controlled volumes must survive the whole cycle untouched
        BlockPos outsideWater = base.offset(4, 1, 4);
        helper.setBlock(outsideWater, Blocks.WATER.defaultBlockState());
        AirlockPanelEntity p = panel(helper, base);
        helper.assertFalse(p.isFlooded(), "airlock starts dry");
        helper.assertTrue(p.volumesClear(), "generated layout (light on the wall) keeps the volume clear");
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "fill floods the volumes");
        assertWater(helper, base.offset(0, 1, 2), "chamber");
        assertWater(helper, base.offset(-1, -2, 2), "shaft");
        // both doors locked by the fill (both cells of each)
        for (int dx : new int[]{-2, 2})
            for (int dy = 0; dy <= 1; dy++)
                if (helper.getBlockState(base.offset(dx, dy, 2)).getValue(AirlockDoorBlock.LOCKED) != Boolean.TRUE)
                    helper.fail("both airlock doors must be locked after fill");
        // hatch opens only in a flooded cycle
        helper.assertTrue(p.canOpenHatch(), "hatch may open after fill");
        setHatch(helper, base, true);
        // drain denied while the hatch is open
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "drain denied while hatch is open");
        setHatch(helper, base, false);
        p.handleUse(null);
        helper.assertFalse(p.isFlooded(), "drain empties the volumes");
        assertAir(helper, base.offset(0, 1, 2), "chamber after drain");
        assertAir(helper, base.offset(-1, -2, 2), "shaft after drain");
        for (int dx : new int[]{-2, 2})
            if (helper.getBlockState(base.offset(dx, 0, 2)).getValue(AirlockDoorBlock.LOCKED) != Boolean.FALSE)
                helper.fail("doors must unlock after drain");
        assertWater(helper, outsideWater, "water outside the volumes must be preserved");
        // several fluid ticks after the drain: nothing flows back, dry areas and the pool stay intact
        helper.startSequence().thenExecuteAfter(10, () -> {
            assertAir(helper, base.offset(0, 1, 2), "chamber stays dry after fluid ticks");
            assertAir(helper, base.offset(-1, -2, 2), "shaft stays dry after fluid ticks");
            assertWater(helper, outsideWater, "outside water preserved after fluid ticks");
            helper.succeed();
        });
    }

    /** R-block: fill denied with an open door; hatch denied in dry phase. */
    private static void locks(GameTestHelper helper) {
        BlockPos base = build(helper);
        AirlockPanelEntity p = panel(helper, base);
        // open the walkway door manually
        for (int dy = 0; dy <= 1; dy++)
            helper.setBlock(base.offset(-2, dy, 2),
                    helper.getBlockState(base.offset(-2, dy, 2)).setValue(AirlockDoorBlock.OPEN, true));
        p.handleUse(null);
        helper.assertFalse(p.isFlooded(), "fill denied with an open door");
        helper.assertFalse(p.canOpenHatch(), "hatch denied while dry");
        helper.assertTrue(p.canOpenDoor(), "door allowed when dry and hatch closed");
        // close the door: door now allowed (hatch closed, dry)
        for (int dy = 0; dy <= 1; dy++)
            helper.setBlock(base.offset(-2, dy, 2),
                    helper.getBlockState(base.offset(-2, dy, 2)).setValue(AirlockDoorBlock.OPEN, false));
        helper.assertTrue(p.canOpenDoor(), "door allowed when dry with hatch closed");
        helper.succeed();
    }

    /** R5: real save/load roundtrip plus the actual-water override of the persisted phase. */
    private static void reloadRecovery(GameTestHelper helper) {
        BlockPos base = build(helper);
        AirlockPanelEntity p = panel(helper, base);
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "fill floods");
        // exploration with the hatch open: a lost source block is reasserted by revalidation
        BlockPos shaftCell = base.offset(-1, -2, 2);
        helper.setBlock(shaftCell, Blocks.AIR.defaultBlockState());
        assertAir(helper, shaftCell, "shaft cell after simulated loss");
        p.revalidate();
        helper.assertTrue(p.isFlooded(), "phase stays flooded");
        assertWater(helper, shaftCell, "shaft cell refilled by revalidation");
        if (helper.getBlockState(base.offset(2, 1, 2)).getValue(AirlockDoorBlock.LOCKED) != Boolean.TRUE)
            helper.fail("locks re-enforced after revalidation");
        // real save/load roundtrip mid-exploration
        var tag = p.saveWithFullMetadata(helper.getLevel().registryAccess());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                helper.absolutePos(base), helper.getBlockState(base), tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof AirlockPanelEntity, "the panel reloads as itself");
        var restored = (AirlockPanelEntity) loaded;
        restored.setLevel(helper.getLevel());
        helper.assertTrue(restored.isFlooded(), "the flooded phase persists through save/load");
        restored.revalidate();
        helper.assertTrue(restored.isFlooded(), "actual water keeps the flooded phase after reload");
        // the persisted phase never overrides the water check: empty volumes force the dry phase
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 0; dy <= 2; dy++)
                for (int dz = 1; dz <= 3; dz++)
                    helper.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
        for (int dz = 2; dz <= 3; dz++)
            for (int dy = -3; dy <= -2; dy++)
                helper.setBlock(base.offset(-1, dy, dz), Blocks.AIR.defaultBlockState());
        restored.revalidate();
        helper.assertFalse(restored.isFlooded(), "dry volumes force the dry phase despite the saved cycle");
        if (helper.getBlockState(base.offset(-2, 0, 2)).getValue(AirlockDoorBlock.LOCKED) != Boolean.FALSE)
            helper.fail("doors unlock when the volumes are actually dry");
        helper.assertTrue(restored.canOpenDoor(), "doors open on the actual dry check");
        helper.succeed();
    }

    /** R1/R2 boundaries through the panel checks. */
    private static void doorValidation(GameTestHelper helper) {
        BlockPos base = build(helper);
        AirlockPanelEntity p = panel(helper, base);
        helper.assertTrue(p.canOpenDoor(), "door allowed: dry + hatch closed");
        helper.assertFalse(p.canOpenHatch(), "hatch denied: dry phase");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int dx : new int[]{-2, 2}) {
            BlockPos lower = base.offset(dx, 0, 2);
            BlockPos upper = lower.above();
            helper.setBlock(upper, helper.getBlockState(upper).setValue(AirlockDoorBlock.UPPER, true));
            // Clicking either half must operate the entire two-block pressure door.
            useAirlockDoor(helper, upper, player);
            for (BlockPos pos : new BlockPos[]{lower, upper})
                helper.assertTrue(helper.getBlockState(pos).getValue(AirlockDoorBlock.OPEN), "Both door halves must open");
            useAirlockDoor(helper, lower, player);
            for (BlockPos pos : new BlockPos[]{lower, upper})
                helper.assertFalse(helper.getBlockState(pos).getValue(AirlockDoorBlock.OPEN), "Both door halves must close");
            helper.assertTrue(helper.getBlockState(upper).getValue(AirlockDoorBlock.UPPER), "Interaction preserves upper model state");
        }
        // Recovered/creative pieces of distinct roles may be placed next to one another.
        // They are not halves of one pressure door, despite vertical adjacency.
        BlockPos walkwayLower = base.offset(-2, 0, 2);
        BlockPos walkwayUpper = walkwayLower.above();
        BlockState originalUpper = helper.getBlockState(walkwayUpper);
        helper.setBlock(walkwayUpper, Machines.AIRLOCK_DOOR_EAST.get().defaultBlockState());
        useAirlockDoor(helper, walkwayUpper, player);
        helper.assertTrue(helper.getBlockState(walkwayUpper).getValue(AirlockDoorBlock.OPEN), "The clicked dry-room piece opens locally");
        helper.assertFalse(helper.getBlockState(walkwayLower).getValue(AirlockDoorBlock.OPEN), "A different role below must stay closed");
        useAirlockDoor(helper, walkwayUpper, player);
        useAirlockDoor(helper, walkwayLower, player);
        helper.assertTrue(helper.getBlockState(walkwayLower).getValue(AirlockDoorBlock.OPEN), "Walkway piece opens locally");
        helper.assertFalse(helper.getBlockState(walkwayUpper).getValue(AirlockDoorBlock.OPEN), "A different role above must stay closed");
        useAirlockDoor(helper, walkwayLower, player);
        helper.setBlock(walkwayUpper, originalUpper);
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "fill floods");
        helper.assertFalse(p.canOpenDoor(), "door denied while flooded");
        helper.assertTrue(p.canOpenHatch(), "hatch allowed while flooded with doors closed");
        for (int dx : new int[]{-2, 2}) {
            BlockPos upper = base.offset(dx, 1, 2);
            useAirlockDoor(helper, upper, player);
            for (BlockPos pos : new BlockPos[]{upper.below(), upper})
                helper.assertFalse(helper.getBlockState(pos).getValue(AirlockDoorBlock.OPEN), "Locked door stays closed when either half is clicked");
        }
        helper.succeed();
    }

    private static void useAirlockDoor(GameTestHelper helper, BlockPos localPos, net.minecraft.world.entity.player.Player player) {
        var pos = helper.absolutePos(localPos);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                net.minecraft.core.Direction.EAST, pos, false);
        helper.getLevel().getBlockState(pos).useWithoutItem(helper.getLevel(), player, hit);
    }

    /** Sealed-room scan: enclosed air region is detected; a hole breaks the seal. */
    private static void shelterScan(GameTestHelper helper) {
        for (int x = 2; x <= 6; x++)
            for (int y = 2; y <= 6; y++)
                for (int z = 2; z <= 6; z++) {
                    boolean shell = x == 2 || x == 6 || y == 2 || y == 6 || z == 2 || z == 6;
                    helper.setBlock(new BlockPos(x, y, z),
                            shell ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
        BlockPos sensor = new BlockPos(4, 5, 4);
        helper.setBlock(sensor, Machines.OBSERVATORY_SHELTER.get().defaultBlockState());
        var shelter = helper.getBlockEntity(sensor, ObservatoryShelterBlock.ShelterEntity.class);
        var cells = shelter.sealedAirCells();
        helper.assertTrue(cells != null, "a sealed room must scan as protected");
        helper.assertTrue(cells.contains(helper.absolutePos(new BlockPos(4, 3, 4)))
                        && cells.contains(helper.absolutePos(new BlockPos(4, 4, 4))),
                "interior cells must be covered by the scan");
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR.defaultBlockState());
        helper.assertTrue(shelter.sealedAirCells() == null, "a hole must break the seal");
        helper.succeed();
    }

    /** Shelter protection holds across the 20-tick scan window and lapses as the seal opens (0 FE).
     *  The mark/scan path for in-room players is covered by europa_shelter_scan; this test drives the
     *  timing with a level-less mock player so no live entity lingers for other tests. */
    private static void shelterHold(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        MoonSurvival.markShelterProtected(player);
        helper.assertTrue(MoonSurvival.isShelterProtected(player), "protected right after the scan");
        helper.startSequence().thenExecuteAfter(15, () ->
                        helper.assertTrue(MoonSurvival.isShelterProtected(player),
                                "protection holds 15 ticks into the scan window"))
                .thenExecuteAfter(7, () -> {
                    // a sealed room keeps re-marking through the production ticker
                    MoonSurvival.markShelterProtected(player);
                    helper.assertTrue(MoonSurvival.isShelterProtected(player),
                            "protection holds while the room stays sealed");
                }).thenExecuteAfter(21, () -> {
                    // seal opened: the scan stops re-marking and the window lapses
                    helper.assertFalse(MoonSurvival.isShelterProtected(player),
                            "an open seal lapses protection after the window");
                    helper.succeed();
                });
    }

    /** Hatch regression (QA seed 42): open by normal interaction, wait 45 ticks under water —
     *  both halves must survive (waterlogged) and stay clickable; close, drain, pool stays wet,
     *  dry doors open again (0 FE). */
    private static void hatchWater(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = build(helper);
        BlockPos pool = base.offset(3, 0, 4);
        helper.setBlock(pool, Blocks.WATER.defaultBlockState()); // water outside the airlock
        AirlockPanelEntity p = panel(helper, base);
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "fill floods the chamber");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        openOrClose(helper, base, player); // normal interaction: open
        for (int dz = 2; dz <= 3; dz++) {
            var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
            if (!(st.getBlock() instanceof AirlockHatchBlock) || !st.getValue(AirlockHatchBlock.OPEN))
                helper.fail("both hatch halves must open by interaction: " + st);
        }
        helper.startSequence().thenExecuteAfter(45, () -> {
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock))
                    helper.fail("hatch half destroyed by water at dz=" + dz + ": " + st);
                if (!st.getValue(AirlockHatchBlock.OPEN) || !st.getValue(AirlockHatchBlock.WATERLOGGED))
                    helper.fail("open hatch must be waterlogged under water at dz=" + dz + ": " + st);
            }
            // old-save repair: water in the aperture is recovered as a closed waterlogged hatch
            for (int dz = 2; dz <= 3; dz++)
                helper.setBlock(base.offset(-1, -1, dz), Blocks.WATER.defaultBlockState());
            p.revalidate();
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock) || st.getValue(AirlockHatchBlock.OPEN))
                    helper.fail("revalidate must restore a closed hatch at dz=" + dz + ": " + st);
            }
            openOrClose(helper, base, player); // reopen the restored hatch (R2 checks the flooded cycle)
            openOrClose(helper, base, player); // normal interaction: close both halves together
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock) || st.getValue(AirlockHatchBlock.OPEN))
                    helper.fail("both halves must close together: " + st);
            }
            p.handleUse(null); // drain
            helper.assertFalse(p.isFlooded(), "drain completes with the hatch present");
            if (!p.canOpenDoor()) helper.fail("dry doors must be released after the drain");
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock) || st.getValue(AirlockHatchBlock.WATERLOGGED))
                    helper.fail("aperture hatch must be dry after drain at dz=" + dz + ": " + st);
            }
            if (!level.getBlockState(helper.absolutePos(pool)).is(Blocks.WATER))
                helper.fail("pool water outside the airlock must be preserved");
        }).thenExecuteAfter(10, () -> {
            if (!level.getBlockState(helper.absolutePos(base.offset(0, 1, 2))).isAir())
                helper.fail("chamber must stay dry after fluid ticks");
            if (!level.getBlockState(helper.absolutePos(pool)).is(Blocks.WATER))
                helper.fail("pool water must stay intact after fluid ticks");
            helper.succeed();
        });
    }

    /** Sealed shell around the fixture (walls, floor, roof and shaft walls) so no outside water can leak in. */
    private static void buildShell(GameTestHelper helper, BlockPos b) {
        var stone = Blocks.STONE.defaultBlockState();
        // chamber floor (y-1) except the hatch cells
        for (int x = b.getX() - 1; x <= b.getX() + 1; x++)
            for (int z = b.getZ() + 1; z <= b.getZ() + 3; z++) {
                if (x == b.getX() - 1 && (z == b.getZ() + 2 || z == b.getZ() + 3)) continue;
                helper.setBlock(new BlockPos(x, b.getY() - 1, z), stone);
            }
        // chamber walls (y..y+2)
        for (int y = b.getY(); y <= b.getY() + 2; y++) {
            for (int z = b.getZ() + 1; z <= b.getZ() + 3; z++) {
                boolean doorCol = z == b.getZ() + 2 && y <= b.getY() + 1;
                if (!doorCol) {
                    helper.setBlock(new BlockPos(b.getX() - 2, y, z), stone);
                    helper.setBlock(new BlockPos(b.getX() + 2, y, z), stone);
                }
            }
            for (int x = b.getX() - 1; x <= b.getX() + 1; x++) {
                if (!(x == b.getX() && y == b.getY())) helper.setBlock(new BlockPos(x, y, b.getZ()), stone); // panel wall
                helper.setBlock(new BlockPos(x, y, b.getZ() + 4), stone);
            }
        }
        // roof (y+3)
        for (int x = b.getX() - 2; x <= b.getX() + 2; x++)
            for (int z = b.getZ(); z <= b.getZ() + 4; z++)
                helper.setBlock(new BlockPos(x, b.getY() + 3, z), stone);
        // shaft walls/floor (shaft: x-1, y-3..y-2, z+2..z+3)
        for (int y = b.getY() - 3; y <= b.getY() - 2; y++) {
            for (int z = b.getZ() + 2; z <= b.getZ() + 3; z++) {
                helper.setBlock(new BlockPos(b.getX() - 2, y, z), stone);
                helper.setBlock(new BlockPos(b.getX(), y, z), stone);
            }
            for (int x = b.getX() - 1; x <= b.getX() - 1; x++) {
                helper.setBlock(new BlockPos(x, y, b.getZ() + 1), stone);
                helper.setBlock(new BlockPos(x, y, b.getZ() + 4), stone);
            }
        }
        for (int z = b.getZ() + 2; z <= b.getZ() + 3; z++)
            helper.setBlock(new BlockPos(b.getX() - 1, b.getY() - 4, z), stone);
    }

    private static void openOrClose(GameTestHelper helper, BlockPos base, net.minecraft.world.entity.player.Player player) {
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(base.offset(-1, -1, 2));
        var hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false);
        level.getBlockState(abs).useWithoutItem(level, player, hit);
    }

    /** QA seed 42 reflood regression: pool water that returns to the shaft under a CLOSED hatch must not
     *  restart the fill, lock the dry doors, or cross into the chamber — even after revalidation and 60
     *  fluid ticks. Chamber water still blocks the doors. */
    private static void reflood(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = build(helper);
        buildShell(helper, base); // sealed chamber + shaft + pool pocket (isolated from the shared test flat)
        AirlockPanelEntity p = panel(helper, base);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        p.handleUse(null);
        helper.assertTrue(p.isFlooded(), "fill floods");
        openOrClose(helper, base, player); // open by interaction
        helper.assertTrue(level.getBlockState(helper.absolutePos(base.offset(-1, -1, 2))).getValue(AirlockHatchBlock.OPEN),
                "hatch must open via interaction in reflood fixture");
        helper.startSequence().thenExecuteAfter(45, () -> {
            openOrClose(helper, base, player); // close both halves
            p.handleUse(null);                 // drain
            helper.assertFalse(p.isFlooded(), "drain completes");
            helper.assertTrue(p.canOpenDoor(), "doors released right after drain");
            // pool water returns to the shaft cells under the closed hatch (QA seed 42 scenario)
            helper.setBlock(base.offset(-1, -3, 2), Blocks.WATER.defaultBlockState());
            helper.setBlock(base.offset(-1, -3, 3), Blocks.WATER.defaultBlockState());
            helper.setBlock(base.offset(-1, -2, 2), Blocks.WATER.defaultBlockState());
            helper.setBlock(base.offset(-1, -2, 3), Blocks.WATER.defaultBlockState()); // pool water at the lower shaft
            p.revalidate();
            helper.assertFalse(p.isFlooded(), "shaft water under a closed hatch must not reflood the chamber");
            helper.assertTrue(p.canOpenDoor(), "shaft water must not lock the dry doors");
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock) || st.getValue(AirlockHatchBlock.OPEN)
                        || st.getValue(AirlockHatchBlock.WATERLOGGED))
                    helper.fail("closed hatch must stay intact and dry at dz=" + dz + ": " + st);
            }
            if (!level.getBlockState(helper.absolutePos(base.offset(0, 1, 2))).isAir())
                helper.fail("chamber must stay dry after revalidation");
        }).thenExecuteAfter(60, () -> {
            if (p.isFlooded())
                helper.fail("60 fluid ticks later the shaft water still must not reflood; chamber="
                        + level.getBlockState(helper.absolutePos(base.offset(0, 1, 2)))
                        + " hatch=" + level.getBlockState(helper.absolutePos(base.offset(-1, -1, 2))));
            helper.assertTrue(p.canOpenDoor(), "doors must remain operable after 60 fluid ticks");
            for (int dz = 2; dz <= 3; dz++) {
                var st = level.getBlockState(helper.absolutePos(base.offset(-1, -1, dz)));
                if (!(st.getBlock() instanceof AirlockHatchBlock) || st.getValue(AirlockHatchBlock.OPEN))
                    helper.fail("closed hatch must remain intact after 60 ticks at dz=" + dz + ": " + st);
            }
            if (!level.getBlockState(helper.absolutePos(base.offset(-1, -2, 3))).is(Blocks.WATER))
                helper.fail("pool-side water in the shaft must be preserved");
            if (!level.getBlockState(helper.absolutePos(base.offset(0, 1, 2))).isAir())
                helper.fail("chamber must remain dry after 60 fluid ticks");
            // chamber water must still block the doors (and the next revalidation locks them)
            helper.setBlock(base.offset(0, 1, 2), Blocks.WATER.defaultBlockState());
            helper.assertFalse(p.canOpenDoor(), "water inside the chamber must block the doors");
            p.revalidate();
            helper.assertTrue(p.isFlooded(), "chamber water must re-enter the flooded cycle");
            for (int dx : new int[]{-2, 2})
                if (helper.getBlockState(base.offset(dx, 0, 2)).getValue(AirlockDoorBlock.LOCKED) != Boolean.TRUE)
                    helper.fail("doors must be locked while the chamber holds water");
            helper.succeed();
        });
    }

    private EuropaAirlockGameTest() {}
}
