#!/usr/bin/env python3
import json
import shutil
import zipfile

from common import ASSETS, DATA, RESOURCES, TFMG_JAR, VANILLA_RAW, cube, drop_self, ns, raw_item, read_lang, tag, write, write_lang
from paint_materials import items
from paint_minerals import GRADES, ROCK_BLOCKS, VARIANTS, WHOLE
from paint_oxidation import BLOCKS as OXIDATION_BLOCKS
from paint_building import BLOCKS as BUILDING_BLOCKS
# the metal fixtures registered in torch/Fixtures.java (METALS x KIND_ORDER); hand-made, so listed here to stay in the pickaxe tag
FIXTURE_BLOCKS = [f"fundamentals:{metal}_{kind}" for metal in ("copper", "brass", "bronze", "tin", "silver", "gold", "steel")
                  for kind in ("lantern", "soul_lantern", "chain", "bars")]
# the electric lamps, steel-housed
FIXTURE_BLOCKS += ["fundamentals:fluorescent_light", "fundamentals:fluorescent_troffer", "fundamentals:sodium_lamp",
                   "fundamentals:blacklight", "fundamentals:mercury_vapour_lamp", "fundamentals:low_pressure_sodium_lamp", "fundamentals:light_bulb"]

MC_TAGS = RESOURCES / "data/minecraft/tags/block"
C_TAGS = RESOURCES / "data/c/tags"
TFMG = RESOURCES / "data/tfmg"

BIOMES = {
    "anywhere": ["#minecraft:is_overworld"],
    "porphyry": ["#minecraft:is_mountain", "#minecraft:is_hill", "minecraft:deep_dark"],
    "arid_oxide": ["#minecraft:is_badlands", "#minecraft:is_savanna", "minecraft:desert"],
    "laterite": ["#minecraft:is_jungle", "#minecraft:is_savanna", "minecraft:mangrove_swamp"],
    "pegmatite": ["#minecraft:is_mountain", "#minecraft:is_hill", "#minecraft:is_badlands", "#minecraft:is_taiga",
                  "minecraft:savanna_plateau", "minecraft:windswept_savanna", "minecraft:deep_dark"],
    "carbonatite": ["#minecraft:is_mountain", "#minecraft:is_badlands", "minecraft:deep_dark"],
    "alkaline": ["#minecraft:is_taiga", "minecraft:snowy_plains", "minecraft:grove", "minecraft:snowy_slopes", "minecraft:deep_dark"],
    "ion_clay": ["#minecraft:is_jungle"],
    "placer": ["#minecraft:is_beach", "#minecraft:is_river"],
    "wetland": ["minecraft:swamp", "minecraft:mangrove_swamp"],
    "hydrothermal": ["#minecraft:is_mountain", "#minecraft:is_hill", "#minecraft:is_badlands", "minecraft:deep_dark"],
    "temperate": ["#minecraft:is_forest", "#minecraft:is_hill", "minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow",
                  "minecraft:swamp"],
    "alpine": ["#minecraft:is_mountain"],
    "fumarole": ["minecraft:basalt_deltas", "minecraft:soul_sand_valley"],
}

