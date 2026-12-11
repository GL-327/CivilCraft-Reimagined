"""What every armour set gets after its spec has painted it, so the whole wardrobe reads as one family.

cover(suit)       fills the cut-away parts of the chestplate, leggings and boots with a quilted under-layer in the set's own
                  darkest tones, inside the outline every set shares: a torso, shoulder plates and bracers, legs to the boot top.
shape(suit)       cuts every piece to that outline and shades it for depth. The armour model is the player's own boxes blown up,
                  so a full sleeve or boot reads as a block: the elbow, the hand, the shin and the chest above the belt are left
                  open, the chestplate's sides pull in at the waist and every plate darkens towards its edges as if it curved.
head(suit)        the helmet as a head, like a skull worn on the head: the head and hat faces of the sheet on two cubes, the
                  openings filled with shadow and the eyes lit in the set's brightest colour.
colour(suit)      the colour the chestplate, leggings and boots are dyed in the inventory: they show as the vanilla leather
                  pieces in that colour.
write(suit, name) saves the head texture and model, and the set's colour in armor_colours.json.
"""

import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
HEAD_TEXTURES = os.path.join(ASSETS, 'textures', 'item', 'head')
HEAD_MODELS = os.path.join(ASSETS, 'models', 'item', 'head')
COLOURS = os.path.join(ASSETS, 'armor_colours.json')


def _mul(colour, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in colour[:3])


def _mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


def _vivid(colour):
    hi, lo = max(colour[:3]), min(colour[:3])
    return (hi - lo) + hi * 0.35


def tones(ramp):
    """Highlight, light, mid and dark from a ramp of two to five tones, lightest first."""
    ramp = [tuple(int(v) for v in c[:3]) for c in ramp]
    n = len(ramp)
    hi, dark = ramp[0], ramp[-1]
    mid = ramp[round((n - 1) * 0.6)]
    light = ramp[round((n - 1) * 0.3)]
    if light == mid:
        light = _mix(hi, mid, 0.5)
    if mid == dark:
        mid = _mix(light, dark, 0.5)
    return hi, light, mid, dark


def palette(suit):
    """The set's colours as the icons and the under-layer use them: the body ramp (the one most of the chestplate, leggings and
    boots is painted in), a trim ramp (the next most used, or the body made lighter) and one accent: the most vivid colour on
    the pieces that is in neither."""
    counts = {}
    for sheet in (suit.first, suit.second):
        area = sheet.px[16:32]
        for colour in area[area[..., 3] > 0][:, :3]:
            key = tuple(int(v) for v in colour)
            counts[key] = counts.get(key, 0) + 1
    ramps = [[tuple(int(v) for v in c[:3]) for c in r] for r in suit.ramps.values()]
    ranked = sorted(ramps, key=lambda r: -sum(counts.get(c, 0) for c in r))
    body = ranked[0]
    used = [r for r in ranked[1:] if sum(counts.get(c, 0) for c in r) > 0]
    trim = used[0] if used else [_mix(c, (255, 255, 255), 0.25) for c in body]
    taken = set(body) | set(trim)
    others = [tuple(int(v) for v in c[:3]) for c in suit.chars.values()]
    shown = [c for c in others if c not in taken and counts.get(c, 0) > 0]
    fresh = shown or [c for c in others if c not in taken] or others
    return body, trim, max(fresh, key=_vivid)


# The vanilla outline of each piece. Rows run from the top of the sheet; anything below the range is left as the spec drew it.
COVER = (('body', 'rflbt', (0, 10)), ('arm', 'rflbt', (0, 5)), ('arm', 'rflb', (8, 11)), ('waist', 'rflb', (7, 12)),
         ('leg', 'rflb', (0, 10)), ('foot', 'rflbu', (7, 12)))
# What shape() opens up: rows of the side faces, and whole faces. The elbow and hand, the shin above the boot, the chest above
# the belt.
OPEN = (('arm', (5, 8)), ('arm', (11, 12)), ('waist', (0, 7)), ('foot', (0, 7)))
OPEN_FACES = (('arm', 'u'), ('waist', 't'), ('foot', 't'))
# Front and back of the torso, darker towards the sides as if the plate curved round the chest.
CURVE = (0.8, 0.92, 1.0, 1.06, 1.06, 1.0, 0.92, 0.8)


