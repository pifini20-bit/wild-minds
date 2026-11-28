"""Buildings broken down into the kit's parts.

From each building specimen:
  - its walls are found (the faces the outside air meets, plane by plane), and each is cut into bays: the spans between
    its posts, or about its windows, each with what stands just in front of it (shutters, sills, flower boxes, lamps).
    A bay with a door is a doorway; with glass, a window; a bay of timbers and fill alone, a panel;
  - its materials, by the part each plays (frame, fill, base, roof, trim, glass);
  - its roof: what it is made of, and how steep it is.
Props and trees are kept whole.
"""
import collections

import blocks as B

DIRS = ["north", "east", "south", "west"]


def outside_air(build, lo, hi):
    """The air cells reached from outside the build's box (one cell bigger all round)."""
    x0, y0, z0 = lo[0] - 1, lo[1] - 1, lo[2] - 1
    x1, y1, z1 = hi[0] + 1, hi[1] + 1, hi[2] + 1
    start = (x0, y1, z0)
    seen = {start}
    stack = [start]
    while stack:
        x, y, z = stack.pop()
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (x + dx, y + dy, z + dz)
            if q in seen or q in build:
                continue
            if not (x0 <= q[0] <= x1 and y0 <= q[1] <= y1 and z0 <= q[2] <= z1):
                continue
            seen.add(q)
            stack.append(q)
    return seen


def frame(d):
    """For a face looking out to d: (inward step, along-the-wall step) as (dx, dz)."""
    vx, vz = B.VEC[d]
    inward = (-vx, -vz)
    # along the wall, left to right as seen from outside
    along = {"north": (-1, 0), "south": (1, 0), "east": (0, -1), "west": (0, 1)}[d]
    return inward, along


def wall_like(state):
    n = state[0]
    s = B.short(n)
    if s.endswith("_stairs") or s.endswith("_slab"):
        return False
    return B.is_full(n) or B.is_glass(n) or B.is_log(n) or B.is_door(state) or s.endswith("_door")


def opening(state):
    """Whether a block in a wall's line makes a window or a doorway (glass, a lattice, bars, shutters, a door)."""
    s = B.short(state[0])
    return B.is_glass(state[0]) or s.endswith("_door") or s in ("scaffolding", "iron_bars", "iron_chain") or s.endswith("_bars") \
        or s.endswith("_fence") or s.endswith("_pane") or s.endswith("_trapdoor") or s.endswith("_fence_gate")


def deco_like(state):
    s = B.short(state[0])
    return not B.is_full(state[0]) or B.is_leaves(state[0])


def faces(build, air, lo, hi):
    """Each wall face: (d, t0, cells, ray) where t0 is the face's front plane, cells the (u, y) whose wall stands within two
    blocks behind it, and ray (u, y) -> {plane: state} the blocks met looking in."""
    out = []
    for d in DIRS:
        inward, along = frame(d)
        ray = collections.defaultdict(dict)
        for p, s in build.items():
            x, y, z = p
            plane = x * inward[0] + z * inward[1]
            u = x * along[0] + z * along[1]
            ray[(u, y)][plane] = s
        first = {}
        for c, r in ray.items():
            walls = [t for t, s in r.items() if wall_like(s)]
            if walls:
                t = min(walls)
                # it must be seen from outside: open air (or only decoration) in front of it
                x, y, z = pos_of(d, t, c)
                f = (x - inward[0], y, z - inward[1])
                if f in air or (f in build and deco_like(build[f])):
                    first[c] = t
        hist = collections.Counter(first.values())
        used = set()
        for t0, n in hist.most_common():
            if n < 15 or t0 in used:
                continue
            cells = {c for c, t in first.items() if t0 <= t <= t0 + 2}
            if len(cells) < 15:
                continue
            used.update((t0, t0 + 1, t0 + 2))
            out.append((d, t0, cells, ray))
    return out


def rects(cells):
    """Connected stretches of a face (4-way), as (u0, u1, y0, y1, cells)."""
    left = set(cells)
    out = []
    while left:
        s = left.pop()
        comp = [s]
        stack = [s]
        while stack:
            u, y = stack.pop()
            for q in ((u + 1, y), (u - 1, y), (u, y + 1), (u, y - 1)):
                if q in left:
                    left.remove(q)
                    comp.append(q)
                    stack.append(q)
        us = [c[0] for c in comp]
        ys = [c[1] for c in comp]
        u0, u1, y0, y1 = min(us), max(us), min(ys), max(ys)
        if u1 - u0 + 1 >= 3 and y1 - y0 + 1 >= 3 and len(comp) >= 0.55 * (u1 - u0 + 1) * (y1 - y0 + 1):
            out.append((u0, u1, y0, y1, set(comp)))
    return out


def pos_of(d, plane, c):
    inward, along = frame(d)
    u, y = c
    if inward[0] != 0:
        return (plane * inward[0], y, u * along[1])
    return (u * along[0], y, plane * inward[1])


