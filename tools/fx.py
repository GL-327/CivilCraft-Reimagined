"""Writes the VFX sprite layer: textures, models and item definitions under assets/civilcraft.

    python tools/fx.py            writes everything
    python tools/fx.py --sheet F  also writes a contact sheet PNG to F (not part of the pack)

Sprites are pixel art at their real size: 8 or 16 pixels a side, 32 for big rings, circles and slashes. They are white and grey
so the stack colour tints them, in five tones lit from the upper left. A pixel is solid or clear, apart from three fixed glow
steps. The client puts a sprite with any glow pixel on its blended sheet and the rest on its cutout sheet. Shapes are energy,
matter and geometry: sparks, shards, embers, runes, rings, arcs, cracks and motes. Nothing is random, so every run writes the
same bytes. Files the script no longer makes are removed.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/civilcraft'
TEX = ROOT / 'textures/item/fx'
MOD = ROOT / 'models/item/fx'
ITM = ROOT / 'items/fx'
TAU = 2 * math.pi

# Code -> (grey, alpha). 1 to 5 are solid tones from shadow to highlight. a, b and c are the glow steps.
CODES = {'1': (104, 255), '2': (148, 255), '3': (190, 255), '4': (226, 255), '5': (255, 255),
         'a': (255, 176), 'b': (255, 104), 'c': (255, 48)}
_L = np.array([-0.5, -0.6, 0.62])
LIGHT = _L / np.linalg.norm(_L)

SPRITES = {}   # name -> (function, size, frames)


def sprite(name, size=16, frames=1):
    def reg(fn):
        SPRITES[name] = (fn, size, frames)
        return fn
    return reg


class Px:
    """A square of pixels. x and y are pixel centres from the middle (y runs down). th is the angle from straight up, clockwise."""

    def __init__(self, n):
        self.n = n
        c = np.arange(n) + 0.5 - n / 2
        self.x, self.y = np.meshgrid(c, c)
        self.i, self.j = np.meshgrid(np.arange(n), np.arange(n))
        self.r = np.hypot(self.x, self.y)
        self.th = np.arctan2(self.x, -self.y) % TAU
        self.g = np.zeros((n, n), np.uint8)
        self.a = np.zeros((n, n), np.uint8)

    def none(self):
        return np.zeros((self.n, self.n), bool)

    def put(self, mask, code):
        """Solid paint covers anything. Glow only fills pixels clearer than itself, so it never dims a solid pixel."""
        g, a = CODES[code]
        m = np.asarray(mask, bool)
        if a < 255:
            m = m & (self.a < a)
        self.g[m] = g
        self.a[m] = a

    def tones(self, mask, level):
        lv = np.clip(np.broadcast_to(level, (self.n, self.n)), 1, 5).astype(int)
        for k in range(1, 6):
            self.put(mask & (lv == k), str(k))

    def dot(self, i, j, code):
        if 0 <= i < self.n and 0 <= j < self.n:
            m = self.none()
            m[j, i] = True
            self.put(m, code)

    def art(self, rows, i0=0, j0=0):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in CODES:
                    self.dot(i0 + i, j0 + j, ch)

    def rgba(self):
        return np.dstack([self.g, self.g, self.g, self.a])


# ---------------------------------------------------------------- shape and light helpers

def seg(x, y, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = np.clip(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy + 1e-9), 0, 1)
    return np.hypot(x - ax - t * dx, y - ay - t * dy), t


def poly(x, y, pts):
    """Signed distance to a convex polygon, negative inside."""
    cx = sum(p[0] for p in pts) / len(pts)
    cy = sum(p[1] for p in pts) / len(pts)
    sd = None
    for k in range(len(pts)):
        (ax, ay), (bx, by) = pts[k], pts[(k + 1) % len(pts)]
        nx, ny = by - ay, ax - bx
        ln = math.hypot(nx, ny)
        nx, ny = nx / ln, ny / ln
        if nx * (cx - ax) + ny * (cy - ay) > 0:
            nx, ny = -nx, -ny
        d = (x - ax) * nx + (y - ay) * ny
        sd = d if sd is None else np.maximum(sd, d)
    return sd


def polar(r, a):
    return r * math.sin(a), -r * math.cos(a)


def band(c, r0, r1, cx=0.0, cy=0.0):
    r = np.hypot(c.x - cx, c.y - cy)
    return (r >= r0) & (r < r1)


def nb(m, di, dj):
    """Each pixel's neighbour at (di, dj). Outside the sprite counts as empty."""
    n = m.shape[0]
    p = np.pad(m, 1)
    return p[1 + dj:1 + dj + n, 1 + di:1 + di + n]


def lit(m, base=4, flip=False):
    """Edge light: open space above or to the left lifts a pixel a tone, open space below or to the right drops it one. Flip it
    for hollows such as cracks, where the far wall catches the light."""
    m = np.asarray(m, bool)
    hi = ~nb(m, 0, -1) | ~nb(m, -1, 0)
    lo = ~nb(m, 0, 1) | ~nb(m, 1, 0)
    if flip:
        hi, lo = lo, hi
    return base + hi.astype(int) - lo.astype(int)


def solid(c, m, base=4, flip=False):
    c.tones(m, lit(m, base, flip))


def depth(m, most=4):
    """How far in from the edge each pixel sits, 1 on the edge, capped at most. Glowing things use this instead of light."""
    d = np.zeros(m.shape, int)
    cur = np.asarray(m, bool)
    for _ in range(most):
        d += cur
        cur = cur & nb(cur, 0, -1) & nb(cur, 0, 1) & nb(cur, -1, 0) & nb(cur, 1, 0)
    return d


