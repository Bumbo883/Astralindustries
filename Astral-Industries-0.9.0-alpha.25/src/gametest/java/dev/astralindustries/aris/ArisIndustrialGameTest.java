package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.*;
import dev.astralindustries.registry.*;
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
import net.neoforged.neoforge.transfer.transaction.Transaction;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisIndustrialGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_industrial_management"),(Consumer<GameTestHelper>)ArisIndustrialGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var q=h.absolutePos(BlockPos.ZERO);l.setBlockAndUpdate(q,Machines.PRESS.get().defaultBlockState());var m=(MachineEntity)l.getBlockEntity(q);var p=h.makeMockServerPlayerInLevel();var foreign=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atBottomCenterOf(q.south().above()));foreign.setPos(Vec3.atBottomCenterOf(q.north().above()));var id=p.getUUID();var r=ArisRegistry.get(l);var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(id);ar.setPos(Vec3.atBottomCenterOf(q.above()));ar.setNoGravity(true);ar.setNoAi(true);h.assertTrue(r.claim(id,ar.getUUID()),"claim");h.assertTrue(l.addFreshEntity(ar),"spawn");ar.standby(true);h.assertTrue(r.upgrade(id,ar)&&r.upgrade(id,ar)&&r.upgrade(id,ar),"MKIV fixture");ar.standby(false);
  var menu=new MachineMenu(1,p.getInventory(),m);h.assertFalse(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"no placement owner");
  m.recordPlacementOwner(p);m.recordPlacementOwner(foreign);h.assertTrue(m.managementOwnedBy(p)&&!m.managementOwnedBy(foreign),"ownership no takeover");h.assertFalse(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"no module");
  r.modules(id).setItem(4,new ItemStack(ArisContent.INDUSTRIAL_MODULE.get()));h.assertFalse(menu.clickMenuButton(foreign,MachineMenu.INDUSTRIAL_TOGGLE),"foreign action");
  m.inventory().setItem(0,new ItemStack(AstralContent.AEROSPACE_STEEL.get(),2));for(int k=0;k<10;k++)try(var tx=Transaction.openRoot()){h.assertValueEqual(m.energy().insert(1000,tx),1000,"machine FE");tx.commit();}
  h.runAfterDelay(20,()->{menu.broadcastChanges();h.assertTrue(menu.progressPercent()>0,"native press progressed");h.assertTrue(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"pause");h.assertValueEqual(ar.battery(),99975,"25FE pause");h.assertTrue(m.industrialPaused(),"pause flag");int progress=menu.progressPercent(),energy=m.energy().getAmountAsInt();
   h.runAfterDelay(30,()->{menu.broadcastChanges();h.assertValueEqual(menu.progressPercent(),progress,"progress frozen");h.assertValueEqual(m.energy().getAmountAsInt(),energy,"production FE frozen");h.assertValueEqual(m.inventory().getItem(0).getCount(),2,"no input consumed");h.assertTrue(m.inventory().getItem(1).isEmpty(),"no output generated");h.assertTrue(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"resume");h.assertValueEqual(ar.battery(),99950,"25FE resume");
    h.runAfterDelay(100,()->{h.assertTrue(m.inventory().getItem(1).is(AstralContent.AEROSPACE_PLATE.get()),"real press output");h.assertTrue(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"second pause");h.assertValueEqual(ar.battery(),99925,"paid pause");r.modules(id).setItem(4,ItemStack.EMPTY);h.assertTrue(menu.clickMenuButton(p,MachineMenu.INDUSTRIAL_TOGGLE),"manual resume without ARIS");h.assertFalse(m.industrialPaused(),"manual released");h.assertValueEqual(ar.battery(),99925,"manual free");h.succeed();});
   });
  });
 }
}