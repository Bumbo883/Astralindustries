package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class AlloySmelterGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(id("alloy_line"), (Consumer<GameTestHelper>) AlloySmelterGameTest::alloyLine);
            registry.register(id("alloy_pause"), (Consumer<GameTestHelper>) AlloySmelterGameTest::pauseAndResume);
            registry.register(id("rocket_fuel_line"), (Consumer<GameTestHelper>) AlloySmelterGameTest::rocketFuelLine);
            registry.register(id("petroleum_line"), (Consumer<GameTestHelper>) AlloySmelterGameTest::petroleumLine);
            registry.register(id("oxygenator_line"), (Consumer<GameTestHelper>) AlloySmelterGameTest::oxygenatorLine);
        });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
    }

    private static void alloyLine(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 3, 1);
        BlockPos cable = generator.east();
        BlockPos smelter = cable.east();
        BlockPos press = smelter.below().south();
        BlockPos output = press.below();
        helper.setBlock(generator, Machines.GENERATOR.get());
        helper.setBlock(cable, Machines.CABLE.get());
        helper.setBlock(cable.below(), Machines.CABLE.get());
        helper.setBlock(cable.below().south(), Machines.CABLE.get());
        helper.setBlock(smelter, Machines.ALLOY_SMELTER.get());
        helper.setBlock(press, Machines.PRESS.get());
        hopper(helper, generator.above(), Direction.DOWN).setItem(0, new ItemStack(Items.COAL));
        HopperBlockEntity steel = hopper(helper, smelter.above(), Direction.DOWN);
        steel.setItem(0, new ItemStack(Items.IRON_INGOT));
        steel.setItem(1, new ItemStack(AstralContent.AEROSPACE_STEEL.get()));
        HopperBlockEntity copper = hopper(helper, smelter.south(), Direction.NORTH);
        copper.setItem(0, new ItemStack(Items.COPPER_INGOT));
        hopper(helper, smelter.below(), Direction.SOUTH);
        HopperBlockEntity collector = hopper(helper, output, Direction.DOWN);

        helper.succeedWhen(() -> {
            var plate = collector.getItem(0);
            helper.assertTrue(plate.is(AstralContent.STRUCTURAL_ALLOY_PLATE.get()), "The output hopper did not collect a structural alloy plate");
            helper.assertValueEqual(plate.getCount(), 1, "Plate count");
            helper.assertTrue(steel.getItem(0).is(Items.IRON_INGOT), "The steel input accepted an ordinary iron ingot");
            helper.assertTrue(steel.getItem(1).isEmpty(), "The steel hopper retained the aerospace steel");
            helper.assertTrue(copper.isEmpty(), "The copper hopper retained the copper ingot");
        });
    }

    private static void pauseAndResume(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Machines.ALLOY_SMELTER.get());
        MachineEntity smelter = helper.getBlockEntity(pos, MachineEntity.class);
        var inventory = smelter.inventory();
        inventory.setItem(0, new ItemStack(AstralContent.AEROSPACE_STEEL.get()));
        inventory.setItem(1, new ItemStack(Items.COPPER_INGOT));
        inventory.setItem(2, new ItemStack(AstralContent.STRUCTURAL_ALLOY.get(), 64));
        supply(helper, pos, 400);

        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(smelter.stored(), 400, "Energy while the output is full");
            helper.assertValueEqual(inventory.getItem(2).getCount(), 64, "Full output stack");
            inventory.setItem(2, ItemStack.EMPTY);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(smelter.stored(), 0, "Energy after the partial operation");
            helper.assertTrue(smelter.workRemaining() > 0, "The partial operation should keep its progress");
            helper.assertTrue(inventory.getItem(0).is(AstralContent.AEROSPACE_STEEL.get()), "The steel was consumed before completion");
            helper.assertTrue(inventory.getItem(1).is(Items.COPPER_INGOT), "The copper was consumed before completion");
            helper.assertTrue(inventory.getItem(2).isEmpty(), "The machine produced output without sufficient energy");
            helper.assertBlockProperty(pos, MachineBlock.ACTIVE, false);
            supply(helper, pos, 6_000);
        });
        helper.runAfterDelay(205, () -> {
            var result = inventory.getItem(2);
            helper.assertTrue(result.is(AstralContent.STRUCTURAL_ALLOY.get()), "The operation did not finish after power returned");
            helper.assertValueEqual(result.getCount(), 1, "Alloy count");
            helper.assertTrue(inventory.getItem(0).isEmpty() && inventory.getItem(1).isEmpty(), "The operation did not consume both ingredients");
            helper.assertValueEqual(smelter.stored(), 0, "Energy after the completed operation");
            helper.succeed();
        });
    }

    private static HopperBlockEntity hopper(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        return helper.getBlockEntity(pos, HopperBlockEntity.class);
    }

    private static void rocketFuelLine(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Machines.ALLOY_SMELTER.get());
        MachineEntity smelter = helper.getBlockEntity(pos, MachineEntity.class);
        var inventory = smelter.inventory();
        inventory.setItem(2, new ItemStack(AstralContent.STRUCTURAL_ALLOY.get()));
        HopperBlockEntity refined = hopper(helper, pos.above(), Direction.DOWN);
        refined.setItem(0, new ItemStack(AstralContent.REFINED_OIL.get()));
        supply(helper, pos, 6_400);

        helper.runAfterDelay(12, () -> {
            helper.assertTrue(refined.isEmpty(), "The refined petroleum did not transfer through the hopper");
            helper.assertTrue(inventory.getItem(0).is(AstralContent.REFINED_OIL.get()), "Carbon refined did not enter the primary slot");
            HopperBlockEntity packing = hopper(helper, pos.south(), Direction.NORTH);
            packing.setItem(0, new ItemStack(Items.IRON_INGOT));
            packing.setItem(1, new ItemStack(Items.COPPER_INGOT));
        });
        helper.runAfterDelay(36, () -> {
            var packing = helper.getBlockEntity(pos.south(), HopperBlockEntity.class);
            helper.assertTrue(packing.getItem(0).is(Items.IRON_INGOT), "The hopper inserted iron alongside refined petroleum");
            packing.removeItem(0, 1);
            helper.assertTrue(packing.getItem(1).isEmpty(), "The copper did not transfer through the hopper");
            helper.assertTrue(inventory.getItem(1).is(Items.COPPER_INGOT), "Blaze packing did not enter the secondary slot");
            helper.assertValueEqual(smelter.stored(), 6_400, "Energy while alloy blocks the fuel output");
            helper.assertValueEqual(smelter.workRemaining(), 0, "Progress while alloy blocks the fuel output");
            helper.assertTrue(inventory.getItem(2).is(AstralContent.STRUCTURAL_ALLOY.get()), "The fuel recipe replaced the previous alloy output");
            helper.assertValueEqual(inventory.getItem(2).getCount(), 1, "Alloy count while the fuel recipe is blocked");
            inventory.setItem(2, ItemStack.EMPTY);
            hopper(helper, pos.below(), Direction.DOWN);
        });
        helper.runAfterDelay(223, () -> {
            var collector = helper.getBlockEntity(pos.below(), HopperBlockEntity.class);
            var fuel = collector.getItem(0);
            helper.assertTrue(fuel.is(AstralContent.ROCKET_FUEL.get()), "The output hopper did not collect rocket fuel");
            helper.assertValueEqual(fuel.getCount(), 4, "Rocket fuel count");
            helper.assertTrue(inventory.isEmpty(), "Fuel inputs or outputs remain in the smelter");
            helper.assertValueEqual(smelter.stored(), 0, "Energy after producing rocket fuel");
            helper.succeed();
        });
    }

    private static void petroleumLine(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(2, 4, 2);
        BlockPos pocket = pumpPos.below(2);
        BlockPos refineryPos = new BlockPos(5, 4, 2);
        helper.setBlock(pumpPos, Machines.OIL_PUMP.get());
        helper.setBlock(refineryPos, Machines.OIL_REFINERY.get());
        helper.setBlock(pocket, Machines.OIL_RESERVOIR.get());
        var pump = helper.getBlockEntity(pumpPos, MachineEntity.class);
        var refinery = helper.getBlockEntity(refineryPos, MachineEntity.class);
        var empty = new ItemStack(AstralContent.EMPTY_OIL_CANISTER.get(), 2);
        pump.inventory().setItem(0, empty);
        helper.assertFalse(refinery.inventory().canPlaceItem(0, empty), "Refining must require actual crude oil");
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(pump.workRemaining(), 0, "The pump should be idle without power");
            helper.assertBlockPresent(Machines.OIL_RESERVOIR.get(), pocket);
            supply(helper, pumpPos, 1_000);
        });
        helper.runAfterDelay(100, () -> {
            ItemStack crude = pump.inventory().removeItem(1, 64);
            helper.assertTrue(crude.is(AstralContent.CRUDE_OIL.get()), "Extraction must make a crude oil canister");
            helper.assertValueEqual(crude.getCount(), 1, "The only petroleum block should yield one canister");
            helper.assertValueEqual(pump.inventory().getItem(0).getCount(), 1, "An exhausted well must preserve spare canisters");
            helper.assertValueEqual(pump.stored(), 520, "The pump must debit exactly 480 FE");
            helper.assertBlockNotPresent(Machines.OIL_RESERVOIR.get(), pocket);
            refinery.inventory().setItem(0, crude);
            supply(helper, refineryPos, 1_000);
        });
        helper.runAfterDelay(215, () -> {
            var refined = refinery.inventory().getItem(1);
            helper.assertTrue(refined.is(AstralContent.REFINED_OIL.get()), "The refinery must produce refined petroleum");
            helper.assertValueEqual(refined.getCount(), 1, "One crude canister gives one refined canister");
            helper.assertValueEqual(refinery.stored(), 200, "Refining must debit exactly 800 FE");
            helper.assertTrue(refinery.inventory().getItem(0).isEmpty(), "The refinery must consume the crude canister");
            helper.assertValueEqual(pump.stored(), 520, "The exhausted pump must stop drawing power");
            helper.assertTrue(pump.inventory().getItem(1).isEmpty(), "An exhausted pump must not produce further output");
            helper.succeed();
        });
    }

    private static void oxygenatorLine(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Machines.OXYGENATOR.get());
        MachineEntity oxygenator = helper.getBlockEntity(pos, MachineEntity.class);
        var inventory = oxygenator.inventory();
        helper.assertTrue(!inventory.canPlaceItem(0, new ItemStack(Items.IRON_INGOT)),
                "The oxygenator accepted an ingredient without an oxygenating recipe");
        inventory.setItem(0, new ItemStack(AstralContent.LUNAR_ICE.get()));
        supply(helper, pos, OxygenRecipe.WORK_TICKS * OxygenRecipe.FE_PER_TICK);

        helper.succeedWhen(() -> {
            ItemStack result = inventory.getItem(1);
            helper.assertTrue(result.is(AstralContent.OXYGEN_CANISTER.get()), "The oxygenator did not produce an oxygen canister");
            helper.assertValueEqual(result.getCount(), 1, "Canister output count");
            helper.assertTrue(inventory.getItem(0).isEmpty(), "The oxygenator did not consume lunar ice");
            helper.assertValueEqual(oxygenator.stored(), 0, "Energy after filling one oxygen canister");
            helper.succeed();
        });
    }

    private static void supply(GameTestHelper helper, BlockPos pos, int amount) {
        var receiver = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(receiver != null, "The smelter has no input energy capability");
        while (amount > 0) {
            try (Transaction transaction = Transaction.openRoot()) {
                int transferred = receiver.insert(amount, transaction);
                helper.assertTrue(transferred > 0, "The smelter rejected the test energy");
                transaction.commit();
                amount -= transferred;
            }
        }
    }
}
