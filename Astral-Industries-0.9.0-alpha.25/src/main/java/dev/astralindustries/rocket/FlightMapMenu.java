package dev.astralindustries.rocket;

import dev.astralindustries.orbit.PlanetaryStations;
import dev.astralindustries.registry.Machines;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class FlightMapMenu extends AbstractContainerMenu {
    private static final FlightSite[] SITES = FlightSite.values();
    public static final int LINKED = SITES.length;
    public static final int PRACTICE = LINKED + 1;
    private static final int ROUTES = PRACTICE + 1;
    private static final int FUEL = 0;
    private static final int CRYOGENIC = 1;
    private static final int ORIGIN = 2;
    private static final int TIER = 3;
    private static final int LINKED_SITE = 4;
    private static final int FIRST_STATUS = 5;
    private static final int FIRST_DEPARTURE_FUEL = FIRST_STATUS + ROUTES;
    private static final int INVALID = -1;
    private final BoardableRocketEntity rocket;
    // A06 inc. 3: megastructure snapshot (server-authoritative, synced through this menu).
    private static final int DYSON_SECTORS = FIRST_DEPARTURE_FUEL + ROUTES;
    private static final int RING_PAIRS = DYSON_SECTORS + 1;
    private final SimpleContainerData data = new SimpleContainerData(RING_PAIRS + 1);
    private final Map<String, Integer> fuelPlans = new HashMap<>();
    private long lastFuelPlanRefresh = Long.MIN_VALUE;

    public FlightMapMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    FlightMapMenu(int id, Inventory inventory, BoardableRocketEntity rocket) {
        super(Machines.FLIGHT_MAP_MENU.get(), id);
        this.rocket = rocket;
        addDataSlots(data);
        if (rocket != null) refresh(inventory.player);
    }

    @Override public boolean stillValid(Player player) {
        return rocket == null || rocket.canPlanFlight(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override public void broadcastChanges() {
        if (rocket != null && rocket.level().getPlayerByUUID(rocket.getTarget()) instanceof ServerPlayer player) {
            refresh(player);
        }
        super.broadcastChanges();
    }

    private void refresh(Player player) {
        ItemStack stack = rocket.getItem();
        ServerLevel level = (ServerLevel) rocket.level();
        long now = level.getGameTime();
        if (lastFuelPlanRefresh == Long.MIN_VALUE || now - lastFuelPlanRefresh >= 100) {
            fuelPlans.clear();
            lastFuelPlanRefresh = now;
        }
        FlightSite origin = FlightSite.at(level);
        FlightSite linked = RocketLaunchPadBlock.hasLinkedRoute(stack, rocket.level(), rocket.blockPosition())
                ? RocketLaunchPadBlock.destinationSite(stack) : null;
        RocketProfile profile = RocketItem.profile(stack);
        data.set(FUEL, RocketItem.fuelLevel(stack));
        data.set(CRYOGENIC, RocketItem.cryogenicFuel(stack));
        data.set(ORIGIN, origin == null ? INVALID : origin.ordinal());
        data.set(TIER, profile == null ? 0 : profile.tier());
        data.set(LINKED_SITE, linked == null ? INVALID : linked.ordinal());
        var stations = PlanetaryStations.get(level);
        for (FlightSite site : SITES) {
            Status status = site == origin ? Status.HERE
                    : !FlightSite.canFly(profile, origin, site) ? Status.TIER
                    : site.surface() != null ? stations.commissioned(site, player.getUUID()) ? Status.READY
                        : stations.inTransit(site, player.getUUID()) ? Status.STATION_TRANSIT : Status.STATION_REQUIRED
                    : linked == site || (site == FlightSite.EARTH ? RocketLaunchPadBlock.registeredPad(player, site) != null : carriesChart(player, site)) ? Status.READY
                    : site == FlightSite.EARTH ? Status.NEEDS_DECK : Status.CHART;
            data.set(FIRST_STATUS + site.ordinal(), status.ordinal());
            updateDepartureFuel(player, site.ordinal(), status, site, profile);
        }
        Status linkedStatus = linked == null ? Status.NEEDS_DECK
                : !FlightSite.canFly(profile, origin, linked) ? Status.TIER
                : linked.surface() != null && !stations.commissioned(linked, player.getUUID()) ? status(linked.ordinal()) : Status.READY;
        data.set(FIRST_STATUS + LINKED, linkedStatus.ordinal());
        updateDepartureFuel(player, LINKED, linkedStatus, linked, profile);
        data.set(FIRST_STATUS + PRACTICE, linked == null && !rocket.isLandingModule() && RocketItem.destination(stack).isEmpty()
                ? Status.READY.ordinal() : Status.HERE.ordinal());
        data.set(FIRST_DEPARTURE_FUEL + PRACTICE, RocketLaunchPadBlock.FUEL_COST);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            data.set(DYSON_SECTORS, dev.astralindustries.orbit.DysonArray.get(server).completedSectors());
            data.set(RING_PAIRS, dev.astralindustries.orbit.BlackHoleArray.get(server)
                    .activePairs());
        }
    }

    private void updateDepartureFuel(Player player, int option, Status status, FlightSite target, RocketProfile profile) {
        int cost = 0;
        if (status == Status.READY) {
            String plan = target == destination(LINKED) ? RocketItem.destination(rocket.getItem())
                    : RocketLaunchPadBlock.chartRoute(target);
            // Throttle remote dock checks; launch always resolves the terrain again.
            cost = fuelPlans.computeIfAbsent(plan,
                    route -> RocketLaunchPadBlock.plannedDepartureFuel((ServerLevel) rocket.level(), target, profile, route, player));
        }
        data.set(FIRST_DEPARTURE_FUEL + option, cost);
    }

    private static boolean carriesChart(Player player, FlightSite destination) {
        if (FlightSite.fromChart(player.getOffhandItem()) == destination) return true;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (FlightSite.fromChart(stack) == destination) return true;
        }
        return false;
    }

    @Override public boolean clickMenuButton(Player player, int route) {
        if (route < 0 || route >= ROUTES || rocket == null
                || !(player instanceof ServerPlayer pilot) || !stillValid(player)) return false;
        refresh(player);
        if (status(route) != Status.READY) return false;
        FlightSite target = destination(route);
        String link = RocketItem.destination(rocket.getItem());
        String planned = route == PRACTICE ? "" : route == LINKED || target == destination(LINKED)
                ? link : RocketLaunchPadBlock.chartRoute(target);
        if (target != null) {
            int cost = RocketLaunchPadBlock.plannedDepartureFuel(pilot.level(), target, RocketItem.profile(rocket.getItem()), planned, pilot);
            fuelPlans.put(planned, cost);
            data.set(FIRST_DEPARTURE_FUEL + route, cost);
        }
        if (!hasDepartureFuel(route)) return false;
        if (!rocket.beginFlight(pilot, planned)) return false;
        pilot.closeContainer();
        return true;
    }

    public Status status(int route) {
        return Status.values()[data.get(FIRST_STATUS + route)];
    }

    public int tier() { return data.get(TIER); }
    public int dysonSectors() { return data.get(DYSON_SECTORS); }
    public int ringPairs() { return data.get(RING_PAIRS); }
    public FlightSite origin() { return siteAt(data.get(ORIGIN)); }

    public FlightSite destination(int route) {
        if (route == LINKED) return siteAt(data.get(LINKED_SITE));
        return siteAt(route);
    }

    public int fuelCost(int route) {
        FlightSite target = destination(route);
        return route == PRACTICE ? RocketLaunchPadBlock.FUEL_COST
                : origin() == null || target == null ? 0 : FlightSite.fuelCost(origin(), target);
    }

    public boolean usesCryogenic(int route) {
        FlightSite target = destination(route);
        return origin() != null && target != null && FlightSite.usesCryogenicFuel(origin(), target);
    }

    public int fuelAvailable(int route) {
        return data.get(usesCryogenic(route) ? CRYOGENIC : FUEL);
    }

    public boolean hasDepartureFuel(int route) {
        return fuelAvailable(route) >= departureFuel(route);
    }

    public int departureFuel(int route) { return data.get(FIRST_DEPARTURE_FUEL + route); }

    public int roundTripFuel(int route) {
        FlightSite target = destination(route);
        return origin() == null || target == null ? 0 : FlightSite.roundTripFuel(origin(), target);
    }

    public int transitSeconds(int route) {
        FlightSite target = destination(route);
        return origin() == null || target == null ? 0 : FlightSite.transitTicks(origin(), target) / 20;
    }

    private static FlightSite siteAt(int index) {
        return index >= 0 && index < SITES.length ? SITES[index] : null;
    }

    public enum Status { READY, HERE, TIER, CHART, NEEDS_DECK, STATION_REQUIRED, STATION_TRANSIT }
}
