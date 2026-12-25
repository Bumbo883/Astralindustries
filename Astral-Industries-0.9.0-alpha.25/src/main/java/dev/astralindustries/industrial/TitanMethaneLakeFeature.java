package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TitanMethaneLakeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REGION_CHUNKS = 4;
    private static final int RADIUS = 3;
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("titan_methane_lake", TitanMethaneLakeFeature::new); }

    private TitanMethaneLakeFeature() { super(NoneFeatureConfiguration.CODEC); }
    public static void register(IEventBus bus) { TYPES.register(bus); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().identifier().equals(FlightSite.TITAN.dimension())) return false;
        int cx=context.origin().getX()>>4,cz=context.origin().getZ()>>4;
        long seed=level.getSeed();
        var lake=TitanLakePlan.atChunk(seed,cx,cz);if(lake==null)return false;
        int water=lake.level(level.getLevel()),x0=cx*16,z0=cz*16;
        boolean changed=false;
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
            int x=x0+dx,z=z0+dz;double distance=lake.shore(seed,x,z);
            if(distance>12)continue;
            int oldTop=level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
            if(oldTop<=level.getMinY()+4)continue;
            boolean wet=distance<0;
            int depth=1+Math.min(4,(int)Math.floor(Math.max(0,-distance)/4));
            int target=wet?water-depth:Math.max(water+1,(int)Math.round((water+1)+(oldTop-water-1)*Math.min(1,distance/12)));
            if(!wet&&distance>8&&oldTop>=water+1)continue;
            int high=Math.max(oldTop,water),low=Math.min(oldTop,target);
            boolean clear=true;
            // No replacement of veins, functional blocks, structures, or pre-existing liquids.
            for(int y=low;y<=high+2;y++){
                var p=new BlockPos(x,y,z);var st=level.getBlockState(p);
                if(!st.isAir()&&!terrain(st)){clear=false;break;}
            }
            if(!clear)continue;
            for(int y=low;y<=Math.max(oldTop,target);y++){
                var p=new BlockPos(x,y,z);
                if(y>target)level.setBlock(p,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
                else if(y>=oldTop||y==target)level.setBlock(p,(distance<2?TitanDecor.CRUST.get():TitanDecor.STRATA.get()).defaultBlockState(),Block.UPDATE_CLIENTS);
            }
            if(wet){
                for(int y=target+1;y<=water;y++){
                    var p=new BlockPos(x,y,z);
                    level.setBlock(p,MethaneFluids.POOL.get().defaultBlockState(),Block.UPDATE_CLIENTS);
                    if(y==water)level.scheduleTick(p,MethaneFluids.STILL.get(),MethaneFluids.STILL.get().getTickDelay(level));
                }
            }
            changed=true;
        }
        // Natural lake only. The player crafts and places their own extraction equipment.
        return changed;
    }

    public static boolean isCandidate(long seed,int cx,int cz){return TitanLakePlan.atChunk(seed,cx,cz)!=null;}

    static boolean legacyCandidate(long seed,int cx,int cz){
        int rx=Math.floorDiv(cx,REGION_CHUNKS),rz=Math.floorDiv(cz,REGION_CHUNKS);
        var random=RandomSource.create(seed^0x544954414EL^((long)rx*341873128712L)^((long)rz*132897987541L));
        return Math.floorMod(cx,REGION_CHUNKS)==random.nextInt(REGION_CHUNKS)
            &&Math.floorMod(cz,REGION_CHUNKS)==random.nextInt(REGION_CHUNKS);
    }
    static boolean placeBasin(LevelAccessor level, BlockPos center) {
        // Stay within one chunk and validate the entire natural rim before touching terrain.
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            if (!terrain(level.getBlockState(pos)) || !level.getBlockState(pos.above()).isAir()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return false;
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS + 1, 0, -RADIUS + 1),
                center.offset(RADIUS - 1, 0, RADIUS - 1))) {
            int dx = pos.getX() - center.getX();
            int dz = pos.getZ() - center.getZ();
            if (dx * dx + dz * dz > 5) continue;
            if (level.setBlock(pos, MethaneFluids.POOL.get().defaultBlockState(), Block.UPDATE_CLIENTS)) {
                level.scheduleTick(pos, MethaneFluids.STILL.get(), MethaneFluids.STILL.get().getTickDelay(level));
            }
        }
        return true;
    }

    /** Vary finite reserves deterministically by seed and coordinates. Stay chunk-local
     * and expand only connected, contained natural terrain, preserving the refinery. */
    static int lakeClass(long seed, BlockPos center) {
        return Math.floorMod(Math.floorDiv(center.getX(),64)+Math.floorMod(seed,3)+Math.floorMod(Math.floorDiv(center.getZ(),192),3),3);
    }
    static int varyBasin(LevelAccessor level,BlockPos center,long seed) {
        long h=dev.astralindustries.europa.EuropaLandscape.mix(seed^0x4D455448414E45L,center.getX(),center.getZ());
        int size=lakeClass(seed,center);
        double major=new double[]{2.65,5.1,7.0}[size],minor=new double[]{2.25,3.2,6.5}[size];
        double angle=((h>>>8)&255)*Math.PI/128.0,ca=Math.cos(angle),sa=Math.sin(angle),phase=((h>>>20)&255)*Math.PI/128.0;
        var sources=new java.util.LinkedHashSet<BlockPos>();
        for(var p:BlockPos.betweenClosed(center.offset(-3,0,-3),center.offset(3,0,3)))
            if(MethaneFluids.isDeposit(level.getBlockState(p)))sources.add(p.immutable());
        if(sources.size()!=21)return 0;
        for(int pass=0;pass<6;pass++){
            var add=new java.util.ArrayList<BlockPos>();
            for(int dx=-6;dx<=6;dx++)for(int dz=-6;dz<=6;dz++){
                var p=center.offset(dx,0,dz);
                if(sources.contains(p)||reservedApproach(level,center,p))continue;
                double u=dx*ca+dz*sa,v=-dx*sa+dz*ca,t=Math.atan2(v,u);
                double contour=1.0+.20*Math.sin(t*3+phase)+.13*Math.cos(t*5-phase);
                if(u*u/(major*major)+v*v/(minor*minor)>contour)continue;
                if(!terrain(level.getBlockState(p))||!(level.getBlockState(p.above()).isAir()||size==2&&terrain(level.getBlockState(p.above()))&&level.getBlockState(p.above(2)).isAir())
                    ||!level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP))continue;
                boolean touching=false,contained=true;
                for(Direction d:Direction.Plane.HORIZONTAL){
                    var n=p.relative(d);
                    if(sources.contains(n))touching=true;
                    else if(!level.getBlockState(n).isFaceSturdy(level,n,Direction.UP))contained=false;
                }
                if(touching&&contained)add.add(p);
            }
            if(add.isEmpty())break;
            for(var p:add){if(sources.size()>=130)break;sources.add(p);}
        }
        for(var p:sources)if(!MethaneFluids.isDeposit(level.getBlockState(p))){
            if(size==2&&terrain(level.getBlockState(p.above())))level.setBlock(p.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
            level.setBlock(p,MethaneFluids.POOL.get().defaultBlockState(),Block.UPDATE_CLIENTS);
        }
        expandShore(level,center,seed,sources,size==0?3:size==1?5:6);
        return sources.size();
    }
    /** Extend only the shallow, non-extractable flowing shoreline. The original 21 finite
     * sources, machine pad and chunk-local containment remain unchanged. */
    static int expandBasin(LevelAccessor level,BlockPos center,long seed) {
        var sources=new java.util.LinkedHashSet<BlockPos>();
        for(var p:BlockPos.betweenClosed(center.offset(-3,0,-3),center.offset(3,0,3)))
            if(MethaneFluids.isDeposit(level.getBlockState(p)))sources.add(p.immutable());
        if(sources.size()!=21)return 0;
        return expandShore(level,center,seed,sources,5);
    }
    private static int expandShore(LevelAccessor level,BlockPos center,long seed,java.util.Set<BlockPos> sources,int radius) {
        var flow=new java.util.LinkedHashMap<BlockPos,Integer>();
        for(int distance=1;distance<=3;distance++){
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                var at=center.offset(dx,0,dz);
                if(sources.contains(at)||flow.containsKey(at)||reservedApproach(level,center,at))continue;
                double edge=radius*radius-3+6*Math.sin(Math.atan2(dz,dx)*3+((seed^center.asLong())&15)*.4);
                if(dx*dx+dz*dz>edge||!terrain(level.getBlockState(at))||!level.getBlockState(at.above()).isAir()
                        ||!level.getBlockState(at.below()).isFaceSturdy(level,at.below(),Direction.UP))continue;
                boolean adjacent=false,contained=true;
                for(Direction d:Direction.Plane.HORIZONTAL){
                    var n=at.relative(d);Integer prev=flow.get(n);
                    if(sources.contains(n)&&distance==1||prev!=null&&prev==distance-1)adjacent=true;
                    if(!sources.contains(n)&&prev==null&&!level.getBlockState(n).isFaceSturdy(level,n,Direction.UP))contained=false;
                }
                if(adjacent&&contained)flow.put(at,distance);
            }
        }
        int changed=0;
        for(var e:flow.entrySet()){
            var at=e.getKey();
            if(level.setBlock(at,MethaneFluids.POOL.get().defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,e.getValue()*2),Block.UPDATE_CLIENTS)){
                level.scheduleTick(at,MethaneFluids.FLOWING.get(),MethaneFluids.FLOWING.get().getTickDelay(level));changed++;
            }
        }
        for(var p:sources)level.scheduleTick(p,MethaneFluids.STILL.get(),MethaneFluids.STILL.get().getTickDelay(level));
        var wetted=new java.util.LinkedHashSet<BlockPos>(sources);wetted.addAll(flow.keySet());
        for(var p:wetted)for(Direction d:Direction.Plane.HORIZONTAL){
            var n=p.relative(d);
            if(!wetted.contains(n)&&terrain(level.getBlockState(n))&&level.getBlockState(n.above()).isAir()){
                long h=dev.astralindustries.europa.EuropaLandscape.mix(seed^0x52494d4cL,n.getX(),n.getZ());
                int tone=Math.floorMod(h,7);
                if(tone!=0)level.setBlock(n,(tone<3?TitanDecor.STRATA.get():TitanDecor.CRUST.get()).defaultBlockState(),Block.UPDATE_CLIENTS);
                var outer=n.relative(d);
                if(tone>=5 && Math.abs(outer.getX()-center.getX())<=6&&Math.abs(outer.getZ()-center.getZ())<=6
                        && !wetted.contains(outer)&&terrain(level.getBlockState(outer))&&level.getBlockState(outer.above()).isAir())
                    level.setBlock(outer,TitanDecor.STRATA.get().defaultBlockState(),Block.UPDATE_CLIENTS);
            }
        }
        return changed;
    }

    /** Keep a dry path from the field machinery toward the surrounding bank. */
    static boolean reservedApproach(LevelAccessor level,BlockPos center,BlockPos p) {
        int x=p.getX()-center.getX(),z=p.getZ()-center.getZ();
        for(Direction d:Direction.Plane.HORIZONTAL){
            if(!level.getBlockState(center.relative(d,5).above()).is(Machines.OIL_REFINERY.get()))continue;
            if(x*d.getStepX()+z*d.getStepZ()>=4 && Math.abs(x*d.getStepZ()-z*d.getStepX())<=1)return true;
        }
        return false;
    }
    static boolean terrain(BlockState state) {
        return TitanDecor.ground(state) || state.is(Blocks.BROWN_TERRACOTTA) || state.is(Blocks.ORANGE_TERRACOTTA)
                || state.is(Blocks.RED_TERRACOTTA) || state.is(Blocks.YELLOW_TERRACOTTA)
                || state.is(Blocks.TERRACOTTA);
    }
}
