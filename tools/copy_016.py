"""Copy 16, Saltglass: a listening post under a low white sun. Salt white, glass blue and the brown of old tape, with brass on every pipe."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('16')
c.world(sky=0xCFE8EE, fog=0xE6F1F3, clouds=0xFFFFFF, cloud_height=320, fog_end=300, sun_at=68, daylight=0.95, stars=0.0, sunlight=0xFFF1DA, light=0x2E383C,
        music='minecraft:music.game', particle='white_ash', chance=0.002)
c.biome('salt_flat', grass=0xEDEFEA, water=0x6FD0D8, sky=0xD2E8F0, fog=0xEAF2F4, particle='white_ash', chance=0.004, temp=0.9)
c.biome('glass_dunes', grass=0xBFE0DC, water=0x58B8C8, sky=0xBCE0EE, fog=0xDDEEF0, particle='end_rod', chance=0.002, temp=1.1)
c.biome('singing_spires', grass=0xA8D8DC, water=0x58B0C4, sky=0xA8D4E4, fog=0xC4E0E8, fog_end=150, particle='note', chance=0.004, temp=0.6)
c.biome('tape_drifts', grass=0xCDBFA8, water=0x6A5A48, sky=0xD8D0C4, fog=0xE6DED0, particle='ash', chance=0.004, temp=0.8)

c.ground('salt_crust', 'crackle', 0xEFEFEA, accent=0xCFD8D8)
c.ground('rock_salt', 'strata', 0xE0D2CC, accent=0xC9A59C, second=0xF2ECEA)
c.ground('dune_glass', 'sand', 0xCFE4E0, accent=0xF4FFFF)
c.ground('spire_glass', 'shards', 0x9ADCE4, accent=0xE8FFFF, second=0x5CA8BC)
c.ore('saltglass', 0xBFEFF2, 'shard', 'shards', 'plate', host='rock_salt')
c.ore('chime_quartz', 0xF0E8FF, 'bar', 'twins', 'rod', host='rock_salt')
c.ore('fulgur', 0xFFE066, 'hook', 'curl', 'coil', host='dune_glass')
c.ore('whitelye', 0xFFFFFF, 'drop', 'flakes', 'bead', host='salt_crust')
c.icon('low_note_reed', 0xC4A058, ['', '', '.......33', '......3113', '.....31123', '.....3112', '....31123', '....3112', '...31123', '...3112k', '..31123k', '..3112k', '.31123', '.3112', '.312', '.33'],
       k=0x3A2E1E)
c.food('salt_tablet', 'tablet', 0xEFF2F0, a=0xFFFFFF, b=0xC4D8DC, c=0x8AA4AC)
c.food('brine_tonic', 'flask', 0xBFEFF2, a=0xA8E4EC, b=0xE8FFFF, c=0x5CA0B0)

glassm = c.mat('c16_glass', 'crystal', 0xBFEFF2)
brass = c.mat('c16_brass', 'metal', 0xC8A058)
tape = c.mat('c16_tape', 'satin', 0x3A2A20)
salt = c.mat('c16_salt', 'enamel', 0xF2F4F2)
leather = c.mat('c16_leather', 'leather', 0x6A4A32)
wax = c.mat('c16_wax', 'clay', 0xE8D8A0)
glow = c.mat('c16_hum', 'energy', 0x9CF0FF)


@model('tuning_blade', grip=(8, 1), motion='greatsword')
def tuning_blade(m):
    """A tuning fork with a guard and a grip. The prongs are glass and the gap between them is lit, since it is the part that rings."""
    haft(m, -6, 4, 1.8, leather, brass, [(-5, -3), (0, 2)])
    m.box(5.2, 4, 7, 10.8, 5.2, 9, brass)
    m.box(7.2, 5.2, 7.2, 8.8, 11.5, 8.8, 'steel')
    m.arc(8, 12.4, 1.9, 180, 360, 1.3, 1.7, 'steel')
    m.box(5.2, 12.4, 7.1, 6.8, 30, 8.9, glassm)
    m.box(9.2, 12.4, 7.1, 10.8, 30, 8.9, glassm)
    m.box(5.0, 30, 7, 7.0, 31.2, 9, brass)
    m.box(9.0, 30, 7, 11.0, 31.2, 9, brass)
    m.box(7.7, 15, 7.7, 8.3, 28, 8.3, glow, glow=True)


@model('pipe_lance', grip=(8, 6), motion='polearm')
def pipe_lance(m):
    """One long pipe with a mouth cut in its side, a short bank of pipes at the heel and a glass point at the far end."""
    m.box(7, -12, 7, 9, 24, 9, glassm)
    for y in (-8, 0, 8, 16):
        m.box(6.6, y, 6.6, 9.4, y + 1, 9.4, brass)
    m.box(7.3, 3, 6.7, 8.7, 6, 7, tape)
    m.box(7.1, 6, 6.6, 8.9, 6.6, 7.1, brass)
    m.box(5, -14, 7.3, 6.4, -6, 8.7, glassm)
    m.box(9.6, -14, 7.3, 11, -9, 8.7, glassm)
    m.box(6.8, 23.6, 6.8, 9.2, 24.2, 9.2, tape)
    m.crystal(8, 24.2, 31, 1.5, glassm, tip=0.6)
    m.box(7.6, 8, 7.6, 8.4, 22, 8.4, glow, glow=True)


bow('aeolian_bow', glassm, brass, tape, accent=brass, glow=glow, length=36, style='long', string='white_wool')


@model('bellows_maul', grip=(8, 0), motion='hammer')
def bellows_maul(m):
    """A bellows on a handle: two boards and pleated leather between them, with the nozzle left on the end."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', brass, [(-7, -5), (8, 10)], cap=brass)
    m.box(3, 14, 5, 13, 15.4, 11, 'wood_dark_oak')
    for i in range(5):
        y = 15.4 + i * 1.8
        m.box(4.2, y, 5.6, 11.8, y + 1.4, 10.4, leather if i % 2 else tape)
        m.box(3.6, y + 1.4, 5.2, 12.4, y + 1.8, 10.8, 'wood_dark_oak') if i % 2 else None
    m.box(3, 24.4, 5, 13, 25.8, 11, 'wood_dark_oak')
    m.cone(8, 25.8, 31.5, 2.2, 0.8, brass, steps=3)
    m.box(7.5, 28, 7.5, 8.5, 31, 8.5, glow, glow=True)
    m.box(12.6, 12, 7.2, 14, 14.6, 8.8, brass)


