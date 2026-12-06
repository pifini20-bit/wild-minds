#!/usr/bin/env python3
"""Draws the Wild Folk's skins: 64x64 player skins, all original pixel art made here, in the game's own palettes.

Each trade has its own outfit (the game's villager trades, Wild Minds' own five, the champion, and the jobless and the
nitwit), and each outfit is worn by four different people: their skin, hair, eyes and build of face differ, drawn from a
seed so the same file comes out every time. The client picks one by the person's trade and id (client/folk/Skins).

Layout: the game's own player skin (head, body, arms and legs, each with its outer layer), wide arms.

Run from the wildminds folder: python3 tools/skins.py
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures",
                   "entity", "wild_folk")
VARIANTS = 4


def rgb(h, a=255):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def shade(c, f):
    """A colour lighter (f > 1) or darker (f < 1)."""
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


# ---- people: skin tones (light to deep), hair colours, eye colours
SKINS = [rgb("#f3d2b3"), rgb("#e8b98f"), rgb("#d49a6a"), rgb("#b47a4e"), rgb("#8d5a37"), rgb("#5f3a22")]
HAIRS = [rgb("#2b1d14"), rgb("#4a2f1b"), rgb("#6b4223"), rgb("#9a6631"), rgb("#c8a25a"), rgb("#e3cf8a"), rgb("#8c3a1c"),
         rgb("#b5b5b5"), rgb("#1a1a1a")]
EYES = [rgb("#3b5f8a"), rgb("#4d7a3c"), rgb("#5a3a1e"), rgb("#2d2d2d"), rgb("#6b8e9e")]
STYLES = ["short", "long", "bun", "tied", "crop", "bald"]

# ---- the game's cloth and leather tones
WHITE = rgb("#e9e4d8")
LINEN = rgb("#cdbf9f")
BROWN = rgb("#7a5230")
LEATHER = rgb("#8b5a2b")
DARK_LEATHER = rgb("#4e3218")
BOOT = rgb("#3d2a1a")
IRON = rgb("#b8b8b8")
DARK_IRON = rgb("#5a5a5a")
GOLD = rgb("#e8c547")

# trade: shirt, trousers, boots, and what is worn over them (an apron, a hat, a belt...)
OUTFITS = {
    "none": dict(shirt=rgb("#8a7a5e"), trousers=rgb("#5b4a35"), boots=BOOT, extras=[]),
    "nitwit": dict(shirt=rgb("#3f7a3a"), trousers=rgb("#6d5a3a"), boots=BOOT, extras=["patch_shirt"]),
    "armorer": dict(shirt=rgb("#4d4d4d"), trousers=rgb("#3b3b3b"), boots=DARK_LEATHER, extras=["apron:#2e2e2e", "mask"]),
    "butcher": dict(shirt=WHITE, trousers=rgb("#4a3b2c"), boots=BOOT, extras=["apron:#d8d2c4", "stains", "cap:#b13a2e"]),
    "cartographer": dict(shirt=rgb("#d9c79a"), trousers=rgb("#55402a"), boots=BOOT, extras=["vest:#3a5a8a", "glasses", "satchel"]),
    "cleric": dict(shirt=rgb("#6a2b6e"), trousers=rgb("#4b1f4f"), boots=DARK_LEATHER, extras=["robe:#7d3482", "hood:#5a2260", "trim:#e8c547"]),
    "farmer": dict(shirt=rgb("#b89b5e"), trousers=rgb("#3c5a8a"), boots=BOOT, extras=["overalls:#3c5a8a", "strawhat"]),
    "fisherman": dict(shirt=rgb("#2f6e7a"), trousers=rgb("#5a5040"), boots=rgb("#2a3a2a"), extras=["vest:#c9b26a", "beanie:#c2492e"]),
    "fletcher": dict(shirt=rgb("#5d7a3a"), trousers=rgb("#6b5233"), boots=BOOT, extras=["quiver", "feather_cap:#4b6b2c"]),
    "leatherworker": dict(shirt=rgb("#9a6b3e"), trousers=rgb("#5a3e22"), boots=DARK_LEATHER, extras=["apron:#6b4423", "belt"]),
    "librarian": dict(shirt=rgb("#e2dccb"), trousers=rgb("#3a3a4a"), boots=BOOT, extras=["vest:#8a2a2a", "glasses"]),
    "mason": dict(shirt=rgb("#9a9a9a"), trousers=rgb("#5a4a3a"), boots=BOOT, extras=["apron:#c7c0ad", "dust"]),
    "shepherd": dict(shirt=rgb("#e0dccf"), trousers=rgb("#7a6a4a"), boots=BOOT, extras=["wool_vest:#f2efe6", "cap:#8a6a3a"]),
    "toolsmith": dict(shirt=rgb("#6a6a6a"), trousers=rgb("#3e3a33"), boots=DARK_LEATHER, extras=["apron:#3a2a1c", "belt"]),
    "weaponsmith": dict(shirt=rgb("#2e2e2e"), trousers=rgb("#2a2622"), boots=DARK_LEATHER, extras=["apron:#1c1c1c", "eyepatch"]),
    "baker": dict(shirt=WHITE, trousers=rgb("#a48a62"), boots=BOOT, extras=["apron:#f4efe2", "flour", "baker_hat"]),
    "carpenter": dict(shirt=rgb("#a0522d"), trousers=rgb("#4a3a2a"), boots=BOOT, extras=["apron:#8b6a3e", "belt", "pencil"]),
    "beekeeper": dict(shirt=rgb("#efe6c8"), trousers=rgb("#efe6c8"), boots=rgb("#d9c27a"), extras=["veil_hat:#e8d27a", "stripes"]),
    "miner": dict(shirt=rgb("#5a4a3a"), trousers=rgb("#3a3a3a"), boots=DARK_LEATHER, extras=["helmet:#d8b23a", "grime", "belt"]),
    "lumberjack": dict(shirt=rgb("#b22b2b"), trousers=rgb("#3a4a6a"), boots=BOOT, extras=["plaid", "beanie:#2f4a2f", "belt"]),
    "champion": dict(shirt=rgb("#2f3f6a"), trousers=rgb("#2a2a33"), boots=DARK_LEATHER, extras=["mail", "tabard:#c9a13a", "cape_collar:#8a1e1e"]),
}

# ---- the parts of a player skin: (u, v, width, height, depth) of each box, and of its outer layer
PARTS = {
    "head": ((0, 0, 8, 8, 8), (32, 0)),
    "body": ((16, 16, 8, 12, 4), (16, 32)),
    "rarm": ((40, 16, 4, 12, 4), (40, 32)),
    "larm": ((32, 48, 4, 12, 4), (48, 48)),
    "rleg": ((0, 16, 4, 12, 4), (0, 32)),
    "lleg": ((16, 48, 4, 12, 4), (0, 48)),
}


def faces(u, v, w, h, d):
    """Each face of a box: name -> (x, y, width, height) on the texture."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


