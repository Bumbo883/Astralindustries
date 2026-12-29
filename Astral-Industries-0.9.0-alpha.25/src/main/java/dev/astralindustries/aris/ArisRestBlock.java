package dev.astralindustries.aris;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.BlockGetter;
public final class ArisRestBlock extends Block implements EntityBlock {
 public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
 public ArisRestBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
 @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.or(Block.box(0,0,0,16,4,16),switch(s.getValue(FACING)){case NORTH->Block.box(1,4,10,15,15,16);case SOUTH->Block.box(1,4,0,15,15,6);case EAST->Block.box(0,4,1,6,15,15);default->Block.box(10,4,1,16,15,15);});}
 @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new ArisRestEntity(pos,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:(world,pos,state,be)->{if(be instanceof ArisRestEntity a)a.tick();};}
 @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
  if(p instanceof ServerPlayer sp&&l.getBlockEntity(pos) instanceof ArisRestEntity a){
   if(a.access(sp))sp.openMenu(new SimpleMenuProvider((id,inv,player)->new ArisRestMenu(id,inv,a),getName()));
   else sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.astral_industries.aris_rest_denied"));
  }return InteractionResult.SUCCESS;
 }
}
