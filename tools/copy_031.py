"""Copy 31, True North: black iron sand, lodestone islands and a field that every compass in the Division obeyed. Dusk blue, needle red and pale, with iron grey under all of it."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('31')
c.world(sky=0x4A5878, fog=0x7C86A4, clouds=0xC0C8DC, cloud_height=300, fog_end=330, sun_at=84, daylight=0.55, stars=0.7, sunlight=0xF4D8C8, light=0x2A2E3C,
        music='minecraft:music.game', particle='electric_spark', chance=0.001)
c.biome('blacksand_spikes', grass=0x3A3E4A, water=0x5A6A8C, sky=0x46547A, fog=0x6A7494, particle='electric_spark', chance=0.003, temp=0.5)
c.biome('lode_reach', grass=0x5A6478, water=0x6A7EA8, sky=0x7684B0, fog=0x9AA6C8, particle='end_rod', chance=0.002, temp=0.6)
c.biome('pole_domains', grass=0x7A4A4C, water=0x5878B8, sky=0x6A5A7C, fog=0x8A7088, fog_end=240, particle='wax_off', chance=0.004, temp=0.7)
c.biome('the_null', grass=0xD8D6D0, water=0xC8CCD8, sky=0xB8BCC8, fog=0xD4D6DE, fog_end=120, particle='white_ash', chance=0.004, temp=0.4)

c.ground('lode_sand', 'sand', 0x2A2C33, accent=0x7A7E8C)
c.ground('lode_rock', 'ribs', 0x474A52, accent=0x8A8E9C)
c.ground('pole_slate', 'strata', 0x7A7F8C, accent=0xC24A3A, second=0x4A78C4)
c.ground('null_chalk', 'speckle', 0xE4E2DA, accent=0xB8B6AE, second=0xFFFFFF)
c.ore('lodestar', 0xE0B060, 'star', 'block', 'star', host='lode_rock')
c.ore('blacksand_iron', 0x8E96A8, 'flake', 'flakes', 'ingot', host='lode_sand')
c.ore('polarite', 0xD85A48, 'bar', 'twins', 'gem', host='pole_slate')
c.ore('driftsteel', 0xB8D4F4, 'ring', 'beads', 'disc', host='lode_rock')


def needle_rows():
    """The part: a needle lying on the diagonal, pale in its lower half and red in its upper, with a pin through the middle."""
    grid = [['.'] * 16 for _ in range(16)]
    for t in range(1, 16):
        half = 0.4 + 1.7 * min(t, 16 - t) / 8
        for d in range(-3, 4):
            if abs(d) <= half:
                x, y = t + d, 15 - t + d
                if 0 <= x < 16 and 0 <= y < 16:
                    edge = abs(d) > half - 0.9
                    grid[y][x] = ('s' if edge else 'r') if t >= 8 else ('4' if edge else '1' if d <= 0 else '2')
    for x, y in ((7, 8), (8, 7), (8, 8), (7, 7)):
        grid[y][x] = 'k'
    return [''.join(row) for row in grid]


c.icon('true_needle', 0xE8E2D4, needle_rows(), r=0xD8503C, s=0x8A2A1E, k=0x2A2A30)
c.food('ferrous_porridge', 'bowl', 0x8A8E96, a=0x9EA2AA, b=0xC4C8D0, c=0x4A4C54)
c.food('marching_loaf', 'loaf', 0xB89870, a=0xE8D0A0, b=0x7A5A38, c=0x4A4C54)

iron = c.mat('c31_iron', 'metal', 0x6B6F7A)
steel = c.mat('c31_steel', 'metal', 0xB5BCC8)
copper = c.mat('c31_copper', 'metal', 0xC07C48)
red = c.mat('c31_red', 'enamel', 0xC2402E)
pale = c.mat('c31_pale', 'enamel', 0xE8E2D4)
lode = c.mat('c31_lode', 'rock', 0x454850)
sandm = c.mat('c31_sand', 'rock', 0x24262C)
leather = c.mat('c31_leather', 'leather', 0x4A3A30)
field = c.mat('c31_field', 'energy', 0x7FB0FF)


@model('bearing_blade', grip=(8, 0), motion='greatsword')
def bearing_blade(m):
    """A compass needle grown into a sword: a long lozenge with the pale half below and the red half above, a pin through its widest
    point and a compass ring for a guard."""
    haft(m, -8, 5, 1.7, leather, steel, [(-6, -2)], cap=iron)
    m.ring(8, 7.2, 3.4, 0.8, 1.8, steel, segs=12)
    m.box(6.2, 5.2, 7.2, 9.8, 6.4, 8.8, iron)
    m.blade(8.0, 17.0, 1.2, 5.2, 1.1, pale, steps=5, edge=steel)
    m.blade(17.0, 31.0, 5.2, 0.5, 1.1, red, steps=7, edge=steel)
    m.cone(8, 16.2, 18.0, 1.0, 1.0, iron, steps=1, facets=8)
    m.box(7.7, 9, 7.55, 8.3, 16, 8.45, field, glow=True)
    m.box(7.7, 18, 7.55, 8.3, 26, 8.45, field, glow=True)


@model('gauss_pike', grip=(8, 6), motion='polearm')
def gauss_pike(m):
    """A bare iron shaft with three copper rings hung on nothing, each a hand's width off the metal, and a steel point at the top."""
    m.box(7.2, -12, 7.2, 8.8, 25, 8.8, iron)
    for y in (2, 11, 20):
        m.ring(8, y, 3.4, 1.0, 1.0, copper, segs=12, plane='xz')
        m.ring(8, y + 1.6, 3.0, 0.5, 0.5, steel, segs=12, plane='xz')
    m.box(6.6, -14, 6.6, 9.4, -11, 9.4, lode)
    m.box(7.5, -8, 7.5, 8.5, -2, 8.5, leather)
    m.crystal(8, 25, 30.6, 1.5, steel, tip=0.15, facets=4)
    m.box(7.7, 4, 7.7, 8.3, 9, 8.3, field, glow=True)
    m.box(7.7, 13, 7.7, 8.3, 18, 8.3, field, glow=True)


