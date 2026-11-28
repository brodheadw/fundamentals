#!/usr/bin/env python3
"""The energy storage of 0.36: the cell banks' connected casings, the vanadium flow battery's cell stack, the flywheel and its wheel,
and the cells and chemicals they are made of, their textures, models and blockstates.

A cell bank's faces are painted as Create's tanks are, a 64-pixel sheet of sixteen tiles for Create's RECTANGLE connected textures:
a tile's column is whether the face joins left and right (none, right only, both, left only), its row whether it joins up and down
(down only, both, up only, none), and the bank's outer frame is drawn only on the edges that join nothing."""
import math

from PIL import Image

from common import ASSETS, TEXTURES, write
from paint_separation import heap
from paint_uses import cell, cylinder

BLOCK, ITEM = TEXTURES / "block", TEXTURES / "item"


def shade(colour, by):
    return tuple(max(0, min(255, round(c * by))) for c in colour[:3]) + (255,)


def rgba(colour):
    return tuple(colour[:3]) + (255,)


class Face:
    """A 16-pixel face painted by rectangles."""

    def __init__(self, base):
        self.img = Image.new("RGBA", (16, 16), rgba(base))

    def rect(self, x0, y0, x1, y1, colour):
        for x in range(max(0, x0), min(16, x1)):
            for y in range(max(0, y0), min(16, y1)):
                self.img.putpixel((x, y), rgba(colour))
        return self

    def dot(self, x, y, colour):
        if 0 <= x < 16 and 0 <= y < 16:
            self.img.putpixel((x, y), rgba(colour))
        return self


# ---- the cell banks -------------------------------------------------------------------------------------------------------------

BANKS = {
    # graphite cabinet, dark modules with a cobalt-blue label
    "nmc": {"cabinet": (46, 50, 58), "module": (82, 88, 98), "label": (44, 86, 176), "led": (70, 230, 110)},
    # Megapack white, light modules with a teal label
    "lfp": {"cabinet": (208, 212, 210), "module": (176, 182, 184), "label": (30, 150, 138), "led": (70, 230, 110)},
    # an OPzS rack: clear jars on a grey steel stand
    "lead_acid": {"cabinet": (112, 118, 122), "module": (226, 220, 196), "label": (198, 48, 40), "led": None},
    # a supercapacitor cabinet: blue-grey, finned aluminium modules
    "supercapacitor": {"cabinet": (58, 74, 98), "module": (172, 178, 186), "label": (40, 110, 200), "led": (90, 200, 255)},
}


def module_face(f, spec, chem, y0):
    """One racked module, seven pixels tall from y0, across the face between the rack's posts."""
    m, label = spec["module"], spec["label"]
    f.rect(2, y0, 14, y0 + 7, m)
    f.rect(2, y0, 14, y0 + 1, shade(m, 1.25))
    f.rect(2, y0 + 6, 14, y0 + 7, shade(m, 0.7))
    if chem == "supercapacitor":
        for y in range(y0 + 1, y0 + 6, 2):
            f.rect(3, y, 13, y + 1, shade(m, 0.82))
        f.rect(3, y0 + 2, 6, y0 + 4, label)
    else:
        # carry handles at each end, the label, a vent and the module's status light
        f.rect(2, y0 + 2, 3, y0 + 5, shade(m, 0.55))
        f.rect(13, y0 + 2, 14, y0 + 5, shade(m, 0.55))
        f.rect(4, y0 + 2, 8, y0 + 4, label)
        f.rect(4, y0 + 4, 8, y0 + 5, shade(label, 0.7))
        for x in range(9, 12, 2):
            f.rect(x, y0 + 2, x + 1, y0 + 5, shade(m, 0.6))
        f.dot(12, y0 + 2, spec["led"])


