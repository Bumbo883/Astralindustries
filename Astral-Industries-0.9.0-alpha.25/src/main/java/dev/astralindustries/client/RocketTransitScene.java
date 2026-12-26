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
        drawWorld(gui,destination,w*.72F,h*.51F,span*.78F,1);
        drawShip(gui,rocket,w*.31F,h*.49F,span*.34F,.25F);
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
        String body = CelestialCatalog.observerBody(site);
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





