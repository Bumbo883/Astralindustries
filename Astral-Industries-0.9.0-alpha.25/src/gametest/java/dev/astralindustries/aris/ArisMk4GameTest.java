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
public final class ArisMk4GameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_mk4_upgrade"),(Consumer<GameTestHelper>)ArisMk4GameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var q=h.absolutePos(BlockPos.ZERO);l.setBlockAndUpdate(q,ArisContent.STATION.get().defaultBlockState());var a=(ArisAssemblyEntity)l.getBlockEntity(q);var p=h.makeMockServerPlayerInLevel();var foreign=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atBottomCenterOf(q.south().above()));foreign.setPos(Vec3.atBottomCenterOf(q.north().above()));var id=p.getUUID();var r=ArisRegistry.get(l);var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(id);ar.setPos(Vec3.atBottomCenterOf(q.above()));ar.setNoGravity(true);ar.setNoAi(true);h.assertTrue(r.claim(id,ar.getUUID()),"claim");h.assertTrue(l.addFreshEntity(ar),"spawn");ar.restoreState(43210,17);ar.standby(true);
  h.assertTrue(r.upgrade(id,ar)&&r.upgrade(id,ar),"fixture prior MKIII");h.assertTrue(a.available(p),"station owner");var menu=new ArisUpgradeMenu(1,p.getInventory(),a);p.containerMenu=menu;
  var cpos=q.east(2);l.setBlockAndUpdate(cpos,ArisContent.CONTROL.get().defaultBlockState());var c=(ArisControlEntity)l.getBlockEntity(cpos);h.assertTrue(c.access(p),"owner control");var control=new ArisControlMenu(2,p.getInventory(),c);
  h.assertFalse(control.slots.get(4).isActive(),"MKIII fifth slot unlocked early");
  r.modules(id).setItem(0,new ItemStack(ArisContent.FUEL_MODULE.get()));r.modules(id).setItem(1,new ItemStack(ArisContent.FLIGHT_MODULE.get()));r.modules(id).setItem(2,new ItemStack(ArisContent.AGRICULTURE_MODULE.get()));r.modules(id).setItem(3,new ItemStack(ArisContent.MISSION_MODULE.get()));
  var d=EventideExpeditionData.get(l);for(int i=0;i<5;i++)d.record(id,i,d.nextSerial(id,i));d.restoreResearch(id);d.recordNeural(id,d.nextNeural(id));d.consumeNeural(id);d.recordNavigation(id,d.nextNavigation(id));d.consumeNavigation(id);
  d.recordIndustrial(id,d.nextIndustrial(id));var old=EventideContent.industrialFragment(id,d.industrialSerial(id));d.recordIndustrial(id,d.nextIndustrial(id));h.assertFalse(d.validIndustrial(id,old),"stale valid");
  a.upgradeInputs().setItem(0,EventideContent.industrialFragment(foreign.getUUID(),d.industrialSerial(id)));a.upgradeInputs().setItem(1,new ItemStack(AstralContent.AEROSPACE_PLATE.get(),8));a.upgradeInputs().setItem(2,new ItemStack(AstralContent.ADVANCED_CIRCUIT.get(),6));a.upgradeInputs().setItem(3,new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(),6));a.energy().set(800000);h.assertFalse(menu.clickMenuButton(p,0),"foreign fragment");h.assertFalse(a.startUpgrade(foreign),"foreign owner");
  a.upgradeInputs().setItem(0,old);h.assertFalse(menu.clickMenuButton(p,0),"stale fragment");a.upgradeInputs().setItem(0,EventideContent.industrialFragment(id,d.industrialSerial(id)));a.energy().set(799999);h.assertFalse(menu.clickMenuButton(p,0),"underpower");a.energy().set(800000);
  ar.standby(false);h.assertFalse(menu.clickMenuButton(p,0),"active robot upgrade");ar.standby(true);h.assertTrue(menu.clickMenuButton(p,0),"start");h.assertTrue(menu.clickMenuButton(p,1),"cancel");h.assertValueEqual(a.energy().getAmountAsInt(),800000,"cancel FE");h.assertTrue(d.validIndustrial(id,a.upgradeInputs().getItem(0)),"cancel fragment");h.assertTrue(menu.clickMenuButton(p,0),"restart");
  var uuid=ar.getUUID();
  h.runAfterDelay(805,()->{var u=r.record(id);h.assertValueEqual(u.tier(),4,"logical MKIV");h.assertValueEqual(ar.tier(),4,"physical MKIV");h.assertValueEqual(u.logical(),uuid,"logical identity");h.assertValueEqual(u.physical(),uuid,"physical identity");h.assertValueEqual(ar.capacity(),250000,"capacity");h.assertValueEqual(ar.battery(),43210,"no free charge");h.assertValueEqual(ar.getHealth(),17f,"health");h.assertTrue(u.fuelModule().is(ArisContent.FUEL_MODULE.get())&&u.flightModule().is(ArisContent.FLIGHT_MODULE.get())&&u.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get()),"3 retained modules");h.assertTrue(d.industrialUsed(id)&&d.navigationUsed(id)&&d.neuralUsed(id),"both fragments consumed");h.assertTrue(a.upgradeInputs().isEmpty(),"materials consumed");h.assertValueEqual(a.energy().getAmountAsInt(),0,"exact FE");h.assertFalse(a.startUpgrade(p),"repeat");
   h.assertTrue(control.slots.get(4).isActive(),"fifth slot unlocked");h.assertTrue(control.slots.get(4).mayPlace(new ItemStack(ArisContent.INDUSTRIAL_MODULE.get())),"mission slot");control.slots.get(4).setByPlayer(new ItemStack(ArisContent.INDUSTRIAL_MODULE.get()));h.assertTrue(r.record(id).industrialModule().is(ArisContent.INDUSTRIAL_MODULE.get()),"module stored");
   h.assertValueEqual(ArisModuleTasks.optimizedCost(20,1),14,"MKI 30");h.assertValueEqual(ArisModuleTasks.optimizedCost(20,2),13,"MKII 35");h.assertValueEqual(ArisModuleTasks.optimizedCost(20,3),12,"MKIII 40");h.assertValueEqual(ArisModuleTasks.optimizedCost(20,4),11,"MKIV 45");h.assertValueEqual(ar.acceptCharge(300000),206790,"capacity fill exact");
   r.snapshot(ar,false);var expected=r.record(id);var replacement=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);replacement.bindPrototype(id);replacement.setTier(expected.tier());replacement.restoreState(expected.battery(),expected.health());h.assertTrue(r.replace(id,expected,replacement,0),"recovery transition");var restored=r.record(id);h.assertValueEqual(restored.logical(),uuid,"recovery identity");h.assertValueEqual(restored.tier(),4,"recovery tier");h.assertValueEqual(restored.battery(),250000,"recovery charge");h.assertTrue(restored.industrialModule().is(ArisContent.INDUSTRIAL_MODULE.get())&&restored.missionModule().is(ArisContent.MISSION_MODULE.get())&&restored.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get()),"recovery modules");h.succeed();});
 }
}