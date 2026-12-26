package dev.astralindustries.mixin.client;

import dev.astralindustries.client.RocketFlightOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Changes presentation only. The vanilla load tracker, narration, close and tick remain untouched. */
@Mixin(LevelLoadingScreen.class)
public abstract class AstralTravelLoadingMixin {
    @Shadow private LevelLoadingScreen.Reason reason;
    @Shadow private LevelLoadTracker loadTracker;
    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
    private void astral$hideVanillaTravelBackground(GuiGraphicsExtractor gui,int x,int y,float partial,CallbackInfo ci){
        if(reason==LevelLoadingScreen.Reason.OTHER && RocketFlightOverlay.isTravelLoading()){
            gui.fill(0,0,gui.guiWidth(),gui.guiHeight(),0xff060a12);
            ci.cancel();
        }
    }
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void astral$drawTravelLoading(GuiGraphicsExtractor gui,int x,int y,float partial,CallbackInfo ci){
        if(reason==LevelLoadingScreen.Reason.OTHER && RocketFlightOverlay.isTravelLoading()){
            RocketFlightOverlay.renderTravelLoading(gui,loadTracker.hasProgress(),loadTracker.serverProgress());
        }
    }
}

