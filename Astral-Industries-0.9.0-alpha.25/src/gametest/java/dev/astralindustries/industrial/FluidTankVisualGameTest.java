package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class FluidTankVisualGameTest {
    @SubscribeEvent static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "fluid_tank_visual_updates"),
                (Consumer<GameTestHelper>) FluidTankVisualGameTest::test));
    }
    static void test(GameTestHelper h) {
        var pos = new BlockPos(1, 2, 1);
        var reinforcedPos = pos.east();
        h.setBlock(pos, FluidNetwork.TANK.get());
        h.setBlock(reinforcedPos, FluidNetwork.REINFORCED_TANK.get());
        var tank = h.getBlockEntity(pos, FluidTankEntity.class);
        var reinforced = h.getBlockEntity(reinforcedPos, FluidTankEntity.class);
        var fluid = FluidResource.of(PropellantFluids.ROCKET_FUEL.get());
        var tankBlock = (FluidTankBlock)tank.getBlockState().getBlock();
        h.assertTrue(tankBlock.getTicker(h.getLevel(), tank.getBlockState(), tank.getType()) == null,
                "Idle tank must not register a block entity ticker");
        // A simulated/rolled-back transaction must not change storage or gauge.
        try(var tx = Transaction.openRoot()) {
            h.assertValueEqual(tank.contents().insert(fluid, tank.capacity(), tx), tank.capacity(), "Simulation");
        }
        h.runAfterDelay(5, () -> {
            h.assertValueEqual(tank.contents().getAmountAsInt(0), 0, "Rolled-back volume");
            h.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.LEVEL), 0, "Rolled-back gauge");
            // A real automation transfer not initiated by useItemOn must refresh next tick.
            try(var tx = Transaction.openRoot()) {
                h.assertValueEqual(tank.contents().insert(fluid, tank.capacity(), tx), tank.capacity(), "Commit");
                tx.commit();
            }
            h.runAfterDelay(3, () -> {
                h.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.LEVEL), 8, "Committed gauge");
                h.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.FLUID), 3, "Committed fluid");
                var stack = new ItemStack(FluidNetwork.REINFORCED_TANK.get());
                stack.set(FluidNetwork.TANK_CONTENTS.get(), net.neoforged.neoforge.fluids.FluidStackTemplate.fromNonEmptyStack(
                        fluid.toStack(reinforced.capacity()/2)));
                reinforced.applyComponentsFromItemStack(stack);
                reinforced.onLoad();
                try(var tx = Transaction.openRoot()) {
                    h.assertValueEqual(tank.contents().extract(fluid, tank.capacity(), tx), tank.capacity(), "Empty");
                    tx.commit();
                }
                h.runAfterDelay(3, () -> {
                    h.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.LEVEL), 0, "Empty gauge");
                    h.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.FLUID), 0, "No residual fluid");
                    h.assertValueEqual(reinforced.contents().getAmountAsInt(0), reinforced.capacity()/2, "Component volume");
                    h.assertValueEqual(reinforced.getBlockState().getValue(FluidTankBlock.LEVEL), 4, "Restore and onLoad refresh");
                    h.assertValueEqual(reinforced.getBlockState().getValue(FluidTankBlock.FLUID), 3, "Restore fluid");
                    h.succeed();
                });
            });
        });
    }
}
