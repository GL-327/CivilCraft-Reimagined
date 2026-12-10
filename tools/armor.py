"""Paints the worn armour textures under assets/civilcraft/textures/entity/equipment, pixel by pixel.

Every set gets two sheets of 64x32, the size of a player skin: humanoid/<name>.png (helmet, chestplate, boots) and
humanoid_leggings/<name>.png (leggings). A set with wings also gets wings/<name>.png, the size of the vanilla elytra. A set is
a function in any tools/armor_*.py that declares colour ramps, lays a shaded base on each part and places the motif by hand with
character maps. Nothing is blurred or generated at random: every pixel is a decision. See the armour section of tools/README.md.

    python tools/armor.py                 writes every sheet (a spec that fails to build is skipped and its sheets stay as they are)
    python tools/armor.py --preview DIR   also dresses a mannequin in a plain player skin and saves the pictures to DIR
    python tools/armor.py --only NAME     limits either to names that contain NAME
"""

import argparse
import colorsys
import os
import re
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', 'entity', 'equipment')
WIDTH, HEIGHT = 64, 32
CLEAR, KEEP = '.', '_'
REGISTRY = {}
SIDES = 'rflb'

# How much darker (positive) or lighter (negative) each face sits in the ramp. Light comes from the upper left, always.
BIAS = {'t': -1, 'r': 0, 'f': 0, 'l': 1, 'b': 1, 'u': 1}


def armor(name):
    """Registers a set. The function gets an empty Suit and paints it."""
    def wrap(paint):
        if name in REGISTRY:
            raise ValueError('two sets named ' + name)
        REGISTRY[name] = paint
        return paint
    return wrap


def rgb(value):
    """A colour as (r, g, b) from 0xRRGGBB, 'RRGGBB', '#RRGGBB' or a tuple."""
    if isinstance(value, str):
        return (int(value.lstrip('#')[0:2], 16), int(value.lstrip('#')[2:4], 16), int(value.lstrip('#')[4:6], 16))
    if isinstance(value, int):
        return ((value >> 16) & 255, (value >> 8) & 255, value & 255)
    return tuple(int(c) for c in value[:3])


def _toward(hue, target, amount):
    return (hue + (((target - hue + 0.5) % 1.0) - 0.5) * amount) % 1.0


def make_ramp(base, count=4):
    """count hand-feel tones round a base colour, lightest first. The base sits second from the light end (third for 5).
    Lights get warmer and paler, shadows get cooler and richer, so a ramp never just goes grey."""
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in rgb(base)))
    mid = (count - 1) // 2
    out = []
    for i in range(count):
        k = i - mid
        if k < 0:
            t = -k
            hh, ss, vv = _toward(h, 0.14, 0.07 * t), s * (1 - 0.2 * t), v + (1 - v) * 0.4 * t
        else:
            t = k
            hh, ss, vv = _toward(h, 0.72, 0.08 * t), min(1.0, s * (1 + 0.1 * t) + 0.03 * t), v * (1 - 0.27 * t)
        r, g, b = colorsys.hsv_to_rgb(hh, max(0.0, min(1.0, ss)), max(0.0, min(1.0, vv)))
        out.append((round(r * 255), round(g * 255), round(b * 255)))
    return out


class Sheet:
    """One 64x32 sheet. Every pixel is fully opaque or fully clear."""

    def __init__(self, width=WIDTH, height=HEIGHT):
        self.px = np.zeros((height, width, 4), dtype=np.uint8)

    def used(self):
        return bool((self.px[..., 3] > 0).any())

    def image(self):
        return Image.fromarray(self.px.copy(), 'RGBA')