ORES = {
    "hematite": ("iron", "pickaxe", "stone"),
    "magnetite": ("iron", "pickaxe", "stone"),
    "goethite": ("iron", "pickaxe", None),
    "siderite": ("iron", "pickaxe", "stone"),
    "pyrite": ("sulfur", "pickaxe", "stone"),
    "native_sulfur": ("sulfur", "pickaxe", None),
    "pyrolusite": ("manganese", "pickaxe", "stone"),
    "pentlandite": ("nickel", "pickaxe", "iron"),
    "nickel_laterite": ("nickel", "shovel", None),
    "chromite": ("chromium", "pickaxe", "iron"),
    "wolframite": ("tungsten", "pickaxe", "iron"),
    "scheelite": ("tungsten", "pickaxe", "iron"),
    "molybdenite": ("molybdenum", "pickaxe", "iron"),
    "cobaltite": ("cobalt", "pickaxe", "iron"),
    "ilmenite": ("titanium", "shovel", None),
    "rutile": ("titanium", "shovel", None),
    "chalcopyrite": ("copper", "pickaxe", "stone"),
    "bornite": ("copper", "pickaxe", "stone"),
    "chalcocite": ("copper", "pickaxe", "stone"),
    "covellite": ("copper", "pickaxe", "stone"),
    "malachite": ("copper", "pickaxe", "stone"),
    "azurite": ("copper", "pickaxe", "stone"),
    "cuprite": ("copper", "pickaxe", "stone"),
    "tenorite": ("copper", "pickaxe", "stone"),
    "native_copper": ("copper", "pickaxe", "stone"),
    "bauxite": ("aluminum", "pickaxe", None),
    "galena": ("lead", "pickaxe", "stone"),
    "sphalerite": ("zinc", "pickaxe", "stone"),
    "smithsonite": ("zinc", "pickaxe", "stone"),
    "hemimorphite": ("zinc", "pickaxe", "stone"),
    "cassiterite": ("tin", "pickaxe", "stone"),
    "bastnasite": ("rare_earth", "pickaxe", "iron"),
    "monazite": ("rare_earth", ("shovel", "pickaxe"), None),
    "xenotime": ("rare_earth", "pickaxe", "iron"),
    "ion_adsorption_clay": ("rare_earth", "shovel", None),
    "loparite": ("rare_earth", "pickaxe", "iron"),
    "euxenite": ("rare_earth", "pickaxe", "iron"),
    "thortveitite": ("rare_earth", "pickaxe", "iron"),
    "native_silver": ("silver", "pickaxe", "iron"),
    "argentite": ("silver", "pickaxe", "iron"),
    "sperrylite": ("platinum", "pickaxe", "iron"),
    "cooperite": ("platinum", "pickaxe", "iron"),
    "braggite": ("platinum", "pickaxe", "iron"),
    "cinnabar": ("mercury", "pickaxe", "iron"),
    "spodumene": ("lithium", "pickaxe", "iron"),
    "fluorite": ("fluorspar", "pickaxe", "stone"),
    "borax": ("boron", "pickaxe", "stone"),
    "trona": ("soda_ash", "pickaxe", "stone"),
    "halite": ("salt", "pickaxe", None),
    "zircon": ("zirconium", ("shovel", "pickaxe"), None),
    "beryl": ("beryllium", "pickaxe", "iron"),
    "bertrandite": ("beryllium", "pickaxe", "stone"),
    "uraninite": ("uranium", "pickaxe", "iron"),
    "graphite": ("graphite", "pickaxe", "stone"),
    "stibnite": ("antimony", "pickaxe", "stone"),
    "pyrochlore": ("niobium", "pickaxe", "iron"),
    "columbite": ("tantalum", "pickaxe", "iron"),
    "sylvite": ("potash", "pickaxe", None),
    "native_gold": ("gold", ("shovel", "pickaxe"), "iron"),
    "garnet": ("garnet", ("shovel", "pickaxe"), None),
    "ruby": ("corundum", "pickaxe", "iron"),
    "sapphire": ("corundum", "pickaxe", "iron"),
    "emery": ("corundum", "pickaxe", "iron"),
    "tourmaline": ("tourmaline", "pickaxe", "iron"),
    "topaz": ("topaz", "pickaxe", "iron"),
    "bismuthinite": ("bismuth", "pickaxe", "stone"),
    "native_bismuth": ("bismuth", "pickaxe", "stone"),
}
# Rough crystals, tagged as the gems they are cut from.
GEMS = ("garnet", "ruby", "sapphire", "tourmaline", "topaz")

ROCKS = {name: "shovel" if name == "laterite" else "pickaxe" for name in ROCK_BLOCKS}

HOSTS = {
    "stone": ("minecraft:stone", "minecraft:block/stone"),
    "deepslate": ("minecraft:deepslate", "minecraft:block/deepslate"),
    "granite": ("minecraft:granite", "minecraft:block/granite"),
    "diorite": ("minecraft:diorite", "minecraft:block/diorite"),
    "andesite": ("minecraft:andesite", "minecraft:block/andesite"),
    "tuff": ("minecraft:tuff", "minecraft:block/tuff"),
    "calcite": ("minecraft:calcite", "minecraft:block/calcite"),
    "dripstone": ("minecraft:dripstone_block", "minecraft:block/dripstone_block"),
    "sand": ("minecraft:sand", "minecraft:block/sand"),
    "carbonatite": ("fundamentals:carbonatite", "fundamentals:block/carbonatite"),
    "gabbro": ("fundamentals:gabbro", "fundamentals:block/gabbro"),
    "syenite": ("fundamentals:syenite", "fundamentals:block/syenite"),
    "laterite": ("fundamentals:laterite", "fundamentals:block/laterite"),
    "alaskite": ("fundamentals:alaskite", "fundamentals:block/alaskite"),
    "asurine": ("create:asurine", "create:block/palettes/stone_types/natural/asurine_0"),
    "crimsite": ("create:crimsite", "create:block/palettes/stone_types/natural/crimsite_0"),
    "ochrum": ("create:ochrum", "create:block/palettes/stone_types/natural/ochrum_0"),
    "veridium": ("create:veridium", "create:block/palettes/stone_types/natural/veridium_0"),
    "limestone": ("create:limestone", "create:block/palettes/stone_types/limestone"),
    "scoria": ("create:scoria", "create:block/palettes/stone_types/scoria"),
    "scorchia": ("create:scorchia", "create:block/palettes/stone_types/scorchia"),
    "quartz": ("minecraft:quartz_block", "minecraft:block/quartz_block_side"),
    "sandstone": ("minecraft:sandstone", "minecraft:block/sandstone"),
}

ROCK = ["#minecraft:stone_ore_replaceables", "#minecraft:deepslate_ore_replaceables", "minecraft:calcite",
        "minecraft:dripstone_block"] + [block for block, _ in HOSTS.values() if block.startswith("create:")]
