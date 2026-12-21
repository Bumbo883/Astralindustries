package dev.astralindustries.orbit;

import net.minecraft.world.phys.Vec3;

/**
 * A04/AS-01: one catalogued celestial body. Orbital values are stylized (documented
 * artistic scale, spec §2.2): circular inclined orbits around the parent body,
 * signed period (negative = retrograde), fixed offset for root systems.
 */
public record CelestialBody(
        String id,
        String nameKey,
        Type type,
        String parentId,
        double orbitRadius,
        long periodTicks,
        double phaseRadians,
        double inclinationRadians,
        double visualRadius,
        Vec3 fixedOffset,
        boolean ringed,
        double spinTiltRadians,
        long dayPeriodTicks) {

    public enum Type { STAR, PLANET, MOON, BLACK_HOLE }

    public CelestialBody(String id, String nameKey, Type type, String parentId,
                         double orbitRadius, long periodTicks, double phaseRadians,
                         double inclinationRadians, double visualRadius) {
        this(id, nameKey, type, parentId, orbitRadius, periodTicks, phaseRadians,
                inclinationRadians, visualRadius, Vec3.ZERO, false, 0.41, 24_000L);
    }

    public static CelestialBody root(String id, String nameKey, Type type, Vec3 fixedOffset, double visualRadius) {
        return new CelestialBody(id, nameKey, type, null, 0, 0, 0, 0, visualRadius, fixedOffset, false, 0, 0);
    }

    public static CelestialBody ringed(String id, String nameKey, Type type, String parentId,
                                       double orbitRadius, long periodTicks, double phaseRadians,
                                       double inclinationRadians, double visualRadius) {
        return new CelestialBody(id, nameKey, type, parentId, orbitRadius, periodTicks, phaseRadians,
                inclinationRadians, visualRadius, Vec3.ZERO, true, 0.41, 24_000L);
    }
}
