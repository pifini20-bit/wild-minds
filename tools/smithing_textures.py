#!/usr/bin/env python3
"""Draws the smithing textures (all original pixel art, made here), in the manner of Tinkers' Construct's:

- every tool part, and every part of every tool where it sits in that tool, drawn in each material, each material with
  its own palette and its own look (wood grain, stone speckles, flint's chips, bone's pores, metals' shine, amethyst
  bronze's facets, slimesteel's bubbles...), so a tool shows what each of its parts is made of;
- casts (gold, each shape sunk in it), ingots of the alloys, the blank pattern, grout and seared brick, the billet,
  tongs and smithing hammers, and a bucket of each molten metal;
- each molten metal's surface, still and flowing, animated;
- the smithing blocks: seared bricks, stone and cobblestone, the smeltery's controller, tank glass, drain and faucet,
  the casting table and basin, the part builder, tool station and tool forge, the smith's forge and the anvil's face.

Run from the wildminds folder: python3 tools/smithing_textures.py
"""
import json
import math
import zlib
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures")


def rgb(h, a=255):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def ramp(*hexes):
    return [rgb(h) for h in hexes]


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3)) + (255,)


def shade(c, f):
    return tuple(max(0, min(255, int(c[i] * f))) for i in range(3)) + (255,)


# palettes, lightest first (highlight, light, mid, dark, deep, outline)
PAL = {
    "wood": ramp("#d6b47a", "#b8935a", "#9c7a45", "#7f6136", "#624a28", "#3b2a14"),
    "stone": ramp("#c6c6c6", "#a5a5a5", "#8c8c8c", "#747474", "#5a5a5a", "#383838"),
    "flint": ramp("#8e8a86", "#5f5c59", "#4b4846", "#3a3836", "#2a2826", "#141312"),
    "bone": ramp("#fffbe8", "#ece5c8", "#d8cfa8", "#bfb48a", "#9c916c", "#5e5640"),
    "copper": ramp("#ffc9a8", "#f0915e", "#d8703e", "#b4552c", "#8a3d1e", "#4f200d"),
    "iron": ramp("#ffffff", "#e2e2e2", "#c6c6c6", "#a2a2a2", "#7a7a7a", "#444444"),
    "gold": ramp("#fffcc8", "#fde96a", "#f6cd2e", "#dba51c", "#b07812", "#6a4306"),
    "rose_gold": ramp("#ffe6de", "#f8b8a6", "#ec9784", "#d27566", "#a8544a", "#5e2a24"),
    "amethyst_bronze": ramp("#f6e2ff", "#d9aef2", "#bd88dd", "#9d66c0", "#764596", "#432356"),
    "steel": ramp("#e4edf4", "#b8c6d1", "#98a7b3", "#7a8995", "#5a6670", "#2e353b"),
    "slimesteel": ramp("#e6fffa", "#a6f4e7", "#6ad9ca", "#43b5a6", "#2a877c", "#124a44"),
    "pig_iron": ramp("#ffe0e0", "#efb1ae", "#dc8f8c", "#bd6e6c", "#924f4e", "#552b2b"),
    "hepatizon": ramp("#cfd2ff", "#8f92d0", "#6d70ad", "#55578e", "#3e3f6c", "#1f1f3c"),
    "netherite": ramp("#8a7a7a", "#625656", "#4d4343", "#3c3434", "#2c2626", "#151212"),
    "cactus": ramp("#b6e07a", "#7fb24a", "#5e8b2e", "#476e22", "#335218", "#1c2e0c"),
    "paper": ramp("#ffffff", "#f6f3ea", "#e9e4d6", "#d6d0be", "#b8b19c", "#7e7766"),
    "prismarine": ramp("#b8f2e2", "#7fc8b4", "#5fa08e", "#4a8576", "#36665a", "#1d3c34"),
    "end_stone": ramp("#fbfbd0", "#ecebb4", "#dbdba0", "#c4c486", "#a3a36a", "#66663e"),
    "netherrack": ramp("#c46262", "#a44646", "#8a3232", "#6e2626", "#521b1b", "#2e0e0e"),
    "blaze": ramp("#fffbb0", "#ffde5a", "#f6b32a", "#e08a14", "#b0600a", "#6a3404"),
    "obsidian": ramp("#8c74b8", "#5a4682", "#3b2754", "#2c1d40", "#1e132e", "#0c0714"),
}


def metal_ramp(c):
    base = rgb(c)
    white = rgb("#ffffff")
    return [mix(base, white, 0.6), mix(base, white, 0.28), base, shade(base, 0.8), shade(base, 0.6), shade(base, 0.33)]


COMPAT = {"tin": "#c6d2d8", "silver": "#d9e8f0", "lead": "#5c5e7a", "nickel": "#c9c49a", "aluminum": "#d5dce0", "zinc": "#b8c4b2",
          "platinum": "#b4e0f0", "osmium": "#9fb4c8", "uranium": "#6ac04a", "cobalt": "#2f6fd8", "bronze": "#d89a4a", "brass": "#e6c25a",
          "electrum": "#f2e38a", "invar": "#b7c1b6", "constantan": "#e4a07a"}
for _k, _c in COMPAT.items():
    PAL[_k] = metal_ramp(_c)
MATERIALS = list(PAL.keys())
METALS = {"copper", "iron", "gold", "rose_gold", "steel", "pig_iron", "hepatizon", "netherite", "amethyst_bronze", "slimesteel"} | set(COMPAT)

