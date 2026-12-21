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

public final class OilRefiningRecipe extends SingleItemRecipe {
    public static final int WORK_TICKS = 100;
    public static final int FE_PER_TICK = 8;

    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralIndustries.MOD_ID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<OilRefiningRecipe>> TYPE = TYPES.register("oil_refining",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "oil_refining")));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OilRefiningRecipe>> SERIALIZER =
            SERIALIZERS.register("oil_refining", () -> new RecipeSerializer<>(
                    simpleMapCodec(OilRefiningRecipe::new), simpleStreamCodec(OilRefiningRecipe::new)));

    public OilRefiningRecipe(CommonInfo info, Ingredient ingredient, ItemStackTemplate result) {
        super(info, ingredient, result);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.get()));
    }

    @Override public RecipeType<OilRefiningRecipe> getType() { return TYPE.get(); }
    @Override public ItemStackTemplate result() { return super.result(); }
    @Override public RecipeSerializer<OilRefiningRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public String group() { return ""; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.STONECUTTER; }
    @Override public List<RecipeDisplay> display() { return List.of(); }
}
