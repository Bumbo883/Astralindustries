package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonOutpostsGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"triton_outposts"),(Consumer<GameTestHelper>)TritonOutpostsGameTest::test));}
 static void test(GameTestHelper h){
   var level=h.getLevel(); int seen=0;
   for(int x=-30;x<=30;x++)for(int z=-30;z<=30;z++){
      var k=TritonOutposts.candidate(42,x,z);if(k==null)continue;seen++;
      h.assertTrue(TritonResources.candidate(42,x,z)==null,"Outposts may not overlap resource chunks");
   }
   h.assertTrue(seen>0,"Outpost candidates exist");
   for(long seed:new long[]{42,0,517}){
     int oldR=0,oldL=0,newR=0,newL=0,oldM=0,newM=0;var relays=new java.util.ArrayList<BlockPos>();var labs=new java.util.ArrayList<BlockPos>();
     for(int x=-64;x<=64;x++)for(int z=-64;z<=64;z++){
       var old=TritonOutposts.legacyCandidate(seed,x,z);var now=TritonOutposts.candidate(seed,x,z);
       if(old==TritonOutposts.Kind.RELAY)oldR++;else if(old==TritonOutposts.Kind.LAB)oldL++;
       if(now==TritonOutposts.Kind.RELAY){newR++;relays.add(new BlockPos(x*16+8,0,z*16+8));}
       else if(now==TritonOutposts.Kind.LAB){newL++;labs.add(new BlockPos(x*16+8,0,z*16+8));}
     }
     double gap=Double.MAX_VALUE;for(var a:relays)for(var b:labs)gap=Math.min(gap,Math.sqrt(a.distSqr(b)));
     for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++){oldM++;if(TritonPopulation.visibleSurvey(seed,dev.astralindustries.orbit.SurveyTarget.TRITON.siteCenter(seed,x,z)))newM++;}
     h.assertTrue(newR>0&&newL>0&&newR<oldR&&newL<oldL,"Balanced candidates remain");
     h.assertTrue(gap>=TritonPopulation.MIN_OUTPOST_GAP,"Cross-kind candidates too close");
     h.assertTrue(newM>0&&newM<oldM,"Visible markers only, not veins");
     System.out.println("TRITON_POPULATION seed="+seed+" legacyRelays="+oldR+" relays="+newR+" legacyLabs="+oldL+" labs="+newL+" legacyMarkers="+oldM+" markers="+newM+" minimumGap="+gap);
   }
   h.assertTrue(TritonJourney.next(0)==TritonJourney.RELAY&&TritonJourney.next(TritonJourney.RELAY)==TritonJourney.RESEARCH&&TritonJourney.next(3)==TritonJourney.SYSTEMS&&TritonJourney.next(7)==TritonJourney.VAULT&&TritonJourney.next(15)==0,"Expedition order");
   BlockPos base=h.absolutePos(new BlockPos(2,4,2));
   for(var k:TritonOutposts.Kind.values()){
      int ox=base.getX(),oz=base.getZ()+(k==TritonOutposts.Kind.LAB?16:0),y=base.getY();
      var top=new int[k.w][k.d+3];
      for(int x=0;x<k.w;x++)for(int z=0;z<k.d+3;z++){
        top[x][z]=y+(x==0?1:0);
        var p=new BlockPos(ox+x,top[x][z],oz+z);
        level.setBlockAndUpdate(p,Blocks.PACKED_ICE.defaultBlockState());
        for(int dy=1;dy<=14;dy++)level.setBlockAndUpdate(p.above(dy),Blocks.AIR.defaultBlockState());
      }
      var obstacle=new BlockPos(ox+1,y,oz+1);
      level.setBlockAndUpdate(obstacle,Blocks.IRON_ORE.defaultBlockState());
      h.assertTrue(!TritonOutposts.build(level,ox,oz,top,k),"Reject mineral footprint without overwrite");
      h.assertTrue(level.getBlockState(obstacle).is(Blocks.IRON_ORE),"Ore preserved");
      level.setBlockAndUpdate(obstacle,Blocks.PACKED_ICE.defaultBlockState());
      h.assertTrue(TritonOutposts.build(level,ox,oz,top,k),"Build on small natural slope");
      var o=new BlockPos(ox,y+2,oz);var terminal=o.offset(TritonOutposts.terminalOffset(k));
      h.assertTrue(level.getBlockEntity(o.offset(TritonOutposts.chestOffset(k))) instanceof ChestBlockEntity,"Cabinet generated"); h.assertTrue(level.getBlockState(o.offset(TritonOutposts.chestOffset(k)).above()).isAir(),"Chest must be physically openable");
      h.assertTrue(level.getBlockState(o.offset(k.w/2,1,k.d-1)).is(Blocks.IRON_DOOR),"Usable doorway");
      h.assertTrue(level.getBlockState(o.offset(k.w/2+1,2,k.d)).is(Blocks.STONE_BUTTON),"Exterior door switch");
      h.assertTrue(level.getBlockState(o.offset(k.w/2+1,2,k.d-2)).is(Blocks.STONE_BUTTON),"Interior door switch");
      h.assertTrue(level.getBlockState(obstacle).is(Blocks.PACKED_ICE),"Terrain remains");
      if(k==TritonOutposts.Kind.RELAY){
        h.assertTrue(level.getBlockState(terminal).is(TritonOutposts.RELAY.get())&&level.getBlockState(terminal).getValue(TritonOutposts.ACTIVE),"Relay immediately readable");
      }else{
        h.assertTrue(level.getBlockState(terminal).is(TritonOutposts.LAB.get())&&!level.getBlockState(terminal).getValue(TritonOutposts.ACTIVE),"Lab starts unpowered");
        var copper=new ItemStack(Items.COPPER_INGOT,2);var wrong=new ItemStack(Items.IRON_INGOT);
        h.assertTrue(!TritonOutposts.Terminal.restore(level,terminal,wrong,false)&&wrong.getCount()==1,"Wrong item does not repair");
        h.assertTrue(TritonOutposts.Terminal.restore(level,terminal,copper,false)&&copper.getCount()==1,"One copper repairs laboratory");
        h.assertTrue(!TritonOutposts.Terminal.restore(level,terminal,copper,false)&&copper.getCount()==1,"Repeated reading does not consume");
        h.assertTrue(level.getBlockState(terminal).getValue(TritonOutposts.ACTIVE),"State remains active");
        h.assertTrue(level.getBlockState(o.offset(2,1,1)).is(TritonOutposts.SPECTROMETER.get())&&level.getBlockState(o.offset(4,1,1)).is(TritonOutposts.PARTICLE_ANALYZER.get()),"Both instruments placed");
      }
      var chest=(ChestBlockEntity)level.getBlockEntity(o.offset(TritonOutposts.chestOffset(k)));
      int empty=0,basic=0,rare=0;
      for(long seed=1;seed<=128;seed++){
        chest.clearContent();
        chest.setLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,k==TritonOutposts.Kind.RELAY?"chests/triton_relay":"chests/triton_particle_lab")),seed*341873128712L);
        var loot=contents(chest);
        h.assertTrue(lootAllowed(k,loot),"Loot bounds: "+loot);
        String b=k==TritonOutposts.Kind.RELAY?"astral_industries:basic_circuit":"astral_industries:superconductor_fragment";
        String r=k==TritonOutposts.Kind.RELAY?"astral_industries:advanced_circuit":"astral_industries:superconducting_coil";
        if(loot.containsKey(b))basic++;else if(loot.containsKey(r))rare++;else empty++;
      }
      h.assertTrue(empty>0&&basic>0&&rare>0,"All loot outcomes observed: "+empty+"/"+basic+"/"+rare);
      System.out.println("TRITON_LOOT "+k+" samples=128 no_bonus="+empty+" common="+basic+" rare="+rare);
      chest.clearContent();
      h.assertTrue(chest.isEmpty(),"Loot does not refill on repeated access");
   }h.succeed();
 }
 static java.util.Map<String,Integer> contents(ChestBlockEntity chest){
   var loot=new java.util.HashMap<String,Integer>();
   for(int i=0;i<chest.getContainerSize();i++){var s=chest.getItem(i);if(!s.isEmpty())loot.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),Integer::sum);}
   return loot;
 }
 static boolean lootAllowed(TritonOutposts.Kind k,java.util.Map<String,Integer> loot){
   var left=new java.util.HashMap<>(loot);
   boolean relay=k==TritonOutposts.Kind.RELAY;
   if(!take(left,"astral_industries:oxygen_canister",1,2)||!take(left,"minecraft:copper_ingot",relay?3:2,relay?6:4))return false;
   if(relay){if(!take(left,"minecraft:paper",3,5)||!take(left,"minecraft:redstone",2,5))return false;}
   else{if(!take(left,"astral_industries:frozen_nitrogen",4,7)||!take(left,"astral_industries:cryogenic_crystal",2,3))return false;}
   String common=relay?"astral_industries:basic_circuit":"astral_industries:superconductor_fragment";
   String rare=relay?"astral_industries:advanced_circuit":"astral_industries:superconducting_coil";
   return left.isEmpty()||(left.size()==1&&((left.containsKey(common)&&take(left,common,1,2))||(left.containsKey(rare)&&take(left,rare,1,1))));
 }
 static boolean take(java.util.Map<String,Integer> map,String key,int min,int max){
   Integer n=map.remove(key);return n!=null&&n>=min&&n<=max;
 }
}
