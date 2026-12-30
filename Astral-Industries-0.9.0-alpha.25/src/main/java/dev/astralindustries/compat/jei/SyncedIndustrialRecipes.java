package dev.astralindustries.compat.jei;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.AlloyRecipe;
import dev.astralindustries.industrial.ForgingRecipe;
import dev.astralindustries.industrial.AntimatterSynthesisRecipe;
import dev.astralindustries.industrial.DarkEnergyExtractionRecipe;
import dev.astralindustries.industrial.PressRecipe;
import dev.astralindustries.industrial.OxygenRecipe;
import dev.astralindustries.industrial.OrbitalRefiningRecipe;
import dev.astralindustries.industrial.OilRefiningRecipe;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
final class SyncedIndustrialRecipes {
    private static List<RecipeHolder<PressRecipe>> recipes = List.of();

    private static List<RecipeHolder<AlloyRecipe>> alloys = List.of();
    private static List<RecipeHolder<ForgingRecipe>> forging = List.of();
    private static List<RecipeHolder<OxygenRecipe>> oxygen = List.of();
    private static List<RecipeHolder<OrbitalRefiningRecipe>> orbital = List.of();

    private static List<RecipeHolder<OilRefiningRecipe>> oil = List.of();
    private static List<RecipeHolder<AntimatterSynthesisRecipe>> synthesis = List.of();

    private static List<RecipeHolder<DarkEnergyExtractionRecipe>> darkEnergy = List.of();

    static List<RecipeHolder<DarkEnergyExtractionRecipe>> darkEnergyExtraction() { return darkEnergy; }
    static List<RecipeHolder<AntimatterSynthesisRecipe>> antimatterSynthesis() { return synthesis; }
    static List<RecipeHolder<OilRefiningRecipe>> oilRefining() { return oil; }
    static List<RecipeHolder<AlloyRecipe>> alloying() { return alloys; }
    static List<RecipeHolder<ForgingRecipe>> forging() { return forging; }

    static List<RecipeHolder<PressRecipe>> pressing() { return recipes; }
    static List<RecipeHolder<OxygenRecipe>> oxygenating() { return oxygen; }
    static List<RecipeHolder<OrbitalRefiningRecipe>> orbitalRefining() { return orbital; }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        if (event.getRecipeTypes().contains(AlloyRecipe.TYPE.get())) {
            alloys = List.copyOf(event.getRecipeMap().byType(AlloyRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(ForgingRecipe.TYPE.get())) {
            forging = List.copyOf(event.getRecipeMap().byType(ForgingRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(PressRecipe.TYPE.get())) {
            recipes = List.copyOf(event.getRecipeMap().byType(PressRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(OxygenRecipe.TYPE.get())) {
            oxygen = List.copyOf(event.getRecipeMap().byType(OxygenRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(OilRefiningRecipe.TYPE.get())) {
            oil = List.copyOf(event.getRecipeMap().byType(OilRefiningRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(AntimatterSynthesisRecipe.TYPE.get())) {
            synthesis = List.copyOf(event.getRecipeMap().byType(AntimatterSynthesisRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(DarkEnergyExtractionRecipe.TYPE.get())) {
            darkEnergy = List.copyOf(event.getRecipeMap().byType(DarkEnergyExtractionRecipe.TYPE.get()));
        }
        if (event.getRecipeTypes().contains(OrbitalRefiningRecipe.TYPE.get())) {
            orbital = List.copyOf(event.getRecipeMap().byType(OrbitalRefiningRecipe.TYPE.get()));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        recipes = List.of();
        alloys = List.of();
        forging = List.of();
        oxygen = List.of();
        orbital = List.of();
        oil = List.of();
        synthesis = List.of();
        darkEnergy = List.of();
    }
}
