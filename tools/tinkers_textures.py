#!/usr/bin/env python3
"""Makes Wild Minds' smithing textures from Tinkers' Construct's own art (Tinkers' Construct 1.20.1, by SlimeKnights;
its code and textures are under the MIT licence: see LICENSE_tconstruct.txt beside the textures).

Tinkers' Construct draws each tool part in greys and gives each material a palette (grey to colour) and fallbacks (which
variant of a sprite suits it: wood, stick, rock, bone, metal, crystal...); it colours the parts as the game runs. This
does the same ahead of time: every part and every tool layer, in every material Wild Minds has, written where Wild Minds'
item models look for them. It also takes Tinkers' casts, alloy ingots, nuggets and blocks, seared blocks, the smeltery's
controller, drain, tank and casting blocks, the tables' tops, its molten fluids (tinted), its bucket, and its plate armour
as worn.

Run from the wildminds folder, with a checkout of Tinkers' Construct (the 1.20.1 branch; only its assets are read):
   python3 tools/tinkers_textures.py /path/to/TinkersConstruct
"""
import json
import os
import shutil
import sys
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures")
TC = sys.argv[1] if len(sys.argv) > 1 else "/tmp/claude-0/tc/tcon"
TEX = os.path.join(TC, "src", "main", "resources", "assets", "tconstruct", "textures")
MATS = os.path.join(TC, "src", "generated", "resources", "assets", "tconstruct", "tinkering", "materials")


def hexc(s):
    s = s.lstrip("#")
    if len(s) == 8:
        return (int(s[2:4], 16), int(s[4:6], 16), int(s[6:8], 16), int(s[0:2], 16))
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


def tex(path):
    """A Tinkers' texture by its id ("tconstruct:item/tool/pickaxe/head"), or None."""
    p = os.path.join(TEX, path.split(":", 1)[-1] + ".png")
    return Image.open(p).convert("RGBA") if os.path.exists(p) else None


