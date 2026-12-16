"""Copy 100, Last Reading: the deepest post MFLUX ever held. Ash grey, the orange of a sealed suit, lead blue and one red lamp."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('100')
c.world(sky=0x756D66, fog=0x8A8178, clouds=0x544E4A, cloud_height=250, fog_start=10, fog_end=180, sun_at=81, daylight=0.55, stars=0.0, sunlight=0xFFB070, light=0x251F1B,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='ash', chance=0.03)
c.biome('ash_plain', grass=0x8E8880, water=0x5A5048, sky=0x7A726A, fog=0x8E857C, particle='ash', chance=0.035, temp=0.2)
c.biome('trench_country', grass=0x7E766C, water=0x4E463E, sky=0x706862, fog=0x857C73, particle='ash', chance=0.03, temp=0.2)
c.biome('vent_field', grass=0x6E6258, water=0x4A4038, sky=0x6C554A, fog=0x8C6E5C, particle='large_smoke', chance=0.012, temp=0.5)
c.biome('terrace_pit', grass=0x6A645E, water=0x443E38, sky=0x5E5852, fog=0x6E6760, fog_end=120, particle='ash', chance=0.045, temp=0.2)

c.ground('ash_drift', 'sand', 0x9E988F, accent=0xBDB7AE)
c.ground('poured_grey', 'plate', 0x70747A, accent=0x4C5056, second=0x8E9298)
c.ground('slag_crust', 'crackle', 0x302A2C, accent=0xD2601C, second=0x4A4040)
c.ore('bunkerlead', 0x7E92B4, 'clump', 'block', 'plate', host='poured_grey')
c.ore('geigerite', 0xB4E24A, 'flake', 'flakes', 'bead', host='slag_crust')
c.ore('sealwax', 0xC8282A, 'drop', 'lump', 'drop', host='ash_drift')
c.ore('final_copper', 0xE0803C, 'vein', 'crust', 'ingot', host='deepslate')
c.icon('night_key', 0xC8A24C, ['', '', '..2222', '.211113', '2113.2113', '211...213', '2113.2113', '.211113', '..22113', '....2113', '.....2113', '.....2113.3', '......2113', '......21133', '.......2113', '.......333'])
c.food('tinned_peaches', 'jar', 0xF2A83C, a=0xFFC860, b=0xE88A28, c=0x8A8C94)
c.food('thermos_tea', 'flask', 0xB8BCC4, a=0x9A5A2C, b=0xD7DBE2, c=0x4C5058)

lead = c.mat('c100_lead', 'metal', 0x6E7A8A)
orange = c.mat('c100_orange', 'enamel', 0xE8841C)
yellow = c.mat('c100_yellow', 'enamel', 0xF2C41E)
tape = c.mat('c100_tape', 'satin', 0x17191D)
wax = c.mat('c100_wax', 'clay', 0xB42424)
white = c.mat('c100_white', 'enamel', 0xE6E4DC)
wood = c.mat('c100_wood', 'wood', 0x4A3A2C)
slate = c.mat('c100_slate', 'rock', 0x3A3E44)
lens = c.mat('c100_lens', 'crystal', 0x8CCBE0)
lamp = c.mat('c100_lamp', 'energy', 0xFF6A1C)


@model('closing_order', grip=(8, 1), motion='greatsword')
def closing_order(m):
    """The order itself, as a plate of lead as tall as a forearm: orange hazard bands across it, three strokes of the tally and a red wax seal where a signature goes."""
    haft(m, -6, 4, 1.8, tape, orange, [(-5, -3), (0, 2)], cap=lead)
    m.box(3, 4, 6.6, 13, 5.4, 9.4, orange)
    m.box(5, 5.4, 7.0, 11, 26, 9.0, lead)
    m.box(5.8, 26, 7.2, 10.2, 28, 8.8, lead)
    m.box(6.8, 28, 7.4, 9.2, 30, 8.6, lead)
    m.box(7.5, 30, 7.6, 8.5, 31.4, 8.4, lead)
    for y in (9, 15, 21):
        m.box(4.8, y, 6.8, 11.2, y + 2.2, 9.2, orange)
        m.box(4.8, y + 2.2, 6.8, 11.2, y + 2.8, 9.2, tape)
    for x in (6.2, 7.6, 9.0):
        m.box(x, 12, 6.8, x + 0.7, 14.8, 7.0, tape)
    m.cone(8, 6.4, 7.4, 1.9, 1.9, wax, steps=1, facets=10)
    m.box(7.6, 18, 6.8, 8.4, 20, 7.0, lamp, glow=True)


@model('alarm_pike', grip=(8, 6), motion='polearm')
def alarm_pike(m):
    """A pole with a siren on top of it: two flared horns on a crossbar and a lead point between them. It winds up on its own when it is swung hard."""
    m.box(7, -12, 7, 9, 17, 9, wood)
    for y in (-8, 0, 8):
        m.box(6.6, y, 6.6, 9.4, y + 1.2, 9.4, orange)
    m.box(6.6, 2.6, 6.6, 9.4, 4.2, 9.4, tape)
    m.box(3.5, 17, 7.2, 12.5, 18.4, 8.8, lead)
    for side in (4.4, 11.6):
        m.cone(side, 18.4, 19.4, 1.0, 1.0, lead, steps=1, facets=8)
        m.cone(side, 19.4, 25, 1.2, 3.0, orange, steps=5, facets=10)
        m.cone(side, 24.4, 25.2, 3.0, 3.0, tape, steps=1, facets=10)
        m.box(side - 0.5, 21, 7.5, side + 0.5, 22.6, 8.5, lamp, glow=True)
    m.box(6.8, 18.4, 6.8, 9.2, 20.4, 9.2, lead)
    m.crystal(8, 20.4, 31.5, 1.5, lead, tip=0.55)
    m.box(7.6, 21, 7.6, 8.4, 27, 8.4, lamp, glow=True)
    m.box(6, -12, 6.6, 10, -10.6, 9.4, lead)


bow('flare_bow', 'steel', tape, orange, accent=lead, glow=lamp, length=34, style='recurve', string='white_wool')


@model('hatch_maul', grip=(8, 0), motion='hammer')
def hatch_maul(m):
    """A hatch wheel on a pole: the round handle of a blast door, four spokes and a hub, set on a collar of lead so it can be swung."""
    haft(m, -8, 12, 1.8, wood, orange, [(-7, -4), (4, 7)], cap=lead)
    m.box(5.5, 12, 5.5, 10.5, 15, 10.5, lead)
    m.ring(8, 23, 7.2, 1.7, 3.4, lead, segs=18, plane='xy')
    m.ring(8, 23, 5.4, 0.6, 2.2, orange, segs=14, plane='xy')
    m.box(6.2, 21.2, 6.2, 9.8, 24.8, 9.8, orange)
    for k in range(4):
        a = math.radians(45 + k * 90)
        m.beam((8, 23, 8), (8 + 6.4 * math.cos(a), 23 + 6.4 * math.sin(a), 8), 1.1, 1.8, lead)
    m.beam((8, 15, 8), (8, 21, 8), 1.6, 2.2, lead)
    m.box(7.5, 22.4, 9.2, 8.5, 23.6, 9.8, lamp, glow=True)


@model('wall_tally', grip=(8, 2), motion='staff')
def wall_tally(m):
    """A slate on a pole with the count chalked on it in fives, and a lamp on top that is always lit."""
    haft(m, -10, 12, 1.5, wood, orange, [(-9, -7), (4, 6)])
    m.box(2.5, 12, 6.6, 13.5, 26, 9.4, wood)
    m.box(3.3, 12.8, 6.2, 12.7, 25.2, 9.4, slate)
    for y in (15.2, 19.4, 23.0):
        for g in range(2):
            x = 4.2 + g * 4.4
            for i in range(4):
                m.box(x + i * 0.8, y - 1.3, 6.0, x + i * 0.8 + 0.4, y + 1.3, 6.3, white)
            m.beam((x - 0.3, y - 1.0, 6.0), (x + 3.3, y + 1.0, 6.0), 0.4, 0.3, white)
    m.box(7, 26, 7, 9, 27.4, 9, lead)
    m.cone(8, 27.4, 30.2, 1.4, 1.6, yellow, steps=2, facets=8)
    m.box(7.2, 27.8, 7.2, 8.8, 29.8, 8.8, lamp, glow=True)


pickaxe('plumb_pick', 'steel', wood, orange, accent=lead, length=22, style='straight')
toolaxe('fence_axe', 'steel', wood, orange, accent=lead, length=21, style='hatchet')
shovel('ash_scoop', lead, wood, orange, length=24, style='scoop')
hoe('drain_hoe', 'steel', wood, orange, length=24, style='hoe')
fishing_rod('dip_rod', 'wood_bamboo', tape, orange, accent=lamp, length=36, style='reel')


@model('spare_dial', kind='block')
def spare_dial(m):
    m.cone(8, 1, 3, 5.6, 5.4, lead, steps=2, facets=14)
    m.cone(8, 3, 3.9, 4.7, 4.7, orange, steps=1, facets=14)
    m.cone(8, 3.9, 4.6, 3.7, 3.7, white, steps=1, facets=14)
    m.box(7.5, 4.6, 5.2, 8.5, 5.2, 8.2, tape)
    m.box(9.6, 4.6, 8.2, 11.2, 5.0, 9.0, wax)
    m.box(7.3, 4.6, 7.3, 8.7, 5.6, 8.7, lead)
    m.box(3.2, 3, 7.2, 4.8, 4.6, 8.8, tape)
    m.box(11.2, 3, 7.2, 12.8, 4.6, 8.8, tape)


@model('dead_switch', kind='block')
def dead_switch(m):
    m.box(3, 1, 3, 13, 2.4, 13, lead)
    m.box(4.4, 2.4, 4.4, 11.6, 3.2, 11.6, slate)
    m.box(7, 3.2, 7, 9, 5, 9, tape)
    m.beam((8, 4, 8), (8, 11, 11), 1.5, 1.5, orange)
    m.box(7, 10.6, 10.4, 9, 12.2, 12.4, wax)
    m.box(4.2, 3.2, 10, 5.4, 3.8, 11.2, lamp, glow=True)


@model('hand_siren', kind='block')
def hand_siren(m):
    m.box(2.4, 1, 6.4, 13.6, 2.2, 9.6, wood)
    m.cone(5, 2.2, 4, 3.0, 3.4, lead, steps=1, facets=10)
    m.cone(5, 4, 11, 1.6, 4.6, orange, steps=5, facets=10)
    m.box(10.4, 2.2, 7, 13.4, 5, 9, lead)
    m.box(13, 3, 7.4, 15.4, 3.8, 8.6, yellow)
    m.box(4.4, 6, 7.4, 5.6, 8.4, 8.6, lamp, glow=True)


icons('sealsuit', pieces=('leggings', 'boots'), main=orange, trim=lead, dark=tape, accent=yellow, lit=lamp, legs='full', boots='tall')


@model('sealsuit_helmet', kind='worn', gui=ICON_VIEW)
def sealsuit_helmet(m):
    m.box(0.8, 2.4, 0.8, 15.2, 13.6, 15.2, orange)
    m.box(0.5, 11.6, 0.5, 15.5, 13.0, 15.5, lead)
    m.box(2.2, 5.2, 0.4, 13.8, 11.0, 0.9, tape)
    m.box(2.8, 5.8, 0.2, 13.2, 10.4, 0.6, lens)
    m.box(3.6, 9.6, 0.1, 6.0, 10.2, 0.4, white)
    m.box(1.6, 6.2, 0.4, 2.4, 9.6, 0.8, lead)
    m.box(13.6, 6.2, 0.4, 14.4, 9.6, 0.8, lead)
    for x in (4.6, 11.4):
        m.cone(x, 2.4, 6.4, 1.8, 1.5, lead, steps=3, facets=8)
        m.box(x - 1.4, 3.6, 0.2, x + 1.4, 4.2, 1.0, yellow)
    m.cone(8, 13.6, 17, 2.6, 1.6, lead, steps=2, facets=8)
    m.box(7.4, 16.4, 7.4, 8.6, 17.4, 8.6, lamp, glow=True)


@model('sealsuit_chestplate', kind='worn', gui=ICON_VIEW)
def sealsuit_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, orange)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, yellow)
    m.box(3.8, 3.9, 5.2, 12.2, 5.0, 10.8, tape)
    m.beam((4.4, 12.6, 5.0), (11.6, 4, 5.0), 1.0, 0.8, lead)
    m.beam((11.6, 12.6, 5.0), (4.4, 4, 5.0), 1.0, 0.8, lead)
    m.box(6.2, 7.4, 4.6, 9.8, 9.6, 5.0, slate)
    m.box(6.8, 8.0, 4.4, 7.4, 9.0, 4.8, white)
    m.box(8.2, 8.0, 4.4, 8.8, 9.0, 4.8, white)
    m.box(7.5, 5.6, 4.4, 8.5, 6.4, 4.8, lamp, glow=True)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        m.box(x0, 9.6, 4.8, x1, 14, 11.2, orange)
        m.box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.4, 11.4, yellow)
    for x in (5.2, 10.8):
        m.cone(x, 3, 15, 1.7, 1.7, lead, steps=4, facets=8)
        m.cone(x, 14.4, 16.4, 1.7, 0.8, white, steps=1, facets=8)


@armor('sealsuit')
def sealsuit(s):
    """A sealed suit in hazard orange: a hood with a gold-green visor and a canister on each cheek, a lead harness crossed over the chest and two tall tanks hung down the back like folded wings."""
    s.ramp('suit', ['FFB04C', 'E8841C', 'B05A10', '6A3008'], 'SsuU')
    s.ramp('lead', ['C0C8D2', '8290A0', '525C6A', '2A3038'], 'LlmM')
    s.ramp('glass', ['E8FAFF', '8CD0E6', '3C88A8', '124058'], 'VvwW')
    s.ramp('tank', ['D4D8D0', 'A0A69C', '666C64', '363A36'], 'TtkK')
    s.dot('Y', 0xF2C41E)
    s.dot('B', 0x16181C)
    s.dot('R', 0xE0301C)
    s.dot('Q', 0xFFF2C8)

    h = s.head
    h.shade('suit')
    h.map('f', ['LLLLLLLL', 'SsssssuU', 'LVVwwwWL', 'LvQvwwWL', 'LvvvwwWL', 'LwwwWWWL', 'lmLLLLml', 'mMRBBRMm'])
    h.map('r', ['LLLLLLLL', 'SsssssuU', 'SsssssuU', 'LsssssuL', 'SsssssuU', 'SsssssuU', 'lmLsuUml', 'mMMssuMM'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['LLLLLLLL', 'SsssssuU', 'SsLLLLuU', 'SsLmmLuU', 'SsLmmLuU', 'SsLLLLuU', 'lmLsuULm', 'mMMMMMMm'])
    h.map('t', ['LLLLLLLL', 'LSssssuL', 'LSsLLsuL', 'LSsLRsuL', 'LSsLLsuL', 'LSssssuL', 'LsssssuL', 'LLLLLLLL'])
    s.hat.map('f', ['........'] * 5 + ['TT....TT', 'tK....Kt', 'KK....KK'])
    s.hat.map('r', ['........', '........', '........', '........', '.TTTT...', '.tkkK...', '.tkkK...', '.KKKK...'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('t', ['........', '...LL...', '..LMML..', '..LMRL..', '..LMML..', '...LL...', '........', '........'])

    b = s.body
    b.shade('suit')
    b.map('f', ['YBYBYBYB', 'SsssssuU', 'SLsssuLU', 'SsLsuLuU', 'SssLLusU', 'SsLMMLsU', 'SLsuuuLU', 'SsssssuU', 'SsssssuU', 'BYBYBYBY', 'SsssssuU', 'LlmmmmlM'])
    b.rect('f', 3, 4, 5, 7, 'M')
    b.dots('f', 'Q', (3, 5), (4, 5))
    b.dots('f', 'R', (4, 8))
    b.map('b', ['YBYBYBYB', 'SsssssuU', 'SsLllLuU', 'SsLTtLuU', 'SsLTtLuU', 'SsLTtLuU', 'SsLllLuU', 'SsmMMmuU', 'SsLllLuU', 'BYBYBYBY', 'SsssssuU', 'LlmmmmlM'])
    for face in 'rl':
        b.map(face, ['YBYB', 'SssU', 'SssU', 'LssU', 'SssU', 'SssU', 'SssU', 'LssU', 'SssU', 'BYBY', 'SssU', 'lmmM'])
    b.map('t', ['LLLLLLLL', 'LSsssssL', 'LSsssssL', 'LLLLLLLL'])
    a = s.arm
    a.shade('suit')
    for face in 'frbl':
        a.map(face, ['LlmM', 'SssU', 'SssU', 'SssU', 'SssU', 'SssU', 'SssU', 'BYBY', 'YBYB', 'LllM', 'lmmM', 'MMMM'])
    a.map('t', ['LLLL', 'LssL', 'LssL', 'LLLL'])
    w = s.waist
    w.shade('suit')
    for face in 'fb':
        w.map(face, ['LlmmmmlM', 'SssRRssU', 'SssssssU', 'SsssssuU', 'BYBYBYBY', 'YBYBYBYB'], y=6)
    w.map('r', ['LllM', 'SssU', 'SssU', 'SssU', 'BYBY', 'YBYB'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('suit')
    for face in 'frbl':
        g.map(face, ['SssU'] * 5 + ['LllM', 'LllM'] + ['SssU'] * 3 + ['BYBY', 'YBYB'])
    f = s.foot
    f.shade('lead')
    for face in 'frbl':
        f.map(face, ['LllM', 'LllM', 'YBYB', 'lmmM', 'mMMM', 'MMMM'], y=6)
    f.map('f', ['LllM', 'LllM', 'YBYB', 'lvvM', 'mMMM', 'MMMM'], y=6)
    f.map('u', ['MMMM', 'MmmM', 'MmmM', 'MMMM'])

    # The tanks: two tall cylinders hung from the shoulders, a valve at the top of each and a hazard band round the middle.
    shape = ['...##.....', '..####....'] + ['.######...'] * 16 + ['..####....', '...##.....']
    copykit.armor_tool.WING_SHAPES['tanks'] = shape
    wings(s, 'tank', 'tanks', lining='lead', edge='lead')
    k = s.wing
    for y in range(20):
        for x in range(10):
            if shape[y][x] != '#':
                continue
            if y in (7, 9):
                k.put('b', x, y, 'Y' if (x + y) % 2 == 0 else 'B')
            elif y == 8:
                k.put('b', x, y, 'B' if x % 2 == 0 else 'Y')
            elif y in (2, 3) and x in (3, 4):
                k.put('b', x, y, 'R')
            elif y == 17:
                k.put('b', x, y, 'M')
            elif x == 1:
                k.put('b', x, y, 'T')
            elif x == 6:
                k.put('b', x, y, 'k')


# Who is still out there.

@humanoid('lastreading_watchman')
def watchman(s):
    """A night watchman in a sealed suit gone the grey of the ash, still walking his round with a hand lamp on his shoulder and his eyes on the ground."""
    s.ramp('suit', ['D8A460', 'B07A38', '7A5224', '462E14'], 'SsuU')
    s.ramp('ash', ['E4E0D8', 'B8B4AC', '868078'], 'AaZ')
    s.ramp('glass', ['CCEEF4', '6CA8BC', '2C6078'], 'VvW')
    s.cover('suit')
    s.body.rect('f', 0, 0, 8, 2, 'A').rect('f', 0, 6, 8, 7, 'a').vline('f', 3, 2, 12, 'u').vline('f', 4, 2, 12, 'u')
    s.arm.shade('suit', tone=1)
    s.arm.rect('f', 0, 0, 4, 3, 'A')
    s.leg.shade('suit', tone=2)
    s.leg.rect('f', 0, 9, 4, 12, 'Z')
    s.head.shade('suit')
    s.head.rect('f', 1, 2, 7, 6, 'V')
    s.head.rect('f', 1, 4, 7, 6, 'v')
    s.head.rect('f', 1, 5, 7, 6, 'W')
    s.head.rect('f', 0, 0, 8, 1, 'A')
    k = s.kit
    k.at(0, 0.5, 0, 9.6, 9.6, 9.6, '7A5224')
    k.at(0, 0.6, 4.9, 6.6, 3.8, 0.8, '2C6078')
    k.at(0, 0.7, 5.2, 5.4, 2.6, 0.5, '6CA8BC')
    for x in (-3.6, 3.6):
        k.at(x, -2.2, 4.6, 1.8, 2.4, 2.4, '525C6A')
    k.at(0, 5.3, 0, 3, 1.4, 3, '525C6A')
    k.at(6.0, -1.4, 1.2, 2.8, 2.0, 2.0, 'F2C41E')
    k.at(6.0, -1.4, 2.5, 1.2, 1.2, 0.8, 'FFE8A0')
    k.at(0, -1.6, -5.8, 3.4, 8.0, 2.4, '868078')


@humanoid('lastreading_counter')
def counter(s):
    """The one who stayed at the wall. A thin orange suit, a hood with no visor at all and a board hung from the neck with the count on it."""
    s.ramp('suit', ['F0B05A', 'D88428', 'A05A14', '5E3208'], 'SsuU')
    s.ramp('slate', ['6A6E74', '4A4E54', '2A2E34'], 'LlM')
    s.ramp('chalk', ['FFFFFF', 'D8D8D0', 'A8A8A0'], 'CcZ')
    s.cover('suit')
    for part in (s.body, s.arm, s.leg):
        part.shade('suit')
    s.body.rect('f', 1, 2, 7, 9, 'L').rect('f', 1, 2, 7, 3, 'l')
    for x in (2, 4, 6):
        s.body.vline('f', x, 4, 8, 'C')
    s.body.line('f', 1, 8, 6, 4, 'c')
    s.leg.shade('suit', tone=1)
    s.head.shade('suit')
    s.head.rect('f', 1, 3, 7, 6, 'M')
    s.head.rect('f', 2, 4, 3, 5, 'C').rect('f', 5, 4, 6, 5, 'C')
    k = s.kit
    k.at(0, 0.4, 0, 9.4, 9.2, 9.4, 'A05A14')
    k.at(0, 0.4, 4.9, 6.4, 3.6, 0.7, '2A2E34')
    k.at(0, 1.4, 4.8, 8.4, 0.6, 0.8, 'F2C41E')
    k.at(0, -4.6, 3.6, 9, 9, 1.4, '4A4E54')
    k.at(0, -4.6, 4.4, 8, 8, 0.4, '6A6E74')
    k.at(-3.4, -4.6, 4.7, 0.5, 5.5, 0.4, 'FFFFFF')
    k.at(-1.6, -4.6, 4.7, 0.5, 5.5, 0.4, 'FFFFFF')
    k.at(0.2, -4.6, 4.7, 0.5, 5.5, 0.4, 'FFFFFF')
    k.at(2.0, -4.6, 4.7, 0.5, 5.5, 0.4, 'D8D8D0')


@humanoid('lastreading_washer')
def washer(s):
    """The one that was sent to hose the crew down. A heavy rubber apron, a bell of a hood and a spray gun in one hand that has not been let go."""
    s.ramp('rubber', ['B4A44C', '8A7C2C', '5A501A', '2E2808'], 'RrqQ')
    s.ramp('lead', ['C0C8D2', '8290A0', '525C6A', '2A3038'], 'LlmM')
    s.ramp('glass', ['CCEEF4', '6CA8BC', '2C6078'], 'VvW')
    s.cover('rubber')
    for part in (s.body, s.arm, s.leg):
        part.shade('rubber')
    s.body.rect('f', 0, 0, 8, 1, 'L').rect('f', 1, 3, 7, 12, 'q').rect('f', 1, 3, 7, 4, 'r').hline('f', 11, 1, 7, 'Q')
    s.arm.rect('f', 0, 8, 4, 12, 'L')
    s.leg.shade('rubber', tone=2)
    s.head.shade('rubber')
    s.head.rect('f', 1, 2, 7, 5, 'V').rect('f', 1, 4, 7, 5, 'W')
    k = s.kit
    k.at(0, 0.8, 0, 11.4, 11.4, 11.4, '5A501A')
    k.at(0, 0.6, 5.9, 8.4, 4.2, 0.8, '2C6078')
    k.at(0, 0.8, 6.3, 7.0, 3.0, 0.5, '6CA8BC')
    k.at(0, 6.4, 0, 6.4, 1.6, 6.4, '525C6A')
    k.at(0, -3.4, 6.0, 7, 2.4, 1.2, '2A3038')
    k.at(-6.4, -3.0, 2.4, 1.4, 1.4, 7.0, '525C6A')
    k.at(-6.4, -3.0, 6.4, 2.4, 2.4, 2.0, 'F2C41E')
    k.at(0, 0.4, -6.4, 6, 9.0, 2.6, '525C6A')


# Where they were. A floor is at y 0 and people stand at y 1.

P = dict(ash='cc:ash_drift', pour='cc:poured_grey', slag='cc:slag_crust', grey='gray_concrete', lgrey='light_gray_concrete', white='white_concrete', black='black_concrete',
         orange='orange_concrete', yellow='yellow_concrete', red='red_concrete', iron='iron_block', bars='iron_bars', chain='iron_chain[axis=y]', lamp='lantern',
         hang='lantern[hanging=true]', barrel='barrel[facing=up]', copper='copper_block', glass='glass', pane='glass_pane', desk='dark_oak_slab[type=top]',
         leg='dark_oak_fence', pipe='stripped_spruce_log[axis=x]', redlamp='redstone_lamp[lit=true]')


def dial(b, cx, cy, cz, r, plane='z', angle=40, red=(100, 175)):
    """A gauge stood on a wall: white face, black rim, a red zone and the needle."""
    n = int(r) + 2
    for u in range(-n, n + 1):
        for v in range(-n, n + 1):
            d = math.hypot(u, v)
            if d > r + 0.35:
                continue
            at = (cx + u, cy + v, cz) if plane == 'z' else (cx, cy + v, cz + u)
            ang = math.degrees(math.atan2(v, u)) % 360
            b.set(*at, 'black' if d > r - 0.75 else 'red' if d > r - 1.75 and red[0] <= ang <= red[1] else 'white')
    a = math.radians(angle)
    for t in range(0, int(r - 0.6) + 1):
        u, v = round(math.cos(a) * t), round(math.sin(a) * t)
        b.set(*((cx + u, cy + v, cz) if plane == 'z' else (cx, cy + v, cz + u)), 'black')


def tally(b, x0, y0, z0, count, length=2, axis='x', per=3, step=None):
    """Marks counted in fives on a wall: four strokes and a red one through them. The wall should be white behind them."""
    for n in range(count):
        g, k = divmod(n, 5)
        row, col = divmod(g, per)
        u0 = col * 6
        y = y0 + row * (step or length + 1)

        def put(u, yy, role):
            b.set(*((x0 + u, yy, z0) if axis == 'x' else (x0, yy, z0 + u)), role)

        if k < 4:
            for h in range(length):
                put(u0 + k, y + h, 'black')
        else:
            for i in range(4):
                put(u0 + i, y + (0 if i < 2 else length - 1), 'red')


bunker = c.build('lastreading_sunk_bunker', (31, 17, 21), 'the night crew bunker, dug in and roofed with the ground it was dug out of: nine bunks, a mess, a log and a door that was shut every night by the same hands',
                 **P, stair='stone_brick_stairs[facing=east]', bed='gray_bed[facing=north,part=foot]', bed2='gray_bed[facing=north,part=head]', table='dark_oak_slab[type=top]',
                 seat='spruce_stairs[facing=north]', seat2='spruce_stairs[facing=south]', stove='smoker[facing=south]', shelf='chiseled_bookshelf[facing=south]',
                 shelf2='chiseled_bookshelf[facing=west]', door='iron_door[facing=east,half=lower,hinge=left]', door2='iron_door[facing=east,half=upper,hinge=left]',
                 trap='iron_trapdoor[facing=south,half=top,open=false]', fan='iron_bars', cab='bookshelf', sign='lectern[facing=south]', bell='bell[attachment=ceiling,facing=north]')
b = bunker
b.fill(8, 0, 2, 28, 6, 18, ['pour', 'pour', 'lgrey', 'slag'])
b.fill(9, 1, 3, 27, 5, 17, 'air')
b.fill(9, 0, 3, 27, 0, 17, ['lgrey', 'pour', 'lgrey'])
b.fill(9, 1, 7, 27, 5, 7, 'pour').fill(9, 1, 13, 27, 5, 13, 'pour')
for x in (14, 21):
    b.fill(x, 1, 3, x, 5, 6, 'pour').fill(x, 1, 14, x, 5, 17, 'pour')
for x in (11, 17, 24):
    b.fill(x, 1, 7, x + 1, 3, 7, 'air').fill(x, 1, 13, x + 1, 3, 13, 'air')
    b.fill(x - 1, 1, 7, x - 1, 3, 7, 'yellow').fill(x + 2, 1, 7, x + 2, 3, 7, 'yellow').fill(x - 1, 1, 13, x - 1, 3, 13, 'yellow').fill(x + 2, 1, 13, x + 2, 3, 13, 'yellow')
for x in range(9, 28):
    b.set(x, 0, 10, 'yellow' if x % 2 else 'black')
b.fill(9, 5, 8, 27, 5, 8, 'pipe').fill(9, 5, 12, 27, 5, 12, 'pipe')
for x in (11, 17, 23):
    b.set(x, 5, 10, 'hang')
for x in (13, 19):
    b.fill(x, 1, 8, x, 4, 8, 'bars').set(x, 5, 8, 'iron')
# The blast door at the east end of the hall, shut, with its wheel in front of it and a chain through the wheel.
b.fill(27, 1, 8, 27, 5, 12, 'iron').fill(27, 1, 8, 27, 1, 12, 'yellow').fill(27, 5, 8, 27, 5, 12, 'yellow').fill(27, 2, 8, 27, 4, 8, 'black').fill(27, 2, 12, 27, 4, 12, 'black')
b.arc(26, 3, 10, 1.8, 0, 360, 'bars', axis='x').line((26, 3, 8.4), (26, 3, 11.6), 'bars').line((26, 1.4, 10), (26, 4.6, 10), 'bars').set(26, 3, 10, 'iron').set(26, 2, 10, 'chain')
# The way up: seven steps cut into the ground, open to the sky at the top.
b.fill(8, 1, 9, 8, 3, 11, 'air')
for k in range(7):
    for z in (9, 10, 11):
        b.fill(7 - k, 0, z, 7 - k, k, z, 'pour')
        b.set(7 - k, 1 + k, z, 'stair')
        b.fill(7 - k, 2 + k, z, 7 - k, 6 + k, z, 'air')
b.fill(0, 8, 9, 0, 14, 11, 'air')
b.fill(0, 8, 8, 5, 8, 8, 'bars').fill(0, 8, 12, 5, 8, 12, 'bars').fill(0, 8, 8, 0, 10, 8, 'black').fill(0, 8, 12, 0, 10, 12, 'yellow')
# North, west to east: the bunks, the mess and the log room.
b.set(9, 1, 6, 'bed').set(9, 1, 5, 'bed2').set(11, 1, 6, 'bed').set(11, 1, 5, 'bed2').set(13, 1, 6, 'bed').set(13, 1, 5, 'bed2')
b.fill(9, 1, 3, 13, 1, 3, 'barrel').fill(9, 2, 3, 12, 2, 3, 'barrel').set(10, 3, 3, 'lamp').fill(10, 0, 4, 12, 0, 4, 'orange')
b.set(16, 2, 4, 'table').set(17, 2, 4, 'table').set(16, 2, 5, 'table').set(17, 2, 5, 'table').fill(16, 1, 4, 16, 1, 4, 'leg').fill(17, 1, 5, 17, 1, 5, 'leg')
b.set(16, 1, 6, 'seat').set(17, 1, 6, 'seat').set(18, 1, 4, 'seat2').set(19, 1, 3, 'stove').fill(15, 1, 3, 15, 2, 3, 'shelf').set(20, 1, 6, 'barrel').set(20, 2, 6, 'lamp')
b.set(19, 1, 5, 'seat').set(15, 4, 5, 'hang')
b.fill(23, 2, 3, 26, 2, 3, 'desk').fill(23, 1, 3, 23, 1, 3, 'leg').fill(26, 1, 3, 26, 1, 3, 'leg').set(24, 1, 4, 'seat2').fill(27, 1, 3, 27, 5, 6, 'white')
tally(b, 27, 1, 3, 10, length=2, axis='z', per=1, step=3)
b.set(22, 1, 6, 'barrel').set(22, 2, 6, 'lamp')
# South: the instrument room, the store and the fan room.
dial(b, 10, 3, 17, 1.6, 'z', 50)
dial(b, 12, 3, 17, 1.6, 'z', 118, red=(60, 140))
b.fill(9, 2, 16, 13, 2, 16, 'desk')
b.fill(9, 1, 16, 9, 1, 16, 'leg').fill(13, 1, 16, 13, 1, 16, 'leg')
b.fill(15, 1, 14, 20, 3, 14, 'cab').fill(15, 1, 17, 20, 2, 17, 'barrel').fill(16, 3, 17, 19, 3, 17, 'barrel').set(20, 1, 15, 'barrel')
b.arc(25, 2, 17, 2.1, 0, 360, 'bars', axis='z').line((22.9, 2, 17), (27.1, 2, 17), 'bars').line((25, 0, 17), (25, 4.1, 17), 'bars').set(25, 2, 17, 'iron')
b.fill(22, 1, 14, 22, 1, 14, 'iron').fill(26, 1, 15, 26, 1, 16, 'iron').fill(22, 5, 15, 27, 5, 15, 'pipe')
for sx, sz in ((12, 15), (22, 5)):
    b.tower(sx, 7, 11, sz, 1.6, 'pour', inside='air')
    b.disc(sx, 12, sz, 2.0, 'iron', inner=1.0)
b.fill(24, 7, 15, 24, 18, 15, 'bars').set(24, 19, 15, 'redlamp').line((24, 18, 15), (30, 8, 19), 'bars').line((24, 18, 15), (30, 8, 11), 'bars').line((24, 18, 15), (18, 8, 19), 'bars')
b.litter(9, 3, 27, 17, 'ash', 0.04).decay(0.05, roles=['pour', 'lgrey'], keep=5)
b.loot(20, 1, 16, 'north').loot(13, 1, 4, 'south', kind='barrel').loot(26, 1, 5, 'west')
b.stand(10, 1, 15, yaw=180, look='sealsuit')
b.note(24, 3, 3, 'Night Log, Bunker 4',
       'Night 1. Doors shut. Lights on. Nine of us and the dog.\nNight 20. Still nine. We say it at supper so it stays true.',
       'Night 51. The dial in the end room climbs if you sit. So we do not sit. The cook has not sat since spring and has never been better company.\nNight 52. Somebody has to sit sometime.', facing='south')

gauge = c.build('lastreading_gauge_house', (27, 20, 25), 'the instrument house, where the dials were read every hour on the hour by the people who could not make any of them move',
                **P, door='iron_door[facing=south,half=lower,hinge=left]', door2='iron_door[facing=south,half=upper,hinge=left]', shelf='bookshelf', shelf2='chiseled_bookshelf[facing=south]',
                slabt='smooth_stone_slab[type=top]', seat='spruce_stairs[facing=east]', glass2='light_blue_stained_glass', rod='lightning_rod', bell='bell[attachment=ceiling,facing=north]',
                sign='lectern[facing=north]', horn='waxed_copper_block', bulb='copper_bulb[lit=true]')
g = gauge
g.fill(0, 0, 0, 26, 0, 24, ['ash', 'pour', 'ash', 'slag'])
g.fill(2, 0, 3, 24, 0, 19, ['white', 'lgrey'])
g.walls(2, 1, 3, 24, 7, 19, ['lgrey', 'lgrey', 'white', 'pour'])
for y in (3, 6):
    g.walls(2, y, 3, 24, y, 19, 'orange' if y == 3 else 'black')
g.fill(2, 8, 3, 24, 8, 19, 'pour').fill(3, 9, 4, 23, 9, 18, 'lgrey')
g.fill(3, 9, 4, 23, 9, 4, 'iron').fill(3, 9, 18, 23, 9, 18, 'iron').fill(3, 9, 4, 3, 9, 18, 'iron').fill(23, 9, 4, 23, 9, 18, 'iron')
g.fill(3, 8, 4, 23, 8, 18, ['pour', 'lgrey'])
for x in range(2, 25, 4):
    g.fill(x, 1, 3, x, 7, 3, 'iron').fill(x, 1, 19, x, 7, 19, 'iron')
g.fill(12, 1, 19, 13, 3, 19, 'air').set(12, 1, 19, 'door').set(12, 2, 19, 'door2').fill(11, 1, 20, 14, 1, 21, 'lgrey')
g.fill(11, 4, 19, 14, 5, 19, 'black').fill(11, 4, 20, 14, 4, 20, 'yellow')
for cx, ang, zone in ((5, 30, (120, 180)), (8, 95, (60, 120)), (17, 150, (100, 170)), (20, 60, (20, 80))):
    dial(g, cx, 5, 20, 1.7, 'z', ang, zone)
# Inside: a plotting bench the length of the west wall, a chart cabinet, the pedestal with the master dial and the count on the north wall.
g.fill(3, 1, 4, 22, 5, 4, 'white')
tally(g, 5, 1, 4, 29, length=2, axis='x', per=3)
g.fill(3, 2, 8, 3, 2, 16, 'desk').fill(3, 1, 8, 3, 1, 8, 'leg').fill(3, 1, 12, 3, 1, 12, 'leg').fill(3, 1, 16, 3, 1, 16, 'leg')
g.set(4, 1, 10, 'seat').set(4, 1, 14, 'seat').set(4, 3, 9, 'lamp').fill(22, 1, 6, 22, 3, 8, 'shelf2').fill(22, 1, 10, 22, 3, 14, 'shelf').fill(22, 1, 16, 22, 3, 17, 'shelf2')
g.fill(12, 1, 11, 14, 1, 13, 'iron').fill(12, 2, 11, 14, 2, 13, 'lgrey').ball(13, 5, 12, 2.4, 'glass', hollow=1).fill(13, 3, 12, 13, 5, 12, 'chain').set(13, 2, 12, 'red')
g.fill(13, 8, 12, 13, 8, 12, 'air')
g.set(8, 7, 7, 'hang').set(18, 7, 7, 'hang').set(8, 7, 15, 'hang').set(18, 7, 15, 'hang').set(13, 7, 12, 'bell')
for x in range(5, 22):
    g.set(x, 0, 9, 'yellow' if x % 2 else 'black')
# On the roof: a mast with the master dial on it and a horn bolted to the corner.
g.fill(13, 10, 11, 13, 17, 11, 'bars').fill(12, 10, 11, 14, 10, 11, 'iron')
dial(g, 13, 17, 11, 2.3, 'z', 70, (110, 180))
g.set(13, 19, 11, 'rod')
for i in range(5):
    g.disc(21, 10 + i, 7, 0.7 + i * 0.6, 'horn', inner=0.2 + i * 0.5)
g.fill(21, 9, 7, 21, 9, 7, 'iron')
g.litter(3, 5, 23, 18, 'ash', 0.03).decay(0.05, roles=['lgrey', 'white', 'glass', 'pane'], keep=3)
g.loot(23, 1, 6, 'west').loot(4, 1, 17, 'east', kind='barrel')
g.stand(20, 1, 17, yaw=180, look='sealsuit')
g.note(3, 3, 12, 'Instrument Sheet',
       'Needle at the red. Needle has been at the red since the first week. We reported it. We were told to report it again.',
       'We cleaned the glass and the needle did not move. We cleaned the glass again. We have begun to think it is not the glass.', facing='east')

siren = c.build('lastreading_siren_post', (33, 38, 33), 'the siren post over the lower hatch: a mast, four horns and a ring of fence whose every arm leans in over the shaft, because that is the way it was drawn',
                **P, door='iron_door[facing=east,half=lower,hinge=left]', door2='iron_door[facing=east,half=upper,hinge=left]', horn='waxed_copper_block', hatch='iron_trapdoor[facing=north,half=bottom,open=false]',
                stair='stone_brick_stairs[facing=west]', sign='lectern[facing=west]', rod='lightning_rod', bell='bell[attachment=ceiling,facing=north]', step='smooth_stone_slab[type=bottom]')
s = siren
s.disc(16, 4, 16, 15, ['pour', 'lgrey', 'pour', 'slag'])
for y in range(0, 4):
    s.disc(16, y, 16, 15, ['pour', 'pour', 'lgrey'])
s.disc(16, 4, 16, 12.5, 'white', inner=11.5).disc(16, 4, 16, 11.0, 'ash').disc(16, 4, 16, 6.4, ['lgrey', 'pour'])
for a in range(0, 360, 30):
    r1, r2 = math.radians(a), math.radians(a + 15)
    s.line((16 + 7 * math.cos(r1), 4, 16 + 7 * math.sin(r1)), (16 + 10.5 * math.cos(r1), 4, 16 + 10.5 * math.sin(r1)), 'yellow')
    s.line((16 + 7 * math.cos(r2), 4, 16 + 7 * math.sin(r2)), (16 + 10.5 * math.cos(r2), 4, 16 + 10.5 * math.sin(r2)), 'black')
# The hatch: a plate in the middle with the shaft under it and a chain from every arm of the fence going down to it.
s.disc(16, 4, 16, 3.5, 'iron').disc(16, 4, 16, 2.5, 'black').disc(16, 5, 16, 2.0, 'hatch').set(16, 5, 16, 'red')
for y in range(1, 4):
    s.disc(16, y, 16, 2.0, 'air')
# The vault inside the plinth: a ring of rooms round the shaft, a stair from the east and the motor of the siren.
for y in range(1, 4):
    s.disc(16, y, 16, 9.5, 'air')
    s.disc(16, y, 16, 3.4, 'pour', inner=0.5)
    s.disc(16, y, 16, 2.4, 'air')
s.disc(16, 0, 16, 9.5, ['lgrey', 'white'])
for a in range(0, 360, 45):
    px, pz = 16 + 6.6 * math.cos(math.radians(a)), 16 + 6.6 * math.sin(math.radians(a))
    s.fill(round(px), 1, round(pz), round(px), 3, round(pz), 'iron').set(round(px), 4, round(pz), 'iron')
for k in range(4):
    s.fill(25 + k, 0, 15, 25 + k, k, 17, 'pour')
    s.fill(25 + k, 1 + k, 15, 25 + k, 1 + k, 17, 'stair')
    s.fill(25 + k, 2 + k, 15, 25 + k, 8, 17, 'air')
s.set(14, 1, 21, 'barrel').set(15, 1, 21, 'barrel').set(14, 2, 21, 'barrel').set(19, 1, 21, 'barrel')
s.fill(12, 1, 9, 13, 2, 9, 'copper').set(12, 3, 9, 'lamp').fill(19, 1, 9, 20, 2, 9, 'copper').set(20, 3, 9, 'lamp')
s.set(16, 3, 8, 'hang').set(16, 3, 24, 'hang').set(8, 3, 16, 'hang')
# The fence: posts round the rim, bars between them and an arm from every post that leans in and down over the plate, with a chain on the end of it.
for i in range(18):
    a = math.radians(i * 20 + 10)
    px, pz = 16 + 13.2 * math.cos(a), 16 + 13.2 * math.sin(a)
    ix, iz = 16 + 11.2 * math.cos(a), 16 + 11.2 * math.sin(a)
    s.line((px, 5, pz), (px, 9, pz), 'iron')
    s.line((px, 9, pz), (ix, 7.6, iz), 'bars')
    s.line((ix, 7.4, iz), (ix, 5.4, iz), 'chain')
    b2 = math.radians(i * 20 + 30)
    nx, nz = 16 + 13.2 * math.cos(b2), 16 + 13.2 * math.sin(b2)
    s.line((px, 6, pz), (nx, 6, nz), 'bars').line((px, 8, pz), (nx, 8, nz), 'bars')
s.fill(28, 5, 14, 29, 8, 18, 'air')
# The mast, in the north east corner: four legs closing to a top, rungs between them and four horns on the platform.
for lx, lz in ((24, 2), (28, 2), (24, 6), (28, 6)):
    s.line((lx, 4, lz), (26, 33, 4), 'bars')
for y in range(6, 32, 5):
    w = 2.0 * (33 - y) / 29.0
    s.line((26 - w, y, 4 - w), (26 + w, y, 4 - w), 'iron').line((26 + w, y, 4 - w), (26 + w, y, 4 + w), 'iron').line((26 + w, y, 4 + w), (26 - w, y, 4 + w), 'iron').line((26 - w, y, 4 + w), (26 - w, y, 4 - w), 'iron')
s.fill(23, 33, 1, 29, 33, 7, 'iron')
for hx, hz in ((24, 2), (28, 2), (24, 6), (28, 6)):
    for i in range(4):
        s.disc(hx, 34 + i, hz, 0.6 + i * 0.5, 'horn', inner=0.1 + i * 0.4)
s.fill(26, 34, 4, 26, 37, 4, 'rod')
s.litter(2, 2, 30, 30, 'ash', 0.03).decay(0.04, roles=['lgrey', 'white'], keep=4)
s.loot(10, 1, 16, 'east').loot(16, 1, 23, 'north', kind='barrel')
s.stand(20, 1, 10, yaw=90, look='sealsuit')
s.note(21, 1, 16, 'Siren Test Sheet',
       'Siren tests at midday. This is not a test. It has been going since the third and we have run out of middays.',
       'The plans say the outside is down. We have checked the plans against the ground and both of them are right. Please do not read the fence the other way.', facing='west')


boss = c.build('lastreading_final_desk', (59, 34, 59), 'the closing room, where the last order was read out and put on the desk, and where the crew locks up every night against whatever the door is for',
               **P, stair='stone_brick_stairs[facing=south]', sign='lectern[facing=south]', sign2='lectern[facing=west]', slabt='smooth_stone_slab[type=top]', slabb='smooth_stone_slab[type=bottom]',
               seat='spruce_stairs[facing=north]', soul='soul_lantern', rod='lightning_rod', horn='waxed_copper_block', glass2='light_blue_stained_glass', shelf='bookshelf',
               hatch='iron_trapdoor[facing=north,half=bottom,open=false]')
r = boss
CX = CZ = 29
r.disc(CX, 0, CZ, 29, ['pour', 'lgrey', 'pour', 'slag'])
for ring in range(27, 0, -1):
    r.disc(CX, 0, CZ, ring, ['lgrey', 'pour', 'lgrey'] if (ring // 4) % 2 else ['pour', 'grey', 'pour'])
for a in range(0, 360, 6):
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    for rad in (18, 19):
        r.set(CX + rad * ca, 0, CZ + rad * sa, 'yellow' if (a // 6) % 2 == 0 else 'black')
r.disc(CX, 0, CZ, 7.5, 'black').disc(CX, 0, CZ, 6.2, 'orange').disc(CX, 0, CZ, 4.4, 'black').disc(CX, 0, CZ, 2.6, 'orange').disc(CX, 0, CZ, 1.0, 'black')
for k in range(8):
    a = math.radians(k * 45 + 22.5)
    r.line((CX + 8.6 * math.cos(a), 0, CZ + 8.6 * math.sin(a)), (CX + 17 * math.cos(a), 0, CZ + 17 * math.sin(a)), 'yellow')
# The wall: one round block thick and thirteen high, with slits under the roof and a blast door at every eighth of the circle. All are shut but the south one.
r.tower(CX, 1, 13, CZ, 27.5, 'pour', inside=None)
for y in (4, 8, 12):
    r.disc(CX, y, CZ, 27.5, ['lgrey', 'pour'], inner=27.5)
for a in range(0, 360, 12):
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    for y in (10, 11):
        r.set(CX + 27.5 * ca, y, CZ + 27.5 * sa, 'bars')
for k in range(8):
    ang = k * 45 + 22.5
    ca, sa = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    nx, nz = -sa, ca
    for y in range(1, 6):
        for tt in range(-2, 3):
            px, pz = CX + 27.5 * ca + tt * nx, CZ + 27.5 * sa + tt * nz
            frame = abs(tt) == 2 or y == 5
            r.set(px, y, pz, 'yellow' if frame and (y + tt) % 2 == 0 else 'black' if frame else 'iron')
    ix, iz = CX + 26.5 * ca, CZ + 26.5 * sa
    for dx, dz in ((0, 0), (nx, nz), (-nx, -nz)):
        r.set(ix + dx, 3, iz + dz, 'bars')
    r.set(ix, 4, iz, 'bars').set(ix, 2, iz, 'bars').set(ix, 3, iz, 'iron')
# The roof: a ring of concrete from the wall in to fourteen blocks off the middle, so the middle is open to the ash.
for y in (14, 15):
    r.disc(CX, y, CZ, 27.5, ['pour', 'lgrey'], inner=14)
for a in range(0, 360, 20):
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    r.set(CX + 16 * ca, 13, CZ + 16 * sa, 'hang' if a % 40 == 0 else 'redlamp')
    r.line((CX + 14 * ca, 16, CZ + 14 * sa), (CX + 14 * ca, 18, CZ + 14 * sa), 'iron')
r.disc(CX, 16, CZ, 14.5, 'bars', inner=14.5)
for a in range(0, 360, 15):
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    r.line((CX + 15.5 * ca, 16, CZ + 15.5 * sa), (CX + 15.5 * ca, 20, CZ + 15.5 * sa), 'iron')
    r.line((CX + 15.5 * ca, 20, CZ + 15.5 * sa), (CX + 12.6 * ca, 18.2, CZ + 12.6 * sa), 'bars')
    r.line((CX + 12.6 * ca, 18.0, CZ + 12.6 * sa), (CX + 12.6 * ca, 16.0, CZ + 12.6 * sa), 'chain')
# The catwalk round the wall, on pillars, with a rail of bars on its inner edge.
r.disc(CX, 8, CZ, 25.5, 'slabt', inner=23.5).disc(CX, 9, CZ, 23.5, 'bars', inner=23.5)
for a in range(0, 360, 30):
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    r.fill(round(CX + 24.5 * ca), 1, round(CZ + 24.5 * sa), round(CX + 24.5 * ca), 7, round(CZ + 24.5 * sa), ['pour', 'iron'])
    r.set(CX + 22.8 * ca, 1, CZ + 22.8 * sa, 'lamp')
# The desk end, to the north: a dais, the long desk, the order on it and the count on the wall behind.
r.fill(19, 1, 2, 39, 12, 3, 'pour').fill(19, 1, 4, 39, 12, 4, 'white')
r.fill(20, 0, 5, 38, 1, 12, ['pour', 'lgrey']).fill(20, 1, 5, 38, 1, 5, 'yellow')
tally(r, 20, 2, 4, 44, length=2, axis='x', per=3)
dial(r, 24, 11, 4, 1.9, 'z', 140, (110, 180))
dial(r, 29, 11, 4, 1.9, 'z', 52, (20, 80))
dial(r, 34, 11, 4, 1.9, 'z', 98, (70, 130))
r.fill(23, 3, 8, 35, 3, 8, 'desk').fill(23, 2, 8, 23, 2, 8, 'leg').fill(35, 2, 8, 35, 2, 8, 'leg').fill(29, 2, 8, 29, 2, 8, 'leg')
r.set(29, 2, 9, 'seat').set(26, 4, 8, 'lamp').set(32, 4, 8, 'lamp')
for x in (22, 36):
    r.fill(x, 2, 6, x, 6, 6, 'iron').set(x, 7, 6, 'redlamp')
# Cover to fight round: four low arcs of poured wall on the diagonals, and a stand with a wheel at each of the eight door posts.
for k in range(4):
    for d in range(-9, 10, 1):
        a = math.radians(k * 90 + 45 + d)
        for y in (1, 2, 3):
            r.set(CX + 13.5 * math.cos(a), y, CZ + 13.5 * math.sin(a), ['pour', 'lgrey'][(y + d) % 2] if y < 3 else 'yellow')
for k in range(8):
    a = math.radians(k * 45)
    px, pz = CX + 22 * math.cos(a), CZ + 22 * math.sin(a)
    if k in (1, 2):
        continue
    r.fill(round(px), 1, round(pz), round(px), 4, round(pz), 'iron').disc(round(px), 5, round(pz), 1.2, 'bars', inner=0.5).set(round(px), 5, round(pz), 'redlamp')
# The way down, to the south: a collar in the floor with the vault door open behind it. The door is a ring of iron with its wheel gone to the wall.
r.disc(CX, 0, 51, 4.5, 'iron').disc(CX, 0, 51, 3.4, 'black').disc(CX, 0, 51, 2.4, 'iron').disc(CX, 0, 51, 1.2, 'black')
for a in range(0, 360, 45):
    r.set(CX + 5.8 * math.cos(math.radians(a)), 1, 51 + 5.8 * math.sin(math.radians(a)), 'lamp')
r.arc(CX, 1, 56, 4.2, 0, 180, 'iron', axis='z', thick=0.5)
r.fill(CX - 4, 1, 56, CX - 4, 1, 57, 'iron').fill(CX + 4, 1, 56, CX + 4, 1, 57, 'iron').fill(CX - 3, 1, 56, CX + 3, 4, 58, 'air')
r.fill(CX - 5, 0, 57, CX + 5, 0, 58, 'pour')
r.set(CX - 6, 3, 56, 'iron').line((CX - 6, 3, 56), (CX - 5, 3, 53), 'chain')
# Furniture and what was left.
r.fill(24, 1, 46, 24, 2, 47, 'shelf').fill(34, 1, 46, 34, 2, 47, 'shelf')
r.set(20, 1, 44, 'barrel').set(20, 2, 44, 'barrel').set(38, 1, 44, 'barrel').set(38, 1, 45, 'barrel')
r.litter(2, 2, 56, 50, 'ash', 0.04).decay(0.04, roles=['lgrey', 'pour'], keep=5)
r.loot(20, 2, 10, 'east').loot(38, 2, 10, 'west').loot(24, 1, 48, 'east', kind='barrel')
r.stand(24, 2, 6, yaw=180, look='sealsuit').stand(34, 2, 6, yaw=180, look='sealsuit')
r.note(29, 4, 8, 'The Order',
       'Close the post. Lock every door in order. Seal the lower hatch. Report when it is done. Do not leave one door open to see whether it is still closing.',
       'Receipt, Post 100. Received. Closing.\nReceipt, Post 100. Received. Closing.\nReceipt, Post 100. Received. Closing.', facing='south')
r.note(34, 1, 49, 'Night Shift',
       'Locked up at 22:00. Locked up at 22:00. Locked up at 22:00. The doors are shut each morning and none of us shut them.',
       'We are told the post is closed. Somebody should tell the post.', facing='west')
r.lair((29, 1, 26), (29, 1, 51))
