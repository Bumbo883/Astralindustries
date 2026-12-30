package dev.astralindustries.europa;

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

/** Europa airlock door: opens only through panel validation (R1), closes freely; locked during the flooded cycle. */
public final class AirlockDoorBlock extends Block {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
    // Rendering-only half. The original OPEN/LOCKED, collision and rules stay unchanged.
    public static final BooleanProperty UPPER = BooleanProperty.create("upper");

    public AirlockDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(LOCKED, false).setValue(UPPER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, LOCKED, UPPER);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        // Pair only matching door roles; unrelated adjacent walkway/dry-room doors must not toggle together.
        BlockPos base = level.getBlockState(pos.below()).is(state.getBlock()) ? pos.below() : pos;
        BlockState baseState = level.getBlockState(base);
        boolean opening = !baseState.getValue(OPEN);
        if (opening) {
            if (baseState.getValue(LOCKED)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.airlock_locked"));
                return InteractionResult.FAIL;
            }
            AirlockPanelEntity panel = AirlockSupport.findPanel(level, base);
            if (panel == null || !panel.canOpenDoor()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.airlock_locked"));
                return InteractionResult.FAIL;
            }
        }
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos p = base.above(dy);
            BlockState s = level.getBlockState(p);
            if (s.is(baseState.getBlock())) level.setBlock(p, s.setValue(OPEN, opening).setValue(UPPER, dy == 1), 3);
        }
        return InteractionResult.SUCCESS;
    }
}

