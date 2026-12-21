package dev.astralindustries.europa;

import dev.astralindustries.moon.MoonSurvival;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Manual O2 unit (0 FE): 1 Europa ice -> 1 NEW usable canister (no empty container). */
public final class ManualOxygenBlock extends Block {
    public ManualOxygenBlock(Properties properties) { super(properties); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!removeIce(player)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.manual_oxygen_need_ice"));
            return InteractionResult.FAIL;
        }
        ItemStack canister = new ItemStack(dev.astralindustries.registry.AstralContent.OXYGEN_CANISTER.get());
        if (!player.getInventory().add(canister)) player.drop(canister, false);
        player.sendOverlayMessage(Component.translatable("message.astral_industries.manual_oxygen_made"));
        return InteractionResult.SUCCESS;
    }

    private static boolean removeIce(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(dev.astralindustries.registry.Machines.EUROPA_ICE.get().asItem())) {
                s.shrink(1);
                player.getInventory().setChanged();
                return true;
            }
        }
        return false;
    }
}
