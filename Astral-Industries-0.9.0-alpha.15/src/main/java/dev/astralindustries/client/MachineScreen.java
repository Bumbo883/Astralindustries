package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.AntimatterSynthesisRecipe;
import dev.astralindustries.industrial.DarkEnergyExtractionRecipe;
import dev.astralindustries.industrial.MachineEntity.Kind;
import java.util.Locale;
import dev.astralindustries.industrial.MachineMenu;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 193);
        inventoryLabelY = 99;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.MENU.get(), MachineScreen::new);
    }

    @Override public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff18232e);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + 174, topPos + 191, 0xff263645);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff53687a);
            graphics.fill(x, y, x + 16, y + 16, 0xff101820);
        }
        int energyWidth = (int) (156L * menu.energy() / menu.capacity());
        graphics.fill(leftPos + 10, topPos + 79, leftPos + 166, topPos + 86, 0xff101820);
        graphics.fill(leftPos + 10, topPos + 79, leftPos + 10 + energyWidth, topPos + 86, 0xff53d7bd);
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xfff3f7fa, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xfff3f7fa, false);
        centered(graphics, Component.translatable("screen.astral_industries.energy", menu.energy(), menu.capacity()), 67);
        switch (menu.kind()) {
            case GENERATOR -> {
                centered(graphics, Component.translatable("screen.astral_industries.burn", menu.work()), 24);
                label(graphics, "fuel", 64, 43);
            }
            case PRESS, OXYGENATOR, ORBITAL_REFINER, OIL_PUMP, OIL_REFINERY -> {
                centered(graphics, Component.translatable("screen.astral_industries.progress", menu.progressPercent()), 24);
                if (menu.kind() == Kind.ORBITAL_REFINER && minecraft.level != null
                        && (FlightSite.at(minecraft.level) == null || !FlightSite.at(minecraft.level).isStation())) {
                    centered(graphics, Component.translatable("screen.astral_industries.refiner_station_only"), 34);
                }
                centeredAt(graphics, Component.translatable("screen.astral_industries.input"), 51, 56);
                centeredAt(graphics, Component.translatable("screen.astral_industries.output"), 125, 56);
            }
            case PRESSURE_CONTROLLER -> centered(graphics,
                    Component.translatable(menu.work() > 0 ? "screen.astral_industries.habitat_pressurized"
                            : "screen.astral_industries.habitat_leaking"), 32);
            case ALLOY_SMELTER -> {
                centered(graphics, Component.translatable("screen.astral_industries.progress", menu.progressPercent()), 24);
                centeredAt(graphics, Component.translatable("screen.astral_industries.input"), 31, 56);
                centeredAt(graphics, Component.translatable("screen.astral_industries.additive"), 82, 56);
                centeredAt(graphics, Component.translatable("screen.astral_industries.output"), 133, 56);
            }
            case ANTIMATTER_SYNTHESIZER -> {
                centered(graphics, Component.translatable("screen.astral_industries.progress", menu.progressPercent()), 20);
                centered(graphics, Component.translatable("screen.astral_industries.synthesis_"
                        + menu.synthesisLink().name().toLowerCase(Locale.ROOT)), 30);
                centeredAt(graphics, Component.translatable("screen.astral_industries.synthesis_crystal"), 31, 58);
                centeredAt(graphics, Component.translatable("screen.astral_industries.synthesis_capsule"), 82, 58);
                centeredAt(graphics, Component.translatable("screen.astral_industries.output"), 133, 58);
                centered(graphics, Component.translatable("screen.astral_industries.synthesis_rate",
                        AntimatterSynthesisRecipe.FE_PER_TICK), 89);
            }
            case DARK_ENERGY_RECEIVER -> {
                centered(graphics, Component.translatable("screen.astral_industries.progress", menu.progressPercent()), 20);
                centered(graphics, Component.translatable("screen.astral_industries.dark_energy_"
                        + menu.darkEnergyLink().name().toLowerCase(Locale.ROOT)), 30);
                centeredAt(graphics, Component.translatable("screen.astral_industries.input"), 51, 56);
                centeredAt(graphics, Component.translatable("screen.astral_industries.output"), 125, 56);
                centered(graphics, Component.translatable("screen.astral_industries.dark_energy_rate",
                        DarkEnergyExtractionRecipe.FE_PER_TICK), 89);
            }
            case BATTERY, DARK_ENERGY_BATTERY, ORBITAL_RECEIVER -> { }
        }
    }

    private void centered(GuiGraphicsExtractor graphics, Component text, int y) {
        centeredAt(graphics, text, imageWidth / 2, y);
    }

    private void centeredAt(GuiGraphicsExtractor graphics, Component text, int x, int y) {
        graphics.text(font, text, x - font.width(text) / 2, y, 0xffdcecf6, false);
    }

    private void label(GuiGraphicsExtractor graphics, String key, int x, int y) {
        graphics.text(font, Component.translatable("screen.astral_industries." + key), x, y, 0xffdcecf6, false);
    }
}
