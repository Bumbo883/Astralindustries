package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** Two optional, single-chunk Triton research outposts. Build only on a verified natural shelf. */
public final class TritonOutposts extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    static final BooleanProperty ACTIVE=BooleanProperty.create("active");
    public static final net.neoforged.neoforge.registries.DeferredBlock<Terminal> RELAY=BLOCKS.registerBlock("triton_relay_terminal",p->new Terminal(p,true),p->p.strength(3).noOcclusion().noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Terminal> LAB=BLOCKS.registerBlock("triton_particle_terminal",p->new Terminal(p,false),p->p.strength(3).noOcclusion().noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> SPECTROMETER=BLOCKS.registerSimpleBlock("triton_spectrometer",p->p.strength(3).noOcclusion().noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> PARTICLE_ANALYZER=BLOCKS.registerSimpleBlock("triton_particle_analyzer",p->p.strength(3).noOcclusion().noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> VENT=BLOCKS.registerSimpleBlock("triton_research_vent",p->p.strength(3).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> LAMP=BLOCKS.registerSimpleBlock("triton_research_lamp",p->p.strength(2).lightLevel(s->14).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> CABINET=BLOCKS.registerSimpleBlock("triton_instrument_cabinet",p->p.strength(3).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> FROST=BLOCKS.registerSimpleBlock("triton_frost_trim",p->p.strength(1).noCollision().noOcclusion().noLootTable());
    static {FEATURES.register("triton_research_outposts",TritonOutposts::new);}
    private TritonOutposts(){super(NoneFeatureConfiguration.CODEC);}
    public static void register(IEventBus bus){FEATURES.register(bus);BLOCKS.register(bus);}
    enum Kind {
        RELAY(7,0x52454C41595452L,7,7), LAB(9,0x4C414254524954L,11,9);
        final int region,w,d; final long salt;
        Kind(int region,long salt,int w,int d){this.region=region;this.salt=salt;this.w=w;this.d=d;}
    }
    static boolean raw(long seed,int cx,int cz,Kind k){
        int rx=Math.floorDiv(cx,k.region),rz=Math.floorDiv(cz,k.region);
        var rng=RandomSource.create(seed^k.salt^(long)rx*341873128712L^(long)rz*132897987541L);
        return Math.floorMod(cx,k.region)==rng.nextInt(k.region)&&Math.floorMod(cz,k.region)==rng.nextInt(k.region);
    }
    static @Nullable Kind legacyCandidate(long seed,int cx,int cz){
        if(Math.abs((long)cx*16+8)<128&&Math.abs((long)cz*16+8)<128)return null;
        if(TritonResources.candidate(seed,cx,cz)!=null)return null;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
            int x=(cx+dx)*16+8,z=(cz+dz)*16+8;
            var survey=SurveyTarget.TRITON.siteCenter(seed,Math.floorDiv(x,SurveyTarget.REGION),Math.floorDiv(z,SurveyTarget.REGION));
            if((survey.getX()>>4)==cx+dx&&(survey.getZ()>>4)==cz+dz)return null;
        }
        if(raw(seed,cx,cz,Kind.RELAY))return Kind.RELAY;
        return raw(seed,cx,cz,Kind.LAB)?Kind.LAB:null;
    }
    static @Nullable Kind candidate(long seed,int cx,int cz){
        var k=legacyCandidate(seed,cx,cz);return k!=null&&TritonPopulation.allowed(seed,cx,cz,k)?k:null;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        var world=context.level();
        if(!world.getLevel().dimension().identifier().equals(FlightSite.TRITON.dimension()))return false;
        if(world.getLevel() instanceof ServerLevel s&&!s.structureManager().shouldGenerateStructures())return false;
        int cx=context.origin().getX()>>4,cz=context.origin().getZ()>>4;
        if(TritonVaultStructure.reserved(world,cx,cz))return false; Kind kind=candidate(world.getSeed(),cx,cz); if(kind==null)return false;
        int ox=cx*16+(16-kind.w)/2,oz=cz*16+2;
        int[][] top=new int[kind.w][kind.d+3];
        for(int x=0;x<kind.w;x++)for(int z=0;z<kind.d+3;z++)
            top[x][z]=world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,ox+x,oz+z)-1;
        return build(world,ox,oz,top,kind);
    }
    static BlockPos terminalOffset(Kind k){return k==Kind.RELAY?new BlockPos(3,1,1):new BlockPos(8,1,5);}
    static BlockPos chestOffset(Kind k){return k==Kind.RELAY?new BlockPos(1,1,1):new BlockPos(9,1,2);}
    static boolean build(LevelAccessor world,int ox,int oz,int[][] top,Kind k){
        // Plan and validate every edit before writing. No natural terrain, ore, liquids or structures are removed.
        int w=k.w,d=k.d,c=w/2,lo=Integer.MAX_VALUE,hi=Integer.MIN_VALUE;
        for(int x=0;x<w;x++)for(int z=0;z<d+3;z++){
            if(z>=d&&Math.abs(x-c)>1)continue;
            int y=top[x][z];var p=new BlockPos(ox+x,y,oz+z);
            if(!TritonResources.natural(world.getBlockState(p))||!world.getBlockState(p.above()).isAir())return false;
            lo=Math.min(lo,y);hi=Math.max(hi,y);
        }
        if(hi-lo>2||hi+13>=world.getMaxY()||lo<=world.getMinY())return false;
        BlockPos o=new BlockPos(ox,hi+1,oz);
        Map<BlockPos,BlockState> edits=new LinkedHashMap<>();
        var floor=(k==Kind.LAB?Blocks.POLISHED_DEEPSLATE:Blocks.DEEPSLATE_TILES).defaultBlockState();
        var panel=(k==Kind.LAB?Blocks.QUARTZ_BLOCK:Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
        var rib=(k==Kind.LAB?Blocks.CYAN_TERRACOTTA:Blocks.BROWN_TERRACOTTA).defaultBlockState();
        var steel=Blocks.IRON_BLOCK.defaultBlockState();
        var dark=Blocks.GRAY_CONCRETE.defaultBlockState();
        var amber=LAMP.get().defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();
        int roof=k==Kind.LAB?5:4;
        for(int x=0;x<w;x++)for(int z=0;z<d;z++){
            for(int y=top[x][z]+1;y<o.getY();y++)edits.put(new BlockPos(ox+x,y,oz+z),Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            edits.put(o.offset(x,0,z),floor);
            boolean edge=x==0||x==w-1||z==0||z==d-1;
            boolean pillar=(x==0||x==w-1)&&(z==0||z==d-1)||((z==0||z==d-1)&&(x==c-2||x==c+2));
            for(int y=1;y<roof;y++)edits.put(o.offset(x,y,z),edge?(pillar?rib:(k==Kind.LAB?(y==roof-2?rib:panel):(y==roof-1?Blocks.POLISHED_DEEPSLATE.defaultBlockState():y==1?dark:panel))):air);
            edits.put(o.offset(x,roof,z),edge?panel:Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            if(k==Kind.LAB){
                if(edge){
                    edits.put(o.offset(x,1,z),Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    edits.put(o.offset(x,2,z),Blocks.BLUE_CONCRETE.defaultBlockState());
                    edits.put(o.offset(x,3,z),Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    edits.put(o.offset(x,4,z),Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    if((x==0||x==w-1)&&(z>=2&&z<=6)){
                       edits.put(o.offset(x,2,z),Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                       edits.put(o.offset(x,3,z),Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                    }
                }
                for(int layer=0;layer<3;layer++)if(TritonDecor.LabArchBlock.occupied(x,layer))
                    edits.put(o.offset(x,roof+layer,z),(z==0||z==4||z==d-1?TritonDecor.LAB_RIB:TritonDecor.LAB_ARCH).get().defaultBlockState().setValue(TritonDecor.LabArchBlock.FORM,layer*11+x));
            }
            if(k==Kind.RELAY){
                if(edge){
                    edits.put(o.offset(x,1,z),Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    edits.put(o.offset(x,2,z),pillar?Blocks.CYAN_TERRACOTTA.defaultBlockState():Blocks.GRAY_CONCRETE.defaultBlockState());
                    edits.put(o.offset(x,3,z),Blocks.GRAY_CONCRETE.defaultBlockState());
                    if((x==0||x==w-1)&&(z==0||z==d-1)){
                       int turn=x==0?(z==0?0:3):(z==0?1:2);
                       for(int y=1;y<=3;y++)edits.put(o.offset(x,y,z),TritonDecor.RELAY_CORNER.get().defaultBlockState().setValue(TritonDecor.RelayCornerBlock.FORM,turn));
                    }
                    if((x==0||x==w-1)&&z>=2&&z<=4)edits.put(o.offset(x,2,z),Blocks.CYAN_STAINED_GLASS.defaultBlockState());
                }
                edits.put(o.offset(x,roof,z),(z==0||z==d-1||z==3?TritonDecor.RELAY_RIB:TritonDecor.RELAY_ARCH).get().defaultBlockState().setValue(TritonDecor.RelayArchBlock.FORM,x));
            }
        }
        // Usable iron door with a button on each side; exploration and retreat always cost zero.
        var door=Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
        edits.put(o.offset(c,1,d-1),door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER));
        edits.put(o.offset(c,2,d-1),door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        var button=Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.WALL);
        edits.put(o.offset(c+1,2,d),button.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        edits.put(o.offset(c+1,2,d-2),button.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        edits.put(o.offset(c,3,d-1),amber);
        for(int z=d;z<d+3;z++)for(int x=c-1;x<=c+1;x++){
            int y=Math.max(top[x][z]+1,o.getY()-(z-d+1));
            for(int yy=top[x][z]+1;yy<y;yy++)edits.put(new BlockPos(ox+x,yy,oz+z),dark);
            edits.put(new BlockPos(ox+x,y,oz+z),Blocks.SMOOTH_STONE.defaultBlockState());
        }
        // Readable front grille, roof equipment and restrained warm lighting.
        edits.put(o.offset(c-2,2,d-1),VENT.get().defaultBlockState());
        if(k==Kind.RELAY){
            edits.put(o.offset(c,roof+1,3),Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for(int y=roof+2;y<=roof+4;y++)edits.put(o.offset(c,y,3),Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
            for(int x=c-2;x<=c+2;x++)edits.put(o.offset(x,roof+5,3),x==c?Blocks.POLISHED_DEEPSLATE.defaultBlockState():Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,net.minecraft.world.level.block.state.properties.SlabType.TOP));
            for(int x:new int[]{c-2,c,c+2})for(int y=roof+6;y<=roof+7+(x==c?1:0);y++)edits.put(o.offset(x,y,3),Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
            edits.put(o.offset(2,roof-1,2),TritonDecor.RELAY_LIGHT.get().defaultBlockState());
            edits.put(o.offset(4,roof-1,4),TritonDecor.RELAY_LIGHT.get().defaultBlockState());
            edits.put(o.offset(4,1,1),TritonDecor.RELAY_BENCH.get().defaultBlockState());
            edits.put(o.offset(1,1,4),Blocks.BARREL.defaultBlockState());
        }else{
            for(int x:new int[]{2,8})for(int z:new int[]{2,5,7})edits.put(o.offset(x,roof-1,z),TritonDecor.RELAY_LIGHT.get().defaultBlockState());
            for(int x=3;x<=5;x++)edits.put(o.offset(x,3,0),TritonDecor.LAB_DISPLAY.get().defaultBlockState().setValue(TritonDecor.LabDisplayBlock.FORM,x-3));
            edits.put(o.offset(2,1,3),TritonDecor.LAB_CAPSULE.get().defaultBlockState());
            edits.put(o.offset(2,1,5),TritonDecor.LAB_CAPSULE.get().defaultBlockState());
            edits.put(o.offset(4,1,3),TritonDecor.LAB_BENCH.get().defaultBlockState());
            edits.put(o.offset(3,1,1),TritonDecor.LAB_BENCH.get().defaultBlockState());
            edits.put(o.offset(2,1,1),SPECTROMETER.get().defaultBlockState());
            edits.put(o.offset(4,1,1),PARTICLE_ANALYZER.get().defaultBlockState());
            edits.put(o.offset(8,1,6),TritonDecor.LAB_BENCH.get().defaultBlockState());
            edits.put(o.offset(9,1,1),CABINET.get().defaultBlockState());
            edits.put(o.offset(9,2,1),CABINET.get().defaultBlockState());
            for(int x:new int[]{1,9})for(int z:new int[]{1,7})edits.put(o.offset(x,roof-1,z),FROST.get().defaultBlockState());
        }
        edits.put(o.offset(terminalOffset(k)),(k==Kind.RELAY?RELAY.get():LAB.get()).defaultBlockState());
        BlockPos chest=o.offset(chestOffset(k));
        edits.put(chest,Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        for(var p:edits.keySet())if(!world.getBlockState(p).isAir())return false;
        for(var e:edits.entrySet())world.setBlock(e.getKey(),e.getValue(),Block.UPDATE_CLIENTS);
        if(world.getBlockEntity(chest) instanceof ChestBlockEntity ce)
            ce.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,k==Kind.RELAY?"chests/triton_relay":"chests/triton_particle_lab")),RandomSource.create(o.asLong()).nextLong());
        return true;
    }
    public static final class Terminal extends Block {
        private final boolean relay;
        Terminal(Properties p,boolean relay){super(p);this.relay=relay;registerDefaultState(stateDefinition.any().setValue(ACTIVE,relay));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ACTIVE);}
        static boolean restore(LevelAccessor w,BlockPos p,ItemStack held,boolean creative){
            BlockState s=w.getBlockState(p);
            if(!s.is(LAB.get())||s.getValue(ACTIVE)||!held.is(Items.COPPER_INGOT))return false;
            if(!creative)held.shrink(1);
            w.setBlock(p,s.setValue(ACTIVE,true),Block.UPDATE_CLIENTS);
            return true;
        }
        private InteractionResult read(Level level,BlockPos pos,Player p,ItemStack held){
            if(level.isClientSide())return InteractionResult.SUCCESS;
            if(relay){
                p.sendSystemMessage(Component.translatable("message.astral_industries.triton_relay_signal",pos.getX(),pos.getZ())); TritonJourney.complete(p,TritonJourney.RELAY);
            }else{
                BlockState s=level.getBlockState(pos);
                if(!s.getValue(ACTIVE)&&!restore(level,pos,held,p.isCreative())){
                    p.sendSystemMessage(Component.translatable("message.astral_industries.triton_lab_off"));
                }else {p.sendSystemMessage(Component.translatable("message.astral_industries.triton_lab_record")); TritonJourney.complete(p,TritonJourney.RESEARCH);}
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){return read(l,p,player,ItemStack.EMPTY);}
        @Override protected InteractionResult useItemOn(ItemStack item,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){return read(l,p,player,item);}
    }
}
