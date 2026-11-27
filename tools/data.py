#!/usr/bin/env python3
"""Writes the data and assets for Wild Minds' own trades: block models (built on the game's own textures) and states,
item models, loot tables, recipes,
tool tags, the job-site tag, the outfits' hat notes, and each trade's villager trades at five levels.

Run from the wildminds folder: python3 tools/data.py
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
NS = "wildminds"
STATIONS = {"bread_oven": "baker", "joinery_bench": "carpenter", "honey_extractor": "beekeeper", "ore_sluice": "miner",
            "chopping_block": "lumberjack"}
HATS = {"baker": "full", "carpenter": "none", "beekeeper": "full", "miner": "full", "lumberjack": "full"}


def write(path, data):
    p = os.path.join(RES, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def cube(textures, cull=True, only=None):
    """A full block's faces: {face: texture}; only those named in {only}, if given."""
    faces = {}
    for face in ("down", "up", "north", "south", "west", "east"):
        if only is not None and face not in only:
            continue
        tex = textures.get(face, textures.get("side"))
        if tex is None:
            continue
        f = {"uv": [0, 0, 16, 16], "texture": tex}
        if cull:
            f["cullface"] = face
        faces[face] = f
    return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}


def box(frm, to, textures, uv=None, tint=None, rotation=None):
    """A part: its corners, and the texture of each face named (uv from where it lies in the block, unless given)."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    auto = {"down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1], "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
            "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}
    faces = {}
    for face, tex in textures.items():
        f = {"uv": (uv or {}).get(face, [max(0, min(16, v)) for v in auto[face]]), "texture": tex}
        if tint is not None and face in tint:
            f["tintindex"] = 0
        faces[face] = f
    out = {"from": list(frm), "to": list(to), "faces": faces}
    if rotation:
        out["rotation"] = rotation
    return out


def models():
    """Each workstation, built on the game's own textures (named here: the game supplies them), with its own details over them."""
    m = {}
    m["bread_oven"] = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/bricks", "bricks": "minecraft:block/bricks", "front": f"{NS}:block/bread_oven_front",
                     "chimney": f"{NS}:block/bread_oven_chimney"},
        "elements": [
            cube({"side": "#bricks"}),
            cube({"north": "#front"}, only=("north",)),
            # its chimney, at the back corner (its smoke rises there)
            box([10, 16, 10], [14, 21, 14], {"north": "#bricks", "south": "#bricks", "west": "#bricks", "east": "#bricks", "up": "#chimney"},
                uv={"north": [2, 3, 6, 8], "south": [10, 3, 14, 8], "west": [6, 7, 10, 12], "east": [0, 11, 4, 16], "up": [6, 6, 10, 10]}),
        ]}
    m["joinery_bench"] = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/oak_planks", "planks": "minecraft:block/oak_planks", "top": "minecraft:block/stripped_oak_log",
                     "tools": f"{NS}:block/joinery_bench_top", "side": f"{NS}:block/joinery_bench_side", "front": f"{NS}:block/joinery_bench_front"},
        "elements": [
            cube({"side": "#planks", "up": "#top"}),
            cube({"up": "#tools", "north": "#front", "south": "#side", "west": "#side", "east": "#side"}, only=("up", "north", "south", "west", "east")),
        ]}
    m["honey_extractor"] = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/barrel_side", "barrel": "minecraft:block/barrel_side", "open": "minecraft:block/barrel_top_open",
                     "bottom": "minecraft:block/barrel_bottom", "frames": f"{NS}:block/honey_extractor_top",
                     "drips": f"{NS}:block/honey_extractor_side", "tap": f"{NS}:block/honey_extractor_front"},
        "elements": [
            cube({"side": "#barrel", "up": "#open", "down": "#bottom"}),
            cube({"up": "#frames", "north": "#tap", "south": "#drips", "west": "#drips", "east": "#drips"}, only=("up", "north", "south", "west", "east")),
        ]}
    plank = "#planks"
    m["ore_sluice"] = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/spruce_planks", "planks": "minecraft:block/spruce_planks", "bed": "minecraft:block/gravel",
                     "ore": f"{NS}:block/ore_sluice_bed", "riffle": "minecraft:block/stripped_spruce_log",
                     "water": "minecraft:block/water_still", "flow": "minecraft:block/water_flow"},
        "elements": [
            # the trough: its body, a bed of gravel (glinting), two rails and a back
            box([0, 0, 0], [16, 12, 16], {"down": plank, "north": plank, "south": plank, "west": plank, "east": plank, "up": "#bed"}),
            box([3, 0, 0], [13, 12, 16], {"up": "#ore"}, uv={"up": [3, 0, 13, 16]}),
            box([0, 12, 0], [3, 16, 16], {"north": plank, "south": plank, "west": plank, "east": plank, "up": plank}),
            box([13, 12, 0], [16, 16, 16], {"north": plank, "south": plank, "west": plank, "east": plank, "up": plank}),
            box([3, 12, 13], [13, 16, 16], {"north": plank, "south": plank, "up": plank}),
            # riffles across its bed, that catch the ore
            box([3, 12, 4], [13, 13, 5], {"up": "#riffle", "north": "#riffle", "south": "#riffle"}),
            box([3, 12, 8.5], [13, 13, 9.5], {"up": "#riffle", "north": "#riffle", "south": "#riffle"}),
            # the water running through it, and over its lip
            box([3, 14.5, 0], [13, 14.5, 13], {"up": "#water"}, uv={"up": [3, 0, 13, 13]}, tint=("up",)),
            box([3, 8, -0.05], [13, 14.5, -0.05], {"north": "#flow"}, uv={"north": [3, 0, 13, 6.5]}, tint=("north",)),
        ]}
    m["chopping_block"] = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "minecraft:block/oak_log", "bark": "minecraft:block/oak_log", "rings": "minecraft:block/oak_log_top",
                     "split": f"{NS}:block/chopping_block_top", "head": "minecraft:block/anvil", "handle": "minecraft:block/stripped_spruce_log"},
        "elements": [
            cube({"side": "#bark", "up": "#rings", "down": "#rings"}),
            cube({"up": "#split"}, only=("up",)),
            # an axe, its blade sunk in the block, its handle up at an angle
            box([3, 15, 7.5], [8, 19, 8.5], {"north": "#head", "south": "#head", "west": "#head", "east": "#head", "up": "#head"},
                uv={"north": [4, 4, 9, 8], "south": [4, 4, 9, 8], "west": [7, 4, 8, 8], "east": [8, 4, 9, 8], "up": [4, 4, 9, 5]}),
            box([7, 17.5, 7.6], [17, 18.5, 8.4], {"north": "#handle", "south": "#handle", "up": "#handle", "down": "#handle", "east": "#handle"},
                uv={"north": [2, 3, 12, 4], "south": [2, 6, 12, 7], "up": [2, 8, 12, 9], "down": [2, 10, 12, 11], "east": [5, 5, 6, 6]},
                rotation={"origin": [8, 18, 8], "axis": "z", "angle": 22.5}),
        ]}
    return m


