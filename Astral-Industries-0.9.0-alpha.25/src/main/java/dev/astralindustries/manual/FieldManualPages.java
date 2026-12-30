package dev.astralindustries.manual;

import java.util.List;
import java.text.Normalizer;
import java.util.Locale;

public final class FieldManualPages {
    public record Page(int chapter, String id, List<String> items) {}
    public static final List<Page> ALL = List.of(
        new Page(0, "power", List.of("astral_industries:coal_generator", "astral_industries:energy_cable_mk1", "astral_industries:energy_battery")),
        new Page(0, "forge", List.of("astral_industries:aerospace_forge", "astral_industries:aerospace_steel", "minecraft:iron_ingot", "minecraft:coal")),
        new Page(0, "alloy", List.of("astral_industries:alloy_smelter", "astral_industries:structural_alloy", "astral_industries:industrial_press", "astral_industries:aerospace_plate", "astral_industries:structural_alloy_plate")),
        new Page(0, "components", List.of("astral_industries:basic_circuit", "astral_industries:energy_cell", "astral_industries:industrial_frame", "astral_industries:advanced_circuit")),
        new Page(1, "oil", List.of("astral_industries:oil_prospector", "astral_industries:oil_pump", "astral_industries:fluid_pipe", "astral_industries:fluid_tank", "astral_industries:oil_refinery")),
        new Page(1, "fuel", List.of("astral_industries:rocket_fuel", "astral_industries:launch_fuel_module", "astral_industries:rocket_launch_pad", "astral_industries:fluid_tank")),
        new Page(1, "rocket", List.of("astral_industries:rocket_assembly_bench", "astral_industries:rocket_cockpit", "astral_industries:rocket_engine", "astral_industries:rocket_tank", "astral_industries:modular_rocket")),
        new Page(1, "charts", List.of("astral_industries:radio_observatory", "astral_industries:navigation_data_moon", "astral_industries:lunar_chart", "astral_industries:orbital_observatory", "astral_industries:optical_telescope")),
        new Page(1, "flight", List.of("astral_industries:mission_control", "astral_industries:lunar_chart", "astral_industries:modular_rocket")),
        new Page(2, "survival", List.of("astral_industries:pressure_helmet", "astral_industries:pressure_chestplate", "astral_industries:oxygen_canister", "astral_industries:oxygenator", "astral_industries:pressure_controller")),
        
        new Page(2, "moon", List.of("astral_industries:lunar_ice", "astral_industries:lunar_crystal", "astral_industries:raw_ilmenite", "astral_industries:lunar_alloy_plate", "astral_industries:rocket_tier_2")),
        new Page(2, "mars", List.of("astral_industries:mars_chart", "astral_industries:martian_hematite", "astral_industries:martian_silica", "astral_industries:refined_martian_crystal", "astral_industries:rocket_tier_3")),
        new Page(2, "europa", List.of("astral_industries:europa_chart", "astral_industries:europa_salts", "astral_industries:cryolite", "astral_industries:pressurized_thermal_chestplate", "astral_industries:rocket_tier_4")),
        new Page(2, "titan", List.of("astral_industries:titan_chart", "astral_industries:titan_compound", "astral_industries:refined_titan_compound", "astral_industries:titan_polymer", "astral_industries:rocket_tier_5")),
        new Page(2, "triton", List.of("astral_industries:triton_chart", "astral_industries:triton_crystal", "astral_industries:asterite", "astral_industries:cryogenic_crystal", "astral_industries:interstellar_rocket")),
        new Page(2, "proxima", List.of("astral_industries:proxima_chart", "astral_industries:cryogenic_fuel", "astral_industries:cryogenic_refueler", "astral_industries:advanced_propulsion_core", "astral_industries:interstellar_rocket")),
        new Page(3, "cargo", List.of("astral_industries:cargo_launch_control", "astral_industries:cargo_rocket", "astral_industries:deep_space_cargo_rocket", "astral_industries:interstellar_cargo_rocket")),
        new Page(3, "station", List.of("astral_industries:station_expansion_kit", "astral_industries:planetary_station_kit", "astral_industries:station_storage_kit", "astral_industries:station_laboratory_kit", "astral_industries:station_refueler")),
        new Page(3, "survey", List.of("astral_industries:planetary_controller", "astral_industries:communication_satellite", "astral_industries:survey_satellite", "astral_industries:survey_satellite_tier_3", "astral_industries:lunar_rover")),
        new Page(3, "mining", List.of("astral_industries:mining_drone", "astral_industries:mining_drone_tier_2", "astral_industries:mining_drone_tier_3", "astral_industries:planetary_controller")),
        new Page(4, "solar", List.of("astral_industries:orbital_solar_collector", "astral_industries:orbital_receiver", "astral_industries:dyson_segment", "astral_industries:dyson_controller", "astral_industries:dyson_receiver")),
        new Page(4, "antimatter", List.of("astral_industries:orbital_refiner", "astral_industries:antimatter_synthesizer", "astral_industries:containment_capsule", "astral_industries:antimatter_capsule", "astral_industries:advanced_propulsion_core")),
        new Page(4, "dark", List.of("astral_industries:horizon_interferometer", "astral_industries:black_hole_collector", "astral_industries:black_hole_stabilizer", "astral_industries:dark_energy_receiver", "astral_industries:dark_energy_battery")),
        new Page(5, "eventide", List.of("astral_industries:interstellar_rocket", "astral_industries:oxygen_canister", "astral_industries:eventide_abyssal_mineral", "astral_industries:eventide_gravitational_crystal")),
        new Page(5, "assembly", List.of("astral_industries:aris_assembly_station", "astral_industries:aris_ai_core", "astral_industries:aris_robotic_chassis", "astral_industries:aris_autonomous_power_core", "astral_industries:aris_neural_memory_unit")),
        new Page(5, "aris1", List.of("astral_industries:aris_rest_station", "astral_industries:aris_control_station", "astral_industries:aris_fuel_management_module", "astral_industries:aris_flight_optimization_module")),
        new Page(5, "aris2", List.of("astral_industries:eventide_neural_fragment", "astral_industries:aris_agricultural_management_module", "astral_industries:aris_farm_station")),
        new Page(5, "aris3", List.of("astral_industries:eventide_navigation_fragment", "astral_industries:aris_mission_control_module", "astral_industries:cargo_launch_control")),
        new Page(5, "aris4", List.of("astral_industries:eventide_industrial_fragment", "astral_industries:aris_industrial_management_module", "astral_industries:industrial_press")),
        new Page(5, "aris5", List.of("astral_industries:eventide_energy_fragment", "astral_industries:aris_energy_management_module", "astral_industries:aris_resource_management_module", "astral_industries:aris_resource_station")),
        new Page(5, "after", List.of("astral_industries:eventide_abyssal_mineral", "astral_industries:eventide_gravitational_crystal", "astral_industries:survey_satellite_tier_3", "astral_industries:planetary_controller"))
    );
    public static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }
    private FieldManualPages() {}
}
