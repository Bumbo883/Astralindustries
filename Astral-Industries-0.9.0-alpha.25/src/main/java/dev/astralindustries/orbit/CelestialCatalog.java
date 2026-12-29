package dev.astralindustries.orbit;

import dev.astralindustries.rocket.FlightSite;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/**
 * A04/AS-01+03: shared celestial catalog and stylized orbital model.
 * Positions derive from a common epoch (world game time), so every client agrees
 * without per-frame networking; nothing here spawns entities or chunks.
 */
public final class CelestialCatalog {
    private static final long DAY = 24_000L;

    private final Map<String, CelestialBody> bodies;

    public CelestialCatalog(List<CelestialBody> bodies) {
        Map<String, CelestialBody> byId = new LinkedHashMap<>();
        for (var body : bodies) {
            if (body.id() == null || body.id().isBlank()) throw new IllegalArgumentException("Body id required");
            if (byId.putIfAbsent(body.id(), body) != null) throw new IllegalArgumentException("Duplicate body id: " + body.id());
            if (body.visualRadius() <= 0) throw new IllegalArgumentException("visualRadius must be positive: " + body.id());
            if (body.orbitRadius() < 0) throw new IllegalArgumentException("orbitRadius must not be negative: " + body.id());
            if (body.parentId() != null && body.periodTicks() == 0) throw new IllegalArgumentException("Orbital period required: " + body.id());
        }
        for (var body : bodies) {
            if (body.parentId() != null && !byId.containsKey(body.parentId())) {
                throw new IllegalArgumentException("Unknown parent " + body.parentId() + " for " + body.id());
            }
            var seen = new java.util.LinkedHashSet<String>();
            String cursor = body.id();
            while (cursor != null) {
                if (!seen.add(cursor)) throw new IllegalArgumentException("Cycle in catalog parentage at " + cursor);
                var current = byId.get(cursor);
                cursor = current == null ? null : current.parentId();
            }
        }
        this.bodies = Map.copyOf(byId);
    }

    public CelestialBody body(String id) { return bodies.get(id); }
    public boolean contains(String id) { return bodies.containsKey(id); }
    public List<CelestialBody> bodies() { return List.copyOf(bodies.values()); }

    /** Absolute stylized position: parent chain sum of inclined circular orbits. */
    public Vec3 position(String id, long epochTicks) {
        var body = bodies.get(id);
        if (body == null) throw new IllegalArgumentException("Unknown body: " + id);
        Vec3 base = body.parentId() == null ? body.fixedOffset() : position(body.parentId(), epochTicks);
        if (body.parentId() == null || body.orbitRadius() == 0) return base;
        double angle = body.phaseRadians() + 2.0 * Math.PI * epochTicks / body.periodTicks();
        double sin = Math.sin(angle);
        var local = new Vec3(
                Math.cos(angle) * body.orbitRadius(),
                sin * body.orbitRadius() * Math.sin(body.inclinationRadians()),
                sin * body.orbitRadius() * Math.cos(body.inclinationRadians()));
        return base.add(local);
    }

    /** Unit direction from observer body to target body in the shared sky frame. */
    public Vec3 apparentDirection(String observerId, String targetId, long epochTicks) {
        var delta = position(targetId, epochTicks).subtract(position(observerId, epochTicks));
        double length = delta.length();
        return length < 1.0E-9 ? Vec3.ZERO : delta.scale(1.0 / length);
    }

    /** Overworld display policy only; orbital positions and telescope discovery are unchanged. */
    public static boolean visibleInOverworldSky(String targetId, long dayTime) {
        return "sun".equals(targetId) || isOverworldNight(dayTime);
    }

    public static boolean isOverworldNight(long dayTime) {
        return Math.floorMod(dayTime, DAY) >= DAY / 2;
    }

