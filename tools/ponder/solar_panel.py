SCENE = "solar_panel"
SIZE = (5, 3, 5)

HEADER = "Making power from sunlight"
TEXTS = [
    "A panel rack is the frame. Right-click it with a photovoltaic panel to mount the panel; the panel faces the way the rack does.",
    "Each panel is a source on The Factory's grid at 120 V. It makes up to 200 W in full sun, following the sky light on the block above it: less at dawn and dusk and under rain, nothing at night.",
    "It needs open sky straight above it. Shade it with any block and it makes nothing.",
    "Electric blocks that touch share a network. Panels against a cell bank charge it by day, and the bank carries the load after dark. A source only charges a store holding fewer volts than it pushes, so 120 V panels can never charge a bank two layers high.",
    "Goggles on a panel show the sunlight it gets out of fifteen and the watts it is making.",
]


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(5) for z in range(5)]
    blocks += [(x, 1, 2, "fundamentals:panel_rack", {"facing": "south"}, None) for x in (1, 2, 3)]
    blocks += [(3, 2, 2, "minecraft:stone", {}, None),
               (2, 1, 3, "fundamentals:lfp_cell_bank", {}, None)]
    return blocks
