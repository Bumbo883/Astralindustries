package dev.astralindustries.mixin.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.astralindustries.client.AstronomicalEventVisual;
import dev.astralindustries.client.CelestialSkyRenderer;
import dev.astralindustries.orbit.AstronomicalEvents;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class SolarEclipseSkyMixin {
    @ModifyVariable(method="renderSkyDisc",at=@At("HEAD"),argsOnly=true)
    private int astral$eclipseSky(int color) {
        float cover=AstronomicalEventVisual.solarCover();
        return cover<=0?color:AstronomicalEventVisual.blend(color,0x142235,cover*.82F);
    }
    @Inject(method="renderSun",at=@At("HEAD"),cancellable=true)
    private void astral$solarDisc(float rainBrightness,PoseStack pose,CallbackInfo ci) {
        float p=AstronomicalEventVisual.progress(AstronomicalEvents.Kind.SOLAR);
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level==null||mc.level.dimension()!=net.minecraft.world.level.Level.OVERWORLD
            ||!dev.astralindustries.client.ClientSkyConfig.CELESTIAL_ENABLED.get()
            ||!dev.astralindustries.client.ClientSkyConfig.OVERWORLD_CELESTIAL.get()||rainBrightness<.05F)return;
        CelestialSkyRenderer.renderOverworldSun(pose,p,rainBrightness);
        ci.cancel();
    }
}
