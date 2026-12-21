package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class FluidNetworkGameTest {
    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "fluid_network_backpressure"),
                (Consumer<GameTestHelper>) FluidNetworkGameTest::preservesFluidWithBackpressure));
    }

    private static void preservesFluidWithBackpressure(GameTestHelper helper) {
        var fuel = FluidResource.of(PropellantFluids.ROCKET_FUEL.get());
        var sourcePos = new BlockPos(1, 3, 1);
        var firstPipe = sourcePos.east();
        var elbow = firstPipe.east();
        var targetPos = elbow.south();
        helper.setBlock(sourcePos, FluidNetwork.TANK.get());
        helper.setBlock(targetPos, FluidNetwork.TANK.get());
        helper.setBlock(firstPipe, pipe(Direction.WEST));
        helper.setBlock(elbow, pipe(Direction.SOUTH));
        var source = helper.getBlockEntity(sourcePos, FluidTankEntity.class).contents();
        var tank = helper.getBlockEntity(targetPos, FluidTankEntity.class);
        var target = tank.contents();
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(source.insert(fuel, 1_000, transaction), 1_000, "Source setup");
            helper.assertValueEqual(target.insert(fuel, FluidTankEntity.CAPACITY - 125, transaction),
                    FluidTankEntity.CAPACITY - 125, "Target setup");
            transaction.commit();
        }

        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(source.getAmountAsInt(0), 1_000, "The reversed pipe must block flow");
            helper.assertValueEqual(target.getAmountAsInt(0), FluidTankEntity.CAPACITY - 125, "Target before flow");
            helper.setBlock(firstPipe, pipe(Direction.EAST));
        });
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(source.getAmountAsInt(0), 875, "The full target leaves surplus in the source");
            helper.assertValueEqual(target.getAmountAsInt(0), FluidTankEntity.CAPACITY, "The elbow conveys the partial volume");

            var absolute = helper.absolutePos(targetPos);
            var level = helper.getLevel();
            var drops = Block.getDrops(tank.getBlockState(), level, absolute, tank);
            helper.assertValueEqual(drops.size(), 1, "Exactly one tank must drop");
            helper.assertTrue(drops.getFirst().is(FluidNetwork.TANK.get().asItem()), "Expected a tank item");
            var placed = new FluidTankEntity(absolute, tank.getBlockState());
            placed.applyComponentsFromItemStack(drops.getFirst());
            helper.assertValueEqual(placed.contents().getAmountAsInt(0), FluidTankEntity.CAPACITY, "Recovered volume");
            helper.assertValueEqual(placed.contents().getResource(0), fuel, "Recovered fluid type");
            helper.succeed();
        });
    }

    private static BlockState pipe(Direction output) {
        return FluidNetwork.PIPE.get().defaultBlockState().setValue(FluidPipeBlock.FACING, output);
    }
}
