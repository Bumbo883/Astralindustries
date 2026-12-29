package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Collectible terrain art; not an alternate source of nitrogen or superconductors. */
public final class TritonDecor {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 public static final DeferredBlock<Block> FROST=BLOCKS.registerSimpleBlock("triton_frost_crust",p->p.strength(.7f).sound(SoundType.SNOW));
 public static final DeferredBlock<Block> ICE=BLOCKS.registerSimpleBlock("triton_frosted_ice",p->p.strength(2.8f,2.8f).friction(.989f).requiresCorrectToolForDrops().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> STRATA=BLOCKS.registerSimpleBlock("triton_glacial_strata",p->p.strength(2.8f,2.8f).friction(.989f).requiresCorrectToolForDrops().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> DARK=BLOCKS.registerSimpleBlock("triton_exposed_rock",p->p.strength(2.8f,2.8f).friction(.989f).requiresCorrectToolForDrops().sound(SoundType.STONE));
 public static final DeferredBlock<LunarDecor.BoulderBlock> BOULDER=BLOCKS.registerBlock("triton_frost_boulder",LunarDecor.BoulderBlock::new,p->p.strength(2.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<RelayArchBlock> RELAY_ARCH=BLOCKS.registerBlock("triton_relay_arch",RelayArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<RelayArchBlock> RELAY_RIB=BLOCKS.registerBlock("triton_relay_rib",RelayArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final class RelayArchBlock extends Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,6);
  private static final double[] HEIGHT={.24,.72,.94,1,1,.94,.72,.24};
  public RelayArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,3));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
  @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){
   int x=s.getValue(FORM);var result=net.minecraft.world.phys.shapes.Shapes.empty();
   for(int i=0;i<4;i++){double h=Math.max(HEIGHT[x]+(HEIGHT[x+1]-HEIGHT[x])*i/4,HEIGHT[x]+(HEIGHT[x+1]-HEIGHT[x])*(i+1)/4);result=net.minecraft.world.phys.shapes.Shapes.or(result,box(i*4,0,0,(i+1)*4,h*16,16));}return result;
  }
 }
 public static final DeferredBlock<RelayCornerBlock> RELAY_CORNER=BLOCKS.registerBlock("triton_relay_corner",RelayCornerBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> RELAY_BENCH=BLOCKS.registerSimpleBlock("triton_relay_console_bench",p->p.strength(2f).sound(SoundType.METAL).noOcclusion());
 public static final DeferredBlock<Block> RELAY_LIGHT=BLOCKS.registerSimpleBlock("triton_relay_ceiling_light",p->p.strength(2f).sound(SoundType.METAL).noOcclusion().lightLevel(s->14));
 public static final class RelayCornerBlock extends Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,3);
  public RelayCornerBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,0));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
 }
 public static final DeferredBlock<LabArchBlock> LAB_ARCH=BLOCKS.registerBlock("triton_lab_arch",LabArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<LabArchBlock> LAB_RIB=BLOCKS.registerBlock("triton_lab_rib",LabArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> LAB_CAPSULE=BLOCKS.registerSimpleBlock("triton_lab_capsule",p->p.strength(2f).sound(SoundType.GLASS).noOcclusion());
 public static final DeferredBlock<Block> LAB_BENCH=BLOCKS.registerSimpleBlock("triton_lab_cold_bench",p->p.strength(2f).sound(SoundType.METAL).noOcclusion());
 public static final class LabArchBlock extends Block {
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,32);
  private static final double[] HEIGHT={.2,.95,1.63,2.06,2.32,2.46,2.46,2.32,2.06,1.63,.95,.2};
  public LabArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,5));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
  static boolean occupied(int x,int layer){return Math.max(HEIGHT[x],HEIGHT[x+1])>layer;}
  @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){
   int x=s.getValue(FORM)%11,layer=s.getValue(FORM)/11;var result=net.minecraft.world.phys.shapes.Shapes.empty();
   for(int i=0;i<4;i++){double h=Math.min(1,Math.max(0,Math.max(HEIGHT[x]+(HEIGHT[x+1]-HEIGHT[x])*i/4,HEIGHT[x]+(HEIGHT[x+1]-HEIGHT[x])*(i+1)/4)-layer));if(h>0)result=net.minecraft.world.phys.shapes.Shapes.or(result,box(i*4,0,0,(i+1)*4,h*16,16));}return result;
  }
 }
 public static final DeferredBlock<LabDisplayBlock> LAB_DISPLAY=BLOCKS.registerBlock("triton_lab_display",LabDisplayBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final class LabDisplayBlock extends Block {
   public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,2);
   public LabDisplayBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,1));}
   @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
 }
 public static final DeferredBlock<LabArchBlock> VAULT_PORTAL=BLOCKS.registerBlock("triton_vault_portal",LabArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<LabArchBlock> VAULT_RIB=BLOCKS.registerBlock("triton_vault_rib",LabArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<LabDisplayBlock> VAULT_DUCT=BLOCKS.registerBlock("triton_vault_duct",LabDisplayBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> VAULT_BADGE=BLOCKS.registerSimpleBlock("triton_vault_badge",p->p.strength(1.5f).sound(SoundType.METAL).noOcclusion().noCollision());
 public static boolean ground(BlockState s){return s.is(FROST.get())||s.is(ICE.get())||s.is(STRATA.get())||s.is(DARK.get());}
 public static List<DeferredBlock<? extends Block>> collectible(){return List.of(FROST,ICE,STRATA,DARK,BOULDER,RELAY_ARCH,RELAY_RIB,RELAY_CORNER,RELAY_BENCH,RELAY_LIGHT,LAB_ARCH,LAB_RIB,LAB_CAPSULE,LAB_BENCH,LAB_DISPLAY,VAULT_PORTAL,VAULT_RIB,VAULT_DUCT,VAULT_BADGE);}
 public static void register(IEventBus bus){BLOCKS.register(bus);for(var b:collectible())AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);bus.addListener(TritonDecor::creative);}
 private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get());}
 private TritonDecor(){}
}