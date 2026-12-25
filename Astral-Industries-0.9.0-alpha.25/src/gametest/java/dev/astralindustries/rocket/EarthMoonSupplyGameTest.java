package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.FluidNetwork;
import dev.astralindustries.industrial.FluidPipeBlock;
import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.industrial.OilFluids;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class EarthMoonSupplyGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "earth_moon_supply"),
                (Consumer<GameTestHelper>) EarthMoonSupplyGameTest::exercise));
    }

    private static void exercise(GameTestHelper helper) {
        var world = helper.getLevel();
        BlockPos pump = new BlockPos(1, 115, 1);
        BlockPos refinery = pump.east(2);
        BlockPos tank = pump.east(4);
        BlockPos smelter = pump.east(6);
        BlockPos module = pump.east(8);
        BlockPos pad = module.east(2);
        BlockPos bench = module.south(2);
        BlockPos absoluteModule = helper.absolutePos(module);
        BlockPos absolutePad = helper.absolutePos(pad);
        Direction towardPad = Direction.getApproximateNearest(absolutePad.getX() - absoluteModule.getX(), 0,
                absolutePad.getZ() - absoluteModule.getZ());
        for (BlockPos deposit : new BlockPos[]{pump.below(), pump.below(2), pump.below(3), pump.below(4)}) {
            helper.setBlock(deposit, OilFluids.POOL.get());
        }
        helper.setBlock(pump, Machines.OIL_PUMP.get());
        helper.setBlock(refinery, Machines.OIL_REFINERY.get());
        helper.setBlock(tank, FluidNetwork.TANK.get());
        helper.setBlock(smelter, Machines.ALLOY_SMELTER.get());
        helper.setBlock(module, Machines.LAUNCH_FUEL_MODULE.get());
        world.setBlockAndUpdate(absoluteModule, world.getBlockState(absoluteModule)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, towardPad));
        RocketLaunchGameTest.setDeck(helper, pad, 3, Machines.ROCKET_LAUNCH_PAD.get());
        helper.setBlock(bench, Machines.ROCKET_ASSEMBLY_BENCH.get());
        for (int offset : new int[]{1, 3, 5, 7}) {
            world.setBlockAndUpdate(helper.absolutePos(pump.east(offset)),
                    FluidNetwork.PIPE.get().defaultBlockState().setValue(FluidPipeBlock.FACING, towardPad));
        }
        MachineEntity pumpMachine = helper.getBlockEntity(pump, MachineEntity.class);
        MachineEntity refineryMachine = helper.getBlockEntity(refinery, MachineEntity.class);
        MachineEntity smelterMachine = helper.getBlockEntity(smelter, MachineEntity.class);
        smelterMachine.inventory().setItem(1, new ItemStack(Items.COPPER_INGOT, 4));
        var reserve = helper.getBlockEntity(module, LaunchFuelModuleEntity.class);
        // The machine's FE capability limits each insertion, like a real power connection.
        for (int tick = 0; tick <= 900; tick += 20) {
            helper.runAfterDelay(tick + 1, () -> {
                try (var energy = Transaction.openRoot()) {
                    pumpMachine.energy().insert(1000, energy);
                    refineryMachine.energy().insert(1000, energy);
                    smelterMachine.energy().insert(1000, energy);
                    energy.commit();
                }
            });
        }

        helper.runAfterDelay(920, () -> {
            int required = FlightSite.roundTripFuel(FlightSite.EARTH, FlightSite.MOON);
            helper.assertValueEqual(reserve.reserve(false), required, "The liquid line must supply the lunar round trip");
            helper.assertTrue(smelterMachine.inventory().getItem(1).isEmpty(), "The four batches must consume four copper");
            for (int depth = 1; depth <= 4; depth++) {
                helper.assertFalse(world.getFluidState(helper.absolutePos(pump.below(depth))).isSource(),
                        "Each batch must deplete one source");
            }
            var player = helper.makeMockServerPlayerInLevel();
            GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
            player.setPos(Vec3.atCenterOf(helper.absolutePos(bench)));
            helper.useBlock(bench, player);
            helper.assertTrue(player.containerMenu instanceof RocketAssemblyMenu, "The assembly bench must open");
            var assembly = (RocketAssemblyMenu) player.containerMenu;
            for (int index = 0; index < RocketAssemblyRecipe.INPUT_COUNT; index++) {
                assembly.getSlot(index).set(RocketAssemblyRecipe.T1.requirement(index));
            }
            ItemStack ship = assembly.quickMoveStack(player, RocketAssemblyMenu.RESULT_SLOT);
            helper.assertTrue(ship.is(AstralContent.MODULAR_ROCKET.get()), "The T1 must be assembled");
            player.closeContainer();
            player.setPos(Vec3.atCenterOf(absoluteModule));
            player.setItemInHand(InteractionHand.MAIN_HAND, ship);
            var padHit = new BlockHitResult(Vec3.atCenterOf(absolutePad), Direction.UP, absolutePad, false);
            helper.assertTrue(world.getBlockState(absolutePad).useItemOn(ship, world, player, InteractionHand.MAIN_HAND, padHit)
                    .consumesAction(), "The assembled T1 must deploy");
            var rocket = world.getEntitiesOfClass(BoardableRocketEntity.class, new AABB(absolutePad)).getFirst();
            helper.useBlock(module, player);
            helper.assertTrue(player.containerMenu instanceof LaunchFuelMenu, "The liquid can be pumped into the vehicle");
            var fuel = (LaunchFuelMenu) player.containerMenu;
            helper.assertTrue(fuel.clickMenuButton(player, LaunchFuelMenu.TRANSFER_STANDARD), "The T1 must accept the fuel");
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), 0, "A transfer must start without instantly filling the rocket");
            helper.runAfterDelay(required * LaunchFuelModuleEntity.TRANSFER_INTERVAL + 10, () -> {
            helper.assertValueEqual(RocketItem.fuelLevel(rocket.getItem()), required, "The T1 must carry a return reserve");
            helper.assertValueEqual(reserve.reserveMb(false), 0, "The fuel transferred exactly once");
            player.closeContainer();
            rocket.discard();
            helper.succeed();
            });
        });
    }
}
