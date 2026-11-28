#!/usr/bin/env python3
"""The subsurface instruments of 0.37: the ground-penetrating radar, the muon telescope and its scintillator and photomultiplier,
the geophone and the field seismograph, the holotable, and the survey record, their textures and models.

A front or a top is painted as seen face on, a texture pixel to a model pixel, so each element's own face finds its part. The
muon telescope's picture, the seismograph's traces and the holotable's hologram are drawn over these as the blocks render."""
from common import TEXTURES, ASSETS
from paint_weather import box, face, paint, write
import paint_weather

PALETTE = {
    ".": None,
    # the case's enamel, as the ground station's, and black
    "P": (118, 132, 140), "m": (84, 96, 104), "z": (46, 54, 60), "o": (24, 24, 28), "k": (40, 40, 44), "w": (240, 240, 232),
    # survey orange, as field gear is painted, its shadow and highlight
    "O": (236, 120, 28), "n": (184, 84, 18), "N": (252, 170, 80),
    # aluminium, anodised; the black wrap of a scintillator
    "A": (196, 200, 206), "a": (150, 156, 164), "s": (112, 118, 126), "q": (30, 30, 36), "Q": (52, 52, 60),
    # a display's dark glass; phosphor green; the seismograph's paper-white screen
    "g": (12, 16, 20), "G": (60, 200, 90), "F": (232, 228, 212), "f": (196, 190, 172),
    # clear scintillator plastic and its blue glow; a photocathode's bialkali bronze; glass
    "C": (196, 214, 255), "c": (140, 160, 240), "V": (110, 120, 230), "B": (176, 120, 60), "b": (120, 80, 40),
    "H": (226, 236, 244), "h": (170, 186, 200),
    # the holotable's gunmetal, its emitters' cyan, and their dark glass
    "T": (58, 62, 70), "t": (40, 43, 50), "u": (78, 84, 94), "E": (120, 240, 255), "e": (40, 150, 190), "x": (14, 22, 30),
    # paper, and a section's colours
    "L": (238, 232, 214), "l": (204, 196, 172), "Y": (150, 90, 20), "R": (226, 82, 40), "K": (70, 110, 220),
}
paint_weather.PALETTE.update(PALETTE)


def fill(ch, rows=16):
    return [ch * 16 for _ in range(rows)]


def put(rows, x, y, text):
    row = rows[y]
    rows[y] = row[:x] + text + row[x + len(text):]


# ---- item sprites -----------------------------------------------------------------------------------------------------------

# A hand-held radar seen from the side: an orange body on its antenna skid, a loop handle over it, the screen showing an echo.
GROUND_RADAR = [
    "................",
    "....kkkkkkkk....",
    "...k........k...",
    "...k........k...",
    "..kOOOOOOOOOOk..",
    ".kONNNNNNNNNNOk.",
    ".kOggggggggnOOk.",
    ".kOgGgggGggnOOk.",
    ".kOggGgGgGgnOOk.",
    ".kOgggGgggggnOk.",
    ".kOnnnnnnnnnnOk.",
    ".kOOOOOOOOOOOOk.",
    ".kmmmmmmmmmmmmk.",
    ".kzzzzzzzzzzzzk.",
    "..kkkkkkkkkkkk..",
    "................",
]

# A slab of clear plastic scintillator, seen at an angle, its edges glowing blue as it carries its light to them.
SCINTILLATOR = [
    "................",
    "................",
    "................",
    "........ccccc...",
    ".....cccCCCCCc..",
    "..cccCCCCCCHCc..",
    ".cCCCCCCCHHCCc..",
    ".cCCCCCHHCCCVc..",
    ".cCCCCHCCCCCVc..",
    ".cCCCCCCCCVVc...",
    ".cCCCCCCVVcc....",
    ".cVVVVVVcc......",
    "..cccccc........",
    "................",
    "................",
    "................",
]

# A photomultiplier lying corner to corner: the domed glass envelope with its bronze photocathode, the dynode stack inside,
# and the black base with its pins.
PHOTOMULTIPLIER = [
    "..........hhhh..",
    ".........hBBBBh.",
    "........hBbbbBBh",
    ".......hHBbbbbBh",
    "......hHhBbbbBh.",
    ".....hHhsaBBBh..",
    "....hHhsasaHh...",
    "...hHhsasasHh...",
    "..hHhsasashh....",
    "..khhasashh.....",
    ".kqkhhshh.......",
    ".kqqqkhh........",
    "kqqqqqk.........",
    "aqqqqk..........",
    ".aqqk...........",
    "a.a.............",
]

