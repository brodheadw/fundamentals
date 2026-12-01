"""The two golems' metals: brass is yellow, bronze is a redder brown. remap() keeps each pixel's brightness and moves the
pixels in a hue band onto a ramp, leaving copper patina, iron, gauges and glass alone."""
import colorsys

BRASS = ((112, 80, 22), (252, 224, 134))
# bronze: a deep shadow, a rich golden-brown middle and a warm highlight, so it reads as metal rather than wood
BRONZE = ((70, 40, 14), (176, 112, 40), (246, 196, 112))


def remap(im, hue_lo, hue_hi, ramp, min_sat=0.25):
    px = im.load()
    stops = len(ramp) - 1
    for x in range(im.width):
        for y in range(im.height):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if s < min_sat or not hue_lo <= h * 360 <= hue_hi:
                continue
            t = min(1.0, max(0.0, (l - 0.12) / 0.72)) * stops
            i = min(int(t), stops - 1)
            f = t - i
            c0, c1 = ramp[i], ramp[i + 1]
            px[x, y] = tuple(round(c0[k] + (c1[k] - c0[k]) * f) for k in range(3)) + (a,)
    return im
