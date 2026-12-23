package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanChemicalPocketGameTest {
    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "titan_chemical_pocket"),
                (Consumer<GameTestHelper>) TitanChemicalPocketGameTest::test));
    }

    private static void test(GameTestHelper helper) {
        for (long seed : new long[]{0, 42, -517}) {
            int count = 0;
            for (int cz = -32; cz <= 32; cz++) {
                for (int cx = -32; cx <= 32; cx++) {
                    if (!TitanChemicalPocket.isCandidate(seed, cx, cz)) continue;
                    count++;
                    helper.assertTrue(Math.abs((cx << 4) + 8) >= 80 || Math.abs((cz << 4) + 8) >= 80,
                            "No chemical pocket candidates near the landing area");
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            helper.assertTrue(!TitanMethaneLakeFeature.isCandidate(seed, cx + dx, cz + dz),
                                    "Pocket candidates never share or adjoin a methane lake chunk");
                        }
                    }
                }
            }
            helper.assertTrue(count > 0, "The deterministic gate leaves candidate pockets for every sampled seed");
        }

        var vent = new BlockPos(200, 62, 88);
        var first = TitanChemicalPocket.update(null, vent, 100);
        var second = TitanChemicalPocket.update(null, vent, 140);
        helper.assertTrue(first != null && second != null, "Entrants start independent warning timers");
        helper.assertTrue(!first.active(159) && first.active(160), "Exactly sixty ticks of warning before applying slowness");
        helper.assertTrue(!second.active(160) && second.active(200), "Another player does not inherit the first player's elapsed time");
        var left = TitanChemicalPocket.update(first, null, 161);
        helper.assertTrue(left == null, "Leaving discards exposure entirely");
        var reentered = TitanChemicalPocket.update(left, vent, 162);
        helper.assertTrue(reentered != null && !reentered.active(163) && reentered.active(222),
                "Reentry starts a fresh warning window");
        var otherPocket = TitanChemicalPocket.update(first, vent.east(9), 161);
        helper.assertTrue(otherPocket != null && !otherPocket.active(162), "Different vents cannot share timers");
        helper.assertTrue(TitanChemicalPocket.within(vent, 203.5, 63, 88.5), "The three-block boundary is inside");
        helper.assertTrue(!TitanChemicalPocket.within(vent, 203.51, 63, 88.5), "One step out is safe");
        helper.assertTrue(!TitanChemicalPocket.within(vent, 200.5, 65, 88.5), "The pocket stays near the ground");
        helper.assertTrue(TitanChemicalPocket.EFFECT_TICKS <= 20, "Leaving clears this short effect within one second without touching other effects");

        var titan = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
        if (titan != null) {
            var marker = findNatural(titan);
            helper.assertTrue(marker != null, "An actual seeded Titan world generates a vent");
            double x = marker.getX() + .5, y = marker.getY() + 1, z = marker.getZ() + .5;
            helper.assertValueEqual(TitanChemicalPocket.findExposure(titan, x, y, z), marker, "Natural marker's hazard area is detected server-side");
            helper.assertTrue(TitanChemicalPocket.findExposure(titan, x, y + 3, z) == null, "Open air above pocket is safe");
            titan.setBlockAndUpdate(marker.above(2), Blocks.STONE.defaultBlockState());
            helper.assertTrue(TitanChemicalPocket.findExposure(titan, x, y, z) == null, "A solid roof shelters the player");
            titan.setBlockAndUpdate(marker.above(2), Blocks.AIR.defaultBlockState());
            org.slf4j.LoggerFactory.getLogger(TitanChemicalPocketGameTest.class)
                    .info("Titan chemical pocket: seed={}, marker={}, open/above/roof controls passed", titan.getSeed(), marker);
        }
        helper.succeed();
    }

    private static BlockPos findNatural(ServerLevel level) {
        for (int cz = -30; cz < 30; cz++) {
            for (int cx = -30; cx < 30; cx++) {
                if (!TitanChemicalPocket.isCandidate(level.getSeed(), cx, cz)) continue;
                level.getChunk(cx, cz);
                int x = (cx << 4) + 8, z = (cz << 4) + 8;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                var p = new BlockPos(x, y, z);
                if (level.getBlockState(p).is(TitanChemicalPocket.VENT.get())) return p;
            }
        }
        return null;
    }
}
