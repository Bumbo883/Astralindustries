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
public final class ArisResourceScreen extends AbstractContainerScreen<ArisResourceMenu>{
 private static final int CLOUD=0xfff0ebdd,GREEN=0xff80dbae,CYAN=0xff62edeb,AMBER=0xffffbd4f,INK=0xff101c20,LINE=0xff385a61,MUTED=0xff91a9aa;
 private Button toggle,min,max,ports;
 public ArisResourceScreen(ArisResourceMenu m,Inventory i,Component t){super(m,i,t,340,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.RESOURCE_MENU.get(),ArisResourceScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_resource."+s,args);}
 @Override protected void init(){super.init();ports=addRenderableWidget(Button.builder(tr("ports_off"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,3)).bounds(leftPos+205,topPos+10,64,18).tooltip(net.minecraft.client.gui.components.Tooltip.create(tr("ports_tip"))).build());toggle=addRenderableWidget(Button.builder(tr("start"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+235,topPos+137,91,20).build());min=addRenderableWidget(Button.builder(tr("min",menu.minimum()),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)).bounds(leftPos+177,topPos+38,73,17).build());max=addRenderableWidget(Button.builder(tr("max",menu.maximum()),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,2)).bounds(leftPos+255,topPos+38,73,17).build());}
 @Override protected void containerTick(){super.containerTick();ports.setMessage(tr(menu.ports()?"ports_on":"ports_off"));toggle.setMessage(tr(menu.active()?"stop":"start"));min.setMessage(tr("min",menu.minimum()));max.setMessage(tr("max",menu.maximum()));}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,340,260,0xff101b20);r(g,1,1,338,258,0xff5a7776);r(g,4,4,332,252,0xff192b32);
  r(g,8,8,324,22,INK);r(g,8,8,3,22,CYAN);r(g,271,10,57,18,0xff233d35);r(g,271,10,57,1,CYAN);
  r(g,12,34,160,35,INK);r(g,177,34,151,35,INK);r(g,12,34,2,35,menu.active()?CYAN:MUTED);
  r(g,12,72,316,27,INK);r(g,12,72,2,27,GREEN);r(g,12,105,316,27,INK);r(g,12,105,2,27,CYAN);
  for(int i=0;i<menu.slots.size();i++){var s=menu.slots.get(i);r(g,s.x-1,s.y-1,18,18,i<9?0xff55896c:i<18?0xff4b777c:LINE);r(g,s.x,s.y,16,16,INK);}
  r(g,12,136,218,25,INK);int st=menu.status();int color=st==ArisResourceEntity.MOVED_IN||st==ArisResourceEntity.MOVED_OUT?GREEN:st==ArisResourceEntity.IDLE||st==ArisResourceEntity.QUOTA?MUTED:AMBER;r(g,12,136,3,25,color);r(g,12,167,316,1,LINE);super.extractContents(g,mx,my,pt);
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,16,14,CLOUD,false);g.centeredText(font,Component.literal("MK V"),300,14,CYAN);
  g.text(font,tr("target"),18,39,CLOUD,false);g.text(font,tr("cost"),18,51,MUTED,false);
  g.text(font,menu.battery()<0?tr("battery_unknown"):tr("battery",menu.battery()),184,59,MUTED,false);
  g.text(font,tr("supply"),18,78,GREEN,false);g.text(font,tr("output"),18,114,CYAN,false);
  int st=menu.status();int color=st==ArisResourceEntity.MOVED_IN||st==ArisResourceEntity.MOVED_OUT?GREEN:st==ArisResourceEntity.IDLE||st==ArisResourceEntity.QUOTA?MUTED:AMBER;
  g.text(font,tr("status"+st),19,140,color,false);g.text(font,tr("moved",menu.moved()),19,151,CLOUD,false);g.text(font,playerInventoryTitle,16,174,CLOUD,false);
 }
}