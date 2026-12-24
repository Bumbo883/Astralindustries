package dev.astralindustries.proxima;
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

/** Single-block decorative profiles; native shape deliberately remains bounded to its block. */
public final class OutpostProfileBlock extends Block {
    public enum Profile { CORNER, SLOPE, ANTENNA, LAMP, DISPLAY, BENCH, PORTAL, LOCKER, SAMPLE, SEAT }
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private final Profile profile;
    private final VoxelShape[] shapes=new VoxelShape[4];
    public OutpostProfileBlock(Properties p,Profile profile){
        super(p);this.profile=profile;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        for(int d=0;d<4;d++){
            var shape=Shapes.empty();
            if(profile==Profile.ANTENNA)shape=Block.box(3,0,3,13,16,13);
            else if(profile==Profile.LAMP)shape=rotated(2,5,10,14,11,16,d);
            else if(profile==Profile.DISPLAY)shape=rotated(0,0,10,16,16,16,d);
            else if(profile==Profile.PORTAL)shape=Block.box(0,0,0,16,16,16);
            else if(profile==Profile.LOCKER)shape=rotated(1,0,3,15,16,16,d);
            else if(profile==Profile.SAMPLE)shape=Shapes.or(rotated(2,0,4,14,7,14,d),rotated(1,7,3,15,16,15,d));
            else if(profile==Profile.SEAT)shape=Shapes.or(rotated(3,0,3,13,7,13,d),rotated(2,7,3,14,10,13,d),rotated(2,10,11,14,16,14,d));
            else if(profile==Profile.BENCH)shape=Shapes.or(rotated(0,0,5,16,13,16,d),rotated(0,13,1,16,16,16,d));
            else for(int i=0;i<8;i++){
                double z0=i*2,z1=z0+2;
                if(profile==Profile.CORNER)shape=Shapes.or(shape,rotated(16-z1,0,z0,16,16,z1,d));
                else shape=Shapes.or(shape,rotated(0,0,z0,16,z1,z1,d));
            }
            shapes[d]=shape;
        }
    }
    private static VoxelShape rotated(double x0,double y0,double z0,double x1,double y1,double z1,int d){
        return switch(d){case 1->Block.box(16-z1,y0,x0,16-z0,y1,x1);case 2->Block.box(16-x1,y0,16-z1,16-x0,y1,16-z0);case 3->Block.box(z0,y0,16-x1,z1,y1,16-x0);default->Block.box(x0,y0,z0,x1,y1,z1);};
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return shapes[switch(s.getValue(FACING)){case EAST->1;case SOUTH->2;case WEST->3;default->0;}];}
}
