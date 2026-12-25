package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.OrbitalRefiningRecipe;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanProgressionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "titan_progression"),
                        (Consumer<GameTestHelper>) TitanProgressionGameTest::checkProgression));
    }

    private static void checkProgression(GameTestHelper helper) {
        var level = helper.getLevel();
        var salts = new ItemStack(AstralContent.EUROPA_SALTS.get());
        var thermal = new ItemStack(AstralContent.THERMAL_PLATE.get());
        var tank = new ItemStack(AstralContent.ROCKET_TANK.get());
        var plate = new ItemStack(AstralContent.LUNAR_ALLOY_PLATE.get());
        var empty = ItemStack.EMPTY;
        ItemStack cryogenicTank = craft(helper, CraftingInput.of(3, 3,
                List.of(empty, salts, empty, thermal, tank, thermal, empty, plate, empty)),
                AstralContent.CRYOGENIC_TANK.get());
        var core = new ItemStack(AstralContent.NAVIGATION_CORE.get());
        var hull = new ItemStack(AstralContent.ROCKET_HULL.get());
        var orbital = new ItemStack(AstralContent.ORBITAL_NAVIGATION_CORE.get());
        var energy = new ItemStack(AstralContent.ENERGY_CELL.get());
        var engine = new ItemStack(AstralContent.ROCKET_ENGINE.get());

        var oldInput = CraftingInput.of(3, 3, List.of(plate, core, plate, hull, orbital, tank, energy, engine, energy));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, oldInput, level).isEmpty(),
                "The old T4 recipe bypassed Europa");
        var t4Input = CraftingInput.of(3, 3, List.of(plate, core, plate, hull, orbital, cryogenicTank, energy, engine, energy));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, t4Input, level).isEmpty(),
                "The T4 must require the assembly bench");
        helper.assertTrue(RocketAssemblyRecipe.T4.requirement(2).is(cryogenicTank.getItem()), "T4 must require the cryogenic tank");
        ItemStack rocket = RocketAssemblyRecipe.T4.output();
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 0, "Newly crafted rocket must need refueling");

        var paper = new ItemStack(Items.PAPER);
        craft(helper, CraftingInput.of(3, 3, List.of(new ItemStack(AstralContent.NAV_DATA_TITAN.get()), paper, paper, paper, salts, paper, paper,
                new ItemStack(Items.COMPASS), paper)), AstralContent.TITAN_CHART.get());

        var iron = new ItemStack(Items.IRON_INGOT);
        var copper = new ItemStack(Items.COPPER_INGOT);
        var stationRefueler = craft(helper, CraftingInput.of(3, 3, List.of(
                iron, new ItemStack(AstralContent.BASIC_CIRCUIT.get()), iron, copper, tank, copper, iron,
                new ItemStack(AstralContent.INDUSTRIAL_FRAME.get()), iron)), Machines.STATION_REFUELER.asItem());
        craft(helper, CraftingInput.of(3, 3, List.of(iron, salts, iron, thermal,
                stationRefueler, thermal, iron, energy, iron)), Machines.CRYOGENIC_REFUELER.asItem());

        ItemStack fuel = craft(helper, CraftingInput.of(3, 1, List.of(
                new ItemStack(AstralContent.ROCKET_FUEL.get()), new ItemStack(Machines.EUROPA_ICE.get()),
                copper)), AstralContent.CRYOGENIC_FUEL.get());
        helper.assertValueEqual(fuel.getCount(), 2, "Canisters per crafting operation");

        var refineInput = new SingleRecipeInput(new ItemStack(AstralContent.TITAN_COMPOUND.get()));
        ItemStack refined = level.recipeAccess().getRecipeFor(OrbitalRefiningRecipe.TYPE.get(), refineInput, level)
                .orElseThrow(() -> helper.assertionException("Missing Titan refining recipe")).value().assemble(refineInput);
        helper.assertTrue(refined.is(AstralContent.REFINED_TITAN_COMPOUND.get()), "Incorrect result from orbital refining");
        var pressure = new ItemStack(Machines.PRESSURE_CONTROLLER.get());
        var oldT5 = CraftingInput.of(3, 3, List.of(plate, pressure, plate, hull, orbital, cryogenicTank, energy, engine, energy));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, oldT5, level).isEmpty(),
                "The old T5 recipe bypassed the Titan material");
        var t5 = CraftingInput.of(3, 3, List.of(plate, pressure, refined, hull, orbital, cryogenicTank, energy, engine, energy));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, t5, level).isEmpty(),
                "The T5 must require the assembly bench");
        helper.assertTrue(RocketAssemblyRecipe.T5.requirement(6).is(refined.getItem()), "T5 must require the refined Titan compound");
        craft(helper, CraftingInput.of(3, 3, List.of(new ItemStack(AstralContent.NAV_DATA_TRITON.get()), paper, paper, paper, refined, paper, paper,
                new ItemStack(Items.COMPASS), paper)), AstralContent.TRITON_CHART.get());

        var registries = level.registryAccess();
        var titanType = ResourceKey.create(Registries.DIMENSION_TYPE, FlightSite.TITAN.dimension());
        helper.assertTrue(registries.lookupOrThrow(Registries.DIMENSION_TYPE).get(titanType).isPresent(),
                "The Titan dimension type did not load");
        var placedFeatures = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        for (String ore : List.of("europa_salt_ore", "titan_compound_ore", "triton_crystal_ore")) {
            var key = ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, ore));
            helper.assertTrue(placedFeatures.get(key).isPresent(), "Missing ore generation rule for " + ore);
        }
        helper.assertTrue(Machines.EUROPA_SALT_ORE.get().defaultBlockState().is(BlockTags.NEEDS_DIAMOND_TOOL),
                "Europa salt ore lacks the diamond tool requirement");
        helper.assertTrue(Machines.TITAN_COMPOUND_ORE.get().defaultBlockState().is(BlockTags.NEEDS_DIAMOND_TOOL),
                "Titan compound ore lacks the diamond tool requirement");
        helper.assertTrue(Machines.TRITON_CRYSTAL_ORE.get().defaultBlockState()
                        .is(net.neoforged.neoforge.common.Tags.Blocks.NEEDS_NETHERITE_TOOL),
                "Triton crystal ore lacks the netherite tool requirement");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input, Item expected) {
        var level = helper.getLevel();
        var output = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow(() -> helper.assertionException("Missing crafting recipe for " + expected))
                .value().assemble(input);
        helper.assertTrue(output.is(expected), "Wrong crafting output for " + expected);
        return output;
    }
}
