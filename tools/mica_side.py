"""Builds M.I.C.A from the side: her side layers turned into the tiles of two sets, facing left and facing right.

Her side art lives in tools/mica_art/side/ (cut by .mica-handoff/tools/cut_side.py), with its measurements in side/rig.json. This
makes the frames her legs walk through, her skirt, her bust and her hair move through, and writes the fonts mica_left and
mica_right. The list of parts is written by mica.export(), which calls export() here.

    python tools/mica_side.py --sheet out.png   a sheet of her from the side to look at
    python tools/mica_side.py --gif out.gif     her walking in place
"""
import json
import os
import sys

import numpy as np
from PIL import Image

import mica as m

SIDE = os.path.join(m.ART, 'side')
ORDER = ('legs', 'top', 'bust', 'bottom', 'eyes', 'iris', 'hair_back', 'arm', 'shine', 'emote')
TINT = {'hair_back': 'hair', 'iris': 'eyes'}
SWINGS = ('side', 'swing_f', 'swing_b', 'swing_fh', 'swing_bh')
SHUT = ('closed', 'happy', 'lid')
SEEING = ('open', 'half', 'wide', 'wink')
USUAL = 0.94                # her usual skirt from the side, as a share of the length it was drawn at


def load(name):
    return m.load(name, 'side')


def drawn(name):
    return os.path.exists(os.path.join(SIDE, name + '.png'))


def rig():
    return json.load(open(os.path.join(SIDE, 'rig.json')))


def steps():
    """The pictures of her walk, in order."""
    n = 1
    while drawn('legs.thigh_highs.walk%d' % (n + 1)):
        n += 1
    return ['walk%d' % i for i in range(1, n + 1)] if drawn('legs.thigh_highs.walk1') else []


def bust_frames(top):
    """
    Her chest a little higher and lower than it rests. From the side only the front of her torso moves, and the top under it is
    cut to what every frame covers, so that no edge of her resting chest shows behind a raised one.
    """
    r = m.RIG
    high, low = float(r['shoulders']), float(r['waist'])
    start, peak, end = high + 0.10 * (low - high), high + 0.45 * (low - high), low - 8.0 * m.K
    solid = top[..., 3] > 0.5
    rows = solid.any(axis=1)
    front = np.where(rows, np.argmax(solid, axis=1), m.W).astype(np.float32)
    back = np.where(rows, m.W - 1 - np.argmax(solid[:, ::-1], axis=1), 0).astype(np.float32)
    middle = ((front + back) / 2.0)[:, None]
    ahead = m.smooth((middle - m.XS) / (14.0 * m.K))                  # how much of each pixel moves: all of it at her front
    weight = np.where(m.YS < peak, m.smooth((m.YS - start) / (peak - start)), m.smooth((end - m.YS) / (end - peak))) * ahead
    fade = np.clip((m.YS - start) / (4.0 * m.K), 0, 1) * np.clip((end - m.YS) / (4.0 * m.K), 0, 1) * m.smooth((middle + 24 * m.K - m.XS) / (8.0 * m.K))
    frames = {}
    for name, by in m.SOFT:
        frames[name] = m.sample(top, m.XS, m.YS - by * m.GIVE * m.PX * weight)
    core = fade > 0.999
    least = np.minimum.reduce([f[..., 3] for f in frames.values()])
    under = top.copy()
    under[..., 3] = np.where(core, np.minimum(top[..., 3], least), top[..., 3])
    return under, {name: m.within(f, fade) for name, f in frames.items()}


def parts():
    """Every part of her from the side, facing left, as layers: (part, form) to the picture."""
    side = rig()
    front = dict(m.RIG)
    m.RIG.clear()
    m.RIG.update(side)
    try:
        return side, build()
    finally:
        m.RIG.clear()
        m.RIG.update(front)


def build():
    r = m.RIG
    out = {}
    walk = steps()

    legs = {}
    for form in m.LEGS:
        legs[form] = load('legs.' + form)
        out[('legs', form)] = legs[form]
        for name in walk:
            out[('legs', form + '@' + name)] = load('legs.%s.%s' % (form, name))

    # The top of her legs is not kept in their tiles (see mica.band), so the shorts there come with her lifted skirt.
    cut = band_top('legs', m.shrink(legs['thigh_highs'], m.TILE)) * 2
    panel = m.within(legs['thigh_highs'], m.smooth((cut + 16 - m.YS) / 12.0))
    skirt = load('bottom.skirt')
    for form, picture in m.skirts(skirt, USUAL, r['short']):
        out[('bottom', form)] = picture
        frames = m.skirt_frames(picture, panel, behind=True)[0]
        frames.update(lifts(picture, panel))
        for name, frame in frames.items():
            out[('bottom', form + '@' + name)] = frame
    out[('bottom', 'shorts')] = load('bottom.shorts')

    for top in m.TOPS:
        body = load('top.' + top)
        under, frames = bust_frames(body)
        out[('top', top + '/side')] = under
        for name, picture in frames.items():
            out[('bust', top if name == 'rest' else top + '@' + name)] = picture
        for swing in SWINGS:
            if drawn('arm.' + swing):
                out[('arm', top + '/' + swing)] = arms(swing)

    shut = load('eyes.closed')
    for form in SHUT:
        out[('eyes', form)] = shut
    iris = load('iris')
    for form in SEEING:
        out[('iris', form)] = iris

    hair = load('hair.default')
    out[('hair_back', 'default')] = hair
    for name, picture in m.swung(hair, r['chin'], r['hair'][3], 10.0 * m.K, 7.0 * m.K, 4.0 * m.K, 4).items():
        out[('hair_back', 'default@' + name)] = picture
    out[('shine', 'default')] = load('shine.default')
    return out


