package dev.astralindustries.manual;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class FieldManualItem extends Item {
    public FieldManualItem(Properties properties) { super(properties); }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) dev.astralindustries.client.FieldManualScreen.open();
        return InteractionResult.SUCCESS;
    }
}
