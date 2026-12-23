from build_ponder import compound, int_array, string, integer

SCENE = "flotation_cell"
SIZE = (9, 6, 7)

HEADER = "Floating a concentrate in a bank of flotation cells"
TEXTS = [
    "Flotation cell blocks fill a box. Its short side, two to four blocks, is the width of one cell, and it stands two to four deep; its long side holds whole cells, up to eight to a bank. A box with a block missing floats nothing.",
    "A Mechanical Mixer on top of each cell is its impeller drive, on a standpipe down into the pulp. Turning, the impeller draws air down the pipe and shears it into bubbles, so no blower is needed. A mixer meshes like a cogwheel, so one cogwheel between two mixers turns both.",
    "The faster the impellers turn the quicker the ore goes through: an item every four seconds at 32 RPM.",
    "Each turning cell floats half of what reaches it, so two cells recover three parts in four of what a mineral can give and four cells fifteen in sixteen. A cell whose mixer stands still adds nothing.",
    "Pipe water and the collector oil into any cell. Galena wants creosote, graphite kerosene and bastnasite naphthenic acid. Each item takes 125 mB of water and its dose of oil; the wrong oil stops the bank until it is pumped back out.",
    "Tip the ore in at any cell, by hand, funnel or chute. The oil coats the one mineral wanted, which rides the bubbles up into the froth and over the weir into the launder, the trough along the bank's north side (west, if the bank runs north and south); the rest of the rock sinks and leaves with the tailings.",
    "Draw the concentrate off below the launder with a funnel, or from any face of any cell. The bank holds two stacks of it, and stops when they are full.",
    "Goggles on any cell give the bank's length, the water and oil it holds, the ore and concentrate, and how many items have floated and how many gone to the tailings.",
]

ORIGIN, WIDTH, DEPTH, CELLS = (2, 2, 2), 2, 2, 2
# mixers stand on the back row, clear of the launder; the cogwheel between them, turned from above, meshes both
MIXERS = [(ORIGIN[0] + c * WIDTH, ORIGIN[1] + DEPTH, ORIGIN[2] + 1) for c in range(CELLS)]


def fluid_tank(fluid_id, amount):
    return compound({"Size": integer(1), "Height": integer(1), "Window": (1, 1),
                     "TankContent": compound({"Fluid": compound({"id": string(fluid_id), "amount": integer(amount)})})})


def bank():
    ox, oy, oz = ORIGIN
    cells = {(ox + a, oy + y, oz + s): a // WIDTH for a in range(WIDTH * CELLS) for s in range(WIDTH) for y in range(DEPTH)}
    sides = {"east": (1, 0, 0), "west": (-1, 0, 0), "south": (0, 0, 1), "north": (0, 0, -1), "up": (0, 1, 0), "down": (0, -1, 0)}
    out = []
    for pos, cell in cells.items():
        props, partition = {}, "none"
        for name, (dx, dy, dz) in sides.items():
            other = cells.get((pos[0] + dx, pos[1] + dy, pos[2] + dz))
            props[name] = str(other == cell).lower()
            if other is not None and other != cell and dy == 0:
                partition = name
        props["partition"] = partition
        props["launder"] = "north" if pos[2] == oz else "none"
        props["impeller"] = str((pos[0], pos[1] + 1, pos[2]) in MIXERS).lower()
        out.append((*pos, "fundamentals:flotation_cell", props, None))
    return out


def blocks():
    blocks = []
    for x in range(9):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(8):
        for z in (2, 3):
            blocks.append((x, 1, z, "create:andesite_casing", {}, None))
    blocks += bank()
    blocks += [(*m, "create:mechanical_mixer", {}, None) for m in MIXERS]
    blocks += [(3, 4, 3, "create:cogwheel", {"axis": "y", "waterlogged": "false"}, None), (3, 5, 3, "create:creative_motor", {"facing": "down"}, None)]
    blocks += [(0, 2, 2, "create:fluid_tank", {}, fluid_tank("minecraft:water", 8000)), (1, 2, 2, "create:mechanical_pump", {"facing": "east"}, None),
               (7, 2, 2, "create:fluid_tank", {}, fluid_tank("tfmg:creosote", 4000)), (6, 2, 2, "create:mechanical_pump", {"facing": "west"}, None),
               (5, 2, 1, "create:andesite_funnel", {"facing": "north", "extracting": "true", "powered": "false", "waterlogged": "false"}, None),
               (5, 1, 1, "minecraft:hopper", {"facing": "north", "enabled": "true"}, None),
               (5, 1, 0, "minecraft:chest", {"facing": "north", "type": "single", "waterlogged": "false"}, None)]
    return blocks
