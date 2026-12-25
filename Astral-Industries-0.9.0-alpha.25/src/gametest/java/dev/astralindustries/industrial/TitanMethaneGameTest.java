package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanMethaneGameTest {
    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "titan_methane_line"),
                (Consumer<GameTestHelper>) TitanMethaneGameTest::methaneLine));
    }

    private static void methaneLine(GameTestHelper helper) {
        var overworld = helper.getLevel();
        var titanLevel = overworld.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
        boolean realTitan = titanLevel != null;
        // The headless GameTest runner bakes only the vanilla stems; a dedicated world exercises extraction on Titan.
        var titan = realTitan ? titanLevel : overworld;
        if (realTitan) {
            helper.assertTrue(findNaturallyGeneratedLake(titan) != null, "At least one naturally generated lake in 16 nearby candidate regions");
        }
        var plans=TitanLakePlan.lakes(42);helper.assertValueEqual(plans.size(),5,"Five rare world landmarks");
        for(var lake:plans){helper.assertTrue(lake.shore(42,lake.x(),lake.z())<0,"Wet center");helper.assertTrue(lake.shore(42,lake.x()+lake.bound(),lake.z())>0,"Finite footprint");for(var other:plans)if(other!=lake)helper.assertTrue(Math.hypot(lake.x()-other.x(),lake.z()-other.z())>lake.bound()+other.bound(),"Separated lakes");}
        var center = new BlockPos(4104, 175, 4104);
        titan.getChunk(center);
        for (var pos : BlockPos.betweenClosed(center.offset(-3, 0, -3), center.offset(3, 0, 3))) {
            titan.setBlockAndUpdate(pos.below(), Blocks.BROWN_TERRACOTTA.defaultBlockState());
            titan.setBlockAndUpdate(pos, Blocks.BROWN_TERRACOTTA.defaultBlockState());
            titan.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        }
        titan.setBlockAndUpdate(center.east(3), Blocks.BRICKS.defaultBlockState());
        helper.assertTrue(!TitanMethaneLakeFeature.placeBasin(titan, center), "Refuse to overwrite a structure");
        helper.assertTrue(titan.getBlockState(center).is(Blocks.BROWN_TERRACOTTA), "Refused basin must not partially write");
        titan.setBlockAndUpdate(center.east(3), Blocks.BROWN_TERRACOTTA.defaultBlockState());
        helper.assertTrue(TitanMethaneLakeFeature.placeBasin(titan, center), "Generate a basin in suitable terrain");
        helper.assertTrue(!TitanMethaneLakeFeature.placeBasin(titan, center), "Do not overwrite an existing basin");
        int count = 0;
        for (var pos : BlockPos.betweenClosed(center.offset(-3, 0, -3), center.offset(3, 0, 3))) {
            if (MethaneFluids.isDeposit(titan.getBlockState(pos))) count++;
        }
        helper.assertValueEqual(count, 21, "Finite source count");
        // Flat natural shelf: retain every original source and never create extra deposits.
        for(var p:BlockPos.betweenClosed(center.offset(-6,0,-6),center.offset(6,0,6))){
            if(Math.abs(p.getX()-center.getX())<=3&&Math.abs(p.getZ()-center.getZ())<=3)continue;
            titan.setBlockAndUpdate(p.below(),Blocks.BROWN_TERRACOTTA.defaultBlockState());
            titan.setBlockAndUpdate(p,Blocks.BROWN_TERRACOTTA.defaultBlockState());
            titan.setBlockAndUpdate(p.above(),Blocks.AIR.defaultBlockState());
        }
        var protectedBank=center.east(4);titan.setBlockAndUpdate(protectedBank,Blocks.BRICKS.defaultBlockState());
        helper.assertTrue(TitanMethaneLakeFeature.expandBasin(titan,center,42)>0,"Irregular flowing shore generated");
        int sources=0,flowing=0;
        for(var p:BlockPos.betweenClosed(center.offset(-6,0,-6),center.offset(6,0,6))){
            if(MethaneFluids.isDeposit(titan.getBlockState(p)))sources++;
            else if(titan.getBlockState(p).is(MethaneFluids.POOL.get()))flowing++;
        }
        helper.assertValueEqual(sources,21,"Expanded lake must retain finite source count");
        helper.assertTrue(flowing>0,"Shore is visual and non-extractable flowing methane");
        helper.assertTrue(titan.getBlockState(protectedBank).is(Blocks.BRICKS),"No construction is overwritten");
        helper.assertTrue(!MethaneFluids.STILL.get().getFluidType().canConvertToSource(
                MethaneFluids.STILL.get().defaultFluidState(), titan, center), "Flowing methane must never become a new source");

        int[] varied=new int[3];
        for(int kind=0;kind<3;kind++){
            var c=center.offset(32+kind*32,0,32);titan.getChunk(c);
            long seed=0;while(TitanMethaneLakeFeature.lakeClass(seed,c)!=kind)seed++;
            for(var p:BlockPos.betweenClosed(c.offset(-7,0,-7),c.offset(7,0,7))){
                titan.setBlockAndUpdate(p.below(),Blocks.BROWN_TERRACOTTA.defaultBlockState());
                titan.setBlockAndUpdate(p,Blocks.BROWN_TERRACOTTA.defaultBlockState());
                titan.setBlockAndUpdate(p.above(),Blocks.AIR.defaultBlockState());
            }
            var protectedCell=c.east(4);titan.setBlockAndUpdate(protectedCell,Blocks.BRICKS.defaultBlockState());
            helper.assertTrue(TitanMethaneLakeFeature.placeBasin(titan,c),"Base lake");
            varied[kind]=TitanMethaneLakeFeature.varyBasin(titan,c,seed);
            int actual=0;
            for(var p:BlockPos.betweenClosed(c.offset(-7,0,-7),c.offset(7,0,7)))
                if(MethaneFluids.isDeposit(titan.getBlockState(p)))actual++;
            helper.assertValueEqual(actual,varied[kind],"Finite actual source count");
            helper.assertTrue(titan.getBlockState(protectedCell).is(Blocks.BRICKS),"Varied basin preserves construction");
            helper.assertTrue(actual>=21 && actual<=130,"Bounded reserve");
        }
        helper.assertTrue(varied[0]<varied[1] && varied[1]<varied[2],"Small, elongated, and wide reserves differ");
        var methane = FluidResource.of(MethaneFluids.STILL.get());
        var fuel = FluidResource.of(PropellantFluids.ROCKET_FUEL.get());
        var crude = FluidResource.of(OilFluids.STILL.get());
        var earthPos = helper.absolutePos(new BlockPos(2, 2, 2));
        var earthPump = machine(overworld, earthPos, Machines.OIL_PUMP.get(), 480);
        overworld.setBlockAndUpdate(earthPos.below(), MethaneFluids.POOL.get().defaultBlockState());
        for (int i = 0; i < 80; i++) earthPump.tick();
        helper.assertValueEqual(earthPump.stored(), 480, "The Earth pump must not consume methane");
        helper.assertTrue(MethaneFluids.isDeposit(overworld.getBlockState(earthPos.below())), "Earth methane fixture stays intact");

        var pos = center.above();
        var pump = machine(titan, pos, Machines.OIL_PUMP.get(), 1_440);
        titan.setBlockAndUpdate(pos.east(1), FluidNetwork.PIPE.get().defaultBlockState()
                .setValue(FluidPipeBlock.FACING, Direction.EAST));
        titan.setBlockAndUpdate(pos.east(2), FluidNetwork.TANK.get().defaultBlockState());
        var tank = titan.getCapability(Capabilities.Fluid.BLOCK, pos.east(2), Direction.WEST);
        var smelter = machine(titan, pos.east(4), Machines.ALLOY_SMELTER.get(), 6_400);
        var outputPos = pos.east(6);
        titan.setBlockAndUpdate(outputPos, FluidNetwork.TANK.get().defaultBlockState());
        var fuelTank = titan.getCapability(Capabilities.Fluid.BLOCK, outputPos, Direction.WEST);
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(pump.fluidTanks().produce(methane, 8_000, tx), 8_000, "Fill output for backpressure");
            tx.commit();
        }
        pump.tick();
        helper.assertValueEqual(pump.stored(), 1_440, "A full output cannot burn FE");
        helper.assertValueEqual(sourceCount(titan, center), 21, "A full output cannot consume lake sources");
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(pump.fluidTanks().extract(methane, 8_000, tx), 8_000, "Free the test buffer");
            tx.commit();
        }
        if (realTitan) {
            for (int i = 0; i < 160; i++) pump.tick();
            helper.assertValueEqual(sourceCount(titan, center), 19, "Two sources consumed");
            helper.assertValueEqual(pump.stored(), 480, "Two pumping batches consume energy");
            helper.assertValueEqual(pump.titanEvidence(),1,"Actual extraction records evidence");
            helper.assertValueEqual(pump.fluidTanks().getAmountAsInt(MachineFluidTanks.OUTPUT), 2_000, "Two sources yield exactly two buckets");
        } else {
            try (Transaction tx = Transaction.openRoot()) {
                helper.assertValueEqual(pump.fluidTanks().produce(methane, 2_000, tx), 2_000, "Supply the standard runner with two test buckets");
                tx.commit();
            }
        }
        var pipePos = pos.east();
        for (int i = 0; i < 8; i++) FluidNetwork.PIPE.get().tick(titan.getBlockState(pipePos), titan, pipePos, titan.getRandom());
        helper.assertValueEqual(tank.getResource(0), methane, "Existing pipe carries methane into the tank");
        helper.assertValueEqual(tank.getAmountAsInt(0), 2_000, "Tank receives exactly two buckets");

        {
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, titan.registryAccess());
            var placedTank = (FluidTankEntity) titan.getBlockEntity(pos.east(2));
            placedTank.saveWithoutMetadata(output);
            var restored = new FluidTankEntity(pos.east(2), FluidNetwork.TANK.get().defaultBlockState());
            restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, titan.registryAccess(), output.buildResult()));
            helper.assertValueEqual(restored.contents().getResource(0), methane, "Stored methane survives save/reload");
            helper.assertValueEqual(restored.contents().getAmountAsInt(0), 2_000, "Saved methane volume");
        }

        helper.assertValueEqual(ResourceHandlerUtil.move(tank, smelter.fluidTanks(), methane::equals, 2_000, null),
                2_000, "Move fuel input out of the storage tank");
        var earthRefinery = machine(overworld, earthPos.east(), Machines.OIL_REFINERY.get(), 800);
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(earthRefinery.fluidTanks().insert(methane, 1_000, tx), 0, "Petroleum refinery must reject methane");
            helper.assertValueEqual(earthRefinery.fluidTanks().insert(crude, 1_000, tx), 1_000, "Petroleum refinery still accepts crude");
        }
        smelter.tick();
        helper.assertValueEqual(smelter.stored(), 6_400, "Methane alone must not consume FE");
        smelter.inventory().setItem(1, new ItemStack(Items.COPPER_INGOT));
        for (int i = 0; i < AlloyRecipe.WORK_TICKS; i++) smelter.tick();
        helper.assertValueEqual(ResourceHandlerUtil.move(smelter.fluidTanks(), fuelTank, fuel::equals, 2_000, null),
                1_000, "Two buckets and copper yield only one bucket of conventional fuel");
        helper.assertValueEqual(fuelTank.getResource(0), fuel, "Output is the existing propellant type");
        helper.assertValueEqual(smelter.fluidTanks().getAmountAsInt(MachineFluidTanks.INPUT), 0, "Methane was consumed");
        helper.assertTrue(smelter.inventory().isEmpty(), "Copper was consumed exactly once");
        helper.assertValueEqual(smelter.titanEvidence(),realTitan?2:0,"Evidence requires methane fuel production on Titan");
        helper.succeed();
    }

    private static BlockPos findNaturallyGeneratedLake(ServerLevel level) {
        for(var lake:TitanLakePlan.lakes(level.getSeed())){
            var center=lake.center();level.getChunk(center);
            int top=lake.level(level);
            var p=center.atY(top);
            if(MethaneFluids.isDeposit(level.getBlockState(p)))return p;
        }
        return null;
    }

    private static int sourceCount(ServerLevel level, BlockPos center) {
        int count = 0;
        for (var pos : BlockPos.betweenClosed(center.offset(-3, 0, -3), center.offset(3, 0, 3))) {
            if (MethaneFluids.isDeposit(level.getBlockState(pos))) count++;
        }
        return count;
    }

    private static MachineEntity machine(ServerLevel level, BlockPos pos, Block block, int fe) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var machine = (MachineEntity) level.getBlockEntity(pos);
        while (fe > 0) {
            try (Transaction tx = Transaction.openRoot()) {
                int accepted = machine.energy().insert(fe, tx);
                if (accepted <= 0) throw new IllegalStateException("Fixture energy insertion blocked");
                tx.commit();
                fe -= accepted;
            }
        }
        return machine;
    }
}