REPLACEABLE = {
    "rock": ROCK,
    "ground": ROCK + ["#minecraft:dirt", "minecraft:gravel", "minecraft:clay", "minecraft:mud"],
    "nether": ["minecraft:netherrack", "minecraft:basalt", "minecraft:blackstone", "minecraft:soul_sand", "minecraft:soul_soil", "minecraft:magma_block"],
}

DEPOSITS = {
    "hematite_bed": ("bed", "create:crimsite", [("magnetite", 0.06, "seams"), ("hematite", 0.42, "pockets")],
                     (9, 14), (3, 6), None, "anywhere", (0, 96), 9, "rock"),
    "magnetite_bed": ("bed", None, [("hematite", 0.06, "seams"), ("magnetite", 0.42, "pockets")],
                      (8, 12), (3, 5), None, "anywhere", (-56, 8), 18, "rock"),
    "bog_iron": ("blanket", "goethite_ore", [], (6, 9), (1, 2), None, "wetland", (60, 64), 6, "ground"),
    "coal_measures": ("bed", None, [("siderite", 0.18, "seams"), ("minecraft:coal_ore", 0.22, "seams"),
                                           ("tfmg:fireclay", 1.0, "underclay"), ("siderite", 0.14, "pockets")],
                      (9, 13), (4, 6), None, "temperate", (16, 72), 15, "rock"),
    "sparry_iron": ("bed", "create:limestone", [("siderite", 0.40, "pockets")], (8, 12), (4, 7), None,
                    "alpine", (48, 120), 18, "rock"),
    "lead_zinc_bed": ("bed", "create:limestone", [("sphalerite", 0.20, "pockets"), ("galena", 0.13, "pockets"), ("fluorite", 0.10, "pockets")],
                      (9, 13), (3, 5), None, "anywhere", (-40, 36), 14, "rock"),
    "evaporite_bed": ("bed", "minecraft:sandstone", [("halite", 0.20, "seams"), ("borax", 0.08, "seams"), ("trona", 0.14, "seams"), ("sylvite", 0.10, "seams")],
                      (8, 12), (2, 4), None,
                      "arid_oxide", (52, 68), 14, "rock"),
    "zinc_oxide_bed": ("bed", "create:asurine", [("smithsonite", 0.24, "pockets")], (7, 10), (2, 4), None,
                       "anywhere", (36, 72), 18, "rock"),
    "manganese_bed": ("bed", "create:limestone", [("pyrolusite", 0.28, "pockets")], (8, 12), (3, 5), None,
                      "anywhere", (0, 60), 20, "rock"),
    "tungsten_skarn": ("bed", "create:limestone", [("scheelite", 0.25, "pockets"), ("bismuthinite", 0.02, "pockets"), ("emery", 0.04, "pockets"),
                                                     ("ruby", 0.01, "pockets")], (6, 9), (3, 4), None,
                       "hydrothermal", (-32, 40), 20, "rock"),
    "mercury_lens": ("bed", None, [("cinnabar", 0.25, "pockets")], (5, 8), (2, 4), None,
                     "hydrothermal", (0, 72), 30, "rock"),
    "pyrite_lode": ("bed", None, [("pyrite", 0.40, "pockets"), ("chalcopyrite", 0.05, "pockets"), ("sphalerite", 0.04, "pockets"), ("galena", 0.02, "pockets")],
                    (8, 12), (3, 5), None, "hydrothermal", (-24, 48), 16, "rock"),
    "fumarole_sulfur": ("bed", None, [("native_sulfur", 0.45, "pockets")], (5, 8), (1, 3), None, "fumarole", (32, 100), 6, "nether"),
    "porphyry_stock": ("plug", "minecraft:andesite",
                       [("chalcopyrite", 0.18, "pockets"), ("molybdenite", 0.03, "pockets"),
                        ("bornite", 0.04, "disseminated"), ("chalcocite", 0.04, "top"), ("covellite", 0.02, "top")],
                       (7, 11), None, (24, 40), "porphyry", (0, 70), 6, "rock"),
    "oxide_cap": ("blanket", "create:ochrum",
                  [("malachite", 0.20, "pockets"), ("azurite", 0.10, "pockets"), ("cuprite", 0.06, "disseminated"),
                   ("tenorite", 0.05, "disseminated"), ("native_copper", 0.02, "pockets"),
                   ("hemimorphite", 0.06, "pockets")],
                  (8, 12), (5, 8), None, "arid_oxide", (60, 64), 7, "rock"),
    "bauxite_blanket": ("blanket", "laterite", [("bauxite", 0.50, "pockets")], (9, 13), (4, 7), None,
                        "laterite", (60, 64), 6, "ground"),
    "nickel_laterite_blanket": ("blanket", "laterite", [("nickel_laterite", 0.40, "pockets")], (8, 12), (4, 6),
                                None, "laterite", (60, 64), 18, "ground"),
    "ion_clay_blanket": ("blanket", "ion_adsorption_clay_ore", [], (7, 10), (2, 4), None,
                         "ion_clay", (60, 64), 10, "ground"),
    "carbonatite_plug": ("plug", "carbonatite", [("bastnasite", 0.16, "pockets"), ("pyrochlore", 0.05, "disseminated"), ("monazite", 0.05, "top")],
                         (6, 9), None, (20, 34),
                         "carbonatite", (-56, 0), 30, "rock"),
    "syenite_massif": ("plug", "syenite", [("loparite", 0.05, "seams"), ("zircon", 0.02, "disseminated"), ("sapphire", 0.01, "disseminated")], (8, 12), None, (16, 26),
                       "alkaline", (-32, 32), 40, "rock"),
    "layered_intrusion": ("bed", "gabbro",
                          [("chromite", 0.12, "seams"), ("pentlandite", 0.05, "pockets"),
                           ("sperrylite", 0.006, "disseminated"), ("cooperite", 0.005, "disseminated"),
                           ("braggite", 0.005, "disseminated")],
                          (12, 15), (8, 12), None, "anywhere", (-60, -28), 120, "rock"),
    "nickel_sulfide": ("bed", "gabbro", [("pentlandite", 0.14, "pockets")], (9, 12), (5, 7), None,
                       "anywhere", (-60, -8), 45, "rock"),
    "pegmatite_dyke": ("vein", "minecraft:granite", [("xenotime", 0.08, "pockets"), ("euxenite", 0.04, "pockets"),
                                                         ("thortveitite", 0.01, "pockets"), ("beryl", 0.02, "pockets"),
                                                         ("tourmaline", 0.04, "pockets")],
                       (11, 15), (3, 5), (14, 24), "pegmatite", (-16, 48), 16, "rock"),
    "monazite_vein": ("vein", "minecraft:quartz_block", [("monazite", 0.25, "pockets")], (9, 13), (2, 3), (12, 18),
                      "pegmatite", (0, 40), 48, "rock"),
    "alaskite_body": ("plug", "alaskite", [("garnet", 0.02, "disseminated")], (8, 12), None, (14, 22),
                      "pegmatite", (-16, 56), 36, "rock"),
    "spodumene_pegmatite": ("vein", "minecraft:granite", [("spodumene", 0.30, "pockets"), ("beryl", 0.02, "pockets"), ("columbite", 0.02, "pockets")],
                            (10, 14), (3, 5), (12, 20),
                            "pegmatite", (0, 64), 18, "rock"),
    "beryllium_tuff": ("bed", "minecraft:tuff", [("bertrandite", 0.10, "disseminated"), ("fluorite", 0.05, "pockets")], (8, 12), (3, 5), None,
                       "arid_oxide", (40, 70), 30, "rock"),
    "tin_vein": ("vein", None, [("cassiterite", 0.36, "pockets"), ("wolframite", 0.16, "pockets"), ("topaz", 0.03, "pockets"),
                               ("bismuthinite", 0.03, "pockets")],
                 (10, 15), (2, 3), (12, 24), "pegmatite", (-16, 56), 9, "rock"),
    "silver_vein": ("vein", "minecraft:calcite", [("argentite", 0.38, "pockets"), ("native_silver", 0.16, "pockets")],
                    (10, 15), (1, 2), (14, 26), "hydrothermal", (-32, 64), 12, "rock"),
    "cobalt_vein": ("vein", "minecraft:calcite", [("cobaltite", 0.45, "pockets")], (8, 12), (1, 2), (12, 20),
                    "hydrothermal", (-32, 32), 15, "rock"),
    "pitchblende_vein": ("vein", "minecraft:calcite", [("uraninite", 0.30, "pockets"), ("native_silver", 0.08, "pockets"), ("cobaltite", 0.08, "pockets"),
                                                             ("native_bismuth", 0.04, "pockets")],
                         (8, 12), (1, 2), (12, 20), "hydrothermal", (-40, 24), 36, "rock"),
    "roll_front": ("bed", "minecraft:sandstone", [("uraninite", 0.14, "pockets")], (9, 13), (2, 4), None, "arid_oxide", (20, 56), 30, "rock"),
    "graphite_schist": ("bed", "minecraft:deepslate", [("graphite", 0.24, "disseminated"), ("garnet", 0.05, "pockets")], (9, 13), (3, 5), None, "anywhere", (-48, 8), 40, "rock"),
    "antimony_vein": ("vein", "minecraft:quartz_block", [("stibnite", 0.34, "pockets"), ("native_gold", 0.02, "pockets")], (9, 13), (1, 2), (12, 20),
                      "hydrothermal", (-24, 48), 24, "rock"),
    "gold_quartz_vein": ("vein", "minecraft:quartz_block", [("native_gold", 0.10, "pockets"), ("stibnite", 0.03, "pockets"), ("galena", 0.03, "disseminated")],
                         (10, 14), (1, 2), (14, 24), "hydrothermal", (-40, 40), 20, "rock"),
}

