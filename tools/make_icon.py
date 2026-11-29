"""Draws the Unlocked! icon: the Steam logo as Minecraft-style pixel art, over the golden
"rare achievement" glow on the dark Steam toast background.

The Steam logo paths are read from the local Steam install (steamui/sp.js, SteamLogo component).
Run from the repository root: python tools/make_icon.py
Writes src/main/resources/assets/unlocked/icon.png (256 px) and promo/icon_512.png.
"""
import math
import re
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SP_JS = Path(r"C:\Program Files (x86)\Steam\steamui\sp.js")
S = 1024          # work size, downsampled at the end
GRID = 32         # pixel-art resolution of the logo


def steam_logo_paths():
    text = SP_JS.read_text(encoding="utf-8", errors="ignore")
    name = re.search(r"SteamLogo:\(\)=>([A-Za-z_$][\w$]*)", text).group(1)
    start = text.index("function " + name + "(", text.index("SteamLogo:()=>"))
    body = text[start:text.index("function ", start + 10)]
    assert 'viewBox:"0 0 36 36"' in body
    return re.findall(r'd:"([^"]+)"', body)


def flatten(d, steps=32):
    """SVG path data (M L H V C Z) to closed polygons in viewBox units."""
    tokens = re.findall(r"[MLHVCZmlhvcz]|-?\d*\.?\d+(?:e-?\d+)?", d)
    polys, cur = [], []
    x = y = sx = sy = 0.0
    i, cmd = 0, "M"

    def num():
        nonlocal i
        v = float(tokens[i])
        i += 1
        return v

    while i < len(tokens):
        if tokens[i].isalpha():
            cmd = tokens[i]
            i += 1
        rel = cmd.islower()
        c = cmd.upper()
        ox, oy = (x, y) if rel else (0.0, 0.0)
        if c == "M":
            if cur:
                polys.append(cur)
            x, y = ox + num(), oy + num()
            sx, sy = x, y
            cur = [(x, y)]
            cmd = "l" if rel else "L"
        elif c == "L":
            x, y = ox + num(), oy + num()
            cur.append((x, y))
        elif c == "H":
            x = ox + num()
            cur.append((x, y))
        elif c == "V":
            y = oy + num()
            cur.append((x, y))
        elif c == "C":
            x1, y1, x2, y2 = ox + num(), oy + num(), ox + num(), oy + num()
            ex, ey = ox + num(), oy + num()
            for s in range(1, steps + 1):
                t = s / steps
                u = 1 - t
                cur.append((u ** 3 * x + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t ** 3 * ex,
                            u ** 3 * y + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t ** 3 * ey))
            x, y = ex, ey
        elif c == "Z":
            if cur:
                polys.append(cur)
            cur = []
            x, y = sx, sy
    if cur:
        polys.append(cur)
    return polys


def logo_coverage(res):
    """Logo rasterised at res x res over the 3..33 part of the viewBox (holes by XOR)."""
    hi = res * 16
    full = Image.new("1", (hi, hi), 0)
    scale = hi / 30.0
    for d in steam_logo_paths():
        layer = Image.new("1", (hi, hi), 0)
        for poly in flatten(d):
            sub = Image.new("1", (hi, hi), 0)
            ImageDraw.Draw(sub).polygon([((px - 3) * scale, (py - 3) * scale) for px, py in poly], fill=1)
            layer = ImageChops.logical_xor(layer, sub)
        full = ImageChops.logical_or(full, layer)
    small = full.convert("L").resize((res, res), Image.BOX)
    return [[small.getpixel((gx, gy)) / 255 for gx in range(res)] for gy in range(res)]


