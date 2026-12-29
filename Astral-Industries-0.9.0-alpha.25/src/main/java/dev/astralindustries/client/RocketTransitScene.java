package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CelestialCatalog;
import dev.astralindustries.rocket.BoardableRocketEntity;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.RocketLaunchPadBlock;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Draws the exterior flight view without replacing the player's camera or moving the vehicle. */
final class RocketTransitScene {
    static final int MODULE_SHOT_TICKS = 32;
    private static final int SPACE = 0xff060a12;
    private static final int FADE_TICKS = 12;
    private static final Identifier MODULE_MODEL = id("landing_module");

    private final int vehicleId;
    private final FlightSite origin;
    private final FlightSite destination;
    private final int duration;
    private final net.minecraft.client.renderer.entity.state.ItemEntityRenderState rocket;
    private final net.minecraft.client.renderer.entity.state.ItemEntityRenderState landingModule;
    private int elapsed;

    static RocketTransitScene start(BoardableRocketEntity vehicle) {
        FlightSite origin = FlightSite.at(vehicle.level());
        FlightSite destination = RocketLaunchPadBlock.destinationSite(vehicle.getItem());
        if (origin == null || destination == null || origin == destination) return null;
        return new RocketTransitScene(vehicle, origin, destination);
    }

    private RocketTransitScene(BoardableRocketEntity vehicle, FlightSite origin, FlightSite destination) {
        this.vehicleId = vehicle.getId();
        this.origin = origin;
        this.destination = destination;
        duration = FlightSite.transitTicks(origin, destination);
        elapsed = Math.max(0, duration - vehicle.transitSeconds() * 20);
        rocket = BoardableRocketRenderer.cinematicState(vehicle,false);
        landingModule=BoardableRocketRenderer.cinematicState(vehicle,true);
    }

    boolean follows(BoardableRocketEntity vehicle) {
        return vehicleId == vehicle.getId();
    }

    void tick(int seconds) {
        // Interpolate within the server's current second, including when the player starts tracking mid-flight.
        int firstTick = Math.max(0, duration - seconds * 20);
        int lastTick = duration - (seconds - 1) * 20 - 1;
        elapsed = Math.clamp(elapsed + 1, firstTick, lastTick);
    }

    Component routeLabel() {
        return Component.translatable("hud.astral_industries.rocket_route", origin.label(), destination.label());
    }

    boolean hasArrivedInModule(BoardableRocketEntity vehicle) {
        return !follows(vehicle) && vehicle.isLandingModule() && vehicle.descentPercent() > 0
                && FlightSite.at(vehicle.level()) == destination;
    }

    float progress(float partialTick) {
        return Math.clamp((elapsed + partialTick) / duration, 0.0F, 1.0F);
    }

    void draw(GuiGraphicsExtractor gui, float partialTick, int moduleShot) {
        if (eventideOutbound()) { drawEventideCrossing(gui, partialTick, moduleShot); return; }
        int width = gui.guiWidth();
        int height = gui.guiHeight();
        float t = moduleShot > 0 ? 1.0F : progress(partialTick);
        int span = Math.min(width, height);
        gui.fill(0, 0, width, height, SPACE);
        gui.blit(id("textures/sky/overworld_stars.png"),0,0,width,height,.12F+t*.09F,.62F+t*.09F,.20F,.68F);

        float leaving = smooth(t / 0.64F);
        float arriving = smooth((t - 0.22F) / 0.78F);
        drawWorld(gui, origin, width * (0.26F - leaving * 0.44F), height * (0.52F + leaving * 0.06F),
                span * (0.66F - leaving * 0.37F), -1);
        drawWorld(gui, destination, width * (1.09F - arriving * 0.38F), height * (0.59F - arriving * 0.07F),
                span * (0.22F + arriving * 0.51F), 1);

        float separation = moduleShot > 0 ? smooth((moduleShot + partialTick) / MODULE_SHOT_TICKS) : 0;
        float shipX = width * (0.43F + 0.12F * t - 0.08F * separation);
        float shipY = height * (0.63F - 0.18F * t - 0.10F * separation);
        drawShip(gui, rocket, shipX, shipY, span * (0.41F - separation * 0.12F), 0.74F - t * 0.49F);
        if (separation > 0.0F) {
            drawShip(gui, landingModule, shipX + span * (0.06F + 0.24F * separation),
                    shipY + span * (0.03F + 0.18F * separation), span * (0.13F + 0.09F * separation), 0.24F);
        }

        int bars = Math.max(4, height / 18);
        gui.nextStratum();
        gui.fill(0, 0, width, bars, 0xff03070c);
        gui.fill(0, height - bars, width, height, 0xff03070c);
        float shotTick = moduleShot + partialTick;
        float ticks = elapsed + partialTick;
        float fade = moduleShot > 0 ? Math.min(shotTick, MODULE_SHOT_TICKS - shotTick) / 4.0F
                : Math.min(ticks, duration - ticks) / FADE_TICKS;
        int shade = Math.round(255 * (1 - Math.clamp(fade, 0, 1)));
        if (shade > 0) gui.fill(0, 0, width, height, shade << 24 | (SPACE & 0xffffff));
    }

