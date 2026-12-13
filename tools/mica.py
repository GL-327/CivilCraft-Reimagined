"""Builds M.I.C.A's pictures for the game from her drawn layers.

Her art lives in tools/mica_art/ as one picture per layer, twice the size of a tile, with the measurements of her figure in
rig.json. This turns those layers into the tiles of her paper doll: it makes the frames her hair, her bust and her skirt move
through, her other eyes and mouths, her face for the sidebar, her lying asleep and her from behind, and writes the fonts, the
sheets and the list of parts the mod reads.

A tile of her standing is 240 by 480, four pixels to one of the GUI. A glyph can be no taller than 256, so each tile is stored as
the band of rows it paints, and its font places the band where it belongs.

    python tools/mica.py --export          write the game's files under src/main/resources
    python tools/mica.py --sheet out.png   a sheet of her to look at
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ART = os.path.join(HERE, 'mica_art')
ROOT = os.path.join(HERE, '..', 'src', 'main', 'resources')
W, H = 480, 960             # a layer
K = W / 360.0               # the measures below were taken on a layer 360 wide
PX = W / 120.0              # layer pixels to half a pixel of the GUI
XC = W / 2.0
TILE = (240, 480)
SMALL = (120, 240)
# A tile is shown this many GUI pixels tall at her normal size, starting this far above the line of text so that her feet stay on
# the bottom edge of the screen. Its texture is 240 by 480: the game's font atlas holds no glyph wider or taller than 256.
GUI_TALL = 120
GUI_ASCENT = 55
# The smaller sizes a player may pick for her, in percent: the same pictures in fonts of their own.
SMALLER = (75, 50)

ARMS = ('side', 'clasp', 'hips', 'chest', 'cheek', 'think', 'wave', 'wave2', 'cheer', 'cheer2', 'stretch', 'yawn', 'rain', 'cold', 'heat', 'heat2', 'guard')
TOPS = ('sweater', 'hoodie', 'jacket', 'turtleneck', 'cardigan', 'blouse', 'tucked', 'tube')
MODEST_TOPS = ('sweater', 'hoodie', 'jacket', 'turtleneck', 'cardigan')
LEGS = ('tights', 'leggings', 'boots', 'socks', 'thigh_highs', 'bare')
BOTTOMS = ('pants', 'jeans', 'pleated', 'skirt_long', 'skirt', 'skirt_short', 'shorts')
SEEING = ('half', 'open', 'wide', 'wink', 'lid')
GLANCING = ('half', 'open')
MOUTHS = ('smug', 'smile', 'open', 'small', 'o', 'pout', 'flat', 'wavy', 'grin', 'ah', 'ee')
BROWS = ('neutral', 'worried', 'raised', 'stern')
EMOTES = ('heart', 'sweat', 'exclaim', 'question', 'dots', 'battery', 'note')

ORDER = ('hair_back', 'legs', 'top', 'under', 'bottom', 'bust', 'arm', 'flare', 'head', 'eyes', 'iris', 'mouth', 'hair_front', 'brows', 'shine', 'glint', 'hand',
         'emote')
TINT = {'hair_back': 'hair', 'hair_front': 'hair', 'brows': 'hair', 'iris': 'eyes'}
GROUP = {'legs': 'lower', 'under': 'lower', 'bottom': 'lower', 'rear': 'lower', 'flare': 'lower', 'top': 'upper', 'bust': 'upper', 'arm': 'upper', 'hand': 'upper', 'emote': 'upper'}
FACE_ORDER = ('hair_back', 'top', 'arm', 'head', 'eyes', 'iris', 'mouth', 'hair_front', 'brows', 'shine', 'glint')
BEHIND_ORDER = ('legs', 'top', 'under', 'bottom', 'rear', 'hand', 'hair_back', 'shine', 'emote')
LYING_ORDER = ('shadow',) + ORDER

RIG = {}
YS, XS = np.mgrid[0:H, 0:W].astype(np.float32)


# ---------------------------------------------------------------- pictures

def load(name, folder='front'):
    return np.asarray(Image.open(os.path.join(ART, folder, name + '.png')).convert('RGBA'), np.float32) / 255.0


def drawn(name):
    return os.path.exists(os.path.join(ART, 'front', name + '.png'))


def blank():
    return np.zeros((H, W, 4), np.float32)


def smooth(t):
    t = np.clip(t, 0.0, 1.0)
    return t * t * (3 - 2 * t)


def sample(img, sx, sy):
    """The picture redrawn with each pixel taken from (sx, sy) of the old one."""
    sx = np.broadcast_to(sx, (H, W))
    sy = np.broadcast_to(sy, (H, W))
    x0 = np.floor(sx).astype(int)
    y0 = np.floor(sy).astype(int)
    fx = (sx - x0)[..., None]
    fy = (sy - y0)[..., None]
    pm = img.copy()
    pm[..., :3] *= pm[..., 3:]
    pad = np.pad(pm, ((1, 2), (1, 2), (0, 0)))
    x0 = np.clip(x0 + 1, 0, W + 1)
    y0 = np.clip(y0 + 1, 0, H + 1)
    out = (pad[y0, x0] * (1 - fx) + pad[y0, x0 + 1] * fx) * (1 - fy) + (pad[y0 + 1, x0] * (1 - fx) + pad[y0 + 1, x0 + 1] * fx) * fy
    out[..., :3] = np.where(out[..., 3:] > 0.003, out[..., :3] / np.maximum(out[..., 3:], 0.003), 0)
    return out.astype(np.float32)


def moved(img, dx=0.0, dy=0.0):
    """The picture with its pixels carried by dx and dy, which may differ from pixel to pixel."""
    return sample(img, XS - dx, YS - dy)


def over(below, above):
    al = above[..., 3:]
    out = np.empty_like(below)
    out[..., 3:] = al + below[..., 3:] * (1 - al)
    out[..., :3] = np.where(out[..., 3:] > 0, (above[..., :3] * al + below[..., :3] * below[..., 3:] * (1 - al)) / np.maximum(out[..., 3:], 1e-4), 0)
    return out


def within(img, mask):
    out = img.copy()
    out[..., 3] = out[..., 3] * mask
    return out


def mirror(img):
    return img[:, ::-1].copy()


def shrink(img, size, box=None):
    """A layer at the size of a tile."""
    pm = img.copy()
    pm[..., :3] *= pm[..., 3:]
    pic = Image.fromarray((np.clip(pm, 0, 1) * 255).round().astype(np.uint8), 'RGBA')
    pic = pic.resize(size, Image.LANCZOS, box=box)
    out = np.asarray(pic, np.float32) / 255.0
    out[..., :3] = np.where(out[..., 3:] > 0.004, out[..., :3] / np.maximum(out[..., 3:], 0.004), 0)
    out[..., 3] = np.where(out[..., 3] < 0.04, 0, out[..., 3])
    return Image.fromarray((np.clip(out, 0, 1) * 255).round().astype(np.uint8), 'RGBA')


def inked(draw_it, colour, fill=None):
    """A mark drawn smooth: draw_it gets two pens three times the size, one for the line and one for what the line holds."""
    big = Image.new('L', (W * 3, H * 3), 0)
    inside = Image.new('L', (W * 3, H * 3), 0)
    draw_it(ImageDraw.Draw(big), ImageDraw.Draw(inside))
    out = blank()
    if fill is not None:
        out[..., :3] = fill
        out[..., 3] = np.asarray(inside.resize((W, H), Image.LANCZOS), np.float32) / 255.0
    line = blank()
    line[..., :3] = colour
    line[..., 3] = np.asarray(big.resize((W, H), Image.LANCZOS), np.float32) / 255.0
    return over(out, line)


def curve(points, n=24):
    """A smooth line through three points, for the pens of inked()."""
    (x0, y0), (x1, y1), (x2, y2) = points
    cx, cy = 2 * x1 - (x0 + x2) / 2, 2 * y1 - (y0 + y2) / 2
    out = []
    for i in range(n + 1):
        t = i / n
        out.append((((1 - t) ** 2 * x0 + 2 * t * (1 - t) * cx + t * t * x2) * 3, ((1 - t) ** 2 * y0 + 2 * t * (1 - t) * cy + t * t * y2) * 3))
    return out


def stroke(points, width, colour):
    return inked(lambda pen, _: pen.line(points, fill=255, width=max(2, int(round(width * 3))), joint='curve'), colour)


# ---------------------------------------------------------------- what moves

def swung(layer, top, bottom, sway, lift, drop, steps):
    """Her hair or her skirt swung to each side in steps, lifted and dropped. It hangs from top and moves most at its end."""
    t = np.clip((YS - top) / max(1.0, bottom - top), 0, 1.2) ** 1.5
    out = {}
    for n in range(1, steps + 1):
        out['l%d' % n] = moved(layer, dx=-sway * n / steps * t)
        out['r%d' % n] = moved(layer, dx=sway * n / steps * t)
    out['uph'] = moved(layer, dy=-lift * 0.5 * t)
    out['up'] = moved(layer, dy=-lift * t)
    if drop:
        out['downh'] = moved(layer, dy=drop * 0.5 * t)
        out['down'] = moved(layer, dy=drop * t)
    return out


SOFT = (('rest', 0), ('uph', -0.5), ('up', -1), ('d0h', 0.5), ('d1', 1), ('d1h', 1.5), ('d2', 2))
GIVE = 1.35                 # how far her soft parts move for each step of their frames, in half pixels of the GUI


def soft_frames(layer, top, peak, low, spread=0.0):
    """
    A soft part of her a little higher and lower than it rests: only the stretch of the layer that moves, fading out at both ends
    so that it lies on the layer below without a seam. Going down it also widens a touch, the way weight does.
    """
    weight = np.where(YS < peak, smooth((YS - top) / (peak - top)), smooth((low - YS) / (low - peak)))
    fade = np.clip((YS - top) / (4.0 * K), 0, 1) * np.clip((low - YS) / (4.0 * K), 0, 1)
    out = {}
    for name, by in SOFT:
        wide = 1 + spread * max(by, 0) * weight
        out[name] = within(sample(layer, XC + (XS - XC) / wide, YS - by * GIVE * PX * weight), fade)
    return out


def bust_frames(layer):
    top, low = RIG['shoulders'], RIG['waist']
    return soft_frames(layer, top + 0.30 * (low - top), top + 0.62 * (low - top), low - 2.0 * K, 0.006)


def rear_frames(layer):
    """The seat of what she wears below, as it is seen from behind."""
    top = RIG['skirt_top']
    return soft_frames(layer, top + 14 * K, top + 74 * K, top + 126 * K, 0.004)


# How far her skirt is lifted in each picture of it lifting: where its hem is, as a share of its length below her waist (above
# it once the number is less than nothing), and how much wider it is there.
SKIRT_LIFTS = (('lift1', 0.74, 1.07), ('lift2', 0.46, 1.15), ('lift3', 0.16, 1.22), ('lift4', -0.26, 1.20), ('lift5', -0.62, 1.12))


def lifted(layer, hem_at, wide):
    """
    Her skirt with the air under it. Its waistband stays where it is and the cloth below hangs shorter and wider, lies out flat,
    and at the last stands up from her waist with its inside showing, darker than its outside.
    """
    top = float(RIG['skirt_top'])
    band = top + 9.0 * K
    ys, _ = np.nonzero(layer[..., 3] > 0.5)
    length = float(ys.max()) - band
    if hem_at > 0:
        along = (YS - band) / (hem_at * length)
        here = YS >= band
    else:
        along = (top - YS) / (-hem_at * length)
        here = YS < top
    along = np.where(here, along, -1.0)
    spread = 1 + (wide - 1) * np.clip(along, 0, 1) ** 0.8
    cloth = sample(layer, XC + (XS - XC) / spread, band + np.clip(along, 0, 1.2) * length)
    cloth[..., 3] *= (along >= 0) & (along <= 1.02)
    if hem_at < 0.3:
        dim = 0.80 if hem_at < 0 else 0.92
        dark = (cloth[..., :3].max(axis=2) < 0.5)[..., None]
        cloth[..., :3] = np.where(dark, cloth[..., :3] * dim, cloth[..., :3])
    waist = within(layer, (YS < band + 1.0).astype(np.float32))
    return waist, cloth


def skirt_frames(layer, behind=False):
    """
    Every picture of her skirt moving: swung to each side, lifted a little, and lifted all the way in five steps. From the front
    the cloth that stands up from her waist is in front of her, so it is a layer of its own (flare) over her top and arms.
    """
    ys, _ = np.nonzero(layer[..., 3] > 0.5)
    frames = swung(layer, RIG['skirt_top'], float(ys.max()), 6.0 * K, 6.0 * K, 3.0 * K, 3)
    for name in ('uph', 'up'):
        frames[name] = moved(frames[name], dx=(XS - XC) * (0.03 if name == 'up' else 0.015) * np.clip((YS - RIG['skirt_top']) / 100.0 / K, 0, 1.2))
    flares = {}
    for name, hem_at, wide in SKIRT_LIFTS:
        waist, cloth = lifted(layer, hem_at, wide)
        if hem_at < 0 and not behind:
            frames[name], flares[name] = waist, cloth
        else:
            frames[name] = over(waist, cloth) if hem_at > 0 else over(cloth, waist)
    return frames, flares


def level_hem(shorts):
    """Her shorts from behind end in one line: the front ones turned round still have the notch between her legs in them."""
    out = shorts.copy()
    has = out[..., 3] > 0.5
    low = np.where(has.any(axis=0), H - 1 - np.argmax(has[::-1], axis=0), 0)
    left, right = int(XC - 18 * K), int(XC + 18 * K)
    cloth = np.median(out[has & (out[..., :3].max(axis=2) < 0.3)][:, :3], axis=0)
    for x in range(left, right + 1):
        y = int(round(low[left] + (low[right] - low[left]) * (x - left) / float(right - left)))
        out[y + 1:, x] = 0
        gap = np.arange(max(int(RIG['shorts'][0]), y - int(40 * K)), y + 1)
        thin = out[gap, x, 3] < 0.99
        out[gap[thin], x, :3] = cloth
        out[gap[thin], x, 3] = 1.0
        light = out[gap, x, :3].max(axis=1) > 0.45          # skin that came along between the legs of the front ones
        out[gap[light], x, :3] = cloth
    return out


BRIEFS = np.array([0.97, 0.96, 0.98])          # the plain white briefs she has on under a skirt
BRIEFS_SHADE = np.array([0.80, 0.82, 0.89])


SHOWN = 448                 # the tiles of her legs keep no rows above this (see band()): higher up her top or her skirt is over them


def hidden_hem(skirts, behind=False):
    """
    How low, column by column, something on her legs may come and still be hidden under every skirt as it hangs and swings, with
    room for her legs moving down as she lands.
    """
    cover = np.ones((H, W), bool)
    for skirt in skirts:
        frames = skirt_frames(skirt, behind)[0]
        frames['rest'] = skirt
        for name, frame in frames.items():
            if not name.startswith('lift'):
                cover &= frame[..., 3] > 0.5
    for _ in range(2):
        cover &= np.roll(cover, 1, 0) & np.roll(cover, -1, 0) & np.roll(cover, 1, 1) & np.roll(cover, -1, 1)
    bare = ~cover & (YS >= SHOWN)
    return np.where(bare.any(axis=0), np.argmax(bare, axis=0), H).astype(np.float32) - 1.5 * PX


def fitted(top, legs):
    """Her top with what it carries on down under her clothes kept within her hips: none of it may stick out beside her briefs."""
    out = top.copy()
    out[..., 3] = np.where(YS >= hips(legs), np.minimum(top[..., 3], filled(legs)), top[..., 3])
    return out


def filled(legs):
    """Her legs as a shape: each row filled in from her outline on one side to her outline on the other."""
    solid = legs[..., 3] > 0.5
    rows = solid.any(axis=1)[:, None]
    left = np.argmax(solid, axis=1)[:, None]
    right = (W - 1 - np.argmax(solid[:, ::-1], axis=1))[:, None]
    return np.where(rows & (XS > left) & (XS < right), 1.0, legs[..., 3]).astype(np.float32)


def hips(legs):
    """The first row of the layer of her legs that is her hips right across."""
    solid = legs[..., 3] > 0.5
    wide = np.where(solid.any(axis=1), W - np.argmax(solid[:, ::-1], axis=1) - np.argmax(solid, axis=1), 0)
    return int(np.argmax(wide > 60 * K))


def briefs(legs, skirts, torso, behind=False, plain=False):
    """
    The briefs she has on under a skirt: plain white with one shade, a thin line round them, a narrow band at her waist and from
    the front a tiny bow. They come down no lower than her skirts hide. From the front the leg openings rise from between her
    legs to her hips; from behind they cover her seat right across, with one soft shade to make it round. Plain, they are only
    the shape with its shade and her outline, for her tights to take on.
    """
    ink = np.array(RIG['line'])
    waist = float(RIG['skirt_top'] + 10 * K)
    band_low = float(RIG['skirt_top'] + 20 * K)
    hem = hidden_hem(skirts, behind)[None, :]
    body = np.where(YS >= hips(legs), legs[..., 3], torso[..., 3]) > 0.5
    rows = body.any(axis=1)
    left = np.where(rows, np.argmax(body, axis=1), XC).astype(np.float32)
    right = np.where(rows, W - 1 - np.argmax(body[:, ::-1], axis=1), XC).astype(np.float32)
    left, right = [np.convolve(np.pad(e, 3, mode='edge'), np.ones(7) / 7, mode='valid')[:, None] for e in (left - 0.5, right + 0.5)]
    u = np.abs(XS - XC)
    if behind:      # one smooth curve right across her seat, as low as her skirt allows, rising a little to her sides
        reach = float(right[int(RIG['shorts'][1]) - 20, 0] - XC)
        span = np.abs(np.arange(W) - XC) / reach
        y_0 = float(hem[0, span < 0.35].min())
        rise = float(np.max(np.where((span > 0.05) & (span < 0.75), (y_0 - hem[0]) / np.maximum(span, 0.05) ** 2, 0)))
        low = y_0 - rise * (u / reach) ** 2
        slope = 2 * rise * u / reach ** 2
    else:
        y_c = float(min(hem[0, int(XC)], RIG['shorts'][1] - 24 * K))       # between her legs
        y_h = float(RIG['skirt_top'] + 46 * K)                             # higher-cut fitted curve at her hips
        reach = float(right[int(y_h), 0] - XC)
        g = 6.5 * K
        t = np.clip((u - g) / (reach - g), 0, 1)
        low = np.minimum(y_c - (y_c - y_h) * t ** 1.15, hem)
        slope = np.where(u > g, (y_c - y_h) * 1.15 * t ** 0.15 / (reach - g), 0)
    side = np.minimum(XS - left, right - XS)
    across = (low - YS) / np.sqrt(1 + slope ** 2)                          # how far above the leg opening, across it
    # Delicate scalloped lace trim along waistband and leg openings
    scallop = 0.0 if plain else 1.1 * K * np.abs(np.sin(XS * np.pi / (4.5 * K)))
    cover = np.clip(across + scallop + 0.5, 0, 1) * np.clip(YS - (waist - scallop * 0.7) + 0.5, 0, 1) * np.clip(side + 0.5, 0, 1) * rows[:, None]
    out = blank()
    out[..., :3] = BRIEFS
    out[..., 3] = cover
    if behind:      # soft contour shading low on her seat and at its sides
        depth = (YS - band_low) / np.maximum(low - band_low, 1.0)
        width = np.maximum((right - left) / 2.0, 1.0)
        shade = smooth((np.sqrt((u / width) ** 2 + np.clip(depth, 0, None) ** 2) - 0.68) / 0.30)
    else:           # fitted hip wrap shading, under-band shadow, and subtle leg-trim fold
        width = np.maximum((right - left) / 2.0, 1.0)
        hip_wrap = np.clip((u / width - 0.55) / 0.45, 0, 1) * 0.85
        under_band = np.clip((band_low + 4.0 * K - YS) / (4.0 * K), 0, 1) * (YS > band_low) * 0.75
        leg_fold = np.clip((4.5 * K - across) / (4.5 * K), 0, 1) * 0.45
        shade = np.maximum(np.maximum(hip_wrap, under_band), leg_fold)
    out[..., :3] += (BRIEFS_SHADE - BRIEFS) * shade[..., None]
    if plain:
        line = np.clip(2.4 - side + 0.5, 0, 1)
    else:
        line = np.maximum(np.clip(2.4 - np.minimum(across, side) + 0.5, 0, 1), np.clip(1.2 - np.abs(YS - band_low) + 0.5, 0, 1))
    out[..., :3] += (ink - out[..., :3]) * line[..., None]
    if not behind and not plain:
        bx, by, s = XC, band_low + 4.5 * K, 3.8 * K

        def bow(pen, inside):
            for way in (-1, 1):
                loop = [((bx + way * 0.5 * s) * 3, by * 3), ((bx + way * 2.0 * s) * 3, (by - 1.0 * s) * 3), ((bx + way * 2.0 * s) * 3, (by + 1.0 * s) * 3)]
                inside.polygon(loop, fill=255)
                pen.line(loop + [loop[0]], fill=255, width=int(3 * 1.2 * K), joint='curve')
            knot = [(bx - 0.6 * s) * 3, (by - 0.6 * s) * 3, (bx + 0.6 * s) * 3, (by + 0.6 * s) * 3]
            inside.ellipse(knot, fill=255)
            pen.ellipse(knot, outline=255, width=int(3 * 1.2 * K))

        out = over(out, within(inked(bow, ink, BRIEFS_SHADE), (cover > 0.5).astype(np.float32)))
    return within(out, np.clip(hem - YS + 0.5, 0, 1))        # and never lower than her skirts hide


def in_tights(plain, bare, tights):
    """The plain briefs in her tights: each shade of them in the colour her tights have over that shade of her bare leg."""
    legs = (bare[..., 3] > 0.9) & (tights[..., 3] > 0.9) & (YS > RIG['shorts'][1] + 20 * K) & (YS < RIG['knee'])
    light = luma_of(bare[..., :3])[legs]
    order = np.argsort(light)
    steps = np.linspace(0, len(order) - 1, 24).astype(int)
    colours = np.array([np.median(tights[legs][order[max(0, i - 60):i + 60], :3], axis=0) for i in steps])
    keys = np.maximum.accumulate(light[order[steps]])
    shade = luma_of(plain[..., :3]) * float(np.median(light)) / float(luma_of(BRIEFS))
    out = plain.copy()
    out[..., :3] = np.stack([np.interp(shade, keys, colours[:, c]) for c in range(3)], axis=-1)
    # its lower edge faded into her tights below, where they are drawn as they are
    has = plain[..., 3] > 0.5
    low = np.where(has.any(axis=0), H - 1 - np.argmax(has[::-1], axis=0), 0)[None, :]
    out[..., 3] *= smooth((low - YS) / (10.0 * K))
    return out


def waist_piece(legs, worn, torso):
    """
    What she wears under a lifted skirt where her top hangs over it: down to where the tiles of her legs begin, over her top. It
    is a part of its own (under), so that the game can choose it by what she has on her legs.
    """
    hung = torso[..., 3] > 0.5
    hangs = np.where(hung.any(axis=0), H - 1 - np.argmax(hung[::-1], axis=0), 0)          # how far down her top comes, column by column
    # a little lower than both, its edge faded out over her legs, so that it meets them without a line at the size of a tile
    end = np.maximum(hangs + 20, SHOWN + 20)[None, :]
    return within(over(legs, worn), smooth((end - YS) / 16.0))


def leg_frames(layer):
    """Her knees giving as she lands, and each foot lifted for a step."""
    floor, top, knee = float(RIG['floor']), float(RIG['legs_top']), float(RIG['knee'])
    give = (floor - top - PX) / (floor - top)
    out = {'land': sample(layer, XS + (XS - XC) * 0.012 * smooth(1 - np.abs(YS - knee) / (90 * K)), floor - (floor - YS) / give)}
    for half, by in (('', 2.0), ('h', 1.0)):
        lift = (floor - knee - by * PX) / (floor - knee)
        raised = np.where(YS < knee, YS, knee + (YS - knee) / lift)
        for name, side in (('step_l', XS < XC), ('step_r', XS >= XC)):
            out[name + half] = sample(layer, XS, np.where(side, raised, YS))
    return out


# ---------------------------------------------------------------- her joints

def turn(img, pivot, angle, to=None, size=1.0):
    """The picture turned about a pivot by an angle, the pivot itself carried to another place and the picture made smaller if asked."""
    px, py = pivot
    tx, ty = to if to is not None else pivot
    c, s = np.cos(angle) / size, np.sin(angle) / size
    dx, dy = XS - tx, YS - ty
    return sample(img, px + dx * c + dy * s, py - dx * s + dy * c)


def angle_from(a, b):
    return np.arctan2(b[1], b[0]) - np.arctan2(a[1], a[0])


class Limb:
    """
    One arm or one leg as it was drawn, which can be bent. It is not cut at the joint and hinged: it is drawn in thin slices from
    its root to its tip, each turned a little more than the last through the short stretch where the joint is, so that it curves the
    way flesh does and no gap can open in it. Above its root it does not move at all, which keeps it joined to her body.
    """
    SLICE = 2

    def __init__(self, layer, side, split, tip, root=0.07):
        mask = (layer[..., 3] > 0.5) & side
        rows = np.nonzero(mask.any(axis=1))[0]
        self.first, self.last = int(rows[0]), int(rows[-1])
        self.length = float(self.last - self.first)
        self.left = np.zeros(H, np.float32)
        self.right = np.zeros(H, np.float32)
        middle = np.zeros(H, np.float32)
        for y in range(self.first, self.last + 1):
            cols = np.nonzero(mask[y])[0]
            if cols.size:
                self.left[y], self.right[y] = cols[0], cols[-1]
            else:
                self.left[y], self.right[y] = self.left[y - 1], self.right[y - 1]
            middle[y] = (self.left[y] + self.right[y]) / 2.0
        wide = int(10 * K) * 2 + 1
        span = middle[self.first:self.last + 1]
        self.middle = middle.copy()
        self.middle[self.first:self.last + 1] = np.convolve(np.pad(span, wide // 2, mode='edge'), np.ones(wide) / wide, mode='valid')
        self.root, self.joint, self.tip = (self.at(share) for share in (root, split, tip))
        whole = within(layer, side)
        self.paint = whole.copy()
        self.paint[..., :3] *= self.paint[..., 3:]
        bright = layer[..., :3].max(axis=2)
        near = mask & (np.abs(YS - self.joint[1]) < 8 * K)
        self.skin = np.median(layer[near & (bright > np.percentile(bright[near], 50))][:, :3], axis=0)
        self.line = np.median(layer[mask & (bright < 0.5)][:, :3], axis=0) if (mask & (bright < 0.5)).any() else np.array(RIG['line'])
        self.rows_of = np.zeros((H, W), np.float32)

    def at(self, share):
        y = self.first + share * self.length
        return np.array([self.middle[int(y)], y])

    def reach(self, target, outward, down=False):
        """The two turns that put her hand or foot on the target, her elbow or knee bending outward or, if asked, downward."""
        l1, l2 = np.linalg.norm(self.joint - self.root), np.linalg.norm(self.tip - self.joint)
        to = np.asarray(target, np.float64) - self.root
        far = float(np.clip(np.linalg.norm(to), abs(l1 - l2) + 1.0, l1 + l2 - 0.5))
        to = to / max(1e-6, np.linalg.norm(to))
        alpha = np.arccos(np.clip((l1 * l1 + far * far - l2 * l2) / (2 * l1 * far), -1, 1))
        best = None
        for sign in (1, -1):
            c, s = np.cos(sign * alpha), np.sin(sign * alpha)
            joint = self.root + l1 * np.array([to[0] * c - to[1] * s, to[0] * s + to[1] * c])
            score = joint[1] + 0.3 * (joint[0] - XC) * outward if down else (joint[0] - XC) * outward
            if best is None or score > best[0]:
                best = (score, joint)
        joint = best[1]
        return wrapped(angle_from(self.joint - self.root, joint - self.root)), wrapped(angle_from(self.tip - self.joint, self.root + far * to - joint))

    def bent(self, first, second, lift_lower=False):
        """
        Her limb with its upper half turned by the first angle and its lower half by the second. Returns two pictures with the
        colour already times the alpha: the limb, and, if asked, its lower half apart so that it can be drawn over her hair.
        """
        paint = np.zeros((H, W, 4), np.float32)
        self.rows_of[:] = 0
        soft_root, soft_joint = 0.05 * self.length, 0.055 * self.length

        # The turn at her shoulder starts from the very top of the limb. Held still above the root, the top rows stayed where
        # the arm hung while the rest swung away, and showed as a thin strip with its own line across the shoulder.
        reach = max(1.0, self.root[1] + soft_root - self.first)

        def turned_at(y):
            return (first * smooth((y - self.first) / reach)
                    + (second - first) * smooth((y - (self.joint[1] - soft_joint)) / (2 * soft_joint)))

        tops = list(range(self.first, self.last + 1, self.SLICE))
        mids = [min(y + self.SLICE / 2.0, self.last) for y in tops]
        angles = [float(turned_at(mid)) for mid in mids]
        place = centre = None
        angle = 0.0
        knots = {}
        for i, (y, mid, now) in enumerate(zip(tops, mids, angles)):
            here = np.array([self.middle[int(mid)], mid])
            if place is None:
                place = here.copy()
            else:
                c, s = np.cos((now + angle) / 2.0), np.sin((now + angle) / 2.0)
                step = here - centre
                place = place + np.array([step[0] * c - step[1] * s, step[0] * s + step[1] * c])
            centre, angle = here, now
            for name, point in (('root', self.root), ('joint', self.joint)):
                if name not in knots and mid >= point[1]:
                    knots[name] = (place.copy(), (self.right[int(mid)] - self.left[int(mid)]) / 2.0)
            # Where she bends, a slice turns away from its neighbours. On the outside of the bend that would leave a wedge
            # open, and on the inside the two would cross. So a slice is not a strip but a wedge: it ends on the line half
            # way between its own turn and its neighbour's, wider on the outside and narrower on the inside.
            before = np.tan((now - angles[max(i - 1, 0)]) / 2.0)
            after = np.tan((angles[min(i + 1, len(angles) - 1)] - now) / 2.0)
            self.slice(paint, float(y), min(y + self.SLICE, self.last + 1.0), here, place, now, before, after)
        if abs(second - first) > 0.12:
            self.rounded(paint, knots['joint'][0], knots['joint'][1] * 1.6 + 8 * K)
        if abs(first) > 0.12 and 'root' in knots:       # a raised shoulder is made round again where the turn starts
            self.rounded(paint, knots['root'][0], knots['root'][1] * 1.2 + 4 * K)
        # Close tiny sub-pixel gaps inside bent skin so transition frames never show diagonal ghost streaks
        a = paint[..., 3]
        pad_a = np.pad(a, 1, mode='edge')
        nbr_min = np.minimum(np.minimum(pad_a[:-2, 1:-1], pad_a[2:, 1:-1]), np.minimum(pad_a[1:-1, :-2], pad_a[1:-1, 2:]))
        seam = (a > 0.25) & (a < 0.99) & (nbr_min > 0.65)
        if seam.any():
            scale = np.where(seam, np.maximum(a, nbr_min) / np.maximum(a, 1e-4), 1.0)
            paint[..., :3] *= scale[..., None]
            paint[..., 3] = np.where(seam, np.maximum(a, nbr_min), a)
        if not lift_lower:
            return paint, None
        lower = (self.rows_of >= self.joint[1] + soft_joint + 2).astype(np.float32)[..., None]
        return paint * (1 - lower), paint * lower

    def rounded(self, paint, centre, radius):
        """
        The outline of her limb made whole round a joint. Bending leaves the edge there ragged and without its line, so within
        reach of the joint the shape is smoothed and its line is drawn again along its edge.
        """
        x0, x1 = max(1, int(centre[0] - radius - 6)), min(W - 1, int(centre[0] + radius + 7))
        y0, y1 = max(1, int(centre[1] - radius - 6)), min(H - 1, int(centre[1] + radius + 7))
        if x0 >= x1 or y0 >= y1:
            return
        box = paint[y0:y1, x0:x1]
        alpha = box[..., 3]
        rgb = np.where(alpha[..., None] > 0.05, box[..., :3] / np.maximum(alpha[..., None], 0.05), self.skin)

        def blurred(m, n):
            out = m.astype(np.float32)
            for _ in range(n):
                p = np.pad(out, 1, mode='edge')
                out = (p[:-2, 1:-1] + p[2:, 1:-1] + p[1:-1, :-2] + p[1:-1, 2:] + p[1:-1, 1:-1] * 2 + p[:-2, :-2] * 0.5 + p[:-2, 2:] * 0.5
                       + p[2:, :-2] * 0.5 + p[2:, 2:] * 0.5) / 8.0
            return out

        def eroded(m):
            p = np.pad(m, 1, mode='constant')
            return m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]

        gy, gx = np.mgrid[y0:y1, x0:x1]
        near = smooth((radius - np.hypot(gx - centre[0], gy - centre[1])) / (4.0 * K))
        solid = blurred(alpha > 0.5, 3) > 0.5
        edge = blurred(solid, 1)
        inner = eroded(solid)
        second_ring = eroded(inner)
        ink = (1.0 * (solid & ~second_ring) + 0.5 * (second_ring & ~eroded(second_ring))) * near
        dark = luma_of(rgb) < 0.5
        rgb = rgb * (1 - ink[..., None] * ~dark[..., None]) + self.line * (ink[..., None] * ~dark[..., None])
        new_alpha = alpha * (1 - near) + edge * near
        box[..., :3] = rgb * new_alpha[..., None]
        box[..., 3] = new_alpha
        self.rows_of[y0:y1, x0:x1] = np.where((self.rows_of[y0:y1, x0:x1] == 0) & (new_alpha > 0.5), self.joint[1], self.rows_of[y0:y1, x0:x1])

    def slice(self, out, top, bottom, centre, place, angle, before, after):
        """One thin slice of her limb, turned and put in its place over what is already drawn. Its ends slant by before and after."""
        reach = (self.right[int(centre[1])] - self.left[int(centre[1])]) / 2.0 + 4.0
        grow = int(np.ceil(reach * max(abs(before), abs(after)))) + 2
        rows = slice(max(0, int(top) - grow), min(H, int(bottom) + grow + 1))
        x0, x1 = float(self.left[rows].min()) - 2, float(self.right[rows].max()) + 2
        c, s = np.cos(angle), np.sin(angle)
        corners = np.array([(x, y) for x in (x0, x1) for y in (top - grow, bottom + grow)]) - centre
        spots = place + np.stack([corners[:, 0] * c - corners[:, 1] * s, corners[:, 0] * s + corners[:, 1] * c], axis=1)
        ax, bx = max(0, int(np.floor(spots[:, 0].min())) - 1), min(W, int(np.ceil(spots[:, 0].max())) + 2)
        ay, by = max(0, int(np.floor(spots[:, 1].min())) - 1), min(H, int(np.ceil(spots[:, 1].max())) + 2)
        if ax >= bx or ay >= by:
            return
        gy, gx = np.mgrid[ay:by, ax:bx].astype(np.float32)
        dx, dy = gx - place[0], gy - place[1]
        sx = centre[0] + dx * c + dy * s
        sy = centre[1] - dx * s + dy * c
        side = sx - centre[0]
        inside = ((sy - bottom <= side * after + 1.4) & (top - sy <= side * before + 1.4) & (sy >= rows.start) & (sy <= rows.stop - 1)
                  & (sx >= x0) & (sx <= x1)).astype(np.float32)
        fx0 = np.clip(np.floor(sx).astype(int), 0, W - 2)
        fy0 = np.clip(np.floor(sy).astype(int), 0, H - 2)
        fx = np.clip(sx - fx0, 0, 1)[..., None]
        fy = np.clip(sy - fy0, 0, 1)[..., None]
        paint = self.paint
        got = ((paint[fy0, fx0] * (1 - fx) + paint[fy0, fx0 + 1] * fx) * (1 - fy)
               + (paint[fy0 + 1, fx0] * (1 - fx) + paint[fy0 + 1, fx0 + 1] * fx) * fy) * inside[..., None]
        out[ay:by, ax:bx] = got + out[ay:by, ax:bx] * (1 - got[..., 3:])
        self.rows_of[ay:by, ax:bx] = np.where(got[..., 3] > 0.5, sy, self.rows_of[ay:by, ax:bx])


def luma_of(rgb):
    return rgb[..., 0] * 0.299 + rgb[..., 1] * 0.587 + rgb[..., 2] * 0.114


def wrapped(angle):
    """An angle as the short way round."""
    return (angle + np.pi) % (2 * np.pi) - np.pi


def plain(paint):
    """A picture whose colour was kept times its alpha, as an ordinary one."""
    out = paint.copy()
    out[..., :3] = np.where(out[..., 3:] > 0.003, out[..., :3] / np.maximum(out[..., 3:], 0.003), 0)
    return out


def stacked(below, above):
    return above + below * (1 - above[..., 3:])


WAY = 4                     # the pictures of her arms between her resting pose and each other pose
REST = 'clasp'
OVER_HAIR = ('chest', 'cheek', 'think', 'yawn', 'rain', 'cold', 'heat', 'guard')
ELBOWS_OUT = ('clasp', 'hips', 'stretch', 'cold')


def arm_poses(arm):
    """
    Her two arms in every pose, and on the way to each from the pose she rests in. Between two poses it is the turn of her
    shoulders and elbows that is divided, not the path of her hands, so her arms swing the way arms do. For each picture: what
    goes under her hair, and what goes over it when a hand comes up in front of her.
    """
    left, right = Limb(arm, XS < XC, 0.46, 0.90), Limb(arm, XS >= XC, 0.46, 0.90)
    chin, top, waist, crown = RIG['chin'], RIG['shoulders'], RIG['waist'], RIG['hair'][1]
    fx0 = RIG['face'][0]
    mx, my = RIG['mouth'][0], RIG['mouth'][1]
    hip, belt = RIG['hip_half'], RIG['skirt_top']
    waving = (left.root[0] - 44 * K, crown + 58 * K)
    if drawn('arm.wave'):                               # the wave was drawn: her arm goes up to where the drawing has her hand
        there = (load('arm.wave')[..., 3] > 0.5) & (XS < XC)
        rows = np.nonzero(there.any(axis=1))[0]
        hand = there & (YS < rows[0] + 0.16 * (rows[-1] - rows[0]))
        waving = (float(XS[hand].mean()), float(YS[hand].mean()) + 6 * K)
    # where each hand goes, hers on the left of the picture and then the other; None leaves an arm at her side
    goals = {
        'clasp': ((XC - 8 * K, belt + 60 * K), (XC + 8 * K, belt + 60 * K)),
        'hips': ((XC - hip + 8 * K, waist + 26 * K), (XC + hip - 8 * K, waist + 26 * K)),
        'chest': ((XC - 6 * K, top + 0.58 * (waist - top)), None),
        'cheek': ((fx0 + 6 * K, chin - 16 * K), (XC + 26 * K, waist - 22 * K)),
        'think': ((XC - 10 * K, chin + 4 * K), (XC + 30 * K, waist - 26 * K)),
        'wave': (waving, None),
        'wave2': ((waving[0] + 20 * K, waving[1] - 4 * K), None),
        'cheer': ((left.root[0] - 14 * K, top - 4 * K), (right.root[0] + 14 * K, top - 4 * K)),
        'cheer2': ((left.root[0] - 16 * K, top - 16 * K), (right.root[0] + 16 * K, top - 16 * K)),
        'stretch': ((left.root[0] - 26 * K, crown + 46 * K), (right.root[0] + 26 * K, crown + 46 * K)),
        'yawn': ((mx - 2 * K, my + 4 * K), None),
        'rain': ((left.root[0] - 20 * K, top + 0.45 * (waist - top)), None),
        'cold': ((XC + 16 * K, waist - 10 * K), (XC - 16 * K, waist - 10 * K)),
        'heat': ((fx0 - 16 * K, chin + 8 * K), None),
        'heat2': ((fx0 - 8 * K, chin + 2 * K), None),
        'guard': ((XC - 24 * K, top + 0.34 * (waist - top)), (XC + 24 * K, top + 0.34 * (waist - top))),
    }
    turns = {'side': ((0.0, 0.0), (0.0, 0.0))}
    for name, (to_left, to_right) in goals.items():
        down = name not in ELBOWS_OUT
        turns[name] = (left.reach(to_left, -1, down) if to_left else (0.0, 0.0), right.reach(to_right, 1, down) if to_right else (0.0, 0.0))
    out = {}
    for name, held in turns.items():
        if name == REST or name.endswith('2'):
            steps = [('', 1.0)]
        elif name in ('rain', 'cold', 'heat', 'guard'):
            steps = [('', 1.0), ('~1', 0.50)]
        else:
            # Two smooth transition waypoints shared across ~1/~2 and ~3/~4 to keep total body tiles <= 256.
            steps = [('', 1.0), ('~1', 0.35), ('~3', 0.72)]
        for mark, share in steps:
            ease = float(smooth(share))
            under = np.zeros((H, W, 4), np.float32)
            above = np.zeros((H, W, 4), np.float32)
            for limb, start, end, leads in ((left, turns[REST][0], held[0], True), (right, turns[REST][1], held[1], False)):
                first = start[0] + wrapped(end[0] - start[0]) * ease
                second = start[1] + wrapped(end[1] - start[1]) * ease
                body, lower = limb.bent(first, second, name in OVER_HAIR and leads and share > 0.70)
                under = stacked(under, body)
                if lower is not None:
                    above = stacked(above, lower)
            pair = (plain(under), plain(above) if above[..., 3].any() else None)
            out[name + mark] = pair
            if mark == '~1':
                out[name + '~2'] = pair
                if name in ('rain', 'cold', 'heat', 'guard'):
                    out[name + '~3'] = pair
                    out[name + '~4'] = pair
            elif mark == '~3':
                out[name + '~4'] = pair
    return out


def rocked(arm, degrees, hand=None):
    """Her raised forearms turned a little about their elbows, which are the lowest point of an arm whose hand is up."""
    out = arm
    out_hand = hand
    for side, sign in ((XS < XC, 1.0), (XS >= XC, -1.0)):
        mask = (arm[..., 3] > 0.5) & side
        rows = np.nonzero(mask.any(axis=1))[0]
        if rows.size == 0 or rows[-1] > RIG['waist'] + 20 * K:
            continue                                    # this arm hangs: nothing to rock
        low = mask & (YS > rows[-1] - 8 * K)
        elbow = (float(XS[low].mean()), float(YS[low].mean()))
        outer = (XS - elbow[0]) * sign < -2 * K          # her forearm runs outward and up from her elbow
        weight = np.clip(((elbow[0] - XS) * sign - 2 * K) / (10 * K), 0, 1) * side
        turned = turn(arm, elbow, np.radians(degrees) * sign)
        out = over(within(out, 1 - (outer & side).astype(np.float32)), within(turned, (weight > 0).astype(np.float32)))
        if out_hand is not None:
            out_hand = turn(out_hand, elbow, np.radians(degrees) * sign)
    return (out, out_hand) if hand is not None else out


def asleep_parts(parts):
    """Her lying on her back as seen from above: a hand by her head, a hand on her stomach, a knee turned out, her head to one side."""
    arm = load('arm.limbs')
    left, right = Limb(arm, XS < XC, 0.46, 0.90), Limb(arm, XS >= XC, 0.46, 0.90)
    arms = np.zeros((H, W, 4), np.float32)
    for limb, goal, outward in ((left, (left.root[0] - 30 * K, RIG['chin'] - 46 * K), -1), (right, (XC + 6 * K, RIG['waist'] - 34 * K), 1)):
        arms = stacked(arms, limb.bent(*limb.reach(goal, outward))[0])
    arms = plain(arms)
    neck = (XC, RIG['chin'] + 10 * K)
    out = {('hand', 'cheek'): blank()}
    for top in TOPS:
        out[('arm', top + '/cheek')] = arms
        out[('top', top + '/cheek')] = parts[('top', top + '/side')]
        out[('bust', top)] = parts[('bust', top)]
        out[('bust', top + '@up')] = parts[('bust', top + '@up')]
    for (part, form), picture in parts.items():
        if part == 'legs' and '@' not in form:
            limb = Limb(picture, XS >= XC, (RIG['knee'] - RIG['legs_top']) / float(RIG['floor'] - RIG['legs_top']), 0.93, 0.12)
            out[(part, form)] = over(within(picture, XS < XC), plain(limb.bent(*limb.reach(limb.tip + np.array([34 * K, -52 * K]), 1))[0]))
        elif part == 'bottom' and '@' not in form:
            out[(part, form)] = picture
        elif (part in ('hair_back', 'hair_front', 'shine') and form == 'default') or part == 'head' or (part, form) in (
                ('eyes', 'closed'), ('eyes', 'half'), ('iris', 'half'), ('glint', 'half'), ('mouth', 'o'), ('mouth', 'small'), ('mouth', 'smile'),
                ('brows', 'neutral')):
            out[(part, form)] = turn(picture, neck, np.radians(-7.0))
    return out


# ---------------------------------------------------------------- her face

def eye_zone(box, grow=4.0):
    x0, y0, x1, y1 = box
    return ((XS >= x0 - grow * K) & (XS <= x1 + grow * K) & (YS >= y0 - (grow + 8) * K) & (YS <= y1 + grow * K)).astype(np.float32)


def taller(layer, by):
    """Her eyes opened further: each stretched up from its lower lid."""
    out = blank()
    for box in RIG['eyes']:
        low = box[3] + 1.0
        mid = (box[0] + box[2]) / 2.0
        out = over(out, within(sample(layer, mid + (XS - mid) / (1 + (by - 1) * 0.25), low - (low - YS) / by), eye_zone(box)))
    return out


def lids(kind, colour):
    """Her eyes shut: a lash line that curves down in sleep and up in a smile."""
    out = blank()
    for box in RIG['eyes']:
        x0, y0, x1, y1 = box
        mid, at = (x0 + x1) / 2.0, y0 + 0.66 * (y1 - y0)
        bend = (3.2 if kind == 'closed' else -4.2) * K
        out = over(out, stroke(curve(((x0 + 0.5, at - bend * 0.5), (mid, at + bend * 0.5), (x1 - 0.5, at - bend * 0.5))), 2.4 * K, colour))
    return out


def lowered(eyes, iris, glint, colour, skin):
    """Her eyes half way through a blink: the lid come down over the top of them."""
    cover, line = blank(), blank()
    for box in RIG['eyes']:
        x0, y0, x1, y1 = box
        cut = y0 + 0.52 * (y1 - y0)
        zone = eye_zone(box, 1.0) * (YS < cut)
        cover[..., :3] = skin
        cover[..., 3] = np.maximum(cover[..., 3], zone * (eyes[..., 3] > 0.05))
        line = over(line, stroke(curve(((x0 + 0.5, cut + 0.6 * K), (( x0 + x1) / 2.0, cut - 1.4 * K), (x1 - 0.5, cut + 0.6 * K))), 2.4 * K, colour))
    keep = 1 - cover[..., 3]
    return over(over(within(eyes, keep), cover), line), within(iris, keep), within(glint, keep)


def only(layer, index):
    return within(layer, eye_zone(RIG['eyes'][index], 6.0))


def mouth(kind, line):
    mx, my = RIG['mouth'][0], RIG['mouth'][1]
    red, tongue = np.array([0.56, 0.17, 0.21]), np.array([0.93, 0.5, 0.52])

    def arc(half, dip, lift=0.0, width=2.0):
        return stroke(curve(((mx - half * K, my - lift * K), (mx, my + dip * K), (mx + half * K, my - lift * K))), width * K, line)

    def gape(half, tall, teeth, tongue_in=True):
        half, tall = half * K, tall * K
        def draw(pen, inside):
            shape = curve(((mx - half, my - 1.5 * K), (mx, my - 1.5 * K + tall * 2), (mx + half, my - 1.5 * K))) + [((mx - half) * 3, (my - 1.5 * K) * 3)]
            inside.polygon(shape, fill=255)
            pen.line(shape, fill=255, width=max(2, int(round(1.5 * K * 3))), joint='curve')
        out = inked(draw, line, red)
        hole = (out[..., 3] > 0.9) & (np.abs(out[..., 0] - red[0]) < 0.05)
        if teeth:
            white = inked(lambda pen, inside: inside.rectangle(((mx - half) * 3, (my - 1.5 * K) * 3, (mx + half) * 3, (my + 1.2 * K) * 3), fill=255), line, np.array([1.0, 1.0, 1.0]))
            out = over(out, within(white, hole))
        elif tongue_in:
            blob = inked(lambda pen, inside: inside.ellipse(((mx - half * 0.55) * 3, (my + tall * 0.5) * 3, (mx + half * 0.55) * 3, (my + tall * 1.5) * 3), fill=255), line, tongue)
            out = over(out, within(blob, hole))
        return out

    if kind == 'smile':
        return arc(7.0, 3.6, 1.0)
    if kind == 'small':
        return arc(3.5, 1.0, 0.0)
    if kind == 'flat':
        return arc(6.0, 0.0)
    if kind == 'pout':
        return arc(5.0, -2.6, -1.6)
    if kind == 'wavy':
        return stroke([((mx + (i * 0.5 - 7) * K) * 3, (my + 1.3 * K * np.sin(i * 0.5 * np.pi * 3 / 14.0)) * 3) for i in range(29)], 1.9 * K, line)
    if kind == 'open':
        return gape(5.5, 3.4, False)
    if kind == 'ah':
        return gape(4.5, 2.2, False, False)
    if kind == 'ee':
        return gape(6.5, 1.9, True)
    if kind == 'grin':
        return gape(8.5, 4.6, True)
    if kind == 'o':
        ring = ((mx - 3.2 * K) * 3, (my - 2.5 * K) * 3, (mx + 3.2 * K) * 3, (my + 5 * K) * 3)
        return inked(lambda pen, inside: (inside.ellipse(ring, fill=255), pen.ellipse(ring, outline=255, width=max(2, int(round(1.5 * K * 3))))), line, red)
    raise ValueError(kind)


def brows(kind):
    """Her brows over her fringe, in greys that take the colour of her hair."""
    grey = np.array([0.34, 0.34, 0.34])
    out = blank()
    for index, box in enumerate(RIG['eyes']):
        x0, y0, x1, _ = box
        seen = RIG.get('brows', [None, None])[index]
        inner, outer = (x1, x0) if index == 0 else (x0, x1)
        at = ((seen[1] + seen[3]) / 2.0 if seen else y0 - 7.0 * K) - (3.0 * K if kind == 'raised' else 0.0)
        tilt = {'worried': -3.2, 'stern': 3.0}.get(kind, 0.0) * K
        rise = (1.6 if kind in ('neutral', 'raised') else 0.4) * K
        out = over(out, stroke(curve(((inner, at + tilt), ((inner + outer) / 2.0, at - rise), (outer, at - tilt * 0.6 + 1.0 * K))), 2.0 * K, grey))
    return out


# ---------------------------------------------------------------- her parts

def layers():
    """Every part of her standing and facing us, as layers: part, then form, then the picture."""
    RIG.update(json.load(open(os.path.join(ART, 'rig.json'))))
    line = np.array(RIG['line'])
    parts = {}

    def put(part, form, picture):
        parts[(part, form)] = picture

    back = whole_hair(load('hair_back.default'))
    put('hair_back', 'default', back)
    for name, picture in swung(back, RIG['chin'], RIG['hair'][3], 10.0 * K, 7.0 * K, 4.0 * K, 4).items():
        put('hair_back', 'default@' + name, picture)
    front = load('hair_front.default')
    put('hair_front', 'default', front)
    for name, picture in swung(front, RIG['eye_y'], RIG['waist'], 3.0 * K, 4.0 * K, 0, 2).items():
        put('hair_front', 'default@' + name, picture)
    put('shine', 'default', load('shine.default'))

    skirt = load('bottom.skirt')
    lengths = skirts(skirt, legs=load('legs.bare'))
    bare, torso = load('legs.bare'), fitted(load('top.blouse'), load('legs.bare'))
    under = briefs(bare, [picture for _, picture in lengths], torso)
    put('under', 'briefs', waist_piece(bare, under, torso))
    seat = in_tights(briefs(bare, [picture for _, picture in lengths], torso, plain=True), bare, load('legs.tights'))
    put('under', 'tights', waist_piece(load('legs.tights'), seat, torso))
    for form in LEGS:
        picture = load('legs.' + form)
        if form not in ('tights', 'leggings'):               # opaque tights/leggings go over her briefs
            picture = over(picture, under)
        put('legs', form, picture)
        lf = leg_frames(picture)
        # Share 1-tick half-step tiles with full steps so body stays <= 256 tiles across all 6 legwear options.
        lf['step_lh'] = lf['step_l']
        lf['step_rh'] = lf['step_r']
        for name, frame in lf.items():
            put('legs', form + '@' + name, frame)

    for form, picture in lengths + [('shorts', load('bottom.shorts')), ('pants', load('bottom.pants')), ('jeans', load('bottom.jeans')),
                                    ('pleated', load('bottom.pleated'))]:
        put('bottom', form, picture)
        if form in ('skirt', 'skirt_short', 'skirt_long'):
            frames, flares = skirt_frames(picture)
            for name, frame in frames.items():
                put('bottom', form + '@' + name, frame)
            for name, frame in flares.items():
                put('flare', form + '@' + name, frame)
        elif form == 'pleated':
            # Modest midi skirt sways gracefully without lifting above the knee (saves tiles and keeps it modest).
            sw = swung(picture, RIG['skirt_top'], RIG['knee'], 10.0 * K, 3.0 * K, 3.0 * K, 2)
            sw['l1'], sw['r1'], sw['uph'], sw['downh'] = sw['l2'], sw['r2'], sw['up'], sw['down']
            for name, frame in sw.items():
                put('bottom', form + '@' + name, frame)
            put('bottom', form + '@l3', sw['l2'])
            put('bottom', form + '@r3', sw['r2'])

    rows = np.nonzero(skirt[..., 3] > 0.5)
    RIG['hip_half'] = float(np.abs(rows[1][np.abs(rows[0] - (RIG['waist'] + 26 * K)) < 2] - XC).max())
    poses = arm_poses(load('arm.limbs'))
    poses['side'] = (load('arm.side'), None)                 # at her sides her arms are as they were drawn, hair and all over them
    for pose in ARMS:                                        # a pose that was drawn is better than one that was bent
        if pose != 'side' and drawn('arm.' + pose):
            poses[pose] = (load('arm.' + pose), load('hand.' + pose) if drawn('hand.' + pose) else None)
            if pose + '2' in ARMS and not drawn('arm.' + pose + '2'):
                deg = -7.0 if pose == 'wave' else 6.0 if pose == 'heat' else 5.0
                if poses[pose][1] is not None:
                    poses[pose + '2'] = rocked(poses[pose][0], deg, poses[pose][1])
                else:
                    poses[pose + '2'] = (rocked(poses[pose][0], deg), None)
    nothing = blank()
    for pose, (under, above) in poses.items():
        put('hand', pose, above if above is not None else nothing)
        for top in TOPS:                                     # her arms are bare in every top, so they are the same pictures
            put('arm', top + '/' + pose, under)
    for top in TOPS:
        body = fitted(load('top.' + top), load('legs.bare'))
        for pose in ARMS:
            put('top', top + '/' + pose, body)
        bf = bust_frames(body)
        if top in MODEST_TOPS:                               # thick modest outerwear uses subtle lift frame to stay <= 256 body tiles
            bf = {'rest': bf['rest'], 'uph': bf['uph'], 'up': bf['uph'], 'd0h': bf['rest'], 'd1': bf['rest'], 'd1h': bf['rest'], 'd2': bf['rest']}
        for name, picture in bf.items():
            put('bust', top if name == 'rest' else top + '@' + name, picture)

    put('head', 'blush', load('head.blush'))
    put('head', 'plain', load('head.plain'))
    eyes, iris, glint = load('eyes.half'), load('iris.half'), load('glint.half')
    lash = np.median(eyes[(eyes[..., 3] > 0.9) & (eyes[..., :3].max(axis=2) < 0.45)][:, :3], axis=0)
    sets = {'half': (eyes, iris, glint), 'open': tuple(taller(p, 1.12) for p in (eyes, iris, glint)),
            'wide': tuple(taller(p, 1.30) for p in (eyes, iris, glint)), 'lid': lowered(eyes, iris, glint, lash, np.array(RIG['skin']))}
    sets['wink'] = (over(only(sets['open'][0], 0), only(lids('happy', lash), 1)), only(sets['open'][1], 0), only(sets['open'][2], 0))
    for form, (white, colour, light) in sets.items():
        put('eyes', form, white)
        put('iris', form, colour)
        put('glint', form, light)
    for form in GLANCING:
        white, colour, light = sets[form]
        room = np.clip(((white[..., 3] > 0.5) & (white[..., :3].min(axis=2) > 0.8)) + (colour[..., 3] > 0.5), 0, 1).astype(np.float32)
        for name, by in (('l', -3.0 * K), ('r', 3.0 * K)):
            put('eyes', form + '_' + name, white)
            put('iris', form + '_' + name, within(moved(colour, dx=by), room))
            put('glint', form + '_' + name, within(moved(light, dx=by), room))
    put('eyes', 'closed', lids('closed', lash))
    put('eyes', 'happy', lids('happy', lash))
    put('mouth', 'smug', load('mouth.smug'))
    for kind in MOUTHS[1:]:
        put('mouth', kind, mouth(kind, line))
    for kind in BROWS:
        put('brows', kind, brows(kind))
    return parts


def whole_hair(hair):
    """Her long hair with the part her body hides made to look like hair: it was filled in flat, and shows when her arms move."""
    hidden = load('hair_fill.default')[..., 3]
    left, top, right, bottom = RIG['hair']
    ends = bottom - (24 + 18 * np.abs(np.sin(XS * np.pi / (24.0 * K)))) * K
    hair = hair.copy()
    hair[..., 3] *= 1 - hidden * (YS > ends)
    strands = blank()
    for i, x in enumerate(np.linspace(left + 24 * K, right - 24 * K, 15)):
        lean = (x - XC) * 0.16
        points = curve(((x - lean * 0.7, top + 30 * K), (x + lean * 0.1, (top + bottom) / 2.0), (x + lean, bottom - (26 + 9 * (i % 3)) * K)))
        strands = over(strands, stroke(points, 1.4 * K, np.array([0.45, 0.45, 0.45])))
    strands[..., 3] *= 0.5 * hidden * (hair[..., 3] > 0.5)
    return over(hair, strands)


def skirts(skirt, usual=0.88, short=0.74, legs=None):
    """Her skirt in its three lengths, as shares of the length it was drawn at. Given her legs, the long one covers her hips."""
    top, hem, lace = float(RIG['skirt_top']), float(RIG['hem']), float(RIG['lace'])

    def length(share, flare=None):
        # the cloth is drawn shorter or longer from her waist down, and the lace of its hem is kept as it was
        rows = np.where(YS > top + (hem - lace - top) * share, YS - (hem - top - lace) * (share - 1), top + (YS - top) / share)
        rows = np.where(YS < top, YS, rows)
        spread = np.ones((H, W), np.float32) if flare is None else flare
        if share > 1 and legs is not None:
            # Drawn longer, the cloth at her hips comes from higher up, where the skirt is narrower than she is there: each row
            # is widened to be a little wider than her hips where it is not, and never narrower than the row above it.
            body = filled(legs) > 0.5
            plain = sample(skirt, XC + (XS - XC) / spread, rows)[..., 3] > 0.5
            wider = np.ones((H, W), np.float32)
            for way in (-1, 1):                      # each side on its own: from the side she is not even about the middle
                side = (XS - XC) * way > 0
                reach = np.where(body.any(axis=1), np.where(body & side, (XS - XC) * way, 0).max(axis=1) + 3 * K, 0)
                own = np.where(plain.any(axis=1), np.where(plain & side, (XS - XC) * way, 0).max(axis=1), 0)
                want = np.maximum.accumulate(np.where(YS[:, 0] > top, np.maximum(own, reach), 0))
                # only down to where the cloth covers her as it is: below that, the last thin rows of its hem would be
                # stretched into streaks
                covers = (YS[:, 0] > top) & (own > 0) & (own >= reach)
                below = np.arange(H) >= (np.argmax(covers) if covers.any() else H)
                by = np.where((YS[:, 0] > top) & (own > 0) & ~below, np.maximum(want / np.maximum(own, 1.0), 1.0), 1.0)
                wider = np.where(side, by[:, None], wider)
            spread = spread * wider
        return sample(skirt, XC + (XS - XC) / spread, rows)

    return [('skirt', skirt if usual == 1 else length(usual)), ('skirt_short', length(short)),
            ('skirt_long', length(2.05, 1 + 0.10 * np.clip((YS - hem) / (hem - top), 0, 1.2)))]


def tiles(parts, size=TILE, box=None):
    """The layers at the size of the game. A layer used for many forms is one tile."""
    made = {}
    out = {}
    for key, picture in parts.items():
        if id(picture) not in made:
            made[id(picture)] = shrink(picture, size, box)
        out[key] = made[id(picture)]
    return out


def signs(folder, names, times=1):
    """The small signs over her head. They are drawn at the size of the game already."""
    out = {}
    for name in names:
        picture = Image.open(os.path.join(ART, folder, name + '.png')).convert('RGBA')
        out[('emote', name)] = picture.resize((picture.size[0] * times, picture.size[1] * times), Image.NEAREST) if times > 1 else picture
    return out


def face_tiles(parts):
    """Her head and shoulders for the sidebar: the same layers through a small window."""
    x, y = (RIG['face'][0] + RIG['face'][2]) / 2.0, RIG['hair'][1] - 4.0 * K
    tall = 150.0 * K
    wide = tall * 52 / 64
    keep = {key: picture for key, picture in parts.items() if key[0] in FACE_ORDER and '@' not in key[1]
            and (key[0] not in ('top', 'arm') or key[1].endswith('/side'))}
    return tiles(keep, (52, 64), (x - wide / 2, y, x + wide / 2, y + tall))


def other_way(form):
    if '@' not in form:
        return form
    name, frame = form.split('@')
    turned = {'step_l': 'step_r', 'step_r': 'step_l', 'step_lh': 'step_rh', 'step_rh': 'step_lh'}.get(frame, frame)
    if frame[0] in 'lr' and frame[1:].isdigit():
        turned = ('r' if frame[0] == 'l' else 'l') + frame[1:]
    return name + '@' + turned


def plain_back(top):
    """Her upper body with what is on the front of it taken off: every row takes, across its middle, the colour it has at its sides."""
    out = top.copy()
    near, far = 30.0 * K, 42.0 * K
    for y in np.nonzero((top[..., 3] > 0.5).any(axis=1))[0]:
        row = top[y]
        sides = (row[:, 3] > 0.9) & (np.abs(XS[y] - XC) > near) & (np.abs(XS[y] - XC) < far)
        if sides.sum() >= 6:
            out[y, (row[:, 3] > 0.5) & (np.abs(XS[y] - XC) <= near), :3] = np.median(row[sides, :3], axis=0)
    return out


def seated(picture):
    """What she wears below, seen from behind, rounded over her seat: a little light on either side and less down the middle."""
    top = RIG['skirt_top']
    light = np.zeros((H, W), np.float32)
    for side in (-1, 1):
        light = np.maximum(light, smooth(1 - ((XS - XC - side * 33 * K) / (26.0 * K)) ** 2 - ((YS - top - 82 * K) / (44.0 * K)) ** 2))
    valley = smooth(1 - np.abs(XS - XC) / (8.0 * K)) * smooth((YS - top - 50 * K) / (30.0 * K))
    cloth = (picture[..., :3].max(axis=2) < 0.5)[..., None]
    out = picture.copy()
    out[..., :3] = np.clip(out[..., :3] + cloth * (0.06 * light[..., None] * np.array([1.0, 0.96, 1.06]) - 0.03 * valley[..., None]), 0, 1)
    return out


def back_parts(parts):
    """
    Her from behind. Where she has been drawn so, those layers are used: her hair down her back, her arms, her skirt and her legs.
    Until then it is her figure the other way round with her hair over all of it. Either way her upper body is the front one turned
    and made plain, since her hair hides it, and her shorts are the front ones.
    """
    out = {}
    for top in TOPS:
        out[('top', top + '/side')] = plain_back(mirror(parts[('top', top + '/side')]))
    out[('bottom', 'shorts')] = seated(level_hem(mirror(load('bottom.shorts'))))
    for extra in ('pants', 'jeans', 'pleated'):
        out[('bottom', extra)] = seated(load('bottom.' + extra, 'back'))
    front = dict(RIG)
    true_back = os.path.exists(os.path.join(ART, 'back', 'hair_back.default.png'))
    if true_back:
        RIG.update(RIG['back'])
    try:
        if true_back:
            # From behind her skirt hangs lower in the middle, so it is left as long as it was drawn.
            lengths = [(form, seated(picture)) for form, picture in skirts(load('bottom.skirt', 'back'), 1, RIG.get('short', 0.84), load('legs.bare', 'back'))]
            bare, torso, skirts_ = load('legs.bare', 'back'), out[('top', 'blouse/side')], [picture for _, picture in lengths]
            under = briefs(bare, skirts_, torso, behind=True)
            seat = in_tights(briefs(bare, skirts_, torso, behind=True, plain=True), bare, load('legs.tights', 'back'))
            out[('under', 'briefs')] = waist_piece(bare, under, torso)
            out[('under', 'tights')] = waist_piece(load('legs.tights', 'back'), seat, torso)
            for form in LEGS:
                picture = load('legs.' + form, 'back')
                if form not in ('tights', 'leggings'):
                    picture = over(picture, under)
                out[('legs', form)] = picture
                for name, frame in leg_frames(picture).items():
                    out[('legs', form + '@' + name)] = frame
            for form, picture in lengths:
                out[('bottom', form)] = picture
                for name, frame in skirt_frames(picture, behind=True)[0].items():
                    out[('bottom', form + '@' + name)] = frame
            out[('hand', 'side')] = load('hand.side', 'back')
            behind = load('hair_back.default', 'back')
            out[('shine', 'default')] = load('shine.default', 'back')
        else:
            for (part, form), picture in parts.items():
                if part in ('legs', 'bottom'):
                    out[(part, other_way(form))] = mirror(picture)
            out[('hand', 'side')] = mirror(parts[('arm', 'blouse/side')])
            behind = mirror(parts[('hair_back', 'default')])
            out[('shine', 'default')] = mirror(parts[('shine', 'default')])
        seats = [(form, out[('bottom', form)]) for form in BOTTOMS] + ([('under', under), ('under_tights', seat)] if true_back else [])
        for form, seat in seats:                             # under: what she has on under a skirt, for when it is lifted
            for name, picture in rear_frames(seat).items():
                out[('rear', form if name == 'rest' else form + '@' + name)] = picture
        out[('hair_back', 'default')] = behind
        for name, picture in swung(behind, RIG['chin'], RIG['hair'][3], 10.0 * K, 7.0 * K, 4.0 * K, 4).items():
            out[('hair_back', 'default@' + name)] = picture
    finally:
        RIG.clear()
        RIG.update(front)
    return out


def turned(tile):
    """A standing tile laid down, her head to the left."""
    return tile.transpose(Image.ROTATE_90)


# ---------------------------------------------------------------- the game's files

PER_SHEET = 8
SPACES = 10                 # glyphs that move the cursor by +1, +2, +4 ... and the same below zero
LIFTS = (-3, -2, -1, 0, 1, 2, 3)   # a part can be drawn this many GUI pixels lower, by a glyph of its own for each
FIRST = 0xE100
BAND = 16                   # a tile's rows are kept in steps of this many, so that few sizes of glyph are needed
MOST = 256                  # the tallest a glyph may be


def band(part, picture, to_gui, ascent, lifts):
    """The rows of a tile its glyph keeps. They reach down to the line of the text at the lowest lift, as a font asks of a glyph."""
    box = picture.getbbox() or (0, 0, 1, 1)
    least = int(np.ceil((ascent - min(lifts)) * to_gui))
    low = max(-(-box[3] // BAND) * BAND, -(-least // BAND) * BAND)
    low = min(low, picture.size[1])
    high = min(box[1] // BAND * BAND, low - BAND)
    if low - high > MOST and part == 'legs':
        high = low - MOST                   # the top of her legs is under what she wears
    if low - high > MOST:
        print('a tile of her %s is %d rows tall: its top %d rows are left out' % (part, low - high, low - high - MOST))
        high = low - MOST
    return high, low


def sprites(name):
    """The folder of a set's sheets inside textures/mica, where all of her pictures are kept: front for the set mica, else its name without mica_."""
    return 'front' if name == 'mica' else name[len('mica_'):]


