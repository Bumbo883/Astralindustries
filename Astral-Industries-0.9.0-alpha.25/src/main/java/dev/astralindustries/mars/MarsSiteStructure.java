package dev.astralindustries.mars;

import com.mojang.serialization.MapCodec;
import dev.astralindustries.AstralIndustries;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MarsSiteStructure extends Structure {
    private static final MapCodec<MarsSiteStructure> CODEC =
            JigsawStructure.CODEC.xmap(MarsSiteStructure::new, site -> site.jigsaw);
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, AstralIndustries.MOD_ID);
    private static final java.util.function.Supplier<StructureType<MarsSiteStructure>> TYPE =
            TYPES.register("mars_site", () -> () -> CODEC);

    private final JigsawStructure jigsaw;

    private MarsSiteStructure(JigsawStructure jigsaw) {
        super(jigsaw.modifiableStructureInfo().getOriginalStructureInfo().structureSettings());
        this.jigsaw = jigsaw;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Jigsaw already samples the surface at the center. Reuse that result during /locate.
        return jigsaw.findGenerationPoint(context)
                .filter(stub -> stub.position().getY() > context.heightAccessor().getMinY() + 4
                        && (Math.abs(stub.position().getX()) > 96 || Math.abs(stub.position().getZ()) > 96));
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}

