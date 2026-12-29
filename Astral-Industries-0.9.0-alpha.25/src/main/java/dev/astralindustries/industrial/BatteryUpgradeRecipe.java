package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Standard shaped battery upgrade with one spent input; per-item energy survives the craft. */
public final class BatteryUpgradeRecipe extends ShapedRecipe {
 private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,AstralIndustries.MOD_ID);
 private final ItemStackTemplate template;
 private static final MapCodec<BatteryUpgradeRecipe> OWN_CODEC=RecordCodecBuilder.mapCodec(i->i.group(
  Recipe.CommonInfo.MAP_CODEC.forGetter(r->r.commonInfo),
  CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r->r.bookInfo),
  ShapedRecipePattern.MAP_CODEC.forGetter(r->r.pattern),
  ItemStackTemplate.CODEC.fieldOf("result").forGetter(r->r.template)
 ).apply(i,BatteryUpgradeRecipe::new));
 private static final StreamCodec<RegistryFriendlyByteBuf,BatteryUpgradeRecipe> OWN_STREAM=StreamCodec.composite(
  Recipe.CommonInfo.STREAM_CODEC,r->r.commonInfo,CraftingRecipe.CraftingBookInfo.STREAM_CODEC,r->r.bookInfo,
  ShapedRecipePattern.STREAM_CODEC,r->r.pattern,ItemStackTemplate.STREAM_CODEC,r->r.template,BatteryUpgradeRecipe::new);
 private static final MapCodec<ShapedRecipe> CODEC=OWN_CODEC.xmap(r->r,r->(BatteryUpgradeRecipe)r);
 private static final StreamCodec<RegistryFriendlyByteBuf,ShapedRecipe> STREAM=OWN_STREAM.map(r->r,r->(BatteryUpgradeRecipe)r);
 private static final DeferredHolder<RecipeSerializer<?>,RecipeSerializer<ShapedRecipe>> SERIALIZER=SERIALIZERS.register("battery_upgrade",()->new RecipeSerializer<>(CODEC,STREAM));
 private BatteryUpgradeRecipe(Recipe.CommonInfo common,CraftingRecipe.CraftingBookInfo book,ShapedRecipePattern pattern,ItemStackTemplate template){
  super(common,book,pattern,template);this.template=template;
 }
 public static void register(IEventBus bus){SERIALIZERS.register(bus);}
 @Override public RecipeSerializer<ShapedRecipe> getSerializer(){return SERIALIZER.get();}
 @Override public ItemStack assemble(CraftingInput input){
  var result=super.assemble(input);
  if(!result.is(Machines.DARK_ENERGY_BATTERY.get().asItem())||result.getCount()!=1)return result;
  ItemStack battery=ItemStack.EMPTY;int slots=0;
  for(var stack:input.items())if(stack.is(Machines.BATTERY.get().asItem())){battery=stack;slots++;}
  if(slots!=1)return result;
  Integer value=battery.get(Machines.BATTERY_ENERGY.get());
  int charge=value==null?0:Math.clamp(value,0,Math.min(IndustrialConfig.BATTERY_CAPACITY.get(),IndustrialConfig.DARK_ENERGY_BATTERY_CAPACITY.get()));
  if(charge>0)result.set(Machines.BATTERY_ENERGY.get(),charge);
  else result.remove(Machines.BATTERY_ENERGY.get());
  return result;
 }
}