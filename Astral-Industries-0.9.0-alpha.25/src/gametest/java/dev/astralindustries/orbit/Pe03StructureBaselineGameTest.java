package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarOutpostStructure;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** PE-03 baseline: lock existing structure/template/loot contracts before shared dungeon work. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class Pe03StructureBaselineGameTest {
    private static final List<String> SURVEY_BIOMES = List.of(
            "moon", "moon_ice_fields", "mars", "mars_hematite_fields", "europa", "europa_salt_fields",
            "titan", "titan_compound_fields", "triton", "triton_crystal_fields");
    private static final List<String> NO_SURVEY_BIOMES = List.of("proxima_b", "proxima_crystal_fields");

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "pe03_structure_baseline"),
                    (Consumer<GameTestHelper>) Pe03StructureBaselineGameTest::verify);
        });
    }

    private static void verify(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var outpostKey = ResourceKey.create(Registries.STRUCTURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost"));
        var outpost = registries.lookupOrThrow(Registries.STRUCTURE).getOrThrow(outpostKey).value();
        helper.assertTrue(outpost instanceof LunarOutpostStructure,
                "The lunar outpost must stay the custom lunar outpost structure");

        var biomeRegistry = registries.lookupOrThrow(Registries.BIOME);
        var moonHolder = biomeRegistry.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon")));
        var iceHolder = biomeRegistry.getOrThrow(ResourceKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon_ice_fields")));
        var structureBiomes = outpost.biomes();
        helper.assertTrue(structureBiomes.contains(moonHolder) && structureBiomes.contains(iceHolder),
                "The lunar outpost structure must generate in both lunar biomes (six-tier proposal)");

        var set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outposts")))
                .value();
        boolean listed = set.structures().stream()
                .anyMatch(entry -> outpostKey.equals(entry.structure().unwrapKey().orElse(null)));
        helper.assertTrue(listed, "The lunar outpost structure set must list the outpost");
        helper.assertTrue(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
                "Lunar outpost placement must stay random-spread with data-configured spacing");

        var pools = registries.lookupOrThrow(Registries.TEMPLATE_POOL);
        helper.assertTrue(pools.containsKey(ResourceKey.create(Registries.TEMPLATE_POOL,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost"))),
                "The lunar outpost template pool must exist");
        var resources = helper.getLevel().getServer().getResourceManager();
        for (String template : List.of("lunar_outpost", "lunar_dome")) {
            helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                            AstralIndustries.MOD_ID, "structure/" + template + ".nbt")).isPresent(),
                    "Structure template resource must exist: " + template);
        }

        // Loot tables are data-driven and not exposed through RegistryAccess in
        // the GameTest server; their JSON resources are loaded by the server at
        // startup, so assert the resource contract instead of a registry lookup.
        helper.assertTrue(resources.getResource(Identifier.fromNamespaceAndPath(
                        AstralIndustries.MOD_ID, "loot_table/chests/lunar_outpost.json")).isPresent(),
                "The lunar outpost chest loot table resource must exist");

        var survey = registries.lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "survey_site")))
                .value();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        for (String id : SURVEY_BIOMES) {
            var settings = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).value().getGenerationSettings();
            helper.assertTrue(settings.hasFeature(survey), "Survey sites must stay in " + id);
        }
        for (String id : NO_SURVEY_BIOMES) {
            var settings = biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                    Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, id))).value().getGenerationSettings();
            helper.assertFalse(settings.hasFeature(survey), "Proxima biomes must not gain survey sites implicitly: " + id);
        }
        helper.succeed();
    }
}
