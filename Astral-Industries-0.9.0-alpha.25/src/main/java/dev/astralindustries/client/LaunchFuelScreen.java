package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.LaunchFuelMenu;
import dev.astralindustries.rocket.LaunchFuelModuleEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class LaunchFuelScreen extends LaunchConsoleScreen<LaunchFuelMenu> {
    private Button standardTransfer;
    private Button cryogenicTransfer;

    public LaunchFuelScreen(LaunchFuelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 186, "launch_fuel");
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.LAUNCH_FUEL_MENU.get(), LaunchFuelScreen::new);
    }

    @Override protected void init() {
        super.init();
        standardTransfer = createTransfer(LaunchFuelMenu.TRANSFER_STANDARD, 23, AMBER);
        cryogenicTransfer = createTransfer(LaunchFuelMenu.TRANSFER_CRYOGENIC, 194, CYAN);
        updateButtons();
    }

    private Button createTransfer(int tank, int x, int color) {
        return addRenderableWidget(new ConsoleButton(leftPos + x, topPos + 94, 75, 15, text("transfer"),
                button -> buttonAction(tank), color));
    }

    @Override protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        standardTransfer.active = menu.transferring(false) || (menu.reserve(false) > 0 && menu.fuel(false) < menu.capacity(false));
        cryogenicTransfer.active = menu.transferring(true) || (menu.reserve(true) > 0 && menu.fuel(true) < menu.capacity(true));
        standardTransfer.setMessage(text(menu.transferring(false) ? "stop_transfer" : "transfer"));
        cryogenicTransfer.setMessage(text(menu.transferring(true) ? "stop_transfer" : "transfer"));
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 54, 7, WHITE, false);
        channel(g, 28, false, AMBER);
        channel(g, 199, true, CYAN);

        var profile = menu.profile();
        Component status = profile == null ? text("no_rocket") : switch (profile) {
            case CARGO -> text("cargo");
            case INTERSTELLAR_CARGO -> text("black_hole_cargo");
            case DEEP_SPACE_CARGO -> text("interstellar_cargo");
            default -> text("rocket", profile.tier());
        };
        if (profile != null) g.centeredText(font, Component.literal("●"), 146, 96, CYAN);
        wrapped(g, status, 16, 129, 112, WHITE);

        var destination = menu.destination();
        if (destination != null) {
            int required = menu.roundTripFuel();
            int current = menu.fuel(menu.tripUsesCryogenics());
            wrapped(g, text("trip", destination.label(), current, required), 20, 158, 250,
                    current >= required ? CYAN : AMBER);
        } else if (profile != null && profile.canBoard()) {
            wrapped(g, text("chart_hint"), 20, 158, 250, WHITE);
        }
    }

    private void channel(GuiGraphicsExtractor g, int x, boolean cold, int color) {
        int center = x + 32;
        g.fill(center - 37, 40, center + 37, 54, 0xff14242a);
        g.centeredText(font, text(cold ? "cryogenic" : "standard"), x + 32, 43, color);
        g.centeredText(font, text("reserve_mb", menu.reserveMb(cold)), x + 32, 60, WHITE);
        gauge(g, x, 70, 64, 3, menu.reserveMb(cold), LaunchFuelModuleEntity.CAPACITY_MB, color);
        Component tank = menu.capacity(cold) > 0 ? text("tank", menu.fuel(cold), menu.capacity(cold)) : text("no_tank");
        g.centeredText(font, tank, x + 32, 75, WHITE);
        gauge(g, x, 84, 64, 3, menu.fuel(cold), menu.capacity(cold), color);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.launch_fuel." + key, args);
    }
}
