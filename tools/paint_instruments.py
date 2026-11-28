#!/usr/bin/env python3
"""The bench instruments of 0.34: the arc spectrometer and the oscilloscope, their textures and models, and the assay slip.

Both are cased in the ground station's enamelled steel. Each front is painted as seen face on, a texture pixel to a model pixel."""
from common import TEXTURES, ASSETS
from paint_weather import box, face, paint, write
import paint_weather

PALETTE = {
    ".": None,
    # the case's enamel, as the ground station's
    "P": (118, 132, 140), "m": (84, 96, 104), "z": (46, 54, 60), "c": (168, 178, 184), "o": (28, 28, 34),
    # a cream front panel, black screen-printed legends, a white legend
    "F": (214, 208, 190), "f": (186, 180, 162), "k": (40, 40, 44), "w": (240, 240, 232),
    # the tube's face: black glass with a green cast; a phosphor-green readout
    "q": (8, 18, 12), "Q": (14, 30, 20), "g": (60, 200, 90), "G": (150, 255, 160),
    # lamps
    "R": (226, 58, 46), "A": (240, 170, 44),
    # brass BNC sockets and trim
    "B": (238, 200, 104), "b": (176, 128, 52),
    # graphite: dull, near black, a little grey sheen
    "x": (44, 44, 48), "X": (70, 70, 76), "y": (98, 98, 104),
    # the arc's light: white at the core, violet at the edge (nitrogen's bands), and paper
    "H": (255, 255, 255), "V": (214, 190, 255), "v": (160, 120, 240),
    "L": (240, 236, 222), "l": (200, 194, 176), "e": (120, 116, 104),
}
paint_weather.PALETTE.update(PALETTE)

# The oscilloscope's front, face on: the body spans columns 1-14 and rows 4-14; its tube on the left in a hood, ranging knobs on
# the right, two BNC inputs at the foot. The trace is drawn over the tube's face as the block renders.
OSCILLOSCOPE_FRONT = [
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFFFFFFFF",
    "FffffffffffffffF",
    "FkkkkkkkkkkffffF",
    "FkqQqqQqqQkfffwF",
    "FkQqqqqqqqkffffF",
    "FkqqqqqqqqkffffF",
    "FkQqqqqqqqkfffwF",
    "FkqqqqqqqqkffffF",
    "FkqqqqqqqqkffffF",
    "FkqQqqQqqQkffffF",
    "FkkkkkkkkkkfkfkF",
    "FfAfRffffffffffF",
    "FFFFFFFFFFFFFFFF",
]

KNOB = [
    "oooooooooooooooo",
    "oxxxxxxxxxxxxxxo",
    "oxXXXXXwwXXXXXxo",
    "oxXyyyywwyyyyXxo",
    "oxXyyyywwyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXyyyyyyyyyyXxo",
    "oxXXXXXXXXXXXXxo",
    "oxxxxxxxxxxxxxxo",
    "oooooooooooooooo",
]

# The spectrometer's front, face on: the arc stand on the left above (rows 1-8), the spectrograph's readout on the right, and the
# cabinet below with its printer's slot, the arc's switch and lamps, and two drawers of graphite electrodes.
SPECTROMETER_FRONT = [
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFFFFFFFF",
    "FFFFFFFFFkkkkkkk",
    "FFFFFFFFFkqgGgqk",
    "FFFFFFFFFkqgqgqk",
    "FFFFFFFFFkqGgGqk",
    "FFFFFFFFFkkkkkkk",
    "ffffffffffffffff",
    "FkkkkkkkFFFRFAFF",
    "FkllllkkFFFFFFFF",
    "FFFFFFFFFFwFFwFF",
    "FmmmmmmFFmmmmmmF",
    "FmcbbcmFFmcbbcmF",
    "FmmmmmmFFmmmmmmF",
    "ffffffffffffffff",
]

GRAPHITE = ["xXxxyxXxxxXxyxxX" if r % 3 else "XxxyxxXxXxxxxXyx" for r in range(16)]
ARC = ["vVVVVVVVVVVVVVVv", *["VHHHHHHHHHHHHHHV"] * 14, "vVVVVVVVVVVVVVVv"]

ASSAY_SLIP = [
    "................",
    "...lllllllll....",
    "..lLLLLLLLLLl...",
    "..lLkkLkLLLLl...",
    "..lLLLLLLLLLl...",
    "..lLeeeLeeLLl...",
    "..lLeeLeeeeLl...",
    "..lLeeeeLeeLl...",
    "..lLLLLLLLLLl...",
    "..lLeeLeeeLLl...",
    "..lLeeeeLeLLl...",
    "..lLLLLLLLLLl...",
    "..lLRRRRRLLLl...",
    "..lLLLLLLLLLl...",
    "...lLlLlLlLl....",
    "................",
]


def solid(lo, hi, texture, front=None, uv_front=None):
    """A box of one texture, its north face another."""
    part = box(lo, hi, texture)
    if front:
        part["faces"]["north"] = face(front, uv_front)
    return part


