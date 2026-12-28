package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * A02: automatic routes. With the toggle ON, loading a valid payload onto a fueled,
 * parked rocket starts the countdown without pressing LAUNCH. Toggling OFF restores
 * manual behavior, and the flag survives save/load.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class AutoRouteGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "auto_route"),
                (Consumer<GameTestHelper>) AutoRouteGameTest::autoRoute));
    }

    private static void autoRoute(GameTestHelper helper) {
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
        owner.setPos(Vec3.atCenterOf(console));
        GameType.SURVIVAL.updatePlayerAbilities(owner.getAbilities());
        ItemStack rocketItem = new ItemStack(AstralContent.CARGO_ROCKET.get());
        owner.setItemInHand(InteractionHand.MAIN_HAND, rocketItem);
        var padBlock = Machines.ROCKET_LAUNCH_PAD.get();
        helper.assertTrue(padBlock.useItemOn(rocketItem, level.getBlockState(pad), level, pad, owner,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pad), Direction.UP, pad, false)).consumesAction(),
                "Cargo Rocket should deploy");
        var rocket = CargoLaunchControlBlock.findCargo(level, console, level.getBlockState(console), owner);
        helper.assertTrue(rocket != null, "Console must resolve the Cargo Rocket");
        var menu = new CargoLaunchMenu(1, owner.getInventory(), ContainerLevelAccess.create(level, console), rocket);
        var fueled = rocket.getItem().copy();
        RocketItem.setFuelLevel(fueled, 20);
        rocket.setItem(fueled);

        helper.assertFalse(menu.autoRoute(), "Auto route must default to OFF");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.AUTO_ROUTE), "Toggle must flip the flag");
        menu.broadcastChanges();
        helper.assertTrue(menu.autoRoute(), "Console must show auto route ON");

        menu.getSlot(0).setByPlayer(new ItemStack(AstralContent.SURVEY_SATELLITE_TIER_2.get()));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.status(), Status.COUNTDOWN, "Loading a payload must auto-start the countdown");

        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.ABORT), "Abort must stop the auto countdown");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.AUTO_ROUTE), "Toggle must flip the flag back");
        menu.broadcastChanges();
        helper.assertFalse(menu.autoRoute(), "Console must show auto route OFF");
        menu.getSlot(0).setByPlayer(new ItemStack(AstralContent.SURVEY_SATELLITE_TIER_2.get()));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.status(), Status.READY, "With auto route OFF the launch must wait for LAUNCH");

        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        rocket.saveWithoutId(saved);
        var restored = Machines.BOARDABLE_ROCKET.get().create(level, EntitySpawnReason.TRIGGERED);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertFalse(restored.autoRoute(), "Save round trip must preserve auto route OFF");
        restored.toggleAutoRoute(owner);
        helper.assertTrue(restored.autoRoute(), "Toggle must work after a reload");

        // Route stock (1b): queue payloads, chain one into the empty bay, persist, clear.
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.AUTO_ROUTE), "Route must be ON for chaining");
        rocket.cargo().setItem(0, ItemStack.EMPTY);
        owner.getInventory().setItem(1, new ItemStack(AstralContent.SURVEY_SATELLITE_TIER_2.get(), 2));
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.LOAD_STOCK), "Stock must accept route payloads");
        menu.broadcastChanges();
        helper.assertValueEqual(menu.stockCount(), 2, "Route stock must hold both payloads");
        helper.assertValueEqual(menu.status(), Status.EMPTY, "Empty bay must not launch from stock alone");
        helper.assertTrue(rocket.autoChainStep(level), "Chain step must pull stock into the empty bay");
        menu.broadcastChanges();
        helper.assertValueEqual(menu.status(), Status.COUNTDOWN, "Chained payload must auto-start the countdown");
        helper.assertValueEqual(menu.stockCount(), 1, "Chain step must consume one stocked payload");
        var savedStock = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        rocket.saveWithoutId(savedStock);
        var restoredStock = Machines.BOARDABLE_ROCKET.get().create(level, EntitySpawnReason.TRIGGERED);
        restoredStock.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), savedStock.buildResult()));
        helper.assertValueEqual(restoredStock.routeStockCount(), 1, "Save round trip must preserve route stock");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.CLEAR_STOCK), "Clear must return the stock");
        menu.broadcastChanges();
        helper.assertValueEqual(menu.stockCount(), 0, "Stock must empty after clearing");
        helper.assertTrue(owner.getInventory().countItem(AstralContent.SURVEY_SATELLITE_TIER_2.get()) >= 1,
                "Cleared stock must return its payloads");

        // Batch display (2): Dyson collectors project fuel x batch from the bay + stock.
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.ABORT), "Abort must park before the batch phase");
        rocket.cargo().setItem(0, ItemStack.EMPTY);
        for (int slot = 0; slot < owner.getInventory().getContainerSize(); slot++) {
            owner.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        owner.getInventory().setItem(3, new ItemStack(AstralContent.SOLAR_COLLECTOR.get(), 4));
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.LOAD_STOCK), "Stock must accept Dyson collectors");
        menu.getSlot(0).setByPlayer(new ItemStack(AstralContent.SOLAR_COLLECTOR.get()));
        menu.broadcastChanges();
        int batch = menu.batch();
        helper.assertTrue(batch >= 1 && batch <= 2, "Batch must fit the sector's remaining slots, got " + batch);
        helper.assertValueEqual(menu.cost(), 14 * batch, "Console must show fuel x batch");
        helper.assertValueEqual(menu.stockCount(), 4, "Batch projection must not consume stock");
        if (menu.status() == Status.COUNTDOWN) helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.ABORT), "Abort queued launch before recovery");
        if (rocket.autoRoute()) helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.AUTO_ROUTE), "Keep manual route during recovery test");
        rocket.cargo().setItem(0, ItemStack.EMPTY);
        int beforeFuel = RocketItem.fuelLevel(rocket.getItem());
        owner.setShiftKeyDown(true);
        rocket.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertFalse(rocket.isRemoved(), "Owner recovered rocket with nonempty route stock");
        helper.assertValueEqual(rocket.routeStockCount(), 4, "Blocked recovery lost queued payload");
        helper.assertValueEqual(owner.getInventory().countItem(AstralContent.CARGO_ROCKET.get()), 0, "Blocked recovery created rocket item");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), beforeFuel, "Blocked recovery spent fuel");
        helper.assertTrue(menu.clickMenuButton(owner, CargoLaunchMenu.CLEAR_STOCK), "Owner must clear stock before recovery");
        helper.assertValueEqual(owner.getInventory().countItem(AstralContent.SOLAR_COLLECTOR.get()), 4, "Clear Stock lost payloads");
        helper.assertValueEqual(rocket.routeStockCount(), 0, "Clear Stock left payloads queued");
        rocket.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(rocket.isRemoved(), "Owner could not recover empty rocket");
        helper.assertValueEqual(owner.getInventory().countItem(AstralContent.CARGO_ROCKET.get()), 1, "Recovery must return exactly one rocket");
        var returned = owner.getInventory().getNonEquipmentItems().stream().filter(st -> st.is(AstralContent.CARGO_ROCKET.get())).findFirst().orElseThrow();
        helper.assertValueEqual(RocketItem.fuelLevel(returned), beforeFuel, "Recovery changed stored fuel");
        owner.setShiftKeyDown(false);
        helper.succeed();
    }
}
