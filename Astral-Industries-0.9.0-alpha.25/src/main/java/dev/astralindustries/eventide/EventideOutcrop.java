package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Bounded initial landing outcrop generated only in new Eventide chunks, never retrofits a save. */
public final class EventideOutcrop extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    static {TYPES.register("eventide_outcrop",EventideOutcrop::new);}
    public static void register(IEventBus bus){TYPES.register(bus);}
    private EventideOutcrop(){super(NoneFeatureConfiguration.CODEC);}
    public static final int LANDING_Y=100;
    public static int surface(long seed,int x,int z,int floor) {
        if(Math.abs(x)>48||Math.abs(z)>48)return floor;
        if(Math.abs(x)<=3&&Math.abs(z)<=3)return 99; // uninterrupted central 7x7 dry rock
        double angle=Math.atan2(z*.96,x*.75),phase=(seed&255)*.0245;
        double radius=Math.hypot(x/15.0,z/12.0)/(1+.19*Math.sin(angle*3+phase)+.10*Math.cos(angle*5-phase));
        if(radius>2.55)return floor;
        if(radius<.64)return 99+(int)Math.round(1.4*Math.sin(x*.55+z*.27+phase)+.8*Math.cos(z*.63-x*.24));
        if(radius<1.03)return (int)Math.round(99-(radius-.64)*11);
        if(radius<1.65)return (int)Math.round(94-(radius-1.03)*8.4);
        double t=Math.max(0,Math.min(1,(2.55-radius)/.9)); t=t*t*(3-2*t);
        return Math.max(floor,(int)Math.round(floor+(89-floor)*t));
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var w=c.level(); if(FlightSite.at(w.getLevel())!=FlightSite.EVENTIDE)return false;
        int x0=c.origin().getX()&~15,z0=c.origin().getZ()&~15;
        if(x0 < -64||x0>48||z0< -64||z0>48)return false;
        boolean changed=false;long seed=w.getSeed();
        for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){
            int floor=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
            if(floor<1||floor>94)continue;
            int top=surface(seed,x,z,floor);
            if(top<=floor)continue;
            for(int y=floor+1;y<=top;y++){
                BlockPos p=new BlockPos(x,y,z);var old=w.getBlockState(p);
                if(!old.isAir()&&!old.is(Blocks.WATER))break;
                int stratum=Math.floorMod(y+Math.floorDiv(x+z,6),7);
                var block=(y==top&&top<96)?Blocks.GRAVEL:stratum<=1?Blocks.TUFF:stratum<=3?Blocks.BASALT:Blocks.DEEPSLATE;
                if(y==top&&top>=96)block=(Math.floorMod(x*31+z*17+(int)seed,5)==0)?Blocks.TUFF:Blocks.BASALT;
                w.setBlock(p,block.defaultBlockState(),2);changed=true;
            }
        }
        return changed;
    }
}
