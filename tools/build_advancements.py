#!/usr/bin/env python3
import re
import shutil

from common import ASSETS, DATA, JAVA, VANILLA_RAW, raw_item, read_lang, tag, write, write_lang
from build_ore_data import DISPLAY, ORES
from build_heat_data import THERMOMETERS
from build_separation_data import DISSOLVES, PLANT_ITEMS, TITANIUM_PIPEWORK
from build_uses_data import BLOCKS as USES_BLOCKS, FERTILISERS, ITEMS as USES_ITEMS, MAGNETS, PGM_ITEMS, PLASTIC_BLOCKS, PLASTIC_ITEMS
from paint_elements import ELEMENTS
from paint_materials import items as material_items
from paint_oxidation import BLOCKS as OXIDATION_BLOCKS, FAMILIES as WEATHERING

OUT = DATA / "advancement"
ELEMENT_TAGS = DATA / "tags/item/elements"
CONTENT = JAVA / "content"
RAW = [f"fundamentals:raw_{mineral}" for mineral in ORES if mineral not in VANILLA_RAW]
GRINDING = sorted(f"fundamentals:grinding/{p.stem}" for p in (DATA / "recipe/grinding").glob("*.json"))
SYMBOLS = {symbol: z for z, (symbol, _, _) in ELEMENTS.items()}
NAME = {symbol: name for symbol, name, _ in ELEMENTS.values()}
RARE_EARTHS = [NAME[s].lower() for s in ("La", "Ce", "Pr", "Nd", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu", "Y", "Sc")]

FORM_ADDS = {"oxide": "O", "fluoride": "F", "oxalate": "C2O4"}
MATERIAL_FORMULAS = {
    "steel": "Fe-C", "bronze": "Cu-Sn", "brass": "Cu-Zn", "blister_copper": "Cu", "crude_tin": "Sn-Fe", "lead_bullion": "Pb-Ag",
    "ferromanganese": "Fe-Mn", "ferronickel": "Fe-Ni", "ferromolybdenum": "Fe-Mo", "ferrotungsten": "Fe-W", "ferrovanadium": "Fe-V",
    "didymium": "(Pr,Nd)", "tin_concentrate": "SnO2", "copper_concentrate": "CuFeS2", "lead_concentrate": "PbS", "zinc_concentrate": "ZnS",
    "platinum_group_concentrate": "Pt,Pd,Rh,Ru,Ir,Os",
    "bastnasite_concentrate": "(Ce,La,Nd)CO3F",
    "light_rare_earth_concentrate": "(La,Ce,Pr,Nd,Sm,Th)PO4",
    "heavy_rare_earth_concentrate": "(Y,Gd,Tb,Dy,Ho,Er,Tm,Yb,Lu)PO4",
    "ion_adsorption_clay": "Al2Si2O5(OH)4,(Y,La,Nd,Dy)",
}
ITEM_FORMULAS = {
    "phosphor": "Y2O3,Eu,LaPO4,Ce,Tb", "didymium_glass": "SiO2,(Pr,Nd)", "roasted_cobaltite": "Co3O4", "roasted_chalcopyrite": "CuO,Fe2O3",
    "rhenium_flue_dust": "Re2O7", "tungsten_carbide": "WC", "tungsten_filament": "W", "clarifier_sludge": "Fe(OH)3,Al(OH)3,Th(OH)4",
    "copper_calcine": "CuO,Fe2O3", "zinc_oxide": "ZnO", "roasted_pentlandite": "NiO,Fe2O3", "lithium_chloride": "LiCl",
    "ferroboron": "FeB", "soda_ash": "Na2CO3", "sodium_chromate": "Na2CrO4", "sodium_dichromate": "Na2Cr2O7", "aluminium_powder": "Al",
    "roasted_tin_concentrate": "SnO2,Fe2O3", "solder": "Sn-Pb", "titania_slag": "TiO2,FeO", "magnesium_chloride": "MgCl2",
    "silver_zinc_crust": "Ag-Zn", "litharge": "PbO", "thorium_nitrate": "Th(NO3)4", "gas_mantle": "ThO2,CeO2",
    "ammonium_chloride": "NH4Cl", "insoluble_residue": "Ru,Rh,Ir,Os", "iridium_rhodium_residue": "Ir,Rh",
    "ammonium_chloroplatinate": "(NH4)2PtCl6", "dichlorodiammine_palladium": "Pd(NH3)2Cl2", "ammonium_chlororuthenate": "(NH4)2RuCl6",
    "ammonium_chloroiridate": "(NH4)2IrCl6", "ammonium_chlororhodate": "(NH4)3RhCl6", "reforming_catalyst": "Pt,Re,Al2O3", "hydrotreating_catalyst": "CoO,MoO3,Al2O3",
    "steel_magnet": "Fe-C", "hot_steel": "Fe-C", "hardened_steel": "Fe-C", "galvanic_cell": "Cu,Zn,H2SO4,H2O",
    "spent_fuel_rod": "UO2,Zr,Cs,Sr", "cooled_spent_fuel": "UO2,Cs,Sr", "vitrified_waste": "SiO2,B2O3,Cs,Sr", "waste_canister": "Fe,SiO2,Cs,Sr",
    "platinum_rhodium_gauze": "Pt-Rh", "osmium_filament": "Os",
    "salt": "NaCl", "salt_cake": "Na2SO4", "oxalic_acid": "H2C2O4", "roasted_bastnasite": "(Ce,La,Nd)OF", "light_rare_earth_sulfate": "(La,Ce,Pr,Nd,Sm)2(SO4)3",
    "heavy_rare_earth_sulfate": "(Y,Gd,Tb,Dy,Ho,Er,Tm,Yb,Lu)2(SO4)3", "light_rare_earth_carbonate": "(La,Ce,Pr,Nd,Sm)2(CO3)3",
    "heavy_rare_earth_carbonate": "(Y,Gd,Tb,Dy,Ho,Er,Tm,Yb,Lu)2(CO3)3", "cerium_concentrate": "CeO2,(La,Nd)OF", "europium_sulfate": "EuSO4","calcium_chloride": "CaCl2", "calcium_ingot": "Ca", "white_phosphorus": "P4",
    "hydrochloric_acid_bucket": "HCl", "nitric_acid_bucket": "HNO3", "phosphoric_acid_bucket": "H3PO4", "hydrofluoric_acid_bucket": "HF",
    "aqua_regia_bucket": "HNO3,HCl", "bromine_bucket": "Br2", "seawater_bucket": "H2O,NaCl,MgCl2",
    "iron_bloom": "Fe,Fe2SiO4", "roasted_galena": "PbO", "calcined_spodumene": "LiAlSi2O6", "photovoltaic_panel": "Si",
    "clarifier_sludge_block": "Fe(OH)3,Al(OH)3,Th(OH)4", "mercury": "Hg",
    "crude_zirconium_tetrachloride": "ZrCl4,HfCl4", "zirconium_tetrachloride": "ZrCl4", "hafnium_tetrachloride": "HfCl4",
    "yttria_stabilised_zirconia": "ZrO2,Y2O3", "beryl_frit": "Be3Al2Si6O18", "beryllium_hydroxide": "Be(OH)2",
    "ammonium_fluoroberyllate": "(NH4)2BeF4", "beryllium_pebbles": "Be",
    "dimensionally_stable_anode": "Ti,RuO2,IrO2", "red_mud": "Fe2O3,TiO2,Al2O3,SiO2,Na2O,(Sc,Y,La,Ce)", "red_mud_block": "Fe2O3,TiO2,Al2O3,SiO2,Na2O,(Sc,Y,La,Ce)", "aluminium_hydroxide": "Al(OH)3",
    "alumina": "Al2O3", "cryolite": "Na3AlF6",
    "nickel_oxide": "NiO", "nickel_pellets": "Ni",
    "tungstic_acid": "H2WO4", "ammonium_paratungstate": "(NH4)10H2W12O42", "ammonium_perrhenate": "NH4ReO4", "lithium_carbonate": "Li2CO3",
    "mcraly_powder": "Ni-Co-Cr-Al-Y",
    "boric_acid": "H3BO3", "galvanized_steel_plate": "Fe-C,Zn", "roasted_siderite": "Fe2O3,Fe3O4",
    "yellowcake": "(NH4)2U2O7", "uranium_tetrafluoride": "UF4", "uranium_dioxide": "UO2", "uranium_fuel_pellet": "UO2", "depleted_uranium_oxide": "U3O8",
    "zircaloy_tube": "Zr-Sn", "boron_carbide": "B4C", "potassium_bifluoride": "KHF2", "leached_silica": "SiO2", "mixed_alum": "KAl(SO4)2,RbAl(SO4)2,CsAl(SO4)2,H2O", "potassium_alum": "KAl(SO4)2,H2O", "rubidium_alum": "RbAl(SO4)2,H2O", "caesium_alum": "CsAl(SO4)2,H2O", "potassium_sulfate": "K2SO4", "rubidium_chloride": "RbCl", "caesium_chloride": "CsCl", "rubidium_ampoule": "Rb", "caesium_ampoule": "Cs", "thorium_dioxide": "ThO2",
    "puddle_ball": "Fe,Fe2SiO4",
    "graphite": "C", "potash": "KCl", "gold_amalgam": "Au,Hg", "potassium_fluorotantalate": "K2TaF7",
    "lead_grid": "Pb-Sb", "lead_paste": "3PbO·PbSO4·H2O", "pasted_lead_plate": "Pb,3PbO·PbSO4·H2O", "lead_dioxide_plate": "Pb,PbO2",
    "sponge_lead_plate": "Pb", "lead_acid_cell": "Pb,PbO2,H2SO4,C2H4", "manganese_sulfate": "MnSO4", "cobalt_sulfate": "CoSO4",
    "nmc_hydroxide": "(Ni,Mn,Co)(OH)2", "nmc_cathode": "Li(Ni,Mn,Co)O2", "iron_phosphate": "FePO4", "lfp_cathode": "LiFePO4,C",
    "lithium_fluoride": "LiF", "lithium_hexafluorophosphate": "LiPF6", "ethylene_carbonate": "C3H4O3",
    "nickel_hydroxide": "Ni(OH)2", "hydride_alloy": "(La,Ce)Ni5", "nickel_metal_hydride_cell": "(La,Ce)Ni5,NiOOH,NaOH,C2H4",
    "polysilicon": "Si", "silicon_boule": "Si", "silicon_wafer": "Si", "zinc_leach_residue": "ZnFe2O4,PbSO4,Ge,In", "led_chip": "InGaN,Al2O3",
    "indium_tin_oxide": "In2O3,SnO2",
    "vanadium_pentoxide": "V2O5", "cement_clinker": "Ca3SiO5,Ca2SiO4,Ca3Al2O6,Ca2AlFeO5", "gypsum": "CaSO4,H2O", "plagioclase_feldspar": "NaAlSi3O8,CaAl2Si2O8", "muscovite": "KAl3Si3O10(OH)2", "spodumene_pegmatite": "LiAlSi2O6,NaAlSi3O8,SiO2", "high_purity_quartz": "SiO2", "phosphogypsum": "CaSO4,H2O,P2O5",
    "phosphogypsum_block": "CaSO4,H2O,P2O5", "calomel": "Hg2Cl2", "copper_cement": "Cu", "cobalt_cake": "Co,Zn", "anode_mud": "MnO2",
    "jarosite": "NH4Fe3(SO4)2(OH)6,Pb,As", "jarosite_block": "NH4Fe3(SO4)2(OH)6,Pb,As", "lead_silver_residue": "PbSO4,Ag", "ammonium_nitrate": "NH4NO3", "urea": "CO(NH2)2", "superphosphate": "Ca(H2PO4)2,CaSO4",
    "ammonium_phosphate": "NH4H2PO4", "npk_fertiliser": "NH4NO3,NH4H2PO4,KCl",
    "neodymium_iron_boron_magnet": "Nd2Fe14B,Ni", "dysprosium_neodymium_iron_boron_magnet": "(Nd,Dy)2Fe14B,Ni", "samarium_cobalt_magnet": "Sm2(Co,Fe,Cu,Zr)17",
    "alnico_magnet": "Fe-Al-Ni-Co-Cu",
    "mercury_thermometer": "Hg,SiO2", "spirit_thermometer": "C12H26,SiO2", "bimetallic_thermometer": "Cu-Zn,Fe", "type_k_thermocouple": "Ni-Cr,Ni-Al", "type_s_thermocouple": "Pt-Rh,Pt", "mercury_barometer": "Hg,SiO2", "barograph": "Cu-Zn,Fe",
    "ziegler_natta_catalyst": "TiCl3,AlCl3", "pvc_resin": "C2H3Cl", "pvc_sheet": "C2H3Cl",
    **{name: "Ti" for name in TITANIUM_PIPEWORK},
    **{name: "C2H4" for name in PLASTIC_BLOCKS},
    "rusty_iron_ingot": "Fe,Fe2O3", "rusty_steel_ingot": "Fe-C,Fe2O3", "canister": "Fe", "argon_canister": "Fe,Ar", "inert_storage_drum": "Fe",
    **{name: {"bronze": "Cu-Sn,Cu2CO3(OH)2", "silver": "Ag,Ag2S"}.get(metal) or next(f"{sym},O" for sym, n in NAME.items() if n.lower() == metal)
       for metal in WEATHERING for name in OXIDATION_BLOCKS if name.endswith(f"_{metal}_block")},
}
OTHER_FORMULAS = {
    "minecraft": {
        "water_bucket": "H2O", "ice": "H2O", "snowball": "H2O",
        "coal": "C", "charcoal": "C", "coal_block": "C", "diamond": "C", "diamond_block": "C",
        "raw_iron": "Fe", "iron_ingot": "Fe", "iron_nugget": "Fe", "iron_block": "Fe", "raw_iron_block": "Fe",
        "raw_copper": "Cu", "copper_ingot": "Cu", "copper_block": "Cu", "raw_copper_block": "Cu", "copper_ore": "Cu", "deepslate_copper_ore": "Cu",
        "raw_gold": "Au", "gold_ingot": "Au", "gold_nugget": "Au", "gold_block": "Au", "raw_gold_block": "Au",
        "gold_ore": "Au", "deepslate_gold_ore": "Au", "nether_gold_ore": "Au",
        "quartz": "SiO2", "quartz_block": "SiO2", "nether_quartz_ore": "SiO2", "amethyst_shard": "SiO2", "flint": "SiO2", "sand": "SiO2",
        "emerald": "Be3Al2Si6O18", "emerald_block": "Be3Al2Si6O18", "emerald_ore": "Be3Al2Si6O18", "deepslate_emerald_ore": "Be3Al2Si6O18",
        "lapis_lazuli": "(Na,Ca)8(AlSiO4)6(SO4,S,Cl)2", "lapis_block": "(Na,Ca)8(AlSiO4)6(SO4,S,Cl)2",
        "calcite": "CaCO3", "dripstone_block": "CaCO3", "pointed_dripstone": "CaCO3",
        "bone": "Ca5(PO4)3OH", "bone_meal": "Ca5(PO4)3OH", "bone_block": "Ca5(PO4)3OH",
        "gunpowder": "KNO3,C,S", "clay_ball": "Al2Si2O5(OH)4", "clay": "Al2Si2O5(OH)4",
    },
    "create": {
        "zinc_ingot": "Zn", "zinc_nugget": "Zn", "zinc_block": "Zn", "raw_zinc": "Zn", "raw_zinc_block": "Zn", "crushed_raw_zinc": "Zn",
        "zinc_ore": "Zn", "deepslate_zinc_ore": "Zn",
        "brass_ingot": "Cu-Zn", "brass_nugget": "Cu-Zn", "brass_sheet": "Cu-Zn", "brass_block": "Cu-Zn",
        "copper_sheet": "Cu", "copper_nugget": "Cu", "iron_sheet": "Fe", "golden_sheet": "Au",
        "crushed_raw_iron": "Fe", "crushed_raw_gold": "Au", "crushed_raw_copper": "Cu",
        "crushed_raw_aluminum": "Al", "crushed_raw_lead": "Pb", "crushed_raw_nickel": "Ni",
        "limestone": "CaCO3",
    },
    "tfmg": {
        "aluminum_ingot": "Al", "aluminum_nugget": "Al", "aluminum_sheet": "Al", "aluminum_block": "Al",
        "bauxite_powder": "Al(OH)3", "bauxite": "Al(OH)3",
        "lead_ingot": "Pb", "lead_nugget": "Pb", "lead_sheet": "Pb", "lead_block": "Pb", "raw_lead": "Pb", "galena": "PbS",
        "nickel_ingot": "Ni", "nickel_nugget": "Ni", "nickel_sheet": "Ni", "nickel_block": "Ni", "raw_nickel": "Ni",
        "lithium_ingot": "Li", "lithium_nugget": "Li", "lithium_block": "Li", "raw_lithium": "Li", "crushed_raw_lithium": "Li",
        "constantan_ingot": "Cu-Ni", "constantan_nugget": "Cu-Ni", "constantan_block": "Cu-Ni",
        "cast_iron_ingot": "Fe-C", "cast_iron_nugget": "Fe-C", "cast_iron_sheet": "Fe-C", "cast_iron_block": "Fe-C",
        "steel_ingot": "Fe-C", "steel_nugget": "Fe-C", "steel_block": "Fe-C", "heavy_plate": "Fe-C",
        "n_semiconductor": "Si,P", "p_semiconductor": "Si,B",
        "magnetic_alloy_ingot": "Fe-Ni-Si-C", "magnetic_alloy_sheet": "Fe-Ni-Si-C",
        "cement": "Ca3SiO5,Ca2SiO4,CaSO4", "silicon_ingot": "Si", "sulfur_dust": "S", "sulfur": "S", "sulfuric_acid_bucket": "H2SO4", "nitrate_dust": "KNO3",
        "copper_sulfate": "CuSO4", "coal_coke": "C", "coal_coke_dust": "C", "coal_coke_block": "C", "graphite_electrode": "C",
        "thermite_powder": "Al,Fe2O3", "slag": "Fe2SiO4",
        "plastic_sheet": "C2H4", "plastic_block": "C2H4", "lithium_charge": "Li,C,Cu,Al,LiPF6",
        "hydrogen_bucket": "H2", "neon_bucket": "Ne", "carbon_dioxide_bucket": "CO2", "air_bucket": "N2,O2,Ar",
    },
}

WHERE = {
    "H": "In water, and in every acid",
    "Be": "In beryl, bertrandite and emerald, which is beryl",
    "Hf": "Parted from zircon, which carries a fiftieth as much",
    "B": "In borax, from dry lake beds",
    "C": "In coal, charcoal, coke and diamond",
    "N": "In nitric acid, saltpetre and air",
    "O": "In water, air and most ores",
    "F": "In fluorite, and the acid made from it",
    "Ne": "Spun out of air in a centrifuge",
    "Na": "In salt, halite, seawater, trona and borax",
    "Mg": "In seawater, and the bittern it leaves",
    "Si": "In quartz, sand and flint; won from quartz in an arc furnace",
    "Ge": "In the residue of a zinc leach",
    "In": "In the residue of a zinc leach",
    "Cd": "Cemented out of a zinc leach liquor",
    "Ga": "In the spent liquor of the Bayer process",
    "P": "In bone, monazite and xenotime",
    "Cl": "In salt, seawater and hydrochloric acid",
    "Ar": "In a tank of air",
    "Br": "In bittern, which chlorine frees it from",
    "K": "In sylvite, the potash of the evaporite beds, and in saltpetre",
    "V": "In magnetite, roasted out with soda ash",
    "Ca": "In calcite, limestone, bone and fluorite",
    "Au": "Native gold, in river and beach sand and in quartz veins",
    "Re": "In the flue dust of a molybdenite roaster",
    **{s: "Parted from platinum group concentrate" for s in ("Ru", "Rh", "Ir", "Os")},
    **{s: "Parted from monazite and bastnäsite in the mixer-settlers" for s in ("La", "Ce", "Pr", "Nd", "Sm", "Eu")},
    **{s: "Parted from xenotime, euxenite and ionic clay in the mixer-settlers" for s in ("Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu")},
    "Th": "In monazite and euxenite, and the residue they leave",
    "U": "In uraninite, pitchblende, in calcite veins and sandstone; a little in euxenite and monazite",
}
SYNTHETIC = {"Tc", "Pm"} | {symbol for symbol, z in SYMBOLS.items() if z >= 93}


RARE_EARTH_SYMBOLS = {"Sc", "Y", "La", "Ce", "Pr", "Nd", "Pm", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu"}


def elements(formula):
    found = set(re.findall(r"[A-Z][a-z]?", formula))
    leftover = re.sub(r"[A-Z][a-z]?|[0-9()·,+\- ]", "", formula)
    if not formula or leftover or not found <= set(SYMBOLS):
        return None
    return found


def separated(formula):
    mixed = {s for group in re.findall(r"\(([^()]*)\)", formula) if "," in group for s in re.findall(r"[A-Z][a-z]?", group)}
    found = elements(formula)
    return None if found is None else found - (mixed & RARE_EARTH_SYMBOLS)


def material_formulas():
    formulas = {}
    call = re.compile(r'\b(?:mineral|reg|element|defineMineral|define)\(\s*(?:GROUP\s*,\s*)?"([a-z_]+)"((?:\s*,\s*(?:"[^"]*"|null|[A-Za-z_.]+))*)')
    for java in sorted(CONTENT.glob("*/*Materials.java")):
        for material, args in call.findall(java.read_text(encoding="utf-8")):
            formulas[material] = next((s for s in re.findall(r'"([^"]*)"', args) if elements(s)), "")
    return {**formulas, **MATERIAL_FORMULAS}


def our_items():
    names = [name for _, _, name in material_items()]
    names += [f"raw_{mineral}" for mineral in ORES if mineral not in VANILLA_RAW] + [f"{mineral}_ore" for mineral in ORES]
    names += list(USES_ITEMS) + list(PGM_ITEMS) + list(MAGNETS) + list(PLANT_ITEMS) + list(USES_BLOCKS) + list(PLASTIC_ITEMS) + list(PLASTIC_BLOCKS) + list(FERTILISERS) + [f"{acid}_bucket" for acid in DISSOLVES] + ["seawater_bucket"]
    names += ["iron_bloom", "roasted_galena", "calcined_spodumene", "photovoltaic_panel"] + list(THERMOMETERS)
    names += OXIDATION_BLOCKS + ["canister", "argon_canister", "rusty_iron_ingot", "rusty_steel_ingot"] + list(TITANIUM_PIPEWORK)
    return names


def contents(name, formulas):
    if name in ITEM_FORMULAS:
        return separated(ITEM_FORMULAS[name])
    material, form = name, None
    if name.startswith("raw_"):
        material = name[4:]
    elif name not in formulas:
        material, _, form = name.rpartition("_")
    found = elements(formulas.get(material, "")) and separated(formulas[material])
    if found is None:
        raise SystemExit(f"no formula for {name}: give its material one, or list it in ITEM_FORMULAS")
    return found | (elements(FORM_ADDS[form]) if form in FORM_ADDS else set())


def element_tags():
    formulas = material_formulas()
    holders = {symbol: [] for symbol in SYMBOLS}
    for name in dict.fromkeys(our_items()):
        for symbol in contents(name, formulas):
            holders[symbol].append(f"fundamentals:{name}")
    for namespace, entries in OTHER_FORMULAS.items():
        for name, formula in entries.items():
            for symbol in separated(formula):
                holders[symbol].append(f"{namespace}:{name}")
    return holders


def where(symbol, holders, lang):
    if symbol in WHERE:
        return WHERE[symbol]
    minerals = [m for m in ORES if raw_item(m) in holders]
    if minerals:
        names = [DISPLAY.get(m, m.replace("_", " ").title()).lower() for m in minerals[:3]]
        return "In " + (names[0] if len(names) == 1 else ", ".join(names[:-1]) + " and " + names[-1])
    ours = [h.split(":")[1] for h in holders if h.startswith("fundamentals:")]
    if ours:
        return "In " + lang.get(f"item.fundamentals.{ours[0]}", ours[0]).lower()
    raise SystemExit(f"say where {symbol} comes from in WHERE")


def have(*items):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items)}]}}


