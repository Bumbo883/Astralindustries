package dev.astralindustries.orbit;

import dev.astralindustries.industrial.IndustrialConfig;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

public final class MiningDroneEntity extends BlockEntity {
    private final DroneInventory inventory = new DroneInventory();
    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(energyCapacity(), 1_000, 0) {
        @Override protected void onEnergyChanged(int previous) { MiningDroneEntity.this.setChanged(); }
    };
    private BlockPos target;
    private int progress;
    private int scanCountdown;
    private int miningTier = 1;
    private UUID owner;

    public MiningDroneEntity(BlockPos pos, BlockState state) {
        super(Machines.DRONE_ENTITY.get(), pos, state);
    }

    /** Configured energy buffer (TA-04); applied when the handler is created. */
    public static int energyCapacity() { return IndustrialConfig.MINING_DRONE_CAPACITY.get(); }
    /** Configured FE consumed per extraction tick (TA-04). */
    public static int fePerTick() { return IndustrialConfig.MINING_DRONE_FE_PER_TICK.get(); }
    /** Configured ticks per extracted block (TA-04). */
    public static int miningTicks() { return IndustrialConfig.MINING_DRONE_WORK_TICKS.get(); }

    public WorldlyContainer inventory() { return inventory; }
    public EnergyHandler energy() { return energy; }
    public int storedEnergy() { return energy.getAmountAsInt(); }
    public int progress() { return progress; }
    public int miningTier() { return miningTier; }
    public UUID owner() { return owner; }

    /** First player to place/use a legacy drone becomes its owner (TA-06 territorial protection). */
    public boolean setOwnerIfAbsent(UUID id) {
        if (owner != null || id == null) return false;
        owner = id;
        setChanged();
        return true;
    }

    /** Only the owner may open or modify this drone; unowned legacy drones adopt the caller. */
    public boolean canInteract(Player player) {
        return owner == null || owner.equals(player.getUUID());
    }

    /** Installs a mining module; modules can be replaced by a higher tier but never downgraded. */
    public boolean installModule(int tier) {
        if (tier <= miningTier || tier > 3) return false;
        miningTier = tier;
        setChanged();
        return true;
    }

    private boolean moduleAllows(ServerLevel world, BlockState state) {
        return miningTier >= PlanetaryMiningRules.requiredModuleTier(world.dimension().identifier());
    }

    /** TA-06: energy, module and output are verified before any ore search runs. */
    private boolean readyToWork(ServerLevel world) {
        if (storedEnergy() < fePerTick()) return false;
        if (miningTier < PlanetaryMiningRules.requiredModuleTier(world.dimension().identifier())) return false;
        return canStore(dropFor(Machines.LUNAR_IRON_ORE.get().defaultBlockState()))
                || canStore(dropFor(Machines.LUNAR_CRYSTAL_ORE.get().defaultBlockState()))
                || canStore(dropFor(Machines.LUNAR_ICE_ORE.get().defaultBlockState()))
                || canStore(dropFor(Machines.LUNAR_ILMENITE_ORE.get().defaultBlockState()));
    }

    public void tick() {
        if (!(getLevel() instanceof ServerLevel world)) return;
        boolean active = false;
        if (MoonSurvival.isMoon(world) && readyToWork(world)) {
            if (!validTarget(world, target)) {
                if (target != null) { target = null; progress = 0; setChanged(); }
                if (scanCountdown-- <= 0) {
                    target = findOre(world);
                    scanCountdown = 20;
                }
            }
            if (validTarget(world, target) && storedEnergy() >= fePerTick()) {
                energy.set(storedEnergy() - fePerTick());
                progress++;
                active = true;
                if (progress >= miningTicks()) mineTarget(world);
                setChanged();
            }
        }
        BlockState state = getBlockState();
        if (state.getValue(MiningDroneBlock.ACTIVE) != active) {
            world.setBlock(getBlockPos(), state.setValue(MiningDroneBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    /** Never inspect or force-load a target outside already loaded chunks. */
    private boolean validTarget(ServerLevel world, BlockPos pos) {
        if (pos == null || chebyshev(pos, getBlockPos()) > 3 || !world.hasChunkAt(pos)) return false;
        BlockState state = world.getBlockState(pos);
        return isOre(state) && moduleAllows(world, state) && canStore(dropFor(state));
    }

    private BlockPos findOre(ServerLevel world) {
        BlockPos origin = getBlockPos();
        // TA-06 territorial split: another drone keeps the ore closer to it than to this one.
        List<BlockPos> others = new ArrayList<>();
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            BlockPos pos = origin.offset(x, y, z);
            if (pos.equals(origin)) continue;
            if (!world.hasChunkAt(pos)) continue;
            if (world.getBlockState(pos).is(Machines.MINING_DRONE.get())) others.add(pos.immutable());
        }
        for (int radius = 0; radius <= 3; radius++) {
            for (int x = -radius; x <= radius; x++) for (int y = -radius; y <= radius; y++)
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.max(Math.abs(x), Math.abs(y)), Math.abs(z)) != radius) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    if (!world.hasChunkAt(pos)) continue;
                    if (closerToOther(pos, origin, others)) continue;
                    if (validTarget(world, pos)) return pos.immutable();
                }
        }
        return null;
    }

