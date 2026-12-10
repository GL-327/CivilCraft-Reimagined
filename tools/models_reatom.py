"""What a rebuild leaves behind when it goes slightly wrong, and the hardware that does the rebuilding. Warm grey ash, glass that was
smoke, ember orange where something is still hot and a little clean white where a cast finished properly. Held things stand upright
with the middle at x 8, z 8. Helmets face north (z 0)."""

import math
import random

from models import *  # noqa: F401,F403


def crack(m, points, width=0.38, depth=1.2, zc=8.0, tex='energy_amber', plane='xy'):
    """A lit fracture: short beams joined end to end along a jagged path."""
    for a, b in zip(points, points[1:]):
        if plane == 'xy':
            m.bar(a[0], a[1], b[0], b[1], width, depth, tex, zc=zc, glow=True)
        else:
            m.beam((a[0], a[1], zc), (b[0], b[1], zc), width, depth, tex, plane=plane, glow=True)
    return m


def flakes(m, spots, tex=('stone', 'gravel', 'stone_polished'), zc=8.0, glow=None):
    """Loose pieces of a body drifting off: (x, y, size, turn) each, in the flat of the item."""
    for n, (x, y, size, turn) in enumerate(spots):
        t = glow if glow and n % 4 == 3 else tex[n % len(tex)]
        m.rbox(x, y, zc + (0.5 if n % 2 else -0.5), size, size * 0.8, size * 0.7, t, 'z', turn, glow=bool(glow and n % 4 == 3))
    return m


# ------------------------------------------------------------------ the weapons

@model('smokestep_dirk', grip=(8, 1))
def smokestep_dirk(m):
    # A dirk that is only half still there. The lower blade is steel, the upper blade is coming apart into smoke.
    m.rod(8, -3.6, 7.2, 1.8, 'wrap_black')
    for y in (-2.6, 0.2, 3.0, 5.8):
        m.rod(8, y, y + 0.5, 2.4, 'copper')
    m.ring(8, -5.4, 1.8, 0.8, 1.6, 'copper', 10)
    m.gem(8, -5.4, 1.7, 1.0, 'energy_amber', glow=True)
    # a bowl guard that rises at both ends, with ember studs
    m.arc(8, 11.4, 4.6, 205, 335, 1.2, 2.2, 'dark_iron', 8)
    m.box(6.0, 7.2, 7.0, 10.0, 8.4, 9.0, 'copper')
    for x in (3.9, 12.1):
        m.gem(x, 9.8, 1.2, 1.4, 'energy_amber', glow=True)
    m.box(6.5, 8.4, 7.1, 9.5, 10.8, 8.9, 'riveted_iron')
    # the blade: whole at the bottom, then split into pieces that slide off to one side
    m.blade(10.6, 19.8, 4.2, 3.0, 1.1, 'steel', steps=5, edge='silver')
    m.slab(7.7, 11.0, 8.3, 19.6, 1.4, 'dark_iron')
    for y0, y1, w, dx, tex, turn in ((20.2, 22.4, 2.8, 0.3, 'steel', 4), (22.8, 24.5, 2.2, 1.0, 'steel', -9), (25.0, 26.4, 1.7, 1.9, 'stone_polished', 12),
                                     (26.9, 28.0, 1.2, 3.0, 'stone', -16), (28.5, 29.3, 0.9, 4.2, 'glass_smoke', 22), (29.8, 30.4, 0.6, 5.4, 'glass_smoke', 0)):
        m.rbox(8 + dx, (y0 + y1) / 2, 8, w, y1 - y0, 0.9, tex, 'z', turn)
    m.ribbon([(11.0, 21.4), (13.2, 24.6), (12.6, 27.6)], 1.4, 0.2, 0.7, 'glass_smoke')
    # the afterimages: a thin copy of the blade a step to each side, offset so they read as ghosts and not as a wide blade
    m.blade(10.8, 18.4, 2.2, 1.6, 0.3, 'glass_smoke', steps=3, cx=12.4, zc=6.2)
    m.blade(10.8, 18.4, 2.2, 1.6, 0.3, 'glass_smoke', steps=3, cx=3.6, zc=9.8)
    crack(m, [(8.5, 11.4), (7.6, 13.6), (8.6, 15.6), (7.7, 17.6), (8.4, 19.4)], depth=1.5)
    flakes(m, [(13.0, 19.8, 0.9, 20), (14.0, 22.6, 0.7, 40), (4.0, 19.0, 0.8, 30), (3.0, 22.0, 0.6, 60)], glow='energy_amber')


