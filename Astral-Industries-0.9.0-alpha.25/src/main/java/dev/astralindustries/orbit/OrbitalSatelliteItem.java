package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

public final class OrbitalSatelliteItem extends Item {
    public OrbitalSatelliteItem(Properties properties) { super(properties); }

    @Override public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var player = context.getPlayer();
        if (player == null || !level.getBlockState(context.getClickedPos()).is(Machines.ROCKET_LAUNCH_PAD.get())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.cargo_use_console"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flags) {
        tooltip.accept(Component.translatable("tooltip.astral_industries.satellite_launch"));
    }
}
