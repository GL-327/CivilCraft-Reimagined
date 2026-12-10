"""Paints the worn armour textures under assets/civilcraft/textures/entity/equipment.

Every armour set gets two HD sheets of 256x128, four times the 64x32 the game lays out, in the standard layout:
humanoid/<name>.png for the helmet, chestplate and boots, humanoid_leggings/<name>.png for the leggings. A set with
wings (see Suit.wing) also gets wings/<name>.png. A set is a short function in any tools/armor_*.py that says which
parts are covered, in which material, and what is drawn on top. Coordinates in a spec stay in the 16px units of the
old sheets and may be fractions; this file paints in quarters of a unit.

The painter keeps layers, not colours: material, how far each patch stands off the surface, a height map, tone and
glow. Rendering then lights that as a surface: each part is rounded like a cylinder, every patch is bevelled, seams and
overlaps are shadowed, metal gets a specular streak and brushed grain, glows bloom into what is next to them.

    python tools/armor.py                 writes every sheet
    python tools/armor.py --preview DIR   also dresses a mannequin in each set and saves the pictures to DIR
    python tools/armor.py --only NAME     limits either to names that contain NAME

The same hat layer the player skin has is drawn for helmets, half a pixel further out. Paint on s.hat for brims,
crests and horns that should stand off the head.
"""

import argparse
import colorsys
import math
import os
import random
import sys
import zlib

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', 'entity', 'equipment')
S = 4
WIDTH, HEIGHT = 64 * S, 32 * S
STEPS = 7
MIDDLE = 3

LIFT = 1.3      # height of one overlay level, in quarter units
DOME = 2.6      # height of the bevel round every patch
OUTSIDE = -2.5  # height of the void next to the silhouette
FACE_ID = {'r': 1, 'f': 2, 'l': 3, 'b': 4}
LIGHT_AZIMUTH = -25.0

REGISTRY = {}


def armor(name):
    """Registers a set. The function gets an empty Suit and paints it."""
    def wrap(paint):
        if name in REGISTRY:
            raise ValueError('two sets named ' + name)
        REGISTRY[name] = paint
        return paint
    return wrap


def _toward(hue, target, amount):
    return (hue + (((target - hue + 0.5) % 1.0) - 0.5) * amount) % 1.0


def ramp(base, shine=0.0, depth=1.0):
    """Seven tones round a base colour, darkest first. Shadows lean blue and lights lean yellow, the way paint does."""
    h, s, v = colorsys.rgb_to_hsv(((base >> 16) & 255) / 255, ((base >> 8) & 255) / 255, (base & 255) / 255)
    tones = []
    for i in range(STEPS):
        t = (i - MIDDLE) / MIDDLE
        if t < 0:
            value = v * (1 + 0.66 * depth * t)
            sat = min(1.0, s * (1 - 0.3 * t) - 0.05 * t * (s > 0.08))
            hue = _toward(h, 0.70, -0.14 * t)
        else:
            value = v + (1 - v) * (0.5 + 0.3 * shine) * t
            sat = s * (1 - (0.34 + 0.4 * shine) * t)
            hue = _toward(h, 0.13, 0.12 * t)
        r, g, b = colorsys.hsv_to_rgb(hue, max(0.0, min(1.0, sat)), max(0.0, min(1.0, value)))
        tones.append((int(round(r * 255)), int(round(g * 255)), int(round(b * 255))))
    return tones


def rgb(value):
    return ((value >> 16) & 255, (value >> 8) & 255, value & 255)


# Numeric helpers: blur and noise without scipy.

_KERNELS = {}


def blur(a, sigma, axes=(0, 1)):
    """Gaussian blur along the given axes with the edge repeated."""
    if sigma <= 0.05:
        return a
    if sigma not in _KERNELS:
        r = max(1, int(math.ceil(sigma * 2.5)))
        k = np.exp(-0.5 * (np.arange(-r, r + 1) / sigma) ** 2)
        _KERNELS[sigma] = (k / k.sum()).astype(np.float32)
    kernel = _KERNELS[sigma]
    r = len(kernel) // 2
    out = a.astype(np.float32)
    for axis in axes:
        pad = [(0, 0)] * a.ndim
        pad[axis] = (r, r)
        padded = np.pad(out, pad, mode='edge')
        n = out.shape[axis]
        acc = np.zeros_like(out)
        for i, weight in enumerate(kernel):
            index = [slice(None)] * a.ndim
            index[axis] = slice(i, i + n)
            acc += weight * padded[tuple(index)]
        out = acc
    return out


def _hash(ix, iy, seed):
    n = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263 + int(seed) * 2246822519) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n ^= n >> 16
    return (n & 0xFFFF).astype(np.float32) / 65535.0


def vnoise(x, y, fx, fy, seed, wrap=None):
    """Smooth value noise in 0..1 with features fx by fy across. wrap is the period of x, which fx is bent to divide."""
    if wrap:
        cells = max(1, int(round(wrap / fx)))
        fx = wrap / cells
    gx, gy = x / fx, y / fy
    ix, iy = np.floor(gx), np.floor(gy)
    tx, ty = gx - ix, gy - iy
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)

    def at(i, j):
        return _hash(i % cells if wrap else i, j, seed)
    top = at(ix, iy) * (1 - tx) + at(ix + 1, iy) * tx
    bottom = at(ix, iy + 1) * (1 - tx) + at(ix + 1, iy + 1) * tx
    return top * (1 - ty) + bottom * ty


def _smooth(x, lo, hi):
    t = np.clip((x - lo) / (hi - lo), 0.0, 1.0)
    return t * t * (3 - 2 * t)


def _edge_distance(key, reach):
    """Distance in texels to the nearest texel with another key, up to reach."""
    best = np.full(key.shape, reach + 1.0, dtype=np.float32)
    for dy in range(-reach, reach + 1):
        for dx in range(-reach, reach + 1):
            n = math.hypot(dx, dy)
            if n == 0 or n > reach:
                continue
            other = np.roll(np.roll(key, dy, 0), dx, 1) != key
            best = np.where(other & (n < best), n, best)
    return best


class Sheet:
    """One 64x32 sheet at 4x, as layers. Nothing here is a colour: the render turns it into one."""

    def __init__(self):
        shape = (HEIGHT, WIDTH)
        self.mat = np.full(shape, -1, dtype=np.int16)
        self.lift = np.zeros(shape, dtype=np.float32)     # overlay level: later paint over another material stands proud of it
        self.tone = np.zeros(shape, dtype=np.float32)     # added to the shading, in ramp steps
        self.bump = np.zeros(shape, dtype=np.float32)     # added height in quarter units
        self.emit = np.zeros(shape, dtype=np.float32)     # soft glow cells, rounded at render time
        self.trace = np.zeros(shape, dtype=np.float32)    # hard glowing lines and gems
        self.bloom = np.zeros(shape, dtype=np.float32)    # how far a glow spills into its surroundings
        self.ecol = np.zeros(shape + (3,), dtype=np.float32)
        self.bare = np.zeros(shape, dtype=bool)           # glow painted where nothing was: only the glow itself shows


