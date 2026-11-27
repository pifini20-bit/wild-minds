#!/usr/bin/env python3
"""Writes the smithing blocks' and items' data and assets: block states and (many-part) block models, the item models
(each tool part drawn in its own material, chosen by what the tool is made of, as in Tinkers' Construct; a broken tool
without its head), the molten metals' blocks and buckets, loot tables, recipes, tool tags, and the English text.

Run from the wildminds folder: python3 tools/smithing_data.py
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
NS = "wildminds"
B = NS + ":block/"
I = NS + ":item/"

BUILT = ["wood", "stone", "flint", "bone", "cactus", "paper", "prismarine", "end_stone", "netherrack", "blaze"]
CAST = ["copper", "iron", "gold", "obsidian", "rose_gold", "amethyst_bronze", "steel", "slimesteel", "pig_iron", "hepatizon", "netherite"]
COMPAT = ["tin", "silver", "lead", "nickel", "aluminum", "zinc", "platinum", "osmium", "uranium", "cobalt", "bronze", "brass", "electrum", "invar",
          "constantan"]
MATERIALS = BUILT + CAST + COMPAT
PARTS = ["pick_head", "small_axe_head", "small_blade", "adze_head", "hammer_head", "broad_axe_head", "broad_blade", "large_plate", "tool_handle",
         "tough_handle", "tool_binding", "tough_binding", "wide_guard", "hand_guard", "pan", "sign_plate", "helmet_plating", "chestplate_plating",
         "leggings_plating", "boots_plating", "maille"]
HEADS = {"pick_head", "small_axe_head", "small_blade", "adze_head", "hammer_head", "broad_axe_head", "broad_blade", "large_plate", "pan",
         "sign_plate"}
# each tool's layers (as the textures name them), in the order of its parts; and which are heads
TOOLS = {
    "pickaxe": [("head", "pick_head"), ("handle", "tool_handle"), ("binding", "tool_binding")],
    "sledge_hammer": [("head", "hammer_head"), ("handle", "tough_handle"), ("plate1", "large_plate"), ("plate2", "large_plate")],
    "mattock": [("axe", "small_axe_head"), ("handle", "tool_handle"), ("adze", "adze_head")],
    "pickadze": [("pick", "pick_head"), ("handle", "tool_handle"), ("adze", "adze_head")],
    "excavator": [("head", "large_plate"), ("handle", "tough_handle"), ("back", "large_plate"), ("binding", "tool_binding")],
    "hand_axe": [("head", "small_axe_head"), ("handle", "tool_handle"), ("binding", "tool_binding")],
    "broad_axe": [("head", "broad_axe_head"), ("handle", "tough_handle"), ("plate", "large_plate"), ("binding", "tool_binding")],
    "kama": [("head", "small_blade"), ("handle", "tool_handle"), ("binding", "tool_binding")],
    "dagger": [("head", "small_blade"), ("handle", "tool_handle")],
    "sword": [("head", "small_blade"), ("handle", "tool_handle"), ("guard", "tool_binding")],
    "cleaver": [("head", "broad_blade"), ("handle", "tough_handle"), ("plate", "large_plate")],
    "scythe": [("head", "broad_blade"), ("handle", "tough_handle"), ("binding", "tough_binding"), ("handle2", "tough_handle")],
    "vein_hammer": [("head", "hammer_head"), ("handle", "tough_handle"), ("pick", "pick_head"), ("plate", "large_plate")],
    "rapier": [("head", "small_blade"), ("guard", "hand_guard"), ("handle", "tool_handle")],
    "katana": [("head", "broad_blade"), ("handle", "tough_handle"), ("guard", "wide_guard"), ("binding", "tough_binding")],
    "frying_pan": [("head", "pan"), ("handle", "tool_handle")],
    "battlesign": [("head", "sign_plate"), ("handle", "tool_handle")],
    "plate_helmet": [("plating", "helmet_plating"), ("maille", "maille")],
    "plate_chestplate": [("plating", "chestplate_plating"), ("maille", "maille")],
    "plate_leggings": [("plating", "leggings_plating"), ("maille", "maille")],
    "plate_boots": [("plating", "boots_plating"), ("maille", "maille")],
}
# the drawing order of the layers (handle first, heads last)
DRAW = {
    "pickaxe": ["handle", "binding", "head"], "sledge_hammer": ["handle", "head", "plate1", "plate2"], "mattock": ["handle", "axe", "adze"],
    "pickadze": ["handle", "pick", "adze"], "excavator": ["handle", "binding", "head", "back"], "hand_axe": ["handle", "binding", "head"],
    "broad_axe": ["handle", "binding", "head", "plate"], "kama": ["handle", "binding", "head"], "dagger": ["handle", "head"],
    "sword": ["handle", "guard", "head"], "cleaver": ["handle", "plate", "head"], "scythe": ["handle", "handle2", "binding", "head"],
    "vein_hammer": ["handle", "head", "pick", "plate"], "rapier": ["handle", "guard", "head"], "katana": ["handle", "binding", "guard", "head"],
    "frying_pan": ["handle", "head"], "battlesign": ["handle", "head"], "plate_helmet": ["maille", "plating"],
    "plate_chestplate": ["maille", "plating"], "plate_leggings": ["maille", "plating"], "plate_boots": ["maille", "plating"],
}
MOLTEN = ["iron", "gold", "copper", "netherite", "rose_gold", "amethyst_bronze", "steel", "slimesteel", "pig_iron", "hepatizon", "amethyst", "slime",
          "coal", "debris", "clay", "blood", "obsidian", "quartz"] + COMPAT
DECOR = ["seared_paver", "seared_tiles", "seared_fancy_bricks", "seared_triangle_bricks"]
STAIRS = ["seared_bricks", "seared_stone", "seared_cobble", "seared_paver"]
ALLOYS = ["rose_gold", "amethyst_bronze", "steel", "slimesteel", "pig_iron", "hepatizon"]


def write(path, data):
    p = os.path.join(RES, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def read(path):
    p = os.path.join(RES, path)
    if not os.path.exists(p):
        return None
    with open(p) as f:
        return json.load(f)


def remove(path):
    p = os.path.join(RES, path)
    if os.path.exists(p):
        os.remove(p)


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
ANVIL_ROT = {"north": 180, "east": 270, "south": 0, "west": 90}


def facing_states(name, model, rot=ROT, lit_model=None):
    variants = {}
    for f, y in rot.items():
        for lit in (("false", "true") if lit_model else (None,)):
            v = {"model": lit_model if lit == "true" else model}
            if y:
                v["y"] = y
            variants["facing=%s" % f + (",lit=%s" % lit if lit else "")] = v
    write("assets/%s/blockstates/%s.json" % (NS, name), {"variants": variants})


def single_state(name, model):
    write("assets/%s/blockstates/%s.json" % (NS, name), {"variants": {"": {"model": model}}})


def block_item(name, model=None):
    write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": model or B + name}})


def model(name, data):
    write("assets/%s/models/%s.json" % (NS, name), data)


def box(frm, to, tex, faces=None, uv=None):
    """An element: {tex} on every face named (or all six); uv from where the face lies, unless given."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    auto = {"down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1], "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
            "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}
    out = {}
    for face in faces or ("down", "up", "north", "south", "west", "east"):
        t = tex[face] if isinstance(tex, dict) else tex
        if t is None:
            continue
        out[face] = {"uv": [max(0, min(16, v)) for v in (uv or {}).get(face, auto[face])], "texture": t}
    return {"from": list(frm), "to": list(to), "faces": out}


