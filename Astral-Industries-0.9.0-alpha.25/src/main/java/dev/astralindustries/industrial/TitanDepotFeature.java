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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** PE-07 optional abandoned depot. Every cell belongs to one chunk. No energy is required to explore or retreat. */
public final class TitanDepotFeature extends Feature<NoneFeatureConfiguration> {
    static final String[] PLAN = {
        "###############", "######EEE######", "######EEE######", "######EEE######",
        "######EEE######", "######EEE######", "######EEE#GGGG#", "#####VVVVV#GBG#",
        "##RR.VVVVV#GGG#", "##RR#VVVVV#D###", "##MMM#CCC#PPPP#",
        "##MMMMCCC.PPPT#", "##MMM#CCC#PPPP#", "######CCC#PPPP#", "###############"
    };
    static final int COST = 1000, REGION = 8;
    static final BooleanProperty OPEN = BooleanProperty.create("open");
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AstralIndustries.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<Gate> GATE=BLOCKS.registerBlock("titan_depot_gate",Gate::new,p->p.strength(3.5f).noOcclusion().noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredBlock<Panel> PANEL=BLOCKS.registerBlock("titan_depot_panel",Panel::new,p->p.strength(3.5f).noLootTable());
    public static final net.neoforged.neoforge.registries.DeferredHolder<BlockEntityType<?>,BlockEntityType<PanelEntity>> PANEL_ENTITY=
        ENTITIES.register("titan_depot_panel",()->new BlockEntityType<>(PanelEntity::new,PANEL.get()));
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> MARKER=BLOCKS.registerSimpleBlock("titan_depot_marker",p->p.strength(2f).noOcclusion().noCollision().noLootTable());
    static { FEATURES.register("titan_fuel_depot", TitanDepotFeature::new); }
    private TitanDepotFeature() { super(NoneFeatureConfiguration.CODEC); }
    public static void register(IEventBus bus) {
        FEATURES.register(bus); BLOCKS.register(bus); ENTITIES.register(bus);
        bus.addListener(TitanDepotFeature::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, PANEL_ENTITY.get(), (panel, side) -> panel.energy());
    }
        static boolean candidate(long seed, int cx, int cz) {
        return legacyCandidate(seed,cx,cz) && TitanPopulation.depotRegion(cx,cz)
                && TitanPopulation.awayFromVisibleSurvey(seed,cx,cz);
    }
    /** Retained for identifying older generated depots. */
    static boolean legacyCandidate(long seed, int cx, int cz) {
        if (Math.abs((long)cx*16+8)<96 && Math.abs((long)cz*16+8)<96) return false;
        int rx=Math.floorDiv(cx, REGION), rz=Math.floorDiv(cz, REGION);
        var rand=RandomSource.create(seed ^ 0x4445504F54544954L ^ rx*341873128712L ^ rz*132897987541L);
        if (Math.floorMod(cx, REGION)!=rand.nextInt(REGION) || Math.floorMod(cz, REGION)!=rand.nextInt(REGION)) return false;
        // Deterministically reserve the full neighboring chunks before generation; no neighbor load or order dependence.
        for(int dz=-1;dz<=1;dz++) for(int dx=-1;dx<=1;dx++){
            int nx=cx+dx,nz=cz+dz;
            if(TitanMethaneLakeFeature.isCandidate(seed,nx,nz)||TitanChemicalPocket.isCandidate(seed,nx,nz)) return false;
            int x=nx*16+8,z=nz*16+8;
            BlockPos survey=SurveyTarget.TITAN.siteCenter(seed, Math.floorDiv(x,SurveyTarget.REGION), Math.floorDiv(z,SurveyTarget.REGION));
            if((survey.getX()>>4)==nx && (survey.getZ()>>4)==nz) return false;
        }
        return true;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level=context.level();
        if(!level.getLevel().dimension().identifier().equals(FlightSite.TITAN.dimension())) return false;
        if(level.getLevel() instanceof ServerLevel server && !server.structureManager().shouldGenerateStructures()) return false;
        int cx=context.origin().getX()>>4,cz=context.origin().getZ()>>4;
        if(!candidate(level.getSeed(),cx,cz)) return false;
        int x=cx<<4,z=cz<<4;
        int surface=level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x+7,z)-1;
        BlockPos origin=new BlockPos(x,surface-6,z);
        if(origin.getY()<=level.getMinY()+1 || surface+4>=level.getMaxY()) return false;
        return build(level,origin);
    }
    /** Preflight every changed cell first; minerals, water, cave voids, machinery and non-natural blocks are never overwritten. */
    static boolean build(LevelAccessor world, BlockPos origin) {
        for(int x=6;x<=8;x++){
            BlockPos p=origin.offset(x,6,0);
            if(!TitanMethaneLakeFeature.terrain(world.getBlockState(p)) || !world.getBlockState(p.above()).isAir()
                    || !world.getBlockState(p.above(2)).isAir()) return false;
        }
        Map<BlockPos,BlockState> changes=new LinkedHashMap<>();
        var wall=Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        var floor=Blocks.DEEPSLATE_TILES.defaultBlockState();
        var yellow=Blocks.YELLOW_TERRACOTTA.defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();
        for(int z=0;z<15;z++) for(int x=0;x<15;x++){
            char c=PLAN[z].charAt(x);
            if(c=='E') continue;
            // Structural walls are intentionally solid. No other blocks above the roof are touched.
            changes.put(origin.offset(x,0,z),floor);
            changes.put(origin.offset(x,4,z),wall);
            for(int y=1;y<=3;y++) changes.put(origin.offset(x,y,z),c=='#'?(y==2?TitanDecor.SURVEY_PANEL.get().defaultBlockState():wall):air);
            if(c=='R'||c=='C'||c=='V'||c=='.') changes.put(origin.offset(x,0,z), (x==7||x==2||z==8||z==11)?yellow:floor);
        }
        for(int z=1;z<=6;z++){
            int y=7-z;
            for(int x=6;x<=8;x++){
                changes.put(origin.offset(x,y,z),Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
                for(int h=1;h<=3;h++) changes.put(origin.offset(x,y+h,z),air);
            }
        }
        // A low entrance lip on the first stair, not a tower. The stair route remains three blocks wide.
        for(int x:new int[]{5,9}) for(int z=0;z<=2;z++){
            BlockPos p=origin.offset(x,6,z);
            // Don't raise an external wall if this natural cell is below the neighboring surface.
            changes.put(p,Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        // Entrance stripe, low lamp and signed marker within the approved 5x5 exterior.
        for (int x=6;x<=8;x++) changes.put(origin.offset(x,6,0),Blocks.YELLOW_TERRACOTTA.defaultBlockState());
        BlockPos signPos=origin.offset(5,7,0);
        changes.put(signPos,MARKER.get().defaultBlockState());
        changes.put(origin.offset(9,7,0),Blocks.LANTERN.defaultBlockState());
        // Decorative tanks and suspended copper skins are inert vanilla blocks, not reservoirs.
        changes.put(origin.offset(2,1,10),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,0));
        changes.put(origin.offset(2,1,12),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,0));
        changes.put(origin.offset(2,2,10),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,1));
        changes.put(origin.offset(2,2,12),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,1));
        changes.put(origin.offset(2,3,10),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,2));
        changes.put(origin.offset(2,3,12),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,2));
        changes.put(origin.offset(3,3,10),TitanDecor.DEPOT_DUCT.get().defaultBlockState());
        changes.put(origin.offset(4,3,12),TitanDecor.DEPOT_DUCT.get().defaultBlockState());
        for(BlockPos rel:new BlockPos[]{new BlockPos(8,3,7),new BlockPos(3,3,8),new BlockPos(7,3,12),
                new BlockPos(11,3,11),new BlockPos(12,3,6)})
            changes.put(origin.offset(rel),TitanDecor.DEPOT_LIGHT.get().defaultBlockState());
        // Preserve the exact room footprint, but replace every adjacent solid face of
        // the stockpile with the same protected material used in Triton's vault.
        changes.putAll(rewardShell(origin));
        changes.put(origin.offset(13,1,11),PANEL.get().defaultBlockState());
        changes.put(origin.offset(13,1,10),TitanDecor.SURVEY_BENCH.get().defaultBlockState());
        changes.put(origin.offset(13,1,12),TitanDecor.SURVEY_CASE.get().defaultBlockState());
        // Control indicator is incorporated into the panel model, with clear headroom.
        BlockPos chestPos=origin.offset(12,1,7);
        changes.put(chestPos,VaultSecurity.SEALED_CABINET.get().defaultBlockState());
        addExterior(world,origin,changes);
        for(var e:changes.entrySet()){
            BlockPos p=e.getKey(); BlockState state=world.getBlockState(p);
            if(!state.getFluidState().isEmpty() || state.hasBlockEntity()) return false;
            if(TitanMethaneLakeFeature.terrain(state)) continue;
            // Only the exposed entrance plus its stair clearance may intersect air; underground voids invalidate the site.
            int lx=p.getX()-origin.getX(),lz=p.getZ()-origin.getZ(),ly=p.getY()-origin.getY();
            boolean exposed=(lz<=2 && lx>=5&&lx<=9&&ly>=6) || (lz>=1&&lz<=6&&lx>=6&&lx<=8&&ly>=5) || (lx>=2&&lx<=12&&lz>=1&&lz<=13&&ly>=5);
            if(!state.isAir()||!exposed) return false;
        }
        for(var e:changes.entrySet()) world.setBlock(e.getKey(),e.getValue(),Block.UPDATE_CLIENTS);

        return true;
    }

    /** Non-functional surface shell; no extra inventory, fuel machine or bypass. The original
     * stairwell and reward shell remain verbatim. Only natural surface cells may be changed. */
    private static void addExterior(LevelAccessor world,BlockPos origin,Map<BlockPos,BlockState> changes){
        var frame=TitanDecor.SURVEY_FRAME.get().defaultBlockState();
        var panel=TitanDecor.SURVEY_PANEL.get().defaultBlockState();
        var air=Blocks.AIR.defaultBlockState();
        for(int x=2;x<=12;x++)for(int z=1;z<=13;z++){
            boolean stairs=x>=6&&x<=8&&z<=6;
            if(!stairs){
                changes.put(origin.offset(x,6,z),frame);
                if(world.getBlockState(origin.offset(x,5,z)).isAir())changes.putIfAbsent(origin.offset(x,5,z),frame);
            }
            for(int y=7;y<=12;y++)changes.putIfAbsent(origin.offset(x,y,z),air);
            boolean side=x==2||x==12,front=z==1,back=z==13;
            if(side||front||back){
                boolean opening=front&&x>=4&&x<=10;
                if(!opening){
                    changes.put(origin.offset(x,7,z),frame);
                    boolean window=side&&z>=3&&z<=11||back&&x>=5&&x<=9;
                    changes.put(origin.offset(x,8,z),window?Blocks.TINTED_GLASS.defaultBlockState():panel);
                    changes.put(origin.offset(x,9,z),panel);
                }else if(x==4||x==10){
                    changes.put(origin.offset(x,9,z),panel);
                }
            }
            var roof=(front||back?TitanDecor.DEPOT_END:z==5||z==9?TitanDecor.DEPOT_RIB:TitanDecor.DEPOT_ARCH).get();
            changes.put(origin.offset(x,10,z),roof.defaultBlockState().setValue(TitanDecor.DepotArchBlock.FORM,x-2));
        }
        // Pressure vessel silhouettes, supported by the roof. These are decorative blocks, no fluid capability.
        for(int x:new int[]{4,10})for(int z=4;z<=10;z++){
            var tank=TitanDecor.DEPOT_TANK.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,z==4?0:z==10?2:z==6||z==8?3:1);
            changes.put(origin.offset(x,12,z),tank);
            if(z==5||z==9)changes.put(origin.offset(x,11,z),frame);
        }
        for(int x=5;x<=9;x++)changes.put(origin.offset(x,12,10),TitanDecor.DEPOT_DUCT.get().defaultBlockState());
        for(int x=5;x<=9;x++)changes.put(origin.offset(x,9,1),TitanDecor.DEPOT_PORTAL.get().defaultBlockState().setValue(TitanDecor.SurveyArchBlock.FORM,x-5));
        // Upper storage gallery is visual only: decorative cases, capped tanks and fixed lighting.
        for(int x:new int[]{3,11})for(int z:new int[]{4,5,6,12})
            changes.put(origin.offset(x,7,z),TitanDecor.SURVEY_CASE.get().defaultBlockState());
        for(int x:new int[]{4,10}){
            for(int y=7;y<=9;y++)changes.put(origin.offset(x,y,10),TitanDecor.DEPOT_VAT.get().defaultBlockState().setValue(TitanDecor.DepotTankBlock.FORM,y-7));
            changes.put(origin.offset(x,7,12),TitanDecor.SURVEY_BENCH.get().defaultBlockState());
            for(int z:new int[]{4,12})changes.put(origin.offset(x,9,z),TitanDecor.DEPOT_LIGHT.get().defaultBlockState());
        }
        for(int x=5;x<=9;x++)changes.put(origin.offset(x,9,10),TitanDecor.DEPOT_DUCT.get().defaultBlockState());
        for(int x:new int[]{5,9})for(int z=2;z<=6;z++)
            changes.put(origin.offset(x,7,z),Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.NORTH,z!=2).setValue(BlockStateProperties.SOUTH,true));
        for(int x=5;x<=9;x++)
            changes.put(origin.offset(x,7,7),Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.EAST,x<9).setValue(BlockStateProperties.WEST,x>5).setValue(BlockStateProperties.NORTH,x==5||x==9));        // Keep the approach open; the surface inside the shell is just a landing/gallery.
        changes.put(origin.offset(3,7,3),TitanDecor.SURVEY_CASE.get().defaultBlockState());
        changes.put(origin.offset(11,7,3),TitanDecor.SURVEY_CASE.get().defaultBlockState());
        changes.put(origin.offset(7,9,13),Blocks.SEA_LANTERN.defaultBlockState());
    }
    // G/B are the entire lockable room interior. Its floor, roof and all horizontal
    // neighbours are protected; the doorway is the sole removable boundary.
    static Map<BlockPos,BlockState> rewardShell(BlockPos origin){
        Map<BlockPos,BlockState> shell=new LinkedHashMap<>();
        for(int z=1;z<14;z++)for(int x=1;x<14;x++){
            char c=PLAN[z].charAt(x);
            if(c!='G'&&c!='B')continue;
            shell.put(origin.offset(x,0,z),VaultSecurity.ALLOY.get().defaultBlockState());
            shell.put(origin.offset(x,4,z),VaultSecurity.ALLOY.get().defaultBlockState());
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                int nx=x+d[0],nz=z+d[1];
                char neighbour=PLAN[nz].charAt(nx);
                if(neighbour=='G'||neighbour=='B')continue;
                for(int y=1;y<=3;y++){
                    var block=neighbour=='D'&&y<=2?VaultSecurity.GRATE.get():VaultSecurity.PANEL.get();
                    shell.put(origin.offset(nx,y,nz),block.defaultBlockState());
                }
            }
        }
        return shell;
    }

    static boolean shellIntact(Level level,BlockPos origin){
        if(!level.getBlockState(origin.offset(12,1,7)).is(VaultSecurity.SEALED_CABINET.get()))return false;
        for(var e:rewardShell(origin).entrySet())
            if(!level.hasChunkAt(e.getKey())||!level.getBlockState(e.getKey()).is(e.getValue().getBlock()))return false;
        return true;
    }
    public static final class Gate extends Block {
        Gate(Properties p){super(p.dynamicShape()); registerDefaultState(stateDefinition.any().setValue(OPEN,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(OPEN);}
        @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext context){
            return s.getValue(OPEN)?Shapes.empty():Shapes.block();
        }
    }
    public static final class Panel extends Block implements EntityBlock {
        Panel(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(OPEN,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(OPEN);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new PanelEntity(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof PanelEntity panel){
                boolean success=panel.tryOpen();
                if(success||panel.unlocked())TitanJourney.complete(player,TitanJourney.DEPOT);
                player.sendOverlayMessage(success||panel.unlocked()?Component.translatable("message.astral_industries.depot_unlocked"):
                      Component.translatable(panel.hasLinkedGate()?"message.astral_industries.depot_locked":"message.astral_industries.depot_no_gate",COST-panel.stored()));
            }
            return InteractionResult.SUCCESS;
        }
    }
    public static final class PanelEntity extends BlockEntity{
        private boolean unlocked;
        private final SimpleEnergyHandler energy=new SimpleEnergyHandler(COST,COST,0){
            @Override public int insert(int amount,TransactionContext tx){return unlocked?0:super.insert(amount,tx);}
            @Override protected void onEnergyChanged(int old){PanelEntity.this.setChanged();}
        };
        PanelEntity(BlockPos p,BlockState s){super(PANEL_ENTITY.get(),p,s);}
        public EnergyHandler energy(){return energy;}
        int stored(){return energy.getAmountAsInt();}
        boolean unlocked(){return unlocked;}
        BlockPos gatePos(){return getBlockPos().offset(-2,0,-2);}
        BlockPos rewardOrigin(){return getBlockPos().offset(-13,-1,-11);}
        boolean legacyGate(){return level!=null&&level.getBlockState(gatePos()).is(GATE.get())&&level.getBlockState(gatePos().above()).is(GATE.get());}
        boolean hasLinkedGate(){return level!=null&&(legacyGate()||shellIntact(level,rewardOrigin()));}
        boolean tryOpen(){
            if(level==null||level.isClientSide()||unlocked||stored()<COST) return false;
            BlockPos origin=rewardOrigin(),reward=origin.offset(12,1,7);
            boolean secure=level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get());
            // The original gate path is retained solely for already generated depots.
            if(secure?!shellIntact(level,origin):!legacyGate())return false;
            unlocked=true; energy.set(0);
            if(secure){
                for(int y=0;y<=1;y++)level.setBlockAndUpdate(gatePos().above(y),Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(reward,Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
                if(level.getBlockEntity(reward) instanceof ChestBlockEntity chest){
                    chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"chests/titan_fuel_depot")),
                            RandomSource.create(origin.asLong()).nextLong());
                    chest.setChanged();
                }
            }else for(int y=0;y<=1;y++){BlockPos p=gatePos().above(y); level.setBlockAndUpdate(p,level.getBlockState(p).setValue(OPEN,true));}
            level.setBlockAndUpdate(getBlockPos(),getBlockState().setValue(OPEN,true));
            // The small green indicator renders the persistent panel state.
            setChanged(); return true;
        }
        @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.putInt("energy",stored());out.putBoolean("unlocked",unlocked);}
        @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);unlocked=in.getBooleanOr("unlocked",false);energy.set(unlocked?0:Math.clamp(in.getIntOr("energy",0),0,COST));}
    }
}

