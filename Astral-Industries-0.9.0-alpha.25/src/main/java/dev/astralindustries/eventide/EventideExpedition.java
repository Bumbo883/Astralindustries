package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.proxima.ProximaNarrativeData;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideExpedition {
    private static final String MSG="message.astral_industries.eventide_";
    private static boolean authorized(ServerPlayer p,ServerLevel l){return FlightSite.at(l)==FlightSite.EVENTIDE&&ProximaNarrativeData.get(l).eventideReady(p.getUUID());}
    public static boolean recover(ServerPlayer p,ServerLevel l,BlockPos pos,int i){
        if(i<0||i>=5||!authorized(p,l)||!pos.equals(EventideFacilityPlan.terminal(l,i))||!l.getBlockState(pos).is(EventideContent.TERMINAL.get())||p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36){p.sendOverlayMessage(Component.translatable(MSG+"invalid_terminal"));return false;}
        var d=EventideExpeditionData.get(l);var id=p.getUUID();
        if(i==0&&!d.researchPowered(id)){d.restoreResearch(id);p.sendSystemMessage(Component.translatable(MSG+"research_reboot"));return false;}
        if(i==0&&p.isShiftKeyDown()&&d.complete(id)&&dev.astralindustries.aris.ArisRegistry.get(l).record(id)!=null){
            var u=dev.astralindustries.aris.ArisRegistry.get(l).record(id);if(u.tier()!=1||d.neuralUsed(id)){p.sendOverlayMessage(Component.translatable(MSG+"neural_used"));return false;}
            if(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->d.validNeural(id,s))){p.sendOverlayMessage(Component.translatable(MSG+"neural_carrying"));return false;}
            int serial=d.nextNeural(id);var fragment=EventideContent.neuralFragment(id,serial);if(p.getInventory().getFreeSlot()<0||!p.getInventory().add(fragment)){p.sendOverlayMessage(Component.translatable(MSG+"inventory_full"));return false;}
            d.recordNeural(id,serial);p.sendSystemMessage(Component.translatable(MSG+"neural_recovered"));return true;
        }
        if(i==4&&p.isShiftKeyDown()&&d.complete(id)&&dev.astralindustries.aris.ArisRegistry.get(l).record(id)!=null){
            var u=dev.astralindustries.aris.ArisRegistry.get(l).record(id);
            if(u.dead()||u.tier()!=2||!d.neuralUsed(id)||d.navigationUsed(id)){p.sendOverlayMessage(Component.translatable(MSG+"navigation_ineligible"));return false;}
            if(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->d.validNavigation(id,s))){p.sendOverlayMessage(Component.translatable(MSG+"navigation_carrying"));return false;}
            int serial=d.nextNavigation(id);var fragment=EventideContent.navigationFragment(id,serial);
            if(p.getInventory().getFreeSlot()<0||!p.getInventory().add(fragment)){p.sendOverlayMessage(Component.translatable(MSG+"inventory_full"));return false;}
            d.recordNavigation(id,serial);p.sendSystemMessage(Component.translatable(MSG+"navigation_recovered"));return true;
        }
        if(i==1&&p.isShiftKeyDown()&&d.complete(id)&&dev.astralindustries.aris.ArisRegistry.get(l).record(id)!=null){
            var u=dev.astralindustries.aris.ArisRegistry.get(l).record(id);
            if(u.dead()||u.tier()!=3||!d.navigationUsed(id)||d.industrialUsed(id)){p.sendOverlayMessage(Component.translatable(MSG+"industrial_ineligible"));return false;}
            if(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->d.validIndustrial(id,s))){p.sendOverlayMessage(Component.translatable(MSG+"industrial_carrying"));return false;}
            int serial=d.nextIndustrial(id);var fragment=EventideContent.industrialFragment(id,serial);
            if(p.getInventory().getFreeSlot()<0||!p.getInventory().add(fragment)){p.sendOverlayMessage(Component.translatable(MSG+"inventory_full"));return false;}
            d.recordIndustrial(id,serial);p.sendSystemMessage(Component.translatable(MSG+"industrial_recovered"));return true;
        }
        if(i==2&&p.isShiftKeyDown()&&d.complete(id)&&dev.astralindustries.aris.ArisRegistry.get(l).record(id)!=null){
            var u=dev.astralindustries.aris.ArisRegistry.get(l).record(id);
            if(u.dead()||u.tier()!=4||!d.industrialUsed(id)||d.energyUsed(id)){p.sendOverlayMessage(Component.translatable(MSG+"energy_ineligible"));return false;}
            if(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->d.validEnergy(id,s))){p.sendOverlayMessage(Component.translatable(MSG+"energy_carrying"));return false;}
            int serial=d.nextEnergy(id);var fragment=EventideContent.energyFragment(id,serial);
            if(p.getInventory().getFreeSlot()<0||!p.getInventory().add(fragment)){p.sendOverlayMessage(Component.translatable(MSG+"inventory_full"));return false;}
            d.recordEnergy(id,serial);p.sendSystemMessage(Component.translatable(MSG+"energy_recovered"));return true;
        }
        boolean previous=d.serial(id,i)>0;
        if(previous&&!p.isShiftKeyDown()){p.sendSystemMessage(Component.translatable(MSG+"already_recovered"));guide(p);return false;}
        if(previous&&p.getInventory().getNonEquipmentItems().stream().anyMatch(s->d.valid(id,i,s))){p.sendOverlayMessage(Component.translatable(MSG+"already_carrying"));return false;}
        int next=d.nextSerial(id,i);var piece=EventideContent.issued(id,i,next);
        if(p.getInventory().getFreeSlot()<0||!p.getInventory().add(piece)){p.sendOverlayMessage(Component.translatable(MSG+"inventory_full"));return false;}
        d.record(id,i,next);
        p.sendSystemMessage(Component.translatable(MSG+(previous?"reissued":"recovered"),Component.translatable(EventideContent.part(i).getDescriptionId())));
        p.sendSystemMessage(Component.translatable(MSG+"record_"+i));guide(p);return true;
    }
    public static void guide(ServerPlayer p){
        var l=p.level();if(!authorized(p,l)){p.sendOverlayMessage(Component.translatable(MSG+"not_authorized"));return;}
        var d=EventideExpeditionData.get(l);var id=p.getUUID();p.sendSystemMessage(Component.translatable(MSG+"progress",d.count(id),5));
        var sites=EventideFacilityPlan.sites(l);if(sites.size()!=5){p.sendSystemMessage(Component.translatable(MSG+"signal_unavailable"));return;}
        if(d.complete(id))p.sendSystemMessage(Component.translatable(MSG+"all_parts"));
        int next=-1;double best=Double.MAX_VALUE;
        for(int i=0;i<5;i++){
            if(d.serial(id,i)>0)continue;
            var q=sites.get(i);double dist=Math.hypot(q.getX()+.5-p.getX(),q.getZ()+.5-p.getZ());
            if(dist<best){best=dist;next=i;}
        }
        // Display all unclaimed signals; closest is clearly indicated, and no chunk lookup occurs.
        for(int i=0;i<5;i++){
            if(d.serial(id,i)>0&&!p.isShiftKeyDown())continue;
            var q=sites.get(i);double dx=q.getX()+.5-p.getX(),dz=q.getZ()+.5-p.getZ();
            int bearing=Math.floorMod((int)Math.round(Math.atan2(dx,-dz)/(Math.PI/4)),8);
            p.sendSystemMessage(Component.translatable(MSG+(i==next?"nearest":"signal"),Component.translatable(MSG+"site_"+i),Math.round(Math.hypot(dx,dz)),Component.translatable(MSG+"direction_"+bearing),q.getX(),q.getZ()));
        }
    }
    @SubscribeEvent public static void arrived(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p&&FlightSite.at(p.level())==FlightSite.EVENTIDE&&authorized(p,p.level())){p.sendSystemMessage(Component.translatable(MSG+"arrival_signal"));guide(p);}}
}