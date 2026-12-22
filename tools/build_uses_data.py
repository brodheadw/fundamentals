#!/usr/bin/env python3
import json
import shutil
import zipfile

import common
from build_ore_data import silk_or_raw
from build_chemica_compat import ARC, CHEMICA_SHEETS, fluid_ingredient as fluid, optional
from common import ASSETS, DATA, TFMG_JAR, cube, drop_self, ns, read_lang, result, result_fluid, tag as tag_file, write, write_lang

USES = DATA / "recipe/uses"
TFMG = DATA.parent / "tfmg/recipe"
TFMG_LOOT = DATA.parent / "tfmg/loot_table/blocks"
VANILLA_LOOT = DATA.parent / "minecraft/loot_table/blocks"
CREATE = DATA.parent / "create/recipe"
# crushing a raw ore gives experience, as Create's own raw-ore crushing does
XP_NUGGET = {"id": "create:experience_nugget", "chance": 0.75}
TFMG_ORES = {"lead": "galena", "lithium": "spodumene", "nickel": "pentlandite"}
TFMG_STONES = {"galena": "galena", "bauxite": "bauxite"}
TFMG_RAW = {"tfmg:raw_lead": "galena", "create:crushed_raw_lead": "galena", "tfmg:raw_lithium": "spodumene", "tfmg:crushed_raw_lithium": "spodumene",
            "tfmg:raw_nickel": "pentlandite", "create:crushed_raw_nickel": "pentlandite"}

ITEMS = {"phosphor": "Phosphor", "didymium_glass": "Didymium Glass", "roasted_cobaltite": "Roasted Cobaltite",
         "roasted_chalcopyrite": "Roasted Chalcopyrite", "rhenium_flue_dust": "Rhenium Flue Dust",
         "tungsten_carbide": "Tungsten Carbide", "tungsten_filament": "Tungsten Filament", "clarifier_sludge": "Clarifier Sludge",
         "copper_calcine": "Copper Calcine", "zinc_oxide": "Zinc Oxide", "roasted_pentlandite": "Roasted Pentlandite",
         "lithium_chloride": "Lithium Chloride", "ferroboron": "Ferroboron",
         "soda_ash": "Soda Ash", "sodium_chromate": "Sodium Chromate", "sodium_dichromate": "Sodium Dichromate", "aluminium_powder": "Aluminium Powder",
         "roasted_tin_concentrate": "Roasted Tin Concentrate", "solder": "Solder",
         "titania_slag": "Titania Slag", "magnesium_chloride": "Magnesium Chloride",
         "silver_zinc_crust": "Silver-Zinc Crust", "litharge": "Litharge",
         "thorium_nitrate": "Thorium Nitrate", "gas_mantle": "Gas Mantle", "mercury": "Mercury",
         "crude_zirconium_tetrachloride": "Crude Zirconium Tetrachloride", "zirconium_tetrachloride": "Zirconium Tetrachloride",
         "hafnium_tetrachloride": "Hafnium Tetrachloride", "yttria_stabilised_zirconia": "Yttria-Stabilised Zirconia",
         "beryl_frit": "Beryl Frit", "beryllium_hydroxide": "Beryllium Hydroxide", "ammonium_fluoroberyllate": "Ammonium Fluoroberyllate",
         "beryllium_pebbles": "Beryllium Pebbles", "dimensionally_stable_anode": "Dimensionally Stable Anode", "red_mud": "Red Mud",
         "aluminium_hydroxide": "Aluminium Hydroxide", "alumina": "Alumina", "cryolite": "Cryolite",
         "nickel_oxide": "Nickel Oxide", "nickel_pellets": "Nickel Pellets", "tungstic_acid": "Tungstic Acid",
         "ammonium_paratungstate": "Ammonium Paratungstate", "ammonium_perrhenate": "Ammonium Perrhenate", "lithium_carbonate": "Lithium Carbonate",
         "mcraly_powder": "MCrAlY Powder", "boric_acid": "Boric Acid",
         "galvanized_steel_plate": "Galvanized Steel Plate", "roasted_siderite": "Roasted Siderite",
         "yellowcake": "Yellowcake", "uranium_tetrafluoride": "Green Salt", "uranium_dioxide": "Enriched Uranium Dioxide",
         "uranium_fuel_pellet": "Uranium Fuel Pellet", "depleted_uranium_oxide": "Depleted Uranium Oxide", "zircaloy_tube": "Zircaloy Tube",
         "boron_carbide": "Boron Carbide", "potassium_bifluoride": "Potassium Bifluoride", "leached_silica": "Leached Silica", "mixed_alum": "Mixed Alum", "potassium_alum": "Potassium Alum", "rubidium_alum": "Rubidium Alum", "caesium_alum": "Caesium Alum", "potassium_sulfate": "Potassium Sulfate", "rubidium_chloride": "Rubidium Chloride", "caesium_chloride": "Caesium Chloride", "rubidium_ampoule": "Rubidium Ampoule", "caesium_ampoule": "Caesium Ampoule", "thorium_dioxide": "Thorium Dioxide",
         "puddle_ball": "Puddle Ball",
         "graphite": "Graphite", "potash": "Potash", "gold_amalgam": "Gold Amalgam", "potassium_fluorotantalate": "Potassium Fluorotantalate",
         "lead_grid": "Lead Grid", "lead_paste": "Lead Paste", "pasted_lead_plate": "Pasted Lead Plate", "lead_dioxide_plate": "Lead Dioxide Plate",
         "sponge_lead_plate": "Sponge Lead Plate", "lead_acid_cell": "Lead-Acid Cell", "manganese_sulfate": "Manganese Sulfate",
         "cobalt_sulfate": "Cobalt Sulfate", "nmc_hydroxide": "NMC Hydroxide", "nmc_cathode": "NMC Cathode", "iron_phosphate": "Iron Phosphate",
         "lfp_cathode": "LFP Cathode", "lithium_fluoride": "Lithium Fluoride",
         "lithium_hexafluorophosphate": "Lithium Hexafluorophosphate", "ethylene_carbonate": "Ethylene Carbonate",
         "nickel_hydroxide": "Nickel Hydroxide", "hydride_alloy": "Hydride Alloy", "nickel_metal_hydride_cell": "Nickel-Metal Hydride Cell",
         "polysilicon": "Polysilicon", "silicon_boule": "Silicon Boule", "silicon_wafer": "Silicon Wafer", "zinc_leach_residue": "Zinc Leach Residue",
         "led_chip": "LED Chip", "indium_tin_oxide": "Indium Tin Oxide",
         "vanadium_pentoxide": "Vanadium Pentoxide", "cement_clinker": "Cement Clinker", "gypsum": "Gypsum", "plagioclase_feldspar": "Plagioclase Feldspar", "muscovite": "Muscovite", "spodumene_pegmatite": "Spodumene Pegmatite", "high_purity_quartz": "High-Purity Quartz", "phosphogypsum": "Phosphogypsum",
         "calomel": "Calomel", "copper_cement": "Copper Cement", "cobalt_cake": "Cobalt Cake", "anode_mud": "Anode Mud",
         "jarosite": "Jarosite", "lead_silver_residue": "Lead-Silver Residue", "hydrotreating_catalyst": "Cobalt-Molybdenum Catalyst",
         "spent_fuel_rod": "Spent Fuel Rod", "cooled_spent_fuel": "Cooled Spent Fuel", "vitrified_waste": "Vitrified Waste",
         "hot_steel": "Hot Steel", "hardened_steel": "Hardened Steel", "galvanic_cell": "Copper-Zinc Galvanic Cell",
         "sapphire_boule": "Sapphire Boule", "sapphire_wafer": "Sapphire Wafer", "garnet_paper": "Garnet Paper", "emery_cloth": "Emery Cloth", "steel_wool": "Steel Wool"}
# Registered by uses.Uses as uses.Fertiliser, in this order.
FERTILISERS = {"ammonium_nitrate": "Ammonium Nitrate", "urea": "Urea", "superphosphate": "Superphosphate", "ammonium_phosphate": "Ammonium Phosphate",
               "npk_fertiliser": "NPK Fertiliser"}
# In the order of magnet.MagnetGrade.
MAGNET_ALLOYS = {"neodymium_iron_boron": ("ingot", "plate"), "dysprosium_neodymium_iron_boron": ("ingot", "plate"),
                 "samarium_cobalt": ("ingot", "plate"), "alnico": ("ingot",), "steel": ()}
MAGNET_GRADES = ("NdFeB", "Dy-NdFeB", "SmCo", "Alnico", "Steel")
MAGNETS = {f"{alloy}_magnet": f"{grade} Magnet" for alloy, grade in zip(MAGNET_ALLOYS, MAGNET_GRADES)}
MAGNET_MACHINES = {"electric_motor": "sequenced_assembly/motor", "heavy_electric_motor": "sequenced_assembly/heavy_motor", "generator": "sequenced_assembly/generator", "stator": "mechanical_crafting/stator",
                   "electric_pump": "electric_pump", "voltmeter": "crafting/materials/voltmeter"}
MAGNET_PATTERNS = {"electric_pump": ["QCQ", "MPM", "KWK"], "stator": ["CM MC", "MCSCM", "AAWAA"]}
BLOCKS = {"clarifier_sludge_block": "Clarifier Tailings", "red_mud_block": "Bauxite Residue", "phosphogypsum_block": "Phosphogypsum Stack", "jarosite_block": "Jarosite Pond",
          "waste_canister": "Waste Canister", "bismuth_crystal": "Bismuth Crystal"}
# Registered by uses.Uses in this order.
PGM_ITEMS = {"ammonium_chloride": "Ammonium Chloride", "insoluble_residue": "Insoluble Residue", "iridium_rhodium_residue": "Iridium-Rhodium Residue",
             "ammonium_chloroplatinate": "Ammonium Chloroplatinate", "dichlorodiammine_palladium": "Dichlorodiammine Palladium",
             "ammonium_chlororuthenate": "Ammonium Chlororuthenate", "ammonium_chloroiridate": "Ammonium Chloroiridate",
             "ammonium_chlororhodate": "Ammonium Chlororhodate", "reforming_catalyst": "Platinum-Rhenium Catalyst",
             "platinum_rhodium_gauze": "Platinum-Rhodium Gauze", "osmium_filament": "Osmium Filament"}
PLATINUM = DATA / "recipe/platinum"
PGMS = ("platinum", "palladium", "rhodium", "ruthenium", "iridium", "osmium")
ROASTING = DATA / "recipe/roasting"
LITHIUM = DATA / "recipe/lithium"
PLASTICS = DATA / "recipe/plastics"
TFMG_ASSETS = ASSETS.parent / "tfmg"
DYES = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
        "green", "red", "black")
PLASTIC_ITEMS = {"ziegler_natta_catalyst": "Ziegler-Natta Catalyst", "pvc_resin": "PVC Resin", "pvc_sheet": "PVC Sheet"}
PLASTIC_BLOCKS = {f"{dye}_plastic_block": f"{dye.replace('_', ' ').title()} Plastic Block" for dye in DYES}
TFMG_PLASTIC_MODELS = (["plastic_pipe/core_x", "plastic_pipe/core_y", "plastic_pipe/core_z", "plastic_pipe/casing", "plastic_pipe/item",
                        "plastic_pipe/window", "plastic_mechanical_pump/block", "plastic_mechanical_pump/item", "plastic_smart_fluid_pipe/block",
                        "plastic_smart_fluid_pipe/item", "plastic_fluid_valve/item", "plastic_fluid_valve/pointer"]
                       + [f"plastic_fluid_valve/block_{axis}_{state}" for axis in ("horizontal", "vertical") for state in ("open", "closed")]
                       + [f"plastic_pipe/{part}/{side}" for part in ("connection", "drain", "rim", "rim_connector")
                          for side in ("up", "down", "north", "south", "east", "west")])


def argon(amount=100):
    return [fluid("argon", amount)]


def item(id, count=1):
    return [{"item": ns(id)}] * count


def tag(name, count=1):
    return [{"tag": name}] * count


def mixing(name, ingredients, results, heat=None):
    common.mixing(USES / f"{name}.json", ingredients, results, heat)


def mixing_at(path, ingredients, results, heat=None):
    common.mixing(path, ingredients, results, heat)


def shaped(path, pattern, key, result):
    write(path, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": result})


def magnets():
    # The first magnet needs no power: hot steel quenched under a spout, magnetized by a galvanic cell.
    write(USES / "hot_steel.json", {"type": "minecraft:smelting", "category": "misc", "ingredient": {"item": "tfmg:steel_ingot"},
                                   "result": result("hot_steel"), "experience": 0, "cookingtime": 200})
    write(USES / "hardened_steel.json", {"type": "create:filling", "ingredients": item("hot_steel") + [fluid("minecraft:water", 250)],
                                        "results": [result("hardened_steel")]})
    common.vat(USES / "galvanic_cell.json", item("minecraft:copper_ingot") + item("create:zinc_ingot") + item("minecraft:glass_bottle")
               + [fluid("tfmg:sulfuric_acid", 50), fluid("minecraft:water", 200)], [result("galvanic_cell")], machines=(), heat=None)
    write(USES / "steel_magnet.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                      "ingredients": item("hardened_steel") + item("galvanic_cell") + item("tfmg:copper_wire"),
                                      "result": result("steel_magnet")})
    mixing("boric_acid", item("raw_borax") + [fluid("tfmg:sulfuric_acid", 250)], [result("boric_acid", 2)], "heated")
    mixing("ferroboron", item("boric_acid") + tag("c:ingots/iron") + item("minecraft:charcoal", 2), [result("ferroboron")], "superheated")
    write(DATA / "tags/item/magnet_light_rare_earths.json", {"replace": False, "values": [f"fundamentals:{e}_ingot" for e in ("neodymium", "praseodymium", "didymium")]})
    write(DATA / "tags/item/magnet_heavy_rare_earths.json", {"replace": False, "values": [f"fundamentals:{e}_ingot" for e in ("dysprosium", "terbium")]})
    light, heavy = tag("fundamentals:magnet_light_rare_earths"), tag("fundamentals:magnet_heavy_rare_earths")
    boride = tag("c:ingots/iron", 3) + item("ferroboron") + argon()
    mixing("neodymium_iron_boron", light * 2 + boride, [result("neodymium_iron_boron_ingot", 4)], "superheated")
    mixing("neodymium_iron_boron_with_gadolinium", light + item("gadolinium_ingot") + boride, [result("neodymium_iron_boron_ingot", 3)], "superheated")
    double = tag("c:ingots/iron", 6) + item("ferroboron", 2) + argon(200)
    mixing("dysprosium_neodymium_iron_boron", light * 3 + heavy + double, [result("dysprosium_neodymium_iron_boron_ingot", 8)], "superheated")
    mixing("dysprosium_neodymium_iron_boron_with_gadolinium", light * 2 + item("gadolinium_ingot") + heavy + double,
           [result("dysprosium_neodymium_iron_boron_ingot", 6)], "superheated")
    mixing("samarium_cobalt", item("samarium_ingot", 2) + item("cobalt_ingot", 4) + tag("c:ingots/iron") + tag("c:nuggets/copper", 4) + tag("c:nuggets/zirconium", 2)
           + argon(200), [result("samarium_cobalt_ingot", 7)], "superheated")
    mixing("alnico", tag("c:ingots/iron", 5) + tag("c:ingots/aluminum") + tag("c:ingots/nickel", 2) + tag("c:ingots/cobalt", 2) + tag("c:nuggets/copper", 3),
           [result("alnico_ingot", 10)], "superheated")
    for alloy, forms in MAGNET_ALLOYS.items():
        for form in forms:
            write(USES / f"{alloy}_magnet_from_{form}.json", {"type": "tfmg:polarizing", "ingredients": tag(f"c:{form}s/{alloy}"),
                                                              "results": [{"id": f"fundamentals:{alloy}_magnet"}]})
    disabled(TFMG / "polarizing/magnet.json")
    # Nothing makes the Factory's own magnet now; one already in a world still rebuilds a machine as Dy-NdFeB.
    tag_file(DATA / "tags/item/hidden/tfmg.json", [{"id": "tfmg:magnet", "required": False}])
    tag_file(DATA / "tags/item/magnets.json", [f"fundamentals:{alloy}_magnet" for alloy in MAGNET_ALLOYS] + ["tfmg:magnet"])
    tag_file(DATA / "tags/item/magnet_machines.json", [f"tfmg:{machine}" for machine in MAGNET_MACHINES])
    write(USES / "magnet_rebuild.json", {"type": "fundamentals:magnet_rebuild", "category": "misc"})
    with zipfile.ZipFile(TFMG_JAR) as jar:
        def original(path):
            return json.loads(jar.read(f"data/tfmg/recipe/{path}.json"))

        # Silicon steel lowers core losses; ordinary iron must work before the first arc furnace.
        for machine, source, core in (("transformer", "transformer", "c:plates/iron"),
                                      ("electromagnetic_coil", "unfinished_electromagnetic_coil", "c:ingots/iron")):
            recipe = original(f"crafting/materials/{source}")
            recipe["key"]["M"] = {"tag": core}
            write(USES / f"{machine}_with_iron_core.json", recipe)

        for machine, path in MAGNET_MACHINES.items():
            recipe = original(path)
            disabled(TFMG / f"{path}.json")
            for alloy in MAGNET_ALLOYS:
                magnet = {"item": f"fundamentals:{alloy}_magnet"}
                charge = {"fundamentals:magnet": {"grade": alloy}}
                graded = json.loads(json.dumps(recipe))
                if graded["type"] == "create:sequenced_assembly":
                    steps = graded["sequence"]
                    step = next(s for s in steps if {"item": "tfmg:magnet"} in s["ingredients"])
                    step["ingredients"] = [magnet if i == {"item": "tfmg:magnet"} else i for i in step["ingredients"]]
                    graded["sequence"] = [step] + [s for s in steps if s is not step]
                    if machine == "generator":
                        # A motor is begun the same way on the same shaft, so the generator starts from its steel plate and takes the shaft later.
                        plate = next(s for s in steps if {"tag": "c:plates/steel"} in s["ingredients"])
                        plate["ingredients"] = [graded["ingredient"] if i == {"tag": "c:plates/steel"} else i for i in plate["ingredients"]]
                        graded["ingredient"] = {"tag": "c:plates/steel"}
                    graded["results"][0]["components"] = charge
                else:
                    graded["key"] = {k: magnet if v == {"item": "tfmg:magnet"} else v for k, v in graded["key"].items()}
                    graded["pattern"] = MAGNET_PATTERNS.get(machine, graded["pattern"])
                    graded["result"]["components"] = charge
                write(USES / f"{machine}_with_{alloy}_magnet.json", graded)
            table = json.loads(jar.read(f"data/tfmg/loot_table/blocks/{machine}.json"))
            for pool in table["pools"]:
                for entry in pool["entries"]:
                    entry["functions"] = [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["fundamentals:magnet"]}]
            write(TFMG_LOOT / f"{machine}.json", table)


