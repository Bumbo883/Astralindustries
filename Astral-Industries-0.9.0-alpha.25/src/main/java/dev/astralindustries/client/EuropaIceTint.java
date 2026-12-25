package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.europa.EuropaIceBlock;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.Set;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class EuropaIceTint {
    private EuropaIceTint() {}
    @SubscribeEvent public static void register(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override public int color(BlockState state) {
                return state.getValue(EuropaIceBlock.STAINED) ? 0xff91b8da : 0xffffffff;
            }
            @Override public Set<Property<?>> relevantProperties() { return Set.of(EuropaIceBlock.STAINED); }
        }), Machines.EUROPA_ICE.get());
    }
}

