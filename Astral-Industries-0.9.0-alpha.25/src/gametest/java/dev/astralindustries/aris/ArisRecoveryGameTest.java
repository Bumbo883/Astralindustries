package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisRecoveryGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->{r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_rescue"),(Consumer<GameTestHelper>)ArisRecoveryGameTest::rescue);r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_rebuild"),(Consumer<GameTestHelper>)ArisRecoveryGameTest::rebuild);});}
 static ArisRestEntity station(GameTestHelper h,BlockPos rel){var l=h.getLevel();var q=h.absolutePos(rel);l.setBlockAndUpdate(q,ArisContent.REST.get().defaultBlockState());var a=(ArisRestEntity)l.getBlockEntity(q);var d=a.dock();l.setBlockAndUpdate(d.below(),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(d,Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(d.above(),Blocks.AIR.defaultBlockState());return a;}
 static ArisEntity spawn(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,BlockPos q){var l=h.getLevel();var robot=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);robot.bindPrototype(p.getUUID());robot.setPos(Vec3.atCenterOf(q));robot.restoreState(4321,13);h.assertTrue(ArisRegistry.get(l).claim(p.getUUID(),robot.getUUID()),"claim");h.assertTrue(l.addFreshEntity(robot),"spawn");robot.recordState();return robot;}
 static void rescue(GameTestHelper h){
  var l=h.getLevel();var a=station(h,BlockPos.ZERO);var p=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atCenterOf(a.getBlockPos().south()));var outsider=h.makeMockServerPlayerInLevel();
  var robot=spawn(h,p,a.getBlockPos().offset(4,1,0));var r=ArisRegistry.get(l);var physical=robot.getUUID();
  h.assertTrue(a.access(p)&&a.bind(p),"bind");h.assertFalse(a.access(outsider),"foreign access");h.assertFalse(a.bind(outsider),"foreign bind");a.energy().set(500000);
  h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"alive rebuild");h.assertFalse(a.start(p,ArisRestEntity.RESCUE),"healthy near rescue");
  robot.remove(RemovalReason.UNLOADED_TO_CHUNK);h.assertFalse(r.record(p.getUUID()).dead(),"unload declared death");h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"unloaded rebuild");
  l.setBlockAndUpdate(a.dock(),Blocks.STONE.defaultBlockState());h.assertFalse(a.start(p,ArisRestEntity.RESCUE),"obstructed accepted");h.assertValueEqual(a.energy().getAmountAsInt(),500000,"failed cost");
  l.setBlockAndUpdate(a.dock(),Blocks.AIR.defaultBlockState());a.energy().set(499999);h.assertFalse(a.start(p,ArisRestEntity.RESCUE),"underpowered accepted");a.energy().set(500001);
  h.assertTrue(a.start(p,ArisRestEntity.RESCUE),"unloaded rescue rejected");h.assertTrue(a.complete(p,l),"rescue commit");var record=r.record(p.getUUID());h.assertValueEqual(record.logical(),physical,"logical id changed");h.assertFalse(record.physical().equals(physical),"token not changed");h.assertValueEqual(record.battery(),4321,"battery changed");h.assertValueEqual(record.health(),13F,"health changed");h.assertValueEqual(a.energy().getAmountAsInt(),1,"rescue debit");h.assertTrue(a.cooldown()>0,"cooldown absent");
  var stale=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);stale.bindPrototype(p.getUUID());stale.setUUID(physical);stale.setPos(Vec3.atCenterOf(a.getBlockPos().offset(5,1,0)));h.assertFalse(l.addFreshEntity(stale),"obsolete physical accepted by join event");h.assertTrue(l.getEntity(physical)==null,"obsolete physical entered level");h.assertFalse(r.current(p.getUUID(),physical),"obsolete registered");
  var b=station(h,new BlockPos(6,0,0));h.assertTrue(b.access(p)&&b.bind(p),"switch home");h.assertFalse(a.bound(),"old station still bound");h.assertTrue(b.bound(),"new station unbound");
  h.assertValueEqual(r.record(p.getUUID()).physical(),record.physical(),"stale overwrote record");h.assertFalse(b.start(p,ArisRestEntity.RESCUE),"global cooldown bypass");h.succeed();
 }
 static void rebuild(GameTestHelper h){
  var l=h.getLevel();var a=station(h,BlockPos.ZERO);var p=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atCenterOf(a.getBlockPos().south()));var robot=spawn(h,p,a.getBlockPos().offset(4,1,0));var r=ArisRegistry.get(l);var physical=robot.getUUID();
  h.assertTrue(a.access(p)&&a.bind(p),"bind");a.energy().set(4000001);
  h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"live unit rebuilt");
  h.assertTrue(robot.hurtServer(l,l.damageSources().generic(),100),"legitimate damage refused");
  h.assertTrue(robot.isDeadOrDying(),"legitimate damage did not deplete health");
  // Gametest region may not entity-tick every fixture; advance the real entity tick lifecycle explicitly.
  for(int i=0;i<30&&!robot.isRemoved();i++)robot.tick();
  h.runAfterDelay(1,()->{
   h.assertTrue(robot.isRemoved()&&r.record(p.getUUID()).dead(),"legitimate death unconfirmed");h.assertFalse(a.start(p,ArisRestEntity.RESCUE),"dead unit rescued cheaply");h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"missing materials");h.assertValueEqual(a.energy().getAmountAsInt(),4000001,"refusal spent FE");
   a.inputs().setItem(0,new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(),5));a.inputs().setItem(1,new ItemStack(AstralContent.ADVANCED_CIRCUIT.get(),3));a.inputs().setItem(2,new ItemStack(AstralContent.AEROSPACE_PLATE.get(),3));
   l.setBlockAndUpdate(a.dock(),Blocks.STONE.defaultBlockState());h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"blocked dock accepted");l.setBlockAndUpdate(a.dock(),Blocks.AIR.defaultBlockState());
   h.assertTrue(a.start(p,ArisRestEntity.REBUILD),"rebuild start");a.cancel();h.assertValueEqual(a.energy().getAmountAsInt(),4000001,"cancel cost");h.assertValueEqual(a.inputs().getItem(0).getCount(),5,"cancel material");
   h.assertTrue(a.start(p,ArisRestEntity.REBUILD)&&a.complete(p,l),"rebuild commit");var rec=r.record(p.getUUID());h.assertValueEqual(rec.logical(),physical,"logical identity changed");h.assertFalse(rec.dead(),"still dead");h.assertFalse(rec.physical().equals(physical),"physical token unchanged");h.assertValueEqual(rec.battery(),100000,"rebuild battery");h.assertValueEqual(rec.health(),20F,"rebuild health");h.assertValueEqual(a.energy().getAmountAsInt(),1,"rebuild cost");for(int i=0;i<3;i++)h.assertValueEqual(a.inputs().getItem(i).getCount(),1,"material debit");
   h.assertFalse(a.start(p,ArisRestEntity.REBUILD),"duplicate reconstruction");h.succeed();
  });
 }
}