class Part:
    """One box of the body: its four side faces as one strip, with the top and bottom faces above it.

    Faces are named r (the outer side: the wearer's right), f (front), l (the inner side) and b (back). x counts
    from the left edge of a face as you look at it, y from its top, both in 16px units and fractions of them.
    """

    def __init__(self, suit, sheet, x, y, w, d, h):
        self.suit, self.sheet = suit, sheet
        self.x, self.y, self.w, self.d, self.h = x, y, w, d, h
        self.start = {'r': 0, 'f': d, 'l': d + w, 'b': 2 * d + w}
        self.width = {'r': d, 'f': w, 'l': d, 'b': w}
        self.length = 2 * (w + d)
        self.azimuth = {'r': -90.0, 'f': 0.0, 'l': 90.0, 'b': 180.0}
        self.rs = slice((y + d) * S, (y + d + h) * S)
        self.cs = slice(x * S, (x + self.length) * S)
        columns, rows = self.length * S, h * S
        self.A = ((np.arange(columns) + 0.5) / S).astype(np.float32)[None, :]
        self.V = ((np.arange(rows) + 0.5) / S).astype(np.float32)[:, None]
        self.fid = np.zeros((1, columns), dtype=np.int8)
        self.xl = np.zeros((1, columns), dtype=np.float32)
        self.fw = np.ones((1, columns), dtype=np.float32)
        self.facemap = np.zeros(((d + h) * S, columns), dtype=np.int8)
        for face in 'rflb':
            c0, c1 = self.start[face] * S, (self.start[face] + self.width[face]) * S
            self.fid[0, c0:c1] = FACE_ID[face]
            self.xl[0, c0:c1] = (np.arange(c1 - c0) + 0.5) / S
            self.fw[0, c0:c1] = self.width[face]
            self.facemap[d * S:, c0:c1] = FACE_ID[face]
        self.facemap[:d * S, d * S:(d + w) * S] = 5
        self.facemap[:d * S, (d + w) * S:(d + 2 * w) * S] = 6

    # Windows: the texels of a box given in units, clipped to the face.

    def _window(self, ox, oy, width, height, x0, y0, x1, y1):
        c0, c1 = max(0, int(math.floor(x0 * S + 1e-6))), min(int(width * S), int(math.ceil(x1 * S - 1e-6)))
        r0, r1 = max(0, int(math.floor(y0 * S + 1e-6))), min(int(height * S), int(math.ceil(y1 * S - 1e-6)))
        if c0 >= c1 or r0 >= r1:
            return None
        rs = slice(int(oy * S) + r0, int(oy * S) + r1)
        cs = slice(int(ox * S) + c0, int(ox * S) + c1)
        X = ((np.arange(c0, c1) + 0.5) / S)[None, :]
        Y = ((np.arange(r0, r1) + 0.5) / S)[:, None]
        return rs, cs, X, Y

    def _face_window(self, face, x0, y0, x1, y1):
        return self._window(self.x + self.start[face], self.y + self.d, self.width[face], self.h, x0, y0, x1, y1)

    def _region_window(self, under, x0, y0, x1, y1):
        return self._window(self.x + self.d + (self.w if under else 0), self.y, self.w, self.d, x0, y0, x1, y1)

    def _put(self, rs, cs, mask, mat, tone=0.0, bump=0.0, lift=None):
        """Paints a material where mask is set. Over another material it stands one level proud unless lift says."""
        sh = self.sheet
        idx = self.suit.index(mat)
        old, level = sh.mat[rs, cs], sh.lift[rs, cs]
        if lift is None:
            new = np.where((old >= 0) & (old != idx), np.minimum(level + 1.0, 3.0), np.where(old >= 0, level, 0.0))
        else:
            new = lift
        sh.lift[rs, cs] = np.where(mask, new, level)
        sh.mat[rs, cs] = np.where(mask, idx, old)
        sh.tone[rs, cs] = np.where(mask, tone, sh.tone[rs, cs])
        sh.bump[rs, cs] = np.where(mask, bump, sh.bump[rs, cs])
        self._clear_glow(rs, cs, mask)

    def _clear_glow(self, rs, cs, mask):
        sh = self.sheet
        for layer in (sh.emit, sh.trace, sh.bloom):
            layer[rs, cs] = np.where(mask, 0.0, layer[rs, cs])
        sh.bare[rs, cs] = sh.bare[rs, cs] & ~mask

    def _cut(self, rs, cs, mask):
        sh = self.sheet
        sh.mat[rs, cs] = np.where(mask, -1, sh.mat[rs, cs])
        for layer in (sh.lift, sh.tone, sh.bump):
            layer[rs, cs] = np.where(mask, 0.0, layer[rs, cs])
        self._clear_glow(rs, cs, mask)

    def _glow(self, rs, cs, mask, colour, strength, bloom, soft):
        sh = self.sheet
        empty = mask & (sh.mat[rs, cs] < 0)
        sh.mat[rs, cs] = np.where(empty, 0, sh.mat[rs, cs])
        sh.bare[rs, cs] = sh.bare[rs, cs] | empty
        layer = sh.emit if soft else sh.trace
        layer[rs, cs] = np.where(mask, strength, layer[rs, cs])
        sh.bloom[rs, cs] = np.where(mask, bloom, sh.bloom[rs, cs])
        sh.ecol[rs, cs] = np.where(mask[..., None], np.array(colour, dtype=np.float32), sh.ecol[rs, cs])

    # The drawing API

    def px(self, face, x, y, mat, tone=0.0):
        return self.rect(face, x, y, x + 1, y + 1, mat, tone)

    def rect(self, face, x0, y0, x1, y1, mat, tone=0.0):
        w = self._face_window(face, x0, y0, x1, y1)
        if w:
            rs, cs, X, Y = w
            self._put(rs, cs, (X >= x0) & (X < x1) & (Y >= y0) & (Y < y1), mat, tone)
        return self

    def rows(self, y0, y1, mat, tone=0.0, faces='rflb'):
        for face in faces:
            self.rect(face, 0, y0, self.width[face], y1, mat, tone)
        return self

    def cut(self, face, x0, y0, x1, y1):
        w = self._face_window(face, x0, y0, x1, y1)
        if w:
            rs, cs, X, Y = w
            self._cut(rs, cs, (X >= x0) & (X < x1) & (Y >= y0) & (Y < y1))
        return self

    def top(self, mat, tone=0.0, x0=0, y0=0, x1=None, y1=None):
        w = self._region_window(False, x0, y0, self.w if x1 is None else x1, self.d if y1 is None else y1)
        if w:
            rs, cs, X, Y = w
            x1 = self.w if x1 is None else x1
            y1 = self.d if y1 is None else y1
            self._put(rs, cs, (X >= x0) & (X < x1) & (Y >= y0) & (Y < y1), mat, tone)
        return self

    def under(self, mat, tone=0.0):
        w = self._region_window(True, 0, 0, self.w, self.d)
        if w:
            self._put(w[0], w[1], np.ones(np.broadcast(w[2], w[3]).shape, dtype=bool), mat, tone)
        return self

    def has(self, face, x, y):
        w = self._face_window(face, x + 0.5, y + 0.5, x + 0.5 + 1e-3, y + 0.5 + 1e-3)
        if not w:
            return False
        return bool((self.sheet.mat[w[0], w[1]] >= 0).any())

    def glow(self, face, x, y, colour, bloom=1.0):
        """A cell that keeps its exact colour, rounds off against its neighbours and tints what is near it."""
        w = self._face_window(face, x, y, x + 1, y + 1)
        if w:
            rs, cs, X, Y = w
            self._glow(rs, cs, (X >= x) & (X < x + 1) & (Y >= y) & (Y < y + 1), rgb(colour), 1.0, bloom, True)
        return self

    def art(self, face, x, y, rows, key):
        """Stamps a little picture. key maps a character to a material name, (material, tone), a colour number that glows, or 'cut'.
        The edges of the picture are rounded off, so a diagonal reads as a line and not as steps."""
        height, width = len(rows), max(len(row) for row in rows)
        w = self._face_window(face, x, y, x + width, y + height)
        if not w:
            return self
        rs, cs, X, Y = w
        iu = np.clip(np.floor(X - x).astype(int), 0, width - 1)
        jv = np.clip(np.floor(Y - y).astype(int), 0, height - 1)
        inside = (X >= x) & (X < x + width) & (Y >= y) & (Y < y + height)
        chars = np.array([[ord(row[i]) if i < len(row) else 32 for i in range(width)] for row in rows])
        grid = chars[jv, iu]
        for ch in sorted(set(c for row in rows for c in row if c not in '. ')):
            mask = blur(((grid == ord(ch)) & inside).astype(np.float32), 1.1) > 0.5
            what = key[ch]
            if what == 'cut':
                self._cut(rs, cs, mask)
            elif isinstance(what, int):
                self._glow(rs, cs, mask, rgb(what), 1.0, 1.0, True)
            elif isinstance(what, tuple):
                self._put(rs, cs, mask, what[0], what[1])
            else:
                self._put(rs, cs, mask, what)
        return self

    def shade(self, change, mat=None, faces='rflb'):
        """Adds change(face, x, y, along) to the tone of every painted pixel, or only those of one material. along counts round the strip.
        It is asked once per 16px cell and softened, and a darker cell also sinks into the surface."""
        wanted = None if mat is None else self.suit.index(mat)
        for face in faces:
            cells = np.zeros((self.h, self.width[face]), dtype=np.float32)
            for y in range(self.h):
                for x in range(self.width[face]):
                    cells[y, x] = change(face, x, y, self.start[face] + x)
            delta = blur(np.kron(cells, np.ones((S, S), dtype=np.float32)), 1.0)
            w = self._face_window(face, 0, 0, self.width[face], self.h)
            rs, cs = w[0], w[1]
            here = self.sheet.mat[rs, cs]
            use = here >= 0 if wanted is None else here == wanted
            self.sheet.tone[rs, cs] += np.where(use, delta, 0.0)
            self.sheet.bump[rs, cs] += np.where(use, delta * 0.9, 0.0)
        return self

    # Fine work: lines, discs and polygons in fractions of a unit.

    def line(self, face, x0, y0, x1, y1, mat, width=0.25, tone=0.0):
        """A line of the given width, which is never thinner than one texel (a quarter unit)."""
        r = max(width, 0.25) / 2 + 0.02
        w = self._face_window(face, min(x0, x1) - r, min(y0, y1) - r, max(x0, x1) + r, max(y0, y1) + r)
        if w:
            rs, cs, X, Y = w
            self._put(rs, cs, _segment_mask(X, Y, x0, y0, x1, y1) <= r * r, mat, tone)
        return self

    def disc(self, face, x, y, r, mat, tone=0.0):
        w = self._face_window(face, x - r, y - r, x + r, y + r)
        if w:
            rs, cs, X, Y = w
            self._put(rs, cs, (X - x) ** 2 + (Y - y) ** 2 <= r * r, mat, tone)
        return self

    def poly(self, face, points, mat, tone=0.0):
        """Fills a polygon given as (x, y) corners."""
        w = self._poly_window(face, points)
        if w:
            self._put(w[0], w[1], w[2], mat, tone)
        return self

    def cutpoly(self, face, points):
        """Cuts a polygon out of the silhouette: slits, notches, angled openings."""
        w = self._poly_window(face, points)
        if w:
            self._cut(w[0], w[1], w[2])
        return self

    def _poly_window(self, face, points):
        xs, ys = [p[0] for p in points], [p[1] for p in points]
        w = self._face_window(face, min(xs), min(ys), max(xs), max(ys))
        if not w:
            return None
        rs, cs, X, Y = w
        inside = np.zeros(np.broadcast(X, Y).shape, dtype=bool)
        for (xa, ya), (xb, yb) in zip(points, points[1:] + points[:1]):
            if ya == yb:
                continue
            crossing = (ya > Y) != (yb > Y)
            inside ^= crossing & (X < xa + (Y - ya) * (xb - xa) / (yb - ya))
        return rs, cs, inside


