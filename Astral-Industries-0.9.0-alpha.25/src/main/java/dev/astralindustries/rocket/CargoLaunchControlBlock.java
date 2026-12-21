package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class CargoLaunchControlBlock extends Block {
    public CargoLaunchControlBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = LaunchFuelModuleBlock.towardDeck(context);
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    static BoardableRocketEntity findCargo(Level level, BlockPos pos, BlockState state, Player player) {
        if (!state.is(Machines.CARGO_LAUNCH_CONTROL.get())) return null;
        return LaunchFuelModuleBlock.findDocked(level, pos, state, BoardableRocketEntity.CARGO_FLIGHT_HEIGHT + 3,
                (rocket, pad) -> pad.equals(rocket.cargoPad()) && rocket.ownsCargo(player));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer pilot && !player.isSpectator()) {
            var rocket = findCargo(level, pos, state, player);
            var access = ContainerLevelAccess.create(level, pos);
            pilot.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new CargoLaunchMenu(id, inventory, access, rocket), getName()));
        }
        return InteractionResult.SUCCESS;
    }
}
