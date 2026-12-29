package dev.astralindustries.aris;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Native upgrade-only view of the existing owner-bound Assembly Station. */
public final class ArisUpgradeMenu extends AbstractContainerMenu {
 private final ArisAssemblyEntity station; private final Inventory player;
 private final DataSlot lo=DataSlot.standalone(),hi=DataSlot.standalone(),progress=DataSlot.standalone(),status=DataSlot.standalone(),running=DataSlot.standalone(),tier=DataSlot.standalone(),battery=DataSlot.standalone();
 public ArisUpgradeMenu(int id,Inventory inv){this(id,inv,null);}
 public ArisUpgradeMenu(int id,Inventory inv,ArisAssemblyEntity a){super(ArisContent.UPGRADE_MENU.get(),id);station=a;player=inv;var input=a==null?new SimpleContainer(4):a.upgradeInputs();
  for(int i=0;i<4;i++){int k=i;addSlot(new Slot(input,i,36+80*i,92){@Override public boolean mayPlace(ItemStack s){return !running()&&ArisAssemblyEntity.upgradeAccepts(k,s);}@Override public boolean mayPickup(Player p){return !running();}});}
  addStandardInventorySlots(inv,89,174);for(var d:new DataSlot[]{lo,hi,progress,status,running,tier,battery})addDataSlot(d);
 }
 public ArisAssemblyEntity station(){return station;}public int energy(){return ((hi.get()&0xffff)<<16)|(lo.get()&0xffff);}public int progress(){return progress.get();}public int status(){return status.get();}public boolean running(){return station!=null?station.upgrading():running.get()!=0;}public boolean tierSynced(){return tier.get()>0;}public int tier(){if(station!=null&&player.player instanceof ServerPlayer p){var u=ArisRegistry.get(p.level()).record(p.getUUID());return u==null?1:u.tier();}return Math.max(1,tier.get());}public int battery(){return battery.get();}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){int fe=station.energy().getAmountAsInt();lo.set(fe&0xffff);hi.set(fe>>>16);progress.set(station.upgradeProgress());status.set(station.upgradeStatus(p));running.set(station.upgrading()?1:0);var u=ArisRegistry.get(p.level()).record(p.getUUID());tier.set(u==null?1:u.tier());battery.set(u==null?-1:u.battery()*100/u.capacity());}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.owner(sp)&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||!(p instanceof ServerPlayer sp))return false;if(id==1){station.cancelUpgrade();return true;}return id==0&&station.startUpgrade(sp);}
 @Override public void removed(Player p){super.removed(p);if(station!=null&&p instanceof ServerPlayer sp&&station.owner(sp))station.cancelUpgrade();}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||running()||index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var result=stack.copy();if(index<4){if(!moveItemStackTo(stack,4,slots.size(),true))return ItemStack.EMPTY;}else{boolean moved=false;for(int i=0;i<4;i++)if(ArisAssemblyEntity.upgradeAccepts(i,stack))moved|=moveItemStackTo(stack,i,i+1,false);if(!moved)return ItemStack.EMPTY;}if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,stack);return result;}
}