# The table's sizes, cut down: a deposit's length and height are scaled by LENGTH and a bed's thickness by DEPTH,
# so a bed keeps about a quarter of its volume and a vein or plug about a third. A vein stays as thin as it was.
LENGTH, DEPTH = 0.6, 0.75


def shrink(span, factor):
    return None if span is None else tuple(max(1, round(v * factor)) for v in span)


PLACERS = {
    "monazite": (54, 66, 1, 9),
    "ilmenite": (54, 66, 2, 12),
    "rutile": (54, 66, 1, 9),
    "cassiterite": (54, 66, 1, 9),
    "zircon": (54, 66, 1, 9),
    "native_gold": (54, 66, 1, 6),
    "garnet": (54, 66, 1, 9),
}

REMOVED = {
    "vanilla_iron": ["minecraft:ore_iron_upper", "minecraft:ore_iron_middle", "minecraft:ore_iron_small"],
    "create_zinc": ["create:zinc_ore"],
    # native copper is rare; the copper you find is in sulfide and oxide ores
    "vanilla_copper": ["minecraft:ore_copper", "minecraft:ore_copper_large"],
}
TFMG_SWITCHED_OFF = ("lead_ore", "lithium_ore", "nickel_ore")
TFMG_METAL_LAYERS = {"tfmg:galena", "tfmg:bauxite"}

