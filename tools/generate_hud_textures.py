#!/usr/bin/env python3
"""0.22.0 combat HUD textures (white / grey, tinted in game with the element colours).

Every texture is drawn at 4 px per GUI pixel so it stays sharp at GUI scale 3-4.
Output: src/main/resources/assets/elementalbg/textures/gui/hud/
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/elementalbg/textures/gui/hud")
os.makedirs(OUT, exist_ok=True)
P = 4            # texture pixels per GUI pixel
SIZE = 26        # frame size in GUI pixels (24 px slot + 1 px outline each side)
CH = 4           # chamfer in GUI pixels


def octa(a, b, e, f, k):
    return [(a + k, b), (e - k, b), (e, b + k), (e, f - k), (e - k, f), (a + k, f), (a, f - k), (a, b + k)]


def frame():
    n = SIZE * P
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    o = n - 1
    d.polygon(octa(0, 0, o, o, CH * P), fill=(14, 12, 18, 255))                  # outline
    d.polygon(octa(P, P, o - P, o - P, (CH - 1) * P), fill=(150, 150, 156, 255))  # metal body
    # light top-left half, dark bottom-right half of the bevel
    d.polygon([(P + (CH - 1) * P, P), (o - P - (CH - 1) * P, P), (P, o - P - (CH - 1) * P), (P, P + (CH - 1) * P)],
              fill=(255, 255, 255, 255))
    d.polygon([(o - P, P + (CH - 1) * P + P * 3), (o - P, o - P - (CH - 1) * P),
               (o - P - (CH - 1) * P, o - P), (P + (CH - 1) * P + P * 3, o - P)], fill=(96, 96, 104, 255))
    # engraved rune ticks on every side
    for t in (0.33, 0.67):
        x = int(n * t)
        d.rectangle([x - 2, P + 1, x + 2, 2 * P + 2], fill=(70, 70, 78, 255))
        d.rectangle([x - 2, o - 2 * P - 2, x + 2, o - P - 1], fill=(200, 200, 206, 255))
        d.rectangle([P + 1, x - 2, 2 * P + 2, x + 2], fill=(70, 70, 78, 255))
        d.rectangle([o - 2 * P - 2, x - 2, o - P - 1, x + 2], fill=(200, 200, 206, 255))
    # inner dark line and hole
    d.polygon(octa(3 * P - 2, 3 * P - 2, o - 3 * P + 2, o - 3 * P + 2, (CH - 2) * P + 2), fill=(20, 18, 26, 255))
    d.polygon(octa(3 * P, 3 * P, o - 3 * P, o - 3 * P, (CH - 2) * P), fill=(0, 0, 0, 0))
    im.save(os.path.join(OUT, "slot_frame.png"))


def well():
    n = SIZE * P
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    o = n - 1
    d.polygon(octa(3 * P, 3 * P, o - 3 * P, o - 3 * P, (CH - 2) * P), fill=(255, 255, 255, 255))
    im.save(os.path.join(OUT, "slot_well.png"))


def gems():
    n = SIZE * P
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    r = int(1.6 * P)
    for cx, cy in ((2 * P, 2 * P), (n - 2 * P, 2 * P), (2 * P, n - 2 * P), (n - 2 * P, n - 2 * P)):
        d.polygon([(cx, cy - r - 2), (cx + r + 2, cy), (cx, cy + r + 2), (cx - r - 2, cy)], fill=(14, 12, 18, 255))
        d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=(255, 255, 255, 255))
        d.polygon([(cx, cy - r), (cx + r // 2, cy - r // 2), (cx, cy), (cx - r // 2, cy - r // 2)], fill=(255, 255, 255, 255))
    im.save(os.path.join(OUT, "slot_gems.png"))


def crest():
    w, h = 10 * P, 6 * P
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = w // 2
    d.polygon([(cx, 0), (cx + 5 * P - 1, h // 2), (cx, h - 1), (cx - 5 * P + 1, h // 2)], fill=(14, 12, 18, 255))
    d.polygon([(cx, P), (cx + 4 * P - 2, h // 2), (cx, h - P - 1), (cx - 4 * P + 2, h // 2)], fill=(255, 255, 255, 255))
    im.save(os.path.join(OUT, "slot_crest.png"))


def glow():
    n = 64
    im = Image.new("RGBA", (n, n), (255, 255, 255, 0))
    px = im.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
            a = max(0.0, 1.0 - r) ** 1.8
            px[x, y] = (255, 255, 255, int(255 * a))
    im.save(os.path.join(OUT, "glow.png"))


def ring():
    n = 64
    im = Image.new("RGBA", (n, n), (255, 255, 255, 0))
    px = im.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
            a = max(0.0, 1.0 - abs(r - 0.86) / 0.12)
            px[x, y] = (255, 255, 255, int(255 * a * a))
    im.save(os.path.join(OUT, "ring.png"))


frame()
well()
gems()
crest()
glow()
ring()
print("hud textures ->", OUT)