class Part:
    """One box of the body: six faces laid out as on a player skin.

    Faces are r (the outer side, the wearer's right), f front, l (inner side), b back, t top and u underside. Every face is a grid
    of pixels counted from its top left corner: x to the right, y down. f and b are w by h, r and l are d by h, t and u are w by d.
    """

    def __init__(self, suit, name, sheet, x, y, w, d, h):
        self.suit, self.name, self.sheet = suit, name, sheet
        self.w, self.d, self.h = w, d, h
        self.faces = {
            'r': (x, y + d, d, h), 'f': (x + d, y + d, w, h), 'l': (x + d + w, y + d, d, h), 'b': (x + 2 * d + w, y + d, w, h),
            't': (x + d, y, w, d), 'u': (x + d + w, y, w, d),
        }
        self.strip = {'r': 0, 'f': d, 'l': d + w, 'b': 2 * d + w}

    def size(self, face):
        return self.faces[face][2], self.faces[face][3]

    # Reading and writing single pixels

    def _where(self, face, x, y):
        ox, oy, fw, fh = self.faces[face]
        if not (0 <= x < fw and 0 <= y < fh):
            raise IndexError('%s.%s: pixel (%d, %d) is outside the %dx%d face' % (self.name, face, x, y, fw, fh))
        return oy + y, ox + x

    def put(self, face, x, y, ref):
        """Sets one pixel to a colour reference, or clears it when ref is None."""
        r, c = self._where(face, x, y)
        self.sheet.px[r, c] = (0, 0, 0, 0) if ref is None else self.suit.rgba(ref)
        return self

    def get(self, face, x, y):
        r, c = self._where(face, x, y)
        return tuple(int(v) for v in self.sheet.px[r, c])

    def solid(self, face, x, y):
        fw, fh = self.size(face)
        return 0 <= x < fw and 0 <= y < fh and self.get(face, x, y)[3] > 0

    def _regions(self, faces, rows):
        y0, y1 = rows if rows else (0, self.h)
        if not (0 <= y0 < y1 <= self.h):
            raise ValueError('%s: rows %s are outside 0 to %d' % (self.name, (y0, y1), self.h))
        for face in faces:
            if face in SIDES:
                yield face, 0, y0, self.size(face)[0], y1
            elif face == 't' and y0 == 0:
                yield face, 0, 0, self.w, self.d
            elif face == 'u' and y1 == self.h:
                yield face, 0, 0, self.w, self.d

    def _ramp(self, ramp):
        return self.suit.ramps[ramp]

    # Placing by hand

    def map(self, face, rows, x=0, y=0, mirror=False):
        """Stamps a picture made of characters. '.' clears a pixel, '_' leaves what is there, any other character is a colour from
        s.ramp(...) or s.dot(...). mirror=True stamps the reflection across the middle of the face as well (for symmetric faces)."""
        if isinstance(rows, str):
            rows = rows.strip('\n').split('\n')
        fw, fh = self.size(face)
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch == KEEP:
                    continue
                cx, cy = x + dx, y + dy
                self._stamp(face, cx, cy, ch)
                if mirror:
                    self._stamp(face, fw - 1 - cx, cy, ch)
        return self

    def _stamp(self, face, x, y, ch):
        if ch == CLEAR:
            self.put(face, x, y, None)
        else:
            self.put(face, x, y, ch)

    def rect(self, face, x0, y0, x1, y1, ref):
        """Fills x0..x1-1 by y0..y1-1 (ref None clears it)."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(face, x, y, ref)
        return self

    def clear(self, face, x0, y0, x1, y1):
        return self.rect(face, x0, y0, x1, y1, None)

    def dots(self, face, ref, *points, mirror=False):
        """Sets the listed (x, y) pixels to one colour."""
        fw = self.size(face)[0]
        for x, y in points:
            self.put(face, x, y, ref)
            if mirror:
                self.put(face, fw - 1 - x, y, ref)
        return self

    def hline(self, face, y, x0, x1, ref):
        return self.rect(face, x0, y, x1, y + 1, ref)

    def vline(self, face, x, y0, y1, ref):
        return self.rect(face, x, y0, x + 1, y1, ref)

    def line(self, face, x0, y0, x1, y1, ref):
        """A one pixel line with no gaps, including diagonals."""
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            t = i / n if n else 0
            self.put(face, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), ref)
        return self

    def notch(self, face, side, depths):
        """Cuts the edge of a face to a profile: side is b (bottom), t (top), l or r, depths is how many pixels to clear at each
        position along that edge, left to right or top to bottom. [0, 2, 0, 1] makes a hem with two teeth."""
        fw, fh = self.size(face)
        for i, depth in enumerate(depths):
            for k in range(depth):
                if side == 'b':
                    self.put(face, i, fh - 1 - k, None)
                elif side == 't':
                    self.put(face, i, k, None)
                elif side == 'l':
                    self.put(face, k, i, None)
                else:
                    self.put(face, fw - 1 - k, i, None)
        return self

    def mirror(self, face, y0=0, y1=None):
        """Copies the left half of a face over its right half, reflected, so the face is symmetric."""
        fw, fh = self.size(face)
        for y in range(y0, fh if y1 is None else y1):
            for x in range(fw // 2):
                r, c = self._where(face, x, y)
                r2, c2 = self._where(face, fw - 1 - x, y)
                self.sheet.px[r2, c2] = self.sheet.px[r, c]
        return self

    def copy(self, src, dst, flip=False):
        """Copies one face onto another of the same size, optionally reflected."""
        if self.size(src) != self.size(dst):
            raise ValueError('%s: %s and %s differ in size' % (self.name, src, dst))
        fw, fh = self.size(src)
        for y in range(fh):
            for x in range(fw):
                r, c = self._where(src, x, y)
                r2, c2 = self._where(dst, fw - 1 - x if flip else x, y)
                self.sheet.px[r2, c2] = self.sheet.px[r, c]
        return self

    # Laying a shaded base. Ramps run from the lightest tone (0) to the darkest.

    def fill(self, ref, faces='rflbtu', rows=None):
        """Flat colour over faces, which for the sides may be limited to rows=(y0, y1). No shading: for parts that stay one block."""
        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            self.rect(face, x0, y0, x1, y1, ref)
        return self

    def shade(self, ramp, tone=None, faces='rflbtu', rows=None, rim='tlbr'):
        """The base coat: each face in one tone of the ramp, a step lighter on the top and left edges and a step darker on the
        bottom and right edges (rim chooses which of t l b r), and the faces turned from the light one step each (top lightest, inner
        side and back darker). tone is the middle tone, default the base of the ramp."""
        tones = self._ramp(ramp)
        top = len(tones) - 1
        mid = (top // 2) if tone is None else tone
        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            base = mid + BIAS[face]
            for y in range(y0, y1):
                for x in range(x0, x1):
                    t = base
                    if 'l' in rim and x == x0:
                        t -= 1
                    if 't' in rim and y == y0:
                        t -= 1
                    if 'r' in rim and x == x1 - 1:
                        t += 1
                    if 'b' in rim and y == y1 - 1:
                        t += 1
                    self.put(face, x, y, (ramp, max(0, min(top, t))))
        return self

    def bands(self, ramp, rows, step=3, offsets=(-1, 0, 1), tone=None, faces=SIDES, shift=0):
        """Horizontal plates one on top of the next from row y0 to y1: every step rows read lighter at the top edge and darker at
        the bottom, the way an overlapping lame does. offsets are the tone changes down one band (as many as step)."""
        tones = self._ramp(ramp)
        top = len(tones) - 1
        mid = (top // 2) if tone is None else tone
        y0, y1 = rows
        for face, fx0, fy0, fx1, fy1 in self._regions(faces, rows):
            for y in range(y0, y1):
                k = (y - y0 + shift) % step
                t = max(0, min(top, mid + BIAS[face] + offsets[k % len(offsets)]))
                for x in range(fx0, fx1):
                    self.put(face, x, y, (ramp, t))
        return self

    def streak(self, ramp, tones=(0,), period=6, phase=0, rows=None, faces=SIDES):
        """Diagonal shine streaks like / across painted pixels, continuing round the part: for metal. tones is the colour of each
        pixel across the streak, brightest first, so (0, 1) is a bright line with a soft side."""
        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            for y in range(y0, y1):
                for x in range(x0, x1):
                    k = (self._strip(face, x) + y + phase) % period
                    if k < len(tones) and self.solid(face, x, y):
                        self.put(face, x, y, (ramp, tones[k]))
        return self

    def checker(self, ramp, tone, rows=None, faces=SIDES, sparse=True, phase=0):
        """A sparse checker over painted pixels, for cloth: sparse puts a pixel at every other column of every other row,
        offset on alternate rows, otherwise every second pixel is set."""
        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            for y in range(y0, y1):
                for x in range(x0, x1):
                    a = self._strip(face, x)
                    hit = (y % 2 == 0 and (a + phase) % 2 == (y // 2) % 2) if sparse else (a + y + phase) % 2 == 0
                    if hit and self.solid(face, x, y):
                        self.put(face, x, y, (ramp, tone))
        return self

    def tile(self, rows, y0=0, y1=None, faces=SIDES, x0=0):
        """Repeats a small character picture over the sides from row y0 to y1, counting along the whole strip so the pattern runs
        round the corners. Use it for scales, leaves, plates and weave. '_' leaves a pixel, '.' clears it."""
        if isinstance(rows, str):
            rows = rows.strip('\n').split('\n')
        y1 = self.h if y1 is None else y1
        for face, fx0, fy0, fx1, fy1 in self._regions(faces, (y0, y1)):
            for y in range(y0, y1):
                row = rows[(y - y0) % len(rows)]
                for x in range(fx0, fx1):
                    ch = row[(self._strip(face, x) + x0) % len(row)]
                    if ch != KEEP:
                        self._stamp(face, x, y, ch)
        return self

    def trim(self, ref, edges='b', faces=SIDES, rows=None, width=1):
        """A line along the edges of the faces: edges is any of t l b r. With rows the top and bottom edges are those of the rows."""
        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            for k in range(width):
                if 't' in edges:
                    self.rect(face, x0, y0 + k, x1, y0 + k + 1, ref)
                if 'b' in edges:
                    self.rect(face, x0, y1 - 1 - k, x1, y1 - k, ref)
                if 'l' in edges:
                    self.rect(face, x0 + k, y0, x0 + k + 1, y1, ref)
                if 'r' in edges:
                    self.rect(face, x1 - 1 - k, y0, x1 - k, y1, ref)
        return self

    def outline(self, ramp, light=0, dark=None, faces=SIDES, borders='b', rows=None):
        """Edges the cut shapes: a painted pixel with a clear neighbour above or to the left takes the light tone, one with a clear
        neighbour below or to the right takes the dark tone (dark wins), so a cut-out is lit like the rest. borders names the face
        edges to count as clear (b is the hem, t the crown, l and r the sides)."""
        tones = self._ramp(ramp)
        dark = len(tones) - 1 if dark is None else dark

        def clear(face, x, y, fw, fh, edge):
            if x < 0:
                return 'l' in borders
            if x >= fw:
                return 'r' in borders
            if y < 0:
                return 't' in borders
            if y >= fh:
                return 'b' in borders
            return not self.solid(face, x, y)

        for face, x0, y0, x1, y1 in self._regions(faces, rows):
            fw, fh = self.size(face)
            todo = []
            for y in range(y0, y1):
                for x in range(x0, x1):
                    if not self.solid(face, x, y):
                        continue
                    t = None
                    if clear(face, x - 1, y, fw, fh, 'l') or clear(face, x, y - 1, fw, fh, 't'):
                        t = light
                    if clear(face, x + 1, y, fw, fh, 'r') or clear(face, x, y + 1, fw, fh, 'b'):
                        t = dark
                    if t is not None:
                        todo.append((x, y, t))
            for x, y, t in todo:
                self.put(face, x, y, (ramp, t))
        return self

    def _strip(self, face, x):
        return self.strip[face] + x if face in SIDES else x


class Suit:
    """A whole set: the sheets, the parts painted on them and the colours in use."""

    def __init__(self, name):
        self.name = name
        self.ramps = {}
        self.chars = {}
        self.first, self.second, self.third = Sheet(), Sheet(), Sheet()
        self.head = Part(self, 'head', self.first, 0, 0, 8, 8, 8)
        self.hat = Part(self, 'hat', self.first, 32, 0, 8, 8, 8)
        self.body = Part(self, 'body', self.first, 16, 16, 8, 4, 12)
        self.arm = Part(self, 'arm', self.first, 40, 16, 4, 4, 12)
        self.foot = Part(self, 'foot', self.first, 0, 16, 4, 4, 12)
        self.waist = Part(self, 'waist', self.second, 16, 16, 8, 4, 12)
        self.leg = Part(self, 'leg', self.second, 0, 16, 4, 4, 12)
        # The wing of the elytra model: a box 10 wide, 20 tall and 2 deep. b is the side seen from behind, f the lining.
        self.wing = Part(self, 'wing', self.third, 22, 0, 10, 2, 20)

    def ramp(self, name, tones, chars):
        """Declares a colour ramp, lightest tone first. tones is a list of colours, or one base colour to build the ramp from.
        chars is one character per tone, used in maps. Three to five tones is right."""
        if isinstance(tones, (int, str)) and not isinstance(tones, list):
            tones = make_ramp(tones, len(chars))
        tones = [rgb(t) for t in tones]
        if len(tones) != len(chars):
            raise ValueError('%s: ramp %s has %d tones and %d characters' % (self.name, name, len(tones), len(chars)))
        if name in self.ramps:
            raise ValueError('%s: ramp %s declared twice' % (self.name, name))
        self.ramps[name] = tones
        for i, ch in enumerate(chars):
            self.dot(ch, tones[i])
        return self

    def dot(self, char, colour):
        """Binds one character to a single colour (glows, eyes, gems)."""
        if len(char) != 1 or char in CLEAR + KEEP + ' ':
            raise ValueError('%s: %r cannot be a colour character' % (self.name, char))
        if char in self.chars:
            raise ValueError('%s: character %r is used twice' % (self.name, char))
        self.chars[char] = rgb(colour)
        return self

    def rgba(self, ref):
        """A colour reference as (r, g, b, 255): a map character, ('ramp', tone), 'ramp:tone' or a colour number."""
        if isinstance(ref, tuple) and len(ref) == 2 and isinstance(ref[0], str):
            tones = self.ramps[ref[0]]
            if not 0 <= ref[1] < len(tones):
                raise IndexError('%s: ramp %s has no tone %d' % (self.name, ref[0], ref[1]))
            return tuple(tones[ref[1]]) + (255,)
        if isinstance(ref, tuple):
            return tuple(rgb(ref)) + (255,)
        if isinstance(ref, str):
            if len(ref) == 1:
                if ref not in self.chars:
                    raise KeyError('%s: no colour for character %r (declare it with s.ramp or s.dot)' % (self.name, ref))
                return tuple(self.chars[ref]) + (255,)
            if ':' in ref:
                name, tone = ref.split(':')
                return self.rgba((name, int(tone)))
            return tuple(rgb(ref)) + (255,)
        return tuple(rgb(ref)) + (255,)

    def images(self):
        return [self.first.image(), self.second.image()]

    def wings(self):
        """The wing sheet, or None when nothing was painted on s.wing."""
        return self.third.image() if self.third.used() else None


# Wings and capes: a 10 wide and 20 tall box, hinged on the left edge of face b. '#' is painted.
WING_SHAPES = {
    'cape': ['##########'] * 20,
    'wing': [
        '##########', '##########', '##########', '##########', '##########', '##########', '##########', '##########',
        '#########.', '#########.', '########..', '########..', '#######...', '######....', '######....', '#####.....',
        '####......', '###.......', '##........', '#.........',
    ],
    'bat': [
        '##########', '##########', '##########', '##########', '##########', '##########', '##########', '##########',
        '#########.', '########..', '########..', '#######...', '#######...', '######.#..', '#####.##..', '####..#...',
        '###.###...', '##..##....', '##..#.....', '#.........',
    ],
}


def wings(s, ramp, shape='wing', lining=None, edge=None):
    """Lays a shaded wing or cape on s.wing and cuts its outline. ramp is the outer colour, lining the ramp of the side facing the
    body, edge the ramp of the thin sides and the top. shape is wing (long, feathered tip), bat (ragged) or cape (straight).
    The hinge is the left edge of face b and the right edge of the lining f. Paint the motif on s.wing faces b and f afterwards."""
    wing = s.wing
    rows = WING_SHAPES[shape]
    lining = lining or ramp
    edge = edge or ramp
    for face, tint in (('b', ramp), ('f', lining)):
        wing.shade(tint, faces=face)
        wing.bands(tint, (0, 20), step=4, offsets=(-1, 0, 0, 1), faces=face)
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '#':
                    wing.put(face, (9 - x) if face == 'f' else x, y, None)
        wing.outline(tint, faces=face, borders='b')
    for face in 'rl':
        wing.shade(edge, faces=face, rows=(0, 12 if shape != 'cape' else 20))
    wing.shade(edge, faces='tu')


# The mannequin: a plain player in the armour, to see what shows and what does not.

def _box(texture, x0, y0, z0, w, h, d, u, v, grow=0.0, mirror=False):
    """The six faces of a body box with its share of the sheet. Front is -Z and the wearer's right is +X."""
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
    """Both wings of the elytra model at rest, as quads in the mannequin's space. The model hangs each wing from a pivot 5 to the
    side and 2 behind, tilted 15 degrees back and out."""
    import math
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


