"""Copy 63, Stopped Storm: a storm held still the second before it hit the camp. Bruise slate and cloud white with the yellow of a bolt, rain pale as a window."""

import math
import random

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('63')
c.world(sky=0x3C4560, fog=0x5A6680, clouds=0x9AA6C0, cloud_height=300, fog_start=30, fog_end=260, sun_at=78, daylight=0.62, stars=0.0, sunlight=0xE4ECFF, light=0x232C44,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='electric_spark', chance=0.0015)
c.biome('glass_grove', grass=0x66708A, water=0x4A5E8A, sky=0x3A4262, fog=0x59627E, particle='electric_spark', chance=0.004, temp=0.5)
c.biome('bead_moor', grass=0x6C8A86, foliage=0x7C9C94, water=0x5C88B0, sky=0x46587A, fog=0x667C94, particle='end_rod', chance=0.003, temp=0.6)
c.biome('thunderheads', grass=0xA8B0C8, water=0x7C8CB8, sky=0x56648A, fog=0x8090AC, fog_end=200, particle='cloud', chance=0.004, temp=0.4)
c.biome('windwrack', grass=0x8C8470, water=0x5A6A80, sky=0x4A4A58, fog=0x6A6A74, particle='ash', chance=0.004, temp=0.5)

c.ground('storm_slate', 'strata', 0x3C4560, accent=0x58648A, second=0x262C44)
c.ground('cloud_bank', 'swirl', 0xE6EBF6, accent=0xC4CEE4, second=0xFFFFFF)
c.ground('bolt_glass', 'shards', 0xF6EEA0, accent=0xFFFFFF, second=0xC8A830)
c.ground('held_water', 'bubbles', 0x6EA6DA, accent=0xBFE2FF, second=0x3E72B0)
c.ore('stillwater', 0x8CCCF8, 'ring', 'beads', 'drop', host='storm_slate')
c.ore('fulgurite', 0xFFE45C, 'wire', 'crust', 'shard', host='storm_slate')
c.ore('thunderhead', 0xF2F4FF, 'clump', 'lump', 'cube', host='cloud_bank')
c.ore('pausestone', 0xB48CFF, 'eye', 'block', 'disc', host='storm_slate')
c.icon('unlanded_bolt', 0xFFEE88, ['', '.....22222', '....2111123', '...2111123', '..2111123', '..221112223', '....221123', '.....2111233', '....211123', '...211123', '..2111233', '.2111233', '..22123', '...2113', '....213', '.....23'])
c.food('held_tea', 'kettle', 0xD89C54, a=0xE8B070, b=0xB87838, c=0x8A5628)
c.food('soft_hail', 'egg', 0xE4F0FC, a=0xFFFFFF, b=0xBCD4EC, c=0x8CB0D8)

cloudm = c.mat('c63_cloud', 'enamel', 0xEEF2FA)
slatem = c.mat('c63_slate', 'satin', 0x3A4258)
rainm = c.mat('c63_rain', 'crystal', 0xBFE4FF)
voltm = c.mat('c63_volt', 'energy', 0xFFF0A0)
brass = c.mat('c63_brass', 'metal', 0xB8946A)
oilskin = c.mat('c63_oilskin', 'leather', 0xC8A040)
tin = c.mat('c63_tin', 'metal', 0xA8B0BC)
team = c.mat('c63_tea', 'crystal', 0xC47C34)
hailm = c.mat('c63_hail', 'crystal', 0xE0F0FF)


@model('lull_blade', grip=(8, 1), motion='greatsword')
def lull_blade(m):
    """A long grey blade with a single drop hung past the point, a short bolt-shaped guard and a grip wrapped in oilskin."""
    haft(m, -6, 4, 1.7, oilskin, slatem, [(-5, -3), (0, 2)])
    m.beam((5.0, 4.4, 8), (8.0, 5.6, 8), 1.4, 1.8, brass)
    m.beam((8.0, 5.6, 8), (11.0, 4.4, 8), 1.4, 1.8, brass)
    m.blade(5.4, 26.6, 3.8, 1.6, 1.4, cloudm, steps=7, edge=rainm, fuller=(voltm, True))
    m.box(7.7, 8, 7.7, 8.3, 24, 8.3, voltm, glow=True)
    m.crystal(8, 28.2, 31, 0.8, hailm, tip=0.5, facets=6)
    m.box(7.85, 26.8, 7.85, 8.15, 28.2, 8.15, rainm)


@model('thread_lance', grip=(8, 6), motion='polearm')
def thread_lance(m):
    """A dark shaft with a needle of glass for a head and a line along it that goes on a long way past the point, with three beads strung."""
    m.box(7.2, -12, 7.2, 8.8, 19, 8.8, slatem)
    for y in (-8, 2, 12):
        m.box(6.8, y, 6.8, 9.2, y + 1, 9.2, brass)
    m.box(6.8, 3, 6.8, 9.2, 9, 9.2, oilskin)
    m.crystal(8, 19, 26, 1.4, rainm, tip=0.15, facets=6)
    m.box(7.95, 26, 7.95, 8.05, 31.6, 8.05, rainm)
    for y in (27.2, 29.6):
        m.box(7.3, y, 7.3, 8.7, y + 1.4, 8.7, hailm)
    m.box(9.4, -4, 7.7, 9.7, 19, 8.3, rainm)
    for y in (0, 8, 15):
        m.box(9.1, y, 7.4, 10, y + 1.2, 8.6, hailm)


bow('hung_bow', rainm, slatem, brass, accent=cloudm, glow=voltm, length=36, style='recurve', string='white_wool')


@model('hail_maul', grip=(8, 0), motion='hammer')
def hail_maul(m):
    """A cluster of hail on a long handle: one big stone with smaller ones frozen on it, a collar of brass and a lit seam through the middle."""
    haft(m, -8, 14, 1.8, slatem, oilskin, [(-7, -5)], cap=brass, bands=(10,), band=brass)
    m.box(4.5, 14, 4.5, 11.5, 15.4, 11.5, brass)
    m.box(3.4, 15.4, 3.4, 12.6, 25, 12.6, hailm)
    m.box(4.4, 25, 4.4, 11.6, 27, 11.6, hailm)
    for x, y, z in ((2.2, 18, 7), (12.2, 20, 6.4), (7, 22, 12.2), (6.6, 16.4, 2.4), (11.6, 24.2, 11.2), (3.6, 25.4, 3.8)):
        m.box(x, y, z, x + 2.6, y + 2.6, z + 2.6, rainm)
    m.box(3.2, 19.8, 3.2, 12.8, 20.8, 12.8, cloudm)
    m.box(7.4, 15.4, 3.2, 8.6, 25.4, 3.4, voltm, glow=True)


