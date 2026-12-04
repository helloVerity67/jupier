#!/usr/bin/env python3
"""Generates every texture of the mod (Minecraft-style pixel art).
Run:  python3 tools/gen_assets.py     (needs Pillow)
Edit the colours / drawing here, or simply replace the PNGs in
src/main/resources/assets/jupiter2011/textures/ with your own art (same file names)."""
from PIL import Image, ImageDraw
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "jupiter2011")
T = os.path.join(ROOT, "textures")


def save(img, *path):
    p = os.path.join(T, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def rect(d, x0, y0, x1, y1, c):  # inclusive-exclusive
    d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=c)


def px(d, x, y, c):
    d.point((x, y), fill=c)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + ((c[3],) if len(c) == 4 else ())


# ----------------------------------------------------------------------------- crew skins
SUIT = (232, 232, 238, 255)
SUIT_D = (200, 200, 210, 255)


def make_skin(name, skin, hair, style, accent, beard=False, glasses=False, grin=False, brow=(40, 30, 25, 255), eyes_red=False):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # head (skin base)
    rect(d, 0, 0, 32, 16, skin)
    # hair: top, back, upper sides
    rect(d, 8, 0, 16, 8, hair)
    rect(d, 24, 8, 32, 16, hair)
    for x0 in (0, 16):
        rect(d, x0, 8, x0 + 8, 11 if style != "curly" else 13, hair)
    if style == "curly":
        rect(d, 8, 8, 16, 10, hair)
        px(d, 8, 10, hair); px(d, 15, 10, hair)
    elif style == "short":
        rect(d, 8, 8, 16, 9, hair)
    elif style == "messy":
        rect(d, 8, 8, 16, 10, hair)
        px(d, 9, 10, hair); px(d, 12, 10, hair); px(d, 14, 10, hair)
    elif style == "slick":
        rect(d, 8, 8, 16, 9, hair)
    # face
    for ex in (9, 13):
        rect(d, ex, 12, ex + 2, 13, (255, 255, 255, 255))
        px(d, ex + (1 if ex == 9 else 0), 12, (255, 40, 40, 255) if eyes_red else (30, 30, 40, 255))
        rect(d, ex, 11, ex + 2, 12, brow)
    if glasses:
        gc = (30, 30, 30, 255)
        for ex in (8, 12):
            rect(d, ex, 11, ex + 4, 14, gc)
            rect(d, ex + 1, 12, ex + 3, 13, (255, 255, 255, 255))
            px(d, ex + (2 if ex == 8 else 1), 12, (30, 30, 40, 255))
        px(d, 12, 12, gc)
    if beard:
        rect(d, 9, 14, 15, 16, hair)
        px(d, 11, 14, skin); px(d, 12, 14, skin)
    mouth = (150, 50, 50, 255)
    if grin:
        rect(d, 10, 14, 14, 15, (255, 255, 255, 255))
        rect(d, 10, 15, 14, 16, mouth)
    elif not beard:
        rect(d, 11, 14, 13, 15, mouth)
    else:
        rect(d, 11, 14, 13, 15, mouth)
    # body
    rect(d, 16, 16, 40, 32, SUIT)
    rect(d, 20, 20, 28, 32, SUIT)
    rect(d, 20, 29, 28, 31, accent)                       # belt
    rect(d, 20, 20, 28, 21, accent)                       # collar
    # NASA-like patch (blue disc with red swoosh)
    for (dx, dy, c) in [(1, 1, (20, 60, 180, 255)), (2, 1, (20, 60, 180, 255)), (3, 1, (20, 60, 180, 255)),
                        (1, 2, (20, 60, 180, 255)), (2, 2, (255, 255, 255, 255)), (3, 2, (20, 60, 180, 255)),
                        (1, 3, (20, 60, 180, 255)), (2, 3, (230, 40, 40, 255)), (3, 3, (20, 60, 180, 255))]:
        px(d, 21 + dx, 22 + dy, c)
    rect(d, 25, 24, 27, 26, accent)                       # role badge
    # arms
    for x0, y0 in ((40, 16), (32, 48)):
        rect(d, x0, y0, x0 + 16, y0 + 16, SUIT)
        rect(d, x0 + 4, y0 + 4, x0 + 8, y0 + 5, accent)   # shoulder stripe on front
        rect(d, x0 + 4, y0 + 11, x0 + 8, y0 + 12, SUIT_D)  # glove edge
    # legs
    for x0, y0 in ((0, 16), (16, 48)):
        rect(d, x0, y0, x0 + 16, y0 + 16, SUIT)
        rect(d, x0, y0 + 13, x0 + 16, y0 + 16, (90, 90, 100, 255))  # boots
        rect(d, x0 + 4, y0 + 6, x0 + 8, y0 + 7, SUIT_D)
    save(im, "entity", name + ".png")


