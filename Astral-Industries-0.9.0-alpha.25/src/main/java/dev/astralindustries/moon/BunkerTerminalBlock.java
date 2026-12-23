package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MachineEntity;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Research-bunker data terminal: bound to this bunker's own energy core and
 * locked doors by their canonical layout offsets (matched under the structure's
 * placed rotation), it needs survey data in hand and at least {@link #POWER_COST}
 * FE stored in the linked core battery to unlock them.
 */
public final class BunkerTerminalBlock extends Block {
    public static final int POWER_COST = 5_000;
    private record Pattern(int[] coreOffset, int[][] lowerDoorOffsets) {
    }

    // Both monumental templates share these locked door pairs, relative to terminal (48,13,45).
    private static final Pattern MONUMENTAL = new Pattern(new int[]{-30, -12, 13}, new int[][]{
            {24, -12, 14}, {13, -12, 5},
            {-10, -8, -19}, {-20, -8, -9}, {10, -8, -19}, {20, -8, -9},
            {0, -4, -19}, {10, -4, -19}, {20, -4, -9}, {-20, -4, -9},
            {0, 0, 3}});
    // Legacy Variant A bunker (terminal grid (12,6)): kept so terminals in already-generated small bunkers still bind.
    private static final Pattern LEGACY = new Pattern(new int[]{-6, 0, 2}, new int[][]{
            {-6, 0, -1}, {0, 0, -1}, {6, 0, -1},
            {-6, 0, 1}, {0, 0, 1}, {6, 0, 1}});
    private static final List<Pattern> PATTERNS = List.of(MONUMENTAL, LEGACY);

    private record ResolvedInstance(BlockPos core, List<BlockPos> doors, BlockPos sealedReward, int rotation) {
    }

    public BunkerTerminalBlock(Properties properties) {
        super(properties);
    }

    @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                                     Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        boolean restoredNow = restorePower(level, pos, player);
        // T6 objective (Moon only): restoring now, or consulting an already-recovered terminal,
        // both count — the latter never pays again; world state (unlocked doors) stays shared.
        if (MoonSurvival.isMoon(level)) grantRecoveredObjective(level, player, pos, restoredNow);
        return InteractionResult.SUCCESS;
    }

    /** Grants T6 when the instance is recovered (restored now or consulted later); Moon gate lives in useItemOn. */
    public static boolean grantRecoveredObjective(Level level, Player player, BlockPos pos, boolean restoredNow) {
        if (!restoredNow && !isRecoveredInstance(level, pos)) return false;
        boolean newly = LunarObjectiveEvents.completeIfNew(player, OrbitalProgress.LunarObjective.BUNKER);
        if (newly) {
            player.sendSystemMessage(Component.translatable(
                    "message.astral_industries.lunar_objective_vault_archive"));
        }
        return true;
    }

    /** True when this terminal's pattern resolves and none of its linked doors remain locked. */
    public static boolean isRecoveredInstance(Level level, BlockPos pos) {
        ResolvedInstance instance = resolveInstance(level, pos);
        if (instance == null || instance.sealedReward() != null) return false;
        for (BlockPos doorPos : instance.doors()) {
            if (level.getBlockState(doorPos).getValue(BunkerDoorBlock.LOCKED)) return false;
        }
        return true;
    }

    /** Returns true when this call unlocked and opened this bunker's locked doors. */
    public boolean restorePower(Level level, BlockPos pos, Player player) {
        ResolvedInstance instance = resolveInstance(level, pos);
        if (instance == null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_terminal_no_link"));
            return false;
        }
        List<BlockPos> lockedDoors = new ArrayList<>();
        for (BlockPos doorPos : instance.doors()) {
            if (level.getBlockState(doorPos).getValue(BunkerDoorBlock.LOCKED)) lockedDoors.add(doorPos);
        }
        if (lockedDoors.isEmpty() && instance.sealedReward() == null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_terminal_already_restored"));
            return false;
        }
        if (!hasSurveyData(player)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_terminal_needs_data"));
            return false;
        }
        MachineEntity core = level.getBlockEntity(instance.core()) instanceof MachineEntity machine
                && machine.kind() == MachineEntity.Kind.BATTERY ? machine : null;
        boolean paid = false;
        if (core != null) {
            try (Transaction tx = Transaction.openRoot()) {
                int extracted = 0;
                while (extracted < POWER_COST) {
                    int moved = core.energy().extract(POWER_COST - extracted, tx);
                    if (moved <= 0) break;
                    extracted += moved;
                }
                if (extracted >= POWER_COST) {
                    tx.commit();
                    paid = true;
                }
            }
        }
        if (!paid) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_terminal_needs_power"));
            return false;
        }
        if (!player.isCreative()) consumeSurveyData(player);
        for (BlockPos doorPos : lockedDoors) {
            BlockState door = level.getBlockState(doorPos);
            if (door.getBlock() instanceof BunkerDoorBlock) {
                level.setBlock(doorPos, door.setValue(BunkerDoorBlock.LOCKED, false)
                        .setValue(BunkerDoorBlock.OPEN, true), 3);
            }
        }
        if (instance.sealedReward() != null) {
            // The new template has no chest or loot before successful payment. Convert the
            // cabinet once and restore the original unlocked door pair for legacy consultations.
            BlockPos gate = offsetRotated(pos, 24, -12, 14, instance.rotation());
            var open = Machines.BUNKER_DOOR.get().defaultBlockState()
                    .setValue(BunkerDoorBlock.LOCKED, false).setValue(BunkerDoorBlock.OPEN, true);
            level.setBlockAndUpdate(gate, open);
            level.setBlockAndUpdate(gate.above(), open);
            BlockPos reward = instance.sealedReward();
            Direction facing = switch (instance.rotation()) {
                case 1 -> Direction.WEST;
                case 2 -> Direction.NORTH;
                case 3 -> Direction.EAST;
                default -> Direction.SOUTH;
            };
            level.setBlockAndUpdate(reward, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
            if (level.getBlockEntity(reward) instanceof ChestBlockEntity chest) {
                chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "chests/t6_bunker")), reward.asLong());
                chest.setChanged();
            }
        }
        player.sendOverlayMessage(Component.translatable("message.astral_industries.bunker_terminal_restored"));
        return true;
    }

    /**
     * Finds this bunker's core/door positions by matching the canonical layout
     * offsets under each of the four structure rotations. Only positions whose
     * chunks are already loaded are considered.
     */
    private static ResolvedInstance resolveInstance(Level level, BlockPos pos) {
        for (Pattern pattern : PATTERNS) {
            for (int rotation = 0; rotation < 4; rotation++) {
                int[] rotatedCore = rotated(pattern.coreOffset()[0], pattern.coreOffset()[2], rotation);
                BlockPos corePos = pos.offset(rotatedCore[0], pattern.coreOffset()[1], rotatedCore[1]);
                if (!level.hasChunkAt(corePos) || !level.getBlockState(corePos).is(Machines.BATTERY.get())) continue;
                List<BlockPos> doors = new ArrayList<>();
                boolean matches = true;
                BlockPos sealedReward = null;
                for (int[] door : pattern.lowerDoorOffsets()) {
                    int[] rotatedDoor = rotated(door[0], door[2], rotation);
                    BlockPos doorPos = pos.offset(rotatedDoor[0], door[1], rotatedDoor[1]);
                    BlockPos above = doorPos.above();
                    if (pattern == MONUMENTAL && door[0] == 24 && door[1] == -12 && door[2] == 14
                            && level.hasChunkAt(doorPos) && level.hasChunkAt(above)
                            && level.getBlockState(doorPos).is(VaultSecurity.GRATE.get())
                            && level.getBlockState(above).is(VaultSecurity.GRATE.get())) {
                        sealedReward = offsetRotated(pos, 24, -12, 13, rotation);
                        // Fail closed on incomplete generation, inaccessible chunks or a removed cabinet.
                        if (!rewardShellIntact(level, pos, rotation)) {
                            matches = false;
                            break;
                        }
                        continue;
                    }
                    if (!level.hasChunkAt(doorPos) || !level.getBlockState(doorPos).is(Machines.BUNKER_DOOR.get())
                            || !level.getBlockState(above).is(Machines.BUNKER_DOOR.get())) {
                        matches = false;
                        break;
                    }
                    doors.add(doorPos);
                    doors.add(above);
                }
                if (matches && pattern == MONUMENTAL && sealedReward == null) {
                    // Old generated templates and already opened v3 templates have regular doors.
                    // Never treat a still-sealed cabinet in a malformed v3 chamber as legacy.
                    BlockPos reward = offsetRotated(pos, 24, -12, 13, rotation);
                    if (level.hasChunkAt(reward) && level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get()))
                        matches = false;
                }
                if (matches) return new ResolvedInstance(corePos, doors, sealedReward, rotation);
            }
        }
        return null;
    }

    /** Canonical 5x5x4 chamber: x70..74, y0..4, z56..59 relative to template origin.
     * Check every exterior cell, including both gate positions, without loading a new chunk. */
    static boolean rewardShellIntact(Level level, BlockPos terminal, int rotation) {
        BlockPos reward = offsetRotated(terminal, 24, -12, 13, rotation);
        if (!level.hasChunkAt(reward) || !level.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())) return false;
        for (int x = 22; x <= 26; x++) for (int y = -13; y <= -9; y++) for (int z = 11; z <= 14; z++) {
            if (x != 22 && x != 26 && y != -13 && y != -9 && z != 11 && z != 14) continue;
            BlockPos p = offsetRotated(terminal, x, y, z, rotation);
            if (!level.hasChunkAt(p)) return false;
            BlockState state = level.getBlockState(p);
            if (x == 24 && z == 14 && (y == -12 || y == -11)) {
                if (!state.is(VaultSecurity.GRATE.get())) return false;
            } else if (!state.is(VaultSecurity.ALLOY.get()) && !state.is(VaultSecurity.PANEL.get())
                    && !state.is(VaultSecurity.GLASS.get())) return false;
        }
        return true;
    }

    private static BlockPos offsetRotated(BlockPos terminal, int dx, int dy, int dz, int rotation) {
        int[] r = rotated(dx, dz, rotation);
        return terminal.offset(r[0], dy, r[1]);
    }

    private static int[] rotated(int dx, int dz, int rotation) {
        return switch (rotation) {
            case 1 -> new int[]{-dz, dx};
            case 2 -> new int[]{-dx, -dz};
            case 3 -> new int[]{dz, -dx};
            default -> new int[]{dx, dz};
        };
    }

    private static boolean hasSurveyData(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(AstralContent.LUNAR_SURVEY_DATA.get())) return true;
        }
        return false;
    }

    private static void consumeSurveyData(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(AstralContent.LUNAR_SURVEY_DATA.get())) {
                stack.shrink(1);
                inventory.setChanged();
                return;
            }
        }
    }
}
