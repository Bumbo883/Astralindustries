package dev.astralindustries.industrial;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OilFieldFeature extends Feature<NoneFeatureConfiguration> {
    static final int REGION_SIZE = 96;
    static final int LOCAL_RANGE = 64;
    private static final int SEEP_SOURCES = 5;
    private static final int SEEP_SEARCH_RADIUS = 3;
    private static final int SEEP_REACH = SEEP_SEARCH_RADIUS + 1;

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);

    static {
        FEATURES.register("oil_field", () -> new OilFieldFeature(NoneFeatureConfiguration.CODEC));
    }

    public static void register(IEventBus bus) { FEATURES.register(bus); }

    private OilFieldFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Level.OVERWORLD)) return false;
        BlockPos origin = context.origin();
        Field field = fieldAt(level.getSeed(), Math.floorDiv(origin.getX(), REGION_SIZE), Math.floorDiv(origin.getZ(), REGION_SIZE));
        if ((origin.getX() >> 4) != (field.x() >> 4) || (origin.getZ() >> 4) != (field.z() >> 4)) return false;

        int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, field.x(), field.z());
        int top = surface - 8;
        int skySurface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, field.x(), field.z()) - 1;
        BlockPos seepCenter = new BlockPos(field.x(), skySurface, field.z());
        if (OilFluids.isDeposit(level.getBlockState(seepCenter))) return false;
        for (int depth = 0; depth < 3; depth++) {
            int y = top - depth * 5;
            if (y - 1 < level.getMinY()) break;
            BlockPos center = new BlockPos(field.x(), y, field.z());
            var rock = level.getBlockState(center);
            if (OilFluids.isDeposit(rock)) return false;
            if (!rock.is(BlockTags.BASE_STONE_OVERWORLD)) continue;
            placeDeposit(level, center, field.radius(), findSeep(level, center));
            return true;
        }
        return false;
    }

    private static List<BlockPos> findSeep(LevelAccessor level, BlockPos underground) {
        for (BlockPos column : BlockPos.spiralAround(underground, SEEP_SEARCH_RADIUS, Direction.EAST, Direction.SOUTH)) {
            int surfaceY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ()) - 1;
            if (surfaceY <= underground.getY() + 1) continue;
            var sites = seepFootprint(level, column.atY(surfaceY));
            if (!sites.isEmpty()) return sites;
        }
        return List.of();
    }

    static void placeDeposit(LevelAccessor level, BlockPos center, int radius, List<BlockPos> surface) {
        var underground = new ArrayList<BlockPos>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 0, radius))) {
            int x = pos.getX() - center.getX();
            int z = pos.getZ() - center.getZ();
            if (x * x + z * z <= radius * radius && level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
                if (!pos.equals(center)) underground.add(pos.immutable());
            }
        }

        if (level.getBlockState(center).is(BlockTags.BASE_STONE_OVERWORLD)) underground.add(center);

        // A surface seep relocates sources from the same reservoir.
        int surfaced = 0;
        if (underground.size() > SEEP_SOURCES) {
            for (BlockPos pos : surface) {
                if (placeSource(level, pos)) surfaced++;
            }
        }
        for (int index = surfaced; index < underground.size(); index++) {
            placeSource(level, underground.get(index));
        }
    }

    private static boolean placeSource(LevelAccessor level, BlockPos pos) {
        if (!level.setBlock(pos, OilFluids.POOL.get().defaultBlockState(), Block.UPDATE_CLIENTS)) return false;
        level.scheduleTick(pos, OilFluids.STILL.get(), OilFluids.STILL.get().getTickDelay(level));
        return true;
    }

    static List<BlockPos> seepFootprint(LevelAccessor level, BlockPos center) {
        var pool = new ArrayList<BlockPos>(SEEP_SOURCES);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
            int distance = Math.abs(pos.getX() - center.getX()) + Math.abs(pos.getZ() - center.getZ());
            if (distance > 2) continue;
            var ground = level.getBlockState(pos);
            if (!ground.getFluidState().isEmpty() || (!ground.is(BlockTags.DIRT) && !ground.is(BlockTags.SAND)
                    && !ground.is(BlockTags.BASE_STONE_OVERWORLD) && !ground.is(Blocks.GRAVEL))
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return List.of();
            }
            if (distance < 2) {
                if (!level.getBlockState(pos.above()).isAir()) {
                    return List.of();
                }
                pool.add(pos.immutable());
            } else if (!ground.isFaceSturdy(level, pos, Direction.UP)) {
                return List.of();
            }
        }
        return pool;
    }

    static Field fieldAt(long seed, int regionX, int regionZ) {
        var random = RandomSource.create(seed ^ ((long) regionX * 341873128712L + (long) regionZ * 132897987541L));
        int x = regionX * REGION_SIZE + random.nextInt(REGION_SIZE / 16) * 16 + 8;
        int z = regionZ * REGION_SIZE + random.nextInt(REGION_SIZE / 16) * 16 + 8;
        return new Field(x, z, 2 + random.nextInt(2));
    }

    record Field(int x, int z, int radius) {
        double distanceSquared(BlockPos pos) {
            double dx = (double) x - pos.getX();
            double dz = (double) z - pos.getZ();
            return dx * dx + dz * dz;
        }

        BlockPos findDeposit(Level level, BlockPos origin) {
            BlockPos column = new BlockPos(x, 0, z);
            if (!level.hasChunkAt(column)) return null;
            // Find actual reservoir blocks even if a cave or excavation exposes the deposit.
            int bottom = level.getMinY();
            BlockPos closest = null;
            double minimum = Double.MAX_VALUE;
            var scan = new BlockPos.MutableBlockPos();
            for (int dx = -SEEP_REACH; dx <= SEEP_REACH; dx++) {
                for (int dz = -SEEP_REACH; dz <= SEEP_REACH; dz++) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - 1;
                    for (int y = top; y >= bottom; y--) {
                        scan.set(x + dx, y, z + dz);
                        if (OilFluids.isDeposit(level.getBlockState(scan))) {
                            double distance = scan.distSqr(origin);
                            if (distance < minimum) {
                                minimum = distance;
                                closest = scan.immutable();
                            }
                            break;
                        }
                    }
                }
            }
            return closest;
        }

        int estimatedCanisters() {
            return radius == 2 ? 26 : 58;
        }
    }
}
