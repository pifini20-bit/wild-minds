"""New buildings in the mod's own styles, composed from the kit's parts.

Five styles, one for each kingdom (each kingdom's villages are of one of the game's village styles):
  Hearthwood (Aldermere, plains), Mossbough (Thornwald, taiga), Rimehold (Whitecrest, snowy), Dustfront (Sunreach,
  desert), Lanterncourt (Ambervale, savanna).
Each style takes the walls (bays) of a family of the uploaded builds, made over in its own materials, and puts them
together by its own rules: how its walls are framed, how its roofs are shaped, what stands about its doors, what is
inside. A home, a workshop (for a trade), a town's buildings and a capital's are made in each.
"""
import collections
import json
import os
import random
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, ".."))

import blocks as B  # noqa: E402
import parts as P  # noqa: E402

DIRS = B.DIRS


def S(name, **props):
    """A block state: S("oak_stairs", facing="north")."""
    n = name if ":" in name else "minecraft:" + name
    return n, tuple(sorted((k, str(v).lower() if isinstance(v, bool) else str(v)) for k, v in props.items()))


def exists(name):
    return ("minecraft:" + name if ":" not in name else name) in B.VANILLA


def cut(material, shape):
    """The stairs, slab or wall cut from a material ("stone_brick" -> stone_brick_stairs); None if there is none."""
    for m in (material, material.rstrip("s"), material.replace("bricks", "brick").replace("tiles", "tile"), material.replace("_planks", "")):
        n = f"{m}_{shape}"
        if exists(n):
            return n
    return None


def full_of(material):
    """The full block of a material ("stone_brick" -> stone_bricks, "oak" -> oak_planks)."""
    for n in (material, material + "s", material + "_planks", material + "_block", material.replace("brick", "bricks").replace("tile", "tiles")):
        if exists(n):
            return n
    return material


# ---- the styles

LOOKS = {
    "hearthwood": {
        "title": "Hearthwood", "kingdom": "Aldermere", "style": "plains", "family": "hearth",
        "base": "stone_bricks", "base_cut": "stone_brick", "fill": "white_terracotta", "frame": "dark_oak_log", "floor": "spruce_planks",
        "wood": "spruce", "wood2": "dark_oak", "roof": "brick", "roof_full": "bricks", "ridge": "dark_oak", "door": "spruce_door",
        "glass": "glass_pane", "chimney": "cobblestone", "posts": True, "roof_shape": "gable", "jetty": True, "bay_h": 4,
        "lamp": "lantern", "accent": "red", "bed": "red_bed", "porch": "canopy", "ground_fill": "stone_bricks",
    },
    "mossbough": {
        "title": "Mossbough", "kingdom": "Thornwald", "style": "taiga", "family": "moss",
        "base": "mossy_cobblestone", "base_cut": "mossy_cobblestone", "fill": "pale_oak_planks", "frame": "dark_oak_log", "floor": "dark_oak_planks",
        "wood": "pale_oak", "wood2": "dark_oak", "roof": "dark_oak", "roof_full": "dark_oak_planks", "ridge": "mossy_cobblestone",
        "door": "dark_oak_door", "glass": "glass_pane", "chimney": "mossy_stone_bricks", "posts": True, "roof_shape": "mossy", "jetty": False,
        "bay_h": 4, "lamp": "lantern", "accent": "green", "bed": "green_bed", "porch": "arbour", "ground_fill": "mossy_cobblestone",
    },
    "rimehold": {
        "title": "Rimehold", "kingdom": "Whitecrest", "style": "snowy", "family": "rime",
        "base": "stone_bricks", "base_cut": "stone_brick", "fill": "calcite", "frame": "stripped_spruce_log", "floor": "spruce_planks",
        "wood": "spruce", "wood2": "spruce", "roof": "deepslate_tile", "roof_full": "deepslate_tiles", "ridge": "stone_brick",
        "door": "spruce_door", "glass": "light_blue_stained_glass_pane", "chimney": "stone_bricks", "posts": False, "roof_shape": "stepped",
        "jetty": False, "bay_h": 4, "lamp": "lantern", "accent": "light_blue", "bed": "light_blue_bed", "porch": "steps", "ground_fill": "calcite",
    },
    "dustfront": {
        "title": "Dustfront", "kingdom": "Sunreach", "style": "desert", "family": "dust",
        "base": "cut_sandstone", "base_cut": "sandstone", "fill": "spruce_planks", "frame": "stripped_spruce_log", "floor": "jungle_planks",
        "wood": "spruce", "wood2": "jungle", "roof": "spruce", "roof_full": "spruce_planks", "ridge": "spruce", "door": "jungle_door",
        "glass": "glass_pane", "chimney": "sandstone", "posts": False, "roof_shape": "falsefront", "jetty": False, "bay_h": 4,
        "lamp": "lantern", "accent": "orange", "bed": "orange_bed", "porch": "boardwalk", "ground_fill": "smooth_sandstone",
    },
    "lanterncourt": {
        "title": "Lanterncourt", "kingdom": "Ambervale", "style": "savanna", "family": "lantern",
        "base": "cobbled_deepslate", "base_cut": "cobbled_deepslate", "fill": "smooth_sandstone", "frame": "dark_oak_log",
        "floor": "spruce_planks", "wood": "dark_oak", "wood2": "acacia", "roof": "deepslate_tile", "roof_full": "deepslate_tiles",
        "ridge": "deepslate_brick", "door": "spruce_door", "glass": "glass_pane", "chimney": None, "posts": True, "roof_shape": "hip",
        "jetty": False, "bay_h": 4, "lamp": "lantern", "accent": "red", "bed": "red_bed", "porch": "deck", "ground_fill": "smooth_sandstone",
    },
}

# the trades each style's workshops are for (a workstation each)
TRADES = {
    "hearthwood": ["toolsmith", "weaponsmith", "baker", "carpenter", "mason"],
    "mossbough": ["beekeeper", "lumberjack", "leatherworker", "cleric", "fletcher"],
    "rimehold": ["miner", "armorer", "librarian", "mason", "toolsmith"],
    "dustfront": ["butcher", "cartographer", "leatherworker", "farmer", "weaponsmith"],
    "lanterncourt": ["shepherd", "cartographer", "cleric", "librarian", "fletcher"],
}
STATION = {"toolsmith": "smithing_table", "weaponsmith": "grindstone", "armorer": "blast_furnace", "baker": "wildminds:bread_oven",
           "carpenter": "wildminds:joinery_bench", "mason": "stonecutter", "beekeeper": "wildminds:honey_extractor",
           "lumberjack": "wildminds:chopping_block", "leatherworker": "cauldron", "cleric": "brewing_stand", "fletcher": "fletching_table",
           "miner": "wildminds:ore_sluice", "librarian": "lectern", "butcher": "smoker", "cartographer": "cartography_table", "farmer": "composter",
           "shepherd": "loom", "fisherman": "barrel"}
# blocks a villager could take a job at, or claim: kept out of what is put in, but for the one a workshop is for
POI = {"minecraft:" + s for s in ("smithing_table", "grindstone", "blast_furnace", "stonecutter", "cauldron", "water_cauldron", "lava_cauldron",
                                  "powder_snow_cauldron", "brewing_stand", "fletching_table", "lectern", "smoker", "cartography_table", "composter",
                                  "loom", "barrel", "bell")}