def save(img, *path):
    p = os.path.join(OUT, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


# ---- materials: Wild Minds' to Tinkers' (its palette and fallbacks), or a palette of our own where it has none

TC_OF = {"wood": "wood", "stone": "rock/stone", "flint": "flint", "bone": "bone", "cactus": "cactus", "paper": "paper", "prismarine": "prismarine",
         "end_stone": "whitestone/end", "blaze": "blaze", "copper": "copper", "iron": "iron", "gold": "gold", "obsidian": "obsidian",
         "rose_gold": "rose_gold", "amethyst_bronze": "amethyst_bronze", "steel": "steel", "slimesteel": "slimesteel", "pig_iron": "pig_iron",
         "hepatizon": "hepatizon", "tin": "whitestone/tin", "silver": "silver", "lead": "lead", "aluminum": "whitestone/aluminum",
         "zinc": "whitestone/zinc", "osmium": "osmium", "cobalt": "cobalt", "bronze": "bronze", "electrum": "electrum", "invar": "invar",
         "constantan": "constantan"}
# (Tinkers' has none of these: a palette made from Wild Minds' own colour, a metal's or a rock's)
OWN = {"netherite": ("4D4040", ["metal"]), "nickel": ("C9C49A", ["metal"]), "platinum": ("B4E0F0", ["metal"]), "uranium": ("6AC04A", ["metal"]),
       "brass": ("E6C25A", ["metal"]), "netherrack": ("8A3232", ["rock"])}
MATERIALS = ["wood", "stone", "flint", "bone", "cactus", "paper", "prismarine", "end_stone", "netherrack", "blaze", "copper", "iron", "gold",
             "obsidian", "rose_gold", "amethyst_bronze", "steel", "slimesteel", "pig_iron", "hepatizon", "netherite", "tin", "silver", "lead",
             "nickel", "aluminum", "zinc", "platinum", "osmium", "uranium", "cobalt", "bronze", "brass", "electrum", "invar", "constantan"]


def load(path):
    p = os.path.join(MATS, path + ".json")
    d = json.load(open(p))
    if "parent" in d and "generator" not in d:
        base = load(d["parent"].split(":", 1)[-1])
        return base
    return d


class Mapping:
    """Grey to colour (or to a sprite, tinted), between the palette's points."""

    def __init__(self, palette, sprite_type=False):
        self.points = []
        for k, v in sorted(palette.items(), key=lambda kv: int(kv[0])):
            if isinstance(v, str) and ":" in v:
                self.points.append((int(k), (255, 255, 255, 255), tex(v)))
            elif isinstance(v, dict):
                self.points.append((int(k), hexc(v.get("color", "FFFFFFFF")), tex(v["path"]) if "path" in v else None))
            else:
                self.points.append((int(k), hexc(v), None))

    def colour(self, g, x, y):
        pts = self.points
        if g <= pts[0][0]:
            return self.at(pts[0], x, y)
        for i in range(1, len(pts)):
            if g <= pts[i][0]:
                a, b = pts[i - 1], pts[i]
                t = (g - a[0]) / max(1, b[0] - a[0])
                ca, cb = self.at(a, x, y), self.at(b, x, y)
                return tuple(int(round(ca[j] * (1 - t) + cb[j] * t)) for j in range(4))
        return self.at(pts[-1], x, y)

    @staticmethod
    def at(p, x, y):
        _, c, sprite = p
        if sprite is None:
            return c
        s = sprite.getpixel((x % sprite.width, y % sprite.height))
        return tuple(int(s[j] * c[j] / 255) for j in range(4))


def own_palette(colour):
    c = hexc(colour)

    def f(k):
        return "FF%02X%02X%02X" % tuple(max(0, min(255, int(c[j] * k))) for j in range(3))

    def w(t):
        return "FF%02X%02X%02X" % tuple(int(c[j] * (1 - t) + 255 * t) for j in range(3))

    return {"000": "FF000000", "063": f(0.25), "102": f(0.43), "140": f(0.6), "178": f(0.78), "216": f(1.0), "255": w(0.4)}


def material(m):
    """(mapping, fallbacks) for Wild Minds' material {m}."""
    if m in OWN:
        colour, fallbacks = OWN[m]
        return Mapping(own_palette(colour)), fallbacks
    d = load(TC_OF[m])
    t = d["generator"]["transformer"]
    cm = t.get("color_mapping", t)
    return Mapping(cm["palette"]), d.get("fallbacks") or []


def recolour(img, mapping):
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    src = img.load()
    dst = out.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = src[x, y]
            if a == 0:
                continue
            grey = (r + g + b) // 3
            c = mapping.colour(grey, x, y)
            dst[x, y] = (c[0], c[1], c[2], c[3] * a // 255)
    return out


def variant(base, m, fallbacks):
    """The sprite {base} as it suits material {m}: its own variant, else its first fallback's, else the plain one."""
    tc_id = TC_OF.get(m, m).split("/")[-1]
    for v in ["tconstruct_" + tc_id] + list(fallbacks):
        t = tex(base + "_" + v)
        if t is not None:
            return t
    return tex(base)


def shift(img, dx, dy):
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, (dx, dy))
    return out


# ---- what Wild Minds' parts and tool layers are drawn from

P = "tconstruct:item/tool/"
PARTS = {"pick_head": (P + "pickaxe/head", (-2, 1)), "small_axe_head": (P + "hand_axe/head", (-2, 3)), "small_blade": (P + "parts/small_blade", (0, 0)),
         "adze_head": (P + "pickadze/adze", (-5, 1)), "hammer_head": (P + "sledge_hammer/head", (-3, 3)),
         "broad_axe_head": (P + "broad_axe/blade", (0, 3)), "broad_blade": (P + "cleaver/head", (-1, 1)), "large_plate": (P + "parts/large_plate", (0, 0)),
         "tool_handle": (P + "parts/tool_handle", (0, 0)), "tough_handle": (P + "parts/tough_handle", (0, 0)),
         "tool_binding": (P + "parts/tool_binding", (0, 0)), "tough_binding": (P + "parts/tough_binding", (0, 0)),
         "wide_guard": (P + "sword/guard", (3, -3)), "hand_guard": (P + "dagger/crossguard", (3, -3)), "pan": (P + "melting_pan/head", (-3, 3)),
         "sign_plate": (P + "battlesign/head", (-2, 2)), "helmet_plating": (P + "armor/plate/helmet/plating", (0, 2)),
         "chestplate_plating": (P + "armor/plate/chestplate/plating", (0, 0)), "leggings_plating": (P + "armor/plate/leggings/plating", (0, 1)),
         "boots_plating": (P + "armor/plate/boots/plating", (0, 0)), "maille": (P + "parts/maille", (0, 0))}
TOOLS = {
    "pickaxe": {"head": "pickaxe/head", "handle": "pickaxe/handle", "binding": "pickaxe/binding"},
    "sledge_hammer": {"head": "sledge_hammer/head", "handle": "sledge_hammer/handle", "plate1": "sledge_hammer/back", "plate2": "sledge_hammer/front"},
    "mattock": {"axe": "mattock/axe", "handle": "pickaxe/handle", "adze": "mattock/pick"},
    "pickadze": {"pick": "pickadze/pick", "handle": "pickaxe/handle", "adze": "pickadze/adze"},
    "excavator": {"head": "excavator/head", "handle": "excavator/handle", "back": "excavator/binding", "binding": "excavator/grip"},
    "hand_axe": {"head": "hand_axe/head", "handle": "pickaxe/handle", "binding": "hand_axe/binding"},
    "broad_axe": {"head": "broad_axe/blade", "handle": "broad_axe/handle", "plate": "broad_axe/back", "binding": "broad_axe/binding"},
    "kama": {"head": "kama/head", "handle": "pickaxe/handle", "binding": "kama/binding"},
    "dagger": {"head": "dagger/blade", "handle": "dagger/crossguard"},
    "sword": {"head": "sword/blade", "handle": "sword/handle", "guard": "sword/guard"},
    "cleaver": {"head": "cleaver/head", "handle": "cleaver/handle", "plate": "cleaver/guard"},
    "scythe": {"head": "scythe/head", "handle": "scythe/handle", "binding": "scythe/binding", "handle2": "scythe/accessory"},
    "vein_hammer": {"head": "vein_hammer/head", "handle": "vein_hammer/handle", "pick": "vein_hammer/grip", "plate": "vein_hammer/front"},
    "rapier": {"head": "sword/blade", "handle": "dagger/crossguard", "guard": "sword/guard"},
    "katana": {"head": "cleaver/head", "handle": "sword/handle", "guard": "sword/guard", "binding": "cleaver/shield"},
    "frying_pan": {"head": "melting_pan/head", "handle": "melting_pan/handle"},
    "battlesign": {"head": "battlesign/head", "handle": "battlesign/handle"},
    "plate_helmet": {"plating": "armor/plate/helmet/plating", "maille": "armor/plate/helmet/maille"},
    "plate_chestplate": {"plating": "armor/plate/chestplate/plating", "maille": "armor/plate/chestplate/maille"},
    "plate_leggings": {"plating": "armor/plate/leggings/plating", "maille": "armor/plate/leggings/maille"},
    "plate_boots": {"plating": "armor/plate/boots/plating", "maille": "armor/plate/boots/maille"},
}


def parts_and_tools():
    cache = {m: material(m) for m in MATERIALS}
    for part, (sprite, (dx, dy)) in PARTS.items():
        plain = tex(sprite)
        save(shift(plain, dx, dy), "item", "part", part, "plain.png")
        for m in MATERIALS:
            mapping, fallbacks = cache[m]
            save(shift(recolour(variant(sprite, m, fallbacks), mapping), dx, dy), "item", "part", part, m + ".png")
    for tool, layers in TOOLS.items():
        for slot, sprite in layers.items():
            for m in MATERIALS:
                mapping, fallbacks = cache[m]
                img = variant(P + sprite, m, fallbacks)
                if img is None:
                    raise SystemExit("no sprite " + sprite)
                save(recolour(img, mapping), "item", "tool", tool, "%s_%s.png" % (slot, m))


SHAPES = ["ingot", "nugget", "pick_head", "small_axe_head", "small_blade", "adze_head", "hammer_head", "broad_axe_head", "broad_blade", "large_plate",
          "tool_handle", "tough_handle", "tool_binding", "tough_binding", "wide_guard", "hand_guard", "pan", "sign_plate", "helmet_plating",
          "chestplate_plating", "leggings_plating", "boots_plating", "maille"]
# (shapes Tinkers' has no cast of: a cast near enough)
CAST_LIKE = {"wide_guard": "tool_binding", "hand_guard": "tool_binding", "pan": "plate", "sign_plate": "plate"}


def casts():
    for kind, folder in (("", "cast"), ("sand_", "sand_cast"), ("red_sand_", "red_sand_cast")):
        for shape in SHAPES:
            t = tex("tconstruct:item/%s/%s" % (folder, CAST_LIKE.get(shape, shape)))
            if t is None:
                t = tex("tconstruct:item/%s/blank" % folder)
            save(t, "item", kind + shape + "_cast.png")
    save(tex("tconstruct:item/sand_cast/blank"), "item", "blank_sand_cast.png")
    save(tex("tconstruct:item/red_sand_cast/blank"), "item", "blank_red_sand_cast.png")


def materials_and_blocks():
    m = "tconstruct:item/materials/"
    for ours, theirs in (("rose_gold", "rose_gold"), ("amethyst_bronze", "amethyst_bronze"), ("steel", "steel"), ("slimesteel", "slimesteel"),
                         ("pig_iron", "pigiron"), ("hepatizon", "hepatizon")):
        save(tex(m + theirs + "_ingot"), "item", ours + "_ingot.png")
        save(tex(m + theirs + "_nugget"), "item", ours + "_nugget.png")
    save(tex(m + "seared_brick"), "item", "seared_brick.png")
    save(tex(m + "pattern"), "item", "blank_pattern.png")
    save(tex("tconstruct:block/grout"), "item", "grout.png")
    s = "tconstruct:block/storage/"
    for ours, theirs in (("rose_gold", "rose_gold"), ("amethyst_bronze", "amethyst_bronze"), ("steel", "steel"), ("slimesteel", "slimesteel"),
                         ("hepatizon", "hepatizon")):
        save(tex(s + theirs), "block", ours + "_block.png")
    pig = os.path.join(TEX, "block", "storage", "pig_iron")
    first = sorted(f for f in os.listdir(pig) if f.endswith(".png"))[0]
    save(Image.open(os.path.join(pig, first)).convert("RGBA"), "block", "pig_iron_block.png")
    sm = "tconstruct:block/smeltery/"
    for ours, theirs in (("seared_bricks", "seared/bricks"), ("seared_stone", "seared/stone"), ("seared_cobble", "seared/cobble"),
                         ("seared_paver", "seared/paver"), ("seared_tiles", "seared/tile"), ("seared_fancy_bricks", "seared/fancy_bricks"),
                         ("seared_triangle_bricks", "seared/triangle_bricks"), ("seared_glass", "seared_glass"),
                         ("smeltery_controller_front", "controller/smeltery_inactive"), ("smeltery_controller_front_lit", "controller/smeltery_active"),
                         ("seared_drain_front", "io/drain_front_inactive"), ("casting_table_top", "casting/table_top"),
                         ("casting_table_side", "casting/table_side"), ("casting_table_bottom", "casting/table_bottom"),
                         ("casting_basin_top", "casting/basin_top"), ("casting_basin_side", "casting/basin_side"),
                         ("casting_basin_bottom", "casting/basin_bottom"), ("seared_tank_side", "tank/fuel_tank"), ("seared_tank_top", "tank/tank_top")):
        save(tex(sm + theirs), "block", ours + ".png")
        meta = os.path.join(TEX, "block", "smeltery", theirs + ".png.mcmeta")
        if os.path.exists(meta):
            shutil.copy(meta, os.path.join(OUT, "block", ours + ".png.mcmeta"))
        elif os.path.exists(os.path.join(OUT, "block", ours + ".png.mcmeta")):
            os.remove(os.path.join(OUT, "block", ours + ".png.mcmeta"))
    t = "tconstruct:block/table/"
    for ours, theirs in (("part_builder_top", "part_builder_top"), ("tool_station_top", "tinker_station_top"), ("table_side", "side"),
                         ("table_bottom", "bottom"), ("tool_forge_top", "tinker_station_top")):
        save(tex(t + theirs), "block", ours + ".png")


def molten():
    """Each molten metal: Tinkers' molten surface (still and flowing, animated), tinted its colour; and its bucket."""
    still = tex("tconstruct:fluid/molten/still")
    flow = tex("tconstruct:fluid/molten/flowing")
    smeta = os.path.join(TEX, "fluid", "molten", "still.png.mcmeta")
    fmeta = os.path.join(TEX, "fluid", "molten", "flowing.png.mcmeta")
    bucket = tex("tconstruct:item/potion_bucket")
    contents = tex("tconstruct:item/potion_bucket_contents")
    colours = {"iron": "E8642C", "gold": "F6C93A", "copper": "D8683E", "netherite": "5A4A4A", "rose_gold": "F59A86", "amethyst_bronze": "B57AD6",
               "steel": "A7B4BF", "slimesteel": "4FD3C3", "pig_iron": "E89A9A", "hepatizon": "4E4F86", "amethyst": "A77BE0", "slime": "75C25A",
               "coal": "3A3430", "debris": "6E4A3E", "clay": "A4A8B8", "blood": "8E1414", "obsidian": "2E2244", "quartz": "EDE6DC",
               "tin": "B8C8D0", "silver": "CFE2EC", "lead": "55577A", "nickel": "C2BC8E", "aluminum": "D0D8DC", "zinc": "AFBDA8",
               "platinum": "A8D8EC", "osmium": "96ACC2", "uranium": "62B842", "cobalt": "2A66CC", "bronze": "D0904A", "brass": "E0BA52",
               "electrum": "EEDC82", "invar": "AEB8AC", "constantan": "DC9672"}

    def tint(img, c, lift=1.15):
        out = Image.new("RGBA", img.size)
        src, dst = img.load(), out.load()
        for y in range(img.height):
            for x in range(img.width):
                r, g, b, a = src[x, y]
                grey = (r + g + b) / 3 / 255
                dst[x, y] = tuple(min(255, int(c[j] * grey * lift)) for j in range(3)) + (a,)
        return out

    for name, hx in colours.items():
        c = hexc(hx)
        save(tint(still, c), "block", "molten_%s_still.png" % name)
        save(tint(flow, c), "block", "molten_%s_flow.png" % name)
        shutil.copy(smeta, os.path.join(OUT, "block", "molten_%s_still.png.mcmeta" % name))
        shutil.copy(fmeta, os.path.join(OUT, "block", "molten_%s_flow.png.mcmeta" % name))
        b = bucket.copy()
        b.alpha_composite(tint(contents, c, 1.0))
        save(b, "item", "molten_%s_bucket.png" % name)


def armour():
    """Plate armour as worn: Tinkers' maille under its plating, the plating in each material (the maille in iron)."""
    iron, iron_fb = material("iron")
    for m in MATERIALS:
        mapping, fallbacks = material(m)
        for layer, plating, maille in (("humanoid", "plating_armor", "maille_armor"), ("humanoid_leggings", "plating_leggings", "maille_leggings")):
            base = "tconstruct:tinker_armor/plate/"
            img = recolour(variant(base + maille, "iron", iron_fb), iron)
            img.alpha_composite(recolour(variant(base + plating, m, fallbacks), mapping))
            save(img, "entity", "equipment", layer, "plate_%s.png" % m)


if __name__ == "__main__":
    shutil.copy(os.path.join(TC, "LICENSE"), os.path.join(OUT, "LICENSE_tconstruct.txt"))
    parts_and_tools()
    casts()
    materials_and_blocks()
    molten()
    armour()
    print("made from Tinkers' Construct's art")
