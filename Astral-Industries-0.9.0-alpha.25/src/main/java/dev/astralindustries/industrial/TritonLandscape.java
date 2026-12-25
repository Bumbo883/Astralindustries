package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Post-decoration, dry terrain material and faceted loose rocks. Protect all gameplay landmarks. */
public final class TritonLandscape extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
 static{TYPES.register("triton_landscape",TritonLandscape::new);}
 public static void register(IEventBus bus){TYPES.register(bus);}
 private TritonLandscape(){super(NoneFeatureConfiguration.CODEC);}
 private static long hash(long seed,int x,int z){return dev.astralindustries.europa.EuropaLandscape.mix(seed,x,z);}
 private static double unit(long n){return(n>>>11)*0x1.0p-53;}
 private static double field(long seed,int x,int z,int span){
  int gx=Math.floorDiv(x,span),gz=Math.floorDiv(z,span);double fx=Math.floorMod(x,span)/(double)span,fz=Math.floorMod(z,span)/(double)span;
  fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);
  double a=unit(hash(seed,gx,gz)),b=unit(hash(seed,gx+1,gz)),c=unit(hash(seed,gx,gz+1)),d=unit(hash(seed,gx+1,gz+1));
  return(a+(b-a)*fx)*(1-fz)+(c+(d-c)*fx)*fz;
 }
 static boolean originalIce(BlockState s){return s.is(Blocks.BLUE_ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.SNOW_BLOCK)||s.is(Machines.TRITON_GLACIAL_ICE.get());}
 static boolean reserved(long seed,int cx,int cz){
  if(TritonOutposts.candidate(seed,cx,cz)!=null||TritonResources.candidate(seed,cx,cz)!=null)return true;
  var p=SurveyTarget.TRITON.siteCenter(seed,Math.floorDiv(cx*16+8,SurveyTarget.REGION),Math.floorDiv(cz*16+8,SurveyTarget.REGION));
  return (p.getX()>>4)==cx&&(p.getZ()>>4)==cz;
 }
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var l=ctx.level();if(FlightSite.at(l.getLevel())!=FlightSite.TRITON)return false;
  int cx=ctx.origin().getX()>>4,cz=ctx.origin().getZ()>>4,x0=cx*16,z0=cz*16;long seed=l.getSeed();
  boolean vault=TritonVaultStructure.reserved(l,cx,cz);
  boolean fixed=vault||reserved(seed,cx,cz);
  var marker=SurveyTarget.TRITON.siteCenter(seed,Math.floorDiv(x0+8,SurveyTarget.REGION),Math.floorDiv(z0+8,SurveyTarget.REGION));
  var outpost=TritonOutposts.candidate(seed,cx,cz);
  var resource=TritonResources.candidate(seed,cx,cz);
  int[][] top=new int[16][16];for(int a=0;a<16;a++)for(int b=0;b<16;b++)top[a][b]=l.getHeight(Heightmap.Types.WORLD_SURFACE,x0+a,z0+b)-1;
  var highlands=dev.astralindustries.worldgen.IcyMoonReliefFeature.tritonHighlands(seed);
  boolean changed=false;
  for(int a=0;a<16;a++)for(int b=0;b<16;b++){
   int x=x0+a,z=z0+b,y=top[a][b];if(y<l.getMinY()+6||y>l.getMaxY()-6)continue;
   // Preserve actual functional footprints, not entire square chunks of unused natural terrain.
   if(Math.abs(x-marker.getX())<=4&&Math.abs(z-marker.getZ())<=4)continue;
   if(resource!=null&&Math.abs(a-8)<=3&&Math.abs(b-8)<=3)continue;
   if(outpost!=null){int ox=(16-outpost.w)/2;if(a>=ox-1&&a<=ox+outpost.w&&b>=1&&b<=outpost.d+5)continue;}
   var p=new BlockPos(x,y,z);var old=l.getBlockState(p);
   if(!originalIce(old)||!l.getBlockState(p.above()).isAir()||!l.getFluidState(p).isEmpty())continue;
   int slope=0,drop=0;for(int da=-1;da<=1;da++)for(int db=-1;db<=1;db++){
    int n=top[Math.clamp(a+da,0,15)][Math.clamp(b+db,0,15)];slope=Math.max(slope,Math.abs(n-y));drop=Math.max(drop,y-n);
   }
   double broad=field(seed^0x545249544f4eL,x,z,48),detail=field(seed^0x46524f5354L,x,z,13);
   int elevation=highlands.profile(x,z);double band=.5+.5*Math.sin(y*.48+.6*Math.sin(x*.08+z*.03)+2*field(seed^37,x,z,72));
   BlockState next;
   if(old.is(Blocks.SNOW_BLOCK))next=TritonDecor.FROST.get().defaultBlockState();
   else if((slope>=2||elevation>=18)&&broad<.24&&band>.50)next=TritonDecor.DARK.get().defaultBlockState();
   else if(elevation>=10&&(slope>=2||band>.62))next=TritonDecor.STRATA.get().defaultBlockState();
   else if(detail>.07)next=TritonDecor.ICE.get().defaultBlockState();
   else next=old; // retain scattered original ice
   if(!next.equals(old)){l.setBlock(p,next,2);changed=true;}
   if(drop>=2&&!fixed&&!old.is(Blocks.SNOW_BLOCK))for(int i=1;i<=Math.min(3,drop);i++){
     var side=p.below(i);var at=l.getBlockState(side);if(at.is(Blocks.BLUE_ICE)||at.is(Blocks.PACKED_ICE)||at.is(Machines.TRITON_GLACIAL_ICE.get()))l.setBlock(side,((band>.62&&broad<.35)?TritonDecor.DARK:TritonDecor.STRATA).get().defaultBlockState(),2);
   }
   boolean safe=!fixed&&Math.max(Math.abs((long)x),Math.abs((long)z))>144;
   if(safe&&slope<=2&&elevation<23&&unit(hash(seed^0x424f554cL,x,z))<(broad<.34?.022:.003)){
     l.setBlock(p.above(),TritonDecor.BOULDER.get().defaultBlockState().setValue(LunarDecor.BoulderBlock.FORM,Math.floorMod(hash(seed^0x464f524dL,x,z),16)),2);changed=true;
   }
  }
  return changed;
 }
}