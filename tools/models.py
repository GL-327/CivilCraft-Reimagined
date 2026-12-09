"""Builds the cuboid item models under assets/civilcraft/models/item from short specs.

A spec is a function that adds boxes to a Model: where each box sits, which vanilla block texture covers it
and how it is turned. This file holds the builder. The specs are in the tools/models_*.py files, one per batch
of content, and every one of them is picked up by name. See tools/README.md.

    python tools/models.py                 writes every model
    python tools/models.py --preview DIR   also renders them to DIR as the inventory shows them
    python tools/models.py --only NAME     limits either to names that contain NAME

Models only use textures the game ships, listed in src/test/resources/vanilla_model_textures.txt. The first
19 models were made by hand before this tool existed. They are listed in HAND_MADE and never overwritten.
"""

import argparse
import math
import os
import sys

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft', 'models', 'item')
ALLOWED = os.path.join(ROOT, 'src', 'test', 'resources', 'vanilla_model_textures.txt')

HAND_MADE = {
    'abyssal_longbow', 'cinderwake_greatsword', 'daniels_pickaxe', 'deepsworn_glaive', 'ender_phase_helmet', 'harveys_stick',
    'hpebm_mk1', 'hpebm_mk2', 'hpebm_mk3', 'hpebm_mk4', 'hpebm_mk5', 'rift_katana', 'riftbinder_staff', 'sovereign_edge',
    'the_gavel', 'ultra_overclocked_hpebm', 'venomous_dagger', 'voidwalkers_crown', 'warlord_halberd',
}

# Where the hand is, in the numbers the hand-made models use: third person and first person.
HAND = (0.9, -1.3)
EYE = (-0.35, -0.87)
SLOT = 7.5
FRAME = 7.0

REGISTRY = {}


def model(name, kind='held', **options):
    """Registers a spec. The function gets an empty Model and fills it."""
    def wrap(build):
        if name in REGISTRY:
            raise ValueError('two specs named ' + name)
        REGISTRY[name] = (kind, options, build)
        return build
    return wrap


def rot(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def display_matrix(rotation):
    return rot('x', rotation[0]) @ rot('y', rotation[1]) @ rot('z', rotation[2])


def _span(a, b):
    """The stretch of a 16 pixel texture that covers a..b: world aligned, wrapped, never over the edge."""
    size = min(16.0, b - a)
    start = a % 16.0
    if start + size > 16.0:
        start = 16.0 - size
    return start, start + size


class Model:
    def __init__(self, name, kind, options):
        self.name = name
        self.kind = kind
        self.options = options
        self.textures = []
        self.elements = []

    # Boxes

    def box(self, x0, y0, z0, x1, y1, z1, tex, turn=None, glow=False, uv=None):
        """A box from one corner to the other. turn is (axis, degrees, origin); glow makes it shine in the dark."""
        lo = [min(x0, x1), min(y0, y1), min(z0, z1)]
        hi = [max(x0, x1), max(y0, y1), max(z0, z1)]
        if tex not in self.textures:
            self.textures.append(tex)
        self.elements.append({'from': lo, 'to': hi, 'tex': tex, 'turn': turn, 'glow': glow, 'uv': uv})
        return self

    def slab(self, x0, y0, x1, y1, depth, tex, zc=8.0, **more):
        """A box given by its outline in the flat of the item and its thickness."""
        return self.box(x0, y0, zc - depth / 2, x1, y1, zc + depth / 2, tex, **more)

    def rod(self, cx, y0, y1, width, tex, depth=None, zc=8.0, **more):
        """An upright square bar centred on cx."""
        depth = width if depth is None else depth
        return self.box(cx - width / 2, y0, zc - depth / 2, cx + width / 2, y1, zc + depth / 2, tex, **more)

    def gem(self, cx, cy, size, depth, tex, zc=8.0, axis='z', **more):
        """A square stood on its corner."""
        half = size / 2
        return self.box(cx - half, cy - half, zc - depth / 2, cx + half, cy + half, zc + depth / 2, tex, turn=(axis, 45, (cx, cy, zc)), **more)

    def bar(self, x0, y0, x1, y1, width, depth, tex, zc=8.0, over=0.0, **more):
        """A beam from one point to another in the flat of the item, turned about Z to lie along them."""
        length = math.hypot(x1 - x0, y1 - y0) + over * 2
        angle = math.degrees(math.atan2(y1 - y0, x1 - x0))
        while angle > 90:
            angle -= 180
        while angle <= -90:
            angle += 180
        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        if -45 <= angle <= 45:
            sx, sy = length / 2, width / 2
        else:
            sx, sy = width / 2, length / 2
            angle = angle - 90 if angle > 0 else angle + 90
        turn = ('z', round(angle, 3), (cx, cy, zc)) if abs(angle) > 0.01 else None
        return self.box(cx - sx, cy - sy, zc - depth / 2, cx + sx, cy + sy, zc + depth / 2, tex, turn=turn, **more)

    def path(self, points, width, depth, tex, zc=8.0, taper=1.0, **more):
        """Beams joined end to end. taper is the width of the last beam as a share of the first."""
        steps = len(points) - 1
        for i in range(steps):
            share = 1 - (1 - taper) * (i / max(1, steps - 1))
            (x0, y0), (x1, y1) = points[i], points[i + 1]
            self.bar(x0, y0, x1, y1, width * share, depth * (0.6 + 0.4 * share), tex, zc=zc, over=width * share * 0.3, **more)
        return self

    def lean(self, y0, z0, y1, z1, x0, x1, width, tex, **more):
        """A beam in the upright plane that runs front to back, turned about X."""
        length = math.hypot(z1 - z0, y1 - y0)
        angle = math.degrees(math.atan2(z1 - z0, y1 - y0))
        cy, cz = (y0 + y1) / 2, (z0 + z1) / 2
        return self.box(x0, cy - length / 2, cz - width / 2, x1, cy + length / 2, cz + width / 2, tex,
                        turn=('x', round(angle, 3), ((x0 + x1) / 2, cy, cz)), **more)

    def blade(self, y0, y1, w0, w1, depth, tex, steps=5, cx=8.0, edge=None, fuller=None, zc=8.0, lean=0.0):
        """A blade that narrows from w0 at y0 to w1 at y1, in steps. lean pushes the tip sideways."""
        height = (y1 - y0) / steps
        for i in range(steps):
            width = w0 + (w1 - w0) * (i / max(1, steps - 1))
            shift = lean * (i / max(1, steps - 1))
            a, b = y0 + i * height, y0 + (i + 1) * height + 0.01
            self.slab(cx + shift - width / 2, a, cx + shift + width / 2, b, depth, tex, zc=zc)
            if edge:
                self.slab(cx + shift + width / 2 - 0.25, a, cx + shift + width / 2 + 0.3, b, depth * 0.55, edge, zc=zc)
                self.slab(cx + shift - width / 2 - 0.3, a, cx + shift - width / 2 + 0.25, b, depth * 0.55, edge, zc=zc)
            if fuller and width > 1.6:
                self.slab(cx + shift - width * 0.16, a, cx + shift + width * 0.16, b, depth + 0.3, fuller[0], zc=zc, glow=fuller[1])
        return self

    def both(self, build):
        """Runs build(side) for the left (-1) and the right (+1) half. mirror() helps place things."""
        build(-1)
        build(1)
        return self

    # Output

    def points(self):
        every = []
        for element in self.elements:
            lo, hi = element['from'], element['to']
            corners = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], dtype=float)
            if element['turn']:
                axis, angle, origin = element['turn']
                origin = np.array(origin, dtype=float)
                corners = (rot(axis, angle) @ (corners - origin).T).T + origin
            every.append(corners)
        return np.concatenate(every)

    def _fit(self, rotation, extent):
        """Scale and shift that centre the turned model in a square of half width extent."""
        turned = (display_matrix(rotation) @ (self.points() - 8.0).T).T
        lo, hi = turned.min(axis=0), turned.max(axis=0)
        scale = extent * 2 / max(hi[0] - lo[0], hi[1] - lo[1])
        middle = (lo + hi) / 2
        return scale, [-middle[0] * scale, -middle[1] * scale, 0.0]

    def display(self):
        entries = {}

        def put(key, rotation, translation, scale):
            entries[key] = {'rotation': [round(float(v), 3) for v in rotation], 'translation': [round(float(v), 3) for v in translation],
                            'scale': [round(float(scale), 3)] * 3}

        if self.kind in ('held', 'bow'):
            tilt, eye_tilt = (0, -8) if self.kind == 'bow' else (10, -20)
            points = self.points()
            height = points[:, 1].max() - points[:, 1].min()
            scale = self.options.get('scale') or max(0.7, min(1.0, 30.5 / height))
            eye_scale = self.options.get('eye_scale') or max(0.425, 0.637 * scale ** 1.15)
            gx, gy = self.options.get('grip', (8.0, 3.0))
            dx, dy = gx - 8.0, gy - 8.0

            def turned(angle):
                c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
                return dx * c - dy * s, dx * s + dy * c

            x, y = turned(tilt)
            put('thirdperson_righthand', (0, -90, tilt), (HAND[0] - scale * x, HAND[1] - scale * y, 0.5), scale)
            put('thirdperson_lefthand', (0, 90, -tilt), (-(HAND[0] - scale * x), HAND[1] - scale * y, 0.5), scale)
            x, y = turned(eye_tilt)
            put('firstperson_righthand', (0, -65, eye_tilt), (EYE[0] - eye_scale * x, EYE[1] - eye_scale * y, -5.0), eye_scale)
            put('firstperson_lefthand', (0, 65, -eye_tilt), (-(EYE[0] - eye_scale * x), EYE[1] - eye_scale * y, -5.0), eye_scale)
            gui = self.options.get('gui', (10, -25, -45))
            scale, shift = self._fit(gui, SLOT)
            put('gui', gui, shift, scale)
            frame_scale, shift = self._fit((0, 180, -45), FRAME)
            put('ground', (0, 0, -45), (0, 2, 0), frame_scale / 1.4)
            put('fixed', (0, 180, -45), shift, frame_scale)
        else:
            hand = self.options.get('hand', 0.4)
            put('thirdperson_righthand', (75, 45, 0), (0, 2.5, 0), hand)
            put('thirdperson_lefthand', (75, 315, 0), (0, 2.5, 0), hand)
            put('firstperson_righthand', (0, 45, 0), (0, 2, -6) if self.kind == 'helmet' else (0, 1, -1), hand - 0.05)
            put('firstperson_lefthand', (0, 315, 0), (0, 2, -6) if self.kind == 'helmet' else (0, 1, -1), hand - 0.05)
            gui = self.options.get('gui', (30, 225, 0))
            scale, shift = self._fit(gui, SLOT)
            put('gui', gui, shift, scale)
            put('ground', (0, 0, 0), (0, 3, 0), hand)
            frame_scale, shift = self._fit((0, 180, 0), FRAME)
            put('fixed', (0, 180, 0), shift, min(frame_scale, 1.0))
            if self.kind in ('helmet', 'worn'):
                put('head', (0, 0, 0), (0, 0, 0), 1.0)
        return entries

    def json(self):
        import json
        slots = {tex: 't' + str(i) for i, tex in enumerate(self.textures)}
        lines = ['{', '\t"textures": {']
        for tex, slot in slots.items():
            lines.append('\t\t"%s": "minecraft:block/%s",' % (slot, tex))
        lines.append('\t\t"particle": "minecraft:block/%s"' % self.textures[0])
        lines.append('\t},')
        lines.append('\t"elements": [')
        rows = []
        for element in self.elements:
            lo = [round(v, 3) for v in element['from']]
            hi = [round(v, 3) for v in element['to']]
            for v in lo + hi:
                if v < -16 or v > 32:
                    raise ValueError(self.name + ': a box leaves the -16..32 range')
            side_v = _span(16 - hi[1], 16 - lo[1])
            spans = {
                'north': _span(lo[0], hi[0]) + side_v, 'south': _span(lo[0], hi[0]) + side_v,
                'east': _span(lo[2], hi[2]) + side_v, 'west': _span(lo[2], hi[2]) + side_v,
                'up': _span(lo[0], hi[0]) + _span(lo[2], hi[2]), 'down': _span(lo[0], hi[0]) + _span(lo[2], hi[2]),
            }
            faces = {}
            for face, (u0, u1, v0, v1) in spans.items():
                if element['uv']:
                    u0, u1, v0, v1 = element['uv'][0], element['uv'][0] + (u1 - u0), element['uv'][1], element['uv'][1] + (v1 - v0)
                    shift_u, shift_v = max(0.0, u1 - 16.0), max(0.0, v1 - 16.0)
                    u0, u1, v0, v1 = u0 - shift_u, u1 - shift_u, v0 - shift_v, v1 - shift_v
                faces[face] = {'uv': [round(u0, 3), round(v0, 3), round(u1, 3), round(v1, 3)], 'texture': '#' + slots[element['tex']]}
            row = {'from': lo, 'to': hi}
            if element['turn']:
                axis, angle, origin = element['turn']
                row['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': axis, 'angle': angle}
            if element['glow']:
                row['light_emission'] = 15
            row['faces'] = faces
            rows.append('\t\t' + json.dumps(row))
        lines.append(',\n'.join(rows))
        lines.append('\t],')
        lines.append('\t"display": ' + json.dumps(self.display(), indent='\t').replace('\n', '\n\t'))
        lines.append('}')
        return '\n'.join(lines) + '\n'


