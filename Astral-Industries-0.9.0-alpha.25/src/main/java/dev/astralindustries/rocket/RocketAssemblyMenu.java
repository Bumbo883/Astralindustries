package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class RocketAssemblyMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = RocketAssemblyRecipe.INPUT_COUNT;
    private static final int INVENTORY_START = RESULT_SLOT + 1;
    private static final RocketAssemblyRecipe[] RECIPES = RocketAssemblyRecipe.values();
    private final ContainerLevelAccess access;
    private final DataSlot selection = DataSlot.standalone();
    private final DataSlot level = DataSlot.standalone();
    private final ResultContainer result = new ResultContainer();
    private final SimpleContainer inputs = new SimpleContainer(RESULT_SLOT) {
        @Override public void setChanged() {
            super.setChanged();
            RocketAssemblyMenu.this.slotsChanged(this);
        }
    };

    public RocketAssemblyMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public RocketAssemblyMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Machines.ROCKET_ASSEMBLY_MENU.get(), id);
        this.access = access;
        level.set(access == ContainerLevelAccess.NULL ? 1 : benchLevelAtLocation());
        addDataSlot(selection);
        addDataSlot(level);
        for (int index = 0; index < RESULT_SLOT; index++) {
            int slot = index;
            int column = slot / RocketAssemblyRecipe.INPUT_ROWS;
            int row = slot % RocketAssemblyRecipe.INPUT_ROWS;
            addSlot(new Slot(inputs, slot, 209 + 39 * column, 33 + 18 * row) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return accepts(slot, stack);
                }
            });
        }
        addSlot(new Slot(result, 0, 261, 112) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) {
                return super.mayPickup(player) && (RocketAssemblyMenu.this.access == ContainerLevelAccess.NULL
                        || canAssemble(player));
            }

            @Override public boolean isFake() { return true; }

            @Override public void onTake(Player player, ItemStack stack) {
                access.execute((world, pos) -> {
                    if (!world.isClientSide() && canAssemble(player)) {
                        var recipe = selected();
                        for (int slot = 0; slot < RESULT_SLOT; slot++) {
                            inputs.getItem(slot).shrink(recipe.requirement(slot).getCount());
                        }
                        inputs.setChanged();
                    }
                });
                super.onTake(player, stack);
            }
        });
        addStandardInventorySlots(inventory, 66, 142);
    }

    public RocketAssemblyRecipe selected() { return RECIPES[selection.get()]; }
    public int benchLevel() { return level.get(); }

    private int benchLevelAtLocation() {
        return access.evaluate((world, pos) -> {
            var state = world.getBlockState(pos);
            return state.is(Machines.ROCKET_ASSEMBLY_BENCH.get()) ? state.getValue(RocketAssemblyBlock.BENCH_LEVEL) : 0;
        }, 0);
    }

    private boolean accepts(int slot, ItemStack stack) {
        ItemStack need = selected().requirement(slot);
        return !need.isEmpty() && stack.is(need.getItem());
    }

    private boolean canAssemble(Player player) {
        return stillValid(player) && benchLevelAtLocation() >= selected().benchLevel() && selected().matches(inputs);
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, Machines.ROCKET_ASSEMBLY_BENCH.get());
    }

    @Override public boolean clickMenuButton(Player player, int recipe) {
        if (access == ContainerLevelAccess.NULL || recipe < 0 || recipe >= RECIPES.length || !stillValid(player)) return false;
        selection.set(recipe);
        refreshResult();
        return true;
    }

    private void refreshResult() {
        int bench = benchLevelAtLocation();
        level.set(bench);
        result.setItem(0, bench >= selected().benchLevel() && selected().matches(inputs)
                ? selected().output() : ItemStack.EMPTY);
    }

    @Override public void broadcastChanges() {
        if (access != ContainerLevelAccess.NULL && benchLevelAtLocation() != level.get()) refreshResult();
        super.broadcastChanges();
    }

    @Override public void slotsChanged(Container container) {
        access.execute((world, pos) -> {
            if (!world.isClientSide()) refreshResult();
        });
        super.slotsChanged(container);
    }

    @Override public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot != RESULT_SLOT || input != ContainerInput.CLONE) super.clicked(slot, button, input, player);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;

        ItemStack moved = stack.copy();
        if (index < INVENTORY_START) {
            if (!moveItemStackTo(stack, INVENTORY_START, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int input = 0;
            while (input < RESULT_SLOT && !accepts(input, stack)) input++;
            if (input < RESULT_SLOT) {
                if (!moveItemStackTo(stack, input, input + 1, false)) return ItemStack.EMPTY;
            } else {
                int hotbar = slots.size() - Inventory.getSelectionSize();
                boolean transferred = index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false)
                        : moveItemStackTo(stack, INVENTORY_START, hotbar, false);
                if (!transferred) return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return moved;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        access.execute((world, pos) -> {
            if (!world.isClientSide()) {
                clearContainer(player, inputs);
                result.setItem(0, ItemStack.EMPTY);
            }
        });
    }
}
