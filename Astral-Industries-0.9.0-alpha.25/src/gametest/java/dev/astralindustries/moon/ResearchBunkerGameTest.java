package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** PE-03 R1: the approved monumental research bunker, lunar rebrand structures and terminal mechanics. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class ResearchBunkerGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyStructure);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker_terminal"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyTerminal);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_alien_surface"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyAlienSurfacePredicate);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_alien_skylight_gate"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyAlienSkylightGate);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_bunker_anchors"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyAnchors);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "tier_loot_guaranteed"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyTierLoot);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_objectives"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyObjectives);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_rebrand_structures"),
                    (Consumer<GameTestHelper>) ResearchBunkerGameTest::verifyRebrandStructures);
        });
    }

    private static void verifyStructure(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var structureKey = ResourceKey.create(Registries.STRUCTURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker"));
        var structure = registries.lookupOrThrow(Registries.STRUCTURE).getOrThrow(structureKey).value();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var moonHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon")));
        var iceHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_ice_fields")));
        helper.assertTrue(structure.biomes().contains(moonHolder) && structure.biomes().contains(iceHolder),
                "The research bunker must generate in both lunar biomes");

        var set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunkers")))
                .value();
        boolean listed = set.structures().stream()
                .anyMatch(entry -> structureKey.equals(entry.structure().unwrapKey().orElse(null)));
        helper.assertTrue(listed, "The research bunker structure set must list the bunker");
        helper.assertTrue(set.placement() instanceof MoonAnchorPlacement,
                "Bunker placement must be the deterministic moon-anchor placement");
        var anchors = (MoonAnchorPlacement) set.placement();
        helper.assertValueEqual(anchors.ringRadiusChunks(), 1500, "Anchor ring radius must be 1500 chunks");
        helper.assertValueEqual(anchors.anchorCount(), 3, "Exactly three anchors per seed");

        var pools = registries.lookupOrThrow(Registries.TEMPLATE_POOL);
        helper.assertTrue(pools.containsKey(ResourceKey.create(Registries.TEMPLATE_POOL,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker"))),
                "The research bunker template pool must exist");
        var resources = level.getServer().getResourceManager();
        helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                        AstralIndustries.MOD_ID, "structure/research_bunker_monumental_v2.nbt")).isPresent(),
                "The monumental bunker v2 template resource must exist");
        helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                        AstralIndustries.MOD_ID, "loot_table/chests/t6_bunker.json")).isPresent(),
                "The tier-6 bunker chest loot resource must exist");
        helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                        AstralIndustries.MOD_ID, "loot_table/chests/research_bunker.json")).isPresent(),
                "The legacy bunker chest loot resource must stay for old-world chests");

        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var position = ChunkPos.containing(origin);
        var templates = level.getStructureManager();
        var serialization = StructurePieceSerializationContext.fromLevel(level);
        var element = StructurePoolElement.single(AstralIndustries.MOD_ID + ":research_bunker_monumental_v2")
                .apply(StructureTemplatePool.Projection.RIGID);
        var box = element.getBoundingBox(templates, origin, Rotation.NONE);
        helper.assertValueEqual(box.getXSpan(), 97, "Template width must match the monumental bunker");
        helper.assertValueEqual(box.getYSpan(), 22, "Template built height must match the monumental bunker");
        helper.assertValueEqual(box.getZSpan(), 73, "Template depth must match the monumental bunker");
        var piece = new PoolElementStructurePiece(templates, element, origin, 1, Rotation.NONE, box,
                JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        var start = new StructureStart(structure, position, 0, new PiecesContainer(List.of(piece)));
        var loaded = StructureStart.loadStaticStart(serialization, start.createTag(serialization, position), level.getSeed());
        helper.assertTrue(loaded != null && loaded.isValid(), "The bunker piece metadata must load");

        // Place the template for real: the chest block entity must carry the
        // bunker loot table (from the template's lowercase "nbt" tag) before
        // opening, and unpacking must generate the guaranteed survey data.
        BlockPos placeOrigin = helper.absolutePos(new BlockPos(0, 0, 0));
        var template = templates.getOrCreate(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker_monumental_v2"));
        boolean placed = template.placeInWorld(level, placeOrigin, placeOrigin,
                new StructurePlaceSettings(), level.getRandom(), 2);
        helper.assertTrue(placed, "The monumental bunker template must place into the world");
        BlockPos chestPos = placeOrigin.offset(72, 1, 58);
        helper.assertTrue(level.getBlockState(chestPos).is(Blocks.CHEST),
                "The placed bunker chest block must exist at its template cell");
        var chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        var expectedLoot = ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/t6_bunker"));
        helper.assertValueEqual(chest.getLootTable(), expectedLoot,
                "The placed chest must bind the bunker loot table before opening");
        chest.unpackLootTable(helper.makeMockPlayer(GameType.SURVIVAL));
        boolean hasGuaranteed = false;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (chest.getItem(slot).is(AstralContent.LUNAR_SURVEY_DATA.get())) hasGuaranteed = true;
        }
        helper.assertTrue(hasGuaranteed, "The guaranteed loot pool must generate lunar survey data");
        // Template/pattern alignment: terminal, core battery and a locked door at their canonical cells.
        helper.assertTrue(level.getBlockState(placeOrigin.offset(48, 13, 45)).is(Machines.BUNKER_TERMINAL.get()),
                "The monumental terminal must sit at its pattern cell");
        helper.assertTrue(level.getBlockState(placeOrigin.offset(18, 1, 58)).is(Machines.BATTERY.get()),
                "The monumental core battery must sit at its pattern cell");
        var lockedDoor = level.getBlockState(placeOrigin.offset(48, 9, 26));
        helper.assertTrue(lockedDoor.is(Machines.BUNKER_DOOR.get())
                        && lockedDoor.getValue(BunkerDoorBlock.LOCKED) && !lockedDoor.getValue(BunkerDoorBlock.OPEN),
                "The ops door must start locked at its pattern cell");
        var templateDoors = template.filterBlocks(placeOrigin, new StructurePlaceSettings(), Machines.BUNKER_DOOR.get())
                .stream().filter(door -> door.state().getValue(BunkerDoorBlock.LOCKED)).toList();
        helper.assertValueEqual(templateDoors.size(), 22, "The generated monumental layout must have 11 locked doors");
        var bunkerCore = (MachineEntity) level.getBlockEntity(placeOrigin.offset(18, 1, 58));
        var operator = helper.makeMockPlayer(GameType.SURVIVAL);
        operator.getInventory().add(new ItemStack(AstralContent.LUNAR_SURVEY_DATA.get()));
        charge(bunkerCore, BunkerTerminalBlock.POWER_COST);
        helper.assertTrue(Machines.BUNKER_TERMINAL.get().restorePower(level, placeOrigin.offset(48, 13, 45), operator),
                "The terminal must restore the actual placed template");
        for (var door : templateDoors) {
            var restoredDoor = level.getBlockState(door.pos());
            helper.assertTrue(restoredDoor.is(Machines.BUNKER_DOOR.get()) && restoredDoor.getValue(BunkerDoorBlock.OPEN)
                            && !restoredDoor.getValue(BunkerDoorBlock.LOCKED),
                    "The terminal must unlock the generated door at " + door.pos());
        }
        // V3 facade: the central portal is a genuinely free 9x5 passage under a copper lintel.
        for (int px = 44; px <= 52; px++) {
            for (int py = 1; py <= 5; py++) {
                helper.assertTrue(level.getBlockState(placeOrigin.offset(px, py, 66)).isAir(),
                        "Portal passage must be free at " + px + "," + py + ",66");
            }
            helper.assertTrue(level.getBlockState(placeOrigin.offset(px, 6, 66)).is(Blocks.COPPER_BLOCK),
                    "Copper lintel must cap the portal at x=" + px);
        }
        helper.assertTrue(level.getBlockState(placeOrigin.offset(19, 5, 66)).is(Blocks.SEA_LANTERN),
                "Buttress pier lantern slit must exist on the facade");
        helper.assertTrue(level.getBlockState(placeOrigin.offset(40, 7, 29)).is(Blocks.SEA_LANTERN),
                "Atrium corner column must carry a lit segment");
        // Resident bunker guards: deterministic cells on the placed template, spawned once per
        // installation — re-ensuring spawns nothing, and a killed guard never respawns.
        var residentElement = StructurePoolElement.single(AstralIndustries.MOD_ID + ":research_bunker_monumental_v2")
                .apply(StructureTemplatePool.Projection.RIGID);
        var residentBox = residentElement.getBoundingBox(templates, placeOrigin, Rotation.NONE);
        var residentPiece = new PoolElementStructurePiece(templates, residentElement, placeOrigin, 1, Rotation.NONE,
                residentBox, JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        var residentStart = new StructureStart(structure, position, 0, new PiecesContainer(List.of(residentPiece)));
        var serverLevel = (net.minecraft.server.level.ServerLevel) level;
        var residentCells = LunarInstallationPower.panelWorldPositions(residentStart, BunkerGuardSpawner.RESIDENT_CELLS, 97, 73);
        for (int ci = 0; ci < residentCells.size(); ci++) {
            BlockPos cell = residentCells.get(ci);
            helper.assertTrue(level.getBlockState(cell).isAir() && !level.getBlockState(cell.below()).isAir(),
                    "Resident cell " + ci + " must be air over a floor in the placed template: " + cell
                            + " above=" + level.getBlockState(cell).getBlock() + " below=" + level.getBlockState(cell.below()).getBlock());
        }
        int spawnedGuards = BunkerGuardSpawner.ensureResidents(serverLevel, residentStart);
        helper.assertValueEqual(spawnedGuards, 8, "Exactly eight resident guards must spawn in the bunker");
        var guardBox = new net.minecraft.world.phys.AABB(residentBox.minX() - 2, residentBox.minY() - 2,
                residentBox.minZ() - 2, residentBox.maxX() + 2, residentBox.maxY() + 2, residentBox.maxZ() + 2);
        var guards = level.getEntitiesOfClass(dev.astralindustries.fauna.PlanetFaunaEntity.class,
                guardBox,
                entity -> entity.species() == dev.astralindustries.fauna.PlanetSpecies.LUNAR_SENTINEL);
        helper.assertValueEqual(guards.size(), 8, "Eight resident sentinels must be present");
        helper.assertTrue(guards.getFirst().getMaxHealth() > 40.0F,
                "Bunker guards must be strengthened above the species baseline");
        helper.assertValueEqual(BunkerGuardSpawner.ensureResidents(serverLevel, residentStart), 0,
                "Re-ensuring residents must spawn nothing (idempotent)");
        guards.getFirst().discard();
        helper.assertValueEqual(BunkerGuardSpawner.ensureResidents(serverLevel, residentStart), 0,
                "A killed resident must not respawn");
        var remaining = level.getEntitiesOfClass(dev.astralindustries.fauna.PlanetFaunaEntity.class,
                guardBox,
                entity -> entity.species() == dev.astralindustries.fauna.PlanetSpecies.LUNAR_SENTINEL);
        helper.assertValueEqual(remaining.size(), 7, "Seven guards must remain after one is removed");
        // Rotation coverage: resident cells transformed under CLOCKWISE_90 stay inside the piece box.
        var rotatedBox = residentElement.getBoundingBox(templates, placeOrigin, Rotation.CLOCKWISE_90);
        var rotatedPiece = new PoolElementStructurePiece(templates, residentElement, placeOrigin, 1,
                Rotation.CLOCKWISE_90, rotatedBox, JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        var rotatedStart = new StructureStart(structure, position, 0, new PiecesContainer(List.of(rotatedPiece)));
        for (BlockPos cell : LunarInstallationPower.panelWorldPositions(rotatedStart, BunkerGuardSpawner.RESIDENT_CELLS, 97, 73)) {
            helper.assertTrue(rotatedBox.isInside(cell), "Resident cell must lie inside the rotated piece box");
        }
        helper.succeed();
    }

    private static void charge(MachineEntity battery, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = 0;
            while (inserted < amount) {
                int moved = battery.energy().insert(amount - inserted, tx);
                if (moved <= 0) break;
                inserted += moved;
            }
            if (inserted >= amount) tx.commit();
        }
    }

    private static void verifyTerminal(GameTestHelper helper) {
        var level = helper.getLevel();
        // Survival mock: the server-player mock in GameTest always reports creative.
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var surveyData = AstralContent.LUNAR_SURVEY_DATA.get();
        var terminal = Machines.BUNKER_TERMINAL.get();

        // --- Monumental pattern (rotation 0) with decoys that must stay untouched ---
        BlockPos terminalPos = helper.absolutePos(new BlockPos(48, 13, 45));
        BlockPos corePos = terminalPos.offset(-30, -12, 13);
        BlockPos decoyBatteryPos = terminalPos.offset(1, 0, 0);
        BlockPos decoyDoorPos = terminalPos.offset(0, 0, -1);
        var monumental = level.getStructureManager().getOrCreate(Identifier.fromNamespaceAndPath(
                AstralIndustries.MOD_ID, "research_bunker_monumental_v2"));
        var monumentalDoors = monumental.filterBlocks(terminalPos.offset(-48, -13, -45),
                new StructurePlaceSettings(), Machines.BUNKER_DOOR.get()).stream()
                .filter(door -> door.state().getValue(BunkerDoorBlock.LOCKED)).toList();
        level.setBlockAndUpdate(corePos, Machines.BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(decoyBatteryPos, Machines.BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(terminalPos, Machines.BUNKER_TERMINAL.get().defaultBlockState());
        level.setBlockAndUpdate(decoyDoorPos, Machines.BUNKER_DOOR.get().defaultBlockState());
        for (var door : monumentalDoors) {
            level.setBlockAndUpdate(door.pos(), door.state());
        }
        var core = (MachineEntity) level.getBlockEntity(corePos);
        var decoyBattery = (MachineEntity) level.getBlockEntity(decoyBatteryPos);
        charge(decoyBattery, BunkerTerminalBlock.POWER_COST);
        player.getInventory().add(new ItemStack(surveyData));
        helper.assertFalse(terminal.restorePower(level, terminalPos, player),
                "The terminal must not spend FE from an unlinked neighbouring battery");
        helper.assertValueEqual(decoyBattery.energy().getAmountAsInt(), BunkerTerminalBlock.POWER_COST,
                "The decoy battery must keep its FE");
        helper.assertTrue(level.getBlockState(decoyDoorPos).getValue(BunkerDoorBlock.LOCKED),
                "The decoy door must stay locked");
        BlockPos linkedDoor = terminalPos.offset(0, -4, -19);
        helper.assertTrue(level.getBlockState(linkedDoor).getValue(BunkerDoorBlock.LOCKED),
                "Linked monumental doors must stay locked while the linked core is empty");
        charge(core, BunkerTerminalBlock.POWER_COST);
        helper.assertTrue(terminal.restorePower(level, terminalPos, player),
                "The terminal must restore power with survey data and the linked charged core");
        var doorState = level.getBlockState(linkedDoor);
        helper.assertTrue(doorState.getValue(BunkerDoorBlock.OPEN) && !doorState.getValue(BunkerDoorBlock.LOCKED),
                "The terminal must unlock and open the linked monumental doors");
        helper.assertValueEqual(core.energy().getAmountAsInt(), 0, "Restoration must spend the linked core FE");
        helper.assertValueEqual(player.getInventory().countItem(surveyData), 0, "Restoration must consume the survey data");
        helper.assertValueEqual(decoyBattery.energy().getAmountAsInt(), BunkerTerminalBlock.POWER_COST,
                "The decoy battery must keep its FE after restoration");
        var decoyDoorState = level.getBlockState(decoyDoorPos);
        helper.assertTrue(decoyDoorState.getValue(BunkerDoorBlock.LOCKED) && !decoyDoorState.getValue(BunkerDoorBlock.OPEN),
                "The decoy door must stay locked and closed after restoration");
        helper.assertFalse(terminal.restorePower(level, terminalPos, player),
                "A second terminal use must not charge again");
        helper.assertTrue(BunkerTerminalBlock.isRecoveredInstance(level, terminalPos),
                "The monumental instance must read as recovered after restoration");
        // T6 objective: consulting the recovered terminal grants the objective without paying again.
        // (The Moon gate lives in useItemOn; this GameTest world is the overworld, so the grant
        // helper — the exact code useItemOn calls on the Moon — is exercised directly.)
        var coreBefore = core.energy().getAmountAsInt();
        helper.assertTrue(BunkerTerminalBlock.grantRecoveredObjective(level, player, terminalPos, false),
                "Recovered-instance consultation must grant T6");
        helper.assertValueEqual(core.energy().getAmountAsInt(), coreBefore,
                "Consulting a recovered terminal must not charge the core again");
        helper.assertTrue(dev.astralindustries.orbit.OrbitalProgress.isComplete(player,
                        dev.astralindustries.orbit.OrbitalProgress.LunarObjective.BUNKER),
                "Consulting the recovered terminal must complete the T6 objective");

        // --- Legacy Variant A pattern still binds (already-generated small bunkers) ---
        BlockPos legacyTerminal = helper.absolutePos(new BlockPos(120, 1, 8));
        BlockPos legacyCore = legacyTerminal.offset(-6, 0, 2);
        int[][] legacyDoors = {{-6, 0, -1}, {-6, 1, -1}, {0, 0, -1}, {0, 1, -1}, {6, 0, -1}, {6, 1, -1},
                {-6, 0, 1}, {-6, 1, 1}, {0, 0, 1}, {0, 1, 1}, {6, 0, 1}, {6, 1, 1}};
        level.setBlockAndUpdate(legacyCore, Machines.BATTERY.get().defaultBlockState());
        level.setBlockAndUpdate(legacyTerminal, Machines.BUNKER_TERMINAL.get().defaultBlockState());
        for (int[] door : legacyDoors) {
            level.setBlockAndUpdate(legacyTerminal.offset(door[0], door[1], door[2]),
                    Machines.BUNKER_DOOR.get().defaultBlockState());
        }
        var legacyCoreBe = (MachineEntity) level.getBlockEntity(legacyCore);
        charge(legacyCoreBe, BunkerTerminalBlock.POWER_COST);
        player.getInventory().add(new ItemStack(surveyData));
        helper.assertTrue(terminal.restorePower(level, legacyTerminal, player),
                "The legacy layout pattern must still bind in already-generated small bunkers");
        var legacyDoorState = level.getBlockState(legacyTerminal.offset(0, 0, -1));
        helper.assertTrue(legacyDoorState.getValue(BunkerDoorBlock.OPEN) && !legacyDoorState.getValue(BunkerDoorBlock.LOCKED),
                "The legacy terminal must unlock and open its linked doors");
        helper.succeed();
    }

    private static int countItem(ChestBlockEntity chest, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            var stack = chest.getItem(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    /** Regression: owner-approved guaranteed pools per tier must always roll (extras stay probabilistic). */
    private static void verifyTierLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        String[][] tiers = {
                {"t1_vessel"}, {"t2_survey_site"}, {"t3_outpost"}, {"t4_dome"}, {"t5_mining"}, {"t6_bunker"}};
        int index = 0;
        for (String[] tier : tiers) {
            BlockPos pos = helper.absolutePos(new BlockPos(2 + index * 4, 1, 1));
            level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
            var chest = (ChestBlockEntity) level.getBlockEntity(pos);
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/" + tier[0])), 12345L + index);
            chest.unpackLootTable(player);
            String id = tier[0];
            if (id.equals("t1_vessel")) {
                helper.assertTrue(countItem(chest, AstralContent.OXYGEN_CANISTER.get()) >= 1,
                        "T1 must guarantee one oxygen canister");
            } else if (id.equals("t2_survey_site")) {
                helper.assertTrue(countItem(chest, AstralContent.OXYGEN_CANISTER.get()) >= 1,
                        "T2 must guarantee one oxygen canister");
                helper.assertTrue(countItem(chest, AstralContent.LUNAR_ICE.get()) >= 1,
                        "T2 must guarantee lunar ice");
            } else if (id.equals("t3_outpost")) {
                helper.assertTrue(countItem(chest, AstralContent.OXYGEN_CANISTER.get()) >= 1,
                        "T3 must guarantee oxygen canisters");
                helper.assertTrue(countItem(chest, net.minecraft.world.item.Items.IRON_INGOT) >= 1,
                        "T3 must guarantee iron");
                helper.assertTrue(countItem(chest, net.minecraft.world.item.Items.REDSTONE) >= 1,
                        "T3 must guarantee redstone");
            } else if (id.equals("t4_dome")) {
                helper.assertTrue(countItem(chest, AstralContent.OXYGEN_CANISTER.get()) >= 2,
                        "T4 must guarantee two oxygen canisters");
                helper.assertTrue(countItem(chest, AstralContent.LUNAR_ICE.get()) >= 1,
                        "T4 must guarantee lunar ice");
                helper.assertTrue(countItem(chest, net.minecraft.world.item.Items.WHEAT_SEEDS) >= 1
                                || countItem(chest, net.minecraft.world.item.Items.MELON_SEEDS) >= 1
                                || countItem(chest, net.minecraft.world.item.Items.BEETROOT_SEEDS) >= 1,
                        "T4 must guarantee a cultivation input");
            } else if (id.equals("t5_mining")) {
                helper.assertTrue(countItem(chest, AstralContent.RAW_ILMENITE.get()) >= 1,
                        "T5 must guarantee raw ilmenite");
                helper.assertTrue(countItem(chest, AstralContent.ILMENITE_INGOT.get()) >= 1,
                        "T5 must guarantee an ilmenite ingot");
                helper.assertValueEqual(countItem(chest, net.minecraft.world.item.Items.DIAMOND), 0,
                        "T5 must never drop diamond");
            } else if (id.equals("t6_bunker")) {
                helper.assertTrue(countItem(chest, AstralContent.LUNAR_SURVEY_DATA.get()) >= 1,
                        "T6 must guarantee lunar survey data");
                helper.assertTrue(countItem(chest, AstralContent.ILMENITE_ALLOY_PLATE.get()) >= 1,
                        "T6 must guarantee an ilmenite alloy plate");
            }
            index++;
        }
        helper.succeed();
    }

    /** Stage-1 objectives: per-player persistent flags, idempotent completion, T1 chest hook. */
    private static void verifyObjectives(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = helper.makeMockPlayer(GameType.SURVIVAL);
        var second = helper.makeMockPlayer(GameType.SURVIVAL);
        var vessel = dev.astralindustries.orbit.OrbitalProgress.LunarObjective.VESSEL;
        helper.assertFalse(dev.astralindustries.orbit.OrbitalProgress.isComplete(first, vessel),
                "Objectives must start incomplete");
        helper.assertTrue(dev.astralindustries.orbit.OrbitalProgress.complete(first, vessel),
                "First completion must report newly completed");
        helper.assertFalse(dev.astralindustries.orbit.OrbitalProgress.complete(first, vessel),
                "Completion must be idempotent");
        helper.assertTrue(dev.astralindustries.orbit.OrbitalProgress.isComplete(first, vessel),
                "Completed flag must persist on the player");
        helper.assertFalse(dev.astralindustries.orbit.OrbitalProgress.isComplete(second, vessel),
                "Objectives must be per-player (second player unaffected)");
        helper.assertValueEqual(dev.astralindustries.orbit.OrbitalProgress.objectiveBitmask(first)
                        & dev.astralindustries.orbit.OrbitalProgress.objectiveBitmask(second), 0,
                "Player objective bitmasks must not leak between players");
        // T1: placing the v2 vessel template binds chests/t1_vessel; the chest hook grants T1 once.
        BlockPos placeOrigin = helper.absolutePos(new BlockPos(0, 0, 0));
        var template = level.getStructureManager().getOrCreate(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "crashed_vessel_v2"));
        boolean placed = template.placeInWorld(level, placeOrigin, placeOrigin,
                new StructurePlaceSettings(), level.getRandom(), 2);
        helper.assertTrue(placed, "The v2 vessel template must place into the world");
        BlockPos chestPos = placeOrigin.offset(4, 1, 6);
        helper.assertTrue(level.getBlockState(chestPos).is(Blocks.CHEST), "Vessel chest must exist");
        LunarObjectiveEvents.onChestOpened((net.minecraft.server.level.ServerLevel) level, second, chestPos);
        helper.assertTrue(dev.astralindustries.orbit.OrbitalProgress.isComplete(second, vessel),
                "Opening the vessel chest must complete T1 for that player");
        LunarObjectiveEvents.onChestOpened((net.minecraft.server.level.ServerLevel) level, second, chestPos);
        helper.assertTrue(dev.astralindustries.orbit.OrbitalProgress.isComplete(second, vessel),
                "Repeated chest use must stay complete (idempotent)");
        // T2: a real shelter (platform + console markers) vs a vein-only site.
        BlockPos siteBase = helper.absolutePos(new BlockPos(30, 2, 20));
        level.setBlockAndUpdate(siteBase.below(8), Machines.ASTERITE_ORE.get().defaultBlockState());
        helper.assertFalse(dev.astralindustries.orbit.SurveySiteFeature.isRealSurveySiteAt(level, siteBase),
                "A vein-only site (asterite below, no building) must not count as a real shelter");
        level.setBlockAndUpdate(siteBase.below(), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(siteBase.offset(4, 0, -2), Blocks.COPPER_BLOCK.defaultBlockState());
        helper.assertTrue(dev.astralindustries.orbit.SurveySiteFeature.isRealSurveySiteAt(level, siteBase),
                "Platform + console markers must count as a real shelter site");
        helper.assertValueEqual(dev.astralindustries.orbit.SurveySiteFeature.findVeinDepth(
                        (net.minecraft.server.level.ServerLevel) level, siteBase), 8,
                "Vein depth below the site base must be reported concretely");
        // Roof does not fool the finder: with blocks stacked over the center column (the
        // FULL-chunk heightmap then reports the roof), the exact base is still recovered
        // by the vertical-interval search around the player height.
        for (int ry = 1; ry <= 5; ry++) {
            level.setBlockAndUpdate(siteBase.offset(0, ry, 0), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        helper.assertValueEqual(dev.astralindustries.orbit.SurveySiteFeature.findRealSiteBase(
                        (net.minecraft.server.level.ServerLevel) level, siteBase, siteBase.getY()), siteBase,
                "Finder must return the exact shelter base under a roof, not the heightmap top");
        // T4/T5: FE restoration per installation — insufficient consumes nothing, success pays
        // once per installation, later consultation by another player is free.
        var domeObj = dev.astralindustries.orbit.OrbitalProgress.LunarObjective.DOME;
        var miningObj = dev.astralindustries.orbit.OrbitalProgress.LunarObjective.MINING;
        BlockPos domeCenter = helper.absolutePos(new BlockPos(40, 1, 20));
        BlockPos domeBatteryPos = domeCenter.offset(1, 0, 0);
        level.setBlockAndUpdate(domeBatteryPos, Machines.BATTERY.get().defaultBlockState());
        var domeBattery = (dev.astralindustries.industrial.MachineEntity) level.getBlockEntity(domeBatteryPos);
        charge(domeBattery, 500);
        helper.assertFalse(LunarInstallationPower.tryRestore((net.minecraft.server.level.ServerLevel) level, second,
                        "test:dome:1", domeCenter, LunarInstallationPower.DOME_COST_FE, domeObj),
                "Insufficient FE must not restore the dome panel");
        helper.assertValueEqual(domeBattery.energy().getAmountAsInt(), 500,
                "Insufficient FE must consume nothing");
        helper.assertFalse(dev.astralindustries.orbit.OrbitalProgress.isComplete(second, domeObj),
                "Failed restoration must not complete T4");
        charge(domeBattery, 500);
        helper.assertTrue(LunarInstallationPower.tryRestore((net.minecraft.server.level.ServerLevel) level, second,
                        "test:dome:1", domeCenter, LunarInstallationPower.DOME_COST_FE, domeObj),
                "Exact FE must restore the dome panel");
        helper.assertValueEqual(domeBattery.energy().getAmountAsInt(), 0,
                "Restoration must spend exactly the dome FE cost");
        helper.assertTrue(LunarInstallationPower.tryRestore((net.minecraft.server.level.ServerLevel) level, first,
                        "test:dome:1", domeCenter, LunarInstallationPower.DOME_COST_FE, domeObj),
                "An already-restored installation must consult for free");
        helper.assertValueEqual(domeBattery.energy().getAmountAsInt(), 0,
                "Free consultation must charge nothing");
        BlockPos miningCenter = helper.absolutePos(new BlockPos(48, 1, 20));
        BlockPos miningBatteryPos = miningCenter.offset(-1, 0, 0);
        level.setBlockAndUpdate(miningBatteryPos, Machines.BATTERY.get().defaultBlockState());
        var miningBattery = (dev.astralindustries.industrial.MachineEntity) level.getBlockEntity(miningBatteryPos);
        charge(miningBattery, 2_000);
        helper.assertFalse(LunarInstallationPower.tryRestore((net.minecraft.server.level.ServerLevel) level, second,
                        "test:mining:1", miningCenter, LunarInstallationPower.MINING_COST_FE, miningObj),
                "Insufficient FE must not restore the mining panel");
        helper.assertValueEqual(miningBattery.energy().getAmountAsInt(), 2_000,
                "Insufficient FE must consume nothing at the mine");
        charge(miningBattery, 500);
        helper.assertTrue(LunarInstallationPower.tryRestore((net.minecraft.server.level.ServerLevel) level, second,
                        "test:mining:1", miningCenter, LunarInstallationPower.MINING_COST_FE, miningObj),
                "Exact FE must restore the mining panel");
        helper.assertValueEqual(miningBattery.energy().getAmountAsInt(), 0,
                "Restoration must spend exactly the mining FE cost");
        // Panel localization across all four rotations (independent audit): template-local
        // dome panel cells transformed through the piece position/rotation must land inside
        // the piece bounding box, and nearestPanel must verify the actual copper block.
        var domeStructure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_dome"))).value();
        int rotIndex = 0;
        for (var rotation : Rotation.values()) {
            BlockPos pieceOrigin = helper.absolutePos(new BlockPos(60 + rotIndex * 40, 1, 40));
            var element = StructurePoolElement.single(AstralIndustries.MOD_ID + ":lunar_dome_r2")
                    .apply(StructureTemplatePool.Projection.RIGID);
            var pieceBox = element.getBoundingBox(level.getStructureManager(), pieceOrigin, rotation);
            var piece = new PoolElementStructurePiece(level.getStructureManager(), element, pieceOrigin, 1, rotation,
                    pieceBox, JigsawStructure.DEFAULT_LIQUID_SETTINGS);
            var start = new StructureStart(domeStructure, ChunkPos.containing(pieceOrigin), 0,
                    new PiecesContainer(List.of(piece)));
            var panels = LunarInstallationPower.panelWorldPositions(start, LunarInstallationPower.DOME_PANELS, 27, 27);
            helper.assertValueEqual(panels.size(), LunarInstallationPower.DOME_PANELS.length,
                    "Panel transform must yield every dome panel cell");
            for (BlockPos panel : panels) {
                helper.assertTrue(pieceBox.isInside(panel), "Panel cell must lie inside the piece box for " + rotation);
            }
            BlockPos firstPanel = panels.getFirst();
            level.setBlockAndUpdate(firstPanel, Blocks.COPPER_BLOCK.defaultBlockState());
            helper.assertValueEqual(LunarInstallationPower.nearestPanel((net.minecraft.server.level.ServerLevel) level,
                            start, firstPanel, LunarInstallationPower.DOME_PANELS, 27, 27), firstPanel,
                    "nearestPanel must verify the real copper panel for " + rotation);
            helper.assertTrue(LunarInstallationPower.nearestPanel((net.minecraft.server.level.ServerLevel) level,
                            start, firstPanel.offset(20, 0, 0), LunarInstallationPower.DOME_PANELS, 27, 27) == null,
                    "Far from the panel must not count as panel interaction for " + rotation);
            rotIndex++;
        }
        helper.succeed();
    }

    private static void verifyAlienSurfacePredicate(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base.above(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(LunarAlienSpawns.isAtSurface(level, base.above(2)),
                "Air at the real motion-blocking surface must count as surface");
        helper.assertFalse(LunarAlienSpawns.isAtSurface(level, base.above(1)),
                "The solid top block must not count as a surface spawn position");
        helper.assertFalse(LunarAlienSpawns.isAtSurface(level, base),
                "A cavity position below the surface must not count as surface");
        helper.succeed();
    }

    private static void verifyAlienSkylightGate(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        // Open surface air: sky light only, no artificial light, no cover above.
        BlockPos surface = base.above();
        var alien = Machines.LUNAR_ALIEN.get().create(level, EntitySpawnReason.NATURAL);
        alien.snapTo(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5, 0.0F, 0.0F);
        float walkTarget = alien.getWalkTargetValue(surface, level);
        helper.assertTrue(LunarAlienSpawns.isAtSurface(level, surface),
                "Open surface must satisfy the surface helper");
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, surface) < 8,
                "Open surface without artificial light must pass the block-light rule");
        helper.assertTrue(walkTarget < 0.0F,
                "Inherited monster walk-target gate must reject bright open sky (walk=" + walkTarget + ")");
        helper.assertFalse(alien.checkSpawnRules(level, EntitySpawnReason.NATURAL),
                "Outside the Moon the inherited checkSpawnRules behaviour must be preserved");
        alien.discard();
        helper.succeed();
    }

    private static void verifyAnchors(GameTestHelper helper) {
        for (long seed : new long[]{42L, 517L, -29395L, 0L, 1L, 123456789L}) {
            var anchors = MoonAnchorPlacement.anchorsForSeed(seed, 1500, 3);
            helper.assertValueEqual(anchors.size(), 3, "Exactly three anchors per seed");
            helper.assertTrue(new HashSet<>(anchors).size() == 3, "Anchors must be distinct chunks");
            helper.assertTrue(anchors.equals(MoonAnchorPlacement.anchorsForSeed(seed, 1500, 3)),
                    "Anchors must be deterministic for a seed");
            for (ChunkPos anchor : anchors) {
                double radius = Math.hypot(anchor.x(), anchor.z());
                helper.assertTrue(radius >= 1498.0 && radius <= 1501.5,
                        "Anchors must sit on the 1500-chunk ring (seed " + seed + ", r=" + radius + ")");
            }
            for (int i = 0; i < anchors.size(); i++) {
                for (int j = i + 1; j < anchors.size(); j++) {
                    ChunkPos a = anchors.get(i);
                    ChunkPos b = anchors.get(j);
                    double cos = (a.x() * (double) b.x() + a.z() * (double) b.z())
                            / (Math.hypot(a.x(), a.z()) * Math.hypot(b.x(), b.z()));
                    helper.assertTrue(cos <= 0.17365,
                            "Anchors must stay at least 80 degrees apart (seed " + seed + ")");
                }
            }
        }
        System.out.println("[BUNKER-ANCHORS-42] " + MoonAnchorPlacement.anchorsForSeed(42L, 1500, 3));
        // Mars shelters: one of four candidate regions, equally balanced across zero/negative sectors.
        for (long seed : new long[]{42L, 517L, -29395L, 0L}) {
            for (int sx = -3; sx <= 3; sx++) for (int sz = -3; sz <= 3; sz++) {
                int count = 0;
                for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                    boolean selected = dev.astralindustries.orbit.SurveySiteFeature.isMarsShelterRegion(seed, sx * 2 + x, sz * 2 + z);
                    if (selected) count++;
                    helper.assertTrue(selected == dev.astralindustries.orbit.SurveySiteFeature.isMarsShelterRegion(seed, sx * 2 + x, sz * 2 + z), "Mars candidate must be deterministic");
                }
                helper.assertValueEqual(count, 1, "One Mars shelter candidate per four regions");
            }
        }
        // T2 survey shelter: exactly one candidate region per 10x10-region sector, deterministic.
        for (long seed : new long[]{42L, 517L, -29395L, 0L}) {
            for (int[] sector : new int[][]{{0, 0}, {1, -2}, {-3, 4}}) {
                int candidates = 0;
                for (int rx = sector[0] * 10; rx < sector[0] * 10 + 10; rx++) {
                    for (int rz = sector[1] * 10; rz < sector[1] * 10 + 10; rz++) {
                        if (dev.astralindustries.orbit.SurveySiteFeature.isShelterRegion(seed, rx, rz)) candidates++;
                        helper.assertTrue(dev.astralindustries.orbit.SurveySiteFeature.isShelterRegion(seed, rx, rz)
                                        == dev.astralindustries.orbit.SurveySiteFeature.isShelterRegion(seed, rx, rz),
                                "T2 shelter candidacy must be deterministic");
                    }
                }
                helper.assertValueEqual(candidates, 1,
                        "Exactly one T2 shelter candidate per sector (seed " + seed + ")");
            }
        }
        helper.succeed();
    }

    private static void assertTemplateSpan(GameTestHelper helper, String templateId, int x, int y, int z) {
        var level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var element = StructurePoolElement.single(AstralIndustries.MOD_ID + ":" + templateId)
                .apply(StructureTemplatePool.Projection.RIGID);
        var box = element.getBoundingBox(level.getStructureManager(), origin, Rotation.NONE);
        helper.assertValueEqual(box.getXSpan(), x, "Template " + templateId + " width");
        helper.assertValueEqual(box.getYSpan(), y, "Template " + templateId + " height");
        helper.assertValueEqual(box.getZSpan(), z, "Template " + templateId + " depth");
    }

    private static void verifyRebrandStructures(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var moonHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon")));
        var iceHolder = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_ice_fields")));
        for (String[] pair : new String[][]{{"mining_complex", "mining_complexes"}, {"crashed_vessel", "crashed_vessels"}, {"lunar_dome", "lunar_domes"}, {"lunar_outpost", "lunar_outposts"}}) {
            String id = pair[0];
            var structure = registries.lookupOrThrow(Registries.STRUCTURE)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE,
                            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).value();
            helper.assertTrue(structure.biomes().contains(moonHolder) && structure.biomes().contains(iceHolder),
                    id + " must generate in both lunar biomes");
            var set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, pair[1])))
                    .value();
            helper.assertTrue(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
                    id + " placement must stay random-spread (no global cap promise)");
            helper.assertTrue(registries.lookupOrThrow(Registries.TEMPLATE_POOL).containsKey(
                            ResourceKey.create(Registries.TEMPLATE_POOL,
                                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))),
                    id + " template pool must exist");
        }
        // Six-tier spacing ladder (salts unchanged; only spacing/separation moved).
        Object[][] spacings = {{"crashed_vessels", 56, 18}, {"lunar_outposts", 72, 24},
                {"lunar_domes", 88, 28}, {"mining_complexes", 104, 32}};
        for (Object[] row : spacings) {
            var tierSet = registries.lookupOrThrow(Registries.STRUCTURE_SET)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, (String) row[0]))).value();
            helper.assertTrue(tierSet.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
                    row[0] + " must use random-spread placement");
            var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) tierSet.placement();
            helper.assertValueEqual(placement.spacing(), (Integer) row[1], row[0] + " spacing");
            helper.assertValueEqual(placement.separation(), (Integer) row[2], row[0] + " separation");
        }
        var resources = helper.getLevel().getServer().getResourceManager();
        for (String path : List.of("structure/mining_complex.nbt", "structure/crashed_vessel.nbt",
                "structure/research_bunker.nbt", "structure/lunar_outpost.nbt", "structure/lunar_dome.nbt",
                "structure/lunar_outpost_r1.nbt", "structure/lunar_dome_r1.nbt",
                "structure/research_bunker_monumental_v2.nbt", "structure/lunar_outpost_r2.nbt",
                "structure/lunar_dome_r2.nbt", "structure/mining_complex_v2.nbt", "structure/crashed_vessel_v2.nbt",
                "loot_table/chests/mining_complex.json", "loot_table/chests/crashed_vessel.json",
                "loot_table/chests/lunar_dome.json", "loot_table/chests/lunar_outpost.json",
                "loot_table/chests/research_bunker.json",
                "loot_table/chests/t1_vessel.json", "loot_table/chests/t2_survey_site.json",
                "loot_table/chests/t3_outpost.json", "loot_table/chests/t4_dome.json",
                "loot_table/chests/t5_mining.json", "loot_table/chests/t6_bunker.json")) {
            helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                            AstralIndustries.MOD_ID, path)).isPresent(),
                    "Resource must exist: " + path);
        }
        assertTemplateSpan(helper, "lunar_outpost_r2", 37, 14, 29);
        assertTemplateSpan(helper, "lunar_dome_r2", 27, 12, 27);
        assertTemplateSpan(helper, "mining_complex_v2", 27, 13, 21);
        assertTemplateSpan(helper, "crashed_vessel_v2", 23, 7, 13);
        helper.succeed();
    }
}
