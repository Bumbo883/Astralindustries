package dev.astralindustries.rocket;

import dev.astralindustries.industrial.PropellantFluids;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class LaunchFuelModuleEntity extends BlockEntity {
    public static final int CAPACITY = 128;
    public static final int CAPACITY_MB = CAPACITY * PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
    static final int CRYOGENIC_UNITS_PER_CANISTER = 8;
    static final int TRANSFER_INTERVAL = 5;
    private java.util.UUID fuelingOwner, fuelingRocket;
    private int activeMask;
    private long nextTransfer;

    boolean active(boolean cold) { return (activeMask & (cold ? 2 : 1)) != 0; }

    boolean toggleTransfer(BoardableRocketEntity rocket, Player owner, boolean cold) {
        int bit = cold ? 2 : 1;
        if (activeMask != 0 && (!owner.getUUID().equals(fuelingOwner) || !rocket.getUUID().equals(fuelingRocket))) return false;
        if (active(cold)) {
            activeMask &= ~bit;
            return true;
        }
        ItemStack item = rocket.getItem();
        int filled = cold ? RocketItem.cryogenicFuel(item) : RocketItem.fuelLevel(item);
        int capacity = cold ? RocketItem.cryogenicCapacity(item) : RocketItem.fuelCapacity(item);
        if (filled >= capacity || reserve(cold) < 1) return false;
        if (activeMask == 0) {
            fuelingOwner = owner.getUUID();
            fuelingRocket = rocket.getUUID();
            nextTransfer = owner.level().getGameTime() + TRANSFER_INTERVAL;
        }
        activeMask |= bit;
        return true;
    }

    void tickTransfer() {
        if (activeMask == 0 || !(level instanceof net.minecraft.server.level.ServerLevel server)
                || server.getGameTime() < nextTransfer) return;
        nextTransfer = server.getGameTime() + TRANSFER_INTERVAL;
        Player owner = server.getPlayerByUUID(fuelingOwner);
        BoardableRocketEntity rocket = owner == null ? null : LaunchFuelModuleBlock.dockedRocket(server, getBlockPos(), getBlockState(), owner);
        if (rocket == null || !rocket.getUUID().equals(fuelingRocket)) {
            activeMask = 0;
            return;
        }
        for (int channel = 0; channel < 2; channel++) {
            boolean cold = channel == 1;
            if (!active(cold)) continue;
            ItemStack updated = transfer(rocket.getItem(), cold);
            if (updated.isEmpty()) { activeMask &= ~(1 << channel); continue; }
            rocket.setItem(updated);
            int filled = cold ? RocketItem.cryogenicFuel(updated) : RocketItem.fuelLevel(updated);
            int capacity = cold ? RocketItem.cryogenicCapacity(updated) : RocketItem.fuelCapacity(updated);
            if (filled >= capacity || reserve(cold) < 1) activeMask &= ~(1 << channel);
        }
    }
    private final FluidStacksResourceHandler reserves = new FluidStacksResourceHandler(2, CAPACITY_MB) {
        @Override public boolean isValid(int index, FluidResource resource) {
            return index >= 0 && index < size() && resource.equals(fuelResource(index == 1));
        }

        @Override public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0; // Reserves feed the vehicle. Pipes only refill this module.
        }

        @Override protected void onContentsChanged(int index, FluidStack previous) {
            setChanged();
        }
    };

    public LaunchFuelModuleEntity(BlockPos pos, BlockState state) {
        super(Machines.LAUNCH_FUEL_MODULE_ENTITY.get(), pos, state);
    }

    public ResourceHandler<FluidResource> fluidInput() { return reserves; }

    private static FluidResource fuelResource(boolean cold) {
        return FluidResource.of(cold ? PropellantFluids.CRYOGENIC_FUEL.get() : PropellantFluids.ROCKET_FUEL.get());
    }

    int reserveMb(boolean cold) { return reserves.getAmountAsInt(cold ? 1 : 0); }

    int reserve(boolean cold) {
        return reserveMb(cold) / PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
    }

    private void setReserveMb(boolean cold, int amount) {
        reserves.set(cold ? 1 : 0, amount > 0 ? fuelResource(cold) : FluidResource.EMPTY, amount);
    }

    boolean loadCanister(ItemStack canister, Player player, boolean cold) {
        int unit = (cold ? CRYOGENIC_UNITS_PER_CANISTER : 1) * PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
        int current = reserveMb(cold);
        int count = Math.min(canister.getCount(), (CAPACITY_MB - current) / unit);
        if (count == 0) return false;
        canister.consume(count, player);
        setReserveMb(cold, current + count * unit);
        return true;
    }

    ItemStack transfer(ItemStack rocket, boolean cold) {
        int current = cold ? RocketItem.cryogenicFuel(rocket) : RocketItem.fuelLevel(rocket);
        int capacity = cold ? RocketItem.cryogenicCapacity(rocket) : RocketItem.fuelCapacity(rocket);
        int available = reserve(cold);
        int amount = Math.min(1, Math.min(capacity - current, available));
        if (amount <= 0) return ItemStack.EMPTY;

        ItemStack next = rocket.copy();
        if (cold) RocketItem.setCryogenicFuel(next, current + amount);
        else RocketItem.setFuelLevel(next, current + amount);
        setReserveMb(cold, reserveMb(cold) - amount * PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM);
        return next;
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loadReserve(input, false, "standard_fuel");
        loadReserve(input, true, "cryogenic_fuel");
    }

    private void loadReserve(ValueInput input, boolean cold, String key) {
        int legacy = Math.clamp(input.getIntOr(key, 0), 0, CAPACITY);
        int amount = input.getIntOr(key + "_mb", legacy * PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM);
        setReserveMb(cold, Math.clamp(amount, 0, CAPACITY_MB));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("standard_fuel_mb", reserveMb(false));
        output.putInt("cryogenic_fuel_mb", reserveMb(true));
    }
}
