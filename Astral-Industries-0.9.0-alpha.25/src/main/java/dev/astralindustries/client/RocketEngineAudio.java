package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralSounds;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.*;

/** Engine beds follow the actual server phase. One cockpit bed plus up to two nearby engines. */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketEngineAudio {
    private static ClientLevel world;
    private static final java.util.Map<UUID, Engine> active = new HashMap<>();
    private static final int EXTERNAL_RANGE = 24;
    private static final int EXTERNAL_RANGE_SQUARED = EXTERNAL_RANGE * EXTERNAL_RANGE;
    private static int ticks;
    private RocketEngineAudio() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world || mc.player == null) {
            for (Engine sound : active.values()) mc.getSoundManager().stop(sound);
            active.clear();
            world = mc.level;
        }
        if (world == null || mc.player == null || mc.isPaused()) return;
        var pilot = mc.player.getVehicle() instanceof BoardableRocketEntity rocket ? rocket : null;
        ++ticks;
        // Every tick validate the active tracked instances; no indefinite stale loop after dismount/removal.
        active.entrySet().removeIf(entry -> {
            Engine sound = entry.getValue();
            if (sound.isStopped() || (ticks - sound.createdTick > 20 && !mc.getSoundManager().isActive(sound))) {
                mc.getSoundManager().stop(sound);
                return true;
            }
            if (!sound.wanted(mc, pilot)) {
                sound.fadeOut();
                if (++sound.retireTicks >= 10) { mc.getSoundManager().stop(sound); return true; }
                return sound.isStopped();
            }
            return false;
        });
        if (pilot != null) ensure(mc, pilot, true);
        if (ticks % 5 != 0) return;
        List<BoardableRocketEntity> nearby = new ArrayList<>(world.getEntitiesOfClass(BoardableRocketEntity.class,
                mc.player.getBoundingBox().inflate(EXTERNAL_RANGE), r -> r != pilot
                        && r.audioPhase() != BoardableRocketEntity.AUDIO_OFF
                        && mc.player.distanceToSqr(r) <= EXTERNAL_RANGE_SQUARED));
        nearby.sort(Comparator.comparingDouble(r -> mc.player.distanceToSqr(r)));
        int count = 0;
        for (BoardableRocketEntity rocket : nearby) {
            if (++count > 2) break;
            ensure(mc, rocket, false);
        }
    }

    private static void ensure(Minecraft mc, BoardableRocketEntity rocket, boolean cockpit) {
        int phase = rocket.audioPhase();
        if (phase == BoardableRocketEntity.AUDIO_OFF || rocket.isRemoved()) return;
        Engine prior = active.get(rocket.getUUID());
        if (prior != null && prior.phase == phase && prior.cockpit == cockpit && !prior.fading && !prior.isStopped()) return;
        // At most one engine instance per entity. Fade before changing phase.
        if (prior != null && !prior.isStopped()) { prior.fadeOut(); return; }
        if (!cockpit && active.values().stream().filter(s -> !s.cockpit && !s.isStopped()).count() >= 2) return;
        Engine next = new Engine(rocket, phase, cockpit);
        active.put(rocket.getUUID(), next);
        mc.getSoundManager().play(next);
    }

    private static final class Engine extends AbstractTickableSoundInstance {
        final BoardableRocketEntity rocket;
        final int phase;
        final boolean cockpit;
        final int createdTick = ticks;
        int retireTicks;
        boolean fading;
        Engine(BoardableRocketEntity rocket, int phase, boolean cockpit) {
            super(phase == BoardableRocketEntity.AUDIO_ASCENT ? AstralSounds.ASCENT.get() : AstralSounds.DESCENT.get(),
                    SoundSource.BLOCKS, RandomSource.create());
            this.rocket = rocket;
            this.phase = phase;
            this.cockpit = cockpit;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.002f;
            this.pitch = 1.0f;
            this.relative = cockpit;
            this.attenuation = cockpit ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR;
            locate();
        }
        void fadeOut() { fading = true; }
        boolean wanted(Minecraft mc, BoardableRocketEntity pilot) {
            return !rocket.isRemoved() && rocket.level() == mc.level && rocket.audioPhase() == phase
                    && (cockpit ? pilot == rocket : pilot != rocket && mc.player.distanceToSqr(rocket) <= EXTERNAL_RANGE_SQUARED);
        }
        private void locate() {
            x = cockpit ? 0 : rocket.getX();
            y = cockpit ? 0 : rocket.getY();
            z = cockpit ? 0 : rocket.getZ();
        }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            Minecraft mc = Minecraft.getInstance();
            var pilot = mc.player != null && mc.player.getVehicle() instanceof BoardableRocketEntity r ? r : null;
            if (mc.player == null || !wanted(mc, pilot)) fading = true;
            if (fading) {
                volume = Math.max(0f, volume - 0.12f);
                if (volume <= 0.001f) stop();
                return;
            }
            locate();
            float target = phase == BoardableRocketEntity.AUDIO_ASCENT ? (cockpit ? 0.80f : 0.9f) : (cockpit ? 0.67f : 0.72f);
            volume = Math.min(target, volume + 0.07f);
        }
    }
}
