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
        tickAris();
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
    static final int AI_OFF=0, AI_READY=1, AI_RESERVE=2, AI_FULL=3, AI_NO_ROCKET=4, AI_MANUAL=5, AI_FOREIGN=6, AI_NO_MODULE=7, AI_UNAVAILABLE=8, AI_INACTIVE=9, AI_ENERGY=10, AI_RANGE=11;
    private java.util.UUID aiOwner;
    private int aiMask, aiReserve=4;
    private long aiNext;
    int aiReserve(){return aiReserve;}
    boolean aiEnabled(boolean cold){return (aiMask&(cold?2:1))!=0;}
    boolean aiOwnedBy(Player p){return aiOwner==null||aiOwner.equals(p.getUUID());}
    int aiStatus(Player p, BoardableRocketEntity rocket, boolean cold){
        if(!aiOwnedBy(p))return AI_FOREIGN;
        if(!aiEnabled(cold))return AI_OFF;
        if (!(level instanceof net.minecraft.server.level.ServerLevel l))return AI_UNAVAILABLE;
        if(rocket==null)return AI_NO_ROCKET;
        if(active(cold))return AI_MANUAL;
        var item=rocket.getItem();
        if((cold?RocketItem.cryogenicFuel(item):RocketItem.fuelLevel(item)) >= (cold?RocketItem.cryogenicCapacity(item):RocketItem.fuelCapacity(item)))return AI_FULL;
        if(reserve(cold)<=aiReserve)return AI_RESERVE;
        return switch(dev.astralindustries.aris.ArisModuleTasks.state(l,p,getBlockPos(),false,dev.astralindustries.aris.ArisModuleTasks.FUEL_COST)){
            case READY -> AI_READY;case NO_MODULE -> AI_NO_MODULE;case UNAVAILABLE -> AI_UNAVAILABLE;case INACTIVE -> AI_INACTIVE;case ENERGY -> AI_ENERGY;case RANGE -> AI_RANGE;
        };
    }
    boolean aiToggle(Player p,BoardableRocketEntity rocket,boolean cold){
        if(!aiOwnedBy(p)||!(level instanceof net.minecraft.server.level.ServerLevel l))return false;
        int bit=cold?2:1;
        if(aiEnabled(cold)){aiMask &=~bit;if(aiMask==0)aiOwner=null;setChanged();return true;}
        if(rocket==null||!(cold?RocketItem.cryogenicCapacity(rocket.getItem())>0:RocketItem.fuelCapacity(rocket.getItem())>0))return false;
        if(dev.astralindustries.aris.ArisModuleTasks.state(l,p,getBlockPos(),false,dev.astralindustries.aris.ArisModuleTasks.FUEL_COST)==dev.astralindustries.aris.ArisModuleTasks.State.NO_MODULE)return false;
        aiOwner=p.getUUID();aiMask|=bit;aiNext=l.getGameTime()+20;setChanged();return true;
    }
    boolean aiCycleReserve(Player p, BoardableRocketEntity rocket){
        if(!aiOwnedBy(p)||rocket==null||!(level instanceof net.minecraft.server.level.ServerLevel l))return false;
        if(dev.astralindustries.aris.ArisModuleTasks.state(l,p,getBlockPos(),false,dev.astralindustries.aris.ArisModuleTasks.FUEL_COST)==dev.astralindustries.aris.ArisModuleTasks.State.NO_MODULE)return false;
        aiReserve=switch(aiReserve){case 0->4;case 4->8;case 8->16;default->0;};setChanged();return true;
    }
    private void tickAris(){
        if(aiMask==0||aiOwner==null||!(level instanceof net.minecraft.server.level.ServerLevel l)||l.getGameTime()<aiNext)return;
        aiNext=l.getGameTime()+20;
        Player p=l.getPlayerByUUID(aiOwner);if(p==null||p.distanceToSqr(getBlockPos().getX()+.5,getBlockPos().getY()+.5,getBlockPos().getZ()+.5)>24*24)return;
        BoardableRocketEntity rocket=LaunchFuelModuleBlock.dockedRocket(l,getBlockPos(),getBlockState(),p);
        for(int i=0;i<2;i++){
            boolean cold=(i+(int)(l.getGameTime()/20))%2!=0;
            if(aiStatus(p,rocket,cold)!=AI_READY)continue;
            // The vehicle, matching reservoir and reserve floor were validated on this server thread.
            if(!dev.astralindustries.aris.ArisModuleTasks.spend(l,p,getBlockPos(),false,dev.astralindustries.aris.ArisModuleTasks.FUEL_COST))continue;
            ItemStack next=transfer(rocket.getItem(),cold);
            if(next.isEmpty())throw new IllegalStateException("Validated A.R.I.S. fuel transfer became invalid");
            rocket.setItem(next);
            break; // One unit per 20 ticks across both channels.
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

    private long nextFuelSoundTick = Long.MIN_VALUE;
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
        if (getLevel() instanceof net.minecraft.server.level.ServerLevel soundLevel && soundLevel.getGameTime() >= nextFuelSoundTick) {
            nextFuelSoundTick = soundLevel.getGameTime() + 60;
            dev.astralindustries.registry.AstralSounds.play(soundLevel, getBlockPos(),
                    dev.astralindustries.registry.AstralSounds.REFUEL.get(), 0.28f);
        }
        return next;
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loadReserve(input, false, "standard_fuel");
        loadReserve(input, true, "cryogenic_fuel");
        aiOwner=input.read("aris_owner",net.minecraft.core.UUIDUtil.CODEC).orElse(null);aiMask=aiOwner==null?0:input.getIntOr("aris_mask",0)&3;int saved=input.getIntOr("aris_reserve",4);aiReserve=saved==0||saved==4||saved==8||saved==16?saved:4;aiNext=0;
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
        if(aiOwner!=null)output.store("aris_owner",net.minecraft.core.UUIDUtil.CODEC,aiOwner);output.putInt("aris_mask",aiMask);output.putInt("aris_reserve",aiReserve);
    }
}