def halo(c, code):
    """One pixel of glow round everything already drawn."""
    on = c.a > 0
    c.put((nb(on, 0, 1) | nb(on, 0, -1) | nb(on, 1, 0) | nb(on, -1, 0)) & ~on, code)


def sym(m):
    """Mirror a mask both ways, so even sized sprites come out exactly symmetric."""
    return m | m[:, ::-1] | m[::-1, :] | m[::-1, ::-1]


def line(c, i0, j0, i1, j1):
    m = c.none()
    di, dj = abs(i1 - i0), -abs(j1 - j0)
    si, sj = (1 if i0 < i1 else -1), (1 if j0 < j1 else -1)
    err = di + dj
    while True:
        if 0 <= i0 < c.n and 0 <= j0 < c.n:
            m[j0, i0] = True
        if i0 == i1 and j0 == j1:
            return m
        e2 = 2 * err
        if e2 >= dj:
            err += dj
            i0 += si
        if e2 <= di:
            err += di
            j0 += sj


def path(c, pts, centred=True):
    """A one pixel polyline. Points are centred coordinates unless centred is False, then pixel indices."""
    m = c.none()
    if centred:
        pts = [(int(math.floor(x + c.n / 2)), int(math.floor(y + c.n / 2))) for x, y in pts]
    for (a, b), (p, q) in zip(pts, pts[1:]):
        m |= line(c, a, b, p, q)
    return m


def square(c, x, y, s):
    """An s by s block of pixels whose middle is nearest (x, y)."""
    i0 = round(x + c.n / 2 - s / 2)
    j0 = round(y + c.n / 2 - s / 2)
    return (c.i >= i0) & (c.i < i0 + s) & (c.j >= j0) & (c.j < j0 + s)


def levels(d, cuts=(0.12, 0.42, 0.68, 0.88)):
    return 1 + sum((d > k).astype(int) for k in cuts)


def balls(c, spheres):
    """A lump of spheres (x, y, r) shaded as one solid: each pixel takes the sphere that stands tallest there."""
    best = np.full((c.n, c.n), -1.0)
    shade = np.zeros((c.n, c.n))
    for x, y, r in spheres:
        dx, dy = c.x - x, c.y - y
        q = r * r - dx * dx - dy * dy
        h = np.sqrt(np.clip(q, 0, None))
        take = (q > 0) & (h > best)
        d = (dx * LIGHT[0] + dy * LIGHT[1] + h * LIGHT[2]) / r
        best = np.where(take, h, best)
        shade = np.where(take, d, shade)
    return best >= 0, shade


def ball(c, x, y, r):
    return balls(c, [(x, y, r)])


def crescent(c, R, cy, span, w, p=0.8, teeth=0.0, count=5):
    """A sweep in the vanilla manner: bright leading edge, dimmer body, tips that thin to a pixel. Teeth notch the inside edge."""
    dy = cy - c.y
    phi = np.arctan2(c.x, dy)
    d = np.hypot(c.x, dy) - R
    k = np.clip(np.abs(phi) / span, 0, 1)
    hw = np.maximum(w / 2 * (1 - k * k) ** p, 0.5)
    inner = -hw
    if teeth:
        u = (phi / span + 1) / 2 * count
        inner = -hw - teeth * (1 - np.abs((u % 1) * 2 - 1)) ** 2 * (1 - k)
    m = (d <= hw) & (d >= inner) & (np.abs(phi) <= span)
    u = (d - inner) / np.maximum(hw - inner, 1e-6)
    c.tones(m, 3 + (u > 0.4) + (u > 0.72) - (k > 0.82))


def mirror_art(q):
    """A full sprite from its top left quarter."""
    top = [row + row[::-1] for row in q]
    return top + top[::-1]


# ---------------------------------------------------------------- slashes

@sprite('slash_thin', 32)
def _(c):
    crescent(c, 13, 4, 1.25, 2.6)


@sprite('slash_heavy', 32)
def _(c):
    crescent(c, 12, 4.5, 1.2, 7, 0.7)


@sprite('slash_jagged', 32)
def _(c):
    crescent(c, 12.5, 4, 1.2, 5, 0.8, teeth=3.5, count=5)


@sprite('slash_cross', 32)
def _(c):
    for ax, ay, bx, by in ((-13, -13, 13, 13), (13, -13, -13, 13)):
        d, t = seg(c.x, c.y, ax, ay, bx, by)
        m = d <= np.maximum(2.2 * np.sin(math.pi * t) ** 0.7, 0.5)
        solid(c, m)


# ---------------------------------------------------------------- rings

@sprite('ring_clean', 32)
def _(c):
    solid(c, band(c, 12.6, 14.6))


@sprite('ring_cracked', 32)
def _(c):
    m = band(c, 12.4, 14.6)
    for a in (0.35, 1.55, 2.7, 3.95, 5.2):
        m &= np.abs(((c.th - a + math.pi) % TAU) - math.pi) * c.r > 0.9
    for a, ln, bend in ((0.9, 5, 0.12), (2.1, 4, -0.15), (3.3, 6, 0.1), (4.5, 4, -0.1), (5.7, 5, 0.14)):
        m |= path(c, [polar(12.5, a), polar(12.5 - ln * 0.55, a + bend), polar(12.5 - ln, a - bend * 0.5)])
    for a, ln in ((0.2, 2.5), (2.4, 2), (4.0, 2.5)):
        m |= path(c, [polar(14.4, a), polar(14.4 + ln, a + 0.06)])
    solid(c, m)


@sprite('ring_dotted', 32)
def _(c):
    m = c.none()
    for k in range(16):
        x, y = polar(13.5, k / 16 * TAU)
        m |= square(c, x, y, 2 if k % 2 == 0 else 1)
    solid(c, m)


