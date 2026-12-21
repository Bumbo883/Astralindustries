package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Locks the cryo chest until the first analysis on that structure unlocks it; same for the
 *  Frozen Laboratory cryo chest until its console reactivates (PE-06.2). */
public final class EuropaStationEvents {
    private static final ResourceKey<LootTable> STATION_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_cryo_station"));
    private static final ResourceKey<LootTable> LAB_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/europa_lab"));

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(Blocks.CHEST)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(level.getBlockEntity(event.getPos()) instanceof ChestBlockEntity chest)) return;
        if (LAB_LOOT.equals(chest.getLootTable())) {
            for (BlockPos p : BlockPos.betweenClosed(event.getPos().offset(-12, -6, -12), event.getPos().offset(12, 6, 12))) {
                BlockEntity be = level.getBlockEntity(p);
                if (be instanceof LabConsoleBlock.LabConsoleEntity console) {
                    if (!console.reactivated()) {
                        event.setCanceled(true);
                        player.sendOverlayMessage(Component.translatable("message.astral_industries.lab_chest_locked"));
                    }
                    return;
                }
            }
            return;
        }
        if (!STATION_LOOT.equals(chest.getLootTable())) return;
        for (BlockPos p : BlockPos.betweenClosed(event.getPos().offset(-12, -6, -12), event.getPos().offset(12, 6, 12))) {
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof CryoAnalyzerBlock.CryoAnalyzerEntity analyzer) {
                if (!analyzer.chestUnlocked()) {
                    event.setCanceled(true);
                    player.sendOverlayMessage(Component.translatable("message.astral_industries.station_chest_locked"));
                }
                return;
            }
        }
    }

    private EuropaStationEvents() {}
}
