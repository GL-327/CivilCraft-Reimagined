"""Copy 40, Bonewood: a forest grown from something too big to see whole. Old ivory, grey bark, pale moss and the amber of marrow, under a
low sun that does not move and a sky the colour of the inside of a rib."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('40')
c.world(sky=0xB9B7A4, fog=0xD2CEB8, clouds=0xEDE9D6, cloud_height=280, fog_start=14, fog_end=210, sun_at=72, daylight=0.66, stars=0.0, sunlight=0xE6D8A8, light=0x2C2B22,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='white_ash', chance=0.003)
c.biome('ribwood', grass=0x8E9C78, foliage=0xA9B296, water=0x8A8E6C, sky=0xBDBBA6, fog=0xD0CDB6, fog_end=190, particle='spore_blossom_air', chance=0.003, temp=0.6)
c.biome('spine_ridge', grass=0xA0A284, foliage=0xB4B496, water=0x8E8264, sky=0xC2BDA6, fog=0xD6D0B8, fog_end=260, particle='white_ash', chance=0.004, temp=0.5)
c.biome('marrow_fen', grass=0xA6A260, foliage=0xB6AE6A, water=0xD9A030, sky=0xCDBE96, fog=0xDACB9E, fog_end=150, particle='spore_blossom_air', chance=0.006, temp=0.8)
c.biome('knuckle_joint', grass=0xB8CCC4, foliage=0xC6D8D0, water=0x9CCAD0, sky=0xC4CCC4, fog=0xDCE4DC, fog_end=240, particle='cloud', chance=0.003, temp=0.4)

c.ground('old_bone', 'strata', 0xD4CAB0, accent=0xA89C80, second=0xEFE8D4)
c.ground('bone_bark', 'bark', 0x8A7C62, accent=0x5A5040, second=0xA7AE86)
c.ground('cancellous', 'crackle', 0xD8A84C, accent=0x9C6A28, second=0xF4D888)
c.ground('cartilage', 'ice', 0xBCD4D6, accent=0x86A6AC, second=0xE4F0F0)
c.ore('ossite', 0xFFFFFF, 'clump', 'crust', 'plate', host='bone_bark')
c.ore('ivorine', 0xF4D878, 'bar', 'twins', 'rod', host='cartilage')
c.ore('cartilage_opal', 0xA8EDE0, 'eye', 'shards', 'gem', host='cancellous')
c.icon('keystone_rib', 0xE4DABE, ['', '.....222222', '...2211111122', '..2111g222233', '.211122..3334', '.21122....344', '.2112g.....34', '.2123', '.2123g', '.2123', '.2123g', '..2234', '..2234', '..2334', '...334', '....44'],
       g=0x8E9C76)
c.food('marrow_jelly', 'jar', 0xD9A030, a=0xF4D07A, b=0xA06A20, c=0xEFE6CC)
c.food('lichen_cracker', 'tablet', 0xB4B294, a=0xCDCDB0, b=0x6E7C58, c=0x8A8A6E)

bone = c.mat('c40_bone', 'clay', 0xDDD3B8)
horn = c.mat('c40_horn', 'rock', 0xA8987A)
bark = c.mat('c40_bark', 'wood', 0x7A6C54)
mossm = c.mat('c40_moss', 'cloth', 0x8E9A78)
amber = c.mat('c40_amber', 'crystal', 0xDA9E2E)
cartm = c.mat('c40_cart', 'ice', 0xBCD6D6)
cord = c.mat('c40_cord', 'leather', 0x8A7A5C)


def along(points, y):
    """x of a curve through (x, y) points at a height."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        if y0 <= y <= y1:
            return x0 + (x1 - x0) * (y - y0) / (y1 - y0)
    return points[-1][0]


@model('heartwood_saber', grip=(8, 1), motion='greatsword')
def heartwood_saber(m):
    """A blade cut along a rib, so it curves the way a rib does, with the rings of the wood standing across it like the rungs of a ladder."""
    haft(m, -6, 4, 1.8, bark, cord, [(-5, -3), (0, 2)], cap=horn)
    m.box(5.2, 4, 7, 10.8, 5.4, 9, horn)
    for side in (-1, 1):
        m.beam((8 + side * 2.6, 4.7, 8), (8 + side * 4.6, 8.6, 8), 1.0, 1.6, horn)
        m.beam((8 + side * 4.6, 8.6, 8), (8 + side * 4.2, 10.6, 8), 0.7, 1.2, horn)
    pts = [(8, 5.4), (8.2, 11), (9.0, 18), (10.2, 25), (11.8, 30)]
    m.ribbon(pts, 3.6, 0.5, 1.4, bone, edge=amber, edge_width=0.45)
    for i in range(8):
        y = 8 + i * 3.0
        x = along(pts, y)
        w = 1.8 - i * 0.18
        m.box(x - w, y, 7.2, x + w, y + 0.7, 8.8, bark)
    m.box(7.6, 5.6, 7.6, 8.4, 11, 8.4, amber, glow=True)


@model('notch_axe', grip=(8, 0), motion='axe')
def notch_axe(m):
    """A haft of bark and a head that is one long rib bent into a crescent, with three notches already cut out of the back of it."""
    haft(m, -8, 20, 1.9, bark, cord, [(-7, -4), (5, 8)], cap=horn, bands=(15, 18), band=horn)
    m.arc(11.5, 20, 7.5, 150, 215, 3.0, 1.6, bone, taper=0.6)
    m.box(6.6, 16, 6.8, 9.4, 23.4, 9.2, bone)
    m.box(9.2, 17, 7.1, 10.4, 22.4, 8.9, horn)
    for y in (17.6, 19.6, 21.6):
        m.box(5.2, y, 7, 6.8, y + 0.9, 9, bark)
    m.beam((5.4, 18.6, 8), (2.4, 20.6, 8), 1.1, 1.4, amber)
    m.box(6.8, 19.4, 7.8, 8.6, 20.2, 8.2, amber, glow=True)


