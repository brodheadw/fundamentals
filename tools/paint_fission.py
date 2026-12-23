#!/usr/bin/env python3
"""The fission plant of 0.38: the pressurised-water reactor's primary circuit, the steam turbine and its generator over the condenser,
and the natural-draft cooling tower, as OBJ meshes the game draws whole from each controller, the cells each fills for collision and
where its pipe ports are (data/fundamentals/fission/structures.json), their textures, the fuel and control rod items and the corium.

Everything is drawn in metres, a block a metre, in the frame of a plant facing north: x to the right, y up and the plant running
away from whoever placed it toward -z; the controller block is the unit cube at the origin. Every corner is on the pixel grid, and since
an atlas sprite cannot repeat, every face is cut along the block grid of its plane and textured at sixteen texels a block, so the
plant reads as Create's own big blocks do."""
import json
import math
import random

from PIL import Image

from common import ASSETS, DATA, TEXTURES, write

BLOCK, ITEM = TEXTURES / "block", TEXTURES / "item"
MODELS = ASSETS / "models"
TAU = math.tau


# ---- textures -------------------------------------------------------------------------------------------------------------------

def img(base, seed, noise=6):
    rng = random.Random(seed)
    out = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = rng.randint(-noise, noise)
            out.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in base) + (255,))
    return out


def put(im, x, y, colour):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), tuple(colour[:3]) + (255,))


def hline(im, y, colour, x0=0, x1=16):
    for x in range(x0, x1):
        put(im, x, y, colour)


def vline(im, x, colour, y0=0, y1=16):
    for y in range(y0, y1):
        put(im, x, y, colour)


def shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c[:3])


def plate(base, seed, noise=3, rivets=((1, 1), (14, 1), (1, 14), (14, 14))):
    """A block-sized plate in Create's manner: soft light from above, a bevelled edge lit at the top and left and shadowed at the
    bottom and right, and a rivet in each corner."""
    im = img(base, seed, noise)
    for y in range(16):
        for x in range(16):
            put(im, x, y, shade(im.getpixel((x, y)), 1.06 - 0.1 * y / 15))
    hline(im, 0, shade(base, 1.22))
    vline(im, 0, shade(base, 1.12), 1, 16)
    hline(im, 15, shade(base, 0.66))
    vline(im, 15, shade(base, 0.74), 0, 15)
    for x, y in rivets:
        put(im, x, y, shade(base, 1.35))
        put(im, x + 1, y + 1, shade(base, 0.62))
    return im


def insulation():
    # reflective metal insulation: stainless panels a metre square, a clamp band across each, as it jackets a vessel or a hot pipe
    base = (188, 192, 196)
    im = plate(base, 1, 2)
    hline(im, 7, shade(base, 0.8), 1, 15)
    hline(im, 8, shade(base, 1.12), 1, 15)
    return im


def crdm():
    # a control rod drive housing: the coil stack's ribbed casing, a two-pixel rib every four
    base = (132, 138, 146)
    im = img(base, 2, 3)
    for y in range(0, 16, 4):
        hline(im, y, shade(base, 1.25))
        hline(im, y + 1, shade(base, 1.08))
        hline(im, y + 3, shade(base, 0.68))
    vline(im, 15, shade(base, 0.74))
    return im


def structural():
    # painted structural steel, the supports and legs: Create's dark industrial iron
    base = (84, 88, 92)
    im = plate(base, 3, 3)
    hline(im, 7, shade(base, 0.8), 2, 14)
    hline(im, 8, shade(base, 1.15), 2, 14)
    return im


def pump():
    # a coolant pump's cast casing, painted, its bolted cover
    base = (60, 96, 136)
    im = plate(base, 4, 3, rivets=((2, 2), (12, 2), (2, 12), (12, 12)))
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        put(im, x + 1, y, shade(base, 1.35))
        put(im, x, y + 1, shade(base, 1.2))
    return im


def casing():
    # a turbine's lagging: painted sheet over its insulated casing, a riveted seam each metre
    base = (58, 104, 140)
    im = plate(base, 5, 3)
    return im


def flange():
    # the horizontal joint of a casing: a dark steel flange and its row of two-pixel stud nuts
    base = (66, 68, 72)
    im = img(base, 6, 2)
    hline(im, 0, shade(base, 1.5))
    hline(im, 15, shade(base, 0.6))
    for x in range(1, 16, 4):
        for dx in (0, 1):
            for y in (6, 7, 8, 9):
                put(im, x + dx, y, (156, 158, 162) if y == 6 else (112, 114, 118) if y < 9 else (36, 36, 40))
    return im


def generator():
    # the generator's frame, in the turbine's livery but darker, with the cooler's two-pixel louvres
    base = (44, 80, 108)
    im = plate(base, 7, 3)
    for y in range(3, 13, 4):
        hline(im, y, shade(base, 0.5), 3, 13)
        hline(im, y + 1, shade(base, 0.62), 3, 13)
        hline(im, y + 2, shade(base, 1.3), 3, 13)
    return im


def condenser():
    # the condenser's plate shell with a welded stiffener
    base = (110, 114, 118)
    im = plate(base, 8, 3)
    for y in (6, 7, 8):
        hline(im, y, shade(base, (1.2, 1.0, 0.7)[y - 6]), 1, 15)
    return im


def concrete(seed=9, base=(178, 176, 170), formwork=True):
    # cast-in-place concrete, poured a metre lift at a time against boards: the lift joint, the board lines and the tie holes
    im = img(base, seed, 4)
    if formwork:
        for y in (4, 8, 12):
            hline(im, y, shade(base, 0.96))
        hline(im, 15, shade(base, 0.8))
        hline(im, 0, shade(base, 1.08))
        for x in (3, 12):
            put(im, x, 6, shade(base, 0.62))
            put(im, x, 7, shade(base, 1.06))
    return im


def concrete_inner():
    # inside the shell, damp and streaked from the plume's drip
    base = (128, 128, 124)
    im = concrete(10, base)
    rng = random.Random(10)
    for x in rng.sample(range(0, 16, 2), 4):
        vline(im, x, shade(base, 0.84), rng.randrange(4), 16)
        vline(im, x + 1, shade(base, 0.9), rng.randrange(4, 10), 16)
    return im


