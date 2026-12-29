package dev.astralindustries.registry;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.*;
import dev.astralindustries.rocket.RocketAssemblyBlock;
import dev.astralindustries.rocket.RocketAssemblyMenu;
import dev.astralindustries.rocket.FlightMapMenu;
import dev.astralindustries.rocket.LaunchFuelModuleBlock;
import dev.astralindustries.rocket.LaunchFuelModuleEntity;
import dev.astralindustries.rocket.LaunchFuelMenu;
import dev.astralindustries.rocket.RocketLaunchPadBlock;
import dev.astralindustries.rocket.BoardableRocketEntity;
import dev.astralindustries.rocket.CargoLaunchControlBlock;
import dev.astralindustries.rocket.MissionControlBlock;
import dev.astralindustries.rocket.CargoLaunchMenu;
import dev.astralindustries.orbit.MiningDroneBlock;
import dev.astralindustries.orbit.InterferometerBlock;
import dev.astralindustries.orbit.InterferometerMenu;
import dev.astralindustries.orbit.MiningDroneEntity;
import dev.astralindustries.orbit.MiningDroneItem;
import dev.astralindustries.orbit.PlanetaryControllerBlock;
import dev.astralindustries.orbit.DysonControllerBlock;
import dev.astralindustries.orbit.PlanetaryControllerMenu;
import dev.astralindustries.orbit.StationRefuelerBlock;
import dev.astralindustries.orbit.StationRefuelerMenu;
import dev.astralindustries.orbit.CryogenicRefuelerBlock;
import net.minecraft.world.level.block.Block;
import dev.astralindustries.moon.LunarAlienEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.capabilities.*;
public final class Machines {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AstralIndustries.MOD_ID);
        private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AstralIndustries.MOD_ID);
    public static final DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<Integer>> BATTERY_ENERGY =
            COMPONENTS.registerComponentType("battery_energy", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    private static final DeferredRegister.Entities MOBILE_ENTITIES = DeferredRegister.createEntities(AstralIndustries.MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<BoardableRocketEntity>> BOARDABLE_ROCKET =
            MOBILE_ENTITIES.registerEntityType("boardable_rocket", BoardableRocketEntity::new, MobCategory.MISC,
                    builder -> builder.sized(0.95F, 2.75F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<LunarAlienEntity>> LUNAR_ALIEN =
            MOBILE_ENTITIES.registerEntityType("lunar_alien", LunarAlienEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.8F, 1.5F).clientTrackingRange(8));
    public static final DeferredBlock<dev.astralindustries.orbit.OrbitalPanelBlock> ORBITAL_SOLAR_PANEL =
            BLOCKS.registerBlock("orbital_solar_panel", dev.astralindustries.orbit.OrbitalPanelBlock::new, p -> p.strength(2.0f).noOcclusion());
    public static final DeferredBlock<MachineBlock> GENERATOR = BLOCKS.registerBlock("coal_generator", GeneratorBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> DARK_ENERGY_BATTERY = BLOCKS.registerBlock("dark_energy_battery", BatteryBlock::new,
            p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> BATTERY = BLOCKS.registerBlock("energy_battery", BatteryBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.moon.BunkerDoorBlock> BUNKER_DOOR = BLOCKS.registerBlock("bunker_door", dev.astralindustries.moon.BunkerDoorBlock::new,
            p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.moon.BunkerTerminalBlock> BUNKER_TERMINAL = BLOCKS.registerBlock("bunker_terminal", dev.astralindustries.moon.BunkerTerminalBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().lightLevel(state -> 7));
    public static final DeferredBlock<MachineBlock> PRESS = BLOCKS.registerBlock("industrial_press", PressBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> ALLOY_SMELTER = BLOCKS.registerBlock("alloy_smelter", SmelterBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> AEROSPACE_FORGE = BLOCKS.registerBlock("aerospace_forge", ForgeBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> OXYGENATOR = BLOCKS.registerBlock("oxygenator", LifeSupportBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> PRESSURE_CONTROLLER = BLOCKS.registerBlock("pressure_controller", LifeSupportBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.europa.AirlockPanelBlock> AIRLOCK_PANEL = BLOCKS.registerBlock(
            "airlock_panel", dev.astralindustries.europa.AirlockPanelBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.AirlockDoorBlock> AIRLOCK_DOOR_WEST = BLOCKS.registerBlock(
            "airlock_door_west", dev.astralindustries.europa.AirlockDoorBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.AirlockDoorBlock> AIRLOCK_DOOR_EAST = BLOCKS.registerBlock(
            "airlock_door_east", dev.astralindustries.europa.AirlockDoorBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.AirlockHatchBlock> AIRLOCK_HATCH = BLOCKS.registerBlock(
            "airlock_hatch", dev.astralindustries.europa.AirlockHatchBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.europa.ObservatoryShelterBlock> OBSERVATORY_SHELTER = BLOCKS.registerBlock(
            "observatory_shelter", dev.astralindustries.europa.ObservatoryShelterBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.MinePanelBlock> MINE_PANEL = BLOCKS.registerBlock(
            "mine_panel", dev.astralindustries.europa.MinePanelBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops().lightLevel(s -> 7));
    public static final DeferredBlock<dev.astralindustries.europa.CryoAnalyzerBlock> CRYO_ANALYZER = BLOCKS.registerBlock(
            "cryo_analyzer", dev.astralindustries.europa.CryoAnalyzerBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().lightLevel(s -> 7));
    public static final DeferredBlock<dev.astralindustries.europa.ManualOxygenBlock> MANUAL_OXYGEN = BLOCKS.registerBlock(
            "manual_oxygen", dev.astralindustries.europa.ManualOxygenBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.StationPortBlock> STATION_PORT = BLOCKS.registerBlock(
            "station_port", dev.astralindustries.europa.StationPortBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.ManualDoorBlock> MANUAL_DOOR = BLOCKS.registerBlock(
            "manual_door", dev.astralindustries.europa.ManualDoorBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.europa.TowerBraceBlock> TOWER_BRACE = BLOCKS.registerBlock(
            "mine_tower_brace", dev.astralindustries.europa.TowerBraceBlock::new, p -> p.strength(2.0f).noOcclusion().noCollision());
    public static final DeferredBlock<dev.astralindustries.europa.LabAirlockPanelBlock> LAB_AIRLOCK_PANEL = BLOCKS.registerBlock(
            "lab_airlock_panel", dev.astralindustries.europa.LabAirlockPanelBlock::new, p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.LabHatchBlock> LAB_HATCH = BLOCKS.registerBlock(
            "lab_hatch", dev.astralindustries.europa.LabHatchBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.europa.LabBarrierDoorBlock> LAB_BARRIER_DOOR = BLOCKS.registerBlock(
            "lab_barrier_door", dev.astralindustries.europa.LabBarrierDoorBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.LabConsoleBlock> LAB_CONSOLE = BLOCKS.registerBlock(
            "lab_console", dev.astralindustries.europa.LabConsoleBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().lightLevel(s -> 7));
    public static final DeferredBlock<Block> HYDROTHERMAL_VENT = BLOCKS.registerSimpleBlock(
            "hydrothermal_vent", p -> p.strength(3.0f).requiresCorrectToolForDrops().lightLevel(s -> 5));
    public static final DeferredBlock<Block> HYDROTHERMAL_SULFIDE = BLOCKS.registerSimpleBlock(
            "hydrothermal_sulfide", p -> p.strength(3.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CRYOLITE_ORE = BLOCKS.registerSimpleBlock(
            "cryolite_ore", p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<MachineBlock> ORBITAL_RECEIVER = BLOCKS.registerBlock("orbital_receiver", ReceiverBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> DYSON_RECEIVER = BLOCKS.registerBlock("dyson_receiver", ReceiverBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> DARK_ENERGY_RECEIVER = BLOCKS.registerBlock("dark_energy_receiver", AdvancedProcessBlock::new,
            p -> p.strength(4.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> ANTIMATTER_SYNTHESIZER = BLOCKS.registerBlock("antimatter_synthesizer", AdvancedProcessBlock::new,
            p -> p.strength(4.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> ORBITAL_REFINER = BLOCKS.registerBlock("orbital_refiner", AdvancedProcessBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> OIL_PUMP = BLOCKS.registerBlock("oil_pump", PumpBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MachineBlock> OIL_REFINERY = BLOCKS.registerBlock("oil_refinery", RefineryBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<Block> OIL_RESERVOIR = BLOCKS.registerSimpleBlock("oil_reservoir",
            p -> p.strength(2.5f, 6.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<MiningDroneBlock> MINING_DRONE = BLOCKS.registerBlock("mining_drone", MiningDroneBlock::new,
            p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.orbit.RadioObservatoryBlock> RADIO_OBSERVATORY = BLOCKS.registerBlock("radio_observatory", dev.astralindustries.orbit.RadioObservatoryBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<dev.astralindustries.orbit.OrbitalObservatoryBlock> ORBITAL_OBSERVATORY = BLOCKS.registerBlock("orbital_observatory", dev.astralindustries.orbit.OrbitalObservatoryBlock::new,
            p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<PlanetaryControllerBlock> PLANETARY_CONTROLLER = BLOCKS.registerBlock(
            "planetary_controller", PlanetaryControllerBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<DysonControllerBlock> DYSON_CONTROLLER = BLOCKS.registerBlock("dyson_controller", DysonControllerBlock::new, p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<InterferometerBlock> HORIZON_INTERFEROMETER = BLOCKS.registerBlock(
            "horizon_interferometer", InterferometerBlock::new,
            p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineEntity>> ENTITY = ENTITIES.register("machine",
            () -> new BlockEntityType<>(MachineEntity::new, GENERATOR.get(), BATTERY.get(), DARK_ENERGY_BATTERY.get(), PRESS.get(), ALLOY_SMELTER.get(),
                    OXYGENATOR.get(), PRESSURE_CONTROLLER.get(), ORBITAL_RECEIVER.get(), DYSON_RECEIVER.get(), ANTIMATTER_SYNTHESIZER.get(), DARK_ENERGY_RECEIVER.get(), ORBITAL_REFINER.get(), OIL_PUMP.get(), OIL_REFINERY.get(), AEROSPACE_FORGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MiningDroneEntity>> DRONE_ENTITY = ENTITIES.register("mining_drone",
            () -> new BlockEntityType<>(MiningDroneEntity::new, MINING_DRONE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.orbit.RadioObservatoryEntity>> RADIO_OBSERVATORY_ENTITY = ENTITIES.register("radio_observatory",
            () -> new BlockEntityType<>(dev.astralindustries.orbit.RadioObservatoryEntity::new, RADIO_OBSERVATORY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.orbit.OrbitalObservatoryEntity>> ORBITAL_OBSERVATORY_ENTITY = ENTITIES.register("orbital_observatory",
            () -> new BlockEntityType<>(dev.astralindustries.orbit.OrbitalObservatoryEntity::new, ORBITAL_OBSERVATORY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.AirlockPanelEntity>> AIRLOCK_PANEL_ENTITY =
            ENTITIES.register("airlock_panel",
                    () -> new BlockEntityType<>(dev.astralindustries.europa.AirlockPanelEntity::new, AIRLOCK_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.ObservatoryShelterBlock.ShelterEntity>> OBSERVATORY_SHELTER_ENTITY =
            ENTITIES.register("observatory_shelter",
                    () -> new BlockEntityType<>(dev.astralindustries.europa.ObservatoryShelterBlock.ShelterEntity::new, OBSERVATORY_SHELTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.MinePanelEntity>> MINE_PANEL_ENTITY =
            ENTITIES.register("mine_panel", () -> new BlockEntityType<>(dev.astralindustries.europa.MinePanelEntity::new, MINE_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.CryoAnalyzerBlock.CryoAnalyzerEntity>> CRYO_ANALYZER_ENTITY =
            ENTITIES.register("cryo_analyzer", () -> new BlockEntityType<>(dev.astralindustries.europa.CryoAnalyzerBlock.CryoAnalyzerEntity::new, CRYO_ANALYZER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.StationPortBlock.StationPortEntity>> STATION_PORT_ENTITY =
            ENTITIES.register("station_port", () -> new BlockEntityType<>(dev.astralindustries.europa.StationPortBlock.StationPortEntity::new, STATION_PORT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.LabAirlockPanelEntity>> LAB_AIRLOCK_PANEL_ENTITY =
            ENTITIES.register("lab_airlock_panel",
                    () -> new BlockEntityType<>(dev.astralindustries.europa.LabAirlockPanelEntity::new, LAB_AIRLOCK_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.astralindustries.europa.LabConsoleBlock.LabConsoleEntity>> LAB_CONSOLE_ENTITY =
            ENTITIES.register("lab_console", () -> new BlockEntityType<>(dev.astralindustries.europa.LabConsoleBlock.LabConsoleEntity::new, LAB_CONSOLE.get()));
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AstralIndustries.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<MachineMenu>> MENU =
            MENUS.register("machine", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(MachineMenu::new));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> CABLE =
            BLOCKS.registerBlock("energy_cable_mk1", CableBlock::new,
                    p -> p.strength(1.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<MissionControlBlock> MISSION_CONTROL =
            BLOCKS.registerBlock("mission_control", MissionControlBlock::new,
                    p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<CargoLaunchControlBlock> CARGO_LAUNCH_CONTROL =
            BLOCKS.registerBlock("cargo_launch_control", CargoLaunchControlBlock::new,
                    p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<MenuType<?>, MenuType<CargoLaunchMenu>> CARGO_LAUNCH_MENU =
            MENUS.register("cargo_launch_control", () -> new MenuType<>(CargoLaunchMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredBlock<LaunchFuelModuleBlock> LAUNCH_FUEL_MODULE =
            BLOCKS.registerBlock("launch_fuel_module", LaunchFuelModuleBlock::new,
                    p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LaunchFuelModuleEntity>> LAUNCH_FUEL_MODULE_ENTITY =
            ENTITIES.register("launch_fuel_module", () -> new BlockEntityType<>(LaunchFuelModuleEntity::new, LAUNCH_FUEL_MODULE.get()));
    public static final DeferredBlock<RocketAssemblyBlock> ROCKET_ASSEMBLY_BENCH =
            BLOCKS.registerBlock("rocket_assembly_bench", RocketAssemblyBlock::new,
                    p -> p.strength(3.5f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<RocketLaunchPadBlock> ROCKET_LAUNCH_PAD =
            BLOCKS.registerBlock("rocket_launch_pad", RocketLaunchPadBlock::new,
                    p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MOONSTONE =
            BLOCKS.registerBlock("moonstone", net.minecraft.world.level.block.Block::new,
                    p -> p.strength(2.5f, 6.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<CryogenicRefuelerBlock> CRYOGENIC_REFUELER =
            BLOCKS.registerBlock("cryogenic_refueler", CryogenicRefuelerBlock::new,
                    p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> ASTERITE_ORE =
            BLOCKS.registerSimpleBlock("asterite_ore", p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> EUROPA_SALT_ORE =
            BLOCKS.registerSimpleBlock("europa_salt_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> PROXIMA_CRYSTAL_ORE = BLOCKS.registerSimpleBlock("proxima_crystal_ore",
            p -> p.strength(4.0f, 6.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TRITON_CRYSTAL_ORE =
            BLOCKS.registerSimpleBlock("triton_crystal_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TRITON_GLACIAL_ICE =
            BLOCKS.registerSimpleBlock("triton_glacial_ice", p -> p.strength(2.8f, 2.8f).friction(0.989f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> TITAN_COMPOUND_ORE =
            BLOCKS.registerSimpleBlock("titan_compound_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<StationRefuelerBlock> STATION_REFUELER =
            BLOCKS.registerBlock("station_refueler", StationRefuelerBlock::new,
                    p -> p.strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MARTIAN_HEMATITE_ORE =
            BLOCKS.registerSimpleBlock("martian_hematite_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MARTIAN_CRYSTAL_ORE =
            BLOCKS.registerSimpleBlock("martian_crystal_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> MARTIAN_SILICA_ORE =
            BLOCKS.registerSimpleBlock("martian_silica_ore", p -> p.strength(3.5f).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> MARTIAN_TITANIUM_ORE =
            BLOCKS.registerSimpleBlock("martian_titanium_ore", p -> p.strength(4.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<dev.astralindustries.europa.EuropaIceBlock> EUROPA_ICE =
            BLOCKS.registerBlock("europa_ice", dev.astralindustries.europa.EuropaIceBlock::new,
                    p -> p.strength(2.0f).friction(0.98f).requiresCorrectToolForDrops());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> LUNAR_IRON_ORE =
            BLOCKS.registerBlock("lunar_iron_ore", net.minecraft.world.level.block.Block::new,
                    p -> p.strength(3.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> LUNAR_ILMENITE_ORE =
            BLOCKS.registerBlock("lunar_ilmenite_ore", net.minecraft.world.level.block.Block::new,
                    p -> p.strength(3.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> LUNAR_CRYSTAL_ORE =
            BLOCKS.registerBlock("lunar_crystal_ore", net.minecraft.world.level.block.Block::new,
                    p -> p.strength(3.0f).requiresCorrectToolForDrops());
    public static final DeferredBlock<net.minecraft.world.level.block.Block> LUNAR_ICE_ORE =
            BLOCKS.registerBlock("lunar_ice_ore", net.minecraft.world.level.block.Block::new,
                    p -> p.strength(3.0f).requiresCorrectToolForDrops());
    public static final DeferredHolder<MenuType<?>, MenuType<LaunchFuelMenu>> LAUNCH_FUEL_MENU =
            MENUS.register("launch_fuel_module", () -> new MenuType<>(LaunchFuelMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<StationRefuelerMenu>> STATION_REFUELER_MENU =
            MENUS.register("station_refueler", () -> new MenuType<>(StationRefuelerMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<FlightMapMenu>> FLIGHT_MAP_MENU =
            MENUS.register("flight_map", () -> new MenuType<>(FlightMapMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<RocketAssemblyMenu>> ROCKET_ASSEMBLY_MENU =
            MENUS.register("rocket_assembly_bench", () -> new MenuType<>(RocketAssemblyMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<PlanetaryControllerMenu>> PLANETARY_CONTROLLER_MENU =
            MENUS.register("planetary_controller", () -> new MenuType<>(PlanetaryControllerMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<PlanetaryControllerMenu>> DYSON_CONTROLLER_MENU = MENUS.register("dyson_controller", () -> new MenuType<>((id, inv) -> new PlanetaryControllerMenu(id, inv, true), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<InterferometerMenu>> HORIZON_INTERFEROMETER_MENU =
            MENUS.register("horizon_interferometer", () -> new MenuType<>(InterferometerMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<dev.astralindustries.orbit.CelestialDiscoveryMenu>> CELESTIAL_DISCOVERY_MENU =
            MENUS.register("celestial_discovery", () -> new MenuType<>(dev.astralindustries.orbit.CelestialDiscoveryMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ENTITIES.register(bus); MENUS.register(bus); MOBILE_ENTITIES.register(bus); COMPONENTS.register(bus);
        AstralContent.ITEMS.registerSimpleBlockItem(ORBITAL_SOLAR_PANEL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(GENERATOR, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(BATTERY, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(BUNKER_DOOR, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(BUNKER_TERMINAL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(DARK_ENERGY_BATTERY, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(PRESS, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ALLOY_SMELTER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(AEROSPACE_FORGE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(OXYGENATOR, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(PRESSURE_CONTROLLER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(AIRLOCK_PANEL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(AIRLOCK_DOOR_WEST, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(AIRLOCK_DOOR_EAST, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(AIRLOCK_HATCH, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(OBSERVATORY_SHELTER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MINE_PANEL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(CRYO_ANALYZER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MANUAL_OXYGEN, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(STATION_PORT, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MANUAL_DOOR, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(TOWER_BRACE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LAB_AIRLOCK_PANEL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LAB_HATCH, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LAB_BARRIER_DOOR, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LAB_CONSOLE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(HYDROTHERMAL_VENT, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(HYDROTHERMAL_SULFIDE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(CRYOLITE_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ORBITAL_RECEIVER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(DYSON_RECEIVER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ORBITAL_REFINER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ANTIMATTER_SYNTHESIZER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(DARK_ENERGY_RECEIVER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(OIL_PUMP, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(OIL_REFINERY, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(CABLE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ROCKET_ASSEMBLY_BENCH, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LAUNCH_FUEL_MODULE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(CARGO_LAUNCH_CONTROL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MISSION_CONTROL, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ROCKET_LAUNCH_PAD, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(PLANETARY_CONTROLLER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(DYSON_CONTROLLER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(HORIZON_INTERFEROMETER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MOONSTONE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(STATION_REFUELER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(CRYOGENIC_REFUELER, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(ASTERITE_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(EUROPA_SALT_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(TITAN_COMPOUND_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(TRITON_CRYSTAL_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(PROXIMA_CRYSTAL_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MARTIAN_HEMATITE_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MARTIAN_CRYSTAL_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MARTIAN_SILICA_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(MARTIAN_TITANIUM_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(EUROPA_ICE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LUNAR_IRON_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LUNAR_ILMENITE_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LUNAR_CRYSTAL_ORE, p -> p);
        AstralContent.ITEMS.registerSimpleBlockItem(LUNAR_ICE_ORE, p -> p);
        AstralContent.ITEMS.registerItem("mining_drone", p -> new MiningDroneItem(MINING_DRONE.get(), p), p -> p.stacksTo(16));
        AstralContent.ITEMS.registerSimpleBlockItem(RADIO_OBSERVATORY, p -> p);
        AstralContent.ITEMS.registerItem("orbital_observatory", p -> new dev.astralindustries.orbit.OrbitalObservatoryItem(ORBITAL_OBSERVATORY.get(), p.useBlockDescriptionPrefix()), p -> p);
        bus.addListener(Machines::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, LAUNCH_FUEL_MODULE_ENTITY.get(),
                (module, side) -> side == module.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)
                        ? null : module.fluidInput());
        event.registerBlockEntity(Capabilities.Item.BLOCK, ENTITY.get(), (be, side) -> side == null ? null : new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(be.inventory(), side));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Item.BLOCK, DRONE_ENTITY.get(), (be, side) -> side == null ? null : new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(be.inventory(), side));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, DRONE_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, RADIO_OBSERVATORY_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ORBITAL_OBSERVATORY_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, CRYO_ANALYZER_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, STATION_PORT_ENTITY.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, LAB_CONSOLE_ENTITY.get(), (be, side) -> be.energy());
    }
}





