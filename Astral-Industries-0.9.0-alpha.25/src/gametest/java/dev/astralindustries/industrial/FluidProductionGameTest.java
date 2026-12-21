package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class FluidProductionGameTest {
    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "fluid_production_line"),
                    (Consumer<GameTestHelper>) FluidProductionGameTest::fluidLine);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "fluid_refinery_pause"),
                    (Consumer<GameTestHelper>) FluidProductionGameTest::refineryPausesAndResumes);
        });
    }

    private static void fluidLine(GameTestHelper helper) {
        BlockPos pump = new BlockPos(1, 85, 1);
        BlockPos crudeTank = pump.east(2);
        BlockPos refinery = pump.east(4);
        BlockPos smelter = pump.east(6);
        BlockPos fuelTank = pump.east(8);
        BlockPos cryogenicSmelter = pump.east(10);
        BlockPos cryogenicTank = pump.east(12);
        helper.setBlock(pump.below(), Machines.OIL_RESERVOIR.get());
        MachineEntity pumpMachine = placeMachine(helper, pump, Machines.OIL_PUMP.get(), 480);
        MachineEntity refineryMachine = placeMachine(helper, refinery, Machines.OIL_REFINERY.get(), 800);
        MachineEntity smelterMachine = placeMachine(helper, smelter, Machines.ALLOY_SMELTER.get(), 6_400);
        MachineEntity cryogenicMachine = placeMachine(helper, cryogenicSmelter, Machines.ALLOY_SMELTER.get(), 6_400);
        helper.setBlock(crudeTank, FluidNetwork.TANK.get());
        helper.setBlock(fuelTank, FluidNetwork.TANK.get());
        helper.setBlock(cryogenicTank, FluidNetwork.TANK.get());
        for (int offset = 1; offset <= 11; offset += 2) {
            helper.setBlock(pump.east(offset), FluidNetwork.PIPE.get().defaultBlockState()
                    .setValue(FluidPipeBlock.FACING, Direction.EAST));
        }
        smelterMachine.inventory().setItem(1, new ItemStack(Items.COPPER_INGOT));
        var europaIce = new ItemStack(Machines.EUROPA_ICE.get());
        helper.assertTrue(cryogenicMachine.inventory().canPlaceItem(0, europaIce), "The cryogenic ingredient must be accepted");
        cryogenicMachine.inventory().setItem(0, europaIce);
        cryogenicMachine.inventory().setItem(1, new ItemStack(Items.COPPER_INGOT));

        helper.succeedWhen(() -> {
            var tank = handler(helper, cryogenicTank);
            helper.assertValueEqual(tank.getAmountAsInt(0), 4_000, "Cryogenic fuel volume");
            helper.assertValueEqual(tank.getResource(0), FluidResource.of(PropellantFluids.CRYOGENIC_FUEL.get()), "Cryogenic fuel type");
            Block spent = helper.absolutePos(pump.below()).getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE;
            helper.assertBlockPresent(spent, pump.below());
            helper.assertTrue(pumpMachine.inventory().isEmpty() && refineryMachine.inventory().isEmpty(),
                    "The fluid line must work without canisters");
            helper.assertTrue(smelterMachine.inventory().isEmpty() && cryogenicMachine.inventory().isEmpty(),
                    "Both fuel batches must consume their additives");
            helper.assertValueEqual(handler(helper, cryogenicSmelter).getAmountAsInt(MachineFluidTanks.INPUT), 750,
                    "Three conventional fuel units must remain");
            helper.assertValueEqual(pumpMachine.stored() + refineryMachine.stored()
                    + smelterMachine.stored() + cryogenicMachine.stored(), 0, "Energy debited for the four complete operations");
        });
    }

    private static void refineryPausesAndResumes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        var refinery = placeMachine(helper, pos, Machines.OIL_REFINERY.get(), 800);
        var tanks = handler(helper, pos);
        var crude = FluidResource.of(OilFluids.STILL.get());
        var refined = FluidResource.of(PropellantFluids.REFINED_OIL.get());
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(tanks.insert(FluidResource.of(Fluids.WATER), 1_000, tx), 0, "Water must be rejected");
            helper.assertValueEqual(tanks.insert(refined, 1_000, tx), 0, "Automation cannot insert into the output");
            helper.assertValueEqual(tanks.insert(crude, 1_000, tx), 1_000, "Crude input volume");
            helper.assertValueEqual(tanks.extract(crude, 1_000, tx), 0, "Automation cannot extract from the input");
            helper.assertValueEqual(refinery.fluidTanks().produce(refined, MachineFluidTanks.CAPACITY, tx),
                    MachineFluidTanks.CAPACITY, "Output fill for the backpressure check");
            tx.commit();
        }
        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(refinery.stored(), 800, "A full output must pause processing without consuming energy");
            helper.assertValueEqual(refinery.workRemaining(), 0, "A full output must prevent progress");

            var lookup = helper.getLevel().registryAccess();
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
            refinery.saveAdditional(saved);
            var restored = new MachineEntity(refinery.getBlockPos(), refinery.getBlockState());
            restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, saved.buildResult()));
            helper.assertValueEqual(restored.fluidTanks().getResource(MachineFluidTanks.INPUT), crude, "Saved input type");
            helper.assertValueEqual(restored.fluidTanks().getAmountAsInt(MachineFluidTanks.INPUT), 1_000, "Saved input volume");
            helper.assertValueEqual(restored.fluidTanks().getResource(MachineFluidTanks.OUTPUT), refined, "Saved output type");
            helper.assertValueEqual(restored.fluidTanks().getAmountAsInt(MachineFluidTanks.OUTPUT),
                    MachineFluidTanks.CAPACITY, "Saved output volume");

            try (Transaction tx = Transaction.openRoot()) {
                helper.assertValueEqual(tanks.extract(refined, 1_000, tx), 1_000, "Free exactly one lot of capacity");
                tx.commit();
            }
        });
        helper.runAfterDelay(125, () -> {
            helper.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.INPUT), 0, "Consumed crude volume");
            helper.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.OUTPUT), MachineFluidTanks.CAPACITY,
                    "One finished lot fills the output after draining");
            helper.assertValueEqual(refinery.stored(), 0, "Energy debited after processing resumed");
            helper.succeed();
        });
    }

    private static MachineEntity placeMachine(GameTestHelper helper, BlockPos pos, Block block, int energy) {
        helper.setBlock(pos, block);
        var machine = helper.getBlockEntity(pos, MachineEntity.class);
        while (energy > 0) {
            try (Transaction tx = Transaction.openRoot()) {
                int moved = machine.energy().insert(energy, tx);
                helper.assertTrue(moved > 0, "Machine must accept enough energy for its batch");
                tx.commit();
                energy -= moved;
            }
        }
        return machine;
    }

    private static ResourceHandler<FluidResource> handler(GameTestHelper helper, BlockPos pos) {
        var handler = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(pos), Direction.WEST);
        helper.assertTrue(handler != null, "Expected a fluid capability at " + pos);
        return handler;
    }
}