def front_state(ray, c, t0):
    """The frontmost wall block of a cell, within the face's two blocks of depth."""
    r = ray.get(c, {})
    for t in (t0, t0 + 1, t0 + 2):
        s = r.get(t)
        if s and wall_like(s):
            return s
    return None


def bay_spans(ray, t0, u0, u1, y0, y1):
    """Where one floor of a stretch of wall is cut: [(a, b)] spans along it (posts between them left out), and the posts."""
    h = y1 - y0 + 1
    posts = []
    for u in range(u0, u1 + 1):
        logs = 0
        for y in range(y0, y1 + 1):
            s = front_state(ray, (u, y), t0)
            if s and B.is_log(s[0]) and dict(s[1]).get("axis", "y") == "y":
                logs += 1
        if logs >= 0.7 * h:
            posts.append(u)
    spans = []
    if len(posts) >= 2:
        edges = [u0 - 1] + posts + [u1 + 1]
        for a, b in zip(edges, edges[1:]):
            if 1 <= b - a - 1 <= 6:
                spans.append((a + 1, b - 1))
        return spans, posts

    def glassy(u):
        return any(window_at(ray, t0, (u, y)) for y in range(y0, y1 + 1))
    runs = []
    for u in range(u0, u1 + 1):
        if glassy(u):
            if runs and u == runs[-1][1] + 1:
                runs[-1][1] = u
            else:
                runs.append([u, u])
    last = u0 - 1
    for a, b in runs:
        a2, b2 = max(a - 1, last + 1, u0), min(b + 1, u1)
        if 1 <= b2 - a2 + 1 <= 6:
            spans.append((a2, b2))
            last = b2
    return spans, posts


def window_at(ray, t0, c):
    """Whether a cell of a face is a window or doorway: an opening in the wall's line, or set back deeper than a wall is."""
    r = ray.get(c, {})
    for t in (t0, t0 + 1, t0 + 2):
        st = r.get(t)
        if st and opening(st):
            return True
    walls = [t for t, st in r.items() if wall_like(st) and t >= t0]
    return bool(walls) and min(walls) >= t0 + 2


def floors(ray, t0, u0, u1, y0, y1):
    """A stretch of wall cut into floors: at its beams (rows of lying logs); a tall floor with none, about its windows."""
    rows = []
    for y in range(y0, y1 + 1):
        n = 0
        for u in range(u0, u1 + 1):
            s = front_state(ray, (u, y), t0)
            if s and B.is_log(s[0]) and dict(s[1]).get("axis", "y") != "y":
                n += 1
        if n >= 0.6 * (u1 - u0 + 1):
            rows.append(y)
    edges = [y0 - 1] + rows + [y1 + 1]
    out = []
    for lo, hi in zip(edges, edges[1:]):
        a, b = lo + 1, hi - 1
        if b - a + 1 < 2:
            continue
        if b - a + 1 <= 8:
            out.append((a, b))
            continue
        win = [y for y in range(a, b + 1) if any(window_at(ray, t0, (u, y)) for u in range(u0, u1 + 1))]
        groups = []
        for y in win:
            if groups and y == groups[-1][1] + 1:
                groups[-1][1] = y
            else:
                groups.append([y, y])
        last = a - 1
        for g0, g1 in groups:
            lo2, hi2 = max(g0 - 1, last + 1, a), min(g1 + 1, b)
            if 2 <= hi2 - lo2 + 1 <= 6:
                out.append((lo2, hi2))
                last = hi2
    return out


def roofy(build, air, d, t0, comp):
    """Whether a stretch is a roof's slope seen from the side (most of its blocks open to the sky)."""
    n = 0
    for c in comp:
        x, y, z = pos_of(d, t0, c)
        if (x, y + 1, z) in air:
            n += 1
    return n > 0.3 * len(comp)


def cut(build, air, d, ray, t0, a, b, ya, yb):
    """The bay's blocks (what stands in front of the face, the face, and what is set back in it but open to the outside),
    turned to look out south: x left to right seen from outside, the front at z=3, the face at z=2, set back at z=1, 0."""
    inward, along = frame(d)
    k = (DIRS.index("south") - DIRS.index(d)) % 4
    got = {}
    for u in range(a, b + 1):
        for y in range(ya, yb + 1):
            r = ray.get((u, y), {})
            open_front = True
            for i, t in enumerate((t0 - 1, t0, t0 + 1, t0 + 2)):
                s = r.get(t)
                p = pos_of(d, t, (u, y))
                if s is None:
                    open_front = p in air or open_front and i == 0
                    if not (p in air):
                        open_front = False
                    continue
                if i >= 2 and not open_front:
                    break
                got[(u - a, y - ya, 3 - i)] = B.turn(s[0], s[1], k)
                # deeper blocks are taken only while the outside reaches them
                open_front = not wall_like(s) or B.is_glass(s[0])
                if wall_like(s) and not B.is_glass(s[0]) and i >= 1:
                    break
    return got or None