def blocks():
    for b in ("seared_bricks", "seared_stone", "seared_cobble"):
        model("block/" + b, {"parent": "minecraft:block/cube_all", "textures": {"all": B + b}})
        single_state(b, B + b)
        block_item(b)
    model("block/seared_glass", {"parent": "minecraft:block/cube_all", "textures": {"all": {"sprite": B + "seared_glass",
                                                                                            "force_translucent": True}}})
    single_state("seared_glass", B + "seared_glass")
    block_item("seared_glass")
    # the controller: seared bricks, a grate in an iron frame before the hollow, glowing when it burns
    for lit in ("", "_lit"):
        model("block/smeltery_controller" + lit, {"parent": "minecraft:block/orientable", "textures": {
            "top": B + "seared_stone", "side": B + "seared_bricks", "front": B + "smeltery_controller_front" + lit}})
    facing_states("smeltery_controller", B + "smeltery_controller", lit_model=B + "smeltery_controller_lit")
    block_item("smeltery_controller")
    # the tank: seared corner posts, top and bottom, and glass between (its lava shows within)
    st, gl = "#stone", "#glass"
    posts = [box([0, 0, 0], [2, 16, 2], st), box([14, 0, 0], [16, 16, 2], st), box([0, 0, 14], [2, 16, 16], st), box([14, 0, 14], [16, 16, 16], st)]
    tank = {"parent": "minecraft:block/block",
            "textures": {"stone": B + "seared_stone", "glass": {"sprite": B + "seared_glass", "force_translucent": True},
                         "particle": B + "seared_stone"},
            "elements": [box([0, 0, 0], [16, 2, 16], st), box([0, 14, 0], [16, 16, 16], st)] + posts
            + [box([2, 2, 1], [14, 14, 15], gl, faces=("north", "south")), box([1, 2, 2], [15, 14, 14], gl, faces=("west", "east"))]}
    model("block/seared_tank", tank)
    write("assets/%s/blockstates/seared_tank.json" % NS, {"variants": {"": {"model": B + "seared_tank"}}})
    block_item("seared_tank")
    model("block/seared_drain", {"parent": "minecraft:block/orientable", "textures": {
        "top": B + "seared_stone", "side": B + "seared_bricks", "front": B + "seared_drain_front"}})
    facing_states("seared_drain", B + "seared_drain")
    block_item("seared_drain")
    # the faucet: a channel, open at the front, its flange against the drain behind it
    model("block/seared_faucet", {"parent": "minecraft:block/block",
                                  "textures": {"stone": B + "seared_stone", "particle": B + "seared_stone"},
                                  "elements": [box([4, 4, 5], [12, 6, 16], st), box([4, 6, 5], [5, 10, 16], st), box([11, 6, 5], [12, 10, 16], st),
                                               box([3, 3, 14], [13, 11, 16], st)],
                                  "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.9, 0.9, 0.9]},
                                              "fixed": {"scale": [0.8, 0.8, 0.8]}}})
    facing_states("seared_faucet", B + "seared_faucet")
    block_item("seared_faucet")
    # the casting table: a seared top with a sunken well and a rim, on four stout legs with feet
    legs = []
    for lx, lz in ((0, 0), (12, 0), (0, 12), (12, 12)):
        legs.append(box([lx + 1, 2, lz + 1], [lx + 3, 10, lz + 3], st))
        legs.append(box([lx, 0, lz], [lx + 4, 2, lz + 4], st))
    model("block/casting_table", {"parent": "minecraft:block/block",
                                  "textures": {"stone": B + "seared_stone", "top": B + "casting_table_top", "bricks": B + "seared_bricks",
                                               "particle": B + "seared_stone"},
                                  "elements": [box([0, 10, 0], [16, 14, 16], {"down": st, "up": "#top", "north": "#bricks", "south": "#bricks",
                                                                               "west": "#bricks", "east": "#bricks"}),
                                               box([0, 14, 0], [16, 16, 2], st), box([0, 14, 14], [16, 16, 16], st),
                                               box([0, 14, 2], [2, 16, 14], st), box([14, 14, 2], [16, 16, 14], st)] + legs})
    facing_states("casting_table", B + "casting_table")
    block_item("casting_table")
    # the casting basin: thick seared walls round a deep well, on four feet
    bk = "#bricks"
    feet = [box([fx, 0, fz], [fx + 4, 2, fz + 4], st) for fx, fz in ((0, 0), (12, 0), (0, 12), (12, 12))]
    model("block/casting_basin", {"parent": "minecraft:block/block",
                                  "textures": {"stone": B + "seared_stone", "bricks": B + "seared_bricks", "particle": B + "seared_bricks"},
                                  "elements": [box([0, 2, 0], [16, 5, 16], st), box([0, 5, 0], [16, 16, 3], bk), box([0, 5, 13], [16, 16, 16], bk),
                                               box([0, 5, 3], [3, 16, 13], bk), box([13, 5, 3], [16, 16, 13], bk)] + feet})
    facing_states("casting_basin", B + "casting_basin")
    block_item("casting_basin")
    # the part builder, the tool station: stout wooden tables (log legs, plank aprons), each with its top
    for name, top in (("part_builder", "part_builder_top"), ("tool_station", "tool_station_top")):
        w, lg = "#planks", "#log"
        legs = [box([lx, 0, lz], [lx + 3, 12, lz + 3], lg) for lx, lz in ((1, 1), (12, 1), (1, 12), (12, 12))]
        aprons = [box([4, 9, 1], [12, 12, 2], w), box([4, 9, 14], [12, 12, 15], w), box([1, 9, 4], [2, 12, 12], w), box([14, 9, 4], [15, 12, 12], w)]
        model("block/" + name, {"parent": "minecraft:block/block",
                                "textures": {"planks": "minecraft:block/oak_planks", "top": B + top, "log": "minecraft:block/oak_log",
                                             "particle": "minecraft:block/oak_planks"},
                                "elements": [box([0, 12, 0], [16, 16, 16], {"down": w, "up": "#top", "north": w, "south": w, "west": w,
                                                                            "east": w})] + legs + aprons})
        facing_states(name, B + name)
        block_item(name)
    # the tool forge: a seared top on iron legs
    legs = [box([lx, 0, lz], [lx + 4, 12, lz + 4], "#iron") for lx, lz in ((0, 0), (12, 0), (0, 12), (12, 12))]
    model("block/tool_forge", {"parent": "minecraft:block/block",
                               "textures": {"stone": B + "seared_bricks", "top": B + "tool_forge_top", "iron": "minecraft:block/iron_block",
                                            "particle": B + "seared_bricks"},
                               "elements": [box([0, 12, 0], [16, 16, 16], {"down": st, "up": "#top", "north": st, "south": st, "west": st,
                                                                           "east": st}),
                                            box([4, 4, 4], [12, 12, 12], "#iron")] + legs})
    facing_states("tool_forge", B + "tool_forge")
    block_item("tool_forge")
    # the smith's forge: a brick hearth, its coal bed sunk in a rim, the firebox in front
    for lit in ("", "_lit"):
        br = "#side"
        model("block/smiths_forge" + lit, {"parent": "minecraft:block/block",
                                           "textures": {"side": B + "smiths_forge_side", "front": B + "smiths_forge_front" + lit,
                                                        "coals": B + "smiths_forge_top" + lit, "bottom": "minecraft:block/bricks",
                                                        "particle": B + "smiths_forge_side"},
                                           "elements": [box([0, 0, 0], [16, 12, 16], {"down": "#bottom", "up": "#coals", "north": "#front",
                                                                                      "south": br, "west": br, "east": br}),
                                                        box([0, 12, 0], [16, 15, 2], br), box([0, 12, 14], [16, 15, 16], br),
                                                        box([0, 12, 2], [2, 15, 14], br), box([14, 12, 2], [16, 15, 14], br)]})
    facing_states("smiths_forge", B + "smiths_forge", lit_model=B + "smiths_forge_lit")
    block_item("smiths_forge")
    model("block/smithing_anvil", {"parent": "minecraft:block/template_anvil", "textures": {
        "top": B + "smithing_anvil_top", "body": "minecraft:block/anvil", "particle": "minecraft:block/anvil"}})
    model("block/stone_anvil", {"parent": "minecraft:block/template_anvil", "textures": {
        "top": "minecraft:block/smooth_stone", "body": "minecraft:block/stone", "particle": "minecraft:block/stone"}})
    facing_states("smithing_anvil", B + "smithing_anvil", rot=ANVIL_ROT)
    facing_states("stone_anvil", B + "stone_anvil", rot=ANVIL_ROT)
    block_item("smithing_anvil")
    block_item("stone_anvil")
    # the molten metals: their fluid blocks (drawn by their fluid models), and how each looks pooled
    for m in MOLTEN:
        model("block/molten_" + m, {"textures": {"particle": B + "molten_%s_still" % m}})
        single_state("molten_" + m, B + "molten_" + m)
        model("block/molten_%s_look" % m, {"parent": "minecraft:block/cube_all", "textures": {"all": B + "molten_%s_still" % m}})
        single_state("molten_%s_look" % m, B + "molten_%s_look" % m)
    model("block/lava_look", {"parent": "minecraft:block/cube_all", "textures": {"all": "minecraft:block/lava_still"}})
    single_state("lava_look", B + "lava_look")
    for name in [a + "_block" for a in ALLOYS] + DECOR:
        model("block/" + name, {"parent": "minecraft:block/cube_all", "textures": {"all": B + name}})
        single_state(name, B + name)
        block_item(name)
    for base in STAIRS:
        tex = B + base
        stairs(base + "_stairs", tex)
        slab(base + "_slab", tex, B + base)
    # plate armour as worn: each material's
    for mat in MATERIALS:
        write("assets/%s/equipment/plate_%s.json" % (NS, mat), {"layers": {
            "humanoid": [{"texture": "%s:plate_%s" % (NS, mat)}], "humanoid_leggings": [{"texture": "%s:plate_%s" % (NS, mat)}]}})


