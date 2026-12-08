#!/usr/bin/env python3
"""
Draws M.I.C.A as a paper doll: every part of her (hair, eyes, clothes, arms, mouth) is its own picture, and the game
puts the parts on top of each other. Hair and irises are drawn in greys, because the game tints them with the colours
each player chose. That is how one set of pictures gives every player their own M.I.C.A.

    python tools/mica.py --tries DIR     write a sheet of looks and faces into DIR, to judge the design
    python tools/mica.py --export        write the sheets, the fonts and the list of parts into src/main/resources

Every solid part is shaded as if it were round: its height is worked out from its outline, a light from the top left
falls on it, and the brightness is cut into the tones of that material with a dither between them. Her face is the
exception: its skin is flat, with the one shadow her fringe throws on it, and her eyes, mouth, brows and blush are
placed pixel by pixel. Her face for the sidebar (48 x 60) is cut out of her whole figure
(120 x 240), so the two cannot drift apart. Needs Pillow and numpy (pip install pillow numpy).
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

FLOOR = 480                 # the rig is drawn in its own units: 480 from the top of her hair to the floor


class View:
    """Where the rig lands on the canvas: its size, the zoom and the offset."""
    W, H, Z, CX, OY = 120, 240, 0.5, 60, 0


def use(width, height, zoom, cx, oy):
    View.W, View.H, View.Z, View.CX, View.OY = width, height, zoom, cx, oy


def rgb(text, alpha=255):
    text = text.lstrip('#')
    return (int(text[0:2], 16), int(text[2:4], 16), int(text[4:6], 16), alpha)


# Each material from its deepest shadow to its brightest light. A surface that faces us takes the tone BASE says.
RAMPS = {name: [rgb(value) for value in values] for name, values in {
    'skin': ('#b9727c', '#eca79c', '#ffe0cf', '#fff1e6', '#fffaf4'),
    'blouse': ('#55556e', '#8383a0', '#b2b2c8', '#d6d6e6', '#f4f4fb'),
    'dark': ('#1d1d28', '#31313e', '#484858', '#646478', '#8686a0'),
    'skirt': ('#0f0f16', '#1c1c28', '#2e2e3e', '#4a4a60', '#70708c'),
    'bow': ('#07070b', '#14141c', '#252534', '#3f3f55', '#62627e'),
    'sock': ('#0d0d14', '#1a1a25', '#2b2b3b', '#47475c', '#6c6c88'),
    'sheer': ('#2a1f28', '#3d3039', '#54444e', '#6e5b66', '#8c7884'),
    'shoe': ('#060609', '#12121a', '#21212d', '#3b3b4c', '#60607a'),
    'bell': ('#5d6684', '#8d96b2', '#c6ccde', '#eef1f8', '#ffffff'),
    'frill': ('#5c5c78', '#8888a6', '#b6b6cc', '#dcdcea', '#ffffff'),
    # hair is grey: white is the colour the player chose, and the darker greys are its shades
    'hair': ('#585858', '#888888', '#bcbcbc', '#ececec', '#ffffff'),
}.items()}
BASE = {'hair': 3}
OUT = {name: tuple(int(v * 0.55) for v in tones[0][:3]) + (255,) for name, tones in RAMPS.items()}
OUT['skin'] = rgb('#7d4048')
OUT['hair'] = rgb('#3a3a3a')
TONES = {name: np.array(tones, np.uint8) for name, tones in RAMPS.items()}
INK = {name: rgb(value) for name, value in {
    'white': '#ffffff', 'lash': '#2a1630', 'mouth': '#1d0b16', 'tongue': '#ff7a9a', 'blush': '#ffa3b6', 'blush_d': '#f47a94', 'blush_l': '#ffcbd0', 'cast': '#f6c4bc', 'lid': '#f0a3b0', 'under': '#f0b4b0',
    'iris': '#ffffff', 'iris_d': '#9a9a9a', 'iris_l': '#ffffff', 'pupil': '#383838', 'brow': '#2e2e2e',
    'stitch': '#f2f2fa', 'heart': '#ff5c93', 'heart_d': '#c22f63', 'sweat': '#9fd8ff', 'ink': '#1c1420',
}.items()}
INK['gloss'] = rgb('#ffffff', 130)
INK['gleam'] = rgb('#ffffff', 100)
# the shade one part of her throws on another part that is a picture of its own: dark, and partly clear
INK['shade'] = rgb('#24101f', 104)
INK['shade_l'] = rgb('#24101f', 52)

# Light from the top left and a little towards us. FLAT is how bright a surface is that faces us squarely.
LIGHT = np.array([-0.50, -0.60, 0.62])
# Shadows fall away from the light: to the right while it comes from the left. Drawn lying down she is lit from the other
# side, so that the light is at the top left again once the picture is turned over, and this is -1.
SIDE = 1
FLAT = float(LIGHT[2])
BAYER = (np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]], np.float32) + 0.5) / 16.0 - 0.5


# ---------------------------------------------------------------- shapes

def spline(points, n=6):
    """A closed Catmull-Rom curve through the points."""
    out = []
    count = len(points)
    for i in range(count):
        p0, p1, p2, p3 = points[i - 1], points[i], points[(i + 1) % count], points[(i + 2) % count]
        for step in range(n):
            out.append(catmull(p0, p1, p2, p3, step / n))
    return out


def path(points, n=8):
    """An open Catmull-Rom curve through the points, from the first to the last."""
    pts = [points[0]] + list(points) + [points[-1]]
    out = []
    for i in range(1, len(pts) - 2):
        for step in range(n):
            out.append(catmull(pts[i - 1], pts[i], pts[i + 1], pts[i + 2], step / n))
    out.append(points[-1])
    return out


def catmull(p0, p1, p2, p3, t):
    t2, t3 = t * t, t * t * t
    return tuple(0.5 * ((2 * p1[k]) + (-p0[k] + p2[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t2
                        + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * t3) for k in (0, 1))


def mirror(points):
    return [(-x, y) for x, y in points]


def ell(cx, cy, rx, ry, rot=0.0, n=44):
    c, s = math.cos(math.radians(rot)), math.sin(math.radians(rot))
    out = []
    for i in range(n):
        a = 2 * math.pi * i / n
        x, y = rx * math.cos(a), ry * math.sin(a)
        out.append((cx + x * c - y * s, cy + x * s + y * c))
    return out


def cap(p0, r0, p1, r1, n=10):
    """A limb: two circles and what lies between them."""
    a = math.atan2(p1[1] - p0[1], p1[0] - p0[0])
    out = []
    for i in range(n + 1):
        t = a + math.pi / 2 + math.pi * i / n
        out.append((p0[0] + r0 * math.cos(t), p0[1] + r0 * math.sin(t)))
    for i in range(n + 1):
        t = a - math.pi / 2 + math.pi * i / n
        out.append((p1[0] + r1 * math.cos(t), p1[1] + r1 * math.sin(t)))
    return out


def strand(points, wide, tip=0.5, swell=0.18):
    """A lock of hair: it follows the points, full at the root, a little fuller halfway, down to nothing at its tip."""
    pts = path(points, 8)
    last = len(pts) - 1
    left, right = [], []
    for i, (x, y) in enumerate(pts):
        t = i / last
        w = (wide * (1 - t) + tip * t) * (1 + swell * math.sin(math.pi * t))
        x0, y0 = pts[max(0, i - 1)]
        x1, y1 = pts[min(last, i + 1)]
        d = math.hypot(x1 - x0, y1 - y0) or 1.0
        nx, ny = -(y1 - y0) / d, (x1 - x0) / d
        left.append((x + nx * w, y + ny * w))
        right.append((x - nx * w, y - ny * w))
    return left + right[::-1]


def place(points, t=None):
    """Rig coordinates (x from her centre line) to canvas pixels, through a transform if there is one."""
    out = []
    for x, y in points:
        if t is not None:
            x, y = t(x, y)
        out.append((x * View.Z + View.CX, y * View.Z + View.OY))
    return out


def blank():
    return np.zeros((View.H, View.W), bool)


def mask(points, t=None):
    im = Image.new('L', (View.W, View.H), 0)
    ImageDraw.Draw(im).polygon(place(points, t), fill=255)
    return np.asarray(im) > 0


def line(points, width, t=None):
    im = Image.new('L', (View.W, View.H), 0)
    d = ImageDraw.Draw(im)
    pts = place(points, t)
    w = max(1, int(round(width * View.Z)))
    d.line(pts, fill=255, width=w, joint='curve')
    if w >= 2:
        r = w / 2.0
        for x, y in (pts[0], pts[-1]):
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    return np.asarray(im) > 0


def band(y0, y1):
    m = blank()
    a = max(0, int(round(y0 * View.Z + View.OY)))
    b = min(View.H - 1, int(round(y1 * View.Z + View.OY)))
    if b >= a:
        m[a:b + 1] = True
    return m


def spread(m, corners):
    p = np.pad(m, 1)
    out = p[1:-1, 1:-1] | p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]
    if corners:
        out = out | p[:-2, :-2] | p[:-2, 2:] | p[2:, :-2] | p[2:, 2:]
    return out


def shrink(m, corners):
    p = np.pad(m, 1)
    out = p[1:-1, 1:-1] & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    if corners:
        out = out & p[:-2, :-2] & p[:-2, 2:] & p[2:, :-2] & p[2:, 2:]
    return out


def grow(m, r):
    for i in range(max(1, int(round(r * View.Z)))):
        m = spread(m, i % 2 == 1)
    return m


def pixels(units):
    if units == 0:
        return 0
    return int(math.copysign(max(1, round(abs(units) * View.Z)), units))


def shift(m, dx, dy):
    px, py = pixels(dx), pixels(dy)
    out = blank()
    h, w = m.shape
    out[max(0, py):h + min(0, py), max(0, px):w + min(0, px)] = m[max(0, -py):h - max(0, py), max(0, -px):w - max(0, px)]
    return out


def both(a, b):
    return a & b


def minus(a, b):
    return a & ~b


def either(a, b):
    return a | b


def clamp(v, lo=0.0, hi=1.0):
    return max(lo, min(hi, v))


# ---------------------------------------------------------------- paint

def tone(ramp, index):
    return RAMPS[ramp][int(clamp(index, 0, len(RAMPS[ramp]) - 1))]


def paint(im, m, colour):
    """Flat colour where the mask is. A colour that is partly clear is laid over what is there."""
    value = colour if isinstance(colour, tuple) else INK[colour]
    if value[3] == 255:
        im[m] = value
        return
    a = value[3] / 255.0
    under = im[m].astype(np.float32)
    under_a = under[:, 3:4] / 255.0
    out_a = a + under_a * (1 - a)
    colour_out = (np.array(value[:3], np.float32) * a + under[:, :3] * under_a * (1 - a)) / np.maximum(out_a, 1e-6)
    im[m] = np.concatenate([colour_out, out_a * 255.0], axis=1).astype(np.uint8)


def height(m, deep):
    """
    How far each pixel of a shape stands out: nothing at its edge, rising round to its full height `deep` pixels in.
    The distance to the edge is measured as the crow flies, so a round shape is lit round and not in facets.
    """
    padded = np.pad(m, 1)
    edge = np.argwhere(spread(padded, False) & ~padded).astype(np.float32)
    inside = np.argwhere(padded)
    far = np.zeros(padded.shape, np.float32)
    if len(inside) and len(edge):
        points = inside.astype(np.float32)
        nearest = np.full(len(points), 1e9, np.float32)
        for start in range(0, len(edge), 256):
            some = edge[start:start + 256]
            apart = (points[:, None, 0] - some[None, :, 0]) ** 2 + (points[:, None, 1] - some[None, :, 1]) ** 2
            nearest = np.minimum(nearest, apart.min(axis=1))
        far[inside[:, 0], inside[:, 1]] = np.sqrt(nearest)
    far = far[1:-1, 1:-1]
    # no deeper than the shape is thick: a thin piece is a rounded rod, not a ridge with a light side and a dark side
    deep = max(1.0, min(float(deep), float(far.max())))
    z = np.sin(np.clip(far / deep, 0, 1) * (math.pi / 2)) * deep
    for _ in range(2 if deep > 3 else 1):
        p = np.pad(z, 1, mode='edge')
        z = (p[:-2, :-2] + p[:-2, 1:-1] + p[:-2, 2:] + p[1:-1, :-2] + p[1:-1, 1:-1] + p[1:-1, 2:] + p[2:, :-2] + p[2:, 1:-1] + p[2:, 2:]) / 9.0
    return z * m


def form(im, m, ramp, depth=12, out=True, shadow=None, glow=None, gain=5.0, dither=0.035, r=2):
    """
    One solid piece of her. An outline in a dark tone of the material, then its surface: as round as `depth` says, lit
    from the top left, cut into the tones of the material with a dither where two tones meet. `shadow` is where
    something else keeps the light off it and `glow` where it catches more.
    """
    if not m.any():
        return
    if out:
        im[grow(m, r)] = OUT[ramp]
    deep = max(1, int(round(depth * View.Z)))
    z = height(m, deep)
    gy, gx = np.gradient(z)
    normal = np.dstack([-gx, -gy, np.ones_like(z)])
    normal /= np.linalg.norm(normal, axis=2, keepdims=True)
    light = np.clip(normal @ LIGHT, 0, 1)
    if shadow is not None:
        light = np.where(shadow, light * 0.6 - 0.06, light)
    if glow is not None:
        light = np.where(glow, light + 0.22, light)
    tones = TONES[ramp]
    grain = np.tile(BAYER, (m.shape[0] // 4 + 1, m.shape[1] // 4 + 1))[:m.shape[0], :m.shape[1]]
    index = np.clip(np.floor((light - FLAT + grain * dither) * gain + BASE.get(ramp, 2) + 0.5), 0, len(tones) - 1).astype(int)
    im[m] = tones[index][m]


def cast(m, dx, dy):
    """A shape moved to where its shadow falls."""
    return shift(m, dx * SIDE, dy)


def deepen(im, m, ramp, steps=1):
    """One piece throws its shadow on another: where the mask is, every tone of that material goes down a step."""
    before = im.copy()
    tones = RAMPS[ramp]
    for i, t in enumerate(tones):
        hit = m & (before[..., 0] == t[0]) & (before[..., 1] == t[1]) & (before[..., 2] == t[2]) & (before[..., 3] == 255)
        im[hit] = tones[max(0, i - steps)]


def crease(im, m, ramp, index):
    """A fold, a seam or a strand: one tone of the material where the mask is."""
    im[m] = tone(ramp, index)


def cross(im, x, y, t=None):
    """A small white cross stitch, three pixels each way."""
    px, py = place([(x, y)], t)[0]
    px, py = int(round(px)), int(round(py))
    for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)):
        if 0 <= px + dx < View.W and 0 <= py + dy < View.H:
            im[py + dy, px + dx] = INK['stitch']


class Layers(dict):
    """Her parts, each on its own sheet of glass."""

    def use(self, name):
        if name not in self:
            self[name] = np.zeros((View.H, View.W, 4), np.uint8)
        return self[name]


# ---------------------------------------------------------------- the rig

# Each arm: elbow, wrist and how the hand is held. The left one of each pair is the one on the left of the picture.
ARMS = {
    'chest': (((-50, 160), (-29, 149), 'flat'), ((44, 164), (47, 211), 'relaxed')),
    'clasp': (((-43, 162), (-10, 211), 'fist'), ((43, 162), (10, 211), 'fist')),
    'cheek': (((-48, 152), (-34, 108), 'flat'), ((60, 160), (41, 197), 'fist')),
    'side': (((-44, 164), (-47, 211), 'relaxed'), ((44, 164), (47, 211), 'relaxed')),
    'wave': (((-44, 164), (-47, 211), 'relaxed'), ((56, 134), (67, 90), 'flat')),
    'hips': (((-59, 158), (-40, 197), 'fist'), ((59, 158), (40, 197), 'fist')),
    'think': (((-42, 168), (15, 181), 'fist'), ((44, 152), (22, 107), 'flat')),
    'cheer': (((-47, 152), (-31, 122), 'fist'), ((47, 152), (31, 122), 'fist')),
    # the second beat of a wave and of a cheer, a stretch on waking and a hand over a yawn
    'wave2': (((-44, 164), (-47, 211), 'relaxed'), ((56, 134), (54, 88), 'flat')),
    'cheer2': (((-49, 147), (-35, 113), 'fist'), ((49, 147), (35, 113), 'fist')),
    'stretch': (((-52, 100), (-40, 58), 'fist'), ((52, 100), (40, 58), 'fist')),
    'yawn': (((-44, 164), (-47, 211), 'relaxed'), ((44, 150), (14, 90), 'flat')),
}
LEGS = ('thigh_highs', 'tights', 'socks', 'bare')
BOTTOMS = ('skirt', 'skirt_short', 'skirt_long', 'shorts')
EYES = ('half', 'open', 'wide', 'happy', 'closed', 'wink')
SEEING = ('half', 'open', 'wide', 'wink')
MOUTHS = ('smug', 'smile', 'open', 'small', 'o', 'pout', 'flat', 'wavy', 'grin')
BROWS = ('neutral', 'worried', 'raised', 'stern')
EMOTES = ('heart', 'sweat', 'exclaim', 'question', 'dots', 'battery', 'note')

LEG_L = [(-47, 238), (-51, 262), (-48, 290), (-41, 318), (-33, 340), (-32, 352), (-35, 372), (-35, 392), (-30, 416),
         (-25, 436), (-25, 448), (-11, 448), (-10, 436), (-8, 414), (-5, 390), (-6, 366), (-7, 350), (-5, 336), (-2, 310),
         (0, 280), (0, 250), (-1, 238)]
LEG_R = [(47, 238), (51, 262), (48, 290), (42, 318), (35, 338), (36, 352), (40, 372), (41, 392), (38, 416), (35, 436),
         (36, 448), (22, 448), (22, 436), (18, 414), (13, 390), (10, 366), (8, 350), (7, 336), (3, 310), (0, 280),
         (-1, 250), (0, 238)]
SHOE_L = [(-31, 444), (-8, 444), (-5, 455), (-6, 466), (-35, 466), (-41, 460), (-37, 450)]
SHOE_R = [(19, 444), (38, 444), (49, 455), (52, 466), (22, 466), (17, 458)]

# Her hair is many locks. Each: the points it follows, and how wide it is at the root.
BACK_LOCKS = (
    ([(-38, 72), (-52, 120), (-62, 170), (-66, 208), (-80, 230)], 9), ([(-40, 90), (-50, 150), (-56, 200), (-58, 238), (-50, 262)], 10),
    ([(-34, 110), (-42, 170), (-46, 220), (-48, 250), (-62, 270)], 9), ([(-24, 130), (-30, 190), (-33, 236), (-29, 264)], 9),
    ([(-45, 96), (-56, 118), (-70, 124)], 6), ([(-57, 158), (-67, 180), (-81, 184)], 5),
    ([(38, 72), (53, 120), (62, 170), (65, 212), (77, 236)], 9), ([(40, 90), (51, 150), (56, 200), (57, 240), (51, 266)], 10),
    ([(34, 110), (43, 170), (46, 220), (47, 250), (59, 268)], 9), ([(24, 130), (30, 190), (32, 236), (30, 262)], 9),
    ([(46, 100), (58, 120), (71, 122)], 6), ([(58, 164), (68, 186), (80, 192)], 5),
)
FRINGE_LOCKS = (
    # the two that frame her face
    ([(-27, 37), (-32, 49), (-33, 62), (-30, 76)], 6), ([(27, 37), (32, 49), (34, 62), (31, 77)], 6),
    # her fringe, cut straight across at her brows
    ([(-24, 30), (-27, 42), (-25, 53)], 6), ([(24, 30), (27, 42), (26, 54)], 6),
    ([(-15, 28), (-18, 40), (-16, 54)], 6), ([(15, 28), (18, 40), (17, 53)], 6),
    ([(-7, 28), (-9, 40), (-8, 53)], 5.5), ([(7, 28), (9, 40), (9, 54)], 5.5),
    # and the one lock that falls between her eyes
    ([(0, 28), (-1, 42), (0, 59)], 5),
)
# Her hair as it falls down her back when she is seen from behind: narrower than the mass that shows round her from the front.
FALL_BEHIND = [(0, 21), (20, 24), (31, 37), (35, 60), (39, 100), (41, 140), (40, 180), (35, 212), (25, 234), (11, 246), (0, 250),
               (-11, 246), (-25, 234), (-35, 212), (-40, 180), (-41, 140), (-39, 100), (-35, 60), (-31, 37), (-20, 24)]
TOP_LOCKS = (([(-3, 24), (3, 18), (12, 15.5)], 3), ([(9, 23), (18, 19.5), (25, 22)], 2.5))
SIDE_LOCKS = (([(-33, 47), (-38, 80), (-37, 112), (-33, 136), (-40, 152)], 6.5), ([(33, 47), (39, 80), (38, 110), (35, 132), (44, 147)], 6.5))


def front(p):
    """Draws her facing us. Returns her parts, each on its own layer, in the order the game stacks them."""
    L = Layers()
    hip = -4
    drop = 2.0
    behind = p.get('behind', False)

    def body(x, y):
        k = clamp((y - 100) / 140.0)
        up = clamp((190 - y) / 80.0)
        return x + hip * k, y + drop * (x / 36.0) * up

    lean = p.get('lean', 0.0)

    def leg(x, y):
        # `lean` carries her feet to one side: lying down, it is what lets her legs rest on the ground
        return x + hip * clamp((440 - y) / 200.0) + lean * clamp((y - 238) / 228.0), y

    def head(x, y):
        return x, y

    def hair(x, y):
        k = clamp((y - 90) / 200.0)
        bx, by = body(x, y)
        return x * (1 - k) + bx * k - 2.8 * k * k, y * (1 - k) + by * k

    def hang(x, y, sway, lift, top, reach):
        """Hair in motion: the further down a lock, the further it is carried to the side or thrown up, spreading as it rises."""
        w = clamp((y - top) / float(reach)) ** 1.4
        out = 1 if x > 0 else -1 if x < 0 else 0
        return x + sway * w + out * max(0.0, lift) * 0.45 * w, y - lift * w

    back_sway, back_lift = p.get('back', 0.0), p.get('back_lift', 0.0)
    front_sway, front_lift = p.get('front_sway', 0.0), p.get('front_lift', 0.0)

    def back_hair(x, y):
        return hair(*hang(x, y, back_sway, back_lift, 70, 180))

    def side_lock(x, y):
        return hair(*hang(x, y, front_sway, front_lift, 50, 100))

    def top_lock(x, y):
        k = clamp((24 - y) / 9.0)
        return x + front_sway * 0.3 * k, y - front_lift * 0.5 * k

    # --- hair behind everything: a mass, and long locks over it whose ends flick away from her
    im = L.use('hair_back')
    mass = [(0, 21), (20, 24), (31, 38), (36, 62), (44, 100), (51, 140), (56, 180), (54, 214), (44, 236), (26, 246),
            (0, 248), (-26, 246), (-44, 236), (-54, 214), (-56, 180), (-51, 140), (-44, 100), (-36, 62), (-31, 38), (-20, 24)]
    body_of_hair = mask(spline(mass, 5), back_hair)
    locks = [mask(strand(points, wide), back_hair) for points, wide in BACK_LOCKS]
    whole = body_of_hair
    for m in locks:
        whole = whole | m
    im[grow(whole, 2)] = OUT['hair']
    form(im, body_of_hair, 'hair', depth=26, out=False, shadow=mask(ell(0, 150, 46, 110), back_hair))
    for m, (points, wide) in zip(locks, BACK_LOCKS):
        im[grow(m, 1) & whole & ~m] = tone('hair', 0)
        form(im, m, 'hair', depth=wide * 1.6, out=False)
    for sx in (-1, 1):
        crease(im, body_of_hair & line([(sx * 46, 80), (sx * 50, 140), (sx * 53, 200)], 1.5, back_hair), 'hair', 1)

    # --- legs, what she wears on them, shoes
    im = L.use('legs')
    wear = p.get('legs', 'thigh_highs')
    stance = p.get('legs_frame', 'stand')
    top_of = {'thigh_highs': 300, 'socks': 358, 'tights': 0, 'bare': FLOOR + 10}[wear]
    cloth = 'sheer' if wear == 'tights' else 'sock'

    def lifted(side):
        return (stance == 'step_l' and side < 0) or (stance == 'step_r' and side > 0)

    def raised(side, y):
        """How far up this part of a leg is carried when its foot is lifted for a step."""
        return 9.0 * clamp((y - 322) / 60.0) if lifted(side) else 0.0

    def leg_of(side):
        def to(x, y):
            if stance == 'land':
                # she has just come down: her thighs take it, a little wider and a little lower
                k = clamp((330 - y) / 90.0)
                x, y = x * (1 + 0.035 * k), y + 2.0 * k
            return leg(x, y - raised(side, y))
        return to

    limbs = [mask(spline(pts, 5), leg_of(side)) for pts, side in ((LEG_R, 1), (LEG_L, -1))]
    thighs = limbs[0] | limbs[1]
    # the leg nearer the light throws a line of shade on the other where they meet
    shade_r = cast(limbs[1], 6, 0) & ~limbs[1] if SIDE > 0 else None
    shade_l = cast(limbs[0], 6, 0) & ~limbs[0] if SIDE < 0 else None
    for m, shoe, side, shade in ((limbs[0], SHOE_R, 1, shade_r), (limbs[1], SHOE_L, -1, shade_l)):
        form(im, m, 'skin', depth=20, gain=2.6, dither=0.0, shadow=shade)
        if behind:
            row = int((350 - raised(side, 350)) * View.Z + View.OY)
            xs = np.flatnonzero(m[row])
            if len(xs) > 6:
                middle = (xs[0] + xs[-1]) // 2
                im[row, middle - 2:middle + 3] = tone('skin', 1)
        if wear != 'bare':
            sock_top = top_of - raised(side, top_of)
            sock = m & band(sock_top, FLOOR)
            im[grow(sock, 2) & band(sock_top - 2, FLOOR)] = OUT[cloth]
            form(im, sock, cloth, depth=20, out=False, shadow=shade)
            # a line of light down the shin and the thigh, where the weave shines
            for y in range(View.H):
                xs = np.flatnonzero(sock[y])
                if len(xs) > 6:
                    if behind:
                        im[y, (xs[0] + xs[-1]) // 2] = tone(cloth, 3)
                    else:
                        im[y, xs[0] + max(2, len(xs) // 4)] = tone(cloth, 4)
            if wear != 'tights':
                top = m & band(sock_top, sock_top + 6)
                ribs = (np.arange(View.W)[None, :] % 2 == 0) & top
                im[top] = tone(cloth, 3)
                im[ribs] = tone(cloth, 2)
                im[m & band(sock_top + 7, sock_top + 8)] = tone(cloth, 0)
        s = mask(spline(shoe, 4), leg_of(side))
        form(im, s, 'shoe', depth=9)
        crease(im, s & band(446 - raised(side, 446), 448 - raised(side, 448)), 'shoe', 4)

    # --- skirt or shorts
    im = L.use('bottom')
    kind = p.get('bottom', 'skirt')
    if kind == 'shorts':
        shorts = mask(spline([(-25, 198), (25, 198), (29, 206), (36, 216), (44, 228), (50, 240), (54, 252), (53, 262), (26, 264),
                              (4, 258), (0, 250), (-4, 258), (-26, 264), (-53, 262), (-54, 252), (-50, 240), (-44, 228), (-36, 216),
                              (-29, 206)], 4), body)
        garment = shorts
        form(im, shorts, 'skirt', depth=26)
        crease(im, shorts & line([(0, 204), (0, 250)], 1.5, body), 'skirt', 0)
        for sx in (-1, 1):
            crease(im, shorts & line([(sx * 14, 204), (sx * 22, 214), (sx * 34, 216)], 1.5, body), 'skirt', 0)
        if behind:
            for sx in (-1, 1):
                crease(im, shorts & line([(sx * 5, 247), (sx * 22, 253), (sx * 40, 246)], 1.5, body), 'skirt', 0)
        cuff = shorts & ~shift(shorts, 0, -5)
        im[cuff] = tone('frill', 2)
        im[cuff & shift(cuff, 0, -2)] = tone('frill', 3)
    else:
        longer = {'skirt': -16, 'skirt_short': -33, 'skirt_long': 74}[kind]
        wide = {'skirt': 0.98, 'skirt_short': 0.93, 'skirt_long': 1.02}[kind]
        flank = [(25, 198, 0), (29, 206, 0.08), (36, 216, 0.2), (44, 228, 0.35), (51, 241, 0.5), (57, 255, 0.67), (61, 269, 0.83), (65, 284, 1)]
        hem = [(52, 293, 1), (39, 287, 1), (26, 295, 1), (13, 289, 1), (0, 296, 1), (-13, 289, 1), (-26, 295, 1), (-39, 287, 1), (-52, 293, 1)]
        skirt_pts = flank + hem + [(-x, y, e) for x, y, e in reversed(flank)]
        first = len(flank)
        # it swings from the waist: the hem is carried furthest, and it flares as it lifts
        swing, lift = p.get('skirt_sway', 0.0), p.get('skirt_lift', 0.0)
        skirt_xy = [((x * (1 + (wide - 1) * e) - 2 * e) * (1 + 0.035 * lift * e) + swing * e * e, y + longer * e - lift * e * e)
                    for x, y, e in skirt_pts]
        skirt = mask(skirt_xy, body)
        garment = skirt
        folds, ridges = blank(), blank()
        for valley, peak in ((first + 1, first), (first + 3, first + 2), (first + 5, first + 4), (first + 7, first + 6)):
            vx, vy = skirt_xy[valley]
            px, py = skirt_xy[peak]
            folds |= mask([(vx * 0.45, 204), (vx, vy), (px, py)], body)
            ridges |= line([(px * 0.42, 206), (px, py - 6)], 1, body)
        for other in (first + 8, first + 9):
            px, py = skirt_xy[other]
            ridges |= line([(px * 0.42, 206), (px, py - 6)], 1, body)
        form(im, skirt, 'skirt', depth=34, shadow=folds | band(196, 207), glow=ridges & ~folds)
        lace = skirt & ~shift(skirt, 0, -5)
        im[lace] = tone('frill', 2)
        im[lace & shift(lace, 0, -2)] = tone('frill', 4)
        im[lace & ~shift(lace, 0, 2) & (np.arange(View.W)[None, :] % 2 == 0)] = tone('skirt', 1)
        if not behind:
            cross(im, 0, 213, body)

    # what she wears keeps the light off the top of her legs. The legs are a picture of their own, so the shade is laid over them
    bare = thighs & ~garment
    paint(im, bare & shift(garment, 0, 9), 'shade_l')
    paint(im, bare & shift(garment, 0, 5), 'shade')

    # --- blouse, waistband and neck, and the arm behind her
    im = L.use('top')
    side_hair = blank()
    for points, wide in SIDE_LOCKS:
        side_hair |= mask(strand(points, wide), hair)
    hair_shade = cast(side_hair, 3, 4)
    arms = ARMS[p.get('arms', 'chest')]
    tail_l = mask([(-5, 114), (-16, 137), (-9, 142), (-1, 120)], body)
    tail_r = mask([(5, 114), (15, 141), (8, 144), (1, 120)], body)
    wing = [(-3, 106), (-14, 97), (-27, 94), (-32, 104), (-30, 118), (-22, 124), (-10, 119), (-3, 115)]
    wing_l, wing_r = mask(spline(wing, 4), body), mask(spline(mirror(wing), 4), body)
    bow = tail_l | tail_r | wing_l | wing_r
    torso_pts = [(-9, 99), (-24, 103), (-36, 111), (-36, 130), (-31, 160), (-22, 186), (22, 186), (31, 160), (36, 130),
                 (36, 111), (24, 103), (9, 99)]
    torso = mask(torso_pts, body)
    waist = mask([(-22, 183), (22, 183), (26, 203), (-26, 203)], body)

    def seam(sx, dx=0.0, dy=0.0):
        return [(sx * 12 + dx, 118 + dy), (sx * 20 + dx, 134 + dy), (sx * 25 + dx, 151 + dy), (sx * 22 + dx, 170 + dy), (sx * 17 + dx, 184 + dy)]

    form(im, torso, 'blouse', depth=22, shadow=cast(bow, 2, 5) | hair_shade)
    for sx in (-1, 1):
        crease(im, torso & line(seam(sx), 1.5, body), 'dark', 1)
    draw_sleeve(im, 1, arms[1], body)
    form(im, waist, 'dark', depth=10)
    for x in (-13, 13):
        for y in (189, 197):
            px, py = place([(x, y)], body)[0]
            im[int(py), int(px)] = tone('dark', 4)
    for y in (188, 193, 198):
        crease(im, line([(-4, y - 2), (4, y + 2)], 1, body) | line([(4, y - 2), (-4, y + 2)], 1, body), 'frill', 3)
    neck = mask([(-8, 80), (8, 80), (9, 102), (-9, 102)], body)
    face_pts = [(-24, 40), (-26, 54), (-25, 66), (-19, 78), (-9, 86), (0, 89.5), (9, 86), (19, 78), (25, 66), (26, 54),
                (24, 40), (14, 28), (0, 25), (-14, 28)]
    face = mask(spline(face_pts, 6), head)
    im[grow(neck, 2)] = OUT['skin']
    im[neck] = INK['under']                                 # all of it is under her chin, out of the light

    # --- her bust, a picture of its own so that it can move by itself: lifted, at rest, or come down a pixel or two.
    # Coming down it spreads a little and going up it draws in, the way a soft weight does.
    im = L.use('bust')
    down = p.get('bust', 0)
    aside = p.get('bust_x', 0.0)
    cy = 151 + 2.0 * down
    rx, ry = (20 + 0.5 * down, 21.5 - 0.6 * down) if down > 0 else (20 + 0.4 * down, 21.5 - 0.8 * down)
    rest = [mask(ell(sx * 20.5, 151, 20, 21.5), body) for sx in (-1, 1)]
    busts = [mask(ell(sx * 20.5 + aside, cy, rx, ry), body) for sx in (-1, 1)]
    for m, sx in zip(busts, (-1, 1)):
        im[grow(m, 2) & band(147 + 2.0 * down, FLOOR)] = OUT['blouse']
        im[shift(m, 0, 7) & ~(busts[0] | busts[1]) & torso & ~waist] = tone('blouse', 1)
        form(im, m, 'blouse', depth=30, out=False, shadow=cast(bow, 2, 5) & band(0, 150) | hair_shade)
        crease(im, m & line(seam(sx, aside, 2.0 * down), 1.5, body), 'dark', 1)
    for y in (144, 158, 172):
        px, py = place([(aside * 0.5, y + 2.0 * down)], body)[0]
        im[int(py), int(px)] = tone('dark', 0)
        im[int(py) - 1, int(px)] = tone('blouse', 4)

    # --- her collar, bow and bell
    im = L.use('collar')
    flap = [(-8, 100), (-26, 104), (-34, 116), (-29, 131), (-14, 120), (-5, 111)]
    for pts, sx in ((flap, -1), (mirror(flap), 1)):
        form(im, mask(pts, body), 'dark', depth=8)
        cross(im, sx * 26, 118, body)
    for m in (tail_l, tail_r):
        form(im, m, 'bow', depth=6)
    for m, sx in ((wing_l, -1), (wing_r, 1)):
        form(im, m, 'bow', depth=14)
        crease(im, m & (line([(sx * 6, 110), (sx * 24, 101)], 1, body) | line([(sx * 6, 112), (sx * 25, 118)], 1, body)), 'bow', 0)
        crease(im, m & line([(sx * 12, 100), (sx * 26, 97)], 1, body), 'bow', 4)
    form(im, mask(ell(0, 110, 5.5, 7), body), 'bow', depth=8)
    bell = mask(ell(0, 129, 8, 8), body)
    form(im, bell, 'bell', depth=10)
    crease(im, bell & line([(0, 132), (0, 138)], 1.5, body), 'bell', 0)

    # --- the arm in front of her, and the shade it throws on her blouse
    im = L.use('arm')
    draw_sleeve(im, -1, arms[0], body, casts=torso | rest[0] | rest[1])

    if behind:
        # --- seen from behind: her blouse and waistband, both arms at her sides, and her collar across her shoulders
        im = L.use('top_back')
        form(im, torso, 'blouse', depth=22)
        crease(im, torso & line([(0, 106), (0, 184)], 1.5, body), 'blouse', 1)
        for side, arm in ((1, ARMS['side'][1]), (-1, ARMS['side'][0])):
            draw_sleeve(im, side, arm, body)
        form(im, waist, 'dark', depth=10)
        for y in (188, 193, 198):
            crease(im, line([(-4, y - 2), (4, y + 2)], 1, body) | line([(4, y - 2), (-4, y + 2)], 1, body), 'frill', 3)
        im[grow(neck, 2)] = OUT['skin']
        im[neck] = INK['under']
        cape = mask(spline([(-9, 98), (-26, 102), (-35, 115), (-28, 128), (-14, 123), (0, 126), (14, 123), (28, 128), (35, 115), (26, 102),
                            (9, 98)], 4), body)
        form(im, cape, 'dark', depth=8)
        im[cape & ~shift(cape, 0, -2)] = tone('dark', 4)
        for sx in (-1, 1):
            cross(im, sx * 26, 117, body)
        im = L.use('hand_back')
        for side, arm in ((1, ARMS['side'][1]), (-1, ARMS['side'][0])):
            draw_hand(im, side, arm, body)

    # --- her hair in front, worked out first because it shades her face
    crown = mask(spline([(-33, 49), (-34, 39), (-31, 30), (-24, 24), (-13, 20.5), (0, 19.5), (13, 20.5), (24, 24), (31, 30), (34, 39), (33, 49), (30, 51),
                         (15, 50), (0, 50), (-15, 50), (-30, 51)], 5), head)
    fringe_masks = [mask(strand(points, wide), head) for points, wide in FRINGE_LOCKS]
    top_masks = [mask(strand(points, wide, tip=0.4), top_lock) for points, wide in TOP_LOCKS]
    fringe = crown
    for m in fringe_masks:
        fringe = fringe | m

    if behind:
        # --- seen from behind her hair is all there is of her head: the crown, then the fall of it down her back, drawn in
        # towards its ends so that her arms and her hips show beside it, with its locks over it
        im = L.use('hair_behind')
        fall = mask(spline(FALL_BEHIND, 5), back_hair) | crown
        strands = [mask(strand([(x * 0.8, y) for x, y in points], wide * 0.9), back_hair) for points, wide in BACK_LOCKS]
        every = fall
        for m in strands + top_masks:
            every = every | m
        im[grow(every, 2)] = OUT['hair']
        form(im, fall, 'hair', depth=20, out=False)
        # where her head ends and her hair hangs free
        crease(im, fall & line([(-30, 60), (-17, 68), (0, 71), (17, 68), (30, 60)], 2, head), 'hair', 2)
        # strands running down it, darker and lighter by turns, gathering towards the ends
        for x0, x1, shade_of in ((-27, -30, 1), (-19, -19, 4), (-11, -12, 2), (-4, -4, 1), (3, 3, 4), (10, 10, 2), (18, 18, 1), (26, 28, 2)):
            crease(im, fall & line([(x0, 38), (x0 * 1.25, 120), (x1 * 1.1, 190), (x1 * 0.45, 240)], 1.5, back_hair), 'hair', shade_of)
        for m in top_masks:
            form(im, m, 'hair', depth=5, out=False)
        for m, (points, wide) in zip(strands, BACK_LOCKS):
            im[grow(m, 1) & every & ~m] = tone('hair', 0)
            form(im, m, 'hair', depth=wide * 1.5, out=False)
        gloss = line([(-24, 41), (-16, 34.5), (0, 32), (16, 34.5), (24, 41)], 4, head)
        for x in (-12, 7, 20):
            gloss = gloss & ~line([(x, 24), (x + 1, 46)], 3, head)
        paint(L.use('shine_back'), gloss & crown, 'gloss')

    # --- her face: skin, then eyes, irises and mouth each on their own layer so they can change by themselves
    im = L.use('head')
    im[grow(face, 2)] = OUT['skin']
    im[face] = tone('skin', 3)
    im[face & ~shift(face, -4 * SIDE, -4)] = tone('skin', 2)      # the far side of her jaw, away from the light
    paint(im, face & cast(fringe, 2, 4), 'cast')          # her fringe keeps the light off her brow
    draw_cheeks(im, p.get('blush', 1) > 1)
    draw_eyes(L, p.get('eyes', 'half'), fringe, p.get('gaze', 0))
    draw_mouth(L.use('mouth'), p.get('mouth', 'smug'))

    # --- hair in front: the long locks beside her face, the crown, the fringe lock by lock, and loose strands on top
    im = L.use('hair_front')
    for points, wide in SIDE_LOCKS:
        m = mask(strand(points, wide), side_lock)
        form(im, m, 'hair', depth=wide * 1.6)
    whole = fringe
    for m in top_masks:
        whole = whole | m
    im[grow(whole, 2)] = OUT['hair']
    form(im, crown, 'hair', depth=30, out=False)
    for m in top_masks:
        form(im, m, 'hair', depth=5, out=False)
    for m, (points, wide) in zip(fringe_masks, FRINGE_LOCKS):
        im[grow(m, 1) & fringe & ~m & band(40, FLOOR)] = tone('hair', 0)
        form(im, m, 'hair', depth=wide * 1.6, out=False)
    stamp(im, CLIP_BIG, 68, 17, {'X': (16, 16, 20, 255), 'x': (66, 66, 82, 255)})
    stamp(im, CLIP_SMALL, 75, 27, {'X': (16, 16, 20, 255), 'x': (66, 66, 82, 255)})
    im = L.use('brows')
    kind = p.get('brows', 'neutral')
    for flip, left in ((False, 49), (True, 65)):
        stamp(im, BROWS_PIXELS.get(kind, BROWS_PIXELS['neutral']), left, 22 if kind == 'raised' else 23, {'D': 'brow'}, flip)

    # --- her hands, over the hair, so a hand at her cheek is in front of it
    im = L.use('hand')
    for side, arm in ((1, arms[1]), (-1, arms[0])):
        draw_hand(im, side, arm, body)

    # --- light on the hair, and the little picture over her head
    im = L.use('shine')
    shine = line([(-24, 41), (-16, 34.5), (0, 32), (16, 34.5), (24, 41)], 4, head)
    for x in (-12, 7, 20):
        shine = shine & ~line([(x, 24), (x + 1, 46)], 3, head)
    paint(im, shine & crown, 'gloss')
    draw_emote(L.use('emote'), p.get('emote'))
    return L


def arm_line(side, arm):
    elbow, wrist, style = arm
    shoulder = (side * 35, 114)
    length = math.hypot(wrist[0] - elbow[0], wrist[1] - elbow[1]) or 1.0
    return shoulder, elbow, wrist, style, ((wrist[0] - elbow[0]) / length, (wrist[1] - elbow[1]) / length)


def draw_sleeve(im, side, arm, body, casts=None):
    shoulder, elbow, wrist, style, (ux, uy) = arm_line(side, arm)
    sleeve = mask(cap(shoulder, 9.5, elbow, 8), body) | mask(cap(elbow, 8, wrist, 6.2), body) | mask(ell(shoulder[0], shoulder[1], 11, 10), body)
    if casts is not None:
        # the arm in front throws its shadow on her blouse. The blouse is another picture, so the shade is laid over it
        paint(im, cast(sleeve, 3, 5) & ~sleeve & casts, 'shade_l')
    form(im, sleeve, 'dark', depth=14)
    # the cloth bunches at the elbow
    for back in (3, 7):
        ex, ey = elbow[0] - ux * back, elbow[1] - uy * back
        crease(im, sleeve & line([(ex - uy * 5, ey + ux * 5), (ex + uy * 2, ey - ux * 2)], 1, body), 'dark', 0)
    cross(im, (shoulder[0] + elbow[0]) / 2, (shoulder[1] + elbow[1]) / 2, body)
    form(im, mask(cap((wrist[0] - ux * 3, wrist[1] - uy * 3), 7.0, (wrist[0], wrist[1]), 7.0), body), 'blouse', depth=6)


def draw_hand(im, side, arm, body):
    shoulder, elbow, wrist, style, (ux, uy) = arm_line(side, arm)
    centre = (wrist[0] + ux * 7, wrist[1] + uy * 7)
    angle = math.degrees(math.atan2(uy, ux))
    if style == 'fist':
        form(im, mask(ell(centre[0], centre[1], 8.5, 7, angle), body), 'skin', depth=8, gain=2.4, dither=0.0)
        return
    turns = (-24, -8, 8, 24) if style == 'flat' else (-12, -4, 4, 12)
    reach = (9, 11, 10.5, 8.5) if style == 'flat' else (6, 7.5, 7, 5.5)
    for turn, far in zip(turns, reach):
        a = math.radians(angle + turn)
        root = (centre[0] + math.cos(a) * 3, centre[1] + math.sin(a) * 3)
        tip = (centre[0] + math.cos(a) * (5 + far), centre[1] + math.sin(a) * (5 + far))
        form(im, mask(cap(root, 2.4, tip, 2.0), body), 'skin', depth=3, gain=2.4, dither=0.0, r=1)
    a = math.radians(angle - side * 70)
    form(im, mask(cap(centre, 2.6, (centre[0] + math.cos(a) * 9, centre[1] + math.sin(a) * 9), 2.2), body), 'skin', depth=3, gain=2.4, dither=0.0, r=1)
    form(im, mask(ell(centre[0], centre[1], 7, 6, angle), body), 'skin', depth=7, gain=2.4, dither=0.0, r=1)


# Her face is placed pixel by pixel. Shrinking drawn shapes to this size gives mush; these are the pixels meant.
# Her eyes are narrow and heavy-lidded, the lash thick and winged at the outer corner. Each is drawn as the eye on our left
# and turned over for the other. K lash, W white of the eye, D the shaded top of the iris, I iris, P pupil, H the light in
# the eye, L the lit lower rim, s her lower lid.
EYE_PIXELS = {
    'half': ("K........", ".KKKKKKKK", "KKWDDDDDW", ".KWIHPPIW", "...LLLLL.", "...sssss.", "........."),
    'open': ("KKKKKKKKK", "KKWDDDDDW", ".KWIHPPIW", "..WIIPPIW", "...LLLLL.", "...sssss.", "........."),
    'wide': ("..KKKKKK.", ".KWWWWWWK", "K.WDPPDW.", "..WHPPIW.", "..WIIILW.", "..WWWWWW.", "...ssss.."),
    'happy': (".........", ".........", "..KKKKK..", ".KK...KK.", "K.......K", ".........", "........."),
    'closed': (".........", ".........", ".........", "K.......K", ".KK...KK.", "..KKKKK..", "........."),
}
# Her mouth. M is the dark inside of it, T her tongue and W a tooth.
MOUTH_PIXELS = {
    'smug': ("..........", "..........", "..K..K..K.", "...KK.KK.."),
    'smile': ("..........", "..........", ".K......K.", "..KKKKKK..", "......W..."),
    'open': ("..........", "..........", ".KKKKKKKK.", ".KMWMMMMK.", "..KMTTMK..", "...KKKK..."),
    'small': ("..........", "..........", "...KKKK...", "...KMMK...", "....KK...."),
    'o': ("..........", "..........", "....KK....", "...KMMK...", "...KMMK...", "....KK...."),
    'pout': ("..........", "..........", "..........", "...KKKK...", "..K....K.."),
    'flat': ("..........", "..........", "..........", "..KKKKKK.."),
    'wavy': ("..........", "..........", "..........", ".K..KK..K.", "..KK..KK.."),
    'grin': ("..........", "..........", ".KKKKKKKK.", ".KWWWWWWK.", "..KKKKKK.."),
}
BROWS_PIXELS = {
    'neutral': (".DDDDDD",),
    'raised': (".DDDDDD",),
    'worried': ("....DDD", "DDDD..."),
    'stern': ("DDDD...", "....DDD"),
}
# The flush under her eyes. She always has a little; "blush" is the drunk one, and it runs across her nose.
# p the flush, q where it fades.
BLUSH = {'plain': ("..qppq..", "...qq..."), 'blush': (".qppppq.", "qppppppq", ".qqppqq.")}
# The black cross clips in her hair, as rows of pixels: X is the clip and x its lit edge.
CLIP_BIG = ("..xX..", "..XX..", "xXXXXX", "XXXXXX", "..XX..", "..XX..")
CLIP_SMALL = (".x.", "xXX", ".X.")


def stamp(im, rows, left, top, legend, flip=False, hidden=None):
    """Pixels placed by hand: each letter is one pixel in the colour the legend gives it. Flipped for the other side of her face."""
    width = len(rows[0])
    for dy, row in enumerate(rows):
        for dx, letter in enumerate(row):
            colour = legend.get(letter)
            if colour is None:
                continue
            x = left + (width - 1 - dx if flip else dx)
            if hidden is not None and hidden[top + dy, x]:
                continue
            im[top + dy, x] = INK[colour] if isinstance(colour, str) else colour


def other_eye(rows):
    """The same eye for the other side: the lids mirror, but the light in it stays on the side the light comes from."""
    out = []
    for row in rows:
        cells = list(row)
        lit = [i for i, letter in enumerate(cells) if letter in 'IDPHL']
        if lit:
            a, b = lit[0], lit[-1] + 1
            cells[a:b] = cells[a:b][::-1]
        out.append(''.join(cells))
    return out


def glance(rows, by):
    """The same eye looking to one side: on every row that has white to move into, the iris is a pixel further along."""
    if not by:
        return rows
    out = []
    for row in rows:
        cells = list(row)
        lit = [i for i, letter in enumerate(cells) if letter in 'IDPHL']
        if lit and 'W' in cells:
            a, b = lit[0], lit[-1]
            if 0 <= a + by and b + by < len(cells) and all(cells[i] in 'WIDPHL' for i in range(a + by, b + by + 1)):
                iris = cells[a:b + 1]
                cells[a:b + 1] = 'W' * len(iris)
                cells[a + by:b + by + 1] = iris
        out.append(''.join(cells))
    return out


def draw_eyes(L, eyes, fringe, gaze=0):
    """Her eyes. `gaze` is -1 to look to our left, 1 to our right; the one drawn turned over moves the other way along its rows."""
    whites, irises, glint = L.use('eyes'), L.use('iris'), L.use('glint')
    for right in (False, True):
        state = eyes
        if eyes == 'wink':
            state = 'happy' if right else 'half'
        rows = EYE_PIXELS[state]
        if right:
            rows = other_eye(rows)
        rows = glance(rows, -gaze if right else gaze)
        left = 64 if right else 48
        stamp(whites, rows, left, 27, {'K': 'lash', 'W': 'white', 's': 'lid', 'I': 'white', 'D': 'white', 'P': 'white', 'H': 'white', 'L': 'white'}, right)
        stamp(irises, rows, left, 27, {'I': 'iris', 'D': 'iris_d', 'P': 'pupil', 'H': 'iris', 'L': 'iris_l'}, right)
        stamp(glint, rows, left, 27, {'H': 'white', 'L': 'gleam'}, right, fringe)


def draw_cheeks(im, drunk):
    """The flush under her eyes, and her nose: a point of shade, and when she is flushed a point of light on it."""
    for flip, left in ((False, 49), (True, 64)):
        stamp(im, BLUSH['blush' if drunk else 'plain'], left, 33, {'p': 'blush', 'q': 'blush_l'}, flip)
    if drunk:
        im[34, 57:64] = INK['blush_l']
        im[34, 60] = INK['white']
    im[36, 60] = INK['cast']


def draw_mouth(im, kind):
    stamp(im, MOUTH_PIXELS.get(kind, MOUTH_PIXELS['smile']), 55, 37, {'K': 'lash', 'M': 'mouth', 'T': 'tongue', 'W': 'white'})


def draw_emote(im, kind):
    if kind == 'heart':
        shape = mask(ell(43, 22, 6, 6)) | mask(ell(53, 22, 6, 6)) | mask([(37.5, 24), (58.5, 24), (48, 38)])
        im[grow(shape, 2)] = INK['ink']
        paint(im, shape, 'heart')
        paint(im, shape & ~shift(shape, -3, -3), 'heart_d')
        paint(im, mask(ell(41, 20, 2, 2)), 'white')
    elif kind == 'sweat':
        shape = mask(ell(36, 43, 4, 5)) | mask([(32.5, 41), (39.5, 41), (36, 33)])
        im[grow(shape, 2)] = INK['ink']
        paint(im, shape, 'sweat')
        paint(im, shape & ~shift(shape, 2, 2), 'white')
    elif kind == 'battery':
        # a cell nearly empty: one sliver of red left in it
        case = mask([(37, 14), (57, 14), (57, 28), (37, 28)]) | mask([(57, 18), (61, 18), (61, 24), (57, 24)])
        im[grow(case, 2)] = INK['ink']
        paint(im, case, 'white')
        paint(im, mask([(40, 17), (54, 17), (54, 25), (40, 25)]), 'ink')
        paint(im, mask([(40, 17), (45, 17), (45, 25), (40, 25)]), 'heart')
    elif kind == 'note':
        shape = mask(ell(42, 31, 4.5, 3.5)) | line([(46, 31), (46, 12)], 2) | line([(46, 12), (55, 16)], 3)
        im[grow(shape, 2)] = INK['ink']
        paint(im, shape, 'white')
    elif kind in ('exclaim', 'question', 'dots'):
        if kind == 'exclaim':
            shape = mask([(44, 6), (52, 6), (50, 26), (46, 26)]) | mask(ell(48, 33, 3.5, 3.5))
        elif kind == 'question':
            shape = line([(41, 12), (45, 6), (52, 6), (55, 12), (52, 18), (48, 21), (48, 26)], 5) | mask(ell(48, 33, 3.5, 3.5))
        else:
            shape = blank()
            for x in (38, 48, 58):
                shape |= mask(ell(x, 22, 3.2, 3.2))
        im[grow(shape, 2)] = INK['ink']
        paint(im, shape, 'white')


# ---------------------------------------------------------------- the parts, one tile each

# The order the game stacks the parts in, which of them take the player's colours, and which move together.
ORDER = ('hair_back', 'legs', 'bottom', 'top', 'bust', 'collar', 'arm', 'head', 'eyes', 'iris', 'mouth', 'hair_front', 'brows', 'hand', 'shine',
         'glint', 'emote')
TINT = {'hair_back': 'hair', 'hair_front': 'hair', 'brows': 'hair', 'iris': 'eyes'}
GROUP = {'legs': 'lower', 'bottom': 'lower', 'top': 'upper', 'bust': 'upper', 'collar': 'upper', 'arm': 'upper', 'hand': 'upper',
         'emote': 'upper'}                                 # the rest move with her head
FACE_ORDER = ('hair_back', 'top', 'collar', 'arm', 'head', 'eyes', 'iris', 'mouth', 'hair_front', 'brows', 'shine', 'glint')
FACE_WINDOW = (36, 2, 84, 62)

# A part in motion is the same part drawn again a little differently. Its picture goes by the name of the part at rest, an @
# and the name of the frame, and the game picks the frame from how she is moving. The numbers are rig units, two to a pixel.
HAIR_BACK_FRAMES = (('l2', {'back': -7.0}), ('l1', {'back': -3.5}), ('r1', {'back': 3.5}), ('r2', {'back': 7.0}),
                    ('up', {'back_lift': 6.0}), ('down', {'back_lift': -3.0}))
HAIR_FRONT_FRAMES = (('l1', {'front_sway': -3.0}), ('r1', {'front_sway': 3.0}), ('up', {'front_lift': 4.0}))
SKIRT_FRAMES = (('l1', {'skirt_sway': -3.0}), ('r1', {'skirt_sway': 3.0}), ('up', {'skirt_lift': 4.0}))
BUST_FRAMES = (('up', -1), ('d1', 1), ('d2', 2))            # in pixels down from where it rests
LEG_FRAMES = ('land', 'step_l', 'step_r')
GAZES = (('l', -1), ('r', 1))                               # eyes that can look aside: half open and open
GLANCING = ('half', 'open')


def picture(layer):
    return Image.fromarray(layer, 'RGBA')


def tiles():
    """Every part of her whole figure in every form and frame it can take: {(part, form): picture}."""
    out = {}
    plain = front({})
    for name in ('hair_back', 'hair_front', 'shine'):
        out[(name, 'default')] = picture(plain[name])
    out[('collar', 'blouse')] = picture(plain['collar'])
    out[('bust', 'blouse')] = picture(plain['bust'])
    for tag, how in HAIR_BACK_FRAMES:
        out[('hair_back', 'default@' + tag)] = picture(front(how)['hair_back'])
    for tag, how in HAIR_FRONT_FRAMES:
        out[('hair_front', 'default@' + tag)] = picture(front(how)['hair_front'])
    for tag, down in BUST_FRAMES:
        out[('bust', 'blouse@' + tag)] = picture(front({'bust': down})['bust'])
    out[('head', 'plain')] = picture(plain['head'])
    out[('head', 'blush')] = picture(front({'blush': 2})['head'])
    for eyes in EYES:
        looks = [(eyes, 0)] + ([(eyes + '_' + tag, gaze) for tag, gaze in GAZES] if eyes in GLANCING else [])
        for name, gaze in looks:
            drawn = front({'eyes': eyes, 'gaze': gaze})
            out[('eyes', name)] = picture(drawn['eyes'])
            if eyes in SEEING:
                out[('iris', name)] = picture(drawn['iris'])
                out[('glint', name)] = picture(drawn['glint'])
    for mouth in MOUTHS:
        out[('mouth', mouth)] = picture(front({'mouth': mouth})['mouth'])
    for brows in BROWS:
        out[('brows', brows)] = picture(front({'brows': brows})['brows'])
    for legs in LEGS:
        out[('legs', legs)] = picture(front({'legs': legs})['legs'])
        for stance in LEG_FRAMES:
            out[('legs', legs + '@' + stance)] = picture(front({'legs': legs, 'legs_frame': stance})['legs'])
    for bottom in BOTTOMS:
        out[('bottom', bottom)] = picture(front({'bottom': bottom})['bottom'])
        if bottom != 'shorts':
            for tag, how in SKIRT_FRAMES:
                out[('bottom', bottom + '@' + tag)] = picture(front(dict(how, bottom=bottom))['bottom'])
    for arms in ARMS:
        drawn = front({'arms': arms})
        out[('top', 'blouse/' + arms)] = picture(drawn['top'])
        out[('arm', 'blouse/' + arms)] = picture(drawn['arm'])
        out[('hand', arms)] = picture(drawn['hand'])
    for emote in EMOTES:
        out[('emote', emote)] = picture(front({'emote': emote})['emote'])
    return out


def face_tiles(parts):
    """Her face for the sidebar: the same parts at rest, cut out around her head and shoulders."""
    out = {}
    for (name, form_name), image in parts.items():
        if name not in FACE_ORDER or '@' in form_name or (name in ('top', 'arm') and form_name != 'blouse/side'):
            continue
        out[(name, form_name)] = image.crop(FACE_WINDOW)
    return out


# Her from behind, for when she turns round. Her hair is in front of everything then, and there is no face. She is drawn
# with the light on the other side and every picture is turned over left to right, so what was on our left is on our right,
# as it is when someone turns their back, and the light is at the top left again.
BEHIND_ORDER = ('legs', 'bottom', 'top', 'hand', 'hair_back', 'shine', 'emote')


def turned_over(layer):
    """A picture turned over left to right and put back on her centre line."""
    flipped = picture(layer).transpose(Image.FLIP_LEFT_RIGHT)
    out = Image.new('RGBA', flipped.size, (0, 0, 0, 0))
    out.paste(flipped, (1, 0))
    return out


def other_way(how, name):
    """The same frame swung the other way, because the picture will be turned over."""
    return {key: -value if key == name else value for key, value in how.items()}


def back_tiles(parts):
    """Her parts seen from behind, in every frame they can take. The signs over her head are the ones she has from the front."""
    global LIGHT, SIDE
    lit, side = LIGHT, SIDE
    LIGHT, SIDE = np.array([0.50, -0.60, 0.62]), -1
    try:
        def seen(extra, name):
            return turned_over(front(dict(extra, behind=True))[name])

        out = {}
        rest = front({'behind': True})
        for layer, name, form_name in (('hair_behind', 'hair_back', 'default'), ('shine_back', 'shine', 'default'), ('top_back', 'top', 'blouse/side'),
                                       ('hand_back', 'hand', 'side')):
            out[(name, form_name)] = turned_over(rest[layer])
        for tag, how in HAIR_BACK_FRAMES:
            out[('hair_back', 'default@' + tag)] = seen(other_way(how, 'back'), 'hair_behind')
        for legs in LEGS:
            out[('legs', legs)] = seen({'legs': legs}, 'legs')
            # turned over, the foot on our left is the one that was on our right
            for stance, drawn_as in (('land', 'land'), ('step_l', 'step_r'), ('step_r', 'step_l')):
                out[('legs', legs + '@' + stance)] = seen({'legs': legs, 'legs_frame': drawn_as}, 'legs')
        for bottom in BOTTOMS:
            out[('bottom', bottom)] = seen({'bottom': bottom}, 'bottom')
            if bottom != 'shorts':
                for tag, how in SKIRT_FRAMES:
                    out[('bottom', bottom + '@' + tag)] = seen(dict(other_way(how, 'skirt_sway'), bottom=bottom), 'bottom')
    finally:
        LIGHT, SIDE = lit, side
    for emote in EMOTES:
        out[('emote', emote)] = parts[('emote', emote)]
    return out


# How she lies when she sleeps: on her side with her cheek on her hand. She is drawn standing, with everything that hangs
# pulled towards the ground she will be lying on, and then every picture is turned over. Her legs, her skirt and her colours
# are still the player's own.
LIE = {'arms': 'cheek', 'eyes': 'closed', 'mouth': 'smile', 'back': -9.0, 'front_sway': -5.0, 'skirt_sway': -4.0, 'bust_x': -2.5, 'lean': -13.0}
LYING_ORDER = ('shadow',) + ORDER
LYING_SIZE = (240, 120)
# The Z over her head while she sleeps, as rows of pixels, small to large.
ZED = (("ZZZ", ".Z.", "ZZZ"), ("ZZZZ", "..Z.", ".Z..", "ZZZZ"), ("ZZZZZZ", "....Z.", "...Z..", "..Z...", ".Z....", "ZZZZZZ"))


def lying_tiles():
    """Her parts for sleeping, and the row of the picture that is the ground she lies on."""
    global LIGHT, SIDE
    lit, side = LIGHT, SIDE
    # lit from the top right here, which is the top left once she is laid on her side
    LIGHT, SIDE = np.array([0.60, -0.50, 0.62]), -1
    try:
        def laid(extra, name):
            return picture(front(dict(LIE, **extra))[name]).rotate(90, expand=True)

        out = {}
        rest = front(LIE)
        for name, form_name in (('hair_back', 'default'), ('hair_front', 'default'), ('shine', 'default'), ('collar', 'blouse'), ('bust', 'blouse'),
                                ('top', 'blouse/cheek'), ('arm', 'blouse/cheek'), ('hand', 'cheek'), ('head', 'plain'), ('eyes', 'closed'),
                                ('mouth', 'smile'), ('brows', 'neutral')):
            out[(name, form_name)] = picture(rest[name]).rotate(90, expand=True)
        out[('bust', 'blouse@up')] = laid({'bust': -1}, 'bust')
        out[('head', 'blush')] = laid({'blush': 2}, 'head')
        for mouth in ('small', 'o'):
            out[('mouth', mouth)] = laid({'mouth': mouth}, 'mouth')
        stirring = front(dict(LIE, eyes='half'))
        for name in ('eyes', 'iris', 'glint'):
            out[(name, 'half')] = picture(stirring[name]).rotate(90, expand=True)
        for legs in LEGS:
            out[('legs', legs)] = laid({'legs': legs}, 'legs')
        for bottom in BOTTOMS:
            out[('bottom', bottom)] = laid({'bottom': bottom}, 'bottom')
    finally:
        LIGHT, SIDE = lit, side

    # the ground is under the lowest part of her body. Her hair lies on it and goes no lower, and she throws a soft shadow on it
    solid = np.zeros((LYING_SIZE[1], LYING_SIZE[0]), bool)
    for (name, form_name), image in out.items():
        if name in ('legs', 'bottom', 'top', 'bust', 'arm', 'hand'):
            solid |= np.asarray(image)[..., 3] > 0
    ground = int(np.flatnonzero(solid.any(axis=1))[-1])
    for key in [key for key in out if key[0] in ('hair_back', 'hair_front')]:
        hair = np.array(out[key])
        hair[ground + 1:] = 0
        out[key] = picture(hair)
        solid |= hair[..., 3] > 0
    columns = solid[max(0, ground - 30):ground + 1].any(axis=0)
    columns = columns | np.roll(columns, 1) | np.roll(columns, -1) | np.roll(columns, 2) | np.roll(columns, -2)
    shadow = np.zeros((LYING_SIZE[1], LYING_SIZE[0], 4), np.uint8)
    for dy, alpha in ((-1, 60), (0, 96), (1, 96), (2, 48)):
        y = ground + dy
        if 0 <= y < LYING_SIZE[1]:
            shadow[y, columns] = (16, 10, 20, alpha)
    out[('shadow', 'default')] = picture(shadow)

    # the Z's rise from above her head, one more each beat
    head_at = np.flatnonzero((np.asarray(out[('head', 'plain')])[..., 3] > 0).any(axis=0))
    x0 = int(head_at[-1]) - 4
    spots = ((x0, 30), (x0 + 6, 21), (x0 + 13, 9))
    for count in (1, 2, 3):
        im = np.zeros((LYING_SIZE[1], LYING_SIZE[0], 4), np.uint8)
        for (x, y), rows_of in zip(spots[:count], ZED[:count]):
            for dy, row in enumerate(rows_of):
                for dx, letter in enumerate(row):
                    if letter == 'Z':
                        for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                            if im[y + dy + oy, x + dx + ox, 3] == 0:
                                im[y + dy + oy, x + dx + ox] = INK['ink']
            for dy, row in enumerate(rows_of):
                for dx, letter in enumerate(row):
                    if letter == 'Z':
                        im[y + dy, x + dx] = INK['white']
        out[('emote', 'zzz%d' % count)] = picture(im)
    return out, ground


def tinted(image, colour):
    """What the game does to a grey part: every pixel times the player's colour."""
    r, g, b = colour
    bands = image.split()
    return Image.merge('RGBA', (bands[0].point(lambda v: v * r // 255), bands[1].point(lambda v: v * g // 255),
                                bands[2].point(lambda v: v * b // 255), bands[3]))


def dressed(parts, order, look, size):
    """
    One picture of her from her parts, the way the game stacks them. For looking at, not for the game. `look` may carry
    'frames': which frame of which part, as in {'hair_back': 'l1', 'bust': 'd1'}.
    """
    arms = look.get('arms', 'chest')
    eyes = look.get('eyes', 'half')
    chosen = {'shadow': 'default', 'hair_back': 'default', 'hair_front': 'default', 'shine': 'default', 'head': 'blush' if look.get('blush') else 'plain',
              'legs': look.get('legs', 'thigh_highs'), 'bottom': look.get('bottom', 'skirt'), 'top': 'blouse/' + arms, 'bust': 'blouse',
              'collar': 'blouse', 'arm': 'blouse/' + arms, 'hand': arms, 'eyes': eyes, 'iris': eyes, 'glint': eyes,
              'mouth': look.get('mouth', 'smug'), 'brows': look.get('brows', 'neutral'), 'emote': look.get('emote')}
    for name in ('top', 'arm'):
        if (name, chosen[name]) not in parts:
            chosen[name] = 'blouse/side'
    for name, frame in look.get('frames', {}).items():
        if (name, '%s@%s' % (chosen[name], frame)) in parts:
            chosen[name] = '%s@%s' % (chosen[name], frame)
    out = Image.new('RGBA', size, (0, 0, 0, 0))
    for name in order:
        image = parts.get((name, chosen.get(name)))
        if image is None:
            continue
        if name in TINT:
            image = tinted(image, look[TINT[name] + '_rgb'])
        out.alpha_composite(image)
    return out


def hexrgb(text):
    return rgb(text)[:3]


TRIES = (
    ('lilac, pink eyes', {'hair_rgb': hexrgb('#b98ce0'), 'eyes_rgb': hexrgb('#ff5fb0')}),
    ('rose, red eyes, short skirt, wave', {'hair_rgb': hexrgb('#e08aa6'), 'eyes_rgb': hexrgb('#f0406e'), 'bottom': 'skirt_short', 'arms': 'wave',
                                           'eyes': 'open', 'mouth': 'open', 'emote': 'heart'}),
    ('silver, blue eyes, long skirt, clasp', {'hair_rgb': hexrgb('#d8dcec'), 'eyes_rgb': hexrgb('#5aa8ff'), 'bottom': 'skirt_long', 'arms': 'clasp',
                                              'mouth': 'smile', 'legs': 'socks'}),
    ('black, gold eyes, shorts, hips', {'hair_rgb': hexrgb('#4a4458'), 'eyes_rgb': hexrgb('#ffc24a'), 'bottom': 'shorts', 'arms': 'hips',
                                        'mouth': 'grin', 'eyes': 'happy', 'legs': 'tights', 'brows': 'raised'}),
    ('mint, violet eyes, think', {'hair_rgb': hexrgb('#9fe0c4'), 'eyes_rgb': hexrgb('#b06aff'), 'arms': 'think', 'mouth': 'flat',
                                  'emote': 'question', 'eyes': 'wide', 'legs': 'bare'}),
)


def tries(folder):
    os.makedirs(folder, exist_ok=True)
    scale = 3
    use(120, 240, 0.5, 60, 0)
    parts = tiles()
    faces = face_tiles(parts)
    sheet = Image.new('RGBA', (120 * scale * len(TRIES), 240 * scale + 360), (40, 40, 50, 255))
    draw = ImageDraw.Draw(sheet)
    for i, (label, look) in enumerate(TRIES):
        figure = dressed(parts, ORDER, look, (120, 240)).resize((120 * scale, 240 * scale), Image.NEAREST)
        sheet.alpha_composite(figure, (i * 120 * scale, 24))
        draw.text((i * 120 * scale + 8, 6), label, fill=(230, 230, 240, 255))
        face = dressed(faces, FACE_ORDER, dict(look, arms='side'), (48, 60))
        sheet.alpha_composite(face.resize((240, 300), Image.NEAREST), (i * 120 * scale + 10, 240 * scale + 40))
        sheet.alpha_composite(face.resize((64, 80), Image.NEAREST), (i * 120 * scale + 270, 240 * scale + 260))
    out = os.path.join(folder, 'mica-tries.png')
    sheet.save(out)
    print('wrote', out)


# ---------------------------------------------------------------- the game's files

PER_SHEET = 8
SPACES = 10                 # glyphs that move the cursor by +1, +2, +4 ... and the same below zero
LIFTS = (-3, -2, -1, 0, 1, 2, 3)   # a part can be drawn this many GUI pixels lower, by a glyph of its own for each
FIRST = 0xE100
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')


def write_set(name, parts, order, size, shown, ascent, lifts):
    """One font: the sheets of tiles, a glyph for every tile at every lift, and the steps."""
    wide, tall = size
    folder = os.path.join(ROOT, 'assets', 'civilcraft', 'textures', 'font', name)
    os.makedirs(folder, exist_ok=True)
    for old in os.listdir(folder):
        os.remove(os.path.join(folder, old))
    keys = sorted(parts, key=lambda key: (order.index(key[0]), key[1]))
    advances = {}
    for i in range(SPACES):
        advances[chr(0xE000 + i)] = 1 << i
        advances[chr(0xE010 + i)] = -(1 << i)
    providers = [{'type': 'space', 'advances': advances}]
    for start in range(0, len(keys), PER_SHEET):
        chunk = keys[start:start + PER_SHEET]
        sheet = Image.new('RGBA', (wide * len(chunk), tall), (0, 0, 0, 0))
        for i, key in enumerate(chunk):
            sheet.paste(parts[key], (i * wide, 0))
            # The client trims a glyph to its last painted column. One all but invisible pixel keeps every tile the same width.
            corner = (i * wide + wide - 1, tall - 1)
            if sheet.getpixel(corner)[3] == 0:
                sheet.putpixel(corner, (0, 0, 0, 1))
        file = 'sheet_%d.png' % (start // PER_SHEET)
        sheet.save(os.path.join(folder, file))
        for at, lift in enumerate(lifts):
            providers.append({'type': 'bitmap', 'file': 'civilcraft:font/%s/%s' % (name, file), 'ascent': ascent - lift, 'height': shown,
                              'chars': [''.join(chr(FIRST + at * 0x100 + start + i) for i in range(len(chunk)))]})
    with text_file(os.path.join(ROOT, 'assets', 'civilcraft', 'font', name + '.json')) as out:
        json.dump({'providers': providers}, out, indent=1)
        out.write('\n')
    listed = {}
    for i, (part_name, form_name) in enumerate(keys):
        listed.setdefault(part_name, {})[form_name] = i
    return {'advance': int(0.5 + wide * shown / float(tall)) + 1, 'lifts': list(lifts), 'order': [n for n in order if n in listed],
            'tint': {n: TINT[n] for n in order if n in TINT and n in listed}, 'group': {n: GROUP.get(n, 'head') for n in listed}, 'parts': listed}


def text_file(path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    return open(path, 'w', encoding='ascii', newline='\n')


def export():
    use(120, 240, 0.5, 60, 0)
    parts = tiles()
    body = write_set('mica', parts, ORDER, (120, 240), 120, 55, LIFTS)
    face = write_set('mica_face', face_tiles(parts), FACE_ORDER, (48, 60), 16, 12, (0,))
    # Lying down she is half as tall on the screen as she is long. The ground she lies on goes where her feet stand.
    lying, ground = lying_tiles()
    asleep = write_set('mica_lying', lying, LYING_ORDER, LYING_SIZE, LYING_SIZE[1] // 2, int(round(ground / 2.0)) - 62, (0,))
    behind = write_set('mica_back', back_tiles(parts), BEHIND_ORDER, (120, 240), 120, 55, LIFTS)
    with text_file(os.path.join(ROOT, 'civilcraft', 'mica_stage.json')) as out:
        json.dump({'body': body, 'face': face, 'lying': asleep, 'back': behind}, out, indent=1)
        out.write('\n')
    print('wrote', sum(len(v) for v in body['parts'].values()), 'body tiles,', sum(len(v) for v in face['parts'].values()), 'face tiles,',
          sum(len(v) for v in asleep['parts'].values()), 'lying tiles and', sum(len(v) for v in behind['parts'].values()), 'tiles from behind')


if __name__ == '__main__':
    if len(sys.argv) >= 3 and sys.argv[1] == '--tries':
        tries(sys.argv[2])
    elif len(sys.argv) >= 2 and sys.argv[1] == '--export':
        export()
    else:
        print(__doc__)
