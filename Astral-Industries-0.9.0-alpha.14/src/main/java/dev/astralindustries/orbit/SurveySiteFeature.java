package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SurveySiteFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        TYPES.register("survey_site", SurveySiteFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private SurveySiteFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var target = SurveyTarget.at(dev.astralindustries.rocket.FlightSite.at(level.getLevel()));
        if (target == null) return false;
        BlockPos origin = context.origin();
        BlockPos center = target.siteCenter(level.getSeed(), Math.floorDiv(origin.getX(), SurveyTarget.REGION),
                Math.floorDiv(origin.getZ(), SurveyTarget.REGION));
        if ((origin.getX() >> 4) != (center.getX() >> 4) || (origin.getZ() >> 4) != (center.getZ() >> 4)) return false;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, center.getX(), center.getZ());
        if (y <= level.getMinY() + 12 || y + 9 >= level.getMaxY()) return false;
        Block foundation = switch (target) {
            case MOON -> Machines.MOONSTONE.get();
            case MARS -> Blocks.RED_TERRACOTTA;
            case EUROPA -> Blocks.PACKED_ICE;
            case TITAN -> Blocks.BROWN_TERRACOTTA;
            case TRITON -> Blocks.BLUE_ICE;
        };
        Block shell = switch (target) {
            case MOON -> Blocks.SMOOTH_STONE;
            case MARS -> Blocks.CUT_RED_SANDSTONE;
            case EUROPA -> Blocks.PRISMARINE_BRICKS;
            case TITAN -> Blocks.CUT_COPPER;
            case TRITON -> Blocks.POLISHED_DEEPSLATE;
        };
        var base = center.atY(y);
        var ground = level.getBlockState(base.below());
        if (!ground.is(foundation) && !ground.is(Blocks.RED_SAND) && !ground.is(Blocks.SNOW_BLOCK)
                && !ground.is(Blocks.ORANGE_TERRACOTTA) && !ground.is(Blocks.RED_TERRACOTTA)
                && !ground.is(Blocks.PACKED_ICE) && !ground.is(Machines.EUROPA_ICE.get())) return false;

        boolean replaced = false;
        // Use the first natural layer that can contain a whole seam, below the survey marker.
        for (int depth = 12; depth <= 28 && !replaced; depth += 4) {
            BlockPos seam = base.below(depth);
            if (seam.getY() <= level.getMinY() + 3) break;
            if (!level.getBlockState(seam).is(foundation)) continue;
            for (BlockPos pos : BlockPos.betweenClosed(seam.offset(-2, -1, -2), seam.offset(2, 0, 2))) {
                if (pos.distSqr(seam) > 6 || !level.getBlockState(pos).is(foundation)) continue;
                setBlock(level, pos, Machines.ASTERITE_ORE.get().defaultBlockState());
                replaced = true;
            }
        }
        if (!replaced) return false;

        buildRelay(level, base, foundation, shell);
        return true;
    }

    private void buildRelay(WorldGenLevel level, BlockPos base, Block foundation, Block shell) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) == 3 && Math.abs(z) == 3) continue;
                BlockPos footing = base.offset(x, -1, z);
                if (level.getBlockState(footing).isAir()) {
                    for (int d = 1; d <= 4 && level.getBlockState(footing.below(d)).isAir(); d++) {
                        setBlock(level, footing.below(d), foundation.defaultBlockState());
                    }
                }
                setBlock(level, footing, shell.defaultBlockState());
            }
        }
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{-2, 2}) {
                int height = x == z ? 3 : 2;
                for (int y = 0; y < height; y++) setBlock(level, base.offset(x, y, z), shell.defaultBlockState());
            }
        }
        for (int x = -1; x <= 1; x++) {
            setBlock(level, base.offset(x, 1, -2), Blocks.TINTED_GLASS.defaultBlockState());
        }
        for (int y = 0; y < 4; y++) setBlock(level, base.above(y), Blocks.LIGHTNING_ROD.defaultBlockState());
        setBlock(level, base.above(4), Blocks.SEA_LANTERN.defaultBlockState());
        setBlock(level, base.offset(1, 0, 1), Blocks.CHISELED_COPPER.defaultBlockState());
    }
}
