package dev.astralindustries.europa;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.levelgen.Heightmap;

/** Deterministic anchors + terrain validation for the Ice Mine and Cryo Station (one chunk each). */
public final class EuropaStructureSites {
    private EuropaStructureSites() {}
    public static final int MACRO = 8;
    public static final int MIN_SITE = 32;

    private static int hash(long seed, int cx, int cz, int salt) {
        long h = seed ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ (salt * 0x9E3779B97F4A7C15L);
        h ^= (h >>> 33); h *= 0xff51afd7ed558ccdL; h ^= (h >>> 33);
        return (int) Math.floorMod(h, 64);
    }

    /** Picks the first valid chunk in the macro-cell; -1 if none. */
    private static int pick(long seed, int cellX, int cellZ, int salt) {
        for (int i = 0; i < 64; i++) {
            int idx = (hash(seed, cellX, cellZ, salt) + i * 37) & 63;
            int cx = cellX * MACRO + idx / MACRO;
            int cz = cellZ * MACRO + idx % MACRO;
            if (EuropaFissureFeature.isAnchorChunk(seed, cx, cz)) continue;
            if (EuropaFissureFeature.nearestSiteDistance(seed, cx, cz) < MIN_SITE) continue;
            int other = pickRaw(seed, cellX, cellZ, salt == 0x4D494E45 ? 0x53544154 : 0x4D494E45);
            if (other >= 0) {
                int ox = cellX * MACRO + other / MACRO, oz = cellZ * MACRO + other % MACRO;
                if (Math.max(Math.abs(cx - ox), Math.abs(cz - oz)) < 3) continue;
            }
            return idx;
        }
        return -1;
    }

    private static int pickRaw(long seed, int cellX, int cellZ, int salt) {
        for (int i = 0; i < 64; i++) {
            int idx = (hash(seed, cellX, cellZ, salt) + i * 37) & 63;
            int cx = cellX * MACRO + idx / MACRO, cz = cellZ * MACRO + idx % MACRO;
            if (EuropaFissureFeature.isAnchorChunk(seed, cx, cz)) continue;
            if (EuropaFissureFeature.nearestSiteDistance(seed, cx, cz) < MIN_SITE) continue;
            return idx;
        }
        return -1;
    }

