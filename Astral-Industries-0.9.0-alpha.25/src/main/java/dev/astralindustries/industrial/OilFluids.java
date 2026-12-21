package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

public final class OilFluids {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, AstralIndustries.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, AstralIndustries.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("crude_petroleum",
            () -> new FluidType(FluidType.Properties.create().density(900).viscosity(2200).canConvertToSource(false)));
    public static final DeferredHolder<Fluid, FlowingFluid> STILL =
            FLUIDS.register("crude_petroleum", () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING =
            FLUIDS.register("flowing_crude_petroleum", () -> new BaseFlowingFluid.Flowing(properties()));
    public static final DeferredBlock<LiquidBlock> POOL = BLOCKS.registerBlock("crude_petroleum",
            props -> new PetroleumBlock(STILL.get(), props),
            props -> props.mapColor(MapColor.COLOR_BLACK).replaceable().noCollision().liquid()
                    .strength(100.0F).sound(SoundType.EMPTY).noLootTable().pushReaction(PushReaction.BLOCK));

    private OilFluids() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
    }

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, STILL, FLOWING).block(POOL)
                .levelDecreasePerBlock(2).slopeFindDistance(2).tickRate(20);
    }

    static boolean isDeposit(BlockState state) {
        return state.is(Machines.OIL_RESERVOIR.get()) || state.is(POOL.get()) && state.getFluidState().isSource();
    }

    private static final class PetroleumBlock extends LiquidBlock {
        PetroleumBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
            super(fluid, properties);
        }

        @Override
        public ItemStack pickupBlock(@Nullable LivingEntity user, LevelAccessor level, BlockPos pos, BlockState state) {
            return ItemStack.EMPTY;
        }
    }
}
