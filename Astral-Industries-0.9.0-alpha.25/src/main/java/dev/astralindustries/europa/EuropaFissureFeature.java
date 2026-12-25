package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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

/** PE-06.1: the whole glacial fissure + Submerged Observatory, contained in ONE chunk (16x16 columns),
 *  built by code in the style of SurveySiteFeature. Atomic verify-then-carve: any invalid terrain aborts
 *  without writing a single block. Layout follows the approved board 21 (planta 16x16):
 *  rim ring, flooded pool (cols 1-6), recessed staircase, catwalk, 3x3 airlock (panel + doors + 1x2 hatch),
 *  dry room (chest/bench/O2 unit), deepslate foundations. W = topmost water block;
 *  floor levels are floor-block levels relative to W (deck +3, rim +8, bottom -5). */
public final class EuropaFissureFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        TYPES.register("europa_fissure", EuropaFissureFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private EuropaFissureFeature() { super(NoneFeatureConfiguration.CODEC); }

    public static final int MACRO_CELL_CHUNKS = 8;   // 128-block anchor cell
    public static final int SITE_MARGIN = 128;       // preferred exclusion margin (see bestAnchor note)

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (dev.astralindustries.rocket.FlightSite.at(level.getLevel()) != dev.astralindustries.rocket.FlightSite.EUROPA)
            return false;
        if (!structuresEnabled(level)) return false;
        BlockPos origin = context.origin();
        int chunkX = origin.getX() >> 4, chunkZ = origin.getZ() >> 4;
        if (!EuropaPopulation.observatoryCell(chunkX>>3,chunkZ>>3)||!isAnchorChunk(level.getSeed(), chunkX, chunkZ)) return false;
        int W = chooseWaterline(level, origin);
        if (W < 0) return false;
        return buildSubmergedLayout(level, origin, W);
    }

    /** No fissure overlapping a survey site: scoring uses the distance to the nearest Europa survey-site center. */
    public static int nearestSiteDistance(long seed, int chunkX, int chunkZ) {
        int cx = chunkX * 16 + 8, cz = chunkZ * 16 + 8;
        int best = Integer.MAX_VALUE;
        int r0x = Math.floorDiv(cx, SurveyTarget.REGION), r0z = Math.floorDiv(cz, SurveyTarget.REGION);
        for (int rx = r0x - 2; rx <= r0x + 2; rx++)
            for (int rz = r0z - 2; rz <= r0z + 2; rz++) {
                var center = SurveyTarget.EUROPA.siteCenter(seed, rx, rz);
                long dx = center.getX() - cx, dz = center.getZ() - cz;
                int dist = (int) Math.sqrt(dx * dx + dz * dz);
                best = Math.min(best, dist);
            }
        return best;
    }

    /** Deterministic anchor: the chunk of the macro-cell farthest from any survey-site center
     *  (tie-break by chunk offset). Survey sites repeat every 96-block region, so a literal 128-block
     *  margin is unsatisfiable; the hard floor below keeps fissures clear of every landing flat. */
    /** Survey sites repeat every 96-block region, so the nearest-site distance caps around ~32 blocks;
     *  the floor below is the measured value across seeds (see europa_fissure_anchor) and keeps fissures
     *  clear of every landing flat. Provisional pending owner approval. */
    public static final int MIN_SITE_DISTANCE = 32;

    /** Returns the anchor chunk offset (x * 8 + z) inside the macro-cell, or -1 when the cell is unviable. */
    public static int bestAnchor(long seed, int cellX, int cellZ) {
        int best = -1, bestScore = -1;
        for (int ox = 0; ox < MACRO_CELL_CHUNKS; ox++)
            for (int oz = 0; oz < MACRO_CELL_CHUNKS; oz++) {
                int chunkX = cellX * MACRO_CELL_CHUNKS + ox, chunkZ = cellZ * MACRO_CELL_CHUNKS + oz;
                int score = nearestSiteDistance(seed, chunkX, chunkZ);
                if (score > bestScore) {
                    bestScore = score;
                    best = ox * MACRO_CELL_CHUNKS + oz;
                }
            }
        return bestScore >= MIN_SITE_DISTANCE ? best : -1;
    }

    public static boolean isAnchorChunk(long seed, int chunkX, int chunkZ) {
        int cellX = chunkX >> 3, cellZ = chunkZ >> 3;
        int best = bestAnchor(seed, cellX, cellZ);
        if (best < 0) return false;
        return (chunkX & (MACRO_CELL_CHUNKS - 1)) == best / MACRO_CELL_CHUNKS
                && (chunkZ & (MACRO_CELL_CHUNKS - 1)) == best % MACRO_CELL_CHUNKS;
    }

    /** Verify-then-carve: returns the waterline W (topmost water block) or -1 to abort without writing. */
    private int chooseWaterline(WorldGenLevel level, BlockPos origin) {
        int maxH = Integer.MIN_VALUE, minH = Integer.MAX_VALUE;
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++) {
                int h = height(level, origin, cx, cz);
                maxH = Math.max(maxH, h);
                minH = Math.min(minH, h);
            }
        if (maxH - minH > 12) return -1;                    // uneven ice field: abort
        int W = minH - 5;                                   // rim tops up to +8, deck floor at +3
        if (W - 7 < level.getMinY() + 8 || W + 9 >= level.getMaxY()) return -1;
        // the whole pit must sit on ice
        int[][] probes = {{4, 4}, {12, 4}, {4, 12}, {12, 12}, {8, 8}, {12, 8}};
        for (int[] p : probes) {
            var s = level.getBlockState(origin.offset(p[0], W - 6, p[1]));
            if (!s.is(Blocks.PACKED_ICE) && !s.is(Blocks.BLUE_ICE) && !s.is(Machines.EUROPA_ICE.get())) return -1;
        }
        return W;
    }

    /** Absolute-Y position: x/z offset from the origin, y taken as an absolute level. */
    private static BlockPos at(BlockPos o, int cx, int y, int cz) {
        return new BlockPos(o.getX() + cx, y, o.getZ() + cz);
    }

    private static int height(WorldGenLevel level, BlockPos origin, int cx, int cz) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + cx, origin.getZ() + cz);
    }

    /** The exact generated layout, also used by the walkability GameTest. Returns false when the natural
     *  slope cannot be bridged by the layout (nothing written yet — the entry check runs first). */
    public static boolean buildLayout(WorldGenLevel level, BlockPos o, int W) {
        // geometry first (read-only): the natural entry slope must fit the staircase before any write
        int entry = height(level, o, 0, 2) - 1;               // entry floor block level (natural surface)
        entry = Math.max(entry, W + 4);
        int steps = Math.max(1, entry - (W + 3));             // one-block descents down to the deck
        if (steps > 11) return false;                          // reject before the first setBlock
        int lastCz = Math.min(2 + steps, 13);
        var pb = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        var dark = Blocks.DEEPSLATE.defaultBlockState();
        // 1. rim ring: keep terrain, top up to +8 with packed ice (the stair recess keeps its natural surface)
        for (int cx = 0; cx < 16; cx++)
            for (int cz = 0; cz < 16; cz++) {
                if (cx != 0 && cx != 15 && cz != 0 && cz != 15) continue;
                if (cx == 0 && cz >= 1 && cz <= 13) continue;   // stair approach: flush with the natural surface
                int h = height(level, o, cx, cz);
                for (int y = Math.min(h, W + 4); y <= W + 4; y++) {
                    if (level.getBlockState(at(o, cx, y, cz)).isAir())
                        set(level, at(o, cx, y, cz), Blocks.PACKED_ICE.defaultBlockState());
                }
            }
        // 2. flooded pool: cols 1..6, rows 1..14 — carve open air, fill water, deepslate bottom
        for (int cx = 1; cx <= 6; cx++)
            for (int cz = 1; cz <= 14; cz++) {
                int h = height(level, o, cx, cz);
                for (int y = h - 1; y >= W + 1; y--)
                    set(level, at(o, cx, y, cz), Blocks.AIR.defaultBlockState());
                for (int y = W; y >= W - 4; y--)
                    set(level, at(o, cx, y, cz), Blocks.WATER.defaultBlockState());
                for (int y = W - 5; y >= W - 7; y--)
                    set(level, at(o, cx, y, cz), dark);
            }
        // 3. pod basin: cols 7..14, rows 7..10 — carve down to +1 (pod fills the rest)
        for (int cx = 7; cx <= 14; cx++)
            for (int cz = 7; cz <= 10; cz++) {
                int h = height(level, o, cx, cz);
                for (int y = h - 1; y >= W + 1; y--)
                    set(level, at(o, cx, y, cz), Blocks.AIR.defaultBlockState());
            }
        // 4. entry pad + recessed staircase: the notch follows the NATURAL surface, so the external ice
        //    connects to the first step without breaking or placing blocks (no 4-block ledge)
        for (int cx = 0; cx <= 1; cx++)
            for (int cz = 1; cz <= Math.max(7, lastCz); cz++)
                for (int y = Math.max(entry + 2, W + 1); y >= W + 1; y--)
                    set(level, at(o, cx, y, cz), Blocks.AIR.defaultBlockState());
        // 5. pod floor (+3): chamber footprint 6..10 x 6..10, room 10..14 x 6..11
        for (int cx = 6; cx <= 14; cx++)
            for (int cz = 6; cz <= 11; cz++) {
                boolean chamber = cx <= 10 && cz <= 10;
                boolean room = cx >= 10 && cz <= 11;
                if (chamber || room) set(level, at(o, cx, W + 3, cz), pb);
            }
        for (int cz = 8; cz <= 9; cz++)
            set(level, at(o, 7, W + 3, cz), Machines.AIRLOCK_HATCH.get().defaultBlockState());
        // 6. walls (+4..+6): perimeters of both footprints
        for (int y = W + 4; y <= W + 6; y++) {
            for (int cx = 6; cx <= 14; cx++) {
                setWall(level, o, cx, y, 6, pb);            // north walls
                if (cx <= 10) setWall(level, o, cx, y, 10, pb); // chamber south wall
                else setWall(level, o, cx, y, 11, pb);      // room south wall
            }
            for (int cz = 6; cz <= 11; cz++) {
                setWall(level, o, 6, y, cz, pb);            // chamber west wall
                setWall(level, o, 10, y, cz, pb);           // shared wall (dry door)
                setWall(level, o, 14, y, cz, pb);           // room east wall
            }
        }
        // 7. door openings (walkway west / dry room east)
        for (int y = W + 4; y <= W + 5; y++) {
            set(level, at(o, 6, y, 8), Machines.AIRLOCK_DOOR_WEST.get().defaultBlockState().setValue(AirlockDoorBlock.UPPER,y==W+5));
            set(level, at(o, 10, y, 8), Machines.AIRLOCK_DOOR_EAST.get().defaultBlockState().setValue(AirlockDoorBlock.UPPER,y==W+5));
        }
        // 8. panel on the chamber north wall (interior bottom level)
        set(level, at(o, 8, W + 4, 6), Machines.AIRLOCK_PANEL.get().defaultBlockState());
        // 9. interior air (reassert: basin carve may not have reached +6)
        for (int cx = 7; cx <= 9; cx++)
            for (int cz = 7; cz <= 9; cz++)
                for (int y = W + 4; y <= W + 6; y++)
                    set(level, at(o, cx, y, cz), Blocks.AIR.defaultBlockState());
        for (int cx = 11; cx <= 13; cx++)
            for (int cz = 7; cz <= 10; cz++)
                for (int y = W + 4; y <= W + 6; y++)
                    set(level, at(o, cx, y, cz), Blocks.AIR.defaultBlockState());
        // 10. roofs (+7)
        for (int cx = 6; cx <= 10; cx++)
            for (int cz = 6; cz <= 10; cz++) set(level, at(o, cx, W + 7, cz), pb);
        for (int cx = 10; cx <= 14; cx++)
            for (int cz = 6; cz <= 11; cz++) set(level, at(o, cx, W + 7, cz), pb);
        // 11. lights: chamber light on the north wall (outside the controlled volume), room light on the ceiling
        set(level, at(o, 9, W + 6, 6), Blocks.SEA_LANTERN.defaultBlockState());
        set(level, at(o, 12, W + 6, 8), Blocks.SEA_LANTERN.defaultBlockState());
        // 12. module chest (guaranteed) + application bench + O2 refill unit
        BlockPos chest = at(o, 12, W + 4, 8);
        set(level, chest, Blocks.CHEST.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        if (level.getBlockEntity(chest) instanceof ChestBlockEntity chestEntity) {
            chestEntity.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_observatory")),
                    level.getRandom().nextLong());
        }
        set(level, at(o, 13, W + 4, 8), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, at(o, 12, W + 4, 10), Machines.OXYGENATOR.get().defaultBlockState());
        // PE-06.2 proposal: manual O2 unit in NEW observatories (old chunks never regenerate;
        // Station-made canisters remain the alternative there)
        set(level, at(o, 13, W + 4, 10), Machines.MANUAL_OXYGEN.get().defaultBlockState());
        set(level, at(o, 12, W + 6, 9), Machines.OBSERVATORY_SHELTER.get().defaultBlockState());
        // 13. deepslate foundations under the room
        for (int cx : new int[]{11, 13})
            for (int cz : new int[]{8, 10})
                for (int y = W + 2; y >= W - 3; y--)
                    set(level, at(o, cx, y, cz), dark);
        // 14. passage under the west wall (fissure water, outside the volumes) + dry shaft (V-poço)
        for (int cz = 8; cz <= 9; cz++) {
            for (int y = W; y >= W - 1; y--)
                set(level, at(o, 6, y, cz), Blocks.WATER.defaultBlockState());
            for (int y = W + 1; y <= W + 2; y++)
                set(level, at(o, 7, y, cz), Blocks.AIR.defaultBlockState());
        }
        // 15. catwalk over the pool (+3) with railings (railing starts at cx 3 to keep the stair entry clear)
        for (int cx = 2; cx <= 5; cx++) {
            for (int cz = 7; cz <= 9; cz++)
                set(level, at(o, cx, W + 3, cz), Machines.EUROPA_ICE.get().defaultBlockState());
            if (cx >= 3) {
                set(level, at(o, cx, W + 4, 7), Blocks.IRON_BARS.defaultBlockState());
                set(level, at(o, cx, W + 4, 10), Blocks.IRON_BARS.defaultBlockState());
            }
        }
        // 16. entry pad flush with the natural surface + one-block staircase to the deck + ledge to the catwalk
        set(level, at(o, 0, entry, 2), Blocks.PACKED_ICE.defaultBlockState());
        set(level, at(o, 1, entry, 2), Blocks.PACKED_ICE.defaultBlockState());
        for (int cz = 3; cz <= 2 + steps; cz++)
            set(level, at(o, 1, entry - (cz - 2), cz), Blocks.IRON_BLOCK.defaultBlockState());
        set(level, at(o, 0, entry, 1), Blocks.PACKED_ICE.defaultBlockState());
        set(level, at(o, 0, entry, 2), Blocks.PACKED_ICE.defaultBlockState());
        for (int cz = Math.min(7, 2 + steps); cz <= Math.max(7, 2 + steps); cz++)
            set(level, at(o, 2, W + 3, cz), Machines.EUROPA_ICE.get().defaultBlockState()); // side link (free of steps)
        if (2 + steps <= 7)
            for (int cz = 2 + steps; cz <= 7; cz++)
                set(level, at(o, 1, W + 3, cz), Machines.EUROPA_ICE.get().defaultBlockState());
        set(level, at(o, 2, W + 3, 7), Machines.EUROPA_ICE.get().defaultBlockState());
        // Keep the original sealed full-block boundaries, door/hatch/panel and functional contents.
        var hull=EuropaDecor.HULL.get().defaultBlockState();
        var frame=EuropaDecor.FRAME.get().defaultBlockState();
        var glass=EuropaDecor.GLASS.get().defaultBlockState();
        var light=EuropaDecor.LIGHT.get().defaultBlockState();
        for(int x=6;x<=14;x++) for(int z=6;z<=11;z++) for(int y=W+3;y<=W+7;y++){
            var pos=at(o,x,y,z);
            if(!level.getBlockState(pos).is(Blocks.PRISMARINE_BRICKS)) continue;
            var skin=y==W+3?frame:hull;
            if((z==6||z==(x<=10?10:11)) && (x==6||x==10||x==14) && y<=W+6) skin=frame;
            if(x>=11&&x<=13&&(z==6||z==11)&&y>=W+5&&y<=W+6) skin=glass;
            if(x==14&&z>=7&&z<=10&&y>=W+5&&y<=W+6) skin=glass;
            set(level,pos,skin);
        }
        // Faceted crown above the intact roof.
        for(int x=6;x<=14;x++) for(int z=6;z<=(x<=10?10:11);z++){
            int far=x<=10?10:11;
            BlockState roof=hull;
            if((x==6||x==14)&&(z==6||z==far)) roof=EuropaDecor.CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,x==6?(z==6?Direction.NORTH:Direction.WEST):(z==6?Direction.EAST:Direction.SOUTH));
            else if(z==6) roof=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
            else if(z==far) roof=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
            else if(x==6) roof=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST);
            else if(x==14) roof=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
            if(z==8&&(x==9||x==11||x==13)) roof=frame;
            set(level,at(o,x,W+8,z),roof);
        }
        for(int z:new int[]{7,9}) set(level,at(o,6,W+6,z),light);
        // Original chamber wall light retained.
        // Original room ceiling light retained.
        // Expose the dry-room panoramic strip without moving the pressure hull or
        // disturbing the pool, landing terrain, or any resource/structure blocks.
        for(int x=11;x<=14;x++) for(int z:new int[]{4,5,12,13}) for(int y=(z==5||z==12?W+4:W+6);y<=W+8;y++){
            var pos=at(o,x,y,z);var st=level.getBlockState(pos);
            if(st.is(Blocks.PACKED_ICE)||st.is(Blocks.BLUE_ICE)||st.is(Blocks.SNOW_BLOCK))set(level,pos,Blocks.AIR.defaultBlockState());
        }
        for(int z=7;z<=10;z++)for(int y=W+5;y<=W+8;y++){
            var pos=at(o,15,y,z);var st=level.getBlockState(pos);
            if(st.is(Blocks.PACKED_ICE)||st.is(Blocks.BLUE_ICE)||st.is(Blocks.SNOW_BLOCK))set(level,pos,Blocks.AIR.defaultBlockState());
        }
        // The original rim remains solid below the water; use the new glacial palette above it.
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            if(x!=0&&x!=15&&z!=0&&z!=15)continue;
            if(x==0&&z<=13)continue;
            for(int y=W+1;y<=W+8;y++){
                var pos=at(o,x,y,z);var st=level.getBlockState(pos);
                if(st.is(Blocks.PACKED_ICE))set(level,pos,(y>=W+6?EuropaDecor.FROST:EuropaDecor.STRATA).get().defaultBlockState());
            }
        }
        // Reconnect original rail segments and retain the head/feet path.
        for(int x=3;x<=5;x++) for(int z:new int[]{7,10}){
            var pos=at(o,x,W+4,z);var st=level.getBlockState(pos);
            if(st.is(Blocks.IRON_BARS))set(level,pos,st.setValue(BlockStateProperties.EAST,x<5).setValue(BlockStateProperties.WEST,x>3));
        }
        for(int z:new int[]{7,9})for(int y=W-5;y<=W+2;y++){
            var pos=at(o,3,y,z);var st=level.getBlockState(pos);
            if(st.isAir()||st.is(Blocks.WATER))set(level,pos,frame);
        }
        return true;
    }

    /** Alpha 33: excavate one contained water-filled pocket beneath the existing ice,
     * with a dry access shaft, the original offset-based eclusa, and submerged capsule.
     * No writes outside the anchor chunk or into the lab link at local z=1..4 / x>=6. */
    public static boolean buildSubmergedLayout(WorldGenLevel level, BlockPos o, int W) {
        int base=W-10; // capsule floor. Crown at W-5, all pressure rooms below water.
        if(base-5<level.getMinY()+8 || W+10>=level.getMaxY())return false;
        int entry=height(level,o,2,8)-1;
        if(entry<W+1 || entry>W+14)return false;
        var hull=EuropaDecor.HULL.get().defaultBlockState();
        var frame=EuropaDecor.FRAME.get().defaultBlockState();
        var glass=EuropaDecor.GLASS.get().defaultBlockState();
        var light=EuropaDecor.LIGHT.get().defaultBlockState();
        var water=Blocks.WATER.defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();
        var ice=Blocks.PACKED_ICE.defaultBlockState();
        // Flooded pocket, ice roof W+1; preserve the outer edge and native topography.
        for(int x=1;x<=14;x++)for(int z=5;z<=14;z++){
            for(int y=base-4;y<=W;y++) set(level,at(o,x,y,z),water);
            set(level,at(o,x,base-5,z),Blocks.DEEPSLATE.defaultBlockState());
            set(level,at(o,x,W+1,z),ice);
        }
        // Thin ice lens in an irregular oval: expose the cap without excavating fuel ice or ore.
        for(int x=5;x<=13;x++)for(int z=5;z<=13;z++){
            double d=Math.pow((x-8.5)/5.2,2)+Math.pow((z-9)/4.5,2);
            if(d>1)continue;
            int top=height(level,o,x,z)-1,keep=W+(d>.78?3:d>.55?2:1);
            for(int y=keep+1;y<=top;y++){
                var pos=at(o,x,y,z);var st=level.getBlockState(pos);
                if(st.is(Blocks.PACKED_ICE)||st.is(Blocks.BLUE_ICE)||st.is(Blocks.SNOW_BLOCK))set(level,pos,air);
            }
            var cap=at(o,x,W+1,z);
            if(d<.55&&level.getBlockState(cap).is(Blocks.PACKED_ICE))set(level,cap,EuropaDecor.STRATA.get().defaultBlockState());
        }
        // Separate open fissure for diving: connect to the original lab shaft x=6,z=2..3.
        // The lab feature alone owns its corridor; never write its x>=6,z<=4 volume.
        for(int x=1;x<=5;x++)for(int z=1;z<=4;z++){
            for(int y=base-4;y<=W;y++)set(level,at(o,x,y,z),water);
            if(x>=2&&x<=4&&z>=2&&z<=3){
                int top=height(level,o,x,z)-1;
                for(int y=W+1;y<=top;y++) set(level,at(o,x,y,z),air);
            }else set(level,at(o,x,W+1,z),ice);
        }
        // Airtight pressure vessel. Every original chamber and machine offset is retained
        // relative to its panel, but the entire vessel is translated below the waterline.
        for(int x=6;x<=14;x++)for(int z=6;z<=11;z++){
            if(!(x<=10&&z<=10||x>=10))continue;
            for(int y=base;y<=base+4;y++){
                boolean wall=x==6||x==10||x==14||z==6||z==(x<=10?10:11);
                BlockState st=y==base?frame:y==base+4?hull:wall?hull:air;
                if(wall&&y>=base+2&&y<=base+3&&((x>=11&&x<=13&&(z==6||z==11))||(x==14&&z>=7&&z<=10)))st=glass;
                if(y>=base+1&&y<=base+3&&wall&&(x==6||x==10||x==14)&&(z==6||z==(x<=10?10:11)))st=frame;
                set(level,at(o,x,y,z),st);
            }
        }
        // The existing 3x3 airlock and pressure doors operate unchanged.
        for(int y=base+1;y<=base+2;y++){
            set(level,at(o,6,y,8),Machines.AIRLOCK_DOOR_WEST.get().defaultBlockState().setValue(AirlockDoorBlock.UPPER,y==base+2));
            set(level,at(o,10,y,8),Machines.AIRLOCK_DOOR_EAST.get().defaultBlockState().setValue(AirlockDoorBlock.UPPER,y==base+2));
        }
        for(int z=8;z<=9;z++){
            set(level,at(o,7,base,z),Machines.AIRLOCK_HATCH.get().defaultBlockState());
            for(int y=base-2;y<=base-1;y++)set(level,at(o,7,y,z),air);
        }
        set(level,at(o,8,base+1,6),Machines.AIRLOCK_PANEL.get().defaultBlockState());
        set(level,at(o,9,base+3,6),Blocks.SEA_LANTERN.defaultBlockState());
        set(level,at(o,12,base+3,8),Blocks.SEA_LANTERN.defaultBlockState());
        set(level,at(o,12,base+3,9),Machines.OBSERVATORY_SHELTER.get().defaultBlockState());
        BlockPos chest=at(o,12,base+1,8);
        set(level,chest,Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        if(level.getBlockEntity(chest) instanceof ChestBlockEntity ce)ce.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"chests/europa_observatory")),level.getRandom().nextLong());
        set(level,at(o,13,base+1,8),Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level,at(o,12,base+1,10),Machines.OXYGENATOR.get().defaultBlockState());
        set(level,at(o,13,base+1,10),Machines.MANUAL_OXYGEN.get().defaultBlockState());
        // Round the outer vertical corners and underside. The pressure shell still has
        // full-block collision, and no functional aperture or interior cell is moved.
        for(int x:new int[]{6,14})for(int z:new int[]{6,x==6?10:11}){
            var facing=x==6?(z==6?Direction.NORTH:Direction.WEST):(z==6?Direction.EAST:Direction.SOUTH);
            for(int y=base+1;y<=base+4;y++)set(level,at(o,x,y,z),EuropaDecor.CURVED_WALL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing));
        }
        for(int x=6;x<=14;x++)for(int z=6;z<=(x<=10?10:11);z++){
            if(x==7&&(z==8||z==9))continue;
            int far=x<=10?10:11;BlockState underside=null;
            if((x==6||x==14)&&(z==6||z==far))underside=EuropaDecor.CURVED_KEEL_CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,x==6?(z==6?Direction.NORTH:Direction.WEST):(z==6?Direction.EAST:Direction.SOUTH));
            else if(z==6)underside=EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
            else if(z==far)underside=EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
            else if(x==6)underside=EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST);
            else if(x==14)underside=EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
            if(underside!=null)set(level,at(o,x,base,z),underside);
        }
        // Rounded crown, entirely submerged. The sealed roof underneath is never replaced.
        for(int x=6;x<=14;x++)for(int z=6;z<=(x<=10?10:11);z++){
            int far=x<=10?10:11;BlockState crown=hull;
            if((x==6||x==14)&&(z==6||z==far))crown=EuropaDecor.CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,x==6?(z==6?Direction.NORTH:Direction.WEST):(z==6?Direction.EAST:Direction.SOUTH));
            else if(z==6)crown=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
            else if(z==far)crown=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
            else if(x==6)crown=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST);
            else if(x==14)crown=EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
            set(level,at(o,x,base+5,z),crown);
        }
        // A low graphite keel with integrated supports to the ice floor. Keep hatch route clear.
        for(int x=9;x<=14;x++)for(int z=7;z<=10;z++)set(level,at(o,x,base-1,z),frame);
        for(int x:new int[]{10,13})for(int z:new int[]{7,10})
            for(int y=base-4;y<base-1;y++)set(level,at(o,x,y,z),frame);
        // Dry horizontal access pressure tube. All faces sealed; two-block headroom.
        for(int x=1;x<=5;x++)for(int z=7;z<=9;z++)for(int y=base;y<=base+3;y++){
            BlockState st=(x==1||z!=8||y==base||y==base+3)?hull:air;
            if(y==base)st=frame;
            set(level,at(o,x,y,z),st);
        }
        for(int x=3;x<=5;x++){
            set(level,at(o,x,base+2,7),glass);
            set(level,at(o,x,base+3,8),light);
        }
        // Surface opening: compact shaft with a ladder and a low amber collar, no large building.
        for(int y=base+1;y<=entry+1;y++){
            for(int[] d:new int[][]{{1,8},{3,8},{2,7},{2,9}}){
                // At the bottom the east side opens to the connecting dry tube.
                if(d[0]==3&&y<=base+2)continue;
                set(level,at(o,d[0],y,d[1]),hull);
            }
            set(level,at(o,2,y,8),Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        }
        set(level,at(o,1,entry+1,8),light);
        set(level,at(o,3,entry+1,8),light);
        for(int x=1;x<=3;x++)for(int z=7;z<=9;z++)if(x!=2||z!=8)set(level,at(o,x,entry,z),hull);
        // Level entry on the north approach; no jump over an obstructing collar.
        set(level,at(o,2,entry+1,7),air);
        for(int z=6;z<=7;z++){
            set(level,at(o,2,entry,z),hull);
            for(int y=entry+1;y<=entry+3;y++)set(level,at(o,2,y,z),air);
        }
        // Restore the thin-ice edge alongside the entrance, without blocking the diving fissure.
        for(int x=4;x<=5;x++)for(int z=7;z<=10;z++){
            int top=height(level,o,x,z)-1;
            int goal=Math.min(entry,Math.max(W+2,top+(x==4?1:0)));
            for(int y=W+2;y<=goal;y++){
                var pos=at(o,x,y,z);
                if(level.getBlockState(pos).isAir())set(level,pos,EuropaDecor.STRATA.get().defaultBlockState());
            }
        }
        // Top of ladder clear, with a walkable approach from the natural ice.
        for(int y=entry+2;y<=entry+3;y++)set(level,at(o,2,y,8),air);
        // Lighting outside the capsule, not in the controlled chamber.
        for(int z:new int[]{7,9})set(level,at(o,6,base+3,z),light);
        return true;
    }
    private static void setWall(WorldGenLevel level, BlockPos o, int cx, int y, int cz, BlockState state) {
        set(level, at(o, cx, y, cz), state);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    private static boolean structuresEnabled(WorldGenLevel level) {
        return !(level.getLevel() instanceof ServerLevel server)
                || server.structureManager().shouldGenerateStructures();
    }
}









