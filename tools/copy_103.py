"""Copy 103, Static: a channel that will not tune in. Grey snow and a faint green phosphor, with the three colours of a bad picture showing at the edges."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('103')
c.world(sky=0x9AA6AA, fog=0xB8C2C4, clouds=0xDDE2E2, cloud_height=300, fog_end=270, sun_at=72, daylight=0.9, stars=0.8, sunlight=0xE8F0F0, light=0x30383A,
        music='minecraft:music.game', particle='white_ash', chance=0.003)
c.biome('snow_field', grass=0xE2E8E8, water=0x9AB4B4, sky=0xB0BABC, fog=0xCDD5D6, particle='white_ash', chance=0.01, temp=0.2)
c.biome('test_card', grass=0xCFE0D0, water=0x8CB0C0, sky=0xA8B8C8, fog=0xC4D0DA, particle='end_rod', chance=0.002, temp=0.5)
c.biome('ghost_hills', grass=0xC8D0D8, water=0x8AA0B4, sky=0x9CA4B0, fog=0xB4BCC8, fog_end=190, particle='white_ash', chance=0.006, temp=0.4)
c.biome('hum_bars', grass=0xB0B8B4, water=0x7C9094, sky=0x8C9496, fog=0xA4ACAC, fog_end=170, particle='ash', chance=0.005, temp=0.6)

c.ground('static_snow', 'static', 0xDCE0E0, accent=0x8C9498, second=0xFFFFFF)
c.ground('raster_rock', 'strata', 0x4A5258, accent=0x6C767C, second=0x363C40)
c.ground('scan_block', 'lines', 0x20282C, accent=0x6CF0F0, second=0x9AB0A8)
c.ore('noisestone', 0xC4CCD0, 'flake', 'flakes', 'bead', host='raster_rock')
c.ore('bandwidth', 0xE05AC0, 'bar', 'twins', 'rod', host='static_snow')
c.ore('phosphor', 0x6CFF8E, 'star', 'shards', 'gem', host='raster_rock')
c.ore('snowglass', 0xD4F0FF, 'shard', 'crust', 'disc', host='scan_block')


def coin():
    """A round plate with a wave running across it that never repeats exactly."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 6.9:
                row += '.'
            elif d > 5.9:
                row += '2' if y < 8 else '5'
            elif abs(y - (7.5 + 3.4 * math.sin(x / 1.9 + 0.7) * (1 - abs(x - 7.5) / 12))) < 0.85:
                row += 'a'
            else:
                row += '1' if (x + y) % 5 == 0 else '3' if y < 8 else '4'
        rows.append(row)
    return rows


c.icon('carrier_tone', 0xA8B4B8, coin(), a=0x6CF0F0)
c.food('valve_soup', 'bowl', 0xC8A070, a=0xE8C890, b=0xA07848, c=0x7CFFA0)
c.food('snow_jar', 'jar', 0xE8F0F0, a=0xFFFFFF, b=0xC4E8F0, c=0x8AA4AC)

steel = c.mat('c103_steel', 'metal', 0xB4BEC2)
plastic = c.mat('c103_plastic', 'enamel', 0x6E7A7C)
cable = c.mat('c103_cable', 'satin', 0x1C2124)
paper = c.mat('c103_white', 'enamel', 0xF2F4F4)
glassm = c.mat('c103_glass', 'crystal', 0xB8F0F0)
phos = c.mat('c103_phos', 'energy', 0x7CFFA0)
cyang = c.mat('c103_cyan', 'energy', 0x6CF0F0)
magg = c.mat('c103_mag', 'energy', 0xF05AC8)
BAR = [c.mat('c103_bar%d' % i, 'enamel', col) for i, col in enumerate((0xF2F4F4, 0xF0E060, 0x6CF0F0, 0x7CFF8E, 0xF05AC8, 0xF05A5A, 0x5A7CF0))]


@model('vertical_hold', grip=(8, 1), motion='greatsword')
def vertical_hold(m):
    """A blade cut into scan lines that are each a little out of true, with one missing where the picture rolled off, a guard like the top of a set and a knob for a pommel."""
    haft(m, -6, 4, 1.8, cable, plastic, [(-5, -3), (0, 2)])
    m.cone(8, -9.4, -5.8, 2.7, 2.3, plastic, steps=2, facets=10)
    m.box(7.6, -8.6, 5.2, 8.4, -6.6, 6.2, phos, glow=True)
    m.box(4, 4, 6.4, 12, 5.8, 9.6, plastic)
    m.box(2.8, 3.6, 7, 4.4, 6.2, 9, steel)
    m.box(11.6, 3.6, 7, 13.2, 6.2, 9, steel)
    m.box(7.3, 5.8, 8.2, 8.7, 30, 9.0, steel)
    shifts = [0, 0.7, -0.4, 0.8, 0, -0.7, 0.5, 0, -0.5]
    for i in range(9):
        if i == 5:
            continue
        y = 6.2 + i * 2.6
        w = 6.2 - i * 0.34
        m.box(8 - w / 2 + shifts[i], y, 7.2, 8 + w / 2 + shifts[i], y + 1.9, 8.8, paper if i % 2 == 0 else steel)
        m.box(8 - w / 2 + shifts[i], y + 0.9, 7.0, 8 + w / 2 + shifts[i], y + 1.15, 7.2, cyang if i % 2 == 0 else magg, glow=True)
    m.crystal(8, 29.2, 31.8, 1.6, glassm, tip=0.5)


@model('dead_pixel', grip=(8, 1), motion='dagger')
def dead_pixel(m):
    """A short blade whose edge is a staircase of square pixels, and on the very tip the one that stays lit."""
    haft(m, -5, 4, 1.7, cable, plastic, [(-4, -2)], cap=plastic)
    m.box(5.2, 4, 6.8, 10.8, 5.4, 9.2, plastic)
    for i in range(5):
        m.box(6.6 + i * 0.45, 5.4 + i * 2.2, 7.2, 9.6 + i * 0.45, 7.7 + i * 2.2, 8.8, steel)
    m.box(8.3, 16.3, 7.3, 11.1, 18.8, 8.7, phos, glow=True)
    m.box(6.9, 5.4, 7.0, 7.3, 15, 7.2, cyang, glow=True)


