package dev.astralindustries.eventide;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
public final class EventidePartItem extends Item {
    public EventidePartItem(Properties p){super(p);}
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,TooltipDisplay display,Consumer<Component> text,TooltipFlag flag){
        text.accept(Component.translatable("tooltip.astral_industries.eventide_part_personal"));
        text.accept(Component.translatable("tooltip.astral_industries.eventide_part_recovery"));
    }
}