#!/usr/bin/env python3
"""Safety glass, polycarbonate and the blast door: glass that stays see-through, its panes' edges, and the door's 3x3 face."""
import random

from PIL import Image

from paint_separation import STEEL, TEXTURES, heap

CLEAR = (0, 0, 0, 0)


def frame(img, edge, light, dark, width=1):
    """Vanilla glass's rim: lit along the top and left, shaded along the bottom and right."""
    n = img.width
    for i in range(n):
        for w in range(width):
            img.putpixel((i, w), light)
            img.putpixel((w, i), light)
            img.putpixel((i, n - 1 - w), dark)
            img.putpixel((n - 1 - w, i), dark)
    img.putpixel((n - 1, 0), edge)
    img.putpixel((0, n - 1), edge)


def streaks(img, colour, marks=((4, 2, 3), (2, 4, 1), (13, 12, 2))):
    """Short diagonal glints, as on vanilla glass."""
    for x, y, length in marks:
        for k in range(length):
            img.putpixel((x - k, y + k), colour)


def borosilicate():
    # Pyrex-type glass: water-clear, with the faint green-yellow of its edge where it is thick
    img = Image.new("RGBA", (16, 16), (232, 240, 228, 18))
    frame(img, (186, 204, 184, 255), (226, 236, 222, 255), (168, 186, 166, 255))
    streaks(img, (246, 250, 244, 200))
    return img


def tempered():
    # Toughened glass shows the quench pattern of its air jets, a grid of faint spots, under polarised light and a low sun
    img = Image.new("RGBA", (16, 16), (226, 232, 236, 14))
    for y in range(1, 15):
        for x in range(1, 15):
            dx, dy = (x - 1) % 5 - 2, (y - 1) % 5 - 2
            if dx * dx + dy * dy <= 1:
                img.putpixel((x, y), (150, 172, 200, 96))
    frame(img, (150, 162, 172, 255), (214, 222, 228, 255), (136, 148, 160, 255))
    streaks(img, (244, 248, 252, 210))
    return img


def laminated():
    # A sandwich of tempered glass and polycarbonate an inch and a half thick: green-blue through it, darker at the double rim
    img = Image.new("RGBA", (16, 16), (150, 196, 186, 70))
    frame(img, (64, 98, 92, 255), (150, 192, 182, 255), (70, 110, 102, 255), width=2)
    for i in range(2, 14):
        img.putpixel((i, 2), (112, 158, 148, 150))
        img.putpixel((2, i), (112, 158, 148, 150))
    streaks(img, (226, 244, 238, 190), ((6, 3, 3), (4, 5, 1), (12, 10, 2)))
    return img


def sapphire_window():
    # A sapphire disc set in a steel bezel with eight bolts: the viewport of a pressure hull or a furnace
    img = Image.new("RGBA", (16, 16), CLEAR)
    steel = [STEEL[i] + (255,) for i in range(len(STEEL))]
    for y in range(16):
        for x in range(16):
            r2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if r2 <= 4.6 ** 2:
                glint = x + y in (8, 9) and r2 < 3.8 ** 2
                img.putpixel((x, y), (236, 244, 252, 190) if glint else (176, 200, 232, 64))
            elif r2 <= 5.6 ** 2:
                img.putpixel((x, y), steel[3] if x + y < 15 else steel[1])
            else:
                lit = x == 0 or y == 0
                img.putpixel((x, y), steel[6] if lit else steel[0] if x == 15 or y == 15 else steel[4] if (x + y) % 7 else steel[5])
    for x, y in ((2, 2), (7, 1), (13, 2), (14, 7), (13, 13), (8, 14), (2, 13), (1, 8)):
        img.putpixel((x, y), steel[7])
        img.putpixel((min(15, x + 1), min(15, y + 1)), steel[0])
    return img


def pane_edge(colour):
    # what a pane shows on its thin edges: the glass seen end on is its own colour, dense
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(16):
        for x in range(7, 9):
            img.putpixel((x, y), colour)
    return img


def hot(img, fill=True):
    """Glass at 620 °C, glowing a dull orange."""
    out = Image.new("RGBA", img.size)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            lum = (r + g + b) / 765
            out.putpixel((x, y), (min(255, int(200 + 55 * lum)), int(70 + 110 * lum), int(20 + 40 * lum), a) if a else (236, 120, 40, 80) if fill else (0, 0, 0, 0))
    return out


