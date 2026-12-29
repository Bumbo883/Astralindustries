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
public final class ArisFarmScreen extends AbstractContainerScreen<ArisFarmMenu>{
 private static final int CLOUD=0xfff0ebdd,GREEN=0xff80dbae,CYAN=0xff62edeb,AMBER=0xffffbd4f,INK=0xff101c20,LINE=0xff385a61,MUTED=0xff91a9aa;
 private Button start,stop;
 public ArisFarmScreen(ArisFarmMenu m,Inventory i,Component t){super(m,i,t,340,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.FARM_MENU.get(),ArisFarmScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_farm."+s,args);}
 @Override protected void init(){super.init();start=addRenderableWidget(Button.builder(tr("start"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+235,topPos+137,91,20).build());stop=addRenderableWidget(Button.builder(tr("stop"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)).bounds(leftPos+235,topPos+137,91,20).build());}
 @Override protected void containerTick(){super.containerTick();start.active=!menu.active();start.visible=!menu.active();stop.active=menu.active();stop.visible=menu.active();}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 private void drawField(GuiGraphicsExtractor g){
  // Schematic in station-relative coordinates; does not imply relocation or live crop positions.
  r(g,19,38,31,31,0xff253d37);
  for(int z=0;z<9;z++)for(int x=0;x<9;x++)r(g,21+x*3,39+z*3,2,2,((z+x)&1)==0?0xff588d69:0xff406e57);
  r(g,32,65,5,2,CLOUD);r(g,34,62,1,3,CLOUD);r(g,32,62,5,1,GREEN);
 }
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,340,260,0xff101b20);r(g,1,1,338,258,0xff5a7776);r(g,4,4,332,252,0xff192b32);
  r(g,8,8,324,22,INK);r(g,8,8,3,22,GREEN);r(g,271,10,57,18,0xff233d35);r(g,271,10,57,1,GREEN);
  r(g,12,34,163,35,INK);r(g,177,34,151,35,INK);drawField(g);
  r(g,177,34,2,35,menu.active()?GREEN:MUTED);
  int pct=Math.max(0,Math.min(100,menu.battery()));
  for(int segment=0;segment<10;segment++){int x=186+segment*13; r(g,x,61,11,4,0xff294249);int fill=Math.min(10,Math.max(0,pct-segment*10));r(g,x,61,11*fill/10,4,pct<=20?AMBER:GREEN);}
  r(g,12,72,316,27,INK);r(g,12,72,2,27,GREEN);r(g,12,105,316,27,INK);r(g,12,105,2,27,CYAN);
  r(g,84,73,166,23,0xff253b35);r(g,84,109,166,20,0xff23383e);
  for(int i=0;i<menu.slots.size();i++){var s=menu.slots.get(i);r(g,s.x-1,s.y-1,18,18,i<9?0xff55896c:i<18?0xff4b777c:LINE);r(g,s.x,s.y,16,16,INK);}
  r(g,12,136,218,25,INK);int status=menu.status();int color=status==ArisFarmEntity.MOVING||status==ArisFarmEntity.HARVESTED?GREEN:status==ArisFarmEntity.IDLE?MUTED:AMBER;
  r(g,12,136,3,25,color);r(g,12,167,316,1,LINE);super.extractContents(g,mx,my,pt);
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,16,14,CLOUD,false);g.centeredText(font,Component.literal("MK II"),300,14,GREEN);
  g.text(font,tr("area"),56,39,CLOUD,false);g.text(font,tr("cost"),56,52,MUTED,false);
  g.text(font,tr("mode",tr(menu.active()?"worker":"idle")),186,39,menu.active()?GREEN:MUTED,false);
  g.text(font,menu.battery()<0?tr("battery_unknown"):tr("battery",menu.battery()),186,50,CLOUD,false);
  g.text(font,tr("seeds"),18,78,GREEN,false);g.text(font,tr("output"),18,114,CYAN,false);
  g.text(font,Component.literal(">>"),273,114,MUTED,false);
  int status=menu.status();int color=status==ArisFarmEntity.MOVING||status==ArisFarmEntity.HARVESTED?GREEN:status==ArisFarmEntity.IDLE?MUTED:AMBER;
  g.text(font,tr("status"+status),19,140,color,false);
  g.text(font,tr("harvested",menu.harvested()),19,151,CLOUD,false);
  g.text(font,playerInventoryTitle,16,174,CLOUD,false);
 }
}