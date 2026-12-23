SCENE = "steam_turbine"
SIZE = (15, 8, 15)

HEADER = "Turning steam into electricity"
TEXTS = [
    "The turbine-generator comes as a kit. It stands on the line of its shaft, three blocks up, and runs fourteen blocks away from you over its condenser, seven wide and six high. Break any part and the kit comes back.",
    "Steam from the reactor's drum goes in at the stop valves at the far end, through the high- and low-pressure turbines, and down into the condenser.",
    "The generator at your end gives The Factory's grid what its load draws at 690 V, as much as the steam allows: 24 MW at full steam and a 40 °C condenser.",
    "The cycle gets three quarters of what Carnot allows between the 280 °C steam and the condenser. The condenser sits some 22 K above the air's wet-bulb temperature, so the turbine gives more on a cold, dry day than a humid, hot one.",
    "The heat it cannot use goes into cold circulating water, fresh or sea water, piped in low on the left-hand side, seen from the generator, and out 10 K warmer at the port beside it: about 1,200 kg a second at full output.",
    "The condensed steam gathers in the hotwell and leaves on the right-hand side as feedwater. Pump it back to the reactor's steam generator.",
    "Short of circulating water the condenser heats, its pressure rises and the turbine gives less. Past 65 °C, 25 kPa, it trips on low vacuum and stays off until the condenser is below 50 °C.",
    "Goggles show the output against what the steam allows, the steam flow, the condenser's pressure and temperature, the cycle's efficiency and the water. A comparator reads the output.",
]


def blocks():
    blocks = []
    for x in range(15):
        for z in range(15):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    blocks.append((7, 4, 14, "fundamentals:steam_turbine", {"facing": "north"}, None))
    blocks += [(7, 5, 1, "create:mechanical_pump", {"facing": "down"}, None), (7, 6, 1, "create:fluid_tank", {}, None),
               (3, 1, 8, "create:mechanical_pump", {"facing": "east"}, None), (2, 1, 8, "create:fluid_tank", {}, None),
               (3, 1, 6, "create:mechanical_pump", {"facing": "west"}, None), (2, 1, 6, "create:fluid_tank", {}, None),
               (11, 1, 7, "create:mechanical_pump", {"facing": "east"}, None), (12, 1, 7, "create:fluid_tank", {}, None)]
    return blocks
