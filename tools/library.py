#!/usr/bin/env python3
"""Wild Minds' structure library: buildings made elsewhere (exported from a builder such as Bloxelizer, or saved with a
structure block or a schematic mod), made into pieces of the game's villages.

Each build is read from its export, then:
  - trimmed to what was built;
  - given its front door (found, or given with --door): a doorstep in front of it joins the village streets, as the
    game's own houses do (a jigsaw named building_entrance);
  - set on a footing (cobblestone; sandstone in the desert) that Moog's Structure Lib's pillar processor carries down to
    the ground on a slope;
  - for a home or a workshop, given a villager (a jigsaw into the village's villagers);
  - made in each of the five village styles: its main wood becomes the style's (oak for plains, spruce for taiga and
    snowy, acacia for savanna; sandstone, with jungle doors and fences, for the desert). --keep-materials keeps it as
    built, in every style.

What it is (a home, a workshop, a town building or a capital's), its beds, its trade and where its door is are written
beside it, for the mod: homes and workshops join the game's villages as they are made; growing villages build homes
for their families, workshops for trades they lack, town buildings once they are towns, and a hall for a capital.

Reads: Sponge schematics (.schem, versions 1 to 3), Litematica (.litematic), the game's structure files (.nbt).

Usage, from the wildminds folder:
  python3 tools/library.py add BUILD --kind home|workshop|town|capital [--name NAME] [--title "family house"]
      [--door X,Y,Z] [--front north|east|south|west] [--trade baker] [--weight 2] [--styles plains,desert]
      [--keep-materials] [--credit "Bloxelizer"] [--out src/main/resources]
  python3 tools/library.py list [--out ...]
  python3 tools/library.py remove NAME [--out ...]
"""
import argparse
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import nbt  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
RESOURCES = os.path.join(HERE, "..", "src", "main", "resources")
DATA_VERSION = 4903
STYLES = ["plains", "taiga", "snowy", "savanna", "desert"]
KINDS = ["home", "workshop", "town", "capital"]
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
OPPOSITE = {"north": "south", "south": "north", "west": "east", "east": "west"}
# the workstations of the trades (the game's and Wild Minds' own)
STATIONS = {
    "minecraft:composter": "minecraft:farmer", "minecraft:smoker": "minecraft:butcher", "minecraft:cartography_table": "minecraft:cartographer",
    "minecraft:brewing_stand": "minecraft:cleric", "minecraft:blast_furnace": "minecraft:armorer", "minecraft:grindstone": "minecraft:weaponsmith",
    "minecraft:smithing_table": "minecraft:toolsmith", "minecraft:fletching_table": "minecraft:fletcher", "minecraft:cauldron": "minecraft:leatherworker",
    "minecraft:water_cauldron": "minecraft:leatherworker", "minecraft:barrel": "minecraft:fisherman", "minecraft:loom": "minecraft:shepherd",
    "minecraft:lectern": "minecraft:librarian", "minecraft:stonecutter": "minecraft:mason", "wildminds:bread_oven": "wildminds:baker",
    "wildminds:joinery_bench": "wildminds:carpenter", "wildminds:honey_extractor": "wildminds:beekeeper", "wildminds:ore_sluice": "wildminds:miner",
    "wildminds:chopping_block": "wildminds:lumberjack",
}
WOODS = ["dark_oak", "pale_oak", "oak", "spruce", "birch", "jungle", "acacia", "mangrove", "cherry", "crimson", "warped"]
WOOD_PARTS = ["planks", "log", "wood", "stem", "hyphae", "stairs", "slab", "fence_gate", "fence", "door", "trapdoor", "button", "pressure_plate",
              "wall_hanging_sign", "hanging_sign", "wall_sign", "sign"]
STYLE_WOOD = {"plains": "oak", "taiga": "spruce", "snowy": "spruce", "savanna": "acacia"}


def fail(msg):
    print("library: " + msg, file=sys.stderr)
    sys.exit(1)


# ---- a build: its blocks and what is in them

class Build:
    def __init__(self):
        self.blocks = {}  # (x, y, z) -> (name, ((key, value), ...))
        self.nbts = {}  # (x, y, z) -> the block entity, as a structure keeps it (with its "id")

    def put(self, pos, name, props=(), data=None):
        self.blocks[pos] = (name, tuple(sorted(props)))
        if data is not None:
            self.nbts[pos] = data
        else:
            self.nbts.pop(pos, None)

    def solid(self):
        return {p: b for p, b in self.blocks.items() if b[0] not in AIR}

    def bounds(self):
        ps = list(self.solid())
        if not ps:
            fail("the build is empty")
        return [min(p[i] for p in ps) for i in range(3)], [max(p[i] for p in ps) for i in range(3)]


