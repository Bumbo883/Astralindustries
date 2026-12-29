package dev.astralindustries.orbit;

import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.orbit.PlanetaryMissionData.PlanetState;
import dev.astralindustries.orbit.OrbitalLogistics.Payload;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PlanetaryControllerMenu extends AbstractContainerMenu {
    public static final int CLAIM = 2;
    public static final int NEXT_RELAY = 3;
    public static final int SELECT_SITE = 10;
    public static final int CALIBRATE_DYSON = 100;
    private final DataSlot calibrationReady = DataSlot.standalone();
    private final SimpleContainerData calibrationStates = new SimpleContainerData(DysonArray.SECTORS);
    private FlightSite selected = FlightSite.MOON;
    private final DataSlot site = DataSlot.standalone();
    private final DataSlot roverX = DataSlot.standalone();
    private final DataSlot roverZ = DataSlot.standalone();
    private final DataSlot droneRuns = DataSlot.standalone();
    private final DataSlot eventideCampaign=DataSlot.standalone(),eventideUnlocked=DataSlot.standalone(),eventideResurvey=DataSlot.standalone(),eventideCost=DataSlot.standalone();

    private final boolean dysonOnly;
    private final Player owner;
    private final ContainerLevelAccess access;
    private final DataSlot status = DataSlot.standalone();
    private final DataSlot seconds = DataSlot.standalone();
    private final DataSlot satellites = DataSlot.standalone();
    private final DataSlot rovers = DataSlot.standalone();
    private final DataSlot mapped = DataSlot.standalone();
    private final DataSlot discoveries = DataSlot.standalone();
    private final DataSlot sensor = DataSlot.standalone();
    private final DataSlot pendingScan = DataSlot.standalone();
    private final SimpleContainerData mineralReserves = new SimpleContainerData(3);
    private final DataSlot earth = DataSlot.standalone();
    private final DataSlot communications = DataSlot.standalone();
    private final DataSlot survey = DataSlot.standalone();
    private final DataSlot collectors = DataSlot.standalone();
    private final DataSlot solarRate = DataSlot.standalone();
    private final DataSlot wing = DataSlot.standalone();
    private final DataSlot shipment = DataSlot.standalone();
    private final DataSlot shipmentSeconds = DataSlot.standalone();
    private final DataSlot receiverCapacity = DataSlot.standalone();
    private final DataSlot lunarExpeditions = DataSlot.standalone();
    private final DataSlot marsExpeditions = DataSlot.standalone();
    private final SimpleContainerData dysonSectors = new SimpleContainerData(DysonArray.SECTORS * 3 + 3);
    private long capacityChecked = Long.MIN_VALUE;

    public PlanetaryControllerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, false);
    }

    public PlanetaryControllerMenu(int id, Inventory inventory, boolean dysonOnly) {
        this(id, inventory, ContainerLevelAccess.NULL, dysonOnly);
    }

    public PlanetaryControllerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        this(id, inventory, access, false);
    }

    public PlanetaryControllerMenu(int id, Inventory inventory, ContainerLevelAccess access, boolean dysonOnly) {
        super(dysonOnly ? Machines.DYSON_CONTROLLER_MENU.get() : Machines.PLANETARY_CONTROLLER_MENU.get(), id);
        this.dysonOnly = dysonOnly;
        this.owner = inventory.player;
        this.access = access;
        addDataSlot(site);
        addDataSlot(roverX);
        addDataSlot(roverZ);
        addDataSlot(droneRuns);addDataSlot(eventideCampaign);addDataSlot(eventideUnlocked);addDataSlot(eventideResurvey);addDataSlot(eventideCost);
        site.set(FlightSite.MOON.ordinal());
        addDataSlot(status);
        addDataSlot(seconds);
        addDataSlot(satellites);
        addDataSlot(rovers);
        addDataSlot(mapped);
        addDataSlot(discoveries);
        addDataSlot(sensor);
        addDataSlot(pendingScan);
        addDataSlots(mineralReserves);
        addDataSlot(earth);
        addDataSlot(communications);
        addDataSlot(survey);
        addDataSlot(collectors);
        addDataSlot(solarRate);
        addDataSlot(wing);
        addDataSlot(shipment);
        addDataSlot(shipmentSeconds);
        addDataSlot(receiverCapacity);
        addDataSlot(lunarExpeditions);
        addDataSlot(marsExpeditions);
        addDataSlots(dysonSectors);
        addDataSlots(calibrationStates);
        addDataSlot(calibrationReady);
        updateStatus();
    }

    public boolean dysonOnly() { return dysonOnly; }
    public MissionStatus missionStatus() { return MissionStatus.values()[status.get()]; }
    public FlightSite site() { return FlightSite.values()[site.get()]; }
    public int roverX() { return roverX.get(); }
    public int roverZ() { return roverZ.get(); }
    public int droneRuns() { return droneRuns.get(); } public int eventideCampaign(){return eventideCampaign.get();}public boolean eventideUnlocked(){return eventideUnlocked.get()!=0;}public boolean eventideResurvey(){return eventideResurvey.get()!=0;}public int eventideCost(){return eventideCost.get();}
    public int remainingSeconds() { return seconds.get(); }
    public int activeSatellites() { return satellites.get(); }
    public int surfaceRovers() { return rovers.get(); }
    public int mappedPercent() { return mapped.get() * 100 / PlanetState.TOTAL_SECTORS; }
    public int mappedSectors() { return mapped.get(); }
    public int discoveryTier() { return discoveries.get(); }
    public int sensorTier() { return sensor.get(); }
    public int mineralReserve(int tier) { return mineralReserves.get(tier - 1); }
    public int pendingSatelliteCoverage() { return pendingScan.get(); }
    public boolean canClaimMissions() { return !dysonOnly && earth.get() != 0; }
    public int communicationSatellites() { return communications.get(); }
    public int surveySatellites() { return survey.get(); }
    public int solarCollectors() { return collectors.get(); }
    public int solarRate() { return solarRate.get(); }
    public boolean hasStationWing() { return wing.get() != 0; }
    public Payload shipment() { return shipment.get() == 0 ? null : Payload.values()[shipment.get() - 1]; }
    public int shipmentSeconds() { return shipmentSeconds.get(); }
    public int receiverCapacity() { return receiverCapacity.get(); }
    public int dysonCalibrationState(int sector) { return calibrationStates.get(sector); }
    public boolean canCalibrateDyson() { return calibrationReady.get() != 0; }
    public int dysonCollectors(int sector) { return dysonSectors.get(sector * 3); }
    public int dysonSegments(int sector) { return dysonSectors.get(sector * 3 + 1); }
    public int dysonSeconds(int sector) { return dysonSectors.get(sector * 3 + 2); }
    public int dysonRemainingParts() { return dysonSectors.get(DysonArray.SECTORS * 3); }
    public int dysonRemainingFuel() { return dysonSectors.get(DysonArray.SECTORS * 3 + 1); }
    public boolean dysonAwaitingCollectors() { return dysonSectors.get(DysonArray.SECTORS * 3 + 2) != 0; }
    public boolean lunarObjectiveDone(int index) { return (lunarExpeditions.get() & (1 << index)) != 0; }
    public int lunarObjectivesDone() { return Integer.bitCount(lunarExpeditions.get()); }
    public int marsExpeditions() { return marsExpeditions.get(); }

    private void updateStatus() {
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel server) {
                PlanetaryMissionData data = PlanetaryMissionData.get(server);
                long now = OrbitalLogistics.clock(server);
                earth.set(server.dimension().equals(Level.OVERWORLD) ? 1 : 0);
                site.set(selected.ordinal());
                var target = SurveyTarget.at(selected);
                MissionStatus mission = target == null ? MissionStatus.IDLE : data.view(target, owner.getUUID(), now);
                status.set(mission.ordinal());
                seconds.set(target == null ? 0 : (int) Math.clamp(
                        (data.remaining(target, owner.getUUID(), now) + 19) / 20, 0, Short.MAX_VALUE));
                PlanetState planet = data.planet(target, owner.getUUID());
                int pendingSatellite = mission == MissionStatus.SATELLITE_READY ? 1 : 0;
                int pendingRover = mission == MissionStatus.ROVER_READY ? 1 : 0;
                int payloadTier = data.payloadTier(target, owner.getUUID());
                int scan = PlanetState.satelliteCoverage(payloadTier);
                pendingScan.set((mission == MissionStatus.SATELLITE_IN_FLIGHT || mission == MissionStatus.SATELLITE_READY)
                        ? Math.min(scan, PlanetState.TOTAL_SECTORS - planet.mappedSectors()) : 0);
                int pendingSurvey = pendingSatellite * scan + pendingRover * payloadTier;
                int bestSensor = Math.max(planet.sensorTier(), pendingSatellite * payloadTier);
                sensor.set(bestSensor);
                satellites.set(Math.max(Math.min(PlanetState.MAX_ASSETS, planet.activeSatellites() + pendingSatellite),
                        target == SurveyTarget.MOON && OrbitalProgress.hasSatellite(owner) ? 1 : 0));
                rovers.set(planet.surfaceRovers() + pendingRover);
                droneRuns.set(planet.droneRuns());
                for (int tier = 1; tier <= 3; tier++) mineralReserves.set(tier - 1, planet.remainingMineral(target,tier));
                eventideCampaign.set(planet.surveyCampaign());eventideUnlocked.set(dev.astralindustries.eventide.EventideExpeditionData.get(server).complete(owner.getUUID())?1:0);eventideResurvey.set(target==SurveyTarget.EVENTIDE&&planet.canReprospectEventide()?1:0);eventideCost.set(dev.astralindustries.industrial.IndustrialConfig.SATELLITE_FUEL.get()+SurveyTarget.EVENTIDE.fuelSurcharge());
                int sectors = Math.min(PlanetState.TOTAL_SECTORS, planet.mappedSectors() + pendingSurvey);
                mapped.set(sectors);
                discoveries.set(PlanetState.discoveryTier(sectors, bestSensor));
                if (target != null && target.hasSurfaceRelay() && rovers.get() > 0) {
                    var waypoint = target.roverSite(server.getSeed(), rovers.get(), planet.relayIndex());
                    roverX.set(waypoint.getX());
                    roverZ.set(waypoint.getZ());
                } else { roverX.set(0); roverZ.set(0);
                }
                OrbitalLogistics orbital = OrbitalLogistics.get(server);
                orbital.update(now);
                communications.set(orbital.count(Payload.COMMUNICATIONS));
                survey.set(orbital.surveySatellites());
                var dyson = DysonArray.get(server);
                dyson.deliver(now);
                collectors.set(orbital.count(Payload.SOLAR) + dyson.collectorCount());
                solarRate.set(dyson.generation(orbital.solarRate()));
                if (capacityChecked == Long.MIN_VALUE || now - capacityChecked >= 20) {
                    receiverCapacity.set(DysonArray.receiverCapacity(server));
                    capacityChecked = now;
                }
                for (int sector = 0; sector < DysonArray.SECTORS; sector++) {
                    calibrationStates.set(sector, dyson.calibrationState(sector));
                    dysonSectors.set(sector * 3, dyson.collectors(sector));
                    dysonSectors.set(sector * 3 + 1, dyson.segments(sector));
                    dysonSectors.set(sector * 3 + 2, dyson.remainingSeconds(sector, now));
                }
                calibrationReady.set(dysonOnly && FlightSite.at(server) == FlightSite.STATION
                        && receiverCapacity.get() == DysonArray.ADVANCED_CAPACITY
                        && calibrationBattery(server, pos) != null ? 1 : 0);
                dysonSectors.set(DysonArray.SECTORS * 3, dyson.remainingParts());
                dysonSectors.set(DysonArray.SECTORS * 3 + 1, dyson.remainingFuel());
                dysonSectors.set(DysonArray.SECTORS * 3 + 2, dyson.awaitingCollectors() ? 1 : 0);
                lunarExpeditions.set(OrbitalProgress.objectiveBitmask(owner));
                marsExpeditions.set(OrbitalProgress.marsBitmask(owner));
                wing.set(orbital.count(Payload.HABITAT));
                Payload pending = orbital.pending(owner.getUUID());
                shipment.set(pending == null ? 0 : pending.ordinal() + 1);
                shipmentSeconds.set(orbital.secondsRemaining(owner.getUUID(), now));
            }
        });
    }

    @Override public void broadcastChanges() {
        updateStatus();
        super.broadcastChanges();
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }

    @Override public boolean stillValid(Player player) {
        return player == owner && stillValid(access, player, dysonOnly ? Machines.DYSON_CONTROLLER.get() : Machines.PLANETARY_CONTROLLER.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || !(player.level() instanceof ServerLevel)) return false;
        int calibration = button - CALIBRATE_DYSON;
        if (calibration >= 0 && calibration < DysonArray.SECTORS) {
            if (!dysonOnly) return false;
            return access.evaluate((level, pos) -> {
                if (!(level instanceof ServerLevel server) || FlightSite.at(server) != FlightSite.STATION
                        || DysonArray.receiverCapacityAtStation(server) != DysonArray.ADVANCED_CAPACITY)
                    return reject(player, "dyson_calibration_station");
                var dyson = DysonArray.get(server);
                long now = OrbitalLogistics.clock(server);
                if (!dyson.canCalibrate(calibration, now)) return false;
                var battery = calibrationBattery(server, pos);
                if (battery == null) return reject(player, "dyson_calibration_energy");
                try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                    int remaining = DysonArray.CALIBRATION_FE;
                    while (remaining > 0) {
                        int used = battery.energy().extract(remaining, tx);
                        if (used <= 0) return false;
                        remaining -= used;
                    }
                    if (!dyson.startCalibration(calibration, now)) return false;
                    tx.commit();
                }
                updateStatus();
                return true;
            }, false);
        }
        if (dysonOnly) return false;
        int index = button - SELECT_SITE;
        if (index >= 0 && index < FlightSite.values().length && FlightSite.values()[index].surface() == null) {
            selected = FlightSite.values()[index];
            updateStatus();
            return true;
        }
        var target = SurveyTarget.at(selected);
        if (target == null) return false;
        if (button == NEXT_RELAY && target.hasSurfaceRelay() && player.level() instanceof ServerLevel level) {
            boolean changed = PlanetaryMissionData.get(level).nextRelay(target, player.getUUID());
            updateStatus();
            return changed;
        }
        if (button != CLAIM) return false;
        return access.evaluate((level, pos) -> {
            if (!(level instanceof ServerLevel server) || !server.dimension().equals(Level.OVERWORLD)) return false;
            PlanetaryMissionData data = PlanetaryMissionData.get(server);
            if(target==SurveyTarget.EVENTIDE&&!dev.astralindustries.eventide.EventideExpeditionData.get(server).complete(player.getUUID()))return false;
            return claim(player, data, target, data.view(target, player.getUUID(), OrbitalLogistics.clock(server)));
        }, false);
    }


    private boolean claim(Player player, PlanetaryMissionData data, SurveyTarget target, MissionStatus status) {
        if (status != MissionStatus.SATELLITE_READY && status != MissionStatus.ROVER_READY
                && status != MissionStatus.DRONE_READY) return false;
        List<ItemStack> reward = new ArrayList<>();
        int payloadTier = data.payloadTier(target, player.getUUID());
        if (status == MissionStatus.ROVER_READY) {
            reward.add(new ItemStack(target.roverReward(), payloadTier + 1));
        }
        if (status == MissionStatus.DRONE_READY) {
            // Missions launched before the module-tier rule must not deliver blocked resources when claimed.
            if (payloadTier < PlanetaryMiningRules.requiredModuleTier(target)) {
                player.sendOverlayMessage(Component.translatable(
                        "message.astral_industries.planetary_drone_module_required"));
                data.complete(target, player.getUUID(), status);
                player.getInventory().setChanged();
                return true;
            }
            var mined = data.planet(target, player.getUUID()).miningYield(target, payloadTier);
            if (mined.common() > 0) reward.add(new ItemStack(target.resource(1), mined.common()));
            if (mined.intermediate() > 0) reward.add(new ItemStack(target.resource(2), mined.intermediate()));
            if (mined.rare() > 0) reward.add(new ItemStack(target.resource(3), mined.rare()));
            ItemStack recovered = data.recoverableDrone(target, player.getUUID());
            if (!recovered.isEmpty()) reward.add(recovered);
        }
        Inventory inventory = player.getInventory();
        if (!canAcceptRewards(inventory, reward)) return reject(player, "planetary_inventory_full");
        for (ItemStack stack : reward) inventory.add(stack);
        if (target == SurveyTarget.MOON && status == MissionStatus.SATELLITE_READY) OrbitalProgress.deploySatellite(player);
        data.complete(target, player.getUUID(), status);
        inventory.setChanged();
        return true;
    }

    private static boolean canAcceptRewards(Inventory inventory, List<ItemStack> rewards) {
        var slots = inventory.getNonEquipmentItems();
        long empty = slots.stream().filter(ItemStack::isEmpty).count();
        for (ItemStack reward : rewards) {
            int remaining = reward.getCount();
            for (ItemStack stack : slots) {
                if (ItemStack.isSameItemSameComponents(stack, reward)) {
                    remaining -= Math.max(0, stack.getMaxStackSize() - stack.getCount());
                }
            }
            if (remaining > 0 && --empty < 0) return false;
        }
        return true;
    }

    private static dev.astralindustries.industrial.MachineEntity calibrationBattery(ServerLevel world, net.minecraft.core.BlockPos pos) {
        for (var direction : net.minecraft.core.Direction.values()) {
            if (world.getBlockEntity(pos.relative(direction)) instanceof dev.astralindustries.industrial.MachineEntity machine
                    && (machine.kind() == dev.astralindustries.industrial.MachineEntity.Kind.BATTERY
                    || machine.kind() == dev.astralindustries.industrial.MachineEntity.Kind.DARK_ENERGY_BATTERY)
                    && machine.energy().getAmountAsInt() >= DysonArray.CALIBRATION_FE) return machine;
        }
        return null;
    }

    private static boolean reject(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
        return false;
    }
}
