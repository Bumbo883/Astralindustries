package dev.astralindustries.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** A04 inc. 4: client-side celestial sky preferences (AS-08.2). Gameplay unaffected. */
public final class ClientSkyConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CELESTIAL_ENABLED;
    public static final ModConfigSpec.BooleanValue OVERWORLD_CELESTIAL;

    static {
        var builder = new ModConfigSpec.Builder();
        CELESTIAL_ENABLED = builder
                .comment("Master switch for the Astral celestial sky in custom dimensions. False restores the vanilla sky everywhere.")
                .define("celestialSkyEnabled", true);
        OVERWORLD_CELESTIAL = builder
                .comment("Use the Astral celestial sky in the Overworld instead of the vanilla sky (default: vanilla).")
                .define("overworldCelestialSky", false);
        SPEC = builder.build();
    }

    private ClientSkyConfig() {}
}