def stairs(name, tex):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        model("block/" + name + kind, {"parent": "minecraft:block/" + parent, "textures": {"bottom": tex, "top": tex, "side": tex}})
    variants = {}
    fy = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, y0 in fy.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = B + name + ("" if shape == "straight" else "_inner" if shape.startswith("inner") else "_outer")
                y = y0
                if shape in ("inner_left", "outer_left"):
                    y = (y0 + 270) % 360
                v = {"model": m}
                if half == "top":
                    v["x"] = 180
                    if shape in ("inner_left", "outer_left"):
                        y = y0
                    elif shape in ("inner_right", "outer_right"):
                        y = (y0 + 90) % 360
                if y:
                    v["y"] = y
                if half == "top" or y:
                    v["uvlock"] = True
                variants["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = v
    write("assets/%s/blockstates/%s.json" % (NS, name), {"variants": variants})
    block_item(name)


def slab(name, tex, full):
    model("block/" + name, {"parent": "minecraft:block/slab", "textures": {"bottom": tex, "top": tex, "side": tex}})
    model("block/" + name + "_top", {"parent": "minecraft:block/slab_top", "textures": {"bottom": tex, "top": tex, "side": tex}})
    write("assets/%s/blockstates/%s.json" % (NS, name), {"variants": {"type=bottom": {"model": B + name}, "type=top": {"model": B + name + "_top"},
                                                                     "type=double": {"model": full}}})
    block_item(name)


def items():
    def plain(name, parent="minecraft:item/generated"):
        model("item/" + name, {"parent": parent, "textures": {"layer0": I + name}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": I + name}})

    names = ["grout", "seared_brick", "blank_pattern", "blank_sand_cast", "blank_red_sand_cast"] + [a + "_ingot" for a in ALLOYS] \
        + [a + "_nugget" for a in ALLOYS]
    for kind in ("", "sand_", "red_sand_"):
        names += [kind + c + "_cast" for c in ["ingot", "nugget"] + PARTS]
    for name in names:
        plain(name)
    for name in ["stone_smithing_hammer", "iron_smithing_hammer", "steel_smithing_hammer"]:
        plain(name, "minecraft:item/handheld")
    for m in MOLTEN:
        plain("molten_%s_bucket" % m)
    # the billet: tinted as hot as it is
    model("item/billet", {"parent": "minecraft:item/generated", "textures": {"layer0": I + "billet"}})
    write("assets/%s/items/billet.json" % NS, {"model": {"type": "minecraft:model", "model": I + "billet",
                                                         "tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": -6250336}]}})
    # parts: each material's own drawing
    for p in PARTS:
        cases = []
        for mat in MATERIALS:
            model("item/part/%s/%s" % (p, mat), {"parent": "minecraft:item/generated", "textures": {"layer0": I + "part/%s/%s" % (p, mat)}})
            cases.append({"when": mat, "model": {"type": "minecraft:model", "model": I + "part/%s/%s" % (p, mat)}})
        model("item/part/%s/plain" % p, {"parent": "minecraft:item/generated", "textures": {"layer0": I + "part/%s/plain" % p}})
        write("assets/%s/items/%s.json" % (NS, p), {"model": {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
                                                              "cases": cases,
                                                              "fallback": {"type": "minecraft:model", "model": I + "part/%s/plain" % p}}})
    # tools: a layer for each part, each in its own material (the tool's materials follow its parts); broken, no heads
    for t, layers in TOOLS.items():
        index = {slot: i for i, (slot, part) in enumerate(layers)}
        part_of = dict(layers)

        def layer(slot):
            cases = []
            for mat in MATERIALS:
                mid = "item/tool/%s/%s_%s" % (t, slot, mat)
                model(mid, {"parent": "minecraft:item/handheld", "textures": {"layer0": NS + ":" + mid}})
                cases.append({"when": mat, "model": {"type": "minecraft:model", "model": NS + ":" + mid}})
            return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index[slot], "cases": cases,
                    "fallback": cases[MATERIALS.index("iron")]["model"]}

        whole = {"type": "minecraft:composite", "models": [layer(s) for s in DRAW[t]]}
        broken = {"type": "minecraft:composite", "models": [layer(s) for s in DRAW[t] if part_of[s] not in HEADS]}
        write("assets/%s/items/%s.json" % (NS, t), {"model": {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
                                                              "on_true": broken, "on_false": whole}})
    for name in ["wooden_tongs", "iron_tongs"]:
        model("item/" + name, {"parent": "minecraft:item/handheld", "textures": {"layer0": I + name}})
        model("item/%s_loaded" % name, {"parent": "minecraft:item/handheld", "textures": {"layer0": I + name, "layer1": I + "tongs_piece"}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {
            "type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
            "on_true": {"type": "minecraft:model", "model": I + name + "_loaded",
                        "tints": [{"type": "minecraft:constant", "value": -1},
                                  {"type": "minecraft:custom_model_data", "index": 0, "default": -1}]},
            "on_false": {"type": "minecraft:model", "model": I + name}}})
    # what is gone
    for old in ("axe_head", "shovel_head", "sword_blade", "sword_guard", "hatchet", "shovel", "hammer"):
        remove("assets/%s/items/%s.json" % (NS, old))
        remove("assets/%s/models/item/%s.json" % (NS, old))
        remove("assets/%s/items/%s_cast.json" % (NS, old))
        remove("assets/%s/models/item/%s_cast.json" % (NS, old))
    for old in ("hammer", "hatchet", "pickaxe", "shovel", "sword"):
        remove("assets/%s/models/item/tool/%s.json" % (NS, old))
    for level in range(5):
        remove("assets/%s/models/block/seared_tank_%d.json" % (NS, level))
    for old in ("pick_head", "tool_handle", "tool_binding", "hammer_head"):
        remove("assets/%s/models/item/%s.json" % (NS, old))


