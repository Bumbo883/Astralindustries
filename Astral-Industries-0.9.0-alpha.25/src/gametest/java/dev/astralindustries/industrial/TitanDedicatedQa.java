package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Test-only opt-in for the real-dimension dedicated-server audit. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanDedicatedQa {
    private static int remaining;

    @SubscribeEvent
    static void start(ServerStartedEvent event) {
        if (!Boolean.getBoolean("astral.titanDedicatedQa")) return;
        var server = event.getServer();
        var source = server.createCommandSourceStack();
        server.getCommands().performPrefixedCommand(source, "test run astral_industries:" + System.getProperty("astral.qa.titanTest", "titan_polymer_line"));
        remaining = 400;
    }

    @SubscribeEvent
    static void stop(ServerTickEvent.Post event) {
        if (remaining > 0 && --remaining == 0) event.getServer().halt(false);
    }
}
