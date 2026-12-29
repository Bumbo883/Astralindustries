package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.SimpleContainer;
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
                new Tier(RocketProfile.TIER_6, AstralContent.INTERSTELLAR_ROCKET.get(), 96, true),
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
            helper.assertValueEqual(FlightSite.canFly(RocketProfile.TIER_5, FlightSite.STATION, site),
                    site != FlightSite.PROXIMA_B && site != FlightSite.EVENTIDE, "T5 accessibility for " + site);
            helper.assertValueEqual(FlightSite.canFly(RocketProfile.TIER_6, FlightSite.STATION, site),site != FlightSite.EVENTIDE,
                    "The T6 should reach " + site);
        }
        int tritonRoundTrip = FlightSite.roundTripFuel(FlightSite.STATION, FlightSite.TRITON);
        helper.assertValueEqual(tritonRoundTrip, 56, "Triton round trip cost");
        helper.assertTrue(tritonRoundTrip <= RocketProfile.TIER_5.fuelCapacity(), "T5 round-trip capacity");
        helper.assertTrue(FlightSite.transitTicks(FlightSite.STATION, FlightSite.TRITON)
                > FlightSite.transitTicks(FlightSite.STATION, FlightSite.TITAN), "Outer routes must take longer");
        checkInterstellarFlight(helper);
        for (var profile : RocketProfile.values()) helper.assertValueEqual(FlightSite.canFly(profile,FlightSite.EARTH,FlightSite.EVENTIDE), profile == RocketProfile.TIER_6,"Eventide exclusive T6");
        helper.assertTrue(FlightSite.canFly(RocketProfile.TIER_6,FlightSite.EVENTIDE,FlightSite.EARTH),"Eventide emergency return");
        helper.assertValueEqual(FlightSite.departureFuel(FlightSite.EARTH,FlightSite.EVENTIDE,false),80,"Reserve both Eventide legs");
        helper.assertValueEqual(FlightSite.departureFuel(FlightSite.EVENTIDE,FlightSite.EARTH,true),40,"No unnecessary return reserve");
        helper.assertTrue(FlightSite.usesCryogenicFuel(FlightSite.EARTH,FlightSite.EVENTIDE),"Eventide cryogenic outbound");
        helper.assertFalse(FlightSite.canFly(RocketProfile.TIER_6,FlightSite.EVENTIDE,FlightSite.PROXIMA_B),"EH1 only Earth return");
        // Geometry contract: bounded, dry 7x7 center; irregular coast and shelf for two seeds.
        for(long seed : new long[]{42L,507921L}){
            int shallow=0, land=0, sea=0;
            for(int x=-48;x<=48;x++)for(int z=-48;z<=48;z++){
                int y=dev.astralindustries.eventide.EventideOutcrop.surface(seed,x,z,40);
                if(Math.abs(x)<=3&&Math.abs(z)<=3)helper.assertValueEqual(y,99,"Dry central outcrop");
                if(Math.abs(x)>40||Math.abs(z)>40)helper.assertTrue(y<96,"No dispersed islands");
                if(y>=96)land++;else {sea++;int depth=95-y;if(depth>=2&&depth<=8)shallow++;}
            }
            helper.assertTrue(land>49&&sea>land*8&&shallow>0,"Small natural outcrop with shallow access");
        }
        helper.succeed();
    }

    private static void checkInterstellarFlight(GameTestHelper helper) {
        var recipe = RocketAssemblyRecipe.T6;
        helper.assertValueEqual(recipe.benchLevel(), 3, "Interstellar assembly bench tier");
        helper.assertTrue(recipe.requirement(3).is(AstralContent.ADVANCED_PROPULSION_CORE.get()), "T6 requires antimatter propulsion");
        var inputs = new SimpleContainer(RocketAssemblyRecipe.INPUT_COUNT);
        for (int slot = 0; slot < inputs.getContainerSize(); slot++) inputs.setItem(slot, recipe.requirement(slot));
        helper.assertTrue(recipe.matches(inputs), "The assembled T6 inputs should match");
        inputs.setItem(3, new ItemStack(AstralContent.ORBITAL_NAVIGATION_CORE.get()));
        helper.assertFalse(recipe.matches(inputs), "A solar-system core must not substitute for the advanced core");

        var rocket = recipe.output();
        var proxima = FlightSite.PROXIMA_B;
        var earth = FlightSite.EARTH;
        helper.assertValueEqual(FlightSite.fromChart(new ItemStack(AstralContent.PROXIMA_CHART.get())), proxima, "Chart destination");
        helper.assertValueEqual(FlightSite.departureFuel(earth, proxima, false), 80, "Outbound flights to Proxima must reserve return fuel");
        helper.assertValueEqual(FlightSite.departureFuel(earth, proxima, true), 80, "Arrival by module still requires a return reserve");
        helper.assertValueEqual(FlightSite.departureFuel(proxima, earth, false), 40, "Linked return needs only one leg of fuel");
        helper.assertValueEqual(FlightSite.departureFuel(proxima, earth, true), 40, "An unavailable return pad must allow a module landing with one leg of fuel");
        helper.assertValueEqual(FlightSite.departureFuel(earth, FlightSite.MOON, true), 16, "Earlier destinations still reserve return fuel for module landings");
        helper.assertValueEqual(FlightSite.transitTicks(earth, proxima), 640, "Interstellar cruise duration");
        helper.assertValueEqual(FlightSite.roundTripFuel(earth, proxima), 80, "Cryogenic round-trip reserve");
        var outbound = RocketLaunchPadBlock.TravelFuel.between(earth, proxima);
        var inbound = RocketLaunchPadBlock.TravelFuel.between(proxima, earth);
        RocketItem.setFuelLevel(rocket, 96);
        helper.assertFalse(outbound.hasEnough(rocket), "Conventional fuel cannot power the route");
        RocketItem.setCryogenicFuel(rocket, 96);
        RocketLaunchPadBlock.prepareReturn(rocket, helper.getLevel(), new BlockPos(8, 65, 8), false, outbound);
        helper.assertValueEqual(RocketLaunchPadBlock.destinationSite(rocket), FlightSite.at(helper.getLevel()), "Return should link to departure world");
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 56, "Cryogenic fuel after outbound flight");
        helper.assertTrue(inbound.hasEnough(rocket), "Return must be possible after outbound flight");
        inbound.spend(rocket);
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket), 16, "Cryogenic fuel after return");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 96, "Conventional tank must remain full");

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
