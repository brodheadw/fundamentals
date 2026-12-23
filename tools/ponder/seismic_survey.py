SCENE = "seismic_survey"
SIZE = (9, 3, 9)

HEADER = "Imaging the ground with a seismic survey"
TEXTS = [
    "An exploration seismograph images the ground under a spread of geophones. Plant at least four on solid ground within 24 blocks of it, in a line or a grid; it takes up to 48.",
    "The geophone spacing is the resolution: each cell of the section is one spacing across, from one to eight blocks.",
    "Fire a shot within 16 blocks of a geophone. Any blast will do, a charge or plain TNT. A kilogram of explosive images about 40 blocks down and a bigger shot goes deeper, but never past twice the spread's length.",
    "With no explosives, lay a strike plate by the spread and strike it with a smithing hammer. A blow counts as a tenth of a kilogram: it images about 18 blocks down.",
    "The section shows caves, water and lava, oil, ore and anything built. Deep cells are less sure, the ground under a cave or a fluid pocket is shadowed, and faint ore can be lost in the rock. Goggles count what the last shot found.",
    "Use paper on the seismograph to print the section as a Survey Record. Paper on a muon telescope prints its picture the same way.",
    "Holotable tiles set side by side make one table if they fill a rectangle, up to nine a side. Use a Survey Record on it and the survey floats over the table, scaled to fit.",
    "With an empty hand, the top steps a cut through the hologram and a side turns it an eighth. Sneak to take the record back.",
]


def blocks():
    blocks = []
    for x in range(9):
        for z in range(9):
            blocks.append((x, 0, z, "minecraft:white_concrete", {}, None))
    for x in (0, 2, 4, 6, 8):
        blocks.append((x, 1, 4, "fundamentals:geophone", {}, None))
    blocks += [(7, 1, 7, "fundamentals:seismograph", {"facing": "south"}, None),
               (4, 1, 2, "fundamentals:strike_plate", {}, None),
               (6, 1, 1, "fundamentals:dynamite", {"facing": "up"}, None)]
    for x in range(3):
        for z in (7, 8):
            blocks.append((x, 1, z, "fundamentals:holotable", {}, None))
    return blocks
