package dev.astralindustries.aris;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class ArisFarmMenu extends AbstractContainerMenu {
 private final ArisFarmEntity station;private final Inventory player;
 private final DataSlot status=DataSlot.standalone(),active=DataSlot.standalone(),countLo=DataSlot.standalone(),countHi=DataSlot.standalone(),battery=DataSlot.standalone();
 public ArisFarmMenu(int id,Inventory p){this(id,p,null);}
 public ArisFarmMenu(int id,Inventory p,ArisFarmEntity a){super(ArisContent.FARM_MENU.get(),id);player=p;station=a;var seeds=a==null?new SimpleContainer(9):a.seeds();var output=a==null?new SimpleContainer(9):a.output();
  for(int i=0;i<9;i++)addSlot(new Slot(seeds,i,89+18*i,76){@Override public boolean mayPlace(ItemStack s){return ArisFarmEntity.seedItem(s)&&stillValid(player.player);}@Override public boolean mayPickup(Player p){return stillValid(p);}});
  for(int i=0;i<9;i++)addSlot(new Slot(output,i,89+18*i,112){@Override public boolean mayPlace(ItemStack s){return false;}@Override public boolean mayPickup(Player p){return stillValid(p);}});
  addStandardInventorySlots(p,89,174);for(var d:new DataSlot[]{status,active,countLo,countHi,battery})addDataSlot(d);battery.set(-1);
 }
 public ArisFarmEntity station(){return station;}public int status(){return status.get();}public boolean active(){return active.get()!=0;}public int harvested(){return ((countHi.get()&0xffff)<<16)|(countLo.get()&0xffff);}public int battery(){return battery.get();}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){status.set(station.displayStatus());active.set(station.active()?1:0);int n=station.harvested();countLo.set(n&0xffff);countHi.set(n>>>16);var a=station.loadedUnit();battery.set(a==null?-1:a.battery()*100/a.capacity());}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.owns(sp)&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||!(p instanceof ServerPlayer sp))return false;return id==0?station.start(sp):id==1&&station.stop(sp);}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;var s=slots.get(index);if(!s.hasItem())return ItemStack.EMPTY;var item=s.getItem();var result=item.copy();if(index<18){if(!moveItemStackTo(item,18,slots.size(),true))return ItemStack.EMPTY;}else if(!ArisFarmEntity.seedItem(item)||!moveItemStackTo(item,0,9,false))return ItemStack.EMPTY;if(item.isEmpty())s.setByPlayer(ItemStack.EMPTY);else s.setChanged();s.onTake(p,item);return result;}
}
