package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.eventide.*;
import dev.astralindustries.registry.AstralContent;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisUpgradeGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_mk2_upgrade"),(Consumer<GameTestHelper>)ArisUpgradeGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var q=h.absolutePos(BlockPos.ZERO);l.setBlockAndUpdate(q,ArisContent.STATION.get().defaultBlockState());var a=(ArisAssemblyEntity)l.getBlockEntity(q);var p=h.makeMockServerPlayerInLevel();var foreign=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atBottomCenterOf(q.south().above()));foreign.setPos(Vec3.atBottomCenterOf(q.north().above()));var id=p.getUUID();var r=ArisRegistry.get(l);var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(id);ar.setPos(Vec3.atBottomCenterOf(q.above()));ar.setNoGravity(true);ar.setNoAi(true);h.assertTrue(r.claim(id,ar.getUUID()),"claim");h.assertTrue(l.addFreshEntity(ar),"spawn");ar.restoreState(43210,17);
  h.assertTrue(a.available(p),"station owner");var menu=new ArisUpgradeMenu(1,p.getInventory(),a);p.containerMenu=menu;h.assertValueEqual(a.upgradeStatus(p),ArisAssemblyEntity.U_MATERIAL,"no component");h.assertFalse(a.startUpgrade(foreign),"foreign upgrade");
  var cpos=q.east(2);l.setBlockAndUpdate(cpos,ArisContent.CONTROL.get().defaultBlockState());var c=(ArisControlEntity)l.getBlockEntity(cpos);h.assertTrue(c.access(p),"owner control");var control=new ArisControlMenu(2,p.getInventory(),c);h.assertFalse(control.slots.get(2).isActive(),"MKI third slot not locked");h.assertFalse(control.slots.get(2).mayPlace(new ItemStack(ArisContent.AGRICULTURE_MODULE.get())),"MKI accepted agriculture");
  r.modules(id).setItem(0,new ItemStack(ArisContent.FUEL_MODULE.get()));r.modules(id).setItem(1,new ItemStack(ArisContent.FLIGHT_MODULE.get()));
  // Explicit fixture of completed expedition; native QA obtains the item at the canonical research terminal.
  var data=EventideExpeditionData.get(l);for(int i=0;i<5;i++)data.record(id,i,data.nextSerial(id,i));data.restoreResearch(id);data.recordNeural(id,data.nextNeural(id));var old=EventideContent.neuralFragment(id,data.neuralSerial(id));data.recordNeural(id,data.nextNeural(id));h.assertFalse(data.validNeural(id,old),"obsolete serial still valid");
  a.upgradeInputs().setItem(0,EventideContent.neuralFragment(foreign.getUUID(),data.neuralSerial(id)));a.upgradeInputs().setItem(1,new ItemStack(AstralContent.AEROSPACE_PLATE.get(),4));a.upgradeInputs().setItem(2,new ItemStack(AstralContent.ADVANCED_CIRCUIT.get(),2));a.upgradeInputs().setItem(3,new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(),2));a.energy().set(200000);h.assertFalse(menu.clickMenuButton(p,0),"foreign fragment accepted");
  a.upgradeInputs().setItem(0,old);h.assertFalse(menu.clickMenuButton(p,0),"stale fragment accepted");a.upgradeInputs().setItem(0,EventideContent.neuralFragment(id,data.neuralSerial(id)));a.energy().set(199999);h.assertFalse(menu.clickMenuButton(p,0),"underpower accepted");a.energy().set(200000);
  ar.standby(false);h.assertFalse(menu.clickMenuButton(p,0),"active unit upgraded");ar.standby(true);h.assertTrue(menu.clickMenuButton(p,0),"valid upgrade start");h.assertTrue(menu.clickMenuButton(p,1),"cancel");h.assertValueEqual(a.energy().getAmountAsInt(),200000,"cancel FE");h.assertTrue(data.validNeural(id,a.upgradeInputs().getItem(0)),"cancel fragment");h.assertTrue(menu.clickMenuButton(p,0),"restart upgrade");
  var uuid=ar.getUUID();
  h.runAfterDelay(ArisAssemblyEntity.UPGRADE_TICKS+5,()->{var u=r.record(id);h.assertValueEqual(u.tier(),2,"logical tier");h.assertValueEqual(ar.tier(),2,"physical tier");h.assertValueEqual(u.logical(),uuid,"logical identity");h.assertValueEqual(u.physical(),uuid,"physical identity");h.assertValueEqual(ar.capacity(),150000,"capacity");h.assertValueEqual(ar.battery(),43210,"no free charge");h.assertValueEqual(ar.getHealth(),17f,"health");h.assertTrue(u.fuelModule().is(ArisContent.FUEL_MODULE.get())&&u.flightModule().is(ArisContent.FLIGHT_MODULE.get()),"installed modules");h.assertTrue(data.neuralUsed(id),"fragment consumed");h.assertTrue(a.upgradeInputs().isEmpty(),"materials consumed");h.assertValueEqual(a.energy().getAmountAsInt(),0,"exact FE");h.assertFalse(a.startUpgrade(p),"repeat upgrade");
   h.assertTrue(control.slots.get(2).isActive(),"MKII third slot hidden");h.assertTrue(control.slots.get(2).mayPlace(new ItemStack(ArisContent.AGRICULTURE_MODULE.get())),"MKII agriculture slot");control.slots.get(2).setByPlayer(new ItemStack(ArisContent.AGRICULTURE_MODULE.get()));h.assertTrue(r.record(id).agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get()),"agri stored");
   h.assertValueEqual(ArisModuleTasks.optimizedCost(20,1),14,"MKI 30 percent");h.assertValueEqual(ArisModuleTasks.optimizedCost(20,2),13,"MKII 35 percent");h.assertValueEqual(ar.acceptCharge(200000),106790,"capacity fill exact");h.assertValueEqual(ar.battery(),150000,"charged capacity");
   var expected=r.record(id);var replacement=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);replacement.bindPrototype(id);replacement.setTier(expected.tier());replacement.restoreState(expected.battery(),expected.health());h.assertTrue(r.replace(id,expected,replacement,0),"recovery transition");var restored=r.record(id);h.assertValueEqual(restored.logical(),uuid,"recovery identity");h.assertValueEqual(restored.tier(),2,"recovery tier");h.assertValueEqual(restored.battery(),150000,"recovery charge");h.assertTrue(restored.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get()),"recovery module");h.succeed();});
 }
}