@model('marrow_needle', grip=(8, 1), motion='dagger')
def marrow_needle(m):
    """A hollow spike of bone with a little amber still in it, a loop of tendon for a grip and a cap you press with your thumb."""
    haft(m, -3, 5, 1.6, horn, cord, [(-2, 0), (2.4, 4.2)], cap=bone)
    m.box(6.2, 4.6, 7.2, 9.8, 5.8, 8.8, horn)
    m.cone(8, 5.8, 22, 1.5, 0.3, bone, steps=6, facets=8)
    m.box(7.6, 6.4, 7.6, 8.4, 15, 8.4, amber, glow=True)
    m.rbox(8, 2.2, 8, 0.7, 2.4, 0.7, amber, axis='z', angle=0)
    m.chain([(5.4, 0), (4.6, -1.6), (6, -3), (8, -2.6)], cord, link=1.6, thick=0.5)


bow('tine_bow', horn, bark, cord, accent=bone, glow=amber, length=38, style='recurve', string='white_wool')


@model('sapling_rod', grip=(8, 2), motion='staff')
def sapling_rod(m):
    """A staff with a pale shoot growing out of a clay cap at the top. It has put out two leaves that are really tines."""
    haft(m, -10, 16, 1.5, bark, cord, [(-9, -7), (5, 7)], cap=horn)
    m.cone(8, 14, 20, 3.2, 2.0, horn, steps=4, facets=8)
    m.path([(8, 19), (7.4, 23), (8.4, 27), (8, 31)], 1.2, 0.5, bone)
    m.beam((7.6, 23, 8), (3.8, 27, 8), 0.9, 0.9, bone)
    m.beam((8.2, 27, 8), (12.2, 31, 8), 0.9, 0.9, bone)
    m.crystal(8, 17.2, 20, 1.3, amber, tip=0.3, glow=True)
    m.box(3.2, 26.4, 7.6, 4.4, 27.8, 8.4, mossm)
    m.box(11.6, 30.4, 7.6, 12.8, 31.8, 8.4, mossm)


pickaxe('knocking_pick', bone, 'wood_birch', horn, accent=amber, length=22, style='curved')
toolaxe('ringsplitter', bone, 'wood_birch', horn, accent=amber, length=22, style='felling')
shovel('marrow_scoop', amber, 'wood_birch', horn, length=24, style='scoop')
hoe('lichen_scraper', bone, 'wood_birch', horn, length=24, style='hoe')
fishing_rod('sinew_rod', 'wood_birch', bone, horn, accent=amber, length=36, style='plain')

charm('knucklebone', bone, cord, accent=horn, style='tooth')
charm('sapwood_locket', amber, cord, accent=bark, style='disc')


@model('ring_plug', kind='block')
def ring_plug(m):
    m.cone(8, 1, 14, 2.8, 2.8, bone, steps=8, facets=10)
    for y in (3, 5.4, 7.8, 10.2, 12.6):
        m.cone(8, y, y + 0.8, 3.1, 3.1, bark, steps=1, facets=10)
    m.box(7.2, 14, 7.2, 8.8, 14.8, 8.8, horn)
    m.box(7.4, 1, 7.4, 8.6, 14, 8.6, amber, glow=True)
    m.box(4, 0, 5, 12, 1, 11, cord)


def antler(m, side, base, top=16.5, tint=None):
    """A branch of horn rising from a base point, forking twice, with a little moss where it forks."""
    tint = tint or horn
    bx, by = base
    m.beam((bx, by, 8), (bx + side * 2.4, by + 4.4, 8), 1.7, 1.7, tint)
    m.beam((bx + side * 2.4, by + 4.4, 8), (bx + side * 4.6, by + 8.4, 8), 1.3, 1.3, tint)
    m.beam((bx + side * 4.6, by + 8.4, 8), (bx + side * 4.0, by + 12, 8), 0.9, 0.9, tint)
    m.beam((bx + side * 2.4, by + 4.4, 8), (bx - side * 0.2, by + 8.2, 8), 1.0, 1.0, tint)
    m.beam((bx + side * 3.6, by + 6.6, 8), (bx + side * 7.2, by + 7.4, 8), 0.9, 0.9, tint)
    m.beam((bx + side * 4.6, by + 8.4, 8), (bx + side * 6.6, by + 11.4, 8), 0.8, 0.8, tint)
    m.box(bx + side * 2.0 - 0.8, by + 3.8, 7.2, bx + side * 2.0 + 0.8, by + 5, 8.8, mossm)


@model('boughcage_helmet', kind='worn', gui=ICON_VIEW)
def boughcage_helmet(m):
    m.box(1.0, 2.6, 1.0, 15.0, 11.6, 15.0, bone)
    m.box(0.6, 8.4, 0.5, 15.4, 9.8, 15.4, bark)
    m.box(1.4, 11.4, 1.4, 14.6, 12.2, 14.6, horn)
    # The face of a skull that has had a long time to forget the rest of itself: two sockets, a slit between them and a row of teeth.
    for x in (3.0, 9.6):
        m.box(x, 5.0, 0.2, x + 3.4, 8.4, 1.2, cord)
        m.box(x + 0.6, 5.6, 0.0, x + 2.8, 7.6, 0.4, amber, glow=True)
    m.box(7.2, 3.8, 0.4, 8.8, 7.4, 1.2, horn)
    for x in range(3, 13, 2):
        m.box(x, 2.6, 0.4, x + 1.2, 4.0, 1.2, bone)
    m.box(1.0, 2.6, 1.0, 2.0, 7, 15, horn)
    m.box(14.0, 2.6, 1.0, 15.0, 7, 15, horn)
    antler(m, -1, (3.4, 11.8))
    antler(m, 1, (12.6, 11.8))
    m.box(6.4, 11.8, 5, 9.6, 13.4, 11, mossm)


