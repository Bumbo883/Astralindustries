package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.fauna.PlanetFauna;
import dev.astralindustries.fauna.PlanetSpecies;
import dev.astralindustries.orbit.LunarGuardData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Deterministic resident Lunar Sentinels for monumental bunkers: 8 fixed template cells
 * across the four floors (max 2 per room zone), transformed through the vanilla piece
 * rotation. Spawned near players from loaded chunks only, once per cell per
 * installation (persistent {@link LunarGuardData}). Blocked cells remain eligible.
 * Bunker guards get stronger attributes (health/damage) via modifiers — other sentinels
 * keep the species baseline.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class BunkerGuardSpawner {
    /** Template-local resident cells (x,y,z): floors 1–4 spread across rooms/zones. */
    public static final int[][] RESIDENT_CELLS = {
            {24, 1, 20}, {76, 1, 20},   // floor 1: lab / archive
            {48, 5, 24}, {68, 5, 32},   // floor 2: lab-east / archive
            {48, 9, 23}, {24, 9, 44},   // floor 3: ops / support south
            {32, 13, 36}, {64, 13, 36}  // floor 4: control hall
    };
    static final ResourceKey<Structure> BUNKER_KEY = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker"));
    private static final int TEMPLATE_W = 97;
    private static final int TEMPLATE_D = 73;
    private static final double HEALTH_BONUS = 40.0;
    private static final double DAMAGE_BONUS = 4.0;

    private BunkerGuardSpawner() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        ServerLevel level = player.level();
        if (!MoonSurvival.isMoon(level) || level.getDifficulty() == Difficulty.PEACEFUL
                || (level.getGameTime() + player.getId()) % 40 != 0) return;
        var bunker = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(BUNKER_KEY).orElse(null);
        if (bunker == null) return;
        var ownChunk = level.getChunkSource().getChunkNow(player.chunkPosition().x(), player.chunkPosition().z());
        if (ownChunk == null) return;
        var references = ownChunk.getReferencesForStructure(bunker.value()).longIterator();
        while (references.hasNext()) {
            var anchor = ChunkPos.unpack(references.nextLong());
            var chunk = level.getChunkSource().getChunkNow(anchor.x(), anchor.z());
            if (chunk == null) continue;
            var start = chunk.getStartForStructure(bunker.value());
            if (start != null && start.isValid()) ensureResidents(level, start);
        }
    }

    /** Spawns any not-yet-spawned resident whose cell is currently loaded, valid and unoccupied. */
    public static int ensureResidents(ServerLevel level, StructureStart start) {
        if (!start.isValid() || level.getDifficulty() == Difficulty.PEACEFUL) return 0;
        var box = start.getPieces().getFirst().getBoundingBox();
        if (Math.max(box.getXSpan(), box.getZSpan()) < TEMPLATE_W
                || Math.min(box.getXSpan(), box.getZSpan()) < TEMPLATE_D) return 0;
        var data = LunarGuardData.get(level);
        String prefix = LunarInstallationPower.keyFor(level, "research_bunker", start);
        var cells = LunarInstallationPower.panelWorldPositions(start, RESIDENT_CELLS, TEMPLATE_W, TEMPLATE_D);
        var type = PlanetFauna.type(PlanetSpecies.LUNAR_SENTINEL);
        int spawned = 0;
        for (int i = 0; i < cells.size(); i++) {
            String cellKey = prefix + ":guard" + i;
            if (data.hasSpawned(cellKey)) continue;
            BlockPos pos = cells.get(i);
            if (!level.hasChunkAt(pos)) continue;
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!level.getEntitiesOfClass(dev.astralindustries.fauna.PlanetFaunaEntity.class,
                    new AABB(pos).inflate(0.3), entity -> entity.species() == PlanetSpecies.LUNAR_SENTINEL).isEmpty()) continue;
            var guard = type.create(level, EntitySpawnReason.STRUCTURE);
            if (guard == null) continue;
            guard.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
            guard.setHomeTo(pos, 24);
            guard.setPersistenceRequired();
            guard.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "bunker_guard_health"),
                    HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE));
            guard.getAttribute(Attributes.ATTACK_DAMAGE).addPermanentModifier(new AttributeModifier(
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "bunker_guard_damage"),
                    DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE));
            guard.setHealth(guard.getMaxHealth());
            if (level.addFreshEntity(guard)) {
                data.markSpawned(cellKey);
                spawned++;
            }
        }
        return spawned;
    }
}
