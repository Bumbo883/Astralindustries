package dev.astralindustries.orbit;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.network.chat.Component;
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

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (world, pos, blockState, be) -> {
            if (be instanceof MiningDroneEntity drone) drone.tick();
        };
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MiningDroneEntity drone) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x1,
                            id, inventory, drone.inventory(), 1),
                    Component.translatable("screen.astral_industries.drone_inventory")));
        }
        return InteractionResult.SUCCESS;
    }
}
