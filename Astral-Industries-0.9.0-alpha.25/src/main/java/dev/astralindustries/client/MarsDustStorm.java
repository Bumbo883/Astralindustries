package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class MarsDustStorm {
    private static final int CELL = 384;
    private static final int PERIOD = 9_600;
    private static final int DURATION = 1_300;
    private static final int FADE = 200;

    static float intensity(int x, int z, long ticks) {
        int cx = Math.floorDiv(x, CELL);
        int cz = Math.floorDiv(z, CELL);
        long offset = Math.floorMod(Mth.getSeed(cx, 0, cz), PERIOD);
        long phase = Math.floorMod(ticks + offset, PERIOD);
        if (phase >= DURATION) return 0;
        float time = Math.min(phase, DURATION - phase) / (float) FADE;
        int positionX = Math.floorMod(x, CELL);
        int positionZ = Math.floorMod(z, CELL);
        int edge = Math.min(Math.min(positionX, CELL - 1 - positionX), Math.min(positionZ, CELL - 1 - positionZ));
        return Mth.clamp(Math.min(time, edge / 36f), 0, 1);
    }

    private static float exposedIntensity(Entity viewer, BlockPos pos) {
        if (viewer == null || FlightSite.at(viewer.level()) != FlightSite.MARS || !viewer.level().canSeeSky(pos)) return 0;
        return intensity(pos.getX(), pos.getZ(), viewer.level().getGameTime());
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.ATMOSPHERIC) return;
        float strength = exposedIntensity(event.getCamera().entity(), event.getCamera().blockPosition());
        if (strength == 0) return;
        float end = event.getFarPlaneDistance();
        if (end <= 38) return;
        event.setFarPlaneDistance(Mth.lerp(strength, end, 38));
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), event.getFarPlaneDistance() * 0.35F));
    }

    @SubscribeEvent
    public static void color(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float strength = exposedIntensity(event.getCamera().entity(), event.getCamera().blockPosition()) * 0.8F;
        if (strength == 0) return;
        event.setRed(Mth.lerp(strength, event.getRed(), 0.65F));
        event.setGreen(Mth.lerp(strength, event.getGreen(), 0.27F));
        event.setBlue(Mth.lerp(strength, event.getBlue(), 0.14F));
    }

    private MarsDustStorm() {}
}
