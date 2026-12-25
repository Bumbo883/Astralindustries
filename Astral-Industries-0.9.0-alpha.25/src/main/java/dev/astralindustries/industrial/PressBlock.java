package dev.astralindustries.industrial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class PressBlock extends MachineBlock {
    public static final IntegerProperty PHASE = IntegerProperty.create("press_phase", 0, 12);
    public PressBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(PHASE, 0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder); builder.add(PHASE);
    }
}
