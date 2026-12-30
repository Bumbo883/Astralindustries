package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import static dev.astralindustries.industrial.PropellantFluids.MILLIBUCKETS_PER_BUCKET;
import static dev.astralindustries.industrial.PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;

/** Shared definitions for the five existing fixed fluid processes. JEI reads the same quantities as production. */
public enum FluidProcesses {
    OIL_REFINING("fluid_oil_refining", true, false, () -> OilFluids.STILL.get(), MILLIBUCKETS_PER_BUCKET,
            () -> PropellantFluids.REFINED_OIL.get(), MILLIBUCKETS_PER_BUCKET, null, List.of()),
    TITAN_POLYMER("fluid_titan_polymer", true, true, () -> MethaneFluids.STILL.get(), 4 * MILLIBUCKETS_PER_BUCKET,
            null, 0, () -> AstralContent.TITAN_POLYMER.get(), List.of()),
    ROCKET_FUEL("fluid_rocket_fuel", false, false, () -> PropellantFluids.REFINED_OIL.get(), MILLIBUCKETS_PER_BUCKET,
            () -> PropellantFluids.ROCKET_FUEL.get(), MILLIBUCKETS_PER_BUCKET, null, List.of(() -> Items.COPPER_INGOT)),
    METHANE_FUEL("fluid_methane_fuel", false, false, () -> MethaneFluids.STILL.get(), 2 * MILLIBUCKETS_PER_BUCKET,
            () -> PropellantFluids.ROCKET_FUEL.get(), MILLIBUCKETS_PER_BUCKET, null, List.of(() -> Items.COPPER_INGOT)),
    CRYOGENIC_FUEL("fluid_cryogenic_fuel", false, false, () -> PropellantFluids.ROCKET_FUEL.get(), MILLIBUCKETS_PER_FUEL_ITEM,
            () -> PropellantFluids.CRYOGENIC_FUEL.get(), 16 * MILLIBUCKETS_PER_FUEL_ITEM, null,
            List.of(() -> Machines.EUROPA_ICE.get(), () -> Items.COPPER_INGOT));

    private final Identifier id;
    private final boolean refinery;
    private final boolean titanOnly;
    private final Supplier<? extends Fluid> input, fluidOutput;
    private final int inputAmount, outputAmount;
    private final Supplier<? extends ItemLike> itemOutput;
    private final List<Supplier<? extends ItemLike>> additives;

    FluidProcesses(String path, boolean refinery, boolean titanOnly, Supplier<? extends Fluid> input,
            int inputAmount, Supplier<? extends Fluid> fluidOutput, int outputAmount,
            Supplier<? extends ItemLike> itemOutput, List<Supplier<? extends ItemLike>> additives) {
        this.id = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
        this.refinery = refinery;
        this.titanOnly = titanOnly;
        this.input = input;
        this.inputAmount = inputAmount;
        this.fluidOutput = fluidOutput;
        this.outputAmount = outputAmount;
        this.itemOutput = itemOutput;
        this.additives = additives;
    }

    public Identifier id() { return id; }
    public boolean refinery() { return refinery; }
    public boolean titanOnly() { return titanOnly; }
    public Fluid input() { return input.get(); }
    public int inputAmount() { return inputAmount; }
    public Fluid fluidOutput() { return fluidOutput == null ? null : fluidOutput.get(); }
    public int outputAmount() { return outputAmount; }
    public ItemLike itemOutput() { return itemOutput == null ? null : itemOutput.get(); }
    public List<Supplier<? extends ItemLike>> additives() { return additives; }
}
