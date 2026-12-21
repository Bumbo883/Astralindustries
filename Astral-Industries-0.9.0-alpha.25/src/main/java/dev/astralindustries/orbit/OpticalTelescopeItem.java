package dev.astralindustries.orbit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;

/** A05 inc. 1 (AS-08): hand-held optical telescope opening the observation interface. */
public final class OpticalTelescopeItem extends Item {
    public OpticalTelescopeItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new CelestialDiscoveryMenu(id, inventory),
                    Component.translatable("screen.astral_industries.celestial_discovery")));
        }
        return InteractionResult.SUCCESS;
    }
}
