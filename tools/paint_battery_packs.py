"""Paints the battery pack textures: lead-acid cells in a brass case, the large pack's in bronze. Run from the repo root."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/fundamentals/textures/block")
CELL, CAP, DARK = (44, 46, 52, 255), (190, 196, 204, 255), (40, 30, 20, 255)
CASES = {"battery_pack": ((196, 150, 70, 255), (150, 108, 46, 255)), "large_battery_pack": ((176, 120, 58, 255), (128, 82, 38, 255))}

for name, (face, edge) in CASES.items():
    side = Image.new("RGBA", (16, 16), face)
    d = ImageDraw.Draw(side)
    d.rectangle([0, 0, 15, 15], outline=edge)
    cols = 3 if name.startswith("large") else 2
    w = 14 // cols
    for c in range(cols):
        for r in range(2):
            x0, y0 = 1 + c * w + 1, 2 + r * 7
            d.rectangle([x0, y0, x0 + w - 3, y0 + 4], fill=CELL)
            d.line([x0, y0, x0 + w - 3, y0], fill=CAP)
    d.line([0, 8, 15, 8], fill=edge)
    side.save(OUT / f"{name}_side.png")
    top = Image.new("RGBA", (16, 16), DARK)
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=edge)
    for c in range(cols):
        for r in range(2):
            x0, y0 = 2 + c * w, 3 + r * 6
            d.rectangle([x0, y0, x0 + 2, y0 + 2], fill=CAP)
    top.save(OUT / f"{name}_top.png")
term = Image.new("RGBA", (16, 16), (196, 110, 70, 255))
ImageDraw.Draw(term).rectangle([5, 5, 10, 10], fill=CAP)
term.save(OUT / "battery_terminal.png")
print("painted")
