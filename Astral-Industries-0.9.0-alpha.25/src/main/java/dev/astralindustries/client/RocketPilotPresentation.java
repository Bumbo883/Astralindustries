package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** A closed rocket cabin hides its mounted pilot in exterior views, not the player entity itself.
 * No gameplay invisibility/effects, teleporting, state tracking or changes to unrelated players.
 * Render state is checked afresh each frame, so dismount immediately restores normal rendering. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketPilotPresentation {
    private RocketPilotPresentation() {}
    @SubscribeEvent
    public static void hideMountedPilot(RenderPlayerEvent.Pre<?> event) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(event.getRenderState().id) instanceof Player pilot
                && pilot.getVehicle() instanceof BoardableRocketEntity rocket
                && rocket.getPassengers().contains(pilot)) {
            event.setCanceled(true);
        }
    }
}