@sprite('ring_double', 32)
def _(c):
    solid(c, band(c, 14, 15.5) | band(c, 9.8, 11.8))


@sprite('halo', 32)
def _(c):
    solid(c, band(c, 12.2, 13.6), 5)
    c.put(band(c, 10.8, 12.2), 'a')
    c.put(band(c, 9, 10.8), 'b')
    c.put(band(c, 13.6, 14.8), 'c')


@sprite('echo_ring', 32)
def _(c):
    for k, (R, lv) in enumerate(((14.5, 5), (10.5, 4), (6.5, 3))):
        c.tones(band(c, R - 0.5, R + 0.5) & (np.sin(c.th * 3 + k * 1.1) > -0.45), lv)


@sprite('seismic_wave', 32)
def _(c):
    tri = np.abs((c.th / TAU * 12) % 1 * 2 - 1) * 2 - 1
    m = np.abs(c.r - 13.4 - 1.4 * tri) < 0.8
    m |= band(c, 8.6, 9.6) & ((c.th / TAU * 6) % 1 < 0.7)
    solid(c, m)


@sprite('ring_segment', 32)
def _(c):
    step = TAU / 8
    solid(c, band(c, 11, 15) & ((c.th % step) * c.r > 1.0))
    for k in range(8):
        c.put(square(c, *polar(13, (k + 0.5) * step), 1), '1')


@sprite('care_lace', 32)
def _(c):
    m = band(c, 11, 13.6)
    for k in range(24):
        m &= ~square(c, *polar(12.3, (k + 0.5) / 24 * TAU), 1)
    for k in range(12):
        x, y = polar(13.6, k / 12 * TAU)
        m |= (np.abs(np.hypot(c.x - x, c.y - y) - 2.2) < 0.55) & (c.r > 13.6)
    solid(c, m)


@sprite('net_knot', 32)
def _(c):
    inside = c.r < 14.2
    m = (((c.i + c.j) % 8 == 0) | ((c.i - c.j) % 8 == 0)) & inside
    knots = ((c.i + c.j) % 8 == 0) & ((c.i - c.j) % 8 == 0) & inside
    c.put(m, '3')
    c.put((nb(knots, 0, 1) | nb(knots, 0, -1) | nb(knots, 1, 0) | nb(knots, -1, 0)) & inside, '4')
    c.put(knots, '5')
    solid(c, band(c, 14.2, 15.4), 3)


# ---------------------------------------------------------------- ground circles

GLYPHS = (('5.5', '454', '3.3'), ('55.', '4.4', '.33'), ('.5.', '444', '.3.'), ('5.5', '.4.', '3.3'))


@sprite('circle_runes', 32)
def _(c):
    solid(c, band(c, 14.6, 15.6))
    solid(c, band(c, 9.4, 10.4), 3)
    for k in range(8):
        x, y = polar(12.3, (k + 0.5) / 8 * TAU)
        c.art(GLYPHS[k % 4], round(x + 16 - 1.5), round(y + 16 - 1.5))


@sprite('circle_ticks', 32)
def _(c):
    m = band(c, 14.6, 15.6)
    for k in range(12):
        a = k / 12 * TAU
        m |= path(c, [polar(14.5, a), polar(14.5 - (4 if k % 3 == 0 else 2), a)])
    m |= band(c, 8.6, 9.6) & ((c.th / TAU * 24) % 1 < 0.6)
    solid(c, m)


@sprite('circle_dashes', 32)
def _(c):
    m = band(c, 14, 15.5) & ((c.th / TAU * 16) % 1 < 0.62)
    m |= band(c, 10.5, 12) & ((c.th / TAU * 8 + 0.5) % 1 < 0.5)
    m |= band(c, 7.6, 8.6)
    m |= band(c, 3.6, 5) & ((c.th / TAU * 4 + 0.125) % 1 < 0.6)
    solid(c, m)


@sprite('circle_sectors', 32)
def _(c):
    odd = np.floor(c.th / (TAU / 6)) % 2 == 1
    c.put((c.r >= 5) & (c.r < 12.6) & ~odd, 'c')
    m = (band(c, 12.6, 15.4) & ~odd) | (band(c, 13.6, 14.6) & odd) | band(c, 4, 5)
    for k in range(6):
        m |= path(c, [polar(5, k * TAU / 6), polar(12.6, k * TAU / 6)])
    solid(c, m)


@sprite('crack_decal', 32)
def _(c):
    m = c.none()
    arms = ((0.3, 15, 0.16, 0.55), (1.45, 10, -0.2, 0), (2.5, 14, 0.12, -0.6), (3.75, 12, -0.15, 0.5), (5.0, 9, 0.2, 0))
    for a, ln, b, fork in arms:
        pts = [polar(1, a), polar(ln * 0.3, a + b), polar(ln * 0.65, a - b * 0.7), polar(ln, a + b * 0.3)]
        m |= path(c, pts)
        m |= path(c, [(x + 1, y) for x, y in pts[:2]])
        if fork:
            bx, by = pts[2]
            ox, oy = polar(ln * 0.35, a + fork)
            m |= path(c, [(bx, by), (bx + ox, by + oy)])
    solid(c, m, 3, flip=True)


@sprite('frame_corners', 32)
def _(c):
    m = ((c.j >= 2) & (c.j < 4) & (c.i >= 2) & (c.i < 11)) | ((c.i >= 2) & (c.i < 4) & (c.j >= 2) & (c.j < 11))
    solid(c, sym(m))


@sprite('size_arrows', 32)
def _(c):
    m = c.none()
    for tip, w in ((14.5, 4.5), (9.5, 3)):
        v = c.y + tip - np.abs(c.x)
        m |= (v >= 0) & (v < 2) & (np.abs(c.x) < w)
    solid(c, m | np.rot90(m) | np.rot90(m, 2) | np.rot90(m, 3))


