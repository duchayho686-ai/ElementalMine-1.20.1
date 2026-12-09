#!/usr/bin/env python3
"""Generate the 34 element icons (textures/gui/element/<id>.png, 64x64) with a 3D look.

Each icon is a glassy orb in the element's colours, framed by a metallic ring in the tier colour,
with an embossed element emblem (flame, droplet, snowflake, ...) lit from the top left.

Usage (from the project root):
    pip install Pillow numpy
    python tools/generate_element_icons_3d.py
    python tools/generate_element_icons_3d.py --preview sheet.png   # also writes a contact sheet

Keep ELEMENTS in sync with tools/generate_textures.py and ElementRegistry.java.
"""
import argparse
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from generate_textures import ELEMENTS, TIER_RIM, rgb

SS = 256          # supersampled canvas
OUT = 64          # final texture size
C = SS / 2.0
LIGHT = np.array([-0.55, -0.65, 0.55])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


# ----------------------------------------------------------------------------- helpers

def lum(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def new_mask():
    return Image.new("L", (SS, SS), 0)


def poly(d, pts, fill=255):
    d.polygon([(C + x, C + y) for x, y in pts], fill=fill)


def ell(d, x, y, rx, ry=None, fill=255):
    ry = rx if ry is None else ry
    d.ellipse([C + x - rx, C + y - ry, C + x + rx, C + y + ry], fill=fill)


def thick_line(d, pts, w, fill=255):
    pts = [(C + x, C + y) for x, y in pts]
    d.line(pts, fill=fill, width=int(w), joint="curve")
    for x, y in (pts[0], pts[-1]):
        d.ellipse([x - w / 2, y - w / 2, x + w / 2, y + w / 2], fill=fill)


def arc_pts(cx, cy, r, a0, a1, n=40):
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)),
             cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


def star(n, r_out, r_in, rot=-90.0, cx=0.0, cy=0.0):
    pts = []
    for i in range(n * 2):
        r = r_out if i % 2 == 0 else r_in
        a = math.radians(rot + i * 180.0 / n)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def teardrop(cx, cy, r, h, tilt=0.0, n=60):
    """Rounded bottom of radius r, pointed tip h above the centre."""
    pts = []
    for i in range(n + 1):
        t = i / n
        a = math.pi * (1.0 + t)  # bottom half circle from left to right
        pts.append((cx + r * math.cos(a + math.pi), cy + r * math.sin(a + math.pi)))
    # curve up to tip
    tip = (cx + tilt, cy - h)
    right = pts[-1]
    left = pts[0]
    out = pts[:]
    for i in range(1, n + 1):
        t = i / n
        x = right[0] + (tip[0] - right[0]) * t - math.sin(t * math.pi) * r * 0.15
        y = right[1] + (tip[1] - right[1]) * (t ** 0.8)
        out.append((x, y))
    for i in range(1, n):
        t = i / n
        x = tip[0] + (left[0] - tip[0]) * t + math.sin(t * math.pi) * -r * 0.15 * -1
        y = tip[1] + (left[1] - tip[1]) * (t ** 1.25)
        out.append((x, y))
    return out


# ----------------------------------------------------------------------------- emblems
# Each returns an "L" mask (255 = emblem) drawn around the canvas centre, radius about 70.

def m_fire(d):
    poly(d, teardrop(0, 30, 44, 110, tilt=6))
    poly(d, teardrop(-38, 40, 18, 62, tilt=-10))
    poly(d, teardrop(38, 42, 18, 58, tilt=10))


def m_water(d):
    poly(d, teardrop(0, 22, 50, 104))


def m_grass(d):
    pts = []
    for i in range(41):
        t = i / 40
        pts.append((-60 + 120 * t, 60 - 120 * t - math.sin(t * math.pi) * 44))
    for i in range(41):
        t = 1 - i / 40
        pts.append((-60 + 120 * t, 60 - 120 * t + math.sin(t * math.pi) * 44))
    poly(d, pts)


