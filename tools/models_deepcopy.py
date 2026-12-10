"""Deep copy gear: things from copies close to the 124th, where the scan barely holds.

A bad scan repeats pieces, loses faces, takes a colour from the wrong object and puts a thing a hand away from its own echo.
Every piece here uses at least one of those: a second blade in glass one hand over, a limb that jumps sideways between two
rows, a slab that is simply missing with scan lines drawn across the gap.

Held things stand upright: X runs across the flat, Y from pommel to tip, Z through the item.
"""

import math

from models import *  # noqa: F401,F403


def chips(m, spots, tex='energy_white', size=0.9):
    """Pieces of the scan that did not land where they belong."""
    for x, y, z in spots:
        m.gem(x, y, size, size, tex, zc=z, glow=True)


def scanlines(m, x0, x1, y0, y1, gap, zc, tex='energy_blue', depth=0.5, jitter=0.0):
    """Thin lit bars across a space that has no matter in it. jitter shifts every other bar sideways."""
    y, n = y0, 0
    while y < y1:
        shift = jitter if n % 2 else 0.0
        m.slab(x0 + shift, y, x1 + shift, y + 0.35, depth, tex, zc=zc, glow=True)
        y += gap
        n += 1


# ---------------------------------------------------------------------------------------------------- weapons

@model('doubled_edge', grip=(8, 1))
def doubled_edge(m):
    haft(m, -5, 5, 1.8, 'dark_iron', 'wrap_black', [(-3.5, -1), (1.2, 3.8)], cap='silver', bands=(0.2,), band='silver')
    m.gem(8, -7.4, 2.6, 2.2, 'obsidian').gem(8, -7.4, 1.2, 2.5, 'energy_magenta', glow=True)
    # Guard: a plate, a lip, two raked wings and a lit stone, all of it drawn twice a hand apart.
    m.slab(4.4, 5, 11.6, 6.8, 2.8, 'blued_steel').slab(5.4, 6.8, 10.6, 7.6, 2.2, 'silver')
    m.bar(4.6, 5.9, 1.4, 8.8, 1.3, 2.2, 'steel').bar(11.4, 5.9, 14.6, 8.8, 1.3, 2.2, 'steel')
    m.bar(4.6, 5.3, 1.8, 7.6, 0.8, 1.2, 'energy_blue', zc=9.8, glow=True).bar(11.4, 5.3, 14.2, 7.6, 0.8, 1.2, 'energy_magenta', zc=6.2, glow=True)
    m.gem(8, 6, 1.5, 3.2, 'energy_blue', glow=True)
    # The blade that is really there.
    m.blade(7.6, 24, 3.8, 2.4, 1.5, 'damascus', steps=5, cx=6.9, edge='silver', fuller=('energy_blue', True))
    m.spike(6.9, 24, 7.5, 31.6, 2.5, 'silver', 1.2, 5)
    # The same blade a hand to the right, a little higher and further back, in glass with a lit edge. Part of it is missing.
    m.blade(9.2, 17.5, 3.4, 3.1, 1.0, 'glass_purple', steps=3, cx=10.1, zc=10.2, edge='energy_magenta')
    m.blade(19.2, 26.5, 2.8, 2.2, 1.0, 'glass_purple', steps=3, cx=10.6, zc=10.2, edge='energy_magenta')
    m.spike(10.6, 26.5, 11.2, 31.8, 2.2, 'energy_magenta', 0.8, 5, zc=10.2, glow=True)
    m.teeth(11.9, 9.4, 12.3, 25.4, 5, 1.3, 'energy_magenta', side=-1, depth=0.7, zc=10.2, glow=True)
    # Scan tears across both: a bar of light that is shifted off the blade.
    for y, w, dx in ((11.4, 8.4, 0.9), (15.6, 7.2, -1.1), (21.4, 6.2, 1.0)):
        m.slab(8 - w / 2 + dx, y, 8 + w / 2 + dx, y + 0.45, 0.5, 'energy_white', zc=8.0, glow=True)
    chips(m, ((14.2, 17.5, 9.0), (2.4, 21.5, 8.0), (14.8, 25.5, 7.0), (1.6, 13, 7.0)), 'energy_blue')


