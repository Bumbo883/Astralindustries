package dev.astralindustries.rocket;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public final class LaunchFuelModuleBlock extends Block implements EntityBlock {
    public LaunchFuelModuleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, towardDeck(context));
    }

    static Direction towardDeck(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection();
        Direction against = context.getClickedFace().getOpposite();
        if (against.getAxis().isHorizontal()
                && context.getLevel().getBlockState(context.getClickedPos().relative(against)).is(Machines.ROCKET_LAUNCH_PAD.get())) {
            direction = against;
        }
        return direction;
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchFuelModuleEntity(pos, state);
    }

    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, st, be) -> {
            if (be instanceof LaunchFuelModuleEntity module) module.tickTransfer();
        };
    }

    static BoardableRocketEntity dockedRocket(Level level, BlockPos module, BlockState state, Player player) {
        return findDocked(level, module, state, 0, (rocket, deck) ->
                rocket.blockPosition().equals(deck) && (rocket.canPlanFlight(player) || rocket.canHandleCargo(player)));
    }

    static BoardableRocketEntity findDocked(Level level, BlockPos module, BlockState state, int height,
            BiPredicate<BoardableRocketEntity, BlockPos> filter) {
        Direction toward = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int reach = RocketLaunchPadBlock.deckSize(RocketProfile.TIER_5) / 2 + 1;
        for (int distance = 1; distance <= reach; distance++) {
            BlockPos deck = module.relative(toward, distance);
            if (!level.hasChunkAt(deck) || !level.getBlockState(deck).is(Machines.ROCKET_LAUNCH_PAD.get())) return null;
            var found = level.getEntitiesOfClass(BoardableRocketEntity.class, new AABB(deck).expandTowards(0, height, 0),
                    rocket -> filter.test(rocket, deck));
            if (!found.isEmpty()) return found.getFirst();
        }
        return null;
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        boolean cold = stack.is(AstralContent.CRYOGENIC_FUEL.get());
        if (cold || stack.is(AstralContent.ROCKET_FUEL.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!(level.getBlockEntity(pos) instanceof LaunchFuelModuleEntity module)) return InteractionResult.FAIL;
            if (!module.loadCanister(stack, player, cold)) {
                player.sendSystemMessage(Component.translatable("message.astral_industries.fuel_reserve_full"));
                return InteractionResult.FAIL;
            }
            player.getInventory().setChanged();
            player.sendOverlayMessage(Component.translatable("message.astral_industries.fuel_reserve_loaded",
                    module.reserve(cold), LaunchFuelModuleEntity.CAPACITY));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.BucketItem
                && !(stack.getItem() instanceof net.minecraft.world.item.MobBucketItem)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            if (net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
                dev.astralindustries.registry.AstralSounds.refuel((net.minecraft.server.level.ServerLevel) level, pos);
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bucket_transfer_failed"));
            return InteractionResult.FAIL;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer pilot && level.getBlockEntity(pos) instanceof LaunchFuelModuleEntity module) {
            pilot.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                    new LaunchFuelMenu(id, inventory, module), getName()));
        }
        return InteractionResult.SUCCESS;
    }
}
