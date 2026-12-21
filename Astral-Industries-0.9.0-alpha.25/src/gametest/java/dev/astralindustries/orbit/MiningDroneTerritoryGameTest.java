package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class MiningDroneTerritoryGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mining_drone_territory"),
                (Consumer<GameTestHelper>) MiningDroneTerritoryGameTest::territory));
    }

    private static void territory(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos local = new BlockPos(2, 2, 2);
        helper.setBlock(local, Machines.MINING_DRONE.get());
        var be = level.getBlockEntity(helper.absolutePos(local));
        helper.assertTrue(be instanceof MiningDroneEntity, "Drone block entity must exist");
        var drone = (MiningDroneEntity) be;

        var owner = helper.makeMockServerPlayerInLevel();
        var outsider = helper.makeMockServerPlayerInLevel();
        owner.setPos(helper.absolutePos(local).getCenter());

        helper.assertTrue(drone.owner() == null, "Fresh drone must be unowned");
        helper.assertTrue(drone.canInteract(outsider), "Unowned legacy drone must adopt its first user");
        helper.assertTrue(drone.setOwnerIfAbsent(owner.getUUID()), "First owner claim must succeed");
        helper.assertFalse(drone.setOwnerIfAbsent(outsider.getUUID()), "Second claim must not steal ownership");
        helper.assertTrue(drone.canInteract(owner), "Owner must interact");
        helper.assertFalse(drone.canInteract(outsider), "Outsider must be blocked from the drone");

        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        drone.saveAdditional(saved);
        var restored = new MiningDroneEntity(helper.absolutePos(local), Machines.MINING_DRONE.get().defaultBlockState());
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertValueEqual(restored.owner(), owner.getUUID(), "Owner must survive a save round trip");

        helper.succeed();
    }
}