@model('stale_frame_bow', kind='bow', grip=(3.2, 8), scale=0.66)
def stale_frame_bow(m):
    def limb(dx, z, tex, inlay, width=1.9, parts=None):
        upper = [(3.2, 10.4), (3.8 + dx * 0.3, 14.4), (5.3 + dx * 0.6, 18.4), (7.2 + dx, 21.9), (8.9 + dx, 24.6)]
        lower = [(x, 16 - y) for x, y in upper]
        for side in (upper, lower):
            if parts is None:
                m.path(side, width, 1.2, tex, zc=z, taper=0.55)
                if inlay:
                    m.path(side, width * 0.4, 1.5, inlay, zc=z, taper=0.55, glow=True)
            else:
                for a, b in parts:
                    m.path(side[a:b], width, 1.2, tex, zc=z, taper=0.7)
    # The stave that is there.
    limb(0.0, 8.0, 'blued_steel', 'energy_blue')
    # The same stave one frame later: a hand further out and back, in glass, with one piece of each limb gone.
    limb(1.9, 9.8, 'glass_blue', None, 1.6, parts=[(0, 2), (3, 5)])
    limb(3.8, 11.6, 'energy_blue', None, 0.9, parts=[(1, 3)])
    # The string was drawn three times and the copies disagree about where it is.
    for dx, z, tex in ((0.0, 8.0, 'energy_white'), (1.9, 9.8, 'glass_smoke'), (3.8, 11.6, 'energy_blue')):
        m.slab(8.7 + dx, -8.4, 9.0 + dx, 24.4, 0.3, tex, zc=z, glow=tex != 'glass_smoke')
    # A frame of the arrow, repeated back along the draw with less of it each time.
    for k, tex in enumerate(('wood_birch', 'glass', 'energy_white')):
        m.box(4.2 - k * 2.0, 7.6, 7.4 - k * 1.1, 14.4 - k * 2.4, 8.4, 8.2 - k * 1.1, tex, glow=k == 2)
        m.spike(14.4 - k * 2.4, 8, 17.2 - k * 2.6, 8, 1.6, 'steel' if k == 0 else tex, 1.2, 3, zc=7.8 - k * 1.1)
    m.slab(1.9, 5.0, 4.6, 11.0, 3.6, 'wrap_black').slab(1.6, 4.2, 4.9, 5.2, 3.4, 'silver').slab(1.6, 10.8, 4.9, 11.8, 3.4, 'silver')
    m.gem(3.2, 8, 1.4, 3.9, 'energy_magenta', glow=True)
    scanlines(m, 4.8, 6.2, -2, 18, 2.2, 8.0, 'energy_blue', 0.6)
    chips(m, ((10.4, 12, 12.0), (12.4, 3, 10.0), (7.4, 26.4, 11.0)), 'energy_magenta', 0.8)