STORAGE_BLOCKS = [f"fundamentals:{name}" for _, form, name in items() if form == "block"]
PLASTIC_BLOCKS = [f"fundamentals:{dye}_plastic_block" for dye in ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                                                                  "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")]
OTHER_MINEABLE = {"pickaxe": ["fundamentals:bloomery", "fundamentals:panel_rack", "fundamentals:solar_panel", "fundamentals:mixer_settler", "fundamentals:plastic_fluid_tank",
                                "fundamentals:magnetomigration_cell", "fundamentals:dyed_plastic_pipe", "fundamentals:titanium_pipe",
                                "fundamentals:titanium_mechanical_pump", "fundamentals:titanium_fluid_valve", "fundamentals:titanium_fluid_tank",
                                "fundamentals:mercury_thermometer", "fundamentals:spirit_thermometer", "fundamentals:bimetallic_thermometer", "fundamentals:type_k_thermocouple", "fundamentals:type_s_thermocouple", "fundamentals:mercury_barometer", "fundamentals:barograph", "fundamentals:waste_canister", "fundamentals:power_supply", "fundamentals:field_mill", "fundamentals:bismuth_crystal",
                                "fundamentals:laminated_glass", "fundamentals:laminated_glass_pane", "fundamentals:sapphire_window", "fundamentals:blast_door", "fundamentals:alarm_tube", "fundamentals:spectrometer", "fundamentals:oscilloscope",
                                "fundamentals:fortin_barometer", "fundamentals:dip_needle", "fundamentals:gravimeter", "fundamentals:transit_telescope", "fundamentals:copper_mesh", "fundamentals:copper_mesh_pane",
                                "fundamentals:nmc_cell_bank", "fundamentals:lfp_cell_bank", "fundamentals:lead_acid_cell_bank", "fundamentals:supercapacitor_cell_bank",
                                "fundamentals:vanadium_flow_stack", "fundamentals:flywheel_store", "fundamentals:muon_telescope", "fundamentals:geophone",
                                "fundamentals:seismograph", "fundamentals:holotable", "fundamentals:pressurised_water_reactor", "fundamentals:steam_turbine",
                                "fundamentals:cooling_tower", "fundamentals:plant_part", "fundamentals:plant_shell", "fundamentals:corium", "fundamentals:programmable_arm"] + BUILDING_BLOCKS + STORAGE_BLOCKS + PLASTIC_BLOCKS + FIXTURE_BLOCKS
                + [f"fundamentals:{name}" for name in OXIDATION_BLOCKS]}
# Laminated glass wants a pickaxe of iron; sapphire, Mohs 9, and the blast door's armour plate want diamond.
OTHER_TIERED = {"stone": STORAGE_BLOCKS + [f"fundamentals:{name}" for name in OXIDATION_BLOCKS if name != "inert_storage_drum"]
                + ["fundamentals:copper_mesh", "fundamentals:copper_mesh_pane"],
                "iron": ["fundamentals:laminated_glass", "fundamentals:laminated_glass_pane", "fundamentals:corium"],
                "diamond": ["fundamentals:sapphire_window", "fundamentals:blast_door"]}

SHARED = ("aluminum",)

DISPLAY = {"bastnasite": "Bastnäsite", "ion_adsorption_clay": "Ion-Adsorption Clay", "argentite": "Acanthite", "columbite": "Columbite-Tantalite"}

DROPS = {"core": (2, 3, 1.0), "edge": (1, 1, 1.0), "trace": (1, 1, 0.5)}

# Ores mined as rock and crushed, not picked: the mineral is too fine or too lean to sort by hand, as in every modern spodumene mine.
# Each drops lumps of its ore rock as many as the raw mineral it used to, and a lump crushes to one raw mineral and the rest of the
# rock, so grade still sets the yield. Coarse and massive ores (galena lodes, magnetite beds, beryl crystals) still drop the mineral.
CRUSH_FIRST = {
    # Greenbushes, Pilgangoora and Kings Mountain ore: spodumene in feldspar, quartz and muscovite, a little tantalite in it
    "spodumene": ("spodumene_pegmatite", [("fundamentals:plagioclase_feldspar", 1.0), ("fundamentals:plagioclase_feldspar", 0.5), ("minecraft:quartz", 0.5),
                                          ("fundamentals:muscovite", 0.25), ("fundamentals:raw_columbite", 0.02)]),
}


