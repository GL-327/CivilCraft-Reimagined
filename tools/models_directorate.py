"""The top floor of the capital: black lacquer, deep green felt, gold leaf and red wax. Office objects built like weapons and
weapons built like office objects. Held things stand upright with the middle at x 8, z 8. Helmets face north (z 0)."""

import math

from models import *  # noqa: F401,F403

MINE = {'presiding_gavel', 'rejection_stamp', 'signing_pen', 'receivers_ledger', 'standing_order', 'letter_opener',
        'signatory_helmet', 'doorguard_helmet'}


def seal(m, cx, cy, zc, r=1.4, axis='z', lit=True):
    """A red wax seal in a gold bezel: a lit ruby on a ring."""
    m.ring(cx, cy, r + 0.5, 0.55, 0.9, 'gold', 8, zc=zc, plane='xy' if axis == 'z' else 'yz')
    m.gem(cx, cy, r * 1.5, 0.8, 'crystal_ruby', zc=zc, axis=axis, glow=lit)


def bands(m, ys, cx=8.0, width=2.6, tex='gold', depth=None):
    for y in ys:
        m.rod(cx, y, y + 0.7, width, tex, depth=depth)


# ------------------------------------------------------------------ the weapons

@model('presiding_gavel', grip=(8, 0))
def presiding_gavel(m):
    # A judge's mallet made for a bench the size of a hall: a lacquered drum with gold end caps and a seal on the face, a crown of
    # points on top, a gold halo behind it and a green baize ribbon off the pommel.
    haft(m, -7, 16, 1.8, 'enamel_black', 'cloth_green', [(-5, 1.5)], cap='gold', bands=(3.2, 9, 14.6), band='gold')
    m.gem(8, -8.6, 3.0, 2.4, 'gold')
    m.gem(8, -8.6, 1.6, 2.7, 'crystal_ruby', glow=True)
    # the drum
    m.box(3.2, 17.2, 5.0, 12.8, 24.8, 11.0, 'enamel_black')
    m.box(3.6, 24.8, 5.4, 12.4, 25.6, 10.6, 'enamel_black').box(3.6, 16.4, 5.4, 12.4, 17.2, 10.6, 'enamel_black')
    m.box(3.6, 17.6, 4.5, 12.4, 24.4, 5.0, 'enamel_black').box(3.6, 17.6, 11.0, 12.4, 24.4, 11.5, 'enamel_black')
    for x in (4.4, 10.4):
        m.box(x, 16.8, 4.3, x + 1.2, 25.2, 11.7, 'gold')
    m.box(7.5, 17.2, 4.4, 8.5, 24.8, 4.5, 'dark_iron')
    for s, x in ((-1, 0.8), (1, 12.8)):
        m.box(x + 0.8 * (1 if s < 0 else 0), 17.4, 5.2, x + 2.4 - 0.8 * (1 if s > 0 else 0), 24.6, 10.8, 'gold')
        m.box(x - 0.4 * (1 if s < 0 else -1), 18.6, 5.8, x + 0.4 + 1.2 * (1 if s > 0 else 0), 23.4, 10.2, 'riveted_brass')
        m.gem(x + (0.2 if s < 0 else 2.2), 21, 3.2, 0.6, 'crystal_ruby', axis='x', glow=True)
    seal(m, 8, 21, 4.3, 1.5)
    seal(m, 8, 21, 11.7, 1.5)
    # a crown of points along the top and a tall bar of lacquer under the drum like a block
    m.teeth(3.8, 25.6, 12.2, 25.6, 4, 2.8, 'gold', side=1, depth=1.6)
    m.box(5.6, 15.4, 6.6, 10.4, 16.4, 9.4, 'gold')
    # the halo: a ring of leaf and four points of light
    m.ring(8, 21, 9.0, 0.7, 0.6, 'gold', 14, zc=3.4)
    for a in (45, 135, 225, 315):
        x, y = 8 + 9.0 * math.cos(math.radians(a)), 21 + 9.0 * math.sin(math.radians(a))
        m.gem(x, y, 1.5, 0.8, 'energy_amber', zc=3.4, glow=True)
    # a chain with a seal hanging off each end of the drum, and a baize ribbon from the pommel
    for x, s in ((0.2, -1), (15.8, 1)):
        m.path([(x, 17.2), (x + s * 0.4, 13.4), (x + s * 0.2, 10.4)], 0.6, 0.6, 'gold')
        seal(m, x + s * 0.2, 8.6, 8.0, 1.0)
    m.ribbon([(8, -9), (9.6, -10.6), (8.4, -12), (10.4, -13.4)], 2.4, 1.2, 0.8, 'cloth_green', edge='gold', edge_width=0.4)


