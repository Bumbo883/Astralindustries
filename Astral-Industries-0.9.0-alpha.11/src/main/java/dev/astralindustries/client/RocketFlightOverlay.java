package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketFlightOverlay {
    private static final int TRANSITION_TICKS = 18;
    private static int stage;
    private static int transit;
    private static int descent;
    private static int veil;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.player == null) {
            stage = 0;
            transit = 0;
            descent = 0;
            veil = 0;
            return;
        }
        var rocket = client.player.getVehicle() instanceof BoardableRocketEntity flight ? flight : null;
        stage = rocket == null ? 0 : rocket.flightStage();
        transit = rocket == null ? 0 : rocket.transitSeconds();
        descent = rocket == null ? 0 : rocket.descentPercent();
        veil = Math.clamp(veil + (transit > 0 ? 1 : -1), 0, TRANSITION_TICKS);
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (stage == 0 && descent == 0 && veil == 0) return;
        GuiGraphicsExtractor gui = event.getGuiGraphics();
        int width = gui.guiWidth();
        int height = gui.guiHeight();
        if (veil > 0) gui.fill(0, 0, width, height, (veil * 255 / TRANSITION_TICKS << 24) | 0x081421);
        if (stage == 0 && descent == 0) return;

        int center = width / 2;
        int y = Math.max(8, height / 8);
        gui.fill(center - 66, y, center + 66, y + 23, 0xCC101B27);
        Component label = descent > 0
                ? Component.translatable(descent >= 72 ? "hud.astral_industries.rocket_braking" : "hud.astral_industries.rocket_descent")
                : stage < 0
                ? Component.translatable("hud.astral_industries.rocket_countdown", (-stage + 19) / 20)
                : transit > 0 ? Component.translatable("hud.astral_industries.rocket_transit", transit)
                : Component.translatable("hud.astral_industries.rocket_ascent");
        gui.centeredText(Minecraft.getInstance().font, label, center, y + 5, 0xFFF3E9CC);
        float progress = descent > 0 ? descent / 100.0F : stage < 0 ? 1.0F + (float) stage / BoardableRocketEntity.COUNTDOWN_TICKS
                : (float) stage / BoardableRocketEntity.ASCENT_TICKS;
        gui.fill(center - 58, y + 17, center + 58, y + 20, 0xFF405260);
        gui.fill(center - 58, y + 17, center - 58 + Math.round(116 * progress), y + 20, 0xFFF0AD48);
    }

    private RocketFlightOverlay() {}
}
