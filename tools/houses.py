#!/usr/bin/env python3
"""Writes Wild Minds' village houses (structure templates, our own designs): a workshop for each of its five trades
(bakery, carpenter's workshop, apiary, miner's hut, lumber camp) and a settler's cottage (built by a village that grows),
each in the five village styles (plains oak, taiga and snowy spruce, savanna acacia, desert sandstone).

A workshop is a small timber-framed house on a stone footing: its workstation against the back wall facing the door,
a chest beside it (so its worker makes things from what is put in it), a bed, a lantern, and its trade's things about
it outside. Its doorstep joins the village streets as the game's own houses do (a jigsaw named building_entrance), and
a villager of the village comes with it (a jigsaw into the village's villagers). Its footing is cobblestone (sandstone
in the desert): Moog's Structure Lib's pillar processor carries it down to the ground on a slope.

Run from the wildminds folder: python3 tools/houses.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import nbt  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "wildminds", "structure", "village")
DATA_VERSION = 4903

STYLES = {
    "plains": dict(planks="oak_planks", log="oak_log", stairs="oak_stairs", slab="oak_slab", door="oak_door", footing="cobblestone",
                   floor="oak_planks", glass="glass"),
    "taiga": dict(planks="spruce_planks", log="spruce_log", stairs="spruce_stairs", slab="spruce_slab", door="spruce_door", footing="cobblestone",
                  floor="spruce_planks", glass="glass"),
    "snowy": dict(planks="spruce_planks", log="stripped_spruce_log", stairs="spruce_stairs", slab="spruce_slab", door="spruce_door",
                  footing="cobblestone", floor="spruce_planks", glass="glass"),
    "savanna": dict(planks="acacia_planks", log="acacia_log", stairs="acacia_stairs", slab="acacia_slab", door="acacia_door", footing="cobblestone",
                    floor="acacia_planks", glass="glass"),
    "desert": dict(planks="smooth_sandstone", log="cut_sandstone", stairs="sandstone_stairs", slab="sandstone_slab", door="jungle_door",
                   footing="sandstone", floor="smooth_sandstone", glass="glass"),
}


class Template:
    def __init__(self, size):
        self.size = size
        self.blocks = {}
        self.nbts = {}

    def put(self, x, y, z, name, nbt_data=None, **props):
        if not (0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2]):
            raise ValueError((x, y, z))
        name = name if ":" in name else "minecraft:" + name
        self.blocks[(x, y, z)] = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))
        if nbt_data is not None:
            self.nbts[(x, y, z)] = nbt_data
        else:
            self.nbts.pop((x, y, z), None)

    def fill(self, x0, y0, z0, x1, y1, z1, name, **props):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.put(x, y, z, name, **props)

    def save(self, path):
        palette = []
        index = {}
        blocks = []
        for pos in sorted(self.blocks, key=lambda p: (p[1], p[2], p[0])):
            key = self.blocks[pos]
            if key not in index:
                index[key] = len(palette)
                entry = {"Name": key[0]}
                if key[1]:
                    entry["Properties"] = {k: v for k, v in key[1]}
                palette.append(entry)
            b = {"pos": [nbt.Tag(nbt.INT, c) for c in pos], "state": index[key]}
            if pos in self.nbts:
                b["nbt"] = self.nbts[pos]
            blocks.append(b)
        root = {
            "size": [nbt.Tag(nbt.INT, c) for c in self.size],
            "entities": nbt.Tag(nbt.LIST, []),
            "blocks": blocks,
            "palette": palette,
            "DataVersion": DATA_VERSION,
        }
        os.makedirs(os.path.dirname(path), exist_ok=True)
        nbt.write(path, root)


def shell(t, m):
    """The house: a stone footing, a timber frame, plank walls with windows, a door to the west, a gable roof."""
    # footing and floor
    for x in range(1, 8):
        for z in range(1, 8):
            edge = x in (1, 7) or z in (1, 7)
            t.put(x, 0, z, m["footing"] if edge else m["floor"])
    # walls: logs at the corners, planks between, room inside
    for y in range(1, 4):
        for x in range(1, 8):
            for z in range(1, 8):
                edge_x = x in (1, 7)
                edge_z = z in (1, 7)
                if edge_x and edge_z:
                    t.put(x, y, z, m["log"], axis="y")
                elif edge_x or edge_z:
                    t.put(x, y, z, m["planks"])
                else:
                    t.put(x, y, z, "air")
    for x, z in ((4, 1), (4, 7), (7, 2), (7, 6)):
        t.put(x, 2, z, m["glass"])
    # the door, west
    t.put(1, 1, 4, m["door"], facing="east", half="lower", hinge="left", open="false", powered="false")
    t.put(1, 2, 4, m["door"], facing="east", half="upper", hinge="left", open="false", powered="false")
    # the ceiling
    t.fill(1, 4, 1, 7, 4, 7, m["planks"])
    # a gable roof, its ridge north to south, eaves over the walls
    for z in range(0, 9):
        for step, (xw, xe) in enumerate(((0, 8), (1, 7), (2, 6), (3, 5))):
            y = 4 + step
            t.put(xw, y, z, m["stairs"], facing="east", half="bottom", shape="straight", waterlogged="false")
            t.put(xe, y, z, m["stairs"], facing="west", half="bottom", shape="straight", waterlogged="false")
        t.put(4, 7, z, m["slab"], type="bottom", waterlogged="false")
    # the gable ends
    for y, (a, b) in ((5, (2, 6)), (6, (3, 5))):
        for x in range(a, b + 1):
            t.put(x, y, 1, m["planks"])
            t.put(x, y, 7, m["planks"])
    # a lantern hung from the ceiling
    t.put(4, 3, 4, "lantern", hanging="true", waterlogged="false")


def joins(t, style, m, villager=True):
    """Its doorstep, joined to the village streets; and a villager of the village, who comes with it."""
    t.put(0, 0, 4, "jigsaw", {
        "id": "minecraft:jigsaw", "joint": "aligned", "name": "minecraft:building_entrance", "target": "minecraft:building_entrance",
        "pool": f"minecraft:village/{style}/streets",
        "final_state": f"minecraft:{m['stairs']}[facing=east,half=bottom,shape=straight,waterlogged=false]"}, orientation="west_up")
    if villager:
        t.put(4, 0, 4, "jigsaw", {
            "id": "minecraft:jigsaw", "joint": "rollable", "name": "minecraft:bottom", "target": "minecraft:bottom",
            "pool": f"minecraft:village/{style}/villagers", "final_state": f"minecraft:{m['floor']}"}, orientation="up_north")


def furnish(t, m, station, chest="chest"):
    """Its workstation against the back wall, facing the door, its chest beside it, and a bed."""
    t.put(6, 1, 4, station, facing="west")
    if chest == "barrel":
        t.put(6, 1, 3, "barrel", facing="up", open="false")
    else:
        t.put(6, 1, 3, "chest", facing="west", type="single", waterlogged="false")
    t.put(3, 1, 6, "white_bed", facing="west", occupied="false", part="foot")
    t.put(2, 1, 6, "white_bed", facing="west", occupied="false", part="head")


def bakery(style, m):
    t = Template([9, 8, 9])
    shell(t, m)
    furnish(t, m, "wildminds:bread_oven", chest="barrel")
    t.put(6, 1, 5, "barrel", facing="up", open="false")
    t.put(2, 1, 2, "hay_block", axis="y")
    t.put(3, 1, 2, "crafting_table")
    t.put(8, 0, 2, "hay_block", axis="x")
    t.put(8, 0, 3, "hay_block", axis="x")
    t.put(8, 1, 2, "hay_block", axis="y")
    joins(t, style, m)
    return t


def carpentry(style, m):
    t = Template([9, 8, 9])
    shell(t, m)
    furnish(t, m, "wildminds:joinery_bench")
    t.put(2, 1, 2, "crafting_table")
    t.put(3, 1, 2, "stripped_" + m["log"].replace("stripped_", "") if "sandstone" not in m["log"] else "stripped_jungle_log", axis="x")
    for z in (2, 3, 5, 6):
        t.put(8, 0, z, m["log"] if "sandstone" not in m["log"] else "jungle_log", axis="z")
    t.put(8, 1, 5, m["log"] if "sandstone" not in m["log"] else "jungle_log", axis="z")
    t.put(8, 1, 6, m["log"] if "sandstone" not in m["log"] else "jungle_log", axis="z")
    joins(t, style, m)
    return t


def apiary(style, m):
    t = Template([9, 8, 9])
    shell(t, m)
    furnish(t, m, "wildminds:honey_extractor", chest="barrel")
    t.put(2, 1, 2, "honeycomb_block")
    t.put(3, 1, 2, "barrel", facing="up", open="false")
    for z in (2, 6):
        t.put(8, 0, z, "beehive", facing="east", honey_level=0)
        t.put(8, 1, z, "potted_dandelion" if z == 2 else "potted_poppy")
    t.put(8, 0, 4, "potted_cornflower")
    joins(t, style, m)
    return t


def miners_hut(style, m):
    t = Template([9, 8, 9])
    shell(t, m)
    furnish(t, m, "wildminds:ore_sluice")
    t.put(2, 1, 2, "chest", facing="south", type="single", waterlogged="false")
    t.put(3, 1, 2, "furnace", facing="south", lit="false")
    t.put(8, 0, 2, "gravel")
    t.put(8, 0, 3, "gravel")
    t.put(8, 1, 2, "gravel")
    t.put(8, 0, 6, m["footing"])
    t.put(8, 0, 5, "cobblestone_wall" if m["footing"] == "cobblestone" else "sandstone_wall", up="true", north="none", south="none", east="none",
          west="none", waterlogged="false")
    joins(t, style, m)
    return t


def lumber_camp(style, m):
    t = Template([9, 8, 9])
    shell(t, m)
    furnish(t, m, "wildminds:chopping_block", chest="barrel")
    t.put(2, 1, 2, "crafting_table")
    log = m["log"] if "sandstone" not in m["log"] else "jungle_log"
    log = log.replace("stripped_", "")
    for z in (2, 3):
        t.put(8, 0, z, log, axis="z")
        t.put(8, 1, z, log, axis="z")
    t.put(8, 0, 6, "potted_oak_sapling")
    t.put(8, 0, 5, log, axis="y")
    joins(t, style, m)
    return t


def settler(style, m):
    """A cottage a growing village builds (no jigsaws: it is placed by its builder): a bed, a table, a chest, light."""
    t = Template([9, 8, 9])
    shell(t, m)
    t.put(3, 1, 6, "white_bed", facing="west", occupied="false", part="foot")
    t.put(2, 1, 6, "white_bed", facing="west", occupied="false", part="head")
    t.put(6, 1, 2, "crafting_table")
    t.put(6, 1, 6, "chest", facing="west", type="single", waterlogged="false")
    t.put(0, 0, 4, m["stairs"], facing="east", half="bottom", shape="straight", waterlogged="false")
    return t


HOUSES = {"bakery": bakery, "carpentry": carpentry, "apiary": apiary, "miners_hut": miners_hut, "lumber_camp": lumber_camp, "settler": settler}

if __name__ == "__main__":
    for style, m in STYLES.items():
        for name, build in HOUSES.items():
            path = os.path.join(OUT, style, name + ".nbt")
            build(style, m).save(path)
            print("wrote", os.path.relpath(path, os.path.join(OUT, "..", "..", "..", "..", "..")))
