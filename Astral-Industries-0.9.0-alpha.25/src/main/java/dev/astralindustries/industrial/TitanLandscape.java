package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.orbit.SurveyTarget;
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
/** Post-decoration surface art. No alteration of existing chunks, functional blocks, fluids or ores. */
public final class TitanLandscape extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
 static{TYPES.register("titan_landscape",TitanLandscape::new);}
 public static void register(IEventBus bus){TYPES.register(bus);}
 private TitanLandscape(){super(NoneFeatureConfiguration.CODEC);}
 private static double unit(long n){return(n>>>11)*0x1.0p-53;}
 private static long hash(long seed,int x,int z){return dev.astralindustries.europa.EuropaLandscape.mix(seed,x,z);}
 private static double field(long seed,int x,int z,int span){
  int gx=Math.floorDiv(x,span),gz=Math.floorDiv(z,span);double fx=Math.floorMod(x,span)/(double)span,fz=Math.floorMod(z,span)/(double)span;
  fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);
  double a=unit(hash(seed,gx,gz)),b=unit(hash(seed,gx+1,gz)),c=unit(hash(seed,gx,gz+1)),d=unit(hash(seed,gx+1,gz+1));
  return(a+(b-a)*fx)*(1-fz)+(c+(d-c)*fx)*fz;
 }
 private static boolean soil(BlockState s){return s.is(Blocks.BROWN_TERRACOTTA)||s.is(Blocks.ORANGE_TERRACOTTA)||s.is(Blocks.RED_TERRACOTTA);}
 private static boolean survey(long seed,int cx,int cz){
  int rx=Math.floorDiv(cx*16+8,SurveyTarget.REGION),rz=Math.floorDiv(cz*16+8,SurveyTarget.REGION);
  for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
   var s=SurveyTarget.TITAN.siteCenter(seed,rx+a,rz+b);
   if((s.getX()>>4)==cx&&(s.getZ()>>4)==cz)return true;
  }return false;
 }
 private static boolean protectedChunk(long seed,int cx,int cz){
  return TitanDepotFeature.candidate(seed,cx,cz)||TitanMethaneLakeFeature.isCandidate(seed,cx,cz)||TitanChemicalPocket.isCandidate(seed,cx,cz)||survey(seed,cx,cz);
 }
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var l=ctx.level();if(FlightSite.at(l.getLevel())!=FlightSite.TITAN)return false;
  int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15,cx=x0>>4,cz=z0>>4;long seed=l.getSeed();
  // No touching the depot or prospecting chunk. Natural lake and chemical rim can be recolored only.
  if(TitanDepotFeature.candidate(seed,cx,cz))return false;
  boolean fixed=protectedChunk(seed,cx,cz); var marker=SurveyTarget.TITAN.siteCenter(seed,Math.floorDiv(x0+8,SurveyTarget.REGION),Math.floorDiv(z0+8,SurveyTarget.REGION));boolean[][] guards=new boolean[3][3];
  for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)guards[a+1][b+1]=protectedChunk(seed,cx+a,cz+b);
  int[][] top=new int[16][16];for(int i=0;i<16;i++)for(int j=0;j<16;j++)top[i][j]=l.getHeight(Heightmap.Types.WORLD_SURFACE,x0+i,z0+j)-1;
  boolean changed=false;
  for(int i=0;i<16;i++)for(int j=0;j<16;j++){
   int x=x0+i,z=z0+j,y=top[i][j];if(y<l.getMinY()+4||y>=l.getMaxY()-6)continue;
   if(survey(seed,cx,cz)&&Math.abs(marker.getX()-x)<=4&&Math.abs(marker.getZ()-z)<=4)continue; var at=new BlockPos(x,y,z);var st=l.getBlockState(at);
   if(!soil(st)||!l.getBlockState(at.above()).isAir()||!l.getFluidState(at).isEmpty())continue;
   int slope=0,drop=0;for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){int n=top[Math.clamp(i+a,0,15)][Math.clamp(j+b,0,15)];slope=Math.max(slope,Math.abs(n-y));drop=Math.max(drop,y-n);}
   double broad=field(seed^0x544954414eL,x,z,42),detail=field(seed^0x44554e45L,x,z,18);
   double ridge=.5+.5*Math.sin((x*.055+z*.105)+4*field(seed^0x5249444745L,x,z,85));
   var next=slope>=3?TitanDecor.STRATA.get().defaultBlockState():broad<.19&&detail<.60?TitanDecor.CRUST.get().defaultBlockState():ridge>.55||detail>.66?TitanDecor.DUNE.get().defaultBlockState():TitanDecor.SEDIMENT.get().defaultBlockState();
   l.setBlock(at,next,2);changed=true;
   if(!fixed&&drop>1)for(int d=1;d<=Math.min(4,drop-1);d++){var p=at.below(d);if(soil(l.getBlockState(p)))l.setBlock(p,TitanDecor.STRATA.get().defaultBlockState(),2);}
   boolean protect=fixed||(Math.abs((long)x)<96&&Math.abs((long)z)<96);
   for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)if(guards[a+1][b+1]&&Math.max(Math.max(a*16-i,i-(a*16+15)),Math.max(b*16-j,j-(b*16+15)))<=5)protect=true;
   if(protect)continue;
   // Smooth low aeolian relief; do not carve or replace existing stones and ores.
   int add=slope<=1?(int)Math.floor(Math.max(0,ridge-.48)*6*Math.max(0,Math.min(1,(broad-.25)*2))):0;
   for(int d=1;d<=add;d++){var p=at.above(d);if(!l.getBlockState(p).isAir())break;l.setBlock(p,TitanDecor.DUNE.get().defaultBlockState(),2);}
   if(add==0&&slope<=2&&unit(hash(seed^0x424f554cL,x,z))<(broad<.4?.019:.004))l.setBlock(at.above(),TitanDecor.BOULDER.get().defaultBlockState().setValue(LunarDecor.BoulderBlock.FORM,Math.floorMod(hash(seed^0x464f524dL,x,z),16)),2);
  }return changed;
 }
}