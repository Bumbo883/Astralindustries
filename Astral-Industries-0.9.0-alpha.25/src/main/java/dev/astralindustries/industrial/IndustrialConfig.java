package dev.astralindustries.industrial;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class IndustrialConfig {
    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.IntValue GENERATOR_FE_PER_TICK;
    static final ModConfigSpec.IntValue PRESS_FE_PER_TICK;
    static final ModConfigSpec.IntValue TRANSFER_FE_PER_TICK;
    static final ModConfigSpec.IntValue CABLE_SEARCH_LIMIT;

    static {
        var builder = new ModConfigSpec.Builder();
        GENERATOR_FE_PER_TICK = builder.defineInRange("generatorFePerTick", 80, 1, 40_000);
        PRESS_FE_PER_TICK = builder.defineInRange("pressFePerTick", 40, 1, 20_000);
        TRANSFER_FE_PER_TICK = builder.defineInRange("transferFePerTick", 1000, 1, 1000);
        CABLE_SEARCH_LIMIT = builder
                .comment("Maximum cable blocks traversed by a single energy route search (TA-02 network bound).")
                .defineInRange("cableSearchLimit", 128, 16, 2048);
        SPEC = builder.build();
    }

    private IndustrialConfig() {}
}
