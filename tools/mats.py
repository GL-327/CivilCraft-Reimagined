"""The HD material library: procedural 32px (64px for a few) textures for item models.

    python tools/mats.py                 writes every material to assets/civilcraft/textures/item/mat
    python tools/mats.py --sheet FILE    also writes a contact sheet of all of them

Every material is deterministic (its name seeds it). The pattern inside a tile wraps, then a plate finish
adds a soft highlight band, a dark outer ring and a light top left / dark bottom right bevel, so each
box face reads as a bevelled plate. Energy materials are 16 frame strips with a .png.mcmeta.
Models name a material and get civilcraft:item/mat/<name>. See tools/README.md for the list.
"""

import argparse
import json
import os
import sys
import zlib

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', 'item', 'mat')
FRAMES = 16

MATS = {}     # name -> (size, builder, plate options)
ANIM = {}     # name -> (size, builder(g, t), plate options)


def rgb(h):
    return np.array([(h >> 16) & 255, (h >> 8) & 255, h & 255], dtype=np.float32)


def cols(*hexes):
    return np.stack([rgb(h) for h in hexes])


class Gen:
    def __init__(self, name, n):
        self.n = n
        self.s = n / 32.0
        self.rng = np.random.default_rng(zlib.crc32(name.encode()))
        self.y, self.x = np.mgrid[0:n, 0:n]


def mat(name, size=32, **plate):
    def wrap(build):
        MATS[name] = (size, build, plate)
        return build
    return wrap


# Noise

def vnoise(g, cx, cy=None):
    """Value noise on a cx by cy grid that wraps."""
    cy = cx if cy is None else cy
    n = g.n
    grid = g.rng.random((cy, cx))
    xs, ys = np.arange(n) * cx / n, np.arange(n) * cy / n
    x0, y0 = np.floor(xs).astype(int), np.floor(ys).astype(int)
    fx, fy = xs - x0, ys - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    x1, y1, x0, y0 = (x0 + 1) % cx, (y0 + 1) % cy, x0 % cx, y0 % cy
    a, b, c, d = grid[np.ix_(y0, x0)], grid[np.ix_(y0, x1)], grid[np.ix_(y1, x0)], grid[np.ix_(y1, x1)]
    top = a + (b - a) * fx[None, :]
    bottom = c + (d - c) * fx[None, :]
    return top + (bottom - top) * fy[:, None]


def spread(v):
    lo, hi = v.min(), v.max()
    return (v - lo) / (hi - lo + 1e-9)


def fbm(g, cx, cy=None, octaves=3):
    cy = cx if cy is None else cy
    total, amp = 0, 1.0
    for o in range(octaves):
        total = total + amp * vnoise(g, cx * 2 ** o, cy * 2 ** o)
        amp *= 0.5
    return spread(total)


def worley(g, cells):
    """Distance to the nearest and second nearest point, and the nearest point's id. Wraps."""
    n = g.n
    pts = (np.stack(np.meshgrid(np.arange(cells), np.arange(cells)), -1) + g.rng.random((cells, cells, 2))).reshape(-1, 2) * n / cells
    dx = np.abs(g.x[..., None] + 0.5 - pts[:, 0])
    dy = np.abs(g.y[..., None] + 0.5 - pts[:, 1])
    d = np.hypot(np.minimum(dx, n - dx), np.minimum(dy, n - dy))
    order = np.sort(d, axis=2)
    return order[..., 0], order[..., 1], d.argmin(axis=2)


def ramp(v, c, levels=0):
    v = np.clip(v, 0, 1)
    if levels:
        v = np.round(v * levels) / levels
    p = v * (len(c) - 1)
    i = np.minimum(p.astype(int), len(c) - 2)
    f = (p - i)[..., None]
    return c[i] * (1 - f) + c[i + 1] * f


def tone(img, k):
    return np.clip(img * k, 0, 255)


# Hand placed detail

def put(img, x, y, c, a=1.0):
    n = img.shape[0]
    if 0 <= x < n and 0 <= y < n:
        img[y, x, :3] = img[y, x, :3] * (1 - a) + np.asarray(c, dtype=np.float32)[:3] * a


def hline(img, x0, x1, y, c, a=1.0):
    for x in range(x0, x1 + 1):
        put(img, x % img.shape[0], y, c, a)


def vline(img, x, y0, y1, c, a=1.0):
    for y in range(y0, y1 + 1):
        put(img, x, y % img.shape[0], c, a)


def box(img, x0, y0, x1, y1, c, a=1.0):
    for y in range(y0, y1 + 1):
        hline(img, x0, x1, y, c, a)


def inset(img, x0, y0, x1, y1, hi, lo):
    hline(img, x0, x1, y0, hi)
    vline(img, x0, y0, y1, hi)
    hline(img, x0, x1, y1, lo)
    vline(img, x1, y0, y1, lo)


def drawn(g, paint, alpha=False):
    """Hands a PIL canvas to paint and gives it back as a float array."""
    image = Image.new('RGBA', (g.n, g.n), (0, 0, 0, 0))
    paint(ImageDraw.Draw(image))
    return np.asarray(image, dtype=np.float32)


def over(img, layer):
    a = layer[..., 3:4] / 255.0
    img[..., :3] = img[..., :3] * (1 - a) + layer[..., :3] * a
    return img


