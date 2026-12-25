
package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.fauna.PlanetFauna;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import dev.astralindustries.fauna.PlanetSpecies;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ProximaVault {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 private static Block.Properties secure(Block.Properties p){return p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable();}
 public static final DeferredBlock<Block> SHELL=BLOCKS.registerSimpleBlock("proxima_vault_shell",ProximaVault::secure);
 public static final DeferredBlock<Block> RIB=BLOCKS.registerSimpleBlock("proxima_vault_rib",ProximaVault::secure);
 public static final DeferredBlock<Block> FLOOR=BLOCKS.registerSimpleBlock("proxima_vault_floor",ProximaVault::secure);
 public static final DeferredBlock<Block> GLASS=BLOCKS.registerSimpleBlock("proxima_vault_glass",p->secure(p).noOcclusion());
 public static final DeferredBlock<Block> GATE=BLOCKS.registerSimpleBlock("proxima_vault_gate",p->secure(p).noOcclusion());
 public static final DeferredBlock<Guide> GUIDE=BLOCKS.registerBlock("proxima_vault_guide",Guide::new,p->secure(p).lightLevel(s->11));
 public static final DeferredBlock<Block> CORE=BLOCKS.registerSimpleBlock("proxima_vault_energy_core",p->secure(p).noOcclusion().lightLevel(s->15));
 public static final DeferredBlock<Block> PYLON=BLOCKS.registerSimpleBlock("proxima_vault_pylon",p->secure(p).noOcclusion().lightLevel(s->12));
 public static final DeferredBlock<Block> CABINET=BLOCKS.registerSimpleBlock("proxima_vault_cabinet",p->secure(p).noOcclusion());
 public static final DeferredBlock<OutpostProfileBlock> PORTAL=BLOCKS.registerBlock("proxima_vault_portal",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.PORTAL),p->secure(p).noOcclusion().lightLevel(s->12));
 public static final DeferredBlock<OutpostProfileBlock> ARENA_FRAME=BLOCKS.registerBlock("proxima_vault_arena_frame",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.PORTAL),p->secure(p).noOcclusion().lightLevel(s->11));
 public static final DeferredBlock<OutpostProfileBlock> CONTAINMENT_FRAME=BLOCKS.registerBlock("proxima_vault_containment_frame",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.PORTAL),p->secure(p).noOcclusion().lightLevel(s->12));
 public static final BooleanProperty ACTIVE=BooleanProperty.create("active"),OPEN=BooleanProperty.create("open");
 public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
 public static final DeferredBlock<Console> STABILIZER=BLOCKS.registerBlock("proxima_vault_stabilizer",p->new Console(p,0),p->secure(p).noOcclusion().lightLevel(s->s.getValue(ACTIVE)?12:5));
 public static final DeferredBlock<Console> TUNER=BLOCKS.registerBlock("proxima_vault_tuner",p->new Console(p,1),p->secure(p).noOcclusion().lightLevel(s->s.getValue(ACTIVE)?12:5));
 public static final DeferredBlock<Console> ACCESS=BLOCKS.registerBlock("proxima_vault_access",p->new Console(p,2),p->secure(p).noOcclusion().lightLevel(s->s.getValue(OPEN)?12:7));
 public static void register(IEventBus bus){BLOCKS.register(bus);}
 public static BlockPos local(BlockPos gate,Direction front,int x,int y,int z){return gate.relative(front.getClockWise(),x).relative(front.getOpposite(),z).above(y);}
 public static Direction front(Level l,BlockPos gate){return l.getBlockState(gate).getValue(FACING);}
 public static BlockPos[] cabinets(BlockPos a,Direction f){return new BlockPos[]{local(a,f,-4,0,8),local(a,f,4,0,8)};}
 public static boolean active(Level l,BlockPos p,Block b){var s=l.getBlockState(p);return s.is(b)&&s.getValue(ACTIVE);}
 public static boolean restored(Level l,BlockPos p){var f=front(l,p);return active(l,local(p,f,-7,0,-5),STABILIZER.get())&&active(l,local(p,f,7,0,-5),TUNER.get());}
 public static boolean restore(Level l,BlockPos p,ItemStack held,boolean creative){var s=l.getBlockState(p);if(!s.hasProperty(ACTIVE)||s.getValue(ACTIVE))return false;
   boolean right=s.is(STABILIZER.get())&&held.is(ProximaResources.XENOALLOY_INGOT.get())||s.is(TUNER.get())&&held.is(ProximaResources.RESONANT_SHARD.get());if(!right||held.isEmpty())return false;if(!creative)held.shrink(1);l.setBlockAndUpdate(p,s.setValue(ACTIVE,true));return true;}
 public static boolean shellIntact(Level l,BlockPos gate){var f=front(l,gate);for(int x=-9;x<=9;x++)for(int z=2;z<=10;z++)for(int y=-1;y<=11;y++){
   if(x!=-9&&x!=9&&z!=2&&z!=10&&y!=-1&&y!=11)continue;var q=local(gate,f,x,y,z);if(!l.hasChunkAt(q))return false;var state=l.getBlockState(q);
   if(z==2&&Math.abs(x)<=1&&y>=0&&y<=3){if(!state.is(GATE.get()))return false;}
   else if(!state.is(SHELL.get())&&!state.is(RIB.get())&&!state.is(GLASS.get())&&!state.is(FLOOR.get())&&!state.is(GUIDE.get()))return false;
 }return true;}
 public static BlockPos guardHome(BlockPos a,Direction f){return local(a,f,0,0,-6);}
 public static String guardTag(BlockPos p){return "astral_proxima_vault:"+p.getX()+":"+p.getY()+":"+p.getZ();}
 public static boolean opened(Level l,BlockPos gate){var s=l.getBlockState(gate);return s.is(ACCESS.get())&&s.getValue(OPEN);}
 public static boolean open(ServerLevel l,BlockPos gate){if(opened(l,gate))return true;if(!restored(l,gate)||!active(l,gate,ACCESS.get())||!shellIntact(l,gate))return false;var f=front(l,gate);
    for(var q:cabinets(gate,f))if(!l.getBlockState(q).is(CABINET.get()))return false;
    l.setBlockAndUpdate(gate,l.getBlockState(gate).setValue(OPEN,true));int i=0;
    for(var q:cabinets(gate,f)){l.setBlockAndUpdate(q,Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,f));
      if(l.getBlockEntity(q) instanceof ChestBlockEntity chest){chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,i++==0?"chests/proxima_vault_components":"chests/proxima_vault_materials")),q.asLong()^l.getSeed());chest.setChanged();}}
    for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++){var q=local(gate,f,x,y,2);if(l.getBlockState(q).is(GATE.get()))l.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());}return true;}
 public static boolean ensureGuard(ServerLevel l,BlockPos gate){if(!restored(l,gate)||opened(l,gate)||active(l,gate,ACCESS.get()))return false;
   if(l.getDifficulty()==Difficulty.PEACEFUL){l.setBlockAndUpdate(gate,l.getBlockState(gate).setValue(ACTIVE,true));return true;}
   var home=guardHome(gate,front(l,gate));var tag=guardTag(gate);if(!l.hasChunkAt(home))return false;
   if(!l.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(32),e->e.species()==PlanetSpecies.VOID_GUARDIAN&&e.entityTags().contains(tag)&&e.isAlive()).isEmpty())return true;
   var mob=PlanetFauna.type(PlanetSpecies.VOID_GUARDIAN).create(l,EntitySpawnReason.EVENT);if(mob==null)return false;mob.snapTo(home.getX()+.5,home.getY(),home.getZ()+.5,0,0);mob.setHealth(mob.getMaxHealth());mob.setPersistenceRequired();mob.setHomeTo(home,12);mob.addTag(tag);return l.addFreshEntity(mob);}
 @SubscribeEvent public static void guardDied(LivingDeathEvent e){if(!(e.getEntity() instanceof PlanetFaunaEntity mob)||mob.species()!=PlanetSpecies.VOID_GUARDIAN||!(mob.level() instanceof ServerLevel l))return;for(String tag:mob.entityTags()){if(!tag.startsWith("astral_proxima_vault:"))continue;try{String[] v=tag.split(":");var p=new BlockPos(Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]));if(l.hasChunkAt(p)&&l.getBlockState(p).is(ACCESS.get())&&restored(l,p)){l.setBlockAndUpdate(p,l.getBlockState(p).setValue(ACTIVE,true));if(open(l,p)&&e.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer pilot)ProximaNarrative.completed(pilot,p);}}catch(RuntimeException ignored){}}}
 public static final class Guide extends Block {Guide(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}}
 public static final class Console extends Block {
  private final int kind;Console(Properties p,int kind){super(p);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(ACTIVE,false).setValue(OPEN,false).setValue(FACING,Direction.NORTH));}
  @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ACTIVE,OPEN,FACING);}
  @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
  @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
  @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
  private InteractionResult interact(Level l,BlockPos p,Player player,ItemStack held){if(!(l instanceof ServerLevel server))return InteractionResult.SUCCESS;if(player instanceof net.minecraft.server.level.ServerPlayer pilot&&!ProximaNarrative.authorize(pilot,p))return InteractionResult.SUCCESS;String key;
    if(kind<2){boolean ok=active(l,p,this)||restore(l,p,held,player.isCreative());key=ok?"restored":kind==0?"need_xenoalloy":"need_resonant";}
    else if(!restored(l,p))key="need_systems";
    else if(open(server,p))key="open";
    else if(active(l,p,ACCESS.get()))key="seal";
    else if(ensureGuard(server,p)){key=open(server,p)?"open":"guardian";}
    else key="seal";
    if(kind==2&&opened(server,p)&&player instanceof net.minecraft.server.level.ServerPlayer pilot)ProximaNarrative.completed(pilot,p);player.sendSystemMessage(Component.translatable("message.astral_industries.proxima_vault_"+key));return InteractionResult.SUCCESS;}
  @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult h){return interact(l,p,player,ItemStack.EMPTY);}
  @Override protected InteractionResult useItemOn(ItemStack item,BlockState s,Level l,BlockPos p,Player player,InteractionHand h,BlockHitResult hit){return interact(l,p,player,item);}
 }
}

