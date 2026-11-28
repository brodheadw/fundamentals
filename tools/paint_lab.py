#!/usr/bin/env python3
"""The mountain laboratory of 0.35: the Fortin barometer, the dip needle, the gravimeter and the transit telescope, the copper
mesh of a Faraday cage, and steel wool, their textures and models.

The instruments are cased as the bench instruments of 0.34 are, in the ground station's enamelled steel with cream panels, and in
brass. A front or a top is painted as seen face on, a texture pixel to a model pixel, so each element's own face finds its part."""
import math

from common import TEXTURES, ASSETS
from paint_weather import box, face, paint, write
import paint_weather

PALETTE = {
    ".": None,
    # the case's enamel, as the ground station's, and the cream panel of the 0.34 instruments
    "P": (118, 132, 140), "m": (84, 96, 104), "z": (46, 54, 60), "o": (28, 28, 34),
    "F": (214, 208, 190), "f": (186, 180, 162), "k": (40, 40, 44), "w": (240, 240, 232),
    # brass, its highlight and its shadow; the silvered brass of a barometer's scale
    "B": (238, 200, 104), "b": (176, 128, 52), "d": (124, 86, 34), "s": (214, 214, 206), "S": (172, 172, 166),
    # mahogany
    "W": (122, 60, 38), "V": (98, 46, 30), "U": (78, 36, 24),
    # glass, dark and with a sheen; mercury
    "q": (20, 26, 30), "Q": (60, 76, 84), "g": (168, 196, 204), "H": (236, 240, 244), "h": (176, 182, 190), "e": (120, 126, 136),
    # the needle: red-painted north, blued steel south
    "R": (200, 40, 32), "r": (150, 28, 24), "N": (44, 56, 92), "n": (30, 38, 66),
    # copper, as vanilla's copper block
    "C": (227, 130, 108), "c": (200, 116, 86), "x": (178, 98, 71), "X": (144, 73, 49),
    # steel wool's fibres
    "t": (104, 108, 116), "T": (172, 176, 184), "Y": (222, 226, 232),
}
paint_weather.PALETTE.update(PALETTE)


def fill(ch, rows=16):
    return [ch * 16 for _ in range(rows)]


def put(rows, x, y, text):
    """Writes a run of pixels into a painted texture."""
    row = rows[y]
    rows[y] = row[:x] + text + row[x + len(text):]


# ---- the Fortin barometer -------------------------------------------------------------------------------------------------------

def fortin_front():
    """Face on, the wall model's north faces: the mahogany board, and on it the brass case of the tube from just under the cap
    (row 1) to the cistern, slotted over rows 2-7 to show the column's head, with a silvered scale either side of the slot."""
    rows = list(MAHOGANY)
    put(rows, 6, 1, "bBBb")
    for y in range(2, 8):
        put(rows, 6, y, ("S" if y % 2 else "s") + "qQ" + ("S" if y % 2 else "s"))
    for y in range(8, 14):
        put(rows, 6, y, "bBBd" if y % 3 else "dbbd")
    return rows


MAHOGANY = ["".join("WVWWWUWW"[(x * 5 + y * 3 + (x * y) % 3) % 8] for x in range(16)) for y in range(16)]

# The cistern's glass, banded in brass, with the mercury standing in it: the same rows whatever face samples them.
CISTERN = fill("B", 12) + ["bBBBBBBBBBBBBBBb", "gHgggggggggggHgg", "hhHhhhhhhhhhhHhh", "dbbbbbbbbbbbbbbd"]
MERCURY = ["hHhhhhhHhhhhhhhH" if r % 4 == 0 else "hhhHhhhhhhHhhhhh" for r in range(16)]


