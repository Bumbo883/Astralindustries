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
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "industrial_buckets"),
                (Consumer<GameTestHelper>) FluidNetworkGameTest::bucketTransfers));
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "fluid_pipe_corners"),
                (Consumer<GameTestHelper>) FluidNetworkGameTest::automaticCorners));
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

    private static void bucketTransfers(GameTestHelper h) {
        var pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, FluidNetwork.TANK.get());
        var tank = h.getBlockEntity(pos, FluidTankEntity.class).contents();
        var player = h.makeMockServerPlayerInLevel();
        net.minecraft.world.level.GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        var fluids = new net.minecraft.world.level.material.Fluid[]{OilFluids.STILL.get(),
                PropellantFluids.REFINED_OIL.get(),PropellantFluids.ROCKET_FUEL.get(),PropellantFluids.CRYOGENIC_FUEL.get()};
        var buckets = new net.minecraft.world.item.Item[]{FluidNetwork.PETROLEUM_BUCKET.get(),FluidNetwork.REFINED_BUCKET.get(),
                FluidNetwork.ROCKET_BUCKET.get(),FluidNetwork.CRYOGENIC_BUCKET.get()};
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        for (int i=0;i<fluids.length;i++) {
            var resource=FluidResource.of(fluids[i]);
            h.assertValueEqual(fluids[i].getBucket(),buckets[i],"Fluid bucket mapping");
            tank.set(0,resource,1250);
            player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
            h.assertTrue(net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player,hand,h.absolutePos(pos),tank),"Fill bucket");
            h.assertTrue(player.getItemInHand(hand).is(buckets[i]),"Correct fluid bucket");
            h.assertValueEqual(tank.getAmountAsInt(0),250,"Exactly 1000 mB removed");
            h.assertFalse(net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player,hand,h.absolutePos(pos),new FluidTankEntity(h.absolutePos(pos),FluidNetwork.TANK.get().defaultBlockState()).contents())==false,"Filled bucket can drain");
            h.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET),"Empty container returned");
            h.assertFalse(net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player,hand,h.absolutePos(pos),tank),"Insufficient fluid does not fill");
            h.assertValueEqual(tank.getAmountAsInt(0),250,"Partial unchanged");
            player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(buckets[i]));
            h.assertTrue(net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player,hand,h.absolutePos(pos),tank),"Drain full bucket");
            h.assertValueEqual(tank.getAmountAsInt(0),1250,"Exact volume returned");
        }
        h.succeed();
    }

    private static void automaticCorners(GameTestHelper h) {
        var level = h.getLevel();
        var p = new BlockPos(1,2,1);
        var source = p.west();
        var bend = p.south();
        var destination = bend.above();
        h.setBlock(source, FluidNetwork.TANK.get());
        h.setBlock(destination, FluidNetwork.TANK.get());
        h.setBlock(p,pipe(Direction.EAST)); // disconnected output, may turn on player placement
        var block = FluidNetwork.PIPE.get();
        var player = h.makeMockServerPlayerInLevel();
        net.minecraft.world.level.GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        var actual = h.absolutePos(bend);
        Direction facing = block.placementOutput(level,actual,Direction.NORTH,Direction.SOUTH);
        h.assertValueEqual(facing,Direction.UP,"Unique vertical receiver selected");
        h.setBlock(bend,pipe(facing));
        block.setPlacedBy(level,actual,level.getBlockState(actual),player,new net.minecraft.world.item.ItemStack(block));
        h.assertValueEqual(level.getBlockState(h.absolutePos(p)).getValue(FluidPipeBlock.FACING),Direction.SOUTH,"Dangling pipe turns automatically");
        var from=h.getBlockEntity(source,FluidTankEntity.class).contents();
        var to=h.getBlockEntity(destination,FluidTankEntity.class).contents();
        var fluid=FluidResource.of(PropellantFluids.ROCKET_FUEL.get());
        from.set(0,fluid,1000);
        h.runAfterDelay(30,()->{
            h.assertValueEqual(from.getAmountAsInt(0),0,"Source exhausted");
            h.assertValueEqual(to.getAmountAsInt(0),1000,"All volume through L and vertical corner");
            h.succeed();
        });
    }

    private static BlockState pipe(Direction output) {
        return FluidNetwork.PIPE.get().defaultBlockState().setValue(FluidPipeBlock.FACING, output);
    }
}
