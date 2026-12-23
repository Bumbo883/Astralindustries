package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
final class MachineFluidTanks extends FluidStacksResourceHandler {
    static final int CAPACITY = 8_000;
    static final int INPUT = 0;
    static final int OUTPUT = 1;

    private final MachineEntity machine;

    MachineFluidTanks(MachineEntity machine) {
        super(2, CAPACITY);
        this.machine = machine;
    }

    @SubscribeEvent
    static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, Machines.ENTITY.get(), (machine, side) -> machine.fluidTanks());
    }

    @Override public boolean isValid(int index, FluidResource resource) {
        if (!resource.isComponentsPatchEmpty()) return false;
        var fluid = resource.getFluid();
        return switch (machine.kind()) {
            case OIL_PUMP -> index == OUTPUT && (fluid == OilFluids.STILL.get() || fluid == MethaneFluids.STILL.get());
            case OIL_REFINERY -> index == INPUT
                    ? fluid == OilFluids.STILL.get() || fluid == MethaneFluids.STILL.get()
                        && (machine.getLevel() == null || machine.getLevel().dimension().identifier()
                                .equals(dev.astralindustries.rocket.FlightSite.TITAN.dimension()))
                    : fluid == PropellantFluids.REFINED_OIL.get();
            case ALLOY_SMELTER -> index == INPUT
                    ? fluid == PropellantFluids.REFINED_OIL.get() || fluid == PropellantFluids.ROCKET_FUEL.get()
                        || fluid == MethaneFluids.STILL.get()
                    : fluid == PropellantFluids.ROCKET_FUEL.get() || fluid == PropellantFluids.CRYOGENIC_FUEL.get();
            default -> false;
        };
    }

    @Override public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == INPUT ? super.insert(index, resource, amount, transaction) : 0;
    }

    @Override public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return index == OUTPUT ? super.extract(index, resource, amount, transaction) : 0;
    }

    boolean canProduce(FluidResource resource, int amount) {
        var current = getResource(OUTPUT);
        return (current.isEmpty() || current.equals(resource)) && getAmountAsInt(OUTPUT) <= CAPACITY - amount;
    }

    int produce(FluidResource resource, int amount, TransactionContext transaction) {
        return super.insert(OUTPUT, resource, amount, transaction);
    }

    int consume(FluidResource resource, int amount, TransactionContext transaction) {
        return super.extract(INPUT, resource, amount, transaction);
    }

    @Override protected void onContentsChanged(int index, FluidStack previousContents) {
        machine.setChanged();
    }

    void save(ValueOutput output) {
        output.store("fluid_input", FluidStack.OPTIONAL_CODEC, getResource(INPUT).toStack(getAmountAsInt(INPUT)));
        output.store("fluid_output", FluidStack.OPTIONAL_CODEC, getResource(OUTPUT).toStack(getAmountAsInt(OUTPUT)));
    }

    void load(ValueInput input) {
        loadTank(input, INPUT, "fluid_input");
        loadTank(input, OUTPUT, "fluid_output");
    }

    private void loadTank(ValueInput input, int index, String key) {
        var stack = input.read(key, FluidStack.OPTIONAL_CODEC).orElse(FluidStack.EMPTY);
        var resource = FluidResource.of(stack);
        if (isValid(index, resource)) set(index, resource, Math.min(stack.getAmount(), CAPACITY));
        else set(index, FluidResource.EMPTY, 0);
    }
}