make_skin("caseoh", (150, 100, 70, 255), (45, 30, 20, 255), "short", (200, 40, 40, 255), beard=True)
make_skin("forrest", (240, 205, 180, 255), (200, 100, 40, 255), "messy", (40, 90, 220, 255), glasses=True)
make_skin("speed", (110, 70, 50, 255), (20, 15, 15, 255), "curly", (240, 140, 20, 255), grin=True)
make_skin("algo", (235, 195, 165, 255), (90, 55, 30, 255), "slick", (40, 190, 80, 255), grin=True)
make_skin("joe", (225, 190, 165, 255), (25, 20, 25, 255), "slick", (110, 40, 150, 255), brow=(10, 10, 10, 255))


# ----------------------------------------------------------------------------- keys
def make_key(name, base, face_white=True, boss=False):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark, light = shade(base, 0.6), shade(base, 1.25)
    rect(d, 0, 0, 20, 10, base)
    rect(d, 0, 12, 10, 26, dark)
    rect(d, 2, 14, 5, 26, base)
    rect(d, 12, 12, 22, 16, dark)
    rect(d, 12, 16, 20, 20, dark)
    rect(d, 24, 12, 32, 24, (60, 10, 10, 255) if boss else dark)
    # ring highlight
    rect(d, 2, 0, 10, 2, light)
    # face on ring front (2,2)-(10,10)
    if boss:
        rect(d, 2, 2, 10, 10, (25, 5, 5, 255))
        rect(d, 4, 3, 8, 6, (240, 240, 235, 255))       # one huge eye
        rect(d, 5, 4, 7, 6, (190, 20, 20, 255))
        px(d, 6, 4, (0, 0, 0, 255)); px(d, 6, 5, (0, 0, 0, 255))
        for i in range(4):                               # fangs
            px(d, 3 + i * 2, 7, (240, 240, 230, 255)); px(d, 3 + i * 2, 8, (240, 240, 230, 255))
            px(d, 4 + i * 2, 8, (120, 0, 0, 255))
        for (x, y) in [(2, 9), (9, 9), (5, 9), (8, 2), (3, 2)]:
            px(d, x, y, (140, 0, 0, 255))
    else:
        rect(d, 2, 2, 10, 10, base)
        for ex in (3, 6):
            rect(d, ex, 4, ex + 2, 6, (255, 255, 255, 255))
            px(d, ex + 1, 5, (20, 20, 20, 255))
        rect(d, 4, 8, 8, 9, (60, 20, 20, 255))
        px(d, 3, 7, (60, 20, 20, 255)); px(d, 8, 7, (60, 20, 20, 255))
    save(im, "entity", name + ".png")


make_key("key_yellow", (232, 185, 35, 255))
make_key("key_blue", (50, 110, 230, 255))
make_key("key_red", (205, 35, 35, 255))
make_key("key_boss", (70, 15, 15, 255), boss=True)

# ----------------------------------------------------------------------------- gubby
g = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
d = ImageDraw.Draw(g)
body = (176, 164, 198, 255)
rect(d, 0, 0, 40, 19, body)
rect(d, 0, 0, 40, 10, shade(body, 1.12))
rect(d, 10, 10, 20, 19, body)
for ex in (12, 16):
    rect(d, ex, 12, ex + 2, 15, (20, 20, 25, 255)); px(d, ex, 12, (255, 255, 255, 255))
rect(d, 13, 16, 17, 17, (90, 40, 60, 255))
px(d, 12, 15, (255, 150, 170, 255)); px(d, 18, 15, (255, 150, 170, 255))
rect(d, 0, 20, 14, 26, shade(body, 0.7))
save(g, "entity", "gubby.png")