BLOCKS = ["seared_bricks", "seared_stone", "seared_cobble", "seared_glass", "smeltery_controller", "seared_tank", "seared_drain", "seared_faucet",
          "casting_table", "casting_basin", "part_builder", "tool_station", "tool_forge", "smiths_forge", "smithing_anvil", "stone_anvil"] \
    + [a + "_block" for a in ALLOYS] + DECOR + [b + "_stairs" for b in STAIRS]
SLABS = [b + "_slab" for b in STAIRS]
WOODEN = ["part_builder", "tool_station"]


def loot_and_tags():
    for b in BLOCKS:
        write("data/%s/loot_table/blocks/%s.json" % (NS, b), {
            "type": "minecraft:block",
            "pools": [{"conditions": [{"condition": "minecraft:survives_explosion"}],
                       "entries": [{"type": "minecraft:item", "name": "%s:%s" % (NS, b)}], "rolls": 1.0}],
            "random_sequence": "%s:blocks/%s" % (NS, b)})
    for b in SLABS:
        write("data/%s/loot_table/blocks/%s.json" % (NS, b), {
            "type": "minecraft:block",
            "pools": [{"conditions": [{"condition": "minecraft:survives_explosion"}],
                       "entries": [{"type": "minecraft:item", "name": "%s:%s" % (NS, b), "functions": [
                           {"function": "minecraft:set_count", "count": 2.0, "conditions": [
                               {"condition": "minecraft:block_state_property", "block": "%s:%s" % (NS, b), "properties": {"type": "double"}}]}]}],
                       "rolls": 1.0}],
            "random_sequence": "%s:blocks/%s" % (NS, b)})
    # what each material is made of (any mod's items can be added; the common tags are taken in)
    def opt(t):
        return {"id": t, "required": False}

    sources = {"wood": ["#minecraft:planks"], "stone": ["#minecraft:stone_tool_materials", opt("#c:cobblestones")],
               "flint": ["minecraft:flint", opt("#c:gems/flint")], "bone": ["minecraft:bone", opt("#c:bones")], "cactus": ["minecraft:cactus"],
               "paper": ["minecraft:paper"], "prismarine": ["minecraft:prismarine_shard"], "end_stone": ["minecraft:end_stone", opt("#c:end_stones")],
               "netherrack": ["minecraft:netherrack", opt("#c:netherracks")], "blaze": ["minecraft:blaze_rod", opt("#c:rods/blaze")],
               "copper": ["minecraft:copper_ingot"], "iron": ["minecraft:iron_ingot"], "gold": ["minecraft:gold_ingot"],
               "netherite": ["minecraft:netherite_ingot"], "obsidian": ["minecraft:obsidian", opt("#c:obsidians")]}
    for a in ALLOYS:
        sources[a] = ["%s:%s_ingot" % (NS, a)]
    for m in MATERIALS:
        vals = sources.get(m, [])
        if m in CAST + COMPAT and m != "obsidian":
            vals = vals + [opt("#c:ingots/" + m)]
        write("data/%s/tags/item/materials/%s.json" % (NS, m), {"values": vals})
    walls = ["seared_bricks", "seared_stone", "seared_cobble", "seared_glass"] + DECOR
    write("data/%s/tags/block/smeltery_walls.json" % NS, {"values": ["%s:%s" % (NS, w) for w in walls]})
    for tool, names in (("pickaxe", [b for b in BLOCKS + SLABS if b not in WOODEN]), ("axe", WOODEN)):
        path = "data/minecraft/tags/block/mineable/%s.json" % tool
        tag = read(path) or {"values": []}
        for n in names:
            v = "%s:%s" % (NS, n)
            if v not in tag["values"]:
                tag["values"].append(v)
        write(path, tag)