def haft(m, y0, y1, width, tex, wrap=None, wraps=(), cap=None, bands=(), band=None, cx=8.0):
    """A shaft with an optional grip wrap (pairs of y), metal bands and an end cap."""
    m.rod(cx, y0, y1, width, tex)
    for a, b in wraps:
        m.rod(cx, a, b, width + 0.5, wrap)
    for y in bands:
        m.rod(cx, y, y + 0.9, width + 0.7, band)
    if cap:
        m.rod(cx, y0 - 1.3, y0 + 0.2, width + 0.9, cap)


# Armour icons. The four pieces of a set are cut from one pattern, so a set only names its blocks and a few choices.

ICON_VIEW = (22, 203, 0)


def _helmet(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    style = p.get('helm', 'helm')
    low = {'cap': 8.5, 'hat': 9.5}.get(style, 2.6)
    m.box(0.8, low, 0.8, 15.2, 14.6, 15.2, main)
    m.box(2.2, 14.6, 2.2, 13.8, 15.9, 13.8, main)
    if style in ('helm', 'hood'):
        face = p.get('face', 'open')
        if face == 'open':
            m.box(2.8, low, 0.6, 13.2, 10.2, 1, dark)
        elif face == 'tee':
            m.box(2.8, 7, 0.6, 13.2, 10.2, 1, dark).box(6.6, low, 0.6, 9.4, 7, 1, dark)
        elif face == 'slit':
            m.box(2.8, 7.4, 0.6, 13.2, 10, 1, p.get('lit', dark), glow='lit' in p)
        elif face == 'carved':
            m.box(3.2, 8, 0.5, 5.8, 10.2, 0.9, p['lit'], glow=True).box(10.2, 8, 0.5, 12.8, 10.2, 0.9, p['lit'], glow=True)
            m.box(4, 4.2, 0.5, 12, 5.8, 0.9, p['lit'], glow=True).box(6, 5.8, 0.5, 7.4, 6.8, 0.9, dark).box(8.8, 5.8, 0.5, 10.2, 6.8, 0.9, dark)
        m.box(0.5, 10.4, 0.5, 15.5, 11.8, 15.5, trim)
    if style == 'hood':
        m.box(2.6, 0.8, 9, 13.4, low, 15.4, main)
        m.box(0.5, low, 0.5, 2.6, 10.4, 1.6, trim).box(13.4, low, 0.5, 15.5, 10.4, 1.6, trim)
    if style == 'hat':
        m.box(-1.2, low - 0.9, -1.2, 17.2, low + 0.3, 17.2, trim)
    if style == 'cap':
        m.box(0.5, low, 0.5, 15.5, low + 1.4, 15.5, trim)
        m.box(2.4, low - 0.2, -1.6, 13.6, low + 0.8, 0.8, trim)
    top = p.get('top')
    if top == 'crest':
        m.box(7, 15.2, 1, 9, 17.6, 15, trim).box(7.2, 17.6, 3, 8.8, 18.8, 13, p.get('accent', trim))
    elif top == 'horns':
        for x0, x1 in ((0.2, 2.4), (13.6, 15.8)):
            m.box(x0, 12, 6.4, x1, 17.4, 9.6, p.get('accent', trim)).box(x0 + 0.3, 17.4, 7, x1 - 0.3, 19.6, 9, p.get('accent', trim))
    elif top == 'stem':
        m.box(6.8, 15.9, 6.8, 9.2, 18.4, 9.2, p['accent']).box(8.4, 17.4, 7.2, 11, 18.6, 8.8, p['accent'])
    elif top == 'tuft':
        m.box(5, 15.9, 5, 11, 17.4, 11, p['accent']).box(6.4, 17.4, 6.4, 9.6, 18.8, 9.6, p['accent'])
        m.box(1.6, 13.4, -0.4, 4.6, 15.2, 1.4, p['accent']).box(11.6, 12.2, 14.4, 14.6, 14.4, 16.2, p['accent'])
    elif top == 'lamp':
        m.box(6.2, 11.2, -0.6, 9.8, 14.4, 0.8, trim).box(6.9, 11.9, -1, 9.1, 13.7, -0.4, p['lit'], glow=True)
    elif top == 'ridge':
        m.box(7, 15.2, 0.4, 9, 16.6, 15.6, trim)
    if 'lit' in p and p.get('face') not in ('slit', 'carved') and top != 'lamp':
        m.box(3.6, 7.6, 0.3, 6, 9.2, 0.7, p['lit'], glow=True).box(10, 7.6, 0.3, 12.4, 9.2, 0.7, p['lit'], glow=True)


def _chestplate(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    arms = p.get('arms', 'pads')
    m.box(4, 2.6, 5.4, 12, 13, 10.6, main)
    m.box(5.4, 12.6, 5.2, 10.6, 14, 10.8, trim)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, trim)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        if arms == 'pads':
            m.box(x0, 9.6, 4.8, x1, 14, 11.2, main).box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.4, 11.4, trim)
            m.box(x0 + 0.5, 5.6, 5.8, x1 - 0.5, 9.6, 10.2, dark)
        elif arms == 'sleeves':
            m.box(x0 + 0.2, 3.4, 5.6, x1 - 0.2, 13.4, 10.4, main).box(x0, 3, 5.4, x1, 4.4, 10.6, trim)
        elif arms == 'short':
            m.box(x0 + 0.2, 8.6, 5.4, x1 - 0.2, 13.4, 10.6, main)
        elif arms == 'straps':
            m.box(x0 + 0.6, 10.6, 5.6, x1 - 0.6, 13.4, 10.4, trim)
    front = p.get('front')
    if front == 'ribs':
        m.box(7.2, 4.4, 5, 8.8, 12.6, 5.5, trim)
        for y in (5, 7.2, 9.4):
            m.box(4.6, y, 5, 11.4, y + 1.1, 5.5, trim)
    elif front == 'core':
        m.box(6.2, 6.6, 5, 9.8, 10.2, 5.5, trim).box(6.9, 7.3, 4.7, 9.1, 9.5, 5.1, p['lit'], glow=True)
    elif front == 'sash':
        m.bar(4.4, 11.6, 11.6, 4.4, 1.4, 0.5, trim, zc=5.2)
    elif front == 'plate':
        m.box(5.2, 7.4, 4.9, 10.8, 12, 5.5, trim).box(5.8, 4.6, 5, 10.2, 6.8, 5.5, trim)
    elif front == 'buttons':
        for y in (5, 7.4, 9.8):
            m.box(7.5, y, 5, 8.5, y + 1, 5.5, p.get('accent', trim))
    elif front == 'face':
        m.box(5, 8.4, 5, 6.8, 10.2, 5.5, dark).box(9.2, 8.4, 5, 11, 10.2, 5.5, dark).box(5, 4.8, 5, 11, 6.2, 5.5, dark)
    if 'lit' in p and front != 'core':
        m.box(9.6, 10.2, 5, 11, 11, 5.5, p['lit'], glow=True)
    if p.get('back') == 'pack':
        m.box(5.4, 5.4, 10.6, 10.6, 12, 12.4, dark)