@sprite('hazard_chevron', 32)
def _(c):
    m = c.none()
    for apex in (-11, -3, 5):
        v = c.y - apex - np.abs(c.x)
        m |= (v >= 0) & (v < 3) & (np.abs(c.x) < 10)
    solid(c, m)


@sprite('hex_cell', 32)
def _(c):
    m = c.none()
    tops = c.none()
    for j in range(-1, 7):
        cy = 4 + 6 * j
        for i in range(-1, 6):
            cx = 8 * i + (4 if j % 2 else 0)
            pts = [(cx, cy - 4), (cx + 4, cy - 2), (cx + 4, cy + 2), (cx, cy + 4), (cx - 4, cy + 2), (cx - 4, cy - 2), (cx, cy - 4)]
            m |= path(c, pts, centred=False)
            if 0 <= cx < 32 and 0 <= cy - 4 < 32:
                tops[cy - 4, cx] = True
    c.put(~m, 'c')
    c.put(m, '4')
    c.put(tops, '5')


@sprite('rime_lattice', 32)
def _(c):
    m = c.none()
    for k in range(2):
        a = k * TAU / 8
        m |= path(c, [polar(0.7, a), polar(15 if k == 0 else 10, a)])
        for at, ln in ((5, 3), (9.5, 2.5)) if k == 0 else ((5.5, 2),):
            x, y = polar(at, a)
            for s in (-1, 1):
                ox, oy = polar(ln, a + s * TAU / 8)
                m |= path(c, [(x, y), (x + ox, y + oy)])
    # one eighth drawn, the rest turned and mirrored
    m = m | np.rot90(m) | np.rot90(m, 2) | np.rot90(m, 3)
    m = sym(m)
    c.tones(m, 5 - (c.r > 4) - (c.r > 10))


# ---------------------------------------------------------------- lightning

def bolt(c, pts, branches=()):
    m = path(c, pts, centred=False)
    for b in branches:
        m |= path(c, b, centred=False)
    c.put(m, '5')
    c.put(nb(path(c, pts, centred=False), -1, 0) & ~m, '4')
    halo(c, 'a')
    halo(c, 'c')


@sprite('bolt_a', 32)
def _(c):
    bolt(c, [(16, 0), (13, 5), (18, 10), (14, 15), (19, 21), (15, 26), (16, 31)])


@sprite('bolt_b', 32)
def _(c):
    bolt(c, [(15, 0), (18, 4), (14, 8), (17, 12), (12, 17), (17, 22), (14, 27), (16, 31)],
         [[(17, 12), (23, 16), (25, 21)], [(12, 17), (8, 21)]])


@sprite('bolt_fork', 32)
def _(c):
    bolt(c, [(16, 0), (14, 6), (18, 11), (15, 17), (17, 23), (16, 31)],
         [[(14, 6), (8, 10), (5, 15)], [(18, 11), (24, 14)], [(15, 17), (10, 22), (9, 27)], [(17, 23), (23, 28)]])


def stroke(c, pts):
    """A stroke edge to edge for the 3D bolt. The pieces join end to end, so it starts and ends on the centre line."""
    m = path(c, pts, centred=False)
    m |= nb(m, -1, 0)
    c.tones(m, 4 + nb(m, -1, 0).astype(int))
    halo(c, 'a')
    halo(c, 'b')


@sprite('bolt_seg_a')
def _(c):
    stroke(c, [(7, 0), (5, 5), (9, 10), (7, 15)])


@sprite('bolt_seg_b')
def _(c):
    stroke(c, [(7, 0), (10, 4), (6, 10), (7, 15)])


# ---------------------------------------------------------------- lights

@sprite('orb_soft')
def _(c):
    c.put(c.r < 2.5, 'a')
    c.put(c.r < 4.6, 'b')
    c.put(c.r < 6.8, 'c')


@sprite('orb_core')
def _(c):
    m, d = ball(c, 0, 0, 6.6)
    c.tones(m, levels(d))


@sprite('star4')
def _(c):
    c.art(mirror_art(['........',
                      '.......2',
                      '.......3',
                      '.......4',
                      '.......4',
                      '.....3.5',
                      '......45',
                      '.2344455']))


@sprite('spark', 8)
def _(c):
    c.art(mirror_art(['....',
                      '...3',
                      '...5',
                      '.355']))


@sprite('ember', 8, 4)
def _(c, f=0):
    c.art((['', '', '...aa', '..a55a', '..a54a', '...aa'],
           ['', '', '...bb', '..b54b', '..b43b', '...bb'],
           ['', '....a', '...a5a', '....a'],
           ['', '', '...43', '...32'])[f])


@sprite('snowflake', 8)
def _(c):
    c.art(mirror_art(['3...',
                      '.3.4',
                      '..44',
                      '.445']))


@sprite('mote', 8)
def _(c):
    m, d = ball(c, 0, 0, 2.7)
    c.tones(m, np.maximum(levels(d), 2))
    c.put(c.r < 3.7, 'b')


@sprite('fleck', 8)
def _(c):
    c.art(['',
           '......4',
           '.....45',
           '....44',
           '...43',
           '..43',
           '.32'])


@sprite('spore', 8)
def _(c):
    m = c.none()
    for i, j, s in ((1, 1, 2), (4, 3, 2), (1, 5, 1), (5, 0, 1), (6, 6, 1), (3, 6, 1)):
        m |= (c.i >= i) & (c.i < i + s) & (c.j >= j) & (c.j < j + s)
    solid(c, m)


