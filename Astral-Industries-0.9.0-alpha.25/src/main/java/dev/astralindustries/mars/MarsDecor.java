package dev.astralindustries.mars;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.moon.LunarDecor;
import dev.astralindustries.moon.LunarLowerHullBlock;
import dev.astralindustries.proxima.OutpostProfileBlock;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Native decorative materials, deliberately without recipes or JEI listings. */
public final class MarsDecor {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 public static final DeferredBlock<Block> REGOLITH=BLOCKS.registerSimpleBlock("martian_regolith",p->p.strength(.75f).sound(SoundType.GRAVEL));
 public static final DeferredBlock<Block> DUST=BLOCKS.registerSimpleBlock("martian_dust",p->p.strength(.55f).sound(SoundType.SAND));
 public static final DeferredBlock<Block> STRATUM=BLOCKS.registerSimpleBlock("martian_stratum",p->p.strength(1.8f).requiresCorrectToolForDrops().sound(SoundType.STONE));
 public static final DeferredBlock<Block> BASALT=BLOCKS.registerSimpleBlock("martian_weathered_basalt",p->p.strength(2.8f).requiresCorrectToolForDrops().sound(SoundType.STONE));
 public static final DeferredBlock<LunarDecor.BoulderBlock> BOULDER=BLOCKS.registerBlock("martian_boulder",LunarDecor.BoulderBlock::new,p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.STONE));
 public static final DeferredBlock<Block> HULL=BLOCKS.registerSimpleBlock("martian_hull_plate",p->p.strength(2.8f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<Block> FRAME=BLOCKS.registerSimpleBlock("martian_bulkhead",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<Block> COPPER=BLOCKS.registerSimpleBlock("martian_copper_rib",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<OutpostProfileBlock> CORNER=profile("martian_hull_corner",OutpostProfileBlock.Profile.CORNER);
 public static final DeferredBlock<OutpostProfileBlock> SLOPE=profile("martian_hull_slope",OutpostProfileBlock.Profile.SLOPE);
 public static final DeferredBlock<LunarLowerHullBlock> LOWER=BLOCKS.registerBlock("martian_lower_bevel",LunarLowerHullBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> GLASS=BLOCKS.registerSimpleBlock("martian_viewport",p->p.strength(.8f).noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<OutpostProfileBlock> LAMP=BLOCKS.registerBlock("martian_amber_lamp",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.LAMP),p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->13).sound(SoundType.METAL));
 public static final DeferredBlock<Block> CEILING=BLOCKS.registerSimpleBlock("martian_ceiling_light",p->p.strength(1.8f).requiresCorrectToolForDrops().lightLevel(s->14).sound(SoundType.METAL));
 public static final DeferredBlock<OutpostProfileBlock> BENCH=profile("martian_workbench",OutpostProfileBlock.Profile.BENCH);
 public static final DeferredBlock<OutpostProfileBlock> SAMPLE=profile("martian_sample_station",OutpostProfileBlock.Profile.SAMPLE);
 public static final DeferredBlock<OutpostProfileBlock> DISPLAY=BLOCKS.registerBlock("martian_console",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.DISPLAY),p->p.strength(-1,3600000).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).noLootTable().noOcclusion().lightLevel(s->8).sound(SoundType.METAL));
 public static final DeferredBlock<net.minecraft.world.level.block.DoorBlock> DOOR=BLOCKS.registerBlock("martian_pressure_door",p->new net.minecraft.world.level.block.DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.IRON,p),p->p.strength(5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.moon.LunarMiningComponentBlock> DUCT=component("martian_processing_duct");
 public static final DeferredBlock<dev.astralindustries.moon.LunarMiningComponentBlock> TRUSS=component("martian_processing_truss");
 public static final DeferredBlock<dev.astralindustries.moon.LunarMiningComponentBlock> HOPPER=component("martian_processing_hopper");
 private static DeferredBlock<dev.astralindustries.moon.LunarMiningComponentBlock> component(String id){return BLOCKS.registerBlock(id,dev.astralindustries.moon.LunarMiningComponentBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));}
 public static final DeferredBlock<OutpostProfileBlock> LOCKER=profile("martian_supply_locker",OutpostProfileBlock.Profile.LOCKER);
 public static final DeferredBlock<MarsReflectorBlock> REFLECTOR=BLOCKS.registerBlock("martian_reflector_panel",MarsReflectorBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> ANCIENT_STONE=BLOCKS.registerSimpleBlock("martian_ancient_stone",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.STONE));
 public static final DeferredBlock<Block> ANCIENT_STRATA=BLOCKS.registerSimpleBlock("martian_ancient_strata",p->p.strength(2.5f).requiresCorrectToolForDrops().sound(SoundType.STONE));
 public static final DeferredBlock<Block> ANCIENT_RUNE=BLOCKS.registerSimpleBlock("martian_ancient_rune",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s->12));
 public static final DeferredBlock<OutpostProfileBlock> ANCIENT_BEVEL=BLOCKS.registerBlock("martian_ancient_bevel",p->new OutpostProfileBlock(p,OutpostProfileBlock.Profile.SLOPE),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.STONE));
 public static final DeferredBlock<MarsAncientArchBlock> ANCIENT_ARCH=BLOCKS.registerBlock("martian_ancient_arch",MarsAncientArchBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.STONE).lightLevel(s->2));
 private static DeferredBlock<OutpostProfileBlock> profile(String name,OutpostProfileBlock.Profile type){return BLOCKS.registerBlock(name,p->new OutpostProfileBlock(p,type),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));}
 public static List<DeferredBlock<? extends Block>> collectible(){return List.of(REGOLITH,DUST,STRATUM,BASALT,BOULDER,HULL,FRAME,COPPER,CORNER,SLOPE,LOWER,GLASS,LAMP,CEILING,BENCH,SAMPLE,DOOR,DUCT,TRUSS,HOPPER,LOCKER,REFLECTOR,ANCIENT_STONE,ANCIENT_STRATA,ANCIENT_RUNE,ANCIENT_BEVEL,ANCIENT_ARCH);}
 public static boolean duneGround(BlockState s){return s.is(Blocks.RED_SAND)||s.is(DUST.get());}
 public static boolean grazerGround(BlockState s){return duneGround(s)||s.is(Blocks.RED_TERRACOTTA)||s.is(REGOLITH.get())||s.is(STRATUM.get());}
 public static boolean stalkerGround(BlockState s){return s.is(Blocks.RED_TERRACOTTA)||s.is(Blocks.BASALT)||s.is(REGOLITH.get())||s.is(STRATUM.get())||s.is(BASALT.get());}
 public static void register(IEventBus bus){BLOCKS.register(bus);for(var b:collectible())if(b!=DOOR)AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);AstralContent.ITEMS.registerItem("martian_pressure_door",p->new net.minecraft.world.item.DoubleHighBlockItem(DOOR.get(),p.useBlockDescriptionPrefix()),p->p);bus.addListener(MarsDecor::creative);}
 private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get());}
 private MarsDecor(){}
}