def shaped(name, pattern, key, count=1, category="misc"):
    r = {"type": "minecraft:crafting_shaped", "category": category, "key": key, "pattern": pattern, "result": {"id": "%s:%s" % (NS, name)}}
    if count > 1:
        r["result"]["count"] = count
    write("data/%s/recipe/%s.json" % (NS, name), r)


def recipes():
    w = NS + ":"
    write("data/%s/recipe/grout.json" % NS, {"type": "minecraft:crafting_shapeless", "category": "building",
                                             "ingredients": ["minecraft:clay_ball", "#minecraft:sand", "minecraft:gravel"],
                                             "result": {"id": w + "grout", "count": 2}})
    write("data/%s/recipe/seared_brick.json" % NS, {"type": "minecraft:smelting", "category": "misc", "experience": 0.3,
                                                    "ingredient": w + "grout", "result": {"id": w + "seared_brick"}})
    write("data/%s/recipe/seared_stone.json" % NS, {"type": "minecraft:smelting", "category": "blocks", "experience": 0.1,
                                                    "ingredient": w + "seared_cobble", "result": {"id": w + "seared_stone"}})
    sb = w + "seared_brick"
    shaped("seared_bricks", ["BB", "BB"], {"B": sb}, category="building")
    shaped("seared_cobble", ["BBB", "B B", "BBB"], {"B": sb}, count=2, category="building")
    shaped("seared_glass", [" B ", "BGB", " B "], {"B": sb, "G": "minecraft:glass"}, category="building")
    shaped("smeltery_controller", ["BBB", "BFB", "BBB"], {"B": sb, "F": "minecraft:furnace"})
    shaped("seared_tank", ["BBB", "BGB", "BBB"], {"B": sb, "G": "minecraft:glass"})
    shaped("seared_drain", ["B B", "B B", "B B"], {"B": sb})
    shaped("seared_faucet", ["B B", " B "], {"B": sb}, count=2)
    shaped("casting_table", ["BBB", "B B", "B B"], {"B": sb})
    shaped("casting_basin", ["B B", "B B", "BBB"], {"B": sb})
    shaped("blank_pattern", ["PS", "SP"], {"P": "#minecraft:planks", "S": "minecraft:stick"}, count=4)
    shaped("part_builder", ["P", "L"], {"P": w + "blank_pattern", "L": "#minecraft:logs"})
    shaped("tool_station", ["P", "T"], {"P": w + "blank_pattern", "T": "minecraft:crafting_table"})
    shaped("tool_forge", ["BBB", "ITI", "I I"], {"B": w + "seared_bricks", "I": "minecraft:iron_block", "T": w + "tool_station"})
    shaped("smiths_forge", ["BBB", "BFB", "BBB"], {"B": "minecraft:brick", "F": "minecraft:furnace"})
    write("data/%s/recipe/blank_sand_cast.json" % NS, {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                       "ingredients": ["minecraft:sand", "minecraft:sand", "minecraft:clay_ball"],
                                                       "result": {"id": w + "blank_sand_cast", "count": 4}})
    write("data/%s/recipe/blank_red_sand_cast.json" % NS, {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                           "ingredients": ["minecraft:red_sand", "minecraft:red_sand", "minecraft:clay_ball"],
                                                           "result": {"id": w + "blank_red_sand_cast", "count": 4}})
    for a in ALLOYS:
        shaped(a + "_block", ["III", "III", "III"], {"I": w + a + "_ingot"}, category="building")
        write("data/%s/recipe/%s_ingot_from_block.json" % (NS, a), {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                                   "ingredients": [w + a + "_block"], "result": {"id": w + a + "_ingot", "count": 9}})
        write("data/%s/recipe/%s_ingot_from_nuggets.json" % (NS, a), {"type": "minecraft:crafting_shaped", "category": "misc",
                                                                     "key": {"N": w + a + "_nugget"}, "pattern": ["NNN", "NNN", "NNN"],
                                                                     "result": {"id": w + a + "_ingot"}})
        write("data/%s/recipe/%s_nugget.json" % (NS, a), {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                          "ingredients": [w + a + "_ingot"], "result": {"id": w + a + "_nugget", "count": 9}})
    shaped("seared_paver", ["SS", "SS"], {"S": w + "seared_stone"}, count=4, category="building")
    shaped("seared_tiles", ["PP", "PP"], {"P": w + "seared_paver"}, count=4, category="building")
    shaped("seared_fancy_bricks", ["S", "S"], {"S": w + "seared_bricks_slab"}, category="building")
    shaped("seared_triangle_bricks", ["TT", "TT"], {"T": w + "seared_tiles"}, count=4, category="building")
    for base in STAIRS:
        shaped(base + "_stairs", ["B  ", "BB ", "BBB"], {"B": w + base}, count=4, category="building")
        shaped(base + "_slab", ["BBB"], {"B": w + base}, count=6, category="building")
        for out, n in ((base + "_stairs", 1), (base + "_slab", 2)):
            write("data/%s/recipe/%s_from_stonecutting.json" % (NS, out), {"type": "minecraft:stonecutting", "ingredient": w + base,
                                                                           "result": {"id": w + out, "count": n}})
    shaped("wooden_tongs", [" S ", "SSS", " S "], {"S": "minecraft:stick"}, category="equipment")
    shaped("iron_tongs", ["I I", " I ", "S S"], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, category="equipment")
    for name, m in (("stone_smithing_hammer", "#minecraft:stone_tool_materials"), ("iron_smithing_hammer", "minecraft:iron_ingot"),
                    ("steel_smithing_hammer", w + "steel_ingot")):
        shaped(name, ["CCC", "CSC", " S "], {"C": m, "S": "minecraft:stick"}, category="equipment")