def oscilloscope():
    """A bench oscilloscope facing north: a case on four feet, the tube's hood standing proud on the viewer's left, the knobs on
    the right and the probe's socket at the back."""
    feet = [box([x, 0, z], [x + 2, 1, z + 2], "#trim") for x in (2, 12) for z in (2, 12)]
    hood = [box([5, 10, 0.5], [15, 11, 1], "#case"), box([5, 2, 0.5], [15, 3, 1], "#case"),
            box([14, 3, 0.5], [15, 10, 1], "#case"), box([5, 3, 0.5], [6, 10, 1], "#case")]
    knobs = [box([2, 8, 0], [4, 10, 1], "#knob"), box([2, 5, 0], [4, 7, 1], "#knob"),
             box([1.75, 2, 0.25], [2.75, 3, 1], "#trim"), box([3.25, 2, 0.25], [4.25, 3, 1], "#trim")]
    return ([solid([1, 1, 1], [15, 12, 15], "#case", "#front")] + feet + hood + knobs
            + [box([6, 4, 15], [10, 8, 16], "#trim"), box([7, 12, 6], [9, 13, 10], "#case")])


def spectrometer():
    """An arc spectrometer facing north: a cabinet, on it at the viewer's left the arc stand, a glass-fronted chamber with the
    graphite electrodes one above the other and the gap between them where the arc burns, and on the right the spectrograph's
    housing with its readout, the slit side joined to the stand."""
    stand = [box([9, 8, 2], [10, 15, 8], "#case"), box([14, 8, 2], [15, 15, 8], "#case"), box([9, 14, 2], [15, 15, 8], "#case"),
             box([10, 8, 7], [14, 14, 8], "#case"),
             box([11.5, 8, 4.5], [12.5, 10, 5.5], "#graphite"), box([11, 8, 4], [13, 8.5, 6], "#trim"),
             box([11.5, 11, 4.5], [12.5, 14, 5.5], "#graphite")]
    glass = box([10, 8, 2], [14, 14, 2.5], "#glass")
    return [solid([0, 0, 1], [16, 8, 16], "#case", "#front"), solid([1, 8, 7], [9, 13, 15], "#case", "#front")] + stand + [glass]


def arc():
    """The arc itself, lit only while it burns: a glowing column in the gap between the electrodes."""
    part = box([11.6, 10, 4.6], [12.4, 11, 5.4], "#arc")
    part["shade"] = False
    part["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return [part]


CASE = "fundamentals:block/ground_station_side"
TEXTURES_SCOPE = {"case": CASE, "front": "fundamentals:block/oscilloscope_front", "knob": "fundamentals:block/oscilloscope_knob",
                  "trim": "create:block/brass_block", "particle": CASE}
TEXTURES_SPECTRO = {"case": CASE, "front": "fundamentals:block/spectrometer_front", "graphite": "fundamentals:block/graphite_rod",
                    "trim": "create:block/brass_block", "glass": "minecraft:block/glass", "particle": CASE}
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270), ("up", 0), ("down", 0))


def main():
    blocks = TEXTURES / "block"
    paint(OSCILLOSCOPE_FRONT).save(blocks / "oscilloscope_front.png")
    paint(KNOB).save(blocks / "oscilloscope_knob.png")
    paint(SPECTROMETER_FRONT).save(blocks / "spectrometer_front.png")
    paint(GRAPHITE).save(blocks / "graphite_rod.png")
    paint(ARC).save(blocks / "spectrometer_arc.png")
    paint(ASSAY_SLIP).save(TEXTURES / "item/assay_slip.png")
    models = ASSETS / "models/block"
    scope = {"parent": "minecraft:block/block", "textures": TEXTURES_SCOPE, "elements": oscilloscope()}
    write(models / "oscilloscope.json", scope)
    write(ASSETS / "models/item/oscilloscope.json", scope)
    write(ASSETS / "blockstates/oscilloscope.json", {"variants": {
        f"facing={facing}": {"model": "fundamentals:block/oscilloscope", **({"y": y} if y else {})} for facing, y in FACINGS}})
    spectro = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": TEXTURES_SPECTRO, "elements": spectrometer()}
    write(models / "spectrometer.json", spectro)
    write(ASSETS / "models/item/spectrometer.json", spectro)
    write(models / "spectrometer_arc.json", {"textures": {"arc": "fundamentals:block/spectrometer_arc", "particle": "fundamentals:block/spectrometer_arc"},
                                             "elements": arc()})
    write(ASSETS / "blockstates/spectrometer.json", {"multipart": [
        *({"when": {"facing": facing}, "apply": {"model": "fundamentals:block/spectrometer", **({"y": y} if y else {})}} for facing, y in FACINGS),
        *({"when": {"facing": facing, "lit": "true"}, "apply": {"model": "fundamentals:block/spectrometer_arc", **({"y": y} if y else {})}}
          for facing, y in FACINGS)]})
    write(ASSETS / "models/item/assay_slip.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "fundamentals:item/assay_slip"}})
    print("painted the spectrometer, the oscilloscope and the assay slip")


if __name__ == "__main__":
    main()
