package dev.astralindustries.fauna;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetFauna {
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(AstralIndustries.MOD_ID);
    private static final Map<PlanetSpecies, Supplier<EntityType<PlanetFaunaEntity>>> TYPES = new EnumMap<>(PlanetSpecies.class);
    private static final Map<PlanetSpecies, DeferredItem<SpawnEggItem>> EGGS = new EnumMap<>(PlanetSpecies.class);

    static {
        for (PlanetSpecies species : PlanetSpecies.values()) {
            TYPES.put(species, ENTITIES.registerEntityType(species.id(),
                    (type, level) -> new PlanetFaunaEntity(type, level, species), species.category(),
                    builder -> builder.sized(species.width(), species.height()).clientTrackingRange(8)));
            EGGS.put(species, AstralContent.ITEMS.registerItem(species.id() + "_spawn_egg", SpawnEggItem::new,
                    properties -> properties.spawnEgg(type(species))));
        }
    }

    public static EntityType<PlanetFaunaEntity> type(PlanetSpecies species) { return TYPES.get(species).get(); }
    public static SpawnEggItem egg(PlanetSpecies species) { return EGGS.get(species).get(); }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }

    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event) {
        for (var species : PlanetSpecies.values()) event.put(type(species), PlanetFaunaEntity.createAttributes(species).build());
    }

    @SubscribeEvent public static void spawnPlacement(RegisterSpawnPlacementsEvent event) {
        for (var species : PlanetSpecies.values()) {
            event.register(type(species), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> species.canSpawn(level, pos),
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private PlanetFauna() {}
}
