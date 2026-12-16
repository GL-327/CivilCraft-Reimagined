"""Copy 91, Orrery: round worlds hanging in the dark. Night blue and moon grey, with brass on every ring and arm, and a planet's colour on each small thing."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('91')
c.world(sky=0x070A18, fog=0x10162C, clouds=None, fog_start=40, fog_end=360, sun_at=104, daylight=0.62, stars=1.0, sunlight=0xB4C0F0, light=0x1C2240,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='end_rod', chance=0.0012)
c.biome('dust_worlds', grass=0xB8B4A8, water=0x6A7A90, sky=0x0C1022, fog=0x1A2038, particle='ash', chance=0.004, temp=0.5)
c.biome('storm_worlds', grass=0x4A8A7C, foliage=0x3A9A8C, water=0x2A5A78, sky=0x081826, fog=0x143040, particle='falling_water', chance=0.004, rain=True, temp=0.7)
c.biome('rime_worlds', grass=0xDCEBF0, foliage=0xBCD8E8, water=0x8EC8E8, sky=0x101C3A, fog=0x2A4060, particle='snowflake', chance=0.006, rain=True, temp=-0.3)
c.biome('ember_worlds', grass=0x8A5A38, foliage=0x9A4A30, water=0xA05030, sky=0x1C0E14, fog=0x3A1C20, particle='small_flame', chance=0.004, temp=1.6)

c.ground('moon_rind', 'crackle', 0xB6B6B0, accent=0x8A8A88, second=0xD8D8D2)
c.ground('core_rock', 'strata', 0x5E6478, accent=0x8890A8, second=0x3C4054)
c.ground('storm_loam', 'moss', 0x2E4A48, accent=0x5A8A7A, second=0x1C2E30)
c.ground('rime_crust', 'ice', 0xCFE4EE, accent=0xFFFFFF, second=0x9CC0D8)
c.ore('moonsilt', 0xD8D4C0, 'bead', 'flakes', 'bead', host='core_rock')
c.ore('orbitine', 0x5C9CF0, 'ring', 'lump', 'disc', host='core_rock')
c.ore('perigee', 0xF0C040, 'star', 'twins', 'star', host='core_rock')
c.icon('leftover_pebble', 0xC8C8C0, ['', '', '.....2222', '...2211112', '..211111223', '.2111dd1123', '.211d..d123', '.2111dd1233', '.2111111e233', '..22111e1233', '...2222233', '.....33444'],
       d=0x686868, e=0x8E8E88)
c.food('crater_cake', 'cake', 0xC8C4B4, a=0xF0ECDC, b=0x8E8A7C, c=0x5C5A50)
c.food('orbit_tonic', 'flask', 0x78A8F0, a=0xA8D0FF, b=0xE8F4FF, c=0x3C64B0)

brass = c.mat('c91_brass', 'metal', 0xD8A850)
gold = c.mat('c91_gold', 'metal', 0xF4C848)
steel = c.mat('c91_steel', 'metal', 0xC8D0E0)
moon = c.mat('c91_moon', 'rock', 0xB8B8B0)
night = c.mat('c91_night', 'satin', 0x1C2038)
blue = c.mat('c91_blue', 'crystal', 0x5C9CF0)
red = c.mat('c91_red', 'enamel', 0xC8503C)
leather = c.mat('c91_leather', 'leather', 0x5A4030)
glow = c.mat('c91_glow', 'energy', 0xFFE8A0)


@model('meridian_blade', grip=(8, 1))
def meridian_blade(m):
    """A sword with an armillary guard: two brass rings crossed at the root of the blade and a small world on each. The blade is steel with a lit seam."""
    haft(m, -5, 4, 1.6, leather, brass, [(-4, -2), (0, 2)], cap=brass)
    m.ring(8, 6.0, 4.8, 0.8, 1.2, brass, segs=18, plane='xy')
    m.ring(8, 6.0, 4.8, 0.8, 1.2, gold, segs=18, plane='yz')
    m.ring(8, 6.0, 3.0, 0.6, 0.9, gold, segs=14, plane='xy')
    m.box(6.8, 5.2, 6.8, 9.2, 6.8, 9.2, gold)
    for x, y, tex in ((12.8, 6.0, blue), (3.2, 6.0, red), (8, 10.8, moon)):
        m.box(x - 1.0, y - 1.0, 7.0, x + 1.0, y + 1.0, 9.0, tex)
    m.box(7.0, 10.5, 7.4, 9.0, 24, 8.6, steel)
    m.box(7.3, 24, 7.5, 8.7, 29, 8.5, steel)
    m.box(7.7, 29, 7.7, 8.3, 32, 8.3, steel)
    m.box(7.8, 11, 7.2, 8.2, 28, 8.8, glow, glow=True)


@model('second_hand', grip=(8, 6), motion='polearm')
def second_hand(m):
    """The long thin hand of a clock, with a ring at the tail for the weight and a steel point at the far end. A pivot sits a third of the way up."""
    m.rod(8, -9, 24, 1.3, night)
    m.ring(8, -11, 3.0, 0.9, 1.0, brass, segs=14, plane='xy')
    m.box(7.2, -11.8, 7.2, 8.8, -10.2, 8.8, gold)
    for y in (-3, 6, 15):
        m.box(6.8, y, 6.8, 9.2, y + 1.0, 9.2, brass)
    m.cone(8, 4.5, 8.5, 1.8, 1.8, gold, steps=1, facets=10)
    m.crystal(8, 24, 31.6, 1.5, steel, tip=0.5)
    m.box(7.6, -8, 7.6, 8.4, 23, 8.4, glow, glow=True)


bow('apogee_bow', brass, night, gold, accent=blue, glow=glow, length=36, style='recurve', string='white_wool')


@model('pendulum_bob', grip=(8, 0), motion='hammer')
def pendulum_bob(m):
    """The weight at the end of a clock pendulum: a long thin rod ending in a round brass lens, banded and with a lit eye in the middle."""
    haft(m, -8, 14, 1.4, night, brass, [(-7, -5), (5, 7)], cap=brass)
    m.cone(8, 14, 21, 1.4, 6.4, brass, steps=8, facets=14)
    m.cone(8, 21, 28, 6.4, 1.4, brass, steps=8, facets=14)
    m.cone(8, 20.4, 21.6, 6.9, 6.9, gold, steps=1, facets=14)
    m.box(6.2, 19.2, 5.8, 9.8, 22.8, 6.4, glow, glow=True)
    m.box(6.2, 19.2, 9.6, 9.8, 22.8, 10.2, glow, glow=True)
    m.box(7.2, 28, 7.2, 8.8, 31, 8.8, gold)


@model('saros_staff', grip=(8, 2), motion='staff')
def saros_staff(m):
    """A pole with a brass disc on top: two rings, a dark moon in the middle and a small world riding the rim."""
    haft(m, -10, 18, 1.4, night, brass, [(-9, -7), (4, 5)])
    m.ring(8, 24, 7.0, 1.0, 1.2, brass, segs=22, plane='xy')
    m.ring(8, 24, 4.4, 0.7, 1.0, gold, segs=16, plane='xy')
    m.gem(8, 24, 4.2, 2.0, night)
    m.gem(8, 24, 2.2, 1.4, glow, glow=True)
    for a, tex in ((40, blue), (160, red), (270, moon)):
        x, y = 8 + 7.0 * math.cos(math.radians(a)), 24 + 7.0 * math.sin(math.radians(a))
        m.box(x - 0.9, y - 0.9, 7.1, x + 0.9, y + 0.9, 8.9, tex)
    m.box(6.9, 16, 6.9, 9.1, 18, 9.1, brass)


pickaxe('lunar_pick', moon, 'wood_dark_oak', brass, accent=blue, length=22, style='straight')
toolaxe('cog_axe', steel, 'wood_birch', brass, accent=gold, length=21, style='felling')
shovel('regolith_spade', moon, 'wood_dark_oak', brass, length=24, style='square')
hoe('dust_rake', steel, 'wood_birch', brass, length=24, style='sickle')
fishing_rod('guy_line_rod', 'wood_bamboo', night, brass, accent=glow, length=36, style='reel')


@model('loose_cog', kind='block')
def loose_cog(m):
    m.cone(8, 1, 3.2, 4.4, 4.4, brass, steps=1, facets=14)
    for i in range(10):
        a = math.radians(i * 36)
        m.rbox(8 + math.cos(a) * 5.2, 2.1, 8 + math.sin(a) * 5.2, 1.8, 2.2, 1.4, brass, axis='y', angle=-i * 36)
    m.cone(8, 3.2, 4.4, 1.6, 1.6, gold, steps=1, facets=8)
    m.box(7.5, 3.0, 7.5, 8.5, 4.6, 8.5, glow, glow=True)


@model('pocket_planet', kind='block')
def pocket_planet(m):
    m.cone(8, 1.6, 6.4, 1.6, 4.6, blue, steps=4, facets=12)
    m.cone(8, 6.4, 11.2, 4.6, 1.6, blue, steps=4, facets=12)
    m.ring(8, 6.4, 6.6, 0.8, 0.8, gold, segs=18, plane='xz')
    m.box(12.6, 5.6, 7.2, 14.2, 7.2, 8.8, red)
    m.box(7.2, 9.0, 3.0, 8.8, 10.4, 4.6, moon)


@model('tally_stick', kind='block')
def tally_stick(m):
    m.box(1.5, 1.0, 6.4, 14.5, 3.0, 9.6, 'wood_oak')
    for i, x in enumerate((3.0, 5.0, 7.0, 9.0, 11.0, 13.0)):
        m.box(x, 3.0, 6.2, x + 0.5, 3.5, 9.8, night)
        if i % 5 == 4:
            m.box(x - 8, 3.0, 8.4, x + 0.5, 3.4, 8.8, night)
    m.box(0.8, 1.0, 6.0, 1.8, 3.4, 10.0, brass)
    m.box(14.2, 1.0, 6.0, 15.2, 3.4, 10.0, brass)


@model('armillary_helmet', kind='worn', gui=ICON_VIEW)
def armillary_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 12.4, 15.2, night)
    m.box(0.5, 10.4, 0.5, 15.5, 12.0, 15.5, brass)
    m.box(2.8, 7.2, 0.6, 13.2, 10.0, 1, night)
    m.box(3.6, 7.6, 0.4, 5.6, 9.2, 0.8, glow, glow=True)
    m.box(10.4, 7.6, 0.4, 12.4, 9.2, 0.8, glow, glow=True)
    m.ring(8, 15.2, 11.0, 0.7, 0.9, gold, segs=28, plane='xz')
    m.ring(8, 8.0, 11.6, 0.7, 0.9, brass, segs=28, plane='yz')
    for a, r, tex, big in ((20, 11.0, blue, 1.5), (110, 11.0, red, 1.1), (200, 11.0, moon, 1.3), (290, 11.0, gold, 1.0), (60, 11.0, steel, 0.8)):
        x, z = 8 + r * math.cos(math.radians(a)), 8 + r * math.sin(math.radians(a))
        m.box(x - big, 14.4 - big * 0.2, z - big, x + big, 14.4 + big * 1.8, z + big, tex)


@model('armillary_chestplate', kind='worn', gui=ICON_VIEW)
def armillary_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, night)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, brass)
    m.ring(8, 8, 3.6, 0.5, 0.7, gold, segs=16, zc=5.0)
    m.ring(8, 8, 2.2, 0.4, 0.7, brass, segs=12, zc=5.0)
    m.box(7.5, 7.5, 4.6, 8.5, 8.5, 5.2, glow, glow=True)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        m.box(x0, 9.6, 4.8, x1, 14, 11.2, night)
        m.box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.4, 11.4, brass)
    for x, tex in ((2.6, blue), (13.4, red)):
        m.box(x - 1.0, 14, 7, x + 1.0, 16, 9, tex)
    m.ring(8, 8, 7.8, 0.8, 0.9, brass, segs=22, zc=12.4)
    m.ring(8, 8, 5.0, 0.7, 0.9, gold, segs=16, zc=12.4)
    m.box(3.0, 7.6, 12.0, 13.0, 8.4, 12.8, gold)


icons('armillary', pieces=('leggings', 'boots'), main=brass, trim=gold, dark=night, accent=blue, lit=glow, legs='full', boots='tall')


@armor('armillary')
def armillary(s):
    """Night blue plate with brass bands, and the rings of an armillary sphere worn as a harness: a ring round the brow with five worlds on it, a
    sphere of rings across the chest and the same sphere opened out behind, one ring to each side of the spine."""
    s.ramp('night', ['4A5078', '2E3358', '1C2038', '0C0E1C'], 'NnoO')
    s.ramp('brass', ['FBE6A0', 'D9B36A', 'A07A38', '5C4220'], 'BbyY')
    s.ramp('gold', ['FFF4C0', 'F4C848', 'B88A20'], 'GgK')
    s.dot('L', 0xFFE8A0)
    s.dot('P', 0x5C9CF0)
    s.dot('R', 0xC8503C)
    s.dot('M', 0xD8D0C0)
    s.dot('E', 0x9CD870)
    s.dot('A', 0xE8A050)

    def loop(part, face, cx, cy, rx, ry, ch, steps=90):
        for i in range(steps):
            a = math.tau * i / steps
            part.put(face, int(round(cx + rx * math.cos(a))), int(round(cy + ry * math.sin(a))), ch)

    h = s.head
    h.shade('night')
    h.map('f', ['BbBbbBby', 'nNnnnnNo', 'nnnnnnno', 'nYLLLLYn', 'nnnnnnno', 'nNnnnnNo', 'nnnnnnno', 'bnNnnNny'])
    h.map('r', ['BbBbbBby', 'nNnnnnNo', 'nnnnnnno', 'nnnnnnno', 'nnnnnnno', 'nNnnnnNo', 'nnnnnnno', 'bnNnnNny'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['BbBbbBby', 'nNnnnnNo', 'nnnnnnno', 'nnnYYnno', 'nnnnnnno', 'nNnnnnNo', 'nnnnnnno', 'bnNnnNny'])
    h.map('t', ['BbbbbbbY'] + ['nnnnnnno'] * 6 + ['yYYYYYYY'])
    # The ring of worlds, a half pixel out from the head so it stands clear: a gold line with a planet set in it every few pixels.
    k = s.hat
    for face, planets in (('f', {1: 'P', 5: 'R'}), ('r', {3: 'M'}), ('b', {2: 'E', 6: 'A'}), ('l', {4: 'P'})):
        for x in range(8):
            k.put(face, x, 2, planets.get(x, 'G' if x % 2 == 0 else 'g'))
        for x in planets:
            k.put(face, x, 1, planets[x])
            k.put(face, x + 1, 1, planets[x])
            k.put(face, x + 1, 2, planets[x])
    k.put('f', 3, 6, 'B')
    k.put('f', 4, 6, 'b')
    loop(k, 't', 3.5, 3.5, 3.4, 3.4, 'B', 60)
    loop(k, 't', 3.5, 3.5, 1.7, 1.7, 'G', 36)
    for x, y, ch in ((6, 3, 'P'), (1, 2, 'R'), (3, 6, 'M'), (4, 1, 'A'), (3, 3, 'L')):
        k.put('t', x, y, ch)

    b = s.body
    b.shade('night')
    b.map('f', ['BbbbbbbY'] + ['nnnnnnno'] * 10 + ['BbBbbBby'])
    loop(b, 'f', 3.5, 5.5, 3.4, 4.4, 'G')
    loop(b, 'f', 3.5, 5.5, 1.8, 2.6, 'b', 60)
    b.hline('f', 5, 0, 7, 'B')
    for x, y, ch in ((1, 3, 'P'), (6, 8, 'R'), (3, 1, 'M'), (5, 9, 'E'), (6, 2, 'A'), (3, 5, 'L'), (4, 5, 'L')):
        b.put('f', x, y, ch)
    b.map('b', ['BbbbbbbY'] + ['nnnnnnno'] * 10 + ['BbBbbBby'])
    for face in 'rl':
        b.map(face, ['BbbY'] + ['nnno'] * 10 + ['bBby'])
    b.map('t', ['BbbbbbbY', 'nnnnnnno', 'nnnnnnno', 'yYYYYYYY'])
    a = s.arm
    a.shade('night')
    for face in 'frbl':
        a.map(face, ['BbbY', 'nnno', 'nPno', 'nnno', 'BbbY', 'nnno', 'nnno', 'nnno', 'BbbY', 'nnno', 'bBby', 'oooo'])
    a.put('f', 1, 2, 'P')
    a.put('r', 2, 2, 'R')
    a.put('b', 1, 2, 'M')
    a.put('l', 2, 2, 'E')
    a.map('t', ['BGgB', 'GooK', 'GooK', 'ByyB'])
    w = s.waist
    w.shade('night')
    for face in 'fb':
        w.map(face, ['BbbbbbbY', 'nnnnnnno', 'nnLLnnno', 'nnnnnnno', 'nnnnnnno', 'YyyyyyyY'], y=6)
    w.map('r', ['BbbY', 'nnno', 'nLno', 'nnno', 'nnno', 'YyyY'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('night')
    for face in 'frbl':
        g.map(face, ['BbbY'] + ['nnno'] * 4 + ['BbbY'] + ['nnno'] * 4 + ['bBby', 'oooo'])
    g.put('f', 1, 3, 'M')
    g.put('r', 2, 8, 'P')
    f = s.foot
    f.shade('night')
    for face in 'frbl':
        f.map(face, ['BbbY', 'nnno', 'nPno', 'nnno', 'bBby', 'YYYY'], y=6)
    f.map('u', ['YYYY', 'YooY', 'YooY', 'YYYY'])

    # Behind the shoulders: the sphere opened out. Each wing carries half of two rings and a bar across the middle, so the pair makes a whole.
    rows = []
    for y in range(20):
        row = ''
        for x in range(10):
            outer = abs((x / 9.2) ** 2 + ((y - 9.5) / 9.6) ** 2 - 1) < 0.22
            inner = abs((x / 5.2) ** 2 + ((y - 9.5) / 5.6) ** 2 - 1) < 0.34
            bar = y in (9, 10) and x < 10
            row += '#' if outer or inner or bar else '.'
        rows.append(row)
    copykit.armor_tool.WING_SHAPES['rings'] = rows
    wings(s, 'brass', 'rings', lining='night', edge='gold')
    q = s.wing
    for x, y, ch in ((9, 9, 'P'), (9, 10, 'P'), (0, 0, 'L'), (5, 2, 'R'), (5, 17, 'M'), (7, 13, 'A'), (2, 11, 'E'), (0, 19, 'L')):
        q.put('b', x, y, ch)
        q.put('f', 9 - x, y, ch)


# Who is still out there.

@humanoid('orrery_counter')
def counter(s):
    """A census taker in a long grey coat gone shiny at the elbows, a board strapped to the chest crowded with tally marks and a flat green cap."""
    s.ramp('coat', ['8E968E', '6A726A', '474E48', '262B27'], 'CcdD')
    s.ramp('page', ['F2EEDC', 'D0CAB4', 'A8A28C'], 'PpQ')
    s.ramp('skin', ['D8D0C4', 'B0A89C', '847E74'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 1, 1, 6, 9, 'P')
    for x in (1, 3, 5):
        for y in (2, 5, 8):
            s.body.vline('f', x, y, y + 1, 'D')
    s.body.hline('f', 3, 1, 4, 'D').hline('f', 6, 3, 6, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'dddd', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 8.4, 0, 8.6, 1.6, 8.6, '3A5A44')
    k.at(0, 7.2, 0, 9.8, 0.7, 9.8, '2A4234')
    k.at(4.4, 5.0, 0.4, 0.8, 3.4, 0.8, 'E0B060')
    k.at(0, 9.6, 0, 3.0, 0.8, 3.0, 'E0B060')


@humanoid('orrery_nudger')
def nudger(s):
    """A lamplighter who lit the last lamp and kept the pole: a long dark coat, a brass lantern worn over the whole head and a hand that is always already on your shoulder."""
    s.ramp('coat', ['58607C', '3E4660', '2A3048', '161A2C'], 'CcdD')
    s.ramp('brass', ['F2D890', 'D0A458', '8A6A30'], 'BbN')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').rect('f', 0, 8, 8, 8, 'B')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('brass')
    s.head.rect('f', 1, 2, 6, 6, 'D')
    k = s.kit
    k.at(0, 4.0, 0, 10.0, 9.6, 10.0, 'D0A458')
    k.at(0, 4.0, 0, 8.4, 8.0, 10.4, 'FFE8A0', glow=True)
    k.at(0, 10.2, 0, 11.0, 1.2, 11.0, '8A6A30')
    k.at(0, 11.8, 0, 4.0, 2.0, 4.0, 'D0A458')
    k.at(0, 13.2, 0, 1.4, 1.2, 1.4, '8A6A30')
    for x in (-4.9, 4.9):
        k.at(x, 4.0, 0, 0.5, 9.8, 0.5, '8A6A30')


@humanoid('orrery_remainder')
def remainder(s):
    """What is left over when everything has been counted out: a coat cut from ledger pages, one sleeve missing and a tilted brass ring about the head with one small blue world on it."""
    s.ramp('page', ['F0ECD8', 'D0C8AE', 'A49C86', '6A6454'], 'PpqQ')
    s.ramp('ink', ['4A4E60', '2E3244', '1A1C2A'], 'IiX')
    s.ramp('skin', ['CCC4B8', '9E968A', '76706A'], 'Hhj')
    s.cover('page')
    for y in range(1, 12, 3):
        s.body.hline('f', y, 1, 6, 'I')
    s.body.vline('f', 0, 0, 12, 'Q').vline('f', 7, 0, 12, 'Q')
    s.arm.shade('page', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['PpPp', 'IiIi', '____', '____', '____', '____', 'IiIi', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('page', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'X').rect('f', 5, 3, 7, 4, 'X').hline('f', 6, 3, 5, 'j')
    k = s.kit
    for i in range(14):
        a = math.tau * i / 14
        k.at(math.cos(a) * 6.8, 8.6 + math.sin(a) * 1.6, math.sin(a) * 6.8, 1.0, 0.8, 1.0, 'D9B36A' if i % 2 else 'F4C848', rot=('z', 16))
    k.at(6.8, 9.8, 0.4, 1.8, 1.8, 1.8, '5C9CF0')
    k.at(-5.8, 7.6, -3.2, 1.0, 1.0, 1.0, 'C8503C')


# Where they were. The floor of each stands at 6 and people stand at 7: the six blocks under it are what is left of the world it was cut from, so it hangs off the edge of a world with its root showing.

PAL = dict(moon='cc:moon_rind', core='cc:core_rock', brass='waxed_cut_copper', brass2='waxed_exposed_cut_copper', verd='waxed_oxidized_cut_copper', block='waxed_copper_block',
           gold='gold_block', bars='iron_bars', lamp='lantern', hang='lantern[hanging=true]', end='end_rod[facing=up]', sea='sea_lantern', glass='glass', pane='glass_pane',
           quartz='smooth_quartz', qb='quartz_bricks', qp='quartz_pillar[axis=y]', chisel='chiseled_quartz_block', black='black_concrete', white='white_concrete', gray='gray_concrete',
           lgray='light_gray_concrete', slab='dark_oak_slab[type=top]', beam='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]', plank='dark_oak_planks',
           lectern='lectern[facing=south]', shelf='bookshelf', barrel='barrel[facing=up]', rod='lightning_rod', chain='iron_chain[axis=y]', iron='iron_block', carpet='black_carpet',
           carpet2='gray_carpet', amethyst='amethyst_block', calcite='calcite', ladder='ladder[facing=west]', door='iron_door[facing=south,half=lower,hinge=left]',
           door2='iron_door[facing=south,half=upper,hinge=left]')


def plinth(b, cx, cz, radius):
    """The world the building was cut from: six layers narrowing downward, so the floor sits on a short upside down cone of rock."""
    for y in range(0, 6):
        r = max(3.0, radius * (0.4 + 0.6 * y / 5.0))
        b.disc(cx, y, cz, r, ['moon', 'core', 'core', 'moon'] if y % 2 else ['core', 'core', 'moon'])
    for a in range(0, 360, 60):
        b.line((cx + math.cos(math.radians(a)) * radius, 6, cz + math.sin(math.radians(a)) * radius), (cx + math.cos(math.radians(a)) * radius * 0.8, 1, cz + math.sin(math.radians(a)) * radius * 0.8), 'block')


def rail(b, cx, cz, radius, y, gap=None):
    """A brass rail round a round floor with a lamp on every ninth post. gap is an angle in degrees left open for a door."""
    for a in range(0, 360, 5):
        if gap is not None and abs((a - gap + 180) % 360 - 180) < 18:
            continue
        x, z = cx + math.cos(math.radians(a)) * radius, cz + math.sin(math.radians(a)) * radius
        b.set(x, y, z, 'bars')
        if a % 45 == 0:
            b.set(x, y + 1, z, 'lamp')


def dome(b, cx, cz, y0, radius, skin, band, every=3):
    """A clean hollow dome: a shell one block and a bit thick, with a band of another metal every few layers."""
    for y in range(y0, y0 + int(radius) + 1):
        r = math.sqrt(max(0.0, radius * radius - (y - y0 + 0.5) ** 2))
        if r < 1.0:
            b.disc(cx, y, cz, 1.2, band)
            continue
        b.disc(cx, y, cz, r, band if (y - y0) % every == 0 else skin, inner=max(0.0, r - 1.4))


post = c.build('orrery_counting_post', (21, 24, 21), 'the census post: a domed room where they counted the worlds from one slit in the roof, every night, and wrote the number on the wall; it was one higher each time, and the wall is full', **PAL)
plinth(post, 10, 10, 10)
post.disc(10, 6, 10, 10, ['quartz', 'quartz', 'calcite'])
post.disc(10, 6, 10, 8.4, ['qb', 'quartz', 'qb'])
post.disc(10, 6, 10, 4.2, 'black', inner=3.2)
for y in range(7, 13):
    post.disc(10, y, 10, 8.6, ['qb', 'qb', 'qb', 'calcite'], inner=7.3)
for a in range(0, 360, 45):
    px, pz = 10 + math.cos(math.radians(a)) * 8.0, 10 + math.sin(math.radians(a)) * 8.0
    post.fill(round(px), 7, round(pz), round(px), 12, round(pz), 'qp')
    post.set(round(px), 13, round(pz), 'brass')
for a in range(20, 360, 40):
    px, pz = 10 + math.cos(math.radians(a)) * 8.4, 10 + math.sin(math.radians(a)) * 8.4
    post.fill(round(px), 9, round(pz), round(px), 10, round(pz), 'pane')
post.disc(10, 13, 10, 8.8, 'brass', inner=7.2)
dome(post, 10, 10, 14, 8.2, 'verd', 'brass', every=3)
post.fill(9, 14, 0, 11, 23, 20, 'air')
post.fill(8, 7, 0, 12, 9, 3, 'air')
post.fill(8, 10, 1, 12, 10, 3, 'brass')
post.disc(10, 6, 1.5, 3.4, 'brass2')
post.fill(8, 7, 2, 8, 9, 2, 'qp').fill(12, 7, 2, 12, 9, 2, 'qp')
post.set(10, 11, 1, 'hang')
rail(post, 10, 10, 9.7, 7, gap=270)
# The orrery in the middle: a gold sun on a post, four brass orbits at different heights and a small world on each, held on iron bars.
post.fill(10, 7, 10, 10, 11, 10, 'iron')
post.ball(10, 14, 10, 1.6, 'gold')
for i, (rr, ang, tint, size) in enumerate(((2.8, 20, 'verd', 0.9), (4.2, 130, 'block', 1.1), (5.4, 235, 'verd', 1.0), (3.5, 300, 'gold', 0.8))):
    px, pz = 10 + math.cos(math.radians(ang)) * rr, 10 + math.sin(math.radians(ang)) * rr
    post.disc(10, 11 + i, 10, rr + 0.4, 'brass', inner=rr - 0.4)
    post.ball(px, 12 + i, pz, size, tint)
    post.line((10, 14, 10), (px, 12 + i, pz), 'bars')
# The tally wall: black panels with white marks in fives, floor to ceiling on the west side.
for z in range(5, 16):
    for y in (7, 8, 9, 10, 11):
        post.set(2, y, z, 'black')
        if (z - 5) % 6 != 5 and y in (8, 10):
            post.set(2, y, z, 'white')
for z in (6, 12):
    for y in (7, 9, 11):
        post.set(3, y, z + 1, 'white')
post.fill(16, 7, 11, 16, 7, 15, 'plank').fill(16, 8, 11, 16, 8, 15, 'slab')
post.set(16, 9, 13, 'lectern')
post.fill(12, 7, 16, 14, 8, 16, 'shelf').set(13, 7, 15, 'barrel')
post.fill(5, 7, 14, 6, 7, 15, 'carpet')
post.set(5, 8, 13, 'lamp').set(15, 7, 6, 'lamp').set(6, 12, 10, 'hang').set(14, 12, 10, 'hang')
post.litter(4, 7, 16, 16, 'carpet2', 0.04).decay(0.05, roles=['qb', 'quartz', 'glass'])
post.loot(15, 7, 14, 'west').loot(5, 7, 8, 'east', kind='barrel')
post.stand(11, 7, 5, yaw=0, look='armillary')
post.note(16, 9, 13, 'Count, Night 1', 'Counted 14 worlds from the dome. Wrote it down. Went to bed.\nNight 2. Counted 15. Looked at the sheet for night 1. It says 15.',
          'I did not change it. Somebody did. We are all being very calm about it.', facing='west')
post.note(13, 9, 16, 'Standing Order', 'Nobody counts alone. Two count and both say the number at the same moment.',
          'It fixes nothing. It is nice to say a number with somebody. We have kept the rule for that.', facing='north')

wind = c.build('orrery_winding_room', (23, 22, 23), 'the winding room: the clockwork needed a hand on the crank every shift; three shifts wound it before one asked what it drove, and they decided it was a fair question and carried on', **PAL)
plinth(wind, 11, 11, 11)
wind.disc(11, 6, 11, 11, ['core', 'moon', 'core'])
wind.fill(3, 6, 4, 19, 6, 18, ['plank', 'plank', 'slab'])
wind.walls(3, 7, 4, 19, 16, 18, ['brass', 'brass2', 'block', 'verd'])
for x in range(3, 20, 4):
    wind.fill(x, 7, 4, x, 16, 4, 'qp').fill(x, 7, 18, x, 16, 18, 'qp')
for z in (4, 9, 14, 18):
    wind.fill(3, 7, z, 3, 16, z, 'qp').fill(19, 7, z, 19, 16, z, 'qp')
for x in range(5, 18, 4):
    wind.fill(x, 11, 4, x + 2, 13, 4, 'pane').fill(x, 11, 18, x + 2, 13, 18, 'glass')
wind.fill(3, 17, 4, 19, 17, 18, 'brass')
for k, (x0, z0, x1, z1, role) in enumerate(((4, 5, 18, 17, 'brass2'), (6, 7, 16, 15, 'verd'), (8, 9, 14, 13, 'brass'))):
    wind.fill(x0, 18 + k, z0, x1, 18 + k, z1, role)
wind.fill(11, 21, 11, 11, 21, 11, 'gold')
wind.fill(10, 7, 18, 12, 9, 18, 'air').fill(9, 10, 18, 13, 10, 18, 'beam')
wind.disc(11, 6, 21, 3.2, 'brass2')
# The wheel: a ring of brass with eight spokes and a gold hub, stood on edge in the middle of the room with its crank sticking out in front.
wind.arc(11, 12, 11, 6.2, 0, 360, 'brass', axis='z', thick=0.8)
wind.arc(11, 12, 11, 3.6, 0, 360, 'verd', axis='z', thick=0.5)
for a in range(0, 360, 45):
    wind.line((11, 12, 11), (11 + 6.0 * math.cos(math.radians(a)), 12 + 6.0 * math.sin(math.radians(a)), 11), 'block', thick=0.4)
wind.ball(11, 12, 11, 1.7, 'gold')
wind.line((11, 12, 11), (11, 12, 15), 'iron')
wind.line((11, 12, 15), (11, 9, 15), 'iron')
wind.ball(11, 8.6, 15, 1.0, 'brass')
wind.fill(8, 7, 11, 14, 7, 11, 'block').fill(8, 8, 11, 8, 10, 11, 'block').fill(14, 8, 11, 14, 10, 11, 'block')
# Another wheel on the outside of the east wall, bigger, with the roof lamps on its spokes: this is the one you see from a distance.
wind.arc(21, 11, 11, 5.6, 0, 360, 'gold', axis='x', thick=0.7)
wind.arc(21, 11, 11, 3.0, 0, 360, 'brass', axis='x', thick=0.5)
for a in range(0, 360, 60):
    wind.line((21, 11, 11), (21, 11 + 5.4 * math.sin(math.radians(a)), 11 + 5.4 * math.cos(math.radians(a))), 'verd', thick=0.4)
wind.ball(21, 11, 11, 1.4, 'gold')
wind.line((20, 11, 11), (19, 11, 11), 'iron')
# A weight on a chain hanging from the roof beam, and a clock face on the north wall that stopped at a number.
wind.fill(17, 8, 9, 17, 16, 9, 'chain').fill(17, 7, 9, 17, 7, 9, 'iron').fill(17, 7, 8, 17, 7, 10, 'iron')
wind.disc(5, 13, 5, 2.4, 'white')
wind.set(5, 13, 5, 'black').set(5, 14, 5, 'black').set(5, 15, 5, 'black').set(6, 13, 5, 'black').set(7, 13, 5, 'black')
wind.fill(4, 7, 15, 8, 7, 15, 'plank').fill(4, 8, 15, 8, 8, 15, 'slab').set(5, 9, 15, 'lectern').set(6, 7, 16, 'barrel')
wind.fill(15, 7, 15, 18, 7, 16, 'carpet2').fill(18, 7, 12, 18, 9, 14, 'shelf')
wind.set(8, 14, 8, 'hang').set(14, 14, 15, 'hang').set(4, 7, 7, 'lamp').set(18, 7, 5, 'lamp')
rail(wind, 11, 11, 10.6, 7, gap=90)
wind.litter(4, 7, 18, 17, 'carpet', 0.05).decay(0.06, roles=['brass', 'brass2', 'glass', 'pane'])
wind.loot(18, 7, 6, 'west').loot(4, 7, 11, 'east', kind='barrel')
wind.stand(15, 7, 8, yaw=180, look='armillary')
wind.note(5, 9, 15, 'Winding Roster', 'Shift 1 wound. Shift 2 wound. Shift 3 asked what it was winding.',
          'The room agreed it was a good question. Shift 3 wound.', facing='north')
wind.note(14, 8, 11, 'Logbook', 'The wheel turns easier every year. We have not oiled it.',
          'We have stopped looking at what turns the other end of the shaft. It is better manners.', facing='south')

lens = c.build('orrery_lens_house', (19, 33, 19), 'the lens house: a tall round tower with the survey telescope in its roof; the last entry says there is a world that goes round nothing, and that somebody left a tag on it that says Spare', **PAL)
plinth(lens, 9, 9, 9)
lens.disc(9, 6, 9, 9, ['core', 'moon', 'core'])
lens.disc(9, 6, 9, 6.6, ['quartz', 'calcite', 'quartz'])
for y in range(7, 23):
    lens.disc(9, y, 9, 6.6, 'brass' if (y - 6) % 6 == 0 else ['qb', 'qb', 'qb', 'calcite'], inner=5.4)
for a in range(0, 360, 60):
    px, pz = 9 + math.cos(math.radians(a)) * 6.4, 9 + math.sin(math.radians(a)) * 6.4
    lens.fill(round(px), 7, round(pz), round(px), 22, round(pz), 'qp')
for y in (10, 16, 20):
    for a in (45, 135, 225, 315):
        px, pz = 9 + math.cos(math.radians(a)) * 6.5, 9 + math.sin(math.radians(a)) * 6.5
        lens.fill(round(px), y, round(pz), round(px), y + 1, round(pz), 'pane')
for y in (12, 18):
    lens.disc(9, y, 9, 5.4, ['plank', 'slab', 'plank'])
    lens.fill(14, y, 9, 14, y, 9, 'air').fill(13, y, 9, 13, y, 9, 'air')
lens.disc(9, 22, 9, 6.8, 'brass', inner=5.4)
lens.disc(9, 22, 9, 5.4, ['plank', 'slab', 'plank'])
dome(lens, 9, 9, 23, 6.6, 'verd', 'brass', every=3)
lens.fill(8, 23, 0, 10, 31, 18, 'air')
lens.fill(8, 7, 0, 10, 9, 3, 'air')
lens.fill(8, 10, 1, 10, 10, 3, 'brass')
lens.disc(9, 6, 1.5, 3.2, 'brass2')
for y in range(7, 23):
    lens.set(14, y, 9, 'ladder')
lens.fill(13, 12, 9, 14, 12, 9, 'air').fill(13, 18, 9, 14, 18, 9, 'air').fill(13, 22, 9, 14, 22, 9, 'air')
# The telescope: a stand on the deck and a copper tube leaning up through the slit, a glowing lens at its mouth.
lens.fill(9, 23, 9, 9, 24, 9, 'block')
lens.line((9, 24, 5), (9, 31, 14), 'block', thick=1.1)
lens.line((9, 24, 5), (9, 25, 6), 'gold', thick=1.4)
lens.ball(9, 31.4, 14.6, 1.6, 'sea')
lens.set(7, 23, 5, 'lectern')
lens.fill(5, 7, 12, 8, 7, 12, 'plank').fill(5, 8, 12, 8, 8, 12, 'slab').set(6, 9, 12, 'lectern').set(12, 7, 12, 'barrel')
lens.fill(4, 13, 8, 4, 15, 10, 'shelf').fill(14, 19, 12, 14, 21, 13, 'shelf')
lens.set(9, 11, 9, 'hang').set(9, 17, 9, 'hang').set(9, 21, 9, 'hang').set(5, 7, 9, 'lamp').set(12, 13, 12, 'lamp')
lens.litter(4, 7, 14, 14, 'carpet', 0.05).decay(0.05, roles=['qb', 'glass', 'pane'])
lens.loot(12, 13, 6, 'west').loot(13, 19, 11, 'north', kind='barrel')
lens.stand(5, 7, 10, yaw=90, look='armillary')
lens.note(6, 9, 12, 'Lens Log', 'Night 14. Saw a world with no number. Went to put one on it. Somebody had left a tag. The tag says Spare.',
          'There is a smaller body at the edge of the glass that does not go round anything. It does not seem to mind.', facing='north')
lens.note(7, 23, 5, 'Last Entry', 'We stopped counting the worlds and started counting the nights between counts. That number is the only one that stayed put.',
          'It is 14. It has been 14 for as long as I can remember it being a number.', facing='south')

boss = c.build('orrery_the_uncounted', (55, 36, 55), 'the world that was left over: the count came out one short every time, and the one is this, a round of moon with a bowl cut in the top of it and a ring of hour marks that nobody lit', **PAL)
boss.ball(27, 18, 27, 26, ['moon', 'moon', 'core', 'moon'], squash=0.62)
boss.fill(0, 19, 0, 54, 35, 54, 'air')
boss.disc(27, 18, 27, 26, ['moon', 'moon', 'calcite', 'moon'])
for ring in range(24, 0, -3):
    boss.disc(27, 18, 27, ring, ['moon', 'calcite', 'moon', 'core'] if ring % 6 else ['moon', 'moon', 'calcite'])
for y in (19, 20):
    boss.disc(27, y, 27, 25.8 - (y - 19), ['moon', 'core', 'moon', 'calcite'], inner=22.4 + (y - 19))
for a in range(0, 360, 30):
    ex, ez = 27 + 21 * math.cos(math.radians(a)), 27 + 21 * math.sin(math.radians(a))
    boss.disc(ex, 18, ez, 1.3, 'gold')
    boss.line((27 + 6 * math.cos(math.radians(a)), 18, 27 + 6 * math.sin(math.radians(a))), (27 + 19 * math.cos(math.radians(a)), 18, 27 + 19 * math.sin(math.radians(a))), 'lgray')
boss.disc(27, 18, 27, 5.5, 'gray').disc(27, 18, 27, 2.6, 'black').disc(27, 18, 27, 0.8, 'gold')
boss.disc(27, 18, 27, 23.4, 'gold', inner=22.8)
boss.line((27, 18, 27), (27, 18, 18), 'gold').line((27, 18, 27), (35, 18, 31), 'lgray')
for cx, cz, rr in ((14, 20, 3.4), (40, 18, 2.8), (42, 36, 3.8), (16, 38, 2.6), (30, 10, 2.2)):
    boss.disc(cx, 18, cz, rr, 'core').disc(cx, 18, cz, rr * 0.55, 'gray')
for dx, dz in ((-15, -15), (15, -15), (-15, 15), (15, 15)):
    px, pz = 27 + dx, 27 + dz
    boss.fill(px - 1, 19, pz - 1, px + 1, 19, pz + 1, 'quartz')
    boss.fill(px, 20, pz, px, 31, pz, 'chisel')
    for y in range(21, 31, 3):
        boss.set(px - 1, y, pz, 'black').set(px + 1, y, pz, 'black')
    boss.set(px, 32, pz, 'gold').set(px, 33, pz, 'end')
for a in range(0, 360, 60):
    ex, ez = 27 + 24 * math.cos(math.radians(a + 15)), 27 + 24 * math.sin(math.radians(a + 15))
    boss.fill(round(ex), 19, round(ez), round(ex), 23, round(ez), 'qp').set(ex, 24, ez, 'sea')
# The gate: a brass ring stood up at the south edge of the bowl with the way down inside it, on a plinth of the same rock the world is made of.
boss.disc(27, 18, 46, 4.2, 'core').disc(27, 19, 46, 3.2, 'amethyst').disc(27, 19, 46, 2.2, 'black')
boss.arc(27, 24, 46, 4.6, 0, 360, 'brass', axis='z', thick=0.7)
boss.arc(27, 24, 46, 3.2, 0, 360, 'gold', axis='z', thick=0.4)
boss.fill(23, 19, 46, 23, 22, 46, 'verd').fill(31, 19, 46, 31, 22, 46, 'verd')
boss.set(23, 23, 44, 'lamp').set(31, 23, 44, 'lamp').set(27, 29, 46, 'end')
boss.set(24, 19, 44, 'end').set(30, 19, 44, 'end')
boss.litter(4, 4, 50, 50, 'carpet2', 0.02)
boss.loot(27, 19, 41, 'south').loot(18, 19, 33, 'east')
boss.stand(36, 19, 33, yaw=270, look='armillary')
boss.note(27, 19, 38, 'Last Count', 'We counted every world and went round again. There was always one left over.',
          'We called it the remainder and then the spare and then the moon. It goes round nothing. We never counted it. That is why it is still counting us.', facing='north')
boss.lair((27, 19, 27), (27, 19, 46))
