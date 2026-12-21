package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.OrbitalLogistics.Payload;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketItem;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class OrbitalLogisticsGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "orbital_cargo_dispatch"),
                    (Consumer<GameTestHelper>) OrbitalLogisticsGameTest::dispatch);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "orbital_station_expansion"),
                    (Consumer<GameTestHelper>) OrbitalLogisticsGameTest::expansion);
        });
    }

    private static void dispatch(GameTestHelper helper) {
        var level = helper.getLevel();
        var sender = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack rocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        ItemStack collector = new ItemStack(AstralContent.SOLAR_COLLECTOR.get());
        RocketItem.setFuelLevel(rocket, OrbitalLogistics.FUEL - 1);
        helper.assertFalse(CargoMission.dispatch(level, sender, rocket, collector), "Underfueled cargo launch succeeded");
        helper.assertFalse(collector.isEmpty(), "An unsuccessful launch consumed its payload");
        RocketItem.setFuelLevel(rocket, 24);
        helper.assertTrue(CargoMission.dispatch(level, sender, rocket, collector), "Cargo rejected the orbital collector");
        helper.assertTrue(collector.isEmpty(), "The launch did not consume the payload");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 12, "Delivery cost");
        helper.assertValueEqual(OrbitalLogistics.get(level).pending(sender.getUUID()), Payload.SOLAR, "Pending payload");


        long start = 100;
        var fleet = new OrbitalLogistics();
        for (int i = 0; i < OrbitalLogistics.MAX_SATELLITES; i++) {
            helper.assertTrue(fleet.dispatch(UUID.randomUUID(), Payload.SOLAR, start), "Solar slot unavailable");
        }
        helper.assertFalse(fleet.dispatch(UUID.randomUUID(), Payload.SOLAR, start), "Fleet overbooked a solar slot");
        fleet.update(start + 239);
        helper.assertValueEqual(fleet.solarRate(), 0, "Collector supplied energy before deployment");
        fleet = restore(fleet);
        fleet.update(start + 240);
        helper.assertValueEqual(fleet.solarRate(), 8, "Deployment did not restore the right FE rate");
        fleet.update(start + 480);
        helper.assertValueEqual(fleet.solarRate(), 8, "Arrival was applied more than once");
        UUID comms = UUID.randomUUID();
        helper.assertTrue(fleet.dispatch(comms, Payload.COMMUNICATIONS, 600), "Communications launch failed");
        fleet.update(840);
        UUID survey = UUID.randomUUID();
        helper.assertTrue(fleet.dispatch(survey, Payload.SURVEY, 840), "Survey launch failed");
        fleet.update(1_055);
        helper.assertValueEqual(fleet.count(Payload.SURVEY), 1, "Communications failed to accelerate the next arrival");
        helper.assertValueEqual(fleet.oilSurveyTier(), 1, "Saved survey satellites must keep tier one coverage");
        helper.assertTrue(fleet.dispatch(UUID.randomUUID(), Payload.SURVEY_TIER_2, 1_055), "Tier two launch failed");
        helper.assertTrue(fleet.dispatch(UUID.randomUUID(), Payload.SURVEY_TIER_3, 1_060), "Tier three launch failed");
        helper.assertValueEqual(fleet.oilSurveyTier(), 1, "In-transit satellites must not upgrade the scan");
        fleet = restore(fleet);
        fleet.update(1_270);
        helper.assertValueEqual(fleet.oilSurveyTier(), 2, "The first upgraded satellite should raise precision to tier two");
        fleet.update(1_275);
        helper.assertValueEqual(fleet.oilSurveyTier(), 3, "Tier three should take precedence over lower tiers");
        helper.assertValueEqual(restore(fleet).surveySatellites(), 3, "The active survey fleet must persist");
        helper.succeed();
    }

    private static void expansion(GameTestHelper helper) {
        BlockPos anchor = helper.absolutePos(new BlockPos(0, 18, 0));
        var level = helper.getLevel();
        var data = new OrbitalLogistics();
        UUID owner = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();
        helper.assertTrue(data.dispatch(owner, Payload.HABITAT, 0), "Module shipment did not reserve a slot");
        data = restore(data);
        helper.assertFalse(data.dispatch(outsider, Payload.HABITAT, 0), "Two shipments claimed the same expansion");
        helper.assertFalse(data.install(level, owner, 239, anchor), "Module installed before arrival");
        helper.assertFalse(data.install(level, outsider, 240, anchor), "An outsider claimed a module");
        BlockPos obstacle = anchor.offset(4, 2, 4);
        level.setBlock(obstacle, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(data.install(level, owner, 240, anchor), "Module replaced an existing construction");
        helper.assertTrue(level.getBlockState(obstacle).is(Blocks.STONE), "Obstruction was modified");
        helper.assertTrue(level.getBlockState(anchor).isAir(), "A blocked installation partially built the wing");
        helper.assertValueEqual(data.pending(owner), Payload.HABITAT, "Failed placement lost the module");
        level.setBlock(obstacle, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(data.install(level, owner, 240, anchor), "Module could not be retried");
        helper.assertTrue(level.getBlockState(anchor.offset(3, 1, 9)).is(Machines.ROCKET_LAUNCH_PAD.get()), "Missing dock");
        helper.assertTrue(level.getBlockState(anchor.offset(11, 3, 9)).is(Machines.ORBITAL_RECEIVER.get()), "Missing receiver");
        helper.assertTrue(level.getBlockState(anchor.offset(10, 3, 8)).is(Machines.PRESSURE_CONTROLLER.get()), "Missing life support");
        data = restore(data);
        helper.assertValueEqual(data.count(Payload.HABITAT), 1, "Installation did not persist");
        helper.assertFalse(data.install(level, owner, 240, anchor), "Delivered module was installed twice");
        helper.succeed();
    }

    private static OrbitalLogistics restore(OrbitalLogistics data) {
        return OrbitalLogistics.CODEC.parse(JsonOps.INSTANCE,
                OrbitalLogistics.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
    }
}
