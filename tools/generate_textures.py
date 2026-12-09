#!/usr/bin/env python3
"""Generate every placeholder PNG + matching JSON model/particle files for ElementalMine.

Usage (from the project root):
    pip install Pillow
    python tools/generate_textures.py            # writes into src/main/resources/assets/elementalbg
    python tools/generate_textures.py --modid other --out path/to/resources

Outputs:
    textures/item/elemental_shard.png, elemental_diamond.png, spell_scroll.png   (16x16)
    (element icons: see generate_element_icons_3d.py)
    textures/particle/element_spark.png, element_glow.png, element_ring.png      (16x16)
    textures/mob_effect/stunned.png, rooted.png, frozen.png, time_stopped.png,
    dazzled.png, disoriented.png, rebirth.png, soul_seal.png, corroded.png    (18x18)
    models/item/*.json, particles/*.json
Keep ELEMENTS in sync with ElementRegistry.java (same ids and colors).
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

TIER_RIM = {
    "starter": (0xB0, 0xB0, 0xB0),
    "basic": (0x6F, 0xD0, 0x6F),
    "common_fusion": (0x4F, 0xA8, 0xFF),
    "rare": (0xB2, 0x5C, 0xFF),
    "superior": (0xFF, 0xB8, 0x30),
}

# id, tier, primary, secondary, 2-letter code
ELEMENTS = [
    ("fire", "starter", 0xFF5A1F, 0xFFD23F, "FI"),
    ("water", "starter", 0x2E8BFF, 0x9FE3FF, "WA"),
    ("grass", "starter", 0x3FBF3F, 0xB5F27A, "GR"),
    ("wind", "basic", 0xCFF5E7, 0x7FD6C2, "WI"),
    ("storm", "basic", 0x8C7BFF, 0xFFF36B, "ST"),
    ("earth", "basic", 0x8B5A2B, 0xC9A26B, "EA"),
    ("sound", "basic", 0xE86BFF, 0xFFC2F5, "SO"),
    ("lava", "common_fusion", 0xFF3B00, 0x7A1E00, "LA"),
    ("ice", "common_fusion", 0xA8E6FF, 0xFFFFFF, "IC"),
    ("nature", "common_fusion", 0x2E9E4F, 0xF2E85C, "NA"),
    ("plasma", "common_fusion", 0xFF3DF2, 0x7A2BFF, "PL"),
    ("crystal", "common_fusion", 0x7FF0FF, 0xD9A8FF, "CR"),
    ("spirit", "common_fusion", 0x9CFFD9, 0xE7FFF6, "SP"),
    ("gravity", "rare", 0x5B2A86, 0x1A0B2E, "GV"),
    ("light", "rare", 0xFFF7C2, 0xFFD54A, "LI"),
    ("darkness", "rare", 0x2B1B3D, 0x6A2C91, "DA"),
    ("nightmare", "rare", 0x8A0F3C, 0x1B0010, "NI"),
    ("time", "rare", 0xE8C66A, 0x5A4A2A, "TI"),
    ("phoenix", "rare", 0xFF7A1A, 0xFFE14A, "PH"),
    ("dragon", "rare", 0xC0262D, 0xFFB000, "DR"),
    ("void", "superior", 0x14001F, 0xB07CFF, "VO"),
    ("spectrum", "superior", 0xFF5CA8, 0x5CE1FF, "SC"),
    ("space", "superior", 0x0B1340, 0x8F7BFF, "SA"),
    ("reaper", "superior", 0x3A3A3A, 0x9B0000, "RE"),
    ("chaos", "superior", 0xD41E6A, 0x2BFF9E, "CH"),
    ("aurora", "superior", 0x4DFFB8, 0xB266FF, "AU"),
    ("explosion", "superior", 0xFF8A00, 0xFF2A00, "EX"),
    ("illusion", "superior", 0xC59BFF, 0xFFFFFF, "IL"),
    ("acid", "superior", 0xA6FF00, 0x3B5E00, "AC"),
    ("angel", "superior", 0xFFFFFF, 0xFFE8A3, "AN"),
    ("slime", "superior", 0x6BFF6B, 0x1E8C3A, "SL"),
    ("technology", "superior", 0x00E5FF, 0x3C3C50, "TE"),
    ("creation", "superior", 0xFFD6F0, 0xA6F0FF, "CN"),
    ("solar", "superior", 0xFFB300, 0xFF4500, "SU"),
]

# 3x5 pixel font, rows top to bottom, '1' = pixel
FONT = {
    "A": ["010", "101", "111", "101", "101"], "C": ["011", "100", "100", "100", "011"],
    "D": ["110", "101", "101", "101", "110"], "E": ["111", "100", "110", "100", "111"],
    "F": ["111", "100", "110", "100", "100"], "G": ["011", "100", "101", "101", "011"],
    "H": ["101", "101", "111", "101", "101"], "I": ["111", "010", "010", "010", "111"],
    "L": ["100", "100", "100", "100", "111"], "N": ["101", "111", "111", "111", "101"],
    "O": ["010", "101", "101", "101", "010"], "P": ["110", "101", "110", "100", "100"],
    "R": ["110", "101", "110", "101", "101"], "S": ["011", "100", "010", "001", "110"],
    "T": ["111", "010", "010", "010", "010"], "U": ["101", "101", "101", "101", "111"],
    "V": ["101", "101", "101", "101", "010"], "W": ["101", "101", "111", "111", "101"],
    "X": ["101", "101", "010", "101", "101"],
}


def rgb(value):
    return (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def luminance(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def element_icon(primary, secondary, rim, code, size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = (size - 1) / 2.0
    r_out = size / 2.0 - 0.5
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c)
            if d > r_out:
                continue
            if d > r_out - 2.0:
                px[x, y] = rim + (255,)
            elif d > r_out - 3.0:
                px[x, y] = (20, 20, 28, 255)
            else:
                t = min(1.0, max(0.0, (y + x * 0.3) / (size * 1.3)))
                col = lerp(primary, secondary, t)
                shine = max(0.0, 1.0 - math.hypot(x - c * 0.7, y - c * 0.6) / (size * 0.35)) * 0.35
                col = lerp(col, (255, 255, 255), shine)
                px[x, y] = col + (255,)
    avg = lerp(primary, secondary, 0.5)
    ink = (20, 20, 28) if luminance(avg) > 150 else (250, 250, 250)
    shadow = (250, 250, 250) if ink[0] < 128 else (20, 20, 28)
    scale = 2
    glyph_w = 3 * scale
    gap = scale
    total_w = glyph_w * 2 + gap
    x0 = (size - total_w) // 2
    y0 = (size - 5 * scale) // 2
    for idx, ch in enumerate(code):
        rows = FONT[ch]
        gx = x0 + idx * (glyph_w + gap)
        for ry, row in enumerate(rows):
            for rx, bit in enumerate(row):
                if bit != "1":
                    continue
                for sy in range(scale):
                    for sx in range(scale):
                        X = gx + rx * scale + sx
                        Y = y0 + ry * scale + sy
                        if X + 1 < size and Y + 1 < size and px[X + 1, Y + 1][3] > 0:
                            px[X + 1, Y + 1] = shadow + (160,)
        for ry, row in enumerate(rows):
            for rx, bit in enumerate(row):
                if bit != "1":
                    continue
                for sy in range(scale):
                    for sx in range(scale):
                        px[gx + rx * scale + sx, y0 + ry * scale + sy] = ink + (255,)
    return img


def shard_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (12, 6), (10, 14), (6, 14), (4, 6)], fill=(90, 220, 255, 255), outline=(30, 70, 120, 255))
    d.polygon([(8, 1), (9, 6), (8, 14), (6, 14), (4, 6)], fill=(170, 245, 255, 255))
    d.line([(8, 2), (8, 12)], fill=(255, 255, 255, 200))
    d.point([(11, 3), (3, 10)], fill=(255, 255, 255, 255))
    return img


def diamond_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(2, 6), (5, 2), (11, 2), (14, 6), (8, 14)], fill=(255, 120, 230, 255), outline=(90, 20, 90, 255))
    d.polygon([(2, 6), (14, 6), (8, 14)], fill=(190, 70, 255, 255), outline=(90, 20, 90, 255))
    d.polygon([(5, 2), (8, 6), (11, 2)], fill=(255, 200, 250, 255))
    d.line([(4, 6), (8, 12)], fill=(255, 230, 255, 220))
    d.point([(13, 1), (1, 12)], fill=(255, 255, 255, 255))
    return img


def scroll_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 3, 12, 12], fill=(240, 220, 170, 255), outline=(120, 80, 40, 255))
    d.rectangle([2, 2, 13, 4], fill=(170, 110, 50, 255), outline=(90, 55, 20, 255))
    d.rectangle([2, 11, 13, 13], fill=(170, 110, 50, 255), outline=(90, 55, 20, 255))
    d.ellipse([5, 5, 10, 10], outline=(160, 60, 255, 255))
    d.point([(7, 7), (8, 8), (7, 8), (8, 7)], fill=(255, 190, 60, 255))
    return img


def particle_texture(kind):
    size = 16
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = (size - 1) / 2.0
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2.0)
            if kind == "spark":
                a = max(0.0, 1.0 - d * 1.6) ** 1.5
                cross = max(0.0, 1.0 - min(abs(x - c), abs(y - c)) / 1.2) * max(0.0, 1.0 - d)
                a = min(1.0, a + cross * 0.8)
            elif kind == "glow":
                a = max(0.0, 1.0 - d) ** 2.2
            else:  # ring
                a = max(0.0, 1.0 - abs(d - 0.75) / 0.18)
            if a > 0.0:
                px[x, y] = (255, 255, 255, int(255 * min(1.0, a)))
    return img


def effect_icon(color, shape):
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    col = rgb(color) + (255,)
    dark = tuple(max(0, v - 90) for v in rgb(color)) + (255,)
    if shape == "stunned":
        d.polygon([(10, 1), (4, 10), (8, 10), (6, 17), (14, 7), (10, 7)], fill=col, outline=dark)
    elif shape == "rooted":
        d.line([(9, 2), (9, 12)], fill=dark, width=3)
        d.line([(9, 12), (3, 16)], fill=col, width=2)
        d.line([(9, 12), (15, 16)], fill=col, width=2)
        d.line([(9, 12), (9, 17)], fill=col, width=2)
        d.ellipse([5, 1, 13, 7], fill=col, outline=dark)
    elif shape == "frozen":
        for a in range(0, 180, 60):
            r = math.radians(a)
            dx, dy = math.cos(r) * 7, math.sin(r) * 7
            d.line([(9 - dx, 9 - dy), (9 + dx, 9 + dy)], fill=col, width=2)
        d.ellipse([7, 7, 11, 11], fill=dark)
    elif shape == "dazzled":
        for a in range(0, 360, 45):
            r = math.radians(a)
            ln = 8 if a % 90 == 0 else 6
            d.line([(9, 9), (9 + math.cos(r) * ln, 9 + math.sin(r) * ln)], fill=col, width=1)
        d.ellipse([5, 5, 13, 13], fill=(255, 255, 255, 255), outline=col)
    elif shape == "disoriented":
        pts = []
        for i in range(40):
            t = i / 39 * 4 * math.pi
            rr = 1 + t * 0.55
            pts.append((9 + math.cos(t) * rr, 9 + math.sin(t) * rr))
        d.line(pts, fill=col, width=2)
        d.ellipse([7, 7, 11, 11], fill=dark)
    elif shape == "rebirth":
        d.polygon([(9, 1), (13, 8), (12, 14), (9, 17), (6, 14), (5, 8)], fill=col, outline=dark)
        d.polygon([(9, 7), (11, 11), (10, 14), (8, 14), (7, 11)], fill=(255, 238, 160, 255))
        d.line([(2, 10), (5, 8)], fill=col, width=2)
        d.line([(16, 10), (13, 8)], fill=col, width=2)
    elif shape == "soul_seal":
        # a padlock over a heart: no healing
        d.polygon([(9, 17), (2, 9), (2, 5), (5, 2), (9, 5), (13, 2), (16, 5), (16, 9)], fill=dark)
        d.arc([5, 3, 13, 11], 180, 360, fill=col, width=2)
        d.rectangle([4, 8, 14, 15], fill=col, outline=dark)
        d.rectangle([8, 10, 10, 13], fill=dark)
    elif shape == "corroded":
        # a dripping acid drop eating a shield
        d.polygon([(3, 2), (15, 2), (15, 9), (9, 16), (3, 9)], fill=(110, 110, 110, 255), outline=(60, 60, 60, 255))
        d.ellipse([7, 5, 11, 9], fill=(0, 0, 0, 0))
        d.ellipse([4, 9, 7, 12], fill=(0, 0, 0, 0))
        d.polygon([(12, 2), (15, 8), (9, 8)], fill=col)
        d.ellipse([9, 6, 15, 12], fill=col, outline=dark)
        d.point([(13, 8)], fill=(235, 255, 200, 255))
        d.line([(11, 13), (11, 16)], fill=col, width=1)
    else:  # time_stopped
        d.ellipse([1, 1, 16, 16], fill=col, outline=dark)
        d.line([(9, 9), (9, 4)], fill=dark, width=2)
        d.line([(9, 9), (13, 9)], fill=dark, width=2)
    return img


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def save(img, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--modid", default="elementalbg")
    parser.add_argument("--out", default=str(Path(__file__).resolve().parent.parent / "src" / "main" / "resources"))
    args = parser.parse_args()
    root = Path(args.out) / "assets" / args.modid
    count = 0

    items = {"elemental_shard": shard_texture(), "elemental_diamond": diamond_texture(),
             "spell_scroll": scroll_texture()}
    for name, img in items.items():
        save(img, root / "textures" / "item" / f"{name}.png")
        write_json(root / "models" / "item" / f"{name}.json",
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"{args.modid}:item/{name}"}})
        count += 1

    # Element icons (textures/gui/element/<id>.png) are made by generate_element_icons_3d.py since 0.11.0.

    for kind in ("spark", "glow", "ring"):
        save(particle_texture(kind), root / "textures" / "particle" / f"element_{kind}.png")
        write_json(root / "particles" / f"element_{kind}.json", {"textures": [f"{args.modid}:element_{kind}"]})
        count += 1

    effects = {"stunned": 0xFFF36B, "rooted": 0x3FBF3F, "frozen": 0xA8E6FF, "time_stopped": 0xE8C66A,
               "dazzled": 0xFFD84A, "disoriented": 0xB01E5A, "rebirth": 0xFF7A1A,
               "soul_seal": 0x7CFFC4, "corroded": 0x9BE22B}
    for name, color in effects.items():
        save(effect_icon(color, name), root / "textures" / "mob_effect" / f"{name}.png")
        count += 1

    codes = [e[4] for e in ELEMENTS]
    assert len(codes) == len(set(codes)) == 34, "element codes must be unique and 34"
    print(f"Generated {count} textures under {root}")


if __name__ == "__main__":
    main()
