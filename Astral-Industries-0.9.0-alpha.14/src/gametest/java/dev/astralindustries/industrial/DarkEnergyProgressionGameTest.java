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
        var ore = Machines.PROXIMA_CRYSTAL_ORE.get().defaultBlockState();
        helper.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(ore), "Diamond pickaxe must harvest the ore");
        helper.assertFalse(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore), "Iron pickaxe must not harvest the ore");

        var level = helper.getLevel();
        var crystal = new SingleRecipeInput(new ItemStack(AstralContent.PROXIMA_CRYSTAL.get()));
        var cell = level.recipeAccess().getRecipeFor(OrbitalRefiningRecipe.TYPE.get(), crystal, level)
                .orElseThrow(() -> helper.assertionException("Dark energy refining recipe did not load")).value().assemble(crystal);
        helper.assertTrue(cell.is(AstralContent.DARK_ENERGY_CELL.get()), "Wrong product from the Proxima crystal");
        var plate = new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());
        var standardBattery = new ItemStack(Machines.BATTERY.get());
        var inputs = CraftingInput.of(3, 3, List.of(plate, cell, plate, cell, standardBattery, cell, plate, cell, plate));
        var batteryStack = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, inputs, level)
                .orElseThrow(() -> helper.assertionException("Dark energy battery recipe did not load")).value().assemble(inputs);
        helper.assertTrue(batteryStack.is(Machines.DARK_ENERGY_BATTERY.get().asItem()), "Wrong crafted battery");
        var oldCell = new ItemStack(AstralContent.ENERGY_CELL.get());
        var bypass = CraftingInput.of(3, 3, List.of(plate, oldCell, plate, oldCell, standardBattery, oldCell, plate, oldCell, plate));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, bypass, level).isEmpty(),
                "The new battery must require the dark energy cells");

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
}