@model('rejection_stamp', grip=(8, 0))
def rejection_stamp(m):
    # A desk stamp the size of a short sword: a turned lacquer knob for a grip, a gold stem and a heavy slab of a head with the word
    # cut in it, set on a pad of red wax. The head is a blade turned flat.
    m.cone(8, -6, 4, 1.4, 2.0, 'enamel_black', steps=4)
    bands(m, (-1, 2.6), 8, 4.4, 'gold')
    m.gem(8, -7.3, 2.8, 2.6, 'gold')
    m.gem(8, -7.3, 1.4, 2.9, 'crystal_ruby', glow=True)
    m.rod(8, 4, 12, 1.6, 'gold')
    for y in (6, 9.5):
        m.rod(8, y, y + 0.7, 2.6, 'riveted_brass')
    # the head: a broad flat plate with a stepped base and a pointed top, front engraved with a cross
    m.box(3.0, 12.0, 5.2, 13.0, 14.4, 10.8, 'enamel_black')
    m.box(2.2, 14.4, 4.6, 13.8, 16.2, 11.4, 'gold')
    m.box(3.4, 16.2, 5.0, 12.6, 25.6, 11.0, 'enamel_black')
    m.box(4.4, 25.6, 5.6, 11.6, 27.4, 10.4, 'enamel_black')
    m.box(6.0, 27.4, 6.4, 10.0, 29.0, 9.6, 'enamel_black')
    m.spike(8, 29, 8, 31, 3.0, 'gold', 2.4, 3)
    m.box(3.0, 16.2, 4.7, 13.0, 17.0, 11.3, 'gold').box(3.0, 24.8, 4.7, 13.0, 25.6, 11.3, 'gold')
    for s in (-1, 1):
        m.box(8 + s * 4.6 - 0.4, 17, 4.6, 8 + s * 4.6 + 0.4, 25, 11.4, 'gold')
    # the cross on the face: two lit red bars
    m.bar(5.2, 18.4, 10.8, 23.6, 1.3, 0.5, 'energy_red', zc=11.3, glow=True)
    m.bar(10.8, 18.4, 5.2, 23.6, 1.3, 0.5, 'energy_red', zc=11.3, glow=True)
    m.ring(8, 21, 3.7, 0.5, 0.5, 'gold', 12, zc=11.25)
    for y in (17.6, 24.4):
        m.box(4.2, y, 11.0, 11.8, y + 0.35, 11.3, 'rune_gold')
    # the working face below: a slab of red wax with a stamped rim and a glint of gold
    m.box(3.4, 10.2, 5.4, 12.6, 12.0, 10.6, 'crystal_ruby')
    m.box(3.0, 9.6, 5.0, 13.0, 10.2, 11.0, 'gold')
    m.teeth(3.2, 9.6, 12.8, 9.6, 6, 1.8, 'crystal_ruby', side=-1, depth=4.4)
    # brass hinge arms to either side, like a stamp rack, ending in small pins
    for s in (-1, 1):
        m.path([(8 + s * 1.4, 7.6), (8 + s * 4.2, 9.6), (8 + s * 4.6, 12.6)], 0.9, 0.9, 'brass')
        m.gem(8 + s * 4.7, 13.4, 1.4, 1.0, 'gold')


