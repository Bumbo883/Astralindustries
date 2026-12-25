package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.InterferometerMenu;
import dev.astralindustries.registry.Machines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class InterferometerScreen extends AbstractContainerScreen<InterferometerMenu> {
    private static final Identifier HORIZON = Identifier.fromNamespaceAndPath(
            AstralIndustries.MOD_ID, "textures/gui/horizon.png");
    private static final int FRAME = 0xff524563;
    private static final int INK = 0xff131019;
    private static final int PANEL = 0xff241c30;
    private static final int TEXT = 0xfff2e9f7;
    private static final int MUTED = 0xffbdb1ca;
    private static final int CYAN = 0xff6ce6e5;
    private static final int AMBER = 0xffffbb6f;
    private static final int ORBIT_BUTTON_X = 10;
    private static final int ORBIT_BUTTON_STEP = 60;
    private static final int ORBIT_BUTTON_WIDTH = 56;
    private final Button[] orbits = new Button[BlackHoleArray.ORBITS];
    private Button commission;
    private int selectedOrbit;

    public InterferometerScreen(InterferometerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 316, 240);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.HORIZON_INTERFEROMETER_MENU.get(), InterferometerScreen::new);
    }

    @Override protected void init() {
        super.init();
        commission = addRenderableWidget(new ConsoleButton(leftPos + 169, topPos + 174, 137, 20,
                text("black_hole_commission"), button -> {
                    if (minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, InterferometerMenu.COMMISSION + selectedOrbit);
                    }
                }, AMBER));
        for (int i = 0; i < orbits.length; i++) {
            int orbit = i;
            orbits[i] = addRenderableWidget(new ConsoleButton(leftPos + ORBIT_BUTTON_X + ORBIT_BUTTON_STEP * i,
                    topPos + 200, ORBIT_BUTTON_WIDTH, 18, text("horizon_orbit", i + 1), button -> {
                        selectedOrbit = orbit;
                        updateButtons();
                    }, CYAN));
        }
        updateButtons();
    }

    @Override protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        commission.visible = !menu.orbitCommissioned(selectedOrbit);
        commission.active = commission.visible && menu.stabilizers(selectedOrbit) >= BlackHoleArray.requiredPairs(selectedOrbit);
        for (int i = 0; i < orbits.length; i++) {
            orbits[i].active = i != selectedOrbit;
        }
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        rect(g, 0, 0, imageWidth, imageHeight, FRAME);
        rect(g, 1, 1, imageWidth - 1, imageHeight - 1, INK);
        rect(g, 8, 7, 308, 26, PANEL);
        rect(g, 11, 11, 13, 22, CYAN);
        rect(g, 8, 45, 162, 169, FRAME);
        rect(g, 9, 46, 161, 168, PANEL);
        rect(g, 169, 45, 308, 169, FRAME);
        // Crop the existing horizon artwork to the accretion disk, without the decorative orbit markers.
        g.blit(RenderPipelines.GUI_TEXTURED, HORIZON, leftPos + 170, topPos + 46, 567, 268,
                137, 122, 437, 389, 1264, 960);
        for (int i = 0; i < orbits.length; i++) {
            int x = ORBIT_BUTTON_X + ORBIT_BUTTON_STEP * i;
            int pairs = Math.min(menu.collectors(i), menu.stabilizers(i));
            rect(g, x, 219, x + ORBIT_BUTTON_WIDTH, 221, FRAME);
            if (pairs > 0) {
                int progress = ORBIT_BUTTON_WIDTH * pairs / BlackHoleArray.PAIRS_PER_ORBIT;
                rect(g, x, 219, x + progress, 221, menu.orbitCommissioned(i) ? CYAN : AMBER);
            }
        }
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 18, 12, TEXT, false);
        g.text(font, text("horizon_installed_pairs", menu.installedPairs(), BlackHoleArray.MAX_PAIRS), 12, 32, TEXT, false);
        g.text(font, text("horizon_active_pairs", menu.activePairs()), 172, 32, CYAN, false);

        int orbit = selectedOrbit;
        g.text(font, text("horizon_orbit", orbit + 1), 15, 54, CYAN, false);
        g.text(font, text("horizon_collectors"), 15, 73, MUTED, false);
        g.text(font, menu.collectors(orbit) + " / " + BlackHoleArray.PAIRS_PER_ORBIT, 15, 85, TEXT, false);
        g.text(font, text("horizon_stabilizers"), 15, 103, MUTED, false);
        g.text(font, menu.stabilizers(orbit) + " / " + BlackHoleArray.PAIRS_PER_ORBIT, 15, 115, TEXT, false);
        g.text(font, text("horizon_pending_count", menu.pendingCount(orbit)), 15, 135, MUTED, false);
        var pending = menu.pending(orbit);
        if (pending != null) {
            g.text(font, text("black_hole_" + pending.getSerializedName() + "_pending",
                    menu.remainingSeconds(orbit)), 15, 149, AMBER, false);
        }

        boolean ready = menu.stabilizers(orbit) >= BlackHoleArray.requiredPairs(orbit);
        String status = menu.orbitCommissioned(orbit) ? "black_hole_commissioned"
                : ready ? "black_hole_ready" : "black_hole_incomplete";
        g.text(font, text("horizon_remaining_parts", menu.remainingCollectors(), menu.remainingStabilizers(),
                menu.remainingFuel()), 12, 164, menu.awaitingCollectors() ? AMBER : TEXT, false);
        g.text(font, text(status, BlackHoleArray.requiredPairs(orbit)), 12, 181, ready ? CYAN : AMBER, false);
        g.text(font, text("horizon_work_rate", menu.workRate()), 172, 153, CYAN, false);
        g.text(font, text("horizon_cargo_hint"), 12, 227, MUTED, false);
    }

    private void rect(GuiGraphicsExtractor g, int x, int y, int right, int bottom, int color) {
        g.fill(leftPos + x, topPos + y, leftPos + right, topPos + bottom, color);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries." + key, args);
    }
}
