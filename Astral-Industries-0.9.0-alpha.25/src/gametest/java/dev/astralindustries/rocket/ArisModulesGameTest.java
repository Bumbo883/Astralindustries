package dev.astralindustries.rocket;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import dev.astralindustries.industrial.PropellantFluids;
import dev.astralindustries.orbit.CargoMission;
import dev.astralindustries.orbit.OrbitalLogistics;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisModulesGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->{r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_fuel_management"),(Consumer<GameTestHelper>)ArisModulesGameTest::fuel);r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_flight_optimization"),(Consumer<GameTestHelper>)ArisModulesGameTest::flight);});}
 private record Setup(net.minecraft.server.level.ServerLevel l,BlockPos pad,BlockPos block,Direction facing,net.minecraft.server.level.ServerPlayer owner,BoardableRocketEntity rocket,ArisEntity ar){}
 private static Setup setup(GameTestHelper h,boolean fuel){
  var l=h.getLevel();var origin=h.absolutePos(BlockPos.ZERO);var local=new BlockPos(8-Math.floorMod(origin.getX(),16),215,8-Math.floorMod(origin.getZ(),16));var pad=h.absolutePos(local);var b=h.absolutePos(local.west());var facing=Direction.getApproximateNearest(pad.getX()-b.getX(),0,pad.getZ()-b.getZ());
  h.setBlock(local,Machines.ROCKET_LAUNCH_PAD.get());h.setBlock(local.west(),(fuel?Machines.LAUNCH_FUEL_MODULE.get():Machines.CARGO_LAUNCH_CONTROL.get()).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing));
  var p=h.makeMockServerPlayerInLevel();GameType.SURVIVAL.updatePlayerAbilities(p.getAbilities());p.setPos(Vec3.atBottomCenterOf(b.above()));
  var item=new ItemStack(AstralContent.CARGO_ROCKET.get());p.setItemInHand(InteractionHand.MAIN_HAND,item);var padBlock=Machines.ROCKET_LAUNCH_PAD.get();h.assertTrue(padBlock.useItemOn(item,l.getBlockState(pad),l,pad,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false)).consumesAction(),"deploy cargo");
  var rocket=fuel?LaunchFuelModuleBlock.dockedRocket(l,b,l.getBlockState(b),p):CargoLaunchControlBlock.findCargo(l,b,l.getBlockState(b),p);h.assertTrue(rocket!=null,"own docked cargo");
  var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(p.getUUID());ar.setPos(Vec3.atBottomCenterOf(b.above()));ar.setNoAi(true);ar.setNoGravity(true);var reg=ArisRegistry.get(l);h.assertTrue(reg.claim(p.getUUID(),ar.getUUID()),"robot claim");h.assertTrue(l.addFreshEntity(ar),"robot spawn");ar.standby(false);
  return new Setup(l,pad,b,facing,p,rocket,ar);
 }
 private static void fuel(GameTestHelper h){
  var s=setup(h,true);var l=s.l;var p=s.owner;var robot=s.ar;var rocket=s.rocket;var m=(LaunchFuelModuleEntity)l.getBlockEntity(s.block);
  var menu=new LaunchFuelMenu(1,p.getInventory(),m);h.assertFalse(menu.clickMenuButton(p,LaunchFuelMenu.AI_STANDARD),"no module must not enable");
  ArisRegistry.get(l).modules(p.getUUID()).setItem(0,new ItemStack(ArisContent.FUEL_MODULE.get()));
  var receiver=l.getCapability(Capabilities.Fluid.BLOCK,s.block,s.facing.getOpposite());try(var tx=Transaction.openRoot()){h.assertValueEqual(receiver.insert(FluidResource.of(PropellantFluids.ROCKET_FUEL.get()),1500,tx),1500,"six units input");tx.commit();}
  h.assertTrue(menu.clickMenuButton(p,LaunchFuelMenu.AI_STANDARD),"actual AI fuel menu");h.assertValueEqual(m.aiReserve(),4,"default reserve");
  var outsider=h.makeMockPlayer(GameType.SURVIVAL);h.assertFalse(m.aiToggle(outsider,null,false),"foreign toggle");h.assertFalse(menu.clickMenuButton(p,LaunchFuelMenu.AI_CRYOGENIC),"cargo cannot receive cryogenics");
  h.runAfterDelay(45,()->{h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),2,"two units transferred");h.assertValueEqual(m.reserveMb(false),1000,"reserve retained");h.assertValueEqual(robot.battery(),99950,"two exact module energy charges (no AI fixture)");h.assertValueEqual(m.aiStatus(p,rocket,false),LaunchFuelModuleEntity.AI_RESERVE,"reserve pause");
   var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());m.saveAdditional(out);var restored=new LaunchFuelModuleEntity(s.block,l.getBlockState(s.block));restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),out.buildResult()));h.assertTrue(restored.aiEnabled(false)&&restored.aiOwnedBy(p),"AI owner/mode persist");h.assertValueEqual(restored.reserveMb(false),1000,"reserve persisted");h.assertValueEqual(restored.aiReserve(),4,"floor persisted");
   h.assertTrue(menu.clickMenuButton(p,LaunchFuelMenu.AI_RESERVE),"reserve 8");h.assertTrue(menu.clickMenuButton(p,LaunchFuelMenu.AI_RESERVE),"reserve 16");h.assertTrue(menu.clickMenuButton(p,LaunchFuelMenu.AI_RESERVE),"reserve 0");robot.standby(true);});
  h.runAfterDelay(70,()->{h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),2,"standby must not transfer");robot.standby(false);ArisRegistry.get(l).modules(p.getUUID()).setItem(0,ItemStack.EMPTY);});
  h.runAfterDelay(95,()->{h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),2,"removed module must not transfer");ArisRegistry.get(l).modules(p.getUUID()).setItem(0,new ItemStack(ArisContent.FUEL_MODULE.get()));h.assertTrue(ArisModuleTasks.spend(l,p,s.block,false,robot.battery()-24),"prepare precise low battery");});
  h.runAfterDelay(120,()->{h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),2,"insufficient FE must not transfer");h.assertValueEqual(robot.battery(),24,"no partial energy spending");h.assertTrue(menu.clickMenuButton(p,LaunchFuelMenu.AI_STANDARD),"turn off even without FE");h.assertFalse(m.aiEnabled(false),"disabled");h.succeed();});
 }
 private static void flight(GameTestHelper h){
  var s=setup(h,false);var l=s.l;var p=s.owner;var ar=s.ar;var rocket=s.rocket;var m=new CargoLaunchMenu(1,p.getInventory(),ContainerLevelAccess.create(l,s.block),rocket);
  var payload=new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_2.get());m.getSlot(0).setByPlayer(payload);h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.SELECT_TARGET),"select Mars");var filled=rocket.getItem().copy();RocketItem.setFuelLevel(filled,8);rocket.setItem(filled);m.broadcastChanges();h.assertValueEqual(m.cost(),11,"base without module");h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.LAUNCH),"underfuel no module");
  ArisRegistry.get(l).modules(p.getUUID()).setItem(1,new ItemStack(ArisContent.FLIGHT_MODULE.get()));m.broadcastChanges();h.assertValueEqual(m.cost(),8,"ceil 30 percent");h.assertValueEqual(m.baseCost(),11,"base visible");h.assertValueEqual(ArisModuleTasks.optimizedCost(8),6,"ceil eight at thirty percent");h.assertValueEqual(ArisModuleTasks.optimizedCost(1),1,"minimum one");h.assertValueEqual(ArisModuleTasks.optimizedCost(3),3,"no integer saving below four");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.LAUNCH),"discounted confirmation");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.ABORT),"cancel");h.assertValueEqual(ar.battery(),100000,"cancel no FE debit");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),8,"cancel no fuel debit");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.LAUNCH),"retry");ar.standby(true);
  h.runAfterDelay(BoardableRocketEntity.COUNTDOWN_TICKS+5,()->{h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),8,"ineligible abort fuel");h.assertValueEqual(ar.battery(),100000,"ineligible abort FE");h.assertTrue(dev.astralindustries.orbit.PlanetaryMissionData.get(l).view(dev.astralindustries.orbit.SurveyTarget.MARS,p.getUUID(),OrbitalLogistics.clock(l))==dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus.IDLE,"ineligible abort shipment");ar.standby(false);h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.LAUNCH),"restored eligibility");});
  h.succeedWhen(()->{h.assertTrue(dev.astralindustries.orbit.PlanetaryMissionData.get(l).view(dev.astralindustries.orbit.SurveyTarget.MARS,p.getUUID(),OrbitalLogistics.clock(l))!=dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus.IDLE,"delivery absent");h.assertValueEqual(rocket.cargoStatus(l,p),CargoMission.Status.EMPTY,"parked");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),0,"exact discounted cost");h.assertValueEqual(ar.battery(),99900,"single 100 FE fee");h.assertValueEqual(rocket.lastCargoBase(),11,"receipt base");h.assertValueEqual(rocket.lastCargoCost(),8,"receipt paid");var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());rocket.saveWithoutId(out);var copy=Machines.BOARDABLE_ROCKET.get().create(l,EntitySpawnReason.TRIGGERED);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),out.buildResult()));h.assertValueEqual(copy.lastCargoCost(),8,"receipt persists");h.assertTrue(rocket.cargo().isEmpty(),"no payload duplication");h.assertTrue(ArisModuleTasks.spend(l,p,s.pad,true,ar.battery()-99),"low FE fixture");rocket.cargo().setItem(0,new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_2.get()));m.broadcastChanges();h.assertValueEqual(m.cost(),11,"low FE restores full cost");h.assertValueEqual(ar.battery(),99,"quoting does not debit energy");});
 }
}
