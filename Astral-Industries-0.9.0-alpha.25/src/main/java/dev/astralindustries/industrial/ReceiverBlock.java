package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class ReceiverBlock extends MachineBlock {
 public static final BooleanProperty COLLECTING=BooleanProperty.create("collecting");
 public static final IntegerProperty LEVEL=IntegerProperty.create("buffer_level",0,8);
 public ReceiverBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(COLLECTING,false).setValue(LEVEL,0));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(COLLECTING,LEVEL);}
}
