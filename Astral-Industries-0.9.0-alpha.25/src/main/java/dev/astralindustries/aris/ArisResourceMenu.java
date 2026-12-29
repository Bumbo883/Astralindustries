package dev.astralindustries.aris;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class ArisResourceMenu extends AbstractContainerMenu {
 private final ArisResourceEntity station;private final Inventory player;
 private final DataSlot status=DataSlot.standalone(),active=DataSlot.standalone(),min=DataSlot.standalone(),max=DataSlot.standalone(),lo=DataSlot.standalone(),hi=DataSlot.standalone(),battery=DataSlot.standalone(),ports=DataSlot.standalone();
 public ArisResourceMenu(int id,Inventory p){this(id,p,null);}
 public ArisResourceMenu(int id,Inventory p,ArisResourceEntity a){super(ArisContent.RESOURCE_MENU.get(),id);station=a;player=p;var input=a==null?new SimpleContainer(9):a.supply();var output=a==null?new SimpleContainer(9):a.output();
  for(int i=0;i<9;i++)addSlot(new Slot(input,i,89+18*i,76){@Override public boolean mayPlace(ItemStack s){return stillValid(player.player);}@Override public boolean mayPickup(Player p){return stillValid(p);}});
  for(int i=0;i<9;i++)addSlot(new Slot(output,i,89+18*i,112){@Override public boolean mayPlace(ItemStack s){return false;}@Override public boolean mayPickup(Player p){return stillValid(p);}});
  addStandardInventorySlots(p,89,174);for(var d:new DataSlot[]{status,active,min,max,lo,hi,battery,ports})addDataSlot(d);min.set(4);max.set(8);battery.set(-1);
 }
 public boolean ports(){return ports.get()!=0;}public int status(){return status.get();}public boolean active(){return active.get()!=0;}public int minimum(){return min.get();}public int maximum(){return max.get();}public int moved(){return ((hi.get()&0xffff)<<16)|(lo.get()&0xffff);}public int battery(){return battery.get();}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){status.set(station.status());ports.set(station.ports()?1:0);active.set(station.enabled()?1:0);min.set(station.minimum());max.set(station.maximum());int n=station.moved();lo.set(n&0xffff);hi.set(n>>>16);var u=ArisRegistry.get(p.level()).record(p.getUUID());battery.set(u==null?-1:u.battery()*100/u.capacity());}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.access(sp)&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||!(p instanceof ServerPlayer sp))return false;return switch(id){case 0->station.toggle(sp);case 1->station.cycleMin(sp);case 2->station.cycleMax(sp);case 3->station.togglePorts(sp);default->false;};}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;var s=slots.get(index);if(!s.hasItem())return ItemStack.EMPTY;var item=s.getItem();var result=item.copy();if(index<18){if(!moveItemStackTo(item,18,slots.size(),true))return ItemStack.EMPTY;}else if(!moveItemStackTo(item,0,9,false))return ItemStack.EMPTY;if(item.isEmpty())s.setByPlayer(ItemStack.EMPTY);else s.setChanged();s.onTake(p,item);return result;}
}