# ----------------------------------------------------------------------------- armor
a1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(a1)
rect(d, 0, 0, 32, 16, SUIT)
rect(d, 8, 0, 16, 8, SUIT_D)
rect(d, 9, 10, 15, 14, (25, 35, 80, 255)); rect(d, 10, 10, 12, 11, (140, 170, 255, 255))  # visor
rect(d, 8, 14, 16, 16, (120, 120, 130, 255))                                              # neck ring
rect(d, 16, 16, 40, 32, SUIT); rect(d, 20, 20, 28, 32, SUIT)
rect(d, 21, 22, 25, 26, (20, 60, 180, 255)); px(d, 22, 23, (255, 255, 255, 255)); px(d, 23, 24, (230, 40, 40, 255))
rect(d, 40, 16, 56, 32, SUIT); rect(d, 44, 28, 48, 31, (120, 120, 130, 255))
rect(d, 0, 16, 16, 32, (0, 0, 0, 0)); rect(d, 0, 28, 16, 32, (90, 90, 100, 255)); rect(d, 4, 28, 8, 32, (90, 90, 100, 255))
save(a1, "models", "armor", "space_suit_layer_1.png")
a2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(a2)
rect(d, 16, 16, 40, 32, (0, 0, 0, 0)); rect(d, 20, 20, 28, 24, (110, 110, 120, 255))
rect(d, 0, 16, 16, 28, SUIT); rect(d, 4, 22, 8, 24, SUIT_D)
save(a2, "models", "armor", "space_suit_layer_2.png")


# ----------------------------------------------------------------------------- items (16x16)
def item(name, draw):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    save(im, "item", name + ".png")


