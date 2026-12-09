package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class CelestialDiscoveryGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial_discovery"),
                (Consumer<GameTestHelper>) CelestialDiscoveryGameTest::discovery));
    }

    private static void discovery(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        UUID id = player.getUUID();

        helper.assertTrue(AstralContent.OPTICAL_TELESCOPE.get() != null, "Optical telescope item missing");
        helper.assertValueEqual(CelestialDiscoveryMenu.BODIES.size(), 13, "Menu body count");

        var data = CelestialDiscoveryData.get(level);
        helper.assertTrue(data.record(id, "earth"), "First record must be new");
        helper.assertFalse(data.record(id, "earth"), "Duplicate record must be rejected");
        helper.assertTrue(data.isDiscovered(id, "earth"), "Earth must be discovered");
        helper.assertFalse(data.isDiscovered(id, "mars"), "Mars must not be discovered yet");
        helper.assertValueEqual(data.count(id), 1, "Discovery count");

        var decoded = CelestialDiscoveryData.CODEC.parse(JsonOps.INSTANCE,
                CelestialDiscoveryData.CODEC.encodeStart(JsonOps.INSTANCE, data.discoveries()).getOrThrow()).getOrThrow();
        var restored = new CelestialDiscoveryData(decoded);
        helper.assertTrue(restored.isDiscovered(id, "earth"), "Discovery must survive a codec round trip");
        helper.succeed();
    }
}
