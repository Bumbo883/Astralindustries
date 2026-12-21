package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.CargoLaunchMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class CargoLaunchScreen extends LaunchConsoleScreen<CargoLaunchMenu> {
    private Button launch;
    private Button abort;
    private Button target;
    private Button auto;
    private Button loadStock;
    private Button unloadStock;

    public CargoLaunchScreen(CargoLaunchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 224, "cargo_control");
    }

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.CARGO_LAUNCH_MENU.get(), CargoLaunchScreen::new);
    }

    @Override protected void init() {
        super.init();
        launch = button("launch", CargoLaunchMenu.LAUNCH, 215, 63);
        abort = button("abort", CargoLaunchMenu.ABORT, 131, 66);
        target = addRenderableWidget(new ConsoleButton(leftPos + 176, topPos + 35, 19, 14,
                Component.literal("›"), button -> buttonAction(CargoLaunchMenu.SELECT_TARGET), CYAN));
        target.setTooltip(Tooltip.create(label("target_next")));
        auto = addRenderableWidget(new ConsoleButton(leftPos + 11, topPos + 82, 116, 14,
                label("auto_route_off"), button -> buttonAction(CargoLaunchMenu.AUTO_ROUTE), CYAN));
        auto.setTooltip(Tooltip.create(label("auto_route_tip")));
        loadStock = addRenderableWidget(new ConsoleButton(leftPos + 11, topPos + 122, 50, 14,
                label("stock_load"), button -> buttonAction(CargoLaunchMenu.LOAD_STOCK), CYAN));
        loadStock.setTooltip(Tooltip.create(label("stock_load_tip")));
        unloadStock = addRenderableWidget(new ConsoleButton(leftPos + 65, topPos + 122, 50, 14,
                label("stock_unload"), button -> buttonAction(CargoLaunchMenu.CLEAR_STOCK), CYAN));
        unloadStock.setTooltip(Tooltip.create(label("stock_unload_tip")));
        updateButtons();
    }

    private Button button(String key, int id, int x, int width) {
        return addRenderableWidget(new ConsoleButton(leftPos + x, topPos + 105, width, 18, label(key),
                button -> buttonAction(id), id == CargoLaunchMenu.ABORT ? CYAN : AMBER));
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
        auto.setMessage(label(menu.autoRoute() ? "auto_route_on" : "auto_route_off"));
        auto.active = menu.status() != Status.NO_ROCKET;
        boolean parked = switch (menu.status()) {
            case COUNTDOWN, ASCENT, RETURNING, NO_ROCKET -> false;
            default -> true;
        };
        loadStock.active = parked;
        unloadStock.active = parked && menu.stockCount() > 0;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 47, 7, WHITE, false);
        g.text(font, label("route"), 130, 37, WHITE, false);
        g.text(font, label("payload"), 231, 27, WHITE, false);
        var route = menu.sector() > 0 ? label(menu.route() == Route.BLACK_HOLE ? "black_hole_sector" : "dyson_sector", menu.sector())
                : menu.target() != null ? label(switch (menu.route()) {
            case MOON_ORBIT -> "target_orbit";
            case PLANETARY_STATION -> "target_station";
            default -> "target_surface";
        }, menu.target().label())
                : menu.route() == null ? label("route_empty")
                : label("route_" + menu.route().name().toLowerCase(Locale.ROOT));
        wrapped(g, route, 130, 53, 64, CYAN);
        if (menu.batch() > 1) {
            wrapped(g, label("batch_fuel", menu.batch(), menu.cost()), 211, 57, 66, CYAN);
        } else {
            wrapped(g, label(menu.cryogenic() ? "cryo_fuel" : "fuel", menu.fuel(), menu.cost()), 211, 57, 66, WHITE);
        }
        String statusKey = menu.route() == Route.BLACK_HOLE && menu.status() == Status.COLLECTORS_REQUIRED
                ? "status_ring_collector_required" : "status_" + menu.status().name().toLowerCase(Locale.ROOT);
        var status = label(statusKey, menu.seconds());
        wrapped(g, status, 18, 97, 108, AMBER);
        g.text(font, label("stock_count", menu.stockCount()), 11, 38, CYAN, false);
        for (int line = 0; line < 3; line++) {
            Component name = stockName(line);
            if (name == null) break;
            g.text(font, name, 11, 48 + line * 10, WHITE, false);
        }
        inventoryLabel(g);
    }

    private Component stockName(int line) {
        int id = menu.stockItemId(line);
        if (id <= 0) return null;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(id - 1);
        if (item == net.minecraft.world.item.Items.AIR) return null;
        return item.getDefaultInstance().getHoverName();
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("screen.astral_industries.cargo_" + key, args);
    }
}