@model('signing_pen', grip=(8, 0))
def signing_pen(m):
    # A fountain pen drawn as a rapier: marbled green and black barrel, a clip, a flat gold guard and a nib for the blade with the
    # breather hole lit. Ink spirals off the point in a line that was meant to be a signature.
    m.rod(8, -6, 8, 2.0, 'enamel_black')
    for a, b in ((-5.4, -0.6), (3.4, 7.4)):
        m.rod(8, a, b, 2.4, 'cloth_green')
    bands(m, (-6.4, -0.6, 3.0, 7.4), 8, 2.9, 'gold')
    m.rod(8, -8.0, -6.4, 3.2, 'gold')
    m.gem(8, -9.2, 3.0, 2.8, 'gold')
    m.gem(8, -9.2, 1.5, 3.0, 'crystal_ruby', glow=True)
    # the clip, long and gold with a ball end
    m.box(9.6, -4.2, 7.4, 10.2, 7.6, 8.6, 'gold')
    m.gem(9.9, 8.4, 1.5, 1.2, 'gold')
    # the section narrows to the nib, a flat guard where a crossguard goes, and the guard stones
    m.cone(8, 8, 13.4, 1.4, 0.6, 'enamel_black', steps=4)
    m.ring(8, 9.6, 3.8, 0.8, 0.8, 'gold', 12, zc=8, plane='xz')
    for a in (0, 90, 180, 270):
        m.gem(8 + 3.8 * math.cos(math.radians(a)), 9.6, 1.1, 1.1, 'energy_blue', zc=8 + 3.8 * math.sin(math.radians(a)), glow=True)
    # the nib: shoulders, a long taper and a point, split down the middle
    m.blade(13.4, 29, 5.6, 0.7, 1.2, 'gold', steps=9, edge='brass')
    m.spike(8, 29, 8, 31, 1.4, 'gold', 0.9, 3)
    m.slab(7.75, 15.8, 8.25, 29.4, 1.5, 'obsidian')
    m.gem(8, 16.6, 2.0, 1.7, 'energy_blue', glow=True)
    for y in (19.5, 22.4, 25.0):
        m.box(5.6 + (y - 19.5) * 0.13, y, 8.62, 7.3, y + 0.3, 8.7, 'dark_iron')
        m.box(8.7, y, 8.62, 10.4 - (y - 19.5) * 0.13, y + 0.3, 8.7, 'dark_iron')
    # flourishes curl off the shoulders like pen work
    for s in (-1, 1):
        m.arc(8 + s * 4.6, 15.6, 2.0, 100 if s > 0 else -280, 360 if s > 0 else -10, 0.7, 1.0, 'gold', 8)
    # the ink line: a lit loop behind the blade, ending in a drop at the tip
    m.ribbon([(3.0, 7.0), (1.2, 12.0), (3.4, 16.0), (6.0, 14.2), (5.0, 19.0), (6.6, 25.0)], 0.9, 0.35, 0.6, 'energy_blue', glow=True, zc=6.6)
    m.gem(6.6, 25.6, 1.6, 0.7, 'energy_blue', zc=6.6, glow=True)


@model('letter_opener', grip=(8, 0))
def letter_opener(m):
    # A ceremonial letter opener, sharpened. The guard is the flap of an envelope closed with wax, the blade is long and a little
    # curved and a gold-edged envelope hangs in the air beside it, still sealed.
    m.rod(8, -5, 8, 1.8, 'enamel_black')
    for a, b in ((-4, -1.6), (1.4, 4.0), (5.6, 7.0)):
        m.rod(8, a, b, 2.3, 'cloth_green')
    bands(m, (-1.6, 4.0, 7.0), 8, 2.8, 'gold')
    m.cone(8, -8, -5, 1.0, 2.0, 'gold', steps=3)
    m.gem(8, -9.2, 2.6, 2.6, 'gold')
    m.gem(8, -9.2, 1.3, 2.9, 'crystal_ruby', glow=True)
    # the tassel on a cord from the pommel
    m.chain([(8, -9.5), (6.2, -11.4), (7.0, -13.2)], 'crystal_ruby', link=1.6, thick=0.45)
    m.box(6.4, -15.6, 7.4, 7.8, -13.0, 8.6, 'crystal_ruby')
    # the guard: an envelope flap, two beams meeting at a seal, with a flat bar over it
    m.beam((3.0, 12.4, 8), (8, 8.2, 8), 1.1, 1.8, 'gold')
    m.beam((13.0, 12.4, 8), (8, 8.2, 8), 1.1, 1.8, 'gold')
    m.box(3.4, 12.4, 6.6, 12.6, 13.4, 9.4, 'gold')
    m.box(6.8, 7.0, 6.9, 9.2, 9.0, 9.1, 'enamel_black')
    seal(m, 8, 9.2, 9.2, 1.1)
    # the blade, a long leaf with a thin lit slit and a ruled edge
    m.ribbon([(8, 13.4), (8.2, 19), (8.8, 25), (10.2, 30)], 3.8, 0.6, 1.0, 'silver', edge='steel', edge_width=0.8)
    m.slab(7.7, 14.6, 8.4, 26.4, 1.4, 'damascus')
    m.ribbon([(8, 14.6), (8.2, 19), (8.7, 25)], 0.55, 0.3, 1.5, 'energy_white', glow=True)
    for y in (17.2, 19.4, 21.6, 23.8):
        m.box(6.5, y, 8.45, 7.5, y + 0.25, 8.55, 'dark_iron')
    # the sealed envelope floating beside it, tilted
    m.rbox(13.2, 19.0, 8.0, 5.4, 3.6, 0.8, 'quartz', 'z', 18)
    m.beam((10.9, 19.8, 8.5), (13.2, 18.0, 8.5), 0.45, 0.4, 'gold')
    m.beam((15.5, 20.8, 8.5), (13.2, 18.0, 8.5), 0.45, 0.4, 'gold')
    m.gem(13.2, 18.0, 1.2, 0.5, 'crystal_ruby', zc=8.55, glow=True)
    m.rbox(13.2, 19.0, 7.55, 5.7, 3.9, 0.3, 'gold', 'z', 18)


