package dev.astralindustries.aris;
import dev.astralindustries.registry.AstralContent;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
public final class ArisRestEntity extends BlockEntity {
 public static final int CAPACITY=8000000,CHARGE_RATE=1000,RESCUE_COST=500000,REBUILD_COST=4000000,RESCUE_TICKS=200,REBUILD_TICKS=600,COOLDOWN=2400;
 public static final int NONE=0,RESCUE=1,REBUILD=2;
 public static final int OK=0,NO_UNIT=1,NOT_HOME=2,WAIT=3,NOT_ELIGIBLE=4,POWER=5,MATERIAL=6,SPACE=7,BUSY=8;
 private UUID owner;
 private int operation,progress;
 private final SimpleContainer inputs=new SimpleContainer(3){@Override public void setChanged(){super.setChanged();ArisRestEntity.this.setChanged();}};
 private final SimpleEnergyHandler energy=new SimpleEnergyHandler(CAPACITY,1000,0){@Override protected void onEnergyChanged(int old){setChanged();}};
 public ArisRestEntity(BlockPos pos,BlockState state){super(ArisContent.REST_ENTITY.get(),pos,state);}
 public SimpleContainer inputs(){return inputs;}public SimpleEnergyHandler energy(){return energy;}public int operation(){return operation;}public int progress(){return progress;}
 public boolean owns(ServerPlayer p){return p.getUUID().equals(owner);}
 public boolean access(ServerPlayer p){if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD||ArisRegistry.get(l).record(p.getUUID())==null)return false;if(owner==null){owner=p.getUUID();setChanged();}return owns(p);}
 public boolean bound(){return level instanceof ServerLevel l&&owner!=null&&ArisRegistry.get(l).record(owner)!=null&&ArisRegistry.get(l).record(owner).home().filter(worldPosition::equals).isPresent();}
 public boolean bind(ServerPlayer p){return owns(p)&&!running()&&level instanceof ServerLevel l&&l.dimension()==Level.OVERWORLD&&ArisRegistry.get(l).setHome(owner,worldPosition);}
 public boolean running(){return operation!=NONE;}
 public BlockPos dock(){return worldPosition.relative(getBlockState().getValue(ArisRestBlock.FACING));}
 public boolean safeDock(){if(!(level instanceof ServerLevel l))return false;var q=dock();return l.isLoaded(q)&&l.isLoaded(q.above())&&l.isLoaded(q.below())&&l.getFluidState(q).isEmpty()&&l.getFluidState(q.above()).isEmpty()&&l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP)&&l.noCollision(area());}
 private AABB area(){var q=dock();return new AABB(q.getX()+.125,q.getY(),q.getZ()+.125,q.getX()+.875,q.getY()+1.25,q.getZ()+.875);}
 private boolean clearDock(){return safeDock()&&level.getEntities(null,area()).isEmpty();}
 public ArisEntity loadedUnit(){if(!(level instanceof ServerLevel l)||owner==null)return null;var u=ArisRegistry.get(l).record(owner);if(u==null)return null;for(var world:l.getServer().getAllLevels())if(world.getEntity(u.physical()) instanceof ArisEntity ar&&owner.equals(ar.owner())&&!ar.isRemoved())return ar;return null;}
 private ArisEntity loadedUnitHere(ServerLevel world){
  if(owner==null)return null;
  var u=ArisRegistry.get(world).record(owner);
  if(u==null)return null;
  return world.getEntity(u.physical()) instanceof ArisEntity ar&&owner.equals(ar.owner())&&!ar.isRemoved()?ar:null;
 }
 public int unitTier(){if(!(level instanceof ServerLevel l)||owner==null)return 1;var u=ArisRegistry.get(l).record(owner);return u==null?1:u.tier();}
 public int unitBattery(){if(!(level instanceof ServerLevel l)||owner==null)return -1;var u=ArisRegistry.get(l).record(owner);if(u==null||!u.known()||u.dead())return -1;return u.battery();}
 public int cooldown(){if(!(level instanceof ServerLevel l)||owner==null)return 0;var u=ArisRegistry.get(l).record(owner);return u==null?0:(int)Math.clamp(u.readyAt()-l.getServer().overworld().getGameTime(),0,COOLDOWN);}
 public boolean unitDead(){return level instanceof ServerLevel l&&owner!=null&&ArisRegistry.get(l).record(owner)!=null&&ArisRegistry.get(l).record(owner).dead();}
 public static boolean accepts(int i,ItemStack s){return switch(i){case 0->s.is(AstralContent.STRUCTURAL_ALLOY_PLATE.get());case 1->s.is(AstralContent.ADVANCED_CIRCUIT.get());case 2->s.is(AstralContent.AEROSPACE_PLATE.get());default->false;};}
 public static int count(int slot){return slot==0?4:2;}
 private boolean materials(){for(int i=0;i<3;i++)if(!accepts(i,inputs.getItem(i))||inputs.getItem(i).getCount()<count(i))return false;return true;}
 public int status(ServerPlayer p,int kind){
  if(!owns(p)||!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return NO_UNIT;
  var registry=ArisRegistry.get(l);var u=registry.record(owner);if(u==null||!u.known())return NO_UNIT;
  if(!bound())return NOT_HOME;if(cooldown()>0)return WAIT;
  var ar=loadedUnit();
  if(kind==RESCUE){if(u.dead()||u.health()<=0||ar!=null&&!ar.isAlive())return NOT_ELIGIBLE;if(ar!=null&&ar.level()==l){double distance=ar.distanceToSqr(dock().getX()+.5,dock().getY(),dock().getZ()+.5);if(distance<=9||ar.battery()>0&&distance<=24*24)return NOT_ELIGIBLE;}}
  else if(kind==REBUILD){if(!u.dead()||ar!=null)return NOT_ELIGIBLE;}
  else return NOT_ELIGIBLE;
  if(energy.getAmountAsInt()<(kind==RESCUE?RESCUE_COST:REBUILD_COST))return POWER;
  if(kind==REBUILD&&!materials())return MATERIAL;
  if(!clearDock())return SPACE;
  return OK;
 }
 public boolean start(ServerPlayer p,int kind){if(running()||status(p,kind)!=OK)return false;operation=kind;progress=0;setChanged();return true;}
 public void cancel(){operation=NONE;progress=0;setChanged();}
 public boolean requestReturn(ServerPlayer p){var ar=loadedUnit();return owns(p)&&bound()&&!running()&&ar!=null&&ar.level()==level&&ar.requestHome(this);}
 public int chargeUnit(){
  if(running()||!bound()||energy.getAmountAsInt()<=0||!(level instanceof ServerLevel l))return 0;var ar=loadedUnitHere(l);if(ar==null||ar.level()!=level||ar.distanceToSqr(dock().getX()+.5,dock().getY(),dock().getZ()+.5)>9)return 0;
  int moved=ar.acceptCharge(Math.min(CHARGE_RATE,energy.getAmountAsInt()));if(moved>0)energy.set(energy.getAmountAsInt()-moved);return moved;
 }
 public void tick(){
  if(!(level instanceof ServerLevel l))return;if(!running()){chargeUnit();return;}
  var p=l.getPlayerByUUID(owner);
  if(!(p instanceof ServerPlayer sp)||!sp.isAlive()||!(p.containerMenu instanceof ArisRestMenu m)||m.station()!=this||!m.stillValid(sp)||status(sp,operation)!=OK){cancel();return;}
  if(++progress<(operation==RESCUE?RESCUE_TICKS:REBUILD_TICKS))return;
  if(!complete(sp,l))cancel();
 }
 boolean complete(ServerPlayer p,ServerLevel l){
  int kind=operation;if(status(p,kind)!=OK)return false;var registry=ArisRegistry.get(l);var old=loadedUnit();if(old!=null)registry.snapshot(old,false);var expected=registry.record(owner);
  if(expected==null||expected.dead()!=(kind==REBUILD))return false;
  var robot=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);if(robot==null)return false;
  robot.bindPrototype(owner);robot.setTier(expected.tier());robot.setPos(dock().getX()+.5,dock().getY(),dock().getZ()+.5);robot.restoreState(kind==REBUILD?expected.capacity():expected.battery(),kind==REBUILD?robot.getMaxHealth():expected.health());
  if(!registry.replace(owner,expected,robot,l.getServer().overworld().getGameTime()+COOLDOWN))return false;
  if(!l.addFreshEntity(robot)){registry.revertReplacement(owner,robot.getUUID(),expected);return false;}
  // Exactly one current token from the successful spawn; prior loaded or later loaded physical representation is invalid.
  if(old!=null)old.discard();
  energy.set(energy.getAmountAsInt()-(kind==RESCUE?RESCUE_COST:REBUILD_COST));
  if(kind==REBUILD)for(int i=0;i<3;i++)inputs.getItem(i).shrink(count(i));inputs.setChanged();cancel();
  p.sendSystemMessage(Component.translatable("message.astral_industries.aris_rest_complete",expected.logical().toString()));return true;
 }
 /** Portable charge only. Ownership, inventories and operation state remain block/world data. */
 @Override protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter input){
  super.applyImplicitComponents(input);
  Integer charge=input.get(ArisContent.STATION_ENERGY.get());
  if(charge!=null)energy.set(Math.clamp(charge,0,CAPACITY));
 }
 @Override protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder){
  super.collectImplicitComponents(builder);
  if(energy.getAmountAsInt()>0)builder.set(ArisContent.STATION_ENERGY.get(),energy.getAmountAsInt());
 }
 @Override public void removeComponentsFromTag(ValueOutput output){
  super.removeComponentsFromTag(output);
  output.discard("energy");
 }
 @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);if(owner!=null)out.store("owner",UUIDUtil.CODEC,owner);out.putInt("energy",energy.getAmountAsInt());for(int i=0;i<3;i++)out.store("input"+i,ItemStack.OPTIONAL_CODEC,inputs.getItem(i));}
 @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);owner=in.read("owner",UUIDUtil.CODEC).orElse(null);energy.set(Math.clamp(in.getIntOr("energy",0),0,CAPACITY));for(int i=0;i<3;i++)inputs.setItem(i,in.read("input"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));operation=NONE;progress=0;}
 @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){super.preRemoveSideEffects(pos,state);if(level instanceof ServerLevel l){if(owner!=null)ArisRegistry.get(l).clearHome(owner,pos);for(int i=0;i<3;i++){var item=inputs.removeItemNoUpdate(i);if(!item.isEmpty())Block.popResource(l,pos,item);}}}
}