@model('gapped_cleaver', grip=(8, 1))
def gapped_cleaver(m):
    haft(m, -6, 15, 1.9, 'wood_charred', 'wrap_black', [(-4, 1), (6, 10)], cap='silver', bands=(4.2, 11.5), band='dark_iron')
    m.cone(8, -9, -5.6, 1.1, 2.3, 'blued_steel', steps=3).gem(8, -9.6, 1.4, 1.8, 'energy_blue', glow=True)
    # Two halves of a head with a strip taken out between them. The left half has dropped.
    m.slab(2.2, 12.5, 6.2, 25.2, 2.4, 'steel').slab(1.6, 13.2, 2.6, 24.2, 1.6, 'rune_gold')
    m.slab(9.8, 13.9, 13.8, 27.6, 2.4, 'steel').slab(13.4, 14.6, 14.4, 26.6, 1.6, 'rune_gold')
    m.slab(2.6, 24.4, 6.2, 25.6, 3.0, 'blued_steel').slab(9.8, 26.8, 13.4, 28.0, 3.0, 'blued_steel')
    m.slab(2.6, 12.2, 6.2, 13.2, 3.0, 'blued_steel').slab(9.8, 13.6, 13.4, 14.6, 3.0, 'blued_steel')
    m.spike(11.8, 28, 12.6, 31.8, 3.0, 'silver', 1.6, 4)
    m.spike(3.8, 12.5, 3.0, 8.4, 3.0, 'silver', 1.6, 4)
    # What is in the gap: lit scan lines hung on two thin rails, and teeth on both edges that point into it.
    m.slab(6.2, 12.6, 6.7, 27.6, 0.8, 'tech_panel').slab(9.3, 12.6, 9.8, 27.6, 0.8, 'tech_panel')
    scanlines(m, 6.7, 9.3, 13.0, 27.4, 1.5, 8.0, 'energy_blue', 0.5, jitter=0.5)
    m.teeth(6.2, 13.4, 6.2, 24.6, 5, 1.5, 'rune_gold', side=-1, depth=1.4)
    m.teeth(9.8, 14.6, 9.8, 27.2, 5, 1.5, 'energy_magenta', side=1, depth=1.4, glow=True)
    # Rivets and a plate on each half.
    for x, y in ((3.4, 14.4), (5.0, 23.0), (11.0, 16.0), (12.4, 25.4)):
        m.box(x - 0.45, y - 0.45, 5.7, x + 0.45, y + 0.45, 6.0, 'silver')
    m.slab(3.0, 16.4, 5.6, 21.4, 0.5, 'tech_panel', zc=6.5).slab(10.4, 17.8, 13.0, 23.2, 0.5, 'tech_panel', zc=6.5)
    m.gem(4.3, 18.9, 1.4, 0.7, 'energy_blue', zc=6.4, glow=True).gem(11.7, 20.5, 1.4, 0.7, 'energy_magenta', zc=6.4, glow=True)
    # The dropped half, one frame later, a hand below itself and further back.
    m.slab(2.8, 9.4, 6.0, 20.4, 0.9, 'glass_blue', zc=10.4)
    m.slab(2.8, 20.2, 6.0, 20.9, 1.0, 'energy_blue', zc=10.4, glow=True)
    chips(m, ((14.8, 12, 8.0), (1.0, 28, 8.0), (8, 31, 9.0)), 'energy_white')


@model('rollback_shiv', grip=(8, 1))
def rollback_shiv(m):
    haft(m, -5, 4, 1.7, 'wood_dark_oak', 'wrap_red', [(-3.5, -0.5)], cap='rune_gold', bands=(1.8,), band='rune_gold')
    m.gem(8, -7, 2.4, 1.8, 'rune_gold').gem(8, -7, 1.1, 2.1, 'energy_amber', glow=True)
    # A guard that is a dial: a ring with ticks and a hand, and the hand drawn again at an older time.
    m.ring(8, 6.6, 3.8, 0.9, 2.4, 'rune_gold', 12)
    m.teeth(4.2, 6.6, 11.8, 6.6, 4, 1.1, 'silver', side=1, depth=1.6)
    m.teeth(4.2, 6.6, 11.8, 6.6, 4, 1.1, 'silver', side=-1, depth=1.6)
    m.bar(8, 6.6, 8, 9.6, 0.7, 2.7, 'energy_amber', glow=True)
    m.bar(8, 6.6, 5.6, 8.2, 0.7, 2.2, 'glass_amber', zc=9.0)
    m.slab(5.2, 5.0, 10.8, 6.0, 2.8, 'blued_steel')
    # The blade now, and four copies of it going back in time: each one lower, further behind and less there.
    m.blade(9.6, 22, 3.4, 2.4, 1.3, 'damascus', steps=4, edge='silver', fuller=('energy_blue', True))
    m.spike(8, 22, 8.4, 28.6, 2.4, 'silver', 1.1, 5)
    for k, tex in enumerate(('glass_blue', 'glass_blue', 'glass', 'glass_smoke'), start=1):
        z = 8 + 1.3 * k
        m.blade(9.6 - k * 1.5, 22 - k * 1.7, 3.4 - k * 0.2, 2.4 - k * 0.2, 0.8, tex, steps=3, cx=8 - 0.45 * k, zc=z)
        m.slab(8 - 0.45 * k - 0.3, 22 - k * 1.7, 8 - 0.45 * k + 0.3, 24.6 - k * 1.9, 0.6, 'energy_blue', zc=z, glow=True)
    scanlines(m, 6.6, 9.4, 10, 22, 1.6, 8.0, 'energy_white', 1.5)
    chips(m, ((13.4, 14, 8.0), (2.6, 18, 8.0), (12.4, 25, 9.0)), 'energy_amber')


