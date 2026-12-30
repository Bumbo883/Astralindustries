package dev.astralindustries.orbit;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.RocketItem;
import dev.astralindustries.rocket.RocketLaunchPadBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class CryogenicRefuelerBlock extends Block {
    static final int UNITS_PER_CANISTER = 8;
    private static final String MESSAGE = "message.astral_industries.cryogenic.";

    public CryogenicRefuelerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var site = FlightSite.at(level);
        if (site == null || !site.isStation() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer pilot) StationRefuelerMenu.open(pilot, pos, getName(), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack rocket, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        var profile = RocketItem.profile(rocket);
        if (hand != InteractionHand.MAIN_HAND || profile == null || !profile.canBoard()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        FlightSite origin = FlightSite.at(level);
        if (origin == null || !origin.isStation()) {
            player.sendSystemMessage(Component.translatable(MESSAGE + "station_only"));
            return InteractionResult.FAIL;
        }
        int capacity = RocketItem.cryogenicCapacity(rocket);
        if (capacity == 0) {
            player.sendSystemMessage(Component.translatable(MESSAGE + "tier_required"));
            return InteractionResult.FAIL;
        }

        ItemStack canister = player.getOffhandItem();
        int current = RocketItem.cryogenicFuel(rocket);
        if (current < capacity && canister.is(AstralContent.CRYOGENIC_FUEL.get())) {
            RocketItem.setCryogenicFuel(rocket, current + UNITS_PER_CANISTER);
            canister.consume(1, player);
            player.getInventory().setChanged();
            if (level instanceof ServerLevel server) dev.astralindustries.registry.AstralSounds.refuel(server, pos);
            current = RocketItem.cryogenicFuel(rocket);
        }
        FlightSite target = FlightSite.fromChart(canister);
        if (target == null) target = RocketLaunchPadBlock.destinationSite(rocket);
        if (target == null || !FlightSite.usesCryogenicFuel(origin, target)) {
            target = switch (profile) {
                case TIER_6 -> FlightSite.PROXIMA_B;
                case TIER_5 -> FlightSite.TRITON;
                default -> FlightSite.TITAN;
            };
        }
        int required = FlightSite.roundTripFuel(origin, target);
        String status = current >= required ? "destination_ready" : "destination_short";
        player.sendSystemMessage(Component.translatable(MESSAGE + "status", current, capacity,
                Component.translatable(MESSAGE + status, target.label(), required)));
        return InteractionResult.SUCCESS_SERVER;
    }
}
