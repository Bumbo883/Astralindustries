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
import net.minecraft.world.item.crafting.CraftingInput;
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

public record AntimatterSynthesisRecipe(List<Ingredient> ingredients, ItemStackTemplate result) implements Recipe<CraftingInput> {
    public static final int WORK_TICKS = 600;
    public static final int FE_PER_TICK = 128;
    private static final String ID = "antimatter_synthesis";
    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralIndustries.MOD_ID);
    private static final MapCodec<AntimatterSynthesisRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf(2, 2).fieldOf("ingredients").forGetter(AntimatterSynthesisRecipe::ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(AntimatterSynthesisRecipe::result)
    ).apply(instance, AntimatterSynthesisRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, AntimatterSynthesisRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(2)), AntimatterSynthesisRecipe::ingredients,
            ItemStackTemplate.STREAM_CODEC, AntimatterSynthesisRecipe::result,
            AntimatterSynthesisRecipe::new
    );

    public static final DeferredHolder<RecipeType<?>, RecipeType<AntimatterSynthesisRecipe>> TYPE = TYPES.register(ID,
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, ID)));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AntimatterSynthesisRecipe>> SERIALIZER =
            SERIALIZERS.register(ID, () -> new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC));

    public AntimatterSynthesisRecipe {
        ingredients = List.copyOf(ingredients);
        if (ingredients.size() != 2) throw new IllegalArgumentException("Synthesis requires two ingredients");
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.get()));
    }

    @Override public boolean matches(CraftingInput input, Level level) {
        return input.width() == 2 && input.height() == 1
                && ingredients.get(0).test(input.getItem(0)) && ingredients.get(1).test(input.getItem(1));
    }

    @Override public ItemStack assemble(CraftingInput input) { return result.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeType<AntimatterSynthesisRecipe> getType() { return TYPE.get(); }
    @Override public RecipeSerializer<AntimatterSynthesisRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.STONECUTTER; }
}
