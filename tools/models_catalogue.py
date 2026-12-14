"""Catalogue: non-conforming objects held for collection. Every weapon is built by hand, with one lit part that moves.

Held things stand upright: X runs across the flat of the item, Y from pommel to tip, Z through it, and the face we see is at high Z.
"""

import math

from models import haft, model  # noqa: F401


def polar(cx, cy, r, deg):
    return cx + r * math.cos(math.radians(deg)), cy + r * math.sin(math.radians(deg))


@model('n_14_mh', grip=(8, 3), gui=(6, -10, -28), eye_scale=0.33)
def n_14_mh(m):
    cx, cy = 8, 18.6
    # Long striped handle that flares at the foot.
    m.rod(8, -10, 9.6, 2.2, 'enamel_blue')
    for i in range(8):
        m.rbox(8, -9 + i * 2.4, 8, 3.0, 0.8, 2.8, 'enamel_white', 'z', 38)
    m.cone(8, -14.5, -9.5, 3.4, 1.4, 'enamel_blue', steps=3)
    m.cone(8, -14.9, -13.4, 2.6, 3.4, 'enamel_white', steps=1)
    m.rod(8, 8.0, 10.8, 3.4, 'enamel_white')
    # Scalloped frill: a flower of petals right round the head, deep blue behind pale blue.
    n = 14
    for k in range(n):
        a = 90 + k * 360 / n
        x, y = polar(cx, cy, 9.7, a)
        m.rbox(x, y, 7.4, 5.4, 5.4, 2.6, 'ice_deep' if k % 2 else 'ice', 'z', a - 45)
    for k in range(n):
        a = 90 + k * 360 / n
        x, y = polar(cx, cy, 9.7, a)
        m.rbox(x, y, 8.4, 2.6, 2.6, 2.6, 'enamel_light_blue', 'z', a - 45)
    # The head: an octagon of pale blue enamel.
    m.rbox(cx, cy, 8.0, 13.6, 13.6, 5.2, 'ice')
    m.rbox(cx, cy, 8.0, 13.6, 13.6, 5.0, 'ice', 'z', 30)
    m.rbox(cx, cy, 8.0, 13.6, 13.6, 4.8, 'ice', 'z', 60)
        # Brow ridges and glowing eyes.
    m.rbox(5.0, 23.2, 10.9, 3.6, 0.9, 0.8, 'enamel_blue', 'z', 14)
    m.rbox(11.0, 23.2, 10.9, 3.6, 0.9, 0.8, 'enamel_blue', 'z', -14)
    for ex in (5.1, 10.9):
        m.box(ex - 1.9, 20.0, 10.6, ex + 1.9, 23.4, 11.0, 'enamel_blue')
        m.box(ex - 1.2, 20.6, 11.0, ex + 1.2, 22.8, 11.5, 'energy_blue', glow=True)
    # A wide smile: dark mouth with a zigzag of white teeth.
    mx, my = 8, 21.7
    m.arc(mx, my, 5.2, 207, 333, 3.4, 0.7, 'enamel_blue', segs=12, zc=10.9)
    m.arc(mx, my, 5.2, 207, 333, 0.6, 0.8, 'blued_steel', segs=10, zc=11.2, taper=1.0)
    for k in range(8):
        a = 216 + k * 108 / 7
        x, y = polar(mx, my, 4.0, a)
        m.rbox(x, y, 11.6, 1.5, 1.5, 0.6, 'enamel_white', 'z', a - 45)
    for k in range(7):
        a = 216 + (k + 0.5) * 108 / 7
        x, y = polar(mx, my, 6.5, a)
        m.rbox(x, y, 11.6, 1.5, 1.5, 0.6, 'enamel_white', 'z', a - 45)
    # Nostrils, and a lit stone where the handle meets the head.
    m.box(6.6, 17.5, 11.0, 7.3, 18.2, 11.5, 'enamel_blue').box(8.7, 17.5, 11.0, 9.4, 18.2, 11.5, 'enamel_blue')
    m.gem(8, 9.1, 2.4, 3.8, 'energy_blue', glow=True)


def turned(ox, oy, deg, along, across=0.0):
    """A point `along` the item's long axis and `across` it, for an item rolled `deg` degrees from upright about (ox, oy)."""
    a = math.radians(deg)
    return ox - along * math.sin(a) + across * math.cos(a), oy + along * math.cos(a) + across * math.sin(a)