def write_set(name, parts, order, size, shown, ascent, lifts, banded=False):
    """One font: the sheets of tiles, a glyph for every tile at every lift, and the steps. A banded set also gets a font for each of
    the SMALLER sizes, on the same sheets."""
    wide, tall = size
    to_gui = tall / shown
    folder = os.path.join(ROOT, 'assets', 'civilcraft', 'textures', 'mica', sprites(name))
    os.makedirs(folder, exist_ok=True)
    for old in os.listdir(folder):
        os.remove(os.path.join(folder, old))
    numbers = {}
    pictures = []
    keys = sorted(parts, key=lambda key: (order.index(key[0]), key[1]))
    for key in keys:
        if id(parts[key]) not in numbers:
            numbers[id(parts[key])] = len(pictures)
            pictures.append((key[0], parts[key]))
    advances = {}
    for i in range(SPACES):
        advances[chr(0xE000 + i)] = 1 << i
        advances[chr(0xE010 + i)] = -(1 << i)
    sheets = []
    groups = {}
    for number, (part, picture) in enumerate(pictures):
        rows = band(part, picture, to_gui, ascent, lifts) if banded else (0, tall)
        groups.setdefault(rows, []).append((number, picture))
    count = 0
    for (high, low), members in sorted(groups.items()):
        for start in range(0, len(members), PER_SHEET):
            chunk = members[start:start + PER_SHEET]
            sheet = Image.new('RGBA', (wide * len(chunk), low - high), (0, 0, 0, 0))
            for i, (_, picture) in enumerate(chunk):
                sheet.paste(picture.crop((0, high, wide, low)), (i * wide, 0))
                # The client trims a glyph to its last painted column. One all but invisible pixel keeps every tile the same width.
                corner = (i * wide + wide - 1, low - high - 1)
                if sheet.getpixel(corner)[3] == 0:
                    sheet.putpixel(corner, (0, 0, 0, 1))
            file = 'sheet_%d.png' % count
            count += 1
            sheet.save(os.path.join(folder, file), optimize=True)
            sheets.append((file, high, low, chunk))
    if len(pictures) > 0x100:
        raise ValueError('%s has %d tiles: a lift holds 256' % (name, len(pictures)))

    def providers(percent):
        # A smaller her is the same sheets shown at fewer GUI pixels. Her top comes down by what she lost, so her feet stay put.
        small = shown * percent // 100
        top = ascent - (shown - small)
        out = [{'type': 'space', 'advances': advances}]
        for file, high, low, chunk in sheets:
            for at, lift in enumerate(lifts):
                out.append({'type': 'bitmap', 'file': 'civilcraft:mica/%s/%s' % (sprites(name), file), 'ascent': top - high * small // tall - lift,
                            'height': (low - high) * small // tall, 'chars': [''.join(chr(FIRST + at * 0x100 + number) for number, _ in chunk)]})
        return out

    for percent in (100,) + (SMALLER if banded else ()):
        if banded and BAND * (shown * percent // 100) % tall:
            raise ValueError('%s at %d%%: a band is not a whole number of GUI pixels' % (name, percent))
        suffix = '' if percent == 100 else '_s%d' % percent
        with text_file(os.path.join(ROOT, 'assets', 'civilcraft', 'font', name + suffix + '.json')) as out:
            json.dump({'providers': providers(percent)}, out, indent=1)
            out.write('\n')
    listed = {}
    for part_name, form_name in keys:
        listed.setdefault(part_name, {})[form_name] = numbers[id(parts[(part_name, form_name)])]
    return {'advance': int(0.5 + wide * shown / float(tall)) + 1, 'lifts': list(lifts), 'order': [n for n in order if n in listed],
            'tint': {n: TINT[n] for n in order if n in TINT and n in listed}, 'group': {n: GROUP.get(n, 'head') for n in listed}, 'parts': listed}


def write_pieces(name, parts, order):
    """Her set in pieces for the text shader: see tools/mica_pieces.py."""
    import mica_pieces
    return mica_pieces.write_pieces(name, parts, order)


def text_file(path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    return open(path, 'w', encoding='ascii', newline='\n')


def build(size=TILE):
    """Her sets as tiles of this size: the game's size to look at, or the size of her layers for export, twice the detail."""
    parts = layers()
    times = 2 * size[1] // TILE[1]
    body = tiles(parts, size)
    body.update(signs('emote', EMOTES, times))
    behind = tiles(back_parts(parts), size)
    behind.update(signs('emote', EMOTES, times))
    asleep = {key: turned(tile) for key, tile in tiles(asleep_parts(parts), SMALL).items()}
    figure = np.asarray(turned(shrink(parts[('hair_back', 'default')], SMALL)))[..., 3]
    ground = int(np.nonzero(figure.any(axis=1))[0][-1]) + 1
    shadow = Image.new('RGBA', (240, 120), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse((14, ground - 7, 226, ground + 4), fill=(10, 8, 16, 90))
    asleep[('shadow', 'default')] = shadow
    asleep.update(signs('zzz', ('zzz1', 'zzz2', 'zzz3')))
    return parts, body, face_tiles(parts), asleep, ground, behind


def export():
    _, body, face, asleep, ground, behind = build((W, H))
    sets = {'body': write_pieces('mica', body, ORDER),
            'face': write_set('mica_face', face, FACE_ORDER, (52, 64), 16, 12, (0,)),
            # Lying down she is half as tall on the screen as she is long. The ground she lies on goes where her feet stand.
            'lying': write_set('mica_lying', asleep, LYING_ORDER, (240, 120), 60, int(round(ground / 2.0)) - 62, (0,)),
            'back': write_pieces('mica_back', behind, BEHIND_ORDER)}
    import mica_side                    # her from either side: the sets left and right
    sets.update(mica_side.export())
    import mica_fx                      # what happens to her player, drawn over her: the set fx
    sets.update(mica_fx.export())
    with text_file(os.path.join(ROOT, 'civilcraft', 'mica_stage.json')) as out:
        json.dump(sets, out, indent=1)
        out.write('\n')
    print('wrote', ', '.join('%d %s tiles' % (len({n for forms in made['parts'].values() for n in forms.values()}), name) for name, made in sets.items()))


def dressed(tileset, forms, tints, order, size=TILE):
    """One figure put together from tiles, the way the game stacks them."""
    out = Image.new('RGBA', size, (0, 0, 0, 0))
    for part in order:
        tile = tileset.get((part, forms.get(part, 'default')))
        if tile is None:
            continue
        if part in TINT:
            rgb = np.asarray(tile, np.float32)
            rgb[..., :3] *= np.array(tints[TINT[part]]) / 255.0
            tile = Image.fromarray(rgb.round().astype(np.uint8), 'RGBA')
        out.alpha_composite(tile)
    return out


def sheet(path):
    """Her in a few looks, moods and frames, at the size of the game on a large screen, to look at."""
    _, body, face, asleep, _, behind = build()
    rest = {'legs': 'thigh_highs', 'bottom': 'skirt', 'top': 'blouse/side', 'bust': 'blouse', 'arm': 'blouse/side', 'head': 'blush', 'eyes': 'half',
            'iris': 'half', 'glint': 'half', 'mouth': 'smug', 'brows': 'neutral'}
    lilac, pink = (0xB9, 0x8C, 0xE0), (0xFF, 0x5F, 0xB0)
    looks = [
        (body, ORDER, rest, lilac, pink),
        (body, ORDER, dict(rest, eyes='open', iris='open', glint='open', mouth='smile', head='plain', legs='tights', bottom='skirt_short'), (0x4A, 0x44, 0x58), (0xF0, 0x40, 0x6E)),
        (body, ORDER, dict(rest, eyes='happy', mouth='grin', brows='raised', legs='socks', bottom='skirt_long', emote='heart'), (0xE0, 0x8A, 0xA6), pink),
        (body, ORDER, dict(rest, eyes='wide', iris='wide', glint='wide', mouth='o', brows='raised', legs='bare', bottom='shorts', emote='exclaim'), (0xD8, 0xDC, 0xEC), (0x5A, 0xA8, 0xFF)),
        (body, ORDER, dict(rest, eyes='lid', iris='lid', glint='lid', mouth='small', brows='worried', hair_back='default@l4', hair_front='default@l2', bottom='skirt@l2',
                           bust='blouse@d2', legs='thigh_highs@land'), (0x9F, 0xE0, 0xC4), (0xB0, 0x6A, 0xFF)),
        (body, ORDER, dict(rest, eyes='wink', iris='wink', glint='wink', mouth='open', brows='stern', legs='thigh_highs@step_l', bottom='skirt@up', hair_back='default@up'),
         (0xD8, 0x45, 0x4F), (0xFF, 0xD2, 0x4A)),
        (behind, BEHIND_ORDER, {'legs': 'thigh_highs', 'bottom': 'skirt', 'top': 'blouse/side', 'hand': 'side'}, lilac, pink),
    ]
    out = Image.new('RGBA', (len(looks) * 250 + 10, 820), (36, 38, 48, 255))
    for i, (tileset, order, forms, hair, eyes) in enumerate(looks):
        out.alpha_composite(dressed(tileset, forms, {'hair': hair, 'eyes': eyes}, order), (10 + i * 250, 10))
    faces = [('smug', 'half', 'neutral'), ('smile', 'open', 'neutral'), ('open', 'happy', 'raised'), ('o', 'wide', 'raised'), ('pout', 'half', 'worried'),
             ('flat', 'open', 'stern'), ('wavy', 'open', 'worried'), ('grin', 'wink', 'raised'), ('small', 'closed', 'neutral'), ('ah', 'lid', 'neutral'),
             ('ee', 'half_l', 'neutral')]
    for i, (lips, eyes, brow) in enumerate(faces):
        see = eyes if eyes in SEEING or eyes.endswith(('_l', '_r')) else None
        crop = dressed(body, dict(rest, eyes=eyes, iris=see, glint=see, mouth=lips, brows=brow), {'hair': lilac, 'eyes': pink}, ORDER).crop((72, 12, 168, 132))
        out.alpha_composite(crop.resize((144, 180), Image.LANCZOS), (10 + i * 150, 500))
        forms = {'top': 'blouse/side', 'arm': 'blouse/side', 'head': 'blush', 'eyes': eyes, 'iris': see, 'glint': see, 'mouth': lips, 'brows': brow}
        portrait = dressed(face, forms, {'hair': lilac, 'eyes': pink}, FACE_ORDER, (52, 64))
        out.alpha_composite(portrait, (10 + i * 150 + 40, 690))
    lying = dressed(asleep, dict(rest, top='blouse/cheek', arm='blouse/cheek', hand='cheek', eyes='closed', mouth='smile', shadow='default', emote='zzz2'),
                    {'hair': lilac, 'eyes': pink}, LYING_ORDER, (240, 120))
    out.alpha_composite(lying, (out.size[0] - 260, 690))
    out.convert('RGB').save(path)
    print('wrote', path)


if __name__ == '__main__':
    if len(sys.argv) >= 3 and sys.argv[1] == '--sheet':
        sheet(sys.argv[2])
    elif len(sys.argv) >= 2 and sys.argv[1] == '--export':
        export()
    else:
        print(__doc__)
