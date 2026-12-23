package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class TitanClientQa {
    private static int elapsed, inTitan;
    private static boolean moved;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("astral.titanClientQa")) return;
        var mc = Minecraft.getInstance();
        if (++elapsed > 2400) { mc.stop(); return; }
        if (!mc.isGameLoadFinished() || mc.player == null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (!moved) {
            moved = true;
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var titan = server.getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
                if (player != null && titan != null) {
                    player.setGameMode(GameType.SPECTATOR);
                    player.teleportTo(titan, 200.5, 69, 95, Set.of(), 180, 42, true);
                }
            });
        }
        if (mc.level == null || !mc.level.dimension().identifier().equals(FlightSite.TITAN.dimension())) return;
        if (++inTitan == 150) {
            Screenshot.grab(mc.gameDirectory, "01-titan-natural-methane-basin.png", mc.getMainRenderTarget(), 1,
                    message -> org.slf4j.LoggerFactory.getLogger(TitanClientQa.class).info("Titan capture: {}", message.getString()));
        }
        if (inTitan == 200) mc.stop();
    }
}
