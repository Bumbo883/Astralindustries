package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Single server-side source for planetary mining tiers (PE section 3 / TA-01).
 *
 * <p>Diamond blocks are expressed through the vanilla {@code needs_diamond_tool} tag and netherite blocks
 * through NeoForge's {@code neoforge:needs_netherite_tool} tag, which NeoForge merges into the
 * {@code incorrect_for_*} tool tags. Vanilla blocks that only appear as secondary deposits on a planet
 * (copper, iron, quartz, amethyst) cannot be moved to a global tag without changing Overworld mining, so
 * they are gated by dimension here. Both paths feed {@link #canHarvest(ItemStack, BlockState, Identifier)}
 * so players, modded tools and automation share one rule. Explosions never destroy gated deposits, so
 * they cannot be used to bypass the tool tier.
 */
public final class PlanetaryMiningRules {
    public enum Tier {
        /** Diamond pickaxe or better. */
        DIAMOND(2),
        /** Netherite pickaxe or better. */
        NETHERITE(3);

        private final int moduleTier;

        Tier(int moduleTier) { this.moduleTier = moduleTier; }

        /** Mining drone payload/module tier that matches this tool tier. */
        public int moduleTier() { return moduleTier; }
    }

    private static final Map<Identifier, Tier> PLANET_TIERS = Map.of(
            FlightSite.MOON.dimension(), Tier.DIAMOND,
            FlightSite.MARS.dimension(), Tier.DIAMOND,
            FlightSite.EUROPA.dimension(), Tier.DIAMOND,
            FlightSite.TITAN.dimension(), Tier.DIAMOND,
            FlightSite.TRITON.dimension(), Tier.NETHERITE,
            FlightSite.PROXIMA_B.dimension(), Tier.NETHERITE, FlightSite.EVENTIDE.dimension(),Tier.NETHERITE);

    /** Vanilla blocks generated as secondary deposits; they cannot use a global vanilla tag. */
    private static final Map<Identifier, Set<Block>> SECONDARY_DEPOSITS = Map.of(
            FlightSite.MARS.dimension(), Set.of(Blocks.COPPER_ORE),
            FlightSite.TITAN.dimension(), Set.of(Blocks.COPPER_ORE, Blocks.IRON_ORE),
            FlightSite.TRITON.dimension(), Set.of(Blocks.NETHER_QUARTZ_ORE),
            FlightSite.PROXIMA_B.dimension(), Set.of(Blocks.AMETHYST_BLOCK));

    private PlanetaryMiningRules() {}

    /** Required tier for a block in a dimension, or null when the block is not a gated planetary deposit. */
    public static Tier requiredTier(BlockState state, Identifier dimension) {
        if (state.is(Tags.Blocks.NEEDS_NETHERITE_TOOL)) return Tier.NETHERITE;
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return Tier.DIAMOND;
        Tier planet = PLANET_TIERS.get(dimension);
        return planet != null && SECONDARY_DEPOSITS.getOrDefault(dimension, Set.of()).contains(state.getBlock())
                ? planet : null;
    }

    /** Module/payload tier a mining drone needs to work a dimension, or 0 when the dimension is not gated. */
    public static int requiredModuleTier(Identifier dimension) {
        Tier tier = PLANET_TIERS.get(dimension);
        return tier == null ? 0 : tier.moduleTier();
    }

    public static int requiredModuleTier(SurveyTarget target) {
        return requiredModuleTier(target.site().dimension());
    }

    public static boolean canHarvest(ItemStack tool, BlockState state, Identifier dimension) {
        Tier tier = requiredTier(state, dimension);
        if (tier == null) return true;
        return tool.isCorrectToolForDrops(referenceBlock(tier).defaultBlockState());
    }

    /** A real block that carries the tier rule, so modded tools are judged by their own tool rules. */
    private static Block referenceBlock(Tier tier) {
        return switch (tier) {
            case DIAMOND -> Blocks.OBSIDIAN;
            case NETHERITE -> Machines.TRITON_CRYSTAL_ORE.get();
        };
    }

    /** Blocks player harvests below the planetary tier without changing vanilla Overworld mining. */
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        if (!event.canHarvest()) return;
        var player = event.getEntity();
        if (player.isCreative() || player.isSpectator()) return;
        Identifier dimension = player.level().dimension().identifier();
        if (!PLANET_TIERS.containsKey(dimension)) return;
        if (!canHarvest(player.getMainHandItem(), event.getTargetBlock(), dimension)) {
            event.setCanHarvest(false);
        }
    }

    /** Keeps explosions from destroying gated deposits and yielding their drops without the tool tier. */
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Identifier dimension = level.dimension().identifier();
        event.getAffectedBlocks().removeIf(pos -> requiredTier(level.getBlockState(pos), dimension) != null);
    }
}
