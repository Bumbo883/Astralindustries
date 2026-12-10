package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.PlanetaryMiningRules;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightMapMenu;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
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
public final class FlightMapScreen extends AbstractContainerScreen<FlightMapMenu> {
    private static final int TEXT = 0xffe4eef4;
    private static final int MUTED = 0xff9db4c5;
    private static final int AMBER = 0xffffba59;
    private static final int CYAN = 0xff6bd5e0;
    private static final EnumMap<FlightSite, Marker> MARKERS = new EnumMap<>(FlightSite.class);

    static {
        MARKERS.put(FlightSite.EARTH, new Marker(186, 102, 0xff479edd));
        MARKERS.put(FlightSite.MOON, new Marker(199, 108, 0xffd3dcea));
        MARKERS.put(FlightSite.STATION, new Marker(185, 116, CYAN));
        MARKERS.put(FlightSite.MARS, new Marker(264, 103, 0xffeb7959));
        MARKERS.put(FlightSite.EUROPA, new Marker(186, 72, 0xff93c5e7));
        MARKERS.put(FlightSite.TITAN, new Marker(294, 62, 0xffe1a061));
        MARKERS.put(FlightSite.TRITON, new Marker(151, 95, 0xffc0a8f0));
        MARKERS.put(FlightSite.PROXIMA_B, new Marker(295, 111, 0xffefa4d9));
    }

    private final EnumMap<FlightSite, Button> destinations = new EnumMap<>(FlightSite.class);
    private Button launch;
    private boolean orbitView;
    private int selected = FlightMapMenu.LINKED;
    private boolean initialized;

