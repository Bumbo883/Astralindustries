package dev.astralindustries.rocket;


import com.mojang.serialization.Codec;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RocketItem extends Item {
    public static final int FUEL_CAPACITY = 16;
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FUEL =
            COMPONENTS.registerComponentType("rocket_fuel", builder -> builder
                    .persistent(Codec.intRange(0, RocketProfile.MAX_CAPACITY))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CRYOGENIC_FUEL =
            COMPONENTS.registerComponentType("rocket_cryogenic_fuel", builder -> builder
                    .persistent(Codec.intRange(0, RocketProfile.MAX_CAPACITY))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DESTINATION =
            COMPONENTS.registerComponentType("rocket_destination", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private final RocketProfile profile;

    public RocketItem(Properties properties) {
        this(properties, RocketProfile.TIER_1);
    }

    public RocketItem(Properties properties, RocketProfile profile) {
        super(properties);
        this.profile = profile;
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }

    public static int fuelLevel(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(FUEL.get(), 0), 0, fuelCapacity(stack));
    }

    public static RocketProfile profile(ItemStack stack) {
        return stack.getItem() instanceof RocketItem rocket ? rocket.profile : null;
    }

    public static int fuelCapacity(ItemStack stack) {
        RocketProfile profile = profile(stack);
        return profile == null || profile == RocketProfile.INTERSTELLAR_CARGO ? 0 : profile.fuelCapacity();
    }

    public static void setFuelLevel(ItemStack stack, int level) {
        if (profile(stack) != null) stack.set(FUEL.get(), Math.clamp(level, 0, fuelCapacity(stack)));
    }

    public static int cryogenicCapacity(ItemStack stack) {
        RocketProfile profile = profile(stack);
        return profile != null && profile.hasCryogenicTank() ? profile.fuelCapacity() : 0;
    }

    public static int cryogenicFuel(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(CRYOGENIC_FUEL.get(), 0), 0, cryogenicCapacity(stack));
    }

    public static void setCryogenicFuel(ItemStack stack, int amount) {
        int capacity = cryogenicCapacity(stack);
        if (capacity > 0) stack.set(CRYOGENIC_FUEL.get(), Math.clamp(amount, 0, capacity));
    }

    public static String destination(ItemStack stack) {
        return stack.getOrDefault(DESTINATION.get(), "");
    }

    public static void setDestination(ItemStack stack, String destination) {
        if (destination.isEmpty()) stack.remove(DESTINATION.get());
        else stack.set(DESTINATION.get(), destination);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        var state = level.getBlockState(context.getClickedPos());
        if (player != null && player.isShiftKeyDown() && state.getBlock() instanceof RocketLaunchPadBlock pad) {
            return pad.bindDestination(context.getItemInHand(), level, context.getClickedPos(), player);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flags) {
        if (fuelCapacity(stack) > 0) {
            tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_fuel", fuelLevel(stack), fuelCapacity(stack)));
        }
        tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_refuel"));
        if (cryogenicCapacity(stack) > 0) {
            tooltip.accept(Component.translatable("tooltip.astral_industries.cryogenic_fuel",
                    cryogenicFuel(stack), cryogenicCapacity(stack)));
        }
        if (profile.canBoard()) {
            int deckSide = RocketLaunchPadBlock.deckSize(profile);
            if (deckSide > 1) {
                tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_deck_size", deckSide, deckSide));
            }
            tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_crew_launch"));
            tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_emergency_return"));
            if (destination(stack).isEmpty()) {
                tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_set_destination"));
            } else {
                tooltip.accept(Component.translatable("tooltip.astral_industries.rocket_destination", destination(stack)));
            }
        } else {
            tooltip.accept(Component.translatable("tooltip.astral_industries.cargo_supply"));
        }
    }
}
