package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** PE-06.2 hydrothermal vents: sparse ocean-floor chimneys (vent blocks + sulfide cap + 1x1
 *  updraft bubble column). Verify-then-write per column; the lab union chunks are skipped
 *  (the lab feature places its own guaranteed vents beside the tunnel). */
public final class EuropaVentFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        TYPES.register("europa_vents", EuropaVentFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private EuropaVentFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (FlightSite.at(level.getLevel()) != FlightSite.EUROPA) return false;
        if (!EuropaLabFeature.structuresEnabled(level)) return false;
        BlockPos origin = context.origin();
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        long h = EuropaLabFeature.mix(level.getSeed(), cx, cz, 0x56454E54L);
        if (Math.floorMod(h, 6) != 0) return false;   // ~1 vent per 6 chunks
        if (EuropaLabFeature.siteForChunk(level.getSeed(), cx, cz) != null) return false;
        // deterministic column order from the same hash
        int start = Math.floorMod(h >>> 8, 256);
        for (int i = 0; i < 256; i++) {
            int idx = (start + i * 37) & 255;
            int ox = idx & 15, oz = idx >> 4;
            int x = origin.getX() + ox, z = origin.getZ() + oz;
            if (tryVent(level, x, z)) return true;
        }
        return false;
    }

    /** Finds the seabed top in this column and writes the chimney there; false when unsuitable. */
    static boolean tryVent(WorldGenLevel level, int x, int z) {
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (surf <= 0) return false;
        var top = level.getBlockState(new BlockPos(x, surf - 1, z));
        if (!top.is(Blocks.PACKED_ICE) && !top.is(Blocks.BLUE_ICE) && !top.is(Machines.EUROPA_ICE.get())) return false;
        int y0 = -1;
        for (int y = surf - 6; y >= Math.max(level.getMinY() + 4, surf - 34); y--) {
            var s = level.getBlockState(new BlockPos(x, y, z));
            if (s.isAir() || s.is(Blocks.WATER) || level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) continue;
            if (s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Machines.EUROPA_ICE.get())) return false;
            y0 = y;
            break;
        }
        if (y0 < 0) return false;
        set(level, x, y0 + 1, z, Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        set(level, x, y0 + 2, z, Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        set(level, x, y0 + 3, z, Machines.HYDROTHERMAL_SULFIDE.get().defaultBlockState());
        var bubble = Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BlockStateProperties.DRAG, false);
        for (int y = y0 + 4; y <= y0 + 9 && y < surf - 5; y++) set(level, x, y, z, bubble);
        return true;
    }

    private static void set(WorldGenLevel level, int x, int y, int z, net.minecraft.world.level.block.state.BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, 2);
    }
}
