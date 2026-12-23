package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveySiteFeature;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Broad impact basins with sloping walls and uneven rims, written one chunk at a time. */
public final class LunarCraterFeature extends Feature<NoneFeatureConfiguration> {
    public static final int REGION = 192;
    private static final int LANDING_MARGIN = 96;
    private static final int FLOOR_THICKNESS = 5;
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    private static final List<ResourceKey<StructureSet>> INSTALLATIONS = List.of(
            "crashed_vessels", "lunar_outposts", "lunar_domes", "mining_complexes").stream()
            .map(id -> ResourceKey.create(Registries.STRUCTURE_SET, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id)))
            .toList();

    static {
        TYPES.register("lunar_crater", LunarCraterFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private LunarCraterFeature() { super(NoneFeatureConfiguration.CODEC); }

    public record Crater(int x, int z, int radius, int depth, int rim, double phase) {
        public int profile(int blockX, int blockZ) {
            double dx = blockX - x;
            double dz = blockZ - z;
            double angle = Math.atan2(dz, dx);
            double edge = radius * (1 + 0.055 * Math.sin(3 * angle + phase) + 0.028 * Math.cos(5 * angle - phase));
            double r = Math.hypot(dx, dz) / edge;
            if (r < 0.84) {
                double wall = Mth.clamp((r - 0.24) / 0.60, 0, 1);
                return (int) Math.round(-depth * (1 - smooth(wall)));
            }
            if (r >= 1.16) return 0;
            double crest = 1 - Math.abs(r - 0.98) / 0.18;
            return (int) Math.round(rim * smooth(Math.max(0, crest)));
        }

        private static double smooth(double value) { return value * value * (3 - 2 * value); }
    }

    public static Crater candidate(long seed, int regionX, int regionZ) {
        var random = RandomSource.create(seed ^ (regionX * 341873128712L + regionZ * 132897987541L) ^ 0x435241544552L);
        if (random.nextInt(5) == 0) return null;
        int x = regionX * REGION + 45 + random.nextInt(102);
        int z = regionZ * REGION + 45 + random.nextInt(102);
        int radius = 19 + random.nextInt(25);
        return new Crater(x, z, radius, Math.max(5, radius / 3 - 1), Math.max(2, radius / 12),
                random.nextDouble() * Math.TAU);
    }

    /**
     * Additional impact bowls use an independent seed stream and four inset quadrants.
     * The legacy candidate stream and its locations remain unchanged.
     */
    public static List<Crater> secondaryCandidates(long seed, int regionX, int regionZ) {
        int sector = REGION / 2;
        var random = RandomSource.create(seed ^ (regionX * 341873128712L + regionZ * 132897987541L)
                ^ 0x534154454C4C4954L);
        var result = new ArrayList<Crater>(4);
        for (int quadrant = 0; quadrant < 4; quadrant++) {
            if (random.nextInt(3) == 0) continue;
            // At least 22 blocks from sector borders: the largest footprint is 22.
            int x = regionX * REGION + (quadrant & 1) * sector + 22 + random.nextInt(sector - 44);
            int z = regionZ * REGION + (quadrant >> 1) * sector + 22 + random.nextInt(sector - 44);
            int radius = 7 + random.nextInt(10);
            result.add(new Crater(x, z, radius, Math.max(2, radius / 3), Math.max(1, radius / 10),
                    random.nextDouble() * Math.TAU));
        }
        return List.copyOf(result);
    }

    private static int footprint(Crater crater) { return crater.radius() * 5 / 4 + 2; }

    /** A satellite never cuts into the reserved footprint of a legacy basin. */
    public static boolean secondaryClearOfPrimary(long seed, Crater crater) {
        int rx = Math.floorDiv(crater.x(), REGION), rz = Math.floorDiv(crater.z(), REGION);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var primary = candidate(seed, rx + dx, rz + dz);
            if (primary != null && near(crater, primary.x(), primary.z(),
                    footprint(crater) + footprint(primary))) return false;
        }
        return true;
    }

    public static boolean isSecondaryAllowed(long seed, Crater crater, HolderLookup<StructureSet> structureSets) {
        if (!secondaryClearOfPrimary(seed, crater) || !isAllowed(seed, crater, structureSets)) return false;
        int rx = Math.floorDiv(crater.x(), SurveyTarget.REGION);
        int rz = Math.floorDiv(crater.z(), SurveyTarget.REGION);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var center = SurveyTarget.MOON.siteCenter(seed, rx + dx, rz + dz);
            if (near(crater, center.getX(), center.getZ(), footprint(crater) + 14)) return false;
        }
        return true;
    }

    /**
     * Large basins may have a low central uplift; profile() stays the original bowl geometry.
     * The peak is entirely inside the recessed floor and still lower than the surrounding plain.
     */
    public static int primaryRelief(Crater crater, int x, int z) {
        int floor = crater.profile(x, z);
        if (crater.radius() < 36 || floor >= 0) return floor;
        double dx = (double) x - crater.x(), dz = (double) z - crater.z();
        double along = dx * Math.cos(crater.phase()) + dz * Math.sin(crater.phase());
        double across = -dx * Math.sin(crater.phase()) + dz * Math.cos(crater.phase());
        // An elongated low central massif, not a mechanically round cone.
        double distance = Math.hypot(along / 1.16, across / 0.84);
        double p = Mth.clamp(1 - distance / (crater.radius() * 0.21), 0, 1);
        int uplift = (int) Math.round(Math.min(4, crater.depth() / 3) * p * p * (3 - 2 * p));
        return Math.min(-1, floor + uplift);
    }

    /** Secondary bowls retain their bounded rim and depth, with gently uneven inner walls. */
    public static int secondaryRelief(Crater crater, int x, int z) {
        int base = crater.profile(x, z);
        if (base >= 0 || crater.radius() < 10) return base;
        double dx = (double) x - crater.x(), dz = (double) z - crater.z();
        double angle = Math.atan2(dz, dx);
        double r = Math.hypot(dx, dz) / crater.radius();
        double weight = Math.max(0, 1 - Math.abs(r - 0.52) / 0.24);
        int variation = (int) Math.round(weight * Math.sin(3 * angle + crater.phase()));
        return Mth.clamp(base + variation, -crater.depth(), -1);
    }

    public static boolean isAllowed(long seed, Crater crater, HolderLookup<StructureSet> structureSets) {
        int footprint = crater.radius() * 5 / 4 + 2;
        if (near(crater, 0, 0, LANDING_MARGIN + footprint)) return false;
        for (ChunkPos anchor : MoonAnchorPlacement.anchorsForSeed(seed, 1500, 3)) {
            if (near(crater, anchor.getMiddleBlockX(), anchor.getMiddleBlockZ(), 135 + footprint)) return false;
        }
        int surveyX = Math.floorDiv(crater.x(), SurveyTarget.REGION);
        int surveyZ = Math.floorDiv(crater.z(), SurveyTarget.REGION);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int rx = surveyX + dx, rz = surveyZ + dz;
            var center = SurveyTarget.MOON.siteCenter(seed, rx, rz);
            if (near(crater, center.getX(), center.getZ(), 6)) return false;
            if (SurveySiteFeature.isShelterRegion(seed, rx, rz)
                    && near(crater, center.getX(), center.getZ(), footprint + 14)) return false;
        }
        for (var key : INSTALLATIONS) {
            var set = structureSets.get(key).orElse(null);
            if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            int spacing = placement.spacing();
            int cellX = Math.floorDiv(crater.x() >> 4, spacing);
            int cellZ = Math.floorDiv(crater.z() >> 4, spacing);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var chunk = placement.getPotentialStructureChunk(seed, (cellX + dx) * spacing, (cellZ + dz) * spacing);
                if (near(crater, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), footprint + 54)) return false;
            }
        }
        return true;
    }

    private static boolean near(Crater crater, int x, int z, int margin) {
        return Math.abs((long) crater.x() - x) <= margin && Math.abs((long) crater.z() - z) <= margin;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!MoonSurvival.isMoon(level.getLevel())) return false;
        int firstX = context.origin().getX() & ~15, firstZ = context.origin().getZ() & ~15;
        int rx = Math.floorDiv(firstX, REGION), rz = Math.floorDiv(firstZ, REGION);
        long seed = level.getSeed();
        var structureSets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        boolean changed = false;
        var cursor = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var primary = candidate(seed, rx + dx, rz + dz);
            if (primary != null && touchesChunk(primary, firstX, firstZ)
                    && isAllowed(seed, primary, structureSets)) {
                changed |= sculptCrater(level, cursor, firstX, firstZ, primary, true);
            }
            for (var secondary : secondaryCandidates(seed, rx + dx, rz + dz)) {
                if (touchesChunk(secondary, firstX, firstZ)
                        && isSecondaryAllowed(seed, secondary, structureSets)) {
                    changed |= sculptCrater(level, cursor, firstX, firstZ, secondary, false);
                }
            }
        }
        return changed;
    }

    private static boolean touchesChunk(Crater crater, int firstX, int firstZ) {
        return near(crater, firstX + 7, firstZ + 7, footprint(crater) + 8);
    }

    private static boolean sculptCrater(WorldGenLevel level, BlockPos.MutableBlockPos cursor,
                                        int firstX, int firstZ, Crater crater, boolean primary) {
        boolean changed = false;
        for (int x = firstX; x < firstX + 16; x++) for (int z = firstZ; z < firstZ + 16; z++) {
            int offset = primary ? primaryRelief(crater, x, z) : secondaryRelief(crater, x, z);
            if (offset != 0) changed |= sculpt(level, cursor, x, z, offset);
        }
        return changed;
    }

    private static boolean ore(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(Machines.LUNAR_IRON_ORE.get()) || state.is(Machines.LUNAR_ILMENITE_ORE.get())
                || state.is(Machines.LUNAR_CRYSTAL_ORE.get()) || state.is(Machines.LUNAR_ICE_ORE.get());
    }

    private static boolean sculpt(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int offset) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (surface < 30 || surface > 112) return false;
        int target = Math.max(30, surface + offset);
        var stone = Machines.MOONSTONE.get();
        if (!level.getBlockState(pos.set(x, surface, z)).is(stone)) return false;
        // Stop carving at the first ore, which remains intact rather than leaving the entire column untouched.
        if (offset < 0) {
            for (int y = surface - 1; y >= target; y--) {
                var state = level.getBlockState(pos.set(x, y, z));
                if (ore(state)) { target = y; break; }
                if (!state.is(stone)) return false;
            }
        }
        if (target == surface) return false;
        // Ore is valid structural support but is never replaced; cavities and constructed blocks stay protected.
        for (int y = Math.min(target, surface) - FLOOR_THICKNESS; y <= surface; y++) {
            var state = level.getBlockState(pos.set(x, y, z));
            if (!state.is(stone) && !ore(state)) return false;
        }
        if (offset > 0) {
            for (int y = surface + 1; y <= target; y++)
                if (!level.getBlockState(pos.set(x, y, z)).isAir()) return false;
        }
        var replacement = offset < 0 ? Blocks.AIR.defaultBlockState() : stone.defaultBlockState();
        for (int y = Math.min(surface, target) + 1; y <= Math.max(surface, target); y++) {
            level.setBlock(pos.set(x, y, z), replacement, 2);
        }
        return true;
    }
}