def fortin(standing=False, mercury=False):
    """A Fortin barometer facing north: a mahogany board against the wall, on it the brass case of the tube with its cap, its
    vernier's knob and the glass cistern at its foot. Standing, it is brought forward onto a weighted foot with a strut behind."""
    dz = -6 if standing else 0
    shift = lambda lo, hi: ([lo[0], lo[1], lo[2] + dz], [hi[0], hi[1], hi[2] + dz])
    def part(lo, hi, texture, north=None):
        b = box(*shift(lo, hi), texture)
        if north:
            b["faces"]["north"] = face(north)
        return b
    cistern = part([6, 0, 12], [10, 4, 15], "#cistern")
    cistern["faces"]["up"] = face("#brass")
    cistern["faces"]["down"] = face("#brass")
    parts = [part([5, 0, 15], [11, 16, 16], "#front"), part([6, 2, 13], [10, 15, 15], "#brass", "#front"), cistern,
             trim(part([7, 15, 13.5], [9, 16, 14.5], "#brass")), trim(part([10, 11, 13.5], [11, 12, 14.5], "#brass")),
             trim(part([6.5, 14, 14.5], [9.5, 15, 15], "#brass"))]
    if standing:
        parts += [box([3, 0, 5], [13, 1, 12], "#wood"), box([7, 1, 10], [9, 9, 11], "#wood")]
    if mercury:
        parts += fortin_mercury(dz, head=5)
    return parts


def fortin_mercury(dz=0, head=1):
    """The head of the column, a pixel high: the renderer raises it to the reading."""
    part = box([7.25, 8, 12.9 + dz], [8.75, 8 + head, 13.1 + dz], "#mercury")
    del part["faces"]["south"], part["faces"]["down"]
    return [part]


def trim(part):
    """A small brass fitting takes the plain middle of the brass texture, not its bevelled rim."""
    for f in part["faces"].values():
        f["uv"] = [6, 6, 8, 8]
    return part


# ---- the dip needle -------------------------------------------------------------------------------------------------------------

def disc(radius, y0, y1, texture, inner=0.0, cx=8, cz=8):
    """A round disc or ring lying level, built a row of pixels at a time."""
    def half(r, dz):
        return math.floor(math.sqrt(max(0.0, r * r - dz * dz)) + 0.25)
    parts = []
    for z in range(-radius, radius):
        dz = z + 0.5
        o = half(radius, dz)
        i = half(inner, dz) if abs(dz) < inner else 0
        spans = [(-o, o)] if i == 0 else [(-o, -i), (i, o)]
        for x0, x1 in spans:
            if x1 > x0:
                parts.append(box([cx + x0, y0, cz + z], [cx + x1, y1, cz + z + 1], texture))
    return parts


def card():
    """The compass card, seen from above with north at the top: a cream card, its rim inked, a red north mark and the cardinal
    points ticked."""
    rows = fill("F")
    for z in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, z + 0.5 - 8)
            if 4.2 < d < 5.0:
                put(rows, x, z, "k")
    for x, z in ((8, 4), (7, 4)):
        put(rows, x, z, "R")
    put(rows, 7, 3, "RR")
    for x, z in ((7, 12), (8, 12), (12, 7), (12, 8), (3, 7), (3, 8)):
        put(rows, x, z, "k")
    return rows


NEEDLE = fill("R", 8) + fill("N", 8)


def dip_needle():
    """A Swedish mine compass set on its board: a mahogany plinth, a brass bowl, and the card at its bottom."""
    return ([box([2, 0, 2], [14, 1, 14], "#wood")] + disc(6, 1, 4, "#brass", inner=5) + disc(5, 1, 1.5, "#card")
            + [box([7.5, 1.5, 7.5], [8.5, 3, 8.5], "#brass")])


def needle():
    """The needle on its pivot, north end toward negative z, and its jewelled cap; the renderer turns and dips it."""
    return [box([7.5, 3, 4], [8.5, 3.5, 12], "#needle"), box([7.25, 3.5, 7.25], [8.75, 4, 8.75], "#brass")]


# ---- the gravimeter -------------------------------------------------------------------------------------------------------------

