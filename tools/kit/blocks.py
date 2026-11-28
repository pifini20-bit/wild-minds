"""Blocks for the building kit: turning them, telling what they are, keeping to the game's own."""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
VANILLA = set("minecraft:" + n for n in json.load(open(os.path.join(HERE, "vanilla_blocks.json"))))
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
DIRS = ["north", "east", "south", "west"]  # clockwise, seen from above
VEC = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
WOODS = ["dark_oak", "pale_oak", "oak", "spruce", "birch", "jungle", "acacia", "mangrove", "cherry", "bamboo", "crimson", "warped"]

# blocks of the ground, not of a building (taken away with a build's showcase terrain)
GROUND = {"dirt", "grass_block", "coarse_dirt", "podzol", "rooted_dirt", "mud", "sand", "red_sand", "gravel", "water", "lava", "snow", "short_grass",
          "grass", "tall_grass", "fern", "large_fern", "seagrass", "tall_seagrass", "kelp", "kelp_plant", "bedrock", "clay", "dirt_path", "farmland",
          "mycelium", "moss_carpet", "leaf_litter", "bush", "firefly_bush", "short_dry_grass", "tall_dry_grass", "pink_petals", "wildflowers",
          "dead_bush", "lily_pad", "sugar_cane", "powder_snow"}
# what a showcase's plate is made of
PLATE = {"white_concrete", "light_gray_concrete", "gray_concrete", "black_concrete", "red_concrete", "orange_concrete", "yellow_concrete",
         "lime_concrete", "green_concrete", "cyan_concrete", "light_blue_concrete", "blue_concrete", "purple_concrete", "magenta_concrete",
         "pink_concrete", "brown_concrete", "white_wool", "light_gray_wool", "gray_wool", "black_wool", "red_wool", "white_concrete_powder",
         "light_gray_concrete_powder", "gray_concrete_powder", "red_concrete_powder", "smooth_stone", "polished_andesite", "andesite", "stone",
         "barrier", "light_gray_terracotta", "red_terracotta", "white_terracotta"}
# old names, and other mods' blocks, as the game's own
RENAME = {"grass": "short_grass", "chain": "iron_chain", "farmersdelight:tatami": "white_wool", "farmersdelight:stove": "furnace",
          "farmersdelight:cutting_board": "spruce_pressure_plate", "farmersdelight:cooking_pot": "cauldron", "farmersdelight:skillet": "air",
          "farmersdelight:spruce_cabinet": "barrel", "farmersdelight:rice_roll_medley_block": "air", "flora:orange_daisy": "orange_tulip",
          "flora:clover": "short_grass", "flora:pink_daisy": "pink_tulip", "flora:strawberry_cheesecake": "cake", "spore:growths_small": "air",
          "spore:growths_big": "air", "poplar_stairs": "birch_stairs", "poplar_slab": "birch_slab", "poplar_trapdoor": "birch_trapdoor",
          "poplar_fence": "birch_fence", "poplar_planks": "birch_planks", "poplar_log": "birch_log"}


def short(name):
    return name.split(":", 1)[1] if ":" in name else name


def vanilla(name, props):
    """(name, props) as a block the game has; None if there is no such block to put."""
    if name in VANILLA:
        return name, props
    s = short(name)
    for key in (name, s):
        if key in RENAME:
            to = RENAME[key]
            if to == "air":
                return None
            n = "minecraft:" + to
            if n in VANILLA:
                # the old block's state need not fit the new one: keep what is common
                keep = tuple((k, v) for k, v in props if k in ("facing", "half", "type", "axis", "waterlogged", "shape", "open", "hinge"))
                return n, keep if to.split("_")[-1] in ("stairs", "slab", "trapdoor", "fence", "log") else ()
    return None


def turn(name, props, k):
    """The block turned k quarter turns clockwise (seen from above)."""
    k %= 4
    if k == 0:
        return name, props
    out = []
    for key, v in props:
        if key in ("facing", "horizontal_facing", "attachment_facing") and v in DIRS:
            out.append((key, DIRS[(DIRS.index(v) + k) % 4]))
        elif key == "axis" and v in ("x", "z") and k % 2:
            out.append((key, "z" if v == "x" else "x"))
        elif key == "rotation":
            out.append((key, str((int(v) + 4 * k) % 16)))
        elif key in DIRS:
            out.append((DIRS[(DIRS.index(key) + k) % 4], v))
        elif key == "shape" and v in ("north_south", "east_west") and k % 2:
            out.append((key, "east_west" if v == "north_south" else "north_south"))
        else:
            out.append((key, v))
    return name, tuple(sorted(out))