bow('polar_bow', red, iron, steel, accent=pale, glow=field, length=36, style='recurve', string='white_wool')


@model('horseshoe_maul', grip=(8, 0), motion='hammer')
def horseshoe_maul(m):
    """A horseshoe magnet the size of a wheel, mouth up, on a long handle. One tip is painted red and the other is bare."""
    haft(m, -8, 13, 1.9, 'wood_dark_oak', leather, [(-6, -2), (7, 11)], cap=iron)
    m.arc(8, 19.5, 6.2, 180, 360, 3.2, 3.6, iron, segs=14)
    m.box(1.8, 19.4, 6.2, 5.0, 26.8, 9.8, iron)
    m.box(11.0, 19.4, 6.2, 14.2, 26.8, 9.8, iron)
    m.box(1.6, 26.8, 6.0, 5.2, 30.6, 10.0, red)
    m.box(10.8, 26.8, 6.0, 14.4, 30.6, 10.0, pale)
    for y in (21.2, 23.0, 24.8):
        m.box(1.4, y, 5.8, 5.4, y + 0.8, 10.2, copper)
        m.box(10.6, y, 5.8, 14.6, y + 0.8, 10.2, copper)
    m.box(7.2, 13.2, 7.2, 8.8, 15.4, 8.8, steel)


@model('dowsing_fork', grip=(8, 2), motion='staff')
def dowsing_fork(m):
    """A forked stick with a stone held in the air between the prongs. It touches neither. Its needle points down."""
    haft(m, -10, 13, 1.5, 'wood_dark_oak', leather, [(-9, -5), (3, 5)], cap=iron)
    m.bar(8, 12, 3.8, 27, 1.3, 1.3, 'wood_dark_oak', over=0.4)
    m.bar(8, 12, 12.2, 27, 1.3, 1.3, 'wood_dark_oak', over=0.4)
    m.box(3.0, 26.4, 7.2, 4.6, 28.0, 8.8, copper)
    m.box(11.4, 26.4, 7.2, 13.0, 28.0, 8.8, copper)
    m.rbox(8, 22.4, 8, 3.4, 3.4, 3.4, lode, axis='z', angle=24)
    m.rbox(8, 22.4, 8, 3.8, 0.8, 0.8, red, axis='z', angle=24)
    m.gem(8, 17.6, 1.4, 1.0, field, glow=True)
    m.gem(8, 27.2, 1.2, 1.0, field, glow=True)


pickaxe('survey_pick', iron, 'wood_dark_oak', copper, accent=red, length=22, style='mattock')
toolaxe('bar_axe', iron, 'wood_birch', steel, accent=pale, length=21, style='broad')
shovel('filing_spade', sandm, 'wood_dark_oak', steel, length=24, style='square')
hoe('field_rake', steel, 'wood_birch', iron, length=24, style='sickle')
fishing_rod('lode_rod', 'wood_bamboo', leather, iron, accent=lode, glow=field, length=36, style='plain')


@model('pocket_compass', kind='block')
def pocket_compass(m):
    m.cone(8, 1, 3, 5.4, 5.4, steel, steps=1, facets=12)
    m.cone(8, 3, 3.9, 4.6, 4.6, pale, steps=1, facets=12)
    m.rbox(9.6, 4.3, 8.5, 3.6, 0.5, 1.1, red, axis='y', angle=24)
    m.rbox(6.4, 4.3, 7.5, 3.6, 0.5, 1.1, iron, axis='y', angle=24)
    m.box(7.5, 3.9, 7.5, 8.5, 4.9, 8.5, steel)
    m.box(7.2, 3, 12.6, 8.8, 6, 14.4, steel)
    m.box(7.7, 2, 2.2, 8.3, 3.2, 3.0, field, glow=True)


@model('dip_needle', kind='block')
def dip_needle(m):
    m.cone(8, 1, 2.6, 4.2, 3.0, iron, steps=2)
    m.box(7.6, 2.6, 7.6, 8.4, 8.4, 8.4, steel)
    m.rbox(10.5, 6.2, 8, 5.8, 0.9, 1.3, red, axis='z', angle=-28)
    m.rbox(5.5, 8.7, 8, 5.8, 0.9, 1.3, pale, axis='z', angle=-28)
    m.box(7.2, 8.4, 7.2, 8.8, 9.4, 8.8, copper)
    m.box(7.7, 3, 7.7, 8.3, 3.8, 8.3, field, glow=True)


@model('loose_needle', kind='block')
def loose_needle(m):
    """A stand, and a needle standing in the air above it. It turns to face whoever looks."""
    m.cone(8, 1, 2.6, 4.6, 3.2, iron, steps=2)
    m.box(7.2, 2.6, 7.2, 8.8, 3.2, 8.8, lode)
    m.cone(8, 5.2, 10, 0.4, 1.5, pale, steps=3, facets=4)
    m.cone(8, 10, 14.8, 1.5, 0.4, red, steps=3, facets=4)
    m.box(7.7, 3.8, 7.7, 8.3, 4.4, 8.3, field, glow=True)


# Plates that never touch whoever wears them. Every piece is a skin of dark cloth and the plates stand a hand off it.

