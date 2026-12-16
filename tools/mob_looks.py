"""Paints the looks of the custom mobs: worn skins, head models, wolf bodies and the shells that ride on a mob.

A vanilla client draws a custom mob from a resource pack and data components alone, so a look is built from four pieces (see
com.civilcraft.mobs.look.MobLook for what the client really draws):

  suit    two 64x32 sheets worn as armour by zombie, skeleton and piglin bodies, painted with the armour painter (tools/armor.py)
  head    a head model in place of the suit's helmet, boxes in head space: x to the wearer's left, y up, z forward, origin at the
          middle of the head, the head itself 8 wide
  wolf    a wolf body sheet, painted on the wolf's own box layout
  shell   one model riding on the mob: x to the mob's left, y up from its feet, z forward, origin at the middle of its floor,
          one unit is one pixel of the mob (a sixteenth of a block). The model may reach 24 pixels to each side and from -16 up to 32
          above the lift, a number of pixels the shell is raised by (the same in blocks goes in Looks.java as raised())

Families are in tools/mob_looks_<family>.py; each look is one decorated function.

    python tools/mob_looks.py                  writes every look into src/main/resources/assets/civilcraft
    python tools/mob_looks.py --only NAME      limits to names that contain NAME
    python tools/mob_looks.py --preview DIR    also draws each look on a stand-in body and contact sheets mob_looks_NN.png into DIR
    python tools/mob_looks.py --check          reports looks that share a picture
"""

import argparse
import glob
import importlib
import json
import math
import os
import shutil
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import armor  # noqa: E402

ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
SUITS, WOLVES, SHELLS = {}, {}, {}
HEAD_UNIT = 1.6  # model units per pixel of the head: a head item is drawn at 0.625 of a block per 16 units


def humanoid(name):
    """Registers a suit. The function gets a MobSuit: the armour painter's Suit with a head kit, s.kit."""
    def wrap(paint):
        if name in SUITS:
            raise ValueError('two suits named ' + name)
        SUITS[name] = paint
        return paint
    return wrap


def wolf(name):
    def wrap(paint):
        WOLVES[name] = paint
        return paint
    return wrap


def shell(name, base='biped', lift=0, zoom=1):
    """Registers a shell. base picks the stand-in body for the preview. The function gets a Kit."""
    def wrap(paint):
        SHELLS[name] = (paint, base, lift, zoom)
        return paint
    return wrap


def colour(value):
    return armor.rgb(value)


