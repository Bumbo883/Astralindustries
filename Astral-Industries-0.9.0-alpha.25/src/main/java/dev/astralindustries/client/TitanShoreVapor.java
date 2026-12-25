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
    private static final int RANGE = 18;
    private static ClientLevel lastLevel;
    private static BlockPos lastCenter;
    private static List<Rim> rims = List.of();
    private static long lastRefresh; private static List<BlockPos> vents=List.of(); private static List<BlockPos> surface=List.of(); private static long mistEmitted;

    private TitanShoreVapor() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level != lastLevel) {
            lastLevel = level;
            lastCenter = null;
            rims = List.of(); vents=List.of(); surface=List.of(); mistEmitted=0;
        }
        if (level == null || mc.player == null || FlightSite.at(level) != FlightSite.TITAN
                || mc.options.particles().get() == ParticleStatus.MINIMAL
                || Boolean.getBoolean("astral.qa.noTitanVapor")) return;
        long time = level.getGameTime();
        if (time % 6 != 0) return;
        var center = mc.player.blockPosition();
        if (lastCenter == null || !center.closerThan(lastCenter, 4) || time - lastRefresh >= 24) {
            rims = scan(level, center); vents=scanVents(level,center);
            lastCenter = center.immutable();
            lastRefresh = time;
        }
        emitChemical(mc,level); emitLakeMist(mc,level); if (rims.isEmpty()) return;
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
                wisp.setColor(.68f, .64f, .52f);
                wisp.setLifetime(30);
                wisp.scale(2.6f);
                wisp.setParticleSpeed(-rim.edge().getStepX() * .013, .002, -rim.edge().getStepZ() * .013);
                mc.particleEngine.add(wisp);
            }
        }
    }

    private static List<Rim> scan(ClientLevel level, BlockPos center) {
        var found = new ArrayList<Rim>();var open=new ArrayList<BlockPos>();
        for (int dz = -RANGE; dz <= RANGE; dz++) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                if (dx * dx + dz * dz > RANGE * RANGE) continue;
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                // Not every lake needs an effect. All observers get the same active shore patches.
                if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                if (Math.abs(y - center.getY()) > 10) continue;
                var p = new BlockPos(x, y, z);
                if (!level.getFluidState(p).isSource() || !level.getFluidState(p).is(MethaneFluids.STILL.get())) continue;
                if(level.isEmptyBlock(p.above())&&level.canSeeSky(p.above())&&Math.floorMod(x*31+z*17,7)==0)open.add(p);
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    if (eligible(level, p, direction)) found.add(new Rim(p, direction));
                }
            }
        }
        surface=List.copyOf(open); return found;
    }

    private static boolean eligible(ClientLevel level, BlockPos pos, Direction edge) {
        var bank = pos.relative(edge);
        return level.hasChunkAt(pos) && level.hasChunkAt(bank)
                && level.getFluidState(pos).isSource() && level.getFluidState(pos).is(MethaneFluids.STILL.get())
                && level.isEmptyBlock(pos.above()) && level.canSeeSky(pos.above())
                && level.getBlockState(bank).isFaceSturdy(level, bank, Direction.UP)
                && (level.isEmptyBlock(bank.above())||level.isEmptyBlock(bank.above(2)));
    }

    private static void emitLakeMist(Minecraft mc,ClientLevel level){
        if(surface.isEmpty())return;
        var rng=level.getRandom();
        int count=mc.options.particles().get()==ParticleStatus.DECREASED?1:2;
        for(int i=0;i<count;i++){
            var p=surface.get(rng.nextInt(surface.size()));
            if(!level.getFluidState(p).isSource()||!level.getFluidState(p).is(MethaneFluids.STILL.get())||!level.isEmptyBlock(p.above()))continue;
            double x=p.getX()+rng.nextDouble(),z=p.getZ()+rng.nextDouble();
            if(mc.particleEngine.createParticle(ParticleTypes.SNEEZE,x,p.getY()+1.06+ rng.nextDouble()*.16,z,0,0,0) instanceof SingleQuadParticle wisp){
                wisp.setColor(.63f,.57f,.46f);wisp.setLifetime(40);wisp.scale(3.2f);
                wisp.setParticleSpeed(.018,.001,.009);mc.particleEngine.add(wisp);mistEmitted++;
            }
        }
    }    private static void emitChemical(Minecraft mc,ClientLevel level){
        if(vents.isEmpty())return;var rng=level.getRandom();
        for(int i=0;i<Math.min(vents.size()*3,5);i++){
            var p=vents.get(rng.nextInt(vents.size()));
            if(!level.getBlockState(p).is(dev.astralindustries.industrial.TitanChemicalPocket.VENT.get())||!level.isEmptyBlock(p.above()))continue;
            double x=p.getX()+.5+(rng.nextDouble()-.5)*.65,z=p.getZ()+.5+(rng.nextDouble()-.5)*.65;
            if(mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,x,p.getY()+1.12,z,0,.05,0) instanceof SingleQuadParticle wisp){
                wisp.setColor(.99f,.75f,.42f);wisp.setLifetime(70);wisp.scale(.90f);
                wisp.setParticleSpeed((rng.nextDouble()-.5)*.012,.06+rng.nextDouble()*.025,(rng.nextDouble()-.5)*.012);mc.particleEngine.add(wisp);
            }
        }
    }
    private static List<BlockPos> scanVents(ClientLevel level,BlockPos center){
        var found=new ArrayList<BlockPos>();
        for(int dx=-18;dx<=18;dx++)for(int dz=-18;dz<=18;dz++){
            if(dx*dx+dz*dz>324)continue;int x=center.getX()+dx,z=center.getZ()+dz;
            if(!level.hasChunkAt(new BlockPos(x,center.getY(),z)))continue;
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z)-1;
            if(Math.abs(y-center.getY())>16)continue;var p=new BlockPos(x,y,z);
            if(level.getBlockState(p).is(dev.astralindustries.industrial.TitanChemicalPocket.VENT.get())&&level.isEmptyBlock(p.above()))found.add(p);
        }return found;
    }

    private record Rim(BlockPos source, Direction edge) {}
}
