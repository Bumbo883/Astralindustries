package dev.astralindustries.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class ConsoleButton extends Button {
    private final int accent;

    ConsoleButton(int x, int y, int width, int height, Component label, OnPress action, int accent) {
        super(x, y, width, height, label, action, DEFAULT_NARRATION);
        this.accent = accent;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int right = x + getWidth();
        int bottom = y + getHeight();
        boolean focus = active && isHoveredOrFocused();
        graphics.fill(x, y, right, bottom, focus ? accent : 0xff3f5056);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1,
                focus ? 0xff2a4148 : active ? 0xff243138 : 0xff141f25);
        if (getHeight() >= 16) {
            graphics.fill(x + 2, bottom - 3, x + 5, bottom - 2, active ? accent : 0xff526367);
        }
        int ink = active ? 0xffedf3ed : 0xffa2aeb0;
        extractScrollingStringOverContents(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE),
                getMessage().copy().withColor(ink), TEXT_MARGIN);
    }
}
