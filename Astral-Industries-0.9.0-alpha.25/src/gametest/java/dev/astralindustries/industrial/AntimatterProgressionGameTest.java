package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class AntimatterProgressionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "antimatter_progression"),
                (Consumer<GameTestHelper>) AntimatterProgressionGameTest::checkProgression));
    }

    private static void checkProgression(GameTestHelper helper) {
        var level = helper.getLevel();
        var crystal = new ItemStack(AstralContent.TRITON_CRYSTAL.get());
        var capsule = new ItemStack(AstralContent.CONTAINMENT_CAPSULE.get());
        var input = CraftingInput.of(2, 1, List.of(crystal, capsule));
        var recipe = level.recipeAccess().getRecipeFor(AntimatterSynthesisRecipe.TYPE.get(), input, level)
                .orElseThrow(() -> helper.assertionException("Missing synthesis recipe"));
        var filled = recipe.value().assemble(input);
        helper.assertTrue(filled.is(AstralContent.ANTIMATTER_CAPSULE.get()) && filled.getCount() == 1, "Expected one filled capsule");
        var reversed = CraftingInput.of(2, 1, List.of(capsule, crystal));
        helper.assertTrue(level.recipeAccess().getRecipeFor(AntimatterSynthesisRecipe.TYPE.get(), reversed, level).isEmpty(),
                "Reversed slots must not synthesize");

        var board = new ItemStack(AstralContent.ADVANCED_CIRCUIT.get());
        var refined = new ItemStack(AstralContent.REFINED_MARTIAN_CRYSTAL.get());
        var plate = new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());
        var navigation = new ItemStack(AstralContent.ORBITAL_NAVIGATION_CORE.get());
        var coreInput = CraftingInput.of(3, 3, List.of(crystal, board, crystal, refined, filled, refined, plate, navigation, plate));
        var core = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, coreInput, level)
                .orElseThrow(() -> helper.assertionException("Missing propulsion core recipe")).value().assemble(coreInput);
        helper.assertTrue(core.is(AstralContent.ADVANCED_PROPULSION_CORE.get()), "Incorrect propulsion core");
        var aero = new ItemStack(AstralContent.AEROSPACE_PLATE.get());
        var suitInput = CraftingInput.of(3, 3, List.of(aero, ItemStack.EMPTY, aero, plate,
                new ItemStack(AstralContent.CARBON_FIBER.get()), plate, aero,
                new ItemStack(AstralContent.REFINED_TITAN_COMPOUND.get()), aero));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, suitInput, level)
                .map(suit -> suit.value().assemble(suitInput).is(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get()))
                .orElse(false), "The Proxima b suit must be obtainable before the first interstellar flight");
        var bypass = CraftingInput.of(3, 3, List.of(crystal, board, crystal, refined, capsule, refined, plate, navigation, plate));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, bypass, level).isEmpty(),
                "An empty capsule bypasses synthesis");

        var position = new BlockPos(0, 5, 0);
        helper.setBlock(position, Machines.ANTIMATTER_SYNTHESIZER.get());
        var machine = (MachineEntity) level.getBlockEntity(helper.absolutePos(position));
        var inv = machine.inventory();
        helper.assertTrue(inv.canPlaceItemThroughFace(0, crystal, Direction.UP), "Top must accept the crystal");
        helper.assertTrue(inv.canPlaceItemThroughFace(1, capsule, Direction.NORTH), "Side must accept the empty capsule");
        helper.assertFalse(inv.canPlaceItem(0, new ItemStack(Items.DIAMOND)), "Unrelated item entered the crystal slot");
        helper.assertFalse(inv.canPlaceItem(1, filled), "Recipe accepted a filled capsule as input");
        helper.assertTrue(inv.canTakeItemThroughFace(2, filled, Direction.DOWN), "Bottom must extract the output");
        inv.setItem(0, crystal.copy());
        inv.setItem(1, capsule.copy());
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(machine.energy().insert(600, tx), 600, "Energy input");
            tx.commit();
        }

        helper.runAfterDelay(3, () -> {
            helper.assertValueEqual(machine.synthesisLink(), MachineEntity.SynthesisLink.STATION_REQUIRED, "Overworld link rejection");
            helper.assertValueEqual(machine.stored(), 600, "Inactive station gate consumed FE");
            helper.assertTrue(inv.getItem(2).isEmpty() && inv.getItem(0).getCount() == 1 && inv.getItem(1).getCount() == 1,
                    "Inactive station gate consumed or generated items");

            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            machine.saveAdditional(saved);
            var restored = new MachineEntity(helper.absolutePos(position), machine.getBlockState());
            restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
            helper.assertValueEqual(restored.stored(), 600, "Saved synthesizer energy");
            helper.assertTrue(restored.inventory().getItem(0).is(crystal.getItem())
                    && restored.inventory().getItem(1).is(capsule.getItem()), "Saved synthesizer inputs");
            helper.succeed();
        });
    }
}
