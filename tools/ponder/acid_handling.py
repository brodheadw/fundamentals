from build_ponder import fluid

SCENE = "acid_handling"
SIZE = (8, 3, 7)

HEADER = "Keeping acids and liquors in plastic and titanium"
TEXTS = [
    "Acids eat the metal pipes, pumps, valves and tanks of Create and TFMG, and so, more slowly, do leach liquors, crude and spent liquors, brines and seawater. On average an acid gets through a pipe in two minutes, a liquor in eight and seawater in an hour; a tank lasts ten times as long as a pipe.",
    "When a wall gives way the block is lost, and an acid spills out where it stood. The pool eats the stone it dissolves, as hydrochloric acid eats limestone and calcite.",
    "Every acid but phosphoric fumes, from a spilled pool or an open basin, and the fumes hurt and dizzy anyone within two blocks; hydrofluoric acid and bromine poison as well. A diving helmet on a backtank with air in it keeps them out.",
    "Plastic tanks, and TFMG's plastic pipes, pumps and valves, hold every acid and liquor. Plastic softens past 110 °C, from the fluid's own heat or the heat around it, and bromine eats it.",
    "Titanium pipes, pumps, valves and tanks hold hot liquors, brines, seawater and bromine, and hydrochloric acid up to 60 °C. Chlorine eats titanium, and hydrofluoric acid eats it fast.",
    "Aluminium is the one metal for nitric acid, which leaves TFMG's aluminium pipes alone; but caustic soda and the alkaline liquors eat aluminium, and only aluminium.",
]

ROWS = [(1, "create:fluid_tank", "create:mechanical_pump", "create:fluid_pipe", {}),
        (3, "fundamentals:plastic_fluid_tank", "tfmg:plastic_mechanical_pump", "tfmg:plastic_pipe", {"color": "none"}),
        (5, "fundamentals:titanium_fluid_tank", "fundamentals:titanium_mechanical_pump", "fundamentals:titanium_pipe", {})]
PIPE = {"east": "true", "west": "true", "north": "false", "south": "false", "up": "false", "down": "false"}


def blocks():
    blocks = []
    for x in range(8):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for z, tank, pump, pipe, tank_props in ROWS:
        blocks.append((1, 1, z, tank, tank_props, fluid("hydrochloric_acid", 8000)))
        blocks.append((2, 1, z, pump, {"facing": "east"}, None))
        for x in range(3, 6):
            blocks.append((x, 1, z, pipe, PIPE, None))
        blocks.append((6, 1, z, tank, tank_props, fluid("hydrochloric_acid", 0)))
    return blocks