def gun(d):
    for i in range(9):
        px(d, 3 + i, 11 - i // 2, (110, 110, 120, 255)); px(d, 3 + i, 12 - i // 2, (70, 70, 80, 255))
    rect(d, 11, 5, 14, 7, (80, 230, 255, 255)); rect(d, 4, 11, 7, 15, (60, 60, 70, 255)); px(d, 14, 5, (255, 255, 255, 255))


def ration(d):
    rect(d, 3, 4, 13, 14, (70, 150, 80, 255)); rect(d, 3, 4, 13, 6, (230, 230, 230, 255))
    rect(d, 5, 8, 11, 12, (240, 240, 240, 255)); rect(d, 7, 9, 9, 11, (220, 40, 40, 255))


def wrench(d):
    for i in range(10):
        px(d, 3 + i, 12 - i, (150, 150, 160, 255)); px(d, 4 + i, 12 - i, (110, 110, 120, 255))
    rect(d, 10, 1, 14, 4, (170, 170, 180, 255)); rect(d, 11, 1, 13, 3, (0, 0, 0, 0))
    rect(d, 1, 11, 5, 15, (170, 170, 180, 255)); rect(d, 2, 12, 4, 14, (0, 0, 0, 0))


def plunger(d):
    rect(d, 7, 1, 9, 10, (150, 100, 55, 255)); rect(d, 4, 10, 12, 13, (200, 40, 40, 255)); rect(d, 5, 13, 11, 15, (150, 25, 25, 255))


def snack(d):
    rect(d, 3, 3, 13, 14, (240, 190, 40, 255)); rect(d, 3, 3, 13, 5, (200, 140, 20, 255))
    rect(d, 6, 7, 10, 11, (255, 255, 255, 255)); px(d, 8, 9, (220, 60, 60, 255))


def drink(d):
    rect(d, 5, 3, 11, 14, (50, 110, 230, 255)); rect(d, 5, 3, 11, 5, (190, 190, 200, 255)); rect(d, 5, 12, 11, 14, (190, 190, 200, 255))
    rect(d, 7, 6, 9, 11, (255, 255, 255, 255))


def key(d):
    gold = (240, 195, 40, 255)
    rect(d, 3, 2, 8, 7, gold); rect(d, 4, 3, 7, 6, (0, 0, 0, 0))
    rect(d, 5, 7, 7, 14, gold); rect(d, 7, 10, 10, 11, gold); rect(d, 7, 12, 9, 13, gold)


def helmet(d):
    rect(d, 3, 3, 13, 13, SUIT); rect(d, 4, 2, 12, 3, SUIT); rect(d, 5, 6, 11, 10, (25, 35, 80, 255)); rect(d, 6, 6, 8, 7, (140, 170, 255, 255))
    rect(d, 3, 11, 13, 14, (120, 120, 130, 255))


def chest(d):
    rect(d, 3, 3, 13, 14, SUIT); rect(d, 0, 3, 3, 10, SUIT); rect(d, 13, 3, 16, 10, SUIT)
    rect(d, 6, 6, 10, 10, (20, 60, 180, 255)); px(d, 7, 7, (255, 255, 255, 255)); px(d, 8, 8, (230, 40, 40, 255)); rect(d, 3, 12, 13, 13, (120, 120, 130, 255))


def legs(d):
    rect(d, 3, 2, 13, 6, SUIT); rect(d, 3, 6, 7, 14, SUIT); rect(d, 9, 6, 13, 14, SUIT); rect(d, 3, 2, 13, 3, (120, 120, 130, 255))


def boots(d):
    rect(d, 2, 6, 7, 13, (100, 100, 110, 255)); rect(d, 9, 6, 14, 13, (100, 100, 110, 255))
    rect(d, 1, 12, 7, 14, (70, 70, 80, 255)); rect(d, 9, 12, 15, 14, (70, 70, 80, 255))


for n, f in [("space_gun", gun), ("space_ration", ration), ("wrench", wrench), ("plunger", plunger), ("gubby_snack", snack),
             ("gubby_drink", drink), ("safe_key", key), ("space_helmet", helmet), ("space_chestplate", chest),
             ("space_leggings", legs), ("space_boots", boots)]:
    item(n, f)


# ----------------------------------------------------------------------------- blocks (16x16)
def block(name, base, draw=None, border=None):
    im = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(im)
    bc = border or shade(base, 0.6)
    d.rectangle([0, 0, 15, 15], outline=bc)
    d.rectangle([1, 1, 14, 14], outline=shade(base, 1.15))
    if draw:
        draw(d)
    save(im, "block", name + ".png")


def toilet(d):
    rect(d, 4, 3, 12, 8, (255, 255, 255, 255)); rect(d, 3, 8, 13, 13, (240, 240, 245, 255)); rect(d, 5, 9, 11, 12, (90, 70, 40, 255))
    px(d, 6, 4, (200, 200, 200, 255)); px(d, 7, 5, (200, 200, 200, 255)); px(d, 8, 6, (160, 160, 160, 255))


def tools(d):
    rect(d, 3, 4, 13, 12, (190, 120, 40, 255)); rect(d, 3, 7, 13, 9, (120, 70, 20, 255)); rect(d, 6, 6, 10, 10, (150, 150, 160, 255)); rect(d, 7, 7, 9, 9, (80, 80, 90, 255))


def snackb(d):
    rect(d, 3, 4, 13, 12, (230, 180, 40, 255)); rect(d, 5, 6, 11, 10, (255, 255, 255, 255)); rect(d, 7, 7, 9, 9, (220, 60, 60, 255))


def drinkb(d):
    rect(d, 3, 3, 13, 13, (30, 80, 190, 255)); rect(d, 5, 5, 11, 9, (140, 190, 255, 255)); rect(d, 6, 11, 10, 12, (20, 20, 30, 255)); px(d, 11, 4, (255, 60, 60, 255))


def locker(d):
    for y in (3, 5, 7):
        rect(d, 4, y, 12, y + 1, (60, 65, 75, 255))
    rect(d, 11, 9, 13, 12, (230, 200, 60, 255)); rect(d, 8, 0, 9, 16, (90, 95, 105, 255))


def hatch(d):
    for i in range(0, 16, 4):
        d.polygon([(i, 0), (i + 2, 0), (i - 2 + 16 * 0, 15), (i - 4, 15)], fill=(20, 20, 20, 255))
    rect(d, 5, 5, 11, 11, (200, 40, 40, 255)); rect(d, 6, 6, 10, 10, (255, 90, 90, 255))


block("broken_toilet", (225, 228, 235, 255), toilet)
block("tool_crate", (160, 100, 40, 255), tools)
block("snack_crate", (200, 150, 30, 255), snackb)
block("drink_dispenser", (40, 60, 120, 255), drinkb)
block("locker", (120, 130, 145, 255), locker)
block("escape_hatch", (240, 200, 30, 255), hatch)

# ----------------------------------------------------------------------------- icon
ic = Image.new("RGBA", (128, 128), (8, 8, 20, 255))
d = ImageDraw.Draw(ic)
d.ellipse([18, 18, 110, 110], fill=(210, 150, 90, 255))
for y, c in [(40, (240, 220, 190, 255)), (58, (170, 100, 60, 255)), (74, (240, 200, 150, 255)), (90, (150, 80, 50, 255))]:
    d.rectangle([20, y, 108, y + 7], fill=c)
d.ellipse([60, 66, 90, 82], fill=(190, 60, 40, 255))
d.ellipse([18, 18, 110, 110], outline=(255, 230, 190, 255), width=2)
d.ellipse([70, 20, 112, 62], outline=(0, 0, 0, 0))
d.rectangle([84, 8, 106, 14], fill=(232, 185, 35, 255)); d.ellipse([80, 2, 96, 18], outline=(232, 185, 35, 255), width=3)
save(ic, "..", "icon.png") if False else ic.save(os.path.join(ROOT, "icon.png"))
print("textures written")
