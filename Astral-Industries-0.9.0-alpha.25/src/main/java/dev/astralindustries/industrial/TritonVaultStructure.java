package dev.astralindustries.industrial;
import com.mojang.serialization.MapCodec;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import java.util.Optional;
import java.util.Map;
import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Multi-chunk structure, with per-chunk clipping so earlier generated chunks are never rewritten. */
public final class TritonVaultStructure extends Structure {
 static final MapCodec<TritonVaultStructure> CODEC=simpleCodec(TritonVaultStructure::new);
 static final ResourceKey<Structure> KEY=ResourceKey.create(Registries.STRUCTURE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"triton_research_complex"));
 private static final DeferredRegister<StructureType<?>> TYPES=DeferredRegister.create(Registries.STRUCTURE_TYPE,AstralIndustries.MOD_ID);
 private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,AstralIndustries.MOD_ID);
 private static final java.util.function.Supplier<StructureType<TritonVaultStructure>> TYPE=TYPES.register("triton_research_complex",()->()->CODEC);
 private static final java.util.function.Supplier<StructurePieceType> PIECE=PIECES.register("triton_research_complex",()->(context,tag)->new VaultPiece(tag));
 public TritonVaultStructure(StructureSettings settings){super(settings);}
 public static void register(IEventBus bus){TYPES.register(bus);PIECES.register(bus);}
 @Override public StructureType<?> type(){return TYPE.get();}
 // Protect the corresponding footprint from later glacial relief and surface resource/structure decorators.
 public static boolean reserved(WorldGenLevel level,int cx,int cz){
   var s=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(KEY).orElse(null);
   return s!=null&&!level.getChunk(cx,cz).getReferencesForStructure(s.value()).isEmpty();
 }
 @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
   int x=c.chunkPos().getMiddleBlockX(),z=c.chunkPos().getMiddleBlockZ();
   if(Math.max(Math.abs(x),Math.abs(z))<220||!TritonPopulation.vaultAllowed(c.seed(),x,z))return Optional.empty();
   var survey=SurveyTarget.TRITON;
   int rx=Math.floorDiv(x,SurveyTarget.REGION),rz=Math.floorDiv(z,SurveyTarget.REGION);
   for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
      var at=survey.siteCenter(c.seed(),rx+dx,rz+dz);
      if(Math.abs(at.getX()-x)<=29&&at.getZ()-z>=-28&&at.getZ()-z<=48)return Optional.empty();
   }
   int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
   for(int dx=-12;dx<=12;dx+=12)for(int dz=-14;dz<=34;dz+=12){
      int h=c.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;
      min=Math.min(min,h);max=Math.max(max,h);
   }
   int rim=c.chunkGenerator().getBaseHeight(x,z+34,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;
   int floor=rim-15;
   if(floor<c.heightAccessor().getMinY()+12||min<floor+9||max>floor+32)return Optional.empty();
   var o=new BlockPos(x,floor,z);
   int height=max-floor+3;return Optional.of(new GenerationStub(o,b->b.addPiece(new VaultPiece(o,height))));
 }
 static BlockPos access(BlockPos o){return o.offset(2,1,-5);}
 static class VaultPiece extends StructurePiece {
   VaultPiece(BlockPos o,int height){super(PIECE.get(),0,new BoundingBox(o.getX()-16,o.getY()-1,o.getZ()-15,o.getX()+16,o.getY()+height,o.getZ()+35));}
   VaultPiece(CompoundTag t){super(PIECE.get(),t);}
   @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag t){}
   @Override public void postProcess(WorldGenLevel l,StructureManager sm,ChunkGenerator gen,RandomSource rng,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
      var b=getBoundingBox();
      var o=new BlockPos(b.minX()+16,b.minY()+1,b.minZ()+15);
      var plan=layout(o,b.maxY()-o.getY());
      for(var e:plan.entrySet()){
         var pos=e.getKey();
         if(!clip.isInside(pos))continue;
         l.setBlock(pos,e.getValue(),Block.UPDATE_CLIENTS);
      }
      // Blend only exposed old natural ice immediately bordering the carved cave. Ores, protected blocks and the route are never recoloured.
      for(var e:plan.entrySet()){
         if(!e.getValue().isAir()||!clip.isInside(e.getKey()))continue;
         for(var dir:Direction.values()){
            var q=e.getKey().relative(dir);
            if(!clip.isInside(q)||!b.isInside(q)||plan.containsKey(q))continue;
            var st=l.getBlockState(q);if(!TritonLandscape.originalIce(st))continue;
            var mat=Math.floorMod(q.getY()+q.getX()/3+q.getZ()/5,5)<2?TritonDecor.STRATA:TritonDecor.ICE;
            l.setBlock(q,mat.get().defaultBlockState(),Block.UPDATE_CLIENTS);
         }
      }

   }
 }
 static BlockPos[] chests(BlockPos o){return new BlockPos[]{o.offset(-5,1,-12),o.offset(5,1,-12)};}
 static Map<BlockPos,BlockState> layout(BlockPos o,int top){
   Map<BlockPos,BlockState> p=new LinkedHashMap<>();
   var air=Blocks.AIR.defaultBlockState();var ice=TritonDecor.ICE.get().defaultBlockState();var blue=TritonDecor.STRATA.get().defaultBlockState();
   var floor=Blocks.SMOOTH_STONE.defaultBlockState();var dark=Blocks.POLISHED_DEEPSLATE.defaultBlockState();var white=Blocks.QUARTZ_BLOCK.defaultBlockState();
   var gray=Blocks.GRAY_CONCRETE.defaultBlockState();var cyan=Blocks.CYAN_CONCRETE.defaultBlockState();
   var light=Blocks.SEA_LANTERN.defaultBlockState();var frost=VaultSecurity.FROST.get().defaultBlockState();
   // Open ravine on the southern side. Tapered shoulders, irregular ice ribs, natural plateau above.
   for(int z=17;z<=34;z++){
     int rise=z-19;int pathY=Math.max(0,Math.min(15,rise));
     int pathX=(int)Math.round(4*Math.sin((z-17)*0.14));
     for(int x=-15;x<=15;x++){
       double edge=14+Math.sin(z*0.7)*1.1;
       if(Math.abs(x)>edge)continue;
       int bottom=Math.max(0,(int)(Math.max(0,Math.abs(x)-8)*0.65));
       if(Math.abs(x-pathX)<=2)bottom=pathY;
       for(int y=bottom+1;y<=top;y++){
          double width=8.5+(y/Math.max(1.0,top))*5+Math.sin(z*0.42)*1.1;
          if(Math.abs(x)<width || Math.abs(x-pathX)<=2)p.put(o.offset(x,y,z),air);
       }
       if(Math.abs(x-pathX)<=2){
         p.put(o.offset(x,pathY,z),floor);
         if(z%4==0&&x==pathX-2)p.put(o.offset(x,pathY+1,z),light);
       }else if(Math.abs(x)<=8)p.put(o.offset(x,bottom,z),blue);
     }
   }
   // Large enclosed glacial cavern before the facility. Irregular arch rather than exposed roof.
   for(int z=9;z<=18;z++)for(int x=-15;x<=15;x++){
     double side=Math.abs(x)/15.0;int ceiling=(int)Math.round(11*Math.sqrt(Math.max(0,1-side*side)));
     if(ceiling<3)continue;
     for(int y=1;y<=ceiling;y++)p.put(o.offset(x,y,z),air);
     p.put(o.offset(x,0,z),Math.abs(x)<5?floor:ice);
     if((x+z*3)%5==0&&Math.abs(x)>4){p.put(o.offset(x,ceiling,z),frost);if(ceiling>=5&&Math.floorMod(x+z,3)==0)p.put(o.offset(x,ceiling-1,z),frost);}
     if(Math.abs(x)==10&&z%3==0)for(int y=1;y<=Math.min(3,ceiling-1);y++)p.put(o.offset(x,y,z),ice);
   }
   // A 25x23 facility; entirely below the cavern roof. The rear 17x9 vault has a complete secure envelope.
   for(int x=-12;x<=12;x++)for(int z=-14;z<=8;z++){
      boolean vault=x>=-8&&x<=8&&z<=-6;
      boolean shell=vault&&(x==-8||x==8||z==-14||z==-6);
      boolean outer=x==-12||x==12||z==-14||z==8;
      p.put(o.offset(x,0,z),vault?VaultSecurity.ALLOY.get().defaultBlockState():(Math.abs(x)==2?cyan:floor));
      for(int y=1;y<=5;y++){
         BlockState s=air;
         if(shell)s=(z==-6&&Math.abs(x)<=1&&y<=3)?VaultSecurity.GRATE.get().defaultBlockState():
            (z==-6&&Math.abs(x)>=4&&Math.abs(x)<=6&&y>=2&&y<=3)?VaultSecurity.GLASS.get().defaultBlockState():VaultSecurity.PANEL.get().defaultBlockState();
         else if(outer)s=y%4==0?dark:(x%4==0?gray:white);
         else if(z<=-7&&!vault)s=ice;
         else if((x==-3||x==3)&&z>=-4&&z<=6&&!(z>=1&&z<=3&&y<=3))s=y==5||z%3==0?dark:(y==2||y==3?white:gray);
         p.put(o.offset(x,y,z),s);
      }
      p.put(o.offset(x,6,z),vault?VaultSecurity.ALLOY.get().defaultBlockState():dark);
   }
   // Entrance facade: low in cave with 3-wide free passage, frozen ventilators and pipework.
   for(int x=-1;x<=1;x++)for(int y=1;y<=3;y++)p.put(o.offset(x,y,8),air);
   for(int x:new int[]{-3,3}){p.put(o.offset(x,3,8),light);p.put(o.offset(x,1,8),dark);}
      // Visible facade deterioration, partially embedded in the glacial cavern without obstructing the corridor.
   for(int x=-12;x<=12;x++){
      if(Math.abs(x)>7){int h=1+Math.floorMod(x*7,4);for(int y=1;y<=h;y++)p.put(o.offset(x,y,9),y==h?blue:ice);}
      if(Math.floorMod(x,3)==0&&Math.abs(x)>2)p.put(o.offset(x,6,9),frost);
      if(Math.abs(x)>4&&Math.floorMod(x,4)==0)p.put(o.offset(x,3,8),Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState());
   }
   for(int x:new int[]{-6,6}){p.put(o.offset(x,5,9),dark);p.put(o.offset(x,6,9),TritonOutposts.VENT.get().defaultBlockState());}
   for(int y=1;y<=4;y++){p.put(o.offset(-4,y,9),TritonDecor.VAULT_DUCT.get().defaultBlockState().setValue(TritonDecor.LabDisplayBlock.FORM,1));if(y>=3)p.put(o.offset(-5,y,9),frost);}
   for(int x=-4;x<=-6;x--)p.put(o.offset(x,4,9),Blocks.CUT_COPPER.defaultBlockState());
   for(int x:new int[]{7,9})p.put(o.offset(x,3,8),cyan);
   for(int y=2;y<=4;y++)p.put(o.offset(8,y,8),cyan);
   for(int x:new int[]{-2,2})for(int y=1;y<=4;y++)p.put(o.offset(x,y,8),dark);
   for(int x=-2;x<=2;x++)p.put(o.offset(x,4,8),dark);
   for(int x:new int[]{-2,2})p.put(o.offset(x,3,9),light);
      for(int z=-5;z<=7;z+=3)p.put(o.offset(0,5,z),light);
   for(int z:new int[]{-3,0,4,7})for(int x:new int[]{-2,2})p.put(o.offset(x,5,z),frost);
   for(int z:new int[]{0,4})for(int x:new int[]{-3,3})p.put(o.offset(x,3,z),TritonOutposts.LAMP.get().defaultBlockState());
   // Left control and right cooling, with alcoves and frost. Panels are on protected blocks, no recipe/drop.
   p.put(o.offset(-7,1,3),VaultSecurity.CONTROL.get().defaultBlockState());
   p.put(o.offset(7,1,3),VaultSecurity.COOLING.get().defaultBlockState());
   p.put(o.offset(-8,1,0),TritonOutposts.SPECTROMETER.get().defaultBlockState());
   p.put(o.offset(-9,1,0),Blocks.CUT_COPPER.defaultBlockState());
   for(int y=2;y<=4;y++)p.put(o.offset(-10,y,0),TritonDecor.VAULT_DUCT.get().defaultBlockState().setValue(TritonDecor.LabDisplayBlock.FORM,y==4?2:1));
   for(int x=-9;x<=-6;x++)p.put(o.offset(x,4,0),TritonDecor.VAULT_DUCT.get().defaultBlockState().setValue(TritonDecor.LabDisplayBlock.FORM,0));
   for(int x:new int[]{6,9}){p.put(o.offset(x,1,0),dark);for(int y=2;y<=3;y++)p.put(o.offset(x,y,0),VaultSecurity.COOLANT_TANK.get().defaultBlockState());p.put(o.offset(x,4,0),dark);}
   for(int x:new int[]{-11,-5,5,11})for(int z:new int[]{-1,6})p.put(o.offset(x,5,z),frost);
   for(int x:new int[]{-10,10})p.put(o.offset(x,1,6),blue);
   // Rear protected chamber: one central core, two cabinets, safe 3-wide gate and controller.
   p.put(access(o),VaultSecurity.ACCESS.get().defaultBlockState());
      for(int x=-1;x<=1;x++){p.put(o.offset(x,1,-11),VaultSecurity.ALLOY.get().defaultBlockState());p.put(o.offset(x,4,-11),VaultSecurity.ALLOY.get().defaultBlockState());p.put(o.offset(x,2,-11),VaultSecurity.CORE.get().defaultBlockState());}
   p.put(o.offset(0,3,-11),VaultSecurity.CORE.get().defaultBlockState());
   for(int x=-7;x<=7;x++)if(Math.floorMod(x,3)==0)p.put(o.offset(x,5,-13),frost);
   for(int z=-13;z<=-7;z++)for(int x:new int[]{-3,3})p.put(o.offset(x,1,z),z==-12?dark:air);
   for(int x:new int[]{-5,5})p.put(o.offset(x,1,-12),VaultSecurity.SEALED_CABINET.get().defaultBlockState());
   for(int x:new int[]{-7,7})for(int z:new int[]{-12,-9})p.put(o.offset(x,1,z),dark);
   for(int x:new int[]{-5,5})p.put(o.offset(x,5,-10),light);
   // Architectural trim, all outside protected shell or clear above the sealed chamber's circulation.
   // Two arch rings share the cave's cross-section; the central three-block approach is untouched.
   for(int z:new int[]{9,10}){
      for(int x=-5;x<=5;x++)for(int layer=0;layer<3;layer++)if(TritonDecor.LabArchBlock.occupied(x+5,layer))
         p.put(o.offset(x,4+layer,z),(z==9?TritonDecor.VAULT_RIB:TritonDecor.VAULT_PORTAL).get().defaultBlockState().setValue(TritonDecor.LabArchBlock.FORM,layer*11+x+5));
      for(int x:new int[]{-5,5})for(int y=1;y<=3;y++)p.put(o.offset(x,y,z),y==2?cyan:dark);
      for(int x:new int[]{-4,4})p.put(o.offset(x,3,z),TritonDecor.RELAY_LIGHT.get().defaultBlockState());
   }
   p.put(o.offset(0,5,11),TritonDecor.VAULT_BADGE.get().defaultBlockState());
   // Cold trail, embedded guide lights and ice overgrowth along the outer edges of the cave.
   for(int z=10;z<=16;z++){
     for(int x:new int[]{-3,3})p.put(o.offset(x,0,z),z%3==0?light:cyan);
     if(z%3==0)for(int x:new int[]{-7,7}){p.put(o.offset(x,1,z),ice);p.put(o.offset(x,2,z),blue);}
   }
   // Distinct instrument niches: display and storage equipment stay decorative.
   for(int z:new int[]{-3,0,3,6})for(int x:new int[]{-2,2})
      p.put(o.offset(x,5,z),TritonDecor.RELAY_LIGHT.get().defaultBlockState());
   for(int x=-10;x<=-8;x++)p.put(o.offset(x,3,-1),TritonDecor.LAB_DISPLAY.get().defaultBlockState().setValue(TritonDecor.LabDisplayBlock.FORM,x+10));
   p.put(o.offset(-8,1,2),TritonDecor.LAB_BENCH.get().defaultBlockState());
   p.put(o.offset(-9,1,4),TritonDecor.LAB_CAPSULE.get().defaultBlockState());
   p.put(o.offset(9,1,4),TritonDecor.LAB_CAPSULE.get().defaultBlockState());
   p.put(o.offset(10,1,2),TritonDecor.LAB_BENCH.get().defaultBlockState());
   // Rear containment frame is purely visual and inside the sealed room. No envelope cell is changed.
   for(int x=-3;x<=3;x++)p.put(o.offset(x,5,-11),TritonDecor.RELAY_RIB.get().defaultBlockState().setValue(TritonDecor.RelayArchBlock.FORM,x+3));
   for(int x:new int[]{-3,3})for(int y=2;y<=4;y++)p.put(o.offset(x,y,-11),y==3?cyan:dark);
   p.put(o.offset(-7,1,25),TritonResources.VENT.get().defaultBlockState());return p;
 }
}