def plate(g, img, band=0.15, edge=0.6, hi=1.16, lo=0.8, bevel=True):
    """The plate finish: soft diagonal highlight, dark outer ring, bright top left and dark bottom right bevel."""
    n = g.n
    w = max(1, n // 32)
    s = (g.x + g.y * 0.7) / (n * 1.7)
    light = 1 + band * np.exp(-((s - 0.28) / 0.13) ** 2) - band * 0.55 * np.clip((s - 0.55) / 0.3, 0, 1)
    img[..., :3] = tone(img[..., :3], light[..., None])
    if bevel:
        d_tl, d_br = np.minimum(g.x, g.y), np.minimum(n - 1 - g.x, n - 1 - g.y)
        k = np.ones((n, n), dtype=np.float32)
        k[(d_tl >= w) & (d_tl < 2 * w)] = hi
        k[(d_br >= w) & (d_br < 2 * w)] = lo
        k[(d_tl < w) | (d_br < w)] = edge
        img[..., :3] = tone(img[..., :3], k[..., None])
    return img


def finish(g, img, **options):
    if img.shape[2] == 3:
        img = np.concatenate([img, np.full((g.n, g.n, 1), 255, dtype=np.float32)], axis=2)
    img = plate(g, img, **options)
    return np.clip(img, 0, 255).astype(np.uint8)


# Families

def metal(g, c, contrast=0.9, scratches=4, rivets=False, rows=0.3, lv=6, pits=0):
    n = g.n
    base = spread(0.6 * fbm(g, 2) + 0.4 * vnoise(g, 2, n // 2))
    v = np.clip(0.5 + 0.6 * contrast * (base - 0.5) + rows * 0.2 * (vnoise(g, 3, n) - 0.5), 0, 1)
    img = ramp(v, c, lv)
    for _ in range(scratches):
        y, x0, ln = int(g.rng.integers(3, n - 3)), int(g.rng.integers(0, n)), int(g.rng.integers(5, 13)) * int(g.s)
        hline(img, x0, x0 + ln, y, c[-1], 0.55)
    for _ in range(pits):
        put(img, int(g.rng.integers(3, n - 3)), int(g.rng.integers(3, n - 3)), c[0], 0.8)
    if rivets:
        o = int(3 * g.s) + 1
        for x, y in ((o, o), (n - o - 2, o), (o, n - o - 2), (n - o - 2, n - o - 2)):
            box(img, x, y, x + 1, y + 1, c[len(c) // 2])
            put(img, x, y, c[-1])
            put(img, x + 2, y + 2, c[0], 0.9)
            put(img, x + 1, y + 2, c[0], 0.6)
    return img


STEEL = cols(0x363D45, 0x626B75, 0x8E98A3, 0xB8C0C9, 0xDDE3E9)
mat('steel', band=0.18)(lambda g: metal(g, STEEL, 1.5))
mat('dark_iron', band=0.12)(lambda g: metal(g, cols(0x14171B, 0x262B31, 0x3A4048, 0x555C66), 1.05, pits=5))
mat('blued_steel', band=0.2)(lambda g: metal(g, cols(0x101C2E, 0x1F3553, 0x35547D, 0x5E83AD, 0x9CBDDD), 1.1))
mat('gold', band=0.22)(lambda g: metal(g, cols(0x7A4F0A, 0xB5801A, 0xE2B02E, 0xF6D45A, 0xFFF1A8), 1.1))
mat('brass', band=0.18)(lambda g: metal(g, cols(0x5E4510, 0x8F6B1E, 0xBF9232, 0xDDB84C, 0xF2DB86), 1.05))
mat('bronze', band=0.16)(lambda g: metal(g, cols(0x3C2410, 0x6B4220, 0x946030, 0xBD8545, 0xDDAA6A), 1.05, pits=4))
mat('copper', band=0.2)(lambda g: metal(g, cols(0x5A2410, 0x9A4A24, 0xCE6E3A, 0xEC9462, 0xFFC596), 1.1))
mat('silver', band=0.22)(lambda g: metal(g, cols(0x6C727A, 0xA2A9B1, 0xCDD3DA, 0xEEF1F4, 0xFFFFFF), 1.05))
mat('netherite', band=0.1)(lambda g: metal(g, cols(0x1C1618, 0x2F2629, 0x453A3D, 0x5E5155), 1.0, pits=4))
mat('mithril', band=0.22)(lambda g: metal(g, cols(0x1D4F57, 0x3C8A92, 0x74C6C8, 0xB5EDEA, 0xF0FFFC), 1.1))
mat('riveted_iron', band=0.14)(lambda g: metal(g, cols(0x23272D, 0x3F454E, 0x5F6772, 0x848D98), 1.0, scratches=2, rivets=True))
mat('riveted_brass', band=0.16)(lambda g: metal(g, cols(0x5E4510, 0x8F6B1E, 0xBF9232, 0xDDB84C), 1.0, scratches=2, rivets=True))


@mat('copper_patina', band=0.16)
def _(g):
    img = metal(g, cols(0x5A2410, 0x9A4A24, 0xCE6E3A, 0xEC9462), 1.4, scratches=2)
    f = fbm(g, 3, 4) + (g.y / g.n) * 0.25
    green = ramp(fbm(g, 5), cols(0x1F6B5A, 0x2F9A80, 0x62C7A4, 0xA6EBCB), 4)
    m = (f > 0.62)[..., None]
    img = np.where(m, green, img)
    for x in range(int(g.rng.integers(0, 5)), g.n, 7):                    # verdigris drips
        vline(img, x, 0, int(g.rng.integers(6, 14)), green[3, 3] * 0.8, 0.8)
    return img


@mat('rusted', band=0.1)
def _(g):
    img = metal(g, cols(0x2A1C16, 0x4A3224, 0x6E4A32, 0x8C6244), 1.05, pits=8)
    rust = ramp(fbm(g, 6), cols(0x5A2410, 0x8E3E16, 0xB8601F, 0xD98A3A), 4)
    return np.where((fbm(g, 3, 3) > 0.5)[..., None], rust, img)


@mat('damascus', 64, band=0.2)
def _(g):
    n = g.n
    warp = fbm(g, 2, 2) * 2 - 1
    v = 0.5 + 0.5 * np.sin(2 * np.pi * (g.y / n * 5 + warp * 1.1 + 0.35 * np.sin(2 * np.pi * g.x / n * 2)))
    v = np.clip(v + (vnoise(g, 2, n // 2) - 0.5) * 0.25, 0, 1)
    img = ramp(0.2 + 0.65 * v, cols(0x20252B, 0x4B535D, 0x8A939E, 0xCFD6DD, 0xF2F5F7), 6)
    return img


# Stone, bone and earth

def rock(g, c, cells=5, crack=0.0, speckle=0.04, lv=5, contrast=1.3, layers=0):
    n = g.n
    d1, d2, ids = worley(g, cells)
    cell = np.random.default_rng(zlib.crc32(b'cell')).random(cells * cells)[ids]
    v = 0.5 * fbm(g, 3, 3) + 0.3 * cell + 0.2 * fbm(g, 8, 8)
    if layers:
        v = v * 0.7 + 0.3 * vnoise(g, 1, layers)
    v = np.clip((spread(v) - 0.5) * contrast + 0.5, 0, 1)
    img = ramp(v, c, lv)
    if crack:
        line = (d2 - d1) < crack
        img = np.where(line[..., None], tone(img, 0.62), img)
    dots = g.rng.random((n, n)) < speckle
    img = np.where(dots[..., None], tone(img, 1.25), img)
    return img


def bricks(img, g, mortar, rows=4, wide=16):
    n = g.n
    h = n // rows
    for r in range(rows):
        y = r * h
        img[(y + 1) % n, :, :3] = tone(img[(y + 1) % n, :, :3], 1.18)
        hline(img, 0, n - 1, y, mortar)
        for x in range((r % 2) * wide // 2, n + wide, wide):
            vline(img, x % n, y, y + h - 1, mortar)
    return img


mat('stone')(lambda g: rock(g, cols(0x4C4C4E, 0x6A6A6C, 0x8A8A8C, 0xA8A8AA), 5, 0.9))
mat('slate')(lambda g: rock(g, cols(0x33373D, 0x4C525A, 0x6A727B, 0x8A929C), 4, 0.8, layers=6))
mat('stone_polished')(lambda g: rock(g, cols(0x585A5C, 0x74777A, 0x909396, 0xAEB1B4), 3, 0.0, 0.01, contrast=1.1))
mat('deepslate')(lambda g: rock(g, cols(0x1E1F23, 0x33353B, 0x4B4E56, 0x666A74), 5, 0.8, layers=8))
mat('basalt')(lambda g: rock(g, cols(0x17171A, 0x28282E, 0x3C3C44, 0x55555F), 4, 0.7, layers=10))
mat('blackstone')(lambda g: rock(g, cols(0x141318, 0x25232B, 0x3A3743, 0x524E5E), 5, 0.8))
mat('tuff')(lambda g: rock(g, cols(0x4A4D42, 0x676A5C, 0x868A78, 0xA4A892), 6, 0.0, 0.07))
mat('sandstone')(lambda g: rock(g, cols(0x9A8250, 0xBBA46C, 0xD6C48C, 0xEBDDAA), 3, 0.0, 0.03, layers=5))
mat('end_stone')(lambda g: rock(g, cols(0x9C9560, 0xC0BA84, 0xDCD6A2, 0xF0EBC0), 6, 0.6, 0.05))
mat('marble', band=0.22)(lambda g: rock(g, cols(0xBFC1C6, 0xDADCE0, 0xEFF0F2, 0xFFFFFF), 4, 0.0, 0.0, contrast=0.9))
mat('quartz', band=0.22)(lambda g: rock(g, cols(0xCFC9C0, 0xE6E1D8, 0xF4F1EA, 0xFFFFFF), 2, 0.0, 0.0, contrast=0.8))
mat('purpur', band=0.18)(lambda g: rock(g, cols(0x7A5D80, 0x9C7CA2, 0xB89CBC, 0xD2BAD4), 3, 0.0, 0.0, contrast=1.0))
mat('coal')(lambda g: rock(g, cols(0x08090A, 0x15171A, 0x25282D, 0x3C4047), 5, 0.9, 0.06))
mat('gravel')(lambda g: rock(g, cols(0x4E4A48, 0x706B68, 0x908A86, 0xB0AAA4), 9, 0.7, 0.05, contrast=1.5))
mat('sand')(lambda g: rock(g, cols(0xB59A5E, 0xD2B878, 0xE6CF96, 0xF4E4B0), 8, 0.0, 0.08, contrast=0.9))
mat('snow', band=0.2)(lambda g: rock(g, cols(0xB4C2D2, 0xD2DCE8, 0xEBF1F8, 0xFFFFFF), 3, 0.0, 0.03, contrast=0.8))
mat('dirt')(lambda g: rock(g, cols(0x3A2616, 0x5A3C24, 0x7A5634, 0x9A7048), 7, 0.0, 0.08, contrast=1.4))
mat('mud')(lambda g: rock(g, cols(0x24201C, 0x3A332C, 0x514840, 0x6C6258), 4, 0.0, 0.03, contrast=1.1))
mat('fossil')(lambda g: rock(g, cols(0x5E5648, 0x857B68, 0xAAA08A, 0xCDC4AC), 5, 0.8, 0.05))
mat('moss')(lambda g: rock(g, cols(0x1E3A18, 0x2F5A24, 0x468436, 0x6AAE50), 7, 0.0, 0.06, contrast=1.5))
mat('lapis', band=0.18)(lambda g: _flecks(g, rock(g, cols(0x12285C, 0x1E3F8C, 0x2C58B8, 0x4A7CD8), 4, 0.0, 0.0, contrast=1.3)))


def _flecks(g, img):
    for _ in range(int(7 * g.s * g.s) + 4):
        put(img, int(g.rng.integers(2, g.n - 2)), int(g.rng.integers(2, g.n - 2)), rgb(0xE8C85A))
    return img


@mat('bone')
def _(g):
    img = rock(g, cols(0x9A8E72, 0xC2B696, 0xE0D6B8, 0xF4ECD4), 4, 0.0, 0.0, lv=4, contrast=1.0)
    n = g.n
    for _ in range(3):
        x, y = int(g.rng.integers(4, n - 4)), int(g.rng.integers(4, n - 4))
        hline(img, x, x + 3, y, rgb(0x8A7E62))
        put(img, x + 4, y + 1, rgb(0x8A7E62))
    return img


def stone_bricks(g, c, mortar, rows=4, wide=16):
    img = rock(g, c, 3, 0.0, 0.03, contrast=1.1)
    return bricks(img, g, rgb(mortar), rows, wide)


mat('brick')(lambda g: stone_bricks(g, cols(0x6E3426, 0x8E4634, 0xAA5A44, 0xC47058), 0x3A2A26))
mat('brick_red')(lambda g: stone_bricks(g, cols(0x4A1618, 0x66262A, 0x82363A, 0x9E4A4C), 0x26151A))
mat('nether_brick')(lambda g: stone_bricks(g, cols(0x1E1014, 0x31181E, 0x462430, 0x5E3140), 0x120A0C))
mat('stone_brick')(lambda g: stone_bricks(g, cols(0x4C4C4E, 0x6A6A6C, 0x8A8A8C, 0xA8A8AA), 0x2E2E30))
mat('deepslate_tile')(lambda g: stone_bricks(g, cols(0x1E1F23, 0x33353B, 0x4B4E56, 0x666A74), 0x0E0F12, 4, 8))
mat('cobble')(lambda g: rock(g, cols(0x3C3C3E, 0x5E5E60, 0x808082, 0xA2A2A4), 6, 2.6, 0.03, contrast=1.5))
mat('cobble_mossy')(lambda g: np.where((fbm(g, 4, 4) > 0.55)[..., None], ramp(fbm(g, 6), cols(0x1E3A18, 0x2F5A24, 0x468436, 0x6AAE50), 4),
                                       rock(g, cols(0x3C3C3E, 0x5E5E60, 0x808082, 0xA2A2A4), 6, 2.6, 0.03, contrast=1.5)))
mat('prismarine')(lambda g: rock(g, cols(0x2A6A62, 0x3E8E80, 0x5CB8A4, 0x92E0C8), 5, 1.0, 0.03))
mat('prismarine_dark')(lambda g: rock(g, cols(0x15332F, 0x234E48, 0x346E64, 0x4C9486), 5, 1.0, 0.03))
mat('hay')(lambda g: _straw(g))


def _straw(g):
    n = g.n
    v = 0.55 * vnoise(g, n // 2, 2) + 0.45 * vnoise(g, n, 1)
    img = ramp(spread(v), cols(0x8A6A18, 0xB88E26, 0xD8B040, 0xEED066), 5)
    for y in (g.n // 4, g.n * 3 // 4):                      # cord bands
        box(img, 0, y - 1, n - 1, y + 1, rgb(0x6A4A22))
        hline(img, 0, n - 1, y - 1, rgb(0x8A6434))
    return img


# Wood

def wood(g, c, rings=5, planks=2, knot=True, seam=0.45):
    n = g.n
    warp = fbm(g, 2, 2) * 2 - 1
    grain = vnoise(g, n // 4, 2)
    board = (g.x * planks // n).astype(int)
    shift = np.array([0.0, 0.31, 0.12, 0.47, 0.2, 0.39])[board % 6]
    v = 0.5 + 0.3 * np.sin(2 * np.pi * (g.x / n * rings + warp * 0.9 + shift)) + 0.32 * (grain - 0.5)
    img = ramp(spread(v), c, 6)
    if knot:
        kx, ky = int(g.rng.integers(6, n - 6)), int(g.rng.integers(6, n - 6))
        r = np.hypot((g.x - kx) / 1.5, (g.y - ky) / 3.0)
        img = np.where(((r > 1.1) & (r < 1.9))[..., None], c[0] * 1.0, img)
        img = np.where((r <= 1.1)[..., None], c[1], img)
    for b in range(planks):
        x = b * n // planks
        vline(img, x, 0, n - 1, c[0] * seam)
        vline(img, (x + 1) % n, 0, n - 1, c[-1], 0.35)
    return img


mat('wood_oak')(lambda g: wood(g, cols(0x5E4220, 0x7E5A2E, 0xA07A40, 0xBC9658, 0xD2AE72)))
mat('wood_dark_oak')(lambda g: wood(g, cols(0x1E140C, 0x31221A, 0x483226, 0x624636, 0x7C5C48), rings=4))
mat('wood_birch')(lambda g: wood(g, cols(0x8E8268, 0xB0A484, 0xCEC6A4, 0xE4DEC4, 0xF2EEDA), rings=3, knot=False))
mat('wood_spruce')(lambda g: wood(g, cols(0x2E1E10, 0x483020, 0x624430, 0x7C5A42, 0x967456), rings=6))
mat('wood_cherry')(lambda g: wood(g, cols(0x7E4A44, 0xA66A62, 0xC88A7C, 0xE0A898, 0xF0C4B2), rings=4))
mat('wood_bamboo')(lambda g: _bamboo(g))
mat('wood_charred')(lambda g: wood(g, cols(0x0A0908, 0x1A1614, 0x2C2622, 0x443C36, 0x5E544C), rings=7, knot=False))
mat('wood_crimson')(lambda g: wood(g, cols(0x4A1626, 0x6E2238, 0x8E3450, 0xAC4A68, 0xC86684), rings=4, knot=False))
mat('wood_warped')(lambda g: wood(g, cols(0x123A3C, 0x1E5A56, 0x2E7C72, 0x4A9C8E, 0x72BCAC), rings=4, knot=False))


def _bamboo(g):
    n = g.n
    v = 0.5 + 0.3 * np.sin(2 * np.pi * (g.x / n * 2)) + 0.25 * (vnoise(g, n // 2, 2) - 0.5)
    img = ramp(spread(v), cols(0x5A6A1E, 0x7E9230, 0xA6B848, 0xC8D668, 0xE0EC94), 5)
    for y in (4, n // 2 + 4):                                # joints
        box(img, 0, y, n - 1, y + 1, rgb(0x4A5818))
        hline(img, 0, n - 1, y + 2, rgb(0xDDE88A), 0.5)
    return img


# Leather, wraps and cloth

def leather(g, c, cells=7, stitch=True, thread=0xD8C8A0):
    n = g.n
    d1, d2, _ = worley(g, cells)
    v = 0.35 + 0.5 * (1 - np.clip(d1 / (n / cells * 0.8), 0, 1)) + 0.2 * (fbm(g, 3, 3) - 0.5)
    img = ramp(spread(v), c, 5)
    img = np.where(((d2 - d1) < 0.7)[..., None], tone(img, 0.7), img)
    if stitch:
        for y in (3, n - 4):
            for x in range(1, n - 1, 4):
                hline(img, x, x + 1, y, rgb(thread))
                hline(img, x, x + 1, y + 1, rgb(thread) * 0.45, 0.8)
    return img


mat('leather_brown')(lambda g: leather(g, cols(0x3A2214, 0x573520, 0x74492A, 0x92603A)))
mat('leather_dark')(lambda g: leather(g, cols(0x14100E, 0x241C18, 0x382C24, 0x4E3E32), thread=0x9A8A6A))
mat('leather_tan')(lambda g: leather(g, cols(0x6A4C2C, 0x8E6C40, 0xB08A56, 0xCEA874)))
mat('leather_red')(lambda g: leather(g, cols(0x3A1012, 0x5C1C1E, 0x80302C, 0xA24A40), thread=0xE0D0B0))


def wrapped(g, c, period=4, twist=True):
    n = g.n
    t = ((g.x + g.y) % period) / period
    v = 1 - np.abs(t * 2 - 1)
    v = v * 0.8 + 0.2 * (vnoise(g, 3, 3) - 0.5) * (1 if twist else 0)
    img = ramp(np.clip(v, 0, 1), c, 4)
    img = np.where(((g.x + g.y) % period == 0)[..., None], c[0] * 0.55, img)
    return img


mat('wrap_brown')(lambda g: wrapped(g, cols(0x2C1A0E, 0x4E3018, 0x6E4826, 0x8C6238)))
mat('wrap_black')(lambda g: wrapped(g, cols(0x08080A, 0x16171B, 0x2A2C32, 0x40434B)))
mat('wrap_red')(lambda g: wrapped(g, cols(0x2E0C10, 0x5A1A1E, 0x862C2E, 0xAA4440)))
mat('wrap_cord')(lambda g: wrapped(g, cols(0x4A3E2A, 0x6E5E40, 0x948256, 0xB8A474), 4))


def cloth(g, c):
    n = g.n
    weave = ((g.x // 1 + g.y // 1) % 2) * 0.5 + ((g.x % 4 < 2) ^ (g.y % 4 < 2)) * 0.5
    fold = fbm(g, 2, 3)
    v = 0.25 + 0.45 * fold + 0.18 * weave + 0.08 * (vnoise(g, n // 2, n // 2) - 0.5)
    img = ramp(np.clip(v, 0, 1), c, 5)
    for x in (n // 4, 3 * n // 4):                          # two sewn seams
        vline(img, x, 0, n - 1, c[0] * 0.8)
        vline(img, x + 1, 0, n - 1, c[-1], 0.5)
    return img


CLOTH = {
    'white': (0x8E9298, 0xB8BCC2, 0xD8DCE0, 0xF2F4F6), 'grey': (0x34383C, 0x4E5359, 0x6A7077, 0x888E96),
    'black': (0x08080A, 0x141518, 0x24262B, 0x383B42), 'red': (0x4A0C12, 0x741A22, 0x9E2E36, 0xC24650),
    'blue': (0x10204A, 0x1C3878, 0x2C56A6, 0x4A78CC), 'green': (0x12341A, 0x1E5426, 0x2E7C3C, 0x4A9E58),
    'yellow': (0x7A6008, 0xA8860E, 0xD2AE1E, 0xEED04A), 'purple': (0x2E1048, 0x4A1C74, 0x6A30A0, 0x8C50C4),
    'orange': (0x6A2C08, 0x9A440C, 0xCC6616, 0xEE8A30), 'cyan': (0x0C3A44, 0x12606E, 0x1E8C9C, 0x3CB4C4),
    'pink': (0x7A3050, 0xA64A72, 0xCC6C92, 0xEC92B2),
}
for _name, _hex in CLOTH.items():
    mat('cloth_' + _name)(lambda g, h=_hex: cloth(g, cols(*h)))


def enamel(g, c):
    n = g.n
    v = 0.5 + 0.2 * fbm(g, 2, 2) + 0.06 * (vnoise(g, n // 2, n // 2) - 0.5)
    img = ramp(np.clip(spread(v) * 0.9 + 0.05, 0, 1), c, 4)
    o = int(2 * g.s)
    for x, y in ((o, n - o - 1), (n - o - 3, n - o - 2), (n // 2, o)):      # chips down to bare metal
        put(img, x, y, rgb(0x6C737C))
        put(img, x + 1, y, rgb(0x3A4048))
    return img


ENAMEL = {
    'white': (0xA0A4AA, 0xC8CCD0, 0xE4E8EC, 0xFAFCFF), 'light_gray': (0x5E6268, 0x80848A, 0xA0A4AA, 0xC0C4C8),
    'gray': (0x2E3136, 0x464A50, 0x5E636A, 0x7A8088), 'black': (0x08090B, 0x14161A, 0x24272D, 0x3A3E46),
    'brown': (0x2E1C10, 0x4A2E1A, 0x684428, 0x86603C), 'red': (0x4A0A10, 0x781620, 0xA42A34, 0xCC4850),
    'orange': (0x6A2A06, 0x9C4410, 0xD06A1C, 0xF2923C), 'yellow': (0x8A6C08, 0xB89414, 0xE4C026, 0xFCE060),
    'lime': (0x2A6A10, 0x44921A, 0x66BE2C, 0x92E050), 'green': (0x103A16, 0x1C5C26, 0x2C8238, 0x48A854),
    'cyan': (0x0C4850, 0x14707C, 0x20A0AE, 0x48CCD8), 'light_blue': (0x1A5C8C, 0x2C84BC, 0x4CAAE0, 0x84D0F8),
    'blue': (0x0E1E58, 0x1A3490, 0x2C52C4, 0x5278E8), 'purple': (0x3A1062, 0x5A1C94, 0x7E30C4, 0xA450E8),
    'magenta': (0x6E1068, 0x9C1C94, 0xCC30C0, 0xEC66E4), 'pink': (0x8E3A62, 0xBC5A88, 0xE07CAC, 0xF8A8CC),
}
for _name, _hex in ENAMEL.items():
    mat('enamel_' + _name, band=0.24)(lambda g, h=_hex: enamel(g, cols(*h)))


def clay(g, c):
    img = rock(g, c, 3, 0.0, 0.02, contrast=1.0, layers=7)
    return img


CLAY = {
    '': (0x7E4A38, 0x9C6048, 0xB87A5C, 0xD09670), 'orange': (0x8A4418, 0xA85C28, 0xC87838, 0xE29858),
    'brown': (0x3E2618, 0x583A26, 0x745038, 0x906A4C), 'yellow': (0xA07E30, 0xC0A046, 0xD8BC60, 0xECD488),
    'green': (0x384A2A, 0x506640, 0x6C845A, 0x8AA474), 'cyan': (0x3A5A5C, 0x52787A, 0x6E9698, 0x8CB4B4),
    'purple': (0x5A3A58, 0x7A5276, 0x986E94, 0xB68CB0),
}
for _name, _hex in CLAY.items():
    mat('clay' + ('_' + _name if _name else ''))(lambda g, h=_hex: clay(g, cols(*h)))


# Crystals and ice

def crystal(g, c, cells=3):
    n = g.n
    d1, d2, ids = worley(g, cells)
    facet = np.random.default_rng(zlib.crc32(b'facet')).random(cells * cells)[ids]
    v = 0.3 + 0.45 * facet + 0.15 * (1 - np.clip(d1 / (n / cells), 0, 1))
    img = ramp(np.clip(v, 0, 1), c, 4)
    ridge = (d2 - d1) < 0.9
    img = np.where(ridge[..., None], c[-1] * 1.0, img)
    for _ in range(3):
        put(img, int(g.rng.integers(3, n - 3)), int(g.rng.integers(3, n - 3)), rgb(0xFFFFFF))
    return img


CRYSTALS = {
    'blue': (0x0C3A6A, 0x1C6CB0, 0x4CA8E4, 0xA6E2FF), 'amethyst': (0x2A1250, 0x5A2C98, 0x8E58CC, 0xCCA4F0),
    'ruby': (0x4A0610, 0x8A1424, 0xCC3040, 0xFF8890), 'emerald': (0x0A3A1C, 0x14703A, 0x2CAE60, 0x8EF0A8),
    'amber': (0x6A3A04, 0xB06A0C, 0xE8A020, 0xFFE07A), 'white': (0x7A8494, 0xAEB8C6, 0xDCE4EE, 0xFFFFFF),
}
for _name, _hex in CRYSTALS.items():
    mat('crystal_' + _name, band=0.24)(lambda g, h=_hex: crystal(g, cols(*h)))


def ice(g, c):
    n = g.n
    d1, d2, _ = worley(g, 4)
    v = 0.4 + 0.4 * fbm(g, 3, 3) + 0.15 * (vnoise(g, 2, n // 2) - 0.5)
    img = ramp(np.clip(spread(v), 0, 1), c, 5)
    img = np.where(((d2 - d1) < 0.8)[..., None], c[-1], img)
    for _ in range(4):
        x, y = int(g.rng.integers(3, n - 8)), int(g.rng.integers(3, n - 8))
        for k in range(4):
            put(img, x + k, y + k, rgb(0xFFFFFF), 0.8)
    return img


mat('ice', band=0.22)(lambda g: ice(g, cols(0x5E8EB8, 0x8CB8DC, 0xB8DCF2, 0xE6F6FF)))
mat('ice_deep', band=0.2)(lambda g: ice(g, cols(0x1E4E8C, 0x3C7CC0, 0x6CAAE8, 0xB4DCFF)))


@mat('obsidian', band=0.3, edge=0.5)
def _(g):
    d1, d2, ids = worley(g, 3)
    facet = np.random.default_rng(zlib.crc32(b'obs')).random(9)[ids]
    v = 0.15 + 0.35 * facet + 0.25 * fbm(g, 2, 2)
    img = ramp(np.clip(v, 0, 1), cols(0x07040E, 0x120A22, 0x20123A, 0x3A2468), 5)
    s = np.sin((g.x * 0.8 + g.y) / g.n * 2 * np.pi * 2)
    return np.where((s > 0.93)[..., None], rgb(0x7A5CC0) * 0.9, img)


@mat('void_matter', edge=0.55)
def _(g):
    n = g.n
    f = fbm(g, 3, 3)
    ring = np.abs(np.sin(f * 14))
    v = np.where(ring < 0.16, 0.85, 0.12 + 0.2 * fbm(g, 5, 5))
    img = ramp(v, cols(0x05020A, 0x180A2C, 0x5A1C8C, 0xC05CF0), 6)
    for _ in range(int(9 * g.s)):
        put(img, int(g.rng.integers(2, n - 2)), int(g.rng.integers(2, n - 2)), rgb(0xF0D0FF))
    return img


# Glass and web

def glassy(g, tint, base=60):
    n = g.n
    a = np.full((n, n), float(base), dtype=np.float32)
    d = np.minimum(np.minimum(g.x, g.y), np.minimum(n - 1 - g.x, n - 1 - g.y))
    a[d < max(1, n // 32)] = 210
    a[(d >= max(1, n // 32)) & (d < 2 * max(1, n // 32))] = 120
    s = (g.x + g.y) % n
    streak = ((s > n * 0.34) & (s < n * 0.42)) | ((s > n * 0.5) & (s < n * 0.53))
    img = np.zeros((n, n, 4), dtype=np.float32)
    img[..., :3] = rgb(tint)
    img[..., 3] = np.where(streak & (d > 1), 150, a)
    img[streak & (d > 1), :3] = 255
    return img


GLASS = {'': 0xDDEEFF, 'blue': 0x5C9CF0, 'green': 0x5CD870, 'amber': 0xF0B040, 'purple': 0xA060E8, 'smoke': 0x707880}
for _name, _hex in GLASS.items():
    mat('glass' + ('_' + _name if _name else ''), bevel=False, band=0.0)(lambda g, h=_hex: glassy(g, h))


@mat('web', bevel=False, band=0.0)
def _(g):
    n = g.n
    c = n / 2

    def paint(d):
        for k in range(8):
            a = k * np.pi / 4
            d.line([(c, c), (c + np.cos(a) * n, c + np.sin(a) * n)], fill=(236, 240, 244, 235))
        for r in (n * 0.18, n * 0.34, n * 0.5):
            pts = [(c + np.cos(k * np.pi / 4) * r * (0.92 + 0.08 * (k % 2)), c + np.sin(k * np.pi / 4) * r * (0.92 + 0.08 * (k % 2))) for k in range(9)]
            d.line(pts, fill=(210, 216, 222, 200))
    layer = drawn(g, paint)
    layer[..., :3] = np.maximum(layer[..., :3], 200)
    return layer


# Hide, feather, chitin

def scales(g, c, size=8):
    n = g.n
    s = size * g.s
    owner = np.full((n, n), -1.0)
    shade = np.zeros((n, n))
    rim = np.zeros((n, n), dtype=bool)
    r = s * 0.62
    for j in range(int(n / (s / 2))):
        for i in range(int(n / s)):
            cx, cy = i * s + (j % 2) * s / 2, j * s / 2
            dx = np.abs(g.x + 0.5 - cx)
            dx = np.minimum(dx, n - dx)
            dy = np.abs(g.y + 0.5 - cy)
            dy = np.minimum(dy, n - dy)
            d = np.hypot(dx, dy * 1.0)
            inside = d < r
            owner[inside] = j
            shade[inside] = 1 - d[inside] / r
            rim[inside] = d[inside] > r * 0.78
    v = 0.2 + 0.7 * shade
    img = ramp(np.clip(v, 0, 1), c, 4)
    return np.where(rim[..., None], c[0] * 0.6, img)


mat('scale_green')(lambda g: scales(g, cols(0x10301A, 0x1E5A2E, 0x38904A, 0x72C878)))
mat('scale_red')(lambda g: scales(g, cols(0x3A0A0E, 0x701620, 0xA8303A, 0xE0646A)))
mat('scale_blue')(lambda g: scales(g, cols(0x0C1C3E, 0x183C74, 0x2C70B8, 0x66AEE8)))
mat('scale_black')(lambda g: scales(g, cols(0x08080C, 0x16161E, 0x2C2C3A, 0x4E4E64)))


def feather(g, c):
    n = g.n
    mid = n // 2
    d = np.abs(g.x - mid)
    barb = ((g.y * 1 - d * 1) % 4) / 4
    v = 0.25 + 0.5 * (1 - barb) + 0.15 * (vnoise(g, 3, 3) - 0.5) + 0.08 * (d < 2)
    img = ramp(np.clip(v, 0, 1), c, 4)
    vline(img, mid, 0, n - 1, c[-1])
    vline(img, mid - 1, 0, n - 1, c[0] * 0.8, 0.8)
    return img


mat('feather_white')(lambda g: feather(g, cols(0x8A8E98, 0xB8BCC6, 0xE0E4EA, 0xFFFFFF)))
mat('feather_dark')(lambda g: feather(g, cols(0x0C0D12, 0x1E2028, 0x363A46, 0x565C6C)))
mat('feather_red')(lambda g: feather(g, cols(0x4A0C12, 0x801C24, 0xB83840, 0xF07C84)))


def chitin(g, c, cells=4):
    n = g.n
    d1, d2, ids = worley(g, cells)
    dome = 1 - np.clip(d1 / (n / cells * 0.75), 0, 1)
    v = 0.15 + 0.6 * dome + 0.2 * (fbm(g, 3, 3) - 0.5)
    img = ramp(np.clip(v, 0, 1), c, 5)
    img = np.where(((d2 - d1) < 1.0)[..., None], c[0] * 0.5, img)
    hi = (dome > 0.82) & (g.x % 2 == 0)
    return np.where(hi[..., None], c[-1], img)


mat('chitin', band=0.22)(lambda g: chitin(g, cols(0x14100C, 0x30241A, 0x5A4430, 0x8E7650)))
mat('chitin_teal', band=0.22)(lambda g: chitin(g, cols(0x061A1E, 0x0E3C42, 0x1A6C74, 0x4CB0B4)))
mat('chitin_crimson', band=0.22)(lambda g: chitin(g, cols(0x1E0608, 0x44101A, 0x7C2430, 0xC05A66)))
mat('coral_blue')(lambda g: chitin(g, cols(0x0E2A6A, 0x1E4CB0, 0x3E7CE0, 0x8CB8FF), 5))
mat('coral_red')(lambda g: chitin(g, cols(0x5A0E0E, 0x9A2020, 0xD04A3C, 0xFF8E78), 5))
mat('wart')(lambda g: chitin(g, cols(0x3A0A12, 0x641624, 0x962C3A, 0xC4586A), 5))
mat('honey', band=0.24)(lambda g: chitin(g, cols(0x8A4A06, 0xC27A12, 0xEEA824, 0xFFD870), 3))
mat('slime', band=0.24)(lambda g: chitin(g, cols(0x1E5A1A, 0x3C9A2C, 0x6CD04C, 0xB6FA8C), 3))
mat('leaf')(lambda g: _leaf(g))


def _leaf(g):
    n = g.n
    d1, d2, _ = worley(g, 6)
    v = 0.3 + 0.5 * (fbm(g, 4, 4)) + 0.2 * np.clip((d2 - d1) / 3, 0, 1)
    img = ramp(np.clip(v, 0, 1), cols(0x16341A, 0x24581E, 0x3C8430, 0x68B848), 5)
    for k in range(4):
        x, y = int(g.rng.integers(0, n)), int(g.rng.integers(0, n))
        for j in range(5):
            put(img, x + j, y + j // 2, rgb(0x92DC70), 0.8)
    return img


# Engineering: rune, tech, circuit

GLYPHS = [
    ('..#..', '#.#.#', '.###.', '..#..', '.#.#.'), ('#...#', '.#.#.', '..#..', '.#.#.', '#...#'),
    ('###..', '..#..', '.###.', '..#..', '..###'), ('.#.#.', '.###.', '..#..', '.###.', '#...#'),
    ('#####', '#...#', '..#..', '#...#', '#####'), ('..#..', '.###.', '#.#.#', '..#..', '..#..'),
]


def runed(g, base, glow):
    img = metal(g, base, 1.3, scratches=3)
    n = g.n
    unit = n // 4
    k = 0
    for gy in range(2):
        for gx in range(3):
            glyph = GLYPHS[(gy * 3 + gx) % len(GLYPHS)]
            ox, oy = 4 + gx * (n // 3) + (2 if gy % 2 else 0), 6 + gy * (n // 2) - 1
            for r, rowbits in enumerate(glyph):
                for q, bit in enumerate(rowbits):
                    if bit == '#':
                        for dx in range(2):
                            for dy in range(2):
                                put(img, ox + q * 2 + dx, oy + r * 2 + dy, glow)
            k += 1
    halo = np.zeros((n, n), dtype=np.float32)
    lit = (np.abs(img[..., :3] - glow).sum(axis=2) < 30)
    halo[lit] = 1
    blur = (np.roll(halo, 1, 0) + np.roll(halo, -1, 0) + np.roll(halo, 1, 1) + np.roll(halo, -1, 1)) * 0.12
    img[..., :3] = img[..., :3] * (1 - blur[..., None] * (1 - lit[..., None])) + glow * blur[..., None] * (1 - lit[..., None])
    return img


mat('rune_metal', 64, band=0.1)(lambda g: runed(g, cols(0x14181E, 0x252B34, 0x3A4350, 0x566170), rgb(0x7CF0FF)))
mat('rune_gold', 64, band=0.14)(lambda g: runed(g, cols(0x3A2A0A, 0x6A4E14, 0x94722A, 0xB89444), rgb(0xFFF0A0)))


@mat('tech_panel', 64, band=0.14)
def _(g):
    n = g.n
    img = metal(g, cols(0x20262E, 0x38424E, 0x546270, 0x7A8A9A), 1.1, scratches=3)
    for p in (n // 2,):
        hline(img, 0, n - 1, p - 1, rgb(0x0C1014))
        hline(img, 0, n - 1, p, rgb(0x8AA0B4), 0.6)
        vline(img, p - 1, 0, n - 1, rgb(0x0C1014))
        vline(img, p, 0, n - 1, rgb(0x8AA0B4), 0.6)
    for ox, oy in ((0, 0), (32, 0), (0, 32), (32, 32)):                      # screws
        for sx, sy in ((4, 4), (27, 4), (4, 27), (27, 27)):
            x, y = ox + sx, oy + sy
            box(img, x, y, x + 1, y + 1, rgb(0x9AAABA))
            put(img, x + 1, y + 1, rgb(0x2A323C))
            put(img, x, y, rgb(0xDDE6EE))
    for i in range(5):                                                         # vents
        hline(img, 8, 23, 9 + i * 3, rgb(0x080B0E))
        hline(img, 8, 23, 10 + i * 3, rgb(0x7A8CA0), 0.5)
    box(img, 38, 8, 55, 23, rgb(0x0A1014))                                    # display with a trace
    inset(img, 38, 8, 55, 23, rgb(0x0A1014), rgb(0x9AAABA))
    for i, y in enumerate((20, 17, 18, 13, 15, 11)):
        put(img, 40 + i * 2, y, rgb(0x6CF0A0))
        put(img, 41 + i * 2, y, rgb(0x6CF0A0))
    for i, c in enumerate((0x6CF0A0, 0xFFC040, 0xFF5050)):                    # status lamps
        box(img, 8 + i * 5, 40, 10 + i * 5, 42, rgb(c))
        put(img, 8 + i * 5, 40, rgb(0xFFFFFF))
    for i in range(8):                                                         # warning stripes
        for y in range(48, 56):
            for x in range(8, 24):
                if ((x + y) // 3) % 2:
                    put(img, x, y, rgb(0xE8B820))
                else:
                    put(img, x, y, rgb(0x14161A))
    hline(img, 8, 23, 47, rgb(0x0A0C10))
    hline(img, 8, 23, 56, rgb(0x0A0C10))
    for r in range(3):                                                         # cable ports
        box(img, 40 + r * 6, 44, 44 + r * 6, 50, rgb(0x0A0E12))
        hline(img, 40 + r * 6, 44 + r * 6, 51, rgb(0x9AAABA), 0.6)
    return img


@mat('circuit', 64, band=0.1)
def _(g):
    n = g.n
    img = ramp(0.35 + 0.3 * fbm(g, 4, 4), cols(0x07261A, 0x0E3C2A, 0x165A3C, 0x1E7A50), 4)
    trace, glint = rgb(0x6CE8A8), rgb(0xD8FFE8)
    lines = [[(2, 8), (20, 8), (26, 14), (26, 30)], [(2, 14), (14, 14), (18, 18), (18, 40), (30, 52)], [(40, 4), (40, 20), (50, 30), (62, 30)],
             [(6, 58), (6, 46), (14, 38)], [(34, 62), (34, 44), (46, 44), (52, 38), (52, 28)], [(2, 52), (22, 52)], [(44, 54), (62, 54)],
             [(28, 22), (28, 36), (38, 36)], [(56, 6), (56, 18), (62, 24)]]

    def paint(d):
        for pts in lines:
            d.line(pts, fill=(108, 232, 168, 255), width=1)
    over(img, drawn(g, paint))
    for x, y in ((26, 30), (30, 52), (62, 30), (14, 38), (52, 28), (38, 36), (62, 24), (22, 52), (62, 54), (20, 8)):   # pads
        box(img, x - 1, y - 1, x + 1, y + 1, rgb(0xE8C85A))
        put(img, x, y, rgb(0x2A1C08))
    box(img, 36, 8, 47, 15, rgb(0x0A0E10))                                    # chip with pins
    inset(img, 36, 8, 47, 15, rgb(0x3A4048), rgb(0x05070A))
    for x in range(37, 47, 2):
        put(img, x, 7, glint)
        put(img, x, 16, glint)
    put(img, 38, 10, rgb(0x707880))
    box(img, 8, 20, 11, 27, rgb(0x2C3E6A))                                    # capacitors
    box(img, 12, 20, 15, 27, rgb(0x6A2C2C))
    put(img, 9, 21, rgb(0x6A8CC8))
    put(img, 13, 21, rgb(0xC87878))
    for _ in range(6):
        put(img, int(g.rng.integers(2, n - 2)), int(g.rng.integers(2, n - 2)), glint, 0.7)
    return img


# Energy: animated strips

ENERGY = {
    'blue': (0x0C2A4A, 0x2A78B8, 0x7AD0F0, 0xE6FBFF), 'amber': (0x5A2200, 0xC8680C, 0xFFB52E, 0xFFF4B8),
    'magenta': (0x3E0A44, 0xA420A8, 0xF058E0, 0xFFD6FA), 'void': (0x10062A, 0x4A1C98, 0x9A5CF0, 0xE4CCFF),
    'green': (0x0A3A18, 0x24A04A, 0x70E88C, 0xE0FFE6), 'white': (0x7C8AA0, 0xC4D0E0, 0xF0F6FF, 0xFFFFFF),
    'red': (0x3E0606, 0xB02010, 0xFF6020, 0xFFDC90),
}


def energy(name, c):
    c = cols(*c)
    state = {}

    def build(g, t):
        n = g.n
        if not state:
            state['w1'], state['w2'], state['w3'] = fbm(g, 3, 3) * 2 - 1, fbm(g, 3, 3) * 2 - 1, fbm(g, 5, 5)
            state['sparks'] = [(int(g.rng.integers(0, n)), int(g.rng.integers(2, n - 2)), int(g.rng.integers(1, 3))) for _ in range(5)]
        ph = 2 * np.pi * t / FRAMES
        a = np.sin(2 * np.pi * (3 * (g.x + 4 * state['w1']) / n) + ph)
        b = np.sin(2 * np.pi * (2 * (g.y + 4 * state['w2']) / n) - ph)
        d = np.sin(2 * np.pi * ((g.x + g.y) * 2 / n + state['w1'] * 0.6) + 2 * ph)
        v = (a + b + d) / 6 + 0.5
        v = np.clip((v * 0.75 + state['w3'] * 0.25 - 0.22) / 0.62, 0, 1)
        img = ramp(v, c, 6)
        for sx, sy, speed in state['sparks']:
            x = (sx + t * speed * 2) % n
            put(img, x, sy, c[-1])
            put(img, x - 1, sy, c[-2], 0.7)
        return img
    ANIM[name] = (32, build, {'band': 0.06, 'edge': 0.78, 'hi': 1.1, 'lo': 0.9})


for _name, _hex in ENERGY.items():
    energy('energy_' + _name, _hex)


NAMES = sorted(list(MATS) + list(ANIM))


def render(name, frame=0):
    """One material as an RGBA uint8 array (the first frame for the animated ones)."""
    if name in ANIM:
        size, build, options = ANIM[name]
        g = Gen(name, size)
        return finish(g, build(g, frame), **options)
    size, build, options = MATS[name]
    g = Gen(name, size)
    return finish(g, build(g), **options)


def write_all(folder=OUT):
    os.makedirs(folder, exist_ok=True)
    for name in NAMES:
        path = os.path.join(folder, name + '.png')
        if name in ANIM:
            strip = np.concatenate([render(name, t) for t in range(FRAMES)], axis=0)
            Image.fromarray(strip, 'RGBA').save(path)
            with open(path + '.mcmeta', 'w', encoding='utf-8', newline='\n') as f:
                json.dump({'animation': {'frametime': 2, 'interpolate': True}}, f)
                f.write('\n')
        else:
            Image.fromarray(render(name), 'RGBA').save(path)
    return len(NAMES)


def contact_sheet(path, columns=12, cell=96):
    from PIL import ImageDraw as D
    tiles = []
    for name in NAMES:
        t = Image.fromarray(render(name), 'RGBA').resize((cell, cell), Image.NEAREST)
        back = Image.new('RGBA', (cell, cell + 12), (46, 48, 56, 255))
        back.alpha_composite(t)
        D.Draw(back).text((1, cell), name[:cell // 6 + 2], fill=(220, 220, 230, 255))
        tiles.append(back)
    rows = (len(tiles) + columns - 1) // columns
    board = Image.new('RGBA', (columns * (cell + 4) + 4, rows * (cell + 16) + 4), (30, 30, 36, 255))
    for i, t in enumerate(tiles):
        board.paste(t, (4 + (i % columns) * (cell + 4), 4 + (i // columns) * (cell + 16)))
    board.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--sheet', metavar='FILE', help='also write a contact sheet')
    args = parser.parse_args()
    print('%d materials' % write_all())
    if args.sheet:
        contact_sheet(args.sheet)


if __name__ == '__main__':
    sys.exit(main())
