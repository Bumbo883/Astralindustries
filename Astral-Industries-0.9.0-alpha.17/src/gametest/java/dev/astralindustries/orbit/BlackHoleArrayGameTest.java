package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray.Part;
import dev.astralindustries.orbit.DysonArray.Readiness;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class BlackHoleArrayGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "black_hole_array"),
                (Consumer<GameTestHelper>) BlackHoleArrayGameTest::progression));
    }

    private static void progression(GameTestHelper helper) {
        var ring = new BlackHoleArray();
        helper.assertFalse(ring.dispatch(BlackHoleArray.SECTORS, Part.COLLECTOR, 0), "Invalid sector accepted");
        helper.assertValueEqual(ring.readiness(0, Part.STABILIZER, 0), Readiness.NEEDS_COLLECTORS, "Stabilizer accepted early");
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            helper.assertTrue(ring.dispatch(sector, Part.COLLECTOR, 0), "Parallel shipment to a separate sector");
        }
        ring = roundTrip(ring);
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            helper.assertFalse(ring.dispatch(sector, Part.COLLECTOR, Part.COLLECTOR.duration() - 1), "Duplicate in-transit shipment");
        }
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            helper.assertTrue(ring.dispatch(sector, Part.COLLECTOR, Part.COLLECTOR.duration()), "Second collector");
        }
        long now = Part.COLLECTOR.duration() * 2L;
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            helper.assertFalse(ring.dispatch(sector, Part.COLLECTOR, now), "Overfilled collector slots");
            helper.assertTrue(ring.dispatch(sector, Part.STABILIZER, now), "First stabilizer");
        }
        now += Part.STABILIZER.duration();
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            helper.assertTrue(ring.dispatch(sector, Part.STABILIZER, now), "Second stabilizer");
        }
        now += Part.STABILIZER.duration();
        helper.assertFalse(ring.commission(now - 1), "Incomplete ring commissioned");
        helper.assertFalse(ring.isCommissioned(now), "Completed ring still needs commissioning");
        helper.assertTrue(ring.commission(now), "Completed ring could not be commissioned");
        helper.assertTrue(roundTrip(ring).isCommissioned(now), "Commissioning did not survive serialization");
        helper.assertFalse(ring.commission(now), "Commissioning must be idempotent");
        helper.succeed();
    }

    private static BlackHoleArray roundTrip(BlackHoleArray ring) {
        var nbt = BlackHoleArray.CODEC.encodeStart(NbtOps.INSTANCE, ring).getOrThrow();
        return BlackHoleArray.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow();
    }
}
