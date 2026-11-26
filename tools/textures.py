#!/usr/bin/env python3
"""Draws Wild Minds' own textures (all original pixel art, made here):

- the workstations, 16x16: bread oven, joinery bench, honey extractor, ore sluice, chopping block (front, side, top);
- the trades' outfits, 64x64, laid out on the villager model's texture (its head, hat, hat rim, body, robe, arms
  and legs at the places the game's villager model reads them): baker, carpenter, beekeeper, miner. The same outfits
  serve zombie villagers of those trades. (baker, carpenter, beekeeper, miner, lumberjack)

Run from the wildminds folder: python3 tools/textures.py
"""
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures")


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3)) + (255,)


class Canvas:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.r = random.Random(seed)

    def set(self, x, y, c):
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.px[x, y] = c

    def get(self, x, y):
        return self.px[x, y]

    def rect(self, x, y, w, h, c, jitter=0.0):
        for j in range(h):
            for i in range(w):
                f = 1.0 + (self.r.random() * 2 - 1) * jitter
                self.set(x + i, y + j, shade(c, f))

    def save(self, *path):
        p = os.path.join(ROOT, *path)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        self.img.save(p)
        print("wrote", os.path.relpath(p, os.path.join(ROOT, "..", "..", "..", "..", "..", "..")))


# ---------------------------------------------------------------------------------------------------------- blocks

BRICK = rgb("#9b4a35")
MORTAR = rgb("#b9ab98")
OAK = rgb("#b08850")
OAK_DARK = rgb("#7a5a32")
IRON = rgb("#8e9196")