    public FlightMapScreen(FlightMapMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 316, 222);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.FLIGHT_MAP_MENU.get(), FlightMapScreen::new);
    }

    @Override protected void init() {
        super.init();
        destinations.clear();
        for (FlightSite site : FlightSite.values()) {
            destinations.put(site, addRoute(site.ordinal(), site.label(), routeY(site)));
        }
        addRenderableWidget(new ConsoleButton(leftPos + 11, topPos + 148, 104, 16, text("switch_view"), button -> {
            initialized = true;
            orbitView = !orbitView;
            if (selected < FlightMapMenu.LINKED) {
                FlightSite site = menu.destination(selected);
                if (orbitView) selected = (site.orbit() == null ? FlightSite.STATION : site.orbit()).ordinal();
                else selected = (site.surface() == null ? FlightSite.EARTH : site.surface()).ordinal();
            }
            updateLaunch();
        }, CYAN));
        addRoute(FlightMapMenu.LINKED, text("linked"), 166);
        addRoute(FlightMapMenu.PRACTICE, text("practice"), 184);
        launch = addRenderableWidget(new ConsoleButton(leftPos + 128, topPos + 195, 176, 18, text("launch"), button -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
        }, AMBER));
        updateLaunch();
    }

    private static int routeY(FlightSite site) {
        if (site == FlightSite.STATION) return 28;
        if (site == FlightSite.PROXIMA_B) return 130;
        if (site.surface() != null) return 45 + 17 * (site.ordinal() - FlightSite.MOON_ORBIT.ordinal());
        return 28 + 17 * (site.ordinal() > FlightSite.STATION.ordinal() ? site.ordinal() - 1 : site.ordinal());
    }

    private Button addRoute(int route, Component title, int y) {
        return addRenderableWidget(new ConsoleButton(leftPos + 11, topPos + y, 104, 16, title, button -> {
            initialized = true;
            selected = route;
            updateLaunch();
        }, CYAN));
    }

    @Override protected void containerTick() {
        super.containerTick();
        if (!initialized && menu.tier() > 0) {
            initialized = true;
            if (menu.status(FlightMapMenu.LINKED) != FlightMapMenu.Status.READY) {
                selected = FlightMapMenu.PRACTICE;
                for (FlightSite site : FlightSite.values()) {
                    if (menu.status(site.ordinal()) == FlightMapMenu.Status.READY) {
                        selected = site.ordinal();
                        orbitView = site.isStation();
                        break;
                    }
                }
            }
        }
        updateLaunch();
    }

    private void updateLaunch() {
        destinations.forEach((site, button) -> button.visible = site.isStation() == orbitView);
        launch.active = menu.tier() > 0 && menu.status(selected) == FlightMapMenu.Status.READY
                && menu.hasDepartureFuel(selected);
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        rect(g, 0, 0, 316, 222, 0xff536469);
        rect(g, 1, 1, 315, 221, 0xff172328);
        rect(g, 5, 5, 311, 23, 0xff293a41);
        rect(g, 5, 22, 311, 23, 0xff467077);
        rect(g, 122, 25, 309, 126, 0xff3f5056);
        rect(g, 123, 26, 308, 125, 0xff09141c);
        rect(g, 123, 127, 308, 215, 0xff202e33);
        int selectedY = selected < FlightMapMenu.LINKED ? routeY(menu.destination(selected))
                : selected == FlightMapMenu.LINKED ? 166 : 184;
        rect(g, 6, selectedY + 2, 9, selectedY + 14, CYAN);
        drawMap(g);
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    private void drawMap(GuiGraphicsExtractor g) {
        for (int i = 0; i < 49; i++) {
            int x = 126 + Math.floorMod(i * (31 + i * 7), 178);
            int y = 29 + Math.floorMod(i * (19 + i * 3), 91);
            rect(g, x, y, x + 1, y + 1, i % 7 == 0 ? 0xff93adc0 : 0xff2c4055);
        }
        for (int radius : new int[]{29, 45, 61, 78, 86}) {
            for (int point = 0; point < 128; point++) {
                double angle = Math.TAU * point / 128;
                int x = 216 + (int) (Math.cos(angle) * radius);
                int y = 76 + (int) (Math.sin(angle) * radius * 0.50);
                rect(g, x, y, x + 1, y + 1, point % 4 == 0 ? 0xff396274 : 0xff233a47);
            }
        }
        dot(g, 216, 76, 11, 0xff33291d);
        dot(g, 216, 76, 8, 0xff7a5131);
        dot(g, 216, 76, 6, AMBER);
        dot(g, 215, 74, 3, 0xffffe1a0);
        dot(g, 167, 69, 5, 0xffb8aaee); // Netuno, referência de Tritão.
        dot(g, 177, 62, 6, 0xffc3a681); // Júpiter, referência de Europa.
        dot(g, 286, 71, 6, 0xffd0ab7b); // Saturno, referência de Titã.
        FlightSite target = menu.destination(selected);
        if (target == FlightSite.PROXIMA_B || menu.origin() == FlightSite.PROXIMA_B) {
            for (int point = 0; point < 12; point++) {
                int x = 222 + point * 6;
                int y = 79 + point * 3;
                rect(g, x, y, x + 3, y + 1, 0xffad7caa);
            }
        }
        if (target != null && target.surface() != null) target = target.surface();
        for (var entry : MARKERS.entrySet()) {
            Marker marker = entry.getValue();
            if (entry.getKey() == target) {
                rect(g, marker.x - 7, marker.y - 7, marker.x + 8, marker.y - 6, CYAN);
                rect(g, marker.x - 7, marker.y + 6, marker.x + 8, marker.y + 7, CYAN);
            }
            dot(g, marker.x, marker.y, 4, marker.color);
            rect(g, marker.x - 2, marker.y - 2, marker.x, marker.y, TEXT);
        }
    }

    private void dot(GuiGraphicsExtractor g, int x, int y, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - dy * dy);
            rect(g, x - dx, y + dy, x + dx + 1, y + dy + 1, color);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 10, 10, TEXT, false);
        if (menu.tier() == 0 || menu.origin() == null) return;
        g.text(font, text("origin", menu.origin().label(), menu.tier()), 12, 207, MUTED, false);
        g.text(font, text("megastructures", menu.dysonSectors(), menu.ringPairs()), 130, 172, MUTED, false);

        FlightSite target = menu.destination(selected);
        Component name = target == null ? text(selected == FlightMapMenu.PRACTICE ? "practice" : "linked") : target.label();
        g.text(font, name, 130, 132, CYAN, false);
        if (dev.astralindustries.moon.MoonSurvival.requiresThermalProtection(target)) {
            g.text(font, text("thermal_equipment"), 130, 181, AMBER, false);
        } else if (dev.astralindustries.moon.MoonSurvival.requiresReinforcedPressure(target)) {
            g.text(font, text("reinforced_equipment"), 130, 181, AMBER, false);
        }
        FlightSite surface = target != null && target.surface() != null ? target.surface() : target;
        int miningTier = surface == null ? 0 : PlanetaryMiningRules.requiredModuleTier(surface.dimension());
        if (miningTier == 2) {
            g.text(font, text("mining_diamond"), 130, 192, AMBER, false);
        } else if (miningTier == 3) {
            g.text(font, text("mining_netherite"), 130, 192, AMBER, false);
        }
        FlightMapMenu.Status status = menu.status(selected);
        if (status != FlightMapMenu.Status.READY) {
            int y = 146;
            String message = status == FlightMapMenu.Status.CHART && target == FlightSite.MARS
                    ? "mars_survey_chart" : status.name().toLowerCase(Locale.ROOT);
            for (var line : font.split(text(message), 167)) {
                g.text(font, line, 130, y, AMBER, false);
                y += 11;
            }
            return;
        }
        int currentFuel = menu.fuelAvailable(selected);
        boolean sufficient = menu.hasDepartureFuel(selected);
        g.text(font, text(menu.usesCryogenic(selected) ? "cryogenic" : "standard",
                currentFuel, menu.fuelCost(selected)), 130, 145, sufficient ? TEXT : AMBER, false);
        int roundTrip = menu.roundTripFuel(selected);
        if (roundTrip > 0) {
            String key = menu.departureFuel(selected) > menu.fuelCost(selected) ? "departure_reserve" : "round_trip";
            g.text(font, text(key, roundTrip), 130, 157, currentFuel >= roundTrip ? TEXT : AMBER, false);
        }
        if (menu.transitSeconds(selected) > 0) {
            g.text(font, text("transit", menu.transitSeconds(selected)), 130, 169, TEXT, false);
        }
    }

    private void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        g.fill(leftPos + x1, topPos + y1, leftPos + x2, topPos + y2, color);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.flight_map." + key, args);
    }

    private record Marker(int x, int y, int color) {}
}
