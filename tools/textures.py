#!/usr/bin/env python3
"""Draws Wild Minds' own textures, in the style of the game's own (all original pixel art, made here; the colours are
the game's own palettes, so they sit beside its blocks and villagers):

- the workstations' details, 16x16 overlays drawn over the game's own textures (bricks, oak planks, barrel, oak log;
  the block models name those, the game supplies them): the bread oven's mouth and chimney top, the joinery bench's
  tools and drawer, the honey extractor's frames and tap, the ore sluice's glints of ore, the chopping block's crack;
- the trades' outfits, 64x64, laid out on the villager model's texture as the game's own are: garments, aprons, belts,
  hats and tools over the villager's own robe (which shows where they leave it bare): baker, carpenter, beekeeper,
  miner, lumberjack. The same outfits serve zombie villagers of those trades.

Run from the wildminds folder: python3 tools/textures.py
"""
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures")


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def ramp(*hexes):
    """A material's tones, lightest first (as the game's own textures have four or five)."""
    return [rgb(h) for h in hexes]


# the game's palettes (its textures' own tones, lightest first)
OAK = ramp("#c29d62", "#b8945f", "#af8f55", "#9f844d", "#67502c")
OAK_DARK = ramp("#7a5f37", "#67502c", "#58442a", "#4c3d26", "#3a2d1c")
SPRUCE = ramp("#886539", "#82613a", "#7a5a34", "#70522e", "#553a1f")
IRON = ramp("#ececec", "#d8d8d8", "#c1c1c1", "#a0a0a0", "#6d6d6d")
DARK_IRON = ramp("#8e8e8e", "#6d6d6d", "#5a5a5a", "#444444", "#2e2e2e")
STONE = ramp("#b0b0b0", "#a8a8a8", "#a3a3a3", "#8f8f8f", "#7f7f7f")
SOOT = ramp("#2a2622", "#1f1e1e", "#151515", "#0d0d0d", "#050505")
FIRE = ramp("#ffe36b", "#f6a73b", "#df7c23", "#d3540e", "#a83806")
BREAD = ramp("#e3b05f", "#c98d3f", "#a9702c", "#87561f", "#5e3a12")
HONEY = ramp("#ffce5d", "#faab1c", "#e88c08", "#d87803", "#a8560a")
WHITE = ramp("#fdfdfd", "#f3f4f5", "#e9ecec", "#d6dbdc", "#b4b9ba")
CREAM = ramp("#f4efdc", "#e8e0c6", "#dbd0b0", "#c6b893", "#a2936c")
LEATHER = ramp("#9a6a42", "#815231", "#714728", "#5e3a1f", "#432914")
RED = ramp("#c23a30", "#af2d25", "#9f2621", "#8a201c", "#6c1916")
BLACK = ramp("#3a383d", "#2a292e", "#212025", "#19191d", "#0f1015")
KNIT = ramp("#6e8c2a", "#5d7b16", "#546c1b", "#4c5f22", "#3a4a18")
YELLOW = ramp("#fee45a", "#fed73a", "#f9c525", "#e3a81a", "#b07d10")
DENIM = ramp("#5a6c8c", "#4a5a78", "#3f4e69", "#35425b", "#262f42")
PENCIL = ramp("#fed73a", "#f9c525", "#e3a81a", "#b07d10", "#7a560b")


class Canvas:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.r = random.Random(seed)

    def set(self, x, y, c):
        if c is not None and 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.px[x, y] = c

    def tone(self, r, i, wobble=0.18):
        """Tone {i} of ramp {r}, now and then a step lighter or darker (the game's textures' grain)."""
        if self.r.random() < wobble:
            i += self.r.choice((-1, 1))
        return r[max(0, min(len(r) - 1, i))]

    def save(self, *path):
        p = os.path.join(ROOT, *path)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        self.img.save(p)
        print("wrote", os.path.join(*path))


# ---------------------------------------------------------------------------------------------------------- blocks

