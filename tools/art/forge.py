#!/usr/bin/env python3
"""The forge's art, drawn in Minecraft's own manner: the mythic forms (glaive, warhammer, arcane staff, aegis) in each
of the five metals as 16x16 sprites, the tools laid diagonally as vanilla's are, outlined as vanilla's are (dark on the
lit side, darkest on the far side) and lit from the upper left; the billet in each metal, a square bar that glows from
inside when hot and dims as it cools, hammered out to a broad blank once shaped; the smith's hammer. The metals are
the colours of vanilla's own sword of each metal, so they read as iron, copper, gold, diamond and netherite at a
glance. Writes textures, item models and item definitions into the mod's assets."""
import json
import math
import os
import sys
from PIL import Image

# outline, dark, shade, mid, body, light, highlight: the colours of vanilla's own sword of each metal, taken from it in
# order of value (netherite's sword has no white: its lightest tone is its highlight)
METALS = {
    "iron": ["#181818", "#444444", "#6b6b6b", "#969696", "#bebebe", "#d8d8d8", "#ffffff"],
    "copper": ["#421c11", "#5f2c1c", "#803921", "#9c4e31", "#e3826c", "#fc9982", "#fdd4cb"],
    "golden": ["#3f2e0e", "#825d16", "#dc9613", "#e9b115", "#eaee57", "#fdff76", "#ffffff"],
    "diamond": ["#082520", "#0e3f36", "#156355", "#1e8a77", "#2bc7ac", "#33ebcb", "#a4fdf0"],
    # netherite: darker than the sword's own body, with a light lilac edge, so it reads as the top tier, not as stone
    "netherite": ["#1a0f10", "#4a2940", "#31292a", "#3b3335", "#4f4549", "#736a73", "#a394a8"],
}
WOOD = ["#281e0b", "#493615", "#684e1e", "#896727"]
GRIP = ["#1c140a", "#3a2a1c", "#5a4430"]
GEM = ["#2e1a4c", "#54317b", "#8d6acc", "#cfa0f3", "#f4e3ff"]


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def line(a, b):
    (x0, y0), (x1, y1) = a, b
    n = max(abs(x1 - x0), abs(y1 - y0))
    return [(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)) for i in range(n + 1)]