@model('ear_trumpet', grip=(8, 2), motion='staff')
def ear_trumpet(m):
    """A horn on a staff with the bell turned up, a glass point inside it and a ring of brass round the throat."""
    haft(m, -10, 12, 1.5, 'wood_dark_oak', brass, [(-9, -7), (4, 5)])
    m.cone(8, 12, 28, 1.2, 6.4, brass, steps=7, facets=10)
    m.cone(8, 27.4, 28.2, 5.6, 5.6, tape, steps=1, facets=10)
    m.cone(8, 19, 19.9, 3.4, 3.4, glassm, steps=1, facets=10)
    m.crystal(8, 22, 27.8, 1.5, glassm, tip=0.3)
    m.box(7.6, 22, 7.6, 8.4, 26, 8.4, glow, glow=True)


pickaxe('sounding_pick', glassm, 'wood_dark_oak', brass, accent=brass, length=22, style='straight')
toolaxe('reed_axe', glassm, 'wood_birch', brass, accent=salt, length=21, style='hatchet')
shovel('brine_spade', salt, 'wood_dark_oak', brass, length=24, style='scoop')
hoe('salt_rake', 'steel', 'wood_birch', brass, length=24, style='hoe')
fishing_rod('tape_rod', 'wood_bamboo', tape, brass, accent=glow, length=36, style='reel')


@model('wax_plug', kind='block')
def wax_plug(m):
    m.cone(8, 1, 8, 3.6, 1.4, wax, steps=4)
    m.box(6.8, 8, 6.8, 9.2, 8.8, 9.2, wax)
    m.box(7.7, 8.8, 7.7, 8.3, 12.6, 8.3, tape)
    m.box(7.6, 3, 7.6, 8.4, 3.8, 8.4, glow, glow=True)


@model('spare_reel', kind='block')
def spare_reel(m):
    m.box(2.4, 1, 2.4, 13.6, 2.2, 13.6, 'steel')
    m.cone(8, 2.2, 3.4, 5.4, 5.4, 'steel', steps=1, facets=12)
    m.cone(8, 3.4, 4.6, 4.4, 4.4, tape, steps=1, facets=12)
    m.cone(8, 4.6, 5.8, 5.4, 5.4, 'steel', steps=1, facets=12)
    m.box(7.4, 5.8, 7.4, 8.6, 6.4, 8.6, brass)
    m.box(12, 2.2, 7, 14, 3, 9, glow, glow=True)


@model('wind_whistle', kind='block')
def wind_whistle(m):
    m.cone(8, 1, 3, 4.6, 5.4, salt, steps=2)
    m.cone(8, 3, 8.6, 5.4, 3.0, salt, steps=4, lean=1.4)
    m.cone(8, 8.6, 10, 3.0, 1.4, brass, steps=2, lean=2.2)
    m.box(7.2, 3.6, 3.6, 8.8, 5, 4.4, tape)
    m.box(7.6, 4, 3.4, 8.4, 4.6, 3.8, glow, glow=True)


@model('pipeglass_helmet', kind='worn', gui=ICON_VIEW)
def pipeglass_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 12.4, 15.2, glassm)
    m.box(0.5, 10.4, 0.5, 15.5, 12.0, 15.5, brass)
    m.box(2.8, 7.2, 0.6, 13.2, 10.0, 1, tape)
    m.box(3.6, 7.6, 0.4, 5.6, 9.2, 0.8, glow, glow=True)
    m.box(10.4, 7.6, 0.4, 12.4, 9.2, 0.8, glow, glow=True)
    for i, x in enumerate((3.0, 5.5, 8.0, 10.5, 13.0)):
        top = 20 + (2 - abs(i - 2)) * 3
        m.crystal(x, 12, top, 1.1, glassm, tip=0.25, lean=(i - 2) * 1.4, facets=6)
        m.box(x - 0.9, 12, 7, x + 0.9, 13, 9, brass)


@model('pipeglass_chestplate', kind='worn', gui=ICON_VIEW)
def pipeglass_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, 'wood_dark_oak')
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, brass)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        m.box(x0, 9.6, 4.8, x1, 14, 11.2, 'wood_dark_oak')
        m.box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.4, 11.4, brass)
        m.crystal((x0 + x1) / 2, 14, 19, 0.9, glassm, tip=0.3, facets=6)
    for i, x in enumerate((4.6, 6.2, 7.8, 9.4, 11.0)):
        top = 11 + (2 - abs(i - 2)) * 1.5 + 1
        m.crystal(x, 4, top, 0.8, glassm, zc=4.9, tip=0.2, lean=(i - 2) * 0.6, facets=6)
    m.box(6.8, 7, 4.6, 9.2, 8.4, 5, tape)


