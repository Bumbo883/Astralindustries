package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class RocketProfileGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_profiles"),
                        (Consumer<GameTestHelper>) RocketProfileGameTest::profiles));
    }

    private static void profiles(GameTestHelper helper) {
        var tiers = List.of(
                new Tier(RocketProfile.TIER_1, AstralContent.MODULAR_ROCKET.get(), 16, true),
                new Tier(RocketProfile.TIER_2, AstralContent.ROCKET_TIER_2.get(), 24, true),
                new Tier(RocketProfile.TIER_3, AstralContent.ROCKET_TIER_3.get(), 32, true),
                new Tier(RocketProfile.TIER_4, AstralContent.ROCKET_TIER_4.get(), 48, true),
                new Tier(RocketProfile.TIER_5, AstralContent.ROCKET_TIER_5.get(), 64, true),
                new Tier(RocketProfile.CARGO, AstralContent.CARGO_ROCKET.get(), 48, false));
        for (Tier tier : tiers) {
            ItemStack rocket = new ItemStack(tier.item());
            helper.assertValueEqual(RocketItem.profile(rocket), tier.profile(), "Rocket profile for " + tier.profile());
            int capacity = tier.capacity();
            helper.assertValueEqual(RocketItem.fuelCapacity(rocket), capacity, "Tank capacity for " + tier.profile());
            helper.assertValueEqual(tier.profile().canBoard(), tier.boardable(), "Boarding eligibility for " + tier.profile());
            helper.assertValueEqual(RocketItem.fuelLevel(rocket), 0, "A newly crafted rocket must start empty");
            RocketItem.setFuelLevel(rocket, capacity + 1);
            helper.assertValueEqual(RocketItem.fuelLevel(rocket), capacity, "Maximum fuel level for " + tier.profile());
            int cryogenicCapacity = tier.profile().tier() >= 4 ? capacity : 0;
            helper.assertValueEqual(RocketItem.cryogenicCapacity(rocket), cryogenicCapacity, "Cryogenic tank capacity");
            helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 0, "A stack without the component must have an empty tank");
            RocketItem.setCryogenicFuel(rocket, cryogenicCapacity + 1);
            helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), cryogenicCapacity, "Cryogenic fuel capacity limit");
            verifyRoundTrip(helper, rocket, tier, capacity);
            RocketItem.setFuelLevel(rocket, -1);
            helper.assertValueEqual(RocketItem.fuelLevel(rocket), 0, "Minimum fuel level for " + tier.profile());
        }
        helper.assertTrue(FlightSite.canFly(RocketProfile.TIER_1, FlightSite.EARTH, FlightSite.MOON),
                "The first crewed tier reaches the Moon");
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_1, FlightSite.EARTH, FlightSite.MARS),
                "Marte should reject T1 before launch");
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_1, FlightSite.MARS, FlightSite.EARTH),
                "The route also checks the departure site's minimum tier");
        helper.assertTrue(FlightSite.canFly(RocketProfile.TIER_2, FlightSite.STATION, FlightSite.MARS),
                "T2 should be able to depart from the orbital station for Mars");
        helper.assertFalse(FlightSite.canFly(RocketProfile.CARGO, FlightSite.EARTH, FlightSite.MOON),
                "Cargo must remain uncrewed");
        helper.assertValueEqual(FlightSite.fuelCost(FlightSite.EARTH, FlightSite.STATION), 4, "Low orbit fuel cost");
        helper.assertValueEqual(FlightSite.fuelCost(FlightSite.MARS, FlightSite.STATION), 10, "Return from Mars fuel cost");
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_2, FlightSite.STATION, FlightSite.EUROPA),
                "Europa must reject a T2");
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_2, FlightSite.EUROPA, FlightSite.EARTH),
                "Europa departure must require a T3");
        helper.assertTrue(FlightSite.canFly(RocketProfile.TIER_3, FlightSite.STATION, FlightSite.EUROPA),
                "Europa must accept a T3");
        int roundTrip = FlightSite.fuelCost(FlightSite.STATION, FlightSite.EUROPA)
                + FlightSite.fuelCost(FlightSite.EUROPA, FlightSite.STATION);
        helper.assertValueEqual(roundTrip, 28, "Europa round-trip cost");
        helper.assertTrue(roundTrip <= RocketProfile.TIER_3.fuelCapacity(), "The T3 cannot carry enough fuel to return");
        checkTitanFuel(helper);
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_4, FlightSite.STATION, FlightSite.TRITON), "Triton tier requirement");
        for (FlightSite site : FlightSite.values()) {
            helper.assertTrue(FlightSite.canFly(RocketProfile.TIER_5, FlightSite.STATION, site),
                    "The T5 should reach " + site);
        }
        int tritonRoundTrip = FlightSite.roundTripFuel(FlightSite.STATION, FlightSite.TRITON);
        helper.assertValueEqual(tritonRoundTrip, 56, "Triton round trip cost");
        helper.assertTrue(tritonRoundTrip <= RocketProfile.TIER_5.fuelCapacity(), "T5 round-trip capacity");
        helper.assertTrue(FlightSite.transitTicks(FlightSite.STATION, FlightSite.TRITON)
                > FlightSite.transitTicks(FlightSite.STATION, FlightSite.TITAN), "Outer routes must take longer");
        helper.succeed();
    }

    private static void checkTitanFuel(GameTestHelper helper) {
        var rocket = new ItemStack(AstralContent.ROCKET_TIER_4.get());
        RocketItem.setFuelLevel(rocket, 48);
        var outbound = RocketLaunchPadBlock.TravelFuel.between(FlightSite.STATION, FlightSite.TITAN);
        var inbound = RocketLaunchPadBlock.TravelFuel.between(FlightSite.TITAN, FlightSite.STATION);
        helper.assertFalse(outbound.hasEnough(rocket), "Standard fuel must not power the Titan route");
        helper.assertValueEqual(FlightSite.roundTripFuel(FlightSite.STATION, FlightSite.TITAN), 40, "Station readiness threshold");
        RocketItem.setCryogenicFuel(rocket, FlightSite.roundTripFuel(FlightSite.STATION, FlightSite.TITAN));
        helper.assertTrue(outbound.hasEnough(rocket), "Round-trip load could not power departure");
        outbound.spend(rocket);
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 20, "Cryogenic units after landing");
        helper.assertTrue(inbound.hasEnough(rocket), "Round-trip load could not power the return");
        inbound.spend(rocket);
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 0, "Cryogenic units after return");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 48, "Titan trip changed the standard tank");
        helper.assertFalse(RocketLaunchPadBlock.TravelFuel.between(FlightSite.STATION, FlightSite.EUROPA).cryogenic(),
                "Previous routes must use standard propellant");
    }

    private static void verifyRoundTrip(GameTestHelper helper, ItemStack rocket, Tier tier, int capacity) {
        var lookup = helper.getLevel().registryAccess();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        saved.store("rocket", ItemStack.CODEC, rocket);
        ItemStack restored = TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult())
                .read("rocket", ItemStack.CODEC)
                .orElseThrow(() -> helper.assertionException("Could not decode a fueled rocket of profile " + tier.profile()));
        helper.assertTrue(restored.is(tier.item()), "A round-trip changed the rocket item");
        helper.assertValueEqual(RocketItem.profile(restored), tier.profile(), "Persisted rocket profile");
        helper.assertValueEqual(RocketItem.fuelLevel(restored), capacity, "Persisted fuel level");
        helper.assertValueEqual(RocketItem.cryogenicFuel(restored), RocketItem.cryogenicFuel(rocket),
                "Persisted cryogenic fuel level");
    }

    private record Tier(RocketProfile profile, Item item, int capacity, boolean boardable) {}
}
