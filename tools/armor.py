"""Paints the worn armour textures under assets/civilcraft/textures/entity/equipment.

Every armour set gets two 64x32 sheets in the standard layout: humanoid/<name>.png for the helmet, chestplate and
boots, humanoid_leggings/<name>.png for the leggings. A set is a short function in any tools/armor_*.py that says
which parts are covered, in which material, and what is drawn on top. This file does the shading: tone ramps with
cool shadows and warm lights, lit top edges, dark lower edges, a lip under every seam and a halo round anything
that glows.

    python tools/armor.py                 writes every sheet
    python tools/armor.py --preview DIR   also dresses a mannequin in each set and saves the pictures to DIR
    python tools/armor.py --only NAME     limits either to names that contain NAME

The same hat layer the player skin has is drawn for helmets, half a pixel further out. Paint on s.hat for brims,
crests and horns that should stand off the head.
"""

import argparse
import colorsys
import os
import random
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', 'entity', 'equipment')
WIDTH, HEIGHT = 64, 32
STEPS = 7
MIDDLE = 3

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


class Sheet:
    def __init__(self):
        self.mat = np.full((HEIGHT, WIDTH), -1, dtype=np.int16)
        self.tone = np.zeros((HEIGHT, WIDTH), dtype=np.float32)
        self.lit = {}


