#!/usr/bin/env python3
"""Generates the white/greyscale sprite textures used by the 0.8.0 Photon VFX (client/fx/photon).

Photon tints every sprite with the particle colour, so the textures only carry shape and alpha.
Output: src/main/resources/assets/elementalbg/textures/photon/*.png (64x64 RGBA, 'streak' 64x16).
Run from the project root:  python3 tools/generate_photon_textures.py   (needs Pillow)
"""
import math
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "elementalbg",
                   "textures", "photon")
S = 64


def save(name, fn, w=S, h=S):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            u = (x + 0.5) / w * 2 - 1
            v = (y + 0.5) / h * 2 - 1
            a = max(0.0, min(1.0, fn(u, v)))
            # white core, keep colour white so Photon's tint decides the hue
            px[x, y] = (255, 255, 255, int(round(a * 255)))
    img.save(os.path.join(OUT, name + ".png"))


def glow(u, v):
    r = math.hypot(u, v)
    return math.exp(-r * r * 4.5) * (1 - min(1, r) ** 4)


def spark(u, v):
    r = math.hypot(u, v)
    return (math.exp(-r * r * 18) + 0.35 * math.exp(-r * r * 4)) * (1 - min(1, r) ** 4)


def star(u, v):
    r = math.hypot(u, v)
    arms = math.exp(-(abs(u) * 14) ** 1.2) * math.exp(-abs(v) * 2.2) + math.exp(-(abs(v) * 14) ** 1.2) * math.exp(-abs(u) * 2.2)
    return min(1.0, arms + math.exp(-r * r * 22)) * (1 - min(1, r) ** 6)


def leaf(u, v):
    # pointed ellipse tilted 45 degrees with a faint vein
    c, s = math.cos(math.pi / 4), math.sin(math.pi / 4)
    x, y = u * c - v * s, u * s + v * c
    d = (x / 0.92) ** 2 + (y / 0.42) ** 2 * (1 + 0.6 * abs(x))
    body = 1.0 if d < 1 else max(0.0, 1 - (d - 1) * 6)
    vein = 0.25 * math.exp(-(y * 30) ** 2)
    return body * (0.85 - vein + 0.15 * (1 - abs(x)))


def drop(u, v):
    # teardrop pointing up
    y = v
    width = 0.55 * math.sqrt(max(0.0, (1 - y) / 2)) * (1 + y) if y > -1 else 0
    if y > 0.55:
        width = 0.55 * math.sqrt(max(0.0, 1 - ((y - 0.25) / 0.75) ** 2)) * 0.95
    d = abs(u) / max(1e-3, width)
    return max(0.0, 1 - d ** 2) * (1 - max(0.0, -y - 0.9) * 10) * (0.7 + 0.3 * math.exp(-((u + 0.2) ** 2 + (v - 0.35) ** 2) * 20))


def ring(u, v):
    r = math.hypot(u, v)
    return math.exp(-((r - 0.78) / 0.09) ** 2) + 0.25 * math.exp(-((r - 0.62) / 0.18) ** 2) * (r < 0.95)


def streak(u, v):
    # trail texture: u runs along the trail, v across it
    return math.exp(-(v / 0.38) ** 2) * (0.35 + 0.65 * math.exp(-((u + 1) / 1.2) ** 2) + 0.3)


def shard(u, v):
    # thin diamond (crystals, ice, rocks)
    d = abs(u) / 0.42 + abs(v) / 0.95
    return max(0.0, min(1.0, (1 - d) * 5)) * (0.75 + 0.25 * (1 - abs(v)))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    save("glow", glow)
    save("spark", spark)
    save("star", star)
    save("leaf", leaf)
    save("drop", drop)
    save("ring", ring)
    save("shard", shard)
    save("streak", streak, 64, 16)
    print("wrote", sorted(os.listdir(OUT)))
