package dev.astralindustries.industrial;

import dev.astralindustries.orbit.OrbitalLogistics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class OilProspectorItem extends Item {
    public OilProspectorItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!server.dimension().equals(Level.OVERWORLD)) {
            player.sendOverlayMessage(message("earth_only"));
            return InteractionResult.FAIL;
        }
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 100);
        var logistics = OrbitalLogistics.get(server);
        logistics.update(OrbitalLogistics.clock(server));
        int tier = player.isShiftKeyDown() ? logistics.oilSurveyTier() : 0;
        if (player.isShiftKeyDown() && tier == 0) {
            player.sendOverlayMessage(message("no_satellite"));
            return InteractionResult.FAIL;
        }

        BlockPos origin = player.blockPosition();
        int cellX = Math.floorDiv(origin.getX(), OilFieldFeature.REGION_SIZE);
        int cellZ = Math.floorDiv(origin.getZ(), OilFieldFeature.REGION_SIZE);
        var border = server.getWorldBorder();
        BlockPos closest = null;
        OilFieldFeature.Field candidate = null;
        double minimum = Double.MAX_VALUE;
        for (int x = cellX - 1; x <= cellX + 1; x++) {
            for (int z = cellZ - 1; z <= cellZ + 1; z++) {
                var field = OilFieldFeature.fieldAt(server.getSeed(), x, z);
                var center = new BlockPos(field.x(), 0, field.z());
                if (!border.isWithinBounds(center) || field.distanceSquared(origin) >= minimum) continue;
                if (tier > 0 && !level.hasChunkAt(center)) {
                    candidate = field;
                    minimum = field.distanceSquared(origin);
                    continue;
                }
                if (tier == 0 && field.distanceSquared(origin) > OilFieldFeature.LOCAL_RANGE * OilFieldFeature.LOCAL_RANGE) continue;
                BlockPos deposit = field.findDeposit(level, origin);
                if (deposit != null) {
                    closest = deposit;
                    candidate = field;
                    minimum = field.distanceSquared(origin);
                }
            }
        }
        if (candidate == null) {
            player.sendSystemMessage(message(tier == 0 ? "local_empty" : "orbital_empty"));
        } else if (tier == 0) {
            player.sendSystemMessage(message("local", closest.getX(), closest.getY(), closest.getZ()));
        } else {
            int resolution = switch (tier) { case 1 -> 64; case 2 -> 32; default -> 16; };
            int x = Math.floorDiv(candidate.x(), resolution) * resolution;
            int z = Math.floorDiv(candidate.z(), resolution) * resolution;
            int estimate = candidate.estimatedCanisters();
            int uncertainty = tier == 1 ? 20 : tier == 2 ? 12 : 6;
            player.sendSystemMessage(message("orbital", tier, x, x + resolution - 1, z, z + resolution - 1,
                    Math.max(1, estimate - uncertainty), estimate + uncertainty));
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip,
            net.minecraft.world.item.TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.astral_industries.oil_prospector"));
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("message.astral_industries.oil_" + key, args);
    }
}