def sheet(fill, rim):
    # a clear sheet seen in perspective: a parallelogram, lit edge on top
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(4, 13):
        for x in range(2 + (12 - y) // 3, 13 + (12 - y) // 3):
            edge = y in (4, 12) or x in (2 + (12 - y) // 3, 12 + (12 - y) // 3)
            img.putpixel((x, y), rim if edge else fill)
    for x, y in ((7, 6), (8, 6), (6, 7)):
        img.putpixel((x, y), (250, 252, 255, 230))
    return img


def riot_shield():
    """32x32 for the shield model: front 12x22 at (0,0), back at (12,0), rim strips at (24,0), the grip at (26,0)."""
    img = Image.new("RGBA", (32, 32), CLEAR)
    clear, rim, glint, band = (200, 214, 226, 70), (34, 36, 40, 255), (246, 250, 255, 170), (226, 228, 230, 200)
    for ox in (0, 12):
        for y in range(22):
            for x in range(12):
                edge = x in (0, 11) or y in (0, 21)
                img.putpixel((ox + x, y), rim if edge else band if y in (15, 16) else clear)
        for k in range(5):
            img.putpixel((ox + 3 + k, 3 + k), glint)
            img.putpixel((ox + 2 + k, 4 + k), glint)
    for y in range(22):
        img.putpixel((24, y), rim)
        img.putpixel((25, y), (58, 60, 66, 255))
    for y in range(8):
        for x in range(26, 32):
            img.putpixel((x, y), (48, 50, 56, 255) if (x + y) % 3 else (70, 72, 80, 255))
    return img


def hazard(x, y):
    return (226, 178, 26, 255) if (x + y) // 3 % 2 == 0 else (24, 24, 26, 255)


# the blast door after Ad Astra's reinforced door, a shade darker and without its windows (Will, 2026-11-28): dark gunmetal plate
GUNMETAL = [(18, 18, 21), (27, 27, 31), (36, 36, 41), (46, 46, 52), (57, 57, 64), (70, 70, 78), (86, 86, 95), (108, 108, 118)]


def door_plates(img, rng):
    """Two leaves, each two bevelled plates with a brushed diagonal sheen and a rivet at each corner, a grooved rib band
    across their middle, and the leaves meeting in an interlocking toothed seam."""
    n = img.width
    for y in range(n):
        for x in range(n):
            img.putpixel((x, y), GUNMETAL[2] + (255,))
    # three plates a leaf; the rib bands between them sit under the door's two raised ribs (rows 12-15 and 32-35)
    for leaf in (0, 24):
        for y0, y1 in ((2, 12), (16, 32), (36, 46)):
            for y in range(y0, y1):
                for x in range(leaf + 3, leaf + 21):
                    tone = 3 + (1 if (x + y) % 9 in (0, 1) else 0) + rng.choice((0, 0, 0, 0, -1))
                    if y == y0 or x == leaf + 3:
                        tone = 6
                    elif y == y1 - 1 or x == leaf + 20:
                        tone = 1
                    img.putpixel((x, y), GUNMETAL[tone] + (255,))
            for x, y in ((leaf + 5, y0 + 2), (leaf + 18, y0 + 2), (leaf + 5, y1 - 3), (leaf + 18, y1 - 3)):
                img.putpixel((x, y), GUNMETAL[7] + (255,))
                img.putpixel((x + 1, y + 1), GUNMETAL[0] + (255,))
        for band in (12, 32):
            for y in range(band, band + 4):
                for x in range(leaf + 2, leaf + 22):
                    img.putpixel((x, y), GUNMETAL[1 if y in (band, band + 3) else 4 if (x - leaf) % 3 == 0 else 2] + (255,))
        # each leaf's frame: a lit edge, a dark one
        for y in range(n):
            img.putpixel((leaf, y), GUNMETAL[5] + (255,))
            img.putpixel((leaf + 1, y), GUNMETAL[3] + (255,))
            img.putpixel((leaf + 22, y), GUNMETAL[1] + (255,))
    # the seam: teeth from each leaf locking into the other's
    for y in range(n):
        left = (y // 4) % 2 == 0
        for x in (22, 23, 24, 25):
            mine = x < 24
            tooth = left if mine else not left
            img.putpixel((x, y), GUNMETAL[(4 if mine else 3) if tooth else 0] + (255,))
    for x in range(n):
        img.putpixel((x, 0), GUNMETAL[6] + (255,))
        img.putpixel((x, n - 1), GUNMETAL[0] + (255,))


def door_face():
    """The whole closed 3x3 door, 48 px square, its outer face: plate, rib and toothed seam, no windows."""
    img = Image.new("RGBA", (48, 48))
    door_plates(img, random.Random("blast door"))
    return img


def door_back():
    """The inner face: the same plate, each leaf with an access panel open on its circuitry, green board, copper traces,
    a chip or two and the lock's status lights."""
    img = Image.new("RGBA", (48, 48))
    rng = random.Random("blast door back")
    door_plates(img, rng)
    BOARD, TRACE, CHIP, LIT = [(20, 62, 36), (28, 84, 46)], [(176, 120, 52), (214, 156, 72)], [(16, 16, 18), (52, 52, 58)], [(220, 52, 40), (80, 220, 90), (240, 190, 60)]
    for leaf in (0, 24):
        x0, x1, y0, y1 = leaf + 6, leaf + 18, 18, 30
        for y in range(y0, y1):
            for x in range(x0, x1):
                edge = x in (x0, x1 - 1) or y in (y0, y1 - 1)
                img.putpixel((x, y), (GUNMETAL[1] if edge else BOARD[(x + y) % 2 == 0 and rng.random() < 0.3]) + (255,))
        # traces: runs along the board, turning at right angles
        for y in (y0 + 3, y0 + 7, y0 + 10):
            for x in range(x0 + 1, x1 - 1):
                if rng.random() < 0.75:
                    img.putpixel((x, y), TRACE[x % 3 == 0] + (255,))
        for x in (x0 + 3, x0 + 8):
            for y in range(y0 + 1, y1 - 1):
                if rng.random() < 0.6:
                    img.putpixel((x, y), TRACE[0] + (255,))
        # a chip and its legs
        for y in range(y0 + 4, y0 + 7):
            for x in range(x0 + 4, x0 + 8):
                img.putpixel((x, y), CHIP[y == y0 + 4] + (255,))
        # the status lights over the panel
        for i, x in enumerate((x0 + 2, x0 + 5, x0 + 8)):
            img.putpixel((x, y0 - 2), LIT[i] + (255,))
    return img


def alarm_tube(part):
    """The alarm tube's textures: its brass cap, and its envelope dark (a grey filament behind smoked glass) or lit (red-orange, hot at the core)."""
    img = Image.new("RGBA", (16, 16))
    rng = random.Random("alarm tube " + part)
    for y in range(16):
        for x in range(16):
            if part == "cap":
                c = [(122, 88, 40), (168, 124, 58), (204, 160, 82), (232, 196, 120)][(1 if y % 4 == 0 else 2) + rng.choice((0, 0, -1, 1))]
            else:
                core = abs(x - 7.5) < 2 and 3 <= y <= 12
                if part == "bulb":
                    c = (96, 96, 92) if core and x in (7, 8) else (54, 46, 44) if (x + y) % 7 else (78, 66, 62)
                else:
                    c = (255, 236, 170) if core and x in (7, 8) else (255, 120, 60) if core else (226, 54, 36) if (x + y) % 7 else (250, 96, 70)
            img.putpixel((x, y), c + (255,))
    return img


def door_icon():
    """The item: the closed door in small, two dark gunmetal leaves with a rib across them, meeting in a toothed seam."""
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(1, 16):
        for x in range(1, 15):
            tone = 6 if y == 1 else 1 if x in (1, 14) or y == 15 else 2 if y in (7, 9) else 4 if (x + y) % 6 else 5
            img.putpixel((x, y), GUNMETAL[tone] + (255,))
    for y in range(2, 15):
        left = (y // 2) % 2 == 0
        img.putpixel((7, y), GUNMETAL[4 if left else 0] + (255,))
        img.putpixel((8, y), GUNMETAL[0 if left else 3] + (255,))
    for x in (3, 12):
        for y in (3, 12):
            img.putpixel((x, y), GUNMETAL[7] + (255,))
    return img


def door_edge():
    """The leaves' edges and the frame's sides: dark ribbed gunmetal."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), GUNMETAL[1 if x in (0, 15) else 3 if y % 4 else 2] + (255,))
    return img


def main():
    glasses = {"borosilicate_glass": (borosilicate(), (196, 214, 194, 230)), "tempered_glass": (tempered(), (170, 186, 198, 230)),
               "laminated_glass": (laminated(), (88, 132, 122, 255))}
    for name, (img, edge) in glasses.items():
        img.save(TEXTURES / f"block/{name}.png")
        pane_edge(edge).save(TEXTURES / f"block/{name}_pane_top.png")
    sapphire_window().save(TEXTURES / "block/sapphire_window.png")
    door_face().save(TEXTURES / "block/blast_door.png")
    door_back().save(TEXTURES / "block/blast_door_back.png")
    for part, name in (("cap", "alarm_tube_cap"), ("bulb", "alarm_tube_bulb"), ("lit", "alarm_tube_bulb_lit")):
        alarm_tube(part).save(TEXTURES / f"block/{name}.png")
    door_edge().save(TEXTURES / "block/blast_door_edge.png")
    door_icon().save(TEXTURES / "item/blast_door.png")
    riot_shield().save(TEXTURES / "item/riot_shield.png")
    vanilla_like = Image.new("RGBA", (16, 16), CLEAR)
    frame(vanilla_like, (168, 168, 168, 255), (208, 208, 208, 255), (139, 139, 139, 255))
    streaks(vanilla_like, (208, 208, 208, 255))
    hot(vanilla_like).save(TEXTURES / "item/hot_glass.png")
    # a pane cut to size, seen edge-on in the furnace's glow
    pane = Image.new("RGBA", (16, 16), CLEAR)
    for y in range(1, 15):
        for x in range(6, 10):
            pane.putpixel((x, y), (208, 208, 208, 255) if x in (6, 9) or y in (1, 14) else (190, 190, 190, 150))
    hot(pane, fill=False).save(TEXTURES / "item/hot_glass_pane.png")
    heap("bisphenol_a", (255, 255, 255), (236, 234, 226), (184, 182, 172)).save(TEXTURES / "item/bisphenol_a.png")
    heap("polycarbonate_resin", (244, 248, 252), (214, 224, 232), (160, 172, 184)).save(TEXTURES / "item/polycarbonate_resin.png")
    sheet((206, 220, 232, 90), (150, 166, 182, 230)).save(TEXTURES / "item/polycarbonate_sheet.png")
    print("glass textures written")


if __name__ == "__main__":
    main()