def _segment_mask(X, Y, x0, y0, x1, y1):
    """Squared distance from every point to a segment."""
    dx, dy = x1 - x0, y1 - y0
    length = dx * dx + dy * dy
    t = np.clip(((X - x0) * dx + (Y - y0) * dy) / length, 0.0, 1.0) if length > 0 else 0.0
    return (X - (x0 + t * dx)) ** 2 + (Y - (y0 + t * dy)) ** 2


class Suit:
    """A whole set: the sheets, the parts painted on them and the materials in use."""

    def __init__(self, name):
        self.name = name
        self.rng = random.Random(name)
        self.seed = zlib.crc32(name.encode())
        self.first, self.second, self.third = Sheet(), Sheet(), Sheet()
        self.materials = []
        self.names = {}
        self.head = Part(self, self.first, 0, 0, 8, 8, 8)
        self.hat = Part(self, self.first, 32, 0, 8, 8, 8)
        self.body = Part(self, self.first, 16, 16, 8, 4, 12)
        self.arm = Part(self, self.first, 40, 16, 4, 4, 12)
        self.foot = Part(self, self.first, 0, 16, 4, 4, 12)
        self.waist = Part(self, self.second, 16, 16, 8, 4, 12)
        self.leg = Part(self, self.second, 0, 16, 4, 4, 12)
        # The wing of the elytra model: a box 10 wide, 20 tall and 2 deep. b is the side seen from behind, f the lining.
        self.wing = Part(self, self.third, 22, 0, 10, 2, 20)
        self.wing.azimuth = {'r': -50.0, 'f': 10.0, 'l': 50.0, 'b': -10.0}
        self.parts = [self.head, self.hat, self.body, self.arm, self.foot, self.waist, self.leg]

    def mat(self, name, colour, shine=0.0, grit=0.3, depth=1.0):
        """Declares a material. shine makes the lights whiter and adds a specular streak (metal), grit is how uneven the surface is."""
        self.names[name] = len(self.materials)
        self.materials.append({'tones': np.array(ramp(colour, shine, depth), dtype=np.float32), 'grit': grit, 'shine': shine})
        return self

    def index(self, name):
        if name not in self.names:
            raise KeyError(self.name + ' has no material ' + name)
        return self.names[name]

    def next_seed(self):
        return self.rng.randrange(1, 1 << 30)

    def images(self):
        return [_render(self, self.first, self.parts[:5]), _render(self, self.second, self.parts[5:7])]

    def wings(self):
        """The wing sheet, or None when nothing was painted on s.wing."""
        if not (self.third.mat >= 0).any():
            return None
        return _render(self, self.third, [self.wing])


# The render: layers in, lit surface out.

def _render(suit, sheet, parts):
    mats = suit.materials
    tones = np.array([m['tones'] for m in mats], dtype=np.float32) if mats else np.zeros((1, STEPS, 3), dtype=np.float32)
    grit = np.array([m['grit'] for m in mats] or [0.0], dtype=np.float32)
    shine = np.array([m['shine'] for m in mats] or [0.0], dtype=np.float32)
    colour = np.zeros((HEIGHT, WIDTH, 3), dtype=np.float32)
    alpha = np.zeros((HEIGHT, WIDTH), dtype=bool)
    for part in parts:
        _render_part(suit, sheet, part, tones, grit, shine, colour, alpha)
    pixels = np.zeros((HEIGHT, WIDTH, 4), dtype=np.uint8)
    # Colour under the see-through texels is whatever is nearest, so filtering never pulls in a dark fringe.
    filled, solid = colour.copy(), alpha.copy()
    for _ in range(3):
        for shift in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            near = np.roll(solid, shift, (0, 1))
            take = ~solid & near
            filled[take] = np.roll(filled, shift, (0, 1))[take]
            solid = solid | take
    pixels[..., :3] = np.clip(filled, 0, 255).astype(np.uint8)
    pixels[..., 3] = np.where(alpha, 255, 0)
    return Image.fromarray(pixels, 'RGBA')


def _render_part(suit, sheet, part, tones, grit, shine, colour, alpha):
    pad = 8
    rs = slice(part.y * S, (part.y + part.d + part.h) * S)
    cs = slice(part.x * S, (part.x + part.length) * S)

    def grab(layer, fill=0):
        return np.pad(layer[rs, cs], pad, constant_values=fill)

    m = grab(sheet.mat, -1)
    solid = m >= 0
    if not solid.any():
        return
    lift, tone, bump = grab(sheet.lift), grab(sheet.tone), grab(sheet.bump)
    emit, trace, bloom, bare = grab(sheet.emit), grab(sheet.trace), grab(sheet.bloom), grab(sheet.bare, False)
    ecol = np.pad(sheet.ecol[rs, cs], ((pad, pad), (pad, pad), (0, 0)))
    fm = np.pad(part.facemap, pad)
    rows, cols = m.shape
    yy, xx = np.mgrid[0:rows, 0:cols].astype(np.float32)

    # Height: the overlay level plus a round bevel inside every patch plus whatever the ops raised or sank.
    key = np.where(solid, fm.astype(np.int32) * 4096 + (m + 1) * 16 + np.rint(lift * 2).astype(np.int32), 0)
    distance = _edge_distance(key, 4)
    t = np.clip((distance - 0.5) / 3.0, 0, 1)
    dome = DOME * np.sqrt(1 - (1 - t) ** 2)
    height = np.where(solid, LIFT * lift + dome + bump, OUTSIDE)
    smooth = blur(height, 0.6)
    gy, gx = np.gradient(smooth)
    light_dir = np.array([-0.5, -0.86])
    slope = -(gx * light_dir[0] + gy * light_dir[1])
    lit = np.clip(slope * 0.5, -2.1, 2.1)
    cavity = np.clip(blur(height, 2.5) - smooth, 0, 3) * 0.55
    level = np.where(solid, lift * LIFT, -LIFT * 1.5)
    cast = np.clip(blur(np.roll(level, (2, 1), (0, 1)), 0.7) - level, 0, 4) * 0.5

    # The rounded body: every strip is a cylinder with the light a little to the wearer's right of the front.
    strip_rows, strip_cols = part.h * S, part.length * S
    face_ids = part.fid[0]
    azimuth = np.array([0.0] + [part.azimuth[f] for f in 'rflb'])[face_ids]
    across = part.xl[0] / part.fw[0]
    angle = np.deg2rad(azimuth + (across - 0.5) * 54.0)
    diffuse = 0.5 * (1 + np.cos(angle - math.radians(LIGHT_AZIMUTH))) - 0.5
    yf = (np.arange(strip_rows) + 0.5) / strip_rows
    geo = np.zeros((rows, cols), dtype=np.float32)
    nx0, ny0 = np.zeros_like(geo), np.zeros_like(geo)
    nz0 = np.ones_like(geo)
    r0, c0 = pad + part.d * S, pad
    geo[r0:r0 + strip_rows, c0:c0 + strip_cols] = 1.1 * diffuse[None, :] + (0.5 - yf)[:, None] * 0.55 - 0.2
    phi = np.deg2rad((across - 0.5) * 54.0)
    nx0[r0:r0 + strip_rows, c0:c0 + strip_cols] = np.sin(phi)[None, :]
    nz0[r0:r0 + strip_rows, c0:c0 + strip_cols] = np.cos(phi)[None, :]
    ny0[r0:r0 + strip_rows, c0:c0 + strip_cols] = ((yf - 0.5) * 0.5)[:, None]
    geo[fm == 5] = 0.95
    geo[fm == 6] = -1.2
    face_weight = np.zeros_like(geo)
    for face, weight in (('r', 0.8), ('f', 1.0), ('l', 0.45), ('b', 0.35)):
        face_weight[fm == FACE_ID[face]] = weight
    face_weight[(fm == 5)] = 0.6

    # Surface grain from the material, and the metal streak.
    seed = suit.seed % 100000
    mi = np.where(solid, m, 0)
    g = grit[mi] * solid
    n1 = vnoise(xx, yy, 6.0, 6.0, seed + 1)
    n2 = vnoise(xx, yy, 2.5, 2.5, seed + 2)
    n3 = _hash(xx, yy, seed + 3)
    texture = g * ((n1 - 0.5) * 1.5 + (n2 - 0.5) * 1.0 + (n3 - 0.5) * 0.5)
    sm = np.clip(shine[mi] * 1.8, 0, 1.4) * solid
    spec = np.zeros_like(geo)
    if (sm > 0).any():
        nx, ny, nz = nx0 - gx * 0.35, ny0 - gy * 0.35, nz0
        norm = np.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6
        half = np.array([-0.28, -0.40, 0.87])
        half /= np.linalg.norm(half)
        facing = np.clip((nx * half[0] + ny * half[1] + nz * half[2]) / norm, 0, 1) ** 28
        across_map = np.zeros_like(geo)
        across_map[r0:r0 + strip_rows, c0:c0 + strip_cols] = across[None, :]
        down = np.zeros_like(geo)
        down[r0:r0 + strip_rows, c0:c0 + strip_cols] = yf[:, None]
        along = across_map * 0.8 + down * 0.45
        band = np.exp(-((along - 0.30) / 0.04) ** 2) + 0.5 * np.exp(-((along - 0.66) / 0.03) ** 2)
        brushed = vnoise(xx, yy, 16.0, 0.6, seed + 4) - 0.5
        spec = sm * face_weight * (facing * 1.6 + band * (0.55 + 0.9 * n1) * 1.1) + sm * brushed * 0.32

    total = geo + tone + lit - cavity - cast + texture + spec
    x = np.clip(total + MIDDLE, 0, STEPS - 1 - 1e-4)
    i = x.astype(np.int32)
    f = (x - i)[..., None]
    rgb_out = tones[mi, i] * (1 - f) + tones[mi, i + 1] * f
    rgb_out += ((n3 - 0.5) * 3.0)[..., None]

    # Glow: rounded cells and hard traces keep their colour, and the bloom tints what is near.
    cell = _smooth(blur(emit, 0.9), 0.38, 0.62)
    core = np.maximum(cell, trace)
    halo_weight = blur(np.maximum(emit, trace) * bloom, 3.2)
    mass = blur(np.maximum(emit, trace), 3.2) + 1e-4
    halo_colour = blur(ecol * np.maximum(emit, trace)[..., None], 3.2, (0, 1)) / mass[..., None]
    halo = np.clip(halo_weight * 2.6, 0, 0.8) * 0.6
    rgb_out = rgb_out * (1 - halo[..., None]) + halo_colour * halo[..., None]
    own = blur(ecol * np.maximum(emit, trace)[..., None], 1.0, (0, 1)) / (blur(np.maximum(emit, trace), 1.0)[..., None] + 1e-4)
    own = np.where(trace[..., None] > 0, ecol, own)
    rgb_out = rgb_out * (1 - core[..., None]) + own * core[..., None]
    visible = solid & (~bare | (core > 0.5))

    inner = (slice(pad, rows - pad), slice(pad, cols - pad))
    colour[rs, cs] = rgb_out[inner]
    alpha[rs, cs] = visible[inner]


