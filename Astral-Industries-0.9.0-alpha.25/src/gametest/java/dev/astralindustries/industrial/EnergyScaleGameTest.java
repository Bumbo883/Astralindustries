package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * TA-02 scale measurement: 30 generators feed 30 batteries through 30 cable blocks (90 placed
 * blocks) for 120 ticks. Asserts bounded route searches and records measured MSPT in the log.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EnergyScaleGameTest {
    private static final int BANDS = 3;
    private static final int WIDTH = 10;
    private static final int TICKS = 120;

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "energy_scale"),
                (Consumer<GameTestHelper>) EnergyScaleGameTest::scale));
    }

    private static void scale(GameTestHelper helper) {
        var level = helper.getLevel();
        var lookup = level.registryAccess();
        var batteries = new ArrayList<BlockPos>();
        for (int band = 0; band < BANDS; band++) {
            for (int x = 0; x < WIDTH; x++) {
                var generatorPos = helper.absolutePos(new BlockPos(x, 1, band * 3));
                var cablePos = helper.absolutePos(new BlockPos(x, 1, band * 3 + 1));
                var batteryPos = helper.absolutePos(new BlockPos(x, 1, band * 3 + 2));
                level.setBlockAndUpdate(generatorPos, Machines.GENERATOR.get().defaultBlockState());
                level.setBlockAndUpdate(cablePos, Machines.CABLE.get().defaultBlockState());
                level.setBlockAndUpdate(batteryPos, Machines.BATTERY.get().defaultBlockState());
                batteries.add(batteryPos);
                var generator = (MachineEntity) level.getBlockEntity(generatorPos);
                var charge = new CompoundTag();
                charge.putInt("energy", 5_000);
                generator.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, charge));
            }
        }

        EnergyRoutes.resetStats();
        long start = System.nanoTime();
        helper.runAfterDelay(TICKS, () -> {
            double mspt = (System.nanoTime() - start) / 1_000_000.0 / TICKS;
            var stats = EnergyRoutes.snapshot();
            boolean anyCharged = batteries.stream()
                    .anyMatch(pos -> ((MachineEntity) level.getBlockEntity(pos)).stored() > 0);
            helper.assertTrue(anyCharged, "No battery charged in the scale scenario");
            helper.assertTrue(stats.searches() > 0, "No route searches recorded in the scale scenario");
            helper.assertTrue(stats.maxCablesVisited() <= IndustrialConfig.CABLE_SEARCH_LIMIT.get(),
                    "Cable search exceeded the configured bound at scale");
            System.out.println("[A01-SCALE] machines=" + (BANDS * WIDTH * 3) + " ticks=" + TICKS
                    + " mspt~" + String.format(java.util.Locale.ROOT, "%.2f", mspt) + " stats=" + stats);
            helper.succeed();
        });
    }
}