def fill():
    # PVC film fill, its sheets hung on edge: two-pixel corrugations
    base = (54, 58, 60)
    im = img(base, 11, 2)
    for x in range(0, 16, 4):
        vline(im, x, shade(base, 1.5))
        vline(im, x + 1, shade(base, 1.2))
    return im


def water():
    base = (58, 96, 120)
    im = img(base, 12, 2)
    rng = random.Random(12)
    for _ in range(5):
        x, y = rng.randrange(13), rng.randrange(16)
        for dx in range(4):
            put(im, x + dx, y, (104, 146, 170))
    return im


def porcelain():
    # a bushing's brown glazed porcelain sheds
    base = (122, 66, 38)
    im = img(base, 13, 3)
    for y in range(0, 16, 4):
        hline(im, y, shade(base, 1.45))
        hline(im, y + 1, shade(base, 1.15))
        hline(im, y + 3, shade(base, 0.7))
    return im


def actuator():
    # a valve actuator's brass bonnet, in Create's brass
    base = (214, 164, 64)
    im = plate(base, 14, 3)
    hline(im, 0, (252, 226, 132))
    for y in (5, 10):
        hline(im, y, shade(base, 0.7), 1, 15)
        hline(im, y + 1, shade(base, 1.14), 1, 15)
    return im


def shaft_steel():
    base = (176, 178, 182)
    im = img(base, 15, 2)
    for y in range(16):
        put(im, 5, y, (226, 228, 232))
        put(im, 6, y, (206, 208, 212))
        put(im, 11, y, (120, 122, 126))
        put(im, 12, y, (136, 138, 142))
    return im


def corium():
    # corium: fuel, cladding and steel melted together, a black glassy crust split by glowing cracks
    im = img((34, 30, 30), 16, 6)
    rng = random.Random(16)
    for _ in range(4):
        x, y = rng.randrange(16), rng.randrange(16)
        for _ in range(9):
            put(im, x, y, (250, 140, 40) if rng.random() < 0.6 else (200, 70, 20))
            x, y = x + rng.choice((-1, 0, 1)), y + rng.choice((-1, 0, 1))
    return im


TEXTURE_SET = {
    "fission_insulation": insulation, "fission_crdm": crdm, "fission_structural": structural, "fission_pump": pump,
    "fission_turbine_casing": casing, "fission_flange": flange, "fission_generator": generator, "fission_condenser": condenser,
    "fission_concrete": concrete, "fission_concrete_inner": concrete_inner, "fission_fill": fill, "fission_water": water,
    "fission_porcelain": porcelain, "fission_actuator": actuator, "fission_shaft": shaft_steel, "corium": corium,
}


# ---- the items ------------------------------------------------------------------------------------------------------------------

def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def fuel_assembly():
    # a 17x17 assembly upright: the top nozzle, the rods' silver Zircaloy and the spacer grids across them, the bottom nozzle
    im = blank()
    rod, dark, grid, nozzle = (196, 200, 206), (132, 136, 144), (222, 226, 230), (150, 154, 160)
    for y in range(2, 15):
        for x in range(5, 11):
            put(im, x, y, rod if x % 2 else dark)
    for y in (4, 8, 12):
        hline(im, y, grid, 5, 11)
    hline(im, 1, nozzle, 5, 11)
    hline(im, 2, shade(nozzle, 0.7), 5, 11)
    hline(im, 15, nozzle, 6, 10)
    put(im, 7, 0, nozzle)
    put(im, 8, 0, nozzle)
    return im


def control_rod(rodlet, tip):
    # a rod cluster control assembly: the spider hub with its rodlets hanging below
    im = blank()
    hub = (168, 172, 178)
    hline(im, 1, hub, 6, 10)
    hline(im, 2, hub, 3, 13)
    for x in (3, 5, 7, 8, 10, 12):
        vline(im, x, rodlet, 3, 14)
        put(im, x, 14, tip)
    put(im, 7, 0, hub)
    put(im, 8, 0, hub)
    return im


def reactor_kit():
    # the primary circuit in miniature: the vessel and its head, the taller steam generator beside it, the hot leg between
    im = blank()
    steel, dark, crdm_ = (200, 204, 208), (130, 134, 140), (150, 156, 164)
    for y in range(7, 15):
        hline(im, y, steel, 2, 7)
    hline(im, 6, dark, 3, 6)
    for x in (3, 4, 5):
        vline(im, x, crdm_, 3, 6)
    for y in range(2, 15):
        hline(im, y, steel, 9, 14 if y < 8 else 13)
    hline(im, 1, dark, 10, 13)
    vline(im, 13, dark, 8, 15)
    hline(im, 9, (170, 174, 180), 7, 10)
    hline(im, 15, (90, 96, 98), 2, 14)
    return im


def turbine_kit():
    # the turbine set from the side: the generator, the big low-pressure casing over its condenser, the smaller high-pressure casing
    im = blank()
    blue, gen, cond, flange_ = (58, 104, 140), (44, 80, 108), (112, 116, 118), (70, 72, 76)
    for x in range(1, 5):
        vline(im, x, gen, 6, 12)
    for x in range(6, 11):
        vline(im, x, blue, 4 if 7 <= x <= 9 else 5, 10)
        vline(im, x, cond, 10, 15)
    for x in range(12, 15):
        vline(im, x, blue, 7, 11)
    hline(im, 9, flange_, 1, 15)
    hline(im, 3, (196, 200, 204), 8, 14)
    vline(im, 13, (196, 200, 204), 3, 7)
    hline(im, 15, (90, 90, 88), 0, 16)
    return im


def tower_kit():
    # a hyperbolic tower's silhouette on its legs, its plume above
    im = blank()
    shell, dark, plume = (178, 176, 170), (120, 120, 116), (236, 238, 240)
    for y in range(4, 15):
        t = (y - 10.5) / 6.0
        half = 3.0 * math.sqrt(1 + (t / 0.9) ** 2) if y < 13 else 4.2
        lo, hi = round(8 - half), round(8 + half)
        for x in range(lo, hi):
            put(im, x, y, dark if x in (lo, hi - 1) else shell)
    for x in range(3, 14, 2):
        put(im, x, 15, dark)
    for x, y in ((6, 2), (7, 1), (8, 1), (9, 2), (7, 3), (8, 3), (10, 1), (5, 3)):
        put(im, x, y, plume)
    return im


