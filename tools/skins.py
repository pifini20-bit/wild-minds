#!/usr/bin/env python3
"""Draws the Wild Folk's skins: 64x64 player skins (slim, three-pixel arms), all original pixel art made here.

The look is a cosy, storybook one: soft faces with big two-tone eyes and a white catchlight, a touch of blush and no
nose or mouth; hair in four flat tones, with chunky fringes and locks built out on the outer layer for depth (bobs,
side parts, twin buns, twin tails, long hair, messy crops); clothes in warm, muted pastels and earth tones, shaded in two
or three flat steps (no outlines, no noise), with something to mark each trade (an apron, goggles on the forehead, a
scarf, a hood, a tool belt) and little touches of their own (stockings, a bow, a flower, animal-ear headbands).

Each trade has its own outfit, worn by six different people: their skin, hair, eyes and style differ, drawn from a seed
so the same file comes out every time. The client picks one by the person's trade and id (client/folk/Skins).

Run from the wildminds folder: python3 tools/skins.py
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "wildminds", "textures",
                   "entity", "wild_folk")
VARIANTS = 6


def rgb(h, a=255):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def ramp(base):
    """Four flat tones of a colour: highlight, base, shadow, deep."""
    return [mix(base, rgb("#fff4e0"), 0.28), base, shade(base, 0.78), shade(base, 0.6)]


# ---- people
SKIN = [rgb("#fbe3d1"), rgb("#f3d0b6"), rgb("#e6b593"), rgb("#c98f68"), rgb("#9c6644"), rgb("#6e4530")]
HAIR = [rgb("#f0dca8"), rgb("#c99a63"), rgb("#8a5a3a"), rgb("#4b3226"), rgb("#2a2a3a"), rgb("#2f3e66"), rgb("#efeef0"),
        rgb("#e3a7bf"), rgb("#b9a3d8"), rgb("#c8653c"), rgb("#9fb894"), rgb("#7a4a5e")]
IRIS = [rgb("#4d7fc4"), rgb("#4f9a6a"), rgb("#8a5530"), rgb("#7b5bc2"), rgb("#c0587a"), rgb("#3c3c4c"), rgb("#2f8f8f")]
BLUSH = rgb("#e89a88")
WHITE = rgb("#ffffff")
STYLES = ["bob", "side", "buns", "tails", "long", "messy", "short", "pony"]

# ---- the cloth: warm, muted pastels and earth tones
CREAM = rgb("#efe8d8")
LINEN = rgb("#d9ccb0")
LEATHER = rgb("#8c593e")
DARK_LEATHER = rgb("#5a3825")
CHARCOAL = rgb("#2b3342")
INK = rgb("#1e1f24")
BRASS = rgb("#d6a64a")
STEEL = rgb("#a9b0bb")

# trade: top (shirt or dress), its sleeves, bottoms, shoes; and what is worn over them
OUTFITS = {
    "none": dict(top="#8fa3b8", bottom="#4a5264", shoes="#5a3825", wear=["hood:#7a8fa6", "satchel"]),
    "nitwit": dict(top="#9fc48a", bottom="#7a6a52", shoes="#5a3825", wear=["patch", "stripes:#e8d8a0", "flower"]),
    "armorer": dict(top="#5c6270", bottom="#3a3f4b", shoes="#2e2a28", wear=["apron:#6b4a33", "goggles", "gloves:#3a2d24"]),
    "butcher": dict(top=CREAM, bottom="#5a4a42", shoes="#3d2f28", wear=["apron:#c96a6a", "cap:#b84d4d", "rolled"]),
    "cartographer": dict(top="#e8dcc0", bottom="#5f6b4a", shoes="#5a3825", wear=["vest:#4f6f8f", "scarf:#c9a86a", "satchel"]),
    "cleric": dict(top="#8f6fae", bottom="#6a4f86", shoes="#4a3a5a", wear=["robe:#a283c2", "hood:#7b5c99", "sash:#e8c86a"]),
    "farmer": dict(top="#e8c9a0", bottom="#5b7fa8", shoes="#6b4a33", wear=["overalls:#6b8fb8", "strawhat", "rolled"]),
    "fisherman": dict(top="#5e9aa6", bottom="#6b6450", shoes="#3e4a3e", wear=["vest:#e0b84a", "beanie:#d46a4f"]),
    "fletcher": dict(top="#86a86a", bottom="#7a5f42", shoes="#5a3825", wear=["quiver", "cap:#5f7f4a", "feather"]),
    "leatherworker": dict(top="#c9a27a", bottom="#6b4a33", shoes="#4a3424", wear=["apron:#8c593e", "belt"]),
    "librarian": dict(top=CREAM, bottom="#3f4660", shoes="#3d2f28", wear=["vest:#a0525a", "glasses", "scarf:#e8c9a0"]),
    "mason": dict(top="#b5b0a8", bottom="#6b5e52", shoes="#4a3a2e", wear=["apron:#d9ccb0", "bandana:#c9785a", "rolled"]),
    "shepherd": dict(top="#f3eee2", bottom="#8a7656", shoes="#6b4a33", wear=["woolvest:#fbf7ee", "cap:#a6845a"]),
    "toolsmith": dict(top="#7a8290", bottom="#45403a", shoes="#3a2d24", wear=["apron:#5a3825", "goggles", "belt"]),
    "weaponsmith": dict(top="#3c3f4a", bottom="#2e2c30", shoes="#2a2422", wear=["apron:#2a2626", "goggles", "gloves:#2a2422"]),
    "baker": dict(top=CREAM, bottom="#c2a27a", shoes="#6b4a33", wear=["apron:#f7d9d9", "bakerhat", "rolled", "flour"]),
    "carpenter": dict(top="#c9824f", bottom="#5a4a3a", shoes="#4a3424", wear=["apron:#a37a4f", "belt", "pencil"]),
    "beekeeper": dict(top="#f3e6b8", bottom="#f3e6b8", shoes="#d9b85a", wear=["veilhat:#f0d76a", "stripes:#e0b84a", "gloves:#f0d76a"]),
    "miner": dict(top="#7a6450", bottom="#454550", shoes="#3a2d24", wear=["helmet:#e0b84a", "belt", "soot"]),
    "lumberjack": dict(top="#b54a4a", bottom="#4a5f80", shoes="#5a3825", wear=["plaid", "beanie:#4f6f4a", "belt"]),
    "musician": dict(top="#4a3f6e", bottom="#2f2a40", shoes="#3a2d24", wear=["beanie:#7b5ca8", "scarf:#e8c9d8", "vest:#c9a0d8"]),
    "champion": dict(top="#3f5580", bottom="#2b3342", shoes="#3a2d24", wear=["mail", "tabard:#e0b84a", "cape:#a83a3a"]),
}

# the parts of a slim player skin: (u, v, width, height, depth) of each box, and where its outer layer is
PARTS = {
    "head": ((0, 0, 8, 8, 8), (32, 0)),
    "body": ((16, 16, 8, 12, 4), (16, 32)),
    "rarm": ((40, 16, 3, 12, 4), (40, 32)),
    "larm": ((32, 48, 3, 12, 4), (48, 48)),
    "rleg": ((0, 16, 4, 12, 4), (0, 32)),
    "lleg": ((16, 48, 4, 12, 4), (0, 48)),
}


def faces(u, v, w, h, d):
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
        (u, v, w, h, d), (ou, ov) = PARTS[part]
        if outer:
            u, v = ou, ov
        for face, (fx, fy, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(face, x, y, fw, fh)
                    if c is not None:
                        self.img.putpixel((fx + x, fy + y), c)


def side(face, c):
    """Flat steps of light: front, then the sides and the top a step down, the back and bottom two."""
    return {"front": c, "top": c, "right": shade(c, 0.9), "left": shade(c, 0.9), "back": shade(c, 0.84), "bottom": shade(c, 0.75)}[face]


def draw(trade, n, masked=False):
    rnd = random.Random(f"{trade}/{n}")
    o = OUTFITS[trade]
    wear = [w.split(":")[0] for w in o["wear"]]
    col = {w.split(":")[0]: rgb(w.split(":")[1]) for w in o["wear"] if ":" in w}
    skin = SKIN[(n + rnd.randrange(len(SKIN))) % len(SKIN)]
    sk = [mix(skin, WHITE, 0.15), skin, shade(skin, 0.88), shade(skin, 0.76)]
    hair = ramp(HAIR[rnd.randrange(len(HAIR))])
    iris = IRIS[rnd.randrange(len(IRIS))]
    eyes = [mix(iris, WHITE, 0.25), shade(iris, 0.65)]
    style = STYLES[(n * 3 + rnd.randrange(len(STYLES))) % len(STYLES)]
    small_eyes = rnd.random() < 0.25
    hatted = any(w in wear for w in ("hood", "strawhat", "cap", "beanie", "bakerhat", "helmet", "veilhat"))
    ears = not hatted and rnd.random() < 0.22
    bow = not hatted and not ears and style in ("tails", "pony", "long", "bob") and rnd.random() < 0.4
    skirt = trade not in ("champion", "miner", "armorer", "weaponsmith", "toolsmith", "lumberjack", "farmer") and rnd.random() < 0.4
    stockings = skirt and rnd.random() < 0.6
    sock = rgb(rnd.choice(["#f3eee2", "#2b2b33", "#e8c9d8", "#c9d8e8"]))
    s = Skin()

    # ---- the face: skin, big eyes with a catchlight, blush; brows only where the fringe leaves room
    fringe = {"bob": [8, 8, 7, 3], "side": [8, 8, 6, 2], "buns": [8, 8, 5, 2], "tails": [8, 8, 6, 3], "long": [8, 8, 6, 2],
              "messy": [8, 8, 7, 4], "short": [8, 8, 4, 1], "pony": [8, 8, 5, 2]}[style]

    def bangs(x, y):
        """Whether the fringe covers (x, y) of the face: chunky locks cut in a V, or swept to one side."""
        if y >= 4:
            return False
        if y < 2:
            return True
        if style == "side":
            return x <= {2: 5, 3: 2}[y]
        cover = fringe[y]
        if cover >= 8:
            return True
        mid = abs(x * 2 - 7)  # 7 at the edges, 1 at the middle
        if y == 2:
            return mid >= 7 - cover * 0.9 or (x + n) % 3 != 0
        return mid >= 5 or (style == "messy" and x % 3 == 1)

    def head(face, x, y, w, h):
        if face == "front":
            if bangs(x, y):
                return hair[1] if y < 2 else hair[2] if y == 3 else hair[1]
            c = sk[1] if y < 6 else sk[2] if y == 7 else sk[1]
            if not small_eyes:
                if y == 4 and x in (1, 6):
                    return WHITE  # the catchlight, at the outer corner
                if y == 4 and x in (2, 5):
                    return eyes[0]
                if y == 5 and x in (1, 2, 5, 6):
                    return eyes[1]
            else:
                if y == 4 and x in (2, 5):
                    return eyes[0]
                if y == 5 and x in (2, 5):
                    return eyes[1]
            if y == 3 and x in (1, 2, 5, 6) and not bangs(x, 3):
                return hair[2]  # a light brow
            if y == 6 and x in (1, 6):
                return mix(c, BLUSH, 0.65)
            if y == 6 and x in (0, 7) and rnd.random() < 0.0:
                return mix(c, BLUSH, 0.4)
            return c
        if face == "top":
            return hair[0] if (x + y) % 5 == 0 else hair[1]
        if face == "bottom":
            return sk[2]
        # sides and back: hair down to its length; the ear in the side
        low = {"bob": 6, "side": 5, "buns": 5, "tails": 6, "long": 8, "messy": 5, "short": 3, "pony": 5}[style]
        if face == "back":
            low = 8 if style in ("long", "bob", "tails", "pony", "buns", "side") else 6
        if y < low:
            c = hair[1] if y < 3 else hair[2]
            if face != "back" and y == low - 1 and x % 2 == 0:
                c = hair[3]
            return side(face, c)
        if face in ("right", "left") and y in (4, 5) and x in (3, 4):
            return sk[2]
        return side(face, sk[1])

    s.paint("head", head)

    # ---- the outer layer of the head: hair built out (locks over the fringe, volume, buns, tails), then what is worn
    def hat(face, x, y, w, h):
        # what is worn first (over the hair)
        if "strawhat" in wear:
            straw = ramp(rgb("#e6c77a"))
            if face == "top":
                return straw[0] if (x + y) % 3 else straw[1]
            if y <= 1:
                return side(face, straw[1] if y == 0 else straw[2])
            if y == 2 and face == "front":
                return rgb("#c9785a")
        if "bakerhat" in wear and (face == "top" or y <= 2):
            return side(face, WHITE if y < 2 else shade(WHITE, 0.92))
        if "cap" in wear:
            c = ramp(col["cap"])
            if face == "top" or y <= 1:
                return side(face, c[1] if face != "top" else c[0])
            if face == "front" and y == 2:
                return c[2]
        if "beanie" in wear:
            c = ramp(col["beanie"])
            if face == "top" or y <= 2:
                return side(face, c[1] if (x + (y if face != "top" else 0)) % 2 else c[0])
            if y == 3 and face != "front":
                return side(face, c[2])
        if "helmet" in wear:
            c = ramp(col["helmet"])
            if face == "top" or y <= 2:
                if face == "front" and y == 1 and x in (3, 4):
                    return rgb("#fff2b0")  # its lamp
                return side(face, c[1] if y < 2 else c[2])
        if "veilhat" in wear:
            c = ramp(col["veilhat"])
            if face == "top" or y <= 1:
                return side(face, c[0] if face == "top" else c[1])
            if y >= 2 and face != "bottom" and (x + y) % 2 == 0:
                return (60, 56, 52, 120)
        if "hood" in wear:
            c = ramp(col["hood"])
            if face == "front":
                if y == 0 or x in (0, 7):
                    return c[1] if y == 0 else c[2]
                return None
            if face != "bottom":
                return side(face, c[1] if y < 4 else c[2])
        if "bandana" in wear and (face == "top" or y <= 1):
            c = ramp(col["bandana"])
            return side(face, c[1] if (x + y) % 3 else c[0])
        if "goggles" in wear and face in ("front", "left", "right", "back") and y == 2:
            if face == "front" and x in (1, 2, 5, 6):
                return rgb("#9fd3e6") if x in (2, 5) else BRASS  # lenses, pushed up on the forehead
            return DARK_LEATHER if face != "front" else BRASS
        if "glasses" in wear and face == "front" and y == 4 and not small_eyes:
            if x in (0, 3, 4, 7):
                return rgb("#5a3825")
            return None
        # then the hair's own volume
        if face == "top" and style in ("buns",) and (x in (0, 1, 6, 7) and y in (0, 1, 2)):
            return hair[0] if (x, y) in ((0, 0), (7, 0)) else hair[1]
        if face == "front":
            if y == 0:
                return hair[0] if x % 3 == 0 else hair[1]
            if y in (1, 2) and style in ("messy", "bob", "tails") and (x + y + n) % 3 == 0:
                return hair[1]  # stray locks over the fringe
            if style == "side" and y == 1 and x <= 4:
                return hair[0]
            if style in ("long", "tails", "bob") and x in (0, 7) and 2 <= y <= 6:
                return hair[2] if y > 3 else hair[1]  # locks framing the face
            if ears and y == 0 and x in (1, 2, 5, 6):
                return rgb("#3a3036") if x in (1, 6) else rgb("#f0c8d0")
            if bow and y == 1 and x in (6, 7):
                return rgb("#e8798f")
            return None
        if face == "top":
            if ears and x in (1, 2, 5, 6) and y in (2, 3):
                return rgb("#3a3036")
            return hair[0] if (x * 3 + y) % 7 == 0 else None
        if face in ("left", "right"):
            low = {"long": 8, "tails": 8, "bob": 6}.get(style, 3)
            if y < low:
                return side(face, hair[1] if y < 4 else hair[2])
            if style == "buns" and y < 3 and x in (5, 6, 7):
                return side(face, hair[0])
            return None
        if face == "back":
            if style == "pony" and 2 <= y and 3 <= x <= 4:
                return hair[2]
            if style in ("long", "bob", "tails"):
                return side(face, hair[2] if y > 3 else hair[1])
            if bow and y == 3 and 2 <= x <= 5:
                return rgb("#e8798f")
            return side(face, hair[1]) if y < 3 else None
        return None

    s.paint("head", hat, outer=True)

    # ---- the body: the top (a shirt, a sweater, a dress), its sleeves; legs and shoes
    top = ramp(rgb(o["top"]) if isinstance(o["top"], str) else o["top"])
    bottom = ramp(rgb(o["bottom"]) if isinstance(o["bottom"], str) else o["bottom"])
    shoes = ramp(rgb(o["shoes"]) if isinstance(o["shoes"], str) else o["shoes"])
    rolled = "rolled" in wear

    def pattern(face, x, y, c):
        if "stripes" in wear and y % 3 == 1:
            return ramp(col["stripes"])[1]
        if "plaid" in wear:
            if x % 4 == 1 and y % 4 == 1:
                return c[3]
            if x % 4 == 1 or y % 4 == 1:
                return c[2]
        return c[1] if y < 9 else c[2]

    def body(face, x, y, w, h):
        if face in ("top", "bottom"):
            return side(face, top[1])
        if face == "front" and y == 0 and 3 <= x <= 4:
            return sk[2]  # the neck
        if face == "front" and y in (0, 1) and x in (2, 5):
            return top[0]  # the collar
        if face == "front" and x in (3, 4) and y in (3, 6) and "apron" not in wear and "overalls" not in wear:
            return top[2] if x == 3 else pattern(face, x, y, top)  # buttons
        if "patch" in wear and face == "front" and 5 <= x <= 6 and 6 <= y <= 7:
            return rgb("#d6a64a")
        if skirt and y >= 10:
            return side(face, bottom[1])  # the skirt's waist
        if y == 10 and "belt" in wear:
            return BRASS if face == "front" and x in (3, 4) else side(face, DARK_LEATHER)
        return side(face, pattern(face, x, y, top))

    def arm(face, x, y, w, h):
        if face == "bottom":
            return side(face, sk[1])
        cut = 5 if rolled else 11
        if face == "top" or y < cut:
            c = pattern(face, x, y, top)
            if rolled and y == cut - 1:
                c = top[0]  # the rolled cuff
            return side(face, c)
        if y == 11 or face == "top":
            return side(face, sk[1])
        return side(face, sk[1])

    def leg(face, x, y, w, h):
        if face == "top":
            return side(face, bottom[1])
        if y >= 10 or face == "bottom":
            c = shoes[1] if y == 10 else shoes[2]
            if face == "front" and y == 11:
                c = shoes[3]  # the sole
            return side(face, c)
        if skirt:
            if y < 4:
                return side(face, bottom[1] if y < 3 else bottom[2])
            return side(face, sock if stockings else sk[1])
        return side(face, bottom[1] if y < 8 else bottom[2])

    s.paint("body", body)
    s.paint("rarm", arm)
    s.paint("larm", arm)
    s.paint("rleg", leg)
    s.paint("lleg", leg)

    # ---- the outer layer of the body: aprons, vests, robes, scarves, tabards, tails of hair down the back
    def jacket(face, x, y, w, h):
        if face in ("top", "bottom"):
            return None
        if style == "tails" and face in ("left", "right") and y < 6:
            return side(face, hair[2] if y > 2 else hair[1])  # the twin tails, down over the shoulders
        if style in ("long",) and face == "back" and y < 5:
            return side(face, hair[2])
        if "scarf" in wear and y <= 1:
            c = ramp(col["scarf"])
            return side(face, c[1] if (x + y) % 2 else c[0])
        if "scarf" in wear and face == "front" and x in (5, 6) and y <= 5:
            return ramp(col["scarf"])[2]  # its end, hanging
        if "cape" in wear and face == "back":
            c = ramp(col["cape"])
            return c[1] if y < 9 else c[2]
        if "cape" in wear and y == 0:
            return side(face, ramp(col["cape"])[1])
        if "apron" in wear:
            c = ramp(col["apron"])
            if face == "front" and (y >= 3 or 2 <= x <= 5):
                if "flour" in wear and (x * 7 + y * 3 + n) % 11 == 0:
                    return WHITE
                if y == 7 and 2 <= x <= 5:
                    return c[2]  # its pocket
                return c[1] if y < 10 else c[2]
            if face in ("left", "right", "back") and y == 6:
                return side(face, c[2])  # its strings
        if "overalls" in wear:
            c = ramp(col["overalls"])
            if face in ("front", "back") and (y >= 6 or x in (1, 6)):
                if face == "front" and y == 6 and x in (1, 6):
                    return BRASS
                return side(face, c[1] if y < 10 else c[2])
        if "vest" in wear or "woolvest" in wear:
            c = ramp(col.get("vest", col.get("woolvest")))
            if face == "front" and (x <= 2 or x >= 5) and y < 10:
                return c[1] if y < 8 else c[2]
            if face != "front" and y < 10:
                return side(face, c[1])
        if "robe" in wear:
            c = ramp(col["robe"])
            if face == "front" and x in (3, 4) and "sash" in wear:
                return col["sash"]
            return side(face, c[1] if y < 9 else c[2])
        if "tabard" in wear:
            c = ramp(col["tabard"])
            if face in ("front", "back") and 1 <= x <= 6:
                if face == "front" and 3 <= x <= 4 and 3 <= y <= 6:
                    return rgb("#3f5580")  # its device
                return c[1] if y < 9 else c[2]
        if "mail" in wear and y < 10:
            return side(face, STEEL if (x + y) % 2 else shade(STEEL, 0.8))
        if "hood" in wear and face == "back" and y < 3:
            return side(face, ramp(col["hood"])[2])  # the hood, down the back
        if "quiver" in wear:
            if face == "back" and x - y // 2 in (2, 3) and y < 11:
                return LEATHER if y > 1 else rgb("#f3eee2")
            if face == "front" and x == y // 2 + 1 and y < 11:
                return DARK_LEATHER
        if "satchel" in wear:
            if face == "front" and x == 7 - y // 2 and y < 9:
                return DARK_LEATHER
            if face == "left" and 6 <= y <= 9:
                return LEATHER
        if "soot" in wear and face == "front" and (x * 5 + y * 3 + n) % 9 == 0:
            return (40, 36, 34, 150)
        if "flower" in wear and face == "front" and y == 2 and x == 6:
            return rgb("#e8798f")
        return None

    s.paint("body", jacket, outer=True)

    def sleeves(face, x, y, w, h):
        if face == "bottom":
            return None
        if "mail" in wear and y < 5:
            return side(face, STEEL if (x + y) % 2 else shade(STEEL, 0.8))
        if "robe" in wear and y < 10:
            return side(face, ramp(col["robe"])[1 if y < 8 else 2])
        if "gloves" in wear and y >= 9 and face != "top":
            return side(face, col["gloves"])
        if "vest" in wear and y < 2 and face != "top":
            return None
        return None

    s.paint("rarm", sleeves, outer=True)
    s.paint("larm", sleeves, outer=True)

    def pants(face, x, y, w, h):
        if face in ("top", "bottom"):
            return None
        if skirt and y < 5:
            c = bottom
            return side(face, c[1] if y < 4 else c[2])  # the skirt, a little out from the legs
        if "apron" in wear and face == "front" and y < 6:
            return ramp(col["apron"])[1 if y < 4 else 2]
        if "overalls" in wear and y < 10:
            return side(face, ramp(col["overalls"])[1 if y < 8 else 2])
        if "robe" in wear and y < 8:
            return side(face, ramp(col["robe"])[2])
        if "tabard" in wear and face == "front" and y < 4:
            return ramp(col["tabard"])[2]
        return None

    s.paint("rleg", pants, outer=True)
    s.paint("lleg", pants, outer=True)
    if masked:
        mask(s.img, rgb("#23262f"))
    return s.img


def mask(img, cloth):
    """A cloth mask over the lower face, drawn on the head's outer layer: the champion's, worn to fight. Front rows 6-7,
    wrapped round the sides, with a knot at the back."""
    r = ramp(cloth)
    faces_ = {"right": 32, "front": 40, "left": 48, "back": 56}
    for name, x0 in faces_.items():
        for y in (6, 7):
            for x in range(8):
                if name == "front" and y == 6 and x in (0, 7):
                    continue  # the mask rides under the eye, the blush showing at its edge
                c = r[1] if y == 6 else r[2]
                if name == "front" and y == 6 and x in (3, 4):
                    c = r[0]  # the bridge, caught by the light
                img.putpixel((x0 + x, 8 + y), c)
    for x, y in ((59, 14), (60, 14), (59, 15)):
        img.putpixel((x, y), r[0])  # the knot


def egg():
    """The Wild Folk's spawn egg: the ruin guardian's egg's shape, in a traveller's colours."""
    src = Image.open(os.path.join(OUT, "..", "..", "item", "ruin_guardian_spawn_egg.png")).convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    rnd = random.Random("egg")
    base, spot = rgb("#e8c9a0"), rgb("#b9a3d8")
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = src.getpixel((x, y))
            if a == 0:
                continue
            lum = (r + g + b) / 3 / 160
            c = spot if rnd.random() < 0.22 and 2 < y < src.height - 3 else base
            out.putpixel((x, y), shade(c, max(0.5, min(1.25, lum))))
    out.save(os.path.join(OUT, "..", "..", "item", "wild_folk_spawn_egg.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    for f in os.listdir(OUT):
        if f.endswith(".png"):
            os.remove(os.path.join(OUT, f))
    for trade in OUTFITS:
        for n in range(VARIANTS):
            draw(trade, n).save(os.path.join(OUT, f"{trade}_{n}.png"))
            if trade == "champion":
                draw(trade, n, masked=True).save(os.path.join(OUT, f"{trade}_masked_{n}.png"))
    egg()
    print(f"{len(OUTFITS) * VARIANTS} skins in {os.path.normpath(OUT)}")


if __name__ == "__main__":
    main()
