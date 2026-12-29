package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.*;
/** One owner-bound deferred mission. Its payload is a comparison snapshot, never an inventory or reward. */
public final class ArisMissionScheduleData extends SavedData {
 public static final int COST=100;
 public record Job(UUID rocket,String dimension,BlockPos pad,long due,ItemStack payload,int target,int sector,int batch,int base,int fuel,int tier) {
  static final Codec<Job> CODEC=RecordCodecBuilder.create(i->i.group(
   UUIDUtil.STRING_CODEC.fieldOf("rocket").forGetter(Job::rocket),
   Codec.STRING.fieldOf("dimension").forGetter(Job::dimension),
   BlockPos.CODEC.fieldOf("pad").forGetter(Job::pad),
   Codec.LONG.fieldOf("due").forGetter(Job::due),
   ItemStack.OPTIONAL_CODEC.fieldOf("payload").forGetter(Job::payload),
   Codec.INT.fieldOf("target").forGetter(Job::target),
   Codec.INT.fieldOf("sector").forGetter(Job::sector),
   Codec.intRange(1,4).fieldOf("batch").forGetter(Job::batch),
   Codec.intRange(1,Integer.MAX_VALUE).fieldOf("base").forGetter(Job::base),
   Codec.intRange(1,Integer.MAX_VALUE).fieldOf("fuel").forGetter(Job::fuel),
   Codec.intRange(1,5).fieldOf("tier").forGetter(Job::tier)
  ).apply(i,Job::new));
  public Job {pad=pad.immutable();payload=payload.copy();}
  public boolean matches(UUID r,ServerLevel l){return rocket.equals(r)&&dimension.equals(l.dimension().identifier().toString());}
 }
 private static final Codec<ArisMissionScheduleData> CODEC=Codec.unboundedMap(UUIDUtil.STRING_CODEC,Job.CODEC).xmap(ArisMissionScheduleData::new,d->d.jobs);
 private static final SavedDataType<ArisMissionScheduleData> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_mission_schedule"),ArisMissionScheduleData::new,CODEC);
 private final Map<UUID,Job> jobs=new LinkedHashMap<>();
 public ArisMissionScheduleData(){}
 private ArisMissionScheduleData(Map<UUID,Job> s){jobs.putAll(s);}
 public static ArisMissionScheduleData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
 public Job job(UUID owner){return owner==null?null:jobs.get(owner);}
 public boolean reserve(UUID owner,Job j){if(owner==null||jobs.containsKey(owner)||j.payload().isEmpty())return false;jobs.put(owner,j);setDirty();return true;}
 public boolean clear(UUID owner,Job expected){if(expected==null||jobs.get(owner)!=expected)return false;jobs.remove(owner);setDirty();return true;}
}