ITEM_SET = {
    "fuel_assembly": fuel_assembly,
    "silver_indium_cadmium_control_rod": lambda: control_rod((206, 208, 212), (150, 150, 156)),
    "boron_carbide_control_rod": lambda: control_rod((172, 176, 182), (58, 60, 64)),
    "hafnium_control_rod": lambda: control_rod((142, 146, 150), (110, 114, 118)),
    "pressurised_water_reactor": reactor_kit, "steam_turbine": turbine_kit, "cooling_tower": tower_kit,
}


# ---- geometry -------------------------------------------------------------------------------------------------------------------

def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def mul(a, k): return (a[0] * k, a[1] * k, a[2] * k)
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def norm(a):
    length = math.sqrt(dot(a, a)) or 1
    return mul(a, 1 / length)


UP, X_AXIS, Z_AXIS = (0, 1, 0), (1, 0, 0), (0, 0, 1)


def snap(p):
    return tuple(round(c * 16) / 16 for c in p)


def clip(pts, axis, bound, keep_above):
    """Sutherland-Hodgman against one line of the texel grid; a point is (position, s, t)."""
    out = []
    for i, a in enumerate(pts):
        b = pts[(i + 1) % len(pts)]
        ina, inb = (a[axis] >= bound) == keep_above, (b[axis] >= bound) == keep_above
        if ina:
            out.append(a)
        if ina != inb and a[axis] != b[axis]:
            k = (bound - a[axis]) / (b[axis] - a[axis])
            out.append(tuple(add(a[0], mul(sub(b[0], a[0]), k)) if j == 0 else a[j] + (b[j] - a[j]) * k for j in range(3)))
    return out


def octagon(r):
    """A chamfered square of half-width r, as Create rounds a big part: twelve points counter-clockwise from +u, the four on the
    axes splitting the flats so a half can be cut at them. Under three pixels it is a plain square."""
    c = round(r * 8) / 16 if r >= 0.18 else 0
    q = [(r, 0), (r, r - c), (r - c, r), (0, r)]
    return [(x, y) for x, y in q] + [(-y, x) for x, y in q[1:]] + [(-x, -y) for x, y in q[1:]] + [(y, -x) for x, y in q[1:-1]]


