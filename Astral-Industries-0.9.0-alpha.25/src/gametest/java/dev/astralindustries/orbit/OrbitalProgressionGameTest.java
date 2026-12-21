package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class OrbitalProgressionGameTest {
    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> helper.register(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "orbital_satellite_launch"),
                (Consumer<GameTestHelper>) OrbitalProgressionGameTest::satelliteLaunch));
    }

    private static void satelliteLaunch(GameTestHelper helper) {
        BlockPos pad = new BlockPos(1, 2, 1);
        helper.setBlock(pad, Machines.ROCKET_LAUNCH_PAD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack satellite = new ItemStack(AstralContent.ORBITAL_SATELLITE.get());
        ItemStack rocket = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(rocket, RocketItem.FUEL_CAPACITY);
        player.setItemInHand(InteractionHand.MAIN_HAND, satellite);
        player.setItemInHand(InteractionHand.OFF_HAND, rocket);
        player.getInventory().add(new ItemStack(AstralContent.ROCKET_FUEL.get(), CargoMission.SATELLITE_FUEL));
        player.setShiftKeyDown(true);
        var pos = helper.absolutePos(pad);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var result = AstralContent.ORBITAL_SATELLITE.get().useOn(
                new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        player.setShiftKeyDown(false);
        helper.assertTrue(result.consumesAction(), "The old entry point should offer guidance");
        helper.assertValueEqual(satellite.getCount(), 1, "Using a satellite on a pad must keep the payload");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), RocketItem.FUEL_CAPACITY, "The old entry point changed the tank");
        helper.assertValueEqual(player.getInventory().countItem(AstralContent.ROCKET_FUEL.get()), CargoMission.SATELLITE_FUEL,
                "The old entry point consumed loose fuel");
        helper.assertFalse(OrbitalProgress.hasSatellite(player), "The old entry point bypassed cargo transport");
        helper.succeed();
    }

    private OrbitalProgressionGameTest() {}
}
