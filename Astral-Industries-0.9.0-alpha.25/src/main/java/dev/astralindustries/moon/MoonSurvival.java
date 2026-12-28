package dev.astralindustries.moon;

import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.BoardableRocketEntity;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class MoonSurvival {
    public static final Identifier MOON_DIMENSION = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "moon");
    private static final Identifier TRITON_GRAVITY = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"triton_gravity");
    private static final Identifier TITAN_GRAVITY = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"titan_gravity");
    private static final Identifier EUROPAN_GRAVITY = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "europan_gravity");
    private static final Identifier MARTIAN_GRAVITY = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "martian_gravity");
    private static final Identifier LUNAR_GRAVITY = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_gravity");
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
    /** PE-06.1: shelter-sensor mark — the scan runs every 20 ticks, so the mark stays valid for a full scan window. */
    private static final Supplier<AttachmentType<Long>> SHELTER_MARK = ATTACHMENTS.register("shelter_mark",
            () -> AttachmentType.builder(() -> Long.MIN_VALUE).build());

    // Owner-only snapshot, synchronized at most twice a second, never stored in saves.
    private static final Supplier<AttachmentType<Integer>> HUD = ATTACHMENTS.register("oxygen_hud",
            () -> AttachmentType.builder(() -> 0).sync((holder, recipient) -> holder == recipient,
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());
    public static int hudSnapshot(Player player) { return player.getData(HUD); }
    public static int hudOxygen(int packed) { return Math.max(0,(packed & 32767)-1); }
    public static int hudCapacity(int packed) { return (packed & 32768)!=0?MAX_OXYGEN_TICKS:BASE_OXYGEN_TICKS; }
    public static boolean hudHabitat(int packed) { return (packed & 65536)!=0; }
    public static boolean hudCold(int packed) { return (packed & 131072)!=0; }
    public static boolean hudPressure(int packed) { return (packed & 262144)!=0; }
    /** Current consumption in reserve units per game-second (20 ticks), not a separate mechanic. */
    public static int oxygenDrainUnitsPerSecond(Player player) {
        boolean efficient = hasPressureProtection(FlightSite.at(player.level()), player)
                && FlightSite.at(player.level()) != FlightSite.EUROPA;
        return (efficient ? 10 : 20) * (player.isSprinting() ? 2 : 1);
    }
    public static int hudDrainUnitsPerSecond(int packed) {
        return (packed & 524288) != 0 ? 10 : (packed & 1048576) != 0 ? 40 : 20;
    }
    public static int estimatedOxygenSeconds(int reserve,int rate) {
        return (Math.max(0,reserve)+rate-1)/rate;
    }
    public static Component refillMessage(Player player) {
        if (player instanceof ServerPlayer sp && sheltered(sp))
            return Component.translatable("message.astral_industries.oxygen_refilled_habitat");
        return Component.translatable("message.astral_industries.oxygen_refilled",
                estimatedOxygenSeconds(Math.min(oxygen(player),oxygenCapacity(player)),oxygenDrainUnitsPerSecond(player)));
    }
    private static void syncHud(ServerPlayer player,boolean habitat) {
        int cap=oxygenCapacity(player),reserve=Math.min(oxygen(player),cap);
        FlightSite site=FlightSite.at(player.level());
        int value=(reserve+1)|(cap==MAX_OXYGEN_TICKS?32768:0)|(habitat?65536:0)
                |(exposedToCold(site,player,habitat)?131072:0)
                |(!habitat && requiresReinforcedPressure(site) && !hasPressureProtection(site,player)?262144:0);
        int rate=oxygenDrainUnitsPerSecond(player);
        value |= rate==10?524288:rate==40?1048576:0;
        if(player.getData(HUD)!=value)player.setData(HUD,value);
    }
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
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return player.getItemBySlot(EquipmentSlot.HEAD).is(AstralContent.PRESSURE_HELMET.get())
                && (chest.is(AstralContent.PRESSURE_CHESTPLATE.get()) || chest.is(AstralContent.THERMAL_CHESTPLATE.get())
                    || chest.is(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get())
                    || chest.is(AstralContent.PRESSURIZED_THERMAL_CHESTPLATE.get()))
                && player.getItemBySlot(EquipmentSlot.LEGS).is(AstralContent.PRESSURE_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(AstralContent.PRESSURE_BOOTS.get());
    }

    public static boolean requiresReinforcedPressure(FlightSite site) {
        return site == FlightSite.PROXIMA_B;
    }

    static boolean hasPressureProtection(FlightSite site, Player player) {
        return hasFullPressureSuit(player) && (!requiresReinforcedPressure(site)
                || player.getItemBySlot(EquipmentSlot.CHEST).is(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get())
                || player.getVehicle() instanceof BoardableRocketEntity);
    }

    public static boolean requiresThermalProtection(FlightSite site) {
        return site == FlightSite.EUROPA || site == FlightSite.TRITON;
    }

    static boolean exposedToCold(FlightSite site, Player player, boolean sheltered) {
        return requiresThermalProtection(site) && !sheltered
                && !player.getItemBySlot(EquipmentSlot.CHEST).is(AstralContent.THERMAL_CHESTPLATE.get())
                && !player.getItemBySlot(EquipmentSlot.CHEST).is(AstralContent.PRESSURIZED_THERMAL_CHESTPLATE.get());
    }

    public static boolean hasDeepPressureProtection(Player player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(AstralContent.PRESSURIZED_THERMAL_CHESTPLATE.get())
                || chest.is(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get());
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

    /** Shelter-sensor protection: valid for the whole 20-tick scan window (existing habitat rule untouched).
     *  No dimension gate: the mark only takes effect inside the oxygen branch of the player tick. */
    public static void markShelterProtected(Player player) {
        player.setData(SHELTER_MARK, player.level().getGameTime());
    }

    public static boolean isShelterProtected(Player player) {
        if (!player.hasData(SHELTER_MARK)) return false;
        long markedAt = player.getData(SHELTER_MARK);
        long now = player.level().getGameTime();
        return markedAt <= now && now - markedAt <= 20;
    }

    /** Shelter decision for this tick. Habitat keeps its own rule. Inside a Frozen Laboratory
     *  antechamber only the chamber state counts (PE-06.2), so a stale 20-tick mark can never refill
     *  O2 after a breach; elsewhere the observatory mark applies as before. */
    public static boolean sheltered(ServerPlayer player) {
        if (isProtectedByHabitat(player)) return true;
        var chamber = dev.astralindustries.europa.LabAirlockPanelEntity.chamberOf(player);
        if (chamber != null) return chamber.breathable();
        return isShelterProtected(player);
    }

    /** A supplied pressure suit handles underwater breathing in Europa; tickOxygen still drains its reserve. */
    public static void onLivingBreathe(LivingBreatheEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && FlightSite.at(player.level()) == FlightSite.EUROPA
                && player.isEyeInFluid(FluidTags.WATER)
                && hasFullPressureSuit(player)
                && hasDeepPressureProtection(player)
                && oxygen(player) > 0) {
            event.setCanBreathe(true);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        syncLunarGravity(player,isMoon(player.level()));
        syncMartianGravity(player,FlightSite.at(player.level())==FlightSite.MARS);
        syncEuropanGravity(player,FlightSite.at(player.level())==FlightSite.EUROPA);
        syncTitanGravity(player,FlightSite.at(player.level())==FlightSite.TITAN);
        syncTritonGravity(player,FlightSite.at(player.level())==FlightSite.TRITON);
        syncProximanGravity(player,FlightSite.at(player.level())==FlightSite.PROXIMA_B);
        if (requiresOxygen(player.level())) {
            FlightSite site = FlightSite.at(player.level());
            boolean inHabitat=sheltered(player);
            if (inHabitat) {
                replenishInHabitat(player);

            } else {
                if (player.tickCount % 20 == 0) {
                    applyUnprotectedDamage(player);
                }
                if (player.tickCount % 20 == 10 && exposedToCold(site, player, false)) {
                    player.hurtServer(player.level(), player.damageSources().freeze(), 1.0F);
                }
                tickOxygen(player);
            }
            if (site == FlightSite.EUROPA) {
                applyEuropaDeepPressure(player);
                applyVentEffects(player);
            }

            if(player.tickCount%10==0)syncHud(player,inHabitat);
            if(site==FlightSite.TRITON && player.tickCount%20==0){
                Component notice=dev.astralindustries.industrial.TritonResources.oxygenNotice(player);
                if(notice!=null)player.sendOverlayMessage(notice.copy().withStyle(ChatFormatting.YELLOW));
            }

        } else {
            if(player.hasData(HUD)&&player.getData(HUD)!=0)player.setData(HUD,0);
            if(player.hasData(OXYGEN) && oxygen(player)<oxygenCapacity(player))
            player.setData(OXYGEN, Math.min(oxygenCapacity(player), oxygen(player) + 20));
        }
    }

    private static final int PRESSURE_SQUEEZE_INTERVAL = 60;

    static void applyEuropaDeepPressure(ServerPlayer player) {
        // PE-06.2: the deep-pressure cold the thermal suit alone does not stop. The pressurized
        // module (guaranteed in the Observatory) protects — and so does a vent's warm halo (r=6).
        if (player.isEyeInFluid(FluidTags.WATER) && !hasDeepPressureProtection(player)) {
            if (player.tickCount % PRESSURE_SQUEEZE_INTERVAL == 0 && !isWarmZone(player.level(), player.blockPosition())) {
                player.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 1.0F);
                player.sendOverlayMessage(Component.translatable("message.astral_industries.europa_pressure_squeeze")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }

    /** PE-06.2 warm zone: radius 6 around a hydrothermal vent cancels the deep-pressure cold only
     *  (no oxygen effect). Scanned sparingly by callers (deep-pressure interval / explicit checks). */
    public static boolean isWarmZone(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos center) {
        for (int dx = -6; dx <= 6; dx++)
            for (int dy = -6; dy <= 6; dy++)
                for (int dz = -6; dz <= 6; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 36) continue;
                    if (level.getBlockState(center.offset(dx, dy, dz)).is(dev.astralindustries.registry.Machines.HYDROTHERMAL_VENT.get()))
                        return true;
                }
        return false;
    }

    /** PE-06.2 vent mouth: thermal damage within 1 block of the chimney (2 hearts/s), safe from 2.
     *  Returns true when the mouth zone was detected and damage was issued. */
    public static boolean applyVentEffects(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return false;
        var level = player.level();
        net.minecraft.core.BlockPos feet = player.blockPosition();
        boolean mouth = false;
        scan:
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 0; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    if (level.getBlockState(feet.offset(dx, dy, dz)).is(dev.astralindustries.registry.Machines.HYDROTHERMAL_VENT.get())) {
                        mouth = true;
                        break scan;
                    }
        if (mouth) {
            player.hurtServer((ServerLevel) level, player.damageSources().hotFloor(), 2.0F);
            player.sendOverlayMessage(Component.translatable("message.astral_industries.vent_burn")
                    .withStyle(ChatFormatting.GOLD));
            return true;
        }
        return false;
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        syncLunarGravity(player,isMoon(player.level()));
        syncMartianGravity(player,FlightSite.at(player.level())==FlightSite.MARS);
        syncEuropanGravity(player,FlightSite.at(player.level())==FlightSite.EUROPA);
        syncTitanGravity(player,FlightSite.at(player.level())==FlightSite.TITAN);
        syncTritonGravity(player,FlightSite.at(player.level())==FlightSite.TRITON);
        syncProximanGravity(player,FlightSite.at(player.level())==FlightSite.PROXIMA_B);
        player.removeData(HABITAT_MARK);
        player.removeData(SHELTER_MARK);
        if(requiresOxygen(player.level()))syncHud(player,false);else if(player.hasData(HUD))player.setData(HUD,0);
        if (isMoon(player.level())) LunarJourney.announce(player);
        if (FlightSite.at(player.level())==FlightSite.MARS) dev.astralindustries.mars.MarsJourney.announce(player);
        if (FlightSite.at(player.level())==FlightSite.EUROPA) dev.astralindustries.europa.EuropaJourney.announce(player);
        // Interdimensional pilots are seated in the arrival vehicle immediately after this event.
        if (!requiresOxygen(player.level()) || hasFullPressureSuit(player)) return;
        player.sendOverlayMessage(Component.translatable(requiresReinforcedPressure(FlightSite.at(player.level()))
                ? "message.astral_industries.proxima_unprotected" : "message.astral_industries.space_unprotected"));
        applyUnprotectedDamage(player);
    }

    public static void applyUnprotectedDamage(ServerPlayer player) {
        if (hasPressureProtection(FlightSite.at(player.level()), player)) return;
        player.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 1.0F);
    }

    public static void tickOxygen(Player player) {
        int remaining = oxygen(player);
        int capacity = oxygenCapacity(player);
        if (remaining > capacity) {
            remaining = capacity;
            player.setData(OXYGEN, remaining);
        }
        boolean fullSuit = hasPressureProtection(FlightSite.at(player.level()), player);
        if (remaining > 0) {
            int rate = oxygenDrainUnitsPerSecond(player);
            int drain = rate==10 ? (player.tickCount % 2 != 0 ? 0 : 1) : rate/20;
            if (drain > 0) setOxygen(player, remaining - drain);
        } else if (fullSuit && player instanceof ServerPlayer serverPlayer && player.tickCount % 40 == 0) {
            serverPlayer.hurtServer((ServerLevel) player.level(), player.damageSources().drown(), 1.0F);
        }

    }

    /** Gravity attribute is synchronized to the real client; the old server-side delta assist did not change local-player jumps. */
    static void syncLunarGravity(Player player, boolean moon) {
        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if(gravity==null)return;
        if(moon){
            if(!gravity.hasModifier(LUNAR_GRAVITY))gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(LUNAR_GRAVITY,-5.0/6.0,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }else if(gravity.hasModifier(LUNAR_GRAVITY))gravity.removeModifier(LUNAR_GRAVITY);
    }

    static void syncTritonGravity(Player player,boolean triton){
        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if(gravity==null)return;
        if(triton){
            if(!gravity.hasModifier(TRITON_GRAVITY))gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(TRITON_GRAVITY,-0.921,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }else if(gravity.hasModifier(TRITON_GRAVITY))gravity.removeModifier(TRITON_GRAVITY);
    }
    static void syncTitanGravity(Player player,boolean titan){
        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if(gravity==null)return;
        if(titan){
            if(!gravity.hasModifier(TITAN_GRAVITY))gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(TITAN_GRAVITY,-0.862,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }else if(gravity.hasModifier(TITAN_GRAVITY))gravity.removeModifier(TITAN_GRAVITY);
    }

    static void syncEuropanGravity(Player player, boolean europa) {
        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if(gravity==null)return;
        if(europa){
            if(!gravity.hasModifier(EUROPAN_GRAVITY))gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(EUROPAN_GRAVITY,-0.866,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }else if(gravity.hasModifier(EUROPAN_GRAVITY))gravity.removeModifier(EUROPAN_GRAVITY);
    }

    static void syncMartianGravity(Player player, boolean mars) {
        var gravity=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if(gravity==null)return;
        if(mars){
            if(!gravity.hasModifier(MARTIAN_GRAVITY))gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(MARTIAN_GRAVITY,-0.62,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }else if(gravity.hasModifier(MARTIAN_GRAVITY))gravity.removeModifier(MARTIAN_GRAVITY);
    }

    private static final net.minecraft.resources.Identifier PROXIMAN_GRAVITY =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "proximan_gravity");
    /** Moderate low gravity (30% Earth), synchronized with client prediction like other worlds. */
    static void syncProximanGravity(Player player, boolean proxima) {
        var gravity = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        if (gravity == null) return;
        if (proxima) {
            if (!gravity.hasModifier(PROXIMAN_GRAVITY)) gravity.addTransientModifier(
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(PROXIMAN_GRAVITY, -0.70,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (gravity.hasModifier(PROXIMAN_GRAVITY)) gravity.removeModifier(PROXIMAN_GRAVITY);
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


