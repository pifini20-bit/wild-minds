#!/usr/bin/env python3
"""The ruin guardian's textures, painted from the same boxes its model is made of (RuinGuardianModel.java):
dark, cool stone cut in large blocks, its edges worn light, cracked and chipped; olive moss in its creases and on what
faces up; a carved rune on the chest and one visor slit under the brow. Its glow is two layers, the slit (the eyes) and
the rune (the core), so they can kindle apart. Also its spawn egg. Writes into the mod's assets."""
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
    ("relic", (84, 26), (4, 16, 4), "relic"),
    ("relic_top", (100, 26), (2, 2, 3), "relic"),
]
# (its own stone, not the ruin's: darker and cooler than the stone bricks it kneels among, a deepslate family, with its
# edges worn light, so it reads against them as a carved thing, by value as well as by outline)
STONE = [(64, 64, 72), (76, 76, 85), (88, 88, 98), (101, 101, 111), (116, 116, 127)]
MORTAR = (44, 44, 52)
TRIM = (148, 148, 160)
CRACK = (34, 32, 40)
# (olive, sparse: moss that grew in its creases and on its tops while it knelt, not a green coat)
MOSS = [(74, 80, 42), (88, 95, 49), (101, 108, 56), (116, 121, 66)]
# the one accent: the visor slit, and a dim rune at the core (plum, violet, one pale-lilac pixel; never white)
PLUM = (92, 52, 132)
VIOLET = (176, 116, 250)
LILAC = (214, 182, 255)
CARVE = (30, 28, 36)


def faces(u, v, w, h, d):
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "side_a": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "side_b": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def stone(img, rect, rng, light=0, courses=True, moss=0.0, course=5, joint=8):
    x0, y0, w, h = rect
    off = rng.randrange(joint)
    for y in range(h):
        row = y // course
        # (light from above: the upper rows of a face lighter, the lower darker)
        grade = 1 if courses and y < h * 0.3 else -1 if courses and y >= h * 0.72 else 0
        for x in range(w):
            k = 2 + light + grade + rng.choice((-1, 0, 0, 0, 1))
            c = STONE[max(0, min(4, k))]
            # (courses and joints: large blocks, fewer on the big faces, read at range)
            if courses and (y % course == course - 1 or (x + off + (joint // 2 if row % 2 else 0)) % joint == joint - 1):
                c = MORTAR
                # (moss in the creases: the joints of the upper part of a face)
                if moss and y < h * 0.45 and rng.random() < 0.35:
                    c = rng.choice(MOSS[:3])
            elif moss and not courses and rng.random() < moss:
                c = rng.choice(MOSS)
            img.putpixel((x0 + x, y0 + y), c + (255,))


def crack(img, rect, rng, n):
    """{@code n} hairline cracks down a face: a short walk, dark, from an edge or a joint."""
    x0, y0, w, h = rect
    for _ in range(n):
        x, y = rng.randrange(1, w - 1), rng.randrange(0, max(1, h // 3))
        for _ in range(rng.randrange(3, 7)):
            if 0 <= x < w and 0 <= y < h:
                img.putpixel((x0 + x, y0 + y), CRACK + (255,))
            y += 1
            x += rng.choice((-1, 0, 0, 1))


def main(out):
    rng = random.Random(7)
    tex = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    eyes = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    core = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for _, (u, v), (w, h, d), kind in BOXES:
        f = faces(u, v, w, h, d)
        top_moss = 0.3 if kind in ("pauldron", "brow", "torso", "head", "relic") else 0.0 if kind == "fist" else 0.1
        # (the torso cut in big blocks: two courses on the chest; the limbs in smaller ones)
        course, joint = (7, 11) if kind == "torso" else (5, 8)
        stone(tex, f["up"], rng, light=1, courses=False, moss=top_moss)
        stone(tex, f["down"], rng, light=-1, courses=False)
        for side in ("side_a", "side_b", "back", "front"):
            stone(tex, f[side], rng, light=0, moss=top_moss, course=course, joint=joint)
            x0, y0, w0, h0 = f[side]
            if h0 >= 9 and kind not in ("head", "relic"):
                crack(tex, f[side], rng, 1 if w0 < 9 else 2)
        # (worn, light edges: a trim along the top of each face and down its corners, so each block of it catches the
        # light; chipped here and there to dark. Moss creeps over the top of the mossy parts, ragged, never far)
        for name in ("front", "side_a", "side_b", "back"):
            x0, y0, w, h = f[name]
            for x in range(w):
                tex.putpixel((x0 + x, y0), TRIM + (255,))
            for y in range(1, h):
                tex.putpixel((x0, y0 + y), STONE[4] + (255,))
                tex.putpixel((x0 + w - 1, y0 + y), STONE[0] + (255,))
            for cx in (0, w - 1):
                if rng.random() < 0.5:
                    tex.putpixel((x0 + cx, y0), MORTAR + (255,))
                    if h > 2 and rng.random() < 0.5:
                        tex.putpixel((x0 + cx, y0 + 1), STONE[0] + (255,))
            if top_moss >= 0.3:
                for x in range(w):
                    if rng.random() < 0.3:
                        tex.putpixel((x0 + x, y0), rng.choice(MOSS) + (255,))
                        for dy in range(1, rng.choice((1, 1, 2, 3))):
                            if dy < h:
                                tex.putpixel((x0 + x, y0 + dy), rng.choice(MOSS[:2]) + (255,))
        fx, fy, fw, fh = f["front"]
        if kind == "head":
            # a heavy face: the brow's ledge over it (its own box) and, in its shadow, one visor slit across the face,
            # carved deep, with the light in it (the accent); a crack for a mouth
            for x in range(1, fw - 1):
                for y in (4, 5):
                    tex.putpixel((fx + x, fy + y), CARVE + (255,))
                eyes.putpixel((fx + x, fy + 4), (LILAC if x == fw // 2 else VIOLET) + (255,))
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
                    core.putpixel((cx + dx, cy + dy), (PLUM if ch == "#" else LILAC if (dx, dy) == (2, 2) else VIOLET) + (255,))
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
    eyes.save(out + "/textures/entity/ruin_guardian/ruin_guardian_eyes.png")
    core.save(out + "/textures/entity/ruin_guardian/ruin_guardian_core.png")
    # the spawn egg: its dark stone, violet flecks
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