def bricks(c, x0=0, y0=0, w=16, h=16, seed_row=0):
    """Staggered bricks: rows three high with mortar between, each brick its own shade."""
    for row in range(0, h, 4):
        off = 0 if ((row // 4) + seed_row) % 2 == 0 else 4
        for i in range(w):
            c.set(x0 + i, y0 + row + 3, shade(MORTAR, 0.92 + c.r.random() * 0.12))
        x = -off
        while x < w:
            f = 0.85 + c.r.random() * 0.25
            for j in range(3):
                for i in range(7):
                    if 0 <= x + i < w and row + j < h:
                        g = f * (1.0 + (c.r.random() * 2 - 1) * 0.05) * (1.08 if j == 0 else 0.95 if j == 2 else 1.0)
                        c.set(x0 + x + i, y0 + row + j, shade(BRICK, g))
            if 0 <= x + 7 < w:
                for j in range(3):
                    c.set(x0 + x + 7, y0 + row + j, shade(MORTAR, 0.9 + c.r.random() * 0.1))
            x += 8


def planks(c, x0, y0, w, h, base, horizontal=True, board=4):
    """Boards with grain and a darker seam between them."""
    for j in range(h):
        for i in range(w):
            k = j if horizontal else i
            along = i if horizontal else j
            if k % board == board - 1:
                col = shade(base, 0.72)
            else:
                grain = 1.0 + 0.06 * ((along * 7 + (k // board) * 13) % 5 - 2) / 2.0
                col = shade(base, grain * (0.94 + c.r.random() * 0.1))
            c.set(x0 + i, y0 + j, col)
    # a few knots
    for _ in range(max(1, w * h // 90)):
        kx, ky = x0 + c.r.randrange(w), y0 + c.r.randrange(h)
        if (ky - y0 if horizontal else kx - x0) % board != board - 1:
            c.set(kx, ky, shade(base, 0.68))


def outline(c, x0, y0, w, h, col):
    for i in range(w):
        c.set(x0 + i, y0, col)
        c.set(x0 + i, y0 + h - 1, col)
    for j in range(h):
        c.set(x0, y0 + j, col)
        c.set(x0 + w - 1, y0 + j, col)


def bread_oven():
    side = Canvas(16, 16, 11)
    bricks(side)
    # a stone sill at the bottom
    side.rect(0, 13, 16, 3, rgb("#7d7b78"), 0.06)
    for i in range(16):
        side.set(i, 13, shade(rgb("#9a9894"), 1.0))
    side.save("block", "bread_oven_side.png")

    front = Canvas(16, 16, 12)
    bricks(front)
    front.rect(0, 13, 16, 3, rgb("#7d7b78"), 0.06)
    for i in range(16):
        front.set(i, 13, shade(rgb("#9a9894"), 1.0))
    # the arched mouth of the oven, glowing inside, with a loaf on its floor
    mouth = [(5, 10), (4, 11), (3, 11), (3, 11), (3, 11), (3, 11), (3, 11)]
    top = 5
    arch = {5: (6, 10), 6: (5, 11), 7: (4, 12), 8: (4, 12), 9: (4, 12), 10: (4, 12), 11: (4, 12), 12: (4, 12)}
    for y, (a, b) in arch.items():
        for x in range(a - 1, b + 1):
            front.set(x, y - 1 if y == 5 else y, shade(rgb("#5f5d5a"), 0.9 + front.r.random() * 0.15))
    for y, (a, b) in arch.items():
        for x in range(a, b):
            depth = (y - 5) / 7.0
            glow = mix(rgb("#2a1408"), rgb("#ff9a2e"), 0.25 + 0.6 * depth * (1 - abs(x - 8) / 6.0))
            front.set(x, y, glow)
    # embers along the floor of it
    for x in range(4, 12):
        front.set(x, 12, mix(rgb("#ffcc55"), rgb("#ff6a1a"), front.r.random()))
    # a loaf
    for x, y, col in [(7, 10, "#c8822e"), (8, 10, "#d99a41"), (9, 10, "#c8822e"), (6, 11, "#a96a24"), (7, 11, "#d99a41"),
                      (8, 11, "#e8b45c"), (9, 11, "#d99a41"), (10, 11, "#a96a24")]:
        front.set(x, y, rgb(col))
    # keystone
    front.set(8, 3, rgb("#8a8884"))
    front.set(7, 3, rgb("#6e6c69"))
    front.save("block", "bread_oven_front.png")

    t = Canvas(16, 16, 13)
    bricks(t, seed_row=1)
    # the chimney, at one corner (its smoke rises there)
    for y in range(9, 15):
        for x in range(9, 15):
            edge = x in (9, 14) or y in (9, 14)
            t.set(x, y, shade(rgb("#6d6b67"), 0.95 + t.r.random() * 0.1) if edge else mix(rgb("#141210"), rgb("#3a2414"), t.r.random() * 0.5))
    t.save("block", "bread_oven_top.png")


def joinery_bench():
    t = Canvas(16, 16, 21)
    planks(t, 0, 0, 16, 16, OAK, horizontal=True, board=4)
    outline(t, 0, 0, 16, 16, shade(OAK_DARK, 0.9))
    # a saw lying across it: its blade, teeth, and handle
    for i in range(9):
        x, y = 2 + i, 9 - i // 3
        t.set(x, y, rgb("#c9ccd1"))
        t.set(x, y + 1, rgb("#a3a7ad"))
        if i % 2 == 0:
            t.set(x, y + 2, rgb("#7d8187"))
    for x, y in [(11, 5), (12, 5), (11, 6), (12, 6), (13, 6), (12, 7)]:
        t.set(x, y, rgb("#7b3f1e"))
    # a pencil and a set square, shavings
    for i in range(5):
        t.set(3 + i, 13, rgb("#e2b93b"))
    t.set(8, 13, rgb("#3a3a3a"))
    t.set(2, 13, rgb("#e8a0a0"))
    for x in range(10, 14):
        t.set(x, 12, rgb("#d9d2b4"))
    for y in range(9, 13):
        t.set(13, y, rgb("#d9d2b4"))
    for _ in range(6):
        t.set(t.r.randrange(1, 15), t.r.randrange(1, 15), rgb("#e6cf9a"))
    t.save("block", "joinery_bench_top.png")

    side = Canvas(16, 16, 22)
    planks(side, 0, 0, 16, 4, OAK, horizontal=True, board=4)
    outline(side, 0, 0, 16, 4, shade(OAK_DARK, 0.85))
    # under the top: dark, with legs at the ends and a shelf of boards low down
    side.rect(0, 4, 16, 12, rgb("#2e2418"), 0.05)
    for x0 in (1, 12):
        planks(side, x0, 4, 3, 12, OAK_DARK, horizontal=False, board=8)
    planks(side, 4, 11, 8, 2, shade(OAK, 0.95), horizontal=True, board=8)
    planks(side, 4, 9, 8, 2, shade(OAK, 0.85), horizontal=True, board=8)
    # a hammer hanging under the top
    for y in range(5, 9):
        side.set(7, y, rgb("#7b3f1e"))
    for x in range(6, 9):
        side.set(x, 5, IRON)
    side.save("block", "joinery_bench_side.png")

    front = Canvas(16, 16, 23)
    planks(front, 0, 0, 16, 4, OAK, horizontal=True, board=4)
    outline(front, 0, 0, 16, 4, shade(OAK_DARK, 0.85))
    front.rect(0, 4, 16, 12, rgb("#2e2418"), 0.05)
    for x0 in (1, 12):
        planks(front, x0, 4, 3, 12, OAK_DARK, horizontal=False, board=8)
    # a drawer with a knob, and a vice at the corner of the top
    planks(front, 4, 5, 8, 4, shade(OAK, 0.92), horizontal=True, board=8)
    outline(front, 4, 5, 8, 4, shade(OAK_DARK, 0.8))
    front.set(7, 7, rgb("#3b2a17"))
    front.set(8, 7, rgb("#3b2a17"))
    for x in range(12, 16):
        front.set(x, 1, IRON)
        front.set(x, 2, shade(IRON, 0.8))
    front.set(14, 3, shade(IRON, 0.7))
    planks(front, 4, 12, 8, 2, shade(OAK, 0.9), horizontal=True, board=8)
    front.save("block", "joinery_bench_front.png")


def honey_extractor():
    t = Canvas(16, 16, 31)
    planks(t, 0, 0, 16, 16, OAK_DARK, horizontal=False, board=4)
    # the drum's rim, and in it the frames of comb, golden
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.6:
                hexrow = (y // 2) % 2
                cell = ((x + hexrow) // 2 + y // 2) % 3
                gold = [rgb("#e9a52a"), rgb("#f5c04a"), rgb("#c9861c")][cell]
                if (x + hexrow) % 2 == 0 and y % 2 == 0:
                    gold = shade(gold, 0.75)
                t.set(x, y, gold)
            elif d < 7.6:
                t.set(x, y, shade(IRON, 0.9 + t.r.random() * 0.15))
    # the crank across it
    for x in range(3, 13):
        t.set(x, 7, rgb("#5c5f63"))
    t.set(12, 6, rgb("#7b3f1e"))
    t.set(12, 5, rgb("#7b3f1e"))
    t.save("block", "honey_extractor_top.png")

    def drum(c):
        planks(c, 0, 0, 16, 16, OAK, horizontal=False, board=4)
        for y in (2, 12):
            for x in range(16):
                c.set(x, y, shade(IRON, 0.95 + c.r.random() * 0.1))
                c.set(x, y + 1, shade(IRON, 0.7))
        # honey run down a stave
        for y in range(4, 9):
            c.set(5, y, rgb("#e9a52a") if y < 8 else rgb("#f5c04a"))

    side = Canvas(16, 16, 32)
    drum(side)
    side.save("block", "honey_extractor_side.png")

    front = Canvas(16, 16, 33)
    drum(front)
    # a tap low down, honey dripping from it
    for x in range(6, 10):
        front.set(x, 9, IRON)
        front.set(x, 10, shade(IRON, 0.75))
    front.set(7, 11, rgb("#5c5f63"))
    front.set(8, 11, rgb("#5c5f63"))
    front.set(7, 12, rgb("#f5c04a"))
    front.set(7, 13, rgb("#e9a52a"))
    front.set(8, 8, rgb("#c0392b"))
    front.save("block", "honey_extractor_front.png")


def ore_sluice():
    t = Canvas(16, 16, 41)
    planks(t, 0, 0, 16, 16, OAK, horizontal=False, board=8)
    # the channel: running water over riffles, with gravel and a glint of ore
    water = [rgb("#3f76e4"), rgb("#4f86f0"), rgb("#2f62c8")]
    for y in range(16):
        for x in range(3, 13):
            t.set(x, y, water[(x + y * 2 + (y // 3)) % 3])
        t.set(2, y, shade(OAK_DARK, 0.9))
        t.set(13, y, shade(OAK_DARK, 0.9))
    for y in (3, 8, 13):
        for x in range(3, 13):
            t.set(x, y, shade(OAK_DARK, 0.8))
    for _ in range(14):
        x, y = t.r.randrange(3, 13), t.r.randrange(0, 16)
        t.set(x, y, rgb(t.r.choice(["#8a8580", "#6f6b67", "#a39e98"])))
    for x, y, c in [(5, 9, "#d8a46a"), (10, 4, "#f2d16b"), (7, 14, "#c9c9c9")]:
        t.set(x, y, rgb(c))
    for y in range(16):
        if y % 4 == 1:
            t.set(3 + (y * 3) % 9, y, rgb("#cfe3ff"))
    t.save("block", "ore_sluice_top.png")

    side = Canvas(16, 16, 42)
    side.rect(0, 0, 16, 16, rgb("#2b2218"), 0.04)
    planks(side, 0, 0, 16, 5, OAK, horizontal=True, board=5)
    outline(side, 0, 0, 16, 5, shade(OAK_DARK, 0.85))
    # trestles under the trough, and a pile of gravel waiting
    for x0 in (1, 12):
        planks(side, x0, 5, 3, 11, OAK_DARK, horizontal=False, board=11)
    for i in range(8):
        side.set(4 + i, 5 + i, shade(OAK_DARK, 0.95))
        side.set(11 - i, 5 + i, shade(OAK_DARK, 0.85))
    for y in range(12, 16):
        for x in range(4 + (15 - y), 12 - (15 - y) + 1):
            side.set(x, y, rgb(side.r.choice(["#8a8580", "#6f6b67", "#a39e98", "#7d7873"])))
    side.save("block", "ore_sluice_side.png")

    front = Canvas(16, 16, 43)
    front.rect(0, 0, 16, 16, rgb("#2b2218"), 0.04)
    planks(front, 0, 0, 16, 5, OAK, horizontal=True, board=5)
    outline(front, 0, 0, 16, 5, shade(OAK_DARK, 0.85))
    for x0 in (1, 12):
        planks(front, x0, 5, 3, 11, OAK_DARK, horizontal=False, board=11)
    # the outlet: water pouring out into a pan
    for x in range(6, 10):
        front.set(x, 4, rgb("#1d140c"))
    for y in range(5, 12):
        for x in range(6, 10):
            front.set(x, y, water[(x + y) % 3] if (x + y) % 4 else rgb("#cfe3ff"))
    for x in range(4, 12):
        front.set(x, 12, shade(IRON, 0.9))
        front.set(x, 13, shade(IRON, 0.7))
    for x in range(5, 11):
        front.set(x, 11, water[x % 3])
    front.save("block", "ore_sluice_front.png")


def chopping_block():
    bark = rgb("#5e4630")
    wood = rgb("#b5915c")
    t = Canvas(16, 16, 51)
    # the cut top: rings round the heart, a crack, and an axe sunk in it
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 7.2:
                t.set(x, y, shade(bark, 0.9 + t.r.random() * 0.15))
            else:
                ring = int(d * 1.4) % 3
                t.set(x, y, shade(wood, [1.05, 0.92, 0.98][ring] * (0.96 + t.r.random() * 0.06)))
    for i in range(5):
        t.set(8 + i // 2, 8 + i, shade(wood, 0.6))
    # the axe: its head buried along the grain, its handle lying across
    for x in range(4, 10):
        t.set(x, 5, rgb("#9fa3a8"))
        t.set(x, 6, rgb("#7d8187"))
    t.set(3, 5, rgb("#c9ccd1"))
    t.set(3, 6, rgb("#c9ccd1"))
    for i in range(7):
        t.set(9 + i // 2, 7 + i, rgb("#8d5a2b") if i % 3 else rgb("#6e4320"))
    t.save("block", "chopping_block_top.png")

    def stump(c):
        for y in range(16):
            for x in range(16):
                ridge = (x * 5 + (y // 4) * 3) % 7
                c.set(x, y, shade(bark, (1.12 if ridge == 0 else 0.86 if ridge == 3 else 1.0) * (0.92 + c.r.random() * 0.12)))
        # moss at the foot
        for x in range(16):
            if c.r.random() < 0.45:
                c.set(x, 15, rgb("#5f7f34"))
            if c.r.random() < 0.2:
                c.set(x, 14, rgb("#6d8f3a"))

    side = Canvas(16, 16, 52)
    stump(side)
    side.save("block", "chopping_block_side.png")
    front = Canvas(16, 16, 53)
    stump(front)
    # the axe's handle hangs over this side, and chips lie at its foot
    for y in range(0, 9):
        front.set(10, y, rgb("#8d5a2b") if y % 3 else rgb("#6e4320"))
    for x, y in [(3, 13), (5, 14), (12, 13), (13, 14)]:
        front.set(x, y, shade(wood, 1.05))
    front.save("block", "chopping_block_front.png")


# ---------------------------------------------------------------------------------------------------------- outfits

def faces(u, v, w, h, d):
    """Where each face of a box at texture offset (u, v), w x h x d, lies on the texture: (x, y, width, height)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


HAT = faces(32, 0, 8, 10, 8)
RIM = faces(30, 47, 16, 16, 1)
BODY = faces(16, 20, 8, 12, 6)
ROBE = faces(0, 38, 8, 20, 6)
ARMS = faces(44, 22, 4, 8, 4)
HANDS = faces(40, 38, 8, 4, 4)
LEGS = faces(0, 22, 4, 12, 4)


def paint(c, face, fn):
    """Paints every pixel of {face} by fn(i, j, w, h) -> colour or None (left clear)."""
    x0, y0, w, h = face
    for j in range(h):
        for i in range(w):
            col = fn(i, j, w, h)
            if col is not None:
                c.set(x0 + i, y0 + j, col)


def cloth(c, base, j=0.06):
    return lambda i, jj, w, h: shade(base, 1.0 + (c.r.random() * 2 - 1) * j)


def around(c, box, fn, sides=("front", "right", "left", "back")):
    for s in sides:
        paint(c, box[s], fn)


def speckle(c, box, side, col, n, rows=None):
    x0, y0, w, h = box[side]
    for _ in range(n):
        i, j = c.r.randrange(w), c.r.randrange(h if rows is None else rows[1]) if rows is None else c.r.randrange(rows[0], rows[1])
        c.set(x0 + i, y0 + j, col)


def baker():
    c = Canvas(64, 64, 101)
    white = rgb("#f2efe6")
    cream = rgb("#e4dccb")
    # a puffed baker's cap: its crown, and a band round the head
    paint(c, HAT["top"], lambda i, j, w, h: shade(white, 1.04 if (i + j) % 3 else 0.93))
    for s in ("front", "right", "left", "back"):
        paint(c, HAT[s], lambda i, j, w, h: (shade(white, 1.02 - 0.03 * j + (0.04 if (i + j) % 3 == 0 else 0)) if j < 3
                                            else shade(cream, 0.9) if j == 3 else None))
    # a white jacket under an apron, flour on it
    around(c, BODY, cloth(c, white, 0.04))
    paint(c, BODY["top"], cloth(c, white, 0.04))
    around(c, ROBE, lambda i, j, w, h: shade(white, 0.97 + c.r.random() * 0.05) if j < 19 else shade(cream, 0.85))
    paint(c, ROBE["top"], cloth(c, white, 0.04))
    # the apron: cream, from the chest to the knees, its strings round the waist; buttons above it
    paint(c, ROBE["front"], lambda i, j, w, h: (shade(cream, 0.98 + c.r.random() * 0.05) if 1 <= i <= 6 and 4 <= j <= 17
                                               else shade(rgb("#b7aa8f"), 1.0) if j == 7 else None))
    for s in ("right", "left", "back"):
        paint(c, ROBE[s], lambda i, j, w, h: shade(rgb("#b7aa8f"), 1.0) if j == 7 else None)
    paint(c, ROBE["back"], lambda i, j, w, h: rgb("#b7aa8f") if (i, j) in ((3, 8), (4, 8), (2, 9), (5, 9)) else None)
    for j in (1, 2):
        c.set(ROBE["front"][0] + 2, ROBE["front"][1] + j, rgb("#c9b48a"))
        c.set(ROBE["front"][0] + 5, ROBE["front"][1] + j, rgb("#c9b48a"))
    # flour, and a pocket with a wooden spoon in it
    for _ in range(7):
        c.set(ROBE["front"][0] + c.r.randrange(1, 7), ROBE["front"][1] + c.r.randrange(4, 17), rgb("#fffdf7"))
    for i in range(2, 5):
        c.set(ROBE["front"][0] + i, ROBE["front"][1] + 11, rgb("#b7aa8f"))
    c.set(ROBE["front"][0] + 3, ROBE["front"][1] + 9, rgb("#9c6a3a"))
    c.set(ROBE["front"][0] + 3, ROBE["front"][1] + 10, rgb("#9c6a3a"))
    # sleeves rolled up: white above, cuffs folded
    around(c, ARMS, lambda i, j, w, h: shade(white, 0.98 + c.r.random() * 0.04) if j < 5 else shade(cream, 0.88) if j == 5 else None)
    paint(c, ARMS["top"], cloth(c, white, 0.03))
    c.save("entity", "villager", "profession", "baker.png")
    c.save("entity", "zombie_villager", "profession", "baker.png")


def carpenter():
    c = Canvas(64, 64, 102)
    leather = rgb("#7a4f2c")
    shirt = rgb("#4f6e8a")
    cap = rgb("#6b5a45")
    # a flat cap, its crown and a little of its sides, and a pencil tucked behind an ear
    paint(c, HAT["top"], lambda i, j, w, h: shade(cap, 1.06 if j < 3 else 0.98) if not (i == 3 and j % 2 == 0) else shade(cap, 0.85))
    for s in ("front", "right", "left", "back"):
        paint(c, HAT[s], lambda i, j, w, h: shade(cap, 0.95 - 0.06 * j) if j < 2 else None)
    for j in range(2, 4):
        c.set(HAT["right"][0] + 5, HAT["right"][1] + j, rgb("#e2b93b"))
    c.set(HAT["right"][0] + 5, HAT["right"][1] + 4, rgb("#3a3a3a"))
    # a blue work shirt
    around(c, BODY, cloth(c, shirt, 0.05))
    paint(c, BODY["top"], cloth(c, shirt, 0.05))
    around(c, ROBE, lambda i, j, w, h: shade(shirt, 0.95 + c.r.random() * 0.07) if j < 12 else shade(rgb("#5a4632"), 0.95 + c.r.random() * 0.06))
    paint(c, ROBE["top"], cloth(c, shirt, 0.05))
    # a leather apron, stitched, with a tool belt round the waist: a hammer, a folding rule, nails
    paint(c, ROBE["front"], lambda i, j, w, h: (shade(leather, 0.95 + c.r.random() * 0.1) if 1 <= i <= 6 and 2 <= j <= 18 else None))
    paint(c, ROBE["front"], lambda i, j, w, h: shade(leather, 0.7) if (i in (1, 6) and 2 <= j <= 18 and j % 2 == 0) else None)
    for s in ("front", "right", "left", "back"):
        paint(c, ROBE[s], lambda i, j, w, h: (shade(rgb("#3e2a18"), 1.0) if j in (9, 10) else None))
    fx, fy = ROBE["front"][0], ROBE["front"][1]
    for j in range(11, 15):
        c.set(fx + 1, fy + j, rgb("#8d5a2b"))
    c.set(fx + 0, fy + 11, IRON)
    c.set(fx + 1, fy + 11, IRON)
    c.set(fx + 2, fy + 11, IRON)
    for j in range(10, 14):
        c.set(fx + 6, fy + j, rgb("#e7c64a") if j % 2 else rgb("#2f2f2f"))
    for i in range(3, 6):
        c.set(fx + i, fy + 12, rgb("#9fa3a8"))
    for _ in range(6):
        c.set(fx + c.r.randrange(1, 7), fy + c.r.randrange(13, 19), rgb("#e6cf9a"))
    # shirt sleeves rolled to the elbow
    around(c, ARMS, lambda i, j, w, h: shade(shirt, 0.96 + c.r.random() * 0.06) if j < 4 else shade(shirt, 0.78) if j == 4 else None)
    paint(c, ARMS["top"], cloth(c, shirt, 0.05))
    c.save("entity", "villager", "profession", "carpenter.png")
    c.save("entity", "zombie_villager", "profession", "carpenter.png")


def beekeeper():
    c = Canvas(64, 64, 103)
    suit = rgb("#efe7cf")
    gold = rgb("#e0a526")
    straw = rgb("#e8dcb0")
    net = rgb("#3c3c38")
    # a wide-brimmed hat with a veil hanging from it to the shoulders
    paint(c, HAT["top"], lambda i, j, w, h: shade(straw, 1.0 + (0.05 if (i * 3 + j) % 4 == 0 else 0)))
    for s in ("front", "right", "left", "back"):
        paint(c, HAT[s], lambda i, j, w, h: (shade(straw, 0.96 - 0.03 * j) if j < 2 else shade(gold, 0.9) if j == 2
                                            else (net if (i + j) % 2 == 0 or j == 9 else None)))
    cx, cy = RIM["front"][0], RIM["front"][1]
    for j in range(16):
        for i in range(16):
            d = ((i - 7.5) ** 2 + (j - 7.5) ** 2) ** 0.5
            if 4.6 <= d < 7.8:
                c.set(cx + i, cy + j, shade(straw, 0.88 + 0.12 * ((i + j) % 3 == 0) - 0.06 * (d > 7.0)))
    # the suit, pale, gold trims at the collar and the hem, a bee on the chest
    around(c, BODY, cloth(c, suit, 0.04))
    paint(c, BODY["top"], cloth(c, suit, 0.04))
    around(c, ROBE, lambda i, j, w, h: shade(gold, 0.95) if j in (0, 19) else shade(suit, 0.96 + c.r.random() * 0.06))
    paint(c, ROBE["top"], cloth(c, suit, 0.04))
    fx, fy = ROBE["front"][0], ROBE["front"][1]
    for i, j, col in [(3, 4, "#f2c230"), (4, 4, "#2a2a2a"), (5, 4, "#f2c230"), (3, 5, "#2a2a2a"), (4, 5, "#f2c230"), (5, 5, "#2a2a2a"),
                      (2, 3, "#dfe8f2"), (6, 3, "#dfe8f2")]:
        c.set(fx + i, fy + j, rgb(col))
    for j in range(8, 18):
        c.set(fx + 4, fy + j, shade(suit, 0.82))
    # a zip down the front, and gloves
    around(c, ARMS, lambda i, j, w, h: shade(suit, 0.95 + c.r.random() * 0.06))
    paint(c, ARMS["top"], cloth(c, suit, 0.04))
    around(c, HANDS, lambda i, j, w, h: shade(gold, 0.85 + c.r.random() * 0.1))
    paint(c, HANDS["top"], lambda i, j, w, h: shade(gold, 0.9))
    paint(c, HANDS["bottom"], lambda i, j, w, h: shade(gold, 0.8))
    c.save("entity", "villager", "profession", "beekeeper.png")
    c.save("entity", "zombie_villager", "profession", "beekeeper.png")


def miner():
    c = Canvas(64, 64, 104)
    yellow = rgb("#e8b923")
    overall = rgb("#3f4f63")
    soot = rgb("#2a2a2c")
    # a hard hat with a lamp on its front, and a brim all round
    paint(c, HAT["top"], lambda i, j, w, h: shade(yellow, 1.12 if (i in (3, 4)) else 1.0 - 0.02 * abs(j - 3)))
    for s in ("front", "right", "left", "back"):
        paint(c, HAT[s], lambda i, j, w, h: shade(yellow, 1.0 - 0.05 * j) if j < 3 else None)
    hx, hy = HAT["front"][0], HAT["front"][1]
    for i in (3, 4):
        c.set(hx + i, hy + 0, rgb("#b9bcc0"))
        c.set(hx + i, hy + 1, rgb("#fff3a0"))
        c.set(hx + i, hy + 2, rgb("#b9bcc0"))
    c.set(hx + 2, hy + 1, rgb("#8e9196"))
    c.set(hx + 5, hy + 1, rgb("#8e9196"))
    cx, cy = RIM["front"][0], RIM["front"][1]
    for j in range(16):
        for i in range(16):
            if 3 <= i <= 12 and 3 <= j <= 12 and not (4 <= i <= 11 and 4 <= j <= 11):
                c.set(cx + i, cy + j, shade(yellow, 0.88))
    # overalls with straps over a grey shirt, dusty with coal
    shirt = rgb("#77746e")
    around(c, BODY, cloth(c, shirt, 0.06))
    paint(c, BODY["top"], cloth(c, shirt, 0.06))
    around(c, ROBE, lambda i, j, w, h: shade(overall, 0.94 + c.r.random() * 0.1) if j >= 6 else shade(shirt, 0.95 + c.r.random() * 0.08))
    paint(c, ROBE["top"], cloth(c, shirt, 0.06))
    paint(c, ROBE["front"], lambda i, j, w, h: shade(overall, 0.96) if (i in (1, 6) and j < 6) or (1 <= i <= 6 and 3 <= j < 6) else None)
    paint(c, ROBE["back"], lambda i, j, w, h: shade(overall, 0.92) if (i in (2, 5) and j < 6) else None)
    fx, fy = ROBE["front"][0], ROBE["front"][1]
    c.set(fx + 1, fy + 3, rgb("#c9c9c9"))
    c.set(fx + 6, fy + 3, rgb("#c9c9c9"))
    # a belt with a lamp battery, and a pocket
    for s in ("front", "right", "left", "back"):
        paint(c, ROBE[s], lambda i, j, w, h: shade(rgb("#3b2c1e"), 1.0) if j == 9 else None)
    c.set(fx + 5, fy + 9, rgb("#c0a040"))
    for i in range(2, 4):
        for j in range(9, 12):
            c.set(ROBE["right"][0] + i, ROBE["right"][1] + j, rgb("#2b2b2b"))
    for i in range(2, 5):
        c.set(fx + i, fy + 12, shade(overall, 0.75))
    for s in ("front", "right", "left", "back"):
        x0, y0, w, h = ROBE[s]
        for _ in range(8):
            c.set(x0 + c.r.randrange(w), y0 + c.r.randrange(h), soot)
    around(c, ARMS, lambda i, j, w, h: shade(shirt, 0.92 + c.r.random() * 0.08) if j < 6 else shade(soot, 1.1))
    paint(c, ARMS["top"], cloth(c, shirt, 0.06))
    c.save("entity", "villager", "profession", "miner.png")
    c.save("entity", "zombie_villager", "profession", "miner.png")


def lumberjack():
    c = Canvas(64, 64, 105)
    red = rgb("#a8322d")
    black = rgb("#27211f")
    beanie = rgb("#3f5c3a")
    denim = rgb("#3b4f6b")
    leather = rgb("#6b4526")

    def plaid(i, j, w, h):
        # a red and black check
        a = (i // 2) % 2
        b = (j // 2) % 2
        col = red if a == b == 0 else black if a == b == 1 else mix(red, black, 0.45)
        return shade(col, 0.95 + c.r.random() * 0.08)

    # a knitted cap, rolled at the brim, with a bobble on top
    paint(c, HAT["top"], lambda i, j, w, h: rgb("#d8d2c0") if 3 <= i <= 4 and 3 <= j <= 4 else shade(beanie, 1.0 + (0.06 if (i + j) % 2 else -0.04)))
    for s in ("front", "right", "left", "back"):
        paint(c, HAT[s], lambda i, j, w, h: (shade(beanie, 1.0 + (0.06 if i % 2 else -0.05)) if j < 2
                                            else shade(beanie, 0.78 + (0.05 if i % 2 else 0)) if j == 2 else None))
    # a check flannel shirt
    around(c, BODY, plaid)
    paint(c, BODY["top"], plaid)
    around(c, ROBE, lambda i, j, w, h: plaid(i, j, w, h) if j < 11 else shade(denim, 0.92 + c.r.random() * 0.1))
    paint(c, ROBE["top"], plaid)
    # braces over it, and a belt with a hatchet hung from it
    paint(c, ROBE["front"], lambda i, j, w, h: shade(leather, 0.95) if i in (1, 6) and j < 11 else None)
    paint(c, ROBE["back"], lambda i, j, w, h: shade(leather, 0.9) if (i in (2, 5) and j < 11) or (j == 4 and 2 <= i <= 5) else None)
    for s in ("front", "right", "left", "back"):
        paint(c, ROBE[s], lambda i, j, w, h: shade(rgb("#2e2116"), 1.0) if j == 11 else None)
    fx, fy = ROBE["front"][0], ROBE["front"][1]
    c.set(fx + 1, fy + 11, rgb("#c0a040"))
    c.set(fx + 6, fy + 11, rgb("#c0a040"))
    rx, ry = ROBE["left"][0], ROBE["left"][1]
    for j in range(12, 17):
        c.set(rx + 3, ry + j, rgb("#8d5a2b"))
    c.set(rx + 2, ry + 12, rgb("#9fa3a8"))
    c.set(rx + 2, ry + 13, rgb("#9fa3a8"))
    c.set(rx + 1, ry + 12, rgb("#c9ccd1"))
    # wood chips on the trousers
    for _ in range(5):
        c.set(fx + c.r.randrange(0, 8), fy + c.r.randrange(13, 19), rgb("#d9b77c"))
    # plaid sleeves, and leather work gloves
    around(c, ARMS, lambda i, j, w, h: plaid(i, j, w, h))
    paint(c, ARMS["top"], plaid)
    around(c, HANDS, lambda i, j, w, h: shade(leather, 0.9 + c.r.random() * 0.12))
    paint(c, HANDS["top"], lambda i, j, w, h: shade(leather, 0.95))
    paint(c, HANDS["bottom"], lambda i, j, w, h: shade(leather, 0.85))
    c.save("entity", "villager", "profession", "lumberjack.png")
    c.save("entity", "zombie_villager", "profession", "lumberjack.png")


if __name__ == "__main__":
    bread_oven()
    joinery_bench()
    honey_extractor()
    ore_sluice()
    chopping_block()
    baker()
    carpenter()
    beekeeper()
    miner()
    lumberjack()