def cover(suit):
    body, _, _ = palette(suit)
    _, _, mid, dark = tones(body)
    pad, seam = _mix(dark, mid, 0.18), _mul(dark, 0.66)
    for part_name, faces, (y0, y1) in COVER:
        part = getattr(suit, part_name)
        if not _painted(part):
            continue
        for face in faces:
            w, h = part.size(face)
            for y in (range(h) if face in 'tu' else range(y0, y1)):
                for x in range(w):
                    if part.solid(face, x, y):
                        continue
                    # Quilting: a seam every third row and a stitch every fourth pixel, staggered from row to row.
                    stitched = y % 3 == 2 or (x + (y // 3) * 2) % 4 == 3
                    part.put(face, x, y, seam if stitched else pad)


def _scale(part, face, x, y, k):
    c = part.get(face, x, y)
    if c[3] > 0:
        part.put(face, x, y, _mul(c, k))


def _rows(part, face, rows, k):
    w, h = part.size(face)
    for y in rows:
        if 0 <= y < h:
            for x in range(w):
                _scale(part, face, x, y, k)


def shape(suit):
    for part_name, (y0, y1) in OPEN:
        part = getattr(suit, part_name)
        for face in 'rflb':
            w, _ = part.size(face)
            for y in range(y0, y1):
                for x in range(w):
                    part.put(face, x, y, None)
    for part_name, face in OPEN_FACES:
        part = getattr(suit, part_name)
        w, h = part.size(face)
        for y in range(h):
            for x in range(w):
                part.put(face, x, y, None)
    body = suit.body
    # The waist pulls in: the outer columns of the front and back and the sides open for the last two rows.
    for face in 'fb':
        for y in (10, 11):
            for x in (0, 7):
                body.put(face, x, y, None)
    for face in 'rl':
        for y in (10, 11):
            for x in range(4):
                body.put(face, x, y, None)
    for face in 'fb':
        for y in range(12):
            for x in range(8):
                _scale(body, face, x, y, CURVE[x] * (0.88 if y >= 8 and x in (1, 6) else 1.0))
    for face in 'rl':
        for y in range(12):
            for x in range(4):
                _scale(body, face, x, y, 0.86 if y < 2 or y >= 8 else 0.92)
    # Shoulder plates: a lit top edge and a dark lip where they end. Bracers: lit top, dark cuff.
    arm = suit.arm
    for face in 'rflb':
        _rows(arm, face, (0,), 1.1)
        _rows(arm, face, (4,), 0.7)
        _rows(arm, face, (8,), 1.12)
        _rows(arm, face, (10,), 0.78)
        for y in range(12):
            for x in (0, 3):
                _scale(arm, face, x, y, 0.9)
    # The belt and the boot cuffs catch the light on top and shade underneath.
    for face in 'rflb':
        _rows(suit.waist, face, (7,), 1.1)
        _rows(suit.waist, face, (11,), 0.82)
        _rows(suit.foot, face, (7,), 1.12)
        _rows(suit.foot, face, (11,), 0.8)
    for face in 'fb':
        for y in range(12):
            for x in (0, 3):
                _scale(suit.leg, face, x, y, 0.88)
                _scale(suit.foot, face, x, y, 0.9)


def _painted(part):
    return any(part.solid(face, x, y) for face in part.faces for x in range(part.size(face)[0]) for y in range(part.size(face)[1]))


# Where the head and its hat sit on the sheet, as on a player skin, and the face at the front.
HEAD_FACES = {'t': (8, 0), 'u': (16, 0), 'r': (0, 8), 'f': (8, 8), 'l': (16, 8), 'b': (24, 8)}


def head_texture(suit):
    """64x16: the head (filled solid) and the hat (left as drawn) of the helmet sheet."""
    px = suit.first.px[0:16, 0:64].copy()
    body, _, accent = palette(suit)
    _, _, _, dark = tones(body)
    shadow, lining = _mul(dark, 0.32), _mul(dark, 0.72)
    front = HEAD_FACES['f']
    opening = [[px[front[1] + y, front[0] + x, 3] == 0 for x in range(8)] for y in range(8)]
    for face, (ox, oy) in HEAD_FACES.items():
        for y in range(8):
            for x in range(8):
                if px[oy + y, ox + x, 3] == 0:
                    colour = shadow if face == 'f' else lining
                    px[oy + y, ox + x] = colour + (255,)
    # Eyes in the dark of an open face, where a face's eyes would be.
    for row in (4, 3, 5):
        if opening[row][2] and opening[row][5]:
            bright = _mix(accent, (255, 255, 255), 0.3)
            for x in (2, 5):
                px[front[1] + row, front[0] + x] = bright + (255,)
            for x, beside in ((1, 2), (6, 5)):
                if opening[row][x]:
                    px[front[1] + row, front[0] + x] = _mul(accent, 0.55) + (255,)
            break
    return Image.fromarray(px, 'RGBA')


def _uv(x0, y0, x1, y1):
    """Sheet pixels on the 64x16 head texture to model UVs, which run 0 to 16 on both axes."""
    return [x0 / 4, y0, x1 / 4, y1]


def _cube(lo, hi, shift):
    s = shift
    return {
        'from': [lo] * 3, 'to': [hi] * 3,
        'faces': {
            'north': {'uv': _uv(8 + s, 8, 16 + s, 16), 'texture': '#0'},
            'east': {'uv': _uv(0 + s, 8, 8 + s, 16), 'texture': '#0'},
            'south': {'uv': _uv(24 + s, 8, 32 + s, 16), 'texture': '#0'},
            'west': {'uv': _uv(16 + s, 8, 24 + s, 16), 'texture': '#0'},
            'up': {'uv': _uv(16 + s, 8, 8 + s, 0), 'texture': '#0'},
            'down': {'uv': _uv(24 + s, 0, 16 + s, 8), 'texture': '#0'},
        },
    }


def _view(rotation, translation, scale):
    return {'rotation': rotation, 'translation': translation, 'scale': [scale] * 3}


def head_model(name):
    """The head a little bigger than the wearer's own, as a worn skull is, and the hat half a pixel further out. The front faces
    north, which is the way the wearer looks."""
    return {
        'textures': {'0': 'civilcraft:item/head/' + name, 'particle': 'civilcraft:item/head/' + name},
        'elements': [_cube(0.8, 15.2, 0), _cube(0.0, 16.0, 32)],
        'display': {
            'head': _view([0, 0, 0], [0, 0, 0], 1.0),
            'gui': _view([30, 225, 0], [0, 0, 0], 0.6),
            'ground': _view([0, 0, 0], [0, 3, 0], 0.25),
            'fixed': _view([0, 180, 0], [0, 0, 0], 0.5),
            'thirdperson_righthand': _view([75, 45, 0], [0, 2.5, 0], 0.375),
            'thirdperson_lefthand': _view([75, 315, 0], [0, 2.5, 0], 0.375),
            'firstperson_righthand': _view([0, 45, 0], [0, 2, -4], 0.4),
            'firstperson_lefthand': _view([0, 315, 0], [0, 2, -4], 0.4),
        },
    }


def colour(suit):
    """The dye for the inventory icons: between the light and middle tones of the ramp most of the pieces are painted in. The
    leather texture it multiplies is pale, so this lands close to how the worn pieces read."""
    body, _, _ = palette(suit)
    _, light, mid, _ = tones(body)
    r, g, b = _mix(light, mid, 0.4)
    return (r << 16) | (g << 8) | b


def preview_sheet(suit):
    """The helmet sheet with the head filled in as the worn head shows it, for --preview."""
    px = suit.first.px.copy()
    px[0:16, 0:32] = np.array(head_texture(suit))[:, 0:32]
    return Image.fromarray(px, 'RGBA')


def write(suit, name):
    for folder in (HEAD_TEXTURES, HEAD_MODELS):
        os.makedirs(folder, exist_ok=True)
    head_texture(suit).save(os.path.join(HEAD_TEXTURES, name + '.png'), optimize=True)
    _json(os.path.join(HEAD_MODELS, name + '.json'), head_model(name))
    colours = {}
    if os.path.exists(COLOURS):
        with open(COLOURS, encoding='utf-8') as f:
            colours = json.load(f)
    colours[name] = '#%06X' % colour(suit)
    _json(COLOURS, dict(sorted(colours.items())))


def _json(path, data):
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent='\t')
        f.write('\n')