    /** Only the inbound journey uses the Eventide horizon crossing. All timing
     * comes from the existing server transit progress, including a late join.
     * This is an exterior presentation, not a new flight or physics system. */
    boolean eventideOutbound() {
        return origin == FlightSite.EARTH && destination == FlightSite.EVENTIDE;
    }

    private void drawEventideCrossing(GuiGraphicsExtractor gui, float partialTick, int moduleShot) {
        int w=gui.guiWidth(),h=gui.guiHeight(),span=Math.min(w,h);
        float t=moduleShot>0?1F:progress(partialTick);
        float cx=w*(.59F-.06F*smooth(t/.70F)),cy=h*(.48F+.05F*smooth(t/.65F));
        gui.fill(0,0,w,h,0xff05070d);
        if(t<.82F){
            float approach=smooth(t/.66F);
            float horizon=smooth((t-.60F)/.20F);
            float bhSize=span*(.42F+approach*1.32F+horizon*3.15F);
            // A compact, curved lens field grows with the silhouette. It is
            // intentionally procedural screen-space parallax, never a gameplay shader.
            float lens=bhSize*.145F;
            gui.blit(id("textures/sky/overworld_stars.png"),0,0,w,h,.13F+t*.03F,.63F+t*.03F,.20F,.68F);
            gui.fill(0,0,w,h,Math.round(255*(.52F+.46F*horizon))<<24|0x05070d);
            gui.nextStratum(); drawPerspectiveStars(gui,w,h,cx,cy,lens,t,horizon,false);
            if(t<.24F){
                float departure=smooth(t/.24F);
                drawBody(gui,"moonview_earth",w*(-.10F-departure*.36F),h*.76F,span*(.96F-departure*.34F));
            }
            int n=Math.max(1,Math.round(bhSize));
            int left=Math.round(cx-bhSize*.5F),top=Math.round(cy-bhSize*.5F);
            gui.nextStratum();
            // The sky texture is horizontally mirrored by the sky quad; same
            // orientation here, with no duplicate/pasted cinematic bitmap.
            gui.blit(id("textures/sky/eventide_black_hole.png"),left,top,left+n,top+n,1,0,0,1);
            // In the last seconds the expanding horizon blends into an
            // optical tunnel, with luminous arcs rather than a blank frame.
            if(t>.735F){
                float blend=smooth((t-.735F)/.085F);
                gui.nextStratum();gui.fill(0,0,w,h,Math.round(255*blend*.96F)<<24|0x05070d);
                drawGlassOverlay(gui,w,h,t,blend);
            }
        }else if(t<.862F){
            drawHorizonTunnel(gui,w,h,t,1F);
        }else{
            float reveal=smooth((t-.862F)/.138F);
            gui.blit(id("textures/sky/overworld_stars.png"),0,0,w,h,.21F,.71F,.20F,.68F);
            drawHorizonBody(gui,w*.20F,h*.34F,span*(.72F-.08F*reveal));
            float planetX=w*(.98F-.17F*reveal),planetY=h*.54F;
            drawCinematicGlobe(gui,planetX,planetY,span*(.60F+.56F*reveal));
            int dark=moduleShot>0?Math.round(255*smooth((moduleShot+partialTick-MODULE_SHOT_TICKS+4F)/4F))
                    :Math.round(255*(1F-reveal));
            if(dark>0){gui.nextStratum();gui.fill(0,0,w,h,dark<<24|0x05070d);}
            if(moduleShot==0 && t<.938F)drawGlassOverlay(gui,w,h,t,1F-smooth((t-.862F)/.076F));
        }
        drawContinuousEventideShip(gui,t,moduleShot,partialTick,w,h);
        if(t>.723F&&t<.937F){float depth=smooth((t-.723F)/.08F)*(1F-smooth((t-.87F)/.067F)); gui.nextStratum();drawGlassParticles(gui,w,h,t,depth,true);}
        gui.nextStratum();int bars=Math.max(4,h/18);
        gui.fill(0,0,w,bars,0xff03070c);gui.fill(0,h-bars,w,h,0xff03070c);
    }

