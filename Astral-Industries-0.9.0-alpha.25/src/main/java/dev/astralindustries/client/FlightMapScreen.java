package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.PlanetaryMiningRules;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightMapMenu;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class FlightMapScreen extends AbstractContainerScreen<FlightMapMenu> {
    private static final int TEXT=0xffe6eef6, MUTED=0xff90a9c2, AMBER=0xffffb848, CYAN=0xff57dce9;
    private static final int PANEL_WIDTH=404, PANEL_HEIGHT=252, MAP_LEFT=131, MAP_RIGHT=397, MAP_TOP=26, MAP_BOTTOM=174;
    private static final int DETAILS_X=137, DETAILS_WIDTH=254;
    private final EnumMap<FlightSite, Button> destinations=new EnumMap<>(FlightSite.class);
    private Button launch, plan, linked, switchView;
    private boolean orbitView, initialized, planned;
    private int selected=FlightMapMenu.LINKED;

    public FlightMapScreen(FlightMapMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PANEL_WIDTH, PANEL_HEIGHT);
    }
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.FLIGHT_MAP_MENU.get(), FlightMapScreen::new);
    }
    @Override protected void init() {
        super.init();
        destinations.clear();
        for (FlightSite site:FlightSite.values()) destinations.put(site,
                addRoute(site.ordinal(), site.label(), 45));
        switchView=addRenderableWidget(new ConsoleButton(leftPos+11,topPos+158,108,16,text("switch_view"),b->{
            orbitView=!orbitView; planned=false; updateLaunch();
        }, CYAN));
        linked=addRoute(FlightMapMenu.LINKED,text("linked"),176);
        plan=addRenderableWidget(new ConsoleButton(leftPos+11,topPos+195,108,16,text("plan_route"),b->{
            planned=menu.status(selected)==FlightMapMenu.Status.READY; updateLaunch();
        },AMBER));
        launch=addRenderableWidget(new ConsoleButton(leftPos+11,topPos+214,108,20,text("launch"),b->{
            if(minecraft.gameMode!=null && planned) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,selected);
        },CYAN));
        updateLaunch();
    }
    private Button addRoute(int route,Component title,int y) {
        return addRenderableWidget(new ConsoleButton(leftPos+11,topPos+y,108,13,title,b->{
            initialized=true; selected=route; planned=false; updateLaunch();
        },CYAN));
    }
    @Override protected void containerTick() {
        super.containerTick();
        if(!initialized && menu.tier()>0){
            initialized=true;
            if(menu.status(FlightMapMenu.LINKED)!=FlightMapMenu.Status.READY){
                for(FlightSite site:FlightSite.values()) if(site!=menu.origin() && (site.surface()==null) &&
                        menu.status(site.ordinal())==FlightMapMenu.Status.READY){selected=site.ordinal();break;}
            }
        }
        updateLaunch();
    }
    private boolean offered(FlightSite site) {
        if(menu.tier()==0 || site==menu.origin() || site.minimumTier()>menu.tier())return false;
        var status=menu.status(site.ordinal());
        if(status==FlightMapMenu.Status.HERE || status==FlightMapMenu.Status.TIER || status==FlightMapMenu.Status.CONSOLE_REQUIRED)return false;
        if(menu.emergencyMode())return site==FlightSite.EARTH || site==menu.destination(FlightMapMenu.LINKED);
        if(site.surface()!=null)return orbitView && status==FlightMapMenu.Status.READY;
        if(site==FlightSite.STATION)return true;
        return !orbitView;
    }
    private void updateLaunch() {
        if(launch==null)return;
        int y=43;
        for(FlightSite site:FlightSite.values()){
            Button button=destinations.get(site);
            if(button==null)continue;
            button.visible=offered(site); button.active=button.visible;
            if(button.visible){button.setY(topPos+y);y+=14;}
        }
        if(selected<FlightMapMenu.LINKED && (menu.destination(selected)==null || !offered(menu.destination(selected)))){
            selected=FlightMapMenu.LINKED; planned=false;
            for(FlightSite site:FlightSite.values())if(offered(site)&&menu.status(site.ordinal())==FlightMapMenu.Status.READY){selected=site.ordinal();break;}
        }
        switchView.visible=!menu.emergencyMode()&&menu.tier()>1;
        linked.visible=menu.destination(FlightMapMenu.LINKED)!=null;
        boolean ready=menu.tier()>0&&menu.status(selected)==FlightMapMenu.Status.READY;
        plan.active=ready; plan.setMessage(text(planned?"route_planned":"plan_route"));
        if(!ready)planned=false;
        launch.active=ready&&planned&&menu.deckReady()&&menu.hasDepartureFuel(selected);
    }
    @Override public void extractContents(GuiGraphicsExtractor g,int mouseX,int mouseY,float partialTick){
        rect(g,0,0,PANEL_WIDTH,PANEL_HEIGHT,0xff7d8590);
        rect(g,1,1,PANEL_WIDTH-1,PANEL_HEIGHT-1,0xff151b28);
        rect(g,5,5,PANEL_WIDTH-5,24,0xff2b3042);
        rect(g,5,23,PANEL_WIDTH-5,24,0xff638f9b);
        rect(g,5,5,9,24,0xff57dce9);
        rect(g,5,26,126,248,0xff303c4c);
        rect(g,6,27,125,247,0xff171f2b);
        rect(g,MAP_LEFT,MAP_TOP,MAP_RIGHT,MAP_BOTTOM,0xff526677);
        texture(g,"starfield",MAP_LEFT+1,MAP_TOP+1,MAP_RIGHT-MAP_LEFT-2,114,512,224);
        rect(g,MAP_LEFT,177,MAP_RIGHT,247,0xff394759);
        rect(g,MAP_LEFT+1,178,MAP_RIGHT-1,246,0xff101b29);
        rect(g,133,193,395,194,0xff354958);
        rect(g,263,195,264,225,0xff354958);
        if(selected<FlightMapMenu.LINKED){
            var button=destinations.get(menu.destination(selected));if(button!=null&&button.visible)
                rect(g,7,button.getY()-topPos+1,9,button.getY()-topPos+14,CYAN);
        } else if(linked.visible)rect(g,7,177,9,190,CYAN);
        drawMap(g);
        super.extractContents(g,mouseX,mouseY,partialTick);
    }
    private void drawMap(GuiGraphicsExtractor g){
        for(int radius:new int[]{47,75,109,146,184,220})for(int i=0;i<170;i++){
            double angle=Math.TAU*i/170;int x=154+(int)(Math.cos(angle)*radius),y=91+(int)(Math.sin(angle)*radius*.49);
            if(x>132&&x<396&&y>28&&y<141)rect(g,x,y,x+1,y+1,i%4==0?0xff465c73:0xff27374c);
        }
        drawRoute(g);
        texture(g,"sun",140,77,28,28,64,64);
        mapText(g,text("sun"),154,106,AMBER);
        planetIcon(g,FlightSite.EARTH,204,96,10,0xff438bd8,0xff79c777); mapText(g,FlightSite.EARTH.label(),193,109,TEXT);
        planetIcon(g,FlightSite.MOON,223,106,5,0xffbdcddd,0xffeff1f2); mapText(g,FlightSite.MOON.label(),229,114,lit(FlightSite.MOON)?TEXT:MUTED);
        // Earth orbital station is represented as a recognizable solar-array cross.
        boolean station=lit(FlightSite.STATION);
        int sc=station?CYAN:0xff485166;
        rect(g,197,69,214,73,sc);rect(g,204,65,208,77,station?TEXT:0xff596072);
        rect(g,195,67,201,75,station?0xff286d9d:0xff222d42);rect(g,210,67,216,75,station?0xff286d9d:0xff222d42);
        mapText(g,text("earth_orbit_short"),189,48,station?TEXT:MUTED);
        planet(g,FlightSite.MARS,248,46,7,0xffb85b43,0xffe0a677);
        body(g,"jupiter",270,79,13,lit(FlightSite.EUROPA));
        planet(g,FlightSite.EUROPA,281,96,5,0xff7cbdd9,0xffe7eff3);
        body(g,"saturn",322,114,16,lit(FlightSite.TITAN));
        planet(g,FlightSite.TITAN,342,120,5,0xffd49247,0xfff3c579);
        body(g,"neptune",360,56,10,lit(FlightSite.TRITON));
        planet(g,FlightSite.TRITON,374, seventy(),5,0xffb5a0e0,0xffd8e9f0);
        if(menu.origin()!=null && menu.destination(selected)!=null && menu.status(selected)==FlightMapMenu.Status.READY) {
            rect(g,136,31,138,35,CYAN);g.text(font,text("available"),leftPos+141,topPos+29,CYAN,false);
        }
        rect(g,133,141,259,172,0xff273747);rect(g,134,142,258,171,0xff101b2a);
        planetIcon(g,FlightSite.PROXIMA_B,147,156,9,0xff9c65bd,0xffd9a1f0);
        g.text(font,FlightSite.PROXIMA_B.label(),leftPos+161,topPos+146,lit(FlightSite.PROXIMA_B)?TEXT:MUTED,false);
        g.text(font,text(lit(FlightSite.PROXIMA_B)?"available":"locked"),leftPos+161,topPos+157,lit(FlightSite.PROXIMA_B)?CYAN:MUTED,false);
        rect(g,261,141,395,172,0xff453d59);rect(g,262,142,394,171,0xff151427);
        dot(g,278,156,10,0xff382759);dot(g,278,156,7,0xff9468ce);dot(g,278,156,5,0xff080911);
        for(int i=0;i<28;i++){int x=278+(int)(Math.cos(Math.TAU*i/28)*13),y=156+(int)(Math.sin(Math.TAU*i/28)*3);rect(g,x,y,x+2,y+1,0xff9d66d0);}
        g.text(font,FlightSite.EVENTIDE.label(),leftPos+295,topPos+146,lit(FlightSite.EVENTIDE)?TEXT:MUTED,false);
        g.text(font,text(lit(FlightSite.EVENTIDE)?"available":"locked"),leftPos+295,topPos+157,lit(FlightSite.EVENTIDE)?CYAN:MUTED,false);
    }
    private int seventy(){return 71;}
    private boolean lit(FlightSite site){
        FlightMapMenu.Status status=menu.status(site.ordinal());
        return status==FlightMapMenu.Status.READY || site==menu.origin() || (site.minimumTier()<=menu.tier() && menu.known(site));
    }
    private void planet(GuiGraphicsExtractor g,FlightSite site,int x,int y,int radius,int base,int light){
        planetIcon(g,site,x,y,radius,base,light);
        mapText(g,site.label(),x,y+radius+3,lit(site)?TEXT:MUTED);
    }
    private void planetIcon(GuiGraphicsExtractor g,FlightSite site,int x,int y,int radius,int base,int light){
        boolean bright=lit(site);
        String name=site==FlightSite.EARTH?"earth":site.dimension().getPath();
        body(g,name,x,y,radius,bright);
        if(menu.destination(selected)==site){rect(g,x-radius-3,y-radius-3,x+radius+4,y-radius-2,bright?CYAN:MUTED);rect(g,x-radius-3,y+radius+2,x+radius+4,y+radius+3,bright?CYAN:MUTED);}
    }
    private void texture(GuiGraphicsExtractor g,String name,int x,int y,int w,int h,int tw,int th){
        Identifier id=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/gui/navigation/"+name+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,id,leftPos+x,topPos+y,0,0,w,h,tw,th,tw,th);
    }
    private void body(GuiGraphicsExtractor g,String name,int x,int y,int radius,boolean bright){
        texture(g,name+(bright?"":"_locked"),x-radius,y-radius,radius*2+1,radius*2+1,64,64);
    }
    private int[] point(FlightSite site){
        if(site==null)return null;
        if(site.surface()!=null)site=site.surface();
        return switch(site){
            case EARTH -> new int[]{204,96};
            case MOON -> new int[]{223,106};
            case STATION -> new int[]{206,71};
            case MARS -> new int[]{248,46};
            case EUROPA -> new int[]{281,96};
            case TITAN -> new int[]{342,120};
            case TRITON -> new int[]{374,71};
            case PROXIMA_B -> new int[]{147,156};
            default -> null;
        };
    }
    private void drawRoute(GuiGraphicsExtractor g){
        int[] a=point(menu.origin()), b=point(menu.destination(selected));
        if(a==null||b==null||b[1]>=141||a[1]>=141)return;
        if(menu.status(selected)!=FlightMapMenu.Status.READY)return;
        for(int i=0;i<=50;i++){
            if(i%5<2)continue;
            double u=i/50.0;
            int x=(int)Math.round(a[0]+(b[0]-a[0])*u);
            int y=(int)Math.round(a[1]+(b[1]-a[1])*u-12*Math.sin(Math.PI*u));
            rect(g,x,y,x+1,y+1,planned?0xff6ee8dd:0xff476c8c);
        }
    }
    private void mapText(GuiGraphicsExtractor g,Component text,int x,int y,int color){
        int width=font.width(text);int pos=Math.max(MAP_LEFT+2,Math.min(MAP_RIGHT-2-width,x-width/2));
        g.text(font,text,leftPos+pos,topPos+y,color,false);
    }
    private void dot(GuiGraphicsExtractor g,int x,int y,int radius,int color){
        for(int dy=-radius;dy<=radius;dy++){int dx=(int)Math.sqrt(radius*radius-dy*dy);rect(g,x-dx,y+dy,x+dx+1,y+dy+1,color);}
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mouseX,int mouseY){
        g.text(font,title,10,10,TEXT,false);
        if(menu.tier()==0||menu.origin()==null)return;
        detailAt(g,text("origin",menu.origin().label(),menu.tier()),11,31,108,CYAN);
        detailAt(g,text(menu.emergencyMode()?"emergency_short":"connected"),11,237,108,MUTED);
        int visibleRoutes=0;for(Button b:destinations.values())if(b.visible)visibleRoutes++;
        if(visibleRoutes<=4 && menu.destination(selected)!=null){int y=48+visibleRoutes*16;
            int cap=0;for(var profile:dev.astralindustries.rocket.RocketProfile.values())if(profile.tier()==menu.tier())cap=profile.fuelCapacity();
            detailAt(g,text("fuel_capacity",menu.fuelAvailable(selected),cap),12,y+8,106,CYAN);
            detailAt(g,text(menu.status(selected)==FlightMapMenu.Status.READY?"route_verified":"route_locked"),12,y+21,106,menu.status(selected)==FlightMapMenu.Status.READY?CYAN:AMBER);
        }
        FlightSite target=menu.destination(selected);
        if(target==null){detailAt(g,text("linked"),DETAILS_X,183,DETAILS_WIDTH,MUTED);return;}
        detailAt(g,target.label(),DETAILS_X,182,120,CYAN);
        detailAt(g,text("preflight"),270,182,120,TEXT);
        FlightMapMenu.Status status=menu.status(selected);
        boolean tierOk=menu.tier()>=Math.max(target.minimumTier(),menu.origin().minimumTier());
        int size=menu.deckSize();
        check(g,size==0?text("preflight_lander"):text("preflight_pad",size,size),137,198,123,menu.deckReady());
        check(g,text("preflight_tier",target.minimumTier(),menu.tier()),270,198,119,tierOk);
        int fuel=menu.fuelAvailable(selected);
        int required=menu.departureFuel(selected);
        boolean verified=status==FlightMapMenu.Status.READY;
        int nominal=menu.fuelCost(selected);
        int round=menu.roundTripFuel(selected);
        if(verified)check(g,text(menu.usesCryogenic(selected)?"preflight_cryo":"preflight_fuel",fuel,required),137,211,123,menu.hasDepartureFuel(selected));
        else detailAt(g,text("preflight_estimate",fuel,Math.max(nominal,round)),137,211,123,AMBER);
        check(g,text(target.isStation()?"preflight_station":target==FlightSite.EARTH?"preflight_dock":target==FlightSite.EVENTIDE?"preflight_eventide":"preflight_chart"),270,211,119,verified);
        if(!verified){
            detailAt(g,text(status.name().toLowerCase(Locale.ROOT)),137,227,254,AMBER);
        } else {
            detailAt(g,round>0?text("fuel_legs",nominal,Math.max(0,round-nominal)):text("fuel_one_way",nominal),137,226,123,TEXT);
            detailAt(g,text("transit",menu.transitSeconds(selected)),270,226,119,TEXT);
            if(dev.astralindustries.moon.MoonSurvival.requiresThermalProtection(target))
                detailAt(g,text("thermal_equipment"),137,237,254,AMBER);
            else if(dev.astralindustries.moon.MoonSurvival.requiresReinforcedPressure(target))
                detailAt(g,text("reinforced_equipment"),137,237,254,AMBER);
            else detailAt(g,text(menu.deckReady()&&menu.hasDepartureFuel(selected)?"preflight_ready":"preflight_incomplete"),137,237,254,menu.deckReady()&&menu.hasDepartureFuel(selected)?0xff83e0aa:AMBER);
        }
    }
    private void check(GuiGraphicsExtractor g,Component label,int x,int y,int width,boolean ok){
        int color=ok?0xff83e0aa:AMBER;
        g.fill(x,y+2,x+3,y+5,color);
        detailAt(g,label,x+6,y,width-6,color);
    }
    private void detailAt(GuiGraphicsExtractor g,Component line,int x,int y,int width,int color){
        float scale=Math.min(1.0F,(float)width/Math.max(1,font.width(line)));
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale);g.text(font,line,0,0,color,false);g.pose().popMatrix();
    }
    private void rect(GuiGraphicsExtractor g,int x1,int y1,int x2,int y2,int color){g.fill(leftPos+x1,topPos+y1,leftPos+x2,topPos+y2,color);}
    private static Component text(String key,Object... args){return Component.translatable("screen.astral_industries.flight_map."+key,args);}
}

