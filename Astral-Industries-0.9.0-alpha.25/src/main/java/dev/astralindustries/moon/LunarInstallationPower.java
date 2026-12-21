package dev.astralindustries.moon;

import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.orbit.LunarInstallationData;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Shared stance for dome (T4) / mining (T5) panel restoration: the player sneak-uses the
 * prospector at the structure with a charged player-installed battery next to the panel
 * (searched in a small box around the player — loaded chunks only, never forced). The FE
 * cost is paid exactly once per installation; afterwards anyone consults it for free.
 * Insufficient charge consumes nothing.
 */
public final class LunarInstallationPower {
    public static final int DOME_COST_FE = 1_000;
    public static final int MINING_COST_FE = 2_500;

    private LunarInstallationPower() {}

    /** Installation key from a structure start: dimension + structure id + bounding-box minimum. */
    public static String keyFor(ServerLevel level, String structureId,
                                  net.minecraft.world.level.levelgen.structure.StructureStart start) {
        var box = start.getBoundingBox();
        return structureId + "@" + level.dimension().identifier() + ":" + box.minX() + "," + box.minY() + "," + box.minZ();
    }

    /**
     * Attempts restoration of one installation. Returns true when the installation is
     * restored (just powered, or already was — consultation is free for later players).
     */
    public static boolean tryRestore(ServerLevel level, Player player, String key, BlockPos center, int costFe,
                                     OrbitalProgress.LunarObjective objective) {
        // Moon-only is enforced at the entrypoints (prospector use is Moon-gated), so a
        // player-placed template outside the Moon never completes objectives.
        if (!tryPower(level, player, key, center, costFe)) return false;
        LunarObjectiveEvents.completeIfNew(player, objective);
        return true;
    }

    public static boolean tryPower(ServerLevel level, Player player, String key, BlockPos center, int costFe) {
        var data = LunarInstallationData.get(level);
        if (data.isRestored(key)) return true;
        MachineEntity battery = findChargedBattery(level, center, costFe);
        if (battery == null) {
            player.sendOverlayMessage(Component.translatable(
                    "message.astral_industries.lunar_installation_needs_fe", costFe));
            return false;
        }
        if (!extract(battery, costFe)) return false;
        data.markRestored(key);
        return true;
    }

    private static MachineEntity findChargedBattery(ServerLevel level, BlockPos center, int costFe) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) continue;
                    if (level.getBlockEntity(pos) instanceof MachineEntity machine
                            && machine.kind() == MachineEntity.Kind.BATTERY
                            && machine.energy().getAmountAsInt() >= costFe) {
                        return machine;
                    }
                }
            }
        }
        return null;
    }

    private static boolean extract(MachineEntity battery, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = 0;
            while (extracted < amount) {
                int moved = battery.energy().extract(amount - extracted, tx);
                if (moved <= 0) break;
                extracted += moved;
            }
            if (extracted < amount) return false;
            tx.commit();
            return true;
        }
    }

    // Approved-template panel cells (template-local): dome pump-lab copper consoles and the
    // mining hall console row. Other copper decoration stays far from these cells.
    public static final int[][] DOME_PANELS = {{8, 1, 13}, {9, 1, 13}};
    public static final int[][] MINING_PANELS = {{15, 1, 6}, {18, 1, 6}, {21, 1, 6}};

    /**
     * World positions of template-local panel cells for a structure start, using the first
     * pool piece's rotation and bounding box (vanilla rotation normalized to the box minimum).
     */
    public static java.util.List<BlockPos> panelWorldPositions(
            net.minecraft.world.level.levelgen.structure.StructureStart start, int[][] locals,
            int sizeX, int sizeZ) {
        var result = new java.util.ArrayList<BlockPos>();
        for (var piece : start.getPieces()) {
            if (piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool) {
                var box = pool.getBoundingBox();
                for (int[] local : locals) {
                    result.add(toWorld(box, pool.getRotation(), sizeX, sizeZ, local));
                }
                return result;
            }
        }
        return result;
    }

    static BlockPos toWorld(net.minecraft.world.level.levelgen.structure.BoundingBox box,
                            net.minecraft.world.level.block.Rotation rotation, int sizeX, int sizeZ, int[] local) {
        int x = local[0], y = local[1], z = local[2];
        int[] offset = switch (rotation) {
            case CLOCKWISE_90 -> new int[]{sizeZ - 1 - z, x};
            case CLOCKWISE_180 -> new int[]{sizeX - 1 - x, sizeZ - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, sizeX - 1 - x};
            default -> new int[]{x, z};
        };
        return new BlockPos(box.minX() + offset[0], box.minY() + y, box.minZ() + offset[1]);
    }

    /**
     * Nearest verified panel cell (actual copper block in a loaded chunk) within a short
     * deliberate proximity of {@code near}, or null when the player is not at the panel.
     * Proximity: Chebyshev horizontal ≤3 and vertical ≤2 from the panel cell.
     */
    public static BlockPos nearestPanel(ServerLevel level,
                                        net.minecraft.world.level.levelgen.structure.StructureStart start,
                                        BlockPos near, int[][] locals, int sizeX, int sizeZ) {
        BlockPos best = null;
        long bestDist = Long.MAX_VALUE;
        for (BlockPos panel : panelWorldPositions(start, locals, sizeX, sizeZ)) {
            if (!level.hasChunkAt(panel)) continue;
            if (!level.getBlockState(panel).is(net.minecraft.world.level.block.Blocks.COPPER_BLOCK)) continue;
            int dx = Math.abs(near.getX() - panel.getX());
            int dz = Math.abs(near.getZ() - panel.getZ());
            int dy = Math.abs(near.getY() - panel.getY());
            if (dx > 3 || dz > 3 || dy > 2) continue;
            long dist = (long) dx * dx + (long) dz * dz + (long) dy * dy;
            if (dist < bestDist) {
                bestDist = dist;
                best = panel;
            }
        }
        return best;
    }

    /** Battery block type placed by players next to a panel (template panels themselves are plain copper). */
    public static boolean isBattery(BlockPos pos, ServerLevel level) {
        return level.getBlockState(pos).is(Machines.BATTERY.get());
    }
}
