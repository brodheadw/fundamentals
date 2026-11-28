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
    # a grid battery cabinet, Megapack and Gridstack: off-white powder-coated steel, its trim the chemistry's, NMC blue and LFP green
    "nmc": {"frame": (214, 218, 222), "trim": (46, 92, 170)},
    "lfp": {"frame": (222, 220, 210), "trim": (44, 140, 92)},
    # a telecom battery room: black monoblocs on open grey steel racking
    "lead_acid": {"frame": (146, 152, 158)},
    # ultracapacitor modules: silver cans in blue sleeves on a black frame
    "supercapacitor": {"frame": (44, 46, 52)},
}
CASE, CASE_LID, LABEL, BACK = (38, 40, 44), (70, 72, 78), (196, 198, 200), (76, 80, 84)
RED_POST, BLACK_POST, COPPER = (204, 48, 40), (30, 30, 34), (190, 120, 72)
YELLOW, BOLT = (246, 200, 40), (28, 28, 30)
CAN, SLEEVE, INTERIOR = (196, 200, 206), (36, 82, 168), (16, 17, 20)


def louvre(f, x0, y0, x1, y1, base):
    """A recessed louvred grille: its top and left lip in shadow, its slats lit on top and dark beneath."""
    f.rect(x0, y0, x1, y1, shade(base, 0.62))
    for y in range(y0 + 1, y1 - 1, 2):
        f.rect(x0 + 1, y, x1, y + 1, shade(base, 1.04)).rect(x0 + 1, y + 1, x1, y + 2, shade(base, 0.5))
    f.rect(x0, y1 - 1, x1, y1, shade(base, 1.08)).rect(x1 - 1, y0 + 1, x1, y1, shade(base, 1.08))


HV_LABEL = ["YYYYYY", "YYYKKY", "YYKKYY", "YKKKKY", "YYKKYY", "YKKYYY", "YYYYYY"]


def cabinet_side(f, spec, top, bottom):
    """A door of the cabinet, a block wide, seamless up its height: hinges and the trim stripe and upper louvre on the top row, the
    high-voltage label, the plinth and the space for the status panel on the bottom row."""
    w, trim = spec["frame"], spec["trim"]
    f.rect(0, 0, 1, 16, shade(w, 0.62)).rect(1, 0, 2, 16, shade(w, 1.06)).rect(15, 0, 16, 16, shade(w, 0.86))
    if top:
        f.rect(0, 2, 16, 3, trim).rect(0, 3, 16, 4, shade(trim, 0.7))
        louvre(f, 3, 5, 12, 10, w)
        f.rect(13, 5, 14, 9, shade(w, 0.45)).rect(14, 5, 15, 9, shade(w, 1.08))  # the flush handle
        f.rect(1, 5, 2, 8, shade(w, 0.5)).dot(1, 5, shade(w, 1.15))  # a hinge
    if bottom:
        for dy, row in enumerate(HV_LABEL):
            for dx, c in enumerate(row):
                f.dot(2 + dx, 5 + dy, YELLOW if c == "Y" else BOLT)
        f.rect(3, 12, 9, 13, shade(w, 0.6)).rect(8, 6, 9, 12, shade(w, 0.6))
        f.rect(1, 9, 2, 12, shade(w, 0.5)).dot(1, 9, shade(w, 1.15))
        f.rect(0, 13, 16, 16, (78, 82, 88)).rect(0, 13, 16, 14, (110, 114, 120)).rect(0, 15, 16, 16, (54, 56, 60))


def monoblocs(f, spec):
    """A shelf of two black monoblocs, lid lit and case shaded, red and black posts up and a bus-bar link across, between the open rack's
    grey steel posts and on its beam."""
    rack = spec["frame"]
    f.rect(0, 0, 16, 16, BACK)
    for x0 in (2, 9):
        f.rect(x0, 5, x0 + 6, 14, CASE).rect(x0, 5, x0 + 1, 14, shade(CASE, 1.3)).rect(x0 + 5, 5, x0 + 6, 14, shade(CASE, 0.7))
        f.rect(x0, 4, x0 + 6, 6, CASE_LID).rect(x0, 4, x0 + 6, 5, shade(CASE_LID, 1.3)).rect(x0, 6, x0 + 6, 7, shade(CASE, 0.6))
        f.rect(x0 + 1, 9, x0 + 5, 11, LABEL).rect(x0 + 1, 9, x0 + 5, 10, shade(RED_POST, 1.0))
        f.rect(x0, 2, x0 + 2, 4, RED_POST).dot(x0, 2, shade(RED_POST, 1.3))
        f.rect(x0 + 4, 2, x0 + 6, 4, BLACK_POST).dot(x0 + 4, 2, (110, 110, 116))
    f.rect(6, 2, 11, 3, shade(COPPER, 1.2)).rect(6, 3, 11, 4, shade(COPPER, 0.7))  # the first bloc's negative to the second's positive
    f.rect(0, 14, 16, 15, shade(rack, 1.2)).rect(0, 15, 16, 16, shade(rack, 0.7))
    f.rect(0, 0, 1, 16, shade(rack, 1.15)).rect(1, 0, 2, 15, shade(rack, 0.6)).rect(15, 0, 16, 16, shade(rack, 0.85))