@model('receivers_ledger', kind='bow', grip=(3.2, 8), scale=0.66)
def receivers_ledger(m):
    # A bow made of an accounts ledger. The limbs are stacks of ruled pages between lacquered covers, the riser is the spine with a gold
    # clasp and a red ribbon, and the string is a line of green baize cord.
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (8.9, 24.6)]
    lower = [(x, 16 - y) for x, y in upper]
    for limb in (upper, lower):
        m.path(limb, 2.0, 1.6, 'enamel_black', taper=0.55)
        m.path([(x - 0.35, y) for x, y in limb], 1.1, 2.0, 'quartz', taper=0.55, zc=8.0)
        m.path([(x + 0.8, y) for x, y in limb], 0.5, 2.2, 'gold', taper=0.6)
        m.path([(x - 0.9, y) for x, y in limb], 0.4, 1.9, 'cloth_green', taper=0.6)
    # the spine: a thick book with a green cloth cover, gold corners and a clasp
    m.slab(1.4, 3.8, 5.0, 12.2, 3.8, 'cloth_green')
    m.slab(0.9, 3.4, 1.7, 12.6, 4.2, 'gold')
    m.slab(4.6, 3.6, 5.6, 12.4, 3.9, 'enamel_black')
    for y in (3.4, 11.8):
        m.slab(0.9, y, 5.6, y + 0.8, 4.4, 'gold')
    for y in (5.4, 7.0, 8.6, 10.2):
        m.slab(1.0, y, 1.6, y + 0.3, 4.4, 'riveted_brass')
    m.slab(2.4, 5.2, 4.2, 10.8, 4.2, 'enamel_black', zc=8.0)
    m.slab(2.6, 6.0, 3.9, 10.0, 4.5, 'quartz')
    seal(m, 3.3, 8, 10.2, 1.4)
    m.slab(2.5, 5.9, 4.1, 6.1, 4.6, 'dark_iron').slab(2.5, 9.9, 4.1, 10.1, 4.6, 'dark_iron')
    # arrow rest: a brass pen; bookmark ribbon hanging from the lower end
    m.box(5.0, 7.6, 6.9, 7.2, 8.6, 9.1, 'brass')
    m.ribbon([(2.6, 3.6), (2.0, 0.6), (3.4, -2.0), (2.6, -4.4)], 1.5, 0.9, 0.5, 'crystal_ruby', zc=10.3)
    for y in (24.4, -8.4):
        m.gem(9.0, y, 1.5, 1.6, 'crystal_ruby', glow=True)
    # the string: a baize cord with a gold serving at the nock
    m.slab(8.75, -8.4, 9.05, 24.4, 0.4, 'cloth_green')
    m.slab(8.55, 6.8, 9.25, 9.2, 0.7, 'gold')


