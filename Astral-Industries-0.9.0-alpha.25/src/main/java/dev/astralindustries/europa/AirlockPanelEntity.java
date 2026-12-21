package dev.astralindustries.europa;

import net.minecraft.core.BlockPos;
import dev.astralindustries.registry.Machines;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Brain of the Europa airlock: R1-R5 interlock, mod-driven fill/drain limited to V-chamber (3x3) and V-shaft (1x2),
 *  door lock enforcement and reload recovery. No energy involved. */
public final class AirlockPanelEntity extends BlockEntity {
    private int phase = 0; // 0 = dry/idle, 1 = flooded cycle

    public AirlockPanelEntity(BlockPos pos, BlockState state) {
        super(Machines.AIRLOCK_PANEL_ENTITY.get(), pos, state);
    }

    public boolean isFlooded() {
        return phase == 1;
    }

    /** R1: the walkway/dry doors open only with the hatch closed and the chamber EFFECTIVELY dry
     *  (actual water check — the persisted phase never substitutes it). */
    public boolean canOpenDoor() {
        return hatchClosed(level) && !chamberWet();
    }

    /** R2: the hatch opens only inside a filled cycle with both doors closed. */
    public boolean canOpenHatch() {
        return phase == 1 && doorsClosed(level);
    }

    public void handleUse(ServerPlayer player) {
        if (phase == 0) tryFill(player);
        else tryDrain(player);
    }

    private void tryFill(ServerPlayer player) {
        if (!doorsClosed(level)) {
            send(player, "airlock_doors_open");
            return;
        }
        if (!hatchClosed(level)) {
            send(player, "airlock_hatch_open");
            return;
        }
        if (!volumesClear() || chamberWet()) {
            send(player, "airlock_blocked");
            return;
        }
        forEachVolume(p -> setWater(p));
        phase = 1;
        setDoorsLocked(true);
        setChanged();
        send(player, "airlock_filled");
    }

    private void tryDrain(ServerPlayer player) {
        if (!hatchClosed(level)) {
            send(player, "airlock_hatch_open");
            return;
        }
        forEachControlled(p -> {
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(BlockStateProperties.WATERLOGGED) && s.getValue(BlockStateProperties.WATERLOGGED))
                level.setBlock(p, s.setValue(BlockStateProperties.WATERLOGGED, false), 3); // keep the block
            else if (level.getFluidState(p).is(FluidTags.WATER)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        });
        if (chamberWet()) {
            send(player, "airlock_not_dry");
            return;
        }
        phase = 0;
        setDoorsLocked(false);
        setChanged();
        send(player, "airlock_drained");
    }

    /** R5: reload recovery — the phase is decided by the CHAMBER water (plus the shaft only while the
     *  hatch is open). Water that stays under a closed hatch is the pool side and must not reflood the
     *  chamber nor lock the dry doors. Missing water is refilled and locks are re-enforced. */
    public void revalidate() {
        if (level == null || level.isClientSide()) return;
        ensureHatchPresent();
        boolean hatchOpen = !hatchClosed(level);
        if (chamberWet() || (hatchOpen && shaftWet())) {
            phase = 1;
            forEachVolume(p -> {
                if (level.getBlockState(p).isAir()) setWater(p);
            });
            setDoorsLocked(true);
        } else {
            phase = 0;
            setDoorsLocked(false);
        }
    }

    void tick() {
        if (level == null || level.isClientSide()) return;
        if (level.getGameTime() % 20L != 0) return;
        revalidate();
    }

    // --- controlled volumes (relative to the panel block) ---

    /** R5 repair for saves written before the waterlogging fix: the two aperture cells must hold hatch
     *  blocks; if water replaced them, restore a closed hatch (waterlogged when the cell is wet). */
    private void ensureHatchPresent() {
        BlockPos base = getBlockPos();
        for (int dz = 2; dz <= 3; dz++) {
            BlockPos p = base.offset(-1, -1, dz);
            BlockState current = level.getBlockState(p);
            if (current.getBlock() instanceof AirlockHatchBlock) continue;
            boolean wet = level.getFluidState(p).is(FluidTags.WATER);
            level.setBlock(p, Machines.AIRLOCK_HATCH.get().defaultBlockState()
                    .setValue(AirlockHatchBlock.OPEN, false)
                    .setValue(AirlockHatchBlock.WATERLOGGED, wet), 3);
        }
    }

