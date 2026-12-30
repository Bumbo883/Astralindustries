package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.orbit.OrbitalLogistics;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class CargoDispatchGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "physical_cargo_dispatch"),
                (Consumer<GameTestHelper>) CargoDispatchGameTest::dispatch));
    }

    private static void dispatch(GameTestHelper helper) {
        // Both fixtures and the rocket need to be indexed in the same loaded chunk at tick zero.
        BlockPos testOrigin = helper.absolutePos(BlockPos.ZERO);
        BlockPos padLocal = new BlockPos(8 - Math.floorMod(testOrigin.getX(), 16), 215,
                8 - Math.floorMod(testOrigin.getZ(), 16));
        BlockPos consoleLocal = padLocal.west();
        BlockPos pad = helper.absolutePos(padLocal);
        BlockPos console = helper.absolutePos(consoleLocal);
        Direction facing = Direction.getApproximateNearest(pad.getX() - console.getX(), 0, pad.getZ() - console.getZ());
        var level = helper.getLevel();
        helper.setBlock(padLocal, Machines.ROCKET_LAUNCH_PAD.get());
        helper.setBlock(consoleLocal, Machines.CARGO_LAUNCH_CONTROL.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
        var owner = helper.makeMockServerPlayerInLevel();
        var outsider = helper.makeMockPlayer(GameType.SURVIVAL);
        movePlayer(owner, console);
        movePlayer(outsider, console);
        GameType.SURVIVAL.updatePlayerAbilities(owner.getAbilities());
        ItemStack rocketItem = new ItemStack(AstralContent.CARGO_ROCKET.get());
        ItemStack satellite = new ItemStack(AstralContent.SURVEY_SATELLITE_TIER_2.get());
        owner.setItemInHand(InteractionHand.MAIN_HAND, rocketItem);
        owner.setItemInHand(InteractionHand.OFF_HAND, satellite);
        var padBlock = Machines.ROCKET_LAUNCH_PAD.get();
        helper.assertTrue(padBlock.useItemOn(rocketItem, level.getBlockState(pad), level, pad, owner,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pad), Direction.UP, pad, false)).consumesAction(),
                "An empty Cargo Rocket should deploy without fuel");
        helper.assertTrue(rocketItem.isEmpty(), "Deploying the rocket must move it out of the player's hand");
        helper.assertValueEqual(satellite.getCount(), 1, "Deployment must preserve offhand cargo");
        helper.assertTrue(OrbitalLogistics.get(level).pending(owner.getUUID()) == null, "Deployment launched without the console");

        var rocket = CargoLaunchControlBlock.findCargo(level, console, level.getBlockState(console), owner);
        helper.assertTrue(rocket != null, "The console must resolve its Cargo Rocket");
        helper.assertFalse(rocket.canPlanFlight(owner), "A Cargo Rocket must not be boardable");
        helper.assertTrue(CargoLaunchControlBlock.findCargo(level, console, level.getBlockState(console), outsider) == null,
                "Another player must not resolve the owner's rocket");
        helper.assertTrue(rocket.ownsCargo(owner), "Local living owner can operate cargo");
        helper.assertFalse(rocket.ownsCargo(outsider), "Foreign player cannot operate cargo");
        var otherLevel = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(otherLevel != null && otherLevel != level, "A second dimension is needed for the cargo policy check");
        var remoteRocket = Machines.BOARDABLE_ROCKET.get().create(otherLevel, EntitySpawnReason.TRIGGERED);
        helper.assertTrue(remoteRocket != null, "Create unspawned remote cargo fixture");
        remoteRocket.setItem(new ItemStack(AstralContent.CARGO_ROCKET.get()));
        remoteRocket.setTarget(owner.getUUID());
        helper.assertFalse(remoteRocket.ownsCargo(owner), "Matching UUID does not authorize a remote console interaction");
        remoteRocket.toggleAutoRoute(owner);
        helper.assertFalse(remoteRocket.autoRoute(), "Remote interaction cannot toggle a cargo route");
        helper.assertValueEqual(remoteRocket.cargoStatus(otherLevel, owner), Status.NO_ROCKET, "Remote operator must not see the local cargo as controllable");
        var menu = new CargoLaunchMenu(1, owner.getInventory(), ContainerLevelAccess.create(level, console), rocket);
        helper.assertValueEqual(menu.status(), Status.EMPTY, "An unloaded rocket must show its empty slot");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "The cargo bay accepted a non-payload");
        helper.assertTrue(menu.getSlot(0).mayPlace(satellite), "The cargo bay rejected a survey satellite");
        menu.getSlot(0).setByPlayer(satellite.copyWithCount(1));
        owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        menu.broadcastChanges();
        helper.assertValueEqual(menu.route(), Route.EARTH_ORBIT, "Survey satellite destination");
        helper.assertValueEqual(menu.status(), Status.FUEL, "The console should call for refueling");
        helper.assertFalse(menu.clickMenuButton(owner, CargoLaunchMenu.LAUNCH), "Underfueled cargo launch succeeded");

        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        rocket.saveWithoutId(saved);
        var restored = Machines.BOARDABLE_ROCKET.get().create(level, EntitySpawnReason.TRIGGERED);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(restored.cargo().getItem(0).is(AstralContent.SURVEY_SATELLITE_TIER_2.get()),
                "The cargo bay did not restore its payload");
        var fueled = rocket.getItem().copy();
        RocketItem.setFuelLevel(fueled, 20);
        rocket.setItem(fueled);
        helper.assertFalse(menu.clickMenuButton(outsider, CargoLaunchMenu.LAUNCH), "A different player started a countdown");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.LAUNCH), "A valid countdown should start");
        helper.assertFalse(menu.getSlot(0).mayPickup(owner), "Countdown should lock the cargo bay");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.ABORT), "Manual abort should restore cargo access");
        helper.assertTrue(menu.getSlot(0).mayPickup(owner), "Aborted cargo could not be recovered");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.LAUNCH), "Could not retry the countdown");
        helper.setBlock(padLocal.above(10), Blocks.STONE);
        helper.runAfterDelay(BoardableRocketEntity.COUNTDOWN_TICKS + 6, () -> {
            menu.broadcastChanges();
            helper.assertValueEqual(menu.status(), Status.OBSTRUCTED, "Ignition must abort when a block enters the corridor");
            helper.assertTrue(menu.getSlot(0).hasItem(), "Automatic abort lost the payload");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 20, "Aborted launch debited fuel");
            helper.assertTrue(OrbitalLogistics.get(level).pending(owner.getUUID()) == null, "Aborted launch dispatched a shipment");
            helper.setBlock(padLocal.above(10), Blocks.AIR);
            movePlayer(owner, console);
            helper.assertTrue(menu.stillValid(owner), "The operator needs access to the same rocket after an abort");
            helper.assertValueEqual(rocket.cargoStatus(level, owner), Status.READY, "The cleared flight column should be ready");
            helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.LAUNCH), "A cleared corridor should allow a new launch");
        });
        helper.runAfterDelay(BoardableRocketEntity.COUNTDOWN_TICKS * 2 + 22, () -> {
            helper.assertValueEqual(rocket.cargoStatus(level, owner), Status.ASCENT, "The Cargo Rocket must climb physically");
            helper.assertTrue(rocket.getY() > pad.getY() + 2, "The Cargo Rocket did not leave the pad");
            helper.assertTrue(OrbitalLogistics.get(level).pending(owner.getUUID()) == null, "Payload dispatched before ascent completed");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(OrbitalLogistics.get(level).pending(owner.getUUID()) == OrbitalLogistics.Payload.SURVEY_TIER_2,
                    "The physical launch must dispatch the selected satellite");
            helper.assertValueEqual(rocket.cargoStatus(level, owner), Status.EMPTY, "The reusable rocket should return to its deck");
            helper.assertValueEqual(rocket.blockPosition(), pad, "The rocket returned to a different deck");
            helper.assertTrue(rocket.cargo().isEmpty(), "The delivered satellite remained in the vehicle");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 8, "Delivery should debit fuel exactly once");
            owner.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
        });
    }

    private static void movePlayer(Player player, BlockPos console) {
        player.setPos(console.getX() + 0.5, console.getY() + 1, console.getZ() + 0.5);
    }
}
