#!/usr/bin/env python3
"""The forge's art, drawn in Minecraft's own manner: the mythic forms (glaive, warhammer, arcane staff) in each of the five
metals as 16x16 tool sprites laid diagonally as vanilla tools are, with a dark outline and light from the upper left; the
billet in each metal, glowing hot and dimming as it cools, and hammered to a blank once shaped; the smith's hammer.
The metals use the palettes of vanilla's own tools of that metal, so they read as iron, copper, gold, diamond and
netherite at a glance. Writes textures, item models and item definitions into the mod's assets."""
import json
import math
import os
import sys
from PIL import Image

# outline, dark, mid, light, lighter, highlight (from vanilla's tools of each metal)
METALS = {
    "iron": ["#181818", "#444444", "#6b6b6b", "#969696", "#d8d8d8", "#ffffff"],
    "copper": ["#421c11", "#5f2c1c", "#803921", "#9c4e31", "#fc9982", "#fdd4cb"],
    "golden": ["#3f2e0e", "#825d16", "#dc9613", "#e9b115", "#fdff76", "#ffffff"],
    "diamond": ["#082520", "#0e3f36", "#156355", "#1e8a77", "#33ebcb", "#a4fdf0"],
    "netherite": ["#1a0d10", "#3b2730", "#4f3c3e", "#6b5c66", "#8a7a86", "#b3a3ae"],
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

    def put(self, x, y, part):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = part

    def shaft(self, a, b, part="w", thick=True):
        for x, y in line(a, b):
            self.put(x, y, part)
            if thick:
                self.put(x + 1, y, part)

    def draw(self, metal):
        pal = [rgb(c) for c in METALS[metal]]
        wood = [rgb(c) for c in WOOD]
        grip = [rgb(c) for c in GRIP]
        gem = [rgb(c) for c in GEM]
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        filled = set(self.px)
        for (x, y), part in self.px.items():
            # lit from the upper left, as vanilla's items: a light line along the edges that face it, white only where
            # two lit edges meet (a glint), a flat body tone, a shadow band and a dark line along the far edges
            ul = (x - 1, y) not in filled or (x, y - 1) not in filled
            dr = (x + 1, y) not in filled or (x, y + 1) not in filled
            glint = (x - 1, y) not in filled and (x, y - 1) not in filled
            near_dr = any(n not in filled for n in ((x + 2, y), (x, y + 2), (x + 1, y + 1)))
            if part == "m":
                c = (pal[5] if glint else pal[4]) if ul and not dr else pal[1] if dr and not ul else pal[3] if ul else pal[2] if near_dr else pal[3]
            elif part == "w":
                c = wood[3] if ul and not dr else wood[1] if dr else wood[2]
            elif part == "k":
                c = grip[2] if (x + y) % 2 == 0 else grip[1]
            else:
                c = gem[4] if glint else gem[3] if ul and not dr else gem[1] if dr else gem[2]
            img.putpixel((x, y), c)
        # the outline: every empty pixel beside a filled one, dark as the part it bounds
        for x in range(16):
            for y in range(16):
                if (x, y) in filled:
                    continue
                near = [self.px[n] for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if n in self.px]
                if near:
                    part = "m" if "m" in near else "g" if "g" in near else "k" if "k" in near else "w"
                    img.putpixel((x, y), {"m": pal[0], "w": wood[0], "k": grip[0], "g": gem[0]}[part])
        return img


def glaive():
    """A long pole and a single-edged blade: its cutting edge bellied out on the upper left, its back straight with a
    spike where it meets the pole, a collar, a point."""
    s = Sprite()
    s.shaft((1, 14), (7, 8), thick=False)
    for x, y in ((0, 15), (1, 15), (0, 14)):
        s.put(x, y, "m")
    for x, y in ((7, 7), (8, 7), (8, 8), (7, 6)):
        s.put(x, y, "m")
    for x in range(16):
        for y in range(16):
            u = ((x - 8) - (y - 7)) / math.sqrt(2)
            v = (-(x - 8) - (y - 7)) / math.sqrt(2)
            if 0.6 <= u <= 9.4:
                t = u / 9.4
                edge = 0.5 + 2.1 * math.sin(math.pi * min(1.0, t * 1.15)) ** 0.7 if t < 0.87 else 0.5 * (1 - t) / 0.13
                if -0.75 <= v <= edge:
                    s.put(x, y, "m")
    # the back spike, off the straight back near the collar
    for x, y in ((10, 8), (11, 9)):
        s.put(x, y, "m")
    return s


def head(s, cx, cy, back, front, thick, beak=0.0, spike=0.0):
    """A hammer's head across the top of its haft (the haft runs to the upper right, so the head lies along the other
    diagonal): from {@code back} (upper left) to {@code front} (lower right) of its centre, {@code thick} through. A
    beak tapers its back end to a point over the last {@code beak} pixels; a spike rises {@code spike} from its top."""
    r2 = math.sqrt(2)
    for x in range(16):
        for y in range(16):
            u = ((x - cx) + (y - cy)) / r2
            v = ((x - cx) - (y - cy)) / r2
            if -back <= u <= front:
                t = thick / 2
                if beak and u < -back + beak:
                    t *= max(0.0, (u + back) / beak) ** 0.8
                if abs(v) <= t:
                    s.put(x, y, "m")
            if spike and abs(u) <= 0.75 and thick / 2 <= v <= thick / 2 + spike:
                s.put(x, y, "m")


def warhammer():
    """A war hammer: a long haft with a grip; across its top a heavy head, a flat striking face to the lower right, a beak
    tapering to a point at the upper left, a short spike on top."""
    s = Sprite()
    s.shaft((1, 14), (8, 7))
    for x, y in line((1, 14), (3, 12)):
        s.put(x, y, "k")
        s.put(x + 1, y, "k")
    s.put(0, 15, "m")
    head(s, 9.8, 5.2, back=6.4, front=4.0, thick=4.4, beak=4.0, spike=2.2)
    return s


def arcane_staff():
    """A staff of two-tone wood with a metal cap and collar, ending in metal prongs curled round an amethyst like a
    crescent, open toward the tip: the prongs in the row's metal, so iron, gold or netherite read at a glance."""
    s = Sprite()
    s.shaft((1, 14), (8, 7), thick=False)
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
    """The smith's hammer: a tool, not a weapon: a short handle and a compact head of iron square across it, a flat face
    and a narrower peen."""
    s = Sprite()
    s.shaft((3, 13), (8, 8))
    s.put(2, 14, "w")
    s.put(3, 14, "w")
    head(s, 9.6, 6.4, back=4.4, front=3.4, thick=3.8, beak=1.6)
    return s


def aegis(metal):
    """The aegis, face on: a heater shield of oak planks in a broad rim of the metal, riveted, a band down its middle
    and a boss at its heart, so the metal is near half of it and iron, gold or netherite read at a glance."""
    def inside(x, y):
        if not 1 <= y <= 14:
            return False
        hw = 6.5 if y <= 7 else 6.5 * (1 - ((y - 7) / 8.0) ** 1.5)
        return abs(x - 7.5) <= hw
    s = Sprite()
    for x in range(16):
        for y in range(16):
            if not inside(x, y):
                continue
            rim = any(not inside(x + dx, y + dy) for dx in (-2, -1, 0, 1, 2) for dy in (-2, -1, 0, 1, 2) if abs(dx) + abs(dy) <= 2)
            band = x in (7, 8)
            boss = math.hypot(x - 7.5, y - 6.5) <= 2.2
            s.put(x, y, "m" if rim or band or boss else "w")
    img = s.draw(metal)
    pal = [rgb(c) for c in METALS[metal]]
    wood = [rgb(c) for c in WOOD]
    # the planks' seams, and rivets on the rim
    for x, y in s.px:
        if s.px[(x, y)] == "w" and x in (4, 11):
            img.putpixel((x, y), wood[1])
    for x, y in ((3, 2), (12, 2), (2, 7), (13, 7), (5, 12), (10, 12)):
        if (x, y) in s.px:
            img.putpixel((x, y), pal[5])
    return img


def heat(stage, x, y, flakes):
    """The colour of hot metal at (x, y) of a face: brightest in its core, orange in its body, dull red at its edges and
    corners (which lose heat first), a few dark flakes of scale."""
    ramps = {
        "hot": [(255, 246, 196), (255, 214, 104), (255, 160, 48), (232, 98, 26), (160, 46, 20)],
        "warm": [(242, 132, 58), (214, 92, 40), (176, 62, 30), (138, 42, 26), (96, 30, 24)],
        "shaped": [(255, 200, 92), (255, 160, 52), (228, 104, 30), (186, 60, 22), (120, 36, 20)],
    }[stage]
    d = max(abs(x - 7.5) / 8.0, abs(y - 7.5) / 8.0) * 0.6 + math.hypot((x - 7.5) / 8.0, (y - 7.5) / 8.0) * 0.4
    k = 0 if d < 0.28 else 1 if d < 0.5 else 2 if d < 0.72 else 3 if d < 0.92 else 4
    c = ramps[k]
    if (x, y) in flakes:
        c = (52, 30, 26) if stage != "hot" else (70, 36, 24)
    return c


FLAKES = {
    "hot": {(1, 4), (2, 4), (1, 5), (13, 12), (14, 12), (14, 11), (6, 14), (7, 14)},
    "warm": {(1, 4), (2, 4), (1, 5), (2, 5), (13, 12), (14, 12), (14, 11), (6, 14), (7, 14), (8, 13), (11, 1), (12, 1),
             (12, 2), (3, 10), (4, 10)},
    "shaped": {(1, 4), (2, 4), (13, 12), (14, 12), (14, 11), (6, 14), (7, 14), (11, 1), (12, 1), (3, 10)},
}


def billet(metal, stage):
    """A billet's faces. Cold: its metal, smooth, a few hammer facets (the model's shading lights its top). Hot, warm,
    shaped: its heat."""
    img = Image.new("RGBA", (16, 16))
    if stage in FLAKES:
        for x in range(16):
            for y in range(16):
                c = heat(stage, x, y, FLAKES[stage])
                # hammer facets on the shaped blank: flat strokes across it, a shade apart
                if stage == "shaped" and (x + y) in (9, 15, 21) and 2 <= x <= 13:
                    c = tuple(max(0, v - 26) for v in c)
                img.putpixel((x, y), c + (255,))
        return img
    p = [rgb(c)[:3] for c in METALS[metal]]
    strokes = {(3, 4), (4, 4), (5, 4), (9, 9), (10, 9), (11, 9), (6, 12), (7, 12)}
    shine = {(4, 3), (5, 3), (10, 8), (11, 8)}
    for x in range(16):
        for y in range(16):
            k = 2 if y in (0, 15) or x in (0, 15) else 3
            k = 2 if (x, y) in strokes else 4 if (x, y) in shine else k
            img.putpixel((x, y), p[k] + (255,))
    return img


def bar_model(texture, shaped, glow):
    """A billet's shape: a thick bar; or once shaped a long, flat, hammered blank with a point at one end and a tang at
    the other. In a frame it sits at a three-quarter view, as in the inventory, so it reads as a bar."""
    if shaped:
        elements = [{"from": [2, 6.5, 5], "to": [12, 8.5, 11]}, {"from": [0, 6.75, 6.5], "to": [2, 8.25, 9.5]},
                    {"from": [12, 7, 6.5], "to": [16, 8, 9.5]}]
    else:
        elements = [{"from": [2, 5, 4], "to": [14, 10, 12]}]
    for e in elements:
        e["faces"] = {f: {"texture": "#metal"} for f in ("up", "down", "north", "south", "east", "west")}
        if glow:
            e["light_emission"] = glow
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
        billet(metal, "cold").save(tex + "/billet_" + metal + ".png")
        write(out + "/models/item/billet_" + metal + ".json", bar_model("wildminds:item/forge/billet_" + metal, False, 0))
        write(out + "/models/item/shaped_billet_" + metal + ".json", bar_model("wildminds:item/forge/billet_" + metal, True, 0))
        item("billet_" + metal, "billet_" + metal)
        item("shaped_billet_" + metal, "shaped_billet_" + metal)
    # the heat: hot glows brightest; once shaped it has begun to cool (hammer facets, more scale); warm is dimming
    for stage in ("hot", "warm", "shaped"):
        billet("iron", stage).save(tex + "/billet_" + stage + ".png")
    for stage, glow, shaped_tex in (("hot", 15, "shaped"), ("warm", 8, "warm")):
        write(out + "/models/item/" + stage + "_billet.json", bar_model("wildminds:item/forge/billet_" + stage, False, glow))
        write(out + "/models/item/" + stage + "_shaped_billet.json", bar_model("wildminds:item/forge/billet_" + shaped_tex, True, glow))
        item(stage + "_billet", stage + "_billet")
        item(stage + "_shaped_billet", stage + "_shaped_billet")
    # (the old ids, for billets already in worlds: iron's look)
    write(out + "/models/item/billet.json", bar_model("wildminds:item/forge/billet_iron", False, 0))
    write(out + "/models/item/shaped_billet.json", bar_model("wildminds:item/forge/billet_iron", True, 0))


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/wildminds")
    main(out)
