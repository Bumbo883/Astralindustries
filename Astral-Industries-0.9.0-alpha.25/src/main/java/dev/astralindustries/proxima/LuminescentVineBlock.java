package dev.astralindustries.proxima;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An attached, non-spreading luminous plant. 0 is a surface growth; 1 root, 2 stem,
 * 3 terminal, 4 single hanging plant. Hanging shoots need a continuous ceiling support. */
public final class LuminescentVineBlock extends MultifaceBlock {
    public static final MapCodec<LuminescentVineBlock> CODEC=simpleCodec(LuminescentVineBlock::new);
    public static final IntegerProperty HANG=IntegerProperty.create("hang",0,4);
    public LuminescentVineBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(HANG,0));}
    @Override protected MapCodec<? extends MultifaceBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(HANG);}
    @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
        int h=s.getValue(HANG);if(h==0)return super.canSurvive(s,l,p);
        if(h==1||h==4)return MultifaceBlock.canAttachTo(l,p,Direction.UP);
        var above=l.getBlockState(p.above());return above.is(this)&&(above.getValue(HANG)==1||above.getValue(HANG)==2);
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos p,Direction d,BlockPos adj,BlockState ns,RandomSource rng){
        if(s.getValue(HANG)==0)return super.updateShape(s,l,ticks,p,d,adj,ns,rng);
        return d==Direction.UP&&!canSurvive(s,l,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        if(s.getValue(HANG)>0)return Block.box(5,0,5,11,16,11); var base=super.getShape(s,l,p,c);return s.getValue(MultifaceBlock.getFaceProperty(Direction.DOWN))?net.minecraft.world.phys.shapes.Shapes.or(base,Block.box(3,0,3,13,8,13)):base;
    }
    @Override protected boolean canBeReplaced(BlockState s,BlockPlaceContext c){
        return s.getValue(HANG)==0&&super.canBeReplaced(s,c);
    }
}