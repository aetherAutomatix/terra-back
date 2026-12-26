#!/usr/bin/env python3
"""Génère les images du jeu dans app/src/main/res/drawable/ :
- hero_<id>.png  : mignature 512x512 des héros (style anime chibi, fond transparent)
- enemy_<id>.png : mignature 512x512 de chaque ennemi du bestiaire (style anime chibi)
Et les grandes images 1024x512->1024x1024 pour les futures fiches dans
app/src/main/assets/fiches/ :
- hero_<id>_large.png / enemy_<id>_large.png
Usage: pip install pillow && python3 tools/gen_portraits.py"""
from PIL import Image, ImageDraw
import math
import os

S = 512          # taille logique de dessin
R = 4            # sur-échantillonnage (rendu interne 2048, puis réduction)
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "drawable")
FICHE_OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "fiches")

INK = (35, 28, 48)               # contour line-art
SKIN = (255, 224, 198)
SKIN_SH = (238, 176, 140)
BLUSH = (255, 140, 150)
WHITE = (255, 255, 255)


def hex2rgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(base, t):
    """t>0 -> vers le blanc, t<0 -> vers le noir."""
    return lerp(base, (255, 255, 255), t) if t > 0 else lerp(base, (0, 0, 0), -t)


class Ctx:
    """Contexte de dessin : toutes les coordonnées sont données dans l'espace
    logique 512x512 et sont multipliées par R (sur-échantillonnage)."""
    def __init__(self, size=S * R):
        self.img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)
        self.r = R

    def _b(self, box):
        return [c * self.r for c in box]

    def _p(self, pts):
        return [(x * self.r, y * self.r) for x, y in pts]

    def ellipse(self, box, **kw):
        self.d.ellipse(self._b(box), **kw)

    def rectangle(self, box, **kw):
        self.d.rectangle(self._b(box), **kw)

    def rounded_rectangle(self, box, radius, **kw):
        self.d.rounded_rectangle(self._b(box), radius * self.r, **kw)

    def polygon(self, pts, **kw):
        self.d.polygon(self._p(pts), **kw)

    def line(self, pts, **kw):
        self.d.line(self._p(pts), **kw)

    def arc(self, box, start, end, **kw):
        self.d.arc(self._b(box), start, end, **kw)

    def pieslice(self, box, start, end, **kw):
        self.d.pieslice(self._b(box), start, end, **kw)


def glow(c, base, alpha=46):
    """Halo radial discret dans la couleur du perso (fond transparent)."""
    steps = 40
    for i in range(steps, 0, -1):
        rr = 246 * i / steps
        a = int(alpha * (1 - i / steps) ** 1.6)
        c.ellipse([256 - rr, 256 - rr, 256 + rr, 256 + rr], fill=base + (a,))


def sparkle(c, x, y, r, color=(255, 255, 255), alpha=230):
    c.polygon([(x, y - r), (x + r * 0.28, y - r * 0.28), (x + r, y), (x + r * 0.28, y + r * 0.28),
               (x, y + r), (x - r * 0.28, y + r * 0.28), (x - r, y), (x - r * 0.28, y - r * 0.28)],
              fill=color + (alpha,))


def sparkles(c, base, n=4):
    pts = [(104, 96, 11), (414, 110, 8), (96, 400, 7), (420, 392, 10), (256, 52, 7)]
    for (x, y, r) in pts[:n]:
        sparkle(c, x, y, r, shade(base, 0.75))


def eye(c, cx, cy, w, h, iris):
    """Grand œil anime : blanc, iris, pupille, reflets, cil supérieur épais."""
    c.ellipse([cx - w, cy - h, cx + w, cy + h], fill=WHITE + (255,))
    c.ellipse([cx - w * 0.66, cy - h * 0.62, cx + w * 0.66, cy + h * 0.72], fill=iris + (255,))
    c.ellipse([cx - w * 0.66, cy + h * 0.1, cx + w * 0.66, cy + h * 0.72], fill=shade(iris, -0.35) + (255,))
    c.ellipse([cx - w * 0.66, cy - h * 0.62, cx + w * 0.66, cy + h * 0.05], fill=shade(iris, 0.35) + (255,))
    c.ellipse([cx - w * 0.30, cy - h * 0.12, cx + w * 0.30, cy + h * 0.42], fill=INK + (255,))
    c.ellipse([cx - w * 0.38, cy - h * 0.50, cx - w * 0.02, cy - h * 0.14], fill=WHITE + (255,))
    c.ellipse([cx + w * 0.10, cy + h * 0.12, cx + w * 0.30, cy + h * 0.32], fill=WHITE + (200,))
    c.arc([cx - w - 3, cy - h - 5, cx + w + 3, cy + h * 0.75], 175, 365, fill=INK + (255,), width=7)
    c.line([(cx - w - 3, cy - h + 2), (cx - w - 9, cy - h - 4)], fill=INK + (255,), width=6)


