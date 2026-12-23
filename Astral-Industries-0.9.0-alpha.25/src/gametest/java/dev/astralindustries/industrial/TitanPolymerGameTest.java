package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.List;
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
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanPolymerGameTest {
    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "titan_polymer_line"),
                (Consumer<GameTestHelper>) TitanPolymerGameTest::test));
    }

    private static void test(GameTestHelper helper) {
        var level = helper.getLevel();
        var titan = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
        var methane = FluidResource.of(MethaneFluids.STILL.get());
        var polymer = new ItemStack(AstralContent.TITAN_POLYMER.get(), 2);
        if (titan != null) {
            Camp camp = findCamp(titan);
            helper.assertTrue(camp != null, "A lake-side field station must generate naturally");
            polymer = runFieldStation(helper, titan, camp, methane);
        }
        var iron = new ItemStack(Items.IRON_INGOT);
        var glass = new ItemStack(Items.GLASS);
        var ingredient = polymer.copyWithCount(1);
        var recipeInput = CraftingInput.of(3, 3, List.of(iron, ingredient, iron, glass, ItemStack.EMPTY, glass, iron, ingredient, iron));
        var craft = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, recipeInput, level);
        helper.assertTrue(craft.isPresent(), "Reinforced tank matches the crafting grid");
        var result = craft.orElseThrow().value().assemble(recipeInput);
        helper.assertTrue(result.is(FluidNetwork.REINFORCED_TANK.get().asItem()) && result.getCount() == 1,
                "The recipe yields one reinforced tank");
        var oldInput = CraftingInput.of(3, 3, List.of(iron, iron, iron, glass, ItemStack.EMPTY, glass, iron, iron, iron));
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, oldInput, level).orElseThrow()
                .value().assemble(oldInput).is(FluidNetwork.TANK.get().asItem()), "The original recipe remains unchanged");
        var pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, FluidNetwork.REINFORCED_TANK.get());
        helper.setBlock(pos.east(), FluidNetwork.TANK.get());
        var newTank = helper.getBlockEntity(pos, FluidTankEntity.class);
        var oldTank = helper.getBlockEntity(pos.east(), FluidTankEntity.class);
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(newTank.contents().insert(methane, 33_000, tx), 32_000, "Reinforced capacity");
            helper.assertValueEqual(oldTank.contents().insert(methane, 33_000, tx), 16_000, "Old tank capacity");
            helper.assertValueEqual(newTank.contents().insert(FluidResource.of(OilFluids.STILL.get()), 1_000, tx), 0,
                    "No mixing fluids");
            tx.commit();
        }
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        newTank.saveAdditional(saved);
        var restored = new FluidTankEntity(newTank.getBlockPos(), newTank.getBlockState());
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertValueEqual(restored.contents().getAmountAsInt(0), 32_000, "Reinforced volume persists");
        helper.assertValueEqual(restored.contents().getResource(0), methane, "Reinforced fluid identity persists");
        helper.succeed();
    }

    private static ItemStack runFieldStation(GameTestHelper h, ServerLevel level, Camp camp, FluidResource methane) {
        var pumpPos = camp.lake().above();
        level.setBlockAndUpdate(pumpPos, Machines.OIL_PUMP.get().defaultBlockState());
        var pump = (MachineEntity) level.getBlockEntity(pumpPos);
        var refinery = (MachineEntity) level.getBlockEntity(camp.refinery());
        h.assertTrue(refinery != null && refinery.stored() == 0, "Generated refinery is installed but not powered");
        addEnergy(pump, 3_840);
        addEnergy(refinery, 1_600);
        for (int i = 0; i < 8 * 80; i++) pump.tick();
        h.assertValueEqual(pump.fluidTanks().getAmountAsInt(MachineFluidTanks.OUTPUT), 8_000, "Eight pumped sources");
        int left = 0;
        for (BlockPos pos : BlockPos.betweenClosed(camp.lake().offset(-2, 0, -2), camp.lake().offset(2, 0, 2))) {
            if (MethaneFluids.isDeposit(level.getBlockState(pos))) left++;
        }
        h.assertValueEqual(left, 13, "Eight actual blocks depleted from the natural basin");
        h.assertValueEqual(ResourceHandlerUtil.move(pump.fluidTanks(), refinery.fluidTanks(), methane::equals, 3_000, null),
                3_000, "Pipe-compatible input");
        refinery.tick();
        h.assertValueEqual(refinery.stored(), 1_600, "No energy use with an insufficient batch");
        h.assertValueEqual(ResourceHandlerUtil.move(pump.fluidTanks(), refinery.fluidTanks(), methane::equals, 5_000, null),
                5_000, "Complete two refinery batches");
        refinery.inventory().setItem(1, new ItemStack(Items.STICK));
        refinery.tick();
        h.assertValueEqual(refinery.fluidTanks().getAmountAsInt(MachineFluidTanks.INPUT), 8_000, "Blocked output conserves methane");
        h.assertValueEqual(refinery.stored(), 1_600, "Blocked output conserves energy");
        refinery.inventory().setItem(1, ItemStack.EMPTY);
        for (int i = 0; i < 200; i++) refinery.tick();
        h.assertValueEqual(refinery.stored(), 0, "Both completed batches debit power");
        h.assertValueEqual(refinery.fluidTanks().getAmountAsInt(MachineFluidTanks.INPUT), 0, "Both batches consume methane");
        var polymer = refinery.inventory().removeItem(1, 2);
        h.assertTrue(polymer.is(AstralContent.TITAN_POLYMER.get()) && polymer.getCount() == 2, "Exactly two polymers");
        org.slf4j.LoggerFactory.getLogger(TitanPolymerGameTest.class)
                .info("Titan polymer field test: seed={}, lake={}, refinery={}, result=2 polymer", level.getSeed(), camp.lake(), camp.refinery());
        return polymer;
    }

    private static void addEnergy(MachineEntity machine, int amount) {
        while (amount > 0) {
            try (Transaction tx = Transaction.openRoot()) {
                int accepted = machine.energy().insert(amount, tx);
                if (accepted <= 0) throw new IllegalStateException("Test cannot charge fixture machine");
                amount -= accepted;
                tx.commit();
            }
        }
    }

    private static Camp findCamp(ServerLevel level) {
        for (int cz = 4; cz < 20; cz++) {
            for (int cx = 4; cx < 20; cx++) {
                if (!TitanMethaneLakeFeature.isCandidate(level.getSeed(), cx, cz)) continue;
                level.getChunk(cx, cz);
                int x = (cx << 4) + 8, z = (cz << 4) + 8;
                var p = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (!MethaneFluids.isDeposit(level.getBlockState(p))) continue;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    var refinery = p.relative(direction, 5).above();
                    if (level.getBlockState(refinery).is(Machines.OIL_REFINERY.get())) return new Camp(p, refinery);
                }
            }
        }
        return null;
    }

    private record Camp(BlockPos lake, BlockPos refinery) {}
}
