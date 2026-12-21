package dev.astralindustries.industrial;

import dev.astralindustries.registry.Machines;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MachineMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_X = 40;
    public static final int PLAYER_INVENTORY_Y = 147;
    private static final int MACHINE_SLOT_Y = 48;

    private final MachineEntity.Kind kind;
    private final Container inventory;
    private final MachineEntity machine;
    private final DataSlot energyLow = DataSlot.standalone();
    private final DataSlot energyHigh = DataSlot.standalone();
    private final DataSlot work = DataSlot.standalone();
    private final DataSlot machineLink = DataSlot.standalone();
    private final DataSlot darkEnergyPairs = DataSlot.standalone();
    private final DataSlot fluidInput = DataSlot.standalone();
    private final DataSlot fluidOutput = DataSlot.standalone();

    public MachineMenu(int id, Inventory player, RegistryFriendlyByteBuf buf) {
        this(id, player, buf.readEnum(MachineEntity.Kind.class), null);
    }

    public MachineMenu(int id, Inventory player, MachineEntity machine) {
        this(id, player, machine.kind(), machine);
    }

    private MachineMenu(int id, Inventory player, MachineEntity.Kind kind, MachineEntity machine) {
        super(Machines.MENU.get(), id);
        this.kind = kind;
        this.machine = machine;
        inventory = machine == null ? new SimpleContainer(kind.slots) : machine.inventory();
        for (int index = 0; index < kind.inputSlots; index++) {
            int slot = index;
            int x = switch (kind) {
                case GENERATOR -> 152;
                case ALLOY_SMELTER, AEROSPACE_FORGE, ANTIMATTER_SYNTHESIZER -> 103 + slot * 49;
                default -> 116;
            };
            addSlot(new Slot(inventory, slot, x, MACHINE_SLOT_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return acceptsInput(slot, stack); }
            });
        }
        if (kind.processesRecipes()) {
            int x = kind.inputSlots == 2 ? 201 : 188;
            addSlot(new Slot(inventory, kind.inputSlots, x, MACHINE_SLOT_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addStandardInventorySlots(player, PLAYER_INVENTORY_X, PLAYER_INVENTORY_Y);
        addDataSlot(energyLow);
        addDataSlot(energyHigh);
        addDataSlot(work);
        if (kind == MachineEntity.Kind.ANTIMATTER_SYNTHESIZER || kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) {
            addDataSlot(machineLink);
        }
        if (kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) addDataSlot(darkEnergyPairs);
        if (hasFluidTanks()) {
            if (kind != MachineEntity.Kind.OIL_PUMP) addDataSlot(fluidInput);
            addDataSlot(fluidOutput);
        }
        if (machine != null) synchronize();
    }

    private void synchronize() {
        energyLow.set(machine.stored() & 0xffff);
        energyHigh.set(machine.stored() >>> 16);
        work.set(kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER
                ? machine.workRemaining() * 100 / kind.workTicks : machine.workRemaining());
        if (kind == MachineEntity.Kind.ANTIMATTER_SYNTHESIZER) machineLink.set(machine.synthesisLink().ordinal());
        if (kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) {
            machineLink.set(machine.darkEnergyLink().ordinal());
            darkEnergyPairs.set(machine.darkEnergyPairs());
        }
        if (hasFluidTanks()) {
            var tanks = machine.fluidTanks();
            fluidInput.set(tanks.getAmountAsInt(MachineFluidTanks.INPUT));
            fluidOutput.set(tanks.getAmountAsInt(MachineFluidTanks.OUTPUT));
        }
    }

    @Override public void broadcastChanges() {
        if (machine != null) synchronize();
        super.broadcastChanges();
    }

    public MachineEntity.Kind kind() { return kind; }
    public int energy() { return (energyHigh.get() << 16) | (energyLow.get() & 0xffff); }
    public int capacity() { return kind.capacity; }
    public int work() { return work.get(); }
    public int inputSlotCount() { return kind.inputSlots; }
    public boolean processesRecipes() { return kind.processesRecipes(); }
    public boolean hasFluidTanks() { return kind.handlesFluids(); }
    public int fluidInput() { return fluidInput.get(); }
    public int fluidOutput() { return fluidOutput.get(); }
    public int fluidCapacity() { return MachineFluidTanks.CAPACITY; }
    public MachineEntity.SynthesisLink synthesisLink() { return MachineEntity.SynthesisLink.values()[machineLink.get()]; }
    public MachineEntity.DarkEnergyLink darkEnergyLink() { return MachineEntity.DarkEnergyLink.values()[machineLink.get()]; }
    public int darkEnergyPairs() { return darkEnergyPairs.get(); }
    public int progressPercent() {
        if (kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) return work();
        return kind.processesRecipes() ? work() * 100 / kind.workTicks : 0;
    }

    private boolean acceptsInput(int slot, ItemStack stack) {
        return machine == null ? kind.accepts(slot, stack) : machine.acceptsInput(slot, stack);
    }

    private boolean acceptsAnyInput(ItemStack stack) {
        for (int slot = 0; slot < kind.inputSlots; slot++) {
            if (acceptsInput(slot, stack)) return true;
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        if (index < kind.slots) {
            if (!moveItemStackTo(stack, kind.slots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (acceptsAnyInput(stack)) {
            boolean moved = false;
            for (int input = 0; input < kind.inputSlots && !stack.isEmpty(); input++) {
                if (acceptsInput(input, stack)) moved |= moveItemStackTo(stack, input, input + 1, false);
            }
            if (!moved) return ItemStack.EMPTY;
        } else {
            int hotbar = slots.size() - 9;
            boolean moved = index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false)
                    : moveItemStackTo(stack, kind.slots, hotbar, false);
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
