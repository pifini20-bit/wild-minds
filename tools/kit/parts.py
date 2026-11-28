"""The kit's parts, as saved (tools/kit/parts/FAMILY.json.gz) and read back."""
import collections
import gzip
import json
import os

import blocks as B
import breakdown

HERE = os.path.dirname(os.path.abspath(__file__))
PARTS = os.path.join(HERE, "parts")


def state_text(s):
    n, pr = s
    return n + ("[" + ",".join(f"{k}={v}" for k, v in pr) + "]" if pr else "")


def state_of(text):
    if "[" in text:
        n, rest = text.split("[", 1)
        pr = tuple(sorted(tuple(kv.split("=", 1)) for kv in rest.rstrip("]").split(",")))
        return n, pr
    return text, ()


def encode(blocks):
    pal, index, out = [], {}, []
    for p in sorted(blocks):
        s = blocks[p]
        if s not in index:
            index[s] = len(pal)
            pal.append(state_text(s))
        out.append([p[0], p[1], p[2], index[s]])
    size = [max(p[i] for p in blocks) + 1 for i in range(3)] if blocks else [0, 0, 0]
    return {"size": size, "pal": pal, "b": out}


def decode(part):
    pal = [state_of(t) for t in part["pal"]]
    return {(x, y, z): pal[i] for x, y, z, i in part["b"]}


def good_bay(bay):
    """A real piece of wall: three blocks tall or more, mostly wall, not a scrap of roof or eaves."""
    w = max(p[0] for p in bay) + 1
    h = max(p[1] for p in bay) + 1
    if h < 3 or w > 6 or h > 8:
        return False
    face = {(p[0], p[1]) for p, s in bay.items() if p[2] <= 2 and (breakdown.wall_like(s) or breakdown.opening(s))}
    if len(face) < 0.75 * w * h:
        return False
    cut = sum(1 for s in bay.values() if B.short(s[0]).endswith("_stairs") or B.short(s[0]).endswith("_slab"))
    return cut <= 0.35 * len(bay)


STATIONS = {"smithing_table", "blast_furnace", "furnace", "smoker", "brewing_stand", "cauldron", "water_cauldron", "loom", "lectern",
            "cartography_table", "fletching_table", "grindstone", "stonecutter", "composter", "barrel", "anvil", "crafting_table"}


def prop_tags(blocks):
    """What a prop is, roughly: a stall, a lamp, a work corner, a tree, a rock, a planter, furniture."""
    names = collections.Counter(B.short(s[0]) for s in blocks.values())
    n = sum(names.values())
    tags = set()
    leaves = sum(v for k, v in names.items() if k.endswith("_leaves"))
    logs = sum(v for k, v in names.items() if k.endswith("_log") or k.endswith("_wood"))
    if leaves + logs > 0.6 * n and leaves > 0.25 * n:
        tags.add("tree")
    if any(k in STATIONS for k in names):
        tags.add("work")
    if any("lantern" in k or k == "torch" or "froglight" in k or k == "sea_lantern" for k in names):
        tags.add("lamp")
    canopy = sum(v for k, v in names.items() if k.endswith("_wool") or k.endswith("_carpet") or k.endswith("_banner"))
    if canopy >= 6 and any(k.endswith("_fence") for k in names):
        tags.add("stall")
    stone = sum(v for k, v in names.items() if k in ("stone", "andesite", "cobblestone", "mossy_cobblestone", "tuff", "diorite", "granite",
                                                     "calcite", "deepslate", "cobbled_deepslate", "sandstone", "packed_ice", "blue_ice"))
    if stone > 0.6 * n:
        tags.add("rock")
    if any(k.startswith("potted_") or k.endswith("_tulip") or k in ("poppy", "dandelion", "azalea", "flowering_azalea") for k in names):
        tags.add("flowers")
    if not tags:
        tags.add("furniture" if n < 80 else "decor")
    return sorted(tags)


def save(family, data):
    os.makedirs(PARTS, exist_ok=True)
    with gzip.open(os.path.join(PARTS, family + ".json.gz"), "wt") as f:
        json.dump(data, f, separators=(",", ":"))


def load(family):
    with gzip.open(os.path.join(PARTS, family + ".json.gz"), "rt") as f:
        return json.load(f)
