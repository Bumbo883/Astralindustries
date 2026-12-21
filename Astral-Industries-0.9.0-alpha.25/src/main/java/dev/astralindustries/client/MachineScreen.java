package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.AntimatterSynthesisRecipe;
import dev.astralindustries.industrial.MachineEntity.Kind;
import dev.astralindustries.industrial.MachineMenu;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int WIDTH = 240;
    private static final int HEIGHT = 230;
    private static final int TEXTURE_WIDTH = 480;
    private static final int TEXTURE_HEIGHT = 444;
    private static final int INVENTORY_TOP = 132;
    private static final int MACHINE_CENTER = 160;
    private static final int MACHINE_TEXT_WIDTH = 130;
    private static final int TEXT_COLOR = 0xffdcecf6;
    private static final int TITLE_COLOR = 0xff25231f;
    private static final int AMBER = 0xfff2be62;
    private static final int CYAN = 0xff52d5e8;
    private static final int VIOLET = 0xffc68aff;

    private final Identifier background;
    private final int accentColor;
    private final ItemStack machineIllustration;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        inventoryLabelX = MachineMenu.PLAYER_INVENTORY_X - 1;
        inventoryLabelY = 137;

        String texture = switch (menu.kind()) {
            case GENERATOR -> "generator";
            case BATTERY -> "battery";
            case PRESS, OIL_PUMP, OIL_REFINERY -> "press";
            case ALLOY_SMELTER, AEROSPACE_FORGE -> "smelter";
            case OXYGENATOR -> "oxygenator";
            case PRESSURE_CONTROLLER -> "pressure";
            case ORBITAL_RECEIVER -> title.equals(Machines.DYSON_RECEIVER.get().getName()) ? "dyson" : "orbital";
            case ORBITAL_REFINER -> "orbital";
            case ANTIMATTER_SYNTHESIZER -> "synthesizer";
            case DARK_ENERGY_BATTERY -> "dark_battery";
            case DARK_ENERGY_RECEIVER -> "dark_receiver";
        };
        background = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "textures/gui/machine_" + texture + ".png");
        accentColor = switch (menu.kind()) {
            case ANTIMATTER_SYNTHESIZER, DARK_ENERGY_BATTERY, DARK_ENERGY_RECEIVER -> VIOLET;
            case GENERATOR, PRESS, ALLOY_SMELTER, AEROSPACE_FORGE, OIL_PUMP, OIL_REFINERY -> AMBER;
            default -> texture.equals("dyson") ? VIOLET : CYAN;
        };
        machineIllustration = switch (menu.kind()) {
            case OIL_PUMP -> new ItemStack(Machines.OIL_PUMP.get());
            case OIL_REFINERY -> new ItemStack(Machines.OIL_REFINERY.get());
            default -> ItemStack.EMPTY;
        };
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.MENU.get(), MachineScreen::new);
    }

    @Override public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftPos, topPos);
        int textureInventoryTop = INVENTORY_TOP * 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, 0, 0, 0,
                WIDTH, INVENTORY_TOP, TEXTURE_WIDTH, textureInventoryTop, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, INVENTORY_TOP, 0, textureInventoryTop,
                WIDTH, HEIGHT - INVENTORY_TOP, TEXTURE_WIDTH, TEXTURE_HEIGHT - textureInventoryTop,
                TEXTURE_WIDTH, TEXTURE_HEIGHT);

        if (!machineIllustration.isEmpty()) {
            graphics.fill(10, 21, 85, 101, 0xff171a22);
            graphics.pose().pushMatrix();
            graphics.pose().translate(24, 37);
            graphics.pose().scale(3);
            graphics.item(machineIllustration, 0, 0);
            graphics.pose().popMatrix();
        }

        int outputIndex = menu.processesRecipes() ? menu.inputSlotCount() : -1;
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            graphics.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, i == outputIndex ? accentColor : 0xff485664);
            graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xff0f1319);
            graphics.fill(slot.x, slot.y + 15, slot.x + 16, slot.y + 16, 0xff283441);
        }
        graphics.pose().popMatrix();
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        centered(graphics, title, WIDTH / 2, 4, 152, TITLE_COLOR);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);

        int energy = menu.energy();
        int capacity = menu.capacity();
        int energyWidth = (int) (216L * energy / capacity);
        centered(graphics, label("energy", energy, capacity), WIDTH / 2, 107, 216, TEXT_COLOR);
        bar(graphics, 12, 117, 216, energyWidth, 4);

        if (menu.processesRecipes()) {
            processPanel(graphics);
        } else {
            switch (menu.kind()) {
                case GENERATOR -> {
                    status(graphics, label("burn", menu.work()), 27, TEXT_COLOR);
                    slotLabel(graphics, 0, "fuel", 130);
                }
                case PRESSURE_CONTROLLER -> {
                    boolean pressurized = menu.work() > 0;
                    status(graphics, label(pressurized ? "habitat_pressurized" : "habitat_leaking"),
                            55, pressurized ? CYAN : AMBER);
                    bar(graphics, 116, 70, 88, pressurized ? 88 : 0, 4);
                }
                case BATTERY, DARK_ENERGY_BATTERY, ORBITAL_RECEIVER -> {
                    int energyPercent = (int) (100L * energy / capacity);
                    status(graphics, Component.literal(energyPercent + "%"), 47, accentColor);
                    bar(graphics, 116, 65, 88, 88 * energyPercent / 100, 8);
                }
                default -> { }
            }
        }
    }

    private void processPanel(GuiGraphicsExtractor graphics) {
        int progress = menu.progressPercent();
        status(graphics, label("progress", progress), 25, TEXT_COLOR);
        bar(graphics, 98, 36, 124, 124 * progress / 100, 4);

        int inputs = menu.inputSlotCount();
        int slotLabelWidth = inputs == 2 ? 47 : 70;
        slotLabel(graphics, 0, menu.kind() == Kind.ANTIMATTER_SYNTHESIZER ? "synthesis_crystal" : "input", slotLabelWidth);
        if (inputs == 2) {
            slotLabel(graphics, 1, menu.kind() == Kind.ANTIMATTER_SYNTHESIZER ? "synthesis_capsule" : "additive", slotLabelWidth);
        }
        slotLabel(graphics, inputs, "output", slotLabelWidth);
        Slot output = menu.getSlot(inputs);
        int arrowCenter = (menu.getSlot(inputs - 1).x + 16 + output.x) / 2;
        centered(graphics, Component.literal("→"), arrowCenter, output.y + 4, 18, progress > 0 ? accentColor : TEXT_COLOR);

        switch (menu.kind()) {
            case OIL_PUMP, OIL_REFINERY, ALLOY_SMELTER -> {
                if (menu.kind() != Kind.OIL_PUMP) {
                    status(graphics, label("fluid_input", menu.fluidInput(), menu.fluidCapacity()), 80, TEXT_COLOR);
                }
                status(graphics, label("fluid_output", menu.fluidOutput(), menu.fluidCapacity()), 91, accentColor);
            }
            case ANTIMATTER_SYNTHESIZER -> {
                status(graphics, linkLabel("synthesis_", menu.synthesisLink()), 80, accentColor);
                status(graphics, label("synthesis_rate", AntimatterSynthesisRecipe.FE_PER_TICK), 91, TEXT_COLOR);
            }
            case DARK_ENERGY_RECEIVER -> {
                status(graphics, linkLabel("dark_energy_", menu.darkEnergyLink()), 80, accentColor);
                status(graphics, label("dark_energy_rate", menu.darkEnergyPairs()), 91, TEXT_COLOR);
            }
            case ORBITAL_REFINER -> {
                FlightSite site = minecraft.level == null ? null : FlightSite.at(minecraft.level);
                if (site == null || !site.isStation()) {
                    status(graphics, label("refiner_station_only"), 85, AMBER);
                }
            }
            default -> { }
        }
    }

    private void slotLabel(GuiGraphicsExtractor graphics, int index, String key, int width) {
        Slot slot = menu.getSlot(index);
        centered(graphics, label(key), slot.x + 8, slot.y + 20, width, TEXT_COLOR);
    }

    private void status(GuiGraphicsExtractor graphics, Component text, int y, int color) {
        centered(graphics, text, MACHINE_CENTER, y, MACHINE_TEXT_WIDTH, color);
    }

    private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int maxWidth, int color) {
        int width = font.width(text);
        if (width <= maxWidth) {
            graphics.text(font, text, x - width / 2, y, color, false);
            return;
        }

        float scale = maxWidth / (float) width;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x - maxWidth / 2f, y + (1 - scale) * font.lineHeight / 2);
        graphics.pose().scale(scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    private void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int value, int height) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xff3a4855);
        graphics.fill(x, y, x + width, y + height, 0xff0d1218);
        int fill = Mth.clamp(value, 0, width);
        if (fill > 0) {
            graphics.fill(x, y, x + fill, y + height, accentColor);
        }
    }

    private static Component linkLabel(String prefix, Enum<?> link) {
        return label(prefix + link.name().toLowerCase(Locale.ROOT));
    }

    private static Component label(String key, Object... arguments) {
        return Component.translatable("screen.astral_industries." + key, arguments);
    }
}
