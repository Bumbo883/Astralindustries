package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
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
        if (target == null || !target.hasSurfaceRelay()) return false;
        BlockPos origin = context.origin();
        BlockPos center = target.siteCenter(level.getSeed(), Math.floorDiv(origin.getX(), SurveyTarget.REGION),
                Math.floorDiv(origin.getZ(), SurveyTarget.REGION));
        if ((origin.getX() >> 4) != (center.getX() >> 4) || (origin.getZ() >> 4) != (center.getZ() >> 4)) return false;
        // NOTE: the bunker-footprint exclusion and the T2 shelter candidacy below gate only the
        // BUILDING (applied after the asterite seam), never the vein needed by rovers.
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, center.getX(), center.getZ());
        if (y <= level.getMinY() + 12 || y + 9 >= level.getMaxY()) return false;
        Block foundation = switch (target) {
            case MOON -> Machines.MOONSTONE.get();
            case MARS -> Blocks.RED_TERRACOTTA;
            case EUROPA -> Blocks.PACKED_ICE;
            case TITAN -> Blocks.BROWN_TERRACOTTA;
            case TRITON -> Blocks.BLUE_ICE; case PROXIMA_B, EVENTIDE -> Blocks.BLACKSTONE;
        };
        Block shell = switch (target) {
            case MOON -> Blocks.SMOOTH_STONE;
            case MARS -> Blocks.CUT_RED_SANDSTONE;
            case EUROPA -> Blocks.PRISMARINE_BRICKS;
            case TITAN -> Blocks.CUT_COPPER;
            case TRITON -> Blocks.POLISHED_DEEPSLATE; case PROXIMA_B, EVENTIDE -> Blocks.BLACKSTONE;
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

        if (target == SurveyTarget.MOON) {
            int regionX = Math.floorDiv(origin.getX(), SurveyTarget.REGION);
            int regionZ = Math.floorDiv(origin.getZ(), SurveyTarget.REGION);
            // T2 visible shelter: exactly one candidate region per 10x10-region sector (same center
            // position from siteCenter), and never inside a monumental bunker footprint. The seam
            // above is already placed either way, so rovers keep every vein. With structure
            // generation disabled, neither shelter nor its chest appears (vein still placed above).
            if (structuresEnabled(level) && isShelterRegion(level.getSeed(), regionX, regionZ) && !nearBunkerAnchor(level, center)) {
                buildLunarShelter(level, base, foundation);
            }
        } else {
            boolean marsShelter = target == SurveyTarget.MARS && structuresEnabled(level)
                    && isMarsShelterRegion(level.getSeed(), Math.floorDiv(origin.getX(), SurveyTarget.REGION),
                            Math.floorDiv(origin.getZ(), SurveyTarget.REGION));
            if (target == SurveyTarget.MARS) {
                if (marsShelter) buildMarsShelter(level, base, foundation, shell);
            }
            else if(target==SurveyTarget.EUROPA) {
                int rx=Math.floorDiv(center.getX(),SurveyTarget.REGION),rz=Math.floorDiv(center.getZ(),SurveyTarget.REGION);
                if(structuresEnabled(level)&&dev.astralindustries.europa.EuropaPopulation.markerRegion(rx,rz)){
                    buildRelay(level,base,foundation,dev.astralindustries.europa.EuropaDecor.HULL.get());
                    var frame=dev.astralindustries.europa.EuropaDecor.FRAME.get().defaultBlockState();
                    var lamp=dev.astralindustries.europa.EuropaDecor.LAMP.get().defaultBlockState();
                    for(int x:new int[]{-2,2})for(int z:new int[]{-2,2}){
                        setBlock(level,base.offset(x,0,z),frame);
                        setBlock(level,base.offset(x,x==z?2:1,z),lamp);
                    }
                    setBlock(level,base.offset(1,0,1),Blocks.CHISELED_COPPER.defaultBlockState());
                }
            } else if(target==SurveyTarget.TITAN){
                var lake=dev.astralindustries.industrial.TitanLakePlan.atChunk(level.getSeed(),center.getX()>>4,center.getZ()>>4);
                if(structuresEnabled(level)&&dev.astralindustries.industrial.TitanPopulation.visibleSurvey(level.getSeed(),center))buildTitanSurvey(level,base,foundation);
            } else if(target==SurveyTarget.TRITON){
                if(structuresEnabled(level)&&dev.astralindustries.industrial.TritonPopulation.visibleSurvey(level.getSeed(),center))buildRelay(level,base,foundation,shell);
            } else buildRelay(level, base, foundation, shell);
            if (marsShelter) {
                BlockPos chestPos = base.offset(3, 0, 0);
                setBlock(level, chestPos, Blocks.CHEST.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                                net.minecraft.core.Direction.WEST));
                if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                    chest.setLootTable(net.minecraft.resources.ResourceKey.create(
                            net.minecraft.core.registries.Registries.LOOT_TABLE,
                            net.minecraft.resources.Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/mars_survey_shelter")),
                            level.getRandom().nextLong());
                }
            }
        }
        return true;
    }

    /** One deterministic shelter per 2x2-region sector; seams remain available in every region. */
    public static boolean isMarsShelterRegion(long seed, int regionX, int regionZ) {
        int sectorX = Math.floorDiv(regionX, 2);
        int sectorZ = Math.floorDiv(regionZ, 2);
        var random = net.minecraft.util.RandomSource.create(seed
                ^ (sectorX * 341873128712L + sectorZ * 132897987541L) ^ 0x4D415253L);
        return Math.floorMod(regionX, 2) == random.nextInt(2)
                && Math.floorMod(regionZ, 2) == random.nextInt(2);
    }

    /** Deterministic T2 shelter candidacy: one region per 10x10-region (960-block) sector. */
    public static boolean isShelterRegion(long seed, int regionX, int regionZ) {
        int sectorX = Math.floorDiv(regionX, 10);
        int sectorZ = Math.floorDiv(regionZ, 10);
        var random = net.minecraft.util.RandomSource.create(seed
                ^ (sectorX * 341873128712L + sectorZ * 132897987541L) ^ 0x5453L);
        int candidateX = random.nextInt(10);
        int candidateZ = random.nextInt(10);
        return Math.floorMod(regionX, 10) == candidateX && Math.floorMod(regionZ, 10) == candidateZ;
    }

    /**
     * True when a real lunar shelter stands at this site center (smooth platform footing plus
     * the copper console or the supply chest from {@link #buildLunarShelter}). Vein-only sites
     * (asterite seam without the building) return false. Loaded chunks only — callers must
     * guard with {@code hasChunkAt} on the center column if they cannot tolerate probes.
     */
    public static boolean isRealSurveySite(ServerLevel level, BlockPos center, int nearY) {
        return findRealSiteBase(level, center, nearY) != null;
    }

    /**
     * Finds the exact shelter base near the player: the world-surface heightmap over a FULL
     * chunk recalculates over the shelter roof, so probe a small vertical interval around the
     * player and around the surface, checking each marker only in loaded chunks. Returns the
     * first base (closest vertically to the player) whose markers match, or null.
     */
    public static BlockPos findRealSiteBase(ServerLevel level, BlockPos center, int nearY) {
        if (!level.hasChunkAt(center)) return null;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, center.getX(), center.getZ());
        var candidates = new java.util.TreeSet<Integer>();
        for (int dy = -6; dy <= 6; dy++) candidates.add(nearY + dy);
        for (int dy = 0; dy >= -8; dy--) candidates.add(surface + dy);
        BlockPos best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y : candidates) {
            if (Math.abs(y - nearY) > 6) continue;
            BlockPos base = center.atY(y);
            if (isRealSurveySiteAt(level, base)) {
                int dist = Math.abs(y - nearY);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = base;
                }
            }
        }
        return best;
    }

    public static boolean isRealSurveySiteAt(LevelReader level, BlockPos base) {
        BlockPos platformPos = base.below();
        BlockPos consolePos = base.offset(4, 0, -2);
        BlockPos chestPos = base.offset(3, 0, -2);
        if (!level.hasChunkAt(platformPos) || !level.hasChunkAt(consolePos) || !level.hasChunkAt(chestPos)) return false;
        boolean platform = level.getBlockState(platformPos).is(Blocks.SMOOTH_STONE);
        boolean console = level.getBlockState(consolePos).is(Blocks.COPPER_BLOCK);
        boolean chest = level.getBlockState(chestPos).is(Blocks.CHEST);
        return platform && (console || chest);
    }

    /** Depth below the site base of the first asterite block in the center column, or -1 (loaded chunks only). */
    public static int findVeinDepth(ServerLevel level, BlockPos base) {
        for (int depth = 3; depth <= 34; depth++) {
            BlockPos pos = base.below(depth);
            if (!level.hasChunkAt(pos)) continue;
            if (level.getBlockState(pos).is(Machines.ASTERITE_ORE.get())) return depth;
        }
        return -1;
    }

    private static boolean structuresEnabled(WorldGenLevel level) {
        return !(level.getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || server.structureManager().shouldGenerateStructures();
    }

    private static boolean nearBunkerAnchor(WorldGenLevel level, BlockPos center) {
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (net.minecraft.world.level.ChunkPos anchor : dev.astralindustries.moon.MoonAnchorPlacement.anchorsForSeed(level.getSeed(), 1500, 3)) {
            int dx = Math.abs(centerChunkX - anchor.x());
            int dz = Math.abs(centerChunkZ - anchor.z());
            if (Math.max(dx, dz) <= 8) return true;
        }
        return false;
    }

    private void buildLunarShelter(WorldGenLevel level, BlockPos base, Block foundation) {
        // 13x11 smooth-stone platform (corners skipped), moonstone fill below where air.
        for (int x = -6; x <= 6; x++) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(x) == 6 && Math.abs(z) == 5) continue;
                BlockPos footing = base.offset(x, -1, z);
                if (level.getBlockState(footing).isAir()) {
                    for (int d = 1; d <= 4 && level.getBlockState(footing.below(d)).isAir(); d++) {
                        setBlock(level, footing.below(d), foundation.defaultBlockState());
                    }
                }
                setBlock(level, footing, Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        // Closed module (room x-1..5, z-3..3) in graphite/andesite with a copper band, blue windows and a
        // stepped roof higher than the west porch canopy. Main opening: 3 wide (z-1..1) in the west wall.
        for (int x = -1; x <= 5; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean perimeter = (x == -1 || x == 5 || z == -3 || z == 3);
                if (!perimeter) continue;
                boolean westOpening = (x == -1 && z >= -1 && z <= 1);
                if (!westOpening) {
                    setBlock(level, base.offset(x, 0, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    setBlock(level, base.offset(x, 1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
                    boolean blueWindow = (z == 3 && x >= 2 && x <= 4) || (x == 5 && z >= -1 && z <= 1);
                    setBlock(level, base.offset(x, 2, z), blueWindow
                            ? Blocks.BLUE_STAINED_GLASS.defaultBlockState()
                            : Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
                boolean copperBand = (x == -1 || z == 3);
                setBlock(level, base.offset(x, 3, z), copperBand
                        ? Blocks.COPPER_BLOCK.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        // Stepped room roof: deepslate ring + andesite slab at y4, raised deepslate plateau at y5.
        for (int x = -1; x <= 5; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean perimeter = (x == -1 || x == 5 || z == -3 || z == 3);
                setBlock(level, base.offset(x, 4, z), perimeter
                        ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        for (int x = 1; x <= 3; x++) {
            for (int z = -1; z <= 1; z++) {
                setBlock(level, base.offset(x, 5, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        setBlock(level, base.offset(2, 5, 0), Blocks.COPPER_BLOCK.defaultBlockState());
        // Interior: east console with screens and lantern, central worktable, north storage crates, ceiling light.
        for (int z = -2; z <= 1; z++) setBlock(level, base.offset(4, 0, z), Blocks.COPPER_BLOCK.defaultBlockState());
        setBlock(level, base.offset(4, 1, -1), Blocks.TINTED_GLASS.defaultBlockState());
        setBlock(level, base.offset(4, 1, 1), Blocks.TINTED_GLASS.defaultBlockState());
        setBlock(level, base.offset(4, 1, 0), Blocks.SEA_LANTERN.defaultBlockState());
        for (int x = 1; x <= 2; x++) {
            for (int z = 0; z <= 1; z++) setBlock(level, base.offset(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
        }
        setBlock(level, base.offset(0, 0, -2), Blocks.IRON_BLOCK.defaultBlockState());
        setBlock(level, base.offset(1, 0, -2), Blocks.IRON_BLOCK.defaultBlockState());
        setBlock(level, base.offset(2, 3, 0), Blocks.SEA_LANTERN.defaultBlockState());
        // T2 supply chest beside the console, bound to the tier-2 loot table (new ID; old worlds keep theirs).
        BlockPos chestPos = base.offset(3, 0, -2);
        setBlock(level, chestPos, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                        net.minecraft.core.Direction.WEST));
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setLootTable(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/t2_survey_site")),
                    level.getRandom().nextLong());
        }
        // West porch (alpendre): corner posts and a lower stepped canopy at y3, samples beside it on the south.
        for (int z : new int[]{-3, 3}) {
            for (int y = 0; y <= 2; y++) setBlock(level, base.offset(-6, y, z), Blocks.SMOOTH_STONE.defaultBlockState());
        }
        setBlock(level, base.offset(-6, 2, -3), Blocks.SEA_LANTERN.defaultBlockState());
        for (int x = -6; x <= -2; x++) {
            for (int z = -3; z <= 3; z++) {
                setBlock(level, base.offset(x, 3, z), Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                                net.minecraft.core.Direction.WEST));
            }
        }
        for (int x = -5; x <= -3; x++) setBlock(level, base.offset(x, 0, 4), Blocks.OAK_PLANKS.defaultBlockState());
        for (int x = -2; x <= 2; x++) setBlock(level, base.offset(x, 0, 5), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        // Asymmetric survey mast (preserved composition, moved to the NE platform corner outside the room).
        for (int y = 1; y <= 4; y++) setBlock(level, base.offset(5, y, -4), Blocks.IRON_BLOCK.defaultBlockState());
        setBlock(level, base.offset(6, 4, -4), Blocks.COPPER_BLOCK.defaultBlockState());
        setBlock(level, base.offset(5, 5, -4), Blocks.SEA_LANTERN.defaultBlockState());
        // Corner beacon posts on the south edge.
        for (int[] corner : new int[][]{{-6, 5}, {6, 5}}) {
            setBlock(level, base.offset(corner[0], 1, corner[1]), Blocks.IRON_BLOCK.defaultBlockState());
            setBlock(level, base.offset(corner[0], 2, corner[1]), Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    /** Small open prospecting pavilion, retaining the original beacon, vein and loot location. */
    private void buildMarsShelter(WorldGenLevel level, BlockPos base, Block foundation, Block shell) {
        buildRelay(level, base, foundation, shell);
        var d = dev.astralindustries.mars.MarsDecor.HULL.get().defaultBlockState();
        var frame = dev.astralindustries.mars.MarsDecor.FRAME.get().defaultBlockState();
        var copper = dev.astralindustries.mars.MarsDecor.COPPER.get().defaultBlockState();
        var face = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        // Preserve the 7x7 clipped platform footprint and original underlying ore.
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) {
            if (Math.abs(x)==3&&Math.abs(z)==3) continue;
            setBlock(level,base.offset(x,-1,z),Math.abs(x)==3||Math.abs(z)==3?frame:d);
            for (int y=0;y<=2;y++) {
                var q=base.offset(x,y,z);var current=level.getBlockState(q);
                if(current.is(foundation)||current.is(Blocks.RED_SAND)||current.is(Blocks.ORANGE_TERRACOTTA))
                    setBlock(level,q,Blocks.AIR.defaultBlockState());
            }
        }
        // Four angled pillars, with two low rear wings. The south approach remains open.
        for(int x:new int[]{-2,2})for(int z:new int[]{-2,2}){
            var outward=x<0?net.minecraft.core.Direction.WEST:net.minecraft.core.Direction.EAST;
            setBlock(level,base.offset(x,0,z),frame);
            setBlock(level,base.offset(x,1,z),d);
            setBlock(level,base.offset(x,2,z),dev.astralindustries.mars.MarsDecor.SLOPE.get().defaultBlockState().setValue(face,outward));
        }
        for(int x=-1;x<=1;x++){
            setBlock(level,base.offset(x,0,-2),frame);
            setBlock(level,base.offset(x,1,-2),dev.astralindustries.mars.MarsDecor.GLASS.get().defaultBlockState());
            setBlock(level,base.offset(x,2,-2),copper);
        }
        for(int x=-2;x<=2;x++)for(int z=-3;z<=2;z++){
            if(x==0&&z==0)continue; // retain the central beacon shaft
            var roof=(Math.abs(x)==2||z==-3||z==2)?dev.astralindustries.mars.MarsDecor.SLOPE.get().defaultBlockState().setValue(face,
                z==-3?net.minecraft.core.Direction.NORTH:z==2?net.minecraft.core.Direction.SOUTH:(x<0?net.minecraft.core.Direction.WEST:net.minecraft.core.Direction.EAST)):d;
            setBlock(level,base.offset(x,3,z),roof);
        }
        setBlock(level,base.offset(-1,2,-1),dev.astralindustries.mars.MarsDecor.CEILING.get().defaultBlockState());
        setBlock(level,base.offset(1,2,-1),dev.astralindustries.mars.MarsDecor.CEILING.get().defaultBlockState());
        setBlock(level,base.offset(-1,0,-1),dev.astralindustries.mars.MarsDecor.SAMPLE.get().defaultBlockState().setValue(face,net.minecraft.core.Direction.NORTH));
        setBlock(level,base.offset(1,0,-1),dev.astralindustries.mars.MarsDecor.LOCKER.get().defaultBlockState().setValue(face,net.minecraft.core.Direction.NORTH));
        // Continuous side glazing and a supported copper belt, while preserving both open approaches.
        for(int x:new int[]{-2,2}){
            var outward=x<0?net.minecraft.core.Direction.WEST:net.minecraft.core.Direction.EAST;
            for(int z=-1;z<=0;z++){
                setBlock(level,base.offset(x,0,z),frame);
                setBlock(level,base.offset(x,1,z),dev.astralindustries.mars.MarsDecor.GLASS.get().defaultBlockState());
                setBlock(level,base.offset(x,2,z),copper);
            }
            for(int z:new int[]{-2,2})setBlock(level,base.offset(x,2,z),d);
            setBlock(level,base.offset(x,0,1),frame);
            setBlock(level,base.offset(x,2,1),copper);
        }
        // Original central lightning rod/beacon and copper survey marker stay intact.
        setBlock(level,base.offset(-2,1,1),dev.astralindustries.mars.MarsDecor.LAMP.get().defaultBlockState().setValue(face,net.minecraft.core.Direction.WEST));
        setBlock(level,base.offset(2,1,1),dev.astralindustries.mars.MarsDecor.LAMP.get().defaultBlockState().setValue(face,net.minecraft.core.Direction.EAST));
    }
    /** Natural prospecting beacon, never a fuel-processing facility. The center marker and
     * asterite seam stay in their original coordinate system. */
    private void buildTitanSurvey(WorldGenLevel level,BlockPos base,Block foundation){
        var decor=dev.astralindustries.industrial.TitanDecor.class;
        var frame=dev.astralindustries.industrial.TitanDecor.SURVEY_FRAME.get().defaultBlockState();
        var panel=dev.astralindustries.industrial.TitanDecor.SURVEY_PANEL.get().defaultBlockState();
        for(int x=-3;x<=3;x++)for(int z=-5;z<=4;z++){
            if(Math.abs(x)==3&&(z==-5||z>=2)||Math.abs(x)==2&&z==4)continue;
            var foot=base.offset(x,-1,z);
            boolean supported=false;
            for(int d=0;d<=5;d++){var state=level.getBlockState(foot.below(d));if(!state.isAir()){supported=true;break;}}
            if(!supported)return;
            for(int y=-1;y<=4;y++){
                var s=level.getBlockState(base.offset(x,y,z));
                if(!s.isAir()&&!s.is(foundation)&&!s.is(Blocks.ORANGE_TERRACOTTA)&&!s.is(Blocks.RED_TERRACOTTA)&&!dev.astralindustries.industrial.TitanDecor.ground(s))return;
            }
        }
        for(int x=-3;x<=3;x++)for(int z=-5;z<=4;z++){
            if(Math.abs(x)==3&&(z==-5||z>=2)||Math.abs(x)==2&&z==4)continue;
            var foot=base.offset(x,-1,z);
            for(int d=1;d<=5&&level.getBlockState(foot.below(d)).isAir();d++)setBlock(level,foot.below(d),foundation.defaultBlockState());
            for(int y=0;y<=4;y++)if(!level.getBlockState(base.offset(x,y,z)).isAir())setBlock(level,base.offset(x,y,z),Blocks.AIR.defaultBlockState());
            setBlock(level,foot,frame);
        }
        setBlock(level,base.below(),Blocks.CUT_COPPER.defaultBlockState());
        // Open-ended curved shell. Structural ribs at both ends and center, cream panel spans.
        for(int z=-5;z<=-1;z++)for(int x=-2;x<=2;x++){
            var arch=(z==-5?dev.astralindustries.industrial.TitanDecor.SURVEY_END:z==-1||z==-3?dev.astralindustries.industrial.TitanDecor.SURVEY_RIB:dev.astralindustries.industrial.TitanDecor.SURVEY_ARCH).get();
            setBlock(level,base.offset(x,3,z),arch.defaultBlockState().setValue(dev.astralindustries.industrial.TitanDecor.SurveyArchBlock.FORM,x+2));
        }
        for(int x:new int[]{-2,2})for(int z=-5;z<=-1;z++){
            setBlock(level,base.offset(x,0,z),frame);
            setBlock(level,base.offset(x,1,z),z==-5||z==-1?panel:Blocks.TINTED_GLASS.defaultBlockState());
            setBlock(level,base.offset(x,2,z),panel);
        }
        for(int x=-1;x<=1;x++){
            setBlock(level,base.offset(x,0,-5),frame);
            setBlock(level,base.offset(x,1,-5),Blocks.TINTED_GLASS.defaultBlockState());
            setBlock(level,base.offset(x,2,-5),panel);
        }
        setBlock(level,base.offset(-1,0,-4),dev.astralindustries.industrial.TitanDecor.SURVEY_BENCH.get().defaultBlockState());
        setBlock(level,base.offset(1,0,-4),dev.astralindustries.industrial.TitanDecor.SURVEY_CASE.get().defaultBlockState());
        setBlock(level,base.offset(0,2,-5),Blocks.SEA_LANTERN.defaultBlockState());
        // Original prospecting marker outside the shelter: no pump, refinery, crafting station or free supplies.
        for(int y=0;y<4;y++)setBlock(level,base.above(y),Blocks.LIGHTNING_ROD.defaultBlockState());
        setBlock(level,base.above(4),dev.astralindustries.industrial.TitanDecor.SURVEY_BEACON.get().defaultBlockState());
        setBlock(level,base.offset(1,0,1),dev.astralindustries.industrial.TitanDecor.SURVEY_MARKER.get().defaultBlockState());
        // Align the southern approach to the local terrain when one step is needed.
        for(int x=-1;x<=1;x++){
            var p=base.offset(x,-1,5);var under=level.getBlockState(p.below());
            if(level.getBlockState(p).isAir()&&!under.isAir())
                setBlock(level,p,Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,net.minecraft.core.Direction.NORTH));
        }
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


