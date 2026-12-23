package dev.astralindustries.fauna;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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
            if (species.aquatic()) {
                // PE-06.2: water placement only. Natural spawns use the species predicate
                // (deep water near a lab site; Hunter never on the safe tunnel line);
                // eggs/commands are allowed anywhere in valid water.
                event.register(type(species), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (type, level, reason, pos, random) -> reason
                                        == net.minecraft.world.entity.EntitySpawnReason.NATURAL
                                ? species.canSpawn(level, pos, random)
                                : level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER),
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
                continue;
            }
            event.register(type(species), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> {
                        // Sentinel: NATURAL spawns (incl. structure spawn_overrides, which vanilla
                        // consults under NATURAL) are eligible ONLY inside the four approved lunar
                        // installations; deliberate QA invocation (command/egg) stays possible.
                        if (species == PlanetSpecies.VAULT_CUSTODIAN || species==PlanetSpecies.VOID_GUARDIAN) return reason == net.minecraft.world.entity.EntitySpawnReason.EVENT || reason == net.minecraft.world.entity.EntitySpawnReason.COMMAND || reason == net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE; if (species == PlanetSpecies.LUNAR_SENTINEL) {
                            if (reason == net.minecraft.world.entity.EntitySpawnReason.NATURAL) {
                                return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                                        && level.getLevel() instanceof net.minecraft.server.level.ServerLevel server
                                        && isInLunarInstallation(server, pos);
                            }
                            return reason == net.minecraft.world.entity.EntitySpawnReason.STRUCTURE
                                    || reason == net.minecraft.world.entity.EntitySpawnReason.COMMAND
                                    || reason == net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED
                                    || reason == net.minecraft.world.entity.EntitySpawnReason.EVENT;
                        }
                        if (species == PlanetSpecies.PRISMATIC_GRAZER) {
                            if (reason != net.minecraft.world.entity.EntitySpawnReason.NATURAL && reason != net.minecraft.world.entity.EntitySpawnReason.CHUNK_GENERATION) return true;
                            if (!species.canSpawn(level,pos,random) || random.nextFloat() >= 0.25F) return false;
                            if (reason == net.minecraft.world.entity.EntitySpawnReason.CHUNK_GENERATION) return true;
                            var server=level.getLevel();
                            var bounds = new net.minecraft.world.phys.AABB(pos).inflate(96,128,96);
                            return server.getEntitiesOfClass(PlanetFaunaEntity.class,bounds,e->e.species()==species && e.isAlive()).size()<5
                                && server.getEntitiesOfClass(PlanetFaunaEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(24,32,24),e->e.species()==species && e.isAlive()).size()<2;
                        }
                        if (species == PlanetSpecies.REGOLITH_CRAWLER
                                && (reason == net.minecraft.world.entity.EntitySpawnReason.NATURAL
                                    || reason == net.minecraft.world.entity.EntitySpawnReason.CHUNK_GENERATION)) {
                            // Worldgen may not have surrounding entities loaded yet; single-creature
                            // biome groups and reduced chance also constrain those initial placements.
                            return species.canSpawn(level, pos, random)
                                    && random.nextFloat() < 0.25F
                                    && (reason != net.minecraft.world.entity.EntitySpawnReason.NATURAL
                                        || dev.astralindustries.moon.LunarAlienSpawns.hasCrawlerCapacity(level.getLevel(), pos));
                        }
                        return species.canSpawn(level, pos, random);
                    },
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static final java.util.List<ResourceKey<net.minecraft.world.level.levelgen.structure.Structure>> INSTALLATION_STRUCTURES =
            java.util.List.of("lunar_outpost", "lunar_dome", "mining_complex", "research_bunker").stream()
                    .map(id -> ResourceKey.<net.minecraft.world.level.levelgen.structure.Structure>create(Registries.STRUCTURE,
                            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id)))
                    .toList();

    /** True when pos lies inside a valid approved lunar installation piece (loaded chunk only). */
    public static boolean isInLunarInstallation(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var key : INSTALLATION_STRUCTURES) {
            var holder = structures.get(key).orElse(null);
            if (holder == null) continue;
            var start = level.structureManager().getStructureWithPieceAt(pos, holder.value());
            if (start.isValid() && start.getBoundingBox().isInside(pos)
                    && pos.getY() < start.getBoundingBox().maxY()) {
                return true;
            }
        }
        return false;
    }

    private PlanetFauna() {}
}
