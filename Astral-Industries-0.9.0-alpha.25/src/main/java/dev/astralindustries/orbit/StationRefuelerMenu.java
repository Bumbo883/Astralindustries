package dev.astralindustries.orbit;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.RocketItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class StationRefuelerMenu extends AbstractContainerMenu {
    public static final int TRANSFER = 0;
    public static final int RECEIVE = 1;
    public static final int NO_DELIVERY = -1;
    public static final int NO_RECEIVER = -2;
    private static final int ROCKET = 0;
    private static final int FUEL = 1;
    private static final int PLAYER_SLOTS = 2;

    private final ContainerLevelAccess access;
    private final Player owner;
    private final SimpleContainer inputs = new SimpleContainer(PLAYER_SLOTS);
    private final DataSlot cryogenic = DataSlot.standalone();
    private final DataSlot delivery = DataSlot.standalone();

    public StationRefuelerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, false);
    }

    private StationRefuelerMenu(int id, Inventory inventory, ContainerLevelAccess access, boolean cold) {
        super(Machines.STATION_REFUELER_MENU.get(), id);
        this.access = access;
        owner = inventory.player;
        cryogenic.set(cold ? 1 : 0);
        delivery.set(NO_RECEIVER);
        addDataSlot(cryogenic);
        addDataSlot(delivery);
        addSlot(new Slot(inputs, ROCKET, 249, 38) {
            @Override public boolean mayPlace(ItemStack stack) { return RocketItem.fuelCapacity(stack) > 0; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(inputs, FUEL, 249, 86) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(isCryogenic() ? AstralContent.CRYOGENIC_FUEL.get() : AstralContent.ROCKET_FUEL.get());
            }
        });
        addStandardInventorySlots(inventory, 66, 142);
        refreshDelivery();
    }

    static void open(ServerPlayer pilot, BlockPos pos, Component title, boolean cold) {
        var access = ContainerLevelAccess.create(pilot.level(), pos);
        pilot.openMenu(new SimpleMenuProvider((id, inventory, player) ->
                new StationRefuelerMenu(id, inventory, access, cold), title));
    }

    @Override public boolean stillValid(Player player) {
        return player == owner && stillValid(access, player,
                isCryogenic() ? Machines.CRYOGENIC_REFUELER.get() : Machines.STATION_REFUELER.get());
    }

    @Override public void broadcastChanges() {
        refreshDelivery();
        super.broadcastChanges();
    }

    private void refreshDelivery() {
        access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level) || isCryogenic() || FlightSite.at(level) != FlightSite.STATION) return;
            var logistics = OrbitalLogistics.get(level);
            var playerId = owner.getUUID();
            delivery.set(logistics.pending(playerId) == OrbitalLogistics.Payload.HABITAT
                    ? logistics.secondsRemaining(playerId, OrbitalLogistics.clock(level)) : NO_DELIVERY);
        });
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (access == ContainerLevelAccess.NULL || !stillValid(player)) return false;
        return access.evaluate((world, pos) -> {
            if (!(world instanceof ServerLevel level)) return false;
            var site = FlightSite.at(level);
            if (site == null || !site.isStation()) return false;
            if (button == RECEIVE && !isCryogenic() && site == FlightSite.STATION) {
                boolean received = OrbitalLogistics.get(level).receive(level, player) == InteractionResult.SUCCESS_SERVER;
                refreshDelivery();
                return received;
            }
            if (button != TRANSFER || !canTransfer()) return false;
            var rocket = inputs.getItem(ROCKET);
            if (isCryogenic()) {
                RocketItem.setCryogenicFuel(rocket, fuel(true) + CryogenicRefuelerBlock.UNITS_PER_CANISTER);
            } else {
                RocketItem.setFuelLevel(rocket, fuel(false) + 1);
            }
            inputs.getItem(FUEL).consume(1, player);
            inputs.setChanged();
            dev.astralindustries.registry.AstralSounds.refuel(level, pos);
            return true;
        }, false);
    }

    public boolean isCryogenic() { return cryogenic.get() == 1; }
    public int deliverySeconds() { return delivery.get(); }
    public boolean canTransfer() {
        var supply = inputs.getItem(FUEL);
        return !supply.isEmpty() && getSlot(FUEL).mayPlace(supply) && fuel(isCryogenic()) < capacity(isCryogenic());
    }

    public int fuel(boolean cold) {
        var rocket = inputs.getItem(ROCKET);
        return cold ? RocketItem.cryogenicFuel(rocket) : RocketItem.fuelLevel(rocket);
    }

    public int capacity(boolean cold) {
        var rocket = inputs.getItem(ROCKET);
        return cold ? RocketItem.cryogenicCapacity(rocket) : RocketItem.fuelCapacity(rocket);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        if (index < PLAYER_SLOTS) {
            if (!moveItemStackTo(stack, PLAYER_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, ROCKET, PLAYER_SLOTS, false)) {
            int hotbar = slots.size() - Inventory.getSelectionSize();
            if (!(index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false)
                    : moveItemStackTo(stack, PLAYER_SLOTS, hotbar, false))) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        access.execute((world, pos) -> {
            if (!world.isClientSide()) clearContainer(player, inputs);
        });
    }
}
