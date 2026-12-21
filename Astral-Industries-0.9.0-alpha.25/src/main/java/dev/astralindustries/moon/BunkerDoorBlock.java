package dev.astralindustries.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Research-bunker door: locked doors open only through the bunker terminal; unlocked ones toggle by hand. */
public final class BunkerDoorBlock extends Block {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");

    public BunkerDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(LOCKED, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, LOCKED);
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (state.getValue(LOCKED)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_door_locked"));
            return InteractionResult.FAIL;
        }
        boolean newOpen = !state.getValue(OPEN);
        for (int dy = -2; dy <= 2; dy++) {
            BlockPos other = pos.above(dy);
            BlockState otherState = level.getBlockState(other);
            if (otherState.getBlock() instanceof BunkerDoorBlock && !otherState.getValue(LOCKED)) {
                level.setBlock(other, otherState.setValue(OPEN, newOpen), 3);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