def words(s):
    return " ".join(x.capitalize() for x in s.split("_"))


LANG = {
    "item.wildminds.blank_sand_cast": "Blank Sand Cast",
    "item.wildminds.blank_red_sand_cast": "Blank Red Sand Cast",
    "item.wildminds.plate_helmet": "Plate Helmet",
    "item.wildminds.plate_chestplate": "Plate Chestplate",
    "item.wildminds.plate_leggings": "Plate Leggings",
    "item.wildminds.plate_boots": "Plate Boots",
    "smithing.wildminds.cast.sand": "Sand: used up in one casting; too weak for the hottest metals",
    "smithing.wildminds.cast.red_sand": "Red sand: used up in one casting",
    "smithing.wildminds.special.vein": "Mines a whole vein of ore at once",
    "smithing.wildminds.special.bonk": "Knocks what it hits well back",
    "smithing.wildminds.special.armor": "Armour: put together at a tool station from plating and maille",
    "smithing.wildminds.gui.station.does.scythe": "Harvests crops five by five; cuts leaves three by three.",
    "smithing.wildminds.gui.station.does.vein_hammer": "Mines a whole vein of ore at once.",
    "smithing.wildminds.gui.station.does.rapier": "Swift, light thrusts.",
    "smithing.wildminds.gui.station.does.katana": "A long blade: heavy sweeping cuts.",
    "smithing.wildminds.gui.station.does.frying_pan": "Bonk. Knocks things flying.",
    "smithing.wildminds.gui.station.does.battlesign": "A sign to hit things with. Knocks them back.",
    "smithing.wildminds.gui.station.does.plate_helmet": "Plate armour: protection from its plating, durability from both.",
    "smithing.wildminds.gui.station.does.plate_chestplate": "Plate armour: protection from its plating, durability from both.",
    "smithing.wildminds.gui.station.does.plate_leggings": "Plate armour: protection from its plating, durability from both.",
    "smithing.wildminds.gui.station.does.plate_boots": "Plate armour: protection from its plating, durability from both.",
    "trait.wildminds.prickly": "Prickly",
    "trait.wildminds.writable": "Writable",
    "trait.wildminds.aquadynamic": "Aquadynamic",
    "trait.wildminds.alien": "Alien",
    "trait.wildminds.hellish": "Hellish",
    "trait.wildminds.autosmelt": "Autosmelt",
    "trait.wildminds.duritae": "Duritae",
    "trait.wildminds.lightweight": "Lightweight",
    "trait.wildminds.holy": "Holy",
    "trait.wildminds.heavy": "Heavy",
    "trait.wildminds.radiant": "Radiant",
    "itemGroup.wildminds.smithing": "Wild Minds Smithing",
    "block.wildminds.seared_stone": "Seared Stone",
    "block.wildminds.seared_cobble": "Seared Cobblestone",
    "block.wildminds.seared_glass": "Seared Glass",
    "block.wildminds.tool_forge": "Tool Forge",
    "item.wildminds.blank_pattern": "Blank Pattern",
    "item.wildminds.pig_iron_ingot": "Pig Iron Ingot",
    "item.wildminds.hepatizon_ingot": "Hepatizon Ingot",
    "item.wildminds.sword": "Sword",
    "material.wildminds.pig_iron": "Pig Iron",
    "material.wildminds.hepatizon": "Hepatizon",
    "trait.wildminds.tasty": "Tasty",
    "trait.wildminds.insatiable": "Insatiable",
    "modifier.wildminds.expanded": "Expanded",
    "smithing.wildminds.slots": "Upgrades: %s free of %s; abilities: %s free of %s",
    "smithing.wildminds.special.area": "Breaks three by three (crouch to break one)",
    "smithing.wildminds.special.fell": "Fells whole trees",
    "smithing.wildminds.special.harvest": "Harvests and replants crops three by three; shears",
    "smithing.wildminds.special.behead": "May take its kill's head",
    "smithing.wildminds.modifier.no_ability": "No free ability slots (another comes at level four).",
    "smithing.wildminds.smeltery.bucket_short": "There isn't a bucket's worth of the bottom metal.",
    "smithing.wildminds.gui.builder.choose": "Choose a part.",
    "smithing.wildminds.gui.builder.pattern": "Put a blank pattern in.",
    "smithing.wildminds.gui.builder.material": "Put in planks, cobblestone, flint or bone.",
    "smithing.wildminds.gui.builder.cast": "Metal parts are cast in a smeltery, or forged on an anvil.",
    "smithing.wildminds.gui.builder.more": "Not enough material.",
    "smithing.wildminds.gui.builder.cost": "Takes %s (you have %s)",
    "smithing.wildminds.gui.builder.cost_only": "Takes %s",
    "smithing.wildminds.gui.head": "Head: durability %s, speed %s, attack %s, mines as %s",
    "smithing.wildminds.gui.handle": "Handle: durability x%s, speed x%s, attack x%s",
    "smithing.wildminds.gui.extra": "Binding: +%s durability",
    "smithing.wildminds.gui.station.two_tools": "One tool at a time.",
    "smithing.wildminds.gui.station.not_part": "Only tool parts make a tool.",
    "smithing.wildminds.gui.station.no_tool": "Those parts don't make a tool.",
    "smithing.wildminds.gui.station.more": "Lay in the rest of its parts.",
    "smithing.wildminds.gui.station.needs_forge": "A broad tool: put it together at a tool forge.",
    "smithing.wildminds.gui.station.wrong_repair": "Mend it with its head's material.",
    "smithing.wildminds.gui.station.not_modifier": "That isn't a modifier or a mending material.",
    "smithing.wildminds.gui.smeltery.broken": "Not whole",
    "smithing.wildminds.gui.smeltery.amount": "%s mB (%s ingots, %s nuggets)",
    "smithing.wildminds.gui.smeltery.first": "Pours first",
    "smithing.wildminds.gui.smeltery.click": "Click to pour this first",
    "smithing.wildminds.gui.smeltery.capacity": "Holds %s mB",
    "smithing.wildminds.gui.smeltery.fuel": "Lava: %s mB",
    "smithing.wildminds.gui.station.does.pickaxe": "Mines stone and ore.",
    "smithing.wildminds.gui.station.does.sledge_hammer": "Mines stone three by three.",
    "smithing.wildminds.gui.station.does.mattock": "Chops and digs: axe and shovel in one.",
    "smithing.wildminds.gui.station.does.pickadze": "Mines and digs: pickaxe and shovel in one.",
    "smithing.wildminds.gui.station.does.excavator": "Digs earth three by three.",
    "smithing.wildminds.gui.station.does.hand_axe": "Chops wood, strips logs, and hits hard.",
    "smithing.wildminds.gui.station.does.broad_axe": "Fells whole trees.",
    "smithing.wildminds.gui.station.does.kama": "Harvests crops three by three, cuts leaves, shears.",
    "smithing.wildminds.gui.station.does.dagger": "Quick, light stabs.",
    "smithing.wildminds.gui.station.does.sword": "A sword: it sweeps.",
    "smithing.wildminds.gui.station.does.cleaver": "Heavy blows; may take its kill's head.",
}


