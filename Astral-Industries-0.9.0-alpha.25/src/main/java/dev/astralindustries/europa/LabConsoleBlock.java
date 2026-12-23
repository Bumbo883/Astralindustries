package dev.astralindustries.europa;

import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** Frozen Laboratory console: 1,000 FE reactivates the lab (per-structure state, persisted).
 *  The mounted generator starts empty — the player brings 1 coal. A later player completes the
 *  objective here at 0 FE without re-rolling the chest. */
public final class LabConsoleBlock extends Block implements EntityBlock {
    public static final int REACTIVATION_FE = 1000;

    public LabConsoleBlock(Properties p) { super(p); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LabConsoleEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return null; }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof LabConsoleEntity console) {
            console.use(server);
        }
        return InteractionResult.SUCCESS;
    }

    public static final class LabConsoleEntity extends BlockEntity {
        private final SimpleEnergyHandler energy = new SimpleEnergyHandler(REACTIVATION_FE, REACTIVATION_FE, 0) {
            @Override protected void onEnergyChanged(int previous) { setChanged(); }
        };
        private boolean reactivated;

        public LabConsoleEntity(BlockPos pos, BlockState state) { super(Machines.LAB_CONSOLE_ENTITY.get(), pos, state); }
        public EnergyHandler energy() { return energy; }
        public int stored() { return energy.getAmountAsInt(); }
        public boolean reactivated() { return reactivated; }
        public void addEnergy(int amount) { energy.set(Math.min(REACTIVATION_FE, stored() + Math.max(0, amount))); setChanged(); }

        public void use(ServerPlayer player) {
            boolean newlyReactivated = !reactivated;
            if (newlyReactivated) {
                if (stored() < REACTIVATION_FE) { msg(player, "lab_console_no_energy"); return; }
                energy.set(stored() - REACTIVATION_FE);
                reactivated = true;
                setChanged();
            }
            // The objective remains precisely the original 1,000 FE activation. A partially
            // generated reward compartment cannot expose loot; the console may be consulted again
            // at zero cost after the missing chunk arrives. Ordinary legacy chests stay untouched.
            boolean rewardReady = level instanceof ServerLevel server
                    && EuropaLabFeature.releaseResearchReward(server, getBlockPos());
            boolean objectiveDone = OrbitalProgress.completeEuropa(player, OrbitalProgress.EuropaObjective.LAB.ordinal());
            if (objectiveDone) player.sendSystemMessage(Component.translatable("message.astral_industries.europa_objective_done",
                    Component.translatable("screen.astral_industries.europa_objective_lab")));
            msg(player, !rewardReady ? "vault_integrity_required"
                    : newlyReactivated || objectiveDone ? "lab_reactivated" : "lab_already_reactivated");
        }

        private static void msg(ServerPlayer player, String key) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
        }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putInt("energy", stored());
            out.putBoolean("reactivated", reactivated);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            energy.set(Math.clamp(in.getIntOr("energy", 0), 0, REACTIVATION_FE));
            reactivated = in.getBooleanOr("reactivated", false);
        }
    }
}