def brow(c, cx, cy, w, tilt, color=INK):
    y = cy - tilt * w
    c.line([(cx - w, cy + tilt * w * 0.4), (cx + w, y)], fill=color + (255,), width=6)


def smile(c, cx, cy, w, h, open_=False):
    if open_:
        c.pieslice([cx - w, cy - h, cx + w, cy + h * 2.2], 15, 165, fill=(120, 40, 50) + (255,))
        c.arc([cx - w, cy - h, cx + w, cy + h * 2.2], 15, 165, fill=INK + (255,), width=5)
        c.polygon([(cx - w * 0.4, cy + h * 0.55), (cx + w * 0.4, cy + h * 0.55), (cx, cy + h * 1.15)],
                  fill=WHITE + (255,))
    else:
        c.arc([cx - w, cy - h, cx + w, cy + h * 2], 25, 155, fill=INK + (255,), width=6)


def blush(c, cx, cy, w=22, h=11):
    c.ellipse([cx - w, cy - h, cx + w, cy + h], fill=BLUSH + (110,))


def ground_shadow(c, cy=470, rx=120, ry=22):
    for i in range(10, 0, -1):
        a = int(40 * i / 10)
        c.ellipse([256 - rx * i / 10, cy - ry * i / 10, 256 + rx * i / 10, cy + ry * i / 10],
                  fill=(20, 16, 30) + (a,))


# ---------------- Structure commune : buste chibi héros ----------------

def hero_canvas(base, alpha=46):
    c = Ctx()
    glow(c, base, alpha)
    return c


def torso(c, cloth, trim=None, fur=None):
    c.polygon([(96, 512), (112, 428), (168, 396), (344, 396), (400, 428), (416, 512)],
              fill=cloth + (255,))
    c.line([(112, 428), (168, 396), (344, 396), (400, 428), (416, 512)], fill=INK + (255,), width=6)
    if trim:
        c.line([(256, 400), (256, 512)], fill=trim + (255,), width=5)
        c.line([(168, 396), (344, 396)], fill=trim + (255,), width=5)
    if fur:
        c.rounded_rectangle([150, 384, 362, 414], 14, fill=fur + (255,), outline=INK + (255,), width=5)
        for i in range(6):
            x = 172 + i * 34
            c.polygon([(x, 388), (x + 15, 372), (x + 30, 388)], fill=fur + (255,))


def neck(c):
    c.rectangle([230, 322, 282, 400], fill=(243, 198, 170) + (255,))
    c.polygon([(230, 322), (282, 322), (256, 352)], fill=shade(SKIN, -0.18) + (255,))


def head(c, cx=256, cy=222, rx=132, ry=126, skin=SKIN):
    c.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=skin + (255,))
    c.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], outline=INK + (255,), width=7)
    c.ellipse([cx - rx * 0.62, cy - ry * 0.72, cx - rx * 0.30, cy - ry * 0.42], fill=shade(skin, 0.12) + (160,))


def face(c, eye_color, eye_y=246, mouth="smile", brow_tilt=0):
    eye(c, 202, eye_y, 30, 36, eye_color)
    eye(c, 310, eye_y, 30, 36, eye_color)
    brow(c, 202, eye_y - 52, 24, brow_tilt)
    brow(c, 310, eye_y - 52, 24, -brow_tilt)
    blush(c, 162, 300)
    blush(c, 350, 300)
    if mouth == "smile":
        smile(c, 256, 306, 26, 14)
    elif mouth == "grin":
        smile(c, 256, 302, 34, 16, open_=True)
    elif mouth == "smirk":
        c.arc([226, 296, 300, 326], 10, 130, fill=INK + (255,), width=6)
    elif mouth == "stern":
        c.line([(232, 316), (280, 316)], fill=INK + (255,), width=6)


