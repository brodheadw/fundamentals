#!/usr/bin/env python3
import shutil

from common import ASSETS, DATA, RESOURCES, drop_self, read_lang, write, write_lang
from build_separation_data import FLUIDS, LIQUORS

SOURCES = {
    "create:blaze_burner": (1000, 4, 150),
    "fundamentals:bloomery": (1200, 3, 100),
    "tfmg:molten_steel": (1550, 4, 300), "tfmg:molten_slag": (1450, 4, 300),
    "tfmg:blue_fire": (800, 3, 400), "tfmg:green_fire": (800, 3, 400), "tfmg:lithium_fire": (800, 3, 400), "tfmg:lithium_torch": (40, 1),
}

REFERENCES = {
    "CRC": "CRC Handbook of Chemistry and Physics, 97th ed. (2016): constants, and concentrative properties of aqueous solutions",
    "Perry": "Perry's Chemical Engineers' Handbook, 9th ed. (2019), section 2",
    "NIST": "NIST Chemistry WebBook, SRD 69: thermophysical properties of fluids",
    "SDS": "Supplier safety data sheets (Sigma-Aldrich, Fisher, OxyChem, Daihachi, ExxonMobil): grades, flash points, autoignition",
    "ASTM": "ASTM D1655, D975, D396 and D4814: jet fuel, diesel, fuel oil and gasoline",
    "USGS": "USGS Volcano Hazards Program: basaltic lava",
    "HI": "ANSI/HI 9.6.7 (Hydraulic Institute, 2015): viscosity and pump performance",
    "Smithells": "Smithells Metals Reference Book, 8th ed. (Gale and Totemeier, 2004): the physical properties of liquid metals",
}
LIQUID = "aq"
RARE_EARTH_LIQUOR = (1300, 2.4, -15, 104, None, None, None, {LIQUID}, "CRC", "1.5 M rare earth chloride at pH 1, estimated from the chlorides' concentrative tables")
CRUDE_LIQUOR = (1350, 3.0, -15, 104, None, None, None, {LIQUID}, "CRC", "the leach liquor with its iron, aluminium, thorium and fines")
PGM_LIQUOR = (1150, 1.5, -55, 108, None, None, None, {LIQUID}, "Perry", "platinum metal chlorides in 6 M (20%) hydrochloric acid")
KEROSENE = (800, 1.6, -40, 150, 38, 210)
EXTRACTANT = (*KEROSENE[2:], None, set(), "SDS", "30% extractant in kerosene, flash point the diluent's")
OURS = {
    **{id: RARE_EARTH_LIQUOR for id in LIQUORS},
    "nickel_copper_sulfate": (1250, 1.9, -4, 102, None, None, None, {LIQUID}, "CRC", "sulfate leach of about 80 g/L nickel with copper"),
    "nickel_sulfate_liquor": (1220, 1.8, -4, 102, None, None, None, {LIQUID}, "CRC", "nickel sulfate, about 80 g/L nickel"),
    "cobalt_chloride_liquor": (1200, 1.8, -12, 104, None, None, None, {LIQUID}, "CRC", "1.5 M cobalt chloride"),
    "platinum_palladium_liquor": PGM_LIQUOR, "palladium_liquor": PGM_LIQUOR, "iridium_rhodium_liquor": PGM_LIQUOR, "rhodium_liquor": PGM_LIQUOR,
    "palladium_tetrammine_liquor": (1040, 1.1, -6, 100, None, None, None, {LIQUID}, "CRC", "palladium tetrammine chloride in dilute ammonia"),
    "beryllium_sulfate_liquor": (1280, 2.6, -8, 103, None, None, None, {LIQUID, "toxic"}, "SDS", "beryllium sulfate in sulfuric acid; its mist is fatal to breathe"),
    "lithium_sulfate_liquor": (1180, 1.6, -8, 102, None, None, None, {LIQUID}, "CRC", "lithium sulfate leach, about 25 g/L lithium"),
    "lepidolite_leach_liquor": (1260, 1.9, -8, 103, None, None, None, {LIQUID}, "CRC", "sulfuric leach of lepidolite: lithium, potassium and aluminium sulfates, a little fluoride"),
    "uranyl_sulfate_liquor": (1060, 1.2, -4, 101, None, None, None, {LIQUID}, "Perry", "acid leach liquor, about 1 g/L uranium as uranyl sulfate in dilute sulfuric acid"),
    "p204": (850, 3.5, *EXTRACTANT[:-1], "30% D2EHPA (P204) in kerosene, flash point the diluent's"),
    "p507": (845, 3.2, *EXTRACTANT),
    "naphthenic_acid": (850, 4.0, *EXTRACTANT[:-1], "20% naphthenic acid and 15% isooctanol in kerosene"),
    "fouled_p204": (860, 7.0, *EXTRACTANT[:-1], "P204 thickened by crud at the interface"),
    "fouled_p507": (855, 6.5, *EXTRACTANT[:-1], "P507 thickened by crud at the interface"),
    "fouled_naphthenic_acid": (860, 8.0, *EXTRACTANT[:-1], "naphthenic acid thickened by crud at the interface"),
    "hydrochloric_acid": (1179, 1.9, -30, 61, None, None, None, {LIQUID}, "Perry", "36%, concentrated and fuming: past 61 °C its hydrogen chloride boils out"),
    "nitric_acid": (1410, 2.0, -41, 121, None, None, None, {LIQUID}, "CRC", "68%, the azeotrope"),
    "phosphoric_acid": (1579, 14, -17, 135, None, None, None, {LIQUID}, "Perry", "75% (54% P2O5), wet-process merchant grade; 85% freezes at 21 °C"),
    "hydrofluoric_acid": (1150, 1.0, -35, 108, None, None, None, {LIQUID, "toxic"}, "SDS", "48%"),
    "aqua_regia": (1210, 1.8, -42, 108, None, None, None, {LIQUID}, "SDS", "three of 36% hydrochloric to one of 68% nitric"),
    "bromine": (3103, 0.94, -7.2, 58.8, None, None, None, {"toxic"}, "CRC", "the element, a liquid"),
    "argon": (1.66, 0.0223, -189.3, -185.8, None, None, None, set(), "NIST", "gas"),
    "oxygen": (1.33, 0.0204, -218.8, -183.0, None, None, None, set(), "NIST", "gas"),
    "phosgene": (4.04, 0.0118, -118, 8.3, None, None, None, {"toxic"}, "NIST", "gas, four times as heavy as air; it smells of new-mown hay, and killed more men in the First World War than any other gas"),
    "chlorine": (2.99, 0.0134, -101.5, -34.0, None, None, None, {"toxic"}, "NIST", "gas, two and a half times as heavy as air"),
    "steam": (0.59, 0.0123, 0, 100, None, None, None, set(), "NIST",
              "dry steam at 100 °C and 1 atm; a pressurised-water reactor's main steam is saturated at 64 bar and 280 °C, 33 kg/m³"),
    "water_gas": (0.66, 0.0145, -205, -191.5, -191.5, 500, None, {"toxic"}, "NIST", "carbon monoxide and hydrogen, half and half; flammable gas"),
    "ammonia": (0.72, 0.0099, -77.7, -33.3, None, None, None, {"toxic"}, "NIST", "gas"),
    "osmium_tetroxide": (5100, None, 40.6, 129.7, None, None, None, {"toxic"}, "CRC", "a solid at room temperature that sublimes; the vapour blinds"),
    "ruthenium_tetroxide": (3290, None, 25.4, 40, None, None, None, {"toxic"}, "CRC", "melts at 25 °C, boils at 40, explodes past 108"),
    "nickel_carbonyl": (1319, None, -19.3, 43, -20, 60, None, {"toxic"}, "CRC", "a liquid boiling at 43 °C; NIOSH: flash point -20 °C, explodes at 60"),
    "fluorine": (1.58, 0.0233, -219.6, -188.1, None, None, None, {"toxic"}, "NIST", "gas, the most reactive element: it sets wood, rubber and most metals burning"),
    "uranium_hexafluoride": (5090, None, None, 56.5, None, None, None, {"toxic"}, "CRC", "a white solid at room temperature that sublimes at 56.5 °C; moist air turns it to hydrogen fluoride and uranyl fluoride"),
    "enriched_uranium_hexafluoride": (5090, None, None, 56.5, None, None, None, {"toxic"}, "CRC", "a white solid at room temperature that sublimes at 56.5 °C; moist air turns it to hydrogen fluoride and uranyl fluoride"),
    "depleted_uranium_hexafluoride": (5090, None, None, 56.5, None, None, None, {"toxic"}, "CRC", "a white solid at room temperature that sublimes at 56.5 °C; moist air turns it to hydrogen fluoride and uranyl fluoride"),
    "spent_liquor": (1060, 1.1, -5, 101, None, None, None, {LIQUID}, "CRC", "raffinate: dilute hydrochloric acid with ammonium and calcium chlorides"),
    "calcium_chloride_liquor": (1180, 2.0, -19, 105, None, None, None, {LIQUID}, "CRC", "20% calcium chloride"),
    "bittern": (1260, 3.0, -30, 110, None, None, None, {LIQUID}, "Perry", "bittern at 30 °Bé, mostly magnesium chloride"),
    "salt_brine": (1197, 1.9, -21.1, 108.8, None, None, None, {LIQUID}, "CRC", "saturated sodium chloride, 26%; the eutectic is -21.1 °C"),
    "seawater": (1025, 1.08, -1.9, 100.6, None, None, None, {LIQUID}, "CRC", "35 g/kg salinity"),
    "crude_rare_earth_liquor": CRUDE_LIQUOR, "crude_heavy_rare_earth_liquor": CRUDE_LIQUOR,
    "ethylhexanol": (833, 9.8, -76, 184.6, 73, 290, None, set(), "SDS", "neat 2-ethylhexanol"),
    "phosphorus_trichloride": (1574, 0.65, -93.6, 76.1, None, None, None, {"toxic"}, "CRC", "neat; fatal to breathe, fumes in moist air"),
    "d2ehpa": (975, 35, -60, None, 206, None, None, set(), "SDS", "neat D2EHPA; decomposes before it boils, the freezing point its pour point"),
    "ehehpa": (950, 36, -60, None, 190, None, None, set(), "SDS", "neat EHEHPA (PC-88A); decomposes before it boils"),
    "titanium_tetrachloride": (1726, 0.83, -24.1, 136.4, None, None, None, set(), "CRC", "neat; fumes to hydrogen chloride in moist air"),
    "lithium_ion_electrolyte": (1290, 3.0, -20, 90, 17, 458, None, {"toxic"}, "SDS",
                                "1 M lithium hexafluorophosphate in ethylene and dimethyl carbonate, LP30; flash point and boiling point the dimethyl carbonate's; water turns it to hydrogen fluoride"),
    "vanadium_electrolyte": (1350, 5.0, -10, 105, None, None, None, {LIQUID}, "Skyllas-Kazacos",
                             "1.6 M vanadium as V(III) and V(IV) sulfate in 2 M sulfuric acid, the V3.5+ a flow battery is filled with; V(II) salts drop out below 10 °C and V(V) above 40"),
    "supercapacitor_electrolyte": (880, 0.6, -45, 82, 2, 524, None, {"toxic"}, "SDS",
                                   "1 M tetraethylammonium tetrafluoroborate in acetonitrile; flash point, boiling point and autoignition the acetonitrile's"),
    "phosphorus_pentafluoride": (5.24, None, -93.8, -84.6, None, None, None, {"toxic"}, "CRC", "gas; fumes to hydrogen fluoride in moist air"),
    "vinyl_chloride": (2.6, 0.0108, -153.8, -13.4, -78, 472, None, set(), "NIST", "gas, liquefied under pressure; flammable"),
    "sulfur_dioxide": (2.63, 0.0126, -72.7, -10.0, None, None, None, {"toxic"}, "NIST", "gas, more than twice as heavy as air; liquefies under 3 bar"),
    "sulfur_trioxide": (1920, None, 16.9, 44.8, None, None, None, {"toxic"}, "CRC", "the liquid; fumes to sulfuric acid mist in moist air"),
    "oleum": (1925, None, 2, 138, None, None, None, {"toxic"}, "SDS", "20% free SO3 (104.5% H2SO4); reacts violently with water"),
    "hydrogen_sulfide": (1.36, 0.0124, -85.5, -60.3, -82, 232, None, {"toxic"}, "NIST",
                         "gas, heavier than air; rotten eggs at parts per billion, deadens the nose above 100 ppm and kills in a few breaths above 500"),
    "spent_acid": (1800, 25, -20, 290, None, None, None, {"toxic"}, "SDS", "alkylation spent acid: about 90% sulfuric acid, black with acid-soluble oils"),
    "high_level_waste": (1300, 2.5, -15, 104, None, None, None, {LIQUID, "toxic"}, "IAEA", "PUREX raffinate: fission products and minor actinides in nitric acid, warm with its own decay"),
    "sodium_vanadate_liquor": (1080, 1.2, -4, 101, None, None, None, {LIQUID}, "Perry", "salt-roast water leach, about 20 g/L V2O5 as sodium metavanadate"),
    "caustic_soda": (1274, 4.4, -17, 112, None, None, None, {LIQUID}, "SDS", "25% sodium hydroxide; 50% freezes at 12 °C"),
    "sodium_tungstate_liquor": (1200, 2.0, -10, 104, None, None, None, {LIQUID}, "Perry", "sodium tungstate digest, about 150 g/L WO3 in caustic"),
    "spent_bayer_liquor": (1250, 6.0, -15, 108, None, None, None, {LIQUID}, "Perry",
                           "Bayer spent liquor off the precipitators, about 140 g/L Na2O with the alumina it kept, organics and some 0.2 g/L gallium"),
    "sodium_gallate_liquor": (1220, 3.0, -15, 107, None, None, None, {LIQUID}, "Perry", "sodium gallate in caustic, a few grams a litre of gallium, the bath gallium is won from"),
    "zinc_leach_liquor": (1400, 2.2, -6, 104, None, None, None, {LIQUID}, "Perry", "neutral leach, about 150 g/L zinc as sulfate, with the copper, cadmium and cobalt it took"),
    "zinc_sulfate_liquor": (1390, 2.1, -6, 104, None, None, None, {LIQUID}, "Perry", "purified cell feed, about 150 g/L zinc as sulfate"),
    "indium_sulfate_liquor": (1300, 2.0, -8, 103, None, None, None, {LIQUID}, "Perry", "hot acid leach of zinc residue: iron and zinc sulfates with a few hundred mg/L indium"),
    "indium_chloride_liquor": (1110, 1.4, -30, 104, None, None, None, {LIQUID}, "CRC", "the strip: indium chloride in about 6 M hydrochloric acid"),
    "crude_trichlorosilane": (1360, 0.36, -110, 32, -27, 185, None, {"toxic"}, "SDS",
                              "about 85% trichlorosilane and 15% silicon tetrachloride, boiling from 32 °C; fumes hydrogen chloride in moist air"),
    "trichlorosilane": (1342, 0.33, -126.6, 31.8, -27, 185, None, {"toxic"}, "SDS", "neat; flammable, and fumes hydrogen chloride in moist air"),
    "silicon_tetrachloride": (1483, 0.5, -68.7, 57.6, None, None, None, {"toxic"}, "CRC", "neat; fumes hydrogen chloride in moist air"),
    "germanium_tetrachloride": (1879, None, -49.5, 83.1, None, None, None, {"toxic"}, "CRC", "neat; fumes hydrogen chloride in moist air"),
    "sodium_aluminate_liquor": (1320, 12, -15, 112, None, None, 145, {LIQUID}, "Perry",
                                "Bayer pregnant liquor, about 150 g/L Na2O, leaving the digester at 145 °C under pressure"),
    "molten_pig_iron": (6900, 6, 1147, 2860, None, None, 1450, set(), "Smithells",
                        "pig iron of about 4% carbon tapped at 1,450 °C; it freezes at the iron-carbon eutectic, 1,147 °C"),
    "molten_zinc": (6570, 3.9, 419.5, 907, None, None, 500, set(), "Smithells",
                    "zinc condensed out of the retort's vapour at 500 °C; it boils at 907 °C, below the heat that reduces its oxide"),
    "methanol": (792, 0.59, -97.6, 64.7, 11, 464, None, {"toxic"}, "CRC", "neat; flammable, and burns with a flame hard to see by day"),
    "formaldehyde": (1090, 2.0, -15, 96, 64, 424, None, {"toxic"}, "SDS", "formalin, 37% formaldehyde in water with a little methanol to keep it from polymerising"),
    "molten_bismuth": (10050, 1.8, 271.4, 1564, None, None, 300, set(), "Smithells",
                       "bismuth melted at 300 °C; it freezes at 271 °C and grows by a thirtieth as it does, as water does"),
}
GAS = "gas at 20 °C and 1 atm"
FOREIGN = {
    "minecraft:water": ("Water", 998.2, 1.002, 0, 100, None, None, None, {LIQUID}, "CRC", "fresh water"),
    "minecraft:lava": ("Lava", 2700, 100000, 1000, None, None, None, 1150, set(), "USGS", "basalt melt, about 100 Pa·s; it sets near 1,000 °C"),
    "tfmg:crude_oil": ("Crude Oil", 870, 10, -20, 35, -20, None, None, set(), "SDS", "medium crude; the freezing point its pour point, the boiling point where it starts"),
    "tfmg:heavy_oil": ("Heavy Oil", 990, 3000, 15, 350, 66, 407, None, set(), "ASTM", "residual fuel oil, No. 6; the freezing point its pour point"),
    "tfmg:lubrication_oil": ("Lubrication Oil", 870, 150, -15, None, 220, 370, None, set(), "SDS", "ISO VG 68 mineral oil"),
    "tfmg:creosote": ("Creosote", 1080, 10, None, 200, 74, 335, None, set(), "SDS", "coal-tar creosote"),
    "tfmg:naphtha": ("Naphtha", 720, 0.6, None, 30, -22, 290, None, set(), "SDS", "light naphtha"),
    "tfmg:gasoline": ("Gasoline", 740, 0.6, None, 35, -43, 280, None, set(), "ASTM", "the boiling point where it starts"),
    "tfmg:kerosene": ("Kerosene", *KEROSENE, None, set(), "ASTM", "Jet A; the boiling point where it starts"),
    "tfmg:diesel": ("Diesel", 840, 4.0, -15, 180, 52, 210, None, set(), "ASTM", "No. 2 diesel; the freezing point its cloud point"),
    "tfmg:napalm": ("Napalm", 800, 20000, None, 35, -43, 280, None, set(), "SDS", "gasoline thickened with polystyrene, napalm-B"),
    "tfmg:cooling_fluid": ("Cooling Fluid", 1070, 3.8, -37, 107, None, None, None, {LIQUID}, "CRC", "50% ethylene glycol in water"),
    "tfmg:sulfuric_acid": ("Sulfuric Acid", 1830, 23, -32, 280, None, None, None, {LIQUID, "corrosive"}, "CRC", "93% (66 °Bé); 98% freezes at 3 °C"),
    "tfmg:liquid_concrete": ("Liquid Concrete", 2400, 50000, -2, 100, None, None, None, {LIQUID}, "Perry", "fresh concrete, its pore water freezing first"),
    "tfmg:liquid_asphalt": ("Liquid Asphalt", 1020, 300, 50, None, 230, 485, 160, set(), "SDS", "bitumen laid at 160 °C; sets at its softening point"),
    "tfmg:molten_plastic": ("Molten Plastic", 760, 1000000, 130, None, 340, 350, 230, set(), "Perry", "polyethylene melt at 230 °C, about 1,000 Pa·s"),
    "tfmg:molten_steel": ("Molten Steel", 7000, 6, 1500, 2860, None, None, 1600, set(), "CRC", "tapped at 1,600 °C"),
    "tfmg:molten_slag": ("Molten Slag", 2800, 500, 1350, None, None, None, 1500, set(), "Perry", "blast furnace slag at 1,500 °C"),
    "tfmg:liquid_silicon": ("Liquid Silicon", 2570, 0.88, 1414, 3265, None, None, 1450, set(), "CRC", "just past its melting point"),
    "tfmg:air": ("Air", 1.204, 0.0181, None, -194.3, None, None, None, set(), "NIST", GAS),
    "tfmg:hot_air": ("Hot Air", 0.277, 0.049, None, -194.3, None, None, 1000, set(), "NIST", "hot blast at 1,000 °C"),
    "tfmg:carbon_dioxide": ("Carbon Dioxide", 1.84, 0.0147, None, -78.5, None, None, None, set(), "NIST", "gas; sublimes at -78.5 °C"),
    "tfmg:neon": ("Neon", 0.84, 0.0313, -248.6, -246.1, None, None, None, set(), "NIST", GAS),
    "tfmg:hydrogen": ("Hydrogen", 0.0838, 0.0088, -259.2, -252.9, -252.9, 500, None, set(), "NIST", "flammable gas"),
    "tfmg:furnace_gas": ("Furnace Gas", 1.25, 0.017, None, -191, -191, 630, None, {"toxic"}, "NIST", "blast furnace gas, a fifth carbon monoxide; flammable"),
    "tfmg:ethylene": ("Ethylene", 1.17, 0.0101, -169.2, -103.7, -136, 450, None, set(), "NIST", "flammable gas"),
    "tfmg:propylene": ("Propylene", 1.75, 0.0083, -185.2, -47.6, -108, 455, None, set(), "NIST", "flammable gas"),
    "tfmg:propane": ("Propane", 1.83, 0.0080, -187.7, -42.1, -104, 470, None, set(), "NIST", "flammable gas"),
    "tfmg:butane": ("Butane", 2.48, 0.0074, -138.3, -0.5, -60, 405, None, set(), "NIST", "flammable gas"),
    "tfmg:lpg": ("LPG", 2.0, 0.0078, -188, -42, -104, 450, None, set(), "NIST", "propane and butane"),
}
CORRODES = ("ACID", "LIQUOR", "CRUDE", "WASTE", "SALINE", "WATER", "CAUSTIC")
FUMES = ("hydrochloric_acid", "hydrofluoric_acid", "nitric_acid", "aqua_regia", "bromine")


