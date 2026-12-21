package dev.astralindustries.orbit;

import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class InterferometerBlock extends Block {
    private static final VoxelShape BASE = box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape NORTH_SOUTH = Shapes.or(BASE, box(1, 3, 3, 15, 16, 13));
    private static final VoxelShape EAST_WEST = Shapes.or(BASE, box(3, 3, 1, 13, 16, 15));

    public InterferometerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == Direction.Axis.Z
                ? NORTH_SOUTH : EAST_WEST;
    }

    static boolean canOperate(Level level) {
        FlightSite site = FlightSite.at(level);
        return site == FlightSite.EARTH || (site != null && site.isStation());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!canOperate(level)) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.horizon_location"));
            }
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer pilot && !pilot.isSpectator()) {
            ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
            pilot.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new InterferometerMenu(id, inventory, access), getName()));
        }
        return InteractionResult.SUCCESS;
    }
}