icons('pipeglass', pieces=('leggings', 'boots'), main=glassm, trim=brass, dark=tape, accent=salt, lit=glow, legs='full', boots='tall')


@armor('pipeglass')
def pipeglass(s):
    """A windchest of dark wood and brass with the pipes standing up out of it: one fan across the breast, a single tall pipe on each
    shoulder, a crest of five over a glass helm and a second fan of pipes folded out behind like a pair of wings."""
    s.ramp('glass', ['F4FFFF', 'C4EEF2', '86C8D4', '4A94A8'], 'GgvV')
    s.ramp('wood', ['7A6650', '564632', '3A2E1E', '1E160C'], 'WwoO')
    s.ramp('brass', ['F2DC98', 'C4A058', '80622C'], 'BbN')
    s.dot('L', 0xB4FAFF)

    def pipe(part, face, x, w, top, bottom, mouth=True):
        for y in range(top, bottom + 1):
            for dx in range(w):
                if y == top:
                    ch = 'B'
                elif y == bottom:
                    ch = 'V'
                elif mouth and y == bottom - 3 and w >= 2:
                    ch = 'O'
                elif mouth and y == bottom - 4 and w >= 2:
                    ch = 'N'
                else:
                    ch = 'G' if dx == 0 else 'v' if dx == w - 1 else 'g'
                part.put(face, x + dx, y, ch)

    h = s.head
    h.shade('glass')
    h.map('f', ['BbBbbBbN', 'GgGggGgv', 'GgvggvgV', 'OLOOOOLO', 'OOOOOOOO', 'GgvggvgV', 'bNbNbNbN', 'OgOgOgOg'])
    h.map('r', ['BbBbbBbN', 'GgGGgGgv', 'GgGGgvgV', 'GgvgVvgV', 'GgGGgvgV', 'GgvgVvgV', 'bNbNbNbN', 'OgOgOgOg'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['BbBbbBbN', 'GgGggGgv', 'GgGggGgv', 'GgGggGgv', 'GgGggGgv', 'GgGggGgv', 'bNbNbNbN', 'OgOgOgOg'])
    h.map('t', ['BbbbbbbN'] + ['GgvBbGgv'] * 6 + ['NbbbbbbN'])
    # The crest: five pipes stood up round the crown in a fan, tallest in the middle.
    s.hat.map('f', ['..G.G.G.', '.GgGgGgv', 'GgvgvgvV', 'BbBbbBbN', '........', '........', '........', '........'])
    s.hat.map('r', ['..G.G.G.', '.GgGgGgv', 'GgvgvgvV', 'BbBbbBbN', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['..G.G.G.', '.GgGgGgv', 'GgvgvgvV', 'BbBbbBbN', '........', '........', '........', '........'])
    s.hat.map('t', ['.BBBBBB.', 'BGgvgGgB', 'BGgvgGgB', 'BGgvgGgB', 'BGgvgGgB', 'BGgvgGgB', 'BGgvgGgB', '.BBBBBB.'])

    b = s.body
    b.shade('wood')
    b.map('f', ['BbbbbbbN'] + ['WwwwwwwO'] * 10 + ['BbBbbBbN'])
    pipe(b, 'f', 0, 2, 1, 10)
    pipe(b, 'f', 2, 2, 3, 10)
    pipe(b, 'f', 4, 2, 3, 10)
    pipe(b, 'f', 6, 2, 1, 10)
    b.map('b', ['BbbbbbbN', 'WwwwwwwO', 'WBwwwBwO', 'WwwwwwwO', 'WbwwwbwO', 'WwwwwwwO', 'WBwwwBwO', 'WwwwwwwO', 'WbwwwbwO', 'WwwwwwwO', 'WwwwwwwO', 'BbBbbBbN'])
    for face in 'rl':
        b.map(face, ['BbbN', 'WwwO', 'WwwO', 'WBwO', 'WwwO', 'WwwO', 'WwwO', 'WBwO', 'WwwO', 'WwwO', 'WwwO', 'BbbN'])
    b.map('t', ['BbbbbbbN', 'WwwwwwwO', 'WwwwwwwO', 'NNNNNNNN'])
    a = s.arm
    a.shade('wood')
    for face in 'frbl':
        a.map(face, ['BbbN', 'WwwO', 'WwwO', 'WwwO', 'BbbN', 'WwwO', 'WwwO', 'WBwO', 'WwwO', 'WwwO', 'bNbN', 'OOOO'])
    pipe(a, 'f', 1, 2, 0, 7)
    pipe(a, 'r', 1, 2, 0, 7)
    a.map('t', ['BGgB', 'GOOv', 'GOOv', 'BvvB'])
    w = s.waist
    w.shade('wood')
    for face in 'fb':
        w.map(face, ['BbbbbbbN', 'WwwwwwwO', 'WBwLLwBO', 'WwwwwwwO', 'WwwwwwwO', 'NNNNNNNN'], y=6)
    w.map('r', ['BbbN', 'WwwO', 'WBwO', 'WwwO', 'WwwO', 'NNNN'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('wood')
    for face in 'frbl':
        g.map(face, ['BbbN'] + ['WwwO'] * 10 + ['bNbN'])
    for face in 'fb':
        pipe(g, face, 0, 2, 2, 9)
        pipe(g, face, 2, 2, 4, 9)
    f = s.foot
    f.shade('wood')
    for face in 'frbl':
        f.map(face, ['BbbN', 'WwwO', 'WBwO', 'WwwO', 'bNbN', 'NNNN'], y=6)
    f.map('f', ['BbbN', 'WLLO', 'WBBO', 'WwwO', 'bNbN', 'NNNN'], y=6)
    f.map('u', ['NNNN', 'NwwN', 'NwwN', 'NNNN'])

    # The fan behind: five pipes, two wide, running from the hinge in lengths that fall away like a hand of cards.
    lens = [20, 17, 14, 11, 8]
    copykit.armor_tool.WING_SHAPES['pipes'] = [''.join('#' if y < lens[x // 2] else '.' for x in range(10)) for y in range(20)]
    wings(s, 'glass', 'pipes', lining='wood', edge='brass')
    k = s.wing
    for p, ln in enumerate(lens):
        for dx in range(2):
            for y in range(ln):
                x = p * 2 + dx
                if y < 2:
                    ch = 'B' if dx == 0 else 'b'
                elif y == ln - 1:
                    ch = 'V'
                elif y in (ln - 5, ln - 4) and ln > 9:
                    ch = 'O' if y == ln - 4 else 'N'
                else:
                    ch = ('G' if dx == 0 else 'v') if p % 2 == 0 else ('g' if dx == 0 else 'V')
                k.put('b', x, y, ch)
                k.put('f', 9 - x, y, 'W' if dx == 0 else 'w')


# Who is still out there.

@humanoid('saltglass_listener')
def listener(s):
    """An operator who sat down to listen and is still at it: a grey coat gone white with salt at the seams, headphones and one hand cupped to an ear."""
    s.ramp('coat', ['9AA6AC', '727E86', '4E5A62', '2C363C'], 'CcdD')
    s.ramp('salt', ['FFFFFF', 'DDE8EA', 'AEC2C8'], 'SsZ')
    s.ramp('skin', ['D8D4CC', 'B0AAA0', '847E76'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 2, 's').rect('f', 0, 6, 3, 8, 'S').rect('f', 5, 9, 8, 11, 'S')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['SsSs', 'ZSsZ', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    s.head.rect('f', 0, 0, 8, 1, 'S')
    k = s.kit
    k.at(0, 4.6, 0, 9.4, 0.8, 1.2, '2C363C')
    for x in (-4.9, 4.9):
        k.at(x, 0.4, 0, 1.6, 3.4, 3.4, '4E5A62')
        k.at(x * 1.06, 0.4, 0, 0.5, 2.4, 2.4, 'DDE8EA')
    k.at(-6.8, -0.6, 1.2, 3.8, 3.8, 0.8, 'AEC2C8', rot=('z', 18))
    k.at(0, 3.2, 4.1, 0.5, 4, 0.4, '2C363C', rot=('x', -20))


@humanoid('saltglass_chimer')
def chimer(s):
    """A body of clear glass with the pale of salt in it, and a wind chime for a crown: tubes of every length hung round the head."""
    s.ramp('glass', ['F4FFFF', 'C4EEF2', '86C8D4', '4A94A8'], 'GgvV')
    s.ramp('brass', ['F2DC98', 'C4A058', '80622C'], 'BbN')
    s.cover('glass')
    for part in (s.body, s.arm, s.leg):
        part.shade('glass')
    s.body.rect('f', 3, 2, 5, 9, 'v').rect('f', 0, 5, 8, 6, 'b').vline('f', 4, 2, 9, 'V')
    s.leg.shade('glass', tone=1)
    s.head.shade('glass')
    s.head.rect('f', 1, 3, 3, 4, 'V').rect('f', 5, 3, 7, 4, 'V').rect('f', 2, 6, 6, 6, 'v')
    k = s.kit
    k.at(0, 5.2, 0, 10, 0.8, 10, 'C4A058')
    k.at(0, 6.4, 0, 1, 1.6, 1, 'C4A058')
    for i, ang in enumerate(range(0, 360, 30)):
        x, z = math.cos(math.radians(ang)) * 5.6, math.sin(math.radians(ang)) * 5.6
        ln = 3.5 + (i * 5) % 7
        k.at(x, 5.0 - ln / 2, z, 1.2, ln, 1.2, 'F4FFFF' if i % 3 == 0 else 'C4A058' if i % 3 == 1 else '86C8D4')


@humanoid('saltglass_dishhead')
def dishhead(s):
    """The one who stayed at the dish. A long coat, one arm held up and for a head a receiving dish, tilted at the sky."""
    s.ramp('coat', ['8E8A82', '6A665E', '48443E', '2A2824'], 'CcdD')
    s.ramp('tape', ['6A4A32', '4A3222', '2A1C12'], 'TtX')
    s.ramp('skin', ['C8C0B4', '9E968A', '76706A'], 'Hhj')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').rect('f', 0, 7, 8, 8, 'T').rect('f', 0, 2, 2, 5, 'T')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 8, 'd')
    s.head.rect('f', 3, 3, 5, 5, 'X')
    k = s.kit
    for i, r in enumerate((11.0, 9.4, 7.8, 6.2, 4.6, 3.0)):
        k.at(0, 1 + i * 0.7, 3.4 + i * 0.4, r, 0.7, r, 'C8D0D2' if i % 2 else 'E8F0F0')
    k.at(0, 6.4, 6.6, 0.6, 0.6, 5.4, '4A3222', rot=('x', 10))
    k.at(0, 6.6, 9.6, 1.6, 1.6, 1.0, 'C4A058')


# Where they were. A floor is at y 0 and people stand at y 1.

hut = c.build('saltglass_dish_hut', (27, 19, 25), 'the operators hut at the foot of Dish 3: they pointed it at the usual place and nothing answered, so they kept listening in case it was shy',
              salt='cc:salt_crust', rock='cc:rock_salt', dune='cc:dune_glass', spire='cc:spire_glass', quartz='smooth_quartz', calcite='calcite', qb='quartz_bricks', qp='quartz_pillar[axis=y]',
              copper='waxed_oxidized_cut_copper', pane='glass_pane', glass='light_blue_stained_glass', lamp='lantern', hang='lantern[hanging=true]', rod='lightning_rod', end='end_rod[facing=up]',
              bars='iron_bars', iron='iron_block', black='black_concrete', brown='brown_concrete', carpet='black_carpet', note='note_block', sculk='sculk_sensor', sun='daylight_detector',
              deck='jukebox', shelf='chiseled_bookshelf[facing=south]', shelf2='chiseled_bookshelf[facing=west]', desk='dark_oak_slab[type=top]', chair='dark_oak_stairs[facing=east]',
              slab='smooth_quartz_slab[type=bottom]', bed='gray_bed[facing=north,part=foot]', bed2='gray_bed[facing=north,part=head]', door='iron_door[facing=west,half=lower,hinge=left]',
              door2='iron_door[facing=west,half=upper,hinge=left]', beam='stripped_dark_oak_log[axis=x]', barrel='barrel[facing=up]', cable='iron_chain[axis=y]', bell='bell[attachment=ceiling,facing=north]')
hut.fill(0, 0, 0, 26, 0, 24, ['salt', 'salt', 'rock', 'dune'])
# The dish: a mound of rock hollowed into a bowl and panelled, with a tripod over it holding the feed.
for x in range(0, 15):
    for z in range(5, 20):
        d = ((x - 7) ** 2 + (z - 12) ** 2) ** 0.5
        if d <= 7.3:
            top = 5 - round(4.2 * (1 - (d / 7.3) ** 2))
            hut.fill(x, 0, z, x, top - 1, z, 'rock')
            hut.set(x, top, z, 'iron' if d < 0.8 else 'carpet' if int(d) % 3 == 0 and d > 1.5 and int(d * 7) % 5 == 0 else 'quartz' if (int(d) + int(abs(x - 7) > abs(z - 12) * 0.7)) % 2 == 0 else 'calcite')
for ang in (30, 150, 270):
    import math
    ex, ez = 7 + 6.6 * math.cos(math.radians(ang)), 12 + 6.6 * math.sin(math.radians(ang))
    hut.line((ex, 4, ez), (7, 15, 12), 'bars')
hut.set(7, 15, 12, 'iron').fill(7, 16, 12, 7, 17, 12, 'copper').set(7, 18, 12, 'rod')
hut.line((7, 14, 12), (7, 2, 12), 'bars')
# The hut: quartz brick on a rock footing, a band of glass and a flat roof with the sensors on it.
hut.fill(15, 1, 7, 25, 1, 17, ['qb', 'qb', 'rock']).fill(16, 1, 8, 24, 1, 16, 'quartz')
hut.walls(15, 2, 7, 25, 4, 17, ['qb', 'qb', 'calcite', 'qb'])
for x in (15, 20, 25):
    for z in (7, 17):
        hut.fill(x, 1, z, x, 5, z, 'qp')
hut.fill(15, 5, 7, 25, 5, 17, 'beam').fill(16, 5, 8, 24, 5, 16, 'slab').fill(17, 6, 9, 23, 6, 15, 'slab')
hut.fill(16, 3, 7, 19, 3, 7, 'pane').fill(21, 3, 7, 24, 3, 7, 'pane').fill(16, 3, 17, 24, 3, 17, 'glass').fill(25, 3, 9, 25, 3, 15, 'pane')
hut.fill(15, 1, 12, 15, 3, 12, 'air').set(15, 1, 12, 'door').set(15, 2, 12, 'door2').fill(14, 1, 11, 14, 1, 13, 'quartz')
hut.set(17, 7, 10, 'sun').set(19, 7, 12, 'sun').set(21, 7, 10, 'sun').set(22, 7, 14, 'end').set(16, 7, 8, 'rod')
# Inside: the receivers along the north wall, a tape deck, a cot, a shelf of reels and the cable that runs out to the dish.
hut.fill(16, 2, 8, 24, 2, 8, 'desk').fill(16, 1, 8, 16, 1, 8, 'beam').fill(24, 1, 8, 24, 1, 8, 'beam').fill(20, 1, 8, 20, 1, 8, 'beam')
for x in (17, 19, 21, 23):
    hut.set(x, 3, 8, 'note')
hut.set(18, 3, 8, 'sculk').set(22, 3, 8, 'sculk').set(20, 3, 8, 'deck').set(18, 2, 10, 'chair').set(22, 2, 10, 'chair')
hut.fill(18, 1, 10, 18, 1, 10, 'chair').fill(22, 1, 10, 22, 1, 10, 'chair')
hut.fill(24, 1, 15, 24, 3, 16, 'shelf2').fill(19, 1, 16, 22, 3, 16, 'shelf').set(16, 1, 16, 'bed').set(16, 1, 15, 'bed2').set(23, 1, 12, 'barrel')
hut.fill(11, 1, 12, 14, 1, 12, 'carpet').fill(15, 1, 13, 20, 1, 13, 'carpet').fill(20, 1, 11, 20, 1, 13, 'carpet')
hut.set(18, 4, 12, 'hang').set(22, 4, 12, 'hang').set(17, 1, 9, 'lamp').set(24, 4, 16, 'bell')
hut.litter(16, 8, 24, 16, 'carpet', 0.05).decay(0.06, roles=['qb', 'glass', 'pane'])
for x, z in ((1, 2), (13, 2), (1, 22), (13, 22), (26, 3)):
    hut.set(x, 1, z, 'end')
hut.loot(24, 1, 13, 'west').loot(17, 1, 15, 'north', kind='barrel')
hut.stand(22, 1, 15, yaw=180, look='pipeglass')
hut.note(19, 3, 8, 'Log, Dish 3', 'Day 1. Pointed at the usual place. Nothing in it.\nDay 40. Still nothing. The nothing has a shape now.',
         'Day 41. Moved the dish one degree. The nothing moved with it.\nDay 90. We stopped moving the dish. We started asking it things.', facing='south')

lib = c.build('saltglass_tape_library', (33, 25, 17), 'the tape store: every reel was set to run for a week and the week was never called off, so they are on their ninth year of it',
              salt='cc:salt_crust', rock='cc:rock_salt', dune='cc:dune_glass', spire='cc:spire_glass', quartz='smooth_quartz', calcite='calcite', qb='quartz_bricks', qp='quartz_pillar[axis=y]',
              pane='glass_pane', glass='light_blue_stained_glass', lamp='lantern', hang='lantern[hanging=true]', bars='iron_bars', iron='iron_block', black='black_concrete',
              brown='brown_concrete', carpet='black_carpet', carpet2='brown_carpet', shelf='chiseled_bookshelf[facing=south]', shelf2='chiseled_bookshelf[facing=north]', books='bookshelf',
              desk='dark_oak_slab[type=top]', chair='dark_oak_stairs[facing=west]', beam='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]', barrel='barrel[facing=up]',
              chain='iron_chain[axis=y]', stair='quartz_stairs[facing=south]', door='iron_door[facing=south,half=lower,hinge=left]', door2='iron_door[facing=south,half=upper,hinge=left]',
              speaker='note_block', sculk='calibrated_sculk_sensor', end='end_rod[facing=up]', deck='jukebox', lectern='lectern[facing=west]')
lib.fill(0, 0, 0, 32, 0, 16, ['salt', 'salt', 'rock', 'dune'])
lib.fill(2, 0, 2, 30, 0, 14, ['quartz', 'quartz', 'calcite'])
lib.walls(2, 1, 2, 30, 6, 14, ['qb', 'qb', 'calcite', 'qb', 'rock'])
for x in range(2, 31, 4):
    lib.fill(x, 1, 2, x, 6, 2, 'qp').fill(x, 1, 14, x, 6, 14, 'qp')
for x in range(4, 29, 4):
    lib.fill(x, 3, 2, x + 2, 5, 2, 'pane').fill(x, 3, 14, x + 2, 5, 14, 'glass')
lib.fill(2, 7, 2, 30, 7, 2, 'beam').fill(2, 7, 14, 30, 7, 14, 'beam')
for x in range(2, 31, 4):
    lib.fill(x, 7, 2, x, 7, 14, 'beamz')
lib.gable(2, 8, 2, 30, 14, 'quartz_stairs', ridge='qb', end='qb', axis='x')
lib.fill(15, 1, 14, 17, 3, 14, 'air').set(15, 1, 14, 'door').set(15, 2, 14, 'door2').set(17, 1, 14, 'door').set(17, 2, 14, 'door2')
# Two aisles of shelves with a gap every sixth block, and in the aisles the racks where the reels turn.
for x in range(5, 28):
    if x % 6 != 0:
        lib.fill(x, 1, 4, x, 3, 4, 'shelf').fill(x, 1, 12, x, 3, 12, 'shelf2')
lib.fill(5, 4, 4, 27, 4, 4, 'books').fill(5, 4, 12, 27, 4, 12, 'books')
for x in (8, 14, 20, 26):
    lib.fill(x, 1, 8, x, 4, 8, 'bars').disc(x, 2, 8, 1.6, 'black').disc(x, 4, 8, 1.6, 'black').disc(x, 3, 8, 1.1, 'brown')
    lib.set(x, 5, 8, 'iron')
    lib.line((x, 3, 8), (x + 4, 1, 8 + (4 if x % 12 == 8 else -4)), 'carpet')
for x in range(4, 29, 3):
    lib.fill(x, 5, 7 + (x % 3), x, 7, 7 + (x % 3), 'chain')
for x in (8, 16, 24):
    lib.fill(x, 14, 8, x, 24, 8, 'iron')
    for y in (15, 22):
        lib.disc(x, y, 8, 3.2, 'black')
    for y in range(16, 22):
        lib.disc(x, y, 8, 2.2, 'brown')
    lib.set(x, 25, 8, 'iron') if False else None
lib.fill(3, 1, 8, 7, 1, 8, 'carpet2').fill(22, 1, 7, 29, 1, 7, 'carpet2')
# The transcription desk at the west end, and the horns on the east wall that played the reels out loud.
lib.fill(3, 2, 6, 3, 2, 10, 'desk').fill(3, 1, 6, 3, 1, 6, 'beamz').fill(3, 1, 10, 3, 1, 10, 'beamz').set(4, 1, 8, 'chair').set(3, 3, 8, 'lectern')
lib.set(3, 3, 6, 'sculk').set(3, 3, 10, 'deck').fill(4, 1, 5, 5, 1, 5, 'barrel')
for z in (6, 8, 10):
    lib.fill(29, 2, z, 29, 3, z, 'speaker')
    lib.line((30, 2, z), (30, 4, z), 'bars')
lib.set(10, 6, 8, 'hang').set(22, 6, 8, 'hang').set(16, 6, 8, 'hang').set(4, 1, 3, 'lamp').set(28, 1, 13, 'lamp')
lib.litter(3, 3, 29, 13, 'carpet', 0.04).litter(3, 3, 29, 13, 'carpet2', 0.03, seed=2).decay(0.07, roles=['qb', 'glass', 'pane'], keep=3)
lib.loot(27, 1, 13, 'north').loot(4, 1, 13, 'north', kind='barrel')
lib.note(3, 3, 8, 'Do Not Stop the Reels', 'The tapes were meant to run for a week. The week was ours. They are on their ninth year of it.',
         'We labelled every reel with what was on it. After the first year the labels were wrong and the reels were right. We have not changed the labels.', facing='east')

hall = c.build('saltglass_pipe_hall', (29, 26, 23), 'the hall where the post built an organ out of the spare receiver pipes to test them, and nobody could say after who had decided to play it',
               salt='cc:salt_crust', rock='cc:rock_salt', dune='cc:dune_glass', spire='cc:spire_glass', quartz='smooth_quartz', calcite='calcite', qb='quartz_bricks', qp='quartz_pillar[axis=y]',
               pane='glass_pane', glass='light_blue_stained_glass', clear='glass', lamp='lantern', hang='lantern[hanging=true]', bars='iron_bars', iron='iron_block', black='black_concrete',
               copper='waxed_exposed_cut_copper', rod='lightning_rod', note='note_block', sculk='sculk_sensor', end='end_rod[facing=up]', bench='dark_oak_stairs[facing=north]',
               desk='dark_oak_slab[type=top]', beam='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]', barrel='barrel[facing=up]', piston='piston[facing=up]',
               bell='bell[attachment=ceiling,facing=north]', slab='quartz_slab[type=top]', stair='quartz_stairs[facing=south]', carpet='black_carpet', deck='jukebox', lectern='lectern[facing=north]',
               fence='iron_bars')
hall.fill(0, 0, 0, 28, 0, 22, ['salt', 'salt', 'rock', 'dune'])
hall.fill(2, 0, 2, 26, 0, 20, ['quartz', 'calcite', 'quartz'])
hall.walls(2, 1, 2, 26, 9, 20, ['qb', 'qb', 'calcite', 'rock'])
for x in range(2, 27, 4):
    hall.fill(x, 1, 2, x, 10, 2, 'qp').fill(x, 1, 20, x, 10, 20, 'qp')
for z in (2, 8, 14, 20):
    hall.fill(2, 1, z, 2, 10, z, 'qp').fill(26, 1, z, 26, 10, z, 'qp')
for z in (4, 10, 16):
    hall.fill(2, 4, z, 2, 7, z + 2, 'pane').fill(26, 4, z, 26, 7, z + 2, 'glass')
hall.fill(2, 10, 2, 26, 10, 2, 'beam').fill(2, 10, 20, 26, 10, 20, 'beam')
for x in range(2, 27, 4):
    hall.fill(x, 10, 2, x, 10, 20, 'beamz')
hall.gable(2, 11, 2, 26, 20, 'quartz_stairs', ridge='qb', end='qb', axis='x')
hall.fill(13, 1, 20, 15, 4, 20, 'air').fill(12, 5, 20, 16, 5, 20, 'beam')
# The organ: nine pipes in a shallow arc against the north wall, longest at the ends, each with its mouth cut and a brass crown.
lengths = [24, 20, 16, 13, 10, 13, 16, 20, 24]
xs = [5, 8, 10, 12, 14, 16, 18, 20, 23]
for i, (x, ln) in enumerate(zip(xs, lengths)):
    z = 4 + abs(i - 4) // 2
    hall.tower(x, 1, ln, z, 1.6, 'glass' if i % 2 else 'clear', inside='air')
    hall.fill(x - 1, 1, z + 2, x + 1, 1, z + 2, 'qb').set(x, 3, z + 1, 'black').set(x, 4, z + 1, 'black').set(x, 5, z + 1, 'copper')
    hall.set(x, ln + 1, z, 'copper').set(x - 1, ln + 1, z, 'copper').set(x + 1, ln + 1, z, 'copper')
    hall.set(x, 2, z, 'sculk') if i % 4 == 0 else None
hall.fill(4, 1, 3, 24, 1, 3, 'iron')
hall.fill(3, 0, 3, 25, 0, 3, 'rock')
# The console, the bellows and the bench, set out in front.
hall.fill(10, 1, 11, 18, 1, 11, 'desk').fill(10, 2, 11, 18, 2, 11, 'note').set(14, 3, 11, 'lectern').fill(10, 1, 10, 10, 1, 10, 'beam').fill(18, 1, 10, 18, 1, 10, 'beam')
hall.set(12, 1, 13, 'bench').set(14, 1, 13, 'bench').set(16, 1, 13, 'bench').set(7, 1, 8, 'barrel').set(7, 2, 8, 'piston').set(21, 1, 8, 'barrel').set(21, 2, 8, 'piston')
hall.set(24, 1, 12, 'deck').fill(24, 1, 14, 24, 1, 16, 'carpet')
# Tuning forks stood along the east wall: two prongs and a stem, so people had something to check against.
for z in (8, 13, 17):
    hall.fill(25, 1, z, 25, 8, z, 'spire').fill(25, 1, z + 2, 25, 8, z + 2, 'spire').set(25, 1, z + 1, 'iron').fill(24, 1, z + 1, 24, 2, z + 1, 'iron')
hall.set(14, 9, 10, 'hang').set(8, 9, 14, 'hang').set(20, 9, 14, 'hang').set(14, 9, 16, 'bell').set(4, 1, 18, 'lamp').set(24, 1, 18, 'lamp')
hall.litter(3, 5, 25, 19, 'carpet', 0.04).decay(0.08, roles=['qb', 'glass', 'pane', 'calcite'], keep=4)
hall.loot(5, 1, 17, 'east').loot(23, 1, 6, 'south', kind='barrel')
hall.stand(21, 1, 17, yaw=90, look='pipeglass')
hall.note(14, 3, 11, 'Tuning Note', 'Whoever built the organ did not know how to build one. It plays anyway.',
          'The low pipe is the one we do not blow. It fills by itself when the wind is up. Count to forty and it is full.', facing='north')

boss = c.build('saltglass_sounding_floor', (55, 34, 55), 'the drum floor under the post, a ring of salt laid to hear the ground through; the lowest pipe stands at the edge with the way down in it',
               salt='cc:salt_crust', rock='cc:rock_salt', dune='cc:dune_glass', spire='cc:spire_glass', quartz='smooth_quartz', calcite='calcite', qb='quartz_bricks', iron='iron_block',
               black='black_concrete', brown='brown_concrete', copper='waxed_exposed_cut_copper', copper2='waxed_oxidized_cut_copper', glass='light_blue_stained_glass', clear='glass',
               end='end_rod[facing=up]', lamp='lantern', hang='lantern[hanging=true]', sculk='sculk_sensor', rod='lightning_rod', bars='iron_bars', bell='bell[attachment=ceiling,facing=north]',
               carpet='black_carpet', lectern='lectern[facing=north]', glow='sea_lantern')
boss.fill(0, 0, 0, 54, 0, 54, ['salt', 'rock', 'dune'])
for ring in range(26, 0, -1):
    role = ['quartz', 'salt', 'calcite', 'dune'][(ring // 3) % 4]
    boss.disc(27, 0, 27, ring, role)
boss.disc(27, 0, 27, 6, 'iron').disc(27, 0, 27, 5, 'black').disc(27, 0, 27, 2.5, 'iron').disc(27, 0, 27, 25.6, 'copper2', inner=25.6)
import math
for a in range(0, 360, 30):
    boss.line((27 + 7 * math.cos(math.radians(a)), 0, 27 + 7 * math.sin(math.radians(a))), (27 + 24 * math.cos(math.radians(a)), 0, 27 + 24 * math.sin(math.radians(a))), 'spire')
boss.tower(27, 1, 3, 27, 26, 'qb', inside=None)
for a in range(0, 360, 20):
    boss.set(27 + 26 * math.cos(math.radians(a)), 3, 27 + 26 * math.sin(math.radians(a)), 'air')
# The organ round the back: eleven pipes in a half circle, short at the ends and rising to the tallest in the middle.
for i in range(11):
    a = math.radians(205 + i * 13)
    px, pz = 27 + 22.5 * math.cos(a), 27 + 22.5 * math.sin(a)
    ln = 9 + (5 - abs(i - 5)) * 3
    boss.tower(round(px), 1, ln, round(pz), 2.2, 'clear' if i % 2 else 'glass', inside='air')
    boss.disc(round(px), ln + 1, round(pz), 2.2, 'copper')
    boss.set(round(px), 3, round(pz) + 2, 'black').set(round(px), 4, round(pz) + 2, 'copper')
# Four horns on the diagonals, bells turned up, and sensors set in the floor between the spokes.
for sx, sz in ((6, 6), (48, 6), (6, 48), (48, 48)):
    for i in range(7):
        boss.disc(sx, 1 + i, sz, 0.6 + i * 0.55, 'copper2', inner=0.4 + i * 0.55)
    boss.set(sx, 2, sz, 'glow').set(sx, 9, sz, 'end')
for a in range(15, 360, 30):
    boss.set(27 + 16 * math.cos(math.radians(a)), 1, 27 + 16 * math.sin(math.radians(a)), 'sculk')
# The lowest pipe, to the south: wide enough to walk into, open at the foot. The way down is inside it.
boss.tower(27, 1, 13, 48, 4.2, 'spire', inside='air')
boss.fill(26, 1, 52, 28, 5, 52, 'air').fill(25, 6, 52, 29, 6, 52, 'copper').disc(27, 14, 48, 4.2, 'copper', inner=3)
boss.set(27, 4, 44, 'lamp').set(25, 1, 50, 'end').set(29, 1, 50, 'end').set(27, 12, 44, 'hang')
boss.fill(26, 1, 46, 28, 1, 46, 'black').fill(27, 1, 47, 27, 1, 49, 'black')
boss.litter(3, 3, 51, 51, 'carpet', 0.03)
boss.loot(27, 1, 41, 'north').loot(18, 1, 33, 'east')
boss.stand(36, 1, 33, yaw=270, look='pipeglass')
boss.note(27, 1, 38, 'Last Entry', 'Everything we recorded was the same note. We played it back to check. It was a very long note and then it was over and then it was on again.',
          'It was always under everything. We only heard it once we turned the rest down.', facing='north')
boss.lair((27, 1, 27), (27, 1, 48))
