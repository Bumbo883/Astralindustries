package dev.astralindustries.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** A04 inc. 4: client-side celestial sky preferences (AS-08.2). Gameplay unaffected. */
public final class ClientSkyConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CELESTIAL_ENABLED;
    public static final ModConfigSpec.BooleanValue OVERWORLD_CELESTIAL;
    public static final ModConfigSpec.BooleanValue ASTRONOMICAL_EVENTS;

    static {
        var builder = new ModConfigSpec.Builder();
        CELESTIAL_ENABLED = builder
                .comment("Master switch for the Astral celestial sky in custom dimensions. False restores the vanilla sky everywhere.")
                .define("celestialSkyEnabled", true);
        OVERWORLD_CELESTIAL = builder
                .comment("Use the Astral night sky in the Overworld (daytime and heavy weather retain vanilla).")
                .define("overworldCelestialSky", true);
        ASTRONOMICAL_EVENTS = builder.comment("Show temporary Overworld astronomical event effects; no gameplay changes.").define("astronomicalEvents",true);
        SPEC = builder.build();
    }

    private ClientSkyConfig() {}
}

