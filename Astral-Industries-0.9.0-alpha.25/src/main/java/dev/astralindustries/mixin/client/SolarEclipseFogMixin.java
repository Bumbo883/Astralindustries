package dev.astralindustries.mixin.client;
import dev.astralindustries.client.AstronomicalEventVisual;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AtmosphericFogEnvironment.class)
public abstract class SolarEclipseFogMixin {
 @Inject(method="getBaseColor",at=@At("RETURN"),cancellable=true)
 private void astral$eclipseFog(ClientLevel level,Camera camera,int renderDistance,float partial,CallbackInfoReturnable<Integer> cir){
  float cover=AstronomicalEventVisual.solarCover();
  if(cover>0)cir.setReturnValue(AstronomicalEventVisual.blend(cir.getReturnValue(),0x283144,cover*.86F));
 }
}