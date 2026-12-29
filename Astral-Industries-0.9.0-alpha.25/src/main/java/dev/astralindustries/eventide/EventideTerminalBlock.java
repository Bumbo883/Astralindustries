package dev.astralindustries.eventide;
import dev.astralindustries.proxima.ProximaNarrativeData;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
public final class EventideTerminalBlock extends Block {
    public static final IntegerProperty PART=IntegerProperty.create("part",0,4);
    public EventideTerminalBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(PART,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PART);}
    @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level level,BlockPos pos,Player p,InteractionHand h,BlockHitResult hit){return interact(s,level,pos,p);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player p,BlockHitResult hit){return interact(s,level,pos,p);}
    private InteractionResult interact(BlockState s,Level level,BlockPos pos,Player p){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(p instanceof ServerPlayer sp&&level instanceof ServerLevel l)EventideExpedition.recover(sp,l,pos,s.getValue(PART));
        return InteractionResult.SUCCESS;
    }
}