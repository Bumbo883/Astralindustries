package dev.astralindustries.orbit;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarCraterFeature;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-02: protect registered legacy biome/resource references before regional worldgen changes. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetaryWorldgenBaselineGameTest {
    private static final Map<String, List<String>> LEGACY_FEATURES = Map.of(
            "moon", List.of("survey_site", "lunar_ilmenite_ore", "lunar_crystal_ore", "lunar_ice_ore"),
            "mars", List.of("survey_site", "martian_hematite_ore", "martian_crystal_ore", "mars_secondary_ore"),
            "europa", List.of("survey_site", "europa_salt_ore", "europa_secondary_ore"),
            "titan", List.of("survey_site", "titan_compound_ore", "titan_secondary_ore", "titan_copper_ore"),
            "triton", List.of("survey_site", "triton_crystal_ore", "triton_secondary_ore"),
            "proxima_b", List.of("proxima_amethyst", "proxima_crystal_ore"));

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_worldgen_baseline"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verify);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_ice_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyLunarIceFields);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_region_source"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyLunarRegionSource);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "mars_hematite_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyMarsHematiteFields);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "europa_salt_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyEuropaSaltFields);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "titan_compound_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyTitanCompoundFields);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "triton_crystal_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyTritonCrystalFields);
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "proxima_crystal_fields"),
                    (Consumer<GameTestHelper>) PlanetaryWorldgenBaselineGameTest::verifyProximaCrystalFields);
        });
    }

    private static void verify(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var features = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        var settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS);

        for (var entry : LEGACY_FEATURES.entrySet()) {
            String id = entry.getKey();
            var location = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id);
            var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, location));
            helper.assertTrue(!settings.getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, location))
                            .value().defaultBlock().isAir(),
                    id + " legacy noise settings lack solid terrain");

            for (String featureId : entry.getValue()) {
                var featureKey = ResourceKey.create(Registries.PLACED_FEATURE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, featureId));
                var feature = features.getOrThrow(featureKey);
                helper.assertTrue(biome.value().getGenerationSettings().features().stream()
                                .flatMap(group -> group.stream()).anyMatch(placed -> placed.equals(feature)),
                        id + " lost existing resource/site " + featureId);
            }
        }
        helper.succeed();
    }

    private static void verifyLunarIceFields(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var features = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        var region = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_ice_fields"))).value();
        var legacy = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon"))).value();
        for (String id : List.of("survey_site", "lunar_ilmenite_ore", "lunar_crystal_ore")) {
            var feature = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id)));
            helper.assertTrue(region.getGenerationSettings().hasFeature(feature.value())
                            && legacy.getGenerationSettings().hasFeature(feature.value()),
                    "Both lunar regions must preserve " + id);
        }
        var normalIce = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_ice_ore")));
        var richIce = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_ice_fields_ore")));
        helper.assertTrue(legacy.getGenerationSettings().hasFeature(normalIce.value())
                        && region.getGenerationSettings().hasFeature(richIce.value())
                        && !region.getGenerationSettings().hasFeature(normalIce.value())
                        && richIce.value().feature().equals(normalIce.value().feature()),
                "Ice fields must use the same mineral with their own placement, not duplicate both");
        helper.succeed();
    }

    private static void verifyLunarRegionSource(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        LevelStem dimension = readDimension(helper, "moon");
        helper.assertTrue(dimension.generator() instanceof NoiseBasedChunkGenerator, "Moon must use noise terrain");
        var generator = (NoiseBasedChunkGenerator) dimension.generator();
        var legacy = registries.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon")));
        var iceFields = registries.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_ice_fields")));
        helper.assertTrue(generator.getBiomeSource().possibleBiomes().containsAll(List.of(legacy, iceFields)),
                "Moon must generate both its legacy biome and ice fields");
        var craterFeature = registries.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(ResourceKey.create(
                Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_crater")));
        for (var biome : List.of(legacy, iceFields)) {
            helper.assertTrue(biome.value().getGenerationSettings().features().stream().flatMap(group -> group.stream())
                    .anyMatch(craterFeature::equals), "Crater decoration must be present in both lunar biomes");
        }
        var structureSets = registries.lookupOrThrow(Registries.STRUCTURE_SET);
        var settingsKey = ResourceKey.create(Registries.NOISE_SETTINGS,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon"));
        var height = LevelHeightAccessor.create(0, 256);
        for (long seed : new long[]{42L, 517L, -29395L}) {
            helper.assertFalse(LunarCraterFeature.isAllowed(seed,
                    new LunarCraterFeature.Crater(100, 0, 28, 8, 3, 0), structureSets),
                    "Crater footprints must not reach the landing area");
            var bunker = dev.astralindustries.moon.MoonAnchorPlacement.anchorsForSeed(seed, 1500, 3).getFirst();
            helper.assertFalse(LunarCraterFeature.isAllowed(seed, new LunarCraterFeature.Crater(
                    bunker.getMiddleBlockX(), bunker.getMiddleBlockZ(), 28, 8, 3, 0), structureSets),
                    "Crater footprints must not reach a bunker anchor");
            int allowed = 0;
            for (int rx = -3; rx <= 3; rx++) for (int rz = -3; rz <= 3; rz++) {
                var crater = LunarCraterFeature.candidate(seed, rx, rz);
                if (crater == null || !LunarCraterFeature.isAllowed(seed, crater, structureSets)) continue;
                allowed++;
                helper.assertTrue(crater.equals(LunarCraterFeature.candidate(seed, rx, rz)),
                        "Adjacent generation must agree on the crater candidate");
                helper.assertTrue(crater.profile(crater.x(), crater.z()) == -crater.depth()
                                && crater.profile(crater.x() + crater.radius() * 2, crater.z()) == 0,
                        "A crater must have a recessed floor and taper back to the base terrain");
                boolean rim = false;
                for (int x = crater.x() + crater.radius() / 2; x < crater.x() + crater.radius() * 2; x++) {
                    rim |= crater.profile(x, crater.z()) > 0;
                }
                helper.assertTrue(rim, "A crater must raise a rim along its outer slope");
            }
            helper.assertTrue(allowed > 0 && allowed < 49, "Crater candidates must be sparse but reachable in seed " + seed);
            var random = RandomState.create(registries, settingsKey, seed);
            var sampler = random.sampler();
            int legacyCount = 0;
            int iceCount = 0;
            for (int x = -1200; x <= 1200; x += 120) {
                for (int z = -1200; z <= 1200; z += 120) {
                    var biome = generator.getBiomeSource().getNoiseBiome(x, 16, z, sampler);
                    if (biome.equals(legacy)) legacyCount++;
                    if (biome.equals(iceFields)) iceCount++;
                }
            }
            helper.assertTrue(legacyCount > 0 && iceCount > 0,
                    "Both lunar regions must be reachable in new chunks for seed " + seed
                            + " (legacy=" + legacyCount + ", ice=" + iceCount + ")");
            for (int x : new int[]{-512, 0, 512}) {
                for (int z : new int[]{-512, 0, 512}) {
                    var column = generator.getBaseColumn(x, z, height, random);
                    helper.assertTrue(column.getBlock(25).is(dev.astralindustries.registry.Machines.MOONSTONE.get()),
                            "Lunar landing foundation changed at " + x + ", " + z + " in seed " + seed);
                }
            }
            // LandingApproach uses the deck at y=80; new terrain must keep that space clear.
            var deckColumn = generator.getBaseColumn(0, 0, height, random);
            for (int y = 72; y <= 80; y++) {
                helper.assertTrue(deckColumn.getBlock(y).isAir(),
                        "Lunar terrain intrudes into the y=80 landing deck in seed " + seed + " at y=" + y);
            }
            helper.assertTrue(deckColumn.getBlock(40).is(dev.astralindustries.registry.Machines.MOONSTONE.get()),
                    "Lunar landing area lost solid ground below the deck in seed " + seed);
        }
        helper.succeed();
    }

    private static void verifyMarsHematiteFields(GameTestHelper helper) {
        verifyOreRegion(helper, "mars", "mars_hematite_fields", "martian_hematite_ore",
                "martian_hematite_fields_ore", List.of("survey_site", "martian_crystal_ore", "mars_secondary_ore"));
    }

    private static void verifyEuropaSaltFields(GameTestHelper helper) {
        verifyOreRegion(helper, "europa", "europa_salt_fields", "europa_salt_ore",
                "europa_salt_fields_ore", List.of("survey_site", "europa_secondary_ore"));
    }

    private static void verifyTitanCompoundFields(GameTestHelper helper) {
        verifyOreRegion(helper, "titan", "titan_compound_fields", "titan_compound_ore",
                "titan_compound_fields_ore", List.of("survey_site", "titan_secondary_ore", "titan_copper_ore"));
    }

    private static void verifyTritonCrystalFields(GameTestHelper helper) {
        verifyOreRegion(helper, "triton", "triton_crystal_fields", "triton_crystal_ore",
                "triton_crystal_fields_ore", List.of("survey_site", "triton_secondary_ore"));
    }

    private static void verifyProximaCrystalFields(GameTestHelper helper) {
        verifyOreRegion(helper, "proxima_b", "proxima_crystal_fields", "proxima_crystal_ore",
                "proxima_crystal_fields_ore", List.of("proxima_amethyst"));
    }

    private static void verifyOreRegion(GameTestHelper helper, String world, String regionalBiome,
                                        String ore, String regionalOreId, List<String> commonFeatures) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var features = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        var worldId = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, world);
        var legacy = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, worldId));
        var fields = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, regionalBiome)));
        for (String id : commonFeatures) {
            var feature = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).value();
            helper.assertTrue(fields.value().getGenerationSettings().hasFeature(feature),
                    "The region must preserve " + id);
        }
        var standardOre = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, ore))).value();
        var regionalOre = features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, regionalOreId))).value();
        helper.assertTrue(regionalOre.feature().equals(standardOre.feature())
                        && legacy.value().getGenerationSettings().hasFeature(standardOre)
                        && fields.value().getGenerationSettings().hasFeature(regionalOre)
                        && !fields.value().getGenerationSettings().hasFeature(standardOre),
                "The regional placement must use the original ore without duplicating its placement");

        var generator = (NoiseBasedChunkGenerator) readDimension(helper, world).generator();
        var settingsKey = ResourceKey.create(Registries.NOISE_SETTINGS, worldId);
        var settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(settingsKey);
        var fixedGenerator = new NoiseBasedChunkGenerator(new FixedBiomeSource(legacy), settings);
        var bounds = settings.value().noiseSettings();
        var height = LevelHeightAccessor.create(bounds.minY(), bounds.height());
        for (long seed : new long[]{42L, 517L, -29395L}) {
            var random = RandomState.create(registries, settingsKey, seed);
            int oldBiome = 0;
            int newBiome = 0;
            for (int x = -1200; x <= 1200; x += 120) {
                for (int z = -1200; z <= 1200; z += 120) {
                    var biome = generator.getBiomeSource().getNoiseBiome(x, 16, z, random.sampler());
                    if (biome.equals(legacy)) oldBiome++;
                    if (biome.equals(fields)) newBiome++;
                }
            }
            helper.assertTrue(oldBiome > 0 && newBiome > 0,
                    "Both " + world + " regions must generate in seed " + seed);
            for (int x : new int[]{-96, 0, 96}) {
                var column = generator.getBaseColumn(x, x, height, random);
                var fixed = fixedGenerator.getBaseColumn(x, x, height, random);
                for (int y = bounds.minY(); y < bounds.minY() + bounds.height(); y++) {
                    helper.assertTrue(column.getBlock(y).equals(fixed.getBlock(y)),
                            "Regional biome changed the terrain or landing column in seed " + seed + " at y=" + y);
                }
            }
        }
        helper.succeed();
    }

    private static LevelStem readDimension(GameTestHelper helper, String name) {
        var id = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "dimension/" + name + ".json");
        var resource = helper.getLevel().getServer().getResourceManager().getResource(id).orElseThrow();
        try (var reader = resource.openAsReader()) {
            var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
            return LevelStem.CODEC.parse(ops, JsonParser.parseReader(reader)).getOrThrow();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read dimension " + name, e);
        }
    }
}
