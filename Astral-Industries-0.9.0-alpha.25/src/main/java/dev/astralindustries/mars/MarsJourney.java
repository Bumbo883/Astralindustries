package dev.astralindustries.mars;

import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.orbit.SurveySiteFeature;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** The Red Frontier expedition: a guided optional journey, preserving the original four bits. */
public final class MarsJourney {
    public static final int SURVEY=4, ALL=31;
    private static final int[] ORDER={SURVEY,0,1,2,3};
    public static int orderBit(int index){return ORDER[index];}
    public static int next(int mask){for(int bit:ORDER)if((mask&(1<<bit))==0)return bit;return -1;}
    public static boolean completed(int mask){return (mask&ALL)==ALL;}
    public static void announce(Player player){
        int mask=OrbitalProgress.marsBitmask(player),bit=next(mask);
        if(bit<0){player.sendSystemMessage(Component.translatable("message.astral_industries.mars_journey_complete"));return;}
        player.sendSystemMessage(Component.translatable("message.astral_industries.mars_journey_progress",
            Integer.bitCount(mask&ALL), Component.translatable("screen.astral_industries.mars_expedition_"+(bit+1))));
    }
    // Accept both the original sandstone relay and the new ceramic shelter at their deterministic center.
    // A mined chest or Lootr conversion must never invalidate the old site.
    public static BlockPos realShelter(ServerLevel level,BlockPos center){
        if(!level.hasChunkAt(center))return null;
        int roof=level.getHeight(Heightmap.Types.WORLD_SURFACE,center.getX(),center.getZ());
        for(int y=roof-10;y<=roof;y++){
            var b=center.atY(y);var floor=level.getBlockState(b.below());
            if(!(floor.is(MarsDecor.HULL.get())||floor.is(Blocks.CUT_RED_SANDSTONE)))continue;
            if(!level.getBlockState(b).is(Blocks.LIGHTNING_ROD)||!level.getBlockState(b.above(4)).is(Blocks.SEA_LANTERN)
              ||!level.getBlockState(b.offset(1,0,1)).is(Blocks.CHISELED_COPPER))continue;
            if(SurveySiteFeature.findVeinDepth(level,b)>=0)return b;
            // A fully mined vein is still a valid scientific waypoint.
            return b;
        }
        return null;
    }
    private static long distance(BlockPos a,BlockPos b){long x=(long)a.getX()-b.getX(),z=(long)a.getZ()-b.getZ();return x*x+z*z;}
    public static java.util.List<BlockPos> candidates(long seed,BlockPos origin){
        var out=new java.util.ArrayList<BlockPos>();
        int rx=Math.floorDiv(origin.getX(),SurveyTarget.REGION),rz=Math.floorDiv(origin.getZ(),SurveyTarget.REGION);
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)out.add(SurveyTarget.MARS.siteCenter(seed,rx+dx,rz+dz));
        out.sort(java.util.Comparator.comparingLong(p->distance(p,origin)));return out;
    }
    private static BlockPos findShelter(ServerLevel level,BlockPos origin){
        for(var p:candidates(level.getSeed(),origin).stream().limit(8).toList()){
            level.getChunk(p.getX()>>4,p.getZ()>>4);
            var found=realShelter(level,p);if(found!=null)return found;
        }return null;
    }
    public static boolean recordNearbySurvey(ServerLevel level,Player player){
        if(FlightSite.at(level)!=FlightSite.MARS||!level.structureManager().shouldGenerateStructures())return false;
        if((OrbitalProgress.marsBitmask(player)&(1<<SURVEY))!=0)return false;
        var o=player.blockPosition();
        for(var center:candidates(level.getSeed(),o)){
            if(distance(center,o)>12L*12L)break;
            var b=realShelter(level,center);
            if(b!=null&&Math.abs(b.getY()-o.getY())<=6){
                OrbitalProgress.completeMars(player,SURVEY);
                int depth=SurveySiteFeature.findVeinDepth(level,b);
                player.sendSystemMessage(Component.translatable("message.astral_industries.mars_survey_recorded"));
                if(depth>=0)player.sendSystemMessage(Component.translatable("message.astral_industries.mars_survey_depth",depth));
                return true;
            }
        }return false;
    }
    public static boolean guide(ServerLevel level,Player player){
        if(FlightSite.at(level)!=FlightSite.MARS)return false;
        announce(player);int bit=next(OrbitalProgress.marsBitmask(player));
        if(bit<0)return true;
        if(!level.structureManager().shouldGenerateStructures())return false;
        BlockPos origin=player.blockPosition(),target=null;
        if(bit==SURVEY)target=findShelter(level,origin);
        else if(bit==MarsExpeditions.Site.EXCAVATION.ordinal())return MarsExpeditions.sendExcavationSector(level,player,origin);
        else{
            var holder=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(MarsExpeditions.Site.values()[bit].key()).orElse(null);
            if(holder!=null){var result=level.getChunkSource().getGenerator().findNearestMapStructure(level,HolderSet.direct(holder),origin,32,false);if(result!=null)target=result.getFirst();}
        }
        if(target==null){player.sendSystemMessage(Component.translatable("message.astral_industries.mars_journey_not_found"));return false;}
        player.sendSystemMessage(Component.translatable("message.astral_industries.mars_journey_waypoint",target.getX(),target.getZ()));return true;
    }
    private MarsJourney(){}
}
