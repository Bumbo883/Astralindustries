package dev.astralindustries.client;
import dev.astralindustries.orbit.AstronomicalEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

public final class AstronomicalEventVisual {
    private AstronomicalEventVisual(){}
    public static int active() {
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.level.dimension()!=Level.OVERWORLD
            ||!ClientSkyConfig.CELESTIAL_ENABLED.get()||!ClientSkyConfig.OVERWORLD_CELESTIAL.get()
            ||!ClientSkyConfig.ASTRONOMICAL_EVENTS.get())return 0;
        return AstronomicalEvents.snapshot(mc.player);
    }
    public static float progress(AstronomicalEvents.Kind kind) {
        int snapshot=active();
        return AstronomicalEvents.kind(snapshot)==kind?AstronomicalEvents.progress(snapshot):-1F;
    }
    public static float solarCover() {
        float p=progress(AstronomicalEvents.Kind.SOLAR);
        if(p<0)return 0;
        float offset=Math.abs(p-.5F)*4F;
        return Math.clamp(1F-offset,0F,1F);
    }
    public static int blend(int a,int b,float t){
        int r=Math.round((a>>16&255)*(1-t)+(b>>16&255)*t);
        int g=Math.round((a>>8&255)*(1-t)+(b>>8&255)*t);
        int bl=Math.round((a&255)*(1-t)+(b&255)*t);
        return (a&0xFF000000)|r<<16|g<<8|bl;
    }
}