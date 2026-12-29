package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.fauna.PlanetFauna;
import dev.astralindustries.fauna.PlanetSpecies;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredBlock;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class VaultSecurity {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 private static Block.Properties secure(Block.Properties p){return p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable();}
 public static final DeferredBlock<Block> ALLOY=BLOCKS.registerSimpleBlock("vault_reinforced_alloy",VaultSecurity::secure);
 public static final DeferredBlock<Block> PANEL=BLOCKS.registerSimpleBlock("vault_reinforced_panel",VaultSecurity::secure);
 public static final DeferredBlock<Block> GLASS=BLOCKS.registerSimpleBlock("vault_reinforced_glass",p->secure(p).noOcclusion());
 // Full-block collision. The visual grille cannot be used as a gap for a pearl or a pickaxe.
 public static final DeferredBlock<Block> GRATE=BLOCKS.registerSimpleBlock("vault_reinforced_grate",p->secure(p).noOcclusion());
 static final BooleanProperty ACTIVE=BooleanProperty.create("active"); static final BooleanProperty OPEN=BooleanProperty.create("open");
 public static final DeferredBlock<Console> CONTROL=BLOCKS.registerBlock("vault_control",p->new Console(p,0),p->secure(p).noOcclusion().lightLevel(s->s.getValue(ACTIVE)?10:3));
 public static final DeferredBlock<Console> COOLING=BLOCKS.registerBlock("vault_cooling",p->new Console(p,1),p->secure(p).noOcclusion().lightLevel(s->s.getValue(ACTIVE)?10:3));
 public static final DeferredBlock<Console> ACCESS=BLOCKS.registerBlock("vault_access",p->new Console(p,2),p->secure(p).noOcclusion().lightLevel(s->s.getValue(ACTIVE)?10:3));
 public static final DeferredBlock<Block> COOLANT_TANK=BLOCKS.registerSimpleBlock("vault_coolant_tank",p->p.strength(3).noOcclusion().noLootTable().lightLevel(s->9));
 public static final DeferredBlock<Block> CORE=BLOCKS.registerSimpleBlock("vault_crystal_core",p->secure(p).noOcclusion().lightLevel(s->12));
 public static final DeferredBlock<Block> SEALED_CABINET=BLOCKS.registerSimpleBlock("vault_sealed_cabinet",p->secure(p).noOcclusion());
 public static final DeferredBlock<Block> FROST=BLOCKS.registerSimpleBlock("vault_frost",p->p.strength(0.5f).noCollision().noOcclusion().noLootTable());
 public static void register(IEventBus bus){
   BLOCKS.register(bus);
   for(var b:creativeBlocks()) AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);
   bus.addListener(VaultSecurity::creative);
 }
 public static List<DeferredBlock<Block>> creativeBlocks(){return List.of(ALLOY,PANEL,GLASS,GRATE);}
 private static void creative(BuildCreativeModeTabContentsEvent event){if(event.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:creativeBlocks())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))event.accept(b.get());}
 static BlockPos control(BlockPos gate){return gate.offset(-9,0,8);}
 static BlockPos cooling(BlockPos gate){return gate.offset(5,0,8);}
 static BlockPos guard(BlockPos gate){return gate.offset(-2,0,4);}
 static boolean active(Level l,BlockPos p,Block b){var s=l.getBlockState(p);return s.is(b)&&s.getValue(ACTIVE);}
 static boolean restored(Level l,BlockPos gate){return active(l,control(gate),CONTROL.get())&&active(l,cooling(gate),COOLING.get());}
 static boolean restore(Level l, BlockPos p, ItemStack held,boolean creative){
   var s=l.getBlockState(p);
   if(s.hasProperty(ACTIVE)&&!s.getValue(ACTIVE)){
      int cost=s.is(CONTROL.get())?1:s.is(COOLING.get())?2:0;
      if(cost==0||held.getCount()<cost||!(s.is(CONTROL.get())?held.is(AstralContent.BASIC_CIRCUIT.get()):held.is(TritonResources.FROZEN_NITROGEN.get())))return false;
      if(!creative)held.shrink(cost);
      l.setBlockAndUpdate(p,s.setValue(ACTIVE,true));return true;
   }return false;
 }
 static boolean opened(Level l,BlockPos gate){var s=l.getBlockState(gate);return s.is(ACCESS.get())&&s.getValue(OPEN);}
 static boolean shellIntact(Level l,BlockPos o){
   for(int x=-8;x<=8;x++)for(int z=-14;z<=-6;z++)for(int y=0;y<=6;y++){
     if(x!=-8&&x!=8&&z!=-14&&z!=-6&&y!=0&&y!=6)continue;
     var q=o.offset(x,y,z);if(!l.hasChunkAt(q))return false;
     var s=l.getBlockState(q);
     if(z==-6&&Math.abs(x)<=1&&y>=1&&y<=3){if(!s.is(GRATE.get()))return false;}
     else if(!s.is(ALLOY.get())&&!s.is(PANEL.get())&&!s.is(GLASS.get()))return false;
   }return true;
 }
 static boolean open(Level l,BlockPos gate){
   if(opened(l,gate))return true;
   if(!restored(l,gate)||!active(l,gate,ACCESS.get()))return false;
   var o=gate.offset(-2,-1,5);
   if(!shellIntact(l,o))return false;
   for(var q:TritonVaultStructure.chests(o))if(!l.getBlockState(q).is(SEALED_CABINET.get()))return false;
   // Unlock exactly once. No generated reward exists in a partially generated or bypassed shell.
   l.setBlockAndUpdate(gate,l.getBlockState(gate).setValue(OPEN,true));
   for(var q:TritonVaultStructure.chests(o)){
      l.setBlockAndUpdate(q,Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,net.minecraft.core.Direction.SOUTH));
      if(l.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest){
         chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,net.minecraft.resources.Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,q.getX()<o.getX()?"chests/triton_cryogenic_vault_components":"chests/triton_cryogenic_vault_materials")),net.minecraft.util.RandomSource.create(q.asLong()).nextLong());
         chest.setChanged();
      }
   }
   for(int x=-3;x<=-1;x++)for(int y=0;y<3;y++){
      BlockPos p=gate.offset(x,y,-1);
      if(l.getBlockState(p).is(GRATE.get()))l.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
   }return true;
 }
 static String guardTag(BlockPos p){return "astral_vault:"+p.getX()+":"+p.getY()+":"+p.getZ();}
 static boolean ensureGuard(ServerLevel l,BlockPos gate){
   if(l.getDifficulty()==Difficulty.PEACEFUL){l.setBlockAndUpdate(gate,l.getBlockState(gate).setValue(ACTIVE,true));return true;}
   var tag=guardTag(gate);
   var home=guard(gate);
   if(!l.hasChunkAt(home))return false;
   if(!l.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(32),e->e.entityTags().contains(tag)&&e.isAlive()).isEmpty())return true;
   var mob=PlanetFauna.type(PlanetSpecies.VAULT_CUSTODIAN).create(l,EntitySpawnReason.EVENT);
   if(mob==null)return false;
   mob.snapTo(home.getX()+0.5,home.getY(),home.getZ()+0.5,0,0);
   mob.setPersistenceRequired();mob.setHomeTo(home,8);mob.addTag(tag);
   return l.addFreshEntity(mob);
 }
 @SubscribeEvent public static void guardDied(LivingDeathEvent event){
   if(!(event.getEntity() instanceof PlanetFaunaEntity mob)||!(mob.level() instanceof ServerLevel l))return;
   for(String tag:mob.entityTags()){
      if(!tag.startsWith("astral_vault:"))continue;
      try{String[] v=tag.split(":");var gate=new BlockPos(Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]));
        if(l.hasChunkAt(gate)&&l.getBlockState(gate).is(ACCESS.get())){l.setBlockAndUpdate(gate,l.getBlockState(gate).setValue(ACTIVE,true));open(l,gate);}
      }catch(RuntimeException ignored){}
   }
 }
 public static final class Console extends Block {
    private final int kind;
    Console(Properties p,int kind){super(p);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(ACTIVE,false).setValue(OPEN,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ACTIVE,OPEN);}
    private InteractionResult interact(Level l,BlockPos p,Player player,ItemStack held){
       if(!(l instanceof ServerLevel server))return InteractionResult.SUCCESS;
       if(kind<2){
         boolean ok=active(l,p,this)||restore(l,p,held,player.isCreative());
         player.sendSystemMessage(Component.translatable(ok?"message.astral_industries.vault_restored":kind==0?"message.astral_industries.vault_control_need":"message.astral_industries.vault_cooling_need"));
       }else if(!restored(l,p))player.sendSystemMessage(Component.translatable("message.astral_industries.vault_systems_required"));
       else if(open(l,p)){TritonJourney.complete(player,TritonJourney.SYSTEMS);TritonJourney.complete(player,TritonJourney.VAULT);player.sendSystemMessage(Component.translatable("message.astral_industries.vault_open"));}
       else if(active(l,p,ACCESS.get()))player.sendSystemMessage(Component.translatable("message.astral_industries.vault_integrity_required"));
       else if(ensureGuard(server,p)){
          TritonJourney.complete(player,TritonJourney.SYSTEMS);
          if(open(l,p)){TritonJourney.complete(player,TritonJourney.VAULT);player.sendSystemMessage(Component.translatable("message.astral_industries.vault_open"));}
          else player.sendSystemMessage(Component.translatable("message.astral_industries.vault_guard"));
       }
       return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult h){return interact(l,p,player,ItemStack.EMPTY);}
    @Override protected InteractionResult useItemOn(ItemStack item,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult h){return interact(l,p,player,item);}
 }
}
