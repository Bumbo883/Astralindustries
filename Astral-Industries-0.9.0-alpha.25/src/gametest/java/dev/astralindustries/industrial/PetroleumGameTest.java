package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PetroleumGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "finite_petroleum"),
                (Consumer<GameTestHelper>) PetroleumGameTest::finitePetroleum));
    }

    private static void finitePetroleum(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int x = 8 - Math.floorMod(origin.getX(), 16);
        int z = 8 - Math.floorMod(origin.getZ(), 16);
        checkField(helper, new BlockPos(x, 195, z), false);
        checkField(helper, new BlockPos(x, 220, z), true);
        checkCoveredSeep(helper, new BlockPos(x, 235, z));
        checkPump(helper, new BlockPos(x, 248, z));
    }

    private static void checkField(GameTestHelper helper, BlockPos surface, boolean wet) {
        var level = helper.getLevel();
        var underground = surface.below(7);
        for (BlockPos pos : BlockPos.betweenClosed(underground.offset(-2, -1, -2), underground.offset(2, 0, 2))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        for (BlockPos pos : BlockPos.betweenClosed(surface.offset(-2, -1, -2), surface.offset(2, 0, 2))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        if (wet) helper.setBlock(surface.above(), Blocks.WATER);

        BlockPos center = helper.absolutePos(surface);
        OilFieldFeature.placeDeposit(level, helper.absolutePos(underground), 2, OilFieldFeature.seepFootprint(level, center));
        int surfaceCount = countDeposits(helper, surface.offset(-2, 0, -2), surface.offset(2, 0, 2));
        helper.assertValueEqual(surfaceCount, wet ? 0 : 5, "Surface pores must form only on dry ground");
        int undergroundCount = countDeposits(helper, underground.offset(-2, -1, -2), underground.offset(2, 0, 2));
        helper.assertValueEqual(surfaceCount + undergroundCount, 26, "Seep must preserve reservoir volume");
        var field = new OilFieldFeature.Field(center.getX(), center.getZ(), 2);
        helper.assertTrue(field.findDeposit(level, center) != null, "The prospector must find liquid sources");
        if (!wet) {
            var source = level.getFluidState(center);
            helper.assertTrue(source.isSource() && source.is(OilFluids.STILL.get()), "Seep must use the actual petroleum source");
            helper.assertFalse(source.getFluidType().canConvertToSource(source, level, center), "Petroleum must not renew");
            var pickup = OilFluids.POOL.get().pickupBlock(null, level, center, level.getBlockState(center));
            helper.assertTrue(pickup.isEmpty() && level.getFluidState(center).isSource(), "A bucket must not remove oil");
        } else {
            helper.assertBlockPresent(Blocks.WATER, surface.above());
        }
    }

    private static void checkCoveredSeep(GameTestHelper helper, BlockPos fieldCenter) {
        var source = fieldCenter.east(4);
        helper.setBlock(source, OilFluids.POOL.get());
        helper.setBlock(source.above(4), Blocks.STONE);
        var center = helper.absolutePos(fieldCenter);
        var absoluteSource = helper.absolutePos(source);
        var field = new OilFieldFeature.Field(center.getX(), center.getZ(), 2);
        helper.assertValueEqual(field.findDeposit(helper.getLevel(), absoluteSource), absoluteSource,
                "The prospector must retain sight of a relocated source after it is covered");
    }

    private static int countDeposits(GameTestHelper helper, BlockPos from, BlockPos to) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (OilFluids.isDeposit(helper.getLevel().getBlockState(helper.absolutePos(pos)))) count++;
        }
        return count;
    }

    private static void checkPump(GameTestHelper helper, BlockPos pumpPos) {
        var level = helper.getLevel();
        var deposit = pumpPos.below();
        var flowing = OilFluids.POOL.get().defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
        helper.setBlock(deposit, flowing);
        helper.assertTrue(MachineEntity.oilBelow(level, helper.absolutePos(pumpPos)) == null, "Flowing oil is not an extractable source");
        helper.setBlock(deposit, OilFluids.POOL.get());
        helper.setBlock(pumpPos, Machines.OIL_PUMP.get());
        helper.setBlock(pumpPos.west(), Machines.GENERATOR.get());
        var generator = helper.getBlockEntity(pumpPos.west(), MachineEntity.class);
        generator.inventory().setItem(0, new ItemStack(Items.COAL));
        var pump = helper.getBlockEntity(pumpPos, MachineEntity.class);
        pump.inventory().setItem(0, new ItemStack(AstralContent.EMPTY_OIL_CANISTER.get(), 2));
        helper.runAfterDelay(160, () -> {
            var output = pump.inventory().getItem(1);
            helper.assertTrue(output.is(AstralContent.CRUDE_OIL.get()) && output.getCount() == 1,
                    "One source must yield exactly one crude oil canister");
            helper.assertValueEqual(pump.inventory().getItem(0).getCount(), 1, "The pump must stop without a second source");
            helper.assertFalse(level.getFluidState(helper.absolutePos(deposit)).isSource(), "The pumped source must remain depleted");
            helper.succeed();
        });
    }
}
