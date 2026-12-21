package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.StationRefuelerMenu;
import dev.astralindustries.registry.Machines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class StationRefuelerScreen extends LaunchConsoleScreen<StationRefuelerMenu> {
    private Button transfer;
    private Button receive;

    public StationRefuelerScreen(StationRefuelerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 224, "station_refueler");
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.STATION_REFUELER_MENU.get(), StationRefuelerScreen::new);
    }

    @Override protected void init() {
        super.init();
        transfer = addRenderableWidget(new ConsoleButton(leftPos + 185, topPos + 59, 56, 16,
                Component.translatable("screen.astral_industries.launch_fuel.transfer"),
                button -> buttonAction(StationRefuelerMenu.TRANSFER), CYAN));
        receive = addRenderableWidget(new ConsoleButton(leftPos + 196, topPos + 113, 82, 15,
                text("receive"), button -> buttonAction(StationRefuelerMenu.RECEIVE), CYAN));
        updateButtons();
    }

    @Override protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        transfer.active = menu.canTransfer();
        receive.visible = menu.deliverySeconds() != StationRefuelerMenu.NO_RECEIVER;
        receive.active = menu.deliverySeconds() == 0;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 56, 7, WHITE, false);
        channel(g, false, 38, CYAN);
        channel(g, true, 76, AMBER);
        g.fill(235, 26, 278, 37, 0xffdfd5c1);
        g.fill(228, 74, 280, 85, 0xffdfd5c1);
        g.centeredText(font, text("rocket"), 256, 28, INK);
        g.centeredText(font, text("fuel"), 256, 76, INK);
        int seconds = menu.deliverySeconds();
        if (seconds != StationRefuelerMenu.NO_RECEIVER) {
            Component status = switch (seconds) {
                case StationRefuelerMenu.NO_DELIVERY -> text("no_delivery");
                case 0 -> text("delivery_ready");
                default -> text("delivery_in_transit", seconds);
            };
            g.centeredText(font, status, 138, 117, CYAN);
        }
        inventoryLabel(g);
    }

    private void channel(GuiGraphicsExtractor g, boolean cold, int y, int color) {
        var prefix = "screen.astral_industries.launch_fuel.";
        g.text(font, Component.translatable(prefix + (cold ? "cryogenic" : "standard")), 43, y, color, false);
        int max = menu.capacity(cold);
        int current = menu.fuel(cold);
        gauge(g, 33, y + 11, 85, 9, current, max, color);
        g.centeredText(font, max > 0 ? Component.translatable(prefix + "tank", current, max)
                : Component.translatable(prefix + "no_tank"), 150, y + 8, WHITE);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.station_refueler." + key, args);
    }
}
