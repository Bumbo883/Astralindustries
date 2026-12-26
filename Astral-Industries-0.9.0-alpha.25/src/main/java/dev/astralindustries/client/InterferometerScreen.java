package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.InterferometerMenu;
import dev.astralindustries.registry.Machines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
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
public final class InterferometerScreen extends AbstractContainerScreen<InterferometerMenu>{
 private static final int W=404,H=268,FRAME=0xff59446e,INK=0xff14111d,PANEL=0xff251c33,TEXT=0xfff2e9f7,MUTED=0xffbdb1ca,CYAN=0xff6ce6e5,AMBER=0xffffbb6f,VIOLET=0xffb985ff,GREEN=0xff82dfae;
 private static final Identifier STARS=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/gui/navigation/starfield.png");
 private final Button[] orbits=new Button[BlackHoleArray.ORBITS];private Button commission;private int selectedOrbit;
 public InterferometerScreen(InterferometerMenu menu,Inventory inv,Component title){super(menu,inv,title,W,H);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(Machines.HORIZON_INTERFEROMETER_MENU.get(),InterferometerScreen::new);}
 @Override protected void init(){super.init();
  commission=addRenderableWidget(new ConsoleButton(leftPos+225,topPos+218,166,20,text("black_hole_commission"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,InterferometerMenu.COMMISSION+selectedOrbit);},AMBER));
  for(int i=0;i<orbits.length;i++){int orbit=i;orbits[i]=addRenderableWidget(new ConsoleButton(leftPos+278,topPos+49+i*20,112,17,text("horizon_orbit",i+1),b->{selectedOrbit=orbit;updateButtons();},VIOLET));}
  updateButtons();}
 @Override protected void containerTick(){super.containerTick();updateButtons();}
 private void updateButtons(){if(commission==null)return;commission.visible=!menu.orbitCommissioned(selectedOrbit);commission.active=commission.visible&&menu.stabilizers(selectedOrbit)>=BlackHoleArray.requiredPairs(selectedOrbit);
  for(int i=0;i<orbits.length;i++){orbits[i].active=i!=selectedOrbit;orbits[i].setMessage(text("horizon_orbit",i+1).append(menu.orbitCommissioned(i)?" +":""));}}
 private void rect(GuiGraphicsExtractor g,int x,int y,int r,int b,int color){g.fill(leftPos+x,topPos+y,leftPos+r,topPos+b,color);}
 private void panel(GuiGraphicsExtractor g,int x,int y,int r,int b){rect(g,x,y,r,b,FRAME);rect(g,x+1,y+1,r-1,b-1,PANEL);}
 private void fit(GuiGraphicsExtractor g,Component c,int x,int y,int max,int color){String s=c.getString();if(font.width(s)>max)s=font.plainSubstrByWidth(s,max-font.width("..."))+"...";g.text(font,s,x,y,color,false);}
 private void bar(GuiGraphicsExtractor g,int x,int y,int w,int v,int max,int color){rect(g,x,y,x+w,y+7,FRAME);rect(g,x+1,y+1,x+w-1,y+6,INK);if(v>0)rect(g,x+1,y+1,x+1+(w-2)*Math.min(v,max)/max,y+6,color);}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float partial){
  rect(g,0,0,W,H,FRAME);rect(g,1,1,W-1,H-1,INK);panel(g,5,5,399,24);rect(g,6,6,10,23,VIOLET);
  panel(g,5,26,399,44);panel(g,5,46,271,156);panel(g,273,46,399,156);
  g.blit(RenderPipelines.GUI_TEXTURED,STARS,leftPos+6,topPos+47,0,0,264,108,512,224,512,224);
  
  for(int i=0;i<5;i++){int rx=52+i*18,ry=20+i*7;int color=i==selectedOrbit?VIOLET:menu.orbitCommissioned(i)?CYAN:0xff5b4478;
   for(int j=0;j<360;j++){double theta=j*Math.PI/180;int xx=138+(int)Math.round(Math.cos(theta)*rx),yy=101+(int)Math.round(Math.sin(theta)*ry);rect(g,xx,yy,xx+(i==selectedOrbit?2:1),yy+1,color);}
   int progress=Math.min(menu.collectors(i),menu.stabilizers(i));bar(g,281,66+i*20,106,progress,BlackHoleArray.PAIRS_PER_ORBIT,menu.orbitCommissioned(i)?CYAN:AMBER);}
  HorizonGlyph.draw(g,leftPos+138,topPos+101);
  panel(g,5,159,216,245);panel(g,218,159,399,245);panel(g,5,247,399,263);
  bar(g,13,187,190,menu.collectors(selectedOrbit),BlackHoleArray.PAIRS_PER_ORBIT,CYAN);bar(g,13,209,190,menu.stabilizers(selectedOrbit),BlackHoleArray.PAIRS_PER_ORBIT,VIOLET);
  super.extractContents(g,mx,my,partial);}
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  fit(g,title,14,10,360,TEXT);
  fit(g,text("horizon_installed_pairs",menu.installedPairs(),BlackHoleArray.MAX_PAIRS),12,31,150,TEXT);fit(g,text("horizon_active_pairs",menu.activePairs()),170,31,110,CYAN);fit(g,text("horizon_work_rate",menu.workRate()),282,31,111,AMBER);
  int i=selectedOrbit;fit(g,text("horizon_orbit",i+1),13,165,180,VIOLET);
  fit(g,text("horizon_collectors").append("  "+menu.collectors(i)+"/"+BlackHoleArray.PAIRS_PER_ORBIT),13,177,190,TEXT);
  fit(g,text("horizon_stabilizers").append("  "+menu.stabilizers(i)+"/"+BlackHoleArray.PAIRS_PER_ORBIT),13,199,190,TEXT);
  fit(g,text("horizon_pending_count",menu.pendingCount(i)),13,222,190,MUTED);var pending=menu.pending(i);
  if(pending!=null)fit(g,text("black_hole_"+pending.getSerializedName()+"_pending",menu.remainingSeconds(i)),13,233,190,AMBER);
  fit(g,text("horizon_parts_short",menu.remainingCollectors(),menu.remainingStabilizers()),225,165,166,TEXT);
  fit(g,text("horizon_fuel_short",menu.remainingFuel()),225,178,166,AMBER);
  boolean ready=menu.stabilizers(i)>=BlackHoleArray.requiredPairs(i);String status=menu.orbitCommissioned(i)?"black_hole_commissioned":ready?"black_hole_ready":"black_hole_incomplete";
  fit(g,text(status,BlackHoleArray.requiredPairs(i)),225,192,166,menu.orbitCommissioned(i)?GREEN:ready?CYAN:AMBER);
  fit(g,text("horizon_cargo_hint"),12,251,381,MUTED);
 }
 private static net.minecraft.network.chat.MutableComponent text(String key,Object... args){return Component.translatable("screen.astral_industries."+key,args);}
}