# Fields: the strip of a part, with the texels an op may touch.

class _Field:
    def __init__(self, part, faces='rflb', mat=None, rows=None):
        self.part = part
        self.sheet = part.sheet
        self.rs, self.cs = part.rs, part.cs
        shape = (part.h * S, part.length * S)
        area = np.broadcast_to(np.isin(part.fid, [FACE_ID[f] for f in faces if f in FACE_ID]), shape)
        if rows is not None:
            area = area & (part.V >= rows[0]) & (part.V < rows[1])
        self.area = area
        painted = self.sheet.mat[self.rs, self.cs]
        self.ok = area & ((painted >= 0) if mat is None else (painted == part.suit.index(mat)))
        self.A, self.V = part.A, part.V
        self.xl, self.fw = part.xl, part.fw
        self.shape = shape
        self.seed = part.suit.next_seed()

    def noise(self, fa, fv, offset=0):
        """Value noise over the strip that closes up round the part."""
        return vnoise(self.A, self.V, fa, fv, self.seed + offset, wrap=self.part.length)

    def add(self, tone=0.0, bump=0.0, where=None):
        use = self.ok if where is None else self.ok & where
        self.sheet.tone[self.rs, self.cs] += np.where(use, tone, 0.0)
        self.sheet.bump[self.rs, self.cs] += np.where(use, bump, 0.0)

    def canvas(self, kind=bool):
        return np.zeros(self.shape, dtype=kind)

    def paint(self, mask, mat, tone=0.0, bump=0.0, lift=None):
        """Paints a material where the mask is set, inside the area, over any material."""
        self.part._put(self.rs, self.cs, mask & self.area, mat, tone, bump, lift)

    def ink(self, mask, ink, tone, bump):
        """Draws a mask: in another material if given, otherwise by raising or sinking the surface itself."""
        mask = mask & self.ok
        if ink is None:
            self.add(tone, bump, mask)
        else:
            self.paint(mask, ink, tone, bump)

    def glow(self, mask, colour, strength=1.0, bloom=0.5, soft=False):
        use = mask & self.ok
        self.part._glow(self.rs, self.cs, use, rgb(colour), strength, bloom, soft)

    def polyline(self, canvas, points, width):
        for p0, p1 in zip(points, points[1:]):
            _stroke(canvas, p0, p1, width)

    def disc(self, canvas, a, v, r):
        _stroke(canvas, (a, v), (a, v), r * 2)


def _stroke(canvas, p0, p1, width):
    """Draws a line of the given width (units, never under one texel) into a boolean canvas in strip coordinates."""
    r = max(width, 0.25) / 2 + 0.02
    rows, cols = canvas.shape
    c0, c1 = max(0, int(math.floor((min(p0[0], p1[0]) - r) * S))), min(cols, int(math.ceil((max(p0[0], p1[0]) + r) * S)))
    r0, r1 = max(0, int(math.floor((min(p0[1], p1[1]) - r) * S))), min(rows, int(math.ceil((max(p0[1], p1[1]) + r) * S)))
    if c0 >= c1 or r0 >= r1:
        return
    X = ((np.arange(c0, c1) + 0.5) / S)[None, :]
    Y = ((np.arange(r0, r1) + 0.5) / S)[:, None]
    canvas[r0:r1, c0:c1] |= _segment_mask(X, Y, p0[0], p0[1], p1[0], p1[1]) <= r * r


# Surface patterns. Each one changes the tone and the height of one material on a part.

def plates(part, mat, seams, faces='rflb'):
    """Horizontal plates: a deep groove on the rows given, a bright ridge under each, every plate domed and shadowed by the one above."""
    f = _Field(part, faces, mat)
    V = f.V
    seams = sorted(seams)
    groove = np.zeros_like(V)
    ridge = np.zeros_like(V)
    for y in seams:
        groove += np.exp(-((V - (y + 0.4)) / 0.14) ** 2)
        ridge += np.exp(-((V - (y + 1.05)) / 0.17) ** 2)
    edges = np.array([-1.0] + [y + 1.0 for y in seams])
    ends = np.array([y for y in seams] + [part.h + 0.0])
    index = np.clip(np.searchsorted(ends, V - 0.5, side='right'), 0, len(edges) - 1)
    lo, hi = edges[index], ends[index]
    frac = np.clip((V - lo) / np.maximum(hi - lo, 0.5), 0, 1)
    hammer = f.noise(0.35, 0.35, 5) - 0.5
    f.add(tone=-1.4 * groove + 0.55 * ridge + 0.5 * (0.5 - frac) + 0.2 * hammer,
          bump=-5.0 * groove + 2.2 * ridge + 1.6 * np.sin(np.pi * frac) + 0.9 * hammer)


def scales(part, mat, strength=1.0, faces='rflb'):
    """Overlapping rounded scales, two units wide, each row shifted by half a scale and lying over the one below."""
    f = _Field(part, faces, mat)
    A, V = f.A, f.V
    pitch_x, pitch_y, rx, ry = 2.0, 1.0, 1.1, 1.45
    rows = np.floor(V / pitch_y).astype(int)
    r2 = []
    for j in (rows - 1, rows, rows + 1):
        cy = (j + 0.5) * pitch_y
        shift = 0.5 * (j % 2) * pitch_x
        i = np.round((A - shift) / pitch_x)
        cx = i * pitch_x + shift
        r2.append(((A - cx) / rx) ** 2 + ((V - cy) / ry) ** 2)
    stack = np.stack([np.broadcast_to(r, f.shape) for r in r2])
    covered = stack < 1.0
    first = np.argmax(covered, axis=0)
    any_cover = covered.any(axis=0)
    chosen = np.take_along_axis(stack, first[None], 0)[0]
    above = np.take_along_axis(stack, np.clip(first - 1, 0, 2)[None], 0)[0]
    above = np.where(first > 0, above, 9.0)
    dome_h = np.sqrt(np.clip(1 - chosen, 0, 1))
    shadow = np.clip(1 - np.abs(above - 1.18) / 0.34, 0, 1)
    ids = (np.floor(A / pitch_x) * 7 + np.floor(V)) % 5
    sparkle = (ids / 4.0 - 0.5) * 0.5
    f.add(tone=strength * (np.where(any_cover, 0.55 * dome_h - 0.25, -0.5) - 0.85 * shadow + sparkle),
          bump=strength * (np.where(any_cover, 2.3 * dome_h + 0.6, 0.0) - 1.4 * shadow))


def weave(part, mat, strength=1.0, faces='rflb'):
    """Plain weave, threads three texels wide, each passing over and under the next."""
    f = _Field(part, faces, mat)
    p = 0.75
    iu, iv = np.floor(f.A / p), np.floor(f.V / p)
    over_weft = ((iu + iv) % 2) == 0
    fu, fv = (f.A / p) % 1.0, (f.V / p) % 1.0
    weft = np.sin(np.pi * fv)
    warp = np.sin(np.pi * fu)
    h = np.where(over_weft, weft, warp)
    f.add(tone=strength * (0.55 * (h - 0.5) + np.where(over_weft, 0.08, -0.08)), bump=strength * 0.9 * h)


def grain(part, mat, strength=1.0, faces='rflb'):
    """Upright streaks that keep their tone down the part, as bark and planks do, with pores and a few knots."""
    f = _Field(part, faces, mat)
    streak = f.noise(0.3, 5.0, 1) - 0.5
    long = f.noise(0.9, 9.0, 2) - 0.5
    pores = (f.noise(0.25, 0.4, 3) > 0.86).astype(np.float32)
    tone = streak * 1.1 + long * 1.0 - 0.8 * pores
    bump = streak * 2.0 + long * 1.2 - 1.2 * pores
    rng = part.suit.rng
    for _ in range(3):
        ka, kv = rng.uniform(0, part.length), rng.uniform(1, max(2, part.h - 1))
        r = np.sqrt(((f.A - ka) / 0.8) ** 2 + ((f.V - kv) / 1.5) ** 2)
        ring = np.sin(r * 8.0) * np.exp(-r * 0.9)
        tone = tone + 0.9 * ring - 1.0 * np.exp(-r * r * 2.5)
        bump = bump + 1.2 * ring - 1.6 * np.exp(-r * r * 2.5)
    f.add(tone=strength * tone, bump=strength * bump)