    private void forEachVolume(java.util.function.Consumer<BlockPos> action) {
        forEachChamber(action);
        forEachShaft(action);
    }

    /** V-chamber: 3x3 above the hatch. */
    private void forEachChamber(java.util.function.Consumer<BlockPos> action) {
        BlockPos base = getBlockPos();
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 0; dy <= 2; dy++)
                for (int dz = 1; dz <= 3; dz++)
                    action.accept(base.offset(dx, dy, dz));
    }

    /** V-shaft: 1x2 column below the hatch (pool side when the hatch is closed). */
    private void forEachShaft(java.util.function.Consumer<BlockPos> action) {
        BlockPos base = getBlockPos();
        for (int dz = 2; dz <= 3; dz++)
            for (int dy = -3; dy <= -2; dy++)
                action.accept(base.offset(-1, dy, dz));
    }

    /** The 1x2 hatch aperture cells. */
    private void forEachAperture(java.util.function.Consumer<BlockPos> action) {
        BlockPos base = getBlockPos();
        for (int dz = 2; dz <= 3; dz++) action.accept(base.offset(-1, -1, dz));
    }

    /** Fill check: the chamber and its aperture must be clear; pool water under a closed hatch is fine. */
    public boolean volumesClear() {
        boolean[] clear = {true};
        forEachChamber(p -> {
            if (clear[0] && !level.getBlockState(p).isAir()) clear[0] = false;
        });
        forEachAperture(p -> {
            BlockState s = level.getBlockState(p);
            if (clear[0] && !s.isAir() && !(s.getBlock() instanceof AirlockHatchBlock
                    && !s.getValue(AirlockHatchBlock.OPEN) && !s.getValue(AirlockHatchBlock.WATERLOGGED)))
                clear[0] = false;
        });
        return clear[0];
    }

    private void forEachControlled(java.util.function.Consumer<BlockPos> action) {
        forEachVolume(action);
        forEachAperture(action);
    }

    private boolean anyWater() {
        boolean[] water = {false};
        forEachControlled(p -> {
            if (!water[0] && level.getFluidState(p).is(FluidTags.WATER)) water[0] = true;
        });
        return water[0];
    }

    private boolean shaftWet() {
        boolean[] water = {false};
        forEachShaft(p -> {
            if (!water[0] && level.getFluidState(p).is(FluidTags.WATER)) water[0] = true;
        });
        return water[0];
    }

    /** Water inside the chamber or the aperture (the shaft is the pool side while the hatch is closed). */
    private boolean chamberWet() {
        boolean[] water = {false};
        forEachChamber(p -> {
            if (!water[0] && level.getFluidState(p).is(FluidTags.WATER)) water[0] = true;
        });
        forEachAperture(p -> {
            if (!water[0] && level.getFluidState(p).is(FluidTags.WATER)) water[0] = true;
        });
        return water[0];
    }

    private void setWater(BlockPos pos) {
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
    }

    // --- door / hatch cells ---

    private boolean doorsClosed(Level lvl) {
        if (lvl == null) return false;
        for (int dx : new int[]{-2, 2})
            for (int dy = 0; dy <= 1; dy++) {
                BlockState s = lvl.getBlockState(getBlockPos().offset(dx, dy, 2));
                if (!(s.getBlock() instanceof AirlockDoorBlock) || s.getValue(AirlockDoorBlock.OPEN)) return false;
            }
        return true;
    }

    private boolean hatchClosed(Level lvl) {
        if (lvl == null) return false;
        for (int dz = 2; dz <= 3; dz++) {
            BlockState s = lvl.getBlockState(getBlockPos().offset(-1, -1, dz));
            if (!(s.getBlock() instanceof AirlockHatchBlock) || s.getValue(AirlockHatchBlock.OPEN)) return false;
        }
        return true;
    }

    private void setDoorsLocked(boolean locked) {
        for (int dx : new int[]{-2, 2})
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos p = getBlockPos().offset(dx, dy, 2);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof AirlockDoorBlock && s.getValue(AirlockDoorBlock.LOCKED) != locked)
                    level.setBlock(p, s.setValue(AirlockDoorBlock.LOCKED, locked), 3);
            }
    }

    private void send(ServerPlayer player, String key) {
        if (player != null)
            player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("phase", phase);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        phase = Math.clamp(in.getIntOr("phase", 0), 0, 1);
    }
}