def state(text):
    """("minecraft:oak_stairs", (("facing", "east"), ...)) from "minecraft:oak_stairs[facing=east,...]"."""
    m = re.fullmatch(r"([^\[]+)(?:\[(.*)\])?", text.strip())
    name = m.group(1)
    if ":" not in name:
        name = "minecraft:" + name
    props = []
    if m.group(2):
        for kv in m.group(2).split(","):
            if "=" in kv:
                k, v = kv.split("=", 1)
                props.append((k.strip(), v.strip()))
    return name, tuple(sorted(props))


def varints(data):
    out = []
    i = 0
    while i < len(data):
        v = 0
        shift = 0
        while True:
            b = data[i] & 0xFF
            i += 1
            v |= (b & 0x7F) << shift
            if not b & 0x80:
                break
            shift += 7
        out.append(v)
    return out


def read_schem(root):
    """A Sponge schematic, version 1, 2 or 3."""
    if "Schematic" in root:
        root = root["Schematic"]
    w, h, length = (root["Width"] & 0xFFFF, root["Height"] & 0xFFFF, root["Length"] & 0xFFFF)
    if isinstance(root.get("Blocks"), dict):
        blocks = root["Blocks"]
        palette, data, entities = blocks["Palette"], blocks["Data"], blocks.get("BlockEntities", [])
    elif "Palette" in root and "BlockData" in root:
        palette, data, entities = root["Palette"], root["BlockData"], root.get("BlockEntities", root.get("TileEntities", []))
    else:
        fail("this looks like an old MCEdit schematic (numeric block ids); export it as a Sponge .schem, a .litematic or a .nbt instead")
    names = {i: state(s) for s, i in palette.items()}
    b = Build()
    for i, v in enumerate(varints(data)):
        x = i % w
        z = (i // w) % length
        y = i // (w * length)
        name, props = names[v]
        b.put((x, y, z), name, props)
    for e in entities:
        pos = tuple(e["Pos"])
        data = dict(e.get("Data", {k: v for k, v in e.items() if k not in ("Pos", "Id")}))
        data.pop("Pos", None)
        data["id"] = e.get("Id", data.get("id", ""))
        if pos in b.blocks:
            b.nbts[pos] = data
    return b


def read_litematic(root):
    """A Litematica schematic (its regions, together)."""
    b = Build()
    for region in root["Regions"].values():
        p, s = region["Position"], region["Size"]
        sx, sy, sz = abs(s["x"]), abs(s["y"]), abs(s["z"])
        ox = p["x"] + (s["x"] + 1 if s["x"] < 0 else 0)
        oy = p["y"] + (s["y"] + 1 if s["y"] < 0 else 0)
        oz = p["z"] + (s["z"] + 1 if s["z"] < 0 else 0)
        palette = [(e["Name"], tuple(sorted(e.get("Properties", {}).items()))) for e in region["BlockStatePalette"]]
        bits = max(2, (len(palette) - 1).bit_length())
        mask = (1 << bits) - 1
        longs = [v & 0xFFFFFFFFFFFFFFFF for v in region["BlockStates"]]
        for i in range(sx * sy * sz):
            start = i * bits
            li, off = start >> 6, start & 63
            v = longs[li] >> off
            if off + bits > 64:
                v |= longs[li + 1] << (64 - off)
            v &= mask
            x = i % sx
            z = (i // sx) % sz
            y = i // (sx * sz)
            name, props = palette[v]
            b.put((ox + x, oy + y, oz + z), name, props)
        for e in region.get("TileEntities", []):
            pos = (ox + e["x"], oy + e["y"], oz + e["z"])
            data = {k: v for k, v in e.items() if k not in ("x", "y", "z")}
            if pos in b.blocks:
                b.nbts[pos] = data
    return b


def read_structure(root):
    """The game's own structure file."""
    palette = root["palette"] if "palette" in root else root["palettes"][0]
    names = [(e["Name"], tuple(sorted(e.get("Properties", {}).items()))) for e in palette]
    b = Build()
    for e in root["blocks"]:
        name, props = names[e["state"]]
        b.put(tuple(e["pos"]), name, props, e.get("nbt"))
    return b


def read(path):
    ext = os.path.splitext(path)[1].lower()
    if ext == ".mcstructure":
        fail("Bedrock .mcstructure files are not read; export for Java Edition (.schem, .litematic or .nbt)")
    try:
        root = nbt.read(path)
    except OSError:
        fail(path + " is not a gzipped NBT file; export as .schem, .litematic or .nbt")
    if ext == ".litematic" or "Regions" in root:
        return read_litematic(root)
    if "palette" in root or "palettes" in root:
        return read_structure(root)
    return read_schem(root)


# ---- making it a village piece

def is_door(b):
    return b[0].endswith("_door") and dict(b[1]).get("half") == "lower"


def front_door(build, given=None):
    """The front door (its lower half) and which way out it faces: the door with the least built between it and outside."""
    lo, hi = build.bounds()
    solid = build.solid()
    doors = [p for p, b in solid.items() if is_door(b)] if given is None else [given]
    best = None
    for d in doors:
        if d not in solid or not is_door(solid[d]):
            fail(f"no door's lower half at {d}")
        facing = dict(solid[d][1]).get("facing", "north")
        for way in (facing, OPPOSITE[facing]):
            step = DIRS[way]
            p = list(d)
            blocked = 0
            while lo[0] <= p[0] <= hi[0] and lo[2] <= p[2] <= hi[2]:
                p[0] += step[0]
                p[2] += step[2]
                q = tuple(p)
                if q in solid and lo[0] <= p[0] <= hi[0] and lo[2] <= p[2] <= hi[2]:
                    blocked += 1
                if (p[0], p[1] + 1, p[2]) in solid and lo[0] <= p[0] <= hi[0] and lo[2] <= p[2] <= hi[2]:
                    blocked += 1
            score = (blocked, d[1])
            if best is None or score < best[0]:
                best = (score, d, way)
    return (best[1], best[2]) if best else None


def trade_of(build, given):
    if given:
        return given if ":" in given else ("wildminds:" if given in ("baker", "carpenter", "beekeeper", "miner", "lumberjack") else "minecraft:") + given
    found = [b[0] for b in build.solid().values() if b[0] in STATIONS]
    # (a barrel or a cauldron is as often for keeping things in: the other stations first)
    found.sort(key=lambda n: n in ("minecraft:barrel", "minecraft:cauldron", "minecraft:water_cauldron"))
    return STATIONS[found[0]] if found else ""


def restyle(name, props, style, wood):
    """{name}, in {style}: its main wood (and, in the desert, its cobblestone) made the style's."""
    if wood is None:
        return name, props
    ns, path = name.split(":", 1)
    if ns != "minecraft":
        return name, props
    if style == "desert" and path.startswith("cobblestone"):
        return "minecraft:" + path.replace("cobblestone", "sandstone"), props
    m = re.fullmatch(r"(stripped_)?(" + "|".join(WOODS) + r")_(" + "|".join(WOOD_PARTS) + r")", path)
    if not m or m.group(2) != wood:
        return name, props
    stripped, part = m.group(1) or "", m.group(3)
    part = {"stem": "log", "hyphae": "wood"}.get(part, part)
    if style != "desert":
        to = STYLE_WOOD[style]
        return f"minecraft:{stripped}{to}_{part}", props
    keep = dict(props)
    if part == "planks":
        return "minecraft:smooth_sandstone", ()
    if part in ("log", "wood"):
        return "minecraft:cut_sandstone", ()
    if part == "stairs":
        return "minecraft:smooth_sandstone_stairs", props
    if part == "slab":
        return "minecraft:smooth_sandstone_slab", props
    return f"minecraft:jungle_{part}", tuple(sorted(keep.items()))


def main_wood(build):
    counts = {}
    for name, _ in build.solid().values():
        m = re.fullmatch(r"minecraft:(stripped_)?(" + "|".join(WOODS) + r")_(" + "|".join(WOOD_PARTS) + r")", name)
        if m:
            counts[m.group(2)] = counts.get(m.group(2), 0) + 1
    return max(counts, key=counts.get) if counts else None


def text(name, props):
    return name + ("[" + ",".join(f"{k}={v}" for k, v in props) + "]" if props else "")


def piece(build, kind, door, front, style, wood, keep):
    """The village piece of {build} for {style}: as a structure template (a dict to write), with its doorstep."""
    lo, hi = build.bounds()
    floor_y = door[1] - 1 if door else lo[1]
    # (moved so the build starts at 0, 1, 0 above its footing; a block more in front for the doorstep, if it needs it)
    step = DIRS[front]
    pad = [0, 0, 0]
    out_x, out_z = None, None
    if door:
        p = [door[0], door[2]]
        while lo[0] <= p[0] <= hi[0] and lo[2] <= p[1] <= hi[2]:
            p[0] += step[0]
            p[1] += step[2]
        out_x, out_z = p
    else:
        mid = ((lo[0] + hi[0]) // 2, (lo[2] + hi[2]) // 2)
        out_x = {"west": lo[0] - 1, "east": hi[0] + 1}.get(front, mid[0])
        out_z = {"north": lo[2] - 1, "south": hi[2] + 1}.get(front, mid[1])
    minx, minz = min(lo[0], out_x), min(lo[2], out_z)
    maxx, maxz = max(hi[0], out_x), max(hi[2], out_z)
    base = lo[1]
    size = [maxx - minx + 1, hi[1] - base + 2, maxz - minz + 1]

    def at(p):
        return (p[0] - minx, p[1] - base + 1, p[2] - minz)

    blocks = {}
    nbts = {}
    footing = "minecraft:sandstone" if style == "desert" else "minecraft:cobblestone"
    solid = build.solid()
    # air within the build's walls, from its floor up (what stood there is cleared)
    for x in range(lo[0], hi[0] + 1):
        for z in range(lo[2], hi[2] + 1):
            for y in range(max(base, floor_y + 1), hi[1] + 1):
                blocks[at((x, y, z))] = ("minecraft:air", ())
    for p, (name, props) in solid.items():
        blocks[at(p)] = (name, props) if keep else restyle(name, props, style, wood)
        if p in build.nbts:
            nbts[at(p)] = build.nbts[p]
    # the footing, under the bottom of each column
    for (x, y, z) in list(solid):
        if y == base:
            blocks[(x - minx, 0, z - minz)] = (footing, ())
    # the doorstep: joined to the village streets
    step_at = (out_x - minx, floor_y - base + 1, out_z - minz)
    path = "smooth_sandstone_stairs" if style == "desert" else (STYLE_WOOD.get(style, "oak") + "_stairs")
    stairs = f"minecraft:{path}[facing={OPPOSITE[front]},half=bottom,shape=straight,waterlogged=false]"
    blocks[step_at] = ("minecraft:jigsaw", (("orientation", f"{front}_up"),))
    nbts[step_at] = {"id": "minecraft:jigsaw", "joint": "aligned", "name": "minecraft:building_entrance", "target": "minecraft:building_entrance",
                     "pool": f"minecraft:village/{style}/streets", "final_state": stairs}
    # (under the doorstep, footing too)
    if step_at[1] > 0:
        blocks.setdefault((step_at[0], 0, step_at[2]), (footing, ()))
    # villagers, for a home or a workshop: on the floor inside, away from the door
    beds = sum(1 for b in solid.values() if b[0].endswith("_bed") and dict(b[1]).get("part") == "head")
    villagers = (min(2, max(1, beds)) if kind == "home" else 1) if kind in ("home", "workshop") else 0
    spots = []
    cx, cz = (lo[0] + hi[0]) / 2, (lo[2] + hi[2]) / 2
    for (x, y, z), b in solid.items():
        if y != floor_y or b[0] in AIR or "door" in b[0] or b[0].endswith("_bed") or b[0] in STATIONS:
            continue
        if (x, y + 1, z) in solid or (x, y + 2, z) in solid:
            continue
        if not (lo[0] < x < hi[0] and lo[2] < z < hi[2]):
            continue
        if door and abs(x - door[0]) + abs(z - door[2]) <= 1:
            continue
        spots.append(((x - cx) ** 2 + (z - cz) ** 2, (x, y, z), b))
    spots.sort()
    placed = 0
    for _, p, b in spots:
        if placed >= villagers:
            break
        q = at(p)
        floor = text(*((b[0], b[1]) if keep else restyle(b[0], b[1], style, wood)))
        blocks[q] = ("minecraft:jigsaw", (("orientation", "up_north"),))
        nbts[q] = {"id": "minecraft:jigsaw", "joint": "rollable", "name": "minecraft:bottom", "target": "minecraft:bottom",
                   "pool": f"minecraft:village/{style}/villagers", "final_state": floor}
        placed += 1
    palette, index, out = [], {}, []
    for pos in sorted(blocks, key=lambda p: (p[1], p[2], p[0])):
        key = blocks[pos]
        if key not in index:
            index[key] = len(palette)
            entry = {"Name": key[0]}
            if key[1]:
                entry["Properties"] = {k: v for k, v in key[1]}
            palette.append(entry)
        e = {"pos": [nbt.Tag(nbt.INT, c) for c in pos], "state": index[key]}
        if pos in nbts:
            e["nbt"] = nbts[pos]
        out.append(e)
    template = {"size": [nbt.Tag(nbt.INT, c) for c in size], "entities": nbt.Tag(nbt.LIST, []), "blocks": out, "palette": palette,
                "DataVersion": DATA_VERSION}
    return template, list(step_at), size, beds, placed


def add(args):
    build = read(args.build)
    kind = args.kind
    name = args.name or re.sub(r"[^a-z0-9_]+", "_", os.path.splitext(os.path.basename(args.build))[0].lower()).strip("_")
    if not re.fullmatch(r"[a-z0-9_]+", name):
        fail("a name is letters, digits and _ only: " + name)
    given = tuple(int(c) for c in args.door.split(",")) if args.door else None
    found = front_door(build, given)
    if found:
        door, front = found
    elif args.front:
        door, front = None, args.front
    else:
        fail("no door found: give one with --door X,Y,Z (its lower half, as placed in the build), or a side with --front")
    if args.front and found:
        front = args.front
    wood = None if args.keep_materials else main_wood(build)
    styles = args.styles.split(",") if args.styles else STYLES
    for s in styles:
        if s not in STYLES:
            fail("no such style: " + s)
    trade = trade_of(build, args.trade) if kind == "workshop" else ""
    if kind == "workshop" and not trade:
        fail("a workshop wants a workstation in it (or give its trade with --trade)")
    size = beds = None
    door_at = None
    for s in styles:
        template, door_at, size, beds, villagers = piece(build, kind, door, front, s, wood, args.keep_materials)
        path = os.path.join(args.out, "data", "wildminds", "structure", "library", s, name + ".nbt")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        nbt.write(path, template)
    meta = {"kind": kind, "title": args.title or name.replace("_", " "), "styles": styles, "weight": args.weight, "beds": beds, "trade": trade,
            "size": size, "door": door_at, "front": front, "source": os.path.basename(args.build), "credit": args.credit or ""}
    mpath = os.path.join(args.out, "data", "wildminds", "library", name + ".json")
    os.makedirs(os.path.dirname(mpath), exist_ok=True)
    with open(mpath, "w") as f:
        json.dump(meta, f, indent=2)
        f.write("\n")
    print(f"{name}: a {kind} ({meta['title']}), {size[0]}x{size[1]}x{size[2]}, {beds} bed{'s' if beds != 1 else ''}"
          + (f", {trade}" if trade else "") + f", door to the {front}, main wood {wood or 'kept'}; in {', '.join(styles)}")
    if kind == "home" and beds == 0:
        print("  note: a home with no bed: nobody can live in it")
    if max(size[0], size[2]) > 24:
        print("  note: wider than 24 blocks: it may not fit between a village's streets (a village grows it fine)")


def entries(out):
    d = os.path.join(out, "data", "wildminds", "library")
    if not os.path.isdir(d):
        return []
    return sorted(f[:-5] for f in os.listdir(d) if f.endswith(".json"))


def main():
    ap = argparse.ArgumentParser(description="Wild Minds' structure library")
    sub = ap.add_subparsers(dest="cmd", required=True)
    a = sub.add_parser("add", help="make a build into a village piece")
    a.add_argument("build")
    a.add_argument("--kind", required=True, choices=KINDS)
    a.add_argument("--name")
    a.add_argument("--title")
    a.add_argument("--door")
    a.add_argument("--front", choices=list(DIRS))
    a.add_argument("--trade")
    a.add_argument("--weight", type=int, default=2)
    a.add_argument("--styles")
    a.add_argument("--keep-materials", action="store_true")
    a.add_argument("--credit")
    a.add_argument("--out", default=RESOURCES)
    ls = sub.add_parser("list", help="the library")
    ls.add_argument("--out", default=RESOURCES)
    rm = sub.add_parser("remove", help="take a build out of the library")
    rm.add_argument("name")
    rm.add_argument("--out", default=RESOURCES)
    args = ap.parse_args()
    if args.cmd == "add":
        add(args)
    elif args.cmd == "list":
        for n in entries(args.out):
            with open(os.path.join(args.out, "data", "wildminds", "library", n + ".json")) as f:
                m = json.load(f)
            print(f"{n}: {m['kind']}, {m['title']}, {'x'.join(map(str, m['size']))}, beds {m['beds']}" + (f", {m['trade']}" if m["trade"] else ""))
    elif args.cmd == "remove":
        os.remove(os.path.join(args.out, "data", "wildminds", "library", args.name + ".json"))
        for s in STYLES:
            p = os.path.join(args.out, "data", "wildminds", "structure", "library", s, args.name + ".nbt")
            if os.path.exists(p):
                os.remove(p)
        print("removed " + args.name)


if __name__ == "__main__":
    main()
