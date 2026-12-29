package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.datafixers.util.Either;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
/** Authoritative logical unit identity; exactly one current physical UUID. Unloaded is never dead. */
public final class ArisRegistry extends SavedData {
 public record Extension(ItemStack mission,ItemStack industrial,ItemStack energy,ItemStack resource){
  static final com.mojang.serialization.MapCodec<Extension> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("missionModule",ItemStack.EMPTY).forGetter(Extension::mission),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("industrialModule",ItemStack.EMPTY).forGetter(Extension::industrial),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("energyModule",ItemStack.EMPTY).forGetter(Extension::energy),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("resourceModule",ItemStack.EMPTY).forGetter(Extension::resource)
  ).apply(i,Extension::new));
  static Extension empty(){return new Extension(ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);}
 }
 public record Unit(UUID logical,UUID physical,boolean dead,boolean known,int battery,float health,boolean standby,String dimension,BlockPos lastPos,Optional<BlockPos> home,long readyAt,ItemStack fuelModule,ItemStack flightModule,int tier,ItemStack agricultureModule,Extension extension) { public ItemStack missionModule(){return extension.mission();}public ItemStack industrialModule(){return extension.industrial();}public ItemStack energyModule(){return extension.energy();}public ItemStack resourceModule(){return extension.resource();}
  private static final Codec<Unit> CODEC=RecordCodecBuilder.create(i->i.group(
   UUIDUtil.STRING_CODEC.fieldOf("logical").forGetter(Unit::logical),
   UUIDUtil.STRING_CODEC.fieldOf("physical").forGetter(Unit::physical),
   Codec.BOOL.fieldOf("dead").forGetter(Unit::dead),
   Codec.BOOL.fieldOf("known").forGetter(Unit::known),
   Codec.INT.fieldOf("battery").forGetter(Unit::battery),
   Codec.FLOAT.fieldOf("health").forGetter(Unit::health),
   Codec.BOOL.fieldOf("standby").forGetter(Unit::standby),
   Codec.STRING.fieldOf("dimension").forGetter(Unit::dimension),
   BlockPos.CODEC.fieldOf("lastPos").forGetter(Unit::lastPos),
   BlockPos.CODEC.optionalFieldOf("home").forGetter(Unit::home),
   Codec.LONG.fieldOf("readyAt").forGetter(Unit::readyAt),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("fuelModule",ItemStack.EMPTY).forGetter(Unit::fuelModule),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("flightModule",ItemStack.EMPTY).forGetter(Unit::flightModule),
   Codec.intRange(1,5).optionalFieldOf("tier",1).forGetter(Unit::tier),
   ItemStack.OPTIONAL_CODEC.optionalFieldOf("agricultureModule",ItemStack.EMPTY).forGetter(Unit::agricultureModule), Extension.CODEC.forGetter(Unit::extension)
  ).apply(i,Unit::new));
  static Unit legacy(UUID id){return new Unit(id,id,false,false,ArisEntity.BATTERY_CAPACITY,20,true,"",BlockPos.ZERO,Optional.empty(),0,ItemStack.EMPTY,ItemStack.EMPTY,1,ItemStack.EMPTY,Extension.empty());}
  Unit snapshot(ArisEntity ar,boolean died){return new Unit(logical,physical,died,true,ar.battery(),died?0:ar.getHealth(),ar.standby(),ar.level().dimension().identifier().toString(),ar.blockPosition(),home,readyAt,fuelModule,flightModule,tier,agricultureModule,extension);}
  Unit home(Optional<BlockPos> next){return new Unit(logical,physical,dead,known,battery,health,standby,dimension,lastPos,next,readyAt,fuelModule,flightModule,tier,agricultureModule,extension);}
  Unit modules(ItemStack fuel,ItemStack flight,ItemStack agriculture,ItemStack mission,ItemStack industrial,ItemStack energy,ItemStack resource){return new Unit(logical,physical,dead,known,battery,health,standby,dimension,lastPos,home,readyAt,fuel.copy(),flight.copy(),tier,agriculture.copy(),new Extension(mission.copy(),industrial.copy(),energy.copy(),resource.copy()));}
  Unit upgraded(){return new Unit(logical,physical,dead,known,battery,health,standby,dimension,lastPos,home,readyAt,fuelModule,flightModule,tier+1,agricultureModule,extension);}
  public int capacity(){return ArisEntity.capacityFor(tier);}
  Unit replacement(ArisEntity ar,long availableAt){return new Unit(logical,ar.getUUID(),false,true,ar.battery(),ar.getHealth(),ar.standby(),ar.level().dimension().identifier().toString(),ar.blockPosition(),home,availableAt,fuelModule,flightModule,tier,agricultureModule,extension);}
 }
 private static final Codec<Map<UUID,Unit>> MODERN=Codec.unboundedMap(UUIDUtil.STRING_CODEC,Unit.CODEC);
 private static final Codec<Map<UUID,UUID>> LEGACY=Codec.unboundedMap(UUIDUtil.STRING_CODEC,UUIDUtil.STRING_CODEC);
 private static final Codec<ArisRegistry> CODEC=Codec.either(MODERN,LEGACY).xmap(e->e.map(ArisRegistry::new,m->{var r=new ArisRegistry();m.forEach((owner,id)->r.units.put(owner,Unit.legacy(id)));return r;}),r->Either.left(r.units));
 private static final SavedDataType<ArisRegistry> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_registry"),ArisRegistry::new,CODEC);
 private final Map<UUID,Unit> units=new LinkedHashMap<>();
 private final Map<UUID,ModuleInventory> moduleInventories=new HashMap<>();
 public ArisRegistry(){}
 private ArisRegistry(Map<UUID,Unit> m){units.putAll(m);}
 public static ArisRegistry get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
 public Unit record(UUID owner){return units.get(owner);}
 public UUID unit(UUID owner){var u=record(owner);return u==null?null:u.physical();}
 public boolean current(UUID owner,UUID physical){var u=record(owner);return u!=null&&!u.dead()&&u.physical().equals(physical);}
 public boolean claim(UUID owner,UUID unit){if(units.containsKey(owner)||units.values().stream().anyMatch(u->u.physical().equals(unit)||u.logical().equals(unit)))return false;units.put(owner,Unit.legacy(unit));setDirty();return true;}
 public void rollback(UUID owner,UUID unit){var u=record(owner);if(u!=null&&u.physical().equals(unit)){units.remove(owner);moduleInventories.remove(owner);setDirty();}}
 public void snapshot(ArisEntity ar,boolean died){var owner=ar.owner();if(owner==null||!current(owner,ar.getUUID()))return;var old=record(owner);var next=old.snapshot(ar,died);if(!old.equals(next)){units.put(owner,next);setDirty();}}
 boolean upgrade(UUID owner,ArisEntity ar){var u=record(owner);if(u==null||u.dead()||u.tier()>=5||!u.physical().equals(ar.getUUID())||!ar.isAlive()||!ar.standby()||!owner.equals(ar.owner()))return false;snapshot(ar,false);u=record(owner);units.put(owner,u.upgraded());ar.setTier(u.tier()+1);setDirty();return true;}
 public boolean setHome(UUID owner,BlockPos pos){var old=record(owner);if(old==null)return false;var next=old.home(Optional.of(pos.immutable()));if(!old.equals(next)){units.put(owner,next);setDirty();}return true;}
 public void clearHome(UUID owner,BlockPos pos){var old=record(owner);if(old!=null&&old.home().filter(pos::equals).isPresent()){units.put(owner,old.home(Optional.empty()));setDirty();}}
 boolean replace(UUID owner,Unit expected,ArisEntity robot,long ready){if(!Objects.equals(record(owner),expected)||units.values().stream().anyMatch(u->u.physical().equals(robot.getUUID())||u.logical().equals(robot.getUUID())))return false;units.put(owner,expected.replacement(robot,ready));setDirty();return true;}
 void revertReplacement(UUID owner,UUID physical,Unit old){var u=record(owner);if(u!=null&&u.physical().equals(physical)){units.put(owner,old);setDirty();}}
 /** Shared owner-bound live container. A station never owns or drops the installed modules. */
 public SimpleContainer modules(UUID owner){if(record(owner)==null)throw new IllegalArgumentException("No registered ARIS");return moduleInventories.computeIfAbsent(owner,ModuleInventory::new);}
 private final class ModuleInventory extends SimpleContainer {
  private final UUID owner;private boolean initialized;
  ModuleInventory(UUID owner){super(7);this.owner=owner;var u=record(owner);super.setItem(0,u.fuelModule().copy());super.setItem(1,u.flightModule().copy());super.setItem(2,u.agricultureModule().copy());super.setItem(3,u.missionModule().copy());super.setItem(4,u.industrialModule().copy());super.setItem(5,u.energyModule().copy());super.setItem(6,u.resourceModule().copy());initialized=true;}
  @Override public void setChanged(){super.setChanged();if(!initialized)return;var old=record(owner);if(old!=null){units.put(owner,old.modules(getItem(0),getItem(1),getItem(2),getItem(3),getItem(4),getItem(5),getItem(6)));setDirty();}}
 }
}
