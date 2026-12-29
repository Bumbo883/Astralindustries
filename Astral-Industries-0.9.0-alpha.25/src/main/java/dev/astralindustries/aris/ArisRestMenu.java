package dev.astralindustries.aris;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class ArisRestMenu extends AbstractContainerMenu {
 private final ArisRestEntity station;
 private final Inventory player;
 private final DataSlot lo=DataSlot.standalone(),hi=DataSlot.standalone(),battery=DataSlot.standalone(),bound=DataSlot.standalone(),rescue=DataSlot.standalone(),rebuild=DataSlot.standalone(),operation=DataSlot.standalone(),progress=DataSlot.standalone(),cooldown=DataSlot.standalone(),dead=DataSlot.standalone(),unitMode=DataSlot.standalone(),tier=DataSlot.standalone();
 public ArisRestMenu(int id,Inventory p){this(id,p,null);}
 public ArisRestMenu(int id,Inventory p,ArisRestEntity a){
  super(ArisContent.REST_MENU.get(),id);station=a;player=p;var inputs=a==null?new SimpleContainer(3):a.inputs();
  for(int i=0;i<3;i++){int k=i;addSlot(new Slot(inputs,i,206+55*i,127){@Override public boolean mayPlace(ItemStack s){return !running()&&ArisRestEntity.accepts(k,s);}@Override public boolean mayPickup(Player p){return !running();}});}
  addStandardInventorySlots(p,99,176);for(var d:new DataSlot[]{lo,hi,battery,bound,rescue,rebuild,operation,progress,cooldown,dead,unitMode,tier})addDataSlot(d);battery.set(-1);rescue.set(ArisRestEntity.NO_UNIT);rebuild.set(ArisRestEntity.NO_UNIT);
 }
 public ArisRestEntity station(){return station;}
 public int energy(){return ((hi.get()&0xffff)<<16)|(lo.get()&0xffff);}public int battery(){return battery.get();}public boolean bound(){return bound.get()!=0;}public int rescue(){return rescue.get();}public int rebuild(){return rebuild.get();}public int operation(){return operation.get();}public int progress(){return progress.get();}public int cooldown(){return cooldown.get();}public boolean dead(){return dead.get()!=0;}public int unitMode(){return unitMode.get();}public int tier(){return Math.max(1,tier.get());}public boolean running(){return station!=null?station.running():operation()!=ArisRestEntity.NONE;}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){int fe=station.energy().getAmountAsInt();lo.set(fe&0xffff);hi.set(fe>>>16);int b=station.unitBattery();tier.set(station.unitTier());battery.set(b<0?-1:b*100/ArisEntity.capacityFor(tier()));bound.set(station.bound()?1:0);rescue.set(station.status(p,ArisRestEntity.RESCUE));rebuild.set(station.status(p,ArisRestEntity.REBUILD));operation.set(station.operation());progress.set(station.progress());cooldown.set((station.cooldown()+19)/20);dead.set(station.unitDead()?1:0);var ar=station.loadedUnit();var q=station.dock();unitMode.set(station.unitDead()?1:b<0?0:ar==null?2:ar.level()!=station.getLevel()||ar.distanceToSqr(q.getX()+.5,q.getY(),q.getZ()+.5)>24*24?3:ar.standby()?4:ar.worker()?6:5);}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.owns(sp)&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){if(station==null||!stillValid(p)||!(p instanceof ServerPlayer sp))return false;return switch(id){case 0->station.bind(sp);case 1->station.requestReturn(sp);case 2->station.start(sp,ArisRestEntity.RESCUE);case 3->station.start(sp,ArisRestEntity.REBUILD);case 4->{station.cancel();yield true;}default->false;};}
 @Override public void removed(Player p){super.removed(p);if(station!=null&&p instanceof ServerPlayer sp&&station.owns(sp))station.cancel();}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||running())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var result=stack.copy();if(index<3){if(!moveItemStackTo(stack,3,slots.size(),true))return ItemStack.EMPTY;}else{boolean moved=false;for(int i=0;i<3;i++)if(ArisRestEntity.accepts(i,stack))moved|=moveItemStackTo(stack,i,i+1,false);if(!moved)return ItemStack.EMPTY;}if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,stack);return result;}
}
