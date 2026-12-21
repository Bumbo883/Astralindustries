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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaProgressionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "europa_progression"),
                        (Consumer<GameTestHelper>) EuropaProgressionGameTest::checkProgression));
    }

    private static void checkProgression(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipeAccess = level.recipeAccess();
        var aerospace = new ItemStack(AstralContent.AEROSPACE_PLATE.get());
        var thermalInput = CraftingInput.of(3, 2, List.of(new ItemStack(Items.BRICK), new ItemStack(Items.BRICK),
                new ItemStack(Items.BRICK), aerospace, aerospace, aerospace));
        var thermal = recipeAccess.getRecipeFor(RecipeType.CRAFTING, thermalInput, level)
                .orElseThrow(() -> helper.assertionException("Pre-flight thermal plate recipe missing"))
                .value().assemble(thermalInput);
        helper.assertTrue(thermal.is(AstralContent.THERMAL_PLATE.get()), "Wrong insulation material");
        var suitInput = CraftingInput.of(3, 3, List.of(aerospace, ItemStack.EMPTY, aerospace, thermal,
                new ItemStack(AstralContent.CARBON_FIBER.get()), thermal, aerospace, aerospace, aerospace));
        helper.assertTrue(recipeAccess.getRecipeFor(RecipeType.CRAFTING, suitInput, level)
                .map(recipe -> recipe.value().assemble(suitInput).is(AstralContent.THERMAL_CHESTPLATE.get())).orElse(false),
                "The thermal chestplate must be craftable without Europa resources");
        var raw = new ItemStack(AstralContent.MARTIAN_CRYSTAL.get());
        var refinerInput = new SingleRecipeInput(raw);
        var refining = recipeAccess.getRecipeFor(OrbitalRefiningRecipe.TYPE.get(), refinerInput, level)
                .orElseThrow(() -> helper.assertionException("The orbital refining recipe did not load"));
        var refined = refining.value().assemble(refinerInput);
        helper.assertTrue(refined.is(AstralContent.REFINED_MARTIAN_CRYSTAL.get()), "Wrong refining output");

        var plate = new ItemStack(AstralContent.LUNAR_ALLOY_PLATE.get());
        var structure = new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());
        var cell = new ItemStack(AstralContent.ENERGY_CELL.get());
        var oldCore = new ItemStack(AstralContent.NAVIGATION_CORE.get());
        var coreInput = CraftingInput.of(3, 3, List.of(plate, refined, plate, structure, oldCore, structure,
                ItemStack.EMPTY, cell, ItemStack.EMPTY));
        var orbitalCore = recipeAccess.getRecipeFor(RecipeType.CRAFTING, coreInput, level)
                .orElseThrow(() -> helper.assertionException("The orbital navigation core recipe did not load"))
                .value().assemble(coreInput);
        helper.assertTrue(orbitalCore.is(AstralContent.ORBITAL_NAVIGATION_CORE.get()), "Wrong navigation core");

        var circuit = new ItemStack(AstralContent.ADVANCED_CIRCUIT.get());
        var hull = new ItemStack(AstralContent.ROCKET_HULL.get());
        var tank = new ItemStack(AstralContent.ROCKET_TANK.get());
        var engine = new ItemStack(AstralContent.ROCKET_ENGINE.get());
        var oldT3 = CraftingInput.of(3, 3, List.of(plate, circuit, plate, hull, oldCore, tank, cell, engine, cell));
        helper.assertTrue(recipeAccess.getRecipeFor(RecipeType.CRAFTING, oldT3, level).isEmpty(),
                "The old T3 recipe still bypasses Mars");
        var t3Input = CraftingInput.of(3, 3, List.of(plate, circuit, plate, hull, orbitalCore, tank, cell, engine, cell));
        helper.assertTrue(recipeAccess.getRecipeFor(RecipeType.CRAFTING, t3Input, level).isEmpty(),
                "The vanilla workbench must not bypass assembly level II");
        helper.assertTrue(dev.astralindustries.rocket.RocketAssemblyRecipe.T3.requirement(3).is(orbitalCore.getItem()),
                "The assembly bench must require the orbital core for T3");

        var ice = new SingleRecipeInput(new ItemStack(Machines.EUROPA_ICE.get()));
        helper.assertTrue(recipeAccess.getRecipeFor(OxygenRecipe.TYPE.get(), ice, level)
                .map(recipe -> recipe.value().assemble(ice).is(AstralContent.OXYGEN_CANISTER.get())).orElse(false),
                "Europa ice must be usable in the oxygenator");

        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Machines.ORBITAL_REFINER.get());
        helper.setBlock(pos.west(), Machines.GENERATOR.get());
        var refiner = helper.getBlockEntity(pos, MachineEntity.class);
        var generator = helper.getBlockEntity(pos.west(), MachineEntity.class);
        refiner.inventory().setItem(0, raw);
        generator.inventory().setItem(0, new ItemStack(Items.COAL));
        helper.runAfterDelay(OrbitalRefiningRecipe.WORK_TICKS + 10, () -> {
            helper.assertTrue(refiner.stored() >= OrbitalRefiningRecipe.WORK_TICKS, "Refinery did not receive its energy budget");
            helper.assertTrue(refiner.inventory().getItem(0).is(AstralContent.MARTIAN_CRYSTAL.get()),
                    "The refinery consumed the input on Earth");
            helper.assertTrue(refiner.inventory().getItem(1).isEmpty(), "The refinery processed a crystal on Earth");
            helper.assertValueEqual(refiner.workRemaining(), 0, "Refinery progressed outside orbit");
            helper.succeed();
        });
    }
}
