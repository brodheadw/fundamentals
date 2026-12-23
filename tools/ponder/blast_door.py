SCENE = "blast_door"
SIZE = (7, 5, 7)

HEADER = "Running a blast door"
TEXTS = [
    "A blast door is placed whole from one item, a three by three doorway, so all nine places must be clear. Breaking any part takes the whole door down.",
    "Its bottom middle block is the drive. Connect it to TFMG's electric network: while the grid gives it 50 volts or more the leaves slide apart, taking three seconds, and when the grid is cut its accumulator shuts them. Redstone and hands do nothing.",
    "Before the leaves move, the locks unseal for a second and vent steam at the seam. Closing leaves push anyone in the doorway out to the nearer side.",
    "An alarm tube hung under a ceiling blinks red while any blast door within 16 blocks unseals or runs.",
    "Goggles on the door show whether it is open, shut or moving, the voltage it gets, and how far the leaves have travelled.",
]


def blocks():
    blocks = []
    for x in range(7):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for y in range(1, 5):
        blocks += [(1, y, 3, "minecraft:polished_deepslate", {}, None), (5, y, 3, "minecraft:polished_deepslate", {}, None)]
    for x in range(2, 5):
        blocks.append((x, 4, 3, "minecraft:polished_deepslate", {}, None))
    blocks.append((5, 4, 4, "minecraft:polished_deepslate", {}, None))
    blocks.append((5, 3, 4, "fundamentals:alarm_tube", {"lit": "false"}, None))
    # facing south: part % 3 == 0 stands east of the controller, == 2 west
    for part in range(9):
        x = 3 + (1 if part % 3 == 0 else -1 if part % 3 == 2 else 0)
        blocks.append((x, 1 + part // 3, 3, "fundamentals:blast_door", {"facing": "south", "part": str(part), "open": "false"}, None))
    return blocks
