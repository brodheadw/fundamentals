from build_ponder import compound, fluid, string, integer

SCENE = "acid_plant"
SIZE = (9, 7, 7)

HEADER = "Making the roaster gas into sulfuric acid"
TEXTS = [
    "Stack Catalyst Beds over a burner to build the converter, and load each bed with one charge of vanadium pentoxide, by hand, funnel or chute.",
    "Each loaded bed takes the gas further: 63 per cent of the dioxide converted with one bed, 88 with two, 95 with three and 97.5 with four. More than four do no more, and what is not converted goes up the stack.",
    "Below 400 °C the catalyst does not strike. A burner under the bottom bed lights the converter; once it is converting, the reaction's own heat keeps it lit.",
    "Pipe the sulfur dioxide and as much air into the top bed. The converter takes 100 mB of each twice a second.",
    "The sulfur trioxide comes out of the bottom bed. Pipe it to an Absorption Tower.",
    "Trioxide is never put into water, which makes a fog of acid no scrubber catches. Strong acid takes it up instead, so prime the tower with 1,000 mB of sulfuric acid before it will work. It keeps that heel and gives up only what it makes.",
    "Then pipe in water. Each 100 mB of trioxide and 100 mB of water makes 100 mB of acid. Every block of the tower takes trioxide, water and acid on any side and gives acid out above the heel.",
    "Goggles on the converter show whether it is lit, how many beds are loaded and how much of a bed's charge is left; a charge is spent after 25,000 mB of gas. On the tower they show whether it is primed.",
]


def tank(id, amount):
    return compound({"Fluid": compound({"id": string(id), "amount": integer(amount)})})


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(9) for z in range(7)]
    blocks.append((2, 1, 3, "create:blaze_burner", {"blaze": "kindled", "facing": "north"}, None))
    for y, part in ((2, "bottom"), (3, "middle"), (4, "top")):
        blocks.append((2, y, 3, "fundamentals:catalyst_bed", {"part": part}, None))
    pipe = {d: "false" for d in ("north", "south", "east", "west", "up", "down")}
    blocks += [(2, 5, 3, "create:mechanical_pump", {"facing": "down"}, None),
               (2, 6, 3, "create:fluid_tank", {}, fluid("sulfur_dioxide", 4000)),
               (0, 1, 3, "create:fluid_tank", {}, tank("tfmg:air", 4000)),
               (0, 2, 3, "create:fluid_pipe", {**pipe, "up": "true", "down": "true"}, None),
               (0, 3, 3, "create:fluid_pipe", {**pipe, "up": "true", "down": "true"}, None),
               (0, 4, 3, "create:fluid_pipe", {**pipe, "down": "true", "east": "true"}, None),
               (1, 4, 3, "create:mechanical_pump", {"facing": "east"}, None),
               (3, 2, 3, "create:mechanical_pump", {"facing": "east"}, None),
               (4, 1, 3, "fundamentals:absorption_tower", {"part": "bottom"}, None),
               (4, 2, 3, "fundamentals:absorption_tower", {"part": "top"}, None),
               (5, 1, 3, "create:mechanical_pump", {"facing": "west"}, None),
               (6, 1, 3, "create:fluid_tank", {}, tank("minecraft:water", 4000)),
               (4, 1, 4, "create:mechanical_pump", {"facing": "south"}, None),
               (4, 1, 5, "create:fluid_tank", {}, tank("tfmg:sulfuric_acid", 2000))]
    return blocks
