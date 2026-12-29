package dev.astralindustries.aris;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
public final class ArisResourceBlock extends Block implements EntityBlock {
 public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
 public ArisResourceBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection());}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ArisResourceEntity(p,s);}
 @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,net.minecraft.world.entity.LivingEntity placer,net.minecraft.world.item.ItemStack stack){super.setPlacedBy(l,p,s,placer,stack);if(placer instanceof ServerPlayer sp&&l.getBlockEntity(p) instanceof ArisResourceEntity be)be.recordOwner(sp);} @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:(world,pos,state,be)->{if(be instanceof ArisResourceEntity r)r.tick();};} @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos q,Player p,BlockHitResult hit){if(p instanceof ServerPlayer sp&&l.getBlockEntity(q) instanceof ArisResourceEntity farm){if(farm.access(sp))sp.openMenu(new SimpleMenuProvider((id,inv,owner)->new ArisResourceMenu(id,inv,farm),getName()));else sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.astral_industries.aris_resource_denied"));}return InteractionResult.SUCCESS;}
}