def liquids():
    missing = set(FLUIDS) ^ set(OURS)
    if missing:
        raise SystemExit(f"reagents without liquid properties, or properties without a reagent: {sorted(missing)}")
    rows = {}
    for id, (density, viscosity, freezes, boils, flash, auto, celsius, flags, source, basis) in OURS.items():
        kind = FLUIDS[id][2]
        hazards = set(flags) | ({"corrosive"} if kind in CORRODES or id == "chlorine" else set()) | ({"fuming"} if id in FUMES else set())
        rows[f"fundamentals:{id}"] = (FLUIDS[id][0], density, viscosity, freezes, boils, flash, auto, celsius, hazards, source, basis)
    for id, row in FOREIGN.items():
        rows[id] = row
    return rows


def liquid_value(density, viscosity, freezes, boils, flash, auto, celsius, flags):
    value = {"density": density, **({"viscosity": viscosity} if viscosity is not None else {})}
    for key, v in (("freezes", freezes), ("boils", boils), ("flash_point", flash), ("autoignition", auto), ("celsius", celsius)):
        if v is not None:
            value[key] = v
    for flag, key in ((LIQUID, "aqueous"), ("toxic", "toxic"), ("corrosive", "corrosive"), ("fuming", "fuming")):
        if flag in flags:
            value[key] = True
    return value