_SKIN = []


def _skin():
    """The plain original player skin (Steve) from the client jar, so bare arms, legs and face show as they would on a player."""
    if not _SKIN:
        import io
        import preview
        data = preview.Textures().zip.read('assets/minecraft/textures/entity/player/wide/steve.png')
        _SKIN.append(np.asarray(Image.open(io.BytesIO(data)).convert('RGBA'), dtype=np.float32))
    return _SKIN[0]


def mannequin(first, second, wing=None):
    """Quads of a plain player wearing the sheets."""
    skin = _skin()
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


def portrait(first, second, size=560, wing=None, turns=(180, 142, 0)):
    """The figure from the front, from three quarters and from behind, side by side, with every texel drawn as a hard square."""
    import preview
    quads = mannequin(first, second, wing)
    keep = int(size * 0.62)
    both = Image.new('RGBA', (keep * len(turns), size), (0, 0, 0, 0))
    for n, turn in enumerate(turns):
        matrix = preview.rot('x', 12) @ preview.rot('y', turn)
        view = preview.render(quads, matrix, size=size, scale=size / 36.0, center=(0, 16, 0), samples=1, dim=0.8)
        both.alpha_composite(view.crop(((size - keep) // 2, 0, (size + keep) // 2, size)), (n * keep, 0))
    return both


def flat_sheets(first, second, wing=None, zoom=8):
    """The sheets themselves, enlarged without smoothing on a checkerboard, helmet sheet then leggings then wings."""
    images = [first, second] + ([wing] if wing is not None else [])
    w, h = WIDTH * zoom, HEIGHT * zoom
    board = Image.new('RGBA', (w * len(images) + 8 * (len(images) - 1), h), (0, 0, 0, 0))
    for n, image in enumerate(images):
        tile = Image.new('RGBA', (w, h))
        for cy in range(HEIGHT):
            for cx in range(WIDTH):
                shade = 70 if (cx + cy) % 2 else 84
                tile.paste((shade, shade + 2, shade + 10, 255), (cx * zoom, cy * zoom, (cx + 1) * zoom, (cy + 1) * zoom))
        tile.alpha_composite(image.resize((w, h), Image.NEAREST))
        board.paste(tile, (n * (w + 8), 0))
    return board


def load(prefix, drafts):
    """Imports every tools/<prefix>_*.py, which is where the specs live. The ones named _drafts only on request. An armour module that
    does not import any more (a spec not yet rewritten for the pixel painter) is skipped with a warning naming its sets."""
    import glob
    import importlib
    here = os.path.dirname(os.path.abspath(__file__))
    for path in sorted(glob.glob(os.path.join(here, prefix + '_*.py'))):
        name = os.path.splitext(os.path.basename(path))[0]
        if not drafts and name.endswith('_drafts'):
            continue
        try:
            importlib.import_module(name)
        except Exception as error:
            if prefix != 'armor':
                raise
            with open(path, encoding='utf-8') as f:
                sets = re.findall(r"^@armor\('([^']+)'\)", f.read(), re.M) or [name]
            for missing in sets:
                print("armor: skipping '%s' (%s does not load: %s), its sheets are left as they are" % (missing, name, str(error).split(' (')[0]))
            for key in [k for k in sys.modules if k == name]:
                del sys.modules[key]


def build(name):
    """Builds one set, or returns None after a one line warning when its spec does not build."""
    suit = Suit(name)
    try:
        REGISTRY[name](suit)
        import armorfinish
        armorfinish.cover(suit)
        return suit, suit.images(), suit.wings()
    except Exception as error:
        hint = ' (old painter spec, not rewritten yet)' if not suit.ramps else ''
        print("armor: skipping '%s'%s: %s: %s, its sheets are left as they are" % (name, hint, type(error).__name__, error))
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--preview', metavar='DIR', help='dress a mannequin in each set and save the pictures here')
    parser.add_argument('--only', metavar='NAME', help='only names that contain this')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    parser.add_argument('--drafts', action='store_true', help='also build the sets in armor_drafts.py, which have no item yet')
    parser.add_argument('--size', type=int, default=560, help='height of each mannequin picture in --preview')
    args = parser.parse_args()
    load('armor', args.drafts)
    import armorfinish

    names = sorted(name for name in REGISTRY if not args.only or args.only in name)
    tiles, labels = [], []
    built = 0
    for name in names:
        result = build(name)
        if result is None:
            continue
        built += 1
        suit, (first, second), wing = result
        if not args.dry:
            for folder, image in (('humanoid', first), ('humanoid_leggings', second), ('wings', wing)):
                if image is None:
                    continue
                os.makedirs(os.path.join(OUT, folder), exist_ok=True)
                image.save(os.path.join(OUT, folder, name + '.png'), optimize=True)
            armorfinish.write(suit, name)
        if args.preview:
            os.makedirs(args.preview, exist_ok=True)
            tiles.append(portrait(armorfinish.preview_sheet(suit), second, args.size, wing))
            labels.append(name)
            tiles[-1].save(os.path.join(args.preview, name + '.png'))
            flat_sheets(first, second, wing).save(os.path.join(args.preview, name + '_flat.png'))
            icons = Image.new('RGBA', (16 * len(armorfinish.ICONS), 16), (0, 0, 0, 0))
            for n, piece in enumerate(armorfinish.ICONS):
                icons.paste(armorfinish.icon(suit, piece), (16 * n, 0))
            icons.resize((icons.width * 8, 128), Image.NEAREST).save(os.path.join(args.preview, name + '_icons.png'))
    print('%d of %d sets built' % (built, len(names)))
    if args.preview and tiles:
        import preview
        page = 6
        for start in range(0, len(tiles), page):
            path = os.path.join(args.preview, 'armor_%02d.png' % (start // page))
            preview.sheet(tiles[start:start + page], 2, labels[start:start + page]).save(path)
            print(path)


if __name__ == '__main__':
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import armor
    armor.main()
