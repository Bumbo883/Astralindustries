package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class IndustrialGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
                helper.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(
                        AstralIndustries.MOD_ID, "factory"), (Consumer<GameTestHelper>) IndustrialGameTest::factory));
    }

    private static void factory(GameTestHelper helper) {
        verifyLegacySave(helper);
        BlockPos source = new BlockPos(1, 2, 1);
        BlockPos cable = source.east();
        BlockPos press = cable.east();
        BlockPos battery = cable.south();
        BlockPos output = press.below();
        helper.setBlock(source, Machines.GENERATOR.get());
        helper.setBlock(cable, Machines.CABLE.get());
        helper.setBlock(battery, Machines.BATTERY.get());
        helper.setBlock(press, Machines.PRESS.get());
        helper.setBlock(source.above(), Blocks.HOPPER);
        helper.setBlock(press.above(), Blocks.HOPPER);
        helper.setBlock(output, Blocks.HOPPER);
        helper.getBlockEntity(source.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
        helper.getBlockEntity(press.above(), HopperBlockEntity.class).setItem(0, new ItemStack(AstralContent.AEROSPACE_STEEL.get()));
        var steel = new ItemStack(AstralContent.AEROSPACE_STEEL.get());
        var manualInput = CraftingInput.of(2, 1, List.of(steel, steel));
        var manualRecipe = helper.getLevel().recipeAccess()
                .getRecipeFor(RecipeType.CRAFTING, manualInput, helper.getLevel())
                .orElseThrow(() -> helper.assertionException("Manual aerospace plate recipe did not load"));
        helper.assertValueEqual(manualRecipe.value().assemble(manualInput).getCount(), 1,
                "Manual plate recipe must yield 1 plate from 2 steel (D2 approved)");
        helper.succeedWhen(() -> {
            helper.assertContainerContains(output, AstralContent.AEROSPACE_PLATE.get());
            var storage = helper.getBlockEntity(battery, MachineEntity.class);
            helper.assertTrue(storage.stored() > 0, "Battery did not receive energy through cable");
            helper.assertBlockProperty(source, MachineBlock.ACTIVE, true);
        });
    }

    private static void verifyLegacySave(GameTestHelper helper) {
        var lookup = helper.getLevel().registryAccess();
        var legacy = new CompoundTag();
        legacy.putInt("energy", 4321);
        legacy.putInt("input", 10);
        legacy.putInt("output", 4);
        legacy.putInt("progress", 31);
        var state = Machines.PRESS.get().defaultBlockState();
        var migrated = new MachineEntity(BlockPos.ZERO, state);
        migrated.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, legacy));

        var save = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        migrated.saveAdditional(save);
        var reloaded = new MachineEntity(BlockPos.ZERO, state);
        reloaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, lookup, save.buildResult()));
        helper.assertValueEqual(reloaded.stored(), 4321, "Saved energy");
        helper.assertValueEqual(reloaded.workRemaining(), 31, "Saved progress");
        helper.assertValueEqual(reloaded.inventory().getItem(0).getCount(), 10, "Saved input");
        helper.assertValueEqual(reloaded.inventory().getItem(1).getCount(), 4, "Saved output");
    }
}