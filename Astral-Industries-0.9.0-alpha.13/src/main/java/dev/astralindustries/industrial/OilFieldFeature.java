package dev.astralindustries.industrial;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OilFieldFeature extends Feature<NoneFeatureConfiguration> {
    static final int REGION_SIZE = 96;
    static final int LOCAL_RANGE = 64;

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
        for (int depth = 0; depth < 3; depth++) {
            int y = top - depth * 5;
            if (y - 1 < level.getMinY()) break;
            BlockPos center = new BlockPos(field.x(), y, field.z());
            if (!level.getBlockState(center).is(BlockTags.BASE_STONE_OVERWORLD)) continue;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-field.radius(), -1, -field.radius()),
                    center.offset(field.radius(), 0, field.radius()))) {
                int x = pos.getX() - field.x();
                int z = pos.getZ() - field.z();
                if (x * x + z * z <= field.radius() * field.radius()
                        && level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
                    setBlock(level, pos, Machines.OIL_RESERVOIR.get().defaultBlockState());
                }
            }
            return true;
        }
        return false;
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
            int top = Math.min(level.getMaxY(), level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
            int bottom = level.getMinY();
            BlockPos closest = null;
            double minimum = Double.MAX_VALUE;
            var scan = new BlockPos.MutableBlockPos();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int y = top; y >= bottom; y--) {
                        scan.set(x + dx, y, z + dz);
                        if (level.getBlockState(scan).is(Machines.OIL_RESERVOIR.get())) {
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
