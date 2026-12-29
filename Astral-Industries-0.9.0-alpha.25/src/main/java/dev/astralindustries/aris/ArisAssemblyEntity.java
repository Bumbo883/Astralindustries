package dev.astralindustries.aris;
import java.util.*;
import net.minecraft.core.BlockPos;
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
import dev.astralindustries.eventide.*;
import dev.astralindustries.registry.AstralContent;
public final class ArisAssemblyEntity extends BlockEntity {
 public static final int COST=20000,TICKS=200,CAPACITY=2000000;
 public static final int READY=0,SPACE=1,PIECES=2,POWER=3,OWNED=4,EARTH=5,BUSY=6,DONE=7;
 public static final int UPGRADE_COST=200000,UPGRADE_TICKS=400; public static int upgradeCost(int tier){return tier>=4?1600000:tier>=3?800000:tier>=2?400000:UPGRADE_COST;} public static int upgradeTicks(int tier){return tier>=4?1000:tier>=3?800:tier>=2?600:UPGRADE_TICKS;}
 public static final int U_READY=0,U_NO_UNIT=1,U_TIER=2,U_NEARBY=3,U_MATERIAL=4,U_POWER=5,U_EARTH=6,U_BUSY=7;
 private boolean upgrading;private int upgradeProgress;
 private final SimpleContainer upgradeInputs=new SimpleContainer(4){@Override public void setChanged(){super.setChanged();ArisAssemblyEntity.this.setChanged();}};
 public SimpleContainer upgradeInputs(){return upgradeInputs;}public boolean upgrading(){return upgrading;}public int upgradeProgress(){return upgradeProgress;}
 public static boolean upgradeAccepts(int i,ItemStack s){return switch(i){case 0->s.is(EventideContent.NEURAL_FRAGMENT.get())||s.is(EventideContent.NAVIGATION_FRAGMENT.get())||s.is(EventideContent.INDUSTRIAL_FRAGMENT.get())||s.is(EventideContent.ENERGY_FRAGMENT.get());case 1->s.is(AstralContent.AEROSPACE_PLATE.get());case 2->s.is(AstralContent.ADVANCED_CIRCUIT.get());case 3->s.is(AstralContent.STRUCTURAL_ALLOY_PLATE.get());default->false;};}
 public static int upgradeCount(int i){return upgradeCount(i,1);} public static int upgradeCount(int i,int tier){return i==0?1:i==1?(tier>=4?10:tier>=3?8:tier>=2?6:4):(tier>=4?8:tier>=3?6:tier>=2?4:2);}
 public int upgradeStatus(ServerPlayer p){
  if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return U_EARTH;
  if(!owner(p)||running)return U_BUSY;var u=ArisRegistry.get(l).record(p.getUUID());if(u==null||u.dead())return U_NO_UNIT;if(u.tier()>=5)return U_TIER;
  var ar=nearbyUnit(p.getUUID());if(ar==null||!ar.standby()||ar.tier()!=u.tier())return U_NEARBY;
  var data=EventideExpeditionData.get(l);if(!(u.tier()==1?data.validNeural(p.getUUID(),upgradeInputs.getItem(0)):(u.tier()==2?data.validNavigation(p.getUUID(),upgradeInputs.getItem(0)):(u.tier()==3?data.validIndustrial(p.getUUID(),upgradeInputs.getItem(0)):data.validEnergy(p.getUUID(),upgradeInputs.getItem(0))))))return U_MATERIAL;
  for(int i=0;i<4;i++)if(!upgradeAccepts(i,upgradeInputs.getItem(i))||upgradeInputs.getItem(i).getCount()<upgradeCount(i,u.tier()))return U_MATERIAL;
  return energy.getAmountAsInt()>=upgradeCost(u.tier())?U_READY:U_POWER;
 }
 public boolean startUpgrade(ServerPlayer p){if(upgrading||upgradeStatus(p)!=U_READY)return false;upgrading=true;upgradeProgress=0;setChanged();return true;}
 public void cancelUpgrade(){upgrading=false;upgradeProgress=0;setChanged();}
 private void tickUpgrade(ServerLevel l){var p=l.getPlayerByUUID(holder);if(!(p instanceof ServerPlayer sp)||!sp.isAlive()||!(sp.containerMenu instanceof ArisUpgradeMenu m)||m.station()!=this||!m.stillValid(sp)||upgradeStatus(sp)!=U_READY){cancelUpgrade();return;}if(++upgradeProgress<upgradeTicks(ArisRegistry.get(l).record(sp.getUUID()).tier()))return;if(!completeUpgrade(sp,l))cancelUpgrade();}
 boolean completeUpgrade(ServerPlayer p,ServerLevel l){if(upgradeStatus(p)!=U_READY)return false;var ar=nearbyUnit(p.getUUID());int prior=ArisRegistry.get(l).record(p.getUUID()).tier();if(ar==null||!ArisRegistry.get(l).upgrade(p.getUUID(),ar))return false;
  // Same physical unit; all resources and serial were checked on this server thread before commit.
  if(prior==1)EventideExpeditionData.get(l).consumeNeural(p.getUUID());else if(prior==2)EventideExpeditionData.get(l).consumeNavigation(p.getUUID());else if(prior==3)EventideExpeditionData.get(l).consumeIndustrial(p.getUUID());else EventideExpeditionData.get(l).consumeEnergy(p.getUUID());for(int i=0;i<4;i++)upgradeInputs.getItem(i).shrink(upgradeCount(i,prior));upgradeInputs.setChanged();energy.set(energy.getAmountAsInt()-upgradeCost(prior));cancelUpgrade();p.sendSystemMessage(Component.translatable(prior==1?"message.astral_industries.aris_upgraded":prior==2?"message.astral_industries.aris_upgraded_mk3":prior==3?"message.astral_industries.aris_upgraded_mk4":"message.astral_industries.aris_upgraded_mk5"));ArisPersonalityData.emit(p,ArisPersonalityData.Event.UPGRADED);return true;
 }

