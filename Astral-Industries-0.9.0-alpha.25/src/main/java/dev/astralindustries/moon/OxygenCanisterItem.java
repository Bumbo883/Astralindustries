package dev.astralindustries.moon;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class OxygenCanisterItem extends Item {
    public OxygenCanisterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack canister = player.getItemInHand(hand);
        if (!MoonSurvival.requiresOxygen(level)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.astral_industries.oxygen_canister_moon_only"));
            return InteractionResult.FAIL;
        }
        // Let the authoritative server decide: the reserve attachment is not client-predicted.
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!canister.is(dev.astralindustries.registry.AstralContent.OXYGEN_CANISTER.get()))return InteractionResult.FAIL;
        if (MoonSurvival.oxygen(player) >= MoonSurvival.oxygenCapacity(player)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.astral_industries.oxygen_full"));
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            MoonSurvival.refill(player, MoonSurvival.CANISTER_OXYGEN_TICKS);
            if (!player.getAbilities().instabuild) canister.shrink(1);
            player.getInventory().setChanged();
            player.sendOverlayMessage(Component.translatable("message.astral_industries.oxygen_refilled",
                    MoonSurvival.oxygen(player) / 20));
        }
        return InteractionResult.SUCCESS;
    }
}