def bread_oven():
    # its mouth, over the game's bricks: a stone arch, the fire inside, a loaf on the floor of it
    f = Canvas(16, 16, 11)
    mouth = {6: (6, 10), 7: (5, 11), 8: (4, 12), 9: (4, 12), 10: (4, 12), 11: (4, 12), 12: (4, 12), 13: (4, 12)}
    for y, (a, b) in mouth.items():
        f.set(a - 1, y, f.tone(STONE, 3, 0.3))
        f.set(b, y, f.tone(STONE, 3, 0.3))
        for x in range(a, b):
            depth = (y - 6) / 7.0
            f.set(x, y, f.tone(SOOT, 1 if depth < 0.5 else 2, 0.25))
    for x in range(5, 11):
        f.set(x, 5, f.tone(STONE, 1 if x in (7, 8) else 2, 0.2))
    f.set(4, 6, f.tone(STONE, 2))
    f.set(11, 6, f.tone(STONE, 2))
    f.set(7, 4, STONE[0])
    f.set(8, 4, STONE[1])
    # the fire along its floor, flames licking up the back
    for x in range(4, 12):
        f.set(x, 13, f.tone(FIRE, 2 + (x % 2), 0.3))
        if f.r.random() < 0.5:
            f.set(x, 12, f.tone(FIRE, 1, 0.3))
    for x, y in [(5, 11), (10, 11), (6, 10), (9, 9)]:
        f.set(x, y, FIRE[0] if y < 10 else FIRE[1])
    # a loaf
    for x, y, i in [(7, 11, 1), (8, 11, 0), (9, 11, 1), (6, 12, 3), (7, 12, 2), (8, 12, 1), (9, 12, 2), (10, 12, 3)]:
        f.set(x, y, BREAD[i])
    # the sill
    for x in range(3, 13):
        f.set(x, 14, f.tone(STONE, 1 if x % 3 else 2, 0.2))
        f.set(x, 15, f.tone(STONE, 4, 0.2))
    f.save("block", "bread_oven_front.png")

    # its chimney's top (the model takes the middle four by four): a rim of brick, soot in it
    t = Canvas(16, 16, 12)
    brick = ramp("#b1624d", "#a05a45", "#8f503f", "#7c4536", "#6a3a2d")
    for y in range(6, 10):
        for x in range(6, 10):
            inner = 7 <= x <= 8 and 7 <= y <= 8
            t.set(x, y, SOOT[2] if inner else t.tone(brick, 2, 0.4))
    t.save("block", "bread_oven_chimney.png")


def joinery_bench():
    # its worktop, over the game's stripped oak: a saw, a square, a pencil, shavings
    t = Canvas(16, 16, 21)
    for i in range(8):
        x, y = 2 + i, 10 - i // 2
        t.set(x, y, IRON[1] if i % 2 else IRON[0])
        t.set(x, y + 1, IRON[3])
        if i % 2 == 0:
            t.set(x, y + 2, IRON[4])
    for x, y, i in [(10, 5, 1), (11, 5, 2), (10, 6, 2), (11, 6, 3), (12, 6, 3), (11, 7, 4)]:
        t.set(x, y, OAK_DARK[i])
    for x in range(10, 15):
        t.set(x, 12, IRON[2] if x < 14 else IRON[4])
    for y in range(8, 12):
        t.set(14, y, IRON[2])
    t.set(14, 12, IRON[4])
    for x in range(2, 7):
        t.set(x, 14, PENCIL[1] if x % 2 else PENCIL[2])
    t.set(7, 14, OAK[0])
    t.set(8, 14, BLACK[2])
    t.set(1, 14, ramp("#e8a0a0")[0])
    for x, y in [(4, 3), (5, 3), (12, 2), (3, 6), (13, 9)]:
        t.set(x, y, OAK[0])
    t.save("block", "joinery_bench_top.png")

    def under(c, drawer):
        # below the top's edge: the dark under it, its legs, a shelf of boards low down
        for y in range(4, 16):
            for x in range(3, 13):
                c.set(x, y, c.tone(ramp("#3d2e1c", "#33261a", "#2b2016", "#231a12", "#1a130c"), 2, 0.25))
            c.set(3, y, OAK[4])
            c.set(12, y, OAK[4])
        for x in range(3, 13):
            c.set(x, 11, c.tone(OAK, 1, 0.2))
            c.set(x, 12, c.tone(OAK, 3, 0.2))
        if drawer:
            for y in range(5, 9):
                for x in range(4, 12):
                    edge = y in (5, 8) or x in (4, 11)
                    c.set(x, y, OAK[4] if edge else c.tone(OAK, 2, 0.2))
            c.set(7, 7, IRON[3])
            c.set(8, 7, IRON[3])
            c.set(7, 6, IRON[1])
            c.set(8, 6, IRON[1])
        else:
            # a hand saw hung under it
            for x in range(5, 10):
                c.set(x, 7, IRON[1])
                c.set(x, 8, IRON[3] if x % 2 else IRON[4])
            c.set(10, 7, OAK_DARK[1])
            c.set(10, 8, OAK_DARK[2])
            c.set(11, 7, OAK_DARK[3])

    side = Canvas(16, 16, 22)
    under(side, False)
    side.save("block", "joinery_bench_side.png")
    front = Canvas(16, 16, 23)
    under(front, True)
    # a vice at the corner of the top
    for y in range(0, 4):
        for x in range(12, 16):
            edge = x == 12 or y == 3
            front.set(x, y, DARK_IRON[3] if edge else front.tone(DARK_IRON, 1, 0.2))
    for x in range(9, 12):
        front.set(x, 2, IRON[2])
    front.set(9, 1, OAK_DARK[1])
    front.set(9, 3, OAK_DARK[1])
    front.save("block", "joinery_bench_front.png")