    public static int mineOffset(long seed, int cellX, int cellZ) { return pick(seed, cellX, cellZ, 0x4D494E45); }
    public static int legacyStationOffset(long seed,int cellX,int cellZ){return pick(seed,cellX,cellZ,0x53544154);}
    public static int stationOffset(long seed,int cellX,int cellZ){
        int[] mx=new int[9],mz=new int[9];int n=0;
        for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
            int off=mineOffset(seed,cellX+a,cellZ+b);
            if(off>=0){mx[n]=(cellX+a)*MACRO+off/MACRO;mz[n]=(cellZ+b)*MACRO+off%MACRO;n++;}
        }
        int old=legacyStationOffset(seed,cellX,cellZ),best=-1,quality=-1;
        for(int i=-1;i<64;i++){
            int idx=i<0?old:(hash(seed,cellX,cellZ,0x53544154)+i*37)&63;
            if(idx<0)continue;int cx=cellX*MACRO+idx/MACRO,cz=cellZ*MACRO+idx%MACRO;
            if(EuropaFissureFeature.isAnchorChunk(seed,cx,cz)||EuropaFissureFeature.nearestSiteDistance(seed,cx,cz)<MIN_SITE)continue;
            int d=64;for(int k=0;k<n;k++)d=Math.min(d,Math.max(Math.abs(cx-mx[k]),Math.abs(cz-mz[k])));
            if(d>=5)return idx;
            if(d>=3&&d>quality){best=idx;quality=d;}
        }
        return best;
    }

    public static boolean isMineChunk(long seed, int chunkX, int chunkZ) {
        int c = chunkX >> 3, d = chunkZ >> 3; int off = mineOffset(seed, c, d);
        return off >= 0 && (chunkX & 7) == off / MACRO && (chunkZ & 7) == off % MACRO;
    }
    public static boolean isStationChunk(long seed, int chunkX, int chunkZ) {
        int c = chunkX >> 3, d = chunkZ >> 3; int off = stationOffset(seed, c, d);
        return off >= 0 && (chunkX & 7) == off / MACRO && (chunkZ & 7) == off % MACRO;
    }

    /** Flat-buildable base (first air y) or -1. Footprint must be flat ice; checks before any write.
     *  Each column's own top block is checked at that column's height: reading every column at the
     *  global max-1 rejected any relief and made natural spawning near-impossible (audit seed 42:
     *  0/81 mine candidates). Snow patches (surface rule) count as buildable ice. */
    public static int flatBase(WorldGenLevel level, BlockPos origin, int width, int depth) {
        Heightmap.Types surface = Heightmap.Types.WORLD_SURFACE_WG;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int x = 0; x < width; x++)
            for (int z = 0; z < depth; z++) {
                int h = level.getHeight(surface, origin.getX() + x, origin.getZ() + z);
                min = Math.min(min, h); max = Math.max(max, h);
            }
        if (max - min > 2) return -1;
        if (max - 14 < level.getMinY() + 8) return -1;
        for (int x = 0; x < width; x++)
            for (int z = 0; z < depth; z++) {
                int h = level.getHeight(surface, origin.getX() + x, origin.getZ() + z);
                if (!isIceSurface(level.getBlockState(new BlockPos(origin.getX() + x, h - 1, origin.getZ() + z)))) return -1;
            }
        return max;
    }

    /** Buildable Europa surface blocks: the three ices plus the surface-rule snow patches. */
    public static boolean isIceSurface(BlockState state) {
        return state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)
                || state.is(Machines.EUROPA_ICE.get()) || state.is(Blocks.SNOW_BLOCK);
    }

    /** Validates the entrance walking profile BEFORE any write, per door lane: walking out of the
     *  structure each step may climb at most 1 block, and walking in at most a 3-block drop (no
     *  fall damage). `heights` holds natural surface heights captured from the heightmap before
     *  any block write, indexed [x][band]: band 0..2 are the three apron rows, band 3 the first
     *  natural row beyond the apron. Rejects profiles like a mid-apron 2-block climb that would
     *  trap the return trip. */
    public static boolean entranceWalkable(int base, int[][] heights, int laneX0, int laneX1) {
        for (int lane = laneX0; lane <= laneX1; lane++) {
            int prev = base + 1;                       // platform feet
            for (int band = 0; band < 3; band++) {
                int feet = Math.max(heights[lane][band], base - band);   // band top block base-1-band
                if (feet - prev > 1 || prev - feet > 3) return false;
                prev = feet;
            }
            int natural = heights[lane][3];
            if (natural - prev > 1 || prev - natural > 3) return false;
        }
        return true;
    }

    /** Wall sign with fixed text (facade letreiro per the approved R8 boards). */
    public static void wallSign(WorldGenLevel level, BlockPos wallPos, Direction facing, String[] lines, DyeColor color) {
        BlockPos p = wallPos.relative(facing);
        level.setBlock(p, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing), 3);
        if (level.getBlockEntity(p) instanceof SignBlockEntity sign) {
            SignText text = new SignText().setColor(color);
            for (int i = 0; i < Math.min(lines.length, SignText.LINES); i++)
                text = text.setMessage(i, Component.literal(lines[i]));
            if (sign.getLevel() == null) {
                // Worldgen block entities have no level yet: setText stores the text, then
                // markUpdated() dereferences the missing level. The chunk save carries the text
                // forward; revisit if the API gains a setter that skips the update notification.
                try {
                    sign.setText(text, true);
                } catch (NullPointerException worldgenBlockEntity) { }
            } else {
                sign.setText(text, true);
                sign.setChanged();
            }
        }
    }

    /** Panel reading: only structures whose marker block entity is present in a loaded anchor chunk. */
    public static Component describe(ServerLevel level, BlockPos from) {
        BlockPos best = null; String name = "";
        int cellX0 = (from.getX() >> 4) >> 3, cellZ0 = (from.getZ() >> 4) >> 3;
        for (int cellX = cellX0 - 2; cellX <= cellX0 + 2; cellX++)
            for (int cellZ = cellZ0 - 2; cellZ <= cellZ0 + 2; cellZ++) {
                for(int sOff : new int[]{stationOffset(level.getSeed(),cellX,cellZ),legacyStationOffset(level.getSeed(),cellX,cellZ)}) {
                if (sOff >= 0) {
                    int cx = cellX * MACRO + sOff / MACRO, cz = cellZ * MACRO + sOff % MACRO;
                    BlockPos c = new BlockPos(cx << 4, 0, cz << 4);
                    if (level.hasChunkAt(c))
                        for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values())
                            if (be instanceof CryoAnalyzerBlock.CryoAnalyzerEntity) {
                                BlockPos d = be.getBlockPos();
                                if (best == null || from.distSqr(d) < from.distSqr(best)) { best = d; name = "Estação Criogênica"; }
                            }
                }
                }
                for (int ox = 0; ox < MACRO; ox++)
                    for (int oz = 0; oz < MACRO; oz++) {
                        int fx = cellX * MACRO + ox, fz = cellZ * MACRO + oz;
                        if (!EuropaFissureFeature.isAnchorChunk(level.getSeed(), fx, fz)) continue;
                        BlockPos c = new BlockPos(fx << 4, 0, fz << 4);
                        if (!level.hasChunkAt(c)) continue;
                        for (BlockEntity be : level.getChunk(fx, fz).getBlockEntities().values())
                            if (be instanceof AirlockPanelEntity) {
                                BlockPos d = be.getBlockPos();
                                if (best == null || from.distSqr(d) < from.distSqr(best)) { best = d; name = "Observatório Submerso"; }
                            }
                        // PE-06.2: the Frozen Laboratory attached to this fissure (panel reading only)
                        var labSite = EuropaLabFeature.siteForFissure(level.getSeed(), fx, fz);
                        if (labSite != null) {
                            for (long packed : EuropaLabFeature.chunkUnion(labSite)) {
                                int lcx = (int) (packed >> 32), lcz = (int) packed;
                                if (!level.hasChunkAt(new BlockPos(lcx << 4, 0, lcz << 4))) continue;
                                for (BlockEntity be : level.getChunk(lcx, lcz).getBlockEntities().values())
                                    if (be instanceof LabConsoleBlock.LabConsoleEntity) {
                                        BlockPos d = be.getBlockPos();
                                        if (best == null || from.distSqr(d) < from.distSqr(best)) { best = d; name = "Laboratório Congelado"; }
                                    }
                            }
                        }
                    }
            }
        if (best == null) return Component.translatable("message.astral_industries.mine_panel_no_reading");
        int dx = best.getX() - from.getX(), dz = best.getZ() - from.getZ();
        String dir = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? "leste" : "oeste") : (dz >= 0 ? "sul" : "norte");
        return Component.translatable("message.astral_industries.mine_panel_reading", name, dir,
                (int) Math.round(Math.sqrt(from.distSqr(best))));
    }
}
