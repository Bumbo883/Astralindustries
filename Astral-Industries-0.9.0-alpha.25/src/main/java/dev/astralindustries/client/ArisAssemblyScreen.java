package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class ArisAssemblyScreen extends AbstractContainerScreen<ArisAssemblyMenu>{
 private Button start,cancel;
 private static final int CYAN=0xff62edeb,WHITE=0xfff0ebdd,AMBER=0xffffbd4f,INK=0xff101c20,PANEL=0xff26393e,LINE=0xff385a61,MUTED=0xff81989c,CERAMIC=0xffb6c7c6;
 public ArisAssemblyScreen(ArisAssemblyMenu m,Inventory i,Component t){super(m,i,t,340,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.MENU.get(),ArisAssemblyScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_assembly."+s,args);}
 @Override protected void init(){super.init();start=addRenderableWidget(Button.builder(tr("start"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+226,topPos+136,97,19).build());cancel=addRenderableWidget(Button.builder(tr("cancel"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)).bounds(leftPos+226,topPos+136,97,19).build());}
 @Override protected void containerTick(){super.containerTick();start.active=!menu.running()&&menu.status()==ArisAssemblyEntity.READY;start.visible=!menu.running();cancel.visible=menu.running();}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 private void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){r(g,x,y,w,h,c);r(g,x+1,y+1,w-2,h-2,INK);}
 private boolean fitted(int i){return menu.slots.get(i).hasItem();}
 private int fittedCount(){int n=0;for(int i=0;i<5;i++)if(fitted(i))n++;return n;}
 private int signal(int i){return fitted(i)?CYAN:LINE;}
 private void schematic(GuiGraphicsExtractor g){
   frame(g,98,29,144,84,0xff61787a);
   for(int i=105;i<240;i+=8)r(g,i,32,1,78,0xff172c31);
   for(int i=36;i<111;i+=8)r(g,101,i,138,1,0xff172c31);
   // Docking guides and signal tracks align with the five separate hardware inputs.
   for(int i=0;i<3;i++){int y=46+27*i;r(g,90,y,24,1,signal(i));r(g,112,Math.min(y,72),1,Math.abs(y-72)+1,signal(i));}
   for(int i=3;i<5;i++){int y=46+27*(i-3);r(g,226,y,22,1,signal(i));r(g,226,Math.min(y,76),1,Math.abs(y-76)+1,signal(i));}
   // Robot blueprint, matching the shipped physical MK I: visor, joints, grippers, backpack, and LED.
   int metal=fittedCount()==5?CERAMIC:0xff63888c; int light=fitted(0)?CYAN:0xff41666b;
   r(g,152,35,36,2,metal);r(g,148,37,44,22,metal);r(g,150,40,40,15,INK);r(g,145,42,4,11,metal);r(g,191,42,4,11,metal);
   r(g,155,44,6,8,light);r(g,178,44,6,8,light);r(g,167,35,6,2,signal(0));
   r(g,165,59,10,5,LINE);r(g,151,64,38,23,metal);r(g,154,67,32,15,0xff29474e);r(g,156,68,29,12,metal);
   r(g,157,70,3,8,LINE);r(g,161,70,3,8,LINE);r(g,180,70,4,3,fitted(2)?AMBER:MUTED);
   r(g,143,64,7,7,metal);r(g,190,64,7,7,metal);r(g,140,71,9,12,metal);r(g,191,71,9,12,metal);
   r(g,141,83,7,2,signal(3));r(g,192,83,7,2,signal(3));r(g,140,85,3,5,metal);r(g,147,85,3,5,metal);r(g,190,85,3,5,metal);r(g,197,85,3,5,metal);
   r(g,157,87,26,3,LINE);r(g,155,90,11,9,metal);r(g,174,90,11,9,metal);r(g,157,99,7,5,LINE);r(g,176,99,7,5,LINE);
   r(g,153,104,14,5,metal);r(g,173,104,14,5,metal);
   r(g,114,72,24,1,signal(1));r(g,202,76,24,1,signal(4));
   // Scanner traverses only while server-reported assembly is active.
   if(menu.running()){int y=36+Math.min(71,menu.progress()*71/200);r(g,101,y,138,1,AMBER);r(g,103,y+1,134,1,0x66ffc064);}
 }
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,340,260,0xff15252a);r(g,2,2,336,256,0xff51696c);r(g,5,5,330,250,0xff1c3036);
  r(g,8,8,324,18,0xff11272c);r(g,8,8,3,18,CYAN);r(g,10,26,320,1,LINE);
  for(int i=0;i<5;i++){var s=menu.slots.get(i);int x=i<3?9:245;frame(g,x,s.y-5,86,26,fitted(i)?0xff4b9f9f:0xff476165);r(g,x+2,s.y-3,2,22,signal(i));}
  schematic(g);frame(g,9,114,322,19,0xff61787a);r(g,167,115,1,17,LINE);
  for(var s:menu.slots){int c=s.index<5?signal(s.index):0xff67777b;frame(g,s.x-2,s.y-2,20,20,c);r(g,s.x,s.y,16,16,INK);}
  r(g,10,136,208,5,0xff0a181a);r(g,10,136,208*Math.min(menu.energy(),20000)/20000,5,CYAN);
  r(g,10,152,208,4,0xff0a181a);r(g,10,152,208*Math.min(menu.progress(),200)/200,4,AMBER);
  r(g,8,159,324,1,LINE);
  super.extractContents(g,mx,my,pt);
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,15,13,WHITE,false);g.centeredText(font,Component.literal("MK I"),308,13,CYAN);
  for(int i=0;i<5;i++){var s=menu.slots.get(i);g.text(font,tr("part"+i),i<3?37:250,s.y+4,fitted(i)?CYAN:WHITE,false);}
  g.centeredText(font,Component.literal(fittedCount()+"/5"),287,98,CYAN);
  g.text(font,tr("circuits"),41,120,WHITE,false);g.text(font,tr("plates"),202,120,WHITE,false);
  g.text(font,tr("energy",menu.energy()),10,143,WHITE,false);
  g.text(font,menu.running()?tr("assembling",menu.progress()*100/200):menu.status()==ArisAssemblyEntity.OWNED&&menu.unitBattery()>=0?tr("unit_battery",menu.unitBattery()):tr("status"+menu.status()),10,161,AMBER,false);
  g.text(font,playerInventoryTitle,15,178,WHITE,false);
 }
}
