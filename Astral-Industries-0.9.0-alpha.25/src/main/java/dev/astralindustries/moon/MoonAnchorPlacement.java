package dev.astralindustries.moon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deterministic anchor placement for the monumental research bunker: exactly
 * {@code count} start chunks on a far ring for a given world seed, computed by
 * pure math (no chunk loading or scanning). Placement candidates are only
 * accepted on those anchor chunks, so the global limit holds by construction
 * instead of relying on random-spread spacing.
 */
public final class MoonAnchorPlacement extends StructurePlacement {
    public static final MapCodec<MoonAnchorPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 100000).fieldOf("ring_radius").forGetter(p -> p.ringRadiusChunks),
            Codec.intRange(1, 16).fieldOf("count").forGetter(p -> p.count)
    ).apply(instance, (ringRadiusChunks, count) -> new MoonAnchorPlacement(
            net.minecraft.core.Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty(),
            ringRadiusChunks, count)));

    private static final DeferredRegister<StructurePlacementType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, AstralIndustries.MOD_ID);
    public static final Supplier<StructurePlacementType<MoonAnchorPlacement>> TYPE =
            TYPES.register("moon_anchors", () -> () -> CODEC);

    private final int ringRadiusChunks;
    private final int count;

    public MoonAnchorPlacement(net.minecraft.core.Vec3i locateOffset, FrequencyReductionMethod frequencyReductionMethod,
                                float frequency, int salt, Optional<ExclusionZone> exclusionZone,
                                int ringRadiusChunks, int count) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone);
        this.ringRadiusChunks = ringRadiusChunks;
        this.count = count;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    public int ringRadiusChunks() {
        return ringRadiusChunks;
    }

    public int anchorCount() {
        return count;
    }

    @Override public StructurePlacementType<?> type() {
        return TYPE.get();
    }

    @Override protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return anchorsForSeed(state.getLevelSeed(), ringRadiusChunks, count).contains(new ChunkPos(chunkX, chunkZ));
    }

    /**
     * The deterministic anchor chunks for a seed: {@code count} positions on the
     * ring, evenly spread by angle (120 degrees for three) with a bounded
     * deterministic jitter from the seed, so neighbours stay far apart.
     */
    public static List<ChunkPos> anchorsForSeed(long seed, int ringRadiusChunks, int count) {
        Random random = new Random(seed ^ 0x4D4F4F4E2D4143L);
        double baseAngle = random.nextDouble() * Math.PI * 2;
        List<ChunkPos> anchors = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double jitter = (random.nextDouble() * 2 - 1) * Math.toRadians(20);
            double angle = baseAngle + i * (Math.PI * 2 / count) + jitter;
            int chunkX = (int) Math.floor(Math.cos(angle) * ringRadiusChunks);
            int chunkZ = (int) Math.floor(Math.sin(angle) * ringRadiusChunks);
            anchors.add(new ChunkPos(chunkX, chunkZ));
        }
        return anchors;
    }
}
