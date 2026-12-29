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
public final class TitanDecor {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 public static final DeferredBlock<Block> DUNE=BLOCKS.registerSimpleBlock("titan_amber_dune",p->p.strength(.7f).sound(SoundType.SAND));
 public static final DeferredBlock<Block> SEDIMENT=BLOCKS.registerSimpleBlock("titan_compacted_sediment",p->p.strength(1.4f).sound(SoundType.STONE).requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> STRATA=BLOCKS.registerSimpleBlock("titan_layered_regolith",p->p.strength(1.7f).sound(SoundType.STONE).requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> CRUST=BLOCKS.registerSimpleBlock("titan_hydrocarbon_crust",p->p.strength(1.7f).sound(SoundType.STONE).requiresCorrectToolForDrops());
 public static final DeferredBlock<LunarDecor.BoulderBlock> BOULDER=BLOCKS.registerBlock("titan_dark_boulder",LunarDecor.BoulderBlock::new,p->p.strength(1.8f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());

 public static final DeferredBlock<VentRockBlock> SCARP=BLOCKS.registerBlock("titan_fissure_breccia",VentRockBlock::new,p->p.strength(2f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<SurveyArchBlock> SURVEY_ARCH=BLOCKS.registerBlock("titan_survey_arch",SurveyArchBlock::new,p->p.strength(2f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<SurveyArchBlock> SURVEY_RIB=BLOCKS.registerBlock("titan_survey_rib",SurveyArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<SurveyArchBlock> SURVEY_END=BLOCKS.registerBlock("titan_survey_end",SurveyArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> SURVEY_PANEL=BLOCKS.registerSimpleBlock("titan_survey_panel",p->p.strength(2f).sound(SoundType.STONE).requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> SURVEY_FRAME=BLOCKS.registerSimpleBlock("titan_survey_frame",p->p.strength(2f).sound(SoundType.METAL).requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> SURVEY_BENCH=BLOCKS.registerSimpleBlock("titan_survey_bench",p->p.strength(1.5f).sound(SoundType.METAL).noOcclusion());
 public static final DeferredBlock<Block> SURVEY_BEACON=BLOCKS.registerSimpleBlock("titan_survey_beacon",p->p.strength(1.5f).sound(SoundType.METAL).noOcclusion().lightLevel(s->13));
 public static final DeferredBlock<Block> SURVEY_MARKER=BLOCKS.registerSimpleBlock("titan_survey_marker",p->p.strength(1.5f).sound(SoundType.METAL).noOcclusion());
 public static final DeferredBlock<Block> SURVEY_CASE=BLOCKS.registerSimpleBlock("titan_survey_case",p->p.strength(1.5f).sound(SoundType.METAL).noOcclusion());
 public static final class SurveyArchBlock extends Block{
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,4);
  public SurveyArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,2));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
  @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FORM,Math.floorMod(c.getClickedPos().getX(),5));}
 } public static final DeferredBlock<DepotArchBlock> DEPOT_ARCH=BLOCKS.registerBlock("titan_depot_arch",DepotArchBlock::new,p->p.strength(2f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<DepotArchBlock> DEPOT_RIB=BLOCKS.registerBlock("titan_depot_rib",DepotArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<DepotArchBlock> DEPOT_END=BLOCKS.registerBlock("titan_depot_end",DepotArchBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<DepotTankBlock> DEPOT_TANK=BLOCKS.registerBlock("titan_depot_tank",DepotTankBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<DepotTankBlock> DEPOT_VAT=BLOCKS.registerBlock("titan_depot_vat",DepotTankBlock::new,p->p.strength(2f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<SurveyArchBlock> DEPOT_PORTAL=BLOCKS.registerBlock("titan_depot_portal",SurveyArchBlock::new,p->p.strength(2f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
 public static final DeferredBlock<Block> DEPOT_LIGHT=BLOCKS.registerSimpleBlock("titan_depot_light",p->p.strength(1.2f).sound(SoundType.METAL).noOcclusion().lightLevel(s->14));
 public static final DeferredBlock<Block> DEPOT_DUCT=BLOCKS.registerSimpleBlock("titan_depot_duct",p->p.strength(2f).sound(SoundType.METAL).noOcclusion());
 public static final class DepotArchBlock extends Block{
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,10);
  public DepotArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,5));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
 }
 public static final class DepotTankBlock extends Block{
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,3);
  public DepotTankBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,1));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
 } public static final class VentRockBlock extends Block{
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORM=net.minecraft.world.level.block.state.properties.IntegerProperty.create("form",0,7);
  public VentRockBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,0));}
  @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
  @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FORM,Math.floorMod(c.getClickedPos().hashCode(),8));}
  @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){
   return box(1,0,1,15,s.getValue(FORM)<4?16:12,15);
  }
 }

 public static List<DeferredBlock<? extends Block>> collectible(){return List.of(DUNE,SEDIMENT,STRATA,CRUST,BOULDER,SCARP,SURVEY_ARCH,SURVEY_RIB,SURVEY_END,SURVEY_PANEL,SURVEY_FRAME,SURVEY_BENCH,SURVEY_CASE,SURVEY_BEACON,SURVEY_MARKER,DEPOT_ARCH,DEPOT_RIB,DEPOT_END,DEPOT_TANK,DEPOT_VAT,DEPOT_DUCT,DEPOT_LIGHT,DEPOT_PORTAL);}
 public static boolean ground(BlockState s){return s.is(DUNE.get())||s.is(SEDIMENT.get())||s.is(STRATA.get())||s.is(CRUST.get());}
 public static void register(IEventBus bus){BLOCKS.register(bus);for(var b:collectible())AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);bus.addListener(TitanDecor::creative);}
 private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get());}
 private TitanDecor(){}
}