def pixel_logo(cell):
    """Pixel-art logo: light body, Steam-blue shading towards the bottom right, dark outline."""
    cov = logo_coverage(GRID)
    on = [[cov[y][x] >= 0.45 for x in range(GRID)] for y in range(GRID)]
    img = Image.new("RGBA", (int(cell * (GRID + 2)), int(cell * (GRID + 2))), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def block(gx, gy, col):
        x0, y0 = (gx + 1) * cell, (gy + 1) * cell
        d.rectangle((round(x0), round(y0), round(x0 + cell) - 1, round(y0 + cell) - 1), fill=col)

    def filled(x, y):
        return 0 <= x < GRID and 0 <= y < GRID and on[y][x]

    outline = (14, 20, 27, 255)
    for y in range(-1, GRID + 1):
        for x in range(-1, GRID + 1):
            if not filled(x, y) and any(filled(x + dx, y + dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                block(x, y, outline)
    for y in range(GRID):
        for x in range(GRID):
            if not on[y][x]:
                continue
            edge_br = not filled(x + 1, y + 1)
            t = (x + y) / (2 * GRID)
            if edge_br:
                col = (160, 184, 204, 255)        # soft shade on the lower right edge
            else:
                col = (255, 255, 255, 255) if t < 0.62 else (224, 233, 241, 255)
            block(x, y, col)
    return img


def background():
    img = Image.new("RGBA", (S, S))
    px = img.load()
    for y in range(S):
        for x in range(S):
            t = min(1.0, math.hypot(x / (1.4 * S), y / S))
            a, b = (44, 48, 58), (12, 17, 24)
            px[x, y] = tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)
    return img


def glow_layers(cx, cy):
    rays = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(rays)
    n = 14
    for i in range(n):
        a0 = i / n * 2 * math.pi
        w = 0.10 if i % 2 == 0 else 0.06
        r = S * 0.62
        d.polygon([(cx, cy), (cx + r * math.sin(a0 - w), cy - r * math.cos(a0 - w)),
                   (cx + r * math.sin(a0 + w), cy - r * math.cos(a0 + w))],
                  fill=(255, 190, 90, 105 if i % 2 == 0 else 60))
    rays = rays.filter(ImageFilter.GaussianBlur(S * 0.012))
    fade = Image.new("L", (S, S), 0)
    fp = fade.load()
    for y in range(S):
        for x in range(S):
            fp[x, y] = max(0, min(255, int(255 * (1 - math.hypot(x - cx, y - cy) / (S * 0.5)) * 1.6)))
    rays.putalpha(ImageChops.multiply(rays.getchannel("A"), fade))

    halo = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    r = S * 0.34
    ImageDraw.Draw(halo).ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 184, 78, 175))
    return rays, halo.filter(ImageFilter.GaussianBlur(S * 0.08))


def main():
    cx, cy = S / 2, S / 2
    img = background()
    rays, halo = glow_layers(cx, cy)
    img.alpha_composite(rays)
    img.alpha_composite(halo)

    cell = S * 0.56 / GRID
    logo = pixel_logo(cell)
    lx, ly = int(cx - logo.width / 2), int(cy - logo.height / 2)
    shadow = Image.new("RGBA", logo.size, (0, 0, 0, 0))
    shadow.putalpha(logo.getchannel("A").point(lambda a: 150 if a else 0))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(S * 0.012)), (lx, ly + int(S * 0.018)))
    img.alpha_composite(logo, (lx, ly))

    edge = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(edge).rounded_rectangle((4, 4, S - 5, S - 5), radius=int(S * 0.2), outline=(255, 255, 255, 28), width=6)
    img.alpha_composite(edge)
    shape = Image.new("L", (S, S), 0)
    ImageDraw.Draw(shape).rounded_rectangle((0, 0, S - 1, S - 1), radius=int(S * 0.2), fill=255)
    img.putalpha(shape)

    out = ROOT / "src/main/resources/assets/unlocked/icon.png"
    img.resize((256, 256), Image.LANCZOS).save(out, optimize=True)
    promo = ROOT / "promo/icon_512.png"
    img.resize((512, 512), Image.LANCZOS).save(promo, optimize=True)
    print("wrote", out, promo)


if __name__ == "__main__":
    main()
