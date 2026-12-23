package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonOutpostsNaturalQa {
 static boolean pending;
 static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(TritonOutpostsNaturalQa.class);
 @SubscribeEvent static void start(ServerStartedEvent e){pending=Boolean.getBoolean("astral.qa.outposts");}
 @SubscribeEvent static void tick(ServerTickEvent.Post e){
   if(!pending)return;pending=false;
   try{
      var l=e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.TRITON.dimension()));
      if(l==null)throw new IllegalStateException("Missing Triton");
      scan(l);
   }catch(Throwable t){LOG.error("TRITON_OUTPOSTS FAIL",t);}
   finally{e.getServer().halt(false);}
 }
 static void require(boolean ok,String m){if(!ok)throw new IllegalStateException(m);}
 static void scan(ServerLevel l){
   var found=new EnumMap<TritonOutposts.Kind,BlockPos>(TritonOutposts.Kind.class);
   var attempts=new EnumMap<TritonOutposts.Kind,Integer>(TritonOutposts.Kind.class);
   for(int ring=8;ring<=85;ring++)for(int z=-ring;z<=ring;z++)for(int x=-ring;x<=ring;x++){
     if(Math.max(Math.abs(x),Math.abs(z))!=ring)continue;
     var k=TritonOutposts.candidate(l.getSeed(),x,z);
     if(k==null||found.containsKey(k)||attempts.getOrDefault(k,0)>=45)continue;
     attempts.merge(k,1,Integer::sum);l.getChunk(x,z);
     int ox=x*16+(16-k.w)/2,oz=z*16+2;
     var rel=TritonOutposts.terminalOffset(k);
     for(int y=l.getMinY();y<l.getMaxY();y++){
       var p=new BlockPos(ox+rel.getX(),y,oz+rel.getZ());
       var expected=k==TritonOutposts.Kind.RELAY?TritonOutposts.RELAY.get():TritonOutposts.LAB.get();
       if(!l.getBlockState(p).is(expected))continue;
       var origin=p.offset(-rel.getX(),-rel.getY(),-rel.getZ());
       require(l.getBlockEntity(origin.offset(TritonOutposts.chestOffset(k))) instanceof ChestBlockEntity,"Loot cabinet missing");
       var chest=(ChestBlockEntity)l.getBlockEntity(origin.offset(TritonOutposts.chestOffset(k)));
       require(l.getBlockState(origin.offset(k.w/2,1,k.d-1)).is(Blocks.IRON_DOOR),"Door missing");
       require(l.getBlockState(origin.offset(k.w/2+1,2,k.d)).is(Blocks.STONE_BUTTON),"Button missing");
       require(l.getBlockState(origin.offset(k.w/2+1,2,k.d-2)).is(Blocks.STONE_BUTTON),"Interior button missing");
       Map<String,Integer> loot=new HashMap<>();
       for(int i=0;i<chest.getContainerSize();i++){var s=chest.getItem(i);if(!s.isEmpty())loot.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),Integer::sum);}
       if(k==TritonOutposts.Kind.RELAY){
          require(l.getBlockState(p).getValue(TritonOutposts.ACTIVE),"Relay not readable");
          require(TritonOutpostsGameTest.lootAllowed(k,loot),"Relay loot "+loot);
       }else{
          boolean active=l.getBlockState(p).getValue(TritonOutposts.ACTIVE);
          if(active)require(chest.isEmpty(),"Reopened chest refilled");
          else{
            require(TritonOutpostsGameTest.lootAllowed(k,loot),"Lab loot "+loot);
            var copper=new ItemStack(Items.COPPER_INGOT,2);
            require(TritonOutposts.Terminal.restore(l,p,copper,false)&&copper.getCount()==1,"Restore");
            require(!TritonOutposts.Terminal.restore(l,p,copper,false)&&copper.getCount()==1,"Reread charged");
            chest.clearContent();chest.setChanged();
          }
       }
       found.put(k,origin);LOG.info("TRITON_OUTPOSTS FOUND seed={} kind={} origin={} terminal={} attempt={} loot={}",l.getSeed(),k,origin,p,attempts.get(k),loot);
       break;
     }
     if(found.size()==TritonOutposts.Kind.values().length){LOG.info("TRITON_OUTPOSTS PASS natural structures seed={}",l.getSeed());return;}
   }
   throw new IllegalStateException("Missing outposts seed="+l.getSeed()+" found="+found+" attempts="+attempts);
 }
}
