package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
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

/** PE-06.1 Ice Mining Facility, one chunk, flat ice verified before any write. */
public final class EuropaMineFeature extends Feature<NoneFeatureConfiguration> {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final DeferredRegister<Feature<?>> TYPES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("europa_mine", EuropaMineFeature::new); }
    public static void register(IEventBus bus) { TYPES.register(bus); }
    private EuropaMineFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var level = ctx.level();
        if (dev.astralindustries.rocket.FlightSite.at(level.getLevel()) != dev.astralindustries.rocket.FlightSite.EUROPA) return false;
        if (level.getLevel() instanceof ServerLevel server && !server.structureManager().shouldGenerateStructures()) return false;
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        if (!EuropaPopulation.mineCell(cx>>3,cz>>3)||!EuropaStructureSites.isMineChunk(level.getSeed(), cx, cz)||EuropaPopulation.reservedLabChunk(level.getSeed(),cx,cz)) return false;
        int base = EuropaStructureSites.flatBase(level, o, 13, 11);
        if (base < 0) return false;
        // entrance profile from heights captured before any write (verify-then-build stays atomic)
        int[][] heights = new int[13][4];
        for (int x = 4; x <= 8; x++)
            for (int z = 11; z <= 14; z++)
                heights[x][z - 11] = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, o.getX() + x, o.getZ() + z);
        if (!EuropaStructureSites.entranceWalkable(base, heights, 5, 7)) return false;
        buildLayout(level, o, base, heights);
        LOGGER.info("Europa mine generated at {} (base {}, seed {})", o.toShortString(), base, level.getSeed());
        return true;
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base) {
        buildLayout(level, o, base, null);
    }

    public static void buildLayout(WorldGenLevel level, BlockPos o, int base, int[][] apronHeights) {
        var pb = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        var dark = Blocks.DEEPSLATE.defaultBlockState();
        // platform + interior floor
        for (int x = 0; x < 13; x++)
            for (int z = 0; z < 11; z++)
                set(level, o, x, base, z, (x == 0 || x == 12 || z == 0 || z == 10) ? Blocks.PACKED_ICE.defaultBlockState() : pb);
        // hall walls (4 high), south door 3x3
        for (int y = base + 1; y <= base + 4; y++) {
            for (int x = 0; x <= 12; x++)
                for (int z : new int[]{0, 10}) {
                    if (z == 10 && x >= 5 && x <= 7 && y <= base + 3) continue;
                    set(level, o, x, y, z, (y == base + 4) ? Blocks.COPPER_BLOCK.defaultBlockState() : pb);
                }
            for (int z = 1; z <= 9; z++)
                for (int x : new int[]{0, 12})
                    set(level, o, x, y, z, (y == base + 4) ? Blocks.COPPER_BLOCK.defaultBlockState() : pb);
        }
        for (int x = 0; x <= 12; x++)
            for (int z = 0; z <= 10; z++) set(level, o, x, base + 5, z, Blocks.COPPER_BLOCK.defaultBlockState());
        // vestibule 5x4
        for (int x = 4; x <= 8; x++)
            for (int z = 6; z <= 9; z++)
                for (int y = base + 1; y <= base + 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
        chest(level, new BlockPos(o.getX() + 4, base + 1, o.getZ() + 8), Direction.WEST, "chests/europa_mine_supplies");
        set(level, o, 8, base + 1, 6, Machines.MINE_PANEL.get().defaultBlockState());
        set(level, o, 6, base + 4, 7, Blocks.SEA_LANTERN.defaultBlockState());
        // facade letreiro + flanking lantern posts (R8 boards 1-2)
        EuropaStructureSites.wallSign(level, new BlockPos(o.getX() + 6, base + 4, o.getZ() + 10), Direction.SOUTH,
                new String[]{"MINA", "DE GELO"}, net.minecraft.world.item.DyeColor.WHITE);
        for (int x : new int[]{4, 8}) {
            set(level, o, x, base, 11, Blocks.IRON_BLOCK.defaultBlockState());
            set(level, o, x, base + 1, 11, Blocks.SEA_LANTERN.defaultBlockState());
        }
        // entrance ice apron from the pre-captured heights: 3 one-block bands (z 11..13)
        apron(level, o, base, 4, 8, 11, apronHeights);
        // seven one-block steps: z8 top at base, z2 at base-6 (x=8 stays solid: it is the
        // ramp's west wall; the vestibule and the extraction room already open the path)
        for (int i = 0; i < 7; i++) {
            int z = 8 - i;
            int walk = base - i;
            for (int x = 9; x <= 10; x++) {
                set(level, o, x, walk - 1, z, Blocks.IRON_BLOCK.defaultBlockState());
                for (int y = walk; y <= base + 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
        // extraction room 7x6, floor top base-6
        for (int x = 2; x <= 8; x++)
            for (int z = 0; z <= 5; z++) {
                set(level, o, x, base - 7, z, pb);
                for (int y = base - 6; y <= base - 3; y++) set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
                set(level, o, x, base - 2, z, Blocks.PACKED_ICE.defaultBlockState());
            }
        for (int y = base - 9; y <= base - 8; y++)
            for (int x = 2; x <= 8; x++)
                for (int z = 0; z <= 5; z++) set(level, o, x, y, z, dark);
        // drill, chest, exposed cryolite vein (4 blocks, diamond)
        set(level, o, 5, base - 6, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        set(level, o, 5, base - 5, 1, Blocks.IRON_BLOCK.defaultBlockState());
        chest(level, new BlockPos(o.getX() + 7, base - 6, o.getZ() + 1), Direction.WEST, "chests/europa_mine_extraction");
        for (int x = 4; x <= 5; x++)
            for (int y = base - 6; y <= base - 5; y++)
                set(level, o, x, y, 0, Machines.CRYOLITE_ORE.get().defaultBlockState());
        set(level, o, 6, base - 4, 1, Blocks.SEA_LANTERN.defaultBlockState());
        // tower/beacon 3x3, 14 tall: continuous IRON uprights at the four corners; per 3-row
        // section the dedicated brace blocks (one per face, oriented outward) draw the X of the
        // R8 boards with two thin inclined elements reaching the uprights; base ring and lantern
        // cap unchanged
        for (int y = base + 1; y <= base + 14; y++)
            for (int x : new int[]{10, 12})
                for (int z : new int[]{0, 2}) set(level, o, x, y, z, Blocks.IRON_BLOCK.defaultBlockState());
        for (int x = 10; x <= 12; x++) {
            set(level, o, x, base + 1, 0, Blocks.IRON_BLOCK.defaultBlockState());
            set(level, o, x, base + 1, 2, Blocks.IRON_BLOCK.defaultBlockState());
        }
        set(level, o, 10, base + 1, 1, Blocks.IRON_BLOCK.defaultBlockState());
        set(level, o, 12, base + 1, 1, Blocks.IRON_BLOCK.defaultBlockState());
        // dedicated brace blocks: one per face centre, oriented outward — the model's two thin
        // inclined elements draw the X across the section's face at its outer plane, four ends on
        // the uprights; the X's stack tip-to-tip every two rows (the R8 board's rhythm) and the
        // top brace reaches base+12, narrowing the gap under the lantern
        for (int row = base + 2; row <= base + 12; row += 2) {
            set(level, o, 11, row, 2, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.SOUTH));
            set(level, o, 11, row, 0, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.NORTH));
            set(level, o, 10, row, 1, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.WEST));
            set(level, o, 12, row, 1, Machines.TOWER_BRACE.get().defaultBlockState()
                    .setValue(TowerBraceBlock.FACING, Direction.EAST));
        }
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 2; z++) set(level, o, x, base + 15, z, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, o, 11, base + 16, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        for (int x = 10; x <= 12; x++)
            for (int z = 0; z <= 2; z++) set(level, o, x, base + 15, z, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, o, 11, base + 16, 1, Blocks.COPPER_BLOCK.defaultBlockState());
        // Alpha 33: ceramic cryogenic hangar, continuous arched shell, visible
        // industrial extraction gallery. The approved tower, seven steps,
        // signs, panel, resources and both chest block entities remain intact.
        var hull=EuropaDecor.HULL.get().defaultBlockState();
        var frame=EuropaDecor.FRAME.get().defaultBlockState();
        var glass=EuropaDecor.GLASS.get().defaultBlockState();
        var light=EuropaDecor.LIGHT.get().defaultBlockState();
        for(int x=0;x<13;x++)for(int z=0;z<11;z++){
            var floor=new BlockPos(o.getX()+x,base,o.getZ()+z);
            if(level.getBlockState(floor).is(Blocks.PRISMARINE_BRICKS))
                set(level,o,x,base,z,(x==5||x==7||z==6)?frame:hull);
            for(int y=base+1;y<=base+4;y++){
                var pos=new BlockPos(o.getX()+x,y,o.getZ()+z);var st=level.getBlockState(pos);
                if(st.is(Blocks.PRISMARINE_BRICKS)||st.is(Blocks.COPPER_BLOCK)){
                    if(x>=10&&z<=2)continue;
                    boolean rib=x==3||x==9||(x==0||x==12)&&(z==0||z==10);
                    var skin=(y==base+4||rib)?frame:hull;
                    if((x==0||x==12)&&z>=3&&z<=8&&y>=base+2&&y<=base+3)skin=glass;
                    if(z==10&&x>=4&&x<=8&&y<=base+3)skin=Blocks.AIR.defaultBlockState();
                    if(z==10&&(x==3||x==9)&&y==base+3)skin=light;
                    set(level,o,x,y,z,skin);
                }
            }
            // The old flat copper ceiling is replaced only outside the tower footprint.
            if(x>=10&&z<=2)continue;
            var roof=new BlockPos(o.getX()+x,base+5,o.getZ()+z);
            if(level.getBlockState(roof).is(Blocks.COPPER_BLOCK))set(level,o,x,base+5,z,Blocks.AIR.defaultBlockState());
            boolean cap=z==0||z==10;
            for(int row=0;row<5;row++){
                if(!EuropaMineArchBlock.cell(x,row,cap))continue;
                var pos=new BlockPos(o.getX()+x,base+5+row,o.getZ()+z);
                // Do not overwrite any existing tower or functional block.
                if(!level.getBlockState(pos).isAir())continue;
                boolean rib=!cap&&(z==1||z==5||z==9);
                set(level,o,x,base+5+row,z,EuropaDecor.MINE_ARCH.get().defaultBlockState()
                        .setValue(EuropaMineArchBlock.FORM,EuropaMineArchBlock.form(x,row,cap))
                        .setValue(EuropaMineArchBlock.RIB,rib));
            }
        }
        // Front window strips and the 5-wide portal leave the established 3-lane route open.
        for(int x:new int[]{1,2,10,11})for(int y=base+2;y<=base+3;y++)
            set(level,o,x,y,10,glass);
        for(int x:new int[]{3,9}){
            set(level,o,x,base+1,10,frame);
            set(level,o,x,base+2,10,frame);
            set(level,o,x,base+3,10,light);
        }
        for(int x=4;x<=8;x++)set(level,o,x,base+4,10,frame);
        // Round the upper portal corners outside the three required walking lanes.
        set(level,o,4,base+3,10,EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        set(level,o,8,base+3,10,EuropaDecor.CURVED_KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        // Existing sign stays mounted on the front portal. Reinforced lower skirting
        // and cryogenic storage stay away from the chest and panel.
        for(int x:new int[]{2,3})for(int z=3;z<=5;z++){
            set(level,o,x,base+1,z,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        }
        set(level,o,6,base+4,7,Blocks.AIR.defaultBlockState());
        for(int x:new int[]{0,12})for(int z:new int[]{2,5,8})set(level,o,x,base+4,z,light);
        // Preserve the original iron steps and carve the two-cell headroom at the exit.
        // Alternating lamps lie in the adjacent wall, never on the route itself.
        for(int i=0;i<7;i++){
            int z=8-i,walk=base-i;
            set(level,o,11,walk+1,z,(i%2==0)?light:frame);
            if(z>=3&&z<=7)set(level,o,8,walk+1,z,frame);
        }
        // Subsurface excavation gallery: icy roof, structural floor and lit ribs.
        for(int x=2;x<=8;x++)for(int z=0;z<=5;z++){
            var pos=new BlockPos(o.getX()+x,base-7,o.getZ()+z);
            if(level.getBlockState(pos).is(Blocks.PRISMARINE_BRICKS))
                set(level,o,x,base-7,z,(x==2||x==8||z==0||z==5)?frame:hull);
            if((x==3||x==6)&&(z==1||z==4))set(level,o,x,base-2,z,light);
        }
        for(int z:new int[]{1,4})for(int y=base-6;y<=base-3;y++)set(level,o,2,y,z,frame);
        // The coring head is scenic, not a free extraction machine; the original
        // iron/copper base, vein and reward chest remain unchanged and collectible.
                // A visible drill machine aligned with (not replacing) the original mineral vein.
        set(level,o,4,base-6,1,frame);
        set(level,o,4,base-5,1,EuropaDecor.CORING_HEAD.get().defaultBlockState());
        set(level,o,4,base-6,2,frame);
        set(level,o,4,base-5,2,EuropaDecor.CORING_MOTOR.get().defaultBlockState());
        set(level,o,6,base-4,1,Blocks.AIR.defaultBlockState());
        set(level,o,6,base-2,1,light);
        // An additional service bay, within the original footprint.
        for(int x=2;x<=7;x++)for(int z=6;z<=8;z++){
            set(level,o,x,base-7,z,(x==2||x==7||z==8)?frame:hull);
            for(int y=base-6;y<=base-3;y++)set(level,o,x,y,z,Blocks.AIR.defaultBlockState());
            set(level,o,x,base-2,z,Blocks.PACKED_ICE.defaultBlockState());
        }
        for(int x:new int[]{2,7})for(int z:new int[]{6,8})for(int y=base-6;y<=base-3;y++)set(level,o,x,y,z,frame);
        for(int x=3;x<=5;x++)set(level,o,x,base-6,8,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        for(int x:new int[]{3,6})set(level,o,x,base-2,7,light);
        // Half-height tread at the portal and a graphite extraction tower ring.
                // Gentle ceramic transitions occupy the original floor cells, not the approach headroom.
        for(int x=5;x<=7;x++)set(level,o,x,base,10,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        set(level,o,8,base,8,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        // Follow natural apron elevations, adding half-step transitions only on ordinary ice.
        // Preserve the resource blocks and the original flat-layout fixture.
        if (apronHeights != null) for (int x=5;x<=7;x++) for(int band=0;band<3;band++) {
            int floor = Math.max(apronHeights[x][band]-1,base-band-1);
            int out = band<2 ? Math.max(apronHeights[x][band+1]-1,base-band-2) : apronHeights[x][3]-1;
            BlockState surface=level.getBlockState(new BlockPos(o.getX()+x,floor,o.getZ()+11+band));
            if(floor==out+1 && (surface.is(Blocks.PACKED_ICE)||surface.is(Blocks.BLUE_ICE)||surface.is(Blocks.SNOW_BLOCK)))
                set(level,o,x,floor,11+band,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        }
        // Keep the seven original iron stair blocks in x=9 and create an adjacent
        // continuous half-step lane in x=10 for easier ascent in Europa gravity.
        for(int i=0;i<7;i++)set(level,o,10,base-i-1,8-i,Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        for(int x=9;x<=13;x++)for(int z=0;z<=3;z++)if(x==9||x==13||z==3)set(level,o,x,base+15,z,frame);
        for(int x:new int[]{10,12})set(level,o,x,base+16,1,light);
        set(level,o,3,base-6,4,EuropaDecor.CRYO_CRATE.get().defaultBlockState());
        set(level,o,3,base-6,3,EuropaDecor.CRYO_CRATE.get().defaultBlockState());

    }

    private static void set(WorldGenLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(o.getX() + x, y, o.getZ() + z), s, 3);
    }

    /** Entrance ice apron: three one-block bands descending outward, filled from the natural
     *  surface heights captured before any write (fills only, never carves; heights == null in
     *  test fixtures means the flat slab already is the apron). */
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

    private static void chest(WorldGenLevel level, BlockPos p, Direction dir, String table) {
        level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir), 2);
        if (level.getBlockEntity(p) instanceof ChestBlockEntity c)
            c.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, table)), level.getRandom().nextLong());
    }
}






