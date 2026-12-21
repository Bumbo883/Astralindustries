package dev.astralindustries.compat.jei;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.RocketAssemblyRecipe;
import dev.astralindustries.registry.Machines;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;


@JeiPlugin
public final class RocketAssemblyJeiPlugin implements IModPlugin {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_assembly");
    private static final IRecipeType<RocketAssemblyRecipe> TYPE = IRecipeType.create(ID, RocketAssemblyRecipe.class);

    @Override public Identifier getPluginUid() { return ID; }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Category(gui.createDrawableItemLike(Machines.ROCKET_ASSEMBLY_BENCH.get())));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, List.of(RocketAssemblyRecipe.values()));
        registration.addIngredientInfo(AstralContent.LUNAR_SURVEY_DATA.get(),
                Component.translatable("jei.astral_industries.lunar_survey_data"));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(TYPE, Machines.ROCKET_ASSEMBLY_BENCH.get());
    }

    private record Category(IDrawable icon) implements IRecipeCategory<RocketAssemblyRecipe> {
        @Override public IRecipeType<RocketAssemblyRecipe> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Machines.ROCKET_ASSEMBLY_BENCH.get().getName(); }
        @Override public int getWidth() { return 145; }
        @Override public int getHeight() { return 97; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public Identifier getIdentifier(RocketAssemblyRecipe recipe) {
            return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, recipe.id());
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder layout, RocketAssemblyRecipe recipe, IFocusGroup focuses) {
            for (int slot = 0; slot < RocketAssemblyRecipe.INPUT_COUNT; slot++) {
                var component = recipe.requirement(slot);
                if (component.isEmpty()) continue;
                int column = slot / RocketAssemblyRecipe.INPUT_ROWS;
                int row = slot % RocketAssemblyRecipe.INPUT_ROWS;
                layout.addInputSlot(18 + 34 * column, 20 + 19 * row)
                        .setStandardSlotBackground().add(component);
            }
            layout.addOutputSlot(117, 48).setOutputSlotBackground().add(recipe.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras, RocketAssemblyRecipe recipe, IFocusGroup focuses) {
            extras.addText(Component.translatable("screen.astral_industries.assembly.required", recipe.benchLevel()),
                    133, 12).setPosition(6, 3);
            extras.addRecipeArrowWidget().setPosition(87, 47);
        }
    }
}
