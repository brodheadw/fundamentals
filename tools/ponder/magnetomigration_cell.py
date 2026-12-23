from build_ponder import compound, string, integer

SCENE = "magnetomigration_cell"
SIZE = (8, 4, 7)

HEADER = "Parting rare earths by their magnetism"
TEXTS = [
    "Magnetomigration cells placed end to end, all facing the same way, are one line, a pass to each cell. A cut needs a set number: two for yttrium from the late heavies, three for samarium from europium and gadolinium, four for ytterbium from lutetium, seven for lanthanum from cerium.",
    "The magnets' field gradient draws the strongly paramagnetic ions through the liquor toward them and leaves the weak ones behind. The line needs no shaft, no organic and no acid.",
    "Pipe the liquor into the back of the first cell. Only a cut whose two products sort by moment can go magnetic: didymium, and the other cuts whose halves are alike, stall the line and are solvent extraction's alone.",
    "At 20 °C the line parts 50 mB every five seconds. The last cell sends what the magnets drew out of its right side and the rest out of its left: here 35 mB of europium-gadolinium liquor and 15 mB of samarium liquor a batch, the battery's products in the battery's proportion.",
    "Pump both products away. When either outlet of the last cell has no room for another batch, the line stops.",
    "Cold helps. A paramagnetic ion follows Curie's law, so the colder the liquor the harder the magnets draw. The head cell reads the temperature where it stands, and at 80 °C a batch takes a fifth longer than at 20.",
    "Goggles on any cell give the line's length, how many passes the cut wants, the temperature and how long a batch takes, the feed, and what each outlet holds.",
]


def fluid_tank(fluid_id, amount):
    content = compound({"Fluid": compound({"id": string(fluid_id), "amount": integer(amount)})}) if amount else compound({})
    return compound({"Size": integer(1), "Height": integer(1), "Window": (1, 1), "TankContent": content})


def blocks():
    blocks = []
    for x in range(8):
        for z in range(7):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in range(3, 6):
        nbt = compound({"feed": compound({"id": string("fundamentals:samarium_europium_gadolinium_liquor"), "amount": integer(500)})}) if x == 3 else None
        blocks.append((x, 1, 3, "fundamentals:magnetomigration_cell", {"facing": "east"}, nbt))
    blocks += [(1, 1, 3, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid_tank("fundamentals:samarium_europium_gadolinium_liquor", 8000)),
               (2, 1, 3, "tfmg:plastic_mechanical_pump", {"facing": "east"}, None),
               (5, 1, 4, "tfmg:plastic_mechanical_pump", {"facing": "south"}, None), (5, 1, 5, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid_tank(None, 0)),
               (5, 1, 2, "tfmg:plastic_mechanical_pump", {"facing": "north"}, None), (5, 1, 1, "fundamentals:plastic_fluid_tank", {"color": "none"}, fluid_tank(None, 0))]
    return blocks