def m_wind(d):
    thick_line(d, [(-70, -34)] + arc_pts(36, -50, 22, 90, -200, 30)[:], 16)
    thick_line(d, [(-74, 4), (40, 4)] + arc_pts(40, 22, 18, -90, 160, 30), 16)
    thick_line(d, [(-60, 42)] + arc_pts(10, 58, 16, -90, 150, 30), 14)


def m_storm(d):
    poly(d, [(18, -82), (-46, 8), (-6, 8), (-26, 84), (50, -14), (8, -14), (34, -82)])


def m_earth(d):
    poly(d, [(-80, 56), (-24, -50), (8, 6), (34, -30), (82, 56)])
    poly(d, [(-30, -50), (-24, -62), (-14, -44)])


def m_sound(d):
    ell(d, -32, 44, 24, 18)
    poly(d, [(-14, 44), (-14, -64), (4, -64), (4, 44)])
    poly(d, [(-14, -64), (46, -80), (46, -48), (4, -36), (4, -64)])
    for r in (60, 80):
        thick_line(d, arc_pts(20, 10, r, -40, 40, 20), 10)


def m_lava(d):
    poly(d, [(-82, 60), (-28, -18), (28, -18), (82, 60)])
    poly(d, teardrop(0, -38, 16, 46))
    ell(d, -34, -56, 9)
    ell(d, 36, -60, 7)


def m_ice(d):
    for k in range(6):
        a = math.radians(k * 60 - 90)
        dx, dy = math.cos(a), math.sin(a)
        thick_line(d, [(0, 0), (dx * 78, dy * 78)], 14)
        for f in (0.5, 0.75):
            bx, by = dx * 78 * f, dy * 78 * f
            for s in (-1, 1):
                b = a + s * math.radians(45)
                thick_line(d, [(bx, by), (bx + math.cos(b) * 22, by + math.sin(b) * 22)], 10)
    ell(d, 0, 0, 16)


def m_nature(d):
    thick_line(d, [(0, 76), (0, -10)], 14)
    for s in (-1, 1):
        pts = []
        for i in range(31):
            t = i / 30
            pts.append((s * 70 * t, 10 - 50 * t - math.sin(t * math.pi) * 30))
        for i in range(31):
            t = 1 - i / 30
            pts.append((s * 70 * t, 10 - 50 * t + math.sin(t * math.pi) * 22))
        poly(d, pts)
    ell(d, 0, -40, 18)


def m_plasma(d):
    ell(d, 0, 0, 30)
    for a in (0, 60, 120):
        pts = []
        for i in range(73):
            t = math.radians(i * 5)
            x, y = 80 * math.cos(t), 28 * math.sin(t)
            r = math.radians(a)
            pts.append((x * math.cos(r) - y * math.sin(r), x * math.sin(r) + y * math.cos(r)))
        d.line([(C + x, C + y) for x, y in pts], fill=255, width=9)


def m_crystal(d):
    poly(d, [(0, -86), (30, -40), (30, 50), (0, 80), (-30, 50), (-30, -40)])
    poly(d, [(-46, -30), (-30, -6), (-30, 62), (-50, 72), (-66, 50), (-66, -6)])
    poly(d, [(48, -20), (66, 4), (66, 54), (50, 70), (30, 56), (30, 4)])


def m_spirit(d):
    pts = arc_pts(0, -20, 52, 180, 360, 40)
    pts += [(52, 50), (34, 36), (18, 58), (0, 40), (-18, 58), (-34, 36), (-52, 50)]
    poly(d, pts)


def m_gravity(d):
    ell(d, 0, 0, 40)
    for r, w in ((62, 10), (84, 8)):
        d.ellipse([C - r, C - r * 0.38, C + r, C + r * 0.38], outline=255, width=w)


def m_light(d):
    poly(d, star(8, 86, 30))
    ell(d, 0, 0, 30)


def m_darkness(d):
    ell(d, 0, 0, 72)
    ell(d, 30, -22, 62, fill=0)


