package dev.astralindustries.rocket;

import dev.astralindustries.registry.AstralContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class RocketAssemblyBlock extends Block {
    public static final IntegerProperty BENCH_LEVEL = IntegerProperty.create("bench_level", 1, 3);

    public RocketAssemblyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BENCH_LEVEL, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BENCH_LEVEL);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        int target = stack.is(AstralContent.ASSEMBLY_UPGRADE_II.get()) ? 2
                : stack.is(AstralContent.ASSEMBLY_UPGRADE_III.get()) ? 3 : 0;
        if (target == 0) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (target != state.getValue(BENCH_LEVEL) + 1) {
            player.sendSystemMessage(Component.translatable("message.astral_industries.assembly_upgrade_order", target - 1));
            return InteractionResult.FAIL;
        }
        if (!level.setBlockAndUpdate(pos, state.setValue(BENCH_LEVEL, target))) return InteractionResult.FAIL;
        stack.consume(1, player);
        player.getInventory().setChanged();
        player.sendSystemMessage(Component.translatable("message.astral_industries.assembly_upgraded", target));
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            var access = ContainerLevelAccess.create(level, pos);
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new RocketAssemblyMenu(id, inventory, access), getName()));
        }
        return InteractionResult.SUCCESS;
    }
}
