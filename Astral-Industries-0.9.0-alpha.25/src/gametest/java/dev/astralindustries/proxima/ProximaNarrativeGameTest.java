
package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ProximaNarrativeGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_narrative"),(Consumer<GameTestHelper>)ProximaNarrativeGameTest::test));}
 static void test(GameTestHelper h){
  var d=new ProximaNarrativeData();var a=UUID.randomUUID();var b=UUID.randomUUID();
  h.assertTrue(!d.complete(a)&&!d.eventideReady(a),"No completion without fragments");
  h.assertTrue(d.record(a,2)&&!d.record(a,2)&&d.mask(a)==4,"Duplicate reading does not advance");
  h.assertTrue(!d.record(a,-1)&&!d.record(a,4),"Out of range rejected");
  h.assertTrue(d.record(a,0)&&d.record(a,3)&&!d.all(a)&&!d.complete(a),"Three distinct clues insufficient");
  h.assertTrue(d.record(a,1)&&d.all(a)&&d.complete(a)&&d.eventideReady(a)&&!d.complete(a),"Four distinct clues and completion idempotent");
  h.assertTrue(d.mask(b)==0&&!d.eventideReady(b)&&!d.complete(b),"Players isolated");
  for(var p:java.util.List.of(new BlockPos(-731,64,-100),new BlockPos(980,70,212),new BlockPos(-1,90,0))){
    h.assertTrue(ProximaNarrative.fragmentValue(p,0)+ProximaNarrative.fragmentValue(p,1)==p.getX(),"X decomposes exactly");
    h.assertTrue(ProximaNarrative.fragmentValue(p,2)+ProximaNarrative.fragmentValue(p,3)==p.getZ(),"Z decomposes exactly");
  }
  var saved=new ProximaNarrativePlanData();var sites=java.util.stream.IntStream.range(0,4).mapToObj(i->new ProximaNarrativePlan.Site(new net.minecraft.world.level.ChunkPos(i,i),new BlockPos(i*16,64,i*16))).toList();var first=new ProximaNarrativePlan.Plan(sites,new ProximaNarrativePlan.Site(new net.minecraft.world.level.ChunkPos(20,20),new BlockPos(320,75,320)));saved.store(first);h.assertTrue(saved.plan().orElseThrow().equals(first),"Persisted exact plan");saved.store(new ProximaNarrativePlan.Plan(sites,new ProximaNarrativePlan.Site(new net.minecraft.world.level.ChunkPos(30,30),new BlockPos(480,75,480))));h.assertTrue(saved.plan().orElseThrow().equals(first),"Coordinates never change once recorded");
  System.out.println("PROXIMA_NARRATIVE PASS independent four-bit records, repeat safety, negative coordinates, future flag");h.succeed();
 }
}


