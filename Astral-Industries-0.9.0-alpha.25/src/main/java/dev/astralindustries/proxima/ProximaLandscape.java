package dev.astralindustries.proxima;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bounded native surface and cave decoration. Only touches current generation chunk;
 * does not carve existing worlds or overwrite minerals. Anomaly fields mark native stone for synchronized, localized pulse. */
public final class ProximaLandscape extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> TYPES=DeferredRegister.create(Registries.FEATURE,AstralIndustries.MOD_ID);
    static {TYPES.register("proxima_landscape",ProximaLandscape::new);}
    public static void register(IEventBus bus){TYPES.register(bus);}
    private ProximaLandscape(){super(NoneFeatureConfiguration.CODEC);}
    static boolean base(BlockState s){return s.is(Blocks.BLACKSTONE)||s.is(Blocks.PURPLE_TERRACOTTA);}
    static boolean forest(WorldGenLevel w,BlockPos p){
        return w.getBiome(p).unwrapKey().map(k->k.identifier().equals(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_crystal_fields"))).orElse(false);
    }
    static long mix(long seed,int x,int z){long n=seed^((long)x*341873128712L)^((long)z*132897987541L);n^=n>>>33;n*=0xff51afd7ed558ccdL;n^=n>>>33;return n;}
    static int mod(long n,int v){return (int)Math.floorMod(n,(long)v);}
    static boolean landing(int x,int z){return Math.abs((long)x)<96&&Math.abs((long)z)<96;}
    static double field(long seed,int x,int z){
        int gx=Math.floorDiv(x,128),gz=Math.floorDiv(z,128);
        long h=mix(seed^0x50524f58494d414cL,gx,gz);
        if(mod(h,3)!=0)return Double.MAX_VALUE;
        int ax=gx*128+44+mod(h>>>8,40),az=gz*128+44+mod(h>>>20,40);
        return Math.hypot(x-ax,z-az);
    }
    static boolean crystal(WorldGenLevel w,BlockPos p,int height){
        if(p.getY()+height>=w.getMaxY())return false;
        for(int y=0;y<height;y++)if(!w.getBlockState(p.above(y)).isAir())return false;
        var b=ProximaDecor.CRYSTAL.get();
        if(height==1){w.setBlock(p,b.defaultBlockState(),2);return true;}
        for(int y=0;y<height;y++)w.setBlock(p.above(y),b.defaultBlockState().setValue(ProximaDecor.CrystalBlock.FORM,y==height-1?2:y==0&&height<=3?0:1),2);
        return true;
    }
    static boolean host(BlockState s){return base(s)||s.is(ProximaDecor.REGOLITH.get())||s.is(ProximaDecor.EXOROCK.get())||s.is(ProximaDecor.LUMINESCENT.get());}
    public static BlockPos cavernCenter(long seed,int rx,int rz){
        long h=mix(seed^0x50524f5843415645L,rx,rz);
        if(mod(h,3)==0)return null;
        return new BlockPos(rx*96+30+mod(h>>>8,36),30+mod(h>>>28,9),rz*96+30+mod(h>>>20,36));
    }
    static boolean grow(WorldGenLevel w,BlockPos rock,net.minecraft.core.Direction towardAir){
        BlockPos p=rock.relative(towardAir);
        if((p.getX()>>4)!=(rock.getX()>>4)||(p.getZ()>>4)!=(rock.getZ()>>4))return false;
        var before=w.getBlockState(p);var b=ProximaDecor.LUMINESCENT.get();
        if(!before.isAir()&&!before.is(b))return false;
        if(!net.minecraft.world.level.block.MultifaceBlock.canAttachTo(w,p,towardAir.getOpposite()))return false;
        var state=before.is(b)?before:b.defaultBlockState();
        w.setBlock(p,state.setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(towardAir.getOpposite()),true),2);
        return true;
    }
    static int hang(WorldGenLevel w,BlockPos ceiling,long h){
        var b=ProximaDecor.LUMINESCENT.get();var root=ceiling.below();
        if(!net.minecraft.world.level.block.MultifaceBlock.canAttachTo(w,root,net.minecraft.core.Direction.UP))return 0;
        int desired=1+mod(h>>>17,5),length=0;
        for(int i=0;i<desired;i++){var q=root.below(i);if(!w.getBlockState(q).isAir()||q.getY()<=w.getMinY())break;length++;}
        for(int i=0;i<length;i++){int form=length==1?4:i==0?1:i==length-1?3:2;
            w.setBlock(root.below(i),b.defaultBlockState().setValue(LuminescentVineBlock.HANG,form),2);}
        return length;
    }

    static int[] DX={0,1,-1,0,0}, DZ={0,0,0,1,-1};
    static BlockPos move(BlockPos p,int d){ return p.offset(DX[d],1,DZ[d]); }
    static boolean fits(WorldGenLevel w,BlockPos p,BlockPos origin,java.util.Map<BlockPos,Integer> cells){
        return (p.getX()>>4)==(origin.getX()>>4)&&(p.getZ()>>4)==(origin.getZ()>>4)
            &&p.getY()<w.getMaxY()&&forest(w,p)&&w.getBlockState(p).isAir()&&!cells.containsKey(p);
    }
    /** Seeded organic growth, varying trunk, branch count and facing per formation. */
    static boolean tower(WorldGenLevel w,BlockPos root,int height){
        var rng=RandomSource.create(mix(w.getSeed()^0x4352595354414cL,root.getX(),root.getZ()));
        var cells=new java.util.LinkedHashMap<BlockPos,Integer>();
        var path=new java.util.ArrayList<BlockPos>();var incoming=new java.util.ArrayList<Integer>();var outgoing=new java.util.ArrayList<Integer>();
        var p=root;int in=0;int style=rng.nextInt(5);int lean=1+rng.nextInt(4);int branches=1+rng.nextInt(6);
        for(int y=0;y<height;y++){
            if(!fits(w,p,root,cells))return false;
            path.add(p);incoming.add(in);
            if(y==height-1){cells.put(p,143+in);outgoing.add(0);break;}
            int out=0;
            if(y>=1&&style!=0&&rng.nextInt(100)<(style==1?27:style==2?42:58)){
                out=(style==2&&rng.nextInt(3)!=0)?lean:1+rng.nextInt(4);
                var q=move(p,out);
                if(Math.abs(q.getX()-root.getX())>3||Math.abs(q.getZ()-root.getZ())>3||!fits(w,q,root,cells))out=0;
            }
            outgoing.add(out);cells.put(p,(y==0?190:y==height-2?315:18)+(in*5+out)*5);p=move(p,out);in=out;
        }
        for(int k=0;k<branches&&height>=3;k++){
            int idx=1+rng.nextInt(height-2);var parent=path.get(idx);
            int incomingDir=incoming.get(idx), outgoingDir=outgoing.get(idx);
            int trunkBase=idx==height-2?315:18;if((cells.get(parent)-trunkBase)%5!=0)continue;
            int d=1+rng.nextInt(4);int type=rng.nextInt(4); // short ascending, descending tips, or longer rising arms
            var q=parent.offset(DX[d],0,DZ[d]); if(!fits(w,q,root,cells))continue;
            var arm=new java.util.LinkedHashMap<BlockPos,Integer>();
            int start=178+(d-1)*3+(type==2?2:type==0?0:1);arm.put(q,start);
            if(type==1||type==3){
                int length=2+rng.nextInt(3);int a=0;var next=q.above();boolean valid=true;
                for(int j=0;j<length;j++){
                    if(!fits(w,next,root,cells)||arm.containsKey(next)){valid=false;break;}
                    if(j==length-1){arm.put(next,173+a);break;}
                    int o=rng.nextBoolean()?d:1+rng.nextInt(4);
                    var follow=move(next,o);
                    if(!fits(w,follow,root,cells)||arm.containsKey(follow))o=0;
                    arm.put(next,148+a*5+o);next=move(next,o);a=o;
                }
                if(!valid)continue;
            }
            cells.put(parent,trunkBase+(incomingDir*5+outgoingDir)*5+d);cells.putAll(arm);
        }
        // A tree without an arm is not a tree. Seek a short, valid side shard if the random
        // attempts collided; if no safe arm fits, skip this formation rather than cross a biome.
        if(cells.size()==path.size()){
            boolean attached=false; int offset=rng.nextInt(4);
            for(int idx=1;idx<height-1&&!attached;idx++){
                var parent=path.get(idx);
                for(int k=0;k<4;k++){
                    int d=1+(offset+k)%4;var q=parent.offset(DX[d],0,DZ[d]);
                    if(!fits(w,q,root,cells))continue;
                    int trunkBase=idx==height-2?315:18;
                    cells.put(parent,trunkBase+(incoming.get(idx)*5+outgoing.get(idx))*5+d);
                    cells.put(q,178+(d-1)*3+(rng.nextBoolean()?0:2));
                    attached=true;break;
                }
            }
            if(!attached)return false;
        }
        var b=ProximaDecor.CRYSTAL.get();for(var e:cells.entrySet())w.setBlock(e.getKey(),b.defaultBlockState().setValue(ProximaDecor.CrystalBlock.FORM,e.getValue()),2);
        return true;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var w=c.level(); if(FlightSite.at(w.getLevel())!=FlightSite.PROXIMA_B)return false;
        int x0=c.origin().getX()&~15,z0=c.origin().getZ()&~15;
        long seed=w.getSeed();boolean changed=false;
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
            int x=x0+dx,z=z0+dz;
            int y=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
            if(y<=w.getMinY()+2||y+10>=w.getMaxY())continue;
            BlockPos p=new BlockPos(x,y,z);if(!base(w.getBlockState(p))||!w.getBlockState(p.above()).isAir())continue;
            boolean f=forest(w,p); long h=mix(seed,x,z);
            // Contiguous red bands and dark patches. Preserve every non-host block including all ores.
            double band=Math.sin(x/18.0+z/37.0)+0.7*Math.sin(z/14.0-x/42.0);
            Block b=band>0.48?(band>1.0?ProximaDecor.REGOLITH.get():ProximaDecor.EXOROCK.get()):Blocks.BLACKSTONE;
            double d=field(seed,x,z);
            if(!landing(x,z)&&d<12&&(d<3||Math.abs(d-9)<1.8||mod(h,6)==0))b=ProximaDecor.GRAVITIC_STONE.get();
            w.setBlock(p,b==ProximaDecor.GRAVITIC_STONE.get()?ProximaDecor.GRAVITIC_STONE.get().nativeState():b.defaultBlockState(),2);changed=true;
            if(b==ProximaDecor.EXOROCK.get()&&band>0.45){
               BlockPos q=p.below();if(w.getBlockState(q).is(Blocks.BLACKSTONE))w.setBlock(q,b.defaultBlockState(),2);
            }
            if(landing(x,z))continue;
            if(d<12&&Math.abs(d-9)<1.4&&mod(h,13)==0){
               for(int i=1;i<=2+mod(h>>>12,3);i++){var q=p.above(i);if(!w.getBlockState(q).isAir())break;w.setBlock(q,ProximaDecor.GRAVITIC_STONE.get().nativeState(),2);}
            }else if(d>=12&&f&&mod(h,48)==0){
               grow(w,p,net.minecraft.core.Direction.UP);
            }
        }
        // Plant in a second pass, after the surface material has been selected for every column.
        // Only branched crystalline trees in the forest; no standalone decorative clusters on the surface.
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
            int x=x0+dx,z=z0+dz;if(landing(x,z)||field(seed,x,z)<12)continue;
            int y=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
            var p=new BlockPos(x,y,z);if(!host(w.getBlockState(p))||!w.getBlockState(p.above()).isAir())continue;
            long h=mix(seed,x,z);boolean f=forest(w,p);
            double patch=Math.sin(x/16.0)+Math.sin(z/21.0);
            if(f&&patch>-0.45&&dx>=3&&dx<=12&&dz>=3&&dz<=12&&mod(h,42)==0){
                int height=7+mod(h>>>8,6);
                if(tower(w,p.above(),height)){
                    changed=true;
                }
            }else if(f&&mod(h,patch>-0.45?42:105)==0){
                if(mod(h>>>12,3)!=0&&tower(w,p.above(),3+mod(h>>>19,4)))changed=true;
            }
        }
        // Coherent, optional underground chambers in newly generated chunks. Every edit remains inside
        // the current chunk, only natural blackstone is excavated; existing ores are left intact.
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
            int x=x0+dx,z=z0+dz;if(landing(x,z))continue;
            var center=cavernCenter(seed,Math.floorDiv(x,96),Math.floorDiv(z,96));if(center==null)continue;
            double u=(x-center.getX())/17.0,v=(z-center.getZ())/13.0;
            double d=u*u+v*v;if(d>=1)continue;
            int height=(int)Math.floor(7*Math.sqrt(1-d));
            if(height<2||w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1<center.getY()+height+9)continue;
            int lo=center.getY()-height,hi=center.getY()+height;
            int keepBottom=lo,keepTop=hi;for(int y=lo+1;y<hi;y++){var s=w.getBlockState(new BlockPos(x,y,z));if(!s.isAir()&&!s.is(Blocks.BLACKSTONE)){if(y<center.getY())keepBottom=Math.max(keepBottom,y);else keepTop=Math.min(keepTop,y);}}for(int y=keepBottom+1;y<keepTop;y++){var p=new BlockPos(x,y,z);if(w.getBlockState(p).is(Blocks.BLACKSTONE)){w.setBlock(p,Blocks.AIR.defaultBlockState(),2);changed=true;}}
            long h=mix(seed^0x4c554d494e4553L,x,z);
            var floor=new BlockPos(x,lo,z);var ceiling=new BlockPos(x,hi,z);
            if(w.getBlockState(floor).is(Blocks.BLACKSTONE)&&w.getBlockState(floor.above()).isAir()){
                if(mod(h>>>18,37)==0){w.setBlock(floor.above(),ProximaResources.RESONANT_CLUSTER.get().defaultBlockState(),2);changed=true;}else if(mod(h,12)==0)grow(w,floor,net.minecraft.core.Direction.UP);
                // Underground crystals are exclusively the collectible resonant resource. Only crystalline trees remain in the forest on the surface.
            }
            if(w.getBlockState(ceiling).is(Blocks.BLACKSTONE)&&w.getBlockState(ceiling.below()).isAir()&&mod(h>>>12,11)==0)
                hang(w,ceiling,h);
        }
        // Bounded cave sample per chunk: expose luminous non-resource stone and short crystal clusters
        // only at existing natural walls. No cave excavation and no replacement of ores or bedrock.
        var rng=RandomSource.create(mix(seed^0x43415645534c4947L,x0,z0));
        for(int i=0;i<70;i++){
            int x=x0+rng.nextInt(16),z=z0+rng.nextInt(16);
            int top=w.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-12;
            if(top<12)continue;
            int y=8+rng.nextInt(top-7);
            for(int k=0;k<12&&y+k<top;k++){
               var p=new BlockPos(x,y+k,z);
               if(w.getBlockState(p).is(Blocks.BLACKSTONE)&&w.getBlockState(p.above()).isAir()){
                   // Stable 50% floor-only thinning; no new RNG calls, wall/ceiling flora unchanged. 
                   if(mod(mix(seed ^ 0x47524f554e44434cL ^ p.getY(),x,z),2)==0)grow(w,p,net.minecraft.core.Direction.UP);
                   rng.nextInt(3); // preserve later cave sample sequence
                   changed=true;break;
               }
               if(w.getBlockState(p).is(Blocks.BLACKSTONE)&&(w.getBlockState(p.below()).isAir()||w.getBlockState(p.north()).isAir()||w.getBlockState(p.south()).isAir()||w.getBlockState(p.east()).isAir()||w.getBlockState(p.west()).isAir())){
                   for(var dir:net.minecraft.core.Direction.values()){if(dir==net.minecraft.core.Direction.DOWN&&hang(w,p,mix(seed,x,z))>0){changed=true;break;}if(grow(w,p,dir)){changed=true;break;}}break;
               }
            }
        }
        return changed;
    }
}
