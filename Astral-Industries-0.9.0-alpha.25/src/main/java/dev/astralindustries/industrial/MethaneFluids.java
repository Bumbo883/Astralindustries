package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

public final class MethaneFluids {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, AstralIndustries.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("liquid_methane",
            () -> new FluidType(FluidType.Properties.create().temperature(94).density(430).viscosity(160)
                    .canConvertToSource(false)));
    public static final DeferredHolder<Fluid, FlowingFluid> STILL =
            FLUIDS.register("liquid_methane", () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING =
            FLUIDS.register("flowing_liquid_methane", () -> new BaseFlowingFluid.Flowing(properties()));
    public static final net.neoforged.neoforge.registries.DeferredBlock<LiquidBlock> POOL =
            BLOCKS.registerBlock("liquid_methane", props -> new LiquidBlock(STILL.get(), props) {
                @Override
                public ItemStack pickupBlock(@Nullable LivingEntity user, LevelAccessor level, BlockPos pos, BlockState state) {
                    return ItemStack.EMPTY;
                }
            }, props -> props.mapColor(MapColor.COLOR_CYAN).replaceable().noCollision().liquid()
                    .strength(100).sound(SoundType.EMPTY).noLootTable().pushReaction(PushReaction.BLOCK));

    private MethaneFluids() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
    }

    static boolean isDeposit(BlockState state) {
        return state.is(POOL.get()) && state.getFluidState().isSource();
    }

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, STILL, FLOWING).block(POOL)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(10);
    }
}
