#!/usr/bin/env python3
"""The ruin guardian's textures, painted from the same boxes its model is made of (RuinGuardianModel.java):
deepslate-brick stone laid in courses, moss on what faces up, a carved rune on the chest and eye slits in the head; and
its glow (the eyes and the rune, violet) for the emissive layer. Also its spawn egg. Writes into the mod's assets."""
import random
from PIL import Image

W, H = 128, 64
# part, (u, v), (w, h, d), kind
BOXES = [
    ("torso", (0, 0), (16, 14, 9), "torso"),
    ("waist", (0, 23), (12, 4, 7), "plain"),
    ("pauldron", (50, 0), (7, 5, 10), "pauldron"),
    ("head", (84, 0), (9, 9, 8), "head"),
    ("brow", (84, 17), (11, 4, 4), "brow"),
    ("upper_arm", (0, 34), (5, 14, 5), "arm"),
    ("fist", (24, 34), (7, 7, 7), "fist"),
    ("leg", (56, 34), (6, 16, 6), "leg"),
    # a broken column it carries on one shoulder, and its snapped top: the outline no golem has
    ("relic", (84, 26), (4, 12, 4), "relic"),
    ("relic_top", (100, 26), (2, 2, 3), "relic"),
]
# (the value family of the ruins it guards, lifted: an entity is lit dimmer than a block's faces, so at the same texture
# values it read darker than the arch behind it. It should be the lightest stone in the ruin; a little cooler, its own)
STONE = [(118, 118, 124), (134, 134, 140), (150, 150, 156), (166, 166, 172), (186, 186, 192)]
MORTAR = (98, 98, 104)
# (vanilla's mossy cobblestone greens)
MOSS = [(82, 93, 57), (90, 109, 65), (98, 121, 65), (115, 133, 82)]
# the one accent: violet eyes, and a dim rune (plum, violet, one pale-lilac pixel; never white)
PLUM = (92, 52, 132)
VIOLET = (176, 116, 250)
LILAC = (214, 182, 255)
CARVE = (46, 42, 54)


def faces(u, v, w, h, d):
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "side_a": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "side_b": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def stone(img, rect, rng, light=0, courses=True, moss=0.0):
    x0, y0, w, h = rect
    off = rng.randrange(6)
    for y in range(h):
        row = y // 5
        # (light from above: the upper rows of a face lighter, the lower darker)
        grade = 1 if courses and y < h * 0.3 else -1 if courses and y >= h * 0.72 else 0
        for x in range(w):
            k = 2 + light + grade + rng.choice((-1, 0, 0, 0, 1))
            c = STONE[max(0, min(4, k))]
            # (courses every five rows, joints every eight: fewer, larger stones read at range)
            if courses and (y % 5 == 4 or (x + off + (4 if row % 2 else 0)) % 8 == 7):
                c = MORTAR
            if moss and rng.random() < moss:
                c = rng.choice(MOSS)
            img.putpixel((x0 + x, y0 + y), c + (255,))


