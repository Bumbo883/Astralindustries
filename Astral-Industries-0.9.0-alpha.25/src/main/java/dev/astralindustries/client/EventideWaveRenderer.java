package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.eventide.EventideWave;
import dev.astralindustries.rocket.FlightSite;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/** Broad oceanic surge: the low leading swell meets the impact plane, with a high curved ridge
 * behind it and a long trailing slope. World-space geometry, never a sky billboard. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class EventideWaveRenderer {
    private EventideWaveRenderer(){}
    private static final double LEADING=66, CREST=37.5, TAIL=EventideWave.BODY_LENGTH;
    private static final java.util.List<SingleQuadParticle> WAVE_GRAINS = new java.util.ArrayList<>();
    // 108 blocks from the authoritative impact plane to tail at 6 blocks/s = 18s.
    // A broad leading swell blends into actual sea level; the crest rolls and trails behind it.
    private static final double[] X=EventideWave.PROFILE_X;
    private static final double[] Y=EventideWave.PROFILE_Y;
    private static double smooth(double a,double b,double x){double t=Math.max(0,Math.min(1,(x-a)/(b-a)));return t*t*(3-2*t);}
    private static double lerp(double a,double b,double t){return a+(b-a)*t;}
    private static final Identifier WATER_TEXTURE=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/effect/eventide_wave_water.png");
    private static final RenderType WATER=RenderType.create("astral_eventide_wave_water",
        RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE)
            .withTexture("Sampler0",WATER_TEXTURE,()->RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR))
            .useOverlay().sortOnUpload().createRenderSetup());
    // Scratch vertices are private to a submitted geometry callback and are
    // recycled only after their values have been written into the VertexConsumer.
    private static final class Point {
        float x,y,z,u,v,nx,ny,nz;
        int tint,a;
    }
    @SubscribeEvent public static void render(SubmitCustomGeometryEvent e){
        var mc=Minecraft.getInstance();if(mc.level==null||FlightSite.at(mc.level)!=FlightSite.EVENTIDE)return;
        var state=e.getLevelRenderState().cameraRenderState;
        Vec3 camera=state.pos;
        double tick=mc.level.getGameTime()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long id=EventideWave.nearestId(tick,camera.x);
        double ahead=EventideWave.ahead(tick,camera.x,camera.z,id);
        double visibility=Math.min(EventideWave.VISIBILITY,Math.max(80,state.depthFar-100));
                // The same world front continues after crossing an observer. Fade its nearest edge
        // into the horizon in BOTH directions; never despawn based on someone's hit.
        double edgeDistance=ahead>=0?ahead:Math.max(0,-ahead-TAIL);
        if(edgeDistance>visibility)return;
        // Do not submit intersecting wave geometry inside a dry covered room.
        double strength=rawImmersion(camera,tick);
        if(strength>0 && dryVisualShelter(mc,camera))return;
        // The first distant silhouette dissolves into the ocean horizon well before it reaches us.
        double immersion=mc.player==null||mc.gameRenderer.getMainCamera().getFluidInCamera()!=FogType.NONE?0:strength;
        double fade=(1-smooth(Math.max(45,visibility-105),visibility,edgeDistance))*(1-immersion); if(fade<.005)return;
        double crestDistance=Math.abs(ahead+CREST);
        double step=crestDistance>210?4:crestDistance>125?2.5:1.6;
        double span=Math.min(420,Math.max(140,crestDistance*1.3+70));
        int start=(int)Math.floor((camera.z-span)/step),end=(int)Math.ceil((camera.z+span)/step);
        int subdiv=crestDistance>210?1:2,rows=(X.length-1)*subdiv+1;
        e.getSubmitNodeCollector().submitCustomGeometry(e.getPoseStack(),WATER,(p,v)->{
            Point[] current=new Point[rows],next=new Point[rows];
            for(int k=0;k<rows;k++){current[k]=new Point();next[k]=new Point();}
            fillRow(current,camera,tick,id,start*step,span,fade,subdiv);
            for(int z=start;z<end;z++){
                fillRow(next,camera,tick,id,(z+1)*step,span,fade,subdiv);
                for(int k=0;k<rows-1;k++){
                    put(v,p,current[k]);put(v,p,next[k]);put(v,p,next[k+1]);put(v,p,current[k+1]);
                }
                Point[] swap=current;current=next;next=swap;
            }
        });
        e.getSubmitNodeCollector().submitCustomGeometry(e.getPoseStack(),RenderTypes.debugQuads(),(p,v)->{
            if(crestDistance<170)for(int z=start;z<=end;z+=3){
                double worldZ=z*step;
                double edge=1-smooth(span*.82,span,Math.abs(worldZ-camera.z));
                spray(v,p,camera,tick,id,worldZ,fade*edge);
            }
        });
    }
    private static void fillRow(Point[] row,Vec3 camera,double tick,long id,double worldZ,double span,double fade,int subdiv){
        double edge=1-smooth(span*.82,span,Math.abs(worldZ-camera.z));
        for(int k=0;k<row.length;k++)point(row[k],camera,tick,id,k/(double)subdiv,worldZ,fade*edge);
    }
    private static void point(Point out,Vec3 camera,double tick,long id,double q,double z,double fade){
        int k=Math.min(X.length-2,(int)q);double local=q-k;
        double t=lerp(Y[k],Y[k+1],local);
        double x0=lerp(X[k],X[k+1],local);
        double broad=5*Math.sin(z*.021+id*.31)+2.2*Math.sin(z*.079-id*.19);
        double ripple=.8*Math.sin(z*.31+q*.51+tick*.068)+.28*Math.sin(z*.91-q*1.21-tick*.047);
        double x=EventideWave.front(tick,z,id)+x0+(broad+ripple)*Math.pow(t,1.5);
        double y=EventideWave.SEA-.02+EventideWave.height(z,id)*t+ripple*t*.65;
        double n=.5+.5*Math.sin(z*.12+q*.83+2.4*Math.sin(z*.039+q*.35)+tick*.036);
        double under=smooth(18.0,19.1,q)*(1-smooth(21.0,23,q));
        int tint=(int)(210+45*n-24*under);
        tint=Math.max(145,Math.min(255,tint));
        int alpha=(int)(255*fade*smooth(0,.033,t));
        double dx=X[k+1]-X[k],dy=(Y[k+1]-Y[k])*EventideWave.height(z,id);
        double norm=Math.max(.01,Math.hypot(dx,dy));
        // UVs are attached to the world-wave mesh; the texture has real repeating, filtered sampling.
        out.x=(float)(x-camera.x);out.y=(float)(y-camera.y);out.z=(float)(z-camera.z);
        out.u=(float)(z/48.0+tick*.00065);out.v=(float)(q/(X.length-1));
        out.nx=(float)(dy/norm);out.ny=(float)(-dx/norm);out.nz=0;out.tint=tint;out.a=alpha;
    }
    // Solve the same actual cross-section used by the mesh, including its curled overhang.
    private static double immersion(Minecraft mc,Vec3 camera,double tick){
        if(mc.level==null||mc.player==null||FlightSite.at(mc.level)!=FlightSite.EVENTIDE
            ||mc.gameRenderer.getMainCamera().getFluidInCamera()!=FogType.NONE)return 0;
        double strength=rawImmersion(camera,tick); return strength>0&&dryVisualShelter(mc,camera)?0:strength;
    }
    private static double rawImmersion(Vec3 camera,double tick){
        long id=EventideWave.nearestId(tick,camera.x);
        double x=camera.x-EventideWave.front(tick,camera.z,id);
        if(x>LEADING||x<-TAIL)return 0;
        double upper=0;
        for(int k=0;k<X.length-1;k++){
            double min=Math.min(X[k],X[k+1]),max=Math.max(X[k],X[k+1]);
            if(x>=min&&x<=max&&max>min)upper=Math.max(upper,lerp(Y[k],Y[k+1],(x-X[k])/(X[k+1]-X[k])));
        }
        double depth=EventideWave.SEA+EventideWave.height(camera.z,id)*upper-camera.y;
        if(depth<=.15)return 0;
        return smooth(.15,5.5,depth);
    }
    // Camera-local cover mirrors the authoritative rays without changing gameplay protection.
    private static boolean dryVisualShelter(Minecraft mc,Vec3 eye){
        return mc.player!=null && !mc.player.isInWater()
            && mc.gameRenderer.getMainCamera().getFluidInCamera()==FogType.NONE
            && blocked(mc,eye,eye.add(0,7,0))
            &&blocked(mc,eye.add(0,-.75,0),eye.add(-7,-.75,0))
            &&blocked(mc,eye.add(0,-.1,.25),eye.add(-7,-.1,.25))
            &&blocked(mc,eye.add(0,-.1,-.25),eye.add(-7,-.1,-.25));
    }
    private static boolean blocked(Minecraft mc,Vec3 a,Vec3 b){
        return mc.level.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player)).getType()==HitResult.Type.BLOCK;
    }
    static double liveImmersion(){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return 0;
        return immersion(mc,mc.gameRenderer.getMainCamera().position(),mc.level.getGameTime()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
    @SubscribeEvent public static void waveFog(ViewportEvent.RenderFog e){
        if(e.getType()!=FogType.ATMOSPHERIC)return;
        float s=(float)liveImmersion();if(s<=0)return;
        e.setFarPlaneDistance(Math.min(e.getFarPlaneDistance(),(float)lerp(e.getFarPlaneDistance(),6.5,s)));
        e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(),e.getFarPlaneDistance()*.24f));
    }
    @SubscribeEvent public static void waveFogColor(ViewportEvent.ComputeFogColor e){
        float s=(float)liveImmersion();if(s<=0)return;
        e.setRed((float)lerp(e.getRed(),.035,s));e.setGreen((float)lerp(e.getGreen(),.145,s));e.setBlue((float)lerp(e.getBlue(),.19,s));
    }
    @SubscribeEvent public static void waveTint(RenderGuiEvent.Pre e){
        double s=liveImmersion();if(s<=0)return;
        var g=e.getGuiGraphics();int a=(int)(112*s),b=(int)(67*s);
        g.fillGradient(0,0,g.guiWidth(),g.guiHeight(),(a<<24)|0x123a48,(b<<24)|0x24566a);
    }
    /** Client-only suspended whitewater grains in the engulfing surge. These are moving
     * particles in world space; no overlays over the HUD, no fake blocks or oxygen changes. */
    @SubscribeEvent public static void submergedFlow(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        WAVE_GRAINS.removeIf(grain -> !grain.isAlive());
        if(mc.level==null||mc.player==null||FlightSite.at(mc.level)!=FlightSite.EVENTIDE){
            WAVE_GRAINS.forEach(SingleQuadParticle::remove);
            WAVE_GRAINS.clear();
            return;
        }
        boolean emissionSkipped=mc.options.particles().get()==ParticleStatus.MINIMAL||mc.level.getGameTime()%2!=0;
        if(emissionSkipped&&WAVE_GRAINS.isEmpty())return;
        Vec3 eye=mc.gameRenderer.getMainCamera().position();
        if(dryVisualShelter(mc,eye)){
            WAVE_GRAINS.forEach(SingleQuadParticle::remove);
            WAVE_GRAINS.clear();
            return;
        }
        if(emissionSkipped||mc.gameRenderer.getMainCamera().getFluidInCamera()!=FogType.NONE)return;
        double tick=mc.level.getGameTime()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double strength=rawImmersion(eye,tick);if(strength<.22)return;
        var rng=mc.level.getRandom();
        int count=mc.options.particles().get()==ParticleStatus.DECREASED?2:4;
        for(int i=0;i<count;i++){
            double x=eye.x-2-rng.nextDouble()*7,z=eye.z+(rng.nextDouble()-.5)*9,y=eye.y+(rng.nextDouble()-.45)*5;
            if(mc.particleEngine.createParticle(ParticleTypes.SNEEZE,x,y,z,0,0,0) instanceof SingleQuadParticle grain){
                float light=.55f+rng.nextFloat()*.18f;
                grain.setColor(light*.69f,light*.91f,light);
                grain.setLifetime(17+rng.nextInt(22));
                grain.scale((.17f+rng.nextFloat()*.28f)*(float)strength);
                grain.setParticleSpeed(.26+rng.nextDouble()*.08,.012+rng.nextDouble()*.025,(rng.nextDouble()-.5)*.045);
                mc.particleEngine.add(grain);
                WAVE_GRAINS.add(grain);
            }
        }
    }
    private static void put(VertexConsumer v,PoseStack.Pose pose,Point p){
        v.addVertex(pose,p.x,p.y,p.z).setColor(p.tint,p.tint,p.tint,p.a)
            .setUv(p.u,p.v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose,p.nx,p.ny,p.nz);
    }
    private static void spray(VertexConsumer v,PoseStack.Pose p,Vec3 camera,double tick,long id,double z,double fade){
        double offset=Math.sin(z*17.371+id*4.31)*17.4;
        double age=tick*.031+offset;age-=Math.floor(age);
        double intensity=.5+.5*Math.sin(z*.11+id*.21);if(intensity<.62)return;
        double x=EventideWave.front(tick,z,id)-CREST+age*5;
        double y=EventideWave.SEA+EventideWave.height(z,id)*.98+Math.sin(age*Math.PI)*(1.5+2.5*intensity)-age*2;
        float xx=(float)(x-camera.x),yy=(float)(y-camera.y),zz=(float)(z-camera.z);
        float w=(float)(.18+.22*intensity),h=(float)(.3+.43*intensity);
        int a=(int)(fade*120*Math.sin(age*Math.PI)*intensity);
        v.addVertex(p,xx,yy-h,zz-w).setColor(171,204,213,0);
        v.addVertex(p,xx+.4f,yy+h,zz-w).setColor(171,204,213,a);
        v.addVertex(p,xx+.4f,yy+h,zz+w).setColor(171,204,213,a);
        v.addVertex(p,xx,yy-h,zz+w).setColor(171,204,213,0);
    }
}
