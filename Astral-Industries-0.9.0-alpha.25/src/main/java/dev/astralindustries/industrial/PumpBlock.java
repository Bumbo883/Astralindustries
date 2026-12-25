package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
public final class PumpBlock extends MachineBlock {
 public static final IntegerProperty PHASE=IntegerProperty.create("pump_phase",0,12);
 public static final BooleanProperty READY=BooleanProperty.create("output_ready");
 public PumpBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(PHASE,0).setValue(READY,false));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(PHASE,READY);}
}
