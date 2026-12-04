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
        Component label = descent > 0
                ? Component.translatable(descent >= 72 ? "hud.astral_industries.rocket_braking" : "hud.astral_industries.rocket_descent")
                : stage < 0
                ? Component.translatable("hud.astral_industries.rocket_countdown", (-stage + 19) / 20)
                : transit > 0 ? Component.translatable("hud.astral_industries.rocket_transit", transit)
                : Component.translatable("hud.astral_industries.rocket_ascent");
        var font = Minecraft.getInstance().font;
        int half = Math.min((width - 4) / 2, Math.max(66, (font.width(label) + 19) / 2));
        int left = center - half;
        int right = center + half;
        int accent = descent >= 72 || stage < 0 && descent == 0 ? 0xffffc06b : 0xff71d8d5;
        gui.fill(left, y, right, y + 24, 0xee172328);
        gui.fill(left, y, right, y + 1, 0xff536469);
        gui.fill(left, y + 1, left + 2, y + 14, accent);
        gui.centeredText(font, label, center, y + 5, 0xffedf3ed);
        float progress = descent > 0 ? descent / 100.0F : stage < 0 ? 1.0F + (float) stage / BoardableRocketEntity.COUNTDOWN_TICKS
                : (float) stage / BoardableRocketEntity.ASCENT_TICKS;
        int barLeft = left + 8;
        int barRight = right - 8;
        int barWidth = barRight - barLeft;
        int filled = Math.round(barWidth * Math.clamp(progress, 0.0F, 1.0F));
        for (int segment = 0; segment < 10; segment++) {
            int start = barLeft + segment * barWidth / 10;
            int end = barLeft + (segment + 1) * barWidth / 10 - 1;
            gui.fill(start, y + 17, end, y + 21, 0xff435559);
            int progressEnd = Math.min(barLeft + filled, end);
            if (progressEnd > start) gui.fill(start, y + 17, progressEnd, y + 21, accent);
        }
    }

    private RocketFlightOverlay() {}
}
