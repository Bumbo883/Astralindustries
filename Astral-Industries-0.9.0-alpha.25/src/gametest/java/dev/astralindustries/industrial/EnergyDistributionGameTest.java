package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EnergyDistributionGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "energy_distribution"),
                (Consumer<GameTestHelper>) EnergyDistributionGameTest::distribution));
    }

    private static void distribution(GameTestHelper helper) {
        helper.assertValueEqual(MachineEntity.Kind.GENERATOR.capacity(), 40_000, "Default generator capacity");
        helper.assertValueEqual(MachineEntity.Kind.BATTERY.capacity(), 1_000_000, "Default battery capacity");
        helper.assertValueEqual(MachineEntity.Kind.DARK_ENERGY_BATTERY.capacity(), 8_000_000, "Default dark battery capacity");
        helper.assertValueEqual(IndustrialConfig.SATELLITE_FUEL.get(), 8, "Default satellite fuel");
        helper.assertValueEqual(IndustrialConfig.ROVER_FUEL.get(), 12, "Default rover fuel");
        helper.assertValueEqual(IndustrialConfig.DRONE_FUEL.get(), 16, "Default drone fuel");
        helper.assertValueEqual(IndustrialConfig.SATELLITE_DURATION.get(), 200, "Default satellite duration");
        helper.assertValueEqual(IndustrialConfig.ROVER_DURATION.get(), 400, "Default rover duration");
        helper.assertValueEqual(IndustrialConfig.DRONE_DURATION.get(), 600, "Default drone duration");
        helper.assertValueEqual(IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get(), 40, "Default alloy smelter FE/tick");
        helper.assertValueEqual(IndustrialConfig.OXYGENATOR_FE_PER_TICK.get(), 40, "Default oxygenator FE/tick");
        helper.assertValueEqual(IndustrialConfig.ORBITAL_REFINER_FE_PER_TICK.get(), 1, "Default orbital refiner FE/tick");
        helper.assertValueEqual(IndustrialConfig.OIL_REFINERY_FE_PER_TICK.get(), 8, "Default oil refinery FE/tick");
        helper.assertValueEqual(IndustrialConfig.OIL_PUMP_FE_PER_TICK.get(), 6, "Default oil pump FE/tick");
        helper.assertValueEqual(IndustrialConfig.ANTIMATTER_SYNTHESIS_FE_PER_TICK.get(), 128, "Default synthesis FE/tick");
        helper.assertValueEqual(IndustrialConfig.DARK_ENERGY_FE_PER_WORK_UNIT.get(), 1, "Default dark energy FE/work unit");
        helper.assertValueEqual(IndustrialConfig.HABITAT_PRESSURE_FE_PER_TICK.get(), 1, "Default habitat pressure FE/tick");
        helper.assertValueEqual(MachineEntity.Kind.PRESS.workTicks(), 100, "Default press work ticks");
        helper.assertValueEqual(MachineEntity.Kind.ALLOY_SMELTER.workTicks(), 160, "Default alloy work ticks");
        helper.assertValueEqual(MachineEntity.Kind.OXYGENATOR.workTicks(), 300, "Default oxygenator work ticks");
        helper.assertValueEqual(MachineEntity.Kind.ORBITAL_REFINER.workTicks(), 200, "Default orbital refiner work ticks");
        helper.assertValueEqual(MachineEntity.Kind.OIL_PUMP.workTicks(), 80, "Default oil pump work ticks");
        helper.assertValueEqual(MachineEntity.Kind.OIL_REFINERY.workTicks(), 100, "Default oil refinery work ticks");
        helper.assertValueEqual(MachineEntity.Kind.ANTIMATTER_SYNTHESIZER.workTicks(), 600, "Default synthesis work ticks");
        helper.assertValueEqual(MachineEntity.Kind.DARK_ENERGY_RECEIVER.workTicks(), 60_000, "Default dark energy work per cell");
        BlockPos westBatteryPos = new BlockPos(0, 2, 2);
        BlockPos generatorPos = new BlockPos(1, 2, 2);
        BlockPos cablePos = new BlockPos(2, 2, 2);
        BlockPos eastBatteryPos = new BlockPos(3, 2, 2);
        helper.setBlock(westBatteryPos, Machines.BATTERY.get());
        helper.setBlock(generatorPos, Machines.GENERATOR.get());
        helper.setBlock(cablePos, Machines.CABLE.get());
        helper.setBlock(eastBatteryPos, Machines.BATTERY.get());

        var lookup = helper.getLevel().registryAccess();
        var generator = helper.getBlockEntity(generatorPos, MachineEntity.class);
        var charge = new CompoundTag();
        charge.putInt("energy", 10_000);
        generator.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, charge));
        helper.assertValueEqual(generator.stored(), 10_000, "Generator charge setup");

        var west = helper.getBlockEntity(westBatteryPos, MachineEntity.class);
        var east = helper.getBlockEntity(eastBatteryPos, MachineEntity.class);
        EnergyRoutes.resetStats();
        for (int tick = 0; tick < 10; tick++) {
            generator.tick();
            west.tick();
            east.tick();
        }

        helper.assertValueEqual(generator.stored() + west.stored() + east.stored(), 10_000,
                "Energy must be conserved during distribution");
        helper.assertTrue(west.stored() > 0, "West battery received nothing");
        helper.assertTrue(east.stored() > 0, "East battery (via cable) received nothing");
        int imbalance = Math.abs(west.stored() - east.stored());
        helper.assertTrue(imbalance <= IndustrialConfig.TRANSFER_FE_PER_TICK.get(),
                "Distribution must stay fair within one transfer budget, imbalance=" + imbalance);
        helper.assertTrue(generator.transferCursor() > 0, "Round-robin cursor must advance");

        var stats = EnergyRoutes.snapshot();
        helper.assertTrue(stats.searches() >= 10, "Route searches must be counted");
        helper.assertTrue(stats.cableVisits() >= 10, "Cable traversal must be counted");
        helper.assertTrue(stats.maxCablesVisited() <= IndustrialConfig.CABLE_SEARCH_LIMIT.get(),
                "Cable search exceeded the configured bound");

        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        generator.saveAdditional(saved);
        var restored = new MachineEntity(BlockPos.ZERO, Machines.GENERATOR.get().defaultBlockState());
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult()));
        helper.assertValueEqual(restored.transferCursor(), generator.transferCursor(),
                "Transfer cursor must persist");

        helper.succeed();
    }
}
