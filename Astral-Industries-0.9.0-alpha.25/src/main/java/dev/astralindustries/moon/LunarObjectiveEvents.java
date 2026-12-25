package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.OrbitalProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Stage-1 lunar expedition objectives (optional, per-player): hooks on existing
 * interactions only — opening the vessel chest (even already looted) and mining
 * asterite. No new entities, no new costs; world state stays shared as before.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LunarObjectiveEvents {
    private static final ResourceKey<Structure> CRASHED_VESSEL = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "crashed_vessel"));
    private static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> T1_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/t1_vessel"));

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!MoonSurvival.isMoon(event.getLevel())) return; // objectives are Moon-only, even for placed templates
        var state=event.getLevel().getBlockState(event.getPos());
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!state.is(Blocks.CHEST) && !id.equals(Identifier.fromNamespaceAndPath("lootr","chest"))) return;
        if (event.getLevel() instanceof ServerLevel server) onChestOpened(server, player, event.getPos());
    }

    /** T1: opening the wreck chest counts even when it was already looted (structure piece or T1 loot binding). */
    public static void onChestOpened(ServerLevel level, net.minecraft.world.entity.player.Player player, BlockPos pos) {
        if (OrbitalProgress.isComplete(player, OrbitalProgress.LunarObjective.VESSEL)) return;
        boolean byLoot = level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && T1_LOOT.equals(chest.getLootTable());
        boolean byStructure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(CRASHED_VESSEL)
                .map(holder -> level.structureManager().getStructureWithPieceAt(pos, holder.value()).isValid())
                .orElse(false);
        if (byLoot || byStructure) completeIfNew(player, OrbitalProgress.LunarObjective.VESSEL);
    }

    /** Shared completion feedback: objective name component comes from lang keys planetary_objective_t1..t6. */
    public static boolean completeIfNew(net.minecraft.world.entity.player.Player player, OrbitalProgress.LunarObjective objective) {
        if (OrbitalProgress.complete(player, objective)) {
            String key = "screen.astral_industries.planetary_objective_t" + (objective.ordinal() + 1);
            player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_objective_done",
                    Component.translatable(key)));
            if (player.level() instanceof ServerLevel level && MoonSurvival.isMoon(level)) LunarJourney.announce(player);
            return true;
        }
        return false;
    }

    private static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> OBSERVATORY_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_observatory"));

    /** PE-06.1: opening the Observatory module chest completes the Europa OBSERVATORY objective. */
    @SubscribeEvent
    public static void onEuropaChest(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (dev.astralindustries.rocket.FlightSite.at(event.getLevel()) != dev.astralindustries.rocket.FlightSite.EUROPA) return;
        if(!(event.getLevel() instanceof ServerLevel server))return;
        var bp=event.getPos();var state=server.getBlockState(bp);
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        boolean container=state.is(Blocks.CHEST)||"lootr".equals(id.getNamespace());
        if(!container)return;
        boolean loot=server.getBlockEntity(bp) instanceof ChestBlockEntity chest&&OBSERVATORY_LOOT.equals(chest.getLootTable());
        boolean fixed=dev.astralindustries.europa.EuropaFissureFeature.isAnchorChunk(server.getSeed(),bp.getX()>>4,bp.getZ()>>4)
            &&(bp.getX()&15)==12&&(bp.getZ()&15)==8
            &&server.getBlockEntity(bp.offset(-4,0,-2)) instanceof dev.astralindustries.europa.AirlockPanelEntity;
        if((loot||fixed)&&(OrbitalProgress.europaBitmask(player)&1)==0){
            OrbitalProgress.completeEuropa(player, OrbitalProgress.EuropaObjective.OBSERVATORY.ordinal());
            player.sendSystemMessage(Component.translatable("message.astral_industries.europa_objective_done",
                    Component.translatable("screen.astral_industries.europa_objective_observatory")));
        }
    }

    private LunarObjectiveEvents() {}
}