class Part:
    """One box of the body: its four side faces as one strip, with the top and bottom faces above it.

    Faces are named r (the outer side: the wearer's right), f (front), l (the inner side) and b (back). x counts
    from the left edge of a face as you look at it, y from its top.
    """

    def __init__(self, suit, sheet, x, y, w, d, h):
        self.suit, self.sheet = suit, sheet
        self.x, self.y, self.w, self.d, self.h = x, y, w, d, h
        self.start = {'r': 0, 'f': d, 'l': d + w, 'b': 2 * d + w}
        self.width = {'r': d, 'f': w, 'l': d, 'b': w}
        self.length = 2 * (w + d)

    def _at(self, face, x, y):
        return self.x + self.start[face] + x, self.y + self.d + y

    def _inside(self, face, x, y):
        return 0 <= x < self.width[face] and 0 <= y < self.h

    def px(self, face, x, y, mat, tone=0.0):
        if self._inside(face, x, y):
            tx, ty = self._at(face, x, y)
            self.sheet.mat[ty, tx] = self.suit.index(mat)
            self.sheet.tone[ty, tx] = tone
            self.sheet.lit.pop((tx, ty), None)
        return self

    def rect(self, face, x0, y0, x1, y1, mat, tone=0.0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.px(face, x, y, mat, tone)
        return self

    def rows(self, y0, y1, mat, tone=0.0, faces='rflb'):
        for face in faces:
            self.rect(face, 0, y0, self.width[face], y1, mat, tone)
        return self

    def cut(self, face, x0, y0, x1, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if self._inside(face, x, y):
                    tx, ty = self._at(face, x, y)
                    self.sheet.mat[ty, tx] = -1
                    self.sheet.lit.pop((tx, ty), None)
        return self

    def top(self, mat, tone=0.0, x0=0, y0=0, x1=None, y1=None):
        for y in range(y0, self.d if y1 is None else y1):
            for x in range(x0, self.w if x1 is None else x1):
                self.sheet.mat[self.y + y, self.x + self.d + x] = self.suit.index(mat)
                self.sheet.tone[self.y + y, self.x + self.d + x] = tone
        return self

    def under(self, mat, tone=0.0):
        for y in range(self.d):
            for x in range(self.w):
                self.sheet.mat[self.y + y, self.x + self.d + self.w + x] = self.suit.index(mat)
                self.sheet.tone[self.y + y, self.x + self.d + self.w + x] = tone
        return self

    def has(self, face, x, y):
        if not self._inside(face, x, y):
            return False
        tx, ty = self._at(face, x, y)
        return self.sheet.mat[ty, tx] >= 0

    def glow(self, face, x, y, colour):
        """A pixel that keeps its exact colour and tints what is next to it."""
        if self._inside(face, x, y):
            tx, ty = self._at(face, x, y)
            if self.sheet.mat[ty, tx] < 0:
                self.sheet.mat[ty, tx] = 0
            self.sheet.lit[(tx, ty)] = rgb(colour)
        return self

    def art(self, face, x, y, rows, key):
        """Stamps a little picture. key maps a character to a material name, (material, tone), a colour number that glows, or 'cut'."""
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in '. ':
                    continue
                what = key[ch]
                if what == 'cut':
                    self.cut(face, x + i, y + j, x + i + 1, y + j + 1)
                elif isinstance(what, int):
                    self.glow(face, x + i, y + j, what)
                elif isinstance(what, tuple):
                    self.px(face, x + i, y + j, what[0], what[1])
                else:
                    self.px(face, x + i, y + j, what)
        return self

    def shade(self, change, mat=None, faces='rflb'):
        """Adds change(face, x, y, along) to the tone of every painted pixel, or only those of one material. along counts round the strip."""
        wanted = None if mat is None else self.suit.index(mat)
        for face in faces:
            for y in range(self.h):
                for x in range(self.width[face]):
                    tx, ty = self._at(face, x, y)
                    here = self.sheet.mat[ty, tx]
                    if here >= 0 and (wanted is None or here == wanted):
                        self.sheet.tone[ty, tx] += change(face, x, y, self.start[face] + x)
        return self

    def light(self):
        """The shading every part gets: lit from the upper front, darker lower edges, a lip at every seam."""
        mat, tone = self.sheet.mat, self.sheet.tone
        face_light = {'f': 0.3, 'r': -0.05, 'l': -0.2, 'b': -0.3}
        top_painted = (mat[self.y:self.y + self.d, self.x + self.d:self.x + self.d + self.w] >= 0).any()

        def filled(along, y):
            if y < 0:
                return top_painted
            if y >= self.h:
                return False
            return mat[self.y + self.d + y, self.x + along % self.length] >= 0

        def material(along, y):
            return mat[self.y + self.d + y, self.x + along % self.length] if 0 <= y < self.h else -2

        for face in 'rflb':
            for y in range(self.h):
                for x in range(self.width[face]):
                    along = self.start[face] + x
                    tx, ty = self.x + along, self.y + self.d + y
                    if mat[ty, tx] < 0:
                        continue
                    delta = face_light[face] + (0.5 - y / (self.h - 1)) * 0.5
                    if not filled(along, y + 1):
                        delta -= 0.95
                    elif material(along, y + 1) != mat[ty, tx]:
                        delta += 0.3
                    if not filled(along, y - 1):
                        delta += 0.75
                    elif material(along, y - 1) != mat[ty, tx] and y > 0:
                        delta -= 0.45
                    if not filled(along - 1, y):
                        delta += 0.15
                    if not filled(along + 1, y):
                        delta -= 0.4
                    tone[ty, tx] += delta
        for y in range(self.d):
            for x in range(self.w):
                if mat[self.y + y, self.x + self.d + x] >= 0:
                    edge = x in (0, self.w - 1) or y in (0, self.d - 1)
                    tone[self.y + y, self.x + self.d + x] += 0.75 if not edge else 0.35
                if mat[self.y + y, self.x + self.d + self.w + x] >= 0:
                    tone[self.y + y, self.x + self.d + self.w + x] -= 1.2


class Suit:
    """A whole set: both sheets, the parts painted on them and the materials in use."""

    def __init__(self, name):
        self.name = name
        self.rng = random.Random(name)
        self.first, self.second = Sheet(), Sheet()
        self.materials = []
        self.names = {}
        self.head = Part(self, self.first, 0, 0, 8, 8, 8)
        self.hat = Part(self, self.first, 32, 0, 8, 8, 8)
        self.body = Part(self, self.first, 16, 16, 8, 4, 12)
        self.arm = Part(self, self.first, 40, 16, 4, 4, 12)
        self.foot = Part(self, self.first, 0, 16, 4, 4, 12)
        self.waist = Part(self, self.second, 16, 16, 8, 4, 12)
        self.leg = Part(self, self.second, 0, 16, 4, 4, 12)
        self.parts = [self.head, self.hat, self.body, self.arm, self.foot, self.waist, self.leg]

    def mat(self, name, colour, shine=0.0, grit=0.3, depth=1.0):
        """Declares a material. shine makes the lights whiter (metal), grit is how uneven the surface is."""
        self.names[name] = len(self.materials)
        self.materials.append((ramp(colour, shine, depth), grit))
        return self

    def index(self, name):
        if name not in self.names:
            raise KeyError(self.name + ' has no material ' + name)
        return self.names[name]

    def images(self):
        for part in self.parts:
            part.light()
        out = []
        for sheet in (self.first, self.second):
            pixels = np.zeros((HEIGHT, WIDTH, 4), dtype=np.uint8)
            for y in range(HEIGHT):
                for x in range(WIDTH):
                    index = sheet.mat[y, x]
                    if index < 0:
                        continue
                    tones, grit = self.materials[index]
                    tone = sheet.tone[y, x] + (self.rng.random() - 0.5) * 2 * grit
                    step = max(0, min(STEPS - 1, int(round(MIDDLE + tone))))
                    pixels[y, x] = tones[step] + (255,)
            for (x, y), colour in sheet.lit.items():
                for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= nx < WIDTH and 0 <= ny < HEIGHT and pixels[ny, nx, 3] and (nx, ny) not in sheet.lit:
                        pixels[ny, nx, :3] = (pixels[ny, nx, :3].astype(int) * 2 + np.array(colour)) // 3
            for (x, y), colour in sheet.lit.items():
                pixels[y, x] = colour + (255,)
            out.append(Image.fromarray(pixels, 'RGBA'))
        return out


# Surface patterns. Each one changes the tone of one material on a part.

def plates(part, mat, seams, faces='rflb'):
    """Horizontal plates: a dark seam on the rows given and a bright lip under each."""
    part.shade(lambda face, x, y, along: -1.3 if y in seams else (0.6 if y - 1 in seams else 0.0), mat, faces)


def scales(part, mat, strength=1.0, faces='rflb'):
    """Overlapping scales, each row shifted by one."""
    def change(face, x, y, along):
        phase = (along + (y // 2)) % 2
        return strength * ((0.55 if phase == 0 else -0.1) if y % 2 == 0 else (-0.75 if phase == 0 else 0.15))
    part.shade(change, mat, faces)


def weave(part, mat, strength=1.0, faces='rflb'):
    part.shade(lambda face, x, y, along: strength * (0.5 if (along + y) % 2 == 0 else -0.5), mat, faces)


def grain(part, mat, strength=1.0, faces='rflb'):
    """Upright streaks that keep their tone down the part, as bark and planks do."""
    streak = [part.suit.rng.uniform(-1, 1) for _ in range(part.length)]
    knots = {(part.suit.rng.randrange(part.length), part.suit.rng.randrange(part.h)) for _ in range(3)}
    part.shade(lambda face, x, y, along: strength * (streak[along] * 0.7 - (1.2 if (along, y) in knots else 0)), mat, faces)


def ribbed(part, mat, strength=1.0, faces='rflb'):
    """Upright ridges two pixels apart."""
    part.shade(lambda face, x, y, along: strength * (0.45 if along % 2 == 0 else -0.45), mat, faces)


def mottled(part, mat, strength=1.0, faces='rflb'):
    """Soft blotches, for hide, stone and anything that grew."""
    seed = [[part.suit.rng.uniform(-1, 1) for _ in range(part.length // 2 + 2)] for _ in range(part.h // 2 + 2)]
    part.shade(lambda face, x, y, along: strength * seed[y // 2][along // 2] * 0.8, mat, faces)


def cracks(part, mat, count, faces='rflb'):
    """Thin dark cracks that wander down the part."""
    marks = set()
    for _ in range(count):
        along, y = part.suit.rng.randrange(part.length), part.suit.rng.randrange(max(1, part.h - 3))
        for _ in range(part.suit.rng.randrange(3, 6)):
            marks.add((along % part.length, y))
            along += part.suit.rng.choice((-1, 0, 0, 1))
            y += 1
    part.shade(lambda face, x, y, along: -1.5 if (along, y) in marks else 0.0, mat, faces)


def speckle(part, mat, count, amount, faces='rflb'):
    """Single pixels pushed lighter or darker: spots, pits and studs."""
    marks = {(part.suit.rng.randrange(part.length), part.suit.rng.randrange(part.h)) for _ in range(count)}
    part.shade(lambda face, x, y, along: amount if (along, y) in marks else 0.0, mat, faces)


def folds(part, mat, strength=1.0, faces='rflb'):
    """Cloth: long soft creases that fall from top to bottom."""
    crease = [part.suit.rng.choice((-0.7, -0.2, 0.0, 0.2, 0.5)) for _ in range(part.length)]
    part.shade(lambda face, x, y, along: strength * crease[(along + y // 5) % part.length], mat, faces)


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
    """Every other pixel of a row, so a hem ends unevenly."""
    for face in faces:
        for x in range(part.width[face]):
            if (part.start[face] + x) % 2 == 0:
                part.px(face, x, row, mat, tone)


def sprinkle(part, colours, count, mat=None, faces='rflb'):
    """Glowing pixels dropped on painted places, or only on one material."""
    wanted = None if mat is None else part.suit.index(mat)
    spots = []
    for face in faces:
        for y in range(part.h):
            for x in range(part.width[face]):
                tx, ty = part._at(face, x, y)
                here = part.sheet.mat[ty, tx]
                if here >= 0 and (wanted is None or here == wanted):
                    spots.append((face, x, y))
    part.suit.rng.shuffle(spots)
    for n, (face, x, y) in enumerate(spots[:count]):
        part.glow(face, x, y, colours[n % len(colours)])


# The mannequin

def _box(texture, x0, y0, z0, w, h, d, u, v, grow=0.0, mirror=False):
    """The six faces of a body box with its share of the sheet. Front is -Z and the wearer's right is +X."""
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
        uv = np.array([[left, fv], [right, fv], [right, fv + fh], [left, fv + fh]], dtype=float)
        quads.append((np.array(corners, dtype=float), uv, texture, np.array(normal, dtype=float)))
    return quads


def mannequin(first, second):
    """Quads of a plain figure wearing the two sheets, in the proportions of a player."""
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
    return quads


def portrait(first, second, size=200):
    """The figure from the front and from behind, side by side."""
    import preview
    quads = mannequin(first, second)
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
    args = parser.parse_args()
    load('armor', args.drafts)

    names = sorted(name for name in REGISTRY if not args.only or args.only in name)
    tiles, labels, flats = [], [], []
    for name in names:
        suit = Suit(name)
        REGISTRY[name](suit)
        first, second = suit.images()
        if not args.dry:
            for folder, image in (('humanoid', first), ('humanoid_leggings', second)):
                os.makedirs(os.path.join(OUT, folder), exist_ok=True)
                image.save(os.path.join(OUT, folder, name + '.png'))
        if args.preview:
            tiles.append(portrait(first, second))
            labels.append(name)
            flat = Image.new('RGBA', (WIDTH * 2 + 2, HEIGHT), (0, 0, 0, 0))
            flat.paste(first, (0, 0))
            flat.paste(second, (WIDTH + 2, 0))
            flats.append(flat.resize((flat.size[0] * 4, flat.size[1] * 4), Image.NEAREST))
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