def cerium():
    write(USES / "ferrocerium_striker.json", {
        "type": "minecraft:crafting_shapeless", "category": "equipment",
        "ingredients": item("cerium_ingot") + tag("c:ingots/iron"),
        "result": {"id": "minecraft:flint_and_steel", "components": {
            "minecraft:unbreakable": {}, "minecraft:custom_name": json.dumps({"text": "Ferrocerium Striker", "italic": False})}}})


def lanthanum():
    write(USES / "fluid_catalytic_cracking.json", {
        "type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:steel_vat", "tfmg:firebrick_lined_vat"],
        "heat_requirement": "heated", "machines": ["tfmg:mixing"], "min_size": 1, "processing_time": 100,
        "ingredients": [fluid("tfmg:heavy_oil", 500)] + item("lanthanum_oxide"),
        "results": [result_fluid("tfmg:gasoline", 250), result_fluid("tfmg:propylene", 150), {"id": "fundamentals:lanthanum_oxide", "chance": 0.95},
                    {"id": "tfmg:coal_coke_dust", "chance": 0.25}]})


def phosphors():
    mixing("phosphor", item("yttrium_oxide", 2) + item("europium_oxide") + item("lanthanum_oxide") + item("cerium_oxide") + item("terbium_oxide")
           + [fluid("phosphoric_acid", 250)], [result("phosphor", 6)], "superheated")
    mixing("ammonium_phosphate", [fluid("phosphoric_acid", 250), fluid("ammonia", 250)], [result("ammonium_phosphate")])
    shaped(TFMG / "crafting/materials/aluminum_lamp.json", ["PMP", "BFB", "SFS"],
           {"B": {"item": "tfmg:light_bulb"}, "P": {"item": "create:framed_glass_pane"}, "S": {"tag": "c:plates/aluminum"}, "F": {"item": "fundamentals:phosphor"},
            "M": {"item": "fundamentals:mercury"}},
           {"count": 2, "id": "tfmg:aluminum_lamp"})
    shaped(TFMG / "crafting/materials/circular_light.json", ["PMP", "BFB", "SFS"],
           {"B": {"item": "tfmg:light_bulb"}, "P": {"item": "create:framed_glass"}, "S": {"tag": "c:nuggets/steel"}, "F": {"item": "fundamentals:phosphor"},
            "M": {"item": "fundamentals:mercury"}},
           {"count": 2, "id": "tfmg:circular_light"})


def yttrium():
    shaped(TFMG / "crafting/materials/fireproof_chemical_vat.json", ["PRP", "NTN", "YHY"],
           {"H": {"item": "tfmg:heavy_machinery_casing"}, "N": {"item": "tfmg:circuit_board"}, "P": {"item": "tfmg:fireproof_bricks"},
            "R": {"item": "tfmg:rubber_sheet"}, "T": {"item": "tfmg:steel_chemical_vat"}, "Y": {"item": "fundamentals:yttrium_oxide"}},
           {"count": 1, "id": "tfmg:fireproof_chemical_vat"})


def glass():
    write(USES / "didymium_glass.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": item("didymium_oxide") + tag("c:glass_blocks/colorless", 2), "result": result("didymium_glass", 2)})
    shaped(USES / "rose_glass.json", ["GGG", "GEG", "GGG"],
           {"G": {"tag": "c:glass_blocks/colorless"}, "E": {"item": "fundamentals:erbium_oxide"}},
           {"count": 8, "id": "minecraft:pink_stained_glass"})


def scandium():
    mixing("aluminium_scandium", item("scandium_nugget") + tag("c:ingots/aluminum", 8), [result("aluminium_scandium_ingot", 8)], "superheated")
    mixing("aluminium_scandium_from_fluoride", item("scandium_fluoride") + tag("c:storage_blocks/aluminum", 4),
           [result("aluminium_scandium_block", 4), result("tfmg:slag")], "superheated")
    shaped(USES / "panel_rack_from_scandium.json", ["S S", "SSS"], {"S": {"tag": "c:plates/aluminium_scandium"}},
           {"count": 2, "id": "fundamentals:panel_rack"})


def roast(ore, roasted, name=None, raw=True):
    for kind, time in (("campfire_cooking", 400), ("smoking", 200)):
        write(ROASTING / f"{name or roasted}_{kind}.json", {"type": f"minecraft:{kind}", "category": "misc", "ingredient": {"item": f"fundamentals:{'raw_' if raw else ''}{ore}"},
                                                   "result": {"id": f"fundamentals:{roasted}"}, "experience": 0.1, "cookingtime": time})


# a sulfide gives up its sulfur as sulfur dioxide when it roasts, so it roasts only where the gas is caught: a heated basin with air
def sulfide_roast(ore, roasted, name=None, raw=True):
    feed = f"{'raw_' if raw else ''}{ore}"
    mixing(f"{name or roasted}_from_{ore}_with_sulfur_dioxide", item(feed, 2) + [fluid("tfmg:air", 500)],
           [result(roasted, 2), result_fluid("sulfur_dioxide", 250)], "heated")


# a fluid-bed roaster burns a sulfide an item at a time, in a bed it must be hot enough for, on the air that holds the bed up
def bed_roast(ore, roasted, celsius, air=250, gas=125, byproduct=None, chance=1.0):
    recipe = {"type": "fundamentals:roaster", "ingredient": {"item": f"fundamentals:raw_{ore}"}, "result": {"id": f"fundamentals:{roasted}", "count": 1},
              "celsius": celsius, "air": air, "sulfur_dioxide": gas}
    if byproduct:
        recipe |= {"byproduct": {"id": byproduct, "count": 1}, "chance": chance}
    write(DATA / f"recipe/roaster/{roasted}_from_{ore}.json", recipe)


def vat(name, items, fluid_id, amount, results, machines=("tfmg:mixing",), heat="heated"):
    common.vat(USES / f"{name}.json", items + [fluid(fluid_id, amount)], results, machines, heat)


def cobalt():
    sulfide_roast("cobaltite", "roasted_cobaltite")
    vat("cobalt_ingot", item("roasted_cobaltite", 2), "tfmg:hydrogen", 500, [result("cobalt_ingot", 2)])
    mixing("cobalt_blue", item("roasted_cobaltite") + item("tfmg:bauxite_powder", 2), [result("minecraft:blue_dye", 4)], "superheated")


def copper_molybdenum_rhenium():
    mixing("molybdenum_oxide", item("raw_molybdenite", 2) + [fluid("tfmg:air", 1000)],
           [result("molybdenum_oxide"), {"id": "fundamentals:molybdenum_oxide", "chance": 0.2}, {"id": "fundamentals:rhenium_flue_dust", "chance": 0.1},
            result_fluid("sulfur_dioxide", 500)], "heated")
    vat("molybdenum_ingot", item("molybdenum_oxide", 2), "tfmg:hydrogen", 500, [result("molybdenum_ingot", 2)])
    mixing("ammonium_perrhenate", item("rhenium_flue_dust") + [fluid("minecraft:water", 250), fluid("ammonia", 50)], [result("ammonium_perrhenate")])
    vat("rhenium_nugget", item("ammonium_perrhenate"), "tfmg:hydrogen", 250, [result("rhenium_nugget", 2)])


def copper_sulfides():
    for ore in ("bornite", "chalcocite", "covellite"):
        bed_roast(ore, "copper_calcine", 680)
    for feed in ("roasted_chalcopyrite", "copper_calcine"):
        write(DATA / f"recipe/bloomery/copper_matte_from_{feed}.json", {"type": "fundamentals:bloomery", "ingredient": {"item": f"fundamentals:{feed}"},
                                                                       "result": {"id": "fundamentals:copper_matte_dust", "count": 1}, "byproduct": {"id": "tfmg:slag", "count": 1}})
    # the converter: air blown through the matte burns its sulfur off as sulfur dioxide, the sand slags its iron
    mixing("blister_copper", item("copper_matte_dust", 2) + tag("c:sands/colorless") + [fluid("tfmg:air", 500)],
           [result("blister_copper_ingot", 2), result("tfmg:slag"), result_fluid("sulfur_dioxide", 250)], "superheated")
    write(USES / "copper_ingot_from_blister_copper.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:blister_copper_ingot"},
                                                           "result": {"id": "minecraft:copper_ingot"}, "experience": 0.3, "cookingtime": 100})


def alkali_alums():
    # the caesium alum is the least soluble and crystallises first, rubidium's next, potassium's last (the Bunsen-Kirchhoff separation)
    mixing("alkali_alums", item("mixed_alum", 4) + [fluid("minecraft:water", 500)],
           [result("potassium_alum", 3), {"id": "fundamentals:rubidium_alum", "chance": 0.5}, {"id": "fundamentals:caesium_alum", "chance": 0.25}], "heated")
    # lime takes the aluminium out as hydroxide and the sulfate as gypsum
    mixing("potassium_sulfate", item("potassium_alum", 2) + item("tfmg:limesand") + [fluid("minecraft:water", 250)],
           [result("potassium_sulfate"), result("aluminium_hydroxide"), result("gypsum")])
    for metal in ("rubidium", "caesium"):
        # calcium chloride trades its chloride for the sulfate, which drops out as gypsum
        mixing(f"{metal}_chloride", item(f"{metal}_alum", 2) + item("tfmg:limesand") + item("calcium_chloride") + [fluid("minecraft:water", 250)],
               [result(f"{metal}_chloride", 2), result("aluminium_hydroxide"), result("gypsum", 2)])
        # 2 MCl + Ca -> 2 M + CaCl2 at about 700 C; the metal distils off and is sealed in glass under argon, as it is sold
        mixing(f"{metal}_ampoule", item(f"{metal}_chloride", 2) + item("calcium_ingot") + item("minecraft:glass_bottle") + argon(),
               [result(f"{metal}_ampoule"), result("calcium_chloride")], "superheated")
    # amorphous leach silica dissolves in hot caustic, where quartz sand needs fusing with soda ash
    mixing("sodium_silicate_from_leached_silica", item("leached_silica") + [fluid("caustic_soda", 250)], [result("sodium_silicate")], "heated")
    tag_file(DATA / "tags/item/photocathode_alkalis.json", ["fundamentals:caesium_ampoule", "fundamentals:rubidium_ampoule"])


def lithium():
    write(LITHIUM / "calcined_spodumene.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:raw_spodumene"},
                                                "result": {"id": "fundamentals:calcined_spodumene"}, "experience": 0.2, "cookingtime": 100})
    write(LITHIUM / "lithium_sulfate_liquor.json", {"type": "create:mixing", "heat_requirement": "heated", "ingredients": item("calcined_spodumene", 2)
                                                    + [fluid("tfmg:sulfuric_acid", 250), fluid("minecraft:water", 500)],
                                                    "results": [result_fluid("lithium_sulfate_liquor", 500)]})
    # lepidolite opens to hot sulfuric acid without calcining (Lepidico's L-Max): the mica's silica is left behind and some of its fluorine comes off as HF
    mixing_at(LITHIUM / "lepidolite_leach_liquor.json", item("raw_lepidolite", 2) + [fluid("tfmg:sulfuric_acid", 250), fluid("minecraft:water", 500)],
              [result_fluid("lepidolite_leach_liquor", 500), result("leached_silica"), result_fluid("hydrofluoric_acid", 50)], "heated")
    # cooled, the leach throws down its aluminium as alum with the potassium, rubidium and caesium; the lithium stays in solution
    mixing_at(LITHIUM / "lithium_sulfate_liquor_from_lepidolite.json", [fluid("lepidolite_leach_liquor", 500)],
              [result_fluid("lithium_sulfate_liquor", 250), result("mixed_alum")])
    write(LITHIUM / "lithium_carbonate.json", {"type": "create:mixing", "heat_requirement": "heated", "ingredients": item("soda_ash", 2)
                                               + [fluid("lithium_sulfate_liquor", 500)], "results": [result("lithium_carbonate", 2)]})
    write(LITHIUM / "lithium_chloride.json", {"type": "create:mixing", "heat_requirement": "heated", "ingredients": item("lithium_carbonate", 2)
                                              + [fluid("hydrochloric_acid", 500)],
                                              "results": [result("lithium_chloride", 2), result_fluid("tfmg:carbon_dioxide", 250)]})
    write(LITHIUM / "lithium_ingot.json", {"type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:steel_vat", "tfmg:firebrick_lined_vat"],
                                           "heat_requirement": "heated", "machines": ["tfmg:electrode", "tfmg:electrode"], "min_size": 1, "processing_time": 100,
                                           "ingredients": item("lithium_chloride", 2) + item("potash"),
                                           "results": [{"id": "tfmg:lithium_ingot"}, {"chance": 0.5, "count": 3, "id": "tfmg:lithium_nugget"},
                                                       {"amount": 250, "id": "fundamentals:chlorine"}, {"chance": 0.95, "id": "fundamentals:potash"}]})


def disabled(path):
    write(path, {"neoforge:conditions": [{"type": "neoforge:false"}]})


def crushing(name, ingredient, results, time=250):
    write(CREATE / f"crushing/{name}.json", {"type": "create:crushing", "ingredients": [ingredient], "processing_time": time, "results": results})


def iron():
    roast("siderite", "roasted_siderite")
    feeds = {"hematite": "raw_hematite", "magnetite": "raw_magnetite", "goethite": "raw_goethite", "roasted_siderite": "roasted_siderite"}
    for name, feed in feeds.items():
        write(USES / f"crushed_iron_from_{name}.json", {"type": "create:crushing", "ingredients": item(feed), "processing_time": 400,
                                                        "results": [{"id": "create:crushed_raw_iron"}, {"id": "create:experience_nugget", "chance": 0.75}]})
    write(DATA / "recipe/bloomery/iron_bloom.json", {"type": "fundamentals:bloomery", "ingredient": [{"item": ns(feed)} for feed in feeds.values()],
                                                     "result": {"id": "fundamentals:iron_bloom", "count": 1}, "byproduct": {"id": "tfmg:slag", "count": 1}})
    for path in ("smelting/iron_ingot_from_crushed", "blasting/iron_ingot_from_crushed", "splashing/crushed_raw_iron"):
        disabled(CREATE / f"{path}.json")
    # Before any blast furnace stands, crushed ore melted with coke in a superheated basin takes up carbon and runs as cast iron,
    # as the first small blast furnaces did; the furnace's own pig iron is the better yield once it is built.
    mixing("cast_iron_from_crushed_iron", item("create:crushed_raw_iron", 2) + item("tfmg:coal_coke") + tag("tfmg:flux"),
           [result("tfmg:cast_iron_ingot"), result("tfmg:slag")], "superheated")
    write(DATA / "recipe/bloomery/iron_from_slag.json", {"type": "fundamentals:bloomery", "ingredient": {"item": "tfmg:slag"},
                                                         "result": {"id": "minecraft:iron_nugget", "count": 2}})
    write(USES / "gravel_from_slag.json", {"type": "create:crushing", "ingredients": item("tfmg:slag"), "processing_time": 250,
                                           "results": [{"id": "minecraft:gravel"}, {"id": "minecraft:iron_nugget", "chance": 0.1}]})
    steel()


# The Factory's blast furnace made steel straight from ore; a blast furnace makes pig iron, and steel is made from that.
BLAST_FURNACE = {"steel": ("crushed_iron", item("create:crushed_raw_iron"), 1), "steel_from_raw_iron": ("raw_iron", item("minecraft:raw_iron"), 1),
                 "steel_from_dust": ("iron_dust", tag("c:dusts/iron"), 1)}
# TFMG Community Edition counts 90 mB to an ingot, as Create Big Cannons does, and 80 mB of slag to a furnace charge
PIG_IRON_PER_ORE = 135
# Lump ore goes into a blast furnace as it comes, crushing only sizes it: each melts to its iron, hematite and magnetite near
# seven tenths iron, goethite a little less and siderite, the carbonate, under half.
RAW_IRON_ORES = {"hematite": 216, "magnetite": 216, "goethite": 192, "siderite": 144}
# Iron dust is a ground ingot, not ore: it melts back to an ingot's worth, which puddles with its fettling to no more iron than went in.
PIG_IRON_PER_INGOT = 90
CONVERTER = {"pig_iron": 180, "air": 500, "steel": 158, "slag": 40, "gas": 100}
PUDDLED = 3


