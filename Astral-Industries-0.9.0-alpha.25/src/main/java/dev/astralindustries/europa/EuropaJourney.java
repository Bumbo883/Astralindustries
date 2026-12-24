package dev.astralindustries.europa;

import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.orbit.OrbitalProgress.EuropaObjective;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/** Cryogenic Expedition: four existing persisted bits, optional guidance, no travel gate. */
public final class EuropaJourney {
    private EuropaJourney(){}
    public static final int ALL=15;
    private static final EuropaObjective[] ORDER={EuropaObjective.MINE,EuropaObjective.STATION,EuropaObjective.OBSERVATORY,EuropaObjective.LAB};
    public static EuropaObjective next(int mask){for(var s:ORDER)if((mask&(1<<s.ordinal()))==0)return s;return null;}
    public static boolean completed(int mask){return (mask&ALL)==ALL;}
    private static Component label(EuropaObjective s){return Component.translatable("screen.astral_industries.europa_objective_"+s.name().toLowerCase(java.util.Locale.ROOT));}
    public static void announce(Player p){
        int mask=OrbitalProgress.europaBitmask(p);var next=next(mask);
        if(next==null)p.sendSystemMessage(Component.translatable("message.astral_industries.europa_journey_complete"));
        else p.sendSystemMessage(Component.translatable("message.astral_industries.europa_journey_progress",Integer.bitCount(mask&ALL),label(next)));
    }
    record Candidate(BlockPos marker,BlockPos approach,boolean modern){}
    private static List<Candidate> candidates(long seed,BlockPos origin,EuropaObjective goal) {
        var map=new LinkedHashMap<Long,Candidate>();int cx=origin.getX()>>7,cz=origin.getZ()>>7;
        for(int dx=-5;dx<=5;dx++)for(int dz=-5;dz<=5;dz++){
            int x=cx+dx,z=cz+dz;
            if(goal==EuropaObjective.MINE||goal==EuropaObjective.STATION){
                int[] offsets=goal==EuropaObjective.MINE?new int[]{EuropaStructureSites.mineOffset(seed,x,z)}:new int[]{EuropaStructureSites.stationOffset(seed,x,z),EuropaStructureSites.legacyStationOffset(seed,x,z)};
                for(int i=0;i<offsets.length;i++){
                    int off=offsets[i];if(off<0)continue;
                    int a=x*8+off/8,b=z*8+off%8;
                    boolean modern=i==0&&(goal==EuropaObjective.MINE?EuropaPopulation.mineCell(x,z):EuropaPopulation.stationCell(x,z))&&!EuropaPopulation.reservedLabChunk(seed,a,b);
                    BlockPos p=new BlockPos(a*16+8,0,b*16+8);put(map,new Candidate(p,p,modern));
                }
            }else{
                var potential=EuropaLabFeature.potentialCell(seed,x,z);if(potential==null)continue;
                var f=potential.fissureOrigin();
                if(goal==EuropaObjective.OBSERVATORY){BlockPos p=f.offset(8,0,8);put(map,new Candidate(p,p,EuropaPopulation.observatoryCell(x,z)));continue;}
                var site=EuropaLabFeature.siteForFissure(seed,f.getX()>>4,f.getZ()>>4);if(site==null)continue;
                var p=site.labOrigin().offset(12,0,10);
                put(map,new Candidate(p,new BlockPos(site.poolShaftX(),0,site.tunnelZ()),EuropaPopulation.allowsLab(seed,site)));
            }
        }
        var result=new ArrayList<>(map.values());result.sort(Comparator.comparingLong(c->EuropaPopulation.horizontal(c.approach(),origin)));return result;
    }
    private static void put(LinkedHashMap<Long,Candidate> map,Candidate c){long k=EuropaLabFeature.pack(c.marker().getX()>>4,c.marker().getZ()>>4);map.merge(k,c,(a,b)->a.modern()?a:b);}
    private static boolean matches(BlockEntity b,EuropaObjective goal){return switch(goal){
        case MINE -> b instanceof MinePanelEntity;
        case STATION -> b instanceof CryoAnalyzerBlock.CryoAnalyzerEntity;
        case OBSERVATORY -> b instanceof AirlockPanelEntity;
        case LAB -> b instanceof LabConsoleBlock.LabConsoleEntity;
    };}
    private static boolean confirmed(ServerLevel level,Candidate c,EuropaObjective goal,boolean load){
        if(!load&&!level.hasChunkAt(c.marker()))return false;
        var chunk=level.getChunk(c.marker().getX()>>4,c.marker().getZ()>>4);
                // Newly generated chunks may still hold the factory's pending block-entity NBT.
        // Resolve every pending position before judging the structure missing.
        for(var pos:List.copyOf(chunk.getBlockEntitiesPos())) if(matches(chunk.getBlockEntity(pos),goal))return true;
        int cx=c.marker().getX()&~15,cz=c.marker().getZ()&~15;
        int x=switch(goal){case MINE,OBSERVATORY->cx+8;case STATION->cx+5;case LAB->c.marker().getX();};
        int z=switch(goal){case MINE,OBSERVATORY->cz+6;case STATION->cz+2;case LAB->c.marker().getZ();};
        var block=switch(goal){case MINE->dev.astralindustries.registry.Machines.MINE_PANEL.get();
            case STATION->dev.astralindustries.registry.Machines.CRYO_ANALYZER.get();
            case OBSERVATORY->dev.astralindustries.registry.Machines.AIRLOCK_PANEL.get();
            case LAB->dev.astralindustries.registry.Machines.LAB_CONSOLE.get();};
        for(int y=level.getMinY()+1;y<level.getMaxY();y++){
            var pos=new BlockPos(x,y,z);
            if(chunk.getBlockState(pos).is(block)&&matches(chunk.getBlockEntity(pos),goal))return true;
        }
        return false;
    }
    public static BlockPos locate(ServerLevel level,BlockPos origin,EuropaObjective goal){
        var c=candidates(level.getSeed(),origin,goal);
        for(var p:c)if(confirmed(level,p,goal,false))return p.approach();
        int tried=0;for(var p:c){if(!p.modern())continue;if(++tried>14)break;if(confirmed(level,p,goal,true))return p.approach();}
        return null;
    }
    public static void guide(ServerLevel level,Player p){
        if(FlightSite.at(level)!=FlightSite.EUROPA)return;
        announce(p);var goal=next(OrbitalProgress.europaBitmask(p));if(goal==null||!level.structureManager().shouldGenerateStructures())return;
        var target=locate(level,p.blockPosition(),goal);
        if(target!=null)p.sendSystemMessage(Component.translatable("message.astral_industries.europa_journey_waypoint",target.getX(),target.getZ()));
        else p.sendSystemMessage(Component.translatable("message.astral_industries.europa_journey_not_found"));
    }
}