@model('standing_order', grip=(8, 0))
def standing_order(m):
    # A standard carried before the door: a lacquered pole under a rolled decree tied in green with a seal, and over it a gold hand
    # held up flat before a red octagon. Everything it points at stays where it is.
    haft(m, -8, 12, 1.8, 'enamel_black', 'cloth_green', [(-6, 0)], cap='gold', bands=(3.4, 8.6), band='gold')
    m.gem(8, -9.6, 3.0, 2.4, 'gold')
    m.gem(8, -9.6, 1.5, 2.7, 'crystal_ruby', glow=True)
    # the rolled decree, a tied scroll across the pole
    m.box(2.6, 12.4, 6.7, 13.4, 15.2, 9.3, 'quartz')
    for x in (2.2, 13.8):
        m.ring(x, 13.8, 1.7, 0.6, 0.7, 'gold', 8, zc=8, plane='yz')
        m.box(x - 0.5, 12.6, 6.8, x + 0.5, 15.0, 9.2, 'cloth_white')
    m.box(6.6, 12.0, 6.4, 9.4, 15.6, 9.6, 'cloth_green')
    m.box(5.8, 12.2, 9.0, 6.6, 15.4, 9.5, 'crystal_ruby')
    seal(m, 8, 13.8, 9.6, 1.1)
    m.ribbon([(8, 12), (6.4, 10.4), (7.4, 8.0), (6.0, 6.0)], 1.0, 0.7, 0.5, 'cloth_green', zc=9.5)
    # a wrist cuff of black lacquer and gold under the hand
    m.cone(8, 15.6, 18.0, 1.7, 2.7, 'enamel_black', steps=3)
    m.rod(8, 17.8, 18.6, 6.4, 'gold', depth=2.8)
    # the stop sign behind it: a red octagon edged in gold
    m.ring(8, 23.2, 7.6, 1.4, 1.0, 'enamel_red', 8, zc=6.6)
    m.ring(8, 23.2, 6.1, 0.5, 0.5, 'gold', 8, zc=6.9)
    m.ring(8, 23.2, 8.4, 0.4, 0.6, 'gold', 8, zc=6.5)
    # the hand: palm, four fingers and a thumb
    m.box(5.0, 18.6, 7.0, 11.0, 23.0, 9.0, 'gold')
    for x, top in ((5.0, 28.2), (6.6, 30.0), (8.2, 29.6), (9.8, 27.6)):
        m.box(x, 23.0, 7.3, x + 1.2, top, 8.9, 'gold')
        m.box(x + 0.1, top - 0.2, 7.4, x + 1.1, top + 0.4, 8.8, 'brass')
    m.rbox(11.8, 21.0, 8.0, 1.3, 4.0, 1.6, 'gold', 'z', -55)
    m.box(5.3, 18.9, 9.0, 10.7, 22.7, 9.3, 'brass')
    m.gem(8, 20.8, 3.0, 0.8, 'crystal_ruby', zc=9.5, glow=True)
    for y in (21.6, 25.4):
        m.box(5.4, y, 9.1, 10.8, y + 0.28, 9.35, 'dark_iron')
    # lit marks on the octagon points
    for k in range(8):
        a = math.radians(22.5 + k * 45)
        m.gem(8 + 7.6 * math.cos(a), 23.2 + 7.6 * math.sin(a), 1.0, 0.8, 'energy_amber', zc=6.7, glow=True)


# ------------------------------------------------------------------ the helmets