def bangs(c, color, style="swept"):
    """Mèches frontales tracées par-dessus le front."""
    dark = shade(color, -0.25)
    if style == "swept":
        c.polygon([(128, 210), (256, 108), (384, 210), (330, 178), (300, 226), (256, 168),
                   (212, 226), (182, 178)], fill=color + (255,))
        c.polygon([(128, 210), (256, 108), (384, 210), (330, 178), (300, 226), (256, 168),
                   (212, 226), (182, 178)], outline=INK + (255,), width=5)
        c.line([(256, 118), (256, 166)], fill=dark + (255,), width=4)
        c.line([(190, 150), (212, 222)], fill=dark + (255,), width=4)
        c.line([(322, 150), (300, 222)], fill=dark + (255,), width=4)
    elif style == "straight":
        c.polygon([(124, 220), (150, 120), (362, 120), (388, 220), (352, 196), (330, 236),
                   (300, 200), (256, 240), (212, 200), (182, 236), (160, 196)], fill=color + (255,))
        c.polygon([(124, 220), (150, 120), (362, 120), (388, 220), (352, 196), (330, 236),
                   (300, 200), (256, 240), (212, 200), (182, 236), (160, 196)], outline=INK + (255,), width=5)
        for x in (190, 223, 256, 289, 322):
            c.line([(x, 130), (x, 205)], fill=dark + (255,), width=3)
    elif style == "spiky":
        spikes = [(120, 230), (140, 130), (180, 170), (200, 110), (240, 165), (256, 100),
                  (272, 165), (312, 110), (332, 170), (372, 130), (392, 230)]
        c.polygon(spikes + [(330, 190), (256, 150), (182, 190)], fill=color + (255,))
        c.polygon(spikes + [(330, 190), (256, 150), (182, 190)], outline=INK + (255,), width=5)
    # reflet de cheveux
    c.polygon([(170, 150), (220, 122), (200, 165)], fill=shade(color, 0.35) + (200,))


def hair_back(c, color, shape="long"):
    if shape == "long":
        c.polygon([(118, 220), (108, 420), (150, 440), (160, 300), (352, 300), (362, 440),
                   (404, 420), (394, 220), (256, 92)], fill=color + (255,))
        c.line([(118, 220), (108, 420), (150, 440)], fill=INK + (255,), width=5)
        c.line([(394, 220), (404, 420), (362, 440)], fill=INK + (255,), width=5)
        c.line([(256, 92), (118, 220)], fill=INK + (255,), width=5)
        c.line([(256, 92), (394, 220)], fill=INK + (255,), width=5)
    elif shape == "short":
        c.ellipse([124, 108, 388, 300], fill=color + (255,))
        c.ellipse([124, 108, 388, 300], outline=INK + (255,), width=6)


# ---------------- Héros ----------------

def draw_kael():
    base = hex2rgb("#3C6E91")
    c = hero_canvas(base)
    hair = (150, 180, 214)
    hair_back(c, hair, "short")
    torso(c, shade(base, -0.15), trim=shade(base, 0.35))
    c.polygon([(112, 428), (150, 400), (196, 402), (170, 448), (128, 452)], fill=(150, 165, 185) + (255,))  # épaulière
    c.polygon([(400, 428), (362, 400), (316, 402), (342, 448), (384, 452)], fill=(150, 165, 185) + (255,))
    c.line([(112, 428), (150, 400), (196, 402)], fill=INK + (255,), width=5)
    c.line([(400, 428), (362, 400), (316, 402)], fill=INK + (255,), width=5)
    neck(c)
    head(c)
    face(c, base, mouth="smile")
    bangs(c, hair, "swept")
    sparkles(c, base)
    return c.img


def draw_lyra():
    base = hex2rgb("#6F8D5E")
    c = hero_canvas(base)
    hair = (122, 84, 52)
    hair_back(c, hair, "long")
    c.polygon([(360, 300), (430, 150), (404, 132), (344, 280)], fill=shade(hair, -0.2) + (255,))  # queue-de-cheval
    c.polygon([(360, 300), (430, 150), (404, 132), (344, 280)], outline=INK + (255,), width=5)
    c.ellipse([398, 122, 436, 160], fill=shade(hair, -0.2) + (255,), outline=INK + (255,), width=4)
    c.ellipse([404, 132, 430, 152], fill=base + (255,))
    torso(c, shade(base, -0.1), fur=(245, 236, 214))
    neck(c)
    head(c)
    face(c, (74, 122, 74), mouth="smile", brow_tilt=2)
    bangs(c, hair, "swept")
    c.polygon([(330, 160), (352, 138), (344, 172)], fill=(140, 190, 110) + (255,))  # feuille
    sparkles(c, base)
    return c.img