def gravimeter_top():
    """The top panel seen from above, north at the top: the counter's window of white figures, the nulling dial's skirt, and two
    bubble levels at right angles, set in cream on the enamel case."""
    rows = fill("P")
    for z in range(4, 12):
        put(rows, 4, z, "m" + "F" * 6 + "m")
    put(rows, 4, 4, "mmmmmmmm")
    put(rows, 4, 11, "mmmmmmmm")
    put(rows, 5, 5, "kwkwk")
    put(rows, 5, 6, "kkkkk")
    put(rows, 10, 6, "g")
    put(rows, 10, 7, "H")
    put(rows, 9, 10, "gH")
    return rows


def gravimeter_front():
    """The case's front, face on: enamel with a cream maker's plate, and the beam lock's knob below it to one side."""
    rows = fill("P")
    for y in (5, 13):
        put(rows, 4, y, "mmmmmmmm")
    put(rows, 5, 7, "FFFFFF")
    put(rows, 5, 8, "FeeeeF")
    put(rows, 5, 9, "ffffff")
    put(rows, 10, 11, "B")
    return rows


def gravimeter():
    """A spring gravimeter on its levelling dish: three brass footscrews under a black dish, the meter's case, and on its top the
    nulling dial and the reading microscope's eyepiece."""
    feet = [box([7.5, 0, 2.5], [8.5, 1, 3.5], "#brass"), box([3, 0, 10.5], [4, 1, 11.5], "#brass"), box([12, 0, 10.5], [13, 1, 11.5], "#brass")]
    case = box([4, 2, 4], [12, 11, 12], "#case")
    case["faces"]["north"] = face("#front")
    case["faces"]["up"] = face("#top")
    return (feet + disc(6, 1, 2, "#dish") + [case, box([5.5, 11, 8], [8.5, 12, 11], "#brass"), box([6, 12, 8.5], [8, 12.5, 10.5], "#brass"),
                                             box([9, 11, 4.5], [10.5, 13.5, 6], "#rubber")])


# ---- the transit telescope ------------------------------------------------------------------------------------------------------

# the tube's axis lifted 22.5° toward the north, about its trunnions on the fork
TILT = {"angle": 22.5, "axis": "x", "origin": [8, 13, 8]}
TUBE = ["fFFFFFFFFFFFFFFf" if r in (0, 15) else "FFFFFFFFFFFFFFFF" if r % 5 else "FwFFFFFFFFFFFFFF" for r in range(16)]
LENS = fill("b", 1) + ["bbbbbbbdqQdbbbbb", "bbbbbbbqQqqbbbbb", "bbbbbbbqqqqbbbbb", "bbbbbbbdqqdbbbbb"] + fill("b", 11)


def tilted(lo, hi, texture, ends=None):
    """A part of the tube, turned with it; its long faces, which run past the block, take the whole texture along their length."""
    part = box(lo, hi, texture, TILT)
    for side in ("east", "west", "up", "down"):
        part["faces"][side] = face(texture, [0, 0, 16, 16])
    if ends:
        part["faces"]["north"] = face(ends)
    return part


def telescope():
    """A transit telescope facing north: a masonry pier on its footing, the brass fork on the pier's cap, and between the fork's
    arms the long cream tube, its objective in a brass cell and dew cap at the north end, the eyepiece and its focuser at the
    south, with a setting circle on the east trunnion."""
    pier = [box([3, 0, 3], [13, 1, 13], "#pier"), box([5, 1, 5], [11, 9, 11], "#pier"), box([4.5, 9, 4.5], [11.5, 10, 11.5], "#pier")]
    fork = [box([5, 10, 6.5], [11, 11, 9.5], "#brass"), box([4.5, 10, 7], [5.5, 14, 9], "#brass"), box([10.5, 10, 7], [11.5, 14, 9], "#brass"),
            box([11.5, 11, 6], [12.5, 15, 10], "#brass")]
    tube = [tilted([6.5, 11.5, -5], [9.5, 14.5, 17], "#tube"),
            tilted([6.25, 11.25, -6.5], [9.75, 14.75, -4], "#brass", ends="#lens"),
            tilted([7, 12, 17], [9, 14, 18], "#brass"),
            tilted([7.5, 12.5, 18], [8.5, 13.5, 19.5], "#rubber")]
    return pier + fork + tube