class Plant:
    """A mesh of textured quads and the cells it fills."""

    def __init__(self):
        self.quads = []
        self.cells = set()
        self.ports = {}

    def quad(self, mat, ps):
        """A flat convex polygon, its corners on the pixel grid, cut along the block grid of its own plane so each piece's texture
        spans at most one sprite at sixteen texels a block, as a vanilla block face is."""
        ps = [snap(p) for p in ps]
        # Newell's normal, which holds for a quad with one edge shrunk to a point, as a cap's centre is
        n = [0.0, 0.0, 0.0]
        for i in range(len(ps)):
            a, b = ps[i], ps[(i + 1) % len(ps)]
            n[0] += (a[1] - b[1]) * (a[2] + b[2])
            n[1] += (a[2] - b[2]) * (a[0] + b[0])
            n[2] += (a[0] - b[0]) * (a[1] + b[1])
        if dot(n, n) < 1e-10:
            return
        n = norm(tuple(n))
        # t runs up a wall (or north across a top), s to the right seen from outside
        if abs(n[1]) > 0.7:
            s_axis, t_axis = X_AXIS, (0, 0, -1 if n[1] > 0 else 1)
        else:
            t_axis = norm(sub(UP, mul(n, n[1])))
            s_axis = cross(t_axis, n)
        pts = [(p, dot(p, s_axis), dot(p, t_axis)) for p in ps]
        ss, ts = [p[1] for p in pts], [p[2] for p in pts]
        for i in range(math.floor(min(ss) + 1e-6), math.ceil(max(ss) - 1e-6)):
            for j in range(math.floor(min(ts) + 1e-6), math.ceil(max(ts) - 1e-6)):
                piece = pts
                for axis, bound, above in ((1, i, True), (1, i + 1, False), (2, j, True), (2, j + 1, False)):
                    piece = clip(piece, axis, bound, above)
                    if len(piece) < 3:
                        break
                else:
                    uv = [(p[1] - i, p[2] - j) for p in piece]
                    area = sum(uv[k][0] * uv[k - 1][1] - uv[k - 1][0] * uv[k][1] for k in range(len(uv)))
                    if abs(area) < 1e-5:
                        continue
                    # a fan of quads, the last a triangle with its fourth corner doubled
                    for k in range(1, len(piece) - 1, 2):
                        idx = [0, k, k + 1, min(k + 2, len(piece) - 1)]
                        self.quads.append((mat, [piece[m][0] for m in idx], [uv[m] for m in idx], n))

    def occupy(self, inside, lo, hi):
        """Marks every cell in the box lo..hi any of whose eight sample points the solid holds."""
        for x in range(math.floor(lo[0]), math.ceil(hi[0])):
            for y in range(math.floor(lo[1]), math.ceil(hi[1])):
                for z in range(math.floor(lo[2]), math.ceil(hi[2])):
                    if any(inside((x + a, y + b, z + c)) for a in (0.3, 0.7) for b in (0.3, 0.7) for c in (0.3, 0.7)):
                        self.cells.add((x, y, z))

    # a solid of revolution about an axis through `origin`: the profile is (radius, height along the axis) from one end to the other,
    # drawn as chamfered squares (or `draw`, a blockier profile); the cells it fills are the round solid's
    def revolve(self, mat, origin, axis, profile, seg=None, solid=True, inner_mat=None, u=None, arc=(0, TAU), draw=None):
        axis = norm(axis)
        u = norm(u) if u else norm(cross(axis, (0, 0, 1) if abs(axis[2]) < 0.9 else (1, 0, 0)))
        w = cross(axis, u)
        rmax = max(r for r, _ in profile)
        full = arc[1] - arc[0] >= TAU - 1e-9

        def ring(r):
            pts = octagon(r)
            if full:
                return pts + pts[:1]
            angle = lambda p: math.atan2(p[1], p[0]) % TAU or (TAU if arc[1] >= TAU - 1e-9 and p[1] == 0 else 0)
            return sorted((p for p in pts if arc[0] - 1e-9 <= angle(p) <= arc[1] + 1e-9), key=angle)

        def at(r, h, k):
            cu, cw = ring(r)[k]
            return add(add(origin, mul(axis, h)), add(mul(u, cu), mul(w, cw)))

        shape = draw if draw is not None else profile
        for (r0, h0), (r1, h1) in zip(shape, shape[1:]):
            if r0 < 1e-6 and r1 < 1e-6:
                continue
            if full and abs(h1 - h0) < 1e-9 and min(r0, r1) < 1e-6:
                # a flat cap is one polygon, so the block grid cuts it into a piece a block rather than a sliver a segment
                rim = [at(max(r0, r1), h0, k) for k in range(len(ring(1)) - 1)]
                self.quad(mat, rim if r1 < 1e-6 else rim[::-1])
                continue
            for k in range(len(ring(1)) - 1):
                ps = [at(r0, h0, k), at(r0, h0, k + 1), at(r1, h1, k + 1), at(r1, h1, k)]
                self.quad(mat, ps)
                if inner_mat:
                    self.quad(inner_mat, ps[::-1])
        if solid:
            hs = [h for _, h in profile]
            lo_h, hi_h = min(hs), max(hs)

            def radius(h):
                for (r0, h0), (r1, h1) in zip(profile, profile[1:]):
                    if min(h0, h1) - 1e-9 <= h <= max(h0, h1) + 1e-9 and abs(h1 - h0) > 1e-9:
                        return r0 + (r1 - r0) * (h - h0) / (h1 - h0)
                return max((r for r, hh in profile if abs(hh - h) < 1e-6), default=0)

            def inside(p):
                d = sub(p, origin)
                h = dot(d, axis)
                if not lo_h <= h <= hi_h:
                    return False
                radial = sub(d, mul(axis, h))
                return math.sqrt(dot(radial, radial)) <= radius(h)

            ends = [add(origin, mul(axis, lo_h)), add(origin, mul(axis, hi_h))]
            lo = tuple(min(e[i] for e in ends) - rmax for i in range(3))
            hi = tuple(max(e[i] for e in ends) + rmax for i in range(3))
            self.occupy(inside, lo, hi)

    def cylinder(self, mat, a, b, r, caps=True, solid=True, seg=None, draw=True):
        axis = sub(b, a)
        length = math.sqrt(dot(axis, axis))
        profile = ([(0, 0)] if caps else []) + [(r, 0), (r, length)] + ([(0, length)] if caps else [])
        self.revolve(mat, a, axis, profile, seg=seg, solid=solid, draw=None if draw else [])

    def dome(self, mat, centre, axis, r, height, solid=True, seg=None):
        """An ellipsoidal head, drawn as three stepped tiers; the cells are the quarter ellipse's from the rim to the crown."""
        n = 6
        profile = [(r * math.cos(math.pi / 2 * k / n), height * math.sin(math.pi / 2 * k / n)) for k in range(n + 1)]
        draw = [(r, 0), (r, 0.45 * height), (0.8 * r, 0.45 * height), (0.8 * r, 0.8 * height), (0.5 * r, 0.8 * height),
                (0.5 * r, height), (0, height)]
        self.revolve(mat, centre, axis, profile, seg=seg, solid=solid, draw=draw)

    def pipe(self, mat, points, r, solid=True, route=None):
        """A square pipe along axis-parallel runs (`route`, if the cells' `points` are not), the corner cube kept by the run that
        reaches it; the cells are a round pipe's along `points`."""
        for a, b in zip(points, points[1:]):
            self.cylinder(mat, a, b, r, caps=False, solid=solid, draw=False)
        route = route or points
        runs = list(zip(route, route[1:]))
        for k, (a, b) in enumerate(runs):
            d = norm(sub(b, a))
            if k > 0:
                a = add(a, mul(d, r))
            if k < len(runs) - 1:
                b = add(b, mul(d, r))
            lo = tuple(min(a[i], b[i]) - (0 if abs(d[i]) > 0.5 else r) for i in range(3))
            hi = tuple(max(a[i], b[i]) + (0 if abs(d[i]) > 0.5 else r) for i in range(3))
            self.box(mat, lo, hi, solid=False)

    def box(self, mat, lo, hi, solid=True, faces="nsewud"):
        x0, y0, z0 = lo
        x1, y1, z1 = hi
        if "n" in faces:
            self.quad(mat, [(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)])
        if "s" in faces:
            self.quad(mat, [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)])
        if "w" in faces:
            self.quad(mat, [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)])
        if "e" in faces:
            self.quad(mat, [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)])
        if "u" in faces:
            self.quad(mat, [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)])
        if "d" in faces:
            self.quad(mat, [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)])
        if solid:
            self.occupy(lambda p: x0 <= p[0] <= x1 and y0 <= p[1] <= y1 and z0 <= p[2] <= z1, lo, hi)

    def port(self, name, cell):
        self.cells.add(cell)
        self.ports[name] = list(cell)


# Authoring helper: the plants are laid out in (right, up, forward); north-facing, forward is -z.
def P(r, y, f):
    return (r, y, -f)


FWD = (0, 0, -1)


# ---- the reactor --------------------------------------------------------------------------------------------------------------------

