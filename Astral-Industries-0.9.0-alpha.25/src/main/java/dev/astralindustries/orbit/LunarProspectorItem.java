package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonAnchorPlacement;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class LunarProspectorItem extends Item {
    private static final ResourceKey<Structure> LUNAR_OUTPOST = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost"));
    private static final ResourceKey<Structure> LUNAR_DOME = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_dome"));
    private static final ResourceKey<Structure> MINING_COMPLEX = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mining_complex"));
    private static final ResourceKey<Structure> RESEARCH_BUNKER = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "research_bunker"));
    private static final int OUTPOST_SEARCH_REGION_RADIUS = 2;
    private static final int USE_COOLDOWN_TICKS = 100;

    public LunarProspectorItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            if (dev.astralindustries.rocket.FlightSite.at(level) == dev.astralindustries.rocket.FlightSite.EVENTIDE) {
                if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(stack))return InteractionResult.PASS;
                player.getCooldowns().addCooldown(stack,USE_COOLDOWN_TICKS);
                if(player instanceof ServerPlayer sp)dev.astralindustries.eventide.EventideExpedition.guide(sp);
                return InteractionResult.SUCCESS;
            }
            if (dev.astralindustries.rocket.FlightSite.at(level) == dev.astralindustries.rocket.FlightSite.TRITON) {
                if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(stack))return InteractionResult.PASS;
                player.getCooldowns().addCooldown(stack,USE_COOLDOWN_TICKS);
                dev.astralindustries.industrial.TritonJourney.guide(serverLevel,player);
                return InteractionResult.SUCCESS;
            }
            if (dev.astralindustries.rocket.FlightSite.at(level) == dev.astralindustries.rocket.FlightSite.TITAN) {
                if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(stack))return InteractionResult.PASS;
                player.getCooldowns().addCooldown(stack,USE_COOLDOWN_TICKS);
                dev.astralindustries.industrial.TitanJourney.guide(serverLevel,player);
                return InteractionResult.SUCCESS;
            }
            if (dev.astralindustries.rocket.FlightSite.at(level) == dev.astralindustries.rocket.FlightSite.EUROPA) {
                if(hand!=InteractionHand.MAIN_HAND||player.getCooldowns().isOnCooldown(stack))return InteractionResult.PASS;
                player.getCooldowns().addCooldown(stack,USE_COOLDOWN_TICKS);
                dev.astralindustries.europa.EuropaJourney.guide(serverLevel,player);
                return InteractionResult.SUCCESS;
            }
            if (dev.astralindustries.rocket.FlightSite.at(level) == dev.astralindustries.rocket.FlightSite.MARS) {
                if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
                player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
                return dev.astralindustries.mars.MarsExpeditions.useProspector(serverLevel, player);
            }
            if (!MoonSurvival.isMoon(level)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_moon_only"));
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND) {
                player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
                return surveyOutpost(serverLevel, player);
            }
            // T2 reveal does not depend on satellite/outpost progress (the general ore scan below stays gated).
            revealSiteVein(serverLevel, player);
            if (hand == InteractionHand.MAIN_HAND && !player.getCooldowns().isOnCooldown(stack)) {
                dev.astralindustries.moon.LunarJourney.guide(serverLevel, player);
                player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
            }
            boolean hasSatellite = OrbitalProgress.hasSatellite(player);
            if (!hasSatellite && !OrbitalProgress.hasOutpostSurvey(player)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_ore_locked"));
                return InteractionResult.FAIL;
            }
            int iron = 0, crystal = 0, ice = 0;
            double nearestIronDistance = Double.MAX_VALUE, nearestCrystalDistance = Double.MAX_VALUE, nearestIceDistance = Double.MAX_VALUE;
            BlockPos nearestIron = null, nearestCrystal = null, nearestIce = null;
            BlockPos origin = player.blockPosition();
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
                for (int y = -12; y <= 12; y++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (!level.hasChunkAt(pos)) continue;
                    var block = level.getBlockState(pos).getBlock();
                    double distance = pos.distSqr(origin);
                    if (block == Machines.LUNAR_IRON_ORE.get()) {
                        iron++;
                        if (distance < nearestIronDistance) { nearestIronDistance = distance; nearestIron = pos.immutable(); }
                    } else if (block == Machines.LUNAR_CRYSTAL_ORE.get()) {
                        crystal++;
                        if (distance < nearestCrystalDistance) { nearestCrystalDistance = distance; nearestCrystal = pos.immutable(); }
                    } else if (block == Machines.LUNAR_ICE_ORE.get()) {
                        ice++;
                        if (distance < nearestIceDistance) { nearestIceDistance = distance; nearestIce = pos.immutable(); }
                    }
                }
            }
            if (hasSatellite) {
                OrbitalProgress.recordSurvey(player);
            }
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_iron",
                    iron, coordinates(nearestIron)));
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_crystal",
                    crystal, coordinates(nearestCrystal)));
            player.sendSystemMessage(Component.translatable("message.astral_industries.prospector_ice",
                    ice, coordinates(nearestIce)));
            // (T2 vein reveal happens before the satellite/survey gate above.)
            // Bunker guidance without exact coordinates and without loading chunks: the custom
            // anchor placement is invisible to the vanilla locator, so compute the nearest
            // anchor from the world seed and report the player's 960-block sector plus a
            // distance band (and the anchor's sector offset). Bands refine as you approach.
            BlockPos nearestAnchor = null;
            double nearestAnchorDistSqr = Double.MAX_VALUE;
            for (net.minecraft.world.level.ChunkPos anchor : MoonAnchorPlacement.anchorsForSeed(serverLevel.getSeed(), 1500, 3)) {
                BlockPos anchorPos = new BlockPos(anchor.x() * 16 + 8, origin.getY(), anchor.z() * 16 + 8);
                double d = anchorPos.distSqr(origin);
                if (d < nearestAnchorDistSqr) {
                    nearestAnchorDistSqr = d;
                    nearestAnchor = anchorPos;
                }
            }
            if (nearestAnchor != null && serverLevel.structureManager().shouldGenerateStructures()) {
                long bunkerDistance = (long) Math.sqrt(nearestAnchorDistSqr);
                int sector = 960; // 10 survey regions of 96 blocks
                int playerSectorX = Math.floorDiv(origin.getX(), sector);
                int playerSectorZ = Math.floorDiv(origin.getZ(), sector);
                int anchorSectorX = Math.floorDiv(nearestAnchor.getX(), sector);
                int anchorSectorZ = Math.floorDiv(nearestAnchor.getZ(), sector);
                String bandKey = bunkerDistance <= 160
                        ? "message.astral_industries.lunar_bunker_range_very_close"
                        : bunkerDistance <= 480
                        ? "message.astral_industries.lunar_bunker_range_close"
                        : bunkerDistance <= 1200
                        ? "message.astral_industries.lunar_bunker_range_mid"
                        : bunkerDistance <= 3000
                        ? "message.astral_industries.lunar_bunker_range_far"
                        : "message.astral_industries.lunar_bunker_range_distant";
                player.sendSystemMessage(Component.translatable(
                        "message.astral_industries.lunar_bunker_sector",
                        playerSectorX, playerSectorZ,
                        anchorSectorX - playerSectorX, anchorSectorZ - playerSectorZ,
                        Component.translatable(bandKey)));
            }
            player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * T2: at a REAL shelter (platform + console/chest markers found by vertical interval
     * search, loaded chunks only), reveal the asterite vein below with its concrete depth
     * (or the known 12-28 band). Independent of satellite/outpost-survey progress.
     */
    private static void revealSiteVein(ServerLevel level, Player player) {
        BlockPos origin = player.blockPosition();
        BlockPos siteCenter = SurveyTarget.MOON.siteCenter(level.getSeed(),
                Math.floorDiv(origin.getX(), SurveyTarget.REGION),
                Math.floorDiv(origin.getZ(), SurveyTarget.REGION));
        long dx = origin.getX() - siteCenter.getX();
        long dz = origin.getZ() - siteCenter.getZ();
        if (dx * dx + dz * dz > 144) return;
        BlockPos base = SurveySiteFeature.findRealSiteBase(level, siteCenter, origin.getY());
        if (base == null) return;
        boolean newly = !OrbitalProgress.isComplete(player, OrbitalProgress.LunarObjective.SITE);
        dev.astralindustries.moon.LunarObjectiveEvents.completeIfNew(player, OrbitalProgress.LunarObjective.SITE);
        if (newly) {
            int depth = SurveySiteFeature.findVeinDepth(level, base);
            player.sendSystemMessage(Component.translatable(depth > 0
                    ? "message.astral_industries.lunar_objective_site_vein_depth"
                    : "message.astral_industries.lunar_objective_site_vein_band",
                    depth > 0 ? depth : 0));
        }
    }

    static InteractionResult surveyOutpost(ServerLevel level, Player player) {
        var outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(LUNAR_OUTPOST).orElse(null);
        var dome = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(LUNAR_DOME).orElse(null);
        var mining = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(MINING_COMPLEX).orElse(null);
        BlockPos origin = player.blockPosition();
        boolean atOutpost = outpost != null
                && level.structureManager().getStructureWithPieceAt(origin, outpost.value()).isValid();
        boolean atDome = dome != null
                && level.structureManager().getStructureWithPieceAt(origin, dome.value()).isValid();
        boolean atMining = mining != null
                && level.structureManager().getStructureWithPieceAt(origin, mining.value()).isValid();
        // T3: paper survey at the outpost (existing chain) also completes the expedition objective.
        if (atOutpost) {
            if (!player.getOffhandItem().is(Items.PAPER)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_paper"));
                return InteractionResult.FAIL;
            }
            var result = recordData(player);
            if (player instanceof ServerPlayer serverPlayer) {
                dev.astralindustries.moon.LunarObjectiveEvents.completeIfNew(serverPlayer, OrbitalProgress.LunarObjective.OUTPOST);
            }
            return result;
        }
        // T4 panel interaction (adapted to the built dome: no separate power block exists in
        // the approved template): at the real pump-lab panel, sneak-reading energizes it from
        // a player-installed charged battery beside the panel (1,000 FE, once per installation),
        // independent of survey progress. Away from the panel, the legacy pooled-era paper
        // flow still records survey data exactly as before.
        if (atDome) {
            var start = level.structureManager().getStructureWithPieceAt(origin, dome.value());
            BlockPos panel = dev.astralindustries.moon.LunarInstallationPower.nearestPanel(level, start, origin,
                    dev.astralindustries.moon.LunarInstallationPower.DOME_PANELS, 27, 27);
            if (panel != null) {
                String key = dev.astralindustries.moon.LunarInstallationPower.keyFor(level, "lunar_dome", start);
                boolean restored = dev.astralindustries.moon.LunarInstallationPower.tryRestore(level, player, key,
                        panel, dev.astralindustries.moon.LunarInstallationPower.DOME_COST_FE,
                        OrbitalProgress.LunarObjective.DOME);
                if (restored) {
                    player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_objective_dome_record"));
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.FAIL;
            }
            if (!player.getOffhandItem().is(Items.PAPER)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_paper"));
                return InteractionResult.FAIL;
            }
            return recordData(player);
        }
        // T5 panel interaction (adapted: hall consoles are plain copper blocks): sneak-reading
        // at a real console energizes it from a charged battery beside that panel (2,500 FE,
        // once per installation); rails and maintenance routes both reach the hall consoles.
        // Away from a panel, fall through to the legacy locator chain below.
        if (atMining) {
            var start = level.structureManager().getStructureWithPieceAt(origin, mining.value());
            BlockPos panel = dev.astralindustries.moon.LunarInstallationPower.nearestPanel(level, start, origin,
                    dev.astralindustries.moon.LunarInstallationPower.MINING_PANELS, 27, 21);
            if (panel != null) {
                String key = dev.astralindustries.moon.LunarInstallationPower.keyFor(level, "mining_complex", start);
                boolean restored = dev.astralindustries.moon.LunarInstallationPower.tryRestore(level, player, key,
                        panel, dev.astralindustries.moon.LunarInstallationPower.MINING_COST_FE,
                        OrbitalProgress.LunarObjective.MINING);
                if (restored) {
                    player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_objective_mining_record"));
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.FAIL;
            }
        }
        if (!level.structureManager().shouldGenerateStructures()) {
            return surveyCrystalSample(player);
        }
        var holders = new java.util.ArrayList<net.minecraft.core.Holder<Structure>>();
        if (outpost != null) holders.add(outpost);
        if (dome != null) holders.add(dome);
        var result = holders.isEmpty() ? null
                : level.getChunkSource().getGenerator().findNearestMapStructure(
                        level, HolderSet.direct(holders), origin, OUTPOST_SEARCH_REGION_RADIUS, false);
        if (result == null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_not_found"));
        } else {
            BlockPos target = result.getFirst();
            player.sendSystemMessage(Component.translatable("message.astral_industries.lunar_outpost_found",
                    target.getX(), target.getZ()));
        }
        return InteractionResult.SUCCESS;
    }

    static InteractionResult surveyCrystalSample(Player player) {
        if (!player.getOffhandItem().is(AstralContent.LUNAR_CRYSTAL.get())) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_crystal_sample"));
            return InteractionResult.FAIL;
        }
        return recordData(player);
    }

    private static InteractionResult recordData(Player player) {
        ItemStack data = new ItemStack(AstralContent.LUNAR_SURVEY_DATA.get());
        player.setItemInHand(InteractionHand.OFF_HAND, ItemUtils.createFilledResult(player.getOffhandItem(), player, data));
        OrbitalProgress.recordOutpostSurvey(player);
        player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_collected"));
        return InteractionResult.SUCCESS;
    }

    private static String coordinates(BlockPos pos) {
        return pos == null ? "—" : pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flags) {
        tooltip.accept(Component.translatable("tooltip.astral_industries.prospector"));
        tooltip.accept(Component.translatable("tooltip.astral_industries.prospector_radius"));
        tooltip.accept(Component.translatable("tooltip.astral_industries.lunar_outpost_find"));
        tooltip.accept(Component.translatable("tooltip.astral_industries.lunar_outpost_collect"));
        tooltip.accept(Component.translatable("tooltip.astral_industries.eventide_prospector"));
    }
}