    private static boolean closerToOther(BlockPos pos, BlockPos origin, List<BlockPos> others) {
        int mine = chebyshev(pos, origin);
        for (BlockPos other : others) if (chebyshev(pos, other) < mine) return true;
        return false;
    }

    private static int chebyshev(BlockPos a, BlockPos b) {
        return Math.max(Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())),
                Math.abs(a.getZ() - b.getZ()));
    }

    private boolean isOre(BlockState state) {
        return state.is(Machines.LUNAR_IRON_ORE.get()) || state.is(Machines.LUNAR_CRYSTAL_ORE.get())
                || state.is(Machines.LUNAR_ICE_ORE.get()) || state.is(Machines.LUNAR_ILMENITE_ORE.get());
    }

    private ItemStack dropFor(BlockState state) {
        if (state.is(Machines.LUNAR_IRON_ORE.get())) return new ItemStack(Items.RAW_IRON);
        if (state.is(Machines.LUNAR_CRYSTAL_ORE.get())) return new ItemStack(AstralContent.LUNAR_CRYSTAL.get());
        if (state.is(Machines.LUNAR_ICE_ORE.get())) return new ItemStack(AstralContent.LUNAR_ICE.get());
        if (state.is(Machines.LUNAR_ILMENITE_ORE.get())) return new ItemStack(AstralContent.RAW_ILMENITE.get());
        return ItemStack.EMPTY;
    }

    private boolean canStore(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current.isEmpty() || (ItemStack.isSameItemSameComponents(current, stack)
                    && current.getCount() < current.getMaxStackSize())) return true;
        }
        return false;
    }

    private void mineTarget(ServerLevel world) {
        if (!validTarget(world, target)) { target = null; progress = 0; scanCountdown = 0; return; }
        ItemStack result = dropFor(world.getBlockState(target));
        // The server must remove the actual ore before creating its output. Competing drones cannot duplicate it.
        if (!world.setBlock(target, Machines.MOONSTONE.get().defaultBlockState(), Block.UPDATE_ALL)) {
            target = null; progress = 0; scanCountdown = 0; return;
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current.isEmpty()) { inventory.setItem(slot, result); break; }
            if (ItemStack.isSameItemSameComponents(current, result) && current.getCount() < current.getMaxStackSize()) {
                current.grow(result.getCount()); inventory.setChanged(); break;
            }
        }
        target = null;
        progress = 0;
        scanCountdown = 0;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("energy", storedEnergy());
        out.putInt("progress", progress);
        out.putInt("mining_tier", miningTier);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            out.store("slot_" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        out.putBoolean("has_target", target != null);
        if (target != null) {
            out.putInt("target_x", target.getX()); out.putInt("target_y", target.getY()); out.putInt("target_z", target.getZ());
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.set(Math.clamp(in.getIntOr("energy", 0), 0, energyCapacity()));
        progress = Math.clamp(in.getIntOr("progress", 0), 0, miningTicks() - 1);
        miningTier = Math.clamp(in.getIntOr("mining_tier", 1), 1, 3);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            inventory.setItem(slot, in.read("slot_" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        target = in.getBooleanOr("has_target", false)
                ? new BlockPos(in.getIntOr("target_x", 0), in.getIntOr("target_y", 0), in.getIntOr("target_z", 0)) : null;
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (getLevel() instanceof ServerLevel world) {
            int installedTier = miningTier;
            miningTier = 1; // clear before popping to make removal replay-safe
            if (installedTier == 2) Block.popResource(world, pos, new ItemStack(AstralContent.MINING_DRONE_TIER_2.get()));
            else if (installedTier == 3) Block.popResource(world, pos, new ItemStack(AstralContent.MINING_DRONE_TIER_3.get()));
            for (int slot = 0; slot < inventory.getContainerSize(); slot++)
                Block.popResource(world, pos, inventory.removeItemNoUpdate(slot));
        }
        super.preRemoveSideEffects(pos, state);
    }

    private final class DroneInventory extends SimpleContainer implements WorldlyContainer {
        DroneInventory() { super(9); }
        @Override public void setChanged() { MiningDroneEntity.this.setChanged(); }
        @Override public boolean stillValid(Player player) {
            return net.minecraft.world.Container.stillValidBlockEntity(MiningDroneEntity.this, player);
        }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
        @Override public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? new int[]{0,1,2,3,4,5,6,7,8} : new int[0];
        }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.DOWN;
        }
    }
}
