"""The realm's buildings (2.7), in each kingdom's style:
  - a homestead: a farmhouse with its fenced field, a composter at the gate (the farmer's), hay and a scarecrow;
  - what a settlement builds as it rises: a shrine (a village), an inn and a guildhall (a town), a temple and a manor (a city);
  - landmarks near a village (standing stones, an obelisk, an old well), a bandit camp out in the wild, and a ruin over a
    crypt (a spawner, a chest of loot) near a town.
"""
import random

import blocks as B
import compose as C
import shapes as SH
from compose import S, cut, LOOKS, Plan, porch, furnish, storey_top, flare

CROPS = {"hearthwood": ["wheat", "carrots", "potatoes"], "mossbough": ["beetroots", "potatoes", "carrots"], "rimehold": ["potatoes", "wheat"],
         "dustfront": ["wheat", "beetroots"], "lanterncourt": ["wheat", "carrots", "beetroots"]}
MOBS = {"hearthwood": "minecraft:zombie", "mossbough": "minecraft:spider", "rimehold": "minecraft:stray", "dustfront": "minecraft:husk",
        "lanterncourt": "minecraft:skeleton"}
TENTS = {"hearthwood": ("brown", "white"), "mossbough": ("green", "brown"), "rimehold": ("white", "light_gray"), "dustfront": ("orange", "white"),
         "lanterncourt": ("red", "black")}

# what each of the realm's buildings is (kind, role), by its title's ending
ROLES = [("market hall", "market"), ("trading post", "market"), ("moot hall", "market"), ("tea house", "market"), ("saloon", "inn"),
         ("courtyard inn", "inn"), ("watch tower", "tower"), ("guildhall", "guildhall"), ("lantern tower", "tower"), ("leaning tower", "tower"),
         ("twisting tower", "tower"), ("tower cluster", "tower"), ("pinwheel hall", "guildhall"), ("observatory", "observatory"),
         ("cross hall", "guildhall"), ("round keep", "keep"), ("bathhouse of domes", "bathhouse"), ("twin tower gate", "gatehouse"),
         ("pagoda", "temple"), ("shrine", "shrine"), ("inn", "inn"), ("temple", "temple"), ("manor", "manor")]


def role_of(title):
    t = title.lower()
    for end, role in ROLES:
        if t.endswith(end):
            return role
    return ""


def roof_kind(L):
    return {"hip": "curve", "stepped": "gable", "falsefront": "gable", "mossy": "gable", "gable": "gable"}[L["roof_shape"]]


def roof(pl, mask, y, pitch=None):
    """The style's roof over any footprint (as a field: it fits round and odd shapes too)."""
    L = pl.look
    kind = roof_kind(L)
    p = pitch or {"stepped": 2.0, "falsefront": 0.5, "hip": 1.0}.get(L["roof_shape"], 1.0)
    x0, z0, x1, z1 = SH.bounds(mask)
    axis = "z" if (x1 - x0) >= (z1 - z0) else "x"
    t = pl.field_roof(mask, y, kind, p, axis=axis)
    if kind == "curve":
        flare(pl, SH.dilate(mask, 1), y)
    if L["roof_shape"] == "mossy":
        pl.moss(x0, z0, x1, z1, y, t, 1)
    return t


# ---- a homestead

def homestead(name, rng):
    """(A house big enough for the couple's two beds: a size up if the walls leave too little room.)"""
    seed = rng.random()
    for w, d in ((7, 7), (9, 7), (9, 9), (11, 9)):
        pl, beds = homestead_of(name, random.Random(seed), w, d)
        if beds >= 2:
            return pl, beds
    return pl, beds