def blocks():
    for name, model in models().items():
        write(f"assets/{NS}/models/block/{name}.json", model)
        write(f"assets/{NS}/blockstates/{name}.json", {"variants": {
            "facing=north": {"model": f"{NS}:block/{name}"},
            "facing=east": {"model": f"{NS}:block/{name}", "y": 90},
            "facing=south": {"model": f"{NS}:block/{name}", "y": 180},
            "facing=west": {"model": f"{NS}:block/{name}", "y": 270}}})
        item = {"type": "minecraft:model", "model": f"{NS}:block/{name}"}
        if name == "ore_sluice":
            # (its water, in the hand and the inventory, the colour of water)
            item["tints"] = [{"type": "minecraft:constant", "value": 0x3F76E4}]
        write(f"assets/{NS}/items/{name}.json", {"model": item})
        write(f"data/{NS}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}], "rolls": 1.0}],
            "random_sequence": f"{NS}:blocks/{name}"})
    write("data/minecraft/tags/block/mineable/pickaxe.json", {"replace": False, "values": [f"{NS}:bread_oven"]})
    write("data/minecraft/tags/block/mineable/axe.json", {"replace": False, "values": [f"{NS}:joinery_bench", f"{NS}:honey_extractor", f"{NS}:ore_sluice",
                                                                                       f"{NS}:chopping_block"]})
    write("data/minecraft/tags/point_of_interest_type/acquirable_job_site.json", {"replace": False, "values": [f"{NS}:{j}" for j in STATIONS.values()]})
    for job, hat in HATS.items():
        for kind in ("villager", "zombie_villager"):
            write(f"assets/{NS}/textures/entity/{kind}/profession/{job}.png.mcmeta", {"villager": {"hat": hat}})


def recipes():
    def shaped(name, pattern, key):
        write(f"data/{NS}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": pattern,
                                                 "result": {"id": f"{NS}:{name}"}})

    shaped("bread_oven", ["BBB", "BFB"], {"B": "minecraft:brick", "F": "minecraft:furnace"})
    shaped("joinery_bench", [" I ", "PCP", "P P"], {"I": "minecraft:iron_ingot", "C": "minecraft:crafting_table", "P": "#minecraft:planks"})
    shaped("honey_extractor", ["PHP", "PBP", "PPP"], {"P": "#minecraft:planks", "H": "minecraft:honeycomb", "B": "minecraft:glass_bottle"})
    shaped("ore_sluice", ["PIP", "PGP", "S S"], {"P": "#minecraft:planks", "I": "minecraft:iron_bars", "G": "minecraft:gravel", "S": "minecraft:stick"})
    shaped("chopping_block", ["A", "L"], {"A": "#minecraft:axes", "L": "#minecraft:logs"})


