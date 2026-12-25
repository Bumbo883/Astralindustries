package dev.astralindustries.orbit;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A05 inc. 2 (AS-08): radio observatory — records discoveries from signal scans (FE-powered). */
public class RadioObservatoryBlock extends Block implements EntityBlock {
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty TIER =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("tier", 1, 6);

    public RadioObservatoryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TIER, 1));
    }

    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioObservatoryEntity(pos, state);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RadioObservatoryEntity observatory) {
            dev.astralindustries.proxima.ProximaNarrative.outpost(serverPlayer,pos);
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new CelestialDiscoveryMenu(id, inventory, observatory),
                    Component.translatable("screen.astral_industries.celestial_discovery")));
        }
        return InteractionResult.SUCCESS;
    }
}