def ribbed(part, mat, strength=1.0, faces='rflb'):
    """Upright ridges two units apart, round on top, with a fine line along each."""
    f = _Field(part, faces, mat)
    wobble = (f.noise(2.5, 3.0, 1) - 0.5) * 0.35
    phase = np.cos((f.A + wobble) * np.pi)
    f.add(tone=strength * (0.55 * phase + 0.08 * np.sin((f.A + wobble) * 2 * np.pi * 4)), bump=strength * (2.0 * phase))


def mottled(part, mat, strength=1.0, faces='rflb'):
    """Soft blotches in three sizes, for hide, stone and anything that grew."""
    f = _Field(part, faces, mat)
    big, mid, fine = f.noise(2.2, 2.2, 1) - 0.5, f.noise(1.0, 1.0, 2) - 0.5, f.noise(0.4, 0.4, 3) - 0.5
    f.add(tone=strength * (big * 1.8 + mid * 1.1 + fine * 0.6), bump=strength * (big * 1.2 + mid * 1.6 + fine * 1.2))


def cracks(part, mat, count, faces='rflb'):
    """Thin dark cracks that wander down the part and branch, each with a lit lip."""
    f = _Field(part, faces, mat)
    canvas = f.canvas()
    rng = part.suit.rng
    for _ in range(count):
        a, v = rng.uniform(0, part.length), rng.uniform(0, max(1.0, part.h - 3))
        heading = math.pi / 2 + rng.uniform(-0.5, 0.5)
        points = [(a, v)]
        for step in range(rng.randrange(14, 26)):
            heading += rng.uniform(-0.55, 0.55)
            heading = math.pi / 2 + max(-0.9, min(0.9, heading - math.pi / 2))
            a, v = a + math.cos(heading) * 0.2, v + math.sin(heading) * 0.2
            points.append((a % part.length, v))
            if step in (6, 11) and rng.random() < 0.6:
                branch = [points[-1]]
                h2 = heading + rng.choice((-0.9, 0.9))
                for _ in range(rng.randrange(4, 9)):
                    h2 += rng.uniform(-0.4, 0.4)
                    branch.append(((branch[-1][0] + math.cos(h2) * 0.18) % part.length, branch[-1][1] + math.sin(h2) * 0.18))
                f.polyline(canvas, branch, 0.2)
        f.polyline(canvas, points, 0.2)
    f.add(tone=-1.5, bump=-2.4, where=canvas)
    lip = blur(canvas.astype(np.float32), 1.1) > 0.12
    f.add(tone=0.25, bump=0.0, where=lip & ~canvas)


def speckle(part, mat, count, amount, faces='rflb'):
    """Round spots pushed lighter or darker and up or down: studs, pits and flecks."""
    f = _Field(part, faces, mat)
    rng = part.suit.rng
    tone, bump = np.zeros(f.shape, dtype=np.float32), np.zeros(f.shape, dtype=np.float32)
    for _ in range(count):
        a, v, r = rng.uniform(0, part.length), rng.uniform(0, part.h), rng.uniform(0.3, 0.55)
        d2 = ((f.A - a) ** 2 + (f.V - v) ** 2) / (r * r)
        blob = np.clip(1 - d2, 0, 1)
        tone += amount * np.sqrt(blob)
        bump += amount * 2.4 * np.sqrt(blob)
    f.add(tone=tone, bump=bump)


def folds(part, mat, strength=1.0, faces='rflb'):
    """Cloth: long soft creases that fall from top to bottom and fan out towards the hem."""
    f = _Field(part, faces, mat)
    warp = (f.noise(3.0, 4.0, 1) - 0.5) * 1.4
    fan = 1 + f.V / max(part.h, 1) * 0.25
    wave = np.sin((f.A * fan + warp) * 2 * np.pi / 1.7 + f.noise(5.0, 5.0, 2) * 2.0)
    pinch = 1 - 2 * np.abs(np.sin((f.A * fan + warp * 0.8) * np.pi / 2.3 + 1.0))
    depth = 0.5 + f.noise(2.5, 5.0, 3)
    f.add(tone=strength * depth * (0.55 * wave + 0.35 * pinch), bump=strength * depth * (1.6 * wave + 1.1 * pinch))


def leather(part, mat, strength=1.0, faces='rflb'):
    """Pebbled leather: small cells with dark creases between them, and a few long wrinkles."""
    f = _Field(part, faces, mat)
    cells = max(1, int(round(part.length / 0.62)))
    size = part.length / cells
    gx, gy = f.A / size, f.V / size
    ix, iy = np.floor(gx), np.floor(gy)
    best, second, cell = np.full(f.shape, 9.0), np.full(f.shape, 9.0), np.zeros(f.shape)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            cx, cy = ix + dx, iy + dy
            px = cx + _hash(cx % cells, cy, f.seed) * 0.8 + 0.1
            py = cy + _hash(cx % cells, cy, f.seed + 7) * 0.8 + 0.1
            d = np.hypot(gx - px, gy - py)
            closer = d < best
            second = np.where(closer, best, np.minimum(second, d))
            cell = np.where(closer, _hash(cx % cells, cy, f.seed + 13), cell)
            best = np.minimum(best, d)
    crease = np.clip((second - best) / 0.22, 0, 1)
    wrinkle = np.abs(f.noise(1.5, 2.5, 4) - 0.5)
    f.add(tone=strength * (-0.85 * (1 - crease) + (cell - 0.5) * 0.5 - 1.0 * np.clip(0.07 - wrinkle, 0, 0.07) * 12),
          bump=strength * (1.4 * crease - 1.0 + (cell - 0.5) * 0.6))


# Patterns drawn on a surface. ink is the material the pattern is painted in; without it the surface itself is raised or sunk.

def filigree(part, mat, ink=None, strength=1.0, faces='rflb', rows=None):
    """Scrolling vines with curled ends and beads, in bands down the part."""
    f = _Field(part, faces, mat, rows)
    canvas = f.canvas()
    rng = part.suit.rng
    top, bottom = rows if rows else (0.0, float(part.h))
    period, amplitude, curl = 3.2, 0.5, 0.62
    y = top + 1.1
    while y < bottom - 0.4:
        phase = rng.uniform(0, 2 * math.pi)
        vine = [(k * 0.08, y + amplitude * math.sin(2 * math.pi * k * 0.08 / period + phase)) for k in range(int(part.length / 0.08) + 1)]
        f.polyline(canvas, vine, 0.3)
        peaks = int(part.length / (period / 2)) + 1
        for n in range(peaks):
            a = (n * period / 2 + period / 4 - phase * period / (2 * math.pi)) % part.length
            slope = math.sin(2 * math.pi * a / period + phase)
            sign = 1 if slope > 0 else -1
            peak = y + amplitude * slope
            centre = (a, peak + sign * curl)
            way = 1 if n % 2 else -1
            start = -sign * math.pi / 2
            spiral = []
            for k in range(30):
                theta = k * 0.24
                radius = curl * (1 - theta / (2 * math.pi * 1.2))
                spiral.append((centre[0] + radius * math.cos(start + way * theta), centre[1] + radius * math.sin(start + way * theta)))
            f.polyline(canvas, spiral, 0.28)
            f.disc(canvas, centre[0], centre[1], 0.14)
        y += 3.0
    f.ink(canvas, ink, 0.55 * strength, 2.0 * strength)


def engraving(part, mat, ink=None, inset=0.7, pattern='border', faces='rflb', rows=None):
    """Etched lines sunk into the surface. border: a double line inset from the edge. hatch: diagonal lines. waves: flowing lines."""
    f = _Field(part, faces, mat, rows)
    top, bottom = rows if rows else (0.0, float(part.h))
    edge = np.minimum(np.minimum(f.xl, f.fw - f.xl), np.minimum(f.V - top, bottom - f.V))
    lines = f.canvas()
    if pattern == 'border':
        lines = (np.abs(edge - inset) < 0.13) | ((np.abs(edge - inset - 0.5) < 0.1) & (((f.A + f.V) * 4) % 1.0 < 0.6))
        corner = (np.minimum(f.xl, f.fw - f.xl) < inset + 0.55) & (np.minimum(f.V - top, bottom - f.V) < inset + 0.55)
        lines |= corner & (np.abs(edge - inset - 0.18) < 0.1)
    elif pattern == 'hatch':
        inner = edge > inset + 0.2
        lines = (((f.A + f.V) * 1.25) % 1.0 < 0.3) & inner
        lines |= np.abs(edge - inset) < 0.13
    elif pattern == 'waves':
        inner = edge > inset
        lines = ((f.V + 0.28 * np.sin(f.A * 2 * np.pi / 1.5) - top) * 2.0 % 1.0 < 0.26) & inner
    else:
        raise ValueError('unknown engraving pattern ' + pattern)
    f.ink(lines & f.area, ink, -0.9, -2.0)


def chevrons(part, mat, ink=None, size=1.6, width=0.45, faces='rflb', rows=None, up=False):
    """Stacked V bands, centred on every face. size is the pitch down the part, width the share of it that is band."""
    f = _Field(part, faces, mat, rows)
    slope = 0.9 * (-1 if up else 1)
    phase = ((f.V + np.abs(f.xl - f.fw / 2) * slope) / size) % 1.0
    band = phase < width
    profile = np.sin(np.pi * np.clip(phase / width, 0, 1))
    f.ink(band, ink, 0.4, 2.0)
    f.add(tone=0.3 * profile - 0.45 * (~band), bump=0.0)


