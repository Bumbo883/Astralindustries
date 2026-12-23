package dev.astralindustries.proxima;

import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.registry.AstralContent;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Native, local gravitational fields. One server clock per field; no force from collected blocks.
 * Only loaded chunks near players are indexed, and block updates occur on phase transitions. */
public final class GraviticAnomaly {
    private GraviticAnomaly(){}
    public static final int PERIOD=200,PULSE_BEGIN=160,PULSE_END=172;
    public static final double RADIUS=12.0;
    private static final Map<ServerLevel,Map<Long,Field>> LEVELS=new WeakHashMap<>();
    static final class Field {
        final int x,z; long scanAt=Long.MIN_VALUE;int visual=-1;
        int y;List<BlockPos> cells=List.of(),centers=List.of();
        Field(int x,int z){this.x=x;this.z=z;}
    }
    public record Center(int x,int z){}
    public static Center center(long seed,int gx,int gz){
        long h=ProximaLandscape.mix(seed^0x50524f58494d414cL,gx,gz);
        if(ProximaLandscape.mod(h,3)!=0)return null;
        int x=gx*128+44+ProximaLandscape.mod(h>>>8,40),z=gz*128+44+ProximaLandscape.mod(h>>>20,40);
        return ProximaLandscape.landing(x,z)?null:new Center(x,z);
    }
    public static int cycle(long gameTime,long seed,int x,int z){
        return (int)Math.floorMod(gameTime+ProximaLandscape.mod(ProximaLandscape.mix(seed^0x47524156L,x,z),PERIOD),PERIOD);
    }
    public static boolean pulsing(int elapsed){return elapsed>=PULSE_BEGIN&&elapsed<PULSE_END;}
    /** 0 dark; warning blinks accelerate as remaining time falls; 3 peak; cooldown dark. */
    public static int phase(int e){
        if(pulsing(e))return 3;
        if(e>=PULSE_END)return 0;
        if(e<80)return e%32<8?1:0;
        if(e<120)return (e-80)%20<7?1:0;
        if(e<144)return (e-120)%12<6?2:0;
        return (e-144)%8<4?2:0;
    }
    static boolean nativeStone(ServerLevel l,BlockPos p){
        if(!l.hasChunkAt(p))return false;
        var s=l.getBlockState(p);return s.is(ProximaDecor.GRAVITIC_STONE.get())&&s.getValue(GraviticStoneBlock.NATURAL);
    }
    private static void refresh(ServerLevel l,Field f,long now){
        List<BlockPos> found=new ArrayList<>(),centers=new ArrayList<>();double best=Double.POSITIVE_INFINITY;int y=0;
        for(int dx=-12;dx<=12;dx++)for(int dz=-12;dz<=12;dz++){
            double d=Math.hypot(dx,dz);if(d>=12)continue;
            int x=f.x+dx,z=f.z+dz;
            if(!l.hasChunkAt(new BlockPos(x,64,z)))continue;
            int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            for(int j=1;j<=7;j++){
                var p=new BlockPos(x,top-j,z);if(!nativeStone(l,p))continue;
                found.add(p);
                if(d<3.01){centers.add(p);if(d<best){best=d;y=p.getY()+1;}}
            }
        }
        f.cells=List.copyOf(found);f.centers=List.copyOf(centers);f.y=y;f.scanAt=now;f.visual=-1;
    }
    private static void paint(ServerLevel l,Field f,int phase){
        if(f.visual==phase)return;
        for(var p:f.cells)if(nativeStone(l,p)){
            var s=l.getBlockState(p);
            if(s.getValue(GraviticStoneBlock.PHASE)!=phase)l.setBlock(p,s.setValue(GraviticStoneBlock.PHASE,phase),2);
        }
        f.visual=phase;
    }
    public static boolean canPull(Entity e){
        if(!e.isAlive()||e.isSpectator()||e.isPassenger()||e.isVehicle())return false;
        if(e instanceof ServerPlayer p && (p.isCreative()||p.getAbilities().flying))return false;
        return e instanceof LivingEntity||e instanceof ItemEntity;
    }
    public static boolean mitigated(Entity e){
        return e instanceof LivingEntity living&&living.getItemBySlot(EquipmentSlot.CHEST).is(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get());
    }
    /** Horizontal force only. Preserve vertical velocity and never move a player directly,
     * damage blocks, or accelerate a target after it escapes the radius. */
    public static Vec3 impulse(Vec3 pos,Vec3 center,boolean protectedSuit){
        double dx=center.x-pos.x,dz=center.z-pos.z,d=Math.hypot(dx,dz);
        if(d<=1.25||d>=RADIUS||Math.abs(pos.y-center.y)>5)return Vec3.ZERO;
        double strength=(.035+.045*(1-d/RADIUS))*(protectedSuit?.45:1);
        return new Vec3(dx/d*strength,0,dz/d*strength);
    }
    public static boolean apply(Entity e,Vec3 center){
        if(!canPull(e))return false;
        Vec3 force=impulse(e.position(),center,mitigated(e));if(force.lengthSqr()<1e-9)return false;
        Vec3 old=e.getDeltaMovement();e.setDeltaMovement(old.add(force));e.hurtMarked=true;e.needsSync=true;return true;
    }
    public static void onLevelTick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel l)||FlightSite.at(l)!=FlightSite.PROXIMA_B)return;
        long now=l.getGameTime();var fields=LEVELS.computeIfAbsent(l,k->new HashMap<>());
        Set<Long> nearby=new HashSet<>();
        for(var p:l.players()){
            if(p.isSpectator())continue;
            int gx=Math.floorDiv(p.getBlockX(),128),gz=Math.floorDiv(p.getBlockZ(),128);
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                var c=center(l.getSeed(),gx+dx,gz+dz);if(c==null||Math.hypot(p.getX()-c.x-.5,p.getZ()-c.z-.5)>80)continue;
                long key=BlockPos.asLong(c.x,0,c.z);nearby.add(key);fields.computeIfAbsent(key,k->new Field(c.x,c.z));
            }
        }
        var it=fields.entrySet().iterator();
        while(it.hasNext()){
            var entry=it.next();var f=entry.getValue();
            if(!nearby.contains(entry.getKey())){paint(l,f,0);it.remove();continue;}
            if(f.scanAt==Long.MIN_VALUE||now-f.scanAt>=40)refresh(l,f,now);
            boolean active=f.centers.stream().anyMatch(pos->nativeStone(l,pos));
            int elapsed=cycle(now,l.getSeed(),f.x,f.z),phase=active?phase(elapsed):0;
            paint(l,f,phase);if(!active||!pulsing(elapsed))continue;
            var center=new Vec3(f.x+.5,f.y,f.z+.5);
            var area=new AABB(center.x-RADIUS,center.y-5,center.z-RADIUS,center.x+RADIUS,center.y+5,center.z+RADIUS);
            if(elapsed==PULSE_BEGIN)l.sendParticles(ParticleTypes.REVERSE_PORTAL,center.x,center.y+.5,center.z,24,3,.45,3,.035);
            for(var target:l.getEntitiesOfClass(Entity.class,area,GraviticAnomaly::canPull)){
                if(!l.hasChunkAt(target.blockPosition()))continue;
                int surface=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,target.getBlockX(),target.getBlockZ());
                if(target.getY()<surface-3)continue;
                apply(target,center);
            }
        }
        if(fields.isEmpty())LEVELS.remove(l);
    }
}