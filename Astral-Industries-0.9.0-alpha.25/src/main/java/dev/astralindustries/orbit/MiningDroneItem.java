package dev.astralindustries.orbit;

import dev.astralindustries.moon.MoonSurvival;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;

public final class MiningDroneItem extends BlockItem {
    public MiningDroneItem(net.minecraft.world.level.block.Block block, Properties properties) {
        super(block, properties);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player != null && !context.getLevel().isClientSide()) {
            if (!OrbitalProgress.hasSatellite(player)) {
                if (!context.getLevel().isClientSide()) player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_no_satellite"));
                return InteractionResult.FAIL;
            }
            if (!OrbitalProgress.hasSurveyed(player)) {
                if (!context.getLevel().isClientSide()) player.sendOverlayMessage(Component.translatable("message.astral_industries.drone_survey_required"));
                return InteractionResult.FAIL;
            }
            if (!MoonSurvival.isMoon(context.getLevel())) {
                if (!context.getLevel().isClientSide()) player.sendOverlayMessage(Component.translatable("message.astral_industries.drone_moon_only"));
                return InteractionResult.FAIL;
            }
        }
        return super.useOn(context);
    }
}
