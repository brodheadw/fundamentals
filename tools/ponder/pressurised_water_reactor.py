SCENE = "pressurised_water_reactor"
SIZE = (10, 15, 10)

HEADER = "Running a pressurised water reactor"
TEXTS = [
    "The reactor comes as a kit. Used on the ground, it stands the whole primary circuit up ahead of you if there is room: vessel, steam generator, pressuriser and coolant pump, eight blocks across and fourteen high. Break any part and the kit comes back, with its fuel and rods.",
    "The controller, where you used the kit, is the coolant pump: a 215 kW load at 690 V on The Factory's grid. Without power the loop circulates only by itself, at a twentieth of full flow, and above a tenth of power the reactor trips on low flow.",
    "Load it shut down, by hand on any part: up to nine control rod clusters, then up to twenty-five fuel assemblies. Load the rods first: seven fresh assemblies with no rods in are already critical. Sneak with an empty hand to take the fuel out, then the rods.",
    "The rods start fully in. A redstone signal into the controller withdraws them, none fully in and fifteen fully out, a full stroke taking 105 seconds. A signal into any other part of the plant trips it, and the rods fall in in about two seconds.",
    "Pipe fresh water into the feedwater nozzle on the steam generator's side and draw steam off the top of its drum: a millibucket of steam, saturated at 64 bar, for every 1.835 MJ the core gives. The turbine's condensate is the feedwater.",
    "It trips itself on high flux, a hot leg over 343 °C, low flow, or the pressuriser past 158 bar. Tripped, the fuel still makes decay heat, 6.7 % of its power at once, so keep the pump and the feedwater going. A trip resets once the rods are set fully in, nothing holds it, and the hot leg is below 335 °C.",
    "Goggles on any part show the thermal power and its decay heat, reactivity and xenon, the rods' position, the temperatures and pressure, the flow, the steam, and the fuel's burnup. A comparator reads the thermal power.",
    "Past 1,204 °C the cladding fails: the core is damaged for good and its fission products escape, up a vent stack within 16 blocks if there is one, else at the ground. At 2,865 °C the fuel melts and the plant is lost with it, leaving corium that burns what walks on it and irradiates what stands near it until buried deep.",
]


def blocks():
    blocks = []
    for x in range(10):
        for z in range(10):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    blocks.append((4, 1, 8, "fundamentals:pressurised_water_reactor", {"facing": "north"}, None))
    blocks.append((4, 1, 9, "minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"}, None))
    for x in range(1, 4):
        for z in range(3, 6):
            blocks.append((x, 1, z, "fundamentals:corium", {}, None))
    return blocks
