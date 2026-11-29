"""Draws the Unlocked! logo: a pixel-art trophy with the golden "rare achievement" glow on the
dark Steam toast background. Original artwork (no Steam logo).

Run from the repository root: python tools/make_icon.py
Writes src/main/resources/assets/unlocked/icon.png (256 px) and promo/icon_512.png.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
S = 1024  # work at 2x, downsample at the end

# 16 x 16 trophy. . = empty, o = outline, d = dark gold, m = gold, l = light gold, w = shine
TROPHY = [
    "................",
    "..oooooooooooo..",
    ".oollllllllmmdo.",
    "oo.olwllllmmdo.oo",
    "o..olwllllmmdo..o",
    "o..olllllmmmdo..o",
    "oo.olllllmmmdo.oo",
    ".oooolllmmmddoooo.",
    "....ooommmddoo....",
    "......oommdoo.....",
    ".......omdo.......",
    ".......omdo.......",
    ".....oommddoo.....",
    "....olllmmmddo....",
    "....oooooooooo....",
    "................",
]
COLORS = {
    "o": (74, 42, 10, 255),
    "d": (181, 112, 31, 255),
    "m": (255, 184, 78, 255),
    "l": (255, 222, 138, 255),
    "w": (255, 250, 228, 255),
}


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def background():
    img = Image.new("RGBA", (S, S))
    px = img.load()
    # Steam toast: radial-gradient(155% 100% at 0% 0%, #23262E, #0e141b), a bit lighter for an icon
    for y in range(S):
        for x in range(S):
            t = min(1.0, math.hypot(x / (1.4 * S), y / S))
            px[x, y] = lerp((44, 48, 58, 255), (12, 17, 24, 255), t)
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, S - 1, S - 1), radius=int(S * 0.2), fill=255)
    img.putalpha(mask)
    return img, mask


def rays():
    """The rare-achievement conic glow, as soft golden rays around the centre."""
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = S / 2, S * 0.47
    n = 14
    for i in range(n):
        a0 = (i / n) * 2 * math.pi
        width = 0.10 if i % 2 == 0 else 0.06
        r = S * 0.62
        pts = [(cx, cy),
               (cx + r * math.sin(a0 - width), cy - r * math.cos(a0 - width)),
               (cx + r * math.sin(a0 + width), cy - r * math.cos(a0 + width))]
        d.polygon(pts, fill=(255, 184, 78, 70 if i % 2 == 0 else 40))
    layer = layer.filter(ImageFilter.GaussianBlur(S * 0.012))
    # fade the rays out towards the edges
    fade = Image.new("L", (S, S), 0)
    fp = fade.load()
    for y in range(S):
        for x in range(S):
            dist = math.hypot(x - cx, y - cy) / (S * 0.5)
            fp[x, y] = max(0, min(255, int(255 * (1 - dist) * 1.6)))
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", (S, S), 0), fade))
    return layer


def glow():
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    r = S * 0.25
    cx, cy = S / 2, S * 0.47
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 184, 78, 120))
    return layer.filter(ImageFilter.GaussianBlur(S * 0.09))


def trophy():
    cell = S * 0.6 / 16
    size = int(cell * 18)
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    width = max(len(row) for row in TROPHY)
    ox = (S - cell * width) / 2
    oy = S * 0.47 - cell * 8
    for gy, row in enumerate(TROPHY):
        for gx, ch in enumerate(row):
            if ch in COLORS:
                x0 = ox + gx * cell
                y0 = oy + gy * cell
                d.rectangle((round(x0), round(y0), round(x0 + cell) - 1, round(y0 + cell) - 1), fill=COLORS[ch])
    # drop shadow
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow.putalpha(layer.getchannel("A").point(lambda a: 150 if a else 0))
    shadow = shadow.transform((S, S), Image.AFFINE, (1, 0, 0, 0, 1, -int(S * 0.02)))
    shadow = shadow.filter(ImageFilter.GaussianBlur(S * 0.015))
    return shadow, layer


def main():
    img, mask = background()
    img.alpha_composite(rays())
    img.alpha_composite(glow())
    shadow, tro = trophy()
    img.alpha_composite(shadow)
    img.alpha_composite(tro)
    # thin inner border like the Steam panels
    border = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(border).rounded_rectangle((4, 4, S - 5, S - 5), radius=int(S * 0.2), outline=(255, 255, 255, 28), width=6)
    img.alpha_composite(border)
    img.putalpha(Image.composite(img.getchannel("A"), Image.new("L", (S, S), 0), mask))

    out = ROOT / "src/main/resources/assets/unlocked/icon.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.resize((256, 256), Image.LANCZOS).save(out, optimize=True)
    promo = ROOT / "promo/icon_512.png"
    promo.parent.mkdir(parents=True, exist_ok=True)
    img.resize((512, 512), Image.LANCZOS).save(promo, optimize=True)
    print("wrote", out, promo)


if __name__ == "__main__":
    main()
