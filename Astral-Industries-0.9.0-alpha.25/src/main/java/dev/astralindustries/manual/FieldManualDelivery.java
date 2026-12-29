package dev.astralindustries.manual;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class FieldManualDelivery {
    private static final String RECEIVED = "astral_field_manual_received";
    private static final String PENDING = "astral_field_manual_pending";
    private FieldManualDelivery() {}
    private static CompoundTag state(ServerPlayer player) {
        return player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
    }
    private static void save(ServerPlayer player, CompoundTag state) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, state);
    }
    public static boolean hasManual(ServerPlayer player) {
        return player.getOffhandItem().is(AstralContent.FIELD_MANUAL.get())
            || player.getInventory().contains(stack -> stack.is(AstralContent.FIELD_MANUAL.get()));
    }
    public static void join(ServerPlayer player) {
        var state = state(player);
        if (!state.getBooleanOr(RECEIVED, false) || state.getBooleanOr(PENDING, false)) request(player);
    }
    public static void request(ServerPlayer player) {
        var state = state(player);
        state.putBoolean(PENDING, true);
        save(player, state);
        deliver(player);
    }
    public static void deliver(ServerPlayer player) {
        var state = state(player);
        if (!state.getBooleanOr(PENDING, false)) return;
        if (!hasManual(player)) {
            // Do not eject or replace items, even for Creative players.
            int slot = player.getInventory().getFreeSlot();
            if (slot < 0) return;
            player.getInventory().setItem(slot, new ItemStack(AstralContent.FIELD_MANUAL.get()));
            player.getInventory().setChanged();
        }
        state.putBoolean(RECEIVED, true);
        state.putBoolean(PENDING, false);
        save(player, state);
    }
    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) join(p);
    }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !event.isEndConquered()) request(p);
    }
    @SubscribeEvent public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) deliver(p);
    }
}
