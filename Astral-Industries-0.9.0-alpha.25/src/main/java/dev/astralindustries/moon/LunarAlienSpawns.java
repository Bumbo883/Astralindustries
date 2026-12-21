package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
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
                                || (level.getLevel().hasChunkAt(pos) && isAtSurface(level, pos))),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    /** True when the position is at (or above) the real motion-blocking surface heightmap. */
    public static boolean isAtSurface(LevelReader level, BlockPos pos) {
        return pos.getY() >= level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).getY();
    }

    private LunarAlienSpawns() {}
}