# How far her skirt is lifted in each picture of it lifting: where its hem is, as a share of its length, and how much wider it is
# there. From the side a skirt turned level or inside out would be a thin line or a box, so it only flies up shorter and wider.
LIFTS = (('lift1', 0.78, 1.06), ('lift2', 0.60, 1.13), ('lift3', 0.45, 1.20), ('lift4', 0.33, 1.26), ('lift5', 0.24, 1.30))


def lifts(skirt, panel):
    """Her skirt with the air under it, from the side, over the shorts she has on under it."""
    out = {}
    for name, hem_at, wide in LIFTS:
        waist, cloth = m.lifted(skirt, hem_at, wide)
        out[name] = m.over(m.over(panel, waist), cloth)
    return out


ARMS = {}


def arms(swing):
    if swing not in ARMS:
        ARMS[swing] = load('arm.' + swing)
    return ARMS[swing]


def band_top(part, tile):
    return m.band(part, tile, m.TILE[1] // 120, 55, m.LIFTS)[0]


def flipped(tiles):
    """The same set facing right: every tile mirrored, and what swung to the left now swung to the right. Signs are not mirrored."""
    out = {}
    made = {}
    for (part, form), tile in tiles.items():
        if part == 'emote':
            out[(part, form)] = tile
            continue
        if id(tile) not in made:
            made[id(tile)] = tile.transpose(Image.FLIP_LEFT_RIGHT)
        out[(part, m.other_way(form))] = made[id(tile)]
    return out


def sets():
    """Both side sets as tiles: {'left': {(part, form): tile}, 'right': ...}, and the measurements."""
    side, layers = parts()
    left = m.tiles(layers)
    left.update(m.signs('emote', m.EMOTES, 2))
    return {'left': left, 'right': flipped(left)}, side


def check(name, tiles):
    """A set may hold 256 tiles, and a tile may paint 256 rows once banded."""
    unique = {id(t): (k, t) for k, t in tiles.items()}
    if len(unique) > 256:
        raise ValueError('%s has %d tiles: a set holds 256' % (name, len(unique)))
    for (part, form), tile in unique.values():
        box = tile.getbbox()
        if box is None:
            continue
        high, low = m.band(part, tile, m.TILE[1] // 120, 55, m.LIFTS)
        if box[1] < high and part != 'legs':
            print('%s: %s %s loses its top %d rows' % (name, part, form, high - box[1]))
    return len(unique)


def export(_m=None):
    """Writes the fonts mica_left and mica_right; returns their entries for mica_stage.json."""
    made, side = sets()
    out = {}
    for name, tiles in made.items():
        check(name, tiles)
        meta = m.write_set('mica_' + name, tiles, ORDER, m.TILE, 120, 55, m.LIFTS, banded=True)
        meta['tint'] = {part: TINT[part] for part in meta['order'] if part in TINT}
        meta['group'] = {part: ('lower' if part in ('legs', 'bottom') else 'upper') for part in meta['parts']}
        meta['stride'] = side['stride']
        meta['near_first'] = side['near_first']
        out[name] = meta
    return out


# ---------------------------------------------------------------- to look at

LILAC, PINK = (0xB9, 0x8C, 0xE0), (0xFF, 0x5F, 0xB0)
REST = {'legs': 'thigh_highs', 'bottom': 'skirt', 'top': 'blouse/side', 'bust': 'blouse', 'arm': 'blouse/side', 'iris': 'half', 'hair_back': 'default',
        'shine': 'default'}


def figure(tiles, forms, hair=LILAC, eyes=PINK, lift=None):
    """Her put together the way the game stacks her; lift moves her upper half down by so many tile pixels."""
    out = Image.new('RGBA', m.TILE, (0, 0, 0, 0))
    for part in ORDER:
        tile = tiles.get((part, forms.get(part, 'default')))
        if tile is None:
            continue
        if part in TINT:
            rgb = np.asarray(tile, np.float32)
            rgb[..., :3] *= np.array(hair if TINT[part] == 'hair' else eyes) / 255.0
            tile = Image.fromarray(rgb.round().astype(np.uint8), 'RGBA')
        dy = lift if lift and part not in ('legs', 'bottom') else 0
        out.alpha_composite(tile, (0, dy))
    return out


def sheet(path):
    made, side = sets()
    left, right = made['left'], made['right']
    walk = steps()
    looks = [
        (left, dict(REST)),
        (left, dict(REST, legs='tights', bottom='skirt_short', top='tucked/side', bust='tucked', arm='tucked/side'), (0x4A, 0x44, 0x58), (0xF0, 0x40, 0x6E)),
        (left, dict(REST, legs='socks', bottom='skirt_long', top='tube/side', bust='tube', arm='tube/side', emote='heart'), (0xE0, 0x8A, 0xA6), PINK),
        (left, dict(REST, legs='bare', bottom='shorts', eyes='closed', iris=None), (0xD8, 0xDC, 0xEC), (0x5A, 0xA8, 0xFF)),
        (left, dict(REST, legs='bare', bottom='skirt_short', top='tube/side', bust='tube@d2', arm='tube/swing_f'), (0x9F, 0xE0, 0xC4), (0xB0, 0x6A, 0xFF)),
        (right, dict(REST)),
        (right, dict(REST, legs='tights@walk2', bottom='skirt@l2', hair_back='default@l3', arm='blouse/swing_b'), (0xD8, 0x45, 0x4F), (0xFF, 0xD2, 0x4A)),
    ]
    rows = [[figure(t, f, *rest) for t, f, *rest in looks]]
    rows.append([figure(left, dict(REST, legs='thigh_highs@' + w)) for w in walk] + [figure(left, dict(REST, legs='bare@' + w, bottom='shorts')) for w in walk[:1]])
    rows.append([figure(left, dict(REST, legs='bare@' + w, bottom='skirt_short')) for w in walk] + [figure(left, dict(REST, legs='socks@walk1'))])
    rows.append([figure(left, dict(REST, legs='tights@' + w, bottom='skirt_short@r2', top='tube/side', bust='tube', arm='tube/side')) for w in walk])
    rows.append([figure(left, dict(REST, legs='bare', bottom='skirt@lift%d' % i)) for i in range(1, 6)] +
                [figure(left, dict(REST, bottom='skirt_short@lift3', legs='bare@walk2')), figure(left, dict(REST, bottom='skirt_long@lift4'))])
    rows.append([figure(left, dict(REST, arm='blouse/' + s)) for s in SWINGS if ('arm', 'blouse/' + s) in left] +
                [figure(left, dict(REST, bust='blouse@' + b)) for b in ('up', 'd2')])
    rows.append([figure(right, dict(REST, legs='thigh_highs@' + w, arm='blouse/swing_f')) for w in walk] + [figure(right, dict(REST, eyes='closed', iris=None, legs='bare'))])
    wide = max(len(r) for r in rows)
    out = Image.new('RGBA', (wide * 250 + 10, len(rows) * 490 + 10), (36, 38, 48, 255))
    for j, row in enumerate(rows):
        for i, pic in enumerate(row):
            out.alpha_composite(pic, (10 + i * 250, 10 + j * 490))
    out.convert('RGB').save(path)
    print('wrote', path, '- stride', side['stride'], 'near_first', side['near_first'])


def gif(path, fps=20, cycle=1.2):
    """Her walking in place, her hair and skirt trailing a little behind her."""
    made, side = sets()
    left = made['left']
    walk = steps()
    count = int(round(fps * cycle))
    n = len(walk)
    # her near arm swings back while her near leg is forward, and comes forward with her far leg
    if n == 6 and ('arm', 'blouse/swing_fh') in left:
        arm = ('swing_b', 'swing_bh', 'swing_fh', 'swing_f', 'swing_fh', 'swing_bh')
    else:
        arm = ('swing_b', 'side', 'swing_f', 'side') if n == 4 else ('swing_b', 'side', 'side', 'swing_f', 'side', 'side')
    frames = []
    for i in range(count):
        k = int(i * n / count)
        contact = k % (n // 2) == 0
        swing = arm[k]
        sway = 1 + (i * 4 // count) % 2
        forms = dict(REST, legs='thigh_highs@' + walk[k], hair_back='default@r%d' % (sway + 1), bottom='skirt@r%d' % sway, arm='blouse/' + swing)
        pic = figure(left, forms, lift=2 if contact else 0)
        back = Image.new('RGBA', m.TILE, (52, 56, 70, 255))
        back.alpha_composite(pic)
        frames.append(back.convert('P', palette=Image.ADAPTIVE, colors=255))
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, disposal=2)
    print('wrote', path, len(frames), 'pictures')


if __name__ == '__main__':
    if len(sys.argv) >= 3 and sys.argv[1] == '--sheet':
        sheet(sys.argv[2])
    elif len(sys.argv) >= 3 and sys.argv[1] == '--gif':
        gif(sys.argv[2])
    else:
        print(__doc__)