def main(out):
    rng = random.Random(7)
    tex = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for _, (u, v), (w, h, d), kind in BOXES:
        f = faces(u, v, w, h, d)
        top_moss = 0.55 if kind in ("pauldron", "brow", "torso", "head", "relic") else 0.0 if kind == "fist" else 0.2
        stone(tex, f["up"], rng, light=1, courses=False, moss=top_moss)
        stone(tex, f["down"], rng, light=-1, courses=False)
        for side in ("side_a", "side_b", "back", "front"):
            stone(tex, f[side], rng, light=0)
        # (a worn, lighter edge along the top of each face: reads as form, not a flat block; moss creeping over it from
        # the top of the mossy parts, never down the sides)
        for name in ("front", "side_a", "side_b", "back"):
            x0, y0, w, h = f[name]
            for x in range(w):
                tex.putpixel((x0 + x, y0), STONE[4] + (255,))
                if top_moss >= 0.5 and rng.random() < 0.45:
                    tex.putpixel((x0 + x, y0), rng.choice(MOSS) + (255,))
                    if rng.random() < 0.3:
                        tex.putpixel((x0 + x, y0 + 1), rng.choice(MOSS[:2]) + (255,))
        fx, fy, fw, fh = f["front"]
        if kind == "head":
            # a heavy face: the brow's ledge over it (its own box) and, in its shadow, two deep sockets with the eyes
            # glowing in them (the accent); a crack for a mouth
            for ex in (1, fw - 4):
                for x in range(ex - 1, ex + 4):
                    for y in (4, 5):
                        if 0 <= x < fw:
                            tex.putpixel((fx + x, fy + y), CARVE + (255,))
                for x in range(ex, ex + 3):
                    glow.putpixel((fx + x, fy + 4), (LILAC if x == ex + 1 else VIOLET) + (255,))
            for x in range(2, fw - 2):
                if x % 2 == 0 or rng.random() < 0.5:
                    tex.putpixel((fx + x, fy + 7), CARVE + (255,))
        elif kind == "torso":
            # the rune carved low in its chest: a small stepped diamond round a core, at the body's own pixel size;
            # it glows dim, so the eyes stay the one accent
            cx, cy = fx + fw // 2 - 3, fy + 6
            rune = ["..##..", ".#..#.", "#.cc.#", "#.cc.#", ".#..#.", "..##.."]
            for dy, row in enumerate(rune):
                for dx, ch in enumerate(row):
                    if ch == ".":
                        continue
                    tex.putpixel((cx + dx, cy + dy), CARVE + (255,))
                    glow.putpixel((cx + dx, cy + dy), (PLUM if ch == "#" else LILAC if (dx, dy) == (2, 2) else VIOLET) + (255,))
        elif kind == "fist":
            # knuckles: a groove across, a lighter ridge above it, splits between the fingers
            for x in range(fw):
                tex.putpixel((fx + x, fy + 3), CARVE + (255,))
                tex.putpixel((fx + x, fy + 2), STONE[4] + (255,))
            for kx in (2, 4):
                tex.putpixel((fx + kx, fy + 1), MORTAR + (255,))
                tex.putpixel((fx + kx, fy + 2), MORTAR + (255,))
            # the wrist: a dark cuff where it meets the arm
            for name in ("front", "side_a", "side_b", "back"):
                x0, y0, w, h = f[name]
                for x in range(w):
                    tex.putpixel((x0 + x, y0), MORTAR + (255,))
        elif kind == "arm":
            # a band at the forearm's end, tying it to the fist
            for name in ("front", "side_a", "side_b", "back"):
                x0, y0, w, h = f[name]
                for x in range(w):
                    tex.putpixel((x0 + x, y0 + h - 3), MORTAR + (255,))
                    tex.putpixel((x0 + x, y0 + h - 2), STONE[4] + (255,))
        elif kind == "relic":
            # a fluted column: two grooves down each face
            for name in ("front", "side_a", "side_b", "back"):
                x0, y0, w, h = f[name]
                for y in range(1, h):
                    for gx in (1, w - 2) if w >= 4 else ():
                        tex.putpixel((x0 + gx, y0 + y), MORTAR + (255,))
        elif kind == "brow":
            for x in range(fw):
                tex.putpixel((fx + x, fy + fh - 1), STONE[0] + (255,))
    tex.save(out + "/textures/entity/ruin_guardian/ruin_guardian.png")
    glow.save(out + "/textures/entity/ruin_guardian/ruin_guardian_glow.png")
    # the spawn egg: deepslate grey, violet flecks
    egg = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            dx = (x - 7.5) / 5.2
            dy = (y - 8.5) / (6.6 if y > 8 else 7.4)
            if dx * dx + dy * dy <= 1.0:
                edge = dx * dx + dy * dy > 0.72
                c = MORTAR if edge else STONE[2 + (1 if x < 7 and y < 8 else 0)]
                if not edge and rng.random() < 0.16:
                    c = VIOLET
                egg.putpixel((x, y), c + (255,))
    egg.save(out + "/textures/item/ruin_guardian_spawn_egg.png")


if __name__ == "__main__":
    import os, sys
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/wildminds")
    os.makedirs(out + "/textures/entity/ruin_guardian", exist_ok=True)
    main(out)
