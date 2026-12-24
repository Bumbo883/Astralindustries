package dev.astralindustries.industrial;

import dev.astralindustries.orbit.SurveyTarget;
import net.minecraft.core.BlockPos;

/** New chunks only. Vein coordinates and the five methane basins never change. */
public final class TitanPopulation {
    private TitanPopulation() {}
    public static final int MIN_DEPOT_SURVEY=144;
    /** A visible shelter on one in nine survey regions; the other eight keep their veins. */
    public static boolean surveyRegion(int rx,int rz) {
        return Math.floorMod(rx,3)==1 && Math.floorMod(rz,3)==1;
    }
    public static boolean visibleSurvey(long seed,BlockPos p) {
        int rx=Math.floorDiv(p.getX(),SurveyTarget.REGION),rz=Math.floorDiv(p.getZ(),SurveyTarget.REGION);
        if(!surveyRegion(rx,rz))return false;
        var lake=TitanLakePlan.atChunk(seed,p.getX()>>4,p.getZ()>>4);
        return lake==null||lake.rawShore(p.getX(),p.getZ())>15;
    }
    /** One in four legacy depot regions, retaining their original deterministic anchor. */
    static boolean depotRegion(int cx,int cz) {
        return Math.floorMod(Math.floorDiv(cx,8),2)==0 && Math.floorMod(Math.floorDiv(cz,8),2)==0;
    }
    static boolean awayFromVisibleSurvey(long seed,int cx,int cz) {
        int x=cx*16+8,z=cz*16+8;
        int rx=Math.floorDiv(x,SurveyTarget.REGION),rz=Math.floorDiv(z,SurveyTarget.REGION);
        for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
            var p=SurveyTarget.TITAN.siteCenter(seed,rx+a,rz+b);
            long dx=(long)x-p.getX(),dz=(long)z-p.getZ();
            if(dx*dx+dz*dz<(long)MIN_DEPOT_SURVEY*MIN_DEPOT_SURVEY && visibleSurvey(seed,p))return false;
        }
        return true;
    }
}