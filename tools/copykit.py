"""The shared half of the copies' art and data. One file for each copy, tools/copy_<number>.py, says what that copy looks like and
this builds everything it needs: the faces of its ores and ground, icons, gear models and worn sheets, what its creatures wear,
its biomes, its sky and its structures.

    python tools/copykit.py                 everything
    python tools/copykit.py --only 2        one copy
    python tools/copykit.py --sheet DIR     contact sheets to look at

A copy's file starts with `from copykit import *` and `c = Copy('2')`, then calls the methods of Copy. Gear models use the calls
of models.py with materials made by c.mat. Worn armour uses @armor and creatures @humanoid, both as elsewhere in tools.
"""

import argparse
import glob
import hashlib
import importlib
import io
import json
import math
import os
import random
import sys
import zipfile

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import armor as armor_tool  # noqa: E402
import flat  # noqa: E402
import mats  # noqa: E402
import mob_looks  # noqa: E402
import models as models_tool  # noqa: E402
from armor import *  # noqa: E402,F401,F403
from mob_looks import humanoid, shell, wolf  # noqa: E402,F401
from models import *  # noqa: E402,F401,F403

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data')
LOOM = os.path.join(os.path.expanduser('~'), '.gradle', 'caches', 'fabric-loom', '26.4')
COPIES = {}


def rgb(v):
    if isinstance(v, (tuple, list)):
        return tuple(v[:3])
    if isinstance(v, int):
        return v >> 16 & 255, v >> 8 & 255, v & 255
    return tuple(int(v.lstrip('#')[i:i + 2], 16) for i in (0, 2, 4))


def hexed(v):
    return '#%02x%02x%02x' % rgb(v)


def mixed(a, b, t):
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(rgb(a), rgb(b)))


def tones(base, count=5, contrast=1.0):
    """Light to dark round one colour. The light end leans warm and the dark end leans blue, as painted pixels do."""
    out = []
    for i in range(count):
        t = i / (count - 1) * 2 - 1
        out.append(mixed(base, (255, 250, 225), -t * 0.62 * contrast) if t < 0 else mixed(base, (14, 10, 34), t * 0.72 * contrast))
    return out


def rng(*key):
    return random.Random(int(hashlib.md5('|'.join(map(str, key)).encode()).hexdigest()[:12], 16))


_jars = {}


def jar(name='minecraft-client.jar'):
    if name not in _jars:
        _jars[name] = zipfile.ZipFile(os.path.join(LOOM, name))
    return _jars[name]


def vanilla(name):
    """A vanilla block texture, first frame, 16 by 16."""
    return Image.open(io.BytesIO(jar().read('assets/minecraft/textures/block/%s.png' % name))).convert('RGBA').crop((0, 0, 16, 16))


# ---------------------------------------------------------------- ground