@sprite('wisp')
def _(c):
    m = c.none()
    for k in range(24):
        t = k / 23
        x, y, r = 2.2 * math.sin(t * 3.2), 3.6 - 11 * t, 3.5 * (1 - t) ** 1.3 + 0.5
        m |= (c.x - x) ** 2 + (c.y - y) ** 2 < r * r
    c.tones(m, 2 + depth(m, 3))
    halo(c, 'b')


@sprite('comet_head')
def _(c):
    m, d = ball(c, 0, 0, 3.6)
    c.tones(m, np.maximum(levels(d), 3))
    ax, ay = np.abs(c.x), np.abs(c.y)
    c.put(((ax < 1) & (ay < 6.5)) | ((ay < 1) & (ax < 6.5)), 'a')
    c.put(c.r < 5.2, 'b')
    c.put(c.r < 6.8, 'c')


@sprite('comet_tail')
def _(c):
    for i in range(16):
        half = abs(i + 0.5 - 8)
        L = {0.5: 16, 1.5: 12, 2.5: 8, 3.5: 5, 4.5: 3}.get(half, 0)
        for j in range(16 - L, 16):
            u = (15 - j) / max(L, 1)
            if half >= 1.5 and (j + i * 5) % 7 == 0:
                continue
            if half >= 3:
                code = 'a' if u < 0.5 else 'b'
            elif u < 0.35:
                code = '5' if half < 1 else '4'
            elif u < 0.7:
                code = '4' if half < 1 else '3'
            else:
                code = 'a'
            c.dot(i, j, code)


@sprite('sigil')
def _(c):
    ax, ay = np.abs(c.x), np.abs(c.y)
    m = (ax + ay == 6) & (ax > 1) & (ay > 1)
    m |= ax + ay <= 2
    m |= ((ax < 1) & (ay > 6) & (ay < 8)) | ((ay < 1) & (ax > 6) & (ax < 8))
    solid(c, m)


@sprite('ray_burst', 32)
def _(c):
    m = c.none()
    for k in range(8):
        a = k * TAU / 8
        L = 15 if k % 2 == 0 else 10
        d, t = seg(c.x, c.y, *polar(3, a), *polar(L, a))
        m |= d <= (1.3 if k % 2 == 0 else 0.8) * (1 - t) + 0.45
    m = sym(m)
    c.tones(m, 5 - (c.r > 7) - (c.r > 11))
    c.put(c.r < 2.6, 'a')


@sprite('prism_rays', 32)
def _(c):
    m = c.none()
    for k, deg in enumerate((-36, -18, 0, 18, 36)):
        a = math.radians(deg)
        x0, y0 = 0.5 + 6 * math.sin(a), 13 - 6 * math.cos(a)
        x1, y1 = 0.5 + 27 * math.sin(a), 13 - 27 * math.cos(a)
        d, t = seg(c.x, c.y, x0, y0, x1, y1)
        ray = d <= 0.9
        c.tones(ray & ~m, (5, 3, 5, 3, 5)[k] - (t > 0.6))
        m |= ray
    solid(c, poly(c.x, c.y, [(0.5, 8.5), (-4, 15.5), (5, 15.5)]) <= 0)


@sprite('lamp_bloom', 16, 6)
def _(c, f=0):
    k = (0, 1, 2, 3, 2, 1)[f]
    m, d = ball(c, 0, 0, 1.9)
    c.tones(m, np.maximum(levels(d), 4))
    c.put(c.r < 1.9 + k * 0.4, 'a')
    c.put(c.r < 3.2 + k * 0.6, 'b')
    c.put(c.r < 4.6 + k * 0.8, 'c')


@sprite('weld_flash', 16, 6)
def _(c, f=0):
    ax, ay = np.abs(c.x), np.abs(c.y)
    L, Ld = (7.5, 5.5, 3.5, 0, 0, 0)[f], (4.5, 3, 0, 0, 0, 0)[f]
    m = ((ax < 1) & (ay < L)) | ((ay < 1) & (ax < L)) | ((np.abs(ax - ay) < 0.6) & (ax < Ld))
    c.tones(m, 5 - (c.r > 2) - (c.r > 4.5))
    if f < 2:
        c.put(c.r < 3 - f, 'a')
    if f >= 2:
        for k in range(6):
            x, y = polar(2 + 1.8 * (f - 1), k * TAU / 6 + 0.3)
            c.put(square(c, x, y + 0.5 * (f - 2) ** 2, 1), str(7 - f))


@sprite('motes', 16, 4)
def _(c, f=0):
    for i, j, s, code in ((5, 1, 1, '5'), (9, 3, 2, '4'), (6, 6, 1, 'a'), (10, 8, 1, '5'), (4, 10, 2, '4'), (8, 12, 1, '5'),
                          (7, 14, 2, 'a'), (11, 13, 1, '4'), (3, 5, 1, '4'), (12, 11, 1, 'a'), (7, 9, 1, '3'), (10, 0, 1, 'a')):
        j = (j - 4 * f) % 16
        for di in range(s):
            for dj in range(s):
                c.dot(i + di, (j + dj) % 16, code if code == 'a' or s == 1 else '5443'[di + 2 * dj])


# ---------------------------------------------------------------- matter

@sprite('shard')
def _(c):
    top, right, bottom, left = (1.5, -7.5), (4.5, -1), (-1.5, 7.5), (-4.5, 1.5)
    m = poly(c.x, c.y, [top, right, bottom, left]) <= 0
    s = (bottom[0] - top[0]) * (c.y - top[1]) - (bottom[1] - top[1]) * (c.x - top[0])
    ridge = np.abs(s) / math.hypot(bottom[0] - top[0], bottom[1] - top[1]) < 0.6
    face = np.where(s > 0, 4, 2) + lit(m, 0)
    c.tones(m, np.where(ridge, 5, face))