def steel():
    # Iron and coal pressed hot is not cast iron: the first cast iron is pig iron tapped from an overcharged bloomery.
    disabled(TFMG / "compacting/cast_iron.json")
    for theirs, (name, ore, lumps) in BLAST_FURNACE.items():
        disabled(TFMG / f"industrial_blasting/{theirs}.json")
        write(USES / f"pig_iron_from_{name}.json", {
            "type": "tfmg:industrial_blasting", "hot_air_usage": 20 * lumps, "processing_time": 20 * lumps, "ingredients": ore + tag("tfmg:flux"),
            "results": [result_fluid("molten_pig_iron", (PIG_IRON_PER_INGOT if name == "iron_dust" else PIG_IRON_PER_ORE) * lumps), result_fluid("tfmg:molten_slag", 80 * lumps),
                        result_fluid("tfmg:furnace_gas", 200 * lumps)]})
    for ore, pig_iron in RAW_IRON_ORES.items():
        write(USES / f"pig_iron_from_raw_{ore}.json", {
            "type": "tfmg:industrial_blasting", "hot_air_usage": 20, "processing_time": 20, "ingredients": item(f"raw_{ore}") + tag("tfmg:flux"),
            "results": [result_fluid("molten_pig_iron", pig_iron), result_fluid("tfmg:molten_slag", 80), result_fluid("tfmg:furnace_gas", 200)]})
    write(USES / "cast_iron_from_pig_iron.json", {"type": "tfmg:casting", "ingredients": [fluid("molten_pig_iron", 90)], "processing_time": 200,
                                                  "results": [{"id": "tfmg:cast_iron_ingot"}]})
    # Bessemer's converter needs no fuel: the air burning out the silicon and carbon keeps the bath molten, so no heat and no stirrer.
    write(USES / "bessemer_steel.json", {
        "type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:cast_iron_vat", "tfmg:steel_vat", "tfmg:firebrick_lined_vat"],
        "machines": [], "min_size": 1, "processing_time": 100,
        "ingredients": [fluid("molten_pig_iron", CONVERTER["pig_iron"]), fluid("tfmg:air", CONVERTER["air"])] + tag("tfmg:flux"),
        "results": [result_fluid("tfmg:molten_steel", CONVERTER["steel"]), result_fluid("tfmg:molten_slag", CONVERTER["slag"]),
                    result_fluid("tfmg:furnace_gas", CONVERTER["gas"])]})
    # The converter in a basin: air blown through pig iron burns its carbon down to mild steel, which is the iron of today, with no
    # fuel, no stirring heat and no fettling. Pig iron for two ingots, as the vat's steel is, less what the blow burns off.
    mixing("blown_iron", [fluid("molten_pig_iron", CONVERTER["pig_iron"]), fluid("tfmg:air", CONVERTER["air"])], [result("minecraft:iron_ingot", 2)])
    tag_file(DATA / "tags/item/fettling.json", ["fundamentals:raw_hematite", "fundamentals:rusty_iron_ingot"])
    fettling = tag("fundamentals:fettling")
    mixing("puddling", item("tfmg:cast_iron_ingot", 2) + fettling, [result("puddle_ball"), result("tfmg:slag")], "superheated")
    mixing("puddling_molten", [fluid("molten_pig_iron", 180)] + fettling, [result("puddle_ball"), result("tfmg:slag")], "superheated")
    write(USES / "shingling.json", {"type": "create:pressing", "ingredients": item("puddle_ball"),
                                    "results": [{"id": "minecraft:iron_ingot", "count": PUDDLED}]})
    write(USES / "shingling_by_hand.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                            "ingredients": item("puddle_ball") + item("smithing_hammer"),
                                            "result": {"id": "minecraft:iron_ingot", "count": PUDDLED}})
    # Bloom and puddle ball are shingled under the hammer to wrought iron, and blown iron is mild steel that does the same work; Twilight Forest's fence and candelabra take either.
    write(DATA.parent / "c/tags/item/ingots/wrought_iron.json", {"replace": False, "values": ["minecraft:iron_ingot"]})
    # Its fence was six ingots in two rows, which is iron bars now that an iron ingot is wrought iron.
    write(DATA.parent / "twilightforest/recipe/wrought_iron_fence.json", {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "twilightforest"}], "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["#|#", "#|#"], "key": {"#": {"tag": "c:ingots/wrought_iron"}, "|": {"item": "minecraft:iron_bars"}},
        "result": {"id": "twilightforest:wrought_iron_fence", "count": 3}})


def zinc():
    # Sphalerite gives off its sulfur as SO2, so it roasts only with air in a basin (sulfuric_acid); the oxide ores calcine anywhere.
    for ore in ("smithsonite", "hemimorphite"):
        roast(ore, "zinc_oxide", f"zinc_oxide_from_{ore}")
    # the retort: zinc oxide and charcoal reduce at about 1,100 °C, a lit blaze burner's heat, above zinc's 907 °C boil, so the zinc comes off as vapour with
    # the carbon monoxide and is caught as liquid in the condenser, then cast; cadmium, boiling lower still, comes over first
    mixing("zinc_ingot", item("zinc_oxide") + item("minecraft:charcoal"),
           [result_fluid("molten_zinc", 90), result_fluid("tfmg:furnace_gas", 100), {"id": "fundamentals:cadmium_sponge", "chance": 0.1}], "heated")
    write(USES / "zinc_ingot_from_molten_zinc.json", {"type": "tfmg:casting", "ingredients": [fluid("molten_zinc", 90)], "processing_time": 100,
                                                      "results": [result("create:zinc_ingot")]})
    # the condenser's zinc is ladled into moulds; a press over a basin casts it too, so brass does not wait on The Factory's casting basin
    write(USES / "zinc_ingot_from_molten_zinc_pressed.json", {"type": "create:compacting", "ingredients": [fluid("molten_zinc", 90)],
                                                              "results": [result("create:zinc_ingot")]})
    for path in ("smelting/zinc_ingot_from_crushed", "smelting/zinc_ingot_from_ore", "smelting/zinc_ingot_from_raw_ore", "blasting/zinc_ingot_from_crushed",
                 "blasting/zinc_ingot_from_ore", "blasting/zinc_ingot_from_raw_ore", "splashing/crushed_raw_zinc"):
        disabled(CREATE / f"{path}.json")


def nickel():
    sulfide_roast("converter_matte_dust", "nickel_oxide", raw=False)
    mixing("ferronickel", item("roasted_pentlandite") + item("minecraft:charcoal"), [result("ferronickel_ingot"), result("tfmg:slag")], "superheated")
    mixing("ferronickel_from_laterite", item("raw_nickel_laterite", 4) + item("minecraft:charcoal", 2),
           [result("ferronickel_ingot"), result("tfmg:slag", 2)], "superheated")
    pgm_vat("nickel_carbonyl", item("nickel_oxide", 2) + [fluid("water_gas", 1000)],
            [result_fluid("nickel_carbonyl", 500), {"id": "fundamentals:platinum_group_concentrate", "chance": 0.1}], machines=(), folder=USES)
    pgm_vat("carbonyl_decomposition", [fluid("nickel_carbonyl", 500)], [result("nickel_pellets", 2), result_fluid("water_gas", 500)], machines=(), folder=USES)
    write(USES / "nickel_ingot_from_pellets.json", {"type": "create:compacting", "heat_requirement": "heated", "ingredients": item("nickel_pellets"),
                                                    "results": [result("tfmg:nickel_ingot")]})
    pgm_vat("cobalt_extraction", [fluid("nickel_copper_sulfate", 1000), fluid("p507", 250), fluid("hydrochloric_acid", 50)],
            [result_fluid("nickel_sulfate_liquor", 950), result_fluid("cobalt_chloride_liquor", 50), result_fluid("p507", 245)], heat=None, folder=USES)
    pgm_vat("nickel_electrowinning_from_raffinate", [fluid("nickel_sulfate_liquor", 500)],
            [result("tfmg:nickel_ingot"), result_fluid("tfmg:sulfuric_acid", 250)],
            machines=("tfmg:electrode", "tfmg:electrode"), heat=None, folder=USES)
    pgm_vat("cobalt_electrowinning", [fluid("cobalt_chloride_liquor", 500)], [result("cobalt_ingot"), result_fluid("chlorine", 250)],
            machines=("tfmg:electrode", "tfmg:electrode"), heat=None, folder=USES)
    tag_file(DATA / "tags/item/nickel_dusts.json", [f"fundamentals:{name}" for name in ("nickel_matte_dust", "converter_matte_dust", "roasted_pentlandite", "nickel_oxide")])
    tag_file(DATA / "tags/item/sulfides.json", [f"fundamentals:{name}" for name in ("raw_pentlandite", "raw_cobaltite", "converter_matte_dust", "raw_stibnite", "raw_bismuthinite")])


def tin():
    write(USES / "tin_concentrate.json", {"type": "create:splashing", "ingredients": item("raw_cassiterite"), "results": [{"id": "fundamentals:tin_concentrate", "chance": 0.7}]})
    roast("tin_concentrate", "roasted_tin_concentrate", raw=False)
    write(DATA / "recipe/bloomery/crude_tin_from_roasted_tin_concentrate.json", {"type": "fundamentals:bloomery", "ingredient": {"item": "fundamentals:roasted_tin_concentrate"},
                                                                                "result": {"id": "fundamentals:crude_tin_ingot", "count": 1}, "byproduct": {"id": "tfmg:slag", "count": 1}})
    mixing("crude_tin", item("roasted_tin_concentrate", 2) + item("tfmg:coal_coke"), [result("crude_tin_ingot", 2), result("tfmg:slag")], "superheated")
    mixing("tin_ingot", item("crude_tin_ingot", 2) + tag("c:rods/wooden"), [result("tin_ingot", 2), {"id": "tfmg:slag", "chance": 0.25}], "heated")
    mixing("bronze_ingot", tag("c:ingots/copper", 7) + tag("c:ingots/tin"), [result("bronze_ingot", 8)], "heated")
    shaped(CREATE / "crafting/curiosities/peculiar_bell.json", ["I", "P"], {"I": {"tag": "c:storage_blocks/bronze"}, "P": {"tag": "c:plates/bronze"}},
           {"count": 1, "id": "create:peculiar_bell"})
    shaped(CREATE / "crafting/kinetics/mechanical_bearing.json", [" B ", "PCP", " I "],
           {"B": {"tag": "minecraft:wooden_slabs"}, "C": {"item": "create:andesite_casing"}, "I": {"item": "create:shaft"}, "P": {"tag": "c:plates/bronze"}},
           {"count": 1, "id": "create:mechanical_bearing"})
    shaped(USES / "bell.json", [" S ", "BBB", "B B"], {"S": {"tag": "c:rods/wooden"}, "B": {"tag": "c:ingots/bronze"}}, {"count": 1, "id": "minecraft:bell"})
    mixing("solder", tag("c:ingots/tin") + tag("c:ingots/lead"), [result("solder", 8)], "heated")
    board = {"item": "tfmg:unfinished_circuit_board"}
    write(TFMG / "sequenced_assembly/unfinished_circuit_board.json", {
        "type": "create:sequenced_assembly", "ingredient": {"item": "tfmg:etched_circuit_board"}, "loops": 4, "results": [{"id": "tfmg:circuit_board"}],
        "sequence": [{"type": "create:deploying", "ingredients": [board, {"item": part}], "results": [{"id": "tfmg:unfinished_circuit_board"}]}
                     for part in ("tfmg:capacitor", "tfmg:resistor", "tfmg:transistor", "tfmg:resistor", "fundamentals:solder")],
        "transitional_item": {"id": "tfmg:unfinished_circuit_board"}})


