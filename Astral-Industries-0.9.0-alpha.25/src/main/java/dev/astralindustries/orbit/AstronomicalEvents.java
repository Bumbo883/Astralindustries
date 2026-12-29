package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** A09: one deterministic, server-owned Overworld calendar, never modifies the world clock. */
public final class AstronomicalEvents extends SavedData {
    public enum Kind { NONE, SOLAR, LUNAR, METEORS }
    public record Window(Kind kind, long start, long end) {
        public boolean active(long now) {return now>=start && now<end;}
        public int fraction(long now) {return (int)Math.clamp((now-start)*1000/(end-start),0,1000);}
    }
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS=DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES,AstralIndustries.MOD_ID);
    private static final Supplier<AttachmentType<Integer>> VISUAL=ATTACHMENTS.register("astronomical_event",()->AttachmentType.builder(()->0)
        .sync((holder,recipient)->holder==recipient,net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());
    private static final Codec<AstronomicalEvents> CODEC=Codec.intRange(0,1).xmap(AstronomicalEvents::new,d->d.cycle);
    private static final SavedDataType<AstronomicalEvents> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"astronomical_events"),()->new AstronomicalEvents(-1),CODEC);
    private int cycle;
    private AstronomicalEvents(int cycle){this.cycle=cycle;}
    public static AstronomicalEvents get(ServerLevel level){var earth=level.getServer().overworld();var data=earth.getDataStorage().computeIfAbsent(TYPE);if(data.cycle<0){data.cycle=(int)(earth.getSeed()&1L);data.setDirty();}return data;}
    public static void register(IEventBus bus){ATTACHMENTS.register(bus);}
    public static int snapshot(Player p){return p.getData(VISUAL);}
    public static Kind kind(int packed){return Kind.values()[packed&3];}
    public static float progress(int packed){return (packed>>>2)/1000F;}
    public static int pack(Kind type,int fraction){return (Math.clamp(fraction,0,1000)<<2)|type.ordinal();}
    public static Window forDay(long day,int cycle) {
        long base=day*24000L;
        long phase=Math.floorMod(day,16);
        if(phase==cycle*8+4) return new Window(Kind.SOLAR,base+4000,base+8000);
        if(phase==cycle*8) return new Window(Kind.LUNAR,base+17000,base+21000);
        // One night in every four, never the full/new-moon dates.
        if(Math.floorMod(day,4)==2) return new Window(Kind.METEORS,base+14000,base+20000);
        return null;
    }
    public Window forecast(long now){
        long day=Math.floorDiv(now,24000L);
        for(int i=0;i<=16;i++){Window w=forDay(day+i,cycle);if(w!=null&&w.end()>now)return w;}
        throw new IllegalStateException("Astral event calendar exhausted");
    }
    public static float envelope(float p){float t=Math.clamp(Math.min(p,1-p)*2F,0F,1F);return t*t*(3F-2F*t);}
    public static void tick(ServerTickEvent.Post event) {
        ServerLevel earth=event.getServer().overworld();
        if(earth.getGameTime()%10!=0)return;
        AstronomicalEvents data=get(earth);
        long now=earth.getOverworldClockTime();
        Window w=data.forecast(now);
        int active=w.active(now)?pack(w.kind(),w.fraction(now)):0;
        for(ServerPlayer p:event.getServer().getPlayerList().getPlayers()){
            int value=p.level().dimension()==Level.OVERWORLD?active:0;
            if(p.getData(VISUAL)!=value)p.setData(VISUAL,value);
        }
    }
}