def draw_morwen():
    base = hex2rgb("#8E44AD")
    c = hero_canvas(base)
    hair = (88, 48, 120)
    hair_back(c, hair, "long")
    torso(c, (48, 28, 66), trim=(216, 190, 240))
    c.polygon([(238, 398), (256, 372), (274, 398), (256, 414)], fill=(230, 215, 245) + (255,))  # broche grimoire
    neck(c)
    head(c)
    face(c, (150, 80, 200), mouth="smirk")
    bangs(c, hair, "straight")
    # chapeau de sorcière
    c.polygon([(150, 130), (362, 130), (300, 20), (212, 20)], fill=shade(base, -0.15) + (255,))
    c.polygon([(150, 130), (362, 130), (300, 20), (212, 20)], outline=INK + (255,), width=6)
    c.ellipse([128, 118, 384, 158], fill=shade(base, -0.3) + (255,))
    c.ellipse([128, 118, 384, 158], outline=INK + (255,), width=6)
    c.rectangle([196, 128, 316, 146], fill=(232, 200, 90) + (255,))
    sparkle(c, 340, 60, 10, (255, 235, 150))
    sparkles(c, base, 3)
    return c.img


def draw_brutus():
    base = hex2rgb("#B08D3E")
    c = hero_canvas(base)
    hair = (232, 200, 120)
    torso(c, (96, 104, 118), trim=base)
    c.polygon([(100, 512), (116, 420), (170, 388), (210, 392), (186, 440), (140, 448)], fill=(120, 130, 146) + (255,))
    c.polygon([(412, 512), (396, 420), (342, 388), (302, 392), (326, 440), (372, 448)], fill=(120, 130, 146) + (255,))
    c.line([(116, 420), (170, 388)], fill=INK + (255,), width=5)
    c.line([(396, 420), (342, 388)], fill=INK + (255,), width=5)
    neck(c)
    head(c)
    face(c, (90, 110, 140), mouth="stern", brow_tilt=3)
    # casque
    c.polygon([(126, 190), (140, 96), (372, 96), (386, 190), (256, 150)], fill=(150, 160, 178) + (255,))
    c.polygon([(126, 190), (140, 96), (372, 96), (386, 190), (256, 150)], outline=INK + (255,), width=6)
    c.rectangle([256 - 7, 104, 256 + 7, 148], fill=base + (255,))
    c.rectangle([236, 122, 276, 134], fill=base + (255,))
    c.polygon([(256, 40), (282, 96), (230, 96)], fill=(200, 60, 60) + (255,))  # panache
    c.polygon([(256, 40), (282, 96), (230, 96)], outline=INK + (255,), width=4)
    sparkles(c, base)
    return c.img


def draw_sable():
    base = hex2rgb("#444444")
    c = hero_canvas(base, alpha=34)
    hair = (52, 48, 66)
    # capuchon extérieur (derrière tout)
    c.polygon([(96, 512), (104, 300), (120, 150), (180, 60), (332, 60), (392, 150), (408, 300),
               (416, 512)], fill=hair + (255,))
    c.line([(104, 300), (120, 150), (180, 60), (332, 60), (392, 150), (408, 300)], fill=INK + (255,), width=6)
    torso(c, shade(base, -0.1), trim=(120, 116, 140))
    neck(c)
    head(c, skin=(246, 220, 208))
    # visage visible dans l'ouverture du capuchon
    eye(c, 202, 246, 28, 34, (150, 160, 190))
    eye(c, 310, 246, 28, 34, (150, 160, 190))
    brow(c, 202, 194, 24, 2)
    brow(c, 310, 194, 24, -2)
    blush(c, 162, 300)
    blush(c, 350, 300)
    c.arc([226, 300, 302, 330], 15, 125, fill=INK + (255,), width=6)  # sourire en coin
    # ouverture du capuchon : ombre portée autour du visage
    c.line([(150, 330), (150, 170), (200, 96), (312, 96), (362, 170), (362, 330)],
           fill=shade(hair, -0.3) + (255,), width=8)
    c.polygon([(150, 330), (150, 170), (200, 96), (312, 96), (362, 170), (362, 330), (340, 360),
               (256, 384), (172, 360)], outline=INK + (255,), width=6)
    # pics du capuchon sur le front
    c.polygon([(150, 200), (190, 120), (200, 210)], fill=hair + (255,))
    c.polygon([(362, 200), (322, 120), (312, 210)], fill=hair + (255,))
    c.polygon([(256, 96), (236, 170), (276, 170)], fill=hair + (255,))
    sparkles(c, (140, 140, 170), 3)
    return c.img