def lang():
    path = "assets/%s/lang/en_us.json" % NS
    data = read(path) or {}
    for k in [k for k in data if k.startswith(("item.wildminds.hatchet", "item.wildminds.shovel", "item.wildminds.hammer", "item.wildminds.axe_head",
                                               "item.wildminds.shovel_head", "item.wildminds.sword_blade", "item.wildminds.sword_guard"))]:
        del data[k]
    for p in PARTS:
        data["item.wildminds." + p] = words(p)
        data["item.wildminds.%s_cast" % p] = words(p) + " Cast"
    for t in TOOLS:
        data.setdefault("item.wildminds." + t, words(t))
    data["item.wildminds.sword"] = "Sword"
    for m in MOLTEN:
        data["block.wildminds.molten_" + m] = "Molten " + words(m)
        data["item.wildminds.molten_%s_bucket" % m] = "Bucket of Molten " + words(m)
        data.setdefault("molten.wildminds." + m, "Molten " + words(m))
    for m in MATERIALS:
        data.setdefault("material.wildminds." + m, words(m))
    data["material.wildminds.aluminum"] = "Aluminium"
    for kind, word in (("sand_", "Sand "), ("red_sand_", "Red Sand ")):
        for c in ["ingot", "nugget"] + PARTS:
            data["item.wildminds.%s%s_cast" % (kind, c)] = word + words(c) + " Cast"
    data["item.wildminds.nugget_cast"] = "Nugget Cast"
    for a in ALLOYS:
        data["item.wildminds.%s_nugget" % a] = words(a) + " Nugget"
        data["block.wildminds.%s_block" % a] = "Block of " + words(a)
    for d in DECOR:
        data["block.wildminds." + d] = words(d)
    for b in STAIRS:
        data["block.wildminds.%s_stairs" % b] = words(b).replace("Bricks", "Brick") + " Stairs"
        data["block.wildminds.%s_slab" % b] = words(b).replace("Bricks", "Brick") + " Slab"
    data["molten.wildminds.slime"] = "Liquid Slime"
    data["molten.wildminds.blood"] = "Blood"
    data["item.wildminds.molten_blood_bucket"] = "Bucket of Blood"
    data["item.wildminds.molten_slime_bucket"] = "Bucket of Liquid Slime"
    data.update(LANG)
    write(path, data)


if __name__ == "__main__":
    blocks()
    items()
    loot_and_tags()
    recipes()
    lang()
    print("written")