def m_nightmare(d):
    pts = []
    for i in range(41):
        t = i / 40
        pts.append((-86 + 172 * t, -math.sin(t * math.pi) * 52))
    for i in range(41):
        t = 1 - i / 40
        pts.append((-86 + 172 * t, math.sin(t * math.pi) * 52))
    poly(d, pts)
    ell(d, 0, 0, 30, fill=0)
    ell(d, 0, 0, 22, 30, fill=255)
    ell(d, 0, 0, 7, 26, fill=0)


def m_time(d):
    poly(d, [(-50, -78), (50, -78), (50, -66), (8, -6), (8, 6), (50, 66), (50, 78), (-50, 78), (-50, 66),
             (-8, 6), (-8, -6), (-50, -66)])


def m_phoenix(d):
    for s in (-1, 1):
        pts = [(10, -24), (40, -62), (88, -80), (70, -52), (86, -42), (62, -26), (76, -10), (46, -2), (52, 14), (14, 12)]
        poly(d, [(s * x, y) for x, y in pts])
    poly(d, teardrop(0, 4, 18, 58))
    ell(d, 0, -40, 14)
    poly(d, [(8, -46), (26, -40), (8, -34)])
    poly(d, [(-12, 14), (12, 14), (34, 84), (10, 60), (0, 88), (-10, 60), (-34, 84)])


def m_dragon(d):
    def bez(a, c, b, n=24):
        return [((1 - t) ** 2 * a[0] + 2 * (1 - t) * t * c[0] + t * t * b[0],
                 (1 - t) ** 2 * a[1] + 2 * (1 - t) * t * c[1] + t * t * b[1]) for t in (i / n for i in range(n + 1))]
    for x, top in ((-46, -56), (0, -84), (46, -56)):
        outer = bez((x - 18, 74), (x - 30, top + 40), (x + 14, top))
        inner = bez((x + 14, top), (x - 4, top + 50), (x + 16, 74))
        poly(d, outer + inner[1:])


def m_void(d):
    ell(d, 0, 0, 84)
    ell(d, 0, 0, 62, fill=0)
    ell(d, 0, 0, 40)
    ell(d, 0, 0, 28, fill=0)


def m_spectrum(d):
    poly(d, [(-30, 56), (10, -70), (50, 56)])
    for i, a in enumerate((-12, 0, 12)):
        r = math.radians(a)
        thick_line(d, [(30, 0), (30 + 60 * math.cos(r), 60 * math.sin(r))], 10)
    thick_line(d, [(-86, 20), (-10, -6)], 10)


def m_space(d):
    for arm in range(2):
        pts = []
        for i in range(60):
            t = i / 59
            a = arm * math.pi + t * 3.6
            r = 8 + 76 * t
            pts.append((r * math.cos(a), r * math.sin(a) * 0.8))
        d.line([(C + x, C + y) for x, y in pts], fill=255, width=16, joint="curve")
    ell(d, 0, 0, 20)
    for x, y, r in ((-70, -60, 7), (64, 58, 6), (70, -50, 5)):
        poly(d, star(4, r * 2, r * 0.6, 0, x, y))


def m_reaper(d):
    thick_line(d, [(-44, 84), (26, -78)], 14)
    blade = Image.new("L", (SS, SS), 0)
    bd = ImageDraw.Draw(blade)
    ell(bd, -18, -30, 72)
    ell(bd, 4, 10, 74, fill=0)
    b = np.asarray(blade, dtype=np.uint8).copy()
    b[int(C - 10):, :] = 0
    b[:, int(C + 30):] = 0
    d.bitmap((0, 0), Image.fromarray(b), fill=255)


def m_chaos(d):
    ell(d, 0, 0, 24)
    for k in range(8):
        a = math.radians(k * 45)
        dx, dy = math.cos(a), math.sin(a)
        thick_line(d, [(dx * 20, dy * 20), (dx * 70, dy * 70)], 10)
        px, py = -dy, dx
        poly(d, [(dx * 88, dy * 88), (dx * 62 + px * 16, dy * 62 + py * 16), (dx * 62 - px * 16, dy * 62 - py * 16)])


