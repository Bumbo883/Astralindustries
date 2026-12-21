package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** East FE connector: accepts the existing industrial network and feeds the analyzer. */
public final class StationPortBlock extends Block implements EntityBlock {
    public StationPortBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationPortEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide() ? null : (w, p, st, be) -> { if (be instanceof StationPortEntity port) port.tick(); };
    }

    public static final class StationPortEntity extends BlockEntity {
        private final SimpleEnergyHandler energy = new SimpleEnergyHandler(2000, 1000, 0) {
            @Override protected void onEnergyChanged(int previous) { setChanged(); }
        };
        public StationPortEntity(BlockPos pos, BlockState state) { super(dev.astralindustries.registry.Machines.STATION_PORT_ENTITY.get(), pos, state); }
        public EnergyHandler energy() { return energy; }
        void tick() {
            if (level == null || level.isClientSide()) return;
            // status lamp above the port (R8 board): amber without energy, teal lantern when powered
            BlockPos lampPos = getBlockPos().above();
            BlockState lamp = level.getBlockState(lampPos);
            if (lamp.getBlock() == Blocks.REDSTONE_LAMP || lamp.getBlock() == Blocks.SEA_LANTERN) {
                boolean powered = lamp.getBlock() == Blocks.SEA_LANTERN;
                boolean wantPowered = energy.getAmountAsInt() > 0 || isAnalyzerPowered();
                if (powered != wantPowered)
                    level.setBlock(lampPos, wantPowered ? Blocks.SEA_LANTERN.defaultBlockState()
                            : Blocks.REDSTONE_LAMP.defaultBlockState()
                            .setValue(RedstoneLampBlock.LIT, true), 3);
            }
            int amount = energy.getAmountAsInt();
            if (amount <= 0) return;
            // R8 plan: the analyzer sits 5 blocks west, 4 north of the east port (deterministic in the
            // shared gametest level too, where neighbour structures would confuse a bare radius scan)
            CryoAnalyzerBlock.CryoAnalyzerEntity analyzer = level.getBlockEntity(getBlockPos().offset(-5, 0, -4))
                    instanceof CryoAnalyzerBlock.CryoAnalyzerEntity a ? a : null;
            if (analyzer == null) analyzer = findAnalyzer();
            if (analyzer == null) return;
            // conserve: move only what the analyzer has room for, keep the rest buffered
            int moved = Math.min(amount, 2000 - analyzer.stored());
            if (moved <= 0) return;
            analyzer.addEnergy(moved);
            energy.set(amount - moved);
        }

        private boolean isAnalyzerPowered() {
            BlockPos p = getBlockPos().offset(-5, 0, -4);
            if (level.getBlockEntity(p) instanceof CryoAnalyzerBlock.CryoAnalyzerEntity a) return a.stored() > 0;
            CryoAnalyzerBlock.CryoAnalyzerEntity analyzer = findAnalyzer();
            return analyzer != null && analyzer.stored() > 0;
        }
        private CryoAnalyzerBlock.CryoAnalyzerEntity findAnalyzer() {
            for (BlockPos p : BlockPos.betweenClosed(getBlockPos().offset(-12, -6, -12), getBlockPos().offset(12, 6, 12)))
                if (level.getBlockEntity(p) instanceof CryoAnalyzerBlock.CryoAnalyzerEntity a) return a;
            return null;
        }
        @Override protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); out.putInt("energy", energy.getAmountAsInt()); }
        @Override protected void loadAdditional(ValueInput in) { super.loadAdditional(in); energy.set(Math.clamp(in.getIntOr("energy", 0), 0, 2000)); }
    }
}