def draw_aurelia():
    base = hex2rgb("#E9C770")
    c = hero_canvas(base, alpha=60)
    hair = (246, 208, 110)
    hair_back(c, hair, "long")
    torso(c, (252, 246, 232), trim=base)
    c.polygon([(238, 398), (256, 374), (274, 398), (256, 412)], fill=base + (255,))
    neck(c)
    head(c)
    face(c, (220, 160, 60), mouth="smile", brow_tilt=-1)
    bangs(c, hair, "swept")
    # diadème doré + gemme solaire
    c.arc([196, 96, 316, 176], 180, 360, fill=base + (255,), width=10)
    c.ellipse([244, 96, 268, 120], fill=(255, 120, 90) + (255,))
    c.ellipse([244, 96, 268, 120], outline=INK + (255,), width=3)
    for (x, y, r) in [(120, 70, 12), (392, 66, 12), (256, 34, 10)]:
        sparkle(c, x, y, r, (255, 240, 180))
    sparkles(c, base, 4)
    return c.img


def draw_gruk():
    base = hex2rgb("#C0392B")
    c = hero_canvas(base)
    hair = (200, 70, 40)
    torso(c, (110, 62, 48), fur=(168, 120, 84))
    neck(c)
    head(c)
    eye(c, 202, 246, 30, 36, (230, 80, 50))
    eye(c, 310, 246, 30, 36, (230, 80, 50))
    brow(c, 202, 194, 24, 5, color=INK)    # sourcils froncés
    brow(c, 310, 194, 24, -5, color=INK)
    blush(c, 162, 300)
    blush(c, 350, 300)
    smile(c, 256, 300, 36, 17, open_=True)  # grand sourire carnassier
    bangs(c, hair, "spiky")
    # balafre
    c.line([(330, 268), (344, 300)], fill=(150, 60, 50) + (255,), width=4)
    # hache derrière l'épaule
    c.line([(368, 440), (424, 280)], fill=INK + (255,), width=20)
    c.line([(368, 440), (424, 280)], fill=(120, 80, 50) + (255,), width=14)
    c.polygon([(424, 280), (462, 236), (470, 300), (432, 312)], fill=(190, 196, 210) + (255,))
    c.polygon([(424, 280), (462, 236), (470, 300), (432, 312)], outline=INK + (255,), width=5)
    sparkles(c, base)
    return c.img


def draw_ignis():
    base = hex2rgb("#2C3E50")
    c = hero_canvas(base, alpha=64)
    hair = (40, 36, 52)
    hair_back(c, hair, "short")
    torso(c, shade(base, 0.05), trim=(160, 60, 60))
    # écailles au col
    for i in range(5):
        x = 176 + i * 40
        c.polygon([(x, 402), (x + 20, 384), (x + 40, 402)], fill=(70, 130, 140) + (255,))
        c.line([(x, 402), (x + 20, 384), (x + 40, 402)], fill=INK + (255,), width=3)
    neck(c)
    head(c, skin=(214, 196, 214))
    eye(c, 202, 246, 30, 36, (220, 50, 40))
    eye(c, 310, 246, 30, 36, (220, 50, 40))
    brow(c, 202, 194, 24, 3)
    brow(c, 310, 194, 24, -3)
    c.arc([222, 294, 306, 332], 10, 130, fill=INK + (255,), width=7)
    c.polygon([(284, 320), (300, 320), (292, 342)], fill=WHITE + (255,))  # croc
    bangs(c, hair, "swept")
    # cornes
    for sgn in (-1, 1):
        hx = 256 + sgn * 108
        c.polygon([(hx, 130), (hx + sgn * 34, 40), (hx + sgn * 52, 140)], fill=(52, 46, 66) + (255,))
        c.polygon([(hx, 130), (hx + sgn * 34, 40), (hx + sgn * 52, 140)], outline=INK + (255,), width=5)
        c.polygon([(hx + sgn * 22, 62), (hx + sgn * 34, 40), (hx + sgn * 40, 70)], fill=(220, 60, 50) + (255,))
    sparkles(c, (200, 70, 60), 3)
    return c.img


