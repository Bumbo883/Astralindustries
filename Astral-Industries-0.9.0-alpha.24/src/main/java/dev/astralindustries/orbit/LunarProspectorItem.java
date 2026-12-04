package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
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
    private static final int OUTPOST_SEARCH_REGION_RADIUS = 2;
    private static final int USE_COOLDOWN_TICKS = 100;

    public LunarProspectorItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            if (!MoonSurvival.isMoon(level)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.prospector_moon_only"));
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND) {
                player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
                return surveyOutpost(serverLevel, player);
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
            player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
        }
        return InteractionResult.SUCCESS;
    }

    static InteractionResult surveyOutpost(ServerLevel level, Player player) {
        var outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(LUNAR_OUTPOST).orElse(null);
        BlockPos origin = player.blockPosition();
        if (outpost != null && level.structureManager().getStructureWithPieceAt(origin, outpost.value()).isValid()) {
            if (!player.getOffhandItem().is(Items.PAPER)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.lunar_outpost_paper"));
                return InteractionResult.FAIL;
            }
            return recordData(player);
        }
        if (!level.structureManager().shouldGenerateStructures()) {
            return surveyCrystalSample(player);
        }
        var result = outpost == null ? null
                : level.getChunkSource().getGenerator().findNearestMapStructure(
                        level, HolderSet.direct(outpost), origin, OUTPOST_SEARCH_REGION_RADIUS, false);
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
    }
}
