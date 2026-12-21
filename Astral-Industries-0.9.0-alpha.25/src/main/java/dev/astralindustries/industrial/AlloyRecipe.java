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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public record AlloyRecipe(List<Ingredient> ingredients, ItemStackTemplate result) implements Recipe<AlloyRecipe.Input> {
    public static final int WORK_TICKS = 160;
    public static final int FE_PER_TICK = 40;

    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralIndustries.MOD_ID);
    private static final MapCodec<AlloyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf(2, 2).fieldOf("ingredients").forGetter(AlloyRecipe::ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(AlloyRecipe::result)
    ).apply(instance, AlloyRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(2)), AlloyRecipe::ingredients,
            ItemStackTemplate.STREAM_CODEC, AlloyRecipe::result,
            AlloyRecipe::new
    );

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlloyRecipe>> TYPE = TYPES.register("alloying",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "alloying")));
    private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AlloyRecipe>> SERIALIZER =
            SERIALIZERS.register("alloying", () -> new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC));

    public AlloyRecipe {
        ingredients = List.copyOf(ingredients);
        if (ingredients.size() != 2) throw new IllegalArgumentException("Alloy recipes require two ingredients");
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(TYPE.get()));
    }

    @Override public boolean matches(Input input, Level level) {
        return ingredients.get(0).test(input.first()) && ingredients.get(1).test(input.second());
    }

    @Override public ItemStack assemble(Input input) { return result.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeType<AlloyRecipe> getType() { return TYPE.get(); }
    @Override public RecipeSerializer<AlloyRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.STONECUTTER; }

    public record Input(ItemStack first, ItemStack second) implements RecipeInput {
        @Override public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> first;
                case 1 -> second;
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override public int size() { return 2; }
    }
}
