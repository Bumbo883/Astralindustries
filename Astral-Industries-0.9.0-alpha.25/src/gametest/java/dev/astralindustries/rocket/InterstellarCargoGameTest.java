package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.CargoMission;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.orbit.DysonArray;
import dev.astralindustries.orbit.OrbitalLogistics;
import dev.astralindustries.registry.AstralContent;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class InterstellarCargoGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "interstellar_cargo"),
                (Consumer<GameTestHelper>) InterstellarCargoGameTest::dispatch));
    }

    private static void dispatch(GameTestHelper helper) {
        var assembly = RocketAssemblyRecipe.INTERSTELLAR_CARGO;
        var rocket = assembly.output();
        helper.assertValueEqual(assembly.benchLevel(), 3, "Interstellar cargo workbench tier");
        helper.assertTrue(assembly.requirement(6).is(AstralContent.PROXIMA_STABILIZATION_COMPONENT.get()), "The rocket must depend on Proxima");
        helper.assertTrue(rocket.is(AstralContent.INTERSTELLAR_CARGO_ROCKET.get()), "Wrong assembled cargo rocket");
        helper.assertFalse(RocketItem.profile(rocket).canBoard(), "Interstellar cargo is uncrewed");
        helper.assertValueEqual(RocketItem.cryogenicCapacity(rocket), 96, "Cryogenic tank capacity");
        helper.assertValueEqual(RocketItem.fuelCapacity(rocket), 0, "Interstellar cargo has no standard tank");

        var tooltip = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        AstralContent.INTERSTELLAR_CARGO_ROCKET.get().appendHoverText(rocket, net.minecraft.world.item.Item.TooltipContext.EMPTY,
                net.minecraft.world.item.component.TooltipDisplay.DEFAULT, tooltip::add, net.minecraft.world.item.TooltipFlag.NORMAL);
        var tooltipKeys = tooltip.stream().map(net.minecraft.network.chat.Component::getContents)
                .filter(net.minecraft.network.chat.contents.TranslatableContents.class::isInstance)
                .map(net.minecraft.network.chat.contents.TranslatableContents.class::cast)
                .map(net.minecraft.network.chat.contents.TranslatableContents::getKey).toList();
        helper.assertTrue(tooltipKeys.contains("tooltip.astral_industries.cargo_supply"), "Cargo controls should appear in the tooltip");
        helper.assertFalse(tooltipKeys.contains("tooltip.astral_industries.rocket_launch"), "Passenger flight controls should not appear for cargo");

        var owner = helper.makeMockServerPlayerInLevel();
        var world = helper.getLevel();
        var collector = new ItemStack(AstralContent.BLACK_HOLE_COLLECTOR.get());
        var solarCollector = new ItemStack(AstralContent.SOLAR_COLLECTOR.get());
        var normal = new ItemStack(AstralContent.CARGO_ROCKET.get());
        RocketItem.setFuelLevel(normal, 48);
        var ringMission = CargoMission.of(collector);
        helper.assertValueEqual(ringMission.readiness(world, owner, normal), Status.INTERSTELLAR_REQUIRED, "Normal cargo bypassed cryogenic mission");
        helper.assertValueEqual(CargoMission.of(solarCollector).readiness(world, owner, rocket), Status.BLACK_HOLE_PAYLOAD_REQUIRED,
                "Interstellar cargo should reserve its bay for ring missions");
        RocketItem.setCryogenicFuel(rocket, 23);
        helper.assertFalse(CargoMission.dispatch(world, owner, rocket, collector), "An underfueled dispatch succeeded");
        helper.assertValueEqual(collector.getCount(), 1, "Rejected dispatch consumed the collector");
        RocketItem.setCryogenicFuel(rocket, 96);
        helper.assertTrue(CargoMission.dispatch(world, owner, rocket, collector), "Ready collector did not launch");
        helper.assertTrue(collector.isEmpty(), "Successful dispatch should consume the collector");
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 72, "Dispatch must debit exactly 24 cryogenic units");
        var ring = BlackHoleArray.get(world);
        helper.assertValueEqual(ring.readiness(0, BlackHoleArray.Part.COLLECTOR, OrbitalLogistics.clock(world)),
                DysonArray.Readiness.BUSY, "Collector did not reach the selected sector queue");
        helper.assertTrue(CargoMission.dispatch(world, owner, normal, solarCollector), "The original cargo route must still launch");
        helper.assertValueEqual(RocketItem.fuelLevel(normal), 36, "Standard cargo cost changed");
        owner.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
        helper.succeed();
    }
}
