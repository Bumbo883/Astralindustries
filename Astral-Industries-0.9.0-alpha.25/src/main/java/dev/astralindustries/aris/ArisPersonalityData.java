package dev.astralindustries.aris;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.OrbitalLogistics;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.*;

/** Cosmetic owner preference separate from unit and module state. Never changes task mechanics. */
public final class ArisPersonalityData extends SavedData {
 public enum Event {COMPANION,STANDBY,LOW,RECHARGED,MISSION,ASSEMBLED,UPGRADED}
 public record Preferences(int humor,int frequency,int channel,long last){
  static final Codec<Preferences> CODEC=RecordCodecBuilder.create(i->i.group(
   Codec.intRange(0,100).optionalFieldOf("humor",50).forGetter(Preferences::humor),
   Codec.intRange(0,3).optionalFieldOf("frequency",2).forGetter(Preferences::frequency),
   Codec.intRange(0,1).optionalFieldOf("channel",0).forGetter(Preferences::channel),
   Codec.LONG.optionalFieldOf("last",-1L).forGetter(Preferences::last)
  ).apply(i,Preferences::new));
  static final Preferences DEFAULT=new Preferences(50,2,0,-1);
  long cooldown(){return frequency==1?2400:frequency==2?1200:600;}
  boolean eligible(long now,Event event){return frequency>0&&(event!=Event.LOW||channel==1)&&(last<0||now-last>=cooldown());}
  Preferences withLast(long now){return new Preferences(humor,frequency,channel,now);}
 }
 private static final Codec<ArisPersonalityData> CODEC=Codec.unboundedMap(UUIDUtil.STRING_CODEC,Preferences.CODEC).xmap(ArisPersonalityData::new,d->d.profiles);
 private static final SavedDataType<ArisPersonalityData> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_personality"),ArisPersonalityData::new,CODEC);
 private final Map<UUID,Preferences> profiles=new LinkedHashMap<>();
 public ArisPersonalityData(){}
 private ArisPersonalityData(Map<UUID,Preferences> data){profiles.putAll(data);}
 public static ArisPersonalityData get(ServerLevel level){return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
 public Preferences preferences(UUID owner){return profiles.getOrDefault(owner,Preferences.DEFAULT);}
 public boolean cycle(ServerPlayer player,int choice){
  if(ArisRegistry.get(player.level()).record(player.getUUID())==null)return false;var id=player.getUUID();var p=preferences(id);
  var next=switch(choice){case 0->new Preferences((p.humor()+25)%125,p.frequency(),p.channel(),p.last());case 1->new Preferences(p.humor(),(p.frequency()+1)%4,p.channel(),p.last());case 2->new Preferences(p.humor(),p.frequency(),1-p.channel(),p.last());default->null;};
  if(next==null)return false;profiles.put(id,next);setDirty();return true;
 }
 public static void emit(Player player,Event event){
  if(!(player instanceof ServerPlayer p)||!p.isAlive()||ArisRegistry.get(p.level()).record(p.getUUID())==null)return;
  var data=get(p.level());var id=p.getUUID();var pref=data.preferences(id);long now=OrbitalLogistics.clock(p.level());if(!pref.eligible(now,event))return;
  boolean humor=p.getRandom().nextInt(100)<pref.humor();
  var msg=Component.translatable("message.astral_industries.aris_dialogue."+event.name().toLowerCase(Locale.ROOT)+(humor?".wry":".direct"));
  data.profiles.put(id,pref.withLast(now));data.setDirty();
  if(pref.channel()==0)p.sendOverlayMessage(msg);else p.sendSystemMessage(msg);
 }
}