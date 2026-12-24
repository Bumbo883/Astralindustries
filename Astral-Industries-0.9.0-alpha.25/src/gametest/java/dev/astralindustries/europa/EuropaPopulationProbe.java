package dev.astralindustries.europa;
import dev.astralindustries.orbit.OrbitalProgress.EuropaObjective;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
public final class EuropaPopulationProbe {
    private EuropaPopulationProbe(){}
    public static void validate(GameTestHelper h){
        for(int x=-8;x<8;x+=4)for(int z=-8;z<8;z+=4){
            int m=0,s=0,o=0,l=0,r=0;
            for(int i=0;i<4;i++)for(int j=0;j<4;j++){
                if(EuropaPopulation.mineCell(x+i,z+j))m++;
                if(EuropaPopulation.stationCell(x+i,z+j))s++;
                if(EuropaPopulation.observatoryCell(x+i,z+j))o++;
                if(EuropaPopulation.labCell(x+i,z+j))l++;
                if(EuropaPopulation.markerRegion(x+i,z+j))r++;
            }
            h.assertTrue(m==8&&s==8&&o==4&&l==4&&r==8,"balanced cells");
        }
        h.assertTrue(EuropaJourney.next(0)==EuropaObjective.MINE,"mine first");
        h.assertTrue(EuropaJourney.next(2)==EuropaObjective.STATION,"station second");
        h.assertTrue(EuropaJourney.next(6)==EuropaObjective.OBSERVATORY,"observatory third");
        h.assertTrue(EuropaJourney.next(7)==EuropaObjective.LAB,"lab last");
        h.assertTrue(EuropaJourney.completed(15)&&!EuropaJourney.completed(14),"all four bits");
        for(long seed:new long[]{0,42,517}){
            int old=0,active=0;long minDist=Long.MAX_VALUE;
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
                var p=EuropaLabFeature.potentialCell(seed,x,z);if(p==null)continue;
                var f=p.fissureOrigin();var site=EuropaLabFeature.siteForFissure(seed,f.getX()>>4,f.getZ()>>4);if(site==null)continue;
                old++;if(!EuropaPopulation.allowsLab(seed,site))continue;active++;
                for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){
                    if(!EuropaPopulation.observatoryCell(x+i,z+j))continue;
                    var o=EuropaLabFeature.potentialCell(seed,x+i,z+j);if(o==null)continue;
                    var q=o.fissureOrigin().offset(8,0,8);
                    minDist=Math.min(minDist,Math.min(EuropaPopulation.horizontal(q,site.labCenter()),EuropaPopulation.horizontal(q,new BlockPos(site.poolShaftX(),0,site.tunnelZ()))));
                }
            }
            h.assertTrue(active>=4&&active*2<=old+4,"lab density lower and viable seed "+seed+" old="+old+" active="+active);
            h.assertTrue(minDist>=96L*96L,"lab-observatory clearance seed "+seed);
            System.out.println("EUROPA_POPULATION seed="+seed+" legacy="+old+" active="+active+" min="+Math.sqrt(minDist));
        }
    }
}