def jars_face(f, spec, y0):
    """A tier of three flooded cells seen through their clear jars: the plates, brown and grey in turn, below the acid's level."""
    jar = spec["module"]
    for x0 in (1, 6, 11):
        f.rect(x0, y0, x0 + 4, y0 + 7, shade(jar, 0.9))
        f.rect(x0, y0, x0 + 4, y0 + 1, (240, 238, 228))  # the white lid
        f.rect(x0, y0 + 1, x0 + 4, y0 + 2, shade(jar, 1.02))  # the head space above the acid
        for i, x in enumerate(range(x0, x0 + 4)):
            f.rect(x, y0 + 2, x + 1, y0 + 6, (96, 58, 40) if i % 2 == 0 else (110, 114, 120))
        f.rect(x0, y0 + 6, x0 + 4, y0 + 7, shade(jar, 0.75))  # the mud space at the foot
    f.rect(0, y0 + 7, 16, y0 + 8, spec["cabinet"])


def bank_side(chem, left, right, top, bottom):
    spec = BANKS[chem]
    cab = spec["cabinet"]
    f = Face(cab)
    if chem == "lead_acid":
        jars_face(f, spec, 0)
        jars_face(f, spec, 8)
        f.rect(0, 7, 16, 8, shade(cab, 0.8))
        f.rect(0, 15, 16, 16, shade(cab, 0.8))
    else:
        module_face(f, spec, chem, 0)
        module_face(f, spec, chem, 8)
        f.rect(0, 7, 16, 8, shade(cab, 0.7))
        f.rect(0, 15, 16, 16, shade(cab, 0.7))
        # the rack's posts at each side of the block
        f.rect(0, 0, 2, 16, cab)
        f.rect(14, 0, 16, 16, cab)
        f.rect(1, 0, 2, 16, shade(cab, 0.8))
        f.rect(14, 0, 15, 16, shade(cab, 1.15))
    frame(f, cab, left, right, top, bottom)
    return f.img


def frame(f, cab, left, right, top, bottom):
    """The bank's outer frame on the edges that join nothing: a dark line and a lit one inside it, a bolt at each corner."""
    dark, lit = shade(cab, 0.55), shade(cab, 1.3)
    if top:
        f.rect(0, 0, 16, 1, dark).rect(0, 1, 16, 2, lit)
    if bottom:
        f.rect(0, 14, 16, 15, lit).rect(0, 15, 16, 16, dark)
    if left:
        f.rect(0, 0, 1, 16, dark).rect(1, top, 2, 16 - bottom, lit)
    if right:
        f.rect(15, 0, 16, 16, dark).rect(14, top, 15, 16 - bottom, shade(cab, 0.8))
    for x, y, on in ((2, 2, left and top), (13, 2, right and top), (2, 13, left and bottom), (13, 13, right and bottom)):
        if on:
            f.dot(x, y, shade(cab, 1.45)).dot(x + 1, y + 1, shade(cab, 0.6))


def bank_top(chem, left, right, top, bottom):
    """From above. Lead-acid shows its cells' lids, each with its red positive and grey negative post and a vent cap between; the
    others a cabinet roof with its air-conditioner's fan grille and the cable glands."""
    spec = BANKS[chem]
    cab = spec["cabinet"]
    f = Face(shade(cab, 0.95))
    if chem == "lead_acid":
        for x0 in (1, 6, 11):
            for y0 in (1, 9):
                f.rect(x0, y0, x0 + 4, y0 + 6, (236, 234, 224))
                f.rect(x0, y0 + 5, x0 + 4, y0 + 6, (204, 200, 186))
                f.rect(x0 + 1, y0 + 1, x0 + 2, y0 + 2, (204, 52, 40))
                f.rect(x0 + 2, y0 + 4, x0 + 3, y0 + 5, (70, 72, 78))
                f.dot(x0 + 2, y0 + 2, (150, 150, 146))
        # the bus bars linking the posts, cell to cell
        f.rect(0, 3, 16, 4, (184, 120, 70))
        f.rect(0, 11, 16, 12, (184, 120, 70))
    else:
        c = (8, 8)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - c[0], y + 0.5 - c[1])
                if d < 5.2:
                    f.dot(x, y, shade(cab, 0.45) if (x + y) % 2 == 0 or d > 4.4 else shade(cab, 0.7))
        f.rect(7, 7, 9, 9, shade(cab, 1.2))
        for x, y in ((2, 13), (13, 2)):
            f.rect(x, y, x + 2, y + 2, (36, 36, 40)).dot(x, y, (90, 90, 96))
    frame(f, cab, left, right, top, bottom)
    return f.img