HEROES = {
    "kael": draw_kael, "lyra": draw_lyra, "morwen": draw_morwen, "brutus": draw_brutus,
    "sable": draw_sable, "aurelia": draw_aurelia, "gruk": draw_gruk, "ignis": draw_ignis,
}

# ---------------- Ennemis ----------------

def enemy_canvas(base):
    c = Ctx()
    glow(c, base, alpha=40)
    ground_shadow(c)
    return c


def draw_slime():
    base = hex2rgb("#5DADE2")
    c = enemy_canvas(base)
    dark = shade(base, -0.4)
    light = shade(base, 0.35)
    # corps gélatineux
    c.polygon([(120, 430), (112, 300), (150, 210), (210, 168), (302, 168), (362, 210),
               (400, 300), (392, 430), (340, 452), (256, 444), (172, 452)], fill=base + (245,))
    c.line([(120, 430), (112, 300), (150, 210), (210, 168), (302, 168), (362, 210),
            (400, 300), (392, 430), (340, 452), (256, 444), (172, 452), (120, 430)],
           fill=dark + (255,), width=7)
    # reflet brillant
    c.ellipse([150, 220, 226, 300], fill=light + (140,))
    c.ellipse([168, 236, 200, 272], fill=WHITE + (200,))
    # yeux kawaii
    eye(c, 208, 320, 26, 30, (40, 90, 160))
    eye(c, 304, 320, 26, 30, (40, 90, 160))
    blush(c, 168, 356, 18, 9)
    blush(c, 344, 356, 18, 9)
    smile(c, 256, 366, 22, 12)
    sparkles(c, base, 3)
    return c.img


def draw_gobelin():
    base = hex2rgb("#58D68D")
    c = enemy_canvas(base)
    dark = shade(base, -0.45)
    skin = base
    # oreilles pointues
    for sgn in (-1, 1):
        ex = 256 + sgn * 138
        c.polygon([(ex, 260), (ex + sgn * 66, 196), (ex + sgn * 18, 316)], fill=dark + (255,))
        c.polygon([(ex, 260), (ex + sgn * 66, 196), (ex + sgn * 18, 316)], outline=INK + (255,), width=5)
        c.polygon([(ex + sgn * 8, 262), (ex + sgn * 44, 216), (ex + sgn * 14, 296)], fill=(240, 160, 170) + (255,))
    # tête
    c.ellipse([126, 150, 386, 420], fill=skin + (255,))
    c.ellipse([126, 150, 386, 420], outline=INK + (255,), width=7)
    # mèches
    c.polygon([(150, 170), (256, 110), (362, 170), (320, 150), (256, 180), (192, 150)], fill=dark + (255,))
    # yeux jaunes méchants
    eye(c, 204, 262, 26, 28, (250, 210, 70))
    eye(c, 308, 262, 26, 28, (250, 210, 70))
    c.line([(176, 232), (232, 248)], fill=INK + (255,), width=8)
    c.line([(336, 232), (280, 248)], fill=INK + (255,), width=8)
    blush(c, 164, 306, 16, 8)
    blush(c, 348, 306, 16, 8)
    # grand sourire à crocs
    c.pieslice([206, 306, 306, 396], 15, 165, fill=(60, 30, 30) + (255,))
    c.arc([206, 306, 306, 396], 15, 165, fill=INK + (255,), width=6)
    for tx in (228, 284):
        c.polygon([(tx, 318), (tx + 14, 318), (tx + 7, 342)], fill=WHITE + (255,))
    sparkles(c, base, 3)
    return c.img


def draw_squelette():
    base = hex2rgb("#ECF0F1")
    c = enemy_canvas(base)
    dark = shade(base, -0.35)
    # mâchoire
    c.rounded_rectangle([176, 316, 336, 430], 22, fill=base + (255,), outline=INK + (255,), width=6)
    # crâne
    c.ellipse([136, 96, 376, 336], fill=base + (255,), outline=INK + (255,), width=7)
    # fissure
    c.line([(300, 110), (286, 140), (302, 168)], fill=dark + (255,), width=5)
    # orbites avec yeux lumineux
    c.ellipse([176, 190, 246, 262], fill=(30, 26, 40) + (255,))
    c.ellipse([266, 190, 336, 262], fill=(30, 26, 40) + (255,))
    c.ellipse([192, 206, 230, 244], fill=(255, 120, 90) + (255,))
    c.ellipse([282, 206, 320, 244], fill=(255, 120, 90) + (255,))
    c.ellipse([200, 214, 214, 228], fill=WHITE + (255,))
    c.ellipse([290, 214, 304, 228], fill=WHITE + (255,))
    c.polygon([(256, 272), (240, 306), (272, 306)], fill=(30, 26, 40) + (255,))
    # dents
    c.line([(176, 344), (336, 344)], fill=INK + (255,), width=5)
    for x in (206, 236, 266, 296):
        c.line([(x, 344), (x, 424)], fill=INK + (255,), width=4)
    c.line([(176, 384), (336, 384)], fill=INK + (255,), width=4)
    sparkles(c, (255, 150, 110), 3)
    return c.img


