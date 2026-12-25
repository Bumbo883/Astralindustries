package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class AdvancedProcessBlock extends MachineBlock {
 public static final IntegerProperty PHASE=IntegerProperty.create("process_pose",0,11);
 public AdvancedProcessBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(PHASE,0));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(PHASE);}
}
