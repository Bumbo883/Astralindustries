package dev.astralindustries.aris;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class ArisAssemblyBlock extends Block implements EntityBlock {
  public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
 public ArisAssemblyBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,net.minecraft.core.Direction.NORTH));}
 @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
 @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new ArisAssemblyEntity(pos,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:(world,pos,state,be)->{if(be instanceof ArisAssemblyEntity a)a.tick();};}
 @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult h){
  if(p instanceof ServerPlayer sp&&l.getBlockEntity(pos) instanceof ArisAssemblyEntity a){
   if(a.available(sp)){var u=l instanceof net.minecraft.server.level.ServerLevel sl?ArisRegistry.get(sl).record(sp.getUUID()):null;if(u!=null&&u.tier()<5&&!sp.isShiftKeyDown()||!a.upgradeInputs().isEmpty()){sp.openMenu(new SimpleMenuProvider((id,inv,owner)->new ArisUpgradeMenu(id,inv,a),net.minecraft.network.chat.Component.translatable("screen.astral_industries.aris_upgrade.title")));}else sp.openMenu(new SimpleMenuProvider((id,inv,owner)->new ArisAssemblyMenu(id,inv,a),getName()));}
   else sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("screen.astral_industries.aris_assembly.busy"));
  } return InteractionResult.SUCCESS;
 }
}
