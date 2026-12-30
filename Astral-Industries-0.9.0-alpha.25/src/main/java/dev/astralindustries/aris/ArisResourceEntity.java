package dev.astralindustries.aris;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import dev.astralindustries.industrial.MachineEntity;
/** Dedicated source and sink; only the machine on the front face may be supplied. No independent inventory scans. */
public final class ArisResourceEntity extends BlockEntity{
 public static final int FE=25,INTERVAL=20;
 public static final int IDLE=0,MOVED_IN=1,MOVED_OUT=2,NO_SUPPLY=3,OUTPUT_FULL=4,POWER=5,UNAVAILABLE=6,TARGET=7,PROTECTED=8,QUOTA=9,MODULE=10;
 private UUID owner;private boolean enabled,ports;private int status=IDLE,minimum=4,maximum=8,moved,clock;private final boolean[] replenishing=new boolean[2];
 private final SimpleContainer supply=new SimpleContainer(9){@Override public void setChanged(){super.setChanged();ArisResourceEntity.this.setChanged();}};
 private final SimpleContainer output=new SimpleContainer(9){@Override public void setChanged(){super.setChanged();ArisResourceEntity.this.setChanged();}};
 public ArisResourceEntity(BlockPos p,BlockState s){super(ArisContent.RESOURCE_ENTITY.get(),p,s);}
 public SimpleContainer supply(){return supply;}public SimpleContainer output(){return output;}public int minimum(){return minimum;}public int maximum(){return maximum;}public int moved(){return moved;}public int status(){return status;}public boolean enabled(){return enabled;}public boolean ports(){return ports;}
 public void recordOwner(ServerPlayer p){if(owner==null&&level instanceof ServerLevel l&&p.level()==l){owner=p.getUUID();setChanged();}}
 public boolean owns(ServerPlayer p){return owner!=null&&owner.equals(p.getUUID());}
 public BlockPos targetPos(){return worldPosition.relative(getBlockState().getValue(ArisResourceBlock.FACING));}
 public MachineEntity target(){if(!(level instanceof ServerLevel l)||!l.isLoaded(targetPos()))return null;return l.getBlockEntity(targetPos()) instanceof MachineEntity m&&m.industrialSupported()?m:null;}
 public boolean access(ServerPlayer p){if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD||!owns(p)||!l.mayInteract(p,worldPosition))return false;var u=ArisRegistry.get(l).record(p.getUUID());return u!=null&&u.tier()>=5&&!u.dead();}
 public boolean toggle(ServerPlayer p){if(!access(p))return false;if(!enabled&&!ArisRegistry.get(p.level()).record(p.getUUID()).resourceModule().is(ArisContent.RESOURCE_MODULE.get()))return false;enabled=!enabled;status=IDLE;setChanged();return true;}
 public boolean togglePorts(ServerPlayer p){if(!access(p))return false;ports=!ports;setChanged();if(level!=null){level.invalidateCapabilities(worldPosition);level.updateNeighborsAt(worldPosition,getBlockState().getBlock());}return true;}
 private boolean inputFace(net.minecraft.core.Direction side){return side==net.minecraft.core.Direction.UP||side==getBlockState().getValue(ArisResourceBlock.FACING).getOpposite();}
 private boolean outputFace(net.minecraft.core.Direction side){return side!=null&&side!=net.minecraft.core.Direction.UP&&side!=getBlockState().getValue(ArisResourceBlock.FACING)&&side!=getBlockState().getValue(ArisResourceBlock.FACING).getOpposite();}
 // Wrappers remain valid only while their original side role is enabled; existing
 // inventory guards also protect wrappers retained by an external capability cache.
 private final java.util.EnumMap<net.minecraft.core.Direction,net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource>> inputPorts=new java.util.EnumMap<>(net.minecraft.core.Direction.class),outputPorts=new java.util.EnumMap<>(net.minecraft.core.Direction.class);
 public net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource> port(net.minecraft.core.Direction side){
  if(!ports||isRemoved()||side==null)return null;
  var handlers=inputFace(side)?inputPorts:outputFace(side)?outputPorts:null;
  return handlers==null?null:handlers.computeIfAbsent(side,d->new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(portInventory(d),d));
 }
 private net.minecraft.world.WorldlyContainer portInventory(net.minecraft.core.Direction boundSide){final boolean inputPort=inputFace(boundSide);return new net.minecraft.world.WorldlyContainer(){
  private final int[] input={0,1,2,3,4,5,6,7,8},out={9,10,11,12,13,14,15,16,17},none={};
  private boolean available(){return ports&&!ArisResourceEntity.this.isRemoved()&&level!=null&&(inputPort?inputFace(boundSide):outputFace(boundSide));}
  private SimpleContainer inv(int slot){return slot<9?supply:output;}
  private int i(int slot){return slot%9;}
  @Override public int[] getSlotsForFace(net.minecraft.core.Direction side){return side!=boundSide?none:inputPort?input:out;}
  @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,net.minecraft.core.Direction side){return available()&&slot<9&&inputFace(side);}
  @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,net.minecraft.core.Direction side){return available()&&slot>=9&&outputFace(side);}
  @Override public int getContainerSize(){return 18;}
  @Override public boolean isEmpty(){return !available()||supply.isEmpty()&&output.isEmpty();}
  @Override public ItemStack getItem(int slot){return available()?inv(slot).getItem(i(slot)):ItemStack.EMPTY;}
  @Override public ItemStack removeItem(int slot,int count){return available()?inv(slot).removeItem(i(slot),count):ItemStack.EMPTY;}
  @Override public ItemStack removeItemNoUpdate(int slot){return available()?inv(slot).removeItemNoUpdate(i(slot)):ItemStack.EMPTY;}
  @Override public void setItem(int slot,ItemStack stack){if(available())inv(slot).setItem(i(slot),stack);}
  @Override public void setChanged(){ArisResourceEntity.this.setChanged();}
  @Override public boolean stillValid(net.minecraft.world.entity.player.Player player){return player instanceof ServerPlayer sp&&access(sp);}
  @Override public boolean canPlaceItem(int slot,ItemStack stack){return available()&&slot<9;}
  @Override public boolean canTakeItem(net.minecraft.world.Container target,int slot,ItemStack stack){return available()&&slot>=9;}
  @Override public void clearContent(){if(available()){supply.clearContent();output.clearContent();}}
 };}
 public boolean cycleMin(ServerPlayer p){if(!access(p))return false;minimum=minimum==4?8:minimum==8?16:minimum==16?32:4;if(minimum>maximum)maximum=minimum;java.util.Arrays.fill(replenishing,false);setChanged();return true;}
 public boolean cycleMax(ServerPlayer p){if(!access(p))return false;maximum=maximum==4?8:maximum==8?16:maximum==16?32:4;if(maximum<minimum)minimum=maximum;java.util.Arrays.fill(replenishing,false);setChanged();return true;}
 public void tick(){if(!(level instanceof ServerLevel l)||++clock<INTERVAL)return;clock=0;if(!enabled){status=IDLE;return;}if(owner==null){status=UNAVAILABLE;return;}var p=l.getPlayerByUUID(owner);if(!(p instanceof ServerPlayer sp)||!sp.isAlive()||sp.isSpectator()){status=UNAVAILABLE;return;}var m=target();if(m==null||!m.managementOwnedBy(sp)){status=TARGET;return;}if(!l.mayInteract(sp,worldPosition)||!l.mayInteract(sp,targetPos())){status=PROTECTED;return;}
  var state=ArisModuleTasks.managementState(l,sp,worldPosition,5,ArisContent.RESOURCE_MODULE.get(),FE);
  if(state!=ArisModuleTasks.State.READY||ArisModuleTasks.managementState(l,sp,targetPos(),5,ArisContent.RESOURCE_MODULE.get(),FE)!=ArisModuleTasks.State.READY){status=state==ArisModuleTasks.State.ENERGY?POWER:state==ArisModuleTasks.State.NO_MODULE?MODULE:UNAVAILABLE;return;}
  var inv=m.inventory();int out=m.resourceOutputSlot();var product=inv.getItem(out);
  if(!product.isEmpty()){
   int dest=-1;for(int i=0;i<9;i++){var stack=output.getItem(i);if(!stack.isEmpty()&&ItemStack.isSameItemSameComponents(stack,product)&&stack.getCount()<stack.getMaxStackSize()){dest=i;break;}if(dest<0&&stack.isEmpty())dest=i;}
   if(dest<0){status=OUTPUT_FULL;return;}if(!ArisModuleTasks.spendManagement(l,sp,worldPosition,5,ArisContent.RESOURCE_MODULE.get(),FE)){status=POWER;return;}
   var one=inv.removeItem(out,1);var dst=output.getItem(dest);if(dst.isEmpty())output.setItem(dest,one);else{dst.grow(1);output.setChanged();}inv.setChanged();moved++;status=MOVED_OUT;setChanged();return;
  }
  boolean need=false;
  for(int slot=0;slot<m.resourceInputSlots();slot++){
   var current=inv.getItem(slot);int count=current.getCount();if(count<minimum)replenishing[slot]=true;if(count>=maximum)replenishing[slot]=false;if(!replenishing[slot])continue;need=true;
   for(int i=0;i<9;i++){var src=supply.getItem(i);if(src.isEmpty()||!m.resourceAccepts(slot,src)||!current.isEmpty()&&!ItemStack.isSameItemSameComponents(src,current)||count>=Math.min(maximum,src.getMaxStackSize()))continue;
    if(!ArisModuleTasks.spendManagement(l,sp,worldPosition,5,ArisContent.RESOURCE_MODULE.get(),FE)){status=POWER;return;}
    var one=supply.removeItem(i,1);if(current.isEmpty())inv.setItem(slot,one);else{current.grow(1);inv.setChanged();}moved++;status=MOVED_IN;setChanged();return;
   }
  }
  status=need?NO_SUPPLY:QUOTA;
 }
 @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);if(owner!=null)out.store("owner",UUIDUtil.CODEC,owner);out.putBoolean("enabled",enabled);out.putBoolean("ports",ports);out.putInt("min",minimum);out.putInt("max",maximum);out.putInt("count",moved);for(int i=0;i<2;i++)out.putBoolean("refill"+i,replenishing[i]);for(int i=0;i<9;i++){out.store("supply"+i,ItemStack.OPTIONAL_CODEC,supply.getItem(i));out.store("output"+i,ItemStack.OPTIONAL_CODEC,output.getItem(i));}}
 private int quota(int x,int fallback){return x==4||x==8||x==16||x==32?x:fallback;}
 @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);owner=in.read("owner",UUIDUtil.CODEC).orElse(null);enabled=owner!=null&&in.getBooleanOr("enabled",false);ports=owner!=null&&in.getBooleanOr("ports",false);minimum=quota(in.getIntOr("min",4),4);maximum=Math.max(minimum,quota(in.getIntOr("max",8),8));moved=Math.max(0,in.getIntOr("count",0));for(int i=0;i<2;i++)replenishing[i]=in.getBooleanOr("refill"+i,false);for(int i=0;i<9;i++){supply.setItem(i,in.read("supply"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));output.setItem(i,in.read("output"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));}status=IDLE;}
 @Override public void preRemoveSideEffects(BlockPos pos,BlockState s){super.preRemoveSideEffects(pos,s);if(level instanceof ServerLevel l){for(var inv:new SimpleContainer[]{supply,output})for(int i=0;i<9;i++){var stack=inv.removeItemNoUpdate(i);if(!stack.isEmpty())Block.popResource(l,pos,stack);}}}
}