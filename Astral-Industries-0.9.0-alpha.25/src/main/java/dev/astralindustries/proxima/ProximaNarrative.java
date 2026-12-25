
package dev.astralindustries.proxima;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.StructureStart;
/** Native research outpost -> four independent resonance readings -> unique vault -> future Eventide clearance. */
public final class ProximaNarrative {
    private static final String MSG="message.astral_industries.proxima_narrative_";
    private static boolean proxima(ServerLevel l){return FlightSite.at(l)==FlightSite.PROXIMA_B;}
    static StructureStart site(ServerLevel l,BlockPos pos,String id){return l.structureManager().getStructureWithPieceAt(pos,ProximaNarrativePlan.structure(l,id));}
    public static void outpost(ServerPlayer p,BlockPos pos){
        var l=p.level();if(!proxima(l)||!site(l,pos,ProximaNarrativePlan.OUTPOST).isValid())return;
        var plan=ProximaNarrativePlan.get(l);if(!plan.ready()){p.sendSystemMessage(Component.translatable(MSG+"unavailable"));return;}
        p.sendSystemMessage(Component.translatable(MSG+"dossier"));
        for(int i=0;i<4;i++){var target=plan.monoliths().get(i).position();p.sendSystemMessage(Component.translatable(MSG+"location",i+1,target.getX(),target.getY(),target.getZ()));}
        var data=ProximaNarrativeData.get(l);p.sendSystemMessage(Component.translatable(MSG+"progress",Integer.bitCount(data.mask(p.getUUID())),4));if(data.all(p.getUUID()))coordinates(p,plan);
    }
    static int fragmentValue(BlockPos target,int index){return switch(index){case 0->Math.floorDiv(target.getX(),100)*100;case 1->Math.floorMod(target.getX(),100);case 2->Math.floorDiv(target.getZ(),100)*100;case 3->Math.floorMod(target.getZ(),100);default->throw new IllegalArgumentException("fragment");};}
    private static void coordinates(ServerPlayer p,ProximaNarrativePlan.Plan plan){var q=plan.vault().position();p.sendSystemMessage(Component.translatable(MSG+"coordinates",q.getX(),q.getY()-3,q.getZ()));}
    public static boolean monolith(ServerPlayer p,BlockPos pos){
        var l=p.level();if(!proxima(l))return false;var start=site(l,pos,ProximaNarrativePlan.MONOLITH);if(!start.isValid())return false;
        var plan=ProximaNarrativePlan.get(l);if(!plan.ready()){p.sendSystemMessage(Component.translatable(MSG+"unavailable"));return true;}
        int index=plan.index(start.getChunkPos());if(index<0||!plan.monoliths().get(index).position().equals(pos))return false;
        var d=ProximaNarrativeData.get(l);boolean fresh=d.record(p.getUUID(),index);p.sendSystemMessage(Component.translatable(MSG+(fresh?"fragment_new":"fragment_repeat"),index+1));
        p.sendSystemMessage(Component.translatable(MSG+"part_"+index,fragmentValue(plan.vault().position(),index)));p.sendSystemMessage(Component.translatable(MSG+"progress",Integer.bitCount(d.mask(p.getUUID())),4));
        if(d.all(p.getUUID()))coordinates(p,plan);return true;
    }
    static boolean isNaturalVault(ServerLevel l,BlockPos pos){return proxima(l)&&site(l,pos,ProximaNarrativePlan.VAULT).isValid();}
    static boolean isPlannedVault(ServerLevel l,BlockPos pos){if(!isNaturalVault(l,pos))return false;var plan=ProximaNarrativePlan.get(l);return plan.ready()&&site(l,pos,ProximaNarrativePlan.VAULT).getChunkPos().equals(plan.vault().chunk());}
    public static boolean authorize(ServerPlayer p,BlockPos pos){
        var l=p.level();if(!isNaturalVault(l,pos))return true; // Existing isolated/synthetic technical tests unchanged.
        if(isPlannedVault(l,pos)&&ProximaNarrativeData.get(l).all(p.getUUID()))return true;
        p.sendSystemMessage(Component.translatable(MSG+"need_fragments",Integer.bitCount(ProximaNarrativeData.get(l).mask(p.getUUID())),4));return false;
    }
    public static void completed(ServerPlayer p,BlockPos pos){
        var l=p.level();if(!isPlannedVault(l,pos)||!ProximaVault.opened(l,pos))return;
        var data=ProximaNarrativeData.get(l);if(data.complete(p.getUUID()))p.sendSystemMessage(Component.translatable(MSG+"eventide_ready"));
    }
}

