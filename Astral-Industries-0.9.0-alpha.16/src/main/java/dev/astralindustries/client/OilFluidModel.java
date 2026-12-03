package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.OilFluids;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class OilFluidModel {
    private OilFluidModel() {}

    @SubscribeEvent
    public static void register(RegisterFluidModelsEvent event) {
        Material still = new Material(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "block/petroleum_still"));
        Material flowing = new Material(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "block/petroleum_flow"));
        event.register(new FluidModel.Unbaked(still, flowing, null, null, null), OilFluids.STILL, OilFluids.FLOWING);
    }
}
