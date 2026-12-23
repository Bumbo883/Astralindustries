package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
/** Exotic non-gating resources from new Proxima b generation. Decorative crystals remain separate. */
public final class ProximaResources {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final DeferredBlock<Block> XENOALLOY_ORE=BLOCKS.registerSimpleBlock("xenoalloy_ore",p->p.strength(4.5f,8).requiresCorrectToolForDrops());
    public static final DeferredBlock<ResonantCluster> RESONANT_CLUSTER=BLOCKS.registerBlock("resonant_crystal_cluster",ResonantCluster::new,p->p.strength(3.2f,6).requiresCorrectToolForDrops().sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s->9));
    public static final DeferredItem<Item> RAW_XENOALLOY=AstralContent.ITEMS.registerSimpleItem("raw_xenoalloy",p->p);
    public static final DeferredItem<Item> XENOALLOY_INGOT=AstralContent.ITEMS.registerSimpleItem("xenoalloy_ingot",p->p);
    public static final DeferredItem<Item> RESONANT_SHARD=AstralContent.ITEMS.registerSimpleItem("resonant_crystal_shard",p->p);
    public static void register(IEventBus bus){BLOCKS.register(bus);AstralContent.ITEMS.registerSimpleBlockItem(XENOALLOY_ORE,p->p);AstralContent.ITEMS.registerSimpleBlockItem(RESONANT_CLUSTER,p->p);bus.addListener(ProximaResources::creative);}
    private static void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(AstralContent.TAB.getKey())){e.accept(XENOALLOY_ORE.get());e.accept(RAW_XENOALLOY.get());e.accept(XENOALLOY_INGOT.get());e.accept(RESONANT_CLUSTER.get());e.accept(RESONANT_SHARD.get());}}
    public static final class ResonantCluster extends Block {
        private static final VoxelShape SHAPE=Block.box(2,0,2,14,16,14);
        ResonantCluster(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    }
}