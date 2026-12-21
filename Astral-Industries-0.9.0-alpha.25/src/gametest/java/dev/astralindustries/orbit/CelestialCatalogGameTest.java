package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class CelestialCatalogGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial_catalog"),
                (Consumer<GameTestHelper>) CelestialCatalogGameTest::catalog));
    }

    private static void catalog(GameTestHelper helper) {
        var catalog = CelestialCatalog.DEFAULT;

        // Catalog integrity (AS-01): all destinations have bodies, parentage resolves.
        for (String id : List.of("sun", "earth", "moon", "mars", "jupiter", "europa", "saturn", "titan",
                "neptune", "triton", "proxima_centauri", "proxima_b", "black_hole")) {
            helper.assertTrue(catalog.contains(id), "Missing celestial body: " + id);
        }
        helper.assertTrue(catalog.body("saturn").ringed(), "Saturn must be ringed");
        helper.assertValueEqual(catalog.body("black_hole").type(), CelestialBody.Type.BLACK_HOLE, "Black hole type");

        // Observer mapping (AS-03): orbits see their surface body's sky.
        helper.assertValueEqual(CelestialCatalog.observerBody(FlightSite.MARS_ORBIT), "mars", "Mars orbit observer");
        helper.assertValueEqual(CelestialCatalog.observerBody(FlightSite.STATION), "earth", "Station observer");
        helper.assertValueEqual(CelestialCatalog.observerBody(FlightSite.PROXIMA_B), "proxima_b", "Proxima b observer");

        // Moon keeps a constant stylized distance from Earth across epochs.
        for (long epoch : new long[]{0, 100_000, 999_999}) {
            double distance = catalog.position("moon", epoch).distanceTo(catalog.position("earth", epoch));
            helper.assertTrue(Math.abs(distance - 7.0) < 0.01, "Moon distance drifted at epoch " + epoch + ": " + distance);
        }

        // Sun direction from Earth points back toward the shared origin.
        Vec3 sunDir = catalog.apparentDirection("earth", "sun", 123_456);
        Vec3 towardOrigin = catalog.position("earth", 123_456).scale(-1).normalize();
        helper.assertTrue(sunDir.dot(towardOrigin) > 0.99, "Sun direction incoherent from Earth");

        // The in-world replacement for the vanilla sky follows the existing day clock.
        Vec3 sunrise = catalog.skyDirection("earth", "sun", 0, 0);
        Vec3 sunset = catalog.skyDirection("earth", "sun", 0, 12_000);
        Vec3 moonrise = catalog.skyDirection("earth", "moon", 0, 12_000);
        helper.assertTrue(sunrise.x > 0.99 && sunset.x < -0.99, "Sun does not cross east to west");
        helper.assertTrue(sunset.dot(moonrise) < -0.99, "Moon must rise opposite the setting Sun");
        helper.assertTrue(catalog.skyDirection("earth", "sun", 0, 6_000).y > 0.99, "Sun not overhead at noon");
        helper.assertTrue(catalog.skyDirection("earth", "moon", 0, 18_000).y > 0.99, "Moon not overhead at midnight");
        helper.assertTrue(catalog.skyElevation("earth", "sun", 0, 6_000) > 0.99
                && catalog.skyElevation("earth", "sun", 0, 18_000) < -0.99,
                "Telescope Sun horizon differs from the rendered sky");
        for (long dayTime : new long[]{0, 6_000, 11_999, 24_000, -24_000}) {
            helper.assertTrue(CelestialCatalog.visibleInOverworldSky("sun", dayTime)
                            && !CelestialCatalog.visibleInOverworldSky("moon", dayTime)
                            && !CelestialCatalog.visibleInOverworldSky("mars", dayTime)
                            && !CelestialCatalog.visibleInOverworldSky("black_hole", dayTime),
                    "Daytime Overworld should draw only the Sun at " + dayTime);
        }
        for (long dayTime : new long[]{12_000, 18_000, 23_999, -6_000}) {
            helper.assertTrue(CelestialCatalog.visibleInOverworldSky("moon", dayTime)
                            && CelestialCatalog.visibleInOverworldSky("mars", dayTime)
                            && CelestialCatalog.visibleInOverworldSky("black_hole", dayTime),
                    "Nighttime Overworld should allow celestial bodies at " + dayTime);
        }
        for (String first : List.of("sun", "mars", "jupiter", "saturn", "neptune")) {
            for (String second : List.of("sun", "mars", "jupiter", "saturn", "neptune")) {
                if (first.compareTo(second) >= 0) continue;
                helper.assertTrue(catalog.skyDirection("earth", first, 0, 0)
                                .dot(catalog.skyDirection("earth", second, 0, 0)) < 0.9,
                        first + " and " + second + " still overlap in the reference sky");
            }
        }
        helper.assertTrue(catalog.skyDirection("earth", "black_hole", 0, 0).y > 0.05,
                "Distant black hole remains below the sky horizon");
        float marsSize = catalog.skyDiscRadius("earth", "mars", 10);
        float jupiterSize = catalog.skyDiscRadius("earth", "jupiter", 10);
        float saturnWithRings = catalog.skyDiscRadius("earth", "saturn", 10) * 2.34F;
        helper.assertTrue(marsSize > jupiterSize && jupiterSize > saturnWithRings,
                "Distant Mars/Jupiter/Saturn visual size order");
        helper.assertTrue(catalog.skyDiscRadius("earth", "proxima_b", 10)
                        > catalog.skyDiscRadius("earth", "neptune", 10),
                "Distant Proxima b/Neptune visual size order");
        helper.assertTrue(catalog.skyDiscRadius("moon", "earth", 10) == 10,
                "Earth must remain dominant when seen from the Moon");
        helper.assertTrue(catalog.skyDiscRadius("earth", "mars", 10) < 1.4F
                        && catalog.skyDiscRadius("earth", "jupiter", 10) < 1.05F,
                "Distant planet discs have not been reduced");
        helper.assertTrue(catalog.skyDiscRadius("earth", "black_hole", 10) >= 0.75F,
                "Black hole silhouette too small to resolve its accretion disc");
        for (String observer : List.of("earth", "moon", "mars")) {
            for (long epoch : new long[]{0, 600_000, 3_000_000}) {
                helper.assertTrue(catalog.skyDirection(observer, "jupiter", epoch, epoch)
                                .dot(catalog.skyDirection(observer, "saturn", epoch, epoch)) < 0.75,
                        "Jupiter and Saturn crowded from " + observer + " at " + epoch);
            }
        }

        // Earth rises above Mars' local horizon within two local days (AS-03 fixture).
        boolean visible = false;
        for (long epoch = 0; epoch < 2 * 24_000L && !visible; epoch += 500) {
            visible = catalog.elevation("mars", "earth", epoch) > 0.25;
        }
        helper.assertTrue(visible, "Earth never rises above the horizon from Mars in two local days");

        // Proxima b orbits its own star, not the Sun.
        double proximaDistance = catalog.position("proxima_b", 42_000).distanceTo(catalog.position("proxima_centauri", 42_000));
        helper.assertTrue(Math.abs(proximaDistance - 22.0) < 0.01, "Proxima b orbit radius drifted: " + proximaDistance);

        // Validation rejects broken catalogs.
        helper.assertTrue(rejected(() -> new CelestialCatalog(List.of(
                CelestialBody.root("a", "x.a", CelestialBody.Type.STAR, Vec3.ZERO, 1),
                CelestialBody.root("a", "x.a2", CelestialBody.Type.STAR, Vec3.ZERO, 1)))), "Duplicate ids accepted");
        helper.assertTrue(rejected(() -> new CelestialCatalog(List.of(
                new CelestialBody("orphan", "x.o", CelestialBody.Type.PLANET, "missing", 10, 1000, 0, 0, 1)))),
                "Missing parent accepted");
        helper.assertTrue(rejected(() -> new CelestialCatalog(List.of(
                new CelestialBody("a", "x.a", CelestialBody.Type.PLANET, "b", 10, 1000, 0, 0, 1),
                new CelestialBody("b", "x.b", CelestialBody.Type.PLANET, "a", 10, 1000, 0, 0, 1)))),
                "Parent cycle accepted");

        helper.succeed();
    }

    private static boolean rejected(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }
}
