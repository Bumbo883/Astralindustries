package dev.astralindustries.industrial;

import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/** Optional industrial expedition. Discovery requires actual blocks; industrial proof comes from
 * completed machine operations, not ownership of imported fuel. Existing travel recipes are untouched. */
public final class TitanJourney {
    public static final int SURVEY=1,LAKE=2,EXTRACTION=4,FUEL=8,DEPOT=16,MAIN=15;
    private TitanJourney(){}
    private static Component msg(String key,Object...args){return Component.translatable("message.astral_industries.titan_journey_"+key,args);}
    public static boolean complete(Player p,int bit){
        if(FlightSite.at(p.level())!=FlightSite.TITAN||!OrbitalProgress.completeTitan(p,bit))return false;
        p.sendSystemMessage(msg("recorded",msg(label(bit))));
        return true;
    }
    private static String label(int bit){return switch(bit){case SURVEY->"survey";case LAKE->"lake";case EXTRACTION->"extract";case FUEL->"fuel";default->"depot";};}
    public static int next(int mask){for(int b:new int[]{SURVEY,LAKE,EXTRACTION,FUEL})if((mask&b)==0)return b;return 0;}
    public static boolean nearSurvey(ServerLevel l,BlockPos p){
        int rx=Math.floorDiv(p.getX(),SurveyTarget.REGION),rz=Math.floorDiv(p.getZ(),SurveyTarget.REGION);
        var site=SurveyTarget.TITAN.siteCenter(l.getSeed(),rx,rz);
        if(Math.abs(site.getX()-p.getX())>10||Math.abs(site.getZ()-p.getZ())>10||!l.hasChunkAt(site))return false;
        for(int dy=-8;dy<=8;dy++){
            var b=site.atY(p.getY()+dy);
            if(!l.getBlockState(b.below()).is(Blocks.CUT_COPPER))continue;
            if(l.getBlockState(b.above(4)).is(TitanDecor.SURVEY_BEACON.get())
                &&l.getBlockState(b.offset(1,0,1)).is(TitanDecor.SURVEY_MARKER.get()))return true;
            // Legacy relay from older generated chunks; vein-only sites have neither marker nor rod.
            if(l.getBlockState(b.above(4)).is(Blocks.SEA_LANTERN)
                &&l.getBlockState(b.offset(1,0,1)).is(Blocks.CHISELED_COPPER))return true;
        }
        return false;
    }
    public static boolean nearLake(ServerLevel l,BlockPos p){
        for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++){
            if(x*x+z*z>144||!l.hasChunkAt(p.offset(x,0,z)))continue;
            for(int y=-6;y<=6;y++)if(MethaneFluids.isDeposit(l.getBlockState(p.offset(x,y,z))))return true;
        }
        return false;
    }
    private static long horizontal(BlockPos a,BlockPos b){long dx=(long)a.getX()-b.getX(),dz=(long)a.getZ()-b.getZ();return dx*dx+dz*dz;}
    private static void hint(Player p,BlockPos target,int sector){
        if(target==null){p.sendSystemMessage(msg("unlocated"));return;}
        int x=Math.floorDiv(target.getX(),sector)*sector,z=Math.floorDiv(target.getZ(),sector)*sector;
        p.sendSystemMessage(msg("region",x,x+sector-1,z,z+sector-1));
    }
    public static void guide(ServerLevel l,Player p){
        if(FlightSite.at(l)!=FlightSite.TITAN)return;
        var pos=p.blockPosition();
        if(nearSurvey(l,pos))complete(p,SURVEY);
        if(nearLake(l,pos))complete(p,LAKE);
        int mask=OrbitalProgress.titanBitmask(p),goal=next(mask);
        if(goal==0)p.sendSystemMessage(msg("complete"));else p.sendSystemMessage(msg("progress",Integer.bitCount(mask&MAIN),msg(label(goal))));
        if(goal==SURVEY){
            int rx=Math.floorDiv(pos.getX(),SurveyTarget.REGION),rz=Math.floorDiv(pos.getZ(),SurveyTarget.REGION);
            BlockPos closest=null;long distance=Long.MAX_VALUE;
            if(l.structureManager().shouldGenerateStructures())for(int dx=-5;dx<=5;dx++)for(int dz=-5;dz<=5;dz++){
                var candidate=SurveyTarget.TITAN.siteCenter(l.getSeed(),rx+dx,rz+dz);
                if(!TitanPopulation.visibleSurvey(l.getSeed(),candidate)||!l.getWorldBorder().isWithinBounds(candidate))continue;
                if(l.hasChunkAt(candidate)){
                    int surface=l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,candidate.getX(),candidate.getZ());
                    if(!nearSurvey(l,candidate.atY(surface-3)))continue;
                }
                long d=horizontal(pos,candidate);if(d<distance){distance=d;closest=candidate;}
            }
            hint(p,closest,96);
        }else if(goal==LAKE){
            BlockPos closest=null;long distance=Long.MAX_VALUE;
            for(var lake:TitanLakePlan.lakes(l.getSeed())){
                var c=lake.center();if(!l.getWorldBorder().isWithinBounds(c))continue;
                long d=horizontal(pos,c);if(d<distance){distance=d;closest=c;}
            }
            // Coarse sector on purpose. The five reservoirs are discoveries, not exact waypoints.
            hint(p,closest,384);
        }else if(goal==EXTRACTION)p.sendSystemMessage(msg("extract_hint"));
        else if(goal==FUEL)p.sendSystemMessage(msg("fuel_hint"));
        if((mask&DEPOT)==0)p.sendSystemMessage(msg("depot_optional"));
    }
    static void inspectMachine(Player p,MachineEntity m){
        if((m.titanEvidence()&1)!=0)complete(p,EXTRACTION);
        if((m.titanEvidence()&2)!=0)complete(p,FUEL);
    }
}