bow('ghost_aerial', steel, cable, plastic, accent=glassm, glow=cyang, length=38, style='long', string='white_wool')


@model('burn_in_maul', grip=(8, 0), motion='hammer')
def burn_in_maul(m):
    """The tube of a set on a handle: casing, a screen with a bright cross burned into it that will not clear, and the neck of the tube behind."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', cable, [(-7, -5), (8, 10)], cap=plastic)
    m.box(2, 14, 4.2, 14, 25, 11.8, plastic)
    m.box(3, 15, 3.8, 13, 24, 4.2, cable)
    m.box(7.2, 16, 3.5, 8.8, 23, 3.9, phos, glow=True)
    m.box(4, 19, 3.5, 12, 20.4, 3.9, phos, glow=True)
    m.box(1.6, 14, 4, 2.4, 25, 12, steel)
    m.box(13.6, 14, 4, 14.4, 25, 12, steel)
    m.cone(8, 25, 29.6, 4.8, 1.8, plastic, steps=3)
    m.box(7.2, 29.6, 7.2, 8.8, 31, 8.8, steel)


@model('rotary_dial', grip=(8, 2), motion='staff')
def rotary_dial(m):
    """A staff with the dial of a telephone on top: a ring with nine finger holes, the stop for the thumb and the cord hanging down the shaft."""
    haft(m, -10, 14, 1.5, 'wood_dark_oak', cable, [(-9, -7), (3, 4)], cap=steel)
    m.box(8.7, -4, 7.5, 9.3, 14, 8.1, cable)
    m.ring(8, 22, 6.6, 1.5, 1.8, plastic, segs=14)
    for i in range(9):
        a = math.radians(40 + i * 30)
        x, y = 8 + math.cos(a) * 4.2, 22 + math.sin(a) * 4.2
        m.box(x - 0.8, y - 0.8, 7.1, x + 0.8, y + 0.8, 8.9, glassm)
    m.box(6.8, 20.8, 7.2, 9.2, 23.2, 8.8, steel)
    m.box(11.6, 16.2, 7.1, 13.6, 18, 8.9, steel)
    m.box(7, 14, 7, 9, 16.4, 9, plastic)
    m.box(7.6, 28.4, 7.6, 8.4, 30.4, 8.4, phos, glow=True)


pickaxe('aerial_pick', steel, 'wood_dark_oak', plastic, accent=glassm, length=22, style='straight')
toolaxe('cable_axe', steel, 'wood_dark_oak', cable, accent=plastic, length=21, style='hatchet')
shovel('tube_spade', plastic, 'wood_dark_oak', steel, length=24, style='square')
hoe('scan_hoe', steel, 'wood_dark_oak', plastic, length=24, style='hoe')
fishing_rod('coax_rod', steel, cable, plastic, accent=glassm, glow=phos, length=36, style='reel')


@model('hold_knob', kind='block')
def hold_knob(m):
    m.cone(8, 1, 3, 5.4, 5.0, plastic, steps=1, facets=12)
    m.cone(8, 3, 8.6, 3.4, 2.9, steel, steps=3, facets=12)
    m.box(7.5, 7.6, 3.6, 8.5, 8.8, 8, phos, glow=True)
    for a in range(0, 360, 45):
        m.box(8 + math.cos(math.radians(a)) * 5.9 - 0.4, 3.0, 8 + math.sin(math.radians(a)) * 5.9 - 0.4, 8 + math.cos(math.radians(a)) * 5.9 + 0.4, 3.8, 8 + math.sin(math.radians(a)) * 5.9 + 0.4, cable)


@model('colour_bar_card', kind='block')
def colour_bar_card(m):
    m.box(2, 1, 7.3, 14, 15, 8.7, paper)
    for i in range(7):
        m.box(2.6 + i * 1.6, 5, 7.1, 4.0 + i * 1.6, 14.4, 7.3, BAR[i])
    m.box(2.6, 2, 7.1, 13.4, 4.4, 7.3, cable)
    m.box(10, 2.6, 7.0, 12.8, 3.6, 7.1, phos, glow=True)


@model('lost_remote', kind='block')
def lost_remote(m):
    m.box(5, 1, 6.4, 11, 15, 9.6, plastic)
    m.box(5.4, 11.2, 6.2, 10.6, 13.8, 6.4, cable)
    for r in range(4):
        for k in range(2):
            m.box(5.9 + k * 2.4, 2.2 + r * 2, 6.1, 7.7 + k * 2.4, 3.6 + r * 2, 6.4, steel)
    m.box(9.3, 10.2, 6.0, 10.5, 11, 6.4, magg, glow=True)
    m.box(9.3, 2.2, 6.0, 10.5, 3.6, 6.4, phos, glow=True)
    m.box(7.2, 14.8, 7.2, 8.8, 15.8, 8.8, cable)


@model('scanline_helmet', kind='worn', gui=ICON_VIEW)
def scanline_helmet(m):
    """A television for a helm, with a corner knocked out of the casing, a face of snow on the screen, a strip of colour bars along the bottom and two aerials."""
    m.box(5.4, 2.6, 0.8, 15.2, 13.4, 15.2, plastic)
    m.box(0.6, 6.4, 0.8, 5.4, 13.4, 15.2, plastic)
    m.box(1.6, 7.4, 0.4, 14.4, 12.6, 1, cable)
    m.box(5.8, 3.6, 0.4, 14.4, 7.4, 1, cable)
    for i, y in enumerate((8.4, 10.0, 11.6)):
        m.box(1.6, y, 0.2, 14.4, y + 0.5, 0.5, phos if i % 2 == 0 else glassm, glow=i % 2 == 0)
    for i in range(7):
        m.box(5.8 + i * 1.2, 4.0, 0.2, 6.9 + i * 1.2, 5.6, 0.5, BAR[i])
    m.box(0.8, 13.4, 3, 15.2, 14.8, 13, steel)
    for sx, tip in ((4.4, 1.2), (11.6, 14.8)):
        m.beam((8, 14.8, 8), (tip, 25.5, 8), 0.9, 0.9, steel)
        m.box(tip - 0.7, 25.2, 7.3, tip + 0.7, 26.6, 8.7, phos, glow=True)


@model('scanline_chestplate', kind='worn', gui=ICON_VIEW)
def scanline_chestplate(m):
    """A chest of grey plate with a strip of colour bars across it, a pauldron on one side only, rows that have slipped and three bars of the signal standing up behind."""
    m.box(4, 2.6, 5.4, 12, 13, 10.6, plastic)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, steel)
    for i in range(8):
        m.box(4.2 + i * 0.95, 8.0, 5.0, 5.15 + i * 0.95, 10.4, 5.4, BAR[i % 7] if i < 7 else cable)
    for y in (5, 6.6, 11):
        m.box(4, y, 5.0, 12, y + 0.5, 5.4, cable)
    m.box(5.6, 6.0, 5.0, 12, 6.5, 5.4, steel)
    m.box(1, 9.6, 4.8, 4.2, 14, 11.2, plastic)
    m.box(0.8, 9.2, 4.6, 4.4, 10.4, 11.4, steel)
    m.box(11.8, 11.4, 4.8, 15, 14, 11.2, plastic)
    for i, top in enumerate((17, 12.5, 8)):
        m.box(5 + i * 2.2, 3, 10.6, 6.4 + i * 2.2, top, 11.8, BAR[i * 2 + 1] if i != 1 else cyang)
    m.box(10.4, 3, 10.6, 11.8, 5.5, 11.8, magg, glow=True)


icons('scanline', pieces=('leggings', 'boots'), main=plastic, trim=steel, dark=cable, accent=paper, lit=phos, legs='full', boots='shoes')


@armor('scanline')
def scanline(s):
    """Grey plate with the scan lines still running: a television for a helm, a chest of colour bars in a strip with two rows that have slipped, one arm short and a curtain of signal bars hung behind with gaps in it. A corner is gone from the helm and a band from the legs."""
    s.ramp('tube', ['E8ECEC', 'B8C2C4', '7E8A8E', '465156'], 'TtuU')
    s.ramp('ink', ['3C464A', '242C30', '12171A'], 'KkQ')
    for ch, col in (('w', 'F8FFFF'), ('y', 'F0E060'), ('c', '6CF0F0'), ('g', '7CFFA0'), ('m', 'F05AC8'), ('r', 'F05A5A'), ('b', '5A7CF0')):
        s.dot(ch, col)

    def lines(part, faces, ys, ref='k'):
        for face in faces:
            w = part.size(face)[0]
            for y in ys:
                part.hline(face, y, 0, w - 1, ref)

    h = s.head
    h.shade('tube')
    h.map('f', ['TTTTTTTT', 'TkwkKkwT', 'TKkwkkKT', 'TkkKwkkT', 'TwkkKwkT', 'TycgmrbT', 'ttuuuutt', '..uUuUUU'])
    for face in 'rl':
        h.shade('tube', faces=face)
        lines(h, face, (1, 3, 5))
    h.shade('tube', faces='b')
    lines(h, 'b', (1, 3, 5, 7))
    h.clear('b', 4, 5, 7, 7)
    h.map('t', ['TTTTTTTT', 'TttttttT', 'TtKttKtT', 'TttttttT', 'TttttttT', 'Tttttttt', 'TttttttT', 'UuuuuuuU'])
    s.hat.map('t', ['........', '..K..K..', '...K.K..', '....KK..', '........', '........', '........', '........'])
    s.hat.map('f', ['..K..K..', '........', '........', '........', '........', '........', '........', '........'])

    b = s.body
    b.shade('tube')
    lines(b, 'frbl', range(1, 12, 2))
    for x, ch in enumerate('wycgmrbK'):
        b.put('f', x, 3, ch)
        b.put('f', x, 4, ch)
    b.hline('f', 5, 0, 7, 'Q')
    b.map('f', ['uuuTTTtt', 'ttuuuTTT'], y=7)
    b.clear('f', 5, 9, 7, 11)
    b.put('f', 0, 0, None)
    b.put('f', 7, 0, None)
    b.map('b', ['TTTTTTTT'], y=0)
    for x in (1, 3, 5, 6):
        b.put('b', x, 9, 'K')

    a = s.arm
    a.shade('tube')
    lines(a, 'frbl', range(1, 12, 2))
    for face in 'frbl':
        a.clear(face, 0, 7, 3, 7)
    for face in 'fb':
        for x, ch in enumerate('wycg'):
            a.put(face, x, 0, ch)

    w = s.waist
    w.shade('tube')
    lines(w, 'fbrl', range(7, 12, 2))
    w.hline('f', 6, 0, 7, 'Q')
    w.hline('b', 6, 0, 7, 'Q')
    w.clear('f', 0, 11, 2, 11)

    g = s.leg
    g.shade('tube')
    lines(g, 'frbl', range(1, 12, 2))
    for face in 'frbl':
        g.clear(face, 0, 5, 3, 5)
    for x, ch in enumerate('ybmr'):
        g.put('f', x, 0, ch)

    f = s.foot
    f.shade('tube')
    for face in 'frbl':
        lines(f, face, (7, 9), 'k')
        f.hline(face, 11, 0, 3, 'Q')
    f.map('f', ['KkkK', 'kwwk'], y=8)
    f.map('u', ['QQQQ', 'QkkQ', 'QkkQ', 'QQQQ'])

    # The curtain behind: ten columns of signal, three of them gone and the rest cut to different lengths, each column one colour with the lines running through it.
    lens = [20, 20, 13, 13, 0, 17, 17, 9, 9, 0]
    copykit.armor_tool.WING_SHAPES['scan_bars'] = [''.join('#' if y < lens[x] else '.' for x in range(10)) for y in range(20)]
    wings(s, 'tube', 'scan_bars', lining='ink', edge='ink')
    k = s.wing
    hues = ['w', 'w', 'y', 'y', None, 'c', 'c', 'm', 'm', None]
    for x in range(10):
        if not hues[x]:
            continue
        for y in range(lens[x]):
            k.put('b', x, y, 'K' if y % 3 == 2 else hues[x])
            k.put('f', 9 - x, y, 'Q' if y % 2 else 'k')


# Who is still on the channel.

@humanoid('static_viewer')
def viewer(s):
    """Somebody who sat down to watch and went on watching: a grey dressing gown, a blanket round the shoulders and a television where the head was."""
    s.ramp('gown', ['9AA4A6', '78848A', '55626A', '343E44'], 'GgnN')
    s.ramp('blanket', ['C8B49C', 'A08C78', '786858'], 'BbX')
    s.ramp('skin', ['D0CCC4', 'A8A49C', '807C76'], 'Hhj')
    s.cover('gown')
    s.body.rect('f', 0, 0, 8, 2, 'B').rect('f', 0, 3, 8, 3, 'X').rect('f', 3, 5, 5, 11, 'N')
    s.arm.shade('gown', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['BbBb', 'XXXX', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('gown', tone=2)
    s.head.shade('gown')
    k = s.kit
    k.at(0, 0.4, 0, 10.6, 9.8, 10.6, '56626A')
    k.at(0, 0.4, 5.4, 8.4, 7, 0.6, '161C1E')
    k.at(0, 0.4, 5.8, 7, 0.5, 0.2, '7CFFA0', glow=True)
    k.at(0, 2.2, 5.8, 7, 0.5, 0.2, '9AB0A8')
    k.at(-2, -1.2, 5.8, 1.2, 1.2, 0.2, 'F8FFFF')
    k.at(1.6, -0.2, 5.8, 1.2, 1.2, 0.2, 'F8FFFF')
    k.at(0, -3.6, 5.8, 6, 0.8, 0.2, 'F0E060')
    k.at(-2.6, 7.2, 0, 0.6, 5.6, 0.6, 'C8D0D2', rot=('z', 24))
    k.at(2.6, 7.2, 0, 0.6, 5.6, 0.6, 'C8D0D2', rot=('z', -24))
    k.at(0, 4.8, 0, 10.6, 0.8, 10.6, '7E8A8E')


@humanoid('static_ghost')
def ghost(s):
    """What the picture left behind: a thin grey figure with its own outline doubled, one edge in cyan and the other in magenta, and two aerials for ears."""
    s.ramp('snow', ['F4F6F6', 'C8D0D2', '8C969A', '5A6468'], 'SsZz')
    s.ramp('skin', ['D8DCDC', 'AEB4B4', '868C8C'], 'Hhj')
    s.cover('snow')
    for part in (s.body, s.arm, s.leg):
        part.shade('snow')
    for y in range(0, 12, 2):
        s.body.hline('f', y, 0, 7, 's')
        s.leg.hline('f', y, 0, 3, 'Z')
    s.leg.shade('snow', tone=1)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'z').rect('f', 5, 3, 7, 4, 'z').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(-5.3, 0.4, 0, 0.8, 9, 8, '6CF0F0')
    k.at(5.3, 0.4, 0, 0.8, 9, 8, 'F05AC8')
    k.at(-2.8, 7.6, 0, 0.6, 7, 0.6, 'C8D0D2', rot=('z', 20))
    k.at(2.8, 7.6, 0, 0.6, 7, 0.6, 'C8D0D2', rot=('z', -20))
    k.at(-4.4, 11.4, 0, 1.6, 0.6, 0.6, '7CFFA0', glow=True, rot=('z', 20))
    k.at(4.4, 11.4, 0, 1.6, 0.6, 0.6, '7CFFA0', glow=True, rot=('z', -20))


@humanoid('static_cutter')
def cutter(s):
    """The one who edits. A long black smock, a mask of white snow with the eyes set off to one side as if they had been cut in later, and strips of film over both shoulders."""
    s.ramp('smock', ['5A6468', '3A4448', '242C30', '12171A'], 'MmoO')
    s.ramp('snow', ['F4F6F6', 'C8D0D2', '8C969A'], 'SsZ')
    s.ramp('skin', ['D0D4D4', 'A8ACAC', '808484'], 'Hhj')
    s.cover('smock')
    s.body.vline('f', 3, 0, 12, 'm').vline('f', 4, 0, 12, 'm').rect('f', 0, 6, 8, 6, 'O')
    s.arm.shade('smock', tone=1)
    s.leg.shade('smock', tone=2)
    s.head.shade('snow')
    s.head.rect('f', 0, 0, 8, 0, 'Z').rect('f', 2, 3, 3, 4, 'O').rect('f', 5, 4, 6, 5, 'O').hline('f', 6, 2, 5, 'j')
    k = s.kit
    for sign in (-1, 1):
        k.at(sign * 4.6, -4.5, 0.6, 1.8, 14, 4.8, '12171A')
        for i in range(5):
            k.at(sign * 4.6, -9.2 + i * 2.7, 3.1, 1.2, 1.4, 0.3, 'F0E060' if i % 2 else '6CF0F0')
    k.at(-2.4, 0.6, 4.4, 1.4, 1.2, 0.4, 'F05AC8', glow=True)
    k.at(2.2, -0.4, 4.4, 1.4, 1.2, 0.4, '6CF0F0', glow=True)


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(snow='cc:static_snow', rock='cc:raster_rock', scan='cc:scan_block', white='white_concrete', grey='gray_concrete', lgrey='light_gray_concrete', black='black_concrete',
           cyan='cyan_concrete', lime='lime_concrete', red='red_concrete', yellow='yellow_concrete', magenta='magenta_concrete', blue='blue_concrete', iron='iron_block',
           bars='iron_bars', sea='sea_lantern', lamp='lantern', hang='lantern[hanging=true]', glass='gray_stained_glass', pane='gray_stained_glass_pane', clear='glass_pane',
           rod='lightning_rod', end='end_rod[facing=up]', lit='redstone_lamp[lit=true]', copper='waxed_oxidized_cut_copper', copper2='waxed_exposed_cut_copper',
           quartz='smooth_quartz', spruce='spruce_planks', slog='stripped_spruce_log[axis=y]', slogx='stripped_spruce_log[axis=x]', slogz='stripped_spruce_log[axis=z]',
           barrel='barrel[facing=up]', chain='iron_chain[axis=y]', note='note_block', carpet='gray_carpet', carpet2='light_gray_carpet', carpet3='red_carpet')


def vdisc(b, cx, cy, z, r, role, hollow=0):
    """A disc standing upright in the plane of x and y."""
    for x in range(int(cx - r) - 1, int(cx + r) + 2):
        for y in range(int(cy - r) - 1, int(cy + r) + 2):
            d = math.hypot(x - cx, y - cy)
            if d <= r + 0.3 and d > hollow:
                b.set(x, y, z, role)


mast = c.build('static_relay_mast', (25, 52, 25), 'the relay that passed the last broadcast on to the next relay and went on passing it after the next relay was gone',
               **PAL, sstair='stone_brick_stairs[facing=south]', door='iron_door[facing=west,half=lower,hinge=left]', door2='iron_door[facing=west,half=upper,hinge=left]',
               desk='smooth_stone_slab[type=top]', chair='spruce_stairs[facing=west]')
mast.fill(0, 0, 0, 24, 0, 24, ['snow', 'snow', 'rock', 'lgrey'])
mast.fill(7, 0, 7, 17, 0, 17, ['grey', 'lgrey', 'grey'])
mast.fill(8, 20, 8, 16, 20, 16, 'grey').fill(9, 33, 9, 15, 33, 15, 'grey')
for y in range(1, 47):
    d = 2.0 * y / 46
    for sx in (0, 1):
        for sz in (0, 1):
            mast.set(10 + d + sx * (4 - 2 * d), y, 10 + d + sz * (4 - 2 * d), 'iron')
for y in range(4, 44, 5):
    d = 2.0 * y / 46
    lo, hi = 10 + d, 14 - d
    mast.line((lo, y, lo), (hi, y, lo), 'bars').line((lo, y, hi), (hi, y, hi), 'bars').line((lo, y, lo), (lo, y, hi), 'bars').line((hi, y, lo), (hi, y, hi), 'bars')
    d2 = 2.0 * (y + 5) / 46
    lo2, hi2 = 10 + d2, 14 - d2
    mast.line((lo, y, lo), (hi2, y + 5, lo2), 'bars').line((hi, y, hi), (lo2, y + 5, hi2), 'bars')
mast.fill(12, 46, 12, 12, 49, 12, 'iron').set(12, 50, 12, 'rod').set(12, 51, 12, 'end')
vdisc(mast, 12, 24, 17, 3.4, 'white')
vdisc(mast, 12, 24, 17, 1.2, 'lgrey')
mast.line((12, 24, 12), (12, 24, 17), 'bars').set(12, 24, 18, 'lit')
vdisc(mast, 9, 38, 5, 2.4, 'lgrey', hollow=1.2)
mast.line((12, 38, 12), (9, 38, 5), 'bars')
for x, z in ((1, 1), (23, 1), (1, 23), (23, 23)):
    mast.fill(x, 1, z, x, 4, z, 'iron').line((x, 4, z), (12, 38, 12), 'bars')
# The shed at the foot of the mast: concrete, a band of glass, a flat roof and the racks inside.
mast.walls(15, 1, 15, 23, 5, 22, ['grey', 'lgrey', 'grey', 'grey']).fill(15, 6, 15, 23, 6, 22, 'lgrey').fill(16, 6, 16, 22, 6, 21, 'grey')
mast.fill(15, 1, 18, 15, 3, 18, 'air').set(15, 1, 18, 'door').set(15, 2, 18, 'door2').fill(14, 1, 17, 14, 1, 19, 'lgrey')
mast.fill(17, 4, 15, 21, 4, 15, 'pane').fill(15, 4, 19, 15, 4, 21, 'pane').fill(23, 4, 16, 23, 4, 21, 'pane')
for z in (16, 20):
    mast.fill(21, 1, z, 22, 4, z + 1, 'iron')
    for y in (2, 3, 4):
        mast.set(21, y, z, 'lit').set(21, y, z + 1, 'black')
mast.fill(16, 1, 22, 22, 1, 22, 'black').fill(16, 2, 22, 22, 2, 22, 'desk').fill(17, 3, 22, 21, 4, 22, 'note')
mast.set(18, 1, 20, 'chair').fill(16, 1, 16, 20, 1, 16, 'carpet').fill(18, 1, 17, 18, 1, 21, 'carpet')
mast.set(16, 5, 21, 'hang').set(22, 5, 18, 'hang').set(19, 1, 16, 'lamp')
mast.litter(16, 16, 22, 21, 'carpet2', 0.05).decay(0.06, roles=['lgrey', 'pane', 'bars'], keep=3)
mast.loot(22, 1, 17, 'west').loot(16, 1, 21, 'north', kind='barrel')
mast.stand(17, 1, 18, yaw=270, look='scanline')
mast.note(20, 1, 19, 'Relay 7, Daily Check', 'Day 1. Received from Relay 6. Passed to Relay 8. They told us it was the easy post.\nDay 2. Same.',
          'Day 400. Relay 8 has stopped answering. We are passing it on anyway. Somebody further down may be listening.', facing='west')
mast.note(12, 1, 19, 'To the Next Relay', 'We are sending you everything we get. If you are there please say so.', 'If you are not there we will go on sending. It is no trouble. The dish was already pointed.', facing='north')

hut = c.build('static_listening_hut', (21, 23, 17), 'the hut where one operator tuned across the whole band every night to find out if anything was left, and found one voice, and kept finding it',
              **PAL, spstair='spruce_stairs[facing=south]', spstairn='spruce_stairs[facing=north]', door='spruce_door[facing=south,half=lower,hinge=left]', door2='spruce_door[facing=south,half=upper,hinge=left]',
              desk='spruce_slab[type=top]', chair='spruce_stairs[facing=south]', bed='gray_bed[facing=east,part=foot]', bed2='gray_bed[facing=east,part=head]', stove='furnace[facing=west]',
              brick='bricks', shelf='bookshelf', kettle='cauldron', plank='dark_oak_planks')
hut.fill(0, 0, 0, 20, 0, 16, ['snow', 'snow', 'rock'])
hut.walls(2, 1, 2, 18, 6, 14, ['spruce', 'spruce', 'slogz', 'spruce'])
for x in (2, 18):
    for z in (2, 14):
        hut.fill(x, 1, z, x, 6, z, 'slog')
hut.fill(3, 0, 3, 17, 0, 13, ['plank', 'spruce'])
hut.gable(2, 7, 2, 18, 14, 'spruce_stairs', ridge='spruce', end='spruce', axis='x')
hut.fill(10, 1, 14, 10, 3, 14, 'air').set(10, 1, 14, 'door').set(10, 2, 14, 'door2').fill(9, 1, 15, 11, 1, 15, 'lgrey')
hut.fill(5, 3, 14, 7, 4, 14, 'pane').fill(13, 3, 14, 15, 4, 14, 'pane').fill(2, 3, 6, 2, 4, 9, 'pane')
# The wall of sets on the north side: three frames, each a screen of nothing with one pixel that is not nothing.
for i, x0 in enumerate((3, 8, 13)):
    hut.fill(x0, 2, 3, x0 + 4, 5, 3, 'grey').fill(x0 + 1, 3, 3, x0 + 3, 4, 3, 'black')
    hut.set(x0 + 1 + (i * 2) % 3, 3 + i % 2, 3, 'white').set(x0 + 3 - i % 2, 4 - i % 2, 3, 'lime' if i == 1 else 'lgrey')
    hut.fill(x0 + 1, 1, 3, x0 + 3, 1, 3, 'iron')
hut.fill(4, 2, 6, 16, 2, 6, 'desk').fill(4, 1, 6, 4, 1, 6, 'slogx').fill(16, 1, 6, 16, 1, 6, 'slogx').fill(10, 1, 6, 10, 1, 6, 'slogx')
for x in (5, 8, 11, 14):
    hut.set(x, 3, 6, 'note').set(x + 1, 3, 6, 'lit')
hut.line((15, 3, 6), (15, 9, 6), 'bars').set(15, 10, 6, 'rod')
hut.set(10, 1, 8, 'chair').set(7, 1, 8, 'chair').set(3, 1, 12, 'bed').set(4, 1, 12, 'bed2').fill(17, 1, 5, 17, 3, 5, 'shelf').fill(17, 1, 7, 17, 3, 7, 'shelf')
hut.set(17, 1, 10, 'stove').fill(17, 2, 10, 17, 8, 10, 'brick').fill(17, 9, 10, 17, 9, 10, 'brick').set(16, 1, 12, 'kettle')
hut.fill(11, 1, 10, 14, 1, 10, 'carpet3').fill(11, 1, 11, 14, 1, 12, 'carpet3')
hut.set(10, 6, 8, 'hang').set(6, 1, 4, 'lamp').set(14, 1, 13, 'lamp')
hut.fill(10, 15, 8, 10, 20, 8, 'bars').fill(8, 17, 8, 12, 17, 8, 'bars').fill(9, 20, 8, 11, 20, 8, 'bars').set(10, 21, 8, 'rod').set(10, 22, 8, 'end')
hut.ball(2, 1, 15, 3.4, 'snow', squash=0.5).ball(19, 1, 3, 3.0, 'snow', squash=0.5)
hut.litter(4, 4, 16, 13, 'carpet2', 0.05).decay(0.05, roles=['spruce', 'pane'], keep=4)
hut.loot(16, 1, 4, 'west').loot(4, 1, 5, 'south', kind='barrel')
hut.stand(14, 1, 9, yaw=180, look='scanline')
hut.note(10, 1, 4, "Operator's Book", 'Day 12. Went across the whole band. On 41 there was a voice. It read out our names and then tomorrow\'s weather. We have not had tomorrow yet.',
         'Day 90. It only reads one name now. I will not say whose. I leave the set on in case it gets to the end.', facing='south')

studio = c.build('static_studio', (37, 22, 29), 'the studio where the programme was told to hold, so it held, and the sign over the door still says it is live',
                 **PAL, door='iron_door[facing=south,half=lower,hinge=left]', door2='iron_door[facing=south,half=upper,hinge=left]', desk='smooth_stone_slab[type=top]',
                 sofa='spruce_stairs[facing=south]', stairE='quartz_stairs[facing=east]', beam='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]',
                 bed='gray_bed[facing=north,part=foot]', bed2='gray_bed[facing=north,part=head]', wool='red_wool', blue_wall='light_blue_concrete', plank='spruce_planks',
                 chair='spruce_stairs[facing=east]', slab='spruce_slab[type=top]', tape='black_carpet')
studio.fill(0, 0, 0, 36, 0, 28, ['snow', 'snow', 'rock', 'lgrey'])
studio.fill(2, 0, 2, 34, 0, 26, ['grey', 'black', 'grey'])
studio.walls(2, 1, 2, 34, 12, 26, ['white', 'lgrey', 'white', 'grey'])
for x in range(2, 35, 4):
    studio.fill(x, 1, 26, x, 12, 26, 'grey')
studio.fill(2, 13, 2, 34, 13, 26, 'lgrey').fill(3, 12, 3, 33, 12, 25, 'black')
studio.walls(2, 14, 2, 34, 14, 26, 'grey')
# The fly tower over the stage, taller than the rest, a canopy over the door, fins along the front and a dish on the roof.
studio.fill(4, 12, 4, 20, 13, 15, 'air').walls(3, 13, 3, 21, 20, 16, ['white', 'lgrey', 'white', 'grey']).fill(3, 21, 3, 21, 21, 16, 'grey').fill(4, 21, 4, 20, 21, 15, 'lgrey')
for z in (3, 9, 16):
    studio.fill(3, 14, z, 21, 14, z, 'iron')
studio.fill(14, 5, 27, 22, 5, 28, 'grey').fill(14, 1, 28, 14, 4, 28, 'iron').fill(22, 1, 28, 22, 4, 28, 'iron')
for x in range(2, 35, 4):
    if not 12 <= x <= 24:
        studio.fill(x, 1, 27, x, 6, 27, 'grey')
vdisc(studio, 28, 17, 20, 3.2, 'white')
vdisc(studio, 28, 17, 20, 1.2, 'iron')
studio.fill(28, 14, 20, 28, 16, 20, 'iron').line((28, 17, 20), (28, 17, 24), 'bars')
studio.fill(8, 15, 20, 8, 19, 20, 'bars').fill(6, 18, 20, 10, 18, 20, 'bars').set(8, 20, 20, 'rod')
# The sign: two words in lamps on a black board above the door, and the lamps are lit.
studio.fill(6, 7, 27, 30, 13, 27, 'black').fill(6, 6, 27, 30, 6, 27, 'iron')
letters = {'O': ['XXX', 'X.X', 'X.X', 'X.X', 'XXX'], 'N': ['X.X', 'XXX', 'XXX', 'X.X', 'X.X'], 'A': ['.X.', 'X.X', 'XXX', 'X.X', 'X.X'],
           'I': ['XXX', '.X.', '.X.', '.X.', 'XXX'], 'R': ['XX.', 'X.X', 'XX.', 'X.X', 'X.X']}
x = 8
for word in ('ON', 'AIR'):
    for ch in word:
        for dy, row in enumerate(letters[ch]):
            for dx, cell in enumerate(row):
                if cell == 'X':
                    studio.set(x + dx, 12 - dy, 28, 'lit')
        x += 4
    x += 3
studio.fill(17, 1, 26, 19, 4, 26, 'air').set(17, 1, 26, 'door').set(17, 2, 26, 'door2').set(19, 1, 26, 'door').set(19, 2, 26, 'door2').fill(16, 1, 27, 20, 1, 27, 'lgrey')
studio.fill(4, 4, 26, 8, 6, 26, 'pane').fill(28, 4, 26, 32, 6, 26, 'pane')
# The stage: a platform with a set on it, a living room that has never been lived in, and lights hung over it all.
studio.fill(5, 1, 5, 19, 1, 15, ['plank', 'spruce'])
studio.fill(6, 2, 5, 18, 9, 5, 'blue_wall').fill(10, 4, 5, 14, 7, 5, 'clear').fill(9, 3, 5, 9, 8, 5, 'wool').fill(15, 3, 5, 15, 8, 5, 'wool')
studio.fill(8, 2, 9, 12, 2, 9, 'sofa').fill(8, 3, 10, 12, 3, 10, 'slab').fill(9, 2, 12, 11, 2, 12, 'slab').set(10, 3, 12, 'lamp').fill(8, 2, 11, 12, 2, 13, 'carpet3')
studio.fill(15, 2, 8, 15, 4, 8, 'iron').set(15, 5, 8, 'sea')
for z in (4, 10, 16, 22):
    studio.fill(4, 11, z, 32, 11, z, 'bars')
for x in range(5, 32, 5):
    for z in (4, 10, 16, 22):
        studio.set(x, 10, z, 'lit')
for cx, cz in ((10, 16), (20, 17)):
    studio.fill(cx, 1, cz, cx, 2, cz, 'iron').fill(cx - 1, 3, cz, cx + 1, 4, cz + 2, 'black').set(cx, 3, cz - 1, 'end').set(cx, 4, cz - 1, 'iron')
for dx in range(3):
    studio.fill(14 + dx * 3, 1, 18, 14 + dx * 3, 1, 22, 'tape')
studio.fill(21, 1, 6, 28, 1, 15, 'lgrey')
for i in range(4):
    if i:
        studio.fill(22 + i, 2, 6, 22 + i, 1 + i, 15, 'lgrey')
    studio.fill(22 + i, 2 + i, 6, 22 + i, 2 + i, 15, 'stairE')
# The control room on the east side, up two steps, with a window on to the stage and a desk of switches.
studio.fill(29, 1, 4, 33, 1, 22, 'grey').fill(29, 2, 4, 29, 6, 22, 'grey').fill(29, 7, 4, 33, 7, 22, 'lgrey').fill(33, 2, 4, 33, 6, 22, 'grey')
studio.fill(29, 3, 6, 29, 5, 20, 'clear').fill(29, 2, 12, 29, 4, 13, 'air')
studio.fill(31, 2, 7, 31, 2, 19, 'desk').fill(31, 3, 7, 31, 3, 19, 'note').fill(32, 3, 8, 32, 5, 18, 'black')
for z in range(9, 18, 2):
    studio.set(32, 4, z, 'white').set(32, 3, z + 1, 'lime')
studio.set(30, 2, 10, 'chair').set(30, 2, 15, 'chair').set(31, 6, 12, 'hang').set(31, 6, 17, 'hang')
# The green room behind the stage.
studio.fill(3, 1, 18, 12, 5, 18, 'grey').fill(13, 1, 18, 13, 5, 25, 'grey').fill(8, 1, 18, 8, 3, 18, 'air')
studio.fill(6, 1, 24, 12, 1, 24, 'desk').set(4, 1, 22, 'bed').set(4, 1, 21, 'bed2').fill(7, 3, 25, 11, 4, 25, 'clear')
for x in (7, 9, 11):
    studio.set(x, 2, 24, 'lamp')
studio.litter(6, 6, 33, 25, 'carpet2', 0.04).decay(0.07, roles=['white', 'pane', 'clear', 'lit'], keep=4)
studio.loot(32, 2, 20, 'west').loot(7, 1, 23, 'south', kind='barrel')
studio.stand(15, 2, 13, yaw=180, look='scanline')
studio.note(14, 1, 7, 'Running Order', '19:00 Titles. 19:02 Welcome. 19:03 Guest. 19:30 Goodnight.\nWe got as far as the guest.',
            'Nobody could say who the guest was. The chair is still warm.', facing='south')
studio.note(31, 2, 21, 'Control Room Log', 'The floor manager said hold. We held. The floor manager has gone and we are still holding.',
            'The ON AIR light is lit. We checked the switch and the switch is off. Somebody should tell the light.', facing='west')

boss = c.build('static_transmitter_floor', (57, 36, 57), 'the transmitter field at the end of the channel: rings laid out on the ground to carry one signal and one hut where the way down is kept',
               **PAL, rod2='lightning_rod', ring1='white_concrete', ring2='black_concrete', ring3='gray_concrete', ring4='cyan_concrete', door='iron_door[facing=south,half=lower,hinge=left]',
               door2='iron_door[facing=south,half=upper,hinge=left]', tape='black_carpet', desk='smooth_stone_slab[type=top]', chair='spruce_stairs[facing=north]')
boss.fill(0, 0, 0, 56, 0, 56, ['snow', 'rock', 'snow'])
for ring in range(27, 0, -1):
    boss.disc(28, 0, 28, ring, ['ring1', 'ring3', 'ring2', 'ring3'][(ring // 3) % 4])
boss.disc(28, 0, 28, 5.5, 'iron').disc(28, 0, 28, 4.5, 'black').disc(28, 0, 28, 2.5, 'iron').disc(28, 0, 28, 26.6, 'ring4', inner=26.6)
for a in range(0, 360, 45):
    boss.line((28 + 6 * math.cos(math.radians(a)), 0, 28 + 6 * math.sin(math.radians(a))), (28 + 25 * math.cos(math.radians(a)), 0, 28 + 25 * math.sin(math.radians(a))), 'scan')
# The seven bars laid out along the north side as a test card, each a block wide and a slab high.
for i, role in enumerate(('white', 'yellow', 'cyan', 'lime', 'magenta', 'red', 'blue')):
    boss.fill(14 + i * 4, 1, 4, 17 + i * 4, 2, 7, role)
# The mast to the north and the dish to the east: what is sending.
for y in range(1, 33):
    d = 3.0 * y / 33
    for sx in (0, 1):
        for sz in (0, 1):
            boss.set(25 + d + sx * (6 - 2 * d), y, 11 + d + sz * (6 - 2 * d), 'iron')
for y in range(3, 31, 5):
    d = 3.0 * y / 33
    lo, hi = 25 + d, 31 - d
    boss.line((lo, y, 11 + d), (hi, y, 11 + d), 'bars').line((lo, y, 17 - d), (hi, y, 17 - d), 'bars').line((lo, y, 11 + d), (lo, y, 17 - d), 'bars').line((hi, y, 11 + d), (hi, y, 17 - d), 'bars')
boss.fill(28, 33, 14, 28, 34, 14, 'iron').set(28, 35, 14, 'end')
vdisc(boss, 28, 24, 19, 4.4, 'white')
vdisc(boss, 28, 24, 19, 1.6, 'iron')
boss.line((28, 24, 14), (28, 24, 19), 'bars')
for a in range(0, 360, 60):
    px, pz = round(28 + 25 * math.cos(math.radians(a + 30))), round(28 + 25 * math.sin(math.radians(a + 30)))
    boss.fill(px, 1, pz, px, 9, pz, 'grey')
    boss.set(px, 10, pz, 'lit')
# The feed hut to the south, open on its north side, with the way down at the back of it.
boss.walls(22, 1, 44, 34, 5, 54, ['grey', 'lgrey', 'grey']).fill(22, 6, 44, 34, 6, 54, 'lgrey').fill(23, 1, 45, 33, 5, 53, 'air').fill(26, 1, 44, 30, 4, 44, 'air')
boss.fill(24, 0, 48, 32, 0, 53, 'black')
boss.set(24, 5, 47, 'hang').set(32, 5, 47, 'hang')
boss.fill(25, 1, 53, 31, 1, 53, 'desk').fill(25, 2, 53, 31, 2, 53, 'note').set(28, 1, 52, 'chair')
boss.litter(3, 3, 53, 40, 'tape', 0.03)
boss.loot(33, 1, 48, 'west').loot(23, 1, 48, 'east')
boss.stand(40, 1, 30, yaw=270, look='scanline')
boss.note(28, 1, 40, 'Please Stand By', 'We are the last thing on this channel. We said please stand by and then there was nobody left to be asked.',
          'We have said it so often that it is the programme now. The carrier is the part that holds still while the rest of us talk. Nobody is talking. It holds anyway.', facing='north')
boss.lair((28, 1, 28), (28, 1, 50))
