package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.*;
import dev.astralindustries.rocket.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class CriticalMaintenanceGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->{
  r.register(id("rocket_hopper_protection"),(Consumer<GameTestHelper>)CriticalMaintenanceGameTest::hopper);
  r.register(id("battery_item_charge"),(Consumer<GameTestHelper>)CriticalMaintenanceGameTest::battery);
  r.register(id("habitat_floor_ceiling"),(Consumer<GameTestHelper>)CriticalMaintenanceGameTest::habitat);
 });}
 static Identifier id(String s){return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,s);}
 static void hopper(GameTestHelper h){
  var l=h.getLevel();var box=new SimpleContainer(5);var who=java.util.UUID.randomUUID();
  var items=new Item[]{AstralContent.MODULAR_ROCKET.get(),AstralContent.ROCKET_TIER_2.get(),AstralContent.ROCKET_TIER_3.get(),AstralContent.ROCKET_TIER_4.get(),AstralContent.ROCKET_TIER_5.get(),AstralContent.INTERSTELLAR_ROCKET.get(),AstralContent.CARGO_ROCKET.get(),AstralContent.DEEP_SPACE_CARGO_ROCKET.get(),AstralContent.INTERSTELLAR_CARGO_ROCKET.get()};
  for(var item:items){var rocket=Machines.BOARDABLE_ROCKET.get().create(l,EntitySpawnReason.COMMAND);var s=new ItemStack(item);RocketItem.setFuelLevel(s,8);RocketItem.setCryogenicFuel(s,8);int initialFuel=RocketItem.fuelLevel(s),initialCryo=RocketItem.cryogenicFuel(s);rocket.setItem(s);rocket.setTarget(who);h.assertFalse(HopperBlockEntity.addItem(box,rocket),"deployed rocket was collected");h.assertFalse(rocket.isRemoved(),"deployed rocket discarded");h.assertTrue(rocket.getItem().is(item),"item changed");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),initialFuel,"fuel changed");h.assertValueEqual(RocketItem.cryogenicFuel(rocket.getItem()),initialCryo,"cryo fuel changed");h.assertValueEqual(rocket.getTarget(),who,"owner changed");}
  h.assertTrue(box.isEmpty(),"hopper acquired deployed rocket");
  var loose=new ItemEntity(l,0,0,0,new ItemStack(AstralContent.CARGO_ROCKET.get()));h.assertTrue(HopperBlockEntity.addItem(box,loose),"loose rocket item must remain collectable");h.assertTrue(loose.isRemoved(),"loose item not consumed");
  var ordinary=new ItemEntity(l,0,0,0,new ItemStack(Items.COBBLESTONE));h.assertTrue(HopperBlockEntity.addItem(box,ordinary),"ordinary item no longer collectable");h.assertTrue(ordinary.isRemoved(),"ordinary item not consumed");
  h.succeed();
 }
 static void battery(GameTestHelper h){
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  for(var b:new Block[]{Machines.BATTERY.get(),Machines.DARK_ENERGY_BATTERY.get()}){
   var a=new MachineEntity(p,b.defaultBlockState());var cap=a.energy().getCapacityAsInt();var energy=(net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler)a.energy();
   for(int charge:new int[]{0,12345,cap}){energy.set(charge);var s=new ItemStack(b);var components=a.collectComponents();if(charge>0)s.set(Machines.BATTERY_ENERGY.get(),components.get(Machines.BATTERY_ENERGY.get()));else h.assertTrue(components.get(Machines.BATTERY_ENERGY.get())==null,"empty battery carries charge");var restored=new MachineEntity(p,b.defaultBlockState());restored.applyComponentsFromItemStack(s);h.assertValueEqual(restored.energy().getAmountAsInt(),charge,"battery charge roundtrip");}
   var forged=new ItemStack(b);forged.set(Machines.BATTERY_ENERGY.get(),Integer.MAX_VALUE);var clamped=new MachineEntity(p,b.defaultBlockState());clamped.applyComponentsFromItemStack(forged);h.assertValueEqual(clamped.energy().getAmountAsInt(),cap,"capacity clamp");
   forged.set(Machines.BATTERY_ENERGY.get(),-100);clamped.applyComponentsFromItemStack(forged);h.assertValueEqual(clamped.energy().getAmountAsInt(),0,"negative clamp");
  }
  h.succeed();
 }
 static void habitat(GameTestHelper h){
  var l=h.getLevel();var c=h.absolutePos(new BlockPos(3,3,3));
  for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<=4;y++){var q=c.offset(x,y,z);l.setBlockAndUpdate(q,(Math.abs(x)==2||Math.abs(z)==2||y==0||y==4?Blocks.STONE:Blocks.AIR).defaultBlockState());}
  l.setBlockAndUpdate(c.below(),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(c.above(5),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(c,Machines.PRESSURE_CONTROLLER.get().defaultBlockState());
  var floor=HabitatPressure.scan(l,c);h.assertTrue(floor.sealed(),"floor-mounted controller rejected");h.assertValueEqual(floor.airCells().size(),27,"floor room air cells");
  l.setBlockAndUpdate(c,Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(c.above(4),Machines.PRESSURE_CONTROLLER.get().defaultBlockState());var ceil=HabitatPressure.scan(l,c.above(4));h.assertTrue(ceil.sealed(),"ceiling mounted controller rejected");h.assertValueEqual(ceil.airCells().size(),27,"ceiling room air cells");
  l.setBlockAndUpdate(c.offset(2,2,0),Blocks.AIR.defaultBlockState());h.assertFalse(HabitatPressure.scan(l,c.above(4)).sealed(),"wall leak accepted");
  l.setBlockAndUpdate(c.offset(2,2,0),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(c.offset(1,1,0),Blocks.WATER.defaultBlockState());h.assertFalse(HabitatPressure.scan(l,c.above(4)).sealed(),"flooded chamber accepted");
  h.succeed();
 }
}
