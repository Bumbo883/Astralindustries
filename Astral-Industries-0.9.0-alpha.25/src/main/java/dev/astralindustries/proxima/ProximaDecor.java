package dev.astralindustries.proxima;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Collectible native blocks for Proxima b. No recipes, no renewable ore drops.
 * The resonance core is a separate technical placeholder for the later monolith mechanic. */
public final class ProximaDecor {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final DeferredBlock<Block> REGOLITH=BLOCKS.registerSimpleBlock("proxima_regolith",p->p.strength(0.8f).requiresCorrectToolForDrops().sound(SoundType.SAND));
    public static final DeferredBlock<Block> EXOROCK=BLOCKS.registerSimpleBlock("ferric_exorock",p->p.strength(2.8f).requiresCorrectToolForDrops());
    public static final DeferredBlock<CrystalBlock> CRYSTAL=BLOCKS.registerBlock("prismatic_crystal",CrystalBlock::new,p->p.strength(1.8f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s->6));
    public static final DeferredBlock<GraviticStoneBlock> GRAVITIC_STONE=BLOCKS.registerBlock("gravitic_stone",GraviticStoneBlock::new,p->p.strength(3.2f).requiresCorrectToolForDrops().lightLevel(GraviticStoneBlock::illumination));
    public static final DeferredBlock<LuminescentVineBlock> LUMINESCENT=BLOCKS.registerBlock("luminescent_veins",LuminescentVineBlock::new,p->p.strength(0.3f).noOcclusion().noCollision().lightLevel(s->s.getValue(LuminescentVineBlock.HANG)>0||!net.minecraft.world.level.block.MultifaceBlock.availableFaces(s).isEmpty()?13:0));
    public static final DeferredBlock<Block> PHOTONIC_INLAY=BLOCKS.registerSimpleBlock("photonic_inlay",p->p.strength(2.8f).requiresCorrectToolForDrops().lightLevel(s->12));
    public static final DeferredBlock<Block> OUTPOST_HULL=BLOCKS.registerSimpleBlock("proxima_outpost_hull",p->p.strength(2.8f).requiresCorrectToolForDrops().lightLevel(s->3));
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_CORNER=BLOCKS.registerBlock("outpost_hull_corner",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.CORNER),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_SLOPE=BLOCKS.registerBlock("outpost_hull_slope",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.SLOPE),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_ANTENNA=BLOCKS.registerBlock("outpost_antenna",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.ANTENNA),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_LAMP=BLOCKS.registerBlock("outpost_arc_lamp",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.LAMP),p->p.strength(2.8f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->12));
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_DISPLAY=BLOCKS.registerBlock("outpost_science_display",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.DISPLAY),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->9));
    public static final DeferredBlock<OutpostProfileBlock> OUTPOST_BENCH=BLOCKS.registerBlock("outpost_science_bench",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.BENCH),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion());
    public static final DeferredBlock<MonolithArchBlock> MONOLITH_ARCH=BLOCKS.registerBlock("monolith_arch_stone",MonolithArchBlock::new,p->p.strength(4f).requiresCorrectToolForDrops().noOcclusion().lightLevel(MonolithArchBlock::glow));
    public static final DeferredBlock<MonolithReaderBlock> MONOLITH_READER=BLOCKS.registerBlock("monolith_resonance_reader",MonolithReaderBlock::new,p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->9));
    public static final DeferredBlock<OutpostProfileBlock> XENO_CORNER=BLOCKS.registerBlock("xenotech_hull_corner",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.CORNER),p->p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> XENO_SLOPE=BLOCKS.registerBlock("xenotech_hull_slope",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.SLOPE),p->p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> XENO_BENCH=BLOCKS.registerBlock("xenotech_science_bench",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.BENCH),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion());
    public static final DeferredBlock<OutpostProfileBlock> XENO_PORTAL=BLOCKS.registerBlock("xenotech_entry_portal",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.PORTAL),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->10));
    public static final DeferredBlock<Block> XENO_VAT=BLOCKS.registerSimpleBlock("xenotech_sample_vat",p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->10));
    public static final DeferredBlock<XenoAnalysisBlock> XENO_ANALYZER=BLOCKS.registerBlock("xenotech_analyzer",XenoAnalysisBlock::new,p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->10));
    public static final DeferredBlock<Block> XENO_WALL=BLOCKS.registerSimpleBlock("xenotech_wall_plate",p->p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<OutpostProfileBlock> XENO_WINDOW=BLOCKS.registerBlock("xenotech_window_frame",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.PORTAL),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->7));
    public static final DeferredBlock<OutpostProfileBlock> XENO_DISPLAY=BLOCKS.registerBlock("xenotech_analysis_display",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.DISPLAY),p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->9));
    public static final DeferredBlock<Block> XENO_CEILING=BLOCKS.registerSimpleBlock("xenotech_ceiling_light",p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().noCollision().lightLevel(s->14));
    public static final DeferredBlock<Block> MONOLITH_RUNE=BLOCKS.registerSimpleBlock("monolith_rune",p->p.strength(3.2f).requiresCorrectToolForDrops().lightLevel(s->4));
    public static final DeferredBlock<Block> LAB_PANEL=BLOCKS.registerSimpleBlock("xenotech_lab_panel",p->p.strength(3.2f).requiresCorrectToolForDrops().lightLevel(s->5));
    public static final DeferredBlock<Block> SAMPLE_DISPLAY=BLOCKS.registerSimpleBlock("xenotech_sample_display",p->p.strength(2f).requiresCorrectToolForDrops().lightLevel(s->7));
    public static final DeferredBlock<Block> VAULT_PANEL=BLOCKS.registerSimpleBlock("proxima_vault_alloy_panel",p->p.strength(3.5f).requiresCorrectToolForDrops().lightLevel(s->2));
    public static final DeferredBlock<Block> CORE=BLOCKS.registerSimpleBlock("proxima_resonance_core",p->p.strength(-1,3600000).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->12));
    public static List<DeferredBlock<? extends Block>> collectible(){return List.of(REGOLITH,EXOROCK,CRYSTAL,GRAVITIC_STONE,LUMINESCENT,PHOTONIC_INLAY,OUTPOST_HULL,MONOLITH_RUNE,LAB_PANEL,SAMPLE_DISPLAY,VAULT_PANEL,OUTPOST_CORNER,OUTPOST_SLOPE,OUTPOST_ANTENNA,OUTPOST_LAMP,MONOLITH_ARCH,XENO_CORNER,XENO_SLOPE,XENO_WALL);}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);
        for(var b:collectible()) AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);
        AstralContent.ITEMS.registerSimpleBlockItem(CORE,p->p);
        bus.addListener(ProximaDecor::creative);
    }
    private static void creative(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().equals(AstralContent.TAB.getKey())){
            for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get()); if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(CORE.get()))e.accept(CORE.get());
        }
    }
    public static final class CrystalBlock extends Block {
        public static final IntegerProperty FORM=IntegerProperty.create("form",0,439);
        private static final VoxelShape CLUSTER=Shapes.or(Block.box(5,0,5,11,16,11),Block.box(0,0,5,6,12,9),Block.box(9,0,7,16,14,12));
        private static final VoxelShape SHAFT=Block.box(3,0,3,13,16,13);
        private static final VoxelShape TIP=Shapes.or(Block.box(3,0,3,13,10,13),Block.box(6,10,6,10,14,10));
        private static final VoxelShape[] ORGANIC_SHAPES=new VoxelShape[440];
        static {
            int[] dx={0,1,-1,0,0}, dz={0,0,0,1,-1};
            for(int f=18;f<440;f++){
                int in=0,out=0,branch=0;double r=5.4;
                if(f>=315){int n=f-315;in=n/25;out=n/5%5;branch=n%5;}
                else if(f>=190){int n=f-190;in=n/25;out=n/5%5;branch=n%5;r=7;}
                else if(f>=178){int dir=(f-178)/3+1; ORGANIC_SHAPES[f]=Shapes.or(Block.box(5,5,5,11,13,11),Block.box(Math.min(5,8-8*dx[dir]),4,Math.min(5,8-8*dz[dir]),Math.max(11,8-8*dx[dir]),13,Math.max(11,8-8*dz[dir])));continue;}
                else if(f>=173){in=f-173;r=3.1;}
                else if(f>=148){in=(f-148)/5;out=(f-148)%5;r=3.1;}
                else if(f>=143){in=f-143;r=3;}
                else {int n=f-18;in=n/25;out=n/5%5;branch=n%5;}
                VoxelShape lower=Block.box(Math.max(0,Math.min(8-r,8-8*dx[in]-r)),0,Math.max(0,Math.min(8-r,8-8*dz[in]-r)),Math.min(16,Math.max(8+r,8-8*dx[in]+r)),8,Math.min(16,Math.max(8+r,8-8*dz[in]+r)));
                VoxelShape upper=Block.box(Math.max(0,Math.min(8-r,8+8*dx[out]-r)),8,Math.max(0,Math.min(8-r,8+8*dz[out]-r)),Math.min(16,Math.max(8+r,8+8*dx[out]+r)),16,Math.min(16,Math.max(8+r,8+8*dz[out]+r)));
                VoxelShape shape=Shapes.or(lower,upper);
                if(branch!=0)shape=Shapes.or(shape,Block.box(Math.min(5,8+8*dx[branch]),5,Math.min(5,8+8*dz[branch]),Math.max(11,8+8*dx[branch]),12,Math.max(11,8+8*dz[branch])));
                ORGANIC_SHAPES[f]=shape;
            }
        }
        public CrystalBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            if(s.getValue(FORM)>=18)return ORGANIC_SHAPES[s.getValue(FORM)]; return switch(s.getValue(FORM)){case 1->SHAFT;case 2->TIP;case 3->Shapes.or(Block.box(2,0,4,14,16,12),Block.box(4,0,2,12,16,14));case 4->Block.box(0,5,5,16,11,11);case 5->Block.box(5,5,0,11,11,16);case 6->Shapes.or(SHAFT,Block.box(0,5,5,16,11,11));case 7->Shapes.or(SHAFT,Block.box(5,5,0,11,11,16));case 8,12->Shapes.or(Block.box(0,0,4,8,8,12),Block.box(8,8,4,16,16,12));case 9,13->Shapes.or(Block.box(8,0,4,16,8,12),Block.box(0,8,4,8,16,12));case 10,14->Shapes.or(Block.box(4,0,0,12,8,8),Block.box(4,8,8,12,16,16));case 11,15->Shapes.or(Block.box(4,0,8,12,8,16),Block.box(4,8,0,12,16,8));case 16->Shapes.or(SHAFT,Block.box(0,0,4,16,5,12));case 17->Shapes.or(SHAFT,Block.box(4,0,0,12,5,16));default->CLUSTER;};
        }
    }
}
