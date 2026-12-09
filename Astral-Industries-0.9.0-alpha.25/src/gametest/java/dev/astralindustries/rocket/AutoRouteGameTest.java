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
        helper.succeed();
    }
}