@model('n_03_lb', kind='bow', grip=(3.2, 8), scale=0.7)
def n_03_lb(m):
    # A bow strung with a bolt of lightning that was caught halfway down. The wood under it is scorched through.
    upper = [(3.2, 10.4), (3.8, 14.4), (5.3, 18.4), (7.2, 21.9), (9.0, 24.8)]
    lower = [(x, 16 - y) for x, y in upper]
    for pts in (upper, lower):
        m.path(pts, 1.8, 1.5, 'wood_charred', taper=0.6)
        m.path([(x + 0.5, y) for x, y in pts[1:]], 0.7, 1.8, 'copper', taper=0.5)
    m.slab(1.7, 5.4, 4.7, 10.6, 2.4, 'wrap_black')
    m.slab(1.5, 4.6, 4.9, 5.5, 2.2, 'copper').slab(1.5, 10.5, 4.9, 11.4, 2.2, 'copper')
    m.gem(3.2, 8, 1.8, 2.6, 'energy_white', glow=True)
    # The bolt itself is the string: a zigzag from tip to tip with a fork and a hot knot where the arrow rests.
    pts = [(9.2, 24.6), (10.8, 20.6), (8.4, 17.4), (11.0, 13.6), (8.4, 10.4), (11.2, 6.6), (8.4, 3.4), (10.8, -0.4), (9.2, -8.6)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        m.bar(x0, y0, x1, y1, 0.9, 0.9, 'energy_white', glow=True, over=0.2)
        m.bar(x0 + 0.2, y0, x1 + 0.2, y1, 1.8, 0.6, 'energy_blue', glow=True, over=0.2)
    m.bar(11.0, 13.6, 14.2, 15.4, 0.7, 0.7, 'energy_blue', glow=True).bar(14.2, 15.4, 15.4, 18.2, 0.6, 0.6, 'energy_blue', glow=True)
    m.bar(11.2, 6.6, 14.4, 5.2, 0.7, 0.7, 'energy_blue', glow=True).bar(14.4, 5.2, 15.6, 2.4, 0.6, 0.6, 'energy_blue', glow=True)
    m.gem(10.2, 8.2, 2.2, 2.0, 'energy_white', glow=True)
    for x, y in ((13.6, 21.2), (14.8, 9.0), (13.2, -2.6)):
        m.gem(x, y, 0.9, 0.9, 'energy_blue', glow=True)
    # Singed rings along the limbs.
    for y in (13.6, 18.4, 2.4, -2.4):
        m.slab(3.5 + (y > 8) * 0.0, y, 6.6, y + 0.8, 2.0, 'brass')


@model('n_22_ns', grip=(8, 2))
def n_22_ns(m):
    # A scythe with a slice of night sky for a blade. It is still dark where the blade is, and the stars are still out.
    haft(m, -10, 18, 1.8, 'wood_charred', 'wrap_black', [(-3, 2), (8, 11)], cap='dark_iron', bands=(14.5,), band='silver')
    m.rod(8, 18, 22, 2.4, 'dark_iron')
    m.gem(8, 23.2, 3.0, 2.6, 'energy_void', glow=True)
    blade = [(9, 22.4), (14, 25.6), (19.6, 25.4), (24.2, 21.6), (26.4, 15.8), (26.0, 10.2)]
    m.ribbon(blade, 6.6, 0.8, 1.4, 'lapis', edge='silver', edge_width=0.7)
    m.ribbon([(9.2, 22.0), (14, 24.4), (19.2, 23.8), (22.8, 20.4), (24.2, 16.4)], 1.6, 0.4, 1.7, 'void_matter')
    m.ribbon([(10, 23.8), (14.4, 26.2), (19.6, 26.0), (24, 22.8), (26.4, 17.6)], 0.5, 0.3, 1.6, 'energy_white', glow=True)
    for x, y, s in ((13, 23.2, 1.0), (17, 23.0, 0.8), (20.6, 20.8, 1.1), (22.6, 17.2, 0.7), (15.4, 21.6, 0.7), (19, 19.6, 0.6)):
        m.gem(x, y, s, 1.8, 'energy_white', glow=True)
    # A cut-out moon riding the spine of the blade.
    m.arc(17.6, 27.4, 1.8, 120, 330, 0.9, 1.4, 'energy_white', glow=True, segs=4)
    m.gem(3.4, 12.8, 1.0, 1.4, 'energy_white', glow=True)
    m.gem(12.4, 5.4, 0.8, 1.2, 'energy_white', glow=True)
    m.box(7, 21.2, 7, 9, 22.4, 9, 'silver')
    # Drawn with the blade on +X. Held things have their head on -X, or it hangs behind the wielder.
    m.mirror_x()


@model('n_31_mn', grip=(8, 0))
def n_31_mn(m):
    # A staff that holds a small copy of the moon, loosely. A ring marks where the moon goes when you throw it.
    haft(m, -10, 15, 1.9, 'wood_dark_oak', 'wrap_cord', [(-3, 2), (6, 8.5)], cap='silver', bands=(12,), band='silver')
    for side in (-1, 1):
        m.beam((8 + side * 1.4, 14), (8 + side * 4.8, 19), 1.2, 1.2, 'silver', over=0.3) if False else m.bar(8 + side * 1.4, 14, 8 + side * 4.6, 19.5, 1.3, 1.3, 'silver', over=0.3)
        m.bar(8 + side * 4.6, 19.5, 8 + side * 3.2, 23.0, 1.1, 1.1, 'silver', over=0.2)
    m.bar(8, 14, 8, 18.6, 1.3, 1.3, 'silver')
    mx, my = 8, 22.0
    m.rbox(mx, my, 8, 7.4, 7.4, 7.4, 'marble').rbox(mx, my, 8, 7.4, 7.4, 7.4, 'marble', 'z', 45)
    m.rbox(mx, my, 8, 7.4, 7.4, 7.4, 'stone_polished', 'y', 45)
    for dx, dy, s in ((-1.4, 1.2, 1.7), (1.5, -0.8, 1.3), (0.8, 2.0, 1.0), (-1.2, -1.6, 0.9)):
        m.box(mx + dx - s / 2, my + dy - s / 2, 11.3, mx + dx + s / 2, my + dy + s / 2, 11.7, 'stone')
    m.ring(mx, my, 6.6, 0.8, 1.0, 'energy_white', 16, glow=True)
    m.ring(mx, my, 8.6, 0.6, 0.8, 'silver', 16, plane='xz')
    m.gem(mx + 8.6, my, 1.8, 1.8, 'energy_white', glow=True)
    for x, y in ((1.4, 28.4), (14.8, 27.6), (2.4, 15.6), (14.2, 13.6)):
        m.gem(x, y, 0.8, 0.8, 'energy_white', glow=True)
    m.box(6.4, 12.6, 6.4, 9.6, 14.2, 9.6, 'steel')


@model('n_08_rp', grip=(8, 2))
def n_08_rp(m):
    # A sword that keeps what it has hit. Old swings hang behind the blade, a little late.
    haft(m, -5, 7, 1.8, 'leather_dark', 'wrap_black', [(-3, 0), (3, 5.5)], cap='silver')
    m.rbox(8, 7.6, 8, 11.5, 1.6, 3.2, 'dark_iron')
    m.rbox(8, 8.4, 8, 4.6, 1.2, 3.8, 'silver')
    m.blade(8.6, 29, 4.6, 1.2, 1.5, 'steel', steps=6, edge='silver', fuller=('energy_blue', True))
    for i, (ang, tex) in enumerate(((14, 'glass_blue'), (28, 'glass_blue'), (-14, 'glass_blue'), (-28, 'glass_blue'))):
        cx, cy = turned(8, 8.6, ang, 10.5)
        m.rbox(cx, cy, 8, 3.2 - 0.3 * abs(i % 2), 19.5, 0.6, tex, 'z', ang)
        tx, ty = turned(8, 8.6, ang, 21.4)
        m.rbox(tx, ty, 8, 2.0, 2.0, 0.6, 'energy_blue', 'z', ang + 45, glow=True)
    # A film reel set into the guard: the blade's memory.
    m.ring(8, 8.0, 3.6, 0.8, 3.0, 'brass', 10)
    for a in (0, 60, 120):
        m.rbox(8, 8.0, 8, 6.4, 0.7, 2.6, 'brass', 'z', a)
    m.gem(8, 8.0, 1.8, 3.4, 'energy_blue', glow=True)
    m.gem(8, 30.2, 1.3, 1.4, 'energy_white', glow=True)


@model('n_40_sb', grip=(8, 2))
def n_40_sb(m):
    # A spear that is a ray of sunlight someone stood up straight. The shaft is warm to hold and casts no shadow.
    m.rod(8, -8, 20, 2.0, 'brass')
    m.rod(8, -8, 21, 1.0, 'energy_amber', depth=2.2, glow=True)
    for y in (-3.5, 1.5, 6.5, 11.5, 16.5):
        m.rod(8, y, y + 1.2, 3.0, 'gold')
    m.cone(8, -11.5, -7.6, 2.6, 1.2, 'gold', steps=2)
    m.rod(8, 20, 21.6, 3.6, 'gold')
    m.gem(8, 24.6, 7.0, 2.2, 'crystal_amber')
    m.gem(8, 24.6, 4.2, 3.0, 'energy_amber', glow=True)
    m.spike(8, 27.6, 8, 31.6, 2.2, 'energy_amber', 1.6, 3, glow=True)
    m.spike(8, 22, 8, 19.0, 1.8, 'gold', 1.6, 2)
    for k in range(8):
        a = 90 + k * 45 + 22.5
        x0, y0 = polar(8, 24.6, 3.6, a)
        x1, y1 = polar(8, 24.6, 7.2 if k % 2 else 6.0, a)
        m.spike(x0, y0, x1, y1, 1.7, 'energy_amber', 1.2, 2, glow=True)
    for y, dx in ((4, 4.4), (-1, -4.6), (10, -4.4), (14, 4.2)):
        m.gem(8 + dx, y, 0.9, 0.9, 'energy_white', glow=True)
    m.box(4.8, 19.0, 6.6, 11.2, 20.4, 9.4, 'gold')


def dagger_at(m, ox, oy, deg, main, edge, glow=False):
    """One copy of the dagger: a pommel, grip, guard and a leaf blade, all rolled `deg` degrees about (ox, oy)."""
    def piece(along, across, w, h, d, tex, **more):
        x, y = turned(ox, oy, deg, along, across)
        m.rbox(x, y, 8, w, h, d, tex, 'z', deg, **more)
    piece(-1.0, 0, 2.2, 2.2, 2.2, 'silver', glow=glow)
    piece(2.2, 0, 1.6, 5.0, 1.6, 'wrap_black')
    piece(5.4, 0, 6.0, 1.2, 2.2, edge)
    for i, (w, l) in enumerate(((3.4, 4.4), (3.2, 4.4), (2.6, 4.4), (1.6, 3.6), (0.8, 2.6))):
        piece(6.0 + sum(s[1] for s in ((3.4, 4.4), (3.2, 4.4), (2.6, 4.4), (1.6, 3.6))[:i]) + l / 2, 0, w, l, 1.0, main, glow=glow)
    piece(11.2, 0, 0.8, 11, 1.4, edge, glow=glow)


@model('n_17_td', grip=(8, 3))
def n_17_td(m):
    # One dagger, copied twice, and the copy did not stay behind. They cross, joined by a loop that is the same loop twice.
    dagger_at(m, 8, 1, 20, 'steel', 'silver')
    dagger_at(m, 8, 1, -20, 'glass_blue', 'energy_blue', glow=True)
    m.ring(8, 4.2, 2.0, 0.7, 1.6, 'energy_blue', 8, glow=True)
    m.ring(8, 4.2, 3.2, 0.5, 1.2, 'silver', 10)
    m.gem(8, 4.2, 1.6, 2.2, 'energy_white', glow=True)
    for x, y in ((2.6, 22.4), (13.4, 22.4), (8, 24.8)):
        m.gem(x, y, 0.9, 0.9, 'energy_blue', glow=True)
    m.bar(3.4, 18.4, 12.6, 18.4, 0.5, 0.5, 'energy_blue', glow=True)


@model('n_19_ck', grip=(8, 0))
def n_19_ck(m):
    # A clock the size of a shield that stopped one minute before it should. Its glass is cracked and its hands are stuck.
    haft(m, -10, 11, 1.9, 'wood_dark_oak', 'wrap_brown', [(-4, 1)], cap='brass', bands=(8,), band='brass')
    cx, cy = 8, 17.0
    m.ring(cx, cy, 8.6, 1.8, 3.4, 'brass', 16)
    m.ring(cx, cy, 6.9, 0.7, 3.0, 'bronze', 14)
    m.rbox(cx, cy, 8, 12.4, 12.4, 2.4, 'enamel_white').rbox(cx, cy, 8, 12.4, 12.4, 2.2, 'enamel_white', 'z', 45)
    for h in range(12):
        x, y = polar(cx, cy, 5.5, 90 - h * 30)
        m.rbox(x, y, 9.4, 0.9 if h % 3 else 1.5, 1.5 if h % 3 else 2.1, 0.5, 'wrap_black', 'z', -(h * 30))
    # Both hands one tick from the top. Cracks run across the glass.
    m.bar(cx, cy, cx - 0.6, cy + 5.0, 0.8, 0.6, 'dark_iron', zc=9.9)
    m.bar(cx, cy, cx + 0.4, cy + 3.4, 1.1, 0.6, 'dark_iron', zc=10.2)
    m.gem(cx, cy, 2.0, 1.2, 'energy_amber', zc=10.7, glow=True)
    m.bar(cx + 2, cy + 6, cx - 1, cy + 1, 0.4, 0.4, 'glass', zc=10.9).bar(cx - 1, cy + 1, cx - 5, cy - 2, 0.4, 0.4, 'glass', zc=10.9)
    m.bar(cx - 1, cy + 1, cx + 3, cy - 4, 0.4, 0.4, 'glass', zc=10.9)
    # Two cogs on the side and a bell on top.
    m.ring(cx + 10.4, cy - 4, 2.6, 0.9, 2.0, 'bronze', 8)
    for a in range(0, 360, 45):
        x, y = polar(cx + 10.4, cy - 4, 3.4, a)
        m.gem(x, y, 1.0, 1.8, 'bronze')
    m.cone(cx, cy + 8.2, cy + 12.4, 3.0, 0.6, 'brass', steps=3)
    m.gem(cx, cy + 12.8, 1.4, 1.6, 'gold')
    m.bar(cx - 1.5, cy - 9.4, cx - 1.5, cy - 12.4, 0.5, 0.5, 'brass').gem(cx - 1.5, cy - 13.2, 1.8, 1.6, 'gold')


@model('n_26_jb', kind='block')
def n_26_jb(m):
    # A stoppered jar with one breath in it. It has been let go of for years and has not yet come out.
    m.box(4, 1, 4, 12, 2, 12, 'dark_iron')
    m.box(4.6, 2, 4.6, 11.4, 11, 11.4, 'glass_blue')
    m.box(5.6, 11, 5.6, 10.4, 12.6, 10.4, 'glass_blue')
    m.box(5.2, 12.6, 5.2, 10.8, 13.8, 10.8, 'brass')
    m.box(6.2, 13.8, 6.2, 9.8, 15.2, 9.8, 'wood_oak')
    m.box(5.0, 10.2, 5.0, 11.0, 10.8, 11.0, 'silver')
    for i, (x, y, z, s) in enumerate(((8, 4, 8, 3.2), (6.6, 6.6, 8.6, 2.6), (9.4, 8.2, 7.4, 2.2), (7.6, 9.6, 8.2, 1.6))):
        m.rbox(x, y, z, s, s, s, 'energy_white', 'y', 20 + 25 * i, glow=True)
    m.arc(8, 6.2, 2.4, 20, 300, 0.7, 0.7, 'energy_blue', segs=7, plane='xz', glow=True)
    m.rbox(8, 6.0, 8, 0.5, 8.0, 0.5, 'brass')
    m.box(3.6, 7.0, 6.6, 4.4, 7.8, 9.4, 'silver')


@model('n_29_sh', kind='block')
def n_29_sh(m):
    # A sundial whose shadow falls an hour ahead of the sun. The shadow is already there.
    m.cone(8, 1, 3, 6.4, 6.0, 'bronze', steps=2)
    m.cone(8, 3, 4.4, 6.8, 6.8, 'brass', steps=1)
    m.ring(8, 4.6, 5.4, 0.8, 0.8, 'gold', 12, plane='xz')
    for k in range(12):
        x, y = polar(8, 8, 5.0, k * 30)
        m.box(x - 0.4, 4.4, y - 0.4, x + 0.4, 4.9, y + 0.4, 'dark_iron')
    m.rbox(8, 4.7, 8, 6.2, 0.4, 2.0, 'void_matter', 'y', 24)
    m.rbox(11.2, 4.7, 6.4, 3.0, 0.4, 1.6, 'void_matter', 'y', 24)
    m.box(7.4, 4.4, 7.4, 8.6, 11.6, 8.6, 'brass')
    m.gem(8, 12.2, 2.6, 2.0, 'energy_amber', glow=True)
    m.box(6.6, 11.0, 7.4, 9.4, 11.6, 8.6, 'gold')
