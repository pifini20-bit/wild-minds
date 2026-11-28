"""Reads blocks out of a saved world's region files (1.16-1.17 and 1.18+ chunk formats)."""
import io
import os
import struct
import sys
import zlib
import gzip

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
import nbt  # noqa: E402


def _nbt(data):
    f = io.BytesIO(data)
    kind = f.read(1)[0]
    nbt._read(f, nbt.STRING)
    return nbt._read(f, kind)


def chunks(path):
    """(cx, cz, root) of each chunk saved in a region file."""
    with open(path, "rb") as f:
        head = f.read(4096)
        if len(head) < 4096:
            return
        for i in range(1024):
            off = int.from_bytes(head[i * 4:i * 4 + 3], "big")
            count = head[i * 4 + 3]
            if off == 0 or count == 0:
                continue
            f.seek(off * 4096)
            n = struct.unpack(">i", f.read(4))[0]
            kind = f.read(1)[0]
            raw = f.read(n - 1)
            try:
                if kind == 2:
                    data = zlib.decompress(raw)
                elif kind == 1:
                    data = gzip.decompress(raw)
                elif kind == 3:
                    data = raw
                else:
                    continue
                yield _nbt(data)
            except Exception:
                continue


def _state(e):
    props = tuple(sorted((k, str(v)) for k, v in e.get("Properties", {}).items()))
    name = e["Name"]
    return name, props


def sections(root):
    """(cx, cz, sy, palette, indices[4096]) of each section with blocks."""
    if "Level" in root:
        lv = root["Level"]
        cx, cz = lv["xPos"], lv["zPos"]
        for s in lv.get("Sections", []):
            pal = s.get("Palette")
            states = s.get("BlockStates")
            if not pal or states is None:
                continue
            yield cx, cz, s["Y"], [_state(e) for e in pal], _unpack(states, len(pal))
    else:
        cx, cz = root["xPos"], root["zPos"]
        for s in root.get("sections", []):
            bs = s.get("block_states")
            if not bs:
                continue
            pal = bs["palette"]
            if "data" not in bs:
                yield cx, cz, s["Y"], [_state(e) for e in pal], [0] * 4096
                continue
            yield cx, cz, s["Y"], [_state(e) for e in pal], _unpack(bs["data"], len(pal))


def _unpack(longs, n):
    bits = max(4, (n - 1).bit_length())
    per = 64 // bits
    mask = (1 << bits) - 1
    out = []
    for v in longs:
        v &= 0xFFFFFFFFFFFFFFFF
        for j in range(per):
            out.append((v >> (j * bits)) & mask)
            if len(out) == 4096:
                return out
    out.extend([0] * (4096 - len(out)))
    return out


def blocks(region_dir, near=None):
    """{(x, y, z): (name, props)} of every non-air block in the world's regions (optionally only regions in `near`)."""
    out = {}
    for fn in sorted(os.listdir(region_dir)):
        if not fn.endswith(".mca"):
            continue
        _, rx, rz, _ = fn.split(".")
        if near is not None and (int(rx), int(rz)) not in near:
            continue
        for root in chunks(os.path.join(region_dir, fn)):
            for cx, cz, sy, pal, idx in sections(root):
                for i, p in enumerate(idx):
                    name, props = pal[p]
                    if name in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air"):
                        continue
                    x = cx * 16 + (i & 15)
                    z = cz * 16 + ((i >> 4) & 15)
                    y = sy * 16 + (i >> 8)
                    out[(x, y, z)] = (name, props)
    return out