@sprite('chain_link')
def _(c):
    m = ((c.x / 4.4) ** 2 + (c.y / 6.8) ** 2 < 1) & ~((c.x / 2.2) ** 2 + (c.y / 4.6) ** 2 < 1)
    m |= (np.abs(c.x) < 1) & (np.abs(c.y) > 6)
    solid(c, m)


@sprite('claw_marks')
def _(c):
    m = c.none()
    for k in (-4, 0, 4):
        d, t = seg(c.x, c.y, k + 4, -7, k - 4, 7)
        m |= d <= 0.45 + 0.85 * np.sin(math.pi * t) ** 0.7
    solid(c, m)


@sprite('bite_arc')
def _(c):
    crescent(c, 6.4, 3, 1.3, 2.6, 0.6)
    m = c.none()
    for k in range(4):
        a = (k - 1.5) * 0.6
        x0, y0 = 6.4 * math.sin(a - 0.24), 3 - 6.4 * math.cos(a - 0.24)
        x1, y1 = 6.4 * math.sin(a + 0.24), 3 - 6.4 * math.cos(a + 0.24)
        x2, y2 = 2.4 * math.sin(a), 3 - 2.4 * math.cos(a)
        m |= poly(c.x, c.y, [(x0, y0), (x1, y1), (x2, y2)]) <= 0.1
    c.tones(m & (c.a == 0), lit(m, 3))


@sprite('resin_drop', 8)
def _(c):
    c.art(['...4',
           '...54',
           '..4543',
           '.455432',
           '.454432',
           '.344322',
           '..3222'])


@sprite('chaff')
def _(c):
    m = c.none()
    for a, b in (((2, 3), (7, 6)), ((9, 1), (12, 7)), ((4, 9), (10, 12)), ((12, 9), (13, 14)), ((1, 13), (5, 11))):
        m |= path(c, [a, b], centred=False)
        c.dot(*a, '5')
    c.put(m, '4')


@sprite('stitch_knot')
def _(c):
    m = c.none()
    for ax, ay, bx, by in ((-6, -6, 6, 6), (6, -6, -6, 6)):
        d, t = seg(c.x, c.y, ax, ay, bx, by)
        m |= d <= 0.5 + 0.7 * np.sin(math.pi * t) ** 0.5
    solid(c, m)
    k, d = ball(c, 0, 0, 2.4)
    c.tones(k, levels(d))


@sprite('crest_curl', 32)
def _(c):
    m = c.none()
    for k in range(160):
        t = k / 159
        x, y = polar(12 - 6.5 * t, 0.8 * math.pi - t * 0.95 * TAU)
        w = 5.5 * (1 - t) + 1.2
        m |= (c.x - x + 1) ** 2 + (c.y - y - 1) ** 2 < (w / 2) ** 2
    solid(c, m)
    for i, j in ((5, 4), (8, 2), (11, 1), (3, 8), (14, 3)):
        c.dot(i, j, '5')


# ---------------------------------------------------------------- animated strips (two ticks a frame, every loop seamless)

@sprite('flame', 16, 6)
def _(c, f=0):
    ph = f / 6 * TAU
    m = c.none()
    for x0, top, amp, sh in ((0.5, 1.5, 1.5, 0), (-2.5, 6.5, 1.0, 2.1), (3.5, 5.5, 1.2, 4.2)):
        ty = top + amp * math.sin(ph + sh) - 8
        u = np.clip((c.y - ty) / (8 - ty), 0, 1)
        cx = x0 + 0.9 * math.sin(ph + sh + 1.3) * (1 - u)
        m |= (c.y >= ty) & (np.abs(c.x - cx) <= 0.5 + 3.4 * u ** 0.6)
    m &= ~((c.y > 3.5) & (np.abs(c.x) > 11.5 - c.y))
    c.tones(m, 1 + depth(m, 4))
    for k, (i, j) in enumerate(((6, 1), (10, 3), (4, 5))):
        if (f + k * 2) % 3 == 0:
            c.dot(i, j - (f % 2), '3')


@sprite('smoke_puff', 16, 6)
def _(c, f=0):
    s = (1.0, 0.94, 0.84, 0.72, 0.58, 0.42)[f]
    puff = ((-2.5, 1.0, 3.6), (2.3, 1.5, 3.2), (0.0, -1.8, 3.9), (1.0, 3.2, 2.6))[: 4 if f < 4 else 3]
    m, d = balls(c, [(x * s, y * s - 0.8 * f, r * s) for x, y, r in puff])
    c.tones(m, levels(d))


@sprite('plume', 16, 4)
def _(c, f=0):
    # a column of smoke that sways as it climbs: wide at the foot, a thread at the top, the wave rising each frame
    cx = 1.8 * np.sin(c.j * 0.45 + f * math.pi / 2) * (1 - c.j / 24)
    hw = 0.9 + 2.6 * (c.j / 15) ** 1.2
    m = np.abs(c.x - cx) <= hw
    c.tones(m, lit(m, 3) + (c.x < cx - hw + 1.6))


@sprite('beam_core', 16, 8)
def _(c, f=0):
    h = np.abs(c.x)
    pulse = (c.j + 2 * f) % 16 < 3
    c.put(h < 1, '5')
    c.put((h > 1) & (h < 2), '4')
    c.put((h > 1) & (h < 2) & pulse, '5')
    c.put((h > 2) & (h < 3) & pulse, '4')
    c.put((h > 2) & (h < 4), 'a')
    c.put((h > 3) & (h < 5), 'b')
    c.put((h > 4) & (h < 6), 'c')


@sprite('aurora', 16, 8)
def _(c, f=0):
    for i in range(16):
        if i % 4 == 3:
            continue
        p, L = (i * 5) % 16, 6 + (i * 3) % 7
        for j in range(16):
            u = (j + 2 * f + p) % 16
            if u < L:
                c.dot(i, j, '4' if u < 1 else ('a' if u < L * 0.5 else 'b'))