def bank_inner(chem, left, right, top, bottom):
    """The underside: the steel plinth the racks are bolted to."""
    cab = BANKS[chem]["cabinet"]
    f = Face(shade(cab, 0.75))
    for i in range(0, 16, 4):
        f.rect(i, 0, i + 1, 16, shade(cab, 0.65))
    frame(f, cab, left, right, top, bottom)
    return f.img


def ct_sheet(painter, chem):
    sheet = Image.new("RGBA", (64, 64))
    for ty in range(4):
        for tx in range(4):
            left, right = tx in (0, 1), tx in (0, 3)
            top, bottom = ty in (0, 3), ty in (2, 3)
            sheet.paste(painter(chem, left, right, top, bottom), (tx * 16, ty * 16))
    return sheet


# ---- the vanadium flow battery's stack ------------------------------------------------------------------------------------------

STEEL_BLUE, PVC, GASKET, ROD = (40, 62, 104), (78, 82, 88), (28, 28, 32), (196, 200, 206)


def stack_side():
    """Edge on: the end plates at each side, between them the cell frames, grey PVC with black gaskets, and a tie rod along the top
    and the bottom."""
    f = Face(PVC)
    for x in range(2, 14):
        f.rect(x, 0, x + 1, 16, GASKET if x % 3 == 0 else shade(PVC, 1.12) if x % 3 == 1 else PVC)
    f.rect(0, 0, 2, 16, STEEL_BLUE).rect(14, 0, 16, 16, STEEL_BLUE)
    f.rect(1, 0, 2, 16, shade(STEEL_BLUE, 0.75)).rect(14, 0, 15, 16, shade(STEEL_BLUE, 1.25))
    for y in (1, 14):
        f.rect(0, y, 16, y + 1, ROD)
    for y in (6, 9):
        f.rect(2, y, 14, y + 1, shade(PVC, 0.8))  # the manifold channels moulded in the frames
    return f.img