def hexmesh(part, mat, ink=None, size=1.1, faces='rflb', rows=None, depth=1.0):
    """A honeycomb: raised cell walls round slightly sunk cells."""
    f = _Field(part, faces, mat, rows)
    x, y = f.xl / size, f.V / size
    # Pointy hexes: axial coordinates by rounding in cube space.
    q = (math.sqrt(3) / 3 * x - 1 / 3 * y)
    r = 2 / 3 * y
    cx, cz = q, r
    cy = -cx - cz
    rx, ry, rz = np.round(cx), np.round(cy), np.round(cz)
    dx, dy, dz = np.abs(rx - cx), np.abs(ry - cy), np.abs(rz - cz)
    fix_x = (dx > dy) & (dx > dz)
    fix_y = ~fix_x & (dy > dz)
    rx = np.where(fix_x, -ry - rz, rx)
    rz = np.where(~fix_x & ~fix_y, -rx - ry, rz)
    centre_x = size * math.sqrt(3) * (rx + rz / 2)
    centre_y = size * 1.5 * rz
    px, py = f.xl - centre_x, f.V - centre_y
    apothem = size * math.sqrt(3) / 2
    k = np.maximum(np.abs(px), np.maximum(np.abs(px * 0.5 + py * math.sqrt(3) / 2), np.abs(-px * 0.5 + py * math.sqrt(3) / 2))) / apothem
    wall = k > 1 - 0.2 / size
    seed = _hash(rx % 64, rz % 64, f.seed)
    f.ink(wall, ink, 0.45, 1.8 * depth)
    f.add(tone=np.where(wall, 0.0, -0.35 + 0.35 * (seed - 0.5) - 0.35 * k), bump=np.where(wall, 0.0, -0.8 * depth * k))


def circuitry(part, mat, glow=0x4FF8FF, density=1.0, faces='rflb', rows=None):
    """Glowing traces routed at right angles with 45 degree corners, ending in pads, in a shallow trench."""
    f = _Field(part, faces, mat, rows)
    rng = part.suit.rng
    lines, pads = f.canvas(), f.canvas()
    top, bottom = rows if rows else (0.0, float(part.h))
    chamfer = 0.4
    for face in faces:
        a0, a1 = part.start[face] + 0.5, part.start[face] + part.width[face] - 0.5
        paths = max(1, int((a1 - a0) * (bottom - top) * density / 7))
        for _ in range(paths):
            a = a0 + rng.randrange(0, max(1, int(a1 - a0)) + 1) * 1.0
            v = top + 0.5 + rng.randrange(0, max(1, int(bottom - top - 1)) + 1) * 1.0
            a, v = min(a, a1), min(v, bottom - 0.5)
            heading = rng.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
            corners = [(a, v)]
            for _ in range(rng.randrange(2, 5)):
                run = rng.choice((1.0, 1.5, 2.0, 2.5))
                a, v = a + heading[0] * run, v + heading[1] * run
                a, v = min(max(a, a0), a1), min(max(v, top + 0.5), bottom - 0.5)
                corners.append((a, v))
                turn = rng.choice((-1, 1))
                heading = (-heading[1] * turn, heading[0] * turn)
            path = [corners[0]]
            for i in range(1, len(corners) - 1):
                (xa, ya), (xb, yb), (xc, yc) = corners[i - 1], corners[i], corners[i + 1]
                lead = min(chamfer, math.hypot(xb - xa, yb - ya) / 2)
                lag = min(chamfer, math.hypot(xc - xb, yc - yb) / 2)
                da = math.hypot(xb - xa, yb - ya) or 1.0
                dc = math.hypot(xc - xb, yc - yb) or 1.0
                path.append((xb - (xb - xa) / da * lead, yb - (yb - ya) / da * lead))
                path.append((xb + (xc - xb) / dc * lag, yb + (yc - yb) / dc * lag))
            path.append(corners[-1])
            f.polyline(lines, path, 0.2)
            f.disc(pads, path[-1][0], path[-1][1], 0.3)
            f.disc(pads, path[0][0], path[0][1], 0.22)
    trench = blur((lines | pads).astype(np.float32), 0.9) > 0.1
    f.add(tone=-0.55, bump=-0.9, where=trench)
    f.glow(lines, glow, 0.8, 0.3)
    f.glow(pads, glow, 1.0, 0.9)


def fur(part, mat, y0, y1, faces='rflb', tufts=0.9, tone=0.0):
    """A fur trim over rows y0 to y1: strands in several tones that are darker at the root, with a tufted lower edge cut into the silhouette."""
    for face in faces:
        part.rect(face, 0, y0, part.width[face], y1, mat, tone)
    f = _Field(part, faces, mat, (y0, y1))
    rng = part.suit.rng
    strand_tone, strand_bump = np.zeros(f.shape, dtype=np.float32), np.zeros(f.shape, dtype=np.float32)
    count = int(part.length * (y1 - y0) * 22)
    span = max(y1 - y0, 0.5)
    for _ in range(count):
        a, v = rng.uniform(0, part.length), rng.uniform(y0 - 0.3, y1 - 0.3)
        length = rng.uniform(0.7, 1.6)
        lean = rng.uniform(-0.35, 0.35)
        shade = rng.choice((-0.7, -0.3, 0.25, 0.55, 0.9))
        pts = [(a + lean * length * t * t, v + length * t) for t in (0, 0.35, 0.7, 1.0)]
        for q0, q1 in zip(pts, pts[1:]):
            mask = f.canvas()
            _stroke(mask, q0, q1, 0.2)
            root = (q0[1] - y0) / span
            strand_tone[mask] = shade + 0.6 * (root - 0.3)
            strand_bump[mask] = shade * 1.8
    f.add(tone=strand_tone, bump=strand_bump)
    xs, position = [0.0], 0.0
    while position < part.length:
        position += rng.uniform(0.3, 0.7)
        xs.append(position)
    heights = [y1 - tufts * (rng.random() ** 0.8) for _ in xs]
    heights[-1] = heights[0]
    for face in faces:
        w = part._face_window(face, 0, y0, part.width[face], y1)
        if w:
            rs, cs, X, Y = w
            part._cut(rs, cs, Y >= np.interp(X + part.start[face], xs, heights))


def feathers(part, mat, rows, size=2.0, faces='rflb', alt=None, shaft=True):
    """Rows of overlapping feathers with a shaft and barbs, laid from the lowest row up so each covers the one below.
    alt is a second material for every other row."""
    y0, y1 = rows
    f = _Field(part, faces, None, rows)
    rng = part.suit.rng
    count = max(1, int(round(part.length / size)))
    width = part.length / count
    length = width * 1.6
    pitch = length * 0.45
    cy = y1 - length
    j = 0
    while cy > y0 - length * 0.7:
        use = alt if (alt and j % 2) else mat
        for i in range(count + 1):
            cx = (i + 0.5 * (j % 2)) * width
            level = 0.5 + 0.7 * j
            tone = rng.uniform(-0.45, 0.45)
            c0, c1 = int(math.floor((cx - width) * S)), int(math.ceil((cx + width) * S))
            r0, r1 = int(math.floor(cy * S)), int(math.ceil((cy + length) * S))
            c0, r0 = max(0, c0), max(0, r0)
            c1, r1 = min(part.length * S, c1), min(part.h * S, r1)
            if c0 >= c1 or r0 >= r1:
                continue
            A = ((np.arange(c0, c1) + 0.5) / S)[None, :]
            V = ((np.arange(r0, r1) + 0.5) / S)[:, None]
            t = (V - cy) / length
            half = width / 2 * 0.98 * np.clip(1 - np.clip(t, 0, 1) ** 3.2, 0, 1) ** 0.5
            body = (np.abs(A - cx) <= half) & (t >= 0) & (t <= 1)
            barbs = 0.3 * np.sin(2 * np.pi * (V - cy - 0.9 * np.abs(A - cx)) / 0.34)
            spine = shaft & (np.abs(A - cx) < 0.1) & (t < 0.92)
            fine = barbs + np.where(spine, 0.6, 0.0) + tone
            allowed = body & f.area[r0:r1, c0:c1]
            rs = slice(part.rs.start + r0, part.rs.start + r1)
            cs = slice(part.cs.start + c0, part.cs.start + c1)
            part._put(rs, cs, allowed, use, fine, np.where(spine, 0.7, 0.0) + barbs * 1.2 + 0.8 * np.sqrt(np.clip(1 - np.abs(A - cx) / max(width / 2, 1e-3), 0, 1)), level)
        cy -= pitch
        j += 1