# A survey record: a printed sheet with a section in colour across it, the oil pocket amber and a cave blue.
SURVEY_RECORD = [
    "................",
    "..llllllllllll..",
    ".lLLLLLLLLLLLLl.",
    ".lLkkkLkkLLLLLl.",
    ".lLLLLLLLLLLLLl.",
    ".lfffffffffffLl.",
    ".lffffKKfffffLl.",
    ".lfffKKKffYYfLl.",
    ".lfffffffYYYfLl.",
    ".lffRRffffffLLl.",
    ".lfRRRffffffLLl.",
    ".lfffffffffffLl.",
    ".lLLLLLLLLLLLLl.",
    ".lLkkLkkkLkLLLl.",
    "..llllllllllll..",
    "................",
]

# ---- block textures ---------------------------------------------------------------------------------------------------------

# brushed aluminium, its grain running along
ALUMINIUM = ["A" * 16 if y % 5 else "AAAAAAAaAAAAAAAA" for y in range(16)]
# black light-tight wrap over a scintillator plane, its seams taped
WRAP = ["Q" * 16 if y in (0, 15) else "q" * 16 if y % 7 else "qqqqQqqqqqqqQqqq" for y in range(16)]
# the light guide's clear fish-tail and the photomultiplier's metal can
PMT = ["z" * 16] + ["mmPmmmmPmmmmPmmm" if r % 4 else "z" * 16 for r in range(14)] + ["z" * 16]
GUIDE = ["cccccccccccccccc"] + ["cCCCCHCCCCCCHCCc" if r % 3 else "cCCCCCCCHCCCCCCc" for r in range(14)] + ["cccccccccccccccc"]


def muon_top():
    """The electronics box's lid: aluminium with the display's dark glass in it, the picture's edge 2.5 px in."""
    rows = list(ALUMINIUM)
    for y in range(2, 14):
        put(rows, 2, y, "k" * 12 if y in (2, 13) else "k" + "g" * 10 + "k")
    put(rows, 13, 14, "G")
    return rows


def seismograph_lid():
    """The open lid, face on: survey-orange plastic with a black bezel round the paper-white screen the traces are drawn on."""
    rows = fill("O")
    put(rows, 0, 0, "N" * 16)
    for v in range(1, 10):
        put(rows, 1, v, "o" * 14)
    for v in range(2, 9):
        put(rows, 2, v, "F" * 12)
    put(rows, 3, 10, "nnnnnnnnnn")
    return rows


def seismograph_panel():
    """The case's top, face on: a keypad and the lamps of its channels."""
    rows = fill("O")
    put(rows, 0, 0, "N" * 16)
    for v, keys in ((3, "kwkwkwkw"), (5, "kwkwkwkw"), (7, "kwkwkwkw")):
        put(rows, 3, v, keys)
    put(rows, 12, 3, "GG")
    put(rows, 12, 5, "Gk")
    put(rows, 2, 12, "ssssssssssss")
    return rows


SEISMOGRAPH_SIDE = ["N" * 16] + ["O" * 16] * 3 + ["n" * 16] + ["O" * 16] * 2 + ["OOkkkOOOOOOkkkOO", "OkaAakOOOOkaAakO", "OkaAakOOOOkaAakO",
                                                                                "OOkkkOOOOOOkkkOO"] + ["O" * 16] * 3 + ["n" * 16, "z" * 16]
GEOPHONE = ["N" * 16] + ["OOONOOOOOOONOOOO"] * 6 + ["n" * 16] + ["OOONOOOOOOONOOOO"] * 6 + ["n" * 16, "n" * 16]


def holotable_top():
    """The emitter array: dark glass, a lens every four pixels in a lattice that runs on from tile to tile, the light at each."""
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            dx, dy = x % 4, y % 4
            row += "E" if (dx, dy) == (1, 1) else "e" if dx in (1, 2) and dy in (1, 2) else "x"
        rows.append(row)
    return rows


