package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Fixed relative layout of the Europa airlock, built by the fissure feature. All offsets are relative to the panel block. */
final class AirlockSupport {
    private AirlockSupport() {}

    /** Scans a small box around the origin for the airlock panel block entity. Interaction-time only. */
    static AirlockPanelEntity findPanel(Level level, BlockPos origin) {
        for (int dy = -3; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    if (level.getBlockEntity(origin.offset(dx, dy, dz)) instanceof AirlockPanelEntity panel) return panel;
                }
        return null;
    }
}
