package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LunarAlienAttributes {
    @SubscribeEvent
    public static void register(EntityAttributeCreationEvent event) {
        event.put(Machines.LUNAR_ALIEN.get(), LunarAlienEntity.createAttributes().build());
    }

    private LunarAlienAttributes() {}
}
