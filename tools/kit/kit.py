#!/usr/bin/env python3
"""Wild Minds' building kit: the uploaded builds (sources/builds/) broken down into parts, and new buildings of the mod's
own styles composed from them.

  python3 tools/kit/kit.py parts        every source broken down (bays, palettes, props, trees) into tools/kit/parts/
  python3 tools/kit/kit.py build        the styles' buildings composed from the parts, into the mod's library
  python3 tools/kit/kit.py preview DIR  pictures of the parts and the buildings

The parts step needs the sources unpacked (it does so into build/kit-sources/; a .rar needs unrar).
"""
import collections
import os
import sys
import time

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, ".."))

import blocks as B  # noqa: E402
import breakdown  # noqa: E402
import parts as P  # noqa: E402
import sources  # noqa: E402
import specimens  # noqa: E402

MAX_BAYS = 600


def make_parts(only=None):
    sources.unpack()
    fams = {f: {"bays": collections.OrderedDict(), "palettes": [], "credits": set()} for f in sources.FAMILIES}
    props = []
    seen_props = set()
    for entry in sources.CATALOGUE:
        f, inner, family, credit = entry
        if only and not any(o in f for o in only):
            continue
        t = time.time()
        for label, build in sources.load(entry):
            got = specimens.part(build)
            nb = 0
            for kind, blocks in got:
                if kind == "building" and family != "props":
                    fam = breakdown.family_of(blocks) if family == "auto" else family
                    bays, pal = breakdown.building(blocks)
                    pal["source"] = label
                    fams[fam]["palettes"].append(pal)
                    fams[fam]["credits"].add(credit or label)
                    for bay, feat in bays:
                        if not P.good_bay(bay):
                            continue
                        sig = breakdown.signature(bay)
                        have = fams[fam]["bays"].get(sig)
                        if have:
                            have["seen"] += 1
                            continue
                        part = P.encode(bay)
                        part.update({"src": label, "credit": credit, "f": feat, "seen": 1})
                        fams[fam]["bays"][sig] = part
                        nb += 1
                elif kind in ("prop", "tree"):
                    sx, sy, sz = specimens.size(blocks)
                    if max(sx, sz) > 24 or sy > 24:
                        continue
                    sig = hash(tuple(sorted((p, s) for p, s in blocks.items())))
                    if sig in seen_props:
                        continue
                    seen_props.add(sig)
                    part = P.encode(blocks)
                    part.update({"src": label, "credit": credit, "family": family, "tags": P.prop_tags(blocks)})
                    props.append(part)
            print(f"  {label[:44]:44s} {len(got):4d} specimens, {nb:4d} new bays  ({time.time() - t:.0f}s)", flush=True)
    for fam, d in fams.items():
        bays = sorted(d["bays"].values(), key=lambda b: -b["seen"])[:MAX_BAYS]
        P.save(fam, {"bays": bays, "palettes": d["palettes"], "credits": sorted(c for c in d["credits"] if c)})
        print(f"{fam}: {len(bays)} bays from {len(d['palettes'])} buildings")
    P.save("props", {"props": props})
    print(f"props: {len(props)} ({collections.Counter(t for p in props for t in p['tags'])})")


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        return
    cmd = sys.argv[1]
    if cmd == "parts":
        make_parts(sys.argv[2:])
    elif cmd == "build":
        import compose
        compose.main(sys.argv[2:])
    elif cmd == "preview":
        import compose
        compose.preview(sys.argv[2], sys.argv[3:])
    else:
        print(__doc__)


if __name__ == "__main__":
    main()
