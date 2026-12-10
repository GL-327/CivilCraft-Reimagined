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
ORDER = ('legs', 'top', 'under', 'bust', 'bottom', 'eyes', 'iris', 'hair_back', 'arm', 'shine', 'emote')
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
    skirt = load('bottom.skirt')
    lengths = m.skirts(skirt, USUAL, r['short'], load('legs.bare'))
    hidden = m.hidden_hem([picture for _, picture in lengths], behind=True)
    for name in [''] + walk:
        pictures = briefs({form: load('legs.' + form + ('.' + name if name else '')) for form in m.LEGS}, hidden)
        for form in m.LEGS:
            out[('legs', form + ('@' + name if name else ''))] = pictures[form]
            if not name:
                legs[form] = pictures[form]

    # The top of her legs is not kept in their tiles (see mica.band), so with her skirt lifted what she wears there is a part of
    # its own (under): her briefs, or her tights over them.
    cut = band_top('legs', m.shrink(legs['thigh_highs'], m.TILE)) * 2
    for form, worn in (('briefs', 'bare'), ('tights', 'tights')):
        out[('under', form)] = m.within(legs[worn], m.smooth((cut + 16 - m.YS) / 12.0))
    for form, picture in lengths:
        out[('bottom', form)] = picture
        frames = m.skirt_frames(picture, behind=True)[0]
        frames.update(lifts(picture))
        for name, frame in frames.items():
            out[('bottom', form + '@' + name)] = frame
    out[('bottom', 'shorts')] = load('bottom.shorts')
    out[('bottom', 'pleated')] = load('bottom.pleated')
    for extra in ('pants', 'jeans'):
        out[('bottom', extra)] = load('bottom.' + extra)
        for w in walk:
            if drawn('bottom.' + extra + '.' + w):
                out[('bottom', extra + '@' + w)] = load('bottom.' + extra + '.' + w)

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


INK = np.array([0.30, 0.17, 0.15])


def eroded(mask, n):
    for _ in range(n):
        mask = mask & np.roll(mask, 1, 0) & np.roll(mask, -1, 0) & np.roll(mask, 1, 1) & np.roll(mask, -1, 1)
    return mask


