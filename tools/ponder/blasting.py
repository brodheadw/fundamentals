SCENE = "blasting"
SIZE = (9, 4, 9)

HEADER = "Setting off charges"
TEXTS = [
    "Each charge is set off as the real one is. A powder keg and dynamite take a flame, from flint and steel, a fire charge, fire or a burning arrow, or a redstone signal. Black powder heaves the rock rather than shattering it.",
    "Cast TNT and C-4 do not light from a flame, and in a fire they only burn. A redstone signal fires the cap.",
    "C-4 sticks to any face, a wall or a ceiling, and cuts what powder only cracks.",
    "ANFO takes no cap and no signal. It goes only when another charge's blast reaches it, so set a booster beside it; and it will not go at all wet, beside water or in the rain.",
    "A blast that reaches a charge sets that charge off a moment later, so one charge can fire a row of them.",
    "A fission bomb is armed by a redstone signal. It counts ten seconds aloud, then its fireball hollows a crater and scorches a ring three times wider, and its fallout stays hot for three days. An ordinary blast only breaks a bomb open and dirties the ground about it.",
    "Every blast shakes the ground: seismometers and a seismograph's geophones hear it.",
]


def blocks():
    blocks = []
    for x in range(9):
        for z in range(9):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(1, 8):
        for y in (1, 2, 3):
            blocks.append((x, y, 1, "minecraft:stone", {}, None))
    blocks += [(1, 1, 3, "fundamentals:powder_keg", {"facing": "up"}, None),
               (2, 1, 3, "fundamentals:dynamite", {"facing": "up"}, None),
               (4, 1, 3, "fundamentals:tnt_charge", {"facing": "up"}, None),
               (4, 1, 4, "minecraft:lever", {"face": "floor", "facing": "south", "powered": "false"}, None),
               (5, 2, 2, "fundamentals:c4_charge", {"facing": "south"}, None),
               (6, 1, 3, "fundamentals:anfo_charge", {"facing": "up"}, None),
               (7, 1, 3, "fundamentals:dynamite", {"facing": "up"}, None),
               (2, 1, 7, "fundamentals:gun_type_bomb", {"facing": "east"}, None),
               (6, 1, 7, "fundamentals:implosion_bomb", {"facing": "east"}, None)]
    return blocks
