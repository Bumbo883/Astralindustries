package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MethaneFluids;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class TitanShoreVapor {
    private static final int RANGE = 11;
    private static ClientLevel lastLevel;
    private static BlockPos lastCenter;
    private static List<Rim> rims = List.of();
    private static long lastRefresh;

    private TitanShoreVapor() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level != lastLevel) {
            lastLevel = level;
            lastCenter = null;
            rims = List.of();
        }
        if (level == null || mc.player == null || FlightSite.at(level) != FlightSite.TITAN
                || mc.options.particles().get() == ParticleStatus.MINIMAL
                || Boolean.getBoolean("astral.qa.noTitanVapor")) return;
        long time = level.getGameTime();
        if (time % 6 != 0) return;
        var center = mc.player.blockPosition();
        if (lastCenter == null || !center.closerThan(lastCenter, 4) || time - lastRefresh >= 24) {
            rims = scan(level, center);
            lastCenter = center.immutable();
            lastRefresh = time;
        }
        if (rims.isEmpty()) return;
        int count = mc.options.particles().get() == ParticleStatus.DECREASED ? 2 : 3;
        var rng = level.getRandom();
        for (int i = 0; i < count; i++) {
            var rim = rims.get(rng.nextInt(rims.size()));
            var pos = rim.source();
            if (!eligible(level, pos, rim.edge())) continue;
            double off = 0.22 + rng.nextDouble() * 0.12;
            double x = pos.getX() + .5 + rim.edge().getStepX() * off + (rng.nextDouble() - .5) * .24;
            double z = pos.getZ() + .5 + rim.edge().getStepZ() * off + (rng.nextDouble() - .5) * .24;
            // Vanilla sneeze particles are translucent. Recolor and give them short, nearly horizontal motion.
            if (mc.particleEngine.createParticle(ParticleTypes.SNEEZE, x, pos.getY() + 1.12, z, 0, 0, 0)
                    instanceof SingleQuadParticle wisp) {
                wisp.setColor(.72f, .81f, .80f);
                wisp.setLifetime(22);
                wisp.scale(2.3f);
                wisp.setParticleSpeed(-rim.edge().getStepX() * .013, .002, -rim.edge().getStepZ() * .013);
                mc.particleEngine.add(wisp);
            }
        }
    }

    private static List<Rim> scan(ClientLevel level, BlockPos center) {
        var found = new ArrayList<Rim>();
        for (int dz = -RANGE; dz <= RANGE; dz++) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                if (dx * dx + dz * dz > RANGE * RANGE) continue;
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                // Not every lake needs an effect. All observers get the same active shore patches.
                if (Math.floorMod((x >> 4) + (z >> 4) * 5, 3) == 0
                        || !level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                if (Math.abs(y - center.getY()) > 10) continue;
                var p = new BlockPos(x, y, z);
                if (!level.getFluidState(p).isSource() || !level.getFluidState(p).is(MethaneFluids.STILL.get())) continue;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    if (eligible(level, p, direction)) found.add(new Rim(p, direction));
                }
            }
        }
        return found;
    }

    private static boolean eligible(ClientLevel level, BlockPos pos, Direction edge) {
        var bank = pos.relative(edge);
        return level.hasChunkAt(pos) && level.hasChunkAt(bank)
                && level.getFluidState(pos).isSource() && level.getFluidState(pos).is(MethaneFluids.STILL.get())
                && level.isEmptyBlock(pos.above()) && level.canSeeSky(pos.above())
                && level.getBlockState(bank).isFaceSturdy(level, bank, Direction.UP)
                && level.isEmptyBlock(bank.above());
    }

    private record Rim(BlockPos source, Direction edge) {}
}
