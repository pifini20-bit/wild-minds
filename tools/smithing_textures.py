#!/usr/bin/env python3
"""Draws the smithing textures (all original pixel art, made here):

- tool parts and the tools put together from them, in greys, so the game tints each part the colour of its material;
- casts (gold, each with its shape sunk in it), ingots of the alloys, grout and seared bricks, the billet, tongs and
  smithing hammers;
- the smeltery's blocks (seared bricks, the controller's grate, the tank's window and its lava, the drain), the casting
  table and basin, the part builder, the tool station and the smith's forge.

Run from the wildminds folder: python3 tools/smithing_textures.py
"""
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures")


def rgb(h, a=255):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def ramp(*hexes):
    return [rgb(h) for h in hexes]


GREY = ramp("#ffffff", "#dcdcdc", "#b4b4b4", "#8c8c8c", "#5a5a5a", "#3a3a3a")
GOLD = ramp("#fffbb0", "#fde55c", "#f4c42a", "#d9a21c", "#a7700e", "#6e4708")
SEARED = ramp("#6f7378", "#5d6166", "#4f5256", "#424548", "#34363a", "#25272a")
WOOD = ramp("#c29d62", "#a8844f", "#8e6c3e", "#735630", "#5a4123", "#3a2a16")
STONE = ramp("#a8a8a8", "#959595", "#7f7f7f", "#6b6b6b", "#545454", "#3d3d3d")
IRON = ramp("#f2f2f2", "#d8d8d8", "#bcbcbc", "#9a9a9a", "#6e6e6e", "#454545")
STEEL = ramp("#d8e2ea", "#b6c3cd", "#94a2ad", "#76838e", "#56616b", "#383f46")
LAVA = ramp("#fff09a", "#ffc23a", "#ff8a1a", "#e9600f", "#b8400a", "#7c2606")
BRICK = ramp("#b06a52", "#965540", "#7d4332", "#683628", "#4f281d", "#331912")
CLAY = ramp("#b7b9c4", "#a1a4b0", "#8c8f9c", "#777b88", "#5f6270", "#474a56")