def tfmg_ores():
    blocks = {f"{host}{metal}_ore": mineral for metal, mineral in TFMG_ORES.items() for host in ("", "deepslate_")} | TFMG_STONES
    for block, mineral in blocks.items():
        write(TFMG_LOOT / f"{block}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [silk_or_raw(f"tfmg:{block}", mineral)]}]})
    for raw, mineral in TFMG_RAW.items():
        write(USES / f"raw_{mineral}_from_{raw.split(':')[1]}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                                     "ingredients": [{"item": raw}], "result": {"id": f"fundamentals:raw_{mineral}"}})
    with zipfile.ZipFile(TFMG_JAR) as jar:
        for entry in jar.namelist():
            # lead, lithium and nickel come out of their own chains here, never straight out of a furnace, from whatever ore or tag
            if entry.startswith(("data/tfmg/recipe/smelting/", "data/tfmg/recipe/blasting/")) and entry.endswith(".json") \
                    and json.loads(jar.read(entry)).get("result", {}).get("id") in {f"tfmg:{metal}_ingot" for metal in TFMG_ORES}:
                disabled(TFMG / entry[len("data/tfmg/recipe/"):])


def rocks():
    ores = {"crimsite": [("fundamentals:raw_hematite", 0.4)], "asurine": [("fundamentals:raw_smithsonite", 0.3)],
            "ochrum": [("minecraft:raw_gold", 0.2)], "veridium": [("fundamentals:raw_chalcopyrite", 0.4), ("fundamentals:raw_malachite", 0.4)]}
    for rock, yields in ores.items():
        results = [{"id": ore, "chance": chance} for ore, chance in yields]
        crushing(rock, {"item": f"create:{rock}"}, results)
        crushing(f"{rock}_recycling", {"tag": f"create:stone_types/{rock}"}, results)
    for name, ingredient in (("tuff", {"item": "minecraft:tuff"}), ("tuff_recycling", {"tag": "create:stone_types/tuff"})):
        crushing(name, ingredient, [{"id": "minecraft:flint", "chance": 0.25}], 350)
    # TFMG Community Edition crushes its galena in its own namespace, to crushed lead; ours frees the mineral
    write(TFMG / "crushing/galena.json", {"type": "create:crushing", "ingredients": [{"item": "tfmg:galena"}],
                                            "results": [{"id": "fundamentals:raw_galena", "chance": 0.4}]})
    write(CREATE / "splashing/gravel.json", {"type": "create:splashing", "ingredients": [{"item": "minecraft:gravel"}],
                                             "results": [{"id": "minecraft:flint", "chance": 0.25}, {"id": "fundamentals:raw_magnetite", "chance": 0.02}]})


def loot():
    modifiers = DATA / "loot_modifiers"
    shutil.rmtree(modifiers, ignore_errors=True)
    common = [{"id": f"#c:{name}", "required": False} for name in ("ingots/iron", "nuggets/iron", "storage_blocks/iron", "raw_materials/iron", "storage_blocks/raw_iron")]
    write(DATA / "tags/item/scarce_in_chests.json", {"replace": False, "values": common + [
        "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots", "minecraft:iron_horse_armor",
        "minecraft:iron_sword", "minecraft:iron_axe", "minecraft:iron_pickaxe", "minecraft:iron_shovel", "minecraft:iron_hoe", "minecraft:shears"]})
    write(modifiers / "scarce_iron_in_chests.json", {"type": "fundamentals:scarce_in_chests", "conditions": [],
                                                    "items": "#fundamentals:scarce_in_chests", "keep": 0.25})
    chests = lambda *names: [f"minecraft:chests/{name}" for name in names]
    pool = lambda *entries: [{"item": ns(id), "weight": weight, "min": low, "max": high} for id, weight, low, high in entries]
    tiers = {
        "common_metals_in_chests": (chests("village/", "abandoned_mineshaft", "simple_dungeon", "shipwreck_supply", "shipwreck_treasure", "ruined_portal",
                                           "underwater_ruin_small", "underwater_ruin_big") + [f"betterdungeons:{d}/chests/" for d in ("skeleton_dungeon", "small_dungeon", "small_nether_dungeon", "spider_dungeon", "zombie_dungeon")], 0.12,
                                    pool(("tin_nugget", 4, 1, 4), ("tfmg:lead_nugget", 3, 1, 4), ("create:zinc_nugget", 3, 1, 4), ("tfmg:nickel_nugget", 2, 1, 3),
                                         ("bronze_nugget", 2, 1, 4), ("tin_ingot", 1, 1, 1), ("bronze_ingot", 1, 1, 1))),
        "hard_metals_in_chests": (chests("stronghold_corridor", "stronghold_crossing", "stronghold_library", "desert_pyramid", "jungle_temple",
                                         "bastion_bridge", "bastion_hoglin_stable", "bastion_other", "bastion_treasure", "nether_bridge", "trial_chambers/",
                                         "woodland_mansion", "pillager_outpost", "buried_treasure")
                                  + ["betterstrongholds:chests/", "betterdeserttemples:chests/", "betterjungletemples:chests/", "betterfortresses:chests/"], 0.10,
                                  pool(("silver_nugget", 4, 1, 4), ("cobalt_nugget", 3, 1, 3), ("silver_ingot", 1, 1, 2), ("cobalt_ingot", 1, 1, 1),
                                       ("tungsten_ingot", 1, 1, 1), ("molybdenum_ingot", 1, 1, 1), ("platinum_nugget", 1, 1, 1))),
        "rare_metals_in_chests": (chests("end_city_treasure", "ancient_city"), 0.20,
                                  pool(*[(f"{ree}_oxide", 2, 1, 2) for ree in ("lanthanum", "cerium", "praseodymium", "neodymium", "samarium", "europium", "gadolinium",
                                                                                "terbium", "dysprosium", "holmium", "erbium", "thulium", "ytterbium", "lutetium", "yttrium", "scandium")],
                                       *[(f"{ree}_ingot", 1, 1, 1) for ree in ("lanthanum", "cerium", "praseodymium", "neodymium", "samarium", "gadolinium",
                                                                                "terbium", "dysprosium", "yttrium", "scandium", "didymium")],
                                       *[(f"{pgm}_nugget", 2, 1, 3) for pgm in PGMS], ("rhenium_ingot", 1, 1, 1))),
    }
    for name, (tables, chance, entries) in tiers.items():
        write(modifiers / f"{name}.json", {"type": "fundamentals:add_to_chests", "conditions": [], "tables": tables, "chance": chance, "pool": entries})
    swaps = {"iron_golem_scrap": ("minecraft:entities/iron_golem", "minecraft:iron_ingot", "minecraft:iron_nugget"),
             "drowned_malachite": ("minecraft:entities/drowned", "minecraft:copper_ingot", "fundamentals:raw_malachite")}
    for name, (table, old, new) in swaps.items():
        write(modifiers / f"{name}.json", {"type": "fundamentals:swap_drop", "from": old, "to": new,
                                           "conditions": [{"condition": "neoforge:loot_table_id", "loot_table_id": table}]})
    write(DATA.parent / "neoforge/loot_modifiers/global_loot_modifiers.json", {
        "replace": False, "entries": [f"fundamentals:{path.stem}" for path in sorted(modifiers.glob("*.json"))]})


def superalloy(extra=(), count=7):
    return (item("tfmg:nickel_ingot", 6) + item("cobalt_ingot") + item("chromium_ingot") + item("tungsten_ingot") + tag("c:nuggets/aluminum", 5)
            + item("rhenium_nugget", 2) + list(extra) + argon()), [result("superalloy_ingot", count)]


def alloys():
    mixing("superalloy", *superalloy(), "superheated")
    mixing("molybdenum_steel", item("molybdenum_oxide") + tag("c:storage_blocks/steel", 6), [result("molybdenum_steel_ingot", 54)], "superheated")
    mixing("mcraly_powder", item("tfmg:nickel_ingot", 4) + item("cobalt_ingot", 2) + item("chromium_ingot") + tag("c:ingots/aluminum") + item("yttrium_nugget")
           + argon(), [result("mcraly_powder", 8)], "superheated")
    shaped(TFMG / "crafting/turbine_blade.json", ["IYI", "ISI", "IBI"],
           {"S": {"item": "create:shaft"}, "I": {"tag": "c:plates/superalloy"}, "Y": {"item": "fundamentals:yttria_stabilised_zirconia"},
            "B": {"item": "fundamentals:mcraly_powder"}},
           {"count": 1, "id": "tfmg:turbine_blade"})
    write(TFMG / "item_application/heavy_machinery_casing.json", {"type": "create:item_application",
          "ingredients": [{"item": "tfmg:steel_casing"}, {"tag": "c:plates/molybdenum_steel"}], "results": [{"id": "tfmg:heavy_machinery_casing"}]})


def thermometry():
    mixing("mercury", item("raw_cinnabar") + [fluid("tfmg:air", 250)], [result("mercury")], "heated")
    mixing("chromel", item("tfmg:nickel_ingot", 9) + item("chromium_ingot"), [result("chromel_ingot", 10)], "superheated")
    mixing("alumel", item("tfmg:nickel_ingot", 9) + tag("c:nuggets/aluminum", 4), [result("alumel_ingot", 9)], "superheated")


def silicon():
    electrodes = ("tfmg:electrode", "tfmg:electrode")
    write(USES / "metallurgical_silicon.json", {
        "type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:firebrick_lined_vat"], "min_size": 1, "processing_time": 200,
        "machines": ["tfmg:graphite_electrode"] * 3, "ingredients": tag("c:gems/quartz", 3) + [[{"item": "tfmg:coal_coke"}, {"item": "minecraft:charcoal"}]],
        "results": [result_fluid("tfmg:liquid_silicon", 90), result_fluid("tfmg:furnace_gas", 250)]})
    disabled(TFMG / "industrial_blasting/silicon.json")
    write(ASSETS.parent / "tfmg/lang/en_us.json", {"item.tfmg.silicon_ingot": "Metallurgical Silicon"})
    mixing("crude_trichlorosilane", item("tfmg:silicon_ingot") + [fluid("chlorine", 750), fluid("tfmg:hydrogen", 250)],
           [result_fluid("crude_trichlorosilane", 500)], "heated")
    mixing("crude_trichlorosilane_from_tetrachloride", item("tfmg:silicon_ingot") + [fluid("silicon_tetrachloride", 750), fluid("tfmg:hydrogen", 500)],
           [result_fluid("crude_trichlorosilane", 1000)], "heated")
    write(USES / "trichlorosilane.json", {"type": "tfmg:distillation", "ingredients": [fluid("crude_trichlorosilane", 200)],
                                          "results": [result_fluid("trichlorosilane", 170), result_fluid("silicon_tetrachloride", 30)]})
    pgm_vat("polysilicon", [fluid("trichlorosilane", 1000), fluid("tfmg:hydrogen", 500)],
            [result("polysilicon", 2), result_fluid("hydrochloric_acid", 250), result_fluid("silicon_tetrachloride", 250)], machines=electrodes, heat=None, folder=USES)
    mixing("silicon_boule", item("polysilicon", 4) + item("fused_quartz") + argon(), [result("silicon_boule")], "superheated")
    write(USES / "silicon_wafer.json", {"type": "create:cutting", "ingredients": item("silicon_boule"), "processing_time": 200, "results": [result("silicon_wafer", 8)]})


def semiconductors():
    common.mixing(TFMG / "mixing/n_semiconductor.json", item("silicon_wafer", 4) + item("white_phosphorus"), [result("tfmg:n_semiconductor", 4)], "heated")
    common.mixing(TFMG / "mixing/p_semiconductor.json", item("silicon_wafer", 4) + item("boric_acid"), [result("tfmg:p_semiconductor", 4)], "heated")
    with zipfile.ZipFile(TFMG_JAR) as jar:
        transistor = json.loads(jar.read("data/tfmg/recipe/sequenced_assembly/transistor.json"))
    for stack in transistor["results"]:
        if stack["id"] == "tfmg:silicon_ingot":
            stack["id"] = "fundamentals:silicon_wafer"
    write(TFMG / "sequenced_assembly/transistor.json", transistor)
    unfinished = {"item": "tfmg:unfinished_transistor"}
    write(USES / "transistor_from_germanium.json", {
        "type": "create:sequenced_assembly", "ingredient": {"item": "tfmg:plastic_sheet"}, "loops": 1,
        "results": [{"id": "tfmg:transistor", "count": 4}], "transitional_item": {"id": "tfmg:unfinished_transistor"},
        "sequence": [{"type": "create:deploying", "ingredients": [unfinished, part], "results": [{"id": "tfmg:unfinished_transistor"}]}
                     for part in ({"tag": "c:nuggets/germanium"}, {"tag": "c:nuggets/indium"}, {"tag": "c:nuggets/indium"}, {"tag": "c:wires/copper"})]})


def zinc_residues():
    electrodes = ("tfmg:electrode", "tfmg:electrode")
    pgm_vat("zinc_leach_liquor", item("zinc_oxide", 2) + [fluid("tfmg:sulfuric_acid", 500), fluid("minecraft:water", 500)],
            [result_fluid("zinc_leach_liquor", 1000), {"id": "fundamentals:zinc_leach_residue", "chance": 0.2}], folder=USES)
    mixing("zinc_sulfate_liquor", [fluid("zinc_leach_liquor", 1000)] + tag("c:nuggets/zinc"),
           [result_fluid("zinc_sulfate_liquor", 1000), {"id": "fundamentals:copper_cement", "chance": 0.2}, {"id": "fundamentals:cobalt_cake", "chance": 0.1},
            {"id": "fundamentals:cadmium_sponge", "chance": 0.2}], "heated")
    pgm_vat("zinc_electrowinning", [fluid("zinc_sulfate_liquor", 500)],
            [result("create:zinc_ingot"), result_fluid("tfmg:sulfuric_acid", 250), {"id": "fundamentals:anode_mud", "chance": 0.05}],
            machines=electrodes, heat=None, folder=USES)
    pgm_vat("zinc_leach_liquor_from_residue", item("zinc_leach_residue", 2) + [fluid("tfmg:sulfuric_acid", 500), fluid("ammonia", 100)],
            [result_fluid("zinc_leach_liquor", 500), result("jarosite"), result("lead_silver_residue")], folder=USES)
    write(DATA / "recipe/bloomery/lead_from_lead_silver_residue.json", {"type": "fundamentals:bloomery", "ingredient": {"item": "fundamentals:lead_silver_residue"},
                                                                       "result": {"id": "fundamentals:lead_bullion_ingot", "count": 1}, "byproduct": {"id": "tfmg:slag", "count": 1}})
    write(USES / "copper_from_copper_cement.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:copper_cement"},
                                                     "result": {"id": "minecraft:copper_ingot"}, "experience": 0.1, "cookingtime": 100})
    mixing("cobalt_sulfate_from_cobalt_cake", item("cobalt_cake") + [fluid("tfmg:sulfuric_acid", 250)], [result("cobalt_sulfate")], "heated")
    mixing("manganese_sulfate_from_anode_mud", item("anode_mud") + item("tfmg:coal_coke") + [fluid("tfmg:sulfuric_acid", 500)],
           [result("manganese_sulfate", 2), result_fluid("tfmg:carbon_dioxide", 250)], "heated")
    mixing("mercury_from_calomel", item("calomel") + item("tfmg:limesand"), [result("mercury")], "heated")
    shaped(USES / "jarosite_block.json", ["###", "###", "###"], {"#": {"item": "fundamentals:jarosite"}}, {"count": 1, "id": "fundamentals:jarosite_block"})
    write(USES / "cadmium_ingot.json", {"type": "create:compacting", "heat_requirement": "heated", "ingredients": item("cadmium_sponge"),
                                        "results": [result("cadmium_ingot")]})
    mixing("cadmium_yellow", item("cadmium_ingot") + item("tfmg:sulfur_dust", 2), [result("minecraft:yellow_dye", 6)], "heated")
    mixing("germanium_tetrachloride", item("zinc_leach_residue", 2) + [fluid("hydrochloric_acid", 500), fluid("chlorine", 100)],
           [result_fluid("germanium_tetrachloride", 100)], "heated")
    mixing("germanium_oxide", [fluid("germanium_tetrachloride", 250), fluid("minecraft:water", 500)], [result("germanium_oxide"), result_fluid("hydrochloric_acid", 250)])
    vat("germanium_ingot", item("germanium_oxide", 2), "tfmg:hydrogen", 500, [result("germanium_ingot", 2)])
    mixing("indium_sulfate_liquor", item("zinc_leach_residue", 2) + [fluid("tfmg:sulfuric_acid", 500)], [result_fluid("indium_sulfate_liquor", 500)], "heated")
    pgm_vat("indium_extraction", [fluid("indium_sulfate_liquor", 1000), fluid("p204", 250), fluid("hydrochloric_acid", 100)],
            [result_fluid("indium_chloride_liquor", 100), result_fluid("zinc_leach_liquor", 900), result_fluid("p204", 245)], heat=None, folder=USES)
    mixing("indium_sponge", [fluid("indium_chloride_liquor", 100)] + tag("c:nuggets/zinc", 2), [result("indium_sponge")])
    pgm_vat("indium_ingot", item("indium_sponge", 2), [result("indium_ingot", 2)], machines=electrodes, heat=None, folder=USES)
    mixing("indium_tin_oxide", tag("c:ingots/indium") + tag("c:nuggets/tin") + [fluid("tfmg:air", 250)], [result("indium_tin_oxide", 2)], "superheated")
    shaped(USES / "segmented_display_from_indium_tin_oxide.json", ["WGW", "KAK", "WCW"],
           {"A": {"item": "tfmg:industrial_aluminum_casing"}, "C": {"item": "tfmg:circuit_board"}, "G": {"item": "minecraft:black_stained_glass_pane"},
            "K": {"item": "fundamentals:indium_tin_oxide"}, "W": {"tag": "c:wires/copper"}},
           {"count": 8, "id": "tfmg:segmented_display"})


def gallium():
    electrodes = ("tfmg:electrode", "tfmg:electrode")
    pgm_vat("sodium_gallate_liquor", [fluid("spent_bayer_liquor", 1000)] + item("mercury"),
            [result_fluid("sodium_gallate_liquor", 50), result_fluid("caustic_soda", 950), {"id": "fundamentals:mercury", "chance": 0.95}],
            machines=electrodes, heat=None, folder=USES)
    pgm_vat("gallium", [fluid("sodium_gallate_liquor", 250)], [result("gallium_nugget", 2), result_fluid("caustic_soda", 200)],
            machines=electrodes, heat=None, folder=USES)
    pgm_vat("led_chip", tag("c:nuggets/gallium", 2) + tag("c:nuggets/indium") + item("sapphire_wafer") + [fluid("ammonia", 250)], [result("led_chip", 2)], folder=USES)
    mixing("light_bulb_led", item("led_chip") + item("yttrium_oxide") + item("cerium_oxide") + item("create:framed_glass") + tag("c:nuggets/copper", 2),
           [result("tfmg:light_bulb", 6)])


def manganese():
    mixing("ferromanganese", item("raw_pyrolusite", 2) + item("tfmg:coal_coke") + tag("c:nuggets/iron") + tag("tfmg:flux"),
           [result("ferromanganese_ingot"), result("tfmg:slag")], "superheated")
    mixing("manganese_steel", item("ferromanganese_ingot") + tag("c:ingots/steel", 6), [result("manganese_steel_ingot", 7)], "superheated")
    with zipfile.ZipFile(TFMG_JAR) as jar:
        plate = json.loads(jar.read("data/tfmg/recipe/sequenced_assembly/heavy_plate.json"))
    write(USES / "heavy_plate_from_manganese_steel.json", {**plate, "ingredient": {"tag": "c:ingots/manganese_steel"}, "results": [{"id": "tfmg:heavy_plate", "count": 2}]})


def galvanizing():
    mixing("galvanized_steel_plate", item("tfmg:heavy_plate", 4) + tag("c:nuggets/zinc"), [result("galvanized_steel_plate", 4)], "heated")
    write(DATA.parent / "c/tags/item/plates/steel.json", {"replace": False, "values": ["fundamentals:galvanized_steel_plate"]})


def tungsten():
    for ore in ("wolframite", "scheelite"):
        write(USES / f"{ore}_concentrate.json", {"type": "create:splashing", "ingredients": item(f"raw_{ore}"), "results": [{"id": f"fundamentals:{ore}_concentrate", "chance": 0.75}]})
    pgm_vat("sodium_tungstate_liquor", item("wolframite_concentrate", 2) + [fluid("caustic_soda", 500)], [result_fluid("sodium_tungstate_liquor", 500)], folder=USES)
    mixing("sodium_tungstate_liquor_from_soda_ash", item("wolframite_concentrate", 2) + item("soda_ash", 2) + [fluid("minecraft:water", 500)],
           [result_fluid("sodium_tungstate_liquor", 500)], "superheated")
    mixing("tungstic_acid", item("scheelite_concentrate", 2) + [fluid("hydrochloric_acid", 500)], [result("tungstic_acid", 2)], "heated")
    mixing("ammonium_paratungstate", [fluid("sodium_tungstate_liquor", 500), fluid("ammonia", 250)], [result("ammonium_paratungstate", 2)], "heated")
    mixing("ammonium_paratungstate_from_tungstic_acid", item("tungstic_acid", 2) + [fluid("ammonia", 250)], [result("ammonium_paratungstate", 2)], "heated")
    write(USES / "tungsten_oxide.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:ammonium_paratungstate"},
                                         "result": {"id": "fundamentals:tungsten_oxide"}, "experience": 0.2, "cookingtime": 100})
    vat("tungsten_ingot", item("tungsten_oxide", 2), "tfmg:hydrogen", 500, [result("tungsten_ingot", 2)])
    mixing("tungsten_carbide", item("tungsten_ingot") + tag("minecraft:coals", 2), [result("tungsten_carbide", 2)], "superheated")
    # Drawn on the stonecutter as The Factory's wire is: alone in a crafting grid the ingot breaks into nuggets.
    write(USES / "tungsten_filament.json", {"type": "minecraft:stonecutting", "ingredient": {"item": "fundamentals:tungsten_ingot"}, "result": result("tungsten_filament", 4)})
    shaped(TFMG / "crafting/materials/light_bulb.json", ["CWC", "CGC", "NNN"],
           {"C": {"tag": "c:nuggets/copper"}, "G": {"item": "create:framed_glass"}, "N": {"tag": "c:nuggets/steel"}, "W": {"item": "fundamentals:tungsten_filament"}},
           {"count": 2, "id": "tfmg:light_bulb"})
    mixing("light_bulb_argon", item("tungsten_filament") + item("create:framed_glass") + tag("c:nuggets/copper", 4) + tag("c:nuggets/steel", 3) + argon(50),
           [result("tfmg:light_bulb", 3)])
    mixing("light_bulb_halogen", item("tungsten_filament") + tag("c:gems/quartz") + item("molybdenum_ingot") + tag("c:nuggets/steel", 3)
           + [fluid("bromine", 10)], [result("tfmg:light_bulb", 4)])
    shaped(CREATE / "crafting/kinetics/mechanical_drill.json", [" A ", "AIA", " C "],
           {"A": {"item": "create:andesite_alloy"}, "C": {"item": "create:andesite_casing"}, "I": {"item": "fundamentals:tungsten_carbide"}},
           {"count": 1, "id": "create:mechanical_drill"})


def more_sinks():
    # A plain flue vents the coke ovens' carbon dioxide from the start; ceria only makes a catalytic exhaust, the three-way pair below.
    shaped(TFMG / "crafting/materials/exhaust.json", ["BPB", "BPB", "CPC"],
           {"B": {"item": "minecraft:iron_bars"}, "C": {"tag": "c:ingots/cast_iron"}, "P": {"item": "tfmg:cast_iron_pipe"}},
           {"count": 1, "id": "tfmg:exhaust"})
    shaped(USES / "exhaust_three_way.json", ["ETE", "PKP", "CRC"],
           {"T": {"tag": "c:nuggets/platinum"}, "K": {"tag": "c:nuggets/palladium"}, "R": {"tag": "c:nuggets/rhodium"},
            "C": {"tag": "c:ingots/cast_iron"}, "P": {"item": "tfmg:cast_iron_pipe"}, "E": {"item": "fundamentals:cerium_oxide"}},
           {"count": 2, "id": "tfmg:exhaust"})
    for oxide, glass in (("neodymium", "purple"), ("holmium", "yellow")):
        shaped(USES / f"{oxide}_glass.json", ["GGG", "GEG", "GGG"], {"G": {"tag": "c:glass_blocks/colorless"}, "E": {"item": f"fundamentals:{oxide}_oxide"}},
               {"count": 8, "id": f"minecraft:{glass}_stained_glass"})


