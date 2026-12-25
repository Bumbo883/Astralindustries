
package dev.astralindustries.proxima;
import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
/** Four distinct resonance fragments and an independently persistent future route flag per player. */
public final class ProximaNarrativeData extends SavedData {
    public static final int ALL=15, COMPLETE=16;
    private static final Codec<Map<UUID,Integer>> CODEC=Codec.unboundedMap(UUIDUtil.STRING_CODEC,Codec.INT);
    private static final SavedDataType<ProximaNarrativeData> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_narrative"),ProximaNarrativeData::new,CODEC.xmap(ProximaNarrativeData::new,x->x.flags));
    private final Map<UUID,Integer> flags=new LinkedHashMap<>();
    public ProximaNarrativeData(){}
    private ProximaNarrativeData(Map<UUID,Integer> values){flags.putAll(values);}
    public static ProximaNarrativeData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
    public int mask(UUID player){return flags.getOrDefault(player,0)&ALL;}
    public boolean all(UUID player){return mask(player)==ALL;}
    public boolean eventideReady(UUID player){return (flags.getOrDefault(player,0)&COMPLETE)!=0;}
    public boolean record(UUID player,int index){
        if(index<0||index>=4)return false;int old=flags.getOrDefault(player,0),next=old|(1<<index);if(old==next)return false;flags.put(player,next);setDirty();return true;
    }
    public boolean complete(UUID player){if(!all(player)||eventideReady(player))return false;flags.put(player,flags.getOrDefault(player,0)|COMPLETE);setDirty();return true;}
}

