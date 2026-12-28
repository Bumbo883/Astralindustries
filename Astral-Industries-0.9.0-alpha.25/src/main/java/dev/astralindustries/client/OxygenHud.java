package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class OxygenHud{
 @SubscribeEvent public static void register(RegisterGuiLayersEvent event){
  event.registerAbove(VanillaGuiLayers.AIR_LEVEL,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"oxygen_hud"),OxygenHud::draw);
 }
 private static void draw(GuiGraphicsExtractor g,DeltaTracker delta){
  var mc=Minecraft.getInstance();
  if(mc.player==null||mc.level==null||mc.options.hideGui||mc.player.isSpectator()||!MoonSurvival.requiresOxygen(mc.level))return;
  int packed=MoonSurvival.hudSnapshot(mc.player);
  if(packed==0)return;
  int value=MoonSurvival.hudOxygen(packed),capacity=MoonSurvival.hudCapacity(packed);
  boolean habitat=MoonSurvival.hudHabitat(packed),cold=MoonSurvival.hudCold(packed),pressure=MoonSurvival.hudPressure(packed);
  int width=112,height=23,center=g.guiWidth()/2;
  int x=8,y=8;
  // Leave standard health/armor/air/food bars and the hotbar untouched.
  if(g.guiWidth()>=468){x=center+104;y=g.guiHeight()-42;}
  int color=habitat?0xFF64E9B4:(value<=300||value*20<=capacity)?0xFFFF5F5D:(value<=1200||value*5<=capacity)?0xFFFFB857:0xFF56D7F0;
  g.fill(x,y,x+width,y+height,0xC9141C29);g.fill(x,y,x+width,y+1,0xE05B7281);
  g.fill(x,y+height-1,x+width,y+height,0xE05B7281);g.fill(x,y,x+1,y+height,0xE05B7281);g.fill(x+width-1,y,x+width,y+height,0xE05B7281);
  g.fill(x+2,y+2,x+4,y+height-2,color);
  String label=habitat?"O2 +":cold?"O2 / COLD":pressure?"O2 / PRESS":"O2";
  if(cold)label=Component.translatable("hud.astral_industries.oxygen_cold").getString();
  if(pressure)label=Component.translatable("hud.astral_industries.oxygen_pressure").getString();
  // Tiny pressure-cylinder glyph, then label, with the time kept secondary.
  g.fill(x+7,y+3,x+11,y+5,color);g.fill(x+6,y+5,x+12,y+11,color);
  g.fill(x+7,y+6,x+11,y+10,0xFF173441);g.fill(x+8,y+7,x+10,y+9,color);
  g.text(mc.font,label,x+15,y+3,color,false);
  int sec=MoonSurvival.estimatedOxygenSeconds(value,MoonSurvival.hudDrainUnitsPerSecond(packed));
  String time=habitat?"—":String.format(java.util.Locale.ROOT,"%d:%02d",sec/60,sec%60);
  g.text(mc.font,time,x+width-6-mc.font.width(time),y+3,0xFFF1F5FA,false);
  int segments=12,bw=100,barX=x+7,barY=y+15;
  for(int i=0;i<segments;i++){
   int l=barX+i*bw/segments,r=barX+(i+1)*bw/segments-1;
   g.fill(l,barY,r,barY+5,0xFF293844);
   float fill=Math.max(0F,Math.min(1F,value*segments/(float)capacity-i));int filled=Math.round((r-l)*fill);
   if(filled>0){g.fill(l,barY,l+filled,barY+5,color);g.fill(l,barY,l+filled,barY+1,0xA8FFFFFF);}
  }
 }
}