def draw_orc():
    base = hex2rgb("#7D6608")
    c = enemy_canvas(base)
    dark = shade(base, -0.4)
    skin = shade(base, 0.25)
    # défenses
    c.polygon([(150, 350), (150, 250), (196, 300)], fill=dark + (255,), outline=INK + (255,), width=4)
    c.polygon([(362, 350), (362, 250), (316, 300)], fill=dark + (255,), outline=INK + (255,), width=4)
    # tête
    c.ellipse([136, 160, 376, 440], fill=skin + (255,), outline=INK + (255,), width=7)
    # crinière noire
    c.polygon([(136, 200), (256, 108), (376, 200), (340, 168), (300, 200), (256, 168),
               (212, 200), (172, 168)], fill=(40, 32, 22) + (255,), outline=INK + (255,), width=5)
    # yeux féroces
    eye(c, 206, 266, 25, 26, (250, 220, 90))
    eye(c, 306, 266, 25, 26, (250, 220, 90))
    c.line([(172, 230), (238, 252)], fill=INK + (255,), width=10)
    c.line([(340, 230), (274, 252)], fill=INK + (255,), width=10)
    # nez
    c.polygon([(238, 300), (274, 300), (256, 330)], fill=dark + (255,), outline=INK + (255,), width=4)
    # bouche + crocs
    c.arc([216, 348, 296, 408], 15, 165, fill=INK + (255,), width=7)
    for tx in (230, 274):
        c.polygon([(tx, 352), (tx + 16, 352), (tx + 8, 378)], fill=(250, 246, 230) + (255,))
    sparkles(c, base, 3)
    return c.img


def draw_spectre():
    base = hex2rgb("#AF7AC5")
    c = enemy_canvas(base)
    dark = shade(base, -0.45)
    # corps fantôme ondulé
    pts = [(140, 440), (140, 280)]
    for i in range(8):
        a = 180 - i * 180 / 7
        pts.append((256 + 118 * math.cos(math.radians(a)), 280 - 150 * math.sin(math.radians(a))))
    pts.append((372, 440))
    for i in range(6):
        x0 = 372 - i * 38.7
        pts.append((x0 - 19, 472 if i % 2 == 0 else 444))
        pts.append((x0 - 38.7, 444))
    c.polygon(pts, fill=base + (225,))
    c.line(pts + [pts[0]], fill=dark + (255,), width=6)
    # reflet en croissant sur le bord gauche
    c.arc([150, 220, 230, 330], 90, 270, fill=shade(base, 0.45) + (200,), width=14)
    # yeux vides lumineux + bouche
    c.ellipse([188, 268, 244, 324], fill=(40, 24, 60) + (255,))
    c.ellipse([268, 268, 324, 324], fill=(40, 24, 60) + (255,))
    c.ellipse([198, 278, 224, 304], fill=(200, 160, 255) + (255,))
    c.ellipse([278, 278, 294, 304], fill=(200, 160, 255) + (255,))
    c.ellipse([238, 352, 274, 388], fill=(40, 24, 60) + (255,))
    sparkles(c, (220, 180, 255), 4)
    return c.img


