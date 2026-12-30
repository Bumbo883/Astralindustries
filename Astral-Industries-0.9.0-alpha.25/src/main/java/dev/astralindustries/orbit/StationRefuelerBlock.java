package dev.astralindustries.orbit;

import dev.astralindustries.rocket.FlightSite;
import dev.astralindustries.rocket.RocketItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class StationRefuelerBlock extends Block {
    public StationRefuelerBlock(Properties properties) { super(properties); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var site = FlightSite.at(level);
        if (site == null || !site.isStation() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (site == FlightSite.STATION && player.isShiftKeyDown()) {
            return level instanceof ServerLevel server ? OrbitalLogistics.get(server).receive(server, player)
                    : InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer pilot) StationRefuelerMenu.open(pilot, pos, getName(), false);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack rocket, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (FlightSite.at(level) == null || !FlightSite.at(level).isStation() || RocketItem.fuelCapacity(rocket) == 0) {
            return super.useItemOn(rocket, state, level, pos, player, hand, hit);
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        int fuel = RocketItem.fuelLevel(rocket);
        if (fuel == RocketItem.fuelCapacity(rocket)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_tank_full"));
            return InteractionResult.FAIL;
        }
        ItemStack capsule = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!capsule.is(AstralContent.ROCKET_FUEL.get())) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.station_fuel_capsule"));
            return InteractionResult.FAIL;
        }
        RocketItem.setFuelLevel(rocket, fuel + 1);
        capsule.consume(1, player);
        player.getInventory().setChanged();
        if (level instanceof ServerLevel server) dev.astralindustries.registry.AstralSounds.refuel(server, pos);
        player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_refueled",
                RocketItem.fuelLevel(rocket), RocketItem.fuelCapacity(rocket)));
        return InteractionResult.SUCCESS_SERVER;
    }
}