def holds(symbol):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"#fundamentals:elements/{symbol.lower()}"}]}}


def tile(z):
    return {"id": "fundamentals:element", "components": {"minecraft:custom_model_data": z}}


ADVANCEMENTS = {
    "triboelectric": ("root", "field_mill", "goal", "Charged Sand",
                      "Read a dust storm on a field mill with no thunder overhead: the sand itself carries the charge",
                      {"reading": {"trigger": "minecraft:impossible"}}, False),
    "root": (None, "raw_hematite", "task", "Fundamentals", "Dig a mineral out of the ground",
             {"raw": have(*RAW)}, False),
    "bloom": ("root", "iron_bloom", "task", "Three Thousand Years", "Fire a bloomery and rake out a bloom of iron",
              {"bloom": have("fundamentals:iron_bloom")}, False),
    "mortar": ("root", "mortar_and_pestle", "task", "Ground by Hand", "Grind something in a mortar and pestle",
               {recipe: {"trigger": "minecraft:recipe_crafted", "conditions": {"recipe_id": recipe}} for recipe in GRINDING}, True),
    "collection": ("root", "raw_malachite", "challenge", "Rock Collection",
                   f"Hold a raw chunk of every one of the {len(RAW)} minerals",
                   {item: have(item) for item in RAW}, False),
    "concentrate": ("root", "heavy_rare_earth_concentrate", "task", "Heavy Sand",
                    "Wash a rare earth mineral down to a mixed concentrate",
                    {"concentrate": have("fundamentals:light_rare_earth_concentrate", "fundamentals:heavy_rare_earth_concentrate")}, False),
    "rare_earths": ("concentrate", "neodymium_oxide", "challenge", "Sixteen of Seventeen",
                    "Hold the oxide of every rare earth, the form they trade in. Promethium doesn't count: there isn't any",
                    {name: have(f"fundamentals:{name}_oxide") for name in RARE_EARTHS}, False),
    "magnet": ("concentrate", "neodymium_iron_boron_ingot", "goal", "Permanent",
               "Alloy a rare earth magnet: neodymium-iron-boron or samarium-cobalt",
               {"magnet": have("fundamentals:neodymium_iron_boron_ingot", "fundamentals:dysprosium_neodymium_iron_boron_ingot",
                               "fundamentals:samarium_cobalt_ingot")}, False),
}


