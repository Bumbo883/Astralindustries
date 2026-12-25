package dev.astralindustries.rocket;

import dev.astralindustries.industrial.PropellantFluids;
import dev.astralindustries.registry.Machines;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class LaunchFuelMenu extends AbstractContainerMenu {
    public static final int TRANSFER_STANDARD = 0;
    public static final int TRANSFER_CRYOGENIC = 1;
    private static final int RESERVE = 0;
    private static final int FUEL = 2;
    private static final int CAPACITY = 4;
    private static final int TRIP = 6;
    private static final int TARGET = 7;
    private static final int ROUTE_TYPE = 8;
    private static final int PROFILE = 9;
    private final LaunchFuelModuleEntity module;
    private final ContainerLevelAccess access;
    private final Player owner;
    private final SimpleContainerData data = new SimpleContainerData(12);

    public LaunchFuelMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    LaunchFuelMenu(int id, Inventory inventory, LaunchFuelModuleEntity module) {
        super(Machines.LAUNCH_FUEL_MENU.get(), id);
        this.module = module;
        owner = inventory.player;
        access = module == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(owner.level(), module.getBlockPos());
        addDataSlots(data);
        if (module != null) refresh();
    }

    @Override public boolean stillValid(Player player) {
        return (module == null || !module.isRemoved()) && stillValid(access, player, Machines.LAUNCH_FUEL_MODULE.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override public void broadcastChanges() {
        if (module != null && stillValid(owner)) refresh();
        super.broadcastChanges();
    }

    private BoardableRocketEntity dockedRocket() {
        var pos = module.getBlockPos();
        return LaunchFuelModuleBlock.dockedRocket(owner.level(), pos, module.getBlockState(), owner);
    }

    private void refresh() {
        BoardableRocketEntity docked = dockedRocket();
        ItemStack rocket = docked == null ? ItemStack.EMPTY : docked.getItem();
        RocketProfile profile = RocketItem.profile(rocket);
        data.set(RESERVE, module.reserveMb(false));
        data.set(RESERVE + 1, module.reserveMb(true));
        data.set(FUEL, RocketItem.fuelLevel(rocket));
        data.set(FUEL + 1, RocketItem.cryogenicFuel(rocket));
        data.set(CAPACITY, RocketItem.fuelCapacity(rocket));
        data.set(CAPACITY + 1, RocketItem.cryogenicCapacity(rocket));
        data.set(PROFILE, profile == null ? 0 : profile.ordinal() + 1);
        data.set(10, docked != null && module.active(false) ? 1 : 0);
        data.set(11, docked != null && module.active(true) ? 1 : 0);

        FlightSite origin = FlightSite.at(owner.level());
        FlightSite target = FlightSite.fromChart(owner.getOffhandItem());
        if (target == null || target == origin) target = RocketLaunchPadBlock.destinationSite(rocket);
        boolean valid = FlightSite.canFly(profile, origin, target);
        data.set(TRIP, valid ? FlightSite.roundTripFuel(origin, target) : 0);
        data.set(TARGET, valid ? target.ordinal() + 1 : 0);
        data.set(ROUTE_TYPE, valid && FlightSite.usesCryogenicFuel(origin, target) ? 1 : 0);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (module == null || player != owner || !stillValid(player)
                || (button != TRANSFER_STANDARD && button != TRANSFER_CRYOGENIC)) return false;
        BoardableRocketEntity docked = dockedRocket();
        if (docked == null) return false;
        if (!module.toggleTransfer(docked, owner, button == TRANSFER_CRYOGENIC)) return false;
        refresh();
        return true;
    }

    public int reserveMb(boolean cold) { return data.get(RESERVE + (cold ? 1 : 0)); }
    public int reserve(boolean cold) { return reserveMb(cold) / PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM; }
    public int fuel(boolean cold) { return data.get(FUEL + (cold ? 1 : 0)); }
    public int capacity(boolean cold) { return data.get(CAPACITY + (cold ? 1 : 0)); }
    public boolean transferring(boolean cold) { return data.get(cold ? 11 : 10) != 0; }
    public int roundTripFuel() { return data.get(TRIP); }
    public boolean tripUsesCryogenics() { return data.get(ROUTE_TYPE) == 1; }

    public FlightSite destination() {
        int id = data.get(TARGET);
        return id == 0 ? null : FlightSite.values()[id - 1];
    }

    public RocketProfile profile() {
        int id = data.get(PROFILE);
        return id == 0 ? null : RocketProfile.values()[id - 1];
    }
}
