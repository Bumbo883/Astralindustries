package dev.astralindustries.industrial;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class IndustrialConfig {
    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.IntValue GENERATOR_FE_PER_TICK;
    static final ModConfigSpec.IntValue PRESS_FE_PER_TICK;
    static final ModConfigSpec.IntValue TRANSFER_FE_PER_TICK;
    static final ModConfigSpec.IntValue CABLE_SEARCH_LIMIT;
    public static final ModConfigSpec.IntValue GENERATOR_FUEL_TICKS;
    public static final ModConfigSpec.IntValue MINING_DRONE_FE_PER_TICK;
    public static final ModConfigSpec.IntValue MINING_DRONE_CAPACITY;
    public static final ModConfigSpec.IntValue MINING_DRONE_WORK_TICKS;
    public static final ModConfigSpec.IntValue GENERATOR_CAPACITY;
    public static final ModConfigSpec.IntValue BATTERY_CAPACITY;
    public static final ModConfigSpec.IntValue DARK_ENERGY_BATTERY_CAPACITY;
    public static final ModConfigSpec.IntValue SATELLITE_FUEL;
    public static final ModConfigSpec.IntValue ROVER_FUEL;
    public static final ModConfigSpec.IntValue DRONE_FUEL;
    public static final ModConfigSpec.IntValue SATELLITE_DURATION;
    public static final ModConfigSpec.IntValue ROVER_DURATION;
    public static final ModConfigSpec.IntValue DRONE_DURATION;

    static {
        var builder = new ModConfigSpec.Builder();
        GENERATOR_FE_PER_TICK = builder.defineInRange("generatorFePerTick", 80, 1, 40_000);
        PRESS_FE_PER_TICK = builder.defineInRange("pressFePerTick", 40, 1, 20_000);
        TRANSFER_FE_PER_TICK = builder.defineInRange("transferFePerTick", 1000, 1, 1000);
        CABLE_SEARCH_LIMIT = builder
                .comment("Maximum cable blocks traversed by a single energy route search (TA-02 network bound).")
                .defineInRange("cableSearchLimit", 128, 16, 2048);
        GENERATOR_FUEL_TICKS = builder
                .comment("Ticks one coal burns in the generator. FE per coal = ticks * generatorFePerTick.")
                .defineInRange("generatorFuelTicks", 1600, 20, 20_000);
        MINING_DRONE_FE_PER_TICK = builder
                .comment("FE consumed per tick while a mining drone extracts one block.")
                .defineInRange("miningDroneFePerTick", 20, 1, 1000);
        MINING_DRONE_CAPACITY = builder
                .comment("Mining drone energy buffer in FE. Applies when a drone block entity is created (restart/reload).")
                .defineInRange("miningDroneCapacity", 48_000, 1000, 1_000_000);
        MINING_DRONE_WORK_TICKS = builder
                .comment("Ticks a mining drone needs to extract one ore block.")
                .defineInRange("miningDroneWorkTicks", 100, 20, 2000);
        GENERATOR_CAPACITY = builder
                .comment("Coal generator energy buffer in FE. Applies when a generator block entity is created.")
                .defineInRange("generatorCapacity", 40_000, 1000, 10_000_000);
        BATTERY_CAPACITY = builder
                .comment("Standard energy battery capacity in FE. Applies when a battery block entity is created.")
                .defineInRange("batteryCapacity", 1_000_000, 10_000, 100_000_000);
        DARK_ENERGY_BATTERY_CAPACITY = builder
                .comment("Dark energy battery capacity in FE. Applies when a battery block entity is created.")
                .defineInRange("darkEnergyBatteryCapacity", 8_000_000, 10_000, 100_000_000);
        SATELLITE_FUEL = builder
                .comment("Rocket fuel consumed by one orbital satellite mission (before destination surcharge).")
                .defineInRange("satelliteFuel", 8, 1, 1000);
        ROVER_FUEL = builder
                .comment("Rocket fuel consumed by one rover deployment mission (before destination surcharge).")
                .defineInRange("roverFuel", 12, 1, 1000);
        DRONE_FUEL = builder
                .comment("Rocket fuel consumed by one remote mining drone mission (before destination surcharge).")
                .defineInRange("droneFuel", 16, 1, 1000);
        SATELLITE_DURATION = builder
                .comment("Duration in ticks of one orbital satellite mission (before destination surcharge).")
                .defineInRange("satelliteDuration", 200, 20, 100_000);
        ROVER_DURATION = builder
                .comment("Duration in ticks of one rover deployment mission (before destination surcharge).")
                .defineInRange("roverDuration", 400, 20, 100_000);
        DRONE_DURATION = builder
                .comment("Duration in ticks of one remote mining drone mission (before destination surcharge).")
                .defineInRange("droneDuration", 600, 20, 100_000);
        SPEC = builder.build();
    }

    private IndustrialConfig() {}
}
