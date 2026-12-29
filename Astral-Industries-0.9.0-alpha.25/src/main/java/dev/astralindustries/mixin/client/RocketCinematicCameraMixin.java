package dev.astralindustries.mixin.client;

import dev.astralindustries.client.RocketFlightOverlay;
import dev.astralindustries.rocket.BoardableRocketEntity;
import dev.astralindustries.rocket.RocketItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client-only, collision-aware exterior camera. Does not move the player or vehicle. */
@Mixin(Camera.class)
public abstract class RocketCinematicCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw,float pitch,float roll);

    @Inject(method="alignWithEntity",at=@At("RETURN"))
    private void astral$flightCamera(float partial, CallbackInfo callback) {
        RocketFlightOverlay.exteriorApplied(false);
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || mc.screen!=null || mc.getCameraEntity()!=mc.player)return;
        BoardableRocketEntity rocket=mc.player.getVehicle() instanceof BoardableRocketEntity mounted && RocketFlightOverlay.exteriorCameraEnabled(mounted)?mounted:RocketFlightOverlay.touchdownCameraVehicle();
        if(rocket==null)return;
        int stage=rocket.flightStage(),descent=mc.player.getVehicle()==rocket?rocket.descentPercent():100;
        var profile=RocketItem.profile(rocket.getItem());
        double size=rocket.isLandingModule()?6.2:profile==null?4.8:switch(profile){
            case TIER_1->4.8;case TIER_2->7.4;case TIER_3->8.9;case TIER_4->11.7;case TIER_5->14.1;case TIER_6->17.5;default->5.0;
        };
        double t=descent>0?smooth(descent/100.0):stage<0?smooth(1.0+stage/(double)BoardableRocketEntity.COUNTDOWN_TICKS):smooth((stage+partial)/BoardableRocketEntity.ASCENT_TICKS);
        double yaw=rocket.getYRot()+ (descent>0?195+25*t:stage<0?120+20*t:140+55*t);
        double distance=Math.max(9.0,size*1.40+2.6)+(stage>0&&descent==0?2.2*t:0);
        var center=rocket.getPosition(partial).add(0,size*.47,0);
        double lift=descent>0?size*.28+.8-(t*size*.12):stage<0?-.8-size*.12: -1.2-size*.15+1.6*t;
        for(double alternate:new double[]{0,55,-55,110,-110}){
            double angle=Math.toRadians(yaw+alternate);
            Vec3 desired=center.add(Math.sin(angle)*distance,lift,Math.cos(angle)*distance);
            var hit=mc.level.clip(new ClipContext(center,desired,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.MISS){
                double safe=Math.max(0,center.distanceTo(hit.getLocation())-.35);
                if(safe<Math.max(2.5,size*.45))continue;
                desired=center.add(desired.subtract(center).normalize().scale(safe));
            }
            Vec3 view=center.subtract(desired);
            float viewYaw=(float)Math.toDegrees(Math.atan2(-view.x,view.z));
            float viewPitch=(float)-Math.toDegrees(Math.atan2(view.y,Math.hypot(view.x,view.z)));
            detached=true;
            setPosition(desired);
            setRotation(viewYaw,viewPitch,0);
            RocketFlightOverlay.exteriorApplied(true);
            return;
        }
    }
    private static double smooth(double t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
}