class Sprite:
    """Pixels labelled by part ('m' metal, 'w' wood, 'k' grip, 'g' gem); shaded and outlined when drawn."""

    def __init__(self):
        self.px = {}

    @staticmethod
    def rows(rows):
        """A sprite drawn on the grid: one string per row, '.' empty, a digit a metal tone set by hand ("m0" to "m6"),
        any other letter that part."""
        s = Sprite()
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c != ".":
                    s.put(x, y, "m" + c if c.isdigit() else c)
        return s

    def put(self, x, y, part):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = part

    def shaft(self, a, b, part="w"):
        """A handle one pixel wide, as vanilla's are."""
        for x, y in line(a, b):
            self.put(x, y, part)

    def band(self, s_lo, s_hi, d_lo, d_hi, part="m"):
        """Every pixel with x + y in [s_lo, s_hi] and x - y in [d_lo, d_hi]: a block laid along the diagonals, whose
        edges come out as clean 45-degree steps (a handle running to the upper right lies along x + y = constant)."""
        for x in range(16):
            for y in range(16):
                if s_lo <= x + y <= s_hi and d_lo <= x - y <= d_hi:
                    self.put(x, y, part)

    def draw(self, metal):
        pal = [rgb(c) for c in METALS[metal]]
        wood = [rgb(c) for c in WOOD]
        grip = [rgb(c) for c in GRIP]
        gem = [rgb(c) for c in GEM]
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        filled = set(self.px)
        for (x, y), part in self.px.items():
            # lit from the upper left, as vanilla's items: the metal bright (its body light grey, its lit edges lighter,
            # white where two lit edges meet), a mid tone only along its far edges
            ul = (x - 1, y) not in filled or (x, y - 1) not in filled
            dr = (x + 1, y) not in filled or (x, y + 1) not in filled
            glint = (x - 1, y) not in filled and (x, y - 1) not in filled
            if part == "m":
                c = pal[6] if glint else pal[5] if ul and not dr else pal[3] if dr and not ul else pal[4]
            elif part[0] == "m":
                # a tone set by hand ("m0" to "m6"): the hard planes of a head, lit from the upper left
                c = pal[int(part[1:])]
            elif part == "w":
                # a stick in two tones, changing every pixel or two along it, as vanilla's handles
                c = wood[3] if ((x - y) // 2) % 2 == 0 else wood[2]
            elif part == "k":
                c = grip[2] if ((x - y) // 2) % 2 == 0 else grip[1]
            else:
                c = gem[4] if glint else gem[3] if ul and not dr else gem[1] if dr and not ul else gem[2]
            img.putpixel((x, y), c)
        # the outline, as vanilla's: on the lit side of a part (above it, left of it) its dark tone, on the far side its
        # darkest
        for x in range(16):
            for y in range(16):
                if (x, y) in filled:
                    continue
                near = {n: self.px[n] for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if n in self.px}
                if not near:
                    continue
                parts = {p[0] for p in near.values()}
                part = "m" if "m" in parts else "g" if "g" in parts else "k" if "k" in parts else "w"
                lit = (x + 1, y) in near or (x, y + 1) in near
                tones = {"m": pal, "w": wood, "k": grip, "g": gem}[part]
                img.putpixel((x, y), tones[1] if lit else tones[0])
        return img


def glaive():
    """A pole, a dark collar, and a single-edged blade carrying on the pole's line and curving up to a point: its edge on
    the outside of the curve, a bright line along it; its back dark, with a small hook off it by the socket. Drawn on
    the grid by hand (digits are the metal's tones, 2 dark to 6 bright; w wood; m metal shaded by its edges)."""
    return Sprite.rows([
        "............6...",
        "...........26...",
        "...........256..",
        "..........2456..",
        ".........2456...",
        ".......234566...",
        ".......25566....",
        "........26......",
        ".......2........",
        "......w.........",
        ".....w..........",
        "....w...........",
        "...w............",
        "..w.............",
        ".m..............",
        "................",
    ])


def warhammer():
    """A war hammer: a long haft with a grip and a dark collar; across its top a head square to the haft, a square
    block with a flat face lit full on the upper left, and on the other side a beak tapering down to the lower right."""
    return Sprite.rows([
        "................",
        "................",
        "................",
        ".....665........",
        ".....643........",
        ".....5334.......",
        "........43......",
        "........235.....",
        ".......2..35....",
        "......w....24...",
        ".....w.......3..",
        "....w...........",
        "...k............",
        "..k.............",
        ".m..............",
        "................",
    ])


def arcane_staff():
    """A staff of two-tone wood with a metal cap and collar, ending in metal prongs curled round an amethyst like a
    crescent, open toward the tip: the prongs in the row's metal, so iron, gold or netherite read at a glance."""
    s = Sprite()
    s.shaft((1, 14), (8, 7))
    for x, y in line((2, 14), (8, 8)):
        s.put(x, y, "w")
    for x, y in ((0, 15), (1, 15), (0, 14), (4, 11), (5, 11), (4, 10), (5, 10)):
        s.put(x, y, "m")
    cx, cy = 11.0, 4.5
    for x in range(16):
        for y in range(16):
            d = math.hypot(x - cx, y - cy)
            ang = math.degrees(math.atan2(-(y - cy), x - cx)) % 360
            # the crescent: all round but the upper right, where its two prongs end
            if 2.0 < d <= 3.6 and not (5 <= ang <= 85):
                s.put(x, y, "m")
            elif d <= 1.5:
                s.put(x, y, "g")
    for x, y in ((8, 7), (9, 7), (8, 8)):
        s.put(x, y, "m")
    return s


def hammer():
    """The smith's hammer: a tool, not a weapon: a short handle set low in the tile, and a small head square across
    it, flat at both ends, smaller than any warhammer's."""
    s = Sprite()
    s.shaft((4, 13), (7, 10))
    s.put(4, 13, "k")
    s.put(5, 12, "k")
    s.band(13, 20, 2, 4)
    return s


def aegis(metal):
    """The aegis, face on: a heater shield of oak planks in a rim of the metal, a band of it across the top, a strap down
    its middle, a boss at its heart and rivets, so the metal is near half of it and reads at a glance. A pixel of margin
    round it, as vanilla's items have."""
    def inside(x, y):
        if not 1 <= y <= 13:
            return False
        hw = 5.0 if y <= 7 else 5.0 * (1 - ((y - 7) / 7.0) ** 1.6)
        return abs(x - 7) <= hw + 0.01
    s = Sprite()
    for x in range(16):
        for y in range(16):
            if not inside(x, y):
                continue
            rim = any(not inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            metal_px = rim or y == 4 or x == 7 or (abs(x - 7) <= 1 and abs(y - 7) <= 1)
            s.put(x, y, "m" if metal_px else "w")
    img = s.draw(metal)
    pal = [rgb(c) for c in METALS[metal]]
    wood = [rgb(c) for c in WOOD]
    for (x, y), part in s.px.items():
        if part == "w":
            # planks: a seam (dark) with a lit edge beside it, grain, and a shadow under the rim and the band
            c = wood[2]
            if x in (4, 10):
                c = wood[1]
            elif x in (5, 11) or (x, y) in ((3, 9), (9, 2), (12, 6), (6, 11), (3, 6)):
                c = wood[3]
            if (x, y - 1) in s.px and s.px[(x, y - 1)] == "m" and y in (2, 5):
                c = wood[1]
            img.putpixel((x, y), c)
    # the boss's highlight, rivets on the band and the rim
    img.putpixel((6, 6), pal[6])
    img.putpixel((8, 8), pal[3])
    for x, y in ((3, 4), (11, 4), (7, 12)):
        img.putpixel((x, y), pal[6])
    return img


# Heat, from inside: a white-yellow core, yellow, orange, then a deep red where the metal is thinnest (its ends, edges
# and corners), a deep red line round each face, never a dark one. Cooling, the metal goes back to grey steel, black
# scale flecked over it, a light top edge, and only a small dull red core still glowing.
RAMPS = {
    "hot": ["#fff6d0", "#ffd84a", "#ff9a2a", "#e0521c", "#a3260f"],
    "warm": ["#9e3220", "#6e2a22", "#4e3332"],
}
RIM = {"hot": "#8c1f0c", "warm": "#1e1f23"}
SCALE = {"hot": "#c0401a", "warm": "#141416"}
# cooling steel, dark to light
STEEL = ["#2c2e33", "#3d4047", "#4c5058", "#5e636c", "#7b808a"]

# Where each face of a billet takes its pixels from its texture (x, y, width, height). A bar: 14 long, 5 by 5 through.
BAR = {"side": (1, 0, 14, 5), "top": (1, 5, 14, 5), "end": (1, 10, 5, 5)}
# A blank, hammered out of the bar: a plate 11 long, 8 wide, 3 thick; a squared point at one end; a tang at the other.
BLANK = {"side": (0, 0, 11, 3), "top": (0, 3, 11, 8), "end": (0, 11, 8, 3),
         "point_side": (11, 0, 2, 3), "point_top": (11, 3, 2, 4), "point_end": (11, 11, 4, 3),
         "tang_side": (13, 0, 2, 1), "tang_top": (13, 3, 2, 2), "tang_end": (13, 14, 2, 1)}


def face(img, region, paint):
    """Paints one face's region of a texture: paint(u, v, w, h) for each pixel, u across, v down."""
    x0, y0, w, h = region
    for v in range(h):
        for u in range(w):
            img.putpixel((x0 + u, y0 + v), paint(u, v, w, h) + (255,))


def glow(stage, long_face, facets=False, flecks=()):
    """A painter for a face of hot or cooling metal. Hot: hottest in its middle (along its length on a long face, at its
    heart on an end), its border a deep red; hammer facets as bands a shade apart. Cooling: grey steel with a light top
    edge and black scale, the heat left only as a small dull red core."""
    ramp = [rgb(c)[:3] for c in RAMPS[stage]]
    rim, scale = rgb(RIM[stage])[:3], rgb(SCALE[stage])[:3]
    steel = [rgb(c)[:3] for c in STEEL]

    def paint(u, v, w, h):
        if u in (0, w - 1) or v in (0, h - 1):
            return rim
        if (u, v) in flecks:
            return scale
        du = abs(u - (w - 1) / 2) / max(1, (w - 1) / 2)
        dv = abs(v - (h - 1) / 2) / max(1, (h - 1) / 2)
        d = max(du * 0.95, dv * 0.6) if long_face else max(du, dv) * 0.9
        if stage == "warm":
            k = int(d * 7.5)
            if k < len(ramp):
                return ramp[k]
            if v == 1:
                return steel[4]
            return steel[1] if facets and u % 3 == 0 else steel[3] if (u + 2 * v) % 5 == 0 else steel[2]
        k = min(4, int(d * 5.2))
        if facets and u % 3 == 0:
            k = min(4, k + 1)
        return ramp[k]
    return paint


def cold(metal, facets=False, end=False, flecks=()):
    """A painter for a face of cold metal: its sword's light grey body, a lighter top edge, a mid tone at the bottom, a
    few hammer strokes; an end sawn bright, with the saw's arcs."""
    p = [rgb(c)[:3] for c in METALS[metal]]

    def paint(u, v, w, h):
        if u in (0, w - 1) or v in (0, h - 1):
            return p[1] if v == h - 1 or u == w - 1 else p[3]
        if end:
            return p[6] if (u, v) == (1, 1) else p[4] if (u + v) % 3 == 0 else p[5]
        if (u, v) in flecks:
            return p[3]
        if facets and u % 3 == 0:
            return p[3]
        return p[5] if v == 1 else p[4]
    return paint


def billet(stage, metal="iron"):
    """A billet's texture: its faces laid out as BAR says."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if stage == "cold":
        face(img, BAR["side"], cold(metal, flecks={(4, 2), (5, 2), (10, 3)}))
        face(img, BAR["top"], cold(metal, flecks={(3, 2), (9, 2), (10, 2)}))
        face(img, BAR["end"], cold(metal, end=True))
    else:
        face(img, BAR["side"], glow(stage, True, flecks={(2, 1), (11, 3)} if stage == "hot" else {(2, 1), (3, 3), (11, 3), (12, 1), (6, 3)}))
        face(img, BAR["top"], glow(stage, True, flecks={(10, 1), (3, 3)} if stage == "hot" else {(10, 1), (3, 3), (2, 2), (11, 2)}))
        face(img, BAR["end"], glow(stage, False, flecks={(1, 3)}))
    return img


def blank(stage, metal="iron"):
    """A shaped blank's texture: its faces laid out as BLANK says, the plate's top hammered in facets."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for part, region in BLANK.items():
        long_face = not part.endswith("end")
        facets = part == "top"
        if stage == "cold":
            paint = cold(metal, facets=facets, end=part == "end", flecks={(2, 1), (7, 1)} if part == "side" else ())
        else:
            paint = glow(stage, long_face, facets=facets, flecks={(2, 2), (8, 5)} if part == "top" else ())
        face(img, region, paint)
    return img


def cuboid(frm, to, regions, glow_level):
    """A model element whose six faces take their pixels from regions (side, top, end) of the texture."""
    uv = lambda r: [r[0], r[1], r[0] + r[2], r[1] + r[3]]
    e = {"from": frm, "to": to, "faces": {
        "north": {"texture": "#metal", "uv": uv(regions[0])}, "south": {"texture": "#metal", "uv": uv(regions[0])},
        "up": {"texture": "#metal", "uv": uv(regions[1])}, "down": {"texture": "#metal", "uv": uv(regions[1])},
        "east": {"texture": "#metal", "uv": uv(regions[2])}, "west": {"texture": "#metal", "uv": uv(regions[2])}}}
    if glow_level:
        # it gives its own light: full bright, and no face darker for facing away from the light
        e["light_emission"] = glow_level
        e["shade"] = False
    return e


def bar_model(texture, shaped, glow_level):
    """A billet's shape: a square bar 14 long; or once shaped a broad hammered plate with a squared point at one end and
    a tang at the other, as much metal as the bar it came from. In a frame it sits at a three-quarter view, as in the
    inventory."""
    if shaped:
        b = BLANK
        elements = [cuboid([2, 6, 4], [13, 9, 12], (b["side"], b["top"], b["end"]), glow_level),
                    cuboid([13, 6, 6], [15, 9, 10], (b["point_side"], b["point_top"], b["point_end"]), glow_level),
                    cuboid([0, 7, 7], [2, 8, 9], (b["tang_side"], b["tang_top"], b["tang_end"]), glow_level)]
    else:
        elements = [cuboid([1, 6, 6], [15, 11, 11], (BAR["side"], BAR["top"], BAR["end"]), glow_level)]
    return {
        "parent": "minecraft:block/block",
        "textures": {"metal": texture, "particle": "#metal"},
        "elements": elements,
        "display": {
            "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
            "fixed": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.45, 0.45, 0.45]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
        },
    }


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main(out):
    tex = out + "/textures/item/forge"
    os.makedirs(tex, exist_ok=True)

    def item(name, model):
        write(out + "/items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "wildminds:item/" + model}})

    for form, maker in (("glaive", glaive), ("warhammer", warhammer), ("arcane_staff", arcane_staff)):
        for metal in METALS:
            name = form + "_" + metal
            maker().draw(metal).save(tex + "/" + name + ".png")
            write(out + "/models/item/" + name + ".json", {"parent": "minecraft:item/handheld", "textures": {"layer0": "wildminds:item/forge/" + name}})
            item(name, name)
    hammer().draw("iron").save(tex + "/smiths_hammer.png")
    write(out + "/models/item/smiths_hammer.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": "wildminds:item/forge/smiths_hammer"}})
    # the aegis: its own face where it is seen as an item (the inventory, a frame, the ground, a shelf); the shield's
    # model in the hand, so it is held and blocks as a shield
    shield = {
        "type": "minecraft:condition", "property": "minecraft:using_item",
        "on_false": {"type": "minecraft:special", "base": "minecraft:item/shield", "model": {"type": "minecraft:shield"}},
        "on_true": {"type": "minecraft:special", "base": "minecraft:item/shield_blocking", "model": {"type": "minecraft:shield"}},
        "transformation": {"left_rotation": [0.0, 0.0, 0.0, 1.0], "right_rotation": [0.0, 0.0, 0.0, 1.0], "scale": [1.0, -1.0, -1.0],
                           "translation": [0.0, 0.0, 0.0]},
    }
    for metal in METALS:
        name = "aegis_" + metal
        aegis(metal).save(tex + "/" + name + ".png")
        write(out + "/models/item/" + name + ".json", {"parent": "minecraft:item/generated", "textures": {"layer0": "wildminds:item/forge/" + name}})
        write(out + "/items/" + name + ".json", {"model": {
            "type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": ["gui", "ground", "fixed", "on_shelf"], "model": {"type": "minecraft:model", "model": "wildminds:item/" + name}}],
            "fallback": shield}})
    for metal in METALS:
        billet("cold", metal).save(tex + "/billet_" + metal + ".png")
        blank("cold", metal).save(tex + "/blank_" + metal + ".png")
        write(out + "/models/item/billet_" + metal + ".json", bar_model("wildminds:item/forge/billet_" + metal, False, 0))
        write(out + "/models/item/shaped_billet_" + metal + ".json", bar_model("wildminds:item/forge/blank_" + metal, True, 0))
        item("billet_" + metal, "billet_" + metal)
        item("shaped_billet_" + metal, "shaped_billet_" + metal)
    # the heat: hot glows brightest, full bright; warm is dimming, its glow shrinking to the core
    for stage, level in (("hot", 15), ("warm", 9)):
        billet(stage).save(tex + "/billet_" + stage + ".png")
        blank(stage).save(tex + "/blank_" + stage + ".png")
        write(out + "/models/item/" + stage + "_billet.json", bar_model("wildminds:item/forge/billet_" + stage, False, level))
        write(out + "/models/item/" + stage + "_shaped_billet.json", bar_model("wildminds:item/forge/blank_" + stage, True, level))
        item(stage + "_billet", stage + "_billet")
        item(stage + "_shaped_billet", stage + "_shaped_billet")
    # (the old ids, for billets already in worlds: iron's look)
    write(out + "/models/item/billet.json", bar_model("wildminds:item/forge/billet_iron", False, 0))
    write(out + "/models/item/shaped_billet.json", bar_model("wildminds:item/forge/blank_iron", True, 0))


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/wildminds")
    main(out)
