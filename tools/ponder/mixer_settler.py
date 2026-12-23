from build_ponder import compound, fluid, int_array, string, integer

SCENE = "mixer_settler"
SIZE = (9, 5, 7)

HEADER = "Parting the rare earths in a mixer-settler battery"
TEXTS = [
    "Casings placed facing the same way merge into one vat: three across, three along, one or two tall. Nine casings are a lab vat, eighteen a plant vat.",
    "The back row is the mixing box. A Mechanical Mixer standing over its hatch, driven by a cogwheel beside it, beats the two liquids together; the rows ahead are the settling bay, where they part again.",
    "Charge the extractant, P507 here, through the top. It floats on the liquor and ferries the heavier rare earths forward, stage by stage; it is charged once, and the head stage loses only a fiftieth of a batch of it each cut.",
    "The liquor goes in at the back of the first stage and the strip acid at the front of the last. The raffinate leaves the first stage by its sides, the loaded strip the last stage by its sides.",
    "A lever on the head stage starts the battery. Stages standing end to end are one battery, and each cut needs a set number: eight to part the lights from the heavies, thirty-two to part neodymium from praseodymium.",
    "Every cut leaves a fifth of a batch of spent liquor in a sump under the head stage. Pump it out from below and neutralise it with lime, or the battery stops when the sump is full.",
    "Goggles on any casing tell you what the battery holds, what it is waiting for, and how far the organic and the liquor have got down the line.",
]


def blocks():
    blocks = []
    for x in range(9):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    origin = (3, 1, 2)
    w, l, h = 3, 3, 2
    for a in range(w):
        for l0 in range(l):
            for u in range(h):
                x, y, z = origin[0] + l0, origin[1] + u, origin[2] + a
                props = {"facing": "east", "left": str(a > 0).lower(), "right": str(a < w - 1).lower(), "back": str(l0 > 0).lower(),
                         "front": str(l0 < l - 1).lower(), "below": str(u > 0).lower(), "above": str(u < h - 1).lower(),
                         "rows": "well" if l0 == 0 else "bay", "open": str(l0 == 0 and u == h - 1 and a == w // 2).lower(),
                         "window": str(a == w // 2 or l0 == l // 2).lower(), "link_ahead": "false", "link_behind": "false"}
                nbt = {"controller": int_array(origin), "size": int_array((w, l, h))}
                if (x, y, z) == origin:
                    nbt["organic"] = compound({"id": string("fundamentals:p507"), "amount": integer(2250)})
                    nbt["aqueous"] = compound({"id": string("fundamentals:light_rare_earth_liquor"), "amount": integer(1800)})
                blocks.append((x, y, z, "fundamentals:mixer_settler", props, compound(nbt)))
    hatch = (origin[0], origin[1] + h - 1, origin[2] + w // 2)
    blocks.append((hatch[0], hatch[1] + 1, hatch[2], "create:mechanical_mixer", {}, None))
    blocks.append((hatch[0], hatch[1] + 1, hatch[2] + 1, "create:cogwheel", {"axis": "y"}, None))
    blocks += [(2, 1, 3, "tfmg:plastic_mechanical_pump", {"facing": "east"}, None), (1, 1, 3, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("light_rare_earth_liquor", 4000)),
               (6, 1, 3, "tfmg:plastic_mechanical_pump", {"facing": "west"}, None), (7, 1, 3, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("hydrochloric_acid", 4000)),
               (3, 1, 1, "tfmg:plastic_mechanical_pump", {"facing": "north"}, None), (3, 1, 0, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("p507", 0)),
               (5, 1, 5, "tfmg:plastic_mechanical_pump", {"facing": "south"}, None), (5, 1, 6, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("p507", 0)),
               (4, 3, 2, "tfmg:plastic_mechanical_pump", {"facing": "down"}, None), (4, 4, 2, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid("p507", 4000)),
               (2, 2, 2, "minecraft:lever", {"face": "wall", "facing": "west", "powered": "false"}, None)]
    return blocks
