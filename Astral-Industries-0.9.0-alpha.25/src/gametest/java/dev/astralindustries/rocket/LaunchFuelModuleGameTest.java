package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.OilFluids;
import dev.astralindustries.industrial.PropellantFluids;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.AstralSounds;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LaunchFuelModuleGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "launch_fuel_module"),
                (Consumer<GameTestHelper>) LaunchFuelModuleGameTest::exercise));
    }

    private record SoundProbe(Level level, BlockPos pos, java.util.concurrent.atomic.AtomicInteger count) {}
    private static SoundProbe refuelProbe;

    @SubscribeEvent
    public static void recordRefuelSound(PlayLevelSoundEvent.AtPosition event) {
        SoundProbe probe = refuelProbe;
        if (probe != null && event.getLevel() == probe.level()
                && event.getPosition().equals(Vec3.atCenterOf(probe.pos()))
                && event.getSound() != null && event.getSound().value() == AstralSounds.REFUEL.get()) {
            probe.count().incrementAndGet();
        }
    }

    private static void exercise(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos module = new BlockPos(1, 125, 1);
        BlockPos innerPad = module.east();
        BlockPos deck = module.east(4);
        BlockPos absolute = helper.absolutePos(module);
        BlockPos pad = helper.absolutePos(deck);
        Direction facing = Direction.getApproximateNearest(pad.getX() - absolute.getX(), 0, pad.getZ() - absolute.getZ());
        var block = Machines.LAUNCH_FUEL_MODULE.get();
        var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        helper.setBlock(module, block);
        level.setBlockAndUpdate(absolute, state);
        RocketLaunchGameTest.setDeck(helper, deck, 7, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 1.5);
        var reservoir = helper.getBlockEntity(module, LaunchFuelModuleEntity.class);
        var receiver = level.getCapability(Capabilities.Fluid.BLOCK, absolute, facing.getOpposite());
        helper.assertTrue(receiver != null, "The pipe must be able to connect behind the module");
        helper.assertTrue(level.getCapability(Capabilities.Fluid.BLOCK, absolute, facing) == null,
                "The side facing the deck must be reserved for refueling the vehicle");
        var fuel = FluidResource.of(PropellantFluids.ROCKET_FUEL.get());
        try (var transfer = Transaction.openRoot()) {
            helper.assertValueEqual(receiver.insert(FluidResource.of(OilFluids.STILL.get()), 1000, transfer), 0,
                    "Raw oil must never enter the rocket fuel module");
            helper.assertValueEqual(receiver.insert(fuel, 115, transfer), 115, "Accept sub-unit volume from pipes");
        }
        helper.assertValueEqual(reservoir.reserveMb(false), 0, "An aborted pipe transaction must not add fuel");
        try (var transfer = Transaction.openRoot()) {
            helper.assertValueEqual(receiver.insert(fuel, 115, transfer), 115, "Commit fuel through the fluid capability");
            transfer.commit();
        }
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        var front = new BlockHitResult(Vec3.atCenterOf(absolute), facing, absolute, false);
        var rocketBucket = dev.astralindustries.industrial.FluidNetwork.ROCKET_BUCKET.get();
        var coldBucket = dev.astralindustries.industrial.FluidNetwork.CRYOGENIC_BUCKET.get();
        var cueCount = new java.util.concurrent.atomic.AtomicInteger();
        refuelProbe = new SoundProbe(level, absolute, cueCount);
        try {
            player.setItemInHand(hand, new ItemStack(rocketBucket));
            helper.assertValueEqual(block.useItemOn(player.getItemInHand(hand), state, level, absolute, player, hand, front),
                    net.minecraft.world.InteractionResult.FAIL, "Deck-facing side rejects buckets");
            helper.assertTrue(player.getItemInHand(hand).is(rocketBucket), "Rejected bucket retained");
            helper.assertValueEqual(reservoir.reserveMb(false), 115, "Rejected bucket adds no fluid");
            helper.assertValueEqual(cueCount.get(), 0, "Rejected bucket must stay silent");
            helper.assertTrue(block.useItemOn(player.getItemInHand(hand), state, level, absolute, player, hand, hit).consumesAction(),
                    "Rocket fuel bucket transfers");
            helper.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET), "Empty bucket returned");
            helper.assertValueEqual(reservoir.reserveMb(false), 1115, "Exactly 1000 mB transferred");
            helper.assertValueEqual(cueCount.get(), 1, "Successful bucket transfer emits refueling cue");
            helper.assertValueEqual(block.useItemOn(player.getItemInHand(hand), state, level, absolute, player, hand, hit),
                    net.minecraft.world.InteractionResult.FAIL, "Empty bucket cannot extract reserve");
            helper.assertValueEqual(reservoir.reserveMb(false), 1115, "No fuel extracted");
            player.setItemInHand(hand, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
            helper.assertValueEqual(block.useItemOn(player.getItemInHand(hand), state, level, absolute, player, hand, hit),
                    net.minecraft.world.InteractionResult.FAIL, "Wrong fluid rejected");
            helper.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.WATER_BUCKET), "Wrong fluid retained");
            for (int i = 0; i < 2; i++) {
                player.setItemInHand(hand, new ItemStack(coldBucket));
                helper.assertTrue(block.useItemOn(player.getItemInHand(hand), state, level, absolute, player, hand, hit).consumesAction(),
                        "Cryogenic bucket transfers");
                helper.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET), "Cryogenic bucket emptied");
            }
            helper.assertValueEqual(reservoir.reserveMb(true), 2000, "Exact cryogenic reserve");
            // Preserve the total reserves of the original flight/refueling test.
            var standard = new ItemStack(AstralContent.ROCKET_FUEL.get(), 6);
            var cold = new ItemStack(AstralContent.CRYOGENIC_FUEL.get(), 9);
            helper.assertTrue(block.useItemOn(standard, state, level, absolute, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Standard fuel must load from canisters");
            helper.assertTrue(block.useItemOn(cold, state, level, absolute, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Cryogenic fuel must load from canisters");
            helper.assertValueEqual(cueCount.get(), 1, "Bucket and capsule actions share refueling cue cooldown");
            helper.assertTrue(standard.isEmpty() && cold.isEmpty(), "Loaded canisters must be consumed once");
        } finally {
            refuelProbe = null;
        }
        var fresh = new ItemStack(AstralContent.ROCKET_TIER_5.get());
        RocketItem.setDestination(fresh, RocketLaunchPadBlock.chartRoute(FlightSite.TRITON));
        player.setItemInHand(InteractionHand.MAIN_HAND, fresh);
        var padHit = new BlockHitResult(Vec3.atCenterOf(pad), Direction.UP, pad, false);
        helper.assertTrue(Machines.ROCKET_LAUNCH_PAD.get().useItemOn(fresh, level.getBlockState(pad),
                level, pad, player, InteractionHand.MAIN_HAND, padHit).consumesAction(), "The rocket should deploy");
        var rocket = level.getEntitiesOfClass(BoardableRocketEntity.class, new AABB(pad)).getFirst();

        helper.useBlock(module, player);
        helper.assertTrue(player.containerMenu instanceof LaunchFuelMenu, "The console must open its fuel menu");
        var menu = (LaunchFuelMenu) player.containerMenu;
        helper.assertValueEqual(menu.roundTripFuel(), 56, "The console should read the linked trip");
        helper.assertFalse(menu.clickMenuButton(player, -1), "Invalid commands must be ignored");
        helper.assertTrue(menu.clickMenuButton(player, LaunchFuelMenu.TRANSFER_CRYOGENIC), "The docked rocket must accept cryogenics");
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket.getItem()), 0, "Fuel must not teleport into the tank");
        helper.runAfterDelay(11, () -> {
            int partial = RocketItem.cryogenicFuel(rocket.getItem());
            helper.assertTrue(partial > 0 && partial < 64, "Fueling must progress over time");
            helper.assertTrue(menu.clickMenuButton(player, LaunchFuelMenu.TRANSFER_CRYOGENIC), "Operator can stop fueling");
            helper.runAfterDelay(11, () -> {
                helper.assertValueEqual(RocketItem.cryogenicFuel(rocket.getItem()), partial, "Stopped fueling must conserve fuel");
                helper.assertTrue(menu.clickMenuButton(player, LaunchFuelMenu.TRANSFER_CRYOGENIC), "Operator can resume fueling");
            });
        });
        helper.runAfterDelay(350, () -> {
        helper.assertValueEqual(RocketItem.cryogenicFuel(rocket.getItem()), 64, "Cryogenic tank capacity");
        helper.assertValueEqual(reservoir.reserve(true), 16, "Excess cryogenic fuel must remain in the module");
        helper.assertFalse(menu.clickMenuButton(player, LaunchFuelMenu.TRANSFER_CRYOGENIC), "A full tank must not draw more");
        helper.assertTrue(menu.clickMenuButton(player, LaunchFuelMenu.TRANSFER_STANDARD), "Standard reserve must transfer separately");
        helper.runAfterDelay(55, () -> {
        helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 10, "Standard fuel level");
        helper.assertValueEqual(reservoir.reserveMb(false), 115, "Fuel below one unit must remain in the module");
        helper.assertValueEqual(RocketItem.destination(rocket.getItem()), RocketLaunchPadBlock.chartRoute(FlightSite.TRITON),
                "Fuel transfer must preserve the route");

        var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        reservoir.saveAdditional(data);
        var restored = new LaunchFuelModuleEntity(absolute, state);
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult()));
        helper.assertValueEqual(restored.reserve(true), 16, "Cryogenic reserve must persist");
        helper.assertValueEqual(restored.reserveMb(false), 115, "The fractional standard reserve must persist");
        var legacy = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        legacy.putInt("standard_fuel", 3);
        legacy.putInt("cryogenic_fuel", 8);
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), legacy.buildResult()));
        helper.assertValueEqual(restored.reserveMb(false), 750, "Migrate the existing conventional fuel reserve");
        helper.assertValueEqual(restored.reserveMb(true), 2000, "Migrate the existing cryogenic fuel reserve");
        level.removeBlock(helper.absolutePos(innerPad), false);
        helper.assertTrue(LaunchFuelModuleBlock.dockedRocket(level, absolute, state, player) == null,
                "The module must require a contiguous line of launch pads");
        player.closeContainer();
        helper.succeed();
        });
        });
    }
}
