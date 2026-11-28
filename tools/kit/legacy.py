"""An old MCEdit/WorldEdit .schematic (numeric block ids, before 1.13) read into names, for the blocks such files hold."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
import library  # noqa: E402
import nbt  # noqa: E402

COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green",
           "red", "black"]
WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak"]
STAIR_FACING = ["east", "west", "south", "north"]
SLABS = ["smooth_stone", "sandstone", "petrified_oak", "cobblestone", "brick", "stone_brick", "nether_brick", "quartz"]
STAIRS = {53: "oak", 67: "cobblestone", 108: "brick", 109: "stone_brick", 114: "nether_brick", 128: "sandstone", 134: "spruce", 135: "birch",
          136: "jungle", 156: "quartz", 163: "acacia", 164: "dark_oak", 180: "red_sandstone", 203: "purpur"}
DOORS = {64: "oak", 71: "iron", 193: "spruce", 194: "birch", 195: "jungle", 196: "acacia", 197: "dark_oak"}
SIMPLE = {1: None, 2: "grass_block", 3: "dirt", 4: "cobblestone", 7: "bedrock", 12: "sand", 13: "gravel", 14: "gold_ore", 15: "iron_ore",
          16: "coal_ore", 19: "sponge", 20: "glass", 22: "lapis_block", 41: "gold_block", 42: "iron_block", 45: "bricks", 47: "bookshelf",
          48: "mossy_cobblestone", 49: "obsidian", 50: "torch", 57: "diamond_block", 58: "crafting_table", 61: "furnace", 65: "ladder",
          79: "ice", 80: "snow_block", 82: "clay", 85: "oak_fence", 89: "glowstone", 101: "iron_bars", 102: "glass_pane", 103: "melon",
          112: "nether_bricks", 113: "nether_brick_fence", 121: "end_stone", 133: "emerald_block", 137: "command_block", 138: "beacon",
          152: "redstone_block", 165: "slime_block", 169: "sea_lantern", 170: "hay_block", 172: "terracotta", 173: "coal_block", 174: "packed_ice",
          188: "spruce_fence", 189: "birch_fence", 190: "jungle_fence", 191: "dark_oak_fence", 192: "acacia_fence", 77: "stone_button",
          143: "oak_button", 30: "cobweb", 39: "brown_mushroom", 40: "red_mushroom", 54: "chest", 116: "enchanting_table", 145: "anvil",
          118: "cauldron", 117: "brewing_stand", 140: "flower_pot", 171: None}


def state(i, d):
    """(name, props) of block id i with data d."""
    if i in STAIRS:
        return STAIRS[i] + "_stairs", {"facing": STAIR_FACING[d & 3], "half": "top" if d & 4 else "bottom", "shape": "straight"}
    if i in DOORS:
        if d & 8:
            return DOORS[i] + "_door", {"half": "upper", "hinge": "right" if d & 1 else "left"}
        return DOORS[i] + "_door", {"half": "lower", "facing": ["east", "south", "west", "north"][d & 3], "open": "true" if d & 4 else "false"}
    if i == 1:
        return ["stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite"][min(d, 6)], {}
    if i == 5:
        return WOODS[d % 6] + "_planks", {}
    if i in (17, 162):
        wood = WOODS[(d & 3) + (4 if i == 162 else 0)] if (d & 3) + (4 if i == 162 else 0) < 6 else "oak"
        axis = d >> 2
        if axis == 3:
            return wood + "_wood", {"axis": "y"}
        return wood + "_log", {"axis": ["y", "x", "z"][axis]}
    if i in (18, 161):
        wood = WOODS[(d & 3) + (4 if i == 161 else 0)] if (d & 3) + (4 if i == 161 else 0) < 6 else "oak"
        return wood + "_leaves", {"persistent": "true"}
    if i == 24:
        return ["sandstone", "chiseled_sandstone", "cut_sandstone"][min(d, 2)], {}
    if i == 35:
        return COLOURS[d & 15] + "_wool", {}
    if i == 159:
        return COLOURS[d & 15] + "_terracotta", {}
    if i == 251:
        return COLOURS[d & 15] + "_concrete", {}
    if i == 252:
        return COLOURS[d & 15] + "_concrete_powder", {}
    if i == 95:
        return COLOURS[d & 15] + "_stained_glass", {}
    if i == 160:
        return COLOURS[d & 15] + "_stained_glass_pane", {}
    if i == 171:
        return COLOURS[d & 15] + "_carpet", {}
    if 219 <= i <= 234:
        return COLOURS[i - 219] + "_shulker_box", {}
    if i in (43, 44):
        name = SLABS[d & 7] + "_slab"
        if i == 43:
            return name, {"type": "double"}
        return name, {"type": "top" if d & 8 else "bottom"}
    if i in (125, 126):
        name = WOODS[(d & 7) % 6] + "_slab"
        if i == 125:
            return name, {"type": "double"}
        return name, {"type": "top" if d & 8 else "bottom"}
    if i == 98:
        return ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"][min(d, 3)], {}
    if i == 155:
        if d == 1:
            return "chiseled_quartz_block", {}
        if d >= 2:
            return "quartz_pillar", {"axis": ["y", "x", "z"][min(d - 2, 2)]}
        return "quartz_block", {}
    if i in (96, 167):
        return ("oak" if i == 96 else "iron") + "_trapdoor", {"facing": ["north", "south", "west", "east"][d & 3], "half": "top" if d & 8 else "bottom",
                                                             "open": "true" if d & 4 else "false"}
    if i == 86:
        return "carved_pumpkin", {"facing": ["south", "west", "north", "east"][d & 3]}
    if i in (99, 100):
        if d in (10, 15):
            return "mushroom_stem", {}
        return ("brown" if i == 99 else "red") + "_mushroom_block", {}
    if i == 139:
        return ("mossy_" if d == 1 else "") + "cobblestone_wall", {}
    if i in SIMPLE and SIMPLE[i]:
        return SIMPLE[i], {}
    return None, None


def read(path):
    r = nbt.read(path)
    w, h, ln = r["Width"], r["Height"], r["Length"]
    B, D = r["Blocks"], r["Data"]
    b = library.Build()
    unknown = {}
    for idx in range(len(B)):
        i = B[idx] & 255
        if i == 0:
            continue
        name, props = state(i, D[idx] & 15)
        if name is None:
            unknown[i] = unknown.get(i, 0) + 1
            continue
        x = idx % w
        z = (idx // w) % ln
        y = idx // (w * ln)
        b.put((x, y, z), "minecraft:" + name, tuple(sorted(props.items())))
    # a door's upper half takes its facing from below
    for p, (name, props) in list(b.blocks.items()):
        pr = dict(props)
        if name.endswith("_door") and pr.get("half") == "upper":
            below = b.blocks.get((p[0], p[1] - 1, p[2]))
            if below and below[0] == name:
                lo = dict(below[1])
                pr["facing"] = lo.get("facing", "north")
                pr["open"] = lo.get("open", "false")
                b.put(p, name, tuple(sorted(pr.items())))
    return b, unknown
