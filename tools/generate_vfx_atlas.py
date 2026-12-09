#!/usr/bin/env python3
"""Generate the VFX sprite atlas used by the client VFX engine (client/vfx).

Usage (from the project root):
    pip install Pillow numpy
    python tools/generate_vfx_atlas.py

Writes src/main/resources/assets/elementalbg/textures/vfx/atlas.png: 512x512, an 8x8 grid of
64px cells. Every sprite is white on transparent black (RGB is always white, straight alpha), so the
same texture serves the additive pass (blend SRC_ALPHA, ONE) and the alpha pass (SRC_ALPHA,
ONE_MINUS_SRC_ALPHA). The cell order must
match VfxSprite.java.
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image

CELL = 128  # 0.27.0: 1024 px atlas so the big gravity sigils stay crisp
GRID = 8  # 0.9.0: 8x8 grid (512x512), cells 16+ are the signature sprites
SS = 4  # supersampling factor
N = CELL * SS
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalbg/textures/vfx/atlas.png"

# normalized coordinates in [-1, 1], y up
_ax = (np.arange(N) + 0.5) / N * 2.0 - 1.0
X, Y = np.meshgrid(_ax, -_ax)
R = np.sqrt(X * X + Y * Y)
A = np.arctan2(Y, X)


def clamp(a):
    return np.clip(a, 0.0, 1.0)


def soft(d, width):
    """1 inside (d<0), smooth falloff over `width` outside."""
    return clamp(1.0 - d / width)


def edge_fade(img, margin=0.06):
    """Force a transparent border so bilinear sampling never bleeds into neighbours."""
    m = clamp((1.0 - np.maximum(np.abs(X), np.abs(Y))) / margin)
    return img * m


def glow():
    return np.exp(-(R ** 2) * 4.5) * clamp((1.0 - R) * 6)


def flare():
    core = np.exp(-(R ** 2) * 18.0)
    halo = np.exp(-(R ** 2) * 3.5) * 0.45
    rays = (np.exp(-(Y ** 2) * 900) * clamp(1 - np.abs(X)) ** 1.5
            + np.exp(-(X ** 2) * 900) * clamp(1 - np.abs(Y)) ** 1.5)
    d1 = (X + Y) / math.sqrt(2)
    d2 = (X - Y) / math.sqrt(2)
    diag = (np.exp(-(d1 ** 2) * 1600) + np.exp(-(d2 ** 2) * 1600)) * clamp(1 - R * 1.4) ** 2 * 0.5
    return clamp(core + halo + rays * 0.9 + diag) * clamp((1.0 - R) * 5)


def ring():
    return np.exp(-((R - 0.78) ** 2) * 220) + np.exp(-((R - 0.78) ** 2) * 25) * 0.25


def beam():
    # u (x) uniform, v (y) gaussian: stretched along u for beams, trails, lightning
    core = np.exp(-(Y ** 2) * 7) * 0.75
    hot = np.exp(-(Y ** 2) * 70) * 0.7
    return clamp(core + hot)


def rune():
    img = np.zeros_like(R)
    for rr, w, s in ((0.93, 0.018, 1.0), (0.85, 0.010, 0.8), (0.62, 0.012, 0.9), (0.30, 0.010, 0.7)):
        img += np.exp(-((R - rr) ** 2) / (w * w)) * s
    # runic ticks between the two outer rings
    ticks = (np.cos(A * 24) > 0.86) & (R > 0.86) & (R < 0.92)
    img += ticks * 0.8
    glyph = (np.cos(A * 6 + 0.5) > 0.7) & (R > 0.66) & (R < 0.82) & (np.cos(A * 48) > 0.2)
    img += glyph * 0.55
    # hexagram (two triangles) inscribed in r=0.62
    for rot in (0.0, math.pi):
        for k in range(3):
            a0 = rot + math.pi / 2 + k * 2 * math.pi / 3
            a1 = a0 + 2 * math.pi / 3
            x0, y0 = 0.62 * math.cos(a0), 0.62 * math.sin(a0)
            x1, y1 = 0.62 * math.cos(a1), 0.62 * math.sin(a1)
            dx, dy = x1 - x0, y1 - y0
            ln = math.hypot(dx, dy)
            t = clamp(((X - x0) * dx + (Y - y0) * dy) / (ln * ln))
            px, py = x0 + t * dx - X, y0 + t * dy - Y
            img += np.exp(-(px ** 2 + py ** 2) / (0.011 ** 2)) * 0.9
    img += np.exp(-(R ** 2) * 60) * 0.5
    return clamp(img) * clamp((1.0 - R) * 20)


def shard():
    # kite / crystal: |x|/0.38 + |y|/0.95 < 1, bright rim and a facet line
    d = np.abs(X) / 0.38 + np.abs(Y) / 0.95
    body = soft(d - 1.0, 0.08) * 0.55
    rim = np.exp(-((d - 1.0) ** 2) * 300) * 0.9
    facet = np.exp(-(X ** 2) * 2500) * clamp(1 - d) * 0.8
    return clamp(body + rim + facet)


def value_noise(seed, scale):
    rng = np.random.default_rng(seed)
    g = rng.random((scale + 1, scale + 1))
    u = (X + 1) / 2 * scale
    v = (Y + 1) / 2 * scale
    i = np.floor(u).astype(int).clip(0, scale - 1)
    j = np.floor(v).astype(int).clip(0, scale - 1)
    fu = u - i
    fv = v - j
    fu = fu * fu * (3 - 2 * fu)
    fv = fv * fv * (3 - 2 * fv)
    a = g[j, i]
    b = g[j, i + 1]
    c = g[j + 1, i]
    d = g[j + 1, i + 1]
    return a * (1 - fu) * (1 - fv) + b * fu * (1 - fv) + c * (1 - fu) * fv + d * fu * fv


def smoke():
    n = value_noise(7, 4) * 0.6 + value_noise(11, 9) * 0.3 + value_noise(5, 18) * 0.1
    base = np.exp(-(R ** 2) * 3.2)
    return clamp(base * (0.35 + n * 0.9) * 1.2) * clamp((1 - R) * 4)


def flame():
    # teardrop pointing up: wide round bottom, pointed top, hot core
    yy = (Y + 0.45)
    width = np.where(yy < 0, np.sqrt(clamp(1 - (yy / 0.45) ** 2)) * 0.5,
                     0.5 * clamp(1 - yy / 1.35) ** 1.4 * (1 + 0.08 * np.sin(yy * 9)))
    d = np.abs(X) - width
    body = soft(d, 0.14) * clamp(1.15 - yy / 1.4)
    core = np.exp(-((X / 0.2) ** 2 + ((yy + 0.05) / 0.4) ** 2)) * 0.85
    return clamp(body * 0.7 + core)


def leaf():
    # almond leaf rotated 45 degrees with a midrib
    c, s = math.cos(math.pi / 4), math.sin(math.pi / 4)
    u = X * c + Y * s
    v = -X * s + Y * c
    width = 0.42 * np.sqrt(clamp(1 - (u / 0.9) ** 2))
    d = np.abs(v) - width
    body = soft(d, 0.07) * 0.7
    rib = np.exp(-(v ** 2) * 1500) * clamp(1 - np.abs(u) / 0.9) * 0.6
    veins = (np.cos(u * 22 - np.abs(v) * 30) > 0.8) * soft(d + 0.05, 0.05) * 0.25
    return clamp(body + rib + veins)


def drop():
    yy = Y + 0.25
    width = np.where(yy < 0, np.sqrt(clamp(1 - (yy / 0.55) ** 2)) * 0.55, 0.55 * clamp(1 - yy / 0.95) ** 1.6)
    d = np.abs(X) - width
    body = soft(d, 0.08) * 0.55
    rim = np.exp(-(d ** 2) * 600) * 0.6
    hl = np.exp(-(((X + 0.18) / 0.1) ** 2 + ((yy + 0.05) / 0.16) ** 2)) * 0.9
    return clamp(body + rim + hl)


def wave():
    img = np.zeros_like(R)
    for rr in (0.35, 0.6, 0.85):
        img += np.exp(-((R - rr) ** 2) * 900) * (1.1 - rr * 0.5)
    arc = clamp((np.cos(A) - 0.2) * 3)  # arcs opening to +x
    return clamp(img * arc + np.exp(-(R ** 2) * 80) * 0.6)


def feather():
    yy = Y
    width = 0.3 * np.sqrt(clamp(1 - (yy / 0.95) ** 2)) * (1.0 - 0.3 * yy)
    d = np.abs(X - 0.05 * yy * yy) - width
    vanes = (np.cos((yy - np.abs(X) * 1.6) * 40) * 0.5 + 0.5) * 0.5 + 0.4
    body = soft(d, 0.06) * vanes * 0.8
    shaft = np.exp(-((X - 0.05 * yy * yy) ** 2) * 3000) * clamp(1 - np.abs(yy) / 0.95)
    return clamp(body + shaft)


def star():
    k = 5
    rr = 0.32 + 0.6 * (np.cos(A * k - math.pi / 2 * k) * 0.5 + 0.5) ** 4
    body = soft(R - rr, 0.05)
    core = np.exp(-(R ** 2) * 30)
    return clamp(body * 0.8 + core * 0.6)


def crescent():
    outer = soft(R - 0.9, 0.05)
    inner = soft(np.sqrt((X - 0.32) ** 2 + (Y - 0.05) ** 2) - 0.78, 0.05)
    c = clamp(outer - inner)
    edge = np.exp(-((R - 0.88) ** 2) * 900) * clamp((-X + 0.4) * 3) * 0.8
    return clamp(c * 0.85 + edge)


def hexagon():
    ang = np.mod(A, math.pi / 3) - math.pi / 6
    d = R * np.cos(ang)  # distance to hexagon edge (apothem space)
    rim = np.exp(-((d - 0.8) ** 2) * 700)
    fill = soft(d - 0.8, 0.02) * 0.18
    return clamp(rim + fill)


def solid():
    return np.ones_like(R)


# ---------------------------------------------------------------- 0.9.0 signature sprites

def _seg(x0, y0, x1, y1, w):
    dx, dy = x1 - x0, y1 - y0
    ln2 = dx * dx + dy * dy
    t = clamp(((X - x0) * dx + (Y - y0) * dy) / ln2)
    px, py = x0 + t * dx - X, y0 + t * dy - Y
    return np.exp(-(px ** 2 + py ** 2) / (w * w))


def snowflake():
    img = np.zeros_like(R)
    for k in range(6):
        a = k * math.pi / 3 + math.pi / 2
        cx, cy = math.cos(a), math.sin(a)
        img += _seg(0, 0, 0.9 * cx, 0.9 * cy, 0.035)
        for f, ln in ((0.45, 0.28), (0.7, 0.18)):
            bx, by = f * cx, f * cy
            for side in (-1, 1):
                b = a + side * math.pi / 4
                img += _seg(bx, by, bx + ln * math.cos(b), by + ln * math.sin(b), 0.028) * 0.9
    img += np.exp(-(R ** 2) * 40) * 0.8
    return clamp(img)


def bolt_glyph():
    pts = [(0.3, 0.95), (-0.3, 0.05), (0.1, 0.05), (-0.25, -0.95), (0.4, 0.15), (0.0, 0.15), (0.45, 0.95)]
    poly = np.zeros_like(R, dtype=bool)
    # even-odd fill of the closed polygon
    n = len(pts)
    for i in range(n):
        x0, y0 = pts[i]
        x1, y1 = pts[(i + 1) % n]
        cond = ((y0 > Y) != (y1 > Y)) & (X < (x1 - x0) * (Y - y0) / (y1 - y0 + 1e-9) + x0)
        poly ^= cond
    img = poly * 0.85
    for i in range(n):
        x0, y0 = pts[i]
        x1, y1 = pts[(i + 1) % n]
        img += _seg(x0, y0, x1, y1, 0.03) * 0.6
    return clamp(img)


def eye():
    # almond outline + iris + slit pupil
    w = 0.95 * np.sqrt(clamp(1 - (X / 0.95) ** 2)) * 0.5
    d = np.abs(Y) - w
    lid = np.exp(-(d ** 2) * 900) * clamp(1 - np.abs(X)) * 1.2
    white = soft(d, 0.04) * 0.25
    iris = soft(R - 0.32, 0.04) * 0.7 * soft(d, 0.03)
    pupil = soft(np.abs(X) / 0.07 + np.abs(Y) / 0.3 - 1.0, 0.1)
    return clamp(lid + white + iris - pupil * 0.6 + np.exp(-((X + 0.12) ** 2 + (Y - 0.1) ** 2) * 300) * 0.8)


def skull():
    head = soft(np.sqrt((X / 0.62) ** 2 + ((Y - 0.18) / 0.58) ** 2) - 1.0, 0.06)
    jaw = soft(np.maximum(np.abs(X) / 0.36, np.abs(Y + 0.5) / 0.22) - 1.0, 0.06)
    eyes = soft(np.sqrt((np.abs(X) - 0.24) ** 2 + (Y - 0.08) ** 2) - 0.15, 0.04)
    nose = soft(np.abs(X) / 0.07 + np.abs(Y + 0.18) / 0.1 - 1.0, 0.1)
    teeth = (np.cos(X * 28) > 0.2) * soft(np.abs(Y + 0.52) - 0.05, 0.02) * clamp(1 - np.abs(X) / 0.3)
    return clamp((head + jaw) * 0.9 - eyes * 0.9 - nose * 0.8 - teeth * 0.5)


def note():
    head = soft(np.sqrt(((X + 0.22) / 0.28) ** 2 + ((Y + 0.55) / 0.2) ** 2) - 1.0, 0.08)
    stem = soft(np.abs(X - 0.04) - 0.04, 0.02) * (Y > -0.55) * (Y < 0.8)
    flag = _seg(0.04, 0.8, 0.45, 0.35, 0.07) + _seg(0.04, 0.55, 0.42, 0.12, 0.06) * 0.8
    return clamp(head + stem + flag)


def bubble():
    rim = np.exp(-((R - 0.82) ** 2) * 400) * 0.9
    fill = soft(R - 0.82, 0.03) * 0.12
    hl = np.exp(-(((X + 0.35) / 0.18) ** 2 + ((Y - 0.38) / 0.12) ** 2)) * 0.9
    return clamp(rim + fill + hl)


def petal():
    # 5-petal flower
    rr = 0.25 + 0.7 * np.abs(np.cos(A * 2.5)) ** 0.8
    body = soft(R - rr, 0.05) * 0.75
    vein = np.exp(-((np.mod(A * 5 / (2 * math.pi), 1.0) - 0.5) ** 2) * 200) * clamp(1 - R) * 0.3
    core = soft(R - 0.18, 0.04)
    return clamp(body + vein + core * 0.5)


def cloud():
    img = np.zeros_like(R)
    for cx, cy, r in ((-0.45, -0.15, 0.38), (0.0, 0.12, 0.5), (0.45, -0.1, 0.4), (0.2, -0.3, 0.35), (-0.2, -0.32, 0.33)):
        img = np.maximum(img, soft(np.sqrt((X - cx) ** 2 + (Y - cy) ** 2) - r, 0.12))
    n = value_noise(3, 6) * 0.35 + 0.65
    return clamp(img * n * (Y > -0.62) * 0.95)


def gear():
    teeth = 0.72 + 0.12 * (np.cos(A * 10) > 0)
    body = soft(R - teeth, 0.03)
    hole = soft(R - 0.28, 0.03)
    spokes = ((np.cos(A * 3) > 0.92) * (R < 0.62)) * 1.0
    ring_in = soft(np.abs(R - 0.55) - 0.06, 0.03)
    return clamp(body * (R > 0.62) * 0.95 + ring_in + spokes * 0.7 + body * 0.15 - hole)


def sun():
    disk = soft(R - 0.42, 0.04)
    corona = np.exp(-(R ** 2) * 3.0) * 0.5
    rays = clamp(np.cos(A * 12) * 0.5 + 0.5) ** 6 * clamp(1 - R) * (R > 0.4) * 1.2
    flares = clamp(np.cos(A * 5 + 1.0) * 0.5 + 0.5) ** 12 * clamp(1 - R) * 0.6
    return clamp(disk + corona + rays + flares)


def hourglass():
    img = np.zeros_like(R)
    img += soft(np.abs(Y) - 0.92, 0.02) * soft(np.abs(np.abs(Y) - 0.9) - 0.05, 0.02) * soft(np.abs(X) - 0.6, 0.03)
    w = 0.08 + 0.45 * np.abs(Y) / 0.85
    glass = np.exp(-((np.abs(X) - w) ** 2) * 900) * (np.abs(Y) < 0.86)
    sand_top = soft(np.abs(X) - w + 0.06, 0.03) * (Y > 0.15) * (Y < 0.55)
    sand_bot = soft(np.abs(X) - w + 0.06, 0.03) * (Y < -0.45) * (Y > -0.86)
    stream = soft(np.abs(X) - 0.025, 0.01) * (np.abs(Y) < 0.5)
    pillars = soft(np.abs(np.abs(X) - 0.66) - 0.04, 0.02) * (np.abs(Y) < 0.92)
    return clamp(img * 1.2 + glass + sand_top * 0.7 + sand_bot * 0.8 + stream * 0.8 + pillars * 0.9)


def spiral():
    arm = np.cos(A * 2 - np.log(R + 0.05) * 4.5) * 0.5 + 0.5
    return clamp(arm ** 3 * np.exp(-(R ** 2) * 2.2) * 1.3 + np.exp(-(R ** 2) * 40) * 0.9) * clamp((1 - R) * 4)


def arrow():
    head = soft(np.abs(X) / 0.42 + (Y - 0.25) / 0.7 - 1.0, 0.04) * (Y > 0.25 - 0.0) * (Y < 0.95)
    shaft = soft(np.abs(X) - 0.05, 0.02) * (Y < 0.35) * (Y > -0.85)
    fl = (_seg(0, -0.6, -0.25, -0.9, 0.05) + _seg(0, -0.6, 0.25, -0.9, 0.05)) * 0.9
    return clamp(head + shaft + fl)


def wing():
    # single wing: root at the lower left, long primaries fanning up-right, covert feathers on top
    img = np.zeros_like(R)
    rx, ry = -0.72, -0.62
    for k in range(9):
        a = -0.05 + k * 0.19
        half = 0.74 - abs(k - 2.0) * 0.04
        ca, sa = math.cos(a), math.sin(a)
        cx, cy = rx + ca * half * 1.05, ry + sa * half * 1.05
        u = (X - cx) * ca + (Y - cy) * sa
        v = -(X - cx) * sa + (Y - cy) * ca
        e = np.sqrt((u / half) ** 2 + (v / 0.1) ** 2)
        img = np.maximum(img, soft(e - 1.0, 0.18) * (0.7 + 0.025 * k))
    cover = soft(np.sqrt(((X + 0.42) / 0.3) ** 2 + ((Y + 0.38) / 0.2) ** 2) - 1.0, 0.12)
    return clamp(np.maximum(img, cover * 0.95))


def clock():
    img = np.exp(-((R - 0.9) ** 2) * 900) + np.exp(-((R - 0.8) ** 2) * 1500) * 0.6
    ticks = (np.cos(A * 12) > 0.97) * (R > 0.62) * (R < 0.78)
    small = (np.cos(A * 60) > 0.9) * (R > 0.72) * (R < 0.78) * 0.5
    roman = (np.cos(A * 12) > 0.8) * (R > 0.62) * (R < 0.7) * 0.4
    return clamp(img + ticks + small + roman + np.exp(-(R ** 2) * 200) * 0.8)


def crack():
    img = np.zeros_like(R)
    rng = np.random.default_rng(21)
    for k in range(7):
        a = k * 2 * math.pi / 7 + rng.random() * 0.5
        x, y = 0.0, 0.0
        for step in range(4):
            a += (rng.random() - 0.5) * 0.9
            ln = 0.24
            nx, ny = x + ln * math.cos(a), y + ln * math.sin(a)
            img += _seg(x, y, nx, ny, 0.03 * (1.2 - step * 0.2))
            x, y = nx, ny
    return clamp(img + np.exp(-(R ** 2) * 30) * 0.7)


def triangle():
    ang = np.mod(A - math.pi / 2, 2 * math.pi / 3) - math.pi / 3
    d = R * np.cos(ang)
    rim = np.exp(-((d - 0.45) ** 2) * 800)
    fill = soft(d - 0.45, 0.02) * 0.3
    facet = soft(np.abs(X) - 0.012, 0.01) * soft(d - 0.45, 0.02) * 0.5
    return clamp(rim + fill + facet)


# ---------------------------------------------------------------- 0.27.0 gravity sprites (dark gravity sphere look)

def _ring(r0, w):
    return np.exp(-((R - r0) ** 2) / (w * w))


def pentacle():
    """Summoning circle: double outer ring, inner ring, a five-point star touching the inner ring, centre dot."""
    img = _ring(0.95, 0.016) + _ring(0.89, 0.009) * 0.8 + _ring(0.70, 0.011) * 0.9 + _ring(0.16, 0.008) * 0.6
    pts = [(0.70 * math.cos(math.pi / 2 + k * 2 * math.pi / 5), 0.70 * math.sin(math.pi / 2 + k * 2 * math.pi / 5))
           for k in range(5)]
    for k in range(5):
        x0, y0 = pts[k]
        x1, y1 = pts[(k + 2) % 5]
        img += _seg(x0, y0, x1, y1, 0.011) * 0.95
    # small glyph dots where the star meets the ring
    for x0, y0 in pts:
        img += np.exp(-((X - x0) ** 2 + (Y - y0) ** 2) / (0.03 ** 2)) * 0.8
    return clamp(img) * clamp((1.0 - R) * 20)


def rune_band():
    """Glyph band: two rings with twelve six-armed star glyphs between them and fine ticks."""
    img = _ring(0.965, 0.014) + _ring(0.80, 0.012) * 0.9
    ticks = (np.cos(A * 72) > 0.93) & (R > 0.93) & (R < 0.955)
    img += ticks * 0.6
    for k in range(12):
        a0 = k * 2 * math.pi / 12 + math.pi / 12
        gx, gy = 0.885 * math.cos(a0), 0.885 * math.sin(a0)
        for j in range(3):
            b = a0 + j * math.pi / 3
            dx, dy = 0.05 * math.cos(b), 0.05 * math.sin(b)
            img += _seg(gx - dx, gy - dy, gx + dx, gy + dy, 0.010) * 0.9
    return clamp(img) * clamp((1.0 - R) * 20)


def _branch(img, rng, x, y, a, ln, w, depth):
    for step in range(5):
        a += (rng.random() - 0.5) * 0.9
        nx, ny = x + ln * math.cos(a), y + ln * math.sin(a)
        img += _seg(x, y, nx, ny, w)
        if depth > 0 and rng.random() < 0.45:
            _branch(img, rng, nx, ny, a + (0.7 if rng.random() < 0.5 else -0.7), ln * 0.7, w * 0.7, depth - 1)
        x, y = nx, ny
        w *= 0.85
        if x * x + y * y > 0.8:
            break


def lightning_web():
    """White forked lightning from the centre (the storm inside the dark sphere)."""
    img = np.zeros_like(R)
    rng = np.random.default_rng(87)
    for k in range(3):
        a = math.pi / 2 + k * 2 * math.pi / 3 + (rng.random() - 0.5) * 0.4
        _branch(img, rng, 0.0, 0.0, a, 0.13, 0.026, 2)
    img = clamp(img)
    return clamp(img + np.exp(-(R ** 2) * 50) * 0.9) * clamp((1.0 - R) * 6)


def fissure():
    """Glowing ground fractures: many forking cracks running out from the centre."""
    img = np.zeros_like(R)
    rng = np.random.default_rng(131)
    for k in range(9):
        a = k * 2 * math.pi / 9 + (rng.random() - 0.5) * 0.5
        _branch(img, rng, 0.0, 0.0, a, 0.17, 0.016, 2)
    return clamp(clamp(img) + np.exp(-(R ** 2) * 70) * 0.8) * clamp((1.0 - R) * 6)


def ink():
    """Ragged ink plume: a dense smoky mass whose outer edge breaks into feathery streaks."""
    n = value_noise(23, 5) * 0.55 + value_noise(29, 11) * 0.3 + value_noise(31, 23) * 0.15
    streak = np.cos(A * 27 + n * 9.0) * 0.5 + 0.5
    edge = 0.42 + 0.38 * n + 0.28 * streak ** 3
    body = soft(R - edge, 0.07)
    wisps = streak ** 6 * clamp(1.0 - np.abs(R - edge - 0.05) / 0.12) * 0.5
    return clamp(body * (0.5 + 0.7 * n) + wisps) * clamp((1 - R) * 5)


# 0.27.2: shaded sprites. These return (alpha, luminance); the luminance is baked into RGB so a
# tinted quad reads as a lit 3D volume (top lit, underside dark) like the user's three.js refs.
def _height_from_blobs(blobs, seed, rough, k=14.0, freq=(4, 9, 19)):
    # smooth union of domes (log-sum-exp) so lumps merge without visible circle seams
    acc = np.zeros_like(R)
    for cx, cy, r in blobs:
        d2 = ((X - cx) ** 2 + (Y - cy) ** 2) / (r * r)
        acc = acc + np.exp(k * (np.sqrt(clamp(1.0 - d2)) * r))
    h = np.log(acc / len(blobs) + 1e-9) / k
    h = h - h.min()
    h = h * (h > 0.02)
    n = value_noise(seed, freq[0]) * 0.55 + value_noise(seed + 1, freq[1]) * 0.3 + value_noise(seed + 2, freq[2]) * 0.15
    return h * (1.0 - rough + rough * 2.0 * n), n


def _shade(h, light=(-0.35, 0.75, 0.55), strength=6.0):
    gy, gx = np.gradient(h * strength, 2.0 / N)
    nx, ny, nz = -gx, gy, np.ones_like(h)
    ln = math.sqrt(sum(c * c for c in light))
    dot = (nx * light[0] + ny * light[1] + nz * light[2]) / (np.sqrt(nx * nx + ny * ny + nz * nz) * ln)
    return clamp(dot)


def cumulus():
    """Lit storm-cloud puff: overlapping round lumps, bright domed tops, dark flat underside."""
    blobs = [(0.0, 0.05, 0.55), (-0.42, -0.08, 0.4), (0.42, -0.06, 0.42), (-0.18, 0.32, 0.38),
             (0.22, 0.3, 0.36), (0.0, -0.2, 0.45), (-0.62, -0.2, 0.26), (0.64, -0.22, 0.25)]
    h, n = _height_from_blobs(blobs, 41, 0.18)
    alpha = clamp(h * 9.0) * clamp((Y + 0.55) * 5.0)
    lum = 0.22 + 0.78 * _shade(h) * (0.8 + 0.3 * n)
    lum = lum * (0.55 + 0.45 * clamp((Y + 0.5) * 1.4))
    return alpha, clamp(lum)


def billow():
    """Fireball billow: bumpy ball with a hot glowing centre and darker sooty rim."""
    blobs = [(0.0, 0.0, 0.7), (-0.38, 0.28, 0.4), (0.4, 0.3, 0.38), (0.3, -0.4, 0.4), (-0.35, -0.38, 0.38),
             (0.0, 0.5, 0.34), (0.55, -0.02, 0.32), (-0.56, 0.0, 0.32)]
    h, n = _height_from_blobs(blobs, 53, 0.28, freq=(4, 8, 16))
    alpha = clamp(h * 7.0)
    lit = _shade(h, light=(0.0, 0.3, 1.0), strength=2.5)
    core = np.exp(-(R ** 2) * 2.2)
    lum = 0.18 + 0.6 * lit * (0.55 + 0.9 * n) + 0.4 * core
    return alpha, clamp(lum)


def boulder():
    """Low-poly dark rock: jagged polygon outline, flat facets with their own light, dark seams."""
    rng = np.random.default_rng(67)
    k = 8
    ang = np.sort((np.arange(k) + rng.random(k) * 0.6) / k * 2 * math.pi)
    rad = 0.7 + rng.random(k) * 0.22
    from PIL import ImageDraw
    poly = Image.new("L", (N, N), 0)
    ImageDraw.Draw(poly).polygon([((np.cos(t) * r + 1) / 2 * N, (1 - np.sin(t) * r * 0.88) / 2 * N)
                                  for t, r in zip(ang, rad)], fill=255)
    inside = np.asarray(poly, dtype=np.float64) / 255.0
    # facets: Voronoi cells, each with a random tilted normal
    sites = rng.uniform(-0.75, 0.75, (16, 2))
    d = np.stack([(X - sx) ** 2 + (Y - sy) ** 2 for sx, sy in sites])
    idx = np.argmin(d, axis=0)
    ds = np.sort(d, axis=0)
    seam = clamp((np.sqrt(ds[1]) - np.sqrt(ds[0])) * 60.0)
    nrm = rng.normal(0, 0.6, (16, 3))
    nrm[:, 2] = np.abs(nrm[:, 2]) + 0.8
    nrm[:, 0] += sites[:, 0] * 0.9
    nrm[:, 1] += sites[:, 1] * 0.9
    nrm /= np.linalg.norm(nrm, axis=1, keepdims=True)
    lx, ly, lz = -0.4, 0.75, 0.5
    ln = math.sqrt(lx * lx + ly * ly + lz * lz)
    lit = clamp((nrm[:, 0] * lx + nrm[:, 1] * ly + nrm[:, 2] * lz) / ln)[idx]
    grain = value_noise(71, 24) * 0.25 + 0.85
    lum = (0.12 + 0.88 * lit) * grain * (0.6 + 0.4 * seam)
    return inside, clamp(lum)

SPRITES = [glow, flare, ring, beam, rune, shard, smoke, flame, leaf, drop, wave, feather, star, crescent, hexagon, solid,
           snowflake, bolt_glyph, eye, skull, note, bubble, petal, cloud, gear, sun, hourglass, spiral, arrow,
           wing, clock, crack, triangle, pentacle, rune_band, lightning_web, fissure, ink,
           cumulus, billow, boulder]
NO_EDGE_FADE = {beam, solid}


def render_cell(fn):
    out = fn()
    lum = None
    if isinstance(out, tuple):
        out, lum = out
    img = clamp(out)
    if fn not in NO_EDGE_FADE:
        img = edge_fade(img)
    if fn is beam:
        # keep u uniform but fade the v border
        img = img * clamp((1.0 - np.abs(Y)) / 0.06)
    if fn is solid:
        img = np.ones_like(img)
    a = (img * 255).astype(np.uint8)
    alpha = Image.fromarray(a, "L").resize((CELL, CELL), Image.LANCZOS)
    if lum is None:
        # keep RGB white everywhere (also under alpha 0) so linear filtering never darkens edges
        white = Image.new("L", (CELL, CELL), 255)
        return Image.merge("RGBA", (white, white, white, alpha))
    l = Image.fromarray((clamp(lum) * 255).astype(np.uint8), "L").resize((CELL, CELL), Image.LANCZOS)
    return Image.merge("RGBA", (l, l, l, alpha))


def main():
    atlas = Image.new("RGBA", (CELL * GRID, CELL * GRID), (255, 255, 255, 0))
    for i, fn in enumerate(SPRITES):
        atlas.paste(render_cell(fn), ((i % GRID) * CELL, (i // GRID) * CELL))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
