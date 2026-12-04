#!/usr/bin/env python3
"""The ruin guardian's textures, painted from the same boxes its model is made of (RuinGuardianModel.java):
cool grey stone a step darker than the ruin it kneels in, cut in large blocks, its edges worn light and its undersides
dark, cracked along its seams and chipped; moss grown in a few thick patches on what faces up; a carved rune on the
chest and one visor slit under the brow; a broken lintel fused across its shoulder. Its glow is two layers, the slit (the eyes) and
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
    # a broken lintel fused across its right shoulder, and the stub where it snapped: the outline no golem has
    ("relic", (80, 46), (18, 5, 6), "slab"),
    ("relic_top", (84, 26), (3, 3, 4), "slab"),
]
# (its own stone, not the ruin's: a cool grey about the value of the arch's bricks, so that lit as a creature (its sides
# shaded) it reads one step darker than them, as a carved thing, by value as well as by outline; never near-black)
STONE = [(98, 98, 106), (110, 110, 118), (122, 122, 130), (136, 136, 144), (154, 154, 162)]
MORTAR = (78, 78, 86)
TRIM = (186, 186, 196)
CRACK = (52, 50, 58)
# (moss that grew on its tops while it knelt: a few thick patches, darker at their edges, never a sprinkle)
MOSS = [(66, 82, 40), (84, 100, 48), (102, 118, 56), (122, 136, 68)]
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


def stone(img, rect, rng, light=0, course=None, joint=None):
    """A face of its stone: large blocks in courses, the joints horizontal (on its broad faces also upright ones, each
    course offset half a block, so they meet as Ts, never as crosses); the upper rows of a face lighter and its lowest
    darker, as lit from above."""
    x0, y0, w, h = rect
    off = rng.randrange(joint) if joint else 0
    for y in range(h):
        row = y // course if course else 0
        grade = (1 if y < h * 0.3 else -1 if y >= h * 0.72 else 0) if course else 0
        for x in range(w):
            k = 2 + light + grade + rng.choice((-1, 0, 0, 0, 1))
            c = STONE[max(0, min(4, k))]
            if course and y % course == course - 1:
                c = MORTAR
            elif joint and (x + off + (joint // 2 if row % 2 else 0)) % joint == joint - 1:
                c = MORTAR
            img.putpixel((x0 + x, y0 + y), c + (255,))


def moss(img, rect, rng, n, size, hang=0):
    """{@code n} patches of moss on a face, each grown from a seed to about {@code size} pixels, light inside and dark at
    its rim. On a top face anywhere; on a side face ({@code hang} rows deep at most) hanging from its top edge, as if
    grown over it."""
    x0, y0, w, h = rect
    for _ in range(n):
        seed = (rng.randrange(w), 0 if hang else rng.randrange(h))
        cells, frontier = {seed}, [seed]
        for _ in range(size * 12):
            if len(cells) >= size:
                break
            cx, cy = rng.choice(frontier)
            nx, ny = cx + rng.choice((-1, 0, 1)), cy + rng.choice((0, 0, 1) if hang else (-1, 0, 1))
            if 0 <= nx < w and 0 <= ny < (min(h, hang) if hang else h) and (nx, ny) not in cells:
                cells.add((nx, ny))
                frontier.append((nx, ny))
        for cx, cy in cells:
            inner = all((cx + dx, cy + dy) in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            c = MOSS[rng.choice((2, 2, 3))] if inner else MOSS[rng.choice((0, 1))]
            img.putpixel((x0 + cx, y0 + cy), c + (255,))


def crack(img, rect, rng, n, course):
    """{@code n} cracks down a face, each starting at a seam and forking once."""
    x0, y0, w, h = rect
    for _ in range(n):
        x = rng.randrange(1, w - 1)
        y = rng.randrange(max(1, h // course)) * course + course - 1
        walks = [(x, y, rng.choice((-1, 1)), rng.randrange(4, 8))]
        fork = rng.randrange(1, 3)
        while walks:
            x, y, lean, length = walks.pop()
            for i in range(length):
                if 0 <= x < w and 0 <= y < h:
                    img.putpixel((x0 + x, y0 + y), CRACK + (255,))
                if i == fork and length > 3:
                    walks.append((x - lean, y + 1, -lean, rng.randrange(2, 4)))
                y += 1
                x += lean if rng.random() < 0.4 else 0


def main(out):
    rng = random.Random(7)
    tex = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    eyes = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    core = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for _, (u, v), (w, h, d), kind in BOXES:
        f = faces(u, v, w, h, d)
        # (the torso and the lintel cut in big blocks; the limbs in courses only)
        course, joint = {"torso": (7, 11), "slab": (5, 7), "head": (None, None), "brow": (None, None)}.get(kind, (5, None))
        stone(tex, f["up"], rng, light=1)
        stone(tex, f["down"], rng, light=-2)
        for side in ("side_a", "side_b", "back", "front"):
            x0, y0, w0, h0 = f[side]
            broad = w0 >= 9 and side in ("front", "back")
            stone(tex, f[side], rng, course=course, joint=joint if broad else None)
            if course and h0 >= 9 and kind != "head":
                crack(tex, f[side], rng, 1 if w0 < 9 else 2, course)
        # (worn edges: a light trim along the top of each face and down its lit corner, the far corner and the underside
        # dark; chipped here and there)
        for name in ("front", "side_a", "side_b", "back"):
            x0, y0, w, h = f[name]
            for x in range(w):
                tex.putpixel((x0 + x, y0), TRIM + (255,))
                if h > 3:
                    tex.putpixel((x0 + x, y0 + h - 1), STONE[0] + (255,))
            for y in range(1, h - 1):
                tex.putpixel((x0, y0 + y), STONE[4] + (255,))
                tex.putpixel((x0 + w - 1, y0 + y), STONE[0] + (255,))
            for cx in (0, w - 1):
                if rng.random() < 0.5:
                    tex.putpixel((x0 + cx, y0), MORTAR + (255,))
        # (moss: a few thick patches on what faces up, the head, the shoulders, the back and the lintel, and grown over
        # their top edges; none on the fists or the legs)
        patches = {"head": (1, 30, 2), "pauldron": (1, 26, 3), "torso": (2, 28, 4), "slab": (2, 30, 3), "brow": (1, 14, 2)}
        if kind in patches:
            n, size, hang = patches[kind]
            moss(tex, f["up"], rng, n, size)
            for name in ("back", "side_a", "side_b") + (("front",) if kind in ("pauldron", "slab") else ()):
                moss(tex, f[name], rng, 1, max(4, size // 4), hang)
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
            # the rune carved low in its chest: a small stepped diamond round a core, at the body's own pixel size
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
        elif kind == "slab":
            # a lintel's moulding: a groove along its faces under the worn top edge; its ends broken, rough
            for name in ("front", "back"):
                x0, y0, w, h = f[name]
                if h >= 4:
                    for x in range(1, w - 1):
                        tex.putpixel((x0 + x, y0 + 1), MORTAR + (255,))
            for name in ("side_a", "side_b"):
                x0, y0, w, h = f[name]
                for y in range(h):
                    for x in range(w):
                        if rng.random() < 0.35:
                            tex.putpixel((x0 + x, y0 + y), rng.choice((MORTAR, CRACK, STONE[1])) + (255,))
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
