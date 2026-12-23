SCENE = "kiln"
SIZE = (10, 5, 7)

HEADER = "Roasting in a rotary kiln"
TEXTS = [
    "Kiln drum lengths laid end to end on one axis are one rotary kiln, up to sixteen long. Lengths that fill a square cross-section, two or three across and as tall, join into one wide kiln.",
    "Riding rings sit on every other length. Kiln Supports are the piers and rollers that carry them; the kiln turns without them, but this is where they stand.",
    "Turn the drum by a shaft into either end. A full drum is heavy: each length takes 8 stress units per RPM, and an overstressed kiln stops.",
    "A Girth Gear used on a length goes round the kiln there. A small cogwheel on the kiln's axis on a diagonal of that length meshes with it as with a large cogwheel and turns twice as fast the other way, to drive the kiln or be driven by it. Round a wide kiln the gear is bigger: the cogwheel stands two blocks out and one up or down from a corner length, or one out and two up or down, and turns five times as fast round a kiln two across, seven round one three across.",
    "A fire under one end makes that the hot end. A blaze burner gives 1,000 °C fed with fuel and 1,600 °C on blaze cake; a lit firebox burning gas or oil, 1,500 °C. The gas loses 150 °C in every length it climbs.",
    "The charge goes in only at the far, cold end: by hand, or from a hopper, funnel or chute. Each length holds eight items, and the turn walks them down toward the fire.",
    "Each roast needs a set time above its temperature: bastnasite 600 °C; spodumene 1,050 °C and cement raw meal 1,450 °C, both past a fed blaze burner, so they need blaze cake or a firebox. A charge lies 2,560 ÷ RPM ticks in each length, so a slow kiln roasts more. Too fast or too cool and it comes out raw.",
    "What leaves the hot end goes into whatever stands against it, or onto the ground. A Kiln Firing Hood there drops it into the container below, as clinker falls from a hood into its cooler.",
    "Goggles on any length show how hot it is there and what it holds. With no fire under either end the kiln reads unfired.",
]


def blocks():
    blocks = []
    for x in range(10):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(3, 7):
        blocks.append((x, 2, 3, "fundamentals:kiln_drum", {"axis": "x"}, None))
    blocks += [(4, 1, 3, "fundamentals:kiln_support", {"axis": "x"}, None), (6, 1, 3, "fundamentals:kiln_support", {"axis": "x"}, None),
               (7, 2, 3, "create:shaft", {"axis": "x", "waterlogged": "false"}, None),
               (8, 2, 3, "create:creative_motor", {"facing": "west"}, None),
               (5, 3, 4, "create:cogwheel", {"axis": "x", "waterlogged": "false"}, None),
               (3, 1, 3, "create:blaze_burner", {"blaze": "kindled", "facing": "north"}, None),
               (6, 3, 3, "minecraft:hopper", {"facing": "down", "enabled": "true"}, None),
               (2, 2, 3, "fundamentals:kiln_hood", {"facing": "east"}, None),
               (2, 1, 3, "minecraft:chest", {"facing": "west", "type": "single", "waterlogged": "false"}, None)]
    return blocks