XP = {1: 2.0, 2: 10.0, 3: 15.0, 4: 20.0, 5: 30.0}


def buy(item, count, uses=16):
    """They want {count} of {item}, and give an emerald."""
    return (f"{item.split(':')[1]}_emerald", {"gives": {"id": "minecraft:emerald"}, "max_uses": float(uses), "reputation_discount": 0.05,
                                              "wants": {"count": float(count), "id": item}})


def sell(emeralds, item, count, uses=12):
    """They give {count} of {item} for {emeralds} emeralds."""
    gives = {"id": item} if count == 1 else {"count": count, "id": item}
    wants = {"id": "minecraft:emerald"} if emeralds == 1 else {"count": float(emeralds), "id": "minecraft:emerald"}
    return (f"emerald_{item.split(':')[1]}", {"gives": gives, "max_uses": float(uses), "reputation_discount": 0.05, "wants": wants})


TRADES = {
    "baker": {
        1: [buy("minecraft:wheat", 20), sell(1, "minecraft:bread", 6)],
        2: [buy("minecraft:sugar_cane", 24), sell(1, "minecraft:cookie", 12)],
        3: [buy("minecraft:cocoa_beans", 10), sell(2, "minecraft:pumpkin_pie", 4)],
        4: [buy("minecraft:pumpkin", 6), sell(3, "minecraft:cake", 1)],
        # (a trade's goods must fit one stack: two cakes in one is no thing at all, and a trade of nothing cannot be shown)
        5: [sell(1, "minecraft:baked_potato", 10), sell(3, "minecraft:pumpkin_pie", 8)],
    },
    "carpenter": {
        1: [buy("minecraft:oak_log", 6), sell(1, "minecraft:ladder", 6)],
        2: [buy("minecraft:stick", 32), sell(1, "minecraft:chest", 2)],
        3: [sell(1, "minecraft:barrel", 2), sell(1, "minecraft:crafting_table", 2)],
        4: [buy("minecraft:spruce_log", 6), sell(3, "minecraft:armor_stand", 1)],
        5: [sell(10, "minecraft:jukebox", 1), sell(2, "minecraft:chiseled_bookshelf", 1)],
    },
    "beekeeper": {
        1: [buy("minecraft:glass_bottle", 9), sell(1, "minecraft:honey_bottle", 2)],
        2: [buy("minecraft:dandelion", 24), sell(2, "minecraft:honeycomb", 4)],
        3: [sell(1, "minecraft:candle", 3), sell(3, "minecraft:honey_block", 1)],
        4: [buy("minecraft:poppy", 24), sell(4, "minecraft:beehive", 1)],
        5: [sell(8, "minecraft:bee_nest", 1), sell(2, "minecraft:honeycomb_block", 2)],
    },
    "lumberjack": {
        1: [sell(1, "minecraft:oak_log", 6), sell(1, "minecraft:stick", 16)],
        2: [buy("minecraft:iron_ingot", 4), sell(1, "minecraft:charcoal", 4)],
        3: [sell(1, "minecraft:spruce_log", 6), sell(1, "minecraft:birch_log", 6)],
        4: [sell(2, "minecraft:dark_oak_log", 6), sell(1, "minecraft:apple", 4)],
        5: [sell(3, "minecraft:jungle_log", 8), sell(2, "minecraft:cherry_sapling", 2)],
    },
    "miner": {
        1: [buy("minecraft:coal", 15), sell(1, "minecraft:torch", 16)],
        2: [sell(2, "minecraft:raw_iron", 3), sell(1, "minecraft:raw_copper", 8)],
        3: [buy("minecraft:flint", 24), sell(4, "minecraft:raw_gold", 3)],
        4: [sell(2, "minecraft:redstone", 6), sell(3, "minecraft:lapis_lazuli", 4)],
        5: [sell(18, "minecraft:diamond", 1), sell(6, "minecraft:amethyst_shard", 8)],
    },
}


def trades():
    for job, levels in TRADES.items():
        for level, offers in levels.items():
            ids = []
            for name, trade in offers:
                trade = dict(trade)
                trade["xp"] = XP[level]
                write(f"data/{NS}/villager_trade/{job}/{level}/{name}.json", trade)
                ids.append(f"{NS}:{job}/{level}/{name}")
            write(f"data/{NS}/tags/villager_trade/{job}/level_{level}.json", {"values": ids})
            write(f"data/{NS}/trade_set/{job}/level_{level}.json", {"amount": 2.0, "random_sequence": f"{NS}:trade_set/{job}/level_{level}",
                                                                   "trades": f"#{NS}:{job}/level_{level}"})


if __name__ == "__main__":
    blocks()
    recipes()
    trades()
    print("done")