@model('boughcage_chestplate', kind='worn', gui=ICON_VIEW)
def boughcage_chestplate(m):
    m.box(4.2, 2.6, 5.6, 11.8, 13, 10.4, cord)
    m.box(3.8, 2.4, 5.4, 12.2, 3.8, 10.6, bark)
    # The ribs are on the outside. Each is a hoop of bone that stands off the body and meets its pair at the sternum in front and the spine behind.
    for i in range(6):
        y = 4.0 + i * 1.5
        reach = 3.2 + 0.5 * math.sin((i + 0.6) / 6 * math.pi) * 3.4
        for side in (-1, 1):
            m.beam((8 + side * 0.9, y, 4.4), (8 + side * (reach + 1.4), y + 0.3, 5.0), 1.0, 1.1, bone)
            m.beam((8 + side * (reach + 1.4), y + 0.3, 5.0), (8 + side * (reach + 1.2), y + 0.3, 8.0), 1.0, 1.1, bone)
            m.beam((8 + side * (reach + 1.2), y + 0.3, 8.0), (8 + side * 1.0, y, 11.4), 1.0, 1.1, bone)
    m.box(7.2, 3.4, 3.6, 8.8, 13.2, 4.6, horn)
    m.box(7.2, 3.4, 11.4, 8.8, 13.2, 12.4, horn)
    m.box(7.3, 7.4, 3.2, 8.7, 9.0, 4.0, amber, glow=True)
    # Horn grows up out of both shoulders and forks over the head.
    for side, x0, x1 in ((-1, 0.2, 4.0), (1, 12.0, 15.8)):
        m.box(x0, 9.4, 4.8, x1, 10.8, 11.2, bark)
        m.box(x0 + 0.4, 10.8, 5.4, x1 - 0.4, 11.6, 10.6, mossm)
        antler(m, side, ((x0 + x1) / 2, 11.4))


@model('boughcage_leggings', kind='worn', gui=ICON_VIEW)
def boughcage_leggings(m):
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, bark)
    m.box(7, 11.6, 5, 9, 13.8, 5.5, horn)
    for cx in (5.4, 10.6):
        m.box(cx - 2.3, 0.6, 5.4, cx + 2.3, 10.8, 10.6, cord)
        # A kneecap with a ridge across it and two bones laid down the shin.
        m.box(cx - 2.3, 3.6, 4.2, cx + 2.3, 8.4, 5.6, bone)
        m.box(cx - 1.4, 4.4, 3.8, cx + 1.4, 7.4, 4.4, horn)
        m.box(cx - 2.6, 6.2, 4.2, cx + 2.6, 6.9, 5.2, horn)
        m.box(cx - 1.6, 0.8, 4.6, cx - 0.6, 4.2, 5.4, bone)
        m.box(cx + 0.6, 0.8, 4.6, cx + 1.6, 4.2, 5.4, bone)
        m.box(cx - 0.3, 9, 4.4, cx + 0.3, 11, 5.2, amber, glow=True)
        m.box(cx - 2.4, 8.6, 5.2, cx + 2.4, 9.6, 10.8, mossm)


@model('boughcage_boots', kind='worn', gui=ICON_VIEW)
def boughcage_boots(m):
    for cx in (4.6, 11.4):
        m.box(cx - 2.6, 0.6, 3.2, cx + 2.6, 1.8, 12.3, bone)
        m.box(cx - 2.2, 1.8, 5.4, cx + 2.2, 8.2, 11.2, bark)
        # Three toes spread like a hoof's, each a point of horn.
        for dx in (-1.8, 0, 1.8):
            m.beam((cx + dx * 0.6, 1.2, 4.4), (cx + dx * 1.2, 1.2, 0.4), 1.5, 1.2, horn)
        m.box(cx - 2.4, 8.2, 5.0, cx + 2.4, 9.4, 11.6, horn)
        m.box(cx - 0.4, 2.4, 2.8, cx + 0.4, 3.4, 3.2, amber, glow=True)


# Horn branches worn down the back: a trunk along the hinge and boughs that fork out to the side and down.
def _antler_shape():
    grid = [['.'] * 10 for _ in range(20)]

    def mark(x, y):
        if 0 <= x < 10 and 0 <= y < 20:
            grid[y][x] = '#'

    def line(a, b, thick=1):
        n = max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 2
        for i in range(n + 1):
            x = a[0] + (b[0] - a[0]) * i / max(1, n)
            y = a[1] + (b[1] - a[1]) * i / max(1, n)
            for t in range(thick):
                mark(round(x), round(y) + t)

    for y in range(20):
        mark(0, y)
        mark(1, y) if y < 17 else None
    line((1, 1), (9, 4), 2)
    line((1, 7), (9, 10), 2)
    line((1, 13), (8, 17), 2)
    for a, b in (((4, 2), (6, 0)), ((7, 3), (9, 0)), ((4, 8), (5, 5)), ((8, 9), (9, 6)), ((4, 14), (5, 11)), ((7, 16), (9, 13)), ((2, 18), (4, 19))):
        line(a, b)
    return [''.join(row) for row in grid]


copykit.armor_tool.WING_SHAPES['antler'] = _antler_shape()