def _leggings(m, p):
    main, trim = p['main'], p['trim']
    cut = p.get('legs', 'full')
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, trim)
    m.box(7, 11.6, 5, 9, 13.4, 5.5, p.get('accent', main))
    low = 6 if cut == 'kilt' else 1
    for x0, x1 in ((3.4, 7.3), (8.7, 12.6)):
        m.box(x0, low, 5.8, x1, 11, 10.2, main)
        if cut == 'full':
            m.box(x0 - 0.3, 5, 5.4, x1 + 0.3, 7.4, 10.6, trim)
            m.box(x0 - 0.2, 0.8, 5.6, x1 + 0.2, 1.9, 10.4, trim)
        elif cut == 'kilt':
            m.box(x0 + 0.5, 2, 6.4, x1 - 0.5, 6, 9.6, p.get('dark', 'black_concrete'))
        elif cut == 'wraps':
            for y in (3, 6.2, 9):
                m.box(x0 - 0.25, y, 5.5, x1 + 0.25, y + 0.9, 10.5, trim)
    if 'lit' in p:
        m.box(3.1, 8.6, 6.8, 3.4, 9.6, 9.2, p['lit'], glow=True).box(12.6, 8.6, 6.8, 12.9, 9.6, 9.2, p['lit'], glow=True)


def _boots(m, p):
    main, trim, dark = p['main'], p['trim'], p.get('dark', 'black_concrete')
    cut = p.get('boots', 'boots')
    high = {'tall': 14, 'shoes': 6.4, 'sandals': 5.2}.get(cut, 11)
    for x0, x1 in ((2.2, 7), (9, 13.8)):
        m.box(x0 - 0.3, 0.6, 2.2, x1 + 0.3, 2, 12.3, trim if cut == 'sandals' else dark)
        if cut == 'sandals':
            m.box(x0, 2, 7.4, x1, high, 12, main)
            m.box(x0 - 0.2, 2, 3.6, x1 + 0.2, 3.2, 4.8, trim).box(x0 - 0.2, 2, 6, x1 + 0.2, 3.6, 7.2, trim)
            continue
        m.box(x0, 2, 2.6, x1, 5.6, 12, main)
        m.box(x0, 5.6, 6.4, x1, high, 12, main)
        m.box(x0 - 0.3, high - 1.4, 6.1, x1 + 0.3, high + 0.2, 12.3, trim)
        m.box(x0 - 0.2, 2, 2.3, x1 + 0.2, 4, 4.4, trim)
        if 'lit' in p:
            m.box(x0 + 1.4, 6.4, 6, x1 - 1.4, 8.2, 6.5, p['lit'], glow=True)


