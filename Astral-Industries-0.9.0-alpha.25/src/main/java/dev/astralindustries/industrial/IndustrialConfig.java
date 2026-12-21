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
    public static final ModConfigSpec.IntValue ALLOY_SMELTER_FE_PER_TICK;
    public static final ModConfigSpec.IntValue OXYGENATOR_FE_PER_TICK;
    public static final ModConfigSpec.IntValue ORBITAL_REFINER_FE_PER_TICK;
    public static final ModConfigSpec.IntValue OIL_REFINERY_FE_PER_TICK;
    public static final ModConfigSpec.IntValue OIL_PUMP_FE_PER_TICK;
    public static final ModConfigSpec.IntValue ANTIMATTER_SYNTHESIS_FE_PER_TICK;
    public static final ModConfigSpec.IntValue DARK_ENERGY_FE_PER_WORK_UNIT;
    public static final ModConfigSpec.IntValue HABITAT_PRESSURE_FE_PER_TICK;
    public static final ModConfigSpec.IntValue PRESS_WORK_TICKS;
    public static final ModConfigSpec.IntValue ALLOY_SMELTER_WORK_TICKS;
    public static final ModConfigSpec.IntValue OXYGENATOR_WORK_TICKS;
    public static final ModConfigSpec.IntValue ORBITAL_REFINER_WORK_TICKS;
    public static final ModConfigSpec.IntValue OIL_PUMP_WORK_TICKS;
    public static final ModConfigSpec.IntValue OIL_REFINERY_WORK_TICKS;
    public static final ModConfigSpec.IntValue ANTIMATTER_SYNTHESIS_WORK_TICKS;
    public static final ModConfigSpec.IntValue DARK_ENERGY_WORK_PER_CELL;
    public static final ModConfigSpec.IntValue DYSON_COLLECTOR_FUEL;
    public static final ModConfigSpec.IntValue DYSON_COLLECTOR_DURATION;
    public static final ModConfigSpec.IntValue DYSON_SEGMENT_FUEL;
    public static final ModConfigSpec.IntValue DYSON_SEGMENT_DURATION;
    public static final ModConfigSpec.IntValue BLACK_HOLE_COLLECTOR_FUEL;
    public static final ModConfigSpec.IntValue BLACK_HOLE_COLLECTOR_DURATION;
    public static final ModConfigSpec.IntValue BLACK_HOLE_STABILIZER_FUEL;
    public static final ModConfigSpec.IntValue BLACK_HOLE_STABILIZER_DURATION;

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
        ALLOY_SMELTER_FE_PER_TICK = builder
                .comment("FE consumed per tick by the alloy smelter while working.")
                .defineInRange("alloySmelterFePerTick", 40, 1, 10_000);
        OXYGENATOR_FE_PER_TICK = builder
                .comment("FE consumed per tick by the oxygenator while working.")
                .defineInRange("oxygenatorFePerTick", 40, 1, 10_000);
        ORBITAL_REFINER_FE_PER_TICK = builder
                .comment("FE consumed per tick by the orbital refiner while working (also its receive limit).")
                .defineInRange("orbitalRefinerFePerTick", 1, 1, 10_000);
        OIL_REFINERY_FE_PER_TICK = builder
                .comment("FE consumed per tick by the oil refinery while working.")
                .defineInRange("oilRefineryFePerTick", 8, 1, 10_000);
        OIL_PUMP_FE_PER_TICK = builder
                .comment("FE consumed per tick by the oil pump while extracting.")
                .defineInRange("oilPumpFePerTick", 6, 1, 10_000);
        ANTIMATTER_SYNTHESIS_FE_PER_TICK = builder
                .comment("FE consumed per tick by the antimatter synthesizer while working.")
                .defineInRange("antimatterSynthesisFePerTick", 128, 1, 100_000);
        DARK_ENERGY_FE_PER_WORK_UNIT = builder
                .comment("FE consumed per work unit by dark energy receivers (60.000 work units per cell).")
                .defineInRange("darkEnergyFePerWorkUnit", 1, 1, 1000);
        HABITAT_PRESSURE_FE_PER_TICK = builder
                .comment("FE consumed per tick by an active habitat pressure controller.")
                .defineInRange("habitatPressureFePerTick", 1, 0, 1000);
        PRESS_WORK_TICKS = builder
                .comment("Ticks per press operation. Applies to progress already in flight on reload.")
                .defineInRange("pressWorkTicks", 100, 20, 2000);
        ALLOY_SMELTER_WORK_TICKS = builder
                .comment("Ticks per alloy smelter operation. Applies to progress already in flight on reload.")
                .defineInRange("alloySmelterWorkTicks", 160, 20, 2000);
        OXYGENATOR_WORK_TICKS = builder
                .comment("Ticks per oxygenator operation. Applies to progress already in flight on reload.")
                .defineInRange("oxygenatorWorkTicks", 300, 20, 2000);
        ORBITAL_REFINER_WORK_TICKS = builder
                .comment("Ticks per orbital refiner operation. Applies to progress already in flight on reload.")
                .defineInRange("orbitalRefinerWorkTicks", 200, 20, 2000);
        OIL_PUMP_WORK_TICKS = builder
                .comment("Ticks per oil pump extraction. Applies to progress already in flight on reload.")
                .defineInRange("oilPumpWorkTicks", 80, 20, 2000);
        OIL_REFINERY_WORK_TICKS = builder
                .comment("Ticks per oil refinery operation. Applies to progress already in flight on reload.")
                .defineInRange("oilRefineryWorkTicks", 100, 20, 2000);
        ANTIMATTER_SYNTHESIS_WORK_TICKS = builder
                .comment("Ticks per antimatter synthesis operation. Applies to progress already in flight on reload.")
                .defineInRange("antimatterSynthesisWorkTicks", 600, 20, 5000);
        DARK_ENERGY_WORK_PER_CELL = builder
                .comment("Work units per dark energy cell. Applies to progress already in flight on reload.")
                .defineInRange("darkEnergyWorkPerCell", 60_000, 1000, 500_000);
        DYSON_COLLECTOR_FUEL = builder
                .comment("Rocket fuel for one Dyson collector shipment (before destination surcharge).")
                .defineInRange("dysonCollectorFuel", 14, 1, 1000);
        DYSON_COLLECTOR_DURATION = builder
                .comment("Duration in ticks of one Dyson collector shipment.")
                .defineInRange("dysonCollectorDuration", 240, 20, 100_000);
        DYSON_SEGMENT_FUEL = builder
                .comment("Rocket fuel for one Dyson segment shipment (before destination surcharge).")
                .defineInRange("dysonSegmentFuel", 20, 1, 1000);
        DYSON_SEGMENT_DURATION = builder
                .comment("Duration in ticks of one Dyson segment shipment.")
                .defineInRange("dysonSegmentDuration", 360, 20, 100_000);
        BLACK_HOLE_COLLECTOR_FUEL = builder
                .comment("Rocket fuel for one black hole collector shipment (before destination surcharge).")
                .defineInRange("blackHoleCollectorFuel", 24, 1, 1000);
        BLACK_HOLE_COLLECTOR_DURATION = builder
                .comment("Duration in ticks of one black hole collector shipment.")
                .defineInRange("blackHoleCollectorDuration", 600, 20, 100_000);
        BLACK_HOLE_STABILIZER_FUEL = builder
                .comment("Rocket fuel for one black hole stabilizer shipment (before destination surcharge).")
                .defineInRange("blackHoleStabilizerFuel", 32, 1, 1000);
        BLACK_HOLE_STABILIZER_DURATION = builder
                .comment("Duration in ticks of one black hole stabilizer shipment.")
                .defineInRange("blackHoleStabilizerDuration", 800, 20, 100_000);
        SPEC = builder.build();
    }

    private IndustrialConfig() {}
}
