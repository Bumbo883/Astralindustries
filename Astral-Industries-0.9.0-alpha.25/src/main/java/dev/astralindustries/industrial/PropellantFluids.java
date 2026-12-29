package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class PropellantFluids {
    public static final int MILLIBUCKETS_PER_BUCKET = FluidType.BUCKET_VOLUME;
    public static final int MILLIBUCKETS_PER_FUEL_ITEM = MILLIBUCKETS_PER_BUCKET / 4;

    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, AstralIndustries.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, AstralIndustries.MOD_ID);

    private static final IndustrialFluid REFINED = new IndustrialFluid("refined_oil", 830, 950, 300);
    private static final IndustrialFluid CONVENTIONAL = new IndustrialFluid("rocket_fuel", 810, 700, 300);
    private static final IndustrialFluid CRYOGENIC = new IndustrialFluid("cryogenic_fuel", 800, 650, 90);

    public static final DeferredHolder<Fluid, FlowingFluid> REFINED_OIL = REFINED.source;
    public static final DeferredHolder<Fluid, FlowingFluid> ROCKET_FUEL = CONVENTIONAL.source;
    public static final DeferredHolder<Fluid, FlowingFluid> CRYOGENIC_FUEL = CRYOGENIC.source;

    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_REFINED_OIL = REFINED.flowing;
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_ROCKET_FUEL = CONVENTIONAL.flowing;
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_CRYOGENIC_FUEL = CRYOGENIC.flowing;

    private PropellantFluids() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private static final class IndustrialFluid {
        private final DeferredHolder<FluidType, FluidType> type;
        private final DeferredHolder<Fluid, FlowingFluid> source;
        private final DeferredHolder<Fluid, FlowingFluid> flowing;

        private IndustrialFluid(String id, int density, int viscosity, int temperature) {
            type = TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                    .density(density).viscosity(viscosity).temperature(temperature).canConvertToSource(false)));
            source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties()));
            flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties()));
        }

        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flowing)
                    .bucket(() -> {
                        if (this == REFINED) return FluidNetwork.REFINED_BUCKET.get();
                        if (this == CONVENTIONAL) return FluidNetwork.ROCKET_BUCKET.get();
                        return FluidNetwork.CRYOGENIC_BUCKET.get();
                    });
        }
    }
}
