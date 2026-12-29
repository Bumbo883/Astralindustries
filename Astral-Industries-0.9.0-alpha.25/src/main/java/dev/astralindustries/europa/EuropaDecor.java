package dev.astralindustries.europa;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.moon.LunarDecor;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Collectible visual materials, not ore or substitutes for the original fuel ingredient. */
public final class EuropaDecor {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 public static final DeferredBlock<Block> FROST=BLOCKS.registerSimpleBlock("europa_frost",p->p.strength(.7f).sound(SoundType.SNOW));
 public static final DeferredBlock<Block> STRATA=BLOCKS.registerSimpleBlock("europa_glacial_strata",p->p.strength(1.9f).friction(.98f).requiresCorrectToolForDrops().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> BAND=BLOCKS.registerSimpleBlock("europa_refrozen_band",p->p.strength(2.1f).friction(.98f).requiresCorrectToolForDrops().sound(SoundType.GLASS));
 public static final DeferredBlock<LunarDecor.BoulderBlock> BOULDER=BLOCKS.registerBlock("europa_ice_boulder",LunarDecor.BoulderBlock::new,p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> HULL=BLOCKS.registerSimpleBlock("europa_ceramic_hull",p->p.strength(2.8f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<Block> FRAME=BLOCKS.registerSimpleBlock("europa_pressure_frame",p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<Block> GLASS=BLOCKS.registerSimpleBlock("europa_panoramic_glass",p->p.strength(1.1f).noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> LIGHT=BLOCKS.registerSimpleBlock("europa_amber_light",p->p.strength(1.5f).requiresCorrectToolForDrops().lightLevel(st->14).sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> SLOPE=BLOCKS.registerBlock("europa_ceramic_bevel",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.SLOPE),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> CORNER=BLOCKS.registerBlock("europa_ceramic_corner",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.CORNER),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> LAMP=BLOCKS.registerBlock("europa_approach_lamp",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.LAMP),p->p.strength(1.8f).requiresCorrectToolForDrops().noOcclusion().lightLevel(st->13).sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> CURVED_WALL=BLOCKS.registerBlock("europa_capsule_round_wall",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.PORTAL),p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> CURVED_KEEL=BLOCKS.registerBlock("europa_capsule_round_keel",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.PORTAL),p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> CURVED_KEEL_CORNER=BLOCKS.registerBlock("europa_capsule_keel_corner",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.PORTAL),p->p.strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL));
 public static final DeferredBlock<EuropaMineArchBlock> MINE_ARCH=BLOCKS.registerBlock("europa_mine_arch",EuropaMineArchBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> CORING_HEAD=BLOCKS.registerSimpleBlock("europa_coring_head",p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> CRYO_CRATE=BLOCKS.registerSimpleBlock("europa_cryo_crate",p->p.strength(2f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> CORING_MOTOR=BLOCKS.registerSimpleBlock("europa_coring_motor",p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<EuropaStationRoofBlock> STATION_ROOF=BLOCKS.registerBlock("europa_station_roof",EuropaStationRoofBlock::new,p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> SAMPLE_CAPSULE=BLOCKS.registerSimpleBlock("europa_sample_capsule",p->p.strength(1.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> CRYO_CONSOLE=BLOCKS.registerSimpleBlock("europa_cryo_science_console",p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> STATION_MAST=BLOCKS.registerSimpleBlock("europa_station_mast",p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> STATION_RADOME=BLOCKS.registerSimpleBlock("europa_station_radome",p->p.strength(2f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<dev.astralindustries.proxima.OutpostProfileBlock> STATION_CORNER=BLOCKS.registerBlock("europa_station_corner",p->new dev.astralindustries.proxima.OutpostProfileBlock(p,dev.astralindustries.proxima.OutpostProfileBlock.Profile.PORTAL),p->p.strength(3f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> LAB_SPECIMEN_LOWER=BLOCKS.registerSimpleBlock("europa_lab_specimen_lower",p->p.strength(2f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> LAB_SPECIMEN_UPPER=BLOCKS.registerSimpleBlock("europa_lab_specimen_upper",p->p.strength(2f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS));
 public static final DeferredBlock<Block> LAB_CRYO_COIL=BLOCKS.registerSimpleBlock("europa_lab_cryo_coil",p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static final DeferredBlock<Block> LAB_SCIENCE_CONSOLE=BLOCKS.registerSimpleBlock("europa_lab_science_console",p->p.strength(2.5f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL));
 public static List<DeferredBlock<? extends Block>> collectible(){return List.of(FROST,STRATA,BAND,BOULDER,HULL,FRAME,GLASS,LIGHT,SLOPE,CORNER,LAMP,CURVED_WALL,CURVED_KEEL,CURVED_KEEL_CORNER,MINE_ARCH,CORING_HEAD,CRYO_CRATE,CORING_MOTOR,STATION_ROOF,SAMPLE_CAPSULE,CRYO_CONSOLE,STATION_MAST,STATION_RADOME,STATION_CORNER,LAB_SPECIMEN_LOWER,LAB_SPECIMEN_UPPER,LAB_CRYO_COIL,LAB_SCIENCE_CONSOLE);}
 public static boolean nativeIce(BlockState s){return s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)||s.is(Blocks.SNOW_BLOCK)||s.is(Machines.EUROPA_ICE.get());}
 public static boolean icebreakerGround(BlockState s){return s.is(Blocks.PACKED_ICE)||s.is(Machines.EUROPA_ICE.get())||s.is(STRATA.get())||s.is(BAND.get())||s.is(FROST.get());}
 public static void register(IEventBus bus){BLOCKS.register(bus);for(var b:collectible())AstralContent.ITEMS.registerSimpleBlockItem(b,p->p);bus.addListener(EuropaDecor::creative);}
 private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey()))for(var b:collectible())if(!dev.astralindustries.registry.StructureCatalogVisibility.isHidden(b.get()))e.accept(b.get());}
 private EuropaDecor(){}
}