def icons(name, pieces=('helmet', 'chestplate', 'leggings', 'boots'), names=None, **parts):
    """
    Registers the inventory models of an armour set as <name>_helmet, <name>_chestplate, <name>_leggings and <name>_boots.

    parts names the blocks: main, trim, dark (what shows through gaps), accent, lit (anything that glows). And the cut:
    helm = helm, hood, cap or hat; face = open, tee, slit, carved or none; top = crest, horns, stem, tuft, lamp or ridge;
    arms = pads, sleeves, short or straps; front = ribs, core, sash, plate, buttons or face; back = pack;
    legs = full, kilt or wraps; boots = boots, tall, shoes or sandals.
    names maps a piece to its own model name when it is not <name>_<piece>, as in names={'boots': 'hermes_shoes'}.
    """
    builders = {'helmet': _helmet, 'chestplate': _chestplate, 'leggings': _leggings, 'boots': _boots}
    for piece in pieces:
        def spec(m, cut=builders[piece]):
            cut(m, parts)
        model((names or {}).get(piece, name + '_' + piece), kind='worn', gui=ICON_VIEW)(spec)


# Archetypes. One line names the blocks and picks a style, and the builder cuts a whole model. The blocks are always
# head (the blade or working end), shaft (the handle), trim (guard, bands, binding), then accent (an edge or inlay)
# and glow (a block that shines in the dark), both optional. STYLES lists what each builder can cut.

STYLES = {
    'sword': ('straight', 'broad', 'curved', 'cleaver', 'rapier'), 'dagger': ('straight', 'curved', 'leaf'),
    'battleaxe': ('single', 'double', 'crescent', 'hammer'), 'bow': ('curved', 'recurve', 'long'),
    'staff': ('orb', 'crook', 'fork', 'crystal', 'ring'), 'pickaxe': ('curved', 'straight', 'mattock'),
    'toolaxe': ('hatchet', 'felling', 'broad'), 'hoe': ('hoe', 'scythe', 'sickle'), 'shovel': ('spade', 'square', 'scoop'),
    'fishing_rod': ('plain', 'reel'), 'charm': ('disc', 'tooth', 'tag', 'knot'), 'vial': ('round', 'tall', 'flask'),
    'orb': ('plain', 'ringed', 'stand'), 'plate': ('ingot', 'sheet', 'disc', 'scrap'), 'case': ('box', 'crate', 'satchel'),
    'shard': ('crystal', 'splinter'),
}


def _style(kind, style):
    if style not in STYLES[kind]:
        raise ValueError('%s has no style %s, only %s' % (kind, style, ', '.join(STYLES[kind])))


def sword(name, head, shaft, trim, accent=None, glow=None, length=22, width=3.0, style='straight', guard='bar'):
    """guard is bar, wings, disc or none. With glow the pommel and the middle of the blade shine."""
    _style('sword', style)

    def spec(m):
        haft(m, -3, 4, 1.7, shaft, trim, [(-2.2, -1.4), (2.2, 3)])
        m.gem(8, -4.3, 2.3, 1.8, glow or trim, glow=bool(glow))
        reach = width / 2 + 2.2
        if guard == 'bar':
            m.slab(8 - reach, 4, 8 + reach, 5.3, 2.3, trim)
        elif guard == 'wings':
            m.slab(8 - reach + 1, 4, 8 + reach - 1, 5.3, 2.3, trim)
            for side in (-1, 1):
                m.bar(8 + side * (reach - 1.2), 4.6, 8 + side * (reach + 1.4), 7.4, 1.3, 1.6, trim)
        elif guard == 'disc':
            m.box(5.6, 4, 5.6, 10.4, 5.2, 10.4, trim)
        base = 4 if guard == 'none' else 5.3
        tip = base + length
        core = (glow, True) if glow else None
        if style == 'straight':
            m.blade(base, tip, width, width * 0.3, 1.0, head, steps=6, edge=accent, fuller=core)
        elif style == 'broad':
            m.blade(base, tip - 3, width * 1.5, width * 1.3, 1.2, head, steps=4, edge=accent, fuller=core)
            m.blade(tip - 3, tip, width * 1.3, width * 0.3, 1.1, head, steps=3)
        elif style == 'curved':
            points = [(8, base), (8.15, base + length * 0.3), (8.9, base + length * 0.58), (10.4, base + length * 0.82), (12.6, tip)]
            m.path(points, width * 0.85, 0.9, head, taper=0.4)
            if accent:
                m.path([(x - width * 0.4, y) for x, y in points[:4]], 0.7, 1.3, accent)
        elif style == 'cleaver':
            half = width * 0.8
            m.slab(8 - half, base, 8 + half, tip - 4, 1.2, head)
            m.slab(8 - half, tip - 4, 8 + half * 0.5, tip - 2, 1.2, head).slab(8 - half, tip - 2, 8 - half * 0.15, tip, 1.1, head)
            m.slab(8 - half - 0.6, base, 8 - half + 0.4, tip - 0.6, 1.9, accent or trim)
        elif style == 'rapier':
            m.blade(base, tip, width * 0.45, width * 0.2, 0.8, head, steps=4, edge=accent)
            m.box(5.8, 3, 5.8, 10.2, 4, 10.2, trim)
        if glow and style in ('curved', 'cleaver', 'rapier'):
            m.gem(8, base - 0.65, 1.7, 2.7, glow, glow=True)

    model(name, grip=(8, 0.5))(spec)


def dagger(name, head, shaft, trim, accent=None, glow=None, length=11, width=2.6, style='straight', guard='bar'):
    _style('dagger', style)

    def spec(m):
        haft(m, -1, 5, 1.7, shaft, trim, [(0, 0.8), (3.4, 4.2)])
        m.rod(8, -2.2, -1, 2.2, glow or trim, glow=bool(glow))
        if guard == 'bar':
            m.slab(8 - width / 2 - 1.5, 5, 8 + width / 2 + 1.5, 6.1, 2.2, trim)
        base = 5 if guard == 'none' else 6.1
        core = (glow, True) if glow else None
        if style == 'straight':
            m.blade(base, base + length, width, 0.7, 0.95, head, steps=5, edge=accent, fuller=core)
        elif style == 'curved':
            m.blade(base, base + length, width, 0.7, 0.95, head, steps=6, edge=accent, fuller=core, lean=width * 0.7)
        elif style == 'leaf':
            m.blade(base, base + length * 0.45, width * 0.7, width * 1.25, 0.95, head, steps=3, edge=accent, fuller=core)
            m.blade(base + length * 0.45, base + length, width * 1.25, 0.6, 0.95, head, steps=4, edge=accent)

    model(name, grip=(8, 2))(spec)


def battleaxe(name, head, shaft, trim, accent=None, glow=None, length=28, style='single', size=1.2):
    """size scales the head. With glow the eye of the head shines."""
    _style('battleaxe', style)

    def spec(m):
        top = length - 7
        haft(m, -6, top, 1.9, shaft, trim, [(-3.5, 3.5)], cap=trim, bands=(top - 12, top - 6), band=trim)
        cy, h = top - 4.5, 5.5 * size

        def bit(side):
            m.slab(8 + side * 0.8, cy - h * 0.75, 8 + side * 3, cy + h * 0.75, 1.9, head)
            m.slab(8 + side * 3, cy - h, 8 + side * (3 + 2.6 * size), cy + h, 1.4, head)
            m.slab(8 + side * (3 + 2.6 * size), cy - h * 0.92, 8 + side * (4.1 + 2.6 * size), cy + h * 0.92, 0.8, accent or head)

        if style == 'hammer':
            m.box(8 - 4.8 * size, cy - 3.2 * size, 8 - 3 * size, 8 + 4.8 * size, cy + 3.2 * size, 8 + 3 * size, head)
            for side in (-1, 1):
                m.box(8 + side * 4.8 * size, cy - 3.7 * size, 8 - 3.5 * size, 8 + side * (4.8 * size + 1.3), cy + 3.7 * size, 8 + 3.5 * size, trim)
            m.box(7, cy - 3.3 * size, 7.9 - 3 * size, 9, cy + 3.3 * size, 8.1 + 3 * size, accent or trim)
        else:
            bit(1)
            if style == 'double':
                bit(-1)
            else:
                m.bar(7.2, cy, 4.2, cy + 0.7, 1.9, 1.5, trim)
                m.gem(3.7, cy + 0.8, 1.3, 1.0, accent or trim)
            if style == 'crescent':
                out = 8 + 3 + 2.6 * size
                m.bar(out - 0.6, cy + h * 0.9, out + 2.2, cy + h + 3, 1.5, 1.0, head).bar(out - 0.6, cy - h * 0.9, out + 2.2, cy - h - 3, 1.5, 1.0, head)
            m.rod(8, top, top + 1.2, 2.5, trim)
            m.blade(top + 1.2, top + 4.6, 1.8, 0.6, 1.3, head, steps=3)
        if glow:
            m.gem(8, cy, 2.3, 2.7 if style != 'hammer' else 6.4 * size, glow, glow=True)

    model(name, grip=(8, 0.5))(spec)


