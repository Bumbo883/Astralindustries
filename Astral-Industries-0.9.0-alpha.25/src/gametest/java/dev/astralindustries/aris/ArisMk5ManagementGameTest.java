package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.*;
import dev.astralindustries.registry.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisMk5ManagementGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->{r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_energy_management"),(Consumer<GameTestHelper>)ArisMk5ManagementGameTest::energy);r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_resource_ports"),(Consumer<GameTestHelper>)ArisMk5ManagementGameTest::ports);r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_resource_management"),(Consumer<GameTestHelper>)ArisMk5ManagementGameTest::resource);});}
 record Setup(net.minecraft.server.level.ServerLevel level,net.minecraft.server.level.ServerPlayer owner,net.minecraft.server.level.ServerPlayer foreign,ArisEntity robot,ArisRegistry registry,BlockPos base){}
 static Setup setup(GameTestHelper h){var l=h.getLevel();var q=h.absolutePos(BlockPos.ZERO);var p=h.makeMockServerPlayerInLevel();var foreign=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atBottomCenterOf(q.south().above()));foreign.setPos(Vec3.atBottomCenterOf(q.north().above()));var r=ArisRegistry.get(l);var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(p.getUUID());ar.setPos(Vec3.atBottomCenterOf(q.above()));ar.setNoGravity(true);ar.setNoAi(true);h.assertTrue(r.claim(p.getUUID(),ar.getUUID()),"claim");h.assertTrue(l.addFreshEntity(ar),"spawn");ar.standby(true);for(int i=0;i<4;i++)h.assertTrue(r.upgrade(p.getUUID(),ar),"MKV fixture");ar.standby(false);return new Setup(l,p,foreign,ar,r,q);}
 static void insert(GameTestHelper h,MachineEntity m,int n){while(n>0){int step=Math.min(1000,n);try(var tx=Transaction.openRoot()){h.assertValueEqual(m.energy().insert(step,tx),step,"FE insert");tx.commit();}n-=step;}}
 static void energy(GameTestHelper h){
  var s=setup(h);var l=s.level();var q=s.base();l.setBlockAndUpdate(q,Machines.BATTERY.get().defaultBlockState());l.setBlockAndUpdate(q.east(),Machines.PRESS.get().defaultBlockState());l.setBlockAndUpdate(q.west(),Machines.PRESS.get().defaultBlockState());
  var source=(MachineEntity)l.getBlockEntity(q);var high=(MachineEntity)l.getBlockEntity(q.east());var normal=(MachineEntity)l.getBlockEntity(q.west());source.recordPlacementOwner(s.owner());high.recordPlacementOwner(s.owner());normal.recordPlacementOwner(s.owner());
  var menu=new MachineMenu(1,s.owner().getInventory(),high);h.assertFalse(menu.clickMenuButton(s.owner(),MachineMenu.ENERGY_TOGGLE),"no module");s.registry().modules(s.owner().getUUID()).setItem(5,new ItemStack(ArisContent.ENERGY_MODULE.get()));
  h.assertFalse(menu.clickMenuButton(s.foreign(),MachineMenu.ENERGY_TOGGLE),"foreign");h.assertTrue(menu.clickMenuButton(s.owner(),MachineMenu.ENERGY_TOGGLE),"high priority");h.assertValueEqual(s.robot().battery(),99950,"50 FE cost");
  insert(h,source,300);source.tick();h.assertValueEqual(high.energy().getAmountAsInt(),200,"weighted high");h.assertValueEqual(normal.energy().getAmountAsInt(),100,"weighted normal");h.assertValueEqual(source.energy().getAmountAsInt(),0,"exact conservation");
  l.setBlockAndUpdate(q.west(),Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(q.west(),Machines.PRESS.get().defaultBlockState());normal=(MachineEntity)l.getBlockEntity(q.west());normal.recordPlacementOwner(s.foreign());insert(h,source,300);source.tick();h.assertValueEqual(high.energy().getAmountAsInt(),350,"mixed equal high");h.assertValueEqual(normal.energy().getAmountAsInt(),150,"mixed equal foreign");h.assertValueEqual(source.energy().getAmountAsInt(),0,"mixed conserved");s.robot().standby(true);h.assertTrue(menu.clickMenuButton(s.owner(),MachineMenu.ENERGY_TOGGLE),"fallback reset");h.assertValueEqual(s.robot().battery(),99950,"fallback free");h.assertFalse(high.highPriority(),"reset flag");h.succeed();
 }
 static void resource(GameTestHelper h){
  var s=setup(h);var l=s.level();var q=s.base();l.setBlockAndUpdate(q,Machines.PRESS.get().defaultBlockState());l.setBlockAndUpdate(q.west(),ArisContent.RESOURCE.get().defaultBlockState().setValue(ArisResourceBlock.FACING,Direction.EAST));var press=(MachineEntity)l.getBlockEntity(q);var station=(ArisResourceEntity)l.getBlockEntity(q.west());press.recordPlacementOwner(s.owner());station.recordOwner(s.owner());var menu=new ArisResourceMenu(1,s.owner().getInventory(),station);h.assertFalse(menu.clickMenuButton(s.owner(),0),"no module");s.registry().modules(s.owner().getUUID()).setItem(6,new ItemStack(ArisContent.RESOURCE_MODULE.get()));h.assertFalse(menu.clickMenuButton(s.foreign(),0),"foreign");
  station.supply().setItem(0,new ItemStack(AstralContent.AEROSPACE_STEEL.get(),10));h.assertTrue(menu.clickMenuButton(s.owner(),0),"start");h.assertValueEqual(station.minimum(),4,"min");h.assertValueEqual(station.maximum(),8,"max");
  h.runAfterDelay(185,()->{h.assertValueEqual(press.inventory().getItem(0).getCount(),8,"max replenishment");h.assertValueEqual(station.supply().getItem(0).getCount(),2,"supply real debit");h.assertValueEqual(station.moved(),8,"one per operation");h.assertValueEqual(s.robot().battery(),99800,"8×25");insert(h,press,4000);
   h.runAfterDelay(130,()->{h.assertValueEqual(station.output().countItem(AstralContent.AEROSPACE_PLATE.get()),1,"native result collected");h.assertValueEqual(press.inventory().getItem(0).getCount(),7,"one processed");h.assertTrue(press.inventory().getItem(1).isEmpty(),"no duplicate");h.assertValueEqual(station.moved(),9,"one extraction");h.assertValueEqual(s.robot().battery(),99775,"9×25");for(int i=0;i<9;i++)station.output().setItem(i,new ItemStack(Items.STICK,64));insert(h,press,4000);
    h.runAfterDelay(130,()->{h.assertValueEqual(station.status(),ArisResourceEntity.OUTPUT_FULL,"full sink pause");h.assertValueEqual(press.inventory().getItem(1).getCount(),1,"output not voided");h.assertValueEqual(s.robot().battery(),99775,"no cost blocked");h.assertTrue(menu.clickMenuButton(s.owner(),0),"stop");h.assertFalse(station.enabled(),"disabled");h.succeed();});
   });
  });
 }
 static void ports(GameTestHelper h){
  var s=setup(h);var l=s.level();var q=s.base();l.setBlockAndUpdate(q,ArisContent.RESOURCE.get().defaultBlockState().setValue(ArisResourceBlock.FACING,Direction.EAST));var station=(ArisResourceEntity)l.getBlockEntity(q);station.recordOwner(s.owner());var menu=new ArisResourceMenu(1,s.owner().getInventory(),station);
  var cap=net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK;
  h.assertTrue(l.getCapability(cap,q,Direction.UP)==null,"private default");
  h.assertFalse(menu.clickMenuButton(s.foreign(),3),"foreign cannot expose");
  h.assertTrue(menu.clickMenuButton(s.owner(),3),"owner opt-in");
  h.assertTrue(l.getCapability(cap,q,Direction.EAST)==null,"front reserved");
  h.assertTrue(l.getCapability(cap,q,null)==null,"no unsided exposure");
  var in=l.getCapability(cap,q,Direction.WEST);var out=l.getCapability(cap,q,Direction.DOWN);
  h.assertTrue(in!=null&&out!=null&&in.size()==9&&out.size()==9,"sided deposits");
  var item=net.neoforged.neoforge.transfer.item.ItemResource.of(AstralContent.AEROSPACE_STEEL.get());var product=net.neoforged.neoforge.transfer.item.ItemResource.of(AstralContent.AEROSPACE_PLATE.get());station.output().setItem(0,product.toStack(3));
  try(var tx=Transaction.openRoot()){h.assertValueEqual(in.insert(0,item,7,tx),7,"input allowed");h.assertValueEqual(in.extract(0,item,1,tx),0,"input not extractable");h.assertValueEqual(out.insert(0,product,1,tx),0,"output not insertable");h.assertValueEqual(out.extract(0,product,2,tx),2,"output extractable");tx.commit();}
  h.assertValueEqual(station.supply().getItem(0).getCount(),7,"input exact");h.assertValueEqual(station.output().getItem(0).getCount(),1,"output exact");
  try(var tx=Transaction.openRoot()){h.assertValueEqual(in.insert(0,item,10,tx),10,"simulation");}h.assertValueEqual(station.supply().getItem(0).getCount(),7,"rollback retained");
  h.assertTrue(menu.clickMenuButton(s.owner(),3),"disable");h.assertTrue(l.getCapability(cap,q,Direction.WEST)==null,"cap invalidated");
  try(var tx=Transaction.openRoot()){h.assertValueEqual(in.insert(0,item,1,tx),0,"stale input disabled");h.assertValueEqual(out.extract(0,product,1,tx),0,"stale output disabled");tx.commit();}
  h.assertValueEqual(station.output().getItem(0).getCount(),1,"private retained");h.succeed();
 }
}