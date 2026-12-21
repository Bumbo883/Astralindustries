package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Shared, persistent per-installation restoration state for the dome (T4) and
 * mining complex (T5) panels. Keys derive from the structure start (dimension +
 * structure id + bounding-box minimum), so already-generated structures keep
 * working and restoration is a property of the installation, not the player.
 */
public final class LunarInstallationData extends SavedData {
    private static final Codec<Set<String>> ID_SET = Codec.STRING.listOf()
            .xmap(ids -> new LinkedHashSet<>(ids), ids -> new java.util.ArrayList<>(ids));
    private static final SavedDataType<LunarInstallationData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_installations"),
            LunarInstallationData::new, ID_SET.xmap(LunarInstallationData::new, data -> data.restored));

    private final Set<String> restored = new LinkedHashSet<>();

    LunarInstallationData() {}

    LunarInstallationData(Set<String> restored) { this.restored.addAll(restored); }

    public static LunarInstallationData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean isRestored(String key) { return restored.contains(key); }

    public void markRestored(String key) {
        if (restored.add(key)) setDirty();
    }
}
