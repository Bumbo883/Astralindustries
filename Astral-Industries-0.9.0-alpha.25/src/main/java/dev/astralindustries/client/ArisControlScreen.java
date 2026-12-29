package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class ArisControlScreen extends AbstractContainerScreen<ArisControlMenu>{
 private net.minecraft.client.gui.components.Button humor,frequency,channel;
 private static final int CYAN=0xff62edeb,WHITE=0xfff0ebdd,AMBER=0xffffbd4f,INK=0xff101c20,LINE=0xff385a61,MUTED=0xff81989c,RED=0xffdf7870;
 public ArisControlScreen(ArisControlMenu m,Inventory i,Component t){super(m,i,t,360,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.CONTROL_MENU.get(),ArisControlScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_control."+s,args);}
 @Override protected void init(){super.init();humor=option(151,20,tr("humor",menu.humor()),"humor_tip");frequency=option(216,21,tr("frequency"+menu.frequency()),"frequency_tip");channel=option(281,22,tr("channel"+menu.channel()),"channel_tip");}
 private net.minecraft.client.gui.components.Button option(int x,int id,Component text,String tip){return addRenderableWidget(net.minecraft.client.gui.components.Button.builder(text,b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)).bounds(leftPos+x,topPos+84,63,15).tooltip(net.minecraft.client.gui.components.Tooltip.create(tr(tip))).build());}
 @Override protected void containerTick(){super.containerTick();humor.setMessage(tr("humor",menu.humor()));frequency.setMessage(tr("frequency"+menu.frequency()));channel.setMessage(tr("channel"+menu.channel()));}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 private int color(){return menu.mode()==1?RED:menu.mode()<=2?AMBER:CYAN;}
 private void portrait(GuiGraphicsExtractor g,int x,int y){
  int light=color(),metal=0xffb6c7c6;
  r(g,x+3,y,24,2,metal);r(g,x,y+2,30,15,metal);r(g,x+4,y+5,22,9,INK);r(g,x+7,y+7,4,5,light);r(g,x+19,y+7,4,5,light);
  r(g,x+11,y+17,8,3,LINE);r(g,x+6,y+20,18,10,metal);r(g,x+9,y+22,2,6,LINE);r(g,x+13,y+22,2,6,LINE);r(g,x+19,y+23,3,2,light);
 }
 private void segments(GuiGraphicsExtractor g,int x,int y,int value){for(int i=0;i<10;i++){int w=Math.clamp(value-i*10,0,10);r(g,x+i*13,y,11,5,0xff233840);r(g,x+i*13,y,11*w/10,5,value<=20?AMBER:CYAN);}}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,360,260,0xff101b20);r(g,1,1,358,258,LINE);r(g,4,4,352,252,0xff192b32);
  r(g,8,8,344,22,INK);r(g,8,8,3,22,CYAN);
  r(g,12,34,336,41,0xff122229);r(g,12,34,2,41,color());portrait(g,23,39);r(g,62,41,1,26,LINE);segments(g,207,57,Math.max(0,menu.battery()));
  r(g,12,81,336,66,INK);r(g,12,81,336,1,LINE);
  for(int i=0;i<7;i++){int x=26+46*i,y=104;int border=i<menu.activeSlots()?(menu.slots.get(i).hasItem()?CYAN:LINE):0xff293d44;
   r(g,x-4,y-4,24,24,border);r(g,x-2,y-2,20,20,i<menu.activeSlots()?0xff17272d:0xff0e1a20);
   if(i>=menu.activeSlots()){r(g,x+5,y+6,6,6,0xff52656a);r(g,x+6,y+3,4,4,0xff52656a);r(g,x+7,y+4,2,3,INK);r(g,x+7,y+8,2,3,INK);}
  }
  r(g,12,150,336,12,0xff222d2c);r(g,12,150,2,12,AMBER);
  r(g,12,167,336,1,LINE);
  for(int i=7;i<menu.slots.size();i++){var s=menu.slots.get(i);r(g,s.x-1,s.y-1,18,18,LINE);r(g,s.x,s.y,16,16,INK);}
  super.extractContents(g,mx,my,pt);
  for(int i=0;i<menu.activeSlots();i++){var s=menu.slots.get(i);if(s.hasItem())continue;var ghost=new ItemStack(i==0?ArisContent.FUEL_MODULE.get():i==1?ArisContent.FLIGHT_MODULE.get():i==2?ArisContent.AGRICULTURE_MODULE.get():i==3?ArisContent.MISSION_MODULE.get():i==4?ArisContent.INDUSTRIAL_MODULE.get():i==5?ArisContent.ENERGY_MODULE.get():ArisContent.RESOURCE_MODULE.get());int x=leftPos+s.x,y=topPos+s.y;g.fakeItem(ghost,x,y);g.fill(x,y,x+16,y+16,0x80101820);if(mx>=x&&mx<x+16&&my>=y&&my<y+16)g.setTooltipForNextFrame(font,ghost,mx,my);}
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,16,14,WHITE,false);g.centeredText(font,Component.literal(menu.tier()==5?"MK V":menu.tier()==4?"MK IV":menu.tier()==3?"MK III":menu.tier()==2?"MK II":"MK I"),331,14,CYAN);
  g.text(font,tr("unit"),73,41,MUTED,false);g.text(font,tr("mode"+menu.mode()),73,55,color(),false);
  g.text(font,menu.battery()<0?tr("battery_none"):tr("battery",menu.battery()),207,43,menu.battery()<=20?AMBER:CYAN,false);
  g.text(font,tr("modules",menu.activeSlots()),18,86,WHITE,false);if(menu.tier()==5){}else if(menu.tier()==4)g.centeredText(font,tr("reserved_short"),288,129,MUTED);else if(menu.tier()==3)g.centeredText(font,tr("reserved_short"),262,129,MUTED);else g.text(font,tr("reserved"),menu.tier()==2?166:119,129,MUTED,false);
  for(int i=0;i<menu.activeSlots();i++)g.centeredText(font,tr(i==0?"fuel_short":i==1?"flight_short":i==2?"agri_short":i==3?"mission_short":i==4?"industry_short":i==5?"energy_short":"resource_short"),34+46*i,129,menu.slots.get(i).hasItem()?CYAN:MUTED);
  g.centeredText(font,tr(menu.tier()==5?"mk5_available":menu.tier()==4?"mk4_available":menu.tier()==3?"mk3_available":menu.tier()==2?"mk2_available":"modules_available"),180,152,CYAN);g.text(font,playerInventoryTitle,16,169,WHITE,false);
 }
}
