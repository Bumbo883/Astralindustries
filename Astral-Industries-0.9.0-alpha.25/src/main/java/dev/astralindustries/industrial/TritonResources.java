package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** PE-08 resource outcrops and localized geysers, applied AFTER the approved glacial relief. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonResources extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(AstralIndustries.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> NITROGEN_DEPOSIT=BLOCKS.registerSimpleBlock("frozen_nitrogen_deposit",p->p.strength(2.8f).sound(SoundType.GLASS).requiresCorrectToolForDrops());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> SUPERCONDUCTOR_ORE=BLOCKS.registerSimpleBlock("superconductor_ore",p->p.strength(4.3f).requiresCorrectToolForDrops());
    public static final net.neoforged.neoforge.registries.DeferredBlock<VentBlock> VENT=BLOCKS.registerBlock("triton_nitrogen_vent",VentBlock::new,p->p.strength(2.5f).sound(SoundType.STONE).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> FROZEN_NITROGEN=ITEMS.registerSimpleItem("frozen_nitrogen",p->p);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> SUPERCONDUCTOR=ITEMS.registerSimpleItem("superconductor_fragment",p->p);
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> COIL=ITEMS.registerSimpleItem("superconducting_coil",p->p);
    static final int WARNING_TICKS=60, CYCLE_TICKS=240, RADIUS=3;
    enum Kind { NITROGEN(4,0x4E4954524F47454EL), SUPERCONDUCTOR(5,0x5355504552434F4EL), GEYSER(7,0x474559534552L);
        final int region; final long salt; Kind(int region,long salt){this.region=region;this.salt=salt;}
    }
    private record Exposure(BlockPos vent,long entered){}
    private static final Map<ServerPlayer,Exposure> EXPOSURES=new WeakHashMap<>();
    static {FEATURES.register("triton_resources", TritonResources::new);}
    private TritonResources(){super(NoneFeatureConfiguration.CODEC);}
    public static void register(IEventBus bus){FEATURES.register(bus);BLOCKS.register(bus);ITEMS.register(bus);}
    static boolean rawCandidate(long seed,int cx,int cz,Kind kind){
        int rx=Math.floorDiv(cx,kind.region),rz=Math.floorDiv(cz,kind.region);
        var rng=RandomSource.create(seed^kind.salt^((long)rx*341873128712L)^((long)rz*132897987541L));
        int dx=rng.nextInt(kind.region),dz=rng.nextInt(kind.region);
        return Math.floorMod(cx,kind.region)==dx&&Math.floorMod(cz,kind.region)==dz;
    }
    static @Nullable Kind candidate(long seed,int cx,int cz){
        if(Math.abs((long)cx*16+8)<96&&Math.abs((long)cz*16+8)<96)return null;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
            int x=(cx+dx)*16+8,z=(cz+dz)*16+8;
            var survey=SurveyTarget.TRITON.siteCenter(seed,Math.floorDiv(x,SurveyTarget.REGION),Math.floorDiv(z,SurveyTarget.REGION));
            if((survey.getX()>>4)==cx+dx&&(survey.getZ()>>4)==cz+dz)return null;
        }
        if(rawCandidate(seed,cx,cz,Kind.NITROGEN))return Kind.NITROGEN;
        if(rawCandidate(seed,cx,cz,Kind.SUPERCONDUCTOR))return Kind.SUPERCONDUCTOR;
        if(!rawCandidate(seed,cx,cz,Kind.GEYSER))return null;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
            if(rawCandidate(seed,cx+dx,cz+dz,Kind.NITROGEN)||rawCandidate(seed,cx+dx,cz+dz,Kind.SUPERCONDUCTOR))return null;
        return Kind.GEYSER;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        var world=context.level();
        if(!world.getLevel().dimension().identifier().equals(FlightSite.TRITON.dimension()))return false;
        int cx=context.origin().getX()>>4,cz=context.origin().getZ()>>4;
        if(TritonVaultStructure.reserved(world,cx,cz))return false; Kind kind=candidate(world.getSeed(),cx,cz);if(kind==null)return false;
        int x=cx*16+8,z=cz*16+8,y=world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
        if(y<=world.getMinY()||y+4>=world.getMaxY())return false;
        return generate(world,new BlockPos(x,y,z),kind);
    }
    static boolean natural(BlockState s){return s.is(Blocks.BLUE_ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.SNOW_BLOCK)||s.is(Machines.TRITON_GLACIAL_ICE.get());}
    static boolean generate(LevelAccessor world,BlockPos base,Kind kind){
        // No excavating or flattening mountain crests. Entire 5x5 footprint checked before placing anything.
        Map<BlockPos,BlockPos> surface=new LinkedHashMap<>();
        for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
            BlockPos p=base.offset(dx,0,dz),top=null;
            // Ore outcrops follow natural slopes, rather than requiring a perfectly flat five-by-five patch.
            // Inspect local surfaces only; never level terrain, bury an ore or replace protected structures.
            int tolerance=kind==Kind.SUPERCONDUCTOR?2:0;
            for(int dy=tolerance;dy>=-tolerance;dy--){
                var q=p.offset(0,dy,0);
                if(natural(world.getBlockState(q))&&world.getBlockState(q.above()).isAir()&&world.getBlockState(q.above(2)).isAir()){top=q;break;}
            }
            if(top==null)return false;
            surface.put(new BlockPos(dx,0,dz),top);
        }
        Map<BlockPos,BlockState> edits=new LinkedHashMap<>();
        if(kind==Kind.NITROGEN){
            for(int[]off:new int[][]{{-1,0},{0,0},{1,0},{0,-1},{-1,-1},{1,1}})edits.put(base.offset(off[0],1,off[1]),NITROGEN_DEPOSIT.get().defaultBlockState());
            edits.put(base.offset(0,2,0),NITROGEN_DEPOSIT.get().defaultBlockState());
        }else if(kind==Kind.SUPERCONDUCTOR){
            for(int[]off:new int[][]{{-1,0},{0,0},{1,0},{-1,1},{1,1},{0,-1},{1,-1}})
                edits.put(surface.get(new BlockPos(off[0],0,off[1])).above(),Blocks.COBBLED_DEEPSLATE.defaultBlockState());
            for(int[]off:new int[][]{{0,0},{1,1},{0,-1}})edits.put(surface.get(new BlockPos(off[0],0,off[1])).above(),SUPERCONDUCTOR_ORE.get().defaultBlockState());
            edits.put(surface.get(new BlockPos(1,0,0)).above(2),Blocks.COBBLED_DEEPSLATE.defaultBlockState());
            edits.put(surface.get(BlockPos.ZERO).above(2),SUPERCONDUCTOR_ORE.get().defaultBlockState());
        }else{
            // Distinct low dark vent and broad pale frost apron, never mistaken for a mineral.
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                int d=dx*dx+dz*dz;
                if(d>=4&&d<=5)edits.put(base.offset(dx,0,dz),Blocks.SNOW_BLOCK.defaultBlockState());
                else if(d==1)edits.put(base.offset(dx,1,dz),Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
            edits.put(base.above(),VENT.get().defaultBlockState());
        }
        for(var e:edits.entrySet()){BlockState old=world.getBlockState(e.getKey());if(kind==Kind.GEYSER&&e.getKey().getY()==base.getY()){if(!natural(old))return false;}else if(!old.isAir())return false;}
        edits.forEach((p,state)->world.setBlock(p,state,Block.UPDATE_CLIENTS));return true;
    }
    public static final class VentBlock extends Block {
        VentBlock(Properties p){super(p);}
        @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
            if(!level.isEmptyBlock(pos.above())||random.nextInt(4)!=0)return;
            level.addParticle(ParticleTypes.SNOWFLAKE,pos.getX()+.5+(random.nextDouble()-.5)*.25,pos.getY()+1.04,pos.getZ()+.5+(random.nextDouble()-.5)*.25,0,.014,0);
        }
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var w=(ServerLevel)p.level();
        if(FlightSite.at(w)!=FlightSite.TRITON||p.isCreative()||p.isSpectator()||!p.isAlive()){EXPOSURES.remove(p);return;}
        long time=w.getGameTime(); if(Math.floorMod(time+p.getId(),5)!=0)return;
        BlockPos vent=nearest(w,p); if(vent==null){EXPOSURES.remove(p);return;}
        Exposure before=EXPOSURES.get(p);
        if(before==null||!before.vent.equals(vent)){
            before=new Exposure(vent,time);EXPOSURES.put(p,before);notice(p);
        }
        long elapsed=time-before.entered;
        int phase=(int)Math.floorMod(elapsed,CYCLE_TICKS);
        if(elapsed>=CYCLE_TICKS&&phase<5)notice(p);
        if(active(phase)){
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,20,0,false,false,true));
            if(phase<65)w.sendParticles(ParticleTypes.CLOUD,vent.getX()+.5,vent.getY()+1.08,vent.getZ()+.5,6,.25,.05,.25,.015);
        }
    }
    static boolean active(int phase){return phase>=WARNING_TICKS&&phase<WARNING_TICKS+20;}
    /** Share the oxygen action bar so its periodic update cannot erase an imminent eruption warning. */
    public static @Nullable Component oxygenNotice(ServerPlayer p){
        if(FlightSite.at(p.level())!=FlightSite.TRITON || p.isCreative() || p.isSpectator())return null;
        Exposure exposure=EXPOSURES.get(p);
        if(exposure==null || !exposure.vent.equals(nearest((ServerLevel)p.level(),p)))return null;
        int phase=Math.floorMod(p.level().getGameTime()-exposure.entered,CYCLE_TICKS);
        int seconds=warningSeconds(phase);
        if(seconds>0)return Component.translatable("message.astral_industries.triton_geyser_countdown",seconds);
        return active(phase)?Component.translatable("message.astral_industries.triton_geyser_active"):null;
    }
    static int warningSeconds(int phase){return phase>=0&&phase<WARNING_TICKS?(WARNING_TICKS-phase+19)/20:0;}
    private static void notice(ServerPlayer p){p.sendOverlayMessage(Component.translatable("message.astral_industries.triton_geyser_warning"));}
    static @Nullable BlockPos nearest(ServerLevel w,ServerPlayer p){
        BlockPos feet=p.blockPosition();
        if(!w.hasChunkAt(feet)||w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,feet.getX(),feet.getZ())>feet.getY())return null;
        for(BlockPos v:BlockPos.betweenClosed(feet.offset(-RADIUS,-2,-RADIUS),feet.offset(RADIUS,0,RADIUS))){
            if(!w.hasChunkAt(v)||!w.getBlockState(v).is(VENT.get())||!w.isEmptyBlock(v.above()))continue;
            double dx=p.getX()-v.getX()-.5,dz=p.getZ()-v.getZ()-.5;
            if(dx*dx+dz*dz<=RADIUS*RADIUS&&Math.abs(p.getY()-v.getY())<=2)return v.immutable();
        }
        return null;
    }
}
