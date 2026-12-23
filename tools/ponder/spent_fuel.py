SCENE = "spent_fuel"
SIZE = (12, 15, 12)

HEADER = "From spent fuel to the repository"
TEXTS = [
    "A fuel assembly is spent after four and a half game days at full power. The reactor discharges it at once as a spent fuel rod into a chest or other store set on the vessel head, or loose on top of the head.",
    "A bismuth ingot in that store takes neutrons as Hanford's slugs did: one turns to irradiated bismuth for each rod burnt.",
    "Spent fuel cools only under water. Drop it into a pool, where it glows Cherenkov blue and does not despawn; after a day it is cooled spent fuel. Out of the water the count waits.",
    "Cooled fuel can be reprocessed by PUREX: dissolved in nitric acid in a heated mixer, it gives back uranium dioxide and high-level waste, and a quarter of the time plutonium dioxide.",
    "The waste is vitrified, melted with borosilicate glass in a superheated mixer. A canister takes four of vitrified waste, or two of cooled spent fuel as it is.",
    "A waste canister irradiates anyone within eight blocks until it is entombed: below y 0, every face against deepslate, tuff or clay.",
]


def blocks():
    pool = {(x, z) for x in range(8, 11) for z in range(10, 12)}
    blocks = []
    for x in range(12):
        for z in range(12):
            if (x, z) in pool:
                blocks.append((x, 0, z, "minecraft:water", {"level": "0"}, None))
            elif (x, z) == (1, 10):
                blocks.append((x, 0, z, "minecraft:deepslate", {"axis": "y"}, None))
            else:
                blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    blocks.append((5, 1, 9, "fundamentals:pressurised_water_reactor", {"facing": "north"}, None))
    blocks.append((3, 11, 5, "minecraft:chest", {"facing": "south", "type": "single", "waterlogged": "false"}, None))
    blocks += [(1, 1, 10, "fundamentals:waste_canister", {}, None),
               (0, 1, 10, "minecraft:tuff", {}, None), (2, 1, 10, "minecraft:clay", {}, None),
               (1, 1, 9, "minecraft:deepslate", {"axis": "y"}, None), (1, 1, 11, "minecraft:cobbled_deepslate", {}, None),
               (1, 2, 10, "minecraft:deepslate", {"axis": "y"}, None)]
    return blocks