def honey_extractor():
    # its frames of comb, standing in the game's open barrel, and the crank across them
    t = Canvas(16, 16, 31)
    for x0 in (4, 7, 10):
        for y in range(3, 13):
            d = ((x0 + 0.5 - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 5.2:
                continue
            for dx in (0, 1):
                cell = (y + dx + x0) % 3
                t.set(x0 + dx, y, t.tone(HONEY, [0, 1, 2][cell], 0.2))
            t.set(x0 - 1 if x0 > 4 else x0 + 2, y, None)
        t.set(x0, 2 if x0 == 7 else 3, OAK_DARK[2])
        t.set(x0 + 1, 2 if x0 == 7 else 3, OAK_DARK[2])
    for x in range(2, 14):
        t.set(x, 7, DARK_IRON[1] if x % 3 else DARK_IRON[2])
    t.set(13, 6, OAK_DARK[1])
    t.set(13, 5, OAK_DARK[0])
    t.save("block", "honey_extractor_top.png")

    # honey that ran down its staves
    side = Canvas(16, 16, 32)
    for x, n in ((3, 5), (11, 3), (6, 2)):
        for y in range(0, n):
            side.set(x, y, HONEY[1] if y < n - 1 else HONEY[0])
        side.set(x, n, HONEY[3])
    side.save("block", "honey_extractor_side.png")

    # a tap, low down, and honey dripping from it
    f = Canvas(16, 16, 33)
    for x in range(6, 10):
        f.set(x, 9, IRON[1] if x < 9 else IRON[3])
        f.set(x, 10, IRON[3] if x < 9 else IRON[4])
    f.set(5, 9, IRON[4])
    f.set(5, 10, IRON[4])
    f.set(8, 11, DARK_IRON[2])
    f.set(7, 8, RED[1])
    f.set(8, 8, RED[2])
    f.set(7, 7, RED[3])
    f.set(8, 12, HONEY[1])
    f.set(8, 13, HONEY[0])
    for x, n in ((3, 4), (12, 2)):
        for y in range(0, n):
            f.set(x, y, HONEY[1])
    f.save("block", "honey_extractor_front.png")


def ore_sluice():
    # glints of ore in the gravel of its bed (between its rails)
    b = Canvas(16, 16, 41)
    gold = ramp("#fcee4b", "#e3a23e")
    iron = ramp("#e6c3a7", "#c79b7b")
    copper = ramp("#e77c56", "#b4502d")
    for x, y, col in [(5, 3, gold), (9, 6, iron), (6, 11, copper), (11, 13, gold), (4, 8, iron), (10, 2, copper)]:
        b.set(x, y, col[0])
        b.set(x + 1, y, col[1])
    b.save("block", "ore_sluice_bed.png")


def chopping_block():
    # where its axe has bitten in: a split along the grain, chips
    t = Canvas(16, 16, 51)
    split = ramp("#3a2d1c", "#2e2416")
    for x in range(3, 11):
        t.set(x, 8, split[0] if x % 2 else split[1])
    for i, (x, y) in enumerate([(11, 9), (12, 9), (12, 10), (13, 11)]):
        t.set(x, y, split[i % 2])
    for x, y in [(2, 3), (13, 4), (4, 13)]:
        t.set(x, y, OAK[0])
    t.save("block", "chopping_block_top.png")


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
ROBE = faces(0, 38, 8, 20, 6)
ARMS = faces(44, 22, 4, 8, 4)
HANDS = faces(40, 38, 8, 4, 4)
SIDES = ("front", "right", "left", "back")


def paint(c, face, fn):
    """Paints {face} by fn(i, j, w, h): a colour, or None (left bare: the villager's own robe shows)."""
    x0, y0, w, h = face
    for j in range(h):
        for i in range(w):
            col = fn(i, j, w, h)
            if col is not None:
                c.set(x0 + i, y0 + j, col)


def at(face, i, j):
    return face[0] + i, face[1] + j


def cloth(c, r, j, h, i=None, w=None):
    """Cloth of ramp {r}: lighter at its top, darker toward its hem and its edges, with the game's grain."""
    t = 1 if j == 0 else 2
    if j >= h - 1:
        t = 3
    if i is not None and w is not None and (i == 0 or i == w - 1):
        t = min(4, t + 1)
    return c.tone(r, t)


def band(c, face, row, r, buckle=None):
    """A belt or tie round {face} at {row}."""
    paint(c, face, lambda i, j, w, h: c.tone(r, 2 if i % 3 else 3, 0.1) if j == row else None)
    if buckle:
        x, y = at(face, face[2] // 2 - 1, row)
        c.set(x, y, buckle[1])
        c.set(x + 1, y, buckle[2])


def baker():
    c = Canvas(64, 64, 101)
    # a baker's cap, puffed at the crown, banded round the head
    paint(c, HAT["top"], lambda i, j, w, h: c.tone(WHITE, 0 if 2 <= i <= 5 and 2 <= j <= 5 else 1 if 1 <= i <= 6 and 1 <= j <= 6 else 2))
    for s in SIDES:
        paint(c, HAT[s], lambda i, j, w, h: (c.tone(WHITE, 1 if j == 0 else 2) if j < 3 else c.tone(WHITE, 3, 0.1) if j == 3 else None))
    # a white apron: a bib, a long skirt, straps over the shoulders and a tie round the back
    def apron(i, j, w, h):
        if 1 <= j <= 6 and 2 <= i <= 5:
            return cloth(c, WHITE, j - 1, 6, i - 2, 4) if j > 1 else c.tone(WHITE, 1)
        if 7 <= j <= 17 and 1 <= i <= 6:
            return WHITE[4] if j == 17 or i in (1, 6) else c.tone(WHITE, 1 if j < 9 else 2)
        return None
    paint(c, ROBE["front"], apron)
    paint(c, ROBE["top"], lambda i, j, w, h: c.tone(WHITE, 2) if i in (2, 5) else None)
    paint(c, ROBE["back"], lambda i, j, w, h: c.tone(WHITE, 2) if (i in (2, 5) and j < 7) else None)
    for s in ("right", "left", "back"):
        band(c, ROBE[s], 7, WHITE)
    for i, j in [(3, 8), (4, 8), (2, 9), (5, 9)]:
        c.set(*at(ROBE["back"], i, j), WHITE[3])
    # a pocket with a wooden spoon, and flour about it
    for i in range(2, 6):
        c.set(*at(ROBE["front"], i, 12), WHITE[3])
    c.set(*at(ROBE["front"], 4, 10), OAK[1])
    c.set(*at(ROBE["front"], 4, 11), OAK[3])
    c.set(*at(ROBE["front"], 3, 13), WHITE[3])
    for _ in range(4):
        x, y = at(ROBE["front"], c.r.randrange(2, 6), c.r.randrange(8, 16))
        c.set(x, y, WHITE[0])
    # flour on the hands
    for _ in range(5):
        x, y = at(HANDS["front"], c.r.randrange(0, 8), c.r.randrange(0, 4))
        c.set(x, y, WHITE[1])
    save_outfit(c, "baker")


def carpenter():
    c = Canvas(64, 64, 102)
    # a stub of pencil behind the ear
    c.set(*at(HAT["right"], 3, 4), ramp("#e89a9a")[0])
    c.set(*at(HAT["right"], 4, 4), PENCIL[1])
    c.set(*at(HAT["right"], 5, 4), PENCIL[2])
    c.set(*at(HAT["right"], 6, 4), BLACK[1])
    # a leather tool apron, from the waist, with its pockets
    def apron(i, j, w, h):
        if 9 <= j <= 17 and 1 <= i <= 6:
            if j == 17 or i in (1, 6):
                return LEATHER[4]
            if j == 12 or (j > 12 and i == 3):
                return LEATHER[3]
            return c.tone(LEATHER, 1 if j < 12 else 2)
        return None
    paint(c, ROBE["front"], apron)
    for s in SIDES:
        band(c, ROBE[s], 9, LEATHER, buckle=IRON if s == "front" else None)
    # tools in the pockets: a hammer, a folding rule; nails
    c.set(*at(ROBE["front"], 2, 10), OAK_DARK[1])
    c.set(*at(ROBE["front"], 2, 11), OAK_DARK[2])
    for i in (1, 2, 3):
        c.set(*at(ROBE["front"], i, 8), IRON[1] if i != 3 else IRON[3])
    for j in range(8, 12):
        c.set(*at(ROBE["front"], 5, j), PENCIL[1] if j % 2 else BLACK[1])
    for i in (4, 5):
        c.set(*at(ROBE["front"], i, 14), IRON[2])
    for _ in range(4):
        x, y = at(ROBE["front"], c.r.randrange(2, 6), c.r.randrange(13, 17))
        c.set(x, y, OAK[0])
    save_outfit(c, "carpenter")


def beekeeper():
    c = Canvas(64, 64, 103)
    # a broad hat, its band honey-coloured, a veil of fine net hanging from it all round
    paint(c, HAT["top"], lambda i, j, w, h: c.tone(CREAM, 1 if 1 <= i <= 6 and 1 <= j <= 6 else 2))
    for s in SIDES:
        paint(c, HAT[s], lambda i, j, w, h: (c.tone(CREAM, 1 if j == 0 else 2) if j < 2 else c.tone(HONEY, 2, 0.1) if j == 2
                                            else BLACK[1] if j == 9 else BLACK[2] if (i + j) % 2 == 0 else None))
    rx, ry, rw, rh = RIM["front"]
    for j in range(16):
        for i in range(16):
            corner = min(i, 15 - i) + min(j, 15 - j)
            if corner < 3:
                continue
            edge = min(i, 15 - i, j, 15 - j)
            c.set(rx + i, ry + j, c.tone(CREAM, 4 if edge == 0 else 3 if edge == 1 else 2, 0.15))
    # a pale suit over the robe, zipped up the front, honey at the hem; a bee on the chest
    for s in SIDES:
        paint(c, ROBE[s], lambda i, j, w, h: CREAM[3] if j == 19 else c.tone(CREAM, 1 if j < 2 else 2))
    paint(c, ROBE["top"], lambda i, j, w, h: c.tone(CREAM, 1))
    for j in range(2, 18):
        c.set(*at(ROBE["front"], 4, j), CREAM[3] if j % 2 else IRON[3])
    for i in range(8):
        c.set(*at(ROBE["front"], i, 18), HONEY[2])
        c.set(*at(ROBE["back"], i, 18), HONEY[2])
    for i, j, col in [(1, 4, YELLOW[1]), (2, 4, BLACK[2]), (1, 5, BLACK[2]), (2, 5, YELLOW[1]), (0, 3, WHITE[1]), (3, 3, WHITE[1])]:
        c.set(*at(ROBE["front"], i, j), col)
    for s in SIDES:
        paint(c, ARMS[s], lambda i, j, w, h: c.tone(CREAM, 2))
    paint(c, ARMS["top"], lambda i, j, w, h: c.tone(CREAM, 1))
    # long gloves
    for s in SIDES + ("top", "bottom"):
        paint(c, HANDS[s], lambda i, j, w, h: c.tone(HONEY, 3 if j < 3 else 4, 0.2))
    save_outfit(c, "beekeeper")


def miner():
    c = Canvas(64, 64, 104)
    # a hard hat, a ridge down its crown, a lamp at its front
    paint(c, HAT["top"], lambda i, j, w, h: c.tone(YELLOW, 0 if i in (3, 4) else 1 if 1 <= i <= 6 else 2, 0.1))
    for s in SIDES:
        paint(c, HAT[s], lambda i, j, w, h: (c.tone(YELLOW, 1 if j == 0 else 2, 0.1) if j < 3 else YELLOW[4] if j == 3 else None))
    for i in (3, 4):
        c.set(*at(HAT["front"], i, 0), IRON[3])
        c.set(*at(HAT["front"], i, 1), ramp("#fffbd8")[0])
        c.set(*at(HAT["front"], i, 2), IRON[3])
    c.set(*at(HAT["front"], 2, 1), IRON[4])
    c.set(*at(HAT["front"], 5, 1), IRON[4])
    # overalls: a bib and straps over the shoulders, the legs below the belt
    def front(i, j, w, h):
        if j < 3:
            return c.tone(DENIM, 2) if i in (1, 6) else None
        if j < 9:
            return c.tone(DENIM, 2 if 1 <= i <= 6 else 3) if 1 <= i <= 6 else None
        return cloth(c, DENIM, j - 9, 11, i, w)
    paint(c, ROBE["front"], front)
    paint(c, ROBE["top"], lambda i, j, w, h: c.tone(DENIM, 2) if i in (1, 6) else None)
    paint(c, ROBE["back"], lambda i, j, w, h: (c.tone(DENIM, 2) if (j < 9 and (i == 1 + j * 5 // 8 or i == 6 - j * 5 // 8)) else
                                              cloth(c, DENIM, j - 9, 11, i, w) if j >= 9 else None))
    for s in ("right", "left"):
        paint(c, ROBE[s], lambda i, j, w, h: cloth(c, DENIM, j - 9, 11, i, w) if j >= 9 else None)
    for s in SIDES:
        band(c, ROBE[s], 9, LEATHER, buckle=IRON if s == "front" else None)
    c.set(*at(ROBE["front"], 1, 3), IRON[1])
    c.set(*at(ROBE["front"], 6, 3), IRON[1])
    for i in range(2, 6):
        c.set(*at(ROBE["front"], i, 5), DENIM[4])
    # the lamp's battery on the belt, patched knees, coal dust
    for j in (10, 11):
        c.set(*at(ROBE["back"], 3, j), BLACK[1])
        c.set(*at(ROBE["back"], 4, j), BLACK[2])
    for s in ("front", "back"):
        for i in (1, 2, 5, 6):
            c.set(*at(ROBE[s], i, 14), DENIM[0])
    for s in SIDES:
        for _ in range(5):
            x0, y0, w, h = ROBE[s]
            c.set(x0 + c.r.randrange(w), y0 + c.r.randrange(4, h), SOOT[1])
    save_outfit(c, "miner")


def lumberjack():
    c = Canvas(64, 64, 105)
    # a knitted cap, ribbed, its brim turned up, a bobble on top
    paint(c, HAT["top"], lambda i, j, w, h: WHITE[1] if 3 <= i <= 4 and 3 <= j <= 4 else KNIT[1 if i % 2 else 3])
    for s in SIDES:
        paint(c, HAT[s], lambda i, j, w, h: (KNIT[1 if i % 2 else 3] if j < 2 else KNIT[0 if i % 2 else 2] if j == 2 else None))

    def plaid(i, j):
        # a red and black check, as flannel is woven
        a = (i % 4) >= 2
        b = (j % 4) >= 2
        if a and b:
            return c.tone(BLACK, 2, 0.1)
        if a or b:
            return c.tone(RED, 3, 0.1) if (i + j) % 2 else c.tone(BLACK, 1, 0.1)
        return c.tone(RED, 1 if j % 4 == 0 else 2, 0.12)

    # a flannel shirt (the robe below the belt left bare), braces over it
    for s in SIDES:
        paint(c, ROBE[s], lambda i, j, w, h: plaid(i, j) if j < 10 else None)
    paint(c, ROBE["top"], lambda i, j, w, h: plaid(i, j))
    paint(c, ROBE["front"], lambda i, j, w, h: c.tone(LEATHER, 2, 0.1) if i in (1, 6) and j < 10 else None)
    paint(c, ROBE["back"], lambda i, j, w, h: c.tone(LEATHER, 2, 0.1) if j < 10 and (i == 1 + j * 5 // 9 or i == 6 - j * 5 // 9) else None)
    paint(c, ROBE["top"], lambda i, j, w, h: c.tone(LEATHER, 2, 0.1) if i in (1, 6) else None)
    for s in SIDES:
        band(c, ROBE[s], 10, LEATHER, buckle=IRON if s == "front" else None)
    # a hatchet hung at the hip
    for j in range(11, 15):
        c.set(*at(ROBE["left"], 3, j), OAK_DARK[1])
    c.set(*at(ROBE["left"], 2, 11), IRON[1])
    c.set(*at(ROBE["left"], 2, 12), IRON[3])
    c.set(*at(ROBE["left"], 1, 11), IRON[2])
    # flannel sleeves, leather gloves
    for s in SIDES:
        paint(c, ARMS[s], lambda i, j, w, h: plaid(i, j))
    paint(c, ARMS["top"], lambda i, j, w, h: plaid(i, j))
    for s in SIDES + ("top", "bottom"):
        paint(c, HANDS[s], lambda i, j, w, h: c.tone(LEATHER, 1 if j == 0 else 2, 0.2))
    save_outfit(c, "lumberjack")


def save_outfit(c, job):
    c.save("entity", "villager", "profession", job + ".png")
    c.save("entity", "zombie_villager", "profession", job + ".png")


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
