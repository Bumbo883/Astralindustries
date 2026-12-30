package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class DarkEnergyProgressionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "dark_energy_progression"),
                (Consumer<GameTestHelper>) DarkEnergyProgressionGameTest::progression));
    }

    private static void progression(GameTestHelper helper) {
        helper.assertValueEqual(MachineMenu.normalizedWork(100, 800), 12, "Custom cycle denominator");
        helper.assertValueEqual(MachineMenu.normalizedWork(900, 800), 100, "Progress must clamp");
        helper.assertValueEqual(MachineMenu.normalizedWork(0, 800), 0, "Empty progress");
        helper.assertValueEqual(MachineEntity.affordableWork(10, 2, 50), 5, "Nondefault work cost cannot overdraw 10 FE");
        helper.assertValueEqual(MachineEntity.affordableWork(10, 1, 50), 10, "Default work cost is unchanged");
        helper.assertValueEqual(MachineEntity.affordableWork(10, 7, 50), 1, "Fractional work cannot overdraw FE");
        helper.assertValueEqual(MachineEntity.affordableWork(0, 2, 50), 0, "No energy means no work");
        helper.assertValueEqual(MachineEntity.affordableWork(1, 2, 50), 0, "Insufficient energy means no work");
        helper.assertValueEqual(MachineEntity.affordableWork(2000, 1000, 50), 2, "Max configured work cost");
        helper.assertValueEqual(MachineEntity.affordableWork(500, 2, 3), 3, "Work cannot exceed remaining recipe");
        var ore = Machines.PROXIMA_CRYSTAL_ORE.get().defaultBlockState();
        helper.assertFalse(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(ore), "Diamond pickaxe must not harvest the ore");
        helper.assertTrue(new ItemStack(Items.NETHERITE_PICKAXE).isCorrectToolForDrops(ore), "Netherite pickaxe must harvest the ore");
        helper.assertFalse(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore), "Iron pickaxe must not harvest the ore");

        var level = helper.getLevel();
        var crystal = new SingleRecipeInput(new ItemStack(AstralContent.PROXIMA_CRYSTAL.get()));
        var refined = level.recipeAccess().getRecipeFor(OrbitalRefiningRecipe.TYPE.get(), crystal, level)
                .orElseThrow(() -> helper.assertionException("Proxima refining recipe did not load")).value().assemble(crystal);
        helper.assertTrue(refined.is(AstralContent.PROXIMA_STABILIZATION_COMPONENT.get()), "The orbital refinery must make a construction component");
        helper.assertTrue(level.recipeAccess().getRecipeFor(DarkEnergyExtractionRecipe.TYPE.get(), crystal, level).isEmpty(),
                "Raw crystals must not bypass the commissioned ring");
        var conventionalCell = new SingleRecipeInput(new ItemStack(AstralContent.ENERGY_CELL.get()));
        var cell = level.recipeAccess().getRecipeFor(DarkEnergyExtractionRecipe.TYPE.get(), conventionalCell, level)
                .orElseThrow(() -> helper.assertionException("Receiver recipe did not load")).value().assemble(conventionalCell);
        helper.assertTrue(cell.is(AstralContent.DARK_ENERGY_CELL.get()), "The receiver must produce the compatible cell ID");
        var plate = new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());
        verifyRingPayloads(helper, refined, plate);
        var standardBattery = new ItemStack(Machines.BATTERY.get());
        var inputs = CraftingInput.of(3, 3, List.of(plate, cell, plate, cell, standardBattery, cell, plate, cell, plate));
        var batteryStack = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, inputs, level)
                .orElseThrow(() -> helper.assertionException("Dark energy battery recipe did not load")).value().assemble(inputs);
        helper.assertTrue(batteryStack.is(Machines.DARK_ENERGY_BATTERY.get().asItem()), "Wrong crafted battery");
        var oldCell = new ItemStack(AstralContent.ENERGY_CELL.get());
        var bypass = CraftingInput.of(3, 3, List.of(plate, oldCell, plate, oldCell, standardBattery, oldCell, plate, oldCell, plate));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, bypass, level).isEmpty(),
                "The new battery must require the dark energy cells");

        checkReceiverNeedsStation(helper);
        BlockPos pos = new BlockPos(2, 180, 2);
        helper.setBlock(pos, Machines.DARK_ENERGY_BATTERY.get());
        helper.setBlock(pos.west(), Machines.BATTERY.get());
        helper.setBlock(pos.east(), Machines.PRESS.get());
        var battery = helper.getBlockEntity(pos, MachineEntity.class);
        var oldBattery = helper.getBlockEntity(pos.west(), MachineEntity.class);
        var press = helper.getBlockEntity(pos.east(), MachineEntity.class);
        helper.assertValueEqual(battery.kind().capacity, 8_000_000, "Dark energy battery capacity");
        helper.assertValueEqual(oldBattery.kind().capacity, 1_000_000, "Old battery capacity changed");
        var lookup = level.registryAccess();
        var initial = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        initial.putInt("energy", 9_000_000);
        battery.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, initial.buildResult()));
        helper.assertValueEqual(battery.stored(), 8_000_000, "Persisted energy must clamp to battery capacity");
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        battery.saveAdditional(saved);
        var restored = new MachineEntity(helper.absolutePos(pos), Machines.DARK_ENERGY_BATTERY.get().defaultBlockState());
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult()));
        helper.assertValueEqual(restored.stored(), 8_000_000, "Saved battery must preserve the full charge");
        helper.succeedWhen(() -> {
            helper.assertTrue(press.stored() > 0, "The battery must supply power to the press");
            helper.assertValueEqual(oldBattery.stored(), 0, "The two kinds of battery must not loop energy");
            helper.assertValueEqual(battery.stored() + press.stored(), 8_000_000, "Energy conservation during transfer");
        });
    }

    private static void verifyRingPayloads(GameTestHelper helper, ItemStack component, ItemStack plate) {
        var world = helper.getLevel();
        var circuit = new ItemStack(AstralContent.ADVANCED_CIRCUIT.get());
        var frame = new ItemStack(AstralContent.INDUSTRIAL_FRAME.get());
        for (boolean collector : new boolean[]{true, false}) {
            var material = new ItemStack(collector ? AstralContent.ENERGY_CELL.get() : AstralContent.REFINED_TITAN_COMPOUND.get());
            var input = CraftingInput.of(3, 3, List.of(plate, circuit, plate, material, component, material, plate, frame, plate));
            var output = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, world)
                    .orElseThrow(() -> helper.assertionException("Ring payload recipe did not load")).value().assemble(input);
            helper.assertTrue(output.is(collector ? AstralContent.BLACK_HOLE_COLLECTOR.get() : AstralContent.BLACK_HOLE_STABILIZER.get()),
                    "Wrong product in ring payload recipe");
            helper.assertValueEqual(output.getCount(), 2, "Each recipe must craft two usable payloads");
            helper.assertTrue(output.getCount() <= output.getMaxStackSize(), "Payload recipe cannot exceed the item's stack limit");
        }
    }

    private static void checkReceiverNeedsStation(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 180, 6);
        helper.setBlock(pos, Machines.DARK_ENERGY_RECEIVER.get());
        var receiver = helper.getBlockEntity(pos, MachineEntity.class);
        receiver.inventory().setItem(0, new ItemStack(AstralContent.ENERGY_CELL.get()));
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        saved.putInt("energy", 52_000);
        saved.putInt("progress", 200);
        saved.store("dark_energy_recipe", Identifier.CODEC,
                level.recipeAccess().getRecipeFor(DarkEnergyExtractionRecipe.TYPE.get(),
                        new SingleRecipeInput(receiver.inventory().getItem(0)), level).orElseThrow().id().identifier());
        saved.store("slot_0", ItemStack.OPTIONAL_CODEC, receiver.inventory().getItem(0));
        receiver.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertValueEqual(receiver.workRemaining(), DarkEnergyExtractionRecipe.WORK_PER_CELL / 2,
                "An existing receiver must keep its half-finished cycle");
        var upgraded = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        receiver.saveAdditional(upgraded);
        receiver.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), upgraded.buildResult()));
        receiver.tick();
        helper.assertValueEqual(receiver.workRemaining(), DarkEnergyExtractionRecipe.WORK_PER_CELL / 2,
                "A second load must not migrate progress again");
        helper.assertValueEqual(receiver.darkEnergyLink(), MachineEntity.DarkEnergyLink.STATION_REQUIRED, "Receiver link on Earth");
        helper.assertValueEqual(receiver.stored(), 52_000, "Receiver must not draw energy on Earth");
        helper.assertTrue(receiver.inventory().getItem(1).isEmpty(), "Receiver produced a cell on Earth");
    }
}