def mined_as(mineral):
    """What a mined ore block of this mineral drops: the raw mineral, or a lump of its ore rock."""
    return f"fundamentals:{CRUSH_FIRST[mineral][0]}" if mineral in CRUSH_FIRST else raw_item(mineral)

SILK_TOUCH = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}


def overlay(texture):
    faces = {side: {"texture": "#ore", "cullface": side} for side in ("down", "up", "north", "south", "west", "east")}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": texture, "ore": texture},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]}


def rock_files(name, display, lang):
    write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"fundamentals:block/{name}"}}})
    write(ASSETS / f"models/block/{name}.json", cube(f"fundamentals:block/{name}"))
    write(ASSETS / f"models/item/{name}.json", {"parent": f"fundamentals:block/{name}"})
    lang[f"block.fundamentals.{name}"] = display
    write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [drop_self(name)]})


def silk_or_raw(block, mineral, count=1, chance=1.0):
    raw = {"type": "minecraft:item", "name": mined_as(mineral),
           "functions": [{"function": "minecraft:set_count", "count": count},
                         {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                          "formula": "minecraft:ore_drops"},
                         {"function": "minecraft:explosion_decay"}]}
    if chance < 1:
        raw["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return {"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "name": block, "conditions": [SILK_TOUCH]}, raw]}


def ore_files(mineral, display, lang):
    name, whole = f"{mineral}_ore", mineral in WHOLE
    parts, pools = [], []
    if not whole:
        parts += [{"when": {"host": host}, "apply": {"model": f"fundamentals:block/host/{host}"}} for host in HOSTS]
    for grade in GRADES:
        models = []
        for v in range(VARIANTS):
            texture = f"fundamentals:block/{name}_{grade}_{v}"
            write(ASSETS / f"models/block/ore/{name}_{grade}_{v}.json", cube(texture) if whole else overlay(texture))
            models.append({"model": f"fundamentals:block/ore/{name}_{grade}_{v}"})
        parts.append({"when": {"grade": grade}, "apply": models})
        low, high, chance = DROPS[grade]
        count = low if low == high else {"type": "minecraft:uniform", "min": low, "max": high}
        pools.append({"rolls": 1, "bonus_rolls": 0,
                      "conditions": [{"condition": "minecraft:block_state_property", "block": f"fundamentals:{name}",
                                      "properties": {"grade": grade}}],
                      "entries": [silk_or_raw(f"fundamentals:{name}", mineral, count, chance)]})
    write(ASSETS / f"blockstates/{name}.json", {"multipart": parts})
    item = cube(f"fundamentals:block/{name}_edge_0") if whole else {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/stone", "base": "minecraft:block/stone",
                     "ore": f"fundamentals:block/{name}_edge_0"},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16],
                      "faces": {side: {"texture": tex} for side in ("down", "up", "north", "south", "west", "east")}}
                     for tex in ("#base", "#ore")]}
    write(ASSETS / f"models/item/{name}.json", item)
    lang[f"block.fundamentals.{name}"] = display if whole else f"{display} Ore"
    if mineral in VANILLA_RAW:
        (ASSETS / f"models/item/raw_{mineral}.json").unlink(missing_ok=True)
        lang.pop(f"item.fundamentals.raw_{mineral}", None)
    else:
        write(ASSETS / f"models/item/raw_{mineral}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/raw_{mineral}"}})
        lang[f"item.fundamentals.raw_{mineral}"] = f"Raw {display}"
    write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": pools})
    crushing_files(mineral)


# bauxite ore is crushed by Create's own c:ores/aluminum recipe
CRUSHED_ELSEWHERE = {"bauxite"}


def crushing_files(mineral):
    """A silk-touched ore block crushed as Create crushes iron ore: the raw mineral, a likely second, experience, a little rock."""
    if mineral in CRUSHED_ELSEWHERE:
        return
    if mineral in CRUSH_FIRST:
        lump, rest = CRUSH_FIRST[mineral]
        freed = [{"id": raw_item(mineral)}] + [{"id": item, "chance": chance} if chance < 1 else {"id": item} for item, chance in rest]
        crushed = freed + [{"id": "create:experience_nugget", "chance": 0.75}]
        # a silk-touched block is a lump of edge ore; a millstone gives at most four things, so it keeps the first four
        for kind, time, source, results in (("crushing", 250, lump, crushed), ("milling", 300, lump, freed[:4]), ("crushing", 250, f"{mineral}_ore", crushed)):
            write(DATA / f"recipe/{kind}/{source}.json", {"type": f"create:{kind}", "ingredients": [{"item": f"fundamentals:{source}"}],
                                                       "processing_time": time, "results": results})
        return
    results = [{"id": raw_item(mineral)}, {"id": raw_item(mineral), "chance": 0.75}, {"id": "create:experience_nugget", "chance": 0.75}]
    if mineral not in WHOLE:
        results.append({"id": "minecraft:cobblestone", "chance": 0.125})
    write(DATA / f"recipe/crushing/{mineral}_ore.json", {"type": "create:crushing", "ingredients": [{"item": f"fundamentals:{mineral}_ore"}],
                                                        "processing_time": 250, "results": results})


