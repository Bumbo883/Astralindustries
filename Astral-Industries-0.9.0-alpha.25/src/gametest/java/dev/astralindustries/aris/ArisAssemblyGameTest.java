package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.eventide.*;
import dev.astralindustries.registry.AstralContent;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisAssemblyGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_assembly_validation"),(Consumer<GameTestHelper>)ArisAssemblyGameTest::test));}
 private static void test(GameTestHelper h){
  var l=h.getLevel();var q=new BlockPos(0,0,0);h.setBlock(q,ArisContent.STATION.get());var pos=h.absolutePos(q);var a=(ArisAssemblyEntity)l.getBlockEntity(pos);
  var p=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atCenterOf(pos.east()));var other=h.makeMockServerPlayerInLevel();other.setPos(Vec3.atCenterOf(pos.west()));
  var data=EventideExpeditionData.get(l);var id=p.getUUID();h.assertTrue(a.available(p),"owner cannot use station");
  for(int i=0;i<5;i++){data.record(id,i,1);a.inputs().setItem(i,EventideContent.issued(id,i,1));}
  a.inputs().setItem(5,new ItemStack(AstralContent.ADVANCED_CIRCUIT.get(),2));a.inputs().setItem(6,new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(),2));
  h.assertFalse(a.available(other),"other owner opened occupied station");
  h.assertValueEqual(a.status(p),ArisAssemblyEntity.POWER,"underpowered station accepted");
  a.energy().set(19999);h.assertFalse(a.start(p),"one FE short accepted");
  a.energy().set(20000);a.inputs().setItem(0,EventideContent.issued(other.getUUID(),0,1));h.assertFalse(a.start(p),"foreign part accepted");
  data.record(id,0,2);a.inputs().setItem(0,EventideContent.issued(id,0,1));h.assertFalse(a.start(p),"stale serial accepted");
  a.inputs().setItem(0,EventideContent.issued(id,0,2));
  l.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());h.assertFalse(a.start(p),"blocked spawn accepted");
  l.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(pos.above(2),Blocks.AIR.defaultBlockState());
  h.assertTrue(a.start(p),"valid assembly rejected");h.assertFalse(a.start(p),"duplicate active start accepted");a.cancel();
  h.assertValueEqual(a.energy().getAmountAsInt(),20000,"cancel lost energy");h.assertValueEqual(a.inputs().getItem(5).getCount(),2,"cancel lost materials");
  var r=ArisRegistry.get(l);var unit=UUID.randomUUID();h.assertTrue(r.claim(id,unit),"initial identity registration failed");h.assertFalse(r.claim(id,UUID.randomUUID()),"duplicate owner accepted");h.assertFalse(r.claim(other.getUUID(),unit),"duplicate unit accepted");h.assertFalse(a.start(p),"already-owned accepted");r.rollback(id,unit);
  h.assertValueEqual(a.energy().getAmountAsInt(),20000,"failure lost FE");h.assertTrue(data.valid(id,0,a.inputs().getItem(0)),"failure lost valid part");h.succeed();
 }
}