def plates_round(m, centre, radius, count, height, width, tex, start=0, skip=()):
    for i in range(count):
        a = start + 360.0 * i / count
        if any(abs((a - s + 180) % 360 - 180) < 30 for s in skip):
            continue
        ra = math.radians(a)
        cx, cz = centre[0] + radius * math.cos(ra), centre[1] + radius * math.sin(ra)
        m.rbox(cx, 8.6 + (i % 2) * 1.2, cz, width, height - (i % 2) * 1.8, 0.9, tex, axis='y', angle=-math.degrees(math.atan2(math.cos(ra), -math.sin(ra))))


@model('driftplate_helmet', kind='worn', gui=ICON_VIEW)
def driftplate_helmet(m):
    plates_round(m, (8, 8), 10.4, 9, 9.2, 5.4, steel, start=0, skip=(270,))
    m.box(3.4, 5.0, -2.2, 12.6, 9.4, -1.4, steel)
    m.box(4.2, 6.4, -2.6, 11.8, 7.6, -2.3, field, glow=True)
    m.ring(8, 19.2, 6.4, 1.3, 1.3, steel, segs=14, plane='xz')
    m.ring(8, 21.4, 4.2, 0.8, 0.8, copper, segs=12, plane='xz')
    m.gem(8, 17.6, 1.8, 1.8, field, glow=True)


@model('driftplate_chestplate', kind='worn', gui=ICON_VIEW)
def driftplate_chestplate(m):
    m.box(4.6, 9.4, 2.2, 11.4, 13.4, 3.2, steel)
    m.box(5.0, 5.0, 2.2, 11.0, 8.8, 3.2, steel)
    m.box(5.6, 1.8, 2.2, 10.4, 4.2, 3.2, steel)
    for y in (8.9, 4.5):
        m.box(5.2, y, 2.6, 10.8, y + 0.3, 2.8, field, glow=True)
    m.box(7.2, 6.2, 1.6, 8.8, 7.8, 2.0, copper)
    m.box(4.2, 7.0, 12.8, 11.8, 13.6, 13.8, steel)
    m.box(5.0, 2.0, 12.8, 11.0, 6.4, 13.8, steel)
    m.ring(8, 8, 7.6, 0.9, 0.9, copper, segs=18, zc=16.4)
    m.ring(8, 15.8, 6.4, 1.0, 1.0, steel, segs=14, plane='xz')
    for x0, x1 in ((0.2, 4.6), (11.4, 15.8)):
        m.box(x0, 16.4, 4.4, x1, 17.4, 11.6, steel)
        m.box(x0 + 0.8, 18.2, 5.2, x1 - 0.8, 19.0, 10.8, iron)
        m.gem((x0 + x1) / 2, 14.9, 1.2, 1.0, field, glow=True)


@model('driftplate_leggings', kind='worn', gui=ICON_VIEW)
def driftplate_leggings(m):
    for x0, x1 in ((3.4, 7.3), (8.7, 12.6)):
        m.box(x0 + 0.2, 6.4, 2.8, x1 - 0.2, 11.2, 3.8, steel)
        m.box(x0 + 0.4, 1.0, 2.6, x1 - 0.4, 5.2, 3.6, steel)
        m.box(x0 + 0.5, 1.8, 11.8, x1 - 0.5, 5.8, 12.8, steel)
        side = x0 - 2.4 if x0 < 8 else x1 + 1.4
        m.box(side, 3.2, 6.0, side + 1.0, 10.4, 10.0, iron)
        m.gem((x0 + x1) / 2, 5.8, 1.6, 1.2, field, zc=3.2, glow=True)
    m.ring(8, 12.8, 6.8, 1.0, 1.0, copper, segs=14, plane='xz')


@model('driftplate_boots', kind='worn', gui=ICON_VIEW)
def driftplate_boots(m):
    for x0, x1 in ((2.2, 7.0), (9.0, 13.8)):
        m.box(x0 - 0.4, -2.0, 2.0, x1 + 0.4, -1.2, 12.6, steel)
        m.box(x0 + 0.8, -3.2, 3.4, x1 - 0.8, -2.6, 11.2, field, glow=True)
        m.box(x0 + 0.4, 7.0, 1.4, x1 - 0.4, 12.0, 2.4, steel)
        m.ring((x0 + x1) / 2, 5.4, 3.5, 0.9, 0.9, copper, segs=10, zc=7.4, plane='xz')


