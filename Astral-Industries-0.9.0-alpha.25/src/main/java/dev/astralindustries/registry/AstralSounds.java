package dev.astralindustries.registry;

import dev.astralindustries.AstralIndustries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Presentation only: machine and transition cues emitted by the server; rocket engine loops are client-side. */
public final class AstralSounds {
    private static final DeferredRegister<SoundEvent> EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, AstralIndustries.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERATOR = event("generator_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRESS = event("press_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> SMELTER = event("smelter_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> FORGE = event("forge_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUMP = event("pump_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGENATOR = event("oxygenator_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRESSURE = event("pressure_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORBITAL_RECEIVER = event("orbital_receiver_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORBITAL_REFINER = event("orbital_refiner_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTIMATTER = event("antimatter_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> DARK_ENERGY = event("dark_energy_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFINERY = event("refinery_operating");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFUEL = event("refuel");
    public static final DeferredHolder<SoundEvent, SoundEvent> IGNITION = event("rocket_ignition");
    public static final DeferredHolder<SoundEvent, SoundEvent> ASCENT = event("rocket_ascent");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT = event("rocket_descent");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOUCHDOWN = event("rocket_touchdown");

    private static final java.util.WeakHashMap<ServerLevel, MachineBudget> MACHINE_BUDGET = new java.util.WeakHashMap<>();
    private static final class MachineBudget {
        long window = Long.MIN_VALUE;
        final java.util.HashSet<Long> chunks = new java.util.HashSet<>();
    }
    // Block position rather than player/click: all ways to fill the same refueler share one cue budget.
    private static final java.util.WeakHashMap<ServerLevel, RefuelBudget> REFUEL_BUDGET = new java.util.WeakHashMap<>();
    private static final class RefuelBudget {
        long nextSweep = Long.MIN_VALUE;
        final java.util.HashMap<Long, Long> nextCue = new java.util.HashMap<>();
    }
    private AstralSounds() {}
    private static DeferredHolder<SoundEvent, SoundEvent> event(String name) {
        return EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, name)));
    }
    public static void register(IEventBus bus) { EVENTS.register(bus); }
    public static void play(ServerLevel level, BlockPos pos, SoundEvent event, float volume) {
        level.playSound(null, pos, event, SoundSource.BLOCKS, volume, 1.0f);
    }

    /** Refueling sounds only follow successful transactions, at most once per block every 60 ticks. */
    public static synchronized void refuel(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        RefuelBudget budget = REFUEL_BUDGET.computeIfAbsent(level, ignored -> new RefuelBudget());
        if (now >= budget.nextSweep) {
            budget.nextCue.values().removeIf(due -> due <= now);
            budget.nextSweep = now + 60L;
        }
        long key = pos.asLong();
        if (now < budget.nextCue.getOrDefault(key, Long.MIN_VALUE)) return;
        budget.nextCue.put(key, now + 60L);
        play(level, pos, REFUEL.get(), 0.28f);
    }

    // Stagger short sounds so neighbouring machines do not all start simultaneously.
    public static boolean machineCueDue(long gameTime, BlockPos pos) {
        return Math.floorMod(gameTime + pos.hashCode(), 120L) == 0;
    }
    /** At most one industrial cue per chunk per four-second window. No persistent state. */
    public static synchronized void machine(ServerLevel level, BlockPos pos, SoundEvent event) {
        long window = level.getGameTime() / 80L;
        MachineBudget budget = MACHINE_BUDGET.computeIfAbsent(level, ignored -> new MachineBudget());
        if (budget.window != window) {
            budget.window = window;
            budget.chunks.clear();
        }
        long chunk = ((long)(pos.getX() >> 4) << 32) | ((pos.getZ() >> 4) & 0xffffffffL);
        if (budget.chunks.add(chunk)) play(level, pos, event, 0.23f);
    }
}
