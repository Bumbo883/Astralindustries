package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

abstract class LaunchConsoleScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    protected static final int WHITE = 0xfff3eee1;
    protected static final int CYAN = 0xff56ece8;
    protected static final int AMBER = 0xffffbf54;
    protected static final int INK = 0xff17252a;
    private final Identifier backdrop;

    LaunchConsoleScreen(M menu, Inventory inventory, Component title, int height, String texture) {
        super(menu, inventory, title, 292, height);
        backdrop = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "textures/gui/" + texture + ".png");
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.blit(RenderPipelines.GUI_TEXTURED, backdrop, leftPos, topPos, 0, 0,
                imageWidth, imageHeight, imageWidth * 2, imageHeight * 2, imageWidth * 2, imageHeight * 2);
        for (var slot : menu.slots) {
            rect(g, slot.x - 1, slot.y - 1, 18, 18, 0xff889490);
            rect(g, slot.x, slot.y, 16, 16, 0xff273237);
        }
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    protected final void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(leftPos + x, topPos + y, leftPos + x + w, topPos + y + h, color);
    }

    protected final void buttonAction(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    protected final void wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
        for (var line : font.split(text, width)) {
            g.text(font, line, x, y, color, false);
            y += font.lineHeight;
        }
    }

    protected final void inventoryLabel(GuiGraphicsExtractor g) {
        g.text(font, playerInventoryTitle, 13, 145, WHITE, false);
    }

    protected final void gauge(GuiGraphicsExtractor g, int x, int y, int width, int height, int units, int max, int color) {
        g.fill(x, y, x + width, y + height, 0xff101920);
        if (max > 0 && units > 0) {
            g.fill(x, y, x + width * Math.min(units, max) / max, y + height, color);
        }
    }
}