def reactor():
    """A small one-loop PWR's primary circuit, 75 MW thermal: the vessel on its skirt with its closure head and control rod
    drives, a U-tube steam generator raised on legs beside it so the loop circulates by itself when the pump stops, the pressuriser
    behind them, the hot leg across, the cold leg down through the crossover to the coolant pump (the controller) and up again."""
    m = Plant()
    ins, steel, crd, pmp = "fission_insulation", "fission_structural", "fission_crdm", "fission_pump"
    vx, vf = -1.5, 3.5          # the vessel's axis
    sx, sf = 2.5, 3.5           # the steam generator's
    nozzle_y = 5.0
    # the vessel: a 2.9 m shell on its support skirt, the bottom head inside the skirt, the nozzle belt, flange, head and drives
    m.cylinder(steel, P(vx, 0, vf), P(vx, 1.1, vf), 1.2)
    m.revolve(ins, P(vx, 1.45, vf), UP, [(0, -1.45), (0.75, -1.26), (1.25, -0.72), (1.45, 0), (1.45, 3.1), (1.56, 3.2), (1.56, 4.0),
                                         (1.45, 4.1), (1.45, 4.55), (1.72, 4.55), (1.72, 4.95), (1.45, 4.95)], solid=True,
              draw=[(0, -1.2), (1.0, -1.2), (1.0, -0.75), (1.45, -0.75), (1.45, 3.1), (1.575, 3.1), (1.575, 4.05), (1.45, 4.05),
                    (1.45, 4.55), (1.75, 4.55), (1.75, 4.95), (1.45, 4.95)])
    m.dome(ins, P(vx, 6.4, vf), UP, 1.45, 0.95)
    for i in range(3):
        for j in range(3):
            cx, cf = vx + (i - 1) * 0.5, vf + (j - 1) * 0.5
            top = 9.125 if (i, j) != (1, 1) else 9.375
            m.box(crd, P(cx - 0.125, 6.8, cf + 0.125), P(cx + 0.125, top, cf - 0.125), solid=False)
            m.box(crd, P(cx - 0.1875, 7.5, cf + 0.1875), P(cx + 0.1875, 8.375, cf - 0.1875), solid=False)
    # the integrated head package: the drives' cooling shroud, a steel ring the drives stand inside, and its lift rig's three legs
    m.revolve(steel, P(vx, 8.55, vf), UP, [(1.0, 0), (1.0, 0.55), (0.92, 0.55), (0.92, 0), (1.0, 0)], solid=False)
    for k in range(3):
        a = TAU * k / 3 + 0.5
        lx, lf = vx + 0.9 * math.cos(a), vf + 0.9 * math.sin(a)
        m.box(steel, P(lx - 0.0625, 7.0, lf + 0.0625), P(lx + 0.0625, 8.55, lf - 0.0625), solid=False)
    m.occupy(lambda p: abs(p[0] - vx) < 1.0 and 6.4 <= p[1] <= 9.4 and abs(-p[2] - vf) < 1.0, (vx - 1, 6, -vf - 1), (vx + 1, 10, -vf + 1))
    # the steam generator: four legs, the channel head, the tube bundle's shell, the cone, the steam drum, its head and nozzles
    for dx in (-0.85, 0.85):
        for df in (-0.85, 0.85):
            m.box(steel, P(sx + dx - 0.2, 0, sf + df + 0.2), P(sx + dx + 0.2, 4.4, sf + df - 0.2))
    m.revolve(steel, P(sx, 4.1, sf), UP, [(0.75, 0), (1.25, 0), (1.25, 0.3), (0.75, 0.3), (0.75, 0)], solid=False)
    m.revolve(ins, P(sx, 5.0, sf), UP, [(0, -1.0), (0.55, -0.86), (0.9, -0.42), (1.0, 0), (1.0, 4.5), (1.45, 5.5), (1.45, 7.5)],
              draw=[(0, -0.9), (0.75, -0.9), (0.75, -0.45), (1.0, -0.45), (1.0, 4.5), (1.25, 4.5), (1.25, 5.0), (1.45, 5.0), (1.45, 7.5)])
    for y, r in ((6.5, 1.0), (8.5, 1.0), (11.25, 1.45)):
        m.revolve(steel, P(sx, y, sf), UP, [(r, 0), (r + 0.125, 0), (r + 0.125, 0.1875), (r, 0.1875)], solid=False)
    m.dome(ins, P(sx, 12.5, sf), UP, 1.45, 0.8)
    m.cylinder(ins, P(sx, 13.1, sf), P(sx, 13.7, sf), 0.32)
    m.cylinder(steel, P(sx, 13.5625, sf), P(sx, 13.75, sf), 0.5)
    m.cylinder(ins, P(sx + 1.3, 11.0, sf), P(sx + 1.95, 11.0, sf), 0.2)
    m.cylinder(steel, P(sx + 1.8125, 11.0, sf), P(sx + 1.9375, 11.0, sf), 0.3125)
    # the pressuriser on its skirt behind, its relief nozzles on top, its surge line down and across to the hot leg
    px, pf = 0.5, 6.5
    m.cylinder(steel, P(px, 0, pf), P(px, 3.0, pf), 0.5)
    m.revolve(ins, P(px, 3.4, pf), UP, [(0, -0.6), (0.45, -0.42), (0.65, 0), (0.65, 5.0)], draw=[(0, -0.4), (0.65, -0.4), (0.65, 5.0)])
    m.dome(ins, P(px, 8.4, pf), UP, 0.65, 0.6)
    for dx in (-0.25, 0.25):
        m.box(crd, P(px + dx - 0.0625, 8.8, pf + 0.0625), P(px + dx + 0.0625, 9.4, pf - 0.0625), solid=False)
    m.pipe(ins, [P(px, 2.8, pf), P(px, 2.6, pf - 0.4), P(px, 2.6, sf + 0.2), P(px, nozzle_y - 0.2, sf + 0.2)], 0.11,
           route=[P(px, 2.6, pf - 0.3), P(px, 2.6, sf + 0.2), P(px, nozzle_y - 0.2, sf + 0.2)])
    # the hot leg from the vessel's outlet nozzle into the steam generator's channel head
    m.cylinder(ins, P(vx + 1.4, nozzle_y, vf), P(sx - 0.4, nozzle_y, vf), 0.26, caps=False)
    # the cold leg: from the channel head's outlet down the crossover leg to the pump's suction, and from its discharge up to the inlet nozzle
    bend = P(sx - 0.2, 0.5, 0.5)
    m.pipe(ins, [P(sx - 0.2, 4.2, sf - 0.5), P(sx - 0.2, 0.4, sf - 0.5), bend.__class__((bend[0], 0.4, bend[2])), P(0.9, 0.4, 0.5)], 0.22)
    inlet = P(vx + 1.45 * 0.567, nozzle_y, vf - 1.45 * 0.824)
    m.pipe(ins, [P(0.1, 0.4, 0.5), P(-0.45, 0.4, 0.5), P(-0.45, nozzle_y, 0.5), inlet], 0.22,
           route=[P(0.1, 0.4, 0.5), P(-0.45, 0.4, 0.5), P(-0.45, nozzle_y, 0.5), P(-0.45, nozzle_y, 2.5)])
    # the reactor coolant pump, as they are built: the casing on the cold leg, the motor stand above and the vertical motor on top,
    # its terminal box facing whoever placed it
    m.revolve(pmp, P(0.5, 0.05, 0.5), UP, [(0, 0), (0.3, 0), (0.46, 0.15), (0.46, 0.55), (0.3, 0.7), (0.24, 0.7)], solid=False)
    m.cylinder(steel, P(0.5, 0.7, 0.5), P(0.5, 1.05, 0.5), 0.25, solid=False)
    m.cylinder(pmp, P(0.5, 1.05, 0.5), P(0.5, 1.9, 0.5), 0.4)
    m.cylinder(steel, P(0.5, 1.9, 0.5), P(0.5, 2.0, 0.5), 0.3125, solid=False)
    m.box(steel, P(0.3, 1.25, 0.12), P(0.7, 1.6, -0.05), solid=False)
    m.cells.discard((0, 0, 0))
    m.port("steam", (2, 13, -4))
    m.port("feedwater", (4, 11, -4))
    m.port("head", (-2, 9, -4))
    return m