def features(bay):
    names = [s[0] for s in bay.values()]
    wall = {p: s for p, s in bay.items() if p[2] <= 2}
    glass = sum(1 for s in wall.values() if B.is_glass(s[0]))
    door = any(B.is_door(s) for s in wall.values())
    front = sum(1 for p in bay if p[2] == 3)
    logs = sum(1 for s in wall.values() if B.is_log(s[0]))
    kinds = len({B.material_of(n) for n in names})
    return {"glass": glass, "door": door, "front": front, "logs": logs, "kinds": kinds}


def palette(build, air):
    """The materials of a building by the part each plays."""
    lo = [min(p[i] for p in build) for i in range(3)]
    walls = collections.Counter()
    frames = collections.Counter()
    base = collections.Counter()
    roof_st = collections.Counter()
    roof_sl = collections.Counter()
    roof_full = collections.Counter()
    trims = collections.Counter()
    glass = collections.Counter()
    for p, s in build.items():
        n = s[0]
        x, y, z = p
        up = (x, y + 1, z) in air
        side = any((x + dx, y, z + dz) in air for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        sn = B.short(n)
        if up and (sn.endswith("_stairs") or sn.endswith("_slab")):
            (roof_st if sn.endswith("_stairs") else roof_sl)[B.material_of(n)] += 1
        elif up and B.is_full(n) and y > lo[1] + 4 and not B.is_log(n):
            roof_full[n] += 1
        if side and not up:
            if B.is_glass(n):
                glass[n] += 1
            elif B.is_log(n):
                frames[n] += 1
            elif B.is_full(n):
                (base if y <= lo[1] + 1 else walls)[n] += 1
            elif sn.endswith("_trapdoor") or sn.endswith("_fence"):
                trims[n] += 1
    top = lambda c: c.most_common(1)[0][0] if c else None  # noqa: E731
    stairs = sum(roof_st.values())
    slabs = sum(roof_sl.values())
    return {"fill": top(walls), "fills": [n for n, _ in walls.most_common(4)], "frame": top(frames), "base": top(base) or top(walls),
            "roof_stairs": top(roof_st), "roof_slab": top(roof_sl), "roof_full": top(roof_full), "trim": top(trims), "glass": top(glass),
            "pitch": "steep" if stairs >= slabs else "low", "flare": roof_sl and roof_st and slabs > 0.5 * stairs}


def family_of(build):
    """For a mixed pack: which family a building's own materials say it belongs to."""
    c = collections.Counter()
    for s in build.values():
        sn = B.short(s[0])
        if "sandstone" in sn or sn in ("terracotta", "orange_terracotta", "yellow_terracotta", "smooth_sandstone") or sn.startswith("acacia"):
            c["dust"] += 1
        elif "snow" in sn or "ice" in sn or sn in ("calcite", "diorite", "polished_diorite", "white_concrete"):
            c["rime"] += 1
        elif "mud" in sn or "mangrove" in sn or "moss" in sn or sn.startswith("jungle") or "azalea" in sn:
            c["moss"] += 1
        elif ("deepslate" in sn and ("slab" in sn or "stairs" in sn)) or sn.startswith("cherry") or "bamboo" in sn:
            c["lantern"] += 1
        elif sn.startswith("oak") or sn.startswith("spruce") or "cobblestone" in sn or "stone_brick" in sn or sn.startswith("dark_oak"):
            c["hearth"] += 1
    return c.most_common(1)[0][0] if c else "hearth"


def building(build):
    """Bays and the palette of one building."""
    lo = [min(p[i] for p in build) for i in range(3)]
    hi = [max(p[i] for p in build) for i in range(3)]
    air = outside_air(build, lo, hi)
    bays = []
    for d, t0, cells, ray in faces(build, air, lo, hi):
        for u0, u1, y0, y1, comp in rects(cells):
            if roofy(build, air, d, t0, comp):
                continue
            for ya, yb in floors(ray, t0, u0, u1, y0, y1):
                spans, posts = bay_spans(ray, t0, u0, u1, ya, yb)
                for a, b in spans:
                    bay = cut(build, air, d, ray, t0, a, b, ya, yb)
                    if bay:
                        f = features(bay)
                        f["posts"] = len(posts) >= 2
                        bays.append((bay, f))
    return bays, palette(build, air)


def signature(bay):
    """The bay's shape and pattern, its materials put by role (so the same window in another wood is the same)."""
    roles = {}
    out = []
    for p in sorted(bay):
        n, pr = bay[p]
        key = (B.wood_of(n) or B.material_of(n))
        if key not in roles:
            roles[key] = len(roles)
        shape = B.short(n).replace(key, "") if key else B.short(n)
        out.append((p, roles[key], shape, pr))
    return hash(tuple(out))
