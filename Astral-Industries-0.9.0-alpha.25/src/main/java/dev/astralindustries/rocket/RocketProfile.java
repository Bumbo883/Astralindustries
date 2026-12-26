package dev.astralindustries.rocket;

public enum RocketProfile {
    TIER_1(16, 1), TIER_2(24, 2), TIER_3(32, 3),
    TIER_4(48, 4), TIER_5(64, 5), CARGO(48, 0), TIER_6(96, 6), INTERSTELLAR_CARGO(96, 0), DEEP_SPACE_CARGO(96, 0);

    public static final int MAX_CAPACITY = 96;
    private final int fuelCapacity;
    private final int tier;

    RocketProfile(int fuelCapacity, int tier) {
        this.fuelCapacity = fuelCapacity;
        this.tier = tier;
    }

    public int fuelCapacity() { return fuelCapacity; }
    public int tier() { return tier; }
    public boolean canBoard() { return tier > 0; }
    public boolean carriesCargo() { return this == CARGO || this == INTERSTELLAR_CARGO || this == DEEP_SPACE_CARGO; }
    public boolean hasCryogenicTank() { return tier >= 4 || this == INTERSTELLAR_CARGO; }
}