class Skin:
    def __init__(self):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def paint(self, part, fn, outer=False):
        """fn(face, x, y, w, h) -> colour or None, for each pixel of each face of {part} (or its outer layer)."""
        (u, v, w, h, d), (ou, ov) = PARTS[part]
        if outer:
            u, v = ou, ov
        for face, (fx, fy, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(face, x, y, fw, fh)
                    if c is not None:
                        self.img.putpixel((fx + x, fy + y), c)


def grain(rnd, c, amount=0.06):
    """Cloth's weave: each pixel a touch lighter or darker."""
    return shade(c, 1.0 + rnd.uniform(-amount, amount))


def side_shade(face, c):
    """The game's own lighting, drawn into the skin a little: sides and back a shade darker than the front."""
    return shade(c, {"front": 1.0, "top": 1.06, "bottom": 0.8, "right": 0.92, "left": 0.92, "back": 0.88}[face])


def draw(trade, n):
    rnd = random.Random(f"{trade}:{n}")
    o = OUTFITS[trade]
    # the person: their skin (one of six tones), hair, eyes, and how they wear their hair
    skin = SKINS[(n * 2 + rnd.randrange(3)) % len(SKINS)]
    hair = rnd.choice(HAIRS)
    eye = rnd.choice(EYES)
    style = STYLES[(n + rnd.randrange(len(STYLES))) % len(STYLES)]
    if style == "bald" and trade in ("beekeeper", "cleric"):
        style = "short"
    beard = rnd.random() < 0.3
    extras = o["extras"]
    names = [e.split(":")[0] for e in extras]
    colour = {e.split(":")[0]: rgb(e.split(":")[1]) for e in extras if ":" in e}
    s = Skin()

    # ---- the head: skin, then the face, then the hair
    def head(face, x, y, w, h):
        c = skin
        if face == "front":
            if style != "bald" and y == 0:
                c = hair
            elif y == 1 and style in ("long", "short", "tied", "bun") and (x in (0, 7) or (style == "long" and x in (1, 6))):
                c = hair
            elif y == 3 and x in (1, 2, 5, 6):
                c = shade(hair, 0.8) if x in (1, 6) or rnd.random() < 0.0 else shade(hair, 0.9)  # brows
            elif y == 4 and x in (1, 6):
                c = WHITE
            elif y == 4 and x in (2, 5):
                c = eye
            elif y == 5 and x in (3, 4):
                c = shade(skin, 0.82)  # the nose's shadow
            elif y == 6 and x in (3, 4):
                c = shade(skin, 0.7) if not beard else shade(hair, 0.85)  # mouth
            elif beard and y >= 6 and 1 <= x <= 6:
                c = shade(hair, 0.95 if (x + y) % 2 else 0.85)
            elif y == 5 and x in (1, 6) and rnd.random() < 0.5:
                c = shade(skin, 0.95)  # cheeks
        elif face == "top":
            c = hair if style != "bald" else shade(skin, 1.03)
        elif face in ("left", "right", "back"):
            if style == "bald":
                c = skin
            else:
                low = {"short": 2, "crop": 1, "long": 8, "bun": 3, "tied": 3}[style]
                if face == "back":
                    low = {"short": 5, "crop": 3, "long": 8, "bun": 6, "tied": 8 if 3 <= x <= 4 else 5}[style]
                if face in ("left", "right") and style == "long":
                    low = 8
                if y < low:
                    c = hair
                elif face == "right" and y == 4 and x == 6:
                    c = shade(skin, 0.85)  # ear
                elif face == "left" and y == 4 and x == 1:
                    c = shade(skin, 0.85)
        if c is skin or c == skin:
            return side_shade(face, c)
        return side_shade(face, grain(rnd, c, 0.08) if c == hair else c)

    s.paint("head", head)

    # ---- the body and arms: the shirt; the legs: trousers and boots
    shirt, trousers, boots = o["shirt"], o["trousers"], o["boots"]
    sleeve_rows = 4 if trade in ("farmer", "baker", "butcher", "mason") else 12  # rolled up, or down to the wrist

    def body(face, x, y, w, h):
        c = shirt
        if face == "front" and y == 0 and 3 <= x <= 4:
            c = skin  # the open collar
        if y >= 10 and "belt" in names or (y == 10 and trade in ("champion", "fisherman")):
            c = LEATHER if y == 10 else c
            if face == "front" and y == 10 and 3 <= x <= 4:
                c = GOLD if trade == "champion" else IRON
        if "plaid" in names and face != "top":
            c = shade(shirt, 0.7) if (x % 4 == 0 or y % 4 == 0) else shirt
            if x % 4 == 0 and y % 4 == 0:
                c = shade(shirt, 0.5)
        if "stripes" in names and face != "top" and y % 3 == 0:
            c = rgb("#d9b43a")
        if "patch_shirt" in names and face == "front" and 4 <= x <= 6 and 5 <= y <= 7:
            c = rgb("#8a6a3a")
        return side_shade(face, grain(rnd, c))

    def arm(face, x, y, w, h):
        if face == "bottom":
            return side_shade(face, skin)
        c = shirt if y < sleeve_rows else skin
        if "plaid" in names and y < sleeve_rows:
            c = shade(shirt, 0.7) if (x % 4 == 0 or y % 4 == 0) else shirt
        if "stripes" in names and y < sleeve_rows and y % 3 == 0:
            c = rgb("#d9b43a")
        if face == "top":
            c = shirt
        if y >= 11 and face != "top":
            c = shade(skin, 0.95)  # the hand
        return side_shade(face, grain(rnd, c) if c == shirt else c)

    def leg(face, x, y, w, h):
        c = trousers
        if y >= 9 or face == "bottom":
            c = boots
            if y == 9 and face != "bottom":
                c = shade(boots, 1.25)  # the boot's top
        return side_shade(face, grain(rnd, c))

    s.paint("body", body)
    s.paint("rarm", arm)
    s.paint("larm", arm)
    s.paint("rleg", leg)
    s.paint("lleg", leg)

    # ---- what is worn over it all (the outer layer)
    def hat_layer(face, x, y, w, h):
        if "strawhat" in names:
            straw = rgb("#d9bf6a")
            if face == "top":
                return grain(rnd, straw, 0.1)
            if y <= 1:
                return side_shade(face, grain(rnd, straw if y == 0 else shade(straw, 0.85), 0.1))
            if y == 2 and face == "front":
                return rgb("#a8432a")  # its band
        if "baker_hat" in names:
            if face == "top" or y <= 2:
                return side_shade(face, WHITE if y != 2 else shade(WHITE, 0.9))
        if "cap" in names:
            if face == "top" or y <= 1:
                return side_shade(face, grain(rnd, colour["cap"]))
            if face == "front" and y == 2:
                return shade(colour["cap"], 0.7)  # the peak
        if "beanie" in names:
            if face == "top" or y <= 2:
                return side_shade(face, grain(rnd, colour["beanie"], 0.1))
            if y == 3 and face != "front":
                return side_shade(face, shade(colour["beanie"], 0.8))
        if "feather_cap" in names:
            if face == "top" or y <= 1:
                return side_shade(face, grain(rnd, colour["feather_cap"]))
            if face == "left" and y <= 4 and x == 4 - y:
                return rgb("#d84a2a")  # the feather
        if "hood" in names:
            if face == "front":
                if x in (0, 7) or y == 0:
                    return grain(rnd, colour["hood"])
                return None
            return side_shade(face, grain(rnd, colour["hood"]))
        if "helmet" in names:
            if face == "top" or y <= 2:
                return side_shade(face, colour["helmet"] if y != 2 else shade(colour["helmet"], 0.8))
            if face == "front" and y == 2 and 3 <= x <= 4:
                return rgb("#fff6c0")  # the lamp
        if "veil_hat" in names:
            if face == "top" or y <= 1:
                return side_shade(face, colour["veil_hat"])
            if y >= 2 and (x + y) % 2 == 0:
                return (40, 40, 40, 150)  # the veil, a fine net
        if "glasses" in names and face == "front" and y == 4 and x in (1, 2, 3, 4, 5, 6):
            return rgb("#2e2e2e") if x in (1, 3, 4, 6) else (200, 230, 255, 120)
        if "eyepatch" in names and face == "front" and (y == 4 and x in (5, 6) or y == 3 and x == 7 - 0):
            return rgb("#1a1a1a")
        if "eyepatch" in names and face in ("left", "back") and y == 3:
            return rgb("#1a1a1a")
        if "mask" in names and face == "front" and y == 4 and 1 <= x <= 6:
            return rgb("#2e2e2e") if x in (1, 3, 4, 6) else (120, 160, 120, 200)  # the smith's goggles
        if "pencil" in names and face == "right" and y == 3 and x in (5, 6, 7):
            return rgb("#e8c547") if x < 7 else rgb("#2e2e2e")
        return None

    s.paint("head", hat_layer, outer=True)

    def jacket(face, x, y, w, h):
        if "apron" in names:
            a = colour["apron"]
            if face == "front" and (y >= 2 or 2 <= x <= 5):
                c = grain(rnd, a)
                if "stains" in names and rnd.random() < 0.08 and y > 3:
                    c = rgb("#8a2a22")
                if "flour" in names and rnd.random() < 0.1:
                    c = WHITE
                if "dust" in names and rnd.random() < 0.12:
                    c = shade(a, 0.8)
                if y == 7 and 2 <= x <= 5:
                    c = shade(a, 0.75)  # its pocket
                return c
            if face in ("left", "right", "back") and y == 7:
                return side_shade(face, shade(a, 0.8))  # its ties
        if "overalls" in names:
            a = colour["overalls"]
            if face in ("front", "back") and (y >= 5 or x in (1, 6)):
                return side_shade(face, grain(rnd, a))
            if face == "front" and y == 5 and x in (1, 6):
                return GOLD
        if "vest" in names or "wool_vest" in names:
            a = colour.get("vest", colour.get("wool_vest"))
            fluffy = "wool_vest" in names
            if face == "front" and (x <= 2 or x >= 5) and y < 10:
                return grain(rnd, a, 0.12 if fluffy else 0.05)
            if face in ("left", "right", "back") and y < 10:
                return side_shade(face, grain(rnd, a, 0.12 if fluffy else 0.05))
        if "robe" in names:
            a = colour["robe"]
            if face != "top" and face != "bottom":
                c = grain(rnd, a)
                if face == "front" and x in (3, 4):
                    c = colour.get("trim", GOLD)
                return side_shade(face, c)
        if "tabard" in names:
            a = colour["tabard"]
            if face in ("front", "back") and 1 <= x <= 6:
                c = grain(rnd, a)
                if face == "front" and 3 <= x <= 4 and 3 <= y <= 6:
                    c = rgb("#2f3f6a") if (x + y) % 2 else WHITE  # its device
                return side_shade(face, c)
            if "cape_collar" in names and y <= 1:
                return side_shade(face, colour["cape_collar"])
        if "mail" in names and face != "top" and y < 10:
            return side_shade(face, IRON if (x + y) % 2 else DARK_IRON)
        if "quiver" in names:
            if face == "back" and x - y // 2 in (2, 3) and y < 11:
                return LEATHER if y > 1 else rgb("#e8e8e8")  # the quiver, its fletchings over the shoulder
            if face == "front" and x == y // 2 + 1 and y < 11:
                return DARK_LEATHER  # its strap
        if "satchel" in names:
            if face == "front" and x == 7 - y // 2 and y < 9:
                return DARK_LEATHER
            if face == "left" and 6 <= y <= 9:
                return LEATHER
        if "grime" in names and face == "front" and rnd.random() < 0.08:
            return (30, 30, 30, 140)
        return None

    s.paint("body", jacket, outer=True)

    def sleeves(face, x, y, w, h):
        if "mail" in names and y < 5 and face != "bottom":
            return side_shade(face, IRON if (x + y) % 2 else DARK_IRON)
        if "robe" in names and face != "top" and face != "bottom" and y < 11:
            return side_shade(face, grain(rnd, colour["robe"]))
        if "veil_hat" in names and y >= 10 and face != "bottom":
            return side_shade(face, rgb("#e8d27a"))  # gloves
        if trade in ("armorer", "weaponsmith", "toolsmith") and y >= 9 and face != "bottom":
            return side_shade(face, DARK_LEATHER)  # the smith's gloves
        return None

    s.paint("rarm", sleeves, outer=True)
    s.paint("larm", sleeves, outer=True)

    def pants(face, x, y, w, h):
        if "apron" in names and face == "front" and y < 5:
            return grain(rnd, colour["apron"])
        if "overalls" in names and face != "bottom" and y < 9:
            return side_shade(face, grain(rnd, colour["overalls"]))
        if "robe" in names and face != "top" and face != "bottom" and y < 8:
            return side_shade(face, grain(rnd, colour["robe"]))
        if "tabard" in names and face == "front" and y < 4:
            return grain(rnd, colour["tabard"])
        return None

    s.paint("rleg", pants, outer=True)
    s.paint("lleg", pants, outer=True)
    return s.img


def main():
    os.makedirs(OUT, exist_ok=True)
    for trade in OUTFITS:
        for n in range(VARIANTS):
            draw(trade, n).save(os.path.join(OUT, f"{trade}_{n}.png"))
    print(f"{len(OUTFITS) * VARIANTS} skins in {os.path.normpath(OUT)}")


if __name__ == "__main__":
    main()


def egg():
    """The Wild Folk's spawn egg: the ruin guardian's egg's shape, in a traveller's colours (a cloak's brown, and green)."""
    src = Image.open(os.path.join(OUT, "..", "..", "item", "ruin_guardian_spawn_egg.png")).convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    rnd = random.Random("egg")
    base, spot = rgb("#b98b55"), rgb("#3f7a3a")
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = src.getpixel((x, y))
            if a == 0:
                continue
            lum = (r + g + b) / 3 / 160
            c = spot if rnd.random() < 0.22 and 2 < y < src.height - 3 else base
            out.putpixel((x, y), shade(c, max(0.45, min(1.3, lum))))
    out.save(os.path.join(OUT, "..", "..", "item", "wild_folk_spawn_egg.png"))


if __name__ == "__main__":
    egg()
