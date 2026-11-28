#!/usr/bin/env python3
"""The fission plant of 0.38: names, readouts and recipes for the reactor, the turbine-generator, the cooling tower, the fuel
assemblies and the control rods. Meshes, textures and the plants' cells are paint_fission.py's."""
from common import DATA, read_lang, result, write, write_lang

RECIPES = DATA / "recipe/fission"
MECH = {"type": "create:mechanical_crafting", "accept_mirrored": True, "category": "misc", "show_notification": True}

BLOCKS = {"pressurised_water_reactor": "Pressurised Water Reactor", "steam_turbine": "Steam Turbine-Generator",
          "cooling_tower": "Natural-Draft Cooling Tower", "plant_part": "Plant", "plant_shell": "Cooling Tower Shell", "corium": "Corium"}
ITEMS = {"fuel_assembly": "Fuel Assembly", "silver_indium_cadmium_control_rod": "Ag-In-Cd Control Rod Cluster",
         "boron_carbide_control_rod": "Boron Carbide Control Rod Cluster", "hafnium_control_rod": "Hafnium Control Rod Cluster",
         "pressurised_water_reactor": "Pressurised Water Reactor", "steam_turbine": "Steam Turbine-Generator",
         "cooling_tower": "Natural-Draft Cooling Tower"}
LANG = {
    "tooltip.fundamentals.pressurised_water_reactor": "A 75 MW(t) primary circuit in kit form: vessel, steam generator, pressuriser and coolant pump. Load control rods before fuel.",
    "tooltip.fundamentals.steam_turbine": "A 24 MW(e) turbine-generator over its condenser, at 690 V on The Factory's grid. Stands on the shaft's line, three blocks up.",
    "tooltip.fundamentals.cooling_tower": "36 m high, 28 m across: cools 1,200 kg of circulating water a second by 10 K, losing about 2 % of it",
    "tooltip.fundamentals.fuel_assembly": "A half-height 17x17 assembly of UO2 pellets in Zircaloy: 3 MW(t) in a full core, four and a half game days at full power",
    "tooltip.fundamentals.fuel_assembly.burnup": "%s%% burnt",
    "tooltip.fundamentals.control_rod": "Worth %s pcm fully inserted",
    "message.fundamentals.plant_blocked": "No room: something is in the way at %s %s %s",
    "message.fundamentals.reactor.at_power": "The reactor must be shut down to load or unload it",
    "message.fundamentals.reactor.full": "No room in the core for that",
    "goggles.fundamentals.readout.status.reactor_damaged": "core damaged, its cladding failed",
    "goggles.fundamentals.readout.status.reactor_tripped": "tripped: %s",
    "goggles.fundamentals.readout.status.reactor_empty": "no fuel",
    "goggles.fundamentals.readout.status.reactor_at_power": "at power",
    "goggles.fundamentals.readout.status.reactor_critical": "critical",
    "goggles.fundamentals.readout.status.reactor_subcritical": "subcritical",
    "goggles.fundamentals.reactor.trip.none": "",
    "goggles.fundamentals.reactor.trip.manual": "by hand",
    "goggles.fundamentals.reactor.trip.high_flux": "high neutron flux",
    "goggles.fundamentals.reactor.trip.high_temperature": "high hot-leg temperature",
    "goggles.fundamentals.reactor.trip.low_flow": "low coolant flow",
    "goggles.fundamentals.reactor.trip.high_pressure": "high pressuriser pressure",
    "goggles.fundamentals.reactor.trip.core_damage": "core damage",
    "goggles.fundamentals.readout.reactor_power": "Thermal",
    "goggles.fundamentals.readout.reactor_rods": "Rods out",
    "goggles.fundamentals.readout.reactor_temperature": "Hot leg",
    "goggles.fundamentals.readout.reactor_flow": "Flow",
    "goggles.fundamentals.readout.reactor_steam": "Steam",
    "goggles.fundamentals.reactor.power": "%s of %s MW, %s MW of it decay heat",
    "goggles.fundamentals.reactor.reactivity": "Reactivity %s pcm (%s $), xenon %s pcm",
    "goggles.fundamentals.reactor.rods": "step %s of 228 in, set to %s of 15 out, %s clusters",
    "goggles.fundamentals.reactor.temperatures": "%s °C, cold leg %s, fuel %s, %s bar",
    "goggles.fundamentals.reactor.flow": "%s kg/s (%s%%), %s t of coolant",
    "goggles.fundamentals.reactor.steam": "%s kg/s; %s mB feedwater, %s mB steam",
    "goggles.fundamentals.reactor.fuel": "%s of %s assemblies, %s%% burnt on average",
    "goggles.fundamentals.reactor.vented": "Ventilated through a stack, its filters in the way of a release",
    "goggles.fundamentals.reactor.unvented": "No vent stack within 16 blocks: a release would come out at the ground",
    "goggles.fundamentals.readout.needs.reactor_pump_power": "The coolant pump needs 215 kW at 690 V; the loop circulates only by itself",
    "goggles.fundamentals.readout.needs.reactor_no_rods": "No control rods: nothing can shut it down",
    "goggles.fundamentals.readout.needs.reactor_feedwater": "The steam generator needs fresh water at its feedwater nozzle",
    "goggles.fundamentals.readout.status.turbine_tripped": "tripped on low vacuum",
    "goggles.fundamentals.readout.status.turbine_generating": "generating",
    "goggles.fundamentals.readout.status.turbine_no_load": "turning, no load",
    "goggles.fundamentals.readout.status.turbine_no_steam": "no steam",
    "goggles.fundamentals.readout.turbine_output": "Output",
    "goggles.fundamentals.readout.turbine_steam": "Steam",
    "goggles.fundamentals.readout.turbine_condenser": "Condenser",
    "goggles.fundamentals.turbine.output": "%s MW of %s MW the steam allows, %s V",
    "goggles.fundamentals.turbine.steam": "%s kg/s; %s mB at the valves",
    "goggles.fundamentals.turbine.condenser": "%s kPa, %s °C; cycle %s%%",
    "goggles.fundamentals.turbine.water": "Circulating water %s kg/s; %s mB in, %s mB out; hotwell %s mB",
    "goggles.fundamentals.readout.needs.turbine_circulating_water": "The condenser needs cold circulating water: its pressure is rising",
    "goggles.fundamentals.readout.needs.turbine_circulating_return": "The condenser's warm water has nowhere to go",
    "goggles.fundamentals.readout.needs.turbine_hotwell": "The hotwell is full: pump its condensate back to the steam generator",
    "goggles.fundamentals.readout.status.tower_cooling": "cooling",
    "goggles.fundamentals.readout.status.tower_idle": "idle",
    "goggles.fundamentals.readout.tower_flow": "Water",
    "goggles.fundamentals.readout.tower_pond": "Pond",
    "goggles.fundamentals.tower.flow": "%s of %s kg/s, %s MW",
    "goggles.fundamentals.tower.pond": "%s of %s m³; %s m³ waiting at the inlet",
    "goggles.fundamentals.tower.loss": "Evaporating %s kg/s, losing %s kg/s with drift and blowdown; wet bulb %s °C",
    "goggles.fundamentals.readout.needs.tower_makeup": "The pond is dry: pipe in make-up water",
}


