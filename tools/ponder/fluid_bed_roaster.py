from build_ponder import compound, fluid, string, integer

SCENE = "fluid_bed_roaster"
SIZE = (7, 7, 7)

HEADER = "Roasting sulfide concentrate in a fluid-bed roaster"
TEXTS = [
    "Stack Fluid-Bed Roaster blocks into a shaft, up to six tall. The bottom block is the bed, where the concentrate boils like a liquid in the rising air. It needs at least one block over it, the freeboard, where the fines finish burning, or it roasts nothing.",
    "A lit Blaze Burner or Firebox under the bed brings it up to heat. Each sulfide has its own roasting heat: chalcopyrite 600 °C, chalcocite, covellite and bornite 680 °C, pyrite 850 °C, sphalerite 950 °C. A kindled blaze burner reaches 1,000 °C; a smouldering or fading one is too cool.",
    "Pipe air into the bed block. It holds the bed up and burns the sulfur: 250 mB an item, 500 mB for pyrite. Without it the bed slumps and nothing roasts.",
    "Put the concentrate in by hand, funnel or chute, on any block of the shaft. The bed roasts two items a second.",
    "The calcine comes out of the bed block only: zinc oxide from sphalerite, copper calcine from the copper sulfides, hematite from pyrite. Now and then sphalerite also leaves calomel, the mercury it carried.",
    "The sulfur dioxide is drawn off the top block, 125 mB an item and 250 mB for pyrite. Send it to an acid plant. If the gas or the calcine is not taken away, the roaster stops when it is full.",
    "Once the sulfide is burning, its own heat holds the bed near 1,000 °C with no fuel, as a real zinc roaster runs on its feed's sulfur. Starve it and it cools until nothing in it will roast.",
    "Goggles on any block show the bed's heat, the air and gas it holds, the feed and calcine, and warn when the bed has no freeboard.",
]


def tank(id, amount):
    return compound({"Fluid": compound({"id": string(id), "amount": integer(amount)})})


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(7) for z in range(7)]
    blocks.append((3, 1, 3, "create:blaze_burner", {"blaze": "kindled", "facing": "north"}, None))
    for y, part in ((2, "bottom"), (3, "middle"), (4, "top")):
        blocks.append((3, y, 3, "fundamentals:fluid_bed_roaster", {"part": part}, None))
    pipe = {d: "false" for d in ("north", "south", "east", "west", "up", "down")}
    blocks += [(1, 1, 3, "create:fluid_tank", {}, tank("tfmg:air", 4000)),
               (1, 2, 3, "create:fluid_pipe", {**pipe, "down": "true", "east": "true"}, None),
               (2, 2, 3, "create:mechanical_pump", {"facing": "east"}, None),
               (4, 2, 3, "create:andesite_funnel", {"facing": "east", "extracting": "true", "powered": "false"}, None),
               (3, 5, 3, "create:mechanical_pump", {"facing": "up"}, None),
               (3, 6, 3, "create:fluid_tank", {}, fluid("sulfur_dioxide", 2000))]
    return blocks
