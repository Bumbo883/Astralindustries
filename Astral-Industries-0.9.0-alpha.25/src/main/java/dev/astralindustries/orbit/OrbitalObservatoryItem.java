package dev.astralindustries.orbit;

import dev.astralindustries.rocket.FlightSite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;

/** A05 inc. 4: orbital observatory can only be placed at stations/orbits. */
public final class OrbitalObservatoryItem extends BlockItem {
    public OrbitalObservatoryItem(net.minecraft.world.level.block.Block block, Properties properties) {
        super(block, properties);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        var site = FlightSite.at(context.getLevel());
        if (site == null || !site.isStation()) {
            if (player != null && !context.getLevel().isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.observatory_orbit_only"));
            }
            return InteractionResult.FAIL;
        }
        return super.useOn(context);
    }
}
