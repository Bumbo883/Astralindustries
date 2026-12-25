package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import dev.astralindustries.rocket.RocketItem;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class DysonArrayGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "dyson_array"),
                        (Consumer<GameTestHelper>) DysonArrayGameTest::check));
    }

    private static void check(GameTestHelper helper) {
        helper.assertValueEqual(DysonArray.Part.COLLECTOR.fuel(), 14, "Default Dyson collector fuel");
        helper.assertValueEqual(DysonArray.Part.COLLECTOR.duration(), 240, "Default Dyson collector duration");
        helper.assertValueEqual(DysonArray.Part.SEGMENT.fuel(), 20, "Default Dyson segment fuel");
        helper.assertValueEqual(DysonArray.Part.SEGMENT.duration(), 360, "Default Dyson segment duration");
        var batchArray = new DysonArray();
        helper.assertTrue(batchArray.dispatch(3, DysonArray.Part.COLLECTOR, 2, 0), "Batch of 2 collectors must fit an empty sector");
        helper.assertFalse(batchArray.dispatch(3, DysonArray.Part.SEGMENT, 1, 0), "Batch must reserve its sector while in transit");
        helper.assertValueEqual(batchArray.readiness(4, DysonArray.Part.COLLECTOR, 3, 0), DysonArray.Readiness.FULL,
                "Preview must reject oversized batches before launch");
        helper.assertFalse(batchArray.dispatch(4, DysonArray.Part.COLLECTOR, 3, 0), "Batch over sector capacity must be rejected");
        batchArray.deliver(DysonArray.Part.COLLECTOR.duration());
        helper.assertValueEqual(batchArray.collectors(3), 2, "Batched delivery must apply its full count");
        helper.assertTrue(batchArray.dispatch(3, DysonArray.Part.SEGMENT, 2, DysonArray.Part.COLLECTOR.duration()),
                "Batched segments must follow delivered collectors");
        batchArray.deliver(DysonArray.Part.COLLECTOR.duration() + DysonArray.Part.SEGMENT.duration());
        helper.assertValueEqual(batchArray.segments(3), 2, "Batched segments must arrive together");
        var level = helper.getLevel();
        var sender = helper.makeMockPlayer(GameType.SURVIVAL);
        var rocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(rocket, 48);
        var segment = new ItemStack(AstralContent.DYSON_SEGMENT.get());
        helper.assertFalse(CargoMission.dispatch(level, sender, rocket, segment, SurveyTarget.MOON, 0),
                "A sector must receive collectors before a frame");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 48, "Rejected payload spent fuel");
        var collector = new ItemStack(AstralContent.SOLAR_COLLECTOR.get());
        helper.assertTrue(CargoMission.dispatch(level, sender, rocket, collector, SurveyTarget.MOON, 4),
                "Physical cargo must dispatch to the chosen sector");
        helper.assertTrue(collector.isEmpty(), "Collector survived a successful dispatch");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 34, "Collector fuel");
        var array = restore(DysonArray.get(level));
        long now = OrbitalLogistics.clock(level);
        helper.assertValueEqual(array.generation(2), 2, "In-transit collector generated power");
        helper.assertTrue(array.remainingSeconds(4, now) > 0, "Transit was not saved");
        helper.assertFalse(array.dispatch(4, DysonArray.Part.COLLECTOR, now), "Second launch overbooked a sector");
        array.deliver(now + DysonArray.Part.COLLECTOR.duration());
        array.deliver(now + DysonArray.Part.COLLECTOR.duration());
        helper.assertValueEqual(array.collectors(4), 1, "Arrival must apply once to its own sector");
        helper.assertValueEqual(array.collectors(0), 0, "Collector changed the wrong sector");
        helper.assertValueEqual(array.generation(2), 10, "Legacy and swarm generation must coexist");

        long start = now + 400;
        for (var part : DysonArray.Part.values()) {
            for (int wave = 0; wave < 2; wave++) {
                for (int sector = 0; sector < DysonArray.SECTORS; sector++) {
                    if (part == DysonArray.Part.COLLECTOR && sector == 4 && wave == 0) continue;
                    helper.assertTrue(array.dispatch(sector, part, start), "Could not dispatch a valid part to sector " + sector);
                }
                start += part.duration();
                array.deliver(start);
            }
        }
        helper.assertFalse(array.dispatch(0, DysonArray.Part.SEGMENT, start), "Completed sector accepted duplicates");
        helper.assertValueEqual(restore(array).completedSectors(), DysonArray.SECTORS, "Full sphere must persist");
        helper.assertValueEqual(array.generation(0), 96, "Uncalibrated sectors only generate collector output");
        helper.assertValueEqual(restore(array).calibratedSectors(), 0, "New sectors must remain uncalibrated on reload");
        var legacy = DysonArray.CODEC.encodeStart(JsonOps.INSTANCE, array).getOrThrow().getAsJsonObject();
        for (var sector : legacy.getAsJsonArray("sectors")) {
            sector.getAsJsonObject().remove("calibrated");
            sector.getAsJsonObject().remove("calibration_ready_at");
        }
        var migrated = DysonArray.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
        helper.assertValueEqual(migrated.calibratedSectors(), DysonArray.SECTORS, "Legacy completed sectors must retain their operation");
        helper.assertValueEqual(migrated.generation(0), 1000, "Legacy full sphere receives new rated power");
        helper.assertTrue(array.startCalibration(0, start), "First complete sector should calibrate");
        helper.assertFalse(array.startCalibration(0, start), "Calibration cannot be started twice");
        var pending = restore(array);
        pending.deliver(start + DysonArray.CALIBRATION_TICKS - 1);
        helper.assertValueEqual(pending.calibratedSectors(), 0, "Calibration completed early after reload");
        pending.deliver(start + DysonArray.CALIBRATION_TICKS);
        helper.assertValueEqual(pending.calibratedSectors(), 1, "Calibration deadline survives reload");
        helper.assertValueEqual(pending.generation(0), 240, "One calibrated sector unlocks rated output");
        array.deliver(start + DysonArray.CALIBRATION_TICKS);
        start += DysonArray.CALIBRATION_TICKS;
        for (int sector = 1; sector < DysonArray.SECTORS; sector++) helper.assertTrue(array.startCalibration(sector, start), "Complete sector calibration");
        array.deliver(start + DysonArray.CALIBRATION_TICKS);
        helper.assertFalse(array.startCalibration(0, start + DysonArray.CALIBRATION_TICKS), "Calibrated sector cannot repeat");
        helper.assertValueEqual(restore(array).calibratedSectors(), DysonArray.SECTORS, "Calibrated sphere must persist");
        helper.assertValueEqual(array.generation(0), 1000, "Full sphere rated power");

        // A06: receivers share one authoritative per-tick budget instead of multiplying output.
        long budgetTick = start + 10_000;
        helper.assertValueEqual(array.drawSolar(budgetTick, 0, 1000), 1000, "First receiver takes the whole sphere output");
        helper.assertValueEqual(array.drawSolar(budgetTick, 0, 256), 0, "Second receiver must not duplicate the same tick");
        helper.assertValueEqual(array.drawSolar(budgetTick + 1, 0, 100), 100, "Next tick allows a fresh draw");
        helper.assertValueEqual(array.drawSolar(budgetTick + 1, 0, 1000), 900, "Remaining budget is capped by the sphere output");

        var port = OrbitalStation.SOLAR_RECEIVER;
        var oldPort = level.getBlockState(port);
        var oldAbove = level.getBlockState(port.above());
        level.setBlock(port, Machines.ORBITAL_RECEIVER.get().defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(DysonArray.receiverCapacityAtStation(level), 64, "Standard receiver cap");
        level.setBlock(port, Machines.DYSON_RECEIVER.get().defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(DysonArray.receiverCapacityAtStation(level), 1000, "Advanced receiver cap");
        level.setBlock(port.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(DysonArray.receiverCapacityAtStation(level), 0, "Obstruction must cut the link");
        level.setBlock(port.above(), oldAbove, Block.UPDATE_ALL);
        level.setBlock(port, oldPort, Block.UPDATE_ALL);
        helper.succeed();
    }

    private static DysonArray restore(DysonArray array) {
        return DysonArray.CODEC.parse(JsonOps.INSTANCE, DysonArray.CODEC.encodeStart(JsonOps.INSTANCE, array).getOrThrow()).getOrThrow();
    }
}
