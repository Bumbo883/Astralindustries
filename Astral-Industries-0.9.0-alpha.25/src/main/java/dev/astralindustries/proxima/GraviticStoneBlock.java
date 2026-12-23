package dev.astralindustries.proxima;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
public final class GraviticStoneBlock extends Block {
    public static final BooleanProperty NATURAL=BooleanProperty.create("natural");
    public static final IntegerProperty PHASE=IntegerProperty.create("phase",0,3);
    public GraviticStoneBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(NATURAL,false).setValue(PHASE,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(NATURAL,PHASE);}
    public BlockState nativeState(){return defaultBlockState().setValue(NATURAL,true);}
    public static int illumination(BlockState s){return !s.getValue(NATURAL)?8:switch(s.getValue(PHASE)){case 0->2;case 1->6;case 2->10;default->15;};}
}