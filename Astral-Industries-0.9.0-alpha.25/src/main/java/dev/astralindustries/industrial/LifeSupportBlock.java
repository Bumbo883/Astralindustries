package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class LifeSupportBlock extends MachineBlock{
 public static final IntegerProperty PHASE=IntegerProperty.create("support_phase",0,3);
 public LifeSupportBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(PHASE,0));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(PHASE);}
}