def bow(name, head, shaft, trim, accent=None, glow=None, length=34, style='curved', string='white_wool'):
    """head is the limbs and shaft the grip. length up to 40."""
    _style('bow', style)

    def spec(m):
        h = min(length, 40) / 2
        shapes = {
            'curved': [(3.2, 2.4), (3.8, 0.38 * h), (5.3, 0.62 * h), (7.2, 0.83 * h), (8.9, h)],
            'recurve': [(3.2, 2.4), (4.8, 0.36 * h), (7, 0.6 * h), (8.4, 0.8 * h), (7.6, h)],
            'long': [(3.2, 2.4), (3.5, 0.4 * h), (4.3, 0.7 * h), (5.6, h)],
        }
        upper = [(x, 8 + y) for x, y in shapes[style]]
        for points in (upper, [(x, 16 - y) for x, y in upper]):
            m.path(points, 1.8, 1.8, head, taper=0.55)
            if accent:
                m.path([(x - 0.7, y) for x, y in points[:-1]], 0.6, 2.2, accent)
        m.slab(2.1, 5.4, 4.3, 10.6, 2.3, shaft)
        m.slab(1.8, 4.5, 4.6, 5.5, 2.0, trim).slab(1.8, 10.5, 4.6, 11.5, 2.0, trim)
        tx, ty = upper[-1]
        m.slab(tx - 0.35, 16 - ty + 0.2, tx, ty - 0.2, 0.35, string)
        m.gem(tx + 0.2, ty + 0.5, 1.5, 1.3, trim).gem(tx + 0.2, 16 - ty - 0.5, 1.5, 1.3, trim)
        if glow:
            mx, my = upper[2]
            m.gem(mx + 0.3, my, 1.5, 2.4, glow, glow=True).gem(mx + 0.3, 16 - my, 1.5, 2.4, glow, glow=True)

    model(name, kind='bow', grip=(3.2, 8))(spec)


def staff(name, head, shaft, trim, accent=None, glow=None, length=34, style='orb'):
    """head is what sits on top. With glow it is the part that shines."""
    _style('staff', style)
    bottom = 8 - length * 0.6
    top = bottom + length - 7

    def spec(m):
        third = (top - bottom) / 3
        m.path([(8, bottom), (8.4, bottom + third), (7.6, bottom + third * 2), (8, top)], 1.7, 1.7, shaft)
        m.rod(8, bottom - 1.2, bottom, 2.3, trim).rod(8, top - 1, top + 0.4, 2.5, trim)
        cy, core = top + 4, glow or head
        if style == 'orb':
            for dx, dy, dz in ((2.2, 2.9, 2.9), (2.9, 2.2, 2.9), (2.9, 2.9, 2.2)):
                m.box(8 - dx, cy - dy, 8 - dz, 8 + dx, cy + dy, 8 + dz, core, glow=bool(glow))
            for side in (-1, 1):
                m.bar(8 + side * 0.8, top, 8 + side * 3.7, cy - 0.6, 1.0, 1.0, trim).bar(8 + side * 3.7, cy - 0.6, 8 + side * 3.1, cy + 2.6, 0.9, 0.9, trim)
            if accent:
                m.box(7.2, cy + 2.9, 7.2, 8.8, cy + 4.1, 8.8, accent)
        elif style == 'crook':
            m.path([(8, top), (9.2, top + 3.6), (11.6, top + 5.2), (13.8, top + 4), (13.5, top + 1.4)], 1.6, 1.6, head, taper=0.6)
            m.slab(13.35, top - 2.6, 13.65, top + 1.2, 0.3, trim)
            m.gem(13.5, top - 3.6, 2.0, 1.4, glow or accent or trim, glow=bool(glow))
        elif style == 'fork':
            for side in (-1, 1):
                m.path([(8, top), (8 + side * 2.6, top + 2.4), (8 + side * 3, top + 6.6)], 1.4, 1.4, head, taper=0.7)
            m.gem(8, top + 4.4, 2.7, 2.3, glow or accent or trim, glow=bool(glow))
        elif style == 'crystal':
            m.box(6.5, top + 0.4, 6.5, 9.5, top + 1.7, 9.5, trim)
            m.gem(8, cy + 0.4, 4.3, 3.0, core, glow=bool(glow)).gem(8, cy + 3.8, 2.3, 1.9, head)
            m.bar(6.2, cy - 1, 4.4, cy + 2.2, 1.3, 1.3, accent or head).bar(9.8, cy - 1, 11.6, cy + 1.6, 1.3, 1.3, accent or head)
        elif style == 'ring':
            corners = [(8, cy - 3.6), (11.6, cy), (8, cy + 3.6), (4.4, cy), (8, cy - 3.6)]
            for (x0, y0), (x1, y1) in zip(corners, corners[1:]):
                m.bar(x0, y0, x1, y1, 1.2, 1.4, head, over=0.4)
            m.gem(8, cy, 2.3, 2.3, glow or accent or trim, glow=bool(glow))

    model(name, grip=(8, bottom + (top - bottom) * 0.42))(spec)


def pickaxe(name, head, shaft, trim, accent=None, glow=None, length=22, style='curved', size=1.0):
    """accent is the two tips. A mattock has a flat blade on one side."""
    _style('pickaxe', style)

    def spec(m):
        top = length - 6
        haft(m, -4, top, 1.8, shaft, trim, [(-2.2, 2.8)])
        m.box(6, top - 1.2, 6, 10, top + 2.6, 10, trim)
        reach, y = 7.2 * size, top + 0.9
        for side in (-1, 1):
            if style == 'mattock' and side == -1:
                m.slab(6 - 3.2 * size, top - 0.2, 6, top + 1.8, 1.8, head)
                m.slab(5 - 3.2 * size, top - 2.8, 6.4 - 3.2 * size, top + 2.2, 2.8, head)
                continue
            drop = 0.6 if style == 'straight' else 3.4
            m.bar(8 + side * 1.6, y, 8 + side * (1.6 + reach * 0.55), y - drop * 0.3, 2.2, 1.8, head, over=0.3)
            m.bar(8 + side * (1.6 + reach * 0.55), y - drop * 0.3, 8 + side * (1.6 + reach), y - drop, 1.5, 1.3, head, over=0.3)
            m.gem(8 + side * (1.9 + reach), y - drop - 0.2, 1.2, 1.0, accent or head)
        if glow:
            m.box(7, top + 0.1, 5.7, 9, top + 1.9, 10.3, glow, glow=True)
        m.rod(8, top + 2.6, top + 3.4, 1.4, shaft)

    model(name, grip=(8, 1))(spec)


