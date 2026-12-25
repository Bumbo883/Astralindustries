package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** PE-06.1 Cryogenic Research Station, one chunk, flat ice verified before any write. */
public final class EuropaStationFeature extends Feature<NoneFeatureConfiguration> {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("europa_station", EuropaStationFeature::new); }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private EuropaStationFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var level = ctx.level();
        if (dev.astralindustries.rocket.FlightSite.at(level.getLevel()) != dev.astralindustries.rocket.FlightSite.EUROPA) return false;
        if (level.getLevel() instanceof ServerLevel server && !server.structureManager().shouldGenerateStructures()) return false;
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        if (!EuropaPopulation.stationCell(cx>>3,cz>>3)||!EuropaStructureSites.isStationChunk(level.getSeed(), cx, cz)||EuropaPopulation.reservedLabChunk(level.getSeed(),cx,cz)) return false;
        int base = EuropaStructureSites.flatBase(level, o, 11, 9);
        if (base < 0) return false;
        // entrance profile from heights captured before any write (verify-then-build stays atomic)
        int[][] heights = new int[11][4];
        for (int x = 3; x <= 6; x++)
            for (int z = 9; z <= 12; z++)
                heights[x][z - 9] = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, o.getX() + x, o.getZ() + z);
        if (!EuropaStructureSites.entranceWalkable(base, heights, 4, 5)) return false;
        buildLayout(level, o, base, heights);
        LOGGER.info("Europa station generated at {} (base {}, seed {})", o.toShortString(), base, level.getSeed());
        return true;
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base) {
        buildLayout(level, o, base, null);
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base, int[][] apronHeights) {
        var pb = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        for (int x = 0; x < 11; x++)
            for (int z = 0; z < 9; z++)
                set(level, o, x, base, z, (x == 0 || x == 10 || z == 0 || z == 8) ? Blocks.PACKED_ICE.defaultBlockState() : pb);
        // walls (4 high) + roof; south facade gets the white columns of the R8 boards
        for (int y = base + 1; y <= base + 4; y++) {
            for (int x = 0; x <= 10; x++)
                for (int z : new int[]{0, 8}) {
                    boolean southDoor = z == 8 && x >= 4 && x <= 5 && y <= base + 3;
                    if (!southDoor) set(level, o, x, y, z, y == base + 4 ? Blocks.COPPER_BLOCK.defaultBlockState()
                            : (z == 8 && x % 3 == 0) ? Blocks.WHITE_CONCRETE.defaultBlockState() : pb);
                }
            for (int z = 1; z <= 7; z++)
                for (int x : new int[]{0, 10}) {
                    boolean eastDoor = x == 10 && z >= 3 && z <= 4 && y <= base + 3;
                    if (!eastDoor) set(level, o, x, y, z, y == base + 4 ? Blocks.COPPER_BLOCK.defaultBlockState() : pb);
                }
        }
        for (int x = 0; x <= 10; x++)
            for (int z = 0; z <= 8; z++) set(level, o, x, base + 5, z, Blocks.COPPER_BLOCK.defaultBlockState());
        // interior
        for (int x = 1; x <= 9; x++)
            for (int z = 1; z <= 7; z++)
                for (int y = base + 1; y <= base + 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
        // lab window on the south facade, left of the entrance (R8 exterior board)
        for (int x = 1; x <= 3; x++)
            for (int y = base + 2; y <= base + 3; y++) set(level, o, x, y, 8, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        // lab per the R8 cutaway: copper bench L + glassware + slate shelf along the north wall
        for (int x = 1; x <= 3; x++) {
            set(level, o, x, base + 1, 1, Blocks.COPPER_BLOCK.defaultBlockState());
            set(level, o, x, base + 3, 1, Blocks.DEEPSLATE.defaultBlockState());
        }
        for (int z = 2; z <= 3; z++) set(level, o, 1, base + 1, z, Blocks.COPPER_BLOCK.defaultBlockState());
        set(level, o, 2, base + 2, 1, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        // analyzer / manual O2 / chest / east port (port IS the east wall block: outside cables connect)
        set(level, o, 5, base + 1, 2, Machines.CRYO_ANALYZER.get().defaultBlockState());
        // Preserve the reward location, but replace the vulnerable loot-bearing chest with
        // a six-face enclosure. The O2 unit and bench move slightly to keep its approach clear.
        set(level, o, 5, base + 1, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        set(level, o, 6, base + 1, 1, Machines.MANUAL_OXYGEN.get().defaultBlockState());
        BlockPos reward = new BlockPos(o.getX() + 8, base + 1, o.getZ() + 2);
        // World generation always uses the station's chunk origin: x=7..9, z=1..3,
        // so no adjacent old chunk receives the shell or a duplicate reward.
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++)
            level.setBlock(reward.offset(dx, dy, dz), EuropaLabFeature.researchRewardState(dx, dy, dz), 3);
        set(level, o, 10, base + 1, 6, Machines.STATION_PORT.get().defaultBlockState());
        // status lamp above the port: amber (lit redstone lamp) without energy, swapped to the teal
        // lantern by the port while the station is powered (R8 board: indicator on the east wall)
        set(level, o, 10, base + 2, 6, Blocks.REDSTONE_LAMP.defaultBlockState()
                .setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        set(level, o, 4, base + 4, 4, Blocks.SEA_LANTERN.defaultBlockState());
        // manual doors: south 2x3 and east 2x3
        for (int x = 4; x <= 5; x++)
            for (int y = base + 1; y <= base + 3; y++)
                set(level, o, x, y, 8, Machines.MANUAL_DOOR.get().defaultBlockState());
        for (int z = 3; z <= 4; z++)
            for (int y = base + 1; y <= base + 3; y++)
                set(level, o, 10, y, z, Machines.MANUAL_DOOR.get().defaultBlockState());
        // antenna 8 blocks
        for (int y = base + 6; y <= base + 13; y++) set(level, o, 1, y, 0, Blocks.IRON_BLOCK.defaultBlockState());
        set(level, o, 1, base + 14, 0, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, o, 2, base + 14, 0, Blocks.COPPER_BLOCK.defaultBlockState());
        // sign band above the south door + facade letreiro (R8 board 4/5) + entrance ice apron
        for (int x = 3; x <= 6; x++) set(level, o, x, base + 4, 8, Blocks.COPPER_BLOCK.defaultBlockState());
        EuropaStructureSites.wallSign(level, new BlockPos(o.getX() + 4, base + 4, o.getZ() + 8), Direction.SOUTH,
                new String[]{"ESTAÇÃO", "CRIOGÊNICA"}, net.minecraft.world.item.DyeColor.CYAN);
        apron(level, o, base, 3, 6, 9, apronHeights);
        // Ceramic research capsule; keep the two manual doors, analyzer, port, O2 and reward.
        var hull=EuropaDecor.HULL.get().defaultBlockState();
        var frame=EuropaDecor.FRAME.get().defaultBlockState();
        var glass=EuropaDecor.GLASS.get().defaultBlockState();
        var light=EuropaDecor.LIGHT.get().defaultBlockState();
        for(int x=0;x<11;x++)for(int z=0;z<9;z++){
            BlockPos floor=new BlockPos(o.getX()+x,base,o.getZ()+z);
            if(level.getBlockState(floor).is(Blocks.PRISMARINE_BRICKS))set(level,o,x,base,z,(x==4||z==4)?frame:hull);
            if(x==0||x==10||z==0||z==8)for(int y=base+1;y<=base+4;y++){
                BlockPos pos=new BlockPos(o.getX()+x,y,o.getZ()+z);BlockState st=level.getBlockState(pos);
                if(st.is(Blocks.PRISMARINE_BRICKS)||st.is(Blocks.WHITE_CONCRETE)||st.is(Blocks.COPPER_BLOCK)){
                    BlockState skin=y==base+4?frame:hull;
                    if(y>=base+2&&y<=base+3&&((x==0&&z>=2&&z<=6)||(z==0&&x>=3&&x<=6)||(x==10&&z>=1&&z<=2)))skin=glass;
                    if(y==base+3&&((z==8&&(x==3||x==6))||(x==10&&(z==2||z==5))))skin=light;
                    set(level,o,x,y,z,skin);
                }
            }
            if(x==1&&z==0){set(level,o,x,base+5,z,frame);continue;}
            set(level,o,x,base+5,z,Blocks.AIR.defaultBlockState());
            for(int row=0;row<3;row++)if(EuropaStationRoofBlock.cell(x,z,row))
                set(level,o,x,base+5+row,z,EuropaDecor.STATION_ROOF.get().defaultBlockState().setValue(EuropaStationRoofBlock.FORM,EuropaStationRoofBlock.form(x,z,row)));
        }
        for(int y=base+1;y<=base+3;y++){
            set(level,o,0,y,0,EuropaDecor.STATION_CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
            set(level,o,0,y,8,EuropaDecor.STATION_CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
            set(level,o,10,y,0,EuropaDecor.STATION_CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
            set(level,o,10,y,8,EuropaDecor.STATION_CORNER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        }
        for(int x=1;x<=3;x++){set(level,o,x,base+1,1,frame);set(level,o,x,base+3,1,Blocks.AIR.defaultBlockState());}
        for(int z=2;z<=3;z++)set(level,o,1,base+1,z,frame);
        set(level,o,1,base+2,1,EuropaDecor.SAMPLE_CAPSULE.get().defaultBlockState());
        set(level,o,2,base+2,1,EuropaDecor.SAMPLE_CAPSULE.get().defaultBlockState());
        set(level,o,3,base+2,1,EuropaDecor.CRYO_CONSOLE.get().defaultBlockState());
        set(level,o,1,base+2,3,EuropaDecor.CRYO_CONSOLE.get().defaultBlockState());
        set(level,o,2,base+1,6,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        set(level,o,1,base+1,6,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        set(level,o,1,base+1,5,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        for(int x=3;x<=6;x++)set(level,o,x,base+4,0,light);
        for(int z=3;z<=5;z++)set(level,o,0,base+4,z,light);
        set(level,o,1,base+15,0,EuropaDecor.SAMPLE_CAPSULE.get().defaultBlockState());
        set(level,o,0,base+14,0,EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        set(level,o,3,base+14,0,EuropaDecor.SLOPE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        // Station-specific panels preserve ManualDoorBlock collision, fluid and toggle logic.
        for(int x=4;x<=5;x++)for(int y=1;y<=3;y++)
            set(level,o,x,base+y,8,level.getBlockState(new BlockPos(o.getX()+x,base+y,o.getZ()+8)).setValue(ManualDoorBlock.STATION_PANEL,1+(y-1)*2+(x-4)));
        for(int z=3;z<=4;z++)for(int y=1;y<=3;y++)
            set(level,o,10,base+y,z,level.getBlockState(new BlockPos(o.getX()+10,base+y,o.getZ()+z)).setValue(ManualDoorBlock.STATION_PANEL,7+(y-1)*2+(4-z)));
        // Integrate lighting with the walls rather than suspending a vanilla cube.
        set(level,o,4,base+4,4,Blocks.AIR.defaultBlockState());
        set(level,o,3,base+4,8,light);set(level,o,6,base+4,8,light);
        // Distinct research mast with cylindrical fairing and a seated radome.
        for(int y=base+6;y<=base+13;y++)set(level,o,1,y,0,EuropaDecor.STATION_MAST.get().defaultBlockState());
        set(level,o,0,base+14,0,Blocks.AIR.defaultBlockState());
        set(level,o,3,base+14,0,Blocks.AIR.defaultBlockState());
        set(level,o,2,base+14,0,Blocks.AIR.defaultBlockState());
        set(level,o,1,base+15,0,EuropaDecor.STATION_RADOME.get().defaultBlockState());
        // Extra illuminated samples and an identification station; leave the central aisle free.
        set(level,o,1,base+2,3,EuropaDecor.SAMPLE_CAPSULE.get().defaultBlockState());
        set(level,o,3,base+3,1,Blocks.AIR.defaultBlockState());
        set(level,o,5,base+1,1,frame);
        for(int x=4;x<=5;x++)set(level,o,x,base,8,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        if(apronHeights!=null)for(int x=4;x<=5;x++)for(int band=0;band<3;band++){
            int floorY=Math.max(apronHeights[x][band]-1,base-band-1);
            int out=band<2?Math.max(apronHeights[x][band+1]-1,base-band-2):apronHeights[x][3]-1;
            BlockState surface=level.getBlockState(new BlockPos(o.getX()+x,floorY,o.getZ()+9+band));
            if(floorY==out+1&&(surface.is(Blocks.PACKED_ICE)||surface.is(Blocks.BLUE_ICE)||surface.is(Blocks.SNOW_BLOCK)))
                set(level,o,x,floorY,9+band,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        }
    }

    private static void set(WorldGenLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(o.getX() + x, y, o.getZ() + z), s, 3);
    }

    /** Entrance ice apron: three one-block bands descending outward, filled from the natural
     *  surface heights captured before any write (fills only; heights == null in test fixtures
     *  means the flat slab already is the apron). */
    private static void apron(WorldGenLevel level, BlockPos o, int base, int x0, int x1, int z0, int[][] heights) {
        if (heights == null) return;
        for (int x = x0; x <= x1; x++)
            for (int band = 0; band < 3; band++) {
                int top = base - band - 1;
                int h = heights[x][band];
                int z = z0 + band;
                for (int y = top; y >= h; y--)
                    if (level.getBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z)).isAir())
                        set(level, o, x, y, z, Blocks.PACKED_ICE.defaultBlockState());
            }
    }
    /** The analyzer and reward stay at their original relative positions. */
    static BlockPos stationReward(BlockPos analyzer) {
        return analyzer.offset(3, 0, 0);
    }

    /** Legacy stations (ordinary chest or previously collected reward) are never rewritten.
     *  A new, sealed reward is only ready when every expected block, including the lid space,
     *  is present in loaded chunks. */
    static boolean stationRewardReady(ServerLevel level, BlockPos analyzer) {
        BlockPos reward = stationReward(analyzer);
        if (!level.hasChunkAt(reward)) return false;
        if (!level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())) return true;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos q = reward.offset(dx, dy, dz);
            if (!level.hasChunkAt(q) || !level.getBlockState(q).is(EuropaLabFeature.researchRewardState(dx, dy, dz).getBlock()))
                return false;
        }
        return true;
    }

    /** Called exclusively during the analyzer's first legitimate analysis. No container
     *  or loot table exists while sealed; no later analysis can generate a second reward. */
    static boolean releaseStationReward(ServerLevel level, BlockPos analyzer) {
        if (!stationRewardReady(level, analyzer)) return false;
        BlockPos reward = stationReward(analyzer);
        if (!level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())) return true;
        if (!level.setBlockAndUpdate(reward, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST))) return false;
        if (!(level.getBlockEntity(reward) instanceof ChestBlockEntity chest)) {
            level.setBlockAndUpdate(reward, VaultSecurity.SEALED_CABINET.get().defaultBlockState());
            return false;
        }
        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_cryo_station")),
                net.minecraft.util.RandomSource.create(level.getSeed() ^ reward.asLong()).nextLong());
        chest.setChanged();
        for (int dy = 0; dy <= 1; dy++) level.setBlockAndUpdate(reward.offset(-1, dy, 0), Blocks.AIR.defaultBlockState());
        return true;
    }
}