@model('standin_sabre', grip=(8, 1))
def standin_sabre(m):
    # A curved sabre with a pale copy of itself standing a step behind and another a step in front. The copies are smoke.
    m.rod(8, -3.4, 8, 1.8, 'leather_dark')
    for a, b in ((-2.6, -0.6), (1.6, 3.6), (5.4, 7.0)):
        m.rod(8, a, b, 2.4, 'wrap_cord')
    m.gem(8, -4.6, 3.4, 1.8, 'copper')
    m.gem(8, -4.6, 1.8, 2.0, 'energy_amber', glow=True)
    m.slab(4.4, 8.0, 11.6, 9.4, 2.2, 'copper')
    for s in (-1, 1):
        m.arc(8 + s * 3.6, 9.4, 1.5, 0 if s > 0 else 180, 200 if s > 0 else 380, 0.8, 1.6, 'copper', 5)
    m.arc(8, 2.6, 4.2, -60, 40, 0.9, 1.6, 'copper', 6)
    m.slab(6.8, 9.4, 9.2, 10.8, 1.9, 'riveted_brass')
    pts = [(8.0, 10.6), (8.4, 15.6), (9.8, 21.0), (12.2, 26.0), (15.4, 29.6)]
    m.ribbon(pts, 3.6, 0.9, 1.0, 'steel', edge='silver', edge_width=0.5)
    m.ribbon([(x - 0.1, y + 0.2) for x, y in pts[:4]], 0.9, 0.5, 1.4, 'dark_iron')
    m.ribbon([(x, y) for x, y in pts[:3]], 0.5, 0.4, 1.7, 'energy_amber', glow=True)
    m.ribbon([(x + 2.4, y + 0.6) for x, y in pts], 3.2, 0.7, 0.3, 'glass_smoke', zc=6.0)
    m.ribbon([(x - 2.4, y - 0.6) for x, y in pts], 3.0, 0.6, 0.3, 'glass_smoke', zc=10.0)
    for i in range(5):
        x, y = pts[min(i, 4)]
        m.box(x - 0.45, y + 0.5, 8.45, x + 0.45, y + 1.0, 8.55, 'dark_iron')
    # a doll of ash hung from the guard on a short chain: the double
    m.chain([(4.4, 8.4), (3.0, 5.2)], 'dark_iron', link=1.6, thick=0.4)
    m.gem(2.8, 3.6, 2.2, 0.9, 'enamel_light_gray')
    m.box(2.2, 0.8, 7.6, 3.4, 2.8, 8.4, 'cloth_grey')
    m.box(1.4, 1.4, 7.7, 2.2, 2.6, 8.3, 'cloth_grey').box(3.4, 1.4, 7.7, 4.2, 2.6, 8.3, 'cloth_grey')
    for x in (2.5, 3.1):
        m.box(x, 3.7, 7.1, x + 0.3, 4.0, 7.2, 'energy_amber', glow=True)


