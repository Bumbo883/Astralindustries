package dev.astralindustries.industrial;
import dev.astralindustries.orbit.SurveyTarget;
import net.minecraft.core.BlockPos;
/** New terrain only; legacy anchors and all asterite veins remain intact. */
public final class TritonPopulation {
 private TritonPopulation(){}
 public static final int MIN_OUTPOST_GAP=112, MIN_MARKER_GAP=80, MIN_VAULT_GAP=96;
 static boolean baseAllowed(int cx,int cz,TritonOutposts.Kind k){
   int rx=Math.floorDiv(cx,k.region),rz=Math.floorDiv(cz,k.region);
   int parity=k==TritonOutposts.Kind.RELAY?0:1;
   return Math.floorMod(rx,2)==parity&&Math.floorMod(rz,2)==parity;
 }
 static boolean allowed(long seed,int cx,int cz,TritonOutposts.Kind kind){
   if(!baseAllowed(cx,cz,kind))return false;
   if(kind==TritonOutposts.Kind.LAB){
      for(int dx=-7;dx<=7;dx++)for(int dz=-7;dz<=7;dz++){
       if(256L*(dx*dx+dz*dz)>=MIN_OUTPOST_GAP*MIN_OUTPOST_GAP)continue;
       int x=cx+dx,z=cz+dz;
       if(baseAllowed(x,z,TritonOutposts.Kind.RELAY)&&TritonOutposts.raw(seed,x,z,TritonOutposts.Kind.RELAY)
         &&TritonOutposts.legacyCandidate(seed,x,z)==TritonOutposts.Kind.RELAY)return false;
      }
   }return true;
 }
 public static boolean markerRegion(int rx,int rz){return Math.floorMod(rx,3)==1&&Math.floorMod(rz,3)==1;}
 public static boolean visibleSurvey(long seed,BlockPos p){
   if(!markerRegion(Math.floorDiv(p.getX(),SurveyTarget.REGION),Math.floorDiv(p.getZ(),SurveyTarget.REGION)))return false;
   return awayFromOutposts(seed,p.getX(),p.getZ(),MIN_MARKER_GAP);
 }
 static boolean awayFromOutposts(long seed,int x,int z,int radius){
   int cx=x>>4,cz=z>>4,n=(radius+15)/16+1;long rr=(long)radius*radius;
   for(int dx=-n;dx<=n;dx++)for(int dz=-n;dz<=n;dz++){
     int a=cx+dx,c=cz+dz;long px=(long)a*16+8-x,pz=(long)c*16+8-z;
     if(px*px+pz*pz<rr&&TritonOutposts.candidate(seed,a,c)!=null)return false;
   }return true;
 }
 static boolean vaultAllowed(long seed,int x,int z){
   if(((Math.floorDiv(x,22*16)+Math.floorDiv(z,22*16))&1)!=0)return false;
   if(!awayFromOutposts(seed,x,z,MIN_VAULT_GAP))return false;
   int rx=Math.floorDiv(x,SurveyTarget.REGION),rz=Math.floorDiv(z,SurveyTarget.REGION);
   for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
      var p=SurveyTarget.TRITON.siteCenter(seed,rx+a,rz+b);
      long dx=(long)p.getX()-x,dz=(long)p.getZ()-z;
      if(dx*dx+dz*dz<MIN_VAULT_GAP*MIN_VAULT_GAP&&visibleSurvey(seed,p))return false;
   }return true;
 }
}