# ---- the turbine ----------------------------------------------------------------------------------------------------------------

def turbine():
    """A 26 MW turbine-generator: the generator (the controller, at its terminal end), the coupling, a double-flow low-pressure turbine
    over its condenser, the high-pressure turbine on its pedestal, the crossover pipes between them and the main stop and control
    valves at the steam end. The shaft runs at the controller's height, three metres off the turbine hall's floor."""
    m = Plant()
    cas, fl, gen, cond, steel = "fission_turbine_casing", "fission_flange", "fission_generator", "fission_condenser", "fission_structural"
    ins, conc = "fission_insulation", "fission_concrete"
    ax, ay = 0.5, 0.5     # the shaft's line
    # the generator: stator frame, end shields, feet on its foundation, the cooler housing on top, the terminal box and bushings at the back
    m.cylinder(gen, P(ax, ay, 0.15), P(ax, ay, 3.6), 1.35, caps=False)
    m.revolve(cas, P(ax, ay, 0.15), FWD, [(0, 0), (1.35, 0)], solid=False)
    m.revolve(cas, P(ax, ay, 3.6), FWD, [(1.35, 0), (0, 0)], solid=False)
    m.cylinder(cas, P(ax, ay, 0.0), P(ax, ay, 0.15), 0.95)
    m.cylinder(cas, P(ax, ay, 3.6), P(ax, ay, 3.8), 0.95)
    m.box(conc, P(-1.0, -3.0, 3.8), P(2.0, -0.85, 0.0))
    m.box(gen, P(-0.4, 1.7, 3.2), P(1.4, 2.2, 0.5))
    for dx in (0.15, 0.5, 0.85):
        m.box("fission_porcelain", P(dx - 0.0625, -0.3125, -0.02), P(dx + 0.0625, -0.1875, -0.375), solid=False)
    m.box(steel, P(-0.05, -0.6, 0.02), P(1.05, 0.05, -0.05), solid=False)
    # the generator's outboard bearing pedestal; the shaft and the coupling past it are drawn turning by the renderer
    m.box(steel, P(0.05, -3.0, 4.05), P(0.95, -0.05, 3.8))
    m.cylinder(steel, P(ax, ay, 3.8), P(ax, ay, 4.05), 0.38)
    # the low-pressure turbine: the exhaust hood below the joint, the hood above it, the joint's flange and the bearing cones at its ends
    lp0, lp1 = 4.6, 8.4
    m.box(cas, P(-1.8, -1.0, lp1), P(2.8, ay - 0.05, lp0))
    # the hood: the upper half of a cylinder about the shaft, from +x over the top to -x (u is +x, w comes out as -y)
    m.revolve(cas, P(ax, ay, lp0), FWD, [(0, 0), (2.3, 0), (2.3, lp1 - lp0), (0, lp1 - lp0)], seg=16, solid=False, u=X_AXIS, arc=(math.pi, TAU))
    for f in (5.5, 7.5):
        m.revolve(fl, P(ax, ay, f), FWD, [(2.3, 0), (2.4375, 0), (2.4375, 0.125), (2.3, 0.125)], solid=False, u=X_AXIS, arc=(math.pi, TAU))
    m.box(cas, P(-1.8, ay, lp1), P(2.8, 2.8, lp0), solid=True, faces="")
    m.box(fl, P(-1.95, ay - 0.08, lp1 + 0.1), P(2.95, ay + 0.08, lp0 - 0.1), solid=False)
    m.cylinder(cas, P(ax, ay, lp0 - 0.15), P(ax, ay, lp0), 0.7)
    m.cylinder(cas, P(ax, ay, lp1), P(ax, ay, lp1 + 0.15), 0.7)
    # the condenser below: its shell, the two-pass waterboxes on the left with their nozzles, the hotwell on the right
    m.box(cond, P(-1.8, -3.0, lp1 + 0.2), P(2.8, -1.0, lp0 - 0.2))
    for f0, f1 in ((lp0, 6.35), (6.65, lp1)):
        m.revolve(cond, P(-1.8, -2.0, f0), FWD, [(0, 0), (0.75, 0), (0.75, f1 - f0), (0, f1 - f0)], seg=16)
        m.revolve(fl, P(-1.8, -2.0, f0 + 0.125), FWD, [(0.75, 0), (0.875, 0), (0.875, 0.125), (0.75, 0.125)], solid=False)
    m.cylinder(ins, P(-2.4, -2.5, 5.5), P(-3.0, -2.5, 5.5), 0.3)
    m.cylinder(ins, P(-2.4, -2.5, 7.5), P(-3.0, -2.5, 7.5), 0.3)
    m.box(cond, P(2.8, -3.0, 6.9), P(3.35, -2.2, 6.1))
    m.cylinder(ins, P(3.35, -2.6, 6.5), P(3.95, -2.6, 6.5), 0.18)
    # the bearing pedestal between the low- and high-pressure turbines
    m.box(steel, P(0.05, -3.0, 9.0), P(0.95, -0.05, 8.5))
    # the high-pressure turbine on its concrete pedestal: barrel, conical ends, joint flange
    hp0, hp1 = 9.0, 11.4
    m.box(conc, P(-0.6, -3.0, hp1), P(1.6, -0.7, hp0))
    m.revolve(cas, P(ax, ay, hp0), FWD, [(0, 0), (0.55, 0), (1.15, 0.45), (1.15, hp1 - hp0 - 0.45), (0.55, hp1 - hp0), (0, hp1 - hp0)], seg=24)
    m.box(fl, P(-0.72, ay - 0.07, hp1 - 0.4), P(1.72, ay + 0.07, hp0 + 0.4), solid=False)
    # the crossover pipes, one each side, from the high-pressure exhaust over to the low-pressure turbine's inlet
    for dx in (-0.15, 1.15):
        m.pipe(ins, [P(dx, 1.3, 10.2), P(dx, 3.0, 10.2), P(dx, 3.0, 6.5), P(dx, 2.6, 6.5)], 0.3)
    # the main stop and control valves and their actuators, on blocks to the floor, the steam header between them and its inlet nozzle
    for vx in (-1.0, 2.0):
        m.box(conc, P(vx - 0.45, -3.0, 12.55), P(vx + 0.45, -1.0, 11.65))
        m.cylinder(ins, P(vx, -1.0, 12.1), P(vx, 1.1, 12.1), 0.4)
        m.cylinder("fission_structural", P(vx, 1.1, 12.1), P(vx, 1.3, 12.1), 0.3125, solid=False)
        m.cylinder("fission_actuator", P(vx, 1.3, 12.1), P(vx, 2.1, 12.1), 0.25, solid=False)
        m.pipe(ins, [P(vx, 0.5, 11.85), P(vx, 0.5, 11.2), P(ax + (0.55 if vx > 0 else -0.55), ay, 11.2)], 0.2)
    m.cylinder(ins, P(-1.0, -0.6, 12.1), P(2.0, -0.6, 12.1), 0.25, caps=False)
    m.cylinder(ins, P(0.5, -0.6, 12.1), P(0.5, 0.75, 12.5), 0.22, draw=False)
    m.cylinder(ins, P(0.5, -0.6, 12.5), P(0.5, 0.75, 12.5), 0.22)
    m.cylinder(steel, P(0.5, 0.7, 12.5), P(0.5, 0.95, 12.5), 0.34)
    m.cells.discard((0, 0, 0))
    m.port("steam", (0, 0, -13))
    m.port("circulating_in", (-3, -3, -6))
    m.port("circulating_out", (-3, -3, -8))
    m.port("condensate", (3, -3, -7))
    return m