def liquid_lang(lang):
    g = "goggles.fundamentals.liquid"
    lang[f"{g}.body"] = "%s kg/m³, %s mPa·s"
    lang[f"{g}.dense"] = "%s kg/m³"
    lang[f"{g}.range"] = "Freezes %s °C, boils %s °C"
    lang[f"{g}.freezes"] = "Freezes %s °C"
    lang[f"{g}.boils"] = "Boils %s °C"
    lang[f"{g}.flammable"] = "flammable from %s °C"
    lang[f"{g}.toxic"] = "toxic"
    lang[f"{g}.fuming"] = "fuming"
    lang[f"{g}.corrosive"] = "corrosive"
    lang[f"{g}.frozen"] = "Frozen at %s °C: warm it past %s °C and it flows"
    lang[f"{g}.boiling"] = "Past its boiling point at %s °C: an open basin boils it off"
    lang[f"{g}.hot"] = "Running at %s °C"
    lang[f"{g}.viscous"] = "Viscous: a pump moves it at %s%%"


THERMOMETER_RECIPES = DATA / "recipe/thermometers"
THERMOMETERS = {
    "mercury_thermometer": ("Mercury Thermometer", {"item": "minecraft:glass_pane"}, {"item": "fundamentals:mercury"}),
    "spirit_thermometer": ("Spirit Thermometer", {"item": "minecraft:glass_pane"}, {"tag": "c:buckets/kerosene"}, {"tag": "c:dyes/red"}),
    "bimetallic_thermometer": ("Bimetallic Thermometer", {"tag": "c:plates/brass"}, {"tag": "c:plates/iron"}),
    "type_k_thermocouple": ("Type K Thermocouple", {"tag": "c:ingots/chromel"}, {"tag": "c:ingots/alumel"}),
    "type_s_thermocouple": ("Type S Thermocouple", {"tag": "c:nuggets/rhodium"}, {"tag": "c:nuggets/platinum"}),
}
BAROMETER_RECIPES = DATA / "recipe/barometers"
# A wheel barometer is mercury in a glass whose float turns a dial on a cord; a barograph is an aneroid capsule inking a clockwork drum.
BAROMETERS = {
    "mercury_barometer": ("Mercury Barometer", {"item": "minecraft:glass_pane"}, {"item": "fundamentals:mercury"}, {"item": "minecraft:string"}),
    "barograph": ("Barograph", {"item": "minecraft:paper"}, {"tag": "c:plates/brass"}, {"item": "minecraft:clock"}),
}
BODY = ([2, 2, 12], [14, 14, 16])
BEZEL = [([2, 13, 11], [14, 14, 12]), ([2, 2, 11], [14, 3, 12]), ([13, 3, 11], [14, 13, 12]), ([2, 3, 11], [3, 13, 12])]
NEEDLE = [([7.625, 6.75, 11.4], [8.375, 12.5, 11.8], [0, 0, 2, 8]), ([7.25, 7.25, 11.2], [8.75, 8.75, 11.9], [10, 0, 12, 2])]
FACES = ("north", "south", "east", "west", "up", "down")


