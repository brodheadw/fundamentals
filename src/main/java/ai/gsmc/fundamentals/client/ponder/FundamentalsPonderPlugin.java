package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class FundamentalsPonderPlugin implements PonderPlugin {

    @Override
    public String getModId() {
        return Fundamentals.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(Fundamentals.id("mixer_settler"))
                .addStoryBoard("mixer_settler", MixerSettlerScenes::battery)
                .addStoryBoard("separation_plant", SeparationPlantScenes::plant);
        helper.forComponents(Fundamentals.id("kiln_drum"), Fundamentals.id("kiln_hood"), Fundamentals.id("kiln_support"), Fundamentals.id("girth_gear"))
                .addStoryBoard("kiln", KilnScenes::kiln);
        helper.forComponents(Fundamentals.id("bloomery"))
                .addStoryBoard("bloomery", BloomeryScenes::bloomery);
        helper.forComponents(Fundamentals.id("fluid_bed_roaster"))
                .addStoryBoard("fluid_bed_roaster", FluidBedRoasterScenes::roaster);
        helper.forComponents(Fundamentals.id("catalyst_bed"), Fundamentals.id("absorption_tower"))
                .addStoryBoard("acid_plant", AcidPlantScenes::plant);
        helper.forComponents(Fundamentals.id("flotation_cell"))
                .addStoryBoard("flotation_cell", FlotationCellScenes::bank);
        helper.forComponents(Fundamentals.id("magnetomigration_cell"))
                .addStoryBoard("magnetomigration_cell", MagnetomigrationCellScenes::line);
        helper.forComponents(Fundamentals.id("plastic_fluid_tank"), Fundamentals.id("titanium_fluid_tank"), Fundamentals.id("titanium_pipe"),
                        Fundamentals.id("titanium_mechanical_pump"), Fundamentals.id("titanium_fluid_valve"))
                .addStoryBoard("acid_handling", AcidHandlingScenes::walls);
        helper.forComponents(Fundamentals.id("arc_furnace"), Fundamentals.id("arc_furnace_electrodes"))
                .addStoryBoard("arc_furnace", ArcFurnaceScenes::furnace);
        helper.forComponents(Fundamentals.id("pressurised_water_reactor"), Fundamentals.id("fuel_assembly"),
                        Fundamentals.id("silver_indium_cadmium_control_rod"), Fundamentals.id("boron_carbide_control_rod"),
                        Fundamentals.id("hafnium_control_rod"), Fundamentals.id("corium"))
                .addStoryBoard("pressurised_water_reactor", PressurisedWaterReactorScenes::reactor);
        helper.forComponents(Fundamentals.id("steam_turbine"))
                .addStoryBoard("steam_turbine", SteamTurbineScenes::turbine);
        helper.forComponents(Fundamentals.id("cooling_tower"))
                .addStoryBoard("cooling_tower", CoolingTowerScenes::tower);
        helper.forComponents(Fundamentals.id("spent_fuel_rod"), Fundamentals.id("cooled_spent_fuel"), Fundamentals.id("waste_canister"))
                .addStoryBoard("spent_fuel", SpentFuelScenes::pool);
        helper.forComponents(Fundamentals.id("panel_rack"), Fundamentals.id("solar_panel"), Fundamentals.id("photovoltaic_panel"))
                .addStoryBoard("solar_panel", SolarPanelScenes::panels);
        helper.forComponents(Fundamentals.id("tesla_coil"))
                .addStoryBoard("tesla_coil", TeslaCoilScenes::coil);
        helper.forComponents(Fundamentals.id("nmc_cell_bank"), Fundamentals.id("lfp_cell_bank"), Fundamentals.id("lead_acid_cell_bank"),
                        Fundamentals.id("supercapacitor_cell_bank"))
                .addStoryBoard("cell_bank", CellBankScenes::banks);
        helper.forComponents(Fundamentals.id("vanadium_flow_stack"))
                .addStoryBoard("vanadium_flow_stack", VanadiumFlowStackScenes::battery);
        helper.forComponents(Fundamentals.id("flywheel_store"))
                .addStoryBoard("flywheel_store", FlywheelStoreScenes::flywheel);
        helper.forComponents(Fundamentals.id("spirit_thermometer"), Fundamentals.id("mercury_thermometer"), Fundamentals.id("bimetallic_thermometer"), Fundamentals.id("type_k_thermocouple"), Fundamentals.id("type_s_thermocouple"))
                .addStoryBoard("thermometers", ThermometersScenes::thermometers);
        helper.forComponents(Fundamentals.id("mercury_barometer"), Fundamentals.id("fortin_barometer"), Fundamentals.id("barograph"), Fundamentals.id("hygrometer"), Fundamentals.id("weather_radar"), Fundamentals.id("field_mill"))
                .addStoryBoard("weather", WeatherScenes::weather);
        helper.forComponents(Fundamentals.id("dip_needle"), Fundamentals.id("gravimeter"), Fundamentals.id("muon_telescope"), Fundamentals.id("spectrometer"), Fundamentals.id("magnetometer"), Fundamentals.id("ground_radar"), Fundamentals.id("geiger_counter"))
                .addStoryBoard("prospecting", ProspectingScenes::prospecting);
        helper.forComponents(Fundamentals.id("seismograph"), Fundamentals.id("geophone"), Fundamentals.id("strike_plate"), Fundamentals.id("holotable"), Fundamentals.id("survey_record"))
                .addStoryBoard("seismic_survey", SeismicSurveyScenes::survey);
        helper.forComponents(Fundamentals.id("powder_keg"), Fundamentals.id("dynamite"), Fundamentals.id("tnt_charge"), Fundamentals.id("c4_charge"), Fundamentals.id("anfo_charge"), Fundamentals.id("gun_type_bomb"), Fundamentals.id("implosion_bomb"))
                .addStoryBoard("blasting", BlastingScenes::blasting);
        helper.forComponents(Fundamentals.id("copper_mesh"), Fundamentals.id("copper_mesh_pane"))
                .addStoryBoard("faraday_cage", FaradayCageScenes::cage);
        helper.forComponents(Fundamentals.id("blast_door"), Fundamentals.id("alarm_tube"))
                .addStoryBoard("blast_door", BlastDoorScenes::door);
    }
}
