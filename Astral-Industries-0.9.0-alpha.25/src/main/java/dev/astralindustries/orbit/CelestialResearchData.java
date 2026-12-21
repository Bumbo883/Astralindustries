package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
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

/**
 * A05 inc. 3 (§5 research lines, Stellar row): per-player research unlocks bought
 * with stellar data (discoveries earned through telescopes/observatories).
 * Balance = discoveries - spent, always recomputed server-side from both stores.
 */
public final class CelestialResearchData extends SavedData {
    public static final String RADIO_ARRAY = "radio_array";
    public static final String DEEP_FIELD = "deep_field";

    private record Research(Set<String> unlocks, int spent) {
        private static final Codec<Set<String>> UNLOCKS = Codec.STRING.listOf()
                .xmap(ids -> new LinkedHashSet<>(ids), ids -> new java.util.ArrayList<>(ids));
        static final Codec<Research> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UNLOCKS.fieldOf("unlocks").forGetter(Research::unlocks),
                Codec.INT.fieldOf("spent").forGetter(Research::spent)
        ).apply(instance, Research::new));
    }

    private static final Codec<Map<UUID, Research>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Research.CODEC);
    private static final SavedDataType<CelestialResearchData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial_research"),
            CelestialResearchData::new, CODEC.xmap(CelestialResearchData::new, data -> data.research));

    private final Map<UUID, Research> research = new LinkedHashMap<>();

    CelestialResearchData() {}

    CelestialResearchData(Map<UUID, Research> research) { this.research.putAll(research); }

    public static CelestialResearchData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean hasUnlock(UUID player, String unlockId) {
        var state = research.get(player);
        return state != null && state.unlocks().contains(unlockId);
    }

    public int spent(UUID player) {
        var state = research.get(player);
        return state == null ? 0 : state.spent();
    }

    /** Available stellar data: discoveries minus already-spent points. */
    public int balance(UUID player, CelestialDiscoveryData discoveries) {
        return discoveries.count(player) - spent(player);
    }

    /** Buys an unlock if affordable and not owned; returns true on success. */
    public boolean purchase(UUID player, String unlockId, int cost, CelestialDiscoveryData discoveries) {
        if (hasUnlock(player, unlockId)) return false;
        if (balance(player, discoveries) < cost) return false;
        var state = research.getOrDefault(player, new Research(Set.of(), 0));
        var unlocks = new LinkedHashSet<>(state.unlocks());
        unlocks.add(unlockId);
        research.put(player, new Research(Set.copyOf(unlocks), state.spent() + cost));
        setDirty();
        return true;
    }
}