@model('rerun_staff', grip=(8, 0))
def rerun_staff(m):
    haft(m, -7, 19, 1.9, 'blued_steel', 'wrap_black', [(-4, 1), (9, 12)], cap='silver', bands=(5, 15.5, 18), band='rune_metal')
    m.cone(8, -10, -6.4, 1.0, 2.3, 'silver', steps=3).gem(8, -10.4, 1.4, 1.6, 'energy_magenta', glow=True)
    m.slab(5.2, 18.6, 10.8, 20.2, 2.6, 'dark_iron').slab(6, 20.2, 10, 21.2, 2.2, 'silver')
    # A ring, and the ring shown again twice: a hand off in each direction, one in glass and one in light.
    m.ring(8, 24, 5.0, 1.0, 1.4, 'rune_gold', 12)
    m.ring(9.2, 24.8, 5.0, 0.9, 1.0, 'glass_blue', 12, zc=10.4)
    m.ring(6.8, 23.2, 5.0, 0.7, 0.8, 'energy_magenta', 12, zc=5.6, glow=True)
    m.ring(8, 24, 3.0, 0.7, 1.0, 'silver', 8, plane='xz')
    # The stone in the middle is a short crystal with its own echo standing next to it, a few frames behind.
    m.crystal(8, 20, 29, 2.0, 'crystal_blue')
    m.crystal(10.8, 21, 28, 1.2, 'crystal_amethyst', zc=10.0, lean=14, facets=4)
    m.crystal(5.4, 20.6, 27.4, 1.2, 'crystal_amethyst', zc=6.0, lean=-14, facets=4)
    m.gem(8, 24.5, 1.5, 3.0, 'energy_white', glow=True)
    scanlines(m, 4.0, 12.0, 19.6, 29.6, 1.4, 8.0, 'energy_blue', 0.4, jitter=0.7)
    chips(m, ((14.4, 30, 8.0), (1.6, 28, 8.0), (13.8, 19, 10.0), (2.2, 21, 6.0)), 'energy_magenta')