# ---- making a bay over in a style's materials

def remat(blocks, look, ground=False):
    woods = collections.Counter(B.wood_of(n) for n, _ in blocks.values() if B.wood_of(n) and not B.is_log(n))
    order = [w for w, _ in woods.most_common()]
    wood_map = {}
    for i, w in enumerate(order):
        wood_map[w] = look["wood"] if i == 0 else look["wood2"]
    fills = collections.Counter(n for n, _ in blocks.values() if B.is_full(n) and not B.wood_of(n) and not B.is_log(n) and not B.is_glass(n)
                                and B.short(n) not in ("scaffolding",))
    fill_order = [n for n, _ in fills.most_common()]
    fill_map = {}
    for i, n in enumerate(fill_order):
        fill_map[n] = (look["ground_fill"] if ground else look["fill"]) if i == 0 else (look["base"] if ground else look["wood2"] + "_planks")
    out = {}
    for p, (n, pr) in blocks.items():
        s = B.short(n)
        new = None
        if B.is_log(n):
            frame = look["frame"]
            if s.endswith("_wood") or s.endswith("_hyphae"):
                frame = frame.replace("_log", "_wood")
            new = ("minecraft:" + frame, tuple(kv for kv in pr if kv[0] == "axis"))
        elif B.wood_of(n) and B.wood_of(n) in wood_map:
            w = B.wood_of(n)
            to = s.replace(w + "_", wood_map[w] + "_", 1)
            if exists(to):
                new = ("minecraft:" + to, pr)
        elif B.is_glass(n):
            new = (S(look["glass"])[0], pr) if s.endswith("_pane") else S(look["glass"].replace("_pane", ""))
        elif n in fill_map:
            new = S(fill_map[n])
        elif s.endswith("_stairs") or s.endswith("_slab") or s.endswith("_wall"):
            shape = s.rsplit("_", 1)[1]
            c = cut(look["base_cut"], shape)
            if c:
                new = (S(c)[0], pr)
        elif n in POI:
            new = None if n != "minecraft:barrel" else S("chest", facing=dict(pr).get("facing", "north"))
            if new is None:
                continue
        if new is None:
            new = (n, pr)
        if new[0] in POI:
            continue
        out[p] = new
    return out


# ---- a building being made

