package dev.astralindustries.europa;

import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Brain of the Frozen Laboratory airlock (PE-06.2): two barriers (ceiling hatch + internal barrier)
 *  with a hard interlock — never both open. The chamber supplies O2 only with BOTH barriers closed
 *  and the controlled volume drained; during the drain or with any barrier open the player stays on
 *  suit O2. The O2 decision is live (see {@link dev.astralindustries.moon.MoonSurvival#sheltered}): no
 *  residual mark survives a breach.
 *  Manual resume at 0 FE works from every persisted state (hatch open / barrier open / both closed
 *  mid-drain) because the state is re-derived from the actual blocks. No energy capability is ever
 *  registered for this block entity or its barriers: 0 FE by construction. */
public final class LabAirlockPanelEntity extends BlockEntity {
    private boolean cycling;

    public LabAirlockPanelEntity(BlockPos pos, BlockState state) {
        super(Machines.LAB_AIRLOCK_PANEL_ENTITY.get(), pos, state);
    }

    public boolean isCycling() { return cycling; }

    public boolean breathable() {
        return hatchClosed(level) && internalClosed(level) && !chamberWet();
    }

    /** The antechamber whose 5x3x4 volume holds the player's feet, or null (PE-06.2). Scans the panel
     *  offsets that can contain the player; the caller reads the chamber state on the same tick. */
    public static LabAirlockPanelEntity chamberOf(Player player) {
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        for (int a = -2; a <= 2; a++)
            for (int b = -1; b <= 1; b++)
                for (int c = -4; c <= -1; c++)
                    if (level.getBlockEntity(feet.offset(a, b, c)) instanceof LabAirlockPanelEntity panel
                            && panel.containsChamber(feet))
                        return panel;
        return null;
    }

    private boolean containsChamber(BlockPos pos) {
        BlockPos base = getBlockPos();
        int dx = pos.getX() - base.getX(), dy = pos.getY() - base.getY(), dz = pos.getZ() - base.getZ();
        return dx >= -2 && dx <= 2 && dy >= -1 && dy <= 1 && dz >= 1 && dz <= 4;
    }

    /** Interlock: the external hatch may open only with the internal barrier closed. */
    public boolean canOpenHatch() { return internalClosed(level); }

    /** Interlock: the internal barrier may open only with the external hatch closed. */
    public boolean canOpenInternalDoor() { return hatchClosed(level); }

    public void handleUse(ServerPlayer player) {
        if (!hatchClosed(level)) { send(player, "lab_airlock_hatch_open"); return; }
        if (!internalClosed(level)) { send(player, "lab_airlock_barrier_open"); return; }
        if (chamberWet()) {
            drain();
            send(player, chamberWet() ? "lab_airlock_not_dry" : "lab_airlock_drained");
            return;
        }
        send(player, "lab_airlock_breathable");
    }

    void tick() {
        if (level == null || level.isClientSide()) return;
        if (level.getGameTime() % 5L != 0) return;
        revalidate();
    }

    /** Reload recovery / invariant check: repair both-open, keep the internal barrier locked while the
     *  hatch is open, and finish any pending drain when both barriers are closed (the "both closed
     *  mid-drain" resume state). */
    public void revalidate() {
        if (level == null || level.isClientSide()) return;
        boolean hatchOpen = !hatchClosed(level);
        boolean internalOpen = !internalClosed(level);
        if (hatchOpen && internalOpen) setInternalOpen(false); // interlock invariant beats any stale state
        setInternalLocked(hatchOpen);
        boolean bothClosed = hatchClosed(level) && internalClosed(level);
        if (bothClosed && chamberWet()) drain();
        boolean nowCycling = !bothClosed || chamberWet();
        if (nowCycling != cycling) {
            cycling = nowCycling;
            setChanged();
        }
    }

    private void drain() {
        forEachControlled(p -> {
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(BlockStateProperties.WATERLOGGED) && s.getValue(BlockStateProperties.WATERLOGGED))
                level.setBlock(p, s.setValue(BlockStateProperties.WATERLOGGED, false), 3);
            else if (level.getFluidState(p).is(FluidTags.WATER))
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        });
    }

    // --- controlled volumes (offsets from the panel on the antechamber north wall) ---

    private void forEachChamber(java.util.function.Consumer<BlockPos> action) {
        BlockPos base = getBlockPos();
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = 1; dz <= 4; dz++)
                    action.accept(base.offset(dx, dy, dz));
    }

    private void forEachAperture(java.util.function.Consumer<BlockPos> action) {
        BlockPos base = getBlockPos();
        for (int dz = 2; dz <= 3; dz++) action.accept(base.offset(0, 2, dz));
    }

    private void forEachControlled(java.util.function.Consumer<BlockPos> action) {
        forEachChamber(action);
        forEachAperture(action);
    }

    private boolean chamberWet() {
        boolean[] water = {false};
        forEachControlled(p -> {
            if (!water[0] && level.getFluidState(p).is(FluidTags.WATER)) water[0] = true;
        });
        return water[0];
    }

    // --- barrier cells ---

    private boolean hatchClosed(Level lvl) {
        if (lvl == null) return false;
        for (int dz = 2; dz <= 3; dz++) {
            BlockState s = lvl.getBlockState(getBlockPos().offset(0, 2, dz));
            if (!(s.getBlock() instanceof LabHatchBlock) || s.getValue(LabHatchBlock.OPEN)) return false;
        }
        return true;
    }

    private boolean internalClosed(Level lvl) {
        if (lvl == null) return false;
        for (int dy = -1; dy <= 0; dy++) {
            BlockState s = lvl.getBlockState(getBlockPos().offset(0, dy, 5));
            if (!(s.getBlock() instanceof LabBarrierDoorBlock) || s.getValue(LabBarrierDoorBlock.OPEN)) return false;
        }
        return true;
    }

    private void setInternalOpen(boolean open) {
        for (int dy = -1; dy <= 0; dy++) {
            BlockPos p = getBlockPos().offset(0, dy, 5);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabBarrierDoorBlock) {
                BlockState next = s.setValue(LabBarrierDoorBlock.OPEN, open);
                if (!open) next = next.setValue(LabBarrierDoorBlock.WATERLOGGED, false);
                level.setBlock(p, next, 3);
            }
        }
    }

    private void setInternalLocked(boolean locked) {
        for (int dy = -1; dy <= 0; dy++) {
            BlockPos p = getBlockPos().offset(0, dy, 5);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LabBarrierDoorBlock && s.getValue(LabBarrierDoorBlock.LOCKED) != locked)
                level.setBlock(p, s.setValue(LabBarrierDoorBlock.LOCKED, locked), 3);
        }
    }

    private void send(ServerPlayer player, String key) {
        if (player != null)
            player.sendOverlayMessage(Component.translatable("message.astral_industries." + key));
    }

    /** Locates the lab panel near a barrier cell (interaction checks only). */
    public static LabAirlockPanelEntity findPanel(Level level, BlockPos near) {
        if (level == null || level.isClientSide()) return null;
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-4, -3, -6), near.offset(4, 3, 4)))
            if (level.getBlockEntity(p) instanceof LabAirlockPanelEntity panel) return panel;
        return null;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("cycling", cycling);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        cycling = in.getBooleanOr("cycling", false);
    }
}
