from build_ponder import compound, fluid, int_array

SCENE = "separation_plant"
SIZE = (26, 4, 26)
STAGES = 8
Z = 11

HEADER = "How big a rare earth separation plant is"
TEXTS = [
    "One cut is one battery of stages standing end to end, each stage its own vat with its own mixer. Parting the light rare earths from the heavies takes eight stages: seventy-two casings and eight mixers for the first cut alone.",
    "Neighbouring rare earths are so alike that a stage only nudges them apart. Praseodymium from neodymium takes thirty-two stages; terbium from dysprosium, holmium from erbium and ytterbium from lutetium take twenty each.",
    "The light product leaves the head of a battery and the heavy one its tail, and each goes on to the head of the next cut. A plant is a tree of batteries, not one line.",
    "The whole solvent-extraction tree is thirteen cuts and two hundred stages: 1,800 casings and 200 mixers at the least, twice the casings with two-tall vats. Real separation plants run hundreds to thousands of mixer-settlers.",
]


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(26) for z in range(Z - 3, Z + 4)]
    for s in range(STAGES):
        x0 = 1 + 3 * s
        for a in range(3):
            for l0 in range(3):
                props = {"facing": "east", "left": str(a > 0).lower(), "right": str(a < 2).lower(), "back": str(l0 > 0).lower(),
                         "front": str(l0 < 2).lower(), "below": "false", "above": "false",
                         "rows": "well" if l0 == 0 else "bay", "open": str(l0 == 0 and a == 1).lower(),
                         "window": str(a == 1 or l0 == 1).lower(),
                         "link_ahead": str(l0 == 2 and s < STAGES - 1).lower(), "link_behind": str(l0 == 0 and s > 0).lower()}
                nbt = {"controller": int_array((x0, 1, Z - 1)), "size": int_array((3, 3, 1))}
                blocks.append((x0 + l0, 1, Z - 1 + a, "fundamentals:mixer_settler", props, compound(nbt)))
        blocks.append((x0, 2, Z, "create:mechanical_mixer", {}, None))
        blocks.append((x0, 2, Z + 1, "create:cogwheel", {"axis": "y"}, None))
    blocks += [(0, 1, Z, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("rare_earth_liquor", 4000)),
               (25, 1, Z, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("hydrochloric_acid", 4000))]
    return blocks