@model('wrongtone_blade', grip=(8, 1))
def wrongtone_blade(m):
    haft(m, -4, 5, 1.8, 'leather_red', 'wrap_cord', [(-2.5, 0), (2, 4.2)], cap='bronze', bands=(0.8,), band='enamel_orange')
    m.gem(8, -6.4, 2.4, 2.2, 'enamel_pink').gem(8, -6.4, 1.1, 2.5, 'energy_green', glow=True)
    # A guard in one colour and its wings in two others.
    m.slab(4.2, 5, 11.8, 6.8, 2.8, 'tech_panel').slab(5.2, 6.8, 10.8, 7.6, 2.3, 'copper_patina')
    m.bar(4.4, 5.9, 1.4, 8.2, 1.4, 2.4, 'enamel_orange').bar(11.6, 5.9, 14.6, 8.2, 1.4, 2.4, 'enamel_cyan')
    m.gem(8, 6, 1.5, 3.2, 'energy_green', glow=True)
    # One curved blade made of four things that are not steel. Each stretch is the wrong material, and there is a window through it.
    spine = [(8, 7.6), (8.3, 12), (9.2, 16.5), (11, 21), (13.6, 25.4), (17, 29)]
    m.ribbon(spine[:3], 3.8, 3.6, 1.3, 'bronze', edge='energy_green', edge_width=0.5)
    m.ribbon(spine[2:4], 3.6, 3.3, 1.3, 'moss', edge='energy_green', edge_width=0.5)
    m.ribbon(spine[3:5], 3.3, 2.7, 1.3, 'ice_deep', edge='energy_green', edge_width=0.5)
    m.ribbon(spine[4:], 2.7, 0.7, 1.2, 'enamel_pink', edge='energy_green', edge_width=0.5)
    # The window: a piece of blade that is not drawn at all, framed in light, with the colour that should be there floating beside it.
    m.slab(7.6, 12.6, 11.4, 13.2, 1.6, 'energy_white', glow=True).slab(7.9, 15.4, 11.0, 16.0, 1.6, 'energy_white', glow=True)
    m.slab(12.2, 13.4, 14.0, 15.0, 0.8, 'crystal_ruby', zc=9.8).slab(1.6, 17.8, 3.2, 19.4, 0.8, 'lapis', zc=6.4)
    m.rbox(14.4, 20.4, 9.0, 1.6, 1.6, 0.8, 'leaf', 'z', 22)
    m.beam((9.8, 8.4, 10), (13.2, 24, 10), 0.9, 0.7, 'glass_green', plane='xy')
    scanlines(m, 7.2, 10.8, 8.6, 12.4, 1.2, 8.0, 'energy_green', 1.5)
    chips(m, ((3.0, 12.4, 8.0), (15.0, 18, 8.0), (4.4, 24, 8.0)), 'energy_green')


# ---------------------------------------------------------------------------------------------------- armour