def stack_end():
    """The steel end plate: its tie-rod nuts at the corners, the inlet and outlet of the electrolyte, and the copper terminal."""
    f = Face(STEEL_BLUE)
    f.rect(0, 0, 16, 1, shade(STEEL_BLUE, 1.25)).rect(0, 15, 16, 16, shade(STEEL_BLUE, 0.7))
    for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)):
        f.rect(x, y, x + 2, y + 2, ROD).dot(x + 1, y + 1, shade(ROD, 0.7))
    for cx, cy in ((5, 5), (11, 11)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if d < 2.3:
                    f.dot(x, y, (34, 34, 38) if d < 1.2 else (150, 154, 160))
    f.rect(9, 3, 13, 6, (200, 116, 70)).rect(9, 3, 13, 4, (232, 150, 100)).dot(11, 4, (120, 64, 36))
    return f.img


# ---- the flywheel ---------------------------------------------------------------------------------------------------------------

IRON, STEEL = (60, 76, 70), (150, 156, 164)


def flywheel_frame():
    f = Face(IRON)
    f.rect(0, 0, 16, 1, shade(IRON, 1.3)).rect(0, 15, 16, 16, shade(IRON, 0.7))
    f.rect(0, 0, 1, 16, shade(IRON, 1.15)).rect(15, 0, 16, 16, shade(IRON, 0.75))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        f.dot(x, y, (180, 184, 176)).dot(x + 1, y + 1, (30, 36, 34))
    return f.img


def flywheel_face():
    """The wheel's face: turned steel in rings, four bolts round the hub and a red balance mark, so the turn shows."""
    f = Face(STEEL)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            ring = int(d) % 3
            f.dot(x, y, shade(STEEL, (0.92, 1.0, 1.08)[ring]))
            if 6.2 < d < 7.6:
                f.dot(x, y, shade(STEEL, 0.78))
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        f.dot(x, y, (70, 72, 78))
    f.rect(7, 1, 9, 4, (196, 44, 36))
    return f.img


def flywheel_rim():
    """Machined steel round the rim, a turned line or two along it."""
    f = Face(shade(STEEL, 0.9))
    for y in (3, 11):
        f.rect(0, y, 16, y + 1, shade(STEEL, 0.8))
    return f.img


def disc_x(radius, x0, x1, faces, rim, inner=0.0):
    """A disc or ring across the x axis, centred on the block, built a row of pixels at a time; its faces take the face texture where
    they lie on it, its rim the rim's."""
    def half(r, dz):
        return math.floor(math.sqrt(max(0.0, r * r - dz * dz)) + 0.25)
    parts = []
    for z in range(-radius, radius):
        dz = z + 0.5
        o = half(radius, dz)
        i = half(inner, dz) if abs(dz) < inner else 0
        for y0, y1 in ([(-o, o)] if i == 0 else [(-o, -i), (i, o)]):
            part = {"from": [x0, 8 + y0, 8 + z], "to": [x1, 8 + y1, 8 + z + 1], "faces": {s: {"texture": rim} for s in ("north", "south", "up", "down")}}
            part["faces"]["east"] = {"texture": faces}
            part["faces"]["west"] = {"texture": faces}
            parts.append(part)
    return parts


def box(lo, hi, texture):
    return {"from": lo, "to": hi, "faces": {s: {"texture": texture} for s in ("north", "south", "east", "west", "up", "down")}}


def rotor():
    """A rim flywheel, as engines and presses carry them: the heavy rim, 14 pixels across and 6 wide, that holds nine tenths of
    the inertia, on a thin web, and the hub keyed to the shaft."""
    return (disc_x(7, 5, 11, "#face", "#rim", inner=5) + disc_x(5, 7, 9, "#web", "#web")
            + [box([4, 5.5, 5.5], [12, 10.5, 10.5], "#rim")])


def flywheel_frame_model():
    """Two pedestal bearings on their sole plates, the shaft through them at the block's centre and the wheel hung between, clear
    of the ground: a flywheel stands over a pit."""
    parts = []
    for x0, x1 in ((0.5, 3.75), (12.25, 15.5)):
        parts += [box([x0, 0, 3], [x1, 1, 13], "#frame"), box([x0 + 0.5, 1, 5], [x1 - 0.5, 6, 11], "#frame"),
                  box([x0, 6, 4.5], [x1, 10.5, 11.5], "#frame"), box([x0 + 0.25, 10.5, 6], [x1 - 0.25, 11, 10], "#brass")]
    return parts


# ---- items ----------------------------------------------------------------------------------------------------------------------

def lfp_cell():
    """A prismatic LFP cell in its blue film, aluminium can showing at the top, with its two terminals."""
    return cell(((26, 70, 140, 255), (44, 104, 190, 255), (96, 150, 222, 255)), (14, 26, 52, 255), ((200, 204, 210, 255), (176, 120, 80, 255)))


def supercapacitor_cell():
    """A 2.7 V, 3,000 F cell: an aluminium can in a blue sleeve with its threaded terminal on top."""
    return cylinder(((30, 70, 140, 255), (52, 108, 196, 255), (110, 160, 230, 255)), (196, 200, 206, 255), (226, 228, 232, 255), (16, 30, 60, 255))


def main():
    for chem in BANKS:
        name = f"{chem}_cell_bank"
        for suffix, painter in (("", bank_side), ("_top", bank_top), ("_inner", bank_inner)):
            painter(chem, True, True, True, True).save(BLOCK / f"{name}{suffix}.png")
            ct_sheet(painter, chem).save(BLOCK / f"{name}{suffix}_connected.png")
        write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube", "textures": {
            "particle": f"fundamentals:block/{name}", "north": f"fundamentals:block/{name}", "south": f"fundamentals:block/{name}",
            "east": f"fundamentals:block/{name}", "west": f"fundamentals:block/{name}", "up": f"fundamentals:block/{name}_top",
            "down": f"fundamentals:block/{name}_inner"}})
        write(ASSETS / f"models/item/{name}.json", {"parent": f"fundamentals:block/{name}"})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"fundamentals:block/{name}"}}})

    stack_side().save(BLOCK / "vanadium_flow_stack_side.png")
    stack_end().save(BLOCK / "vanadium_flow_stack_end.png")
    side, end = "fundamentals:block/vanadium_flow_stack_side", "fundamentals:block/vanadium_flow_stack_end"
    # laid along x: the end plates face east and west, and the cell frames show edge on to the other four sides, running across x
    stack = {"parent": "minecraft:block/block", "textures": {"side": side, "end": end, "particle": end}, "elements": [{
        "from": [0, 0, 0], "to": [16, 16, 16], "faces": {
            "east": {"texture": "#end", "cullface": "east"}, "west": {"texture": "#end", "cullface": "west"},
            "north": {"texture": "#side", "cullface": "north"}, "south": {"texture": "#side", "cullface": "south"},
            "up": {"texture": "#side", "cullface": "up"}, "down": {"texture": "#side", "cullface": "down"}}}]}
    write(ASSETS / "models/block/vanadium_flow_stack.json", stack)
    write(ASSETS / "models/item/vanadium_flow_stack.json", {"parent": "fundamentals:block/vanadium_flow_stack"})
    write(ASSETS / "blockstates/vanadium_flow_stack.json", {"variants": {
        "horizontal_axis=x": {"model": "fundamentals:block/vanadium_flow_stack"},
        "horizontal_axis=z": {"model": "fundamentals:block/vanadium_flow_stack", "y": 90}}})

    flywheel_frame().save(BLOCK / "flywheel_store_frame.png")
    flywheel_face().save(BLOCK / "flywheel_store_face.png")
    flywheel_rim().save(BLOCK / "flywheel_store_rim.png")
    wheel = {"frame": "fundamentals:block/flywheel_store_frame", "face": "fundamentals:block/flywheel_store_face",
             "rim": "fundamentals:block/flywheel_store_rim", "web": "fundamentals:block/flywheel_store_frame", "brass": "create:block/brass_block", "particle": "fundamentals:block/flywheel_store_frame"}
    write(ASSETS / "models/block/flywheel_store.json", {"parent": "minecraft:block/block", "textures": wheel, "elements": flywheel_frame_model()})
    write(ASSETS / "models/block/flywheel_store_rotor.json", {"textures": wheel, "elements": rotor()})
    shaft = box([0, 6, 6], [16, 10, 10], "#axle")
    shaft["faces"]["east"]["uv"] = shaft["faces"]["west"]["uv"] = [6, 6, 10, 10]
    write(ASSETS / "models/item/flywheel_store.json", {"parent": "minecraft:block/block", "textures": {**wheel, "axle": "create:block/axis"},
                                                        "elements": flywheel_frame_model() + rotor() + [shaft]})
    write(ASSETS / "blockstates/flywheel_store.json", {"variants": {
        "horizontal_axis=x": {"model": "fundamentals:block/flywheel_store"},
        "horizontal_axis=z": {"model": "fundamentals:block/flywheel_store", "y": 90}}})

    lfp_cell().save(ITEM / "lfp_cell.png")
    supercapacitor_cell().save(ITEM / "supercapacitor_cell.png")
    heap("activated_carbon", (70, 70, 74), (34, 34, 38), (14, 14, 16)).save(ITEM / "activated_carbon.png")
    heap("tetraethylammonium_tetrafluoroborate", (255, 255, 255), (238, 240, 240), (190, 194, 196)).save(ITEM / "tetraethylammonium_tetrafluoroborate.png")
    for name in ("lfp_cell", "supercapacitor_cell", "activated_carbon", "tetraethylammonium_tetrafluoroborate"):
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/{name}"}})
    print("painted the cell banks, the flow battery's stack, the flywheel and their cells")


if __name__ == "__main__":
    main()
