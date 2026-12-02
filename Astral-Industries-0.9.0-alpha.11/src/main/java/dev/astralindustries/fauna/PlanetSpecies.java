package dev.astralindustries.fauna;

import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

public enum PlanetSpecies {
    BASALT_GRAZER("basalt_grazer", FlightSite.MARS, MobCategory.CREATURE, 1.45F, 1.17F, 24, 0.22, 2),
    ICEBREAKER("icebreaker", FlightSite.EUROPA, MobCategory.MONSTER, 1.55F, 0.90F, 22, 0.29, 4),
    AMBER_FLOATER("amber_floater", FlightSite.TITAN, MobCategory.CREATURE, 0.82F, 1.44F, 12, 0.19, 1),
    ICE_WARDEN("ice_warden", FlightSite.TRITON, MobCategory.MONSTER, 1.15F, 1.48F, 36, 0.25, 6);

    private final String id;
    private final FlightSite habitat;
    private final MobCategory category;
    private final float width;
    private final float height;
    private final double health;
    private final double speed;
    private final double damage;

    PlanetSpecies(String id, FlightSite habitat, MobCategory category, float width, float height,
                  double health, double speed, double damage) {
        this.id = id;
        this.habitat = habitat;
        this.category = category;
        this.width = width;
        this.height = height;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
    }

    public String id() { return id; }
    public FlightSite habitat() { return habitat; }
    public MobCategory category() { return category; }
    public float width() { return width; }
    public float height() { return height; }
    double health() { return health; }
    double speed() { return speed; }
    double damage() { return damage; }

    public boolean canSpawn(ServerLevelAccessor level, BlockPos pos) {
        if (FlightSite.at(level.getLevel()) != habitat) return false;
        if (category == MobCategory.MONSTER
                && (level.getDifficulty() == Difficulty.PEACEFUL || level.getBrightness(LightLayer.BLOCK, pos) >= 8)) return false;
        var state = level.getBlockState(pos.below());
        boolean surface = level.canSeeSky(pos);
        return switch (this) {
            case BASALT_GRAZER -> surface && (state.is(Blocks.RED_SAND) || state.is(Blocks.RED_TERRACOTTA));
            case ICEBREAKER -> state.is(Blocks.PACKED_ICE) || state.is(Machines.EUROPA_ICE.get());
            case AMBER_FLOATER -> surface && (state.is(Blocks.ORANGE_TERRACOTTA) || state.is(Blocks.BROWN_TERRACOTTA)
                    || state.is(Blocks.RED_TERRACOTTA));
            case ICE_WARDEN -> surface && (state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SNOW_BLOCK))
                    && nearRelay(level.getLevel().getSeed(), pos);
        };
    }

    public boolean nearRelay(long seed, BlockPos pos) {
        var target = SurveyTarget.at(habitat);
        int radius = 27;
        var horizontal = pos.atY(0);
        for (int x = Math.floorDiv(pos.getX() - radius, SurveyTarget.REGION);
                x <= Math.floorDiv(pos.getX() + radius, SurveyTarget.REGION); x++) {
            for (int z = Math.floorDiv(pos.getZ() - radius, SurveyTarget.REGION);
                    z <= Math.floorDiv(pos.getZ() + radius, SurveyTarget.REGION); z++) {
                if (target.siteCenter(seed, x, z).distSqr(horizontal) <= radius * radius) return true;
            }
        }
        return false;
    }
}
