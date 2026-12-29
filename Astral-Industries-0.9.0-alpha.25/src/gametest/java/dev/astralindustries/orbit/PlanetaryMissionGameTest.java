package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionType;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketItem;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetaryMissionGameTest {
    private static final int SATELLITE_FUEL = 8;
    private static final int ROVER_FUEL = 12;

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_missions"),
                    (Consumer<GameTestHelper>) PlanetaryMissionGameTest::missions);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "multi_destination_survey"),
                    (Consumer<GameTestHelper>) PlanetaryMissionGameTest::multiDestinationSurvey);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "tiered_planetary_equipment"),
                    (Consumer<GameTestHelper>) PlanetaryMissionGameTest::tieredEquipment);
        });
    }

    private static void multiDestinationSurvey(GameTestHelper helper) {
        // Balance is based only on actual mission distance; mapped reserves and spent counters persist.
        int[] expected={32,38,44,50,56,64,32}; // Eventide has its own approved capped yield.
        var stock = new PlanetaryMissionData.PlanetState(1,1,8,0,0,3,0,0,0);
        for(var target:SurveyTarget.values()){
            helper.assertValueEqual(stock.miningYield(target,3).common(),expected[target.ordinal()],"Distance yield "+target);
            helper.assertValueEqual(stock.miningYield(target,3).rare(),3,"Rare yield unchanged "+target);
            helper.assertValueEqual(stock.remainingMineral(1),384,"Finite common reserve "+target);
            var exhausted=new PlanetaryMissionData.PlanetState(1,1,8,0,0,3,384,96,32);
            helper.assertTrue(exhausted.miningYield(target,3).empty(),"Exhausted survey stays exhausted "+target);
        }
        var proximaPilot=helper.makeMockServerPlayerInLevel();
        var proximaWorld=helper.getLevel();
        var outerRocket=new ItemStack(AstralContent.DEEP_SPACE_CARGO_ROCKET.get());
        RocketItem.setFuelLevel(outerRocket,96);
        var survey=new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_3.get());
        var proxima=SurveyTarget.PROXIMA_B;
        helper.assertValueEqual(CargoMission.of(survey,proxima).readiness(proximaWorld,proximaPilot,outerRocket),CargoMission.Status.VISIT_REQUIRED,"Proxima first visit gate");
        helper.assertFalse(CargoMission.dispatch(proximaWorld,proximaPilot,outerRocket,survey,proxima),"Unvisited Proxima dispatch bypass");
        helper.assertValueEqual(RocketItem.fuelLevel(outerRocket),96,"Denied visit does not consume fuel");
        PlanetaryStations.recordLanding(proximaPilot,dev.astralindustries.rocket.FlightSite.PROXIMA_B);
        helper.assertValueEqual(CargoMission.of(new ItemStack(AstralContent.PLANETARY_STATION_KIT.get()),proxima).readiness(proximaWorld,proximaPilot,outerRocket),CargoMission.Status.NO_PLANETARY_ORBIT,"No nonexistent Proxima station");
        var pd=PlanetaryMissionData.get(proximaWorld);long pn=clock(proximaWorld);
        helper.assertTrue(CargoMission.dispatch(proximaWorld,proximaPilot,outerRocket,survey,proxima),"Proxima satellite mission");
        helper.assertValueEqual(RocketItem.fuelLevel(outerRocket),70,"Proxima satellite fuel");
        pd.complete(proxima,proximaPilot.getUUID(),MissionStatus.SATELLITE_READY);
        helper.assertValueEqual(pd.planet(proxima,proximaPilot.getUUID()).mappedSectors(),8,"Proxima sectors");
        var rover=new ItemStack(AstralContent.LUNAR_ROVER_TIER_3.get());
        helper.assertTrue(CargoMission.dispatch(proximaWorld,proximaPilot,outerRocket,rover,proxima),"Proxima rover mission");
        pd.complete(proxima,proximaPilot.getUUID(),MissionStatus.ROVER_READY);
        var drone=new ItemStack(AstralContent.MINING_DRONE_TIER_3.get());
        helper.assertTrue(CargoMission.dispatch(proximaWorld,proximaPilot,outerRocket,drone,proxima),"Proxima drone mission");
        helper.assertValueEqual(RocketItem.fuelLevel(outerRocket),6,"Proxima total fuel");
        helper.assertTrue(pd.recoverableDrone(proxima,proximaPilot.getUUID()).is(AstralContent.MINING_DRONE_TIER_3.get()),"Proxima MK III recovery");
        pd.complete(proxima,proximaPilot.getUUID(),MissionStatus.DRONE_READY);
        pd.complete(proxima,proximaPilot.getUUID(),MissionStatus.DRONE_READY); helper.assertValueEqual(pd.planet(proxima,proximaPilot.getUUID()).droneRuns(),1,"Proxima duplicate collection");
        var persisted=roundTrip(helper,pd);
        helper.assertValueEqual(persisted.planet(proxima,proximaPilot.getUUID()).commonMined(),64,"Proxima persisted extraction");
        proximaPilot.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
        var level = helper.getLevel();
        var data = PlanetaryMissionData.get(level);
        var controller = new BlockPos(2, 5, 2);
        helper.setBlock(controller, Machines.PLANETARY_CONTROLLER.get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = menu(helper, helper.absolutePos(controller), player);
        helper.assertFalse(menu.dysonOnly(),"Planetary menu mode must stay scientific");
        helper.assertFalse(menu.clickMenuButton(player,PlanetaryControllerMenu.CALIBRATE_DYSON),"Planetary menu cannot calibrate Dyson");
        var dysonPos=controller.offset(1,0,0);
        helper.setBlock(dysonPos,Machines.DYSON_CONTROLLER.get());
        var dysonMenu=new PlanetaryControllerMenu(93,player.getInventory(),net.minecraft.world.inventory.ContainerLevelAccess.create(level,helper.absolutePos(dysonPos)),true);
        helper.assertTrue(dysonMenu.dysonOnly(),"Dedicated Dyson menu mode");
        helper.assertFalse(dysonMenu.clickMenuButton(player,PlanetaryControllerMenu.SELECT_SITE + dev.astralindustries.rocket.FlightSite.MARS.ordinal()),"Dyson menu cannot select mining destination");
        helper.assertFalse(dysonMenu.clickMenuButton(player,PlanetaryControllerMenu.CLAIM),"Dyson menu cannot claim mining payload");
        var rocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(rocket, 48);
        var unsupported = new ItemStack(AstralContent.ORBITAL_SATELLITE.get());
        helper.assertFalse(CargoMission.dispatch(level, player, rocket, unsupported, SurveyTarget.EUROPA),
                "A T1 satellite must not launch to Europa");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 48, "Rejected target must not debit fuel");
        helper.assertTrue(CargoMission.dispatch(level, player, rocket, unsupported, SurveyTarget.MOON),
                "The lunar dispatch should start");
        var marsPayload = new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_2.get());
        helper.assertTrue(CargoMission.dispatch(level, player, rocket, marsPayload, SurveyTarget.MARS),
                "A different target must support an independent dispatch");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 29, "Only the two accepted launches should debit their route costs");
        var saved = roundTrip(helper, data);
        long now = clock(level);
        helper.assertValueEqual(saved.view(SurveyTarget.MARS, player.getUUID(), now), MissionStatus.SATELLITE_IN_FLIGHT,
                "A destination dispatch must survive save and reload");
        helper.assertValueEqual(saved.view(SurveyTarget.EUROPA, player.getUUID(), now), MissionStatus.IDLE,
                "An unrelated destination must remain idle");
        helper.assertValueEqual(saved.payloadTier(SurveyTarget.MARS, player.getUUID()), 2, "The payload tier must stay with Mars");
        int selectMars = PlanetaryControllerMenu.SELECT_SITE + dev.astralindustries.rocket.FlightSite.MARS.ordinal();
        helper.assertTrue(menu.clickMenuButton(player, selectMars), "The controller should allow selecting Mars");
        helper.assertValueEqual(menu.missionStatus(), MissionStatus.SATELLITE_IN_FLIGHT, "The selected pane must report the Martian mission");

        // A completed rover on Mars should expose a waypoint without changing lunar progress.
        var roverOwner = helper.makeMockPlayer(GameType.SURVIVAL);
        var roverMenu = menu(helper, helper.absolutePos(controller), roverOwner);
        helper.assertTrue(data.start(SurveyTarget.MARS, roverOwner.getUUID(), MissionType.ROVER, now, 2), "Could not stage rover result");
        helper.assertTrue(roverMenu.clickMenuButton(roverOwner, selectMars), "Mars should be selectable");
        helper.assertTrue(roverMenu.clickMenuButton(roverOwner, PlanetaryControllerMenu.CLAIM), "Mars rover should claim once ready");
        roverMenu.broadcastChanges();
        var waypoint = SurveyTarget.MARS.roverSite(level.getSeed(), 1);
        helper.assertValueEqual(roverMenu.roverX(), waypoint.getX(), "Relay X must use the same deterministic generator");
        helper.assertValueEqual(roverMenu.roverZ(), waypoint.getZ(), "Relay Z must use the same deterministic generator");
        helper.assertValueEqual(data.planet(roverOwner.getUUID()).surfaceRovers(), 0, "Mars progress leaked to the Moon");
        helper.assertTrue(roverMenu.clickMenuButton(roverOwner, PlanetaryControllerMenu.NEXT_RELAY),
                "A claimed rover should unlock alternative survey sites");
        var alternate = SurveyTarget.MARS.roverSite(level.getSeed(), 1, 1);
        helper.assertValueEqual(roverMenu.roverX(), alternate.getX(), "Alternative relay X");
        helper.assertValueEqual(roverMenu.roverZ(), alternate.getZ(), "Alternative relay Z");
        helper.assertValueEqual(roundTrip(helper, data).planet(SurveyTarget.MARS, roverOwner.getUUID()).relayIndex(),
                1, "Alternative relay selection must persist");
        verifySubsurface(helper);
        helper.succeed();
    }

    private static void verifySubsurface(GameTestHelper helper) {
        var lookup = helper.getLevel().registryAccess();
        var height = net.minecraft.world.level.LevelHeightAccessor.create(0, 192);
        for (var target : SurveyTarget.values()) {
            if (target == SurveyTarget.MOON || target == SurveyTarget.EVENTIDE) continue; // Eventide ocean terrain uses its dedicated tests.
            var id = target.site().dimension();
            var key = ResourceKey.create(Registries.NOISE_SETTINGS, id);
            var settings = lookup.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key);
            var biome = lookup.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, id));
            var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(
                    new net.minecraft.world.level.biome.FixedBiomeSource(biome), settings);
            var random = net.minecraft.world.level.levelgen.RandomState.create(lookup, key, 42L);
            boolean cave = false;
            for (int x = -56; x <= 56; x += 8) {
                for (int z = -56; z <= 56; z += 8) {
                    var column = generator.getBaseColumn(x, z, height, random);
                    helper.assertFalse(column.getBlock(0).isAir(), "Caves must preserve the bottom on " + target);
                    for (int y = 14; y < 45; y++) {
                        if (column.getBlock(y).isAir() && !column.getBlock(y + 4).isAir()) cave = true;
                    }
                }
            }
            helper.assertTrue(cave, "The sampled columns should include subsurface caves on " + target);
        }
    }

    private static void missions(GameTestHelper helper) {
        BlockPos bench = new BlockPos(1, 2, 1);
        helper.setBlock(bench, Machines.PLANETARY_CONTROLLER.get());
        helper.setBlock(bench.east(), Machines.ROCKET_LAUNCH_PAD.get());
        BlockPos absolute = helper.absolutePos(bench);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player outsider = helper.makeMockPlayer(GameType.SURVIVAL);
        PlanetaryControllerMenu ownerMenu = menu(helper, absolute, owner);
        PlanetaryControllerMenu outsiderMenu = menu(helper, absolute, outsider);
        helper.assertTrue(ownerMenu.stillValid(owner), "The controller rejected a nearby player");
        helper.assertFalse(ownerMenu.stillValid(outsider), "A different player was accepted by the owner's controller");
        helper.assertFalse(ownerMenu.clickMenuButton(owner, -1), "The controller accepted an unknown action");

        ServerLevel level = helper.getLevel();
        ResourceKey<net.minecraft.world.level.Level> moonKey = ResourceKey.create(Registries.DIMENSION, MoonSurvival.MOON_DIMENSION);
        ServerLevel moon = level.getServer().getLevel(moonKey);
        var data = PlanetaryMissionData.get(level);
        UUID ownerId = owner.getUUID();
        UUID outsiderId = outsider.getUUID();
        long start = clock(level);
        ItemStack satellite = new ItemStack(AstralContent.ORBITAL_SATELLITE.get());
        owner.setItemInHand(InteractionHand.OFF_HAND, satellite);

        ItemStack oldRocket = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(oldRocket, SATELLITE_FUEL);
        owner.setItemInHand(InteractionHand.MAIN_HAND, oldRocket);
        withoutMoonChanges(helper, moon, () -> CargoMission.dispatch(level, owner, owner.getMainHandItem(), satellite));
        helper.assertValueEqual(data.view(ownerId, start), MissionStatus.IDLE, "Tier I spacecraft launched a satellite mission");
        helper.assertValueEqual(RocketItem.fuelLevel(oldRocket), SATELLITE_FUEL, "Rejected tier must keep its tank");
        helper.assertValueEqual(satellite.getCount(), 1, "Rejected tier must keep the payload");

        ItemStack satelliteRocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(satelliteRocket, SATELLITE_FUEL - 1);
        owner.setItemInHand(InteractionHand.MAIN_HAND, satelliteRocket);
        withoutMoonChanges(helper, moon, () -> CargoMission.dispatch(level, owner, owner.getMainHandItem(), satellite));
        helper.assertValueEqual(data.view(ownerId, start), MissionStatus.IDLE, "An underfueled satellite flight was accepted");
        helper.assertValueEqual(RocketItem.fuelLevel(satelliteRocket), SATELLITE_FUEL - 1, "Rejected fuel must remain intact");
        helper.assertValueEqual(satellite.getCount(), 1, "Rejected fuel must keep the payload intact");

        // The shared GameTest world may already have completed a survey from another test.
        // Assert the real documented bonus at launch, not the fixture ordering.
        OrbitalLogistics.get(level).update(start);int surveyAdvance=Math.min(OrbitalLogistics.MAX_SATELLITES,OrbitalLogistics.get(level).surveySatellites())*25;
        RocketItem.setFuelLevel(satelliteRocket, SATELLITE_FUEL);
        withoutMoonChanges(helper, moon, () -> CargoMission.dispatch(level, owner, owner.getMainHandItem(), satellite));
        helper.assertValueEqual(data.view(ownerId, start), MissionStatus.SATELLITE_IN_FLIGHT, "Satellite flight did not start");
        helper.assertTrue(satellite.isEmpty(), "A successful flight must consume the satellite payload");
        helper.assertValueEqual(RocketItem.fuelLevel(satelliteRocket), 0, "Satellite flight cost");
        helper.assertValueEqual(data.view(outsiderId, start), MissionStatus.IDLE, "The satellite mission leaked to another player");
        ownerMenu.broadcastChanges();
        outsiderMenu.broadcastChanges();
        helper.assertValueEqual(ownerMenu.missionStatus(), MissionStatus.SATELLITE_IN_FLIGHT, "Owner controller did not show the active flight");
        helper.assertTrue(ownerMenu.remainingSeconds() > 0, "Active flight did not display a countdown");
        helper.assertValueEqual(outsiderMenu.missionStatus(), MissionStatus.IDLE, "Another controller displayed the owner's flight");

        var restored = roundTrip(helper, data);
        long ready = start + CargoMission.SATELLITE_DURATION - surveyAdvance;
        helper.assertValueEqual(restored.view(ownerId, ready - 1), MissionStatus.SATELLITE_IN_FLIGHT, "Reload lost the in-flight satellite");
        helper.assertValueEqual(restored.view(ownerId, ready), MissionStatus.SATELLITE_READY, "Reload changed the satellite completion tick");
        helper.assertValueEqual(restored.view(outsiderId, ready), MissionStatus.IDLE, "Reload changed another player's status");

        ItemStack rover = new ItemStack(AstralContent.LUNAR_ROVER.get());
        ItemStack cargo = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(cargo, ROVER_FUEL);
        owner.setItemInHand(InteractionHand.MAIN_HAND, cargo);
        owner.setItemInHand(InteractionHand.OFF_HAND, rover);
        withoutMoonChanges(helper, moon, () -> {
            ownerMenu.clickMenuButton(owner, PlanetaryControllerMenu.CLAIM);
            CargoMission.dispatch(level, owner, cargo, rover);
        });
        helper.assertFalse(OrbitalProgress.hasSatellite(owner), "The satellite was claimed before its deadline");
        helper.assertValueEqual(rover.getCount(), 1, "A premature rover start consumed its payload");
        helper.assertValueEqual(RocketItem.fuelLevel(cargo), ROVER_FUEL, "A premature rover start consumed fuel");

        int claimAt = CargoMission.SATELLITE_DURATION + 5;
        helper.runAfterDelay(claimAt, () -> {
            long now = clock(level);
            helper.assertValueEqual(data.view(ownerId, now), MissionStatus.SATELLITE_READY, "The active satellite did not reach completion");
            ownerMenu.broadcastChanges();
            helper.assertValueEqual(ownerMenu.activeSatellites(), 1, "The orbital map did not preview the completed satellite");
            helper.assertValueEqual(ownerMenu.mappedPercent(), 25, "The orbital map did not preview the satellite survey");
            helper.assertValueEqual(ownerMenu.discoveryTier(), 1, "MK I must reveal common resources at 3 mapped sectors");
            withoutMoonChanges(helper, moon, () -> {
                outsiderMenu.clickMenuButton(outsider, PlanetaryControllerMenu.CLAIM);
                ownerMenu.clickMenuButton(owner, PlanetaryControllerMenu.CLAIM);
                CargoMission.dispatch(level, owner, cargo, rover);
            });
            helper.assertTrue(OrbitalProgress.hasSatellite(owner), "Claiming the satellite did not grant the orbital unlock");
            helper.assertFalse(OrbitalProgress.hasSatellite(outsider), "A second player received the satellite unlock");
            helper.assertValueEqual(data.view(ownerId, now), MissionStatus.ROVER_IN_FLIGHT, "The cargo rocket did not start the rover mission");
            helper.assertTrue(rover.isEmpty(), "A successful rover flight must consume its payload");
            helper.assertValueEqual(RocketItem.fuelLevel(cargo), 0, "Rover flight cost");
            var roverRestored = roundTrip(helper, data);
            helper.assertValueEqual(roverRestored.view(ownerId, now), MissionStatus.ROVER_IN_FLIGHT, "Reload lost the in-flight rover");
            helper.assertValueEqual(roverRestored.view(ownerId, now + CargoMission.ROVER_DURATION),
                    MissionStatus.ROVER_READY, "Reload changed the rover completion tick");
        });
        helper.runAfterDelay(claimAt + CargoMission.ROVER_DURATION + 5, () -> {
            var crystal = AstralContent.LUNAR_CRYSTAL.get();
            var inventory = owner.getInventory();
            ownerMenu.broadcastChanges();
            helper.assertValueEqual(ownerMenu.surfaceRovers(), 1, "The orbital map did not preview the completed rover");
            helper.assertValueEqual(ownerMenu.mappedPercent(), 33, "The orbital map did not preview the rover survey (4 of 12 sectors)");
            helper.assertValueEqual(ownerMenu.discoveryTier(), 1, "The orbital map did not preview the first-to-second discovery tier");
            for (int slot = 0; slot < 36; slot++) inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            withoutMoonChanges(helper, moon, () -> {
                outsiderMenu.clickMenuButton(outsider, PlanetaryControllerMenu.CLAIM);
                helper.assertFalse(ownerMenu.clickMenuButton(owner, PlanetaryControllerMenu.CLAIM), "The claim consumed a reward with no room");
                helper.assertValueEqual(data.view(ownerId, clock(level)), MissionStatus.ROVER_READY, "The blocked reward was lost");
                inventory.setItem(0, ItemStack.EMPTY);
                ownerMenu.clickMenuButton(owner, PlanetaryControllerMenu.CLAIM);
                ownerMenu.clickMenuButton(owner, PlanetaryControllerMenu.CLAIM);
            });
            helper.assertValueEqual(inventory.countItem(crystal), 2, "Rover reward must be granted exactly once");
            helper.assertValueEqual(outsider.getInventory().countItem(crystal), 0, "Another player claimed the owner’s rover reward");
            helper.assertValueEqual(data.view(ownerId, clock(level)), MissionStatus.IDLE, "The completed rover mission was not cleared");
            helper.succeed();
        });
    }

    private static void tieredEquipment(GameTestHelper helper) {
        BlockPos controller = new BlockPos(1, 2, 1);
        helper.setBlock(controller, Machines.PLANETARY_CONTROLLER.get());
        helper.setBlock(controller.east(), Machines.ROCKET_LAUNCH_PAD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = menu(helper, helper.absolutePos(controller), player);
        ServerLevel level = helper.getLevel();
        ServerLevel moon = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, MoonSurvival.MOON_DIMENSION));
        var data = PlanetaryMissionData.get(level);
        UUID owner = player.getUUID();
        verifyLegacyTier(helper, owner);
        UUID mk2Owner = UUID.randomUUID();
        helper.assertTrue(data.start(mk2Owner, MissionType.SATELLITE, clock(level), 2), "MK II fixture");
        data.complete(mk2Owner, MissionStatus.SATELLITE_READY);
        helper.assertValueEqual(roundTrip(helper, data).planet(mk2Owner).mappedSectors(), 5, "MK II maps five sectors");
        helper.assertValueEqual(roundTrip(helper, data).planet(mk2Owner).discoveryTier(), 2, "MK II reveals intermediate resources");

        Player lowSurvey = helper.makeMockPlayer(GameType.SURVIVAL);
        var lowSurveyMenu = menu(helper, helper.absolutePos(controller), lowSurvey);
        UUID lowSurveyOwner = lowSurvey.getUUID();
        long initialTime = clock(level);
        // Three satellites and one rover map 10 of 12 sectors (sensor caps discovery at tier 1) before the T3 drone.
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(data.start(lowSurveyOwner, MissionType.SATELLITE, initialTime, 1), "Could not set up the satellite");
            data.complete(lowSurveyOwner, MissionStatus.SATELLITE_READY);
        }
        helper.assertTrue(data.start(lowSurveyOwner, MissionType.ROVER, initialTime, 1), "Could not set up the rover");
        data.complete(lowSurveyOwner, MissionStatus.ROVER_READY);
        helper.assertValueEqual(data.planet(lowSurveyOwner).mappedPercent(), 83, "Low-survey fixture coverage (10 of 12)");
        var lowSurveyCargo = new ItemStack(AstralContent.CARGO_ROCKET.get());
        lowSurvey.setItemInHand(InteractionHand.MAIN_HAND, lowSurveyCargo);
        launchPayload(helper, moon, lowSurvey, lowSurveyCargo, new ItemStack(AstralContent.MINING_DRONE_TIER_3.get()),
                CargoMission.DRONE_FUEL);
        helper.runAfterDelay(CargoMission.DRONE_DURATION + 5, () -> {
            claimPayload(helper, moon, lowSurvey, lowSurveyMenu);
            helper.assertValueEqual(lowSurvey.getInventory().countItem(Items.RAW_IRON), 32, "T3 drone raw iron under MK I sensor");
            helper.assertValueEqual(lowSurvey.getInventory().countItem(AstralContent.LUNAR_CRYSTAL.get()), 0,
                    "MK I sensor must not reveal intermediate minerals despite broad coverage");
            helper.assertValueEqual(lowSurvey.getInventory().countItem(AstralContent.LUNAR_ICE.get()), 0,
                    "T3 drone obtained lunar ice before the required discovery");
        });

        var cargo = new ItemStack(AstralContent.CARGO_ROCKET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, cargo);
        var drone = new ItemStack(AstralContent.MINING_DRONE_TIER_3.get());
        drone.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("MK III QA"));
        player.setItemInHand(InteractionHand.OFF_HAND, drone);
        RocketItem.setFuelLevel(cargo, CargoMission.DRONE_FUEL);
        withoutMoonChanges(helper, moon, () -> helper.assertFalse(
                CargoMission.dispatch(level, player, cargo, drone), "A drone launched without a deployed rover"));
        helper.assertValueEqual(drone.getCount(), 1, "Failed launch consumed the T3 drone");
        helper.assertValueEqual(RocketItem.fuelLevel(cargo), CargoMission.DRONE_FUEL, "Failed drone launch debited fuel");

        launchPayload(helper, moon, player, cargo, new ItemStack(AstralContent.ORBITAL_SATELLITE_TIER_3.get()),
                CargoMission.SATELLITE_FUEL);
        helper.assertValueEqual(roundTrip(helper, data).payloadTier(owner), 3, "The active satellite lost its tier on reload");
        int satelliteClaim = CargoMission.SATELLITE_DURATION + 5;
        helper.runAfterDelay(satelliteClaim, () -> {
            claimPayload(helper, moon, player, menu);
            helper.assertValueEqual(data.planet(owner).mappedPercent(), 66, "MK III satellite must map 8 of 12 sectors");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.coverageRemaining(3, PlanetaryMissionData.PlanetState.ROVER_COVERAGE), 0,
                    "Three sectors must already satisfy the rover coverage");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.coverageRemaining(3, PlanetaryMissionData.PlanetState.DRONE_COVERAGE), 1,
                    "Three sectors must still leave one sector for the drone coverage");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.discoveryRemaining(3), 2,
                    "Three sectors require two more for intermediate coverage");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.discoveryRemaining(8), 0,
                    "Eight sectors meet the rare discovery coverage threshold");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.discoveryRemaining(4), 1,
                    "Four sectors need one more for intermediate coverage");
            helper.assertValueEqual(PlanetaryMissionData.PlanetState.discoveryRemaining(12), 0,
                    "Full coverage must have no remaining discovery");
            launchPayload(helper, moon, player, cargo, new ItemStack(AstralContent.LUNAR_ROVER_TIER_2.get()),
                    CargoMission.ROVER_FUEL);
            helper.assertValueEqual(roundTrip(helper, data).payloadTier(owner), 2, "The active rover lost its tier on reload");
        });
        int roverClaim = satelliteClaim + CargoMission.ROVER_DURATION + 5;
        helper.runAfterDelay(roverClaim, () -> {
            claimPayload(helper, moon, player, menu);
            var planet = roundTrip(helper, data).planet(owner);
            helper.assertValueEqual(planet.mappedPercent(), 83, "Persisted mapped coverage after T2 rover (10 of 12)");
            helper.assertValueEqual(planet.surfaceRovers(), 1, "Persisted rover count");
            helper.assertValueEqual(planet.activeSatellites(), 1, "Persisted satellite count");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.LUNAR_CRYSTAL.get()), 3, "Reward from a T2 rover");
            for (int i = 0; i < 2; i++) {
                helper.assertTrue(data.start(owner, MissionType.SATELLITE, clock(level), 1), "Could not add a satellite for coverage");
                data.complete(owner, MissionStatus.SATELLITE_READY);
            }
            helper.assertValueEqual(data.planet(owner).discoveryTier(), 3, "MK III sensor preserves rare discovery at full coverage");
            launchPayload(helper, moon, player, cargo, new ItemStack(AstralContent.MINING_DRONE_TIER_2.get()),
                    CargoMission.DRONE_FUEL);
        });
        int tierTwoClaim = roverClaim + CargoMission.DRONE_DURATION + 5;
        helper.runAfterDelay(tierTwoClaim, () -> {
            claimPayload(helper, moon, player, menu);
            helper.assertValueEqual(player.getInventory().countItem(Items.RAW_IRON), 24, "T2 drone raw iron");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.MINING_DRONE_TIER_2.get()), 0, "MK II must remain consumable");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.LUNAR_CRYSTAL.get()), 7, "T2 drone lunar crystal");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.LUNAR_ICE.get()), 0, "A T2 drone obtained T3-exclusive lunar ice");
            helper.assertTrue(data.start(owner, MissionType.SATELLITE, clock(level), 1), "Could not add the final satellite");
            data.complete(owner, MissionStatus.SATELLITE_READY);
            helper.assertValueEqual(data.planet(owner).discoveryTier(), 3, "Full coverage must reach discovery tier 3");
            launchPayload(helper, moon, player, cargo, drone, CargoMission.DRONE_FUEL);
            var restored = roundTrip(helper, data);
            long now = clock(level);
            helper.assertValueEqual(restored.payloadTier(owner), 3, "The active drone lost its tier on reload");
            helper.assertValueEqual(restored.recoverableDrone(SurveyTarget.MOON, owner).getHoverName().getString(),
                    "MK III QA", "Exact recoverable payload components must survive reload");
            helper.assertValueEqual(restored.view(owner, now + CargoMission.DRONE_DURATION),
                    MissionStatus.DRONE_READY, "Reload changed the drone completion deadline");
        });
        helper.runAfterDelay(tierTwoClaim + CargoMission.DRONE_DURATION + 5, () -> {
            claimPayload(helper, moon, player, menu);
            helper.assertValueEqual(player.getInventory().countItem(Items.RAW_IRON), 56, "Combined drone raw iron");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.LUNAR_CRYSTAL.get()), 15, "Combined lunar crystal rewards");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.LUNAR_ICE.get()), 3, "T3 drone lunar ice at full discovery");
            helper.assertFalse(menu.clickMenuButton(player, PlanetaryControllerMenu.CLAIM), "T3 reward was claimable twice");
            helper.assertValueEqual(player.getInventory().countItem(AstralContent.MINING_DRONE_TIER_3.get()), 1, "Exactly one MK III must be recovered");
            helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(stack ->
                    stack.is(AstralContent.MINING_DRONE_TIER_3.get()) && stack.getHoverName().getString().equals("MK III QA")), "Recovered drone lost its name");
            helper.assertTrue(data.recoverableDrone(SurveyTarget.MOON, owner).isEmpty(), "Claim did not clear the recoverable payload");
            var remaining = roundTrip(helper, data).planet(owner);
            helper.assertValueEqual(remaining.remainingMineral(1), 520, "Common reserve must persist after both collections");
            helper.assertValueEqual(remaining.remainingMineral(2), 132, "Intermediate reserve must persist");
            helper.assertValueEqual(remaining.remainingMineral(3), 45, "Rare reserve must persist");
            Player depletedPlayer = helper.makeMockPlayer(GameType.SURVIVAL); UUID depleted = depletedPlayer.getUUID();
            helper.assertTrue(data.start(depleted, MissionType.SATELLITE, clock(level), 1), "Finite deposit satellite setup");
            data.complete(depleted, MissionStatus.SATELLITE_READY);
            helper.assertTrue(data.start(depleted, MissionType.ROVER, clock(level), 1), "Finite deposit rover setup");
            data.complete(depleted, MissionStatus.ROVER_READY);
            for (int i = 0; i < 8; i++) {
                helper.assertTrue(data.start(depleted, MissionType.DRONE, clock(level), 2), "Finite reserve drone setup");
                data.complete(depleted, MissionStatus.DRONE_READY);
            }
            helper.assertTrue(roundTrip(helper, data).planet(depleted).miningYield(2).empty(), "Depleted reserve must survive reload");
            var depletedRocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
            RocketItem.setFuelLevel(depletedRocket, CargoMission.DRONE_FUEL);
            var depletedDrone = new ItemStack(AstralContent.MINING_DRONE_TIER_2.get());
            helper.assertValueEqual(CargoMission.of(depletedDrone).readiness(level, depletedPlayer, depletedRocket),
                    CargoMission.Status.DEPOSIT_DEPLETED, "Exhausted deposit should refuse a launch");
            helper.assertFalse(CargoMission.dispatch(level, depletedPlayer, depletedRocket, depletedDrone), "Exhausted launch must be rejected");
            helper.assertValueEqual(RocketItem.fuelLevel(depletedRocket), CargoMission.DRONE_FUEL, "Rejected launch must preserve fuel");
            helper.assertValueEqual(depletedDrone.getCount(), 1, "Rejected launch must preserve payload");
            helper.assertTrue(data.start(depleted, MissionType.SATELLITE, clock(level), 1), "Survey expansion setup");
            data.complete(depleted, MissionStatus.SATELLITE_READY);
            helper.assertValueEqual(data.planet(depleted).remainingMineral(1), 144, "New mapped sectors must extend reserves, not reset old ones");
            helper.succeed();
        });
    }

    private static void launchPayload(GameTestHelper helper, ServerLevel moon, Player player,
                                      ItemStack cargo, ItemStack payload, int fuel) {
        RocketItem.setFuelLevel(cargo, fuel);
        player.setItemInHand(InteractionHand.OFF_HAND, payload);
        withoutMoonChanges(helper, moon, () -> helper.assertTrue(
                CargoMission.dispatch(helper.getLevel(), player, cargo, payload), "Tiered payload did not launch"));
        helper.assertTrue(payload.isEmpty(), "The tiered payload was not consumed");
        helper.assertValueEqual(RocketItem.fuelLevel(cargo), 0, "Tiered payload fuel debit");
    }

    private static void claimPayload(GameTestHelper helper, ServerLevel moon, Player player, PlanetaryControllerMenu menu) {
        withoutMoonChanges(helper, moon, () -> helper.assertTrue(
                menu.clickMenuButton(player, PlanetaryControllerMenu.CLAIM), "Tiered payload claim failed"));
    }

    private static void verifyLegacyTier(GameTestHelper helper, UUID owner) {
        var mission = new CompoundTag();
        mission.putString("type", "drone");
        mission.putLong("ready_at", 1234L);
        var missions = new CompoundTag();
        missions.put(owner.toString(), mission);
        var data = new CompoundTag();
        data.put("missions", missions);
        var planetState = new CompoundTag();
        planetState.putInt("satellites", 1);
        planetState.putInt("rovers", 0);
        planetState.putInt("sectors", 2);
        var planets = new CompoundTag();
        planets.put(owner.toString(), planetState);
        data.put("planets", planets);
        var root = new CompoundTag();
        root.put("missions", data);
        var legacy = TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), root)
                .read("missions", PlanetaryMissionData.CODEC)
                .orElseThrow(() -> helper.assertionException("Could not decode a mission saved before equipment tiers"));
        helper.assertValueEqual(legacy.payloadTier(owner), 1, "A legacy mission did not default to T1");
        helper.assertValueEqual(legacy.planet(owner).mappedSectors(), 6,
                "A legacy planet saved on the 4-sector scale did not migrate to 12 sectors");
        helper.assertValueEqual(legacy.view(owner, 1233L), MissionStatus.DRONE_IN_FLIGHT, "Legacy mission state before its deadline");
        helper.assertValueEqual(legacy.view(owner, 1234L), MissionStatus.DRONE_READY, "Legacy mission lost its deadline");
    }

    private static PlanetaryControllerMenu menu(GameTestHelper helper, BlockPos position, Player player) {
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 1.5);
        var menu = new PlanetaryControllerMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), position));
        player.containerMenu = menu;
        return menu;
    }

    private static long clock(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    private static PlanetaryMissionData roundTrip(GameTestHelper helper, PlanetaryMissionData data) {
        var lookup = helper.getLevel().registryAccess();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        saved.store("missions", PlanetaryMissionData.CODEC, data);
        return TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult())
                .read("missions", PlanetaryMissionData.CODEC)
                .orElseThrow(() -> helper.assertionException("Could not decode the planetary missions"));
    }

    private static void withoutMoonChanges(GameTestHelper helper, ServerLevel moon, Runnable action) {
        // GameTestServer may not instantiate custom dimensions. A remote mission must not create one.
        if (moon == null) {
            action.run();
            ServerLevel after = helper.getLevel().getServer().getLevel(
                    ResourceKey.create(Registries.DIMENSION, MoonSurvival.MOON_DIMENSION));
            helper.assertTrue(after == null, "Mission action loaded the lunar dimension");
            return;
        }
        // Sample synchronously so independent Moon GameTests may progress on other ticks.
        int loadedChunks = moon.getChunkSource().getLoadedChunksCount();
        LongSet forcedChunks = new LongOpenHashSet(moon.getForceLoadedChunks());
        action.run();
        helper.assertValueEqual(moon.getChunkSource().getLoadedChunksCount(), loadedChunks, "Mission action loaded lunar chunks");
        helper.assertValueEqual(moon.getForceLoadedChunks(), forcedChunks, "Mission action changed lunar chunk tickets");
    }
}
