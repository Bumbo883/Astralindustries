package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Procedural native structures. Build a local blueprint and only write the current virgin chunk.
 * No runtime block replacement, no force-load, no entity or machine duplication. */
public final class EventideFacilityFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    static{TYPES.register("eventide_facility",EventideFacilityFeature::new);}
    public static void register(IEventBus bus){TYPES.register(bus);}
    private EventideFacilityFeature(){super(NoneFeatureConfiguration.CODEC);}
    private static final Map<Integer,Blueprint> BLUEPRINTS=new HashMap<>(); private static final Map<Integer,Blueprint> REFINED=new HashMap<>(); public static synchronized Blueprint refined(int i){return REFINED.computeIfAbsent(i,EventideFacilityFeature::refinedBlueprint); }
    public record Blueprint(Map<BlockPos,BlockState> blocks,Map<BlockPos,Integer> supports){
        public Blueprint{blocks=Map.copyOf(blocks);supports=Map.copyOf(supports);}
    }
    private static final class Builder{
        final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        final Map<BlockPos,Integer> supports=new LinkedHashMap<>();
        void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
        void put(int x,int y,int z,BlockState s){blocks.put(new BlockPos(x,y,z),s);}
        void air(int x,int y,int z){put(x,y,z,Blocks.AIR);}
        void pillar(int x,int y,int z){supports.put(new BlockPos(x,0,z),y);}
        void box(int x0,int y0,int z0,int x1,int y1,int z1,Block b){for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++)put(x,y,z,b);}
        boolean inside(int x,int z,int rx,int rz){double a=Math.abs(x)/(double)rx,b=Math.abs(z)/(double)rz;return a<=1&&b<=1&&a+b<=1.52;}
        boolean edge(int x,int z,int rx,int rz){return !inside(x-1,z,rx,rz)||!inside(x+1,z,rx,rz)||!inside(x,z-1,rx,rz)||!inside(x,z+1,rx,rz);}
        /** Eight-sided shell with stepped curvature and lit, segmented glazing. Entry opens only above water. */
        void capsule(int cx,int cy,int cz,int rx,int rz,Block skin,Block accent,Block window,boolean entry){
            for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)if(inside(x,z,rx,rz)){
                boolean edge=edge(x,z,rx,rz);
                put(cx+x,cy,cz+z,edge?Blocks.POLISHED_DEEPSLATE:Blocks.SMOOTH_STONE);
                if(inside(x,z,rx-1,rz-1))put(cx+x,cy-1,cz+z,Blocks.DEEPSLATE_TILES);
                for(int y=1;y<=4;y++){
                    if(!edge){air(cx+x,cy+y,cz+z);continue;}
                    boolean door=entry&&x>=rx-1&&Math.abs(z)<=1&&y<=3;
                    if(door)air(cx+x,cy+y,cz+z);
                    else if(y==2&&Math.floorMod(x+z,5)!=0)put(cx+x,cy+y,cz+z,window);
                    else if(y==1||y==4)put(cx+x,cy+y,cz+z,accent);
                    else put(cx+x,cy+y,cz+z,skin);
                }
                put(cx+x,cy+5,cz+z,edge?accent:skin);
                if(inside(x,z,rx-2,rz-2))put(cx+x,cy+6,cz+z,skin);
                if(rx>=9&&rz>=6&&inside(x,z,rx-4,rz-3))put(cx+x,cy+7,cz+z,skin);
                if(!edge&&Math.floorMod(x,5)==0&&Math.floorMod(z,4)==0)put(cx+x,cy+5,cz+z,Blocks.SEA_LANTERN);
            }
            for(int x:new int[]{-rx+3,rx-3})for(int z:new int[]{-rz+2,rz-2})if(inside(x,z,rx,rz))pillar(cx+x,cy-2,cz+z);
            pillar(cx,cy-2,cz);
        }
        void ramp(int start,int cy,int z){
            for(int d=0;d<=6;d++)for(int k=-1;k<=1;k++){
                int y=cy-Math.min(3,Math.max(0,d-1));int x=start+d;
                put(x,y,z+k,d>=1&&d<=4?Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST):Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                put(x,y-1,z+k,Blocks.DEEPSLATE_TILES);
                for(int h=1;h<=3;h++)air(x,y+h,z+k);
            }
            for(int x:new int[]{start+1,start+5})for(int k:new int[]{-1,1})pillar(x,cy-5,z+k);
            for(int x:new int[]{start,start+5})for(int k:new int[]{-2,2}){put(x,cy-Math.min(3,Math.max(0,x-start-1)),z+k,Blocks.POLISHED_DEEPSLATE);put(x,cy-Math.min(3,Math.max(0,x-start-1))+1,z+k,Blocks.SEA_LANTERN);}
        }
        void terminal(int i,int y,Block accent){
            // A pressure-resistant interior partition protects the terminal nook from the +X wave.
            for(int z=-3;z<=3;z++)for(int h=1;h<=4;h++)put(-7,y+h,z,h==4?accent:Blocks.POLISHED_DEEPSLATE);
            // Floor marker and a recovery console, reachable from the east without any locked doors.
            for(int z=-1;z<=1;z++)for(int x=-5;x<=-2;x++)put(x,y,z,accent);
            put(-4,y+1,0,EventideContent.TERMINAL.get().defaultBlockState().setValue(EventideTerminalBlock.PART,i));
            for(int z:new int[]{-2,2}){put(-5,y+1,z,Blocks.POLISHED_DEEPSLATE);put(-5,y+2,z,Blocks.SEA_LANTERN);}
        }
        void mast(int x,int y,int z,Block b){
            box(x,y,z,x,y+5,z,b);put(x,y+6,z,Blocks.LIGHTNING_ROD);
            box(x-2,y+4,z,x+2,y+4,z,Blocks.IRON_BARS);box(x,y+4,z-2,x,y+4,z+2,Blocks.IRON_BARS);
            put(x-2,y+4,z,Blocks.SEA_LANTERN);put(x+2,y+4,z,Blocks.SEA_LANTERN);
        }
        void floorStyle(int y,Block main,Block lane,Block edge){
            for(var a:new ArrayList<>(blocks.entrySet())){
                var p=a.getKey();if(p.getY()!=y||!a.getValue().is(Blocks.SMOOTH_STONE))continue;
                int z=Math.abs(p.getZ());put(p.getX(),y,p.getZ(),z==2?edge:z<2?lane:main);
            }
        }
        void overhead(int y,int x0,int x1,int z0,int z1,Block beam){
            for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){var old=blocks.get(new BlockPos(x,y,z));if(old!=null&&old.isAir())put(x,y,z,beam);}
        }
        void bench(int x,int y,int z,Block frame,Block glass){
            for(int dx=-1;dx<=1;dx++){put(x+dx,y,z,frame);put(x+dx,y+1,z,Blocks.SMOOTH_QUARTZ_SLAB);}
            put(x,y+2,z,Blocks.BLACK_CONCRETE);put(x,y+3,z,glass);
        }
        void rack(int x,int y,int z,Block accent){
            put(x,y,z,Blocks.POLISHED_DEEPSLATE);put(x,y+1,z,Blocks.BLACK_CONCRETE);
            put(x,y+2,z,accent);put(x,y+3,z,Blocks.IRON_BARS);
        }
        void terminalBackdrop(int y,Block accent,Block glass){
            for(int z=-2;z<=2;z++){put(-7,y+3,z,accent);put(-7,y+4,z,Blocks.POLISHED_DEEPSLATE);}
            put(-7,y+2,0,glass);put(-7,y+2,-1,Blocks.POLISHED_DEEPSLATE);put(-7,y+2,1,Blocks.POLISHED_DEEPSLATE);
            put(-5,y+3,-2,Blocks.IRON_BARS);put(-5,y+3,2,Blocks.IRON_BARS);
        }
        void machine(int x,int y,int z,Block accent){
            box(x-1,y,z-1,x+1,y,z+1,Blocks.POLISHED_DEEPSLATE);
            put(x,y+1,z,Blocks.BLAST_FURNACE);put(x,y+2,z,accent);
            put(x-1,y+1,z,Blocks.IRON_BLOCK);put(x+1,y+1,z,Blocks.IRON_BLOCK);
        }
    }
    public static synchronized Blueprint blueprint(int kind){
        return BLUEPRINTS.computeIfAbsent(kind,EventideFacilityFeature::build);
    }
    private static Blueprint build(int i){
        Builder b=new Builder();
        switch(i){
            case 0 -> {
                b.capsule(0,0,0,11,8,Blocks.WHITE_CONCRETE,Blocks.CYAN_TERRACOTTA,Blocks.LIGHT_BLUE_STAINED_GLASS,true);
                b.ramp(11,0,0);b.terminal(0,0,Blocks.CYAN_TERRACOTTA);
                b.floorStyle(0,Blocks.SMOOTH_QUARTZ,Blocks.POLISHED_ANDESITE,Blocks.CYAN_TERRACOTTA);
                b.terminalBackdrop(0,Blocks.CYAN_TERRACOTTA,Blocks.LIGHT_BLUE_STAINED_GLASS);
                for(int x:new int[]{-2,3,7})for(int z:new int[]{-5,5})b.bench(x,1,z,Blocks.LIGHT_GRAY_CONCRETE,Blocks.LIGHT_BLUE_STAINED_GLASS);
                b.put(0,1,-3,Blocks.SMOOTH_QUARTZ);b.put(0,2,-3,Blocks.BREWING_STAND);
                b.put(0,1,3,Blocks.SMOOTH_QUARTZ);b.put(0,2,3,Blocks.CAULDRON);
                for(int x:new int[]{-6,6}){b.overhead(4,x,x,-5,5,Blocks.CYAN_TERRACOTTA);b.put(x,4,0,Blocks.SEA_LANTERN);}
                b.put(-3,1,-5,Blocks.LECTERN);b.put(-3,1,5,Blocks.BARREL);
                // Observatory dome above the laboratory hull and a tilted segmented antenna.
                for(int y=8;y<=11;y++){int r=4-(y-8);for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(Math.abs(x)+Math.abs(z)<=r+1)b.put(x,y,z,Blocks.LIGHT_BLUE_STAINED_GLASS);}
                b.mast(0,12,0,Blocks.POLISHED_DEEPSLATE);
                for(int z:new int[]{-6,6}){b.put(-3,7,z,Blocks.SEA_LANTERN);b.put(3,7,z,Blocks.SEA_LANTERN);}
            }
            case 1 -> {
                b.capsule(0,0,0,13,7,Blocks.GRAY_CONCRETE,Blocks.ORANGE_TERRACOTTA,Blocks.GRAY_STAINED_GLASS,true);
                b.ramp(13,0,0);b.terminal(1,0,Blocks.ORANGE_TERRACOTTA);
                b.floorStyle(0,Blocks.DEEPSLATE_TILES,Blocks.POLISHED_DEEPSLATE,Blocks.ORANGE_TERRACOTTA);
                b.terminalBackdrop(0,Blocks.ORANGE_TERRACOTTA,Blocks.ORANGE_STAINED_GLASS);
                for(int x:new int[]{0,4,8})for(int z:new int[]{-4,4}){
                    b.put(x,1,z,Blocks.BLAST_FURNACE);b.put(x,2,z,Blocks.IRON_BLOCK);b.put(x,3,z,Blocks.IRON_BARS);b.put(x,4,z,Blocks.WEATHERED_CUT_COPPER);
                    b.put(x+1,1,z,Blocks.BARREL);b.put(x+1,2,z,Blocks.BARREL);
                }
                for(int x=-4;x<=9;x++){b.put(x,4,-3,Blocks.CUT_COPPER);b.put(x,4,3,Blocks.WEATHERED_COPPER);}
                for(int x:new int[]{-2,5}){b.overhead(4,x,x,-5,5,Blocks.ORANGE_TERRACOTTA);b.put(x,4,0,Blocks.REDSTONE_LAMP);}
                b.put(1,1,-3,Blocks.ANVIL);b.put(7,1,3,Blocks.ANVIL);
                // Offset loading gantry, exposed service ribs, asymmetrical industrial exhaust.
                for(int x:new int[]{-10,8})for(int z:new int[]{-6,6})b.box(x,1,z,x,10,z,Blocks.POLISHED_DEEPSLATE);
                b.box(-10,10,-6,8,10,-6,Blocks.ORANGE_TERRACOTTA);
                b.box(-10,10,6,8,10,6,Blocks.ORANGE_TERRACOTTA);
                b.box(4,10,-6,4,10,6,Blocks.IRON_BLOCK);
                b.box(4,8,0,4,9,0,Blocks.IRON_BARS);
                b.put(4,8,0,Blocks.SEA_LANTERN);
                b.box(-6,7,-3,-4,12,-1,Blocks.DEEPSLATE_TILES);b.box(-5,13,-2,-5,13,-2,Blocks.IRON_BARS);
                for(int x=-12;x<=-9;x++){b.air(x,3,5);b.put(x,2,5,Blocks.WEATHERED_CUT_COPPER);}
            }
            case 2 -> {
                b.capsule(0,-20,0,12,8,Blocks.POLISHED_DEEPSLATE,Blocks.PRISMARINE_BRICKS,Blocks.CYAN_STAINED_GLASS,false);
                b.terminal(2,-20,Blocks.PRISMARINE_BRICKS);
                b.floorStyle(-20,Blocks.DARK_PRISMARINE,Blocks.POLISHED_DEEPSLATE,Blocks.PRISMARINE_BRICKS);
                b.terminalBackdrop(-20,Blocks.PRISMARINE_BRICKS,Blocks.CYAN_STAINED_GLASS);
                for(int x:new int[]{-5,-1,5}){
                    b.put(x,-19,-5,Blocks.POLISHED_DEEPSLATE);b.put(x,-18,-5,Blocks.CYAN_STAINED_GLASS);b.put(x,-17,-5,Blocks.SEA_LANTERN);b.put(x,-16,-5,Blocks.PRISMARINE_BRICKS);
                    b.put(x,-19,-6,Blocks.IRON_BLOCK);b.put(x,-18,-6,Blocks.DARK_PRISMARINE);
                }
                for(int x=-6;x<=7;x++)b.put(x,-16,-4,Blocks.WEATHERED_CUT_COPPER);
                b.rack(-5,-19,5,Blocks.PRISMARINE_BRICKS);b.rack(-3,-19,5,Blocks.PRISMARINE_BRICKS);
                b.put(-1,-19,-3,Blocks.CAULDRON);
                // Dry pressure shaft: sealed side walls, single dry entrance above the ocean.
                for(int y=-19;y<=4;y++)for(int x=3;x<=7;x++)for(int z=-2;z<=2;z++){
                    boolean shell=x==3||x==7||Math.abs(z)==2;
                    if(y==4)b.put(x,y,z,Blocks.POLISHED_DEEPSLATE);
                    else if(shell){
                        if((y>=1&&y<=3&&x==7&&z==0)||(y>=-19&&y<=-17&&x==4&&z==2))b.air(x,y,z);
                        else b.put(x,y,z,(y<0&&Math.floorMod(y,5)==0)?Blocks.CYAN_STAINED_GLASS:Blocks.PRISMARINE_BRICKS);
                    }else b.air(x,y,z);
                }
                for(int y=-19;y<=2;y++)b.put(4,y,0,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.EAST));
                b.put(5,-18,2,Blocks.SEA_LANTERN); // lit side exit; ladder backing remains solid.
                for(int x=4;x<=11;x++)for(int z=-4;z<=4;z++)if(b.inside(x-7,z,4,4)&&!(x>=4&&x<=6&&Math.abs(z)<=1))b.put(x,0,z,Blocks.POLISHED_DEEPSLATE);
                // Safe one-block ladder opening, not an unguarded three-block-wide drop.
                for(int x=4;x<=6;x++)for(int z=-1;z<=1;z++)if(x!=4||z!=0)b.put(x,0,z,Blocks.POLISHED_DEEPSLATE);
                for(int z:new int[]{-1,1})b.put(4,1,z,Blocks.IRON_BARS);
                b.ramp(11,0,0);b.pillar(8,-1,-3);b.pillar(8,-1,3);
                b.mast(6,5,0,Blocks.PRISMARINE_BRICKS);
                for(int z:new int[]{-3,3})b.put(8,1,z,Blocks.SEA_LANTERN);
                // Pressure capsule lighting on the external shell.
                for(int x:new int[]{-8,0,8})for(int z:new int[]{-6,6})b.put(x,-17,z,Blocks.SEA_LANTERN);
            }
            case 3 -> {
                b.capsule(0,0,0,15,6,Blocks.LIGHT_GRAY_CONCRETE,Blocks.WEATHERED_CUT_COPPER,Blocks.GRAY_STAINED_GLASS,true);
                b.ramp(15,0,0);b.terminal(3,0,Blocks.WEATHERED_CUT_COPPER);
                b.floorStyle(0,Blocks.POLISHED_DEEPSLATE,Blocks.POLISHED_ANDESITE,Blocks.WEATHERED_CUT_COPPER);
                b.terminalBackdrop(0,Blocks.WEATHERED_CUT_COPPER,Blocks.GRAY_STAINED_GLASS);
                for(int x:new int[]{0,5,9})for(int z:new int[]{-3,3}){b.put(x,1,z,Blocks.BARREL);b.put(x,2,z,Blocks.WEATHERED_COPPER);}
                for(int x:new int[]{-5,2,8}){b.overhead(4,x,x,-4,4,Blocks.IRON_BLOCK);b.put(x,4,0,Blocks.REDSTONE_LAMP);}
                b.bench(10,1,-3,Blocks.POLISHED_DEEPSLATE,Blocks.GRAY_STAINED_GLASS);
                b.put(-2,1,-4,Blocks.IRON_BARS);b.put(-1,1,4,Blocks.WEATHERED_CUT_COPPER);
                // Damaged propulsion nacelles and tapered tail; wreck silhouette rather than another station.
                for(int z:new int[]{-7,7}){
                    for(int x=-13;x<=-3;x++)for(int y=-1;y<=3;y++)if(Math.abs(y-1)+Math.abs(z)==7||y==0||y==2)b.put(x,y,z,Blocks.WEATHERED_COPPER);
                    for(int x=-14;x<=-8;x++)b.put(x,3,z,Blocks.CUT_COPPER);
                }
                for(int x=-16;x<=-10;x++)for(int y=5;y<=9+(x+16)/3;y++)b.put(x,y,0,Blocks.LIGHT_GRAY_CONCRETE);
                b.box(-16,6,-3,-13,6,3,Blocks.WEATHERED_CUT_COPPER);
                for(int x=-12;x<=-9;x++)for(int y=2;y<=4;y++)b.air(x,y,5);
                for(int x=-12;x<=-9;x++)b.put(x,1,5,Blocks.COPPER_BLOCK);
                b.mast(5,7,-2,Blocks.DEEPSLATE_TILES);
            }
            case 4 -> {
                b.capsule(0,0,0,10,8,Blocks.SMOOTH_QUARTZ,Blocks.PURPLE_TERRACOTTA,Blocks.BLUE_STAINED_GLASS,true);
                b.ramp(10,0,0);b.terminal(4,0,Blocks.PURPLE_TERRACOTTA);
                b.floorStyle(0,Blocks.SMOOTH_QUARTZ,Blocks.POLISHED_DEEPSLATE,Blocks.PURPLE_TERRACOTTA);
                b.terminalBackdrop(0,Blocks.PURPLE_TERRACOTTA,Blocks.PURPLE_STAINED_GLASS);
                for(int x=-4;x<=6;x++)for(int z:new int[]{-5,5}){b.put(x,1,z,Blocks.BOOKSHELF);b.put(x,2,z,Blocks.BOOKSHELF);b.put(x,3,z,Blocks.CHISELED_BOOKSHELF);}
                for(int x:new int[]{1,5})for(int z:new int[]{-3,3}){b.put(x,1,z,Blocks.POLISHED_DEEPSLATE);b.put(x,2,z,Blocks.LECTERN);}
                for(int x:new int[]{-2,4}){b.overhead(4,x,x,-4,4,Blocks.PURPLE_TERRACOTTA);b.put(x,4,0,Blocks.SEA_LANTERN);}
                b.rack(-5,1,-4,Blocks.PURPLE_STAINED_GLASS);b.rack(-5,1,4,Blocks.PURPLE_STAINED_GLASS);
                // Two faceted raised archive drums, bridged by an antenna spine.
                for(int cx:new int[]{-5,5})for(int y=7;y<=13;y++)for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)if(b.inside(x,z,4,4)){
                    if(y==7||y==13||b.edge(x,z,4,4))b.put(cx+x,y,z,y==7||y==13?Blocks.PURPLE_TERRACOTTA:Blocks.BLUE_STAINED_GLASS);
                }
                b.box(-5,14,0,5,14,0,Blocks.POLISHED_DEEPSLATE);b.mast(0,15,0,Blocks.PURPLE_TERRACOTTA);
            }
            default -> throw new IllegalArgumentException("site");
        }
        return new Blueprint(b.blocks,b.supports);
    }
    /** v2 only. Legacy plan records retain the exact original blueprint for partial generation. */
    private static Blueprint refinedBlueprint(int i){
        Blueprint old=blueprint(i);
        Builder b=new Builder();b.blocks.putAll(old.blocks());b.supports.putAll(old.supports());
        var lunar=dev.astralindustries.moon.LunarDecor.HULL.get();
        var trim=dev.astralindustries.moon.LunarDecor.TRIM.get();
        var ceramic=dev.astralindustries.europa.EuropaDecor.HULL.get();
        var frame=dev.astralindustries.europa.EuropaDecor.FRAME.get();
        var xeno=dev.astralindustries.proxima.ProximaDecor.XENO_WALL.get();
        var vault=dev.astralindustries.proxima.ProximaDecor.VAULT_PANEL.get();
        var lamp=dev.astralindustries.moon.LunarDecor.CEILING_LIGHT.get();
        var amber=dev.astralindustries.europa.EuropaDecor.LIGHT.get();
        var pane=dev.astralindustries.europa.EuropaDecor.GLASS.get();
        var slope=dev.astralindustries.europa.EuropaDecor.SLOPE.get();
        var shipSlope=dev.astralindustries.moon.LunarDecor.HULL_SLOPE.get();
        var primary=switch(i){case 0,4->ceramic;case 1->lunar;case 2->frame;default->xeno;};
        var secondary=switch(i){case 0,2->frame;case 1,3->trim;default->vault;};
        int floor=i==2?-20:0;
        // Use existing original Astral panel/cabinet/console assets, not free functional machines.
        for(var e:new ArrayList<>(b.blocks.entrySet())){
            var p=e.getKey();var s=e.getValue();var q=s.getBlock();Block next=null;
            if(q==Blocks.WHITE_CONCRETE||q==Blocks.GRAY_CONCRETE||q==Blocks.LIGHT_GRAY_CONCRETE||q==Blocks.SMOOTH_QUARTZ||q==Blocks.SMOOTH_STONE)next=primary;
            else if(q==Blocks.DEEPSLATE_TILES||q==Blocks.POLISHED_ANDESITE||q==Blocks.IRON_BLOCK||q==Blocks.CUT_COPPER||q==Blocks.WEATHERED_COPPER||q==Blocks.WEATHERED_CUT_COPPER||q==Blocks.COPPER_BLOCK)next=secondary;
            else if(q==Blocks.PRISMARINE_BRICKS||q==Blocks.DARK_PRISMARINE)next=frame;
            else if(q==Blocks.LIGHT_BLUE_STAINED_GLASS||q==Blocks.CYAN_STAINED_GLASS||q==Blocks.GRAY_STAINED_GLASS||q==Blocks.BLUE_STAINED_GLASS)next=pane;
            else if(q==Blocks.SEA_LANTERN)next=(i==1||i==3)?amber:lamp;
            else if(q==Blocks.BARREL||q==Blocks.BOOKSHELF||q==Blocks.CHISELED_BOOKSHELF)next=dev.astralindustries.moon.LunarDecor.SUPPLY_LOCKER.get();
            else if(q==Blocks.BLAST_FURNACE)next=dev.astralindustries.europa.EuropaDecor.CORING_MOTOR.get();
            else if(q==Blocks.BLACK_CONCRETE)next=dev.astralindustries.europa.EuropaDecor.CRYO_CONSOLE.get();
            else if(q==Blocks.BREWING_STAND||q==Blocks.CAULDRON)next=dev.astralindustries.europa.EuropaDecor.SAMPLE_CAPSULE.get();
            else if(q==Blocks.LECTERN)next=dev.astralindustries.moon.LunarDecor.CONSOLE.get();
            else if(q==Blocks.REDSTONE_LAMP)next=amber;
            if(next!=null)b.put(p.getX(),p.getY(),p.getZ(),next);
        }
        int rx=switch(i){case 0->11;case 1->13;case 2->12;case 3->15;default->10;};
        int rz=switch(i){case 0,2,4->8;case 1->7;default->6;};
        // Rounded outward skirt/shoulder profiles, on top of solid existing shell (no gaps in pressure hull).
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++)if(b.inside(x,z,rx,rz)&&b.edge(x,z,rx,rz)){
            Direction out=Math.abs(x)/(double)rx>Math.abs(z)/(double)rz?(x<0?Direction.WEST:Direction.EAST):(z<0?Direction.NORTH:Direction.SOUTH);
            if(i!=2&&x>=rx-1&&Math.abs(z)<=2)continue;
            var s=(i==3?shipSlope:slope).defaultBlockState().setValue(dev.astralindustries.proxima.OutpostProfileBlock.FACING,out.getOpposite());
            b.put(x,floor+6,z,s);
            if(Math.floorMod(x+z,4)==0)b.put(x,floor+3,z,secondary);
        }
        switch(i){
            case 0 -> {
                // Wide glass observatory lens, raised dish and curved support ring; original roof remains sealed.
                b.blocks.entrySet().removeIf(e->e.getKey().getY()>=8);
                for(int y=8;y<=14;y++){int r=(int)Math.ceil(6.8*Math.sqrt(Math.max(0,1-Math.pow((y-8)/7.0,2))));
                    for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(x*x+z*z<=r*r){
                        boolean ring=y==8||y==14||Math.abs(x)==r||Math.abs(z)==r||Math.floorMod(x+z,7)==0;
                        b.put(x,y,z,ring?frame:pane);
                    }
                }
                b.put(0,15,0,trim);b.put(0,16,0,dev.astralindustries.moon.LunarDecor.DISH.get());b.put(0,17,0,Blocks.LIGHTNING_ROD);
                for(int z:new int[]{-6,6})for(int x:new int[]{-7,7})b.put(x,7,z,amber);
            }
            case 1 -> {
                // Tubular process vessels and open service frame, asymmetrically broken gantry.
                for(int cx:new int[]{-7,4})for(int y=7;y<=12;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(x*x+z*z<=4){
                    int zz=z+(cx<0?-3:3);b.put(cx+x,y,zz, y==8||y==11?secondary:frame);
                }
                for(int x=-10;x<=8;x++)for(int z:new int[]{-6,6})if(x!=1&&x!=2)b.put(x,10,z,dev.astralindustries.moon.LunarDecor.MINING_TRUSS.get());
                for(int z=-5;z<=5;z++)b.put(4,10,z,trim);
                for(int y=11;y<=15;y++)b.put(-10,y,-6,dev.astralindustries.moon.LunarDecor.MINING_TRUSS.get());
                b.put(-10,16,-6,amber);
            }
            case 2 -> {
                // Curved pressure ribs around the capsule and a narrower-looking shaft.
                for(int x:new int[]{-8,-3,2,8})for(int z=-7;z<=7;z++)if(b.inside(x,z,12,8)){
                    b.put(x,-13,z,frame);if(Math.abs(z)>=5)b.put(x,-14,z,slope.defaultBlockState().setValue(dev.astralindustries.proxima.OutpostProfileBlock.FACING,z<0?Direction.SOUTH:Direction.NORTH));
                }
                for(int y=-17;y<=3;y+=5)for(int z:new int[]{-3,3})for(int x=3;x<=7;x++)b.put(x,y,z,trim);
                // The shaft entrance x7,z0 and the dry lower side exit remain untouched.
                for(int y=5;y<=9;y++)b.put(6,y,0,frame);b.put(6,10,0,dev.astralindustries.moon.LunarDecor.DISH.get());
            }
            case 3 -> {
                // Tapered bow, sloped underside, propulsion nacelles and a broken swept fin.
                for(int x=-23;x<=-16;x++){int width=Math.max(1,(x+24)/2);for(int z=-width;z<=width;z++)for(int y=0;y<=3+(x+23)/3;y++)
                    b.put(x,y,z,(Math.abs(z)==width&&y>=2)?shipSlope.defaultBlockState().setValue(dev.astralindustries.proxima.OutpostProfileBlock.FACING,z<0?Direction.SOUTH:Direction.NORTH):lunar.defaultBlockState());}
                for(int z:new int[]{-8,8})for(int x=4;x<=13;x++)for(int yy=-1;yy<=3;yy++)for(int d=-2;d<=2;d++)if(d*d+(yy-1)*(yy-1)<=4)b.put(x,yy,z+d,x>=12?amber:secondary);
                for(int x=-5;x<=8;x++)for(int z=7;z<=11-(x+5)/4;z++)b.put(x,2,z,x%3==0?trim:lunar);
                for(int x=-5;x<=3;x++)for(int z=-9;z<=-7;z++)b.put(x,2,z,trim);
                for(int y=7;y<=12;y++)b.put(-12,y,0,shipSlope.defaultBlockState().setValue(dev.astralindustries.proxima.OutpostProfileBlock.FACING,Direction.EAST));
            }
            case 4 -> {
                // Independent raised data pods with tapered shoulders and darker photovoltaic spine.
                b.blocks.entrySet().removeIf(e->e.getKey().getY()>=7);
                for(int cx:new int[]{-5,5})for(int y=7;y<=15;y++){int r=y<=8||y>=14?3:4;
                    for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(x*x+z*z<=r*r+1){
                        b.put(cx+x,y,z,(y==7||y==8||y>=14||x==0&&z==r)?vault:(y%3==0?trim:pane));
                    }
                }
                b.box(-5,11,-1,5,12,1,frame);b.box(-4,13,0,4,13,0,vault);
                b.mast(0,16,0,trim);
            }
        }
        return new Blueprint(b.blocks,b.supports);
    }

    private static final Map<Integer,Blueprint> FLOWERS=new HashMap<>();
    public static BlockPos sunflowerPosition(int i){return switch(i){
        case 0 -> new BlockPos(1,2,3);
        case 1 -> new BlockPos(1,3,4);
        case 2 -> new BlockPos(-2,-18,-3);
        case 3 -> new BlockPos(0,3,3);
        case 4 -> new BlockPos(2,2,3);
        default -> throw new IllegalArgumentException("site");
    };}
    public static synchronized Blueprint flowered(int i){
        return FLOWERS.computeIfAbsent(i,k->{
            var old=refined(k);Builder b=new Builder();b.blocks.putAll(old.blocks());b.supports.putAll(old.supports());
            var pos=sunflowerPosition(k);var prior=b.blocks.get(pos);
            if(prior!=null&&!prior.isAir())throw new IllegalStateException("Sunflower would overwrite "+prior);
            // A small matching plinth beside the console, away from the expedition path.
            if(k==0||k==2||k==4)b.put(pos.getX(),pos.getY()-1,pos.getZ(),k==2?dev.astralindustries.europa.EuropaDecor.FRAME.get():dev.astralindustries.europa.EuropaDecor.HULL.get());
            b.put(pos.getX(),pos.getY(),pos.getZ(),EventideContent.SUNFLOWER.get());return new Blueprint(b.blocks,b.supports);
        });
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var w=c.level();var l=w.getLevel();if(FlightSite.at(l)!=FlightSite.EVENTIDE)return false;
        var sites=EventideFacilityPlan.sites(l);if(sites.size()!=5)return false;
        int x0=c.origin().getX()&~15,z0=c.origin().getZ()&~15;boolean changed=false;
        for(int i=0;i<5;i++){
            var center=sites.get(i);if(x0>center.getX()+24||x0+15<center.getX()-24||z0>center.getZ()+24||z0+15<center.getZ()-24)continue;
            var shape=EventideFacilityPlan.sunflowers(l)?flowered(i):EventideFacilityPlan.refined(l)?refined(i):blueprint(i);
            for(var a:shape.supports().entrySet()){
                int x=center.getX()+a.getKey().getX(),z=center.getZ()+a.getKey().getZ();
                if(x<x0||x>x0+15||z<z0||z>z0+15)continue;
                int floor=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
                for(int y=floor+1;y<=center.getY()+a.getValue();y++)w.setBlock(new BlockPos(x,y,z),Blocks.POLISHED_DEEPSLATE.defaultBlockState(),2);
            }
            for(var a:shape.blocks().entrySet()){
                var p=center.offset(a.getKey());if(p.getX()<x0||p.getX()>x0+15||p.getZ()<z0||p.getZ()>z0+15)continue;
                w.setBlock(p,a.getValue(),2);changed=true;
            }
        }
        return changed;
    }
}