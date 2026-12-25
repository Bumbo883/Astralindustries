package dev.astralindustries.industrial;

import dev.astralindustries.europa.EuropaLandscape;
import dev.astralindustries.orbit.SurveyTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.List;
import java.util.ArrayList;

/** Five finite geographic landmarks per seed. The mask is evaluated independently in each chunk. */
public final class TitanLakePlan {
    private static final java.util.Map<Long,List<Lake>> PLANS=java.util.Collections.synchronizedMap(
        new java.util.LinkedHashMap<Long,List<Lake>>(16,.75f,true){
            @Override protected boolean removeEldestEntry(java.util.Map.Entry<Long,List<Lake>> e){return size()>8;}
        });
    public record Lake(int id,int x,int z,double major,double minor,double angle,long salt){
        public int bound(){return (int)Math.ceil(major*1.55)+14;}
        public BlockPos center(){return new BlockPos(x,0,z);}
        public double rawShore(int bx,int bz){
            double dx=bx-x,dz=bz-z,ca=Math.cos(angle),sa=Math.sin(angle);
            double u=dx*ca+dz*sa,v=-dx*sa+dz*ca,t=Math.atan2(v/minor,u/major);
            double phase=(salt>>>11)*0x1.0p-53*2*Math.PI;
            double shape=1+.23*Math.sin(t*3+phase)+.18*Math.cos(t*5-phase)+.11*Math.sin(t*9+2*phase);
            double d=(Math.sqrt(u*u/(major*major)+v*v/(minor*minor))-shape)*minor;
            d+= (field(salt,bx,bz,13)-.5)*8+(field(salt^43,bx,bz,5)-.5)*3;
            return d;
        }
        public double shore(long seed,int bx,int bz){
            double d=rawShore(bx,bz);
            // Preserve an organic dry island or peninsula around an existing prospecting site.
            int rx=Math.floorDiv(bx,SurveyTarget.REGION),rz=Math.floorDiv(bz,SurveyTarget.REGION);
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
                var p=SurveyTarget.TITAN.siteCenter(seed,rx+a,rz+b);
                double dist=Math.hypot(bx-p.getX(),bz-p.getZ());
                if(dist<16)d=Math.max(d,10-dist+(field(salt^71,bx,bz,5)-.5)*2);
            }
            return d;
        }
        public int level(ServerLevel level){
            var source=level.getChunkSource();
            var generator=source.getGenerator();
            int h=generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,level,source.randomState());
            return Math.clamp(h-3,level.getMinY()+12,level.getMaxY()-24);
        }
        /** Deterministic dry shore observation point, evaluating only the mask. */
        public BlockPos shorePoint(long seed){
            for(int ring=0;ring<bound();ring+=4)for(int i=0;i<16;i++){
                double a=angle+i*Math.PI/8;
                int bx=(int)Math.round(x+Math.cos(a)*ring),bz=(int)Math.round(z+Math.sin(a)*ring);
                bx=(bx&~15)+8;bz=(bz&~15)+8;
                double d=shore(seed,bx,bz);
                if(d<4||d>14||rawShore(bx,bz)<3||Math.hypot(bx-x,bz-z)<minor*.8)continue;
                boolean good=true;
                for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)
                    if(rawShore(bx+dx,bz+dz)<1)good=false;
                if(good)return new BlockPos(bx,0,bz);
            }
            return null;
        }
    }
    public static List<Lake> lakes(long seed){synchronized(PLANS){return PLANS.computeIfAbsent(seed,TitanLakePlan::make);}}
    private static List<Lake> make(long seed){
        var rng=net.minecraft.util.RandomSource.create(seed^0x544954414E4C414BL);
        var out=new ArrayList<Lake>();double start=rng.nextDouble()*Math.PI*2;
        int[] distance={480,850,1190,1500,1880},major={26,38,49,63,78},minor={17,25,31,40,47};
        for(int i=0;i<5;i++){
            double a=start+i*Math.PI*2/5+(rng.nextDouble()-.5)*.35,r=distance[i]+rng.nextInt(160);
            int x=((int)(Math.cos(a)*r)&~15)+8,z=((int)(Math.sin(a)*r)&~15)+8;
            int rx=Math.floorDiv(x,SurveyTarget.REGION),rz=Math.floorDiv(z,SurveyTarget.REGION);
            var site=SurveyTarget.TITAN.siteCenter(seed,rx,rz);
            if(Math.hypot(x-site.getX(),z-site.getZ())<18){x+=x>=site.getX()?32:-32;}
            out.add(new Lake(i,x,z,major[i]+rng.nextInt(6),minor[i]+rng.nextInt(5),rng.nextDouble()*Math.PI,rng.nextLong()));
        }
        return List.copyOf(out);
    }
    public static Lake atChunk(long seed,int cx,int cz){
        int x=cx*16+8,z=cz*16+8;
        for(var lake:lakes(seed))if(Math.abs((long)x-lake.x)<=lake.bound()+8&&Math.abs((long)z-lake.z)<=lake.bound()+8)return lake;
        return null;
    }
    private static double unit(long n){return(n>>>11)*0x1.0p-53;}
    private static double field(long seed,int x,int z,int period){
        int gx=Math.floorDiv(x,period),gz=Math.floorDiv(z,period);
        double a=Math.floorMod(x,period)/(double)period,b=Math.floorMod(z,period)/(double)period;
        a=a*a*(3-2*a);b=b*b*(3-2*b);
        double p=unit(EuropaLandscape.mix(seed,gx,gz)),q=unit(EuropaLandscape.mix(seed,gx+1,gz)),
            r=unit(EuropaLandscape.mix(seed,gx,gz+1)),s=unit(EuropaLandscape.mix(seed,gx+1,gz+1));
        return (p+(q-p)*a)*(1-b)+(r+(s-r)*a)*b;
    }
}