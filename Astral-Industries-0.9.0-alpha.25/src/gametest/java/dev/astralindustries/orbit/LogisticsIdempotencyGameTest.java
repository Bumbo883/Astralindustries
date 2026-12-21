package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * A02 / TA-06: concurrent dispatches for the same destination/player must be idempotent —
 * the second launch is rejected and neither fuel nor payload is consumed twice.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LogisticsIdempotencyGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "logistics_idempotency"),
                (Consumer<GameTestHelper>) LogisticsIdempotencyGameTest::idempotency));
    }

    private static void idempotency(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(new BlockPos(1, 2, 1), Machines.PLANETARY_CONTROLLER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var data = PlanetaryMissionData.get(level);

        var firstPayload = new ItemStack(AstralContent.ORBITAL_SATELLITE.get());
        var firstRocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(firstRocket, CargoMission.SATELLITE_FUEL);
        helper.assertTrue(CargoMission.dispatch(level, player, firstRocket, firstPayload),
                "First satellite dispatch must start");
        helper.assertTrue(firstPayload.isEmpty(), "First dispatch must consume its payload");
        helper.assertValueEqual(RocketItem.fuelLevel(firstRocket), 0, "First dispatch must debit fuel");

        var secondPayload = new ItemStack(AstralContent.ORBITAL_SATELLITE.get());
        var secondRocket = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(secondRocket, CargoMission.SATELLITE_FUEL);
        helper.assertFalse(CargoMission.dispatch(level, player, secondRocket, secondPayload),
                "Concurrent dispatch for the same destination must be rejected");
        helper.assertValueEqual(secondPayload.getCount(), 1, "Rejected dispatch must keep its payload");
        helper.assertValueEqual(RocketItem.fuelLevel(secondRocket), CargoMission.SATELLITE_FUEL,
                "Rejected dispatch must not debit fuel");
        helper.assertValueEqual(
                data.view(player.getUUID(), dev.astralindustries.orbit.OrbitalLogistics.clock(level)),
                PlanetaryMissionData.MissionStatus.SATELLITE_IN_FLIGHT, "Only one mission must be in flight");
        helper.succeed();
    }
}
