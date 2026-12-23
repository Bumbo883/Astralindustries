package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonVaultNaturalQa {
 static boolean pending;
 static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(TritonVaultNaturalQa.class);
 @SubscribeEvent static void start(ServerStartedEvent e){pending=Boolean.getBoolean("astral.qa.vault");}
 @SubscribeEvent static void tick(ServerTickEvent.Post e){if(!pending)return;pending=false;try{scan(e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.TRITON.dimension())));}catch(Throwable t){LOG.error("TRITON_VAULT_NATURAL FAIL",t);}finally{e.getServer().halt(false);}}
 static void require(boolean v,String s){if(!v)throw new IllegalStateException(s);}
 static void scan(ServerLevel l){
   var h=l.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(TritonVaultStructure.KEY).orElseThrow();
   var pair=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(h),BlockPos.ZERO,8,false);
   require(pair!=null,"No structure located");
   var pos=pair.getFirst();
   var start=l.getChunk(pos.getX()>>4,pos.getZ()>>4).getStartForStructure(h.value());
   require(start!=null&&start.isValid(),"Structure start not present: "+pos);
   var b=start.getBoundingBox();var o=new BlockPos(b.minX()+16,b.minY()+1,b.minZ()+15);
   for(int cx=b.minX()>>4;cx<=b.maxX()>>4;cx++)for(int cz=b.minZ()>>4;cz<=b.maxZ()>>4;cz++)l.getChunk(cx,cz);
   LOG.info("TRITON_VAULT_ORIGIN seed={} x={} y={} z={} bbox={}",l.getSeed(),o.getX(),o.getY(),o.getZ(),b);
   var gate=TritonVaultStructure.access(o);
   boolean opened=VaultSecurity.opened(l,gate);
   int shell=0;
   for(int x=-8;x<=8;x++)for(int z=-14;z<=-6;z++)for(int y=0;y<=6;y++){
      if(x!=-8&&x!=8&&z!=-14&&z!=-6&&y!=0&&y!=6)continue;
      var q=o.offset(x,y,z);
      if(opened&&z==-6&&Math.abs(x)<=1&&y>=1&&y<=3){require(l.getBlockState(q).isAir(),"Reopened gate intact");continue;}
      require(l.getBlockState(q).getDestroySpeed(l,q)<0,"Missing protected shell "+q+" "+l.getBlockState(q));shell++;
   }
   for(int z=-4;z<=8;z++)for(int x=-1;x<=1;x++)for(int y=1;y<=2;y++)require(l.getBlockState(o.offset(x,y,z)).isAir(),"Corridor blocked at "+o.offset(x,y,z));
   for(int z=17;z<=34;z++){
      int py=Math.max(0,Math.min(15,z-19)),px=(int)Math.round(4*Math.sin((z-17)*0.14));
      require(l.getBlockState(o.offset(px,py,z)).is(Blocks.SMOOTH_STONE),"Ravine path floor "+o.offset(px,py,z));
      require(l.getBlockState(o.offset(px,py+1,z)).isAir(),"Ravine path clearance "+o.offset(px,py+1,z));
   }
   for(var q:TritonVaultStructure.chests(o)){
      if(!opened)require(l.getBlockState(q).is(VaultSecurity.SEALED_CABINET.get())&&l.getBlockEntity(q)==null,"Unopened vault must have sealed cabinet "+q);
      else if(Boolean.getBoolean("astral.qa.vaultReopen"))require(l.getBlockEntity(q) instanceof ChestBlockEntity chest&&chest.isEmpty(),"Loot regenerated after reload");
   }
   if(Boolean.getBoolean("astral.qa.vaultOpen")&&!opened){
      var c=new ItemStack(AstralContent.BASIC_CIRCUIT.get(),2);var n=new ItemStack(TritonResources.FROZEN_NITROGEN.get(),3);
      require(VaultSecurity.restore(l,VaultSecurity.control(gate),c,false)&&c.getCount()==1,"Control");require(VaultSecurity.restore(l,VaultSecurity.cooling(gate),n,false)&&n.getCount()==1,"Cooling");require(!VaultSecurity.open(l,gate),"Guard required");
      require(VaultSecurity.ensureGuard(l,gate),"Guard spawned");
      if(l.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL){
         var list=l.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(VaultSecurity.guard(gate)).inflate(16),m->m.entityTags().contains(VaultSecurity.guardTag(gate)));
         require(list.size()==1&&list.getFirst().species()==dev.astralindustries.fauna.PlanetSpecies.VAULT_CUSTODIAN,"Custodian count");list.getFirst().hurtServer(l,l.damageSources().genericKill(),1000);
      }
      require(VaultSecurity.open(l,gate),"Open after guard");
      for(var q:TritonVaultStructure.chests(o)){
         require(l.getBlockEntity(q) instanceof ChestBlockEntity,"Loot chest missing");
         var chest=(ChestBlockEntity)l.getBlockEntity(q);
         var loot=TritonOutpostsGameTest.contents(chest);require(!loot.isEmpty(),"Empty loot");LOG.info("TRITON_VAULT_LOOT {} {}",q,loot);
         chest.clearContent();chest.setChanged();
      }
      require(VaultSecurity.open(l,gate),"Reread");
      for(var q:TritonVaultStructure.chests(o))require(((ChestBlockEntity)l.getBlockEntity(q)).isEmpty(),"Loot refilled on reread");
   }
   LOG.info("TRITON_VAULT_NATURAL PASS seed={} shell={} open={} path and loot confirmed",l.getSeed(),shell,VaultSecurity.opened(l,gate));
 }
}