@armor('driftplate')
def driftplate(s):
    """What the plates float off: a close suit of dark grey cloth with copper coil lines wound round every limb and a small blue lamp
    at each joint. All the metal is in the models, a hand off the cloth."""
    s.ramp('suit', ['5E6678', '474E5E', '2F3542', '1B1F28'], 'SsuU')
    s.ramp('coil', ['F0C890', 'C07C48', '7A4A2C'], 'CcK')
    s.ramp('steel', ['F0F4FA', 'B5BCC8', '7A8494', '4A5262'], 'MmnN')
    s.dot('L', 0x8CBCFF)

    h = s.head
    h.shade('suit')
    h.map('f', ['SSSSSSSS', 'SssssssS', 'ssssssss', 'uULssLUu', 'uuuuuuuu', 'ssssssss', 'sCCCCCCs', 'sKKKKKKs'])
    h.map('r', ['SSSSSSSS', 'SssssssS', 'sssssCss', 'sssssCss', 'uuuuuCuu', 'ssssscss', 'sCCCCCCs', 'sKKKKKKs'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['SSSSSSSS', 'SssssssS', 'ssssCCss', 'ssssCKss', 'uuuuCKuu', 'sssscKss', 'sCCCCCCs', 'sKKKKKKs'])
    h.map('t', ['sCCCCCCs', 'CsssssCK', 'CsSSSsCK', 'CsSLSsCK', 'CsSSSsCK', 'CsssssCK', 'sKKKKKKs', 'ssssssss'])
    s.hat.map('f', ['........', '........', '........', '........', '........', '........', '........', '........'])

    b = s.body
    b.shade('suit')
    b.map('f', ['CCCCCCCC', 'sssLLsss', 'sssssSss', 'CCCCCCCC', 'ssssssss', 'sssLLsss', 'ssssssss', 'CCCCCCCC', 'ssssssss', 'sssLLsss', 'ssssssss', 'KKKKKKKK'])
    b.map('b', ['CCCCCCCC', 'ssssssss', 'sssCCsss', 'CCCCCCCC', 'ssssssss', 'sssCCsss', 'ssssssss', 'CCCCCCCC', 'ssssssss', 'sssCCsss', 'ssssssss', 'KKKKKKKK'])
    for face in 'rl':
        b.map(face, ['CCCC', 'ssss', 'ssLs', 'CCCC', 'ssss', 'ssss', 'ssss', 'CCCC', 'ssss', 'ssss', 'ssss', 'KKKK'])
    a = s.arm
    a.shade('suit')
    for face in 'frbl':
        a.map(face, ['CCCC', 'ssss', 'ssLs', 'ssss', 'CCCC', 'ssss', 'ssss', 'CCCC', 'ssss', 'ssss', 'CCCC', 'KKKK'])
    a.map('t', ['CCCC', 'CssC', 'CssC', 'KKKK'])
    w = s.waist
    w.shade('suit')
    for face in 'fb':
        w.map(face, ['CCCCCCCC', 'sssLLsss', 'ssssssss', 'CCCCCCCC', 'ssssssss', 'KKKKKKKK'], y=6)
    w.map('r', ['CCCC', 'ssLs', 'ssss', 'CCCC', 'ssss', 'KKKK'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('suit')
    for face in 'frbl':
        g.map(face, ['CCCC', 'ssss', 'ssLs', 'ssss', 'CCCC', 'ssss', 'ssss', 'CCCC', 'ssss', 'ssLs', 'ssss', 'CCCC'])
    f = s.foot
    f.shade('suit')
    for face in 'frbl':
        f.map(face, ['CCCC', 'ssss', 'ssLs', 'ssss', 'CCCC', 'KKKK'], y=6)
    f.map('u', ['NNNN', 'NMMN', 'NMMN', 'NNNN'])

    # Behind the shoulders: four plates of driftsteel with nothing between them, each smaller than the last.
    rows = []
    for top, bottom, a, b in ((0, 5, 0, 10), (7, 11, 1, 9), (13, 16, 2, 8), (18, 19, 3, 7)):
        rows += [''] * (top - len(rows))
        rows += [''.join('#' if a <= x < b else '.' for x in range(10))] * (bottom - top + 1)
    rows += [''.join('.' for _ in range(10))] * (20 - len(rows))
    for y in range(20):
        if not rows[y]:
            rows[y] = '.' * 10
    copykit.armor_tool.WING_SHAPES['plates'] = rows
    wings(s, 'steel', 'plates', lining='suit', edge='steel')
    for y in (1, 8, 14):
        s.wing.put('b', 4, y, 'L')


# Who is still out there.

@humanoid('truenorth_filing')
def filing(s):
    """A man pulled out of the sand by the iron in him: black grains stood on end along the lines, a mane of needles all leaning forward."""
    s.ramp('grain', ['767A88', '4E525E', '30323A', '181A20'], 'GgnN')
    s.ramp('glint', ['F4F6FF', 'B8C4DC', '7C8AA8'], 'LlM')
    s.cover('grain')
    for part in (s.body, s.arm, s.leg, s.head):
        part.shade('grain')
    s.body.vline('f', 1, 0, 11, 'l').vline('f', 3, 1, 9, 'L').vline('f', 5, 0, 10, 'l').vline('f', 7, 2, 11, 'l')
    s.arm.vline('f', 1, 0, 11, 'l').vline('f', 3, 2, 9, 'l')
    s.leg.vline('f', 1, 0, 11, 'l').vline('f', 3, 3, 10, 'l')
    s.head.rect('f', 1, 3, 3, 4, 'L').rect('f', 5, 3, 7, 4, 'L')
    k = s.kit
    for i, (x, z) in enumerate(((-3, -3), (0, -3), (3, -3), (-3, 0), (0, 0), (3, 0), (-3, 3), (0, 3), (3, 3), (-1.5, -1.5), (1.5, 1.5))):
        k.spike(x, 4.0 + (i % 3) * 0.2, z, 9 + (i * 5) % 3, 1.8, '30323A' if i % 2 else '767A88', axis='z', sign=1, steps=3)
    k.spike(-4.6, 0, 0, 7, 1.6, 'B8C4DC', axis='z', sign=1, steps=3)
    k.spike(4.6, 0, 0, 7, 1.6, 'B8C4DC', axis='z', sign=1, steps=3)


@humanoid('truenorth_horseshoe')
def horseshoe(s):
    """A man cut down the middle: red on his left and bare iron on his right, the way the two ends of a magnet are. A horseshoe stands
    on his head with its mouth up."""
    s.ramp('red', ['E8705A', 'C2402E', '8A2A1E', '5A1A12'], 'RrdD')
    s.ramp('iron', ['B8BCC8', '8A8E9C', '5A5E6C', '363842'], 'IiaA')
    s.ramp('skin', ['D8C8B8', 'B0A090', '847868'], 'Hhj')
    s.cover('iron')
    s.body.shade('iron')
    s.body.rect('f', 0, 0, 3, 11, 'r').rect('f', 0, 0, 3, 1, 'R').rect('f', 4, 0, 7, 11, 'i').rect('f', 4, 0, 7, 1, 'I')
    s.body.rect('b', 0, 0, 3, 11, 'i').rect('b', 4, 0, 7, 11, 'r')
    s.arm.shade('iron', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['IiIi', 'iaia', 'iaia', 'iaia', 'iaia', 'iaia', 'iaia', 'iaia', 'iaia', 'iaia', 'HHHH', 'hhhh'])
    s.leg.shade('iron', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 3, 7, 'r').rect('f', 4, 0, 7, 7, 'i')
    s.head.rect('f', 1, 3, 2, 4, 'D').rect('f', 5, 3, 6, 4, 'A')
    k = s.kit
    k.at(0, 4.6, 0, 9, 1.6, 2.4, '5A5E6C')
    k.at(-3.6, 8.6, 0, 2.0, 7.4, 2.4, '8A8E9C')
    k.at(3.6, 8.6, 0, 2.0, 7.4, 2.4, '8A8E9C')
    k.at(-3.6, 12.8, 0, 2.4, 2.4, 2.8, 'C2402E')
    k.at(3.6, 12.8, 0, 2.4, 2.4, 2.8, 'D8D8E0')
    for y in (7.0, 9.0):
        k.at(-3.6, y, 0, 2.5, 0.7, 2.9, 'C07C48')
        k.at(3.6, y, 0, 2.5, 0.7, 2.9, 'C07C48')


@humanoid('truenorth_needleback')
def needleback(s):
    """A surveyor in a long grey coat with a compass dial where his face was. The needle on it has gone red from pointing at you."""
    s.ramp('coat', ['8E929C', '6A6E78', '484B54', '2A2C32'], 'CcdD')
    s.ramp('trim', ['E8E2D4', 'B8B0A0', '7A7468'], 'TtX')
    s.ramp('skin', ['C8C0B4', '9E968A', '76706A'], 'Hhj')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').rect('f', 0, 7, 8, 8, 'T').rect('f', 0, 2, 2, 5, 'T')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'dddd', 'dddd', 'dddd', 'dddd', 'dddd', 'dddd', 'dddd', 'dddd', 'TTTT', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 8, 'd')
    k = s.kit
    k.at(0, 0, 4.4, 7.4, 7.4, 1.0, 'E8E2D4')
    k.at(0, 0, 4.4, 7.4, 7.4, 1.0, 'E8E2D4', rot=('z', 45))
    k.at(0, 0, 4.0, 8.6, 8.6, 0.8, '484B54', rot=('z', 22))
    for i in range(8):
        a = math.radians(i * 45)
        k.at(math.sin(a) * 3.0, math.cos(a) * 3.0, 5.0, 0.5, 0.5, 0.3, '2A2C32')
    k.at(0.9, 1.3, 5.2, 1.1, 4.4, 0.4, 'D8503C', rot=('z', -22))
    k.at(-0.9, -1.3, 5.2, 1.1, 4.4, 0.4, '484B54', rot=('z', -22))
    k.at(0, 0, 5.4, 0.9, 0.9, 0.4, 'C07C48')
    k.spike(0, 4.0, -3.0, 9, 1.4, 'D8503C', axis='y', sign=1, steps=4)


# Where they were. A floor is at y 0 and people stand at y 1.

PALETTE = dict(sand='cc:lode_sand', rock='cc:lode_rock', slate='cc:pole_slate', chalk='cc:null_chalk', iron='iron_block', bars='iron_bars', redc='red_concrete', whitec='white_concrete',
               blackc='black_concrete', greyc='gray_concrete', lightc='light_gray_concrete', copper='waxed_copper_block', cut='waxed_cut_copper', cutw='waxed_weathered_cut_copper',
               lode='lodestone', rod='lightning_rod[facing=up]', chain='iron_chain[axis=y]', lamp='lantern', hang='lantern[hanging=true]', end='end_rod[facing=up]', glass='glass',
               glass2='glass_pane', carpet='black_carpet', carpet2='red_carpet', beam='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]', plank='dark_oak_planks',
               desk='dark_oak_slab[type=top]', barrel='barrel[facing=up]', deepb='polished_deepslate', deepbr='deepslate_bricks', deeps='deepslate_brick_slab[type=bottom]')

hut = c.build('truenorth_survey_hut', (31, 27, 31), 'the survey hut at the middle of the plain, a round room built so every surveyor could stand with his back to the wall and see the dial; they stopped using the dial after the first week and kept the hut', **PALETTE,
              chart='cartography_table', lect='lectern[facing=north]', shelf='chiseled_bookshelf[facing=south]', books='bookshelf', chairn='dark_oak_stairs[facing=north]', chairs='dark_oak_stairs[facing=south]',
              door='iron_door[facing=south,half=lower,hinge=left]', door2='iron_door[facing=south,half=upper,hinge=left]', pinr='end_rod[facing=east]', cot='gray_bed[facing=north,part=foot]',
              cot2='gray_bed[facing=north,part=head]', bell='bell[attachment=ceiling,facing=north]', stair='deepslate_brick_stairs[facing=south]')
cx = cz = 15
hut.fill(0, 0, 0, 30, 0, 30, ['sand', 'sand', 'rock', 'chalk'])
hut.disc(cx, 0, cz, 12, ['deepb', 'deepb', 'deepbr'])
hut.tower(cx, 1, 6, cz, 11, ['deepbr', 'deepbr', 'deepb', 'slate'], inside='air')
for k in range(8):
    a = math.radians(k * 45 + 22.5)
    hut.fill(round(cx + 11 * math.cos(a)), 1, round(cz + 11 * math.sin(a)), round(cx + 11 * math.cos(a)), 7, round(cz + 11 * math.sin(a)), 'iron')
    hut.set(cx + 11.6 * math.cos(a), 8, cz + 11.6 * math.sin(a), 'lode')
for k in range(9):
    rr = 12.4 - k * 1.35
    hut.disc(cx, 7 + k, cz, rr, ['cut', 'cutw'], inner=max(0, rr - 1.4))
hut.disc(cx, 16, cz, 1.2, 'cutw')
for y in range(18, 27):
    hut.set(cx, y, cz, 'redc' if (y // 3) % 2 == 0 else 'whitec')
hut.fill(cx - 1, 1, cz + 11, cx + 1, 3, cz + 11, 'air').set(cx, 1, cz + 11, 'door').set(cx, 2, cz + 11, 'door2').fill(cx - 1, 0, cz + 12, cx + 1, 0, cz + 13, 'lightc')
for xx in (cx - 2, cx + 2):
    hut.fill(xx, 1, cz + 12, xx, 4, cz + 12, 'iron').set(xx, 5, cz + 12, 'lamp')
# The floor: a compass rose, red to the north, black to the rest, white at the rim, with the pole standing in the middle of it.
for x in range(cx - 10, cx + 11):
    for z in range(cz - 10, cz + 11):
        dx, dz = x - cx, z - cz
        d = math.hypot(dx, dz)
        if d > 10.2:
            continue
        if d > 8.6 and d <= 9.6:
            hut.set(x, 0, z, 'whitec')
        elif d <= 8.4 and (abs(dx) <= 1 or abs(dz) <= 1):
            hut.set(x, 0, z, 'redc' if dz < 0 and abs(dx) <= 1 else 'blackc')
        elif d <= 8.4 and abs(abs(dx) - abs(dz)) <= 0 and d > 3:
            hut.set(x, 0, z, 'lightc')
        elif d <= 10.2:
            hut.set(x, 0, z, 'chalk' if (x + z) % 5 else 'lightc')
hut.disc(cx, 0, cz, 1.6, 'iron')
# Needles pinned in rows to the wall, every one the same way. The ring of tables, the shelves and the cots.
for k in range(24):
    a = math.radians(k * 15 + 7)
    if 60 < k * 15 + 7 < 120:
        continue
    for y in (3, 4, 5):
        hut.set(cx + 9.9 * math.cos(a), y, cz + 9.9 * math.sin(a), 'pinr')
for k, (dx, dz) in enumerate(((-6, -4), (6, -4), (-7, 2), (7, 2))):
    hut.set(cx + dx, 1, cz + dz, 'chart').set(cx + dx + (1 if dx < 0 else -1), 1, cz + dz, 'lect')
    hut.set(cx + dx, 1, cz + dz + 1, 'chairs').set(cx + dx, 1, cz + dz - 1, 'chairn')
hut.fill(cx - 4, 1, cz - 9, cx + 4, 3, cz - 9, 'shelf').fill(cx - 4, 4, cz - 9, cx + 4, 4, cz - 9, 'books')
hut.set(cx - 8, 1, cz + 5, 'cot').set(cx - 8, 1, cz + 4, 'cot2').set(cx + 8, 1, cz + 5, 'cot').set(cx + 8, 1, cz + 4, 'cot2')
hut.set(cx - 3, 6, cz + 3, 'hang').set(cx + 3, 6, cz - 3, 'hang').set(cx, 6, cz + 7, 'bell')
hut.litter(cx - 9, cz - 9, cx + 9, cz + 9, 'carpet', 0.04).decay(0.05, roles=['deepbr', 'cut'], keep=2)
hut.loot(cx - 6, 1, cz - 6, 'south').loot(cx + 7, 1, cz + 6, 'west', kind='barrel')
hut.stand(cx + 4, 1, cz + 7, yaw=180, look='driftplate')
hut.note(cx - 5, 2, cz - 4, 'Station Log', 'Day 1. Compasses read true. Day 6. Every compass reads the same thing and nobody calls it north.\nDay 9. Compasses read the hut.',
         'Day 12. They have been moved to the map table. They read the map table.\nDay 20. We pinned every needle we had to one wall. We did not choose the wall.', facing='south')

works = c.build('truenorth_needle_works', (41, 22, 23), 'the needle works, where blanks were drawn and stroked against a lodestone until they took a north; the stroking was never signed off, so the last batch was still being stroked when the field turned', **PALETTE,
                coilb='copper_bulb[lit=true]', anvil='anvil[facing=north]', furnace='blast_furnace[facing=south,lit=false]', chart='cartography_table', stair='deepslate_brick_stairs[facing=south]',
                rodx='lightning_rod[facing=east]', rodw='lightning_rod[facing=west]', hopper='hopper[facing=down]', chair='dark_oak_stairs[facing=south]', door='iron_door[facing=west,half=lower,hinge=left]',
                door2='iron_door[facing=west,half=upper,hinge=left]', rail='rail[shape=east_west]', grind='grindstone[face=floor,facing=north]')
works.fill(0, 0, 0, 40, 0, 22, ['sand', 'sand', 'rock'])
works.fill(2, 0, 2, 38, 0, 20, ['deepb', 'deepb', 'deepbr'])
works.walls(2, 1, 2, 38, 8, 20, ['deepbr', 'deepbr', 'deepb', 'slate'])
for x in range(2, 39, 6):
    works.fill(x, 1, 2, x, 9, 2, 'iron').fill(x, 1, 20, x, 9, 20, 'iron')
for x in range(5, 36, 6):
    works.fill(x, 4, 2, x + 2, 6, 2, 'glass2').fill(x, 4, 20, x + 2, 6, 20, 'glass2')
works.fill(2, 9, 2, 38, 9, 20, 'beam')
works.gable(2, 9, 2, 38, 20, 'deepslate_brick_stairs', ridge='deepbr', end='deepbr', axis='x')
works.fill(2, 1, 10, 2, 3, 12, 'air').set(2, 1, 11, 'door').set(2, 2, 11, 'door2')
# The line: a rail down the middle with the coil on it, ten rings of copper round a hollow, a lodestone at the far end.
works.fill(4, 0, 11, 36, 0, 11, 'lightc').fill(4, 1, 11, 34, 1, 11, 'rail')
for k, x in enumerate(range(9, 31, 3)):
    for y in range(1, 8):
        for z in range(7, 16):
            dz, dy = z - 11, y - 4
            if 2.6 <= math.hypot(dz, dy) <= 3.6:
                works.set(x, y, z, 'copper' if k % 2 == 0 else 'cutw')
works.fill(34, 1, 9, 36, 5, 13, 'lode').fill(35, 6, 11, 35, 8, 11, 'iron')
works.fill(7, 8, 11, 33, 8, 11, 'bars')
works.line((20, 9, 11), (20, 6, 11), 'chain').set(20, 5, 11, 'lode')
# Benches down both sides with blanks laid on them, all pointing one way, and the stroking stones.
for z in (5, 17):
    works.fill(5, 1, z, 31, 1, z, 'desk')
    for x in range(6, 31, 2):
        works.set(x, 2, z, 'rodx')
for x in (6, 14, 24):
    works.set(x, 1, 7, 'grind').set(x, 1, 15, 'furnace' if x == 14 else 'anvil')
works.fill(3, 1, 3, 4, 3, 5, 'slate').fill(37, 1, 3, 37, 3, 6, 'slate')
# Outside: a stack with a lodestone on top, a row of rods along the ridge, buttresses, and a horseshoe stood on its tips at the door.
works.tower(36, 1, 17, 4, 2.4, ['deepbr', 'deepb', 'iron'], inside='air')
works.disc(36, 18, 4, 3.2, 'copper').fill(36, 19, 4, 36, 20, 4, 'iron').set(36, 21, 4, 'lode')
works.fill(10, 15, 11, 30, 15, 11, 'bars').set(10, 16, 11, 'rod').set(20, 16, 11, 'rod').set(30, 16, 11, 'rod')
for x in range(5, 36, 6):
    works.fill(x, 1, 1, x, 5, 1, 'slate').fill(x, 1, 21, x, 5, 21, 'slate')
works.arc(0, 1, 11, 6.2, 0, 180, 'iron', axis='x', thick=0.7)
for z in (4, 18):
    works.fill(0, 1, z, 0, 2, z, 'redc' if z == 4 else 'whitec')
works.set(10, 8, 6, 'hang').set(26, 8, 16, 'hang').set(32, 1, 19, 'lamp').set(4, 1, 19, 'lamp')
works.litter(3, 3, 37, 19, 'carpet', 0.03).litter(3, 3, 37, 19, 'carpet2', 0.02, seed=2).decay(0.06, roles=['deepbr', 'glass2'], keep=3)
works.loot(36, 1, 4, 'south').loot(4, 1, 18, 'east', kind='barrel')
works.stand(33, 1, 18, yaw=270, look='driftplate')
works.note(8, 2, 5, 'Batch Sheet', 'Stroke each blank from tip to eye, one hundred times, one way. Mark the north end red.',
           'The last batch was stroked two hundred times. The north ends came out red. So did the south ends. We did not check what that meant.', facing='south')

yard = c.build('truenorth_float_yard', (35, 24, 35), 'the lift yard, four pylons and a pad: cargo was meant to rise on the field and come down on a count; the count stopped and the last crate is still up there', **PALETTE,
               ladder='ladder[facing=south]', stairn='deepslate_brick_stairs[facing=north]', stairs='deepslate_brick_stairs[facing=south]', slabt='deepslate_brick_slab[type=top]',
               crate='chest[facing=south]', hatch='iron_trapdoor[facing=north,half=top,open=false]', coilb='copper_bulb[lit=true]')
yard.fill(0, 0, 0, 34, 0, 34, ['sand', 'sand', 'rock', 'chalk'])
yard.disc(17, 0, 17, 15, ['blackc', 'blackc', 'greyc'])
yard.disc(17, 0, 17, 13.5, 'greyc', inner=12.5)
yard.disc(17, 0, 17, 5, 'lightc')
yard.disc(17, 0, 17, 4, 'blackc')
yard.disc(17, 0, 17, 1.6, 'iron')
for a in range(0, 360, 90):
    ra = math.radians(a + 45)
    px, pz = round(17 + 13 * math.cos(ra)), round(17 + 13 * math.sin(ra))
    yard.tower(px, 1, 14, pz, 2.2, ['deepbr', 'deepb'], inside='air')
    yard.disc(px, 15, pz, 2.6, 'copper')
    yard.fill(px, 16, pz, px, 19, pz, 'iron').set(px, 20, pz, 'lode')
    yard.fill(px, 1, pz, px, 14, pz, 'air')
    yard.set(px, 1, pz + (2 if pz < 17 else -2), 'air')
    # A ledge halfway up on the side that faces the pad, so somebody could step off it.
    ex = -1 if px > 17 else 1
    yard.fill(px + ex * 2, 8, pz - 1, px + ex * 4, 8, pz + 1, 'slabt')
    yard.line((px, 18, pz), (17, 14, 17), 'chain')
yard.fill(13, 8, 13, 21, 8, 21, 'air')
# The crate, six blocks over the pad on nothing at all.
yard.fill(14, 9, 14, 20, 9, 20, ['iron', 'greyc'])
yard.walls(14, 10, 14, 20, 12, 20, ['greyc', 'iron', 'lightc'])
yard.fill(15, 13, 15, 19, 13, 19, 'greyc')
yard.fill(15, 10, 15, 19, 12, 19, 'air').set(17, 13, 17, 'hatch')
yard.fill(16, 10, 16, 18, 10, 18, 'carpet').set(17, 10, 17, 'crate').set(15, 10, 19, 'barrel').set(19, 10, 15, 'barrel')
yard.set(17, 14, 17, 'rod').set(14, 9, 14, 'end').set(20, 9, 20, 'end').set(14, 9, 20, 'end').set(20, 9, 14, 'end')
yard.fill(14, 11, 17, 14, 11, 17, 'air')
yard.set(14, 11, 17, 'air').set(14, 10, 17, 'air')
yard.fill(13, 11, 17, 14, 11, 17, 'air')
# A control desk at the pad's edge with the count still on it.
yard.fill(2, 1, 15, 2, 1, 19, 'desk').fill(1, 1, 14, 1, 3, 20, 'slate')
yard.litter(1, 1, 33, 33, 'carpet2', 0.01).decay(0.05, roles=['deepbr'], keep=2)
yard.loot(4, 1, 17, 'east').loot(30, 1, 5, 'south', kind='barrel')
yard.stand(8, 1, 28, yaw=45, look='driftplate')
yard.note(2, 2, 17, 'Lift Count', 'Lift 1 to 40 went up and came down on the count. Lift 41 went up. The count carried on without it.',
          'We kept saying the number out loud for the sake of the log. Somewhere past 600 it came down once and rang and went up again.', facing='east')

pole = c.build('truenorth_the_pole', (57, 42, 57), 'the pole itself, a disc of rings laid round the place every needle pointed at; there is a surveyor in the middle of it and he has stopped answering to anything but north', **PALETTE,
               brick='stone_bricks', tent='white_wool', tent2='red_wool', cot='gray_bed[facing=north,part=foot]', cot2='gray_bed[facing=north,part=head]', lect='lectern[facing=north]',
               bell='bell[attachment=ceiling,facing=north]', glow='sea_lantern', pinr='end_rod[facing=east]', door='iron_door[facing=south,half=lower,hinge=left]')
pole.fill(0, 0, 0, 56, 0, 56, ['sand', 'rock', 'chalk'])
mid = 28
for ring in range(26, 0, -1):
    pole.disc(mid, 0, mid, ring, ['redc', 'whitec', 'blackc', 'greyc'][(ring // 3) % 4] if ring > 8 else ['lightc', 'whitec'][ring % 2])
pole.disc(mid, 0, mid, 8, 'iron').disc(mid, 0, mid, 6, 'blackc').disc(mid, 0, mid, 3, 'iron').disc(mid, 0, mid, 26, 'copper', inner=25.4)
for a in range(0, 360, 45):
    ra = math.radians(a)
    pole.line((mid + 9 * math.cos(ra), 0, mid + 9 * math.sin(ra)), (mid + 25 * math.cos(ra), 0, mid + 25 * math.sin(ra)), 'redc' if a == 270 else 'lightc')
# The needle itself: a spindle on the pad, red above and pale below, and a ring of lodestone standing round it.
pole.fill(mid - 1, 1, mid - 1, mid + 1, 3, mid + 1, 'iron')
for y in range(4, 16):
    pole.fill(mid, y, mid, mid, y, mid, 'whitec')
for y in range(16, 28):
    pole.set(mid, y, mid, 'redc')
pole.set(mid, 28, mid, 'redc').set(mid, 29, mid, 'end')
for k in range(12):
    ra = math.radians(k * 30)
    px, pz = round(mid + 17 * math.cos(ra)), round(mid + 17 * math.sin(ra))
    pole.fill(px, 1, pz, px, 6 + (k % 3) * 2, pz, 'deepbr')
    pole.set(px, 7 + (k % 3) * 2, pz, 'lode').set(px, 8 + (k % 3) * 2, pz, 'end')
    pole.line((px, 8 + (k % 3) * 2, pz), (mid, 29, mid), 'chain')
pole.ball(mid, 34, mid, 3.2, ['lode', 'lode', 'rock'], hollow=0)
pole.set(mid, 30, mid, 'iron').fill(mid, 31, mid, mid, 31, mid, 'iron')
# A camp that was pitched round the pole and turned to face it: tents in a ring, cots all aimed the same way.
for k in range(8):
    ra = math.radians(k * 45 + 22.5)
    tx, tz = round(mid + 22 * math.cos(ra)), round(mid + 22 * math.sin(ra))
    for h in range(3):
        pole.disc(tx, 1 + h, tz, 2.6 - h * 0.9, ['tent', 'tent2'][k % 2], inner=max(0, 2.6 - h * 0.9 - 1.1))
    pole.set(tx, 1, tz, 'carpet').set(tx, 4, tz, 'tent')
pole.fill(mid - 1, 1, 52, mid + 1, 4, 54, 'air')
for dx in (-2, 2):
    pole.fill(mid + dx, 1, 52, mid + dx, 5, 52, 'iron').set(mid + dx, 6, 52, 'lamp')
pole.fill(mid - 2, 6, 52, mid + 2, 6, 52, 'copper')
pole.fill(mid - 1, 0, 45, mid + 1, 0, 52, 'blackc').fill(mid, 1, 47, mid, 1, 47, 'lode')
pole.litter(3, 3, 53, 53, 'carpet', 0.02)
pole.loot(mid, 1, 37, 'north').loot(mid - 10, 1, 33, 'east')
pole.stand(mid + 12, 1, mid + 14, yaw=225, look='driftplate')
pole.note(mid, 1, 41, 'Last Entry', 'Surveyor Teague has not moved since the first day. We moved the camp round him. The tents face him and so do the cots.',
          'He asked us once what the arrows were for. Nobody told him.', facing='north')
pole.lair((mid, 1, mid + 6), (mid, 1, 47))
