package dev.astralindustries.registry;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.RocketItem;
import dev.astralindustries.rocket.RocketProfile;
import dev.astralindustries.moon.OxygenCanisterItem;
import dev.astralindustries.orbit.LunarProspectorItem;
import dev.astralindustries.orbit.OrbitalSatelliteItem;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredHolder;
public final class AstralContent {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AstralIndustries.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AstralIndustries.MOD_ID);
    public static final DeferredItem<dev.astralindustries.manual.FieldManualItem> FIELD_MANUAL = ITEMS.registerItem("field_manual", dev.astralindustries.manual.FieldManualItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> AEROSPACE_STEEL = ITEMS.registerSimpleItem("aerospace_steel", p -> p);
    public static final DeferredItem<Item> AEROSPACE_PLATE = ITEMS.registerSimpleItem("aerospace_plate", p -> p);
    public static final DeferredItem<Item> STRUCTURAL_ALLOY = ITEMS.registerSimpleItem("structural_alloy", p -> p);
    public static final DeferredItem<Item> STRUCTURAL_ALLOY_PLATE = ITEMS.registerSimpleItem("structural_alloy_plate", p -> p);
    public static final DeferredItem<Item> BASIC_CIRCUIT = ITEMS.registerSimpleItem("basic_circuit", p -> p);
    public static final DeferredItem<Item> ADVANCED_CIRCUIT = ITEMS.registerSimpleItem("advanced_circuit", p -> p);
    public static final DeferredItem<Item> CARBON_FIBER = ITEMS.registerSimpleItem("carbon_fiber", p -> p);
    public static final DeferredItem<Item> EMPTY_OIL_CANISTER = ITEMS.registerSimpleItem("empty_oil_canister", p -> p);
    public static final DeferredItem<Item> TITAN_POLYMER = ITEMS.registerSimpleItem("titan_polymer", p -> p);
    public static final DeferredItem<Item> CRUDE_OIL = ITEMS.registerSimpleItem("crude_oil", p -> p);
    public static final DeferredItem<Item> REFINED_OIL = ITEMS.registerSimpleItem("refined_oil", p -> p);
    public static final DeferredItem<dev.astralindustries.industrial.OilProspectorItem> OIL_PROSPECTOR =
            ITEMS.registerItem("oil_prospector", dev.astralindustries.industrial.OilProspectorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> ROCKET_FUEL = ITEMS.registerSimpleItem("rocket_fuel", p -> p);
    public static final DeferredItem<Item> THERMAL_PLATE = ITEMS.registerSimpleItem("thermal_plate", p -> p);
    public static final DeferredItem<Item> NAVIGATION_CORE = ITEMS.registerSimpleItem("navigation_core", p -> p);
    public static final DeferredItem<Item> CALIBRATED_NAVIGATION_CORE = ITEMS.registerSimpleItem("calibrated_navigation_core", p -> p);
    public static final DeferredItem<Item> CONTAINMENT_CAPSULE = ITEMS.registerSimpleItem("containment_capsule", p -> p.stacksTo(16));
    public static final DeferredItem<Item> ANTIMATTER_CAPSULE = ITEMS.registerSimpleItem("antimatter_capsule", p -> p.stacksTo(16));
    public static final DeferredItem<Item> ADVANCED_PROPULSION_CORE = ITEMS.registerSimpleItem("advanced_propulsion_core", p -> p);
    public static final DeferredItem<Item> COMBUSTION_CHAMBER = ITEMS.registerSimpleItem("combustion_chamber", p -> p);
    public static final DeferredItem<Item> ENERGY_CELL = ITEMS.registerSimpleItem("energy_cell", p -> p);
    public static final DeferredItem<Item> INDUSTRIAL_FRAME = ITEMS.registerSimpleItem("industrial_frame", p -> p);
    public static final DeferredItem<Item> ROCKET_HULL = ITEMS.registerSimpleItem("rocket_hull", p -> p);
    public static final DeferredItem<Item> ROCKET_COCKPIT = ITEMS.registerSimpleItem("rocket_cockpit", p -> p);
    public static final DeferredItem<Item> ROCKET_TAIL = ITEMS.registerSimpleItem("rocket_tail", p -> p);
    public static final DeferredItem<Item> ROCKET_ENGINE = ITEMS.registerSimpleItem("rocket_engine", p -> p);
    public static final DeferredItem<Item> ROCKET_TANK = ITEMS.registerSimpleItem("rocket_tank", p -> p);
    public static final DeferredItem<RocketItem> MODULAR_ROCKET =
            ITEMS.registerItem("modular_rocket", RocketItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<RocketItem> ROCKET_TIER_2 = rocket("rocket_tier_2", RocketProfile.TIER_2);
    public static final DeferredItem<RocketItem> ROCKET_TIER_3 = rocket("rocket_tier_3", RocketProfile.TIER_3);
    public static final DeferredItem<RocketItem> ROCKET_TIER_4 = rocket("rocket_tier_4", RocketProfile.TIER_4);
    public static final DeferredItem<RocketItem> ROCKET_TIER_5 = rocket("rocket_tier_5", RocketProfile.TIER_5);
    public static final DeferredItem<RocketItem> INTERSTELLAR_ROCKET = rocket("interstellar_rocket", RocketProfile.TIER_6);
    public static final DeferredItem<RocketItem> INTERSTELLAR_CARGO_ROCKET = rocket("interstellar_cargo_rocket", RocketProfile.INTERSTELLAR_CARGO);
    public static final DeferredItem<RocketItem> DEEP_SPACE_CARGO_ROCKET = rocket("deep_space_cargo_rocket", RocketProfile.DEEP_SPACE_CARGO);
    public static final DeferredItem<RocketItem> CARGO_ROCKET = rocket("cargo_rocket", RocketProfile.CARGO);
    public static final DeferredItem<Item> STATION_EXPANSION_KIT = remotePayload("station_expansion_kit");
    public static final DeferredItem<Item> PLANETARY_STATION_KIT = remotePayload("planetary_station_kit");
    public static final DeferredItem<dev.astralindustries.orbit.StationModuleKitItem> STATION_STORAGE_KIT =
            stationModule(dev.astralindustries.orbit.StationModule.STORAGE);
    public static final DeferredItem<dev.astralindustries.orbit.StationModuleKitItem> STATION_FUEL_KIT =
            stationModule(dev.astralindustries.orbit.StationModule.FUEL);
    public static final DeferredItem<dev.astralindustries.orbit.StationModuleKitItem> STATION_LABORATORY_KIT =
            stationModule(dev.astralindustries.orbit.StationModule.LABORATORY);

    private static DeferredItem<dev.astralindustries.orbit.StationModuleKitItem> stationModule(
            dev.astralindustries.orbit.StationModule module) {
        return ITEMS.registerItem("station_" + module.id() + "_kit",
                properties -> new dev.astralindustries.orbit.StationModuleKitItem(properties, module), p -> p.stacksTo(1));
    }
    public static final DeferredItem<Item> COMMUNICATION_SATELLITE = remotePayload("communication_satellite");
    public static final DeferredItem<Item> SURVEY_SATELLITE = remotePayload("survey_satellite");
    public static final DeferredItem<Item> SURVEY_SATELLITE_TIER_2 = remotePayload("survey_satellite_tier_2");
    public static final DeferredItem<Item> SURVEY_SATELLITE_TIER_3 = remotePayload("survey_satellite_tier_3");
    public static final DeferredItem<Item> SOLAR_COLLECTOR = remotePayload("orbital_solar_collector");
    public static final DeferredItem<Item> BLACK_HOLE_COLLECTOR = ITEMS.registerSimpleItem("black_hole_collector", p -> p.stacksTo(16));
    public static final DeferredItem<Item> BLACK_HOLE_STABILIZER = ITEMS.registerSimpleItem("black_hole_stabilizer", p -> p.stacksTo(16));
    public static final DeferredItem<Item> DYSON_SEGMENT = remotePayload("dyson_segment");
    public static final DeferredItem<Item> LUNAR_ROVER = ITEMS.registerSimpleItem("lunar_rover", p -> p.stacksTo(1));
    public static final DeferredItem<Item> LUNAR_ROVER_TIER_2 = remotePayload("lunar_rover_tier_2");
    public static final DeferredItem<Item> LUNAR_ROVER_TIER_3 = remotePayload("lunar_rover_tier_3");
    public static final DeferredItem<Item> MINING_DRONE_TIER_2 = remotePayload("mining_drone_tier_2");
    public static final DeferredItem<Item> MINING_DRONE_TIER_3 = remotePayload("mining_drone_tier_3");
    public static final DeferredItem<Item> OXYGEN_CANISTER = ITEMS.registerItem("oxygen_canister", OxygenCanisterItem::new,
            p -> p.stacksTo(16));
    public static final DeferredItem<Item> PRESSURE_MODULE = ITEMS.registerSimpleItem("pressure_module",
            p -> p.stacksTo(16));
    public static final DeferredItem<Item> CRYOLITE = ITEMS.registerSimpleItem("cryolite", p -> p);
    public static final DeferredItem<Item> CRYOGENIC_CRYSTAL = ITEMS.registerSimpleItem("cryogenic_crystal", p -> p);
    private static final ArmorMaterial PRESSURE_SUIT = pressureSuitMaterial();

    public static final DeferredItem<Item> PRESSURE_HELMET = ITEMS.registerSimpleItem("pressure_helmet",
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.HELMET).stacksTo(1));
    public static final DeferredItem<Item> PRESSURE_CHESTPLATE = ITEMS.registerSimpleItem("pressure_chestplate",
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.CHESTPLATE).stacksTo(1));
    public static final DeferredItem<Item> THERMAL_CHESTPLATE = ITEMS.registerSimpleItem("thermal_chestplate",
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.CHESTPLATE).stacksTo(1));
    public static final DeferredItem<Item> REINFORCED_PRESSURE_CHESTPLATE = ITEMS.registerItem("reinforced_pressure_chestplate", p -> new dev.astralindustries.moon.PressureChestplateItem(p, false),
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.CHESTPLATE).stacksTo(1));
    public static final DeferredItem<Item> PRESSURIZED_THERMAL_CHESTPLATE = ITEMS.registerItem("pressurized_thermal_chestplate", p -> new dev.astralindustries.moon.PressureChestplateItem(p, true),
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.CHESTPLATE).stacksTo(1));
    public static final DeferredItem<Item> PRESSURE_LEGGINGS = ITEMS.registerSimpleItem("pressure_leggings",
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.LEGGINGS).stacksTo(1));
    public static final DeferredItem<Item> PRESSURE_BOOTS = ITEMS.registerSimpleItem("pressure_boots",
            p -> p.humanoidArmor(PRESSURE_SUIT, ArmorType.BOOTS).stacksTo(1));

    private static ArmorMaterial pressureSuitMaterial() {
        ArmorMaterial base = ArmorMaterials.LEATHER;
        return new ArmorMaterial(base.durability(), base.defense(), base.enchantmentValue(), base.equipSound(),
                base.toughness(), base.knockbackResistance(), base.repairIngredient(),
                ResourceKey.create(EquipmentAssets.ROOT_ID,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "pressure_suit")));
    }

    public static final DeferredItem<Item> LUNAR_CRYSTAL = ITEMS.registerSimpleItem("lunar_crystal", p -> p);
    public static final DeferredItem<Item> LUNAR_ICE = ITEMS.registerSimpleItem("lunar_ice", p -> p);
    public static final DeferredItem<Item> LUNAR_ALLOY = ITEMS.registerSimpleItem("lunar_alloy", p -> p);
    public static final DeferredItem<Item> LUNAR_ALLOY_PLATE = ITEMS.registerSimpleItem("lunar_alloy_plate", p -> p);
    public static final DeferredItem<Item> RAW_ILMENITE = ITEMS.registerSimpleItem("raw_ilmenite", p -> p);
    public static final DeferredItem<Item> ILMENITE_INGOT = ITEMS.registerSimpleItem("ilmenite_ingot", p -> p);
    public static final DeferredItem<Item> ILMENITE_ALLOY_PLATE = ITEMS.registerSimpleItem("ilmenite_alloy_plate", p -> p);
    public static final DeferredItem<Item> NAV_DATA_MOON = ITEMS.registerSimpleItem("navigation_data_moon", p -> p);
    public static final DeferredItem<Item> NAV_DATA_MARS = ITEMS.registerSimpleItem("navigation_data_mars", p -> p);
    public static final DeferredItem<Item> NAV_DATA_EUROPA = ITEMS.registerSimpleItem("navigation_data_europa", p -> p);
    public static final DeferredItem<Item> NAV_DATA_TITAN = ITEMS.registerSimpleItem("navigation_data_titan", p -> p);
    public static final DeferredItem<Item> NAV_DATA_TRITON = ITEMS.registerSimpleItem("navigation_data_triton", p -> p);
    public static final DeferredItem<Item> NAV_DATA_PROXIMA = ITEMS.registerSimpleItem("navigation_data_proxima", p -> p);
    public static final DeferredItem<Item> LUNAR_CHART = ITEMS.registerSimpleItem("lunar_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> ORBITAL_CHART = ITEMS.registerSimpleItem("orbital_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> MARS_CHART = ITEMS.registerSimpleItem("mars_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> TRITON_CHART = ITEMS.registerSimpleItem("triton_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> PROXIMA_CHART = ITEMS.registerSimpleItem("proxima_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> ASTERITE = ITEMS.registerSimpleItem("asterite", p -> p);
    public static final DeferredItem<Item> TRITON_CRYSTAL = ITEMS.registerSimpleItem("triton_crystal", p -> p);
    public static final DeferredItem<Item> PROXIMA_CRYSTAL = ITEMS.registerSimpleItem("proxima_crystal", p -> p);
    public static final DeferredItem<Item> PROXIMA_STABILIZATION_COMPONENT = ITEMS.registerSimpleItem("proxima_stabilization_component", p -> p);
    public static final DeferredItem<Item> DARK_ENERGY_CELL = ITEMS.registerSimpleItem("dark_energy_cell", p -> p);
    public static final DeferredItem<Item> REFINED_TITAN_COMPOUND = ITEMS.registerSimpleItem("refined_titan_compound", p -> p);
    public static final DeferredItem<Item> TITAN_CHART = ITEMS.registerSimpleItem("titan_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> EUROPA_SALTS = ITEMS.registerSimpleItem("europa_salts", p -> p);
    public static final DeferredItem<Item> TITAN_COMPOUND = ITEMS.registerSimpleItem("titan_compound", p -> p);
    public static final DeferredItem<Item> ASSEMBLY_UPGRADE_II = ITEMS.registerSimpleItem("assembly_upgrade_ii", p -> p);
    public static final DeferredItem<Item> ASSEMBLY_UPGRADE_III = ITEMS.registerSimpleItem("assembly_upgrade_iii", p -> p);
    public static final DeferredItem<Item> CRYOGENIC_TANK = ITEMS.registerSimpleItem("cryogenic_tank", p -> p);
    public static final DeferredItem<Item> CRYOGENIC_FUEL = ITEMS.registerSimpleItem("cryogenic_fuel", p -> p);
    public static final DeferredItem<Item> EUROPA_CHART = ITEMS.registerSimpleItem("europa_chart", p -> p.stacksTo(1));
    public static final DeferredItem<Item> OPTICAL_TELESCOPE = ITEMS.registerItem("optical_telescope",
            dev.astralindustries.orbit.OpticalTelescopeItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> MARTIAN_CRYSTAL = ITEMS.registerSimpleItem("martian_crystal", p -> p);
    public static final DeferredItem<Item> REFINED_MARTIAN_CRYSTAL = ITEMS.registerSimpleItem("refined_martian_crystal", p -> p);
    public static final DeferredItem<Item> ORBITAL_NAVIGATION_CORE = ITEMS.registerSimpleItem("orbital_navigation_core", p -> p);
    public static final DeferredItem<Item> MARTIAN_HEMATITE = ITEMS.registerSimpleItem("martian_hematite", p -> p);
    public static final DeferredItem<Item> MARTIAN_SILICA = ITEMS.registerSimpleItem("martian_silica", p -> p);
    public static final DeferredItem<Item> MARTIAN_TITANIUM = ITEMS.registerSimpleItem("martian_titanium", p -> p);
    public static final DeferredItem<Item> ABRASION_MEMBRANE = ITEMS.registerSimpleItem("abrasion_membrane", p -> p);
    public static final DeferredItem<Item> CRYOLUME_SAMPLE = ITEMS.registerSimpleItem("cryolume_sample", p -> p.stacksTo(16));
    public static final DeferredItem<Item> ABYSSAL_MEMBRANE = ITEMS.registerSimpleItem("abyssal_membrane", p -> p);
    public static final DeferredItem<OrbitalSatelliteItem> ORBITAL_SATELLITE = ITEMS.registerItem("orbital_satellite", OrbitalSatelliteItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> ORBITAL_SATELLITE_TIER_2 = remotePayload("orbital_satellite_tier_2");
    public static final DeferredItem<Item> ORBITAL_SATELLITE_TIER_3 = remotePayload("orbital_satellite_tier_3");
    public static final DeferredItem<LunarProspectorItem> LUNAR_PROSPECTOR = ITEMS.registerItem("lunar_prospector", LunarProspectorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> LUNAR_SURVEY_DATA = ITEMS.registerSimpleItem("lunar_survey_data", p -> p);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.astral_industries"))
        .icon(() -> NAVIGATION_CORE.get().getDefaultInstance())
        .displayItems((parameters, output) -> {
            output.accept(FIELD_MANUAL.get());
            output.accept(AEROSPACE_STEEL.get());
            output.accept(AEROSPACE_PLATE.get()); output.accept(dev.astralindustries.aris.ArisContent.STATION_ITEM.get()); output.accept(dev.astralindustries.aris.ArisContent.REST_ITEM.get()); output.accept(dev.astralindustries.aris.ArisContent.CONTROL_ITEM.get()); output.accept(dev.astralindustries.aris.ArisContent.FUEL_MODULE.get()); output.accept(dev.astralindustries.aris.ArisContent.FLIGHT_MODULE.get());output.accept(dev.astralindustries.aris.ArisContent.AGRICULTURE_MODULE.get());output.accept(dev.astralindustries.aris.ArisContent.FARM_ITEM.get());output.accept(dev.astralindustries.eventide.EventideContent.NEURAL_FRAGMENT.get());output.accept(dev.astralindustries.eventide.EventideContent.NAVIGATION_FRAGMENT.get());output.accept(dev.astralindustries.aris.ArisContent.MISSION_MODULE.get());output.accept(dev.astralindustries.aris.ArisContent.INDUSTRIAL_MODULE.get());output.accept(dev.astralindustries.eventide.EventideContent.INDUSTRIAL_FRAGMENT.get());output.accept(dev.astralindustries.eventide.EventideContent.ENERGY_FRAGMENT.get());output.accept(dev.astralindustries.eventide.EventideContent.ABYSSAL_MINERAL.get());output.accept(dev.astralindustries.eventide.EventideContent.GRAVITATIONAL_CRYSTAL.get());output.accept(dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get());output.accept(dev.astralindustries.aris.ArisContent.RESOURCE_MODULE.get());output.accept(dev.astralindustries.aris.ArisContent.RESOURCE_ITEM.get());
            output.accept(STRUCTURAL_ALLOY.get());
            output.accept(STRUCTURAL_ALLOY_PLATE.get());
            output.accept(BASIC_CIRCUIT.get());
            output.accept(ADVANCED_CIRCUIT.get());
            output.accept(CARBON_FIBER.get());
            output.accept(EMPTY_OIL_CANISTER.get());
            output.accept(CRUDE_OIL.get());
            output.accept(TITAN_POLYMER.get());
            output.accept(REFINED_OIL.get());
            output.accept(OIL_PROSPECTOR.get());
            output.accept(ROCKET_FUEL.get());
            output.accept(Machines.OIL_PUMP.get());
            output.accept(Machines.OIL_REFINERY.get());
            output.accept(THERMAL_PLATE.get());
            output.accept(NAVIGATION_CORE.get());
            output.accept(CALIBRATED_NAVIGATION_CORE.get());
            output.accept(COMBUSTION_CHAMBER.get());
            output.accept(ENERGY_CELL.get());
            output.accept(INDUSTRIAL_FRAME.get());
            output.accept(ROCKET_HULL.get());
            output.accept(ROCKET_COCKPIT.get());
            output.accept(ROCKET_TAIL.get());
            output.accept(ROCKET_ENGINE.get());
            output.accept(ROCKET_TANK.get());
            output.accept(MODULAR_ROCKET.get());
            output.accept(ROCKET_TIER_2.get());
            output.accept(ROCKET_TIER_3.get());
            output.accept(ROCKET_TIER_4.get());
            output.accept(ROCKET_TIER_5.get());
            output.accept(INTERSTELLAR_ROCKET.get());
            output.accept(CARGO_ROCKET.get());
            output.accept(DEEP_SPACE_CARGO_ROCKET.get());
            output.accept(INTERSTELLAR_CARGO_ROCKET.get());
            output.accept(STATION_EXPANSION_KIT.get());
            output.accept(PLANETARY_STATION_KIT.get());
            output.accept(STATION_STORAGE_KIT.get());
            output.accept(STATION_FUEL_KIT.get());
            output.accept(STATION_LABORATORY_KIT.get());
            output.accept(COMMUNICATION_SATELLITE.get());
            output.accept(SURVEY_SATELLITE.get());
            output.accept(SURVEY_SATELLITE_TIER_2.get());
            output.accept(SURVEY_SATELLITE_TIER_3.get());
            output.accept(SOLAR_COLLECTOR.get());
            output.accept(DYSON_SEGMENT.get());
            output.accept(Machines.DYSON_RECEIVER.get());
            output.accept(LUNAR_ROVER.get());
            output.accept(LUNAR_ROVER_TIER_2.get());
            output.accept(LUNAR_ROVER_TIER_3.get());
            output.accept(Machines.PLANETARY_CONTROLLER.get());
            output.accept(Machines.DYSON_CONTROLLER.get());
            output.accept(Machines.HORIZON_INTERFEROMETER.get());
            output.accept(OXYGEN_CANISTER.get());
            output.accept(PRESSURE_MODULE.get());
            output.accept(CRYOLITE.get());
            output.accept(CRYOGENIC_CRYSTAL.get());
            output.accept(Machines.AIRLOCK_PANEL.get());
            output.accept(Machines.AIRLOCK_DOOR_WEST.get());
            output.accept(Machines.AIRLOCK_DOOR_EAST.get());
            output.accept(Machines.AIRLOCK_HATCH.get());
            output.accept(Machines.OBSERVATORY_SHELTER.get());
            output.accept(PRESSURE_HELMET.get());
            output.accept(PRESSURE_CHESTPLATE.get());
            output.accept(THERMAL_CHESTPLATE.get());
            output.accept(PRESSURIZED_THERMAL_CHESTPLATE.get());
            output.accept(REINFORCED_PRESSURE_CHESTPLATE.get());
            output.accept(PRESSURE_LEGGINGS.get());
            output.accept(PRESSURE_BOOTS.get());
            output.accept(LUNAR_CRYSTAL.get());
            output.accept(LUNAR_ICE.get());
            output.accept(LUNAR_ALLOY.get());
            output.accept(LUNAR_ALLOY_PLATE.get());
            output.accept(RAW_ILMENITE.get());
            output.accept(ILMENITE_INGOT.get());
            output.accept(ILMENITE_ALLOY_PLATE.get());
            output.accept(NAV_DATA_MOON.get());
            output.accept(NAV_DATA_MARS.get());
            output.accept(NAV_DATA_EUROPA.get());
            output.accept(NAV_DATA_TITAN.get());
            output.accept(NAV_DATA_TRITON.get());
            output.accept(NAV_DATA_PROXIMA.get());
            output.accept(LUNAR_CHART.get());
            output.accept(ORBITAL_CHART.get());
            output.accept(MARS_CHART.get());
            output.accept(EUROPA_CHART.get());
            output.accept(OPTICAL_TELESCOPE.get());
            output.accept(Machines.RADIO_OBSERVATORY.get());
            output.accept(Machines.ORBITAL_OBSERVATORY.get());
            output.accept(TITAN_CHART.get());
            output.accept(TRITON_CHART.get());
            output.accept(PROXIMA_CHART.get());
            output.accept(TRITON_CRYSTAL.get());
            output.accept(dev.astralindustries.industrial.TritonResources.FROZEN_NITROGEN.get());
            output.accept(dev.astralindustries.industrial.TritonResources.SUPERCONDUCTOR.get());
            output.accept(dev.astralindustries.industrial.TritonResources.COIL.get());
            output.accept(REFINED_TITAN_COMPOUND.get());
            output.accept(Machines.ASTERITE_ORE.get());
            output.accept(ASTERITE.get());
            output.accept(Machines.TRITON_CRYSTAL_ORE.get());
            output.accept(Machines.PROXIMA_CRYSTAL_ORE.get());
            output.accept(PROXIMA_CRYSTAL.get());
            output.accept(PROXIMA_STABILIZATION_COMPONENT.get());
            output.accept(BLACK_HOLE_COLLECTOR.get());
            output.accept(BLACK_HOLE_STABILIZER.get());
            output.accept(Machines.DARK_ENERGY_RECEIVER.get());
            output.accept(DARK_ENERGY_CELL.get());
            output.accept(EUROPA_SALTS.get());
            output.accept(TITAN_COMPOUND.get());
            output.accept(CRYOGENIC_TANK.get());
            output.accept(CRYOGENIC_FUEL.get());
            output.accept(Machines.CRYOGENIC_REFUELER.get());
            output.accept(Machines.EUROPA_SALT_ORE.get());
            output.accept(Machines.TITAN_COMPOUND_ORE.get());
            output.accept(MARTIAN_CRYSTAL.get());
            output.accept(REFINED_MARTIAN_CRYSTAL.get());
            output.accept(ORBITAL_NAVIGATION_CORE.get());
            output.accept(Machines.MARTIAN_CRYSTAL_ORE.get());
            output.accept(Machines.EUROPA_ICE.get());
            output.accept(Machines.ORBITAL_REFINER.get());
            output.accept(Machines.ANTIMATTER_SYNTHESIZER.get());
            output.accept(CONTAINMENT_CAPSULE.get());
            output.accept(ANTIMATTER_CAPSULE.get());
            output.accept(ADVANCED_PROPULSION_CORE.get());
            output.accept(MARTIAN_HEMATITE.get());
            output.accept(MARTIAN_SILICA.get());
            output.accept(MARTIAN_TITANIUM.get());
            output.accept(ABRASION_MEMBRANE.get());
            output.accept(CRYOLUME_SAMPLE.get());
            output.accept(ABYSSAL_MEMBRANE.get());
            output.accept(Machines.MARTIAN_SILICA_ORE.get());
            output.accept(Machines.MARTIAN_TITANIUM_ORE.get());
            output.accept(Machines.MARTIAN_HEMATITE_ORE.get());
            output.accept(Machines.STATION_REFUELER.get());
            output.accept(Machines.ORBITAL_RECEIVER.get());
            output.accept(ORBITAL_SATELLITE.get());
            output.accept(ORBITAL_SATELLITE_TIER_2.get());
            output.accept(ORBITAL_SATELLITE_TIER_3.get());
            output.accept(LUNAR_PROSPECTOR.get());
            output.accept(LUNAR_SURVEY_DATA.get());
            output.accept(Machines.GENERATOR.get());
            output.accept(Machines.BATTERY.get());
            output.accept(Machines.BUNKER_DOOR.get());
            output.accept(Machines.BUNKER_TERMINAL.get());
            output.accept(Machines.DARK_ENERGY_BATTERY.get());
            output.accept(Machines.PRESS.get());
            output.accept(Machines.ALLOY_SMELTER.get());
            output.accept(Machines.AEROSPACE_FORGE.get());
            output.accept(Machines.OXYGENATOR.get());
            output.accept(Machines.PRESSURE_CONTROLLER.get());
            output.accept(Machines.ROCKET_ASSEMBLY_BENCH.get());
            output.accept(ASSEMBLY_UPGRADE_II.get());
            output.accept(ASSEMBLY_UPGRADE_III.get());
            output.accept(Machines.LAUNCH_FUEL_MODULE.get());
            output.accept(Machines.ROCKET_LAUNCH_PAD.get());
            output.accept(Machines.CARGO_LAUNCH_CONTROL.get());
            output.accept(Machines.MISSION_CONTROL.get());
            output.accept(Machines.MOONSTONE.get());
            output.accept(Machines.CABLE.get());
            output.accept(Machines.LUNAR_ILMENITE_ORE.get());
            output.accept(Machines.LUNAR_IRON_ORE.get());
            output.accept(Machines.LUNAR_CRYSTAL_ORE.get());
            output.accept(Machines.LUNAR_ICE_ORE.get());
            output.accept(Machines.MINING_DRONE.get());
            output.accept(MINING_DRONE_TIER_2.get());
            output.accept(MINING_DRONE_TIER_3.get());
            for (var species : dev.astralindustries.fauna.PlanetSpecies.values()) {
                output.accept(dev.astralindustries.fauna.PlanetFauna.egg(species));
            }
        }).build());
    public static void register(IEventBus bus) { Machines.register(bus); ITEMS.register(bus); TABS.register(bus); }

    private static DeferredItem<RocketItem> rocket(String id, RocketProfile profile) {
        return ITEMS.registerItem(id, properties -> new RocketItem(properties, profile), p -> p.stacksTo(1));
    }

    private static DeferredItem<Item> remotePayload(String id) {
        return ITEMS.registerSimpleItem(id, properties -> properties.stacksTo(1));
    }
    private AstralContent() {}
}

