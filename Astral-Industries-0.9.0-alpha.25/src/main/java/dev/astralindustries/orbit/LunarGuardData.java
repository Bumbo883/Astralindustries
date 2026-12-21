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
 * Persistent record of bunker resident-guard spawns (one key per installation cell).
 * A marked cell never spawns again — no duplication on re-entry, reload or multiplayer,
 * and no guard farming by chunk cycling. Unmarked blocked cells retry on later loads.
 */
public final class LunarGuardData extends SavedData {
    private static final Codec<Set<String>> ID_SET = Codec.STRING.listOf()
            .xmap(ids -> new LinkedHashSet<>(ids), ids -> new java.util.ArrayList<>(ids));
    private static final SavedDataType<LunarGuardData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_bunker_guards"),
            LunarGuardData::new, ID_SET.xmap(LunarGuardData::new, data -> data.spawned));

    private final Set<String> spawned = new LinkedHashSet<>();

    LunarGuardData() {}

    LunarGuardData(Set<String> spawned) { this.spawned.addAll(spawned); }

    public static LunarGuardData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean hasSpawned(String key) { return spawned.contains(key); }

    public void markSpawned(String key) {
        if (spawned.add(key)) setDirty();
    }
}
