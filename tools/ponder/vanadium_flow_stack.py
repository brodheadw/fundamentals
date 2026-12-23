from build_ponder import fluid

SCENE = "vanadium_flow_stack"
SIZE = (7, 4, 5)

HEADER = "Building a vanadium flow battery"
TEXTS = [
    "A vanadium flow battery keeps its energy in tanks of electrolyte and its power in cell stacks. Stacks laid end to end along their axis are one line, wired in series, up to eight to a line.",
    "Each stack is eighty cells, 112 V at half charge, rising as it charges and falling as it empties. Each takes or gives up to 30 kW, so more stacks give more volts and more power.",
    "Set a tank against each end of the line: one holds the positive side, the other the negative, the same vanadium sulfate in both. Each millibucket of the smaller side stores 42 Wh. A heated mixer makes the electrolyte from vanadium pentoxide, oxalic acid, sulfuric acid and water.",
    "The charge rides in the electrolyte. Pipe some away and its share of the charge goes with it; fresh electrolyte comes in discharged and only dilutes what is there.",
    "It charges and gives power back as a cell bank does: from a source at more volts than its own, and to its network when it is the highest source there. Three quarters of what goes in comes back out.",
    "A redstone signal on any stack holds its output, and a comparator reads its charge. Goggles show the stacks in the line, the electrolyte at each end, and the charge.",
]


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(7) for z in range(5)]
    blocks += [(x, 1, 2, "fundamentals:vanadium_flow_stack", {"axis": "x"}, None) for x in (2, 3, 4)]
    blocks += [(1, 1, 2, "create:fluid_tank", {}, fluid("vanadium_electrolyte", 4000)),
               (5, 1, 2, "create:fluid_tank", {}, fluid("vanadium_electrolyte", 4000)),
               (3, 2, 2, "tfmg:creative_generator", {}, None),
               (2, 1, 1, "minecraft:lever", {"face": "wall", "facing": "north", "powered": "false"}, None),
               (4, 1, 3, "minecraft:comparator", {"facing": "north", "mode": "compare", "powered": "true"}, None)]
    return blocks
