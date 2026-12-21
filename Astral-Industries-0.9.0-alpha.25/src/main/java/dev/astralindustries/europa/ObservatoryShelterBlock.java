package dev.astralindustries.europa;

import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** Sealed-room scan (0 FE): a bounded flood-fill of closed air cells marks players inside the
 *  Observatory dry room as habitat-protected (MoonSurvival.replenishInHabitat). If the seal fails
 *  (an open door reaches the scan edge) the protection simply lapses until the room is sealed again. */
public final class ObservatoryShelterBlock extends Block implements EntityBlock {
    public ObservatoryShelterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelterEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, st, be) -> {
            if (be instanceof ShelterEntity shelter) shelter.tick();
        };
    }

    public static final class ShelterEntity extends BlockEntity {
        public ShelterEntity(BlockPos pos, BlockState state) {
            super(Machines.OBSERVATORY_SHELTER_ENTITY.get(), pos, state);
        }

        void tick() {
            if (level == null || level.isClientSide() || !(level instanceof ServerLevel server)) return;
            if (server.getGameTime() % 20L != 0) return;
            scan(server);
        }

        /** Runs one sealed-room verification (public so GameTests can drive it deterministically). */
        public void scan(ServerLevel server) {
            Set<BlockPos> air = sealedAirCells();
            if (air == null) return; // seal failed: protection lapses with the scan window
            for (ServerPlayer player : server.players()) {
                BlockPos feet = player.blockPosition();
                if (air.contains(feet) && air.contains(feet.above())) MoonSurvival.markShelterProtected(player);
            }
        }

        /** Open airlock doors/hatches count as passages (a path to the walkway breaks the seal). */
        private static boolean passable(Level lvl, BlockPos p) {
            BlockState s = lvl.getBlockState(p);
            if (s.isAir()) return true;
            if (s.getBlock() instanceof AirlockDoorBlock && s.getValue(AirlockDoorBlock.OPEN)) return true;
            return s.getBlock() instanceof AirlockHatchBlock && s.getValue(AirlockHatchBlock.OPEN);
        }

        /** Bounded flood-fill from the sensor's neighbors; null when the air region leaks to the scan edge. */
        Set<BlockPos> sealedAirCells() {
            BlockPos center = getBlockPos();
            int minX = center.getX() - 4, maxX = center.getX() + 4;
            int minY = center.getY() - 3, maxY = center.getY() + 2;
            int minZ = center.getZ() - 4, maxZ = center.getZ() + 4;
            Set<BlockPos> visited = new HashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>();
            for (Direction d : Direction.values()) {
                BlockPos n = center.relative(d);
                if (passable(level, n)) queue.add(n);
            }
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                if (!visited.add(p)) continue;
                if (p.getX() <= minX || p.getX() >= maxX || p.getY() <= minY || p.getY() >= maxY
                        || p.getZ() <= minZ || p.getZ() >= maxZ) return null;
                if (visited.size() > 128) return null;
                for (Direction d : Direction.values()) {
                    BlockPos n = p.relative(d);
                    if (n.getX() < minX || n.getX() > maxX || n.getY() < minY || n.getY() > maxY
                            || n.getZ() < minZ || n.getZ() > maxZ) continue;
                    if (passable(level, n)) queue.add(n);
                }
            }
            return visited;
        }
    }
}
