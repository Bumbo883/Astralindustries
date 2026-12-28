package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import dev.astralindustries.registry.AstralContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class MoonGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_survival"),
                (Consumer<GameTestHelper>) MoonGameTest::survival));
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_unprotected_suffocation"),
                (Consumer<GameTestHelper>) MoonGameTest::unprotectedSuffocation));
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_habitat_recharge"),
                (Consumer<GameTestHelper>) MoonGameTest::habitatRecharge));
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost"),
                (Consumer<GameTestHelper>) MoonGameTest::outpost));
    }

    private static void survival(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MoonSurvival.setOxygen(player, 100);
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 99, "Oxygen should drain one tick at a time");

        MoonSurvival.refill(player, MoonSurvival.CANISTER_OXYGEN_TICKS);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 6_099, "An oxygen canister should add five minutes");
        MoonSurvival.refill(player, MoonSurvival.MAX_OXYGEN_TICKS);
        helper.assertValueEqual(MoonSurvival.oxygen(player), MoonSurvival.BASE_OXYGEN_TICKS,
                "An unequipped helmet should keep the base oxygen capacity");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
        helper.assertValueEqual(MoonSurvival.oxygenCapacity(player), MoonSurvival.MAX_OXYGEN_TICKS,
                "The pressure helmet should double oxygen capacity");
        MoonSurvival.refill(player, MoonSurvival.MAX_OXYGEN_TICKS);
        helper.assertValueEqual(MoonSurvival.oxygen(player), MoonSurvival.MAX_OXYGEN_TICKS,
                "An equipped oxygen helmet should accept the expanded reserve");

        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.PRESSURE_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AstralContent.PRESSURE_LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AstralContent.PRESSURE_BOOTS.get()));
        helper.assertTrue(MoonSurvival.hasFullPressureSuit(player), "All four suit pieces should activate pressure protection");
        helper.assertTrue(MoonSurvival.exposedToCold(FlightSite.EUROPA, player, false),
                "The original pressure suit does not insulate against Europa's cold");
        helper.assertFalse(MoonSurvival.exposedToCold(FlightSite.EUROPA, player, true),
                "A powered habitat protects against the cold");
        helper.assertFalse(MoonSurvival.exposedToCold(FlightSite.EUROPA_ORBIT, player, false),
                "Europa's cold is a surface hazard");
        helper.assertTrue(MoonSurvival.exposedToCold(FlightSite.TRITON, player, false),
                "A regular pressure suit is not sufficient on Triton");
        helper.assertFalse(MoonSurvival.exposedToCold(FlightSite.TRITON_ORBIT, player, false),
                "Triton's cold does not affect its orbital station");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.THERMAL_CHESTPLATE.get()));
        helper.assertFalse(MoonSurvival.exposedToCold(FlightSite.EUROPA, player, false),
                "The thermal chestplate should insulate against Europa's cold");
        helper.assertFalse(MoonSurvival.exposedToCold(FlightSite.TRITON, player, false),
                "The same thermal chestplate should insulate against Triton's cold");
        helper.assertTrue(MoonSurvival.hasFullPressureSuit(player),
                "The thermal chestplate must also seal the pressure suit");
        helper.assertFalse(MoonSurvival.hasPressureProtection(FlightSite.PROXIMA_B, player),
                "Thermal insulation does not reinforce the suit for Proxima b");
        helper.assertTrue(MoonSurvival.hasPressureProtection(FlightSite.MARS, player),
                "Existing pressure suits must still protect explorers elsewhere");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get()));
        helper.assertTrue(MoonSurvival.hasPressureProtection(FlightSite.PROXIMA_B, player),
                "A complete reinforced suit should protect an explorer on Proxima b");
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        helper.assertFalse(MoonSurvival.hasPressureProtection(FlightSite.PROXIMA_B, player),
                "The reinforced chestplate alone must not seal an incomplete suit");
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AstralContent.PRESSURE_LEGGINGS.get()));
        MoonSurvival.setOxygen(player, 100);
        player.tickCount = 0;
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 99, "The full suit should still consume oxygen over time");
        player.tickCount = 1;
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 99, "The full suit should skip every other oxygen tick");
        player.tickCount = 2;
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 98, "The full suit should resume oxygen consumption on alternate ticks");

        player.setSprinting(true);
        player.tickCount = 3;
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 97, "Sprinting in a full suit drains oxygen every tick");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        MoonSurvival.setOxygen(player, 1);
        MoonSurvival.tickOxygen(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 0, "Sprinting cannot drain below zero");

        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);double original=gravity.getValue();
        MoonSurvival.syncLunarGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original/6)<1e-5,"Moon gravity attribute must be one sixth");
        MoonSurvival.syncLunarGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original/6)<1e-5,"Repeated ticks must not stack gravity");
        MoonSurvival.syncLunarGravity(player,false);helper.assertTrue(Math.abs(gravity.getValue()-original)<1e-5,"Exiting Moon must restore gravity");
        MoonSurvival.syncEuropanGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original*0.134)<1e-5,"Europa gravity must be 13.4 percent");
        MoonSurvival.syncEuropanGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original*0.134)<1e-5,"Europa gravity must not stack");
        MoonSurvival.syncEuropanGravity(player,false);helper.assertTrue(Math.abs(gravity.getValue()-original)<1e-5,"Exiting Europa restores gravity");
        MoonSurvival.syncProximanGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original*.30)<1e-5,"Proxima gravity must be thirty percent");
        MoonSurvival.syncProximanGravity(player,true);helper.assertTrue(Math.abs(gravity.getValue()-original*.30)<1e-5,"Proxima gravity must not stack");
        MoonSurvival.syncProximanGravity(player,false);helper.assertTrue(Math.abs(gravity.getValue()-original)<1e-5,"Exiting Proxima restores gravity");
        helper.succeed();
    }

    private static void unprotectedSuffocation(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        float before = player.getHealth();
        MoonSurvival.applyUnprotectedDamage(player);
        helper.assertTrue(player.getHealth() < before, "An unprotected player should take oxygen-deprivation damage immediately");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.PRESSURE_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AstralContent.PRESSURE_LEGGINGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AstralContent.PRESSURE_BOOTS.get()));
        before = player.getHealth();
        MoonSurvival.applyUnprotectedDamage(player);
        helper.assertValueEqual(player.getHealth(), before, "A full pressure suit should prevent immediate vacuum damage");
        helper.succeed();
    }

    private static void habitatRecharge(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MoonSurvival.setOxygen(player, 100);
        MoonSurvival.replenishInHabitat(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), 102,
                "A pressurized habitat should replenish oxygen slowly while preventing consumption");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
        MoonSurvival.setOxygen(player, MoonSurvival.MAX_OXYGEN_TICKS - 1);
        MoonSurvival.replenishInHabitat(player);
        helper.assertValueEqual(MoonSurvival.oxygen(player), MoonSurvival.MAX_OXYGEN_TICKS,
                "Habitat replenishment should respect the equipped helmet capacity");
        helper.succeed();
    }

    private static void outpost(GameTestHelper helper) {
        var outpostId = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost");
        var registries = helper.getLevel().registryAccess();
        var outpost = registries.lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, outpostId)).value();
        helper.assertTrue(outpost instanceof LunarOutpostStructure, "The lunar outpost must load as a worldgen structure");
        var biome = registries.lookupOrThrow(Registries.BIOME)
                .getOrThrow(ResourceKey.create(Registries.BIOME, MoonSurvival.MOON_DIMENSION));
        var biomeSource = new FixedBiomeSource(biome);
        var settingsKey = ResourceKey.create(Registries.NOISE_SETTINGS, MoonSurvival.MOON_DIMENSION);
        var settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(settingsKey);
        helper.assertValueEqual(16 % settings.value().noiseSettings().getCellWidth(), 0,
                "Lunar noise cells must tile the full chunk width without leaving ungenerated strips");
        helper.assertTrue(settings.value().defaultBlock().is(dev.astralindustries.registry.Machines.MOONSTONE.get()),
                "The lunar relief must use Moonstone as its host rock");
        var generator = new NoiseBasedChunkGenerator(biomeSource, settings);
        long seed = 42L;
        var random = RandomState.create(registries, settingsKey, seed);
        var templates = helper.getLevel().getServer().getStructureManager();
        var dome = templates.get(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_dome_r2"));
        helper.assertTrue(dome.isPresent(), "The lunar glass dome template must load from its NBT resource");
        helper.assertValueEqual(dome.orElseThrow().getSize().getX(), 27, "Lunar dome width");
        helper.assertValueEqual(dome.orElseThrow().getSize().getY(), 12, "Lunar dome height");
        helper.assertValueEqual(dome.orElseThrow().getSize().getZ(), 27, "Lunar dome depth");
        var height = LevelHeightAccessor.create(0, 256);
        var onIsland = new Structure.GenerationContext(registries, generator, biomeSource, random,
                templates, seed, new ChunkPos(0, 0), height, outpost.biomes()::contains);
        var pieces = outpost.findValidGenerationPoint(onIsland)
                .map(stub -> stub.getPiecesBuilder().build().pieces());
        helper.assertTrue(pieces.isPresent() && pieces.get().size() == 1,
                "A lunar site must materialize exactly one outpost piece");
        for (long sampleSeed : new long[]{42L, 517L, -29395L}) {
            var sampleNoise = RandomState.create(registries, settingsKey, sampleSeed);
            var context = new Structure.GenerationContext(registries, generator, biomeSource, sampleNoise,
                    templates, sampleSeed, new ChunkPos(32, -32), height, outpost.biomes()::contains);
            var site = outpost.findValidGenerationPoint(context);
            helper.assertTrue(site.isPresent(), "A lunar site must resolve above the floor in seed " + sampleSeed);
            for (int x : new int[]{-1025, -1024, 0, 511, 512}) {
                for (int z : new int[]{-1025, -1024, 0, 511, 512}) {
                    var column = generator.getBaseColumn(x, z, height, sampleNoise);
                    for (int y = 0; y <= 30; y++) {
                        helper.assertTrue(column.getBlock(y).is(dev.astralindustries.registry.Machines.MOONSTONE.get()),
                                "Missing lunar ground in seed " + sampleSeed + " at " + x + ", " + y + ", " + z);
                    }
                }
            }
        }
        helper.assertBlockPresent(Blocks.SEA_LANTERN, new BlockPos(18, 3, 15));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 0));
        var chest = helper.getBlockEntity(new BlockPos(30, 1, 18), ChestBlockEntity.class);
        int canisters = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack.is(AstralContent.OXYGEN_CANISTER.get())) canisters += stack.getCount();
        }
        helper.assertTrue(canisters >= 1 && canisters <= 2, "The outpost supply chest must give one or two canisters");
        helper.succeed();
    }

    private MoonGameTest() {}
}
