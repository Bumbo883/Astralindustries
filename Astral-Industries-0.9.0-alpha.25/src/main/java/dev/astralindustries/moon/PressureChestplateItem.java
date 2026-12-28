package dev.astralindustries.moon;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Presentation only: both chestplates retain their original armor properties and recipes. */
public final class PressureChestplateItem extends Item {
    private final boolean thermal;
    public PressureChestplateItem(Properties properties, boolean thermal) {
        super(properties);
        this.thermal=thermal;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flags) {
        super.appendHoverText(stack,context,display,tooltip,flags);
        tooltip.accept(Component.translatable(thermal
                ? "tooltip.astral_industries.pressurized_thermal_role"
                : "tooltip.astral_industries.reinforced_pressure_role").withStyle(ChatFormatting.AQUA));
        if(thermal) tooltip.accept(Component.translatable("tooltip.astral_industries.abyssal_conversion_warning").withStyle(ChatFormatting.YELLOW));
    }
}