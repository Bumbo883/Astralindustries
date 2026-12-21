package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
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

        var observatory = new RadioObservatoryEntity(BlockPos.ZERO, Machines.RADIO_OBSERVATORY.get().defaultBlockState());
        helper.assertFalse(observatory.trySpendForScan(), "Empty observatory must not scan");
        for (int i = 0; i < 4; i++) {
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                observatory.energy().insert(1_000, tx);
                tx.commit();
            }
        }
        helper.assertValueEqual(observatory.storedEnergy(), RadioObservatoryEntity.SCAN_COST_FE, "Observatory charge");
        helper.assertTrue(observatory.trySpendForScan(), "Charged observatory must scan");
        helper.assertValueEqual(observatory.storedEnergy(), 0, "Scan must spend exactly the scan cost");

        var research = CelestialResearchData.get(level);
        helper.assertFalse(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Unaffordable unlock must be rejected");
        data.record(id, "mars");
        data.record(id, "europa");
        helper.assertValueEqual(research.balance(id, data), 3, "Stellar balance after three discoveries");
        helper.assertTrue(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Affordable unlock must succeed");
        helper.assertFalse(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Duplicate unlock must be rejected");
        helper.assertValueEqual(research.balance(id, data), 0, "Balance after purchase");
        helper.assertTrue(research.hasUnlock(id, CelestialResearchData.RADIO_ARRAY), "Unlock must persist in state");

        var orbital = new OrbitalObservatoryEntity(BlockPos.ZERO, Machines.ORBITAL_OBSERVATORY.get().defaultBlockState());
        helper.assertFalse(orbital.trySpendForScan(OrbitalObservatoryEntity.SCAN_COST_FE), "Empty orbital observatory must not scan");
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            orbital.energy().insert(OrbitalObservatoryEntity.SCAN_COST_FE, tx);
            tx.commit();
        }
        helper.assertTrue(orbital.trySpendForScan(OrbitalObservatoryEntity.SCAN_COST_FE), "Charged orbital observatory must scan");
        helper.assertValueEqual(orbital.storedEnergy(), 0, "Orbital scan must spend its cheaper cost");
        helper.succeed();
    }
}