@model('reclaim_axe', grip=(8, 0))
def reclaim_axe(m):
    # A double axe whose dead are still holding it. A bone hand grips the haft, a bone arm reaches out of the head and
    # a figure of ash is half stood up behind the blade.
    haft(m, -6, 18, 2.0, 'wood_charred', 'wrap_black', [(-3.5, 1.5), (5.5, 10.5)], cap='copper', bands=(13.5,), band='riveted_iron')
    m.chain([(8.9, -7.6), (11.0, -10.4), (8.4, -13.2)], 'dark_iron', link=2.0, thick=0.5, zc=8.0)
    m.box(6, 17.2, 5.8, 10, 19.4, 10.2, 'riveted_iron')
    for sign, reach, y0, y1, tex in ((1, 6.8, 14.4, 27.6, 'steel'), (-1, 5.4, 15.0, 26.0, 'slate')):
        rows = 7
        for i in range(rows):
            t = (i + 0.5) / rows
            ya, yb = y0 + (y1 - y0) * i / rows, y0 + (y1 - y0) * (i + 1) / rows
            w = reach * (0.35 + 0.65 * abs(2 * t - 1) ** 1.2) * (1.0 - 0.1 * (1 - abs(2 * t - 1)))
            x_in, x_out = 8 + sign * 1.4, 8 + sign * (1.4 + w)
            m.slab(min(x_in, x_out), ya, max(x_in, x_out), yb + 0.02, 1.7, tex)
            m.slab(min(x_out, x_out - sign * 0.7), ya, max(x_out, x_out - sign * 0.7), yb + 0.02, 1.0, 'silver')
    m.slab(5.8, 14.6, 10.2, 27.6, 2.7, 'riveted_iron')
    m.slab(7.4, 16.0, 8.6, 26.0, 3.0, 'energy_amber', glow=True)
    crack(m, [(14.2, 17.2), (12.4, 19.6), (13.6, 22.0), (11.8, 24.6)], zc=8.0, depth=1.9)
    crack(m, [(4.0, 17.6), (5.4, 19.4), (4.2, 21.6)], zc=8.0, depth=1.7)
    # the hand on the haft: four knuckled fingers and a thumb in bone, a lit joint at each knuckle
    for k, (x, y) in enumerate(((6.4, 8.2), (6.4, 6.6), (9.6, 8.2), (9.6, 6.6))):
        m.beam((x, y + 1.0, 9.4), (8.0, y - 0.2, 9.6), 0.8, 0.8, 'bone', plane='xy')
        m.gem(x, y + 1.0, 0.7, 0.9, 'energy_amber', zc=9.4, glow=True)
    m.box(5.8, 8.4, 8.6, 10.2, 10.0, 9.8, 'bone')
    m.beam((7.4, 10.0, 9.0), (4.2, 12.4, 9.0), 1.3, 1.3, 'bone')
    m.beam((4.2, 12.4, 9.0), (2.0, 11.4, 9.0), 1.0, 1.0, 'bone')
    # the arm of ash that reaches from the head, half rebuilt
    m.beam((14.2, 14.2, 8), (17.4, 11.0, 8), 1.5, 1.4, 'bone')
    m.beam((17.4, 11.0, 8), (19.4, 12.6, 8), 1.2, 1.1, 'bone')
    m.gem(17.4, 11.0, 1.1, 1.4, 'energy_amber', glow=True)
    # the remnant standing up behind the head
    m.gem(8, 30.4, 2.6, 1.4, 'stone', zc=9.8)
    m.slab(5.4, 26.8, 10.6, 28.8, 1.6, 'stone', zc=9.8)
    m.slab(6.2, 28.6, 9.8, 29.2, 1.5, 'gravel', zc=9.8)
    for x in (7.2, 8.8):
        m.box(x - 0.25, 30.1, 10.4, x + 0.25, 30.6, 10.5, 'energy_amber', glow=True)
    flakes(m, [(3.6, 12.0, 0.8, 20), (2.2, 9.0, 0.6, 40), (13.6, 11.6, 0.7, 30), (10.6, 12.6, 0.6, 55)], tex=('stone', 'gravel'), glow='energy_amber')


