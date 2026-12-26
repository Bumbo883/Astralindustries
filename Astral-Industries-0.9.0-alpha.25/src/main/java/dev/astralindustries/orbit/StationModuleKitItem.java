package dev.astralindustries.orbit;

import dev.astralindustries.rocket.FlightSite;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

public final class StationModuleKitItem extends Item {
    private final StationModule module;

    public StationModuleKitItem(Properties properties, StationModule module) {
        super(properties);
        this.module = module;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        var site = FlightSite.at(context.getLevel());
        if (player == null || player.isSpectator() || site == null || (site.surface() == null && site != FlightSite.STATION)) return InteractionResult.PASS;
        if (!context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.IRON_BLOCK)) {
            if (!context.getLevel().isClientSide()) player.sendOverlayMessage(Component.translatable(
                    "message.astral_industries.station_module_mount_" + module.id()));
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var result = site == FlightSite.STATION
                ? EarthStationRegistry.get(level).installModule(level, player.getUUID(), module, context.getClickedPos(), player.getDirection())
                : PlanetaryStations.get(level).installModule(level, player.getUUID(), module,
                context.getClickedPos(), player.getDirection());
        player.sendOverlayMessage(Component.translatable("message.astral_industries.station_module_" + result.name().toLowerCase(Locale.ROOT)));
        if (result != PlanetaryStations.ModuleResult.SUCCESS) return InteractionResult.FAIL;
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS_SERVER;
    }
}
