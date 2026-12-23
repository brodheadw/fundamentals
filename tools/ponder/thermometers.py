SCENE = "thermometers"
SIZE = (7, 3, 7)

HEADER = "Reading a temperature"
TEXTS = [
    "A thermometer reads the temperature of the block it is fixed to. Place it against any face of that block: a wall, the floor or the ceiling.",
    "Each kind reads its own range. The spirit thermometer reads -60 to 150 °C, the mercury thermometer -39 to 357 °C and the bimetallic dial -50 to 500 °C. For furnace heat, the Type K thermocouple reads -200 to 1,260 °C and the Type S -50 to 1,600 °C.",
    "Glass thermometers burst past the top of their scale. A spirit thermometer sprays its red spirit; a mercury thermometer breaks, spills its mercury and leaves mercury vapour in the air. The dial and the thermocouples only run off the scale.",
    "A comparator reads it as a signal: nothing at the bottom of its range, fifteen at the top.",
    "Goggles give the reading in °C and °F and the range the thermometer reads, or say it is off the scale.",
]

KINDS = ["spirit_thermometer", "mercury_thermometer", "bimetallic_thermometer", "type_k_thermocouple", "type_s_thermocouple"]


def blocks():
    blocks = []
    for x in range(7):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(1, 6):
        blocks.append((x, 1, 2, "minecraft:bricks", {}, None))
    for i, kind in enumerate(KINDS):
        blocks.append((1 + i, 1, 3, f"fundamentals:{kind}", {"facing": "south"}, None))
    blocks.append((5, 1, 4, "minecraft:comparator", {"facing": "north", "mode": "compare", "powered": "false"}, None))
    return blocks
