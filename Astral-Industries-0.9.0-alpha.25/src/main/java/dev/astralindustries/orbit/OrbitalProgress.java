package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class OrbitalProgress {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AstralIndustries.MOD_ID);
    private static final Supplier<AttachmentType<Boolean>> SATELLITE = ATTACHMENTS.register("satellite_deployed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("satellite_deployed")).build());
    private static final Supplier<AttachmentType<Boolean>> SURVEYED = ATTACHMENTS.register("moon_surveyed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("moon_surveyed")).build());
    private static final Supplier<AttachmentType<Boolean>> OUTPOST_SURVEYED = ATTACHMENTS.register("lunar_outpost_surveyed",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("lunar_outpost_surveyed")).copyOnDeath().build());

    public static void register(net.neoforged.bus.api.IEventBus modBus) { ATTACHMENTS.register(modBus); }
    public static boolean hasSatellite(Player player) { return player.getData(SATELLITE); }
    public static boolean hasSurveyed(Player player) { return player.getData(SURVEYED); }
    public static void deploySatellite(Player player) { player.setData(SATELLITE, true); }
    public static void recordSurvey(Player player) { player.setData(SURVEYED, true); }
    static boolean hasOutpostSurvey(Player player) { return player.getData(OUTPOST_SURVEYED); }
    static void recordOutpostSurvey(Player player) { player.setData(OUTPOST_SURVEYED, true); }

    private OrbitalProgress() {}
}
