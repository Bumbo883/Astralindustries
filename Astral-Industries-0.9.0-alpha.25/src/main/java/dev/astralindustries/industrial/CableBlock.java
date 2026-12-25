package dev.astralindustries.industrial;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
public final class CableBlock extends Block {
 public static final BooleanProperty FLOW=BooleanProperty.create("transferring");
 public CableBlock(Properties p){super(p);registerDefaultState(ConduitVisual.defaults(stateDefinition.any()).setValue(FLOW,false));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){ConduitVisual.register(b);b.add(FLOW);}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){return ConduitVisual.connect(defaultBlockState(),c.getLevel(),c.getClickedPos(),false);}
 @Override public BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){return s.setValue(ConduitVisual.side(d),ConduitVisual.connected(s,l,p,d,ns,false));}
 @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moved){super.onPlace(s,l,p,old,moved);if(!l.isClientSide()&&old.getBlock()!=this)l.scheduleTick(p,this,1);}
 @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){boolean recent=ConduitVisual.recent(l,p);var v=ConduitVisual.connect(s.setValue(FLOW,recent),l,p,false);if(v!=s)l.setBlock(p,v,Block.UPDATE_CLIENTS);if(recent)l.scheduleTick(p,this,12);}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return ConduitVisual.shape(s);}
}