def briefs(pictures, hidden):
    """
    One picture of her legs in every legwear, with the briefs she has on under a skirt where the drawing has shorts. They are the
    shorts' shape at her waist and over her seat; towards her front the leg opening rises to her hip, and below it her thigh
    carries on up as it is below. Her tights go over them: there they are the tights, up to her waist.
    """
    bare = pictures['bare']
    lum = m.luma_of(bare[..., :3])
    solid = bare[..., 3] > 0.5
    deepest = int(m.RIG['shorts'][1]) + 8
    top = np.full(m.W, -1)
    end = np.full(m.W, -1)
    for x in np.nonzero(solid[:deepest].any(axis=0))[0]:
        y = first = int(np.argmax(solid[:, x]))
        last = y - 1
        while y < deepest and y - last <= 4 and bare[y, x, 3] > 0.02:       # a glint of light in the cloth does not end it
            if lum[y, x] < 0.5 or bare[y, x, 3] < 0.9:
                last = y
            y += 1
        if last + 1 > first + 3:
            top[x], end[x] = first, last + 1
    # the columns of the shorts: from the middle of her waist out to either side, as long as their top runs on unbroken
    high = np.nonzero((top >= 0) & (top < m.RIG['shorts'][0] + 30))[0]
    front = back = int(np.median(high))
    while front > 0 and top[front - 1] >= 0 and abs(top[front - 1] - top[front]) <= 8:
        front -= 1
    while back < m.W - 1 and top[back + 1] >= 0 and abs(top[back + 1] - top[back]) <= 8:
        back += 1
    for _ in range(4):                                      # and the line round their edge, where the top of a column jumps
        front -= 1 if front > 0 and top[front - 1] >= 0 else 0
        back += 1 if back < m.W - 1 and top[back + 1] >= 0 else 0
    # just in front of them, the leg of the shorts round her far thigh: there she is all thigh
    ahead = np.array([front - 30 <= x < front and top[x] >= 0 for x in range(m.W)])
    main = (np.arange(m.W) >= front) & (np.arange(m.W) <= back)
    top[~(main | ahead)] = end[~(main | ahead)] = -1
    cols = np.arange(front, back + 1)
    end = np.array([np.median(end[max(front, x - 4):min(back, x + 4) + 1]) if main[x] else end[x] for x in range(m.W)], np.float32)
    end[cols] = np.convolve(np.pad(end[cols], 2, mode='edge'), np.ones(5) / 5, mode='valid')
    # at the very front of them the cloth meets the edge of her and its dark ends early: it reaches as low as next to it
    end[front:front + 12] = np.maximum(end[front:front + 12], np.median(end[front + 12:front + 24]))
    middle = front + 0.62 * (back - front)
    hip = float(np.median(top[cols])) + 0.42 * (float(np.median(end[cols])) - float(np.median(top[cols])))
    rise = m.smooth((middle - np.arange(m.W)) / (middle - front))
    opening = np.where(ahead, top - 7, end - 3 - (end - 3 - hip) * rise)
    # no lower than every skirt hides as it hangs and swings, by raising the opening a few pixels at most: further up the seat
    # would have to give way to her thigh, which is not there behind it
    opening = np.maximum(np.minimum(opening, hidden), opening - 8)[None, :]
    near = cols[cols < front + 0.7 * (back - front)]
    waist = np.polyval(np.polyfit(near, top[near], 1), np.arange(m.W))[None, :]       # the top of them, under her top
    there = (top >= 0)[None, :] & (m.YS >= top[None, :] - 6) & (bare[..., 3] > 0.01)
    worn = there & (m.YS < opening)                         # the briefs
    filled = worn & solid
    seat = np.where(filled.any(axis=1), m.W - 1 - np.argmax(filled[:, ::-1], axis=1), 0)[:, None]      # her back, row by row
    outline = worn & ~eroded(filled, 2)
    skin = (top >= 0)[None, :] & (m.YS >= opening) & (m.YS < end[None, :] + 16)           # her thigh where the shorts were
    keep = np.clip((m.YS - end[None, :] - 10) / 6.0, 0, 1)[..., None]

    def carried(pic):
        """Her thigh below the shorts, each column the average of a few rows, softened across where it is skin."""
        rows = [np.clip(end.astype(int) + k, 0, m.H - 1) for k in range(10, 19)]
        at = np.arange(m.W)
        pm = np.mean([np.concatenate([pic[r, at, :3] * pic[r, at, 3:], pic[r, at, 3:]], axis=1) for r in rows], axis=0)
        flat = (m.luma_of(pm[:, :3] / np.maximum(pm[:, 3:], 1e-3)) > 0.4) & (pm[:, 3] > 0.95)
        soft = pm.copy()
        for x in np.nonzero(flat)[0]:
            near = [i for i in range(x - 3, x + 4) if 0 <= i < m.W and flat[i]]
            soft[x] = pm[near].mean(axis=0)
        soft[:, :3] /= np.maximum(soft[:, 3:], 1e-3)
        return soft[None, :, :]

    def drawn(leg_line):
        out = np.zeros((m.H, m.W, 3), np.float32)
        out[:] = m.BRIEFS
        out += (m.BRIEFS_SHADE - m.BRIEFS) * (filled & (m.XS > seat - 0.20 * (back - front)))[..., None]
        rim = filled & ~eroded(filled, 3) & (m.YS > waist + 2)
        line = outline.copy()
        if not leg_line:                                    # under tights only her outline is a line, and the band at her waist
            rim &= ~eroded(solid, 3)
            line &= ~eroded(solid, 2)
        out += (m.BRIEFS_SHADE - out) * rim[..., None]
        band = filled & ~outline & (np.abs(m.YS - waist - 13 * m.K) < 0.8)
        return np.where((line | band)[..., None], INK, out)

    # the ragged hem of the shorts made a smooth edge
    hem = worn & (m.YS > end[None, :] - 10)
    n = 7
    pad = np.pad(solid.astype(np.float32), n // 2)
    sums = np.cumsum(np.cumsum(pad, axis=0), axis=1)
    sums = np.pad(sums, ((1, 0), (1, 0)))
    blurred = (sums[n:, n:] - sums[:-n, n:] - sums[n:, :-n] + sums[:-n, :-n]) / (n * n)
    worn &= ~hem | (blurred > 0.5)
    filled = worn & solid
    outline = worn & ~eroded(filled, 2)

    out = {}
    for form, pic in pictures.items():
        pic = pic.copy()
        pic = np.where(skin[..., None], pic * keep + carried(pic) * (1 - keep), pic)
        pic[..., 3] = np.where(hem & ~worn, 0, pic[..., 3])
        rim = skin & (keep[..., 0] < 1) & (pic[..., 3] > 0.3) & ~eroded(pic[..., 3] > 0.5, 2)       # her outline down her thigh
        pic[..., :3] = np.where(rim[..., None], INK, pic[..., :3])
        if form in ('tights', 'leggings'):
            # the tights/leggings colour for each shade of her bare leg, read off this picture below the shorts
            legs = (pic[..., 3] > 0.9) & (bare[..., 3] > 0.9) & (m.YS > end.max() + 16) & (m.YS < end.max() + 160)
            light = lum[legs]
            order = np.argsort(light)
            steps = np.linspace(0, len(order) - 1, 24).astype(int)
            table = [np.median(pic[legs][order[max(0, i - 40):i + 40], :3], axis=0) for i in steps]
            keys = light[order[steps]]
            thigh_y = float(np.median(light))
            shade = m.luma_of(drawn(False)) * thigh_y / float(m.luma_of(m.BRIEFS))
            dyed = np.stack([np.interp(shade, keys, [t[c] for t in table]) for c in range(3)], axis=-1)
            # just above where the leg opening would be, eased into the tights carried up her thigh, so no edge shows there
            ease = (m.smooth((m.YS - opening + 10) / 10.0) * (m.XS < middle) * ~(solid & ~eroded(solid, 2)))[..., None]
            dyed = dyed * (1 - ease) + carried(pictures[form])[..., :3] * ease
            pic[..., :3] = np.where(worn[..., None], dyed, pic[..., :3])
        else:
            pic[..., :3] = np.where(worn[..., None], drawn(True), pic[..., :3])
        out[form] = pic
    return out


# How far her skirt is lifted in each picture of it lifting: where its hem is, as a share of its length, and how much wider it is
# there. From the side a skirt turned level or inside out would be a thin line or a box, so it only flies up shorter and wider.
LIFTS = (('lift1', 0.78, 1.06), ('lift2', 0.60, 1.13), ('lift3', 0.45, 1.20), ('lift4', 0.33, 1.26), ('lift5', 0.24, 1.30))


def lifts(skirt):
    """Her skirt with the air under it, from the side, over the briefs she has on under it."""
    out = {}
    for name, hem_at, wide in LIFTS:
        waist, cloth = m.lifted(skirt, hem_at, wide)
        out[name] = m.over(waist, cloth)
    return out


ARMS = {}


def arms(swing):
    if swing not in ARMS:
        ARMS[swing] = load('arm.' + swing)
    return ARMS[swing]


def band_top(part, tile):
    return m.band(part, tile, m.TILE[1] / m.GUI_TALL, m.GUI_ASCENT, m.LIFTS)[0]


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


def sets(size=m.TILE):
    """Both side sets as tiles: {'left': {(part, form): tile}, 'right': ...}, and the measurements."""
    side, layers = parts()
    times = 2 * size[1] // m.TILE[1]
    left = m.tiles(layers, size)
    left.update(m.signs('emote', m.EMOTES, times))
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
        high, low = m.band(part, tile, m.TILE[1] / m.GUI_TALL, m.GUI_ASCENT, m.LIFTS)
        if box[1] < high and part != 'legs':
            print('%s: %s %s loses its top %d rows' % (name, part, form, high - box[1]))
    return len(unique)


def export(_m=None):
    """Writes the fonts mica_left and mica_right at full HD resolution; returns their entries for mica_stage.json."""
    made, side = sets((m.W, m.H))
    out = {}
    for name, tiles in made.items():
        meta = m.write_pieces('mica_' + name, tiles, ORDER)
        meta['tint'] = {part: TINT[part] for part in meta['order'] if part in TINT}
        meta['group'] = {part: ('lower' if part in ('legs', 'under', 'bottom') else 'upper') for part in meta['parts']}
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
        dy = lift if lift and part not in ('legs', 'under', 'bottom') else 0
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
