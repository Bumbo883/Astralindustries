package dev.astralindustries.orbit;

import dev.astralindustries.industrial.IndustrialConfig;
import dev.astralindustries.orbit.OrbitalLogistics.Payload;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionStatus;
import dev.astralindustries.orbit.PlanetaryMissionData.MissionType;
import dev.astralindustries.orbit.PlanetaryMissionData.PlanetState;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.RocketItem;
import dev.astralindustries.rocket.RocketProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public record CargoMission(Route route, Payload orbital, MissionType planetary, SurveyTarget target, int tier, int fuel, int duration, DysonArray.Part solarPart, BlackHoleArray.Part blackHolePart, int sector, int batch) {
    private CargoMission(Route route, Payload orbital, MissionType planetary, SurveyTarget target, int tier, int fuel, int duration) {
        this(route, orbital, planetary, target, tier, fuel, duration, null, null, -1, 1);
    }
    public static final int SATELLITE_FUEL = 8, ROVER_FUEL = 12, DRONE_FUEL = 16;
    public static final int SATELLITE_DURATION = 200, ROVER_DURATION = 400, DRONE_DURATION = 600;

    public enum Route { EARTH_ORBIT, MOON_ORBIT, MOON_SURFACE, STATION, SOLAR_ORBIT, PLANETARY_STATION, DYSON, BLACK_HOLE }
    public enum Status { NO_ROCKET, EMPTY, OBSTRUCTED, FUEL, BUSY, TARGET_TIER, COVERAGE_REQUIRED, ROVER_REQUIRED, LIMIT, READY, COUNTDOWN, ASCENT, RETURNING, VISIT_REQUIRED, STATION_RESERVED, COLLECTORS_REQUIRED, INTERSTELLAR_REQUIRED, BLACK_HOLE_PAYLOAD_REQUIRED, MODULE_TIER, DEPOSIT_DEPLETED, DEEP_SPACE_REQUIRED, INNER_SYSTEM_REQUIRED, NO_PLANETARY_ORBIT, EVENTIDE_EXPEDITION_REQUIRED }

    public static CargoMission of(ItemStack cargo) { return of(cargo, SurveyTarget.MOON); }

    public static CargoMission of(ItemStack cargo, SurveyTarget target) { return of(cargo, target, -1); }

    public static CargoMission of(ItemStack cargo, SurveyTarget target, int sector) {
        return of(cargo, target, sector, sector);
    }

    public static CargoMission of(ItemStack cargo, SurveyTarget target, int solarSector, int blackHoleOrbit) {
        return ofBatch(cargo, target, solarSector, blackHoleOrbit, 1);
    }

    /** Batch-aware factory: one flight delivering `batch` identical megastructure parts (fuel × batch). */
    public static CargoMission ofBatch(ItemStack cargo, SurveyTarget target, int solarSector, int blackHoleOrbit, int batch) {
        batch = Math.clamp(batch, 1, 4);
        BlackHoleArray.Part ringPart = cargo.is(AstralContent.BLACK_HOLE_COLLECTOR.get()) ? BlackHoleArray.Part.COLLECTOR
                : cargo.is(AstralContent.BLACK_HOLE_STABILIZER.get()) ? BlackHoleArray.Part.STABILIZER : null;
        if (ringPart != null) return new CargoMission(Route.BLACK_HOLE, null, null, null, 0,
                ringPart.fuel() * batch, ringPart.duration(), null, ringPart, blackHoleOrbit == -1 ? 0 : blackHoleOrbit, batch);
        DysonArray.Part part = cargo.is(AstralContent.DYSON_SEGMENT.get()) ? DysonArray.Part.SEGMENT
                : solarSector >= 0 && cargo.is(AstralContent.SOLAR_COLLECTOR.get()) ? DysonArray.Part.COLLECTOR : null;
        if (part != null) return new CargoMission(Route.DYSON, null, null, null, 0, part.fuel() * batch, part.duration(), part, null, Math.max(0, solarSector), batch);
        if (cargo.is(AstralContent.PLANETARY_STATION_KIT.get())) {
            return new CargoMission(Route.PLANETARY_STATION, null, null, target, 0,
                    12 + target.fuelSurcharge(), 240 + target.fuelSurcharge() * 20, null, null, -1, 1);
        }
        Payload orbital = Payload.of(cargo);
        if (orbital != null) {
            Route route = switch (orbital) {
                case HABITAT -> Route.STATION;
                case SOLAR -> Route.SOLAR_ORBIT;
                default -> Route.EARTH_ORBIT;
            };
            return new CargoMission(route, orbital, null, null, 0, OrbitalLogistics.FUEL, 0, null, null, -1, 1);
        }
        int tier = tier(cargo, AstralContent.ORBITAL_SATELLITE.get(), AstralContent.ORBITAL_SATELLITE_TIER_2.get(),
                AstralContent.ORBITAL_SATELLITE_TIER_3.get());
        if (tier > 0) return new CargoMission(Route.MOON_ORBIT, null, MissionType.SATELLITE, target, tier, IndustrialConfig.SATELLITE_FUEL.get() + target.fuelSurcharge(), IndustrialConfig.SATELLITE_DURATION.get() + target.fuelSurcharge() * 20, null, null, -1, 1);
        tier = tier(cargo, AstralContent.LUNAR_ROVER.get(), AstralContent.LUNAR_ROVER_TIER_2.get(),
                AstralContent.LUNAR_ROVER_TIER_3.get());
        if (tier > 0) return new CargoMission(Route.MOON_SURFACE, null, MissionType.ROVER, target, tier, IndustrialConfig.ROVER_FUEL.get() + target.fuelSurcharge(), IndustrialConfig.ROVER_DURATION.get() + target.fuelSurcharge() * 20, null, null, -1, 1);
        tier = tier(cargo, Machines.MINING_DRONE.get(), AstralContent.MINING_DRONE_TIER_2.get(),
                AstralContent.MINING_DRONE_TIER_3.get());
        return tier == 0 ? null : new CargoMission(Route.MOON_SURFACE, null, MissionType.DRONE, target, tier, IndustrialConfig.DRONE_FUEL.get() + target.fuelSurcharge(), IndustrialConfig.DRONE_DURATION.get() + target.fuelSurcharge() * 20, null, null, -1, 1);
    }

    private static int tier(ItemStack stack, ItemLike first, ItemLike second, ItemLike third) {
        if (stack.is(first.asItem())) return 1;
        if (stack.is(second.asItem())) return 2;
        return stack.is(third.asItem()) ? 3 : 0;
    }

    public Status readiness(ServerLevel level, Player owner, ItemStack rocket) {return readiness(level,owner,rocket,fuel);}
    public Status readiness(ServerLevel level, Player owner, ItemStack rocket,int effectiveFuel) {
        var profile = RocketItem.profile(rocket);
        if (!level.dimension().equals(Level.OVERWORLD) || profile == null || !profile.carriesCargo()) return Status.NO_ROCKET;
        if (usesCryogenicFuel() && profile != RocketProfile.INTERSTELLAR_CARGO) return Status.INTERSTELLAR_REQUIRED;
        if (!usesCryogenicFuel() && profile == RocketProfile.INTERSTELLAR_CARGO) return Status.BLACK_HOLE_PAYLOAD_REQUIRED;
        // Orbital infrastructure and the Dyson retain their existing standard Cargo Rocket route.
        // Planetary dispatches are separated by their destination, not by payload sensor tier.
        boolean outer = target != null && target != SurveyTarget.MOON && target != SurveyTarget.MARS;
        if (outer && profile != RocketProfile.DEEP_SPACE_CARGO) return Status.DEEP_SPACE_REQUIRED;
        if (!outer && profile == RocketProfile.DEEP_SPACE_CARGO) return Status.INNER_SYSTEM_REQUIRED;
        if (route == Route.PLANETARY_STATION && target.site().orbit() == null) return Status.NO_PLANETARY_ORBIT;
        // A remote endgame expedition cannot bypass the player's first crewed landing.
        if (target == SurveyTarget.PROXIMA_B && !PlanetaryStations.hasVisited(owner, target)) return Status.VISIT_REQUIRED;
        if(target==SurveyTarget.EVENTIDE&&!dev.astralindustries.eventide.EventideExpeditionData.get(level).complete(owner.getUUID()))return Status.EVENTIDE_EXPEDITION_REQUIRED;
        if ((usesCryogenicFuel() ? RocketItem.cryogenicFuel(rocket) : RocketItem.fuelLevel(rocket)) < effectiveFuel) return Status.FUEL;
        if (route == Route.PLANETARY_STATION) {
            if (!PlanetaryStations.hasVisited(owner, target)) return Status.VISIT_REQUIRED;
            return PlanetaryStations.get(level).reserved(target, owner.getUUID()) ? Status.STATION_RESERVED : Status.READY;
        }
        long now = OrbitalLogistics.clock(level);
        if (solarPart != null) return sectorStatus(DysonArray.get(level).readiness(sector, solarPart, batch, now));
        if (blackHolePart != null) return sectorStatus(BlackHoleArray.get(level).readiness(sector, blackHolePart, batch, now));
        var logistics = OrbitalLogistics.get(level);
        logistics.update(now);
        var data = PlanetaryMissionData.get(level);
        if (orbital != null) {
            if (logistics.pending(owner.getUUID()) != null) return Status.BUSY;
            return logistics.hasSlot(orbital) ? Status.READY : Status.LIMIT;
        }
        if (tier < target.tier()) return Status.TARGET_TIER;
        if (planetary == MissionType.DRONE && tier < PlanetaryMiningRules.requiredModuleTier(target)) {
            return Status.MODULE_TIER;
        }
        if (data.view(target, owner.getUUID(), now) != MissionStatus.IDLE) return Status.BUSY;
        var planet = data.planet(target, owner.getUUID());
        if (planetary == MissionType.ROVER && planet.mappedSectors() < PlanetState.ROVER_COVERAGE
                && (target != SurveyTarget.MOON || !OrbitalProgress.hasSatellite(owner))) {
            return Status.COVERAGE_REQUIRED;
        }
        if (planetary == MissionType.DRONE && planet.mappedSectors() < PlanetState.DRONE_COVERAGE) {
            return Status.COVERAGE_REQUIRED;
        }
        if (planetary == MissionType.DRONE && planet.surfaceRovers() == 0) return Status.ROVER_REQUIRED;
        if (planetary == MissionType.DRONE && planet.miningYield(target, tier).empty()) return Status.DEPOSIT_DEPLETED;
        if(target==SurveyTarget.EVENTIDE&&planetary==MissionType.SATELLITE&&tier==3&&(planet.mappedSectors()<PlanetState.TOTAL_SECTORS||planet.canReprospectEventide()))return Status.READY;
        if ((planetary == MissionType.SATELLITE && (planet.activeSatellites() == PlanetState.MAX_ASSETS || planet.mappedSectors() == PlanetState.TOTAL_SECTORS) && tier <= planet.sensorTier())
                || (planetary == MissionType.ROVER && planet.surfaceRovers() == PlanetState.MAX_ASSETS)) return Status.LIMIT;
        return Status.READY;
    }

    public boolean usesCryogenicFuel() { return route == Route.BLACK_HOLE; }

    private static Status sectorStatus(DysonArray.Readiness readiness) {
        return switch (readiness) {
            case READY -> Status.READY;
            case BUSY -> Status.BUSY;
            case FULL -> Status.LIMIT;
            case NEEDS_COLLECTORS -> Status.COLLECTORS_REQUIRED;
        };
    }

    public static boolean dispatch(ServerLevel level, Player owner, ItemStack rocket, ItemStack cargo) {
        return dispatch(level, owner, rocket, cargo, SurveyTarget.MOON);
    }

    public static boolean dispatch(ServerLevel level, Player owner, ItemStack rocket, ItemStack cargo, SurveyTarget target) {
        return dispatch(level, owner, rocket, cargo, target, -1);
    }

    public static boolean dispatch(ServerLevel level, Player owner, ItemStack rocket, ItemStack cargo, SurveyTarget target, int sector) {
        return dispatch(level, owner, rocket, cargo, target, sector, 1);
    }

    /** Batch-aware dispatch: one flight delivering `batch` identical parts (fuel × batch). */
    public static boolean dispatch(ServerLevel level, Player owner, ItemStack rocket, ItemStack cargo, SurveyTarget target, int sector, int batch) {
        return dispatchQuoted(level,owner,rocket,cargo,target,sector,batch,-1,null,1);
    }
    public static boolean dispatchQuoted(ServerLevel level,Player owner,ItemStack rocket,ItemStack cargo,SurveyTarget target,int sector,int batch,int quote,net.minecraft.core.BlockPos pad,int quoteTier){
        CargoMission mission=ofBatch(cargo,target,sector,sector,batch);
        if(mission==null)return false;
        int cost=quote<0?mission.fuel:quote;boolean optimized=cost<mission.fuel;
        if(cost!=mission.fuel&&cost!=dev.astralindustries.aris.ArisModuleTasks.optimizedCost(mission.fuel,quoteTier))return false;
        if(optimized&&(pad==null||quoteTier<1||quoteTier>5||dev.astralindustries.aris.ArisModuleTasks.flightTier(level,owner)<quoteTier||dev.astralindustries.aris.ArisModuleTasks.state(level,owner,pad,true,dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST)!=dev.astralindustries.aris.ArisModuleTasks.State.READY))return false;
        if(mission.readiness(level,owner,rocket,cost)!=Status.READY)return false;
        var logistics = OrbitalLogistics.get(level);
        long now = OrbitalLogistics.clock(level);
        boolean started;
        if (mission.solarPart != null) {
            started = DysonArray.get(level).dispatch(mission.sector, mission.solarPart, mission.batch, now);
        } else if (mission.blackHolePart != null) {
            started = BlackHoleArray.get(level).dispatch(mission.sector, mission.blackHolePart, mission.batch, now);
        } else if (mission.route == Route.PLANETARY_STATION) {
            started = PlanetaryStations.get(level).dispatch(target, owner.getUUID(), now + mission.duration);
        } else if (mission.orbital != null) {
            started = logistics.dispatch(owner.getUUID(), mission.orbital, now);
        } else {
            int advance = mission.planetary == MissionType.DRONE ? 0
                    : Math.min(OrbitalLogistics.MAX_SATELLITES, logistics.surveySatellites()) * 25;
            started = PlanetaryMissionData.get(level).start(target, owner.getUUID(), mission.planetary,
                    now + mission.duration - advance, mission.tier, cargo);
        }
        if (!started) return false;
        if(optimized&&!dev.astralindustries.aris.ArisModuleTasks.spend(level,owner,pad,true,dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST))throw new IllegalStateException("Validated A.R.I.S. flight energy changed within dispatch");
        if (mission.usesCryogenicFuel()) RocketItem.setCryogenicFuel(rocket, RocketItem.cryogenicFuel(rocket) - cost);
        else RocketItem.setFuelLevel(rocket, RocketItem.fuelLevel(rocket) - cost);
        cargo.shrink(1);
        return true;
    }
}
