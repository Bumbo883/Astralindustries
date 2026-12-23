package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.MethaneFluids;
import dev.astralindustries.industrial.OilFluids;
import dev.astralindustries.industrial.PropellantFluids;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class OilFluidModel {
    private OilFluidModel() {}

    @SubscribeEvent
    public static void register(RegisterFluidModelsEvent event) {
        Material still = new Material(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "block/petroleum_still"));
        Material flowing = new Material(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "block/petroleum_flow"));
        event.register(new FluidModel.Unbaked(still, flowing, null, null, null), OilFluids.STILL, OilFluids.FLOWING);
        Material liquidStill = new Material(Identifier.withDefaultNamespace("block/water_still"));
        Material liquidFlow = new Material(Identifier.withDefaultNamespace("block/water_flow"));
        event.register(new FluidModel.Unbaked(liquidStill, liquidFlow, null, (FluidTintSource) state -> 0xff2b8091),
                MethaneFluids.STILL, MethaneFluids.FLOWING);
        event.register(new FluidModel.Unbaked(liquidStill, liquidFlow, null, (FluidTintSource) state -> 0xffb8722b),
                PropellantFluids.REFINED_OIL, PropellantFluids.FLOWING_REFINED_OIL);
        event.register(new FluidModel.Unbaked(liquidStill, liquidFlow, null, (FluidTintSource) state -> 0xffe4b55a),
                PropellantFluids.ROCKET_FUEL, PropellantFluids.FLOWING_ROCKET_FUEL);
        event.register(new FluidModel.Unbaked(liquidStill, liquidFlow, null, (FluidTintSource) state -> 0xff5dd9ee),
                PropellantFluids.CRYOGENIC_FUEL, PropellantFluids.FLOWING_CRYOGENIC_FUEL);
    }
}
