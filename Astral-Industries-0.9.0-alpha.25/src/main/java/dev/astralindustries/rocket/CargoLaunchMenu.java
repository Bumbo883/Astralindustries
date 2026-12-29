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
    public static final int SCHEDULE_30=6,SCHEDULE_60=7,SCHEDULE_120=8,CANCEL_SCHEDULE=9; private static final int STATUS = 0;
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
    private final SimpleContainerData data = new SimpleContainerData(21);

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
        if (player.level().isClientSide()) { if(scheduleHere())return false;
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
        data.set(COST,mission==null?0:rocket.cargoFuelQuote(level,owner,mission,rocket.cargoPad()));data.set(14,rocket==null?0:rocket.cargoBaseQuote(mission));data.set(15,rocket==null?0:rocket.lastCargoBase());data.set(16,rocket==null?0:rocket.lastCargoCost());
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
        var jobs=dev.astralindustries.aris.ArisMissionScheduleData.get(level);
        var job=jobs.job(owner.getUUID());var unit=dev.astralindustries.aris.ArisRegistry.get(level).record(owner.getUUID());
        boolean module=unit!=null&&unit.tier()>=3&&unit.missionModule().is(dev.astralindustries.aris.ArisContent.MISSION_MODULE.get());
        boolean here=job!=null&&rocket!=null&&job.matches(rocket.getUUID(),level);
        data.set(17,job!=null?(here?2:3):module?1:0);
        data.set(18,job==null?0:(int)Math.min(120,Math.max(0,(job.due()-dev.astralindustries.orbit.OrbitalLogistics.clock(level)+19)/20)));
        int reason=0;
        if(here&&scheduleSeconds()==0)reason=rocket.scheduleReason(level,owner,job);
        if(job==null&&rocket!=null&&module){int cost=dev.astralindustries.aris.ArisMissionScheduleData.COST+(baseCost()>cost()?dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST:0);var state=dev.astralindustries.aris.ArisModuleTasks.missionState(level,owner,rocket.cargoPad(),cost);if(state!=dev.astralindustries.aris.ArisModuleTasks.State.READY)reason=3+state.ordinal();}
        data.set(19,reason);data.set(20,here&&rocket.scheduledAscent()?1:0);if(here){data.set(COST,job.fuel());data.set(14,job.base());data.set(BATCH,job.batch());}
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
        if (!(player.level() instanceof ServerLevel level) || !stillValid(player)) return false;
        if(button==CANCEL_SCHEDULE){
            var d=dev.astralindustries.aris.ArisMissionScheduleData.get(level);var j=d.job(player.getUUID());
            if(j==null)return false;
            var targetLevel=level.getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(j.dimension())));
            if(targetLevel!=null&&targetLevel.getEntity(j.rocket()) instanceof BoardableRocketEntity r){
                if(r.scheduledAscent())return false;
                boolean changed=r.cancelScheduleForOwner(targetLevel,player.getUUID());refresh();return changed;

            }
            boolean changed=d.clear(player.getUUID(),j);refresh();return changed;
        }
        if(rocket==null)return false;
        boolean changed = switch (button) {
            case SCHEDULE_30,SCHEDULE_60,SCHEDULE_120 -> rocket.scheduleCargo(level,player,button==SCHEDULE_30?30:button==SCHEDULE_60?60:120); case LAUNCH -> rocket.beginCargo(level, player);
            case ABORT -> rocket.cancelCargo(level, player);
            case SELECT_TARGET -> rocket.nextCargoTarget(player);
            case AUTO_ROUTE -> {
                if(rocket.hasSchedule())yield false;rocket.toggleAutoRoute(player);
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
    public int cost() { return data.get(COST); } public int baseCost(){return data.get(14);} public int lastBase(){return data.get(15);} public int lastCost(){return data.get(16);}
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
    public int batch() { return data.get(BATCH); } public int scheduleState(){return data.get(17);} public boolean scheduleHere(){return scheduleState()==2;} public int scheduleSeconds(){return data.get(18);} public int scheduleReason(){return data.get(19);} public boolean scheduledAscent(){return data.get(20)!=0;}
}
