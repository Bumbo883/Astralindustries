package dev.astralindustries.mars;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarInstallationPower;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.orbit.PlanetaryMissionData;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class MarsExpeditions {
    private static final int COLONY_POWER_FE = 3_000;
    private static final int SECTOR_SIZE = 128;

    public enum Site {
        RESEARCH("mars_research_station", Blocks.CARTOGRAPHY_TABLE, 25, 19, 18, 3, 6),
        COLONY("mars_industrial_colony", Blocks.CUT_COPPER, 39, 41, 11, 3, 20),
        OBSERVATORY("mars_canyon_observatory", Blocks.CARTOGRAPHY_TABLE, 25, 26, 13, 11, 7),
        EXCAVATION("mars_ancient_excavation", Blocks.LECTERN, 45, 39, 16, 5, 19);

        final ResourceKey<Structure> key;
        final Block console;
        final int width;
        final int depth;
        final int[][] consoleCells;

        Site(String id, Block console, int width, int depth, int x, int y, int z) {
            this.key = ResourceKey.create(Registries.STRUCTURE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id));
            this.console = console;
            this.width = width;
            this.depth = depth;
            this.consoleCells = new int[][]{{x, y, z}};
        }

        public ResourceKey<Structure> key() { return key; }

        public boolean isConsole(StructureStart start, BlockPos pos) {
            return LunarInstallationPower.panelWorldPositions(start, consoleCells, width, depth).contains(pos);
        }
    }

    @SubscribeEvent
    public static void useConsole(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level) || FlightSite.at(level) != FlightSite.MARS) return;
        BlockPos pos = event.getPos();
        var block = level.getBlockState(pos).getBlock();
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Site site : Site.values()) {
            if (block != site.console) continue;
            var holder = structures.get(site.key).orElse(null);
            if (holder == null) continue;
            var start = level.structureManager().getStructureWithPieceAt(pos, holder.value());
            if (!start.isValid() || !site.isConsole(start, pos)) continue;
            activate(level, player, start, pos, site);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
    }

    private static void activate(ServerLevel level, ServerPlayer player, StructureStart start, BlockPos pos, Site site) {
        int index = site.ordinal();
        if ((OrbitalProgress.marsBitmask(player) & (1 << index)) != 0) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.mars_expedition_recorded"));
            return;
        }
        if (site == Site.RESEARCH) {
            ItemStack sample = player.getMainHandItem();
            if (!sample.is(AstralContent.MARTIAN_HEMATITE.get()) && !sample.is(AstralContent.MARTIAN_SILICA.get())) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.mars_sample_needed"));
                return;
            }
            if (!player.isCreative()) sample.shrink(1);
        } else if (site == Site.COLONY) {
            String key = LunarInstallationPower.keyFor(level, site.key.identifier().getPath(), start);
            if (!LunarInstallationPower.tryPower(level, player, key, pos, COLONY_POWER_FE)) return;
        } else if (site == Site.OBSERVATORY && !sendExcavationSector(level, player, pos)) {
            return;
        }
        OrbitalProgress.completeMars(player, index);
        player.sendSystemMessage(Component.translatable("message.astral_industries.mars_expedition_done",
                Component.translatable("screen.astral_industries.mars_expedition_" + (index + 1))));
        MarsJourney.announce(player);
    }

    public static InteractionResult useProspector(ServerLevel level, Player player) {
        var rover = PlanetaryMissionData.get(level).planet(SurveyTarget.MARS, player.getUUID());
        boolean analyzed = (OrbitalProgress.marsBitmask(player) & (1 << Site.OBSERVATORY.ordinal())) != 0;
        MarsJourney.recordNearbySurvey(level, player);
        boolean guided = MarsJourney.guide(level, player);
        // Preserve the old rover/observatory sector-reveal behavior after the new guide.
        int next = MarsJourney.next(OrbitalProgress.marsBitmask(player));
        if ((analyzed || rover.surfaceRovers() > 0) && next != Site.EXCAVATION.ordinal())
            guided = sendExcavationSector(level, player, player.blockPosition()) || guided;
        return guided ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
    static boolean sendExcavationSector(ServerLevel level, Player player, BlockPos origin) {
        var excavation = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(Site.EXCAVATION.key).orElse(null);
        var result = excavation == null || !level.structureManager().shouldGenerateStructures() ? null
                : level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(excavation), origin, 4, false);
        if (result == null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.mars_excavation_not_found"));
            return false;
        }
        int x = Math.floorDiv(result.getFirst().getX(), SECTOR_SIZE) * SECTOR_SIZE;
        int z = Math.floorDiv(result.getFirst().getZ(), SECTOR_SIZE) * SECTOR_SIZE;
        player.sendSystemMessage(Component.translatable("message.astral_industries.mars_excavation_sector",
                x, x + SECTOR_SIZE - 1, z, z + SECTOR_SIZE - 1));
        return true;
    }

    private MarsExpeditions() {}
}