@model('forecast_rod', grip=(8, 2), motion='staff')
def forecast_rod(m):
    """A weather vane on a pole: a ring where the arrow would be with a bolt held still inside it, and the tail of the vane behind."""
    haft(m, -10, 14, 1.5, slatem, oilskin, [(-9, -6), (4, 6)], cap=brass, bands=(10,), band=brass)
    m.ring(8, 22, 6.2, 1.2, 1.6, brass, segs=16)
    m.beam((9.0, 27.0, 8), (6.4, 22.4, 8), 1.2, 1.2, voltm, glow=True)
    m.beam((6.4, 22.4, 8), (9.4, 22.4, 8), 1.2, 1.2, voltm, glow=True)
    m.beam((9.4, 22.4, 8), (7.0, 17.4, 8), 1.2, 1.2, voltm, glow=True)
    m.box(1.2, 21.4, 7.4, 4, 22.6, 8.6, cloudm)
    m.box(12, 21.4, 7.4, 17, 23.6, 8.6, cloudm)
    m.crystal(8, 28.2, 31, 0.8, hailm, tip=0.4, facets=6)
    m.cone(8, 12, 15.5, 2.4, 1.4, brass, steps=2)


pickaxe('waiting_pick', rainm, 'wood_dark_oak', brass, accent=cloudm, glow=voltm, length=22, style='straight')
toolaxe('hail_axe', hailm, 'wood_dark_oak', brass, accent=cloudm, length=21, style='hatchet')
shovel('drip_spade', rainm, 'wood_birch', brass, length=24, style='scoop')
hoe('dry_hoe', 'steel', 'wood_dark_oak', brass, length=24, style='hoe')
fishing_rod('tether_rod', 'wood_bamboo', rainm, brass, accent=voltm, length=36, style='reel')


@model('held_cup', kind='block')
def held_cup(m):
    m.cone(8, 1, 8, 3.6, 4.4, tin, steps=4)
    m.box(11.6, 3, 7.2, 13.2, 6, 8.8, tin)
    m.box(12.4, 3, 6.8, 13.6, 4.2, 9.2, tin)
    m.crystal(8, 8, 9.5, 2.0, team, tip=0.3)
    m.box(7.2, 9.5, 7.2, 8.8, 12, 8.8, team)
    m.box(7.4, 12.6, 7.4, 8.6, 14, 8.6, team)
    m.box(7.5, 14.8, 7.5, 8.5, 15.6, 8.5, team)


@model('spare_second', kind='block')
def spare_second(m):
    m.cone(8, 2, 3.6, 5.6, 5.6, brass, steps=1, facets=14)
    m.cone(8, 3.6, 4.8, 4.8, 4.8, cloudm, steps=1, facets=14)
    m.box(7.6, 4.8, 7.6, 8.4, 9.4, 8.4, slatem)
    m.box(7.6, 4.8, 7.6, 11.4, 5.6, 8.4, slatem)
    m.box(7.6, 9.2, 7.6, 8.4, 10, 8.4, voltm, glow=True)
    m.box(6.8, 6, 7.4, 9.2, 7.4, 8.6, hailm)


@model('held_gust', kind='block')
def held_gust(m):
    m.cone(8, 1, 4, 4.2, 5.2, rainm, steps=3)
    m.cone(8, 4, 9, 5.2, 3.2, rainm, steps=4)
    m.box(6.6, 9, 6.6, 9.4, 11, 9.4, brass)
    m.box(7.2, 11, 7.2, 8.8, 12, 8.8, oilskin)
    m.arc(8, 5.6, 3.0, 20, 340, 0.9, 0.9, cloudm, segs=10)
    m.box(7.4, 5, 7.4, 8.6, 6.2, 8.6, voltm, glow=True)


@model('stormhold_helmet', kind='worn', gui=ICON_VIEW)
def stormhold_helmet(m):
    """A hood of dark slate under a flat anvil of cloud, with a few strands of rain hanging from the rim and two lit eyes in the shade."""
    m.box(0.8, 2.6, 0.8, 15.2, 11.2, 15.2, slatem)
    m.box(3.0, 4.6, 0.5, 13.0, 10.0, 1.0, 'steel')
    m.box(4.0, 6.6, 0.3, 6.2, 8.2, 0.7, voltm, glow=True)
    m.box(9.8, 6.6, 0.3, 12.0, 8.2, 0.7, voltm, glow=True)
    m.box(-1.8, 11.2, -1.8, 17.8, 12.8, 17.8, cloudm)
    m.box(0.4, 12.8, 0.4, 15.6, 15.6, 15.6, cloudm)
    m.box(3.0, 15.6, 3.0, 13.0, 17.2, 13.0, cloudm)
    for x in (-1.2, 2.6, 6.4, 9.8, 13.6, 17.0):
        m.box(x, 7.4 - (x % 3), -1.4, x + 0.6, 11.2, -0.8, rainm)
    m.box(7.6, 12.8, -1.9, 8.4, 14.4, -1.6, voltm, glow=True)


@model('stormhold_chestplate', kind='worn', gui=ICON_VIEW)
def stormhold_chestplate(m):
    """Dark slate with a bolt across the breast, a great puff of cloud on each shoulder and the cape of rain hanging stiff behind."""
    m.box(4, 2.6, 5.4, 12, 13, 10.6, slatem)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, brass)
    for x0, x1 in ((0.2, 4.6), (11.4, 15.8)):
        m.box(x0, 9.4, 4.4, x1, 14.2, 11.6, cloudm)
        m.box(x0 - 0.6, 10.2, 5.0, x1 + 0.6, 13.4, 11.0, cloudm)
        m.box(x0 + 0.5, 14.2, 5.2, x1 - 0.5, 16.2, 10.8, cloudm)
    m.beam((6.2, 12.2, 4.9), (9.4, 9.4, 4.9), 1.1, 0.5, voltm, glow=True)
    m.beam((9.4, 9.4, 4.9), (6.6, 7.4, 4.9), 1.1, 0.5, voltm, glow=True)
    m.beam((6.6, 7.4, 4.9), (9.2, 4.4, 4.9), 1.1, 0.5, voltm, glow=True)
    for i, x in enumerate((4.4, 6.0, 7.6, 9.2, 10.8)):
        m.box(x, 0.4 + (i % 2) * 1.6, 10.8, x + 0.8, 13, 11.5, rainm)


