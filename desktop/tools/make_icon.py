"""Ikona aplikacji desktop (1024 px): zaokrąglony kwadrat z miodowym gradientem, komórka plastra i pszczoła."""
import math
import sys
from PIL import Image, ImageDraw, ImageFilter

S = 1024
out = sys.argv[1:] or ["build/icon.png"]


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


bg = Image.new("RGB", (S, S))
px = bg.load()
c1, c2, c3 = (255, 211, 107), (246, 166, 35), (224, 123, 10)
for y in range(S):
    for x in range(S):
        t = (x + y) / (2 * S)
        px[x, y] = lerp(c1, c2, t / 0.55) if t < 0.55 else lerp(c2, c3, (t - 0.55) / 0.45)

mask = Image.new("L", (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle([40, 40, S - 40, S - 40], radius=220, fill=255)
icon = Image.new("RGBA", (S, S), (0, 0, 0, 0))
icon.paste(bg, (0, 0), mask)

# cień + komórka plastra
cx, cy, r = S / 2, S / 2 + 10, 330


def hexagon(cx, cy, r):
    return [(cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))) for a in range(-90, 270, 60)]


shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
ImageDraw.Draw(shadow).polygon(hexagon(cx, cy + 22, r), fill=(120, 60, 0, 90))
icon.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(18)))
d = ImageDraw.Draw(icon)
d.polygon(hexagon(cx, cy, r), fill=(255, 251, 242, 255))

# pszczoła (skala z ikony Androida: 108 → 1024)
k = S / 108.0
dark, wing, stripe = (43, 33, 24, 255), (220, 235, 250, 255), (246, 166, 35, 255)
X = lambda v: v * k
Y = lambda v: (v + 1) * k


def ell(x, y, rx, ry, **kw):
    d.ellipse([X(x - rx), Y(y - ry), X(x + rx), Y(y + ry)], **kw)


# skrzydła
for sgn in (-1, 1):
    pts = [(54 + sgn * 4, 51), (54 + sgn * 12, 49), (54 + sgn * 16, 42), (54 + sgn * 12, 40), (54 + sgn * 8.5, 38.5), (54 + sgn * 5, 44), (54 + sgn * 2.5, 49.5)]
    d.polygon([(X(a), Y(b)) for a, b in pts], fill=wing, outline=dark)
    d.line([(X(a), Y(b)) for a, b in pts + [pts[0]]], fill=dark, width=int(1.6 * k), joint="curve")
ell(54, 58, 7, 9.5, fill=dark)
for yy in (55, 61):
    half = 7 * math.sqrt(1 - ((yy - 58) / 9.5) ** 2) - 0.4
    d.line([(X(54 - half), Y(yy)), (X(54 + half), Y(yy))], fill=stripe, width=int(2.6 * k))
ell(54, 46.5, 3.5, 3.5, fill=dark)
for a, b, c, e in ((52.5, 43.5, 50, 39.5), (55.5, 43.5, 58, 39.5), (54, 67.5, 54, 70.5)):
    d.line([(X(a), Y(b)), (X(c), Y(e))], fill=dark, width=int(1.6 * k))

for p in out:
    icon.resize((1024, 1024) if "build" in p else (512, 512), Image.LANCZOS).save(p)
    print("zapisano", p)
