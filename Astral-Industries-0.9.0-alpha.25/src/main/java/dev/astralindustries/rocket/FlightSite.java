package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public enum FlightSite {
    EARTH(Level.OVERWORLD.identifier(), 1, 0),
    MOON(id("moon"), 1, 8),
    STATION(id("orbital_station"), 1, 4),
    MARS(id("mars"), 2, 10),
    EUROPA(id("europa"), 3, 14),
    TITAN(id("titan"), 4, 20),
    TRITON(id("triton"), 5, 28),
    MOON_ORBIT(MOON), MARS_ORBIT(MARS), EUROPA_ORBIT(EUROPA), TITAN_ORBIT(TITAN), TRITON_ORBIT(TRITON),
    PROXIMA_B(id("proxima_b"), 6, 40), EVENTIDE(id("eventide"), 6, 40); // EH-1 provisional fuel, not final balance

    private final Identifier dimension;
    private final int minimumTier;
    private final int fuel;
    private final FlightSite surface;

    FlightSite(Identifier dimension, int minimumTier, int fuel) {
        this(dimension, minimumTier, fuel, null);
    }

    FlightSite(FlightSite surface) {
        this(id(surface.dimension.getPath() + "_orbit"), surface.minimumTier(), surface.fuel, surface);
    }

    FlightSite(Identifier dimension, int minimumTier, int fuel, FlightSite surface) {
        this.dimension = dimension;
        this.minimumTier = minimumTier;
        this.fuel = fuel;
        this.surface = surface;
    }

    public boolean isStation() { return this == STATION || surface != null; }
    public FlightSite surface() { return surface; }

    public FlightSite orbit() {
        for (var site : values()) {
            if (site.surface == this) return site;
        }
        return null;
    }

    public Identifier dimension() { return dimension; }
    public int minimumTier() { return minimumTier; }

    public static FlightSite at(Level world) {
        return byDimension(world.dimension().identifier());
    }

    static FlightSite byDimension(Identifier id) {
        for (FlightSite site : values()) {
            if (site.dimension.equals(id)) return site;
        }
        return null;
    }

    public static FlightSite fromChart(ItemStack chart) {
        if (chart.is(AstralContent.LUNAR_CHART.get())) return MOON;
        if (chart.is(AstralContent.ORBITAL_CHART.get())) return STATION;
        if (chart.is(AstralContent.MARS_CHART.get())) return MARS;
        if (chart.is(AstralContent.EUROPA_CHART.get())) return EUROPA;
        if (chart.is(AstralContent.TITAN_CHART.get())) return TITAN;
        if (chart.is(AstralContent.TRITON_CHART.get())) return TRITON;
        if (chart.is(AstralContent.PROXIMA_CHART.get())) return PROXIMA_B;
        return null;
    }

    public Component label() {
        return Component.translatable("destination.astral_industries." + dimension.getPath());
    }

    public static int transitTicks(FlightSite origin, FlightSite destination) {
        if (origin == destination) return 0;
        if (origin == PROXIMA_B || destination == PROXIMA_B || origin == EVENTIDE || destination == EVENTIDE) return 32 * 20;
        return (2 + fuelCost(origin, destination) / 2) * 20;
    }

    static boolean canFly(RocketProfile profile, FlightSite origin, FlightSite destination) {
        return profile != null && origin != null && destination != null
                && (origin != EVENTIDE && destination != EVENTIDE || profile == RocketProfile.TIER_6 && (origin == EARTH || destination == EARTH)) && profile.tier() >= Math.max(origin.minimumTier, destination.minimumTier);
    }

    public static int fuelCost(FlightSite origin, FlightSite destination) {
        if (origin == destination) return RocketLaunchPadBlock.NAVIGATION_FUEL_COST;
        if (origin.surface == destination || destination.surface == origin) return 4;
        return Math.max(origin.fuel, destination.fuel);
    }

    public static boolean usesCryogenicFuel(FlightSite origin, FlightSite destination) {
        return origin != destination && (origin.cryogenic() || destination.cryogenic());
    }

    private boolean cryogenic() {
        return this == TITAN || this == TRITON || this == PROXIMA_B || this == EVENTIDE || surface == TITAN || surface == TRITON;
    }

    static int departureFuel(FlightSite origin, FlightSite destination, boolean landingModule) {
        if (origin != destination && (destination == PROXIMA_B || destination == EVENTIDE || landingModule && origin != PROXIMA_B && origin != EVENTIDE)) {
            return roundTripFuel(origin, destination);
        }
        return fuelCost(origin, destination);
    }

    public static int roundTripFuel(FlightSite origin, FlightSite destination) {
        return fuelCost(origin, destination) + fuelCost(destination, origin);
    }

    static int minimumTier(FlightSite origin, FlightSite destination) {
        return Math.max(origin.minimumTier, destination.minimumTier);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, name);
    }
}
