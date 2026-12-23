package dev.astralindustries.mars;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sparse Mars shield landforms and layered valleys. Only new natural columns are sculpted. */
public final class MarsReliefFeature extends Feature<NoneFeatureConfiguration> {
    public static final int REGION = 384;
    private static final int INSET = 110;
    private static final int LANDING_MARGIN = 128;
    private static final int STRUCTURE_MARGIN = 80;
    private static final int FLOOR = 5;
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE,
            AstralIndustries.MOD_ID);
    private static final List<ResourceKey<StructureSet>> SITES = List.of(
            "mars_ancient_excavation", "mars_industrial_colony", "mars_canyon_observatory", "mars_research_station")
            .stream().map(id -> ResourceKey.create(Registries.STRUCTURE_SET,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).toList();

    static { TYPES.register("mars_relief", MarsReliefFeature::new); }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private MarsReliefFeature() { super(NoneFeatureConfiguration.CODEC); }

    public record Landform(int x, int z, int radius, int magnitude, boolean canyon, double angle) {
        public int footprint() { return radius + 12; }
        public int profile(int blockX, int blockZ) {
            double dx = (double) blockX - x, dz = (double) blockZ - z;
            if (!canyon) {
                double bearing = Math.atan2(dz, dx) - angle;
                double edge = radius * (1 + 0.065 * Math.cos(2 * bearing) + 0.035 * Math.sin(3 * bearing));
                double r = Math.hypot(dx, dz) / edge;
                if (r >= 1) return 0;
                double uplift = magnitude * (1 - smooth(r));
                // A broad shield with a recognisable shallow summit caldera, no lava or new resource.
                double caldera = r < 0.29 ? Math.min(7, magnitude / 4) * (1 - smooth(r / 0.29)) : 0;
                return (int) Math.round(uplift - caldera);
            }
            double u = (dx * Math.cos(angle) + dz * Math.sin(angle)) / radius;
            if (Math.abs(u) >= 1) return 0;
            double v = -dx * Math.sin(angle) + dz * Math.cos(angle);
            double centerline = 8 * Math.sin(u * Math.PI) + 3 * Math.sin(u * Math.TAU);
            double width = Math.max(14, radius * 0.34) * (1 + 0.10 * Math.sin(u * Math.PI + angle));
            double r = Math.hypot(u, (v - centerline) / width);
            if (r >= 1) return 0;
            // Gently sloping shoulders step down into an inner, more distinct valley.
            double shoulder = 0.62 * (1 - smooth(r));
            double innerValley = 0.38 * (1 - smooth(r / 0.48));
            return -(int) Math.round(magnitude * (shoulder + innerValley));
        }
    }

    private static double smooth(double value) {
        double x = Mth.clamp(value, 0, 1);
        return x * x * (3 - 2 * x);
    }

    public static Landform candidate(long seed, int rx, int rz) {
        var random = RandomSource.create(seed ^ (rx * 341873128712L + rz * 132897987541L)
                ^ 0x4D41525352454C46L);
        if (random.nextInt(4) == 0) return null;
        int x = rx * REGION + INSET + random.nextInt(REGION - 2 * INSET);
        int z = rz * REGION + INSET + random.nextInt(REGION - 2 * INSET);
        boolean canyon = random.nextInt(3) == 0;
        int radius = 58 + random.nextInt(31);
        int magnitude = canyon ? 8 + random.nextInt(9) : 27 + random.nextInt(20);
        return new Landform(x, z, radius, magnitude, canyon, random.nextDouble() * Math.TAU);
    }

    private static boolean near(Landform landform, int x, int z, int margin) {
        return Math.abs((long) landform.x() - x) <= margin && Math.abs((long) landform.z() - z) <= margin;
    }

    public static boolean isAllowed(long seed, Landform landform, HolderLookup<StructureSet> structureSets) {
        int footprint = landform.footprint();
        if (near(landform, 0, 0, LANDING_MARGIN + footprint)) return false;
        for (var key : SITES) {
            var set = structureSets.get(key).orElse(null);
            // Fail closed if a protected structure's placement is missing or changed.
            if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement placement))
                return false;
            int spacing = placement.spacing();
            int cellX = Math.floorDiv(landform.x() >> 4, spacing);
            int cellZ = Math.floorDiv(landform.z() >> 4, spacing);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var center = placement.getPotentialStructureChunk(seed, (cellX + dx) * spacing, (cellZ + dz) * spacing);
                if (near(landform, center.getMiddleBlockX(), center.getMiddleBlockZ(), footprint + STRUCTURE_MARGIN))
                    return false;
            }
        }
        return true;
    }

    /** Ground around every survey site remains unchanged; taper outside it avoids sharp walls. */
    public static double surveyWeight(int x, int z, BlockPos center) {
        double distance = Math.hypot((double) x - center.getX(), (double) z - center.getZ());
        return smooth((distance - 16) / 32);
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (FlightSite.at(level.getLevel()) != FlightSite.MARS) return false;
        int firstX = context.origin().getX() & ~15, firstZ = context.origin().getZ() & ~15;
        int rx = Math.floorDiv(firstX, REGION), rz = Math.floorDiv(firstZ, REGION);
        long seed = level.getSeed();
        var structureSets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        var surveyCenters = new java.util.ArrayList<BlockPos>(9);
        int sx = Math.floorDiv(firstX, SurveyTarget.REGION), sz = Math.floorDiv(firstZ, SurveyTarget.REGION);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            surveyCenters.add(SurveyTarget.MARS.siteCenter(seed, sx + dx, sz + dz));
        boolean changed = false;
        var cursor = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var form = candidate(seed, rx + dx, rz + dz);
            if (form == null || !near(form, firstX + 7, firstZ + 7, form.footprint() + 8)
                    || !isAllowed(seed, form, structureSets)) continue;
            for (int x = firstX; x < firstX + 16; x++) for (int z = firstZ; z < firstZ + 16; z++) {
                int offset = form.profile(x, z);
                if (offset == 0) continue;
                double weight = 1;
                for (var survey : surveyCenters) weight = Math.min(weight, surveyWeight(x, z, survey));
                int tapered = (int) Math.round(offset * weight);
                if (tapered != 0) changed |= sculpt(level, cursor, x, z, tapered);
            }
        }
        return changed;
    }

    private static boolean natural(BlockState state) {
        return state.is(Blocks.RED_TERRACOTTA) || state.is(Blocks.RED_SAND) || state.is(Blocks.BASALT);
    }

    private static boolean ore(BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.COPPER_ORE)
                || state.is(dev.astralindustries.registry.Machines.MARTIAN_HEMATITE_ORE.get())
                || state.is(dev.astralindustries.registry.Machines.MARTIAN_TITANIUM_ORE.get())
                || state.is(dev.astralindustries.registry.Machines.MARTIAN_CRYSTAL_ORE.get())
                || state.is(dev.astralindustries.registry.Machines.MARTIAN_SILICA_ORE.get());
    }

    private static boolean sculpt(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int offset) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (surface < 54 || surface > 128) return false;
        var top = level.getBlockState(pos.set(x, surface, z));
        if (!natural(top)) return false;
        int target = Mth.clamp(surface + offset, 54, 168);
        // Ore can support the landform; it must never be removed or copied into the fill.
        // When excavating, stop above the highest ore in the planned cut.
        if (offset < 0) {
            for (int y = surface - 1; y >= target; y--) {
                var state = level.getBlockState(pos.set(x, y, z));
                if (ore(state)) { target = y + 1; break; }
                if (!natural(state)) return false;
            }
        }
        if (target == surface) return false;
        // A thick contiguous natural mantle is still required; no structure or void is accepted.
        for (int y = Math.min(surface, target) - FLOOR; y <= surface; y++) {
            var state = level.getBlockState(pos.set(x, y, z));
            if (!natural(state) && !ore(state)) return false;
        }
        if (offset > 0) {
            for (int y = surface + 1; y <= target; y++)
                if (!level.getBlockState(pos.set(x, y, z)).isAir()) return false;
            // Carry the local surface geology through the new slope, with a thin varied basalt cap.
            // Sand stays a surface coating; no ores or resource blocks are created.
            int basaltCap = top.is(Blocks.BASALT)
                    ? 2 + (int) Math.round(1.5 + 1.5 * Math.sin(x * 0.065 + z * 0.052)) : 0;
            for (int y = surface; y < target; y++) {
                BlockState fill = target - y < basaltCap ? Blocks.BASALT.defaultBlockState()
                        : Blocks.RED_TERRACOTTA.defaultBlockState();
                level.setBlock(pos.set(x, y, z), fill, 2);
            }
        } else {
            for (int y = target + 1; y <= surface; y++)
                level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        level.setBlock(pos.set(x, target, z), top, 2);
        return true;
    }
}
