package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MachineEntity.Kind;
import dev.astralindustries.industrial.MachineMenu;
import dev.astralindustries.registry.Machines;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu>{
 private static final int W=248,H=244;
 private static final int DARK=0xff0c1219,INK=0xff151e27,RECESS=0xff101820,PANEL=0xff202d37,LINE=0xff445661,STEEL=0xff71858d,CERAMIC=0xffded6c4,BEIGE=0xff9f998b,TEXT=0xffeaf2f5,MUTED=0xffa6bbc5,CYAN=0xff54d6e8,AMBER=0xfff3ba58,VIOLET=0xffb77cf6,RED=0xffdc795c,COPPER=0xffba8050,GREEN=0xff67d2aa,BLACK=0xff070c13;
 private final int accent;
 private final boolean dyson;private net.minecraft.client.gui.components.Button industrial,priority;
 public MachineScreen(MachineMenu menu,Inventory inv,Component title){super(menu,inv,title,W,H);inventoryLabelX=MachineMenu.PLAYER_INVENTORY_X-1;inventoryLabelY=149;
  dyson=menu.kind()==Kind.ORBITAL_RECEIVER&&title.equals(Machines.DYSON_RECEIVER.get().getName());
  accent=switch(menu.kind()){case DARK_ENERGY_RECEIVER,DARK_ENERGY_BATTERY->VIOLET;case GENERATOR,PRESS,ALLOY_SMELTER,AEROSPACE_FORGE,OIL_PUMP,OIL_REFINERY->AMBER;default->dyson?AMBER:CYAN;};
 }
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(Machines.MENU.get(),MachineScreen::new);}
 @Override protected void init(){super.init();industrial=addRenderableWidget(net.minecraft.client.gui.components.Button.builder(label("aris_pause"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,MachineMenu.INDUSTRIAL_TOGGLE);}).bounds(leftPos+159,topPos+3,86,15).build());priority=addRenderableWidget(net.minecraft.client.gui.components.Button.builder(label("aris_priority_normal"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,MachineMenu.ENERGY_TOGGLE);}).bounds(leftPos+204,topPos+3,41,15).build());updateIndustrial();}
 @Override protected void containerTick(){super.containerTick();updateIndustrial();}
 private void updateIndustrial(){if(industrial==null)return;int state=menu.industrialControl();industrial.visible=state>0;industrial.active=state>0&&state!=4;int e=menu.energyControl();priority.visible=e>0;priority.active=e>0&&e!=3;priority.setMessage(label(e==2||e==4?"aris_priority_high":"aris_priority_normal"));priority.setTooltip(net.minecraft.client.gui.components.Tooltip.create(label(e==4?"aris_priority_manual":e==3?"aris_industry_unavailable":"aris_priority_tip")));industrial.setWidth(e>0?43:86);industrial.setMessage(label(e>0?(state==3?"aris_manual_short":state==2?"aris_resume_short":"aris_pause_short"):state==3?"aris_resume_manual":state==2?"aris_resume":"aris_pause"));industrial.setTooltip(net.minecraft.client.gui.components.Tooltip.create(label(state==4?"aris_industry_unavailable":state==3?"aris_manual_resume":"aris_industry_cost")));}
 private void box(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){if(w>0&&h>0)g.fill(x,y,x+w,y+h,color);}
 private void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int rim,int color){box(g,x,y,w,h,rim);box(g,x+1,y+1,w-2,h-2,color);}
 private void bevel(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){box(g,x,y,w,h,c);box(g,x,y,w,1,CERAMIC);box(g,x,y+h-1,w,1,BLACK);box(g,x,y,1,h,STEEL);box(g,x+w-1,y,1,h,BLACK);}
 private void bolt(GuiGraphicsExtractor g,int x,int y){box(g,x,y,3,3,DARK);box(g,x,y,2,1,STEEL);}
 private void line(GuiGraphicsExtractor g,int x,int y,int x2,int y2,int c,int thick){
  // One opaque rectangle has the same pixel coverage as overlapping stamps.
  if((c>>>24)==255){
   if(y==y2){box(g,Math.min(x,x2)-thick/2,y-thick/2,Math.abs(x2-x)+thick,thick,c);return;}
   if(x==x2){box(g,x-thick/2,Math.min(y,y2)-thick/2,thick,Math.abs(y2-y)+thick,c);return;}
  }
  int dx=Math.abs(x2-x),sx=x<x2?1:-1,dy=-Math.abs(y2-y),sy=y<y2?1:-1,err=dx+dy;while(true){box(g,x-thick/2,y-thick/2,thick,thick,c);if(x==x2&&y==y2)break;int e=2*err;if(e>=dy){err+=dy;x+=sx;}if(e<=dx){err+=dx;y+=sy;}}}
 private void disc(GuiGraphicsExtractor g,int x,int y,int r,int c){for(int yy=-r;yy<=r;yy++){int dx=(int)Math.sqrt(r*r-yy*yy);box(g,x-dx,y+yy,2*dx+1,1,c);}}
 private void ring(GuiGraphicsExtractor g,int x,int y,int r,int t,int c,int inner){disc(g,x,y,r,c);disc(g,x,y,Math.max(0,r-t),inner);}
 private void pipe(GuiGraphicsExtractor g,int x,int y,int x2,int y2,int color,boolean flow){line(g,x,y,x2,y2,LINE,7);line(g,x,y,x2,y2,BLACK,4);if(flow){line(g,x,y,x2,y2,color,2);}}
 private void arrow(GuiGraphicsExtractor g,int x,int y,int x2,int c){pipe(g,x,y,x2,y,c,false);line(g,x,y,x2-3,y,c,1);line(g,x2-4,y-4,x2,y,c,2);line(g,x2-4,y+4,x2,y,c,2);}
 private int pct(){return Mth.clamp(menu.progressPercent(),0,100);}
 private boolean moving(){return menu.displayState()==1;}
 private int stateColor(){return switch(menu.displayState()){case 1->accent;case 2,4,5->AMBER;case 3->GREEN;default->MUTED;};}
 private int chamberColor(){return moving()?accent:menu.displayState()==2?0xff704b2f:menu.displayState()==3?GREEN:LINE;}
 private int fluidColor(int type){return switch(type){case 1->0xffa77a41;case 2->0xffdfac55;case 3->0xffffd34d;case 4->CYAN;case 5->0xff8dc9f4;case 6->0xffc4acd8;default->LINE;};}
 private void tank(GuiGraphicsExtractor g,int x,int y,int w,int h,int volume,int cap,int color){
  bevel(g,x+3,y,w-6,5,STEEL);bevel(g,x+4,y+h-5,w-8,5,STEEL);
  frame(g,x,y+4,w,h-8,STEEL,BLACK);int fill=(h-12)*Mth.clamp(volume,0,Math.max(1,cap))/Math.max(1,cap);
  if(fill>0){box(g,x+3,y+h-6-fill,w-6,fill,color);box(g,x+3,y+h-6-fill,w-6,1,TEXT);}
  for(int i=1;i<=4;i++)box(g,x+w-7,y+6+i*(h-12)/5,5,1,STEEL);
  box(g,x+3,y+8,1,h-16,LINE);box(g,x+w-2,y+5,1,h-10,CERAMIC);
 }
 private void meter(GuiGraphicsExtractor g,int x,int y,int width,int value,int max,int c){frame(g,x,y,width,6,LINE,BLACK);int n=(int)((long)(width-2)*Mth.clamp(value,0,Math.max(1,max))/Math.max(1,max));box(g,x+1,y+1,n,4,c);}
 private void coil(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){frame(g,x,y,w,h,STEEL,BLACK);for(int i=2;i<h-2;i+=4){box(g,x+2,y+i,w-4,2,c);box(g,x+3,y+i,w-6,1,STEEL);}}
 private void crystal(GuiGraphicsExtractor g,int x,int y,int r,int c){line(g,x,y-r,x+r,y,c,2);line(g,x+r,y,x,y+r,c,2);line(g,x,y+r,x-r,y,c,2);line(g,x-r,y,x,y-r,c,2);line(g,x,y-r,x,y+r,STEEL,1);line(g,x-r,y,x+r,y,c,1);for(int k=-r+2;k<r-1;k++){int h=r-Math.abs(k);box(g,x+k,y-h+2,1,Math.max(0,2*h-3),c);}}
 private void shell(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){bevel(g,x,y,w,h,c);frame(g,x+4,y+4,w-8,h-8,LINE,RECESS);bolt(g,x+1,y+1);bolt(g,x+w-4,y+1);bolt(g,x+1,y+h-4);bolt(g,x+w-4,y+h-4);}
 @Override public void extractContents(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
  g.pose().pushMatrix();g.pose().translate(leftPos,topPos);
  frame(g,0,0,W,H,STEEL,INK);box(g,2,2,W-4,17,CERAMIC);box(g,2,19,W-4,2,accent);box(g,3,23,W-6,107,RECESS);
  for(int x=8;x<W-8;x+=12)box(g,x,26,1,101,0xff15212b);
  for(int y=26;y<128;y+=12)box(g,8,y,W-16,1,0xff15212b);
  schematic(g);
  frame(g,8,132,W-16,17,LINE,PANEL);
  frame(g,8,151,W-16,90,LINE,PANEL);box(g,9,152,W-18,1,accent);
  int output=menu.processesRecipes()?menu.inputSlotCount():-1;
  for(int i=0;i<menu.slots.size();i++){Slot s=menu.slots.get(i);frame(g,s.x-2,s.y-2,20,20,i==output?accent:LINE,BLACK);box(g,s.x,s.y+15,16,1,STEEL);}
  g.pose().popMatrix();super.extractContents(g,mouseX,mouseY,partial);
 }
 private void schematic(GuiGraphicsExtractor g){
  int p=pct(),c=chamberColor();boolean run=moving();
  switch(menu.kind()){
   case GENERATOR->{
    shell(g,73,28,93,90,CERAMIC);bevel(g,86,33,60,13,STEEL);box(g,95,39,42,1,COPPER);
    frame(g,84,50,70,49,STEEL,BLACK);for(int x=88;x<152;x+=8){box(g,x,92,4,5,STEEL);}
    if(run){for(int i=0;i<8;i++){int h=8+Math.floorMod(menu.work()/3+i*7,19);box(g,91+i*7,91-h,5,h,0xffa34120);box(g,92+i*7,91-h/2,3,h/2,AMBER);}box(g,85,50,68,2,AMBER);}
    pipe(g,46,66,73,66,COPPER,run);pipe(g,166,75,205,75,CYAN,run);ring(g,193,75,8,2,run?CYAN:LINE,DARK);line(g,188,75,198,75,run?CYAN:STEEL,1);
    for(int i=0;i<6;i++)box(g,177+i*9,91,6,4,run?AMBER:LINE);
   }
   case PRESS->{
    shell(g,71,34,105,81,CERAMIC);bevel(g,85,38,77,12,STEEL);bevel(g,87,98,73,10,COPPER);
    int down=(int)(27*(1-Math.abs(2*p/100f-1)));if(menu.displayState()==0||menu.displayState()==3)down=0;
    bevel(g,119,49,10,11+down,STEEL);bevel(g,96,60+down,56,7,c);box(g,103,94,42,3,p>50?CYAN:COPPER);
    arrow(g,45,74,72,c);arrow(g,176,74,203,c);
    for(int i=0;i<4;i++)box(g,77,45+i*15,3,9,LINE);
   }
   case AEROSPACE_FORGE,ALLOY_SMELTER->{
    boolean smelt=menu.kind()==Kind.ALLOY_SMELTER;
    pipe(g,45,51,75,51,COPPER,run);pipe(g,45,88,75,88,COPPER,run);
    if(smelt){for(int x:new int[]{76,129}){shell(g,x,34,44,67,CERAMIC);coil(g,x+8,44,28,38,c);box(g,x+7,87,29,4,run?AMBER:LINE);}pipe(g,120,67,129,67,c,run);}
    else{shell(g,75,29,101,78,CERAMIC);frame(g,83,39,85,53,STEEL,BLACK);for(int i=0;i<7;i++)box(g,89+i*11,86-(run?17+i%3*5:3),7,run?17+i%3*5:3,c);bevel(g,96,70,58,8,STEEL);box(g,99,67,52,3,run?AMBER:LINE);}
    arrow(g,174,74,203,c);
    if(smelt){meter(g,77,107,45,menu.fluidInput(),menu.fluidCapacity(),fluidColor(menu.fluidInputType()));meter(g,128,107,45,menu.fluidOutput(),menu.fluidCapacity(),fluidColor(menu.fluidOutputType()));}
   }
   case OIL_PUMP->{
    bevel(g,68,99,107,7,STEEL);bevel(g,103,48,8,51,CERAMIC);ring(g,106,48,8,3,STEEL,BLACK);
    double theta=2*Math.PI*p/100.0;int ly=48+(int)(13*Math.sin(theta)),ry=48-(int)(13*Math.sin(theta));
    line(g,72,ly,145,ry,STEEL,7);line(g,72,ly,145,ry,CERAMIC,2);line(g,72,ly,72,95,COPPER,2);
    ring(g,151,84,13,3,STEEL,BLACK);int cx=151+(int)(8*Math.cos(theta)),cy=84+(int)(8*Math.sin(theta));line(g,151,84,cx,cy,c,3);line(g,cx,cy,142,ry,COPPER,3);
    pipe(g,44,74,65,74,COPPER,run);pipe(g,175,74,203,74,COPPER,run);
    meter(g,70,114,103,menu.fluidOutput(),menu.fluidCapacity(),fluidColor(menu.fluidOutputType()));
   }
   case OIL_REFINERY->{
    tank(g,59,43,34,64,menu.fluidInput(),menu.fluidCapacity(),fluidColor(menu.fluidInputType()));
    tank(g,155,43,34,64,menu.fluidOutput(),menu.fluidCapacity(),fluidColor(menu.fluidOutputType()));
    pipe(g,93,70,115,70,fluidColor(menu.fluidInputType()),run);pipe(g,133,70,155,70,fluidColor(menu.fluidOutputType()),run);
    shell(g,112,42,24,57,STEEL);coil(g,118,50,12,40,c);ring(g,124,70,8,2,c,BLACK);
    arrow(g,43,51,58,c);arrow(g,189,51,203,c);
   }
   case OXYGENATOR->{
    tank(g,77,34,30,70,menu.displayState()==3?100:p,100,CYAN);
    tank(g,141,34,30,70,menu.displayState()==3?100:p,100,CYAN);
    pipe(g,107,49,141,49,CYAN,run);pipe(g,107,85,141,85,CYAN,run);ring(g,124,67,13,3,STEEL,BLACK);
    for(int i=0;i<5;i++){int h=run?Math.floorMod(p+i*13,31):i*5;disc(g,120+i%3*4,82-h,2,run?CYAN:LINE);}
    arrow(g,45,74,76,c);arrow(g,171,74,203,c);
   }
   case PRESSURE_CONTROLLER->{
    int s=menu.displayState(),col=s==3?GREEN:s==1?AMBER:LINE;frame(g,23,38,116,68,STEEL,BLACK);
    frame(g,34,48,94,48,col,RECESS);box(g,39,53,84,38,s==3?0xff153b43:0xff20252e);
    for(int i=0;i<6;i++){box(g,44+i*13,56,1,32,LINE);}
    if(s==1){box(g,33,68,4,12,BLACK);arrow(g,34,74,12,AMBER);box(g,24,69,2,4,RED);}
    ring(g,180,69,29,4,col,BLACK);ring(g,180,69,22,1,LINE,RECESS);
    line(g,180,69,s==3?196:166,s==3?51:83,col,3);disc(g,180,69,4,STEEL);
    for(int i=0;i<5;i++)box(g,155+i*10,103,6,4,s==3?GREEN:LINE);
   }
   case BATTERY,DARK_ENERGY_BATTERY->{
    boolean dark=menu.kind()==Kind.DARK_ENERGY_BATTERY;int cap=Math.max(1,menu.capacity()),n=(int)(10L*menu.energy()/cap);
    shell(g,25,37,198,69,dark?STEEL:CERAMIC);box(g,224,55,7,32,dark?VIOLET:COPPER);box(g,18,55,7,32,STEEL);
    for(int i=0;i<10;i++){int x=34+i*18;frame(g,x,48,15,45,LINE,BLACK);int v=Mth.clamp((int)(1000L*menu.energy()/cap)-i*100,0,100);int hh=41*v/100;box(g,x+2,91-hh,11,hh,dark?VIOLET:CYAN);if(i<n)box(g,x+2,50,11,1,TEXT);}
    for(int i=0;i<10;i++)box(g,34+i*18,98,15,2,i<n?accent:LINE);
   }
   case ORBITAL_RECEIVER->{
    int col=run?accent:LINE;ring(g,79,66,33,4,dyson?STEEL:COPPER,BLACK);ring(g,79,66,25,2,col,RECESS);
    if(dyson){for(int i=0;i<4;i++){double a=i*Math.PI/2;int x=79+(int)(28*Math.cos(a)),y=66+(int)(28*Math.sin(a));frame(g,x-5,y-5,10,10,STEEL,run?AMBER:INK);}}
    for(int i=0;i<4;i++){double a=i*Math.PI/2+Math.PI/4;line(g,79,66,79+(int)(24*Math.cos(a)),66+(int)(24*Math.sin(a)),STEEL,2);}
    disc(g,79,66,7,col);pipe(g,112,66,149,66,col,run);shell(g,149,47,72,38,STEEL);
    for(int i=0;i<8;i++){int v=(int)(8L*menu.energy()/Math.max(1,menu.capacity()));box(g,155+i*7,55,5,22,i<v?accent:LINE);}
   }
   case ORBITAL_REFINER->{
    shell(g,70,32,105,77,CERAMIC);ring(g,123,70,30,4,STEEL,BLACK);ring(g,123,70,24,2,c,RECESS);
    crystal(g,123,70,10+p/10,run?CYAN:menu.displayState()==3?GREEN:LINE);arrow(g,45,74,70,c);arrow(g,175,74,203,c);
   }
   case ANTIMATTER_SYNTHESIZER->{
    shell(g,69,33,107,73,STEEL);ring(g,123,69,33,4,COPPER,BLACK);ring(g,123,69,26,3,run?CYAN:LINE,RECESS);
    for(int i=0;i<4;i++){double a=i*Math.PI/2;int x=123+(int)(29*Math.cos(a)),y=69+(int)(29*Math.sin(a));coil(g,x-5,y-6,10,12,c);}
    disc(g,123,69,6+p/12,run?CYAN:LINE);disc(g,123,69,3,run?TEXT:BLACK);pipe(g,45,51,69,51,COPPER,run);pipe(g,45,88,69,88,STEEL,run);arrow(g,176,74,203,c);
   }
   case DARK_ENERGY_RECEIVER->{
    shell(g,71,33,106,73,STEEL);ring(g,124,69,34,4,STEEL,BLACK);ring(g,124,69,26,2,run?VIOLET:LINE,BLACK);
    int lit=Mth.clamp(menu.darkEnergyPairs(),0,50);
    for(int i=0;i<16;i++){double a=i*Math.PI/8;int x=124+(int)(30*Math.cos(a)),y=69+(int)(30*Math.sin(a));box(g,x-2,y-2,4,4,run&&i*50/16<lit?VIOLET:LINE);}
    ring(g,124,69,13+p/12,2,run?VIOLET:LINE,BLACK);pipe(g,45,74,70,74,VIOLET,run);arrow(g,177,74,203,c);
   }
  }
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mouseX,int mouseY){
  if(menu.industrialControl()>0||menu.energyControl()>0)centered(g,title,80,6,150,INK);else centered(g,title,W/2,6,225,INK);
  box(g,inventoryLabelX-2,151,font.width(playerInventoryTitle)+4,8,PANEL);g.text(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY+2,MUTED,false);
  int capacity=Math.max(1,menu.capacity()),energy=menu.energy();
  centered(g,label("energy",energy,capacity),W/2,134,220,TEXT);
  meter(g,12,142,W-24,energy,capacity,CYAN);
  switch(menu.kind()){
   case GENERATOR->{centered(g,label("fuel"),37,78,60,MUTED);centered(g,label(moving()?"ui_generating":"ui_idle"),204,35,63,stateColor());centered(g,label("burn",menu.work()),123,119,220,TEXT);}
   case BATTERY,DARK_ENERGY_BATTERY->{centered(g,Component.literal((int)(100L*energy/capacity)+"%"),124,24,190,accent);centered(g,label("ui_storage"),124,114,212,TEXT);}
   case PRESSURE_CONTROLLER->{int s=menu.displayState();String k=switch(s){case 3->"habitat_pressurized";case 2->"ui_pressure_no_power";case 1->"ui_pressure_leak";default->"habitat_leaking";};centered(g,label(k),124,118,220,s==3?GREEN:s==1?AMBER:MUTED);centered(g,label("ui_pressure"),81,27,110,MUTED);centered(g,label("ui_seal"),180,29,75,MUTED);}
   case ORBITAL_RECEIVER->{centered(g,label(dyson?"ui_dyson_array":"ui_orbit_array"),79,26,125,MUTED);centered(g,Component.literal((int)(100L*energy/capacity)+"%"),185,35,70,accent);centered(g,label(moving()?"ui_collecting":energy>=capacity?"ui_full":"ui_idle"),185,94,110,stateColor());}
   default->processLabels(g);
  }
 }
 private void processLabels(GuiGraphicsExtractor g){
  int n=menu.inputSlotCount();
  for(int i=0;i<n;i++){Slot s=menu.getSlot(i);String k=menu.kind()==Kind.ANTIMATTER_SYNTHESIZER?(i==0?"synthesis_crystal":"synthesis_capsule"):i==0?"input":"additive";centered(g,label(k),s.x+8,s.y+19,55,MUTED);}
  Slot out=menu.getSlot(n);centered(g,label("output"),out.x+8,out.y+19,57,MUTED);
  String status=switch(menu.displayState()){case 1->"ui_running";case 2->menu.energy()==0?"ui_no_power":"ui_paused";case 3->"ui_ready";case 4->"ui_link_required";default->"ui_idle";};
  if(menu.displayState()==5)status="aris_industry_paused";if(menu.kind()==Kind.OIL_REFINERY){
   centered(g,label(status),124,25,180,stateColor());centered(g,label("ui_in_short",menu.fluidInput(),menu.fluidCapacity()),76,109,100,fluidColor(menu.fluidInputType()));
   centered(g,label("ui_out_short",menu.fluidOutput(),menu.fluidCapacity()),172,109,100,fluidColor(menu.fluidOutputType()));
  }else if(menu.kind()==Kind.OIL_PUMP){
   centered(g,label(status),60,25,90,stateColor());centered(g,label("ui_fluid_out",menu.fluidOutput(),menu.fluidCapacity()),124,106,150,TEXT);
  }else if(menu.kind()==Kind.ALLOY_SMELTER){
   centered(g,label("ui_in_short",menu.fluidInput(),menu.fluidCapacity()),75,116,116,TEXT);centered(g,label("ui_out_short",menu.fluidOutput(),menu.fluidCapacity()),173,116,116,TEXT);
  }else if(menu.kind()==Kind.ANTIMATTER_SYNTHESIZER){
   centered(g,linkLabel("synthesis_",menu.synthesisLink()),124,108,220,stateColor());centered(g,label("synthesis_rate",menu.synthesisRate()),124,23,180,MUTED);
  }else if(menu.kind()==Kind.DARK_ENERGY_RECEIVER){
   centered(g,linkLabel("dark_energy_",menu.darkEnergyLink()),124,108,220,stateColor());centered(g,label("dark_energy_rate",menu.darkEnergyWorkRate()),124,23,195,MUTED);
  }else if(menu.kind()==Kind.ORBITAL_REFINER&&menu.displayState()==4){
   centered(g,label("refiner_station_only"),124,108,220,AMBER);
  }else centered(g,label(status),124,menu.kind()==Kind.PRESS?24:108,210,stateColor());
  if(menu.kind()==Kind.ALLOY_SMELTER){centered(g,label(status),55,24,85,stateColor());centered(g,label("progress",pct()),172,24,125,TEXT);}else if(menu.kind()==Kind.OIL_PUMP){centered(g,label("progress",pct()),181,25,100,TEXT);frame(g,13,127,222,4,LINE,BLACK);box(g,14,128,220*pct()/100,2,stateColor());}
  else {
   centered(g,label("progress",pct()),124,118,220,TEXT);
   frame(g,13,127,222,4,LINE,BLACK);box(g,14,128,220*pct()/100,2,stateColor());
  }
 }
 private void centered(GuiGraphicsExtractor g,Component t,int x,int y,int w,int c){int n=font.width(t);if(n<=w){g.text(font,t,x-n/2,y,c,false);return;}float s=w/(float)n;g.pose().pushMatrix();g.pose().translate(x-w/2f,y+(1-s)*font.lineHeight/2);g.pose().scale(s);g.text(font,t,0,0,c,false);g.pose().popMatrix();}
 private static Component linkLabel(String prefix,Enum<?> link){return label(prefix+link.name().toLowerCase(Locale.ROOT));}
 private static Component label(String k,Object... a){return Component.translatable("screen.astral_industries."+k,a);}
}



