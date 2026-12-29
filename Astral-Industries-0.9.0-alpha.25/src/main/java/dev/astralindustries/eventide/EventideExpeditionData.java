package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import java.util.*;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.item.ItemStack;
/** Serial per player and part. Only one current valid component; reissue invalidates all older copies. */
public final class EventideExpeditionData extends SavedData {
    private static final Codec<Map<UUID,List<Integer>>> CODEC=Codec.unboundedMap(UUIDUtil.STRING_CODEC,Codec.INT.listOf());
    private static final SavedDataType<EventideExpeditionData> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_expedition"),EventideExpeditionData::new,CODEC.xmap(EventideExpeditionData::new,d->d.parts));
    private final Map<UUID,List<Integer>> parts=new LinkedHashMap<>();
    public EventideExpeditionData(){}
    private EventideExpeditionData(Map<UUID,List<Integer>> m){parts.putAll(m);}
    public static EventideExpeditionData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
    private List<Integer> state(UUID p){var s=parts.get(p);if(s==null||s.size()<6)return Collections.nCopies(14,0);if(s.size()==14)return s;var v=new ArrayList<Integer>(s.subList(0,Math.min(14,s.size())));while(v.size()<14)v.add(0);return List.copyOf(v);}
    public int neuralSerial(UUID p){return state(p).get(6);}public boolean neuralUsed(UUID p){return state(p).get(7)>0;}
    public boolean validNeural(UUID p,ItemStack s){return complete(p)&&!neuralUsed(p)&&EventideContent.matchesNeural(s,p,neuralSerial(p));}
    public int nextNeural(UUID p){return Math.addExact(neuralSerial(p),1);}
    public void recordNeural(UUID p,int serial){if(!complete(p)||neuralUsed(p)||serial!=nextNeural(p))throw new IllegalArgumentException("neural serial");var v=new ArrayList<>(state(p));v.set(6,serial);parts.put(p,List.copyOf(v));setDirty();}
    public void consumeNeural(UUID p){if(neuralSerial(p)<1||neuralUsed(p))throw new IllegalStateException("neural already consumed");var v=new ArrayList<>(state(p));v.set(7,1);parts.put(p,List.copyOf(v));setDirty();}
    public int navigationSerial(UUID p){return state(p).get(8);}public boolean navigationUsed(UUID p){return state(p).get(9)>0;}
    public boolean validNavigation(UUID p,ItemStack stack){return complete(p)&&neuralUsed(p)&&!navigationUsed(p)&&EventideContent.matchesNavigation(stack,p,navigationSerial(p));}
    public int nextNavigation(UUID p){return Math.addExact(navigationSerial(p),1);}
    public void recordNavigation(UUID p,int serial){if(!complete(p)||!neuralUsed(p)||navigationUsed(p)||serial!=nextNavigation(p))throw new IllegalArgumentException("navigation serial");var v=new ArrayList<>(state(p));v.set(8,serial);parts.put(p,List.copyOf(v));setDirty();}
    public void consumeNavigation(UUID p){if(navigationSerial(p)<1||navigationUsed(p))throw new IllegalStateException("navigation already consumed");var v=new ArrayList<>(state(p));v.set(9,1);parts.put(p,List.copyOf(v));setDirty();}
    public int industrialSerial(UUID p){return state(p).get(10);}public boolean industrialUsed(UUID p){return state(p).get(11)>0;}
    public boolean validIndustrial(UUID p,ItemStack stack){return complete(p)&&navigationUsed(p)&&!industrialUsed(p)&&EventideContent.matchesIndustrial(stack,p,industrialSerial(p));}
    public int nextIndustrial(UUID p){return Math.addExact(industrialSerial(p),1);}
    public void recordIndustrial(UUID p,int serial){if(!complete(p)||!navigationUsed(p)||industrialUsed(p)||serial!=nextIndustrial(p))throw new IllegalArgumentException("industrial serial");var v=new ArrayList<>(state(p));v.set(10,serial);parts.put(p,List.copyOf(v));setDirty();}
    public void consumeIndustrial(UUID p){if(industrialSerial(p)<1||industrialUsed(p))throw new IllegalStateException("industrial already consumed");var v=new ArrayList<>(state(p));v.set(11,1);parts.put(p,List.copyOf(v));setDirty();}
    public int energySerial(UUID p){return state(p).get(12);}public boolean energyUsed(UUID p){return state(p).get(13)>0;}
    public boolean validEnergy(UUID p,ItemStack stack){return complete(p)&&industrialUsed(p)&&!energyUsed(p)&&EventideContent.matchesEnergy(stack,p,energySerial(p));}
    public int nextEnergy(UUID p){return Math.addExact(energySerial(p),1);}
    public void recordEnergy(UUID p,int serial){if(!complete(p)||!industrialUsed(p)||energyUsed(p)||serial!=nextEnergy(p))throw new IllegalArgumentException("energy serial");var v=new ArrayList<>(state(p));v.set(12,serial);parts.put(p,List.copyOf(v));setDirty();}
    public void consumeEnergy(UUID p){if(energySerial(p)<1||energyUsed(p))throw new IllegalStateException("energy already consumed");var v=new ArrayList<>(state(p));v.set(13,1);parts.put(p,List.copyOf(v));setDirty();}
    public int serial(UUID p,int i){return state(p).get(i);}
    public int count(UUID p){int n=0;for(int i=0;i<5;i++)if(serial(p,i)>0)n++;return n;}
    public boolean complete(UUID p){return count(p)==5;}
    public boolean researchPowered(UUID p){return state(p).get(5)>0;}
    public void restoreResearch(UUID p){var s=new ArrayList<>(state(p));s.set(5,1);parts.put(p,List.copyOf(s));setDirty();}
    public int nextSerial(UUID p,int i){return Math.addExact(serial(p,i),1);}
    public void record(UUID p,int i,int s){if(s!=nextSerial(p,i))throw new IllegalArgumentException("non-monotonic serial");var v=new ArrayList<>(state(p));v.set(i,s);parts.put(p,List.copyOf(v));setDirty();}
    public boolean valid(UUID p,int i,ItemStack s){return EventideContent.matches(s,p,i,serial(p,i));}
}