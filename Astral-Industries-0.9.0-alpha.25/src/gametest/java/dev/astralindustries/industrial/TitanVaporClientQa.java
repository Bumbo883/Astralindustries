package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CelestialCatalog;
import dev.astralindustries.rocket.FlightSite;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class TitanVaporClientQa {
    private static int elapsed, frame;
    private static boolean opened, moved;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("astral.qa.titanVaporCapture")) return;
        var mc = Minecraft.getInstance();
        if (++elapsed > 2400) { mc.stop(); return; }
        if (!opened && mc.screen instanceof BackupConfirmScreen) {
            for (var child : mc.screen.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents text
                        && text.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    opened = true;
                    button.onPress(new KeyEvent(257, 0, 0));
                    break;
                }
            }
        }
        if (!mc.isGameLoadFinished() || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (!moved) {
            moved = true;
            mc.options.hideGui = true;
            System.setProperty("astral.qa.noTitanVapor", "true");
            aim(mc, 180, 19);
        }
        if (mc.level == null || !mc.level.dimension().identifier().equals(FlightSite.TITAN.dimension())) return;
        frame++;
        if (frame == 100) capture(mc, "01-titan-shore-before.png");
        if (frame == 106) System.clearProperty("astral.qa.noTitanVapor");
        if (frame == 143) capture(mc, "02-titan-shore-with-vapor.png");
        if (frame == 161) {
            var dir = CelestialCatalog.DEFAULT.skyDirection("titan", "saturn", mc.level.getGameTime(), mc.level.getOverworldClockTime());
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            float pitch = (float) -Math.toDegrees(Math.asin(dir.y)) - 8;
            org.slf4j.LoggerFactory.getLogger(TitanVaporClientQa.class).info("Saturn camera: yaw={}, pitch={}, dir={}", yaw, pitch, dir);
            aim(mc, yaw, pitch);
        }
        if (frame == 205) capture(mc, "03-titan-sky-with-vapor.png");
        if (frame == 210) System.setProperty("astral.qa.noTitanVapor", "true");
        if (frame == 245) capture(mc, "04-titan-sky-before.png");
        if (frame == 275) mc.stop();
    }

    private static void aim(Minecraft mc, float yaw, float pitch) {
        var uuid = mc.player.getUUID();
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(uuid);
            var titan = server.getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
            if (player != null && titan != null) {
                player.setGameMode(GameType.SPECTATOR);
                player.teleportTo(titan, 200.5, 64.2, 94.2, Set.of(), yaw, pitch, true);
            }
        });
    }

    private static void capture(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> org.slf4j.LoggerFactory.getLogger(TitanVaporClientQa.class).info("Titan vapor capture: {}", message.getString()));
    }
}
