package dev.astralindustries.rocket;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class RocketLaunchGameTest {
    static void crewedRoute(GameTestHelper helper) {
        // The 32-by-16 test footprint separates both decks from neighboring routes and keeps their chunks active.
        // Keep the flight column above the fixtures of other tests in the same batch.
        int z = flightLaneZ(helper);
        BlockPos origin = new BlockPos(2, 120, z);
        BlockPos destination = origin.east(8);
        BlockPos absoluteOrigin = helper.absolutePos(origin);
        BlockPos absoluteDestination = helper.absolutePos(destination);
        setDeck(helper, origin, 7, Machines.ROCKET_LAUNCH_PAD.get());
        setDeck(helper, destination, 7, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(absoluteOrigin.getX() + 0.5, absoluteOrigin.getY() + 1, absoluteOrigin.getZ() + 2.5);
        ItemStack stack = new ItemStack(AstralContent.ROCKET_TIER_5.get());
        RocketItem.setFuelLevel(stack, 16);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        helper.assertTrue(usePad(helper, destination, player).consumesAction(), "Crewed rockets should bind a route");
        player.setShiftKeyDown(false);
        helper.assertTrue(RocketLaunchPadBlock.hasCrewedClearance(helper.getLevel(), absoluteOrigin,
                        BoardableRocketEntity.ROUTE_CLEARANCE, RocketProfile.TIER_5),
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
            int triton = FlightSite.TRITON.ordinal();
            helper.assertValueEqual(menu.departureFuel(triton), 56, "A first Triton landing requires a return reserve");
            var loaded = rocket.getItem().copy();
            RocketItem.setCryogenicFuel(loaded, 55);
            rocket.setItem(loaded);
            menu.broadcastChanges();
            helper.assertFalse(menu.hasDepartureFuel(triton), "The map must disable launch without the full reserve");
            helper.assertFalse(menu.clickMenuButton(player, triton), "A direct button request must respect the reserve");
            helper.assertValueEqual(RocketItem.cryogenicFuel(rocket.getItem()), 55, "A rejected launch must preserve fuel");
            loaded = rocket.getItem().copy();
            RocketItem.setCryogenicFuel(loaded, 56);
            rocket.setItem(loaded);
            menu.broadcastChanges();
            helper.assertTrue(menu.hasDepartureFuel(triton), "Exactly 56 units meet the requirement");
            helper.assertFalse(menu.clickMenuButton(player, -1), "An invalid destination must be rejected");
            helper.assertTrue(menu.clickMenuButton(player, FlightMapMenu.LINKED), "The linked destination must board the owner");
        });
        helper.runAfterDelay(8 + BoardableRocketEntity.COUNTDOWN_TICKS + 35, () -> {
            helper.assertTrue(player.getVehicle() == rocket, "The player should stay in the cabin during ascent");
            helper.assertTrue(dev.astralindustries.eventide.EventideWave.flightProtected(player),"Committed routed ascent must be protected");
            helper.assertTrue(rocket.getY() > absoluteOrigin.getY() + 2, "A routed rocket must climb before traveling");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 16, "Fuel is committed on arrival");
        });
        helper.runAfterDelay(20 + BoardableRocketEntity.COUNTDOWN_TICKS + BoardableRocketEntity.ASCENT_TICKS, () -> {
            helper.assertTrue(player.getVehicle() instanceof BoardableRocketEntity, "The arrival must keep the pilot aboard");
            var arriving = (BoardableRocketEntity) player.getVehicle();
            helper.assertTrue(dev.astralindustries.eventide.EventideWave.flightProtected(player),"Committed routed descent must be protected");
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
        BlockPos pad = new BlockPos(flightLaneX(helper), 145, flightLaneZ(helper));
        BlockPos absolute = helper.absolutePos(pad);
        setDeck(helper, pad, 3, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 2.5);
        ItemStack stack = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(stack, RocketLaunchPadBlock.FUEL_COST + 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(usePad(helper, pad, player).consumesAction(), "The T1 should deploy onto the pad");
        var deployed = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute));
        helper.assertValueEqual(deployed.size(), 1, "Deploying T1 should create one rocket on the test deck");
        var rocket = deployed.getFirst();
        helper.assertFalse(player.isPassenger(), "Deploying the T1 should not board the player");
        helper.assertFalse(dev.astralindustries.eventide.EventideWave.flightProtected(player),"Stationary launch vehicle must not serve as shelter");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), RocketLaunchPadBlock.FUEL_COST + 1,
                "Deploying should not consume flight fuel");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getLevel().isPositionEntityTicking(rocket.blockPosition()), "QA fixture must be in an entity-ticking chunk");
            var menu = openFlightMap(helper, player, rocket);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.TRITON_CHART.get()));
            helper.assertFalse(menu.clickMenuButton(player, FlightSite.TRITON.ordinal()), "A T1 must reject Triton");
            helper.assertFalse(menu.clickMenuButton(player, FlightMapMenu.PRACTICE), "The removed test flight must not be exposed in the console");
            helper.assertTrue(rocket.beginFlight(player, ""), "Internal flight-engine test still boards its owner");
            helper.assertTrue(player.getVehicle() == rocket, "The player must ride the rocket entity");
            helper.assertTrue(dev.astralindustries.eventide.EventideWave.flightProtected(player),"Committed countdown must preserve flight protection");
        });
        helper.runAfterDelay(9 + BoardableRocketEntity.COUNTDOWN_TICKS, () -> {
            helper.assertTrue(player.getVehicle() == rocket, "The pilot should remain aboard during ascent");
            helper.assertFalse(dev.astralindustries.eventide.EventideWave.flightProtected(player),"Removed internal practice path is not a committed route");
            helper.assertTrue(rocket.getY() > absolute.getY() + 0.75, "The crewed rocket should ascend");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 1, "Ignition should debit four fuel units");
            player.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
            helper.succeed();
        });
    }

    private static int flightLaneX(GameTestHelper helper) {
        // A narrow test fixture only keeps its own chunks entity-ticking. Stay in the origin chunk
        // even when the randomly placed fixture origin is at x=15.
        return 8 - Math.floorMod(helper.absolutePos(BlockPos.ZERO).getX(), 16);
    }

    private static int flightLaneZ(GameTestHelper helper) {
        // A randomly placed GameTest can put the pad and its waiting pilot on opposite sides of the chunk boundary.
        return 8 - Math.floorMod(helper.absolutePos(BlockPos.ZERO).getZ(), 16);
    }

    static void requireLaunchDecks(GameTestHelper helper) {
        BlockPos pad = new BlockPos(2, 180, flightLaneZ(helper));
        BlockPos absolute = helper.absolutePos(pad);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var rockets = List.of(AstralContent.MODULAR_ROCKET.get(), AstralContent.ROCKET_TIER_2.get(),
                AstralContent.ROCKET_TIER_3.get(), AstralContent.ROCKET_TIER_4.get(), AstralContent.ROCKET_TIER_5.get());
        int[] expectedWidths = {3, 3, 5, 5, 7};
        for (int i = 0; i < rockets.size(); i++) {
            var rocketItem = rockets.get(i);
            var stack = new ItemStack(rocketItem);
            var profile = RocketItem.profile(stack);
            int width = expectedWidths[i];
            int radius = width / 2;
            BlockPos edge = pad.offset(radius, 0, radius);
            helper.assertValueEqual(RocketLaunchPadBlock.deckSize(profile), width, "Launch deck width for " + profile);
            RocketItem.setFuelLevel(stack, 5);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);

            setDeck(helper, pad, width - 2, Machines.ROCKET_LAUNCH_PAD.get());
            assertDeployRejected(helper, pad, player, "An undersized floor must reject " + profile);
            setDeck(helper, pad, width, Machines.ROCKET_LAUNCH_PAD.get());
            helper.setBlock(edge, Blocks.STONE);
            assertDeployRejected(helper, pad, player, "A floor with a non-pad corner must reject " + profile);
            helper.setBlock(edge, Machines.ROCKET_LAUNCH_PAD.get());
            BlockPos overhead = edge.above(profile == RocketProfile.TIER_5 ? 15 : 12);
            helper.setBlock(overhead, Blocks.STONE);
            assertDeployRejected(helper, pad, player, "An obstruction over the deck corner must reject " + profile);
            helper.setBlock(overhead, Blocks.AIR);

            helper.assertTrue(usePad(helper, pad, player).consumesAction(), "The exact deck must accept " + profile);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Successful deployment must consume the rocket item");
            var deployed = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute));
            helper.assertValueEqual(deployed.size(), 1, "Successful deployment must create one rocket");
            var entity = deployed.getFirst();
            helper.assertTrue(entity.getItem().is(rocketItem), "The deployed rocket must match the held tier");
            helper.assertValueEqual(RocketItem.fuelLevel(entity.getItem()), 5, "Deployment must preserve fuel");
            entity.discard();
            setDeck(helper, pad, width, Blocks.AIR);
        }
        // Tier VI currently requires only its central pad,
        // but the adjacent columns must still be unobstructed through the launch height.
        var interstellar = new ItemStack(AstralContent.INTERSTELLAR_ROCKET.get());
        helper.assertValueEqual(RocketItem.profile(interstellar), RocketProfile.TIER_6, "Interstellar rocket profile");
        helper.assertValueEqual(RocketLaunchPadBlock.deckSize(RocketProfile.TIER_6), 1, "Tier VI uses a single central pad");
        RocketItem.setCryogenicFuel(interstellar, 80);
        player.setItemInHand(InteractionHand.MAIN_HAND, interstellar);
        helper.assertFalse(RocketLaunchPadBlock.hasLaunchDeck(helper.getLevel(), absolute, RocketProfile.TIER_6),
                "Tier VI must still require a launch pad");
        helper.setBlock(pad, Machines.ROCKET_LAUNCH_PAD.get());
        helper.assertTrue(RocketLaunchPadBlock.hasLaunchDeck(helper.getLevel(), absolute, RocketProfile.TIER_6),
                "Tier VI must accept its exact single-block deck");
        BlockPos adjacentObstruction = pad.offset(1, 12, 1);
        helper.setBlock(adjacentObstruction, Blocks.STONE);
        helper.assertFalse(usePad(helper, pad, player).consumesAction(), "Even Tier VI must reject an obstructed adjacent flight column");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Rejection must preserve the rocket");
        helper.assertValueEqual(RocketItem.cryogenicFuel(player.getMainHandItem()), 80, "Rejection must preserve cryogenic fuel");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute)).isEmpty(),
                "Rejection must not create a rocket");
        helper.setBlock(adjacentObstruction, Blocks.AIR);
        helper.assertTrue(usePad(helper, pad, player).consumesAction(), "Clear 1x1 deck must accept Tier VI");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Tier VI deployment must consume exactly one rocket");
        var interstellarVehicles = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute));
        helper.assertValueEqual(interstellarVehicles.size(), 1, "Tier VI deployment must create one vehicle");
        var interstellarVehicle = interstellarVehicles.getFirst();
        helper.assertTrue(interstellarVehicle.getItem().is(AstralContent.INTERSTELLAR_ROCKET.get()), "Correct Tier VI vehicle");
        helper.assertValueEqual(RocketItem.cryogenicFuel(interstellarVehicle.getItem()), 80, "Deployment preserves cryogenic fuel");
        interstellarVehicle.discard();
        helper.succeed();
    }

    static void revalidateLaunchDeck(GameTestHelper helper) {
        BlockPos pad = new BlockPos(flightLaneX(helper), 205, flightLaneZ(helper));
        BlockPos corner = pad.offset(1, 0, 1);
        BlockPos absolute = helper.absolutePos(pad);
        setDeck(helper, pad, 3, Machines.ROCKET_LAUNCH_PAD.get());
        var player = helper.makeMockServerPlayerInLevel();
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 2.5);
        ItemStack stack = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        int fuel = RocketLaunchPadBlock.FUEL_COST + 1;
        RocketItem.setFuelLevel(stack, fuel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(usePad(helper, pad, player).consumesAction(), "The T1 should deploy on the complete deck");
        var rocket = helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolute)).getFirst();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getLevel().isPositionEntityTicking(rocket.blockPosition()), "QA fixture must be in an entity-ticking chunk");
            var menu = openFlightMap(helper, player, rocket);
            helper.setBlock(corner, Blocks.AIR);
            helper.assertFalse(rocket.beginFlight(player, ""),
                    "Confirming a route must reject a deck that was damaged after opening the map");
            helper.assertFalse(player.isPassenger(), "Rejected confirmation must keep the pilot outside the rocket");
            helper.setBlock(corner, Machines.ROCKET_LAUNCH_PAD.get());
            helper.assertTrue(rocket.beginFlight(player, ""),
                    "A repaired deck must allow the pilot to start the countdown");
            helper.assertTrue(player.getVehicle() == rocket, "The pilot must board for the countdown");
        });
        helper.runAfterDelay(10, () -> helper.setBlock(corner, Blocks.AIR));
        helper.runAfterDelay(9 + BoardableRocketEntity.COUNTDOWN_TICKS, () -> {
            helper.assertFalse(player.isPassenger(), "A damaged deck must abort ignition and disembark the pilot");
            helper.assertValueEqual(rocket.blockPosition(), absolute, "The rocket must stay on the deck");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), fuel, "Aborted ignition must preserve fuel");
            player.connection.disconnect(Component.literal("GameTest complete"));
            helper.succeed();
        });
    }

    static void setDeck(GameTestHelper helper, BlockPos center, int width, Block floor) {
        int radius = width / 2;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            helper.setBlock(pos, floor);
        }
    }

    private static void assertDeployRejected(GameTestHelper helper, BlockPos pad, Player player, String reason) {
        helper.assertFalse(usePad(helper, pad, player).consumesAction(), reason);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Rejected deployment must preserve the rocket item");
        helper.assertValueEqual(RocketItem.fuelLevel(player.getMainHandItem()), 5, "Rejected deployment must preserve fuel");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(BoardableRocketEntity.class, new AABB(helper.absolutePos(pad))).isEmpty(),
                "Rejected deployment must not create a rocket");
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
        setDeck(helper, navOrigin, 3, Machines.ROCKET_LAUNCH_PAD.get());
        setDeck(helper, navDestination, 3, Machines.ROCKET_LAUNCH_PAD.get());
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
        BlockPos destinationCorner = navDestination.offset(1, 0, 1);
        helper.setBlock(destinationCorner, Blocks.AIR);
        helper.assertTrue(RocketLaunchPadBlock.resolveDestination(routedRocket, RocketItem.destination(routedRocket),
                helper.getLevel(), absoluteOrigin, player) == null, "An incomplete destination deck must reject a linked trip");
        helper.setBlock(destinationCorner, Machines.ROCKET_LAUNCH_PAD.get());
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
        var level = helper.getLevel();
        var center = rocket.blockPosition();
        var pos = center.north(RocketLaunchPadBlock.deckSize(RocketItem.profile(rocket.getItem())) / 2 + 1);
        var state = Machines.MISSION_CONTROL.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
        helper.assertTrue(Machines.MISSION_CONTROL.get().useWithoutItem(state, level, pos, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)).consumesAction(),
                "Using the connected console should open the crewed flight map");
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