 private UUID holder;
 private int progress;
 private boolean running;
 private final SimpleContainer inputs=new SimpleContainer(7){@Override public void setChanged(){super.setChanged();ArisAssemblyEntity.this.setChanged();}};
 private final SimpleEnergyHandler energy=new SimpleEnergyHandler(CAPACITY,1000,0){@Override protected void onEnergyChanged(int old){setChanged();}};
 public ArisAssemblyEntity(BlockPos pos,BlockState state){super(ArisContent.STATION_ENTITY.get(),pos,state);}
 public SimpleContainer inputs(){return inputs;}
 public SimpleEnergyHandler energy(){return energy;}
 public int progress(){return progress;}
 public boolean running(){return running;}
 public boolean available(ServerPlayer p){if(holder==null||holder.equals(p.getUUID())||(!running&&!upgrading&&inputs.isEmpty()&&upgradeInputs.isEmpty())){holder=p.getUUID();setChanged();return true;}return false;}
 public boolean owner(ServerPlayer p){return p.getUUID().equals(holder);}
 public static boolean accepts(int i,ItemStack s){return i<5?s.is(EventideContent.part(i)):i==5?s.is(AstralContent.ADVANCED_CIRCUIT.get()):s.is(AstralContent.STRUCTURAL_ALLOY_PLATE.get());}
 private AABB area(){return new AABB(worldPosition.getX()+.125,worldPosition.getY()+1,worldPosition.getZ()+.125,worldPosition.getX()+.875,worldPosition.getY()+2.25,worldPosition.getZ()+.875);}
 public int status(ServerPlayer p){
  if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return EARTH;
  if(!owner(p))return BUSY;
  if(ArisRegistry.get(l).unit(p.getUUID())!=null)return OWNED;
  var data=EventideExpeditionData.get(l);
  for(int i=0;i<5;i++)if(inputs.getItem(i).getCount()!=1||!data.valid(p.getUUID(),i,inputs.getItem(i)))return PIECES;
  for(int i=5;i<7;i++)if(!accepts(i,inputs.getItem(i))||inputs.getItem(i).getCount()<2)return PIECES;
  if(energy.getAmountAsInt()<COST)return POWER;
  if(!l.isLoaded(worldPosition.above(2))||!l.noCollision(area())||!l.getEntities(null,area()).isEmpty()||!l.getFluidState(worldPosition.above()).isEmpty())return SPACE;
  return READY;
 }
 public boolean start(ServerPlayer p){if(running||upgrading||status(p)!=READY)return false;running=true;progress=0;setChanged();return true;}
 public void cancel(){running=false;progress=0;setChanged();}
 public static final int CHARGE_RATE=1000;
 ArisEntity nearbyUnit(UUID player){if(!(level instanceof ServerLevel l)||player==null||l.dimension()!=Level.OVERWORLD)return null;var id=ArisRegistry.get(l).unit(player);if(id==null||!(l.getEntity(id) instanceof ArisEntity ar)||!ar.isAlive()||!player.equals(ar.owner())||ar.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>9)return null;return ar;}
 int chargeUnit(){if(running||upgrading||energy.getAmountAsInt()<=0)return 0;var ar=nearbyUnit(holder);if(ar==null)return 0;int moved=ar.acceptCharge(Math.min(CHARGE_RATE,energy.getAmountAsInt()));if(moved>0)energy.set(energy.getAmountAsInt()-moved);return moved;}
 public void tick(){
  if(upgrading&&level instanceof ServerLevel world){tickUpgrade(world);return;}
  if(!running){if(level instanceof ServerLevel wol&&holder!=null&&wol.getPlayerByUUID(holder) instanceof ServerPlayer sp&&sp.containerMenu instanceof ArisUpgradeMenu m&&m.station()==this)return;chargeUnit();return;}
  if(!running||!(level instanceof ServerLevel l))return;
  var p=l.getPlayerByUUID(holder);
  if(!(p instanceof ServerPlayer sp)||!sp.isAlive()||!(sp.containerMenu instanceof ArisAssemblyMenu m)||m.station()!=this||!m.stillValid(sp)||status(sp)!=READY){cancel();return;}
  if(++progress<TICKS)return;
  if(!complete(sp,l))cancel();
 }
 private boolean complete(ServerPlayer p,ServerLevel l){
  if(status(p)!=READY)return false;
  var robot=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);if(robot==null)return false;
  robot.bindPrototype(p.getUUID());robot.setPos(worldPosition.getX()+.5,worldPosition.getY()+1,worldPosition.getZ()+.5);
  var registry=ArisRegistry.get(l);
  if(!registry.claim(p.getUUID(),robot.getUUID()))return false;
  if(!l.addFreshEntity(robot)){registry.rollback(p.getUUID(),robot.getUUID());return false;}
  // No costs debited until every precondition and the server spawn have succeeded.
  for(int i=0;i<5;i++)inputs.setItem(i,ItemStack.EMPTY);
  for(int i=5;i<7;i++)inputs.getItem(i).shrink(2);
  energy.set(energy.getAmountAsInt()-COST);cancel();inputs.setChanged();
  p.sendSystemMessage(Component.translatable("message.astral_industries.aris_assembled"));ArisPersonalityData.emit(p,ArisPersonalityData.Event.ASSEMBLED);
  return true;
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
 @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);if(holder!=null)out.store("holder",UUIDUtil.CODEC,holder);out.putInt("energy",energy.getAmountAsInt());for(int i=0;i<7;i++)out.store("input"+i,ItemStack.OPTIONAL_CODEC,inputs.getItem(i));for(int i=0;i<4;i++)out.store("upgrade"+i,ItemStack.OPTIONAL_CODEC,upgradeInputs.getItem(i));}
 @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);holder=in.read("holder",UUIDUtil.CODEC).orElse(null);energy.set(Math.clamp(in.getIntOr("energy",0),0,CAPACITY));for(int i=0;i<7;i++)inputs.setItem(i,in.read("input"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));running=false;progress=0;for(int i=0;i<4;i++)upgradeInputs.setItem(i,in.read("upgrade"+i,ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));upgrading=false;upgradeProgress=0;}
 @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){super.preRemoveSideEffects(pos,state);if(level instanceof ServerLevel l){for(int i=0;i<7;i++){var s=inputs.removeItemNoUpdate(i);if(!s.isEmpty())Block.popResource(l,pos,s);}for(int i=0;i<4;i++){var s=upgradeInputs.removeItemNoUpdate(i);if(!s.isEmpty())Block.popResource(l,pos,s);}}}
}

