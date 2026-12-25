package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class BatteryBlock extends MachineBlock {
 public static final IntegerProperty LEVEL=IntegerProperty.create("charge_level",0,8);
 public BatteryBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(LEVEL,0));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(LEVEL);}
 static int gauge(long amount,long cap){if(amount<=0||cap<=0)return 0;return amount>=cap?8:(int)Math.max(1,Math.min(7,amount*8/cap));}
}
