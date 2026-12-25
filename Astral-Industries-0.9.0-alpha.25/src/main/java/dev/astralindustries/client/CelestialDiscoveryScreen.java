package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CelestialBody;
import dev.astralindustries.orbit.CelestialCatalog;
import dev.astralindustries.orbit.CelestialDiscoveryMenu;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** A05 inc. 1: catalog observation sheet. Display values are client-side; recording is server-validated. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class CelestialDiscoveryScreen extends AbstractContainerScreen<CelestialDiscoveryMenu> {
    private static final int WHITE = 0xFFE8EEF2;
    private static final int CYAN = 0xFF7FD4E8;
    private static final int AMBER = 0xFFF2C14E;

    private final List<Button> rows = new ArrayList<>();
    private Button record;
    private Button researchRadio;
    private Button researchDeep;
    private Button exportData, upgrade;
    private int selected;

    public CelestialDiscoveryScreen(CelestialDiscoveryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 292, 264);
        inventoryLabelY = imageHeight + 4;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.CELESTIAL_DISCOVERY_MENU.get(), CelestialDiscoveryScreen::new);
    }

    @Override protected void init() {
        super.init();
        rows.clear(); exportData = null; upgrade = null;
        for (int i = 0; i < CelestialDiscoveryMenu.BODIES.size(); i++) {
            int index = i;
            int column = i < 7 ? 0 : 1;
            int row = i < 7 ? i : i - 7;
            var button = Button.builder(Component.literal(""), pressed -> select(index))
                    .bounds(leftPos + 8 + column * 140, topPos + 24 + row * 16, 132, 14).build();
            rows.add(addRenderableWidget(button));
        }
        record = addRenderableWidget(Button.builder(label("record"), pressed -> record())
                .bounds(leftPos + 8, topPos + 168, 120, 20).build());
        researchRadio = addRenderableWidget(Button.builder(label("research_radio_array"), pressed -> research(0))
                .bounds(leftPos + 8, topPos + 196, 136, 20).build());
        researchDeep = addRenderableWidget(Button.builder(label("research_deep_field"), pressed -> research(1))
                .bounds(leftPos + 148, topPos + 196, 136, 20).build());
        if (exportData == null) {
            exportData = addRenderableWidget(Button.builder(label("export_data"), pressed -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CelestialDiscoveryMenu.EXPORT_BASE + selected);
            }).bounds(leftPos + 8, topPos + 222, 136, 20).build());
            upgrade = addRenderableWidget(Button.builder(label("upgrade"), pressed -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CelestialDiscoveryMenu.UPGRADE);
            }).bounds(leftPos + 148, topPos + 222, 136, 20).build());
        }
        refreshRows();
    }

    private void select(int index) {
        selected = index;
        refreshRows();
    }

    private void research(int slot) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CelestialDiscoveryMenu.UNLOCK_BASE + slot);
        }
    }

    private void record() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CelestialDiscoveryMenu.RECORD_BASE + selected);
        }
    }

    private void refreshRows() {
        for (int i = 0; i < rows.size(); i++) {
            var body = CelestialDiscoveryMenu.BODIES.get(i);
            String marker = menu.discovered(i) ? " ✓" : "";
            rows.get(i).setMessage(Component.translatable(body.nameKey()).append(Component.literal(marker)));
        }
        int bodyTier = dev.astralindustries.orbit.ObservatoryProgression.routeTier(CelestialDiscoveryMenu.BODIES.get(selected).id());
        if (record != null) record.active = selected >= 0 && !menu.discovered(selected) && (menu.observatoryTier() == 0 || bodyTier <= menu.observatoryTier());
        if (exportData != null) {
            exportData.visible = menu.observatoryTier() > 0;
            exportData.active = exportData.visible && bodyTier > 0 && bodyTier <= menu.observatoryTier() && menu.prerequisiteVisited(bodyTier);
        }
        if (upgrade != null) {
            upgrade.visible = menu.observatoryTier() > 0 && menu.observatoryTier() < 6;
            upgrade.active = upgrade.visible && menu.canUpgrade();
            if (upgrade.visible) {
                int next = menu.observatoryTier() + 1;
                upgrade.setMessage(label("upgrade_to", next));
                upgrade.setTooltip(net.minecraft.client.gui.components.Tooltip.create(label("upgrade_cost",
                        dev.astralindustries.orbit.ObservatoryProgression.upgradeMaterial(next).getDefaultInstance().getHoverName())));
            }
        }
        if (researchRadio != null) {
            researchRadio.setMessage(label("research_radio_array").append(Component.literal(menu.hasUnlock(0) ? " ✓" : "")));
            researchRadio.active = !menu.hasUnlock(0) && menu.stellarData() >= CelestialDiscoveryMenu.RADIO_ARRAY_COST;
        }
        if (researchDeep != null) {
            researchDeep.setMessage(label("research_deep_field").append(Component.literal(menu.hasUnlock(1) ? " ✓" : "")));
            researchDeep.active = !menu.hasUnlock(1) && menu.stellarData() >= CelestialDiscoveryMenu.DEEP_FIELD_COST;
        }
    }

    @Override protected void containerTick() {
        super.containerTick();
        refreshRows();
    }

    @Override public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(leftPos - 4, topPos - 4, leftPos + imageWidth + 4, topPos + imageHeight + 4, 0xFF0B1118);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF101820);
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, 8, 6, WHITE, false);
        if (minecraft == null || minecraft.level == null) return;
        String observer = CelestialCatalog.observerBody(FlightSite.at(minecraft.level));
        if (observer != null) {
            graphics.text(font, label("observer", Component.translatable(CelestialCatalog.DEFAULT.body(observer).nameKey())), 8, 16, CYAN, false);
        }
        graphics.text(font, label("stellar_data", menu.stellarData()), 152, 16, AMBER, false);
        if (selected < 0 || selected >= CelestialDiscoveryMenu.BODIES.size()) return;
        var body = CelestialDiscoveryMenu.BODIES.get(selected);
        long epoch = minecraft.level.getGameTime();
        double elevation = observer == null || observer.equals(body.id()) ? 0
                : CelestialCatalog.DEFAULT.skyElevation(observer, body.id(), epoch, minecraft.level.getOverworldClockTime());
        double angular = observer == null || observer.equals(body.id()) ? 0
                : Math.toDegrees(CelestialCatalog.DEFAULT.angularRadius(observer, body.id(), epoch));
        graphics.text(font, label("type", label("type_" + body.type().name().toLowerCase(java.util.Locale.ROOT))), 152, 138, WHITE, false);
        if (body.parentId() != null) {
            graphics.text(font, label("parent", Component.translatable(CelestialCatalog.DEFAULT.body(body.parentId()).nameKey())), 152, 150, WHITE, false);
        }
        graphics.text(font, label("elevation", String.format(java.util.Locale.ROOT, "%.1f", Math.toDegrees(Math.asin(Math.clamp(elevation, -1, 1))))), 152, 162, elevation > 0.02 ? CYAN : AMBER, false);
        graphics.text(font, label("angular", String.format(java.util.Locale.ROOT, "%.2f", angular)), 152, 174, WHITE, false);
        Integer tier = switch (body.id()) {
            case "earth", "moon" -> 1;
            case "mars" -> 2;
            case "europa" -> 3;
            case "titan" -> 4;
            case "triton" -> 5;
            case "proxima_b" -> 6;
            default -> null;
        };
        Component tierText = tier == null ? label("no_destination") : label("tier", tier);
        graphics.text(font, tierText, 152, 186, WHITE, false);
        if (menu.observatoryTier() > 0) graphics.text(font, label("observatory_status", menu.observatoryTier(), menu.storedEnergy()), 8, 249, CYAN, false);
    }

    private static net.minecraft.network.chat.MutableComponent label(String key, Object... args) {
        return Component.translatable("screen.astral_industries.celestial_discovery." + key, args);
    }
}
