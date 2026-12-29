package dev.astralindustries.europa;

import dev.astralindustries.orbit.OrbitalProgress.EuropaObjective;
import net.minecraft.core.BlockPos;

/** New terrain only: keep old pure anchor APIs for existing saved worlds and locators. */
public final class EuropaPopulation {
    private EuropaPopulation(){}
    public static final int MIN_LAB_OBSERVATORY=96;
    public static boolean mineCell(int x,int z){return (x&1)==0&&(z&1)==0;}
    public static boolean stationCell(int x,int z){return (x&1)==1&&(z&1)==1;}
    private static int deepSector(int x,int z){return Math.floorMod(x+2*(Math.floorDiv(z,8)&1),4);} public static boolean observatoryCell(int x,int z){return deepSector(x,z)==0;}
    public static boolean markerRegion(int x,int z){return Math.floorMod(x+2*(z&1),4)==0;}
    public static boolean labCell(int x,int z){return deepSector(x,z)==2;}
    public static long horizontal(BlockPos a,BlockPos b){long x=(long)a.getX()-b.getX(),z=(long)a.getZ()-b.getZ();return x*x+z*z;}
    public static boolean allowsLab(long seed,EuropaLabFeature.LabSite site){
        int cx=site.fissureOrigin().getX()>>7,cz=site.fissureOrigin().getZ()>>7;
        if(!labCell(cx,cz))return false;
        long min=(long)MIN_LAB_OBSERVATORY*MIN_LAB_OBSERVATORY;
        BlockPos mouth=new BlockPos(site.poolShaftX(),0,site.tunnelZ());
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            if(!observatoryCell(cx+dx,cz+dz))continue;
            var candidate=EuropaLabFeature.potentialCell(seed,cx+dx,cz+dz);
            if(candidate==null)continue;
            BlockPos obs=candidate.fissureOrigin().offset(8,0,8);
            if(horizontal(obs,mouth)<min||horizontal(obs,site.labCenter())<min)return false;
        }
        return true;
    }
    static boolean reservedLabChunk(long seed,int cx,int cz){
        return EuropaLabFeature.sitesForChunk(seed,cx,cz).stream().anyMatch(s->allowsLab(seed,s));
    }
}