    /**
     * One ship, one continuous shot. The visual camera follows the existing
     * 3D model through the horizon: no disappearance or relocation between
     * approach, passage and emergence. It is solely a presentation of the
     * original transit clock, not a new vehicle or server trajectory.
     */
    private void drawContinuousEventideShip(GuiGraphicsExtractor gui,float t,int moduleShot,float partialTick,int w,int h){
        float span=Math.min(w,h);
        float approach=smooth(t/.66F),oldDive=smooth((t-.07F)/.62F);
        // A close, rear-three-quarter camera follows the actual T6 model.
        // The geometry retains its real proportions and visibly rolls toward
        // the lens while the distant field moves independently.
        float x=w*(.25F+.22F*oldDive),y=h*(.76F-.13F*oldDive);
        float size=span*(.57F-.15F*approach);
        float angle=.93F-oldDive*.35F,roll=.64F+oldDive*.23F,pitch=-.46F-oldDive*.18F;
        if(t>=.68F){
            float start=.68F,d=smooth((start-.07F)/.62F),a=smooth(start/.66F);
            float sx=w*(.25F+.22F*d),sy=h*(.76F-.13F*d);
            float ss=span*(.57F-.15F*a),sa=.93F-d*.35F;
            float chase=smooth((t-start)/.14F),exit=smooth((t-.82F)/.18F);
            x=lerp(sx,w*.50F,chase)+w*.065F*exit;
            y=lerp(sy,h*.72F,chase)-h*.185F*exit;
            size=lerp(ss,span*.70F,chase)-span*.345F*exit;
            angle=lerp(sa,.18F,chase)+1.21F*exit;
            roll=lerp(.64F+d*.23F,.52F,chase)+.10F*exit;
            pitch=lerp(-.46F-d*.18F,1.16F,chase)-1.41F*exit;
        }
        float separation=moduleShot>0?smooth((moduleShot+partialTick)/MODULE_SHOT_TICKS):0;
        x-=span*.08F*separation;y-=span*.045F*separation;size*=1F-.22F*separation;
        // Light flows behind and alongside the same T6. A light veil darkens
        // the vehicle gently in the passage but never erases the silhouette.
        // Snapshot lighting only; no entity or world state is affected.
        rocket.lightCoords=net.minecraft.util.LightCoordsUtil.withBlock(rocket.lightCoords,Math.round(10F+5F*smooth(t/.57F)));
        drawShipPose(gui,rocket,x,y,Math.max(span*.08F,size),angle,roll,pitch);
        if(t>.735F&&t<.938F){
            float shadow=smooth((t-.735F)/.075F)*(1F-smooth((t-.866F)/.072F));
            int alpha=Math.round(shadow*27);
            if(alpha>0){gui.nextStratum();gui.fill(0,0,w,h,alpha<<24|0x071424);}
        }
        if(separation>0F){
            drawShipPose(gui,landingModule,x+span*(.075F+.21F*separation),
                    y+span*(.035F+.13F*separation),span*(.12F+.10F*separation),1.1F,.48F,-.17F);
        }
        if(moduleShot>MODULE_SHOT_TICKS-4){
            gui.nextStratum();int fade=Math.round(255*smooth((moduleShot+partialTick-MODULE_SHOT_TICKS+4F)/4F));
            if(fade>0)gui.fill(0,0,w,h,fade<<24|0x05070d);
        }
    }

    private static float lerp(float from,float to,float t){return from+(to-from)*t;}

