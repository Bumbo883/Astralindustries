package dev.astralindustries.worldgen;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.europa.EuropaFissureFeature;
import dev.astralindustries.europa.EuropaLabFeature;
import dev.astralindustries.europa.EuropaStructureSites;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Local, dry, bounded ice relief. Runs after existing structures and ores, never in their protected footprints. */
public final class IcyMoonReliefFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("icy_moon_relief", IcyMoonReliefFeature::new); }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private IcyMoonReliefFeature() { super(NoneFeatureConfiguration.CODEC); }

    public static final int TRITON_CELL = 64;
    private static final int INSET = 23;
    private static final int MAX_CACHE = 16384;
    private record CellKey(long seed, int x, int z) {}
    private record Anchors(int fissure, int mine, int station) {}
    private static final ConcurrentHashMap<CellKey, Anchors> ANCHORS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<CellKey, Boolean> PROTECTED = new ConcurrentHashMap<>();

    private static double smooth(double value) {
        double t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
    private static double wrap(double value, double spacing) {
        return value - spacing * Math.floor(value / spacing + 0.5);
    }

    /** Two coherent fracture families, independent of chunk order. The red mineral art is not a new ore. */
    public record Fractures(double orientation, double phase, double phase2) {
        private int family(int x, int z, double angle, double wavePhase, double spacing, int height) {
            double u = x * Math.cos(angle) + z * Math.sin(angle);
            double v = -x * Math.sin(angle) + z * Math.cos(angle);
            double wave = 7 * Math.sin(v / 43 + wavePhase) + 3 * Math.sin(v / 17 + phase2);
            double d = Math.abs(wrap(u + wave, spacing));
            // A shallow displaced plate seam bounded by paired low ridges.
            double groove = 2 * (1 - smooth(d / 3.5));
            double crest = height * (1 - smooth(Math.abs(d - 5.3) / 3.2));
            double modulation = 0.65 + 0.35 * (0.5 + 0.5 * Math.sin(v / 27 + wavePhase));
            return (int) Math.round((crest - groove) * modulation);
        }

        public int profile(int x, int z) {
            int a = family(x, z, orientation, phase, 56, 3);
            int b = family(x, z, orientation + 1.21, phase2, 81, 2);
            if (a < 0 || b < 0) return Math.min(a, b);
            return Math.min(4, a + b); // low chaotic plates where ridges intersect
        }
    }
    public static Fractures europaFractures(long seed) {
        var rng = RandomSource.create(seed ^ 0x4555524F50414C46L);
        return new Fractures(rng.nextDouble() * Math.TAU, rng.nextDouble() * Math.TAU, rng.nextDouble() * Math.TAU);
    }

    /** Triton's rounded, irregular cantaloupe terrain is not an impact crater or an ice spire field. */
    public record TritonCell(int x, int z, int radius, int depth, int rim, boolean dome, double phase) {
        public int footprint() { return (int) Math.ceil(radius * 1.22); }
        public int profile(int bx, int bz) {
            double dx = (double) bx - x, dz = (double) bz - z;
            double angle = Math.atan2(dz, dx);
            double edge = radius * (1 + 0.085 * Math.cos(3 * angle + phase) + 0.035 * Math.sin(2 * angle - phase));
            double r = Math.hypot(dx, dz) / edge;
            if (dome) {
                if (r >= 1) return 0;
                return (int) Math.round(depth * (1 - smooth(r)));
            }
            if (r < 0.76) return -(int) Math.round(depth * (1 - smooth(r / 0.76)));
            if (r >= 1.08) return 0;
            double edgeRise = 1 - Math.abs(r - 0.92) / 0.16;
            return (int) Math.round(rim * smooth(Math.max(0, edgeRise)));
        }
    }
    public static TritonCell tritonCell(long seed, int rx, int rz) {
        var rng = RandomSource.create(seed ^ (rx * 341873128712L + rz * 132897987541L) ^ 0x545249544F4E4345L);
        if (rng.nextInt(7) == 0) return null; // leave unbroken frost plains
        int x = rx * TRITON_CELL + INSET + rng.nextInt(TRITON_CELL - 2 * INSET);
        int z = rz * TRITON_CELL + INSET + rng.nextInt(TRITON_CELL - 2 * INSET);
        int radius = 12 + rng.nextInt(7);
        boolean dome = rng.nextInt(8) == 0;
        int depth = dome ? 5 + rng.nextInt(3) : 3 + rng.nextInt(2);
        int rim = dome ? 0 : 1 + rng.nextInt(2);
        return new TritonCell(x, z, radius, depth, rim, dome, rng.nextDouble() * Math.TAU);
    }


    /** Continuous sinuous glacial chains, with asymmetric crests and broad traversable valleys. */
    public record Highlands(double direction, double phase, double phase2, double phase3) {
        public int profile(int x, int z) {
            double u = x * Math.cos(direction) + z * Math.sin(direction);
            double v = -x * Math.sin(direction) + z * Math.cos(direction);
            double wave = 17 * Math.sin(v / 92 + phase) + 8 * Math.sin(v / 39 + phase2);
            double signed = wrap(u + wave, 118);
            double d = Math.abs(signed);
            double width = signed < 0 ? 44 : 30; // leeward wall and longer climbable slope
            double crest = smooth(1 - d / width);
            double amplitude = 24 + 8 * Math.sin(v / 104 + phase3)
                    + 3 * Math.sin(v / 22 + phase2) + 2 * Math.sin(v / 8 + phase3);
            double saddle = 0.60 + 0.40 * smooth((Math.sin(v / 66 + phase) + 1) / 2);
            double shoulder = 6 * smooth(1 - Math.abs(wrap(u + wave + 29, 118)) / 22);
            return Mth.clamp((int)Math.round(crest * amplitude * saddle + shoulder), 0, 34);
        }
    }
    public static Highlands tritonHighlands(long seed) {
        var rng = RandomSource.create(seed ^ 0x484947484C414E44L);
        return new Highlands(rng.nextDouble() * Math.TAU, rng.nextDouble() * Math.TAU,
                rng.nextDouble() * Math.TAU, rng.nextDouble() * Math.TAU);
    }
    public static double tritonSurveyWeight(int x, int z, BlockPos center) {
        return smooth((Math.hypot((double)x - center.getX(), (double)z - center.getZ()) - 24) / 48);
    }
    public static double tritonLandingWeight(int x, int z) {
        return smooth((Math.max(Math.abs((double)x), Math.abs((double)z)) - 96) / 72);
    }

    public static double surveyWeight(int x, int z, BlockPos center) {
        return smooth((Math.hypot((double) x - center.getX(), (double) z - center.getZ()) - 16) / 18);
    }
    public static double landingWeight(int x, int z) {
        return smooth((Math.max(Math.abs((double)x), Math.abs((double)z)) - 96) / 24);
    }

    /** Pure-seed protection: existing anchors and every chunk in any laboratory union. */
    public static boolean europaProtectedChunk(long seed, int cx, int cz) {
        if (ANCHORS.size() > MAX_CACHE) ANCHORS.clear();
        if (PROTECTED.size() > MAX_CACHE) PROTECTED.clear();
        return PROTECTED.computeIfAbsent(new CellKey(seed, cx, cz), k -> {
            int rx = Math.floorDiv(cx, EuropaStructureSites.MACRO), rz = Math.floorDiv(cz, EuropaStructureSites.MACRO);
            var a = ANCHORS.computeIfAbsent(new CellKey(seed, rx, rz), r -> new Anchors(
                    EuropaFissureFeature.bestAnchor(seed, rx, rz),
                    EuropaStructureSites.mineOffset(seed, rx, rz),
                    EuropaStructureSites.stationOffset(seed, rx, rz)));
            int off = Math.floorMod(cx, EuropaStructureSites.MACRO) * EuropaStructureSites.MACRO + Math.floorMod(cz, EuropaStructureSites.MACRO);
            return off == a.fissure || off == a.mine || off == a.station
                    || EuropaLabFeature.siteForChunk(seed, cx, cz) != null;
        });
    }
    private static double chunkDistance(int x, int z, int cx, int cz) {
        int minX = cx * 16, minZ = cz * 16;
        double dx = Math.max(0, Math.max((double) minX - x, (double) x - minX - 15));
        double dz = Math.max(0, Math.max((double) minZ - z, (double) z - minZ - 15));
        return Math.hypot(dx, dz);
    }
    private static double protectedWeight(int x, int z, List<BlockPos> protectedChunks) {
        double w = 1;
        for (var c : protectedChunks) w = Math.min(w, smooth((chunkDistance(x, z, c.getX(), c.getZ()) - 4) / 12));
        return w;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var site = FlightSite.at(level.getLevel());
        boolean europa = site == FlightSite.EUROPA;
        if (!europa && site != FlightSite.TRITON) return false;
        int firstX = context.origin().getX() & ~15, firstZ = context.origin().getZ() & ~15;
        int cx = firstX >> 4, cz = firstZ >> 4;
        long seed = level.getSeed();
        if (europa && europaProtectedChunk(seed, cx, cz)) return false; if(!europa&&dev.astralindustries.industrial.TritonVaultStructure.reserved(level,cx,cz))return false;

        var protectedChunks = new ArrayList<BlockPos>();
        if (europa) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (europaProtectedChunk(seed, cx + dx, cz + dz)) protectedChunks.add(new BlockPos(cx + dx, 0, cz + dz));
        }
        var surveys = new ArrayList<BlockPos>(9);
        var survey = europa ? SurveyTarget.EUROPA : SurveyTarget.TRITON;
        int sx = Math.floorDiv(firstX, SurveyTarget.REGION), sz = Math.floorDiv(firstZ, SurveyTarget.REGION);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            surveys.add(survey.siteCenter(seed, sx + dx, sz + dz));
        var fractures = europa ? europaFractures(seed) : null;
        var highlands = europa ? null : tritonHighlands(seed);
        var cells = new ArrayList<TritonCell>(9);
        if (!europa) {
            int rx = Math.floorDiv(firstX, TRITON_CELL), rz = Math.floorDiv(firstZ, TRITON_CELL);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var cell = tritonCell(seed, rx + dx, rz + dz);
                if (cell != null && Math.abs(cell.x() - firstX - 7) <= cell.footprint() + 8
                        && Math.abs(cell.z() - firstZ - 7) <= cell.footprint() + 8) cells.add(cell);
            }
        }
        boolean changed = false;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = firstX; x < firstX + 16; x++) for (int z = firstZ; z < firstZ + 16; z++) {
            int shape = 0;
            if (europa) shape = fractures.profile(x, z);
            else {
                shape = highlands.profile(x, z);
                if (shape <= 6) for (var cell : cells) {
                    int v = cell.profile(x, z);
                    if (Math.abs(v) > 0) shape += (int)Math.round(v * (1 - smooth(highlands.profile(x, z) / 6.0)));
                }
            }
            if (shape == 0) continue;
            double weight = europa ? landingWeight(x, z) : tritonLandingWeight(x, z);
            for (var center : surveys) weight = Math.min(weight, europa ? surveyWeight(x, z, center) : tritonSurveyWeight(x, z, center));
            if (europa) weight = Math.min(weight, protectedWeight(x, z, protectedChunks));
            int offset = (int) Math.round(shape * weight);
            if (offset != 0) changed |= sculpt(level, pos, x, z, offset, europa);
        }
        return changed;
    }

    private static boolean ice(BlockState s, boolean europa) {
        return s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Blocks.SNOW_BLOCK)
                || (europa && s.is(Machines.EUROPA_ICE.get()));
    }
    private static boolean ore(BlockState s, boolean europa) {
        return s.is(Machines.ASTERITE_ORE.get()) || (europa
                ? s.is(Machines.EUROPA_SALT_ORE.get())
                : s.is(Machines.TRITON_CRYSTAL_ORE.get()) || s.is(Blocks.NETHER_QUARTZ_ORE));
    }
    private static boolean sculpt(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int offset, boolean europa) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        int minimum = level.getMinY() + 16, maximum = level.getMaxY() - 12;
        if (surface < minimum || surface > maximum) return false;
        var top = level.getBlockState(p.set(x, surface, z));
        if (!ice(top, europa)) return false;
        int target = Mth.clamp(surface + offset, minimum, maximum);

        // Highlands only add ice in the empty column above the natural top. Do not excavate
        // the underlying substrate, even when a shallow ore vein or cave passes below it.
        if (!europa && offset > 0) {
            if (!level.getFluidState(p.set(x, surface, z)).isEmpty()) return false;
            for (int y = surface + 1; y <= target; y++)
                if (!level.getBlockState(p.set(x, y, z)).isAir()) return false;
            for (int y = surface + 1; y < target; y++) {
                int band = Math.floorMod(y + (int)Math.round(3 * Math.sin(x / 21.0 + z / 31.0)), 9);
                BlockState fill = band < 2 ? Blocks.BLUE_ICE.defaultBlockState()
                        : Machines.TRITON_GLACIAL_ICE.get().defaultBlockState();
                level.setBlock(p.set(x, y, z), fill, 2);
            }
            int capBand = Math.floorMod(target + (int)Math.round(3 * Math.sin(x / 21.0 + z / 31.0)), 9);
            BlockState cap = top.is(Blocks.SNOW_BLOCK) ? top : capBand < 2
                    ? Blocks.BLUE_ICE.defaultBlockState() : Machines.TRITON_GLACIAL_ICE.get().defaultBlockState();
            level.setBlock(p.set(x, target, z), cap, 2);
            return true;
        }

        if (offset < 0) {
            for (int y = surface - 1; y >= target; y--) {
                var s = level.getBlockState(p.set(x, y, z));
                if (ore(s, europa)) { target = y + 1; break; }
                if (!ice(s, europa)) return false;
            }
        }
        if (target == surface) return false;
        // Never expose the ocean, excavate caves, remove ores or create any fluid.
        for (int y = Math.min(surface, target) - 6; y <= surface; y++) {
            var s = level.getBlockState(p.set(x, y, z));
            if (!ice(s, europa) && !ore(s, europa)) return false;
            if (!level.getFluidState(p).isEmpty()) return false;
        }
        if (offset > 0) {
            for (int y = surface + 1; y <= target; y++)
                if (!level.getBlockState(p.set(x, y, z)).isAir()) return false;
            BlockState fill = europa ? (top.is(Machines.EUROPA_ICE.get()) ? top : Blocks.PACKED_ICE.defaultBlockState())
                    : Blocks.BLUE_ICE.defaultBlockState();
            for (int y = surface; y < target; y++) level.setBlock(p.set(x, y, z), fill, 2);
        } else {
            for (int y = target + 1; y <= surface; y++) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        // A dark, muted mineral seam only on the existing Europa ice substrate.
        // This is a visual state of exactly the same block, never a new mineral or resource.
        BlockState surfaceState = europa && offset < 0 && top.is(Machines.EUROPA_ICE.get())
                ? top.setValue(dev.astralindustries.europa.EuropaIceBlock.STAINED, true) : top;
        level.setBlock(p.set(x, target, z), surfaceState, 2);
        return true;
    }
}
