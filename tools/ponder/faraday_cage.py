SCENE = "faraday_cage"
SIZE = (7, 6, 7)

HEADER = "Keeping lightning out with a Faraday cage"
TEXTS = [
    "A Faraday cage is a closed shell of copper: copper mesh and mesh panes, copper blocks, cut copper and grates, and copper doors and trapdoors while they are shut. Stone and glass are no shield.",
    "A lightning stroke aimed inside, at a lightning rod in there or by a trident, strikes the cage's roof instead. Nothing inside is struck, even by a stroke landing just outside.",
    "The shell must be whole, floor and roof included: a gap or an open door lets the stroke in. A cage holds at most 4,096 blocks of air, with its walls no more than 24 blocks from any place inside.",
    "Wiring and redstone inside work as ever: the cage stops only the stroke.",
]


def blocks():
    blocks = []
    for x in range(7):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(1, 6):
        for y in range(1, 6):
            for z in range(1, 6):
                if 1 < x < 5 and 1 < y < 5 and 1 < z < 5:
                    continue
                if z == 5 and x == 3 and y in (2, 3):
                    half = "lower" if y == 2 else "upper"
                    blocks.append((x, y, z, "minecraft:copper_door", {"facing": "north", "half": half, "hinge": "left", "open": "false", "powered": "false"}, None))
                elif z == 5 and 1 < y < 5 and 1 < x < 5:
                    blocks.append((x, y, z, "fundamentals:copper_mesh_pane", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"}, None))
                else:
                    blocks.append((x, y, z, "fundamentals:copper_mesh", {}, None))
    blocks.append((3, 2, 3, "minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"}, None))
    return blocks
