package dev.astralindustries.fauna;

import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

public enum PlanetSpecies {
    BASALT_GRAZER("basalt_grazer", FlightSite.MARS, MobCategory.CREATURE, 1.45F, 1.17F, 24, 0.22, 2),
    DUNE_BURROWER("dune_burrower", FlightSite.MARS, MobCategory.MONSTER, 1.26F, 0.76F, 20, 0.27, 4),
    CRIMSON_STALKER("crimson_stalker", FlightSite.MARS, MobCategory.MONSTER, 1.26F, 1.22F, 32, 0.31, 6),
    ICEBREAKER("icebreaker", FlightSite.EUROPA, MobCategory.MONSTER, 1.55F, 0.90F, 22, 0.29, 4),
    AMBER_FLOATER("amber_floater", FlightSite.TITAN, MobCategory.CREATURE, 0.82F, 1.44F, 12, 0.19, 1),
    ICE_WARDEN("ice_warden", FlightSite.TRITON, MobCategory.MONSTER, 1.15F, 1.48F, 36, 0.25, 6),
    // PE-04 lunar fauna (owner-approved boards): neutral crawler on the surface; sentinel is
    // structure-bound only (no biome spawner — see PlanetFauna placement predicate).
    REGOLITH_CRAWLER("regolith_crawler", FlightSite.MOON, MobCategory.CREATURE, 0.95F, 0.55F, 14, 0.20, 3),
    LUNAR_SENTINEL("lunar_sentinel", FlightSite.MOON, MobCategory.MONSTER, 0.90F, 1.60F, 40, 0.24, 5),
    // PE-06.2 deep-water fauna (approved boards): passive glowing Cryolume (sample by interaction,
    // 5-minute recovery) and the territorial Abyssal Hunter (16-block reach from its spawn point).
    CRYOLUME("cryolume", FlightSite.EUROPA, MobCategory.WATER_CREATURE, 1.9F, 1.7F, 8, 0.20, 0),
    ABYSSAL_HUNTER("abyssal_hunter", FlightSite.EUROPA, MobCategory.MONSTER, 2.8F, 1.3F, 48, 0.36, 7), VAULT_CUSTODIAN("vault_custodian", FlightSite.TRITON, MobCategory.MONSTER, 1.90F, 3.0F, 120, 0.19, 7),
    PRISMATIC_GRAZER("prismatic_grazer", FlightSite.PROXIMA_B, MobCategory.CREATURE, 1.50F, 1.50F, 22, 0.22, 0), VOID_GUARDIAN("void_guardian", FlightSite.PROXIMA_B, MobCategory.MONSTER, 1.30F, 2.70F, 120, 0.27, 8);

    private final String id;
    private final FlightSite habitat;
    private final MobCategory category;
    private final float width;
    private final float height;
    private final double health;
    private final double speed;
    private final double damage;

    PlanetSpecies(String id, FlightSite habitat, MobCategory category, float width, float height,
                  double health, double speed, double damage) {
        this.id = id;
        this.habitat = habitat;
        this.category = category;
        this.width = width;
        this.height = height;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
    }

    public String id() { return id; }

    public boolean aquatic() { return this == CRYOLUME || this == ABYSSAL_HUNTER; }
    public FlightSite habitat() { return habitat; }
    public MobCategory category() { return category; }
    public float width() { return width; }
    public float height() { return height; }
    double health() { return health; }
    double speed() { return speed; }
    double damage() { return damage; }

    public boolean canSpawn(ServerLevelAccessor level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (this == REGOLITH_CRAWLER && FlightSite.at(level.getLevel()) == habitat) {
            var state = level.getBlockState(pos.below());
            boolean terrain = level.canSeeSky(pos)
                    && (dev.astralindustries.moon.LunarDecor.naturalGround(state) || state.is(Blocks.SNOW_BLOCK));
            // Concentrated near structures/sites/anchors; sparse elsewhere (group size is in the
            // biome spawner: 2-3 — weight alone would not raise counts for the only creature entry).
            return terrain && (nearStructureOrSite(level, pos) || random.nextFloat() < 0.20F);
        }
        return canSpawn(level, pos);
    }

    private static final java.util.Set<String> CRAWLER_STRUCTURES = java.util.Set.of(
            "crashed_vessel", "lunar_outpost", "lunar_dome", "mining_complex", "research_bunker");

    /** Checks nearby loaded structure references and the physical lunar survey shelter markers. */
    public static boolean nearStructureOrSite(ServerLevelAccessor access, BlockPos pos) {
        var level = access.getLevel();
        var source = level.getChunkSource();
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        var registry = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            var chunk = source.getChunkNow(cx + dx, cz + dz);
            if (chunk == null) continue;
            for (var entry : chunk.getAllReferences().entrySet()) {
                var id = registry.getKey(entry.getKey());
                if (id == null || !id.getNamespace().equals("astral_industries")
                        || !CRAWLER_STRUCTURES.contains(id.getPath())) continue;
                var anchors = entry.getValue().longIterator();
                while (anchors.hasNext()) {
                    var anchor = net.minecraft.world.level.ChunkPos.unpack(anchors.nextLong());
                    var startChunk = source.getChunkNow(anchor.x(), anchor.z());
                    if (startChunk == null) continue;
                    var start = startChunk.getStartForStructure(entry.getKey());
                    if (start == null || !start.isValid()) continue;
                    var box = start.getBoundingBox();
                    int xDistance = Math.max(0, Math.max(box.minX() - pos.getX(), pos.getX() - box.maxX()));
                    int zDistance = Math.max(0, Math.max(box.minZ() - pos.getZ(), pos.getZ() - box.maxZ()));
                    if (xDistance * xDistance + zDistance * zDistance <= 32 * 32) return true;
                }
            }
        }

