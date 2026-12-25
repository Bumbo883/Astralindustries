package dev.astralindustries.industrial;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
/** Optional Echoes of Ice expedition. No travel unlock gates. */
public final class TritonJourney {
 public static final int RELAY=1,RESEARCH=2,SYSTEMS=4,VAULT=8,MAIN=15;
 private TritonJourney(){}
 private static Component msg(String k,Object...a){return Component.translatable("message.astral_industries.triton_journey_"+k,a);}
 public static boolean complete(Player p,int bit){
   if(FlightSite.at(p.level())!=FlightSite.TRITON||!OrbitalProgress.completeTriton(p,bit))return false;
   p.sendSystemMessage(msg("recorded",msg(label(bit))));return true;
 }
 static String label(int bit){return switch(bit){case RELAY->"relay";case RESEARCH->"research";case SYSTEMS->"systems";default->"vault";};}
 public static int next(int mask){for(int bit:new int[]{RELAY,RESEARCH,SYSTEMS,VAULT})if((mask&bit)==0)return bit;return 0;}
 static BlockPos realTerminal(ServerLevel l,int cx,int cz,TritonOutposts.Kind k){
   if(l.getChunkSource().getChunkNow(cx,cz)==null)return null;
   int ox=cx*16+(16-k.w)/2,oz=cz*16+2;
   var a=new BlockPos(ox,0,oz).offset(TritonOutposts.terminalOffset(k));
   int h=l.getHeight(Heightmap.Types.WORLD_SURFACE,a.getX(),a.getZ());
   for(int y=h-18;y<=h+1;y++){var q=a.atY(y);if(l.getBlockState(q).is((k==TritonOutposts.Kind.RELAY?TritonOutposts.RELAY:TritonOutposts.LAB).get()))return q;}
   return null;
 }
 static BlockPos nearestOutpost(ServerLevel l,BlockPos origin,TritonOutposts.Kind k){
   int cx=origin.getX()>>4,cz=origin.getZ()>>4;BlockPos best=null;double bd=Double.MAX_VALUE;
   for(int radius:new int[]{42,84,126}){
   for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
     int x=cx+dx,z=cz+dz;
     if(!TritonOutposts.raw(l.getSeed(),x,z,k))continue;
     var legacy=TritonOutposts.legacyCandidate(l.getSeed(),x,z);
     if(legacy!=k)continue;
     BlockPos a=new BlockPos(x*16+8,0,z*16+8);
     if(!l.getWorldBorder().isWithinBounds(a))continue;
     if(l.getChunkSource().getChunkNow(x,z)!=null){a=realTerminal(l,x,z,k);if(a==null)continue;}
     else if(TritonOutposts.candidate(l.getSeed(),x,z)!=k)continue;
     double xx=(long)a.getX()-origin.getX(),zz=(long)a.getZ()-origin.getZ(),dist=xx*xx+zz*zz;
     if(dist<bd){bd=dist;best=a;}
   }if(best!=null)return best;
   }return null;
 }
 static void hint(Player p,BlockPos a){
    if(a==null){p.sendSystemMessage(msg("unlocated"));return;}
    int n=96,x=Math.floorDiv(a.getX(),n)*n,z=Math.floorDiv(a.getZ(),n)*n;
    p.sendSystemMessage(msg("region",x,x+n-1,z,z+n-1));
 }
 public static void guide(ServerLevel l,Player p){
   if(FlightSite.at(l)!=FlightSite.TRITON)return;
   int mask=OrbitalProgress.tritonBitmask(p),goal=next(mask);
   if(goal==0){p.sendSystemMessage(msg("complete"));return;}
   p.sendSystemMessage(msg("progress",Integer.bitCount(mask&MAIN),msg(label(goal))));
   if(!l.structureManager().shouldGenerateStructures()){p.sendSystemMessage(msg("unlocated"));return;}
   if(goal==RELAY||goal==RESEARCH){hint(p,nearestOutpost(l,p.blockPosition(),goal==RELAY?TritonOutposts.Kind.RELAY:TritonOutposts.Kind.LAB));return;}
   var h=l.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(TritonVaultStructure.KEY).orElse(null);
   if(h==null){hint(p,null);return;}
   var pos=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(h),p.blockPosition(),12,false);
   hint(p,pos==null?null:pos.getFirst());
   p.sendSystemMessage(msg(goal==SYSTEMS?"systems_hint":"vault_hint"));
 }
}