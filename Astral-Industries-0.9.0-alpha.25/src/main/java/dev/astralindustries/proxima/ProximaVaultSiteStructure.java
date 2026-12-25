
package dev.astralindustries.proxima;
import com.mojang.serialization.MapCodec;
import com.mojang.datafixers.util.Either;
import dev.astralindustries.AstralIndustries;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
public final class ProximaVaultSiteStructure extends Structure{
 private static final MapCodec<ProximaVaultSiteStructure> CODEC=JigsawStructure.CODEC.xmap(ProximaVaultSiteStructure::new,s->s.jigsaw);
 private static final DeferredRegister<StructureType<?>> TYPES=DeferredRegister.create(Registries.STRUCTURE_TYPE,AstralIndustries.MOD_ID);
 private static final java.util.function.Supplier<StructureType<ProximaVaultSiteStructure>> TYPE=TYPES.register("proxima_vault_site",()->()->CODEC);
 private final JigsawStructure jigsaw;
 private ProximaVaultSiteStructure(JigsawStructure jigsaw){super(jigsaw.modifiableStructureInfo().getOriginalStructureInfo().structureSettings());this.jigsaw=jigsaw;}
 public static void register(IEventBus bus){TYPES.register(bus);}
 @Override public StructureType<?> type(){return TYPE.get();}
 private static final int APPROACH=10;
 private static BlockPos portal(PoolElementStructurePiece p){return StructureTemplate.transform(new BlockPos(19,28,10),Mirror.NONE,p.getRotation(),BlockPos.ZERO).offset(p.getPosition());}
 @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){var p=ProximaNarrativePlan.get(ctx);if(!p.ready()||!p.vault().chunk().equals(ctx.chunkPos()))return Optional.empty();return raw(ctx);}
 Optional<GenerationStub> raw(GenerationContext ctx){
  return jigsaw.findValidGenerationPoint(ctx).filter(stub->{var p=stub.position();int x=p.getX(),z=p.getZ();if(Math.max(Math.abs(x),Math.abs(z))<200||p.getY()<ctx.heightAccessor().getMinY()+8||ProximaLandscape.field(ctx.seed(),x,z)<35)return false;int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;for(int dx:new int[]{-12,0,12})for(int dz:new int[]{-12,0,12}){int y=ctx.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.WORLD_SURFACE_WG,ctx.heightAccessor(),ctx.randomState());min=Math.min(min,y);max=Math.max(max,y);}return max-min<=12&&min>=p.getY()+13&&max<=p.getY()+36;}).flatMap(stub->{
   var builder=stub.getPiecesBuilder();
   for(var piece:builder.build().pieces())if(piece instanceof PoolElementStructurePiece p){
    var portal=portal(p);var front=p.getRotation().rotate(Direction.NORTH);var side=front.getClockWise();var far=portal.relative(front,APPROACH+1);int inside=portal.getY()-3;
    int terrain=ctx.chunkGenerator().getBaseHeight(far.getX(),far.getZ(),Heightmap.Types.WORLD_SURFACE_WG,ctx.heightAccessor(),ctx.randomState());
    if(Math.abs(terrain-inside)>APPROACH-2)return Optional.empty();
   }
   return Optional.of(new GenerationStub(stub.position(),Either.right(builder)));
  });
 }
 /** Only the narrow exterior approach is adapted; never touch the inner vault or existing full chunks. */
 @Override public void afterPlace(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox chunkBox,ChunkPos chunkPos,PiecesContainer pieces){
  for(var piece:pieces.pieces())if(piece instanceof PoolElementStructurePiece p){
   var portal=portal(p);var front=p.getRotation().rotate(Direction.NORTH);var side=front.getClockWise();
   var far=portal.relative(front,APPROACH+1);int insideTop=portal.getY()-3;
   boolean affected=false;for(int r=1;r<=APPROACH&&!affected;r++)for(int x=-3;x<=3;x++)if(chunkBox.isInside(portal.relative(front,r).relative(side,x)))affected=true;if(!affected)continue;
   int farTop=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,far.getX(),far.getZ());
   int target=Math.clamp(farTop,insideTop-APPROACH,insideTop+APPROACH);
   int prev=insideTop;
   for(int row=1;row<=APPROACH;row++){
    int foot=insideTop+(int)Math.round((target-insideTop)*row/(double)APPROACH);
    int blockY=Math.max(foot,prev)-1;
    var state=foot==prev?Blocks.POLISHED_BLACKSTONE.defaultBlockState():Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,foot>prev?front:front.getOpposite());
    for(int x=-3;x<=3;x++){
     var at=portal.relative(front,row).relative(side,x).atY(blockY);
     if(!chunkBox.isInside(at))continue;
     int ground=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,at.getX(),at.getZ());
     // A narrow foundation and clear walking headroom, no flattening elsewhere.
     for(int y=blockY-1;y>=blockY-12;y--){var q=at.atY(y);if(!level.getBlockState(q).isAir())break;level.setBlock(q,Blocks.BLACKSTONE.defaultBlockState(),2);}
     level.setBlock(at,state,2);
     for(int y=blockY+1;y<=Math.max(blockY+3,Math.min(ground+1,blockY+12));y++)level.setBlock(at.atY(y),Blocks.AIR.defaultBlockState(),2);
    }
    prev=foot;
   }
  }
 }
}




