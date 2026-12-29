package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.world.item.ItemStack;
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
public final class ArisRestScreen extends AbstractContainerScreen<ArisRestMenu>{
 private Button bind,home,rescue,rebuild,cancel;
 private static final int CYAN=0xff62edeb,WHITE=0xfff0ebdd,AMBER=0xffffbd4f,INK=0xff101c20,LINE=0xff385a61,MUTED=0xff81989c,RED=0xffdf7870;
 public ArisRestScreen(ArisRestMenu m,Inventory i,Component t){super(m,i,t,360,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.REST_MENU.get(),ArisRestScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_rest."+s,args);}
 private Button btn(String key,int id,int x,int y,int w){return addRenderableWidget(Button.builder(tr(key),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)).bounds(leftPos+x,topPos+y,w,18).build());}
 @Override protected void init(){super.init();home=btn("home",1,14,83,159);bind=btn("bind",0,190,83,156);cancel=btn("cancel",4,190,83,156);rescue=btn("rescue",2,14,110,159);rebuild=btn("rebuild",3,14,139,159);}
 @Override protected void containerTick(){super.containerTick();bind.visible=!menu.running();bind.active=!menu.running()&&!menu.bound();home.active=!menu.running()&&menu.bound()&&!menu.dead();rescue.active=!menu.running()&&menu.rescue()==ArisRestEntity.OK;rebuild.active=!menu.running()&&menu.rebuild()==ArisRestEntity.OK;cancel.visible=menu.running();}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 private void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int accent){r(g,x,y,w,h,LINE);r(g,x+1,y+1,w-2,h-2,INK);r(g,x+1,y+1,3,h-2,accent);r(g,x+4,y+1,w-5,1,0xff61787a);}
 private void segments(GuiGraphicsExtractor g,int x,int y,int w,int h,int amount,int cap,int color){int n=10,step=w/n;for(int i=0;i<n;i++){int a=i*step,b=Math.min(w,(i+1)*step)-1;int fill=Math.clamp((int)((long)amount*w/cap)-a,0,b-a);r(g,x+a,y,b-a,h,0xff233840);r(g,x+a,y,fill,h,color);if(fill>0)r(g,x+a,y,fill,1,0x55ffffff);}}
 private void dockIcon(GuiGraphicsExtractor g,int x,int y){r(g,x,y+10,16,2,0xff7d9295);r(g,x+3,y+2,10,8,0xffb6c7c6);r(g,x+4,y+3,8,6,INK);for(int i=0;i<3;i++)r(g,x+5+i*2,y+4,1,4,CYAN);r(g,x+7,y+1,3,1,AMBER);r(g,x+1,y+9,14,1,CYAN);}
 private void unitSchematic(GuiGraphicsExtractor g,int x,int y){
  int light=menu.unitMode()==1?RED:menu.unitMode()<=3?MUTED:CYAN,metal=menu.unitMode()==1?0xff63888c:0xffb6c7c6;
  r(g,x+2,y,18,1,metal);r(g,x,y+1,22,12,metal);r(g,x+2,y+3,18,7,INK);r(g,x+5,y+4,3,4,light);r(g,x+14,y+4,3,4,light);
  r(g,x-2,y+4,2,5,LINE);r(g,x+22,y+4,2,5,LINE);r(g,x+8,y+13,6,2,LINE);r(g,x+4,y+15,14,7,metal);r(g,x+6,y+17,2,4,LINE);r(g,x+10,y+17,2,4,LINE);r(g,x+14,y+18,2,2,light);
 }
 private int batteryColor(){return menu.dead()?RED:menu.battery()<0?MUTED:menu.battery()<=20?AMBER:CYAN;}
 private int unitColor(){return menu.unitMode()==1?RED:menu.unitMode()<=3?AMBER:CYAN;}
 private int centralColor(){return menu.running()||menu.cooldown()>0||!menu.bound()?AMBER:CYAN;}
 private int percent(){return menu.progress()*100/(menu.operation()==ArisRestEntity.RESCUE?ArisRestEntity.RESCUE_TICKS:ArisRestEntity.REBUILD_TICKS);}
 private Component centralStatus(){if(menu.running())return tr(menu.operation()==ArisRestEntity.RESCUE?"central_rescue":"central_rebuild",percent());if(!menu.bound())return tr("central_unbound");if(menu.cooldown()>0)return tr("central_wait",menu.cooldown());return tr("central_ready");}
 private Component actionStatus(int kind,int state){
  if(menu.running()||menu.cooldown()>0||!menu.bound()||state==ArisRestEntity.OK)return tr(kind==ArisRestEntity.RESCUE?"rescue_info":"rebuild_info");
  Component reason=state==ArisRestEntity.NOT_ELIGIBLE?kind==ArisRestEntity.RESCUE?tr(menu.dead()?"rescue_dead":"rescue_near"):tr("rebuild_alive"):tr("s"+state);
  return Component.literal(kind==ArisRestEntity.RESCUE?"10s · ":"30s · ").append(reason);
 }
 private String fe(int amount){return String.format(java.util.Locale.ROOT,"%,d",amount).replace(',',' ');}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,360,260,0xff102127);r(g,2,2,356,256,0xff527077);r(g,5,5,350,250,0xff1b3037);r(g,8,8,344,18,INK);r(g,8,8,3,18,CYAN);dockIcon(g,306,11);r(g,11,27,338,1,LINE);
  frame(g,9,30,170,73,unitColor());frame(g,184,30,168,73,centralColor());
  r(g,14,40,159,1,LINE);r(g,189,40,158,1,LINE);unitSchematic(g,146,44);dockIcon(g,328,43);r(g,179,49,5,1,menu.bound()?CYAN:LINE);r(g,181,46,1,7,menu.bound()?CYAN:LINE);
  segments(g,15,69,158,8,Math.max(0,menu.battery()),100,batteryColor());segments(g,190,69,157,8,menu.energy(),ArisRestEntity.CAPACITY,CYAN);
  r(g,190,56,157,4,0xff233840);if(menu.running()){int w=157*percent()/100;r(g,190,56,w,4,AMBER);if(w>0)r(g,190,56,w,1,0x77ffffff);}
  frame(g,9,107,170,59,menu.running()?LINE:menu.rescue()==0||menu.rebuild()==0?CYAN:LINE);frame(g,184,107,168,59,AMBER);
  for(int i=0;i<3;i++){var slot=menu.slots.get(i);r(g,189+55*i,123,52,37,0xff162a30);r(g,190+55*i,124,50,1,slot.hasItem()?CYAN:LINE);r(g,190+55*i,159,50,1,LINE);r(g,slot.x-2,slot.y-2,20,20,slot.hasItem()?CYAN:LINE);r(g,slot.x-1,slot.y-1,18,18,INK);}
  r(g,9,171,343,1,LINE);
  for(int i=3;i<menu.slots.size();i++){var s=menu.slots.get(i);r(g,s.x-1,s.y-1,18,18,LINE);r(g,s.x,s.y,16,16,INK);}
  super.extractContents(g,mx,my,pt);
  for(int i=0;i<3;i++){var slot=menu.slots.get(i);if(slot.hasItem())continue;var expected=new ItemStack(switch(i){case 0->AstralContent.STRUCTURAL_ALLOY_PLATE.get();case 1->AstralContent.ADVANCED_CIRCUIT.get();default->AstralContent.AEROSPACE_PLATE.get();},ArisRestEntity.count(i));int x=leftPos+slot.x,y=topPos+slot.y;g.fakeItem(expected,x,y);g.fill(x,y,x+16,y+16,0x80101820);g.itemDecorations(font,expected,x,y,"x"+ArisRestEntity.count(i));if(mx>=x&&mx<x+16&&my>=y&&my<y+16)g.setTooltipForNextFrame(font,expected,mx,my);}
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,15,12,WHITE,false);g.centeredText(font,Component.literal(menu.tier()==5?"MK V":menu.tier()==4?"MK IV":menu.tier()==3?"MK III":menu.tier()==2?"MK II":"MK I"),337,13,CYAN);
  g.text(font,tr("unit_heading"),15,33,MUTED,false);g.text(font,tr("unit"+menu.unitMode()),15,45,unitColor(),false);
  g.text(font,menu.battery()<0?tr("battery_none"):tr("battery",menu.battery()),15,59,batteryColor(),false);
  g.text(font,tr("central_heading"),190,33,MUTED,false);g.text(font,centralStatus(),190,45,centralColor(),false);g.text(font,Component.literal(fe(menu.energy())+" / 8 000 000 FE"),190,61,WHITE,false);
  g.text(font,actionStatus(ArisRestEntity.RESCUE,menu.rescue()),15,129,menu.running()||menu.cooldown()>0||!menu.bound()?MUTED:menu.rescue()==0?CYAN:AMBER,false);
  g.text(font,actionStatus(ArisRestEntity.REBUILD,menu.rebuild()),15,158,menu.running()||menu.cooldown()>0||!menu.bound()?MUTED:menu.rebuild()==0?CYAN:AMBER,false);
  g.text(font,tr("mat_title"),190,112,MUTED,false);for(int i=0;i<3;i++)g.centeredText(font,tr("mat"+i),214+55*i,149,WHITE);
  g.text(font,playerInventoryTitle,15,172,WHITE,false);
 }
}
