package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.proxima.ProximaNarrativeBootstrap;
import dev.astralindustries.rocket.FlightSite;
import com.mojang.serialization.Codec;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
/** Five finite sites selected from virgin terrain before any new chunks are generated.
 * Old worlds retain their existing terrain. Coordinates are persisted, never re-rolled on reload. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideFacilityPlan extends SavedData {
    public static final int RADIUS=24;
    private static final Codec<List<Integer>> CODEC=Codec.INT.listOf();
    private static final SavedDataType<EventideFacilityPlan> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_facilities"),EventideFacilityPlan::new,CODEC.xmap(EventideFacilityPlan::new,p->p.values));
    private static final Map<ServerLevel,List<BlockPos>> CACHE=new ConcurrentHashMap<>(); private static final Map<ServerLevel,Boolean> REFINED=new ConcurrentHashMap<>(); public static boolean refined(ServerLevel l){return REFINED.getOrDefault(l,false);} private static final Map<ServerLevel,Boolean> SUNFLOWERS=new ConcurrentHashMap<>(); public static boolean sunflowers(ServerLevel l){return SUNFLOWERS.getOrDefault(l,false);}
    private List<Integer> values=List.of();
    private EventideFacilityPlan(){}
    private EventideFacilityPlan(List<Integer> v){values=List.copyOf(v);}
    public static List<BlockPos> sites(ServerLevel l){return CACHE.getOrDefault(l,List.of());}
    public static BlockPos center(ServerLevel l,int index){var s=sites(l);return s.size()==5?s.get(index):null;}
    public static BlockPos terminal(ServerLevel l,int index){var c=center(l,index);return c==null?null:c.offset(-4,index==2?-19:1,0);}
    public static BoundingBox bounds(BlockPos c){return new BoundingBox(c.getX()-RADIUS,45,c.getZ()-RADIUS,c.getX()+RADIUS,122,c.getZ()+RADIUS);}
    public static List<BlockPos> resolve(long seed,java.util.function.Predicate<BoundingBox> free){
        int[][] base={{96,0},{176,112},{48,208},{-104,164},{-144,24}};
        // rotate the expedition coordinates by seed, but never the wave-facing shelter geometry.
        int turn=(int)Math.floorMod(seed,4);
        var shifts=new ArrayList<int[]>();shifts.add(new int[]{0,0});
        for(int ring=1;ring<=64;ring++)for(int x=-ring;x<=ring;x++)for(int z=-ring;z<=ring;z++)if(Math.max(Math.abs(x),Math.abs(z))==ring)shifts.add(new int[]{x*256,z*256});
        for(var shift:shifts){
            var list=new ArrayList<BlockPos>(5);boolean ok=true;
            for(int i=0;i<5;i++){
                int x=base[i][0]*3,z=base[i][1]*3;for(int t=0;t<turn;t++){int old=x;x=-z;z=old;}
                var c=new BlockPos(x+shift[0],98,z+shift[1]);var b=bounds(c);
                if(Math.hypot(c.getX(),c.getZ())<70||!free.test(b)){ok=false;break;}
                list.add(c);
            }
            if(ok)return List.copyOf(list);
        }
        return List.of();
    }
    @SubscribeEvent public static void load(LevelEvent.Load e){
        if(!(e.getLevel() instanceof ServerLevel l)||FlightSite.at(l)!=FlightSite.EVENTIDE)return;
        var data=l.getDataStorage().computeIfAbsent(TYPE);
        List<BlockPos> plan;
        if(data.values.size()==10||data.values.size()==11){var out=new ArrayList<BlockPos>();for(int i=0;i<10;i+=2)out.add(new BlockPos(data.values.get(i),98,data.values.get(i+1)));plan=List.copyOf(out);}
        else{
            plan=resolve(l.getSeed(),ProximaNarrativeBootstrap.virginTerrain(l));
            if(plan.size()==5){var v=new ArrayList<Integer>();for(var p:plan){v.add(p.getX());v.add(p.getZ());}v.add(3);data.values=List.copyOf(v);data.setDirty();}
        }
        CACHE.put(l,plan);REFINED.put(l,data.values.size()==11&&(data.values.get(10)==2||data.values.get(10)==3));SUNFLOWERS.put(l,data.values.size()==11&&data.values.get(10)==3);com.mojang.logging.LogUtils.getLogger().info("EVENTIDE_FACILITIES plan {}",plan);
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e){if(e.getLevel() instanceof ServerLevel l){CACHE.remove(l);REFINED.remove(l);SUNFLOWERS.remove(l);}}
}