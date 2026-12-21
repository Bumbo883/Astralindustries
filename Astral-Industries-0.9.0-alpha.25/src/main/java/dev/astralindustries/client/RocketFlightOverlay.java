package dev.astralindustries.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketFlightOverlay {
    private static final int TRANSITION_TICKS = 18;
    private static final int ARRIVAL_GRACE_TICKS = 60;
    private static final KeyMapping SKIP_SCENE = new KeyMapping("key.astral_industries.skip_transit_scene",
            InputConstants.KEY_K, KeyMapping.Category.MISC);
    private static int stage;
    private static int transit;
    private static int descent;
    private static int veil;
    private static RocketTransitScene scene;
    private static boolean sceneSkipped;
    private static int transferGrace;
    private static int moduleShot;

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SKIP_SCENE);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean skip = false;
        while (SKIP_SCENE.consumeClick()) skip = true;
        if (client.getConnection() == null) {
            stage = 0;
            transit = 0;
            descent = 0;
            veil = 0;
            clearScene();
            return;
        }
        if (client.isPaused()) return;
        var rocket = client.player != null && client.player.getVehicle() instanceof BoardableRocketEntity flight ? flight : null;
        stage = rocket == null ? 0 : rocket.flightStage();
        transit = rocket == null ? 0 : rocket.transitSeconds();
        descent = rocket == null ? 0 : rocket.descentPercent();
        veil = Math.clamp(veil + (transit > 0 ? 1 : -1), 0, TRANSITION_TICKS);
        if (transit > 0 && rocket != null) {
            if (scene == null || !scene.follows(rocket)) {
                clearScene();
                scene = RocketTransitScene.start(rocket);
            }
            transferGrace = ARRIVAL_GRACE_TICKS;
            if (scene != null) scene.tick(transit);
        } else if (scene != null && !sceneSkipped && rocket != null && scene.hasArrivedInModule(rocket)) {
            // The dimension loading screen can cover the HUD while the arrival vehicle starts descending.
            if (client.screen == null && ++moduleShot > RocketTransitScene.MODULE_SHOT_TICKS) clearScene();
        } else if (descent > 0 || moduleShot > 0 || transferGrace > 0 && --transferGrace == 0) {
            clearScene();
        }
        if (skip && client.screen == null && scene != null) {
            if (moduleShot > 0) clearScene();
            else sceneSkipped = true;
        }
    }

    private static void clearScene() {
        scene = null;
        sceneSkipped = false;
        transferGrace = 0;
        moduleShot = 0;
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (stage == 0 && descent == 0 && veil == 0) return;
        GuiGraphicsExtractor gui = event.getGuiGraphics();
        var client = Minecraft.getInstance();
        int width = gui.guiWidth();
        int height = gui.guiHeight();
        float partialTick = client.isPaused() ? 0.0F : client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean showScene = client.screen == null && scene != null && !sceneSkipped && (transit > 0 || moduleShot > 0);
        if (showScene) {
            scene.draw(gui, partialTick, moduleShot);
            gui.nextStratum();
            gui.centeredText(client.font, scene.routeLabel(), width / 2, height - height / 9 - 12, 0xffe5edf1);
            gui.centeredText(client.font, Component.translatable("hud.astral_industries.rocket_skip_scene",
                    SKIP_SCENE.getTranslatedKeyMessage()), width / 2, height - height / 9 + 2, 0xff9fb9cb);
        } else if (veil > 0) {
            gui.fill(0, 0, width, height, (veil * 255 / TRANSITION_TICKS << 24) | 0x081421);
        }
        if (stage == 0 && descent == 0) return;

        int center = width / 2;
        int y = Math.max(8, height / 8);
        Component label = showScene && moduleShot > 0
                ? Component.translatable("hud.astral_industries.rocket_module_separation")
                : descent > 0
                ? Component.translatable(descent >= 72 ? "hud.astral_industries.rocket_braking" : "hud.astral_industries.rocket_descent")
                : stage < 0
                ? Component.translatable("hud.astral_industries.rocket_countdown", (-stage + 19) / 20)
                : transit > 0 ? Component.translatable("hud.astral_industries.rocket_transit", transit)
                : Component.translatable("hud.astral_industries.rocket_ascent");
        var font = client.font;
        int half = Math.min((width - 4) / 2, Math.max(66, (font.width(label) + 19) / 2));
        int left = center - half;
        int right = center + half;
        int accent = descent >= 72 || stage < 0 && descent == 0 ? 0xffffc06b : 0xff71d8d5;
        gui.fill(left, y, right, y + 24, 0xee172328);
        gui.fill(left, y, right, y + 1, 0xff536469);
        gui.fill(left, y + 1, left + 2, y + 14, accent);
        gui.centeredText(font, label, center, y + 5, 0xffedf3ed);
        float progress = descent > 0 ? descent / 100.0F : stage < 0 ? 1.0F + (float) stage / BoardableRocketEntity.COUNTDOWN_TICKS
                : transit > 0 && scene != null ? scene.progress(partialTick)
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
