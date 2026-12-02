package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.world.entity.SpawnPlacementTypes;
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
                        && level.getBrightness(LightLayer.BLOCK, pos) < 8,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private LunarAlienSpawns() {}
}
