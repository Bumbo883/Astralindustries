package dev.astralindustries.europa;

import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** Station analyzer/refiner: 500 FE + 1 cryolite. Per-player objective, per-structure chest unlock. */
public final class CryoAnalyzerBlock extends Block implements EntityBlock {
    public static final int ANALYSIS_FE = 500;
    public CryoAnalyzerBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CryoAnalyzerEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return null; }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof CryoAnalyzerEntity analyzer) {
            analyzer.use(server);
        }
        return InteractionResult.SUCCESS;
    }

    public static final class CryoAnalyzerEntity extends BlockEntity {
        private final SimpleEnergyHandler energy = new SimpleEnergyHandler(2000, 1000, 0) {
            @Override protected void onEnergyChanged(int previous) { setChanged(); }
        };
        private boolean chestUnlocked;

        public CryoAnalyzerEntity(BlockPos pos, BlockState state) { super(dev.astralindustries.registry.Machines.CRYO_ANALYZER_ENTITY.get(), pos, state); }
        public EnergyHandler energy() { return energy; }
        public int stored() { return energy.getAmountAsInt(); }
        public boolean chestUnlocked() { return chestUnlocked; }
        public void addEnergy(int amount) { energy.set(Math.min(2000, stored() + Math.max(0, amount))); setChanged(); }

        public void use(ServerPlayer player) {
            // PE-06.2 proposal: Cryolume sample research target (secondary, no chest/objective effect):
            // 1 sample + 500 FE -> 1 cryogenic fuel.
            if (stored() >= ANALYSIS_FE && takeItem(player, AstralContent.CRYOLUME_SAMPLE.get())) {
                energy.set(stored() - ANALYSIS_FE);
                ItemStack fuel = new ItemStack(AstralContent.CRYOGENIC_FUEL.get());
                if (!player.getInventory().add(fuel)) player.drop(fuel, false);
                msg(player, "station_sample_researched");
                setChanged();
                return;
            }
            if (stored() < ANALYSIS_FE) { msg(player, "station_no_energy"); return; }
            boolean firstHere = !chestUnlocked;
            // A partial compartment must not consume the first analysis fee or expose loot.
            if (firstHere && level instanceof ServerLevel server
                    && !EuropaStationFeature.stationRewardReady(server, getBlockPos())) {
                msg(player, "vault_integrity_required");
                return;
            }
            if (!takeCryolite(player)) { msg(player, "station_need_cryolite"); return; }
            if (firstHere && level instanceof ServerLevel server
                    && !EuropaStationFeature.releaseStationReward(server, getBlockPos())) {
                // Placement failed after preflight (e.g. an external block placement hook).
                // Refund the consumed item and leave energy / analysis state unchanged.
                ItemStack refund = new ItemStack(AstralContent.CRYOLITE.get());
                if (!player.getInventory().add(refund)) player.drop(refund, false);
                msg(player, "vault_integrity_required");
                return;
            }
            energy.set(stored() - ANALYSIS_FE);
            chestUnlocked = true; // per structure: every station's first valid analysis opens its own chest
            boolean alreadyDone = (OrbitalProgress.europaBitmask(player)
                    & (1 << OrbitalProgress.EuropaObjective.STATION.ordinal())) != 0;
            if (firstHere || !alreadyDone) {
                // first analysis of this structure (and the player's first, if pending) ends here:
                // no crystal, ever, on the unlock operation
                if (!alreadyDone) {
                    OrbitalProgress.completeEuropa(player, OrbitalProgress.EuropaObjective.STATION.ordinal());
                    player.sendSystemMessage(Component.translatable("message.astral_industries.europa_objective_done",
                            Component.translatable("screen.astral_industries.europa_objective_station")));
                }
                msg(player, firstHere ? "station_analyzed" : "station_analyzed_chest_open");
            } else {
                // refining: chest already unlocked and the objective already done -> 1 crystal
                ItemStack crystal = new ItemStack(AstralContent.CRYOGENIC_CRYSTAL.get());
                if (!player.getInventory().add(crystal)) player.drop(crystal, false);
                msg(player, "station_refined");
            }
            setChanged();
        }

        private static boolean takeItem(ServerPlayer player, net.minecraft.world.item.Item item) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(item)) { s.shrink(1); player.getInventory().setChanged(); return true; }
            }
            return false;
        }

        private static boolean takeCryolite(ServerPlayer player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(AstralContent.CRYOLITE.get())) { s.shrink(1); player.getInventory().setChanged(); return true; }
            }
            return false;
        }

        private static void msg(ServerPlayer player, String key) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
        }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putInt("energy", stored());
            out.putBoolean("chest_unlocked", chestUnlocked);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            energy.set(Math.clamp(in.getIntOr("energy", 0), 0, 2000));
            chestUnlocked = in.getBooleanOr("chest_unlocked", false);
        }
    }
}
