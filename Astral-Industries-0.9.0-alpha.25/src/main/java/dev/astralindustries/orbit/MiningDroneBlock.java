package dev.astralindustries.orbit;

import dev.astralindustries.registry.AstralContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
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

public final class MiningDroneBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BlockStateProperties.LIT;

    public MiningDroneBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(ACTIVE) ? 8 : 0));
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MiningDroneEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer != null && level.getBlockEntity(pos) instanceof MiningDroneEntity drone) {
            drone.setOwnerIfAbsent(placer.getUUID());
        }
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, blockState, be) -> {
            if (be instanceof MiningDroneEntity drone) drone.tick();
        };
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        int tier = moduleTier(stack);
        if (tier <= 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(level.getBlockEntity(pos) instanceof MiningDroneEntity drone)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (!drone.canInteract(player)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.drone_not_owner"));
                return InteractionResult.CONSUME;
            }
            drone.setOwnerIfAbsent(player.getUUID());
        }
        if (drone.miningTier() >= tier) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(
                    "message.astral_industries.drone_module_installed", drone.miningTier()));
            return InteractionResult.CONSUME;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!drone.installModule(tier)) return InteractionResult.PASS;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.sendOverlayMessage(Component.translatable(
                "message.astral_industries.drone_module_installed", tier));
        return InteractionResult.CONSUME;
    }

    private static int moduleTier(ItemStack stack) {
        if (stack.is(AstralContent.MINING_DRONE_TIER_2.get())) return 2;
        if (stack.is(AstralContent.MINING_DRONE_TIER_3.get())) return 3;
        return 0;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MiningDroneEntity drone) {
            if (!drone.canInteract(serverPlayer)) {
                serverPlayer.sendOverlayMessage(Component.translatable("message.astral_industries.drone_not_owner"));
                return InteractionResult.CONSUME;
            }
            drone.setOwnerIfAbsent(serverPlayer.getUUID());
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x1,
                            id, inventory, drone.inventory(), 1),
                    Component.translatable("screen.astral_industries.drone_inventory")));
        }
        return InteractionResult.SUCCESS;
    }
}