def homestead_of(name, rng, w, d):
    L = LOOKS[name]
    pl = Plan(L, rng)
    house = SH.rect(0, 0, w, d)
    top = pl.stories([house], 0)
    t = roof(pl, house, top + 1)
    pl.chimney(1, -1, 1, t)
    # the field, east of the house: farmland about a water channel, crops in rows, a fence round with a gate by the house
    crops = CROPS[name]
    fx0, fz0, fx1, fz1 = w + 2, 0, w + 12, 8
    for x in range(fx0, fx1 + 1):
        for z in range(fz0, fz1 + 1):
            if z == (fz0 + fz1) // 2:
                pl.put((x, 0, z), S("water", level=0))
            else:
                pl.put((x, 0, z), S("farmland", moisture=7))
                crop = crops[(z - fz0) // 2 % len(crops)]
                age = 3 if crop == "beetroots" else 7
                pl.put((x, 1, z), S(crop, age=age))
    for x in range(fx0 - 1, fx1 + 2):
        for z in range(fz0 - 1, fz1 + 2):
            if x in (fx0 - 1, fx1 + 1) or z in (fz0 - 1, fz1 + 1):
                pl.put((x, 0, z), S(L["base"]))
                pl.put((x, 1, z), S(cut(L["wood"], "fence")))
    gate = (fx0 - 1, 1, fz1 - 1)
    pl.put(gate, S(f"{L['wood']}_fence_gate", facing="east", open=False, powered=False, in_wall=False))
    # the farmer's composter by the gate, outside it; hay; a scarecrow in the field's corner
    pl.put((fx0 - 2, 1, fz1 + 1), S("composter", level=0))
    pl.put((fx0 - 2, 0, fz1 + 1), S(L["base"]))
    for p in ((fx1 + 2, 1, fz0), (fx1 + 2, 1, fz0 + 1), (fx1 + 2, 2, fz0)):
        pl.put(p, S("hay_block", axis="y"))
        pl.put((p[0], 0, p[2]), S(L["base"]))
    sx, sz = fx1, fz0
    pl.put((sx, 1, sz), S(cut(L["wood"], "fence")))
    pl.put((sx, 2, sz), S("hay_block", axis="y"))
    pl.put((sx, 3, sz), S("carved_pumpkin", facing="south"))
    pl.put((sx, 0, sz), S("farmland", moisture=7))
    porch(pl)
    beds = furnish(pl, "home", beds=2)
    pl.finish()
    return pl, beds


# ---- what a settlement builds as it rises

def shrine(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    m = SH.circle(3, 3, 3) if name in ("mossbough", "dustfront") else SH.rect(0, 0, 7, 9)
    top = pl.stories([m], 0)
    if name == "dustfront":
        pl.field_roof(m, top + 1, "dome", 1.3, over=0, material="smooth_sandstone", walls=False)
    elif name == "mossbough":
        t = pl.field_roof(m, top + 1, "dome", 1.0, material="mossy_cobblestone")
        pl.moss(*SH.bounds(m), top + 1, t, 1)
    else:
        t = roof(pl, m, top + 1, 2.0 if name == "rimehold" else None)
        x0, z0, x1, z1 = SH.bounds(m)
        pl.spire((x0 + x1) // 2, (z0 + z1) // 2, t + 1, 3)
    altar(pl, m)
    if name == "lanterncourt":
        # a red gate before it
        x0, z0, x1, z1 = SH.bounds(m)
        gz = z1 + 4
        for gx in (x0 + 1, x1 - 1):
            for y in range(1, 6):
                pl.put((gx, y, gz), S("stripped_mangrove_log", axis="y"))
        for gx in range(x0, x1 + 1):
            pl.put((gx, 5, gz), S("stripped_mangrove_wood", axis="x"))
            pl.put((gx, 6, gz), S(cut("mangrove", "slab"), type="bottom"))
    porch(pl)
    pl.finish()
    return pl, 0


def altar(pl, m):
    """An altar at the back of the room: a carved stone, candles, flowers either side."""
    L = pl.look
    inner = SH.inside(m)
    if not inner:
        return
    z = min(c[1] for c in inner)
    xs = sorted(c[0] for c in inner if c[1] == z)
    mid = xs[len(xs) // 2]
    pl.put((mid, 1, z), S("chiseled_stone_bricks"))
    pl.put((mid, 2, z), S("candle", candles=3, lit=True, waterlogged=False))
    for dx in (-1, 1):
        if (mid + dx, z) in inner:
            pl.put((mid + dx, 1, z), S(cut(L["base_cut"], "stairs"), facing="south", half="top", shape="straight"))
            pl.put((mid + dx, 2, z), S(f"potted_{'red_tulip' if dx < 0 else 'white_tulip'}"))
    pl.put((mid, 1, z + 1 if (mid, z + 1) in inner else z), S(f"{L['accent']}_carpet"))


def inn(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    if name == "mossbough":
        m = SH.union(SH.rect(0, 0, 13, 7), SH.rect(0, 0, 6, 11))
    else:
        m = SH.rect(0, 0, 13, 9)
    floors = 3 if name in ("hearthwood", "rimehold") else 2
    masks = [m] * floors
    if L["jetty"]:
        masks = [m] + [SH.union(m, SH.shift(m, 0, -1), SH.shift(m, 0, 1))] * (floors - 1)
    top = pl.stories(masks, 0)
    t = roof(pl, masks[-1], top + 1)
    pl.chimney(2, -1 if not L["jetty"] else -2, 1, t)
    porch(pl)
    beds = furnish(pl, "home", beds=6)
    pl.finish()
    return pl, beds


def guildhall(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    m = SH.rect(0, 0, 15, 11)
    top = pl.stories([m, m], 0)
    t = roof(pl, m, top + 1)
    # banners of the guilds along the hall, a long table
    for x in range(2, 13, 3):
        pl.put((x, 4, 1), S(f"{rng.choice(['red', 'blue', 'yellow', 'green', L['accent']])}_wall_banner", facing="south"))
    for x in range(4, 11):
        if (x, 1, 5) not in pl.b:
            pl.put((x, 1, 5), S(cut(L["wood"], "slab"), type="top"))
    porch(pl)
    furnish(pl, "town", beds=0)
    pl.finish()
    return pl, 0


def temple(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    if name in ("hearthwood", "rimehold"):
        nave = SH.rect(0, 4, 17, 7)
        cross = SH.rect(5, 0, 7, 15)
        plan = SH.union(nave, cross)
        tower = SH.rect(6, 11, 5, 5)
        top = pl.stories([plan | tower, plan | tower, tower, tower], 0)
        pl.field_roof(plan, storey_top(pl, 2) + 1, "hip", 1.0 if name == "hearthwood" else 2.0, under=tower)
        t = pl.field_roof(tower, top + 1, "cone" if name == "rimehold" else "hip", 3.0)
        pl.spire(8, 13, t + 1, 3)
    elif name == "mossbough":
        plan = SH.circle(7, 7, 6)
        top = pl.stories([plan, plan], 0)
        t = pl.field_roof(plan, top + 1, "dome", 1.0, material="mossy_cobblestone")
        pl.moss(*SH.bounds(plan), top + 1, t, 1)
        pl.spire(7, 7, t + 1, 3)
    elif name == "dustfront":
        plan = SH.rect(0, 0, 15, 15)
        top = pl.stories([plan, plan], 0)
        pl.parapet(plan, top + 1)
        dome = SH.circle(7, 7, 5)
        t = pl.field_roof(dome, top + 2, "dome", 1.4, over=0, material="smooth_sandstone", walls=False)
        for cx, cz in ((1, 1), (13, 1), (1, 13), (13, 13)):
            pl.field_roof(SH.circle(cx, cz, 1), top + 2, "dome", 1.5, over=0, material="cut_sandstone", walls=False)
        pl.spire(7, 7, t + 1, 3)
    else:
        plan = SH.rect(0, 0, 17, 11)
        upper = SH.rect(3, 2, 11, 7)
        top = pl.stories([plan, upper], 0)
        pl.field_roof(plan, storey_top(pl, 1) + 1, "curve", 1.0, under=upper, walls=False)
        flare(pl, SH.dilate(plan, 1), storey_top(pl, 1) + 1)
        t = pl.field_roof(upper, top + 1, "curve", 1.0)
        flare(pl, SH.dilate(upper, 1), top + 1)
    pews(pl, plan)
    altar(pl, plan)
    porch(pl)
    pl.finish()
    return pl, 0


def pews(pl, m):
    """Rows of benches facing the altar (stairs), an aisle down the middle."""
    L = pl.look
    inner = SH.inside(m)
    if not inner:
        return
    x0, z0, x1, z1 = SH.bounds(inner)
    mid = (x0 + x1) // 2
    for z in range(z0 + 3, z1 - 1, 2):
        for x in range(x0 + 1, x1):
            if abs(x - mid) <= 1 or (x, z) not in inner or (x, 1, z) in pl.b:
                continue
            pl.put((x, 1, z), S(cut(L["wood"], "stairs"), facing="south", half="bottom", shape="straight"))


def manor(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    house = SH.rect(3, 3, 15, 11)
    wing = SH.rect(3, 3, 6, 15)
    plan = SH.union(house, wing) if name != "dustfront" else house
    top = pl.stories([plan, plan, house], 0)
    pl.field_roof(plan, storey_top(pl, 2) + 1, roof_kind(L) if roof_kind(L) != "gable" else "hip", 1.0, under=house)
    t = roof(pl, house, top + 1)
    pl.chimney(5, 2, 1, t)
    # a walled garden about it, a gate at the front
    x0, z0, x1, z1 = SH.bounds(plan)
    gx0, gz0, gx1, gz1 = x0 - 3, z0 - 3, x1 + 3, z1 + 5
    wall = cut(L["base_cut"], "wall") or "cobblestone_wall"
    for x in range(gx0, gx1 + 1):
        for z in range(gz0, gz1 + 1):
            edge = x in (gx0, gx1) or z in (gz0, gz1)
            if (x, 0, z) not in pl.b:
                pl.put((x, 0, z), S("grass_block", snowy=False) if not edge else S(L["base"]))
            if edge:
                pl.put((x, 1, z), S(wall))
    # gardens: hedges and a tree or two
    for (tx, tz) in ((gx0 + 2, gz1 - 2), (gx1 - 2, gz1 - 2)):
        for y in range(1, 4):
            pl.put((tx, y, tz), S(f"{L['wood']}_log", axis="y"))
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                for y in (3, 4):
                    if (tx + dx, y, tz + dz) not in pl.b:
                        pl.put((tx + dx, y, tz + dz), S("azalea_leaves", persistent=True, distance=1, waterlogged=False))
    porch(pl)
    # (the garden gate, in line with the door)
    if pl.door:
        for z in range(pl.door[2] + 1, gz1 + 1):
            pl.b.pop((pl.door[0], 1, z), None)
        pl.put((pl.door[0], 1, gz1), S(f"{L['wood']}_fence_gate", facing="south", open=False, powered=False, in_wall=True))
    beds = furnish(pl, "home", beds=3)
    pl.finish()
    return pl, beds


# ---- landmarks, camps, ruins (placed in the land, or out in the wild)

def standing_stones(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    stones = [L["base"], "mossy_cobblestone", "andesite", "tuff"] if name != "dustfront" else ["sandstone", "cut_sandstone", "smooth_sandstone"]
    for i in range(8):
        a = 6.2832 * i / 8
        x, z = 6 + round(5 * __import__("math").cos(a)), 6 + round(5 * __import__("math").sin(a))
        h = rng.randint(2, 4)
        for y in range(1, h + 1):
            pl.put((x, y, z), S(rng.choice(stones)))
        pl.put((x, 0, z), S(stones[0]))
        if rng.random() < 0.5:
            pl.put((x, h + 1, z), S(cut(L["base_cut"], "slab"), type="bottom"))
    pl.put((6, 0, 6), S("chiseled_stone_bricks"))
    pl.put((6, 1, 6), S("candle", candles=4, lit=True, waterlogged=False))
    pl.front = "south"
    pl.finish()
    return pl, 0


def obelisk(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    for x in range(5):
        for z in range(5):
            pl.put((x, 0, z), S(L["base"]))
            pl.put((x, 1, z), S(cut(L["base_cut"], "slab"), type="bottom") if x in (0, 4) or z in (0, 4) else S(L["base"]))
    for y in range(2, 11):
        w = 1 if y < 9 else 0
        for x in range(2 - w, 3 + w):
            for z in range(2 - w, 3 + w):
                pl.put((x, y, z), S("chiseled_sandstone" if name == "dustfront" else "chiseled_stone_bricks") if y == 6 else S(L["base"]))
    pl.put((2, 11, 2), S("lantern", hanging=False, waterlogged=False))
    pl.front = "south"
    pl.finish()
    return pl, 0


def old_well(name, rng):
    L = LOOKS[name]
    pl = Plan(L, rng)
    for x in range(5):
        for z in range(5):
            edge = x in (0, 4) or z in (0, 4)
            pl.put((x, 0, z), S(L["base"]))
            if edge:
                pl.put((x, 1, z), S(L["base"]))
            else:
                pl.put((x, 1, z), S("water", level=0))
                pl.put((x, 0, z), S("water", level=0))
                pl.put((x, -1, z), S(L["base"]))
    for x, z in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in (2, 3):
            pl.put((x, y, z), S(cut(L["wood"], "fence")))
    t = pl.field_roof(SH.rect(0, 0, 5, 5), 4, roof_kind(L) if roof_kind(L) != "gable" else "hip", 1.0, over=1, walls=False)
    pl.put((2, 3, 2), S("iron_chain", axis="y", waterlogged=False))
    pl.front = "south"
    pl.finish()
    return pl, 0


def camp(name, rng):
    """A bandit camp: tents about a fire, logs to sit on, a chest of plunder, a palisade half round."""
    L = LOOKS[name]
    pl = Plan(L, rng)
    a, b = TENTS[name]
    for (tx, tz, col) in ((1, 1, a), (9, 1, b), (5, 9, a)):
        for i in range(4):
            for dx, half in ((0, "west"), (2, "east")):
                pass
            for dz in range(4):
                pl.put((tx, 1, tz + dz), S(f"{col}_wool"))
                pl.put((tx + 1, 2, tz + dz), S(f"{col}_wool"))
                pl.put((tx + 2, 1, tz + dz), S(f"{col}_wool"))
            pl.put((tx + 1, 1, tz + 3), S(f"{col}_carpet"))
    pl.put((6, 1, 6), S("campfire", lit=True, signal_fire=False, facing="north", waterlogged=False))
    for p, ax in (((4, 1, 6), "z"), ((8, 1, 6), "z"), ((6, 1, 4), "x")):
        pl.put(p, S("stripped_spruce_log", axis=ax))
    chest = (10, 1, 9)
    pl.put(chest, S("chest", facing="west", type="single", waterlogged=False))
    pl.nbts[chest] = {"id": "minecraft:chest", "LootTable": "minecraft:chests/pillager_outpost"}
    for x in range(-1, 14):
        for z in (-2,):
            if rng.random() < 0.8:
                pl.put((x, 1, z), S(cut("spruce", "fence")))
                pl.put((x, 2, z), S(cut("spruce", "fence")))
    for x in range(-1, 14):
        for z in range(-2, 14):
            if (x, 0, z) not in pl.b:
                pl.put((x, 0, z), S("coarse_dirt") if rng.random() < 0.6 else S("dirt_path"))
    pl.front = "south"
    pl.finish()
    return pl, 0


def ruin(name, rng):
    """A tower fallen into ruin over a crypt: its walls broken more the higher they go, moss and cobwebs; below, a spawner
    of the land's restless dead and a chest."""
    L = LOOKS[name]
    pl = Plan(L, rng)
    tower = SH.rect(0, 0, 9, 9) if name not in ("mossbough", "dustfront") else SH.circle(4, 4, 4)
    top = pl.stories([tower, tower, tower], 0)
    roof(pl, tower, top + 1)
    pl.finish()
    hi = max(p[1] for p in pl.b)
    # broken: blocks fall away, more of them high up; what stands is weathered
    worn = {"stone_bricks": "cracked_stone_bricks", "cobblestone": "mossy_cobblestone", "calcite": "diorite", "smooth_sandstone": "sandstone",
            "cut_sandstone": "sandstone", "cobbled_deepslate": "cracked_deepslate_bricks", "deepslate_bricks": "cracked_deepslate_bricks"}
    for p, st in list(pl.b.items()):
        t = p[1] / max(1, hi)
        n = B.short(st[0])
        if B.short(st[0]).endswith("_bed") or "door" in n or n in ("chest", "lantern", "ladder"):
            pl.b.pop(p)
            continue
        if p[1] > 0 and rng.random() < 0.12 + 0.75 * t * t:
            pl.b.pop(p)
            continue
        if n in worn and rng.random() < 0.5:
            pl.b[p] = ("minecraft:" + worn[n], ())
    for p in list(pl.b):
        if rng.random() < 0.08 and (p[0], p[1] - 1, p[2]) not in pl.b and p[1] > 1:
            pl.b[(p[0], p[1] - 1, p[2])] = S("cobweb")
    # the crypt below the floor, and a way down
    m = SH.inside(tower)
    x0, z0, x1, z1 = SH.bounds(tower)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(-6, 0):
                edge = x in (x0, x1) or z in (z0, z1) or y in (-6,)
                pl.b[(x, y, z)] = S("mossy_stone_bricks" if rng.random() < 0.4 else "stone_bricks") if edge else ("minecraft:air", ())
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    spawner = (cx, -5, cz)
    pl.b[spawner] = ("minecraft:spawner", ())
    pl.nbts[spawner] = {"id": "minecraft:mob_spawner", "SpawnData": {"entity": {"id": MOBS[name]}}, "Delay": 20, "MinSpawnDelay": 200,
                        "MaxSpawnDelay": 600, "SpawnCount": 2, "MaxNearbyEntities": 5, "RequiredPlayerRange": 16, "SpawnRange": 3}
    chest = (x0 + 1, -5, z0 + 1)
    pl.b[chest] = S("chest", facing="south", type="single", waterlogged=False)
    pl.nbts[chest] = {"id": "minecraft:chest", "LootTable": "minecraft:chests/simple_dungeon"}
    for y in range(-5, 1):
        pl.b[(x1 - 1, y, z1 - 1)] = S("ladder", facing="north", waterlogged=False)
    pl.b[(cx, -2, cz)] = S("soul_lantern", hanging=True, waterlogged=False)
    # (its floor opened where the ladder comes up)
    pl.b.pop((x1 - 1, 0, z1 - 1), None)
    pl.door = None
    pl.front = "south"
    return pl, 0


# kind, title, maker, role: what each style gets
PIECES = [
    ("homestead", "homestead", homestead),
    ("town", "shrine", shrine),
    ("town", "inn", inn),
    ("town", "guildhall", guildhall),
    ("town", "temple", temple),
    ("town", "manor", manor),
    ("landmark", "standing stones", standing_stones),
    ("landmark", "obelisk", obelisk),
    ("landmark", "old well", old_well),
    ("camp", "bandit camp", camp),
    ("ruin", "ruined tower", ruin),
]
WEIGHTS = {"homestead": 1, "town": 1, "landmark": 1, "camp": 1, "ruin": 1}
