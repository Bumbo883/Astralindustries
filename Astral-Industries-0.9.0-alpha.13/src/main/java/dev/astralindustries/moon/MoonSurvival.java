package dev.astralindustries.moon;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class MoonSurvival {
    public static final Identifier MOON_DIMENSION = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon");
    public static final int BASE_OXYGEN_TICKS = 12_000;
    public static final int MAX_OXYGEN_TICKS = 24_000;
    public static final int CANISTER_OXYGEN_TICKS = 6_000;
    private static final int HABITAT_OXYGEN_RECHARGE_PER_TICK = 2;
    private static final int LOW_OXYGEN_TICKS = 1_200;
    private static final int CRITICAL_OXYGEN_TICKS = 300;
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AstralIndustries.MOD_ID);
    private static final Supplier<AttachmentType<Integer>> OXYGEN = ATTACHMENTS.register("oxygen_ticks",
            () -> AttachmentType.builder(() -> BASE_OXYGEN_TICKS)
                    .serialize(Codec.intRange(0, MAX_OXYGEN_TICKS).fieldOf("oxygen_ticks"))
                    .build());
    private static final Supplier<AttachmentType<Long>> HABITAT_MARK = ATTACHMENTS.register("habitat_mark",
            () -> AttachmentType.builder(() -> Long.MIN_VALUE).build());

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean isMoon(net.minecraft.world.level.Level level) {
        return level.dimension().identifier().equals(MOON_DIMENSION);
    }

    public static boolean requiresOxygen(net.minecraft.world.level.Level level) {
        FlightSite site = FlightSite.at(level);
        return site != null && site != FlightSite.EARTH;
    }

    public static int oxygen(Player player) {
        return player.getData(OXYGEN);
    }

    public static int oxygenCapacity(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(dev.astralindustries.registry.AstralContent.PRESSURE_HELMET.get())
                ? MAX_OXYGEN_TICKS : BASE_OXYGEN_TICKS;
    }

    public static boolean hasFullPressureSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(dev.astralindustries.registry.AstralContent.PRESSURE_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(dev.astralindustries.registry.AstralContent.PRESSURE_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(dev.astralindustries.registry.AstralContent.PRESSURE_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(dev.astralindustries.registry.AstralContent.PRESSURE_BOOTS.get());
    }

    public static void setOxygen(Player player, int ticks) {
        player.setData(OXYGEN, Math.clamp(ticks, 0, oxygenCapacity(player)));
    }

    public static void refill(Player player, int ticks) {
        player.setData(OXYGEN, Math.min(oxygenCapacity(player), oxygen(player) + ticks));
    }

    static void replenishInHabitat(Player player) {
        refill(player, HABITAT_OXYGEN_RECHARGE_PER_TICK);
    }

    public static void markHabitatProtected(ServerPlayer player) {
        if (requiresOxygen(player.level())) {
            player.setData(HABITAT_MARK, player.level().getGameTime());
        }
    }

    public static boolean isProtectedByHabitat(ServerPlayer player) {
        if (!player.hasData(HABITAT_MARK) || !requiresOxygen(player.level())) return false;
        long markedAt = player.getData(HABITAT_MARK);
        long now = player.level().getGameTime();
        return markedAt == now || markedAt == now - 1;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (requiresOxygen(player.level())) {
            if (isProtectedByHabitat(player)) {
                replenishInHabitat(player);
                if (player.tickCount % 20 == 0) sendOxygenStatus(player, true);
            } else {
                if (!hasFullPressureSuit(player) && player.tickCount % 20 == 0) {
                    applyUnprotectedDamage(player);
                }
                tickOxygen(player);
            }
            FlightSite site = FlightSite.at(player.level());
            if (site == FlightSite.MOON || site == FlightSite.EUROPA || site == FlightSite.TITAN || site == FlightSite.TRITON || site == FlightSite.PROXIMA_B) applyLowGravity(player);
            else if (site == FlightSite.MARS) applyGravityAssist(player, 0.03, 0.043);
        } else if (player.hasData(OXYGEN) && oxygen(player) < MAX_OXYGEN_TICKS) {
            player.setData(OXYGEN, Math.min(oxygenCapacity(player), oxygen(player) + 20));
        }
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.removeData(HABITAT_MARK);
        if (!requiresOxygen(player.level()) || hasFullPressureSuit(player)) return;
        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                "message.astral_industries.space_unprotected"));
        applyUnprotectedDamage(player);
    }

    public static void applyUnprotectedDamage(ServerPlayer player) {
        if (hasFullPressureSuit(player)) return;
        player.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 1.0F);
    }

    public static void tickOxygen(Player player) {
        int remaining = oxygen(player);
        int capacity = oxygenCapacity(player);
        if (remaining > capacity) {
            remaining = capacity;
            player.setData(OXYGEN, remaining);
        }
        boolean fullSuit = hasFullPressureSuit(player);
        if (remaining > 0) {
            boolean europa = FlightSite.at(player.level()) == FlightSite.EUROPA;
            int drain = player.isSprinting() ? (fullSuit && !europa ? 1 : 2)
                    : (fullSuit && !europa && player.tickCount % 2 != 0 ? 0 : 1);
            if (drain > 0) setOxygen(player, remaining - drain);
        } else if (fullSuit && player instanceof ServerPlayer serverPlayer && player.tickCount % 40 == 0) {
            serverPlayer.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 1.0F);
        }
        if (player.tickCount % 20 == 0) sendOxygenStatus(player, false);
    }

    private static void sendOxygenStatus(Player player, boolean inHabitat) {
        int remaining = oxygen(player);
        Component reserve = Component.translatable("message.astral_industries.moon_oxygen",
                (remaining + 19) / 20, oxygenCapacity(player) / 20);
        if (inHabitat) {
            reserve = Component.translatable("message.astral_industries.moon_oxygen_habitat", reserve)
                    .withStyle(ChatFormatting.AQUA);
        } else if (remaining <= CRITICAL_OXYGEN_TICKS) {
            reserve = Component.translatable("message.astral_industries.moon_oxygen_critical", reserve)
                    .withStyle(ChatFormatting.RED);
        } else if (remaining <= LOW_OXYGEN_TICKS) {
            reserve = Component.translatable("message.astral_industries.moon_oxygen_low", reserve)
                    .withStyle(ChatFormatting.YELLOW);
        }
        player.sendOverlayMessage(reserve);
    }

    static void applyLowGravity(Player player) {
        applyGravityAssist(player, 0.05, 0.064);
    }

    private static void applyGravityAssist(Player player, double rise, double descent) {
        if (player.onGround() || player.getAbilities().flying || player.isFallFlying() || player.isPassenger()) return;
        Vec3 motion = player.getDeltaMovement();
        double lift = motion.y > 0.0 ? rise : descent;
        player.setDeltaMovement(motion.x, Math.min(0.8, motion.y + lift), motion.z);
    }

    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            FlightSite site = FlightSite.at(player.level());
            if (site == FlightSite.MOON || site == FlightSite.EUROPA || site == FlightSite.TITAN || site == FlightSite.TRITON || site == FlightSite.PROXIMA_B) {
                event.setDamageMultiplier(event.getDamageMultiplier() * 0.2F);
            } else if (site == FlightSite.MARS) {
                event.setDamageMultiplier(event.getDamageMultiplier() * 0.55F);
            }
        }
    }

    private MoonSurvival() {}
}
