"""Care packages: parcels that turn up where they should not, wrapped by something that has only read about wrapping. Pastel
pink, cream and white, warm gold thread, a ribbon on everything and one detail slightly off on each. Held things stand upright
with the middle at x 8, z 8. The front of a model faces +z. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403


def bow_knot(m, cx, cy, s=1.0, ang=0.0, zc=8.0, tex='satin_pink', knot='gold_thread', tails=True, extra=False, tail_tex=None):
    """A ribbon bow: two loops, a knot and two tails. ang turns it about its knot (degrees). extra adds a third loop, which is
    the slightly wrong thing every parcel has."""
    a = math.radians(ang)
    ca, sa = math.cos(a), math.sin(a)

    def at(x, y):
        return (cx + (x * ca - y * sa) * s, cy + (x * sa + y * ca) * s)

    loop = [(0.5, 0.2), (2.2, 2.3), (5.0, 2.1), (6.0, -0.3), (4.0, -2.3), (1.4, -1.3)]
    for side in (-1, 1):
        m.ribbon([at(side * x, y) for x, y in loop], 1.25 * s, 1.0 * s, 0.9 * s + 0.4, tex, samples=2, zc=zc)
    if extra:
        m.ribbon([at(x * 0.5, 0.8 + y * 0.9) for x, y in ((0.0, 0.5), (0.8, 2.4), (-0.4, 4.1), (-1.6, 2.6), (-0.6, 0.8))], 0.9 * s, 0.8 * s, 0.8 * s + 0.3,
                 tex, samples=2, zc=zc)
    if tails:
        for side in (-1, 1):
            m.ribbon([at(side * 0.5, -0.8), at(side * 1.7, -3.0), at(side * 2.9, -5.6)], 1.2 * s, 0.9 * s, 0.7 * s + 0.3, tail_tex or tex, samples=2, zc=zc - 0.2)
    kx, ky = at(0, 0)
    m.rbox(kx, ky, zc, 1.9 * s, 2.1 * s, 1.5 * s + 0.4, knot, 'z', ang)
    return m


def heart(m, cx, cy, s=2.0, zc=8.0, tex='energy_rose', **more):
    """Two lobes and a point, each a square on its corner."""
    d = 0.7 * s
    m.gem(cx - 0.27 * s, cy + 0.2 * s, 0.62 * s, d, tex, zc=zc, **more)
    m.gem(cx + 0.27 * s, cy + 0.2 * s, 0.62 * s, d, tex, zc=zc, **more)
    m.gem(cx, cy - 0.12 * s, 0.84 * s, d, tex, zc=zc, **more)
    return m


def note(m, cx, cy, s=1.0, zc=8.0, tex='energy_rose', **more):
    """An eighth note."""
    m.gem(cx, cy, 1.5 * s, 0.7 * s + 0.2, tex, zc=zc, **more)
    m.rod(cx + 0.62 * s, cy, cy + 3.7 * s, 0.4 * s + 0.1, tex, depth=0.5 * s + 0.15, zc=zc, **more)
    m.bar(cx + 0.62 * s, cy + 3.6 * s, cx + 2.0 * s, cy + 2.3 * s, 0.5 * s + 0.1, 0.5 * s + 0.15, tex, zc=zc, **more)
    return m


def sparkle(m, cx, cy, s=1.0, zc=8.0, tex='glitter_foil'):
    """A four pointed twinkle: two thin bars crossed."""
    m.box(cx - 0.17 * s, cy - s, zc - 0.15, cx + 0.17 * s, cy + s, zc + 0.15, tex, glow=True)
    m.box(cx - s, cy - 0.17 * s, zc - 0.15, cx + s, cy + 0.17 * s, zc + 0.15, tex, glow=True)
    return m


def spiral(m, x, y0, y1, width, tex, step=2.2, depth=2.4, zc=8.0):
    """A ribbon wound round an upright shaft: slanted strips across the front."""
    y = y0
    while y + step * 0.7 < y1:
        m.bar(x - width * 0.45, y, x + width * 0.45, y + step * 0.7, 0.9, depth, tex, zc=zc)
        y += step
    return m


# ------------------------------------------------------------------ the weapons

@model('lullaby_box', grip=(8, 0))
def lullaby_box(m):
    # A music box on a stick. The dancer turns to a tune nobody wrote and she has one arm too many.
    m.rod(8, -6.5, 13, 1.7, 'enamel_white')
    for y in (-4.8, 0.4, 5.6, 10.6):
        m.rod(8, y, y + 0.9, 2.3, 'gold_thread')
    spiral(m, 8, -3.6, 10, 1.9, 'sheen_ribbon', 2.3, 2.4)
    m.cone(8, -8.8, -6.4, 0.9, 1.7, 'gold', steps=3)
    heart(m, 8, -10.0, 2.0, 8.0, 'energy_rose', glow=True)
    m.cone(8, 12.4, 14.2, 1.2, 3.6, 'gold', steps=2)
    # the box: porcelain with a gold thread rim and a lace front, lid thrown back
    m.box(4.0, 14.2, 5.0, 12.0, 18.6, 11.0, 'porcelain_rose')
    m.box(3.7, 13.9, 4.7, 12.3, 14.9, 11.3, 'gold_thread').box(3.7, 18.0, 4.7, 12.3, 18.9, 11.3, 'gold_thread')
    m.box(4.4, 15.4, 11.0, 11.6, 17.6, 11.25, 'lace_cream')
    heart(m, 8, 16.5, 2.3, 11.55, 'energy_rose', glow=True)
    m.rbox(8, 21.7, 4.2, 8.4, 0.9, 5.8, 'quilt_pink', 'x', 62)
    m.rbox(8, 21.7, 3.85, 7.6, 0.4, 5.2, 'satin_cream', 'x', 62)
    # the works: a comb, a pinned drum and a dancer on a spring
    m.box(4.8, 18.9, 6.2, 11.2, 19.3, 7.5, 'brass')
    for i in range(7):
        m.box(5.0 + i * 0.9, 19.3, 6.3, 5.5 + i * 0.9, 19.9 + (i % 3) * 0.35, 6.8, 'brass')
    m.box(4.8, 18.9, 8.2, 11.2, 20.1, 9.6, 'riveted_brass')
    for i in range(5):
        m.box(5.4 + i * 1.2, 20.1, 8.6 + (i % 2) * 0.5, 5.7 + i * 1.2, 20.7, 8.9 + (i % 2) * 0.5, 'energy_rose', glow=True)
    m.cone(8, 19.0, 19.7, 1.7, 1.7, 'gold', zc=9.3, steps=1)
    m.cone(8, 19.7, 22.0, 2.3, 0.5, 'satin_pink', zc=9.3, steps=3)
    m.rod(8, 22.0, 23.6, 0.8, 'satin_cream', zc=9.3)
    m.gem(8, 24.3, 1.5, 1.4, 'porcelain_rose', zc=9.3)
    m.box(7.5, 25.0, 9.0, 8.5, 25.9, 9.6, 'satin_pink')
    m.bar(8, 23.2, 6.0, 25.0, 0.4, 0.4, 'satin_cream', zc=9.3).bar(8, 23.2, 10.2, 24.4, 0.4, 0.4, 'satin_cream', zc=9.3)
    m.bar(8, 23.0, 9.4, 21.4, 0.4, 0.4, 'satin_cream', zc=9.3)
    # the key in the side: a heart on a stalk
    m.bar(12.0, 16.4, 14.6, 16.4, 0.7, 0.7, 'gold')
    heart(m, 15.6, 16.6, 2.0, 8.0, 'gold')
    # notes drifting up from the box
    note(m, 3.3, 22.6, 1.25)
    note(m, 13.3, 24.6, 1.1)
    note(m, 5.2, 27.4, 0.95)
    heart(m, 11.4, 29.6, 1.3, 8.0, 'energy_rose', glow=True)
    sparkle(m, 2.6, 27.0, 0.9)
    sparkle(m, 14.8, 21.4, 0.8)
    bow_knot(m, 8, 12.2, 0.85, zc=9.6, tex='satin_pink')


@model('stand_in_bear', grip=(8, 0))
def stand_in_bear(m):
    # A plush on a pole. One eye is a button and one is a coin. It was made to take hits for somebody.
    m.rod(8, -7.5, 9.5, 1.7, 'wrap_cord')
    for y in (-5.5, -1.0, 3.5):
        m.rod(8, y, y + 0.9, 2.3, 'gold_thread')
    spiral(m, 8, -4.5, 8, 1.9, 'satin_cream', 2.6, 2.4)
    m.cone(8, -9.6, -7.2, 0.9, 1.6, 'gold', steps=3)
    # the body: a short, round torso with an arm hugging the pole and one waving
    m.cone(8, 8.6, 14.8, 3.0, 4.0, 'quilt_pink', steps=4)
    m.cone(8, 12.0, 14.8, 4.0, 3.2, 'quilt_pink', steps=2)
    m.bar(5.0, 13.4, 3.0, 10.0, 2.0, 2.0, 'quilt_pink')
    m.bar(11.0, 13.4, 13.2, 17.0, 2.0, 2.0, 'quilt_pink')
    m.gem(13.8, 17.8, 2.0, 2.0, 'satin_pink')
    m.box(6.0, 10.0, 10.8, 10.0, 12.6, 11.5, 'satin_cream')
    # the head
    m.cone(8, 14.5, 19.7, 3.4, 5.7, 'satin_pink', steps=4)
    m.cone(8, 19.7, 25.5, 5.7, 2.8, 'satin_pink', steps=4)
    for x in (3.6, 12.4):
        m.gem(x, 25.4, 4.6, 3.0, 'satin_pink')
        m.gem(x, 25.4, 2.6, 0.5, 'satin_cream', zc=9.7)
    m.box(5.3, 16.9, 10.6, 10.7, 20.6, 14.0, 'satin_cream')
    m.box(7.2, 19.2, 13.6, 8.8, 20.5, 14.5, 'obsidian')
    m.box(7.9, 17.6, 13.4, 8.2, 19.2, 13.7, 'wrap_black')
    m.bar(8.1, 17.7, 6.4, 17.9, 0.3, 0.4, 'wrap_black', zc=13.4).bar(8.1, 17.7, 9.8, 17.9, 0.3, 0.4, 'wrap_black', zc=13.4)
    m.gem(5.2, 22.6, 2.9, 1.2, 'gold', zc=12.7)
    m.gem(5.2, 22.6, 1.1, 1.4, 'wrap_black', zc=12.9)
    m.gem(10.8, 22.6, 3.2, 1.2, 'silver', zc=12.7)
    m.box(9.6, 22.5, 13.3, 12.0, 22.9, 13.6, 'wrap_black').box(10.6, 21.5, 13.3, 11.0, 23.8, 13.6, 'wrap_black')
    # a patch sewn on the forehead and a blush
    m.slab(7.0, 23.9, 9.8, 25.4, 0.9, 'gift_paper', zc=11.1)
    m.box(6.8, 23.7, 11.5, 10.0, 23.85, 11.65, 'gold_thread').box(6.8, 25.45, 11.5, 10.0, 25.6, 11.65, 'gold_thread')
    m.gem(4.2, 20.2, 1.5, 0.5, 'satin_pink', zc=12.2)
    m.gem(11.8, 20.2, 1.5, 0.5, 'satin_pink', zc=12.2)
    bow_knot(m, 8, 14.6, 1.15, zc=12.0, tex='satin_pink', knot='gold')
    heart(m, 14.2, 27.0, 2.6, 8.0, 'energy_rose', glow=True)
    heart(m, 2.2, 15.0, 1.4, 8.0, 'energy_rose', glow=True)
    sparkle(m, 12.0, 30.0, 0.8)


@model('bowknot_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def bowknot_bow(m):
    # A bow made of bows. The big knot at the grip has a third loop that nobody tied.
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    lower = [(x, 16 - y) for x, y in upper]
    for limb in (upper, lower):
        m.path(limb, 1.9, 1.5, 'satin_pink', taper=0.55)
        m.path([(x + 0.55, y) for x, y in limb], 0.55, 1.9, 'gold_thread', taper=0.6)
        m.path([(x - 0.3, y) for x, y in limb], 0.35, 1.7, 'sheen_ribbon', taper=0.6, glow=True)
    heart(m, 9.6, 25.9, 2.2, 8.0, 'energy_rose', glow=True)
    heart(m, 9.6, -9.9, 2.2, 8.0, 'energy_rose', glow=True)
    bow_knot(m, 5.6, 19.4, 0.55, ang=-68, tex='satin_cream', tails=False)
    bow_knot(m, 5.6, -3.4, 0.55, ang=68, tex='satin_cream', tails=False)
    # the riser: a cream stave under the big knot with a lit slit
    m.slab(1.9, 4.8, 4.8, 11.2, 3.4, 'satin_cream')
    m.slab(1.6, 4.4, 5.0, 5.4, 3.6, 'gold_thread').slab(1.6, 10.6, 5.0, 11.6, 3.6, 'gold_thread')
    m.slab(2.9, 5.8, 3.6, 10.2, 3.9, 'energy_rose', glow=True)
    bow_knot(m, 3.4, 8, 1.55, ang=90, zc=9.6, tex='satin_pink', knot='gold', tails=False, extra=True)
    m.box(4.6, 7.4, 6.8, 6.4, 8.6, 9.2, 'brass')
    for k, (dx, ln) in enumerate(((0.0, 5.2), (1.2, 4.0), (-1.0, 3.2))):
        m.ribbon([(2.6 + dx, 4.6), (2.2 + dx, 2.4), (2.8 + dx, 4.6 - ln)], 1.1, 0.8, 0.6, 'satin_pink' if k != 1 else 'satin_cream', samples=2, zc=9.4 + k * 0.2)
    m.slab(8.75, -8.4, 9.05, 24.4, 0.4, 'gold_thread')
    sparkle(m, 12.0, 22.4, 1.0)
    sparkle(m, 11.4, -5.6, 0.9)


@model('elsewhere_globe', grip=(8, 0))
def elsewhere_globe(m):
    # A snow globe on a stick. The weather inside is not from here and the little house hangs from the glass roof.
    m.rod(8, -7.0, 10, 1.7, 'enamel_white')
    for y in (-5.2, 0.0, 5.2):
        m.rod(8, y, y + 0.9, 2.3, 'gold_thread')
    spiral(m, 8, -4.2, 9, 1.9, 'satin_cream', 2.5, 2.4)
    m.cone(8, -9.0, -6.6, 0.9, 1.6, 'gold', steps=3)
    m.cone(8, 9.4, 12.8, 1.4, 4.5, 'porcelain_rose', steps=3)
    m.box(3.1, 12.4, 3.1, 12.9, 13.4, 12.9, 'gold_thread')
    bow_knot(m, 8, 9.0, 0.95, zc=10.4, tex='satin_pink', tails=True)
    # the globe: blue glass, a gold seam and a cradle of three prongs
    m.cone(8, 13.4, 19.6, 3.4, 6.8, 'glass_blue', steps=4, facets=4)
    m.cone(8, 19.6, 25.8, 6.8, 3.2, 'glass_blue', steps=4, facets=4)
    m.ring(8, 19.6, 6.9, 0.55, 0.55, 'gold', 12, zc=8.0, plane='xz')
    for a in (30, 150, 270):
        x, z = 8 + 6.1 * math.cos(math.radians(a)), 8 + 6.1 * math.sin(math.radians(a))
        m.box(x - 0.35, 13.4, z - 0.35, x + 0.35, 19.4, z + 0.35, 'gold')
    m.cone(8, 25.6, 28.4, 1.5, 0.3, 'gold', steps=3)
    heart(m, 8, 29.8, 1.6, 8.0, 'energy_rose', glow=True)
    # inside: snow, a cloud, a sun and the house hung upside down
    m.cone(8, 13.7, 15.4, 3.4, 2.0, 'snow', steps=2)
    m.cone(8, 19.4, 22.6, 0.3, 2.9, 'brick_red', steps=3, zc=8.0)
    m.box(6.5, 22.6, 6.5, 9.5, 24.8, 9.5, 'wood_birch')
    m.box(7.5, 22.7, 9.5, 8.5, 24.0, 9.7, 'energy_amber', glow=True)
    m.box(6.7, 24.8, 6.7, 7.3, 26.0, 7.3, 'brick')
    for x, y, z in ((4.6, 17.2, 5.6), (11.2, 18.4, 10.6), (6.2, 21.4, 11.0), (10.6, 15.4, 5.6), (5.0, 14.8, 9.6), (11.0, 22.4, 5.4), (8.6, 17.0, 11.2)):
        m.gem(x, y, 0.8, 0.8, 'glitter_foil', zc=z, glow=True)
    m.box(9.2, 23.6, 5.4, 12.2, 24.4, 8.0, 'cloth_white').box(9.9, 24.4, 5.9, 11.7, 25.0, 7.5, 'cloth_white')
    m.gem(4.7, 24.0, 1.7, 1.2, 'energy_amber', zc=8.2, glow=True)
    m.box(4.8, 19.4, 7.9, 5.0, 21.0, 8.1, 'glass_blue').box(11.0, 19.0, 7.9, 11.2, 20.6, 8.1, 'glass_blue')
    sparkle(m, 14.4, 28.0, 1.0)
    sparkle(m, 1.8, 24.5, 0.8)


@model('unpicking_shears', grip=(8, 3))
def unpicking_shears(m):
    # Sewing scissors with long blades. A third finger loop, a spool of gold thread and the offcuts it has already taken.
    m.spike(8.0, 11.0, 4.2, 31.0, 4.0, 'steel', 1.3, 7, zc=7.4)
    m.spike(8.0, 11.0, 11.8, 31.0, 4.0, 'steel', 1.3, 7, zc=8.6)
    m.spike(8.2, 12.8, 5.2, 29.6, 0.8, 'energy_rose', 1.6, 6, zc=7.4, glow=True)
    m.spike(7.8, 12.8, 10.8, 29.6, 0.8, 'energy_rose', 1.6, 6, zc=8.6, glow=True)
    m.bar(8.0, 11.0, 4.5, 30.4, 0.5, 1.6, 'silver', zc=7.4).bar(8.0, 11.0, 11.5, 30.4, 0.5, 1.6, 'silver', zc=8.6)
    m.bar(8.0, 11.0, 11.4, 4.6, 1.8, 1.3, 'gold', zc=7.5).bar(8.0, 11.0, 4.6, 4.6, 1.8, 1.3, 'gold', zc=8.5)
    m.ring(11.8, 2.4, 2.5, 0.95, 1.3, 'gold', 10, zc=7.5)
    m.ring(4.2, 2.4, 2.5, 0.95, 1.3, 'gold', 10, zc=8.5)
    m.ring(12.8, 7.6, 1.2, 0.6, 1.0, 'gold', 8, zc=7.5)
    m.ring(11.8, 2.4, 1.5, 0.5, 1.5, 'satin_pink', 8, zc=7.5)
    m.ring(4.2, 2.4, 1.5, 0.5, 1.5, 'satin_pink', 8, zc=8.5)
    m.gem(8, 11.0, 2.7, 2.6, 'gold', zc=8.0)
    heart(m, 8, 11.0, 1.5, 9.5, 'energy_rose', glow=True)
    # a spool on a loop of thread hanging from the pivot, and the bow at the handles
    m.cone(11.0, 4.6, 6.6, 1.1, 1.1, 'gold_thread', zc=9.6, steps=1)
    m.box(9.7, 6.4, 9.0, 12.3, 6.8, 10.2, 'gold').box(9.7, 4.4, 9.0, 12.3, 4.8, 10.2, 'gold')
    m.chain([(8, 10.0), (7.4, 8.0), (8.4, 6.0), (7.4, 4.0)], 'gold_thread', link=1.6, thick=0.45, zc=9.4)
    bow_knot(m, 8, 7.0, 0.8, zc=6.6, tex='satin_pink', tails=True)
    # offcuts of thread and cloth, drifting off the points
    for i, (x, y, a) in enumerate(((3.0, 27.0, 25), (13.2, 24.0, -30), (2.4, 20.5, 70), (13.8, 29.4, 55))):
        m.rbox(x, y, 8.0, 0.35, 2.2, 0.35, 'gold_thread', 'z', a)
    sparkle(m, 2.8, 31.0, 1.0)
    sparkle(m, 13.6, 27.0, 0.8)
    m.box(3.1, 22.4, 7.7, 4.6, 23.6, 8.3, 'cloth_pink')


@model('forecast_card', grip=(8, 2))
def forecast_card(m):
    # A greeting card the size of a sword. The picture on it is what is about to happen, and one corner is folded the wrong way.
    m.rod(8, -4.5, 7.5, 1.7, 'enamel_white')
    for a, b in ((-3.3, -0.2), (3.0, 6.0)):
        m.rod(8, a, b, 2.4, 'gold_thread')
    m.rod(8, 0.0, 3.0, 2.2, 'satin_pink')
    heart(m, 8, -6.2, 2.7, 8.0, 'energy_rose', glow=True)
    m.box(5.0, 7.5, 6.8, 11.0, 8.4, 9.2, 'gold')
    bow_knot(m, 8, 9.4, 1.5, zc=9.2, tex='satin_pink', knot='gold', tails=True)
    # the card: cream stock, a gold border, a lace edge and a picture panel
    m.slab(4.0, 11.6, 12.0, 28.0, 1.1, 'satin_cream')
    m.spike(8, 28, 8, 31.6, 8.0, 'satin_cream', 1.1, 5)
    m.slab(4.3, 11.9, 5.0, 28.0, 1.5, 'gold_thread').slab(11.0, 11.9, 11.7, 28.0, 1.5, 'gold_thread')
    m.slab(4.3, 11.9, 11.7, 12.6, 1.5, 'gold_thread')
    m.bar(4.3, 27.6, 8.0, 31.2, 0.7, 1.5, 'gold_thread').bar(11.7, 27.6, 8.0, 31.2, 0.7, 1.5, 'gold_thread')
    m.teeth(4.0, 12.5, 4.0, 27.5, 5, 0.9, 'lace_cream', side=1, depth=0.9)
    m.teeth(12.0, 12.5, 12.0, 27.5, 5, 0.9, 'lace_cream', side=-1, depth=0.9)
    m.slab(5.4, 13.6, 10.6, 25.4, 1.7, 'enamel_white')
    # the picture: an eye in a sunburst over three lines of handwriting
    for i in range(8):
        a = math.radians(i * 45 + 22)
        m.beam((8 + 1.9 * math.cos(a), 22.2 + 1.9 * math.sin(a), 9.0), (8 + 3.6 * math.cos(a), 22.2 + 3.6 * math.sin(a), 9.0), 0.4, 0.4, 'gold')
    m.ring(8, 22.2, 1.7, 0.5, 0.5, 'gold', 8, zc=9.0)
    m.gem(8, 22.2, 1.8, 0.5, 'crystal_blue', zc=9.0)
    m.gem(8, 22.2, 0.9, 0.7, 'energy_rose', zc=9.0, glow=True)
    for y, w in ((18.4, 4.0), (17.2, 3.2), (16.0, 3.8)):
        m.box(8 - w / 2, y, 8.8, 8 + w / 2, y + 0.3, 9.0, 'wrap_black')
    m.box(7.0, 13.9, 8.8, 9.0, 15.3, 9.0, 'enamel_red')
    heart(m, 8, 14.6, 0.9, 9.1, 'energy_rose', glow=True)
    # the dog ear
    m.spike(12.0, 24.0, 9.6, 27.0, 2.6, 'quartz', 1.4, 3)
    m.gem(10.9, 25.5, 1.5, 0.6, 'gold_thread', zc=9.0)
    sparkle(m, 2.6, 24.0, 1.0)
    sparkle(m, 13.8, 15.0, 0.9)
    note(m, 13.4, 27.0, 0.8)


# ------------------------------------------------------------------ the helmets

@model('ribbonwrap_helmet', kind='helmet')
def ribbonwrap_helmet(m):
    # A quilted bonnet with a ribbon chinstrap tied under the chin and the biggest bow it could find on top. Hearts float by the ears.
    m.box(0.5, 6.2, 0.5, 15.5, 12.2, 15.5, 'quilt_pink')
    m.cone(8, 12.0, 15.6, 7.3, 3.6, 'quilt_pink', steps=4)
    m.box(0.3, 5.8, 0.3, 15.7, 7.0, 15.7, 'satin_cream')
    m.box(1.3, 6.9, 0.2, 14.7, 7.5, 0.6, 'lace_cream')
    m.box(1.0, 6.2, -0.3, 15.0, 7.2, 0.5, 'lace_cream')
    for x in (0.2, 15.2):
        m.box(x, 1.5, 3.5, x + 0.6, 6.4, 12.5, 'satin_pink')
        m.box(x - 0.1, 5.4, 3.2, x + 0.7, 6.0, 12.8, 'gold_thread')
    # the brim over the brow and a heart brooch
    m.box(1.0, 11.4, -1.0, 15.0, 12.2, 0.6, 'satin_pink')
    m.box(1.0, 11.1, -1.2, 15.0, 11.5, 0.2, 'gold_thread')
    heart(m, 8, 10.0, 2.6, 0.2, 'gold')
    heart(m, 8, 10.0, 1.5, -0.2, 'energy_rose', glow=True)
    # nape curtain and the chinstrap bow under the chin
    m.box(1.0, 1.2, 14.6, 15.0, 7.0, 15.8, 'quilt_pink')
    m.box(2.0, 2.6, 15.7, 14.0, 3.0, 16.0, 'gold_thread')
    m.box(0.4, 1.0, 1.0, 1.0, 1.6, 14.0, 'satin_pink').box(15.0, 1.0, 1.0, 15.6, 1.6, 14.0, 'satin_pink')
    bow_knot(m, 8, 1.2, 1.05, zc=0.0, tex='satin_pink', knot='gold', tails=True)
    m.box(2.4, 1.0, 0.0, 13.6, 1.6, 0.5, 'satin_pink')
    # the crown bow, three loops and gold thread
    bow_knot(m, 8, 15.4, 1.45, ang=0, zc=8.0, tex='satin_pink', knot='gold', tails=True, extra=True)
    # ribbons trailing down the back and floating hearts
    for k, x in enumerate((4.8, 8.0, 11.2)):
        m.ribbon([(x, 10.6), (x + (k - 1) * 0.6, 6.0), (x + (k - 1) * 1.2, 1.0)], 1.5, 1.0, 0.6, 'satin_pink' if k != 1 else 'satin_cream', samples=2, zc=16.4)
    heart(m, -1.4, 10.2, 2.0, 5.0, 'energy_rose', glow=True)
    heart(m, 17.4, 11.8, 1.6, 5.0, 'energy_rose', glow=True)
    heart(m, 17.8, 6.4, 1.1, 5.0, 'energy_rose', glow=True)
    sparkle(m, 14.4, 19.8, 1.0, zc=8.0)
    sparkle(m, 1.6, 18.6, 0.8, zc=8.0)


@model('postmark_helmet', kind='helmet')
def postmark_helmet(m):
    # A delivery cap: cream crown, gold braid, an envelope flap for a peak and a wax seal where the badge goes. A letter is
    # tucked in the band and it is addressed to the wearer.
    m.box(0.5, 6.4, 0.5, 15.5, 12.0, 15.5, 'satin_cream')
    m.cone(8, 11.8, 15.4, 7.5, 5.0, 'satin_cream', steps=4)
    m.box(0.2, 5.6, 0.2, 15.8, 7.4, 15.8, 'quilt_pink')
    m.box(0.1, 7.2, 0.1, 15.9, 7.9, 15.9, 'gold_thread')
    m.box(0.1, 5.4, 0.1, 15.9, 6.0, 15.9, 'gold_thread')
    m.box(7.2, 15.2, 7.2, 8.8, 16.4, 8.8, 'gold')
    # the peak: an envelope flap folded over, with a lace edge
    m.box(2.0, 6.6, -3.0, 14.0, 7.0, 0.6, 'enamel_white')
    m.box(2.0, 6.0, -3.0, 14.0, 6.6, -2.4, 'gold_thread')
    m.spike(8, 6.6, 8, 5.2, 12.0, 'enamel_white', 3.2, 3, zc=-1.4)
    m.box(1.6, 6.7, -3.0, 2.2, 7.3, 0.4, 'lace_cream').box(13.8, 6.7, -3.0, 14.4, 7.3, 0.4, 'lace_cream')
    # a stamp for a badge, with perforated edges, and a wax seal
    m.box(5.4, 8.0, -0.3, 10.6, 11.6, 0.4, 'enamel_white')
    for i in range(6):
        m.box(5.4 + i * 0.9, 11.6, -0.3, 5.9 + i * 0.9, 11.9, 0.4, 'enamel_white')
        m.box(5.4 + i * 0.9, 7.7, -0.3, 5.9 + i * 0.9, 8.0, 0.4, 'enamel_white')
    m.box(6.1, 8.6, -0.5, 9.9, 11.0, 0.0, 'gift_paper')
    heart(m, 8, 9.8, 1.9, -0.6, 'energy_rose', glow=True)
    m.gem(8, 5.4, 2.7, 0.7, 'enamel_red', zc=-1.0)
    m.gem(8, 5.4, 1.4, 0.4, 'gold', zc=-1.4)
    # earflaps, a tied-on parcel string and a letter in the band
    for x in (-0.6, 15.6):
        m.box(x, 1.8, 3.0, x + 1.0, 6.0, 13.0, 'satin_cream')
        m.box(x - 0.1, 1.4, 3.0, x + 1.1, 2.2, 13.0, 'gold_thread')
    m.box(1.0, 2.0, 14.6, 15.0, 6.6, 15.8, 'satin_cream').box(1.0, 5.6, 14.6, 15.0, 6.2, 15.9, 'gold_thread')
    m.slab(10.4, 6.6, 14.8, 10.4, 1.0, 'enamel_white')
    m.rbox(13.0, 9.4, 1.0, 4.4, 3.2, 0.6, 'enamel_white', 'z', -12)
    m.rbox(13.0, 10.2, 1.4, 4.2, 1.2, 0.2, 'lace_cream', 'z', -12)
    m.gem(13.0, 8.9, 1.2, 0.5, 'enamel_red', zc=1.5)
    m.chain([(1.0, 6.4), (0.4, 3.4), (1.6, 0.8)], 'gold_thread', link=1.6, thick=0.5, zc=2.0)
    bow_knot(m, 1.6, 3.2, 0.7, ang=-20, zc=1.0, tex='satin_pink', tails=True)
    # a halo of tiny postmarks: a ring of stars over the crown
    m.ring(8, 18.4, 5.4, 0.5, 0.5, 'gold_thread', 14, zc=8.0, plane='xz')
    for a in range(0, 360, 60):
        x, z = 8 + 5.4 * math.cos(math.radians(a)), 8 + 5.4 * math.sin(math.radians(a))
        m.gem(x, 18.4, 1.3, 1.0, 'energy_rose', zc=z, glow=True)
    heart(m, 8, 20.6, 1.6, 8.0, 'energy_rose', glow=True)
    sparkle(m, 15.0, 17.0, 0.9)
    sparkle(m, 1.2, 15.2, 0.8)


# ------------------------------------------------------------------ the armour icons and the small things

icons('ribbonwrap', pieces=('chestplate', 'leggings', 'boots'), main='satin_pink', trim='gold_thread', dark='quilt_pink', accent='lace_cream', lit='energy_rose',
      arms='sleeves', front='sash', legs='kilt', boots='shoes')
icons('postmark', pieces=('chestplate', 'leggings', 'boots'), main='satin_cream', trim='gold_thread', dark='quilt_pink', accent='enamel_white', lit='energy_rose',
      arms='short', front='buttons', legs='full', boots='boots')

charm('kind_note', 'lace_cream', 'gold_thread', accent='satin_pink', glow='energy_rose', style='tag')
charm('held_button', 'porcelain_rose', 'gold', accent='gold_thread', glow='energy_rose', style='disc')
plate('satin_ribbon', 'satin_pink', trim='gold_thread', accent='sheen_ribbon', style='sheet')
orb('gold_thread', 'gold_thread', trim='gold', glow='glitter_foil', size=8, style='plain')
plate('tissue_wrap', 'lace_cream', trim='satin_cream', accent='satin_pink', style='scrap')
charm('wax_seal', 'enamel_red', 'gold', accent='enamel_pink', style='disc')
