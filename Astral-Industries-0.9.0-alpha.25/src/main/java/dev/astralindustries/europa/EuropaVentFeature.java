package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** PE-06.2 hydrothermal vents: sparse ocean-floor chimneys (vent blocks + sulfide cap + 1x1
 *  updraft bubble column). Verify-then-write per column; the lab union chunks are skipped
 *  (the lab feature places its own guaranteed vents beside the tunnel). */
public final class EuropaVentFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        TYPES.register("europa_vents", EuropaVentFeature::new);
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    private EuropaVentFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (FlightSite.at(level.getLevel()) != FlightSite.EUROPA) return false;
        if (!EuropaLabFeature.structuresEnabled(level)) return false;
        BlockPos origin = context.origin();
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        if(tryBrinePocket(level,cx,cz))return true;
        long h = EuropaLabFeature.mix(level.getSeed(), cx, cz, 0x56454E54L);
        if (Math.floorMod(h, 6) != 0) return false;   // ~1 vent per 6 chunks
        if (EuropaLabFeature.siteForChunk(level.getSeed(), cx, cz) != null) return false;
        // deterministic column order from the same hash
        int start = Math.floorMod(h >>> 8, 256);
        for (int i = 0; i < 256; i++) {
            int idx = (start + i * 37) & 255;
            int ox = idx & 15, oz = idx >> 4;
            int x = origin.getX() + ox, z = origin.getZ() + oz;
            if (tryVent(level, x, z)) return true;
        }
        return false;
    }

    /** Finds the seabed top in this column and writes the chimney there; false when unsuitable. */
    static boolean tryVent(WorldGenLevel level, int x, int z) {
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (surf <= 0) return false;
        var top = level.getBlockState(new BlockPos(x, surf - 1, z));
        if (!top.is(Blocks.PACKED_ICE) && !top.is(Blocks.BLUE_ICE) && !top.is(Machines.EUROPA_ICE.get())) return false;
        int y0 = -1;
        for (int y = surf - 6; y >= Math.max(level.getMinY() + 4, surf - 34); y--) {
            var s = level.getBlockState(new BlockPos(x, y, z));
            if (s.isAir() || s.is(Blocks.WATER) || level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) continue;
            if (s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Machines.EUROPA_ICE.get())) return false;
            y0 = y;
            break;
        }
        if (y0 < 0) return false;
        set(level, x, y0 + 1, z, Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        set(level, x, y0 + 2, z, Machines.HYDROTHERMAL_VENT.get().defaultBlockState());
        set(level, x, y0 + 3, z, Machines.HYDROTHERMAL_SULFIDE.get().defaultBlockState());
        var bubble = Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BlockStateProperties.DRAG, false);
        for (int y = y0 + 4; y <= y0 + 9 && y < surf - 5; y++) set(level, x, y, z, bubble);
        return true;
    }


    /** One separate brine pocket per eligible lab. Existing structure chunks, markers and
     *  resource/structure blocks are never replaced; this only runs during new chunk generation. */
    static boolean tryBrinePocket(WorldGenLevel level,int cx,int cz) {
        long seed=level.getSeed();
        for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++){
            var site=EuropaLabFeature.potentialCell(seed,(cx>>3)+dx,(cz>>3)+dz);
            if(site==null || EuropaLabFeature.siteForFissure(seed,site.fissureOrigin().getX()>>4,site.fissureOrigin().getZ()>>4)==null
                    || !EuropaPopulation.allowsLab(seed,site)) continue;
            if(cx!=Math.floorDiv(site.labOrigin().getX()+53,16)||Math.abs(cz-(site.labOrigin().getZ()>>4))>2)continue;
            var selected=brineChunk(level,site);
            if(selected==null || selected.getX()!=cx || selected.getZ()!=cz) continue;
            int x=cx*16+8,z=cz*16+8;
            int h=Integer.MAX_VALUE,top=Integer.MIN_VALUE;
            for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
                int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x+a,z+b);
                h=Math.min(h,surface);top=Math.max(top,surface);
            }
            if(h-29<level.getMinY()+8 || top-h>9)return false;
            // Validate the whole carve and its contiguous ice shell before replacing anything.
            java.util.ArrayList<BlockPos> water=new java.util.ArrayList<>(),air=new java.util.ArrayList<>();
            for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
                int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x+a,z+b);
                for(int y=h-28;y<surface;y++){
                    boolean chamber=y<=h-10 && a*a+b*b<=25;
                    boolean shaft=a*a+b*b<=9;
                    if(!chamber&&!shaft)continue;
                    var at=new BlockPos(x+a,y,z+b);
                    var st=level.getBlockState(at);
                    if(!EuropaDecor.nativeIce(st)&&!st.is(Blocks.ICE))return false;
                    if(y<=h-2)water.add(at);else air.add(at);
                }
            }
            if(water.isEmpty())return false;
            // Do not allow a newly generated pocket to leak into a neighbouring cavity.
            var carve=new java.util.HashSet<BlockPos>(water);carve.addAll(air);
            for(var p:water)for(var d:net.minecraft.core.Direction.values()){
                var adj=p.relative(d);
                if(!carve.contains(adj)&&!EuropaDecor.nativeIce(level.getBlockState(adj))&&!level.getBlockState(adj).is(Blocks.ICE))return false;
            }
            for(var p:water)level.setBlock(p,Blocks.WATER.defaultBlockState(),2);
            for(var p:air)level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            return true;
        }
        return false;
    }

    static BlockPos brineChunk(WorldGenLevel access,EuropaLabFeature.LabSite site){
        var level=access.getLevel();long seed=level.getSeed();
        // Whole cavity east of the lab, >=20 blocks from its entire footprint.
        int xchunk=Math.floorDiv(site.labOrigin().getX()+53,16);
        int zchunk=site.labOrigin().getZ()>>4;
        for(int oz:new int[]{0,1,-1,2,-2}){
            int cz=zchunk+oz,cx=xchunk;
            if(EuropaLabFeature.siteForChunk(seed,cx,cz)!=null || EuropaFissureFeature.isAnchorChunk(seed,cx,cz)
                    || EuropaStructureSites.isMineChunk(seed,cx,cz)||EuropaStructureSites.isStationChunk(seed,cx,cz))continue;
            int x=cx*16+8,z=cz*16+8;
            var target=dev.astralindustries.orbit.SurveyTarget.EUROPA;
            boolean survey=false;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                var m=target.siteCenter(seed,Math.floorDiv(x,dev.astralindustries.orbit.SurveyTarget.REGION)+dx,Math.floorDiv(z,dev.astralindustries.orbit.SurveyTarget.REGION)+dz);
                if((m.getX()>>4)==cx&&(m.getZ()>>4)==cz)survey=true;
            }
            if(survey)continue;
            var source=level.getChunkSource();var generator=source.getGenerator();
            int low=Integer.MAX_VALUE,high=Integer.MIN_VALUE;
            for(int a:new int[]{-5,0,5})for(int b:new int[]{-5,0,5}){
                int h=generator.getBaseHeight(x+a,z+b,Heightmap.Types.WORLD_SURFACE_WG,level,source.randomState());
                low=Math.min(low,h);high=Math.max(high,h);
            }
            if(high-low>8||low-29<level.getMinY()+8)continue;
            var p=new BlockPos(x,low-20,z);
            if(EuropaLabFeature.siteWithin(seed,p,48)==null || !EuropaLabFeature.canSpawnHunterClearOfRoutes(level,p))continue;
            return new BlockPos(cx,0,cz);
        }
        return null;
    }

    private static void set(WorldGenLevel level, int x, int y, int z, net.minecraft.world.level.block.state.BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, 2);
    }
}
