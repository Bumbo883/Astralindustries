package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A local, physically connected console for a parked, owned crewed spacecraft. */
public final class MissionControlBlock extends Block {
    public MissionControlBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, LaunchFuelModuleBlock.towardDeck(context));
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    static BoardableRocketEntity findRocket(Level level, BlockPos pos, BlockState state, Player player) {
        if (!state.is(Machines.MISSION_CONTROL.get()) || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64) return null;
        return LaunchFuelModuleBlock.findDocked(level, pos, state, 0,
                (rocket, deck) -> !rocket.isLandingModule() && rocket.blockPosition().equals(deck) && rocket.canPlanFlight(player));
    }
    static boolean linkedConsoleExists(BoardableRocketEntity rocket, Player player) {
        var level = rocket.level();
        var center = rocket.blockPosition();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int distance = 1; distance <= 4; distance++) {
                BlockPos pos = center.relative(direction, distance);
                if (!level.hasChunkAt(pos)) break;
                BlockState state = level.getBlockState(pos);
                if (state.is(Machines.ROCKET_LAUNCH_PAD.get())) continue;
                if (state.is(Machines.MISSION_CONTROL.get())
                        && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == direction.getOpposite()
                        && findRocket(level, pos, state, player) == rocket) return true;
                break;
            }
        }
        return false;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer pilot && !player.isSpectator()) {
            var rocket = findRocket(level, pos, state, player);
            if (rocket == null) {
                pilot.sendOverlayMessage(Component.translatable("message.astral_industries.mission_control_no_rocket"));
                return InteractionResult.SUCCESS_SERVER;
            }
            pilot.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                    new FlightMapMenu(id, inventory, rocket, pos, false),
                    Component.translatable("screen.astral_industries.mission_control")));
        }
        return InteractionResult.SUCCESS;
    }
}
