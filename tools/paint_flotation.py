#!/usr/bin/env python3
import random

from PIL import Image

from common import TEXTURES

# lead-grey mineral froth over the cells; denser, darker concentrate in the launder
FROTH = ((140, 144, 150), (226, 228, 230), (180, 184, 190), (164, 168, 174), (255, 255, 255))
LAUNDER = ((72, 75, 80), (164, 168, 174), (118, 122, 128), (100, 104, 110), (230, 232, 234))
PAINT = [(62, 92, 80), (70, 102, 89), (77, 110, 96), (84, 118, 103)]
SEAM, RIVET, RIVET_SHADE = (44, 64, 56), (128, 156, 142), (38, 54, 48)


def froth(colours, seed, radii):
    """Round bubbles crowded together, each a bright film round a clear grey middle with a glint at its upper left; tiles."""
    gap, film, body, shade, glint = colours
    rng = random.Random(seed)
    placed = []
    for r in radii:
        for _ in range(400):
            c = (rng.uniform(0, 16), rng.uniform(0, 16))
            if all(wrap(c, o) >= r + q + 0.4 for o, q in placed):
                placed.append((c, r))
                break
    img = Image.new("RGBA", (16, 16), gap + (255,))
    for (cx, cy), r in placed:
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            for y in range(int(cy - r) - 1, int(cy + r) + 2):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                d = (dx * dx + dy * dy) ** 0.5
                if d > r:
                    continue
                colour = film if d > r - 1 or r < 1.5 else shade if dx + dy > 0.8 else body
                img.putpixel((x % 16, y % 16), colour + (255,))
        if r >= 1.5:
            img.putpixel((int(cx - r / 2) % 16, int(cy - r / 2) % 16), glint + (255,))
    return img


def wrap(a, b):
    dx, dy = abs(a[0] - b[0]), abs(a[1] - b[1])
    return ((min(dx, 16 - dx)) ** 2 + (min(dy, 16 - dy)) ** 2) ** 0.5


def tank():
    """Painted steel plate: one plate a block, a seam down the right and along the bottom with rivets on it."""
    img = Image.new("RGBA", (16, 16))
    rng = random.Random("tank")
    for x in range(16):
        streak = rng.choice((0, 0, 1, -1))
        for y in range(16):
            img.putpixel((x, y), PAINT[max(0, min(3, 2 + streak + rng.choice((0, 0, 0, -1))))] + (255,))
    for i in range(16):
        img.putpixel((15, i), SEAM + (255,))
        img.putpixel((i, 15), SEAM + (255,))
    for i in (2, 7, 12):
        img.putpixel((i, 13), RIVET + (255,))
        img.putpixel((i + 1, 14), RIVET_SHADE + (255,))
        img.putpixel((13, i), RIVET + (255,))
        img.putpixel((14, i + 1), RIVET_SHADE + (255,))
    return img


if __name__ == "__main__":
    block = TEXTURES / "block"
    froth(FROTH, "froth", (3.6, 3.2, 2.8, 2.8, 2.3, 2.3, 2.3, 1.8, 1.8, 1.8, 1.8) + (1.2,) * 12).save(block / "flotation_froth.png")
    froth(LAUNDER, "launder", (2.6, 2.3, 2.3, 2.0, 2.0, 2.0, 1.7, 1.7, 1.7, 1.7) + (1.2,) * 12).save(block / "flotation_launder.png")
    tank().save(block / "flotation_tank.png")
