package dev.astralindustries.industrial;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Two-input forging recipes for the aerospace forge; separate from alloy recipes so the alloy smelter keeps its steel slot. */
public record ForgingRecipe(List<Ingredient> ingredients, ItemStackTemplate result) implements Recipe<AlloyRecipe.Input> {
    public static final int WORK_TICKS = 160;

    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralIndustries.MOD_ID);

    private static final MapCodec<ForgingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf(2, 2).fieldOf("ingredients").forGetter(ForgingRecipe::ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ForgingRecipe::result)
    ).apply(instance, ForgingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(2)), ForgingRecipe::ingredients,
            ItemStackTemplate.STREAM_CODEC, ForgingRecipe::result,
            ForgingRecipe::new
    );

    public static final DeferredHolder<RecipeType<?>, RecipeType<ForgingRecipe>> TYPE = TYPES.register("forging",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "forging")));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ForgingRecipe>> SERIALIZER =
            SERIALIZERS.register("forging", () -> new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC));

    public ForgingRecipe {
        ingredients = List.copyOf(ingredients);
        if (ingredients.size() != 2) throw new IllegalArgumentException("Forging recipes require two ingredients");
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.get()));
    }

    @Override public boolean matches(AlloyRecipe.Input input, Level level) {
        return ingredients.get(0).test(input.first()) && ingredients.get(1).test(input.second());
    }

    @Override public ItemStack assemble(AlloyRecipe.Input input) { return result.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeType<ForgingRecipe> getType() { return TYPE.get(); }
    @Override public RecipeSerializer<ForgingRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.STONECUTTER; }
}
