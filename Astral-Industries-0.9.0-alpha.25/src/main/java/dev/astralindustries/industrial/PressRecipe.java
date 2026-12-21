package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PressRecipe extends SingleItemRecipe {
    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralIndustries.MOD_ID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<PressRecipe>> TYPE = TYPES.register("pressing",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "pressing")));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PressRecipe>> SERIALIZER =
            SERIALIZERS.register("pressing", () -> new RecipeSerializer<>(
                    simpleMapCodec(PressRecipe::new), simpleStreamCodec(PressRecipe::new)));

    public PressRecipe(CommonInfo info, Ingredient ingredient, ItemStackTemplate result) {
        super(info, ingredient, result);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener(PressRecipe::syncRecipes);
    }

    private static void syncRecipes(OnDatapackSyncEvent event) {
        event.sendRecipes(TYPE.get());
    }

    @Override public RecipeType<PressRecipe> getType() { return TYPE.get(); }
    @Override public ItemStackTemplate result() { return super.result(); }
    @Override public RecipeSerializer<PressRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public String group() { return ""; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.STONECUTTER; }
    @Override public List<RecipeDisplay> display() { return List.of(); }
}
