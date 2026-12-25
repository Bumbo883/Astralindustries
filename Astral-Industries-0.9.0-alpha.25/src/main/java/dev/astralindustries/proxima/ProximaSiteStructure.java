package dev.astralindustries.proxima;
import com.mojang.serialization.MapCodec;
import dev.astralindustries.AstralIndustries;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ProximaSiteStructure extends Structure {
    private static final MapCodec<ProximaSiteStructure> CODEC=JigsawStructure.CODEC.xmap(ProximaSiteStructure::new,s->s.jigsaw);
    private static final DeferredRegister<StructureType<?>> TYPES=DeferredRegister.create(Registries.STRUCTURE_TYPE,AstralIndustries.MOD_ID);
    private static final java.util.function.Supplier<StructureType<ProximaSiteStructure>> TYPE=TYPES.register("proxima_site",()->()->CODEC);
    private final JigsawStructure jigsaw;
    private ProximaSiteStructure(JigsawStructure jigsaw){super(jigsaw.modifiableStructureInfo().getOriginalStructureInfo().structureSettings());this.jigsaw=jigsaw;}
    public static void register(IEventBus bus){TYPES.register(bus);}
    @Override public StructureType<?> type(){return TYPE.get();}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context){ if(jigsaw.getStartPool().unwrapKey().orElseThrow().identifier().getPath().equals(ProximaNarrativePlan.MONOLITH)){var p=ProximaNarrativePlan.get(context);if(!p.ready()||p.index(context.chunkPos())<0)return Optional.empty();}return raw(context); }
    Optional<GenerationStub> raw(GenerationContext context){
        return jigsaw.findValidGenerationPoint(context).filter(stub->{
            var pos=stub.position();int x=pos.getX(),z=pos.getZ();
            if(Math.max(Math.abs(x),Math.abs(z))<160||pos.getY()<=context.heightAccessor().getMinY()+5||ProximaLandscape.field(context.seed(),x,z)<26)return false;
            int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
            for(int dx:new int[]{-10,0,10})for(int dz:new int[]{-8,0,8}){
                int y=context.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState());
                min=Math.min(min,y);max=Math.max(max,y);
            }
            return max-min<=7 && min>=pos.getY()-5 && max<=pos.getY()+6;
        });
    }
}

