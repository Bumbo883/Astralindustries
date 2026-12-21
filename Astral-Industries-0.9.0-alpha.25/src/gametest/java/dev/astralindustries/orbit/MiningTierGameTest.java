package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.IndustrialConfig;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class MiningTierGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mining_tiers"),
                (Consumer<GameTestHelper>) MiningTierGameTest::miningTiers));
    }

    private static void miningTiers(GameTestHelper helper) {
        assertTier(helper, Machines.LUNAR_IRON_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "lunar iron ore");
        assertTier(helper, Machines.LUNAR_ILMENITE_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "lunar ilmenite ore");
        assertTier(helper, Machines.LUNAR_CRYSTAL_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "lunar crystal ore");
        assertTier(helper, Machines.LUNAR_ICE_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "lunar ice ore");
        assertTier(helper, Machines.MARTIAN_CRYSTAL_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "martian crystal ore");
        assertTier(helper, Machines.MARTIAN_HEMATITE_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "martian hematite ore");
        assertTier(helper, Machines.MARTIAN_SILICA_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "martian silica ore");
        assertTier(helper, Machines.MARTIAN_TITANIUM_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "martian titanium ore");
        assertTier(helper, Machines.EUROPA_SALT_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "europa salt ore");
        assertTier(helper, Machines.TITAN_COMPOUND_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "titan compound ore");
        assertTier(helper, Machines.ASTERITE_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.DIAMOND, "asterite ore");
        assertTier(helper, Machines.TRITON_CRYSTAL_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.NETHERITE, "triton crystal ore");
        assertTier(helper, Machines.PROXIMA_CRYSTAL_ORE.get().defaultBlockState(), PlanetaryMiningRules.Tier.NETHERITE, "proxima crystal ore");

        secondaryDeposits(helper);
        droneModules(helper);
        droneConfigDefaults(helper);
        vanillaOverworld(helper);
        enchantedTools(helper);
        explosionProtection(helper);
        helper.succeed();
    }

    private static void assertTier(GameTestHelper helper, BlockState state, PlanetaryMiningRules.Tier tier, String name) {
        helper.assertFalse(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), name + " accepted a wooden pickaxe");
        helper.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state), name + " accepted a stone pickaxe");
        helper.assertFalse(new ItemStack(Items.COPPER_PICKAXE).isCorrectToolForDrops(state), name + " accepted a copper pickaxe");
        helper.assertFalse(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state), name + " accepted an iron pickaxe");
        helper.assertFalse(new ItemStack(Items.GOLDEN_PICKAXE).isCorrectToolForDrops(state), name + " accepted a golden pickaxe");
        if (tier == PlanetaryMiningRules.Tier.NETHERITE) {
            helper.assertFalse(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(state), name + " accepted a diamond pickaxe");
        } else {
            helper.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(state), name + " rejected a diamond pickaxe");
        }
        helper.assertTrue(new ItemStack(Items.NETHERITE_PICKAXE).isCorrectToolForDrops(state), name + " rejected a netherite pickaxe");
    }

    private static void secondaryDeposits(GameTestHelper helper) {
        var copper = Blocks.COPPER_ORE.defaultBlockState();
        var iron = Blocks.IRON_ORE.defaultBlockState();
        var quartz = Blocks.NETHER_QUARTZ_ORE.defaultBlockState();
        var amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();

        helper.assertValueEqual(PlanetaryMiningRules.requiredTier(copper, FlightDimension.MARS), PlanetaryMiningRules.Tier.DIAMOND, "Mars copper tier");
        helper.assertValueEqual(PlanetaryMiningRules.requiredTier(iron, FlightDimension.TITAN), PlanetaryMiningRules.Tier.DIAMOND, "Titan iron tier");
        helper.assertValueEqual(PlanetaryMiningRules.requiredTier(quartz, FlightDimension.TRITON), PlanetaryMiningRules.Tier.NETHERITE, "Triton quartz tier");
        helper.assertValueEqual(PlanetaryMiningRules.requiredTier(amethyst, FlightDimension.PROXIMA_B), PlanetaryMiningRules.Tier.NETHERITE, "Proxima amethyst tier");

        var diamond = new ItemStack(Items.DIAMOND_PICKAXE);
        var netherite = new ItemStack(Items.NETHERITE_PICKAXE);
        helper.assertTrue(PlanetaryMiningRules.canHarvest(diamond, copper, FlightDimension.MARS), "Diamond pickaxe rejected Mars copper");
        helper.assertFalse(PlanetaryMiningRules.canHarvest(new ItemStack(Items.IRON_PICKAXE), copper, FlightDimension.MARS), "Iron pickaxe accepted Mars copper");
        helper.assertTrue(PlanetaryMiningRules.canHarvest(netherite, quartz, FlightDimension.TRITON), "Netherite pickaxe rejected Triton quartz");
        helper.assertFalse(PlanetaryMiningRules.canHarvest(diamond, quartz, FlightDimension.TRITON), "Diamond pickaxe accepted Triton quartz");
    }

    private static void droneModules(GameTestHelper helper) {
        helper.assertValueEqual(PlanetaryMiningRules.requiredModuleTier(SurveyTarget.MOON), 2, "Moon drone module");
        helper.assertValueEqual(PlanetaryMiningRules.requiredModuleTier(SurveyTarget.TITAN), 2, "Titan drone module");
        helper.assertValueEqual(PlanetaryMiningRules.requiredModuleTier(SurveyTarget.TRITON), 3, "Triton drone module");
    }

    private static void droneConfigDefaults(GameTestHelper helper) {
        helper.assertValueEqual(IndustrialConfig.MINING_DRONE_FE_PER_TICK.get(), 20, "Default drone FE per tick");
        helper.assertValueEqual(IndustrialConfig.MINING_DRONE_CAPACITY.get(), 48_000, "Default drone capacity");
        helper.assertValueEqual(IndustrialConfig.MINING_DRONE_WORK_TICKS.get(), 100, "Default drone work ticks");
        helper.assertValueEqual(IndustrialConfig.GENERATOR_FUEL_TICKS.get(), 1600, "Default generator fuel ticks");
        var drone = new MiningDroneEntity(BlockPos.ZERO, Machines.MINING_DRONE.get().defaultBlockState());
        helper.assertValueEqual(drone.energy().getCapacityAsInt(), 48_000, "Drone handler capacity");
    }

    private static void vanillaOverworld(GameTestHelper helper) {
        var copper = Blocks.COPPER_ORE.defaultBlockState();
        helper.assertTrue(PlanetaryMiningRules.requiredTier(copper, Level.OVERWORLD.identifier()) == null,
                "Overworld copper must stay vanilla");
        helper.assertTrue(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(copper), "Overworld copper no longer accepts a stone pickaxe");
        helper.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()),
                "Ancient debris must keep its vanilla diamond harvest");
    }

    private static void enchantedTools(GameTestHelper helper) {
        var level = helper.getLevel();
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fortune = enchantments.get(Enchantments.FORTUNE).orElseThrow();
        var silkTouch = enchantments.get(Enchantments.SILK_TOUCH).orElseThrow();

        var lunarOre = Machines.LUNAR_IRON_ORE.get().defaultBlockState();
        var tritonOre = Machines.TRITON_CRYSTAL_ORE.get().defaultBlockState();
        var ironFortune = new ItemStack(Items.IRON_PICKAXE);
        ironFortune.enchant(fortune, 3);
        helper.assertFalse(ironFortune.isCorrectToolForDrops(lunarOre),
                "Fortune must not bypass the diamond tier");

        var diamondFortune = new ItemStack(Items.DIAMOND_PICKAXE);
        diamondFortune.enchant(fortune, 3);
        helper.assertTrue(diamondFortune.isCorrectToolForDrops(lunarOre),
                "Fortune diamond pickaxe must harvest a diamond-tier ore");
        helper.assertFalse(diamondFortune.isCorrectToolForDrops(tritonOre),
                "Fortune must not bypass the netherite tier");

        var diamondSilk = new ItemStack(Items.DIAMOND_PICKAXE);
        diamondSilk.enchant(silkTouch, 1);
        helper.assertFalse(diamondSilk.isCorrectToolForDrops(tritonOre),
                "Silk Touch must not bypass the netherite tier");
        var netheriteSilk = new ItemStack(Items.NETHERITE_PICKAXE);
        netheriteSilk.enchant(silkTouch, 1);
        helper.assertTrue(netheriteSilk.isCorrectToolForDrops(tritonOre),
                "Silk Touch netherite pickaxe must harvest a netherite-tier ore");

        var pos = helper.absolutePos(BlockPos.ZERO);
        var asterite = Machines.ASTERITE_ORE.get().defaultBlockState();
        var silkDrops = Block.getDrops(asterite, level, pos, null, null, diamondSilk);
        helper.assertValueEqual(silkDrops.size(), 1, "Asterite Silk Touch drop count");
        helper.assertTrue(silkDrops.getFirst().is(Machines.ASTERITE_ORE.get().asItem()),
                "Asterite Silk Touch must drop the ore block");

        var plainDrops = Block.getDrops(asterite, level, pos, null, null, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertValueEqual(plainDrops.size(), 1, "Asterite normal drop count");
        helper.assertTrue(plainDrops.getFirst().is(AstralContent.ASTERITE.get()),
                "Asterite without Silk Touch must drop asterite");

        var copperDrops = Block.getDrops(Blocks.COPPER_ORE.defaultBlockState(), level, pos, null, null, diamondFortune);
        helper.assertFalse(copperDrops.isEmpty(), "Fortune copper drops must not be empty");
        helper.assertTrue(copperDrops.stream().anyMatch(stack -> stack.is(Items.RAW_COPPER)),
                "Copper Fortune loot must contain raw copper");
    }

    private static void explosionProtection(GameTestHelper helper) {
        var level = helper.getLevel();
        var relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, Machines.LUNAR_IRON_ORE.get());
        var pos = helper.absolutePos(relative);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4.0F, false,
                Level.ExplosionInteraction.BLOCK);
        helper.assertTrue(level.getBlockState(pos).is(Machines.LUNAR_IRON_ORE.get()),
                "Explosion destroyed a gated planetary ore");
    }

    /** Dimension identifiers used by the rule, kept local so the test does not depend on FlightSite order. */
    private static final class FlightDimension {
        private static final Identifier MARS = dev.astralindustries.rocket.FlightSite.MARS.dimension();
        private static final Identifier TITAN = dev.astralindustries.rocket.FlightSite.TITAN.dimension();
        private static final Identifier TRITON = dev.astralindustries.rocket.FlightSite.TRITON.dimension();
        private static final Identifier PROXIMA_B = dev.astralindustries.rocket.FlightSite.PROXIMA_B.dimension();
    }
}
