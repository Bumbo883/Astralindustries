package dev.astralindustries.aris;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Personal MK I companion with server-authoritative battery and persistent identity. */
public final class ArisEntity extends PathfinderMob {
 private static final EntityDataAccessor<Boolean> WORKER=SynchedEntityData.defineId(ArisEntity.class,EntityDataSerializers.BOOLEAN);
 private static final EntityDataAccessor<Boolean> STANDBY=SynchedEntityData.defineId(ArisEntity.class,EntityDataSerializers.BOOLEAN);
 public static final int BATTERY_CAPACITY=100000, ACTIVE_COST=5, LOW_BATTERY=20000;
 private static final EntityDataAccessor<Integer> TIER=SynchedEntityData.defineId(ArisEntity.class,EntityDataSerializers.INT);
 private static final EntityDataAccessor<Integer> BATTERY=SynchedEntityData.defineId(ArisEntity.class,EntityDataSerializers.INT);
 public static int capacityFor(int tier){return tier>=5?300000:tier>=4?250000:tier>=3?200000:tier>=2?150000:BATTERY_CAPACITY;}public int tier(){return entityData.get(TIER);}public int capacity(){return capacityFor(tier());} @Override protected Component getTypeName(){return Component.translatable("entity.astral_industries.aris_tier",switch(tier()){case 2->"II";case 3->"III";case 4->"IV";case 5->"V";default->"I";});}public int lowBattery(){return capacity()/5;}
 void setTier(int tier){if(!level().isClientSide()){entityData.set(TIER,Math.clamp(tier,1,5));battery(battery());}}
 private UUID owner; private boolean returning;private net.minecraft.core.BlockPos workerAnchor; public int battery(){return entityData.get(BATTERY);}
 private void battery(int fe){if(!level().isClientSide())entityData.set(BATTERY,Math.clamp(fe,0,capacity()));}
 int acceptCharge(int offered){if(level().isClientSide()||!standby()||!isAlive()||offered<=0)return 0;int taken=Math.min(offered,capacity()-battery());battery(battery()+taken);recordState();if(taken>0&&battery()==capacity()&&level() instanceof ServerLevel l&&owner!=null)ArisPersonalityData.emit(l.getPlayerByUUID(owner),ArisPersonalityData.Event.RECHARGED);return taken;}
 public ArisEntity(EntityType<? extends ArisEntity> type, Level level){super(type,level);setPersistenceRequired();}
 public static AttributeSupplier.Builder attributes(){return createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.24).add(Attributes.FOLLOW_RANGE,24).add(Attributes.KNOCKBACK_RESISTANCE,.15);}
 @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,6));goalSelector.addGoal(2,new RandomLookAroundGoal(this));}
 @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(STANDBY,false);b.define(WORKER,false);b.define(TIER,1);b.define(BATTERY,BATTERY_CAPACITY);}
 public UUID owner(){return owner;}
 // For developer fixtures and future validated assembly, never exposed by items or packets.
 public void bindPrototype(UUID player){if(level().isClientSide()||owner!=null)throw new IllegalStateException("Prototype ownership may be bound once on server");owner=java.util.Objects.requireNonNull(player);}
 public boolean worker(){return entityData.get(WORKER);}public boolean workerAt(net.minecraft.core.BlockPos p){return worker()&&p.equals(workerAnchor);}
 boolean startWorker(net.minecraft.server.level.ServerPlayer p,ArisFarmEntity farm){if(level().isClientSide()||!p.getUUID().equals(owner)||!farm.owns(p)||tier()<2||battery()<ArisFarmEntity.ENERGY||!isAlive())return false;returning=false;standby(false);workerAnchor=farm.getBlockPos().immutable();entityData.set(WORKER,true);getNavigation().stop();recordState();return true;}
 private void clearWorker(){entityData.set(WORKER,false);workerAnchor=null;}
 public boolean standby(){return entityData.get(STANDBY);}
 public void standby(boolean b){if(!level().isClientSide()){entityData.set(STANDBY,b||battery()==0);if(standby()){returning=false;clearWorker();getNavigation().stop();}recordState();}}
 @Override protected void customServerAiStep(ServerLevel level){
  super.customServerAiStep(level); if(owner==null||!ArisRegistry.get(level).current(owner,getUUID())){discard();return;}
  if(tickCount%20==0)recordState();
  var p=level.getPlayerByUUID(owner);
  // Suspend active drain when owner offline/dimension absent; only a loaded, reachable home can override following.
  if(standby()||p==null||!p.isAlive()||p.isSpectator()||!level.isLoaded(p.blockPosition())){getNavigation().stop();return;}
  if(worker()){
   if(workerAnchor==null){standby(true);return;}if(!level.isLoaded(workerAnchor)){getNavigation().stop();return;}if(!(level.getBlockEntity(workerAnchor) instanceof ArisFarmEntity farm)||!(p instanceof net.minecraft.server.level.ServerPlayer sp)||!farm.owns(sp)){standby(true);return;}
   var workerRecord=ArisRegistry.get(level).record(owner);if(workerRecord==null||!workerRecord.agricultureModule().is(ArisContent.AGRICULTURE_MODULE.get())){farm.pause(ArisFarmEntity.MODULE,this);return;}if(p.distanceToSqr(workerAnchor.getX()+.5,workerAnchor.getY()+.5,workerAnchor.getZ()+.5)>24*24||distanceToSqr(workerAnchor.getX()+.5,workerAnchor.getY()+.5,workerAnchor.getZ()+.5)>24*24){farm.pause(ArisFarmEntity.RANGE,this);return;}
   if(battery()<=lowBattery()&&tickCount%10==0){var home=homeStation(level);if(home!=null&&requestHome(home)){clearWorker();recordState();return;}}
   if(tickCount%ArisFarmEntity.INTERVAL==0)farm.work(this,sp);if(worker()&&farm.productive())consumeActiveEnergy(p);return;
  }
  if(tickCount%10==0&&(returning||battery()<=lowBattery())){
   var home=homeStation(level);if(home==null||!requestHome(home)){if(returning)getNavigation().stop();returning=false;}
  }
  if(standby())return;
  if(!returning&&distanceToSqr(p)>24*24){getNavigation().stop();return;}
  if(!consumeActiveEnergy(p)||returning)return;
  if(tickCount%10!=0)return;
  if(distanceToSqr(p)<2.3*2.3){getNavigation().stop();return;}
  getNavigation().moveTo(p,1.0);
 }
 public boolean returningHome(){return returning;}
 boolean consumeModuleEnergy(Player p,int cost){if(level().isClientSide()||standby()||returning||!p.getUUID().equals(owner)||cost<=0||battery()<cost)return false;int previous=battery();battery(previous-cost);recordState();if(previous>lowBattery()&&battery()<=lowBattery()){p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_low_battery"));ArisPersonalityData.emit(p,ArisPersonalityData.Event.LOW);}if(battery()==0){standby(true);p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_empty"));}return true;}
 boolean consumeActiveEnergy(Player p){
  if(level().isClientSide()||standby()||!p.getUUID().equals(owner))return false;
  int previous=battery();battery(previous-ACTIVE_COST);recordState();
  if(previous>lowBattery()&&battery()<=lowBattery()){p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_low_battery"));ArisPersonalityData.emit(p,ArisPersonalityData.Event.LOW);}
  if(battery()==0){standby(true);p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_empty"));return false;}
  return true;
 }
 @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
  if(owner==null||!owner.equals(p.getUUID()))return InteractionResult.PASS;
  if(level() instanceof ServerLevel l&&!ArisRegistry.get(l).current(owner,getUUID()))return InteractionResult.PASS;
  if(!level().isClientSide()){if(p.isShiftKeyDown()){p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_battery",battery(),capacity(),Component.translatable("message.astral_industries.aris_mode_"+(standby()?"standby":worker()?"worker":"companion"))));}else if(battery()==0){p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_empty"));}else{standby(!standby());p.sendOverlayMessage(Component.translatable("message.astral_industries.aris_"+(standby()?"standby":"companion")));ArisPersonalityData.emit(p,standby()?ArisPersonalityData.Event.STANDBY:ArisPersonalityData.Event.COMPANION);}}
  return InteractionResult.SUCCESS;
 }
 @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);if(owner!=null)out.store("owner",UUIDUtil.CODEC,owner);out.putBoolean("standby",standby());out.putInt("battery",battery());out.putInt("tier",tier());if(worker()&&workerAnchor!=null)out.store("workerAnchor",net.minecraft.core.BlockPos.CODEC,workerAnchor);}
 @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);owner=in.read("owner",UUIDUtil.CODEC).orElse(null);setTier(in.getIntOr("tier",1));battery(in.getIntOr("battery",BATTERY_CAPACITY));standby(in.getBooleanOr("standby",false));workerAnchor=in.read("workerAnchor",net.minecraft.core.BlockPos.CODEC).orElse(null);entityData.set(WORKER,!standby()&&tier()>=2&&workerAnchor!=null);}
 void recordState(){if(owner!=null&&level() instanceof ServerLevel l)ArisRegistry.get(l).snapshot(this,false);}
 void restoreState(int charge,float health){battery(charge);setHealth(Math.clamp(health,1,getMaxHealth()));standby(true);}
 @Override public void remove(net.minecraft.world.entity.Entity.RemovalReason reason){if(owner!=null&&level() instanceof ServerLevel l)ArisRegistry.get(l).snapshot(this,reason==net.minecraft.world.entity.Entity.RemovalReason.KILLED&&isDeadOrDying());super.remove(reason);}
 private ArisRestEntity homeStation(ServerLevel l){if(l.dimension()!=Level.OVERWORLD||owner==null)return null;var u=ArisRegistry.get(l).record(owner);if(u==null||u.home().isEmpty())return null;var q=u.home().get();return l.isLoaded(q)&&l.getBlockEntity(q) instanceof ArisRestEntity rest&&rest.bound()?rest:null;}
 boolean requestHome(ArisRestEntity rest){
  if(!(level() instanceof ServerLevel l)||homeStation(l)!=rest||battery()<=0||!isAlive())return false;
  var q=rest.dock();double d=distanceToSqr(q.getX()+.5,q.getY(),q.getZ()+.5);if(d>24*24)return false;
  if(d<2.25){standby(true);return true;}
  // Do not use force-loading or bypass walls. A failed path is not an emergency teleport.
  if(!rest.safeDock())return false;
  var path=getNavigation().createPath(q,0);if(path==null||!path.canReach())return false;
  clearWorker();standby(false);returning=getNavigation().moveTo(path,1.0);return returning;
 }
}
