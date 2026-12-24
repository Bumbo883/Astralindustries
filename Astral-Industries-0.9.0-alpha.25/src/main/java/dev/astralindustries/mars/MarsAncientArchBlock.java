package dev.astralindustries.mars;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.item.context.BlockPlaceContext;
public final class MarsAncientArchBlock extends Block { public static final IntegerProperty FORM=IntegerProperty.create("form",0,281); public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING; public MarsAncientArchBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FORM,281).setValue(FACING,Direction.NORTH));} @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FORM,FACING);} @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());} @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));} @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));} }