def casing_elements():
    body = {"from": BODY[0], "to": BODY[1], "faces": {
        face: {"texture": "#dial", "uv": [2, 2, 14, 14]} if face == "north" else
        {"texture": "#casing", **({"cullface": "south"} if face == "south" else {})} for face in FACES}}
    bezel = [{"from": a, "to": b, "faces": {face: {"texture": "#casing"} for face in FACES if face != "south"}} for a, b in BEZEL]
    return [body] + bezel


def needle_elements(angle=0):
    rotation = {"rotation": {"angle": angle, "axis": "z", "origin": [8, 8, 11.5]}} if angle else {}
    return [{"from": a, "to": b, **rotation, "faces": {face: {"texture": "#needle", "uv": uv} for face in FACES}} for a, b, uv in NEEDLE]


def thermometers(lang):
    shutil.rmtree(THERMOMETER_RECIPES, ignore_errors=True)
    needle = {"needle": "fundamentals:block/thermometer_needle"}
    casing = {"casing": "fundamentals:block/thermometer_casing", "particle": "fundamentals:block/thermometer_casing"}
    write(ASSETS / "models/block/thermometer_needle.json", {"textures": needle, "elements": needle_elements()})
    write(ASSETS / "models/block/thermometer.json", {"parent": "minecraft:block/block", "textures": casing, "elements": casing_elements()})
    write(ASSETS / "models/item/thermometer.json", {"parent": "minecraft:block/block", "textures": {**casing, **needle},
                                                    "elements": casing_elements() + needle_elements(-45)})
    for name, (display, upper, lower, *beside) in THERMOMETERS.items():
        dial = {"dial": f"fundamentals:block/{name}_dial"}
        write(ASSETS / f"models/block/{name}.json", {"parent": "fundamentals:block/thermometer", "textures": dial})
        write(ASSETS / f"models/item/{name}.json", {"parent": "fundamentals:item/thermometer", "textures": dial})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {
            f"facing={facing}": {"model": f"fundamentals:block/{name}", **rotation}
            for facing, rotation in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                                     ("up", {"x": 270}), ("down", {"x": 90}))}})
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [drop_self(name)]})
        write(THERMOMETER_RECIPES / f"{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" U ", "BLB", " A "] if beside else ["U", "L", "A"],
            "key": {"U": upper, "L": lower, **({"B": beside[0]} if beside else {}), "A": {"item": "create:andesite_casing"}},
            "result": {"id": f"fundamentals:{name}", "count": 1}})
        lang[f"block.fundamentals.{name}"] = display
    shutil.rmtree(BAROMETER_RECIPES, ignore_errors=True)
    for name, (display, upper, lower, beside) in BAROMETERS.items():
        dial = {"dial": f"fundamentals:block/{name}_dial"}
        write(ASSETS / f"models/block/{name}.json", {"parent": "fundamentals:block/thermometer", "textures": dial})
        write(ASSETS / f"models/item/{name}.json", {"parent": "fundamentals:item/thermometer", "textures": dial})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {
            f"facing={facing}": {"model": f"fundamentals:block/{name}", **rotation}
            for facing, rotation in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                                     ("up", {"x": 270}), ("down", {"x": 90}))}})
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [drop_self(name)]})
        write(BAROMETER_RECIPES / f"{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" U ", "BLB", " A "],
            "key": {"U": upper, "L": lower, "B": beside, "A": {"item": "create:andesite_casing"}},
            "result": {"id": f"fundamentals:{name}", "count": 1}})
        lang[f"block.fundamentals.{name}"] = display
    # A field mill: an earthed brass vane turning over sense plates chops the field into a current an electron tube amplifies.
    dial = {"dial": "fundamentals:block/field_mill_dial"}
    write(ASSETS / "models/block/field_mill.json", {"parent": "fundamentals:block/thermometer", "textures": dial})
    write(ASSETS / "models/item/field_mill.json", {"parent": "fundamentals:item/thermometer", "textures": dial})
    write(ASSETS / "blockstates/field_mill.json", {"variants": {
        f"facing={facing}": {"model": "fundamentals:block/field_mill", **rotation}
        for facing, rotation in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                                 ("up", {"x": 270}), ("down", {"x": 90}))}})
    write(DATA / "loot_table/blocks/field_mill.json", {"type": "minecraft:block", "pools": [drop_self("field_mill")]})
    write(BAROMETER_RECIPES / "field_mill.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" U ", "BLB", " A "],
        "key": {"U": {"tag": "c:plates/brass"}, "L": {"item": "create:electron_tube"}, "B": {"tag": "c:wires/copper"},
                "A": {"item": "create:andesite_casing"}},
        "result": {"id": "fundamentals:field_mill", "count": 1}})
    lang["block.fundamentals.field_mill"] = "Field Mill"
    key = "goggles.fundamentals.field_mill."
    lang[key + "volts"] = "%s V/m"
    lang[key + "kilovolts"] = "%s kV/m"
    lang[key + "screened"] = "Screened: nothing overhead to read"
    lang[key + "fair"] = "Fair weather"
    lang[key + "charged"] = "Charged air: a storm"
    lang[key + "storm"] = "Charged dust: the sand itself is carrying it"
    key = "goggles.fundamentals.barometer."
    lang[key + "reading"] = "%s hPa (%s mmHg)"
    lang[key + "settling"] = "Still taking its first readings"
    lang[key + "steady"] = "Steady"
    lang[key + "rising"] = "Rising %s hPa an hour: clearing"
    lang[key + "falling"] = "Falling %s hPa an hour"
    lang[key + "storm"] = "Falling %s hPa an hour: rain on its way"
    lang["goggles.fundamentals.thermometer.over"] = "Off the scale, past %s °C"
    lang["goggles.fundamentals.thermometer.under"] = "Off the scale, under %s °C"
    lang["goggles.fundamentals.thermometer.range"] = "Reads %s to %s °C"


def main():
    (DATA / "data_maps/block/heat_source.json").unlink(missing_ok=True)
    write(RESOURCES / "data/fundamentalmagic/data_maps/block/heat_source.json", {"replace": False, "values": {
        block: {"celsius": c, "reach": r, **({"outside": o[0]} if o else {})} for block, (c, r, *o) in SOURCES.items()}})
    lang = read_lang()
    lang["heat.fundamentals.readout"] = "%s °C (%s °F)"
    lang["goggles.fundamentals.heat"] = "Here %s °C"
    thermometers(lang)
    rows = liquids()
    write(DATA / "data_maps/fluid/liquid_properties.json", {"replace": False, "values": {
        id: liquid_value(*row[1:9]) for id, row in rows.items()}})
    liquid_lang(lang)
    write_lang(lang)
    print(f"{len(SOURCES)} heat sources, {len(THERMOMETERS)} thermometers, {len(BAROMETERS)} barometers, {len(rows)} liquids")


if __name__ == "__main__":
    main()
