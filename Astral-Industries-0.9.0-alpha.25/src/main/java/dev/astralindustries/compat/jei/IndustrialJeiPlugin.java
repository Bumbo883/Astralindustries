package dev.astralindustries.compat.jei;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.AlloyRecipe;
import dev.astralindustries.industrial.AntimatterSynthesisRecipe;
import dev.astralindustries.industrial.DarkEnergyExtractionRecipe;
import dev.astralindustries.industrial.PressRecipe;
import dev.astralindustries.industrial.OxygenRecipe;
import dev.astralindustries.industrial.OrbitalRefiningRecipe;
import dev.astralindustries.industrial.OilRefiningRecipe;
import java.util.List;
import java.util.function.Function;
import dev.astralindustries.registry.Machines;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class IndustrialJeiPlugin implements IModPlugin {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "pressing");
    private IRecipeType<RecipeHolder<PressRecipe>> type;
    private IRecipeType<RecipeHolder<AlloyRecipe>> alloyType;
    private IRecipeType<RecipeHolder<OxygenRecipe>> oxygenType;
    private IRecipeType<RecipeHolder<OrbitalRefiningRecipe>> orbitalType;

    private IRecipeType<RecipeHolder<OilRefiningRecipe>> oilType;
    private IRecipeType<RecipeHolder<AntimatterSynthesisRecipe>> synthesisType;
    private IRecipeType<RecipeHolder<DarkEnergyExtractionRecipe>> darkEnergyType;

    @Override public Identifier getPluginUid() { return ID; }
    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.industrial.VaultSecurity.creativeBlocks().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,java.util.List.of(new net.minecraft.world.item.ItemStack(dev.astralindustries.proxima.ProximaDecor.CORE.get())));
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.moon.LunarDecor.collectible().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.mars.MarsDecor.collectible().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.europa.EuropaDecor.collectible().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.industrial.TitanDecor.collectible().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
        runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,dev.astralindustries.industrial.TritonDecor.collectible().stream().map(b->new net.minecraft.world.item.ItemStack(b.get())).toList());
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        type = IRecipeType.create(PressRecipe.TYPE.get());
        alloyType = IRecipeType.create(AlloyRecipe.TYPE.get());
        oxygenType = IRecipeType.create(OxygenRecipe.TYPE.get());
        orbitalType = IRecipeType.create(OrbitalRefiningRecipe.TYPE.get());
        oilType = IRecipeType.create(OilRefiningRecipe.TYPE.get());
        synthesisType = IRecipeType.create(AntimatterSynthesisRecipe.TYPE.get());
        darkEnergyType = IRecipeType.create(DarkEnergyExtractionRecipe.TYPE.get());
        registration.addRecipeCategories(
                new Category<>(type, Machines.PRESS.get().getName(), gui.createDrawableItemLike(Machines.PRESS.get()),
                        recipe -> List.of(recipe.input()), PressRecipe::result),
                new Category<>(alloyType, Machines.ALLOY_SMELTER.get().getName(),
                        gui.createDrawableItemLike(Machines.ALLOY_SMELTER.get()), AlloyRecipe::ingredients, AlloyRecipe::result),
                new Category<>(oxygenType, Machines.OXYGENATOR.get().getName(),
                        gui.createDrawableItemLike(Machines.OXYGENATOR.get()), recipe -> List.of(recipe.input()), OxygenRecipe::result),
                new Category<>(orbitalType, Machines.ORBITAL_REFINER.get().getName(),
                        gui.createDrawableItemLike(Machines.ORBITAL_REFINER.get()), recipe -> List.of(recipe.input()),
                        OrbitalRefiningRecipe::result),
                new Category<>(oilType, Machines.OIL_REFINERY.get().getName(),
                        gui.createDrawableItemLike(Machines.OIL_REFINERY.get()), recipe -> List.of(recipe.input()),
                        OilRefiningRecipe::result),
                new Category<>(synthesisType, Machines.ANTIMATTER_SYNTHESIZER.get().getName(),
                        gui.createDrawableItemLike(Machines.ANTIMATTER_SYNTHESIZER.get()),
                        AntimatterSynthesisRecipe::ingredients, AntimatterSynthesisRecipe::result),
                new Category<>(darkEnergyType, Machines.DARK_ENERGY_RECEIVER.get().getName(),
                        gui.createDrawableItemLike(Machines.DARK_ENERGY_RECEIVER.get()),
                        recipe -> List.of(recipe.input()), DarkEnergyExtractionRecipe::result));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(type, SyncedIndustrialRecipes.pressing());
        registration.addRecipes(alloyType, SyncedIndustrialRecipes.alloying());
        registration.addRecipes(oxygenType, SyncedIndustrialRecipes.oxygenating());
        registration.addRecipes(orbitalType, SyncedIndustrialRecipes.orbitalRefining());
        registration.addRecipes(oilType, SyncedIndustrialRecipes.oilRefining());
        registration.addRecipes(synthesisType, SyncedIndustrialRecipes.antimatterSynthesis());
        registration.addRecipes(darkEnergyType, SyncedIndustrialRecipes.darkEnergyExtraction());
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(type, Machines.PRESS.get());
        registration.addCraftingStation(alloyType, Machines.ALLOY_SMELTER.get());
        registration.addCraftingStation(oxygenType, Machines.OXYGENATOR.get());
        registration.addCraftingStation(orbitalType, Machines.ORBITAL_REFINER.get());
        registration.addCraftingStation(oilType, Machines.OIL_REFINERY.get());
        registration.addCraftingStation(synthesisType, Machines.ANTIMATTER_SYNTHESIZER.get());
        registration.addCraftingStation(darkEnergyType, Machines.DARK_ENERGY_RECEIVER.get());
    }

    private record Category<T extends Recipe<?>>(IRecipeType<RecipeHolder<T>> type, Component title, IDrawable icon,
                                                  Function<T, ? extends Iterable<Ingredient>> inputs,
                                                  Function<T, ItemStackTemplate> result)
            implements IRecipeCategory<RecipeHolder<T>> {
        @Override public IRecipeType<RecipeHolder<T>> getRecipeType() { return type; }
        @Override public Component getTitle() { return title; }
        @Override public int getWidth() { return 112; }
        @Override public int getHeight() { return 28; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public Identifier getIdentifier(RecipeHolder<T> recipe) {
            return recipe.id().identifier();
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<T> recipe, IFocusGroup focuses) {
            int x = 8;
            for (Ingredient ingredient : inputs.apply(recipe.value())) {
                layout.addInputSlot(x, 6).setStandardSlotBackground().add(ingredient);
                x += 22;
            }
            layout.addOutputSlot(88, 6).setOutputSlotBackground().add(result.apply(recipe.value()));
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeHolder<T> recipe, IFocusGroup focuses) {
            extras.addRecipeArrowWidget().setPosition(54, 5);
        }
    }
}

