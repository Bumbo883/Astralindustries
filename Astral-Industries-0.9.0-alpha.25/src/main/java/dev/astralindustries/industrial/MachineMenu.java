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
    public static final int PLAYER_INVENTORY_X = 44;
    public static final int PLAYER_INVENTORY_Y = 161;
    private static final int MACHINE_SLOT_Y = 48;

    private final MachineEntity.Kind kind;
    private final Container inventory;
    private final MachineEntity machine;
    public static final int INDUSTRIAL_TOGGLE=31,ENERGY_TOGGLE=32;private final DataSlot industrial=DataSlot.standalone(),energyPriority=DataSlot.standalone();private final Player operator;private final DataSlot energyLow = DataSlot.standalone();
    private final DataSlot energyHigh = DataSlot.standalone();
    private final DataSlot work = DataSlot.standalone();
    private final DataSlot capacityLow=DataSlot.standalone(),capacityHigh=DataSlot.standalone(), actualProgress=DataSlot.standalone(), displayState=DataSlot.standalone();
    private final DataSlot fluidInType=DataSlot.standalone(),fluidOutType=DataSlot.standalone(),rateLow=DataSlot.standalone(),rateHigh=DataSlot.standalone();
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
        this.kind = kind;operator=player.player;
        this.machine = machine;
        inventory = machine == null ? new SimpleContainer(kind.slots) : machine.inventory();
        for (int index = 0; index < kind.inputSlots; index++) {
            int slot = index;
            int x = switch(kind) {
                case GENERATOR -> 29;
                case OIL_REFINERY -> 24;
                default -> 27;
            };
            int y = switch(kind){
                case GENERATOR -> 58;
                case AEROSPACE_FORGE, ALLOY_SMELTER, ANTIMATTER_SYNTHESIZER -> slot==0?43:80;
                case OIL_REFINERY -> 43;
                default -> 66;
            };
            addSlot(new Slot(inventory, slot, x, y) {
                @Override public boolean mayPlace(ItemStack stack) { return acceptsInput(slot, stack); }
            });
        }
        if (kind.processesRecipes()) {
            int x=205; int y=kind==MachineEntity.Kind.OIL_REFINERY?43:66;
            addSlot(new Slot(inventory, kind.inputSlots, x, y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addStandardInventorySlots(player, PLAYER_INVENTORY_X, PLAYER_INVENTORY_Y);
        addDataSlot(industrial);addDataSlot(energyPriority);addDataSlot(energyLow);
        addDataSlot(energyHigh);
        addDataSlot(work); addDataSlot(capacityLow); addDataSlot(capacityHigh); addDataSlot(actualProgress); addDataSlot(displayState); addDataSlot(rateLow); addDataSlot(rateHigh);
        if (kind == MachineEntity.Kind.ANTIMATTER_SYNTHESIZER || kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) {
            addDataSlot(machineLink);
        }
        if (kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) addDataSlot(darkEnergyPairs);
        if (hasFluidTanks()) {
            if (kind != MachineEntity.Kind.OIL_PUMP) addDataSlot(fluidInput);
            addDataSlot(fluidOutput); addDataSlot(fluidInType); addDataSlot(fluidOutType);
        }
        if (machine != null) synchronize();
    }

    private void synchronize() {
        industrial.set(machine.industrialControl(operator));energyPriority.set(machine.energyControl(operator));energyLow.set(machine.stored() & 0xffff);
        energyHigh.set(machine.stored() >>> 16);
        int actualCapacity=machine.energy().getCapacityAsInt();
        capacityLow.set(actualCapacity & 0xffff); capacityHigh.set(actualCapacity >>> 16);
        actualProgress.set(kind.processesRecipes()?Math.clamp((int)(100L*machine.workRemaining()/Math.max(1,kind.workTicks())),0,100):0);
        var state=machine.getBlockState();
        boolean active=state.getValue(MachineBlock.ACTIVE); if(kind==MachineEntity.Kind.GENERATOR&&state.hasProperty(GeneratorBlock.BURNING))active=state.getValue(GeneratorBlock.BURNING);
        int display=active?1:kind.processesRecipes()&&machine.workRemaining()>0?2:kind.processesRecipes()&&!inventory.getItem(kind.inputSlots).isEmpty()?3:0;
        if(kind==MachineEntity.Kind.PRESSURE_CONTROLLER && state.hasProperty(LifeSupportBlock.PHASE))display=state.getValue(LifeSupportBlock.PHASE);
        if(kind==MachineEntity.Kind.ORBITAL_RECEIVER && state.hasProperty(ReceiverBlock.COLLECTING))display=state.getValue(ReceiverBlock.COLLECTING)?1:machine.stored()>=actualCapacity?3:0;
        if(state.hasProperty(AdvancedProcessBlock.PHASE)&&state.getValue(AdvancedProcessBlock.PHASE)==11)display=4;
        if(kind.handlesFluids()&&!active&&machine.workRemaining()==0&&machine.fluidTanks().getAmountAsInt(MachineFluidTanks.OUTPUT)>0)display=3;
        displayState.set(machine.industrialPaused()?5:display);
        int rate=kind==MachineEntity.Kind.ANTIMATTER_SYNTHESIZER?IndustrialConfig.ANTIMATTER_SYNTHESIS_FE_PER_TICK.get():kind==MachineEntity.Kind.DARK_ENERGY_RECEIVER?machine.darkEnergyWorkRate():0;
        rateLow.set(rate&0xffff);rateHigh.set(rate>>>16);
        work.set(kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER
                ? normalizedWork(machine.workRemaining(), kind.workTicks()) : machine.workRemaining());
        if (kind == MachineEntity.Kind.ANTIMATTER_SYNTHESIZER) machineLink.set(machine.synthesisLink().ordinal());
        if (kind == MachineEntity.Kind.DARK_ENERGY_RECEIVER) {
            machineLink.set(machine.darkEnergyLink().ordinal());
            darkEnergyPairs.set(machine.darkEnergyPairs());
        }
        if (hasFluidTanks()) {
            var tanks = machine.fluidTanks();
            fluidInput.set(tanks.getAmountAsInt(MachineFluidTanks.INPUT));
            fluidOutput.set(tanks.getAmountAsInt(MachineFluidTanks.OUTPUT));
            fluidInType.set(fluidInput.get()>0?ConduitVisual.fluidType(tanks.getResource(MachineFluidTanks.INPUT)):0);
            fluidOutType.set(fluidOutput.get()>0?ConduitVisual.fluidType(tanks.getResource(MachineFluidTanks.OUTPUT)):0);
        }
    }

    static int normalizedWork(int work, int total) {
        return Math.clamp((int)(100L * work / Math.max(1, total)), 0, 100);
    }

    @Override public void broadcastChanges() {
        if (machine != null) synchronize();
        super.broadcastChanges();
    }

    public MachineEntity.Kind kind() { return kind; }
    public int energy() { return (energyHigh.get() << 16) | (energyLow.get() & 0xffff); }
    public int capacity() { int c=(capacityHigh.get()<<16)|(capacityLow.get()&0xffff);return c>0?c:kind.capacity; }
    public int displayState(){return displayState.get();}
    public int fluidInputType(){return fluidInType.get();}
    public int fluidOutputType(){return fluidOutType.get();}
    public int synthesisRate(){return (rateHigh.get()<<16)|(rateLow.get()&0xffff);}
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
    public int darkEnergyWorkRate() { return (rateHigh.get() << 16) | (rateLow.get() & 0xffff); }
    public int progressPercent() {
        return actualProgress.get();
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

    public int industrialControl(){return industrial.get();}public int energyControl(){return energyPriority.get();} @Override public boolean clickMenuButton(Player p,int button){return p==operator&&machine!=null&&stillValid(p)&&(button==INDUSTRIAL_TOGGLE?machine.industrialToggle(p):button==ENERGY_TOGGLE&&machine.energyToggle(p)); } @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }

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


