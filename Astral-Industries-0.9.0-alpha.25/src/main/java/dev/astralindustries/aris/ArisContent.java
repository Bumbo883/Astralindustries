package dev.astralindustries.aris;

import dev.astralindustries.AstralIndustries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.capabilities.*;
import dev.astralindustries.registry.AstralContent;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Prototype only: no natural spawn, egg, assembly, or ordinary player acquisition. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisContent {
 private static final DeferredRegister.Entities ENTITIES=DeferredRegister.createEntities(AstralIndustries.MOD_ID);
 public static final java.util.function.Supplier<EntityType<ArisEntity>> TYPE=ENTITIES.registerEntityType("aris",ArisEntity::new,MobCategory.MISC,b->b.sized(.75F,1.25F).clientTrackingRange(6));
  private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
 private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,AstralIndustries.MOD_ID);
 private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,AstralIndustries.MOD_ID);
 private static final DeferredRegister.DataComponents COMPONENTS=DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE,AstralIndustries.MOD_ID);
 public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.core.component.DataComponentType<?>,net.minecraft.core.component.DataComponentType<Integer>> STATION_ENERGY=
     COMPONENTS.registerComponentType("aris_station_energy",builder->builder.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
 public static final net.neoforged.neoforge.registries.DeferredBlock<ArisAssemblyBlock> STATION=BLOCKS.registerBlock("aris_assembly_station",ArisAssemblyBlock::new,p->p.strength(4).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->5));
 public static final java.util.function.Supplier<BlockEntityType<ArisAssemblyEntity>> STATION_ENTITY=BLOCK_ENTITIES.register("aris_assembly_station",()->new BlockEntityType<>(ArisAssemblyEntity::new,STATION.get()));
 public static final java.util.function.Supplier<MenuType<ArisAssemblyMenu>> MENU=MENUS.register("aris_assembly_station",()->new MenuType<>(ArisAssemblyMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> STATION_ITEM=AstralContent.ITEMS.registerSimpleBlockItem(STATION,p->p);
 public static final net.neoforged.neoforge.registries.DeferredBlock<ArisRestBlock> REST=BLOCKS.registerBlock("aris_rest_station",ArisRestBlock::new,p->p.strength(4).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->4));
 public static final java.util.function.Supplier<BlockEntityType<ArisRestEntity>> REST_ENTITY=BLOCK_ENTITIES.register("aris_rest_station",()->new BlockEntityType<>(ArisRestEntity::new,REST.get()));
 public static final java.util.function.Supplier<MenuType<ArisRestMenu>> REST_MENU=MENUS.register("aris_rest_station",()->new MenuType<>(ArisRestMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> REST_ITEM=AstralContent.ITEMS.registerSimpleBlockItem(REST,p->p);
 public static final net.neoforged.neoforge.registries.DeferredBlock<ArisControlBlock> CONTROL=BLOCKS.registerBlock("aris_control_station",ArisControlBlock::new,p->p.strength(4).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->5));
 public static final java.util.function.Supplier<BlockEntityType<ArisControlEntity>> CONTROL_ENTITY=BLOCK_ENTITIES.register("aris_control_station",()->new BlockEntityType<>(ArisControlEntity::new,CONTROL.get()));
 public static final java.util.function.Supplier<MenuType<ArisControlMenu>> CONTROL_MENU=MENUS.register("aris_control_station",()->new MenuType<>(ArisControlMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> CONTROL_ITEM=AstralContent.ITEMS.registerSimpleBlockItem(CONTROL,p->p);
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> FUEL_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_fuel_management_module",p->p.stacksTo(1));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> FLIGHT_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_flight_optimization_module",p->p.stacksTo(1));
 public static final java.util.function.Supplier<MenuType<ArisUpgradeMenu>> UPGRADE_MENU=MENUS.register("aris_upgrade",()->new MenuType<>(ArisUpgradeMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> AGRICULTURE_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_agricultural_management_module",p->p.stacksTo(1));
 public static final net.neoforged.neoforge.registries.DeferredBlock<ArisFarmBlock> FARM=BLOCKS.registerBlock("aris_farm_station",ArisFarmBlock::new,p->p.strength(4).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->4));
 public static final java.util.function.Supplier<BlockEntityType<ArisFarmEntity>> FARM_ENTITY=BLOCK_ENTITIES.register("aris_farm_station",()->new BlockEntityType<>(ArisFarmEntity::new,FARM.get()));
 public static final java.util.function.Supplier<MenuType<ArisFarmMenu>> FARM_MENU=MENUS.register("aris_farm_station",()->new MenuType<>(ArisFarmMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> FARM_ITEM=AstralContent.ITEMS.registerSimpleBlockItem(FARM,p->p);
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> MISSION_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_mission_control_module",p->p.stacksTo(1)); public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> INDUSTRIAL_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_industrial_management_module",p->p.stacksTo(1));  public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> ENERGY_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_energy_management_module",p->p.stacksTo(1)); public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> RESOURCE_MODULE=AstralContent.ITEMS.registerSimpleItem("aris_resource_management_module",p->p.stacksTo(1));  public static final net.neoforged.neoforge.registries.DeferredBlock<ArisResourceBlock> RESOURCE=BLOCKS.registerBlock("aris_resource_station",ArisResourceBlock::new,p->p.strength(4).requiresCorrectToolForDrops().noOcclusion().lightLevel(s->4));
 public static final java.util.function.Supplier<BlockEntityType<ArisResourceEntity>> RESOURCE_ENTITY=BLOCK_ENTITIES.register("aris_resource_station",()->new BlockEntityType<>(ArisResourceEntity::new,RESOURCE.get()));
 public static final java.util.function.Supplier<MenuType<ArisResourceMenu>> RESOURCE_MENU=MENUS.register("aris_resource_station",()->new MenuType<>(ArisResourceMenu::new,FeatureFlags.DEFAULT_FLAGS));
 public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> RESOURCE_ITEM=AstralContent.ITEMS.registerSimpleBlockItem(RESOURCE,p->p);
 public static void register(IEventBus bus){ENTITIES.register(bus);BLOCKS.register(bus);BLOCK_ENTITIES.register(bus);MENUS.register(bus);COMPONENTS.register(bus);}
 @SubscribeEvent public static void capabilities(RegisterCapabilitiesEvent e){e.registerBlockEntity(Capabilities.Item.BLOCK,RESOURCE_ENTITY.get(),(be,side)->be.port(side));e.registerBlockEntity(Capabilities.Energy.BLOCK,STATION_ENTITY.get(),(be,side)->be.energy());e.registerBlockEntity(Capabilities.Energy.BLOCK,REST_ENTITY.get(),(be,side)->be.energy());}
 @SubscribeEvent public static void stationChargeTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event){
  var stack=event.getItemStack();
  int capacity=stack.is(STATION_ITEM.get())?ArisAssemblyEntity.CAPACITY:stack.is(REST_ITEM.get())?ArisRestEntity.CAPACITY:0;
  if(capacity==0)return;
  int charge=Math.clamp(stack.getOrDefault(STATION_ENERGY.get(),0),0,capacity);
  if(charge>0)event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.astral_industries.aris_station_energy",charge,capacity).withStyle(net.minecraft.ChatFormatting.AQUA));
 }
 @SubscribeEvent public static void attributes(EntityAttributeCreationEvent e){e.put(TYPE.get(),ArisEntity.attributes().build());}
}