def tatters(part, mat, row, depth=3.0, faces='rflb', gaps=0.35):
    """Cloth torn into hanging strips of different length with frayed ends, each with a thread down it."""
    rng = part.suit.rng
    a = 0.0
    strips = []
    while a < part.length:
        w = rng.uniform(0.5, 1.2)
        strips.append((a, min(a + w, part.length), rng.uniform(0.25, 1.0) * depth, rng.uniform(-0.25, 0.25)))
        a += w + (gaps * rng.random() * 0.4)
    f = _Field(part, faces, None, (row, part.h))
    cut = f.canvas()
    thread = f.canvas()
    tone = np.zeros(f.shape, dtype=np.float32)
    fray = (vnoise(f.A, f.V, 0.22, 0.22, f.seed, wrap=part.length) - 0.5) * 0.7
    cut |= f.V >= row + depth * 1.05
    for a0, a1, length, lean in strips:
        inside = np.broadcast_to((f.A >= a0) & (f.A < a1), f.shape)
        end = row + length + (f.A - (a0 + a1) / 2) * lean * 2 + fray
        cut |= inside & (f.V >= end)
        centre = (a0 + a1) / 2 + (f.V - row) * lean * 0.5
        thread |= inside & (np.abs(f.A - centre) < 0.09) & (f.V < end - 0.2)
        tone[inside] += rng.uniform(-0.35, 0.35)
        gap = (np.abs(f.A - a1) < 0.07) & (f.V > row + 0.35)
        cut |= gap & inside
    f.add(tone=tone)
    part._cut(part.rs, part.cs, cut & f.area)
    f.add(tone=0.5, bump=0.8, where=thread)


def torn(part, row, depth=2.0, faces='rflb'):
    """A torn hem: from row down the silhouette is cut along a jagged line up to depth units deep."""
    rng = part.suit.rng
    xs, hs = [0.0], [rng.random()]
    position = 0.0
    while position < part.length:
        position += rng.uniform(0.3, 0.9)
        xs.append(position)
        hs.append(rng.random() ** 1.3)
    hs[-1] = hs[0]
    f = _Field(part, faces, None, (row, part.h))
    edge = row + depth * (1 - np.interp(f.A, xs, hs))
    part._cut(part.rs, part.cs, (f.V >= edge) & f.area)


def points(part, row, depth=1.5, period=2.0, faces='rflb', swing=0.0):
    """A pointed hem: teeth hang from row, depth units long and period wide, the rest below is cut. Use it for cuffs and tippets."""
    f = _Field(part, faces, None, (row, part.h))
    wave = np.abs(((f.A + swing) / period) % 1.0 - 0.5) * 2
    tip = depth * (1 - wave)
    part._cut(part.rs, part.cs, (f.V >= row + tip) & f.area)


def gem(part, face, x, y, colour, size=1.5, bezel=None, shape='round', glow=0.8):
    """A faceted gem set in a bezel. size is the width, shape round, diamond or square, glow how far it spills light."""
    r = size / 2
    reach = r + (0.3 if bezel else 0.0)
    w = part._face_window(face, x - reach, y - reach, x + reach, y + reach)
    if not w:
        return
    rs, cs, X, Y = w
    dx, dy = (X - x) / r, (Y - y) / r
    if shape == 'diamond':
        radial = np.abs(dx) + np.abs(dy) * 1.25
    elif shape == 'square':
        radial = np.maximum(np.abs(dx), np.abs(dy))
    else:
        radial = np.hypot(dx, dy)
    if bezel:
        ring = radial <= 1 + 0.3 / r
        part._put(rs, cs, ring, bezel, 0.2, 0.6)
        prongs = ring & (radial > 0.8) & (((np.abs(dx) < 0.34) & (np.abs(dy) > 0.5)) | ((np.abs(dy) < 0.34) & (np.abs(dx) > 0.5)))
        part._put(rs, cs, prongs, bezel, 0.6, 1.6)
    stone = radial <= 1.0
    angle = np.arctan2(dy, dx)
    sector = np.floor((angle + math.pi) / (math.pi / 3)).astype(int)
    facet = 0.62 + 0.5 * _hash(sector, np.zeros_like(sector), 11) - 0.25 * np.clip(radial, 0, 1) + 0.25 * np.clip(-dx - dy, 0, 1)
    table = radial < 0.42
    facet = np.where(table, facet + 0.3, facet)
    base = np.array(rgb(colour), dtype=np.float32)
    shaded = np.clip(base[None, None, :] * facet[..., None], 0, 255)
    star = np.exp(-(((dx + 0.35) / 0.2) ** 2 + ((dy + 0.38) / 0.2) ** 2))
    shaded = shaded * (1 - star[..., None] * 0.9) + 255 * star[..., None] * 0.9
    sh = part.sheet
    empty = stone & (sh.mat[rs, cs] < 0)
    sh.mat[rs, cs] = np.where(empty, 0, sh.mat[rs, cs])
    sh.bare[rs, cs] = sh.bare[rs, cs] | empty
    sh.trace[rs, cs] = np.where(stone, 1.0, sh.trace[rs, cs])
    sh.emit[rs, cs] = np.where(stone, 0.0, sh.emit[rs, cs])
    sh.bloom[rs, cs] = np.where(stone, glow, sh.bloom[rs, cs])
    sh.ecol[rs, cs] = np.where(stone[..., None], shaded, sh.ecol[rs, cs])


def rivets(part, mat, face, spots, size=0.55):
    """Domed rivet heads at the given (x, y) spots."""
    for x, y in spots:
        r = size / 2
        w = part._face_window(face, x - r, y - r, x + r, y + r)
        if not w:
            continue
        rs, cs, X, Y = w
        d = np.hypot(X - x, Y - y) / r
        disc = d <= 1.0
        part._put(rs, cs, disc, mat, 0.35 - 0.5 * d, 2.2 * np.sqrt(np.clip(1 - d * d, 0, 1)), 1.2 + part.sheet.lift[rs, cs])


def stitches(part, mat, face, x0, y0, x1, y1, step=0.6, length=0.38):
    """A seam of stitches between two points: dashes with a shadow beside each."""
    span = math.hypot(x1 - x0, y1 - y0)
    count = max(1, int(span / step))
    for k in range(count):
        t0, t1 = k / count, k / count + length / max(span, 1e-6)
        a = (x0 + (x1 - x0) * t0, y0 + (y1 - y0) * t0)
        b = (x0 + (x1 - x0) * min(t1, 1), y0 + (y1 - y0) * min(t1, 1))
        part.line(face, a[0] + 0.1, a[1] + 0.1, b[0] + 0.1, b[1] + 0.1, mat, 0.25, -0.5)
        part.line(face, a[0], a[1], b[0], b[1], mat, 0.25, 0.25)


def trim(part, mat, y, faces='rflb', width=0.25, tone=0.3):
    """A trim line one texel wide across the faces at height y, which may be a fraction."""
    for face in faces:
        part.rect(face, 0, y, part.width[face], y + max(width, 0.25), mat, tone)


def wings(s, mat, shape='wing', lining=None, edge=None):
    """Shapes the wing sheet s.wing (the elytra model: the box is 10 wide and 20 tall, the hinge is the top).
    shape is wing (long, feathered tip), bat (scalloped) or cape (straight). lining is the material of the side facing the body.
    The hinge is the left edge of face b (the right edge of the lining f) and the straight spine runs down it; the free
    edge is shaped. Paint feathers, folds and trim on s.wing afterwards, on face 'b'."""
    wing = s.wing
    outlines = {
        'cape': [(0, 0), (10, 0), (10, 20), (0, 20)],
        'wing': [(0, 0), (10, 0), (10, 7), (9.4, 12), (8, 16.5), (5.8, 19.3), (3.4, 20), (1.2, 19.6), (0, 18)],
        'bat': [(0, 0), (10, 0), (10, 8), (8.8, 14), (7.6, 18), (6.6, 15.5), (5, 20), (3.4, 15.8), (2.2, 19), (1, 15.5), (0, 17)],
    }
    keep = outlines[shape]
    for face in 'bf':
        mirrored = [(10 - px, py) for px, py in keep] if face == 'f' else keep
        wing.poly(face, mirrored, lining if (face == 'f' and lining) else mat)
    for face in 'rl':
        wing.rect(face, 0, 0, 2, 12 if shape != 'cape' else 20, edge or mat)
    wing.top(edge or mat).under(edge or mat)


# Covering parts. A set starts with these and then draws what makes it its own on top.

def helm(s, mat, opening='open'):
    """A helmet over the whole head. opening is open (face free), tee (eye bar and nose gap), slit or none."""
    s.head.rows(0, 8, mat).top(mat)
    if opening == 'open':
        s.head.cut('f', 1, 3, 7, 8)
    elif opening == 'tee':
        s.head.cut('f', 1, 3, 7, 5).cut('f', 3, 5, 5, 8)
    elif opening == 'slit':
        s.head.cut('f', 1, 3, 7, 5)


def hood(s, mat):
    """Cloth over the whole head with the face left open."""
    s.head.rows(0, 8, mat).top(mat)
    s.head.cut('f', 1, 2, 7, 8)
    s.head.px('f', 1, 2, mat).px('f', 6, 2, mat)


def cap(s, mat, rows=3):
    """The top of the head and that many rows down the sides."""
    s.head.rows(0, rows, mat).top(mat)


def torso(s, mat, top=0, bottom=12):
    s.body.rows(top, bottom, mat)
    if top == 0:
        s.body.top(mat)


def sleeves(s, mat, top=0, bottom=5):
    """The arm from one row to another. 0 to 5 is a shoulder plate, 0 to 12 a full sleeve."""
    s.arm.rows(top, bottom, mat)
    if top == 0:
        s.arm.top(mat)


def pants(s, mat, belt=7, bottom=10):
    """Leggings: the hips from the belt row down, and the legs down to bottom."""
    s.waist.rows(belt, 12, mat)
    s.leg.rows(0, bottom, mat).top(mat)


def boots(s, mat, top=6):
    s.foot.rows(top, 12, mat).under(mat)