def cans(f, spec):
    """A module of three ultracapacitor cans, silver above and below their blue sleeves, studs up and a bus bar across their tops."""
    fr = spec["frame"]
    f.rect(0, 0, 16, 16, INTERIOR)
    for x0 in (1, 6, 11):
        for dx, by in enumerate((0.78, 1.22, 1.0, 0.66)):
            f.rect(x0 + dx, 3, x0 + dx + 1, 14, shade(CAN, by))
            f.rect(x0 + dx, 6, x0 + dx + 1, 12, shade(SLEEVE, by))
            f.rect(x0 + dx, 9, x0 + dx + 1, 10, shade((236, 238, 240), by))
        f.rect(x0, 3, x0 + 4, 4, shade(CAN, 1.3))
        f.rect(x0 + 1, 2, x0 + 3, 3, shade(CAN, 0.8))
    f.rect(1, 1, 15, 2, COPPER).rect(1, 2, 15, 3, shade(COPPER, 0.6))
    f.rect(0, 14, 16, 15, shade(fr, 1.5)).rect(0, 15, 16, 16, shade(fr, 0.8))
    f.rect(0, 0, 1, 16, shade(fr, 1.2)).rect(15, 0, 16, 16, shade(fr, 0.8))


def bank_side(chem, left, right, top, bottom):
    spec = BANKS[chem]
    f = Face(spec["frame"])
    if chem == "lead_acid":
        monoblocs(f, spec)
    elif chem == "supercapacitor":
        cans(f, spec)
    else:
        cabinet_side(f, spec, top, bottom)
    frame(f, spec["frame"], left, right, top, bottom and chem not in ("nmc", "lfp"))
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
    """From above. The cabinets carry their cooling unit, a condenser coil behind its grille beside the unit's access cover; the lead-acid
    rack shows its blocs' lids, posts and links; the ultracapacitors their cans' tops on bus bars."""
    spec = BANKS[chem]
    cab = spec["frame"]
    f = Face(shade(cab, 0.95))
    if chem == "lead_acid":
        f.rect(0, 0, 16, 16, shade(BACK, 0.8))
        for y0 in (1, 9):
            for x0 in (2, 9):
                f.rect(x0, y0, x0 + 6, y0 + 6, CASE_LID).rect(x0, y0, x0 + 6, y0 + 1, shade(CASE_LID, 1.3))
                f.rect(x0, y0, x0 + 1, y0 + 6, shade(CASE_LID, 1.15)).rect(x0, y0 + 5, x0 + 6, y0 + 6, shade(CASE_LID, 0.65))
                f.rect(x0, y0 + 2, x0 + 2, y0 + 4, RED_POST).dot(x0, y0 + 2, shade(RED_POST, 1.3))
                f.rect(x0 + 4, y0 + 2, x0 + 6, y0 + 4, BLACK_POST).dot(x0 + 4, y0 + 2, (110, 110, 116))
                f.dot(x0 + 3, y0 + 1, (150, 150, 146))  # the vent cap
            f.rect(6, y0 + 2, 11, y0 + 3, shade(COPPER, 1.2)).rect(6, y0 + 3, 11, y0 + 4, shade(COPPER, 0.7))
    elif chem == "supercapacitor":
        f.rect(0, 0, 16, 16, INTERIOR)
        for y0 in (1, 6, 11):
            for x0 in (1, 6, 11):
                f.rect(x0 + 1, y0, x0 + 3, y0 + 4, CAN).rect(x0, y0 + 1, x0 + 4, y0 + 3, CAN)
                f.dot(x0 + 1, y0, shade(CAN, 1.25)).dot(x0, y0 + 1, shade(CAN, 1.25))
                f.dot(x0 + 2, y0 + 3, shade(CAN, 0.7)).dot(x0 + 3, y0 + 2, shade(CAN, 0.7))
            f.rect(2, y0 + 1, 14, y0 + 2, shade(COPPER, 1.1)).rect(2, y0 + 2, 14, y0 + 3, shade(COPPER, 0.7))
            for x0 in (1, 6, 11):
                f.dot(x0 + 1, y0 + 1, (230, 232, 236))
    else:
        f.rect(2, 2, 14, 14, shade(cab, 0.82)).rect(2, 2, 14, 3, shade(cab, 1.08)).rect(2, 2, 3, 14, shade(cab, 1.04))
        f.rect(2, 13, 14, 14, shade(cab, 0.6)).rect(13, 2, 14, 14, shade(cab, 0.66))
        for x in range(4, 12):
            f.rect(x, 4, x + 1, 9, shade(cab, 0.42) if x % 2 == 0 else shade(cab, 0.62))
        f.rect(4, 4, 12, 5, shade(cab, 0.36))
        f.rect(4, 10, 12, 12, shade(cab, 0.95)).rect(4, 11, 12, 12, shade(cab, 0.74))
        f.dot(5, 10, shade(cab, 0.5)).dot(10, 10, shade(cab, 0.5))
    frame(f, cab, left, right, top, bottom)
    return f.img


def bank_inner(chem, left, right, top, bottom):
    """The underside: the steel plinth the racks are bolted to."""
    cab = BANKS[chem]["frame"]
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
