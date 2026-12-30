package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FluidNetwork {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AstralIndustries.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AstralIndustries.MOD_ID);

    public static final DeferredBlock<FluidPipeBlock> PIPE = BLOCKS.registerBlock("fluid_pipe", FluidPipeBlock::new,
            props -> props.strength(2.5F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<FluidTankBlock> TANK = BLOCKS.registerBlock("fluid_tank", FluidTankBlock::new,
            props -> props.strength(3.5F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<FluidTankBlock> REINFORCED_TANK = BLOCKS.registerBlock(
            "reinforced_fluid_tank", FluidTankBlock::new,
            props -> props.strength(4.5F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidTankEntity>> TANK_ENTITY =
            ENTITIES.register("fluid_tank", () -> new BlockEntityType<>(FluidTankEntity::new, TANK.get(), REINFORCED_TANK.get()));
    static final DeferredHolder<DataComponentType<?>, DataComponentType<FluidStackTemplate>> TANK_CONTENTS =
            COMPONENTS.registerComponentType("tank_contents", builder ->
                    builder.persistent(FluidStackTemplate.CODEC).networkSynchronized(FluidStackTemplate.STREAM_CODEC));

    public static final net.neoforged.neoforge.registries.DeferredItem<IndustrialBucketItem> PETROLEUM_BUCKET =
            AstralContent.ITEMS.registerItem("crude_petroleum_bucket", p -> new IndustrialBucketItem(OilFluids.STILL.get(), p), p -> p.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET));
    public static final net.neoforged.neoforge.registries.DeferredItem<IndustrialBucketItem> REFINED_BUCKET =
            AstralContent.ITEMS.registerItem("refined_oil_bucket", p -> new IndustrialBucketItem(PropellantFluids.REFINED_OIL.get(), p), p -> p.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET));
    public static final net.neoforged.neoforge.registries.DeferredItem<IndustrialBucketItem> ROCKET_BUCKET =
            AstralContent.ITEMS.registerItem("rocket_fuel_bucket", p -> new IndustrialBucketItem(PropellantFluids.ROCKET_FUEL.get(), p), p -> p.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET));
    public static final net.neoforged.neoforge.registries.DeferredItem<IndustrialBucketItem> CRYOGENIC_BUCKET =
            AstralContent.ITEMS.registerItem("cryogenic_fuel_bucket", p -> new IndustrialBucketItem(PropellantFluids.CRYOGENIC_FUEL.get(), p), p -> p.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET));

    private FluidNetwork() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        COMPONENTS.register(bus);
        AstralContent.ITEMS.registerSimpleBlockItem(PIPE, props -> props);
        AstralContent.ITEMS.registerSimpleBlockItem(TANK, props -> props.stacksTo(1));
        AstralContent.ITEMS.registerSimpleBlockItem(REINFORCED_TANK, props -> props.stacksTo(1));
        bus.addListener(FluidNetwork::registerCapabilities);
        bus.addListener(FluidNetwork::addCreativeItems);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, TANK_ENTITY.get(), (tank, side) -> tank.contents());
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) ->
                new net.neoforged.neoforge.transfer.fluid.BucketResourceHandler(access),
                PETROLEUM_BUCKET.get(), REFINED_BUCKET.get(), ROCKET_BUCKET.get(), CRYOGENIC_BUCKET.get());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(AstralContent.TAB.getKey())) {
            event.accept(PIPE.get());
            event.accept(TANK.get());
            event.accept(REINFORCED_TANK.get());
            event.accept(PETROLEUM_BUCKET.get());
            event.accept(REFINED_BUCKET.get());
            event.accept(ROCKET_BUCKET.get());
            event.accept(CRYOGENIC_BUCKET.get());
        }
    }
}