def chromium():
    write(USES / "soda_ash.json", {"type": "minecraft:smelting", "category": "misc", "ingredient": {"item": "fundamentals:raw_trona"},
                                   "result": {"id": "fundamentals:soda_ash"}, "experience": 0.1, "cookingtime": 200})
    mixing("ferrochrome", item("chromite_concentrate", 2) + item("tfmg:coal_coke") + tag("tfmg:flux"), [result("ferrochrome_ingot"), result("tfmg:slag")], "superheated")
    mixing("stainless_steel", item("ferrochrome_ingot", 3) + item("tfmg:nickel_ingot") + tag("c:ingots/steel", 6), [result("stainless_steel_ingot", 10)], "superheated")
    mixing("stainless_steel_from_ferronickel", item("ferrochrome_ingot", 3) + item("ferronickel_ingot", 3) + tag("c:ingots/steel", 4),
           [result("stainless_steel_ingot", 10)], "superheated")
    shaped(TFMG / "crafting/materials/steel_chemical_vat.json", ["PPP", "NTN", "PPP"],
           {"N": {"tag": "c:plates/stainless_steel"}, "P": {"item": "tfmg:heavy_plate"}, "T": {"item": "tfmg:steel_fluid_tank"}},
           {"count": 2, "id": "tfmg:steel_chemical_vat"})
    shaped(TFMG / "crafting/materials/flarestack.json", ["SPS", "BPB", "CPC"],
           {"B": {"item": "minecraft:iron_bars"}, "C": {"tag": "c:ingots/stainless_steel"}, "P": {"item": "tfmg:cast_iron_pipe"}, "S": {"item": "minecraft:flint_and_steel"}},
           {"count": 1, "id": "tfmg:flarestack"})
    # the chromite roast is oxidising: soda and air turn its chromium(III) to chromate
    mixing("sodium_chromate", item("chromite_concentrate") + item("soda_ash", 2) + [fluid("tfmg:air", 500)], [result("sodium_chromate", 2)], "heated")
    mixing("sodium_dichromate", item("sodium_chromate", 2) + [{"type": "neoforge:single", "amount": 250, "fluid": "tfmg:sulfuric_acid"}], [result("sodium_dichromate")])
    mixing("chromium_oxide", item("sodium_dichromate") + tag("minecraft:coals"), [result("chromium_oxide"), result("soda_ash")], "heated")
    write(USES / "aluminium_powder.json", {"type": "create:milling", "ingredients": tag("c:ingots/aluminum"), "processing_time": 200,
                                           "results": [result("aluminium_powder", 2)]})
    mixing("chromium_ingot", item("chromium_oxide") + item("aluminium_powder"), [result("chromium_ingot"), result("tfmg:slag")], "superheated")
    write(USES / "chrome_oxide_green.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": item("chromium_oxide"),
                                             "result": result("minecraft:green_dye", 2)})


def rock_salt():
    write(USES / "salt_from_halite_milling.json", {"type": "create:milling", "ingredients": item("raw_halite"), "processing_time": 200,
                                                   "results": [result("salt", 2)]})
    write(USES / "salt_from_halite_crushing.json", {"type": "create:crushing", "ingredients": item("raw_halite"), "processing_time": 250,
                                                    "results": [result("salt", 2), {"id": "fundamentals:salt", "chance": 0.5}, XP_NUGGET]})


def titanium():
    electrodes = ("tfmg:electrode", "tfmg:electrode")
    mixing("titania_slag", item("raw_ilmenite", 4) + item("tfmg:coal_coke"), [result("titania_slag", 2), result("tfmg:cast_iron_ingot")], "superheated")
    for feed in ("raw_rutile", "titania_slag"):
        mixing(f"titanium_tetrachloride_from_{feed.removeprefix('raw_')}", item(feed, 2) + item("tfmg:coal_coke") + [fluid("chlorine", 1000)],
               [result_fluid("titanium_tetrachloride", 500)], "heated")
    mixing("magnesium_chloride", [fluid("seawater", 1000), fluid("hydrochloric_acid", 250)] + item("tfmg:limesand"), [result("magnesium_chloride")], "heated")
    mixing("magnesium_chloride_from_bittern", [fluid("bittern", 500)], [result("magnesium_chloride")], "heated")
    pgm_vat("magnesium_ingot", item("magnesium_chloride", 2), [result("magnesium_ingot", 2), result_fluid("chlorine", 500)], machines=electrodes, folder=USES)
    pgm_vat("titanium_sponge", item("magnesium_ingot", 4) + [fluid("titanium_tetrachloride", 500)] + argon(),
            [result("titanium_sponge", 2), result("magnesium_chloride", 4)], folder=USES)
    pgm_vat("titanium_ingot", item("titanium_sponge", 2) + argon(), [result("titanium_ingot", 2)], machines=electrodes, heat="superheated", folder=USES)
    mixing("titanium_oxide", [fluid("titanium_tetrachloride", 250), fluid("tfmg:air", 1000)], [result("titanium_oxide"), result_fluid("chlorine", 500)], "heated")
    write(USES / "titanium_white.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": item("titanium_oxide"),
                                         "result": result("minecraft:white_dye", 4)})
    shaped(USES / "turbine_engine_from_titanium.json", ["OOO", "PHP", "OOO"],
           {"H": {"item": "tfmg:heavy_machinery_casing"}, "O": {"tag": "c:plates/titanium"}, "P": {"item": "tfmg:aluminum_pipe"}},
           {"count": 4, "id": "tfmg:turbine_engine"})


def zirconium():
    electrodes = ("tfmg:electrode", "tfmg:electrode")
    mixing("crude_zirconium_tetrachloride", item("zircon_concentrate", 2) + item("tfmg:coal_coke") + [fluid("chlorine", 1000)],
           [result("crude_zirconium_tetrachloride", 2)], "heated")
    mixing("zirconium_oxide", item("crude_zirconium_tetrachloride") + [fluid("minecraft:water", 500)], [result("zirconium_oxide"), result_fluid("hydrochloric_acid", 250)], "heated")
    mixing("zirconium_tetrachloride", item("crude_zirconium_tetrachloride", 4) + item("salt"),
           [result("zirconium_tetrachloride", 4), {"id": "fundamentals:hafnium_tetrachloride", "chance": 0.1}, {"id": "fundamentals:salt", "chance": 0.9}], "heated")
    for metal in ("zirconium", "hafnium"):
        pgm_vat(f"{metal}_sponge", item(f"{metal}_tetrachloride") + item("magnesium_ingot", 2) + argon(),
                [result(f"{metal}_sponge"), result("magnesium_chloride", 2)], folder=USES)
        pgm_vat(f"{metal}_ingot", item(f"{metal}_sponge", 2) + argon(), [result(f"{metal}_ingot", 2)], machines=electrodes, heat="superheated", folder=USES)
    mixing("yttria_stabilised_zirconia", item("zirconium_oxide", 12) + item("yttrium_oxide"), [result("yttria_stabilised_zirconia", 13)], "superheated")
    shaped(TFMG / "crafting/materials/casting_basin.json", ["BPB", "CZC", "CCC"],
           {"B": {"item": "tfmg:fireproof_brick"}, "C": {"tag": "c:ingots/cast_iron"}, "P": {"item": "tfmg:cast_iron_pipe"}, "Z": {"item": "tfmg:fireclay_ball"}},
           {"count": 1, "id": "tfmg:casting_basin"})
    shaped(USES / "white_terracotta_from_zircon.json", ["TTT", "TZT", "TTT"], {"T": {"item": "minecraft:terracotta"}, "Z": {"item": "fundamentals:zircon_concentrate"}},
           {"count": 8, "id": "minecraft:white_terracotta"})
    shaped(USES / "steel_chemical_vat_from_zirconium.json", ["PPP", "NTN", "PPP"],
           {"N": {"tag": "c:plates/zirconium"}, "P": {"item": "tfmg:heavy_plate"}, "T": {"item": "tfmg:steel_fluid_tank"}},
           {"count": 4, "id": "tfmg:steel_chemical_vat"})
    mixing("superalloy_with_hafnium", *superalloy(item("hafnium_nugget"), 9), "superheated")


def beryllium():
    mixing("beryl_frit", item("raw_beryl", 2) + [fluid("minecraft:water", 250)], [result("beryl_frit", 2)], "superheated")
    mixing("beryl_frit_from_emerald", item("minecraft:emerald") + [fluid("minecraft:water", 250)], [{"id": "fundamentals:beryl_frit", "chance": 0.5}], "superheated")
    mixing("beryllium_sulfate_liquor", item("beryl_frit", 2) + [fluid("tfmg:sulfuric_acid", 500)], [result_fluid("beryllium_sulfate_liquor", 500)], "heated")
    mixing("beryllium_sulfate_liquor_from_bertrandite", item("raw_bertrandite", 4) + [fluid("tfmg:sulfuric_acid", 500)],
           [result_fluid("beryllium_sulfate_liquor", 250)], "heated")
    mixing("beryllium_hydroxide", [fluid("beryllium_sulfate_liquor", 500), fluid("ammonia", 250)], [result("beryllium_hydroxide", 2)])
    mixing("ammonium_fluoroberyllate", item("beryllium_hydroxide", 2) + [fluid("hydrofluoric_acid", 500), fluid("ammonia", 250)], [result("ammonium_fluoroberyllate", 2)])
    for feed, made in (("ammonium_fluoroberyllate", "beryllium_fluoride"), ("beryllium_hydroxide", "beryllium_oxide")):
        write(USES / f"{made}.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": f"fundamentals:{feed}"},
                                      "result": {"id": f"fundamentals:{made}"}, "experience": 0.3, "cookingtime": 100})
    pgm_vat("beryllium_pebbles", item("beryllium_fluoride", 2) + item("magnesium_ingot", 2) + argon(), [result("beryllium_pebbles", 2), result("tfmg:slag")],
            heat="superheated", folder=USES)
    mixing("beryllium_ingot", item("beryllium_pebbles", 2) + argon(), [result("beryllium_ingot", 2)], "superheated")
    mixing("beryllium_copper", item("beryllium_nugget") + tag("c:ingots/copper", 5), [result("beryllium_copper_ingot", 5)], "heated")
    mixing("beryllium_copper_from_oxide", item("beryllium_oxide") + tag("c:storage_blocks/copper", 4) + item("tfmg:coal_coke"),
           [result("beryllium_copper_block", 4)], "superheated")
    shaped(USES / "cable_connector_from_beryllium_copper.json", ["OOO", " C ", " N "],
           {"C": {"item": "tfmg:unfinished_insulator"}, "N": {"tag": "c:ingots/beryllium_copper"}, "O": {"tag": "c:nuggets/steel"}},
           {"count": 3, "id": "tfmg:cable_connector"})
    tag_file(DATA / "tags/item/beryllium_dusts.json", [f"fundamentals:{name}" for name in
                                                       ("beryllium_hydroxide", "beryllium_oxide", "beryllium_fluoride", "ammonium_fluoroberyllate", "beryllium_pebbles")])


