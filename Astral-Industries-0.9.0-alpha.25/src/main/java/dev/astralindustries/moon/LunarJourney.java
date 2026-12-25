package dev.astralindustries.moon;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.orbit.SurveySiteFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** One coherent expedition using the original persisted objectives. No reordered bits or new travel gates. */
public final class LunarJourney {
    private static final OrbitalProgress.LunarObjective[] STEPS=OrbitalProgress.LunarObjective.values();
    public static final int ALL=(1<<STEPS.length)-1;
    public static OrbitalProgress.LunarObjective next(int mask){
        for(var step:STEPS)if((mask&(1<<step.ordinal()))==0)return step;
        return null;
    }
    public static boolean completed(int mask){return (mask&ALL)==ALL;}
    public static void announce(Player player){
        int mask=OrbitalProgress.objectiveBitmask(player);
        var step=next(mask);
        if(step==null){player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_journey_complete"));return;}
        player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_journey_progress",
                Integer.bitCount(mask&ALL), Component.translatable("message.astral_industries.lunar_journey_step_"+step.name().toLowerCase(java.util.Locale.ROOT))));
    }
    /** A deliberate prospector scan gives the next useful location, never changes worldgen or consumes items. */
    public static void guide(ServerLevel level,Player player){
        if(!MoonSurvival.isMoon(level))return;
        announce(player);
        var step=next(OrbitalProgress.objectiveBitmask(player));
        if(step==null||!level.structureManager().shouldGenerateStructures())return;
        BlockPos origin=player.blockPosition(),target=null;
        if(step==OrbitalProgress.LunarObjective.SITE){
            target=findShelter(level,origin);
        }else if(step==OrbitalProgress.LunarObjective.BUNKER){
            for(var a:MoonAnchorPlacement.anchorsForSeed(level.getSeed(),1500,3)){
                BlockPos p=new BlockPos(a.x()*16+8,0,a.z()*16+8);
                if(target==null||horizontalDistance(p,origin)<horizontalDistance(target,origin))target=p;
            }
        }else{
            String id=switch(step){case VESSEL->"crashed_vessel";case OUTPOST->"lunar_outpost";case DOME->"lunar_dome";case MINING->"mining_complex";default->throw new IllegalStateException();};
            var holder=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,id))).orElse(null);
            if(holder!=null){
                var found=level.getChunkSource().getGenerator().findNearestMapStructure(level,HolderSet.direct(holder),origin,32,false);
                if(found!=null)target=found.getFirst();
            }
        }
        if(target!=null)player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_journey_waypoint",target.getX(),target.getZ()));
        else player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_journey_not_found"));
    }
    public static java.util.List<BlockPos> shelterCandidates(long seed,BlockPos origin){
        int rx=Math.floorDiv(origin.getX(),SurveyTarget.REGION),rz=Math.floorDiv(origin.getZ(),SurveyTarget.REGION);
        var candidates=new java.util.ArrayList<BlockPos>();
        var anchors=MoonAnchorPlacement.anchorsForSeed(seed,1500,3);
        for(int dx=-20;dx<=20;dx++)for(int dz=-20;dz<=20;dz++){
            if(!SurveySiteFeature.isShelterRegion(seed,rx+dx,rz+dz))continue;
            BlockPos p=SurveyTarget.MOON.siteCenter(seed,rx+dx,rz+dz);
            if(anchors.stream().anyMatch(a->Math.max(Math.abs((p.getX()>>4)-a.x()),Math.abs((p.getZ()>>4)-a.z()))<=8))continue;
            candidates.add(p);
        }
        candidates.sort(java.util.Comparator.comparingLong(p->horizontalDistance(p,origin)));
        return candidates;
    }
    private static BlockPos findShelter(ServerLevel level,BlockPos origin){
        // Probe a bounded list of actual shelter candidates, never send the player to a seam-only region.
        for(var p:shelterCandidates(level.getSeed(),origin).stream().limit(3).toList()){
            level.getChunk(p.getX()>>4,p.getZ()>>4);
            level.getChunk((p.getX()+4)>>4,(p.getZ()-2)>>4);
            int surface=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ());
            BlockPos found=SurveySiteFeature.findRealSiteBase(level,p,surface-3);
            if(found!=null)return found;
        }
        return null;
    }
    private static long horizontalDistance(BlockPos a,BlockPos b){long x=(long)a.getX()-b.getX(),z=(long)a.getZ()-b.getZ();return x*x+z*z;}
    private LunarJourney(){}
}
