package dev.astralindustries.moon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
/** Inverted faceted hull wedge: matched bounded collision, separate from Proxima profiles. */
public final class LunarLowerHullBlock extends Block {
 public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
 private final VoxelShape[] shapes=new VoxelShape[4];
 public LunarLowerHullBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));for(int d=0;d<4;d++){var shape=Shapes.empty();for(int i=0;i<8;i++){int z0=i*2,z1=z0+2,lo=16-z1;var part=switch(d){case 1->Block.box(16-z1,lo,0,16-z0,16,16);case 2->Block.box(0,lo,16-z1,16,16,16-z0);case 3->Block.box(z0,lo,0,z1,16,16);default->Block.box(0,lo,z0,16,16,z1);};shape=Shapes.or(shape,part);}shapes[d]=shape;}}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return shapes[switch(s.getValue(FACING)){case EAST->1;case SOUTH->2;case WEST->3;default->0;}];}
}