def m_aurora(d):
    for k, y0 in enumerate((-40, 0, 40)):
        pts = [(-82 + 164 * i / 40, y0 + math.sin(i / 40 * math.pi * 2 + k) * 18) for i in range(41)]
        d.line([(C + x, C + y) for x, y in pts], fill=255, width=18 - k * 3, joint="curve")


def m_explosion(d):
    pts = []
    for i in range(22):
        a = math.radians(i * 360 / 22 - 90)
        r = 88 if i % 2 == 0 else 40 + (i % 4) * 8
        pts.append((r * math.cos(a), r * math.sin(a)))
    poly(d, pts)


def m_illusion(d):
    pts = []
    for i in range(120):
        t = i / 119
        a = t * 5.5 * math.pi
        r = 6 + 76 * t
        pts.append((r * math.cos(a), r * math.sin(a)))
    d.line([(C + x, C + y) for x, y in pts], fill=255, width=14, joint="curve")


def m_acid(d):
    poly(d, teardrop(-10, 26, 42, 92))
    ell(d, 46, -40, 16)
    ell(d, 54, 34, 11)
    ell(d, 30, 64, 7)


def m_angel(d):
    d.ellipse([C - 40, C - 92, C + 40, C - 62], outline=255, width=10)
    for s in (-1, 1):
        pts = [(s * 8, -30)]
        for i in range(4):
            a = math.radians(-60 + i * 30)
            pts.append((s * (30 + 60 * math.cos(a)), 10 + 64 * math.sin(a) - 20))
            pts.append((s * (22 + 44 * math.cos(a + 0.2)), 10 + 44 * math.sin(a + 0.2) - 6))
        pts.append((s * 8, 40))
        poly(d, pts)
    ell(d, 0, -10, 12)
    poly(d, [(-12, -4), (12, -4), (20, 60), (-20, 60)])


def m_slime(d):
    pts = arc_pts(0, 10, 72, 180, 360, 50)
    pts += [(72, 10), (72, 52), (-72, 52), (-72, 10)]
    poly(d, pts)
    ell(d, -24, 8, 11, fill=0)
    ell(d, 24, 8, 11, fill=0)
    ell(d, 0, 30, 14, 6, fill=0)


def m_technology(d):
    ell(d, 0, 0, 58)
    for k in range(8):
        a = math.radians(k * 45)
        dx, dy = math.cos(a), math.sin(a)
        px, py = -dy, dx
        poly(d, [(dx * 50 + px * 14, dy * 50 + py * 14), (dx * 82 + px * 10, dy * 82 + py * 10),
                 (dx * 82 - px * 10, dy * 82 - py * 10), (dx * 50 - px * 14, dy * 50 - py * 14)])
    ell(d, 0, 0, 26, fill=0)
    ell(d, 0, 0, 12)


def m_creation(d):
    poly(d, star(4, 86, 18, -90))
    poly(d, star(4, 34, 8, -90, 52, -50))
    poly(d, star(4, 26, 6, -90, -54, 52))


def m_solar(d):
    ell(d, 0, 0, 44)
    for k in range(12):
        a = math.radians(k * 30)
        dx, dy = math.cos(a), math.sin(a)
        px, py = -dy, dx
        poly(d, [(dx * 54 + px * 10, dy * 54 + py * 10), (dx * 88, dy * 88), (dx * 54 - px * 10, dy * 54 - py * 10)])


EMBLEMS = {
    "fire": m_fire, "water": m_water, "grass": m_grass, "wind": m_wind, "storm": m_storm, "earth": m_earth,
    "sound": m_sound, "lava": m_lava, "ice": m_ice, "nature": m_nature, "plasma": m_plasma, "crystal": m_crystal,
    "spirit": m_spirit, "gravity": m_gravity, "light": m_light, "darkness": m_darkness, "nightmare": m_nightmare,
    "time": m_time, "phoenix": m_phoenix, "dragon": m_dragon, "void": m_void, "spectrum": m_spectrum,
    "space": m_space, "reaper": m_reaper, "chaos": m_chaos, "aurora": m_aurora, "explosion": m_explosion,
    "illusion": m_illusion, "acid": m_acid, "angel": m_angel, "slime": m_slime, "technology": m_technology,
    "creation": m_creation, "solar": m_solar,
}


