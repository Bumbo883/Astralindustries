package dev.astralindustries.aris;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
/** Dedicated owner-bound seed and harvest storage; no adjacent inventory access or chunk tickets. */
public final class ArisFarmEntity extends BlockEntity{
 public static final int ENERGY=50,INTERVAL=20,WIDTH=9;
 public static final int IDLE=0,MOVING=1,HARVESTED=2,NO_CROP=3,SEEDS=4,OUTPUT=5,POWER=6,OWNER=7,UNLOADED=8,MODULE=9,PROTECTED=10,PATH=11,RANGE=12;
 private UUID owner;private int status=IDLE,cursor,harvested;private BlockPos target;
 private final SimpleContainer seeds=new SimpleContainer(9){@Override public void setChanged(){super.setChanged();ArisFarmEntity.this.setChanged();}};
 private final SimpleContainer output=new SimpleContainer(9){@Override public void setChanged(){super.setChanged();ArisFarmEntity.this.setChanged();}};
 public ArisFarmEntity(BlockPos p,BlockState s){super(ArisContent.FARM_ENTITY.get(),p,s);}
 public SimpleContainer seeds(){return seeds;}public SimpleContainer output(){return output;}public int harvested(){return harvested;}public int status(){return status;}
 public boolean owns(ServerPlayer p){return owner!=null&&owner.equals(p.getUUID());}
 public boolean access(ServerPlayer p){if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return false;var u=ArisRegistry.get(l).record(p.getUUID());if(u==null||u.tier()<2||u.dead())return false;if(owner==null){owner=p.getUUID();setChanged();}return owns(p);}
 public static boolean seedItem(ItemStack s){return s.is(Items.WHEAT_SEEDS)||s.is(Items.CARROT)||s.is(Items.POTATO)||s.is(Items.BEETROOT_SEEDS);}
 private static Item seedFor(BlockState s){if(s.is(Blocks.WHEAT))return Items.WHEAT_SEEDS;if(s.is(Blocks.CARROTS))return Items.CARROT;if(s.is(Blocks.POTATOES))return Items.POTATO;if(s.is(Blocks.BEETROOTS))return Items.BEETROOT_SEEDS;return null;}
 public ArisEntity loadedUnit(){if(!(level instanceof ServerLevel l)||owner==null)return null;var u=ArisRegistry.get(l).record(owner);return u!=null&&!u.dead()&&l.getEntity(u.physical()) instanceof ArisEntity ar&&ar.isAlive()&&owner.equals(ar.owner())?ar:null;}
 public boolean active(){var ar=loadedUnit();return ar!=null&&ar.workerAt(worldPosition);}
 public int displayStatus(){if(!active()&&(status==MOVING||status==HARVESTED))return IDLE;return status;}
 public boolean start(ServerPlayer p){if(!owns(p)||!(level instanceof ServerLevel l)||!p.isAlive()||p.isSpectator())return false;var u=ArisRegistry.get(l).record(owner);var ar=loadedUnit();if(u==null||u.tier()<2||!u.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get())){status=MODULE;return false;}if(ar==null){status=OWNER;return false;}if(ar.battery()<ENERGY){status=POWER;return false;}if(ar.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>24*24){status=RANGE;return false;}target=null;status=IDLE;return ar.startWorker(p,this);}
 public boolean stop(ServerPlayer p){if(!owns(p))return false;var ar=loadedUnit();if(ar!=null&&ar.workerAt(worldPosition))ar.standby(true);target=null;status=IDLE;return true;}
 public BlockPos cropPos(int index){Direction f=getBlockState().getValue(ArisFarmBlock.FACING);return worldPosition.relative(f,1+index/9).relative(f.getClockWise(),index%9-4);}
 public boolean includes(BlockPos q){for(int i=0;i<81;i++)if(cropPos(i).equals(q))return true;return false;}
 private int seedSlot(Item item){for(int i=0;i<seeds.getContainerSize();i++)if(seeds.getItem(i).is(item))return i;return -1;}
 private boolean mature(BlockState s){return seedFor(s)!=null&&s.getBlock() instanceof CropBlock crop&&crop.isMaxAge(s);}
 public void pause(int reason,ArisEntity ar){status=reason;target=null;ar.getNavigation().stop();}
 boolean productive(){return status==MOVING||status==HARVESTED;}
 /** At most one operation per worker interval. All candidates stay in the exact front 9x9 layer. */
 void work(ArisEntity ar,ServerPlayer p){
  if(!(level instanceof ServerLevel l)||!owns(p)||!p.getUUID().equals(ar.owner())||!ArisRegistry.get(l).current(p.getUUID(),ar.getUUID())||!ar.workerAt(worldPosition)||!p.isAlive()||p.isSpectator()){pause(OWNER,ar);return;}
  var u=ArisRegistry.get(l).record(owner);if(u==null||u.tier()<2||!u.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get())){pause(MODULE,ar);return;}
  if(ar.battery()<ENERGY){pause(POWER,ar);return;}
  if(p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>24*24||ar.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>24*24){pause(RANGE,ar);return;}
  for(int i=0;i<81;i++)if(!l.isLoaded(cropPos(i))||!l.isLoaded(cropPos(i).below())){pause(UNLOADED,ar);return;}
  if(target!=null&&includes(target)&&mature(l.getBlockState(target))&&seedSlot(seedFor(l.getBlockState(target)))>=0){if(moveOrHarvest(l,p,ar,target))return;target=null;}
  boolean missing=false,unreachable=false;
  for(int attempt=0;attempt<81;attempt++){
   int i=(cursor+attempt)%81;var q=cropPos(i);var state=l.getBlockState(q);if(!mature(state))continue;
   if(seedSlot(seedFor(state))<0){missing=true;continue;}
   target=q;
   if(moveOrHarvest(l,p,ar,q)){cursor=(i+1)%81;return;}
   target=null;unreachable=true;
  }
  pause(unreachable?PATH:missing?SEEDS:NO_CROP,ar);
 }
 private boolean moveOrHarvest(ServerLevel l,ServerPlayer p,ArisEntity ar,BlockPos q){
  if(ar.distanceToSqr(q.getX()+.5,q.getY(),q.getZ()+.5)>4.5){
   var path=ar.getNavigation().createPath(q,1);if(path==null||!path.canReach()||!ar.getNavigation().moveTo(path,1.0))return false;
   status=MOVING;return true;
  }
  ar.getNavigation().stop();var state=l.getBlockState(q);if(!mature(state)||!l.getBlockState(q.below()).is(Blocks.FARMLAND)){target=null;return false;}
  int seed=seedSlot(seedFor(state));if(seed<0){pause(SEEDS,ar);return true;}
  if(!l.mayInteract(p,q)||NeoForge.EVENT_BUS.post(new BreakBlockEvent(l,q,state,p)).isCanceled()){pause(PROTECTED,ar);return true;}
  var drops=Block.getDrops(state,l,q,null,ar,ItemStack.EMPTY);var plan=new SimpleContainer(9);
  for(int i=0;i<9;i++)plan.setItem(i,output.getItem(i).copy());
  for(var drop:drops)if(!plan.addItem(drop.copy()).isEmpty()){pause(OUTPUT,ar);return true;}
  if(!l.getBlockState(q).equals(state)||!seeds.getItem(seed).is(seedFor(state))||ar.battery()<ENERGY){pause(POWER,ar);return true;}
  if(!l.setBlockAndUpdate(q,((CropBlock)state.getBlock()).getStateForAge(0))){pause(PATH,ar);return true;}
  if(!ar.consumeModuleEnergy(p,ENERGY)){l.setBlockAndUpdate(q,state);pause(POWER,ar);return true;}
  seeds.getItem(seed).shrink(1);seeds.setChanged();for(int i=0;i<9;i++)output.setItem(i,plan.getItem(i));output.setChanged();
  harvested++;target=null;status=HARVESTED;setChanged();ar.swing(InteractionHand.MAIN_HAND);l.levelEvent(2001,q,Block.getId(state));return true;
 }
 @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);if(owner!=null)out.store("owner",UUIDUtil.CODEC,owner);out.putInt("harvested",harvested);out.putInt("cursor",cursor);for(int i=0;i<9;i++){out.store("seed"+i,ItemStack.OPTIONAL_CODEC,seeds.getItem(i));out.store("harvest"+i,ItemStack.OPTIONAL_CODEC,output.getItem(i));}}
 @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);owner=in.read("owner",UUIDUtil.CODEC).orElse(null);harvested=Math.max(0,in.getIntOr("harvested",0));cursor=Math.floorMod(in.getIntOr("cursor",0),81);for(int i=0;i<9;i++){seeds.setItem(i,in.read("seed"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));output.setItem(i,in.read("harvest"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));}status=IDLE;target=null;}
 @Override public void preRemoveSideEffects(BlockPos p,BlockState s){super.preRemoveSideEffects(p,s);if(level instanceof ServerLevel l){var ar=loadedUnit();if(ar!=null&&ar.workerAt(p))ar.standby(true);for(var inv:new SimpleContainer[]{seeds,output})for(int i=0;i<9;i++){var stack=inv.removeItemNoUpdate(i);if(!stack.isEmpty())Block.popResource(l,p,stack);}}}
}
