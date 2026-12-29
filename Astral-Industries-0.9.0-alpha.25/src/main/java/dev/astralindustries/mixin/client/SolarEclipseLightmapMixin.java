package dev.astralindustries.mixin.client;
import dev.astralindustries.client.AstronomicalEventVisual;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class SolarEclipseLightmapMixin {
    @Inject(method="extract",at=@At("RETURN"))
    private void astral$eclipseLight(LightmapRenderState state,float partial,CallbackInfo ci) {
        float cover=AstronomicalEventVisual.solarCover();
        if(state.needsUpdate&&cover>0)state.skyFactor*=1F-.72F*cover;
    }
}