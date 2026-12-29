package dev.astralindustries.rocket;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import dev.astralindustries.orbit.*;
import dev.astralindustries.registry.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisMissionScheduleGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_mission_schedule"),(Consumer<GameTestHelper>)ArisMissionScheduleGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var origin=h.absolutePos(BlockPos.ZERO);var local=new BlockPos(8-Math.floorMod(origin.getX(),16),215,8-Math.floorMod(origin.getZ(),16));var pad=h.absolutePos(local);var b=h.absolutePos(local.west());var dir=Direction.getApproximateNearest(pad.getX()-b.getX(),0,pad.getZ()-b.getZ());
  h.setBlock(local,Machines.ROCKET_LAUNCH_PAD.get());h.setBlock(local.west(),Machines.CARGO_LAUNCH_CONTROL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir));
  var p=h.makeMockServerPlayerInLevel();GameType.SURVIVAL.updatePlayerAbilities(p.getAbilities());p.setPos(Vec3.atBottomCenterOf(b.above()));var item=new ItemStack(AstralContent.CARGO_ROCKET.get());p.setItemInHand(InteractionHand.MAIN_HAND,item);h.assertTrue(Machines.ROCKET_LAUNCH_PAD.get().useItemOn(item,l.getBlockState(pad),l,pad,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false)).consumesAction(),"deploy");
  var rocket=CargoLaunchControlBlock.findCargo(l,b,l.getBlockState(b),p);h.assertTrue(rocket!=null,"cargo");
  var ar=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);ar.bindPrototype(p.getUUID());ar.setPos(Vec3.atBottomCenterOf(b.above()));ar.setNoAi(true);ar.setNoGravity(true);var reg=ArisRegistry.get(l);h.assertTrue(reg.claim(p.getUUID(),ar.getUUID()),"claim");h.assertTrue(l.addFreshEntity(ar),"spawn");h.assertTrue(ArisTierTestFixture.mk3(reg,ar,p.getUUID()),"MKIII fixture");ar.standby(false);
  var m=new CargoLaunchMenu(1,p.getInventory(),ContainerLevelAccess.create(l,b),rocket);m.getSlot(0).setByPlayer(new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_2.get()));h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.SELECT_TARGET),"Mars");
  var fueled=rocket.getItem().copy();RocketItem.setFuelLevel(fueled,20);rocket.setItem(fueled);h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_30),"no module");
  reg.modules(p.getUUID()).setItem(1,new ItemStack(ArisContent.FLIGHT_MODULE.get()));reg.modules(p.getUUID()).setItem(3,new ItemStack(ArisContent.MISSION_MODULE.get()));
  ar.standby(true);h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_30),"standby");ar.standby(false);
  var other=h.makeMockPlayer(GameType.SURVIVAL);h.assertFalse(m.clickMenuButton(other,CargoLaunchMenu.SCHEDULE_30),"foreign");
  h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_60),"schedule 60");var data=ArisMissionScheduleData.get(l);var j=data.job(p.getUUID());h.assertTrue(j!=null&&j.fuel()==7&&j.base()==11&&j.due()==OrbitalLogistics.clock(l)+1200,"quote and 60s");
  h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_120),"second job");h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.LAUNCH),"manual launch reserved");h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.AUTO_ROUTE),"auto route reserved");h.assertFalse(m.getSlot(0).mayPickup(p),"reserved bay");h.assertFalse(m.clickMenuButton(p,CargoLaunchMenu.SELECT_TARGET),"reserved destination");h.assertFalse(m.clickMenuButton(other,CargoLaunchMenu.CANCEL_SCHEDULE),"foreign cancel");
  h.assertValueEqual(ar.battery(),100000,"no early energy");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),20,"no early fuel");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.CANCEL_SCHEDULE),"cancel");h.assertTrue(data.job(p.getUUID())==null,"cancel clear");h.assertTrue(m.getSlot(0).mayPickup(p),"release reservation");
  h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_120),"schedule 120");h.assertValueEqual(data.job(p.getUUID()).due(),OrbitalLogistics.clock(l)+2400,"120s");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.CANCEL_SCHEDULE),"cancel 120");h.assertTrue(m.clickMenuButton(p,CargoLaunchMenu.SCHEDULE_30),"schedule 30");
  h.runAfterDelay(580,()->{h.assertTrue(rocket.cargoStatus(l,p)==CargoMission.Status.READY,"not yet due");h.assertValueEqual(ar.battery(),100000,"no early debit");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),20,"no early fuel");reg.modules(p.getUUID()).setItem(3,ItemStack.EMPTY);});
  h.runAfterDelay(645,()->{h.assertTrue(data.job(p.getUUID())!=null&&rocket.cargoStatus(l,p)==CargoMission.Status.READY,"module removed pauses");h.assertValueEqual(ar.battery(),100000,"pause no debit");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),20,"pause no fuel");reg.modules(p.getUUID()).setItem(3,new ItemStack(ArisContent.MISSION_MODULE.get()));});
  h.runAfterDelay(900,()->{h.assertTrue(data.job(p.getUUID())==null,"job cleared after dispatch");h.assertTrue(rocket.cargo().isEmpty(),"one payload consumed");h.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()),13,"40% cost");h.assertValueEqual(ar.battery(),99800,"100 schedule +100 optimization");h.assertValueEqual(rocket.lastCargoCost(),7,"receipt");h.assertTrue(PlanetaryMissionData.get(l).view(SurveyTarget.MARS,p.getUUID(),OrbitalLogistics.clock(l))!=PlanetaryMissionData.MissionStatus.IDLE,"real mission");h.succeed();});
 }
}