@armor('boughcage')
def boughcage(s):
    """A bone helm with sockets that glow a little and horn growing out of the temples. A ribcage on the outside of the chest, hoops standing
    off the body over a dark lining, with a second set of horn branching down the back like a cloak of bare boughs."""
    s.ramp('bone', ['F4EEDC', 'DDD2B6', 'B3A586', '7A6E54'], 'RrsS')
    s.ramp('bark', ['A09478', '7E7258', '5C523E', '3A3226'], 'BbcC')
    s.ramp('moss', ['B5BC9A', '8E9A76', '667253', '434D38'], 'MmnN')
    s.ramp('amber', ['F4D488', 'D9A030', 'A06A18'], 'AaY')
    s.dot('L', 0xFFE8A8)
    s.dot('K', 0x1E1A12)

    h = s.head
    h.shade('bone')
    h.map('f', ['BbBBBBbc', 'RRRRRRRs', 'RrRRRRrs', 'RKKRRKKs', 'RKLRRLKs', 'RRRKKRRs', 'RrRRRRrs', 'RsRsRsRs'])
    h.map('r', ['BbBBBBbc', 'RRRRRRRs', 'RrRRRRrs', 'RRRrRRrs', 'RRRRrRrs', 'RRsRRRss', 'RsRRRsss', 'sSsSSsSs'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['BbBBBBbc', 'RRRRRRRs', 'RrRRRRrs', 'RRRrRRrs', 'RRrRRRss', 'RRRRrRss', 'RsRRRsss', 'sSsSSsSs'])
    h.map('t', ['bBbBBbBc', 'BbBbbBbc', 'RRRRRRrs', 'RRrRRRRs', 'RRRRRrRs', 'RrRRRRRs', 'RRRRRRrs', 'sSsSSsSs'])
    for face in 'frbl':
        s.hat.map(face, ['..Mm..Mn', '.......m', '........', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['........', '..Mm....', '.MmMn...', '..mM.Mm.', '.....mMn', '..Mn..m.', '.mMm....', '........'])

    b = s.body
    b.shade('bark')
    b.map('f', ['BbBBBBbc'] + ['cCcCCcCC'] * 10 + ['BbBBBBbc'])
    # Hoops: each rib arcs out from the sternum, drops at the side and ends in a point. They are laid on the dark lining so the gaps are black.
    for k in range(5):
        y = 1 + k * 2
        b.hline('f', y, 0, 7, 'R')
        b.hline('f', y + 1, 0, 7, 's')
        b.put('f', 0, y + 1, 'c')
        b.put('f', 7, y + 1, 'c')
    b.vline('f', 3, 0, 11, 'R')
    b.vline('f', 4, 0, 11, 'r')
    b.rect('f', 3, 5, 4, 6, 'A')
    b.put('f', 3, 5, 'L')
    b.map('b', ['RrRRRRrS'] + ['CcCcCcCc', 'CRrRRrRC', 'CcCRRcCc', 'CRrRRrRC', 'CcCRRcCc', 'CRrRRrRC', 'CcCRRcCc', 'CRrRRrRC', 'CcCRRcCc', 'CRrRRrRC'] + ['RrRRRRrS'])
    for face in 'rl':
        b.map(face, ['RrrS'] + ['BbbC', 'RrsS', 'BbbC', 'RrsS', 'BbbC', 'RrsS', 'BbbC', 'RrsS', 'BbbC', 'RrsS'] + ['RrrS'])
    b.map('t', ['RrRRRRrS', 'BBBBBBBb', 'BbBBBBBb', 'cCcCCcCC'])
    a = s.arm
    a.shade('bark')
    for face in 'frbl':
        a.map(face, ['MmnN', 'BbbC', 'RrsS', 'BbbC', 'BbbC', 'RrsS', 'BbbC', 'BbbC', 'RrsS', 'BbbC', 'RrrS', 'cCcC'])
    a.map('t', ['MmnN', 'MmnN', 'RRrS', 'cCCc'])
    w = s.waist
    w.shade('bark')
    for face in 'fb':
        w.map(face, ['RrRRRRrS', 'BbBRRBbC', 'BbBBBBbC', 'RRRRRRRr', 'BbBBBBcc', 'cCcCCcCc'], y=6)
    w.map('r', ['RrrS', 'BbbC', 'BbbC', 'RrsS', 'BbbC', 'cCCc'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('bark')
    for face in 'frbl':
        g.map(face, ['RrrS', 'BbbC', 'BbbC', 'BbbC', 'BbbC', 'RrrS', 'RRrS', 'RrrS', 'BbbC', 'BbbC', 'BbbC', 'cCCc'])
    g.hline('f', 5, 0, 3, 'S')
    f = s.foot
    f.shade('bark')
    for face in 'frbl':
        f.map(face, ['RrrS', 'BbbC', 'RrsS', 'BbbC', 'BbbC', 'sSSs'], y=6)
    f.map('f', ['RrrS', 'BAAC', 'RrsS', 'BbbC', 'BbbC', 'sSSs'], y=6)
    f.map('u', ['sSSs', 'sbbs', 'sbbs', 'sSSs'])

    wings(s, 'bark', 'antler', lining='moss', edge='bone')
    k = s.wing
    for y in range(0, 20):
        k.put('b', 0, y, 'R')
        k.put('b', 1, y, 'r') if y < 17 else None


# Who is still out there.

@humanoid('bonewood_surveyor')
def surveyor(s):
    """A Division surveyor in a long grey coat with bone coming up through the seams, a flat cap with two stumps of antler through it and a
    strip of white tape wound round one arm."""
    s.ramp('coat', ['A8A890', '86866E', '626252', '3E3E34'], 'CcdD')
    s.ramp('bone', ['F4EEDC', 'DDD2B6', 'B3A586'], 'RrS')
    s.ramp('skin', ['D8CDB4', 'B8AC92', '8C8068'], 'Hhj')
    s.ramp('moss', ['A8B48E', '7E8C66', '566245'], 'MmN')
    s.cover('coat')
    for x in (1, 3, 5):
        s.body.vline('f', x, 1, 10, 'R')
        s.body.vline('f', x + 1, 2, 9, 'r')
    s.body.rect('f', 0, 0, 7, 1, 'M')
    s.body.rect('f', 0, 11, 7, 11, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['MmMm', 'CcdD', 'RrRr', 'RrRr', 'CcdD', 'RrRr', 'CcdD', 'CcdD', 'CcdD', 'CcdD', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 5.2, 0, 9.6, 1.6, 9.6, '626252')
    k.at(0, 4.4, -5.2, 9.6, 0.8, 2.6, '3E3E34')
    for sign in (-1, 1):
        k.at(sign * 2.4, 7.6, 0, 1.6, 3.4, 1.6, 'F4EEDC')
        k.at(sign * 3.2, 9.6, 0, 1.0, 2.4, 1.0, 'DDD2B6', rot=('z', sign * -24))
    k.at(0, 3.8, 5.2, 3.4, 1.2, 1.0, 'A8B48E')


@humanoid('bonewood_gleaner')
def gleaner(s):
    """A thin archer grown over from the back: moss down the spine, a tall rack of antler on the head and a beard of grey lichen."""
    s.ramp('bone', ['F4EEDC', 'DDD2B6', 'B3A586', '7A6E54'], 'RrsS')
    s.ramp('moss', ['B5BC9A', '8E9A76', '667253', '434D38'], 'MmnN')
    s.cover('bone')
    for part in (s.body, s.arm, s.leg):
        part.shade('bone')
    for y in (1, 3, 5, 7, 9):
        s.body.hline('f', y, 1, 7, 'S').hline('f', y + 1, 1, 7, 'R')
    s.body.vline('f', 4, 0, 11, 'r')
    s.body.rect('b', 1, 0, 6, 11, 'M')
    s.body.rect('b', 2, 2, 5, 8, 'm')
    s.arm.shade('bone', tone=1)
    s.leg.shade('bone', tone=2)
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'S').rect('f', 5, 3, 7, 4, 'S').rect('f', 2, 6, 6, 7, 'M')
    k = s.kit
    for sign in (-1, 1):
        k.at(sign * 2.0, 6.2, 0, 1.4, 4.4, 1.4, 'DDD2B6')
        k.at(sign * 3.6, 9.4, 0, 1.1, 4.0, 1.1, 'DDD2B6', rot=('z', sign * -22))
        k.at(sign * 5.0, 12.2, 0, 0.9, 3.0, 0.9, 'F4EEDC', rot=('z', sign * -36))
        k.at(sign * 2.8, 11.0, 0, 0.8, 2.6, 0.8, 'F4EEDC', rot=('z', sign * 18))
    k.at(0, -4.2, -3.6, 5.2, 3.4, 1.6, '8E9A76')
    k.at(0, -6.4, -3.4, 3.2, 2.0, 1.4, '667253')


@humanoid('bonewood_searcher')
def searcher(s):
    """The one that kept looking: a bone mask for a face, a rack of horn as wide as its shoulders and a coat that has all but turned to bark."""
    s.ramp('bark', ['A09478', '7E7258', '5C523E', '3A3226'], 'BbcC')
    s.ramp('bone', ['F4EEDC', 'DDD2B6', 'B3A586'], 'RrS')
    s.ramp('moss', ['A8B48E', '7E8C66', '566245'], 'MmN')
    s.cover('bark')
    s.body.rect('f', 0, 0, 7, 3, 'R')
    for y in (1, 2):
        s.body.hline('f', y, 0, 7, 'r')
    s.body.rect('f', 2, 5, 5, 10, 'M')
    s.body.vline('f', 3, 4, 11, 'R')
    s.arm.shade('bark', tone=1)
    s.leg.shade('bark', tone=2)
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'C').rect('f', 5, 3, 7, 4, 'C').hline('f', 6, 2, 6, 'S').hline('f', 7, 1, 6, 'r')
    k = s.kit
    for sign in (-1, 1):
        k.at(sign * 3.0, 5.6, 0, 1.6, 4.0, 1.6, 'DDD2B6')
        k.at(sign * 5.2, 8.6, 0, 1.4, 4.6, 1.4, 'DDD2B6', rot=('z', sign * -30))
        k.at(sign * 8.4, 11.6, 0, 1.2, 4.2, 1.2, 'F4EEDC', rot=('z', sign * -46))
        k.at(sign * 11.0, 13.4, 0, 1.0, 3.2, 1.0, 'F4EEDC', rot=('z', sign * -60))
        k.at(sign * 6.6, 11.6, 0, 1.0, 3.0, 1.0, 'F4EEDC', rot=('z', sign * 12))
    k.at(0, 4.8, 0, 9.4, 1.4, 9.4, '566245')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(old='cc:old_bone', bark='cc:bone_bark', spongy='cc:cancellous', cart='cc:cartilage', moss='pale_moss_block', mosscar='pale_moss_carpet', horn='bone_block[axis=y]',
           hornx='bone_block[axis=x]', hornz='bone_block[axis=z]', honey='honey_block', amberg='orange_stained_glass', amberp='orange_stained_glass_pane', planks='pale_oak_planks',
           log='stripped_pale_oak_log[axis=y]', beam='stripped_pale_oak_log[axis=x]', beamz='stripped_pale_oak_log[axis=z]', fence='pale_oak_fence', slab='pale_oak_slab[type=bottom]',
           slabt='pale_oak_slab[type=top]', dark='dark_oak_planks', wool='white_wool', grey='light_gray_wool', carpet='white_carpet', lamp='lantern', hang='lantern[hanging=true]',
           glow='shroomlight', barrel='barrel[facing=up]', chain='iron_chain[axis=y]', bars='iron_bars', iron='iron_block', rod='lightning_rod', shelf='brown_mushroom_block',
           stem='mushroom_stem', calcite='calcite', black='black_concrete', ladder='ladder[facing=south]', pane='glass_pane', table='cartography_table', books='bookshelf',
           bell='bell[attachment=ceiling,facing=north]', composter='composter', pot='decorated_pot')

camp = c.build('bonewood_survey_camp', (33, 18, 33), 'the survey camp: two tents under a standing rib, a tape laid along the ground to measure it and a post at each stake',
               stair='pale_oak_stairs[facing=east]', stairw='pale_oak_stairs[facing=west]', stairn='pale_oak_stairs[facing=south]', stairs='pale_oak_stairs[facing=north]',
               bedf='white_bed[facing=north,part=foot]', bedh='white_bed[facing=north,part=head]', **PAL)
camp.fill(0, 0, 0, 32, 0, 32, ['bark', 'bark', 'moss', 'old', 'spongy'])
# Three ribs stand in a row across the camp, thick at the foot and thin at the top. The middle one has the tape laid along its side.
for z in (4, 16, 28):
    camp.arc(16, 0, z, 14.5, 4, 176, 'old', axis='z', thick=1.4)
    camp.arc(16, 0, z, 13.4, 6, 174, 'horn', axis='z', thick=0.5)
for a in range(15, 166, 15):
    r = math.radians(a)
    camp.line((16 + 14.5 * math.cos(r), 14.5 * math.sin(r), 4), (16 + 14.5 * math.cos(r), 14.5 * math.sin(r), 28), 'old')
camp.set(16, 14, 16, 'lamp')
camp.fill(16, 11, 16, 16, 13, 16, 'chain')
camp.set(16, 10, 16, 'hang')


def tent(b, x0, z0, length, a, c2):
    """A tent with its ridge along z: nine wide and five high, door at the near end, two cots and a lamp."""
    for z in range(z0, z0 + length):
        role = a if (z // 2) % 2 else c2
        for y in range(1, 5):
            b.set(x0 + y - 1, y, z, role)
            b.set(x0 + 9 - y, y, z, role)
        b.set(x0 + 4, 5, z, 'fence')
    for z in (z0, z0 + length - 1):
        for y in range(1, 5):
            for x in range(x0 + y, x0 + 9 - y):
                b.set(x, y, z, 'wool')
    for y in range(1, 4):
        b.fill(x0 + 3, y, z0, x0 + 5, y, z0, 'air') if y < 3 else None
    b.fill(x0 + 1, 0, z0 + 1, x0 + 7, 0, z0 + length - 2, 'planks')
    for side in (x0 + 2, x0 + 6):
        b.fill(side, 1, z0 + 2, side, 1, z0 + 4, 'slab').fill(side, 2, z0 + 2, side, 2, z0 + 4, 'carpet')
    b.set(x0 + 4, 1, z0 + length - 3, 'barrel').set(x0 + 4, 2, z0 + length - 3, 'lamp')


tent(camp, 3, 4, 8, 'wool', 'grey')
tent(camp, 21, 20, 8, 'grey', 'wool')
# The tape: laid on the ground along the middle rib, a stake every four paces with a lamp on every other one.
camp.fill(1, 1, 16, 31, 1, 16, 'carpet')
for i, x in enumerate(range(2, 31, 4)):
    camp.fill(x, 1, 15, x, 2, 15, 'horn')
    if i % 2 == 0:
        camp.set(x, 3, 15, 'lamp')
# The instrument: three legs and a barrel of brass tubing on top. It faces the end of the rib.
camp.fill(24, 1, 8, 24, 3, 8, 'fence').fill(23, 1, 7, 23, 2, 7, 'fence').fill(25, 1, 7, 25, 2, 7, 'fence').fill(24, 1, 10, 24, 2, 10, 'fence')
camp.set(24, 4, 8, 'iron').set(24, 5, 8, 'rod').set(24, 4, 9, 'bars')
# The plan table and a stack of what has been measured.
camp.fill(8, 1, 22, 11, 1, 22, 'table').fill(8, 1, 24, 11, 1, 24, 'books')
camp.set(9, 2, 22, 'lamp')
camp.fill(27, 1, 4, 29, 1, 4, 'barrel').fill(27, 2, 4, 28, 2, 4, 'barrel')
camp.litter(2, 2, 30, 30, 'mosscar', 0.05).swap('wool', 'moss', 0.05, seed=3)
camp.loot(26, 1, 23, 'west').loot(14, 1, 7, 'south', kind='barrel')
camp.stand(12, 1, 17, yaw=160, look='boughcage')
camp.note(10, 2, 22, 'Tape Log', 'Rib 41 to rib 42: 17.0 m. Rib 42 to rib 43: 17.0 m. A month of this and we have not found either end. The tape is the only thing here that agrees with itself.',
          'Day 90. Rib 41 is now rib 38. Somebody renumbered the stakes. Nobody admits it. The stakes are bone now and nobody put them in.', facing='south')

press = c.build('bonewood_marrow_press', (27, 24, 27), 'the marrow press: a screw press over a vat, built to pull amber out of the rock for fuel, with four more vats piped in and a store at the back',
                stair='pale_oak_stairs[facing=east]', stairs='pale_oak_stairs[facing=south]', **PAL)
press.fill(0, 0, 0, 26, 0, 26, ['spongy', 'spongy', 'old', 'bark'])
press.disc(13, 0, 13, 9.4, 'old').disc(13, 0, 13, 8, 'spongy')
# The press: four posts and two beams across the top, a screw of bone with a thread that goes all the way up and a plate that comes down on the vat.
for x, z in ((6, 6), (20, 6), (6, 20), (20, 20)):
    press.fill(x, 1, z, x, 15, z, 'log')
press.fill(6, 15, 6, 20, 15, 6, 'beam').fill(6, 15, 20, 20, 15, 20, 'beam').fill(6, 16, 13, 20, 16, 13, 'beam').fill(13, 15, 6, 13, 15, 20, 'beamz')
press.fill(13, 2, 13, 13, 15, 13, 'horn')
for y in range(3, 15):
    ang = y * 0.95
    press.set(13 + round(2 * math.cos(ang)), y, 13 + round(2 * math.sin(ang)), 'hornx').set(13 + round(2 * math.cos(ang + 3.14)), y, 13 + round(2 * math.sin(ang + 3.14)), 'hornz')
press.disc(13, 4, 13, 4.4, 'planks').disc(13, 5, 13, 2.2, 'old')
# The vat under it: a ring of old bone with the amber standing in it up to the lip.
press.tower(13, 1, 2, 13, 6.2, 'old', inside='honey')
press.disc(13, 3, 13, 6.4, 'cart', inner=5.4)
# Lever bar and its weight.
press.fill(13, 13, 13, 25, 13, 13, 'beam').fill(25, 8, 13, 25, 12, 13, 'chain').fill(24, 5, 12, 26, 7, 14, 'barrel')
# Four more vats, each with a glass lid, and a pipe from each into the big one.
for x, z in ((3, 3), (23, 3), (3, 23)):
    press.tower(x, 1, 3, z, 2.8, 'old', inside='honey')
    press.disc(x, 4, z, 2.8, 'amberg')
    press.line((x, 3, z), (13 + (3 if x < 13 else -3), 3, 13 + (3 if z < 13 else -3)), 'bars')
# A trough runs across the floor from the big vat to the door, shining.
press.fill(13, 0, 20, 13, 0, 26, 'honey')
for z in range(21, 26, 2):
    press.set(12, 1, z, 'lamp').set(14, 1, z, 'lamp')
# The store: three walls of pale planks and a flat roof, with jars of the stuff inside.
press.walls(15, 1, 17, 25, 5, 25, 'planks')
press.fill(15, 6, 17, 25, 6, 25, 'beam').fill(16, 6, 18, 24, 6, 24, 'slab')
press.fill(17, 1, 17, 19, 3, 17, 'air')
for x in (16, 18, 20, 22, 24):
    press.set(x, 1, 24, 'pot').set(x, 1, 22, 'barrel')
press.set(20, 4, 21, 'hang')
press.fill(15, 1, 18, 15, 3, 21, 'bars')
press.litter(1, 1, 25, 25, 'mosscar', 0.04).swap('planks', 'moss', 0.06, seed=2)
press.loot(23, 1, 24, 'west').loot(8, 1, 12, 'east', kind='barrel')
press.stand(10, 1, 22, yaw=200, look='boughcage')
press.note(12, 1, 14, 'Press Ledger', 'Yield: 40 litres a day. Amber and clean burning and it keeps for years. Sold ahead to three Divisions and none of them have asked where it comes from.',
           'The vats are full again in the morning. We stopped asking where from. It is better not to have that on file.', facing='north')

look = c.build('bonewood_lookout', (15, 44, 15), 'the lookout: a tower of lashed pale timber that climbs through the ribs to see over them, with a cabin at the top where the survey counted',
               stair='pale_oak_stairs[facing=east]', stairw='pale_oak_stairs[facing=west]', stairs='pale_oak_stairs[facing=north]', stairn='pale_oak_stairs[facing=south]',
               bedf='white_bed[facing=north,part=foot]', bedh='white_bed[facing=north,part=head]', **PAL)
look.fill(0, 0, 0, 14, 0, 14, ['bark', 'old', 'moss'])
look.disc(7, 0, 7, 6.4, 'old')
# Four legs that lean in as they rise, braced by crosses on every third level and tied back to the ground by iron.
for y in range(1, 36):
    inset = 0 if y < 12 else 1 if y < 24 else 2
    for x, z in ((3 + inset, 3 + inset), (11 - inset, 3 + inset), (3 + inset, 11 - inset), (11 - inset, 11 - inset)):
        look.set(x, y, z, 'log')
for lo, hi, inset in ((1, 11, 0), (12, 23, 1), (24, 35, 2)):
    a, b = 3 + inset, 11 - inset
    look.line((a, lo, a), (b, hi, a), 'fence').line((b, lo, a), (a, hi, a), 'fence').line((a, lo, b), (b, hi, b), 'fence').line((b, lo, b), (a, hi, b), 'fence')
    look.line((a, lo, a), (a, hi, b), 'fence').line((a, lo, b), (a, hi, a), 'fence').line((b, lo, a), (b, hi, b), 'fence').line((b, lo, b), (b, hi, a), 'fence')
    look.fill(a, hi, a, b, hi, a, 'beam').fill(a, hi, b, b, hi, b, 'beam').fill(a, hi, a, a, hi, b, 'beamz').fill(b, hi, a, b, hi, b, 'beamz')
for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
    look.line((x, 1, z), ((3 if x == 0 else 11), 10, (3 if z == 0 else 11)), 'bars')
# A ladder up the south face, platforms at each stage with a rail, and the cabin on top.
for y in range(1, 36):
    look.set(7, y, 12, 'ladder')
look.fill(7, 1, 11, 7, 35, 11, 'planks')
for y, inset in ((12, 1), (24, 2)):
    a, b = 3 + inset, 11 - inset
    look.fill(a, y, a, b, y, b, 'planks').fill(7, y, 11, 7, y, 12, 'air')
    look.fill(a, y + 1, a, b, y + 1, a, 'fence').fill(a, y + 1, b, b, y + 1, b, 'fence').fill(a, y + 1, a, a, y + 1, b, 'fence').fill(b, y + 1, a, b, y + 1, b, 'fence')
    look.set(7, y + 1, 12, 'air').set(7, y + 1, 11, 'air')
look.set(5, 13, 5, 'barrel').set(9, 13, 9, 'lamp').set(9, 25, 5, 'barrel').set(5, 25, 9, 'lamp')
look.fill(5, 36, 5, 9, 36, 9, 'planks')
look.walls(4, 37, 4, 10, 40, 10, 'planks')
look.fill(4, 41, 4, 10, 41, 10, 'beam').fill(5, 41, 5, 9, 41, 9, 'slab')
look.fill(7, 37, 10, 7, 38, 10, 'air')
for x in (5, 9):
    look.fill(x, 38, 4, x, 39, 4, 'pane').fill(x, 38, 10, x, 39, 10, 'pane')
look.fill(4, 38, 7, 4, 39, 7, 'pane').fill(10, 38, 7, 10, 39, 7, 'pane')
look.fill(7, 42, 7, 7, 43, 7, 'fence').set(7, 44, 7, 'rod')
look.fill(5, 37, 6, 5, 37, 8, 'table').set(5, 38, 7, 'lamp')
look.fill(9, 37, 5, 9, 37, 6, 'slab').fill(9, 38, 5, 9, 38, 6, 'carpet')
look.set(7, 40, 6, 'hang').set(8, 37, 8, 'barrel')
look.litter(5, 5, 9, 9, 'mosscar', 0.12, y=37).swap('planks', 'moss', 0.06, seed=4)
look.loot(8, 37, 9, 'north')
look.stand(6, 37, 6, yaw=30, look='boughcage')
look.note(5, 38, 7, 'Lookout Log', 'From the top we count 212 ribs to the north and 190 to the south. The head is past the end of one of them. We flipped a coin and it came down on its edge.',
          'Day 300. Climbed the rib to see where it ends. It does not end. I mean it is the same rib. It is the same rib every time.', facing='east')

boss = c.build('bonewood_hollow', (55, 38, 55), 'the hollow: the middle of the ribcage, a round floor ringed like a cut trunk and a cage of ribs crossing overhead, where the survey found nothing at all',
               **PAL)
boss.fill(0, 0, 0, 54, 0, 54, ['bark', 'old', 'moss'])
# A floor of rings. The rings are the years of whatever grew here and there are a great many of them.
for x in range(55):
    for z in range(55):
        d = math.hypot(x - 27, z - 27)
        if d <= 26:
            ring = int(d / 2.5)
            boss.set(x, 0, z, 'old' if ring % 2 == 0 else 'bark' if ring % 5 else 'spongy')
boss.disc(27, 0, 27, 2.2, 'spongy').set(27, 0, 27, 'glow')
boss.disc(27, 0, 27, 26.6, 'horn', inner=25.6)
# The cage: ribs crossing over the middle in both directions, each thick at the foot and thin at the top.
for off in (-18, -9, 0, 9, 18):
    r = math.sqrt(26.5 ** 2 - off ** 2)
    boss.arc(27, 0, 27 + off, r, 4, 176, 'old', axis='z', thick=1.3)
    boss.arc(27 + off, 0, 27, r, 4, 176, 'old', axis='x', thick=1.3)
for off in (-18, -9, 0, 9, 18):
    r = math.sqrt(25.5 ** 2 - off ** 2)
    boss.arc(27, 0, 27 + off, r, 8, 172, 'horn', axis='z', thick=0.5)
# Eight vertebrae stand round the edge, each a stack of discs with the processes out of the sides, moss on the top ones.
for k in range(8):
    ang = math.radians(k * 45 + 22)
    px, pz = 27 + 23.4 * math.cos(ang), 27 + 23.4 * math.sin(ang)
    for i in range(7):
        boss.disc(px, 1 + i * 2, pz, 2.8 - (i % 2) * 0.7, 'old' if i % 2 == 0 else 'horn')
        boss.disc(px, 2 + i * 2, pz, 1.6, 'bark')
    boss.disc(px, 15, pz, 3.2, 'moss')
    boss.set(px, 16, pz, 'lamp')
# Marrow in sockets in the floor, lit.
for az in range(0, 360, 30):
    r = math.radians(az)
    boss.set(27 + 19 * math.cos(r), 0, 27 + 19 * math.sin(r), 'glow')
    boss.ball(27 + 21.6 * math.cos(r), 1.2, 27 + 21.6 * math.sin(r), 1.3, 'amberg')
# The canal: the way in and the way down, a round passage through a row of vertebrae at the south.
boss.fill(23, 1, 46, 31, 7, 54, 'old').fill(24, 1, 46, 30, 5, 54, 'air').fill(25, 6, 46, 29, 6, 54, 'air')
for z in range(47, 55, 2):
    boss.fill(23, 1, z, 23, 7, z, 'horn').fill(31, 1, z, 31, 7, z, 'horn').fill(23, 7, z, 31, 7, z, 'horn')
boss.fill(26, 1, 45, 28, 1, 47, 'old').fill(25, 1, 47, 29, 1, 47, 'spongy').set(27, 5, 50, 'hang').set(25, 1, 51, 'glow').set(29, 1, 51, 'glow')
boss.litter(3, 3, 51, 51, 'mosscar', 0.04).swap('old', 'moss', 0.05, seed=5)
boss.loot(27, 1, 40, 'north').loot(14, 1, 36, 'east')
boss.stand(38, 1, 18, yaw=225, look='boughcage')
boss.note(27, 1, 38, 'Last Entry', 'We found the middle. It is hollow. Somebody has to go in and check the heart is not here either. It is my turn.',
          'It is not here. There is a light but nothing is lit. Do not stand still in here. It is gentle about it and then it is not.', facing='north')
boss.lair((27, 1, 27), (27, 1, 50))
