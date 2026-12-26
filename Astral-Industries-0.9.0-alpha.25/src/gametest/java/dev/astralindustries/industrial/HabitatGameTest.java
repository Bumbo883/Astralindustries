package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class HabitatGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(id("habitat_pressure"), (Consumer<GameTestHelper>) HabitatGameTest::pressure);
            registry.register(id("oxygenator_direct_refill"), (Consumer<GameTestHelper>) HabitatGameTest::directRefill);
        });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
    }

    private static void pressure(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(3, 3, 3);
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 1; z <= 5; z++) {
                    if (x == 1 || x == 5 || y == 1 || y == 5 || z == 1 || z == 5) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
                    }
                }
            }
        }
        helper.setBlock(controllerPos, Machines.PRESSURE_CONTROLLER.get());
        BlockPos absoluteController = helper.absolutePos(controllerPos);
        HabitatPressure.Volume volume = HabitatPressure.scan(helper.getLevel(), absoluteController);
        helper.assertTrue(volume.sealed(), "A glass-walled room should hold pressure");
        helper.assertValueEqual(volume.airCells().size(), 26, "Interior air cell count around the controller");

        BlockPos doorPos = new BlockPos(5, 2, 3);
        var lower = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        var upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        helper.setBlock(doorPos, lower);
        helper.setBlock(doorPos.above(), upper);
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.CHEST);
        helper.assertTrue(HabitatPressure.scan(helper.getLevel(), absoluteController).sealed(),
                "A closed iron door and interior furniture should preserve the seal");

        MachineEntity controller = helper.getBlockEntity(controllerPos, MachineEntity.class);
        insertEnergy(helper, controllerPos, 2);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(controllerPos, MachineBlock.ACTIVE, true);
                    helper.assertValueEqual(controller.stored(), 1, "The first powered tick should consume one FE");
                })
                .thenWaitUntil(1, () -> {
                    helper.assertBlockProperty(controllerPos, MachineBlock.ACTIVE, true);
                    helper.assertValueEqual(controller.stored(), 0, "The second powered tick should consume one FE");
                })
                .thenWaitUntil(1, () -> helper.assertBlockProperty(controllerPos, MachineBlock.ACTIVE, false))
                .thenExecute(() -> insertEnergy(helper, controllerPos, 100))
                .thenWaitUntil(() -> helper.assertBlockProperty(controllerPos, MachineBlock.ACTIVE, true))
                .thenExecute(() -> {
                    helper.setBlock(doorPos.relative(Direction.EAST), Blocks.AIR);
                    helper.setBlock(doorPos.above().relative(Direction.EAST), Blocks.AIR);
                    helper.setBlock(doorPos.relative(Direction.EAST, 2), Blocks.AIR);
                    helper.setBlock(doorPos.below(), Blocks.REDSTONE_BLOCK);
                    helper.assertBlockProperty(doorPos, DoorBlock.OPEN, true);
                    helper.assertFalse(HabitatPressure.scan(helper.getLevel(), absoluteController).sealed(),
                            "Opening the pressurized door should expose the interior to vacuum");
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(controllerPos, MachineBlock.ACTIVE, false);
                    helper.assertTrue(controller.stored() > 0, "The open door must vent the habitat while energy remains");
                })
                .thenSucceed();
    }

    private static void directRefill(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Machines.OXYGENATOR.get());
        MachineEntity oxygenator = helper.getBlockEntity(pos, MachineEntity.class);
        var player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        BlockPos absolute=helper.absolutePos(pos);
        player.setPos(absolute.getX()+.5,absolute.getY()+1.0,absolute.getZ()+.5);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
        MoonSurvival.setOxygen(player, 100);
        oxygenator.inventory().setItem(1, new ItemStack(AstralContent.OXYGEN_CANISTER.get()));

        player.setPos(absolute.getX()+16.5,absolute.getY()+1.0,absolute.getZ()+.5);
        helper.assertFalse(oxygenator.refillFromStoredCanister(player),"A distant player cannot refill");
        helper.assertValueEqual(MoonSurvival.oxygen(player),100,"Distance cannot grant oxygen");
        player.setPos(absolute.getX()+.5,absolute.getY()+1.0,absolute.getZ()+.5);
        oxygenator.inventory().setItem(1,new ItemStack(Items.STICK));
        helper.assertFalse(oxygenator.refillFromStoredCanister(player),"A non-canister item must never grant oxygen");
        helper.assertValueEqual(MoonSurvival.oxygen(player),100,"Invalid output cannot grant oxygen");
        oxygenator.inventory().setItem(1,new ItemStack(AstralContent.OXYGEN_CANISTER.get()));
        helper.assertTrue(oxygenator.refillFromStoredCanister(player), "A stored canister should refill the player's suit directly");
        helper.assertValueEqual(MoonSurvival.oxygen(player), 100 + MoonSurvival.CANISTER_OXYGEN_TICKS,
                "Direct refill amount");
        helper.assertTrue(oxygenator.inventory().getItem(1).isEmpty(), "Direct refill should consume one stored canister");

        oxygenator.inventory().setItem(1, new ItemStack(AstralContent.OXYGEN_CANISTER.get()));
        MoonSurvival.setOxygen(player, MoonSurvival.oxygenCapacity(player));
        helper.assertTrue(oxygenator.refillFromStoredCanister(player), "The station should report a full oxygen reserve");
        helper.assertTrue(oxygenator.inventory().getItem(1).is(AstralContent.OXYGEN_CANISTER.get()),
                "A full reserve should not consume the station's canister");
        helper.succeed();
    }

    private static void insertEnergy(GameTestHelper helper, BlockPos pos, int amount) {
        EnergyHandler energy = helper.getLevel().getCapability(Capabilities.Energy.BLOCK,
                helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(energy != null, "The pressure controller has no FE input");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(energy.insert(amount, transaction), amount, "Energy accepted");
            transaction.commit();
        }
    }

    private static void extractAll(EnergyHandler energy, int amount) {
        try (Transaction transaction = Transaction.openRoot()) {
            energy.extract(amount, transaction);
            transaction.commit();
        }
    }

    private HabitatGameTest() {}
}

