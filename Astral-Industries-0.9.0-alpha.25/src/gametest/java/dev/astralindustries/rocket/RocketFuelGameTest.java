package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class RocketFuelGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_crewed_route"),
                        (Consumer<GameTestHelper>) RocketLaunchGameTest::crewedRoute));
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_boarding"),
                        (Consumer<GameTestHelper>) RocketLaunchGameTest::board));
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_launch_decks"),
                        (Consumer<GameTestHelper>) RocketLaunchGameTest::requireLaunchDecks));
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_launch_deck_revalidation"),
                        (Consumer<GameTestHelper>) RocketLaunchGameTest::revalidateLaunchDeck));
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_refueling"),
                        (Consumer<GameTestHelper>) RocketFuelGameTest::refuel));
    }

    private static void refuel(GameTestHelper helper) {
        var fuel = AstralContent.ROCKET_FUEL.get();
        Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack rocket = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        survival.setItemInHand(InteractionHand.MAIN_HAND, rocket);
        ItemStack canister = new ItemStack(fuel);
        survival.setItemInHand(InteractionHand.OFF_HAND, canister);
        helper.assertFalse(rocket.use(helper.getLevel(), survival, InteractionHand.MAIN_HAND).consumesAction(),
                "Air-use must not bypass the launch fuel module");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 0, "Air-use must not fill a tank");
        helper.assertValueEqual(canister.getCount(), 1, "Air-use must not consume a canister");

        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        GameType.CREATIVE.updatePlayerAbilities(creative.getAbilities());
        var module = new LaunchFuelModuleEntity(BlockPos.ZERO, Machines.LAUNCH_FUEL_MODULE.get().defaultBlockState());
        helper.assertTrue(module.loadCanister(canister, creative, false), "Creative must load a module");
        helper.assertValueEqual(canister.getCount(), 1, "Creative mode must keep its canister");
        ItemStack filled = module.transfer(rocket, false);
        verifySavedFuel(helper, filled);
        RocketLaunchGameTest.launch(helper);
        helper.succeed();
    }

    private static void verifySavedFuel(GameTestHelper helper, ItemStack rocket) {
        helper.assertValueEqual(RocketItem.fuelLevel(rocket.copy()), 1, "Copied rocket fuel level");
        var lookup = helper.getLevel().registryAccess();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        saved.store("rocket", ItemStack.CODEC, rocket);
        var input = TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult());
        ItemStack reloaded = input.read("rocket", ItemStack.CODEC)
                .orElseThrow(() -> helper.assertionException("The fueled rocket could not be decoded"));
        helper.assertTrue(reloaded.is(AstralContent.MODULAR_ROCKET.get()), "The saved stack did not decode to a modular rocket");
        helper.assertValueEqual(RocketItem.fuelLevel(reloaded), 1, "Fuel level after saving and loading the rocket");
    }
}
