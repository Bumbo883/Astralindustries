package dev.astralindustries.rocket;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class RocketLaunchGameTest {
    static void crewedRoute(GameTestHelper helper) {
        // Keep the flight column above the fixtures of other tests in the same batch.
        int z = flightLaneZ(helper);
        BlockPos origin = new BlockPos(2, 120, z);
        BlockPos destination = new BlockPos(4, 120, z);
        BlockPos absoluteOrigin = helper.absolutePos(origin);
        BlockPos absoluteDestination = helper.absolutePos(destination);
        helper.setBlock(origin, Machines.ROCKET_LAUNCH_PAD.get());
        helper.setBlock(destination, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(absoluteOrigin.getX() + 0.5, absoluteOrigin.getY() + 1, absoluteOrigin.getZ() + 2.5);
        ItemStack stack = new ItemStack(AstralContent.ROCKET_TIER_5.get());
        RocketItem.setFuelLevel(stack, 16);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        helper.assertTrue(usePad(helper, destination, player).consumesAction(), "Crewed rockets should bind a route");
        player.setShiftKeyDown(false);
        helper.assertTrue(RocketLaunchPadBlock.hasCrewedClearance(helper.getLevel(), absoluteOrigin, BoardableRocketEntity.ROUTE_CLEARANCE),
                "The test origin's full ascent corridor must be clear");
        helper.assertTrue(RocketLaunchPadBlock.resolveDestination(stack, RocketItem.destination(stack),
                helper.getLevel(), absoluteOrigin, player) != null, "The bound arrival deck must resolve");
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        helper.assertTrue(usePad(helper, origin, player).consumesAction(), "The routed rocket should deploy");
        var rocket = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absoluteOrigin)).getFirst();
        helper.runAfterDelay(8, () -> {
            var menu = openFlightMap(helper, player, rocket);
            helper.assertTrue(menu.status(FlightSite.TRITON.ordinal()) == FlightMapMenu.Status.CHART,
                    "Triton requires its chart");
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.TRITON_CHART.get()));
            helper.assertFalse(menu.clickMenuButton(player, FlightSite.TRITON.ordinal()),
                    "Standard fuel cannot launch to Triton");
            helper.assertFalse(menu.clickMenuButton(player, -1), "An invalid destination must be rejected");
            helper.assertTrue(menu.clickMenuButton(player, FlightMapMenu.LINKED), "The linked destination must board the owner");
        });
        helper.runAfterDelay(8 + BoardableRocketEntity.COUNTDOWN_TICKS + 35, () -> {
            helper.assertTrue(player.getVehicle() == rocket, "The player should stay in the cabin during ascent");
            helper.assertTrue(rocket.getY() > absoluteOrigin.getY() + 2, "A routed rocket must climb before traveling");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 16, "Fuel is committed on arrival");
        });
        helper.runAfterDelay(20 + BoardableRocketEntity.COUNTDOWN_TICKS + BoardableRocketEntity.ASCENT_TICKS, () -> {
            helper.assertTrue(player.getVehicle() instanceof BoardableRocketEntity, "The arrival must keep the pilot aboard");
            var arriving = (BoardableRocketEntity) player.getVehicle();
            helper.assertTrue(arriving != rocket && rocket.isRemoved(), "Only the destination vehicle should remain");
            helper.assertTrue(arriving.descentPercent() > 0 && arriving.getY() > absoluteDestination.getY() + 20,
                    "The staged arrival must begin above the landing deck");
        });
        helper.succeedWhen(() -> {
            var vehicles = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absoluteDestination));
            helper.assertValueEqual(vehicles.size(), 1, "The arriving rocket should remain on the original linked deck");
            var arriving = vehicles.getFirst();
            helper.assertFalse(player.isPassenger(), "The pilot should disembark only after touchdown");
            helper.assertValueEqual(arriving.descentPercent(), 0, "Descent should have completed");
            helper.assertFalse(arriving.isLandingModule(), "An unobstructed deck must use the main rocket");
            ItemStack returned = arriving.getItem();
            helper.assertTrue(returned.is(AstralContent.ROCKET_TIER_5.get()), "The pilot should retain the same tier");
            helper.assertValueEqual(RocketItem.fuelLevel(returned), 8, "A successful crewed route costs eight units");
            helper.assertTrue(RocketItem.destination(returned).endsWith("|" + absoluteOrigin.getX() + "|"
                    + absoluteOrigin.getY() + "|" + absoluteOrigin.getZ()), "The return route should point at departure");
            helper.assertTrue(openFlightMap(helper, player, arriving).status(FlightMapMenu.LINKED) == FlightMapMenu.Status.READY,
                    "The landed rocket must accept a new flight from the arrival deck");
            player.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
        });
    }


    static void board(GameTestHelper helper) {
        // Give the vehicle its own flight corridor, away from neighboring test fixtures.
        BlockPos pad = new BlockPos(2, 145, flightLaneZ(helper));
        BlockPos absolute = helper.absolutePos(pad);
        helper.setBlock(pad, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 2.5);
        ItemStack stack = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(stack, RocketLaunchPadBlock.FUEL_COST + 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(usePad(helper, pad, player).consumesAction(), "The T1 should deploy onto the pad");
        var deployed = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute));
        helper.assertValueEqual(deployed.size(), 1, "Deploying T1 should create one rocket on the test deck");
        var rocket = deployed.getFirst();
        helper.assertFalse(player.isPassenger(), "Deploying the T4 should not board the player");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), RocketLaunchPadBlock.FUEL_COST + 1,
                "Deploying should not consume flight fuel");
        helper.runAfterDelay(5, () -> {
            var menu = openFlightMap(helper, player, rocket);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.TRITON_CHART.get()));
            helper.assertFalse(menu.clickMenuButton(player, FlightSite.TRITON.ordinal()), "A T1 must reject Triton");
            helper.assertTrue(menu.clickMenuButton(player, FlightMapMenu.PRACTICE), "The practice route should board its owner");
            helper.assertTrue(player.getVehicle() == rocket, "The player must ride the rocket entity");
        });
        helper.runAfterDelay(9 + BoardableRocketEntity.COUNTDOWN_TICKS, () -> {
            helper.assertTrue(player.getVehicle() == rocket, "The pilot should remain aboard during ascent");
            helper.assertTrue(rocket.getY() > absolute.getY() + 0.75, "The crewed rocket should ascend");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 1, "Ignition should debit four fuel units");
            player.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
            helper.succeed();
        });
    }

    private static int flightLaneZ(GameTestHelper helper) {
        // A randomly placed GameTest can put the pad and its waiting pilot on opposite sides of the chunk boundary.
        return 8 - Math.floorMod(helper.absolutePos(BlockPos.ZERO).getZ(), 16);
    }

    static void launch(GameTestHelper helper) {
        BlockPos pad = new BlockPos(1, 2, 1);
        helper.setBlock(pad, Machines.ROCKET_LAUNCH_PAD.get());
        BlockPos adjacent = pad.east();
        helper.setBlock(adjacent, Machines.ROCKET_LAUNCH_PAD.get());
        Direction joinedSide = Direction.getApproximateNearest(helper.absolutePos(adjacent).getX() - helper.absolutePos(pad).getX(),
                0, helper.absolutePos(adjacent).getZ() - helper.absolutePos(pad).getZ());
        var edge = switch (joinedSide) {
            case NORTH -> net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH;
            case EAST -> net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST;
            case SOUTH -> net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH;
            case WEST -> net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST;
            default -> throw helper.assertionException("Adjacent launch pad must be horizontal");
        };
        helper.assertBlockProperty(pad, edge, true);
        helper.setBlock(adjacent, net.minecraft.world.level.block.Blocks.AIR);
        helper.assertBlockProperty(pad, edge, false);

        BlockPos blockedOrbitPad = new BlockPos(2, 120, 2);
        BlockPos backupOrbitPad = blockedOrbitPad.east();
        helper.setBlock(backupOrbitPad, Machines.ROCKET_LAUNCH_PAD.get());
        var alternate = LandingApproach.alternateDeck(helper.getLevel(), helper.absolutePos(blockedOrbitPad), null);
        helper.assertTrue(alternate != null && !alternate.module(), "A missing orbital dock must prefer an intact backup pad");
        helper.assertValueEqual(alternate.pos(), helper.absolutePos(backupOrbitPad), "Backup dock position");
        helper.setBlock(backupOrbitPad, net.minecraft.world.level.block.Blocks.AIR);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos navOrigin = new BlockPos(1, 100, 1);
        BlockPos navDestination = new BlockPos(4, 100, 1);
        helper.setBlock(navOrigin, Machines.ROCKET_LAUNCH_PAD.get());
        helper.setBlock(navDestination, Machines.ROCKET_LAUNCH_PAD.get());
        ItemStack routedRocket = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(routedRocket, RocketItem.FUEL_CAPACITY);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, routedRocket);
        player.setShiftKeyDown(true);
        var bindResult = usePad(helper, navDestination, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(bindResult.consumesAction(), "Sneak-use did not bind a destination");
        BlockPos absoluteOrigin = helper.absolutePos(navOrigin);
        BlockPos absoluteDestination = helper.absolutePos(navDestination);
        helper.assertTrue(RocketItem.destination(routedRocket).equals("minecraft:overworld|"
                        + absoluteDestination.getX() + "|" + absoluteDestination.getY() + "|" + absoluteDestination.getZ()),
                "The rocket did not save the selected destination");
        verifySavedRoute(helper, routedRocket);
        var padBlock = (RocketLaunchPadBlock) Machines.ROCKET_LAUNCH_PAD.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.assertTrue(padBlock.useWithoutItem(helper.getLevel().getBlockState(absoluteDestination),
                helper.getLevel(), absoluteDestination, player, new BlockHitResult(
                Vec3.atCenterOf(absoluteDestination), Direction.UP, absoluteDestination, false)).consumesAction(),
                "Sneaking with empty hands should register a landing pad");
        helper.assertValueEqual(RocketLaunchPadBlock.registeredPad(player, FlightSite.EARTH), absoluteDestination,
                "A pad registration should keep its exact destination coordinates");
        player.setShiftKeyDown(false);

        player.teleportTo(absoluteOrigin.getX() + 0.5, absoluteOrigin.getY() + 1.0, absoluteOrigin.getZ() + 0.5);
        var firstTrip = RocketLaunchPadBlock.resolveDestination(routedRocket, RocketItem.destination(routedRocket), helper.getLevel(), absoluteOrigin, player);
        helper.assertTrue(firstTrip != null, "The linked platform must resolve");
        helper.assertValueEqual(firstTrip.approach().pos(), absoluteDestination, "Linked platform coordinates");
        RocketLaunchPadBlock.prepareReturn(routedRocket, helper.getLevel(), absoluteOrigin, false, firstTrip.fuel());
        helper.assertValueEqual(RocketItem.fuelLevel(routedRocket), RocketItem.FUEL_CAPACITY - RocketLaunchPadBlock.NAVIGATION_FUEL_COST,
                "First travel fuel cost");
        helper.assertTrue(RocketItem.destination(routedRocket).equals("minecraft:overworld|"
                        + absoluteOrigin.getX() + "|" + absoluteOrigin.getY() + "|" + absoluteOrigin.getZ()),
                "Successful travel must link the return platform");

        var returnTrip = RocketLaunchPadBlock.resolveDestination(routedRocket, RocketItem.destination(routedRocket), helper.getLevel(), absoluteDestination, player);
        helper.assertTrue(returnTrip != null, "The linked return trip must resolve");
        RocketLaunchPadBlock.prepareReturn(routedRocket, helper.getLevel(), absoluteDestination, false, returnTrip.fuel());
        helper.assertValueEqual(RocketItem.fuelLevel(routedRocket), 0, "Round trip fuel cost");

        player.teleportTo(absoluteOrigin.getX() + 0.5, absoluteOrigin.getY() + RocketLaunchPadBlock.DECK_HEIGHT,
                absoluteOrigin.getZ() + 0.5);
        var noFuelResult = RocketLaunchPadBlock.resolveDestination(routedRocket, RocketItem.destination(routedRocket), helper.getLevel(), absoluteOrigin, player);
        helper.assertTrue(noFuelResult == null, "A trip without navigation fuel unexpectedly succeeded");
        assertPlayerAt(helper, player, absoluteOrigin, "Failed no-fuel trip position");
        helper.assertValueEqual(RocketItem.fuelLevel(routedRocket), 0, "Failed no-fuel trip must not change fuel");

        helper.setBlock(navDestination, net.minecraft.world.level.block.Blocks.AIR);
        RocketItem.setFuelLevel(routedRocket, RocketLaunchPadBlock.NAVIGATION_FUEL_COST + 1);
        var missingResult = RocketLaunchPadBlock.resolveDestination(routedRocket, RocketItem.destination(routedRocket), helper.getLevel(), absoluteOrigin, player);
        helper.assertTrue(missingResult == null, "A removed destination platform unexpectedly accepted a trip");

        BlockPos floor = helper.absolutePos(new BlockPos(8, 115, 8));
        for (BlockPos foot : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1))) {
            helper.getLevel().setBlockAndUpdate(foot, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        }
        var surface = LandingApproach.surface(helper.getLevel(), floor);
        helper.assertTrue(surface != null && surface.module(), "The alternate arrival must select an area for the lander");
        helper.assertValueEqual(surface.pos(), floor.above(), "The module must land above the solid surface");
        helper.getLevel().setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState());
        helper.assertFalse(surface.canTouchDown(helper.getLevel(), null), "A changed or hazardous surface must reject touchdown");
        assertPlayerAt(helper, player, absoluteOrigin, "Failed missing-destination trip position");
        helper.assertValueEqual(RocketItem.fuelLevel(routedRocket), RocketLaunchPadBlock.NAVIGATION_FUEL_COST + 1,
                "Missing destination must not consume fuel");
    }

    private static FlightMapMenu openFlightMap(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player,
                                                BoardableRocketEntity rocket) {
        helper.assertTrue(rocket.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction(),
                "Right-clicking the deployed rocket should open its flight map");
        helper.assertTrue(player.containerMenu instanceof FlightMapMenu, "The pilot should see the flight map");
        return (FlightMapMenu) player.containerMenu;
    }

    private static net.minecraft.world.InteractionResult usePad(GameTestHelper helper, BlockPos localPos, Player player) {
        BlockPos pos = helper.absolutePos(localPos);
        ItemStack held = player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        return ((RocketLaunchPadBlock) Machines.ROCKET_LAUNCH_PAD.get()).useItemOn(held,
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player,
                net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    private static void assertPlayerAt(GameTestHelper helper, Player player, BlockPos pad, String label) {
        helper.assertTrue(Math.abs(player.getX() - (pad.getX() + 0.5)) < 0.01, label + " x position");
        helper.assertTrue(Math.abs(player.getY() - (pad.getY() + RocketLaunchPadBlock.DECK_HEIGHT)) < 0.01, label + " y position");
        helper.assertTrue(Math.abs(player.getZ() - (pad.getZ() + 0.5)) < 0.01, label + " z position");
    }

    private static void verifySavedRoute(GameTestHelper helper, ItemStack rocket) {
        var lookup = helper.getLevel().registryAccess();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        saved.store("rocket", ItemStack.CODEC, rocket);
        var input = TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult());
        ItemStack loaded = input.read("rocket", ItemStack.CODEC)
                .orElseThrow(() -> helper.assertionException("The routed rocket could not be decoded"));
        helper.assertTrue(RocketItem.destination(loaded).equals(RocketItem.destination(rocket)),
                "The linked destination did not persist with the rocket");
    }

    private RocketLaunchGameTest() {}
}
