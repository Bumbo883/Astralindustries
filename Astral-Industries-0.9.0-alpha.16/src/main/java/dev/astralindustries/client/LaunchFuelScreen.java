package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.LaunchFuelMenu;
import dev.astralindustries.rocket.LaunchFuelModuleEntity;
import dev.astralindustries.rocket.RocketProfile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class LaunchFuelScreen extends AbstractContainerScreen<LaunchFuelMenu> {
    private Button standardTransfer;
    private Button cryogenicTransfer;

    public LaunchFuelScreen(LaunchFuelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 236, 152);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.LAUNCH_FUEL_MENU.get(), LaunchFuelScreen::new);
    }

    @Override protected void init() {
        super.init();
        standardTransfer = createTransfer(LaunchFuelMenu.TRANSFER_STANDARD, 9);
        cryogenicTransfer = createTransfer(LaunchFuelMenu.TRANSFER_CRYOGENIC, 122);
        updateButtons();
    }

    private Button createTransfer(int tank, int x) {
        return addRenderableWidget(Button.builder(text("transfer"), button -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, tank);
        }).bounds(leftPos + x, topPos + 91, 105, 18).build());
    }

    @Override protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        standardTransfer.active = menu.reserve(false) > 0 && menu.fuel(false) < menu.capacity(false);
        cryogenicTransfer.active = menu.reserve(true) > 0 && menu.fuel(true) < menu.capacity(true);
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int x, int y, float partialTick) {
        rect(g, 0, 0, 236, 152, 0xff597080);
        rect(g, 1, 1, 235, 151, 0xff142430);
        rect(g, 6, 25, 117, 89, 0xff223542);
        rect(g, 119, 25, 230, 89, 0xff223542);
        bar(g, 9, 55, menu.reserve(false), LaunchFuelModuleEntity.CAPACITY, 0xffe3a955);
        bar(g, 122, 55, menu.reserve(true), LaunchFuelModuleEntity.CAPACITY, 0xff50bfd8);
        bar(g, 9, 78, menu.fuel(false), menu.capacity(false), 0xffe3a955);
        bar(g, 122, 78, menu.fuel(true), menu.capacity(true), 0xff50bfd8);
        super.extractContents(g, x, y, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int white = 0xffe6f2fb;
        g.text(font, title, 9, 8, white, false);
        g.text(font, text("standard"), 9, 31, 0xffffc47a, false);
        g.text(font, text("cryogenic"), 122, 31, 0xff7bd7eb, false);
        channelText(g, 9, false, white);
        channelText(g, 122, true, white);

        var profile = menu.profile();
        Component status = profile == null ? text("no_rocket")
                : profile == RocketProfile.INTERSTELLAR_CARGO ? text("interstellar_cargo")
                : profile == RocketProfile.CARGO ? text("cargo")
                : text("rocket", profile.tier());
        g.text(font, status, 9, 115, white, false);
        var destination = menu.destination();
        if (destination != null) {
            int required = menu.roundTripFuel();
            int current = menu.fuel(menu.tripUsesCryogenics());
            g.text(font, text("trip", destination.label(), current, required), 9, 130,
                    current >= required ? 0xff7fe2c5 : 0xffffb766, false);
        } else if (profile != null && profile.canBoard()) {
            g.text(font, text("chart_hint"), 9, 130, 0xffa5b9c9, false);
        }
    }

    private void channelText(GuiGraphicsExtractor g, int x, boolean cold, int color) {
        g.text(font, text("reserve", menu.reserve(cold), LaunchFuelModuleEntity.CAPACITY), x, 44, color, false);
        Component tank = menu.capacity(cold) > 0 ? text("tank", menu.fuel(cold), menu.capacity(cold)) : text("no_tank");
        g.text(font, tank, x, 67, color, false);
    }

    private void bar(GuiGraphicsExtractor g, int x, int y, int units, int max, int color) {
        rect(g, x, y, x + 104, y + 4, 0xff101920);
        if (max > 0 && units > 0) rect(g, x, y, x + 104 * units / max, y + 4, color);
    }

    private void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        g.fill(leftPos + x1, topPos + y1, leftPos + x2, topPos + y2, color);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.launch_fuel." + key, args);
    }
}