def toolaxe(name, head, shaft, trim, accent=None, glow=None, length=22, style='hatchet', size=1.0):
    """accent is the cutting edge."""
    _style('toolaxe', style)

    def spec(m):
        top = length - 5
        haft(m, -4, top, 1.7, shaft, trim, [(-2.2, 2.8)])
        h = {'hatchet': 2.6, 'felling': 3.4, 'broad': 4.4}[style] * size
        w = {'hatchet': 5.2, 'felling': 6.6, 'broad': 5.6}[style] * size
        cy = top - 2.6
        m.slab(6.2, cy - h * 0.6, 8.8, cy + h * 0.6, 2.1, head)
        m.slab(8.8, cy - h * 0.8, 8.8 + w * 0.5, cy + h * 0.8, 1.7, head)
        m.slab(8.8 + w * 0.5, cy - h, 8.8 + w * 0.85, cy + h, 1.2, head)
        m.slab(8.8 + w * 0.85, cy - h * 1.05, 8.8 + w, cy + h * 1.05, 0.7, accent or head)
        if style == 'broad':
            m.slab(8.8 + w * 0.45, cy - h * 1.6, 8.8 + w * 0.85, cy - h, 1.2, head).slab(8.8 + w * 0.85, cy - h * 1.6, 8.8 + w, cy - h * 1.05, 0.7, accent or head)
        m.bar(6.2, cy - h * 0.7, 9.8, cy + h * 0.7, 0.7, 2.9, trim).bar(6.2, cy + h * 0.7, 9.8, cy - h * 0.7, 0.7, 2.9, trim)
        if glow:
            m.gem(8.8 + w * 0.3, cy, 1.6, 2.1, glow, glow=True)

    model(name, grip=(8, 1))(spec)


def hoe(name, head, shaft, trim, accent=None, glow=None, length=24, style='hoe'):
    _style('hoe', style)

    def spec(m):
        top = length - 5
        haft(m, -4, top, 1.6, shaft, trim, [(-2.2, 2.8)])
        m.rod(8, top - 2.2, top + 0.4, 2.5, trim)
        if style == 'hoe':
            m.bar(7.4, top - 0.4, 12.6, top - 1.4, 2.0, 1.6, head, over=0.3)
            m.bar(12.6, top - 1.4, 13.8, top - 5.2, 1.7, 2.8, head, over=0.3)
            m.slab(13.3, top - 6.4, 14.5, top - 5, 3.0, accent or head)
        else:
            points = [(8, top), (11, top + 1.6), (14.2, top + 0.6), (16.6, top - 2.4), (17.8, top - 6)]
            if style == 'sickle':
                points = [(8, top), (10.4, top + 2.6), (13.4, top + 2.2), (15, top - 0.4), (14.6, top - 3.4)]
            m.path(points, 2.2, 0.9, head, taper=0.35)
            if accent:
                m.path([(x, y + 0.9) for x, y in points[:4]], 0.6, 1.3, accent)
        if glow:
            m.gem(8, top - 0.9, 1.7, 2.9, glow, glow=True)

    model(name, grip=(8, 1))(spec)


def shovel(name, head, shaft, trim, accent=None, glow=None, length=26, style='spade'):
    """accent is the rib down the blade."""
    _style('shovel', style)

    def spec(m):
        top = length - 12
        haft(m, -4, top, 1.7, shaft, trim, [(-2.2, 2.8)])
        m.rod(8, top - 1.4, top + 1.2, 2.4, trim)
        m.slab(4.6, top + 0.6, 11.4, top + 1.7, 1.9, trim)
        y = top + 1.7
        if style == 'spade':
            m.slab(5, y, 11, y + 5.2, 1.0, head).slab(5.6, y + 5.2, 10.4, y + 7.2, 1.0, head)
            m.slab(6.6, y + 7.2, 9.4, y + 8.7, 1.0, head).slab(7.4, y + 8.7, 8.6, y + 9.9, 0.9, head)
        elif style == 'square':
            m.slab(4.8, y, 11.2, y + 8, 1.0, head).slab(4.8, y + 8, 11.2, y + 8.9, 0.6, accent or head)
            m.slab(4.4, y, 5.2, y + 7.4, 1.8, trim).slab(10.8, y, 11.6, y + 7.4, 1.8, trim)
        elif style == 'scoop':
            m.slab(4.6, y, 11.4, y + 6.8, 1.2, head).slab(5.6, y + 6.8, 10.4, y + 8.2, 1.2, head)
            m.slab(4.2, y, 5, y + 7.4, 2.5, trim).slab(11, y, 11.8, y + 7.4, 2.5, trim)
        m.slab(7.6, y, 8.4, y + 6.4, 1.5, accent or head)
        if glow:
            m.gem(8, top - 0.1, 1.5, 2.8, glow, glow=True)

    model(name, grip=(8, 1))(spec)


def fishing_rod(name, head, shaft, trim, accent=None, glow=None, length=36, style='plain'):
    """head is the pole and shaft the grip. accent is the float. With glow a lit lure hangs from the line instead."""
    _style('fishing_rod', style)

    def spec(m):
        tip = min(length, 38) - 6
        m.path([(8, -6), (8, tip * 0.2), (8.5, tip * 0.5), (9.8, tip * 0.77), (11.8, tip)], 1.6, 1.6, head, taper=0.5)
        m.rod(8, -4.6, 2, 2.1, shaft).rod(8, -6.6, -5.6, 2.4, trim)
        for y in (tip * 0.13, tip * 0.37):
            m.rod(8.05, y, y + 0.8, 2.2, trim)
        if style == 'reel':
            m.box(9, 3.6, 6.4, 12, 6.8, 9.6, trim).box(9.4, 4.2, 5.9, 11.6, 6.2, 10.1, accent or head)
            m.box(12, 4.7, 7.4, 13.4, 5.7, 8.6, trim).box(13, 3.4, 7.4, 14, 5.7, 8.6, trim)
        m.slab(11.7, tip - 8.4, 12.0, tip, 0.3, 'white_wool')
        if glow:
            m.gem(11.85, tip - 9.4, 1.9, 1.7, glow, glow=True)
        else:
            m.box(11.2, tip - 10.6, 7.3, 12.5, tip - 9.2, 8.7, accent or 'red_wool').box(11.2, tip - 9.2, 7.3, 12.5, tip - 8.3, 8.7, 'white_wool')

    model(name, grip=(8, -1), scale=0.75)(spec)


# Small things: materials, finds and relics. They sit inside the 16 unit cube and face north.

def charm(name, head, trim, accent=None, glow=None, style='disc'):
    """A pendant on a loop of cord. trim is the cord and the bail."""
    _style('charm', style)

    def spec(m):
        for x, y in ((8, 13.7), (6.9, 14.6), (6.2, 15.8), (6.7, 17), (8, 17.5), (9.3, 17), (9.8, 15.8), (9.1, 14.6)):
            m.box(x - 0.45, y - 0.45, 7.55, x + 0.45, y + 0.45, 8.45, trim)
        m.box(7.3, 12, 7.3, 8.7, 13.2, 8.7, trim)
        middle = glow or accent or trim
        if style == 'disc':
            m.box(4.4, 5, 7.1, 11.6, 11, 8.9, head).box(5.6, 3.8, 7.1, 10.4, 12.2, 8.9, head)
            m.box(6.5, 6.4, 6.8, 9.5, 9.6, 9.2, middle, glow=bool(glow))
        elif style == 'tooth':
            for x0, y0, x1, y1, depth in ((6.1, 9, 9.9, 12.2, 2.0), (6.6, 6.4, 9.4, 9, 1.7), (7.1, 4.2, 8.9, 6.4, 1.3), (7.6, 2.6, 8.4, 4.2, 0.9)):
                m.slab(x0, y0, x1, y1, depth, head)
            m.slab(5.8, 10.4, 10.2, 11.4, 2.4, middle, glow=bool(glow))
        elif style == 'tag':
            m.box(5, 3, 7.4, 11, 12, 8.6, head).box(5.8, 2, 7.4, 10.2, 3, 8.6, head)
            for y, x1 in ((9.6, 10), (7.9, 9), (6.2, 10)):
                m.box(6, y, 7.2, x1, y + 0.6, 8.8, accent or trim)
            if glow:
                m.box(6, 4.2, 7.2, 7.4, 5.2, 8.8, glow, glow=True)
        elif style == 'knot':
            for x0, y0, x1, y1 in ((4.6, 4, 11.4, 5.4), (4.6, 10.6, 11.4, 12), (4.6, 4, 6, 12), (10, 4, 11.4, 12)):
                m.slab(x0, y0, x1, y1, 1.5, head)
            m.bar(5, 4.6, 11, 11.4, 1.3, 1.9, accent or head).bar(5, 11.4, 11, 4.6, 1.3, 1.1, accent or head)
            m.gem(8, 8, 2.0, 2.3, middle, glow=bool(glow))

    model(name, kind='block')(spec)


