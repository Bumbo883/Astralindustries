package dev.astralindustries.orbit;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.eventide.*;
import dev.astralindustries.registry.*;
import dev.astralindustries.rocket.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideMiningGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_mining"),(Consumer<GameTestHelper>)EventideMiningGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var p=h.makeMockServerPlayerInLevel();var q=h.absolutePos(BlockPos.ZERO);l.setBlockAndUpdate(q,Machines.PLANETARY_CONTROLLER.get().defaultBlockState());p.setPos(Vec3.atBottomCenterOf(q.above()));
  var target=SurveyTarget.EVENTIDE;var data=PlanetaryMissionData.get(l);var owner=p.getUUID();var ex=EventideExpeditionData.get(l);
  var rocket=new ItemStack(AstralContent.DEEP_SPACE_CARGO_ROCKET.get());RocketItem.setFuelLevel(rocket,96);
  var sat=new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_3.get());var mission=CargoMission.of(sat,target);
  h.assertValueEqual(mission.readiness(l,p,rocket),CargoMission.Status.EVENTIDE_EXPEDITION_REQUIRED,"visit gate");h.assertFalse(CargoMission.dispatch(l,p,rocket,sat,target),"no pre-expedition launch");h.assertValueEqual(RocketItem.fuelLevel(rocket),96,"rejected fuel");h.assertValueEqual(sat.getCount(),1,"rejected payload");
  for(int i=0;i<5;i++)ex.record(owner,i,1);
  var menu=new PlanetaryControllerMenu(1,p.getInventory(),ContainerLevelAccess.create(l,q));h.assertTrue(menu.clickMenuButton(p,PlanetaryControllerMenu.SELECT_SITE+FlightSite.EVENTIDE.ordinal()),"select Eventide");
  h.assertValueEqual(mission.readiness(l,p,rocket),CargoMission.Status.READY,"expedition unlock");h.assertTrue(CargoMission.dispatch(l,p,rocket,sat,target),"native paid satellite launch");h.assertValueEqual(RocketItem.fuelLevel(rocket),96-mission.fuel(),"exact base fuel");h.assertTrue(sat.isEmpty(),"satellite consumed");
  // Arrival/claim are exercised via native data and actual menu on subsequent missions; first dispatch is true paid flight.
  data.complete(target,owner,PlanetaryMissionData.MissionStatus.SATELLITE_READY);
  long now=OrbitalLogistics.clock(l);var rover=new ItemStack(AstralContent.LUNAR_ROVER_TIER_3.get());
  h.assertTrue(data.start(target,owner,PlanetaryMissionData.MissionType.ROVER,now,3,rover),"arrival fixture rover");h.assertTrue(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"rover claim");p.getInventory().clearContent();
  h.assertTrue(data.start(target,owner,PlanetaryMissionData.MissionType.SATELLITE,now,3),"arrival fixture second survey");h.assertTrue(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"claim second survey");h.assertValueEqual(data.planet(target,owner).mappedSectors(),12,"12 sectors");
  var drone=new ItemStack(AstralContent.MINING_DRONE_TIER_3.get());h.assertTrue(data.start(target,owner,PlanetaryMissionData.MissionType.DRONE,now,3,drone),"arrival fixture drone");
  for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STICK,64));h.assertFalse(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"full inventory no claim");h.assertValueEqual(data.view(target,owner,now),PlanetaryMissionData.MissionStatus.DRONE_READY,"pending preserved");p.getInventory().clearContent();
  h.assertTrue(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"claim drone");h.assertValueEqual(p.getInventory().countItem(EventideContent.ABYSSAL_MINERAL.get()),32,"mineral yield");h.assertValueEqual(p.getInventory().countItem(EventideContent.GRAVITATIONAL_CRYSTAL.get()),3,"crystal yield");h.assertValueEqual(p.getInventory().countItem(AstralContent.MINING_DRONE_TIER_3.get()),1,"recoverable drone");h.assertFalse(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"no duplicate claim");
  for(int n=1;n<18;n++){p.getInventory().clearContent();h.assertTrue(data.start(target,owner,PlanetaryMissionData.MissionType.DRONE,now,3,drone),"subsequent arrival fixture");h.assertTrue(menu.clickMenuButton(p,PlanetaryControllerMenu.CLAIM),"subsequent claim");}
  var planet=data.planet(target,owner);h.assertTrue(planet.canReprospectEventide(),"finite reserve depleted");h.assertValueEqual(planet.remainingMineral(target,1),0,"common exhausted");h.assertValueEqual(planet.remainingMineral(target,3),0,"rare exhausted");h.assertValueEqual(planet.miningYield(target,3).common(),0,"no free reset");h.assertValueEqual(CargoMission.of(drone,target).readiness(l,p,rocket),CargoMission.Status.DEPOSIT_DEPLETED,"depleted denial");
  var resat=new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_3.get());RocketItem.setFuelLevel(rocket,96);h.assertTrue(CargoMission.dispatch(l,p,rocket,resat,target),"new paid survey");h.assertTrue(resat.isEmpty(),"new satellite consumed");h.assertValueEqual(RocketItem.fuelLevel(rocket),96-mission.fuel(),"renewal fuel paid");data.complete(target,owner,PlanetaryMissionData.MissionStatus.SATELLITE_READY);
  planet=data.planet(target,owner);h.assertValueEqual(planet.surveyCampaign(),1,"new campaign persisted concept");h.assertValueEqual(planet.mappedSectors(),8,"new survey covers eight");h.assertValueEqual(planet.remainingMineral(target,1),384,"new finite reserves");h.assertValueEqual(planet.remainingMineral(target,3),32,"new rare reserves");h.succeed();
 }
}