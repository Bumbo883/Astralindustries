package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector3f;

/** PE-06.2 Frozen Laboratory: a submerged 21x15 dungeon east of its fissure anchor, reached by a
 *  flooded link of 24-40 blocks from the fissure pool.
 *
 *  Chunk contract: every chunk of a site reads the same reference column (the lab centre) and
 *  therefore reaches the same floor level and the same tunnel level. The link runs at ONE level
 *  for its whole length, so no seam exists between chunks whatever the ice altitude; the altitude
 *  difference to the fissure pool is absorbed by the vertical water shaft at the pool.
 *  A site's chunk union is the set of chunks hit by each segment's X/Z rectangle, merged. Two
 *  neighbouring unions never share a chunk: the overlap is resolved by a priority rule (see
 *  conflictFree), so exactly one site of an overlapping pair is generated — whole — and no chunk is
 *  ever claimed twice (a shared vent/tunnel chunk could otherwise write into a neighbour's rooms).
 *  A chunk writes only its own columns, chunks generated before PE-06.2 are never edited, and a
 *  chunk of a site whose footprint is not on ice writes nothing (every chunk evaluates the same test). */
@net.neoforged.fml.common.EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EuropaLabFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        TYPES.register("europa_lab", EuropaLabFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private EuropaLabFeature() { super(NoneFeatureConfiguration.CODEC); }

    public static final int LAB_W = 21, LAB_D = 15;
    public static final int LINK_MIN = 24, LINK_MAX = 40;
    /** Floor level below the ice surface at the lab centre. */
    private static final int LAB_BELOW_SURFACE = 14;
    /** Tunnel floor is the antechamber roof row (base+4); tunnel water spans base+5..base+8. */
    private static final int ROOF_TO_TUNNEL = 5;

    /** Pure-seed site: fissure anchor chunk corner, link length and lab origin. */
    public record LabSite(BlockPos fissureOrigin, int linkLen, BlockPos labOrigin) {
        public BlockPos labCenter() { return new BlockPos(labOrigin.getX() + 10, 0, labOrigin.getZ() + 7); }
        public int poolShaftX() { return fissureOrigin.getX() + 6; }
        public int tunnelZ() { return fissureOrigin.getZ() + 2; }
    }

    public static int labBaseFor(int referenceSurface) { return referenceSurface - LAB_BELOW_SURFACE; }

    public static int tunnelYFor(int labBase) { return labBase + ROOF_TO_TUNNEL; }

    /** Resolved geometry for one site and one set of levels (shared by generation and tests). */
    record Frame(int labX, int lz, int base, int tunnelY, int shaftX, int poolTop, int v1x, int v2x,
                 BlockState pb, BlockState dark, BlockState copper, BlockState water, BlockState lantern) {}

    static Frame frame(LabSite site, int labBase, int poolTop) {
        int labX = site.labOrigin().getX(), lz = site.labOrigin().getZ(), fx = site.fissureOrigin().getX();
        return new Frame(labX, lz, labBase, tunnelYFor(labBase), fx + 6, poolTop, ventAX(fx, site.linkLen()),
                labX - 6, Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(),
                Blocks.COPPER_BLOCK.defaultBlockState(), Blocks.WATER.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState());
    }

    /** Warm vent kept outside the fissure chunk so it never overwrites the approved pod layout. */
    static int ventAX(int fx, int linkLen) { return Math.max(fx + 18, fx + 6 + linkLen / 3); }

    static long mix(long seed, long a, long b, long salt) {
        long h = seed ^ salt ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    private record CellKey(long seed, int cellX, int cellZ) {}

    /** Potential lab of each macro cell (before the conflict rule): a pure function of the seed. */
    private static final ConcurrentMap<CellKey, Optional<LabSite>> POTENTIAL = new ConcurrentHashMap<>();
    private static final int MAX_POTENTIAL_CACHE = 32768;

    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        POTENTIAL.clear();
    }

    static LabSite potentialCell(long seed, int cellX, int cellZ) {
        CellKey key = new CellKey(seed, cellX, cellZ);
        Optional<LabSite> cached = POTENTIAL.get(key);
        if (cached != null) return cached.orElse(null);
        // All entries are pure seed-derived values; eviction never changes generated sites.
        if (POTENTIAL.size() >= MAX_POTENTIAL_CACHE) POTENTIAL.clear();
        return POTENTIAL.computeIfAbsent(key, k -> {
            int n = EuropaFissureFeature.MACRO_CELL_CHUNKS;
            int best = EuropaFissureFeature.bestAnchor(seed, cellX, cellZ);
            if (best < 0) return Optional.empty();
            int fx = cellX * n + best / n, fz = cellZ * n + best % n;
            int span = LINK_MAX - LINK_MIN + 1;
            int linkLen = LINK_MIN + Math.floorMod(mix(seed, fx, fz, 0x4C4142L), span);
            BlockPos fo = new BlockPos(fx * 16, 0, fz * 16);
            return Optional.of(new LabSite(fo, linkLen, new BlockPos(fo.getX() + 6 + linkLen, 0, fo.getZ())));
        }).orElse(null);
    }

    /** Site anchored at this fissure chunk, or null when the cell has another anchor or the site
     *  loses the overlap rule below. */
    public static LabSite siteForFissure(long seed, int fx, int fz) {
        int n = EuropaFissureFeature.MACRO_CELL_CHUNKS;
        LabSite site = potentialCell(seed, Math.floorDiv(fx, n), Math.floorDiv(fz, n));
        if (site == null || site.fissureOrigin().getX() != fx * 16 || site.fissureOrigin().getZ() != fz * 16) return null;
        return conflictFree(seed, site) ? site : null;
    }

    /** Overlap rule over the unions of the eight neighbouring macro cells: a site is dropped when a
     *  neighbour whose fissure chunk comes first in (x, z) order shares a chunk with its union. The rule
     *  reads potential sites only, so of any overlapping pair exactly one survives whole and generated
     *  unions are pairwise disjoint (no chunk claimed twice, no written cell contested). */
    private static boolean conflictFree(long seed, LabSite site) {
        Set<Long> mine = chunkUnion(site);
        int n = EuropaFissureFeature.MACRO_CELL_CHUNKS;
        int cellX = Math.floorDiv(site.fissureOrigin().getX() >> 4, n);
        int cellZ = Math.floorDiv(site.fissureOrigin().getZ() >> 4, n);
        long key = pack(site.fissureOrigin().getX() >> 4, site.fissureOrigin().getZ() >> 4);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                LabSite other = potentialCell(seed, cellX + dx, cellZ + dz);
                if (other == null || pack(other.fissureOrigin().getX() >> 4, other.fissureOrigin().getZ() >> 4) > key) continue;
                for (long c : chunkUnion(other))
                    if (mine.contains(c)) return false;
            }
        return true;
    }

    /** Every valid site whose chunk union contains (cx,cz). A lab reaches at most 4 chunks east of its
     *  anchor and its skirt and vent pad reach one row north, so only the cell columns {X-1, X} and
     *  cell rows {Z, Z+1} can claim the chunk. */
    public static List<LabSite> sitesForChunk(long seed, int cx, int cz) {
        int cellX = cx >> 3, cellZ = cz >> 3;
        List<LabSite> out = new ArrayList<>(4);
        for (int dx = 0; dx >= -1; dx--)
            for (int dz = 0; dz <= 1; dz++) {
                LabSite site = potentialCell(seed, cellX + dx, cellZ + dz);
                if (site != null && chunkUnion(site).contains(pack(cx, cz)) && conflictFree(seed, site)) out.add(site);
            }
        return out;
    }

    /** First valid site claiming the chunk, or null. */
    public static LabSite siteForChunk(long seed, int cx, int cz) {
        List<LabSite> sites = sitesForChunk(seed, cx, cz);
        return sites.isEmpty() ? null : sites.get(0);
    }

    /** Nearest valid site (fissure pool or lab footprint) within maxDist blocks of pos, or null. */
    public static LabSite siteWithin(long seed, BlockPos pos, int maxDist) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        LabSite best = null;
        long bestD = Long.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                LabSite site = potentialCell(seed, (cx >> 3) + dx, (cz >> 3) + dz);
                if (site == null || !conflictFree(seed, site)) continue;
                long d = Math.min(distToBox(pos, site.fissureOrigin().getX(), site.fissureOrigin().getZ(), 16, 16),
                        distToBox(pos, site.labOrigin().getX(), site.labOrigin().getZ(), LAB_W, LAB_D));
                if (d < bestD) { bestD = d; best = site; }
            }
        return bestD <= (long) maxDist * maxDist ? best : null;
    }

    private static long distToBox(BlockPos pos, int x0, int z0, int w, int d) {
        long dx = Math.max(0, Math.max(x0 - pos.getX(), pos.getX() - (x0 + w - 1)));
        long dz = Math.max(0, Math.max(z0 - pos.getZ(), pos.getZ() - (z0 + d - 1)));
        return dx * dx + dz * dz;
    }

    static long pack(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }

    /** Union of the chunks hit by every segment's X/Z rectangle (block coordinates, inclusive).
     *  Segments: fissure chunk (pool, shaft, pod, rim); shaft and link tunnel with walls and roof;
     *  the two vent cavities; the lab footprint with its skirt ring (x -1..21, z -1..15). */
    public static Set<Long> chunkUnion(LabSite site) {
        Set<Long> union = new HashSet<>();
        int fx = site.fissureOrigin().getX(), fz = site.fissureOrigin().getZ();
        int labX = site.labOrigin().getX(), shaftX = fx + 6;
        int v1x = ventAX(fx, site.linkLen()), v2x = labX - 6;
        addSegment(union, fx, fz, fx + 15, fz + 15);
        addSegment(union, shaftX - 1, fz + 1, labX + 2, fz + 4);
        addSegment(union, v1x - 1, fz + 7, v1x + 1, fz + 9);
        addSegment(union, v2x - 1, fz - 5, v2x + 1, fz - 3);
        addSegment(union, labX - 1, fz - 1, labX + LAB_W, fz + LAB_D);
        return union;
    }

    private static void addSegment(Set<Long> union, int minX, int minZ, int maxX, int maxZ) {
        int cx0 = Math.floorDiv(minX, 16), cx1 = Math.floorDiv(maxX, 16);
        int cz0 = Math.floorDiv(minZ, 16), cz1 = Math.floorDiv(maxZ, 16);
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++)
                union.add(pack(cx, cz));
    }

    /** 3D distance from pos to the safe link centre line (pool shaft -> hatch shaft). */
    public static double distanceToTunnel(LabSite site, int tunnelY, BlockPos pos) {
        Vector3f a = new Vector3f(site.poolShaftX() + 0.5F, tunnelY + 1.0F, site.tunnelZ() + 1.0F);
        Vector3f b = new Vector3f(site.labOrigin().getX() + 2.5F, tunnelY + 1.0F, site.tunnelZ() + 1.0F);
        Vector3f p = new Vector3f(pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F);
        Vector3f ab = new Vector3f(b).sub(a);
        Vector3f ap = new Vector3f(p).sub(a);
        float denom = ab.lengthSquared();
        float t = denom == 0F ? 0F : Math.clamp(ap.dot(ab) / denom, 0F, 1F);
        Vector3f closest = new Vector3f(a).add(ab.mul(t));
        return closest.distance(p);
    }

    public static final double HUNTER_CLEARANCE = 20.0;
    private static final int HUNTER_SITE_RADIUS = 64;

    /**
     * Conservative spawn distance measured from the entity's feet to the navigable volume,
     * not a centerline. Includes the surface entrance, vertical shaft, both tunnel lanes,
     * hatch approach and the laboratory route below it.
     */
    public static double hunterRouteDistanceSquared(LabSite site, int labBase, int poolTop,
                                                     double x, double y, double z) {
        int sx = site.poolShaftX(), sz = site.tunnelZ(), lx = site.labOrigin().getX();
        int tunnel = tunnelYFor(labBase);
        double shaft = boxDistanceSquared(x, y, z, sx, Math.min(tunnel, poolTop), sz,
                sx + 1, Math.max(tunnel + 4, poolTop + 4) + 2, sz + 2);
        double link = boxDistanceSquared(x, y, z, sx, tunnel, sz, lx + 3, tunnel + 4, sz + 2);
        double hatch = boxDistanceSquared(x, y, z, lx + 2, labBase + 1, sz,
                lx + 3, tunnel + 4, sz + 2);
        int lz = site.labOrigin().getZ();
        double lab = boxDistanceSquared(x, y, z, lx, labBase + 1, lz,
                lx + LAB_W, labBase + 4, lz + LAB_D);
        return Math.min(Math.min(shaft, link), Math.min(hatch, lab));
    }

    private static double boxDistanceSquared(double x, double y, double z,
            double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double dx = Math.max(0.0, Math.max(minX - x, x - maxX));
        double dy = Math.max(0.0, Math.max(minY - y, y - maxY));
        double dz = Math.max(0.0, Math.max(minZ - z, z - maxZ));
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean hasHunterRouteClearance(LabSite site, int labBase, int poolTop,
                                                  double x, double y, double z) {
        return hunterRouteDistanceSquared(site, labBase, poolTop, x, y, z)
                >= HUNTER_CLEARANCE * HUNTER_CLEARANCE;
    }

    /** Preserve the site-radius requirement, but reject spawns near any eligible route, not just
     * the closest site. Heights use the same undecorated generator as place(). */
    public static boolean canSpawnHunterClearOfRoutes(ServerLevel level, BlockPos pos) {
        long seed = level.getSeed();
        int n = EuropaFissureFeature.MACRO_CELL_CHUNKS;
        int cellX = Math.floorDiv(pos.getX() >> 4, n), cellZ = Math.floorDiv(pos.getZ() >> 4, n);
        boolean nearby = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LabSite site = potentialCell(seed, cellX + dx, cellZ + dz);
                if (site == null) continue;
                BlockPos f = site.fissureOrigin(), l = site.labOrigin();
                long horizontal = Math.min(distToBox(pos, f.getX(), f.getZ(), 16, 16),
                        distToBox(pos, l.getX(), l.getZ(), LAB_W, LAB_D));
                if (horizontal > HUNTER_SITE_RADIUS * HUNTER_SITE_RADIUS || !conflictFree(seed, site)) continue;
                nearby = true;
                // Skip expensive noise sampling if horizontal distance already guarantees clearance.
                double routeXZ = boxDistanceSquared(pos.getX() + .5, 0, pos.getZ() + .5,
                        site.poolShaftX(), 0, l.getZ(), l.getX() + LAB_W, 0, l.getZ() + LAB_D);
                if (routeXZ >= HUNTER_CLEARANCE * HUNTER_CLEARANCE) continue;
                int ref = genHeight(level, site.labCenter().getX(), site.labCenter().getZ());
                int poolTop = naturalPoolTop(level, site);
                if (!hasHunterRouteClearance(site, labBaseFor(ref), poolTop,
                        pos.getX() + .5, pos.getY(), pos.getZ() + .5)) return false;
            }
        }
        return nearby;
    }

    public static boolean structuresEnabled(WorldGenLevel level) {
        return !(level.getLevel() instanceof ServerLevel server)
                || server.structureManager().shouldGenerateStructures();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (FlightSite.at(level.getLevel()) != FlightSite.EUROPA) return false;
        if (!structuresEnabled(level)) return false;
        BlockPos origin = context.origin();
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        List<LabSite> sites = sitesForChunk(level.getSeed(), cx, cz);
        boolean wrote = false;
        for (LabSite site : sites) {
            if(!EuropaPopulation.allowsLab(level.getSeed(),site)) continue;
            int ref = genHeight(level, site.labCenter().getX(), site.labCenter().getZ());
            if (ref <= 0) continue;
            int labBase = labBaseFor(ref);
            if (labBase - 6 < level.getMinY() + 8 || labBase + 16 >= level.getMaxY()) continue;
            if (!footprintOnIce(level, site)) continue;
            int poolTop = naturalPoolTop((ServerLevel) level.getLevel(), site);
            wrote |= buildLayout(level, site, labBase, poolTop, pos -> (pos.getX() >> 4) == cx && (pos.getZ() >> 4) == cz);
        }
        return wrote;
    }

    /** Stable site-level check; decorated neighboring chunks must not veto one slice only. */
    private static boolean footprintOnIce(WorldGenLevel level, LabSite site) {
        var server = (ServerLevel) level.getLevel();
        var source = server.getChunkSource();
        var center = site.labCenter();
        var generator = source.getGenerator();
        int h = generator.getBaseHeight(center.getX(), center.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                server, source.randomState());
        if (h <= server.getMinY()) return false;
        var top = generator.getBaseColumn(center.getX(), center.getZ(), server, source.randomState()).getBlock(h - 1);
        return top.is(Blocks.PACKED_ICE) || top.is(Blocks.BLUE_ICE) || top.is(Machines.EUROPA_ICE.get())
                || top.is(Blocks.SNOW_BLOCK) || top.is(Blocks.ICE);
    }

    /** Terrain height straight from the dimension generator: a pure function of (seed, x, z), identical
     *  whichever chunk asks and in whatever order chunks decorate. (Reading another chunk's heightmap or
     *  blocks during decoration is order-dependent and made neighbouring slices disagree on the level.) */
    private static int genHeight(WorldGenLevel level, int x, int z) {
        return genHeight((ServerLevel) level.getLevel(), x, z);
    }

    private static int naturalPoolTop(ServerLevel level, LabSite site) {
        int fx=site.fissureOrigin().getX(), fz=site.fissureOrigin().getZ();
        int h=genHeight(level,fx+3,fz+7);
        // The dedicated shaft and its dry exit ledge must reach the actual local ice surface.
        for(int x=site.poolShaftX();x<=site.poolShaftX()+1;x++)
            for(int z=site.tunnelZ();z<=site.tunnelZ()+1;z++)
                h=Math.max(h,genHeight(level,x,z));
        return h-5;
    }
    private static int genHeight(ServerLevel server, int x, int z) {
        var source = server.getChunkSource();
        return source.getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, server,
                source.randomState());
    }

    /** Writes every layout cell that falls inside the include predicate (one chunk at a time in
     *  generation; the whole layout in GameTests). */
    public static boolean buildLayout(WorldGenLevel level, LabSite site, int labBase, int poolTop,
                                      Predicate<BlockPos> include) {
        Frame f = frame(site, labBase, poolTop);
        int yMin = Math.min(labBase - 6, Math.min(f.tunnelY(), poolTop) - 2);
        int yMax = Math.max(labBase + 10, Math.max(f.tunnelY() + 6, poolTop + 6));
        for (int x = f.shaftX() - 1; x <= f.labX() + LAB_W; x++)
            for (int y = yMin; y <= yMax; y++)
                for (int z = f.lz() - 5; z <= f.lz() + LAB_D; z++) {
                    BlockState s = stateAt(f, x, y, z);
                    if (s == null) continue;
                    BlockPos p = new BlockPos(x, y, z);
                    if (include.test(p)) level.setBlock(p, s, 2);
                }
        BlockPos sign = new BlockPos(f.labX() + 1, labBase + 3, f.lz() + 2);
        if (include.test(sign)) EuropaStructureSites.wallSign(level, new BlockPos(f.labX(), labBase + 3, f.lz() + 2),
                Direction.EAST, new String[]{"LABORATÓRIO", "CONGELADO"}, DyeColor.WHITE);
        chest(level, new BlockPos(f.labX() + 4, labBase + 1, f.lz()+1), "chests/europa_lab_antechamber", include);
        // The research compartment deliberately contains no loot until the console is reactivated.
        return true;
    }

    private static void chest(WorldGenLevel level, BlockPos pos, String table, Predicate<BlockPos> include) {
        if (!include.test(pos)) return;
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, table)), level.getRandom().nextLong());
        }
    }

    private static BlockState chestFacingWest() {
        return Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
    }

    /** Keep the original chest and its entire protected compartment in the same chunk. At a
     *  chunk edge the cabinet moves one cell inward, so upgrading a partial old site cannot
     *  generate a second reward or block the old chest from a neighbouring new chunk. */
    static BlockPos researchReward(BlockPos console) {
        return new BlockPos(researchRewardX(console.getX() + 7), console.getY(), console.getZ() - 1);
    }

    private static int researchRewardX(int originalX) {
        int localX = Math.floorMod(originalX, 16);
        return originalX + (localX == 0 ? 1 : localX == 15 ? -1 : 0);
    }

    /** Compact 3x3x4 compartment. The two-cell west grille is removed only on unlock.
     *  All six faces are protected, and the air above the cabinet permits a real chest lid. */
    static BlockState researchRewardState(int dx, int dy, int dz) {
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1 || dy < -1 || dy > 2) return null;
        if (dy == -1 || dy == 2) return VaultSecurity.ALLOY.get().defaultBlockState();
        if (dx == -1 && dz == 0) return VaultSecurity.GRATE.get().defaultBlockState();
        if (dx != 0 || dz != 0)
            return (dy == 1 && dz != 0 ? VaultSecurity.GLASS.get() : VaultSecurity.PANEL.get()).defaultBlockState();
        return dy == 0 ? VaultSecurity.SEALED_CABINET.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /** Called only by the legitimately reactivated console. Fail closed for an unavailable or
     *  incomplete new compartment. Legacy or already-opened chests are never touched. */
    static boolean releaseResearchReward(ServerLevel level, BlockPos console) {
        BlockPos reward = researchReward(console);
        if (!level.hasChunkAt(reward)) return false;
        if (!level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())) return true;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos q = reward.offset(dx, dy, dz);
            BlockState expected = researchRewardState(dx, dy, dz);
            if (!level.hasChunkAt(q) || !level.getBlockState(q).is(expected.getBlock())) return false;
        }
        if (!level.setBlockAndUpdate(reward, chestFacingWest())) return false;
        if (!(level.getBlockEntity(reward) instanceof ChestBlockEntity chest)) {
            level.setBlockAndUpdate(reward, VaultSecurity.SEALED_CABINET.get().defaultBlockState());
            return false;
        }
        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_lab")),
                net.minecraft.util.RandomSource.create(level.getSeed() ^ reward.asLong()).nextLong());
        chest.setChanged();
        for (int dy = 0; dy <= 1; dy++) level.setBlockAndUpdate(reward.offset(-1, dy, 0), Blocks.AIR.defaultBlockState());
        return true;
    }
    /** Vent seabed (3x3 at tunnel-4), 3x3 warm cavity kept open to the water, chimney and updraft. */
    private static BlockState ventState(Frame f, int x, int y, int z, int vx, int vz) {
        if (Math.abs(x - vx) > 1 || Math.abs(z - vz) > 1) return null;
        if (y == f.tunnelY() - 4) return f.dark();
        if (x == vx && z == vz) {
            if (y == f.tunnelY() - 3 || y == f.tunnelY() - 2) return Machines.HYDROTHERMAL_VENT.get().defaultBlockState();
            if (y == f.tunnelY() - 1) return Machines.HYDROTHERMAL_SULFIDE.get().defaultBlockState();
            if (y >= f.tunnelY() && y <= f.tunnelY() + 4)
                return Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BlockStateProperties.DRAG, false);
        }
        if (y >= f.tunnelY() - 3 && y <= f.tunnelY() + 4) return f.water();
        return null;
    }

    /** Cell rule set for the whole layout; null keeps the terrain. Precedence, most specific first:
     *  vents, pool shaft, link tunnel, then the lab (skirt, solid mass, roof, interior, partitions). */
    /** Cosmetic dry-room and portal skin. Preserve the original deterministic layout, all
     * water, vents, floor/cap seals, reward compartment, functional cells, and chunk union. */
    static BlockState stateAt(Frame f,int x,int y,int z){
        BlockState st=originalStateAt(f,x,y,z);
        int rx=x-f.labX(),rz=z-f.lz(),dy=y-f.base();
        if(st==null)return null;
        // The sealed cabinet, barriers, pressure hatch, oxygen, generator and cable retain their exact state.
        if(st.is(Machines.MANUAL_DOOR.get())){
            if(rz==8&&(rx==9||rx==10))return st.setValue(ManualDoorBlock.STATION_PANEL,1+(dy-1)*2+(rx-9));
            if(rx==14&&rz==11)return st.setValue(ManualDoorBlock.STATION_PANEL,12+dy);
            return st;
        }
        var hull=EuropaDecor.HULL.get().defaultBlockState();var frame=EuropaDecor.FRAME.get().defaultBlockState();var amber=EuropaDecor.LIGHT.get().defaultBlockState();
        // Recess the dry-room lamps into the ceiling; never change the shaft/vent anti-freeze lighting.
        boolean lamp=(rx==9&&rz==9)||(rx==17&&rz==11);
        if(lamp&&dy==3&&st.is(Blocks.SEA_LANTERN))return Blocks.AIR.defaultBlockState();
        if(lamp&&dy==4&&st.is(Blocks.PRISMARINE_BRICKS))return amber;
        // Existing pressure boundary between the research wing and the original subterranean mass.
        if(rx==4&&rz>=9&&rz<=14&&dy>=1&&dy<=3&&st.is(Blocks.DEEPSLATE))return dy==3?frame:hull;
        // Dry antechamber egress: one lane remains open to descend, one supported climbing lane for return.
        if(rz==3&&dy>=1&&dy<=3&&st.isAir()){
            if(rx==1)return frame;
            if(rx==2)return Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING,Direction.EAST);
        }
        if(rx>=5&&rx<=20&&rz>=9&&rz<=14){
            if(st.is(Blocks.PRISMARINE_BRICKS)||st.is(Blocks.COPPER_BLOCK)){
                // Preserve full-block floor, ceiling and exterior sealed walls; only their material changes.
                if(dy==0)return (rx==9||rx==10||rz==11)?frame:hull;
                if(dy==4)return (rx==6||rx==13||rx==16||rz==11)?frame:hull;
                if(dy>=1&&dy<=3)return dy==3&&(rx%3==0||rz==14)?amber:(dy==3||rx==14)?frame:hull;
            }
            if(st.isAir()&&dy>=1&&dy<=2){
                // Two-stage contained samples near the science bench; keep the central aisle,
                // door at 14,11 and the entire reward approach unobstructed.
                if((rx==7||rx==9)&&rz==13)return (dy==1?EuropaDecor.LAB_SPECIMEN_LOWER:EuropaDecor.LAB_SPECIMEN_UPPER).get().defaultBlockState();
                if(rx==8&&rz==13)return dy==1?frame:EuropaDecor.LAB_SCIENCE_CONSOLE.get().defaultBlockState();
                if(rx==6&&rz==12&&dy==1)return EuropaDecor.CRYO_CRATE.get().defaultBlockState();
                if(rx==12&&rz==13)return dy==1?frame:EuropaDecor.LAB_CRYO_COIL.get().defaultBlockState();
                if(rx==16&&rz==13&&dy==1)return EuropaDecor.CRYO_CRATE.get().defaultBlockState();
                if(rx==17&&rz==13&&dy==1)return EuropaDecor.LAB_SCIENCE_CONSOLE.get().defaultBlockState();
            }
        }
        // Antechamber: leave the east wall, north emergency-chest wall and hatch floor/roof intact.
        if(rx>=0&&rx<=4&&rz>=0&&rz<=5){
            if(st.is(Blocks.PRISMARINE_BRICKS)&&dy==4&&(rx!=2||(rz!=2&&rz!=3)))return rx==1||rx==3?frame:hull;
            if(st.is(Blocks.PRISMARINE_BRICKS)&&rz==0&&rx>=1&&rx<=3&&dy>=1&&dy<=3)return dy==3?amber:hull;
            if(st.is(Blocks.PRISMARINE_BRICKS)&&dy>=1&&dy<=3&&(rx==0||rz==5))
                return dy==3?frame:hull;
            if(st.is(Blocks.PRISMARINE_BRICKS)&&dy==0&&rx>=1&&rx<=3&&(rz==1||rz==4))return frame;
            // Supplies are stored on the side of the chamber, not on the 2-cell hatch descent.
            if(st.isAir()&&rx==4&&rz==4&&dy==1)return EuropaDecor.CRYO_CRATE.get().defaultBlockState();
        }
        // Distinguish the submerged corridor using pressure-safe solid wall bands only;
        // no edits to water, vents, shaft, hatch, underlying original ice or six-face reward.
        if(rx>=5&&rx<=20&&rz==8&&dy>=1&&dy<=3&&st.is(Blocks.PRISMARINE_BRICKS))return dy==3?frame:hull;
        return st;
    }

    private static BlockState originalStateAt(Frame f, int x, int y, int z) {
        int labX = f.labX(), lz = f.lz(), base = f.base(), tunnelY = f.tunnelY();
        int rx = x - labX, rz = z - lz, dy = y - base;
        int rewardX = researchRewardX(labX + 19);
        BlockState rewardState = researchRewardState(x - rewardX, dy - 1, rz - 9);
        if (rewardState != null) return rewardState;
        boolean inFoot = rx >= 0 && rx < LAB_W && rz >= 0 && rz < LAB_D;
        boolean tunnelZ = z == lz + 2 || z == lz + 3;
        BlockState vent = ventState(f, x, y, z, f.v1x(), lz + 8);
        if (vent == null) vent = ventState(f, x, y, z, f.v2x(), lz - 4);
        if (vent != null) return vent;
        int shaftLow = Math.min(tunnelY, f.poolTop()), shaftHigh = Math.max(tunnelY + 4, f.poolTop() + 4);
        if (x == f.shaftX() && tunnelZ && y >= shaftLow && y <= shaftHigh) return f.water();
        // Clear the actual mouth above each water lane; packed ice used to cap both lanes.
        if (x == f.shaftX() && tunnelZ && y > shaftHigh && y <= shaftHigh + 2) return Blocks.AIR.defaultBlockState();
        // A solid ice ledge at water level provides a step back onto the surface.
        int ledgeY=Math.max(shaftHigh,tunnelY+4);
        if (x == f.shaftX()+1 && tunnelZ && y == ledgeY) return Blocks.PACKED_ICE.defaultBlockState();
        if (x == f.shaftX()+1 && tunnelZ && y > ledgeY && y <= ledgeY+2) return Blocks.AIR.defaultBlockState();
        // Keep the two-block shaft mouth lit so vanilla ice cannot seal the return route.
        if (x == f.shaftX() && (z == lz + 1 || z == lz + 4) && y >= shaftLow - 1 && y <= shaftHigh + 1) return y == shaftHigh ? f.lantern() : y==shaftHigh+1?EuropaDecor.FRAME.get().defaultBlockState():f.pb();
        if (x == f.shaftX() + 1 && (z == lz + 1 || z == lz + 4) && y >= tunnelY + 4 && y <= shaftHigh + 1) return f.pb();
        if (x == f.shaftX() - 1 && (z == lz + 1 || z == lz + 4) && y >= shaftLow - 1
                && y <= Math.min(tunnelY - 1, f.poolTop() - 1)) return f.pb();
        if (x >= f.shaftX() && x <= labX + 2) {
            if (tunnelZ && y >= tunnelY && y <= tunnelY + 3) return f.water();
            if (tunnelZ && y == tunnelY - 1 && x < labX) return f.dark();
            if ((z == lz + 1 || z == lz + 4) && y >= tunnelY - 1 && y <= tunnelY + 3) return f.pb();
            if (z >= lz + 1 && z <= lz + 4 && y == tunnelY + 4) return f.pb();
        }
        if (!inFoot && !(rx >= -1 && rx <= LAB_W && rz >= -1 && rz <= LAB_D)) return null;
        if (dy >= -6 && dy <= -1 && rx >= -1 && rx <= LAB_W && rz >= -1 && rz <= LAB_D) return f.dark();
        if (!inFoot) return null;
        boolean beaconColumn = rx == 19 && rz == 1;
        if (rx >= 4 && rx <= 19 && rz >= 0 && rz <= 5 && dy >= 5 && dy <= 8 && !beaconColumn) return f.pb();
        if (rx == 5 && rz >= 0 && rz <= 5 && dy >= 1 && dy <= 3) return f.pb();
        if (dy == 0) return f.pb();
        if (dy == 4) {
            if (rx == 2 && (rz == 2 || rz == 3)) return Machines.LAB_HATCH.get().defaultBlockState();
            if (rx == 0 || rx == LAB_W - 1 || rz == 0 || rz == LAB_D - 1) return f.copper();
            return f.pb();
        }
        if (dy < 1 || dy > 3) {
            if (beaconColumn) {
                if (dy == 5 || dy == 6 || dy == 7) return Blocks.IRON_BLOCK.defaultBlockState();
                if (dy == 8) return f.lantern();
                if (dy == 9) return f.copper();
            }
            return null;
        }
        if (rx == 2 && rz == 0 && dy == 2) return Machines.LAB_AIRLOCK_PANEL.get().defaultBlockState();
        if (rx == 0 && rz == 4 && dy == 1) return Machines.MANUAL_OXYGEN.get().defaultBlockState();
        if (rx == 4 && rz == 1 && dy == 1) return chestFacingWest();

        if (rx == 10 && rz == 10 && dy == 1) return Machines.GENERATOR.get().defaultBlockState();
        if (rx == 11 && rz == 10 && dy == 1) return Machines.CABLE.get().defaultBlockState();
        if (rx == 12 && rz == 10 && dy == 1) return Machines.LAB_CONSOLE.get().defaultBlockState();
        if (rx == 9 && rz == 9 && dy == 3) return f.lantern();
        if (rx == 17 && rz == 11 && dy == 3) return f.lantern();
        if (rx == 8 && rz == 6 && dy == 3) return f.lantern();
        if (rz == 5 && rx >= 0 && rx <= 4) {
            if (rx == 2 && dy <= 2) return Machines.LAB_BARRIER_DOOR.get().defaultBlockState();
            return f.pb();
        }
        if ((rz == 6 || rz == 7) && rx >= 0 && rx <= 16) return f.water();
        if (rz == 8 && rx >= 5 && rx <= 20) {
            if (rx == 9 || rx == 10) return Machines.MANUAL_DOOR.get().defaultBlockState().setValue(ManualDoorBlock.SEAL_SOUTH, true);
            return f.pb();
        }
        if (rx >= 0 && rx <= 4 && rz >= 8) return f.dark();
        if ((rz == 6 || rz == 7) && rx >= 17) return f.dark();
        if (rx == 14 && rz >= 8) {
            if (rz == 11) return Machines.MANUAL_DOOR.get().defaultBlockState();
            return f.pb();
        }
        if (rx == 0 || rx == LAB_W - 1 || rz == 0 || rz == LAB_D - 1) return f.pb();
        return Blocks.AIR.defaultBlockState();
    }
}