def vial(name, head, trim, accent=None, glow=None, style='round', glass='white_stained_glass'):
    """head is what is inside and trim the stopper. accent is a label. glow=True makes the contents shine."""
    _style('vial', style)

    def spec(m):
        x0, y1 = {'round': (4.2, 10), 'tall': (5.4, 12.4), 'flask': (3.4, 7.6)}[style]
        x1 = 16 - x0
        m.box(x0 + 0.6, 2.6, x0 + 0.6, x1 - 0.6, 2 + (y1 - 2) * 0.72, x1 - 0.6, head, glow=bool(glow))
        m.box(x0, 2, x0, x1, y1, x1, glass)
        m.box(6.6, y1, 6.6, 9.4, y1 + 2, 9.4, glass)
        m.box(6.2, y1 + 2, 6.2, 9.8, y1 + 3.4, 9.8, trim)
        m.box(x0 - 0.2, 1.3, x0 - 0.2, x1 + 0.2, 2, x1 + 0.2, trim)
        if accent:
            m.box(x0 + 1.2, 4.4, x0 - 0.2, x1 - 1.2, 7.4, x0, accent)

    model(name, kind='block')(spec)


def orb(name, head, trim=None, accent=None, glow=None, size=9.0, style='plain'):
    """A ball. trim is the ring or the stand. glow=True makes the whole ball shine, a block name puts a lit core in it."""
    _style('orb', style)

    def spec(m):
        r = size / 2
        a = r * 0.5
        lit = glow is True
        m.box(8 - r * 0.72, 8 - r * 0.72, 8 - r * 0.72, 8 + r * 0.72, 8 + r * 0.72, 8 + r * 0.72, head, glow=lit)
        for dx, dy, dz in ((r, a, a), (a, r, a), (a, a, r)):
            m.box(8 - dx, 8 - dy, 8 - dz, 8 + dx, 8 + dy, 8 + dz, head, glow=lit)
        if glow and not lit:
            m.box(8 - a * 0.6, 8 - a * 0.6, 8 - r - 0.2, 8 + a * 0.6, 8 + a * 0.6, 8 + r + 0.2, glow, glow=True)
            m.box(8 - r - 0.2, 8 - a * 0.6, 8 - a * 0.6, 8 + r + 0.2, 8 + a * 0.6, 8 + a * 0.6, glow, glow=True)
        if style == 'ringed' and trim:
            m.box(8 - r - 1.2, 7.3, 8 - r - 1.2, 8 + r + 1.2, 8.7, 8 + r + 1.2, trim, turn=('z', 18, (8, 8, 8)))
        elif style == 'stand' and trim:
            m.box(5, 8 - r - 2.2, 5, 11, 8 - r - 1.2, 11, trim).box(6.6, 8 - r - 1.2, 6.6, 9.4, 8 - r + 0.4, 9.4, trim)
        if accent:
            m.box(7, 8 + r - 0.2, 7, 9, 8 + r + 0.9, 9, accent)

    model(name, kind='block')(spec)


def plate(name, head, trim=None, accent=None, glow=None, style='ingot'):
    """Flat stock: ingots, sheets, a disc or a piece of scrap. trim is rivets and edges, accent a stamp or a scorch."""
    _style('plate', style)

    def spec(m):
        if style == 'ingot':
            m.box(2.6, 3, 5, 13.4, 5.4, 11, head).box(3.4, 5.4, 5.7, 12.6, 6.7, 10.3, head)
            m.box(5, 6.7, 2.6, 11, 9.1, 13.4, head).box(5.7, 9.1, 3.4, 10.3, 10.4, 12.6, head)
            if accent or glow:
                m.box(6.6, 10.4, 6.4, 9.4, 10.8, 9.6, glow or accent, glow=bool(glow))
        elif style == 'sheet':
            for n, angle in enumerate((0, 13, -9)):
                m.box(2.6, 4 + n * 1.3, 3.2, 13.4, 5 + n * 1.3, 12.8, head, turn=('y', angle, (8, 4.5 + n * 1.3, 8)) if angle else None)
            for x, z in ((3.4, 4), (11.6, 4), (3.4, 11), (11.6, 11)):
                m.box(x, 7.4, z, x + 1, 8.1, z + 1, trim or head)
            if accent or glow:
                m.box(6.4, 7.5, 6.4, 9.6, 8, 9.6, glow or accent, glow=bool(glow))
        elif style == 'disc':
            m.box(2.8, 6.4, 5, 13.2, 8, 11, head).box(5, 6.4, 2.8, 11, 8, 13.2, head).box(3.8, 6.4, 3.8, 12.2, 8, 12.2, head)
            m.box(6.2, 8, 6.2, 9.8, 8.8, 9.8, glow or accent or trim or head, glow=bool(glow))
        elif style == 'scrap':
            m.box(3, 5.6, 4, 12.4, 6.9, 12, head, turn=('z', 9, (8, 6.2, 8)))
            m.box(9.6, 6, 5, 13.8, 7.2, 10.6, head, turn=('z', 34, (10, 6.4, 8)))
            m.box(2.4, 5, 6, 5.2, 6.1, 9.6, head, turn=('x', 20, (4, 5.6, 8)))
            for x, z in ((4.4, 5), (4.4, 10.2), (8.6, 7.6)):
                m.box(x, 6.9, z, x + 0.9, 7.7, z + 0.9, trim or head)
            if accent or glow:
                m.box(6, 6.95, 9.4, 9.6, 7.25, 11.2, glow or accent, glow=bool(glow), turn=('z', 9, (8, 6.2, 8)))

    model(name, kind='block')(spec)


def case(name, head, trim, accent=None, glow=None, style='box'):
    """Something that holds things. accent is a stripe or a flap, glow a small light on the front."""
    _style('case', style)

    def spec(m):
        if style == 'box':
            m.box(2.5, 3, 4.5, 13.5, 10, 11.5, head)
            m.box(2.3, 7.6, 4.3, 13.7, 8.3, 11.7, trim)
            for x in (4.4, 10.4):
                m.box(x, 6.6, 4, x + 1.2, 8.8, 4.5, trim)
            m.box(6, 10, 7.4, 6.8, 12, 8.6, trim).box(9.2, 10, 7.4, 10, 12, 8.6, trim).box(6, 12, 7.4, 10, 12.8, 8.6, trim)
            if accent:
                m.box(2.4, 4.2, 4.4, 13.6, 5.4, 11.6, accent)
            if glow:
                m.box(7.2, 5.9, 4.2, 8.8, 6.9, 4.5, glow, glow=True)
        elif style == 'crate':
            m.box(3, 2.6, 3, 13, 11.6, 13, head)
            for x in (2.6, 12.2):
                for z in (2.6, 12.2):
                    m.box(x, 2.2, z, x + 1.2, 12, z + 1.2, trim)
            m.box(2.6, 11.4, 2.6, 13.4, 12.4, 13.4, trim).box(2.6, 2.2, 2.6, 13.4, 3.2, 13.4, trim)
            if accent:
                m.box(5.2, 5.6, 2.7, 10.8, 9, 3, accent)
            if glow:
                m.box(7.2, 12.4, 7.2, 8.8, 12.9, 8.8, glow, glow=True)
        elif style == 'satchel':
            m.box(3, 2.6, 5.4, 13, 9.6, 10.8, head)
            m.box(2.8, 6.4, 5, 13.2, 10, 11, accent or trim)
            m.box(7.2, 5.2, 4.6, 8.8, 7, 5.1, glow or trim, glow=bool(glow))
            m.box(3.2, 9.6, 7.5, 4, 13.4, 8.5, trim).box(12, 9.6, 7.5, 12.8, 13.4, 8.5, trim).box(3.2, 13.4, 7.5, 12.8, 14.2, 8.5, trim)

    model(name, kind='block')(spec)