@model('scanfault_helmet', kind='helmet')
def scanfault_helmet(m):
    # Front faces north. The shell is blued steel in plates, with seams cut into it.
    m.box(0.8, 1.2, 0.8, 15.2, 14.4, 15.2, 'blued_steel')
    m.box(2.2, 14.4, 2.2, 13.8, 15.5, 13.8, 'blued_steel')
    m.box(0.4, 5.6, 2.6, 0.9, 12.4, 13.4, 'dark_iron').box(15.1, 5.6, 2.6, 15.6, 12.4, 13.4, 'dark_iron')
    m.box(2.6, 2.2, 14.9, 13.4, 13.8, 15.5, 'dark_iron')
    # The face is a dark opening with the visor light cut in two. The middle of the face did not come through, so a few
    # scan lines hang in the gap, shifted off each other.
    m.box(2.6, 4.8, 0.4, 13.4, 9.6, 1.0, 'void_matter')
    m.box(3.0, 6.6, 0.1, 6.4, 7.8, 0.6, 'energy_blue', glow=True).box(9.6, 6.6, 0.1, 13.0, 7.8, 0.6, 'energy_blue', glow=True)
    for y, x0, x1 in ((5.4, 6.6, 9.2), (6.2, 6.4, 9.0), (7.0, 6.8, 9.6), (7.8, 6.2, 8.8), (8.6, 6.9, 9.4)):
        m.box(x0, y, -0.1, x1, y + 0.3, 0.3, 'energy_white', glow=True)
    # A brow in two layers. The upper one has slid a little to the side and forward.
    m.box(1.4, 9.8, 0.0, 14.6, 11.2, 1.4, 'silver')
    m.box(2.4, 11.2, -0.5, 14.0, 12.4, 0.9, 'rune_metal')
    m.box(2.0, 12.4, 0.6, 13.6, 13.0, 1.4, 'energy_magenta', glow=True)
    # A jaw plate that has been put on a little off. It is a different metal.
    m.box(3.6, 1.2, 0.2, 12.4, 4.6, 1.0, 'steel')
    m.box(4.2, 2.0, -0.1, 5.0, 4.0, 0.4, 'void_matter').box(6.0, 2.0, -0.1, 6.8, 4.0, 0.4, 'void_matter').box(9.2, 2.0, -0.1, 10.0, 4.0, 0.4, 'void_matter').box(11.0, 2.0, -0.1, 11.8, 4.0, 0.4, 'void_matter')
    m.box(2.6, 0.6, 0.0, 4.0, 2.4, 0.8, 'rusted')
    # Cheek plates repeated three times going back, each higher and a little further out. The last is glass.
    for k, tex in enumerate(('silver', 'dark_iron', 'glass_blue')):
        for side in (-1, 1):
            x0 = -0.5 - k * 0.5 if side < 0 else 15.5 + k * 0.1
            m.box(x0, 3.4 + k * 1.1, 2.4 + k * 3.4, x0 + 1.0, 8.6 + k * 1.3, 5.6 + k * 3.4, tex)
    m.box(-0.5, 8.8, 2.6, 0.2, 9.4, 12.6, 'energy_blue', glow=True).box(15.8, 8.8, 2.6, 16.5, 9.4, 12.6, 'energy_blue', glow=True)
    # A crest that runs front to back and swells, with the same crest hanging above it, further back and in glass.
    for i, h in enumerate((1.2, 2.2, 3.2, 3.6, 3.2, 2.4, 1.6)):
        z = 2.0 + i * 1.9
        m.box(7.2, 15.5, z, 8.8, 15.5 + h, z + 2.1, 'silver' if i % 2 == 0 else 'dark_iron')
        m.box(7.5, 19.6, z + 2.6, 8.5, 19.6 + h * 0.8, z + 4.6, 'glass_blue')
    m.box(7.7, 19.2, 3, 8.3, 19.5, 14, 'energy_blue', glow=True)
    m.beam((8, 12.5, 11), (8, 19.0, 20), 1.8, 1.6, 'silver', plane='yz')
    m.beam((9.9, 13.5, 12), (9.9, 19.8, 21), 1.1, 0.9, 'energy_magenta', plane='yz', glow=True)
    m.beam((6.1, 13.5, 12), (6.1, 19.8, 21), 1.1, 0.9, 'glass_blue', plane='yz')
    # Two swept horns on each side, the nearer in steel and the farther in light, a hand apart.
    m.spike(1.0, 11.4, -3.4, 19.5, 2.4, 'silver', 2.0, 5)
    m.spike(15.0, 11.4, 19.4, 19.5, 2.4, 'silver', 2.0, 5)
    m.spike(1.0, 10.4, -3.0, 17.6, 1.6, 'energy_magenta', 1.0, 5, zc=11.2, glow=True)
    m.spike(15.0, 10.4, 19.0, 17.6, 1.6, 'energy_magenta', 1.0, 5, zc=11.2, glow=True)
    # Pieces of the helmet that are somewhere else.
    for x, y, z in ((-2.0, 7.0, 0.0), (17.6, 5.0, 3.0), (3.0, 17.4, -1.4), (13.0, 18.4, 1.0)):
        m.gem(x, y, 1.1, 1.1, 'energy_white', zc=z, glow=True)
    m.box(4.6, 15.5, 14.0, 11.4, 16.3, 15.6, 'rune_gold')


icons('scanfault', pieces=('chestplate', 'leggings', 'boots'), main='blued_steel', trim='silver', dark='void_matter', accent='rune_metal', lit='energy_blue',
      arms='pads', front='core', legs='full', boots='tall')


# ---------------------------------------------------------------------------------------------------- relics and materials

@model('spare_frame', kind='block')
def spare_frame(m):
    # A picture frame, and the same frame twice more, each a little further over and further back.
    for k, tex in enumerate(('rune_gold', 'glass_blue', 'energy_magenta')):
        o = k * 1.7
        z0, z1 = 2.5 + o, 3.4 + o
        x0, y0, x1, y1 = 2.0 + o * 0.8, 2.6 + o * 0.5, 11.4 + o * 0.8, 12.0 + o * 0.5
        for a, b, c, d in ((x0, y0, x1, y0 + 1.1), (x0, y1 - 1.1, x1, y1), (x0, y0, x0 + 1.1, y1), (x1 - 1.1, y0, x1, y1)):
            m.box(a, b, z0, c, d, z1, tex, glow=k == 2)
    m.slab(4.8, 5.4, 9.2, 9.8, 0.5, 'void_matter', zc=2.8)
    m.gem(7.0, 7.6, 2.4, 0.6, 'energy_white', zc=2.5, glow=True)
    chips(m, ((13.6, 13.6, 4.0), (1.2, 13.2, 3.0), (14.4, 3.0, 5.0)), 'energy_blue', 0.8)