def draw_golem():
    base = hex2rgb("#909497")
    c = enemy_canvas(base)
    dark = shade(base, -0.45)
    teal = (72, 201, 176)
    # bras
    c.rounded_rectangle([92, 250, 168, 440], 18, fill=shade(base, -0.2) + (255,), outline=INK + (255,), width=6)
    c.rounded_rectangle([344, 250, 420, 440], 18, fill=shade(base, -0.2) + (255,), outline=INK + (255,), width=6)
    # corps + tête
    c.rounded_rectangle([150, 220, 362, 452], 26, fill=base + (255,), outline=INK + (255,), width=7)
    c.rounded_rectangle([170, 96, 342, 236], 24, fill=base + (255,), outline=INK + (255,), width=7)
    # yeux lumineux
    c.ellipse([192, 138, 238, 180], fill=teal + (255,))
    c.ellipse([274, 138, 320, 180], fill=teal + (255,))
    c.ellipse([200, 146, 218, 162], fill=WHITE + (255,))
    c.ellipse([282, 146, 300, 162], fill=WHITE + (255,))
    # bouche grille
    c.line([(216, 196), (296, 196)], fill=dark + (255,), width=6)
    for x in (236, 256, 276):
        c.line([(x, 196), (x, 210)], fill=dark + (255,), width=4)
    # fissures
    c.line([(200, 260), (226, 300), (208, 350)], fill=dark + (255,), width=5)
    c.line([(306, 270), (288, 320), (312, 380)], fill=dark + (255,), width=5)
    c.line([(256, 400), (256, 440)], fill=dark + (255,), width=5)
    sparkles(c, teal, 3)
    return c.img


def draw_dragon():
    base = hex2rgb("#1C2833")
    c = enemy_canvas(base)
    dark = shade(base, -0.5)
    red = (231, 76, 60)
    # ailes
    for sgn in (-1, 1):
        x0 = 256 + sgn * 10
        pts = [(x0, 320), (x0 + sgn * 170, 140), (x0 + sgn * 210, 240), (x0 + sgn * 120, 250),
               (x0 + sgn * 160, 330), (x0 + sgn * 90, 330)]
        c.polygon(pts, fill=shade(base, 0.15) + (255,))
        c.line(pts + [pts[0]], fill=dark + (255,), width=6)
    # cornes
    for sgn in (-1, 1):
        hx = 256 + sgn * 62
        c.polygon([(hx, 130), (hx + sgn * 26, 36), (hx + sgn * 48, 142)], fill=(210, 214, 224) + (255,))
        c.polygon([(hx, 130), (hx + sgn * 26, 36), (hx + sgn * 48, 142)], outline=INK + (255,), width=5)
    # tête
    c.polygon([(150, 170), (256, 106), (362, 170), (392, 270), (336, 396), (176, 396), (120, 270)],
              fill=base + (255,))
    c.line([(150, 170), (256, 106), (362, 170), (392, 270), (336, 396), (176, 396), (120, 270), (150, 170)],
           fill=dark + (255,), width=7)
    # museau + crocs
    c.polygon([(216, 396), (256, 340), (296, 396), (276, 420), (256, 402), (236, 420)], fill=(8, 8, 14) + (255,))
    for tx in (232, 272):
        c.polygon([(tx, 372), (tx + 14, 366), (tx + 7, 392)], fill=WHITE + (255,))
    # yeux rouges
    c.ellipse([178, 208, 240, 268], fill=red + (255,))
    c.ellipse([272, 208, 334, 268], fill=red + (255,))
    c.ellipse([198, 228, 220, 250], fill=(20, 10, 10) + (255,))
    c.ellipse([292, 228, 314, 250], fill=(20, 10, 10) + (255,))
    c.ellipse([188, 216, 202, 230], fill=WHITE + (255,))
    c.ellipse([282, 216, 296, 230], fill=WHITE + (255,))
    c.line([(160, 190), (238, 214)], fill=dark + (255,), width=8)
    c.line([(352, 190), (274, 214)], fill=dark + (255,), width=8)
    # narines
    c.ellipse([234, 312, 250, 330], fill=dark + (255,))
    c.ellipse([262, 312, 278, 330], fill=dark + (255,))
    sparkles(c, red, 3)
    return c.img


ENEMIES = {
    "slime": draw_slime, "gobelin": draw_gobelin, "squelette": draw_squelette, "orc": draw_orc,
    "spectre": draw_spectre, "golem": draw_golem, "dragon_noir": draw_dragon,
}


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(FICHE_OUT, exist_ok=True)
    jobs = [(f"hero_{hid}", fn) for hid, fn in HEROES.items()]
    jobs += [(f"enemy_{eid}", fn) for eid, fn in ENEMIES.items()]
    for name, fn in jobs:
        big = fn().resize((S * R, S * R))  # rendu interne déjà en 2048
        thumb = big.resize((S, S), Image.LANCZOS)
        large = big.resize((1024, 1024), Image.LANCZOS)
        thumb.save(os.path.join(OUT, name + ".png"))
        large.save(os.path.join(FICHE_OUT, name + "_large.png"))
        print("genere " + name)


if __name__ == "__main__":
    main()
