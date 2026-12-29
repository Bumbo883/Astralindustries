package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.industrial.MachineMenu;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.RocketItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetaryStationsGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(id("planetary_station_dispatch"), (Consumer<GameTestHelper>) PlanetaryStationsGameTest::dispatch);
            registry.register(id("planetary_station_structure"), (Consumer<GameTestHelper>) PlanetaryStationsGameTest::structure);
            registry.register(id("station_layout_shifted"), (Consumer<GameTestHelper>) PlanetaryStationsGameTest::shiftedLayout);
        });
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, name);
    }

    private static void dispatch(GameTestHelper helper) {
        var level = helper.getLevel();
        var pilot = helper.makeMockServerPlayerInLevel();
        var kit = new ItemStack(AstralContent.PLANETARY_STATION_KIT.get(), 2);
        var rocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(rocket, 32);
        var mission = CargoMission.of(kit, SurveyTarget.MARS);
        helper.assertValueEqual(mission.readiness(level, pilot, rocket), CargoMission.Status.VISIT_REQUIRED,
                "Flight to a surface must precede launch");
        helper.assertFalse(CargoMission.dispatch(level, pilot, rocket, kit, SurveyTarget.MARS),
                "Unvisited route accepted cargo");
        helper.assertValueEqual(kit.getCount(), 2, "Rejected launch consumed a kit");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 32, "Rejected launch consumed fuel");
        var saved = new net.minecraft.nbt.CompoundTag();
        saved.putLong("astral_landing_mars", BlockPos.ZERO.asLong());
        pilot.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, saved);
        helper.assertValueEqual(mission.readiness(level, pilot, rocket), CargoMission.Status.VISIT_REQUIRED,
                "A registered pad alone is not evidence of crewed landing");

        PlanetaryStations.recordLanding(pilot, FlightSite.MARS);
        helper.assertTrue(CargoMission.dispatch(level, pilot, rocket, kit, SurveyTarget.MARS), "Visited destination rejected kit");
        helper.assertValueEqual(kit.getCount(), 1, "Dispatch must use exactly one kit");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 32 - mission.fuel(), "Dispatch must debit route fuel");
        helper.assertValueEqual(mission.readiness(level, pilot, rocket), CargoMission.Status.STATION_RESERVED,
                "Pending delivery did not reserve the destination");
        helper.assertFalse(CargoMission.dispatch(level, pilot, rocket, kit, SurveyTarget.MARS), "Duplicate station shipment succeeded");
        helper.assertFalse(CargoMission.dispatch(level, pilot, rocket, kit, SurveyTarget.MOON), "Mars visit unlocked a different destination");

        var data = PlanetaryStations.get(level);
        var restored = PlanetaryStations.CODEC.parse(JsonOps.INSTANCE,
                PlanetaryStations.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(restored.inTransit(FlightSite.MARS_ORBIT, pilot.getUUID()), "Pending mission did not survive save and load");
        helper.assertFalse(restored.commissioned(FlightSite.MARS_ORBIT, pilot.getUUID()), "An in-transit station is routable");
        helper.assertFalse(restored.finishDelivery(PlanetaryStations.StationKey.legacy(SurveyTarget.MARS), Long.MAX_VALUE, level),
                "Deployment built a station in the wrong dimension");

        var outsider = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(restored.ownsStation(pilot.getUUID(), SurveyTarget.MARS), "Sender must own the dispatched station");
        helper.assertFalse(restored.ownsStation(outsider.getUUID(), SurveyTarget.MARS), "Outsider must not own the station");
        helper.assertValueEqual(PlanetaryStations.moduleGate(pilot.getUUID(), false, 0, pilot.getUUID(), StationModule.STORAGE),
                PlanetaryStations.ModuleResult.NO_STATION, "Uncommissioned station must reject installs");
        helper.assertValueEqual(PlanetaryStations.moduleGate(pilot.getUUID(), true, 0, outsider.getUUID(), StationModule.STORAGE),
                PlanetaryStations.ModuleResult.NOT_OWNER, "Non-owner must not install station modules");
        helper.assertTrue(PlanetaryStations.moduleGate(pilot.getUUID(), true, 0, pilot.getUUID(), StationModule.STORAGE) == null,
                "Owner install must be allowed to build");
        helper.assertValueEqual(PlanetaryStations.moduleGate(pilot.getUUID(), true, StationModule.STORAGE.mask(), pilot.getUUID(), StationModule.STORAGE),
                PlanetaryStations.ModuleResult.INSTALLED, "Duplicate module must be rejected");

        var earth = EarthStationRegistry.get(level);
        helper.assertTrue(earth.owner() == null, "Earth station must start unowned in a fresh world");
        helper.assertTrue(earth.adopt(pilot.getUUID()), "First pilot must adopt the Earth station");
        helper.assertFalse(earth.adopt(outsider.getUUID()), "Second pilot must not steal the Earth station");
        helper.assertTrue(earth.owns(pilot.getUUID()), "Adopting pilot must own the Earth station");
        helper.assertFalse(earth.owns(outsider.getUUID()), "Outsider must not own the Earth station");
        helper.assertValueEqual(earth.dock(), OrbitalStation.DOCK, "Earth station dock must default to the legacy position");
        helper.assertValueEqual(earth.slotOf(outsider.getUUID()), 1, "Second Earth pilot must take slot 1");
        helper.assertValueEqual(earth.layoutOf(outsider.getUUID()).dock(), new BlockPos(69, 80, 5), "Slot 1 Earth dock position");

        helper.assertTrue(data.dispatch(SurveyTarget.MARS, outsider.getUUID(), 0), "Second player must get an own planetary station");
        helper.assertTrue(data.reserved(SurveyTarget.MARS, outsider.getUUID()), "Own dispatch must reserve the destination");
        helper.assertTrue(data.ownsStation(outsider.getUUID(), SurveyTarget.MARS), "Second player must own their station");
        helper.assertValueEqual(data.layoutFor(level, outsider.getUUID(), SurveyTarget.MARS), OrbitalStation.DEFAULT,
                "Uncommissioned own station must still use the legacy layout");

        for (var target : SurveyTarget.values()) {
            var surface = target.site();
            var orbit = surface.orbit();
            if (target == SurveyTarget.PROXIMA_B || target == SurveyTarget.EVENTIDE) { helper.assertTrue(orbit == null, "Remote-only destination without station"); helper.assertFalse(data.dispatch(target, outsider.getUUID(),0), "Nonexistent station rejected"); continue; }
            helper.assertTrue(orbit != null && orbit.isStation() && orbit.surface() == surface, "Missing orbit: " + surface);
            helper.assertValueEqual(orbit.minimumTier(), surface.minimumTier(), "Incorrect station tier");
            helper.assertValueEqual(FlightSite.fuelCost(surface, orbit), 4, "Local transfer fuel");
        }
        helper.assertTrue(FlightSite.usesCryogenicFuel(FlightSite.TITAN, FlightSite.TITAN_ORBIT), "Titan transfer must use cryogenic fuel");
        helper.succeed();
    }

    private static void structure(GameTestHelper helper) {
        var level = helper.getLevel();
        var dock = OrbitalStation.DOCK;
        var legacyMarker = new BlockPos(1, 79, 1);
        var legacyStorageMount = new BlockPos(2, 80, 7);
        level.setBlock(legacyMarker, Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(dock, Machines.ROCKET_LAUNCH_PAD.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(legacyStorageMount, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(OrbitalStation.preparePlanetary(level), dock, "Existing station dock position");
        helper.assertTrue(level.getBlockState(legacyStorageMount).is(Blocks.IRON_BLOCK), "Legacy storage mount was overwritten");
        helper.assertTrue(StationModule.STORAGE.isMount(legacyStorageMount), "Legacy storage mount no longer accepts kits");
        helper.assertTrue(level.getBlockState(dock.north(3)).isAir(), "Existing station was regenerated");
        for (var pos : BlockPos.betweenClosed(dock.offset(-1, 0, -1), dock.offset(1, 0, 1))) {
            level.setBlockAndUpdate(pos, Machines.ROCKET_LAUNCH_PAD.get().defaultBlockState());
        }
        var customBlock = dock.north(3);
        level.setBlockAndUpdate(customBlock, Blocks.STONE.defaultBlockState());
        OrbitalStation.prepareDock(level, true, 7);
        helper.assertTrue(level.getBlockState(customBlock).is(Blocks.STONE), "Dock expansion replaced a player block");
        helper.assertTrue(level.getBlockState(legacyStorageMount).is(Blocks.IRON_BLOCK), "Blocked migration relocated a fixture");
        level.setBlockAndUpdate(customBlock, Blocks.AIR.defaultBlockState());
        OrbitalStation.prepareDock(level, true, 7);
        helper.assertTrue(level.getBlockState(StationModule.STORAGE.mount()).is(Blocks.IRON_BLOCK),
                "The legacy fixture should move to the side of a 7×7 deck");
        for (var pos : BlockPos.betweenClosed(dock.offset(-3, 0, -3), dock.offset(3, 0, 3))) {
            helper.assertTrue(level.getBlockState(pos).is(Machines.ROCKET_LAUNCH_PAD.get()), "Migrated deck block missing at " + pos);
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        level.setBlock(legacyMarker, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(StationModule.STORAGE.mount(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        var obstacle = dock.above(2);
        level.setBlock(obstacle, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(OrbitalStation.preparePlanetary(level) == null, "Station overwrote an occupied site");
        helper.assertTrue(level.getBlockState(dock).isAir(), "Blocked station deployment placed partial blocks");
        level.setBlock(obstacle, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(OrbitalStation.preparePlanetary(level), dock, "Planetary station dock position");
        for (var pos : BlockPos.betweenClosed(dock.offset(-3, 0, -3), dock.offset(3, 0, 3))) {
            helper.assertTrue(level.getBlockState(pos).is(Machines.ROCKET_LAUNCH_PAD.get()), "Dock block missing at " + pos);
        }

        var lifeSupport = new BlockPos(12, 82, 11);
        var batteryPos = lifeSupport.east();
        var pressure = (MachineEntity) level.getBlockEntity(lifeSupport);
        var battery = (MachineEntity) level.getBlockEntity(batteryPos);
        helper.assertTrue(pressure != null && battery != null && battery.energy().getAmountAsInt() > 0, "Habitat power system missing");
        battery.tick();
        pressure.tick();
        var operator = helper.makeMockServerPlayerInLevel();
        var menu = new MachineMenu(1, operator.getInventory(), pressure);
        helper.assertValueEqual(menu.work(), 1, "The completed habitat must hold pressure");

        var blockedExtension = new BlockPos(-3, 81, 7);
        level.setBlock(blockedExtension, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(StationModule.STORAGE.build(level), "Expansion overwrote a block");
        helper.assertTrue(level.getBlockState(blockedExtension).is(Blocks.STONE), "Obstruction changed");
        level.setBlock(blockedExtension, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        for (var module : StationModule.values()) {
            helper.assertTrue(level.getBlockState(module.mount()).is(Blocks.IRON_BLOCK), "Missing module mount");
            helper.assertTrue(module.build(level), "Module failed to build: " + module);
            helper.assertFalse(module.build(level), "Module overwrote an existing structure");
        }
        helper.assertTrue(level.getBlockState(new BlockPos(-2, 80, 9)).is(Blocks.BARREL), "Storage missing");
        helper.assertTrue(level.getBlockState(new BlockPos(18, 80, 5)).is(Machines.STATION_REFUELER.get()), "Standard fuel terminal missing");
        helper.assertTrue(level.getBlockState(new BlockPos(18, 80, 9)).is(Machines.CRYOGENIC_REFUELER.get()), "Cryogenic fuel terminal missing");
        helper.assertTrue(level.getBlockState(new BlockPos(9, 80, 19)).is(Machines.ORBITAL_REFINER.get()), "Laboratory missing");

        var shifted = new OrbitalStation.Layout(new BlockPos(33, 79, 1));
        helper.assertValueEqual(OrbitalStation.DEFAULT.dock(), OrbitalStation.DOCK, "Default layout must match the legacy dock");
        helper.assertValueEqual(shifted.dock(), new BlockPos(37, 80, 5), "Shifted layout dock");
        helper.assertValueEqual(shifted.solarReceiver(), new BlockPos(45, 82, 24), "Shifted solar receiver");
        helper.assertValueEqual(StationModule.STORAGE.mount(shifted), new BlockPos(33, 80, 7), "Shifted storage mount");
        helper.assertTrue(StationModule.STORAGE.isMount(new BlockPos(34, 80, 7), shifted), "Shifted storage origin must accept kits");
        helper.assertValueEqual(StationModule.STORAGE.origin(), new BlockPos(2, 80, 7), "Legacy storage origin must be unchanged");
        helper.succeed();
    }

    private static void shiftedLayout(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 2, 2));
        var layout = new OrbitalStation.Layout(origin);
        for (var pos : BlockPos.betweenClosed(layout.core(), layout.end())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        helper.assertValueEqual(OrbitalStation.preparePlanetary(level, layout), layout.dock(), "Shifted planetary station dock position");
        helper.assertTrue(level.getBlockState(layout.core()).is(Blocks.BEDROCK), "Shifted station core marker missing");
        helper.assertTrue(level.getBlockState(layout.dock()).is(Machines.ROCKET_LAUNCH_PAD.get()), "Shifted station dock pad missing");
        helper.assertTrue(level.getBlockState(StationModule.STORAGE.mount(layout)).is(Blocks.IRON_BLOCK), "Shifted storage mount missing");
        helper.assertValueEqual(OrbitalStation.preparePlanetary(level, layout), layout.dock(), "Shifted station must be detected as existing");

        var freeOrigin = layout.dock().offset(12, 0, 12);
        for (var pos : BlockPos.betweenClosed(freeOrigin.offset(0, -1, -4), freeOrigin.offset(10, 5, 4))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(freeOrigin.offset(1, -1, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(StationModule.LABORATORY.build(level, layout, freeOrigin, net.minecraft.core.Direction.EAST),
                "Free module must build at a custom mount along the given axis");
        helper.assertTrue(level.getBlockState(freeOrigin.offset(6, 0, -2)).is(Machines.ORBITAL_REFINER.get()),
                "Free laboratory refiner missing at the expected offset");
        helper.assertFalse(StationModule.LABORATORY.build(level, layout, freeOrigin, net.minecraft.core.Direction.EAST),
                "Free module must not overwrite its own footprint");
        helper.succeed();
    }
}