        int regionX = Math.floorDiv(pos.getX(), SurveyTarget.REGION);
        int regionZ = Math.floorDiv(pos.getZ(), SurveyTarget.REGION);
        var horizontal = pos.atY(0);
        long seed = level.getSeed();
        for (int rx = regionX - 1; rx <= regionX + 1; rx++) {
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++) {
                if (!dev.astralindustries.orbit.SurveySiteFeature.isShelterRegion(seed, rx, rz)) continue;
                var center = SurveyTarget.MOON.siteCenter(seed, rx, rz);
                if (center.distSqr(horizontal) > 40L * 40L || source.getChunkNow(center.getX() >> 4, center.getZ() >> 4) == null) continue;
                int roof = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                        center.getX(), center.getZ());
                if (dev.astralindustries.orbit.SurveySiteFeature.findRealSiteBase(level, center, roof - 4) != null) return true;
            }
        }
        return false;
    }

    public boolean canSpawn(ServerLevelAccessor level, BlockPos pos) {
        // The sentinel never spawns from biome lists (structure overrides / QA invocation only).
        if (this == LUNAR_SENTINEL) return false;
        if (FlightSite.at(level.getLevel()) != habitat) return false;
        if (category == MobCategory.MONSTER
                && (level.getDifficulty() == Difficulty.PEACEFUL || level.getBrightness(LightLayer.BLOCK, pos) >= 8)) return false;
        var state = level.getBlockState(pos.below());
        boolean surface = level.canSeeSky(pos);
        return switch (this) {
            case PRISMATIC_GRAZER -> surface && (state.is(Blocks.BLACKSTONE) || state.is(dev.astralindustries.proxima.ProximaDecor.REGOLITH.get()) || state.is(dev.astralindustries.proxima.ProximaDecor.EXOROCK.get())); case BASALT_GRAZER -> surface && dev.astralindustries.mars.MarsDecor.grazerGround(state);
            case DUNE_BURROWER -> surface && dev.astralindustries.mars.MarsDecor.duneGround(state);
            case CRIMSON_STALKER -> dev.astralindustries.mars.MarsDecor.stalkerGround(state)
                    && (!surface || level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                            pos.getX() + 6, pos.getZ()) > pos.getY() + 5);
            case ICEBREAKER -> dev.astralindustries.europa.EuropaDecor.icebreakerGround(state);
            case AMBER_FLOATER -> surface && (dev.astralindustries.industrial.TitanDecor.ground(state) || state.is(Blocks.ORANGE_TERRACOTTA) || state.is(Blocks.BROWN_TERRACOTTA)
                    || state.is(Blocks.RED_TERRACOTTA));
            case ICE_WARDEN -> surface && (state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SNOW_BLOCK) || dev.astralindustries.industrial.TritonDecor.ground(state))
                    && nearRelay(level.getLevel().getSeed(), pos);
            case REGOLITH_CRAWLER -> surface && (dev.astralindustries.moon.LunarDecor.naturalGround(state) || state.is(Blocks.SNOW_BLOCK));
            case LUNAR_SENTINEL, VAULT_CUSTODIAN, VOID_GUARDIAN -> false;
            case CRYOLUME -> level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                    && dev.astralindustries.europa.EuropaLabFeature.siteWithin(level.getLevel().getSeed(), pos, 48) != null;
            case ABYSSAL_HUNTER -> {
                if (!level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) yield false;
                int surf = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                        pos.getX(), pos.getZ());
                if (surf - pos.getY() < 12) yield false;   // deep water only
                yield dev.astralindustries.europa.EuropaLabFeature.canSpawnHunterClearOfRoutes(level.getLevel(), pos);
            }
        };
    }

    public boolean nearRelay(long seed, BlockPos pos) {
        var target = SurveyTarget.at(habitat);
        int radius = 27;
        var horizontal = pos.atY(0);
        for (int x = Math.floorDiv(pos.getX() - radius, SurveyTarget.REGION);
                x <= Math.floorDiv(pos.getX() + radius, SurveyTarget.REGION); x++) {
            for (int z = Math.floorDiv(pos.getZ() - radius, SurveyTarget.REGION);
                    z <= Math.floorDiv(pos.getZ() + radius, SurveyTarget.REGION); z++) {
                if (target.siteCenter(seed, x, z).distSqr(horizontal) <= radius * radius) return true;
            }
        }
        return false;
    }
}