def uranium():
    mixing("uranyl_sulfate_liquor", item("uraninite_dust", 2) + item("raw_pyrolusite") + [fluid("tfmg:sulfuric_acid", 500)],
           [result_fluid("uranyl_sulfate_liquor", 500)], "heated")
    mixing("yellowcake", [fluid("uranyl_sulfate_liquor", 500), fluid("ammonia", 250)], [result("yellowcake", 2)])
    pgm_vat("uranium_tetrafluoride", item("yellowcake") + [fluid("tfmg:hydrogen", 250), fluid("hydrofluoric_acid", 500)], [result("uranium_tetrafluoride")], folder=USES)
    mixing("potassium_bifluoride", item("tfmg:nitrate_dust", 2) + item("minecraft:charcoal") + [fluid("hydrofluoric_acid", 500)],
           [result("potassium_bifluoride", 2), result_fluid("tfmg:carbon_dioxide", 250)], "heated")
    pgm_vat("fluorine", item("potassium_bifluoride") + [fluid("hydrofluoric_acid", 500)],
            [result_fluid("fluorine", 250), result_fluid("tfmg:hydrogen", 250), {"id": "fundamentals:potassium_bifluoride", "chance": 0.95}],
            machines=("tfmg:electrode", "tfmg:electrode"), folder=USES)  # Moissan's cell is electrolysis at ~10 V, not an arc
    pgm_vat("uranium_hexafluoride", item("uranium_tetrafluoride") + [fluid("fluorine", 250)], [result_fluid("uranium_hexafluoride", 500)], folder=USES)
    write(USES / "uranium_enrichment.json", {
        "type": "tfmg:vat_machine_recipe", "ingredients": [fluid("uranium_hexafluoride", 1000)], "machines": ["tfmg:centrifuge"], "min_size": 1,
        "processing_time": 200, "results": [result_fluid("enriched_uranium_hexafluoride", 250), result_fluid("depleted_uranium_hexafluoride", 750)]})
    pgm_vat("uranium_dioxide", [fluid("enriched_uranium_hexafluoride", 250), fluid("minecraft:water", 250), fluid("tfmg:hydrogen", 250)],
            [result("uranium_dioxide", 2), result_fluid("hydrofluoric_acid", 500)], folder=USES)
    write(USES / "uranium_fuel_pellet.json", {"type": "create:compacting", "heat_requirement": "superheated",
                                              "ingredients": item("uranium_dioxide") + [fluid("tfmg:hydrogen", 50)], "results": [result("uranium_fuel_pellet")]})
    pgm_vat("depleted_uranium_oxide", [fluid("depleted_uranium_hexafluoride", 750), fluid("minecraft:water", 500)],
            [result("depleted_uranium_oxide"), result_fluid("hydrofluoric_acid", 500)], folder=USES)
    mixing("zircaloy", tag("c:ingots/zirconium", 8) + tag("c:nuggets/tin") + argon(), [result("zircaloy_ingot", 8)], "superheated")
    shaped(USES / "zircaloy_tube.json", ["P", "P", "P"], {"P": {"tag": "c:plates/zircaloy"}}, {"count": 2, "id": "fundamentals:zircaloy_tube"})
    write(USES / "boron_carbide.json", {"type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:firebrick_lined_vat"], "min_size": 1, "processing_time": 200,
                                        "machines": ["tfmg:graphite_electrode"] * 3, "ingredients": item("boric_acid", 2) + item("tfmg:coal_coke_dust", 2),
                                        "results": [result("boron_carbide"), result_fluid("tfmg:furnace_gas", 250)]})
    shaped(USES / "uranium_glass.json", ["GGG", "GYG", "GGG"], {"G": {"tag": "c:glass_blocks/colorless"}, "Y": {"item": "fundamentals:yellowcake"}},
           {"count": 8, "id": "minecraft:lime_stained_glass"})
    # Hybrid Aquatic's lures ride the bobber from the off hand; a magnet drags treasure up (magnet.MagnetLure)
    tag_file(DATA.parent / "hybrid_aquatic/tags/item/lure_items.json", [f"fundamentals:{grade}_magnet" for grade in MAGNET_ALLOYS] + ["tfmg:magnet"])
    tag_file(DATA / "tags/item/uranium_dusts.json", [f"fundamentals:{name}" for name in
                                                     ("uraninite_dust", "yellowcake", "uranium_tetrafluoride", "uranium_dioxide", "depleted_uranium_oxide")])
    # The back end: a burnt rod cools a day under water (content.nuclear.SpentFuel), then PUREX takes the uranium back in
    # nitric acid and leaves the fission products as high-level waste, which borosilicate glass locks up for the canister.
    mixing("purex", item("cooled_spent_fuel") + [fluid("nitric_acid", 500)],
           [result("uranium_dioxide"), result_fluid("high_level_waste", 250)], "heated")
    mixing("vitrified_waste", item("borosilicate_glass") + [fluid("high_level_waste", 250)], [result("vitrified_waste")], "superheated")
    write(USES / "waste_canister_vitrified.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                   "ingredients": item("canister") + item("vitrified_waste", 4), "result": {"count": 1, "id": "fundamentals:waste_canister"}})
    write(USES / "waste_canister_spent_fuel.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                    "ingredients": item("canister") + item("cooled_spent_fuel", 2), "result": {"count": 1, "id": "fundamentals:waste_canister"}})
    tag_file(DATA / "tags/block/repository_rock.json", ["#minecraft:deepslate_ore_replaceables", "minecraft:cobbled_deepslate", "minecraft:polished_deepslate",
                                                       "minecraft:deepslate_bricks", "minecraft:deepslate_tiles", "minecraft:tuff", "minecraft:clay"])


def graphite():
    # graphite is floated in the flotation bank, on kerosene; see recipe/flotation
    mixing("graphite", item("graphite_concentrate", 2) + [fluid("hydrofluoric_acid", 250)], [result("graphite", 2)], "heated")
    write(USES / "graphite_thermal.json", {**ARC, "ingredients": item("graphite_concentrate", 4) + argon(), "results": [result("graphite", 4)]})
    write(USES / "graphite_acheson.json", {**ARC, "ingredients": item("tfmg:coal_coke", 2), "results": [result("graphite", 2)]})
    write(USES / "graphite_electrode.json", {"type": "create:compacting", "heat_requirement": "heated",
                                             "ingredients": item("graphite", 4) + [fluid("tfmg:creosote", 100)], "results": [result("tfmg:graphite_electrode")]})
    # A coke block is not an electrode: one is pressed from graphite.
    disabled(TFMG / "graphite_electrode_from_storage_blocks_coal_coke_stonecutting.json")
    write(DATA.parent / "c/tags/item/dusts/graphite.json", {"replace": False, "values": ["fundamentals:graphite"] + optional(["chemica:purified_graphite_flakes"])})


def antimony():
    sulfide_roast("stibnite", "antimony_oxide")
    mixing("antimony_ingot", item("antimony_oxide", 2) + item("minecraft:charcoal") + item("soda_ash"), [result("antimony_ingot", 2), result("tfmg:slag")], "heated")
    mixing("antimonial_lead", tag("c:ingots/lead", 8) + item("antimony_nugget", 3), [result("antimonial_lead_ingot", 8)], "heated")


def niobium_tantalum():
    for feed in ("pyrochlore_concentrate", "niobium_oxide"):
        mixing(f"ferroniobium_from_{feed}", item(feed, 2) + item("aluminium_powder", 2) + item("raw_hematite"),
               [result("ferroniobium_ingot", 2), result("tfmg:slag")], "superheated")
    digest = item("potash") + [fluid("hydrofluoric_acid", 500), fluid("tfmg:sulfuric_acid", 250)]
    mixing("potassium_fluorotantalate", item("columbite_dust", 2) + digest, [result("potassium_fluorotantalate"), result("niobium_oxide")], "heated")
    mixing("niobium_oxide_from_euxenite", item("euxenite_dust", 2) + digest,
           [result("niobium_oxide"), {"id": "fundamentals:potassium_fluorotantalate", "chance": 0.25}, result("heavy_rare_earth_concentrate")], "heated")
    mixing("niobium_oxide_from_loparite", item("loparite_dust", 2) + item("tfmg:coal_coke") + [fluid("chlorine", 1000)],
           [result("niobium_oxide"), result_fluid("titanium_tetrachloride", 250), result_fluid("crude_rare_earth_liquor", 250)], "heated")
    pgm_vat("sodium_ingot", item("salt", 2) + item("calcium_chloride"),
            [result("sodium_ingot"), result_fluid("chlorine", 250), {"id": "fundamentals:calcium_chloride", "chance": 0.9}],
            machines=("tfmg:electrode", "tfmg:electrode"), folder=USES)
    mixing("tantalum_ingot", item("potassium_fluorotantalate", 2) + item("sodium_ingot", 2) + argon(), [result("tantalum_ingot")], "superheated")
    mixing("hsla_steel", item("ferroniobium_nugget") + tag("c:storage_blocks/steel", 2), [result("hsla_steel_ingot", 18)], "superheated")
    with zipfile.ZipFile(TFMG_JAR) as jar:
        plate = json.loads(jar.read("data/tfmg/recipe/sequenced_assembly/heavy_plate.json"))
    write(USES / "heavy_plate_from_hsla_steel.json", {**plate, "ingredient": {"tag": "c:ingots/hsla_steel"}, "results": [{"id": "tfmg:heavy_plate", "count": 2}]})
    mixing("superalloy_with_tantalum", *superalloy(item("tantalum_nugget"), 9), "superheated")
    unfinished = {"item": "tfmg:unfinished_capacitor"}
    write(USES / "tantalum_capacitor.json", {
        "type": "create:sequenced_assembly", "ingredient": {"tag": "c:nuggets/tantalum"}, "loops": 1, "results": [{"id": "tfmg:capacitor", "count": 4}],
        "sequence": [{"type": "create:deploying", "ingredients": [unfinished, part], "results": [{"id": "tfmg:unfinished_capacitor"}]}
                     for part in ({"item": "fundamentals:raw_pyrolusite"}, {"item": "fundamentals:graphite"}, {"tag": "c:nuggets/silver"})],
        "transitional_item": {"id": "tfmg:unfinished_capacitor"}})


def potash():
    mixing("potash", item("raw_sylvite", 2) + [fluid("minecraft:water", 500)], [result("potash", 2), result("salt")], "heated")
    write(DATA.parent / "c/tags/item/dusts/potassium_chloride.json", {"replace": False, "values": ["fundamentals:potash"]})


def gold():
    # panning concentrates native gold but leaves its silver in it: it is electrum
    write(USES / "gold_from_panning.json", {"type": "create:splashing", "ingredients": item("minecraft:raw_gold"), "results": [result("electrum_nugget", 3)]})
    mixing("gold_amalgam", item("minecraft:raw_gold", 2) + item("mercury"), [result("gold_amalgam", 2)])
    mixing("electrum_from_amalgam", item("gold_amalgam"), [result("electrum_ingot"), {"id": "fundamentals:mercury", "chance": 0.45}], "heated")
    # parting splits an ingot of electrum into its gold and its silver, no more metal than went in
    mixing("gold_from_electrum", item("electrum_ingot") + [fluid("chlorine", 250)], [result("minecraft:gold_nugget", 7), result("silver_nugget", 2)], "superheated")
    mixing("gold_from_electrum_in_aqua_regia", item("electrum_ingot") + [fluid("aqua_regia", 500)], [result("minecraft:gold_nugget", 7), result("silver_nugget", 2)], "heated")
    # Native gold carries its silver: melted, raw or crushed, it is electrum, and only parting makes it gold.
    for kind, time in (("smelting", 200), ("blasting", 100)):
        for path, feed in ((DATA.parent / f"minecraft/recipe/gold_ingot_from_{kind}_raw_gold.json", "minecraft:raw_gold"),
                           (CREATE / f"{kind}/gold_ingot_from_crushed.json", "create:crushed_raw_gold")):
            write(path, {"type": f"minecraft:{kind}", "category": "misc", "cookingtime": time, "experience": 0.7,
                         "ingredient": {"item": feed}, "result": result("electrum_ingot")})
    write(CREATE / "splashing/crushed_raw_gold.json", {"type": "create:splashing", "ingredients": item("create:crushed_raw_gold"),
                                                       "results": [result("electrum_nugget", 3)]})
    for block in ("gold_ore", "deepslate_gold_ore"):
        (VANILLA_LOOT / f"{block}.json").unlink(missing_ok=True)
    for block, mineral in (("iron_ore", "hematite"), ("deepslate_iron_ore", "magnetite")):
        write(VANILLA_LOOT / f"{block}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [silk_or_raw(f"minecraft:{block}", mineral)]}]})
    # Iron melts at 1,538 °C, past any furnace: ore and raw iron go to the bloomery or the blast furnace, not into an ingot in a furnace.
    for kind in ("smelting", "blasting"):
        for feed in ("iron_ore", "deepslate_iron_ore", "raw_iron"):
            disabled(DATA.parent / f"minecraft/recipe/iron_ingot_from_{kind}_{feed}.json")
    # Ad Astra's iron ores are hematite on Mars, which is why it is red, and magnetite elsewhere; its gold, like ours, is electrum.
    ad_astra = [{"type": "neoforge:mod_loaded", "modid": "ad_astra"}]
    for body, mineral in (("mars", "hematite"), ("moon", "magnetite"), ("mercury", "magnetite"), ("glacio", "magnetite")):
        write(DATA.parent / f"ad_astra/loot_table/blocks/{body}_iron_ore.json", {"neoforge:conditions": ad_astra, "type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [silk_or_raw(f"ad_astra:{body}_iron_ore", mineral)]}]})
        for kind in ("smelting", "blasting"):
            disabled(DATA.parent / f"ad_astra/recipe/{kind}/iron_ingot_from_{kind}_{body}_iron_ore.json")
    for kind, time in (("smelting", 200), ("blasting", 100)):
        write(DATA.parent / f"ad_astra/recipe/{kind}/gold_ingot_from_{kind}_venus_gold_ore.json", {
            "neoforge:conditions": ad_astra, "type": f"minecraft:{kind}", "category": "misc", "cookingtime": time, "experience": 1.0,
            "ingredient": {"item": "ad_astra:venus_gold_ore"}, "result": result("electrum_ingot")})


def pgm_mixing(name, ingredients, results, heat=None):
    common.mixing(PLATINUM / f"{name}.json", ingredients, results, heat)


def pgm_vat(name, ingredients, results, machines=("tfmg:mixing",), heat="heated", folder=PLATINUM):
    common.vat(folder / f"{name}.json", ingredients, results, machines, heat)


def platinum_feeds():
    write(DATA / "tags/item/platinum_minerals.json", {"replace": False, "values": [f"fundamentals:raw_{m}" for m in ("sperrylite", "cooperite", "braggite")]})
    sand = tag("c:sands/colorless")
    pgm_mixing("nickel_matte", item("roasted_pentlandite", 2) + sand, [result("nickel_matte_dust", 2), result("tfmg:slag")], "superheated")
    # converting is blowing air through the furnace matte: its iron goes to the sand as slag and part of its sulfur as the dioxide
    pgm_mixing("converter_matte", item("nickel_matte_dust", 2) + sand + [fluid("tfmg:air", 500)],
               [result("converter_matte_dust", 2), result("tfmg:slag"), result_fluid("sulfur_dioxide", 250)], "superheated")
    pgm_mixing("converter_matte_with_copper", item("nickel_matte_dust") + item("copper_matte_dust") + sand + [fluid("tfmg:air", 500)],
               [result("converter_matte_dust", 2), result("tfmg:slag"), result_fluid("sulfur_dioxide", 250)], "superheated")
    acid = fluid("tfmg:sulfuric_acid", 500)
    pgm_mixing("matte_leach", item("converter_matte_dust", 2) + [acid],
               [result_fluid("nickel_copper_sulfate", 500), {"id": "fundamentals:platinum_group_concentrate", "chance": 0.1}], "heated")
    pgm_mixing("matte_leach_with_platinum_minerals", item("converter_matte_dust", 2) + tag("fundamentals:platinum_minerals") + [acid],
               [result_fluid("nickel_copper_sulfate", 500), result("platinum_group_concentrate")], "heated")
    pgm_vat("nickel_electrowinning", [fluid("nickel_copper_sulfate", 500)],
            [result("tfmg:nickel_ingot"), {"id": "minecraft:copper_ingot", "chance": 0.5}, result_fluid("tfmg:sulfuric_acid", 250)],
            machines=("tfmg:electrode", "tfmg:electrode"), heat=None)


def platinum_refinery():
    pgm_mixing("ammonia", [fluid("tfmg:hydrogen", 750), fluid("tfmg:air", 250)] + item("raw_magnetite"),
               [result_fluid("ammonia", 500), {"id": "fundamentals:raw_magnetite", "chance": 0.9}], "heated")
    pgm_mixing("ammonium_chloride", [fluid("ammonia", 250), fluid("hydrochloric_acid", 250)], [result("ammonium_chloride", 2)])
    pgm_mixing("aqua_regia", [fluid("hydrochloric_acid", 375), fluid("nitric_acid", 125)], [result_fluid("aqua_regia", 500)])
    pgm_mixing("platinum_palladium_liquor", item("platinum_group_concentrate") + [fluid("aqua_regia", 500)],
               [result_fluid("platinum_palladium_liquor", 500), {"id": "fundamentals:insoluble_residue", "chance": 0.5}], "heated")
    pgm_mixing("platinum_palladium_liquor_from_chlorine", item("platinum_group_concentrate") + [fluid("hydrochloric_acid", 500), fluid("chlorine", 250)],
               [result_fluid("platinum_palladium_liquor", 500), {"id": "fundamentals:insoluble_residue", "chance": 0.5}], "heated")
    pgm_mixing("ammonium_chloroplatinate", [fluid("platinum_palladium_liquor", 500)] + item("ammonium_chloride", 2),
               [result("ammonium_chloroplatinate"), result_fluid("palladium_liquor", 250)])
    pgm_mixing("palladium_tetrammine_liquor", [fluid("palladium_liquor", 250), fluid("ammonia", 250)], [result_fluid("palladium_tetrammine_liquor", 250)])
    pgm_mixing("dichlorodiammine_palladium", [fluid("palladium_tetrammine_liquor", 250), fluid("hydrochloric_acid", 250)],
               [result("dichlorodiammine_palladium"), result_fluid("spent_liquor", 250)])
    pgm_vat("tetroxides", item("insoluble_residue") + item("tfmg:limesand") + [fluid("chlorine", 250), fluid("minecraft:water", 500)],
            [result_fluid("osmium_tetroxide", 50), result_fluid("ruthenium_tetroxide", 100), {"id": "fundamentals:iridium_rhodium_residue", "chance": 0.5}])
    pgm_mixing("ammonium_chlororuthenate", [fluid("ruthenium_tetroxide", 100), fluid("hydrochloric_acid", 250)] + item("ammonium_chloride"),
               [result("ammonium_chlororuthenate")])
    pgm_mixing("iridium_rhodium_liquor", item("iridium_rhodium_residue") + item("salt", 2) + [fluid("chlorine", 250), fluid("hydrochloric_acid", 250)],
               [result_fluid("iridium_rhodium_liquor", 250)], "heated")
    pgm_mixing("ammonium_chloroiridate", [fluid("iridium_rhodium_liquor", 250)] + item("ammonium_chloride", 2),
               [result("ammonium_chloroiridate"), result_fluid("rhodium_liquor", 250)])
    pgm_mixing("ammonium_chlororhodate", [fluid("rhodium_liquor", 250)] + item("ammonium_chloride", 2), [result("ammonium_chlororhodate")], "heated")
    write(PLATINUM / "platinum_sponge.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:ammonium_chloroplatinate"},
                                              "result": {"id": "fundamentals:platinum_sponge"}, "experience": 0.5, "cookingtime": 100})
    for salt, metal in (("dichlorodiammine_palladium", "palladium"), ("ammonium_chlororuthenate", "ruthenium"),
                        ("ammonium_chloroiridate", "iridium"), ("ammonium_chlororhodate", "rhodium")):
        pgm_vat(f"{metal}_sponge", item(salt, 2) + [fluid("tfmg:hydrogen", 250)], [result(f"{metal}_sponge", 2)])
    pgm_vat("osmium_sponge", [fluid("osmium_tetroxide", 100), fluid("tfmg:hydrogen", 250)], [result("osmium_sponge")])
    for metal in PGMS:
        write(PLATINUM / f"{metal}_ingot.json", {"type": "create:compacting", "heat_requirement": "superheated",
                                                 "ingredients": item(f"{metal}_sponge"), "results": [result(f"{metal}_ingot")]})


def platinum_sinks():
    mixing("reforming_catalyst", item("platinum_nugget", 2) + item("rhenium_nugget", 2) + item("tfmg:bauxite_powder", 4), [result("reforming_catalyst", 4)], "heated")
    pgm_vat("reforming", item("reforming_catalyst") + [fluid("tfmg:naphtha", 500)],
            [result_fluid("tfmg:gasoline", 400), result_fluid("tfmg:hydrogen", 100), {"id": "fundamentals:reforming_catalyst", "chance": 0.95}],
            machines=(), folder=USES)
    shaped(USES / "platinum_rhodium_gauze.json", ["PPP", "PRP", "PPP"], {"P": {"tag": "c:nuggets/platinum"}, "R": {"tag": "c:nuggets/rhodium"}},
           {"count": 1, "id": "fundamentals:platinum_rhodium_gauze"})
    mixing("nitric_acid_from_ammonia", [fluid("ammonia", 250), fluid("tfmg:air", 1000)] + item("platinum_rhodium_gauze"),
           [result_fluid("nitric_acid", 250), {"id": "fundamentals:platinum_rhodium_gauze", "chance": 0.98}], "heated")
    mixing("superalloy_with_ruthenium", *superalloy(item("ruthenium_nugget"), 9), "superheated")
    for tip, count in (("iridium", 4), ("platinum", 3)):
        shaped(USES / f"{tip}_spark_plug.json", ["T", "A", "N"], {"T": {"tag": f"c:nuggets/{tip}"}, "A": {"item": "fundamentals:alumina"}, "N": {"tag": "c:nuggets/nickel"}},
               {"count": count, "id": "tfmg:spark_plug"})
    write(USES / "osmium_filament.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": item("osmium_sponge"), "result": result("osmium_filament", 4)})
    shaped(USES / "light_bulb_from_osmium.json", ["CWC", "CGC", "NNN"],
           {"C": {"tag": "c:nuggets/copper"}, "G": {"item": "create:framed_glass"}, "N": {"tag": "c:nuggets/steel"}, "W": {"item": "fundamentals:osmium_filament"}},
           {"count": 2, "id": "tfmg:light_bulb"})


def chlor_alkali():
    mixing("salt_brine", item("salt", 2) + [fluid("minecraft:water", 1000)], [result_fluid("salt_brine", 1000)])
    mixing("dimensionally_stable_anode", tag("c:plates/titanium") + tag("c:nuggets/ruthenium") + tag("c:nuggets/iridium") + [fluid("hydrochloric_acid", 100)],
           [result("dimensionally_stable_anode")], "heated")
    pgm_vat("chlor_alkali", item("dimensionally_stable_anode") + [fluid("salt_brine", 1000)],
            [result_fluid("chlorine", 500), result_fluid("caustic_soda", 500), result_fluid("tfmg:hydrogen", 500),
             {"id": "fundamentals:dimensionally_stable_anode", "chance": 0.99}], machines=("tfmg:electrode", "tfmg:electrode"), heat=None, folder=USES)
    mixing("caustic_soda_from_soda_ash", item("soda_ash") + item("tfmg:limesand") + [fluid("minecraft:water", 500)], [result_fluid("caustic_soda", 250)], "heated")


def aluminium():
    pgm_vat("sodium_aluminate_liquor", item("tfmg:bauxite_powder", 2) + [fluid("caustic_soda", 500)],
            [result_fluid("sodium_aluminate_liquor", 500), result("red_mud")], folder=USES)
    mixing("scandium_liquor_from_red_mud", item("red_mud", 4) + [fluid("hydrochloric_acid", 500)], [result_fluid("scandium_liquor", 50)], "heated")
    shaped(USES / "red_mud_block.json", ["###", "###", "###"], {"#": {"item": "fundamentals:red_mud"}}, {"count": 1, "id": "fundamentals:red_mud_block"})
    pgm_vat("sodium_aluminate_liquor_from_spent_liquor", item("tfmg:bauxite_powder", 2) + [fluid("spent_bayer_liquor", 500)],
            [result_fluid("sodium_aluminate_liquor", 500), result("red_mud")], folder=USES)
    mixing("aluminium_hydroxide", [fluid("sodium_aluminate_liquor", 500)], [result("aluminium_hydroxide"), result_fluid("spent_bayer_liquor", 400)])
    write(USES / "alumina.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:aluminium_hydroxide"},
                                  "result": {"id": "fundamentals:alumina"}, "experience": 0.2, "cookingtime": 100})
    mixing("cryolite", item("aluminium_hydroxide") + [fluid("hydrofluoric_acid", 500), fluid("caustic_soda", 250)], [result("cryolite", 2)])
    mixing("cryolite_from_soda_ash", item("aluminium_hydroxide") + item("soda_ash") + [fluid("hydrofluoric_acid", 500)], [result("cryolite", 2)])
    disabled(TFMG / "vat/aluminum.json")
    pgm_vat("aluminium_ingot", item("alumina", 2) + item("cryolite") + item("tfmg:coal_coke"),
            [result("tfmg:aluminum_ingot"), {"id": "fundamentals:cryolite", "chance": 0.95}, result_fluid("tfmg:carbon_dioxide", 250)],
            machines=("tfmg:electrode", "tfmg:electrode"), folder=USES)  # Hall-Heroult is electrolysis at ~4 V, not an arc
    write(TFMG / "mechanical_crafting/spark_plug.json", {"type": "create:mechanical_crafting", "accept_mirrored": False, "category": "misc",
                                                         "pattern": ["N", "A", "S"], "key": {"N": {"tag": "c:nuggets/nickel"}, "A": {"item": "fundamentals:alumina"},
                                                                                             "S": {"tag": "c:nuggets/steel"}},
                                                         "result": {"count": 1, "id": "tfmg:spark_plug"}, "show_notification": False})


