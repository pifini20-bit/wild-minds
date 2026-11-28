"""The uploaded builds the kit is made from (sources/builds/), what style family each feeds, and who made it."""
import os
import subprocess
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
SOURCES = os.path.join(ROOT, "sources", "builds")
UNPACKED = os.path.join(ROOT, "build", "kit-sources")
sys.path.insert(0, os.path.join(HERE, ".."))
sys.path.insert(0, HERE)

import anvil  # noqa: E402
import legacy  # noqa: E402
import library  # noqa: E402

# the families of style the kit's parts go to (the mod's looks are made from them)
FAMILIES = ["hearth", "moss", "rime", "dust", "lantern"]

# (file in sources/builds, the build inside an archive (or "world:" a saved world's folder), family, credit)
# family "auto": each specimen's own materials decide; "props": only its props and trees are taken, for every family
CATALOGUE = [
    ("5-story japanese pagoda.schem", None, "lantern", None),
    ("JapaneseTree-converted.schem", None, "lantern", None),
    ("japanese estate (without wall).schem", None, "lantern", None),
    ("japanese farm house.schem", None, "lantern", None),
    ("japanese-castle.schem", None, "lantern", None),
    ("large japanese house.schem", None, "lantern", None),
    ("medium sized japanese house.schem", None, "lantern", None),
    ("small japanese #3.schem", None, "lantern", None),
    ("small japanese #4.schem", None, "lantern", None),
    ("small japanese home-dojo.schem", None, "lantern", None),
    ("small japanese house.schem", None, "lantern", None),
    ("small japanese.schem", None, "lantern", None),
    ("HouseBundleV1.schematic", None, "lantern", None),
    ("LargeStand-converted.schem", None, "props", None),
    ("SmallStand-converted.schem", None, "props", None),
    ("big farm plot.schem", None, "props", None),
    ("Saloon.schem", None, "dust", None),
    ("wereHouses-converted.schem", None, "dust", None),
    ("Western Saloon @orchibuilds.zip", "westernsaloon_@orchibuilds.schem", "dust", "orchibuilds"),
    ("big_house.schem", None, "hearth", None),
    ("medievalcity.schem", None, "hearth", None),
    ("Medieval House.zip", "large_house.schem", "hearth", None),
    ("Medieval_House_pack.zip", "Medieval_House_pack/house_pack.schem", "hearth", None),
    ("Porthouse.zip", "porthouse.schem", "hearth", None),
    ("Windmill House.zip", "widndspiremill.schem", "hearth", None),
    ("Small House Pack.zip", "world:Small House Pack", "hearth", None),
    ("Small House Pack 2_0.zip", "world:Small House Pack 2_0", "rime", None),
    ("survival lighthouse.schem", None, "rime", None),
    ("windmill.schem", None, "rime", None),
    ("Fantasy House.zip", "moss_cottage.schem", "moss", None),
    ("FantasyHouse2.zip", "fantasyhouse2.schem", "moss", None),
    ("House2.zip", "house2.schem", "moss", None),
    ("Witch Hut Halloween.zip", "Witch Hut Halloween/WitchHutSwamp.litematic", "moss", None),
    ("tree house.schem", None, "moss", None),
    ("4 Biome Assets [FREE].zip", "4 Biome Assets [FREE]/Schematic/4_biome_assets_free_by_durtaf.schem", "auto", "Durtaf"),
    ("MAPA HOUSE PACK.rar", "MAPA HOUSE PACK/1,16-1,21/HousePackassets.schem", "auto", "MAPA"),
    ("Asset pack - Stalls.zip", "Assets - stalls/1.21.8/valturystallfreepack.schem", "props", "ValturyCreations"),
    ("interior assets pack.zip", "*.schem", "props", None),
]
# not taken: blossom_isle.schem (an island scene: terrain and one tree), the medieval lobby world (a lobby island: terrain)
SKIPPED = ["blossom_isle.schem", "medieval lobby 1.17 + byskilled.zip"]


def unpack():
    """Each archive opened into build/kit-sources/ (once)."""
    os.makedirs(UNPACKED, exist_ok=True)
    for f in sorted(os.listdir(SOURCES)):
        src = os.path.join(SOURCES, f)
        out = os.path.join(UNPACKED, os.path.splitext(f)[0])
        if os.path.isdir(out) or f in SKIPPED:
            continue
        if f.endswith(".zip"):
            with zipfile.ZipFile(src) as z:
                for n in z.namelist():
                    # nothing written outside its folder
                    if n.startswith("/") or ".." in n.split("/"):
                        continue
                    z.extract(n, out)
        elif f.endswith(".rar"):
            os.makedirs(out, exist_ok=True)
            subprocess.run(["unrar", "x", "-o+", "-inul", src, out + "/"], check=True)


def load(entry):
    """[(label, {pos: state})] for one catalogue entry."""
    f, inner, family, credit = entry
    base = os.path.splitext(f)[0]
    if inner is None:
        path = os.path.join(SOURCES, f)
        if f.endswith(".schematic"):
            b, _ = legacy.read(path)
        else:
            b = library.read(path)
        return [(base, b.blocks)]
    root = os.path.join(UNPACKED, base)
    if inner.startswith("world:"):
        region = os.path.join(root, inner[6:], "region")
        return [(base, anvil.blocks(region))]
    if inner == "*.schem":
        out = []
        for dp, _, fs in os.walk(root):
            for n in sorted(fs):
                if n.endswith(".schem") and not n.startswith("all"):
                    out.append((os.path.splitext(n)[0], library.read(os.path.join(dp, n)).blocks))
        return out
    return [(os.path.splitext(os.path.basename(inner))[0], library.read(os.path.join(root, inner)).blocks)]