# ---- the cooling tower ------------------------------------------------------------------------------------------------------------

TOWER_CENTRE = (0.5, 15.0)     # (right, forward)
SHELL_FROM, THROAT_Y, TOP_Y, THROAT_R, BASE_R = 3.0, 28.0, 36.0, 8.4, 14.0
SHELL_B = (THROAT_Y - SHELL_FROM) / math.sqrt((BASE_R / THROAT_R) ** 2 - 1)


def tower_radius(y):
    return THROAT_R * math.sqrt(1 + ((y - THROAT_Y) / SHELL_B) ** 2)


def cooling_tower():
    """A natural-draft hyperbolic tower 36 m high and 28 m across at its base, its throat 17 m across three quarters up: the shell of
    revolution of a hyperbola, standing on raker columns over the air inlet above the pond, the PVC fill and the hot-water riser inside."""
    m = Plant()
    conc, inner = "fission_concrete", "fission_concrete_inner"
    cr, cf = TOWER_CENTRE
    centre = P(cr, 0, cf)
    seg = 72
    thick = 0.3
    # the shell in one-metre lifts, each a chamfered square ring stepped in or out from the one below
    outer = []
    for y in range(int(SHELL_FROM), int(TOP_Y)):
        r = round(tower_radius(y + 0.5) * 8) / 8
        outer += [(r, y), (r, y + 1)]
    m.revolve(conc, centre, UP, outer, seg=seg, solid=False)
    m.revolve(inner, centre, UP, [(r - thick, y) for r, y in outer][::-1], seg=seg, solid=False)
    # the lip at the top and the ring beam at the foot
    top = outer[-1][0]
    m.revolve(conc, centre, UP, [(top - thick, TOP_Y - 0.25), (top + 0.25, TOP_Y - 0.25), (top + 0.25, TOP_Y + 0.25),
                                 (top - thick, TOP_Y + 0.25), (top - thick, TOP_Y - 0.25)], seg=seg, solid=False)
    m.revolve(conc, centre, UP, [(BASE_R + 0.2, SHELL_FROM - 0.5), (BASE_R + 0.2, SHELL_FROM), (BASE_R - thick, SHELL_FROM),
                                 (BASE_R - thick - 0.2, SHELL_FROM - 0.5), (BASE_R + 0.2, SHELL_FROM - 0.5)], seg=seg, solid=False)
    # the columns from the pond's rim to the ring beam, paired, along the ring beam's flats and chamfers
    ring = octagon(BASE_R)
    for (a0, b0), (a1, b1) in zip(ring, ring[1:] + ring[:1]):
        for k in (0.25, 0.75):
            x, f = cr + a0 + (a1 - a0) * k, cf + b0 + (b1 - b0) * k
            for d in (-0.375, 0.375):
                c = (x + d * (a1 - a0) / math.hypot(a1 - a0, b1 - b0), f + d * (b1 - b0) / math.hypot(a1 - a0, b1 - b0))
                m.box(conc, P(c[0] - 0.1875, 0.8, c[1] + 0.1875), P(c[0] + 0.1875, SHELL_FROM - 0.5, c[1] - 0.1875), solid=False)
    # the pond's rim wall and the water inside
    m.revolve(conc, centre, UP, [(BASE_R + 0.8, 0), (BASE_R + 0.8, 0.8), (BASE_R - 0.1, 0.8), (BASE_R - 0.1, 0.55)], seg=seg, solid=False)
    m.revolve("fission_water", centre, UP, [(BASE_R - 0.1, 0.55), (0, 0.55)], seg=seg, solid=False)
    # the fill a metre deep over the inlet, and the drift eliminators above it
    fill_r = tower_radius(4.0) - thick - 0.1
    m.revolve("fission_fill", centre, UP, [(0, 3.4), (fill_r, 3.4), (fill_r, 4.4), (0, 4.4)], seg=seg, solid=False)
    # the hot-water riser from the inlet up the inside of the rim to the distribution header over the fill
    m.pipe("fission_insulation", [P(2.5, 0.8, 1.2), P(2.5, 5.0, 1.2), P(cr, 5.0, cf)], 0.35, solid=False,
           route=[P(2.5, 0.8, 1.2), P(2.5, 5.0, 1.2), P(2.5, 5.0, cf), P(cr, 5.0, cf)])
    m.cylinder("fission_structural", P(cr, 0, cf), P(cr, 5.0, cf), 0.25, solid=False)
    # cells: the shell, a ring each metre up; the ring beam; the rim wall
    for y in range(int(SHELL_FROM) - 1, int(TOP_Y)):
        r = tower_radius(min(TOP_Y, max(SHELL_FROM, y + 0.5)))
        for x in range(math.floor(cr - r - 2), math.ceil(cr + r + 2)):
            for z in range(math.floor(-cf - r - 2), math.ceil(-cf + r + 2)):
                d = math.hypot(x + 0.5 - cr, -(z + 0.5) - cf)
                if abs(d - (r - thick / 2)) <= 0.62:
                    m.cells.add((x, y, z))
    rim = set()
    for x in range(math.floor(cr - BASE_R - 2), math.ceil(cr + BASE_R + 2)):
        for z in range(math.floor(-cf - BASE_R - 2), math.ceil(-cf + BASE_R + 2)):
            d = math.hypot(x + 0.5 - cr, -(z + 0.5) - cf)
            if abs(d - (BASE_R + 0.35)) <= 0.62:
                rim.add((x, 0, z))
    m.cells |= rim
    m.cells.discard((0, 0, 0))
    m.port("inlet", (2, 0, -1))
    return m


