package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.*;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class CelestialDiscoveryScreen extends AbstractContainerScreen<CelestialDiscoveryMenu> {
    private static final int W=404,H=294,TEXT=0xffe6eef6,CYAN=0xff57dce9,MUTED=0xff90a9c2,AMBER=0xffffb848,GREEN=0xff80dfac;
    private static final List<String> ROUTES=List.of("moon","mars","europa","titan","triton","proxima_b");
    private final List<Button> rows=new ArrayList<>();
    private Button destinations,catalog,record,radio,deep,export,upgrade;
    private boolean catalogView;
    private int selected=index("moon");
    public CelestialDiscoveryScreen(CelestialDiscoveryMenu menu,Inventory inv,Component title){super(menu,inv,title,W,H);}
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event){event.register(Machines.CELESTIAL_DISCOVERY_MENU.get(),CelestialDiscoveryScreen::new);}
    private static int index(String id){for(int i=0;i<CelestialDiscoveryMenu.BODIES.size();i++)if(CelestialDiscoveryMenu.BODIES.get(i).id().equals(id))return i;return 0;}
    private static Component label(String key,Object... args){return Component.translatable("screen.astral_industries.celestial_discovery."+key,args);}
    private Button button(int x,int y,int w,int h,Component title,Runnable action,int color){return addRenderableWidget(new ConsoleButton(leftPos+x,topPos+y,w,h,title,b->action.run(),color));}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init(); rows.clear();
        destinations=button(10,29,50,16,label("routes"),()->{catalogView=false;if(!ROUTES.contains(body().id()))selected=index("moon");refresh();},CYAN);
        catalog=button(62,29,51,16,label("catalog"),()->{catalogView=true;refresh();},CYAN);
        for(int i=0;i<CelestialDiscoveryMenu.BODIES.size();i++){int slot=i;rows.add(button(10,49,103,14,Component.empty(),()->{selected=slot;refresh();},CYAN));}
        record=button(124,180,69,17,label("record_short"),()->send(CelestialDiscoveryMenu.RECORD_BASE+selected),CYAN);
        export=button(196,180,69,17,label("export_short"),()->send(CelestialDiscoveryMenu.EXPORT_BASE+selected),AMBER);
        radio=button(124,219,69,19,label("radio_short"),()->send(CelestialDiscoveryMenu.UNLOCK_BASE),CYAN);
        deep=button(196,219,69,19,label("deep_short"),()->send(CelestialDiscoveryMenu.UNLOCK_BASE+1),CYAN);
        upgrade=button(277,219,115,19,label("upgrade"),()->send(CelestialDiscoveryMenu.UPGRADE),AMBER);
        refresh();
    }
    private CelestialBody body(){return CelestialDiscoveryMenu.BODIES.get(selected);}
    private int route(){return ObservatoryProgression.routeTier(body().id());}
    private void refresh(){
        if(record==null)return;
        int tier=menu.observatoryTier(), r=route();
        destinations.active=catalogView;catalog.active=!catalogView;
        for(int i=0;i<rows.size();i++){
            var b=CelestialDiscoveryMenu.BODIES.get(i);var row=rows.get(i);int idx=ROUTES.indexOf(b.id());
            boolean visible=catalogView||idx>=0;
            row.visible=visible;row.active=visible&&i!=selected;
            row.setY(topPos+49+(catalogView?i*14:idx*24));
            String marker=menu.discovered(i)?" +":tier>0&&ObservatoryProgression.routeTier(b.id())>tier?" -":"";
            row.setMessage(Component.translatable(b.nameKey()).append(marker));
        }
        boolean permitted=body().type()!=CelestialBody.Type.BLACK_HOLE&&(tier==0||r<=tier);
        record.active=!menu.discovered(selected)&&permitted&&(tier==0||menu.storedEnergy()>=menu.scanCost());
        export.visible=tier>0;
        export.active=export.visible&&r>0&&r<=tier&&menu.prerequisiteVisited(r)&&menu.storedEnergy()>=menu.scanCost()*r;
        upgrade.visible=tier>0&&tier<6;upgrade.active=upgrade.visible&&menu.canUpgrade();
        if(upgrade.visible)upgrade.setMessage(label("upgrade_to",tier+1));
        radio.setMessage(label(menu.hasUnlock(0)?"radio_done":"radio_short"));deep.setMessage(label(menu.hasUnlock(1)?"deep_done":"deep_short"));
        radio.active=!menu.hasUnlock(0)&&menu.stellarData()>=CelestialDiscoveryMenu.RADIO_ARRAY_COST;
        deep.active=!menu.hasUnlock(1)&&menu.stellarData()>=CelestialDiscoveryMenu.DEEP_FIELD_COST;
    }
    @Override protected void containerTick(){super.containerTick();refresh();}
    private void rect(GuiGraphicsExtractor g,int x,int y,int x2,int y2,int color){g.fill(leftPos+x,topPos+y,leftPos+x2,topPos+y2,color);}
    private void panel(GuiGraphicsExtractor g,int x,int y,int x2,int y2){rect(g,x,y,x2,y2,0xff526677);rect(g,x+1,y+1,x2-1,y2-1,0xff151f2e);}
    private void texture(GuiGraphicsExtractor g,String name,int x,int y,int w,int h,int tw,int th){g.blit(RenderPipelines.GUI_TEXTURED,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/gui/navigation/"+name+".png"),leftPos+x,topPos+y,0,0,w,h,tw,th,tw,th);}
    @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float partial){
        rect(g,0,0,W,H,0xff7d8590);rect(g,1,1,W-1,H-1,0xff111924);
        rect(g,5,5,W-5,24,0xff2b3042);rect(g,5,5,9,24,CYAN);
        panel(g,5,26,118,241);panel(g,120,26,269,174);panel(g,271,26,399,174);
        texture(g,"starfield",121,27,147,145,512,224);
        String id=body().id();boolean locked=menu.observatoryTier()>0&&route()>menu.observatoryTier()&&!menu.discovered(selected);
        if(id.equals("black_hole")){rect(g,160,73,229,130,0xff202336);rect(g,173,85,216,117,0xff04060b);}
        else {String img=id.equals("proxima_centauri")?"sun":id;texture(g,img+(locked?"_locked":""),151,58,86,86,64,64);}
        panel(g,120,176,269,200);panel(g,120,202,269,241);panel(g,271,176,399,241);panel(g,5,243,399,267);panel(g,5,269,399,289);
        int tier=menu.observatoryTier();
        if(tier>0){
            rect(g,278,125,392,135,0xff344454);rect(g,279,126,391,134,0xff101720);
            int power=Math.clamp(menu.storedEnergy(),0,48000);rect(g,279,126,279+112*power/48000,134,CYAN);
            if(tier<6){g.fakeItem(ObservatoryProgression.upgradeMaterial(tier+1).getDefaultInstance(),leftPos+278,topPos+190);g.fakeItem(AstralContent.ADVANCED_CIRCUIT.get().getDefaultInstance(),leftPos+337,topPos+190);}
        }
        for(int i=1;i<=6;i++){int x=10+(i-1)*64;rect(g,x,247,x+60,263,i==tier?CYAN:i<tier?0xff405d65:0xff344252);rect(g,x+1,248,x+59,262,i==tier?0xff174a56:0xff16212c);}
        super.extractContents(g,mx,my,partial);
    }
    private void fit(GuiGraphicsExtractor g,Component c,int x,int y,int w,int color){
        String value=c.getString();if(font.width(value)>w)value=font.plainSubstrByWidth(value,Math.max(1,w-font.width("...")))+"...";
        g.text(font,Component.literal(value),x,y,color,false);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        int tier=menu.observatoryTier(),r=route();
        fit(g,tier==0?title:label(menu.orbitalMode()?"orbital_title":"radio_title",tier),13,10,249,TEXT);
        fit(g,label("stellar_data",menu.stellarData()),272,10,120,AMBER);
        fit(g,Component.translatable(body().nameKey()),126,32,137,TEXT);
        fit(g,label(menu.discovered(selected)?"registered":tier>0&&r>tier?"locked":"not_registered"),126,155,137,menu.discovered(selected)?GREEN:AMBER);
        fit(g,label("body_data"),278,33,114,CYAN);
        fit(g,label("type",label("type_"+body().type().name().toLowerCase(Locale.ROOT))),278,47,114,TEXT);
        if(body().parentId()!=null)fit(g,label("parent",Component.translatable(CelestialCatalog.DEFAULT.body(body().parentId()).nameKey())),278,60,114,TEXT);
        if(minecraft!=null&&minecraft.level!=null){
            String observer=CelestialCatalog.observerBody(FlightSite.at(minecraft.level));
            long epoch=minecraft.level.getGameTime();
            double elevation=observer==null||observer.equals(body().id())?0:CelestialCatalog.DEFAULT.skyElevation(observer,body().id(),epoch,minecraft.level.getOverworldClockTime());
            double angular=observer==null||observer.equals(body().id())?0:Math.toDegrees(CelestialCatalog.DEFAULT.angularRadius(observer,body().id(),epoch));
            fit(g,label("elevation",String.format(Locale.ROOT,"%.1f",Math.toDegrees(Math.asin(Math.clamp(elevation,-1,1))))),278,73,114,elevation>.02?CYAN:AMBER);
            fit(g,label("angular_short",String.format(Locale.ROOT,"%.2f",angular)),278,86,114,TEXT);
        }
        fit(g,r>0?label("tier",r):label("no_destination"),278,99,114,TEXT);
        if(tier>0){
            fit(g,label("energy_short",menu.storedEnergy(),48000),278,113,114,CYAN);
            fit(g,label("scan_cost",menu.scanCost()),278,140,114,MUTED);
            if(r>0)fit(g,label("route_cost",menu.scanCost()*r),278,153,114,menu.storedEnergy()>=menu.scanCost()*r?GREEN:AMBER);
        }
        fit(g,label("research_section"),126,207,137,CYAN);
        if(tier>0&&tier<6){
            fit(g,label("upgrade_requirements",tier+1),278,180,114,CYAN);
            fit(g,Component.literal("x2"),297,195,27,TEXT);fit(g,Component.literal("x1"),356,195,25,TEXT);
            fit(g,label(menu.prerequisiteVisited(tier+1)?"visit_ready":"visit_needed"),278,208,114,menu.prerequisiteVisited(tier+1)?GREEN:AMBER);
        }else if(tier==6)fit(g,label("max_tier"),278,184,114,GREEN);
        else fit(g,label("telescope_mode"),278,184,114,MUTED);
        for(int i=1;i<=6;i++)fit(g,Component.literal("MK "+i),27+(i-1)*64,251,35,i<=tier?CYAN:MUTED);
        if(tier>0&&menu.eventKind()>0){var event=AstronomicalEvents.Kind.values()[menu.eventKind()];fit(g,Component.translatable(menu.eventActive()?"screen.astral_industries.events.active":"screen.astral_industries.events.forecast",Component.translatable("screen.astral_industries.events."+event.name().toLowerCase(Locale.ROOT)),menu.eventMinutes()),12,275,380,menu.eventActive()?AMBER:CYAN);}
    }
}