    /**
     * Stylized view direction. The orbital catalog remains unchanged, but the Earth's
     * replacement Sun/Moon follow the vanilla day clock, and the other planetary
     * families occupy distinct azimuths rather than stacking next to the star.
     */
    public Vec3 skyDirection(String observerId, String targetId, long epochTicks, long dayTime) {
        if ("earth".equals(observerId) && ("sun".equals(targetId) || "moon".equals(targetId))) {
            double angle = 2.0 * Math.PI * Math.floorMod(dayTime, DAY) / DAY;
            Vec3 sun = new Vec3(Math.cos(angle), Math.sin(angle), 0);
            return "sun".equals(targetId) ? sun : sun.scale(-1);
        }

        Vec3 direction = apparentDirection(observerId, targetId, epochTicks);
        // Keep the observer's parent in its true direction: Earth from the Moon,
        // Jupiter from Europa, Saturn from Titan, Neptune from Triton.
        if (targetId.equals(bodies.get(observerId).parentId())) return direction;
        double degrees = switch (targetId) {
            case "earth", "moon" -> 110;
            case "mars" -> 70;
            case "jupiter", "europa" -> 145;
            case "saturn", "titan" -> 50;
            case "neptune", "triton" -> 50;
            default -> 0;
        };
        if (degrees == 0) return direction;
        double angle = Math.toRadians(degrees);
        return new Vec3(direction.x * Math.cos(angle) - direction.z * Math.sin(angle),
                direction.y,
                direction.x * Math.sin(angle) + direction.z * Math.cos(angle));
    }

    /** Visual-only rotation shared with the terrestrial star atlas: longitude increases
     * once per day around the vertical axis. Orbital catalog and telescope unchanged. */
    public static double overworldStarfieldTurn(long dayTime) {
        return Math.floorMod(dayTime, DAY) * 2.0 * Math.PI / DAY;
    }
    public static Vec3 rotateOverworldStarfield(Vec3 direction, long dayTime) {
        double turn=overworldStarfieldTurn(dayTime), c=Math.cos(turn), s=Math.sin(turn);
        return new Vec3(direction.x*c-direction.z*s,direction.y,direction.x*s+direction.z*c);
    }

    /** The telescope uses the same Earth Sun/Moon horizon as the rendered sky. */
    public double skyElevation(String observerId, String targetId, long epochTicks, long dayTime) {
        if ("earth".equals(observerId) && ("sun".equals(targetId) || "moon".equals(targetId))) {
            return skyDirection(observerId, targetId, epochTicks, dayTime).y;
        }
        return elevation(observerId, targetId, epochTicks);
    }

    /**
     * Elevation of the target above the observer's local horizon (sin of altitude).
     * The observer's "up" rotates around its tilted spin axis once per local day (AS-03).
     */
    public double elevation(String observerId, String targetId, long epochTicks) {
        var observer = bodies.get(observerId);
        if (observer == null || observer.dayPeriodTicks() <= 0) return apparentDirection(observerId, targetId, epochTicks).y;
        double tilt = observer.spinTiltRadians();
        var axis = new Vec3(Math.sin(tilt), Math.cos(tilt), 0);
        var e1 = new Vec3(Math.cos(tilt), -Math.sin(tilt), 0);
        var e2 = axis.cross(e1);
        double phase = 2.0 * Math.PI * epochTicks / observer.dayPeriodTicks();
        var up = e1.scale(Math.cos(phase)).add(e2.scale(Math.sin(phase)));
        return apparentDirection(observerId, targetId, epochTicks).dot(up);
    }

    /** Approximate angular radius in radians under the stylized scale. */
    public double angularRadius(String observerId, String targetId, long epochTicks) {
        var target = bodies.get(targetId);
        double distance = position(targetId, epochTicks).distanceTo(position(observerId, epochTicks));
        if (target == null || distance <= 0) return 0;
        return Math.asin(Math.min(1.0, target.visualRadius() / distance));
    }

