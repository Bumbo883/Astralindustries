package dev.astralindustries.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class MachineBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BlockStateProperties.LIT;

    public MachineBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(ACTIVE) ? 7 : 0));
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,net.minecraft.world.item.ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(placer instanceof ServerPlayer p&&level.getBlockEntity(pos) instanceof MachineEntity machine)machine.recordPlacementOwner(p);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, st, be) -> {
            if (be instanceof MachineEntity machine) machine.tick();
        };
    }

    @Override protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack held, BlockState state,
            Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (held.getItem() instanceof net.minecraft.world.item.BucketItem
                && !(held.getItem() instanceof net.minecraft.world.item.MobBucketItem)
                && level.getBlockEntity(pos) instanceof MachineEntity machine && machine.kind().handlesFluids()) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return InteractionResult.FAIL;
            if (net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
                return InteractionResult.SUCCESS;
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.astral_industries.bucket_transfer_failed"));
            return InteractionResult.FAIL;
        }
        return super.useItemOn(held, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MachineEntity machine) {
            TitanJourney.inspectMachine(serverPlayer,machine);
            if (machine.tryRefillPlayer(serverPlayer)) return InteractionResult.SUCCESS;
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new MachineMenu(id, inventory, machine), getName()),
                    buf -> buf.writeEnum(machine.kind()));
        }
        return InteractionResult.SUCCESS;
    }
}
