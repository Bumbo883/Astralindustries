package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.*;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class BatteryUpgradeGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"battery_upgrade_charge"),(Consumer<GameTestHelper>)BatteryUpgradeGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var mgr=l.getServer().getRecipeManager();int max=Math.min(IndustrialConfig.BATTERY_CAPACITY.get(),IndustrialConfig.DARK_ENERGY_BATTERY_CAPACITY.get());
  for(int charge:new int[]{0,12345,Math.min(max,200000),Integer.MAX_VALUE}){
   var battery=new ItemStack(Machines.BATTERY.get().asItem());if(charge>0)battery.set(Machines.BATTERY_ENERGY.get(),charge);battery.setCount(2);
   var plate=new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());var cell=new ItemStack(AstralContent.DARK_ENERGY_CELL.get());
   var input=CraftingInput.of(3,3,List.of(plate.copy(),cell.copy(),plate.copy(),cell.copy(),battery,cell.copy(),plate.copy(),cell.copy(),plate.copy()));
   var recipe=mgr.getRecipeFor(RecipeType.CRAFTING,input,l).orElseThrow();
   h.assertValueEqual(recipe.id().identifier(),Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"dark_energy_battery"),"expected recipe");
   var out=recipe.value().assemble(input);h.assertTrue(out.is(Machines.DARK_ENERGY_BATTERY.get().asItem()),"dark battery output");h.assertValueEqual(out.getCount(),1,"one input unit");h.assertValueEqual(out.getOrDefault(Machines.BATTERY_ENERGY.get(),0),Math.min(charge,max),"exact per unit charge");
   h.assertValueEqual(battery.getCount(),2,"assembly preview must not consume");h.assertValueEqual(battery.getOrDefault(Machines.BATTERY_ENERGY.get(),0),charge,"input unchanged");
   var second=recipe.value().assemble(input);h.assertTrue(ItemStack.isSameItemSameComponents(out,second),"same preview; no accumulation");
  }
  h.succeed();
 }
}