    private static void drawShipPose(GuiGraphicsExtractor gui,net.minecraft.client.renderer.entity.state.ItemEntityRenderState ship,
                                     float x,float y,float size,float angle,float roll,float pitch){
        if(ship==null||ship.item.isEmpty())return;
        gui.nextStratum();float h=Math.max(.2F,ship.boundingBoxHeight),scale=size/h;
        var rotation=new org.joml.Quaternionf().rotateZ((float)Math.PI+angle).rotateY(roll).rotateX(pitch);
        var center=new org.joml.Vector3f(0,h*.5F,0);rotation.transform(center);center.negate();
        int extent=Math.round(size*.86F),cx=Math.round(x),cy=Math.round(y);
        gui.entity(ship,scale,center,rotation,null,cx-extent,cy-extent,cx+extent,cy+extent);
    }
    /** Trace a small star field in curved screen-space bent paths. The
     * apparent position is pushed away from the growing lens; tangential arcs
     * and radial streaks increase only as the horizon is approached. */
    private static void drawCrossingStars(GuiGraphicsExtractor gui,int w,int h,float cx,float cy,float lens,float t,float dive){
        for(int i=0;i<230;i++){
            long seed=(i*92837111L+731171L)^((i+19L)*19349663L);seed^=seed>>>13;seed*=1274126177L;
            float x=(float)((seed&65535)/65535.0)*w;
            float y=(float)(((seed>>>20)&65535)/65535.0)*h;
            double dx=x-cx,dy=y-cy;
            double r=Math.max(1,Math.hypot(dx,dy)),a=Math.atan2(dy,dx);
            float drift=(i%3+1)*t*.035F;
            double lensed=Math.sqrt(r*r+lens*lens*.58)+drift*r;
            double bend=lens/(r+lens+1.0)*.20*(i%2==0?1:-1);
            a+=bend*t;
            int tint=i%11==0?0xffd6e4ed:i%3==0?0xff9cb4c6:0xff526477;
            int trail=1+(int)(Math.min(1,lens/(r+1))*4+dive*7);
            for(int k=0;k<trail;k++){
                double f=k/(double)Math.max(1,trail-1);
                double aa=a+f*(.018+.08*(1-dive))*Math.min(1,lens/(r+1));
                double rr=lensed+f*dive*spanOf(w,h)*.06;
                int px=(int)Math.round(cx+Math.cos(aa)*rr),py=(int)Math.round(cy+Math.sin(aa)*rr);
                if(px<0||py<0||px>=w||py>=h)continue;
                int alpha=(int)(255*(1-f*.70));
                gui.fill(px,py,px+(i%23==0?2:1),py+1,alpha<<24|(tint&0xffffff));
            }
        }
    }

    Component eventidePhase(float partialTick,int moduleShot){
        if(moduleShot>0)return Component.translatable("hud.astral_industries.rocket_module_separation");
        float p=progress(partialTick);
        return Component.translatable(p<.52F?"hud.astral_industries.eventide_approach":
                p<.735F?"hud.astral_industries.eventide_lensing":
                p<.862F?"hud.astral_industries.eventide_crossing":"hud.astral_industries.eventide_emergence");
    }

    private static void drawHorizonBody(GuiGraphicsExtractor gui,float x,float y,float size){
        int left=Math.round(x-size*.5F),top=Math.round(y-size*.5F),n=Math.max(1,Math.round(size));
        gui.blit(id("textures/sky/eventide_black_hole.png"),left,top,left+n,top+n,1,0,0,1);
    }

