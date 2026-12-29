package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Collectible planetary decorations: no recipes or ore drops, excluded from JEI. */
public final class LunarDecor {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final DeferredBlock<Block> REGOLITH=BLOCKS.registerSimpleBlock("lunar_regolith",p->p.strength(.75f).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> DUST=BLOCKS.registerSimpleBlock("lunar_dust",p->p.strength(.55f).sound(SoundType.SAND));
    public static final DeferredBlock<Block> BASALT=BLOCKS.registerSimpleBlock("lunar_basalt",p->p.strength(2.8f).requiresCorrectToolForDrops().sound(SoundType.STONE));
    public static final DeferredBlock<BoulderBlock> BOULDER=BLOCKS.registerBlock("lunar_boulder",BoulderBlock::new,p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.STONE));

    public static final DeferredBlock<Block> HULL=BLOCKS.registerSimpleBlock("lunar_hull_plate",p->p.strength(2.8f).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredBlock<Block> TRIM=BLOCKS.registerSimpleBlock("lunar_bulkhead",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> HULL_CORNER=BLOCKS.registerBlock("lunar_hull_corner",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.CORNER),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> HULL_SLOPE=BLOCKS.registerBlock("lunar_hull_slope",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.SLOPE),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> AMBER_LAMP=BLOCKS.registerBlock("lunar_amber_lamp",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.LAMP),p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->13).sound(SoundType.METAL));
    public static final DeferredBlock<Block> VIEWPORT=BLOCKS.registerSimpleBlock("lunar_viewport",p->p.strength(.8f).noOcclusion().sound(SoundType.GLASS));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> DISH=BLOCKS.registerBlock("lunar_dish",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.ANTENNA),p->p.strength(2.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarLowerHullBlock> LOWER_BEVEL=BLOCKS.registerBlock("lunar_lower_bevel",LunarLowerHullBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<Block> CEILING_LIGHT=BLOCKS.registerSimpleBlock("lunar_ceiling_light",p->p.strength(1.8f).requiresCorrectToolForDrops().lightLevel(s->14).sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> WORKBENCH=BLOCKS.registerBlock("lunar_workbench",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.BENCH),p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> CONSOLE=BLOCKS.registerBlock("lunar_console",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.DISPLAY),p->p.strength(-1,3600000).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->8).sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> SUPPLY_LOCKER=BLOCKS.registerBlock("lunar_supply_locker",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.LOCKER),p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> SAMPLE_STATION=BLOCKS.registerBlock("lunar_sample_station",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.SAMPLE),p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> PILOT_SEAT=BLOCKS.registerBlock("lunar_pilot_seat",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.SEAT),p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarDomePanelBlock> DOME_PANEL=BLOCKS.registerBlock("lunar_dome_panel",LunarDomePanelBlock::new,p->p.strength(.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS));
    public static final DeferredBlock<LunarBunkerPortalBlock> BUNKER_PORTAL=BLOCKS.registerBlock("lunar_bunker_portal",LunarBunkerPortalBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarVesselPanelBlock> VESSEL_PANEL=BLOCKS.registerBlock("lunar_vessel_panel",LunarVesselPanelBlock::new,p->p.strength(2.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarMiningComponentBlock> MINING_TRUSS=BLOCKS.registerBlock("lunar_mining_truss",LunarMiningComponentBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarMiningComponentBlock> MINING_DUCT=BLOCKS.registerBlock("lunar_mining_duct",LunarMiningComponentBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarMiningComponentBlock> PROCESSING_HOPPER=BLOCKS.registerBlock("lunar_processing_hopper",LunarMiningComponentBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static final DeferredBlock<LunarDrillBlock> DRILL_ASSEMBLY=BLOCKS.registerBlock("lunar_drill_assembly",LunarDrillBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
    public static List<DeferredBlock<? extends Block>> collectible(){return List.of(REGOLITH,DUST,BASALT,BOULDER,HULL,TRIM,HULL_CORNER,HULL_SLOPE,AMBER_LAMP,VIEWPORT,DISH,LOWER_BEVEL,CEILING_LIGHT,WORKBENCH,SUPPLY_LOCKER,SAMPLE_STATION,PILOT_SEAT,DOME_PANEL,BUNKER_PORTAL,VESSEL_PANEL,MINING_TRUSS,MINING_DUCT,PROCESSING_HOPPER,DRILL_ASSEMBLY);}
    public static boolean naturalGround(BlockState s){return s.is(Machines.MOONSTONE.get())||s.is(REGOLITH.get())||s.is(DUST.get())||s.is(BASALT.get());}
    public static void register(IEventBus bus){BLOCKS.register(bus);for(var b:collectible())AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);bus.addListener(LunarDecor::creative);}
    private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get());}
    public static final class BoulderBlock extends Block {
        public static final IntegerProperty FORM=IntegerProperty.create("form",0,15);
        private static final VoxelShape[][] SHAPES=new VoxelShape[4][4];
        static {for(int f=0;f<4;f++)for(int r=0;r<4;r++){
            double w=f==0?15:f==1?15:f==2?12:14,depth=f==0?13:f==1?10:f==2?15:14,h=f==0?6:f==1?8:f==2?10:12;
            if((r&1)!=0){double t=w;w=depth;depth=t;}
            SHAPES[f][r]=Shapes.or(Block.box(8-w/2,0,8-depth/2,8+w/2,h*.45,8+depth/2),Block.box(8-w*.30,h*.45,8-depth*.30,8+w*.30,h,8+depth*.30));
        }}
        public BoulderBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FORM,Math.floorMod(c.getClickedPos().hashCode(),16));}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){int f=s.getValue(FORM);return SHAPES[f/4][f%4];}
    }
}