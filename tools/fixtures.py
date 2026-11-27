#!/usr/bin/env python3
"""Test builds for the structure library (for the game tests only: never in the mod): four small buildings written as a
builder would export them, one in each format the importer reads, and run through it into the test resources.

  test_family_home   a home with two beds and a chest       (Sponge schematic, version 2)
  test_tavern        a town building: tables and barrels     (Sponge schematic, version 3)
  test_great_hall    a capital's hall                       (Litematica)
  test_forge         a workshop, its blast furnace          (the game's structure file)

Run from the wildminds folder: python3 tools/fixtures.py
"""
import os
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import nbt  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "gametest", "resources")
DATA_VERSION = 4903


class Draft:
    """A build, as drawn: its size, and the block at each place (air where nothing is)."""

    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.blocks = {}
        self.entities = {}

    def put(self, x, y, z, s, entity=None):
        self.blocks[(x, y, z)] = s if ":" in s.split("[")[0] else "minecraft:" + s
        if entity:
            self.entities[(x, y, z)] = entity

    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.put(x, y, z, s)

    def at(self, x, y, z):
        return self.blocks.get((x, y, z), "minecraft:air")

    def box(self, wood, walls, floor, sy):
        """Floor, walls with log corners, a flat roof."""
        sx, _, sz = self.size
        self.fill(0, 0, 0, sx - 1, 0, sz - 1, floor)
        for y in range(1, sy - 1):
            for x in range(sx):
                for z in range(sz):
                    if x in (0, sx - 1) or z in (0, sz - 1):
                        corner = x in (0, sx - 1) and z in (0, sz - 1)
                        self.put(x, y, z, f"{wood}_log[axis=y]" if corner else walls)
        self.fill(0, sy - 1, 0, sx - 1, sy - 1, sz - 1, f"{wood}_planks")


def varint(v):
    out = []
    while True:
        b = v & 0x7F
        v >>= 7
        if v:
            out.append(b | 0x80)
        else:
            out.append(b)
            return out


def schem(d, path, version):
    sx, sy, sz = d.size
    palette = {}
    data = []
    for y in range(sy):
        for z in range(sz):
            for x in range(sx):
                s = d.at(x, y, z)
                if s not in palette:
                    palette[s] = len(palette)
                data.extend(varint(palette[s]))
    pal = {s: nbt.Tag(nbt.INT, i) for s, i in palette.items()}
    blob = nbt.Tag(nbt.BYTE_ARRAY, data)
    if version == 2:
        entities = [dict({"Pos": nbt.Tag(nbt.INT_ARRAY, list(p)), "Id": e["id"]}, **{k: v for k, v in e.items() if k != "id"})
                    for p, e in d.entities.items()]
        root = {"Version": 2, "DataVersion": DATA_VERSION, "Width": nbt.Tag(nbt.SHORT, sx), "Height": nbt.Tag(nbt.SHORT, sy),
                "Length": nbt.Tag(nbt.SHORT, sz), "PaletteMax": len(palette), "Palette": pal, "BlockData": blob,
                "BlockEntities": nbt.Tag(nbt.LIST, entities), "Offset": nbt.Tag(nbt.INT_ARRAY, [0, 0, 0])}
    else:
        entities = [{"Pos": nbt.Tag(nbt.INT_ARRAY, list(p)), "Id": e["id"], "Data": {k: v for k, v in e.items() if k != "id"}}
                    for p, e in d.entities.items()]
        root = {"Schematic": {"Version": 3, "DataVersion": DATA_VERSION, "Width": nbt.Tag(nbt.SHORT, sx), "Height": nbt.Tag(nbt.SHORT, sy),
                              "Length": nbt.Tag(nbt.SHORT, sz), "Offset": nbt.Tag(nbt.INT_ARRAY, [0, 0, 0]),
                              "Blocks": {"Palette": pal, "Data": blob, "BlockEntities": nbt.Tag(nbt.LIST, entities)}}}
    nbt.write(path, root)


def split(s):
    if "[" not in s:
        return {"Name": s}
    name, props = s[:-1].split("[", 1)
    return {"Name": name, "Properties": dict(kv.split("=", 1) for kv in props.split(","))}


