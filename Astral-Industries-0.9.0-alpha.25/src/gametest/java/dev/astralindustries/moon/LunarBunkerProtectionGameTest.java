package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LunarBunkerProtectionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_bunker_protection"),
                (Consumer<GameTestHelper>) LunarBunkerProtectionGameTest::verify));
    }

    private static BlockPos rotate90(BlockPos origin, int x, int y, int z) {
        return origin.offset(-z, y, x);
    }
    private static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var template = level.getStructureManager().getOrCreate(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker_monumental_v3"));
        // Use actual v3 template cells under rotation; avoid placing the whole 97x73 structure.
        BlockPos origin = helper.absolutePos(new BlockPos(450, 0, 450));
        var settings = new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90);
        helper.assertTrue(template.filterBlocks(origin, settings, Blocks.CHEST).isEmpty(),
                "The v3 template may not contain accessible reward loot");
        int shell = 0;
        for (var block : java.util.List.of(VaultSecurity.ALLOY.get(), VaultSecurity.PANEL.get(),
                VaultSecurity.GLASS.get(), VaultSecurity.GRATE.get(), VaultSecurity.SEALED_CABINET.get())) {
            var cells = template.filterBlocks(origin, settings, block);
            if (block != VaultSecurity.SEALED_CABINET.get()) shell += cells.size();
            else helper.assertValueEqual(cells.size(), 1, "Exactly one sealed cabinet");
            for (var cell : cells) level.setBlockAndUpdate(cell.pos(), cell.state());
        }
        helper.assertValueEqual(shell, 82, "All six faces including the two secure door cells");
        var doors = template.filterBlocks(origin, settings, Machines.BUNKER_DOOR.get()).stream()
                .filter(door -> door.state().getValue(BunkerDoorBlock.LOCKED)).toList();
        helper.assertValueEqual(doors.size(), 20, "Ten normal locked door pairs remain");
        for (var door : doors) level.setBlockAndUpdate(door.pos(), door.state());
        BlockPos terminalPos = rotate90(origin, 48, 13, 45);
        BlockPos corePos = rotate90(origin, 18, 1, 58);
        BlockPos cabinet = rotate90(origin, 72, 1, 58);
        BlockPos breach = rotate90(origin, 72, 4, 58);
        BlockPos gate = rotate90(origin, 72, 1, 59);
        level.setBlockAndUpdate(terminalPos, Machines.BUNKER_TERMINAL.get().defaultBlockState());
        level.setBlockAndUpdate(corePos, Machines.BATTERY.get().defaultBlockState());
        var terminal = Machines.BUNKER_TERMINAL.get();
        var battery = (MachineEntity) level.getBlockEntity(corePos);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var survey = AstralContent.LUNAR_SURVEY_DATA.get();
        helper.assertTrue(BunkerTerminalBlock.rewardShellIntact(level, terminalPos, 1), "Rotated protection must match");
        helper.assertTrue(level.getBlockEntity(cabinet) == null, "A sealed cabinet never contains loot");
        helper.assertFalse(BunkerTerminalBlock.isRecoveredInstance(level, terminalPos), "A sealed bunker is unrecovered");
        player.getInventory().add(new ItemStack(survey));
        helper.assertFalse(terminal.restorePower(level, terminalPos, player), "An empty core cannot open the chamber");
        try (Transaction tx = Transaction.openRoot()) {
            int added = 0;
            while (added < BunkerTerminalBlock.POWER_COST) {
                int amount = battery.energy().insert(BunkerTerminalBlock.POWER_COST - added, tx);
                if (amount <= 0) break;
                added += amount;
            }
            helper.assertValueEqual(added, BunkerTerminalBlock.POWER_COST, "Charge the linked battery");
            tx.commit();
        }
        level.setBlockAndUpdate(breach, Blocks.AIR.defaultBlockState());
        helper.assertFalse(terminal.restorePower(level, terminalPos, player), "An incomplete shell must fail closed");
        helper.assertValueEqual(battery.energy().getAmountAsInt(), BunkerTerminalBlock.POWER_COST, "No FE lost when malformed");
        helper.assertValueEqual(player.getInventory().countItem(survey), 1, "No data lost when malformed");
        level.setBlockAndUpdate(breach, VaultSecurity.ALLOY.get().defaultBlockState());
        helper.assertTrue(terminal.restorePower(level, terminalPos, player), "A paid valid terminal opens its reward");
        helper.assertTrue(BunkerTerminalBlock.isRecoveredInstance(level, terminalPos), "Opened bunker is recovered");
        helper.assertTrue(level.getBlockState(gate).is(Machines.BUNKER_DOOR.get())
                && level.getBlockState(gate).getValue(BunkerDoorBlock.OPEN)
                && !level.getBlockState(gate).getValue(BunkerDoorBlock.LOCKED), "Original unlocked door is restored");
        helper.assertValueEqual(battery.energy().getAmountAsInt(), 0, "Restoration spends its FE");
        helper.assertValueEqual(player.getInventory().countItem(survey), 0, "Restoration consumes survey data");
        helper.assertTrue(level.getBlockEntity(cabinet) instanceof ChestBlockEntity, "Reward appears after restoration");
        var chest = (ChestBlockEntity) level.getBlockEntity(cabinet);
        helper.assertValueEqual(chest.getLootTable(), ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/t6_bunker")), "Original reward table is preserved");
        chest.unpackLootTable(player);
        chest.clearContent();
        helper.assertFalse(terminal.restorePower(level, terminalPos, player), "No repeat payment or refill");
        helper.assertTrue(chest.isEmpty() && chest.getLootTable() == null, "Reward must not refill after terminal consultation");
        helper.succeed();
    }
}