@model('ashfall_blade', grip=(8, 2))
def ashfall_blade(m):
    # A greatsword that is steel at the hilt and ash at the point. Whole slabs near the guard, then cubes, then drifting grains.
    m.rod(8, -3.8, 9.6, 1.9, 'wood_charred')
    for a, b in ((-2.6, -0.2), (3.4, 5.8)):
        m.rod(8, a, b, 2.5, 'wrap_black')
    m.rod(8, 0.2, 0.9, 2.9, 'copper').rod(8, 5.8, 6.5, 2.9, 'copper')
    m.gem(8, -5.0, 3.4, 2.4, 'copper')
    m.gem(8, -5.0, 1.8, 2.6, 'energy_amber', glow=True)
    m.arc(8, 13.4, 6.0, 205, 335, 1.5, 2.4, 'dark_iron', 10)
    m.slab(5.6, 9.6, 10.4, 12.0, 2.6, 'riveted_iron')
    for x in (3.0, 13.0):
        m.gem(x, 11.2, 1.5, 1.6, 'energy_amber', glow=True)
    m.blade(12.0, 21.0, 5.2, 4.8, 1.6, 'slate', steps=6, edge='stone_polished')
    m.slab(7.55, 12.4, 8.45, 20.6, 1.9, 'energy_amber', glow=True)
    m.slab(6.9, 12.4, 7.35, 20.2, 1.8, 'dark_iron').slab(8.65, 12.4, 9.1, 20.2, 1.8, 'dark_iron')
    rng = random.Random(11)
    for row in range(7):
        y = 21.6 + row * 1.2
        for col in range(4):
            if rng.random() < 0.95 - row * 0.1:
                x = 8 + (col - 1.5) * 1.2 + rng.uniform(-0.4, 0.4) * (row + 1) / 3
                size = max(0.5, 1.15 - row * 0.07 + rng.uniform(-0.15, 0.15))
                lit = row >= 2 and rng.random() < 0.22
                tex = 'energy_amber' if lit else ('slate', 'gravel', 'stone', 'glass_smoke')[min(3, row // 2)]
                m.rbox(x, y + rng.uniform(-0.2, 0.3), 8 + rng.uniform(-0.2, 0.2), size, size, 1.1, tex, 'z', rng.uniform(-40, 40), glow=lit)
    for i in range(6):
        m.rbox(8 + rng.uniform(-3, 3), 28.6 + rng.uniform(0, 2.4), 8, 0.4, 0.4, 0.5, 'glass_smoke' if i % 2 else 'energy_amber', 'z', 45, glow=bool(i % 2 == 0))
    flakes(m, [(3.6, 20.0, 0.8, 20), (12.6, 18.0, 0.7, 40), (13.4, 15.0, 0.6, 10), (2.8, 16.0, 0.6, 30)], tex=('stone', 'gravel'))


@model('return_coil', grip=(8, 0))
def return_coil(m):
    # A staff topped with a rebuild coil wound round a hot core, with strips of burnt cloth hanging from the collar.
    haft(m, -8, 15.5, 1.9, 'wood_charred', 'wrap_black', [(-3, 2.5), (7.5, 12.5)], cap='copper', bands=(12.0,), band='brass')
    m.spike(8, -8.4, 8, -12.4, 2.0, 'dark_iron', 1.8, 4)
    m.cone(8, 15.5, 17.7, 1.6, 3.4, 'copper', steps=3)
    m.ring(8, 17.7, 3.3, 0.7, 0.7, 'copper', 10, plane='xz')
    for x, z in ((4.6, 8), (11.4, 8), (8, 4.6), (8, 11.4)):
        m.rod(x, 17.7, 29.7, 0.6, 'brass', depth=0.6, zc=z)
    for i in range(6):
        y = 18.1 + i * 1.9
        m.beam((4.9, y, 9.6), (11.1, y + 0.95, 9.6), 0.7, 0.7, 'copper')
        m.beam((11.1, y + 0.95, 6.4), (4.9, y + 1.9, 6.4), 0.7, 0.7, 'copper')
    m.ring(8, 29.7, 3.4, 0.7, 0.7, 'copper', 10, plane='xz')
    m.gem(8, 23.7, 5.0, 4.0, 'energy_amber', glow=True)
    m.gem(8, 23.7, 2.6, 2.8, 'energy_white', glow=True)
    for dx, dy, tex in ((-4.8, 28.2, 'quartz'), (4.8, 28.0, 'quartz'), (0.0, 29.5, 'crystal_white')):
        m.crystal(8 + dx, dy, dy + 2.1, 0.9, tex, tip=0.5)
    m.ribbon([(7.0, 17.4), (4.6, 13.4), (3.6, 8.2), (4.2, 5.0)], 1.7, 0.3, 0.5, 'cloth_grey', zc=9.8)
    m.ribbon([(9.0, 17.4), (11.6, 14.0), (12.0, 9.4)], 1.5, 0.3, 0.5, 'cloth_grey', zc=6.2)
    flakes(m, [(2.4, 21.0, 0.6, 20), (13.8, 26.0, 0.6, 40), (12.6, 21.0, 0.5, 10)], tex=('stone', 'gravel'))


@model('farside_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def farside_bow(m):
    # A bow broken in the middle of its upper limb: the near piece, a gap of drifting grains, then the tip rebuilt a hand
    # further on. The riser is a slab of brick with a hole through it and an arrow of smoke passing straight through the hole.
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    lower = [(x, 16 - y) for x, y in upper]
    m.path(lower, 1.8, 1.4, 'dark_iron', taper=0.55)
    m.path([(x + 0.5, y) for x, y in lower], 0.5, 1.8, 'copper', taper=0.6)
    m.path(upper[:3], 1.8, 1.4, 'dark_iron', taper=0.85)
    m.path([(x + 0.5, y) for x, y in upper[:3]], 0.5, 1.8, 'copper', taper=0.85)
    m.path(upper[3:], 1.4, 1.2, 'dark_iron', taper=0.6)
    m.path([(x + 0.5, y) for x, y in upper[3:]], 0.4, 1.5, 'copper', taper=0.6)
    for x, y, size, turn, tex in ((6.1, 19.4, 0.9, 20, 'steel'), (6.7, 20.2, 0.7, -10, 'stone_polished'), (5.9, 20.6, 0.55, 40, 'glass_smoke'),
                                   (6.9, 19.0, 0.45, 15, 'energy_amber')):
        m.rbox(x, y, 8, size, size, 1.0, tex, 'z', turn, glow=tex.startswith('energy'))
    for y in (18.6, 21.8):
        m.gem(5.3 if y < 20 else 7.2, y, 1.3, 1.4, 'energy_amber', glow=True)
    # the riser: bricks above and below a hole
    m.slab(1.5, 8.9, 5.5, 11.6, 3.4, 'stone_brick')
    m.slab(1.5, 4.4, 5.5, 7.1, 3.4, 'stone_brick')
    m.slab(1.2, 7.1, 5.8, 7.5, 3.8, 'copper').slab(1.2, 8.5, 5.8, 8.9, 3.8, 'copper')
    m.slab(2.4, 11.6, 4.6, 12.6, 2.4, 'riveted_iron').slab(2.4, 3.4, 4.6, 4.4, 2.4, 'riveted_iron')
    m.slab(2.4, 5.0, 3.0, 11.0, 4.1, 'wrap_black')
    # the arrow: smoke going in, the hole empty, the same arrow lit on the other side
    m.box(-2.2, 7.5, 7.5, 1.5, 8.5, 8.5, 'glass_smoke')
    m.box(-2.8, 7.2, 7.3, -2.0, 8.8, 8.7, 'cloth_grey')
    m.box(5.9, 7.55, 7.55, 10.6, 8.45, 8.45, 'energy_amber', glow=True)
    m.spike(10.6, 8.0, 13.4, 8.0, 1.5, 'energy_white', 1.5, 3, glow=True)
    for x, y, tex in ((2.0, 6.6, 'glass_smoke'), (4.6, 9.4, 'stone'), (3.4, 6.2, 'gravel'), (4.9, 6.7, 'glass_smoke')):
        m.rbox(x + 0.2, y, 8, 0.5, 0.5, 0.6, tex, 'z', 30)
    m.slab(8.75, -8.4, 9.05, 24.4, 0.4, 'cloth_grey')
    for y in (24.2, -8.2):
        m.gem(9.0, y, 1.3, 1.4, 'energy_amber', glow=True)


# ------------------------------------------------------------------ the helmets

@model('ashcast_helmet', kind='helmet')
def ashcast_helmet(m):
    # A cast taken off a face before it set: a blank mask of grey ash with the eyes burnt through and a seam of ember down
    # one side. Pieces of the right cheek have come away and hang beside it, and smoke goes up from two copper vents.
    m.box(0.5, 3.4, 0.7, 15.5, 11.6, 15.5, 'slate')
    m.rbox(8, 7.6, 8.1, 11.4, 8.2, 11.4, 'gravel', 'y', 45)
    for s in (-1, 1):
        m.rbox(8 + s * 8.9, 7.8, 5.4, 1.1, 7.6, 7.2, 'gravel', 'z', s * -16)
        m.rbox(8 + s * 9.6, 3.6, 5.4, 0.7, 3.0, 5.4, 'slate', 'z', s * -26)
    m.cone(8, 11.6, 17.4, 7.3, 1.2, 'slate', steps=5)
    m.rbox(8, 10.6, 8, 11.0, 2.4, 11.0, 'slate', 'y', 45)
    m.box(0.3, 8.6, 0.4, 15.7, 9.6, 15.7, 'copper')
    m.box(2.2, 3.6, -0.4, 13.8, 10.4, 0.8, 'stone_polished')
    m.box(1.6, 9.0, -0.8, 14.4, 10.4, 0.2, 'gravel')
    m.box(7.2, 4.6, -1.3, 8.8, 8.8, -0.2, 'gravel')
    for x0, x1 in ((3.2, 6.4), (9.6, 12.8)):
        m.box(x0, 6.5, -1.0, x1, 7.5, -0.2, 'energy_amber', glow=True)
        m.box(x0 + 0.5, 6.7, -1.2, x1 - 0.5, 7.3, -0.9, 'energy_white', glow=True)
    for x in (5.0, 6.4, 8.0, 9.6, 11.0):
        m.box(x - 0.25, 3.8, -0.9, x + 0.25, 5.6, -0.2, 'dark_iron')
    crack(m, [(12.2, 10.4), (11.4, 8.6), (12.6, 6.8), (11.6, 5.0)], width=0.4, depth=0.5, zc=-0.2)
    crack(m, [(3.4, 10.4), (4.4, 9.0)], width=0.35, depth=0.5, zc=-0.2)
    # the chipped cheek and the pieces beside it
    m.box(12.2, 3.8, -0.3, 13.8, 6.2, 0.9, 'coal')
    for x, y, z, s, t in ((14.8, 5.6, 1.6, 1.8, 'stone_polished'), (16.2, 7.4, 3.0, 1.3, 'gravel'), (15.9, 4.0, 4.6, 1.0, 'stone'),
                          (17.2, 6.0, 6.4, 0.8, 'stone_polished'), (16.6, 9.0, 1.4, 0.8, 'energy_amber')):
        m.rbox(x, y, z, s, s * 0.8, s, t, 'y', 25 + x * 3, glow=t.startswith('energy'))
    # side plates, the hood behind and a hem of burnt cloth
    for x in (0.0, 15.2):
        m.box(x, 4.2, 2.6, x + 0.8, 8.6, 13.4, 'gravel')
        m.box(x - (0.2 if x < 1 else -0.2), 8.2, 3.2, x + 0.8 + (0 if x < 1 else 0.2), 8.8, 12.6, 'copper')
    m.box(0.8, 2.6, 10.0, 15.2, 11.6, 15.7, 'cloth_grey')
    m.teeth(1.0, 3.0, 15.0, 3.0, 6, 2.6, 'cloth_grey', side=-1, depth=1.4, zc=14.4)
    # vents: copper pipes at the back with a lit mouth and smoke rising out of them
    for x in (3.8, 12.2):
        m.cone(x, 11.6, 16.2, 1.5, 1.1, 'copper', zc=12.6, steps=3)
        m.gem(x, 16.5, 1.3, 1.1, 'energy_amber', zc=12.6, glow=True)
    m.ribbon([(3.8, 17.0), (2.6, 19.4), (4.4, 21.8), (3.4, 24.0)], 1.6, 0.3, 0.9, 'glass_smoke', zc=12.6)
    m.ribbon([(12.2, 17.0), (13.6, 19.8), (11.8, 22.0)], 1.4, 0.3, 0.9, 'glass_smoke', zc=12.6)
    # a plume of ash swept back off the crown
    m.ribbon([(8.0, 14.6), (8.4, 17.6), (7.4, 20.4), (8.8, 23.0)], 3.0, 0.5, 1.4, 'cloth_grey', edge='gravel', edge_width=0.4, zc=8.0)
    m.gem(8, 12.2, 1.6, 0.8, 'energy_amber', zc=0.2, glow=True)


@model('emberbuilt_helmet', kind='helmet')
def emberbuilt_helmet(m):
    # A rebuild that finished: clean white plate, a visor lit from inside and a crown of copper spikes that are still hot at
    # the tip. A swept fin of ember stands off each temple and a strip of grey smoke hangs down the back.
    m.box(0.5, 3.4, 0.6, 15.5, 11.8, 15.5, 'enamel_white')
    m.rbox(8, 7.8, 8.1, 11.6, 8.4, 11.6, 'quartz', 'y', 45)
    m.cone(8, 11.8, 15.4, 7.3, 3.6, 'enamel_white', steps=4)
    m.box(0.2, 8.6, 0.3, 15.8, 9.8, 15.8, 'copper')
    m.box(0.2, 8.4, 0.3, 15.8, 8.7, 15.8, 'dark_iron')
    # the face: a white mask with a sharp brow, a coal visor and a lit seam inside it
    m.box(2.0, 3.6, -0.5, 14.0, 6.2, 0.8, 'quartz')
    m.box(2.6, 6.2, -0.4, 13.4, 8.8, 0.8, 'coal')
    m.beam((2.2, 8.9, -0.5), (8.0, 6.6, -0.5), 1.0, 1.0, 'enamel_white').beam((14.0, 8.9, -0.5), (8.0, 6.6, -0.5), 1.0, 1.0, 'enamel_white')
    m.box(3.0, 7.0, -0.7, 7.4, 7.8, -0.2, 'energy_amber', glow=True)
    m.box(8.6, 7.0, -0.7, 13.0, 7.8, -0.2, 'energy_amber', glow=True)
    m.box(3.6, 7.2, -0.9, 6.8, 7.6, -0.6, 'energy_white', glow=True).box(9.2, 7.2, -0.9, 12.4, 7.6, -0.6, 'energy_white', glow=True)
    m.box(7.2, 4.0, -1.0, 8.8, 8.0, -0.3, 'enamel_white')
    m.box(6.6, 3.4, -0.6, 9.4, 4.4, -0.1, 'copper')
    for x in (4.4, 11.6):
        m.box(x - 0.4, 4.0, -0.9, x + 0.4, 5.8, -0.4, 'copper')
    m.box(2.0, 3.4, -0.2, 14.0, 3.7, 0.9, 'copper')
    # cheek plates with a lit seam
    for s, x in ((-1, 0.0), (1, 15.2)):
        m.box(x, 4.4, 2.4, x + 0.8, 8.4, 13.6, 'enamel_white')
        m.box(x - (0.15 if s < 0 else -0.15), 4.4, 2.8, x + 0.95 - (0 if s < 0 else 0.2), 5.0, 13.0, 'copper')
        m.box(x + (0.0 if s < 0 else 0.4), 6.2, 4.6, x + (0.4 if s < 0 else 0.8), 7.0, 11.0, 'energy_amber', glow=True)
    # the crown
    for i in range(5):
        x = 3.6 + i * 2.2
        h = 8.6 - abs(i - 2) * 2.4
        lean = (i - 2) * 0.7
        m.spike(x, 11.7, x + lean, 11.7 + h, 2.3, 'copper', 1.5, 3)
        m.gem(x + lean, 11.7 + h + 0.7, 1.3, 1.0, 'energy_amber', glow=True)
    m.box(1.6, 11.6, 6.6, 14.4, 12.4, 9.4, 'copper')
    # the temple fins, one each side, swept up and out
    for s in (-1, 1):
        x = 0.4 if s < 0 else 15.6
        m.ribbon([(x, 8.6), (x + s * 2.6, 10.6), (x + s * 4.4, 14.6), (x + s * 4.0, 18.6)], 2.4, 0.4, 0.9, 'copper', edge='energy_amber', edge_width=0.4, zc=7.0)
        m.ribbon([(x, 7.6), (x + s * 2.2, 8.8), (x + s * 3.8, 11.6)], 1.7, 0.3, 0.8, 'enamel_white', zc=9.4)
    # the back: nape plate and a hanging strip of smoke
    m.box(1.4, 3.0, 14.6, 14.6, 9.0, 15.6, 'enamel_white').box(1.4, 8.6, 14.7, 14.6, 9.4, 15.8, 'copper')
    m.ribbon([(8.0, 9.2), (8.4, 5.4), (7.2, 1.8), (8.0, -1.0)], 4.2, 1.2, 0.8, 'cloth_grey', zc=15.9)
    m.gem(8, 14.2, 1.7, 0.9, 'energy_white', zc=0.9, glow=True)


# ------------------------------------------------------------------ armour icons, relics and the parts

icons('ashcast', pieces=('chestplate', 'leggings', 'boots'), main='stone_polished', trim='copper', dark='coal', accent='slate', lit='energy_amber',
      arms='pads', front='plate', legs='kilt', boots='tall')
icons('emberbuilt', pieces=('chestplate', 'leggings', 'boots'), main='enamel_white', trim='copper', dark='dark_iron', accent='quartz', lit='energy_amber',
      arms='pads', front='core', legs='full', boots='tall')


@model('humming_ring', kind='block')
def humming_ring(m):
    m.ring(8, 8.4, 4.8, 1.8, 2.2, 'copper', 12, plane='xy')
    m.ring(8, 8.4, 3.4, 0.6, 1.2, 'energy_amber', 12, plane='xy', glow=True)
    for a in range(0, 360, 60):
        x, y = 8 + 4.8 * math.cos(math.radians(a)), 8.4 + 4.8 * math.sin(math.radians(a))
        m.box(x - 0.35, y - 0.35, 6.6, x + 0.35, y + 0.35, 9.4, 'brass')
    m.gem(8, 13.8, 2.4, 2.0, 'energy_amber', glow=True)
    m.gem(8, 13.8, 1.2, 2.4, 'energy_white', glow=True)
    m.box(6.2, 2.0, 7.0, 9.8, 3.0, 9.0, 'riveted_iron')


@model('smoke_lens', kind='block')
def smoke_lens(m):
    m.ring(8, 9.0, 5.0, 1.2, 1.8, 'brass', 12, plane='xy')
    m.box(3.6, 5.0, 7.5, 12.4, 13.0, 8.5, 'glass_smoke')
    m.ring(8, 9.0, 3.2, 0.5, 1.0, 'glass_smoke', 10, plane='xy')
    m.gem(10.6, 11.4, 1.4, 1.2, 'energy_white', glow=True)
    m.gem(6.0, 6.4, 0.9, 1.2, 'energy_amber', glow=True)
    m.box(7.0, 2.2, 7.2, 9.0, 4.2, 8.8, 'copper')
    m.box(6.2, 1.2, 7.0, 9.8, 2.2, 9.0, 'riveted_iron')
    m.chain([(8, 14.4), (9.2, 16.0)], 'dark_iron', link=1.6, thick=0.4)


@model('memory_ash', kind='block')
def memory_ash(m):
    # a heap of grey ash that has held the shape of a hand, with a spark still in the palm
    rng = random.Random(5)
    for i in range(9):
        a = i * 40
        x, z = 8 + 3.4 * math.cos(math.radians(a)), 8 + 3.4 * math.sin(math.radians(a))
        m.rbox(x, 4.0 + rng.uniform(0, 1.2), z, 2.6, 2.4, 2.6, ('stone', 'gravel', 'gravel')[i % 3], 'y', rng.uniform(0, 60))
    m.rbox(8, 5.6, 8, 5.0, 2.0, 5.0, 'gravel', 'y', 20)
    m.rbox(8, 7.2, 8, 3.0, 1.6, 3.0, 'stone_polished', 'y', 45)
    m.gem(8, 8.4, 1.6, 1.6, 'energy_amber', glow=True)
    for x, y, z in ((4.4, 9.0, 7), (11.4, 8.4, 9), (6.6, 10.6, 10), (9.6, 11.4, 6.6)):
        m.rbox(x, y, z, 0.7, 0.7, 0.7, 'glass_smoke', 'z', 30)


vial('smoke_glass', 'cloth_grey', 'copper', accent='energy_amber', style='flask', glass='glass_smoke')


@model('half_limb', kind='block')
def half_limb(m):
    # a forearm that stopped partway: bone, a lit joint, fingers closing and a stump of ash where the rest should be
    m.beam((3.0, 3.6, 8), (8.6, 8.4, 8), 2.6, 2.6, 'bone')
    m.beam((3.0, 3.6, 8), (2.0, 2.4, 8), 3.4, 3.2, 'stone')
    m.gem(8.6, 8.4, 2.4, 2.6, 'energy_amber', glow=True)
    for k, a in enumerate((60, 30, 5, -22)):
        r = math.radians(a)
        x1, y1 = 8.6 + 4.6 * math.cos(r), 8.4 + 4.6 * math.sin(r)
        m.beam((8.8, 8.6, 8 - 1.2 + k * 0.8), (x1, y1, 8 - 1.2 + k * 0.8), 1.0, 0.9, 'bone')
        m.gem(x1, y1, 0.8, 0.9, 'gravel', zc=8 - 1.2 + k * 0.8)
    m.beam((8.4, 8.2, 8), (10.8, 5.0, 8), 1.2, 1.1, 'bone')
    for x, y, tex in ((2.6, 6.4, 'gravel'), (4.2, 8.4, 'stone'), (1.8, 4.6, 'glass_smoke')):
        m.rbox(x, y, 8, 0.8, 0.8, 0.8, tex, 'z', 30)


@model('rebuild_coil', kind='block')
def rebuild_coil(m):
    # a copper coil wound round a hot core, on a base plate with a clip each side
    m.box(4.2, 2.0, 4.2, 11.8, 3.2, 11.8, 'riveted_iron')
    for i in range(4):
        y = 4.0 + i * 2.2
        m.ring(8, y, 3.4, 0.9, 0.9, 'copper', 10, plane='xz')
    for x, z in ((4.6, 8), (11.4, 8), (8, 4.6), (8, 11.4)):
        m.box(x - 0.3, 3.2, z - 0.3, x + 0.3, 11.8, z + 0.3, 'brass')
    m.gem(8, 7.6, 3.2, 3.0, 'energy_amber', glow=True)
    m.gem(8, 7.6, 1.6, 2.0, 'energy_white', glow=True)
    m.box(5.0, 12.0, 5.0, 11.0, 12.8, 11.0, 'riveted_iron')


@model('clean_print', kind='block')
def clean_print(m):
    # a plate of white that finished properly: no seam, no flake, a hand pressed into it and a thin lit edge
    m.box(3.0, 5.0, 3.0, 13.0, 7.0, 13.0, 'marble')
    m.box(2.6, 7.0, 2.6, 13.4, 7.8, 13.4, 'quartz')
    m.box(5.0, 7.8, 5.0, 11.0, 8.2, 11.0, 'enamel_white')
    m.box(3.4, 5.4, 2.4, 12.6, 5.9, 3.0, 'energy_white', glow=True)
    m.gem(8, 8.9, 2.4, 1.6, 'energy_white', glow=True)
    for x, z in ((3.4, 3.4), (12.6, 3.4), (3.4, 12.6), (12.6, 12.6)):
        m.box(x - 0.4, 4.4, z - 0.4, x + 0.4, 5.0, z + 0.4, 'silver')