    /**
     * A dark irregular refractive field. The scene is calculated from the
     * actual transit clock. The star atlas is sampled in locally warped
     * patches, and moving optical reflections and sparse depth particles
     * supplement the field without showing a golden circular vortex.
     */
    private static void drawHorizonTunnel(GuiGraphicsExtractor gui,int w,int h,float t,float blend){
        if(blend<=0)return;
        float q=Math.clamp((t-.735F)/.19F,0F,1F);
        float power=blend*(.68F+.32F*(float)Math.sin(Math.PI*q));
        int nx=32,ny=18;
        Identifier stars=id("textures/sky/overworld_stars.png");
        // Each small patch samples a different portion of the star atlas.
        // Smooth lens fields move the sampling plane and stretch reflections.
        for(int j=0;j<ny;j++)for(int i=0;i<nx;i++){
            int x0=w*i/nx,x1=w*(i+1)/nx,y0=h*j/ny,y1=h*(j+1)/ny;
            float x=(i+.5F)/nx,y=(j+.5F)/ny;
            float xa=i/(float)nx,xb=(i+1F)/nx,ya=j/(float)ny,yb=(j+1F)/ny;
            float u0=.10F+.65F*glassWarp(xa,y,q,true),u1=.10F+.65F*glassWarp(xb,y,q,true);
            float v0=.13F+.70F*glassWarp(x,ya,q,false),v1=.13F+.70F*glassWarp(x,yb,q,false);
            int rw=Math.max(1,Math.round((u1-u0)*4096F)),rh=Math.max(1,Math.round((v1-v0)*2048F));
            gui.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,stars,x0,y0,u0*4096F,v0*2048F,x1-x0,y1-y0,rw,rh,4096,2048,Math.round(power*245)<<24|0xffffff);
        }
        // The warped background remains substantially dark; reflection
        // fragments are added as a separate optical layer below the ship.
        gui.nextStratum();gui.fill(0,0,w,h,Math.round(175*power)<<24|0x030811);
        drawGlassMaterial(gui,w,h,q,power);
        gui.nextStratum();drawGlassParticles(gui,w,h,t,power,false);
    }

    /** During entry/exit the refractive fragments are translucent over the
     * actual preceding/following composition, never an opaque replacement. */
    private static void drawGlassOverlay(GuiGraphicsExtractor gui,int w,int h,float t,float blend){
        if(blend<=0F)return;
        float q=Math.clamp((t-.735F)/.19F,0F,1F);
        float power=blend*(.68F+.32F*(float)Math.sin(Math.PI*q));
        drawGlassMaterial(gui,w,h,q,power);
        gui.nextStratum();drawGlassParticles(gui,w,h,t,power,false);
    }
    private static float glassWarp(float x,float y,float q,boolean horizontal){
        double out=horizontal?x:y;
        for(int i=0;i<4;i++){
            double cx=.19+i*.21+.035*Math.sin(q*3+i*1.6);
            double cy=.25+((i*7)%3)*.24+.035*Math.cos(q*2.6+i);
            double dx=x-cx,dy=y-cy;
            double r2=dx*dx/(.11+.018*i)+dy*dy/(.075+.025*i);
            double pull=Math.exp(-3.0*r2)*(.34+.12*Math.sin(q*4+i*1.8));
            out+=(horizontal?(dx+.73*dy):(dy-.55*dx))*pull;
        }
        out+=.016*Math.sin((horizontal?y:x)*17+q*4.8)*Math.sin(Math.PI*(horizontal?x:y));
        return (float)Math.clamp(out,0,1);
    }

    private static void drawGlassMaterial(GuiGraphicsExtractor gui,int w,int h,float q,float power){
        int span=Math.min(w,h);
        for(int layer=0;layer<2;layer++){
            float move=(layer==0?.06F:-.08F)*(q-.5F);
            int n=Math.round(span*(1.67F+layer*.46F+.19F*q));
            int opacity=Math.round((layer==0?225:135)*power);
            gui.pose().pushMatrix();gui.pose().translate(w*(.5F+move),h*(.5F-.035F*layer));gui.pose().scale(1.4F,.93F);gui.pose().rotate(.10F*layer+.045F*q);
            gui.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,id("textures/gui/eventide_crossing_glass.png"),-n/2,-n/2,0,0,n,n,1024,1024,1024,1024,opacity<<24|0xffffff);
            gui.pose().popMatrix();gui.nextStratum();
        }
    }

    /** Sparse depth rays and their offset optical ghosts, projected around
     * the view rather than radiating from a concentric ring. */
    private static void drawGlassParticles(GuiGraphicsExtractor gui,int w,int h,float t,float intensity,boolean foreground){
        float span=Math.min(w,h),cx=w*.52F,cy=h*.48F;
        int limit=foreground?22:84;
        for(int i=0;i<limit;i++){
            long n=(i*71113997L+66131L)^((i+11L)*117119L);n=(n^(n>>>13))*1274126177L;
            double x=((n&65535)/65535.0-.5)*15;
            double y=(((n>>>18)&65535)/65535.0-.5)*11;
            double start=((n>>>35)&65535)/65535.0;
            double phase=start+5-t*(foreground?3.1:1.65),z=1.2+9.8*(phase-Math.floor(phase));
            double px=cx+x*span*.78/z,py=cy+y*span*.78/z;
            double u=glassWarp((float)(px/w),(float)(py/h),t,true),v=glassWarp((float)(px/w),(float)(py/h),t,false);
            int sx=(int)(u*w),sy=(int)(v*h);
            if(px<0||py<0||px>w||py>h)continue;
            if(foreground&&Math.hypot(sx-cx,sy-cy)<span*.29)continue;
            double close=1-(z-1.2)/9.8,d=Math.max(1,Math.hypot(px-cx,py-cy));
            double len=(1+Math.pow(close,3)*21)*(foreground?1.4:1);
            int ex=(int)(sx-(px-cx)/d*len),ey=(int)(sy-(py-cy)/d*len);
            int rgb=i%13==0?0xe4c3a7:i%5==0?0xd7eef9:0x79b6da;
            int alpha=(int)(intensity*(.28+.72*close)*200*Math.min(1,Math.min((z-1.2)/.5,(11-z)/.9)));
            if(alpha<=0)continue;
            if(close>.35)line(gui,ex,ey,sx,sy,Math.round(alpha*.56F)<<24|rgb,w,h);
            gui.fill(sx,sy,sx+(close>.78?2:1),sy+1,alpha<<24|rgb);
            if(!foreground&&i%9==0){int gx=sx+Math.round(9+12*intensity),gy=sy-5;
                if(gx<w&&gy>=0)gui.fill(gx,gy,gx+1,gy+1,Math.round(alpha*.37F)<<24|0x9edcec);}
        }
    }
    private static void drawCinematicGlobe(GuiGraphicsExtractor gui,float x,float y,float size){
        int n=Math.max(1,Math.round(size)),left=Math.round(x-size*.5F),top=Math.round(y-size*.5F);
        gui.blit(id("textures/gui/eventide_cinematic_globe.png"),left,top,left+n,top+n,0,1,0,1);
    }

    /**
     * Perspective field: a fixed deterministic 3D distribution is projected
     * onto the chase camera. Nearby dust crosses the screen more quickly than
     * far stars, and bright particles stretch tangentially around the lens.
     */
    private static void drawPerspectiveStars(GuiGraphicsExtractor gui,int w,int h,float cx,float cy,float lens,float t,float dive,boolean foreground){
        float span=Math.min(w,h),focal=span*.84F;
        int limit=foreground?72:260;
        for(int i=0;i<limit;i++){
            long seed=(i*92837111L+731171L)^((i+19L)*19349663L);seed^=seed>>>13;seed*=1274126177L;
            double x=((seed&65535)/65535.0-.5)*15.5;
            double y=(((seed>>>17)&65535)/65535.0-.5)*10.5;
            double base=((seed>>>33)&65535)/65535.0;
            double speed=foreground?2.7:1.05;
            double cycle=base+4.0-t*speed;
            double depth=1.1+11.0*(cycle-Math.floor(cycle));
            double envelope=Math.min(1,Math.min((depth-1.1)/.7,(12.1-depth)/1.5));
            double px=x*focal/depth,py=y*focal/depth;
            double r=Math.max(1,Math.hypot(px,py)),a=Math.atan2(py,px);
            double curved=Math.sqrt(r*r+lens*lens*.4);
            double bend=(lens/(r+lens+1))*.25*(i%2==0?1:-1);
            a+=bend*t;
            int sx=(int)Math.round(cx+Math.cos(a)*curved),sy=(int)Math.round(cy+Math.sin(a)*curved);
            if(sx<0||sy<0||sx>=w||sy>=h)continue;
            if(foreground && curved<span*.27F)continue; // preserve readable silhouette
            double proximity=1.0-(depth-1.1)/11.0;
            int color=foreground?(i%7==0?0xffe0aa:0xc58850):(i%9==0?0xe2f0ff:i%3==0?0x9eb8d0:0x68849a);
            int alpha=(int)(envelope*(foreground?150*dive:65+145*proximity));
            if(alpha<=0)continue;
            double length=(1.0+4.0*proximity+14*dive*proximity)*(foreground?1.7:1.0);
            double endAngle=a-bend*.27*dive,endR=Math.max(1,curved-length);
            int ex=(int)(cx+Math.cos(endAngle)*endR),ey=(int)(cy+Math.sin(endAngle)*endR);
            if(depth<4||dive>.12F)line(gui,ex,ey,sx,sy,Math.round(alpha*.65F)<<24|color,w,h);
            gui.fill(sx,sy,sx+(proximity>.80?2:1),sy+1,alpha<<24|color);
        }
    }
    private static void line(GuiGraphicsExtractor gui,int x0,int y0,int x1,int y1,int color,int w,int h){
        int n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));
        if(n==0){if(x0>=0&&y0>=0&&x0<w&&y0<h)gui.fill(x0,y0,x0+1,y0+1,color);return;}
        n=Math.min(n,48);
        for(int k=0;k<=n;k++){
            int x=Math.round(x0+(x1-x0)*k/(float)n),y=Math.round(y0+(y1-y0)*k/(float)n);
            if(x>=0&&y>=0&&x<w&&y<h)gui.fill(x,y,x+1,y+1,color);
        }
    }
    private static int spanOf(int w,int h){return Math.min(w,h);}
    boolean matchesDestination(net.minecraft.world.level.Level level){
        return level!=null && FlightSite.at(level)==destination;
    }

    /** Seamlessly continues the voyage while the real vanilla chunk tracker is active. */
    void drawLoading(GuiGraphicsExtractor gui,boolean measured,float rawProgress){
        int w=gui.guiWidth(),h=gui.guiHeight(),span=Math.min(w,h);
        var font=net.minecraft.client.Minecraft.getInstance().font;
        gui.nextStratum();
        gui.fill(0,0,w,h,SPACE);
        gui.blit(id("textures/sky/overworld_stars.png"),0,0,w,h,.21F,.71F,.20F,.68F);
        if (eventideOutbound()) {drawHorizonBody(gui,w*.17F,h*.31F,span*.65F);drawCinematicGlobe(gui,w*.72F,h*.51F,span*.88F); }
        else drawWorld(gui,destination,w*.72F,h*.51F,span*.78F,1);
        drawShip(gui,rocket,w*.31F,h*.49F,span*.34F,eventideOutbound()?1.39F:.25F);
        int bars=Math.max(4,h/18);
        gui.nextStratum();
        gui.fill(0,0,w,bars,0xff03070c);
        gui.fill(0,h-bars,w,h,0xff03070c);
        int center=w/2;
        int box=Math.min(w-12,Math.max(202,font.width(routeLabel())+34));
        int left=center-box/2,right=left+box,y=Math.max(bars+5, h/16);
        gui.fill(left,y,right,y+40,0xe90b151d);
        gui.fill(left,y,left+2,y+40,0xff79e0d5);
        gui.fill(right-2,y,right,y+40,0xff79e0d5);
        gui.text(font,"ASTRAL // FLIGHT",left+8,y+5,0xffa0b9c4,false);
        gui.centeredText(font,Component.translatable("hud.astral_industries.rocket_loading_approach"),center,y+17,0xffeef5f6);
        gui.centeredText(font,routeLabel(),center,h-h/7-7,0xffe5edf1);
        int by=h-h/7+6,bw=Math.min(w-30,box-18),bx=center-bw/2;
        gui.fill(bx,by,bx+bw,by+3,0xff354551);
        if(measured && Float.isFinite(rawProgress)){
            gui.fill(bx,by,bx+Math.round(bw*Math.clamp(rawProgress,0F,1F)),by+3,0xff79e0d5);
        }else{
            int pulse=Math.max(8,bw/6);
            int offset=(int)((net.minecraft.util.Util.getMillis()/12)%(bw+pulse))-pulse;
            int start=Math.max(bx,bx+offset),end=Math.min(bx+bw,bx+offset+pulse);
            if(end>start)gui.fill(start,by,end,by+3,0xff79e0d5);
        }
        gui.centeredText(font,Component.translatable("hud.astral_industries.rocket_loading_terrain",destination.label()),center,by+7,0xffa6c0cc);
    }

    private static void drawStars(GuiGraphicsExtractor gui, int width, int height, float t) {
        for (int i = 0; i < 110; i++) {
            int layer = i % 3 + 1;
            int x = Math.floorMod(i * i * 83 + i * 239 - Math.round(width * t * layer * 0.16F), width);
            int y = Math.floorMod(i * i * 127 + i * 71 + Math.round(height * t * layer * 0.028F), height);
            int tint = i % 9 == 0 ? 0xff9dbdce : layer == 1 ? 0xff293d54 : 0xff506a83;
            gui.fill(x, y, x + (i % 9 == 0 ? 2 : 1), y + 1, tint);
        }
    }

    private static void drawWorld(GuiGraphicsExtractor gui, FlightSite site, float x, float y, float size, int side) {
        if (site == FlightSite.EVENTIDE) {
            drawBody(gui,"proximaview_black_hole",x+side*size*.32F,y-size*.34F,size*1.25F);
            drawBody(gui,"eventide",x,y,size);
            return;
        }
        String body = CelestialCatalog.observerBody(site);
        if (body == null) return;
        switch (body) {
            case "titan" -> {
                float parentX = x + side * size * 0.40F;
                float parentY = y - size * 0.30F;
                drawRings(gui, parentX, parentY, size * 0.73F, false);
                drawBody(gui, "saturn", parentX, parentY, size * 0.81F);
                drawRings(gui, parentX, parentY, size * 0.73F, true);
            }
            case "europa" -> drawBody(gui, "jupiter", x + side * size * 0.41F, y - size * 0.29F, size * 0.86F);
            case "triton" -> drawBody(gui, "neptune", x + side * size * 0.42F, y - size * 0.29F, size * 0.81F);
        }
        int left = Math.round(x - size / 2), top = Math.round(y - size / 2);
        int length = Math.max(1, Math.round(size));
        Identifier texture = "proxima_b".equals(body)
                ? id("textures/gui/planetary_proxima_b.png") : id("textures/sky/" + body + ".png");
        gui.blit(texture, left, top, left + length, top + length, 0, 1, 0, 1);
    }

    private static void drawBody(GuiGraphicsExtractor gui, String body, float x, float y, float size) {
        int left = Math.round(x - size / 2), top = Math.round(y - size / 2);
        int length = Math.max(1, Math.round(size));
        gui.blit(id("textures/sky/" + body + ".png"), left, top, left + length, top + length, 0, 1, 0, 1);
    }

    private static void drawRings(GuiGraphicsExtractor gui, float x, float y, float radius, boolean front) {
        gui.nextStratum();
        gui.pose().pushMatrix();
        gui.pose().translate(x, y);
        gui.pose().rotate(-0.27F);
        ring(gui, radius, radius * 0.75F, 0x90aa8c6e, front);
        ring(gui, radius * 0.93F, radius * 0.81F, 0xa7e2c6a0, front);
        ring(gui, radius * 0.69F, radius * 0.60F, 0xb0b9a084, front);
        gui.pose().popMatrix();
        gui.nextStratum();
    }

    private static void ring(GuiGraphicsExtractor gui, float outer, float inner, int color, boolean front) {
        float height = outer * 0.24F;
        float innerHeight = inner * 0.24F;
        for (int row = 0; row < height; row++) {
            int end = ellipseWidth(outer, height, row);
            int start = row >= innerHeight ? 0 : ellipseWidth(inner, innerHeight, row);
            int y = front ? row : -row - 1;
            if (start < end) {
                gui.fill(-end, y, -start, y + 1, color);
                gui.fill(start, y, end, y + 1, color);
            }
        }
    }

    private static int ellipseWidth(float radius, float height, int row) {
        float offset = (row + 0.5F) / height;
        return (int) (radius * Math.sqrt(Math.max(0, 1 - offset * offset)));
    }

    private static void drawShip(GuiGraphicsExtractor gui, net.minecraft.client.renderer.entity.state.ItemEntityRenderState ship, float x,float y,float size,float angle){
        if(ship==null || ship.item.isEmpty())return;
        gui.nextStratum();
        float h=Math.max(.2F,ship.boundingBoxHeight);
        float scale=size/h;
        var rotation=new org.joml.Quaternionf().rotateZ((float)Math.PI+angle).rotateY(.48F).rotateX(-.17F);
        var center=new org.joml.Vector3f(0,h*.5F,0);
        rotation.transform(center);center.negate();
        int extent=Math.round(size*.86F);
        int cx=Math.round(x),cy=Math.round(y);
        gui.entity(ship,scale,center,rotation,null,cx-extent,cy-extent,cx+extent,cy+extent);
    }

    private static float smooth(float value) {
        float t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
    }
}





