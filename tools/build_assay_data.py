#!/usr/bin/env python3
"""What the spectrometer finds: each sample's elements in percent by mass, worked out from its formula with standard atomic weights.

A raw mineral is its ideal formula, with the minerals that are solid solutions given at a stated real composition and the trace
metals real ores carry (galena's silver, sphalerite's cadmium, molybdenite's rhenium). An ore block is its mineral in rock, in the
share of its face its grains cover, the rest average continental crust. Metals are pure; alloys are their standard grades.
Writes data_maps/item/assay.json."""
import re

from PIL import Image
from build_advancements import ITEM_FORMULAS, OTHER_FORMULAS, material_formulas
from build_ore_data import ORES
from build_uses_data import TFMG_RAW
from common import DATA, TEXTURES, raw_item, write
from paint_elements import ELEMENTS
from paint_materials import items as material_items

# IUPAC standard atomic weights, abridged
WEIGHT = {
    "H": 1.008, "Li": 6.94, "Be": 9.0122, "B": 10.81, "C": 12.011, "N": 14.007, "O": 15.999, "F": 18.998, "Na": 22.990, "Mg": 24.305,
    "Al": 26.982, "Si": 28.085, "P": 30.974, "S": 32.06, "Cl": 35.45, "Ar": 39.95, "K": 39.098, "Ca": 40.078, "Sc": 44.956, "Ti": 47.867,
    "V": 50.942, "Cr": 51.996, "Mn": 54.938, "Fe": 55.845, "Co": 58.933, "Ni": 58.693, "Cu": 63.546, "Zn": 65.38, "Ga": 69.723,
    "Ge": 72.630, "As": 74.922, "Se": 78.971, "Br": 79.904, "Rb": 85.468, "Sr": 87.62, "Y": 88.906, "Zr": 91.224, "Nb": 92.906, "Mo": 95.95,
    "Ru": 101.07, "Rh": 102.91, "Pd": 106.42, "Ag": 107.87, "Cd": 112.41, "In": 114.82, "Sn": 118.71, "Sb": 121.76, "Te": 127.60,
    "Cs": 132.91, "Ba": 137.33, "La": 138.91, "Ce": 140.12, "Pr": 140.91, "Nd": 144.24, "Sm": 150.36, "Eu": 151.96, "Gd": 157.25,
    "Tb": 158.93, "Dy": 162.50, "Ho": 164.93, "Er": 167.26, "Tm": 168.93, "Yb": 173.05, "Lu": 174.97, "Hf": 178.49, "Ta": 180.95,
    "W": 183.84, "Re": 186.21, "Os": 190.23, "Ir": 192.22, "Pt": 195.08, "Au": 196.97, "Hg": 200.59, "Pb": 207.2, "Bi": 208.98,
    "Th": 232.04, "U": 238.03,
}
SYMBOL = {name.lower(): symbol for symbol, name, _ in ELEMENTS.values()} | {"aluminum": "Al", "aluminium": "Al"}
RARE_EARTHS = ["Sc", "Y", "La", "Ce", "Pr", "Nd", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu"]

# Minerals whose formula has a mixed site or is a rock, at a real composition; and the trace metals real ores carry, in mass %.
MINERALS = {
    "pentlandite": "Fe4.5Ni4.5S8",                                   # Fe:Ni near 1:1, as at Sudbury
    "nickel_laterite": "Fe0.97Ni0.03O(OH)",                          # limonite laterite, about 1.6 % Ni
    "wolframite": "Fe0.5Mn0.5WO4",
    "sphalerite": "Zn0.92Fe0.08S",                                   # a common brown sphalerite
    "bastnasite": "Ce0.50La0.33Nd0.12Pr0.04Sm0.01CO3F",              # Mountain Pass rare earth split
    "monazite": "Ce0.45La0.22Nd0.17Pr0.05Sm0.03Gd0.02Th0.06PO4",     # monazite-(Ce), beach sand
    "xenotime": "Y0.75Dy0.07Er0.06Yb0.06Gd0.04Ho0.02PO4",
    "loparite": "Na0.6Ce0.24La0.12Ca0.04Ti0.8Nb0.18Ta0.02O3",        # Lovozero loparite-(Ce)
    "euxenite": "Y0.6Ca0.1Ce0.1U0.1Th0.1Nb1.2Ti0.6Ta0.2O6",
    "thortveitite": "Sc1.6Y0.4Si2O7",
    "braggite": "Pt0.6Pd0.3Ni0.1S",
    "pyrochlore": "NaCaNb2O6F",
    "columbite": "Fe0.8Mn0.2Nb1.7Ta0.3O6",
    "tourmaline": "NaFe3Al6(BO3)3Si6O18(OH)4",                      # schorl, the black tourmaline
    "topaz": "Al2SiO4F1.5(OH)0.5",
    # a bauxite of gibbsite and boehmite with its iron, clay and titania: about 50 % Al2O3, as Weipa's
    "bauxite": [("Al(OH)3", 60), ("AlO(OH)", 10), ("Fe2O3", 20), ("Al2Si2O5(OH)4", 7), ("TiO2", 3)],
    "ion_adsorption_clay": [("Al2Si2O5(OH)4", 100)],
    "emery": [("Al2O3", 60), ("Fe3O4", 40)],
    "ruby": [("Al2O3", 100)], "sapphire": [("Al2O3", 100)],
    "native_gold": [("Au", 88), ("Ag", 12)],                         # natural gold is about 880 fine
}
TRACES = {
    "galena": {"Ag": 0.1}, "sphalerite": {"Cd": 0.3, "Ge": 0.005, "In": 0.005}, "molybdenite": {"Re": 0.05},
    "magnetite": {"V": 0.3}, "pentlandite": {"Co": 0.5}, "bauxite": {"Ga": 0.005}, "zircon": {"Hf": 1.0},
    "ion_adsorption_clay": {"Y": 0.05, "La": 0.02, "Nd": 0.02, "Ce": 0.01, "Dy": 0.005},
    "ruby": {"Cr": 0.5}, "sapphire": {"Fe": 0.2, "Ti": 0.05}, "native_copper": {"Ag": 0.05}, "chalcopyrite": {"Au": 0.0005},
    "cassiterite": {"Fe": 0.3}, "uraninite": {"Th": 1.0, "Pb": 2.0}, "emerald": {"Cr": 0.2}, "amethyst": {"Fe": 0.01},
}
# Average continental crust (CRC Handbook), the rock an ore's grains are set in.
CRUST = {"O": 46.1, "Si": 28.2, "Al": 8.23, "Fe": 5.63, "Ca": 4.15, "Na": 2.36, "Mg": 2.33, "K": 2.09, "Ti": 0.565, "H": 0.14, "P": 0.105, "Mn": 0.095}

# Standard grades, mass %.
ALLOYS = {
    "steel": {"Fe": 99.05, "Mn": 0.75, "C": 0.2},                   # mild steel
    "cast_iron": {"Fe": 94.0, "C": 3.5, "Si": 2.5},                  # grey cast iron
    "bronze": {"Cu": 88, "Sn": 12}, "brass": {"Cu": 67, "Zn": 33}, "constantan": {"Cu": 55, "Ni": 45}, "solder": {"Sn": 60, "Pb": 40},
    "electrum": {"Au": 77.8, "Ag": 22.2},                            # parts to seven gold nuggets and two silver
    "blister_copper": {"Cu": 99.0, "O": 0.5, "S": 0.5},
    "ferromanganese": {"Mn": 78, "Fe": 15, "C": 7}, "ferronickel": {"Fe": 75, "Ni": 25}, "ferrochrome": {"Cr": 65, "Fe": 28, "C": 7},
    "ferroniobium": {"Nb": 66, "Fe": 34},
    "stainless_steel": {"Fe": 72, "Cr": 18, "Ni": 8, "Mn": 1.5, "Si": 0.5},          # 304
    "manganese_steel": {"Fe": 86.3, "Mn": 12.5, "C": 1.2},                          # Hadfield
    "superalloy": {"Ni": 61.7, "Co": 9, "Cr": 6.5, "W": 6, "Ta": 6.5, "Al": 5.6, "Re": 3, "Ti": 1, "Mo": 0.6, "Hf": 0.1},   # CMSX-4
    "chromel": {"Ni": 90, "Cr": 10}, "alumel": {"Ni": 95, "Mn": 2, "Al": 2, "Si": 1},
    "alnico": {"Fe": 51, "Co": 24, "Ni": 14, "Al": 8, "Cu": 3},                    # Alnico 5
    "aluminium_scandium": {"Al": 98, "Sc": 2}, "beryllium_copper": {"Cu": 97.9, "Be": 1.9, "Co": 0.2},             # C17200
    "zircaloy": {"Zr": 98.2, "Sn": 1.5, "Fe": 0.2, "Cr": 0.1},                     # Zircaloy-4
    "hsla_steel": {"Fe": 98.42, "Mn": 1.3, "C": 0.08, "Si": 0.1, "Nb": 0.1},
    "antimonial_lead": {"Pb": 95, "Sb": 5},
}
COMPOUNDS = {
    "neodymium_iron_boron": "Nd2Fe14B", "dysprosium_neodymium_iron_boron": "Nd1.75Dy0.25Fe14B", "samarium_cobalt": "SmCo5",
    "didymium": "Pr0.25Nd0.75", "bastnasite_concentrate": MINERALS["bastnasite"], "light_rare_earth_concentrate": MINERALS["monazite"],
    "heavy_rare_earth_concentrate": MINERALS["xenotime"],
}
OXIDE = {"La": "La2O3", "Ce": "CeO2", "Pr": "Pr6O11", "Nd": "Nd2O3", "Sm": "Sm2O3", "Eu": "Eu2O3", "Gd": "Gd2O3", "Tb": "Tb4O7",
         "Dy": "Dy2O3", "Ho": "Ho2O3", "Er": "Er2O3", "Tm": "Tm2O3", "Yb": "Yb2O3", "Lu": "Lu2O3", "Y": "Y2O3", "Sc": "Sc2O3",
         "Mo": "MoO3", "W": "WO3", "Cr": "Cr2O3", "Ti": "TiO2", "Zr": "ZrO2", "Be": "BeO", "Sb": "Sb2O3", "Nb": "Nb2O5", "Ge": "GeO2",
         "Bi": "Bi2O3", "didymium": "Pr0.5Nd1.5O3"}
FLUORIDE = {"Be": "BeF2", "didymium": "Pr0.25Nd0.75F3"}
OXALATE = {"Sc": "Sc2(C2O4)3·6H2O", "didymium": "Pr0.5Nd1.5(C2O4)3·10H2O"}
# the vanilla, Create and TFMG ores and lumps, as the minerals Fundamentals makes them
OTHER_MINERALS = {"minecraft:raw_iron": "hematite", "minecraft:raw_iron_block": "hematite", "minecraft:raw_copper_block": "native_copper",
                  "minecraft:raw_gold_block": "native_gold", **TFMG_RAW}
OTHER_ORES = {"minecraft:iron_ore": "hematite", "minecraft:deepslate_iron_ore": "hematite", "minecraft:copper_ore": "native_copper",
              "minecraft:deepslate_copper_ore": "native_copper", "minecraft:gold_ore": "native_gold", "minecraft:deepslate_gold_ore": "native_gold"}
SKIP = {"minecraft:raw_iron", "minecraft:raw_iron_block", "minecraft:raw_copper_block", "minecraft:raw_gold_block", "minecraft:copper_ore",
        "minecraft:deepslate_copper_ore", "minecraft:gold_ore", "minecraft:deepslate_gold_ore", "minecraft:nether_gold_ore"}


def parse(formula):
    """Atoms per formula unit, with nested brackets, fractional counts and '·' hydrates; None for a mixed site or a list."""
    if "," in formula or "+" in formula or "-" in formula:
        return None
    total = {}
    for part in formula.split("·"):
        lead = re.match(r"^(\d+)", part)
        times = int(lead.group(1)) if lead else 1
        for symbol, n in group(part[lead.end():] if lead else part).items():
            total[symbol] = total.get(symbol, 0) + n * times
    return total


def group(text):
    stack, i = [{}], 0
    while i < len(text):
        if text[i] == "(":
            stack.append({})
            i += 1
        elif text[i] == ")":
            m = re.match(r"[\d.]*", text[i + 1:])
            n = float(m.group()) if m.group() else 1
            inner = stack.pop()
            for s, c in inner.items():
                stack[-1][s] = stack[-1].get(s, 0) + c * n
            i += 1 + m.end()
        else:
            m = re.match(r"([A-Z][a-z]?)([\d.]*)", text[i:])
            assert m and m.group(1) in WEIGHT, f"cannot read {text!r} at {text[i:]!r}"
            stack[-1][m.group(1)] = stack[-1].get(m.group(1), 0) + (float(m.group(2)) if m.group(2) else 1)
            i += m.end()
    assert len(stack) == 1, f"unbalanced {text!r}"
    return stack[0]


def by_mass(formula):
    atoms = parse(formula)
    if atoms is None:
        return None
    mass = {s: n * WEIGHT[s] for s, n in atoms.items()}
    whole = sum(mass.values())
    return {s: 100 * m / whole for s, m in mass.items()}


def blend(parts):
    total = {}
    weight = sum(w for _, w in parts)
    for composition, w in parts:
        for s, pct in composition.items():
            total[s] = total.get(s, 0) + pct * w / weight
    return total


def with_traces(composition, traces):
    scale = 1 - sum(traces.values()) / 100
    out = {s: pct * scale for s, pct in composition.items()}
    for s, pct in traces.items():
        out[s] = out.get(s, 0) + pct
    return out


def mineral(name, formulas):
    spec = MINERALS.get(name, formulas.get(name))
    composition = blend([(by_mass(f), w) for f, w in spec]) if isinstance(spec, list) else by_mass(spec)
    assert composition, f"no composition for {name}: {spec!r}"
    return with_traces(composition, TRACES.get(name, {})), spec if isinstance(spec, str) else None


def grains(name):
    """The share of an ore's face its mineral grains cover, over the variants of its ordinary grade."""
    covered = total = 0
    for path in sorted((TEXTURES / "block").glob(f"{name}_ore_edge_*.png")):
        pixels = list(Image.open(path).convert("RGBA").getdata())
        covered += sum(1 for p in pixels if p[3] > 0 and p[:3] != (88, 86, 86))
        total += len(pixels)
    assert total, f"no ore texture for {name}"
    return round(covered / total, 2)


def grade(name):
    commodity = ORES[name][0]
    return {"rare_earth": RARE_EARTHS, "platinum": ["Pt", "Pd"], "fluorspar": ["F"], "potash": ["K"], "salt": ["Na"], "soda_ash": ["Na"],
            "graphite": ["C"]}.get(commodity) or ([SYMBOL[commodity]] if commodity in SYMBOL else None)


def entry(composition, formula=None, grade_of=None, share=None):
    shown = {s: round(pct, 4 if pct < 0.1 else 2) for s, pct in sorted(composition.items(), key=lambda kv: -kv[1]) if pct >= 0.0001}
    out = {"elements": shown}
    if formula:
        out["formula"] = formula
    if grade_of:
        out["grade"] = [s for s in grade_of if s in shown]
    if share is not None:
        out["mineral"] = share
    return out


def material(name, form, formulas):
    """An item of the materials table: a metal, an alloy, a compound, or a mineral's dust or concentrate."""
    base = formulas.get(name, "")
    symbol = base if base in WEIGHT else None
    if form == "oxide":
        f = OXIDE.get(symbol or name)
    elif form == "fluoride":
        f = FLUORIDE.get(symbol or name) or (f"{symbol}F3" if symbol in RARE_EARTHS else None)
    elif form == "oxalate":
        f = OXALATE.get(symbol or name) or (f"{symbol}2(C2O4)3·10H2O" if symbol in RARE_EARTHS else None)
    elif name in ALLOYS:
        return entry(ALLOYS[name])
    elif name in MINERALS or name in ORES:
        composition, f = mineral(name, formulas)
        return entry(composition, f)
    else:
        f = COMPOUNDS.get(name, base)
    composition = by_mass(f) if f else None
    return entry(composition, f if len(composition) > 1 else None) if composition else None


def main():
    formulas = material_formulas()
    values, missing = {}, []
    ore_share = {}
    for name in ORES:
        composition, formula = mineral(name, formulas)
        values[raw_item(name)] = entry(composition, formula, grade(name))
        share = ore_share[name] = grains(name)
        ore = blend([(composition, share), (CRUST, 1 - share)])
        values[f"fundamentals:{name}_ore"] = entry(ore, formula, grade(name), share)
    for item, name in OTHER_MINERALS.items():
        values[item] = values[raw_item(name)]
    for item, name in OTHER_ORES.items():
        values[item] = values[f"fundamentals:{name}_ore"]
    for name, form, item in material_items():
        found = material(name, form, formulas)
        if found:
            values[f"fundamentals:{item}"] = found
        else:
            missing.append(item)
    for item, f in ITEM_FORMULAS.items():
        if item.endswith("_bucket"):
            continue
        composition = ALLOYS.get(item) or by_mass(f)
        if composition and f"fundamentals:{item}" not in values:
            values[f"fundamentals:{item}"] = entry(composition, f if item not in ALLOYS and len(composition) > 1 else None)
    for namespace, entries in OTHER_FORMULAS.items():
        for name, f in entries.items():
            item = f"{namespace}:{name}"
            if item in values or item in SKIP or name.endswith("_bucket"):
                continue
            alloy = next((a for a in ALLOYS if name.startswith(a + "_")), None)
            composition = ALLOYS[alloy] if alloy and "-" in f else by_mass(f)
            if composition:
                values[item] = entry(with_traces(composition, TRACES.get(name.removesuffix("_shard"), {})), f if len(composition) > 1 and not alloy else None)
    galena = values["fundamentals:raw_galena"]["elements"]
    assert abs(galena["Pb"] - 86.5) < 0.2 and abs(galena["S"] - 13.4) < 0.1, galena
    cu = values["fundamentals:raw_chalcopyrite"]["elements"]
    assert abs(cu["Cu"] - 34.6) < 0.1 and abs(cu["Fe"] - 30.4) < 0.1 and abs(cu["S"] - 34.9) < 0.1, cu
    write(DATA / "data_maps/item/assay.json", {"replace": False, "values": dict(sorted(values.items()))})
    print(f"assayed {len(values)} items; no reference for {len(missing)}: {', '.join(missing)}")


if __name__ == "__main__":
    main()