def litematic(d, path):
    sx, sy, sz = d.size
    palette = ["minecraft:air"]
    values = []
    for y in range(sy):
        for z in range(sz):
            for x in range(sx):
                s = d.at(x, y, z)
                if s not in palette:
                    palette.append(s)
                values.append(palette.index(s))
    bits = max(2, (len(palette) - 1).bit_length())
    longs = [0] * ((len(values) * bits + 63) // 64)
    for i, v in enumerate(values):
        start = i * bits
        li, off = start >> 6, start & 63
        longs[li] |= (v << off) & 0xFFFFFFFFFFFFFFFF
        if off + bits > 64:
            longs[li + 1] |= v >> (64 - off)
    signed = [v - (1 << 64) if v >= 1 << 63 else v for v in longs]
    tiles = [dict({"x": p[0], "y": p[1], "z": p[2]}, **e) for p, e in d.entities.items()]
    region = {"Position": {"x": 0, "y": 0, "z": 0}, "Size": {"x": sx, "y": sy, "z": sz},
              "BlockStatePalette": [split(s) for s in palette], "BlockStates": nbt.Tag(nbt.LONG_ARRAY, signed),
              "TileEntities": nbt.Tag(nbt.LIST, tiles), "Entities": nbt.Tag(nbt.LIST, []), "PendingBlockTicks": nbt.Tag(nbt.LIST, []),
              "PendingFluidTicks": nbt.Tag(nbt.LIST, [])}
    root = {"Version": 6, "MinecraftDataVersion": DATA_VERSION, "Metadata": {"Name": "test", "Author": "Wild Minds tests"},
            "Regions": {"main": region}}
    nbt.write(path, root)


def structure(d, path):
    palette, index, blocks = [], {}, []
    for p, s in sorted(d.blocks.items()):
        if s not in index:
            index[s] = len(palette)
            palette.append(split(s))
        e = {"pos": [nbt.Tag(nbt.INT, c) for c in p], "state": index[s]}
        if p in d.entities:
            e["nbt"] = d.entities[p]
        blocks.append(e)
    nbt.write(path, {"size": [nbt.Tag(nbt.INT, c) for c in d.size], "entities": nbt.Tag(nbt.LIST, []), "blocks": blocks, "palette": palette,
                     "DataVersion": DATA_VERSION})


def door(d, x, z, wood, facing):
    d.put(x, 1, z, f"{wood}_door[facing={facing},half=lower,hinge=left,open=false,powered=false]")
    d.put(x, 2, z, f"{wood}_door[facing={facing},half=upper,hinge=left,open=false,powered=false]")


def family_home():
    d = Draft(9, 5, 7)
    d.box("oak", "oak_planks", "oak_planks", 5)
    door(d, 4, 6, "oak", "north")
    d.put(2, 2, 0, "glass_pane[east=true,north=false,south=false,waterlogged=false,west=true]")
    for bx in (1, 7):
        d.put(bx, 1, 1, "red_bed[facing=north,occupied=false,part=head]")
        d.put(bx, 1, 2, "red_bed[facing=north,occupied=false,part=foot]")
    d.put(4, 1, 1, "chest[facing=south,type=single,waterlogged=false]", {"id": "minecraft:chest", "Items": nbt.Tag(nbt.LIST, [])})
    d.put(4, 3, 3, "lantern[hanging=true,waterlogged=false]")
    return d


def tavern():
    d = Draft(11, 5, 9)
    d.box("spruce", "spruce_planks", "spruce_planks", 5)
    door(d, 0, 4, "spruce", "east")
    for x, z in ((3, 2), (3, 6), (7, 2), (7, 6)):
        d.put(x, 1, z, "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
        d.put(x, 2, z, "spruce_pressure_plate[powered=false]")
    d.put(9, 1, 1, "barrel[facing=up,open=false]", {"id": "minecraft:barrel", "Items": nbt.Tag(nbt.LIST, [])})
    d.put(9, 1, 7, "barrel[facing=up,open=false]", {"id": "minecraft:barrel", "Items": nbt.Tag(nbt.LIST, [])})
    d.put(5, 3, 4, "lantern[hanging=true,waterlogged=false]")
    return d


def great_hall():
    d = Draft(13, 7, 11)
    d.box("dark_oak", "stone_bricks", "polished_andesite", 7)
    door(d, 6, 0, "dark_oak", "south")
    d.fill(5, 1, 9, 7, 1, 9, "red_carpet")
    d.put(6, 1, 9, "dark_oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
    for z in range(2, 9, 2):
        d.put(1, 2, z, "wall_torch[facing=east]")
        d.put(11, 2, z, "wall_torch[facing=west]")
    return d


def forge():
    d = Draft(9, 5, 9)
    d.box("oak", "cobblestone", "cobblestone", 5)
    door(d, 8, 4, "oak", "west")
    d.put(4, 1, 1, "blast_furnace[facing=south,lit=false]", {"id": "minecraft:blast_furnace", "Items": nbt.Tag(nbt.LIST, [])})
    d.put(2, 1, 1, "anvil[facing=east]")
    d.put(6, 1, 1, "water_cauldron[level=3]")
    return d


def main():
    tmp = tempfile.mkdtemp(prefix="wildminds-fixtures-")
    builds = [
        ("test_family_home", "home", family_home(), "schem2", ".schem", ["--title", "family house"]),
        ("test_tavern", "town", tavern(), "schem3", ".schem", ["--title", "tavern"]),
        ("test_great_hall", "capital", great_hall(), "litematic", ".litematic", ["--title", "great hall"]),
        ("test_forge", "workshop", forge(), "nbt", ".nbt", ["--title", "forge"]),
    ]
    for name, kind, d, fmt, ext, extra in builds:
        path = os.path.join(tmp, name + ext)
        if fmt == "schem2":
            schem(d, path, 2)
        elif fmt == "schem3":
            schem(d, path, 3)
        elif fmt == "litematic":
            litematic(d, path)
        else:
            structure(d, path)
        subprocess.run([sys.executable, os.path.join(HERE, "library.py"), "add", path, "--kind", kind, "--name", name, "--out", OUT,
                        "--credit", "Wild Minds tests"] + extra, check=True)


if __name__ == "__main__":
    main()