@model('signatory_helmet', kind='helmet')
def signatory_helmet(m):
    # The crown of the one who signed: a deep green velvet cap in a gold brow band, an imperial arch of gold over a ruby, a crown of
    # pen-nib points round the rim, a long green quill and a monocle on a chain.
    m.box(0.5, 9, 0.5, 15.5, 12.2, 15.5, 'enamel_green')
    m.cone(8, 12.2, 15.0, 7.3, 4.2, 'enamel_green', steps=3)
    m.box(0.2, 8.4, 0.2, 15.8, 9.6, 15.8, 'gold')
    m.box(1.4, 9.6, 0.1, 14.6, 10.1, 0.5, 'rune_gold')
    m.box(0.3, 12.0, 0.3, 15.7, 12.7, 15.7, 'gold')
    # nib points round the rim, tall at the corners and short between
    for x, z, h in ((1.6, 1.6, 5.4), (8, 0.9, 3.6), (14.4, 1.6, 5.4), (15.1, 8, 3.6), (14.4, 14.4, 5.4), (8, 15.1, 3.6), (1.6, 14.4, 5.4), (0.9, 8, 3.6)):
        m.cone(x, 12.7, 12.7 + h, 1.15, 0.2, 'gold', zc=z, steps=3, facets=4)
        if h > 4:
            m.gem(x, 12.7 + h * 0.45, 0.9, 1.0, 'crystal_ruby', zc=z, glow=True)
    # the arches meet over the middle
    m.arc(8, 12.7, 6.6, 0, 180, 1.0, 1.1, 'gold', 7, zc=8, plane='xy')
    m.arc(8, 12.7, 6.6, 0, 180, 1.0, 1.1, 'gold', 7, zc=8, plane='yz')
    m.ring(8, 19.4, 1.5, 0.6, 0.6, 'gold', 8, zc=8, plane='xz')
    m.gem(8, 18.9, 2.4, 2.4, 'crystal_ruby', glow=True)
    m.cone(8, 19.4, 22.4, 0.9, 0.15, 'gold', steps=3, facets=4)
    m.gem(8, 10.9, 2.8, 0.8, 'crystal_ruby', zc=0.5, glow=True)
    m.ring(8, 10.9, 2.0, 0.6, 0.8, 'gold', 8, zc=0.5)
    # cheek plates with a gold edge, and a collar of baize behind
    for s, x in ((-1, 0.0), (1, 15.2)):
        m.box(x, 4.4, 2.6, x + 0.8, 8.4, 13.4, 'enamel_green')
        m.box(x - 0.1 + (0.0 if s < 0 else 0.8), 4.2, 2.4, x + 0.1 + (0.0 if s < 0 else 0.8), 4.7, 13.6, 'gold')
        m.gem(x + (0.2 if s < 0 else 0.6), 6.4, 1.8, 0.9, 'gold', zc=8, axis='x')
    m.box(1.0, 0.8, 13.0, 15.0, 5.2, 15.8, 'cloth_green')
    m.box(0.8, 4.6, 12.8, 15.2, 5.4, 16.0, 'gold')
    m.box(1.5, 5.4, 14.6, 14.5, 9.0, 15.4, 'enamel_green')
    # the monocle on its chain
    m.ring(11.4, 6.8, 1.9, 0.6, 0.7, 'gold', 10, zc=0.3)
    m.gem(11.4, 6.8, 2.6, 0.25, 'glass_blue', zc=0.25)
    m.path([(12.8, 5.2), (14.4, 3.0), (13.2, 0.8)], 0.5, 0.5, 'gold', zc=0.3)
    m.gem(13.0, 0.4, 1.4, 0.7, 'crystal_ruby', zc=0.3, glow=True)
    # a long green quill swept back off the crown
    m.ribbon([(5.4, 15.6), (3.6, 20.5), (4.4, 25.6), (7.4, 29.6)], 3.0, 0.8, 0.9, 'cloth_green', edge='gold', edge_width=0.5, zc=8.0, samples=2)
    m.ribbon([(5.4, 15.6), (3.6, 20.5), (4.4, 25.6)], 0.45, 0.3, 1.1, 'gold', zc=8.0, samples=2)


