#!/usr/bin/env python3
"""Génère les images du jeu dans app/src/main/res/drawable/ :
- hero_<id>.png  : portrait des héros (médaillon + monogramme)
- enemy_<id>.png : sprite de chaque ennemi du bestiaire (flat-design)
Usage: pip install pillow && python3 tools/gen_portraits.py"""
from PIL import Image, ImageDraw, ImageFont
import os

HEROES = {
    "kael": ("K", "#3C6E91"), "lyra": ("L", "#6F8D5E"), "morwen": ("M", "#8E44AD"),
    "brutus": ("B", "#B08D3E"), "sable": ("S", "#444444"), "aurelia": ("A", "#E9C770"),
    "gruk": ("G", "#C0392B"), "ignis": ("I", "#2C3E50"),
}
S = 512
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "drawable")
FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
]

def hex2rgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def shade(base, t):
    """t>0 -> vers le blanc, t<0 -> vers le noir"""
    return lerp(base, (255, 255, 255), t) if t > 0 else lerp(base, (0, 0, 0), -t)

def load_font(size):
    for p in FONT_CANDIDATES:
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default(size=size)

def canvas():
    return Image.new("RGBA", (S, S), (0, 0, 0, 0))

def disc(d, cx, cy, r, base):
    """Disque en dégradé radial (clair au centre, foncé sur le bord)."""
    steps = 48
    for i in range(steps, 0, -1):
        rr = r * i / steps
        t = (i / steps) ** 0.7
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=shade(base, 0.35 * (1 - t)) + (255,))

def ring(d, cx, cy, r, color, width):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color + (255,), width=width)

# ---------- Héros ----------

def draw_hero(hid, letter, color):
    base = hex2rgb(color)
    img = canvas()
    d = ImageDraw.Draw(img)
    c = S // 2
    ring(d, c, c, 238, (10, 12, 20), 18)          # bord externe sombre
    disc(d, c, c, 226, base)                       # médaillon dégradé
    ring(d, c, c, 226, shade(base, 0.55), 8)       # anneau clair
    ring(d, c, c, 196, shade(base, -0.35), 5)      # anneau interne
    # étincelles
    for (sx, sy, sr) in [(110, 110, 14), (402, 120, 10), (120, 396, 9), (396, 392, 12)]:
        d.polygon([(sx, sy - sr * 2), (sx + sr * 0.6, sy - sr * 0.6), (sx + sr * 2, sy),
                   (sx + sr * 0.6, sy + sr * 0.6), (sx, sy + sr * 2), (sx - sr * 0.6, sy + sr * 0.6),
                   (sx - sr * 2, sy), (sx - sr * 0.6, sy - sr * 0.6)], fill=(255, 255, 255, 220))
    font = load_font(300)
    d.text((c + 6, c + 22), letter, font=font, fill=(0, 0, 0, 90), anchor="mm")   # ombre
    d.text((c, c + 14), letter, font=font, fill=(255, 255, 255, 255), anchor="mm")
    return img

# ---------- Ennemis (bestiaire) ----------

def draw_slime(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.45)
    d.ellipse([96, 190, 416, 456], fill=dark + (255,))                    # contour
    d.ellipse([106, 176, 406, 446], fill=base + (255,))                   # corps
    for bx, by, br in [(180, 150, 62), (256, 128, 70), (332, 152, 58)]:    # bosses du dessus
        d.ellipse([bx - br, by - br, bx + br, by + br], fill=dark + (255,))
        d.ellipse([bx - br + 8, by - br + 8, bx + br - 8, by + br - 8], fill=base + (255,))
    d.ellipse([150, 210, 230, 290], fill=(255, 255, 255, 255))             # yeux
    d.ellipse([282, 210, 362, 290], fill=(255, 255, 255, 255))
    d.ellipse([172, 240, 208, 276], fill=(20, 30, 40, 255))
    d.ellipse([304, 240, 340, 276], fill=(20, 30, 40, 255))
    d.ellipse([180, 248, 192, 260], fill=(255, 255, 255, 255))
    d.ellipse([312, 248, 324, 260], fill=(255, 255, 255, 255))
    d.arc([216, 300, 296, 370], 20, 160, fill=dark + (255,), width=10)   # sourire
    d.ellipse([140, 320, 200, 380], fill=shade(base, 0.45) + (160,))       # reflet
    return img

