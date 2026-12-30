package dev.astralindustries.rocket;

import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.CargoMission;
import dev.astralindustries.orbit.CargoMission.Route;
import dev.astralindustries.orbit.CargoMission.Status;
import dev.astralindustries.orbit.DysonArray;
import dev.astralindustries.orbit.OrbitalLogistics;
import dev.astralindustries.orbit.SurveyTarget;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.SimpleContainer;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

public final class BoardableRocketEntity extends ItemEntity {
    public static final int COUNTDOWN_TICKS = 50;
    public static final int ASCENT_TICKS = 92;
    static final int CARGO_FLIGHT_HEIGHT = 28;
    static final int ROUTE_CLEARANCE = 42;
    private static final EntityDataAccessor<Integer> FLIGHT_STAGE =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRANSIT_SECONDS =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.INT);
    // Presentation state only; never persisted or used by flight validation.
    private static final EntityDataAccessor<Integer> AUDIO_PHASE =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.INT);
    public static final int AUDIO_OFF = 0, AUDIO_ASCENT = 1, AUDIO_DESCENT = 2;
    private static final EntityDataAccessor<Integer> DESCENT =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LANDING_MODULE =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BLACK_HOLE_CARGO =
            SynchedEntityData.defineId(BoardableRocketEntity.class, EntityDataSerializers.BOOLEAN);
    private SurveyTarget cargoTarget = SurveyTarget.MOON;
    private int solarSector;
    private int blackHoleOrbit;
    private final SimpleContainer cargo = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            // Keep the mission livery through descent, even after the payload has been delivered.
            if (level() instanceof ServerLevel server && cargoDeparture == null) {
                updateCargoVisual();
                maybeAutoBegin(server);
            }
        }
    };
    private BlockPos cargoDeparture;
    private int cargoCountdown;
    private int cargoQuoteBase, cargoQuoteCost, cargoQuoteBatch,cargoQuoteTier=1, lastCargoBase, lastCargoCost;
    private boolean cargoReturning;
    private boolean autoRoute;
    /** Queued payloads for automatic routes (1b): consumed one per cycle after each delivery. */
    private static final int MAX_ROUTE_STOCK = 8;
    private final List<ItemStack> routeStock = new ArrayList<>();
    /** Suppresses automatic launches while the payload is being restored from disk. */
    private transient boolean suppressAutoBegin;
    private boolean recoverCargoAfterLoad;
    private int ignitionTicks;
    private LandingApproach approach;
    private int ascentTicks;
    private BlockPos departure;
    private int cruiseTicks;
    private int cruiseDuration;
    private int ceiling;
    private boolean interruptedFlight;

    public BoardableRocketEntity(EntityType<? extends BoardableRocketEntity> type, Level level) {
        super(type, level);
        setNeverPickUp();
        setUnlimitedLifetime();
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FLIGHT_STAGE, 0);
        data.define(TRANSIT_SECONDS, 0);
        data.define(DESCENT, 0);
        data.define(AUDIO_PHASE, AUDIO_OFF);
        data.define(LANDING_MODULE, false);
        data.define(BLACK_HOLE_CARGO, false);
    }

    /** Negative during countdown, positive during ascent, zero outside the sequence. */
    public int flightStage() {
        return entityData.get(FLIGHT_STAGE);
    }

    public int transitSeconds() { return entityData.get(TRANSIT_SECONDS); }

    public int descentPercent() { return entityData.get(DESCENT); }

    public int audioPhase() { return entityData.get(AUDIO_PHASE); }

    // Read the authoritative process, not animation progress or elapsed clip time.
    private void updateAudioPhase() {
        int phase = AUDIO_OFF;
        if (approach != null && isVehicle() && getDeltaMovement().y < -0.01) phase = AUDIO_DESCENT;
        else if (cargoDeparture != null && cargoReturning && getDeltaMovement().y < -0.01) phase = AUDIO_DESCENT;
        else if (cargoDeparture != null && cargoCountdown <= 0 && !cargoReturning) phase = AUDIO_ASCENT;
        else if (departure != null && isVehicle() && cruiseTicks == 0) phase = AUDIO_ASCENT;
        else if (departure == null && approach == null && isVehicle() && ignitionTicks == 0
                && getDeltaMovement().y > 0.04) phase = AUDIO_ASCENT;
        entityData.set(AUDIO_PHASE, phase);
    }

    public boolean isLandingModule() { return entityData.get(LANDING_MODULE); }

    public boolean isBlackHoleCargo() { return entityData.get(BLACK_HOLE_CARGO); }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (isCargo()) {
            output.store("cargo_target", SurveyTarget.CODEC, cargoTarget);
            output.putInt("solar_sector", solarSector);
            output.putInt("black_hole_orbit", blackHoleOrbit);
            output.store("cargo_payload", ItemStack.OPTIONAL_CODEC, cargo.getItem(0));
            if (cargoDeparture != null) output.store("cargo_departure", BlockPos.CODEC, cargoDeparture);
            output.putBoolean("cargo_auto_route", autoRoute);
            output.putInt("cargo_quote_base",cargoQuoteBase);output.putInt("cargo_quote_cost",cargoQuoteCost);output.putInt("cargo_quote_batch",cargoQuoteBatch);output.putInt("cargo_quote_tier",cargoQuoteTier);output.putInt("last_cargo_base",lastCargoBase);output.putInt("last_cargo_cost",lastCargoCost);
            output.store("cargo_route_stock", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(routeStock));
        }
        if (departure != null) output.store("flight_departure", BlockPos.CODEC, departure);
        output.putBoolean("landing_module", isLandingModule());
        if (approach != null) output.store("flight_landing", BlockPos.CODEC, approach.pos());
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (isCargo()) {
            cargoTarget = input.read("cargo_target", SurveyTarget.CODEC).orElse(SurveyTarget.MOON);
            int savedSector = input.getIntOr("solar_sector", 0);
            solarSector = Math.clamp(savedSector, 0, DysonArray.SECTORS - 1);
            blackHoleOrbit = Math.clamp(input.getIntOr("black_hole_orbit", BlackHoleArray.orbitFromLegacySector(savedSector)),
                    0, BlackHoleArray.ORBITS - 1);
            suppressAutoBegin = true;
            cargo.setItem(0, input.read("cargo_payload", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
            suppressAutoBegin = false;
            autoRoute = input.getBooleanOr("cargo_auto_route", false);
            routeStock.clear();
            for (ItemStack stock : input.read("cargo_route_stock", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of())) {
                if (!stock.isEmpty() && routeStock.size() < MAX_ROUTE_STOCK) routeStock.add(stock.copy());
            }
            cargoDeparture = input.read("cargo_departure", BlockPos.CODEC).orElse(null);
            cargoQuoteBase=input.getIntOr("cargo_quote_base",0);cargoQuoteCost=input.getIntOr("cargo_quote_cost",0);cargoQuoteBatch=input.getIntOr("cargo_quote_batch",0);cargoQuoteTier=Math.clamp(input.getIntOr("cargo_quote_tier",1),1,5);lastCargoBase=input.getIntOr("last_cargo_base",0);lastCargoCost=input.getIntOr("last_cargo_cost",0);
            recoverCargoAfterLoad = cargoDeparture != null;
            updateCargoVisual();
        }
        departure = input.read("flight_departure", BlockPos.CODEC).orElse(null);
        interruptedFlight = departure != null;
        entityData.set(LANDING_MODULE, input.getBooleanOr("landing_module", false));
        approach = input.read("flight_landing", BlockPos.CODEC)
                .map(pos -> new LandingApproach(pos, isLandingModule())).orElse(null);
        if (approach != null) entityData.set(DESCENT, 1);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel && departure == null && approach == null && cargoDeparture == null && !isLandingModule() && !isVehicle() && ignitionTicks == 0 && level().getBlockState(blockPosition()).is(Machines.ROCKET_LAUNCH_PAD.get()) && Math.abs(getY() - blockPosition().getY() - 0.25) < 0.06 && Math.abs(getDeltaMovement().y) < 0.2) { setPos(getX(), blockPosition().getY() + RocketLaunchPadBlock.DECK_HEIGHT + 0.01, getZ()); }
        if (level() instanceof ServerLevel && interruptedFlight) {
            interruptedFlight = false;
            abortFlight();
        }
        if (level() instanceof ServerLevel server && isCargo()) {
            // Old visual-only flights may exist in a save.
            if (getTarget() == null) {
                discard();
                return;
            }
            if (recoverCargoAfterLoad) {
                recoverCargoAfterLoad = false;
                parkCargo(server);
            }
            if (cargoDeparture != null) tickCargo(server);else if(tickCount%20==0)tickScheduledCargo(server);
        }
        if (level() instanceof ServerLevel server && departure != null) {
            advanceAscent(server);
            if (isRemoved()) return;
        }
        if (level() instanceof ServerLevel server && approach != null) advanceDescent(server);
        super.tick();
        if (level() instanceof ServerLevel server && ignitionTicks > 0) {
            if (!isVehicle()) {
                ignitionTicks = 0;
                entityData.set(FLIGHT_STAGE, 0);
            } else if (--ignitionTicks == 0) {
                entityData.set(FLIGHT_STAGE, 0);
                ignite(server);
            } else {
                entityData.set(FLIGHT_STAGE, -ignitionTicks);
                if (ignitionTicks <= 24 && ignitionTicks % 4 == 0) {
                    server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.15, getZ(),
                            8, 0.52, 0.13, 0.52, 0.035);
                }
            }
        }
        if (level() instanceof ServerLevel serverLevel && tickCount % 2 == 0 && getDeltaMovement().y > 0.04) {
            double exhaustY = getY() - 0.1;
            serverLevel.sendParticles(ParticleTypes.FLAME, getX(), exhaustY, getZ(), 12, 0.18, 0.30, 0.18, 0.065);
            if(getFirstPassenger() instanceof Player && flightStage()>0 && flightStage()<14)serverLevel.sendParticles(ParticleTypes.CLOUD,getX(),exhaustY-.3,getZ(),14,.65,.20,.65,.06);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), exhaustY - 0.35, getZ(),
                    4, 0.25, 0.3, 0.25, 0.045);
            serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), exhaustY - 0.7, getZ(),
                    4, 0.36, 0.26, 0.36, 0.05);
        }
        if (level() instanceof ServerLevel && !isRemoved()) updateAudioPhase();
    }

    BlockPos cargoPad() {
        if (!isCargo()) return null;
        return cargoDeparture == null ? blockPosition() : cargoDeparture;
    }

    SimpleContainer cargo() { return cargo; }

    CargoMission cargoMission() { return CargoMission.of(cargo.getItem(0), cargoTarget, solarSector, blackHoleOrbit); }

    /** Batched mission view (bay + identical route stock, cap 4/flight) for cost/readiness display. */
    CargoMission cargoMission(ServerLevel level) {
        return CargoMission.ofBatch(cargo.getItem(0), cargoTarget, solarSector, blackHoleOrbit, projectedBatchCount(level));
    }

    /**
     * Projects the batch for the next launch: bay plus the identical prefix of route stock,
     * capped at 4 per flight and at the destination's remaining capacity (Dyson/ring only).
     */
    int projectedBatchCount(ServerLevel level) {
        ItemStack bay = cargo.getItem(0);
        if (bay.isEmpty()) return 1;
        CargoMission unit = CargoMission.of(bay, cargoTarget, solarSector, blackHoleOrbit);
        if (unit == null || (unit.route() != Route.DYSON && unit.route() != Route.BLACK_HOLE)) return 1;
        int identical = 1;
        for (ItemStack stock : routeStock) {
            if (identical >= 4 || !ItemStack.isSameItemSameComponents(stock, bay)) break;
            identical++;
        }
        long now = OrbitalLogistics.clock(level);
        int remaining;
        if (unit.route() == Route.DYSON) {
            remaining = DysonArray.get(level).remainingSlots(unit.sector(), unit.solarPart(), now);
        } else {
            remaining = BlackHoleArray.get(level).acceptingPairs(unit.sector(), unit.blackHolePart(), now);
        }
        return Math.max(1, Math.min(identical, Math.min(4, remaining)));
    }

    private void updateCargoVisual() {
        if (RocketItem.profile(getItem()) == RocketProfile.DEEP_SPACE_CARGO && (cargoTarget == SurveyTarget.MOON || cargoTarget == SurveyTarget.MARS)) cargoTarget = SurveyTarget.EUROPA;
        entityData.set(BLACK_HOLE_CARGO, RocketItem.profile(getItem()) == RocketProfile.INTERSTELLAR_CARGO);
    }

    boolean nextCargoTarget(Player player) {
        CargoMission mission = cargoMission();
        if (!canHandleCargo(player) || mission == null) return false;
        if (mission.sector() >= 0) {
            if (mission.route() == Route.BLACK_HOLE) blackHoleOrbit = (blackHoleOrbit + 1) % BlackHoleArray.ORBITS;
            else solarSector = (solarSector + 1) % DysonArray.SECTORS;
            return true;
        }
        if (mission.target() == null) return false;
        var targets = SurveyTarget.values();
        RocketProfile profile = RocketItem.profile(getItem());
        for (int step = 1; step <= targets.length; step++) {
            SurveyTarget next = targets[(cargoTarget.ordinal() + step) % targets.length];
            boolean outer = next != SurveyTarget.MOON && next != SurveyTarget.MARS;
            if (profile == RocketProfile.DEEP_SPACE_CARGO ? outer : profile == RocketProfile.CARGO && !outer) {
                cargoTarget = next;
                return true;
            }
        }
        return false;
    }

    boolean canHandleCargo(Player player) {
        return cargoDeparture == null && ownsCargo(player) && isAtLaunchDeck(blockPosition()) && !hasSchedule();
    }

    boolean ownsCargo(Player player) {
        return player.isAlive() && !player.isSpectator() && player.level() == level() && !isRemoved()
                && isCargo() && player.getUUID().equals(getTarget());
    }

    int cargoSeconds() { return (cargoCountdown + 19) / 20; }

    Status cargoStatus(ServerLevel level, Player owner) {
        if (!ownsCargo(owner)) return Status.NO_ROCKET;
        if (cargoReturning) return Status.RETURNING;
        if (cargoDeparture != null) return cargoCountdown > 0 ? Status.COUNTDOWN : Status.ASCENT;
        if (!isAtLaunchDeck(blockPosition())) return Status.NO_ROCKET;
        return checkCargo(level, owner, blockPosition());
    }

    int cargoFuelQuote(ServerLevel l,Player p,CargoMission mission,BlockPos pad){
        if(mission==null)return 0;
        if(cargoDeparture!=null)return cargoQuoteBase>0&&cargoQuoteCost<cargoQuoteBase?cargoQuoteCost:mission.fuel();
        int base=mission.fuel();int reduced=dev.astralindustries.aris.ArisModuleTasks.optimizedCost(base,dev.astralindustries.aris.ArisModuleTasks.flightTier(l,p));
        if(reduced>=base)return base;
        return dev.astralindustries.aris.ArisModuleTasks.state(l,p,pad,true,dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST)==dev.astralindustries.aris.ArisModuleTasks.State.READY?reduced:base;
    }
    int cargoBaseQuote(CargoMission mission){return cargoDeparture!=null&&cargoQuoteBase>0&&cargoQuoteCost<cargoQuoteBase?cargoQuoteBase:mission==null?0:mission.fuel();}
    int lastCargoBase(){return lastCargoBase;}int lastCargoCost(){return lastCargoCost;}
    private Status checkCargo(ServerLevel level, Player owner, BlockPos pad) {
        if (!level.getBlockState(pad).is(Machines.ROCKET_LAUNCH_PAD.get())
                || !RocketLaunchPadBlock.hasCrewedClearance(level, pad, CARGO_FLIGHT_HEIGHT + 4)) {
            return Status.OBSTRUCTED;
        }
        CargoMission mission = cargoMission(level);
        if(mission==null)return Status.EMPTY;
        if(cargoDeparture!=null&&cargoQuoteBase>0&&cargoQuoteCost<cargoQuoteBase&&(mission.fuel()!=cargoQuoteBase||mission.batch()!=cargoQuoteBatch||dev.astralindustries.aris.ArisModuleTasks.flightTier(level,owner)<cargoQuoteTier||dev.astralindustries.aris.ArisModuleTasks.state(level,owner,pad,true,dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST)!=dev.astralindustries.aris.ArisModuleTasks.State.READY))return Status.FUEL;
        return mission.readiness(level,owner,getItem(),cargoFuelQuote(level,owner,mission,pad));
    }

    private dev.astralindustries.aris.ArisMissionScheduleData.Job scheduledJob(){
        if(!(level() instanceof ServerLevel l)||getTarget()==null||!isCargo())return null;
        var j=dev.astralindustries.aris.ArisMissionScheduleData.get(l).job(getTarget());return j!=null&&j.matches(getUUID(),l)?j:null;
    }
    boolean hasSchedule(){return scheduledJob()!=null;}
    boolean scheduleCargo(ServerLevel level,Player p,int seconds){
        if(seconds!=30&&seconds!=60&&seconds!=120)return false;
        if(!ownsCargo(p)||autoRoute||cargoDeparture!=null||cargoStatus(level,p)!=Status.READY)return false;
        var m=cargoMission(level);if(m==null)return false;int cost=cargoFuelQuote(level,p,m,blockPosition());
        int fe=dev.astralindustries.aris.ArisMissionScheduleData.COST+(cost<m.fuel()?dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST:0);
        if(dev.astralindustries.aris.ArisModuleTasks.missionState(level,p,blockPosition(),fe)!=dev.astralindustries.aris.ArisModuleTasks.State.READY)return false;
        var data=dev.astralindustries.aris.ArisMissionScheduleData.get(level);
        var j=new dev.astralindustries.aris.ArisMissionScheduleData.Job(getUUID(),level.dimension().identifier().toString(),blockPosition(),OrbitalLogistics.clock(level)+seconds*20L,cargo.getItem(0),cargoTarget.ordinal(),m.sector(),m.batch(),m.fuel(),cost,dev.astralindustries.aris.ArisModuleTasks.flightTier(level,p));
        return data.reserve(p.getUUID(),j);
    }
    boolean scheduledAscent(){return cargoDeparture!=null&&cargoCountdown<=0;}
    boolean cancelScheduledCargo(ServerLevel l,Player p){
        if(!ownsCargo(p))return false;return cancelScheduleForOwner(l,p.getUUID()); } boolean cancelScheduleForOwner(ServerLevel l,java.util.UUID owner){ if(!owner.equals(getTarget())||!hasSchedule()||scheduledAscent())return false;
        var d=dev.astralindustries.aris.ArisMissionScheduleData.get(l);var j=scheduledJob();
        if(cargoDeparture!=null)parkCargo(l);return d.clear(owner,j);
    }
    int scheduleReason(ServerLevel l,Player p,dev.astralindustries.aris.ArisMissionScheduleData.Job j){
        if(j==null||!j.matches(getUUID(),l)||!ownsCargo(p))return 1;
        BlockPos pad=cargoDeparture==null?blockPosition():cargoDeparture;
        if(!j.pad().equals(pad)||!l.isLoaded(pad)||autoRoute||!ItemStack.isSameItemSameComponents(j.payload(),cargo.getItem(0))||!hasStockForBatch(cargo.getItem(0),j.batch())||j.target()!=cargoTarget.ordinal())return 2;
        var m=cargoMission(l);if(m==null||m.sector()!=j.sector()||m.batch()!=j.batch()||m.fuel()!=j.base())return 2;
        int fe=dev.astralindustries.aris.ArisMissionScheduleData.COST+(j.fuel()<j.base()?dev.astralindustries.aris.ArisModuleTasks.FLIGHT_COST:0);
        var state=dev.astralindustries.aris.ArisModuleTasks.missionState(l,p,pad,fe);
        if(state!=dev.astralindustries.aris.ArisModuleTasks.State.READY)return 3+state.ordinal();if(cargoFuelQuote(l,p,m,pad)!=j.fuel())return 2;
        if(checkCargo(l,p,pad)!=Status.READY)return 10;
        return 0;
    }
    private void tickScheduledCargo(ServerLevel l){
        var j=scheduledJob();if(j==null||OrbitalLogistics.clock(l)<j.due())return;var p=l.getPlayerByUUID(getTarget());
        if(p!=null&&scheduleReason(l,p,j)==0)beginCargoInternal(l,p);
    }
    boolean beginCargo(ServerLevel level, Player owner) {
        if(hasSchedule())return false;
        return beginCargoInternal(level,owner);
    }
    private boolean beginCargoInternal(ServerLevel level, Player owner) {
        if (cargoStatus(level, owner) != Status.READY) return false;
        var mission=cargoMission(level);if(mission==null)return false;cargoQuoteBase=mission.fuel();cargoQuoteCost=cargoFuelQuote(level,owner,mission,blockPosition());cargoQuoteBatch=mission.batch();cargoQuoteTier=dev.astralindustries.aris.ArisModuleTasks.flightTier(level,owner);
        cargoDeparture = blockPosition();
        cargoCountdown = COUNTDOWN_TICKS;
        entityData.set(FLIGHT_STAGE, -cargoCountdown);
        dev.astralindustries.registry.AstralSounds.play(level, blockPosition(),
                dev.astralindustries.registry.AstralSounds.IGNITION.get(), 0.55f);
        return true;
    }

    /** Persistent automatic route: when ON, loading a valid payload onto a fueled, parked rocket starts the countdown without pressing LAUNCH. */
    public boolean autoRoute() { return autoRoute; }

    public void toggleAutoRoute(Player player) {
        if (ownsCargo(player)&&!hasSchedule()) autoRoute = !autoRoute;
    }

    /** Pure eligibility check for an automatic launch (no state change). */
    boolean canAutoLaunch(ServerLevel level, Player owner) {
        return autoRoute && !hasSchedule() && cargoDeparture == null && !cargoReturning
                && cargoMission() != null && cargoStatus(level, owner) == Status.READY;
    }

    /** Validate the exact queued prefix before dispatch mutates the bay. */
    private boolean hasStockForBatch(ItemStack bay, int batch) {
        int extras = batch - 1;
        if (bay.isEmpty() || extras < 0 || extras > routeStock.size()) return false;
        for (int i = 0; i < extras; i++) {
            if (!ItemStack.isSameItemSameComponents(routeStock.get(i), bay)) return false;
        }
        return true;
    }

    public int routeStockCount() { return routeStock.size(); }

    public List<ItemStack> routeStockView() { return List.copyOf(routeStock); }

    /**
     * Moves valid route payloads from the player's inventory into route stock (1b).
     * Only payloads valid for the rocket's current target/sector are accepted.
     */
    public int loadRouteStock(Player player) {
        if (!ownsCargo(player) || hasSchedule() || !(player.level() instanceof ServerLevel)) return 0;
        int moved = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && routeStock.size() < MAX_ROUTE_STOCK; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()
                    || CargoMission.of(stack, cargoTarget, solarSector, blackHoleOrbit) == null) continue;
            while (!stack.isEmpty() && routeStock.size() < MAX_ROUTE_STOCK) {
                routeStock.add(stack.copyWithCount(1));
                stack.shrink(1);
                moved++;
            }
        }
        return moved;
    }

    /** Returns route stock to the player's inventory; leftovers stay queued, never voided. */
    public boolean clearRouteStock(Player player) {
        if (!ownsCargo(player)||hasSchedule()) return false;
        boolean changed = false;
        var remaining = new ArrayList<ItemStack>();
        for (ItemStack stock : routeStock) {
            if (!player.getInventory().add(stock.copy())) remaining.add(stock);
            else changed = true;
        }
        routeStock.clear();
        routeStock.addAll(remaining);
        return changed;
    }

    /**
     * Pulls the next stocked payload into the (empty) bay after a delivery (1b chaining).
     * The container hook then auto-begins the countdown when the route stays READY.
     */
    boolean autoChainStep(ServerLevel level) {
        if (routeStock.isEmpty() || !cargo.getItem(0).isEmpty()) return false;
        cargo.setItem(0, routeStock.remove(0));
        return true;
    }

    private void maybeAutoBegin(ServerLevel level) {
        // Never launch while the entity is still being loaded from disk.
        if (suppressAutoBegin) return;
        Player owner = level.getPlayerByUUID(getTarget());
        if (owner != null && canAutoLaunch(level, owner)) beginCargo(level, owner);
    }

    boolean cancelCargo(ServerLevel level, Player owner) {
        if (!ownsCargo(owner) || cargoCountdown <= 0) return false; if(hasSchedule())return cancelScheduledCargo(level,owner);
        parkCargo(level);
        return true;
    }

    private void tickCargo(ServerLevel level) {
        double deckY = cargoDeparture.getY() + RocketLaunchPadBlock.DECK_HEIGHT + 0.01;
        if (cargoReturning) {
            if (getY() - deckY <= 0.08 || verticalCollision) {
                parkCargo(level);
                if (autoRoute) autoChainStep(level);
            } else {
                setDeltaMovement(0, -Math.min(0.8, Math.max(0.08, (getY() - deckY) * 0.13)), 0);
                needsSync = true;
            }
            return;
        }
        Player owner = level.getPlayerByUUID(getTarget());
        if (owner == null || !ownsCargo(owner)) {
            parkCargo(level);
            return;
        }
        var schedule=scheduledJob();if(schedule!=null&&scheduleReason(level,owner,schedule)!=0){abortCargo(level,owner);return;} if (cargoCountdown > 0) {
            entityData.set(FLIGHT_STAGE, -cargoCountdown);
            if (--cargoCountdown != 0) {
                if (cargoCountdown <= 20 && cargoCountdown % 4 == 0) {
                    level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.15, getZ(), 8, 0.52, 0.13, 0.52, 0.035);
                }
                return;
            }
            if (checkCargo(level, owner, cargoDeparture) != Status.READY) {
                abortCargo(level, owner);
                return;
            }
            setNoGravity(true);
            setOnGround(false);
            setDeltaMovement(0, 0.16, 0);
            needsSync = true;
            entityData.set(FLIGHT_STAGE, 1);
            RocketLaunchPadBlock.emitLaunchEffect(level, cargoDeparture);
            return;
        }
        double climbed = getY() - deckY;
        if (verticalCollision || !level.getBlockState(cargoDeparture).is(Machines.ROCKET_LAUNCH_PAD.get())) {
            abortCargo(level, owner);
            return;
        }
        if (climbed >= CARGO_FLIGHT_HEIGHT) {
            int batch = projectedBatchCount(level);
            CargoMission mission = CargoMission.ofBatch(cargo.getItem(0), cargoTarget, solarSector, blackHoleOrbit, batch);
            ItemStack rocket = getItem().copy();
            if (mission == null || !hasStockForBatch(cargo.getItem(0), batch)
                    || checkCargo(level, owner, cargoDeparture) != Status.READY
                    || !CargoMission.dispatchQuoted(level,owner,rocket,cargo.getItem(0),cargoTarget,mission.sector(),batch,cargoQuoteCost<cargoQuoteBase?cargoQuoteCost:mission.fuel(),cargoDeparture,cargoQuoteTier)) {
                abortCargo(level, owner);
                return;
            }
            if(schedule!=null){
                if(!dev.astralindustries.aris.ArisModuleTasks.spendMission(level,owner,cargoDeparture,dev.astralindustries.aris.ArisMissionScheduleData.COST))throw new IllegalStateException("Validated A.R.I.S. mission energy changed within dispatch");
                if(!dev.astralindustries.aris.ArisMissionScheduleData.get(level).clear(owner.getUUID(),schedule))throw new IllegalStateException("Validated A.R.I.S. schedule changed within dispatch");
                owner.sendSystemMessage(Component.translatable("message.astral_industries.aris_schedule_dispatched"));dev.astralindustries.aris.ArisPersonalityData.emit(owner,dev.astralindustries.aris.ArisPersonalityData.Event.MISSION);
            }
            // Server thread: dispatch consumed the bay; debit the already validated prefix exactly.
            lastCargoBase=mission.fuel();lastCargoCost=cargoQuoteCost<cargoQuoteBase?cargoQuoteCost:mission.fuel();routeStock.subList(0, batch - 1).clear();
            setItem(rocket);
            cargo.setItem(0, ItemStack.EMPTY);
            cargoReturning = true;
            setDeltaMovement(Vec3.ZERO);
            owner.sendSystemMessage(Component.translatable(switch (mission.route()) {
                case DYSON -> "message.astral_industries.dyson_dispatched";
                case BLACK_HOLE -> "message.astral_industries.black_hole_dispatched";
                case PLANETARY_STATION -> "message.astral_industries.station_kit_dispatched";
                default -> "message.astral_industries.cargo_dispatched";
            }));
            return;
        }
        entityData.set(FLIGHT_STAGE, Math.clamp((int) (climbed * ASCENT_TICKS / CARGO_FLIGHT_HEIGHT), 1, ASCENT_TICKS));
        setDeltaMovement(0, Math.min(1.25, 0.22 + climbed * 0.09), 0);
        needsSync = true;
    }

    private void abortCargo(ServerLevel level, Player owner) {
        parkCargo(level);
        owner.sendOverlayMessage(Component.translatable("message.astral_industries.cargo_aborted"));
    }

    private void parkCargo(ServerLevel level) {
        Vec3 safe = Vec3.atBottomCenterOf(cargoDeparture);
        if (level.getBlockState(cargoDeparture).is(Machines.ROCKET_LAUNCH_PAD.get())
                && level.getBlockState(cargoDeparture.above()).isAir() && level.getBlockState(cargoDeparture.above(2)).isAir()) {
            safe = safe.add(0, RocketLaunchPadBlock.DECK_HEIGHT + 0.01, 0);
        } else {
            safe = Vec3.atBottomCenterOf(level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cargoDeparture));
        }
        cargoDeparture = null;
        cargoQuoteBase=cargoQuoteCost=cargoQuoteBatch=0;cargoQuoteTier=1;
        cargoCountdown = 0;
        cargoReturning = false;
        updateCargoVisual();
        entityData.set(FLIGHT_STAGE, 0);
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        teleportTo(safe.x, safe.y, safe.z);
        needsSync = true;
    }

    private void ignite(ServerLevel server) {
        BlockPos pad = blockPosition();
        Entity pilot = getFirstPassenger();
        if (!(pilot instanceof Player player)) return;
        RocketProfile deckProfile = isLandingModule() ? null : RocketItem.profile(getItem());
        if (!isLandingModule() && !RocketLaunchPadBlock.hasLaunchDeck(server, pad, deckProfile)) {
            RocketLaunchPadBlock.warnDeckSize(player, deckProfile, false);
            ejectPassengers();
            return;
        }
        if (!canDepartAt(pad)
                || !RocketLaunchPadBlock.hasCrewedClearance(server, pad, deckProfile)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_obstructed"));
            ejectPassengers();
            return;
        }
        int fuel = RocketItem.fuelLevel(getItem());
        String route = RocketItem.destination(getItem());
        if (!route.isEmpty()) {
            var trip = RocketLaunchPadBlock.resolveDestination(getItem(), route, server, pad, player);
            if (trip == null) {
                ejectPassengers();
                return;
            }
            var origin = FlightSite.at(server);
            var destination = FlightSite.at(trip.level());
            ceiling = server.getMaxY() - 6;
            cruiseDuration = FlightSite.transitTicks(origin, destination);
            int clearance = cruiseDuration == 0 ? ROUTE_CLEARANCE : server.getMaxY() - pad.getY();
            if ((ceiling <= pad.getY() && cruiseDuration > 0)
                    || !RocketLaunchPadBlock.hasCrewedClearance(server, pad, clearance, deckProfile)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_obstructed"));
                ejectPassengers();
                return;
            }
            departure = pad;
            ascentTicks = ASCENT_TICKS;
            cruiseTicks = 0;
            entityData.set(FLIGHT_STAGE, 1);
            setOnGround(false);
            setDeltaMovement(0.0, 0.10, 0.0);
            needsSync = true;
            RocketLaunchPadBlock.emitLaunchEffect(server, pad);
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_ascent"));
            return;
        }
        if (fuel < RocketLaunchPadBlock.FUEL_COST) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_fuel_low",
                    RocketLaunchPadBlock.FUEL_COST));
            ejectPassengers();
            return;
        }
        var fueledRocket = getItem().copy();
        RocketItem.setFuelLevel(fueledRocket, fuel - RocketLaunchPadBlock.FUEL_COST);
        setItem(fueledRocket);
        setOnGround(false);
        setDeltaMovement(0.0, 0.65, 0.0);
        needsSync = true;
        RocketLaunchPadBlock.emitLaunchEffect(server, pad);
    }

    private void advanceAscent(ServerLevel server) {
        if (!(getFirstPassenger() instanceof ServerPlayer pilot)) {
            abortFlight();
            return;
        }
        if (verticalCollision && getY() > departure.getY() + 1.0 && cruiseTicks == 0) {
            pilot.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_obstructed"));
            abortFlight();
            return;
        }
        if (cruiseDuration > 0) {
            double remaining = ceiling - getY();
            if (remaining > 0.10 && cruiseTicks == 0) {
                double climbed = Math.max(0, getY() - departure.getY());
                entityData.set(FLIGHT_STAGE, Math.clamp(
                        (int) (ASCENT_TICKS * climbed / (ceiling - departure.getY())), 1, ASCENT_TICKS));
                setDeltaMovement(0, Math.min(remaining, 0.16 + Math.min(3.2, climbed / 18.0)), 0);
                needsSync = true;
                return;
            }
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            if (cruiseTicks == 0) {
                cruiseTicks = cruiseDuration + 1;
                if (isLandingModule()) {
                    pilot.sendSystemMessage(Component.translatable("message.astral_industries.rocket_orbit_rendezvous"));
                }
            }
            if (--cruiseTicks > 0) {
                entityData.set(TRANSIT_SECONDS, (cruiseTicks + 19) / 20);
                return;
            }
        } else if (--ascentTicks > 0) {
            double progress = 1.0 - (double) ascentTicks / ASCENT_TICKS;
            entityData.set(FLIGHT_STAGE, ASCENT_TICKS - ascentTicks);
            setDeltaMovement(0, 0.10 + 0.78 * progress * progress, 0);
            needsSync = true;
            return;
        }
        String route = RocketItem.destination(getItem());
        var trip = RocketLaunchPadBlock.resolveDestination(getItem(), route, server, departure, pilot);
        if (trip == null || !transferToArrival(server, pilot, trip)) abortFlight();
    }

    private boolean transferToArrival(ServerLevel source, ServerPlayer pilot, RocketLaunchPadBlock.FlightDestination trip) {
        ServerLevel destination = trip.level();
        LandingApproach landing = trip.approach();
        var arriving = Machines.BOARDABLE_ROCKET.get().create(destination, EntitySpawnReason.TRIGGERED);
        if (arriving == null) return false;
        var fueled = getItem().copy();
        RocketLaunchPadBlock.prepareReturn(fueled, source, departure, isLandingModule(), trip.fuel());
        arriving.setItem(fueled);
        arriving.setTarget(pilot.getUUID());
        arriving.setYRot(getYRot());
        arriving.approach = landing;
        arriving.entityData.set(DESCENT, 1);
        arriving.entityData.set(LANDING_MODULE, landing.module());
        arriving.setNoGravity(true);
        Vec3 upper = landing.touchdown().add(0, LandingApproach.HEIGHT, 0);
        arriving.setPos(upper);
        // Create the arrival vehicle before committing the source rocket and its fuel.
        if (!destination.addFreshEntity(arriving)) return false;
        pilot.stopRiding();
        if (!pilot.teleportTo(destination, upper.x, upper.y, upper.z, Set.of(), pilot.getYRot(), pilot.getXRot(), true)) {
            arriving.discard();
            return false;
        }
        pilot.resetFallDistance();
        if (pilot.startRiding(arriving, true, true)) {
            discard();
            return true;
        }
        arriving.discard();
        Vec3 back = returnPosition();
        pilot.teleportTo(source, back.x, back.y, back.z, Set.of(), pilot.getYRot(), pilot.getXRot(), true);
        return false;
    }

    private void advanceDescent(ServerLevel level) {
        Vec3 target = approach.touchdown();
        double remaining = getY() - target.y;
        if (remaining <= 4 || verticalCollision) {
            if (!approach.canTouchDown(level, this)) {
                FlightSite site = FlightSite.at(level);
                LandingApproach alternate = site == FlightSite.EVENTIDE
                        ? EventideQaLanding.prepare(level, approach.pos(), RocketItem.profile(getItem()), this)
                        : site != null && site.isStation()
                        ? LandingApproach.alternateDeck(level, approach.pos(), this) : null;
                if (alternate == null && site != FlightSite.EVENTIDE) alternate = LandingApproach.surface(level, approach.pos(), this);
                if (alternate != null) {
                    approach = alternate;
                    entityData.set(LANDING_MODULE, alternate.module());
                    Vec3 high = alternate.touchdown().add(0, LandingApproach.HEIGHT, 0);
                    teleportTo(high.x, high.y, high.z);
                    setDeltaMovement(Vec3.ZERO);
                    needsSync = true;
                    return;
                }
                setDeltaMovement(Vec3.ZERO);
                if (getFirstPassenger() instanceof ServerPlayer pilot && tickCount % 40 == 0) {
                    pilot.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_landing_unavailable"));
                }
                return;
            }
            if (remaining <= 0.025 || verticalCollision) {
                finishLanding(level, target);
                return;
            }
        }

        entityData.set(DESCENT, Math.clamp(100 - (int) (remaining * 100 / LandingApproach.HEIGHT), 1, 99));
        double speed = Math.min(0.94, Math.max(0.075, remaining * 0.095));
        setDeltaMovement(0, -Math.min(remaining, speed), 0);
        needsSync = true;
        if (tickCount % 3 == 0 && remaining < 19) {
            level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() - 0.43, getZ(), 5, 0.19, 0.12, 0.19, 0.04);
            if (remaining < 5) {
                level.sendParticles(ParticleTypes.POOF, getX(), target.y + 0.1, getZ(),
                        11, 0.85, 0.14, 0.85, 0.045);
            }
        }
    }

    private void finishLanding(ServerLevel level, Vec3 target) {
        // Keep the checked touchdown available while the passenger is dismounted.
        teleportTo(target.x, target.y, target.z);
        setDeltaMovement(Vec3.ZERO);
        if (getFirstPassenger() instanceof ServerPlayer pilot) {
            pilot.resetFallDistance();
            dev.astralindustries.orbit.PlanetaryStations.recordLanding(pilot, FlightSite.at(level));
            pilot.sendOverlayMessage(Component.translatable(isLandingModule()
                    ? "message.astral_industries.rocket_module_arrived" : "message.astral_industries.rocket_deck_arrived"));
        }
        ejectPassengers();
        RocketLaunchPadBlock.emitArrivalEffect(level, approach.pos());
        approach = null;
        entityData.set(DESCENT, 0);
        setNoGravity(false);
        needsSync = true;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (departure != null) return returnPosition();
        if (approach != null && level() instanceof ServerLevel server) {
            if (approach.canTouchDown(server, this)) return approach.touchdown();
            var alternate = FlightSite.at(server) == FlightSite.EVENTIDE
                    ? EventideQaLanding.prepare(server, approach.pos(), RocketItem.profile(getItem()), this)
                    : LandingApproach.surface(server, approach.pos(), this);
            if (alternate != null) return alternate.touchdown();
        }
        return super.getDismountLocationForPassenger(passenger);
    }


    private Vec3 returnPosition() {
        if (isLandingModule() && level() instanceof ServerLevel server && LandingApproach.validSurface(server, departure)) {
            return new LandingApproach(departure, true).touchdown();
        }
        if (!isLandingModule() && RocketLaunchPadBlock.hasLaunchClearance(level(), departure)
                && level().getBlockState(departure).is(Machines.ROCKET_LAUNCH_PAD.get())) {
            return Vec3.atBottomCenterOf(departure).add(0, RocketLaunchPadBlock.DECK_HEIGHT + 0.01, 0);
        }
        return Vec3.atBottomCenterOf(level().getHeightmapPos(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, departure));
    }

    private void abortFlight() {
        Vec3 safe = returnPosition();
        ejectPassengers();
        departure = null;
        ascentTicks = 0;
        cruiseDuration = 0;
        cruiseTicks = 0;
        entityData.set(FLIGHT_STAGE, 0);
        entityData.set(TRANSIT_SECONDS, 0);
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        teleportTo(safe.x, safe.y, safe.z);
        needsSync = true;
    }

    boolean canPlanFlight(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && player.level() == level()
                && player.distanceToSqr(this) <= 36 && player.getUUID().equals(getTarget())
                && !isRemoved() && !isVehicle() && departure == null && approach == null && !isCargo() && canDepartAt(blockPosition());
    }

    private boolean canDepartAt(BlockPos pos) {
        return isLandingModule()
                ? level() instanceof ServerLevel server && Math.abs(getDeltaMovement().y) < 0.2 && LandingApproach.validSurface(server, pos)
                : isAtLaunchDeck(pos);
    }

    private boolean isCargo() {
        var profile = RocketItem.profile(getItem());
        return profile != null && profile.carriesCargo();
    }

    private boolean isAtLaunchDeck(BlockPos pad) {
        return level().getBlockState(pad).is(Machines.ROCKET_LAUNCH_PAD.get())
                && Math.abs(getY() - pad.getY() - RocketLaunchPadBlock.DECK_HEIGHT) < 0.15
                && Math.abs(getDeltaMovement().y) < 0.2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        RocketProfile profile = RocketItem.profile(getItem());
        double seat = profile == null ? 0.85 : switch (profile) {
            case TIER_1 -> 2.4;
            case TIER_2 -> 4.4;
            case TIER_3 -> 5.7;
            case TIER_4 -> 8.5;
            case TIER_5 -> 10.35;
            case TIER_6 -> 13.15;
            case CARGO, INTERSTELLAR_CARGO, DEEP_SPACE_CARGO -> 0.85;
        };
        return new Vec3(0, (isLandingModule() ? 0.65 : seat) * scale, 0);
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override
    public void playerTouch(Player player) {
        RocketProfile profile = RocketItem.profile(getItem());
        if ((profile == null || !profile.canBoard()) && player.getUUID().equals(getTarget())) {
            super.playerTouch(player);
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        RocketProfile profile = RocketItem.profile(getItem());
        return profile != null && profile.canBoard() && passenger instanceof Player
                && passenger.getUUID().equals(getTarget()) && getPassengers().isEmpty();
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (FlightSite.at(level()) == null || descentPercent() > 0 || !getPassengers().isEmpty()
                || (!onGround() && !isAtLaunchDeck(blockPosition()))) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) return InteractionResult.SUCCESS_SERVER;
        if (!(player instanceof ServerPlayer serverPlayer) || !player.getUUID().equals(getTarget())) {
            return InteractionResult.PASS;
        }
        if (isCargo()) {
            if (cargoDeparture != null) return InteractionResult.FAIL;
            if (!player.isShiftKeyDown() || !cargo.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.cargo_use_console"));
                return InteractionResult.SUCCESS_SERVER;
            }
        }
        if (player.isShiftKeyDown() && !isLandingModule()) {
            if (isCargo() && !routeStock.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.cargo_clear_route_before_recover"));
                return InteractionResult.SUCCESS_SERVER;
            }
            if (player.getInventory().getFreeSlot() < 0) return InteractionResult.FAIL;
            var recovered = getItem().copy();
            if (!player.getInventory().add(recovered)) return InteractionResult.FAIL;
            discard();
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_recovered"));
            return InteractionResult.SUCCESS_SERVER;
        }
        RocketProfile profile = RocketItem.profile(getItem());
        if (profile == null || !profile.canBoard()) return InteractionResult.PASS;
        if (hand != InteractionHand.MAIN_HAND || !canPlanFlight(player)) return InteractionResult.PASS;
        if (FlightSite.at(level()) == FlightSite.EARTH || MissionControlBlock.linkedConsoleExists(this, player)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.mission_control_required"));
            return InteractionResult.SUCCESS_SERVER;
        }
        serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new FlightMapMenu(id, inventory, this, null, true),
                Component.translatable("screen.astral_industries.mission_control_emergency")));
        return InteractionResult.SUCCESS_SERVER;
    }

    boolean beginFlight(ServerPlayer pilot, String route) {
        if (!canPlanFlight(pilot)) return false;
        RocketProfile deckProfile = isLandingModule() ? null : RocketItem.profile(getItem());
        if (!isLandingModule() && !RocketLaunchPadBlock.hasLaunchDeck(level(), blockPosition(), deckProfile)) {
            RocketLaunchPadBlock.warnDeckSize(pilot, deckProfile, false);
            return false;
        }
        if (!RocketLaunchPadBlock.hasCrewedClearance(level(), blockPosition(), deckProfile)) {
            pilot.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_obstructed"));
            return false;
        }
        if (route.isEmpty()) {
            if (isLandingModule()) return false;
            var fuel = new RocketLaunchPadBlock.TravelFuel(RocketLaunchPadBlock.FUEL_COST, false);
            if (!fuel.hasEnough(getItem())) return false;
        } else if (RocketLaunchPadBlock.resolveDestination(getItem(), route, pilot.level(), blockPosition(), pilot) == null) {
            return false;
        }
        if (!pilot.startRiding(this, false, true)) return false;
        ItemStack planned = getItem().copy();
        RocketItem.setDestination(planned, route);
        setItem(planned);
        ignitionTicks = COUNTDOWN_TICKS;
        entityData.set(FLIGHT_STAGE, -COUNTDOWN_TICKS);
        if (level() instanceof ServerLevel soundLevel)
            dev.astralindustries.registry.AstralSounds.play(soundLevel, blockPosition(),
                    dev.astralindustries.registry.AstralSounds.IGNITION.get(), 0.55f);
        pilot.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_boarded"));
        return true;
    }
}





