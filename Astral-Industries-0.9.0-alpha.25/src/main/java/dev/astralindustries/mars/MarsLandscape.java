package dev.astralindustries.mars;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** After native relief and ore generation; never changes heights except sparse decorative rocks. */
public final class MarsLandscape extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
 static {TYPES.register("mars_landscape",MarsLandscape::new);}
 public static void register(IEventBus bus){TYPES.register(bus);}
 private MarsLandscape(){super(NoneFeatureConfiguration.CODEC);}
 static long mix(long seed,int x,int z){long n=seed^((long)x*341873128712L)^((long)z*132897987541L);n^=n>>>33;n*=0xff51afd7ed558ccdL;n^=n>>>33;n*=0xc4ceb9fe1a85ec53L;return n^(n>>>33);}
 static double unit(long n){return (n>>>11)*0x1.0p-53;}
 static double field(long seed,int x,int z,int period){int gx=Math.floorDiv(x,period),gz=Math.floorDiv(z,period);double fx=Math.floorMod(x,period)/(double)period,fz=Math.floorMod(z,period)/(double)period;fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);double a=unit(mix(seed,gx,gz)),b=unit(mix(seed,gx+1,gz)),c=unit(mix(seed,gx,gz+1)),d=unit(mix(seed,gx+1,gz+1));return (a+(b-a)*fx)*(1-fz)+(c+(d-c)*fx)*fz;}
  static int material(long seed,int x,int y,int z,int slope,boolean basalt){
  double v=.68*field(seed^0x4d41525344555354L,x,z,49)+.24*field(seed^0x41454f4c49414eL,x,z,17)+.08*field(seed^0x47455241494eL,x,z,6);
  double jitter=(unit(mix(seed^0x454447454d415253L,x,z))-.5)*.075;
  double rockField=field(seed^0x4d41525342415341L,x,z,23)+jitter;
  // Slope strata take priority; dark rock is a weathered pocket, not a blanket over all basalt.
  if(slope>=2||(slope>=1&&Math.floorMod(y,7)<3))return 2;
  if((basalt&&rockField>.70)||(v<.22&&rockField>.54))return 3;
  if(v+jitter>.64)return 1;
  return 0;
 }
 static boolean rock(long seed,int x,int z,int slope){double patch=field(seed^0x524544524f434bL,x,z,30);return slope<=1&&unit(mix(seed^0x424f554c444552L,x,z))<(patch>.67?.035:patch>.43?.013:.002);}
 static boolean natural(BlockState s){return s.is(Blocks.RED_TERRACOTTA)||s.is(Blocks.RED_SAND)||s.is(Blocks.BASALT);}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var l=ctx.level();if(FlightSite.at(l.getLevel())!=FlightSite.MARS)return false;
  int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15;long seed=l.getSeed();
  // Same conservative structure margin as relief, tested per column rather than per entire chunk.
  // The existing rectangular landing and all structure candidates remain protected.
  var centers=new java.util.ArrayList<BlockPos>();var sets=l.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
  for(String id:java.util.List.of("mars_ancient_excavation","mars_industrial_colony","mars_canyon_observatory","mars_research_station")){
   var set=sets.get(ResourceKey.create(Registries.STRUCTURE_SET,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,id))).orElse(null);
   if(set==null||!(set.value().placement() instanceof RandomSpreadStructurePlacement placement))return false;
   int spacing=placement.spacing(),cx=Math.floorDiv(x0>>4,spacing),cz=Math.floorDiv(z0>>4,spacing);
   for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){var c=placement.getPotentialStructureChunk(seed,(cx+dx)*spacing,(cz+dz)*spacing);centers.add(new BlockPos(c.getMiddleBlockX(),0,c.getMiddleBlockZ()));}
  }
  int sx=Math.floorDiv(x0,SurveyTarget.REGION),sz=Math.floorDiv(z0,SurveyTarget.REGION);
  var surveys=new java.util.ArrayList<BlockPos>();for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)surveys.add(SurveyTarget.MARS.siteCenter(seed,sx+dx,sz+dz));
  int[][] top=new int[16][16];for(int i=0;i<16;i++)for(int j=0;j<16;j++)top[i][j]=l.getHeight(Heightmap.Types.WORLD_SURFACE,x0+i,z0+j)-1;
  boolean changed=false;
  for(int i=0;i<16;i++)for(int j=0;j<16;j++){
   int x=x0+i,z=z0+j,y=top[i][j];if(y<=l.getMinY()+3||y>=l.getMaxY()-2)continue;final int xx=x,zz=z;if(Math.abs((long)x)<=128&&Math.abs((long)z)<=128)continue;if(centers.stream().anyMatch(p->Math.abs((long)p.getX()-xx)<=80&&Math.abs((long)p.getZ()-zz)<=80))continue;if(surveys.stream().anyMatch(p->Math.abs((long)p.getX()-xx)<=12&&Math.abs((long)p.getZ()-zz)<=12))continue;
   var at=new BlockPos(x,y,z);var old=l.getBlockState(at);if(!natural(old)||!l.getBlockState(at.above()).isAir())continue;
   int slope=0,drop=0;for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){int adjacent=top[Math.clamp(i+dx,0,15)][Math.clamp(j+dz,0,15)];slope=Math.max(slope,Math.abs(y-adjacent));drop=Math.max(drop,y-adjacent);}
   int type=material(seed,x,y,z,slope,old.is(Blocks.BASALT));var state=switch(type){case 1->MarsDecor.DUST.get().defaultBlockState();case 2->MarsDecor.STRATUM.get().defaultBlockState();case 3->MarsDecor.BASALT.get().defaultBlockState();default->MarsDecor.REGOLITH.get().defaultBlockState();};
   l.setBlock(at,state,2);changed=true;
   // Only exposed existing cliff faces; never cut, fill, or replace exposed ores.
   for(int depth=1;depth<=Math.min(6,drop);depth++){var q=at.below(depth);if(l.getBlockState(q).is(Blocks.RED_TERRACOTTA))l.setBlock(q,MarsDecor.STRATUM.get().defaultBlockState(),2);}
   if(rock(seed,x,z,slope))l.setBlock(at.above(),MarsDecor.BOULDER.get().defaultBlockState().setValue(LunarDecor.BoulderBlock.FORM,Math.floorMod(mix(seed^0x464f524d4d415253L,x,z),16)),2);
  }
  return changed;
 }
}