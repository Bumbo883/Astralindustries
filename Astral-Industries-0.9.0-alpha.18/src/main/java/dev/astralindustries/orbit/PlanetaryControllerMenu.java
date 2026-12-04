package dev.astralindustries.orbit;

import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.orbit.PlanetaryMissionData.PlanetState;
import dev.astralindustries.orbit.OrbitalLogistics.Payload;
import dev.astralindustries.registry.AstralContent;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class PlanetaryControllerMenu extends AbstractContainerMenu {
    public static final int CLAIM = 2;
    public static final int NEXT_RELAY = 3;
    public static final int COMMISSION_BLACK_HOLE = 4;
    public static final int SELECT_SITE = 10;
    private FlightSite selected = FlightSite.MOON;
    private final DataSlot site = DataSlot.standalone();
    private final DataSlot roverX = DataSlot.standalone();
    private final DataSlot roverZ = DataSlot.standalone();
    private final DataSlot droneRuns = DataSlot.standalone();

    private final Player owner;
    private final ContainerLevelAccess access;
    private final DataSlot status = DataSlot.standalone();
    private final DataSlot seconds = DataSlot.standalone();
    private final DataSlot satellites = DataSlot.standalone();
    private final DataSlot rovers = DataSlot.standalone();
    private final DataSlot mapped = DataSlot.standalone();
    private final DataSlot discoveries = DataSlot.standalone();
    private final DataSlot earth = DataSlot.standalone();
    private final DataSlot communications = DataSlot.standalone();
    private final DataSlot survey = DataSlot.standalone();
    private final DataSlot collectors = DataSlot.standalone();
    private final DataSlot solarRate = DataSlot.standalone();
    private final DataSlot wing = DataSlot.standalone();
    private final DataSlot shipment = DataSlot.standalone();
    private final DataSlot shipmentSeconds = DataSlot.standalone();
    private final DataSlot receiverCapacity = DataSlot.standalone();
    private final SimpleContainerData dysonSectors = new SimpleContainerData(DysonArray.SECTORS * 3);
    private final SimpleContainerData blackHoleSectors = new SimpleContainerData(BlackHoleArray.SECTORS * 4);
    private final DataSlot blackHoleCommissioned = DataSlot.standalone();
    private long capacityChecked = Long.MIN_VALUE;

    public PlanetaryControllerMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public PlanetaryControllerMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Machines.PLANETARY_CONTROLLER_MENU.get(), id);
        this.owner = inventory.player;
        this.access = access;
        addDataSlot(site);
        addDataSlot(roverX);
        addDataSlot(roverZ);
        addDataSlot(droneRuns);
        site.set(FlightSite.MOON.ordinal());
        addDataSlot(status);
        addDataSlot(seconds);
        addDataSlot(satellites);
        addDataSlot(rovers);
        addDataSlot(mapped);
        addDataSlot(discoveries);
        addDataSlot(earth);
        addDataSlot(communications);
        addDataSlot(survey);
        addDataSlot(collectors);
        addDataSlot(solarRate);
        addDataSlot(wing);
        addDataSlot(shipment);
        addDataSlot(shipmentSeconds);
        addDataSlot(receiverCapacity);
        addDataSlots(dysonSectors);
        addDataSlots(blackHoleSectors);
        addDataSlot(blackHoleCommissioned);
        updateStatus();
    }

    public MissionStatus missionStatus() { return MissionStatus.values()[status.get()]; }
    public FlightSite site() { return FlightSite.values()[site.get()]; }
    public int roverX() { return roverX.get(); }
    public int roverZ() { return roverZ.get(); }
    public int droneRuns() { return droneRuns.get(); }
    public int remainingSeconds() { return seconds.get(); }
    public int activeSatellites() { return satellites.get(); }
    public int surfaceRovers() { return rovers.get(); }
    public int mappedPercent() { return mapped.get(); }
    public int mappedSectors() { return mapped.get() / 25; }
    public int discoveryTier() { return discoveries.get(); }
    public boolean canClaimMissions() { return earth.get() != 0; }
    public int communicationSatellites() { return communications.get(); }
    public int surveySatellites() { return survey.get(); }
    public int solarCollectors() { return collectors.get(); }
    public int solarRate() { return solarRate.get(); }
    public boolean hasStationWing() { return wing.get() != 0; }
    public Payload shipment() { return shipment.get() == 0 ? null : Payload.values()[shipment.get() - 1]; }
    public int shipmentSeconds() { return shipmentSeconds.get(); }
    public int receiverCapacity() { return receiverCapacity.get(); }
    public int dysonCollectors(int sector) { return dysonSectors.get(sector * 3); }
    public int dysonSegments(int sector) { return dysonSectors.get(sector * 3 + 1); }
    public int dysonSeconds(int sector) { return dysonSectors.get(sector * 3 + 2); }
    public int blackHoleCollectors(int sector) { return blackHoleSectors.get(sector * 4); }
    public int blackHoleStabilizers(int sector) { return blackHoleSectors.get(sector * 4 + 1); }
    public int blackHoleSeconds(int sector) { return blackHoleSectors.get(sector * 4 + 2); }
    public boolean blackHoleCommissioned() { return blackHoleCommissioned.get() != 0; }

    public BlackHoleArray.Part blackHolePending(int sector) {
        int part = blackHoleSectors.get(sector * 4 + 3);
        return part == 0 ? null : BlackHoleArray.Part.values()[part - 1];
    }

    public int blackHoleCompletedSectors() {
        int complete = 0;
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            if (blackHoleCollectors(sector) == BlackHoleArray.COLLECTORS_PER_SECTOR
                    && blackHoleStabilizers(sector) == BlackHoleArray.STABILIZERS_PER_SECTOR) complete++;
        }
        return complete;
    }

    private void updateBlackHole(ServerLevel server, long now) {
        BlackHoleArray array = BlackHoleArray.get(server);
        blackHoleCommissioned.set(array.isCommissioned(now) ? 1 : 0);
        for (int sector = 0; sector < BlackHoleArray.SECTORS; sector++) {
            int offset = sector * 4;
            blackHoleSectors.set(offset, array.collectors(sector));
            blackHoleSectors.set(offset + 1, array.stabilizers(sector));
            blackHoleSectors.set(offset + 2, array.remainingSeconds(sector, now));
            BlackHoleArray.Part pending = array.pending(sector);
            blackHoleSectors.set(offset + 3, pending == null ? 0 : pending.ordinal() + 1);
        }
    }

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
                int pendingSurvey = (pendingSatellite + pendingRover) * data.payloadTier(target, owner.getUUID());
                satellites.set(Math.max(planet.activeSatellites() + pendingSatellite,
                        target == SurveyTarget.MOON && OrbitalProgress.hasSatellite(owner) ? 1 : 0));
                rovers.set(planet.surfaceRovers() + pendingRover);
                droneRuns.set(planet.droneRuns());
                mapped.set(Math.min(100, planet.mappedPercent() + pendingSurvey * 25));
                discoveries.set(Math.min(3, planet.discoveryTier() + pendingSurvey));
                if (target != null && rovers.get() > 0) {
                    var waypoint = target.roverSite(server.getSeed(), rovers.get(), planet.relayIndex());
                    roverX.set(waypoint.getX());
                    roverZ.set(waypoint.getZ());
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
                    dysonSectors.set(sector * 3, dyson.collectors(sector));
                    dysonSectors.set(sector * 3 + 1, dyson.segments(sector));
                    dysonSectors.set(sector * 3 + 2, dyson.remainingSeconds(sector, now));
                }
                updateBlackHole(server, now);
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
        return player == owner && stillValid(access, player, Machines.PLANETARY_CONTROLLER.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || !(player.level() instanceof ServerLevel)) return false;
        if (button == COMMISSION_BLACK_HOLE) {
            boolean changed = access.evaluate((level, pos) -> {
                if (!(level instanceof ServerLevel server) || server != player.level()) return false;
                FlightSite site = FlightSite.at(server);
                return (site == FlightSite.EARTH || site == FlightSite.STATION)
                        && BlackHoleArray.get(server).commission(OrbitalLogistics.clock(server));
            }, false);
            updateStatus();
            return changed;
        }
        int index = button - SELECT_SITE;
        if (index >= 0 && index < FlightSite.values().length && FlightSite.values()[index].surface() == null
                && FlightSite.values()[index] != FlightSite.PROXIMA_B) {
            selected = FlightSite.values()[index];
            updateStatus();
            return true;
        }
        var target = SurveyTarget.at(selected);
        if (target == null) return false;
        if (button == NEXT_RELAY && player.level() instanceof ServerLevel level) {
            boolean changed = PlanetaryMissionData.get(level).nextRelay(target, player.getUUID());
            updateStatus();
            return changed;
        }
        if (button != CLAIM) return false;
        return access.evaluate((level, pos) -> {
            if (!(level instanceof ServerLevel server) || !server.dimension().equals(Level.OVERWORLD)) return false;
            PlanetaryMissionData data = PlanetaryMissionData.get(server);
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
            int discoveryTier = data.planet(target, player.getUUID()).discoveryTier();
            reward.add(new ItemStack(target.resource(1), 2 + 2 * payloadTier));
            if (payloadTier >= 2 && discoveryTier >= 2) {
                reward.add(new ItemStack(target.resource(2), payloadTier - 1));
            }
            if (payloadTier == 3 && discoveryTier >= 3) reward.add(new ItemStack(target.resource(3)));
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

    private static boolean reject(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
        return false;
    }
}
