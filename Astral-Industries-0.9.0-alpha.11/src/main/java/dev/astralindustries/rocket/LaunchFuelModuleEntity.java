package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LaunchFuelModuleEntity extends BlockEntity {
    public static final int CAPACITY = 128;
    static final int CRYOGENIC_UNITS_PER_CANISTER = 8;
    private int standard;
    private int cryogenic;

    public LaunchFuelModuleEntity(BlockPos pos, BlockState state) {
        super(Machines.LAUNCH_FUEL_MODULE_ENTITY.get(), pos, state);
    }

    int reserve(boolean cold) { return cold ? cryogenic : standard; }

    private void setReserve(boolean cold, int units) {
        if (cold) cryogenic = units;
        else standard = units;
        setChanged();
    }

    boolean loadCanister(ItemStack canister, Player player, boolean cold) {
        int unit = cold ? CRYOGENIC_UNITS_PER_CANISTER : 1;
        int current = reserve(cold);
        int count = Math.min(canister.getCount(), (CAPACITY - current) / unit);
        if (count == 0) return false;
        canister.consume(count, player);
        setReserve(cold, current + count * unit);
        return true;
    }

    ItemStack transfer(ItemStack rocket, boolean cold) {
        int current = cold ? RocketItem.cryogenicFuel(rocket) : RocketItem.fuelLevel(rocket);
        int capacity = cold ? RocketItem.cryogenicCapacity(rocket) : RocketItem.fuelCapacity(rocket);
        int available = reserve(cold);
        int amount = Math.min(capacity - current, available);
        if (amount <= 0) return ItemStack.EMPTY;

        ItemStack next = rocket.copy();
        if (cold) RocketItem.setCryogenicFuel(next, current + amount);
        else RocketItem.setFuelLevel(next, current + amount);
        setReserve(cold, available - amount);
        return next;
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        standard = Math.clamp(input.getIntOr("standard_fuel", 0), 0, CAPACITY);
        cryogenic = Math.clamp(input.getIntOr("cryogenic_fuel", 0), 0, CAPACITY);
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("standard_fuel", standard);
        output.putInt("cryogenic_fuel", cryogenic);
    }
}
