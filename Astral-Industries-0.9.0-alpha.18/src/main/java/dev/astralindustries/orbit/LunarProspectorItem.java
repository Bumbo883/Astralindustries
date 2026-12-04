package dev.astralindustries.orbit;

import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class LunarProspectorItem extends Item {
    public LunarProspectorItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (!OrbitalProgress.hasSatellite(player)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_no_satellite"));
                return InteractionResult.FAIL;
            }
            if (!MoonSurvival.isMoon(level)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_moon_only"));
                return InteractionResult.FAIL;
            }
            int iron = 0, crystal = 0, ice = 0;
            double nearestIronDistance = Double.MAX_VALUE, nearestCrystalDistance = Double.MAX_VALUE, nearestIceDistance = Double.MAX_VALUE;
            BlockPos nearestIron = null, nearestCrystal = null, nearestIce = null;
            BlockPos origin = player.blockPosition();
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
                for (int y = -12; y <= 12; y++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (!level.hasChunkAt(pos)) continue;
                    var block = level.getBlockState(pos).getBlock();
                    double distance = pos.distSqr(origin);
                    if (block == Machines.LUNAR_IRON_ORE.get()) {
                        iron++;
                        if (distance < nearestIronDistance) { nearestIronDistance = distance; nearestIron = pos.immutable(); }
                    } else if (block == Machines.LUNAR_CRYSTAL_ORE.get()) {
                        crystal++;
                        if (distance < nearestCrystalDistance) { nearestCrystalDistance = distance; nearestCrystal = pos.immutable(); }
                    } else if (block == Machines.LUNAR_ICE_ORE.get()) {
                        ice++;
                        if (distance < nearestIceDistance) { nearestIceDistance = distance; nearestIce = pos.immutable(); }
                    }
                }
            }
            OrbitalProgress.recordSurvey(player);
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_iron",
                    iron, coordinates(nearestIron)));
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_crystal",
                    crystal, coordinates(nearestCrystal)));
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_ice",
                    ice, coordinates(nearestIce)));
            player.getCooldowns().addCooldown(stack, 100);
        }
        return InteractionResult.SUCCESS;
    }

    private static String coordinates(BlockPos pos) {
        return pos == null ? "—" : pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flags) {
        tooltip.accept(Component.translatable("tooltip.astral_industries.prospector"));
        tooltip.accept(Component.translatable("tooltip.astral_industries.prospector_radius"));
    }
}
