package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.CargoLaunchMenu;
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
public final class CargoLaunchScreen extends AbstractContainerScreen<CargoLaunchMenu>{
 private static final int W=404,H=268,FRAME=0xff53687c,INK=0xff121b29,PANEL=0xff1c2738,TEXT=0xffe6eef6,CYAN=0xff57dce9,AMBER=0xffffb848,GREEN=0xff80dfac,MUTED=0xff90a9c2;
 private Button launch,abort,target,auto,loadStock,unloadStock,delay,schedule;private int delaySeconds=30;
 public CargoLaunchScreen(CargoLaunchMenu menu,Inventory inv,Component title){super(menu,inv,title,W,H);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(Machines.CARGO_LAUNCH_MENU.get(),CargoLaunchScreen::new);}
 private static Component label(String k,Object... a){return Component.translatable("screen.astral_industries.cargo_"+k,a);}
 private Button btn(int x,int y,int w,int h,Component c,int id,int color){return addRenderableWidget(new ConsoleButton(leftPos+x,topPos+y,w,h,c,b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);},color));}
 @Override protected void init(){super.init();
  target=btn(318,33,73,17,label("next_route"),CargoLaunchMenu.SELECT_TARGET,CYAN);target.setTooltip(Tooltip.create(label("target_next")));
  auto=btn(10,145,104,19,label("auto_route_off"),CargoLaunchMenu.AUTO_ROUTE,CYAN);auto.setTooltip(Tooltip.create(label("auto_route_tip")));
  loadStock=btn(118,145,76,19,label("stock_load"),CargoLaunchMenu.LOAD_STOCK,CYAN);loadStock.setTooltip(Tooltip.create(label("stock_load_tip")));
  unloadStock=btn(198,145,76,19,label("stock_unload"),CargoLaunchMenu.CLEAR_STOCK,CYAN);unloadStock.setTooltip(Tooltip.create(label("stock_unload_tip")));
  launch=btn(278,145,55,19,label("launch"),CargoLaunchMenu.LAUNCH,AMBER);abort=btn(337,145,57,19,label("abort"),CargoLaunchMenu.ABORT,0xffe67f83);
  delay=addRenderableWidget(new ConsoleButton(leftPos+216,topPos+7,62,15,label("schedule_delay",delaySeconds),b->{delaySeconds=delaySeconds==30?60:delaySeconds==60?120:30;updateButtons();},CYAN));
  schedule=addRenderableWidget(new ConsoleButton(leftPos+282,topPos+7,113,15,label("schedule"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.scheduleState()>=2?CargoLaunchMenu.CANCEL_SCHEDULE:delaySeconds==30?CargoLaunchMenu.SCHEDULE_30:delaySeconds==60?CargoLaunchMenu.SCHEDULE_60:CargoLaunchMenu.SCHEDULE_120);},GREEN));updateButtons();}
 @Override protected void containerTick(){super.containerTick();updateButtons();}
 private void updateButtons(){if(launch==null)return;launch.active=menu.status()==Status.READY&&!menu.scheduleHere();abort.active=menu.status()==Status.COUNTDOWN;
  target.visible=menu.target()!=null||menu.sector()>0;boolean parked=switch(menu.status()){case COUNTDOWN,ASCENT,RETURNING,NO_ROCKET->false;default->true;};target.active=parked&&!menu.scheduleHere();
  auto.setMessage(label(menu.autoRoute()?"auto_route_on":"auto_route_off"));auto.active=menu.status()!=Status.NO_ROCKET&&!menu.scheduleHere();loadStock.active=parked&&!menu.scheduleHere();unloadStock.active=parked&&!menu.scheduleHere()&&menu.stockCount()>0;
  if(schedule!=null){int state=menu.scheduleState();delay.visible=state==1;delay.active=state==1;delay.setMessage(label("schedule_delay",delaySeconds));
   schedule.visible=state>0;schedule.active=state>=2?!menu.scheduledAscent():menu.status()==Status.READY&&!menu.autoRoute()&&menu.scheduleReason()==0;
   schedule.setMessage(label(state>=2?"schedule_cancel":"schedule"));
   schedule.setTooltip(Tooltip.create(label(state>=2?(state==3?"schedule_elsewhere":menu.scheduleSeconds()>0?"schedule_waiting":"schedule_reason_"+menu.scheduleReason()):"schedule_hint",menu.scheduleSeconds())));
  }}
 private Component route(){return menu.sector()>0?label(menu.route()==Route.BLACK_HOLE?"black_hole_sector":"dyson_sector",menu.sector()):menu.target()!=null?label(switch(menu.route()){case MOON_ORBIT->"target_orbit";case PLANETARY_STATION->"target_station";default->"target_surface";},menu.target().label()):menu.route()==null?label("route_empty"):label("route_"+menu.route().name().toLowerCase(Locale.ROOT));}
 private String destination(){if(menu.target()!=null)return menu.target().getSerializedName();if(menu.route()==null)return null;return switch(menu.route()){case BLACK_HOLE->"black_hole";case DYSON,SOLAR_ORBIT->"sun";case MOON_ORBIT,MOON_SURFACE->"moon";default->"earth";};}
 private void rect(GuiGraphicsExtractor g,int x,int y,int r,int b,int c){g.fill(leftPos+x,topPos+y,leftPos+r,topPos+b,c);}
 private void panel(GuiGraphicsExtractor g,int x,int y,int r,int b){rect(g,x,y,r,b,FRAME);rect(g,x+1,y+1,r-1,b-1,PANEL);}
 private void texture(GuiGraphicsExtractor g,String id,int x,int y,int w,int h,int tw,int th){g.blit(RenderPipelines.GUI_TEXTURED,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/gui/navigation/"+id+".png"),leftPos+x,topPos+y,0,0,w,h,tw,th,tw,th);}
 private void fit(GuiGraphicsExtractor g,Component c,int x,int y,int w,int color){String v=c.getString();if(font.width(v)>w)v=font.plainSubstrByWidth(v,w-font.width("..."))+"...";g.text(font,v,x,y,color,false);}
 private net.minecraft.world.item.Item stock(int i){int id=menu.stockItemId(i);return id<=0?net.minecraft.world.item.Items.AIR:net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(id-1);}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float partial){
  rect(g,0,0,W,H,FRAME);rect(g,1,1,W-1,H-1,INK);panel(g,5,5,399,24);rect(g,6,6,10,23,AMBER);panel(g,5,26,180,140);panel(g,182,26,399,140);
  texture(g,"starfield",6,27,173,87,512,224);String dest=destination();if(dest!=null&&!"black_hole".equals(dest))texture(g,dest,59,40,68,68,64,64);
  if(dest!=null){for(int j=0;j<140;j++){double t=j*Math.PI/90;int x=93+(int)Math.round(77*Math.cos(t)),y=74+(int)Math.round(29*Math.sin(t));rect(g,x,y,x+1,y+1,0xff617ca1);}}
  if("black_hole".equals(dest))HorizonGlyph.draw(g,leftPos+93,topPos+73);
  panel(g,5,142,399,167);panel(g,5,169,399,263);
  rect(g,188,88,393,89,FRAME);
  // Native slot grid: positions are defined by CargoLaunchMenu; this draws only their backgrounds.
  for(var slot:menu.slots){rect(g,slot.x-1,slot.y-1,slot.x+17,slot.y+17,FRAME);rect(g,slot.x,slot.y,slot.x+16,slot.y+16,0xff101925);}
  for(int i=0;i<3;i++){int x=190+i*67;panel(g,x,104,x+64,135);var item=stock(i);if(item!=net.minecraft.world.item.Items.AIR)g.fakeItem(item.getDefaultInstance(),leftPos+x+24,topPos+106);}
  super.extractContents(g,mx,my,partial);}
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  fit(g,title,14,10,menu.scheduleState()>0?198:290,TEXT);fit(g,label("route"),190,33,122,CYAN);fit(g,route(),190,46,121,TEXT);fit(g,label("payload"),332,57,36,CYAN);
  fit(g,label(menu.cryogenic()?"cryo_fuel":"fuel",menu.fuel(),menu.cost()),190,60,140,menu.cost()>0&&menu.fuel()>=menu.cost()?GREEN:AMBER);
  fit(g,menu.baseCost()>menu.cost()?label("aris_discount",menu.baseCost(),menu.cost(),menu.batch()):menu.batch()==0&&menu.lastBase()>menu.lastCost()?label("aris_last",menu.lastBase(),menu.lastCost()):label("batch_count",menu.batch()),190,74,140,menu.baseCost()>menu.cost()||menu.batch()==0&&menu.lastBase()>menu.lastCost()?GREEN:MUTED);
  fit(g,label("stock_count",menu.stockCount()),190,93,186,CYAN);
  for(int i=0;i<3;i++){var item=stock(i);if(item!=net.minecraft.world.item.Items.AIR)fit(g,item.getDefaultInstance().getHoverName(),192+i*67,124,60,TEXT);}
  fit(g,route(),11,31,163,TEXT);
  String key=menu.route()==Route.BLACK_HOLE&&menu.status()==Status.COLLECTORS_REQUIRED?"status_ring_collector_required":"status_"+menu.status().name().toLowerCase(Locale.ROOT);
  Component statusLabel=menu.scheduleHere()&&menu.status()!=Status.COUNTDOWN&&menu.status()!=Status.ASCENT?(menu.scheduleSeconds()>0?label("schedule_waiting",menu.scheduleSeconds()):label("schedule_reason_"+menu.scheduleReason())):label(key,menu.seconds());int y=118;for(var line:font.split(statusLabel,161)){if(y>129)break;g.text(font,line,12,y,menu.status()==Status.READY?GREEN:AMBER,false);y+=10;}
  fit(g,playerInventoryTitle,122,174,160,TEXT);
 }
}