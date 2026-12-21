package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import dev.astralindustries.AstralIndustries;

/** A05 inc. 1: per-player catalog discoveries recorded through the optical telescope. */
public final class CelestialDiscoveryData extends SavedData {
    private static final Codec<Set<String>> ID_SET = Codec.STRING.listOf()
            .xmap(ids -> new LinkedHashSet<>(ids), ids -> new java.util.ArrayList<>(ids));
    static final Codec<Map<UUID, Set<String>>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, ID_SET);
    private static final SavedDataType<CelestialDiscoveryData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial_discoveries"),
            CelestialDiscoveryData::new, CODEC.xmap(CelestialDiscoveryData::new, data -> data.discoveries));

    private final Map<UUID, Set<String>> discoveries = new LinkedHashMap<>();

    CelestialDiscoveryData() {}

    CelestialDiscoveryData(Map<UUID, Set<String>> discoveries) { this.discoveries.putAll(discoveries); }

    public static CelestialDiscoveryData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean isDiscovered(UUID player, String bodyId) {
        return discoveries.getOrDefault(player, Set.of()).contains(bodyId);
    }

    Map<UUID, Set<String>> discoveries() { return discoveries; }

    /** Returns true when this is a new discovery for the player. */
    public boolean record(UUID player, String bodyId) {
        var owned = discoveries.computeIfAbsent(player, ignored -> new LinkedHashSet<>());
        boolean added = owned.add(bodyId);
        if (added) setDirty();
        return added;
    }

    public Set<String> discovered(UUID player) {
        return Set.copyOf(discoveries.getOrDefault(player, Set.of()));
    }

    public int count(UUID player) {
        return discoveries.getOrDefault(player, Set.of()).size();
    }
}
