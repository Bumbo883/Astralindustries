package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.CargoLaunchMenu;
import java.util.Locale;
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
public final class CargoLaunchScreen extends AbstractContainerScreen<CargoLaunchMenu> {
    private Button launch;
    private Button abort;
    private Button target;

    public CargoLaunchScreen(CargoLaunchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 191);
        inventoryLabelY = 98;
    }

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.CARGO_LAUNCH_MENU.get(), CargoLaunchScreen::new);
    }

    @Override protected void init() {
        super.init();
        launch = button("launch", CargoLaunchMenu.LAUNCH, 8, 85);
        abort = button("abort", CargoLaunchMenu.ABORT, 99, 69);
        target = addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CargoLaunchMenu.SELECT_TARGET);
        }).bounds(leftPos + 148, topPos + 23, 20, 17).tooltip(net.minecraft.client.gui.components.Tooltip.create(label("target_next"))).build());
        updateButtons();
    }

    private Button button(String key, int id, int x, int width) {
        return addRenderableWidget(Button.builder(label(key), button -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + 73, width, 19).build());
    }

    @Override protected void containerTick() {
        super.containerTick();
        updateButtons();
    }


    private void updateButtons() {
        launch.active = menu.status() == Status.READY;
        abort.active = menu.status() == Status.COUNTDOWN;
        target.visible = menu.target() != null || menu.sector() > 0;
        target.active = switch (menu.status()) {
            case COUNTDOWN, ASCENT, RETURNING, NO_ROCKET -> false;
            default -> true;
        };
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff13232e);
        g.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xff213341);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xff4e6576);
            g.fill(x, y, x + 16, y + 16, 0xff101b24);
        }
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 8, 7, 0xffededf1, false);
        g.text(font, label("payload"), 11, 26, 0xffa7c3cf, false);
        var route = menu.sector() > 0 ? label(menu.route() == Route.BLACK_HOLE ? "black_hole_sector" : "dyson_sector", menu.sector())
                : menu.target() != null ? label(switch (menu.route()) {
            case MOON_ORBIT -> "target_orbit";
            case PLANETARY_STATION -> "target_station";
            default -> "target_surface";
        }, menu.target().label())
                : menu.route() == null ? label("route_empty")
                : label("route_" + menu.route().name().toLowerCase(Locale.ROOT));
        g.text(font, route, 48, 27, 0xff76dcdd, false);
        g.text(font, label(menu.cryogenic() ? "cryo_fuel" : "fuel", menu.fuel(), menu.cost()), 48, 40, 0xffd9e5ec, false);
        var status = label("status_" + menu.status().name().toLowerCase(Locale.ROOT), menu.seconds());
        g.text(font, status, 8, 60, 0xffffc67d, false);
        g.text(font, playerInventoryTitle, 8, inventoryLabelY, 0xffd9e5ec, false);
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("screen.astral_industries.cargo_" + key, args);
    }
}
