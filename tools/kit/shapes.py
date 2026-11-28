"""Shapes for the composer: footprints of any outline (rectangles and their unions, circles, octagons, rings, steps),
walls laid along each straight run of an outline, floors stacked from each storey's own footprint, and roofs made as a
height field over a footprint: hipped, gabled, conical (a spire), domed, a gambrel, a shed, a flat terrace with a
parapet or battlements."""
import math

import blocks as B

DIRS = B.DIRS
VEC = B.VEC


# ---- footprints: sets of (x, z)

def rect(x0, z0, w, d):
    return {(x, z) for x in range(x0, x0 + w) for z in range(z0, z0 + d)}


def circle(cx, cz, r):
    """A round footprint (r its radius; a little fuller than a true circle, as the game's round towers are drawn)."""
    return {(x, z) for x in range(cx - r, cx + r + 1) for z in range(cz - r, cz + r + 1) if (x - cx) ** 2 + (z - cz) ** 2 <= r * r + r * 0.8}


def octagon(x0, z0, w, cut=None):
    cut = cut if cut is not None else max(1, w // 3)
    out = set()
    for x in range(w):
        for z in range(w):
            dx = min(x, w - 1 - x)
            dz = min(z, w - 1 - z)
            if dx + dz >= cut:
                out.add((x0 + x, z0 + z))
    return out


def ring(outer, inner):
    return outer - inner


def union(*ms):
    out = set()
    for m in ms:
        out |= m
    return out


def shift(m, dx, dz):
    return {(x + dx, z + dz) for x, z in m}


def dilate(m, n=1):
    out = set(m)
    for _ in range(n):
        out |= {(x + dx, z + dz) for x, z in out for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
    return out


def bounds(m):
    xs = [c[0] for c in m]
    zs = [c[1] for c in m]
    return min(xs), min(zs), max(xs), max(zs)


def edge(m):
    """The outline: cells of the footprint with anything outside it about them (corners too)."""
    return {(x, z) for x, z in m if any((x + dx, z + dz) not in m for dx in (-1, 0, 1) for dz in (-1, 0, 1))}


def inside(m):
    return m - edge(m)


def as_mask(area):
    """A footprint from a box (x0, z0, x1, z1) or a footprint already."""
    if isinstance(area, tuple):
        x0, z0, x1, z1 = area
        return rect(x0, z0, x1 - x0 + 1, z1 - z0 + 1)
    return area


def runs(m):
    """The outline's straight runs, for walls: [(d, [cells left to right seen from outside])], d the way out; and the
    corners (outline cells on no one run)."""
    e = edge(m)
    outward = {}
    for c in e:
        ds = [d for d in DIRS if (c[0] + VEC[d][0], c[1] + VEC[d][1]) not in m]
        outward[c] = ds
    used = set()
    out = []
    for d in DIRS:
        along = {"south": (1, 0), "north": (-1, 0), "east": (0, -1), "west": (0, 1)}[d]
        cells = [c for c, ds in outward.items() if ds == [d]]
        cells_set = set(cells)
        starts = [c for c in cells if (c[0] - along[0], c[1] - along[1]) not in cells_set]
        for s in starts:
            run = [s]
            while True:
                n = (run[-1][0] + along[0], run[-1][1] + along[1])
                if n in cells_set:
                    run.append(n)
                else:
                    break
            out.append((d, run))
            used.update(run)
    corners = e - used
    return out, corners


# ---- roofs as height fields

def distances(region, metric):
    """Each cell's distance in to the region's edge (1 at the rim): "cheb" (a hip), "x"/"z" (a gable, measured across
    that axis), "euclid" (a cone or a dome)."""
    if metric == "euclid":
        outside = [c for c in dilate(region, 1) if c not in region]
        out = {}
        for c in region:
            out[c] = min(math.hypot(c[0] - o[0], c[1] - o[1]) for o in outside)
        return out
    out = {}
    for c in region:
        x, z = c
        if metric == "z":
            # across z (the ridge runs along x)
            a = 1
            while (x, z - a) in region:
                a += 1
            b = 1
            while (x, z + b) in region:
                b += 1
            out[c] = min(a, b)
        elif metric == "x":
            a = 1
            while (x - a, z) in region:
                a += 1
            b = 1
            while (x + b, z) in region:
                b += 1
            out[c] = min(a, b)
        else:
            pass
    if metric == "cheb":
        # in from the outside, a step each ring (corners too)
        frontier = [c for c in dilate(region, 1) if c not in region]
        seen = {c: 0 for c in frontier}
        i = 0
        while i < len(frontier):
            c = frontier[i]
            i += 1
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    q = (c[0] + dx, c[1] + dz)
                    if q in region and q not in seen:
                        seen[q] = seen[c] + 1
                        frontier.append(q)
        return {c: seen[c] for c in region}
    return out


def heights(region, kind, pitch=1.0, axis="z"):
    """The roof's height over each cell (in blocks, from its eaves)."""
    if kind in ("hip", "pyramid"):
        d = distances(region, "cheb")
        return {c: (v - 1) * pitch for c, v in d.items()}
    if kind == "curve":
        # concave, as an eastern roof: shallow at the eaves, rising ever steeper to the ridge
        d = distances(region, "cheb")
        return {c: 0.45 * (v - 1) ** 1.6 * pitch for c, v in d.items()}
    if kind == "gable":
        d = distances(region, axis)
        return {c: (v - 1) * pitch for c, v in d.items()}
    if kind == "cone":
        d = distances(region, "euclid")
        return {c: max(0.0, v - 1) * pitch for c, v in d.items()}
    if kind == "dome":
        d = distances(region, "euclid")
        r = max(d.values())
        return {c: math.sqrt(max(0.0, r * r - (r - v) ** 2)) * pitch * 0.9 for c, v in d.items()}
    if kind == "gambrel":
        d = distances(region, axis)
        return {c: (min(v - 1, 2) * 2 + max(0, v - 3) * 0.5) * pitch for c, v in d.items()}
    if kind == "shed":
        lo = min(c[1] if axis == "z" else c[0] for c in region)
        return {c: ((c[1] if axis == "z" else c[0]) - lo) * 0.5 * pitch for c in region}
    raise ValueError(kind)