def ragged(part, row, mat, faces='rflb', tone=0.0):
    """Teeth of a material hanging into the row, a unit wide and two apart, so a hem or a join ends unevenly."""
    rng = part.suit.rng
    for face in faces:
        for x in range(part.width[face]):
            if (part.start[face] + x) % 2 == 0:
                lean = rng.uniform(-0.2, 0.2)
                part.poly(face, [(x, row), (x + 1, row), (x + 0.5 + lean, row + 1.0)], mat, tone)


def sprinkle(part, colours, count, mat=None, faces='rflb'):
    """Glowing pixels dropped on painted places, or only on one material."""
    wanted = None if mat is None else part.suit.index(mat)
    spots = []
    for face in faces:
        for y in range(part.h):
            for x in range(part.width[face]):
                w = part._face_window(face, x + 0.5, y + 0.5, x + 0.5 + 1e-3, y + 0.5 + 1e-3)
                here = part.sheet.mat[w[0], w[1]].max() if w else -1
                if here >= 0 and (wanted is None or here == wanted):
                    spots.append((face, x, y))
    part.suit.rng.shuffle(spots)
    for n, (face, x, y) in enumerate(spots[:count]):
        part.glow(face, x, y, colours[n % len(colours)])


DIGITS = {
    '0': ('###', '# #', '# #', '# #', '###'), '1': (' # ', '## ', ' # ', ' # ', '###'), '2': ('###', '  #', '###', '#  ', '###'),
    '3': ('###', '  #', '###', '  #', '###'), '4': ('# #', '# #', '###', '  #', '  #'), '5': ('###', '#  ', '###', '  #', '###'),
    '6': ('###', '#  ', '###', '# #', '###'), '7': ('###', '  #', ' # ', ' # ', ' # '), '8': ('###', '# #', '###', '# #', '###'),
    '9': ('###', '# #', '###', '  #', '###'),
}


def stencil(part, face, x, y, text, mat, tone=0.0):
    """A number in a three by five stencil face, as painted on issue kit."""
    for n, ch in enumerate(text):
        part.art(face, x + n * 4, y, DIGITS[ch], {'#': (mat, tone)})


# The mannequin

def _box(texture, x0, y0, z0, w, h, d, u, v, grow=0.0, mirror=False):
    """The six faces of a body box with its share of the sheet. Front is -Z and the wearer's right is +X.
    The texture may be any multiple of the 64x32 layout."""
    k = texture.shape[1] / 64.0
    ax, ay, az = x0 - grow, y0 - grow, z0 - grow
    bx, by, bz = x0 + w + grow, y0 + h + grow, z0 + d + grow
    faces = [
        ('f', [(bx, by, az), (ax, by, az), (ax, ay, az), (bx, ay, az)], (0, 0, -1), (u + d, v + d, w, h)),
        ('r', [(bx, by, bz), (bx, by, az), (bx, ay, az), (bx, ay, bz)], (1, 0, 0), (u, v + d, d, h)),
        ('l', [(ax, by, az), (ax, by, bz), (ax, ay, bz), (ax, ay, az)], (-1, 0, 0), (u + d + w, v + d, d, h)),
        ('b', [(ax, by, bz), (bx, by, bz), (bx, ay, bz), (ax, ay, bz)], (0, 0, 1), (u + 2 * d + w, v + d, w, h)),
        ('t', [(bx, by, bz), (ax, by, bz), (ax, by, az), (bx, by, az)], (0, 1, 0), (u + d, v, w, d)),
        ('u', [(bx, ay, az), (ax, ay, az), (ax, ay, bz), (bx, ay, bz)], (0, -1, 0), (u + d + w, v, w, d)),
    ]
    quads = []
    for name, corners, normal, (fu, fv, fw, fh) in faces:
        if mirror and name in 'rl':
            fu = u if name == 'l' else u + d + w
        left, right = (fu + fw, fu) if mirror else (fu, fu + fw)
        uv = np.array([[left, fv], [right, fv], [right, fv + fh], [left, fv + fh]], dtype=float) * k
        quads.append((np.array(corners, dtype=float), uv, texture, np.array(normal, dtype=float)))
    return quads


def _elytra(texture):
    """Both wings of the elytra model at rest, as quads in the mannequin's space (Y up, front -Z, wearer's right +X).
    The model hangs each wing from a pivot 5 to the side and 2 behind, tilted 15 degrees back and out."""
    tilt = 0.2617994
    quads = []
    for left in (True, False):
        box = _box(texture, 0.0 if left else -10.0, -20.0, 0.0, 10.0, 20.0, 2.0, 22, 0, 0.0, not left)
        pivot = np.array([5.0 if left else -5.0, 0.0, 2.0])
        rz = -tilt if left else tilt
        cz, sz, cx, sx = math.cos(rz), math.sin(rz), math.cos(tilt), math.sin(tilt)
        rot = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
        for corners, uv, tex, normal in box:
            moved = []
            for p in corners:
                m = rot @ np.array([-p[0], -p[1], p[2]]) + pivot
                moved.append([-m[0], 24.0 - m[1], m[2]])
            n = rot @ np.array([-normal[0], -normal[1], normal[2]])
            quads.append((np.array(moved), uv, tex, np.array([-n[0], -n[1], n[2]])))
    return quads


def mannequin(first, second, wing=None):
    """Quads of a plain figure wearing the sheets, in the proportions of a player."""
    skin = np.zeros((32, 64, 4), dtype=np.float32)
    skin[:] = (178, 150, 128, 255)
    skin[8:16, 8:16] = (190, 160, 136, 255)
    skin[11:13, 10:11] = skin[11:13, 13:14] = (60, 50, 60, 255)
    one = np.asarray(first, dtype=np.float32)
    two = np.asarray(second, dtype=np.float32)
    quads = []
    boxes = [
        ('head', -4, 24, -4, 8, 8, 8, 0, 0, False), ('body', -4, 12, -2, 8, 12, 4, 16, 16, False),
        ('arm', 4, 12, -2, 4, 12, 4, 40, 16, False), ('arm', -8, 12, -2, 4, 12, 4, 40, 16, True),
        ('leg', 0, 0, -2, 4, 12, 4, 0, 16, False), ('leg', -4, 0, -2, 4, 12, 4, 0, 16, True),
    ]
    for name, x, y, z, w, h, d, u, v, mirror in boxes:
        quads += _box(skin, x, y, z, w, h, d, u, v, 0.0, mirror)
        if name in ('body', 'leg'):
            quads += _box(two, x, y, z, w, h, d, u, v, 0.5, mirror)
        quads += _box(one, x, y, z, w, h, d, u, v, 1.0, mirror)
        if name == 'head':
            quads += _box(one, x, y, z, w, h, d, 32, 0, 1.5, mirror)
    if wing is not None:
        quads += _elytra(np.asarray(wing, dtype=np.float32))
    return quads


def portrait(first, second, size=200, wing=None):
    """The figure from the front and from behind, side by side."""
    import preview
    quads = mannequin(first, second, wing)
    views = []
    for turn in (152, -28):
        matrix = preview.rot('x', 10) @ preview.rot('y', turn)
        views.append(preview.render(quads, matrix, size=size, scale=size / 37.0, center=(0, 16, 0)))
    both = Image.new('RGBA', (size * 2 - size // 3, size), (0, 0, 0, 0))
    both.alpha_composite(views[0], (0, 0))
    both.alpha_composite(views[1], (size - size // 3, 0))
    return both


def load(prefix, drafts):
    """Imports every tools/<prefix>_*.py, which is where the specs live. The ones named _drafts only on request."""
    import glob
    import importlib
    here = os.path.dirname(os.path.abspath(__file__))
    for path in sorted(glob.glob(os.path.join(here, prefix + '_*.py'))):
        name = os.path.splitext(os.path.basename(path))[0]
        if drafts or not name.endswith('_drafts'):
            importlib.import_module(name)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--preview', metavar='DIR', help='dress a mannequin in each set and save the pictures here')
    parser.add_argument('--only', metavar='NAME', help='only names that contain this')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    parser.add_argument('--drafts', action='store_true', help='also paint the sets in armor_drafts.py, which have no item yet')
    parser.add_argument('--size', type=int, default=260, help='height of each mannequin picture in --preview')
    args = parser.parse_args()
    load('armor', args.drafts)

    names = sorted(name for name in REGISTRY if not args.only or args.only in name)
    tiles, labels, flats = [], [], []
    for name in names:
        suit = Suit(name)
        REGISTRY[name](suit)
        first, second = suit.images()
        wing = suit.wings()
        if not args.dry:
            for folder, image in (('humanoid', first), ('humanoid_leggings', second), ('wings', wing)):
                if image is None:
                    continue
                os.makedirs(os.path.join(OUT, folder), exist_ok=True)
                image.save(os.path.join(OUT, folder, name + '.png'))
        if args.preview:
            tiles.append(portrait(first, second, args.size, wing))
            labels.append(name)
            flat = Image.new('RGBA', (WIDTH * 2 + 8, HEIGHT), (0, 0, 0, 0))
            flat.paste(first, (0, 0))
            flat.paste(second, (WIDTH + 8, 0))
            flats.append(flat)
    print('%d sets' % len(names))
    if args.preview:
        import preview
        os.makedirs(args.preview, exist_ok=True)
        page = 12
        for start in range(0, len(tiles), page):
            path = os.path.join(args.preview, 'armor_%02d.png' % (start // page))
            preview.sheet(tiles[start:start + page], 4, labels[start:start + page]).save(path)
            print(path)
            path = os.path.join(args.preview, 'armor_flat_%02d.png' % (start // page))
            preview.sheet(flats[start:start + page], 2, labels[start:start + page]).save(path)
            print(path)


if __name__ == '__main__':
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import armor
    armor.main()
