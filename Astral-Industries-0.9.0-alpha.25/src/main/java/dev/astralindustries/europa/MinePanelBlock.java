package dev.astralindustries.europa;

import dev.astralindustries.orbit.OrbitalProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Ice Mine panel: 0 FE objective + confirmed-structure bearing (only generated markers). */
public final class MinePanelBlock extends Block implements EntityBlock {
    public MinePanelBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MinePanelEntity(pos, state); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        boolean first = OrbitalProgress.completeEuropa(server, OrbitalProgress.EuropaObjective.MINE.ordinal());
        if (first) {
            server.sendSystemMessage(Component.translatable("message.astral_industries.europa_objective_done",
                    Component.translatable("screen.astral_industries.europa_objective_mine")));
        }
        server.sendSystemMessage(EuropaStructureSites.describe((ServerLevel) server.level(), pos));
        return InteractionResult.SUCCESS;
    }
}
