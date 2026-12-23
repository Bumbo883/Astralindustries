package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LunarAlienSpawns {
    @SubscribeEvent
    public static void register(RegisterSpawnPlacementsEvent event) {
        event.register(Machines.LUNAR_ALIEN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> MoonSurvival.isMoon(level.getLevel())
                        && level.getBrightness(LightLayer.BLOCK, pos) < 8
                        && (reason != EntitySpawnReason.NATURAL
                                || (level.getLevel().hasChunkAt(pos) && isAtSurface(level, pos) && hasCapacity(level.getLevel(), pos))),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    /** True when the position is at (or above) the real motion-blocking surface heightmap. */
    public static boolean isAtSurface(LevelReader level, BlockPos pos) {
        return pos.getY() >= level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).getY();
    }

    // Cap natural spawns only: existing aliens are never removed, and commands,
    // eggs and structure encounters retain their original behaviour.
    public static final int LOCAL_LIMIT = 2, REGION_LIMIT = 7;
    public static boolean hasCapacity(ServerLevel level, BlockPos pos) {
        return hasCapacity(level, pos, LunarAlienEntity.class, e -> true);
    }

    public static boolean hasCrawlerCapacity(ServerLevel level, BlockPos pos) {
        return hasCapacity(level, pos, dev.astralindustries.fauna.PlanetFaunaEntity.class,
                e -> e.species() == dev.astralindustries.fauna.PlanetSpecies.REGOLITH_CRAWLER);
    }

    private static <T extends net.minecraft.world.entity.LivingEntity> boolean hasCapacity(
            ServerLevel level, BlockPos pos, Class<T> kind, java.util.function.Predicate<T> filter) {
        if (countNearby(level, pos.getX() + 0.5, pos.getZ() + 0.5, 24, kind, filter) >= LOCAL_LIMIT
                || countNearby(level, pos.getX() + 0.5, pos.getZ() + 0.5, 64, kind, filter) >= REGION_LIMIT) return false;
        // Cover the full 128-block natural spawning / minimap vicinity of each player,
        // not only the inner 64-block region around each candidate.
        for (var player : level.players()) {
            double dx = player.getX() - (pos.getX() + 0.5);
            double dz = player.getZ() - (pos.getZ() + 0.5);
            if (!player.isSpectator() && dx * dx + dz * dz <= 128 * 128
                    && countNearby(level, player.getX(), player.getZ(), 128, kind, filter) >= REGION_LIMIT) return false;
        }
        return true;
    }

    private static <T extends net.minecraft.world.entity.LivingEntity> int countNearby(ServerLevel level, double x, double z, int radius, Class<T> kind, java.util.function.Predicate<T> filter) {
        var bounds = new AABB(x - radius, -2048, z - radius, x + radius, 2048, z + radius);
        return level.getEntitiesOfClass(kind, bounds, entity -> {
            double dx = entity.getX() - x, dz = entity.getZ() - z;
            return entity.isAlive() && filter.test(entity) && dx * dx + dz * dz <= radius * radius;
        }).size();
    }
    private LunarAlienSpawns() {}
}