def draw_gobelin(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.5)
    for ex in (110, 402):                                                  # oreilles pointues
        d.polygon([(ex - 46, 250), (ex + (30 if ex < 256 else -30), 190), (ex - (10 if ex < 256 else -10), 320)],
                  fill=dark + (255,))
        d.polygon([(ex - 34, 250), (ex + (22 if ex < 256 else -22), 208), (ex - (6 if ex < 256 else -6), 306)],
                  fill=base + (255,))
    d.ellipse([116, 156, 396, 436], fill=dark + (255,))                     # contour tête
    d.ellipse([126, 146, 386, 426], fill=base + (255,))                     # tête
    d.line([(170, 240), (230, 262)], fill=dark + (255,), width=14)          # sourcils
    d.line([(342, 240), (282, 262)], fill=dark + (255,), width=14)
    d.ellipse([176, 268, 236, 318], fill=(255, 235, 120, 255))             # yeux jaunes
    d.ellipse([276, 268, 336, 318], fill=(255, 235, 120, 255))
    d.ellipse([196, 282, 216, 304], fill=(120, 10, 10, 255))
    d.ellipse([296, 282, 316, 304], fill=(120, 10, 10, 255))
    d.polygon([(206, 360), (236, 340), (266, 366), (296, 340), (306, 366), (306, 392), (206, 392)],
              fill=(30, 40, 30, 255))                                          # machoire
    d.rectangle([206, 356, 306, 372], fill=base + (255,))
    d.polygon([(226, 372), (240, 392), (254, 372)], fill=(255, 255, 255, 255))  # crocs
    d.polygon([(262, 372), (276, 392), (290, 372)], fill=(255, 255, 255, 255))
    return img

def draw_squelette(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.55)
    d.ellipse([126, 86, 386, 356], fill=base + (255,))                     # crâne
    d.rounded_rectangle([166, 296, 346, 416], 24, fill=base + (255,))     # machoire
    d.ellipse([126, 86, 386, 356], outline=dark + (255,), width=10)
    d.rounded_rectangle([166, 296, 346, 416], 24, outline=dark + (255,), width=10)
    d.ellipse([176, 186, 246, 266], fill=(25, 25, 35, 255))                  # orbites
    d.ellipse([266, 186, 336, 266], fill=(25, 25, 35, 255))
    d.polygon([(256, 276), (240, 312), (272, 312)], fill=(25, 25, 35, 255))  # nez
    for x in (196, 226, 256, 286, 316):                                    # dents
        d.line([(x, 330), (x, 408)], fill=dark + (255,), width=6)
    d.line([(166, 330), (346, 330)], fill=dark + (255,), width=6)
    d.ellipse([160, 120, 220, 170], fill=shade(base, 0.35) + (255,))      # reflet
    return img

def draw_orc(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.55)
    d.ellipse([116, 166, 396, 446], fill=dark + (255,))                     # contour
    d.ellipse([126, 156, 386, 436], fill=base + (255,))                     # tête
    d.ellipse([176, 226, 236, 276], fill=(255, 240, 140, 255))             # yeux
    d.ellipse([276, 226, 336, 276], fill=(255, 240, 140, 255))
    d.ellipse([196, 240, 216, 262], fill=(60, 10, 10, 255))
    d.ellipse([296, 240, 316, 262], fill=(60, 10, 10, 255))
    d.line([(166, 206), (240, 232)], fill=dark + (255,), width=16)          # sourcils épais
    d.line([(346, 206), (272, 232)], fill=dark + (255,), width=16)
    d.polygon([(196, 340), (226, 316), (256, 344)], fill=(30, 30, 30, 255))  # nez
    d.polygon([(216, 372), (232, 402), (248, 372)], fill=(245, 245, 235, 255))  # crocs
    d.polygon([(264, 372), (280, 402), (296, 372)], fill=(245, 245, 235, 255))
    d.arc([206, 356, 306, 420], 0, 180, fill=dark + (255,), width=10)
    return img

def draw_spectre(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.5)
    pts = [(136, 400), (136, 260)]
    for i in range(9):                                                      # dome
        a = 180 - i * 180 / 8
        import math
        pts.append((256 + 120 * math.cos(math.radians(a)), 260 - 160 * math.sin(math.radians(a))))
    pts.append((376, 400))
    for i in range(4):                                                      # bord ondulé
        x0 = 376 - i * 60
        pts.append((x0 - 30, 436 if i % 2 == 0 else 400))
        pts.append((x0 - 60, 400))
    d.polygon(pts, fill=base + (235,))
    d.line(pts + [pts[0]], fill=dark + (255,), width=8)
    d.ellipse([186, 240, 246, 300], fill=(30, 20, 50, 255))                 # yeux vides
    d.ellipse([266, 240, 326, 300], fill=(30, 20, 50, 255))
    d.ellipse([236, 330, 276, 370], fill=(30, 20, 50, 255))                 # bouche
    d.ellipse([170, 170, 220, 210], fill=shade(base, 0.4) + (120,))          # reflet
    return img

