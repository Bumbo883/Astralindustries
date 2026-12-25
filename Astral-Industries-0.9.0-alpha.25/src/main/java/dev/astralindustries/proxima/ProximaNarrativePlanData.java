
package dev.astralindustries.proxima;
import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Fixed for the lifetime of a save; no regeneration of revealed coordinates on reload. */
public final class ProximaNarrativePlanData extends SavedData {
    private static final Codec<List<Integer>> CODEC=Codec.INT.listOf();
    private static final SavedDataType<ProximaNarrativePlanData> TYPE=new SavedDataType<>(
        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_narrative_plan"),
        ProximaNarrativePlanData::new,CODEC.xmap(ProximaNarrativePlanData::new,x->x.values));
    private List<Integer> values=List.of();
    public ProximaNarrativePlanData(){}
    private ProximaNarrativePlanData(List<Integer> v){values=List.copyOf(v);}
    public static ProximaNarrativePlanData get(ServerLevel l){return l.getDataStorage().computeIfAbsent(TYPE);}
    public Optional<ProximaNarrativePlan.Plan> plan(){
        if(values.size()!=25)return Optional.empty();var sites=new ArrayList<ProximaNarrativePlan.Site>(5);
        for(int i=0;i<25;i+=5)sites.add(new ProximaNarrativePlan.Site(new ChunkPos(values.get(i),values.get(i+1)),new BlockPos(values.get(i+2),values.get(i+3),values.get(i+4))));
        return Optional.of(new ProximaNarrativePlan.Plan(sites.subList(0,4),sites.get(4)));
    }
    public void store(ProximaNarrativePlan.Plan plan){
        if(!plan.ready()||!values.isEmpty())return;var sites=new ArrayList<>(plan.monoliths());sites.add(plan.vault());var v=new ArrayList<Integer>(25);
        for(var s:sites){v.add(s.chunk().x());v.add(s.chunk().z());v.add(s.position().getX());v.add(s.position().getY());v.add(s.position().getZ());}
        values=List.copyOf(v);setDirty();
    }
}