def silver():
    write(DATA / "recipe/bloomery/lead_from_roasted_galena.json", {"type": "fundamentals:bloomery", "ingredient": {"item": "fundamentals:roasted_galena"},
                                                                   "result": {"id": "fundamentals:lead_bullion_ingot", "count": 1}, "byproduct": {"id": "tfmg:slag", "count": 1}})
    # lead bullion is not remelted to lead, which would lose its silver: it is desilvered by Parkes's process first
    air = [fluid("tfmg:air", 250)]
    cupel = item("minecraft:bone_meal") + air
    mixing("parkes_desilvering", item("lead_bullion_ingot", 4) + tag("c:ingots/zinc"), [result("tfmg:lead_ingot", 3), result("silver_zinc_crust")], "heated")
    mixing("cupellation_of_crust", item("silver_zinc_crust") + cupel, [result("silver_nugget", 4), result("litharge"), result("zinc_oxide")], "heated")
    mixing("cupellation_of_bullion", item("lead_bullion_ingot") + cupel, [result("silver_nugget"), result("litharge")], "heated")
    for ore in ("argentite", "native_silver"):
        mixing(f"cupellation_of_{ore}", item(f"raw_{ore}") + tag("c:ingots/lead") + cupel, [result("silver_ingot"), result("litharge")], "heated")
    mixing("lead_from_litharge", item("litharge") + item("minecraft:charcoal"), [result("tfmg:lead_ingot")], "heated")


def thorium():
    mixing("thorium_nitrate", item("monazite_residue_dust") + [fluid("nitric_acid", 250)], [result("thorium_nitrate"), {"id": "fundamentals:yellowcake", "chance": 0.05}], "heated")
    write(USES / "thorium_dioxide.json", {"type": "minecraft:blasting", "category": "misc", "ingredient": {"item": "fundamentals:thorium_nitrate"},
                                          "result": {"id": "fundamentals:thorium_dioxide"}, "experience": 0.2, "cookingtime": 100})
    mixing("gas_mantle", item("thorium_nitrate", 4) + [fluid("cerium_liquor", 10)] + tag("c:strings", 4), [result("gas_mantle", 4)], "heated")
    shaped(TFMG / "crafting/materials/gas_lamp.json", ["CMC", "BGB", " P "],
           {"B": {"item": "tfmg:cast_iron_bars"}, "C": {"tag": "c:plates/cast_iron"}, "G": {"item": "create:framed_glass"}, "P": {"item": "tfmg:industrial_pipe"},
            "M": {"item": "fundamentals:gas_mantle"}},
           {"count": 1, "id": "tfmg:gas_lamp"})
    shaped(USES / "clarifier_sludge_block.json", ["###", "###", "###"], {"#": {"item": "fundamentals:clarifier_sludge"}},
           {"count": 1, "id": "fundamentals:clarifier_sludge_block"})
    write(DATA / "tags/item/toxic_dusts.json", {"replace": False, "values": [
        "#fundamentals:beryllium_dusts", "#fundamentals:nickel_dusts", "#fundamentals:uranium_dusts", "fundamentals:monazite_residue_dust", "fundamentals:cadmium_sponge",
        {"id": "chemica:arsenic_dust", "required": False}]})


def lead_and_zinc_sinks():
    # synthetic rubber is a polymer: ethylene and propylene joined over a Ziegler-Natta catalyst to EPDM, cured with sulfur and zinc oxide
    write(TFMG / "vat/rubber.json", {
        "type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:steel_vat", "tfmg:firebrick_lined_vat"],
        "heat_requirement": "heated", "machines": ["tfmg:mixing"], "min_size": 1,
        "ingredients": [{"item": "tfmg:sulfur_dust"}] + item("zinc_oxide") + item("ziegler_natta_catalyst") + [fluid("tfmg:ethylene", 125), fluid("tfmg:propylene", 125)],
        "results": [{"id": "tfmg:rubber_sheet"}, {"id": "fundamentals:ziegler_natta_catalyst", "chance": 0.9}]})


def silver_sinks():
    shaped(TFMG / "crafting/materials/electrical_switch.json", ["RPR", "SCS", "RPR"],
           {"C": {"item": "tfmg:heavy_machinery_casing"}, "S": {"tag": "c:plates/silver"}, "P": {"item": "tfmg:electric_post"}, "R": {"tag": "c:dusts/redstone"}},
           {"count": 1, "id": "tfmg:electrical_switch"})
    shaped(TFMG / "crafting/materials/large_switch.json", ["SRS", "HMH", "IPI"],
           {"S": {"tag": "c:plates/silver"}, "I": {"item": "tfmg:cable_connector"}, "M": {"item": "tfmg:steel_mechanism"}, "P": {"item": "tfmg:electric_post"},
            "R": {"item": "tfmg:rebar"}, "H": {"item": "tfmg:steel_cable_hub"}},
           {"count": 1, "id": "tfmg:large_switch"})
    write(USES / "coated_circuit_board_with_silver.json", {"type": "create:deploying", "ingredients": [{"item": "tfmg:empty_circuit_board"}, {"tag": "c:plates/silver"}],
                                                           "results": [{"id": "tfmg:coated_circuit_board"}]})
    shaped(USES / "accumulator_from_silver_zinc.json", ["SWS", "ZPZ", "SCS"],
           {"S": {"tag": "c:plates/silver"}, "W": {"tag": "c:wires/copper"}, "Z": {"tag": "c:ingots/zinc"}, "P": {"item": "tfmg:plastic_sheet"},
            "C": {"item": "tfmg:industrial_aluminum_casing"}},
           {"count": 1, "id": "tfmg:accumulator"})


def accumulator(path, pattern, cells):
    key = {"C": {"item": ns(cells)}, "W": {"tag": "c:wires/copper"}, "K": {"item": "tfmg:industrial_aluminum_casing"}, "B": {"item": "tfmg:circuit_board"}}
    shaped(path, pattern, {k: v for k, v in key.items() if k in "".join(pattern)}, {"count": 1, "id": "tfmg:accumulator"})


def batteries():
    separator = tag("c:plates/polyethylene")
    mixing("litharge_from_lead", tag("c:ingots/lead") + [fluid("tfmg:air", 250)], [result("litharge")], "heated")
    write(USES / "lead_grid.json", {"type": "create:cutting", "ingredients": tag("c:plates/antimonial_lead"), "processing_time": 100, "results": [result("lead_grid")]})
    mixing("lead_paste", item("litharge", 2) + [fluid("tfmg:sulfuric_acid", 100), fluid("minecraft:water", 250)], [result("lead_paste", 2)])
    write(USES / "pasted_lead_plate.json", {"type": "create:deploying", "ingredients": item("lead_grid") + item("lead_paste"),
                                            "results": [result("pasted_lead_plate")]})
    vat("lead_plate_formation", item("pasted_lead_plate", 2), "tfmg:sulfuric_acid", 250, [result("lead_dioxide_plate"), result("sponge_lead_plate")],
        machines=("tfmg:electrode", "tfmg:electrode"), heat=None)
    mixing("lead_acid_cell", item("lead_dioxide_plate") + item("sponge_lead_plate") + separator + [fluid("tfmg:sulfuric_acid", 250)], [result("lead_acid_cell")])
    accumulator(TFMG / "crafting/materials/accumulator.json", ["CWC", "CKC"], "lead_acid_cell")

    mixing("manganese_sulfate", item("raw_pyrolusite") + item("tfmg:coal_coke") + [fluid("tfmg:sulfuric_acid", 500)],
           [result("manganese_sulfate", 2), result_fluid("tfmg:carbon_dioxide", 250)], "heated")
    mixing("cobalt_sulfate", tag("c:ingots/cobalt") + [fluid("tfmg:sulfuric_acid", 250)], [result("cobalt_sulfate", 2), result_fluid("tfmg:hydrogen", 250)], "heated")
    pgm_vat("nmc_hydroxide", item("manganese_sulfate") + item("cobalt_sulfate")
            + [fluid("nickel_sulfate_liquor", 750), fluid("caustic_soda", 500), fluid("ammonia", 50)], [result("nmc_hydroxide", 2)], heat=None, folder=USES)
    mixing("nmc_cathode", item("nmc_hydroxide", 2) + item("lithium_carbonate") + [fluid("tfmg:air", 500)],
           [result("nmc_cathode", 2), result_fluid("tfmg:carbon_dioxide", 250)], "heated")
    mixing("iron_phosphate", tag("c:ingots/iron") + [fluid("phosphoric_acid", 500), fluid("tfmg:air", 250)], [result("iron_phosphate", 2)], "heated")
    mixing("lfp_cathode", item("iron_phosphate", 2) + item("lithium_carbonate") + item("minecraft:sugar") + argon(),
           [result("lfp_cathode", 2), result_fluid("tfmg:carbon_dioxide", 250)], "heated")
    mixing("lithium_fluoride", item("lithium_carbonate") + [fluid("hydrofluoric_acid", 500)],
           [result("lithium_fluoride", 2), result_fluid("tfmg:carbon_dioxide", 250)])
    pgm_vat("phosphorus_pentafluoride", item("white_phosphorus") + [fluid("fluorine", 1000)], [result_fluid("phosphorus_pentafluoride", 500)],
            heat=None, folder=USES)
    mixing("lithium_hexafluorophosphate", item("lithium_fluoride") + [fluid("phosphorus_pentafluoride", 250)], [result("lithium_hexafluorophosphate")])
    pgm_vat("ethylene_carbonate", item("silver_nugget") + [fluid("tfmg:ethylene", 500), fluid("tfmg:air", 500), fluid("tfmg:carbon_dioxide", 250)],
            [result("ethylene_carbonate", 2), {"id": "fundamentals:silver_nugget", "chance": 0.95}], folder=USES)
    mixing("lithium_ion_electrolyte", item("lithium_hexafluorophosphate") + item("ethylene_carbonate", 2), [result_fluid("lithium_ion_electrolyte", 500)])
    # The Factory's lithium charge is the NMC cell; an LFP cell, 3.2 V to NMC's 3.7, is a cell of its own.
    for cathode, cell, name in (("nmc_cathode", "tfmg:lithium_charge", "lithium_charge_from_nmc_cathode"), ("lfp_cathode", "lfp_cell", "lfp_cell")):
        mixing(name, item(cathode) + tag("c:dusts/graphite") + tag("c:plates/aluminum") + tag("c:plates/copper") + separator
               + [fluid("lithium_ion_electrolyte", 250)], [result(cell, 2)])
    disabled(TFMG / "crafting/materials/lithium_charge.json")
    accumulator(TFMG / "crafting/materials/accumulatorfrom_lithium.json", [" W ", "CKC", " B "], "tfmg:lithium_charge")
    accumulator(USES / "accumulator_from_lfp.json", [" W ", "CKC", " B "], "lfp_cell")

    mixing("nickel_hydroxide", tag("c:nuggets/zinc") + [fluid("nickel_sulfate_liquor", 500), fluid("caustic_soda", 500)], [result("nickel_hydroxide", 2)])
    tag_file(DATA / "tags/item/hydride_rare_earths.json", ["fundamentals:lanthanum_ingot", "fundamentals:cerium_ingot"])
    mixing("hydride_alloy", tag("fundamentals:hydride_rare_earths", 2) + tag("c:ingots/nickel", 4) + argon(), [result("hydride_alloy", 6)], "superheated")
    mixing("nickel_metal_hydride_cell", item("hydride_alloy") + item("nickel_hydroxide") + tag("c:plates/nickel") + separator + [fluid("caustic_soda", 100)],
           [result("nickel_metal_hydride_cell", 2)])
    accumulator(USES / "accumulator_from_nickel_metal_hydride.json", [" W ", "CKC", " C "], "nickel_metal_hydride_cell")