# ----------------------------------------------------------------------------- shading

def emboss(mask, radius):
    """Height map + normals of a flat mask, so it reads like a raised, rounded bevel."""
    m = np.asarray(mask, dtype=np.float64) / 255.0
    h = np.asarray(mask.filter(ImageFilter.GaussianBlur(radius)), dtype=np.float64) / 255.0
    h = np.minimum(h * 1.8, 1.0) * m
    gy, gx = np.gradient(h * radius * 1.6)
    n = np.stack([-gx, -gy, np.ones_like(h)], axis=-1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True)
    return m, h, n


def light(n, spec_pow=24.0):
    diff = np.clip(n @ LIGHT, 0.0, 1.0)
    half = LIGHT + np.array([0.0, 0.0, 1.0])
    half /= np.linalg.norm(half)
    spec = np.clip(n @ half, 0.0, 1.0) ** spec_pow
    return diff, spec


def render(eid, tier, primary, secondary):
    p, s = rgb(primary), rgb(secondary)
    bright, dark = (p, s) if lum(p) >= lum(s) else (s, p)
    rim = TIER_RIM[tier]
    yy, xx = np.mgrid[0:SS, 0:SS].astype(np.float64)
    dx, dy = (xx - C + 0.5) / C, (yy - C + 0.5) / C
    rr = np.sqrt(dx * dx + dy * dy)
    out = np.zeros((SS, SS, 4))

    # orb: a glass sphere tinted with the darker colour, lit from the top left
    R_ORB = 0.86
    inside = rr < R_ORB
    z = np.sqrt(np.clip(R_ORB * R_ORB - rr * rr, 0.0, None)) / R_ORB
    nrm = np.stack([dx / R_ORB, dy / R_ORB, z], axis=-1)
    diff, spec = light(nrm, 40.0)
    base_dark = np.array(mix(dark, (8, 8, 14), 0.55))
    base_lit = np.array(mix(dark, bright, 0.35))
    col = base_dark[None, None, :] * (1 - diff[..., None]) + base_lit[None, None, :] * diff[..., None]
    # inner glow from the core in the bright colour
    core = np.clip(1.0 - rr / 0.75, 0.0, 1.0) ** 1.6
    col = col + np.array(bright)[None, None, :] * core[..., None] * 0.35
    # rim light on the bottom right
    edge = np.clip((rr - R_ORB * 0.72) / (R_ORB * 0.28), 0.0, 1.0) * np.clip(dx * 0.6 + dy * 0.8, 0.0, 1.0)
    col = col + np.array(bright)[None, None, :] * edge[..., None] * 0.45
    out[..., :3] = np.where(inside[..., None], col, 0.0)
    out[..., 3] = inside * 255.0

    # emblem: raised, bevelled, with a drop shadow on the orb
    mask = new_mask()
    EMBLEMS[eid](ImageDraw.Draw(mask))
    mask = mask.resize((SS, SS))
    sh = mask.transform(mask.size, Image.AFFINE, (1, 0, -7, 0, 1, -9)).filter(ImageFilter.GaussianBlur(6))
    sha = np.asarray(sh, dtype=np.float64) / 255.0 * inside
    out[..., :3] *= (1.0 - 0.6 * sha[..., None])
    m, h, n = emboss(mask, 9)
    diff, spec = light(n, 30.0)
    fill_hi = np.array(mix(bright, (255, 255, 255), 0.35))
    fill_lo = np.array(mix(bright, dark, 0.55))
    grad = np.clip((yy - (C - 90)) / 180.0, 0.0, 1.0)  # top lighter than bottom
    tone = np.clip(diff * 0.85 + 0.25 - grad * 0.2, 0.0, 1.0)
    ecol = fill_lo[None, None, :] * (1 - tone[..., None]) + fill_hi[None, None, :] * tone[..., None]
    ecol = ecol + 255.0 * spec[..., None] * 0.75
    # thin dark outline so the emblem reads at 16 px
    outline = np.asarray(mask.filter(ImageFilter.MaxFilter(9)), dtype=np.float64) / 255.0
    ring = np.clip(outline - m, 0.0, 1.0) * inside
    out[..., :3] = out[..., :3] * (1 - ring[..., None] * 0.75) + np.array((10, 8, 14))[None, None, :] * ring[..., None] * 0.75
    out[..., :3] = out[..., :3] * (1 - m[..., None]) + ecol * m[..., None]

    # metallic bezel in the tier colour (a torus: cross-section normal)
    R0, R1 = R_ORB - 0.02, 0.99
    bez = (rr >= R0) & (rr < R1)
    mid, half_w = (R0 + R1) / 2, (R1 - R0) / 2
    u = np.clip((rr - mid) / half_w, -1.0, 1.0)
    nz = np.sqrt(np.clip(1 - u * u, 0, None))
    with np.errstate(invalid="ignore", divide="ignore"):
        ux, uy = np.where(rr > 0, dx / rr, 0), np.where(rr > 0, dy / rr, 0)
    bn = np.stack([ux * u, uy * u, nz], axis=-1)
    diff, spec = light(bn, 18.0)
    rim_dark = np.array(mix(rim, (0, 0, 0), 0.65))
    rim_lit = np.array(mix(rim, (255, 255, 255), 0.25))
    bcol = rim_dark[None, None, :] * (1 - diff[..., None]) + rim_lit[None, None, :] * diff[..., None]
    bcol = bcol + 255.0 * spec[..., None] * 0.8
    out[..., :3] = np.where(bez[..., None], bcol, out[..., :3])
    out[..., 3] = np.where(bez, 255.0, out[..., 3])

    # glossy highlight on the glass
    gl = Image.new("L", (SS, SS), 0)
    ImageDraw.Draw(gl).ellipse([C - 78, C - 92, C + 30, C - 30], fill=110)
    gl = np.asarray(gl.filter(ImageFilter.GaussianBlur(10)), dtype=np.float64) / 255.0 * inside
    out[..., :3] = out[..., :3] + (255.0 - out[..., :3]) * gl[..., None]

    img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
    return img.resize((OUT, OUT), Image.LANCZOS)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--modid", default="elementalbg")
    parser.add_argument("--out", default=str(Path(__file__).resolve().parent.parent / "src" / "main" / "resources"))
    parser.add_argument("--preview", default="")
    args = parser.parse_args()
    root = Path(args.out) / "assets" / args.modid / "textures" / "gui" / "element"
    root.mkdir(parents=True, exist_ok=True)
    icons = []
    for eid, tier, primary, secondary, _code in ELEMENTS:
        img = render(eid, tier, primary, secondary)
        img.save(root / f"{eid}.png", optimize=True)
        icons.append((eid, img))
    if args.preview:
        cols = 9
        rows = (len(icons) + cols - 1) // cols
        cell = 2 * OUT + 8
        sheet = Image.new("RGBA", (cols * cell, rows * (cell + 40) + 8), (24, 24, 32, 255))
        for i, (eid, img) in enumerate(icons):
            x, y = (i % cols) * cell + 4, (i // cols) * (cell + 40) + 4
            sheet.alpha_composite(img.resize((2 * OUT, 2 * OUT), Image.LANCZOS), (x, y))
            sheet.alpha_composite(img.resize((16, 16), Image.LANCZOS).resize((32, 32), Image.NEAREST), (x, y + 2 * OUT + 4))
            ImageDraw.Draw(sheet).text((x + 38, y + 2 * OUT + 12), eid, fill=(220, 220, 230, 255))
        sheet.save(args.preview)
    print(f"Wrote {len(icons)} icons to {root}")


if __name__ == "__main__":
    main()
