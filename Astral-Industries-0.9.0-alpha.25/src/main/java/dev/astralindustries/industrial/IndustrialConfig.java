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
        SPEC = builder.build();
    }

    private IndustrialConfig() {}
}