def state(block, **properties):
    out = {"Name": ns(block)}
    if properties:
        out["Properties"] = properties
    return out


def placed(feature, per_chunk, y_min, y_max):
    frequency = {"type": "minecraft:count", "count": per_chunk} if per_chunk >= 1 \
        else {"type": "minecraft:rarity_filter", "chance": round(1 / per_chunk)}
    return {"feature": feature,
            "placement": [frequency, {"type": "minecraft:in_square"},
                          {"type": "minecraft:height_range",
                           "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": y_min},
                                      "max_inclusive": {"absolute": y_max}}},
                          {"type": "minecraft:biome"}]}


def tfmg_worldgen():
    for name in TFMG_SWITCHED_OFF:
        write(TFMG / f"neoforge/biome_modifier/{name}.json", {"type": "neoforge:none"})
    with zipfile.ZipFile(TFMG_JAR) as jar:
        feature = json.loads(jar.read("data/tfmg/worldgen/configured_feature/tfmg_striated_ores_overworld.json"))
        placement = json.loads(jar.read("data/tfmg/worldgen/placed_feature/tfmg_striated_ores_overworld.json"))
    patterns = feature["config"]["layer_patterns"]
    kept = [p for p in patterns if not TFMG_METAL_LAYERS & {t["state"]["Name"] for layer in p for alts in layer["targets"] for t in alts}]
    assert 0 < len(kept) < len(patterns), "The Factory's striated layers changed; re-check which carry metal"
    feature["config"]["layer_patterns"] = kept
    rarity = next(p for p in placement["placement"] if p["type"] == "minecraft:rarity_filter")
    rarity["chance"] = round(rarity["chance"] * len(patterns) / len(kept))
    write(TFMG / "worldgen/configured_feature/tfmg_striated_ores_overworld.json", feature)
    write(TFMG / "worldgen/placed_feature/tfmg_striated_ores_overworld.json", placement)


