SCENE = "weather"
SIZE = (7, 4, 7)

HEADER = "Reading the weather"
TEXTS = [
    "A barometer reads the air pressure where it stands. The mercury barometer is a wheel dial, fixed to any face of a block. The Fortin barometer is a mercury column: hang it on a wall or stand it on the floor.",
    "Each keeps an hour of its own readings, so its trend is measured, not told. The glass falls over the quarter day before rain: a steep fall is rain on its way, a rise is clearing. Use it with an empty hand, or look with goggles, for the pressure in hPa and mmHg and the trend.",
    "Pressure falls with height too, so a barometer reads lower on a mountain. The goggles give the altitude its reading stands for.",
    "A comparator beside a mercury or Fortin barometer gives the pressure: nothing at 940 hPa, fifteen at 1,060 hPa.",
    "The barograph records the glass. Its comparator gives the fall, not the pressure: nothing while it is steady or rising, full strength at a fall of 4 hPa an hour. Wire it to a lamp or a bell for a storm warning.",
    "The hair hygrometer reads relative humidity. It follows the biome's climate and the temperature, reads damper within two blocks of open water, and near saturation in rain. Goggles give the dew point; a comparator gives fifteen at saturation.",
    "While it rains, the weather radar sweeps sixteen bearings out to 256 blocks. It reports the nearest rain, snow or thunderstorm, which way and how far, how many bearings carry it, and the nearest ground where nothing falls. A comparator gives fifteen for weather overhead, less the farther off it is.",
    "The field mill reads the air's electric field: about 130 V/m on a fair day, tens of kilovolts in a storm. Its comparator runs on a log scale from fair weather to 50 kV/m.",
]


def blocks():
    blocks = []
    for x in range(7):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(1, 6):
        for y in (1, 2):
            blocks.append((x, y, 1, "minecraft:spruce_planks", {}, None))
    blocks += [(2, 2, 2, "fundamentals:mercury_barometer", {"facing": "south"}, None),
               (4, 2, 2, "fundamentals:hygrometer", {"facing": "south"}, None),
               (1, 1, 4, "fundamentals:fortin_barometer", {"facing": "south", "standing": "true"}, None),
               (2, 1, 4, "minecraft:comparator", {"facing": "west", "mode": "compare", "powered": "false"}, None),
               (4, 1, 4, "fundamentals:barograph", {"facing": "up"}, None),
               (5, 1, 4, "minecraft:comparator", {"facing": "west", "mode": "compare", "powered": "false"}, None),
               (1, 1, 6, "fundamentals:field_mill", {"facing": "up"}, None),
               (5, 1, 6, "fundamentals:weather_radar", {"facing": "up"}, None)]
    return blocks