HOLOTABLE_SIDE = ["u" * 16, "E" * 16, "e" * 16, "t" * 16] + ["TTTTTTTtTTTTTTTt" if r % 6 else "t" * 16 for r in range(10)] + ["t" * 16, "o" * 16]


# ---- models -----------------------------------------------------------------------------------------------------------------

def lit(part):
    part["shade"] = False
    part["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return part


def muon_telescope():
    """A muon telescope looking up: two scintillator planes wrapped in black, held a lever arm apart in an aluminium frame, each with
    a light guide and photomultiplier out to one side, and over them the box of coincidence electronics with its display on top."""
    posts = [box([x, 0, z], [x + 1.5, 12, z + 1.5], "#frame") for x in (0.5, 14) for z in (0.5, 14)]
    planes = [box([2, 1, 2], [12, 3, 14], "#wrap"), box([2, 7, 2], [12, 9, 14], "#wrap")]
    # each plane's light guide tapers to its photomultiplier, a dark can with a black base, out at the east side
    tubes = []
    for y in (1, 7):
        tubes += [box([12, y + 0.25, 5], [13, y + 1.75, 11], "#guide"), box([13, y, 6.5], [14, y + 2, 9.5], "#guide"),
                  box([14, y - 0.25, 6.5], [15.5, y + 2.25, 9.5], "#pmt"), box([15.5, y + 0.25, 7], [16, y + 1.75, 9], "#base")]
    rails = [box([0.5, 0, 6], [15.5, 1, 10], "#frame"), box([0.5, 11, 1], [15.5, 12, 2], "#frame"), box([0.5, 11, 14], [15.5, 12, 15], "#frame")]
    electronics = box([1.5, 12, 1.5], [14.5, 14, 14.5], "#frame")
    electronics["faces"]["up"] = face("#top", [1.5, 1.5, 14.5, 14.5])
    return posts + planes + tubes + rails + [electronics, box([11.5, 14, 13], [13, 14.5, 14], "#base")]


def geophone():
    """A geophone: the steel spike driven into the ground, the orange case of its coil, a black cap and the cable's takeout."""
    return [box([7.5, 0, 7.5], [8.5, 1.5, 8.5], "#spike"), box([6, 1.5, 5.5], [10, 5, 10.5], "#case"), box([5.5, 1.5, 6], [10.5, 5, 10], "#case"),
            box([6, 5, 6], [10, 6, 10], "#cap"), box([10.5, 3, 7.5], [12.5, 4, 8.5], "#cap"), box([12.5, 3.25, 7.75], [16, 3.75, 8.25], "#cap")]


def seismograph():
    """A field seismograph facing north: the rugged case with its keypad, the lid stood open behind with the screen in it, a carry
    handle, and the spread's cable plugged into one side."""
    base = box([1, 0, 2], [15, 6, 14], "#side")
    base["faces"]["up"] = face("#panel", [1, 2, 15, 14])
    lid = box([1, 6, 10], [15, 15, 11.5], "#side")
    lid["faces"]["north"] = face("#lid", [1, 1, 15, 10])
    feet = [box([x, 0, z], [x + 2, 0.5, z + 2], "#rubber") for x in (1.5, 12.5) for z in (2.5, 11.5)]
    handle = [box([5, 6, 12], [11, 7, 13], "#rubber"), box([5, 6, 11.5], [6, 7, 12], "#rubber"), box([10, 6, 11.5], [11, 7, 12], "#rubber")]
    cable = [box([15, 2, 6], [16, 4, 8], "#rubber")]
    hinge = [box([1, 5.5, 11.5], [15, 6.5, 12], "#rubber")]
    return [base, lid] + feet + handle + cable + hinge


def holotable():
    """A holotable tile: a gunmetal cabinet the full block across, so that tiles join into one table, under an emitter array."""
    cabinet = box([0, 0, 0], [16, 11, 16], "#side")
    cabinet["faces"]["up"] = face("#side")
    top = lit(box([0, 11, 0], [16, 12, 16], "#top"))
    for side in ("north", "south", "east", "west"):
        top["faces"][side] = face("#side", [0, 1, 16, 2])
    del top["faces"]["down"]
    return [cabinet, top]


FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def main():
    blocks, items = TEXTURES / "block", TEXTURES / "item"
    paint(GROUND_RADAR).save(items / "ground_radar.png")
    paint(SCINTILLATOR).save(items / "plastic_scintillator.png")
    paint(PHOTOMULTIPLIER).save(items / "photomultiplier_tube.png")
    paint(SURVEY_RECORD).save(items / "survey_record.png")
    paint(ALUMINIUM).save(blocks / "muon_telescope_frame.png")
    paint(WRAP).save(blocks / "muon_telescope_wrap.png")
    paint(PMT).save(blocks / "muon_telescope_pmt.png")
    paint(GUIDE).save(blocks / "muon_telescope_guide.png")
    paint(muon_top()).save(blocks / "muon_telescope_top.png")
    paint(seismograph_lid()).save(blocks / "seismograph_lid.png")
    paint(seismograph_panel()).save(blocks / "seismograph_panel.png")
    paint(SEISMOGRAPH_SIDE).save(blocks / "seismograph_side.png")
    paint(GEOPHONE).save(blocks / "geophone_case.png")
    paint(holotable_top()).save(blocks / "holotable_top.png")
    paint(HOLOTABLE_SIDE).save(blocks / "holotable_side.png")

    models, item_models, states = ASSETS / "models/block", ASSETS / "models/item", ASSETS / "blockstates"
    for name in ("ground_radar", "plastic_scintillator", "photomultiplier_tube", "survey_record"):
        write(item_models / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/{name}"}})

    muon = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"frame": "fundamentals:block/muon_telescope_frame", "wrap": "fundamentals:block/muon_telescope_wrap",
                         "guide": "fundamentals:block/muon_telescope_guide", "pmt": "fundamentals:block/muon_telescope_pmt", "base": "minecraft:block/black_concrete", "top": "fundamentals:block/muon_telescope_top",
                         "particle": "fundamentals:block/muon_telescope_frame"},
            "elements": muon_telescope()}
    write(models / "muon_telescope.json", muon)
    write(item_models / "muon_telescope.json", muon)
    # looking level, the planes stand on edge facing the way it looks and the display is on the back
    write(states / "muon_telescope.json", {"variants": {
        "facing=up": {"model": "fundamentals:block/muon_telescope"}, "facing=down": {"model": "fundamentals:block/muon_telescope"},
        **{f"facing={facing}": {"model": "fundamentals:block/muon_telescope", "x": 270, **({"y": y} if y else {})} for facing, y in FACINGS}}})

    phone = {"parent": "minecraft:block/block", "textures": {"case": "fundamentals:block/geophone_case", "cap": "minecraft:block/black_concrete",
                                                             "spike": "minecraft:block/iron_block", "particle": "fundamentals:block/geophone_case"},
             "elements": geophone(), "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 2, 0], "scale": [1.0, 1.0, 1.0]}}}
    write(models / "geophone.json", phone)
    write(item_models / "geophone.json", phone)
    write(states / "geophone.json", {"variants": {"": {"model": "fundamentals:block/geophone"}}})

    recorder = {"parent": "minecraft:block/block", "textures": {"side": "fundamentals:block/seismograph_side", "lid": "fundamentals:block/seismograph_lid",
                                                                "panel": "fundamentals:block/seismograph_panel", "rubber": "minecraft:block/black_concrete",
                                                                "particle": "fundamentals:block/seismograph_side"},
                "elements": seismograph()}
    write(models / "seismograph.json", recorder)
    write(item_models / "seismograph.json", recorder)
    write(states / "seismograph.json", {"variants": {
        **{f"facing={facing}": {"model": "fundamentals:block/seismograph", **({"y": y} if y else {})} for facing, y in FACINGS},
        **{f"facing={f}": {"model": "fundamentals:block/seismograph"} for f in ("up", "down")}}})

    table = {"parent": "minecraft:block/block", "textures": {"side": "fundamentals:block/holotable_side", "top": "fundamentals:block/holotable_top",
                                                             "particle": "fundamentals:block/holotable_side"},
             "elements": holotable()}
    write(models / "holotable.json", table)
    write(item_models / "holotable.json", table)
    write(states / "holotable.json", {"variants": {"": {"model": "fundamentals:block/holotable"}}})
    print("painted the ground radar, the muon telescope, the geophone, the seismograph, the holotable and the survey record")


if __name__ == "__main__":
    main()