def main():
    textures = {p.stem for p in (ASSETS / "textures/block").glob("*.png")}
    expected = {f"{name}_ore_{g}_{v}" for name in ORES for g in GRADES for v in range(VARIANTS)} | set(ROCKS)
    raw_textures = {p.stem for p in (ASSETS / "textures/item").glob("raw_*.png")}
    ours = {f"raw_{name}" for name in ORES if name not in VANILLA_RAW}
    assert raw_textures == ours, f"raw item textures and ORES disagree: {sorted(raw_textures ^ ours)}"
    stale = {name for name in textures if "_ore_" in name} - expected
    assert not (expected - textures) and not stale, \
        f"textures and block tables disagree: missing {sorted(expected - textures)}, stale {sorted(stale)}"
    generated = {ore for _, _, ores, *_ in DEPOSITS.values() for ore, _, _ in ores if ":" not in ore} | set(PLACERS) \
        | {row[1][:-4] for row in DEPOSITS.values() if row[1] and row[1].endswith("_ore")}
    assert generated == set(ORES), f"ores that never generate, or unknown ores: {sorted(generated ^ set(ORES))}"

    for stale in (DATA / "worldgen", DATA / "neoforge", TFMG / "worldgen", TFMG / "neoforge", DATA / "tags/worldgen", DATA / "tags/block/ores", DATA / "tags/item/ores",
                  DATA / "tags/item/raw_materials", C_TAGS / "block/ores", C_TAGS / "item/ores", C_TAGS / "item/raw_materials", C_TAGS / "item/gems"):
        shutil.rmtree(stale, ignore_errors=True)
    shutil.rmtree(ASSETS / "models/block/ore", ignore_errors=True)

    lang = read_lang()
    lang["itemGroup.fundamentals.minerals"] = "Fundamentals"

    for host, (_, texture) in HOSTS.items():
        write(ASSETS / f"models/block/host/{host}.json", cube(texture))

    blocks, by_tool, by_tier, by_commodity, raw_by_commodity = [], {}, {}, {}, {}
    for name, tool in ROCKS.items():
        rock_files(name, name.replace("_", " ").title(), lang)
        blocks.append({"name": name, "soft": tool == "shovel"})
        by_tool.setdefault(tool, []).append(f"fundamentals:{name}")
    for name, (commodity, tool, tier) in ORES.items():
        block = f"fundamentals:{name}_ore"
        ore_files(name, DISPLAY.get(name, name.replace("_", " ").title()), lang)
        tools = (tool,) if isinstance(tool, str) else tool
        blocks.append({"name": f"{name}_ore", "soft": tools[0] == "shovel", "mineral": name}
                      | ({"raw": VANILLA_RAW[name]} if name in VANILLA_RAW else {}))
        for each in tools:
            by_tool.setdefault(each, []).append(block)
        if tier:
            by_tier.setdefault(tier, []).append(block)
        by_commodity.setdefault(commodity, []).append(block)
        raw_by_commodity.setdefault(commodity, []).append(raw_item(name))
    write_lang(lang)

    for tool, names in by_tool.items():
        tag(MC_TAGS / f"mineable/{tool}.json", names + OTHER_MINEABLE.get(tool, []))
    for tier in by_tier.keys() | OTHER_TIERED.keys():
        tag(MC_TAGS / f"needs_{tier}_tool.json", by_tier.get(tier, []) + OTHER_TIERED.get(tier, []))
    for kind in ("block", "item"):
        tag(C_TAGS / f"{kind}/ores.json", [f"#fundamentals:ores/{c}" for c in by_commodity])
        for commodity, names in by_commodity.items():
            tag(DATA / f"tags/{kind}/ores/{commodity}.json", names)
        for commodity in SHARED:
            tag(C_TAGS / f"{kind}/ores/{commodity}.json", [f"#fundamentals:ores/{commodity}"])
    tag(C_TAGS / "item/raw_materials.json", [f"#fundamentals:raw_materials/{c}" for c in raw_by_commodity])
    for commodity, names in raw_by_commodity.items():
        tag(DATA / f"tags/item/raw_materials/{commodity}.json", names)
    for commodity in SHARED:
        tag(C_TAGS / f"item/raw_materials/{commodity}.json", [f"#fundamentals:raw_materials/{commodity}"])
    for gem in GEMS:
        tag(C_TAGS / f"item/gems/{gem}.json", [raw_item(gem)])
    tag(C_TAGS / "item/gems.json", [f"#c:gems/{gem}" for gem in GEMS])
    from build_chemica_compat import optional, raw_materials
    from build_create_nuclear_compat import raw_materials as create_nuclear_raw
    removed = raw_materials()
    for metal, theirs in create_nuclear_raw().items():
        removed[metal] = removed.get(metal, []) + theirs
    for metal, theirs in removed.items():
        write(C_TAGS / f"item/raw_materials/{metal}.json", {"replace": False, "values": [], "remove": optional(theirs)})
    for key, values in REPLACEABLE.items():
        tag(DATA / f"tags/block/deposit_replaceable/{key}.json", values)

    by_biomes = {}
    for name, (shape, host, ores, radius, thickness, height, where, y, chunks, replaces) in DEPOSITS.items():
        radius, height = shrink(radius, LENGTH), shrink(height, LENGTH)
        if shape in ("bed", "blanket"):
            thickness = shrink(thickness, DEPTH)
        entries = [{"state": state(ore if ":" in ore else f"{ore}_ore"), "fraction": share, "style": style} for ore, share, style in ores]
        config = {"shape": shape, "ores": entries,
                  "radius": {"min": radius[0], "max": radius[1]},
                  "thickness": {"min": (thickness or (1, 1))[0], "max": (thickness or (1, 1))[1]},
                  "replaceable": f"fundamentals:deposit_replaceable/{replaces}"}
        if host:
            config["host"] = state(host)
        if height:
            config["height"] = {"min": height[0], "max": height[1]}
        write(DATA / f"worldgen/configured_feature/{name}.json", {"type": "fundamentals:deposit", "config": config})
        write(DATA / f"worldgen/placed_feature/{name}.json", placed(f"fundamentals:{name}", 1 / chunks, *y))
        by_biomes.setdefault(where, []).append(f"fundamentals:{name}")
    for name, (y_min, y_max, per_chunk, size) in PLACERS.items():
        write(DATA / f"worldgen/configured_feature/placer_{name}.json", {
            "type": "minecraft:ore",
            "config": {"discard_chance_on_air_exposure": 0.0, "size": size,
                       "targets": [{"state": state(f"{name}_ore", grade="edge", host="sand"),
                                    "target": {"predicate_type": "minecraft:block_match", "block": "minecraft:sand"}}]}})
        write(DATA / f"worldgen/placed_feature/placer_{name}.json",
              placed(f"fundamentals:placer_{name}", per_chunk, y_min, y_max))
        by_biomes.setdefault("placer", []).append(f"fundamentals:placer_{name}")

    for where, features in by_biomes.items():
        tag(DATA / f"tags/worldgen/biome/deposit/{where}.json", BIOMES[where])
        write(DATA / f"neoforge/biome_modifier/add_{where}_deposits.json", {
            "type": "neoforge:add_features", "biomes": f"#fundamentals:deposit/{where}", "features": features,
            "step": "underground_decoration"})
    for name, features in REMOVED.items():
        write(DATA / f"neoforge/biome_modifier/remove_{name}.json", {
            "type": "neoforge:remove_features", "biomes": "#minecraft:is_overworld", "features": features,
            "steps": ["underground_ores"]})
    tfmg_worldgen()
    write(RESOURCES / "fundamentals_ores.json", {
        "blocks": blocks, "hosts": {host: block for host, (block, _) in HOSTS.items()}})
    print(f"wrote {len(blocks)} blocks ({len(ORES)} minerals, {len(ROCKS)} rocks), "
          f"{len(DEPOSITS)} deposit types, {len(PLACERS)} placers")


if __name__ == "__main__":
    main()
