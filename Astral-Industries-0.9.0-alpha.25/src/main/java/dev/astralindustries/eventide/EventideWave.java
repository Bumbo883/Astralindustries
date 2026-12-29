package dev.astralindustries.eventide;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.world.entity.player.Player;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A world-space travelling crest. The persisted world clock is the sole phase source. No blocks or fluids are changed. */
public final class EventideWave {
    private EventideWave(){}
    public static final int PERIOD=3600, SEA=96, WARNING_TICKS=1500;
    public static final double SPEED=.3, WAVELENGTH=PERIOD*SPEED, ORIGIN_OFFSET=600*SPEED, VISIBILITY=405, IMPACT_WIDTH=7;
    public static final float MAX_DAMAGE=8, IMMERSION_DAMAGE=2;
    public static final int PULSE_TICKS=80, MAX_PULSES=4;
    public static final double BODY_LENGTH=108;
    // Shared cross-section with the visual mesh; no client state is trusted for damage.
    public static final double[] PROFILE_X={66,52.5,40.5,28.5,18,7.5,0,-4.5,-9,-13.5,-18,-22.5,-27,-31.5,-34.5,-36,-37.5,-36,-33,-28.5,-27,-30,-39,-45,-52.5,-60,-69,-78,-85.5,-93,-99,-103.5,-108};
    public static final double[] PROFILE_Y={0,.002,.008,.016,.032,.060,.105,.175,.275,.39,.52,.64,.76,.87,.94,.98,1,.998,.985,.95,.90,.86,.91,.93,.89,.80,.68,.53,.37,.25,.15,.07,0};
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS=DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES,AstralIndustries.MOD_ID);
    private static final Supplier<AttachmentType<Long>> HANDLED=ATTACHMENTS.register("eventide_wave_handled",
        ()->AttachmentType.builder(()->Long.MIN_VALUE).serialize(Codec.LONG.fieldOf("wave")).build());
    private static final Supplier<AttachmentType<Long>> WARNED=ATTACHMENTS.register("eventide_wave_warned",
        ()->AttachmentType.builder(()->Long.MIN_VALUE).serialize(Codec.LONG.fieldOf("wave")).build());
    private static final Supplier<AttachmentType<Long>> PULSE_WAVE=ATTACHMENTS.register("eventide_wave_exposure",
        ()->AttachmentType.builder(()->Long.MIN_VALUE).serialize(Codec.LONG.fieldOf("progress")).build());
    private static final Supplier<AttachmentType<Long>> PULSE_TIME=ATTACHMENTS.register("eventide_wave_exposure_time",
        ()->AttachmentType.builder(()->Long.MIN_VALUE).serialize(Codec.LONG.fieldOf("tick")).build());
    public static double upperProfile(double x){
        double upper=0;
        for(int i=0;i<PROFILE_X.length-1;i++){
            double a=PROFILE_X[i],b=PROFILE_X[i+1];
            if(x>=Math.min(a,b)&&x<=Math.max(a,b)&&a!=b)
                upper=Math.max(upper,PROFILE_Y[i]+(PROFILE_Y[i+1]-PROFILE_Y[i])*(x-a)/(b-a));
        }
        return upper;
    }
    public static int pulseSlot(double ahead){
        if(ahead>0||ahead<-BODY_LENGTH)return 0;
        return Math.min(MAX_PULSES,(int)Math.floor(-ahead/(SPEED*PULSE_TICKS)));
    }
    public static boolean withinBody(double ahead,double z,long id,double eyeY){
        return ahead<=0&&ahead>=-BODY_LENGTH&&SEA+height(z,id)*upperProfile(ahead)>eyeY+.15;
    }
    public static void register(IEventBus bus){ATTACHMENTS.register(bus);}
    /** Front propagates +X. Small bends in the crest remain deterministic for all observers. */
    public static double bend(double z,long id){return 4.5*Math.sin(z*.045)+2.1*Math.sin(z*.117);}
    public static double height(double z,long id){return 50+6*Math.sin(z*.067+id*.52)+4*Math.sin(z*.19-id*.23);}
    public static double front(double tick,double z,long id){return tick*SPEED+id*WAVELENGTH+bend(z,id)-ORIGIN_OFFSET;}
    public static long nextId(double tick,double x){return (long)Math.ceil((x-tick*SPEED+ORIGIN_OFFSET)/WAVELENGTH);}
    public static long nearestId(double tick,double x){return Math.round((x-tick*SPEED+ORIGIN_OFFSET)/WAVELENGTH);}
    public static double ahead(double tick,double x,double z,long id){return x-front(tick,z,id);}
    private static boolean blocked(ServerLevel l,ServerPlayer p,Vec3 from,Vec3 to){
        return l.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.BLOCK;
    }
    public static boolean sheltered(ServerLevel l,ServerPlayer p){
        if(p.getY()<=SEA-8 && p.isInWater())return true;
        return cover(l,p);
    }
    public static boolean dryShelter(ServerLevel l,ServerPlayer p){
        return !p.isInWater()&&cover(l,p);
    }
    private static boolean cover(ServerLevel l,ServerPlayer p){
        Vec3 eye=p.getEyePosition();
        // A genuine roof and a solid upstream barrier across the player's body, not one overhead block.
        return blocked(l,p,eye,eye.add(0,7,0))
            && blocked(l,p,eye.add(0,-.75,0),eye.add(-7,-.75,0))
            && blocked(l,p,eye.add(0,-.1,.25),eye.add(-7,-.1,.25))
            && blocked(l,p,eye.add(0,-.1,-.25),eye.add(-7,-.1,-.25));
    }
    /** Only an actual committed departure/arrival is protected, not a stationary module or generic vehicle. */
    public static boolean flightProtected(Player p){
        return p.getVehicle() instanceof BoardableRocketEntity r
            &&(r.flightStage()!=0||r.transitSeconds()>0||r.descentPercent()>0);
    }
    public static void tickPlayer(ServerLevel l,ServerPlayer p,long now){
        if(FlightSite.at(l)!=FlightSite.EVENTIDE||p.isCreative()||p.isSpectator()||!p.isAlive()||flightProtected(p))return;
        long id=nearestId(now,p.getX());
        double ahead=ahead(now,p.getX(),p.getZ(),id);
        if(ahead>0&&ahead<=WARNING_TICKS*SPEED&&p.getData(WARNED)!=id){
            p.setData(WARNED,id);
            // Individual warning; distant low rumble before geometry becomes visible.
            sound(p,SoundEvents.LIGHTNING_BOLT_THUNDER,.65f,.55f,-12);
            p.sendOverlayMessage(Component.translatable("message.astral_industries.eventide_wave_warning"));
        }
        pulse(l,p,now,id,ahead);
        if(!p.isAlive())return;
        if(ahead>0||ahead<-IMPACT_WIDTH||p.getY()>SEA+height(p.getZ(),id)||p.getData(HANDLED)==id)return;
        p.setData(HANDLED,id);
        if(sheltered(l,p))return;
        // Generic mounts are not shelter; dismount before applying real wave impulse.
        if(p.isPassenger())p.stopRiding();
        p.hurtServer(l,p.damageSources().generic(),MAX_DAMAGE);
        if(!p.isAlive())return;
        Vec3 old=p.getDeltaMovement();
        p.setDeltaMovement(new Vec3(Math.max(old.x,1.05),Math.max(old.y,.32),old.z));
        p.hurtMarked=true;p.needsSync=true;
        sound(p,SoundEvents.GENERIC_SPLASH,.8f,.75f,0);
    }
    /** Four seconds of actual continuous exposure, not distance travelled relative to the front.
     * Persist wave id, number of pulses and partial ticks. A dry interval or offline gap
     * resets partial exposure, never the pulse count for the same wave. */
    public static long advanceExposure(long before,long id,boolean consecutive){
        int count=before!=Long.MIN_VALUE&&Math.floorDiv(before,1024)==id?(int)(Math.floorMod(before,1024)/128):0;
        int progress=before!=Long.MIN_VALUE&&Math.floorDiv(before,1024)==id&&consecutive?(int)(Math.floorMod(before,128)):0;
        if(count>=MAX_PULSES)return id*1024+MAX_PULSES*128;
        if(++progress>=PULSE_TICKS){count++;progress=0;}
        return id*1024+count*128+progress;
    }
    private static void pulse(ServerLevel l,ServerPlayer p,long now,long id,double ahead){
        if(!withinBody(ahead,p.getZ(),id,p.getEyeY())||dryShelter(l,p))return;
        long before=p.getData(PULSE_WAVE),last=p.getData(PULSE_TIME);
        if(last==now)return; // no double processing within one server tick
        long after=advanceExposure(before,id,last==now-1);
        // Even identical packed progress can be the first tick after an exposure gap;
        // advance timestamp so the following tick is consecutive.
        if(after==before&&Math.floorMod(after,1024)/128>=MAX_PULSES)return;
        int oldCount=before!=Long.MIN_VALUE&&Math.floorDiv(before,1024)==id?(int)(Math.floorMod(before,1024)/128):0;
        int newCount=(int)(Math.floorMod(after,1024)/128);
        p.setData(PULSE_WAVE,after);p.setData(PULSE_TIME,now);
        // Mark before hurting, so a disconnected player cannot replay a pulse.
        if(newCount>oldCount)p.hurtServer(l,p.damageSources().drown(),IMMERSION_DAMAGE);
    }
    private static void sound(ServerPlayer p,net.minecraft.sounds.SoundEvent sound,float volume,float pitch,double offset){
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(sound),SoundSource.WEATHER,p.getX()+offset,p.getY(),p.getZ(),volume,pitch,p.level().getRandom().nextLong()));
    }
    public static void tick(LevelTickEvent.Post e){
        if(e.getLevel() instanceof ServerLevel l&&FlightSite.at(l)==FlightSite.EVENTIDE)
            for(ServerPlayer p:l.players())tickPlayer(l,p,l.getGameTime());
    }
}