def periodic_table(lang):
    shutil.rmtree(ELEMENT_TAGS, ignore_errors=True)
    shutil.rmtree(ASSETS / "models/item/element", ignore_errors=True)
    holders = element_tags()
    found = [symbol for symbol in SYMBOLS if holders[symbol]]
    lang["item.fundamentals.element"] = "Periodic Table"
    lang["advancement.fundamentals.elements.root.title"] = "Periodic Table"
    lang["advancement.fundamentals.elements.root.description"] = "Hold anything made of an element. Each one you find lights up"
    write(OUT / "elements/root.json", {
        "display": {"icon": {"id": "fundamentals:element"}, "title": {"translate": "advancement.fundamentals.elements.root.title"},
                    "description": {"translate": "advancement.fundamentals.elements.root.description"}, "frame": "task",
                    "background": "fundamentals:textures/gui/advancements/backgrounds/periodic_table.png",
                    "show_toast": False, "announce_to_chat": False},
        "criteria": {symbol.lower(): holds(symbol) for symbol in found},
        "requirements": [[symbol.lower() for symbol in found]],
    })
    overrides = []
    for z, (symbol, name, family) in ELEMENTS.items():
        key, id = f"advancement.fundamentals.elements.{symbol.lower()}", symbol.lower()
        if holders[symbol]:
            tag(ELEMENT_TAGS / f"{id}.json", holders[symbol])
            source = where(symbol, holders[symbol], lang)
        else:
            source = "Made only in reactors and accelerators" if symbol in SYNTHETIC else "Not found in this world"
        lang[f"{key}.title"], lang[f"{key}.description"] = name, f"{z} · {source}"
        rare_earth = family == "lanthanide" or symbol in ("Sc", "Y")
        write(OUT / f"elements/{id}.json", {
            "parent": "fundamentals:elements/root",
            "display": {"icon": tile(z), "title": {"translate": f"{key}.title"}, "description": {"translate": f"{key}.description"},
                        "frame": "goal" if rare_earth else "task", "show_toast": bool(holders[symbol]), "announce_to_chat": False},
            "criteria": {id: holds(symbol) if holders[symbol] else {"trigger": "minecraft:impossible"}},
        })
        write(ASSETS / f"models/item/element/{id}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/element/{id}"}})
        overrides.append({"predicate": {"custom_model_data": z}, "model": f"fundamentals:item/element/{id}"})
    write(ASSETS / "models/item/element.json",
          {"parent": "minecraft:item/generated", "textures": {"layer0": "fundamentals:item/element"}, "overrides": overrides})
    return found