@sprite('glitch_blocks', 16, 6)
def _(c, f=0):
    for k in range(5):
        x, y = (k * 5 + f * 3) % 13, (k * 7 + f * 5) % 15
        w, h = 2 + (k + f) % 4, 1 + (k * 3 + f) % 2
        c.put((c.i >= x) & (c.i < x + w) & (c.j >= y) & (c.j < y + h), '54a3b'[(k + f) % 5])


@sprite('rain_streak', 16, 8)
def _(c, f=0):
    for x0, y0 in ((2, 0), (7, 5), (12, 2), (4, 10), (10, 12), (14, 8)):
        for k in range(4):
            c.dot((x0 + (k + 1) // 2) % 16, (y0 + 2 * f - k) % 16, '543b'[k])


@sprite('portal_swirl', 32, 8)
def _(c, f=0):
    u = (c.th / TAU * 3 + c.r * 0.09 - f / 8) % 1
    m = (u < 0.34) & (c.r < 15) & (c.r > 1.5)
    c.tones(m, 5 - (c.r > 5) - (c.r > 9) - (c.r > 12.5))
    c.put(c.r < 15.5, 'c')


@sprite('sonar_sweep', 32, 8)
def _(c, f=0):
    a = f / 8 * TAU
    behind = (a - c.th) % TAU
    inside = c.r < 14.5
    d, _ = seg(c.x, c.y, 0, 0, *polar(14.5, a))
    c.put(inside & (d < 0.6), '5')
    c.put(inside & (behind < 0.35), 'a')
    c.put(inside & (behind < 0.9), 'b')
    c.put(inside & (behind < 1.6), 'c')
    c.put(band(c, 9.6, 10.4) | band(c, 4.6, 5.4), 'b')
    solid(c, band(c, 14.5, 15.6))


@sprite('iris_aperture', 32, 8)
def _(c, f=0):
    ap = (3.5, 5, 6.5, 8, 9.5, 8, 6.5, 5)[f]
    v = ((c.th + (c.r - ap) * 0.12) / (TAU / 6)) % 6
    m = (c.r >= ap) & (c.r < 12.5)
    lv = np.where(np.floor(v) % 2 == 0, 4, 3)
    lv = np.where(v % 1 < 0.12, 2, lv)
    lv = np.where(c.r < ap + 1, 5, lv)
    c.tones(m, lv)
    solid(c, band(c, 12.5, 15.5), 3)


@sprite('lens_fan', 32, 8)
def _(c, f=0):
    u = ((c.th + c.r * 0.07) / (TAU / 5) - f / 8) % 1
    c.tones((u < 0.45) & (c.r > 3) & (c.r < 14.5), 4 + (u < 0.1) - (u > 0.35))
    m, d = ball(c, 0, 0, 3)
    c.tones(m, levels(d))


@sprite('care_curl', 16, 8)
def _(c, f=0):
    th = (c.th - f / 8 * TAU) % TAU
    m = (np.abs(c.r - (1.0 + 1.05 * th)) < 0.55) & (c.r < 7.6)
    c.tones(m, 5 - (c.r > 3) - (c.r > 5.5))


# ---------------------------------------------------------------- the 3D shapes

QUAD_PARENT = 'shape_quad'

# Item name -> (shape, sprite). Shapes lean on a handful of sprites that read well on them.
MESHES = {}
for _shape, _sprites in {
    'cross': ('beam_core', 'flame', 'aurora', 'bolt_a', 'bolt_b', 'orb_soft', 'wisp', 'comet_tail', 'shard', 'glitch_blocks', 'motes'),
    'tube8': ('beam_core', 'aurora', 'scanline_grid', 'bolt_a', 'flame', 'glitch_blocks'),
    'tube16': ('beam_core', 'aurora', 'flame'),
    'cone': ('flame', 'beam_core', 'aurora', 'scanline_grid'),
    'dome': ('hex_cell', 'scanline_grid', 'aurora', 'glitch_blocks'),
}.items():
    for _s in _sprites:
        MESHES[f'{_shape}_{_s}'] = (_shape, _s)
# A bolt drawn whole on a sprite is a hairline once it is cut into pieces, so the 3D bolt uses plain strokes.
MESHES['cross_bolt_a'] = ('cross', 'bolt_seg_a')
MESHES['cross_bolt_b'] = ('cross', 'bolt_seg_b')


@sprite('scanline_grid')
def _(c):
    c.put(c.j % 4 == 3, 'c')
    c.put((c.i % 8 == 3) & (c.j % 4 != 1), '3')
    c.put(c.j % 4 == 1, '4')


def rect(name, fr, to, faces, tint=True):
    f = {}
    for face in faces:
        f[face] = {'uv': [0, 0, 16, 16], 'texture': '#0'}
        if tint:
            f[face]['tintindex'] = 0
    return {'from': fr, 'to': to, 'shade': False, 'faces': f}


def plane_z(x0, x1, y0, y1, z, rotation=None):
    e = rect('p', [x0, y0, z], [x1, y1, z], ('north', 'south'))
    if rotation:
        e['rotation'] = {'angle': rotation, 'axis': 'y', 'origin': [8, 8, 8]}
    return e


def plane_x(z0, z1, y0, y1, x, rotation=None):
    e = rect('p', [x, y0, z0], [x, y1, z1], ('east', 'west'))
    if rotation:
        e['rotation'] = {'angle': rotation, 'axis': 'y', 'origin': [8, 8, 8]}
    return e


def uv_slice(e, v0, v1):
    for f in e['faces'].values():
        f['uv'] = [0, v0, 16, v1]
    return e


def polygon_band(sides, apothem, y0, y1, v0=0, v1=16):
    """One ring of flat facets; 8 and 16 sides only, because element rotation only allows 22.5 degree steps."""
    w = apothem * math.tan(math.pi / sides)
    angles = (0, 45) if sides == 8 else (-22.5, 0, 22.5, 45)
    out = []
    for base in range(4):
        for ang in angles:
            rot = ang if ang else None
            if base % 2 == 0:
                z = 8 + apothem if base == 0 else 8 - apothem
                out.append(uv_slice(plane_z(8 - w, 8 + w, y0, y1, z, rot), v0, v1))
            else:
                x = 8 + apothem if base == 1 else 8 - apothem
                out.append(uv_slice(plane_x(8 - w, 8 + w, y0, y1, x, rot), v0, v1))
    return out


def tube_elements(sides):
    return polygon_band(sides, 8, 0, 16)


def cone_elements():
    out = []
    rings = 6
    for i in range(rings):
        h0, h1 = i / rings, (i + 1) / rings
        ap = 8 * (1 - (h0 + h1) / 2) + 0.4
        out += polygon_band(8, ap, 16 * h0, 16 * h1, 16 * (1 - h1), 16 * (1 - h0))
    return out


def dome_elements():
    out = []
    rings = 6
    for i in range(rings):
        h0, h1 = i / rings, (i + 1) / rings
        mid = (h0 + h1) / 2
        ap = 8 * math.sqrt(max(0.0, 1 - mid * mid)) + 0.3
        out += polygon_band(8, ap, 16 * h0, 16 * h1, 16 * (1 - h1), 16 * (1 - h0))
    a = 8 * math.sqrt(1 - (5.5 / 6) ** 2) * 0.9
    cap = rect('cap', [8 - a, 15.9, 8 - a], [8 + a, 15.9, 8 + a], ('up', 'down'))
    out.append(cap)
    return out


DISPLAY = {k: {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]} for k in ('fixed', 'none', 'ground', 'head')}


def model(elements, sprite_name):
    return {
        'textures': {'0': f'civilcraft:item/fx/{sprite_name}', 'particle': f'civilcraft:item/fx/{sprite_name}'},
        'elements': elements,
        'display': DISPLAY,
    }


SHAPES = {
    'quad': lambda: [plane_z(0, 16, 0, 16, 8)],
    'cross': lambda: [plane_z(0, 16, 0, 16, 8), plane_x(0, 16, 0, 16, 8)],
    'tube8': lambda: tube_elements(8),
    'tube16': lambda: tube_elements(16),
    'cone': cone_elements,
    'dome': dome_elements,
}



def item_def(name):
    return {'model': {'type': 'minecraft:model', 'model': f'civilcraft:item/fx/{name}',
                      'tints': [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0xFFFFFF}]}}


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=1) + '\n', encoding='utf-8', newline='\n')


