package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisFarmGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_agriculture_worker"),(Consumer<GameTestHelper>)ArisFarmGameTest::test));}
 private static void plant(net.minecraft.server.level.ServerLevel l,BlockPos q,CropBlock c,int age){l.setBlockAndUpdate(q.below(),Blocks.FARMLAND.defaultBlockState());l.setBlockAndUpdate(q,c.getStateForAge(age));}
 private static void test(GameTestHelper h){
  var l=h.getLevel();var origin=h.absolutePos(BlockPos.ZERO);var q=new BlockPos(origin.getX()-Math.floorMod(origin.getX(),16)+8,origin.getY()+30,origin.getZ()-Math.floorMod(origin.getZ(),16)+2);
  l.setBlockAndUpdate(q,ArisContent.FARM.get().defaultBlockState().setValue(ArisFarmBlock.FACING,Direction.SOUTH));var farm=(ArisFarmEntity)l.getBlockEntity(q);var p=h.makeMockServerPlayerInLevel();var other=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atBottomCenterOf(q.above()));other.setPos(Vec3.atBottomCenterOf(q.north().above()));var r=ArisRegistry.get(l);var robot=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);robot.bindPrototype(p.getUUID());robot.setPos(Vec3.atBottomCenterOf(q.above()));robot.setNoAi(true);robot.setNoGravity(true);h.assertTrue(r.claim(p.getUUID(),robot.getUUID()),"claim");h.assertTrue(l.addFreshEntity(robot),"spawn");robot.restoreState(100000,20);
  h.assertFalse(farm.access(p),"MKI farm access");h.assertTrue(r.upgrade(p.getUUID(),robot),"MKII fixture");h.assertTrue(farm.access(p),"owner station");h.assertFalse(farm.access(other),"foreign read access");h.assertFalse(farm.start(p),"no agriculture module");
  r.modules(p.getUUID()).setItem(2,new ItemStack(ArisContent.AGRICULTURE_MODULE.get()));r.modules(p.getUUID()).setItem(0,new ItemStack(ArisContent.FUEL_MODULE.get()));
  var m=new ArisFarmMenu(1,p.getInventory(),farm);h.assertFalse(m.clickMenuButton(other,0),"foreign start");h.assertFalse(m.slots.get(0).mayPickup(other),"foreign inventory");h.assertFalse(m.slots.get(9).mayPlace(new ItemStack(Items.WHEAT)),"output insertion");
  h.assertTrue(m.clickMenuButton(p,0),"worker start");h.assertTrue(robot.workerAt(q)&&!robot.standby(),"true worker mode");h.assertValueEqual(ArisModuleTasks.state(l,p,q,false,25),ArisModuleTasks.State.INACTIVE,"worker must not run fuel module");
  var wheat=(CropBlock)Blocks.WHEAT;var carrot=(CropBlock)Blocks.CARROTS;var potato=(CropBlock)Blocks.POTATOES;var beet=(CropBlock)Blocks.BEETROOTS;
  var c0=farm.cropPos(4);var outside=q.relative(Direction.NORTH);plant(l,outside,wheat,wheat.getMaxAge());plant(l,c0,wheat,wheat.getMaxAge());robot.setPos(Vec3.atBottomCenterOf(c0));farm.work(robot,p);h.assertValueEqual(farm.status(),ArisFarmEntity.SEEDS,"missing seeds");h.assertTrue(wheat.isMaxAge(l.getBlockState(c0)),"no seed harvested");h.assertValueEqual(robot.battery(),100000,"no seed cost");
  farm.seeds().setItem(0,new ItemStack(Items.WHEAT_SEEDS,3));farm.work(robot,p);h.assertValueEqual(l.getBlockState(c0),wheat.getStateForAge(0),"wheat replanted");h.assertValueEqual(farm.seeds().getItem(0).getCount(),2,"real seed consumed");h.assertValueEqual(robot.battery(),99950,"50 FE");h.assertTrue(farm.output().countItem(Items.WHEAT)>0,"native wheat drop");h.assertTrue(wheat.isMaxAge(l.getBlockState(outside)),"outside crop changed");
  var c1=farm.cropPos(13);plant(l,c1,carrot,carrot.getMaxAge());robot.setPos(Vec3.atBottomCenterOf(c1));farm.seeds().setItem(1,new ItemStack(Items.CARROT,2));farm.work(robot,p);h.assertValueEqual(l.getBlockState(c1),carrot.getStateForAge(0),"carrot replanted");h.assertValueEqual(farm.seeds().getItem(1).getCount(),1,"carrot seed debit");h.assertTrue(farm.output().countItem(Items.CARROT)>0,"carrot output");
  var c2=farm.cropPos(22);plant(l,c2,potato,potato.getMaxAge());robot.setPos(Vec3.atBottomCenterOf(c2));farm.seeds().setItem(2,new ItemStack(Items.POTATO,2));farm.work(robot,p);h.assertValueEqual(l.getBlockState(c2),potato.getStateForAge(0),"potato replanted");h.assertValueEqual(farm.seeds().getItem(2).getCount(),1,"potato seed debit");h.assertTrue(farm.output().countItem(Items.POTATO)>0,"potato output");
  var c3=farm.cropPos(31);plant(l,c3,beet,beet.getMaxAge());robot.setPos(Vec3.atBottomCenterOf(c3));farm.seeds().setItem(3,new ItemStack(Items.BEETROOT_SEEDS,2));farm.work(robot,p);h.assertValueEqual(l.getBlockState(c3),beet.getStateForAge(0),"beet replanted");h.assertValueEqual(farm.seeds().getItem(3).getCount(),1,"beet seed debit");h.assertTrue(farm.output().countItem(Items.BEETROOT)>0,"beet output");h.assertValueEqual(farm.harvested(),4,"four crops");h.assertValueEqual(robot.battery(),99800,"four exact operations");
  // Output full must leave mature plant, seed, battery and count unchanged.
  for(int i=0;i<9;i++)farm.output().setItem(i,new ItemStack(Items.COBBLESTONE,64));plant(l,c0,wheat,wheat.getMaxAge());robot.setPos(Vec3.atBottomCenterOf(c0));farm.work(robot,p);h.assertValueEqual(farm.status(),ArisFarmEntity.OUTPUT,"full output pause");h.assertTrue(wheat.isMaxAge(l.getBlockState(c0)),"full output lost crop");h.assertValueEqual(farm.seeds().getItem(0).getCount(),2,"full output spent seed");h.assertValueEqual(robot.battery(),99800,"full output spent FE");farm.output().clearContent();
  r.modules(p.getUUID()).setItem(2,ItemStack.EMPTY);farm.work(robot,p);h.assertValueEqual(farm.status(),ArisFarmEntity.MODULE,"removed module pause");h.assertTrue(wheat.isMaxAge(l.getBlockState(c0)),"module removed harvested");r.modules(p.getUUID()).setItem(2,new ItemStack(ArisContent.AGRICULTURE_MODULE.get()));
  java.util.function.Consumer<net.neoforged.neoforge.event.level.block.BreakBlockEvent> cancel=e->{if(e.getPos().equals(c0)&&e.getPlayer()==p)e.setCanceled(true);};net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(cancel);try{farm.work(robot,p);h.assertValueEqual(farm.status(),ArisFarmEntity.PROTECTED,"protected event pause");h.assertTrue(wheat.isMaxAge(l.getBlockState(c0)),"protected crop unchanged");h.assertValueEqual(robot.battery(),99800,"protected crop spent FE");}finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(cancel);} h.assertFalse(farm.stop(other),"foreign stop");var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());farm.saveAdditional(out);var restored=new ArisFarmEntity(q,l.getBlockState(q));restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),out.buildResult()));h.assertTrue(restored.owns(p)&&!restored.owns(other),"owner persisted");h.assertValueEqual(restored.harvested(),4,"count persisted");h.assertValueEqual(restored.seeds().getItem(0).getCount(),2,"real seed count persisted");var arout=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());robot.saveWithoutId(arout);var copy=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),arout.buildResult()));h.assertTrue(copy.workerAt(q),"worker anchor persisted");h.assertTrue(m.clickMenuButton(p,1),"owner stop");h.assertTrue(robot.standby()&&!robot.worker(),"worker to standby");h.succeed();
 }
}
