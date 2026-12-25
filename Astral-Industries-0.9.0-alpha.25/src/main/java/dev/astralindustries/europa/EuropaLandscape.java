package dev.astralindustries.europa;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.worldgen.IcyMoonReliefFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Post-relief surface art: preserve all functional ice, ores, water and protected routes. */
public final class EuropaLandscape extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
 static {TYPES.register("europa_landscape",EuropaLandscape::new);}
 public static void register(IEventBus bus){TYPES.register(bus);}
 private EuropaLandscape(){super(NoneFeatureConfiguration.CODEC);}
 public static long mix(long seed,int x,int z){long n=seed^((long)x*341873128712L)^((long)z*132897987541L);n^=n>>>33;n*=0xff51afd7ed558ccdL;n^=n>>>33;n*=0xc4ceb9fe1a85ec53L;return n^(n>>>33);}
 private static double unit(long n){return (n>>>11)*0x1.0p-53;}
 private static double field(long seed,int x,int z,int period){int gx=Math.floorDiv(x,period),gz=Math.floorDiv(z,period);double fx=Math.floorMod(x,period)/(double)period,fz=Math.floorMod(z,period)/(double)period;fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);double a=unit(mix(seed,gx,gz)),b=unit(mix(seed,gx+1,gz)),c=unit(mix(seed,gx,gz+1)),d=unit(mix(seed,gx+1,gz+1));return(a+(b-a)*fx)*(1-fz)+(c+(d-c)*fx)*fz;}
 private static int hdist(int x,int z,int cx,int cz){int dx=Math.max(0,Math.max(cx*16-x,x-cx*16-15)),dz=Math.max(0,Math.max(cz*16-z,z-cz*16-15));return Math.max(dx,dz);}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var l=ctx.level();if(FlightSite.at(l.getLevel())!=FlightSite.EUROPA)return false;
  int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15,cx=x0>>4,cz=z0>>4;long seed=l.getSeed();
  if(IcyMoonReliefFeature.europaProtectedChunk(seed,cx,cz))return false;
  var guarded=new java.util.ArrayList<BlockPos>();for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)if(IcyMoonReliefFeature.europaProtectedChunk(seed,cx+dx,cz+dz))guarded.add(new BlockPos(cx+dx,0,cz+dz));
  var surveys=new java.util.ArrayList<BlockPos>();int sx=Math.floorDiv(x0,SurveyTarget.REGION),sz=Math.floorDiv(z0,SurveyTarget.REGION);
  for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)surveys.add(SurveyTarget.EUROPA.siteCenter(seed,sx+dx,sz+dz));
  var fractures=IcyMoonReliefFeature.europaFractures(seed);
  int[][] top=new int[16][16];for(int i=0;i<16;i++)for(int j=0;j<16;j++)top[i][j]=l.getHeight(Heightmap.Types.WORLD_SURFACE,x0+i,z0+j)-1;
  boolean changed=false;
  for(int i=0;i<16;i++)for(int j=0;j<16;j++){
   int x=x0+i,z=z0+j,y=top[i][j];if(y<=l.getMinY()+3||y>=l.getMaxY()-2)continue;
   if(Math.abs((long)x)<=96&&Math.abs((long)z)<=96)continue;
   if(guarded.stream().anyMatch(q->hdist(x,z,q.getX(),q.getZ())<=4))continue;
   if(surveys.stream().anyMatch(q->Math.abs((long)q.getX()-x)<=16&&Math.abs((long)q.getZ()-z)<=16))continue;
   var at=new BlockPos(x,y,z);var state=l.getBlockState(at);
   if(!EuropaDecor.nativeIce(state)||!l.getBlockState(at.above()).isAir()||!l.getFluidState(at).isEmpty())continue;
   int slope=0,drop=0;for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){int near=top[Math.clamp(i+dx,0,15)][Math.clamp(j+dz,0,15)];slope=Math.max(slope,Math.abs(near-y));drop=Math.max(drop,y-near);}
   double pattern=field(seed^0x4555524f50414652L,x,z,36);
   int profile=fractures.profile(x,z);
   // Never replace the fuel/oxygen ingredient or any ore. Pale ice art retains physical behavior.
   if(!state.is(Machines.EUROPA_ICE.get())){
    var next=profile<0&&pattern>.14?EuropaDecor.BAND.get().defaultBlockState():
      slope>=2||profile>=2&&pattern>.42?EuropaDecor.STRATA.get().defaultBlockState():
      pattern>.48?EuropaDecor.FROST.get().defaultBlockState():state.is(Blocks.SNOW_BLOCK)?state:EuropaDecor.STRATA.get().defaultBlockState();
    if(!state.equals(next)){l.setBlock(at,next,2);changed=true;}
    // Only existing exposed vanilla ice, not original Europa Ice, buried resources or fluid walls.
    if(drop>1&&slope>=2)for(int depth=1;depth<=Math.min(drop-1,4);depth++){
     var q=at.below(depth);var s=l.getBlockState(q);
     if(s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)){l.setBlock(q,EuropaDecor.STRATA.get().defaultBlockState(),2);changed=true;}
    }
   }
   double rocks=field(seed^0x524f434b494345L,x,z,27);
   if(slope<=1&&profile>=0&&unit(mix(seed^0x424f554c444552L,x,z))<(rocks>.6?.026:rocks>.4?.009:.001)){
    l.setBlock(at.above(),EuropaDecor.BOULDER.get().defaultBlockState().setValue(LunarDecor.BoulderBlock.FORM,Math.floorMod(mix(seed^0x4555524f5041464fL,x,z),16)),2);changed=true;
   }
  }return changed;
 }
}

