package dev.astralindustries.fauna;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetFaunaGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_fauna"),
                        (Consumer<GameTestHelper>) PlanetFaunaGameTest::checkHabitats));
    }

    private static void checkHabitats(GameTestHelper helper) {
        var level = helper.getLevel();
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        for (var species : PlanetSpecies.values()) {
            var type = PlanetFauna.type(species);
            var entity = type.create(level, EntitySpawnReason.TRIGGERED);
            helper.assertTrue(entity != null && entity.species() == species, "Entity factory: " + species.id());
            helper.assertTrue(entity.getMaxHealth() == species.health(), "Health: " + species.id());
            helper.assertTrue(entity.isNoGravity() == (species == PlanetSpecies.AMBER_FLOATER),
                    "Only Titan's floater should hover");
            helper.assertTrue(!species.canSpawn(level, helper.absolutePos(BlockPos.ZERO)),
                    "Fauna must not spawn naturally on Earth: " + species.id());
            for (var habitat : PlanetSpecies.values()) {
                var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, habitat.habitat().dimension())).value();
                var list = biome.getMobSettings().getMobs(type.getCategory());
                helper.assertTrue(list.unwrap().stream().anyMatch(entry -> entry.value().type() == type) == (species == habitat),
                        "Biome spawn lists must keep " + species.id() + " exclusive to " + species.habitat());
            }
        }

        var triton = SurveyTarget.at(FlightSite.TRITON);
        var relay = triton.siteCenter(level.getSeed(), -3, 5);
        helper.assertTrue(PlanetSpecies.ICE_WARDEN.nearRelay(level.getSeed(), relay.atY(90)),
                "A warden must be eligible near a relay at any surface elevation");
        var distant = new BlockPos(-3 * SurveyTarget.REGION, 90, 5 * SurveyTarget.REGION);
        helper.assertTrue(!PlanetSpecies.ICE_WARDEN.nearRelay(level.getSeed(), distant),
                "A warden must not spawn far from a relay");
        helper.succeed();
    }
}
