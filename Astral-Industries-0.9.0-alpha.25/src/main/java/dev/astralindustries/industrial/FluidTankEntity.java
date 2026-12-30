package dev.astralindustries.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

public final class FluidTankEntity extends BlockEntity {
    public static final int CAPACITY = 16 * PropellantFluids.MILLIBUCKETS_PER_BUCKET;
    private static final String CONTENTS_KEY = "contents";

    public static final int REINFORCED_CAPACITY = 2 * CAPACITY;
    private final int capacity;
    private final FluidStacksResourceHandler contents;
    private boolean visualDirty = true;

    public FluidTankEntity(BlockPos pos, BlockState state) {
        super(FluidNetwork.TANK_ENTITY.get(), pos, state);
        capacity = state.is(FluidNetwork.REINFORCED_TANK.get()) ? REINFORCED_CAPACITY : CAPACITY;
        contents = new FluidStacksResourceHandler(1, capacity) {
            @Override protected void onContentsChanged(int index, FluidStack previousContents) {
                markVisualDirty();
                setChanged();
            }
        };
    }

    public int capacity() { return capacity; }

    private void markVisualDirty() {
        visualDirty = true;
        // Defer the blockstate update rather than mutating the world in a transfer
        // callback or while chunk/block-entity data is being loaded.
        if (level instanceof net.minecraft.server.level.ServerLevel server && !isRemoved()
                && getBlockState().getBlock() instanceof FluidTankBlock tank
                && server.hasChunkAt(getBlockPos()) && server.getBlockState(getBlockPos()).is(tank)) {
            server.scheduleTick(getBlockPos(), tank, 1);
        }
    }

    @Override public void onLoad() {
        super.onLoad();
        markVisualDirty();
    }
    // Read committed contents only; the gauge cannot change storage or transfer.
    void refreshVisual(){
        if(level==null||level.isClientSide()||!getBlockState().hasProperty(FluidTankBlock.LEVEL))return;
        if (!visualDirty) return;
        visualDirty = false;
        int amount=contents.getAmountAsInt(0);
        var state=getBlockState();
        var next=state.setValue(FluidTankBlock.LEVEL,BatteryBlock.gauge(amount,capacity))
                      .setValue(FluidTankBlock.FLUID,amount<=0?0:ConduitVisual.fluidType(contents.getResource(0)));
        if(next!=state)level.setBlock(getBlockPos(),next,net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    public FluidStacksResourceHandler contents() {
        return contents;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        restore(input.read(CONTENTS_KEY, FluidStack.OPTIONAL_CODEC).orElse(FluidStack.EMPTY));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        FluidStack fluid = storedFluid();
        if (!fluid.isEmpty()) output.store(CONTENTS_KEY, FluidStack.OPTIONAL_CODEC, fluid);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter input) {
        super.applyImplicitComponents(input);
        FluidStackTemplate fluid = input.get(FluidNetwork.TANK_CONTENTS.get());
        if (fluid != null) restore(fluid.create());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        FluidStack fluid = storedFluid();
        if (!fluid.isEmpty()) builder.set(FluidNetwork.TANK_CONTENTS.get(), FluidStackTemplate.fromNonEmptyStack(fluid));
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(CONTENTS_KEY);
    }

    private FluidStack storedFluid() {
        return contents.getResource(0).toStack(contents.getAmountAsInt(0));
    }

    private void restore(FluidStack fluid) {
        contents.set(0, FluidResource.of(fluid), Math.min(fluid.getAmount(), capacity));
        markVisualDirty();
    }
}

