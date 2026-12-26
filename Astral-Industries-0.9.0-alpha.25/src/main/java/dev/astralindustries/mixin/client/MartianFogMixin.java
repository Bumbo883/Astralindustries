package dev.astralindustries.mixin.client;
import dev.astralindustries.client.ClientSkyConfig;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AtmosphericFogEnvironment.class)
public abstract class MartianFogMixin {
    private static float day(ClientLevel l) {float x=(float)Math.sin(2*Math.PI*Math.floorMod(l.getOverworldClockTime(),24000L)/24000.0);float t=Math.max(0F,Math.min(1F,(x+.2F)/.73F));return t*t*(3F-2F*t);}
    private static int blend(int a,int b,float t){int r=Math.round((a>>16&255)*(1-t)+(b>>16&255)*t),g=Math.round((a>>8&255)*(1-t)+(b>>8&255)*t),bl=Math.round((a&255)*(1-t)+(b&255)*t);return 0xFF000000|r<<16|g<<8|bl;}
    private static boolean active(ClientLevel l){return l!=null&&FlightSite.at(l)==FlightSite.MARS&&ClientSkyConfig.CELESTIAL_ENABLED.get()&&!Minecraft.getInstance().gui.getBossOverlay().shouldCreateWorldFog();}
    @Inject(method="getBaseColor",at=@At("RETURN"),cancellable=true)
    private void astral$martianFogColor(ClientLevel level,Camera camera,int renderDistance,float partialTicks,CallbackInfoReturnable<Integer> cir){
        if(active(level))cir.setReturnValue(blend(0x2B1C25,0xC78968,day(level)));
    }
    @Inject(method="setupFog",at=@At("RETURN"))
    private void astral$martianFogDistance(FogData fog,Camera camera,ClientLevel level,float renderDistance,DeltaTracker deltaTracker,CallbackInfo ci){
        if(active(level)){
            fog.environmentalStart=Math.max(fog.environmentalStart,Math.min(72F,renderDistance*.70F));
            fog.environmentalEnd=Math.max(fog.environmentalEnd,Math.max(160F,renderDistance));
        }
    }
}