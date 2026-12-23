package dev.astralindustries.europa;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Same Europa ice block ID, drops and physical behavior; the optional mineral tint is visual only. */
public final class EuropaIceBlock extends Block {
    public static final BooleanProperty STAINED = BooleanProperty.create("stained");
    public EuropaIceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAINED, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAINED);
    }
}
