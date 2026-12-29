package dev.astralindustries.aris;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class ArisAssemblyMenu extends AbstractContainerMenu {
 private final ArisAssemblyEntity station;
 private final Inventory player;
 private final SimpleContainer input;
 private final DataSlot energy=DataSlot.standalone(),energyHi=DataSlot.standalone(),progress=DataSlot.standalone(),status=DataSlot.standalone(),running=DataSlot.standalone(),unitBattery=DataSlot.standalone();
 public ArisAssemblyMenu(int id,Inventory p){this(id,p,null);}
 public ArisAssemblyMenu(int id,Inventory p,ArisAssemblyEntity a){super(ArisContent.MENU.get(),id);player=p;station=a;input=a==null?new SimpleContainer(7):a.inputs();
  for(int i=0;i<7;i++){int k=i;addSlot(new Slot(input,i,i<3?16:i<5?307:i==5?22:182,i<3?38+27*i:i<5?38+27*(i-3):116){@Override public boolean mayPlace(ItemStack s){return !running()&&ArisAssemblyEntity.accepts(k,s);}@Override public boolean mayPickup(Player p){return !running();}});}
  addStandardInventorySlots(p,89,174);addDataSlot(energy);addDataSlot(energyHi);addDataSlot(progress);addDataSlot(status);addDataSlot(running);addDataSlot(unitBattery);unitBattery.set(-1);
 }
 public int unitBattery(){return unitBattery.get();}
 public ArisAssemblyEntity station(){return station;}
 public int energy(){return ((energyHi.get()&0xffff)<<16)|(energy.get()&0xffff);} public int progress(){return progress.get();} public int status(){return status.get();} public boolean running(){return station!=null?station.running():running.get()!=0;}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){int fe=station.energy().getAmountAsInt();energy.set(fe&0xffff);energyHi.set(fe>>>16);progress.set(station.progress());status.set(station.status(p));running.set(station.running()?1:0);var ar=station.nearbyUnit(p.getUUID());unitBattery.set(ar==null?-1:ar.battery()*100/ar.capacity());}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.owner(sp)&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||!(p instanceof ServerPlayer sp))return false;if(id==1){station.cancel();return true;}return id==0&&station.start(sp);}
 @Override public void removed(Player p){super.removed(p);if(station!=null&&p instanceof ServerPlayer sp&&station.owner(sp))station.cancel();}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||running())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var result=stack.copy();if(index<7){if(!moveItemStackTo(stack,7,slots.size(),true))return ItemStack.EMPTY;}else{boolean moved=false;for(int i=0;i<7;i++)if(ArisAssemblyEntity.accepts(i,stack))moved|=moveItemStackTo(stack,i,i+1,false);if(!moved)return ItemStack.EMPTY;}if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,stack);return result;}
}
