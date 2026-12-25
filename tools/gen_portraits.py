#!/usr/bin/env python3
"""Génère les portraits des héros (app/src/main/res/drawable/hero_<id>.png).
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

def main():
    os.makedirs(OUT, exist_ok=True)
    font_path = next((p for p in FONT_CANDIDATES if os.path.exists(p)), None)
    font = ImageFont.truetype(font_path, 280) if font_path else ImageFont.load_default()
    for hid, (letter, color) in HEROES.items():
        base = hex2rgb(color)
        light, dark = lerp(base, (255, 255, 255), 0.25), lerp(base, (0, 0, 0), 0.45)
        img = Image.new("RGB", (S, S))
        px = img.load()
        for y in range(S):
            c = lerp(light, dark, y / S)
            for x in range(S):
                px[x, y] = c
        d = ImageDraw.Draw(img)
        d.ellipse([26, 26, S - 26, S - 26], outline=(255, 255, 255), width=10)
        d.ellipse([46, 46, S - 46, S - 46], outline=lerp(base, (0, 0, 0), 0.3), width=4)
        d.ellipse([86, 86, S - 86, S - 86], fill=lerp(base, (255, 255, 255), 0.12))
        d.text((S / 2, S / 2 + 10), letter, font=font, fill=(255, 255, 255), anchor="mm")
        img.save(os.path.join(OUT, f"hero_{hid}.png"))
        print("genere", hid)

if __name__ == "__main__":
    main()
