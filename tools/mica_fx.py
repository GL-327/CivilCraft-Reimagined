"""Draws what happens to M.I.C.A's player over her: drops, flames, frost, bubbles, steam, smoke, wind and sparks.

The set fx has one part, fx, and a form for each effect with its frames wet@1, wet@2 ... The same tiles are drawn over her whatever
way she faces, so every effect is placed by her figure from the front and from either side, round her edges and at her feet, and
her face is left clear. They are drawn flat, cel-shaded like her: one or two tones and a thin darker edge.

A tile is 240 by 480 and a glyph may be no taller than 256 rows (see mica.band), so every effect keeps to a band of 256 rows of
its tile where it matters most: flames from her feet to her hips, drops from her eyes to below her hem, and so on (BANDS). What
would fall outside its band is not drawn.

    python tools/mica_fx.py --sheet out.png   every frame of every effect over her from the front and from the side
    python tools/mica_fx.py --gif out.gif     the effects playing over her
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)
import mica as m

S = 4                                   # the pictures are drawn this many times the size of a tile, then made smaller
BIG = (m.TILE[0] * S, m.TILE[1] * S)
FORMS = ('wet', 'fire', 'frost', 'bubbles', 'steam', 'smoke', 'wind', 'sparks')
FRAMES = {'wet': 4, 'fire': 4, 'frost': 2, 'bubbles': 4, 'steam': 4, 'smoke': 4, 'wind': 4, 'sparks': 4}
# The rows of the tile each effect may paint: 256 at most, on the steps of 16 that mica.band keeps.
BANDS = {'fire': (224, 480), 'wet': (64, 320), 'frost': (32, 288), 'bubbles': (0, 256), 'steam': (0, 256), 'smoke': (112, 368),
         'wind': (96, 352), 'sparks': (48, 304)}
FACE = (82, 44, 158, 104)               # her face from the front and from either side, in tile pixels: kept clear
EDGE = 1.1                              # the dark edge round a shape, in tile pixels


# ---------------------------------------------------------------- drawing

def rgb(*c):
    return np.array(c, np.float32)


class Canvas:
    """A picture four times the size of a tile, painted with flat shapes in tile pixels."""

    def __init__(self):
        self.img = Image.new('RGBA', BIG, (0, 0, 0, 0))

    def shape(self, outline, fill, edge=None, alpha=1.0, tones=(), width=EDGE, glints=()):
        """
        A flat shape: outline(pen, at) draws it white with pen, at() turning tile pixels into the pen's; it is filled with fill and
        edged with edge. tones are (draw, colour) drawn inside the edge over the fill, glints (draw, colour) over all of it.
        """
        box = [math.inf, math.inf, -math.inf, -math.inf]

        def probe(x, y):
            box[0], box[1], box[2], box[3] = min(box[0], x), min(box[1], y), max(box[2], x), max(box[3], y)
            return x * S, y * S

        outline(Recorder(), probe)
        if box[0] == math.inf:
            return
        pad = int(width * S) + 6
        x0, y0 = int(box[0] * S) - pad - 8, int(box[1] * S) - pad - 8
        x1, y1 = int(box[2] * S) + pad + 8, int(box[3] * S) + pad + 8
        if x1 <= 0 or y1 <= 0 or x0 >= BIG[0] or y0 >= BIG[1]:
            return
        size = (x1 - x0, y1 - y0)

        def at(x, y):
            return x * S - x0, y * S - y0

        def mask(draw):
            pic = Image.new('L', size, 0)
            draw(ImageDraw.Draw(pic), at)
            return pic

        whole = mask(outline)
        ring = int(round(width * S))
        inner = whole.filter(ImageFilter.MinFilter(2 * ring + 1)) if edge is not None and ring > 0 else whole
        a = np.asarray(whole, np.float32) / 255.0
        i = np.asarray(inner, np.float32) / 255.0
        col = np.zeros(size[::-1] + (3,), np.float32)
        col[:] = edge if edge is not None else fill
        col[i > 0.5] = fill
        for draw, colour in tones:
            t = (np.asarray(mask(draw), np.float32) / 255.0 > 0.5) & (i > 0.5)
            col[t] = colour
        for draw, colour in glints:
            g = np.asarray(mask(draw), np.float32) / 255.0 > 0.5
            col[g] = colour
            a = np.maximum(a, g.astype(np.float32))
        out = np.dstack([col, a * alpha])
        self.img.alpha_composite(Image.fromarray((np.clip(out, 0, 1) * 255).round().astype(np.uint8), 'RGBA'), (x0, y0))

    def layer(self, rows):
        """The picture at the size of one of her layers (480 by 960), with nothing outside the rows of the tile it may paint."""
        pm = np.asarray(self.img, np.float32) / 255.0
        pm[..., :3] *= pm[..., 3:]
        pic = Image.fromarray((pm * 255).round().astype(np.uint8), 'RGBA').resize((m.W, m.H), Image.LANCZOS)
        out = np.asarray(pic, np.float32) / 255.0
        out[..., :3] = np.where(out[..., 3:] > 0.004, out[..., :3] / np.maximum(out[..., 3:], 0.004), 0)
        high, low = rows
        out[:high * 2, :, 3] = 0
        out[low * 2:, :, 3] = 0
        return np.clip(out, 0, 1)


class Recorder:
    """A pen that draws nothing, to measure a shape before it is drawn."""

    def polygon(self, *a, **k):
        pass

    line = ellipse = polygon


def poly(points):
    return lambda pen, at: pen.polygon([at(x, y) for x, y in points], fill=255)


def ellipse(cx, cy, rx, ry):
    def draw(pen, at):
        (ax, ay), (bx, by) = at(cx - rx, cy - ry), at(cx + rx, cy + ry)
        pen.ellipse((ax, ay, bx, by), fill=255)
    return draw


def ring(cx, cy, r, w):
    def draw(pen, at):
        (ax, ay), (bx, by) = at(cx - r, cy - r), at(cx + r, cy + r)
        pen.ellipse((ax, ay, bx, by), outline=255, width=max(1, int(round(w * S))))
    return draw


def union(*draws):
    def draw(pen, at):
        for d in draws:
            d(pen, at)
    return draw


def line(points, w):
    def draw(pen, at):
        pen.line([at(x, y) for x, y in points], fill=255, width=max(1, int(round(w * S))), joint='curve')
        r = w / 2.0
        for x, y in (points[0], points[-1]):
            (ax, ay), (bx, by) = at(x - r, y - r), at(x + r, y + r)
            pen.ellipse((ax, ay, bx, by), fill=255)
    return draw


def tongue(bx, by, w, h, lean=0.0, bend=0.0, n=28):
    """A teardrop standing on (bx, by): round below, w wide, h tall, its tip carried lean to the side and its middle bend."""
    r = w / 2.0
    cy = by - r
    rise = max(h - r, 1.0)
    right, left = [], []
    for k in range(n + 1):
        u = k / n
        y = cy - rise * u
        cx = bx + lean * u * u + bend * math.sin(math.pi * u)
        hw = r * (1 - u) ** 1.25 * (1 + 0.18 * math.sin(math.pi * u))
        right.append((cx + hw, y))
        left.append((cx - hw, y))
    bottom = [(bx + r * math.cos(a), cy + r * math.sin(a)) for a in np.linspace(math.pi, 0, n // 2 + 1)]
    return right + left[::-1] + bottom


def star(cx, cy, r, inner=0.26, points=4, turn=0.0):
    out = []
    for k in range(points * 2):
        a = turn + math.pi * k / points - math.pi / 2
        rr = r if k % 2 == 0 else r * inner
        out.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return out


def phase(f, n, offset):
    return (f / float(n) + offset) % 1.0


def wave(f, n, offset):
    return math.sin(2 * math.pi * (f / float(n) + offset))


# ---------------------------------------------------------------- the effects

FIRE_EDGE, FIRE_OUT, FIRE_MID, FIRE_CORE = rgb(0.55, 0.09, 0.04), rgb(0.96, 0.40, 0.09), rgb(1.0, 0.68, 0.15), rgb(1.0, 0.93, 0.56)

# Flames: where they stand, how wide and tall, which way they lean, and where in their flicker they start.
FLAMES = [
    # a bed of low tongues round her feet
    (82, 479, 22, 44, -5, 0.00), (96, 480, 22, 34, 4, 0.40), (110, 480, 20, 50, -3, 0.70), (124, 480, 20, 30, 3, 0.15),
    (138, 480, 22, 48, 4, 0.55), (152, 480, 22, 36, -3, 0.85), (166, 479, 22, 46, 5, 0.30),
    # up her sides, tall
    (66, 479, 32, 128, -10, 0.25), (176, 479, 32, 140, 10, 0.70), (48, 479, 22, 76, -12, 0.55), (194, 479, 22, 82, 12, 0.05),
]
# Bits of flame torn off the tips: where they leave, and when.
EMBERS = [(68, 350, 0.0), (176, 336, 0.5), (100, 430, 0.25), (142, 424, 0.75), (50, 400, 0.4), (192, 392, 0.9)]


def fire(f, n):
    c = Canvas()
    tongues = [[], [], []]
    for bx, by, w, h, lean, off in FLAMES:
        hh = h * (1 + 0.20 * wave(f, n, off))
        ww = w * (1 + 0.07 * wave(f, n, off + 0.4))
        sway = lean + 0.10 * h * wave(f, n, off + 0.25)
        bend = 0.05 * h * wave(f, n, off + 0.5)
        for k, (sw, sh) in enumerate(((1.0, 1.0), (0.62, 0.68), (0.30, 0.38))):
            if k == 2 and h < 40:
                continue
            tongues[k].append(poly(tongue(bx + 0.08 * sway * k, by - 1, ww * sw, max(hh * sh, ww * sw * 1.2), sway * sh, bend * sh)))
    c.shape(union(*tongues[0]), FIRE_OUT, FIRE_EDGE)
    c.shape(union(*tongues[1]), FIRE_MID)
    c.shape(union(*tongues[2]), FIRE_CORE)
    for bx, by, off in EMBERS:
        p = phase(f, n, off)
        y = by - 60 * p
        x = bx + 6 * math.sin(2 * math.pi * p)
        size = 9 * (1 - p) + 3
        if y - size * 2 > BANDS['fire'][0] + 4:
            pts = tongue(x, y, size, size * 1.9, 3 * math.sin(2 * math.pi * p))
            inner = tongue(x, y - size * 0.15, size * 0.5, size * 1.0, 1.5 * math.sin(2 * math.pi * p))
            c.shape(poly(pts), FIRE_OUT, FIRE_EDGE, tones=[(poly(inner), FIRE_MID)])
    return c


WATER_EDGE, WATER, WATER_DARK, WHITE = rgb(0.20, 0.40, 0.68), rgb(0.70, 0.87, 0.99), rgb(0.48, 0.70, 0.94), rgb(1.0, 1.0, 1.0)


def drop(c, x, y, r, stretch=1.0, alpha=0.95):
    """A bead of water whose bottom is at (x, y): round below and drawn up to a point when it runs or falls."""
    pts = tongue(x, y, 2 * r, 2 * r * stretch + r * 0.6)
    shade = ellipse(x + r * 0.55, y - r * 0.45, r * 0.7, r * 0.75)
    light = ellipse(x - r * 0.32, y - r * 1.0, r * 0.30, r * 0.40)
    c.shape(poly(pts), WATER, WATER_EDGE, alpha, tones=[(shade, WATER_DARK)], glints=[(light, WHITE)])


# Drips: where a drop gathers (the ends of her hair, her hem, her fingers), and when it starts.
DRIPS = [(58, 244, 0.00), (183, 238, 0.50), (76, 278, 0.25), (110, 282, 0.75), (146, 282, 0.10), (172, 278, 0.60), (48, 290, 0.85),
         (196, 288, 0.35)]
# Drops running down her hair and over her: where they start, how far they run, and when.
RUNS = [(64, 118, 56, 0.15), (176, 112, 60, 0.65), (92, 152, 40, 0.40), (150, 150, 40, 0.90), (58, 186, 40, 0.55), (184, 180, 40, 0.05),
        (120, 214, 30, 0.30)]


def wet(f, n):
    c = Canvas()
    for x, y, run, off in RUNS:
        p = phase(f, n, off)
        r = 3.4 + 0.8 * math.sin(math.pi * p)
        at = y + run * p
        trail = min(run * p, 14)
        if trail > 4:
            c.shape(line([(x, at - trail - r), (x, at - r * 1.5)], 1.8), WATER, None, 0.55)
        drop(c, x, at, r, 1.4)
    for x, y, off in DRIPS:
        p = phase(f, n, off)
        if p < 0.5:                                         # it gathers, hanging
            r = 2.4 + 2.4 * (p / 0.5)
            drop(c, x, y + r * 1.7, r, 1.0)
        else:                                               # it falls
            t = (p - 0.5) / 0.5
            fall = 12 + 30 * t + 20 * t * t
            drop(c, x, y + 10 + fall, 4.4, 1.6 + 0.8 * t)
            drop(c, x, y + 3.8, 2.0, 1.0)                   # what is left of it
    return c


ICE_EDGE, ICE, ICE_DARK, ICE_LIGHT = rgb(0.38, 0.56, 0.82), rgb(0.90, 0.96, 1.0), rgb(0.72, 0.85, 0.98), rgb(1.0, 1.0, 1.0)


def crystal(c, cx, cy, r, turn=0.0):
    """A six-pointed ice crystal: six arms, each with a pair of short branches, and a solid heart."""
    strokes = []
    for k in range(6):
        a = turn + math.pi * k / 3
        strokes.append(line([(cx, cy), (cx + r * math.cos(a), cy + r * math.sin(a))], max(2.0, r * 0.22)))
        bx, by = cx + r * 0.58 * math.cos(a), cy + r * 0.58 * math.sin(a)
        for side in (-1, 1):
            b = a + side * math.pi / 3
            strokes.append(line([(bx, by), (bx + r * 0.3 * math.cos(b), by + r * 0.3 * math.sin(b))], max(1.7, r * 0.17)))
    heart = poly(star(cx, cy, r * 0.36, 0.8, 6, turn + math.pi / 6))
    c.shape(union(*strokes, heart), ICE, ICE_EDGE, width=0.85, tones=[(poly(star(cx, cy, r * 0.18, 0.8, 6, turn + math.pi / 6)), ICE_DARK)])


def crust(c, x0, x1, y_at, thick, seed):
    """Rime along a line: a band of ice with a lumpy top and icicles hanging from it, pale with a darker underside and a darker edge."""
    rng = np.random.RandomState(seed)
    top, bottom = [], []
    k = int((x1 - x0) / 2.5)
    for j in range(k + 1):
        x = x0 + (x1 - x0) * j / k
        end = min(1.0, min(j, k - j) / 3.0)
        top.append((x, y_at(x) - thick * (0.6 + 0.5 * abs(math.sin(j * 1.7 + seed))) * (0.4 + 0.6 * end)))
    j = k
    x = x1
    while x > x0:
        step = rng.uniform(5.5, 8.5)
        w = min(step * 0.4, 3.0)
        ln = rng.uniform(4.0, 11.0) if rng.rand() < 0.7 else 1.0
        y = y_at(x) + thick * 0.55
        bottom += [(x, y), (x - step / 2.0 + w, y), (x - step / 2.0, y + ln), (x - step / 2.0 - w, y)]
        x -= step
    bottom.append((x0, y_at(x0) + thick * 0.4))
    c.shape(poly(top + bottom), ICE, ICE_EDGE, tones=[(poly([(x0, y_at(x0) + thick * 0.1)] + [(x, y_at(x) + thick * 0.1) for x in np.linspace(x0, x1, k + 1)] + [(x1, y_at(x1) + 30), (x0, y_at(x0) + 30)]), ICE_DARK)], width=0.95)


def hem_line(x):
    return 266.0 + 0.0009 * (x - 120) ** 2


# Crystals round her hair and shoulders, and by her hem: where, how big, how turned.
CRYSTALS = [(62, 76, 12, 0.2), (180, 84, 11, 0.0), (38, 170, 10, 0.4), (204, 164, 11, 0.1), (48, 236, 8, 0.3), (194, 232, 8, 0.5),
            (84, 126, 6, 0.15), (158, 128, 6, 0.35), (98, 36, 7, 0.25), (144, 40, 6, 0.05)]


def frost(f, n):
    c = Canvas()
    crust(c, 62, 180, hem_line, 3.4, 2)
    hem = [(x, hem_line(x)) for x in range(62, 182, 7)]
    for cx, cy, r, turn in CRYSTALS:
        crystal(c, cx, cy, r, turn + 0.1 * f)
    # glints that move from crystal to crystal and along the rime
    for k, (cx, cy, r, turn) in enumerate(CRYSTALS):
        if k % n == f and r > 7:
            c.shape(poly(star(cx + r * 0.8, cy - r * 0.8, r * 0.7, 0.22)), WHITE, ICE_EDGE, width=0.7)
    for k, (x, y) in enumerate(hem[2::4]):
        if k % n == f:
            c.shape(poly(star(x, y - 3, 5.0, 0.22)), WHITE, ICE_EDGE, width=0.7)
    return c


BUBBLE_EDGE, BUBBLE, BUBBLE_IN = rgb(0.26, 0.50, 0.80), rgb(0.80, 0.94, 1.0), rgb(0.62, 0.84, 1.0)

# Bubbles: where they rise from, how big they are, how far they rise in a loop, and when.
BUBBLES = [(44, 250, 12.0, 120, 0.00), (64, 206, 8.0, 110, 0.40), (34, 150, 7.0, 100, 0.70), (198, 246, 11.0, 120, 0.25),
           (180, 200, 7.5, 110, 0.60), (208, 140, 9.0, 110, 0.85), (68, 104, 9.0, 110, 0.15), (174, 96, 8.0, 110, 0.55),
           (98, 246, 6.0, 60, 0.80), (144, 242, 6.5, 60, 0.30), (52, 62, 6.5, 80, 0.45), (192, 58, 6.0, 80, 0.95)]


def bubble(c, x, y, r, alpha=1.0):
    width = max(1.3, r * 0.2)
    glint = ellipse(x - r * 0.42, y - r * 0.45, max(1.2, r * 0.26), max(1.0, r * 0.2))
    dot = ellipse(x + r * 0.45, y + r * 0.42, max(0.8, r * 0.1), max(0.8, r * 0.1))
    c.shape(ellipse(x, y, r, r), BUBBLE_IN, None, 0.22 * alpha)
    c.shape(ring(x, y, r, width), BUBBLE, BUBBLE_EDGE, alpha, width=0.6, glints=[(glint, WHITE), (dot, WHITE)])


def bubbles(f, n):
    c = Canvas()
    for x, y, r, rise, off in BUBBLES:
        p = phase(f, n, off)
        yy = y - rise * p
        xx = x + 4 * math.sin(2 * math.pi * (p * 1.5 + off))
        rr = r * (0.7 + 0.45 * p)
        if yy - rr > BANDS['bubbles'][0] + 2 and not inside_face(xx, yy, rr):
            bubble(c, xx, yy, rr)
    return c


def inside_face(x, y, r):
    return FACE[0] - r < x < FACE[2] + r and FACE[1] - r < y < FACE[3] + r


STEAM_EDGE, STEAM, STEAM_SHADE = rgb(0.66, 0.73, 0.85), rgb(1.0, 1.0, 1.0), rgb(0.86, 0.91, 0.98)
SMOKE_EDGE, SMOKE, SMOKE_SHADE, SOOT = rgb(0.30, 0.30, 0.34), rgb(0.62, 0.62, 0.66), rgb(0.51, 0.51, 0.56), rgb(0.12, 0.11, 0.12)


def puff(c, x, y, r, fill, edge, shade, alpha, seed):
    """A soft cloud: a broad round base with three round bumps on it, and a second tone along its underside."""
    rng = np.random.RandomState(seed)
    side = 1 if seed % 2 else -1
    base = ellipse(x, y + r * 0.3, r * 1.15, r * 0.52)
    bumps = [ellipse(x - side * r * 0.55, y + r * 0.02, r * 0.52, r * 0.5), ellipse(x + side * r * 0.05, y - r * 0.28, r * 0.68, r * 0.64),
             ellipse(x + side * r * 0.62, y + r * 0.08, r * 0.46, r * 0.44)]
    under = ellipse(x + side * r * 0.15, y + r * 0.78 + rng.uniform(0, r * 0.05), r * 1.25, r * 0.45)
    c.shape(union(base, *bumps), fill, edge, alpha, tones=[(under, shade)], width=1.0)


# Puffs: where they leave her, how big they start, how far they rise in a loop, which way they drift, and when.
STEAM_PUFFS = [(76, 132, 21, 96, -38, 0.00), (164, 132, 21, 96, 38, 0.50), (44, 226, 19, 116, -10, 0.25), (196, 222, 19, 116, 10, 0.75)]
SMOKE_PUFFS = [(60, 290, 22, 130, -18, 0.00), (180, 286, 22, 130, 18, 0.50), (74, 346, 19, 150, -28, 0.25), (168, 342, 19, 150, 28, 0.75)]
SPECKS = [(56, 310, 0.00), (184, 300, 0.33), (72, 350, 0.66), (168, 356, 0.15), (44, 330, 0.50), (196, 320, 0.80), (64, 260, 0.40),
          (178, 256, 0.90), (34, 280, 0.20), (206, 276, 0.70)]


def rising(c, puffs, n, f, band, fill, edge, shade, most, fade):
    top = band[0]
    for k, (x, y, r, rise, drift, off) in enumerate(puffs):
        p = phase(f, n, off)
        yy = y - rise * p
        xx = x + drift * p
        rr = r * (0.65 + 0.75 * p)
        alpha = most * (1 - fade * p)
        if yy - rr > top + 2 and not inside_face(xx, yy, rr):
            if p < 0.7:
                puff(c, xx, yy, rr, fill, edge, shade, alpha, k)
            else:                                           # it comes apart as it thins
                for j, (dx, dy, share) in enumerate(((-0.75, 0.25, 0.5), (0.55, -0.45, 0.58), (0.75, 0.5, 0.36))):
                    puff(c, xx + dx * rr, yy + dy * rr, rr * share, fill, edge, shade, alpha, k + j)


def steam(f, n):
    c = Canvas()
    rising(c, STEAM_PUFFS, n, f, BANDS['steam'], STEAM, STEAM_EDGE, STEAM_SHADE, 0.97, 0.25)
    return c


def smoke(f, n):
    c = Canvas()
    for x, y, off in SPECKS:
        p = phase(f, n, off)
        yy = y - 100 * p
        xx = x + 6 * math.sin(2 * math.pi * (p + off))
        if yy > BANDS['smoke'][0] + 6:
            r = 2.2 if (x + y) % 3 else 2.9
            a = 2 * math.pi * (off + p)
            c.shape(union(ellipse(xx, yy, r, r * 0.8), ellipse(xx + r * 0.7 * math.cos(a), yy + r * 0.7 * math.sin(a), r * 0.6, r * 0.6)), SOOT,
                    None, 1 - p * 0.4)
    rising(c, SMOKE_PUFFS, n, f, BANDS['smoke'], SMOKE, SMOKE_EDGE, SMOKE_SHADE, 0.88, 0.35)
    return c


AIR_EDGE, AIR, LEAF_EDGE, LEAF, LEAF_DARK = rgb(0.50, 0.68, 0.86), rgb(0.94, 0.98, 1.0), rgb(0.16, 0.32, 0.10), rgb(0.52, 0.76, 0.30), rgb(0.36, 0.58, 0.22)

# Streaks of air: the row they cross at, how long they are, how far they curl, and when.
STREAKS = [(136, 140, -14, 0.00), (230, 160, 12, 0.35), (322, 130, -10, 0.70)]


def streak(c, x, y, length, curl, thick, alpha):
    """A long stroke of air, thickest near its front and tapering to a fine tail that curls."""
    top, bottom = [], []
    k = 40
    for j in range(k + 1):
        u = j / float(k)
        px = x - length * u
        py = y + curl * (u ** 2) * (1 - 0.3 * u)
        w = thick * math.sqrt(min(1.0, u / 0.06)) * (1 - u) ** 1.3 + 0.4
        top.append((px, py - w / 2))
        bottom.append((px, py + w / 2))
    c.shape(poly(top + bottom[::-1]), AIR, AIR_EDGE, alpha, width=0.7)


def leaf(c, x, y, r, turn):
    ca, sa = math.cos(turn), math.sin(turn)

    def at(px, py):
        return x + px * ca - py * sa, y + px * sa + py * ca

    k = 20
    upper = [at(-r + 2 * r * j / k, -r * 0.5 * math.sin(math.pi * j / k) ** 0.8) for j in range(k + 1)]
    lower = [at(-r + 2 * r * j / k, r * 0.44 * math.sin(math.pi * j / k) ** 0.8) for j in range(k + 1)]
    rib = line([at(-r * 1.35, r * 0.15), at(r * 0.7, 0)], 1.0)
    c.shape(union(poly(upper + lower[::-1]), line([at(-r * 1.35, r * 0.15), at(-r, 0)], 1.4)), LEAF, LEAF_EDGE,
            tones=[(poly(lower + [at(r, 0), at(-r, 0)]), LEAF_DARK)], glints=[(rib, LEAF_EDGE)], width=0.9)


def wind(f, n):
    c = Canvas()
    for y, length, curl, off in STREAKS:
        p = phase(f, n, off)
        x = -20 + p * (m.TILE[0] + length + 40)
        streak(c, x, y, length, curl, 10.0, 0.92)
        streak(c, x - 34, y + 13, length * 0.6, curl * 0.5, 6.0, 0.85)
    for start, y, size, off in ((-14, 262, 11, 0.0), (-14, 184, 9.5, 0.5)):
        p = phase(f, n, off)
        x = start + p * 264
        yy = y + 16 * math.sin(2 * math.pi * p) - 12 * p
        if 8 < x < m.TILE[0] - 8:
            leaf(c, x, yy, size, 2 * math.pi * p * 1.25 + 0.4)
    return c


SPARK_EDGE, SPARK, SPARK_CORE = rgb(0.84, 0.46, 0.05), rgb(1.0, 0.88, 0.30), rgb(1.0, 1.0, 0.90)

# Sparks: where they are, how big at their brightest, and when they light.
SPARKS = [(56, 70, 15, 0.00), (186, 80, 14, 0.50), (36, 150, 12, 0.25), (206, 140, 15, 0.75), (64, 216, 13, 0.60), (178, 222, 12, 0.10),
          (34, 264, 13, 0.40), (208, 260, 12, 0.90), (102, 284, 10, 0.80), (144, 288, 11, 0.30), (90, 128, 9, 0.45), (154, 124, 9, 0.95)]


def sparks(f, n):
    c = Canvas()
    for k, (x, y, r, off) in enumerate(SPARKS):
        p = phase(f, n, off)
        size = (0.0, 0.5, 1.0, 0.4)[int(round(p * 4)) % 4]
        if size == 0:
            continue
        rr = r * size
        c.shape(poly(star(x, y, rr, 0.22)), SPARK, SPARK_EDGE, tones=[(poly(star(x, y, rr * 0.55, 0.3)), SPARK_CORE)], width=0.8)
        if size == 1.0:
            c.shape(poly(star(x + rr * 0.8, y - rr * 0.75, rr * 0.35, 0.3)), SPARK_CORE, SPARK_EDGE, width=0.6)
    return c


DRAW = {'wet': wet, 'fire': fire, 'frost': frost, 'bubbles': bubbles, 'steam': steam, 'smoke': smoke, 'wind': wind, 'sparks': sparks}


# ---------------------------------------------------------------- the set

def layers():
    """Every frame of every effect as a layer of her size (480 by 960): ('fx', 'wet@1') to the picture."""
    out = {}
    for form in FORMS:
        n = FRAMES[form]
        for f in range(n):
            out[('fx', '%s@%d' % (form, f + 1))] = DRAW[form](f, n).layer(BANDS[form])
    return out


def sets():
    """The tiles of the set fx: {('fx', 'wet@1'): tile, ...}, each with nothing outside its band, which made smaller may spill over."""
    out = {}
    for key, tile in m.tiles(layers()).items():
        high, low = BANDS[key[1].split('@')[0]]
        pic = np.asarray(tile).copy()
        pic[:high] = 0
        pic[low:] = 0
        out[key] = Image.fromarray(pic, 'RGBA')
    return out


def check(tiles):
    """Every tile keeps to its band, so that no part of it is left out of its glyph, and her face is clear."""
    for (part, form), tile in sorted(tiles.items()):
        box = tile.getbbox()
        if box is None:
            raise ValueError('fx %s is empty' % form)
        high, low = m.band(part, tile, m.TILE[1] // 120, 55, m.LIFTS)
        if box[1] < high or low - high > m.MOST:
            raise ValueError('fx %s paints rows %d to %d: its glyph keeps %d to %d' % (form, box[1], box[3], high, low))
        face = np.asarray(tile.crop(FACE))[..., 3]
        if (face > 40).sum() > 12:
            print('fx %s: %d pixels over her face' % (form, int((face > 40).sum())))
    if len(tiles) > 256:
        raise ValueError('fx has %d tiles: a set holds 256' % len(tiles))
    return len(tiles)


def export():
    """Writes the font mica_fx; returns its entry for mica_stage.json."""
    tiles = sets()
    check(tiles)
    meta = m.write_set('mica_fx', tiles, ('fx',), m.TILE, 120, 55, m.LIFTS, banded=True)
    meta['tint'] = {}
    meta['group'] = {'fx': 'lower'}
    return {'fx': meta}


# ---------------------------------------------------------------- to look at

GROUND = (30, 32, 42, 255)


def figures():
    """Her standing, from the front and from the side (facing left), as the game stacks her."""
    import mica_side
    parts = m.layers()
    body = m.tiles(parts)
    rest = {'legs': 'thigh_highs', 'bottom': 'skirt', 'top': 'blouse/side', 'bust': 'blouse', 'arm': 'blouse/side', 'head': 'blush',
            'eyes': 'half', 'iris': 'half', 'glint': 'half', 'mouth': 'smug', 'brows': 'neutral'}
    front = m.dressed(body, rest, {'hair': mica_side.LILAC, 'eyes': mica_side.PINK}, m.ORDER)
    made, _ = mica_side.sets()
    side = mica_side.figure(made['left'], dict(mica_side.REST))
    return front, side


def over_her(figure, tile):
    out = Image.new('RGBA', m.TILE, GROUND)
    out.alpha_composite(figure)
    out.alpha_composite(tile)
    return out


def sheet(path, tiles=None, front=None, side=None):
    if tiles is None:
        tiles = sets()
    if front is None:
        front, side = figures()
    wide = max(FRAMES.values())
    out = Image.new('RGBA', (20 + (2 * wide) * 250 + 20, len(FORMS) * 510 + 10), (20, 21, 28, 255))
    pen = ImageDraw.Draw(out)
    for j, form in enumerate(FORMS):
        y = 10 + j * 510
        pen.text((10, y), form, fill=(220, 220, 230, 255))
        for k, figure in enumerate((front, side)):
            for f in range(FRAMES[form]):
                x = 10 + (k * wide + f) * 250 + (20 if k else 0)
                out.alpha_composite(over_her(figure, tiles[('fx', '%s@%d' % (form, f + 1))]), (x, y + 18))
    out.convert('RGB').save(path)
    print('wrote', path)


def gif(path, tiles=None, front=None, side=None, ms=150):
    if tiles is None:
        tiles = sets()
    if front is None:
        front, side = figures()
    frames = []
    for i in range(4):
        out = Image.new('RGBA', (len(FORMS) * 245 + 5, 2 * 485 + 5), (20, 21, 28, 255))
        for j, form in enumerate(FORMS):
            tile = tiles[('fx', '%s@%d' % (form, i % FRAMES[form] + 1))]
            for k, figure in enumerate((front, side)):
                out.alpha_composite(over_her(figure, tile), (5 + j * 245, 5 + k * 485))
        frames.append(out.convert('RGB').convert('P', palette=Image.ADAPTIVE, colors=255))
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=ms, loop=0)
    print('wrote', path, len(frames), 'pictures')


if __name__ == '__main__':
    if len(sys.argv) >= 3 and sys.argv[1] == '--sheet':
        sheet(sys.argv[2])
    elif len(sys.argv) >= 3 and sys.argv[1] == '--gif':
        gif(sys.argv[2])
    else:
        print(__doc__)
