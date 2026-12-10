"""What every armour set gets after its spec has painted it, so the whole wardrobe reads as one family.

cover(suit)       fills the cut-away parts of the chestplate, leggings and boots with a quilted under-layer in the set's own
                  darkest tones, so the pieces keep the vanilla outline: full torso, sleeves to the wrist, legs to the boot top.
head(suit)        the helmet as a head, like a skull worn on the head: the head and hat faces of the sheet on two cubes, the
                  openings filled with shadow and the eyes lit in the set's brightest colour.
icons(suit)       flat 16x16 inventory icons of the chestplate, leggings and boots in the vanilla silhouette, shaded from the
                  set's colours.
write(suit, name) saves the head texture and model and the three icons where the pack looks for them.
"""

import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'civilcraft')
HEAD_TEXTURES = os.path.join(ASSETS, 'textures', 'item', 'head')
HEAD_MODELS = os.path.join(ASSETS, 'models', 'item', 'head')
ICON_TEXTURES = os.path.join(ASSETS, 'textures', 'item', 'armor')
ICON_MODELS = os.path.join(ASSETS, 'models', 'item', 'armor')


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
COVER = (('body', 'rflbt', (0, 12)), ('arm', 'rflbt', (0, 10)), ('waist', 'rflb', (7, 12)), ('leg', 'rflb', (0, 10)),
         ('foot', 'rflbu', (7, 12)))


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


# The flat icons. B is the body colour, S and T trim (shoulders, cuffs, belt, boot tops), G the accent.
ICONS = {
    'chestplate': [
        '................',
        '..SSSS....SSSS..',
        '.SSSSSB..BSSSSS.',
        'SSSSSSBBBBSSSSSS',
        'SSSSBBBBBBBBSSSS',
        'SSS.BBBBBBBB.SSS',
        'SSS.BBBGGBBB.SSS',
        'SSS.BBBGGBBB.SSS',
        'SSS.BBBBBBBB.SSS',
        'SSS.BBBBBBBB.SSS',
        '....BBBBBBBB....',
        '....BBBBBBBB....',
        '....TTTTTTTT....',
        '....TTTTTTTT....',
        '................',
        '................',
    ],
    'leggings': [
        '................',
        '..BBBBBBBBBBBB..',
        '..TTTTTGGTTTTT..',
        '..BBBBBBBBBBBB..',
        '..BBBBBBBBBBBB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BSSSB..BSSSB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BTTTB..BTTTB..',
        '..BBBBB..BBBBB..',
        '................',
    ],
    'boots': [
        '................',
        '................',
        '................',
        '................',
        '..BBBBB..BBBBB..',
        '..BSSSB..BSSSB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '..BBBBB..BBBBB..',
        '.BBBBBB.BBBBBB..',
        '.BBBBBB.BBBBBB..',
        '.BTTTTB.BTTTTB..',
        '.BBBBBB.BBBBBB..',
        '................',
        '................',
        '................',
    ],
}


def icon(suit, piece):
    rows = ICONS[piece]
    body, trim, accent = palette(suit)
    ramps = {'B': tones(body), 'S': tones(trim), 'T': tones(trim)}
    outline = _mul(tones(body)[3], 0.45)
    inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and rows[y][x] != '.'
    edge = lambda x, y: inside(x, y) and any(not inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
    px = np.zeros((16, 16, 4), dtype=np.uint8)
    for y in range(16):
        for x in range(16):
            ch = rows[y][x]
            if ch == '.':
                continue
            if edge(x, y):
                colour = outline
            elif ch == 'G':
                first = rows[y][x - 1] != 'G' and rows[y - 1][x] != 'G'
                last = rows[y][x + 1] != 'G' and rows[y + 1][x] != 'G'
                colour = _mix(accent, (255, 255, 255), 0.35) if first else _mul(accent, 0.7) if last else accent
            else:
                hi, light, mid, dark = ramps[ch]
                up, left = edge(x, y - 1) or not inside(x, y - 1), edge(x - 1, y) or not inside(x - 1, y)
                down, right = edge(x, y + 1) or not inside(x, y + 1), edge(x + 1, y) or not inside(x + 1, y)
                if up and left:
                    colour = hi
                elif up or left:
                    colour = light
                elif down or right:
                    colour = dark
                elif ch == 'B' and rows[y - 1][x] in 'ST':
                    colour = dark                     # the shadow under a trim
                elif ch == 'B' and (x + y) % 7 == 0 and y < 10:
                    colour = light                    # one diagonal shine across the plate
                else:
                    colour = mid
            px[y, x] = tuple(colour) + (255,)
    return Image.fromarray(px, 'RGBA')


def preview_sheet(suit):
    """The helmet sheet with the head filled in as the worn head shows it, for --preview."""
    px = suit.first.px.copy()
    px[0:16, 0:32] = np.array(head_texture(suit))[:, 0:32]
    return Image.fromarray(px, 'RGBA')


def write(suit, name):
    for folder in (HEAD_TEXTURES, HEAD_MODELS, ICON_TEXTURES, ICON_MODELS):
        os.makedirs(folder, exist_ok=True)
    head_texture(suit).save(os.path.join(HEAD_TEXTURES, name + '.png'), optimize=True)
    _json(os.path.join(HEAD_MODELS, name + '.json'), head_model(name))
    for piece in ICONS:
        icon(suit, piece).save(os.path.join(ICON_TEXTURES, name + '_' + piece + '.png'), optimize=True)
        _json(os.path.join(ICON_MODELS, name + '_' + piece + '.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'civilcraft:item/armor/' + name + '_' + piece}})


def _json(path, data):
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent='\t')
        f.write('\n')
