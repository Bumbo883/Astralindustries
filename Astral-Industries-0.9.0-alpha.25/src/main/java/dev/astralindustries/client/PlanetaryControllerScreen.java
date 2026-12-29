package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.PlanetaryControllerMenu;
import dev.astralindustries.orbit.DysonArray;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.orbit.PlanetaryMissionData.PlanetState;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class PlanetaryControllerScreen extends AbstractContainerScreen<PlanetaryControllerMenu>{
    private static final int W=404,H=252,INK=0xff101a29,PANEL=0xff142637,BORDER=0xff3e6275;
    private static final int TEXT=0xffe4eef4,CYAN=0xff62dce8,AMBER=0xffffbc57,GREEN=0xff87e6ab,MUTED=0xff90a4bd;
    private enum View {MISSIONS,EXPEDITIONS,DYSON}
    private final EnumMap<FlightSite,Button> sites=new EnumMap<>(FlightSite.class);
    private Button missions,expeditions,claim,nextRelay;
    private final Button[] calibrationButtons=new Button[DysonArray.SECTORS];
    private View view;
    private int age;

    public PlanetaryControllerScreen(PlanetaryControllerMenu menu,Inventory inv,Component title){
        super(menu,inv,title,W,H);view=menu.dysonOnly()?View.DYSON:View.MISSIONS;
    }
    @SubscribeEvent public static void register(RegisterMenuScreensEvent e){
        e.register(Machines.PLANETARY_CONTROLLER_MENU.get(),PlanetaryControllerScreen::new);
        e.register(Machines.DYSON_CONTROLLER_MENU.get(),PlanetaryControllerScreen::new);
    }
    private Button button(int x,int y,int w,int h,Component label,Runnable r,int c){
        return addRenderableWidget(new ConsoleButton(leftPos+x,topPos+y,w,h,label,b->r.run(),c));
    }
    private void action(int id){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();sites.clear();
        if(menu.dysonOnly()){
            for(int sector=0;sector<DysonArray.SECTORS;sector++){
                int i=sector;
                calibrationButtons[i]=button(338,62+i*21,55,17,label("scientific_calibrate"),()->action(PlanetaryControllerMenu.CALIBRATE_DYSON+i),AMBER);
            }
        }else{
            int col=0;
            for(FlightSite site:FlightSite.values()){
                if(site.surface()!=null)continue;
                int i=site.ordinal();
                Button b=button(8+col++*43,28,42,18,site==FlightSite.STATION?label("scientific_orbit"):site==FlightSite.PROXIMA_B?label("scientific_proxima"):site.label(),()->action(PlanetaryControllerMenu.SELECT_SITE+i),CYAN);
                b.setTooltip(Tooltip.create(site.label()));sites.put(site,b);
            }
            missions=button(8,49,87,17,label("planetary_missions_tab"),()->{view=View.MISSIONS;updateButtons();},CYAN);
            expeditions=button(98,49,101,17,label("planetary_expeditions_tab"),()->{view=View.EXPEDITIONS;if(menu.site()!=FlightSite.MOON&&menu.site()!=FlightSite.MARS)action(PlanetaryControllerMenu.SELECT_SITE+FlightSite.MOON.ordinal());updateButtons();},CYAN);
            nextRelay=button(178,215,104,18,label("planetary_next_relay"),()->action(PlanetaryControllerMenu.NEXT_RELAY),AMBER);
            claim=button(285,215,111,18,label("planetary_claim"),()->action(PlanetaryControllerMenu.CLAIM),CYAN);
        }
        updateButtons();
    }
    @Override protected void containerTick(){super.containerTick();age=(age+1)%24000;updateButtons();}
    private void updateButtons(){
        if(menu.dysonOnly()){
            for(int i=0;i<DysonArray.SECTORS;i++){
                Button b=calibrationButtons[i];if(b==null)continue;int st=menu.dysonCalibrationState(i);
                b.active=st==1&&menu.canCalibrateDyson();
                b.setMessage(label(st==3?"scientific_done":st==2?"scientific_busy":"scientific_calibrate"));
                b.setTooltip(Tooltip.create(label("dyson_calibration_state_"+st)));
            }return;
        }
        if(missions==null)return;
        boolean m=view==View.MISSIONS;
        sites.forEach((site,b)->{b.visible=m||site==FlightSite.MOON||site==FlightSite.MARS;b.active=site!=menu.site();});
        missions.active=!m;expeditions.active=m;
        nextRelay.visible=m&&menu.surfaceRovers()>0&&menu.site()!=FlightSite.PROXIMA_B&&menu.site()!=FlightSite.EVENTIDE;
        nextRelay.active=nextRelay.visible&&menu.missionStatus()!=MissionStatus.ROVER_READY;
        claim.visible=m;
        var st=menu.missionStatus();
        claim.active=menu.canClaimMissions()&&(st==MissionStatus.SATELLITE_READY||st==MissionStatus.ROVER_READY||st==MissionStatus.DRONE_READY);
    }
    @Override public void extractContents(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        int accent=menu.dysonOnly()?AMBER:CYAN;
        rect(g,0,0,W,H,0xff8998a3);rect(g,1,1,W-1,H-1,INK);
        rect(g,4,4,W-4,25,0xff243448);rect(g,5,23,W-5,25,accent);rect(g,6,5,9,23,accent);
        if(menu.dysonOnly()){drawDyson(g);}
        else{
            for(var entry:sites.entrySet())if(entry.getKey()==menu.site()&&entry.getValue().visible){
                Button btn=entry.getValue();rect(g,btn.getX()-leftPos,46,btn.getX()-leftPos+btn.getWidth(),48,CYAN);
            }
            if(view==View.MISSIONS){drawMission(g);}
            else{
                panel(g,8,70,396,206);for(int i=0;i<6;i++)panel(g,12,91+i*17,392,106+i*17);
                panel(g,8,210,396,247);
            }
        }
        super.extractContents(g,mouseX,mouseY,partial);
    }
    private void panel(GuiGraphicsExtractor g,int x,int y,int r,int b){rect(g,x,y,r,b,BORDER);rect(g,x+1,y+1,r-1,b-1,PANEL);}
    private void texture(GuiGraphicsExtractor g,String name,int x,int y,int w,int h,int tw,int th){
        var id=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/gui/"+name+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,leftPos+x,topPos+y,0,0,w,h,tw,th,tw,th);
    }
    private void rect(GuiGraphicsExtractor g,int x,int y,int r,int b,int rgb){g.fill(leftPos+x,topPos+y,leftPos+r,topPos+b,rgb);}
    private void drawMission(GuiGraphicsExtractor g){
        panel(g,8,70,238,207);texture(g,"navigation/starfield",9,96,228,109,512,224);
        rect(g,9,71,237,96,0xff172d40);
        panel(g,241,70,396,133);panel(g,241,136,396,207);panel(g,8,210,396,247);
        SurveyTarget target=SurveyTarget.at(menu.site());
        if(target!=null){
            int n=menu.mappedSectors();
            for(int i=0;i<12;i++){int x=12+i*18;rect(g,x,88,x+15,92,i<n?CYAN:0xff30485d);}
            for(int i=0;i<3;i++){
                if(target==SurveyTarget.EVENTIDE&&i==1)continue;if(i<menu.discoveryTier())g.fakeItem(target.resource(i+1).getDefaultInstance(),leftPos+246,topPos+149+i*18);
                rect(g,244,167+i*18,393,168+i*18,0xff294354);
            }
        }
        int cx=123,cy=152;
        // Real 12-sector coverage, not fabricated geographic deposit coordinates.
        for(int i=0;i<180;i++){
            double a=i*Math.TAU/180;int x=cx+(int)(Math.cos(a)*87),y=cy+(int)(Math.sin(a)*42);
            int color=target!=null&&(i/15)<menu.mappedSectors()?0xff477f94:0xff243b52;
            rect(g,x,y,x+1,y+1,color);
        }
        String portrait=menu.site()==FlightSite.EARTH?"overworld":menu.site().dimension().getPath();
        texture(g,"planetary_"+portrait,cx-43,cy-43,86,86,69,69);
        if(target!=null){
            for(int i=0;i<Math.min(4,menu.activeSatellites());i++){double a=age*Math.TAU/800+i*Math.TAU/4;int x=cx+(int)(Math.cos(a)*87),y=cy+(int)(Math.sin(a)*42);rect(g,x-5,y,x+6,y+2,CYAN);rect(g,x-1,y-3,x+2,y+4,TEXT);}
            for(int i=0;i<Math.min(4,menu.surfaceRovers());i++){double a=i*Math.TAU/4+0.5;int x=cx+(int)(Math.cos(a)*24),y=cy+(int)(Math.sin(a)*18);rect(g,x-2,y-2,x+3,y+3,AMBER);rect(g,x-4,y+1,x+5,y+3,AMBER);}
        }
    }
    private void drawDyson(GuiGraphicsExtractor g){
        panel(g,8,32,225,204);texture(g,"navigation/starfield",9,33,215,170,512,224);
        panel(g,228,32,396,204);panel(g,8,207,396,247);
        int cx=116,cy=115;
        texture(g,"navigation/sun",cx-25,cy-25,50,50,64,64);
        for(int i=0;i<6;i++){
            int st=menu.dysonCalibrationState(i);
            int color=st==3?0xff75d9b3:st==2?0xffffd77d:st==1?AMBER:0xff3b4b5b;
            for(int j=4;j<56;j+=2){
                double a=(i*60+j)*Math.PI/180-Math.PI/2;
                for(int r=37;r<=67;r+=5){
                    int x=cx+(int)(Math.cos(a)*r),y=cy+(int)(Math.sin(a)*r*.86);
                    rect(g,x,y,x+2,y+2,color);
                }
            }
            for(int j=4;j<56;j+=1){
                double a=(i*60+j)*Math.PI/180-Math.PI/2;
                int x=cx+(int)(Math.cos(a)*67),y=cy+(int)(Math.sin(a)*67*.86);
                rect(g,x,y,x+2,y+2,color);
            }
            panel(g,232,60+i*21,393,80+i*21);
        }
        int complete=0;for(int i=0;i<6;i++)if(menu.dysonCalibrationState(i)==3)complete++;
        for(int i=0;i<6;i++){int x=16+i*33;rect(g,x,190,x+28,195,i<complete?GREEN:0xff4b5260);}
        int rate=Math.max(0,menu.solarRate());rect(g,164,227,299,238,0xff273749);rect(g,165,228,165+Math.min(133,rate*133/1000),237,AMBER);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        fit(g,title,13,10,266,TEXT);
        if(menu.dysonOnly()){dysonLabels(g);return;}
        if(view==View.EXPEDITIONS){expeditionLabels(g);return;}
        missionLabels(g);
    }
    private void missionLabels(GuiGraphicsExtractor g){
        SurveyTarget target=SurveyTarget.at(menu.site());
        fit(g,menu.site().label(),13,76,100,CYAN);
        if(target!=null){
            fit(g,label("scientific_coverage",menu.mappedSectors(),12,menu.mappedPercent()),112,77,119,TEXT);
            fit(g,label("scientific_recon"),246,74,140,CYAN);
            fit(g,label("scientific_satellites",menu.activeSatellites(),menu.sensorTier()),246,87,145,TEXT);
            fit(g,label("planetary_surface_rovers",menu.surfaceRovers()),246,99,145,TEXT);
            fit(g,label("planetary_drone_runs",menu.droneRuns()),246,111,145,TEXT);
            fit(g,label("scientific_reserves"),246,139,144,CYAN);
            for(int i=0;i<3;i++){
                int y=154+i*18;if(target==SurveyTarget.EVENTIDE&&i==1){fit(g,label("eventide_campaign",menu.eventideCampaign()+1),246,y,145,CYAN);continue;}
                Component name=i<menu.discoveryTier()?target.resource(i+1).getDefaultInstance().getHoverName():label("scientific_locked");
                fit(g,name,265,y,86,i<menu.discoveryTier()?TEXT:MUTED);
                fit(g,Component.literal(Integer.toString(menu.mineralReserve(i+1))),354,y,36,i<menu.discoveryTier()?AMBER:MUTED);
            }
            var status=menu.missionStatus();
            fit(g,label("mission_"+status.name().toLowerCase(Locale.ROOT)),12,214,162,status==MissionStatus.IDLE?GREEN:CYAN);
            Component detail=menu.remainingSeconds()>0?label("planetary_timer",menu.remainingSeconds()):
                menu.surfaceRovers()>0?(target.hasSurfaceRelay()?label("planetary_rover_waypoint",menu.roverX(),menu.roverZ()):label("planetary_remote_only")):
                label("planetary_coverage",PlanetState.coverageRemaining(menu.mappedSectors(),PlanetState.ROVER_COVERAGE),PlanetState.coverageRemaining(menu.mappedSectors(),PlanetState.DRONE_COVERAGE));
            if(target==SurveyTarget.EVENTIDE)detail=!menu.eventideUnlocked()?label("eventide_locked"):menu.eventideResurvey()?label("eventide_resurvey",menu.eventideCost()):detail;fit(g,detail,12,225,162,MUTED);
        }else{
            fit(g,label(menu.site()==FlightSite.EARTH?"planetary_earth_summary":"planetary_station_summary"),246,74,145,CYAN);
            fit(g,label("scientific_satellites",menu.communicationSatellites()+menu.surveySatellites(),0),246,91,145,TEXT);
            fit(g,label(menu.hasStationWing()?"station_wing_installed":"station_wing_missing"),246,110,145,TEXT);
            fit(g,label("scientific_orbital_assets"),246,139,145,CYAN);
            fit(g,label("orbital_assets",menu.communicationSatellites(),menu.surveySatellites(),menu.solarCollectors()),246,154,145,TEXT);
            fit(g,label("orbital_power",menu.solarRate()),246,170,145,AMBER);
            if(menu.shipment()!=null)fit(g,label(menu.shipmentSeconds()>0?"orbital_in_transit":"orbital_ready",label("orbital_payload_"+menu.shipment().getSerializedName()),menu.shipmentSeconds()),12,214,162,TEXT);
        }
        fit(g,label("orbital_assets",menu.communicationSatellites(),menu.surveySatellites(),menu.solarCollectors()),12,238,235,MUTED);
        fit(g,label("orbital_power",menu.solarRate()),250,238,142,CYAN);
    }
    private void dysonLabels(GuiGraphicsExtractor g){
        fit(g,label("scientific_dyson_subtitle"),13,38,200,AMBER);
        int complete=0,parts=0;
        for(int i=0;i<6;i++){
            int y=62+i*21,st=menu.dysonCalibrationState(i);
            if(st==3)complete++;
            parts+=menu.dysonCollectors(i)+menu.dysonSegments(i);
            fit(g,label("scientific_sector",i+1),235,y,42,TEXT);
            fit(g,Component.literal("C "+menu.dysonCollectors(i)+"/2 S "+menu.dysonSegments(i)+"/2"),278,y,57,st==3?GREEN:TEXT);
            fit(g,st==2?Component.literal(menu.dysonSeconds(i)+" s"):label("scientific_state_"+st),235,y+8,100,st==3?GREEN:AMBER);
        }
        fit(g,label("scientific_sectors",complete,6),16,177,124,complete==6?GREEN:AMBER);
        fit(g,label("scientific_parts",parts,24),146,177,71,TEXT);
        fit(g,label("scientific_calibration_cost",DysonArray.CALIBRATION_FE,DysonArray.CALIBRATION_TICKS/20),233,36,158,AMBER);
        fit(g,label(complete==6?"scientific_calibration_complete":menu.canCalibrateDyson()?"dyson_calibration_ready":"dyson_calibration_hint"),233,48,158,complete==6?GREEN:MUTED);
        fit(g,label("dyson_generation",menu.solarRate()),13,214,148,AMBER);
        fit(g,label("dyson_remaining",menu.dysonRemainingParts(),menu.dysonRemainingFuel()),13,230,148,TEXT);
        int cap=menu.receiverCapacity();
        fit(g,cap<0?label("dyson_receiver_unloaded"):label("dyson_receiver",cap),166,214,131,TEXT);
        fit(g,cap>=0?label("scientific_available",Math.min(cap,menu.solarRate())):label("dyson_calibration_hint"),302,221,89,TEXT);
    }
    private void expeditionLabels(GuiGraphicsExtractor g){
        boolean mars=menu.site()==FlightSite.MARS;
        fit(g,label(mars?"mars_expeditions_progress":"planetary_expeditions_progress",mars?Integer.bitCount(menu.marsExpeditions()&dev.astralindustries.mars.MarsJourney.ALL):menu.lunarObjectivesDone()),14,76,376,CYAN);
        for(int i=0;i<(mars?5:6);i++){
            int bit=mars?dev.astralindustries.mars.MarsJourney.orderBit(i):i;
            boolean done=mars?(menu.marsExpeditions()&(1<<bit))!=0:menu.lunarObjectiveDone(i);
            fit(g,label((mars?"mars_expedition_":"planetary_objective_t")+(bit+1)),17,94+i*17,257,done?GREEN:TEXT);
            fit(g,label(done?"planetary_objective_done":"planetary_objective_open"),287,94+i*17,100,done?GREEN:AMBER);
        }
        fit(g,label("scientific_expeditions_hint"),13,218,370,MUTED);
    }
    private void fit(GuiGraphicsExtractor g,Component c,int x,int y,int width,int color){
        float scale=Math.min(1f,(float)width/Math.max(1,font.width(c)));g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale);g.text(font,c,0,0,color,false);g.pose().popMatrix();
    }
    private static Component label(String key,Object... args){return Component.translatable("screen.astral_industries."+key,args);}
}