def draw_golem(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.55)
    d.rounded_rectangle([86, 220, 166, 400], 20, fill=dark + (255,))         # bras
    d.rounded_rectangle([346, 220, 426, 400], 20, fill=dark + (255,))
    d.rounded_rectangle([146, 176, 366, 446], 30, fill=base + (255,))       # corps
    d.rounded_rectangle([166, 76, 346, 226], 30, fill=base + (255,))        # tête
    for box in ([86, 220, 166, 400], [346, 220, 426, 400], [146, 176, 366, 446], [166, 76, 346, 226]):
        d.rounded_rectangle(box, 30 if box[1] < 200 and box[3] < 300 else 20, outline=dark + (255,), width=8)
    d.ellipse([186, 116, 226, 156], fill=(72, 201, 176, 255))               # yeux lumineux
    d.ellipse([286, 116, 326, 156], fill=(72, 201, 176, 255))
    d.ellipse([196, 126, 216, 146], fill=(255, 255, 255, 255))
    d.ellipse([296, 126, 316, 146], fill=(255, 255, 255, 255))
    d.line([(200, 240), (240, 280), (220, 330)], fill=dark + (255,), width=6)  # fissures
    d.line([(300, 250), (280, 300), (310, 360)], fill=dark + (255,), width=6)
    d.line([(256, 380), (256, 430)], fill=dark + (255,), width=6)
    return img

def draw_dragon(base):
    img = canvas(); d = ImageDraw.Draw(img)
    dark = shade(base, -0.6)
    for wx in (0, 1):                                                       # ailes
        x0 = 256 - wx * 190
        pts = [(x0, 300), (x0 + (150 if wx == 0 else -150), 120), (x0 + (190 if wx == 0 else -190), 210),
               (x0 + (110 if wx == 0 else -110), 220), (x0 + (150 if wx == 0 else -150), 300),
               (x0 + (80 if wx == 0 else -80), 300)]
        d.polygon(pts, fill=shade(base, -0.25) + (255,))
        d.line(pts + [pts[0]], fill=dark + (255,), width=6)
    for hx in (196, 316):                                                   # cornes
        d.polygon([(hx, 120), (hx + (24 if hx < 256 else -24), 40), (hx + (44 if hx < 256 else -44), 130)],
                  fill=(200, 205, 215, 255))
    d.polygon([(146, 150), (256, 96), (366, 150), (396, 260), (340, 380), (172, 380), (116, 260)],
              fill=base + (255,))                                          # tête
    d.line([(146, 150), (256, 96), (366, 150), (396, 260), (340, 380), (172, 380), (116, 260), (146, 150)],
           fill=dark + (255,), width=8)
    d.polygon([(216, 380), (256, 330), (296, 380), (276, 400), (256, 384), (236, 400)], fill=(10, 10, 16, 255))
    d.ellipse([176, 196, 236, 256], fill=(231, 76, 60, 255))               # yeux rouges
    d.ellipse([276, 196, 336, 256], fill=(231, 76, 60, 255))
    d.ellipse([196, 216, 216, 236], fill=(20, 10, 10, 255))
    d.ellipse([296, 216, 316, 236], fill=(20, 10, 10, 255))
    d.ellipse([236, 300, 252, 318], fill=dark + (255,))                    # narines
    d.ellipse([260, 300, 276, 318], fill=dark + (255,))
    return img

ENEMIES = {
    "slime": ("#5DADE2", draw_slime),
    "gobelin": ("#58D68D", draw_gobelin),
    "squelette": ("#ECF0F1", draw_squelette),
    "orc": ("#7D6608", draw_orc),
    "spectre": ("#AF7AC5", draw_spectre),
    "golem": ("#909497", draw_golem),
    "dragon_noir": ("#1C2833", draw_dragon),
}

def main():
    os.makedirs(OUT, exist_ok=True)
    for hid, (letter, color) in HEROES.items():
        draw_hero(hid, letter, color).save(os.path.join(OUT, f"hero_{hid}.png"))
        print("genere hero_" + hid)
    for eid, (color, fn) in ENEMIES.items():
        fn(hex2rgb(color)).save(os.path.join(OUT, f"enemy_{eid}.png"))
        print("genere enemy_" + eid)

if __name__ == "__main__":
    main()
