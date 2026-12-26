package dev.astralindustries.mixin.client;
import dev.astralindustries.client.ClientSkyConfig;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class MartianLightmapMixin {
    private static float day(net.minecraft.client.multiplayer.ClientLevel l){float x=(float)Math.sin(2*Math.PI*Math.floorMod(l.getOverworldClockTime(),24000L)/24000.0);float t=Math.max(0F,Math.min(1F,(x+.2F)/.73F));return t*t*(3F-2F*t);}
    private static int blend(int a,int b,float t){int r=Math.round((a>>16&255)*(1-t)+(b>>16&255)*t),g=Math.round((a>>8&255)*(1-t)+(b>>8&255)*t),bl=Math.round((a&255)*(1-t)+(b&255)*t);return 0xFF000000|r<<16|g<<8|bl;}
    @Inject(method="extract",at=@At("RETURN"))
    private void astral$martianLighting(LightmapRenderState state,float partialTicks,CallbackInfo ci){
        var level=Minecraft.getInstance().level;
        if(level==null||!state.needsUpdate||FlightSite.at(level)!=FlightSite.MARS||!ClientSkyConfig.CELESTIAL_ENABLED.get())return;
        float t=day(level);
        state.skyFactor=.13F+.59F*t;
        state.skyLightColor=ARGB.vector3fFromRGB24(blend(0xA6AFC7,0xE4AE87,t));
        state.ambientColor=ARGB.vector3fFromRGB24(blend(0x5D5765,0xEDD1B5,t));
    }
}