# ---- output ---------------------------------------------------------------------------------------------------------------------

def write_obj(name, plant):
    lines = [f"# {name}: generated by tools/paint_fission.py", f"mtllib {name}.mtl"]
    by_mat = {}
    for q in plant.quads:
        by_mat.setdefault(q[0], []).append(q)
    v = 0
    body = []
    for mat, quads in sorted(by_mat.items()):
        body.append(f"usemtl {mat}")
        for _, ps, uv, n in quads:
            for p in ps:
                body.append("v %.4f %.4f %.4f" % p)
            for t in uv:
                body.append("vt %.4f %.4f" % t)
            body.append("vn %.4f %.4f %.4f" % n)
            v += 4
            n_index = v // 4
            body.append("f " + " ".join(f"{v - 3 + k}/{v - 3 + k}/{n_index}" for k in range(4)))
    (MODELS / "block" / f"{name}.obj").write_text("\n".join(lines + body) + "\n")
    mtl = []
    for mat in sorted(by_mat):
        mtl += [f"newmtl {mat}", f"map_Kd fundamentals:block/{mat}", ""]
    (MODELS / "block" / f"{name}.mtl").write_text("\n".join(mtl))
    write(MODELS / "block" / f"{name}_mesh.json", {"loader": "neoforge:obj", "model": f"fundamentals:models/block/{name}.obj",
                                                   "flip_v": True, "automatic_culling": False, "emissive_ambient": False,
                                                   "textures": {"particle": f"fundamentals:block/{sorted(by_mat)[0]}"}})


def coupling():
    """The shaft between the generator and the low-pressure turbine and its bolted coupling, turned about the shaft by the renderer."""
    m = Plant()
    ax, ay = 0.5, 0.5
    m.cylinder("fission_shaft", P(ax, ay, 4.0), P(ax, ay, 4.625), 0.1875, solid=False)
    for f0 in (4.1875, 4.3125):
        m.cylinder("fission_flange", P(ax, ay, f0), P(ax, ay, f0 + 0.125), 0.375, solid=False)
    for x, y in ((ax - 0.25, ay), (ax + 0.25, ay), (ax, ay - 0.25), (ax, ay + 0.25)):
        m.box("fission_shaft", P(x - 0.0625, y - 0.0625, 4.5), P(x + 0.0625, y + 0.0625, 4.125), solid=False)
    return m


PLANTS = {"pressurised_water_reactor": reactor, "steam_turbine": turbine, "cooling_tower": cooling_tower}
PARTICLE = {"pressurised_water_reactor": "fission_insulation", "steam_turbine": "fission_turbine_casing", "cooling_tower": "fission_concrete"}


def main():
    for name, paint in TEXTURE_SET.items():
        paint().save(BLOCK / f"{name}.png")
    for name, paint in ITEM_SET.items():
        paint().save(ITEM / f"{name}.png")
        write(MODELS / "item" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"fundamentals:item/{name}"}})
    structures = {}
    for name, build in PLANTS.items():
        plant = build()
        write_obj(name, plant)
        structures[name] = {"cells": sorted(list(c) for c in plant.cells), "ports": plant.ports,
                            # the tower's shell above its rim is too many blocks to give each a block entity; it is only collision
                            "shell_from_y": 1 if name == "cooling_tower" else 1000}
        # the controller's own block model is empty: the renderer draws the plant
        write(MODELS / "block" / f"{name}.json", {"textures": {"particle": f"fundamentals:block/{PARTICLE[name]}"}})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {f"facing={f}": {"model": f"fundamentals:block/{name}"}
                                                                 for f in ("north", "east", "south", "west")}})
    write_obj("steam_turbine_coupling", coupling())
    # one line a structure: thousands of cells would make an indented file of hundreds of kilobytes
    (DATA / "fission").mkdir(parents=True, exist_ok=True)
    (DATA / "fission/structures.json").write_text("{\n" + ",\n".join(f"  {json.dumps(k)}: {json.dumps(v, separators=(',', ':'))}"
                                                                    for k, v in structures.items()) + "\n}\n")
    for name, particle in (("plant_part", "fission_insulation"), ("plant_shell", "fission_concrete")):
        write(MODELS / "block" / f"{name}.json", {"textures": {"particle": f"fundamentals:block/{particle}"}})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"fundamentals:block/{name}"}}})
    write(MODELS / "block/corium.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "fundamentals:block/corium"}})
    write(ASSETS / "blockstates/corium.json", {"variants": {"": {"model": "fundamentals:block/corium"}}})
    write(MODELS / "item/corium.json", {"parent": "fundamentals:block/corium"})
    print("painted the fission plant: " + ", ".join(f"{n} {len(s['cells'])} cells" for n, s in structures.items()))


if __name__ == "__main__":
    main()