GOLD = PAL["gold"]
SEARED = ramp("#7d8187", "#686c72", "#575a60", "#484b50", "#383b3f", "#25272a")
WOOD = PAL["wood"]
IRON = PAL["iron"]
STEEL = PAL["steel"]
STONE = PAL["stone"]
BRICK = ramp("#b56e55", "#9a5843", "#814635", "#6b392a", "#512a1f", "#331912")
LAVA = ramp("#fff09a", "#ffc23a", "#ff8a1a", "#e9600f", "#b8400a", "#7c2606")


def save(img, *path):
    p = os.path.join(ROOT, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def meta(*path, frametime=2):
    p = os.path.join(ROOT, *path) + ".mcmeta"
    with open(p, "w") as f:
        json.dump({"animation": {"frametime": frametime}}, f)


# ---- shapes, worked out at each pixel's middle

class Shape:
    """A shape on a 16 by 16 grid: a union of capsules (thick lines), polygons, discs and rings."""

    def __init__(self):
        self.parts = []

    def line(self, x0, y0, x1, y1, r=0.9):
        self.parts.append(("line", x0, y0, x1, y1, r))
        return self

    def poly(self, *pts):
        self.parts.append(("poly", pts))
        return self

    def ring(self, cx, cy, r0, r1, a0, a1):
        self.parts.append(("ring", cx, cy, r0, r1, a0, a1))
        return self

    def disc(self, cx, cy, r):
        self.parts.append(("ring", cx, cy, -1, r, -999, 999))
        return self

    def rect(self, x0, y0, x1, y1):
        return self.poly((x0, y0), (x1 + 1, y0), (x1 + 1, y1 + 1), (x0, y1 + 1))

    def cut(self, other):
        self.parts.append(("cut", other))
        return self

    def has(self, x, y):
        px, py = x + 0.5, y + 0.5
        inside = False
        for p in self.parts:
            k = p[0]
            if k == "line":
                _, x0, y0, x1, y1, r = p
                x0, y0, x1, y1 = x0 + 0.5, y0 + 0.5, x1 + 0.5, y1 + 0.5
                dx, dy = x1 - x0, y1 - y0
                l2 = dx * dx + dy * dy
                t = 0 if l2 == 0 else max(0, min(1, ((px - x0) * dx + (py - y0) * dy) / l2))
                if (px - x0 - t * dx) ** 2 + (py - y0 - t * dy) ** 2 <= r * r:
                    inside = True
            elif k == "poly":
                pts = p[1]
                c = False
                for i in range(len(pts)):
                    ax, ay = pts[i]
                    bx, by = pts[(i + 1) % len(pts)]
                    if (ay > py) != (by > py) and px < (bx - ax) * (py - ay) / (by - ay) + ax:
                        c = not c
                if c:
                    inside = True
            elif k == "ring":
                _, cx, cy, r0, r1, a0, a1 = p
                d = math.hypot(px - cx, py - cy)
                a = math.degrees(math.atan2(py - cy, px - cx))
                if r0 < d <= r1 and (a0 <= a <= a1 or a0 <= a + 360 <= a1):
                    inside = True
            elif k == "cut":
                if inside and p[1].has(x, y):
                    inside = False
        return inside

    def mask(self):
        return [[self.has(x, y) for x in range(16)] for y in range(16)]


def tones(mask):
    """Each pixel's tone: lit from the top left, a dark edge to the bottom right (as the game's items are)."""
    def at(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and mask[y][x]

    out = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if not mask[y][x]:
                continue
            if not at(x + 1, y) or not at(x, y + 1) or not at(x + 1, y + 1):
                t = 5
            elif not at(x - 1, y) or not at(x, y - 1):
                t = 1
            elif not at(x + 2, y + 2) or not at(x + 1, y + 2) or not at(x + 2, y + 1):
                t = 4
            elif not at(x - 2, y - 2) or not at(x - 1, y - 2):
                t = 2
            else:
                t = 3
            out[y][x] = t
    return out


def paint(mask, material, seed, along=(1, -1)):
    """{mask} drawn in {material}: its palette, and its own look ({along}: the way the part runs, for grain)."""
    pal = PAL[material]
    tm = tones(mask)
    r = random.Random(zlib.crc32((material + '/' + str(seed)).encode()))
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            t = tm[y][x]
            if t is None:
                continue
            if t != 5:
                if material == "wood":
                    # grain, running along the part
                    g = (x * along[1] - y * along[0]) % 3
                    t = min(4, t + (1 if g == 0 else 0))
                elif material in ("stone",):
                    t = max(1, min(4, t + r.choice((-1, 0, 0, 0, 1))))
                elif material == "flint":
                    if r.random() < 0.12:
                        t = 0
                    elif r.random() < 0.25:
                        t = min(4, t + 1)
                elif material == "bone":
                    if t >= 2 and r.random() < 0.1:
                        t = 4
                elif material == "amethyst_bronze":
                    if (x * 3 + y * 5) % 7 == 0 and t >= 2:
                        t = 0
                elif material == "slimesteel":
                    if t >= 2 and r.random() < 0.1:
                        t = 0
                elif material == "steel":
                    if y % 3 == 0 and t >= 2:
                        t = min(4, t + 1)
                elif material == "pig_iron":
                    if t >= 2 and r.random() < 0.15:
                        t = 4
                elif material == "netherite":
                    if (x - y) % 5 == 0 and t >= 2:
                        t = 1
                elif material == "cactus":
                    if t >= 2 and (x * 7 + y * 3) % 6 == 0:
                        t = 0
                    elif t >= 2 and y % 3 == 0:
                        t = 3
                elif material == "paper":
                    if t >= 2 and y % 3 == 1:
                        t = 3
                elif material == "prismarine":
                    if t >= 2 and r.random() < 0.18:
                        t = r.choice((1, 4))
                elif material == "end_stone":
                    if t >= 2 and r.random() < 0.2:
                        t = r.choice((1, 3))
                elif material == "netherrack":
                    if t >= 2 and r.random() < 0.22:
                        t = 4
                elif material == "blaze":
                    if t >= 2 and (x + y * 2) % 5 == 0:
                        t = 0
                elif material == "obsidian":
                    if t >= 2 and (x * 3 - y) % 7 == 0:
                        t = 1
                elif material in COMPAT and t >= 2 and (x * 5 + y * 3) % 11 == 0:
                    t = 1
                if material in METALS and t == 1 and (x + y) % 2 == 0:
                    t = 0
            px[x, y] = pal[t]
    return img


# ---- the parts' shapes, on their own (item icons)

def part_shape(part):
    s = Shape()
    if part == "pick_head":
        s.ring(8, 15.5, 9.5, 12, -165, -15)
        s.rect(6, 5, 9, 8)
    elif part == "small_axe_head":
        s.rect(3, 6, 7, 9)
        s.poly((7, 3), (11, 1), (14, 3), (14, 12), (11, 14), (7, 12))
        s.cut(Shape().rect(4, 7, 5, 8))
    elif part == "small_blade":
        s.line(3, 12, 11, 4, 1.4)
        s.line(11, 4, 13, 2, 0.8)
    elif part == "adze_head":
        s.poly((2, 6), (12, 4), (14, 6), (14, 10), (12, 12), (2, 10))
        s.cut(Shape().rect(4, 7, 5, 8))
    elif part == "hammer_head":
        s.rect(2, 4, 13, 11)
        s.rect(1, 3, 3, 12)
        s.rect(12, 3, 14, 12)
    elif part == "broad_axe_head":
        s.ring(4, 8, 6, 11.5, -70, 70)
        s.rect(2, 6, 6, 9)
    elif part == "broad_blade":
        s.poly((1, 13), (11, 3), (14, 1), (15, 4), (13, 7), (4, 15))
    elif part == "large_plate":
        s.rect(2, 2, 13, 13)
        s.cut(Shape().rect(4, 4, 4, 4).rect(11, 4, 11, 4).rect(4, 11, 4, 11).rect(11, 11, 11, 11))
    elif part == "tool_handle":
        s.line(3, 12, 12, 3, 1.0)
    elif part == "tough_handle":
        s.line(2, 13, 13, 2, 1.4)
    elif part == "tool_binding":
        s.rect(4, 6, 11, 9)
        s.rect(6, 4, 9, 11)
    elif part == "tough_binding":
        s.rect(3, 5, 12, 10)
        s.rect(5, 3, 10, 12)
        s.cut(Shape().rect(7, 7, 8, 8))
    elif part == "wide_guard":
        s.line(1, 8, 14, 8, 1.3)
        s.rect(6, 6, 9, 10)
    elif part == "hand_guard":
        s.ring(8, 9, 3.5, 5.5, -180, 0)
        s.line(2, 9, 13, 9, 0.9)
    elif part == "pan":
        s.disc(8, 8, 6.2)
        s.cut(Shape().disc(8, 8, 4.2))
        s.disc(8, 8, 3.6)
    elif part == "sign_plate":
        s.rect(1, 3, 14, 11)
        s.rect(7, 11, 8, 14)
    elif part == "helmet_plating":
        s.ring(8, 10, 0, 7, -180, 0)
        s.rect(1, 10, 4, 13)
        s.rect(11, 10, 14, 13)
    elif part == "chestplate_plating":
        s.poly((1, 2), (5, 2), (7, 4), (9, 4), (11, 2), (15, 2), (15, 6), (13, 6), (13, 15), (3, 15), (3, 6), (1, 6))
    elif part == "leggings_plating":
        s.rect(3, 1, 12, 4)
        s.rect(3, 5, 6, 15)
        s.rect(9, 5, 12, 15)
    elif part == "boots_plating":
        s.rect(2, 6, 5, 12).rect(1, 12, 6, 14)
        s.rect(10, 6, 13, 12).rect(9, 12, 14, 14)
    elif part == "maille":
        for yy in range(2, 14, 3):
            for xx in range(2 + (yy % 2), 14, 3):
                s.disc(xx + 0.5, yy + 0.5, 1.3)
    return s


def part_along(part):
    return (1, -1) if part in ("tool_handle", "tough_handle", "small_blade", "broad_blade") else (1, 0)


ARMOR = {"plate_helmet": "helmet_plating", "plate_chestplate": "chestplate_plating", "plate_leggings": "leggings_plating",
         "plate_boots": "boots_plating"}


# ---- the tools: each part where it sits (handle from the bottom left, heads at the top right); drawn handle first

def tool_layers(tool):
    """{slot name: (shape, part)}, in drawing order."""
    handle = Shape().line(2, 13, 10, 5, 1.0)
    tough = Shape().line(1, 14, 10, 5, 1.3)
    if tool == "pickaxe":
        return [("handle", handle, "tool_handle"),
                ("binding", Shape().rect(9, 5, 10, 6).rect(8, 6, 9, 7), "tool_binding"),
                ("head", Shape().ring(3, 13, 9.5, 12, -100, 10), "pick_head")]
    if tool == "sledge_hammer":
        return [("handle", tough, "tough_handle"),
                ("head", Shape().line(5, 2, 13, 10, 2.6), "hammer_head"),
                ("plate1", Shape().line(4, 1, 6, 3, 2.2), "large_plate"),
                ("plate2", Shape().line(12, 9, 14, 11, 2.2), "large_plate")]
    if tool == "mattock":
        return [("handle", handle, "tool_handle"),
                ("axe", Shape().poly((9, 6), (3, 4), (2, 1), (5, -1), (9, 0), (12, 4)), "small_axe_head"),
                ("adze", Shape().poly((9, 7), (14, 7), (17, 10), (16, 14), (12, 14), (8, 10)), "adze_head")]
    if tool == "pickadze":
        return [("handle", handle, "tool_handle"),
                ("pick", Shape().line(10, 5, 3, 1, 1.5).line(3, 1, 0, 0, 0.9), "pick_head"),
                ("adze", Shape().poly((9, 7), (14, 7), (17, 10), (16, 14), (12, 14), (8, 10)), "adze_head")]
    if tool == "excavator":
        return [("handle", tough, "tough_handle"),
                ("binding", Shape().rect(9, 5, 10, 6).rect(8, 6, 9, 7), "tool_binding"),
                ("head", Shape().poly((7, 4), (11, -1), (17, 2), (17, 8), (12, 11), (7, 8)), "large_plate"),
                ("back", Shape().poly((9, 4), (11, 2), (14, 4), (14, 7), (11, 8), (9, 7)), "large_plate")]
    if tool == "hand_axe":
        return [("handle", handle, "tool_handle"),
                ("binding", Shape().rect(9, 5, 10, 6), "tool_binding"),
                ("head", Shape().poly((7, 5), (8, 1), (12, -1), (17, 2), (17, 6), (13, 10), (10, 8)), "small_axe_head")]
    if tool == "broad_axe":
        return [("handle", tough, "tough_handle"),
                ("binding", Shape().rect(8, 6, 9, 7), "tool_binding"),
                ("head", Shape().ring(9, 6, 3, 8.5, -150, 30).cut(Shape().disc(9, 6, 3)), "broad_axe_head"),
                ("plate", Shape().line(9, 6, 6, 3, 1.4), "large_plate")]
    if tool == "kama":
        return [("handle", handle, "tool_handle"),
                ("binding", Shape().rect(9, 5, 10, 6), "tool_binding"),
                ("head", Shape().ring(13, 10, 5.6, 8.6, -165, -75), "small_blade")]
    if tool == "dagger":
        return [("handle", Shape().line(2, 13, 5, 10, 1.0), "tool_handle"),
                ("head", Shape().line(5, 10, 12, 3, 1.3).line(12, 3, 14, 1, 0.8), "small_blade")]
    if tool == "sword":
        return [("handle", Shape().line(1, 14, 4, 11, 1.0), "tool_handle"),
                ("guard", Shape().line(2, 9, 6, 13, 1.1), "tool_binding"),
                ("head", Shape().line(5, 10, 13, 2, 1.4).line(13, 2, 14, 1, 0.8), "small_blade")]
    if tool == "cleaver":
        return [("handle", Shape().line(1, 14, 5, 10, 1.3), "tough_handle"),
                ("plate", Shape().line(4, 9, 11, 2, 1.0), "large_plate"),
                ("head", Shape().poly((5, 11), (12, 4), (15, 4), (15, 8), (9, 14), (5, 14)), "broad_blade")]
    if tool == "scythe":
        return [("handle", Shape().line(2, 14, 11, 3, 1.1), "tough_handle"),
                ("handle2", Shape().line(5, 9, 8, 11, 0.9), "tough_handle"),
                ("binding", Shape().rect(9, 4, 11, 6), "tough_binding"),
                ("head", Shape().ring(14, 11, 7.5, 10, -170, -95), "broad_blade")]
    if tool == "vein_hammer":
        return [("handle", tough, "tough_handle"),
                ("head", Shape().line(6, 3, 13, 10, 2.3), "hammer_head"),
                ("pick", Shape().line(6, 3, 2, 1, 1.0), "pick_head"),
                ("plate", Shape().line(12, 9, 14, 11, 2.0), "large_plate")]
    if tool == "rapier":
        return [("handle", Shape().line(1, 14, 3, 12, 1.0), "tool_handle"),
                ("guard", Shape().ring(4, 11, 1.5, 3.2, -200, 20), "hand_guard"),
                ("head", Shape().line(4, 11, 14, 1, 0.8), "small_blade")]
    if tool == "katana":
        return [("handle", Shape().line(1, 14, 4, 11, 1.1), "tough_handle"),
                ("binding", Shape().line(1, 14, 2, 13, 1.2), "tough_binding"),
                ("guard", Shape().disc(5, 10, 1.8), "wide_guard"),
                ("head", Shape().line(5, 10, 10, 4, 1.3).line(10, 4, 14, 1, 1.0), "broad_blade")]
    if tool == "frying_pan":
        return [("handle", Shape().line(1, 14, 6, 9, 1.0), "tool_handle"),
                ("head", Shape().disc(10, 6, 5.2), "pan")]
    if tool == "battlesign":
        return [("handle", Shape().line(3, 14, 8, 9, 1.0), "tool_handle"),
                ("head", Shape().poly((3, 6), (9, 0), (16, 7), (10, 13)), "sign_plate")]
    if tool in ARMOR:
        plating = ARMOR[tool]
        band = {"helmet_plating": 9, "chestplate_plating": 10, "leggings_plating": 4, "boots_plating": 9}[plating]
        return [("maille", part_shape(plating), "maille"), ("plating", part_shape(plating).cut(Shape().rect(0, band, 15, band + 1)), plating)]
    raise ValueError(tool)


TOOLS = ["pickaxe", "sledge_hammer", "mattock", "pickadze", "excavator", "hand_axe", "broad_axe", "kama", "dagger", "sword", "cleaver", "scythe",
         "vein_hammer", "rapier", "katana", "frying_pan", "battlesign", "plate_helmet", "plate_chestplate", "plate_leggings", "plate_boots"]
PARTS = ["pick_head", "small_axe_head", "small_blade", "adze_head", "hammer_head", "broad_axe_head", "broad_blade", "large_plate",
         "tool_handle", "tough_handle", "tool_binding", "tough_binding", "wide_guard", "hand_guard", "pan", "sign_plate", "helmet_plating",
         "chestplate_plating", "leggings_plating", "boots_plating", "maille"]


def parts_and_tools():
    for p in PARTS:
        m = part_shape(p).mask()
        for mat in MATERIALS:
            save(paint(m, mat, p, part_along(p)), "item", "part", p, mat + ".png")
        save(paint(m, "stone", p, part_along(p)).convert("LA").convert("RGBA"), "item", "part", p, "plain.png")
    for t in TOOLS:
        for slot, shape, part in tool_layers(t):
            m = shape.mask()
            for mat in MATERIALS:
                save(paint(m, mat, t + slot, part_along(part)), "item", "tool", t, slot + "_" + mat + ".png")


SAND = ramp("#f4ecc0", "#e6dba8", "#dbcf94", "#c8b97c", "#ab9b60", "#7a6c3e")
RED_SAND = ramp("#f0a060", "#d8874a", "#be6f36", "#a35a28", "#82441c", "#55290e")


def casts():
    for kind, pal in (("", GOLD), ("sand_", SAND), ("red_sand_", RED_SAND)):
        PAL["_cast"] = pal
        cast_set(kind, pal)
    for kind, pal in (("blank_sand_cast", SAND), ("blank_red_sand_cast", RED_SAND)):
        PAL["_cast"] = pal
        plate = Shape().rect(1, 2, 14, 13).rect(2, 1, 13, 14)
        save(paint(plate.mask(), "_cast", kind), "item", kind + ".png")


def cast_set(kind, GOLD):
    for name in ["ingot", "nugget"] + PARTS:
        plate = Shape().rect(1, 2, 14, 13).rect(2, 1, 13, 14)
        img = paint(plate.mask(), "_cast", "cast")
        px = img.load()
        if name == "ingot":
            hole = Shape().rect(4, 6, 11, 9).rect(5, 5, 10, 5).mask()
        elif name == "nugget":
            hole = Shape().rect(6, 6, 9, 9).mask()
        else:
            hole = part_shape(name).mask()
        for y in range(16):
            for x in range(16):
                if hole[y][x] and 2 <= x <= 13 and 2 <= y <= 13:
                    up = y > 0 and hole[y - 1][x]
                    left = x > 0 and hole[y][x - 1]
                    px[x, y] = GOLD[5] if not up or not left else GOLD[4]
        save(img, "item", kind + name + "_cast.png")


def ingots():
    shape = Shape().poly((2, 10), (5, 6), (14, 6), (11, 10)).rect(2, 10, 11, 11).poly((11, 10), (14, 6), (14, 8), (11, 12)).mask()
    nug = Shape().disc(6, 9, 3).disc(10, 8, 3).disc(8, 6, 2.5).mask()
    for name in ["rose_gold", "amethyst_bronze", "steel", "slimesteel", "pig_iron", "hepatizon"]:
        save(paint(shape, name, "ingot"), "item", name + "_ingot.png")
        save(paint(nug, name, "nugget"), "item", name + "_nugget.png")
        # its block: bevelled plates of it
        pal = PAL[name]
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for y in range(16):
            for x in range(16):
                lx, ly = x % 8, y % 8
                t = 0 if (lx == 0 or ly == 0) else 4 if (lx == 7 or ly == 7) else (1 if (x + y) % 9 == 0 else 2)
                px[x, y] = pal[t]
        save(img, "block", name + "_block.png")


def odds():
    # grout: a damp clump of clay, sand and gravel
    clump = Shape().disc(8, 8.5, 5.5).disc(5, 6, 3).disc(11, 7, 3).mask()
    img = paint(clump, "stone", "grout")
    px = img.load()
    r = random.Random(5)
    for _ in range(12):
        x, y = r.randint(3, 12), r.randint(3, 13)
        if px[x, y][3]:
            px[x, y] = rgb(r.choice(["#d8cc9c", "#8f8a82", "#c4b98c", "#a8acba"]))
    save(img, "item", "grout.png")
    brick = Shape().poly((2, 7), (5, 4), (15, 4), (12, 7)).rect(2, 7, 12, 11).poly((12, 7), (15, 4), (15, 8), (12, 11)).mask()
    sb = Image.new("RGBA", (16, 16))
    pm = tones(brick)
    p2 = sb.load()
    for y in range(16):
        for x in range(16):
            if pm[y][x] is not None:
                p2[x, y] = SEARED[pm[y][x]]
    save(sb, "item", "seared_brick.png")
    # the blank pattern: a sheet of wood-backed paper
    pat = Image.new("RGBA", (16, 16))
    pp = pat.load()
    for y in range(2, 14):
        for x in range(2, 14):
            edge = x in (2, 13) or y in (2, 13)
            pp[x, y] = WOOD[3] if edge else (rgb("#f2e6c4") if (x + y) % 5 else rgb("#e0d2aa"))
    for x in range(3, 13):
        pp[x, 13] = WOOD[5]
    for y in range(3, 14):
        pp[13, y] = WOOD[5]
    save(pat, "item", "blank_pattern.png")
    # the billet (greys, tinted as hot as it is)
    bil = Shape().rect(3, 6, 12, 9).rect(4, 5, 11, 10).mask()
    save(paint(bil, "iron", "billet").convert("LA").convert("RGBA"), "item", "billet.png")
    # tongs: two long arms crossed at a pin, open jaws at the top right
    for name, mat in (("wooden_tongs", "wood"), ("iron_tongs", "iron")):
        t = Shape().line(1, 14, 9, 6, 0.75).line(3, 14, 9, 8, 0.75).line(9, 6, 13, 2, 0.75).line(9, 8, 14, 4, 0.75).disc(8.5, 7.5, 1.2)
        save(paint(t.mask(), mat, name), "item", name + ".png")
    piece = Shape().rect(12, 1, 14, 3).mask()
    save(paint(piece, "iron", "piece").convert("LA").convert("RGBA"), "item", "tongs_piece.png")
    # smithing hammers: a short handle, a heavy head
    for name, mat in (("stone_smithing_hammer", "stone"), ("iron_smithing_hammer", "iron"), ("steel_smithing_hammer", "steel")):
        img = paint(Shape().line(2, 13, 9, 6, 1.0).mask(), "wood", name)
        img.alpha_composite(paint(Shape().line(6, 3, 12, 9, 2.2).mask(), mat, name + "h"))
        save(img, "item", name + ".png")


def buckets():
    """A bucket of each molten metal (a bucket drawn here, its metal glowing in it)."""
    body = Shape().poly((3, 5), (13, 5), (12, 14), (4, 14)).ring(8, 6, 4, 5.2, -180, 0).mask()
    from_molten = molten_colours()
    for name, c in from_molten.items():
        img = paint(body, "iron", "bucket")
        px = img.load()
        for x in range(4, 13):
            px[x, 5] = shade(c, 1.25)
            px[x, 6] = c
        for x in range(5, 12):
            px[x, 7] = shade(c, 0.8)
        save(img, "item", "molten_" + name + "_bucket.png")


def molten_colours():
    return {"iron": rgb("#e8642c"), "gold": rgb("#f6c93a"), "copper": rgb("#d8683e"), "netherite": rgb("#5a4a4a"),
            "rose_gold": rgb("#f59a86"), "amethyst_bronze": rgb("#b57ad6"), "steel": rgb("#a7b4bf"), "slimesteel": rgb("#4fd3c3"),
            "pig_iron": rgb("#e89a9a"), "hepatizon": rgb("#4e4f86"), "amethyst": rgb("#a77be0"), "slime": rgb("#75c25a"),
            "coal": rgb("#3a3430"), "debris": rgb("#6e4a3e"), "clay": rgb("#a4a8b8"), "blood": rgb("#8e1414"),
            "obsidian": rgb("#2e2244"), "quartz": rgb("#ede6dc"),
            **{k: rgb(v) for k, v in COMPAT.items()}}


def molten():
    """Each molten metal's surface: churning blobs, brighter where it is hottest; still, and flowing down."""
    for name, c in molten_colours().items():
        hot = mix(c, rgb("#fff4d0"), 0.55)
        deep = shade(c, 0.45)
        pal = [deep, shade(c, 0.7), c, mix(c, hot, 0.5), hot]
        for kind, size, step in (("still", 16, 0), ("flow", 32, 2)):
            frames = 16
            img = Image.new("RGBA", (size, size * frames))
            px = img.load()
            for f in range(frames):
                tt = 2 * math.pi * f / frames
                for y in range(size):
                    for x in range(size):
                        yy = y - step * f
                        v = (math.sin(2 * math.pi * x / size * 2 + tt) + math.sin(2 * math.pi * yy / size * 2 - tt * 0.5 + 1.3)
                             + math.sin(2 * math.pi * (x + yy) / size + tt * 1.0 + 0.7) * 0.8 + math.sin(2 * math.pi * (x - yy) / size * 3 + tt) * 0.4)
                        k = int(max(0, min(4, (v + 3.2) / 6.4 * 5)))
                        px[x, y + f * size] = pal[k]
            save(img, "block", "molten_%s_%s.png" % (name, kind))
            meta("block", "molten_%s_%s.png" % (name, kind), frametime=3)


# ---- blocks

def bricks(tones_, seed, mortar=5, rows=4):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    r = random.Random(seed)
    h = 16 // rows
    for y in range(16):
        for x in range(16):
            row = y // h
            off = 0 if row % 2 == 0 else 4
            if y % h == h - 1 or (x + off) % 8 == 7:
                px[x, y] = tones_[mortar]
            else:
                edge = y % h == 0 or (x + off) % 8 == 0
                t = 1 if edge else r.choice((2, 2, 3, 3, 4))
                px[x, y] = tones_[t]
    return img


def seared_blocks():
    save(bricks(SEARED, 31), "block", "seared_bricks.png")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    r = random.Random(32)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = SEARED[4] if edge else SEARED[r.choice((1, 2, 2, 2, 3))]
            if not edge and (x == 1 or y == 1):
                px[x, y] = SEARED[0]
    save(img, "block", "seared_stone.png")
    # seared cobblestone: rounded lumps
    img = Image.new("RGBA", (16, 16), SEARED[5])
    px = img.load()
    r = random.Random(33)
    for cx, cy, rad in ((4, 4, 3.4), (11, 3, 3.0), (3, 11, 3.2), (9, 9, 3.6), (14, 12, 2.6), (7, 14, 2.4), (14, 7, 2.2)):
        for y in range(16):
            for x in range(16):
                for ox in (-16, 0, 16):
                    for oy in (-16, 0, 16):
                        d = math.hypot(x + 0.5 - cx - ox, y + 0.5 - cy - oy)
                        if d < rad:
                            px[x, y] = SEARED[1] if d < rad * 0.45 else SEARED[2] if d < rad * 0.8 else SEARED[3]
    save(img, "block", "seared_cobble.png")
    # the controller: a grate before the hollow (glowing, lit), in an iron frame
    for lit in (False, True):
        img = bricks(SEARED, 31).copy()
        px = img.load()
        for y in range(2, 14):
            for x in range(2, 14):
                frame = x in (2, 13) or y in (2, 13)
                bar = x % 3 == 1
                if frame:
                    px[x, y] = IRON[3] if (x == 2 or y == 2) else IRON[4]
                elif bar:
                    px[x, y] = IRON[4]
                else:
                    px[x, y] = LAVA[min(5, (13 - y) // 2)] if lit else rgb("#131416")
        for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
            px[x, y] = IRON[1]
        save(img, "block", "smeltery_controller_front" + ("_lit" if lit else "") + ".png")
    # the tank's glass: a seared frame, clear in the middle (drawn in cutout)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x < 2 or x > 13 or y < 2 or y > 13:
                px[x, y] = SEARED[1] if (x == 0 or y == 0) else SEARED[4] if (x == 15 or y == 15) else SEARED[2]
            elif (x - y) in (5, 6) or (x - y) in (-3,):
                px[x, y] = (230, 240, 250, 110)
    save(img, "block", "seared_glass.png")
    # the drain: a round mouth in an iron collar
    img = bricks(SEARED, 31).copy()
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 3.6:
                px[x, y] = rgb("#0e0f11")
            elif d < 5.4:
                px[x, y] = IRON[3] if (x + y) < 15 else IRON[4]
            elif d < 6.2:
                px[x, y] = SEARED[5]
    save(img, "block", "seared_drain_front.png")


def tables():
    # the casting table's top: a square well in seared stone, a gutter round it
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if 3 <= x <= 12 and 3 <= y <= 12:
                px[x, y] = SEARED[5] if (x == 3 or y == 3) else SEARED[4]
            elif x in (0, 15) or y in (0, 15):
                px[x, y] = SEARED[3]
            else:
                px[x, y] = SEARED[1] if (x == 1 or y == 1) else SEARED[2]
    save(img, "block", "casting_table_top.png")
    r = random.Random(50)

    def planks():
        im = Image.new("RGBA", (16, 16))
        p = im.load()
        for y in range(16):
            for x in range(16):
                p[x, y] = WOOD[5] if y % 4 == 3 else WOOD[r.choice((1, 2, 2, 3))]
        return im

    # the part builder: planks, a pattern pinned on, chalk lines
    img = planks()
    px = img.load()
    for y in range(3, 12):
        for x in range(4, 13):
            px[x, y] = rgb("#efe6cc") if (x + y) % 5 else rgb("#d9cfae")
    for x, y in ((4, 3), (12, 3), (4, 11), (12, 11)):
        px[x, y] = IRON[2]
    sm = part_shape("pick_head").mask()
    for y in range(16):
        for x in range(16):
            if sm[y][x] and 5 <= x <= 11 and 4 <= y <= 10:
                px[x, y] = rgb("#3b5a8a")
    save(img, "block", "part_builder_top.png")
    # the tool station: planks, a cloth with a tool's outline
    img = planks()
    px = img.load()
    for y in range(2, 14):
        for x in range(2, 14):
            px[x, y] = rgb("#5a3e6e") if (x + y) % 7 else rgb("#4e3560")
    for slot, shape, part in tool_layers("pickaxe"):
        m = shape.mask()
        for y in range(16):
            for x in range(16):
                if m[y][x] and 2 <= x <= 13 and 2 <= y <= 13:
                    px[x, y] = rgb("#c8b8d8")
    save(img, "block", "tool_station_top.png")
    # the tool forge: seared stone, iron plates at its corners, an outline in brass
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = SEARED[r.choice((1, 2, 2, 3))]
            if (x < 4 or x > 11) and (y < 4 or y > 11):
                px[x, y] = IRON[2] if (x in (0, 12) or y in (0, 12)) else IRON[3]
    for slot, shape, part in tool_layers("sledge_hammer"):
        m = shape.mask()
        for y in range(16):
            for x in range(16):
                if m[y][x] and 3 <= x <= 12 and 3 <= y <= 12:
                    px[x, y] = GOLD[3]
    save(img, "block", "tool_forge_top.png")


def forge():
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


def decor():
    """The smeltery's finer stonework: pavers, tiles, fancy bricks, triangle bricks."""
    r = random.Random(80)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            lx, ly = x % 8, y % 8
            px[x, y] = SEARED[5] if (lx == 7 or ly == 7) else SEARED[1] if (lx == 0 or ly == 0) else SEARED[r.choice((2, 2, 3))]
    save(img, "block", "seared_paver.png")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            lx, ly = x % 4, y % 4
            px[x, y] = SEARED[5] if (lx == 3 or ly == 3) else SEARED[1] if (lx == 0 and ly == 0) else SEARED[2 + ((x // 4 + y // 4) % 2)]
    save(img, "block", "seared_tiles.png")
    img = bricks(SEARED, 81, rows=2).copy()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = SEARED[0] if (x == 0 or y == 0) else SEARED[5]
    save(img, "block", "seared_fancy_bricks.png")
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            lx, ly = x % 8, y % 8
            up = (lx + ly) < 8
            edge = (lx + ly) in (7, 8) or lx == 0 or ly == 0
            px[x, y] = SEARED[5] if edge else SEARED[2 if up else 3]
    save(img, "block", "seared_triangle_bricks.png")


def equipment():
    """Plate armour as worn, in each material: plates over maille, on the game's armour layout (64 by 32)."""
    for mat in PAL:
        if mat.startswith("_"):
            continue
        pal = PAL[mat]
        for layer in ("humanoid", "humanoid_leggings"):
            img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
            px = img.load()
            r = random.Random(zlib.crc32((mat + layer).encode()))

            def fill(x0, y0, w, h, plate=True):
                for y in range(y0, y0 + h):
                    for x in range(x0, x0 + w):
                        lx, ly = x - x0, y - y0
                        if not plate:
                            px[x, y] = PAL["iron"][3] if (x + y) % 2 else PAL["iron"][4]
                            continue
                        edge = lx == 0 or ly == 0
                        dark = lx == w - 1 or ly == h - 1
                        t = 1 if edge else 4 if dark else (2 if r.random() < 0.8 else 3)
                        if (lx, ly) in ((1, 1), (w - 2, 1)) and w > 3 and h > 3:
                            t = 0
                        px[x, y] = pal[t]

            if layer == "humanoid":
                # head: its six faces (top, sides) as the game lays them out
                for (x0, y0, w, h) in ((8, 0, 8, 8), (16, 0, 8, 8), (0, 8, 8, 8), (8, 8, 8, 8), (16, 8, 8, 8), (24, 8, 8, 8)):
                    fill(x0, y0, w, h)
                # a visor slit in front
                for x in range(9, 15):
                    px[x, 12] = pal[5]
                # body and arms
                for (x0, y0, w, h) in ((20, 16, 8, 4), (28, 16, 8, 4), (16, 20, 4, 12), (20, 20, 8, 12), (28, 20, 4, 12), (32, 20, 8, 12),
                                       (44, 16, 4, 4), (48, 16, 4, 4), (40, 20, 4, 12), (44, 20, 4, 12), (48, 20, 4, 12), (52, 20, 4, 12)):
                    fill(x0, y0, w, h)
                # maille showing at the waist and elbows
                for (x0, y0, w, h) in ((20, 29, 8, 3), (32, 29, 8, 3), (40, 27, 16, 2)):
                    fill(x0, y0, w, h, plate=False)
                # boots (the leg part of this layer)
                for (x0, y0, w, h) in ((4, 16, 4, 4), (8, 16, 4, 4), (0, 26, 4, 6), (4, 26, 4, 6), (8, 26, 4, 6), (12, 26, 4, 6)):
                    fill(x0, y0, w, h)
            else:
                # leggings: belt, and the legs
                for (x0, y0, w, h) in ((20, 16, 8, 4), (28, 16, 8, 4), (16, 20, 4, 12), (20, 20, 8, 5), (28, 20, 4, 12), (32, 20, 8, 5),
                                       (4, 16, 4, 4), (8, 16, 4, 4), (0, 20, 4, 9), (4, 20, 4, 9), (8, 20, 4, 9), (12, 20, 4, 9)):
                    fill(x0, y0, w, h)
                for (x0, y0, w, h) in ((0, 27, 16, 2),):
                    fill(x0, y0, w, h, plate=False)
            save(img, "entity", "equipment", layer, "plate_" + mat + ".png")


if __name__ == "__main__":
    # (what is drawn afresh: old single-texture parts and tools go)
    for old in ("pick_head", "axe_head", "shovel_head", "sword_blade", "hammer_head", "tool_handle", "tool_binding", "sword_guard",
                "axe_head_cast", "shovel_head_cast", "sword_blade_cast", "sword_guard_cast"):
        p = os.path.join(ROOT, "item", old + ".png")
        if os.path.exists(p):
            os.remove(p)
    for f in ("hammer", "hatchet", "pickaxe", "shovel", "sword"):
        for layer in ("handle", "head", "extra"):
            p = os.path.join(ROOT, "item", "tool", "%s_%s.png" % (f, layer))
            if os.path.exists(p):
                os.remove(p)
    for level in range(5):
        p = os.path.join(ROOT, "block", "seared_tank_%d.png" % level)
        if os.path.exists(p):
            os.remove(p)
    parts_and_tools()
    casts()
    ingots()
    odds()
    buckets()
    molten()
    seared_blocks()
    tables()
    forge()
    decor()
    equipment()
    print("drawn")
