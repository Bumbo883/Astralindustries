package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class IndustrialItemTooltips {
    private IndustrialItemTooltips() {}

    @SubscribeEvent
    public static void addStorageTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (stack.is(Machines.BATTERY.get().asItem()) || stack.is(Machines.DARK_ENERGY_BATTERY.get().asItem())) {
            // Report the saved charge, not a client-side estimate of server-configured capacity.
            int charge = Math.max(0, stack.getOrDefault(Machines.BATTERY_ENERGY.get(), 0));
            event.getToolTip().add(Component.translatable("tooltip.astral_industries.battery_energy", charge)
                    .withStyle(ChatFormatting.AQUA));
        }
        int capacity = stack.is(FluidNetwork.TANK.get().asItem()) ? FluidTankEntity.CAPACITY
                : stack.is(FluidNetwork.REINFORCED_TANK.get().asItem()) ? FluidTankEntity.REINFORCED_CAPACITY : 0;
        if (capacity == 0) return;
        var template = stack.get(FluidNetwork.TANK_CONTENTS.get());
        var fluid = template == null ? net.neoforged.neoforge.fluids.FluidStack.EMPTY : template.create();
        var line = fluid.isEmpty()
                ? Component.translatable("tooltip.astral_industries.tank_item_empty", capacity)
                : Component.translatable("tooltip.astral_industries.tank_item_contents", fluid.getHoverName(),
                        fluid.getAmount(), capacity);
        event.getToolTip().add(line.withStyle(ChatFormatting.AQUA));
    }
}