@model('held_position', kind='block')
def held_position(m):
    # A dial lying flat, with a hand and the hand where it was a moment ago.
    m.ring(8, 3.0, 6.4, 1.3, 2.4, 'silver', 16, plane='xz')
    m.ring(8, 3.4, 3.8, 0.8, 1.6, 'energy_blue', 12, plane='xz', glow=True)
    for i in range(12):
        a = math.radians(i * 30)
        m.rbox(8 + math.sin(a) * 7.4, 3.0, 8 + math.cos(a) * 7.4, 1.0, 1.6, 0.6, 'rune_gold', 'y', math.degrees(a) % 180)
    m.beam((8, 4.2, 8), (11.4, 4.2, 4.0), 0.9, 0.9, 'energy_magenta', plane='xz', glow=True)
    m.beam((8, 4.0, 8), (4.0, 4.0, 5.4), 0.8, 0.6, 'glass_purple', plane='xz')
    m.gem(8, 4.6, 1.8, 1.8, 'rune_gold', axis='y')
    chips(m, ((14.2, 6.0, 12.0), (1.8, 7.0, 3.0)), 'energy_blue', 0.8)


@model('stuck_pixel', kind='block')
def stuck_pixel(m):
    # A single cell that is stuck on one colour, in a cage of scan frame.
    m.box(6, 6, 6, 10, 10, 10, 'energy_magenta', glow=True)
    m.box(7, 7, 5.4, 9, 9, 5.8, 'energy_white', glow=True)
    for x in (4.4, 11.0):
        for z in (4.4, 11.0):
            m.box(x, 4.4, z, x + 0.6, 11.6, z + 0.6, 'steel')
    for y in (4.4, 11.0):
        m.box(4.4, y, 4.4, 11.6, y + 0.6, 5.0, 'steel').box(4.4, y, 11.0, 11.6, y + 0.6, 11.6, 'steel')
    chips(m, ((13.4, 13, 8.0), (2.4, 2.6, 8.0)), 'energy_magenta', 0.7)


@model('torn_facet', kind='block')
def torn_facet(m):
    # One face of a crystal, with the rest of the crystal not there. A second copy of the face hangs behind it, out of line.
    m.slab(4, 3, 11, 13, 1.4, 'crystal_blue').slab(5, 4, 10, 12, 0.5, 'energy_blue', zc=7.2, glow=True)
    m.slab(4.8, 5.6, 6.4, 10.4, 0.5, 'crystal_white', zc=7.2)
    m.slab(5.6, 2.4, 12.6, 12.4, 1.0, 'glass_blue', zc=9.6)
    m.spike(4, 13, 6.4, 15.4, 3.0, 'crystal_blue', 1.2, 3).spike(11, 3, 9, 0.6, 2.2, 'crystal_blue', 1.0, 3)
    chips(m, ((13.4, 14, 8.0), (2.2, 2.4, 8.0)), 'energy_white', 0.8)


@model('echo_lattice', kind='block')
def echo_lattice(m):
    # The same cell repeated until it stopped being one: three grids of it, each shifted off the one before.
    for k, tex in enumerate(('tech_panel', 'rune_metal', 'energy_blue')):
        o = k * 1.2
        for i in range(4):
            m.slab(2.6 + o + i * 3.0, 2.6 + o, 3.4 + o + i * 3.0, 12.6 + o, 0.7 + k * 0.1, tex, zc=4.0 + k * 1.8, glow=k == 2)
            m.slab(2.6 + o, 2.6 + o + i * 3.0, 12.6 + o, 3.4 + o + i * 3.0, 0.7 + k * 0.1, tex, zc=4.0 + k * 1.8, glow=k == 2)
    m.gem(8, 8, 2.0, 1.4, 'energy_white', zc=5.0, glow=True)
