#!/usr/bin/env python3
"""Generates the GeckoLib beast models used by BEAST_CHARGE ultimates (dragon_rampage, phoenix_descent).

Writes into src/main/resources/assets/elementalbg/:
  geo/ebg_dragon.geo.json, geo/ebg_phoenix.geo.json      (Bedrock geometry 1.12.0, GeckoLib 4)
  animations/ebg_beast.animation.json                     (animation.ebg_dragon.fly, animation.ebg_phoenix.fly)
  textures/entity/ebg_dragon.png, ebg_phoenix.png         (greyscale, tinted per element in the renderer)

Model space: 16 units = 1 block, the creature's nose points to -Z, centred on the origin (the projectile
position is the creature's centre). The renderer scales it up and turns it along the flight direction.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/elementalbg"
TEX = 128


def cube(origin, size, uv=(0, 0), inflate=0.0, rotation=None, pivot=None):
    c = {"origin": list(origin), "size": list(size), "uv": list(uv)}
    if inflate:
        c["inflate"] = inflate
    if rotation:
        c["rotation"] = list(rotation)
        c["pivot"] = list(pivot)
    return c


def bone(name, pivot, cubes=(), parent=None, rotation=None):
    b = {"name": name, "pivot": list(pivot)}
    if parent:
        b["parent"] = parent
    if rotation:
        b["rotation"] = list(rotation)
    if cubes:
        b["cubes"] = list(cubes)
    return b


# UV regions on the 128x128 sheet (box UV): scales on top, membrane in the middle, glow core at the bottom
SCALE = (0, 0)
MEMBRANE = (0, 48)
CORE = (0, 96)


def geometry(ident, bones, bounds_w, bounds_h):
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": ident,
                "texture_width": TEX,
                "texture_height": TEX,
                "visible_bounds_width": bounds_w,
                "visible_bounds_height": bounds_h,
                "visible_bounds_offset": [0, 0, 0],
            },
            "bones": bones,
        }],
    }


def dragon():
    b = [bone("root", (0, 0, 0))]
    b.append(bone("body", (0, 0, 0), [
        cube((-5, -4, -10), (10, 8, 20), SCALE),
        cube((-3.5, -5, -8), (7, 1, 16), CORE),                       # belly glow
        cube((-0.5, 4, -8), (1, 2, 3), SCALE),                         # back spikes
        cube((-0.5, 4, -2), (1, 3, 3), SCALE),
        cube((-0.5, 4, 4), (1, 2, 3), SCALE),
    ], "root"))
    b.append(bone("neck", (0, 1, -10), [cube((-3, -2, -18), (6, 6, 9), SCALE)], "body"))
    b.append(bone("head", (0, 2, -17), [
        cube((-4, -2, -26), (8, 6, 9), SCALE),
        cube((-3, -1, -32), (6, 3, 6), SCALE),                         # snout
        cube((1, 1, -30.5), (1, 1, 1), CORE),                          # nostrils
        cube((-2, 1, -30.5), (1, 1, 1), CORE),
        cube((2.2, 2, -25.5), (1.6, 1.2, 1), CORE),                    # eyes
        cube((-3.8, 2, -25.5), (1.6, 1.2, 1), CORE),
        cube((2, 3, -21), (1.5, 1.5, 8), SCALE, rotation=(28, 12, 0), pivot=(2.5, 4, -19)),   # horns
        cube((-3.5, 3, -21), (1.5, 1.5, 8), SCALE, rotation=(28, -12, 0), pivot=(-2.5, 4, -19)),
    ], "neck"))
    b.append(bone("jaw", (0, -1, -24), [cube((-3, -3, -32), (6, 2, 8), SCALE)], "head"))
    for side, name in ((1, "l"), (-1, "r")):
        x0 = 5 if side > 0 else -5 - 30
        b.append(bone(f"wing_{name}", (5 * side, 3, -4), [
            cube((x0, 2.5, -6), (30, 2, 2.5), SCALE),                  # arm bone
            cube((x0, 3, -4), (30, 0.6, 16), MEMBRANE),                # membrane
        ], "body"))
        tx = 35 * side
        x1 = 35 if side > 0 else -35 - 24
        b.append(bone(f"wing_{name}_tip", (tx, 3, -5), [
            cube((x1, 2.6, -6), (24, 1.6, 2), SCALE),
            cube((x1, 3, -4), (24, 0.6, 12), MEMBRANE),
            cube((x1 + (20 if side > 0 else 0), 2.6, -7), (4, 1.2, 3), SCALE),   # claw at the tip
        ], f"wing_{name}"))
        lx = 3 if side > 0 else -5
        b.append(bone(f"leg_front_{name}", (4 * side, -3, -6),
                      [cube((lx, -8, -7), (2, 5, 3), SCALE)], "body", rotation=(45, 0, 0)))
        b.append(bone(f"leg_back_{name}", (4 * side, -3, 6),
                      [cube((lx - (0 if side > 0 else 0.5), -9, 5), (2.5, 6, 3.5), SCALE)], "body",
                      rotation=(60, 0, 0)))
    b.append(bone("tail1", (0, 0, 10), [cube((-3, -3, 10), (6, 6, 12), SCALE),
                                       cube((-0.5, 3, 13), (1, 2, 3), SCALE)], "body"))
    b.append(bone("tail2", (0, 0, 22), [cube((-2, -2, 22), (4, 4, 12), SCALE)], "tail1"))
    b.append(bone("tail3", (0, 0, 34), [cube((-1, -1, 34), (2, 2, 12), SCALE),
                                       cube((-4, -0.3, 40), (8, 0.6, 7), MEMBRANE)], "tail2"))
    return geometry("geometry.ebg_dragon", b, 8, 4)


def phoenix():
    b = [bone("root", (0, 0, 0))]
    b.append(bone("body", (0, 0, 0), [
        cube((-4, -3, -8), (8, 6, 16), SCALE),
        cube((-3, -4, -6), (6, 1, 11), CORE),
    ], "root"))
    b.append(bone("neck", (0, 1, -8), [cube((-2, -1.5, -13), (4, 4, 6), SCALE)], "body"))
    b.append(bone("head", (0, 2, -13), [
        cube((-3, -1, -19), (6, 5, 7), SCALE),
        cube((-1, 0, -23), (2, 2, 4), CORE),                           # beak
        cube((1.6, 2, -18.5), (1.6, 1, 1), CORE),
        cube((-3.2, 2, -18.5), (1.6, 1, 1), CORE),
    ], "neck"))
    b.append(bone("crest", (0, 4, -15), [
        cube((-0.3, 4, -15), (0.6, 7, 5), MEMBRANE, rotation=(-35, 0, 0), pivot=(0, 4, -15)),
        cube((-2.3, 4, -14), (0.6, 5, 4), MEMBRANE, rotation=(-45, 0, -18), pivot=(-2, 4, -14)),
        cube((1.7, 4, -14), (0.6, 5, 4), MEMBRANE, rotation=(-45, 0, 18), pivot=(2, 4, -14)),
    ], "head"))
    for side, name in ((1, "l"), (-1, "r")):
        x0 = 4 if side > 0 else -4 - 26
        b.append(bone(f"wing_{name}", (4 * side, 2, -3), [
            cube((x0, 1.6, -5), (26, 1.6, 3), SCALE),
            cube((x0, 2, -2), (26, 0.5, 14), MEMBRANE),
        ], "body"))
        tx = 30 * side
        b.append(bone(f"wing_{name}_tip", (tx, 2, -4), [], f"wing_{name}"))
        # long primary feathers fanning out from the tip
        feathers = []
        for i in range(5):
            ang = (-10 + i * 16) * side
            length = 26 - i * 3
            fx = 30 if side > 0 else -30 - length
            feathers.append(cube((fx, 2, -5 + i * 0.4), (length, 0.5, 4.5), MEMBRANE,
                                 rotation=(0, ang, 0), pivot=(tx, 2, -3)))
        b[-1]["cubes"] = feathers
    b.append(bone("tail1", (0, 0, 8), [cube((-2.5, -2, 8), (5, 4, 6), SCALE)], "body"))
    tail = []
    for i, ang in enumerate((-24, -10, 0, 10, 24)):
        length = 30 if ang == 0 else 26 - abs(ang) * 0.2
        tail.append(cube((-2.2, -0.25, 13), (4.4, 0.5, length), MEMBRANE, rotation=(0, ang, 0), pivot=(0, 0, 13)))
    b.append(bone("tail2", (0, 0, 13), tail, "tail1"))
    return geometry("geometry.ebg_phoenix", b, 8, 4)


def kf(times_values, smooth=True):
    out = {}
    for t, v in times_values:
        key = f"{t:.2f}".rstrip("0").rstrip(".") if t else "0.0"
        if "." not in key:
            key += ".0"
        out[key] = {"post": list(v), "lerp_mode": "catmullrom"} if smooth else list(v)
    return out


def wave(length, amp, phase=0.0, axis=2, base=0.0, steps=8):
    """Sine keyframes over one loop on the given axis (0=x,1=y,2=z)."""
    keys = []
    for i in range(steps + 1):
        t = length * i / steps
        v = [0.0, 0.0, 0.0]
        v[axis] = round(base + amp * math.sin(2 * math.pi * i / steps + phase), 2)
        keys.append((round(t, 3), v))
    return kf(keys)


def flight(length, flap, tip_lag, tail_amp, jaw):
    bones = {
        "wing_l": {"rotation": wave(length, flap, 0.0, 2, 4)},
        "wing_r": {"rotation": wave(length, -flap, 0.0, 2, -4)},
        "wing_l_tip": {"rotation": wave(length, flap * 0.7, -tip_lag, 2, 2)},
        "wing_r_tip": {"rotation": wave(length, -flap * 0.7, -tip_lag, 2, -2)},
        "body": {"position": wave(length, 1.2, math.pi, 1)},
        "neck": {"rotation": wave(length, 4, math.pi / 2, 0)},
        "tail1": {"rotation": wave(length, tail_amp, 0.0, 1)},
        "tail2": {"rotation": wave(length, tail_amp * 1.2, -0.8, 1)},
    }
    if jaw:
        bones["jaw"] = {"rotation": wave(length, 14, 0.0, 0, 14)}
        bones["tail3"] = {"rotation": wave(length, tail_amp * 1.4, -1.6, 1)}
        bones["head"] = {"rotation": wave(length, 5, math.pi, 0)}
    else:
        bones["crest"] = {"rotation": wave(length, 6, 0.6, 0)}
        bones["tail2"]["rotation"] = wave(length, 8, -0.8, 0)
    return {"loop": True, "animation_length": length, "bones": bones}


def texture(path, seed, feathers):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (TEX, TEX))
    px = img.load()
    for y in range(TEX):
        for x in range(TEX):
            if y < 48:     # scales / plumage: bright body with soft darker seams
                if feathers:
                    v = 0.78 + 0.22 * abs(math.sin(x * 0.55)) * (0.8 + 0.2 * math.sin(y * 0.4))
                else:
                    sx = (x + (y // 4 % 2) * 2) % 4
                    sy = y % 4
                    seam = 1.0 if sx == 0 or sy == 0 else 0.0
                    v = 0.95 - 0.4 * seam + rnd.uniform(-0.04, 0.04)
                a = 0.95
            elif y < 96:   # membrane / feathers: veins run along the wing (texture v axis), translucent between
                vein = abs(math.sin((y - 48) * (0.8 if feathers else 0.45))) ** 8
                edge = 1.0 if (x % 32) < 2 else 0.0
                v = 0.75 + 0.25 * max(vein, edge)
                a = 0.5 + 0.4 * max(vein, edge)
            else:          # glowing core
                v = 1.0
                a = 1.0
            c = int(max(0, min(1, v)) * 255)
            px[x, y] = (c, c, c, int(a * 255))
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main():
    geo = ROOT / "geo"
    geo.mkdir(parents=True, exist_ok=True)
    (geo / "ebg_dragon.geo.json").write_text(json.dumps(dragon(), indent=1))
    (geo / "ebg_phoenix.geo.json").write_text(json.dumps(phoenix(), indent=1))
    anims = ROOT / "animations"
    anims.mkdir(parents=True, exist_ok=True)
    data = {
        "format_version": "1.8.0",
        "animations": {
            "animation.ebg_dragon.fly": flight(1.2, 32, 0.9, 9, True),
            "animation.ebg_phoenix.fly": flight(0.9, 38, 1.1, 0, False),
        },
    }
    (anims / "ebg_beast.animation.json").write_text(json.dumps(data, indent=1))
    texture(ROOT / "textures/entity/ebg_dragon.png", 7, False)
    texture(ROOT / "textures/entity/ebg_phoenix.png", 11, True)
    print("written to", ROOT)


if __name__ == "__main__":
    main()
