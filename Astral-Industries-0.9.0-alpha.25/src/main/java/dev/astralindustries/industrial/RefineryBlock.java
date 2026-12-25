package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
public final class RefineryBlock extends MachineBlock {
 public static final IntegerProperty INPUT_LEVEL=IntegerProperty.create("input_level",0,16);
 public static final IntegerProperty OUTPUT_LEVEL=IntegerProperty.create("output_level",0,8);
 public static final BooleanProperty ITEM_READY=BooleanProperty.create("item_ready");
 public RefineryBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(INPUT_LEVEL,0).setValue(OUTPUT_LEVEL,0).setValue(ITEM_READY,false));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(INPUT_LEVEL,OUTPUT_LEVEL,ITEM_READY);}
}