class Plan:
    def __init__(self, look, rng):
        self.look = look
        self.rng = rng
        self.b = {}
        self.keep = set()  # positions not to be built over (doorways)
        self.motifs = {}
        self.floors_at = []
        self.door = None
        self.front = None

    def put(self, p, state, force=True):
        if p in self.keep and not force:
            return
        if state is None:
            self.b.pop(p, None)
        elif force or p not in self.b:
            self.b[p] = state

    def get(self, p):
        return self.b.get(p)

    # -- the shell of a box: floor, walls of bays, beams, corners

    def box(self, x0, z0, x1, z1, y0, floors, front="south", door=True, open_ground=False, jetty=None):
        """A box of walls from (x0, z0) to (x1, z1), floors high, its floor at y0; upper floors jut out a block front and back
        for a style that does so. Returns (the top, where a roof starts, and the top floor's box)."""
        L = self.look
        jetty = L["jetty"] if jetty is None else jetty
        bh = L["bay_h"]
        story = bh + 1
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                self.put((x, y0, z), S(L["base"]) if edge else S(L["floor"]))
        rect = (x0, z0, x1, z1)
        for f in range(floors):
            yb = y0 + 1 + f * story
            ground = f == 0
            if f > 0 and jetty:
                rect = (rect[0], rect[1] - 1 if f == 1 else rect[1], rect[2], rect[3] + 1 if f == 1 else rect[3])
            a0, c0, a1, c1 = rect
            if f > 0 and jetty and f == 1:
                # the jettied floor's own floor, over the beam ends
                for x in range(a0, a1 + 1):
                    for z in (c0, c1):
                        self.put((x, yb - 1, z), S(L["frame"], axis="z") if x not in (a0, a1) else S(L["frame"], axis="y"))
                    # brackets under it
                    if x in (a0, a1) or (x - a0) % 3 == 0:
                        for z, f_ in ((c0, "south"), (c1, "north")):
                            self.put((x, yb - 2, z), S(cut(L["wood2"], "stairs"), facing=f_, half="top", shape="straight"))
            for side in DIRS:
                self.wall(side, a0, c0, a1, c1, yb, bh, ground, door and ground and side == front, open_ground and ground)
            yt = yb + bh
            for x in range(a0, a1 + 1):
                for z in range(c0, c1 + 1):
                    edge = x in (a0, a1) or z in (c0, c1)
                    if edge:
                        if L["posts"]:
                            axis = "x" if z in (c0, c1) and x not in (a0, a1) else ("z" if x in (a0, a1) and z not in (c0, c1) else "y")
                            self.put((x, yt, z), S(L["frame"], axis=axis))
                        else:
                            self.put((x, yt, z), S(L["base"]))
                    elif f < floors - 1:
                        self.put((x, yt, z), S(L["floor"]))
            self.floors_at.append((yb, rect))
        return y0 + floors * story, rect

    def corner(self, x, z, y0, h):
        L = self.look
        for y in range(y0, y0 + h):
            self.put((x, y, z), S(L["frame"], axis="y") if L["posts"] else S(L["base"]))

    def wall(self, side, x0, z0, x1, z1, yb, bh, ground, door, open_ground):
        """One side's wall, one floor high: corner posts, then bays (with posts between, for a framed style) along it."""
        L = self.look
        for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
            self.corner(x, z, yb, bh)
        n = (x1 - x0 + 1 if side in ("north", "south") else z1 - z0 + 1) - 2
        if open_ground:
            # an open hall: posts every few blocks, nothing between
            for i in range(n):
                if i % 3 == 2:
                    for y in range(yb, yb + bh):
                        self.put(self.along(side, x0, z0, x1, z1, i, 2, y), S(L["frame"], axis="y") if L["posts"] else S(L["base"]))
            return
        seq = self.sequence(n, bh, door, ground)
        i = 0
        for item in seq:
            if item == "post":
                for y in range(yb, yb + bh):
                    self.put(self.along(side, x0, z0, x1, z1, i, 2, y), S(L["frame"], axis="y"))
                i += 1
            elif item == "door":
                self.doorway(side, x0, z0, x1, z1, i, yb, bh)
                i += 3
            elif item == "fill":
                for y in range(yb, yb + bh):
                    self.put(self.along(side, x0, z0, x1, z1, i, 2, y), S(L["base"] if ground and y == yb else (L["ground_fill"] if ground else L["fill"])))
                i += 1
            else:
                bay = item
                w = max(p[0] for p in bay) + 1
                for (bx, by, bz), st in bay.items():
                    k = (DIRS.index(side) - DIRS.index("south")) % 4
                    p = self.along(side, x0, z0, x1, z1, i + bx, bz, yb + by)
                    if p in self.keep:
                        continue
                    self.put(p, B.turn(st[0], st[1], k))
                # anything the bay left open in the wall's line, filled
                for bx in range(w):
                    for by in range(bh):
                        p = self.along(side, x0, z0, x1, z1, i + bx, 2, yb + by)
                        if p not in self.b:
                            self.put(p, S(L["ground_fill"] if ground else L["fill"]))
                i += w

    def along(self, side, x0, z0, x1, z1, i, bz, y):
        """The position i blocks along a side's wall (left to right seen from outside, after the corner), bz as a bay's depth
        (2 the wall's line, 3 outside, 1 and 0 inside)."""
        out = bz - 2
        if side == "south":
            return (x0 + 1 + i, y, z1 + out)
        if side == "north":
            return (x1 - 1 - i, y, z0 - out)
        if side == "east":
            return (x1 + out, y, z1 - 1 - i)
        return (x0 - out, y, z0 + 1 + i)

    def sequence(self, n, bh, door, ground=False):
        """What fills n blocks of wall: the building's window and panel, repeated, posts between for a framed style, a
        doorway in the middle; the same on both sides of the door."""
        posts = self.look["posts"]
        win, pan = self.motif(bh, ground)
        items = [x for x in (win, pan) if x is not None]

        def best(m):
            """The best run of m blocks: [items], scored (windows most, plain wall least)."""
            memo = {}

            def go(left, first):
                if left == 0:
                    return 0, []
                k = (left, first)
                if k in memo:
                    return memo[k]
                options = []
                gap = 0 if first or not posts else 1
                for it in items + ["fill"]:
                    w = width(it)
                    if gap + w > left:
                        continue
                    sc, rest = go(left - gap - w, False)
                    gain = 3 if it is win else (1 if it is pan else -2)
                    options.append((sc + gain, (["post"] if gap else []) + [it] + rest))
                if not options:
                    memo[k] = (-99, ["fill"] * left)
                else:
                    memo[k] = max(options, key=lambda o: o[0])
                return memo[k]
            return go(m, True)[1]

        if door:
            half = (n - 3) // 2
            extra = (n - 3) - 2 * half
            if posts and half >= 2:
                left = best(half - 1) + ["post"]
            else:
                left = best(half)
            right = [mirror(b) if isinstance(b, dict) else b for b in reversed(left)]
            return left + ["door"] + ["fill"] * extra + right
        if posts or n < 4:
            return best(n)
        # a plain wall: windows set evenly, fill between
        w = width(win) if win else 2
        k = max(1, (n + 1) // (w + 2))
        gaps = n - k * w
        seq = []
        each, more = divmod(gaps, k + 1)
        for j in range(k):
            seq += ["fill"] * (each + (1 if j < more // 2 else 0))
            seq.append(win if win else "fill")
        seq += ["fill"] * (n - sum(width(x) for x in seq))
        return seq

    def pool(self, bh, ground=False):
        key = ("pool", bh, ground)
        cache = self.look.setdefault("_cache", {})
        if key not in cache:
            fam = P.load(self.look["family"])
            pool = {"window": collections.defaultdict(list), "panel": collections.defaultdict(list)}
            for part in fam["bays"]:
                if part["size"][1] != bh or part["f"]["door"] or part["size"][0] > 4:
                    continue
                raw = P.decode(part)
                bay = remat(raw, self.look, ground)
                if not bay:
                    continue
                kind = "window" if any(p[2] <= 2 and (B.is_glass(st[0]) or opening_like(st)) for p, st in bay.items()) else "panel"
                pool[kind][part["size"][0]].append((clean(bay), bay))
            out = {}
            for kind, by_w in pool.items():
                out[kind] = {w: [b for _, b in sorted(v, key=lambda sb: -sb[0])[:8]] for w, v in by_w.items() if v}
            cache[key] = out
        return cache[key]

    def motif(self, bh, ground):
        """The window and the panel this building's walls repeat (one each, chosen once a floor kind)."""
        key = (bh, ground)
        if key not in self.motifs:
            pool = self.pool(bh, ground)
            win = pool["window"] or pool["panel"]
            pan = pool["panel"] or pool["window"]
            ww = self.rng.choice(sorted(win)) if win else None
            pw = self.rng.choice(sorted(pan)) if pan else None
            self.motifs[key] = (self.rng.choice(win[ww]) if ww else None, self.rng.choice(pan[pw]) if pw else None)
        return self.motifs[key]

    def doorway(self, side, x0, z0, x1, z1, i, yb, bh):
        """A doorway three blocks wide: the door in the middle, framed; a lantern beside it outside."""
        L = self.look
        k = (DIRS.index(side) - DIRS.index("south")) % 4
        facing = DIRS[(DIRS.index("south") + k) % 4]
        for j in range(3):
            for y in range(yb, yb + bh):
                p = self.along(side, x0, z0, x1, z1, i + j, 2, y)
                if j == 1 and y < yb + 2:
                    continue
                if L["posts"] and j != 1:
                    self.put(p, S(L["frame"], axis="y"))
                elif j == 1 and y == yb + 2:
                    self.put(p, S(L["frame"], axis="x" if side in ("north", "south") else "z") if L["posts"] else S(L["base"]))
                else:
                    self.put(p, S(L["fill"]))
        lower = self.along(side, x0, z0, x1, z1, i + 1, 2, yb)
        upper = self.along(side, x0, z0, x1, z1, i + 1, 2, yb + 1)
        self.put(lower, S(L["door"], facing=facing, half="lower", hinge="left", open=False, powered=False))
        self.put(upper, S(L["door"], facing=facing, half="upper", hinge="left", open=False, powered=False))
        self.door = lower
        self.front = side
        # clear in front and behind
        for d in (1, 2):
            for dz in (3, 1):
                pass
        for bz in (3, 4, 1, 0):
            for y in (yb, yb + 1):
                q = self.along(side, x0, z0, x1, z1, i + 1, bz, y)
                self.keep.add(q)
                self.b.pop(q, None)
        # lanterns by the door, outside
        for j in (0, 2):
            q = self.along(side, x0, z0, x1, z1, i + j, 3, yb + 2)
            self.put(q, S("lantern", hanging=False, waterlogged=False))
            self.put(self.along(side, x0, z0, x1, z1, i + j, 3, yb + 1), S(cut(L["base_cut"], "wall") or "cobblestone_wall"))
            self.keep.add(q)

    # -- roofs

    def roof(self, x0, z0, x1, z1, y, shape=None, over=1, axis=None):
        """The style's roof over a box (walls from (x0, z0) to (x1, z1)) from y up; returns its top."""
        shape = shape or self.look["roof_shape"]
        if axis is None:
            axis = "x" if (x1 - x0) >= (z1 - z0) else "z"
        if shape == "hip":
            return self.hip(x0, z0, x1, z1, y, over)
        if shape == "falsefront":
            top = self.gable(x0, z0, x1, z1, y, over, axis="z", pitch=0.5)
            return self.false_front(x0, z0, x1, z1, y, top)
        if shape == "stepped":
            top = self.gable(x0, z0, x1, z1, y, over, axis, pitch=2, ends=0)
            self.crow_steps(x0, z0, x1, z1, y, axis)
            return top
        top = self.gable(x0, z0, x1, z1, y, over, axis, pitch=1)
        if shape == "mossy":
            self.moss(x0, z0, x1, z1, y, top, over)
        return top

    def crow_steps(self, x0, z0, x1, z1, y, axis):
        """The gable ends stepped up above the roof, in stone, a step each two blocks, capped."""
        L = self.look
        cap = cut(L["base_cut"], "slab")
        if axis == "x":
            ends, b0, b1 = (x0, x1), z0, z1
        else:
            ends, b0, b1 = (z0, z1), x0, x1
        lo_b, hi_b = b0 - 1, b1 + 1
        for a in ends:
            for b in range(b0, b1 + 1):
                i = min(b - lo_b, hi_b - b)
                h = 2 * i + 2
                h -= h % 2
                p = lambda yy: (a, yy, b) if axis == "x" else (b, yy, a)  # noqa: E731
                for yy in range(y, y + h):
                    self.put(p(yy), S(L["base"]))
                self.put(p(y + h), S(cap, type="bottom"))

    def moss(self, x0, z0, x1, z1, y, top, over):
        """Moss creeping over the roof, vines down from the eaves."""
        L = self.look
        mossy = [cut("mossy_cobblestone", "stairs"), cut("mossy_stone_brick", "stairs")]
        rng = self.rng
        for p, st in list(self.b.items()):
            if p[1] >= y and is_stairs(st) and B.short(st[0]) == cut(L["roof"], "stairs") and rng.random() < 0.3:
                self.b[p] = (S(rng.choice(mossy))[0], st[1])
        # vines from the eaves, on the walls' faces
        for x in range(x0, x1 + 1):
            for z, face in ((z0 - 1, "south"), (z1 + 1, "north")):
                if rng.random() < 0.3:
                    for yy in range(y - 1, y - 1 - rng.randint(1, 3), -1):
                        q = (x, yy, z)
                        if q in self.b or q in self.keep:
                            break
                        self.put(q, S("vine", **{face: True, "up": False}))
        # leaves gathered on the ridge
        for _ in range(3):
            q = (rng.randint(x0, x1), top + 1, rng.randint(z0, z1))
            below = (q[0], q[1] - 1, q[2])
            if below in self.b and q not in self.b:
                self.put(q, S("azalea_leaves", persistent=True, distance=1, waterlogged=False))

    def false_front(self, x0, z0, x1, z1, y, top):
        """A tall flat front standing up before the roof, stepped at the top: a frontier shop's face."""
        L = self.look
        hi = top + 2
        mid = (x0 + x1) / 2
        for x in range(x0, x1 + 1):
            d = abs(x - mid)
            h = hi - (1 if d > (x1 - x0) / 4 else 0)
            for yy in range(y - 1, h + 1):
                self.put((x, yy, z1), S(L["fill"]))
            self.put((x, h + 1, z1), S(cut(L["wood"], "slab"), type="bottom"))
        # its name board
        self.put((int(mid), hi - 1, z1 + 1), S(f"{L['wood']}_wall_sign", facing="south", waterlogged=False))
        return hi + 1

    def gable(self, x0, z0, x1, z1, y, over, axis, pitch=1, ends=None):
        """A gable roof over a box, its ridge along axis; pitch 1 (a stair a step), 2 (steeper) or 0.5 (shallow, of slabs)."""
        L = self.look
        st, sl, full = cut(L["roof"], "stairs"), cut(L["roof"], "slab"), L["roof_full"]
        ridge_sl = cut(L["ridge"], "slab") or sl
        if axis == "x":
            a0, a1, b0, b1 = x0, x1, z0, z1
        else:
            a0, a1, b0, b1 = z0, z1, x0, x1

        def P_(a, b, yy):
            return (a, yy, b) if axis == "x" else (b, yy, a)
        lo_b, hi_b = b0 - over, b1 + over
        ends = over if ends is None else ends
        n = hi_b - lo_b + 1
        half = n // 2
        top = y
        for i in range(half + (n % 2)):
            centre = n % 2 == 1 and i == half
            for side in (0, 1):
                if centre and side == 1:
                    continue
                b = lo_b + i if side == 0 else hi_b - i
                if axis == "x":
                    face = "south" if side == 0 else "north"
                else:
                    face = "east" if side == 0 else "west"
                for a in range(a0 - ends, a1 + ends + 1):
                    if pitch == 2:
                        yy = y + 2 * i
                        if centre:
                            self.put(P_(a, b, yy), S(full))
                            self.put(P_(a, b, yy + 1), S(ridge_sl, type="bottom"))
                            top = max(top, yy + 1)
                        else:
                            self.put(P_(a, b, yy), S(full) if i > 0 else S(st, facing=face, half="bottom", shape="straight"))
                            if i > 0:
                                self.put(P_(a, b, yy + 1), S(st, facing=face, half="bottom", shape="straight"))
                                # (closed down to the row below: no gap under the eaves)
                                for down in (1, 2):
                                    q = P_(a, b, yy - down)
                                    if q not in self.b:
                                        self.put(q, S(full))
                            top = max(top, yy + 1)
                    elif pitch == 0.5:
                        yy = y + i // 2
                        if centre:
                            self.put(P_(a, b, yy), S(ridge_sl, type="bottom" if i % 2 == 0 else "top"))
                        else:
                            self.put(P_(a, b, yy), S(sl, type="bottom" if i % 2 == 0 else "top"))
                        top = max(top, yy)
                    else:
                        yy = y + i
                        if centre:
                            self.put(P_(a, b, yy), S(ridge_sl, type="bottom"))
                        else:
                            self.put(P_(a, b, yy), S(st, facing=face, half="bottom", shape="straight"))
                            if i > 0 and a0 - over < a < a1 + over:
                                pass
                        top = max(top, yy)
            # the gable ends: wall up under the roof
        for a in (a0, a1):
            for b in range(b0, b1 + 1):
                i = min(b - lo_b, hi_b - b)
                h = (2 * i if pitch == 2 else (i // 2 if pitch == 0.5 else i))
                for yy in range(y, y + h):
                    self.put(P_(a, b, yy), S(L["fill"]))
            # a small window in each gable
            mid = (b0 + b1) // 2
            i = min(mid - lo_b, hi_b - mid)
            h = (2 * i if pitch == 2 else (i // 2 if pitch == 0.5 else i))
            if h >= 3:
                self.put(P_(a, mid, y + 1), S(L["glass"]))
        return top

    def hip(self, x0, z0, x1, z1, y, over, flare=True):
        """A hipped roof, its eaves flared (a ring of slabs out beyond, their corners turned up), stepping in to a ridge."""
        L = self.look
        st, sl = cut(L["roof"], "stairs"), cut(L["roof"], "slab")
        ridge_sl = cut(L["ridge"], "slab") or sl
        ax0, az0, ax1, az1 = x0 - over, z0 - over, x1 + over, z1 + over
        if flare:
            # the flared eave: slabs a block further out, the corners raised
            for x in range(ax0 - 1, ax1 + 2):
                for z in range(az0 - 1, az1 + 2):
                    if x in (ax0 - 1, ax1 + 1) or z in (az0 - 1, az1 + 1):
                        corner = x in (ax0 - 1, ax1 + 1) and z in (az0 - 1, az1 + 1)
                        near = (x in (ax0 - 1, ax1 + 1)) + (z in (az0 - 1, az1 + 1)) and (
                            min(abs(x - ax0 + 1), abs(x - ax1 - 1)) <= 1 and min(abs(z - az0 + 1), abs(z - az1 - 1)) <= 1)
                        self.put((x, y - 1 if not (corner or near) else y - 1, z), S(sl, type="top" if corner or near else "bottom"))
                        if corner:
                            self.put((x, y, z), S(sl, type="bottom"))
        i = 0
        top = y
        while True:
            xa, za, xb, zb = ax0 + i, az0 + i, ax1 - i, az1 - i
            if xa > xb or za > zb:
                break
            yy = y + i
            if xb - xa <= 0 or zb - za <= 0:
                for x in range(xa, xb + 1):
                    for z in range(za, zb + 1):
                        self.put((x, yy, z), S(ridge_sl, type="bottom"))
                top = yy
                break
            for x in range(xa, xb + 1):
                self.put((x, yy, za), S(st, facing="south", half="bottom", shape="straight"))
                self.put((x, yy, zb), S(st, facing="north", half="bottom", shape="straight"))
            for z in range(za + 1, zb):
                self.put((xa, yy, z), S(st, facing="east", half="bottom", shape="straight"))
                self.put((xb, yy, z), S(st, facing="west", half="bottom", shape="straight"))
            top = yy
            i += 1
        return top

    # -- finishing

    def chimney(self, x, z, y0, top):
        L = self.look
        if not L.get("chimney"):
            return
        for y in range(y0, top + 3):
            self.put((x, y, z), S(L["chimney"]))
        self.put((x, top + 3, z), S("campfire", lit=True, signal_fire=False, facing="north", waterlogged=False))

    def light(self, x0, z0, x1, z1, y_ceiling):
        """Lanterns hung from a ceiling, about every five blocks."""
        for x in range(x0 + 2, x1 - 1, 5):
            for z in range(z0 + 2, z1 - 1, 5):
                p = (x, y_ceiling - 1, z)
                if p not in self.b:
                    self.put(p, S("lantern", hanging=True, waterlogged=False))

    def finish(self):
        """Stairs' corners and fences' joins worked out as the game would on placing them."""
        fix_stairs(self.b)
        fix_joins(self.b)


def opening_like(st):
    n = B.short(st[0])
    return n in ("scaffolding", "iron_bars") or n.endswith("_pane") or n.endswith("_trapdoor") or n.endswith("_fence")


def clean(bay):
    """How tidy a bay is: few materials, little clutter in front, the same left and right, an opening in it."""
    kinds = len({B.material_of(st[0]) for st in bay.values()})
    w = max(p[0] for p in bay) + 1
    front = sum(1 for p in bay if p[2] == 3)
    sym = sum(1 for (x, y, z), st in bay.items() if bay.get((w - 1 - x, y, z), (None,))[0] == st[0])
    return sym / max(1, len(bay)) * 4 - kinds * 0.6 - max(0, front - 2 * w) * 0.5


def width(x):
    if x in ("post", "fill"):
        return 1
    if x == "door":
        return 3
    return max(p[0] for p in x) + 1


def mirror(bay):
    return B.mirror_x(bay)


def ccw(d):
    return DIRS[(DIRS.index(d) - 1) % 4]


def step(p, d):
    v = B.VEC[d]
    return (p[0] + v[0], p[1], p[2] + v[1])


def is_stairs(s):
    return s is not None and B.short(s[0]).endswith("_stairs")


def fix_stairs(b):
    """Each stair's shape, as the game works it out from the stairs about it."""
    for p, s in list(b.items()):
        if not is_stairs(s):
            continue
        pr = dict(s[1])
        f, half = pr.get("facing"), pr.get("half")
        if f not in DIRS:
            continue
        shape = "straight"
        behind = b.get(step(p, f))
        if is_stairs(behind) and dict(behind[1]).get("half") == half:
            f1 = dict(behind[1]).get("facing")
            if f1 in DIRS and B.VEC[f1][0] * B.VEC[f][0] + B.VEC[f1][1] * B.VEC[f][1] == 0 and can_take(b, p, s, DIRS[(DIRS.index(f1) + 2) % 4]):
                shape = "outer_left" if f1 == ccw(f) else "outer_right"
        if shape == "straight":
            front = b.get(step(p, DIRS[(DIRS.index(f) + 2) % 4]))
            if is_stairs(front) and dict(front[1]).get("half") == half:
                f2 = dict(front[1]).get("facing")
                if f2 in DIRS and B.VEC[f2][0] * B.VEC[f][0] + B.VEC[f2][1] * B.VEC[f][1] == 0 and can_take(b, p, s, f2):
                    shape = "inner_left" if f2 == ccw(f) else "inner_right"
        pr["shape"] = shape
        b[p] = (s[0], tuple(sorted(pr.items())))


def can_take(b, p, s, d):
    o = b.get(step(p, d))
    return not is_stairs(o) or dict(o[1]).get("facing") != dict(s[1]).get("facing") or dict(o[1]).get("half") != dict(s[1]).get("half")


def fix_joins(b):
    """Fences, walls, panes and bars joined to what is beside them."""
    for p, s in list(b.items()):
        n = B.short(s[0])
        kind = "fence" if n.endswith("_fence") else "pane" if (n.endswith("_pane") or n == "iron_bars") else "wall" if n.endswith("_wall") else None
        if not kind:
            continue
        pr = dict(s[1])
        for d in DIRS:
            o = b.get(step(p, d))
            on = B.short(o[0]) if o else ""
            joined = False
            if o:
                if kind == "fence":
                    joined = on.endswith("_fence") or on.endswith("_fence_gate") or B.is_full(o[0])
                elif kind == "pane":
                    joined = on.endswith("_pane") or on == "iron_bars" or B.is_full(o[0]) or on.endswith("_wall")
                else:
                    joined = on.endswith("_wall") or on.endswith("_fence_gate") or B.is_full(o[0]) or on.endswith("_pane")
            if kind == "wall":
                pr[d] = "low" if joined else "none"
            else:
                pr[d] = "true" if joined else "false"
        if kind == "wall":
            pr["up"] = "true"
        b[p] = (s[0], tuple(sorted(pr.items())))


# ---- porches

def porch(pl):
    """What stands at the door, by the style: a canopy, an arbour, a landing, a boardwalk, a deck."""
    L = pl.look
    if pl.door is None:
        return
    dx, dy, dz = pl.door
    side = pl.front
    out = B.VEC[side]
    right = B.VEC[DIRS[(DIRS.index(side) + 1) % 4]]
    kind = L["porch"]

    def at(a, f, yy):
        """a along the wall (to the door's right), f out from it."""
        return (dx + right[0] * a + out[0] * f, yy, dz + right[1] * a + out[1] * f)
    inward = DIRS[(DIRS.index(side) + 2) % 4]
    if kind == "canopy":
        for a in (-1, 0, 1):
            pl.put(at(a, 1, dy + 3), S(cut(L["roof"], "stairs"), facing=inward, half="bottom", shape="straight"))
        for a in (-2, 2):
            pl.put(at(a, 1, dy + 3), S(cut(L["roof"], "stairs"), facing=inward, half="bottom", shape="straight"))
            pl.put(at(a, 1, dy + 2), S(cut(L["wood2"], "stairs"), facing=inward, half="top", shape="straight"))
    elif kind == "arbour":
        for a in (-2, 2):
            for yy in range(dy, dy + 3):
                pl.put(at(a, 1, yy), S(cut(L["wood"], "fence")))
        for a in range(-2, 3):
            pl.put(at(a, 1, dy + 3), S("azalea_leaves" if a % 2 else "flowering_azalea_leaves", persistent=True, distance=1, waterlogged=False))
    elif kind == "steps":
        for a in (-2, 2):
            pl.put(at(a, 1, dy), S(cut(L["base_cut"], "wall")))
            pl.put(at(a, 1, dy + 1), S("lantern", hanging=False, waterlogged=False))
    elif kind in ("boardwalk", "deck"):
        x0 = min(p[0] for p in pl.b)
        x1 = max(p[0] for p in pl.b)
        z0 = min(p[2] for p in pl.b)
        z1 = max(p[2] for p in pl.b)
        floor_y = dy - 1
        if kind == "boardwalk":
            # along the front, covered
            wd = 2
            span = range(-((x1 - x0) // 2), (x1 - x0) // 2 + 1) if side in ("north", "south") else range(-((z1 - z0) // 2), (z1 - z0) // 2 + 1)
            for a in span:
                for f in (1, 2):
                    q = at(a, f, floor_y)
                    if q not in pl.b:
                        pl.put(q, S(L["floor"]))
                post = abs(a) == max(span) or a % 3 == 0 and a != 0
                if post:
                    for yy in range(dy, dy + L["bay_h"]):
                        pl.put(at(a, wd, yy), S(cut(L["wood"], "fence")))
                pl.put(at(a, 1, dy + L["bay_h"]), S(cut(L["wood"], "slab"), type="bottom"))
                pl.put(at(a, 2, dy + L["bay_h"]), S(cut(L["wood"], "slab"), type="bottom"))
        else:
            # a deck all round, railed, open at the door
            for x in range(x0 - 2, x1 + 3):
                for z in range(z0 - 2, z1 + 3):
                    if (x, floor_y, z) in pl.b:
                        continue
                    inside = x0 <= x <= x1 and z0 <= z <= z1
                    if inside:
                        continue
                    ring = x in (x0 - 2, x1 + 2) or z in (z0 - 2, z1 + 2)
                    pl.put((x, floor_y, z), S(f"{L['wood2']}_planks"))
                    if ring:
                        pl.put((x, floor_y + 1, z), S(cut(L["wood2"], "fence")))
            for f in (1, 2):
                for a in (-1, 0, 1):
                    q = at(a, f, floor_y + 1)
                    if q in pl.b and B.short(pl.b[q][0]).endswith("_fence"):
                        pl.b.pop(q)
            for a in (-1, 0, 1):
                pl.put(at(a, 3, floor_y), S(cut(L["wood2"], "stairs"), facing=inward, half="bottom", shape="straight"))


# ---- inside

def free(pl, p):
    return p not in pl.b and (p[0], p[1] + 1, p[2]) not in pl.b and (p[0], p[1] - 1, p[2]) in pl.b


def room_cells(pl, yb, rect):
    a0, c0, a1, c1 = rect
    return [(x, yb, z) for x in range(a0 + 1, a1) for z in range(c0 + 1, c1) if free(pl, (x, yb, z))]


def walls_of(pl, p):
    """The sides of a cell that are against a wall (a solid block beside it, two high)."""
    out = []
    for d in DIRS:
        q = step(p, d)
        if q in pl.b and (q[0], q[1] + 1, q[2]) in pl.b and B.is_full(pl.b[q][0]):
            out.append(d)
    return out


def path_cells(pl, yb, rect):
    """The way in kept clear: from the door straight in to the room's middle (on the ground floor), and about the ladder."""
    keep = set()
    if pl.door and pl.door[1] == yb:
        a0, c0, a1, c1 = rect
        mid = ((a0 + a1) // 2, (c0 + c1) // 2)
        p = list(pl.door)
        inward = B.VEC[DIRS[(DIRS.index(pl.front) + 2) % 4]]
        for _ in range(20):
            p[0] += inward[0]
            p[2] += inward[1]
            keep.add((p[0], yb, p[2]))
            for side in (-1, 1):
                keep.add((p[0] + inward[1] * side, yb, p[2] + inward[0] * side))
            if (p[0], p[2]) == mid or not (a0 < p[0] < a1 and c0 < p[2] < c1):
                break
    return keep


def place_against(pl, cells, avoid, count, make):
    """Puts up to count things (make(cell, wall_side) -> {pos: state} or None) against the walls, away from the way in."""
    done = 0
    pl.rng.shuffle(cells)
    for c in cells:
        if done >= count:
            break
        if c in avoid or not free(pl, c):
            continue
        sides = walls_of(pl, c)
        if not sides:
            continue
        got = make(c, sides[0])
        if not got:
            continue
        if any(q in avoid or (q in pl.b) for q in got):
            continue
        for q, st in got.items():
            pl.put(q, st)
            avoid.add(q)
        done += 1
    return done


def bed_at(pl, colour):
    def make(c, wall):
        foot = step(c, DIRS[(DIRS.index(wall) + 2) % 4])
        if not free(pl, foot):
            return None
        return {c: S(colour, facing=wall, part="head", occupied=False), foot: S(colour, facing=wall, part="foot", occupied=False)}
    return make


def single(state):
    def make(c, wall):
        n, pr = state
        pr = dict(pr)
        if "facing" in pr:
            pr["facing"] = DIRS[(DIRS.index(wall) + 2) % 4]
        return {c: (n, tuple(sorted(pr.items())))}
    return make


def table(pl):
    L = pl.look

    def make(c, wall):
        # a table out from the wall, a chair at it
        t = step(c, DIRS[(DIRS.index(wall) + 2) % 4])
        ch = step(t, DIRS[(DIRS.index(wall) + 2) % 4])
        if not (free(pl, t) and free(pl, ch)):
            return None
        return {t: S(cut(L["wood"], "fence")), (t[0], t[1] + 1, t[2]): S(f"{L['wood']}_pressure_plate", powered=False),
                ch: S(cut(L["wood"], "stairs"), facing=wall, half="bottom", shape="straight")}
    return make


def ladder(pl, yb, rect, up_to):
    """A ladder from one floor to the next, the floor above opened for it."""
    a0, c0, a1, c1 = rect
    for x in range(a0 + 1, a1):
        for z in range(c0 + 1, c1):
            c = (x, yb, z)
            if not free(pl, c):
                continue
            for d in DIRS:
                w = step(c, d)
                if w in pl.b and B.is_full(pl.b[w][0]) and all((w[0], y, w[2]) in pl.b for y in range(yb, up_to + 1)):
                    facing = DIRS[(DIRS.index(d) + 2) % 4]
                    if not all((x, y, z) not in pl.b or y == up_to for y in range(yb, up_to + 1)):
                        continue
                    for y in range(yb, up_to + 1):
                        pl.put((x, y, z), S("ladder", facing=facing, waterlogged=False))
                    return (x, z)
    return None


def furnish(pl, kind, trade=None, beds=2):
    """Each floor fitted out: beds upstairs (or at the back), a table, a chest; a workshop's station by the door."""
    L = pl.look
    floors = pl.floors_at
    placed_beds = 0
    for fi, (yb, rect) in enumerate(floors):
        avoid = path_cells(pl, yb, rect)
        if fi + 1 < len(floors):
            nxt = floors[fi + 1][0]
            spot = ladder(pl, yb, rect, nxt - 1)
            if spot:
                avoid.update({(spot[0] + dx, yb, spot[1] + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)})
                avoid.update({(spot[0] + dx, nxt, spot[1] + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)})
        cells = room_cells(pl, yb, rect)
        top_floor = fi == len(floors) - 1
        ground = fi == 0
        if kind == "workshop" and ground and trade:
            st = STATION[trade]
            n = st if ":" in st else "minecraft:" + st
            state = (n, (("facing", "north"),)) if B.short(n) in ("smoker", "blast_furnace", "loom", "stonecutter", "lectern", "grindstone") or n.startswith("wildminds:") else (n, ())
            if B.short(n) == "grindstone":
                state = (n, (("face", "floor"), ("facing", "north")))
            place_against(pl, cells, avoid, 1, single(state))
            work_props(pl, cells, avoid, trade)
        if (beds and placed_beds < beds) and (top_floor or len(floors) == 1):
            placed_beds += place_against(pl, cells, avoid, beds - placed_beds, bed_at(pl, "minecraft:" + L["bed"]))
        place_against(pl, cells, avoid, 1, table(pl))
        place_against(pl, cells, avoid, 1, single(S("chest", facing="north", type="single", waterlogged=False)))
        if ground:
            place_against(pl, cells, avoid, 1, single(S("crafting_table")))
            place_against(pl, cells, avoid, 1, single(S("furnace", facing="north", lit=False)))
        else:
            place_against(pl, cells, avoid, 2, single(S("bookshelf")))
        place_against(pl, cells, avoid, 1, single(S(f"potted_{pl.rng.choice(['poppy', 'azure_bluet', 'fern', 'red_tulip', 'cornflower'])}")))
        # light
        a0, c0, a1, c1 = rect
        ceil = (floors[fi + 1][0] - 1) if fi + 1 < len(floors) else None
        if ceil is not None:
            pl.light(a0, c0, a1, c1, ceil)
        else:
            for x in range(a0 + 2, a1 - 1, 4):
                for z in range(c0 + 2, c1 - 1, 4):
                    q = (x, yb, z)
                    if free(pl, q) and q not in avoid:
                        pl.put(q, S("lantern", hanging=False, waterlogged=False))
                        break
    return placed_beds


def work_props(pl, cells, avoid, trade):
    """A work corner from the interior kit that fits the trade (its own stations left out), else barrels' worth of chests."""
    props = P.load("props")["props"]
    want = {"toolsmith": "smithing", "weaponsmith": "smithing", "armorer": "smelt", "cleric": "brew", "mason": "smelt"}.get(trade)
    for part in props:
        if "work" not in part["tags"] or not want or want not in part["src"].lower():
            continue
        blocks = {p: st for p, st in P.decode(part).items() if st[0] not in POI and B.short(st[0]) not in ("smithing_table", "anvil")}
        if place_prop(pl, cells, avoid, blocks):
            return True
    return False


def place_prop(pl, cells, avoid, blocks):
    """A prop set against a wall where it fits whole (turned to face the room)."""
    if not blocks:
        return False
    for c in list(cells):
        if c in avoid:
            continue
        sides = walls_of(pl, c)
        if not sides:
            continue
        k = (DIRS.index(sides[0]) - DIRS.index("north")) % 4
        turned = B.turn_blocks(blocks, k)
        sx = max(p[0] for p in turned) + 1
        sz = max(p[2] for p in turned) + 1
        for ox in range(-sx + 1, 1):
            for oz in range(-sz + 1, 1):
                placed = {(c[0] + p[0] + ox, c[1] + p[1], c[2] + p[2] + oz): st for p, st in turned.items()}
                if all(q not in pl.b and q not in avoid and (q[1] > c[1] or (q[0], q[1] - 1, q[2]) in pl.b) for q in placed):
                    if max(p[1] for p in turned) > 3:
                        continue
                    for q, st in placed.items():
                        pl.put(q, st)
                        avoid.add(q)
                    return True
    return False


# ---- the buildings

NAMES = {
    "hearthwood": {"home": ["cottage", "townhouse"], "town": ["market hall", "guildhall"], "capital": ["great hall"]},
    "mossbough": {"home": ["moss cottage", "bough house"], "town": ["moot hall", "watch tower"], "capital": ["bough keep"]},
    "rimehold": {"home": ["rime cottage", "gable house"], "town": ["market hall", "watch tower"], "capital": ["rime keep"]},
    "dustfront": {"home": ["shack", "frontier house"], "town": ["trading post", "saloon"], "capital": ["governor's house"]},
    "lanterncourt": {"home": ["lantern house", "court house"], "town": ["tea house", "lantern tower"], "capital": ["lantern palace"]},
}
COUNTS = {"home": 2, "workshop": 3, "town": 2, "capital": 1}
WEIGHTS = {"home": 3, "workshop": 2, "town": 1, "capital": 1}


def tower(pl, x0, z0, size, y0, floors, door=False, front="south"):
    top, rect = pl.box(x0, z0, x0 + size - 1, z0 + size - 1, y0, floors, front=front, door=door, jetty=False)
    if pl.look["roof_shape"] == "hip":
        rtop = pl.hip(*rect, top + 1, 1)
    else:
        rtop = pl.hip(*rect, top + 1, 1, flare=False)
    return top, rect, rtop


def design(name, kind, variant, seed):
    """One building: (plan, title, trade, beds)."""
    L = LOOKS[name]
    rng = random.Random(seed)
    pl = Plan(L, rng)
    title = L["title"] + " " + (NAMES[name][kind][variant] if kind in NAMES[name] else "")
    trade, beds = None, 0
    if kind == "home":
        W, D, floors = ((9, 7, 1) if variant == 0 else (11, 9, 2))
        top, rect = pl.box(0, 0, W - 1, D - 1, 0, floors)
        rtop = pl.roof(*rect, top + 1)
        pl.chimney(rect[2] - 2, rect[1] - 1, 1, rtop)
        porch(pl)
        beds = furnish(pl, "home", beds=2)
    elif kind == "workshop":
        trade = TRADES[name][variant % len(TRADES[name])]
        title = L["title"] + " " + trade + "'s workshop"
        W, D, floors = (11, 9, 1 if variant % 2 == 0 else 2)
        top, rect = pl.box(0, 0, W - 1, D - 1, 0, floors)
        rtop = pl.roof(*rect, top + 1)
        pl.chimney(rect[0] + 2, rect[1] - 1, 1, rtop)
        porch(pl)
        beds = furnish(pl, "workshop", trade=trade, beds=1 if floors > 1 else 0)
    elif kind == "town":
        if variant == 0:
            # an open hall below (a market), a hall above
            W, D = 15, 11
            top, rect = pl.box(0, 0, W - 1, D - 1, 0, 2, door=False, open_ground=True, jetty=False)
            rtop = pl.roof(*rect, top + 1)
            # a stair up, at the back
            stalls(pl, rect)
            stair_up(pl, rect)
            furnish(pl, "town", beds=0)
            # (an open hall's door is its arches: one is marked for the village's street)
            pl.door = (W // 2, 1, D - 1)
            pl.front = "south"
            pl.b.pop((W // 2, 1, D - 1), None)
            pl.b[(W // 2, 1, D - 1)] = S(L["door"], facing="south", half="lower", hinge="left", open=True, powered=False)
            pl.b[(W // 2, 2, D - 1)] = S(L["door"], facing="south", half="upper", hinge="left", open=True, powered=False)
        elif name == "dustfront":
            W, D = 13, 9
            top, rect = pl.box(0, 0, W - 1, D - 1, 0, 2)
            pl.roof(*rect, top + 1)
            porch(pl)
            beds = furnish(pl, "home", beds=4)
        else:
            top, rect, rtop = tower(pl, 0, 0, 7, 0, 4, door=True)
            porch(pl)
            furnish(pl, "town", beds=0)
    else:
        # the capital's: a hall with towers at its front corners (the lanterns' palace in tiers)
        if name == "lanterncourt":
            top, rect = pl.box(0, 0, 16, 12, 0, 1)
            pl.hip(*rect, top + 1, 1)
            top2, rect2 = pl.box(3, 2, 13, 10, top + 2, 1, door=False)
            pl.hip(*rect2, top2 + 1, 1)
            top3, rect3 = pl.box(5, 4, 11, 8, top2 + 2, 1, door=False)
            pl.hip(*rect3, top3 + 1, 1)
            porch(pl)
            beds = furnish(pl, "home", beds=2)
        else:
            top, rect = pl.box(0, 0, 16, 10, 0, 2, jetty=False)
            rtop = pl.roof(*rect, top + 1)
            for tx in (-2, 14):
                ttop, trect, _ = tower(pl, tx, 8, 5, 0, 3)
                # into the hall from each tower
                for y in (1, 2):
                    for x, z in ((tx + 2, 8), ((tx + 4) if tx < 0 else tx, 9)):
                        pl.b.pop((x, y, z), None)
                for y in range(ttop + 1, ttop + 3):
                    pass
                pl.put((tx + 2, ttop - 1, 13), S(f"{L['accent']}_wall_banner", facing="south"))
            porch(pl)
            beds = furnish(pl, "home", beds=2)
            throne(pl, rect)
    pl.finish()
    return pl, title.strip(), trade, beds


def stalls(pl, rect):
    """Market stalls under an open hall, from the kit's stalls (or tables)."""
    props = [p for p in P.load("props")["props"] if "stall" in p["tags"] or "flowers" in p["tags"]]
    a0, c0, a1, c1 = rect
    yb = pl.floors_at[0][0]
    cells = room_cells(pl, yb, rect)
    avoid = path_cells(pl, yb, rect)
    for x in range(a0 + 2, a1 - 1, 4):
        for z in (c0 + 2, c1 - 2):
            for dx in (0, 1):
                pl.put((x + dx, yb, z), S(cut(pl.look["wood"], "fence")))
                pl.put((x + dx, yb + 1, z), S(f"{pl.rng.choice(['white', pl.look['accent']])}_carpet"))
            pl.put((x, yb, z + (1 if z < (c0 + c1) // 2 else -1)), S("barrel", facing="up", open=False) if False else S("chest", facing="north", type="single", waterlogged=False))


def stair_up(pl, rect):
    a0, c0, a1, c1 = rect
    yb = pl.floors_at[0][0]
    up = pl.floors_at[1][0] - 1
    for i in range(up - yb + 1):
        x = a0 + 2 + i
        pl.put((x, yb + i, c0 + 1), S(cut(pl.look["wood"], "stairs"), facing="east", half="bottom", shape="straight"))
        pl.b.pop((x, up, c0 + 1), None) if yb + i < up else None
        for k in range(i):
            pl.put((a0 + 2 + k, yb + i - 1, c0 + 1), S(pl.look["floor"])) if k < i - 1 else None
    for x in range(a0 + 2, a0 + 2 + (up - yb) + 2):
        pl.b.pop((x, up, c0 + 1), None)
        pl.b.pop((x, up, c0 + 2), None)


def throne(pl, rect):
    a0, c0, a1, c1 = rect
    yb = pl.floors_at[0][0]
    mid = (a0 + a1) // 2
    pl.put((mid, yb, c0 + 1), S("gold_block"))
    pl.put((mid, yb + 1, c0 + 1), S(cut(pl.look["wood2"], "stairs"), facing="north", half="bottom", shape="straight"))
    for x in (mid - 1, mid + 1):
        pl.put((x, yb + 2, c0), S(f"{pl.look['accent']}_wall_banner", facing="south"))


def all_designs(only=None):
    for name in LOOKS:
        if only and name not in only:
            continue
        for kind, n in COUNTS.items():
            for v in range(n):
                seed = hash((name, kind, v)) & 0xFFFF if False else sum(map(ord, name + kind)) * 31 + v
                yield name, kind, v, seed


def to_build(pl):
    import library
    b = library.Build()
    xs = [p[0] for p in pl.b]
    ys = [p[1] for p in pl.b]
    zs = [p[2] for p in pl.b]
    lo = (min(xs), min(ys), min(zs))
    for p, (n, pr) in pl.b.items():
        b.put((p[0] - lo[0], p[1] - lo[1], p[2] - lo[2]), n, pr)
    door = (pl.door[0] - lo[0], pl.door[1] - lo[1], pl.door[2] - lo[2]) if pl.door else None
    return b, door


def main(args):
    import library
    import nbt
    out = os.path.join(HERE, "..", "..", "src", "main", "resources")
    for name, kind, v, seed in all_designs(args or None):
        pl, title, trade, beds = design(name, kind, v, seed)
        build, door = to_build(pl)
        L = LOOKS[name]
        style = L["style"]
        front = pl.front or "south"
        template, door_at, size, beds_n, villagers = library.piece(build, kind, door, front, style, None, True)
        piece = f"{name}_{kind}_{v + 1}"
        path = os.path.join(out, "data", "wildminds", "structure", "library", style, piece + ".nbt")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        nbt.write(path, template)
        credits = P.load(L["family"])["credits"]
        meta = {"kind": kind, "title": title, "styles": [style], "weight": WEIGHTS[kind], "beds": beds_n,
                "trade": (("wildminds:" if ":" in STATION[trade] else "minecraft:") + trade) if trade else "", "size": size, "door": door_at,
                "front": front, "look": L["title"], "source": "kit:" + L["family"], "credit": ", ".join(credits)}
        mpath = os.path.join(out, "data", "wildminds", "library", piece + ".json")
        os.makedirs(os.path.dirname(mpath), exist_ok=True)
        with open(mpath, "w") as f:
            json.dump(meta, f, indent=2)
            f.write("\n")
        print(f"{piece}: {title}, {size[0]}x{size[1]}x{size[2]}, {beds_n} beds, {villagers} villagers" + (f", {trade}" if trade else ""))


def preview(out, args):
    import render
    os.makedirs(out, exist_ok=True)
    for name, kind, v, seed in all_designs(args or None):
        pl, title, trade, beds = design(name, kind, v, seed)
        render.render(pl.b, os.path.join(out, f"{name}_{kind}_{v + 1}.png"), scale=6, title=f"{title} ({beds} beds)")
