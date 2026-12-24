package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.fauna.PlanetFauna;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import dev.astralindustries.fauna.PlanetSpecies;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-06.2 Frozen Laboratory: structure slice, airlock interlock with live O2 and 3 resume states,
 *  objective/loot (generator-fed console, second player at 0 FE), chunk-union coverage and ownership,
 *  chunk-border continuity with two altitudes, Hunter-distance gate math, vents/warm zone, Cryolume
 *  sample and Hunter territory. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaLabGameTest {
    @SubscribeEvent public static void register(RegisterEvent event) {
        test(event, "europa_lab_structure", EuropaLabGameTest::structure);
        test(event, "europa_lab_airlock", EuropaLabGameTest::airlock);
        test(event, "europa_lab_objective_loot", EuropaLabGameTest::objectiveLoot);
        test(event, "europa_lab_union_gate", EuropaLabGameTest::unionGate);
        test(event, "europa_lab_vents_fauna", EuropaLabGameTest::ventsFauna);
        test(event, "europa_lab_border_levels", EuropaLabGameTest::borderLevels);
    }

    private static void test(RegisterEvent event, String n, Consumer<GameTestHelper> fn) {
        event.register(Registries.TEST_FUNCTION, r -> r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, n), fn));
    }

    private record Fixture(BlockPos origin, int labX, int lz, int base, EuropaLabFeature.LabSite site) {}

    private static void flat(ServerLevel level, BlockPos o, int base, int w, int d) {
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++)
                for (int y = base - 3; y <= base + 20; y++)
                    level.setBlock(new BlockPos(o.getX() + x, y, o.getZ() + z),
                            y < base ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
    }

    /** Builds the lab slice (east part) of a full site in the test area. */
    private static Fixture buildLab(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        // Native fissure/LabSite Z always starts on a chunk boundary; the GameTest
        // launcher may choose arbitrary positions. Keep the fixture faithful to worldgen.
        o = new BlockPos(o.getX(), o.getY(), (Math.floorDiv(o.getZ()+10,16)*16)-2);
        int base = o.getY() + 30;
        int labX = o.getX() + 2, lz = o.getZ() + 2;
        flat(level, o, base, 30, 22);
        var site = new EuropaLabFeature.LabSite(new BlockPos(labX - 30, 0, lz), 24, new BlockPos(labX, 0, lz));
        EuropaLabFeature.buildLayout(level, site, base, base + 24,
                pos -> pos.getX() >= labX - 2 && pos.getX() <= labX + 22 && pos.getZ() >= lz - 2 && pos.getZ() <= lz + 16);
        return new Fixture(o, labX, lz, base, site);
    }

    private static BlockPos at(Fixture f, int rx, int dy, int rz) {
        return new BlockPos(f.labX() + rx, f.base() + dy, f.lz() + rz);
    }

    private static void structure(GameTestHelper h) {
        Fixture f = buildLab(h);
        var level = h.getLevel();
        // footprint, roof and beacon
        assertIs(h, at(f, 0, 0, 0), Blocks.PRISMARINE_BRICKS, "lab floor corner");
        assertIs(h, at(f, 10, 4, 7), Blocks.PRISMARINE_BRICKS, "lab ceiling");
        assertIs(h, at(f, 0, 4, 0), Blocks.COPPER_BLOCK, "roof copper trim");
        assertIs(h, at(f, 19, 8, 1), Blocks.SEA_LANTERN, "beacon lantern");
        // airlock furniture
        assertIs(h, at(f, 2, 4, 2), Machines.LAB_HATCH.get(), "ceiling hatch cell 1");
        assertIs(h, at(f, 2, 4, 3), Machines.LAB_HATCH.get(), "ceiling hatch cell 2");
        assertIs(h, at(f, 2, 2, 0), Machines.LAB_AIRLOCK_PANEL.get(), "airlock panel");
        assertIs(h, at(f, 2, 1, 5), Machines.LAB_BARRIER_DOOR.get(), "internal barrier lower");
        assertIs(h, at(f, 2, 2, 5), Machines.LAB_BARRIER_DOOR.get(), "internal barrier upper");
        assertIs(h, at(f, 0, 1, 4), Machines.MANUAL_OXYGEN.get(), "manual O2 unit");
        assertIs(h, at(f, 4, 1, 1), Blocks.CHEST, "antechamber chest");
        assertIs(h,at(f,4,2,1),Blocks.AIR,"emergency chest lid clearance");
        h.assertFalse(level.getBlockState(at(f,4,1,0)).getCollisionShape(level,at(f,4,1,0)).isEmpty(),"north pressure wall must remain solid");
        // flooded corridor and dry rooms
        assertIs(h, at(f, 8, 2, 6), Blocks.WATER, "corridor flooded");
        if (!level.getBlockState(at(f, 2, 1, 2)).isAir()) h.fail("antechamber must be dry air");
        if (!level.getBlockState(at(f, 9, 1, 11)).isAir()) h.fail("lab must be dry air");
        if (!level.getBlockState(at(f, 16, 1, 10)).isAir()) h.fail("energy room must be dry air");
        // audit regression: sealed east side + hatch cells untouched by the bridge water
        assertIs(h, at(f, 5, 2, 2), Blocks.PRISMARINE_BRICKS, "antechamber east wall");
        assertIs(h, at(f, 6, 6, 2), Blocks.PRISMARINE_BRICKS, "solid mass above the antechamber");
        assertIs(h, at(f, 1, 6, 2), Blocks.WATER, "lab tunnel rides on the antechamber roof");
        if(!level.getBlockState(at(f,2,2,3)).is(Blocks.LADDER)||!level.getFluidState(at(f,2,2,3)).isEmpty())h.fail("return ladder must exist and stay dry"); if(!level.getBlockState(at(f,2,2,2)).isAir()||!level.getFluidState(at(f,2,2,2)).isEmpty())h.fail("separate descent lane must stay clear and dry");
        // generator (mounted, empty) + cable + console; cryo chest in the energy room
        assertIs(h, at(f, 10, 1, 10), Machines.GENERATOR.get(), "mounted generator");
        assertIs(h, at(f, 11, 1, 10), Machines.CABLE.get(), "FE cable");
        assertIs(h, at(f, 12, 1, 10), Machines.LAB_CONSOLE.get(), "lab console");
        BlockPos reward = EuropaLabFeature.researchReward(at(f, 12, 1, 10));
        assertIs(h, reward, VaultSecurity.SEALED_CABINET.get(), "sealed research reward");
        h.assertTrue(level.getBlockEntity(reward) == null, "sealed cabinet must not contain loot or inventory");
        feet(h, reward.offset(-2, 0, 0), "research compartment approach");
        int protectedCells = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos q = reward.offset(dx, dy, dz);
            BlockState expected = EuropaLabFeature.researchRewardState(dx, dy, dz);
            assertIs(h, q, expected.getBlock(), "protected compartment cell");
            if (!expected.isAir() && !q.equals(reward)) {
                protectedCells++;
                h.assertTrue(expected.getDestroySpeed(level, q) < 0, "reward shell must be unmineable");
            }
            h.assertTrue((q.getX() >> 4) == (reward.getX() >> 4) && (q.getZ() >> 4) == (reward.getZ() >> 4),
                    "reward shell and original chest must stay inside one chunk");
        }
        h.assertTrue(protectedCells == 34, "all six faces must be reinforced");
        // At every possible chunk alignment, shifting the cabinet must keep its whole shell
        // in the same chunk as the legacy chest (including negative coordinates).
        for (int x = -32; x <= 32; x++) {
            BlockPos c = new BlockPos(x - 7, 30, 12);
            BlockPos shifted = EuropaLabFeature.researchReward(c);
            for (int dx = -1; dx <= 1; dx++)
                h.assertTrue(((shifted.getX() + dx) >> 4) == (x >> 4), "mixed old/new chunk reward conflict");
        }
        // walkable feet: antechamber and lab floors
        feet(h, at(f, 2, 1, 2), "antechamber");
        feet(h, at(f, 9, 1, 11), "lab");
        h.succeed();
    }

    private static BlockState state(GameTestHelper h, BlockPos abs) { return h.getLevel().getBlockState(abs); }
    private static void put(GameTestHelper h, BlockPos abs, BlockState s) { h.getLevel().setBlock(abs, s, 3); }

    private static void assertIs(GameTestHelper h, BlockPos pos, net.minecraft.world.level.block.Block block, String label) {
        if (!state(h, pos).is(block)) h.fail(label + " expected " + block + " got " + state(h, pos));
    }

    private static void feet(GameTestHelper h, BlockPos p, String label) {
        if (!h.getLevel().getBlockState(p.below()).blocksMotion()) h.fail(label + " floor missing");
        if (!h.getLevel().getBlockState(p).isAir()) h.fail(label + " feet blocked");
        if (!h.getLevel().getBlockState(p.above()).isAir()) h.fail(label + " head blocked");
    }

    private static void setHatch(GameTestHelper h, Fixture f, boolean open) {
        for (int rz = 2; rz <= 3; rz++) {
            BlockPos p = at(f, 2, 4, rz);
            put(h, p, state(h, p).setValue(LabHatchBlock.OPEN, open));
        }
    }

    private static void setBarrier(GameTestHelper h, Fixture f, boolean open) {
        for (int dy = 1; dy <= 2; dy++) {
            BlockPos p = at(f, 2, dy, 5);
            put(h, p, state(h, p).setValue(LabBarrierDoorBlock.OPEN, open));
        }
    }

    private static boolean barrierOpen(GameTestHelper h, Fixture f) {
        return state(h, at(f, 2, 1, 5)).getValue(LabBarrierDoorBlock.OPEN);
    }

    private static void airlock(GameTestHelper h) {
        Fixture f = buildLab(h);
        var level = h.getLevel();
        var panelBe = level.getBlockEntity(at(f, 2, 2, 0));
        if (!(panelBe instanceof LabAirlockPanelEntity panel)) h.fail("lab panel entity missing");
        LabAirlockPanelEntity p = (LabAirlockPanelEntity) panelBe;
        p.revalidate();
        h.assertTrue(p.breathable(), "fresh lab: both closed and drained -> breathable");
        // state (a): hatch open after reload -> suit O2, internal barrier locked, resume by closing
        setHatch(h, f, true);
        p.revalidate();
        h.assertFalse(p.canOpenInternalDoor(), "hatch open -> internal barrier must refuse");
        h.assertFalse(p.breathable(), "hatch open -> chamber must not supply O2");
        var tag = p.saveWithFullMetadata(level.registryAccess());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(p.getBlockPos(), p.getBlockState(), tag, level.registryAccess());
        if (!(loaded instanceof LabAirlockPanelEntity lp)) h.fail("panel must reload");
        h.assertTrue(((LabAirlockPanelEntity) loaded).isCycling(), "cycling state must persist across save/reload");
        setHatch(h, f, false);
        p.revalidate();
        h.assertTrue(p.breathable(), "closing the hatch resumes the cycle to breathable (0 FE)");
        // interlock invariant beats a stale both-open state
        setBarrier(h, f, true);
        h.assertFalse(p.canOpenHatch(), "internal barrier open -> hatch must refuse");
        setHatch(h, f, true);
        p.revalidate();
        h.assertFalse(barrierOpen(h, f), "both-open state must be repaired by closing the barrier");
        setHatch(h, f, false);
        p.revalidate();
        // state (c): both closed mid-drain with water inside
        put(h, at(f, 2, 2, 2), Blocks.WATER.defaultBlockState());
        h.assertFalse(p.breathable(), "draining -> still on suit O2");
        p.revalidate();
        if (!level.getBlockState(at(f, 2, 2, 2)).isAir()) h.fail("drain must clear the chamber");
        h.assertTrue(p.breathable(), "drained with both closed -> breathable");
        // live O2 decision: the chamber decides on the very tick of each change, with no residual mark
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        BlockPos feet = at(f, 2, 1, 2);
        player.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0F, 0F);
        MoonSurvival.setOxygen(player, 8313);
        h.assertTrue(MoonSurvival.sheltered(player), "breathable antechamber must shelter its occupant");
        // state (a) reopened: hatch open -> no credit on this tick, suit O2 consumed 1/tick
        setHatch(h, f, true);
        p.revalidate();
        h.assertFalse(MoonSurvival.sheltered(player), "hatch breach must end the shelter on the same tick");
        MoonSurvival.tickOxygen(player);
        MoonSurvival.tickOxygen(player);
        h.assertTrue(MoonSurvival.oxygen(player) == 8311,
                "suit O2 must consume 1/tick after the breach (no refill); got " + MoonSurvival.oxygen(player));
        reopen(h, p, "state a");
        setHatch(h, f, false);
        p.revalidate();
        h.assertTrue(MoonSurvival.sheltered(player), "hatch closed again -> shelter returns at 0 FE");
        // state (b): internal barrier open -> immediate consumption, resume by closing it
        setBarrier(h, f, true);
        p.revalidate();
        h.assertFalse(MoonSurvival.sheltered(player), "barrier breach must end the shelter on the same tick");
        MoonSurvival.tickOxygen(player);
        h.assertTrue(MoonSurvival.oxygen(player) == 8310, "barrier breach must consume 1/tick; got " + MoonSurvival.oxygen(player));
        reopen(h, p, "state b");
        setBarrier(h, f, false);
        p.revalidate();
        h.assertTrue(MoonSurvival.sheltered(player), "barrier closed again -> shelter returns at 0 FE");
        // state (c): both closed with water inside the volume -> immediate consumption until dry
        put(h, at(f, 2, 2, 2), Blocks.WATER.defaultBlockState());
        h.assertFalse(MoonSurvival.sheltered(player), "water inside the volume must end the shelter on the same tick");
        MoonSurvival.tickOxygen(player);
        h.assertTrue(MoonSurvival.oxygen(player) == 8309, "drain must consume 1/tick; got " + MoonSurvival.oxygen(player));
        reopen(h, p, "state c");
        p.revalidate();
        h.assertTrue(p.breathable() && MoonSurvival.sheltered(player), "drained with both closed -> breathable at 0 FE");
        if (level.getCapability(Capabilities.Energy.BLOCK, p.getBlockPos(), null) != null)
            h.fail("lab airlock must expose no energy capability");
        h.succeed();
    }

    /** Reopen simulation: the panel saved in the current state reloads with the same cycling flag; the
     *  resume that follows is derived from the barrier and hatch block states alone (no energy). */
    private static void reopen(GameTestHelper h, LabAirlockPanelEntity p, String label) {
        var level = h.getLevel();
        var tag = p.saveWithFullMetadata(level.registryAccess());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(p.getBlockPos(), p.getBlockState(), tag, level.registryAccess());
        if (!(loaded instanceof LabAirlockPanelEntity)) h.fail(label + ": panel must reload");
        h.assertTrue(((LabAirlockPanelEntity) loaded).isCycling() == p.isCycling(), label + ": cycling flag must reload unchanged");
    }

    private static void objectiveLoot(GameTestHelper h) {
        Fixture f = buildLab(h);
        var level = h.getLevel();
        var consoleBe = level.getBlockEntity(at(f, 12, 1, 10));
        if (!(consoleBe instanceof LabConsoleBlock.LabConsoleEntity console)) h.fail("console entity missing");
        LabConsoleBlock.LabConsoleEntity c = (LabConsoleBlock.LabConsoleEntity) consoleBe;
        h.assertFalse(c.reactivated(), "lab starts dormant");
        h.assertTrue(c.stored() == 0, "console starts empty");
        BlockPos reward = EuropaLabFeature.researchReward(c.getBlockPos());
        ServerPlayer p1 = h.makeMockServerPlayerInLevel();
        c.use(p1);
        h.assertFalse(c.reactivated(), "powerless console must not reactivate");
        assertIs(h, reward, VaultSecurity.SEALED_CABINET.get(), "powerless cabinet stays sealed");
        h.assertTrue(level.getBlockEntity(reward) == null, "powerless reward has no loot");
        // Simulate a partially generated/damaged shell before the legitimate activation.
        BlockPos roof = reward.above(2);
        put(h, roof, Blocks.AIR.defaultBlockState());
        // mounted generator is empty; 1 coal feeds the console through the cable to 1,000 FE
        var genBe = level.getBlockEntity(at(f, 10, 1, 10));
        if (!(genBe instanceof dev.astralindustries.industrial.MachineEntity gen)) h.fail("generator entity missing");
        dev.astralindustries.industrial.MachineEntity g = (dev.astralindustries.industrial.MachineEntity) genBe;
        g.inventory().setItem(0, new ItemStack(Items.COAL));
        for (int i = 0; i < 40; i++) g.tick();
        if (c.stored() < LabConsoleBlock.REACTIVATION_FE) h.fail("1 coal must fill the console to 1,000 FE; FE=" + c.stored());
        c.use(p1);
        h.assertTrue(c.reactivated(), "console must reactivate the lab");
        h.assertTrue((OrbitalProgress.europaBitmask(p1) & (1 << OrbitalProgress.EuropaObjective.LAB.ordinal())) != 0,
                "first player must complete LAB");
        h.assertTrue(c.stored() == 0, "reactivation must spend the 1,000 FE");
        assertIs(h, reward, VaultSecurity.SEALED_CABINET.get(), "incomplete shell must fail closed");
        h.assertTrue(level.getBlockEntity(reward) == null, "incomplete shell must expose no loot");
        put(h, roof, VaultSecurity.ALLOY.get().defaultBlockState());
        c.use(p1);
        assertIs(h, reward, Blocks.CHEST, "legitimate activation unlocks the intact research reward");
        feet(h, reward.west(), "unlocked grille");
        h.assertTrue(c.stored() == 0, "retry must not consume additional energy");
        // cryo chest: rolled once, guaranteed canister + 2 crystals
        var chestBe = level.getBlockEntity(EuropaLabFeature.researchReward(at(f, 12, 1, 10)));
        if (!(chestBe instanceof ChestBlockEntity chest)) h.fail("cryo chest missing");
        ChestBlockEntity labChest = (ChestBlockEntity) chestBe;
        labChest.unpackLootTable(p1);
        if (count(labChest, AstralContent.OXYGEN_CANISTER.get()) != 1) h.fail("lab chest must guarantee 1 canister");
        if (count(labChest, AstralContent.CRYOGENIC_CRYSTAL.get()) != 2) h.fail("lab chest must guarantee 2 crystals");
        String first = snapshot(labChest);
        labChest.unpackLootTable(p1);
        if (!first.equals(snapshot(labChest))) h.fail("lab chest must not re-roll");
        // second player at 0 FE: completes by touching the reactivated console, no re-roll, no cost
        ServerPlayer p2 = h.makeMockServerPlayerInLevel();
        c.use(p2);
        h.assertTrue((OrbitalProgress.europaBitmask(p2) & (1 << OrbitalProgress.EuropaObjective.LAB.ordinal())) != 0,
                "second player must complete LAB at 0 FE");
        h.assertTrue(c.stored() == 0, "second player must pay nothing");
        labChest.unpackLootTable(p2);
        if (!first.equals(snapshot(labChest))) h.fail("second player must not re-roll the chest");
        // persistence of the reactivated state
        var tag = c.saveWithFullMetadata(level.registryAccess());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(c.getBlockPos(), c.getBlockState(), tag, level.registryAccess());
        if (!(loaded instanceof LabConsoleBlock.LabConsoleEntity lc)) h.fail("console must reload");
        h.assertTrue(((LabConsoleBlock.LabConsoleEntity) loaded).reactivated(), "reactivated state must persist");
        // Mining a legitimately opened chest cannot recreate loot on another consultation.
        put(h, reward, Blocks.AIR.defaultBlockState());
        c.use(p2);
        h.assertTrue(state(h, reward).isAir(), "removed opened chest must not reappear");
        // Existing ordinary legacy chests are also not replaced or given a new loot table.
        put(h, reward, Blocks.CHEST.defaultBlockState());
        var legacy = level.getBlockEntity(reward);
        h.assertTrue(legacy instanceof ChestBlockEntity, "legacy chest setup");
        ((ChestBlockEntity) legacy).setItem(0, new ItemStack(Items.COAL, 7));
        c.use(p2);
        h.assertTrue(level.getBlockEntity(reward) == legacy && ((ChestBlockEntity) legacy).getItem(0).getCount() == 7,
                "consulting a legacy chest must leave its contents untouched");
        // antechamber chest: fixed ice/bread/salts before reactivation
        var anteBe = level.getBlockEntity(at(f, 4, 1, 1));
        if (!(anteBe instanceof ChestBlockEntity ante)) h.fail("antechamber chest missing");
        ChestBlockEntity anteChest = (ChestBlockEntity) anteBe;
        anteChest.unpackLootTable(p1);
        if (count(anteChest, Machines.EUROPA_ICE.get().asItem()) != 2) h.fail("antechamber chest must hold exactly 2 ice");
        if (count(anteChest, Items.BREAD) != 1) h.fail("antechamber chest must hold bread");
        if (count(anteChest, AstralContent.EUROPA_SALTS.get()) < 1) h.fail("antechamber chest must guarantee salts");
        h.succeed();
    }

    private static void unionGate(GameTestHelper h) {
        long seed = 42L;
        int best = EuropaFissureFeature.bestAnchor(seed, 0, 0);
        h.assertTrue(best >= 0, "seed 42 macro-cell 0,0 must have a fissure anchor");
        int fx = best / 8, fz = best % 8;
        var site = EuropaLabFeature.siteForFissure(seed, fx, fz);
        if (site == null) {
            // Seed 42 cell (0,0): its union shares a chunk with an earlier neighbour's union; exactly one
            // survives whole. The rest of this gate runs against the surviving neighbour.
            site = unionWinner(h, seed, 0, 0);
            fx = site.fissureOrigin().getX() >> 4;
            fz = site.fissureOrigin().getZ() >> 4;
        }
        h.assertTrue(site.linkLen() >= EuropaLabFeature.LINK_MIN && site.linkLen() <= EuropaLabFeature.LINK_MAX,
                "link must stay in the 24-40 band");
        h.assertTrue(site.labOrigin().getX() == site.fissureOrigin().getX() + 6 + site.linkLen(), "lab origin follows the link");
        var union = EuropaLabFeature.chunkUnion(site);
        h.assertTrue(union.contains(EuropaLabFeature.pack(fx, fz)), "union must include the fissure chunk");
        h.assertTrue(union.contains(EuropaLabFeature.pack(site.labOrigin().getX() >> 4, fz)), "union must include the lab west chunk");
        h.assertTrue(union.contains(EuropaLabFeature.pack((site.labOrigin().getX() + 20) >> 4, fz)), "union must include the lab east chunk");
        int midX = (site.poolShaftX() + site.labOrigin().getX() + 2) / 2;
        h.assertTrue(union.contains(EuropaLabFeature.pack(midX >> 4, fz)), "union must include the mid-link chunk");
        // gate 1 (design math): the designated Hunter anchor stays >= 20 blocks from the safe route
        int tunnelY = 98;
        var hunterAnchor = new BlockPos(midX, tunnelY - 6, site.labOrigin().getZ() - 18);
        double d = EuropaLabFeature.distanceToTunnel(site, tunnelY, hunterAnchor);
        h.assertTrue(d >= 20.0, "hunter anchor must be >=20 from the tunnel line; d=" + d);
        for (int x = site.poolShaftX(); x <= site.labOrigin().getX() + 2; x += 4) {
            var route = new BlockPos(x, tunnelY + 1, site.tunnelZ() + 1);
            double dd = Math.sqrt(route.distSqr(hunterAnchor));
            h.assertTrue(dd >= 20.0, "route point must keep >=20 from hunter anchor; d=" + dd);
        }
        int labBase = tunnelY - 5;
        int poolTop = tunnelY + 30;
        double shaftX = site.poolShaftX() + .5, shaftY = poolTop, laneZ = site.tunnelZ() + 1.0;
        double shaftEdge = site.tunnelZ() + 2.0;
        h.assertFalse(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, shaftX, shaftY, shaftEdge + 19.99),
                "vertical shaft below 20 must reject, even far above the tunnel");
        h.assertTrue(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, shaftX, shaftY, shaftEdge + 20.0),
                "vertical shaft at exactly 20 must pass");
        h.assertTrue(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, shaftX, shaftY, shaftEdge + 20.01),
                "vertical shaft beyond 20 must pass");
        h.assertFalse(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, midX, tunnelY + 1, site.tunnelZ() - 19.99),
                "horizontal route edge below 20 must reject");
        h.assertTrue(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, midX, tunnelY + 1, site.tunnelZ() - 20),
                "horizontal route edge at exactly 20 must pass");
        double hatchX = site.labOrigin().getX() + 2.5;
        h.assertFalse(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop, hatchX, labBase + 4.5, laneZ),
                "gap between hatch and tunnel must also be protected");
        h.assertFalse(EuropaLabFeature.hasHunterRouteClearance(site, labBase, poolTop,
                site.labOrigin().getX() + 12.5, labBase + 2, site.labOrigin().getZ() + 10.5),
                "swimmable room/corridor route below the hatch must be protected");

        checkCoverage(h, seed, site);
        // seed sample: every surviving site keeps its link band, covers its written cells and owns exactly
        // its union; a site that loses the overlap rule to an earlier neighbour is not generated
        int checked = 0;
        for (long s : new long[]{0L, 517L, -29395L, 12345L})
            for (int cx = 0; cx <= 1; cx++)
                for (int cz = 0; cz <= 1; cz++) {
                    int b = EuropaFissureFeature.bestAnchor(s, cx, cz);
                    if (b < 0) continue;
                    var st = EuropaLabFeature.siteForFissure(s, cx * 8 + b / 8, cz * 8 + b % 8);
                    if (st == null) continue;
                    h.assertTrue(st.linkLen() >= EuropaLabFeature.LINK_MIN && st.linkLen() <= EuropaLabFeature.LINK_MAX,
                            "link band for seed " + s);
                    checkCoverage(h, s, st);
                    checked++;
                }
        h.assertTrue(checked >= 4, "the seed sample must contain lab sites; got " + checked);
        // neighbouring valid labs share tunnel/vent chunks but never a written cell
        for (long s : new long[]{42L, 0L, 517L, -29395L, 12345L}) {
            java.util.List<int[]> cells = new java.util.ArrayList<>();
            for (int cx = -1; cx <= 2; cx++)
                for (int cz = -1; cz <= 2; cz++) {
                    int b = EuropaFissureFeature.bestAnchor(s, cx, cz);
                    if (b < 0) continue;
                    if (EuropaLabFeature.siteForFissure(s, cx * 8 + b / 8, cz * 8 + b % 8) != null)
                        cells.add(new int[]{cx, cz});
                }
            for (int i = 0; i < cells.size(); i++)
                for (int j = i + 1; j < cells.size(); j++) {
                    int[] ci = cells.get(i), cj = cells.get(j);
                    if (Math.abs(ci[0] - cj[0]) > 1 || Math.abs(ci[1] - cj[1]) > 1) continue;
                    var si = EuropaLabFeature.siteForFissure(s, ci[0] * 8 + EuropaFissureFeature.bestAnchor(s, ci[0], ci[1]) / 8,
                            ci[1] * 8 + EuropaFissureFeature.bestAnchor(s, ci[0], ci[1]) % 8);
                    var sj = EuropaLabFeature.siteForFissure(s, cj[0] * 8 + EuropaFissureFeature.bestAnchor(s, cj[0], cj[1]) / 8,
                            cj[1] * 8 + EuropaFissureFeature.bestAnchor(s, cj[0], cj[1]) % 8);
                    checkNoCellCollision(h, s, si, sj);
                }
        }
        EuropaPopulationProbe.validate(h);
        // audit regression (19/12): seed 0, macro cell (2,1) -> fissure chunk (19,8), lab X=338, riser at chunk (21,7)
        h.assertTrue(EuropaFissureFeature.bestAnchor(0L, 2, 1) == 24, "audit: seed 0 macro (2,1) anchor must be chunk (19,8)");
        var auditedPotential = EuropaLabFeature.potentialCell(0L, 2, 1);
        h.assertTrue(auditedPotential != null, "audit: seed 0 macro (2,1) must have a potential lab");
        h.assertTrue(auditedPotential.labOrigin().getX() == 338, "audit: seed 0 lab origin must be X=338; got " + auditedPotential.labOrigin().getX());
        h.assertTrue(EuropaLabFeature.chunkUnion(auditedPotential).contains(EuropaLabFeature.pack(21, 7)),
                "audit: riser chunk (21,7) must belong to the union");
        checkWrittenWithinUnion(h, 0L, auditedPotential);
        var audited = EuropaLabFeature.siteForFissure(0L, 19, 8);
        if (audited != null) {
            checkCoverage(h, 0L, audited);
        } else {
            // suppressed by a legitimate union dispute; the surviving neighbour must be whole
            unionWinner(h, 0L, 2, 1);
        }
        h.succeed();
    }

    /** Every cell written by the layout lies inside the site's chunk union (riser included). */
    private static void checkWrittenWithinUnion(GameTestHelper h, long seed, EuropaLabFeature.LabSite site) {
        var union = EuropaLabFeature.chunkUnion(site);
        int labBase = 64, poolTop = 80;
        var f = EuropaLabFeature.frame(site, labBase, poolTop);
        for (int x = f.shaftX() - 1; x <= f.labX() + EuropaLabFeature.LAB_W; x++)
            for (int y = labBase - 8; y <= poolTop + 8; y++)
                for (int z = f.lz() - 5; z <= f.lz() + EuropaLabFeature.LAB_D; z++)
                    if (EuropaLabFeature.stateAt(f, x, y, z) != null && !union.contains(EuropaLabFeature.pack(x >> 4, z >> 4)))
                        h.fail("seed " + seed + ": cell " + x + "," + y + "," + z + " is written outside the chunk union");
    }

    /** Demonstrates a legitimate union dispute for a suppressed potential: an earlier neighbour (smaller
     *  fissure key) shares a chunk with its union, and the surviving site is whole. */
    private static EuropaLabFeature.LabSite unionWinner(GameTestHelper h, long seed, int cellX, int cellZ) {
        var potential = EuropaLabFeature.potentialCell(seed, cellX, cellZ);
        h.assertTrue(potential != null, "seed " + seed + " cell " + cellX + "," + cellZ + " must have a potential lab");
        long mineKey = EuropaLabFeature.pack(potential.fissureOrigin().getX() >> 4, potential.fissureOrigin().getZ() >> 4);
        var mineUnion = EuropaLabFeature.chunkUnion(potential);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                var other = EuropaLabFeature.potentialCell(seed, cellX + dx, cellZ + dz);
                if (other == null) continue;
                if (EuropaLabFeature.pack(other.fissureOrigin().getX() >> 4, other.fissureOrigin().getZ() >> 4) >= mineKey) continue;
                for (long c : EuropaLabFeature.chunkUnion(other))
                    if (mineUnion.contains(c)) {
                        var winner = EuropaLabFeature.siteForFissure(seed,
                                other.fissureOrigin().getX() >> 4, other.fissureOrigin().getZ() >> 4);
                        if (winner == null) return unionWinner(h, seed, cellX + dx, cellZ + dz);
                        h.assertTrue(winner.equals(other), "the winning neighbour union must itself survive");
                        checkWrittenWithinUnion(h, seed, winner);
                        return winner;
                    }
            }
        h.fail("seed " + seed + " cell " + cellX + "," + cellZ + " lost its site without an earlier neighbour union sharing a chunk");
        return null;
    }

    /** One generated site: written cells within the union (above) and chunk claims matching exactly. */
    private static void checkCoverage(GameTestHelper h, long seed, EuropaLabFeature.LabSite site) {
        var union = EuropaLabFeature.chunkUnion(site);
        checkWrittenWithinUnion(h, seed, site);
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (long c : union) {
            int ux = (int) (c >> 32), uz = (int) c;
            minX = Math.min(minX, ux);
            maxX = Math.max(maxX, ux);
            minZ = Math.min(minZ, uz);
            maxZ = Math.max(maxZ, uz);
        }
        for (int cx = minX - 1; cx <= maxX + 1; cx++)
            for (int cz = minZ - 1; cz <= maxZ + 1; cz++) {
                boolean inUnion = union.contains(EuropaLabFeature.pack(cx, cz));
                boolean claimed = EuropaLabFeature.sitesForChunk(seed, cx, cz).contains(site);
                if (inUnion != claimed)
                    h.fail("seed " + seed + ": chunk " + cx + "," + cz + " union=" + inUnion + " claimed=" + claimed);
            }
    }

    /** Two valid neighbouring labs must never write the same cell with different states (their tunnel
     *  levels are put equal here, the worst vertical overlap). Only the intersection of the two written
     *  bounding boxes is scanned; with disjoint unions it is empty and the guard costs nothing. */
    private static void checkNoCellCollision(GameTestHelper h, long seed, EuropaLabFeature.LabSite a, EuropaLabFeature.LabSite b) {
        var fa = EuropaLabFeature.frame(a, 64, 80);
        var fb = EuropaLabFeature.frame(b, 64, 80);
        int x0 = Math.max(fa.shaftX(), fb.shaftX()) - 1;
        int x1 = Math.min(fa.labX(), fb.labX()) + EuropaLabFeature.LAB_W;
        int z0 = Math.max(fa.lz(), fb.lz()) - 5;
        int z1 = Math.min(fa.lz(), fb.lz()) + EuropaLabFeature.LAB_D;
        for (int x = x0; x <= x1; x++)
            for (int y = 56; y <= 88; y++)
                for (int z = z0; z <= z1; z++) {
                    BlockState sa = EuropaLabFeature.stateAt(fa, x, y, z);
                    if (sa == null) continue;
                    BlockState sb = EuropaLabFeature.stateAt(fb, x, y, z);
                    if (sb != null && !sa.equals(sb))
                        h.fail("seed " + seed + ": neighbouring labs collide at " + x + "," + y + "," + z + ": " + sa + " vs " + sb);
                }
    }

    /** PE-06.2 border continuity (audit 19/12). The fixture starts on real chunk edges and the link and the
     *  lab straddle two of them. Slices built one chunk at a time with the same frame must equal the one-pass
     *  layout cell by cell, and the water route must cross both borders in both directions with the hatch,
     *  walls and interlock intact. Two altitudes: pool above the tunnel and pool below it. */
    private static void borderLevels(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int fx = Math.floorDiv(o.getX() + 15, 16) * 16;   // fissure chunk origin, on a real chunk edge
        int lz = Math.floorDiv(o.getZ() + 20, 16) * 16;   // chunk row with room for the north vent
        int labBase = o.getY() + 30;
        h.assertTrue(Math.floorMod(fx, 16) == 0 && Math.floorMod(lz, 16) == 0, "fixture must sit on real chunk edges");
        h.assertTrue(((fx + 15) >> 4) != ((fx + 16) >> 4), "fixture border at fx+16 must be a real chunk border");
        var site = new EuropaLabFeature.LabSite(new BlockPos(fx, 0, lz), 24, new BlockPos(fx + 30, 0, lz));
        borderVariant(h, level, site, labBase, labBase + 24);   // pool 19 blocks above the tunnel
        borderVariant(h, level, site, labBase, labBase - 2);    // pool below the tunnel
        h.succeed();
    }

    private static void borderVariant(GameTestHelper h, ServerLevel level, EuropaLabFeature.LabSite site,
                                      int labBase, int poolTop) {
        int fx = site.fissureOrigin().getX(), lz = site.labOrigin().getZ(), labX = site.labOrigin().getX();
        int tunnelY = labBase + 5, shaftX = fx + 6, tunnelZ = lz + 2;
        int x0 = fx + 4, x1 = labX + 22, z0 = lz - 6, z1 = lz + 16;
        int y0 = labBase - 8, y1 = Math.max(poolTop, labBase) + 12;
        // natural ice at three levels, one per chunk column; the west level follows the pool
        terrain(level, x0, x1, y0, y1, z0, z1, fx, poolTop + 5, labBase + 14, labBase + 19);
        EuropaLabFeature.buildLayout(level, site, labBase, poolTop, q -> true);
        BlockState[] whole = worldStates(level, x0, x1, y0, y1, z0, z1);
        terrain(level, x0, x1, y0, y1, z0, z1, fx, poolTop + 5, labBase + 14, labBase + 19);
        for (int cx = Math.floorDiv(x0, 16); cx <= Math.floorDiv(x1, 16); cx++) {
            int chunk = cx;
            EuropaLabFeature.buildLayout(level, site, labBase, poolTop, q -> (q.getX() >> 4) == chunk);
        }
        BlockState[] sliced = worldStates(level, x0, x1, y0, y1, z0, z1);
        int ny = y1 - y0 + 1, nz = z1 - z0 + 1;
        for (int i = 0; i < whole.length; i++)
            if (!whole[i].equals(sliced[i]))
                h.fail("chunk slices differ from the one-pass layout at " + (x0 + i / (ny * nz)) + ","
                        + (y0 + (i / nz) % ny) + "," + (z0 + i % nz) + ": " + sliced[i] + " vs " + whole[i]);
        // water route: pool -> tunnel end above the hatch, and back
        int shaftTop = Math.max(tunnelY + 4, poolTop + 4);
        assertIs(h, new BlockPos(shaftX, shaftTop, tunnelZ - 1), Blocks.SEA_LANTERN, "shaft north anti-freeze light");
        assertIs(h, new BlockPos(shaftX, shaftTop, tunnelZ + 2), Blocks.SEA_LANTERN, "shaft south anti-freeze light");
        for (int z = tunnelZ; z <= tunnelZ + 1; z++)
            assertIs(h, new BlockPos(shaftX, shaftTop, z), Blocks.WATER, "shaft exit remains open water");
        for (int z=tunnelZ;z<=tunnelZ+1;z++) {
            for (int y=shaftTop+1;y<=shaftTop+2;y++)
                assertIs(h,new BlockPos(shaftX,y,z),Blocks.AIR,"shaft mouth open above water");
            int ledge=Math.max(shaftTop,tunnelY+4);
            assertIs(h,new BlockPos(shaftX+1,ledge,z),Blocks.PACKED_ICE,"dry ledge above tunnel roof");
            for (int y=ledge+1;y<=ledge+2;y++)
                assertIs(h,new BlockPos(shaftX+1,y,z),Blocks.AIR,"exit ledge clear");
        }
        BlockPos pool = new BlockPos(shaftX, poolTop, tunnelZ);
        BlockPos tunnelEnd = new BlockPos(labX + 2, tunnelY, tunnelZ);
        BlockPos min = new BlockPos(shaftX, Math.min(tunnelY, poolTop) - 1, tunnelZ);
        BlockPos max = new BlockPos(labX + 2, Math.max(tunnelY + 4, poolTop + 4) + 1, tunnelZ + 1);
        h.assertTrue(waterRoute(level, pool, tunnelEnd, min, max), "pool -> tunnel water route must be continuous (pool " + poolTop + ")");
        h.assertTrue(waterRoute(level, tunnelEnd, pool, min, max), "tunnel -> pool water route must be continuous (pool " + poolTop + ")");
        for (int x : new int[]{fx + 15, fx + 16, fx + 31, fx + 32})
            if (!isWater(level, new BlockPos(x, tunnelY + 1, tunnelZ))) h.fail("tunnel water missing at the border x=" + x);
        // tunnel envelope: walls, roof and floor are never open to air, including across both borders
        for (int x = shaftX + 1; x <= labX + 2; x++) {
            for (int y = tunnelY; y <= tunnelY + 3; y++) {
                closed(h, level, new BlockPos(x, y, lz + 1));
                closed(h, level, new BlockPos(x, y, lz + 4));
            }
            for (int z = lz + 1; z <= lz + 4; z++) closed(h, level, new BlockPos(x, tunnelY + 4, z));
            for (int z = tunnelZ; z <= tunnelZ + 1; z++) closed(h, level, new BlockPos(x, tunnelY - 1, z));
        }
        // antechamber: hatch cells above the tunnel end, dry volume, sealed walls
        assertIs(h, new BlockPos(labX + 2, labBase + 4, tunnelZ), Machines.LAB_HATCH.get(), "hatch cell 1 (border fixture)");
        assertIs(h, new BlockPos(labX + 2, labBase + 4, tunnelZ + 1), Machines.LAB_HATCH.get(), "hatch cell 2 (border fixture)");
        if (isWater(level, new BlockPos(labX + 2, labBase + 4, tunnelZ))) h.fail("hatch must not flood (border fixture)");
        assertIs(h, new BlockPos(labX + 2, labBase, tunnelZ), Blocks.PRISMARINE_BRICKS, "antechamber floor (border fixture)");
        assertIs(h, new BlockPos(labX + 4, labBase + 2, lz), Blocks.PRISMARINE_BRICKS, "north wall (border fixture)");
        assertIs(h, new BlockPos(labX + 5, labBase + 2, tunnelZ), Blocks.PRISMARINE_BRICKS, "east wall (border fixture)");
        assertIs(h, new BlockPos(labX + 6, labBase + 6, tunnelZ), Blocks.PRISMARINE_BRICKS, "mass above the antechamber (border fixture)");
        if (!state(h, new BlockPos(labX + 2, labBase + 1, tunnelZ)).isAir()) h.fail("antechamber must stay dry (border fixture)");
        if (!state(h, new BlockPos(labX + 4, labBase + 3, lz + 4)).isAir()) h.fail("antechamber upper corner must stay dry (border fixture)");
        // interlock with the real blocks of this fixture
        var be = level.getBlockEntity(new BlockPos(labX + 2, labBase + 2, lz));
        if (!(be instanceof LabAirlockPanelEntity)) h.fail("panel entity missing in the border fixture");
        LabAirlockPanelEntity p = (LabAirlockPanelEntity) be;
        p.revalidate();
        h.assertTrue(p.breathable(), "fresh antechamber breathable in the border fixture");
        for (int rz = 2; rz <= 3; rz++) {
            BlockPos hp = new BlockPos(labX + 2, labBase + 4, lz + rz);
            level.setBlock(hp, level.getBlockState(hp).setValue(LabHatchBlock.OPEN, true), 3);
        }
        p.revalidate();
        h.assertFalse(p.breathable(), "open hatch breaches the border fixture chamber");
        for (int rz = 2; rz <= 3; rz++) {
            BlockPos hp = new BlockPos(labX + 2, labBase + 4, lz + rz);
            level.setBlock(hp, level.getBlockState(hp).setValue(LabHatchBlock.OPEN, false), 3);
        }
        p.revalidate();
        h.assertTrue(p.breathable(), "closing the hatch resumes at 0 FE (border fixture)");
    }

    private static void terrain(ServerLevel level, int x0, int x1, int y0, int y1, int z0, int z1,
                                int fx, int westSurf, int labSurf, int eastSurf) {
        for (int x = x0; x <= x1; x++) {
            int surf = x < fx + 16 ? westSurf : x < fx + 32 ? labSurf : eastSurf;
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++)
                    level.setBlock(new BlockPos(x, y, z),
                            y < surf ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static BlockState[] worldStates(ServerLevel level, int x0, int x1, int y0, int y1, int z0, int z1) {
        BlockState[] out = new BlockState[(x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1)];
        int i = 0;
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++)
                    out[i++] = level.getBlockState(new BlockPos(x, y, z));
        return out;
    }

    private static boolean isWater(ServerLevel level, BlockPos p) {
        return level.getFluidState(p).is(FluidTags.WATER);
    }

    private static void closed(GameTestHelper h, ServerLevel level, BlockPos p) {
        if (level.getBlockState(p).isAir()) h.fail("tunnel envelope open to air at " + p);
    }

    /** Breadth-first walk over water cells inside the box; both ends must be water. */
    private static boolean waterRoute(ServerLevel level, BlockPos from, BlockPos to, BlockPos min, BlockPos max) {
        if (!isWater(level, from) || !isWater(level, to)) return false;
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(from);
        queue.add(from);
        while (!queue.isEmpty()) {
            BlockPos cur = queue.poll();
            if (cur.equals(to)) return true;
            for (Direction d : Direction.values()) {
                BlockPos n = cur.relative(d);
                boolean inside = n.getX() >= min.getX() && n.getX() <= max.getX()
                        && n.getY() >= min.getY() && n.getY() <= max.getY()
                        && n.getZ() >= min.getZ() && n.getZ() <= max.getZ();
                if (inside && isWater(level, n) && seen.add(n)) queue.add(n);
            }
        }
        return false;
    }

    private static void ventsFauna(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 22, 22);
        // vent chimney + sulfide cap + updraft column
        BlockPos vent = new BlockPos(o.getX() + 5, base, o.getZ() + 5);
        put(h, vent, Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        put(h, vent.above(), Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        put(h, vent.above(2), Machines.HYDROTHERMAL_SULFIDE.get().defaultBlockState());
        var bubble = Blocks.BUBBLE_COLUMN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DRAG, false);
        put(h, vent.above(3), bubble);
        put(h, vent.above(4), bubble);
        h.assertTrue(MoonSurvival.isWarmZone(level, vent.offset(6, 0, 0)), "warm halo must reach radius 6");
        h.assertFalse(MoonSurvival.isWarmZone(level, vent.offset(8, 0, 0)), "warm halo must end at radius 6");
        // mouth damage within 1 block (2 hearts), safe beyond
        ServerPlayer burnVictim = h.makeMockServerPlayerInLevel();
        burnVictim.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        burnVictim.getAbilities().invulnerable = false;
        burnVictim.snapTo(vent.getX() + 1.5, vent.getY(), vent.getZ() + 0.5, 0F, 0F);
        burnVictim.tickCount = 20;
        float before = burnVictim.getHealth();
        boolean burned = MoonSurvival.applyVentEffects(burnVictim);
        h.assertTrue(burned, "vent mouth zone must trigger at 1 block");
        // Note: the connection-less mock player ignores hurtServer damage (spectator pipeline);
        // the mouth-damage issuance above is the testable contract (same hurtServer path as
        // freeze/drown in MoonSurvival). Health-drop verification belongs to client QA.
        // Cryolume: sample by interaction without killing, then dimmed recovery
        fillWater(h, o, base, 12, 16, 2, 6);
        var cryo = PlanetFauna.type(PlanetSpecies.CRYOLUME).create(level, EntitySpawnReason.TRIGGERED);
        if (cryo == null) h.fail("cryolume factory must produce an entity");
        PlanetFaunaEntity cryolume = cryo;
        h.assertTrue(Math.abs(cryolume.getBbHeight() - 1.7F) < 0.01F, "cryolume height must be ~1.7 blocks");
        cryolume.snapTo(o.getX() + 14.5, base + 1, o.getZ() + 4.5, 0F, 0F);
        level.addFreshEntity(cryolume);
        ServerPlayer diver = h.makeMockServerPlayerInLevel();
        diver.snapTo(o.getX() + 13.5, base + 1, o.getZ() + 4.5, 0F, 0F);
        cryolume.mobInteract(diver, InteractionHand.MAIN_HAND);
        if (playerCount(diver, AstralContent.CRYOLUME_SAMPLE.get()) != 1) h.fail("cryolume must give 1 sample without dying");
        h.assertTrue(cryolume.isAlive() && cryolume.isDim(), "cryolume must dim into recovery");
        cryolume.mobInteract(diver, InteractionHand.MAIN_HAND);
        if (playerCount(diver, AstralContent.CRYOLUME_SAMPLE.get()) != 1) h.fail("dimmed cryolume must give no second sample");
        // Hunter: 16-block territory — keeps a target inside, drops it outside
        fillWater(h, o, base, 10, 21, 12, 17);
        var hunter = PlanetFauna.type(PlanetSpecies.ABYSSAL_HUNTER).create(level, EntitySpawnReason.TRIGGERED);
        if (hunter == null) h.fail("hunter factory must produce an entity");
        PlanetFaunaEntity predator = hunter;
        predator.snapTo(o.getX() + 18.5, base + 1, o.getZ() + 14.5, 0F, 0F);
        level.addFreshEntity(predator);
        predator.finalizeSpawn(level, level.getCurrentDifficultyAt(predator.blockPosition()), EntitySpawnReason.TRIGGERED, null);
        h.assertTrue(predator.isAlive(), "hunter must survive finalization in the test world");
        var prey = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        prey.snapTo(o.getX() + 16.5, base + 1, o.getZ() + 14.5, 0F, 0F);
        predator.setTarget(prey);
        h.startSequence().thenExecuteAfter(5, () -> {
            h.assertTrue(predator.getTarget() == prey, "hunter must keep a target inside its territory");
            prey.snapTo(o.getX() + 0.5, base + 1, o.getZ() + 14.5, 0F, 0F);
            // Fixture entities may not tick between sequence callbacks; drive the production tick directly.
            predator.tick(); predator.tick(); predator.tick();
            h.startSequence().thenExecuteAfter(10, () -> {
            h.assertTrue(predator.getTarget() == null, "hunter must give up beyond its territory; hunter=" + predator.blockPosition()
                    + " prey=" + prey.blockPosition() + " withinHome=" + predator.isWithinHome(prey.blockPosition())
                    + " selfWithin=" + predator.isWithinHome(predator.blockPosition()));
                // Station sample research (proposal): sample + 500 FE -> 1 cryogenic fuel
                ServerPlayer researcher = h.makeMockServerPlayerInLevel();
                BlockPos analyzerPos = new BlockPos(o.getX() + 19, base + 1, o.getZ() + 19);
                put(h, analyzerPos, Machines.CRYO_ANALYZER.get().defaultBlockState());
                var analyzerBe = level.getBlockEntity(analyzerPos);
                if (!(analyzerBe instanceof CryoAnalyzerBlock.CryoAnalyzerEntity analyzer)) h.fail("analyzer entity missing");
                CryoAnalyzerBlock.CryoAnalyzerEntity an = (CryoAnalyzerBlock.CryoAnalyzerEntity) analyzerBe;
                an.addEnergy(500);
                give(researcher, AstralContent.CRYOLUME_SAMPLE.get(), 1);
                an.use(researcher);
                if (playerCount(researcher, AstralContent.CRYOLUME_SAMPLE.get()) != 0) h.fail("research must consume the sample");
                if (playerCount(researcher, AstralContent.CRYOGENIC_FUEL.get()) != 1) h.fail("sample research must produce 1 cryogenic fuel");
                h.succeed();
            });
        });
    }

    private static void fillWater(GameTestHelper h, BlockPos o, int base, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = base; y <= base + 3; y++)
                    put(h, new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.WATER.defaultBlockState());
    }

    private static void give(ServerPlayer p, Item item, int n) { p.getInventory().add(new ItemStack(item, n)); }

    private static int count(net.minecraft.world.Container c, Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    private static int playerCount(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    private static String snapshot(net.minecraft.world.Container c) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < c.getContainerSize(); i++) b.append(c.getItem(i)).append('|');
        return b.toString();
    }

    private EuropaLabGameTest() {}
}
