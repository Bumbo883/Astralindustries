package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-06.1 R8: mine route, station door/O2/analyzer, two players, persistence and confirmed discovery. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaR8GameTest {
    @SubscribeEvent public static void register(RegisterEvent event) {
        test(event, "europa_mine_walk", EuropaR8GameTest::mineWalk);
        test(event, "europa_station_door_o2", EuropaR8GameTest::doorO2);
        test(event, "europa_station_analyzer", EuropaR8GameTest::analyzer);
        test(event, "europa_station_unlock", EuropaR8GameTest::unlock);
        test(event, "europa_station_power", EuropaR8GameTest::power);
        test(event, "europa_station_persist", EuropaR8GameTest::persist);
        test(event, "europa_mine_discovery", EuropaR8GameTest::discovery);
        test(event, "europa_anchor_report", EuropaR8GameTest::anchorReport);
    }
    private static void test(RegisterEvent event, String n, Consumer<GameTestHelper> fn) {
        event.register(Registries.TEST_FUNCTION, r -> r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, n), fn));
    }

    private static BlockPos flat(ServerLevel level, BlockPos o, int base, int w, int d) {
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++)
                for (int y = base - 3; y <= base + 20; y++)
                    level.setBlock(new BlockPos(o.getX() + x, y, o.getZ() + z),
                            y < base ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        return new BlockPos(o.getX(), base, o.getZ());
    }

    private static void feet(GameTestHelper h, BlockPos p, String label) {
        var below = h.getLevel().getBlockState(p.below());
        if (!below.blocksMotion()) h.fail(label + " floor missing " + p + " below=" + below);
        if (!h.getLevel().getBlockState(p).isAir()) h.fail(label + " feet blocked " + p + " " + h.getLevel().getBlockState(p));
        if (!h.getLevel().getBlockState(p.above()).isAir()) h.fail(label + " head blocked " + p);
    }

    private static void mineWalk(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaMineFeature.buildLayout(level, o, base);
        if (!level.getBlockState(new BlockPos(o.getX() + 6, base, o.getZ() + 10)).blocksMotion())
            h.fail("platform missing at base=" + base + " o=" + o + " state=" + level.getBlockState(new BlockPos(o.getX() + 6, base, o.getZ() + 10)));
        // facade letreiro present (R8 boards) with the right text, surviving a save/reload roundtrip
        var signPos = new BlockPos(o.getX() + 6, base + 4, o.getZ() + 11);
        var signBe = level.getBlockEntity(signPos);
        if (!(signBe instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign)) h.fail("facade sign missing");
        net.minecraft.world.level.block.entity.SignBlockEntity signEntity = (net.minecraft.world.level.block.entity.SignBlockEntity) signBe;
        if (!signEntity.getText(true).getMessage(0, false).getString().equals("MINA")
                || !signEntity.getText(true).getMessage(1, false).getString().equals("DE GELO")) h.fail("sign text wrong");
        var signTag = signEntity.saveWithFullMetadata(level.registryAccess());
        var signLoaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(signPos, signEntity.getBlockState(), signTag, level.registryAccess());
        if (!(signLoaded instanceof net.minecraft.world.level.block.entity.SignBlockEntity)) h.fail("sign must reload");
        net.minecraft.world.level.block.entity.SignBlockEntity reloaded = (net.minecraft.world.level.block.entity.SignBlockEntity) signLoaded;
        if (!reloaded.getText(true).getMessage(1, false).getString().equals("DE GELO")) h.fail("sign text must persist");
        for (int i = 0; i < 7; i++) {
            int z = 8 - i;
            int walk = base - i;
            BlockPos step = new BlockPos(o.getX() + 9, walk - 1, o.getZ() + z);
            if (!level.getBlockState(step).is(Blocks.IRON_BLOCK))
                h.fail("step block missing at z=" + z + " state=" + level.getBlockState(step));
            if (!level.getBlockState(step.above()).isAir()) h.fail("step head blocked at z=" + z);
        }
        if (!level.getBlockState(new BlockPos(o.getX() + 8, base + 1, o.getZ() + 6)).is(Machines.MINE_PANEL.get())) h.fail("panel missing");
        if (!level.getBlockState(new BlockPos(o.getX() + 4, base + 1, o.getZ() + 8)).is(Blocks.CHEST)) h.fail("supply chest missing");
        if (!level.getBlockState(new BlockPos(o.getX() + 7, base - 6, o.getZ() + 1)).is(Blocks.CHEST)) h.fail("extraction chest missing");
        if (!level.getBlockState(new BlockPos(o.getX() + 4, base - 6, o.getZ())).is(Machines.CRYOLITE_ORE.get())) h.fail("vein missing");
        // tower per the R8 reference: continuous IRON uprights (3x3 footprint) and a dedicated
        // brace block on each face every two rows, oriented outward, whose model draws the X at
        // the face's outer plane
        if (!level.getBlockState(new BlockPos(o.getX() + 10, base + 1, o.getZ())).is(Blocks.IRON_BLOCK)) h.fail("tower base ring missing");
        for (int row = base + 2; row <= base + 12; row += 2) {
            if (!level.getBlockState(new BlockPos(o.getX() + 11, row, o.getZ() + 2)).is(Machines.TOWER_BRACE.get())) h.fail("front brace missing at row " + row);
            if (!level.getBlockState(new BlockPos(o.getX() + 11, row, o.getZ())).is(Machines.TOWER_BRACE.get())) h.fail("back brace missing at row " + row);
            if (!level.getBlockState(new BlockPos(o.getX() + 10, row, o.getZ() + 1)).is(Machines.TOWER_BRACE.get())) h.fail("west brace missing at row " + row);
            if (!level.getBlockState(new BlockPos(o.getX() + 12, row, o.getZ() + 1)).is(Machines.TOWER_BRACE.get())) h.fail("east brace missing at row " + row);
            if (!level.getBlockState(new BlockPos(o.getX() + 10, row, o.getZ())).is(Blocks.IRON_BLOCK)) h.fail("tower upright must be continuous at row " + row);
            if (row != base + 5 && !level.getBlockState(new BlockPos(o.getX() + 11, row, o.getZ() + 1)).isAir()) h.fail("section centre must stay open");
        }
        if (!level.getBlockState(new BlockPos(o.getX() + 10, base + 13, o.getZ())).is(Blocks.IRON_BLOCK)) h.fail("tower upright must reach the cap");
        // entrance walking profile (pure, pre-write heights): flat approach accepted
        int[][] good = new int[13][4];
        for (int x = 5; x <= 7; x++) for (int b = 0; b < 4; b++) good[x][b] = base - 2;
        if (!EuropaStructureSites.entranceWalkable(base, good, 5, 7)) h.fail("flat approach must be walkable");
        // mid-apron 2-block climb (audit review case) must be rejected: return trip would be trapped
        int[][] bad = new int[13][4];
        for (int x = 5; x <= 7; x++) { bad[x][0] = base; bad[x][1] = base + 2; bad[x][2] = base; bad[x][3] = base - 2; }
        if (EuropaStructureSites.entranceWalkable(base, bad, 5, 7)) h.fail("mid-apron 2-block climb must be rejected");
        // cliff right after the apron must be rejected
        int[][] cliff = new int[13][4];
        for (int x = 5; x <= 7; x++) for (int b = 0; b < 4; b++) cliff[x][b] = base - 2;
        cliff[6][3] = base - 8;
        if (EuropaStructureSites.entranceWalkable(base, cliff, 5, 7)) h.fail("cliff after the apron must be rejected");
        // full there-and-back route on foot: natural ice outside -> entrance -> vestibule ->
        // 7-step ramp -> extraction floor, then the same way out (each step is 1 block)
        java.util.List<int[]> route = new java.util.ArrayList<>();
        route.add(new int[]{6, base, 12}); route.add(new int[]{6, base, 11});
        route.add(new int[]{6, base + 1, 10}); route.add(new int[]{6, base + 1, 9}); route.add(new int[]{6, base + 1, 8});
        route.add(new int[]{7, base + 1, 8}); route.add(new int[]{8, base + 1, 8});
        for (int i = 0; i < 7; i++) route.add(new int[]{9, base - i, 8 - i});
        route.add(new int[]{8, base - 6, 2}); route.add(new int[]{7, base - 6, 2});
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < route.size(); i++) {
                int[] c = route.get(pass == 0 ? i : route.size() - 1 - i);
                feet(h, new BlockPos(o.getX() + c[0], c[1], o.getZ() + c[2]), (pass == 0 ? "mine in #" : "mine out #") + i);
            }
        h.succeed();
    }

    private static void doorO2(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaStationFeature.buildLayout(level, o, base);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        BlockPos door = new BlockPos(o.getX() + 4, base + 1, o.getZ() + 8);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(door), net.minecraft.core.Direction.SOUTH, door, false);
        if (!(level.getBlockState(door).getBlock() instanceof ManualDoorBlock))
            h.fail("door missing at " + door + " state=" + level.getBlockState(door));
        level.getBlockState(door).useWithoutItem(level, player, hit);
        for (int x = 4; x <= 5; x++) for (int y = base + 1; y <= base + 3; y++) {
            BlockState s = level.getBlockState(new BlockPos(o.getX() + x, y, o.getZ() + 8));
            if (!(s.getBlock() instanceof ManualDoorBlock) || !s.getValue(ManualDoorBlock.OPEN)) h.fail("south door must open");
        }
        level.getBlockState(door).useWithoutItem(level, player, hit);
        for (int x = 4; x <= 5; x++) for (int y = base + 1; y <= base + 3; y++)
            if (level.getBlockState(new BlockPos(o.getX() + x, y, o.getZ() + 8)).getValue(ManualDoorBlock.OPEN)) h.fail("door must close");
        // east manual door (2x3 at the east wall) also opens from outside and closes, 0 FE
        BlockPos east = new BlockPos(o.getX() + 10, base + 1, o.getZ() + 4);
        var hitE = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(east), net.minecraft.core.Direction.EAST, east, false);
        if (!(level.getBlockState(east).getBlock() instanceof ManualDoorBlock))
            h.fail("east door missing at " + east + " state=" + level.getBlockState(east));
        level.getBlockState(east).useWithoutItem(level, player, hitE);
        for (int z = 3; z <= 4; z++) for (int y = base + 1; y <= base + 3; y++) {
            BlockState s = level.getBlockState(new BlockPos(o.getX() + 10, y, o.getZ() + z));
            if (!(s.getBlock() instanceof ManualDoorBlock) || !s.getValue(ManualDoorBlock.OPEN)) h.fail("east door must open");
        }
        level.getBlockState(east).useWithoutItem(level, player, hitE);
        for (int z = 3; z <= 4; z++) for (int y = base + 1; y <= base + 3; y++)
            if (level.getBlockState(new BlockPos(o.getX() + 10, y, o.getZ() + z)).getValue(ManualDoorBlock.OPEN)) h.fail("east door must close");
        // south lab window beside the entrance (R8 exterior board)
        for (int x = 1; x <= 3; x++)
            if (!level.getBlockState(new BlockPos(o.getX() + x, base + 2, o.getZ() + 8)).is(Blocks.LIGHT_BLUE_STAINED_GLASS)) h.fail("south lab window missing");
        // O2: 1 ice -> 1 new canister, no empty container
        player.getInventory().add(new ItemStack(Machines.EUROPA_ICE.get()));
        BlockPos unit = new BlockPos(o.getX() + 6, base + 1, o.getZ() + 1);
        var hit2 = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(unit), net.minecraft.core.Direction.UP, unit, false);
        level.getBlockState(unit).useWithoutItem(level, player, hit2);
        int canisters = 0, ice = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(AstralContent.OXYGEN_CANISTER.get())) canisters += s.getCount();
            if (s.is(Machines.EUROPA_ICE.get().asItem())) ice += s.getCount();
        }
        if (canisters != 1 || ice != 0) h.fail("manual O2 must consume 1 ice and produce 1 canister");
        h.succeed();
    }

    private static CryoAnalyzerBlock.CryoAnalyzerEntity analyzerAt(GameTestHelper h, BlockPos o, int base) {
        return (CryoAnalyzerBlock.CryoAnalyzerEntity) h.getLevel().getBlockEntity(new BlockPos(o.getX() + 5, base + 1, o.getZ() + 2));
    }

    private static void analyzer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaStationFeature.buildLayout(level, o, base);
        var analyzer = analyzerAt(h, o, base);
        BlockPos reward = EuropaStationFeature.stationReward(analyzer.getBlockPos());
        if (!level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())
                || level.getBlockEntity(reward) != null) h.fail("station must generate sealed, inventoryless reward");
        feet(h, reward.offset(-2, 0, 0), "station reward approach");
        // All six faces and the cabinet are protected; the remaining inner cell is lid space.
        int protectedCells = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos q = reward.offset(dx, dy, dz);
            var expected = EuropaLabFeature.researchRewardState(dx, dy, dz);
            var actual = level.getBlockState(q);
            if (!actual.is(expected.getBlock())) h.fail("station shell layout mismatch " + q);
            if (!actual.isAir()) {
                protectedCells++;
                if (actual.getDestroySpeed(level, q) >= 0) h.fail("mineable reward compartment " + q);
                if (actual.getPistonPushReaction() != net.minecraft.world.level.material.PushReaction.BLOCK)
                    h.fail("piston-movable reward compartment " + q);
            }
        }
        if (protectedCells != 35) h.fail("station compartment must have 34 protected shell cells and sealed cabinet");
        ServerPlayer p1 = h.makeMockServerPlayerInLevel();
        ServerPlayer p2 = h.makeMockServerPlayerInLevel();
        BlockPos ap = analyzer.getBlockPos();
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ap),
                net.minecraft.core.Direction.UP, ap, false);
        give(p1, AstralContent.CRYOLITE.get(), 2);
        level.getBlockState(ap).useWithoutItem(level, p1, hit);
        if (analyzer.chestUnlocked() || playerCount(p1, AstralContent.CRYOLITE.get()) != 2
                || level.getBlockEntity(reward) != null) h.fail("powerless analysis must not open or consume cryolite");
        analyzer.addEnergy(1000);
        level.getBlockState(ap).useWithoutItem(level, p2, hit); // no cryolite
        if (analyzer.chestUnlocked() || analyzer.stored() != 1000
                || level.getBlockEntity(reward) != null) h.fail("analysis without cryolite must not open or spend energy");
        give(p2, AstralContent.CRYOLITE.get(), 2);
        // Simulate partial world generation. The first analysis must fail without spending either cost.
        BlockPos roof = reward.above(2);
        level.setBlock(roof, Blocks.AIR.defaultBlockState(), 3);
        level.getBlockState(ap).useWithoutItem(level, p1, hit);
        if (analyzer.chestUnlocked() || analyzer.stored() != 1000
                || playerCount(p1, AstralContent.CRYOLITE.get()) != 2 || level.getBlockEntity(reward) != null)
            h.fail("incomplete station shell must fail closed without charging");
        level.setBlock(roof, VaultSecurity.ALLOY.get().defaultBlockState(), 3);
        level.getBlockState(ap).useWithoutItem(level, p1, hit);
        if (!level.getBlockState(reward.west()).isAir() || !level.getBlockState(reward.west().above()).isAir())
            h.fail("legitimate analysis must clear both grille cells");
        if (playerCount(p1, AstralContent.CRYOLITE.get()) != 1) h.fail("analysis must consume exactly one cryolite");
        if ((OrbitalProgress.europaBitmask(p1) & (1 << OrbitalProgress.EuropaObjective.STATION.ordinal())) == 0) h.fail("p1 objective");
        if (!analyzer.chestUnlocked()) h.fail("first analysis must unlock the chest");
        if (analyzer.stored() != 500) h.fail("analysis must cost 500 FE");
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(new BlockPos(o.getX() + 8, base + 1, o.getZ() + 2));
        chest.unpackLootTable(p1);
        int oxygen = count(chest, AstralContent.OXYGEN_CANISTER.get());
        int crystal = count(chest, AstralContent.CRYOGENIC_CRYSTAL.get());
        if (oxygen < 1 || crystal < 1) h.fail("guaranteed O2 + crystal missing");
        String first = snapshot(chest);
        analyzer.use(p2); // second player completes own analysis; no second guaranteed crystal
        if ((OrbitalProgress.europaBitmask(p2) & (1 << OrbitalProgress.EuropaObjective.STATION.ordinal())) == 0) h.fail("p2 objective");
        if (!first.equals(snapshot(chest))) h.fail("chest rerolled on second player");
        analyzer.addEnergy(1000); // refining needs another 500 FE
        analyzer.use(p2); // refine = 1 cryolite + 500 FE -> crystal, no objective/loot
        if (playerCount(p2, AstralContent.CRYOGENIC_CRYSTAL.get()) != 1)
            h.fail("refine must give one crystal; bit=" + OrbitalProgress.europaBitmask(p2) + " energy=" + analyzer.stored()
                    + " cryolite=" + playerCount(p2, AstralContent.CRYOLITE.get()) + " crystals=" + playerCount(p2, AstralContent.CRYOGENIC_CRYSTAL.get()));
        if (!first.equals(snapshot(chest))) h.fail("refine must not reroll chest");
        // Removing the unlocked reward later cannot make subsequent refining respawn it.
        level.setBlock(reward, Blocks.AIR.defaultBlockState(), 3);
        analyzer.use(p1);
        if (!level.getBlockState(reward).isAir() || level.getBlockEntity(reward) != null)
            h.fail("refining must not regenerate a collected reward");
        h.succeed();
    }

    /** Audit retest blocker 1: the chest unlock is per STRUCTURE while the objective is per PLAYER.
     *  Same player, two stations: the second station's chest unlocks on its own first analysis even
     *  with the objective already done, and both unlock states survive a save/reload. */
    private static void unlock(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaStationFeature.buildLayout(level, o, base);
        var a1 = analyzerAt(h, o, base);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        give(p, AstralContent.CRYOLITE.get(), 4);
        a1.addEnergy(1000);
        a1.use(p); // station 1: objective + chest unlock, no crystal
        if ((OrbitalProgress.europaBitmask(p) & (1 << OrbitalProgress.EuropaObjective.STATION.ordinal())) == 0) h.fail("objective on first analysis");
        if (playerCount(p, AstralContent.CRYOGENIC_CRYSTAL.get()) != 0) h.fail("first analysis must not give a crystal");
        // second station fixture (same player, fresh analyzer)
        BlockPos a2pos = new BlockPos(o.getX() + 2, base + 1, o.getZ() + 5);
        level.setBlock(a2pos, Machines.CRYO_ANALYZER.get().defaultBlockState(), 3);
        var a2be = level.getBlockEntity(a2pos);
        if (!(a2be instanceof CryoAnalyzerBlock.CryoAnalyzerEntity)) h.fail("second analyzer missing");
        CryoAnalyzerBlock.CryoAnalyzerEntity a2 = (CryoAnalyzerBlock.CryoAnalyzerEntity) a2be;
        if (a2.chestUnlocked()) h.fail("second station chest must start locked");
        // Old-generation station: ordinary legacy chest at the analyzer's original offset.
        // The new release path must not replace it, change its deferred loot, or reroll it.
        BlockPos chest2pos = EuropaStationFeature.stationReward(a2pos);
        level.setBlock(chest2pos, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.WEST), 3);
        var legacyChest = (ChestBlockEntity) level.getBlockEntity(chest2pos);
        var legacyLoot = net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_cryo_station"));
        legacyChest.setLootTable(legacyLoot, 1237L);
        a2.addEnergy(1000);
        a2.use(p); // the unlock operation ends there: no crystal, even for a player already done
        if (level.getBlockEntity(chest2pos) != legacyChest || !legacyLoot.equals(legacyChest.getLootTable()))
            h.fail("legacy ordinary chest and its loot table must be preserved");
        if (!a2.chestUnlocked()) h.fail("second station chest must unlock on its own first analysis");
        if (playerCount(p, AstralContent.CRYOGENIC_CRYSTAL.get()) != 0) h.fail("unlock analysis must not give a crystal");
        if (a2.stored() != 500) h.fail("second analysis must cost 500 FE");
        // this station's original chest rolls its loot exactly once
        ChestBlockEntity chest2 = legacyChest;
        chest2.unpackLootTable(p);
        String loot2 = snapshot(chest2);
        chest2.unpackLootTable(p);
        if (!loot2.equals(snapshot(chest2))) h.fail("second station chest must roll loot only once");
        a2.use(p); // refining afterwards: 1 cryolite + 500 FE -> 1 crystal
        if (playerCount(p, AstralContent.CRYOGENIC_CRYSTAL.get()) != 1) h.fail("refine must give one crystal");
        // save reopen: both structures persist their unlock state
        var t1 = a1.saveWithFullMetadata(level.registryAccess());
        var l1 = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(a1.getBlockPos(), a1.getBlockState(), t1, level.registryAccess());
        if (!(l1 instanceof CryoAnalyzerBlock.CryoAnalyzerEntity)) h.fail("station 1 must reload");
        if (!((CryoAnalyzerBlock.CryoAnalyzerEntity) l1).chestUnlocked()) h.fail("station 1 unlock must persist");
        var t2 = a2.saveWithFullMetadata(level.registryAccess());
        var l2 = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(a2pos, a2.getBlockState(), t2, level.registryAccess());
        if (!(l2 instanceof CryoAnalyzerBlock.CryoAnalyzerEntity)) h.fail("station 2 must reload");
        if (!((CryoAnalyzerBlock.CryoAnalyzerEntity) l2).chestUnlocked()) h.fail("station 2 unlock must persist");
        h.succeed();
    }

    /** Audit blocker 2: coal generator + MK1 cables OUTSIDE the east wall must reach the analyzer
     *  through the port that now sits ON the east wall face (z=6), wall intact. The real chain
     *  (MachineEntity.tick -> EnergyRoutes -> capability -> port forward) is driven manually on
     *  tick 0: neighbour gametests in the shared level may rewrite overlapping cells on their own
     *  tick 0, which wiped the fixture while waiting on the scheduler. */
    private static void power(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaStationFeature.buildLayout(level, o, base);
        var analyzer = analyzerAt(h, o, base);
        if (analyzer.stored() != 0) h.fail("fresh analyzer must be empty");
        BlockPos port = new BlockPos(o.getX() + 10, base + 1, o.getZ() + 6);
        if (!level.getBlockState(port).is(Machines.STATION_PORT.get())) h.fail("FE port must sit on the east wall face");
        BlockPos lampPos = port.above();
        if (!level.getBlockState(lampPos).is(Blocks.REDSTONE_LAMP)) h.fail("status lamp must start amber");
        var portBe = level.getBlockEntity(port);
        if (!(portBe instanceof StationPortBlock.StationPortEntity)) h.fail("port entity missing");
        StationPortBlock.StationPortEntity portEntity = (StationPortBlock.StationPortEntity) portBe;
        level.setBlock(new BlockPos(o.getX() + 11, base + 1, o.getZ() + 6), Machines.CABLE.get().defaultBlockState(), 3);
        level.setBlock(new BlockPos(o.getX() + 12, base + 1, o.getZ() + 6), Machines.CABLE.get().defaultBlockState(), 3);
        BlockPos genPos = new BlockPos(o.getX() + 13, base + 1, o.getZ() + 6);
        level.setBlock(genPos, Machines.GENERATOR.get().defaultBlockState(), 3);
        var genBe = level.getBlockEntity(genPos);
        if (!(genBe instanceof dev.astralindustries.industrial.MachineEntity)) h.fail("generator entity missing");
        dev.astralindustries.industrial.MachineEntity gen = (dev.astralindustries.industrial.MachineEntity) genBe;
        gen.inventory().setItem(0, new ItemStack(net.minecraft.world.item.Items.COAL));
        for (int i = 0; i < 20; i++) gen.tick();
        int portBuffer = portEntity.energy().getAmountAsInt();
        portEntity.tick();
        int afterForward = analyzer.stored();
        if (afterForward < 500) h.fail("generator+cables must feed the analyzer through the east port; FE=" + afterForward
                + " portBuffer=" + portBuffer);
        if (!level.getBlockState(lampPos).is(Blocks.SEA_LANTERN)) h.fail("powered status lamp must turn teal");
        // analysis: 1 cryolite + 500 FE -> objective + chest unlock (crystal comes from refining)
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        give(p, AstralContent.CRYOLITE.get(), 2);
        analyzer.use(p);
        if ((OrbitalProgress.europaBitmask(p) & (1 << OrbitalProgress.EuropaObjective.STATION.ordinal())) == 0)
            h.fail("analysis must complete the objective; FE=" + analyzer.stored());
        if (playerCount(p, AstralContent.CRYOLITE.get()) != 1) h.fail("analysis must consume one cryolite");
        if (analyzer.stored() != afterForward - 500) h.fail("analysis must cost 500 FE; FE=" + analyzer.stored());
        analyzer.use(p); // refine = 1 cryolite + 500 FE -> 1 cryogenic crystal
        if (playerCount(p, AstralContent.CRYOGENIC_CRYSTAL.get()) != 1) h.fail("refine must give one crystal");
        h.succeed();
    }

    private static void persist(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        int base = o.getY() + 30;
        flat(level, o, base, 16, 16);
        EuropaStationFeature.buildLayout(level, o, base);
        var analyzer = analyzerAt(h, o, base);
        analyzer.addEnergy(750);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        give(p, AstralContent.CRYOLITE.get(), 1);
        analyzer.use(p);
        var tag = analyzer.saveWithFullMetadata(level.registryAccess());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(analyzer.getBlockPos(), analyzer.getBlockState(), tag, level.registryAccess());
        if (!(loaded instanceof CryoAnalyzerBlock.CryoAnalyzerEntity)) h.fail("analyzer must reload");
        CryoAnalyzerBlock.CryoAnalyzerEntity a = (CryoAnalyzerBlock.CryoAnalyzerEntity) loaded;
        if (a.stored() != 250 || !a.chestUnlocked()) h.fail("energy/unlock must persist");
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(new BlockPos(o.getX() + 8, base + 1, o.getZ() + 2));
        chest.unpackLootTable(p);
        String first = snapshot(chest);
        chest.unpackLootTable(p);
        if (!first.equals(snapshot(chest))) h.fail("chest must roll loot only once");
        h.succeed();
    }

    private static void discovery(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 0, 0));
        Component none = EuropaStructureSites.describe(level, o);
        int cellX = (o.getX() >> 4) >> 3, cellZ = (o.getZ() >> 4) >> 3;
        int off = EuropaStructureSites.stationOffset(level.getSeed(), cellX, cellZ);
        if (off < 0) { h.succeed(); return; }
        int cx = cellX * 8 + off / 8, cz = cellZ * 8 + off % 8;
        level.getChunk(cx, cz);
        BlockPos marker = new BlockPos(cx * 16 + 3, 90, cz * 16 + 3);
        level.setBlock(marker, Machines.CRYO_ANALYZER.get().defaultBlockState(), 3);
        Component found = EuropaStructureSites.describe(level, o);
        if (found.getString().contains("sem leitura")) h.fail("confirmed station marker must be found");
        h.succeed();
    }

    private static void give(ServerPlayer p, net.minecraft.world.item.Item item, int n) { p.getInventory().add(new ItemStack(item, n)); }
    private static int count(net.minecraft.world.Container c, net.minecraft.world.item.Item item) {
        int n = 0; for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount(); return n;
    }
    private static int playerCount(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount(); return n;
    }
    private static String snapshot(net.minecraft.world.Container c) {
        StringBuilder b = new StringBuilder(); for (int i = 0; i < c.getContainerSize(); i++) b.append(c.getItem(i)).append('|'); return b.toString();
    }
    private static void anchorReport(GameTestHelper h) {
        for (long seed : new long[]{42L, 517L}) {
            int m = EuropaStructureSites.mineOffset(seed, 0, 0);
            int s = EuropaStructureSites.stationOffset(seed, 0, 0);
            if (m < 0 || s < 0) h.fail("anchors missing for seed " + seed);
            System.out.println("EUROPA_R8 seed=" + seed + " mineAnchorChunk=" + (m / 8) + "," + (m % 8)
                    + " stationAnchorChunk=" + (s / 8) + "," + (s % 8) + " (macro-cell 0,0; validation is terrain-based)");
        }
        h.succeed();
    }

    private EuropaR8GameTest() {}
}