def item(id):
    return {"item": id if ":" in id else f"fundamentals:{id}"}


def tag(name):
    return {"tag": name}


def mechanical(name, pattern, key, count=1):
    write(RECIPES / f"{name}.json", {**MECH, "pattern": pattern, "key": key, "result": result(name, count)})


def recipes():
    zircaloy, stainless = tag("c:plates/zircaloy"), tag("c:plates/stainless_steel")
    # a fuel assembly: pellets stacked in Zircaloy cladding tubes, the rods held by Zircaloy spacer grids between stainless nozzles
    mechanical("fuel_assembly", ["SSS", "TPT", "ZZZ", "TPT", "SSS"],
               {"S": stainless, "T": item("zircaloy_tube"), "P": item("uranium_fuel_pellet"), "Z": zircaloy})
    # rod cluster control assemblies: absorber rodlets on a stainless spider. Ag-In-Cd is 80 % silver, 15 % indium, 5 % cadmium in
    # stainless cladding; boron carbide pellets likewise; hafnium needs no cladding, standing in water as it is
    mechanical("silver_indium_cadmium_control_rod", ["SAS", "SIS", "SCS"],
               {"S": stainless, "A": tag("c:ingots/silver"), "I": item("indium_ingot"), "C": item("cadmium_ingot")})
    mechanical("boron_carbide_control_rod", ["SBS", "SBS", "SBS"], {"S": stainless, "B": item("boron_carbide")})
    mechanical("hafnium_control_rod", ["S", "H", "H", "H"], {"S": stainless, "H": tag("c:ingots/hafnium")})
    # the primary circuit: a forged steel vessel, the steam generator's Inconel 690 tubes (nickel and chromium), stainless-clad,
    # the control rod drive motors on the head, the coolant pump and the instruments
    mechanical("pressurised_water_reactor", ["MMMMM", "SVNVS", "SVCVS", "SVNVS", "SPXPS"],
               {"M": item("tfmg:electric_motor"), "S": tag("c:storage_blocks/steel"), "V": stainless, "N": tag("c:ingots/nickel"),
                "C": tag("c:ingots/chromium"), "P": item("tfmg:steel_mechanical_pump"), "X": item("create:precision_mechanism")})
    # the turbine-generator: casings of heavy plate, the blades (the last low-pressure stage titanium), the shaft, the condenser's
    # tubes in copper, and the generator's copper windings and magnet steel
    mechanical("steam_turbine", ["HBBBH", "TBSBT", "HBBBH", "CCCCC", "GGGGG"],
               {"H": item("tfmg:heavy_plate"), "B": item("tfmg:turbine_blade"), "T": tag("c:plates/titanium"), "S": item("create:shaft"),
                "C": tag("c:plates/copper"), "G": item("tfmg:generator")})
    # the tower: a reinforced concrete shell and its raker columns, the PVC fill, the riser and its spray pipes
    mechanical("cooling_tower", ["RRRRR", "RPPPR", "RTTTR", "RPPPR", "RRRRR"],
               {"R": item("tfmg:rebar_concrete"), "P": tag("c:plates/pvc"), "T": item("tfmg:steel_pipe")})


def main():
    recipes()
    write(DATA / "loot_table/blocks/corium.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
          "entries": [{"type": "minecraft:item", "name": "fundamentals:corium"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    lang = read_lang()
    lang.update({f"block.fundamentals.{name}": display for name, display in BLOCKS.items()})
    lang.update({f"item.fundamentals.{name}": display for name, display in ITEMS.items()})
    lang.update(LANG)
    write_lang(lang)
    print(f"wrote the fission plant's names and {len(list(RECIPES.glob('*.json')))} recipes")


if __name__ == "__main__":
    main()
