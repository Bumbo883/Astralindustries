package dev.astralindustries.industrial;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class TitanChemicalPocket extends Feature<NoneFeatureConfiguration> {
    static final int WARNING_TICKS = 60;
    static final int EFFECT_TICKS = 12;
    static final int RADIUS = 3;
    private static final int REGION_CHUNKS = 6;
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final DeferredBlock<Block> VENT = BLOCKS.registerSimpleBlock("titan_chemical_vent",
            p -> p.strength(2.5f).sound(SoundType.STONE).lightLevel(state -> 4).noLootTable());
    // Deliberately transient; respawn or reconnect cannot inherit an old exposure timer.
    private static final Map<ServerPlayer, Exposure> EXPOSURES = new WeakHashMap<>();
    static { FEATURES.register("titan_chemical_pocket", () -> new TitanChemicalPocket(NoneFeatureConfiguration.CODEC)); }

    private TitanChemicalPocket(Codec<NoneFeatureConfiguration> codec) { super(codec); }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
        BLOCKS.register(bus);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var world = context.level();
        if (!world.getLevel().dimension().identifier().equals(FlightSite.TITAN.dimension())) return false;
        int cx = context.origin().getX() >> 4, cz = context.origin().getZ() >> 4;
        if (!isCandidate(world.getSeed(), cx, cz)) return false;
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        int y = world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        var pos = new BlockPos(x, y, z);
        if (y <= world.getMinY() || !TitanMethaneLakeFeature.terrain(world.getBlockState(pos))
                || !world.getBlockState(pos.above()).isAir()
                || !world.getBlockState(pos.above(2)).isAir()) return false;
        // One shallow lee side gives a recognizable pocket; require a flat or downhill exit in another direction.
        Direction exit = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var test = pos.relative(direction, RADIUS);
            int nearby = world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, test.getX(), test.getZ()) - 1;
            if (!TitanMethaneLakeFeature.terrain(world.getBlockState(test.atY(nearby)))) return false;

            if(exit==null&&(nearby==y||nearby==y-1)&&walkableExit(world,pos,direction))exit=direction;
        }
        if(exit==null || !world.setBlock(pos, VENT.get().defaultBlockState(), Block.UPDATE_CLIENTS))return false;
        shapePocket(world,pos,exit,world.getSeed());return true;
    }

    /** Validate every walking step, not only the terrain three blocks from the vent. */
    static boolean walkableExit(net.minecraft.world.level.WorldGenLevel world,BlockPos vent,Direction d) {
        int last=vent.getY()+1;
        for(int n=1;n<=6;n++){
            var p=vent.relative(d,n);
            int y=world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,p.getX(),p.getZ());
            if(Math.abs(y-last)>1||!TitanMethaneLakeFeature.terrain(world.getBlockState(p.atY(y-1)))
                    ||!world.getBlockState(p.atY(y)).isAir()||!world.getBlockState(p.atY(y+1)).isAir())return false;
            last=y;
        }
        return true;
    }
    /** A recognizable jagged pocket around the original hazard marker. Never touch the
     * central vent or the chosen escape lane; add only on empty natural terrain. */
    static void shapePocket(net.minecraft.world.level.LevelAccessor world,BlockPos vent,Direction exit,long seed) {
        var back=exit.getOpposite();var side=exit.getClockWise();
        for(int a=-3;a<=2;a++)for(int b=1;b<=3;b++){
            if(b==1&&Math.abs(a)<2)continue;
            if(b==3&&(a>1||a==-3))continue; if(b==2&&a==2)continue; if(b==1&&a>=1)continue;
            var at=vent.relative(back,b).relative(side,a);
            // Locate a natural ground cell within two blocks of the vent height.
            BlockPos ground=null;
            for(int dy=2;dy>=-2;dy--){
                var p=at.above(dy);
                if(TitanMethaneLakeFeature.terrain(world.getBlockState(p))&&world.getBlockState(p.above()).isAir()){ground=p;break;}
            }
            if(ground==null)continue;
            if(!world.getBlockState(ground.above(2)).isAir())continue;
            world.setBlock(ground,TitanDecor.CRUST.get().defaultBlockState(),Block.UPDATE_CLIENTS);
            long hsh=dev.astralindustries.europa.EuropaLandscape.mix(seed^0x56454e5442414e4bL,ground.getX(),ground.getZ()); int height=(b>=2&&a<=0?2:1); if(b==1||a==-3)height=1;
            for(int h=1;h<=height;h++){
                var p=ground.above(h);if(!world.getBlockState(p).isAir())break;
                world.setBlock(p,TitanDecor.SCARP.get().defaultBlockState().setValue(TitanDecor.VentRockBlock.FORM,Math.floorMod(hsh,4)+(h==height?4:0)),Block.UPDATE_CLIENTS);
            }
        }
        // A dark, irregular ground seam leads to the glowing vent, not to a lootable ore.
        for(Direction d:Direction.Plane.HORIZONTAL)if(d!=exit){
            var p=vent.relative(d);
            if(TitanMethaneLakeFeature.terrain(world.getBlockState(p))&&world.getBlockState(p.above()).isAir())
                world.setBlock(p,TitanDecor.CRUST.get().defaultBlockState(),Block.UPDATE_CLIENTS);
        }
    }

    static boolean isCandidate(long seed, int cx, int cz) {
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        if (Math.abs(x) < 80 && Math.abs(z) < 80) return false;
        int rx = Math.floorDiv(cx, REGION_CHUNKS), rz = Math.floorDiv(cz, REGION_CHUNKS);
        var rng = RandomSource.create(seed ^ 0x4348454D56454E54L ^ ((long) rx * 132897987541L) ^ ((long) rz * 341873128712L));
        int ox = rng.nextInt(REGION_CHUNKS), oz = rng.nextInt(REGION_CHUNKS);
        if (Math.floorMod(cx, REGION_CHUNKS) != ox || Math.floorMod(cz, REGION_CHUNKS) != oz) return false;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (TitanMethaneLakeFeature.legacyCandidate(seed,cx+dx,cz+dz)||TitanMethaneLakeFeature.isCandidate(seed, cx + dx, cz + dz)) return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tickExposure(player, (ServerLevel) player.level());
    }

    static void tickExposure(ServerPlayer player, ServerLevel world) {
        if (FlightSite.at(world) != FlightSite.TITAN || player.isCreative() || player.isSpectator() || !player.isAlive()) {
            EXPOSURES.remove(player);
            return;
        }
        long now = world.getGameTime();
        if (Math.floorMod(now + player.getId(), 5) != 0) return;
        var vent = findExposure(world, player.getX(), player.getY(), player.getZ());
        var previous = EXPOSURES.get(player);
        var current = update(previous, vent, now);
        if (current == null) {
            EXPOSURES.remove(player);
            return;
        }
        EXPOSURES.put(player, current);
        if (current != previous) {
            var warning = Component.translatable("message.astral_industries.titan_chemical_warning");
            player.sendOverlayMessage(warning);
            player.sendSystemMessage(warning);
        }
        if (current.active(now)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, EFFECT_TICKS, 0, false, false, true));
        }
    }

    static @Nullable Exposure update(@Nullable Exposure previous, @Nullable BlockPos vent, long now) {
        if (vent == null) return null;
        if (previous == null || !vent.equals(previous.vent())) return new Exposure(vent.immutable(), now);
        return previous;
    }

    static @Nullable BlockPos findExposure(ServerLevel world, double x, double y, double z) {
        var anchor = BlockPos.containing(x, y, z);
        // Use the live block height, not cached skylight, so a newly built roof protects immediately.
        if (!world.hasChunkAt(anchor) || world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                anchor.getX(), anchor.getZ()) > anchor.getY()) return null;
        BlockPos closest = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (var pos : BlockPos.betweenClosed(anchor.offset(-RADIUS, -2, -RADIUS), anchor.offset(RADIUS, -1, RADIUS))) {
            if (!within(pos, x, y, z) || !world.hasChunkAt(pos) || !world.getBlockState(pos).is(VENT.get())) continue;
            double distance = pos.distToCenterSqr(x, y, z);
            if (distance < nearest && world.isEmptyBlock(pos.above())) {
                nearest = distance;
                closest = pos.immutable();
            }
        }
        return closest;
    }

    static boolean within(BlockPos pos, double x, double y, double z) {
        double dx = x - (pos.getX() + .5), dz = z - (pos.getZ() + .5);
        double height = y - (pos.getY() + 1);
        return height >= -.05 && height < 2 && dx * dx + dz * dz <= (RADIUS * RADIUS);
    }

    record Exposure(BlockPos vent, long firstTick) {
        boolean active(long now) { return now - firstTick >= WARNING_TICKS; }
    }
}