def shard(name, head, trim=None, accent=None, glow=None, count=3, style='crystal'):
    """Up to five leaning pieces on a base. trim is the base. With glow the tallest one shines."""
    _style('shard', style)

    def spec(m):
        if trim:
            m.box(4.4, 1, 4.4, 11.6, 2.4, 11.6, trim)
        pieces = [(8, 8, 11.5, 3.2, 'z', 0), (5.3, 9.4, 7.6, 2.4, 'z', 18), (10.9, 6.6, 6.8, 2.2, 'z', -20), (9.4, 10.8, 5.2, 1.8, 'x', 22), (6, 5.8, 4.4, 1.6, 'x', -20)]
        for n, (x, z, height, width, axis, angle) in enumerate(pieces[:max(1, count)]):
            if style == 'splinter':
                height, width = height * 1.2, width * 0.6
            tex = glow if glow and n == 0 else (accent if accent and n % 2 else head)
            turn = (axis, angle, (x, 2, z)) if angle else None
            m.box(x - width / 2, 2, z - width / 2, x + width / 2, 2 + height, z + width / 2, tex, turn=turn, glow=bool(glow) and n == 0)
            m.box(x - width * 0.28, 2 + height, z - width * 0.28, x + width * 0.28, 3.6 + height, z + width * 0.28, tex, turn=turn, glow=bool(glow) and n == 0)

    model(name, kind='block')(spec)


def gallery():
    """One of every archetype in every style, for looking at. Nothing here is written to the project."""
    held = dict(head='iron_block', shaft='spruce_planks', trim='gold_block')
    for style in STYLES['sword']:
        sword('demo_sword_' + style, accent='quartz_block_side', glow='sea_lantern' if style == 'broad' else None, style=style,
              guard={'broad': 'wings', 'rapier': 'none', 'curved': 'disc'}.get(style, 'bar'), **held)
    for style in STYLES['dagger']:
        dagger('demo_dagger_' + style, 'deepslate', 'stripped_oak_log', 'brown_wool', accent='tuff', style=style)
    for style in STYLES['battleaxe']:
        battleaxe('demo_battleaxe_' + style, 'polished_deepslate', 'dark_oak_log', 'copper_block', accent='quartz_block_side', glow='magma' if style == 'crescent' else None, style=style)
    for style in STYLES['bow']:
        bow('demo_bow_' + style, 'stripped_spruce_log', 'brown_wool', 'gold_block', accent='red_wool' if style == 'recurve' else None, style=style)
    for style in STYLES['staff']:
        staff('demo_staff_' + style, 'amethyst_block', 'stripped_dark_oak_log', 'gold_block', glow='sea_lantern' if style in ('orb', 'ring') else None, style=style)
    for style in STYLES['pickaxe']:
        pickaxe('demo_pickaxe_' + style, accent='diamond_block', style=style, **held)
    for style in STYLES['toolaxe']:
        toolaxe('demo_toolaxe_' + style, accent='quartz_block_side', style=style, **held)
    for style in STYLES['hoe']:
        hoe('demo_hoe_' + style, accent='quartz_block_side', style=style, **held)
    for style in STYLES['shovel']:
        shovel('demo_shovel_' + style, accent='light_gray_concrete', style=style, **held)
    for style in STYLES['fishing_rod']:
        fishing_rod('demo_rod_' + style, 'bamboo_block', 'brown_wool', 'copper_block', glow='sea_lantern' if style == 'reel' else None, style=style)
    for style in STYLES['charm']:
        charm('demo_charm_' + style, 'bone_block_side', 'brown_wool', accent='red_concrete', glow='glowstone' if style == 'disc' else None, style=style)
    for style in STYLES['vial']:
        vial('demo_vial_' + style, 'lime_concrete', 'oak_planks', accent='white_concrete' if style == 'tall' else None, style=style)
    for style in STYLES['orb']:
        orb('demo_orb_' + style, 'prismarine_bricks', trim='gold_block', glow='sea_lantern' if style == 'plain' else None, style=style)
    for style in STYLES['plate']:
        plate('demo_plate_' + style, 'copper_block', trim='iron_block', accent='black_concrete', style=style)
    for style in STYLES['case']:
        case('demo_case_' + style, 'light_gray_concrete' if style == 'box' else 'spruce_planks', 'iron_block', accent='yellow_concrete', glow='sea_lantern' if style == 'box' else None, style=style)
    for style in STYLES['shard']:
        shard('demo_shard_' + style, 'amethyst_block', trim='smooth_stone', glow='sea_lantern', count=5, style=style)
    icons('demo', main='iron_block', trim='gold_block', dark='gray_concrete', lit='sea_lantern', face='tee', top='crest', front='plate')


def build(name):
    kind, options, spec = REGISTRY[name]
    result = Model(name, kind, options)
    spec(result)
    if not result.elements:
        raise ValueError(name + ' has no boxes')
    return result


def main():
    import armor
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--preview', metavar='DIR', help='render the models into this folder')
    parser.add_argument('--only', metavar='NAME', help='only names that contain this')
    parser.add_argument('--jar', help='the Minecraft client jar to read textures from')
    parser.add_argument('--dry', action='store_true', help='write nothing into the project')
    parser.add_argument('--drafts', action='store_true', help='also build the specs in models_drafts.py, which have no item yet')
    parser.add_argument('--gallery', metavar='DIR', help='render one of every archetype in every style into this folder and write nothing else')
    args = parser.parse_args()
    if args.gallery:
        gallery()
        args.dry, args.preview = True, args.gallery
    else:
        armor.load('models', args.drafts)

    with open(ALLOWED, encoding='utf-8') as f:
        allowed = {line.strip() for line in f if line.strip()}
    names = sorted(name for name in REGISTRY if not args.only or args.only in name)
    built = []
    for name in names:
        if name in HAND_MADE:
            raise SystemExit(name + ' is one of the hand-made models and is never generated')
        result = build(name)
        for tex in result.textures:
            if 'block/' + tex not in allowed:
                raise SystemExit(name + ' uses a texture the game does not ship: ' + tex)
        built.append(result)
        if not args.dry:
            with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                f.write(result.json())
    print('%d models, %d boxes' % (len(built), sum(len(result.elements) for result in built)))

    if args.preview:
        import json
        import preview
        textures = preview.Textures(args.jar)
        os.makedirs(args.preview, exist_ok=True)
        tiles, labels = [], []
        for result in built:
            data = json.loads(result.json())
            gui = data['display']['gui']
            quads = preview.model_quads(data, textures)
            tiles.append(preview.render(quads, preview.display_matrix(gui['rotation']), size=128, scale=128 / 16 * gui['scale'][0],
                                        shift=(gui['translation'][0] * 8, gui['translation'][1] * 8)))
            labels.append(result.name)
        page = 64
        for start in range(0, len(tiles), page):
            path = os.path.join(args.preview, '%s_%02d.png' % ('gallery' if args.gallery else 'models', start // page))
            preview.sheet(tiles[start:start + page], 8, labels[start:start + page]).save(path)
            print(path)


if __name__ == '__main__':
    # The specs import this file by name, so run it under that name and there is only one registry.
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import models
    models.main()
