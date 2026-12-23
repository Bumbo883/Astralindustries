package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TitanMethaneLakeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REGION_CHUNKS = 4;
    private static final int RADIUS = 3;
    private static final DeferredRegister<Feature<?>> TYPES =
            DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    static { TYPES.register("titan_methane_lake", TitanMethaneLakeFeature::new); }

    private TitanMethaneLakeFeature() { super(NoneFeatureConfiguration.CODEC); }
    public static void register(IEventBus bus) { TYPES.register(bus); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().identifier().equals(FlightSite.TITAN.dimension())) return false;
        int cx = context.origin().getX() >> 4;
        int cz = context.origin().getZ() >> 4;
        if (!isCandidate(level.getSeed(), cx, cz)) return false;
        int x = (cx << 4) + 8;
        int z = (cz << 4) + 8;
        if (Math.abs(x) < 48 && Math.abs(z) < 48) return false;
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        if (y <= level.getMinY()) return false;
        var center = new BlockPos(x, y, z);
        if (!placeBasin(level, center)) return false;
        placeFieldStation(level, center);
        return true;
    }

    static boolean isCandidate(long seed, int cx, int cz) {
        int rx = Math.floorDiv(cx, REGION_CHUNKS);
        int rz = Math.floorDiv(cz, REGION_CHUNKS);
        var random = RandomSource.create(seed ^ 0x544954414EL ^ ((long) rx * 341873128712L) ^ ((long) rz * 132897987541L));
        return Math.floorMod(cx, REGION_CHUNKS) == random.nextInt(REGION_CHUNKS)
                && Math.floorMod(cz, REGION_CHUNKS) == random.nextInt(REGION_CHUNKS);
    }

    static boolean placeBasin(LevelAccessor level, BlockPos center) {
        // Stay within one chunk and validate the entire natural rim before touching terrain.
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            if (!terrain(level.getBlockState(pos)) || !level.getBlockState(pos.above()).isAir()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return false;
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS + 1, 0, -RADIUS + 1),
                center.offset(RADIUS - 1, 0, RADIUS - 1))) {
            int dx = pos.getX() - center.getX();
            int dz = pos.getZ() - center.getZ();
            if (dx * dx + dz * dz > 5) continue;
            if (level.setBlock(pos, MethaneFluids.POOL.get().defaultBlockState(), Block.UPDATE_CLIENTS)) {
                level.scheduleTick(pos, MethaneFluids.STILL.get(), MethaneFluids.STILL.get().getTickDelay(level));
            }
        }
        return true;
    }

    static void placeFieldStation(LevelAccessor level, BlockPos lake) {
        // Leave existing terrain and structures alone when no pad fits inside the lake chunk.
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var pad = lake.relative(direction, 5);
            boolean clear = true;
            for (BlockPos pos : BlockPos.betweenClosed(pad.offset(-1, 0, -1), pad.offset(1, 0, 1))) {
                if (!terrain(level.getBlockState(pos)) || !level.getBlockState(pos.above()).isAir()
                        || !level.getBlockState(pos.above(2)).isAir()
                        || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;
            for (BlockPos pos : BlockPos.betweenClosed(pad.offset(-1, 0, -1), pad.offset(1, 0, 1))) {
                level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            level.setBlock(pad.above(), Machines.OIL_REFINERY.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(pad.above().relative(direction.getClockWise()), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(pad.above().relative(direction.getCounterClockWise()), Blocks.COPPER_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            return;
        }
    }

    static boolean terrain(BlockState state) {
        return state.is(Blocks.BROWN_TERRACOTTA) || state.is(Blocks.ORANGE_TERRACOTTA)
                || state.is(Blocks.RED_TERRACOTTA) || state.is(Blocks.YELLOW_TERRACOTTA)
                || state.is(Blocks.TERRACOTTA);
    }
}
