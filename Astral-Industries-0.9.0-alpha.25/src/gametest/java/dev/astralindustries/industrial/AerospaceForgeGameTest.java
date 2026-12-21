package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class AerospaceForgeGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(id("forging_steel"), (Consumer<GameTestHelper>) AerospaceForgeGameTest::forgingSteel));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
    }

    private static void forgingSteel(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Machines.AEROSPACE_FORGE.get());
        MachineEntity forge = helper.getBlockEntity(pos, MachineEntity.class);
        helper.assertValueEqual(forge.kind(), MachineEntity.Kind.AEROSPACE_FORGE, "The forge block must use its own kind");
        helper.assertFalse(helper.getBlockState(pos).getValue(MachineBlock.ACTIVE), "A new forge must use the idle model");
        var inventory = forge.inventory();
        inventory.setItem(0, new ItemStack(Items.IRON_INGOT));
        inventory.setItem(1, new ItemStack(Items.COAL));
        supply(helper, pos, 7_000);
        helper.runAfterDelay(20, () -> helper.assertTrue(
                helper.getBlockState(pos).getValue(MachineBlock.ACTIVE), "A working forge must use the lit model"));
        helper.runAfterDelay(ForgingRecipe.WORK_TICKS + 40, () -> {
            helper.assertTrue(inventory.getItem(2).is(AstralContent.AEROSPACE_STEEL.get()),
                    "The forge did not produce aerospace steel from iron and coal");
            helper.assertValueEqual(inventory.getItem(2).getCount(), 1, "Steel count per forging");
            helper.assertTrue(inventory.getItem(0).isEmpty() && inventory.getItem(1).isEmpty(),
                    "The forge did not consume both ingredients");
            helper.assertFalse(helper.getBlockState(pos).getValue(MachineBlock.ACTIVE),
                    "The forge must return to the idle model after consuming its inputs");
            helper.succeed();
        });
    }

    private static void supply(GameTestHelper helper, BlockPos pos, int amount) {
        var receiver = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(receiver != null, "The forge has no input energy capability");
        while (amount > 0) {
            try (Transaction transaction = Transaction.openRoot()) {
                int transferred = receiver.insert(amount, transaction);
                helper.assertTrue(transferred > 0, "The forge rejected the test energy");
                transaction.commit();
                amount -= transferred;
            }
        }
    }
}
