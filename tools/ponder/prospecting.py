SCENE = "prospecting"
SIZE = (9, 5, 9)

HEADER = "Prospecting for an ore deposit"
TEXTS = [
    "Ore lies in deposits, beds, veins and plugs in the rock, richest at the core and thinning to edge and trace grade toward the margins. These instruments find a deposit through the rock before you dig.",
    "Set a dip needle on the ground. It swings and dips toward magnetic rock within 12 blocks: magnetite, lodestone and iron strongly, ilmenite and hematite faintly. Use it with an empty hand, or look with goggles, for the anomaly, its bearing and dip, and how far off the strongest source is. The fluxgate magnetometer reads the same field held in hand.",
    "The gravimeter feels any ore denser than the rock about it within 12 blocks, magnetic or not. It gives the gravity anomaly, and which way, how far off and how deep the dense mass lies. Both give a comparator their reading, climbing as you near the ore.",
    "The muon telescope counts cosmic-ray muons coming through the rock. On a floor or under a ceiling it looks straight up; set against a wall it looks into the wall, tilted 30° up. Dense ore lets fewer through, a cave more.",
    "It sees out to 128 blocks, 40° either side of where it looks, but cannot tell how far along a line the mass lies. Its picture only sharpens as it counts: leave it for minutes, then read it with goggles, or use paper on it to print the picture.",
    "The ground-penetrating radar, used on a surface, times the echo to the next opening, fluid, ore or change of ground. Sneak and use it to change band: the low band reaches deepest, the high band is finer, the stud finder feels a block or two behind a wall. Wet ground shortens its reach and metal stops it.",
    "Held, the Geiger counter clicks faster near uraninite ore and anything else radioactive within 8 blocks, and gives the rate in counts a minute.",
    "With a sample in hand, the arc spectrometer assays it. Use a lump, dust, nugget, ingot or block on it: a loose sample burns away in the arc, a block is only sparked and stays on the stand until an empty hand takes it. It prints an assay slip of each element's share.",
]

CORE = {(x, y, z) for x in (5, 6) for y in (1, 2) for z in (2, 3, 4)}


def blocks():
    blocks = []
    for x in range(9):
        for z in range(9):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(9):
        for y in (1, 2, 3):
            for z in range(7):
                if (x, y, z) in CORE:
                    blocks.append((x, y, z, "fundamentals:magnetite_ore", {"grade": "core", "host": "stone"}, None))
                elif any(abs(x - a) + abs(y - b) + abs(z - c) == 1 for a, b, c in CORE):
                    blocks.append((x, y, z, "fundamentals:magnetite_ore", {"grade": "edge", "host": "stone"}, None))
                else:
                    blocks.append((x, y, z, "minecraft:stone", {}, None))
    blocks += [(2, 4, 3, "fundamentals:dip_needle", {"facing": "south"}, None),
               (6, 4, 3, "fundamentals:gravimeter", {"facing": "south"}, None),
               (5, 1, 7, "fundamentals:muon_telescope", {"facing": "north"}, None),
               (1, 1, 8, "fundamentals:spectrometer", {"facing": "south", "lit": "false"}, None)]
    return blocks
