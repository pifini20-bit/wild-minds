"""Isometric previews of builds, each block coloured from the game's own texture (its average colour)."""
import io
import json
import os
import re
import sys
import zipfile

from PIL import Image, ImageDraw

JAR = "/root/.gradle/caches/fabric-loom/26.2/minecraft-client.jar"
CACHE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "colours.json")
_tex = None
_col = None

AIRS = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void", "minecraft:barrier", "minecraft:light"}


def _load():
    global _tex, _col
    if _col is not None:
        return
    _col = json.load(open(CACHE)) if os.path.exists(CACHE) else {}
    z = zipfile.ZipFile(JAR)
    _tex = {}
    for n in z.namelist():
        m = re.fullmatch(r"assets/minecraft/textures/block/(.+)\.png", n)
        if m:
            _tex[m.group(1)] = n
    _tex["__zip"] = z


def _avg(tex):
    z = _tex["__zip"]
    im = Image.open(io.BytesIO(z.read(_tex[tex]))).convert("RGBA")
    w, h = im.size
    im = im.crop((0, 0, w, min(h, w)))
    px = [p for p in im.getdata() if p[3] > 128]
    if not px:
        return None
    return [sum(p[i] for p in px) // len(px) for i in range(3)] + [int(255 * len(px) / (w * min(h, w)))]


TINT = {"grass_block_top": (124, 189, 107), "oak_leaves": (89, 151, 50), "spruce_leaves": (97, 153, 97), "birch_leaves": (128, 167, 85),
        "jungle_leaves": (80, 160, 40), "acacia_leaves": (110, 160, 40), "dark_oak_leaves": (70, 130, 40), "mangrove_leaves": (110, 150, 50),
        "vine": (80, 140, 40), "short_grass": (110, 170, 80), "tall_grass_top": (110, 170, 80), "fern": (100, 160, 80), "lily_pad": (60, 140, 50),
        "water_still": (60, 90, 200), "azalea_leaves": (110, 150, 60)}


def _candidates(base, props):
    p = dict(props)
    out = []
    b = base
    for suf in ("_wall_hanging_sign", "_hanging_sign", "_wall_sign", "_sign"):
        if b.endswith(suf):
            w = b[: -len(suf)]
            out += [w + "_planks", "stripped_" + w + "_log"]
    if b in ("grass_block",):
        out.append("grass_block_top")
    if b.endswith("_log") or b.endswith("_wood") or b.endswith("_stem") or b.endswith("_hyphae"):
        root = b.replace("_wood", "_log").replace("_hyphae", "_stem")
        out += [root, root + "_top"]
    for suf in ("_stairs", "_slab", "_wall", "_fence_gate", "_fence", "_pressure_plate", "_button"):
        if b.endswith(suf):
            r = b[: -len(suf)]
            out += [r, r + "_planks", r + "s", r.replace("brick", "bricks"), r.replace("tile", "tiles"), r + "_block", "smooth_" + r,
                    r.replace("smooth_", "") + "_top", r.replace("_brick", "_bricks"), r + "_top", r.replace("cut_", "") + "_top", r.replace("waxed_", "")]
            if r.startswith("smooth_"):
                out.append(r[7:] + "_top")
            if r == "stone":
                out.append("stone")
            if r == "smooth_stone":
                out.append("smooth_stone")
            if r == "petrified_oak":
                out.append("oak_planks")
    if b.endswith("_door"):
        out += [b + "_bottom", b + "_top"]
    if b.endswith("_trapdoor"):
        out += [b, b[: -len("_trapdoor")] + "_planks"]
    if b.endswith("_carpet"):
        out += [b.replace("_carpet", "_wool"), b.replace("moss_carpet", "moss_block")]
    if b.endswith("_pane"):
        out += [b.replace("_pane", ""), "glass" if b == "glass_pane" else b.replace("_pane", "")]
    if b.endswith("_bed"):
        out.append(b.replace("_bed", "_wool"))
    if b.endswith("_candle"):
        out.append(b)
    if b.startswith("potted_"):
        out += ["flower_pot"]
    if b.endswith("_shelf"):
        out += [b.replace("_shelf", "_planks")]
    if "copper" in b:
        out.append(b.replace("waxed_", "").replace("_stairs", "").replace("_slab", ""))
    out += [b, b + "_top", b + "_side", b + "_front", b + "_0", b + "_stage0", b + "_stage3", b + "_stage7", b + "_still"]
    if b == "water":
        out.insert(0, "water_still")
    if b == "lava":
        out.insert(0, "lava_still")
    return out


ALIAS = {"chest": "oak_planks", "trapped_chest": "oak_planks", "ender_chest": "obsidian", "campfire": "campfire_log_lit", "chain": "iron_chain",
         "smooth_sandstone": "sandstone_top", "smooth_red_sandstone": "red_sandstone_top", "smooth_quartz": "quartz_block_bottom",
         "quartz_stairs": "quartz_block_side", "quartz_slab": "quartz_block_side", "smooth_quartz_slab": "quartz_block_bottom", "snow_block": "snow",
         "decorated_pot": "terracotta", "water_cauldron": "cauldron_side", "dried_kelp_block": "dried_kelp_side", "grass": "short_grass",
         "wall_torch": "torch", "redstone_wall_torch": "redstone_torch", "pointed_dripstone": "dripstone_block", "infested_stone_bricks": "stone_bricks",
         "infested_cobblestone": "cobblestone", "infested_chiseled_stone_bricks": "chiseled_stone_bricks", "redstone_wire": "redstone_block"}


def colour(name):
    _load()
    base = name.split(":")[1]
    if name not in _col and (base.endswith("_banner") or base.endswith("_wall_banner")):
        name2 = "minecraft:" + base.replace("_wall_banner", "_wool").replace("_banner", "_wool")
        _col[name] = colour(name2)
    if name not in _col and "copper_chest" in base:
        _col[name] = colour("minecraft:copper_block")
    if name not in _col and base in ALIAS and ALIAS[base] in _tex:
        _col[name] = _avg(ALIAS[base])
    if name in _col:
        return _col[name]
    base = name.split(":")[1]
    c = None
    for t in _candidates(base, ()):
        if t in _tex:
            c = _avg(t)
            if c:
                if t in TINT or base in TINT:
                    tint = TINT.get(t, TINT.get(base))
                    c = [int(c[i] * tint[i] / 160) for i in range(3)] + [c[3]]
                break
    if c is None:
        c = [255, 0, 255, 255]
    _col[name] = c
    json.dump(_col, open(CACHE, "w"))
    return c


# how much of the cell each kind of block fills, for drawing: full, slab (half), thin (fence/pane/plant)
def shape(name, props):
    b = name.split(":")[1]
    p = dict(props)
    if b.endswith("_slab"):
        return "top" if p.get("type") == "top" else ("full" if p.get("type") == "double" else "bottom")
    if b.endswith("_carpet") or b.endswith("_pressure_plate") or b in ("snow", "moss_carpet", "leaf_litter", "pink_petals", "wildflowers", "lily_pad", "rail"):
        return "flat"
    if b.endswith("_trapdoor"):
        if p.get("open") == "true":
            return "thin"
        return "flat" if p.get("half") == "bottom" else "topflat"
    if (b.endswith("_fence") or b.endswith("_wall") or b.endswith("_pane") or b.endswith("_bars") or b.endswith("_chain") or b.endswith("_torch")
            or b in ("torch", "lantern", "soul_lantern", "chain", "iron_bars", "lightning_rod", "end_rod", "flower_pot", "candle") or b.startswith("potted_")
            or b.endswith("_candle") or b.endswith("_sign") or b.endswith("_button") or b.endswith("_banner") or b == "ladder" or b == "vine"
            or b in ("short_grass", "tall_grass", "fern", "large_fern", "dead_bush", "sugar_cane", "bamboo") or b.endswith("_sapling")
            or b in ("poppy", "dandelion", "cornflower", "allium", "azure_bluet", "oxeye_daisy", "lily_of_the_valley", "blue_orchid", "peony", "rose_bush",
                     "lilac", "sunflower", "torchflower", "pitcher_plant")
            or b.endswith("_tulip") or b.endswith("_coral_fan") or b.endswith("_coral") or b.endswith("_coral_wall_fan") or b == "cobweb"):
        return "thin"
    return "full"


def render(blocks, path, scale=6, title=None, cut=None):
    """blocks: {(x,y,z): (name, props)}. Writes an isometric PNG seen from the south-east, above."""
    solid = {p: v for p, v in blocks.items() if v[0] not in AIRS}
    if not solid:
        return
    full = {p for p, v in solid.items() if shape(*v) == "full" and colour(v[0])[3] > 200}
    vis = []
    for p, v in solid.items():
        x, y, z = p
        if p in full and (x + 1, y, z) in full and (x, y + 1, z) in full and (x, y, z + 1) in full:
            continue
        vis.append(p)
    xs = [p[0] for p in vis]
    ys = [p[1] for p in vis]
    zs = [p[2] for p in vis]
    s = scale
    # iso projection: screen x = (x - z) * s, screen y = (x + z) * s/2 - y * s
    def proj(x, y, z):
        return (x - z) * s, (x + z) * s / 2 - y * s
    corners = [proj(x, y, z) for x in (min(xs), max(xs) + 1) for y in (min(ys), max(ys) + 1) for z in (min(zs), max(zs) + 1)]
    minx = min(c[0] for c in corners) - s
    miny = min(c[1] for c in corners) - s
    W = int(max(c[0] for c in corners) - minx + 2 * s)
    H = int(max(c[1] for c in corners) - miny + 2 * s + (14 if title else 0))
    im = Image.new("RGB", (W, H), (34, 38, 46))
    d = ImageDraw.Draw(im)
    vis.sort(key=lambda p: (p[0] + p[2], p[1]))
    for p in vis:
        name, props = solid[p]
        c = colour(name)
        sh = shape(name, props)
        x, y, z = p
        y0, y1 = (y, y + 1)
        inset = 0.0
        if sh == "bottom":
            y1 = y + 0.5
        elif sh == "top":
            y0 = y + 0.5
        elif sh == "flat":
            y1 = y + 0.15
        elif sh == "topflat":
            y0 = y + 0.85
        elif sh == "thin":
            inset = 0.35
        x0, x1, z0, z1 = x + inset, x + 1 - inset, z + inset, z + 1 - inset

        def P(a, b, cc):
            q = proj(a, b, cc)
            return (q[0] - minx, q[1] - miny + (14 if title else 0))
        top = [P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)]
        east = [P(x1, y1, z0), P(x1, y1, z1), P(x1, y0, z1), P(x1, y0, z0)]
        south = [P(x0, y1, z1), P(x1, y1, z1), P(x1, y0, z1), P(x0, y0, z1)]
        r, g, b = c[:3]
        d.polygon(top, fill=(min(255, int(r * 1.08)), min(255, int(g * 1.08)), min(255, int(b * 1.08))))
        d.polygon(east, fill=(int(r * 0.78), int(g * 0.78), int(b * 0.78)))
        d.polygon(south, fill=(int(r * 0.62), int(g * 0.62), int(b * 0.62)))
    if title:
        d.text((4, 2), title, fill=(230, 230, 230))
    im.save(path)
    return im.size