def plastics():
    mixing("ziegler_natta_catalyst", [fluid("titanium_tetrachloride", 250)] + argon() + item("aluminium_powder"), [result("ziegler_natta_catalyst", 4)], "heated")
    for olefin in ("ethylene", "propylene"):
        write(TFMG / f"vat/plastic_from_{olefin}.json", {
            "type": "tfmg:vat_machine_recipe", "allowed_vat_types": ["tfmg:steel_vat", "tfmg:firebrick_lined_vat"],
            "heat_requirement": "heated", "machines": ["tfmg:mixing"], "min_size": 1,
            "ingredients": [fluid(f"tfmg:{olefin}", 500)] + item("ziegler_natta_catalyst"),
            "results": [result_fluid("tfmg:molten_plastic", 500), {"id": "fundamentals:ziegler_natta_catalyst", "chance": 0.9}]})
    write(PLASTICS / "vinyl_chloride.json", {"type": "create:mixing", "heat_requirement": "heated",
                                             "ingredients": [fluid("tfmg:ethylene", 500), fluid("chlorine", 500)],
                                             "results": [result_fluid("vinyl_chloride", 500), result_fluid("hydrochloric_acid", 500)]})
    write(PLASTICS / "pvc_resin.json", {"type": "create:mixing", "heat_requirement": "heated",
                                        "ingredients": [fluid("vinyl_chloride", 250), fluid("minecraft:water", 250)], "results": [result("pvc_resin")]})
    write(PLASTICS / "pvc_sheet.json", {"type": "create:compacting", "heat_requirement": "heated", "ingredients": item("pvc_resin"),
                                        "results": [result("pvc_sheet")]})
    write(DATA / "tags/item/plastic_sheets.json", {"replace": False, "values": ["fundamentals:pvc_sheet", "tfmg:plastic_sheet"] + optional(CHEMICA_SHEETS)})
    tag_file(DATA / "tags/item/plastic_blocks.json", ["tfmg:plastic_block"] + [f"fundamentals:{name}" for name in PLASTIC_BLOCKS])
    sheets = {"I": {"tag": "fundamentals:plastic_sheets"}}
    shaped(TFMG / "plastic_pipe.json", ["   ", "III", "   "], sheets, {"count": 4, "id": "tfmg:plastic_pipe"})
    shaped(TFMG / "plastic_pipe_vertical.json", ["I", "I", "I"], sheets, {"count": 4, "id": "tfmg:plastic_pipe"})
    for dye in DYES:
        shaped(PLASTICS / f"{dye}_plastic_block.json", ["BBB", "BDB", "BBB"], {"B": {"tag": "fundamentals:plastic_blocks"}, "D": {"tag": f"c:dyes/{dye}"}},
               {"count": 8, "id": f"fundamentals:{dye}_plastic_block"})
        write(PLASTICS / f"plastic_sheet_from_{dye}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                            "ingredients": item(f"{dye}_plastic_block"), "result": result("tfmg:plastic_sheet", 9)})
    with zipfile.ZipFile(TFMG_JAR) as jar:
        pipe = json.loads(jar.read("assets/tfmg/blockstates/plastic_pipe.json"))
        for name in TFMG_PLASTIC_MODELS:
            model = json.loads(jar.read(f"assets/tfmg/models/block/{name}.json"))
            write(TFMG_ASSETS / f"models/block/{name}.json", {**model, "render_type": "minecraft:translucent"})
    write(ASSETS / "blockstates/dyed_plastic_pipe.json", pipe)
    write(DATA / "loot_table/blocks/dyed_plastic_pipe.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "tfmg:plastic_pipe"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


SULFIDE_ROASTS = {"pentlandite": "roasted_pentlandite", "galena": "roasted_galena"}


def sulfuric_acid():
    mixing("sulfur_dioxide", item("tfmg:sulfur_dust") + [fluid("tfmg:air", 1000)], [result_fluid("sulfur_dioxide", 500)], "heated")
    for ore, roasted in SULFIDE_ROASTS.items():
        mixing(f"{roasted}_from_{ore}_with_sulfur_dioxide", item(f"raw_{ore}", 2) + [fluid("tfmg:air", 500)],
               [result(roasted, 2), result_fluid("sulfur_dioxide", 250)], "heated")
    # zinc roasters run their beds at 900 to 1,000 °C; the roaster gas carries the concentrate's mercury, scrubbed out as calomel
    bed_roast("sphalerite", "zinc_oxide", 950, byproduct="fundamentals:calomel", chance=0.025)
    # chalcopyrite is part-roasted before matte smelting at 550 to 650 °C, keeping enough sulfur to make a matte
    bed_roast("chalcopyrite", "roasted_chalcopyrite", 600)
    # pyrite burns hottest of them, at 800 to 900 °C, to a cinder of hematite
    bed_roast("pyrite", "raw_hematite", 850, air=500, gas=250)
    mixing("sodium_vanadate_liquor", item("raw_magnetite", 4) + item("soda_ash") + [fluid("minecraft:water", 500)],
           [result_fluid("sodium_vanadate_liquor", 250), result("create:crushed_raw_iron", 3)], "superheated")
    mixing("vanadium_pentoxide", item("ammonium_chloride") + [fluid("sodium_vanadate_liquor", 250)], [result("vanadium_pentoxide")], "heated")
    mixing("oleum", [fluid("sulfur_trioxide", 500), fluid("tfmg:sulfuric_acid", 500)], [result_fluid("oleum", 500)])
    mixing("sulfuric_acid_from_oleum", [fluid("oleum", 500), fluid("minecraft:water", 500)], [result_fluid("tfmg:sulfuric_acid", 1000)])
    # a flue-gas scrubber: lime slurry takes up sulfur dioxide as sulfite, and air blown through oxidises it to gypsum
    pgm_vat("gypsum", item("tfmg:limesand") + [fluid("sulfur_dioxide", 250), fluid("minecraft:water", 250), fluid("tfmg:air", 250)], [result("gypsum")],
            heat=None, folder=USES)
    mixing("hydrotreating_catalyst", item("cobalt_sulfate") + item("molybdenum_oxide") + item("tfmg:bauxite_powder", 4), [result("hydrotreating_catalyst", 4)], "heated")
    pgm_vat("hydrotreated_diesel", item("hydrotreating_catalyst") + [fluid("tfmg:heavy_oil", 500), fluid("tfmg:hydrogen", 250)],
            [result_fluid("tfmg:diesel", 500), result_fluid("hydrogen_sulfide", 250), {"id": "fundamentals:hydrotreating_catalyst", "chance": 0.95}], machines=(), folder=USES)
    mixing("claus_sulfur", [fluid("hydrogen_sulfide", 1000), fluid("tfmg:air", 500)], [result("tfmg:sulfur_dust", 2)], "heated")
    for kind in ("milling", "crushing"):
        write(USES / f"sulfur_dust_from_native_sulfur_{kind}.json", {"type": f"create:{kind}", "ingredients": item("raw_native_sulfur"), "processing_time": 250,
                                                                    "results": [result("tfmg:sulfur_dust")] + ([XP_NUGGET] if kind == "crushing" else [])})
    mixing("alkylate", [fluid("tfmg:lpg", 500), fluid("tfmg:sulfuric_acid", 100)], [result_fluid("tfmg:gasoline", 500), result_fluid("spent_acid", 100)])
    mixing("sulfur_dioxide_from_spent_acid", [fluid("spent_acid", 500), fluid("tfmg:air", 250)], [result_fluid("sulfur_dioxide", 500)], "superheated")
    write(DATA.parent / "c/tags/item/dusts/gypsum.json", {"replace": False, "values": ["fundamentals:gypsum"]})


def cement():
    mixing("cement_clinker", item("tfmg:limesand", 3) + item("minecraft:clay_ball"), [result("cement_clinker", 3), result_fluid("tfmg:carbon_dioxide", 250)],
           "superheated")
    mixing("portland_cement", item("cement_clinker", 8) + tag("c:dusts/gypsum"), [result("tfmg:cement", 8)])
    mixing("slag_cement", item("cement_clinker", 4) + item("tfmg:slag", 4) + tag("c:dusts/gypsum"), [result("tfmg:cement", 8)])
    disabled(TFMG / "mixing/cement.json")
    with zipfile.ZipFile(TFMG_JAR) as jar:
        concrete = json.loads(jar.read("data/tfmg/recipe/vat/concrete.json"))
    concrete["ingredients"] = [{"item": "tfmg:cement"} if i == {"item": "tfmg:limesand"} else i for i in concrete["ingredients"]]
    write(TFMG / "vat/concrete.json", concrete)
    shaped(USES / "phosphogypsum_block.json", ["###", "###", "###"], {"#": {"item": "fundamentals:phosphogypsum"}}, {"count": 1, "id": "fundamentals:phosphogypsum_block"})


def fertilisers():
    mixing("ammonium_nitrate", [fluid("ammonia", 250), fluid("nitric_acid", 250)], [result("ammonium_nitrate", 2)])
    mixing("urea", [fluid("ammonia", 500), fluid("tfmg:carbon_dioxide", 250)], [result("urea", 2)], "heated")
    mixing("superphosphate", item("minecraft:bone_meal", 3) + [fluid("tfmg:sulfuric_acid", 250)], [result("superphosphate", 3)])
    tag_file(DATA / "tags/item/nitrogen_fertilisers.json", ["fundamentals:ammonium_nitrate", "fundamentals:urea"])
    tag_file(DATA / "tags/item/phosphate_fertilisers.json", ["fundamentals:superphosphate", "fundamentals:ammonium_phosphate"])
    potash = [{"tag": "c:dusts/potassium_chloride"}, {"item": "fundamentals:potassium_sulfate"}, {"item": "tfmg:nitrate_dust"}]
    mixing("npk_fertiliser", tag("fundamentals:nitrogen_fertilisers") + tag("fundamentals:phosphate_fertilisers") + [potash], [result("npk_fertiliser", 3)])


def names():
    lang = read_lang()
    for name, display in {**ITEMS, **PGM_ITEMS, **MAGNETS, **FERTILISERS}.items():
        lang[f"item.fundamentals.{name}"] = display
        textures = {"layer0": "minecraft:item/potion_overlay", "layer1": "minecraft:item/potion"} if name == "mercury" else {"layer0": f"fundamentals:item/{name}"}
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": textures})
    for name, display in PLASTIC_ITEMS.items():
        lang[f"item.fundamentals.{name}"] = display
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/{name}"}})
    lang["block.fundamentals.dyed_plastic_pipe"] = "Dyed Plastic Pipe"
    lang["tooltip.fundamentals.magnet.grade"] = "%s, rated to %s °C"
    lang["tooltip.fundamentals.magnet.field"] = "Overheated: %s%% of its field left"
    lang["tooltip.fundamentals.magnet.demagnetised"] = "Demagnetised: rebuild it with a magnet"
    lang["tooltip.fundamentals.magnet.lure"] = "Off hand while fishing: +%s luck"
    lang["tooltip.fundamentals.nuclear.spent_fuel_rod"] = "Cools only under water: leave it a day in a pool"
    lang["tooltip.fundamentals.nuclear.waste_canister"] = "Irradiates until buried below y 0 in deepslate, tuff or clay"
    lang["goggles.fundamentals.magnet.grade"] = "%s, rated to %s °C"
    lang["goggles.fundamentals.magnet.output"] = "At %s °C: %s%% of full output"
    lang["goggles.fundamentals.magnet.field"] = "%s%% of its field left: it has been past %s °C"
    lang["goggles.fundamentals.magnet.demagnetised"] = "Demagnetised past its Curie point, %s °C: rebuild it with a magnet"
    for name, display in {**BLOCKS, **PLASTIC_BLOCKS}.items():
        lang[f"block.fundamentals.{name}"] = display
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"fundamentals:block/{name}"}}})
        write(ASSETS / f"models/block/{name}.json", cube(f"fundamentals:block/{name}"))
        write(ASSETS / f"models/item/{name}.json", {"parent": f"fundamentals:block/{name}"})
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [drop_self(name)]})
    write(ASSETS / "models/block/waste_canister.json", {"parent": "minecraft:block/cube_column",
                                                        "textures": {"end": "fundamentals:block/waste_canister_top", "side": "fundamentals:block/waste_canister"}})
    write_lang(lang)


def abrasives():
    # Garnet paper is sand paper with garnet for the sand (Barton's, from 1878); emery cloth the same on cloth.
    for paper, grit, backing in (("garnet_paper", "garnet_dust", "minecraft:paper"), ("emery_cloth", "emery_dust", "minecraft:white_carpet")):
        write(USES / f"{paper}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                       "ingredients": item(backing) + item(grit, 2), "result": result(paper)})
    # Steel wool is shaved from drawn steel wire by serrated knives: the saw shaves a steel rod to it. It polishes, but is no lapping grit.
    write(USES / "steel_wool.json", {"type": "create:cutting", "ingredients": [{"tag": "c:rods/steel"}], "processing_time": 100,
                                     "results": [result("steel_wool", 2)]})
    tag_file(DATA.parent / "create/tags/item/sandpaper.json", ["fundamentals:garnet_paper", "fundamentals:emery_cloth", "fundamentals:steel_wool"])
    tag_file(DATA / "tags/item/lapping_abrasives.json", ["fundamentals:garnet_paper", "fundamentals:emery_cloth"])


def corundum():
    # Verneuil (1902): alumina powder sifted through an oxyhydrogen flame drips onto a turning pedestal and grows a boule.
    mixing("sapphire_boule", item("alumina", 4) + [fluid("tfmg:hydrogen", 500), fluid("oxygen", 250)], [result("sapphire_boule")], "superheated")
    write(USES / "sapphire_wafer.json", {"type": "create:cutting", "ingredients": item("sapphire_boule"), "processing_time": 400,
                                         "results": [result("sapphire_wafer", 4)]})


def bismuth():
    sulfide_roast("bismuthinite", "bismuth_oxide")
    mixing("bismuth_ingot", item("bismuth_oxide", 2) + item("minecraft:charcoal") + item("soda_ash"), [result("bismuth_ingot", 2), result("tfmg:slag")], "heated")
    # Native bismuth melts out of its rock at 271 °C, as it was liquated in iron pipes over a fire.
    for kind, time in (("smelting", 200), ("blasting", 100)):
        write(USES / f"bismuth_ingot_from_native_{kind}.json", {"type": f"minecraft:{kind}", "category": "misc", "ingredient": {"item": "fundamentals:raw_native_bismuth"},
                                                                "result": result("bismuth_ingot"), "experience": 0.1, "cookingtime": time})
    mixing("molten_bismuth", tag("c:ingots/bismuth"), [result_fluid("molten_bismuth", 90)], "heated")
    # Left alone in a casting basin, the melt freezes from the edges in, and the faces outgrow their centres: a hopper crystal.
    write(USES / "bismuth_crystal.json", {"type": "tfmg:casting", "ingredients": [fluid("molten_bismuth", 90)], "processing_time": 600,
                                          "results": [result("bismuth_crystal")]})
    mixing("solder_from_bismuth", tag("c:ingots/tin") + tag("c:ingots/bismuth"), [result("solder", 8)], "heated")


def air_separation():
    # The Factory spins its neon out of 1,000 mB of air in a centrifuge vat; argon and oxygen come out of the same air in the same vat, so one recipe gives all three.
    write(TFMG / "vat/neon.json", {
        "type": "tfmg:vat_machine_recipe", "ingredients": [fluid("tfmg:air", 1000)], "machines": ["tfmg:centrifuge"], "min_size": 1, "processing_time": 10,
        "results": [{"id": "tfmg:neon", "amount": 1}, {"id": "fundamentals:argon", "amount": 9}, {"id": "fundamentals:oxygen", "amount": 209}]})


def tfmg_fidelity():
    """The Factory's and Create's recipes put right where the chemistry or the metal does not add up."""
    with zipfile.ZipFile(TFMG_JAR) as jar:
        read = lambda path: json.loads(jar.read(f"data/tfmg/recipe/{path}.json"))
        # coal baked without air gives coke-oven gas, hydrogen, methane and carbon monoxide, not carbon dioxide; wood gives wood
        # gas. Both burn, so the blast stove takes them as it takes furnace gas.
        for name in ("coal", "charcoal"):
            coking = read(f"coking/{name}")
            coking["results"] = [{**r, "id": "tfmg:furnace_gas"} if r.get("id") == "tfmg:carbon_dioxide" else r for r in coking["results"]]
            write(TFMG / f"coking/{name}.json", coking)
        # an electric arc furnace melts scrap and sponge iron, not ore: ore goes through the blast furnace first
        arc = read("vat/arc_furnace_steel")
        arc["ingredients"] = tag("c:ingots/iron") + tag("tfmg:flux")
        arc["results"] = [{"id": "tfmg:molten_steel", "amount": 90}, {"id": "tfmg:slag", "chance": 0.5}]
        write(TFMG / "vat/arc_furnace_steel.json", arc)
        # a bag of cement binds about one block of concrete with its sand and gravel, as the vat's does, not sixteen
        for name in ("concrete_mixture", "concrete_mixture_from_slag"):
            mixture = read(f"mixing/{name}")
            mixture["results"] = [{"id": "tfmg:concrete_mixture", "count": 2}]
            write(TFMG / f"mixing/{name}.json", mixture)
        # copper does not dissolve in sulfuric acid unless air oxidises it
        sulfate = read("mixing/copper_sulfate")
        write(TFMG / "mixing/copper_sulfate.json", {**sulfate, "ingredients": sulfate["ingredients"] + [fluid("tfmg:air", 250)]})
        # copper is etched by an oxidising acid: cupric chloride in hydrochloric acid, kept up with air
        etch = read("vat/etched_circuit_board")
        etch["ingredients"] = item("tfmg:coated_circuit_board") + [fluid("hydrochloric_acid", 250), fluid("tfmg:air", 250)]
        write(TFMG / "vat/etched_circuit_board.json", etch)
    # engine coolant is ethylene glycol: ethylene and air over silver to ethylene oxide, hydrated with water. Three fluids, so a vat.
    disabled(TFMG / "mixing/cooling_fluid.json")
    pgm_vat("cooling_fluid", item("silver_nugget") + [fluid("tfmg:ethylene", 500), fluid("tfmg:air", 500), fluid("minecraft:water", 500)],
            [result_fluid("tfmg:cooling_fluid", 500), {"id": "fundamentals:silver_nugget", "chance": 0.95}], folder=TFMG / "vat_machine_recipe")
    # napalm is gasoline thickened with an aluminium soap, aluminium naphthenate and palmitate, whence the name; not with aluminium metal
    write(TFMG / "mixing/napalm.json", {"type": "create:mixing", "ingredients": item("alumina") + [fluid("naphthenic_acid", 100), fluid("tfmg:gasoline", 1000)],
                                        "results": [result_fluid("tfmg:napalm", 250)]})
    # salt cake was the glassworks' soda for most of the nineteenth century, reduced with a little carbon in the melt
    mixing("glass_from_salt_cake", tag("minecraft:sand", 2) + item("salt_cake") + item("tfmg:limesand") + item("minecraft:charcoal"),
           [result("minecraft:glass", 3), result_fluid("sulfur_dioxide", 50)], "superheated")
    # andesite is about three fifths plagioclase feldspar, with pyroxene, hornblende and a few per cent of magnetite; crushed, the
    # feldspar grains come free, the dark minerals go with the gravel, and the magnetite can be picked out
    for kind, time in (("crushing", 250), ("milling", 300)):
        write(CREATE / f"{kind}/andesite.json", {"type": f"create:{kind}", "processing_time": time, "ingredients": item("minecraft:andesite"),
                                                 "results": [result("plagioclase_feldspar"), {"id": "fundamentals:plagioclase_feldspar", "chance": 0.5},
                                                             {"id": "minecraft:gravel", "chance": 0.25}, {"id": "fundamentals:raw_magnetite", "chance": 0.05}]})
    # Spruce Pine alaskite is about 65 per cent feldspar, 25 quartz, 8 muscovite and 2 garnet; crushed and floated, each comes free
    for kind, time in (("crushing", 250), ("milling", 300)):
        # a millstone gives at most four things, so it keeps the one feldspar
        second = [{"id": "fundamentals:plagioclase_feldspar", "chance": 0.5}] if kind == "crushing" else []
        write(CREATE / f"{kind}/alaskite.json", {"type": f"create:{kind}", "processing_time": time, "ingredients": item("alaskite"),
                                                 "results": [result("plagioclase_feldspar")] + second
                                                             + [{"id": "minecraft:quartz", "chance": 0.75}, {"id": "fundamentals:muscovite", "chance": 0.25},
                                                                {"id": "fundamentals:raw_garnet", "chance": 0.05}]})
    # the quartz concentrate is leached hot in hydrochloric and hydrofluoric acid, which etch out the iron, aluminium and alkalis
    # held at grain boundaries and in fluid inclusions, to high-purity quartz at about 99.99 per cent SiO2
    mixing("high_purity_quartz", item("minecraft:quartz", 4) + [fluid("hydrochloric_acid", 250), fluid("hydrofluoric_acid", 100)],
           [result("high_purity_quartz", 3)], "heated")
    # a line insulator is porcelain, clay with feldspar and quartz sand fired hard and glassy; plain fired clay is porous earthenware
    disabled(TFMG / "unfired_insulator_from_clay_stonecutting.json")
    mixing("unfired_insulator", item("minecraft:clay_ball", 2) + item("plagioclase_feldspar") + tag("c:sands/colorless"), [result("tfmg:unfired_insulator")])
    # brass is about two parts copper to one of zinc; at half zinc it turns brittle
    write(CREATE / "mixing/brass_ingot.json", {"type": "create:mixing", "heat_requirement": "heated",
                                               "ingredients": tag("c:ingots/copper", 2) + tag("c:ingots/zinc"), "results": [result("create:brass_ingot", 3)]})


def main():
    shutil.rmtree(USES, ignore_errors=True)
    shutil.rmtree(TFMG, ignore_errors=True)
    shutil.rmtree(TFMG_LOOT.parent, ignore_errors=True)
    shutil.rmtree(VANILLA_LOOT.parent, ignore_errors=True)
    shutil.rmtree(CREATE, ignore_errors=True)
    shutil.rmtree(LITHIUM, ignore_errors=True)
    shutil.rmtree(PLATINUM, ignore_errors=True)
    shutil.rmtree(PLASTICS, ignore_errors=True)
    shutil.rmtree(TFMG_ASSETS / "models", ignore_errors=True)
    for pattern in ("roasted_c*", "roasted_pentlandite_*", "roasted_siderite_*", "nickel_oxide_*", "copper_calcine_*", "zinc_oxide_*", "roasted_tin_*", "antimony_oxide_*", "bismuth_oxide_*"):
        for stale in ROASTING.glob(pattern):
            stale.unlink()
    air_separation()
    tfmg_fidelity()
    magnets()
    cerium()
    lanthanum()
    phosphors()
    yttrium()
    glass()
    scandium()
    cobalt()
    copper_molybdenum_rhenium()
    copper_sulfides()
    lithium()
    alkali_alums()
    iron()
    zinc()
    nickel()
    tin()
    rocks()
    tfmg_ores()
    loot()
    alloys()
    thermometry()
    silicon()
    semiconductors()
    manganese()
    galvanizing()
    tungsten()
    more_sinks()
    chromium()
    rock_salt()
    titanium()
    zirconium()
    beryllium()
    platinum_feeds()
    platinum_refinery()
    platinum_sinks()
    chlor_alkali()
    aluminium()
    gallium()
    zinc_residues()
    silver()
    silver_sinks()
    thorium()
    uranium()
    graphite()
    antimony()
    niobium_tantalum()
    potash()
    gold()
    abrasives()
    corundum()
    bismuth()
    lead_and_zinc_sinks()
    batteries()
    plastics()
    sulfuric_acid()
    cement()
    fertilisers()
    names()
    print("uses written")


if __name__ == "__main__":
    main()
