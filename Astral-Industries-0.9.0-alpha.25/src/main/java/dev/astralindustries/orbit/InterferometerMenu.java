package dev.astralindustries.orbit;

import dev.astralindustries.registry.Machines;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class InterferometerMenu extends AbstractContainerMenu {
    public static final int COMMISSION = 0;
    private static final int FIELDS_PER_ORBIT = 6;
    private static final int COLLECTORS = 0;
    private static final int STABILIZERS = 1;
    private static final int SECONDS = 2;
    private static final int SHIPMENT = 3;
    private static final int SHIPMENT_COUNT = 4;
    private static final int ORBIT_COMMISSIONED = 5;
    private final DataSlot workRate = DataSlot.standalone();

    private final Player owner;
    private final ContainerLevelAccess access;
    private final SimpleContainerData orbits = new SimpleContainerData(BlackHoleArray.ORBITS * FIELDS_PER_ORBIT);
    private final DataSlot commissioned = DataSlot.standalone();
    private final DataSlot installedPairs = DataSlot.standalone();
    private final DataSlot activePairs = DataSlot.standalone();
    private final DataSlot remainingCollectors = DataSlot.standalone();
    private final DataSlot remainingStabilizers = DataSlot.standalone();
    private final DataSlot remainingFuel = DataSlot.standalone();
    private final DataSlot awaitingCollectors = DataSlot.standalone();

    public InterferometerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public InterferometerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Machines.HORIZON_INTERFEROMETER_MENU.get(), id);
        this.owner = inventory.player;
        this.access = access;
        addDataSlots(orbits);
        addDataSlot(workRate);
        addDataSlot(commissioned);
        addDataSlot(installedPairs);
        addDataSlot(activePairs);
        addDataSlot(remainingCollectors);
        addDataSlot(remainingStabilizers);
        addDataSlot(remainingFuel);
        addDataSlot(awaitingCollectors);
        updateStatus();
    }

    public int collectors(int orbit) { return orbits.get(orbit * FIELDS_PER_ORBIT + COLLECTORS); }
    public int stabilizers(int orbit) { return orbits.get(orbit * FIELDS_PER_ORBIT + STABILIZERS); }
    public int remainingSeconds(int orbit) { return orbits.get(orbit * FIELDS_PER_ORBIT + SECONDS); }
    public int pendingCount(int orbit) { return orbits.get(orbit * FIELDS_PER_ORBIT + SHIPMENT_COUNT); }
    public boolean orbitCommissioned(int orbit) { return orbits.get(orbit * FIELDS_PER_ORBIT + ORBIT_COMMISSIONED) != 0; }
    public int workRate() { return workRate.get(); }
    public boolean commissioned() { return commissioned.get() != 0; }
    public int installedPairs() { return installedPairs.get(); }
    public int activePairs() { return activePairs.get(); }
    public int remainingCollectors() { return remainingCollectors.get(); }
    public int remainingStabilizers() { return remainingStabilizers.get(); }
    public int remainingFuel() { return remainingFuel.get(); }
    public boolean awaitingCollectors() { return awaitingCollectors.get() != 0; }

    public BlackHoleArray.Part pending(int orbit) {
        int part = orbits.get(orbit * FIELDS_PER_ORBIT + SHIPMENT);
        return part == 0 ? null : BlackHoleArray.Part.values()[part - 1];
    }

    private void updateStatus() {
        access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel server)) return;
            BlackHoleArray array = BlackHoleArray.get(server);
            long now = OrbitalLogistics.clock(server);
            commissioned.set(array.isCommissioned(now) ? 1 : 0);
            installedPairs.set(array.pairedCount());
            activePairs.set(array.activePairs());
            workRate.set(array.workRate());
            remainingCollectors.set(array.remainingCollectors());
            remainingStabilizers.set(array.remainingStabilizers());
            remainingFuel.set(array.remainingFuel());
            awaitingCollectors.set(array.awaitingCollectors() ? 1 : 0);
            for (int orbit = 0; orbit < BlackHoleArray.ORBITS; orbit++) {
                int offset = orbit * FIELDS_PER_ORBIT;
                orbits.set(offset + ORBIT_COMMISSIONED, array.orbitCommissioned(orbit) ? 1 : 0);
                orbits.set(offset + COLLECTORS, array.collectors(orbit));
                orbits.set(offset + STABILIZERS, array.stabilizers(orbit));
                orbits.set(offset + SECONDS, array.remainingSeconds(orbit, now));
                BlackHoleArray.Part pending = array.pending(orbit);
                orbits.set(offset + SHIPMENT, pending == null ? 0 : pending.ordinal() + 1);
                orbits.set(offset + SHIPMENT_COUNT, array.pendingCount(orbit));
            }
        });
    }

    @Override public void broadcastChanges() {
        updateStatus();
        super.broadcastChanges();
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }

    @Override public boolean stillValid(Player player) {
        return player == owner && !player.isSpectator() && InterferometerBlock.canOperate(player.level())
                && stillValid(access, player, Machines.HORIZON_INTERFEROMETER.get());
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        int orbit = button - COMMISSION; if (orbit < 0 || orbit >= BlackHoleArray.ORBITS || !stillValid(player)) return false;
        boolean changed = access.evaluate((level, pos) -> {
            if (!(level instanceof ServerLevel server) || server != player.level()) return false;
            return BlackHoleArray.get(server).commission(orbit, OrbitalLogistics.clock(server));
        }, false);
        updateStatus();
        return changed;
    }
}
