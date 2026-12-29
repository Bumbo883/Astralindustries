package dev.astralindustries.aris;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class ArisControlMenu extends AbstractContainerMenu {
 private final ArisControlEntity station;
 private final Inventory player;
 private final SimpleContainer modules;
 private final DataSlot battery=DataSlot.standalone(),mode=DataSlot.standalone(),tierData=DataSlot.standalone(),humor=DataSlot.standalone(),frequency=DataSlot.standalone(),channel=DataSlot.standalone();
 public ArisControlMenu(int id,Inventory p){this(id,p,null);}
 public ArisControlMenu(int id,Inventory p,ArisControlEntity a){
  super(ArisContent.CONTROL_MENU.get(),id);station=a;player=p;
  modules=a==null?new SimpleContainer(7):a.modules((ServerPlayer)p.player);
  for(int i=0;i<7;i++){int k=i;addSlot(new Slot(modules,i,26+46*i,104){@Override public boolean mayPlace(ItemStack s){return isActive()&&stillValid(player.player)&&accepts(k,s);}@Override public boolean mayPickup(Player p){return isActive()&&stillValid(p);}@Override public boolean isActive(){return k<activeSlots();}@Override public int getMaxStackSize(){return 1;}});}
  addStandardInventorySlots(p,99,176);addDataSlot(battery);addDataSlot(mode);addDataSlot(tierData);addDataSlot(humor);addDataSlot(frequency);addDataSlot(channel);tierData.set(1);battery.set(-1);humor.set(50);frequency.set(2);
 }
 public static boolean accepts(int i,ItemStack s){return i==0?s.is(ArisContent.FUEL_MODULE.get()):i==1?s.is(ArisContent.FLIGHT_MODULE.get()):i==2?s.is(ArisContent.AGRICULTURE_MODULE.get()):i==3?s.is(ArisContent.MISSION_MODULE.get()):i==4?s.is(ArisContent.INDUSTRIAL_MODULE.get()):i==5?s.is(ArisContent.ENERGY_MODULE.get()):i==6&&s.is(ArisContent.RESOURCE_MODULE.get());}
 public int tier(){if(station!=null&&player.player instanceof ServerPlayer p){var u=station.unit(p);return u==null?1:u.tier();}return Math.max(1,tierData.get());}public int activeSlots(){return tier()>=5?7:Math.min(tier()+1,5);}
 public ArisControlEntity station(){return station;}public int battery(){return battery.get();}public int mode(){return mode.get();}public int humor(){return humor.get();}public int frequency(){return frequency.get();}public int channel(){return channel.get();}
 @Override public void broadcastChanges(){if(station!=null&&player.player instanceof ServerPlayer p){var u=station.unit(p);battery.set(u==null||!u.known()||u.dead()?-1:u.battery()*100/u.capacity());mode.set(station.mode(p));tierData.set(u==null?1:u.tier());var pref=ArisPersonalityData.get(p.level()).preferences(p.getUUID());humor.set(pref.humor());frequency.set(pref.frequency());channel.set(pref.channel());}super.broadcastChanges();}
 @Override public boolean stillValid(Player p){return station==null||(p instanceof ServerPlayer sp&&station.owns(sp)&&station.unit(sp)!=null&&!station.isRemoved()&&p.level().getBlockEntity(station.getBlockPos())==station&&p.distanceToSqr(station.getBlockPos().getX()+.5,station.getBlockPos().getY()+.5,station.getBlockPos().getZ()+.5)<=64);}
 @Override public boolean clickMenuButton(Player p,int id){return id>=20&&id<=22&&p instanceof ServerPlayer sp&&station!=null&&stillValid(sp)&&ArisPersonalityData.get(sp.level()).cycle(sp,id-20);}
 @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var result=stack.copy();if(index<7){if(index>=activeSlots()||!moveItemStackTo(stack,7,slots.size(),true))return ItemStack.EMPTY;}else{int target=accepts(0,stack)?0:accepts(1,stack)?1:accepts(2,stack)?2:accepts(3,stack)?3:accepts(4,stack)?4:accepts(5,stack)?5:accepts(6,stack)?6:-1;if(target<0||target>=activeSlots()||!moveItemStackTo(stack,target,target+1,false))return ItemStack.EMPTY;}if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,stack);return result;}
}
