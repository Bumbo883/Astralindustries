package dev.astralindustries.client;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import dev.astralindustries.eventide.EventideContent;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class ArisUpgradeScreen extends AbstractContainerScreen<ArisUpgradeMenu>{
 private static final int CYAN=0xff62edeb,WHITE=0xfff0ebdd,AMBER=0xffffbd4f,INK=0xff101c20,LINE=0xff385a61,MUTED=0xff81989c;
 private Button start,cancel;private int displayedTier; private int priorTier(){if(displayedTier==0&&menu.tierSynced())displayedTier=Math.min(menu.tier(),4);return displayedTier==0?Math.min(menu.tier(),4):displayedTier;}
 public ArisUpgradeScreen(ArisUpgradeMenu m,Inventory i,Component t){super(m,i,t,340,260);}
 @SubscribeEvent public static void register(RegisterMenuScreensEvent e){e.register(ArisContent.UPGRADE_MENU.get(),ArisUpgradeScreen::new);}
 static Component tr(String s,Object...args){return Component.translatable("screen.astral_industries.aris_upgrade."+s,args);}
 private void r(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,c);}
 @Override protected void init(){super.init();start=addRenderableWidget(Button.builder(tr("start"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+222,topPos+137,105,19).build());cancel=addRenderableWidget(Button.builder(tr("cancel"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)).bounds(leftPos+222,topPos+137,105,19).build());}
 @Override protected void containerTick(){super.containerTick();start.active=!menu.running()&&menu.status()==ArisAssemblyEntity.U_READY;start.visible=!menu.running();cancel.visible=menu.running();}
 private ItemStack expected(int i){return new ItemStack(switch(i){case 0->priorTier()==1?EventideContent.NEURAL_FRAGMENT.get():priorTier()==2?EventideContent.NAVIGATION_FRAGMENT.get():priorTier()==3?EventideContent.INDUSTRIAL_FRAGMENT.get():EventideContent.ENERGY_FRAGMENT.get();case 1->AstralContent.AEROSPACE_PLATE.get();case 2->AstralContent.ADVANCED_CIRCUIT.get();default->AstralContent.STRUCTURAL_ALLOY_PLATE.get();});}
 @Override public void extractContents(GuiGraphicsExtractor g,int mx,int my,float pt){
  r(g,0,0,340,260,0xff101b20);r(g,1,1,338,258,LINE);r(g,4,4,332,252,0xff192b32);r(g,8,8,324,22,INK);r(g,8,8,3,22,CYAN);
  r(g,12,34,316,36,INK);r(g,12,34,2,36,CYAN);r(g,166,38,1,28,LINE);
  for(int i=0;i<4;i++){int x=10+80*i;var s=menu.slots.get(i);r(g,x,74,76,49,INK);r(g,x,74,76,1,s.hasItem()?CYAN:LINE);r(g,s.x-3,s.y-3,22,22,s.hasItem()?CYAN:LINE);r(g,s.x-1,s.y-1,18,18,0xff15262c);}
  r(g,12,127,316,1,LINE);
  r(g,12,140,198,5,INK);r(g,12,140,198*Math.min(menu.energy(),ArisAssemblyEntity.upgradeCost(priorTier()))/ArisAssemblyEntity.upgradeCost(priorTier()),5,CYAN);
  r(g,12,154,198,4,INK);r(g,12,154,198*Math.min(menu.progress(),ArisAssemblyEntity.upgradeTicks(priorTier()))/ArisAssemblyEntity.upgradeTicks(priorTier()),4,AMBER);
  r(g,12,167,316,1,LINE);
  for(int i=4;i<menu.slots.size();i++){var s=menu.slots.get(i);r(g,s.x-1,s.y-1,18,18,LINE);r(g,s.x,s.y,16,16,INK);}
  super.extractContents(g,mx,my,pt);
  for(int i=0;i<4;i++){var s=menu.slots.get(i);if(s.hasItem())continue;int x=leftPos+s.x,y=topPos+s.y;var ghost=expected(i);g.fakeItem(ghost,x,y);g.fill(x,y,x+16,y+16,0x80101820);if(mx>=x&&mx<x+16&&my>=y&&my<y+16)g.setTooltipForNextFrame(font,ghost,mx,my);}
 }
 @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
  g.text(font,title,16,14,WHITE,false);g.centeredText(font,Component.literal(menu.tier()>priorTier()?(menu.tier()==5?"MK V":menu.tier()==4?"MK IV":menu.tier()==3?"MK III":"MK II"):(priorTier()==1?"MK I → MK II":priorTier()==2?"MK II → MK III":priorTier()==3?"MK III → MK IV":"MK IV → MK V")),276,14,CYAN);
  g.text(font,tr("same_unit"),18,39,CYAN,false);g.text(font,tr("battery_keep"),18,53,MUTED,false);
  g.text(font,tr(priorTier()==1?"capacity":priorTier()==2?"capacity3":priorTier()==3?"capacity4":"capacity5"),173,39,CYAN,false);g.text(font,tr(priorTier()==1?"benefits":priorTier()==2?"benefits3":priorTier()==3?"benefits4":"benefits5"),173,53,WHITE,false);
  for(int i=0;i<4;i++){var s=menu.slots.get(i);g.centeredText(font,tr("part"+i),s.x+8,77,WHITE);g.centeredText(font,Component.literal("x"+ArisAssemblyEntity.upgradeCount(i,priorTier())),s.x+8,114,menu.slots.get(i).hasItem()?CYAN:MUTED);}
  g.text(font,tr(priorTier()==1?"energy":priorTier()==2?"energy3":priorTier()==3?"energy4":"energy5",menu.energy()),12,130,WHITE,false);
  g.text(font,menu.running()?tr("progress",menu.progress()*100/ArisAssemblyEntity.upgradeTicks(priorTier())):tr("status"+menu.status()),12,159,menu.status()==ArisAssemblyEntity.U_READY||menu.status()==ArisAssemblyEntity.U_TIER?CYAN:AMBER,false);
  g.text(font,playerInventoryTitle,16,174,WHITE,false);
 }
}
