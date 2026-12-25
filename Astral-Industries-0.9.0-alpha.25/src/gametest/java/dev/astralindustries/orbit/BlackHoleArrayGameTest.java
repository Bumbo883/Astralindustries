package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray.Part;
import dev.astralindustries.orbit.DysonArray.Readiness;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
        helper.assertValueEqual(Part.COLLECTOR.fuel(), 24, "Default black hole collector fuel");
        helper.assertValueEqual(Part.COLLECTOR.duration(), 600, "Default black hole collector duration");
        helper.assertValueEqual(Part.STABILIZER.fuel(), 32, "Default black hole stabilizer fuel");
        helper.assertValueEqual(Part.STABILIZER.duration(), 800, "Default black hole stabilizer duration");
        var batch = new BlackHoleArray();
        helper.assertTrue(batch.dispatch(0, Part.COLLECTOR, 4, 0), "Batch of 4 collectors must fit an empty orbit");
        helper.assertFalse(batch.dispatch(0, Part.COLLECTOR, 1, 0), "Batch must reserve its orbit while in transit");
        helper.assertValueEqual(batch.readiness(0, Part.COLLECTOR, Part.COLLECTOR.duration()), Readiness.READY,
                "Delivered batch must free its orbit");
        helper.assertValueEqual(batch.collectors(0), 4, "Batched delivery must apply its full count");
        helper.assertTrue(batch.dispatch(0, Part.COLLECTOR, 4, Part.COLLECTOR.duration()), "Second batch must fit the remaining pairs");
        helper.assertFalse(batch.dispatch(0, Part.COLLECTOR, 4, Part.COLLECTOR.duration() * 2),
                "Batch over orbit capacity must be rejected");
        helper.assertTrue(batch.dispatch(0, Part.COLLECTOR, 2, Part.COLLECTOR.duration() * 2), "Fitting remainder must still dispatch");
        firstPair(helper);
        fullRing(helper);
        legacyMigration(helper);
        helper.succeed();
    }

    private static void firstPair(GameTestHelper helper) {
        var ring = new BlackHoleArray();
        helper.assertFalse(ring.dispatch(-1, Part.COLLECTOR, 0), "Negative orbit accepted");
        helper.assertFalse(ring.dispatch(BlackHoleArray.ORBITS, Part.COLLECTOR, 0), "Invalid orbit accepted");
        helper.assertValueEqual(ring.readiness(0, Part.STABILIZER, 0), Readiness.NEEDS_COLLECTORS, "Stabilizer accepted early");
        helper.assertTrue(ring.dispatch(0, Part.COLLECTOR, 0), "First collector rejected");
        ring = roundTrip(ring);
        helper.assertValueEqual(ring.readiness(0, Part.COLLECTOR, Part.COLLECTOR.duration() - 1), Readiness.BUSY,
                "In-transit collector did not reserve its orbit");
        long now = Part.COLLECTOR.duration();
        helper.assertTrue(ring.dispatch(0, Part.STABILIZER, now), "One delivered collector should accept one stabilizer");
        now += Part.STABILIZER.duration();
        helper.assertFalse(ring.commission(0, now - 1), "Ring commissioned before the first pair was delivered");
        helper.assertValueEqual(ring.claimWork(now, 2), 0, "An uncommissioned ring supplied work");
        helper.assertValueEqual(ring.pairedCount(), 1, "The delivered first pair should be ready to commission");
        helper.assertValueEqual(ring.remainingCollectors(), BlackHoleArray.MAX_PAIRS - 1, "Projection lost a delivered collector");
        helper.assertValueEqual(ring.remainingStabilizers(), BlackHoleArray.MAX_PAIRS - 1, "Projection lost a delivered stabilizer");
        helper.assertValueEqual(ring.remainingFuel(),
                (BlackHoleArray.MAX_PAIRS - 1) * (Part.COLLECTOR.fuel() + Part.STABILIZER.fuel()),
                "Remaining fuel projection");
        helper.assertFalse(ring.awaitingCollectors(), "A complete pair must not report the collector bottleneck");
        helper.assertValueEqual(ring.activePairs(), 0, "Uncommissioned pairs should be inactive");
        helper.assertTrue(ring.commission(0, now), "The first pair should suffice to commission");
        helper.assertTrue(roundTrip(ring).isCommissioned(now), "Commissioning did not survive serialization");
        helper.assertFalse(ring.commission(0, now), "Commissioning must be idempotent");
        helper.assertValueEqual(ring.claimWork(now, 0), 0, "Requesting no work must leave capacity available");
        helper.assertValueEqual(ring.claimWork(now, 2), 1, "One active pair should supply one unit in a tick");
        helper.assertValueEqual(ring.claimWork(now, 2), 0, "A second consumer exceeded the shared capacity");
        helper.assertValueEqual(ring.claimWork(now + 1, 1), 1, "Capacity did not refill on the next tick");
    }

    private static void fullRing(GameTestHelper helper) {
        var ring = new BlackHoleArray();
        long now = 0;
        for (int pair = 0; pair < BlackHoleArray.PAIRS_PER_ORBIT; pair++) {
            for (int orbit = 0; orbit < BlackHoleArray.ORBITS; orbit++) {
                helper.assertTrue(ring.dispatch(orbit, Part.COLLECTOR, now), "Collector rejected in an orbit with space");
            }
            now += Part.COLLECTOR.duration();
            for (int orbit = 0; orbit < BlackHoleArray.ORBITS; orbit++) {
                helper.assertTrue(ring.dispatch(orbit, Part.STABILIZER, now), "Matching stabilizer rejected");
            }
            now += Part.STABILIZER.duration();
            for (int orbit = 0; orbit < BlackHoleArray.ORBITS; orbit++) {
                if (pair + 1 < BlackHoleArray.requiredPairs(orbit)) {
                    helper.assertFalse(ring.commission(orbit, now), "Orbit commissioned below its pair threshold");
                } else if (pair + 1 == BlackHoleArray.requiredPairs(orbit)) {
                    helper.assertTrue(ring.commission(orbit, now), "Independent orbit commissioning failed");
                    helper.assertFalse(ring.commission(orbit, now), "Orbit commissioning was not idempotent");
                }
            }
            if (pair == 0) {
                helper.assertValueEqual(ring.activePairs(), 1, "Only the first orbit should supply work");
                helper.assertValueEqual(ring.pairedCount(), 5, "Uncommissioned installed pairs must remain intact");
            }
        }
        for (int orbit = 0; orbit < BlackHoleArray.ORBITS; orbit++) {
            helper.assertValueEqual(ring.collectors(orbit), 10, "Each orbit should have ten delivered collectors");
            helper.assertFalse(ring.dispatch(orbit, Part.COLLECTOR, now), "Collector overfilled its orbit");
            helper.assertValueEqual(ring.stabilizers(orbit), 10, "Each orbit should have ten delivered stabilizers");
            helper.assertFalse(ring.dispatch(orbit, Part.STABILIZER, now), "Stabilizer overfilled its orbit");
        }
        ring = roundTrip(ring);
        helper.assertValueEqual(ring.activePairs(), 50, "Five full orbits should have fifty active pairs");
        helper.assertValueEqual(ring.workRate(), 75, "Full orbit completion bonus must reward every commissioned orbit");
        helper.assertValueEqual(ring.claimWork(now, 12), 12, "Claim should respect the consumer's limit");
        helper.assertValueEqual(ring.claimWork(now, 100), 63, "Second claim should receive the shared remainder");
        helper.assertValueEqual(ring.claimWork(now, 1), 0, "Full capacity should still be shared");
    }

    private static void legacyMigration(GameTestHelper helper) {
        ListTag sectors = new ListTag();
        for (int sector = 0; sector < 4; sector++) {
            sectors.add(legacySector(1, 0, Part.COLLECTOR, 1_000 + sector));
        }
        sectors.add(legacySector(2, 1, Part.STABILIZER, 1_400));
        sectors.add(legacySector(1, 0, Part.COLLECTOR, 1_020));
        var ring = readLegacy(sectors, false);
        helper.assertValueEqual(ring.pendingCount(4), 2, "Both pending shipments must migrate to the fifth orbit");
        helper.assertValueEqual(ring.pairedCount(), 1, "Migration lost a delivered pair");
        helper.assertFalse(ring.isCommissioned(1_000), "Migration commissioned an uncommissioned ring");
        for (int orbit = 0; orbit < 4; orbit++) {
            ring.isCommissioned(1_000 + orbit);
            helper.assertValueEqual(ring.collectors(orbit), 2, "A legacy in-transit collector did not arrive");
        }
        ring = roundTrip(ring);
        helper.assertValueEqual(ring.pending(4), Part.COLLECTOR, "The earlier fifth-orbit shipment should be first");
        helper.assertFalse(ring.commission(4, 1_020), "Uncommissioned legacy orbit must meet the new threshold");
        helper.assertValueEqual(ring.collectors(4), 4, "Merged orbit lost collectors");
        helper.assertValueEqual(ring.pending(4), Part.STABILIZER, "Second legacy shipment lost after first arrived");
        helper.assertValueEqual(ring.remainingSeconds(4, 1_020), 19, "Legacy arrival time changed");
        helper.assertValueEqual(ring.claimWork(1_399, 10), 0, "Legacy pending pair supplied capacity before arrival");
        helper.assertValueEqual(ring.claimWork(1_400, 10), 0, "Uncommissioned legacy pair must remain inactive after arrival");
        helper.assertValueEqual(ring.pendingCount(4), 0, "Delivered legacy shipment remained pending");
        helper.assertValueEqual(ring.stabilizers(4), 2, "Legacy migration lost completed pairs");
        helper.assertValueEqual(BlackHoleArray.orbitFromLegacySector(5), 4, "Old destination six no longer points to migrated cargo");

        ListTag commissionedSectors = new ListTag();
        for (int sector = 0; sector < 6; sector++) {
            commissionedSectors.add(legacySector(2, 2, null, 0));
        }
        ring = roundTrip(readLegacy(commissionedSectors, true));
        helper.assertTrue(ring.isCommissioned(0), "Old commissioned state was lost");
        helper.assertValueEqual(ring.activePairs(), 12, "Migration lost commissioned legacy pairs");
        helper.assertTrue(ring.dispatch(4, Part.COLLECTOR, 0), "A commissioned legacy ring should still expand");

        // Alpha 34's most recent pair-based format lacked an orbit bitmask.
        var current = new BlackHoleArray();
        helper.assertTrue(current.dispatch(3, Part.COLLECTOR, 1, 0), "Legacy pair setup");
        helper.assertTrue(current.dispatch(3, Part.STABILIZER, 1, Part.COLLECTOR.duration()), "Legacy stabilization setup");
        long end = Part.COLLECTOR.duration() + Part.STABILIZER.duration();
        current.isCommissioned(end);
        var legacyPairs = (CompoundTag) BlackHoleArray.CODEC.encodeStart(NbtOps.INSTANCE, current).getOrThrow();
        legacyPairs.remove("commissioned_orbits");
        legacyPairs.putBoolean("commissioned", true);
        var migrated = BlackHoleArray.CODEC.parse(NbtOps.INSTANCE, legacyPairs).getOrThrow();
        helper.assertValueEqual(migrated.activePairs(), 1, "Old active pair must remain active despite new threshold");
        helper.assertTrue(migrated.orbitCommissioned(3), "Old commissioned orbit must migrate");
        helper.assertFalse(migrated.orbitCommissioned(0), "Empty legacy orbit must not be automatically activated");
    }

    private static CompoundTag legacySector(int collectors, int stabilizers, Part part, long arrival) {
        var sector = new CompoundTag();
        sector.putInt("collectors", collectors);
        sector.putInt("stabilizers", stabilizers);
        if (part != null) {
            var shipment = new CompoundTag();
            shipment.putString("part", part.getSerializedName());
            shipment.putLong("arrival", arrival);
            sector.put("pending", shipment);
        }
        return sector;
    }

    private static BlackHoleArray readLegacy(ListTag sectors, boolean commissioned) {
        var nbt = new CompoundTag();
        nbt.put("sectors", sectors);
        nbt.putBoolean("commissioned", commissioned);
        return BlackHoleArray.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow();
    }

    private static BlackHoleArray roundTrip(BlackHoleArray ring) {
        var nbt = BlackHoleArray.CODEC.encodeStart(NbtOps.INSTANCE, ring).getOrThrow();
        return BlackHoleArray.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow();
    }
}
