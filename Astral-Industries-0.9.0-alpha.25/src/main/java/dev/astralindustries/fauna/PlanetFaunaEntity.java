package dev.astralindustries.fauna;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

public final class PlanetFaunaEntity extends PathfinderMob {
    /** Sentinel standby/alert state, server-authoritative and synced for the visor/posture. */
    private static final EntityDataAccessor<Boolean> DATA_ALERT =
            SynchedEntityData.defineId(PlanetFaunaEntity.class, EntityDataSerializers.BOOLEAN);
    /** Cryolume sample recovery: dimmed (no glow pose) while the 5-minute sample cooldown runs. */
    private static final EntityDataAccessor<Boolean> DATA_DIM =
            SynchedEntityData.defineId(PlanetFaunaEntity.class, EntityDataSerializers.BOOLEAN);
    private final PlanetSpecies species;
    private int sentinelProvokedUntil;
    private long sampleCooldownUntil;

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ALERT, false);
        builder.define(DATA_DIM, false);
    }

    public boolean isAlert() { return entityData.get(DATA_ALERT); }

    public void setAlert(boolean alert) { entityData.set(DATA_ALERT, alert); }

    public boolean isDim() { return entityData.get(DATA_DIM); }

    public void setDim(boolean dim) { entityData.set(DATA_DIM, dim); }

    public PlanetFaunaEntity(EntityType<? extends PlanetFaunaEntity> type, Level level, PlanetSpecies species) {
        super(type, level);
        this.species = species; if(species==PlanetSpecies.VOID_GUARDIAN)refreshDimensions();
        if (species == PlanetSpecies.AMBER_FLOATER) {
            moveControl = new FlyingMoveControl(this, 18, true);
            setNoGravity(true);
        }
        if (species.aquatic()) {
            navigation = new net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation(this, level);
            moveControl = new FlyingMoveControl(this, 12, true);
            setNoGravity(true);
        }
        if (level instanceof ServerLevel) installGoals();
    }

    public static AttributeSupplier.Builder createAttributes(PlanetSpecies species) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, species.health()).add(Attributes.SCALE, species==PlanetSpecies.VOID_GUARDIAN ? 3.1/2.7 : 1.0)
                .add(Attributes.MOVEMENT_SPEED, species.speed())
                .add(Attributes.FLYING_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, species.damage())
                .add(Attributes.FOLLOW_RANGE, (species == PlanetSpecies.ICE_WARDEN || species == PlanetSpecies.VAULT_CUSTODIAN) ? 13.0 : 18.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, species == PlanetSpecies.VOID_GUARDIAN ? 0.75 : species == PlanetSpecies.VAULT_CUSTODIAN ? 0.8 : species == PlanetSpecies.ICE_WARDEN ? 0.6 : 0.1);
    }

    @Override protected net.minecraft.world.phys.AABB getAttackBoundingBox(double reach) { return super.getAttackBoundingBox(species==PlanetSpecies.VOID_GUARDIAN ? reach+.65 : species==PlanetSpecies.VAULT_CUSTODIAN ? reach+.55 : reach); }

    /** PathfinderMob's default obstruction test rejects every liquid. Aquatic species need
     *  a real submerged body-sized opening, while all terrestrial species keep vanilla checks. */
    @Override public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        if(!species.aquatic())return super.checkSpawnObstruction(level);
        var head=BlockPos.containing(getX(),getBoundingBox().maxY-0.01,getZ());
        return level.getFluidState(blockPosition()).is(net.minecraft.tags.FluidTags.WATER)
                && level.getFluidState(head).is(net.minecraft.tags.FluidTags.WATER)
                && level.noCollision(this) && level.isUnobstructed(this);
    }
    @Override public boolean canBreatheUnderwater() {
        return species!=null && species.aquatic() || super.canBreatheUnderwater();
    }

    private void installGoals() {
        if (species == PlanetSpecies.AMBER_FLOATER) {
            goalSelector.addGoal(1, new DriftGoal());
            return;
        }
        if (species == PlanetSpecies.CRYOLUME) {
            // Passive: slow drift in the water, slow flight from players (approved board).
            goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 6.0F, 0.9, 1.2));
            goalSelector.addGoal(2, new SwimDriftGoal());
            goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
            return;
        }
        if (species == PlanetSpecies.ABYSSAL_HUNTER) {
            // Territorial predator: pursues only inside its 16-block home ring (tick clears wider targets).
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
            goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.85));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                    (target, level) -> isWithinHome(target.blockPosition())));
            goalSelector.addGoal(4, new SwimDriftGoal());
            goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
            return;
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        if (species == PlanetSpecies.BASALT_GRAZER || species == PlanetSpecies.PRISMATIC_GRAZER) {
            goalSelector.addGoal(1, new PanicGoal(this, 1.35));
        } else if (species == PlanetSpecies.REGOLITH_CRAWLER) {
            // Neutral rock mimic: ignores everyone until hurt, then defends itself (no nearest-target goal).
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
        } else if (species == PlanetSpecies.LUNAR_SENTINEL) {
            // Dormant by default; wakes when provoked or when a player comes very close (see tick),
            // leashed to its installation home and never chases endlessly.
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
            goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.85));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                    (target, level) -> isAlert() && isWithinHome(target.blockPosition())));
        } else if (species == PlanetSpecies.DUNE_BURROWER || species == PlanetSpecies.CRIMSON_STALKER || species == PlanetSpecies.VAULT_CUSTODIAN || species==PlanetSpecies.VOID_GUARDIAN) {
            goalSelector.addGoal(2, new TelegraphAttack());
            goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.85));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                    (target, server) -> isWithinHome(target.blockPosition())));
        } else {
            if (species == PlanetSpecies.ICEBREAKER) goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.35F));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, species == PlanetSpecies.ICE_WARDEN ? 1.25 : 1.1, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            if (species == PlanetSpecies.ICE_WARDEN) {
                goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.85));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                        (target, level) -> isWithinHome(target.blockPosition())));
            }
        }
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    public PlanetSpecies species() { return species; }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData data) {
        if (species == PlanetSpecies.ICE_WARDEN) setHomeTo(blockPosition(), 24); if (species == PlanetSpecies.VAULT_CUSTODIAN) setHomeTo(blockPosition(), 8); if(species==PlanetSpecies.VOID_GUARDIAN)setHomeTo(blockPosition(),16);
        if (species == PlanetSpecies.LUNAR_SENTINEL) setHomeTo(blockPosition(), 24);
        if (species == PlanetSpecies.CRIMSON_STALKER) setHomeTo(blockPosition(), 22);
        if (species == PlanetSpecies.DUNE_BURROWER) setHomeTo(blockPosition(), 28);
        if (species == PlanetSpecies.ABYSSAL_HUNTER) setHomeTo(blockPosition(), 16);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (species == PlanetSpecies.LUNAR_SENTINEL) output.putBoolean("Alert", isAlert());
        if (species == PlanetSpecies.CRYOLUME) output.putLong("SampleCooldownUntil", sampleCooldownUntil);
    }

    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        if (species == PlanetSpecies.LUNAR_SENTINEL) setAlert(input.getBooleanOr("Alert", false));
        if (species == PlanetSpecies.CRYOLUME) {
            sampleCooldownUntil = input.getLongOr("SampleCooldownUntil", 0L);
            setDim(sampleCooldownUntil > (level() == null ? 0L : level().getGameTime()));
        }
    }

    /** Cryolume sample by interaction, without killing (approved board): 1 sample per 5-minute cycle. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (species != PlanetSpecies.CRYOLUME || hand != net.minecraft.world.InteractionHand.MAIN_HAND)
            return super.mobInteract(player, hand);
        if (level().isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
        if (isDim()) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                    "message.astral_industries.cryolume_recovering"));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        var sample = new net.minecraft.world.item.ItemStack(dev.astralindustries.registry.AstralContent.CRYOLUME_SAMPLE.get());
        if (!player.getInventory().add(sample)) player.drop(sample, false);
        sampleCooldownUntil = level().getGameTime() + 6000L;   // 5 minutes
        setDim(true);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel) {
            if (species.category() == MobCategory.MONSTER && level().getDifficulty() == Difficulty.PEACEFUL) {
                discard();
                return;
            }
            if (species == PlanetSpecies.ICE_WARDEN && getTarget() != null && !isWithinHome(getTarget().blockPosition())) {
                setTarget(null);
                getNavigation().stop();
            }
            if (species == PlanetSpecies.LUNAR_SENTINEL) tickSentinel();
            if ((species == PlanetSpecies.CRIMSON_STALKER || species == PlanetSpecies.DUNE_BURROWER
                    || species == PlanetSpecies.ABYSSAL_HUNTER || species == PlanetSpecies.VAULT_CUSTODIAN || species==PlanetSpecies.VOID_GUARDIAN)
                    && getTarget() != null && (!isWithinHome(getTarget().blockPosition()) || !isWithinHome(blockPosition()))) {
                setTarget(null);
                setAlert(false);
                getNavigation().stop();
            }
            if (species == PlanetSpecies.CRYOLUME && isDim() && level().getGameTime() >= sampleCooldownUntil)
                setDim(false);
        }
    }

    @Override public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof Player attacker) {
            if (species == PlanetSpecies.LUNAR_SENTINEL) {
                setAlert(true);
                sentinelProvokedUntil = tickCount + 60;
            }
            if (species == PlanetSpecies.REGOLITH_CRAWLER) setTarget(attacker);
        }
        return hurt;
    }

    /** Dormant guards wake on provocation or a very close player, then stand down when nothing is near. */
    private void tickSentinel() {
        if (isNoAi()) return; // poses stay frozen exactly as summoned/placed for QA captures
        if (tickCount % 10 != 0) return;
        var level = level();
        Player nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Player candidate : level.players()) {
            if (!candidate.isAlive() || candidate.isSpectator() || candidate.isCreative()) continue;
            double dist = distanceToSqr(candidate);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = candidate;
            }
        }
        if (getTarget() != null) setAlert(true);
        if (!isAlert() && nearest != null && nearestDist <= 16.0) setAlert(true);
        if (isAlert() && tickCount >= sentinelProvokedUntil && getTarget() == null
                && (nearest == null || nearestDist > 36.0)) setAlert(false);
        // Leash only applies once a home was installed (finalizeSpawn at natural/QA spawn);
        // freshly created entities have no restriction yet and must not lose their target.
        if (hasHome() && getTarget() != null && !isWithinHome(getTarget().blockPosition())) {
            setTarget(null);
            getNavigation().stop();
            setAlert(false);
        }
    }

    @Override public int getMaxSpawnClusterSize() {
        if (species == PlanetSpecies.ABYSSAL_HUNTER || species == PlanetSpecies.REGOLITH_CRAWLER || species == PlanetSpecies.PRISMATIC_GRAZER || species == PlanetSpecies.AMBER_FLOATER) return 1;
        return species == PlanetSpecies.BASALT_GRAZER ? 3 : 2;
    }

    /** Slow swim to a nearby water point (Cryolume drift; Hunter territory patrol). */
    private final class SwimDriftGoal extends Goal {
        private int delay;

        SwimDriftGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return true; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void tick() {
            if (--delay > 0 && !getMoveControl().hasWanted()) delay = 0;
            if (delay > 0) return;
            delay = 30 + getRandom().nextInt(40);
            for (int attempt = 0; attempt < 6; attempt++) {
                BlockPos dest = blockPosition().offset(getRandom().nextInt(13) - 6, getRandom().nextInt(5) - 2,
                        getRandom().nextInt(13) - 6);
                if (!level().hasChunkAt(dest)) continue;
                if (species == PlanetSpecies.ABYSSAL_HUNTER && hasHome() && !isWithinHome(dest)) continue;
                if (!level().getFluidState(dest).is(net.minecraft.tags.FluidTags.WATER)) continue;
                getMoveControl().setWantedPosition(dest.getX() + 0.5, dest.getY() + 0.5, dest.getZ() + 0.5,
                        species == PlanetSpecies.ABYSSAL_HUNTER ? 1.0 : 0.6);
                return;
            }
        }
    }

    private final class TelegraphAttack extends MeleeAttackGoal {
        private int windup;

        TelegraphAttack() { super(PlanetFaunaEntity.this, 1.15, false); }

        @Override public boolean canContinueToUse() {
            if (windup <= 0) return super.canContinueToUse();
            // Windup stops navigation, which would make the vanilla goal (followingTargetEvenIfNotSeen=false)
            // abort next tick and reset the windup before the strike; keep it alive while the duel stays valid.
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return false;
            if (target instanceof Player player && (player.isSpectator() || player.isCreative())) return false;
            return isWithinHome(blockPosition()) && isWithinHome(target.blockPosition());
        }

        @Override protected void checkAndPerformAttack(LivingEntity target) {
            if (windup == 0) {
                if (!canPerformAttack(target)) return;
                windup = species==PlanetSpecies.VOID_GUARDIAN ? 18 : species == PlanetSpecies.VAULT_CUSTODIAN ? 18 : species == PlanetSpecies.DUNE_BURROWER ? 15 : 12;
                setAlert(true);
            }
            getNavigation().stop();
            if (species == PlanetSpecies.DUNE_BURROWER && level() instanceof ServerLevel server) {
                var sand = server.getBlockState(blockPosition().below());
                if (dev.astralindustries.mars.MarsDecor.duneGround(sand)) {
                    server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                            net.minecraft.core.particles.ParticleTypes.BLOCK, sand), getX(), getY() + 0.1, getZ(),
                            3, 0.38, 0.10, 0.38, 0.03);
                }
            }
            if (--windup == 0) {
                setAlert(false);
                super.checkAndPerformAttack(target);
                resetAttackCooldown();
            }
        }

        @Override public void stop() {
            super.stop();
            windup = 0;
            setAlert(false);
        }
    }

    private final class DriftGoal extends Goal {
        private int delay;

        DriftGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return true; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void tick() {
            if (--delay > 0 && !getMoveControl().hasWanted()) delay = 0;
            if (delay > 0) return;
            delay = 26 + getRandom().nextInt(28);
            for (int attempt = 0; attempt < 5; attempt++) {
                BlockPos column = blockPosition().offset(getRandom().nextInt(9) - 4, 0, getRandom().nextInt(9) - 4);
                if (!level().hasChunkAt(column)) continue;
                BlockPos surface = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                int offset = 2 + getRandom().nextInt(3);
                BlockPos destination = surface.above(offset);
                if (destination.distSqr(blockPosition()) > 64.0 || !level().getBlockState(destination).isAir()
                        || !level().getBlockState(destination.above()).isAir()) continue;
                getMoveControl().setWantedPosition(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5, 0.8);
                return;
            }
        }
    }
}

