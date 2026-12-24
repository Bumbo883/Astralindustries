package dev.astralindustries.europa;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class EuropaStationRoofBlock extends Block {
 public static final IntegerProperty FORM=IntegerProperty.create("form",0,296);
 public EuropaStationRoofBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,0));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM);}
 public static double height(double x,double z){return .28+2.5*Math.sin(Math.PI*x/11.0)*Math.sin(Math.PI*z/9.0);}
 public static int form(int x,int z,int row){return (x*9+z)*3+row;}
 public static boolean cell(int x,int z,int row){double lo=100,hi=-100;for(int u=0;u<=4;u++)for(int v=0;v<=4;v++){double h=height(x+u/4.0,z+v/4.0);lo=Math.min(lo,h);hi=Math.max(hi,h);}return hi>row+1e-6&&lo-.28<row+1-1e-6;}
}