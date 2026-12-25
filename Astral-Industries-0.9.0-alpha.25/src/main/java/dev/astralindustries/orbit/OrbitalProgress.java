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

    /** Optional lunar expedition objectives (PE-03 stage 1): per-player, persistent, never progression gates. */
    public enum LunarObjective { VESSEL, SITE, OUTPOST, DOME, MINING, BUNKER }

    private static final Supplier<AttachmentType<Integer>> MARS_OBJECTIVES = ATTACHMENTS.register("mars_expeditions",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("mars_expeditions")).copyOnDeath().build());

    public static int marsBitmask(Player player) { return player.getData(MARS_OBJECTIVES); }

    public static void completeMars(Player player, int bit) {
        player.setData(MARS_OBJECTIVES, marsBitmask(player) | (1 << bit));
    }

    private static final Supplier<AttachmentType<Integer>> EUROPA_OBJECTIVES = ATTACHMENTS.register("europa_expeditions",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("europa_expeditions")).copyOnDeath().build());

    /** PE-06.1 Europa objectives: OBSERVATORY (module chest); MINING/RESEARCH follow with the surface structures.
     *  LAB (PE-06.2) appended at the end — ordinals are persisted bits, never reorder. */
    public enum EuropaObjective { OBSERVATORY, MINE, STATION, LAB }

    public static int europaBitmask(Player player) { return player.getData(EUROPA_OBJECTIVES); }

    public static boolean completeEuropa(Player player, int bit) {
        int mask = europaBitmask(player);
        if ((mask & (1 << bit)) != 0) return false;
        player.setData(EUROPA_OBJECTIVES, mask | (1 << bit));
        if(dev.astralindustries.rocket.FlightSite.at(player.level())==dev.astralindustries.rocket.FlightSite.EUROPA) dev.astralindustries.europa.EuropaJourney.announce(player);
        return true;
    }

    private static final Supplier<AttachmentType<Integer>> TITAN_OBJECTIVES = ATTACHMENTS.register("titan_expeditions",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("titan_expeditions")).copyOnDeath().build());
    public static int titanBitmask(Player p){return p.getData(TITAN_OBJECTIVES);}
    public static boolean completeTitan(Player p,int bit){
        int old=titanBitmask(p),next=old|bit;
        if(old==next)return false;
        p.setData(TITAN_OBJECTIVES,next);
        return true;
    }

    private static final Supplier<AttachmentType<Integer>> TRITON_OBJECTIVES = ATTACHMENTS.register("triton_expeditions",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("triton_expeditions")).copyOnDeath().build());
    public static int tritonBitmask(Player p){return p.getData(TRITON_OBJECTIVES);}
    public static boolean completeTriton(Player p,int bit){
        int old=tritonBitmask(p),next=old|bit;
        if(old==next)return false;
        p.setData(TRITON_OBJECTIVES,next);return true;
    }
    private static final java.util.List<Supplier<AttachmentType<Boolean>>> OBJECTIVES = registerObjectives();

    private static java.util.List<Supplier<AttachmentType<Boolean>>> registerObjectives() {
        var list = new java.util.ArrayList<Supplier<AttachmentType<Boolean>>>();
        for (var objective : LunarObjective.values()) {
            String name = "lunar_objective_" + objective.name().toLowerCase(java.util.Locale.ROOT);
            list.add(ATTACHMENTS.register(name,
                    () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf(name)).copyOnDeath().build()));
        }
        return java.util.List.copyOf(list);
    }

    public static boolean isComplete(Player player, LunarObjective objective) {
        return player.getData(OBJECTIVES.get(objective.ordinal()));
    }

    /** Returns true only the first time this player completes the objective (idempotent afterwards). */
    public static boolean complete(Player player, LunarObjective objective) {
        var type = OBJECTIVES.get(objective.ordinal());
        if (player.getData(type)) return false;
        player.setData(type, true);
        return true;
    }

    public static int objectiveBitmask(Player player) {
        int mask = 0;
        for (var objective : LunarObjective.values()) {
            if (isComplete(player, objective)) mask |= 1 << objective.ordinal();
        }
        return mask;
    }

    public static void register(net.neoforged.bus.api.IEventBus modBus) { ATTACHMENTS.register(modBus); }
    public static boolean hasSatellite(Player player) { return player.getData(SATELLITE); }
    public static boolean hasSurveyed(Player player) { return player.getData(SURVEYED); }
    public static void deploySatellite(Player player) { player.setData(SATELLITE, true); }
    public static void recordSurvey(Player player) { player.setData(SURVEYED, true); }
    static boolean hasOutpostSurvey(Player player) { return player.getData(OUTPOST_SURVEYED); }
    static void recordOutpostSurvey(Player player) { player.setData(OUTPOST_SURVEYED, true); }

    private OrbitalProgress() {}
}
