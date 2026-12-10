"""The second shelf of Containment's non-conforming objects: eight weapons, the Lamp Room suit and three relics. Each is one thing
from the original world that the copy got wrong. Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def rise(cx, cy, r, a0, a1, n):
    """n points on a circle, for a ribbon."""
    return arcpts(cx, cy, r, a0, a1, n)


def rib(m, points, w0, w1, depth, tex, samples=1, **more):
    """A ribbon with few pieces. The stock count is three a segment and these showpieces have a lot of curves."""
    return m.ribbon(points, w0, w1, depth, tex, samples=samples, **more)


# ------------------------------------------------------------------ N-41-WV Standing Wave: a breaker held at the top of its curl

@model('n_41_wv', grip=(8, 2))
def standing_wave(m):
    haft(m, -4, 7.5, 1.9, 'wood_bamboo', 'wrap_cord', [(-2.5, -0.2), (2.4, 5.0)], cap='lamp_brass')
    m.gem(8, -5.6, 3.0, 2.6, 'saltglass')
    m.gem(8, -5.6, 1.5, 2.9, 'tide_crest', glow=True)
    # the guard: two small curls of sea glass either side of the hilt, foam at their lips
    for s in (-1, 1):
        rib(m, [(8 + s * 1.2, 7.4), (8 + s * 4.2, 7.0), (8 + s * 6.6, 8.6), (8 + s * 6.8, 11.0), (8 + s * 5.6, 12.0)], 2.2, 1.0, 1.8, 'saltglass', edge='quartz', edge_width=0.5)
        m.gem(8 + s * 5.4, 11.6, 1.5, 1.2, 'crystal_white', glow=True)
    m.slab(5.8, 7.2, 10.2, 8.8, 2.4, 'lamp_brass')
    # the blade: a straight back and a belly that swells into the crest and rolls over at the tip
    m.blade(8.8, 24, 4.2, 3.0, 1.4, 'saltglass', steps=8, edge='quartz')
    m.slab(7.4, 9.5, 8.6, 24.5, 1.7, 'tide_crest', glow=True)
    rib(m, [(9.6, 20.0), (12.2, 22.6), (12.4, 26.0), (10.0, 28.8), (7.0, 29.4), (4.8, 28.0)], 3.2, 1.0, 1.7, 'saltglass', samples=2, edge='tide_crest', edge_width=0.6)
    rib(m, [(6.6, 22), (6.8, 25.4), (6.2, 27.8), (5.2, 28.8)], 1.6, 0.7, 2.0, 'tide_crest', glow=True)
    # foam along the lip and spray flung off the face
    m.teeth(12.4, 22.6, 7.0, 29.6, 6, 1.9, 'quartz', side=-1, depth=1.1, lean=0.5)
    for x, y, z, g in ((13.9, 17.5, 8.0, 1.5), (15.0, 20.5, 8.4, 1.1), (2.6, 23.0, 8.0, 1.2), (14.4, 27.5, 7.6, 1.0), (10.8, 31.0, 8.0, 1.3), (3.2, 29.6, 8.4, 0.9)):
        m.gem(x, y, g, g * 0.9, 'crystal_white', zc=z, glow=True)
    # a second, smaller wave standing behind the first, in white water
    rib(m, [(7.6, 11), (10.2, 14), (10.6, 17.6), (8.6, 20.2), (6.6, 20.8)], 2.6, 1.0, 1.0, 'tide_crest', zc=6.5, glow=True)
    rib(m, [(8.4, 12), (5.8, 15), (5.4, 18.4), (6.8, 21.0)], 2.2, 0.9, 1.0, 'saltglass', zc=9.6, edge='quartz', edge_width=0.4)
    m.teeth(8.4, 8.8, 8.4, 21, 7, 1.4, 'quartz', side=1, depth=0.9, lean=0.6, zc=9.4)
    m.spike(8, 24, 8, 27.6, 2.4, 'saltglass', 1.2, 4)


# ------------------------------------------------------------------ N-43-TH Long Thread: a needle that came through still trailing its thread

@model('n_43_th', grip=(8, 1))
def long_thread(m):
    # the handle is a reel of thread with two wooden flanges
    m.rod(8, -3.6, 5.6, 2.8, 'silk_thread')
    for y in (-3.8, 5.0):
        m.rod(8, y, y + 0.9, 4.8, 'wood_oak')
        m.rod(8, y + 0.2, y + 0.7, 5.2, 'lamp_brass')
    m.cone(8, -7.4, -3.8, 1.6, 2.6, 'silver', steps=4)
    m.gem(8, -7.9, 1.8, 1.6, 'energy_red', glow=True)
    # a brass collar and a long, thin needle with a gold eye
    m.rod(8, 5.8, 8.2, 2.6, 'lamp_brass')
    m.rod(8, 8.2, 9.0, 3.2, 'silver')
    m.blade(9, 26, 1.7, 0.9, 1.1, 'silver', steps=8, edge='quartz')
    m.spike(8, 26, 8, 31.4, 1.0, 'silver', 0.8, 5)
    m.slab(7.7, 9.5, 8.3, 25.5, 1.4, 'steel')
    m.ring(8, 22, 1.5, 0.55, 1.2, 'gold', 8)
    m.gem(8, 22, 1.3, 0.9, 'energy_red', glow=True)
    # thread wound along the blade, and a loose loop swung out of the eye
    pts_a = [(8 + 1.15 * math.sin(k * 0.9), 9.4 + k * 0.52) for k in range(26)]
    pts_b = [(8 + 1.15 * math.sin(k * 0.9 + math.pi), 9.4 + k * 0.52) for k in range(26)]
    m.path(pts_a, 0.5, 0.6, 'silk_thread', zc=8.8)
    m.path(pts_b, 0.5, 0.6, 'silk_thread', zc=7.2)
    loop = rise(11.2, 22.0, 3.6, 150, -120, 9)
    m.path(loop[:6], 0.8, 0.8, 'silk_thread', zc=8.0)
    rib(m, [(8.6, 22.4), (11.6, 25.4), (14.6, 23), (14.0, 18), (11.0, 14.5), (12.6, 10.5), (15.4, 8.4), (14.6, 4.0), (12.0, 1.6)], 0.9, 0.6, 0.9, 'silk_thread', zc=8.0)
    rib(m, [(7.4, 22.4), (4.2, 25.0), (1.8, 22.0), (2.6, 17.0), (5.4, 13.6), (4.0, 9.6), (1.2, 7.4)], 0.9, 0.5, 0.9, 'energy_amber', zc=7.8, glow=True)
    for x, y in ((14.6, 23), (14.0, 18), (12.6, 10.5), (2.6, 17.0), (4.0, 9.6)):
        m.gem(x, y, 1.1, 1.0, 'energy_red', glow=True, zc=8.0)
    # stitches left in the air near the point
    for k, (x, y) in enumerate(((10.6, 27.6), (5.6, 26.6), (10.8, 14.0), (5.2, 12.4))):
        m.bar(x - 0.8, y - 0.8, x + 0.8, y + 0.8, 0.45, 0.5, 'silk_thread')
        m.bar(x - 0.8, y + 0.8, x + 0.8, y - 0.8, 0.45, 0.5, 'silk_thread')
    m.chain([(8, -8), (10.4, -11), (8.4, -14)], 'silk_thread', link=1.6, thick=0.45)


# ------------------------------------------------------------------ N-46-FT Falling Timber: a pine at the moment it goes over

@model('n_46_ft', grip=(8, 0))
def falling_timber(m):
    haft(m, -6, 17, 2.1, 'wood_dark_oak', 'leather_dark', [(-4.5, 0.5), (4.5, 9)], bands=(12.4,), band='lamp_brass')
    m.rod(8, -7.6, -5.9, 3.6, 'timber_ring')
    m.rod(8, -8.0, -7.4, 3.0, 'lamp_brass')
    for y in (-2.5, 0.2, 2.9):
        m.rod(8, y, y + 0.35, 2.7, 'dark_iron')
    # the head: the hinge side is a stump with its cut face showing, the other side a broad bit
    rib(m, [(9.4, 13.4), (13.4, 14.4), (16.2, 19.0), (15.2, 24.4), (11.4, 27.4)], 4.0, 2.6, 1.8, 'steel', edge='silver', edge_width=0.7)
    m.slab(8.2, 14.0, 11.0, 27.0, 2.6, 'dark_iron')
    m.rbox(5.4, 19.6, 8.0, 4.6, 7.6, 3.0, 'wood_dark_oak', 'z', 8)
    m.rbox(5.4, 19.6, 9.65, 4.0, 7.0, 0.4, 'timber_ring', 'z', 8)
    m.rbox(3.4, 23.4, 8.0, 2.6, 3.8, 2.4, 'wood_oak', 'z', 24)
    m.box(2.6, 14.6, 6.8, 7.8, 16.0, 9.2, 'lamp_brass')
    # the crown: three tiers of needles leaning the way it is going, still green
    m.cone(8.4, 24, 31.4, 3.6, 0.5, 'leaf', steps=5, lean=-10)
    m.cone(8.2, 20, 28, 4.8, 0.8, 'leaf', steps=5, lean=-16, zc=8.0)
    m.cone(7.8, 16.6, 22.6, 4.2, 1.0, 'leaf', steps=4, lean=-24)
    m.teeth(4.2, 21, 12.4, 22, 6, 1.8, 'leaf', side=-1, depth=1.2, lean=0.3, zc=8.0)
    # the path of the fall drawn in light, and needles let go on the way
    m.arc(8, 0, 25, 62, 96, 0.8, 0.8, 'energy_amber', 10, zc=5.8, glow=True)
    m.arc(8, 0, 22, 62, 90, 0.5, 0.6, 'energy_green', 8, zc=10.4, glow=True)
    for x, y, a in ((12.2, 30.2, 20), (13.8, 24.0, 55), (1.6, 27.0, 10), (14.8, 15.4, 70), (2.2, 12.0, 40)):
        m.rbox(x, y, 8.0, 0.5, 2.4, 0.7, 'leaf', 'z', a)
        m.rbox(x, y, 8.0, 0.4, 1.6, 0.8, 'energy_green', 'z', a, glow=True)
    m.gem(8, 17.2, 2.4, 2.4, 'lamp_brass')
    m.gem(8, 17.2, 1.4, 2.7, 'energy_amber', glow=True)


# ------------------------------------------------------------------ N-47-RB Spare Rainbow: one that was kept whole and went solid

@model('n_47_rb', kind='bow', grip=(3.2, 8), scale=0.66)
def spare_rainbow(m):
    colours = ('enamel_red', 'enamel_orange', 'enamel_yellow', 'enamel_green', 'enamel_cyan', 'enamel_blue', 'enamel_purple')
    cx, R = 29.5, 26.3
    for i, tex in enumerate(colours):
        m.arc(cx, 8, R - 1.9 + i * 0.55, 140, 220, 0.62, 1.7, tex, 9)
    m.arc(cx, 8, R + 2.5, 142, 218, 0.7, 1.2, 'prism_flow', 8, glow=True)
    m.arc(cx, 8, R - 2.9, 142, 218, 0.7, 1.2, 'prism_flow', 8, glow=True, zc=8.0)
    # clouds at both ends, in white wool and snow
    for sy, y in ((1, 24.2), (-1, -8.2)):
        for dx, dy, w in ((0.6, 0, 4.6), (-2.6, -sy * 0.8, 3.4), (3.4, -sy * 1.2, 3.0), (0.4, sy * 1.6, 3.2)):
            m.rbox(7.2 + dx, y + dy, 8.0, w, w * 0.8, w * 0.9, 'cloth_white')
        m.rbox(7.4, y, 8.0, 2.4, 2.0, 2.6, 'snow')
    # the grip: a cloud cuff round a prism
    m.slab(1.2, 4.6, 5.0, 11.4, 3.8, 'cloth_white')
    m.slab(1.0, 6.4, 5.2, 9.6, 4.2, 'snow')
    m.gem(3.2, 8, 3.2, 3.0, 'crystal_white', glow=True)
    m.gem(3.2, 8, 1.7, 3.4, 'prism_flow', glow=True)
    # a ray out of the prism along the arrow, split in seven
    for i, tex in enumerate(('energy_red', 'energy_amber', 'energy_amber', 'energy_green', 'energy_blue', 'energy_blue', 'energy_magenta')):
        m.beam((4.6, 8 + (i - 3) * 0.28, 8), (9.4, 8 + (i - 3) * 0.9, 8), 0.3, 0.5, tex, glow=True)
    m.box(4.4, 7.0, 7.0, 6.0, 9.0, 9.0, 'lamp_brass')
    # the string is light
    m.slab(8.75, -8.2, 9.15, 24.2, 0.4, 'energy_white', glow=True)
    for y in (24.2, -8.2):
        m.gem(9.0, y, 1.6, 1.4, 'crystal_white', glow=True)
    for k in range(5):
        a = 150 + k * 15
        m.gem(cx + (R + 5) * math.cos(math.radians(a)), 8 + (R + 5) * math.sin(math.radians(a)), 1.0, 0.8, 'crystal_white', glow=True)


# ------------------------------------------------------------------ N-49-UR Upward Rain: a storm falling the wrong way, caught in an upturned umbrella

@model('n_49_ur', grip=(8, 0))
def upward_rain(m):
    haft(m, -8, 15, 1.9, 'wood_dark_oak', 'leather_dark', [(-5, 0), (5, 9)], cap='lamp_brass', bands=(3, 13), band='lamp_brass')
    m.gem(8, -9.6, 2.4, 2.4, 'crystal_blue', glow=True)
    # the canopy hangs open the wrong way up: a bowl of dark cloth on steel ribs, full of standing water
    m.cone(8, 15, 24, 1.2, 7.2, 'cloth_blue', steps=7, facets=4)
    for i in range(8):
        a = i * 45 + 22.5
        x1, z1 = 8 + 7.8 * math.cos(math.radians(a)), 8 + 7.8 * math.sin(math.radians(a))
        m.beam((8, 15.0, 8), (x1, 24.4, z1), 0.55, 0.55, 'steel', plane='yz' if abs(math.cos(math.radians(a))) < 0.4 else 'xy', over=0.2)
    m.ring(8, 24.2, 7.6, 0.7, 0.7, 'steel', 12, plane='xz')
    m.cone(8, 23.4, 24.2, 6.4, 6.6, 'tide_crest', steps=1, glow=True)
    # the rain rising out of the world below, in fine streaks that find the bowl
    for k, (x, z, y0, ln) in enumerate(((3.0, 6.0, 2, 5), (13.2, 9.5, 4, 6), (5.4, 12.8, 8, 5), (11.2, 4.2, 1, 6.5), (8.6, 13.4, 11, 4), (2.4, 10.4, 12, 4.4),
                                         (14.4, 6.4, 13, 4), (7.6, 3.2, 9, 5))):
        m.box(x - 0.3, y0, z - 0.3, x + 0.3, y0 + ln, z + 0.3, 'rain_rising', glow=True)
        m.gem(x, y0 + ln + 0.8, 0.9, 0.9, 'crystal_blue', zc=z, glow=True)
    # the drops that did not stop: a fountain thrown up out of the bowl, and the cloud behind it
    for dx, dy, dz, g in ((-3, 28, 0, 1.6), (3.4, 29.4, 1, 1.3), (0.4, 30.0, -1.6, 1.8), (-1.6, 26.6, 2.6, 1.2), (4.6, 27.4, -2.4, 1.1)):
        m.gem(8 + dx, dy, g, g, 'crystal_white', zc=8 + dz, glow=True)
    m.cone(8, 24.4, 30.4, 1.6, 0.4, 'crystal_blue', steps=4, facets=4)
    m.cone(8, 24.4, 30.4, 0.9, 0.2, 'rain_rising', steps=4, facets=4, glow=True)
    for dx, dy, w in ((-5.8, 14, 3.4), (5.6, 12.2, 3.8), (-3.6, 11, 3.0), (3.2, 9.4, 3.2)):
        m.rbox(8 + dx, dy, 8, w, w * 0.7, w * 0.8, 'cloth_grey')


# ------------------------------------------------------------------ N-51-LH Last Harvest: the field on the last day before the first frost

@model('n_51_lh', grip=(8, 2))
def last_harvest(m):
    # a long bent snath wrapped in straw, with a sheaf tied to it
    m.path([(8, -6), (8.2, 2), (8.6, 10), (9.0, 17), (9.0, 23)], 1.9, 1.9, 'wood_birch', taper=0.85)
    m.rod(8.1, -2.4, 1.0, 2.5, 'wheat_gold')
    m.rod(8.5, 5.4, 8.6, 2.5, 'wheat_gold')
    for y in (-6.4, 3.4, 12.6):
        m.rod(8.3 + (y + 6) * 0.05, y, y + 0.8, 2.7, 'lamp_brass')
    m.box(7.0, -7.6, 7.0, 9.4, -6, 9.0, 'wood_oak')
    m.gem(8, -8.2, 2.0, 2.0, 'energy_amber', glow=True)
    # a sheaf, tied at the waist with thread, ears out above and stalks below
    for i in range(9):
        a = -28 + i * 7
        m.rbox(10.8 + (i - 4) * 0.12, 9.2, 8.0 + (i - 4) * 0.22, 0.6, 9.0, 0.6, 'wheat_gold', 'z', a * 0.5)
        m.rbox(10.8 + math.sin(math.radians(a * 0.5)) * 4.4, 14.0, 8.0 + (i - 4) * 0.22, 0.95, 2.6, 0.95, 'hay', 'z', a * 0.5)
    m.rod(10.8, 7.8, 9.2, 3.0, 'silk_thread', depth=2.4, zc=8.0)
    # the blade: a long scythe curve, frost-white on the back and lit along the edge
    rib(m, [(9.0, 23.0), (5.6, 26.6), (0.6, 27.6), (-4.4, 25.8), (-8.0, 21.6)], 3.4, 0.9, 1.4, 'steel', samples=2, edge='energy_amber', edge_width=0.65)
    rib(m, [(9.2, 24.0), (5.8, 27.6), (0.6, 28.8), (-4.6, 27.0), (-8.6, 22.4)], 1.0, 0.4, 1.6, 'ice', samples=2)
    m.box(8.0, 21.4, 7.0, 10.4, 24.6, 9.0, 'lamp_brass')
    m.gem(9.2, 23.0, 1.8, 2.4, 'energy_amber', glow=True)
    m.teeth(7.6, 25.8, -6.6, 24.6, 7, 1.4, 'ice', side=1, depth=0.9, lean=0.0)
    # leaves let go and left hanging where they were
    for x, y, z, a in ((-2.5, 19.6, 8, 20), (-5.5, 16.4, 8.8, -30), (2.5, 21.2, 6.8, 50), (14.2, 18.4, 8, 12), (13.2, 25.4, 7.4, -40), (-1.2, 12.4, 8, 70), (15.0, 5.0, 8, 0)):
        m.rbox(x, y, z, 1.8, 2.4, 0.5, 'clay_orange', 'z', a)
        m.rbox(x, y, z, 0.3, 2.2, 0.6, 'energy_amber', 'z', a, glow=True)
    m.chain([(10.8, 7.8), (13.8, 4.6), (14.4, 0.6)], 'silk_thread', link=1.6, thick=0.4)


# ------------------------------------------------------------------ N-52-SH Spoil Heap: what one hole came to when the copy kept all of it

@model('n_52_sh', grip=(8, 2))
def spoil_heap(m):
    # a long-handled spade with a D grip
    haft(m, -4, 19, 2.1, 'wood_oak', 'leather_dark', [(-2.5, 1.6), (6, 9.5)], bands=(14.5,), band='lamp_brass')
    m.rod(8, -4.4, -2.8, 2.8, 'lamp_brass')
    m.slab(4.4, -7.2, 11.6, -4.4, 2.2, 'wood_oak')
    m.slab(4.2, -7.4, 5.6, -2.8, 2.4, 'wood_oak').slab(10.4, -7.4, 11.8, -2.8, 2.4, 'wood_oak')
    m.slab(4.2, -7.6, 11.8, -6.8, 2.6, 'lamp_brass')
    # the blade is a ring of packed earth round a hole that does not stop
    m.box(4.8, 18.8, 6.6, 11.2, 20.8, 9.4, 'lamp_brass')
    m.ring(8, 25.4, 5.6, 2.4, 2.8, 'spoil_clay', 12)
    m.ring(8, 25.4, 3.5, 1.0, 3.0, 'steel', 10)
    m.cone(8, 21.6, 22.8, 2.6, 3.4, 'riveted_iron', steps=1)
    m.slab(4.6, 21.6, 11.4, 29.2, 1.0, 'void_matter')
    m.gem(8, 25.4, 5.2, 1.2, 'energy_void', zc=8.3, glow=True)
    m.gem(8, 25.4, 2.8, 1.6, 'obsidian', zc=8.4)
    m.gem(8, 25.4, 1.2, 1.8, 'energy_white', zc=8.5, glow=True)
    # the heap: a mound still sliding off the edge of the blade, with stones and roots in it
    for dx, dy, w, h in ((0, 0, 7.0, 2.4), (-0.4, 2.0, 5.0, 2.0), (0.4, 3.6, 3.0, 1.8), (0.0, 4.8, 1.4, 1.4)):
        m.rbox(8 + dx + 5.8, 17.4 + dy - 1.0, 8, w, h, w * 0.7, 'spoil_clay', 'z', -8)
    for x, y, z, a in ((13.6, 21.8, 8.4, 20), (15.6, 16.6, 7.6, 0), (11.4, 14.2, 8.8, 30), (14.8, 13.0, 8.0, 12)):
        m.rbox(x, y, z, 1.9, 1.5, 1.6, 'cobble', 'z', a)
    m.chain([(13.2, 22.6), (15.4, 19.2), (14.2, 15.0), (16.0, 11.0)], 'wood_oak', link=1.7, thick=0.5)
    m.rbox(3.6, 22.0, 8, 4.2, 1.0, 1.4, 'wood_dark_oak', 'z', 30)
    m.rbox(4.0, 30.2, 8, 3.8, 0.8, 1.2, 'wood_dark_oak', 'z', -34)
    for x, y in ((12.8, 9.8), (15.4, 12.6), (4.6, 17.6)):
        m.gem(x, y, 1.1, 1.0, 'gold')
    m.teeth(2.4, 20.2, 2.4, 30.4, 5, 1.5, 'spoil_clay', side=1, depth=1.6)


# ------------------------------------------------------------------ N-54-BW Burrow: a pick that went in and has not yet come out

@model('n_54_bw', grip=(8, 0))
def burrow(m):
    haft(m, -6, 17, 2.1, 'wood_dark_oak', 'wrap_black', [(-4.5, 1), (5, 9.5)], bands=(12.6,), band='lamp_brass', cap='lamp_brass')
    m.gem(8, -8.6, 2.6, 2.4, 'energy_amber', glow=True)
    # the head: a hub with a plain pick point to the left and a drill to the right
    m.box(5.4, 16.6, 6.2, 10.6, 21.0, 9.8, 'riveted_iron')
    m.rod(8, 21.0, 22.0, 5.8, 'lamp_brass', depth=4.2)
    m.gem(8, 18.8, 2.4, 4.0, 'energy_amber', glow=True)
    rib(m, [(5.8, 19.2), (2.0, 20.4), (-1.6, 19.6), (-4.6, 16.4)], 3.0, 0.5, 2.0, 'steel', samples=2, edge='silver', edge_width=0.6)
    m.spike(-4.6, 16.4, -6.6, 12.6, 1.4, 'steel', 1.4, 3)
    m.slab(-1.0, 19.6, 6.0, 21.2, 2.6, 'dark_iron')
    # the drill: a taper of flights turned a little further each time, carrying cuttings
    for i in range(9):
        t = i / 8
        x = 10.4 + i * 1.65
        w = 4.6 * (1 - 0.82 * t) + 0.5
        m.rbox(x, 19.4, 8, 1.3, w, w * 0.8, 'steel', 'x', i * 40)
        m.rbox(x + 0.1, 19.4, 8, 0.7, w * 0.86, w * 0.7, 'energy_amber', 'x', i * 40 + 20, glow=True) if i % 2 == 0 else None
    m.spike(24.0, 19.4, 27.4, 19.4, 0.9, 'silver', 0.9, 3)
    m.rbox(17.6, 19.4, 8, 14.0, 1.0, 1.0, 'dark_iron')
    # a lump of rock dragged out with it, split by lit seams
    for x, y, z, sx, sy, sz, a in ((10.8, 13.4, 8.0, 4.4, 3.8, 4.0, 20), (13.6, 15.2, 7.0, 3.0, 2.6, 2.8, -15), (8.6, 14.6, 9.6, 3.0, 2.4, 2.6, 40)):
        m.rbox(x, y, z, sx, sy, sz, 'stone', 'z', a)
    m.rbox(11.2, 13.8, 8.0, 0.5, 3.6, 4.2, 'crystal_amber', 'z', 20, glow=True)
    m.gem(13.8, 15.6, 1.4, 1.2, 'energy_amber', zc=7.0, glow=True)
    # grit thrown off the bit, standing in the air
    for x, y, z in ((19.4, 23.2, 6.8), (22.4, 16.6, 9.4), (15.4, 22.6, 9.6), (25.6, 22.0, 8.0), (18.0, 15.6, 6.6), (21.0, 24.6, 8.4)):
        m.rbox(x, y, z, 0.9, 0.9, 0.9, 'spoil_clay', 'z', 30)
    m.arc(20, 19.4, 5.8, 110, 250, 0.6, 0.6, 'energy_amber', 6, plane='yz', glow=True, zc=8.0)


# ------------------------------------------------------------------ N-58-LR the Lamp Room suit: the top of a lighthouse, worn

@model('lamp_room_helmet', kind='helmet')
def lamp_room_helmet(m):
    # a brass cap and brow, a gallery rail round the crown and a lantern on top with the lens still turning in it
    m.box(0.5, 8.4, 0.5, 15.5, 12.0, 15.5, 'lamp_brass')
    m.box(0.2, 11.4, 0.2, 15.8, 12.6, 15.8, 'riveted_brass')
    m.box(0.3, 7.8, 0.3, 15.7, 8.8, 15.7, 'bronze')
    for x in (2.0, 5.0, 8.0, 11.0, 14.0):
        m.box(x - 0.35, 10.4, 0.1, x + 0.35, 11.4, 0.6, 'dark_iron')
    # the open face behind a slit of amber glass, with a brass beak guard
    m.box(2.2, 7.0, 0.0, 13.8, 8.4, 0.7, 'glass_amber', glow=False)
    m.box(1.6, 5.4, 0.2, 14.4, 7.0, 0.9, 'lamp_brass')
    m.box(6.8, 3.6, -0.3, 9.2, 7.0, 0.5, 'bronze')
    for s_, x in ((-1, 0.0), (1, 15.2)):
        m.box(x, 3.4, 2.4, x + 0.8, 8.0, 13.6, 'lamp_brass')
        m.ring(x + 0.4, 5.8, 1.5, 0.45, 0.8, 'steel', 8, plane='yz', zc=8.0)
        m.gem(x + 0.4, 5.8, 1.5, 0.9, 'glass_amber', axis='x', zc=8.0)
    m.box(1.0, 2.6, 14.4, 15.0, 8.4, 15.6, 'lamp_brass')
    m.box(2.4, 4.2, 15.4, 13.6, 7.6, 16.2, 'riveted_brass')
    # the gallery: a floor, posts and a rail
    m.box(-1.0, 12.6, -1.0, 17.0, 13.4, 17.0, 'copper_patina')
    m.ring(8, 15.0, 8.6, 0.55, 0.55, 'steel', 16, plane='xz')
    for a in range(0, 360, 45):
        x, z = 8 + 8.6 * math.cos(math.radians(a)), 8 + 8.6 * math.sin(math.radians(a))
        m.box(x - 0.3, 13.4, z - 0.3, x + 0.3, 15.2, z + 0.3, 'steel')
    # the lantern: eight mullions round amber panes, and a lens that glows
    for a in range(0, 360, 45):
        x, z = 8 + 5.0 * math.cos(math.radians(a + 22.5)), 8 + 5.0 * math.sin(math.radians(a + 22.5))
        m.box(x - 0.45, 13.4, z - 0.45, x + 0.45, 21.4, z + 0.45, 'lamp_brass')
    m.cone(8, 13.6, 21.2, 4.4, 4.4, 'glass_amber', steps=3, facets=8)
    m.cone(8, 13.8, 21.0, 2.5, 2.5, 'lens_glow', steps=4, facets=8, glow=True)
    for y in (15.2, 17.2, 19.2):
        m.ring(8, y, 3.0, 0.5, 0.5, 'saltglass', 8, plane='xz')
    m.gem(8, 17.4, 2.2, 2.2, 'energy_white', zc=8.0, glow=True)
    m.ring(8, 21.6, 5.4, 0.8, 0.8, 'lamp_brass', 12, plane='xz')
    m.cone(8, 21.8, 26.6, 5.6, 0.9, 'copper_patina', steps=6, facets=8)
    m.cone(8, 26.4, 27.4, 1.6, 1.6, 'gold', steps=1)
    m.gem(8, 28.4, 2.0, 2.0, 'energy_amber', glow=True)
    m.rod(8, 27.4, 31.0, 0.5, 'steel')
    m.beam((8, 30.0, 8), (11.6, 30.6, 8), 0.7, 0.4, 'steel')
    # a fan of light thrown out the front and one behind, frozen at the angle it had
    for ang, ln in ((-26, 9), (0, 11), (26, 9)):
        a = math.radians(ang)
        m.beam((8, 17.4, 4.0), (8 + ln * math.sin(a), 17.4, 4.0 - ln * math.cos(a)), 1.4, 0.35, 'lens_glow', plane='xz', glow=True)
    m.beam((8, 17.4, 12.0), (8 - 4.0, 17.4, 12.0 + 7), 1.2, 0.35, 'lens_glow', plane='xz', glow=True)


# ------------------------------------------------------------------ the relics

@model('n_45_fm', kind='block')
def fog_matchbox(m):
    # A matchbox with a fog bank in it. The drawer will not close all the way.
    m.box(2.5, 2.0, 4.5, 13.5, 3.0, 11.5, 'wood_oak')
    m.box(2.5, 3.0, 4.5, 13.5, 4.0, 5.2, 'wood_oak').box(2.5, 3.0, 10.8, 13.5, 4.0, 11.5, 'wood_oak')
    m.box(2.5, 3.0, 4.5, 3.2, 8.2, 11.5, 'wood_oak').box(12.8, 3.0, 4.5, 13.5, 8.2, 11.5, 'wood_oak')
    m.box(2.2, 7.6, 4.2, 13.8, 8.6, 11.8, 'cloth_red')
    m.box(2.8, 7.7, 5.2, 13.2, 8.7, 10.8, 'rune_gold')
    for x, y, z, s in ((5, 5, 8, 4.0), (8.6, 6.6, 7.2, 4.6), (11, 5.8, 8.8, 3.6), (7, 9.6, 8.4, 4.8), (10.2, 10.4, 7.6, 4.0), (5.2, 11.4, 8.2, 3.2), (8.2, 13.6, 8, 3.0)):
        m.rbox(x, y, z, s, s * 0.8, s * 0.9, 'cloth_white', 'y', 20 + x * 5)
    m.rbox(8.4, 9.0, 8, 3.6, 2.8, 3.6, 'energy_white', 'y', 30, glow=True)
    m.box(11.4, 3.2, 3.8, 12.2, 4.4, 4.5, 'glass_smoke')
    m.beam((13.6, 5.0, 8), (15.0, 2.6, 8), 0.5, 0.5, 'brass')
    for dx, dy in ((14.6, 2.8), (14.0, 1.6)):
        m.rbox(dx, dy, 8, 0.8, 0.8, 0.8, 'cloth_grey', 'z', 40)


@model('n_53_lw', kind='block')
def lump_of_weight(m):
    # A weight from a scale. It is one kilogram on any other scale. It sinks into any table it is put on.
    m.box(3, 1, 3, 13, 3.2, 13, 'dark_iron')
    m.box(3.6, 3.2, 3.6, 12.4, 4.2, 12.4, 'riveted_iron')
    m.cone(8, 4.2, 9.4, 4.2, 3.2, 'dark_iron', steps=4)
    m.cone(8, 9.4, 12.0, 3.4, 2.0, 'steel', steps=3)
    m.ring(8, 13.2, 1.8, 0.8, 0.8, 'steel', 8, plane='xy')
    m.rbox(8, 7.0, 3.4, 5.0, 3.0, 0.4, 'lamp_brass', 'x', 0)
    m.rbox(8, 6.9, 3.2, 3.2, 1.6, 0.3, 'dark_iron', 'x', 0)
    for dx in (-5.0, 5.0):
        m.gem(8 + dx, 1.2, 2.0, 2.0, 'spoil_clay')
    m.box(1.4, 0.2, 1.4, 14.6, 0.7, 14.6, 'energy_void', glow=True)
    m.arc(8, 0.9, 7.6, 0, 360, 0.5, 0.4, 'void_matter', 12, plane='xz')
    for a in range(0, 360, 90):
        x, z = 8 + 6.0 * math.cos(math.radians(a + 45)), 8 + 6.0 * math.sin(math.radians(a + 45))
        m.box(x - 0.5, 0.6, z - 0.5, x + 0.5, 1.4, z + 0.5, 'obsidian')


@model('n_59_sf', kind='block')
def snowfall_under_glass(m):
    # A dome of glass with one snowfall in it, mid-fall. It has not reached the floor in decades.
    m.cone(8, 1.0, 3.6, 6.8, 6.2, 'lamp_brass', steps=2, facets=4)
    m.box(2.2, 3.6, 2.2, 13.8, 4.4, 13.8, 'riveted_brass')
    m.cone(8, 4.4, 15.0, 5.6, 5.6, 'glass', steps=4, facets=8)
    m.cone(8, 4.5, 14.6, 5.0, 5.0, 'glass_blue', steps=4, facets=8)
    m.ring(8, 14.6, 4.6, 0.5, 0.5, 'steel', 10, plane='xz')
    m.cone(8, 4.6, 6.4, 4.4, 3.8, 'snow', steps=2)
    for x, y, z, g in ((5.0, 12.4, 7.2, 1.2), (9.6, 11.2, 8.8, 1.4), (7.2, 9.2, 6.4, 1.0), (10.6, 8.2, 9.6, 1.2), (5.8, 7.0, 9.4, 1.4), (8.4, 13.6, 8.2, 1.0), (11.2, 12.8, 6.8, 0.9)):
        m.gem(x, y, g, g * 0.8, 'snowflake' if False else 'crystal_white', zc=z, glow=True)
    m.rbox(8, 8.6, 8, 2.4, 3.4, 2.4, 'crystal_white', 'y', 45, glow=True)
    m.rbox(8, 8.6, 8, 1.2, 4.4, 1.2, 'energy_white', 'y', 0, glow=True)
    m.box(7.3, 6.4, 7.3, 8.7, 6.8, 8.7, 'steel')


# ------------------------------------------------------------------ the armour icons

icons('lamp_room', pieces=('chestplate', 'leggings', 'boots'), main='enamel_white', trim='lamp_brass', dark='enamel_red', accent='copper_patina', lit='lens_glow',
      arms='pads', front='plate', legs='full', boots='tall')
