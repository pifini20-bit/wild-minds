#!/usr/bin/env python3
"""Writes the data and assets for Wild Minds' own trades: block models and states, item models, loot tables, recipes,
tool tags, the job-site tag, the outfits' hat notes, and each trade's villager trades at five levels.

Run from the wildminds folder: python3 tools/data.py
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
NS = "wildminds"
STATIONS = {"bread_oven": "baker", "joinery_bench": "carpenter", "honey_extractor": "beekeeper", "ore_sluice": "miner",
            "chopping_block": "lumberjack"}
HATS = {"baker": "full", "carpenter": "partial", "beekeeper": "full", "miner": "full", "lumberjack": "full"}


def write(path, data):
    p = os.path.join(RES, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def blocks():
    for name in STATIONS:
        write(f"assets/{NS}/models/block/{name}.json", {"parent": "minecraft:block/orientable", "textures": {
            "front": f"{NS}:block/{name}_front", "side": f"{NS}:block/{name}_side", "top": f"{NS}:block/{name}_top"}})
        write(f"assets/{NS}/blockstates/{name}.json", {"variants": {
            "facing=north": {"model": f"{NS}:block/{name}"},
            "facing=east": {"model": f"{NS}:block/{name}", "y": 90},
            "facing=south": {"model": f"{NS}:block/{name}", "y": 180},
            "facing=west": {"model": f"{NS}:block/{name}", "y": 270}}})
        write(f"assets/{NS}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})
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
        5: [sell(1, "minecraft:baked_potato", 10), sell(5, "minecraft:cake", 2)],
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
