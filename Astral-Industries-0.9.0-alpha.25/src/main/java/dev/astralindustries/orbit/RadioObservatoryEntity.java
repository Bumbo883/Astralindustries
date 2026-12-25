package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** A05 inc. 2 (AS-08): radio observatory FE buffer; scans spend stored energy server-side. */
public class RadioObservatoryEntity extends BlockEntity {
    public static final int CAPACITY = 48_000;
    public static final int SCAN_COST_FE = 4_000;

    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 1_000, 0) {
        @Override protected void onEnergyChanged(int previous) { RadioObservatoryEntity.this.setChanged(); }
    };

    public RadioObservatoryEntity(net.minecraft.core.BlockPos pos, BlockState state) {
        this(Machines.RADIO_OBSERVATORY_ENTITY.get(), pos, state);
    }

    protected RadioObservatoryEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     net.minecraft.core.BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int tier() { return getBlockState().getValue(RadioObservatoryBlock.TIER); }
    public EnergyHandler energy() { return energy; }
    public int storedEnergy() { return energy.getAmountAsInt(); }

    public boolean trySpendForScan() { return trySpendForScan(SCAN_COST_FE); }

    public boolean trySpendForScan(int cost) {
        int stored = storedEnergy();
        if (stored < cost) return false;
        energy.set(stored - cost);
        return true;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("energy", storedEnergy());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.set(Math.clamp(in.getIntOr("energy", 0), 0, CAPACITY));
    }
}
