"""Builds as they were uploaded (on showcase plates, terrain, in boxes, many to a file) parted into specimens: each
building, tree and prop on its own, the showcase taken away."""
import collections

import blocks as B


def solid(build):
    return {p: s for p, s in build.items() if s[0] not in B.AIR}


def to_vanilla(build):
    out = {}
    for p, (n, pr) in build.items():
        v = B.vanilla(n, pr)
        if v is not None and v[0] not in B.AIR and B.short(v[0]) not in ("barrier", "light", "structure_block", "jigsaw", "command_block"):
            out[p] = v
    return out


def strip_plates(build):
    """Flat layers at the bottom that cover most of the build's area (a showcase's plate, a terrain base) taken away."""
    if not build:
        return build
    by_y = collections.defaultdict(list)
    for p, s in build.items():
        by_y[p[1]].append((p, s))
    xs = [p[0] for p in build]
    zs = [p[2] for p in build]
    area = (max(xs) - min(xs) + 1) * (max(zs) - min(zs) + 1)
    out = dict(build)
    for y in sorted(by_y):
        layer = by_y[y]
        plate = sum(1 for _, s in layer if B.short(s[0]) in B.PLATE or B.short(s[0]) in B.GROUND or B.short(s[0]) in ("stone", "deepslate", "tuff"))
        if len(layer) > 0.35 * area and plate > 0.6 * len(layer):
            for p, _ in layer:
                out.pop(p, None)
        else:
            break
    return out


def strip_ground(build):
    """The ground (dirt, grass, sand, water and their plants) taken away, and any stone joined to it at the bottom."""
    out = {p: s for p, s in build.items() if B.short(s[0]) not in B.GROUND}
    if not out:
        return out
    # stone under and about the build's lowest layer (a terrain base) joined to the bottom
    low = min(p[1] for p in out)
    natural = {"stone", "andesite", "diorite", "granite", "tuff", "deepslate", "calcite", "dripstone_block", "cobbled_deepslate", "mossy_cobblestone",
               "moss_block", "cobblestone", "smooth_basalt", "basalt"}
    seeds = [p for p, s in out.items() if p[1] == low and B.short(s[0]) in natural]
    layer_n = sum(1 for p in out if p[1] == low)
    if seeds and len(seeds) > 0.5 * layer_n:
        seen = set(seeds)
        stack = list(seeds)
        while stack:
            x, y, z = stack.pop()
            for d in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0)):
                q = (x + d[0], y + d[1], z + d[2])
                if q in out and q not in seen and B.short(out[q][0]) in natural and q[1] <= low + 6:
                    seen.add(q)
                    stack.append(q)
        if len(seen) > 200:
            for p in seen:
                out.pop(p, None)
    return out


def strip_box(build):
    """A showcase box (walls of one plain block about the build) taken away: big flat sheets of one block."""
    if not build:
        return build
    out = dict(build)
    for axis in (0, 2):
        planes = collections.defaultdict(list)
        for p, s in build.items():
            planes[(p[axis], s[0])].append(p)
        for (c, name), ps in planes.items():
            if B.short(name) not in B.PLATE:
                continue
            ys = [p[1] for p in ps]
            other = 2 - axis
            us = [p[other] for p in ps]
            span = (max(ys) - min(ys) + 1) * (max(us) - min(us) + 1)
            if len(ps) > 300 and len(ps) > 0.8 * span:
                for p in ps:
                    out.pop(p, None)
    return out


def components(build, reach=1):
    """The build's connected parts (blocks touching, corners too)."""
    left = set(build)
    out = []
    while left:
        start = left.pop()
        part = [start]
        stack = [start]
        while stack:
            x, y, z = stack.pop()
            for dx in range(-reach, reach + 1):
                for dy in range(-reach, reach + 1):
                    for dz in range(-reach, reach + 1):
                        q = (x + dx, y + dy, z + dz)
                        if q in left:
                            left.remove(q)
                            part.append(q)
                            stack.append(q)
        out.append({p: build[p] for p in part})
    return out


def normal(part):
    lo = [min(p[i] for p in part) for i in range(3)]
    return {(p[0] - lo[0], p[1] - lo[1], p[2] - lo[2]): s for p, s in part.items()}


def size(part):
    return [max(p[i] for p in part) - min(p[i] for p in part) + 1 for i in range(3)]


def kind(part):
    """What a specimen is: "building", "tree", "prop" or "junk" (letters, scraps)."""
    n = len(part)
    sx, sy, sz = size(part)
    names = [B.short(s[0]) for s in part.values()]
    leaves = sum(1 for s in names if s.endswith("_leaves"))
    logs = sum(1 for s in names if s.endswith("_log") or s.endswith("_wood"))
    roofish = sum(1 for s in names if s.endswith("_stairs") or s.endswith("_slab"))
    doors = sum(1 for p, s in part.items() if B.is_door(s))
    if n < 12:
        return "junk"
    if leaves + logs > 0.6 * n and leaves > 0.25 * n:
        return "tree"
    if sy <= 2 and n > 40 and sum(1 for s in names if "wool" in s or "concrete" in s or "terracotta" in s) > 0.6 * n:
        return "junk"
    if sy >= 5 and min(sx, sz) >= 5 and roofish > 0.08 * n and n > 150 and (doors or n > 400):
        return "building"
    if n <= 2500:
        return "prop"
    return "building" if roofish > 0.05 * n else "junk"


def part(build, gap=1):
    """Specimens of a build: [(kind, blocks)], each moved to start at 0."""
    b = to_vanilla(solid(build))
    b = strip_box(b)
    b = strip_plates(b)
    b = strip_ground(b)
    out = []
    for c in components(b, gap):
        k = kind(c)
        if k != "junk":
            out.append((k, normal(c)))
    out.sort(key=lambda kc: -len(kc[1]))
    return out