def turn_pos(p, k, size=None):
    """A position turned k quarter turns clockwise about the origin (x, z) -> (-z, x); with size, kept in the positive box."""
    x, y, z = p
    for _ in range(k % 4):
        x, z = -z, x
        if size is not None:
            x += size[2] - 1
            size = (size[2], size[1], size[0])
    return x, y, z


def turn_blocks(blocks, k):
    """{pos: state} turned k quarter turns clockwise, moved back to start at 0."""
    if not blocks:
        return {}
    out = {}
    for p, (n, pr) in blocks.items():
        q = p
        x, y, z = q
        for _ in range(k % 4):
            x, z = -z, x
        out[(x, y, z)] = turn(n, pr, k)
    lo = [min(p[i] for p in out) for i in range(3)]
    return {(p[0] - lo[0], p[1] - lo[1], p[2] - lo[2]): v for p, v in out.items()}


def mirror_x(blocks):
    """{pos: state} mirrored east-west."""
    if not blocks:
        return {}
    hi = max(p[0] for p in blocks)
    out = {}
    for (x, y, z), (n, pr) in blocks.items():
        q = []
        for key, v in pr:
            if key == "facing" and v in ("east", "west"):
                v = "west" if v == "east" else "east"
            elif key == "rotation":
                v = str((16 - int(v)) % 16)
            elif key == "hinge":
                v = "right" if v == "left" else "left"
            elif key == "shape" and v.endswith("_left"):
                v = v[:-5] + "_right"
            elif key == "shape" and v.endswith("_right"):
                v = v[:-6] + "_left"
            if key in ("east", "west"):
                key = "west" if key == "east" else "east"
            q.append((key, v))
        out[(hi - x, y, z)] = (n, tuple(sorted(q)))
    return out


# ---- what a block is

def is_log(name):
    s = short(name)
    return s.endswith("_log") or s.endswith("_wood") or s.endswith("_stem") or s.endswith("_hyphae") or s in ("bamboo_block", "stripped_bamboo_block")


def is_glass(name):
    s = short(name)
    return "glass" in s


def is_partial(name):
    s = short(name)
    return any(s.endswith(x) for x in ("_stairs", "_slab", "_trapdoor", "_fence", "_fence_gate", "_wall", "_pane", "_door", "_button",
                                        "_pressure_plate", "_carpet", "_sign", "_banner", "_bars", "_chain", "_lantern", "_torch", "_candle")) \
        or s in ("lantern", "soul_lantern", "torch", "ladder", "vine", "flower_pot", "iron_chain", "chain", "iron_bars", "lightning_rod", "end_rod",
                 "campfire", "soul_campfire", "scaffolding", "cobweb", "bell", "anvil", "cauldron", "brewing_stand", "grindstone", "lectern",
                 "composter", "decorated_pot", "candle", "snow") or s.startswith("potted_") or s.endswith("_head") or s.endswith("_skull")


def is_full(name):
    s = short(name)
    if is_partial(name) or is_glass(name) or s in GROUND - {"dirt", "grass_block", "mud", "clay", "sand", "gravel", "coarse_dirt", "podzol"}:
        return False
    return not (s.endswith("_leaves") or s.endswith("_sapling") or s.endswith("_flower") or s.endswith("_tulip") or s in (
        "poppy", "dandelion", "cornflower", "allium", "azure_bluet", "oxeye_daisy", "lily_of_the_valley", "blue_orchid", "torchflower", "air"))


def wood_of(name):
    """The wood a block is made of ("oak", "dark_oak", ...), or None."""
    s = short(name).replace("stripped_", "")
    for w in WOODS:
        if s.startswith(w + "_"):
            return w
    return None


def material_of(name):
    """What a stair, slab or wall is cut from: "stone_brick" for stone_brick_stairs; the name itself for a full block."""
    s = short(name)
    for suf in ("_stairs", "_slab", "_wall"):
        if s.endswith(suf):
            return s[: -len(suf)]
    return s


def is_leaves(name):
    return short(name).endswith("_leaves")


def is_door(state):
    return short(state[0]).endswith("_door") and dict(state[1]).get("half") == "lower"
