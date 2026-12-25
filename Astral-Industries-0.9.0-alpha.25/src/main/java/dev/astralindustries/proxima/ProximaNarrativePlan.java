
package dev.astralindustries.proxima;

import dev.astralindustries.AstralIndustries;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** A seed-derived finite expedition, not a first-generated counter. Only these five native starts are legal. */
public final class ProximaNarrativePlan {
    public static final String MONOLITH="proxima_ancient_monolith", VAULT="proxima_gravitational_vault", OUTPOST="proxima_research_outpost";
    private static final Map<RandomState, Plan> CACHE = new WeakHashMap<>();
    public record Site(ChunkPos chunk, BlockPos position) {}
    public record Plan(List<Site> monoliths, Site vault) {
        public Plan { monoliths=List.copyOf(monoliths); }
        public boolean ready(){return monoliths.size()==4 && vault!=null;}
        public int index(ChunkPos pos){for(int i=0;i<monoliths.size();i++)if(monoliths.get(i).chunk().equals(pos))return i;return -1;}
    }
    private static ResourceKey<Structure> structureKey(String s){return ResourceKey.create(Registries.STRUCTURE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,s));}
    static Structure structure(Structure.GenerationContext ctx,String id){return ctx.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(structureKey(id)).orElseThrow().value();}
    public static Structure structure(ServerLevel l,String id){return l.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(structureKey(id)).orElseThrow().value();}
    private static RandomSpreadStructurePlacement placement(Structure.GenerationContext ctx,String id){
        var key=ResourceKey.create(Registries.STRUCTURE_SET,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,id));
        return (RandomSpreadStructurePlacement)ctx.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(key).orElseThrow().value().placement();
    }
    private static int distance(ChunkPos a,ChunkPos b){return Math.max(Math.abs(a.x()-b.x()),Math.abs(a.z()-b.z()));}
    private static boolean nearPotential(RandomSpreadStructurePlacement p,long seed,ChunkPos c,int radius){
        int rx=Math.floorDiv(c.x(),p.spacing()),rz=Math.floorDiv(c.z(),p.spacing());
        for(int x=rx-1;x<=rx+1;x++)for(int z=rz-1;z<=rz+1;z++){
            var candidate=p.getPotentialStructureChunk(seed,x*p.spacing(),z*p.spacing());
            if(distance(c,candidate)<=radius)return true;
        }
        return false;
    }
    private static List<ChunkPos> candidates(RandomSpreadStructurePlacement p,long seed){
        var result=new ArrayList<ChunkPos>();
        for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)result.add(p.getPotentialStructureChunk(seed,x*p.spacing(),z*p.spacing()));
        result.sort(Comparator.comparingLong((ChunkPos c)->(long)c.x()*c.x()+(long)c.z()*c.z()).thenComparingInt(ChunkPos::x).thenComparingInt(ChunkPos::z));
        return result;
    }
    private static Structure.GenerationContext at(Structure.GenerationContext c,Structure s,ChunkPos p){
        return new Structure.GenerationContext(c.registryAccess(),c.chunkGenerator(),c.biomeSource(),c.randomState(),c.structureTemplateManager(),c.seed(),p,c.heightAccessor(),s.biomes()::contains);
    }
    private static BlockPos transform(Structure.GenerationStub stub,BlockPos point){
        var pieces=stub.getPiecesBuilder().build().pieces();
        if(pieces.size()!=1||!(pieces.getFirst() instanceof PoolElementStructurePiece p))throw new IllegalStateException("Expected one rigid Proxima template");
        return StructureTemplate.transform(point,Mirror.NONE,p.getRotation(),BlockPos.ZERO).offset(p.getPosition());
    }
    private static Plan resolve(Structure.GenerationContext ctx,java.util.function.Predicate<net.minecraft.world.level.levelgen.structure.BoundingBox> free){
        var mon=(ProximaSiteStructure)structure(ctx,MONOLITH);var vault=(ProximaVaultSiteStructure)structure(ctx,VAULT);
        var monPlacement=placement(ctx,MONOLITH);var vaultPlacement=placement(ctx,VAULT);
        var posts=placement(ctx,"proxima_expedition_sites");var labs=placement(ctx,"proxima_xenotech_lab");
        var chosen=new ArrayList<Site>(4);var monCandidates=candidates(monPlacement,ctx.seed());
        for(int quadrant=0;quadrant<4;quadrant++){
            Site selected=null;
            for(var c:monCandidates){
                if(Math.abs(c.x())<9||Math.abs(c.z())<9||((c.x()<0?1:0)|(c.z()<0?2:0))!=quadrant)continue;
                if(nearPotential(posts,ctx.seed(),c,5)||chosen.stream().anyMatch(s->distance(s.chunk(),c)<10))continue;
                var stub=mon.raw(at(ctx,mon,c));if(stub.isEmpty()||!free.test(stub.get().getPiecesBuilder().getBoundingBox()))continue;
                selected=new Site(c,transform(stub.get(),new BlockPos(14,4,10)));break;
            }
            if(selected==null)return new Plan(List.of(),null);chosen.add(selected);
        }
        for(var c:candidates(vaultPlacement,ctx.seed())){
            if(Math.max(Math.abs(c.x()),Math.abs(c.z()))<30||nearPotential(labs,ctx.seed(),c,7)||nearPotential(posts,ctx.seed(),c,6)||chosen.stream().anyMatch(s->distance(s.chunk(),c)<12))continue;
            var stub=vault.raw(at(ctx,vault,c));if(stub.isEmpty()||!free.test(stub.get().getPiecesBuilder().getBoundingBox()))continue;
            return new Plan(chosen,new Site(c,transform(stub.get(),new BlockPos(19,28,10))));
        }
        return new Plan(List.of(),null);
    }
    public static synchronized Plan get(Structure.GenerationContext ctx){return CACHE.computeIfAbsent(ctx.randomState(),unused->resolve(ctx,box->true));}
    public static synchronized Plan initialize(ServerLevel l){
        var gen=l.getChunkSource().getGenerator();var ctx=new Structure.GenerationContext(l.registryAccess(),gen,gen.getBiomeSource(),l.getChunkSource().randomState(),l.getStructureManager(),l.getSeed(),new ChunkPos(0,0),l,h->true);
        var data=ProximaNarrativePlanData.get(l);var existing=data.plan();
        if(existing.isPresent()){CACHE.put(ctx.randomState(),existing.get());com.mojang.logging.LogUtils.getLogger().info("PROXIMA_NARRATIVE restored fixed plan {}",existing.get());return existing.get();}
        var plan=resolve(ctx,ProximaNarrativeBootstrap.virginTerrain(l));if(plan.ready())data.store(plan);CACHE.put(ctx.randomState(),plan);com.mojang.logging.LogUtils.getLogger().info("PROXIMA_NARRATIVE new virgin-terrain plan {}",plan);return plan;
    }
    public static synchronized Plan get(ServerLevel l){
        var state=l.getChunkSource().randomState();var plan=CACHE.get(state);return plan!=null?plan:initialize(l);
    }
}
