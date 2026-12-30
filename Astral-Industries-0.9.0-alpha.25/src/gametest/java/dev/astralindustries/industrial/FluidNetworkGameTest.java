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
            helper.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.LEVEL), 8, "Gauge updated after committed pipe transfer");
            helper.assertValueEqual(tank.getBlockState().getValue(FluidTankBlock.FLUID), 3, "Gauge displays fuel type");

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
        vanillaBucketBlockInteraction(h, pos, player);
        machineBucketInteraction(h, pos, player);
        h.succeed();
    }

    // Exercise the block's actual item interaction, not merely FluidUtil.
    private static void vanillaBucketBlockInteraction(GameTestHelper h, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        var block=FluidNetwork.TANK.get();
        var level=h.getLevel();
        var absolute=h.absolutePos(pos);
        var tank=h.getBlockEntity(pos,FluidTankEntity.class).contents();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var adjacent=absolute.east();
        h.setBlock(pos.east(),net.minecraft.world.level.block.Blocks.AIR);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute),
                Direction.EAST,absolute,false);
        var water=FluidResource.of(net.minecraft.world.level.material.Fluids.WATER);
        var lava=FluidResource.of(net.minecraft.world.level.material.Fluids.LAVA);
        var filled=new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.WATER_BUCKET,net.minecraft.world.item.Items.LAVA_BUCKET};
        var resources=new FluidResource[]{water,lava};
        tank.set(0,FluidResource.EMPTY,0);
        for(int i=0;i<filled.length;i++){
            player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(filled[i]));
            h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                    net.minecraft.world.InteractionResult.SUCCESS,"Full vanilla bucket must be consumed by the tank interaction");
            h.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET),"Empty vanilla bucket returned");
            h.assertValueEqual(tank.getResource(0),resources[i],"Stored exact foreign fluid");
            h.assertValueEqual(tank.getAmountAsInt(0),1000,"Stored exact bucket volume");
            h.assertTrue(level.getFluidState(adjacent).isEmpty(),"Tank transfer must not spill fluid");
            h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                    net.minecraft.world.InteractionResult.SUCCESS,"Empty bucket extracts fluid");
            h.assertTrue(player.getItemInHand(hand).is(filled[i]),"Correct vanilla fluid bucket extracted");
            h.assertValueEqual(tank.getAmountAsInt(0),0,"Round trip conserves the full bucket");
        }
        tank.set(0,lava,1000);
        player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(filled[0]));
        h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                net.minecraft.world.InteractionResult.FAIL,"Incompatible fluid must reject without terrain fallback");
        h.assertTrue(player.getItemInHand(hand).is(filled[0]),"Incompatible bucket retained");
        h.assertValueEqual(tank.getResource(0),lava,"Incompatible existing resource retained");
        h.assertValueEqual(tank.getAmountAsInt(0),1000,"Incompatible existing volume retained");
        tank.set(0,water,FluidTankEntity.CAPACITY-500);
        h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                net.minecraft.world.InteractionResult.FAIL,"Insufficient free capacity must reject full bucket");
        h.assertTrue(player.getItemInHand(hand).is(filled[0]),"Overcapacity bucket retained");
        h.assertValueEqual(tank.getAmountAsInt(0),FluidTankEntity.CAPACITY-500,"No partial transfer on overflow");
        h.assertTrue(level.getFluidState(adjacent).isEmpty(),"Adjacent block stayed dry after rejected interactions");
    }

    private static void machineBucketInteraction(GameTestHelper h, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        var level = h.getLevel();
        var block = (MachineBlock) dev.astralindustries.registry.Machines.OIL_REFINERY.get();
        h.setBlock(pos, block);
        var absolute = h.absolutePos(pos);
        var tanks = h.getBlockEntity(pos, MachineEntity.class).fluidTanks();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute),
                Direction.EAST, absolute, false);
        player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(FluidNetwork.PETROLEUM_BUCKET.get()));
        h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                net.minecraft.world.InteractionResult.SUCCESS,"Refinery accepts petroleum bucket");
        h.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.INPUT),1000,"Exact input volume");
        h.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.BUCKET),"Empty bucket returned");
        player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                net.minecraft.world.InteractionResult.FAIL,"Refinery rejects water");
        h.assertTrue(player.getItemInHand(hand).is(net.minecraft.world.item.Items.WATER_BUCKET),"Rejected bucket retained");
        h.assertTrue(level.getFluidState(absolute.east()).isEmpty(),"No spill on failed transfer");
        h.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.INPUT),1000,"Input volume preserved");
        tanks.set(MachineFluidTanks.OUTPUT,FluidResource.of(PropellantFluids.REFINED_OIL.get()),1000);
        player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
        h.assertValueEqual(block.useItemOn(player.getItemInHand(hand),level.getBlockState(absolute),level,absolute,player,hand,hit),
                net.minecraft.world.InteractionResult.SUCCESS,"Extract refinery output");
        h.assertTrue(player.getItemInHand(hand).is(FluidNetwork.REFINED_BUCKET.get()),"Correct filled bucket");
        h.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.OUTPUT),0,"Output withdrawn");
        h.assertValueEqual(tanks.getAmountAsInt(MachineFluidTanks.INPUT),1000,"Input unaffected by extraction");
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
        h.assertValueEqual(block.predictPlacementOutput(level,actual,Direction.NORTH,Direction.SOUTH),
                facing,"Known client topology predicts server corner without querying capabilities");
        // Independent empty placement near the launch fuel module, including its blocked front face.
        var modulePipe = p.east(4);
        var modulePos = modulePipe.east();
        var module = dev.astralindustries.registry.Machines.LAUNCH_FUEL_MODULE.get();
        var moduleState = module.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        h.setBlock(modulePos,moduleState);
        var modulePipeAbsolute = h.absolutePos(modulePipe);
        h.assertValueEqual(block.placementOutput(level,modulePipeAbsolute,Direction.SOUTH,Direction.UP),
                Direction.EAST,"Module accepts pipes from rear/side");
        h.assertValueEqual(block.predictPlacementOutput(level,modulePipeAbsolute,Direction.SOUTH,Direction.UP),
                Direction.EAST,"Client predicts module input");
        h.setBlock(modulePos,moduleState.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        h.assertValueEqual(block.placementOutput(level,modulePipeAbsolute,Direction.SOUTH,Direction.UP),
                Direction.SOUTH,"Module deck-facing face is not an endpoint");
        h.assertValueEqual(block.predictPlacementOutput(level,modulePipeAbsolute,Direction.SOUTH,Direction.UP),
                Direction.SOUTH,"Client also rejects the module deck-facing face");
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