class Kit:
    """Boxes of flat colour. A box is x0, y0, z0, x1, y1, z1 in pixels; rot=('z', 20) turns it about its own middle."""

    def __init__(self, head, lift=0):
        self.head = head
        self.lift = lift
        self.boxes = []

    def used(self):
        return bool(self.boxes)

    def box(self, x0, y0, z0, x1, y1, z1, tone, glow=False, rot=None):
        lo = (min(x0, x1), min(y0, y1), min(z0, z1))
        hi = (max(x0, x1), max(y0, y1), max(z0, z1))
        self.boxes.append((lo, hi, colour(tone), glow, rot))
        return self

    def at(self, cx, cy, cz, sx, sy, sz, tone, glow=False, rot=None):
        """A box by its middle and its sizes."""
        return self.box(cx - sx / 2, cy - sy / 2, cz - sz / 2, cx + sx / 2, cy + sy / 2, cz + sz / 2, tone, glow, rot)

    def cone(self, cx, y0, y1, cz, r0, r1, tone, steps=4, glow=False):
        """A square taper, wide at y0 and narrow at y1, as stacked boxes; either end may be the wide one."""
        for i in range(steps):
            a, b = y0 + (y1 - y0) * i / steps, y0 + (y1 - y0) * (i + 1) / steps
            r = r0 + (r1 - r0) * (i + 0.5) / steps
            self.box(cx - r, min(a, b), cz - r, cx + r, max(a, b), cz + r, tone, glow)
        return self

    def spike(self, cx, cy, cz, length, width, tone, axis='y', sign=1, steps=3, glow=False):
        """A thorn from a wide base at (cx, cy, cz) to a point, along an axis, as stacked boxes."""
        for i in range(steps):
            w = width * (1 - i / steps)
            a, b = length * i / steps * sign, length * (i + 1) / steps * sign
            lo, hi = min(a, b), max(a, b)
            if axis == 'y':
                self.box(cx - w / 2, cy + lo, cz - w / 2, cx + w / 2, cy + hi, cz + w / 2, tone, glow)
            elif axis == 'z':
                self.box(cx - w / 2, cy - w / 2, cz + lo, cx + w / 2, cy + w / 2, cz + hi, tone, glow)
            else:
                self.box(cx + lo, cy - w / 2, cz - w / 2, cx + hi, cy + w / 2, cz + w / 2, tone, glow)
        return self

    def ring(self, cy, radius, height, thick, tone, segs=8, glow=False, cx=0, cz=0):
        """A ring of beams about the vertical axis."""
        length = 2 * radius * math.tan(math.pi / segs) + thick
        for i in range(segs):
            a = 2 * math.pi * i / segs
            x, z = cx + radius * math.cos(a), cz + radius * math.sin(a)
            self.at(x, cy, z, thick, height, length, tone, glow, rot=('y', -math.degrees(a)))
        return self

    def mirrored(self, x0, y0, z0, x1, y1, z1, tone, glow=False, rot=None):
        """The box and its twin across the middle (x turned over). A roll is turned over with it."""
        self.box(x0, y0, z0, x1, y1, z1, tone, glow, rot)
        flipped = None if rot is None else (rot[0], -rot[1] if rot[0] in 'zy' else rot[1])
        return self.box(-x0, y0, z0, -x1, y1, z1, tone, glow, flipped)

    def palette(self):
        tones = []
        for _, _, tone, _, _ in self.boxes:
            if tone not in tones:
                tones.append(tone)
        return tones

    def corners(self, box):
        """The eight corners of a box in kit space, after its own turn."""
        lo, hi, _, _, rot = box
        mid = [(lo[i] + hi[i]) / 2 for i in range(3)]
        points = []
        for x in (lo[0], hi[0]):
            for y in (lo[1], hi[1]):
                for z in (lo[2], hi[2]):
                    points.append(np.array([x - mid[0], y - mid[1], z - mid[2]], dtype=float))
        if rot:
            a = math.radians(rot[1])
            c, s = math.cos(a), math.sin(a)
            m = {'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[rot[0]]
            points = [np.array(m) @ p for p in points]
        return [p + np.array(mid) for p in points]

    def check(self, name):
        for box in self.boxes:
            for p in self.corners(box):
                if self.head:
                    ok = all(abs(v) * HEAD_UNIT < 24 for v in p)
                else:
                    ok = abs(p[0]) <= 24 and abs(p[2]) <= 24 and -16 <= p[1] - self.lift <= 32
                if not ok:
                    raise ValueError('%s: a box leaves the model: %s' % (name, p))

    # Model JSON

    def to_model(self, p):
        """A kit point as a point in model units."""
        if self.head:
            return [8 - p[0] * HEAD_UNIT, 8 + p[1] * HEAD_UNIT, 8 - p[2] * HEAD_UNIT]
        return [8 + p[0], p[1] - self.lift, 8 + p[2]]

    def elements(self, uv_of):
        out = []
        tones = self.palette()
        for box in self.boxes:
            lo, hi, tone, glow, rot = box
            a, b = self.to_model(lo), self.to_model(hi)
            frm = [min(a[i], b[i]) for i in range(3)]
            to = [max(a[i], b[i]) for i in range(3)]
            uv = uv_of(tones.index(tone))
            element = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to],
                       'faces': {d: {'uv': uv, 'texture': '#0'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}
            if rot and rot[1]:
                angle = rot[1]
                if self.head and rot[0] in 'xz':
                    angle = -angle
                element['rotation'] = {'angle': angle, 'axis': rot[0], 'origin': [round((frm[i] + to[i]) / 2, 4) for i in range(3)]}
            if glow:
                element['light_emission'] = 15
            out.append(element)
        return out

    # Preview quads, in the stand-in's space: front is -Z and the wearer's right is +X

    def quads(self, offset=(0, 0, 0), scale=1.0):
        tones = self.palette()
        out = []
        faces = [((0, 1, 3, 2), (-1, 0, 0)), ((4, 6, 7, 5), (1, 0, 0)), ((0, 4, 5, 1), (0, -1, 0)), ((2, 3, 7, 6), (0, 1, 0)),
                 ((0, 2, 6, 4), (0, 0, -1)), ((1, 5, 7, 3), (0, 0, 1))]
        for box in self.boxes:
            pts = self.corners(box)
            tex = np.zeros((1, 1, 4), dtype=np.float32)
            tex[0, 0] = tuple(box[2]) + (255,)
            for idx, normal in faces:
                corner = np.array([[-pts[i][0], pts[i][1], -pts[i][2]] for i in idx], dtype=float) * scale + np.array(offset)
                n = np.array([-normal[0], normal[1], -normal[2]], dtype=float)
                if box[4]:
                    n = self._turn(box[4], normal)
                    n = np.array([-n[0], n[1], -n[2]], dtype=float)
                out.append((corner, np.array([[0.5, 0.5]] * 4), tex, n))
        return out

    @staticmethod
    def _turn(rot, v):
        a = math.radians(rot[1])
        c, s = math.cos(a), math.sin(a)
        m = {'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[rot[0]]
        return np.array(m) @ np.array(v, dtype=float)


class MobSuit(armor.Suit):
    """The armour painter's suit plus a head kit."""

    def __init__(self, name):
        super().__init__(name)
        self.kit = Kit(head=True)

    def cover(self, ramp, tone=None):
        """Lays one shaded ramp on every part of the body. The hat is left clear."""
        for part in (self.head, self.body, self.arm, self.foot, self.waist, self.leg):
            part.shade(ramp, tone)
        return self


def _save(image, *path):
    full = os.path.join(ASSETS, *path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    # A sheet repainted with tools/mob_gemini.py is kept in tools/mob_art and wins over the one painted here.
    painted = os.path.join(HERE, 'mob_art', *path)
    if os.path.isfile(painted):
        shutil.copyfile(painted, full)
        return
    import mob_finish
    kind = mob_finish.kind_of(full)
    if kind:
        # The game's own grain and light over the painted sheet: see tools/mob_finish.py.
        mob_finish.save(mob_finish.finish(image, kind, mob_finish.name_of(full)), full)
        return
    image.save(full, optimize=True)


def _text(data, *path):
    full = os.path.join(ASSETS, *path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w', newline='\n') as f:
        f.write(json.dumps(data, indent=2) + '\n')


def _item(name):
    _text({'model': {'type': 'minecraft:model', 'model': 'civilcraft:item/mob/' + name}}, 'items', 'mob', name + '.json')


def _equipment(name, layers):
    _text({'layers': {layer: [{'texture': 'civilcraft:mob/' + name}] for layer in layers}}, 'equipment', 'mob', name + '.json')


def head_model(name, first, kit):
    """The head model: the sheet's head and hat as two boxes a pixel and a pixel and a half bigger than the wearer's head, then the kit."""
    tones = kit.palette()
    tex = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    tex.paste(first.crop((0, 0, 64, 16)), (0, 0))
    for i, tone in enumerate(tones):
        tex.putpixel((i % 32, 16 + i // 32), tuple(tone) + (255,))

    def uv_px(u0, v0, u1, v1):
        return [u0 * 16 / 64, v0 * 16 / 32, u1 * 16 / 64, v1 * 16 / 32]

    def cube(ox, grow):
        lo, hi = 8 - 4 * HEAD_UNIT - grow, 8 + 4 * HEAD_UNIT + grow
        faces = {'north': (ox + 8, 8), 'east': (ox, 8), 'west': (ox + 16, 8), 'south': (ox + 24, 8), 'up': (ox + 8, 0), 'down': (ox + 16, 0)}
        return {'from': [lo] * 3, 'to': [hi] * 3,
                'faces': {d: {'uv': uv_px(u, v, u + 8, v + 8), 'texture': '#0'} for d, (u, v) in faces.items()}}

    elements = [cube(0, 1.6)]
    if first.crop((32, 0, 64, 16)).getbbox():
        elements.append(cube(32, 2.4))
    elements += kit.elements(lambda i: uv_px(i % 32, 16 + i // 32, i % 32 + 1, 17 + i // 32))
    texture = 'civilcraft:item/mob/%s_head' % name
    _text({'textures': {'0': texture, 'particle': texture}, 'elements': elements}, 'models', 'item', 'mob', name + '_head.json')
    _save(tex, 'textures', 'item', 'mob', name + '_head.png')
    _item(name + '_head')


def shell_model(name, kit):
    tones = kit.palette()
    tex = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for i, tone in enumerate(tones):
        tex.putpixel((i % 16, i // 16), tuple(tone) + (255,))
    texture = 'civilcraft:item/mob/%s_shell' % name
    elements = kit.elements(lambda i: [i % 16, i // 16, i % 16 + 1, i // 16 + 1])
    _text({'textures': {'0': texture, 'particle': texture}, 'elements': elements}, 'models', 'item', 'mob', name + '_shell.json')
    _save(tex, 'textures', 'item', 'mob', name + '_shell.png')
    _item(name + '_shell')


def build_suit(name):
    s = MobSuit(name)
    SUITS[name](s)
    first, second = s.images()
    _save(first, 'textures', 'entity', 'equipment', 'humanoid', 'mob', name + '.png')
    _save(second, 'textures', 'entity', 'equipment', 'humanoid_leggings', 'mob', name + '.png')
    _equipment(name, ('humanoid', 'humanoid_leggings'))
    if s.kit.used():
        s.kit.check(name)
        head_model(name, first, s.kit)
    return s, first, second


def build_wolf(name):
    s = WolfSuit(name)
    WOLVES[name](s)
    image = s.sheet.image()
    _save(image, 'textures', 'entity', 'equipment', 'wolf_body', 'mob', name + '.png')
    _equipment(name, ('wolf_body',))
    return s, image


class WolfSuit(armor.Suit):
    """The wolf's own box layout on one 64x32 sheet. Faces are the armour painter's: r f l b t u."""

    def __init__(self, name):
        super().__init__(name)
        self.sheet = self.first
        self.first = self.second = self.third = None
        sheet = self.sheet
        P = armor.Part
        self.head = P(self, 'head', sheet, 0, 0, 6, 4, 6)
        self.nose = P(self, 'nose', sheet, 0, 10, 3, 4, 3)
        self.ear = P(self, 'ear', sheet, 16, 14, 2, 1, 2)
        self.body = P(self, 'body', sheet, 18, 14, 6, 6, 9)
        self.mane = P(self, 'mane', sheet, 21, 0, 8, 7, 6)
        self.leg = P(self, 'leg', sheet, 0, 18, 2, 2, 8)
        self.tail = P(self, 'tail', sheet, 9, 18, 2, 2, 8)

    def cover(self, ramp, tone=None):
        for part in (self.head, self.nose, self.ear, self.body, self.mane, self.leg, self.tail):
            part.shade(ramp, tone)
        return self


def build_shell(name):
    paint, base, lift, zoom = SHELLS[name]
    kit = Kit(head=False, lift=lift)
    paint(kit)
    kit.check(name)
    shell_model(name, kit)
    return kit, base


# Stand-in bodies for the preview: boxes in the preview space (x to the right, y up, z toward the back), grey.
GREY = (120, 126, 134)
STAND = {
    'biped': [(-4, 12, -2, 4, 24, 2), (-4, 24, -4, 4, 32, 4), (-8, 12, -2, -4, 24, 2), (4, 12, -2, 8, 24, 2), (-4, 0, -2, 0, 12, 2), (0, 0, -2, 4, 12, 2)],
    'spider': [(-5, 5, -4, 5, 13, 6), (-4, 5, -12, 4, 13, -4), (-16, 7, -6, 16, 9, 6)],
    'slime': [(-12, 0, -12, 12, 24, 12)],
    'slime2': [(-8, 0, -8, 8, 16, 8)],
    'goat': [(-5, 7, -9, 5, 18, 9), (-3, 10, -15, 3, 20, -9), (-4, 0, -9, -2, 10, -7), (2, 0, -9, 4, 10, -7), (-4, 0, 7, -2, 10, 9), (2, 0, 7, 4, 10, 9)],
    'blaze': [(-4, 8, -4, 4, 16, 4), (-2, 16, -2, 2, 24, 2), (-8, 0, -1, 8, 6, 1)],
    'ghast': [(-32, 0, -32, 32, 64, 32)],
    'hoglin': [(-6, 8, -9, 6, 22, 9), (-5, 12, -17, 5, 22, -9), (-6, 0, -9, -3, 8, -5), (3, 0, -9, 6, 8, -5), (-6, 0, 5, -3, 8, 9), (3, 0, 5, 6, 8, 9)],
    'enderman': [(-4, 26, -4, 4, 34, 4), (-4, 14, -2, 4, 26, 2), (-1, 0, -1, 1, 14, 1), (-6, 14, -1, -4, 36, 1), (4, 14, -1, 6, 36, 1)],
    'golem': [(-9, 13, -6, 9, 29, 6), (-4, 29, -6, 4, 39, 2), (-13, 6, -3, -9, 31, 3), (9, 6, -3, 13, 31, 3), (-8, 0, -4, -2, 13, 4), (2, 0, -4, 8, 13, 4)],
    'guardian': [(-6, 0, -6, 6, 12, 6)],
    'silverfish': [(-2, 0, -6, 2, 4, 6)],
    'bear': [(-7, 8, -10, 7, 22, 10), (-4, 14, -17, 4, 24, -10), (-6, 0, -9, -2, 8, -5), (2, 0, -9, 6, 8, -5), (-6, 0, 5, -2, 8, 9), (2, 0, 5, 6, 8, 9)],
    'wolf': [(-3, 6, -4, 3, 14, 6), (-3, 8, -10, 3, 14, -4)],
    'vex': [(-1.5, 3, -1, 1.5, 8, 1), (-2.5, 8, -2.5, 2.5, 13, 2.5)],
    'ravager': [(-8, 12, -10, 8, 28, 10), (-5, 18, -18, 5, 30, -10), (-8, 0, -9, -4, 12, -5), (4, 0, -9, 8, 12, -5), (-8, 0, 5, -4, 12, 9), (4, 0, 5, 8, 12, 9)],
}


def _stand_quads(kind):
    out = []
    for x0, y0, z0, x1, y1, z1 in STAND[kind]:
        tex = np.zeros((1, 1, 4), dtype=np.float32)
        tex[0, 0] = GREY + (255,)
        for idx, normal in (((0, 1, 3, 2), (-1, 0, 0)), ((4, 6, 7, 5), (1, 0, 0)), ((0, 4, 5, 1), (0, -1, 0)), ((2, 3, 7, 6), (0, 1, 0)),
                            ((0, 2, 6, 4), (0, 0, -1)), ((1, 5, 7, 3), (0, 0, 1))):
            pts = [(x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
            out.append((np.array([pts[i] for i in idx], dtype=float), np.array([[0.5, 0.5]] * 4), tex, np.array(normal, dtype=float)))
    return out


def _draw(quads, turns=(180, 142, 0), size=300, centre=None, span=None):
    import preview
    if centre is None:
        pts = np.concatenate([q[0] for q in quads])
        lo, hi = pts.min(axis=0), pts.max(axis=0)
        centre = tuple((lo + hi) / 2)
        span = max(hi[1] - lo[1], hi[0] - lo[0], hi[2] - lo[2]) * 1.12
    keep = int(size * 0.62)
    both = Image.new('RGBA', (keep * len(turns), size), (0, 0, 0, 0))
    for n, turn in enumerate(turns):
        matrix = preview.rot('x', 12) @ preview.rot('y', turn)
        view = preview.render(quads, matrix, size=size, scale=size / span, center=centre, samples=1, dim=0.8)
        both.alpha_composite(view.crop(((size - keep) // 2, 0, (size + keep) // 2, size)), (n * keep, 0))
    return both


def preview_suit(s, first, second):
    quads = armor.mannequin(first, second)
    if s.kit.used():
        quads += s.kit.quads(offset=(0, 28, 0))
    return _draw(quads)


def preview_wolf(s, image):
    """The sheet itself, enlarged: a wolf's boxes are laid on it in a way no flat picture of the animal shows better."""
    return armor.flat_sheets(image, image, zoom=5).crop((0, 0, 64 * 5, 32 * 5))


def preview_shell(kit, base, zoom):
    quads = _stand_quads(base) + kit.quads(scale=zoom)
    return _draw(quads)


def duplicates():
    """Pairs of looks whose pictures match: the same pixels, or the same cut-out with nearly the same light and shade."""
    pictures = {}
    for path in glob.glob(os.path.join(ASSETS, 'textures', '**', 'mob', '*.png'), recursive=True):
        pictures[os.path.relpath(path, ASSETS).replace(os.sep, '/')] = np.asarray(Image.open(path).convert('RGBA'))
    names = sorted(pictures)
    found = []
    for i, a in enumerate(names):
        for b in names[i + 1:]:
            if a.rsplit('/', 1)[0] != b.rsplit('/', 1)[0] or pictures[a].shape != pictures[b].shape:
                continue
            pa, pb = pictures[a], pictures[b]
            if np.array_equal(pa, pb):
                found.append((a, b, 'identical'))
                continue
            ma, mb = pa[..., 3] > 0, pb[..., 3] > 0
            if not np.array_equal(ma, mb) or ma.sum() < 40:
                continue
            la = pa[..., :3].astype(float).mean(axis=2)[ma]
            lb = pb[..., :3].astype(float).mean(axis=2)[mb]
            if (np.abs(la - lb) < 6).mean() > 0.9:
                found.append((a, b, 'twin'))
    return found


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--only')
    parser.add_argument('--preview', metavar='DIR')
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    for path in sorted(glob.glob(os.path.join(HERE, 'mob_looks_*.py'))):
        importlib.import_module(os.path.splitext(os.path.basename(path))[0])
    want = lambda n: not args.only or args.only in n  # noqa: E731
    tiles, labels = [], []
    for name in sorted(SUITS):
        if want(name):
            s, first, second = build_suit(name)
            if args.preview:
                tiles.append(preview_suit(s, first, second))
                labels.append(name)
    for name in sorted(WOLVES):
        if want(name):
            s, image = build_wolf(name)
            if args.preview:
                tiles.append(preview_wolf(s, image))
                labels.append(name)
    for name in sorted(SHELLS):
        if want(name):
            kit, base = build_shell(name)
            if args.preview:
                tiles.append(preview_shell(kit, base, SHELLS[name][3]))
                labels.append(name)
    print('%d suits, %d wolves, %d shells' % (len(SUITS), len(WOLVES), len(SHELLS)))
    if args.preview and tiles:
        import preview
        os.makedirs(args.preview, exist_ok=True)
        for start in range(0, len(tiles), 12):
            path = os.path.join(args.preview, 'mob_looks_%02d.png' % (start // 12))
            preview.sheet(tiles[start:start + 12], 3, labels[start:start + 12]).save(path)
            print(path)
    if args.check:
        found = duplicates()
        for a, b, why in found:
            print('%s: %s and %s' % (why, a, b))
        sys.exit(1 if found else 0)


if __name__ == '__main__':
    import mob_looks  # the specs import this module by name, so run that one and not a second copy
    mob_looks.main()