def draw(name):
    fn, size, frames = SPRITES[name]
    out = []
    for f in range(frames):
        px = Px(size)
        if frames > 1:
            fn(px, f)
        else:
            fn(px)
        out.append(px.rgba())
    return np.concatenate(out, axis=0), size, frames


def prune(folder, keep):
    """Removes files this script made once but no longer makes."""
    for p in folder.iterdir():
        if p.is_file() and p.name not in keep:
            p.unlink()


def main():
    sheet = sys.argv[sys.argv.index('--sheet') + 1] if '--sheet' in sys.argv else None
    TEX.mkdir(parents=True, exist_ok=True)
    rows = []
    tex, mod, itm = set(), set(), set()
    for name in SPRITES:
        arr, size, frames = draw(name)
        Image.fromarray(arr, 'RGBA').save(TEX / f'{name}.png', optimize=True)
        tex.add(f'{name}.png')
        if frames > 1:
            dump(TEX / f'{name}.png.mcmeta', {'animation': {'frametime': 2}})
            tex.add(f'{name}.png.mcmeta')
        rows.append((name, [Image.fromarray(arr[k * size:(k + 1) * size], 'RGBA') for k in range(frames)]))
        # a quad model and item per sprite
        dump(MOD / f'{name}.json', model(SHAPES['quad'](), name))
        dump(ITM / f'{name}.json', item_def(name))
        mod.add(f'{name}.json')
        itm.add(f'{name}.json')
    for shape in SHAPES:
        dump(MOD / f'shape_{shape}.json', model(SHAPES[shape](), 'orb_soft'))
        mod.add(f'shape_{shape}.json')
    for name, (shape, spr) in MESHES.items():
        dump(MOD / f'{name}.json', model(SHAPES[shape](), spr))
        dump(ITM / f'{name}.json', item_def(name))
        mod.add(f'{name}.json')
        itm.add(f'{name}.json')
    prune(TEX, tex)
    prune(MOD, mod)
    prune(ITM, itm)
    if sheet:
        # every frame blown up without smoothing, once on a dark ground and once on a light one
        cell, cols = 96, 8
        cells = [t for _, ts in rows for t in ts]
        lines = (len(cells) + cols - 1) // cols
        half = cols * (cell + 4)
        im = Image.new('RGBA', (half * 2, lines * (cell + 4)), (34, 38, 52, 255))
        im.paste((150, 156, 140, 255), (half, 0, im.width, im.height))
        for k, t in enumerate(cells):
            big = t.resize((cell, cell), Image.NEAREST)
            for side in (0, 1):
                im.alpha_composite(big, (side * half + (k % cols) * (cell + 4) + 2, (k // cols) * (cell + 4) + 2))
        im.save(sheet)
    print(f'{len(SPRITES)} sprites, {len(MESHES)} mesh items')


if __name__ == '__main__':
    main()