@model('doorguard_helmet', kind='helmet')
def doorguard_helmet(m):
    # What stood outside the door: a closed black lacquer helm with a lit red visor slit, gold chevrons down the faceplate, a long
    # green horsehair crest and plume, swept gold wings on the temples and a gold finial.
    m.box(0.6, 2.6, 0.6, 15.4, 11.6, 15.4, 'enamel_black')
    m.cone(8, 11.6, 15.4, 7.5, 4.4, 'enamel_black', steps=4)
    m.box(0.2, 11.0, 0.2, 15.8, 11.9, 15.8, 'gold')
    m.box(0.2, 2.2, 0.2, 15.8, 3.0, 15.8, 'gold')
    # the faceplate: a visor slit with a red light behind it, a gold nasal ridge and chevrons below
    m.box(1.4, 2.8, -0.4, 14.6, 9.4, 0.6, 'enamel_black')
    m.box(2.0, 6.0, -0.8, 14.0, 8.2, 0.3, 'obsidian')
    m.box(2.8, 6.7, -0.9, 13.2, 7.5, -0.1, 'energy_red', glow=True)
    m.box(7.2, 2.8, -1.2, 8.8, 9.4, -0.3, 'gold')
    for dy in (0.0, -1.8):
        m.beam((1.8, 5.6 + dy, -0.7), (7.2, 3.6 + dy, -0.7), 1.0, 0.5, 'gold')
        m.beam((14.2, 5.6 + dy, -0.7), (8.8, 3.6 + dy, -0.7), 1.0, 0.5, 'gold')
    m.box(1.0, 9.4, -0.4, 15.0, 10.4, 0.7, 'gold')
    m.gem(8, 12.4, 2.8, 0.8, 'crystal_ruby', zc=0.2, glow=True)
    m.ring(8, 12.4, 2.1, 0.6, 0.9, 'gold', 8, zc=0.2)
    # a tall crest along the top and a plume that falls down the back
    for i in range(10):
        z = 1.8 + i * 1.3
        h = 1.6 + 3.4 * math.sin(math.pi * (i + 0.5) / 10)
        m.box(7.1, 15.0, z, 8.9, 15.0 + h, z + 1.4, 'cloth_green')
    m.box(7.5, 14.8, 1.4, 8.5, 15.8, 14.8, 'gold')
    m.beam((8, 18.0, 13.0), (8, 9.0, 17.8), 3.0, 1.8, 'cloth_green', plane='yz')
    m.beam((8, 17.0, 14.8), (8, 3.4, 18.0), 2.4, 1.4, 'cloth_green', plane='yz')
    m.beam((8, 9.0, 17.8), (8, 3.4, 18.0), 2.6, 1.6, 'gold', plane='yz')
    # swept gold wings standing off the temples
    for s, x in ((-1, -0.9), (1, 16.9)):
        for k, (y0, z0, y1, z1) in enumerate(((9.6, 2.0, 15.6, 12.0), (7.6, 2.4, 12.8, 12.8), (5.8, 2.8, 9.8, 13.4))):
            m.beam((x, y0, z0), (x, y1, z1), 1.5 - 0.15 * k, 0.8, 'gold', plane='yz')
            m.beam((x + 0.3 * s, y0, z0 + 0.5), (x + 0.3 * s, y1 - 0.6, z1 - 0.3), 0.45, 0.9, 'brass', plane='yz')
        m.box(x - 0.2 + (0.0 if s < 0 else -0.2), 3.4, 2.0, x + 1.2 + (0.0 if s < 0 else 0.0), 9.4, 13.0, 'enamel_black')
        m.gem(x + (-0.1 if s < 0 else 1.1), 6.2, 1.8, 0.8, 'crystal_ruby', zc=7.5, axis='x', glow=True)
    # the gorget at the neck and a spike at the front of the crest
    m.box(0.6, 0.6, 0.6, 15.4, 2.8, 15.4, 'enamel_black')
    m.box(0.4, 1.8, 0.4, 15.6, 2.4, 15.6, 'gold')
    m.spike(8, 17.2, 8, 22.2, 1.8, 'gold', 1.4, 4)


# ------------------------------------------------------------------ the armour icons, the relics and the parts

icons('signatory', pieces=('chestplate', 'leggings', 'boots'), main='enamel_green', trim='gold', dark='enamel_black', accent='crystal_ruby', lit='energy_amber',
      arms='sleeves', front='sash', legs='full', boots='shoes')
icons('doorguard', pieces=('chestplate', 'leggings', 'boots'), main='enamel_black', trim='gold', dark='cloth_green', accent='crystal_ruby', lit='energy_red',
      arms='pads', front='plate', legs='full', boots='tall')

charm('red_tape_spool', 'crystal_ruby', 'gold', accent='cloth_white', style='disc')
charm('notary_ring', 'gold', 'brass', accent='crystal_ruby', glow='energy_amber', style='knot')
plate('black_lacquer', 'enamel_black', trim='gold', accent='rune_gold', style='sheet')
plate('green_baize', 'cloth_green', trim='gold', accent='enamel_green', style='sheet')
plate('red_wax', 'crystal_ruby', trim='enamel_red', accent='gold', style='disc')
shard('gilt_nib', 'gold', trim='brass', glow='energy_amber', count=2, style='splinter')
plate('letterhead', 'quartz', trim='gold', accent='crystal_ruby', style='sheet')

MINE |= {'signatory_chestplate', 'signatory_leggings', 'signatory_boots', 'doorguard_chestplate', 'doorguard_leggings', 'doorguard_boots',
         'red_tape_spool', 'notary_ring', 'black_lacquer', 'green_baize', 'red_wax', 'gilt_nib', 'letterhead'}
