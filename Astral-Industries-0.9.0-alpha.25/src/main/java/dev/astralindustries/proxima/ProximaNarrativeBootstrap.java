
package dev.astralindustries.proxima;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.AstralIndustries;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Read region headers only; never force/generate or edit existing terrain while selecting the expedition. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ProximaNarrativeBootstrap {
    private static final org.slf4j.Logger LOG=LogUtils.getLogger();
    @SubscribeEvent public static void onLevelLoad(LevelEvent.Load event){
        if(event.getLevel() instanceof ServerLevel l&&FlightSite.at(l)==FlightSite.PROXIMA_B)ProximaNarrativePlan.initialize(l);
    }
    public static Predicate<BoundingBox> virginTerrain(ServerLevel l){
        var root=l.getServer().getWorldPath(LevelResource.ROOT);
        var dir=DimensionType.getStorageFolder(l.dimension(),root).resolve("region");
        var occupancy=new HashMap<Long,BitSet>();
        return box->{
            for(int cx=(box.minX()>>4)-1;cx<=(box.maxX()>>4)+1;cx++)for(int cz=(box.minZ()>>4)-1;cz<=(box.maxZ()>>4)+1;cz++){
                int rx=Math.floorDiv(cx,32),rz=Math.floorDiv(cz,32);
                long key=((long)rx<<32)|(rz&0xffffffffL);
                var occupied=occupancy.computeIfAbsent(key,unused->readHeader(dir.resolve("r."+rx+"."+rz+".mca")));
                if(occupied.get(Math.floorMod(cx,32)+32*Math.floorMod(cz,32)))return false;
            }
            return true;
        };
    }
    private static BitSet readHeader(Path p){
        var result=new BitSet(1024);if(!Files.isRegularFile(p))return result;
        try(var file=new RandomAccessFile(p.toFile(),"r")){
            if(file.length()==0)return result;
            if(file.length()<4096)throw new EOFException("Incomplete region header "+p.getFileName());
            for(int i=0;i<1024;i++)if((file.readInt()>>>8)!=0)result.set(i);
        }catch(IOException e){result.set(0,1024);LOG.warn("Skipping region with unreadable header {}",p.getFileName(),e);}
        return result;
    }
}

