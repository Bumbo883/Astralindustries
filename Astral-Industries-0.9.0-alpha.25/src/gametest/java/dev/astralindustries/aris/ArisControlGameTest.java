package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import java.util.function.Consumer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisControlGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_control_modules"),(Consumer<GameTestHelper>)ArisControlGameTest::test));}
 static int find(ArisControlMenu m,net.minecraft.world.item.Item item){for(int i=2;i<m.slots.size();i++)if(m.slots.get(i).getItem().is(item))return i;throw new IllegalStateException("missing inventory item");}
 static void test(GameTestHelper h){
  var l=h.getLevel();var q=h.absolutePos(BlockPos.ZERO);
  l.setBlockAndUpdate(q,ArisContent.CONTROL.get().defaultBlockState());var a=(ArisControlEntity)l.getBlockEntity(q);
  var p=h.makeMockServerPlayerInLevel();var other=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atCenterOf(q.south()));other.setPos(Vec3.atCenterOf(q.west()));
  var r=ArisRegistry.get(l);h.assertFalse(a.access(p),"unregistered player acquired station");
  var id=UUID.randomUUID();h.assertTrue(r.claim(p.getUUID(),id),"unit claim");h.assertTrue(r.claim(other.getUUID(),UUID.randomUUID()),"other unit claim");
  h.assertTrue(a.access(p),"owner rejected");h.assertFalse(a.access(other),"foreign owner opened station");
  var menu=new ArisControlMenu(0,p.getInventory(),a);h.assertTrue(menu.stillValid(p),"menu invalid");
  var fuel=new ItemStack(ArisContent.FUEL_MODULE.get());fuel.set(DataComponents.CUSTOM_NAME,Component.literal("QA component preservation"));
  var flight=new ItemStack(ArisContent.FLIGHT_MODULE.get());
  h.assertTrue(p.getInventory().add(fuel.copy()),"fuel fixture");h.assertTrue(p.getInventory().add(flight.copy()),"flight fixture");h.assertTrue(p.getInventory().add(new ItemStack(Items.STICK)),"stick fixture");
  h.assertFalse(menu.slots.get(0).mayPlace(flight),"flight in fuel slot");h.assertFalse(menu.slots.get(1).mayPlace(fuel),"fuel in flight slot");h.assertFalse(menu.slots.get(0).mayPickup(other),"foreign pickup");
  h.assertTrue(menu.quickMoveStack(p,find(menu,Items.STICK)).isEmpty(),"ordinary item installed");
  h.assertFalse(menu.quickMoveStack(p,find(menu,ArisContent.FUEL_MODULE.get())).isEmpty(),"fuel install");
  h.assertFalse(menu.quickMoveStack(p,find(menu,ArisContent.FLIGHT_MODULE.get())).isEmpty(),"flight install");
  h.assertTrue(r.record(p.getUUID()).fuelModule().is(ArisContent.FUEL_MODULE.get())&&r.record(p.getUUID()).flightModule().is(ArisContent.FLIGHT_MODULE.get()),"registry not updated");
  h.assertValueEqual(r.record(p.getUUID()).fuelModule().get(DataComponents.CUSTOM_NAME),fuel.get(DataComponents.CUSTOM_NAME),"components lost");
  h.assertTrue(p.getInventory().add(new ItemStack(ArisContent.FUEL_MODULE.get())),"duplicate fixture");h.assertTrue(menu.quickMoveStack(p,find(menu,ArisContent.FUEL_MODULE.get())).isEmpty(),"second fuel installed");
  l.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());h.assertFalse(menu.stillValid(p),"broken station menu valid");h.assertTrue(r.record(p.getUUID()).fuelModule().is(ArisContent.FUEL_MODULE.get()),"station break lost module");
  var otherPos=q.east(2);l.setBlockAndUpdate(otherPos,ArisContent.CONTROL.get().defaultBlockState());var b=(ArisControlEntity)l.getBlockEntity(otherPos);p.setPos(Vec3.atCenterOf(otherPos.south()));h.assertTrue(b.access(p),"second station blocked");
  var m2=new ArisControlMenu(1,p.getInventory(),b);h.assertValueEqual(m2.slots.get(0).getItem().get(DataComponents.CUSTOM_NAME),fuel.get(DataComponents.CUSTOM_NAME),"other station missing components");
  var old=r.record(p.getUUID());var replacement=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);replacement.bindPrototype(p.getUUID());replacement.restoreState(20000,15);
  h.assertTrue(r.replace(p.getUUID(),old,replacement,0),"logical recovery transition");h.assertValueEqual(r.record(p.getUUID()).logical(),id,"logical identity lost");
  h.assertTrue(r.record(p.getUUID()).fuelModule().is(ArisContent.FUEL_MODULE.get())&&r.record(p.getUUID()).flightModule().is(ArisContent.FLIGHT_MODULE.get()),"recovery lost modules");
  h.assertFalse(m2.quickMoveStack(p,0).isEmpty(),"withdraw module");h.assertTrue(r.record(p.getUUID()).fuelModule().isEmpty(),"withdraw not persisted");h.assertTrue(r.record(p.getUUID()).flightModule().is(ArisContent.FLIGHT_MODULE.get()),"other module lost");h.succeed();
 }
}
