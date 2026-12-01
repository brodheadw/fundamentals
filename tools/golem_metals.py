"""The two golems' metals: brass is yellow, bronze is a redder brown. remap() keeps each pixel's brightness and moves the
pixels in a hue band onto a ramp, leaving copper patina, iron, gauges and glass alone."""
import colorsys

BRASS = ((112, 80, 22), (252, 224, 134))
BRONZE = ((82, 46, 20), (214, 146, 84))


def remap(im, hue_lo, hue_hi, ramp, min_sat=0.25):
    (r0, g0, b0), (r1, g1, b1) = ramp
    px = im.load()
    for x in range(im.width):
        for y in range(im.height):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if s < min_sat or not hue_lo <= h * 360 <= hue_hi:
                continue
            t = min(1.0, max(0.0, (l - 0.12) / 0.78))
            px[x, y] = (round(r0 + (r1 - r0) * t), round(g0 + (g1 - g0) * t), round(b0 + (b1 - b0) * t), a)
    return im
