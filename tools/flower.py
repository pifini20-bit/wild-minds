#!/usr/bin/env python3
"""The Queen of the Night: a closed bud and the open bloom, 16x16, as cross-model plants. Run: python3 tools/flower.py"""
from PIL import Image
import os
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/wildminds/textures/block")

def rgb(h, a=255):
    h = h.lstrip("#"); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)

STEM, LEAF, LEAF2 = rgb("#4d7a45"), rgb("#6a9a52"), rgb("#3c6338")

def base():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(7, 16):
        im.putpixel((8, y), STEM)
    for (x, y) in [(6, 13), (5, 12), (4, 12), (10, 11), (11, 10), (12, 10), (7, 10), (6, 9)]:
        im.putpixel((x, y), LEAF)
    for (x, y) in [(5, 13), (4, 13), (11, 11), (12, 11), (6, 10)]:
        im.putpixel((x, y), LEAF2)
    return im

def closed():
    im = base()
    deep, mid, tip = rgb("#2f2a63"), rgb("#4a3f94"), rgb("#8b7fd6")
    for y in range(3, 8):
        w = 1 if y in (3, 7) else 2
        for x in range(8 - w, 8 + w):
            im.putpixel((x, y), mid if x < 8 else deep)
    im.putpixel((8, 2), tip); im.putpixel((7, 3), tip)
    for y in range(6, 8):
        im.putpixel((8, y), STEM)
    return im

def opened():
    im = base()
    white, soft, glow, heart = rgb("#fbfbff"), rgb("#dfe6ff"), rgb("#bcd0ff"), rgb("#f6e08a")
    cx, cy = 8, 5
    for dx, dy, c in [(0, -4, white), (-1, -3, white), (1, -3, white), (0, -3, soft),
                      (-4, 0, white), (-3, -1, soft), (-3, 0, soft), (-3, 1, glow), (4, 0, white), (3, -1, soft), (3, 0, soft), (3, 1, glow),
                      (-3, -3, soft), (3, -3, soft), (-2, -2, white), (2, -2, white), (-2, 2, glow), (2, 2, glow), (-1, 3, glow), (1, 3, glow),
                      (-2, -1, white), (2, -1, white), (-2, 0, white), (2, 0, white), (-1, 2, soft), (1, 2, soft), (-1, -2, white), (1, -2, white),
                      (-1, -1, white), (1, -1, white), (0, -2, white), (-1, 1, soft), (1, 1, soft), (0, 2, soft)]:
        im.putpixel((cx + dx, cy + dy), c)
    for dx, dy in [(0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)]:
        im.putpixel((cx + dx, cy + dy), heart)
    im.putpixel((cx, cy), rgb("#fff3b8"))
    for y in range(8, 10):
        im.putpixel((8, y), STEM)
    return im

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    closed().save(os.path.join(OUT, "queen_of_the_night_closed.png"))
    opened().save(os.path.join(OUT, "queen_of_the_night_open.png"))
    print("2 textures")