def main():
    oxides = {f"{name}_oxide" for name in RARE_EARTHS}
    assert oxides <= {name for _, _, name in material_items()}, f"rare earth oxides missing: {sorted(oxides - {n for _, _, n in material_items()})}"
    shutil.rmtree(OUT, ignore_errors=True)
    lang = read_lang()
    for name, (parent, icon, frame, title, description, criteria, any_one) in ADVANCEMENTS.items():
        key = f"advancement.fundamentals.{name}"
        lang[f"{key}.title"], lang[f"{key}.description"] = title, description
        advancement = {
            "display": {"icon": {"id": f"fundamentals:{icon}"}, "title": {"translate": f"{key}.title"},
                        "description": {"translate": f"{key}.description"}, "frame": frame},
            "criteria": criteria,
        }
        if parent:
            advancement["parent"] = f"fundamentals:{parent}"
        else:
            advancement["display"].update(background="minecraft:textures/gui/advancements/backgrounds/stone.png",
                                          show_toast=False, announce_to_chat=False)
        if any_one:
            advancement["requirements"] = [list(criteria)]
        write(OUT / f"{name}.json", advancement)
    found = periodic_table(lang)
    write_lang(lang)
    print(f"wrote {len(ADVANCEMENTS)} advancements and a periodic table of {len(ELEMENTS)}, {len(found)} of them to be found: {' '.join(found)}")


if __name__ == "__main__":
    main()