# ---- the Faraday cage's mesh, and steel wool --------------------------------------------------------------------------------------

def mesh():
    """A fine woven copper mesh: a wire every other pixel each way, the holes open, the crossings shaded over and under."""
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            if x % 2 and y % 2:
                row += "."
            elif x % 2 == 0 and y % 2 == 0:
                row += "cC"[(x + y) // 2 % 2]
            elif x % 2 == 0:
                row += "cx"[(x // 2 + (y + 1) // 2) % 2]
            else:
                row += "Cc"[((x + 1) // 2 + y // 2) % 2]
        rows.append(row)
    return rows


MESH_EDGE = fill("c")

STEEL_WOOL = [
    "................",
    "................",
    ".....tTtTTt.....",
    "...tTYTtTtTTt...",
    "..tTtTYtTTtYTt..",
    ".tTTtTtTYtTtTTt.",
    ".TtYTtTTtTtYTtT.",
    "tTtTTtYTtTTtTYtt",
    "tTYtTtTtTYtTtTTt",
    ".tTtTYTtTtTTYtT.",
    ".tTTtTtTYTtTtTt.",
    "..ttTtTTtTtYtt..",
    "...ttTtYTtTtt...",
    ".....ttTtTtt....",
    "................",
    "................",
]

CASE = "fundamentals:block/ground_station_side"
BRASS = "create:block/brass_block"
WOOD = "minecraft:block/dark_oak_planks"
RUBBER = "minecraft:block/black_concrete"
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def facing_variants(model, extra=""):
    return {f"facing={facing}{extra}": {"model": model, **({"y": y} if y else {})} for facing, y in FACINGS}


def main():
    blocks = TEXTURES / "block"
    paint(fortin_front()).save(blocks / "fortin_barometer_front.png")
    paint(MAHOGANY).save(blocks / "fortin_barometer_wood.png")
    paint(CISTERN).save(blocks / "fortin_barometer_cistern.png")
    paint(MERCURY).save(blocks / "fortin_barometer_mercury.png")
    paint(card()).save(blocks / "dip_needle_card.png")
    paint(NEEDLE).save(blocks / "dip_needle_needle.png")
    paint(gravimeter_top()).save(blocks / "gravimeter_top.png")
    paint(gravimeter_front()).save(blocks / "gravimeter_front.png")
    paint(TUBE).save(blocks / "telescope_tube.png")
    paint(LENS).save(blocks / "telescope_lens.png")
    paint(mesh()).save(blocks / "copper_mesh.png")
    paint(MESH_EDGE).save(blocks / "copper_mesh_pane_top.png")
    paint(STEEL_WOOL).save(TEXTURES / "item/steel_wool.png")

    models, items, states = ASSETS / "models/block", ASSETS / "models/item", ASSETS / "blockstates"
    fortin_textures = {"wood": "fundamentals:block/fortin_barometer_wood",
                       "front": "fundamentals:block/fortin_barometer_front", "brass": BRASS, "cistern": "fundamentals:block/fortin_barometer_cistern",
                       "mercury": "fundamentals:block/fortin_barometer_mercury", "particle": BRASS}
    write(models / "fortin_barometer.json", {"parent": "minecraft:block/block", "textures": fortin_textures, "elements": fortin()})
    write(models / "fortin_barometer_standing.json", {"parent": "minecraft:block/block", "textures": fortin_textures, "elements": fortin(True)})
    write(models / "fortin_barometer_mercury.json", {"textures": fortin_textures, "elements": fortin_mercury()})
    write(items / "fortin_barometer.json", {"parent": "minecraft:block/block", "textures": fortin_textures, "elements": fortin(mercury=True)})
    write(states / "fortin_barometer.json", {"variants": {
        **facing_variants("fundamentals:block/fortin_barometer", ",standing=false"),
        **facing_variants("fundamentals:block/fortin_barometer_standing", ",standing=true"),
        **{f"facing={f},standing={s}": {"model": "fundamentals:block/fortin_barometer"} for f in ("up", "down") for s in ("false", "true")}}})

    needle_textures = {"wood": WOOD, "brass": BRASS, "card": "fundamentals:block/dip_needle_card", "needle": "fundamentals:block/dip_needle_needle",
                       "particle": BRASS}
    write(models / "dip_needle.json", {"parent": "minecraft:block/block", "textures": needle_textures, "elements": dip_needle()})
    write(models / "dip_needle_needle.json", {"textures": needle_textures, "elements": needle()})
    write(items / "dip_needle.json", {"parent": "minecraft:block/block", "textures": needle_textures, "elements": dip_needle() + needle()})

    grav_textures = {"case": CASE, "front": "fundamentals:block/gravimeter_front", "top": "fundamentals:block/gravimeter_top", "brass": BRASS,
                     "dish": RUBBER, "rubber": RUBBER, "particle": CASE}
    gravimeter_model = {"parent": "minecraft:block/block", "textures": grav_textures, "elements": gravimeter()}
    write(models / "gravimeter.json", gravimeter_model)
    write(items / "gravimeter.json", gravimeter_model)

    scope_textures = {"pier": "minecraft:block/smooth_stone", "brass": BRASS, "tube": "fundamentals:block/telescope_tube", "lens": "fundamentals:block/telescope_lens",
                      "rubber": RUBBER, "particle": CASE}
    scope_model = {"parent": "minecraft:block/block", "textures": scope_textures, "elements": telescope(),
                   "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -1, 0], "scale": [0.55, 0.55, 0.55]}}}
    write(models / "transit_telescope.json", scope_model)
    write(items / "transit_telescope.json", scope_model)

    for name in ("dip_needle", "gravimeter", "transit_telescope"):
        write(states / f"{name}.json", {"variants": {**facing_variants(f"fundamentals:block/{name}"),
                                                       **{f"facing={f}": {"model": f"fundamentals:block/{name}"} for f in ("up", "down")}}})

    write(models / "copper_mesh.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout",
                                        "textures": {"all": "fundamentals:block/copper_mesh"}})
    write(items / "copper_mesh.json", {"parent": "fundamentals:block/copper_mesh"})
    write(states / "copper_mesh.json", {"variants": {"": {"model": "fundamentals:block/copper_mesh"}}})
    pane_textures = {"pane": "fundamentals:block/copper_mesh", "edge": "fundamentals:block/copper_mesh_pane_top"}
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        write(models / f"copper_mesh_pane_{part}.json", {"parent": f"minecraft:block/template_glass_pane_{part}", "render_type": "minecraft:cutout",
                                                         "textures": pane_textures})
    write(items / "copper_mesh_pane.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "fundamentals:block/copper_mesh"}})
    m = lambda part: f"fundamentals:block/copper_mesh_pane_{part}"
    write(states / "copper_mesh_pane.json", {"multipart": [
        {"apply": {"model": m("post")}},
        {"when": {"north": "true"}, "apply": {"model": m("side")}}, {"when": {"east": "true"}, "apply": {"model": m("side"), "y": 90}},
        {"when": {"south": "true"}, "apply": {"model": m("side_alt")}}, {"when": {"west": "true"}, "apply": {"model": m("side_alt"), "y": 90}},
        {"when": {"north": "false"}, "apply": {"model": m("noside")}}, {"when": {"east": "false"}, "apply": {"model": m("noside_alt")}},
        {"when": {"south": "false"}, "apply": {"model": m("noside_alt"), "y": 90}}, {"when": {"west": "false"}, "apply": {"model": m("noside"), "y": 270}}]})

    write(items / "steel_wool.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": "fundamentals:item/steel_wool"}})
    print("painted the Fortin barometer, the dip needle, the gravimeter, the transit telescope, the copper mesh and steel wool")


if __name__ == "__main__":
    main()
