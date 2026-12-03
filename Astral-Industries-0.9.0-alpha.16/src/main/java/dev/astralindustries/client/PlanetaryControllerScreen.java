package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.PlanetaryControllerMenu;
import dev.astralindustries.orbit.DysonArray;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.Minecraft;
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
public final class PlanetaryControllerScreen extends AbstractContainerScreen<PlanetaryControllerMenu> {
    private static final int INK = 0xff08121d;
    private static final int PANEL = 0xff101e2a;
    private static final int BORDER = 0xff294859;
    private static final int TEXT = 0xffd5e7ee;
    private static final int CYAN = 0xff65dcdf;
    private static final int AMBER = 0xffffbd63;
    private static final int[] ACCRETION_COLORS = {0xffa74257, 0xffef7950, 0xffffcd86};
    private static final Identifier MOON = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
            "textures/gui/planetary_moon.png");

    private enum View { MISSIONS, DYSON, BLACK_HOLE }

    private final EnumMap<FlightSite, Button> sites = new EnumMap<>(FlightSite.class);
    private final EnumMap<View, Button> tabs = new EnumMap<>(View.class);
    private Button claim;
    private Button nextRelay;
    private Button commission;
    private View view = View.MISSIONS;
    private int age;

    public PlanetaryControllerScreen(PlanetaryControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 316, 240);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.PLANETARY_CONTROLLER_MENU.get(), PlanetaryControllerScreen::new);
    }

    @Override protected void init() {
        super.init();
        sites.clear();
        for (var option : FlightSite.values()) {
            if (option.surface() != null || option == FlightSite.PROXIMA_B) continue;
            int index = option.ordinal();
            var select = Button.builder(label("planet_short_" + option.dimension().getPath()), button -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        PlanetaryControllerMenu.SELECT_SITE + index);
            }).bounds(leftPos + 145 + index * 23, topPos + 7, 22, 16)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(option.label())).build();
            sites.put(option, addRenderableWidget(select));
        }
        nextRelay = missionButton("planetary_next_relay", PlanetaryControllerMenu.NEXT_RELAY, 8, 182);
        claim = missionButton("planetary_claim", PlanetaryControllerMenu.CLAIM, 161, 182);
        commission = missionButton("black_hole_commission", PlanetaryControllerMenu.COMMISSION_BLACK_HOLE, 161, 182);
        tabs.clear();
        addTab(View.MISSIONS, "planetary_missions_tab", 8, 58);
        addTab(View.DYSON, "dyson_tab", 68, 50);
        addTab(View.BLACK_HOLE, "black_hole_tab", 120, 76);
        updateButtons();
    }

    private void addTab(View destination, String key, int x, int width) {
        tabs.put(destination, addRenderableWidget(Button.builder(label(key), button -> {
            view = destination;
            updateButtons();
        }).bounds(leftPos + x, topPos + 27, width, 16).build()));
    }

    private Button missionButton(String key, int id, int x, int y) {
        return addRenderableWidget(new MissionButton(leftPos + x, topPos + y, label(key), button -> {
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }));
    }

    @Override protected void containerTick() {
        super.containerTick();
        if (++age == 18000) age = 0;
        updateButtons();
    }

    private void updateButtons() {
        MissionStatus status = menu.missionStatus();
        boolean earth = menu.canClaimMissions();
        boolean missions = view == View.MISSIONS;
        tabs.forEach((tab, button) -> button.active = tab != view);
        sites.forEach((site, button) -> {
            button.visible = missions;
            button.active = site != menu.site();
        });
        claim.visible = missions;
        nextRelay.visible = missions && menu.surfaceRovers() > 0;
        nextRelay.active = nextRelay.visible && status != MissionStatus.ROVER_READY;
        claim.active = earth && (status == MissionStatus.SATELLITE_READY || status == MissionStatus.ROVER_READY
                || status == MissionStatus.DRONE_READY);
        commission.visible = view == View.BLACK_HOLE && !menu.blackHoleCommissioned();
        commission.active = commission.visible && menu.blackHoleCompletedSectors() == BlackHoleArray.SECTORS;
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        rect(g, 0, 0, imageWidth, imageHeight, BORDER);
        rect(g, 1, 1, imageWidth - 1, imageHeight - 1, INK);
        rect(g, 5, 5, 311, 25, PANEL);
        rect(g, 8, 9, 10, 20, CYAN);
        rect(g, 8, 45, 154, 170, BORDER);
        rect(g, 9, 46, 153, 169, PANEL);
        rect(g, 160, 45, 308, 170, BORDER);
        rect(g, 161, 46, 307, 169, INK);
        switch (view) {
            case DYSON -> drawDyson(g);
            case BLACK_HOLE -> drawBlackHole(g);
            case MISSIONS -> drawMissions(g, age + partialTick);
        }
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    private void drawMissions(GuiGraphicsExtractor g, float time) {
        rect(g, 9, 81, 153, 82, BORDER);
        rect(g, 9, 137, 153, 138, BORDER);
        rect(g, 9, 129, 153, 133, 0xff1d3341);
        rect(g, 8, 203, 308, 237, BORDER);
        rect(g, 9, 204, 307, 236, PANEL);
        for (int i = 0; i < 4; i++) {
            if (i < menu.mappedSectors()) rect(g, 13 + i * 35, 129, 43 + i * 35, 133, CYAN);
        }
        drawMap(g, leftPos + 234, topPos + 106, time);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Component panelTitle = switch (view) {
            case MISSIONS -> title;
            case DYSON -> label("dyson_title");
            case BLACK_HOLE -> label("black_hole_title");
        };
        g.text(font, panelTitle, 15, 11, TEXT, false);
        switch (view) {
            case DYSON -> extractDysonLabels(g);
            case BLACK_HOLE -> extractBlackHoleLabels(g);
            case MISSIONS -> extractMissionLabels(g);
        }
    }

    private void extractMissionLabels(GuiGraphicsExtractor g) {
        var target = SurveyTarget.at(menu.site());
        g.text(font, value("planetary_destination", menu.site().label()), 14, 50, TEXT, false);
        if (target != null) {
            g.text(font, label("mission_" + menu.missionStatus().name().toLowerCase(Locale.ROOT)),
                    14, 60, CYAN, false);
            if (menu.remainingSeconds() > 0) {
                g.text(font, value("planetary_timer", menu.remainingSeconds()), 14, 70, AMBER, false);
            }
            g.text(font, value("planetary_satellites", menu.activeSatellites()), 14, 86, TEXT, false);
            g.text(font, value("planetary_surface_rovers", menu.surfaceRovers()), 14, 96, TEXT, false);
            g.text(font, value("planetary_drone_runs", menu.droneRuns()), 14, 106, TEXT, false);
            g.text(font, value("planetary_mapped", menu.mappedPercent()), 14, 116, TEXT, false);
            if (menu.discoveryTier() == 0) {
                g.text(font, label("planetary_no_detection"), 14, 143, TEXT, false);
            }
            for (int tier = 1; tier <= menu.discoveryTier(); tier++) {
                g.text(font, value("planetary_detected_ore", tier, target.resource(tier).getDefaultInstance().getHoverName()), 14,
                        140 + (tier - 1) * 9, TEXT, false);
            }
            if (menu.surfaceRovers() > 0) {
                g.text(font, value("planetary_rover_waypoint", menu.roverX(), menu.roverZ()), 9, 172, AMBER, false);
            } else {
                g.text(font, label("cargo_controller_hint"), 9, 172, TEXT, false);
            }
        } else {
            boolean earth = menu.site() == FlightSite.EARTH;
            g.text(font, label(earth ? "planetary_earth_summary" : "planetary_station_summary"), 14, 65, CYAN, false);
            g.text(font, earth ? value("planetary_satellites", menu.communicationSatellites() + menu.surveySatellites())
                    : label(menu.hasStationWing() ? "station_wing_installed" : "station_wing_missing"), 14, 86, TEXT, false);
        }
        g.text(font, label("planetary_orbital_view"), 167, 51, CYAN, false);
        g.text(font, value("orbital_assets", menu.communicationSatellites(), menu.surveySatellites(),
                menu.solarCollectors()), 14, 207, TEXT, false);
        g.text(font, value("orbital_power", menu.solarRate()), 14, 217, CYAN, false);
        g.text(font, label(menu.hasStationWing() ? "station_wing_installed" : "station_wing_missing"),
                164, 217, TEXT, false);
        var pending = menu.shipment();
        if (pending != null) {
            Component cargo = label("orbital_payload_" + pending.getSerializedName());
            Component status = menu.shipmentSeconds() > 0
                    ? value("orbital_in_transit", cargo, menu.shipmentSeconds()) : value("orbital_ready", cargo);
            g.text(font, status, 14, 227, AMBER, false);
        }
    }

    private void drawDyson(GuiGraphicsExtractor g) {
        int cx = 234;
        int cy = 105;
        for (int y = -17; y <= 17; y++) {
            int width = (int) Math.sqrt(289 - y * y);
            rect(g, cx - width, cy + y, cx + width + 1, cy + y + 1, AMBER);
        }
        for (int point = 0; point < 180; point++) {
            int sector = point / 30;
            if (point % 30 < 2) continue;
            double angle = point * Math.TAU / 180;
            int x = cx + (int) (Math.cos(angle) * 58);
            int y = cy + (int) (Math.sin(angle) * 41);
            int color = menu.dysonSegments(sector) == DysonArray.SEGMENTS_PER_SECTOR ? CYAN
                    : menu.dysonCollectors(sector) > 0 ? AMBER : BORDER;
            rect(g, x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private void extractDysonLabels(GuiGraphicsExtractor g) {
        int complete = 0;
        g.text(font, label("dyson_sector_header"), 14, 50, CYAN, false);
        for (int sector = 0; sector < DysonArray.SECTORS; sector++) {
            int collectors = menu.dysonCollectors(sector);
            int segments = menu.dysonSegments(sector);
            int seconds = menu.dysonSeconds(sector);
            int y = 65 + sector * 16;
            if (segments == DysonArray.SEGMENTS_PER_SECTOR) complete++;
            g.text(font, value("dyson_sector_row", sector + 1, collectors, segments), 14, y, TEXT, false);
            if (seconds > 0) g.text(font, value("dyson_timer", seconds), 118, y, AMBER, false);
        }
        g.text(font, label(complete == DysonArray.SECTORS ? "dyson_complete" : "dyson_incomplete"), 167, 154,
                complete == DysonArray.SECTORS ? CYAN : AMBER, false);
        g.text(font, value("dyson_progress", complete, DysonArray.SECTORS), 14, 171, TEXT, false);
        g.text(font, value("dyson_generation", menu.solarRate()), 14, 208, CYAN, false);
        int capacity = menu.receiverCapacity();
        g.text(font, capacity < 0 ? label("dyson_receiver_unloaded") : value("dyson_receiver", capacity), 163, 208, TEXT, false);
        if (capacity >= 0) g.text(font, value("dyson_available", Math.min(capacity, menu.solarRate())), 14, 222, TEXT, false);
    }

    private void drawBlackHole(GuiGraphicsExtractor g) {
        int cx = 234;
        int cy = 105;
        for (int point = 0; point < 120; point++) {
            if (point % 20 < 2) continue;
            double angle = point * Math.TAU / 120;
            int x = cx + (int) (Math.cos(angle) * 57);
            int y = cy + (int) (Math.sin(angle) * 38);
            rect(g, x - 1, y - 1, x + 2, y + 2, blackHoleSectorColor(point / 20));
        }
        for (int point = 0; point <= 60; point++) {
            double angle = Math.PI + point * Math.PI / 60;
            int x = cx + (int) (Math.cos(angle) * 23);
            int y = cy + (int) (Math.sin(angle) * 28);
            rect(g, x - 2, y - 2, x + 3, y + 3, ACCRETION_COLORS[0]);
            rect(g, x - 1, y, x + 2, y + 1, ACCRETION_COLORS[1]);
        }
        drawAccretionDisk(g, cx, cy, false);
        for (int y = -16; y <= 16; y++) {
            int halfWidth = (int) Math.sqrt(256 - y * y);
            rect(g, cx - halfWidth, cy + y, cx + halfWidth + 1, cy + y + 1, 0xff030309);
        }
        drawAccretionDisk(g, cx, cy, true);

        rect(g, 8, 203, 308, 237, BORDER);
        rect(g, 9, 204, 307, 236, PANEL);
        int partsPerSector = BlackHoleArray.COLLECTORS_PER_SECTOR + BlackHoleArray.STABILIZERS_PER_SECTOR;
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            int x = 14 + sector * 48;
            int installed = menu.blackHoleCollectors(sector) + menu.blackHoleStabilizers(sector);
            rect(g, x, 223, x + 47, 230, BORDER);
            if (installed > 0) {
                rect(g, x, 223, x + installed * 47 / partsPerSector, 230,
                        installed == partsPerSector ? CYAN : AMBER);
            }
        }
    }

    private void drawAccretionDisk(GuiGraphicsExtractor g, int cx, int cy, boolean foreground) {
        for (int band = 0; band < ACCRETION_COLORS.length; band++) {
            int radius = 37 - band * 4;
            for (int point = 0; point <= (foreground ? 60 : 120); point++) {
                double angle = point * Math.TAU / 120;
                double x = Math.cos(angle) * radius;
                int px = cx + (int) x;
                int py = cy + (int) (Math.sin(angle) * radius * 0.30 - x * 0.19);
                rect(g, px - 1, py - 1, px + 2, py + 2, ACCRETION_COLORS[band]);
            }
        }
    }

    private int blackHoleSectorColor(int sector) {
        if (menu.blackHoleStabilizers(sector) == BlackHoleArray.STABILIZERS_PER_SECTOR) return CYAN;
        if (menu.blackHoleSeconds(sector) > 0) return AMBER;
        if (menu.blackHoleCollectors(sector) > 0) return ACCRETION_COLORS[0];
        return BORDER;
    }

    private void extractBlackHoleLabels(GuiGraphicsExtractor g) {
        g.text(font, label("black_hole_sector_header"), 14, 50, CYAN, false);
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            int y = 62 + sector * 17;
            int collectors = menu.blackHoleCollectors(sector);
            int stabilizers = menu.blackHoleStabilizers(sector);
            int color = blackHoleSectorColor(sector);
            g.text(font, Integer.toString(sector + 1), 14, y, color == BORDER ? TEXT : color, false);
            g.text(font, collectors + "/" + BlackHoleArray.COLLECTORS_PER_SECTOR, 59, y, TEXT, false);
            g.text(font, stabilizers + "/" + BlackHoleArray.STABILIZERS_PER_SECTOR, 112, y, TEXT, false);
            var part = menu.blackHolePending(sector);
            int seconds = menu.blackHoleSeconds(sector);
            if (part != null && seconds > 0) {
                g.text(font, value("black_hole_" + part.getSerializedName() + "_pending", seconds),
                        28, y + 8, AMBER, false);
            }
        }

        int complete = menu.blackHoleCompletedSectors();
        boolean ready = complete == BlackHoleArray.SECTORS;
        String status = menu.blackHoleCommissioned() ? "black_hole_commissioned"
                : ready ? "black_hole_ready" : "black_hole_incomplete";
        g.text(font, label(status), 167, 154, ready ? CYAN : AMBER, false);
        g.text(font, value("dyson_progress", complete, BlackHoleArray.SECTORS), 14, 209, TEXT, false);
    }

    private void drawMap(GuiGraphicsExtractor g, int cx, int cy, float time) {
        for (int i = 0; i < 71; i++) {
            int x = cx - 66 + Math.floorMod(i * i * 17 + i * 5, 133);
            int y = cy - 49 + Math.floorMod(i * i * 3 + i * 23, 106);
            g.fill(x, y, x + 1, y + 1, i % 9 == 0 ? 0xff7490a2 : 0xff263f50);
        }
        for (int i = 0; i < 160; i++) {
            double angle = i * Math.TAU / 160;
            plotOrbit(g, cx, cy, angle, 0xff305867, 1);
        }

        Identifier portrait = menu.site() == FlightSite.MOON ? MOON : Identifier.fromNamespaceAndPath(
                AstralIndustries.MOD_ID, "textures/gui/planetary_" + menu.site().dimension().getPath() + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, portrait, cx - 34, cy - 34, 0, 0, 69, 69, 69, 69);

        int[][] sectors = {{-15, -15}, {14, -15}, {-15, 14}, {14, 14}};
        for (int i = 0; i < sectors.length; i++) {
            int x = cx + sectors[i][0], y = cy + sectors[i][1];
            int color = i < menu.mappedSectors() ? CYAN : 0xff465a66;
            g.fill(x - 3, y, x + 4, y + 1, color);
            g.fill(x, y - 3, x + 1, y + 4, color);
            if (i < menu.surfaceRovers()) g.fill(x + 3, y + 3, x + 6, y + 6, AMBER);
        }

        for (int i = 0; i < Math.min(4, menu.activeSatellites()); i++) {
            plotOrbit(g, cx, cy, time * Math.TAU / 600 + i * Math.TAU / 4, CYAN, 4);
        }
    }

    private static void plotOrbit(GuiGraphicsExtractor g, int cx, int cy, double angle, int color, int size) {
        double x = Math.cos(angle) * 57;
        double y = Math.sin(angle) * 43;
        int px = cx + (int) (x + y * 0.23);
        int py = cy + (int) (y - x * 0.18);
        g.fill(px - size / 2, py - size / 2, px - size / 2 + size, py - size / 2 + size, color);
        if (size > 1) g.fill(px - 5, py, px + 6, py + 1, color);
    }

    private void rect(GuiGraphicsExtractor g, int x, int y, int right, int bottom, int color) {
        g.fill(leftPos + x, topPos + y, leftPos + right, topPos + bottom, color);
    }

    private static Component value(String key, Object... values) {
        return Component.translatable("screen.astral_industries." + key, values);
    }

    private static Component label(String key) {
        return Component.translatable("screen.astral_industries." + key);
    }

    private static final class MissionButton extends Button {
        MissionButton(int x, int y, Component message, OnPress press) {
            super(x, y, 147, 18, message, press, DEFAULT_NARRATION);
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            boolean highlight = active && isHoveredOrFocused();
            g.fill(x, y, x + getWidth(), y + getHeight(), highlight ? CYAN : BORDER);
            g.fill(x + 1, y + 1, x + getWidth() - 1, y + getHeight() - 1,
                    highlight ? 0xff20464f : active ? PANEL : INK);
            g.centeredText(Minecraft.getInstance().font, getMessage(), x + getWidth() / 2, y + 5,
                    active ? TEXT : 0xff83939a);
        }
    }
}