icons('stormhold', pieces=('leggings', 'boots'), main=slatem, trim=cloudm, dark=oilskin, accent=rainm, lit=voltm, legs='full', boots='tall')


@armor('stormhold')
def stormhold(s):
    """A hood of dark slate under a flat anvil of cloud, a bolt in yellow across the breast, white puffs of cloud on both shoulders and
    behind a cape of rain that stopped: strands of different lengths with a bead on each, frozen stiff and pale as a window."""
    s.ramp('slate', ['6A7494', '4A5478', '313A5A', '1A2038'], 'KkdD')
    s.ramp('cloud', ['FFFFFF', 'E6ECF8', 'BCC8E0', '8E9CC0'], 'CcnN')
    s.ramp('volt', ['FFFCD0', 'FFE860', 'D2A818', '86660C'], 'YyjJ')
    s.ramp('rain', ['F2FCFF', 'C0E6F8', '86B8DE', '4E86B6'], 'RrqQ')
    s.ramp('oil', ['D8B050', 'B08C34', '7C6020'], 'OoX')

    h = s.head
    h.shade('slate')
    h.map('f', ['kkkkkkkk', 'kddddddk', 'kdDDDDdk', 'kDYDDYDk', 'kDDDDDDk', 'kdDDDDdk', 'kkddddkk', 'kKkddkKk'])
    h.map('r', ['kkkkkkkk', 'kdddddkk', 'kdddddkk', 'kddddddk', 'kdddddkk', 'kdddddkk', 'kkddddkk', 'kKkkkkKk'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['kkkkkkkk', 'kddddddk', 'kddYYddk', 'kdYYddqk'.replace('q', 'd'), 'kddYYddk', 'kdddddyk'.replace('y', 'd'), 'kkddddkk', 'kKkkkkKk'])
    h.map('t', ['CcCcCcCc'] * 8)
    # The anvil: a flat sheet of cloud over the brow, sagging at the front and the sides, with rain hanging from its rim.
    s.hat.map('f', ['CCCCCCCC', 'CcCnCcCn', 'nNnRnNnR', 'R.r.R.q.', '........', '........', '........', '........'])
    s.hat.map('r', ['CCCCCCCC', 'CcCnCcCn', 'nNnNnNnN', '.r..R...', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['CCCCCCCC', 'CcCnCcCn', 'nNnNnNnN', 'r..R..r.', '........', '........', '........', '........'])
    s.hat.map('t', ['CCCCCCCC', 'CcCCCcCC', 'CCCnCCCC', 'CCCCCCnC', 'CnCCCCCC', 'CCCCcCCC', 'CCcCCCnC', 'CCCCCCCC'])

    b = s.body
    b.shade('slate')
    b.map('f', ['CcCnCnCc', 'KkkkkkkK', 'kddddYYk', 'kdddYYdk', 'kddYYddk', 'kdYYYYdk', 'kdddYYdk', 'kddYYddk', 'kdddddYk', 'kddddddk', 'jJjJjJjJ', 'kdddddDk'])
    b.map('b', ['CcCnCnCc', 'KkkkkkkK', 'RrRrRrRr', 'RqRqRqRq', 'kddddddk', 'kddddddk', 'kddddddk', 'kddddddk', 'kddddddk', 'kddddddk', 'jJjJjJjJ', 'kdddddDk'])
    for face in 'rl':
        b.map(face, ['CcCn', 'Kkkd', 'kddd', 'kddd', 'kddd', 'kddd', 'kddd', 'kddd', 'kddd', 'kddd', 'jJjJ', 'kddD'])
    b.map('t', ['CcCnCnCc', 'CcCCCCnC', 'CnCCcCCC', 'nNnNnNnN'])
    a = s.arm
    a.shade('slate')
    for face in 'frbl':
        a.map(face, ['CcCn', 'CCcn', 'CcnN', 'nnNN', 'NNNN', 'kddd', 'kdDd', 'kddd', 'kkdd', 'KkkD', 'jJjJ', 'kddD'])
    a.map('t', ['CcCn', 'CCcn', 'CcnN', 'nnNN'])
    a.map('u', ['kddd', 'kDDd', 'kDDd', 'kddd'])
    w = s.waist
    w.shade('slate')
    for face in 'fb':
        w.map(face, ['jJjJjJjJ', 'kddYYddk', 'kdYddYdk', 'kddddddk', 'kkddddkk', 'KKkkkkKK'], y=6)
    w.map('r', ['jJjJ', 'kddd', 'kddd', 'kddd', 'kkdd', 'KKkk'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('slate')
    for face in 'frbl':
        g.map(face, ['jJjJ', 'kddd', 'kddd', 'kRdd', 'kddd', 'kddR', 'kddd', 'kRdd', 'kddd', 'kddd', 'CcCn', 'CnNN'])
    f = s.foot
    f.shade('cloud')
    for face in 'frbl':
        f.map(face, ['CcCn', 'CCcn', 'CcnN', 'nnNN', 'KkkK', 'DDDD'], y=6)
    f.map('f', ['CcCn', 'CCcn', 'RcnR', 'nnNN', 'KkkK', 'DDDD'], y=6)
    f.map('u', ['DDDD', 'DkkD', 'DkkD', 'DDDD'])

    # The cape: strands of every length hanging from one yoke, a bead of white on each and a drop at the foot, the inside lined dark.
    lens = [20, 15, 19, 12, 17, 13, 20, 14, 18, 16]
    copykit.armor_tool.WING_SHAPES['rain'] = [''.join('#' if y < lens[x] else '.' for x in range(10)) for y in range(20)]
    wings(s, 'rain', 'rain', lining='slate', edge='rain')
    k = s.wing
    for x, ln in enumerate(lens):
        for y in range(ln):
            if y < 4:
                ch = 'R' if y == 0 else 'r' if x % 2 else 'q'
            elif y == ln - 1:
                ch = 'R'
            elif y % 5 == 2:
                ch = 'R'
            else:
                ch = 'r' if x % 2 == 0 else 'q'
            k.put('b', x, y, ch)
            k.put('f', 9 - x, y, 'k' if y % 4 else 'K')


# Who is still out there.

@humanoid('stoppedstorm_camper')
def camper(s):
    """A camper caught mid-step in a yellow oilskin coat gone stiff with the wet, the hood up and a tin cup held out with the tea standing above it."""
    s.ramp('coat', ['D4B04C', 'B08C34', '86681E', '5A4412'], 'CcdD')
    s.ramp('rain', ['F2FCFF', 'C0E6F8', '86B8DE', '4E86B6'], 'RrqQ')
    s.ramp('skin', ['D8D0C4', 'B0A89C', '847E74'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 1, 'R').vline('f', 3, 2, 12, 'D').vline('f', 4, 2, 12, 'D').rect('f', 1, 8, 2, 9, 'R')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['RrRr', 'CCCC', '____', '____', '____', '____', '____', '____', '____', 'RrRr', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'C').rect('f', 0, 0, 1, 7, 'C').rect('f', 7, 0, 8, 7, 'C')
    s.head.rect('f', 2, 4, 3, 5, 'D').rect('f', 5, 4, 6, 5, 'D').hline('f', 6, 3, 5, 'j')
    k = s.kit
    k.at(0, 4.4, 0, 9.6, 1.4, 9.6, 'D4B04C')
    k.at(-6.4, -1.2, 3.0, 2.6, 2.2, 2.6, 'A8B0BC')
    for dx, dy in ((0, 1.2), (0.2, 3.0), (0.6, 4.8), (0.2, 6.6)):
        k.at(-6.4 + dx, dy, 3.0, 1.0, 1.2, 1.0, 'C47C34')
    k.at(-6.2, 9.0, 3.0, 3.2, 2.8, 3.2, 'C47C34')


@humanoid('stoppedstorm_dripper')
def dripper(s):
    """A figure in a long grey slicker with a great drop of water for a head, held round the skull and drawn up to a point at the top, still falling."""
    s.ramp('coat', ['9CA6B8', '78849C', '4E5A74', '2E3850'], 'CcdD')
    s.ramp('rain', ['F2FCFF', 'C0E6F8', '86B8DE', '4E86B6'], 'RrqQ')
    s.ramp('skin', ['C8D4E0', '9CAABC', '748294'], 'Hhj')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').rect('f', 0, 9, 8, 10, 'R')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 2, 3, 3, 4, 'D').rect('f', 5, 3, 6, 4, 'D').hline('f', 6, 3, 5, 'j')
    k = s.kit
    k.at(0, 0, 0, 10.8, 10.8, 10.8, '86B8DE')
    k.at(0, 0, 0, 9.4, 9.4, 9.4, 'C0E6F8')
    k.at(0, 6.2, 0, 6.0, 2.8, 6.0, '86B8DE')
    k.at(0, 8.2, 0, 3.2, 2.2, 3.2, '86B8DE')
    k.at(0, 9.9, 0, 1.2, 2.2, 1.2, 'C0E6F8')
    k.at(3.4, 3.0, 5.6, 1.4, 1.4, 1.4, 'F2FCFF')


@humanoid('stoppedstorm_forecaster')
def forecaster(s):
    """The one who stayed at the board: a black coat buttoned to the chin, a flat cap and an umbrella held open above the head at no height at all, with a bolt in the other hand."""
    s.ramp('coat', ['4C546C', '363E56', '222840', '12162A'], 'CcdD')
    s.ramp('shirt', ['F4F4F8', 'D0D4E0', '9CA4B8'], 'SsZ')
    s.ramp('skin', ['D8D0C8', 'B0A8A0', '847E78'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 3, 0, 5, 3, 'S').vline('f', 4, 3, 12, 'D').rect('f', 0, 10, 8, 11, 'Z')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CCcc', '____', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 1, 'D').rect('f', 2, 3, 3, 4, 'D').rect('f', 5, 3, 6, 4, 'D').hline('f', 6, 3, 5, 'j')
    k = s.kit
    k.at(0, 4.2, 0, 9.4, 0.8, 9.4, '222840')
    k.at(0, 5.0, 0, 8.2, 0.8, 8.2, '363E56')
    k.at(0, 7.4, 0, 0.5, 4.4, 0.5, '4C546C')
    for i, r in enumerate((13.0, 10.6, 7.4, 4.0)):
        k.at(0, 9.0 + i * 0.8, 0, r, 0.8, r, 'C8D0E4' if i % 2 else 'E8ECF8')
    k.at(0, 12.4, 0, 0.8, 1.4, 0.8, 'FFE860')
    k.at(6.4, -1.0, 1.4, 1.0, 4.8, 1.0, 'FFE860', rot=('z', 24))
    k.at(7.6, 2.4, 1.4, 1.0, 3.2, 1.0, 'FFE860', rot=('z', -22))


# Where they were. A floor is at y 0 and people stand at y 1.

P = dict(slate='cc:storm_slate', cloud='cc:cloud_bank', bolt='cc:bolt_glass', held='cc:held_water', gravel='gravel', coarse='coarse_dirt', moss='moss_block',
         wool='white_wool', grey='light_gray_wool', dgrey='gray_wool', black='black_wool', yellow='yellow_wool', blue='blue_wool', red='red_wool', lblue='light_blue_wool',
         plank='spruce_planks', slab='spruce_slab[type=bottom]', slabtop='spruce_slab[type=top]', log='stripped_spruce_log[axis=x]', logz='stripped_spruce_log[axis=z]',
         logy='stripped_spruce_log[axis=y]', fence='spruce_fence', barrel='barrel[facing=up]', lamp='lantern', hang='lantern[hanging=true]', rod='lightning_rod', bars='iron_bars',
         chain='iron_chain[axis=y]', iron='iron_block', copper='copper_block', tea='brown_stained_glass', pane='light_blue_stained_glass_pane', bead='light_blue_stained_glass',
         flame='orange_stained_glass', flame2='yellow_stained_glass', glow='sea_lantern', end='end_rod[facing=up]', carpet='white_carpet', gcarpet='gray_carpet', pot='flower_pot',
         cauldron='cauldron', campfire='campfire[lit=false]', stone='cobblestone', smooth='smooth_stone', ice='blue_ice', candle='candle[candles=3,lit=true]',
         bell='bell[attachment=ceiling,facing=north]', glass='glass', tin='smooth_stone_slab[type=bottom]')


def tent(b, x0, z0, length, width, h, cols, axis='x'):
    """An A-frame of canvas with its ridge along an axis and both ends open, striped in the roles it is given."""
    mid = (width - 1) / 2
    ys = [max(1, int(round(h - abs(j - mid) * h / (mid + 0.5)))) for j in range(width)]
    for i in range(length):
        col = cols[(i // 2) % len(cols)]
        for j in range(width):
            out = j + (1 if j >= mid else -1)
            low = min(ys[j], ys[out]) if 0 <= out < width else 1
            for y in range(low, ys[j] + 1):
                x, z = (x0 + i, z0 + j) if axis == 'x' else (x0 + j, z0 + i)
                b.set(x, y, z, col)


def umbrella(b, cx, cz, y, r, cols, pole=True, down=False):
    """An open umbrella: a dome of wool in wedges round a pole."""
    n = len(cols)
    for x in range(int(cx - r) - 1, int(cx + r) + 2):
        for z in range(int(cz - r) - 1, int(cz + r) + 2):
            d = math.hypot(x - cx, z - cz)
            if d <= r + 0.3:
                k = int((math.atan2(z - cz, x - cx) + math.pi) / (2 * math.pi) * n) % n
                dy = round(1.8 * (1 - (d / (r + 0.3)) ** 2)) * (-1 if down else 1)
                b.set(x, y + dy, z, cols[k])
    if pole:
        b.fill(cx, 1, cz, cx, y + 1, cz, 'fence')
        b.set(cx, y + 2, cz, 'end')


def teacup(b, x, y, z, seed, big=2.0):
    """A cup on a table and the tea that left it: a stream going up, a ball of it and then drops, all in the air."""
    r = random.Random(seed)
    b.set(x, y, z, 'pot')
    for i, (dx, dy) in enumerate(((0, 1), (0, 2), (1, 3), (1, 4), (1, 5))):
        b.set(x + dx, y + dy, z, 'tea')
    b.ball(x + 1, y + 6 + big, z, big, 'tea')
    for _ in range(16):
        a = r.uniform(0, math.tau)
        d = r.uniform(big + 1, big + 4.5)
        b.set(x + 1 + math.cos(a) * d, y + 6 + big + r.uniform(-2.5, 3.0), z + math.sin(a) * d, 'tea')


def drops(b, box, count, seed, role='bead', thread=True, top=None):
    """Rain hung where it was: single beads and now and then a thread of it from the roof of the box."""
    r = random.Random(seed)
    x0, y0, z0, x1, y1, z1 = box
    for _ in range(count):
        x, y, z = r.randint(x0, x1), r.randint(y0, y1), r.randint(z0, z1)
        b.set(x, y, z, role)
        if thread and r.random() < 0.5:
            for k in range(1, r.randint(2, 7)):
                b.set(x, y + k, z, 'pane')


def flames(b, x, y, z):
    """A fire, held: orange tongues over a pit, a yellow heart and tips that have not gone out."""
    b.fill(x - 1, y, z - 1, x + 1, y, z + 1, 'flame')
    b.fill(x, y + 1, z, x, y + 2, z, 'flame2')
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.set(x + dx, y + 1, z + dz, 'flame')
    b.set(x + 1, y + 2, z, 'flame2').set(x - 1, y + 3, z + 1, 'flame2').set(x, y + 3, z, 'flame')


# The Weather Post: a cabin on stilts for watching the sky, with the lightning rod on its roof and a bolt stopped one hand above it.

post = c.build('stoppedstorm_weather_post', (23, 36, 23), 'the watchers house on stilts: the bolt was one hand above the rod when the barometer went still, and the rod has been waiting ever since',
               **P, stair='spruce_stairs[facing=east]', stairn='spruce_stairs[facing=north]', trap='spruce_trapdoor[facing=south,half=top,open=false]', door='spruce_door[facing=south,half=lower,hinge=left]',
               door2='spruce_door[facing=south,half=upper,hinge=left]', desk='spruce_slab[type=top]', shelf='bookshelf', bed='gray_bed[facing=east,part=foot]', bed2='gray_bed[facing=east,part=head]',
               lectern='lectern[facing=west]', cc='copper_block', chair='spruce_stairs[facing=west]')
post.fill(0, 0, 0, 22, 0, 22, ['slate', 'slate', 'gravel', 'held'])
for x, z in ((6, 6), (16, 6), (6, 16), (16, 16)):
    post.fill(x, 1, z, x, 8, z, 'logy')
    post.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, 'smooth')
post.line((6, 2, 6), (16, 7, 6), 'fence').line((16, 2, 6), (6, 7, 6), 'fence').line((6, 2, 16), (16, 7, 16), 'fence').line((16, 2, 16), (6, 7, 16), 'fence')
post.line((6, 2, 6), (6, 7, 16), 'fence').line((6, 2, 16), (6, 7, 6), 'fence').line((16, 2, 6), (16, 7, 16), 'fence').line((16, 2, 16), (16, 7, 6), 'fence')
for i in range(7):
    post.fill(1 + i, 1 + i, 3, 1 + i, 1 + i, 5, 'stair')
    if i:
        post.fill(1 + i, 1, 3, 1 + i, i, 5, 'plank')
post.fill(7, 8, 3, 7, 8, 5, 'plank').fill(5, 8, 5, 17, 8, 17, ['plank', 'plank', 'log'])
post.fill(5, 9, 5, 17, 9, 5, 'fence').fill(5, 9, 17, 17, 9, 17, 'fence').fill(5, 9, 5, 5, 9, 17, 'fence').fill(17, 9, 5, 17, 9, 17, 'fence')
post.fill(7, 9, 5, 7, 9, 5, 'air')
# The cabin on the deck: planked walls, a window each side and a roof of slabs stepped up to a ridge.
post.walls(7, 9, 7, 15, 13, 15, ['plank', 'plank', 'logy', 'plank'])
for x, z in ((7, 7), (15, 7), (7, 15), (15, 15)):
    post.fill(x, 9, z, x, 13, z, 'logy')
post.fill(9, 11, 7, 13, 12, 7, 'pane').fill(9, 11, 15, 13, 12, 15, 'pane').fill(7, 11, 9, 7, 12, 13, 'pane').fill(15, 11, 9, 15, 12, 13, 'pane')
post.fill(11, 9, 7, 11, 11, 7, 'air').set(11, 9, 7, 'door').set(11, 10, 7, 'door2')
for k in range(4):
    post.fill(6 + k, 14 + k, 6 + k, 16 - k, 14 + k, 16 - k, 'plank' if k % 2 == 0 else 'slab')
post.fill(10, 18, 10, 12, 18, 12, 'log')
# On the roof: the rod, an anemometer with its cups stopped on the same quarter, and the bolt above it all.
post.fill(11, 19, 11, 11, 23, 11, 'copper').fill(11, 24, 11, 11, 25, 11, 'iron').set(11, 26, 11, 'rod')
post.line((11, 22, 11), (15, 22, 11), 'fence').line((11, 22, 11), (7, 22, 11), 'fence').line((11, 22, 11), (11, 22, 15), 'fence').line((11, 22, 11), (11, 22, 7), 'fence')
for dx, dz in ((4, 0), (-4, 0), (0, 4), (0, -4)):
    post.set(11 + dx, 23, 11 + dz, 'wool').set(11 + dx, 22, 11 + dz, 'red' if dx > 0 else 'wool')
zig = [(11, 35, 11), (13, 32, 12), (10, 30, 10), (12, 28, 11), (11, 27, 11)]
for a, c2 in zip(zig, zig[1:]):
    post.line(a, c2, 'bolt', thick=1)
post.line((12, 31, 12), (16, 29, 14), 'bolt').line((10, 29, 10), (6, 26, 8), 'bolt')
# Inside: the desk with the instruments on it, charts, a cot and the last pot of tea standing up out of its cup.
post.fill(8, 10, 8, 14, 10, 8, 'desk').fill(8, 9, 8, 8, 9, 8, 'logy').fill(14, 9, 8, 14, 9, 8, 'logy').fill(11, 9, 8, 11, 9, 8, 'logy')
post.set(9, 11, 8, 'lectern').set(13, 11, 8, 'cauldron').set(11, 11, 8, 'rod').set(10, 10, 9, 'chair')
post.fill(14, 9, 11, 14, 11, 14, 'shelf').fill(8, 9, 11, 8, 9, 12, 'bed').fill(8, 9, 13, 8, 9, 14, 'bed2')
post.fill(11, 9, 13, 12, 9, 13, 'barrel').set(13, 9, 13, 'lamp').set(11, 13, 11, 'hang')
teacup(post, 17, 9, 12, 1, 1.4)
drops(post, (1, 2, 1, 21, 28, 21), 46, 2)
post.ball(18.5, 17, 4.5, 2.2, 'held')
post.fill(18, 20, 4, 18, 30, 4, 'pane')
post.fill(4, 20, 18, 4, 30, 18, 'pane')
post.ball(3.5, 15, 18.5, 1.6, 'held')
post.decay(0.03, roles=['plank', 'slab'], keep=8)
post.loot(14, 9, 12, 'west').loot(9, 9, 14, 'north', kind='barrel')
post.stand(9, 9, 10, yaw=90, look='stormhold')
post.note(9, 11, 8, 'Weather Post Log', 'Barometer reads storm. It has read storm since ten to six. We have stopped tapping it.\nThe rain gauge is full and is also still filling. It is the same drop.',
          'Day 3. Told base the weather had stopped. Base asked which weather. We said all of it.\nBase has not written back. We assume it is raining there.', facing='east')

# The Umbrella Market: stalls with their umbrellas up, the rest blown loose and held, and a barrow of fruit that is still on its way down.

market = c.build('stoppedstorm_market', (37, 18, 29), 'the market that opened early on the strength of the forecast: everybody had their umbrella up before it began, and they are all still holding them',
                 **P, stair='spruce_stairs[facing=south]', desk='spruce_slab[type=top]', melon='melon', pumpkin='pumpkin', hay='hay_block', cake='cake', crate='barrel[facing=up]',
                 lectern='lectern[facing=north]', chair='spruce_stairs[facing=east]')
market.fill(0, 0, 0, 36, 0, 28, ['slate', 'gravel', 'slate', 'held', 'gravel'])
market.fill(2, 0, 12, 34, 0, 16, ['smooth', 'stone', 'smooth'])
palettes = [('red', 'wool'), ('blue', 'wool'), ('yellow', 'black'), ('lblue', 'wool'), ('red', 'black'), ('yellow', 'blue')]
for i, (sx, sz) in enumerate(((6, 5), (15, 5), (24, 5), (6, 22), (15, 22), (24, 22))):
    market.fill(sx - 2, 1, sz - 1, sx + 2, 1, sz + 1, 'plank').fill(sx - 2, 2, sz - 1, sx + 2, 2, sz - 1, 'desk')
    umbrella(market, sx, sz, 6, 5, [palettes[i][0], palettes[i][1]] * 3)
    market.fill(sx - 2, 2, sz, sx + 2, 2, sz, ['crate', 'melon', 'pumpkin', 'hay', 'crate'])
    market.set(sx - 2, 7, sz - 1, 'hang').set(sx + 2, 7, sz + 1, 'hang')
for ux, uy, uz, col in ((12, 12, 10, ('red', 'wool')), (29, 14, 11, ('blue', 'black')), (20, 11, 24, ('yellow', 'wool'))):
    umbrella(market, ux, uz, uy, 3.6, list(col) * 3, pole=False, down=True)
    market.fill(ux, uy + 1, uz, ux, uy + 4, uz, 'fence')
# The barrow in the middle of the road, and what was in it.
market.fill(31, 1, 12, 34, 1, 14, 'plank').fill(31, 2, 12, 31, 2, 14, 'slab').fill(33, 0, 11, 33, 1, 11, 'log').fill(33, 0, 15, 33, 1, 15, 'log')
r = random.Random(7)
for k in range(11):
    market.set(30 - k * 0.8 + r.uniform(-1, 1), 3 + k * 0.5 + r.uniform(-1, 1.5), 13 + r.uniform(-3, 3), ['melon', 'pumpkin', 'hay', 'cake'][k % 4])
teacup(market, 18, 2, 14, 3, 1.6)
market.fill(17, 1, 14, 19, 1, 14, 'plank')
for x in (2, 34):
    for z in (1, 27):
        market.fill(x, 1, z, x, 4, z, 'logy').set(x, 5, z, 'lamp')
drops(market, (1, 2, 1, 35, 15, 27), 70, 4)
for x, z in ((10, 10), (20, 18), (28, 20), (4, 14)):
    market.fill(x, 8, z, x, 17, z, 'pane').ball(x, 8, z, 1.3, 'held')
market.litter(2, 2, 34, 26, 'gcarpet', 0.03)
market.decay(0.02, roles=['plank', 'slab'], keep=3)
market.loot(7, 1, 23, 'north').loot(25, 1, 6, 'south', kind='barrel')
market.stand(15, 1, 9, yaw=180, look='plate').stand(21, 1, 17, yaw=90, look='plate').stand(10, 1, 15, yaw=270, look='plate')
market.note(15, 3, 5, 'Price List, Stall 6', 'Umbrellas 3. Large umbrellas 5. Umbrellas already open 1, as they will not go through a door.\nWe opened at six on the strength of the forecast. The forecast was right.',
            'Everybody had theirs up before it began. We were very proud of that. It is a long time to hold one.', facing='south')

# The Mess Tent: a long canvas hall with supper laid and in the air, the stove still going and the soup on its way to the floor.

mess = c.build('stoppedstorm_mess', (33, 16, 17), 'the long tent at supper: the kettle was lifted at ten past six and the tea has been in the air ever since, over a table nobody has left',
               **P, stair='spruce_stairs[facing=north]', stairs='spruce_stairs[facing=south]', desk='spruce_slab[type=top]', furnace='furnace[facing=east,lit=true]', smoker='smoker[facing=east,lit=true]',
               cake='cake', hay='hay_block', crate='barrel[facing=up]', lectern='lectern[facing=west]', shelf='bookshelf', bed='gray_bed[facing=south,part=foot]', bed2='gray_bed[facing=south,part=head]')
mess.fill(0, 0, 0, 32, 0, 16, ['slate', 'gravel', 'slate', 'coarse'])
mess.fill(2, 0, 2, 30, 0, 14, ['plank', 'plank', 'log'])
tent(mess, 2, 2, 29, 13, 8, ['wool', 'grey'], 'x')
for x in (2, 16, 30):
    mess.fill(x, 1, 8, x, 8, 8, 'logy')
mess.fill(2, 8, 8, 30, 8, 8, 'log')
for x in range(5, 29, 4):
    mess.set(x, 7, 8, 'hang')
# The table down the middle with a bench each side, and the supper on it.
mess.fill(7, 2, 7, 25, 2, 9, 'desk').fill(7, 1, 7, 7, 1, 9, 'logy').fill(25, 1, 7, 25, 1, 9, 'logy').fill(16, 1, 7, 16, 1, 9, 'logy')
mess.fill(8, 1, 6, 24, 1, 6, 'stair').fill(8, 1, 10, 24, 1, 10, 'stairs')
for x in range(8, 25, 3):
    mess.set(x, 3, 7, 'tin').set(x, 3, 9, 'tin').set(x + 1, 3, 8, 'pot')
mess.set(12, 3, 8, 'cauldron').set(20, 3, 8, 'cake').set(16, 3, 7, 'hay')
# The soup: out of the pot in an arc, in lumps, with the ladle still in it.
r = random.Random(11)
for k in range(24):
    t = k / 23
    mess.set(12 + t * 6, 3 + 5 * math.sin(math.pi * t) + r.uniform(-0.6, 0.6), 8 + r.uniform(-1.5, 1.5), 'flame' if k % 3 else 'flame2')
for k in range(7):
    mess.set(5 + k * 3 + r.uniform(-1, 1), 6 + r.uniform(-1.5, 1.5), 8 + r.uniform(-3, 3), ['tin', 'cake', 'pot', 'bars'][k % 4])
teacup(mess, 22, 3, 9, 5, 1.8)
# The stove at the far end and the shelves behind it.
mess.fill(28, 1, 6, 29, 2, 6, 'stone').set(28, 3, 6, 'furnace').set(29, 3, 6, 'smoker').fill(28, 1, 10, 29, 3, 10, 'shelf').fill(28, 1, 7, 28, 1, 9, 'crate')
flames(mess, 28, 4, 8)
mess.fill(28, 5, 8, 28, 9, 8, 'bars')
mess.fill(3, 1, 3, 3, 3, 5, 'shelf').fill(3, 1, 11, 3, 1, 13, 'bed').fill(3, 1, 12, 3, 1, 13, 'bed2')
mess.set(27, 1, 13, 'lamp').set(5, 1, 13, 'lamp')
drops(mess, (3, 4, 3, 29, 9, 13), 34, 6)
mess.litter(4, 3, 28, 13, 'gcarpet', 0.04)
mess.decay(0.03, roles=['wool', 'grey'], keep=2)
mess.loot(27, 1, 12, 'west').loot(4, 1, 4, 'south', kind='barrel')
mess.stand(14, 1, 11, yaw=0, look='plate')
mess.note(22, 4, 7, 'Cooks Rota', 'Soup at six. Tea at ten past. Tomas on tea.\nTomas poured at ten past and the rest of it is on the ceiling. We eat what we can reach.',
          'The stove has been on since. It does not get any hotter. Tomas put his hand on it. He says it is fine and also that it is not going to be fine.', facing='east')

# The Tunnel Camp: where the camp stood over the way down. The bolt hangs eleven metres over the cook fire and the tunnel head is at the south edge.

camp = c.build('stoppedstorm_tunnel_camp', (59, 46, 59), 'the camp over the tunnel: the storm stopped here, with the bolt a few strides above the cook fire, and the stove has gone on burning under it ever since',
               **P, stair='spruce_stairs[facing=north]', stairs='spruce_stairs[facing=south]', desk='spruce_slab[type=top]', crate='barrel[facing=up]', melon='melon', hay='hay_block',
               lectern='lectern[facing=north]', shelf='bookshelf', brick='stone_bricks', brickslab='stone_brick_slab[type=bottom]', rail='rail[shape=north_south]', bed='gray_bed[facing=south,part=foot]',
               bed2='gray_bed[facing=south,part=head]')
camp.fill(0, 0, 0, 58, 0, 58, ['slate', 'gravel', 'slate'])
for ring in range(27, 0, -1):
    role = ['slate', 'gravel', 'smooth', 'coarse'][(ring // 4) % 4] if ring < 24 else 'cloud'
    camp.disc(29, 0, 29, ring, role)
camp.disc(29, 0, 29, 5, 'smooth').disc(29, 0, 29, 3, 'stone')
# A bank of cloud all round the edge, high and low in turn, with the gap to the south left for the tunnel.
rr = random.Random(5)
for a in range(0, 360, 4):
    if 80 < a < 100:
        continue
    px, pz = 29 + 27 * math.cos(math.radians(a)), 29 + 27 * math.sin(math.radians(a))
    camp.fill(round(px), 1, round(pz), round(px), rr.randint(2, 5), round(pz), 'cloud')
    camp.set(px, 6, pz, 'cloud') if rr.random() < 0.3 else None
for a in range(0, 360, 6):
    if 80 < a < 100:
        continue
    camp.disc(29 + 25 * math.cos(math.radians(a)), rr.randint(1, 3), 29 + 25 * math.sin(math.radians(a)), 1.4, 'cloud')
# The cook fire in the middle, held mid-flame, with the pot and the tea standing out of the cup beside it.
camp.fill(27, 1, 27, 31, 1, 31, 'stone').fill(28, 1, 28, 30, 1, 30, 'campfire')
flames(camp, 29, 2, 29)
camp.fill(26, 1, 29, 26, 5, 29, 'logy').fill(32, 1, 29, 32, 5, 29, 'logy').fill(26, 5, 29, 32, 5, 29, 'log').fill(29, 4, 29, 29, 4, 29, 'chain').set(29, 3, 29, 'cauldron')
camp.fill(33, 1, 31, 35, 1, 31, 'log').set(34, 2, 31, 'pot')
teacup(camp, 34, 2, 31, 9, 2.2)
for ang in (20, 80, 140, 200, 260, 320):
    camp.set(29 + 6 * math.cos(math.radians(ang)), 1, 29 + 6 * math.sin(math.radians(ang)), 'log')
# Four tents round it, pitched across the way the wind was going, with the flaps lifted and left that way.
tent(camp, 8, 12, 9, 7, 4, ['grey', 'wool'], 'x')
tent(camp, 42, 12, 9, 7, 4, ['wool', 'grey'], 'x')
tent(camp, 8, 40, 9, 7, 4, ['wool', 'dgrey'], 'x')
tent(camp, 42, 40, 9, 7, 4, ['grey', 'wool'], 'x')
for tx, tz in ((8, 12), (42, 12), (8, 40), (42, 40)):
    camp.fill(tx + 3, 1, tz + 3, tx + 5, 1, tz + 3, 'gcarpet').set(tx + 2, 1, tz + 2, 'crate')
camp.set(12, 1, 15, 'bed').set(13, 1, 15, 'bed2')
camp.set(46, 1, 15, 'bed').set(47, 1, 15, 'bed2')
camp.fill(10, 1, 14, 10, 2, 16, 'air')
camp.set(46, 2, 43, 'lamp').set(12, 2, 43, 'lamp')
# The washing line, still straight out in the wind, with the pegs and a shirt held mid-flap.
camp.fill(14, 1, 24, 14, 5, 24, 'fence').fill(14, 1, 34, 14, 5, 34, 'fence')
camp.line((14, 5, 24), (14, 5, 34), 'bars')
for z in range(26, 33, 2):
    camp.fill(15, 4, z, 17, 5, z + 1, 'wool' if z % 4 else 'lblue')
# The tunnel head to the south: a timbered mouth in a mound of slate with the rails going in and a lamp each side.
camp.disc(29, 1, 53, 6.5, 'slate').disc(29, 2, 54, 5.6, 'slate').disc(29, 3, 55, 4.4, 'slate').disc(29, 4, 55, 3, 'slate')
camp.fill(26, 1, 52, 32, 5, 55, 'brick')
camp.fill(27, 1, 52, 31, 4, 55, 'air')
camp.fill(26, 1, 51, 26, 5, 51, 'logy').fill(32, 1, 51, 32, 5, 51, 'logy').fill(26, 6, 51, 32, 6, 51, 'log').fill(25, 7, 51, 33, 7, 51, 'brickslab')
camp.fill(29, 1, 47, 29, 1, 51, 'rail')
camp.set(25, 3, 50, 'lamp').set(33, 3, 50, 'lamp').set(25, 1, 50, 'crate').set(33, 1, 50, 'crate')
camp.fill(27, 0, 47, 31, 0, 51, 'gravel')
# The bolt: one jagged trunk from the top of the box to a point just over the fire, forks off it, and the cloud it came out of.
trunk = [(29, 45, 29), (32, 41, 28), (27, 37, 30), (31, 33, 29), (27, 29, 28), (30, 25, 30), (28, 21, 29), (29, 17, 29), (29, 14, 29)]
for a, c2 in zip(trunk, trunk[1:]):
    camp.line(a, c2, 'bolt', thick=1)
camp.set(29, 13, 29, 'glow').set(29, 12, 29, 'bolt')
camp.line((32, 41, 28), (40, 37, 24), 'bolt').line((40, 37, 24), (45, 33, 26), 'bolt').line((27, 37, 30), (18, 33, 34), 'bolt').line((18, 33, 34), (12, 28, 33), 'bolt')
camp.line((31, 33, 29), (38, 29, 35), 'bolt').line((27, 29, 28), (21, 25, 23), 'bolt').line((30, 25, 30), (35, 21, 36), 'bolt')
camp.disc(29, 45, 29, 8, 'cloud').disc(29, 44, 29, 6, 'cloud').disc(30, 46, 28, 4.6, 'cloud')
drops(camp, (3, 3, 3, 55, 40, 55), 150, 12)
for x, z in ((14, 20), (44, 22), (20, 46), (40, 48), (10, 30), (48, 30)):
    camp.fill(x, 18, z, x, 38, z, 'pane').ball(x, 17, z, 1.8, 'held')
camp.litter(4, 4, 54, 50, 'gcarpet', 0.02)
camp.decay(0.02, roles=['wool', 'grey', 'dgrey'], keep=1)
camp.loot(10, 1, 15, 'south').loot(46, 1, 43, 'north', kind='barrel').loot(31, 1, 24, 'west')
camp.stand(36, 1, 25, yaw=270, look='stormhold')
camp.note(34, 2, 29, 'Last Entry', 'The bolt is eleven metres over the cook tent. We measured it twice with the same string. It does not come down and it does not go up.\nWe have kept the stove going under it because the stove was what we had.',
          'If it lands we will not hear it. That is the one thing we are sure of.\nTomas has put his hand out to catch the tea. It has not reached it yet. He is very good at waiting.', facing='west')
camp.lair((29, 1, 23), (29, 1, 49))