class Sprite:
    def __init__(self, seed=0, w=16, h=16):
        self.w, self.h = w, h
        self.mask = [[False] * w for _ in range(h)]
        self.r = random.Random(seed)

    def on(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.mask[y][x] = True

    def get(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h and self.mask[y][x]

    def line(self, x0, y0, x1, y1, width=1):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx + dy
        x, y = x0, y0
        while True:
            for i in range(width):
                for j in range(width):
                    self.on(x + i, y + j)
            if x == x1 and y == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x += sx
            if e2 <= dx:
                err += dx
                y += sy

    def rect(self, x0, y0, x1, y1):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.on(x, y)

    def pixels(self, pts):
        for x, y in pts:
            self.on(x, y)

    def paint(self, tones, outline=True, noise=0.0):
        """The shape, shaded as the game's items are: light from the top left, a dark edge."""
        img = Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        px = img.load()
        for y in range(self.h):
            for x in range(self.w):
                if not self.mask[y][x]:
                    continue
                edge = not all(self.get(x + a, y + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if outline and edge and (not self.get(x + 1, y) or not self.get(x, y + 1)):
                    t = 5
                elif not self.get(x - 1, y) or not self.get(x, y - 1):
                    t = 1
                elif not self.get(x + 1, y + 1):
                    t = 4
                else:
                    t = 3 if self.r.random() < 0.12 else 2
                if noise and self.r.random() < noise:
                    t = max(1, min(5, t + self.r.choice((-1, 1))))
                px[x, y] = tones[t]
        return img


def save(img, *path):
    p = os.path.join(ROOT, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def over(*imgs):
    out = Image.new("RGBA", imgs[0].size, (0, 0, 0, 0))
    for i in imgs:
        out.alpha_composite(i)
    return out


# ---- the parts' shapes, as they lie on their own (item icons)

def part_shape(part):
    s = Sprite(hash(part) & 0xFFFF)
    if part == "pick_head":
        s.line(1, 9, 4, 5, 2)
        s.line(4, 4, 11, 4, 2)
        s.line(11, 5, 14, 9, 2)
        s.rect(6, 6, 9, 8)
    elif part == "axe_head":
        s.rect(4, 6, 7, 9)
        s.pixels([(8, 3), (9, 3), (8, 4), (9, 4), (10, 4), (8, 5), (9, 5), (10, 5), (11, 5)])
        s.rect(8, 6, 12, 10)
        s.pixels([(8, 11), (9, 11), (10, 11), (11, 11), (8, 12), (9, 12)])
    elif part == "shovel_head":
        s.rect(5, 3, 10, 10)
        s.pixels([(6, 11), (7, 11), (8, 11), (9, 11), (7, 12), (8, 12), (6, 2), (9, 2), (7, 2), (8, 2)])
        s.rect(7, 0, 8, 1)
    elif part == "sword_blade":
        s.line(3, 12, 12, 3, 2)
        s.pixels([(13, 2), (13, 3), (12, 2)])
    elif part == "hammer_head":
        s.rect(2, 5, 13, 10)
        s.rect(1, 4, 3, 11)
        s.rect(12, 4, 14, 11)
    elif part == "tool_handle":
        s.line(3, 12, 12, 3, 2)
    elif part == "tool_binding":
        s.rect(5, 6, 10, 9)
        s.pixels([(4, 7), (4, 8), (11, 7), (11, 8), (7, 5), (8, 5), (7, 10), (8, 10)])
    elif part == "sword_guard":
        s.line(3, 9, 9, 3, 2)
        s.rect(6, 6, 7, 7)
    return s


# ---- the tools: each part where it sits in the tool (handle from the bottom left, the head at the top right)

def tool_layers(tool):
    handle, head, extra = Sprite(1), Sprite(2), Sprite(3)
    if tool == "sword":
        handle.line(2, 13, 4, 11, 2)
        handle.on(1, 14)
        extra.line(2, 9, 6, 13, 2)
        head.line(5, 9, 13, 1, 2)
        head.pixels([(14, 1), (14, 0), (13, 0)])
        return handle, head, extra
    handle.line(2, 13, 10, 5, 2)
    if tool == "pickaxe":
        head.line(3, 2, 9, 1, 2)
        head.line(10, 2, 12, 4, 2)
        head.line(13, 5, 14, 12, 2)
        head.rect(9, 4, 11, 6)
        extra.pixels([(8, 6), (9, 7), (8, 7), (7, 7), (8, 8)])
    elif tool == "hatchet":
        head.rect(9, 1, 11, 4)
        head.rect(10, 0, 13, 6)
        head.pixels([(14, 1), (14, 2), (14, 3), (14, 4), (13, 7), (12, 7)])
        head.rect(7, 3, 9, 5)
        extra.pixels([(9, 6), (8, 7), (9, 7), (10, 7), (8, 6)])
    elif tool == "shovel":
        handle.mask = [[False] * 16 for _ in range(16)]
        handle.line(2, 13, 9, 6, 2)
        head.rect(10, 1, 13, 4)
        head.pixels([(9, 2), (9, 3), (9, 4), (10, 5), (11, 5), (12, 0), (13, 0), (14, 1), (14, 2), (14, 3), (14, 0)])
        extra.pixels([(9, 5), (10, 6), (9, 6), (8, 6), (10, 5)])
    elif tool == "hammer":
        head.line(7, 2, 13, 8, 4)
        head.line(6, 3, 12, 9, 2)
        extra.pixels([(8, 6), (9, 7), (8, 7), (9, 6)])
    return handle, head, extra


def tinted_parts():
    for p in ("pick_head", "axe_head", "shovel_head", "sword_blade", "hammer_head", "tool_handle", "tool_binding", "sword_guard"):
        save(part_shape(p).paint(GREY), "item", p + ".png")
    for t in ("pickaxe", "hatchet", "shovel", "sword", "hammer"):
        handle, head, extra = tool_layers(t)
        save(handle.paint(GREY), "item", "tool", t + "_handle.png")
        save(head.paint(GREY), "item", "tool", t + "_head.png")
        save(extra.paint(GREY), "item", "tool", t + "_extra.png")


def casts():
    """A gold plate, the shape sunk into it."""
    shapes = {"ingot": None, "nugget": None}
    for name in ["ingot", "nugget", "pick_head", "axe_head", "shovel_head", "sword_blade", "hammer_head", "tool_handle", "tool_binding",
                 "sword_guard"]:
        plate = Sprite(7)
        plate.rect(1, 2, 14, 13)
        plate.rect(2, 1, 13, 14)
        img = plate.paint(GOLD)
        px = img.load()
        if name == "ingot":
            hole = Sprite(8)
            hole.rect(4, 6, 11, 9)
            hole.rect(5, 5, 10, 5)
        elif name == "nugget":
            hole = Sprite(8)
            hole.rect(6, 6, 9, 9)
        else:
            hole = part_shape(name)
            # (kept inside the plate's edge)
            for y in range(16):
                for x in range(16):
                    if hole.mask[y][x] and (x < 2 or x > 13 or y < 2 or y > 13):
                        hole.mask[y][x] = False
        for y in range(16):
            for x in range(16):
                if hole.mask[y][x]:
                    px[x, y] = GOLD[5] if not hole.get(x - 1, y) or not hole.get(x, y - 1) else GOLD[4]
        save(img, "item", name + "_cast.png")


def ingots():
    alloys = {"rose_gold": ramp("#ffe0d6", "#f7b3a0", "#e98f7a", "#cf6f5c", "#a14e3f", "#6a2f25"),
              "amethyst_bronze": ramp("#f0d8ff", "#d4a6f0", "#b67ed8", "#9660bb", "#6e4290", "#45285c"),
              "steel": STEEL,
              "slimesteel": ramp("#dbfff8", "#9ef3e4", "#5ed6c6", "#3eb3a4", "#26877c", "#155650")}
    for name, tones in alloys.items():
        s = Sprite(11)
        s.pixels([(x, y) for y in range(6, 11) for x in range(2 + (10 - y) // 2, 12 + (10 - y) // 2) if True])
        s.rect(3, 9, 12, 11)
        save(s.paint(tones), "item", name + "_ingot.png")


def odds():
    # grout: a damp clump of clay, sand and gravel
    s = Sprite(21)
    s.rect(4, 5, 11, 11)
    s.rect(3, 6, 12, 10)
    s.rect(5, 4, 10, 12)
    img = s.paint(CLAY, noise=0.35)
    px = img.load()
    r = random.Random(5)
    for _ in range(9):
        x, y = r.randint(4, 11), r.randint(5, 11)
        if px[x, y][3]:
            px[x, y] = rgb(r.choice(["#d8cc9c", "#8f8a82", "#c4b98c"]))
    save(img, "item", "grout.png")
    # a seared brick
    s = Sprite(22)
    s.rect(2, 6, 13, 10)
    s.rect(3, 5, 14, 5)
    save(s.paint(SEARED, noise=0.2), "item", "seared_brick.png")
    # the billet (greys, tinted as hot as it is)
    s = Sprite(23)
    s.rect(3, 6, 12, 9)
    s.rect(4, 5, 11, 10)
    save(s.paint(GREY), "item", "billet.png")
    # tongs: two long arms, crossed at a pin, open jaws at the top right
    for name, tones in (("wooden_tongs", WOOD), ("iron_tongs", IRON)):
        s = Sprite(24)
        s.line(1, 14, 9, 6)
        s.line(3, 14, 9, 8)
        s.line(9, 6, 13, 2)
        s.line(9, 8, 14, 4)
        s.pixels([(8, 7), (9, 7)])
        save(s.paint(tones, outline=False), "item", name + ".png")
    piece = Sprite(25)
    piece.rect(12, 1, 14, 3)
    piece.pixels([(11, 2), (15, 2), (13, 0)])
    save(piece.paint(GREY), "item", "tongs_piece.png")
    # smithing hammers: a short handle, a heavy square head
    for name, tones in (("stone_smithing_hammer", STONE), ("iron_smithing_hammer", IRON), ("steel_smithing_hammer", STEEL)):
        h = Sprite(26)
        h.line(2, 13, 9, 6, 2)
        head = Sprite(27)
        head.line(7, 3, 12, 8, 4)
        save(over(h.paint(WOOD), head.paint(tones)), "item", name + ".png")


# ---- blocks

def bricks(tones, seed, mortar=5):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            row = y // 4
            off = 0 if row % 2 == 0 else 4
            if y % 4 == 3 or (x + off) % 8 == 7:
                px[x, y] = tones[mortar]
            else:
                edge = y % 4 == 0 or (x + off) % 8 == 0
                t = 1 if edge else r.choice((2, 2, 3, 3, 4))
                px[x, y] = tones[t]
    return img


def seared_blocks():
    b = bricks(SEARED, 31)
    save(b, "block", "seared_bricks.png")
    # the top of seared things: smooth seared stone
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    r = random.Random(32)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = SEARED[4] if edge else SEARED[r.choice((1, 2, 2, 2, 3))]
    save(img, "block", "seared_stone.png")
    # the controller: a grate over the hollow behind it (glowing, lit)
    for lit in (False, True):
        img = bricks(SEARED, 31).copy()
        px = img.load()
        for y in range(3, 13):
            for x in range(3, 13):
                frame = x in (3, 12) or y in (3, 12)
                bar = x % 3 == 0
                if frame:
                    px[x, y] = SEARED[5]
                elif bar:
                    px[x, y] = SEARED[3]
                else:
                    px[x, y] = LAVA[min(5, 1 + (12 - y) // 3)] if lit else rgb("#15161a")
        save(img, "block", "smeltery_controller_front" + ("_lit" if lit else "") + ".png")
    # the tank: a window of dark glass, lava up to its level
    for level in range(5):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        r = random.Random(40 + level)
        fill = 13 - level * 11 // 4 if level else 99
        for y in range(16):
            for x in range(16):
                if x < 2 or x > 13 or y < 2 or y > 13:
                    px[x, y] = SEARED[1] if (x == 0 or y == 0) else SEARED[4] if (x == 15 or y == 15) else SEARED[2]
                elif y >= fill:
                    px[x, y] = LAVA[r.choice((1, 2, 2, 3))] if y > fill else LAVA[0]
                else:
                    px[x, y] = rgb("#2a3138") if (x + y) % 7 else rgb("#4a5761")
        save(img, "block", "seared_tank_%d.png" % level)
    # the drain: a round mouth in the bricks
    img = bricks(SEARED, 31).copy()
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d < 12:
                px[x, y] = rgb("#101113")
            elif d < 20:
                px[x, y] = SEARED[5]
    save(img, "block", "seared_drain_front.png")


def tables():
    # the casting table's top: a square well in seared stone
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if 2 <= x <= 13 and 2 <= y <= 13:
                px[x, y] = SEARED[4] if (x == 2 or y == 2) else SEARED[3]
            else:
                px[x, y] = SEARED[1] if (x == 0 or y == 0) else SEARED[2]
    save(img, "block", "casting_table_top.png")
    # the part builder: planks with a paper pattern and chalk on them
    r = random.Random(50)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = WOOD[5] if y % 4 == 3 else WOOD[r.choice((1, 2, 2, 3))]
    for y in range(3, 12):
        for x in range(4, 13):
            px[x, y] = rgb("#efe6cc") if (x + y) % 5 else rgb("#d9cfae")
    s = part_shape("pick_head")
    for y in range(16):
        for x in range(16):
            if s.mask[y][x] and 4 <= x <= 12 and 3 <= y <= 11:
                px[x, y] = rgb("#3b5a8a")
    save(img, "block", "part_builder_top.png")
    # the tool station: planks, a tool's outline burnt in
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = WOOD[5] if x % 4 == 3 else WOOD[r.choice((1, 2, 2, 3))]
    handle, head, extra = tool_layers("pickaxe")
    for spr in (handle, head, extra):
        for y in range(16):
            for x in range(16):
                if spr.mask[y][x]:
                    px[x, y] = WOOD[4]
    save(img, "block", "tool_station_top.png")


def forge():
    # the smith's forge: a bed of coals on top, a firebox in front
    for lit in (False, True):
        r = random.Random(60)
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for y in range(16):
            for x in range(16):
                if x < 2 or x > 13 or y < 2 or y > 13:
                    px[x, y] = BRICK[1] if (x == 0 or y == 0) else BRICK[3]
                else:
                    c = r.random()
                    if lit:
                        px[x, y] = LAVA[1] if c < 0.15 else LAVA[3] if c < 0.45 else rgb("#2b1a12") if c < 0.8 else LAVA[4]
                    else:
                        px[x, y] = rgb("#1d1b1b") if c < 0.6 else rgb("#2e2b2a") if c < 0.9 else rgb("#4a4542")
        save(img, "block", "smiths_forge_top" + ("_lit" if lit else "") + ".png")
        img = bricks(BRICK, 61).copy()
        px = img.load()
        for y in range(7, 14):
            for x in range(4, 12):
                if y == 7 or x in (4, 11):
                    px[x, y] = rgb("#2a2524")
                else:
                    px[x, y] = LAVA[min(5, 1 + (13 - y) // 2 + r.randint(0, 1))] if lit else rgb("#121010")
        save(img, "block", "smiths_forge_front" + ("_lit" if lit else "") + ".png")
    save(bricks(BRICK, 61), "block", "smiths_forge_side.png")
    # the smithing anvil's face: dark iron with chalk marks
    r = random.Random(70)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = rgb("#3f3f44") if r.random() < 0.7 else rgb("#4b4b51")
    for x in range(3, 13):
        px[x, 5] = rgb("#e6e6e6")
    for y in range(5, 11):
        px[12, y] = rgb("#e6e6e6")
    for x, y in ((4, 9), (5, 10), (6, 9), (7, 10)):
        px[x, y] = rgb("#d0d0d0")
    save(img, "block", "smithing_anvil_top.png")


if __name__ == "__main__":
    tinted_parts()
    casts()
    ingots()
    odds()
    seared_blocks()
    tables()
    forge()
    print("drawn")