    /** Artistic sky radius in renderer units; local parent views retain their natural scale. */
    public float skyDiscRadius(String observerId, String targetId, float naturalRadius) {
        if (targetId.equals(body(observerId).parentId())
                && !targetId.equals("sun") && !targetId.equals("proxima_centauri")) return naturalRadius;
        if ("sun".equals(targetId)) {
            return "earth".equals(observerId) ? naturalRadius * 0.25F : Math.min(naturalRadius, 3.5F);
        }
        if ("moon".equals(targetId) && "earth".equals(observerId)) return naturalRadius * 0.25F;
        return switch (targetId) {
            case "mars" -> 1.05F;
            case "jupiter" -> 0.79F;
            case "saturn" -> 0.30F;
            case "proxima_b" -> 0.41F;
            case "neptune" -> 0.24F;
            case "proxima_centauri" -> 0.45F;
            case "black_hole" -> 0.85F;
            case "earth" -> 0.64F;
            case "europa", "titan", "triton" -> 0.29F;
            case "moon" -> 0.24F;
            default -> naturalRadius;
        };
    }

    /** Body whose sky an observer at the given flight site sees (orbits use their surface body). */
    public static String observerBody(FlightSite site) {
        if (site == null) return null;
        var body = site.surface() != null ? site.surface() : site;
        return switch (body) {
            case EARTH, STATION -> "earth";
            case MOON -> "moon";
            case MARS -> "mars";
            case EUROPA -> "europa";
            case TITAN -> "titan";
            case TRITON -> "triton";
            case PROXIMA_B -> "proxima_b";
            default -> null;
        };
    }

    public static final CelestialCatalog DEFAULT = new CelestialCatalog(List.of(
            CelestialBody.root("sun", "celestial.astral_industries.sun", CelestialBody.Type.STAR, Vec3.ZERO, 18),
            new CelestialBody("earth", "celestial.astral_industries.earth", CelestialBody.Type.PLANET, "sun", 100, 365 * DAY, 0.7, 0.0, 2.5),
            new CelestialBody("moon", "celestial.astral_industries.moon", CelestialBody.Type.MOON, "earth", 7, 655_200, 2.1, 0.09, 0.9),
            new CelestialBody("mars", "celestial.astral_industries.mars", CelestialBody.Type.PLANET, "sun", 152, 687 * DAY, 3.4, 0.03, 3.4),
            new CelestialBody("jupiter", "celestial.astral_industries.jupiter", CelestialBody.Type.PLANET, "sun", 520, 4333 * DAY, 5.1, 0.02, 14),
            new CelestialBody("europa", "celestial.astral_industries.europa", CelestialBody.Type.MOON, "jupiter", 10, 85_200, 1.2, 0.01, 1.8),
            CelestialBody.ringed("saturn", "celestial.astral_industries.saturn", CelestialBody.Type.PLANET, "sun", 950, 10_759 * DAY, 2.8, 0.04, 12),
            new CelestialBody("titan", "celestial.astral_industries.titan", CelestialBody.Type.MOON, "saturn", 11, 384_000, 4.0, 0.0, 2.2),
            new CelestialBody("neptune", "celestial.astral_industries.neptune", CelestialBody.Type.PLANET, "sun", 1580, 60_190 * DAY, 0.9, 0.03, 11),
            new CelestialBody("triton", "celestial.astral_industries.triton", CelestialBody.Type.MOON, "neptune", 9, -141_120, 5.5, 0.35, 2.0),
            CelestialBody.root("proxima_centauri", "celestial.astral_industries.proxima_centauri", CelestialBody.Type.STAR,
                    new Vec3(-60_000, 18_000, 42_000), 25),
            new CelestialBody("proxima_b", "celestial.astral_industries.proxima_b", CelestialBody.Type.PLANET, "proxima_centauri", 22, 268_800, 1.9, 0.05, 4.5),
            CelestialBody.root("black_hole", "celestial.astral_industries.black_hole", CelestialBody.Type.BLACK_HOLE,
                    new Vec3(45_000, 12_000, -90_000), 30)
    ));
}