def _field(r, cells):
    """Soft wrapping noise, 16 by 16, from 0 to 1."""
    grid = [[r.random() for _ in range(cells)] for _ in range(cells)]
    out = [[0.0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            fx, fy = x / 16 * cells, y / 16 * cells
            ix, iy = int(fx), int(fy)
            tx, ty = fx - ix, fy - iy
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a, b = grid[iy][ix], grid[iy][(ix + 1) % cells]
            c, d = grid[(iy + 1) % cells][ix], grid[(iy + 1) % cells][(ix + 1) % cells]
            out[y][x] = (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * ty
    return out


def ground_face(name, style, base, accent=None, second=None):
    """A ground texture. Styles: plain, speckle, strata, paper, lines, grid, tile, weave, scales, dots, sand, static, bark, ribs, moss,
    crackle, ice, shards, bubbles, swirl, planks, brick, print, plate."""
    r = rng(name)
    t = tones(base, 5, 0.55)
    ac = rgb(accent) if accent is not None else t[4]
    sc = rgb(second) if second is not None else t[0]
    soft, fine = _field(r, 4), _field(r, 8)
    im = Image.new('RGBA', (16, 16))

    def put(x, y, c):
        im.putpixel((x % 16, y % 16), tuple(c[:3]) + (255,))

    def level(v):
        return t[min(4, max(0, int(v * 5)))]

    for y in range(16):
        for x in range(16):
            v = 0.5 * soft[y][x] + 0.3 * fine[y][x] + 0.2 * r.random()
            col = level(0.15 + v * 0.7)
            if style == 'speckle' and r.random() < 0.1:
                col = ac if r.random() < 0.6 else sc
            elif style == 'strata':
                band = (y + int(2 * math.sin(x / 16 * math.tau) + soft[y][x] * 2)) % 8
                col = mixed(level(0.2 + v * 0.5), ac, 0.75) if band in (0, 1) else mixed(level(0.2 + v * 0.5), sc, 0.5) if band == 5 else col
            elif style == 'paper':
                col = mixed(t[1], t[2], v)
            elif style == 'lines' and y % 4 == 1 and (x + y * 3) % 16 not in (2, 3):
                col = mixed(col, ac, 0.8)
            elif style == 'grid' and (x % 8 == 0 or y % 8 == 0):
                col = ac
            elif style == 'tile':
                col = t[0] if x % 8 == 1 or y % 8 == 1 else ac if x % 8 == 0 or y % 8 == 0 else mixed(t[2], col, 0.4)
            elif style == 'weave':
                col = mixed(t[1 + x % 2], col, 0.3) if (x // 2 + y // 2) % 2 else mixed(ac, t[3 - y % 2], 0.5)
            elif style == 'scales':
                dx, dy = (x + (y // 4 % 2) * 4) % 8 - 3.5, y % 4
                col = t[1] if dy == 0 and abs(dx) < 3 else ac if dy == 3 or abs(dx) > 3.2 - dy * 0.2 else mixed(t[2], col, 0.5)
            elif style == 'dots' and (x % 4, y % 4) == (1, 1) and (x // 4 + y // 4) % 2 == 0:
                col = ac
            elif style == 'sand':
                col = level(0.3 + 0.35 * r.random() + 0.1 * math.sin((y + soft[y][x] * 5) / 16 * math.tau * 2))
            elif style == 'static':
                col = r.choice([t[0], t[2], t[4], ac, sc])
            elif style == 'bark':
                col = ac if (x + int(soft[y][x] * 4)) % 5 == 0 else level(0.2 + 0.6 * fine[(y // 3) % 16][x])
            elif style == 'ribs':
                col = [t[0], t[1], t[2], t[3], ac][(x + int(1.5 * math.sin(y / 16 * math.tau))) % 5]
            elif style == 'moss' and v > 0.52:
                col = mixed(ac, sc, r.random() * 0.7)
            put(x, y, col)
    if style in ('crackle', 'ice', 'shards'):
        pts = [(r.random() * 16, r.random() * 16) for _ in range(11 if style == 'shards' else 7)]
        for y in range(16):
            for x in range(16):
                ds = sorted((min(abs(x - px), 16 - abs(x - px)) ** 2 + min(abs(y - py), 16 - abs(y - py)) ** 2, i) for i, (px, py) in enumerate(pts))
                gap = math.sqrt(ds[1][0]) - math.sqrt(ds[0][0])
                if style == 'shards':
                    put(x, y, ac if gap < 0.6 else t[ds[0][1] % 4] if (x + y) % 7 else t[0])
                elif gap < 0.75:
                    put(x, y, ac)
                elif gap < 1.6 and style == 'ice':
                    put(x, y, sc)
    elif style == 'bubbles':
        for _ in range(7):
            cx, cy, rad = r.randrange(16), r.randrange(16), r.choice([1, 2, 2, 3])
            for a in range(24):
                put(cx + round(rad * math.cos(a)), cy + round(rad * math.sin(a)), ac)
            put(cx - rad // 2, cy - rad // 2, sc)
    elif style == 'swirl':
        for y in range(16):
            for x in range(16):
                a = math.sin((x + 3 * math.sin(y / 16 * math.tau)) / 8 * math.tau) + math.cos((y + 3 * math.cos(x / 16 * math.tau)) / 8 * math.tau)
                if abs(a) < 0.35:
                    put(x, y, ac)
                elif a > 1.3:
                    put(x, y, sc)
    elif style == 'planks':
        for y in range(16):
            for x in range(16):
                if y % 4 == 3 or (x + (y // 4) * 5) % 16 == 0:
                    put(x, y, ac)
    elif style == 'brick':
        for y in range(16):
            for x in range(16):
                if y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7:
                    put(x, y, ac)
                elif y % 4 == 0:
                    put(x, y, t[1])
    elif style == 'print':
        for y in range(1, 16, 3):
            x = 1
            while x < 15:
                n = r.choice([1, 2, 3, 4])
                for i in range(n):
                    if x + i < 15:
                        put(x + i, y, ac)
                x += n + 1
                if r.random() < 0.14:
                    break
    elif style == 'plate':
        for i in range(16):
            put(i, 0, t[0])
            put(0, i, t[0])
            put(i, 15, ac)
            put(15, i, ac)
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            put(x, y, sc)
    return im


# ---------------------------------------------------------------- ore

STAMPS = {
    'bead': ('01', '13'),
    'cube': ('0000', '1113', '1113', '3333'),
    'ring': ('.00.', '0..2', '1..3', '.23.'),
    'drop': ('.1.', '.0.', '012', '123'),
    'star': ('..1..', '..0..', '10023', '..2..', '..3..'),
    'bar': ('00001', '22223'),
    'eye': ('.111.', '10302', '.222.'),
    'shard': ('...0', '..12', '.12.', '12..', '2...'),
    'hook': ('011.', '0..2', '...2', '.33.'),
    'leaf': ('..01', '.012', '0123', '33..'),
}


def _spots(style, r):
    """Where the ore sits in its face, as {(x, y): tone}, 0 light to 3 dark."""
    px = {}
    places = [(1, 1), (9, 2), (4, 6), (11, 7), (1, 11), (7, 11), (12, 12)]
    r.shuffle(places)
    if style == 'clump':
        for cx, cy in places[:5]:
            w, h = r.choice([3, 4]), r.choice([2, 3, 4])
            for y in range(h):
                for x in range(w):
                    if not (x in (0, w - 1) and y in (0, h - 1) and w > 2 and h > 2):
                        px[((cx + x) % 16, (cy + y) % 16)] = min(3, int((x + y) / max(1, w + h - 2) * 3.2))
    elif style == 'vein':
        for k in range(2):
            y = r.randrange(8) + k * 8
            for x in range(16):
                y += r.choice([0, 0, 1, -1])
                for d in range(2 + (x % 5 == 0)):
                    px[(x, (y + d) % 16)] = min(3, d + (x % 3 == 0))
    elif style == 'flake':
        for _ in range(20):
            x, y = r.randrange(16), r.randrange(16)
            px[(x, y)] = r.randrange(3)
            px[((x + 1) % 16, y)] = 2
    elif style == 'wire':
        for cx, cy in places[:4]:
            for i in range(7):
                px[((cx + i) % 16, (cy + (i * 7 % 3)) % 16)] = i % 3
    else:
        stamp = STAMPS[style]
        for cx, cy in places[:7 if style == 'bead' else 5 if len(stamp[0]) < 5 else 4]:
            for y, row in enumerate(stamp):
                for x, ch in enumerate(row):
                    if ch != '.':
                        px[((cx + x) % 16, (cy + y) % 16)] = int(ch)
    return px


def ore_face(name, host, colour, style):
    image = host.copy()
    ramp = tones(colour, 4)
    spots = _spots(style, rng(name))
    for x, y in spots:
        for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
            at = (x + dx) % 16, (y + dy) % 16
            if at not in spots:
                image.putpixel(at, mixed(host.getpixel(at)[:3], (0, 0, 0), 0.42 if dx + dy > 0 else 0.22) + (255,))
    for at, tone in spots.items():
        image.putpixel(at, ramp[tone] + (255,))
    return image


# ---------------------------------------------------------------- flat icons. Digits are tones, 1 light to 5 dark. Rows are padded to 16.

RAW = {
    'lump': (3, '', '......223', '....2211233', '...221111233', '..2111122334', '.22111223344', '.21122233444', '.22223334445', '..2333344455', '..3344444555', '...44455555', '.....5555'),
    'twins': (2, '........22', '.......2112', '......211123', '......2112334', '..22..2223344', '.2112..33444', '.21123..555', '21112334', '21122344..22', '.2233445.2113', '..34455..21234', '...555...23345', '..........455'),
    'shards': (1, '..........2', '.........212', '...2.....2112', '..212...211123', '..2113..211234', '..21123.211234', '...21132112344', '...211232123445', '....2123312345', '....2112334455', '.....212334455', '.....22334455', '......334455', '.......4555'),
    'flakes': (2, '...222', '..21123...22', '..2123...2112', '...33...21123', '........2133', '..22.....3...2', '.2112.......213', '211234.222..233', '.2334.21123..3', '..33..211234', '.......23334', '...22...344', '...33'),
    'beads': (2, '......22', '.....2112..22', '.....2123.2112', '..22..33..2123', '.2112..22..33', '.2123.2112', '..33..2123.22', '.....3.33.2112', '....22....2123', '...2112....33', '...2123.22', '....33.2112', '.......2333'),
    'block': (2, '.......2', '.....22122', '...221111122', '..21111111223', '..22111122334', '..22222233344', '..22223333444', '..22233334444', '..22233344445', '..33333444455', '...333444455', '.....344455', '.......55'),
    'curl': (2, '......2222', '....2211122', '...211222112', '...2123..2123', '..2123....2123', '..2123.22..234', '..2123212..234', '..21123.2.2334', '...2112222334', '...22111233344', '....22233344', '......33344'),
    'crust': (3, '....2222222', '..2211111122', '.21122221112233', '.212.332221.234', '.2223..33223344', '..333.2.3334445', '.2234332334455', '.22334434445.5', '..334455455', '...445.55', '....55'),
}
PURE = {
    'ingot': (4, '.....2222222', '....211111123', '...2111111123', '..21111111233', '..22222222334', '.2233333333344', '.2233333333444', '.3333333334445', '.4444444444455', '..55555555555'),
    'gem': (2, '.....222222', '....21111223', '...2111122333', '..211112223334', '..222222333344', '..322223333445', '...32223334455', '...33223344455', '....332334455', '.....3234455', '......33455', '.......345', '........5'),
    'bead': (3, '.....22222', '....2111223', '...211112233', '..21111222334', '..21112223344', '..21122233344', '..22222333445', '..22333334455', '...333344455', '....4444555', '.....55555'),
    'plate': (2, '..222222222222', '.21111111111123', '.21222222222323', '.21211111122323', '.21211111222323', '.21211112223323', '.21211122233323', '.21211222333323', '.21222223333323', '.21333333333423', '.22222333333334', '..344444444444', '...5555555555'),
    'coil': (2, '....22222222', '...2111111223', '...2333333334', '....22222222', '...2111111223', '...2333333334', '....22222222', '...2111111223', '...2333333334', '....22222222', '...2111111223', '...2333333334', '....55555555'),
    'drop': (1, '.......22', '.......212', '......2112', '......21123', '.....211123', '.....2111233', '....21111233', '....211112334', '...2111122334', '...2111222344', '...2212223344', '....223333445', '.....3344455', '......5555'),
    'cube': (2, '.......22', '.....221122', '...2211111122', '..211111111112', '..222111111223', '..222221122333', '..222222233333', '..222222333334', '..222223333344', '..322233333444', '...33333334444', '.....33344455', '.......445'),
    'shard': (1, '...........22', '..........2112', '.........21123', '........211123', '.......2111233', '......21112334', '.....211123344', '....2111233445', '...21112334455', '..2112233445', '..212233445', '..22334455', '..3344455', '...5555'),
    'disc': (1, '.....222222', '...2211111223', '..211222211233', '..212333321233', '.21233..332123', '.2123....32123', '.2123....32124', '.2123....32134', '.22133..332234', '..22322223334', '..33222233344', '...333333444', '.....4444455'),
    'star': (1, '.......22', '.......12', '......2113', '......2123', '..2222112333322', '..2111111223333', '...2111122333', '....21112233', '....21122334', '...211123334', '...21123.3344', '..2112....3344', '..223......344', '..3..........5'),
    'rod': (1, '............22', '...........2113', '..........21123', '.........211233', '........211233', '.......211233', '......211233', '.....211233', '....211233', '...211233', '..211233', '..21233', '..2333', '...44'),
    'leaf': (2, '..........2222', '........221112', '......22111123', '.....211111233', '....2111121233', '...21111213334', '...2111213334', '..21112133344', '..2112133344', '..212133445', '..21333445', '..2344455', '.23'),
}
FOOD = {
    'loaf': (3, '.....2222222', '...221111a1223', '..21a11111a1233', '..2111a1111a234', '.21111111111234', '.22222222222334', '.33333333333345', '.3bbbbbbbbbb345', '..3bbbbbbbbb45', '...4444444455'),
    'bowl': (4, '...aaaaaaaaaa', '..aabaacaaabaa', '.2aaacaabaaacaa3', '.222aaaaaaaa3334', '..2222222333344', '..2222223333344', '...22223333344', '....222333344', '.....3333444', '......44455'),
    'flask': (1, '......3333', '......2224', '.......23', '.......23', '......2113', '.....21..13', '....21....13', '...2aaaaaaaa3', '...2aabaaaca3', '...2acaaabaa3', '...2aaaabaaa3', '....2aaaaaa3', '.....333333'),
    'fruit': (1, '.........cc', '........c.bb', '.......c.bbb', '....222c22', '...21112223', '..2111122233', '..2111222333', '..2112222334', '..2122223334', '..2222233344', '...22333344', '....333445', '.....4455'),
    'skewer': (1, '.............c', '............c', '..........aac', '.........a11a', '........ba1a', '.......b22b', '......ab2b', '.....a11b', '....ba1a', '...b22b', '...b2b', '...cb', '..c', '.c'),
    'wrap': (2, '..........222', '........22112', '......2211113', '....aa2111133', '...abca211133', '..acbaca1133', '..abcabc133', '..aacbac33', '...abca33', '....aa33', '......3'),
    'cake': (2, '.......aa', '......a..a', '...1111aa1111', '..111111111111', '..1a11a11a11a1', '..2a22a22a22a2', '..222222222223', '..bbbbbbbbbbbb', '..222222222233', '..222222222333', '...3333333334'),
    'jar': (1, '.....333333', '....22222224', '.....233334', '....21....13', '...2aaaaaaaa3', '...2aabaacaa3', '...2acaaaaba3', '...2aaabaaaa3', '...2abaaacaa3', '...2aaacaaba3', '...2aaaaaaaa3', '....33333333'),
    'tablet': (3, '...2222222222', '..211111111123', '..21a11a11a123', '..211111111123', '..222222222233', '..211111111123', '..21a11a11a123', '..211111111123', '..333333333334', '...4444444444'),
    'egg': (2, '......222', '.....21122', '....2111123', '....211a1223', '...2111112233', '...21a1112233', '...2111a12234', '...2111122334', '...22a1223344', '....22233344', '.....333445', '......4455'),
    'kettle': (1, '......3..3', '.....3....3', '....3......3', '.....222222', '....21111223..2', '...2111112233233', '...2111112233333', '...2111122233', '...2111222334', '...2222223334', '....33333344', '.....444444'),
    'sweet': (2, '.22..........22', '.212........213', '..2122222222213', '...21a1a1a123', '...2a1a1a1a23', '...21a1a1a133', '...2a1a1a1a33', '...21a1a1a134', '..2233333333443', '.233........344', '.33..........44'),
}


def _rows(shape):
    rows = ['.' * 16] * shape[0] + [row.ljust(16, '.') for row in shape[1:]]
    return rows + ['.' * 16] * (16 - len(rows))


def _icon_image(rows, colour, extras=None, outline=True):
    ramp = tones(colour, 5)
    keys = {str(i + 1): ramp[i] for i in range(5)}
    keys.update({k: rgb(v) for k, v in (extras or {}).items()})
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    solid = set()
    for y, row in enumerate(rows):
        if len(row) != 16 or len(rows) != 16:
            raise ValueError('an icon is 16 rows of 16, row %d is %r' % (y, row))
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), keys[ch] + (255,))
                solid.add((x, y))
    if outline:
        dark = mixed(ramp[4], (0, 0, 0), 0.45)
        for x, y in solid:
            for at in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if 0 <= at[0] < 16 and 0 <= at[1] < 16 and at not in solid:
                    im.putpixel(at, dark + (255,))
    return im


def _cube_icon(face):
    """A block as it looks in the pack: its face on the top and both sides."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in range(1, 15):
        half = x - 1 if x < 8 else 14 - x
        up, mid = 4 - round(half * 0.5), 4 + round(half * 0.5)
        for y in range(up, mid + 1):
            im.putpixel((x, y), mixed(face.getpixel(((x * 2 + y) % 16, (y * 3 + x) % 16))[:3], (255, 255, 255), 0.16) + (255,))
        for y in range(mid + 1, min(16, mid + 8)):
            im.putpixel((x, y), mixed(face.getpixel(((x - 1) * 2 % 16, (y - mid - 1) * 2 % 16))[:3], (0, 0, 0), 0.12 if x < 8 else 0.34) + (255,))
    return im


# ---------------------------------------------------------------- structures

class Build:
    """A structure drawn in code. X is across, Y up and Z deep. Y 0 is the ground course, so the floor people stand on is at 0."""

    def __init__(self, name, size, **palette):
        self.name, self.size, self.grid, self.palette = name, size, {}, {'air': 'minecraft:air'}
        self.loots, self.notes, self.stands, self.zones, self.why = [], [], [], {}, ''
        self.use(**palette)

    def use(self, **palette):
        for role, block in palette.items():
            self.palette[role] = 'civilcraft:' + block[3:] if block.startswith('cc:') else block if block.startswith('minecraft:') else 'minecraft:' + block
        return self

    def set(self, x, y, z, role):
        at = int(round(x)), int(round(y)), int(round(z))
        if role not in self.palette:
            raise ValueError('%s: no block called %r' % (self.name, role))
        if all(0 <= at[i] < self.size[i] for i in range(3)):
            self.grid[at] = role
        return self

    def get(self, x, y, z):
        return self.grid.get((x, y, z))

    def empty(self, x, y, z):
        return self.grid.get((x, y, z)) in (None, 'air')

    def fill(self, x0, y0, z0, x1, y1, z1, role):
        """A box. role may be a list, and then every block is picked from it, so no wall is one flat texture."""
        r = rng(self.name, x0, y0, z0)
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, role if isinstance(role, str) else r.choice(role))
        return self

    def room(self, x0, y0, z0, x1, y1, z1, role, inside='air'):
        """A hollow box."""
        self.fill(x0, y0, z0, x1, y1, z1, role)
        if x1 - x0 > 1 and y1 - y0 > 1 and z1 - z0 > 1:
            self.fill(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, inside)
        return self

    def walls(self, x0, y0, z0, x1, y1, z1, role):
        self.fill(x0, y0, z0, x1, y1, z0, role).fill(x0, y0, z1, x1, y1, z1, role)
        return self.fill(x0, y0, z0, x0, y1, z1, role).fill(x1, y0, z0, x1, y1, z1, role)

    def disc(self, cx, y, cz, radius, role, inner=0):
        r = rng(self.name, cx, y, cz)
        for x in range(int(cx - radius) - 1, int(cx + radius) + 2):
            for z in range(int(cz - radius) - 1, int(cz + radius) + 2):
                d = math.hypot(x - cx, z - cz)
                if d <= radius + 0.3 and (not inner or d > inner - 0.5):
                    self.set(x, y, z, role if isinstance(role, str) else r.choice(role))
        return self

    def tower(self, cx, y0, y1, cz, radius, role, inside='air'):
        """A round wall one block thick. inside fills it, or None leaves what is there."""
        for y in range(y0, y1 + 1):
            if inside:
                self.disc(cx, y, cz, radius - 1, inside)
            self.disc(cx, y, cz, radius, role, inner=radius)
        return self

    def ball(self, cx, cy, cz, radius, role, hollow=0, squash=1.0):
        r = rng(self.name, cx, cy, cz)
        for x in range(int(cx - radius) - 1, int(cx + radius) + 2):
            for y in range(int(cy - radius) - 1, int(cy + radius) + 2):
                for z in range(int(cz - radius) - 1, int(cz + radius) + 2):
                    d = math.sqrt((x - cx) ** 2 + ((y - cy) / squash) ** 2 + (z - cz) ** 2)
                    if d <= radius + 0.2 and (not hollow or d > radius - hollow):
                        self.set(x, y, z, role if isinstance(role, str) else r.choice(role))
        return self

    def line(self, a, b, role, thick=0):
        n = max(1, int(max(abs(b[i] - a[i]) for i in range(3)) * 1.5))
        for i in range(n + 1):
            p = [a[k] + (b[k] - a[k]) * i / n for k in range(3)]
            if thick:
                self.ball(p[0], p[1], p[2], thick, role)
            else:
                self.set(p[0], p[1], p[2], role)
        return self

    def arc(self, cx, cy, cz, radius, a0, a1, role, axis='z', thick=0):
        """A curve in the plane that faces an axis, in degrees from the right going up."""
        n = int(radius * 4)
        for i in range(n + 1):
            a = math.radians(a0 + (a1 - a0) * i / n)
            u, v = math.cos(a) * radius, math.sin(a) * radius
            p = (cx + u, cy + v, cz) if axis == 'z' else (cx, cy + v, cz + u) if axis == 'x' else (cx + u, cy, cz + v)
            if thick:
                self.ball(*p, thick, role)
            else:
                self.set(*p, role)
        return self

    def gable(self, x0, y, z0, x1, z1, stairs, ridge=None, overhang=1, end=None, axis='x'):
        """A pitched roof over a box with its ridge along an axis. stairs is a block name ending in _stairs, ridge and end are roles."""
        tag = stairs.replace('_stairs', '')
        self.use(**{tag + '_s': stairs + '[facing=south]', tag + '_n': stairs + '[facing=north]', tag + '_w': stairs + '[facing=west]', tag + '_e': stairs + '[facing=east]'})
        across = (z0, z1) if axis == 'x' else (x0, x1)
        along = (x0, x1) if axis == 'x' else (z0, z1)

        def lay(i, j, role, height):
            self.set(j, height, i, role) if axis == 'x' else self.set(i, height, j, role)

        step = 0
        while True:
            a, b = across[0] - overhang + step, across[1] + overhang - step
            if a > b:
                break
            for j in range(along[0] - overhang, along[1] + overhang + 1):
                if a == b:
                    lay(a, j, ridge or tag + ('_s' if axis == 'x' else '_e'), y + step)
                else:
                    lay(a, j, tag + ('_s' if axis == 'x' else '_e'), y + step)
                    lay(b, j, tag + ('_n' if axis == 'x' else '_w'), y + step)
            if end:
                for i in range(max(a + 1, across[0]), min(b, across[1] + 1)):
                    lay(i, along[0], end, y + step)
                    lay(i, along[1], end, y + step)
            step += 1
        return self

    def decay(self, share, seed=1, keep=0, roles=None):
        """Knocks blocks out, more the higher up. Nothing at or under keep is touched."""
        r = rng(self.name, 'decay', seed)
        for at, role in sorted(self.grid.items()):
            if role != 'air' and at[1] > keep and (roles is None or role in roles) and r.random() < share * (0.4 + at[1] / self.size[1]):
                self.grid[at] = 'air'
        return self

    def swap(self, role, other, share, seed=1):
        """Turns a share of one block into another: moss, cracks, wear."""
        r = rng(self.name, role, other, seed)
        for at, was in sorted(self.grid.items()):
            if was == role and r.random() < share:
                self.grid[at] = other
        return self

    def litter(self, x0, z0, x1, z1, role, share, y=1, seed=1):
        """Scatters something over a floor, only where there is floor and nothing on it."""
        r = rng(self.name, 'litter', role, seed)
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if self.empty(x, y, z) and not self.empty(x, y - 1, z) and r.random() < share:
                    self.set(x, y, z, role)
        return self

    def loot(self, x, y, z, facing='south', table=None, kind='chest'):
        self.loots.append({'pos': [x, y, z], 'kind': kind, 'facing': facing, 'table': table or self.name})
        return self.set(x, y, z, 'air')

    def note(self, x, y, z, title, *pages, facing='south'):
        """A lectern with something written on it."""
        self.notes.append({'pos': [x, y, z], 'facing': facing, 'title': title, 'pages': list(pages)})
        return self.set(x, y, z, 'air')

    def stand(self, x, y, z, yaw=0, look='plate'):
        """An armour stand: plate for a later Division's armour, or the id of an armour set."""
        self.stands.append({'pos': [x, y, z], 'yaw': yaw, 'look': look})
        return self

    def zone(self, name, x0, y0, z0, x1, y1, z1):
        self.zones[name] = {'box': [x0, y0, z0, x1, y1, z1]}
        return self

    def lair(self, boss, tunnel):
        """Marks a boss's place: the spot it wakes on and where the way down stands, both the first free block over the floor."""
        for name, (x, y, z) in (('boss', boss), ('tunnel', tunnel)):
            self.zone(name, x, y, z, x, y, z)
        return self

    def spec(self):
        """The spec file, with runs of one block joined into boxes so it stays small."""
        left = dict(self.grid)
        ops = []
        for at in sorted(left, key=lambda p: (p[1], p[0], p[2])):
            role = left.get(at)
            if role is None:
                continue
            x, y, z = at
            x1, y1, z1 = at
            while left.get((x, y, z1 + 1)) == role:
                z1 += 1
            while all(left.get((x1 + 1, y, k)) == role for k in range(z, z1 + 1)):
                x1 += 1
            while all(left.get((i, y1 + 1, k)) == role for i in range(x, x1 + 1) for k in range(z, z1 + 1)):
                y1 += 1
            for i in range(x, x1 + 1):
                for j in range(y, y1 + 1):
                    for k in range(z, z1 + 1):
                        del left[(i, j, k)]
            ops.append({'op': 'set', 'pos': [x, y, z], 'block': role} if (x1, y1, z1) == at else {'op': 'fill', 'box': [x, y, z, x1, y1, z1], 'block': role})
        used = {op['block'] for op in ops} - {'air'}
        return {'name': self.name, 'copy': self.copy, 'note': self.why, 'size': list(self.size), 'palette': {k: v for k, v in self.palette.items() if k in used}, 'ops': ops,
                'zones': self.zones, 'loot': self.loots, 'notes': self.notes, 'stands': self.stands}

    def picture(self, scale=5):
        """A view from a corner in the blocks' average colours, to judge the shape by."""
        sx, sy, sz = self.size
        s = scale
        im = Image.new('RGB', ((sx + sz) * s + 20, (sx + sz) * s // 2 + sy * s + 30), (28, 30, 38))
        d = ImageDraw.Draw(im)
        for x, y, z in sorted(self.grid, key=lambda p: (p[0] + p[2], p[1])):
            if self.empty(x, y, z) or not (self.empty(x + 1, y, z) or self.empty(x, y, z + 1) or self.empty(x, y + 1, z)):
                continue
            c = _block_colour(self.palette[self.grid[(x, y, z)]].split('[')[0])
            px, py = (x - z) * s + sz * s + 10, (x + z) * s // 2 + (sy - y) * s + 10
            d.polygon([(px, py), (px + s, py + s // 2), (px, py + s), (px - s, py + s // 2)], fill=mixed(c, (255, 255, 255), 0.15))
            d.polygon([(px - s, py + s // 2), (px, py + s), (px, py + 2 * s), (px - s, py + s + s // 2)], fill=mixed(c, (0, 0, 0), 0.12))
            d.polygon([(px + s, py + s // 2), (px, py + s), (px, py + 2 * s), (px + s, py + s + s // 2)], fill=mixed(c, (0, 0, 0), 0.34))
        return im


_colours = {}


def _block_colour(block):
    if block in _colours:
        return _colours[block]
    space, short = block.split(':')
    face = None
    if space == 'civilcraft':
        face = next((each.faces[short] for each in COPIES.values() if short in each.faces), None)
    else:
        tries = [short, short + '_side', short + '_top', short + '_front']
        for end in ('_stairs', '_slab', '_wall', '_fence', '_fence_gate', '_pressure_plate', '_button', '_pane', '_carpet', '_bed', '_wood', '_trapdoor', '_door'):
            if short.endswith(end):
                stem = short[:-len(end)]
                tries += [stem, stem + 's', stem + '_planks', stem + '_log', stem + '_wool', stem + '_block', stem + '_top', stem + '_door_bottom', stem + '_side']
        for name in tries:
            try:
                face = vanilla(name)
                break
            except KeyError:
                continue
    if face is None:
        _colours[block] = (150, 150, 150)
    else:
        px = [p for p in face.getdata() if p[3] > 60]
        _colours[block] = tuple(sum(p[i] for p in px) // max(1, len(px)) for i in range(3))
    return _colours[block]


# ---------------------------------------------------------------- one copy

NO_SPAWNS = {k: [] for k in ('ambient', 'axolotls', 'creature', 'misc', 'monster', 'underground_water_creature', 'water_ambient', 'water_creature')}


class Copy:
    def __init__(self, number):
        self.number = number
        self.faces, self.icons, self.structures, self.biomes, self.type = {}, {}, [], {}, None
        self.before = {'models': set(models_tool.REGISTRY), 'armor': set(armor_tool.REGISTRY), 'mats': set(mats.MATS) | set(mats.ANIM),
                       'looks': set(mob_looks.SUITS) | set(mob_looks.WOLVES) | set(mob_looks.SHELLS)}
        COPIES[number] = self

    def ground(self, name, style, base, accent=None, second=None):
        """One of the copy's own blocks, as registered by Kit.block."""
        self.faces[name] = ground_face(name, style, base, accent, second)
        self.icons[name] = _cube_icon(self.faces[name])
        return self

    def ore(self, name, colour, face, raw, pure, host='stone'):
        """One ore: its block on a host rock (a vanilla texture or one of this copy's grounds), what is cut and what it refines to."""
        self.faces[name + '_ore'] = ore_face(name, self.faces[host] if host in self.faces else vanilla(host), colour, face)
        self.icons['raw_' + name] = _icon_image(_rows(RAW[raw]), mixed(colour, (90, 84, 80), 0.18))
        self.icons['pure_' + name] = _icon_image(_rows(PURE[pure]), colour)
        return self

    def icon(self, name, colour, rows, **extras):
        """A hand drawn icon: digits 1 to 5 are tones of colour, letters are the extras. Short rows are padded."""
        self.icons[name] = _icon_image(_rows((0,) + tuple(rows)), colour, extras)
        return self

    def food(self, name, shape, colour, a=None, b=None, c=None):
        self.icons[name] = _icon_image(_rows(FOOD[shape]), colour, {'a': a or mixed(colour, (255, 255, 255), 0.4), 'b': b or mixed(colour, (0, 0, 0), 0.3), 'c': c or (90, 70, 50)})
        return self

    def mat(self, name, kind, colour, **options):
        """A material for this copy's gear: metal, crystal, rock, wood, cloth, enamel, scales, chitin, ice, satin, leather, feather, clay, wrap
        or energy, which glows and moves."""
        steps = [r << 16 | g << 8 | b for r, g, b in reversed(tones(colour, 5))]
        if kind == 'energy':
            mats.energy(name, steps)
            return name
        ramp = mats.cols(*steps)
        make = {'wrap': mats.wrapped}.get(kind) or getattr(mats, kind)
        mats.mat(name)(lambda g: make(g, ramp, **options))
        return name

    def world(self, sky, fog, height=384, min_y=-64, ambient=0.0, sun_at=None, clouds=None, cloud_height=192.33, fog_start=None, fog_end=None, light=0x0A0A0A,
              block_light=None, stars=None, sunlight=None, daylight=None, music='minecraft:music.game', mood='minecraft:ambient.cave', particle=None, chance=0.004):
        """The copy's sky. sun_at stops the clock with the sun at that angle in degrees (0 is noon, 90 the horizon); without it day and
        night pass as they do at home. daylight is how bright the open sky is from 0 to 1 when the clock is stopped."""
        a = {'minecraft:gameplay/bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'never'}, 'minecraft:gameplay/respawn_anchor_works': False,
             'minecraft:gameplay/monsters_burn': False, 'minecraft:visual/sky_color': hexed(sky), 'minecraft:visual/fog_color': hexed(fog),
             'minecraft:visual/ambient_light_color': hexed(light),
             'minecraft:audio/ambient_sounds': {'mood': {'block_search_extent': 8, 'offset': 2.0, 'sound': mood, 'tick_delay': 4000}},
             'minecraft:audio/background_music': {'default': {'max_delay': 16000, 'min_delay': 4000, 'sound': music}}}
        if clouds is not None:
            a['minecraft:visual/cloud_color'] = '#cc%02x%02x%02x' % rgb(clouds)
            a['minecraft:visual/cloud_height'] = float(cloud_height)
        for key, value in (('fog_start_distance', fog_start), ('fog_end_distance', fog_end), ('star_brightness', stars), ('sky_light_factor', daylight)):
            if value is not None:
                a['minecraft:visual/' + key] = float(value)
        for key, value in (('sky_light_color', sunlight), ('block_light_tint', block_light)):
            if value is not None:
                a['minecraft:visual/' + key] = hexed(value)
        if particle:
            a['minecraft:visual/ambient_particles'] = [{'particle': particle if isinstance(particle, dict) else {'type': 'minecraft:' + particle}, 'probability': chance}]
        self.type = {'ambient_light': ambient, 'attributes': a, 'coordinate_scale': 1.0, 'default_clock': 'minecraft:overworld', 'has_ceiling': False,
                     'has_ender_dragon_fight': False, 'has_skylight': True, 'height': height, 'infiniburn': '#minecraft:infiniburn_overworld',
                     'logical_height': height, 'min_y': min_y, 'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0,
                     'timelines': '#minecraft:in_overworld'}
        if sun_at is not None:
            a['minecraft:visual/sun_angle'] = float(sun_at)
            self.type.update(has_fixed_time=True, timelines='#minecraft:in_end')
        return self

    def biome(self, name, grass=0x7FB25A, foliage=None, water=0x3F76E4, sky=None, fog=None, fog_end=None, particle=None, chance=0.006, rain=False, temp=0.7, grows=None):
        """A biome. Nothing spawns or grows in it by itself unless grows names a vanilla biome whose plants and ores it borrows."""
        a = {'minecraft:gameplay/natural_mob_spawns': {'argument': {'spawn_costs': {}, 'spawns_by_category': NO_SPAWNS}, 'modifier': 'overlay'}}
        for key, value in (('sky_color', sky), ('fog_color', fog)):
            if value is not None:
                a['minecraft:visual/' + key] = hexed(value)
        if fog_end is not None:
            a['minecraft:visual/fog_end_distance'] = float(fog_end)
        if particle:
            a['minecraft:visual/ambient_particles'] = [{'particle': particle if isinstance(particle, dict) else {'type': 'minecraft:' + particle}, 'probability': chance}]
        features = json.loads(jar('minecraft-merged.jar').read('data/minecraft/worldgen/biome/%s.json' % grows))['features'] if grows else [[] for _ in range(11)]
        self.biomes[name] = {'attributes': a, 'carvers': [], 'downfall': 0.4, 'effects': {'water_color': hexed(water), 'grass_color': hexed(grass),
                             'foliage_color': hexed(grass if foliage is None else foliage)}, 'features': features, 'has_precipitation': rain, 'temperature': temp}
        return self

    def build(self, name, size, why, **palette):
        structure = Build(name, size, **palette)
        structure.why = 'LORE: ' + why
        structure.copy = self.number
        self.structures.append(structure)
        return structure

    def close(self):
        """Called once the file has been read: works out what it added to the other tools."""
        self.added = {'models': sorted(set(models_tool.REGISTRY) - self.before['models']), 'armor': sorted(set(armor_tool.REGISTRY) - self.before['armor']),
                      'mats': sorted((set(mats.MATS) | set(mats.ANIM)) - self.before['mats']),
                      'looks': sorted((set(mob_looks.SUITS) | set(mob_looks.WOLVES) | set(mob_looks.SHELLS)) - self.before['looks'])}
        mats.NAMES[:] = sorted(list(mats.MATS) + list(mats.ANIM))

    def write(self):
        for name, image in self.faces.items():
            _png(image, 'textures', 'block', name)
            _json(os.path.join(ASSETS, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'civilcraft:block/' + name}})
            _json(os.path.join(DATA, 'civilcraft', 'loot_table', 'blocks', name + '.json'), {'type': 'minecraft:block', 'pools': []})
        for name, image in self.icons.items():
            _png(image, 'textures', 'item', 'flat', name)
            _json(os.path.join(ASSETS, 'models', 'item', 'flat', name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'civilcraft:item/flat/' + name}})
        for name, biome in self.biomes.items():
            _json(os.path.join(DATA, 'civilcraft', 'worldgen', 'biome', 'copies', self.number, name + '.json'), biome)
        if self.type:
            _json(os.path.join(DATA, 'civilcraft', 'dimension_type', 'copies', self.number + '.json'), self.type)
        for structure in self.structures:
            with open(os.path.join(ROOT, 'structures', structure.name + '.json'), 'w', encoding='utf-8', newline='\n') as out:
                json.dump(structure.spec(), out, separators=(',', ':'))
                out.write('\n')


def _png(image, *path):
    path = os.path.join(ASSETS, *path) + '.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=False)


def _json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as out:
        json.dump(data, out, indent='\t')
        out.write('\n')


def load(only=None):
    """Reads every copy's file once, or only those of some copies, so one that is still being written stops nobody else."""
    wanted = None if not only else {'copy_' + (n[:-2].zfill(3) + 'h' if n.endswith('.5') else n.zfill(3) if n.isdigit() else '000') for n in only.split(',')}
    for path in sorted(glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'copy_*.py'))):
        name = os.path.splitext(os.path.basename(path))[0]
        if name not in sys.modules and (wanted is None or name in wanted):
            before = set(COPIES)
            importlib.import_module(name)
            for number in set(COPIES) - before:
                COPIES[number].close()


def tag():
    """Every block of every copy is cut with a pickaxe."""
    path = os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json')
    with open(path, encoding='utf-8') as f:
        values = json.load(f)['values']
    ours = {'civilcraft:' + name for c in COPIES.values() for name in c.faces}
    _json(path, {'replace': False, 'values': [v for v in values if v not in ours] + sorted(ours)})


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--only', metavar='NUMBER', help='one copy, or several with commas')
    parser.add_argument('--sheet', metavar='DIR', help='draw contact sheets into this folder')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    args = parser.parse_args()
    load(args.only)
    import armorfinish
    import preview
    with open(models_tool.ALLOWED, encoding='utf-8') as f:
        allowed = {line.strip() for line in f if line.strip()}
    everything = []
    for number, c in COPIES.items():
        if args.only and number not in args.only.split(','):
            continue
        built = [models_tool.build(name) for name in c.added['models']]
        for result in built:
            for tex in result.textures:
                if tex not in mats.NAMES and 'block/' + tex not in allowed:
                    raise SystemExit('%s uses a texture nobody has: %s' % (result.name, tex))
        everything += built
        suits = []
        for name in c.added['armor']:
            result = armor_tool.build(name)
            if result is None:
                raise SystemExit('armour ' + name + ' does not build')
            suits.append((name, result))
        if not args.dry:
            c.write()
            mats_written(c.added['mats'])
            for result in built:
                with open(os.path.join(models_tool.OUT, result.name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                    f.write(result.json())
            for name, (suit, (first, second), wing) in suits:
                for folder, image in (('humanoid', first), ('humanoid_leggings', second), ('wings', wing)):
                    if image is not None:
                        image.save(os.path.join(armor_tool.OUT, folder, name + '.png'), optimize=True)
                armorfinish.write(suit, name)
            for name in c.added['looks']:
                (mob_looks.build_suit if name in mob_looks.SUITS else mob_looks.build_wolf if name in mob_looks.WOLVES else mob_looks.build_shell)(name)
        print('copy %s: %d blocks, %d icons, %d models, %d suits, %d biomes, %d structures' % (number, len(c.faces), len(c.icons), len(built), len(suits), len(c.biomes), len(c.structures)))
        if args.sheet:
            os.makedirs(args.sheet, exist_ok=True)
            sheets(c, built, suits, args.sheet, preview, armorfinish)
    if not args.dry:
        tag()
        models_tool.write_motions(everything, ' ')
        with open(models_tool.MOTIONS_FILE, encoding='utf-8') as f:
            motions = json.load(f)
        motions.update({r.name: models_tool.motion_entry(r.name, models_tool.motion_for(r.name), False) for r in everything if models_tool.motion_for(r.name)})
        with open(models_tool.MOTIONS_FILE, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(motions, f, indent='\t', sort_keys=True)
            f.write('\n')


def mats_written(names):
    for name in names:
        path = os.path.join(mats.OUT, name + '.png')
        if name in mats.ANIM:
            import numpy as np
            Image.fromarray(np.concatenate([mats.render(name, t) for t in range(mats.FRAMES)], axis=0), 'RGBA').save(path)
            _json(path + '.mcmeta', {'animation': {'frametime': 2, 'interpolate': True}})
        else:
            Image.fromarray(mats.render(name), 'RGBA').save(path)


def sheets(c, built, suits, folder, preview, armorfinish):
    """Pictures to look at: every face and icon, the gear, the armour worn and the structures."""
    if c.faces or c.icons:
        flat.sheet(list(c.faces.items()) + list(c.icons.items()), os.path.join(folder, 'c%s_flat.png' % c.number), scale=3, columns=14)
    textures = preview.Textures(None)
    pictures = []
    for result in built:
        data = json.loads(result.json())
        gui = data['display']['gui']
        quads = preview.model_quads(data, textures)
        pictures.append(preview.render(quads, preview.display_matrix(gui['rotation']), size=128, scale=8 * gui['scale'][0], shift=(gui['translation'][0] * 8, gui['translation'][1] * 8)))
    if pictures:
        preview.sheet(pictures, 7, [result.name for result in built]).save(os.path.join(folder, 'c%s_gear.png' % c.number))
    for name, (suit, (first, second), wing) in suits:
        armor_tool.portrait(armorfinish.preview_sheet(suit), second, 420, wing).save(os.path.join(folder, 'c%s_worn_%s.png' % (c.number, name)))
    looks = []
    for name in c.added['looks']:
        if name in mob_looks.SUITS:
            looks.append((name, mob_looks.preview_suit(*mob_looks.build_suit(name))))
        elif name in mob_looks.SHELLS:
            kit, base = mob_looks.build_shell(name)
            looks.append((name, mob_looks.preview_shell(kit, base, mob_looks.SHELLS[name][3])))
    if looks:
        preview.sheet([image for _, image in looks], 4, [name for name, _ in looks]).save(os.path.join(folder, 'c%s_looks.png' % c.number))
    shots = [s.picture() for s in c.structures]
    if shots:
        board = Image.new('RGB', (sum(s.width for s in shots) + 10 * len(shots), max(s.height for s in shots) + 16), (28, 30, 38))
        x = 0
        for s, shot in zip(c.structures, shots):
            board.paste(shot, (x, 14))
            ImageDraw.Draw(board).text((x + 6, 2), s.name, fill=(230, 230, 230))
            x += shot.width + 10
        board.save(os.path.join(folder, 'c%s_sites.png' % c.number))


if __name__ == '__main__':
    import copykit
    copykit.main()
