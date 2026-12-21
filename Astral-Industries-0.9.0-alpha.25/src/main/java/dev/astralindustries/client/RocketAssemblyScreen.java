package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketAssemblyMenu;
import dev.astralindustries.rocket.RocketAssemblyRecipe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketAssemblyScreen extends LaunchConsoleScreen<RocketAssemblyMenu> {
    public RocketAssemblyScreen(RocketAssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 224, "rocket_assembly");
    }

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(Machines.ROCKET_ASSEMBLY_MENU.get(), RocketAssemblyScreen::new);
    }

    @Override protected void init() {
        super.init();
        recipeButton(107, -1, "‹");
        recipeButton(134, 1, "›");
    }

    private void recipeButton(int x, int step, String arrow) {
        addRenderableWidget(new ConsoleButton(leftPos + x, topPos + 82, 18, 15, Component.literal(arrow),
                b -> buttonAction(Math.floorMod(menu.selected().ordinal() + step, RocketAssemblyRecipe.values().length)), CYAN));
    }

    @Override public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContents(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < RocketAssemblyMenu.RESULT_SLOT; i++) {
            var slot = menu.getSlot(i);
            var expected = menu.selected().requirement(i);
            if (slot.hasItem() || expected.isEmpty()) continue;
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fakeItem(expected, x, y);
            g.fill(x, y, x + 16, y + 16, 0x40101820);
            g.itemDecorations(font, expected, x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16)
                g.setTooltipForNextFrame(font, expected, mouseX, mouseY);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
        g.text(font, title, 48, 7, WHITE, false);
        g.centeredText(font, text("level", menu.benchLevel()), 253, 7, CYAN);
        g.text(font, text("components"), 172, 22, INK, false);
        g.centeredText(font, menu.selected().label(), 130, 66, CYAN);
        g.text(font, text("required", menu.selected().benchLevel()), 30, 109, INK, false);
        int supplied = 0;
        int total = 0;
        for (int i = 0; i < RocketAssemblyMenu.RESULT_SLOT; i++) {
            var need = menu.selected().requirement(i);
            if (need.isEmpty()) continue;
            total += need.getCount();
            var actual = menu.getSlot(i).getItem();
            if (actual.is(need.getItem())) supplied += Math.min(actual.getCount(), need.getCount());
        }
        g.fill(18, 123, 18 + 135 * supplied / Math.max(1, total), 127, CYAN);
        g.text(font, Component.literal(supplied + "/" + total), 161, 119, CYAN, false);
        g.text(font, text("result"), 212, 116, WHITE, false);
        inventoryLabel(g);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.astral_industries.assembly." + key, args);
    }
}
