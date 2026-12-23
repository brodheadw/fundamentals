from build_ponder import fluid

SCENE = "arc_furnace"
SIZE = (7, 5, 7)

HEADER = "Melting a heat in the electric arc furnace"
TEXTS = [
    "Eighteen arc furnace blocks filling a box three across and two high are one furnace, drawn as one round vessel. A block that is not part of a whole box is drawn as itself and does nothing.",
    "The electrodes stand on the middle of the roof and draw from The Factory's grid, here a generator touching them. They strike only on 100 V or more, and are a heavy load while the arcs burn, about 3.6 kW at 120 V, and next to none while the furnace stands idle.",
    "Tip the charge in at any block, by funnel, chute or by hand. The furnace runs the superheated mixer's recipes that make a metal: anything that gives an ingot, a metal block or slag. Chromite, coke and flux make ferrochrome; glass stays in the mixer.",
    "Gases a melt calls for, argon for a superalloy, are pumped into any block, two kinds at once, each in a tank of its own. Gas the melt gives off is drawn out of any block.",
    "A heat takes five seconds, tap to tap. The metal and slag are tapped into the furnace's own store: pull them out of any block with a funnel or chute. When the store or the off-gas tank is full, the next heat waits.",
    "Goggles on any block say whether the furnace is whole and has its electrodes, how far the heat has gone, and what it holds.",
]


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(7) for z in range(7)]
    for x in range(2, 5):
        for y in range(1, 3):
            for z in range(2, 5):
                blocks.append((x, y, z, "fundamentals:arc_furnace", {"part": "loose", "lit": "false"}, None))
    blocks += [(3, 3, 3, "fundamentals:arc_furnace_electrodes", {}, None),
               (3, 3, 2, "tfmg:creative_generator", {}, None),
               (4, 3, 4, "create:andesite_funnel", {"facing": "up", "extracting": "false", "powered": "false", "waterlogged": "false"}, None),
               (5, 1, 3, "create:mechanical_pump", {"facing": "west"}, None),
               (6, 1, 3, "create:fluid_tank", {}, fluid("argon", 4000)),
               (1, 1, 3, "create:andesite_funnel", {"facing": "west", "extracting": "true", "powered": "false", "waterlogged": "false"}, None)]
    return blocks
