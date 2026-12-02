package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketAssemblyMenu;
import dev.astralindustries.rocket.RocketAssemblyRecipe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketAssemblyScreen extends AbstractContainerScreen<RocketAssemblyMenu> {
    public RocketAssemblyScreen(RocketAssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 246, 218);
        inventoryLabelX = 43;
        inventoryLabelY = 124;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.ROCKET_ASSEMBLY_MENU.get(), RocketAssemblyScreen::new);
    }

    @Override protected void init() {
        super.init();
        for (RocketAssemblyRecipe recipe : RocketAssemblyRecipe.values()) {
            addRenderableWidget(Button.builder(recipe.label(), button -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, recipe.ordinal());
            }).bounds(leftPos + 9, topPos + 23 + 15 * recipe.ordinal(), 63, 14).build());
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        rect(g, 0, 0, 246, 218, 0xff597080);
        rect(g, 1, 1, 245, 217, 0xff182733);
        rect(g, 5, 5, 241, 19, 0xff24384a);
        rect(g, 78, 21, 239, 117, 0xff10202b);
        int y = 23 + 15 * menu.selected().ordinal();
        rect(g, 5, y + 1, 7, y + 13, 0xff64dfd3);

        // The central column is the fuselage; additional components sit on its two sides.
        rect(g, 119, 22, 130, 109, 0xff466477);
        rect(g, 110, 36, 139, 103, 0xff466477);
        rect(g, 104, 47, 145, 96, 0xff335367);
        rect(g, 93, 69, 156, 99, 0xff335367);
        rect(g, 113, 103, 136, 112, 0xff335367);
        rect(g, 170, 69, 184, 71, 0xff73dcca);
        rect(g, 180, 66, 183, 74, 0xff73dcca);

        for (Slot slot : menu.slots) {
            int color = slot.index == RocketAssemblyMenu.RESULT_SLOT ? 0xff53d7bd : 0xff526a7a;
            rect(g, slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, color);
            rect(g, slot.x, slot.y, slot.x + 16, slot.y + 16, 0xff101820);
        }

        super.extractContents(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < RocketAssemblyMenu.RESULT_SLOT; i++) {
            Slot slot = menu.getSlot(i);
            if (slot.hasItem()) continue;
            var expected = menu.selected().requirement(i);
            if (expected.isEmpty()) continue;
            int x = leftPos + slot.x;
            int posY = topPos + slot.y;
            g.fakeItem(expected, x, posY);
            g.fill(x, posY, x + 16, posY + 16, 0x6a101820);
            g.itemDecorations(font, expected, x, posY);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= posY && mouseY < posY + 16) {
                g.setTooltipForNextFrame(font, expected, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int white = 0xffeef6fa;
        g.text(font, title, 8, 8, white, false);
        Component level = text("level", menu.benchLevel());
        g.text(font, level, 238 - font.width(level), 8, 0xff80d7d6, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, white, false);
        int required = menu.selected().benchLevel();
        Component requirement = text("required", required);
        g.text(font, requirement, 233 - font.width(requirement), 104,
                menu.benchLevel() >= required ? white : 0xffffb766, false);
    }

    private void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        g.fill(leftPos + x1, topPos + y1, leftPos + x2, topPos + y2, color);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.assembly." + key, args);
    }
}
