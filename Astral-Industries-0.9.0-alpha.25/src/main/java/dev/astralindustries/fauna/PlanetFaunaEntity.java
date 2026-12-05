package dev.astralindustries.fauna;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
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
    private final PlanetSpecies species;

    public PlanetFaunaEntity(EntityType<? extends PlanetFaunaEntity> type, Level level, PlanetSpecies species) {
        super(type, level);
        this.species = species;
        if (species == PlanetSpecies.AMBER_FLOATER) {
            moveControl = new FlyingMoveControl(this, 18, true);
            setNoGravity(true);
        }
        if (level instanceof ServerLevel) installGoals();
    }

    public static AttributeSupplier.Builder createAttributes(PlanetSpecies species) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, species.health())
                .add(Attributes.MOVEMENT_SPEED, species.speed())
                .add(Attributes.FLYING_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, species.damage())
                .add(Attributes.FOLLOW_RANGE, species == PlanetSpecies.ICE_WARDEN ? 13.0 : 18.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, species == PlanetSpecies.ICE_WARDEN ? 0.6 : 0.1);
    }

    private void installGoals() {
        if (species == PlanetSpecies.AMBER_FLOATER) {
            goalSelector.addGoal(1, new DriftGoal());
            return;
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        if (species == PlanetSpecies.BASALT_GRAZER) {
            goalSelector.addGoal(1, new PanicGoal(this, 1.35));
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
        if (species == PlanetSpecies.ICE_WARDEN) setHomeTo(blockPosition(), 24);
        return super.finalizeSpawn(level, difficulty, reason, data);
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
        }
    }

    @Override public int getMaxSpawnClusterSize() { return species == PlanetSpecies.BASALT_GRAZER ? 3 : 2; }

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
