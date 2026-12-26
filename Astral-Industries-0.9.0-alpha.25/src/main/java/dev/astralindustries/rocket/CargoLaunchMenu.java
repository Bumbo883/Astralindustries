package dev.astralindustries.rocket;

import dev.astralindustries.orbit.CargoMission;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CargoLaunchMenu extends AbstractContainerMenu {
    public static final int LAUNCH = 0;
    public static final int ABORT = 1;
    public static final int SELECT_TARGET = 2;
    public static final int AUTO_ROUTE = 3;
    public static final int LOAD_STOCK = 4;
    public static final int CLEAR_STOCK = 5;
    private static final int STATUS = 0;
    private static final int ROUTE = 1;
    private static final int FUEL = 2;
    private static final int COST = 3;
    private static final int SECONDS = 4;
    private static final int TARGET = 5;
    private static final int SECTOR = 6;
    private static final int CRYOGENIC = 7;
    private final Player owner;
    private final ContainerLevelAccess access;
    private final BoardableRocketEntity rocket;
    private static final int AUTO_ROUTE_STATE = 8;
    private static final int STOCK_COUNT = 9;
    private static final int STOCK_FIRST_1 = 10;
    private static final int STOCK_FIRST_2 = 11;
    private static final int STOCK_FIRST_3 = 12;
    private static final int BATCH = 13;
    private final SimpleContainerData data = new SimpleContainerData(14);

    public CargoLaunchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, null);
    }

    CargoLaunchMenu(int id, Inventory inventory, ContainerLevelAccess access, BoardableRocketEntity rocket) {
        super(Machines.CARGO_LAUNCH_MENU.get(), id);
        this.owner = inventory.player;
        this.access = access;
        this.rocket = rocket;
        addSlot(new Slot(rocket == null ? new SimpleContainer(1) : rocket.cargo(), 0, 370, 57) {
            @Override public boolean mayPlace(ItemStack stack) {
                return canLoad(owner) && CargoMission.of(stack) != null;
            }

            @Override public boolean mayPickup(Player player) { return player == owner && canLoad(player); }
            @Override public int getMaxStackSize() { return 1; }
        });
        addStandardInventorySlots(inventory, 122, 185);
        addDataSlots(data);
        refresh();
    }

    private boolean canLoad(Player player) {
        if (player.level().isClientSide()) {
            return switch (status()) {
                case NO_ROCKET, COUNTDOWN, ASCENT, RETURNING -> false;
                default -> true;
            };
        }
        return rocket != null && stillValid(player) && rocket.canHandleCargo(player);
    }

    @Override public boolean stillValid(Player player) {
        return player == owner && stillValid(access, player, Machines.CARGO_LAUNCH_CONTROL.get())
                && access.evaluate((level, pos) -> rocket == null
                        || CargoLaunchControlBlock.findCargo(level, pos, level.getBlockState(pos), player) == rocket, true);
    }

    private void refresh() {
        if (!(owner.level() instanceof ServerLevel level)) return;
        CargoMission mission = rocket == null ? null : rocket.cargoMission(level);
        data.set(STATUS, (rocket == null ? Status.NO_ROCKET : rocket.cargoStatus(level, owner)).ordinal());
        data.set(ROUTE, mission == null ? 0 : mission.route().ordinal() + 1);
        ItemStack vehicle = rocket == null ? ItemStack.EMPTY : rocket.getItem();
        boolean cryogenic = RocketItem.profile(vehicle) == RocketProfile.INTERSTELLAR_CARGO;
        data.set(CRYOGENIC, cryogenic ? 1 : 0);
        data.set(FUEL, cryogenic ? RocketItem.cryogenicFuel(vehicle) : RocketItem.fuelLevel(vehicle));
        data.set(COST, mission == null ? 0 : mission.fuel());
        data.set(TARGET, mission == null || mission.target() == null ? 0 : mission.target().ordinal() + 1);
        data.set(SECTOR, mission == null ? 0 : mission.sector() + 1);
        data.set(SECONDS, rocket == null ? 0 : rocket.cargoSeconds());
        data.set(AUTO_ROUTE_STATE, rocket != null && rocket.autoRoute() ? 1 : 0);
        data.set(STOCK_COUNT, rocket == null ? 0 : rocket.routeStockCount());
        var stock = rocket == null ? java.util.List.<ItemStack>of() : rocket.routeStockView();
        data.set(STOCK_FIRST_1, stockItemId(stock, 0));
        data.set(STOCK_FIRST_2, stockItemId(stock, 1));
        data.set(STOCK_FIRST_3, stockItemId(stock, 2));
        data.set(BATCH, mission == null ? 0 : mission.batch());
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    private static int stockItemId(java.util.List<ItemStack> stock, int index) {
        if (index >= stock.size()) return 0;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(stock.get(index).getItem()) + 1;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (rocket == null || !(player.level() instanceof ServerLevel level) || !stillValid(player)) return false;
        boolean changed = switch (button) {
            case LAUNCH -> rocket.beginCargo(level, player);
            case ABORT -> rocket.cancelCargo(level, player);
            case SELECT_TARGET -> rocket.nextCargoTarget(player);
            case AUTO_ROUTE -> {
                rocket.toggleAutoRoute(player);
                yield true;
            }
            case LOAD_STOCK -> rocket.loadRouteStock(player) > 0;
            case CLEAR_STOCK -> rocket.clearRouteStock(player);
            default -> false;
        };
        refresh();
        return changed;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public Status status() { return Status.values()[data.get(STATUS)]; }
    public Route route() { return data.get(ROUTE) == 0 ? null : Route.values()[data.get(ROUTE) - 1]; }
    public SurveyTarget target() { return data.get(TARGET) == 0 ? null : SurveyTarget.values()[data.get(TARGET) - 1]; }
    public int sector() { return data.get(SECTOR); }
    public boolean cryogenic() { return data.get(CRYOGENIC) != 0; }
    public int fuel() { return data.get(FUEL); }
    public int cost() { return data.get(COST); }
    public int seconds() { return data.get(SECONDS); }
    public boolean autoRoute() { return data.get(AUTO_ROUTE_STATE) != 0; }
    public int stockCount() { return data.get(STOCK_COUNT); }
    public int stockItemId(int index) {
        return switch (index) {
            case 0 -> data.get(STOCK_FIRST_1);
            case 1 -> data.get(STOCK_FIRST_2);
            case 2 -> data.get(STOCK_FIRST_3);
            default -> 0;
        };
    }
    public int batch() { return data.get(BATCH); }
}
