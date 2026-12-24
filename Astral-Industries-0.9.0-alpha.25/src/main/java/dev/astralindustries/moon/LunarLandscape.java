package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** New chunks only; decorates existing impact geometry after ores, never cuts ores or structures. */
public final class LunarLandscape extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    static {TYPES.register("lunar_landscape",LunarLandscape::new);}
    public static void register(IEventBus bus){TYPES.register(bus);}
    private LunarLandscape(){super(NoneFeatureConfiguration.CODEC);}
    static long mix(long seed,int x,int z){long n=seed^((long)x*341873128712L)^((long)z*132897987541L);n^=n>>>33;n*=0xff51afd7ed558ccdL;n^=n>>>33;n*=0xc4ceb9fe1a85ec53L;return n^(n>>>33);}
    static double unit(long n){return (n>>>11)*0x1.0p-53;}
    static double field(long seed,int x,int z,int period){int gx=Math.floorDiv(x,period),gz=Math.floorDiv(z,period);double fx=Math.floorMod(x,period)/(double)period,fz=Math.floorMod(z,period)/(double)period;fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);double a=unit(mix(seed,gx,gz)),b=unit(mix(seed,gx+1,gz)),c=unit(mix(seed,gx,gz+1)),d=unit(mix(seed,gx+1,gz+1));return (a+(b-a)*fx)*(1-fz)+(c+(d-c)*fx)*fz;}
    static int surface(long seed,int x,int z,int slope){double v=.78*field(seed^0x4d4f4f4e44555354L,x,z,35)+.22*field(seed^0x454a45435441L,x,z,9);if(slope>=2&&v<.43||v<.22)return 2;if(slope<=1&&(v>.54||field(seed^0x4455535450415443L,x,z,12)>.68))return 1;return 0;}
    static boolean boulder(long seed,int x,int z,int slope){double patch=field(seed^0x424f554c444552L,x,z,28);return slope<=1&&unit(mix(seed^0x524f434bL,x,z))<(patch>.64?.025:patch>.42?.011:.003);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        var l=ctx.level();if(!MoonSurvival.isMoon(l.getLevel()))return false;int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15;long seed=l.getSeed();
        // Reuse the existing conservative landing, survey-site and installation exclusions. The
        // margin covers this chunk plus a buffer and does not load neighbouring chunks.
        if(!LunarCraterFeature.isAllowed(seed,new LunarCraterFeature.Crater(x0+8,z0+8,12,0,0,0),l.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)))return false;
        int[][] top=new int[16][16];for(int i=0;i<16;i++)for(int j=0;j<16;j++)top[i][j]=l.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x0+i,z0+j)-1;
        boolean changed=false;var stone=Machines.MOONSTONE.get();
        for(int i=0;i<16;i++)for(int j=0;j<16;j++){
            int y=top[i][j],x=x0+i,z=z0+j;if(y<=l.getMinY()+2||y>=l.getMaxY()-2)continue;var at=new BlockPos(x,y,z);
            if(!l.getBlockState(at).is(stone)||!l.getBlockState(at.above()).isAir())continue;
            int slope=0;for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)slope=Math.max(slope,Math.abs(y-top[Math.clamp(i+a,0,15)][Math.clamp(j+b,0,15)]));
            int type=surface(seed,x,z,slope);BlockState material=switch(type){case 1->LunarDecor.DUST.get().defaultBlockState();case 2->LunarDecor.BASALT.get().defaultBlockState();default->LunarDecor.REGOLITH.get().defaultBlockState();};
            l.setBlock(at,material,2);changed=true;
            // One solid support layer, no collapse or ore replacement; keep exposed ore intact.
            if(type!=2&&l.getBlockState(at.below()).is(stone)&&unit(mix(seed^0x4c41594552L,x,z))<.30)l.setBlock(at.below(),LunarDecor.REGOLITH.get().defaultBlockState(),2);
            if(boulder(seed,x,z,slope))l.setBlock(at.above(),LunarDecor.BOULDER.get().defaultBlockState().setValue(LunarDecor.BoulderBlock.FORM,Math.floorMod(mix(seed^0x464f524dL,x,z),16)),2);
        }
        return changed;
    }
}