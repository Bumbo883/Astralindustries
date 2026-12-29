package dev.astralindustries.aris;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Local, server-authoritative module eligibility. No chunk tickets or remote inventory scans. */
public final class ArisModuleTasks {
 private ArisModuleTasks(){}
 public static final int FUEL_COST=25, FLIGHT_COST=100, RANGE=24, FLIGHT_DISCOUNT_PERCENT=30;
 public enum State { READY, NO_MODULE, UNAVAILABLE, INACTIVE, ENERGY, RANGE }
 public static State state(ServerLevel l,Player p,BlockPos target,boolean flight,int cost){
  if(p==null||p.level()!=l||!p.isAlive()||p.isSpectator())return State.UNAVAILABLE;
  var u=ArisRegistry.get(l).record(p.getUUID());
  if(u==null||!(flight?u.flightModule().is(ArisContent.FLIGHT_MODULE.get()):u.fuelModule().is(ArisContent.FUEL_MODULE.get())))return State.NO_MODULE;
  if(u.dead()||!u.known()||!(l.getEntity(u.physical()) instanceof ArisEntity ar)||!ar.isAlive()||!p.getUUID().equals(ar.owner())||!l.isLoaded(ar.blockPosition()))return State.UNAVAILABLE;
  if(!l.isLoaded(target)||ar.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)>RANGE*RANGE||ar.distanceToSqr(p)>RANGE*RANGE)return State.RANGE;
  if(ar.standby()||ar.worker()||ar.returningHome())return State.INACTIVE;
  if(ar.battery()<cost)return State.ENERGY;
  return State.READY;
 }
 /** Caller has already checked that the local operation can complete synchronously. */
 public static boolean spend(ServerLevel l,Player p,BlockPos target,boolean flight,int cost){
  if(state(l,p,target,flight,cost)!=State.READY)return false;
  var u=ArisRegistry.get(l).record(p.getUUID());
  return l.getEntity(u.physical()) instanceof ArisEntity ar&&ar.consumeModuleEnergy(p,cost);
 }
 public static State missionState(ServerLevel l,Player p,BlockPos target,int cost){
  if(p==null||p.level()!=l||!p.isAlive()||p.isSpectator())return State.UNAVAILABLE;
  var u=ArisRegistry.get(l).record(p.getUUID());
  if(u==null||u.tier()<3||!u.missionModule().is(ArisContent.MISSION_MODULE.get()))return State.NO_MODULE;
  if(u.dead()||!u.known()||!(l.getEntity(u.physical()) instanceof ArisEntity ar)||!ar.isAlive()||!p.getUUID().equals(ar.owner())||!l.isLoaded(ar.blockPosition()))return State.UNAVAILABLE;
  if(!l.isLoaded(target)||ar.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)>RANGE*RANGE||ar.distanceToSqr(p)>RANGE*RANGE)return State.RANGE;
  if(ar.standby()||ar.worker()||ar.returningHome())return State.INACTIVE;
  if(ar.battery()<cost)return State.ENERGY;
  return State.READY;
 }
 public static boolean spendMission(ServerLevel l,Player p,BlockPos target,int cost){
  if(missionState(l,p,target,cost)!=State.READY)return false;var u=ArisRegistry.get(l).record(p.getUUID());
  return l.getEntity(u.physical()) instanceof ArisEntity ar&&ar.consumeModuleEnergy(p,cost);
 }
 public static State managementState(ServerLevel l,Player p,BlockPos target,int minTier,net.minecraft.world.item.Item module,int cost){
  if(p==null||p.level()!=l||!p.isAlive()||p.isSpectator())return State.UNAVAILABLE;
  var u=ArisRegistry.get(l).record(p.getUUID());
  if(u==null||u.tier()<minTier||!(minTier==4?u.industrialModule().is(module):u.energyModule().is(module)||u.resourceModule().is(module)))return State.NO_MODULE;
  if(u.dead()||!u.known()||!(l.getEntity(u.physical()) instanceof ArisEntity ar)||!ar.isAlive()||!p.getUUID().equals(ar.owner())||!l.isLoaded(ar.blockPosition()))return State.UNAVAILABLE;
  if(!l.isLoaded(target)||ar.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)>RANGE*RANGE||ar.distanceToSqr(p)>RANGE*RANGE)return State.RANGE;
  if(ar.standby()||ar.worker()||ar.returningHome())return State.INACTIVE;
  if(ar.battery()<cost)return State.ENERGY;
  return State.READY;
 }
 public static boolean spendManagement(ServerLevel l,Player p,BlockPos target,int minTier,net.minecraft.world.item.Item module,int cost){
  if(managementState(l,p,target,minTier,module,cost)!=State.READY)return false;
  var u=ArisRegistry.get(l).record(p.getUUID());return l.getEntity(u.physical()) instanceof ArisEntity ar&&ar.consumeModuleEnergy(p,cost);
 }
 public static int flightTier(ServerLevel l,Player p){var u=ArisRegistry.get(l).record(p.getUUID());return u==null?1:u.tier();}
 public static int optimizedCost(int base){return optimizedCost(base,1);}
 public static int optimizedCost(int base,int tier){if(base<=0)return base;int discount=tier>=5?50:tier>=4?45:tier>=3?40:tier>=2?35:FLIGHT_DISCOUNT_PERCENT;return Math.max(1,(int)((base*(100L-discount)+99)/100));}
}
