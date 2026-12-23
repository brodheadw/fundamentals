SCENE = "tesla_coil"
SIZE = (7, 3, 7)

HEADER = "Guarding a base with a Tesla coil"
TEXTS = [
    "A Tesla coil is a resonant transformer on The Factory's grid. Set it touching a source or anything on its network, here a generator.",
    "It needs 100 V or more from the grid. Below that the spark gap will not break down, and the coil stays unpowered.",
    "Fed, it charges its top-load in one second, drawing about a kilowatt at 120 V. Once full it draws only a trickle while it waits.",
    "A charged coil arcs into the nearest hostile mob within eight blocks, walls or no walls, for six points of lightning damage, then charges again. It leaves players and animals alone.",
    "Goggles show the voltage reaching the coil, how full its charge is, and whether it is waiting for an enemy.",
]


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(7) for z in range(7)]
    blocks += [(3, 1, 4, "fundamentals:tesla_coil", {}, None),
               (4, 1, 4, "tfmg:creative_generator", {}, None)]
    return blocks
