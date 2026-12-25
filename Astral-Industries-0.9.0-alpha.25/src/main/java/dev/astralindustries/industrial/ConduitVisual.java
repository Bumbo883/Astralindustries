package dev.astralindustries.industrial;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
final class ConduitVisual {
 static final BooleanProperty[] SIDES={BlockStateProperties.DOWN,BlockStateProperties.UP,BlockStateProperties.NORTH,BlockStateProperties.SOUTH,BlockStateProperties.WEST,BlockStateProperties.EAST};
 static BooleanProperty side(Direction d){return SIDES[d.ordinal()];}
 static void register(StateDefinition.Builder<Block,BlockState> b){b.add(SIDES);}
 static BlockState defaults(BlockState s){for(var p:SIDES)s=s.setValue(p,false);return s;}
 static BlockState connect(BlockState s,LevelReader w,BlockPos pos,boolean fluid){
   for(Direction d:Direction.values()){
       BlockPos adj=pos.relative(d);
       if(w instanceof ServerLevel l&&!l.hasChunkAt(adj)){s=s.setValue(side(d),fluid&&s.getValue(FluidPipeBlock.FACING)==d);continue;}
       s=s.setValue(side(d),connected(s,w,pos,d,w.getBlockState(adj),fluid));
   }return s;
 }
 static boolean connected(BlockState s,LevelReader w,BlockPos pos,Direction d,BlockState neighbor,boolean fluid){
   if(fluid && s.getValue(FluidPipeBlock.FACING)==d)return true;
   if(fluid && neighbor.getBlock() instanceof FluidPipeBlock)return neighbor.getValue(FluidPipeBlock.FACING)==d.getOpposite();
   if(!fluid && neighbor.getBlock() instanceof CableBlock)return true;
   if(w instanceof ServerLevel l && l.isLoaded(pos.relative(d)))return fluid?l.getCapability(Capabilities.Fluid.BLOCK,pos.relative(d),d.getOpposite())!=null:l.getCapability(Capabilities.Energy.BLOCK,pos.relative(d),d.getOpposite())!=null;
   return neighbor.hasBlockEntity();
 }
 static VoxelShape shape(BlockState s){
   VoxelShape v=Block.box(5,5,5,11,11,11);
   if(s.getValue(side(Direction.DOWN)))v=Shapes.or(v,Block.box(5,0,5,11,5,11));
   if(s.getValue(side(Direction.UP)))v=Shapes.or(v,Block.box(5,11,5,11,16,11));
   if(s.getValue(side(Direction.NORTH)))v=Shapes.or(v,Block.box(5,5,0,11,11,5));
   if(s.getValue(side(Direction.SOUTH)))v=Shapes.or(v,Block.box(5,5,11,11,11,16));
   if(s.getValue(side(Direction.WEST)))v=Shapes.or(v,Block.box(0,5,5,5,11,11));
   if(s.getValue(side(Direction.EAST)))v=Shapes.or(v,Block.box(11,5,5,16,11,11));
   return v;
 }
 private static final Map<ServerLevel,Map<BlockPos,Long>> END=new WeakHashMap<>();
 static void pulse(ServerLevel w,BlockPos pos,int type){
   var s=w.getBlockState(pos);boolean fluid=s.getBlock() instanceof FluidPipeBlock;
   if(!fluid && !(s.getBlock() instanceof CableBlock))return;
   var map=END.computeIfAbsent(w,k->new HashMap<>());long now=w.getGameTime();
   if(map.size()>1024 && now%200==0)map.entrySet().removeIf(e->e.getValue()<now);
   Long before=map.put(pos.immutable(),now+12);
   var changed=fluid?s.setValue(FluidPipeBlock.FLOW,type):s.setValue(CableBlock.FLOW,true);
   if(before==null||changed!=s)changed=connect(changed,w,pos,fluid);
   if(changed!=s)w.setBlock(pos,changed,Block.UPDATE_CLIENTS);
   if(!fluid&&before==null)w.scheduleTick(pos,s.getBlock(),12);
 }
 static boolean recent(ServerLevel w,BlockPos pos){var m=END.get(w);if(m==null)return false;Long expiry=m.get(pos);if(expiry!=null&&expiry>w.getGameTime())return true;m.remove(pos);return false;}
 static int fluidType(FluidResource f){
   var fluid=f.getFluid();
   if(fluid==OilFluids.STILL.get())return 1;
   if(fluid==PropellantFluids.REFINED_OIL.get())return 2;
   if(fluid==PropellantFluids.ROCKET_FUEL.get())return 3;
   if(fluid==MethaneFluids.STILL.get())return 4;
   if(fluid==PropellantFluids.CRYOGENIC_FUEL.get())return 5;
   return 6;
 }
}

