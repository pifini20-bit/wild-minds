#!/usr/bin/env python3
"""Writes the smithing blocks' and items' data and assets: block states and models, item models (the parts and tools
tinted by their materials), loot tables, recipes, tool tags, and the English names and messages.

Run from the wildminds folder: python3 tools/smithing_data.py
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
NS = "wildminds"
GREY = -6250336  # 0xFFA0A0A0: an untinted part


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


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
# (the game's anvil model faces the other way)
ANVIL_ROT = {"north": 180, "east": 270, "south": 0, "west": 90}


def facing_states(name, model, rot=ROT, lit_model=None):
    variants = {}
    for f, y in rot.items():
        if lit_model is None:
            v = {"model": model}
            if y:
                v["y"] = y
            variants["facing=" + f] = v
        else:
            for lit in ("false", "true"):
                v = {"model": lit_model if lit == "true" else model}
                if y:
                    v["y"] = y
                variants["facing=%s,lit=%s" % (f, lit)] = v
    write("assets/%s/blockstates/%s.json" % (NS, name), {"variants": variants})


def block_item(name, model=None):
    write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": model or "%s:block/%s" % (NS, name)}})


def model(name, data):
    write("assets/%s/models/%s.json" % (NS, name), data)


def el(frm, to, tex, faces=("down", "up", "north", "south", "west", "east"), up=None):
    f = {}
    for face in faces:
        f[face] = {"texture": up if face == "up" and up else tex}
    return {"from": frm, "to": to, "faces": f}


def blocks():
    s = "%s:block/" % NS
    model("block/seared_bricks", {"parent": "minecraft:block/cube_all", "textures": {"all": s + "seared_bricks"}})
    write("assets/%s/blockstates/seared_bricks.json" % NS, {"variants": {"": {"model": s + "seared_bricks"}}})
    block_item("seared_bricks")
    for lit in ("", "_lit"):
        model("block/smeltery_controller" + lit, {"parent": "minecraft:block/orientable", "textures": {
            "top": s + "seared_stone", "side": s + "seared_bricks", "front": s + "smeltery_controller_front" + lit}})
        model("block/smiths_forge" + lit, {"parent": "minecraft:block/orientable_with_bottom", "textures": {
            "top": s + "smiths_forge_top" + lit, "bottom": "minecraft:block/bricks", "side": s + "smiths_forge_side",
            "front": s + "smiths_forge_front" + lit}})
    facing_states("smeltery_controller", s + "smeltery_controller", lit_model=s + "smeltery_controller_lit")
    facing_states("smiths_forge", s + "smiths_forge", lit_model=s + "smiths_forge_lit")
    block_item("smeltery_controller")
    block_item("smiths_forge")
    # the tank: its window shows its lava
    variants = {}
    for level in range(5):
        model("block/seared_tank_%d" % level, {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "side": s + "seared_tank_%d" % level, "top": s + "seared_stone", "bottom": s + "seared_stone"}})
        variants["level=%d" % level] = {"model": s + "seared_tank_%d" % level}
    write("assets/%s/blockstates/seared_tank.json" % NS, {"variants": variants})
    block_item("seared_tank", s + "seared_tank_0")
    model("block/seared_drain", {"parent": "minecraft:block/orientable", "textures": {
        "top": s + "seared_stone", "side": s + "seared_bricks", "front": s + "seared_drain_front"}})
    facing_states("seared_drain", s + "seared_drain")
    block_item("seared_drain")
    # the faucet: a spout, open at the front, against the drain behind it
    st = "#stone"
    model("block/seared_faucet", {"parent": "minecraft:block/block", "textures": {"stone": s + "seared_stone", "particle": s + "seared_stone"},
                                  "elements": [el([4, 4, 6], [12, 6, 16], st), el([4, 6, 6], [5, 10, 16], st), el([11, 6, 6], [12, 10, 16], st)],
                                  "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.8, 0.8, 0.8]}}})
    facing_states("seared_faucet", s + "seared_faucet")
    block_item("seared_faucet")
    # the casting table: a seared top with a well in it, on four legs
    legs = [el([0, 0, 0], [4, 10, 4], st), el([12, 0, 0], [16, 10, 4], st), el([0, 0, 12], [4, 10, 16], st), el([12, 0, 12], [16, 10, 16], st)]
    model("block/casting_table", {"parent": "minecraft:block/block", "textures": {"stone": s + "seared_stone", "top": s + "casting_table_top",
                                                                                  "particle": s + "seared_stone"},
                                  "elements": [el([0, 10, 0], [16, 16, 16], st, up="#top")] + legs})
    facing_states("casting_table", s + "casting_table")
    block_item("casting_table")
    # the casting basin: a seared basin
    b = "#bricks"
    model("block/casting_basin", {"parent": "minecraft:block/block", "textures": {"stone": s + "seared_stone", "bricks": s + "seared_bricks",
                                                                                  "particle": s + "seared_bricks"},
                                  "elements": [el([0, 0, 0], [16, 3, 16], st), el([0, 3, 0], [16, 16, 2], b), el([0, 3, 14], [16, 16, 16], b),
                                               el([0, 3, 2], [2, 16, 14], b), el([14, 3, 2], [16, 16, 14], b)]})
    facing_states("casting_basin", s + "casting_basin")
    block_item("casting_basin")
    # the part builder and the tool station: wooden tables
    for name, top in (("part_builder", "part_builder_top"), ("tool_station", "tool_station_top")):
        w = "#wood"
        model("block/" + name, {"parent": "minecraft:block/block", "textures": {"wood": "minecraft:block/oak_planks", "top": s + top,
                                                                                "log": "minecraft:block/oak_log", "particle": "minecraft:block/oak_planks"},
                                "elements": [el([0, 12, 0], [16, 16, 16], w, up="#top"), el([1, 0, 1], [4, 12, 4], "#log"),
                                             el([12, 0, 1], [15, 12, 4], "#log"), el([1, 0, 12], [4, 12, 15], "#log"),
                                             el([12, 0, 12], [15, 12, 15], "#log")]})
        facing_states(name, s + name)
        block_item(name)
    # the anvils, on the game's own anvil model
    model("block/smithing_anvil", {"parent": "minecraft:block/template_anvil", "textures": {
        "top": s + "smithing_anvil_top", "body": "minecraft:block/anvil", "particle": "minecraft:block/anvil"}})
    model("block/stone_anvil", {"parent": "minecraft:block/template_anvil", "textures": {
        "top": "minecraft:block/smooth_stone", "body": "minecraft:block/stone", "particle": "minecraft:block/stone"}})
    facing_states("smithing_anvil", s + "smithing_anvil", rot=ANVIL_ROT)
    facing_states("stone_anvil", s + "stone_anvil", rot=ANVIL_ROT)
    block_item("smithing_anvil")
    block_item("stone_anvil")


PARTS = ["pick_head", "axe_head", "shovel_head", "sword_blade", "hammer_head", "tool_handle", "tool_binding", "sword_guard"]
TOOLS = ["pickaxe", "hatchet", "shovel", "sword", "hammer"]


def items():
    i = "%s:item/" % NS
    plain = ["grout", "seared_brick", "rose_gold_ingot", "amethyst_bronze_ingot", "steel_ingot", "slimesteel_ingot"]
    plain += [c + "_cast" for c in ["ingot", "nugget"] + PARTS]
    for name in plain:
        model("item/" + name, {"parent": "minecraft:item/generated", "textures": {"layer0": i + name}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": i + name}})
    for name in ["stone_smithing_hammer", "iron_smithing_hammer", "steel_smithing_hammer"]:
        model("item/" + name, {"parent": "minecraft:item/handheld", "textures": {"layer0": i + name}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": i + name}})
    cmd = lambda n, d=GREY: {"type": "minecraft:custom_model_data", "index": n, "default": d}
    for name in PARTS + ["billet"]:
        model("item/" + name, {"parent": "minecraft:item/generated", "textures": {"layer0": i + name}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {"type": "minecraft:model", "model": i + name, "tints": [cmd(0)]}})
    for t in TOOLS:
        model("item/tool/" + t, {"parent": "minecraft:item/handheld", "textures": {
            "layer0": i + "tool/%s_handle" % t, "layer1": i + "tool/%s_head" % t, "layer2": i + "tool/%s_extra" % t}})
        write("assets/%s/items/%s.json" % (NS, t), {"model": {"type": "minecraft:model", "model": i + "tool/" + t,
                                                               "tints": [cmd(0, -6332593), cmd(1), cmd(2)]}})
    for name in ["wooden_tongs", "iron_tongs"]:
        model("item/" + name, {"parent": "minecraft:item/handheld", "textures": {"layer0": i + name}})
        model("item/%s_loaded" % name, {"parent": "minecraft:item/handheld", "textures": {"layer0": i + name, "layer1": i + "tongs_piece"}})
        write("assets/%s/items/%s.json" % (NS, name), {"model": {
            "type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
            "on_true": {"type": "minecraft:model", "model": i + name + "_loaded",
                        "tints": [{"type": "minecraft:constant", "value": -1}, cmd(0, -1)]},
            "on_false": {"type": "minecraft:model", "model": i + name}}})


BLOCKS = ["seared_bricks", "smeltery_controller", "seared_tank", "seared_drain", "seared_faucet", "casting_table", "casting_basin",
          "part_builder", "tool_station", "smiths_forge", "smithing_anvil", "stone_anvil"]
WOODEN = ["part_builder", "tool_station"]


def loot_and_tags():
    for b in BLOCKS:
        write("data/%s/loot_table/blocks/%s.json" % (NS, b), {
            "type": "minecraft:block",
            "pools": [{"conditions": [{"condition": "minecraft:survives_explosion"}],
                       "entries": [{"type": "minecraft:item", "name": "%s:%s" % (NS, b)}], "rolls": 1.0}],
            "random_sequence": "%s:blocks/%s" % (NS, b)})
    for tool, names in (("pickaxe", [b for b in BLOCKS if b not in WOODEN]), ("axe", WOODEN)):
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
    sb = w + "seared_brick"
    shaped("seared_bricks", ["BB", "BB"], {"B": sb}, category="building")
    shaped("smeltery_controller", ["BBB", "BFB", "BBB"], {"B": sb, "F": "minecraft:furnace"})
    shaped("seared_tank", ["BBB", "BGB", "BBB"], {"B": sb, "G": "minecraft:glass"})
    shaped("seared_drain", ["B B", "B B", "B B"], {"B": sb})
    shaped("seared_faucet", ["B B", " B "], {"B": sb}, count=2)
    shaped("casting_table", ["BBB", "B B", "B B"], {"B": sb})
    shaped("casting_basin", ["B B", "B B", "BBB"], {"B": sb})
    shaped("part_builder", ["P", "L"], {"P": "minecraft:paper", "L": "#minecraft:logs"})
    shaped("tool_station", ["F", "T"], {"F": "minecraft:flint", "T": "minecraft:crafting_table"})
    shaped("smiths_forge", ["BBB", "BFB", "BBB"], {"B": "minecraft:brick", "F": "minecraft:furnace"})
    shaped("wooden_tongs", [" S ", "SSS", " S "], {"S": "minecraft:stick"}, category="equipment")
    shaped("iron_tongs", ["I I", " I ", "S S"], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, category="equipment")
    for name, m in (("stone_smithing_hammer", "#minecraft:stone_tool_materials"), ("iron_smithing_hammer", "minecraft:iron_ingot"),
                    ("steel_smithing_hammer", w + "steel_ingot")):
        shaped(name, ["CCC", "CSC", " S "], {"C": m, "S": "minecraft:stick"}, category="equipment")


LANG = {
    "itemGroup.wildminds.smithing": "Wild Minds Smithing",
    "block.wildminds.seared_bricks": "Seared Bricks",
    "block.wildminds.smeltery_controller": "Smeltery Controller",
    "block.wildminds.seared_tank": "Seared Tank",
    "block.wildminds.seared_drain": "Seared Drain",
    "block.wildminds.seared_faucet": "Seared Faucet",
    "block.wildminds.casting_table": "Casting Table",
    "block.wildminds.casting_basin": "Casting Basin",
    "block.wildminds.part_builder": "Part Builder",
    "block.wildminds.tool_station": "Tool Station",
    "block.wildminds.smiths_forge": "Smith's Forge",
    "block.wildminds.smithing_anvil": "Smithing Anvil",
    "block.wildminds.stone_anvil": "Stone Anvil",
    "item.wildminds.grout": "Grout",
    "item.wildminds.seared_brick": "Seared Brick",
    "item.wildminds.rose_gold_ingot": "Rose Gold Ingot",
    "item.wildminds.amethyst_bronze_ingot": "Amethyst Bronze Ingot",
    "item.wildminds.steel_ingot": "Steel Ingot",
    "item.wildminds.slimesteel_ingot": "Slimesteel Ingot",
    "item.wildminds.billet": "Billet",
    "item.wildminds.wooden_tongs": "Wooden Tongs",
    "item.wildminds.iron_tongs": "Iron Tongs",
    "item.wildminds.stone_smithing_hammer": "Stone Smithing Hammer",
    "item.wildminds.iron_smithing_hammer": "Iron Smithing Hammer",
    "item.wildminds.steel_smithing_hammer": "Steel Smithing Hammer",
    "item.wildminds.pick_head": "Pick Head",
    "item.wildminds.axe_head": "Axe Head",
    "item.wildminds.shovel_head": "Shovel Head",
    "item.wildminds.sword_blade": "Sword Blade",
    "item.wildminds.hammer_head": "Hammer Head",
    "item.wildminds.tool_handle": "Tool Handle",
    "item.wildminds.tool_binding": "Tool Binding",
    "item.wildminds.sword_guard": "Sword Guard",
    "item.wildminds.ingot_cast": "Ingot Cast",
    "item.wildminds.pick_head_cast": "Pick Head Cast",
    "item.wildminds.axe_head_cast": "Axe Head Cast",
    "item.wildminds.shovel_head_cast": "Shovel Head Cast",
    "item.wildminds.sword_blade_cast": "Sword Blade Cast",
    "item.wildminds.hammer_head_cast": "Hammer Head Cast",
    "item.wildminds.tool_handle_cast": "Tool Handle Cast",
    "item.wildminds.tool_binding_cast": "Tool Binding Cast",
    "item.wildminds.sword_guard_cast": "Sword Guard Cast",
    "item.wildminds.nugget_cast": "Nugget Cast",
    "item.wildminds.pickaxe": "Pickaxe",
    "item.wildminds.hatchet": "Hatchet",
    "item.wildminds.shovel": "Shovel",
    "item.wildminds.sword": "Broadsword",
    "item.wildminds.hammer": "Hammer",
    "item.wildminds.part.named": "%s %s",
    "item.wildminds.tool.named": "%s %s",
    "item.wildminds.tool.broken": "Broken %s",
    "material.wildminds.wood": "Wooden",
    "material.wildminds.stone": "Stone",
    "material.wildminds.flint": "Flint",
    "material.wildminds.bone": "Bone",
    "material.wildminds.copper": "Copper",
    "material.wildminds.iron": "Iron",
    "material.wildminds.gold": "Golden",
    "material.wildminds.rose_gold": "Rose Gold",
    "material.wildminds.amethyst_bronze": "Amethyst Bronze",
    "material.wildminds.steel": "Steel",
    "material.wildminds.slimesteel": "Slimesteel",
    "material.wildminds.netherite": "Netherite",
    "trait.wildminds.ecological": "Ecological",
    "trait.wildminds.stonebound": "Stonebound",
    "trait.wildminds.jagged": "Jagged",
    "trait.wildminds.splintering": "Splintering",
    "trait.wildminds.dwarven": "Dwarven",
    "trait.wildminds.magnetic": "Magnetic",
    "trait.wildminds.lustrous": "Lustrous",
    "trait.wildminds.enhanced": "Enhanced",
    "trait.wildminds.crystalline": "Crystalline",
    "trait.wildminds.sturdy": "Sturdy",
    "trait.wildminds.overslime": "Overslime",
    "trait.wildminds.fireproof": "Fireproof",
    "modifier.wildminds.haste": "Haste",
    "modifier.wildminds.sharpness": "Sharpness",
    "modifier.wildminds.luck": "Luck",
    "modifier.wildminds.silky": "Silky",
    "modifier.wildminds.reinforced": "Reinforced",
    "modifier.wildminds.fiery": "Fiery",
    "modifier.wildminds.knockback": "Knockback",
    "modifier.wildminds.diamond": "Diamond",
    "modifier.wildminds.emerald": "Emerald",
    "modifier.wildminds.netherite": "Netherite",
    "molten.wildminds.iron": "Molten Iron",
    "molten.wildminds.gold": "Molten Gold",
    "molten.wildminds.copper": "Molten Copper",
    "molten.wildminds.netherite": "Molten Netherite",
    "molten.wildminds.rose_gold": "Molten Rose Gold",
    "molten.wildminds.amethyst_bronze": "Molten Amethyst Bronze",
    "molten.wildminds.steel": "Molten Steel",
    "molten.wildminds.slimesteel": "Molten Slimesteel",
    "molten.wildminds.amethyst": "Molten Amethyst",
    "molten.wildminds.slime": "Liquid Slime",
    "molten.wildminds.coal": "Molten Coal",
    "molten.wildminds.debris": "Molten Debris",
    # tools
    "smithing.wildminds.unmade": "Put together at a tool station from parts",
    "smithing.wildminds.broken_hint": "Broken: mend it at a tool station with its head's material",
    "smithing.wildminds.durability": "Durability: %s / %s",
    "smithing.wildminds.mining": "Mines as %s, speed %s",
    "smithing.wildminds.level": "Level %s (%s / %s experience)",
    "smithing.wildminds.level_max": "Level %s (the highest)",
    "smithing.wildminds.slots": "Modifier slots: %s free of %s",
    "smithing.wildminds.broke": "Your %s is worn out! Mend it at a tool station.",
    "smithing.wildminds.level_up": "Your %s reached level %s: one more modifier slot!",
    "smithing.wildminds.part.head": "As a head: durability %s, speed %s, attack %s, mines as %s",
    "smithing.wildminds.part.handle": "As a handle: durability x%s, speed x%s, attack x%s",
    "smithing.wildminds.part.extra": "As a binding or guard: +%s durability",
    "smithing.wildminds.part.used": "For: %s",
    "smithing.wildminds.grade": "%s work (forge %s, anvil %s)",
    "smithing.wildminds.grade.unpolished": "Unpolished: polish it at a grindstone",
    "smithing.wildminds.grade.maker": "Made by %s",
    # the smeltery
    "smithing.wildminds.smeltery.not_whole": "The smeltery isn't whole.",
    "smithing.wildminds.smeltery.not_hollow": "Behind the controller must be the smeltery's hollow (air), walled with seared blocks.",
    "smithing.wildminds.smeltery.floor": "The hollow needs a floor of seared bricks under it.",
    "smithing.wildminds.smeltery.wall": "The walls round the hollow have a gap: seared bricks, tanks, drains and the controller all round.",
    "smithing.wildminds.smeltery.no_tank": "No seared tank in its walls: it has nothing to burn.",
    "smithing.wildminds.smeltery.no_drain": "No drain in its walls: no way for the metal out.",
    "smithing.wildminds.smeltery.whole": "Smeltery %sx%sx%s: %s of %s slots melting, %s mB of lava",
    "smithing.wildminds.smeltery.melting": "Melting:",
    "smithing.wildminds.smeltery.empty": "Nothing molten in it.",
    "smithing.wildminds.smeltery.molten": "Molten (%s of %s mB):",
    "smithing.wildminds.smeltery.pours_first": "Pours first: %s (crouch and use it with an empty hand to change)",
    "smithing.wildminds.smeltery.full": "The smeltery is too full for that.",
    "smithing.wildminds.smeltery.slots_full": "All %s slots are melting something.",
    "smithing.wildminds.smeltery.wont_melt": "%s won't melt.",
    "smithing.wildminds.smeltery.no_fuel": "Put lava in a seared tank in its walls to melt it.",
    "smithing.wildminds.smeltery.recycled": "Melted back down into %s.",
    "smithing.wildminds.tank.full": "The tank is full.",
    "smithing.wildminds.tank.level": "Lava: %s / %s mB",
    "smithing.wildminds.faucet.no_drain": "A faucet pours from a seared drain in a smeltery's wall, behind it.",
    "smithing.wildminds.faucet.empty": "There's nothing molten in the smeltery.",
    "smithing.wildminds.faucet.no_cast": "Put a casting table or basin under the faucet.",
    "smithing.wildminds.casting.busy": "Take what's on it first.",
    "smithing.wildminds.casting.other": "There's another metal in it.",
    "smithing.wildminds.casting.no_cast": "Put a cast on the table (or an ingot or part, and pour gold round it to make one).",
    "smithing.wildminds.casting.cannot": "That metal can't be cast into this.",
    "smithing.wildminds.casting.cooling": "It's still cooling.",
    "smithing.wildminds.casting.basin": "Pour a block's worth of metal in to cast a block.",
    "smithing.wildminds.casting.hint": "Put a cast on it, then pour metal in with a faucet.",
    "smithing.wildminds.casting.cast_set": "Cast set. Pour metal in with the faucet above.",
    "smithing.wildminds.casting.pattern_set": "Pour molten gold round it to make a cast of it.",
    "smithing.wildminds.cast.takes": "Takes %s mB of molten metal",
    # the part builder and the tool station
    "smithing.wildminds.builder.pattern": "Pattern: %s (%s of a material)",
    "smithing.wildminds.builder.needs": "It takes %s %s.",
    "smithing.wildminds.builder.metal": "Metal parts are cast in a smeltery, or forged on an anvil.",
    "smithing.wildminds.station.hint": "Lay parts on it to put a tool together, or a tool to add modifiers and mend it.",
    "smithing.wildminds.station.busy": "There's something on it already.",
    "smithing.wildminds.station.ready": "A %s! Use it with an empty hand to put it together.",
    "smithing.wildminds.station.more": "Lay the other parts on it.",
    "smithing.wildminds.station.made": "You put together a %s.",
    "smithing.wildminds.station.tool": "Modifier slots: %s free of %s. Use it with a modifier, or its head's material to mend it.",
    "smithing.wildminds.modifier.unsuited": "%s doesn't suit this tool.",
    "smithing.wildminds.modifier.max": "It already has all the %s it can take.",
    "smithing.wildminds.modifier.no_slots": "No free modifier slots (a tool gains one each level).",
    "smithing.wildminds.modifier.diamond_first": "Netherite goes on a tool that already has Diamond.",
    "smithing.wildminds.modifier.luck_silk": "Luck and Silky can't go together.",
    "smithing.wildminds.modifier.count": "%s takes %s %s.",
    "smithing.wildminds.modifier.added": "%s added to your %s.",
    "smithing.wildminds.repair.wrong": "Mend it with %s, its head's material.",
    "smithing.wildminds.repair.whole": "It doesn't need mending.",
    "smithing.wildminds.repair.done": "Mended: %s / %s",
    # forging by hand
    "smithing.wildminds.heat.cold": "cold",
    "smithing.wildminds.heat.dark": "dark red (too cold to work)",
    "smithing.wildminds.heat.red": "dull red",
    "smithing.wildminds.heat.cherry": "cherry red",
    "smithing.wildminds.heat.orange": "orange",
    "smithing.wildminds.heat.yellow": "yellow",
    "smithing.wildminds.heat.white": "white (burning!)",
    "smithing.wildminds.tongs.empty": "Carry hot metal between the forge, the anvil and the quench",
    "smithing.wildminds.tongs.holding": "Holding %s ingot(s) of %s",
    "smithing.wildminds.tongs.shape": "%s: %s / %s blows",
    "smithing.wildminds.tongs.quench": "Shaped: quench it in a cauldron of water",
    "smithing.wildminds.hammer.tier1": "Works copper, gold and rose gold",
    "smithing.wildminds.hammer.tier2": "Works iron, amethyst bronze and slimesteel too",
    "smithing.wildminds.hammer.tier3": "Works steel and netherite too",
    "smithing.wildminds.hammer.anvil": "Crouch and use it on stone for a stone anvil, or on an anvil for a smithing anvil",
    "smithing.wildminds.forge.nothing": "Nothing on the forge to take.",
    "smithing.wildminds.forge.reheat": "Reheating. Crouch and use the forge with an empty hand to work the bellows.",
    "smithing.wildminds.forge.occupied": "There's other metal on the forge.",
    "smithing.wildminds.forge.laid": "%s ingot(s) of %s on the fire",
    "smithing.wildminds.forge.no_fuel": "Feed the forge (coal, charcoal, wood, a bucket of lava).",
    "smithing.wildminds.forge.fuel_full": "The forge has all the fuel it can take.",
    "smithing.wildminds.forge.empty": "nothing on it",
    "smithing.wildminds.forge.piece": "%s ingot(s) of %s, %s",
    "smithing.wildminds.forge.status": "Fire: %s, %ss of fuel; %s",
    "smithing.wildminds.anvil.nothing": "Nothing on the anvil.",
    "smithing.wildminds.anvil.occupied": "There's something on the anvil.",
    "smithing.wildminds.anvil.hint": "Bring a hot piece from the forge with tongs.",
    "smithing.wildminds.anvil.begun": "Its shaping has begun.",
    "smithing.wildminds.anvil.choose": "%s ingot(s) of metal. Use the anvil with an empty hand to choose what to make.",
    "smithing.wildminds.anvil.wrong_size": "A %s takes %s ingot(s); this piece is %s. Add more at the forge, or choose another.",
    "smithing.wildminds.anvil.ready": "A %s: %s blows. Strike it with a smithing hammer.",
    "smithing.wildminds.anvil.hammer": "This metal needs a harder hammer (%s).",
    "smithing.wildminds.anvil.shaped": "It's shaped. Quench it in a cauldron of water.",
    "smithing.wildminds.anvil.begin": "Strike when the marker is in the gold! (Crouch for heavy blows.)",
    "smithing.wildminds.anvil.cold": "Too cold to move. Reheat it at the forge.",
    "smithing.wildminds.anvil.perfect": "Perfect blow!",
    "smithing.wildminds.anvil.good": "Good blow.",
    "smithing.wildminds.anvil.poor": "A poor blow.",
    "smithing.wildminds.anvil.done": "The %s is shaped (anvil %s). Quench it in a cauldron of water.",
    "smithing.wildminds.anvil.made": "A smithing anvil.",
    "smithing.wildminds.anvil.made_stone": "A stone anvil: rough work, and it won't last.",
    "smithing.wildminds.quench.nothing": "Nothing in the tongs to quench.",
    "smithing.wildminds.quench.unshaped": "Shape it on an anvil first.",
    "smithing.wildminds.quench.in": "Hisss... Hold it under till the hissing stops, then lift it out (use the cauldron again).",
    "smithing.wildminds.quench.ready": "The hissing stops. Lift it out now!",
    "smithing.wildminds.quench.cold": "It had cooled before you quenched it.",
    "smithing.wildminds.quench.early": "Lifted out too soon.",
    "smithing.wildminds.quench.perfect": "A perfect quench!",
    "smithing.wildminds.quench.late": "Left in a little long.",
    "smithing.wildminds.quench.result": "%s: forge %s, anvil %s, %s. Polish it at a grindstone (crouch and use it).",
    "smithing.wildminds.grind.plain": "Only work forged by hand can be polished.",
    "smithing.wildminds.grind.polished": "Polished: %s work.",
    "smithing.wildminds.grind.best": "It's as good as it can be.",
    "smithing.wildminds.grind.xp": "Refining it takes %s experience level(s).",
    "smithing.wildminds.grind.refined": "Refined: forge %s, anvil %s (%s).",
}


def lang():
    path = "assets/%s/lang/en_us.json" % NS
    data = read(path) or {}
    data.update(LANG)
    write(path, data)


if __name__ == "__main__":
    blocks()
    items()
    loot_and_tags()
    recipes()
    lang()
    print("written")
