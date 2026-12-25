package dev.astralindustries.europa;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
/** Bounded voxel samples of the continuous arch: each mesh is clipped to its own block. */
public final class EuropaMineArchBlock extends Block {
 public static final IntegerProperty FORM=IntegerProperty.create("form",0,130);
 public static final BooleanProperty RIB=BooleanProperty.create("rib");
 public EuropaMineArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,130).setValue(RIB,false));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM,RIB);}
 public static double height(double x){return .55+3.2*Math.sin(Math.PI*x/13.0);}
 public static boolean cell(int x,int row,boolean cap){double min=Math.min(height(x),height(x+1)),max=Math.max(height(x),Math.max(height(x+.5),height(x+1)));return max>row+1e-6&&(cap||min-.42<row+1-1e-6);}
 public static int form(int x,int row,boolean cap){return (cap?65:0)+x*5+row;}
}
