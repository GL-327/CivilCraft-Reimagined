"""Copy 118, Almost Nothing: hardly any world. Dark blue night with small warm lamps in it, wax white and lamp yellow, and a great deal of nothing around every one."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('118')
c.world(sky=0x07091A, fog=0x0C0F22, clouds=None, fog_start=24, fog_end=210, sun_at=118, daylight=0.34, stars=0.9, sunlight=0x8890C0, light=0x14182C, block_light=0xFFD890,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='end_rod', chance=0.0006)
c.biome('kept_lawn', grass=0x8E9C6C, foliage=0x7E8C5C, water=0x4A5870, sky=0x0A0E24, fog=0x121830, particle='end_rod', chance=0.0012, temp=0.6)
c.biome('spare_room', grass=0x9A8A68, foliage=0x8A7A58, water=0x5A5870, sky=0x120E1C, fog=0x1C1626, particle='end_rod', chance=0.0008, temp=0.7)
c.biome('the_dim', grass=0x5A5A5E, foliage=0x4A4A52, water=0x2A2C3C, sky=0x040408, fog=0x08080E, fog_end=90, particle='ash', chance=0.01, temp=0.3)
c.biome('first_light', grass=0xB8C890, foliage=0xA8C080, water=0x78A0C8, sky=0x2A3260, fog=0x3A4474, fog_end=320, particle='end_rod', chance=0.004, temp=0.9)

c.ground('leftover_turf', 'moss', 0x8C9A6C, accent=0x5E6C48, second=0xC4CE9C)
c.ground('backing_stone', 'paper', 0x8E8A84, accent=0x6E6A66, second=0xB4B0A8)
c.ground('dust_floor', 'sand', 0x6C6862, accent=0x4A4640, second=0x8A867E)
c.ground('light_step', 'dots', 0xFFEEB0, accent=0xFFFFFF, second=0xFFD878)
c.ore('lastlight', 0xFFE070, 'star', 'shards', 'drop', host='backing_stone')
c.ore('remnant', 0xC8C4D8, 'flake', 'crust', 'plate', host='dust_floor')
c.ore('hollowgold', 0xE8B848, 'ring', 'curl', 'coil', host='backing_stone')
c.icon('stray_button', 0xD8D0BC, ['', '', '', '......22222', '....221111122', '...21111111123', '...21111111233', '...2111d1d1233', '...2111d1d1233', '...21111111233', '...22111112334', '....221112334', '......23334'],
       d=0x3A3630)
c.food('kitchen_toast', 'tablet', 0xD8A858, a=0xF0D090, b=0x8A5A28, c=0x5C3A18)
c.food('lamp_fruit', 'fruit', 0xF0D060, a=0xFFF4B0, b=0x6E8A3A, c=0xB88820)

wax = c.mat('c118_wax', 'satin', 0xF0E8D0)
brass = c.mat('c118_brass', 'metal', 0xB8A070)
lead = c.mat('c118_lead', 'metal', 0x5A586C)
ink = c.mat('c118_ink', 'satin', 0x24223A)
glass = c.mat('c118_glass', 'crystal', 0xDCE8F4)
ash = c.mat('c118_ash', 'rock', 0x8A8680)
cord = c.mat('c118_cord', 'leather', 0x7A6A50)
glow = c.mat('c118_glow', 'energy', 0xFFE8A0)


@model('last_candle', grip=(8, 0))
def last_candle(m):
    """A sword made as a candle: a wax blade with a drip tray for a guard, three runs of wax down it and a small flame for the point."""
    haft(m, -6, 3, 1.5, cord, brass, [(-5, -3)], cap=brass)
    m.cone(8, 3, 4.2, 3.8, 3.8, brass, steps=1, facets=14)
    m.cone(8, 4.2, 5.4, 2.8, 2.8, brass, steps=1, facets=14)
    m.box(6.4, 5.4, 6.4, 9.6, 25, 9.6, wax)
    m.box(6.0, 19, 6.0, 10.0, 22, 10.0, wax)
    for x, z, y0, y1 in ((5.7, 7.6, 14, 23), (10.3, 8.6, 10, 19), (7.4, 10.3, 16, 23), (8.9, 5.7, 12, 20)):
        m.box(x - 0.4, y0, z - 0.4, x + 0.4, y1, z + 0.4, wax)
    m.box(7.8, 25, 7.8, 8.2, 27, 8.2, ink)
    m.crystal(8, 26.6, 30.6, 1.4, glow, tip=0.6, glow=True)
    m.box(7.7, 6, 5.9, 8.3, 20, 6.4, glass)


@model('wick_trimmer', grip=(8, 2), motion='dagger')
def wick_trimmer(m):
    """Small scissors: two finger rings, two blades crossed at a pivot and a lit nick on each edge."""
    m.ring(6.0, 2.4, 2.3, 0.7, 0.9, brass, segs=14, plane='xy')
    m.ring(10.0, 2.4, 2.3, 0.7, 0.9, brass, segs=14, plane='xy')
    m.bar(6.4, 4.4, 9.6, 14, 1.4, 0.9, brass)
    m.bar(9.6, 4.4, 6.4, 14, 1.4, 1.2, brass)
    m.bar(9.4, 13.6, 8.1, 25, 1.5, 0.9, glass)
    m.bar(6.6, 13.6, 7.9, 25, 1.5, 1.2, glass)
    m.box(7.2, 12.6, 6.6, 8.8, 14, 9.4, lead)
    m.box(7.7, 18, 7.0, 8.3, 24, 7.3, glow, glow=True)


signal = bow('signal_bow', brass, cord, ink, accent=glass, glow=glow, length=38, style='long', string='white_wool')


@model('lamplighters_pole', grip=(8, 3), motion='staff')
def lamplighters_pole(m):
    """A long pole with a hook at the top and a small lantern hung in the hook. The pole is dark and the lantern is the only part that shines."""
    haft(m, -12, 22, 1.3, ink, brass, [(-11, -8), (3, 5)], cap=brass)
    m.arc(11, 22, 3.0, 20, 200, 0.9, 1.0, brass, segs=10, plane='xy')
    m.box(13.3, 19.2, 7.4, 14.3, 20.3, 8.6, brass)
    m.box(12.6, 15.0, 7.0, 15.0, 15.8, 9.0, brass)
    m.box(12.6, 19.2, 7.0, 15.0, 19.8, 9.0, brass)
    for x in (12.6, 14.4):
        m.box(x, 15.8, 7.0, x + 0.6, 19.2, 7.6, brass)
        m.box(x, 15.8, 8.4, x + 0.6, 19.2, 9.0, brass)
    m.box(13.0, 16.0, 7.6, 14.6, 19.0, 8.4, glow, glow=True)


battleaxe('tether_axe', ash, cord, brass, accent=glass, glow=glow, length=30, style='crescent', size=1.2)

pickaxe('glim_pick', ash, 'wood_dark_oak', brass, accent=glass, glow=glow, length=22, style='straight')
toolaxe('trim_hatchet', lead, 'wood_birch', brass, accent=wax, length=21, style='hatchet')
shovel('floorboard_spade', brass, 'wood_dark_oak', lead, length=24, style='spade')
hoe('sill_hoe', lead, 'wood_birch', brass, length=24, style='hoe')
fishing_rod('lantern_line_rod', 'wood_bamboo', ink, brass, accent=glass, glow=glow, length=36, style='reel')

charm('spare_wick', wax, cord, accent=ink, style='knot')
charm('last_match', ink, brass, accent=wax, glow=glow, style='tag')


@model('pocket_lamp', kind='block')
def pocket_lamp(m):
    m.box(5.5, 1, 5.5, 10.5, 2.2, 10.5, brass)
    m.box(6, 2.2, 6, 10, 9.4, 10, glass)
    m.box(6.9, 3.2, 6.9, 9.1, 7.4, 9.1, glow, glow=True)
    m.box(5.5, 9.4, 5.5, 10.5, 10.6, 10.5, brass)
    m.ring(8, 12.6, 1.7, 0.5, 0.6, brass, segs=10, plane='xy')
    m.box(7.3, 10.6, 7.3, 8.7, 11.4, 8.7, brass)


@model('gleamhold_helmet', kind='worn', gui=ICON_VIEW)
def gleamhold_helmet(m):
    """No helmet at all: a flat brow band in three pieces that stands off the face, three shards behind the head and a ring of light over everything, with a bead of light at each join."""
    m.rbox(8, 9.6, 0.9, 6.0, 1.4, 0.9, wax, axis='y', angle=0)
    m.rbox(3.6, 9.6, 2.6, 4.4, 1.4, 0.9, wax, axis='y', angle=-48)
    m.rbox(12.4, 9.6, 2.6, 4.4, 1.4, 0.9, wax, axis='y', angle=48)
    m.rbox(8, 12.8, 13.6, 1.2, 5.6, 0.9, wax, axis='z', angle=12)
    m.rbox(4.6, 11.4, 12.6, 1.0, 4.2, 0.9, wax, axis='z', angle=-20)
    m.rbox(11.4, 11.4, 12.6, 1.0, 4.2, 0.9, wax, axis='z', angle=24)
    for x, y, z in ((5.2, 9.6, 1.2), (10.8, 9.6, 1.2), (2.0, 9.6, 4.6), (14.0, 9.6, 4.6)):
        m.box(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5, glow, glow=True)
    m.ring(8, 15.6, 7.2, 0.4, 0.4, glow, segs=24, plane='xz', glow=True)


@model('gleamhold_chestplate', kind='worn', gui=ICON_VIEW)
def gleamhold_chestplate(m):
    """A breast plate, a spine plate and two shoulder plates, none of them touching the body or each other, with a thread of light over each shoulder to hold them."""
    m.box(4.2, 5.4, 3.6, 11.8, 12.6, 4.6, wax)
    m.box(5.0, 3.8, 3.8, 11.0, 5.4, 4.4, wax)
    m.box(6.0, 3.0, 11.8, 10.0, 12.6, 12.6, wax)
    for x0, x1 in ((0.4, 3.6), (12.4, 15.6)):
        m.box(x0, 12.6, 4.8, x1, 14.0, 11.2, wax)
        m.box(x0 + 0.4, 14.0, 5.6, x1 - 0.4, 14.8, 10.4, lead)
    for x in (5.2, 10.4):
        m.box(x, 12.8, 4.7, x + 0.5, 13.6, 11.6, glow, glow=True)
    m.box(7.5, 5.0, 4.0, 8.5, 12.0, 4.5, glow, glow=True)


icons('gleamhold', pieces=('leggings', 'boots'), main=wax, trim=brass, dark=ink, accent=glass, lit=glow, legs='wraps', boots='shoes')


@armor('gleamhold')
def gleamhold(s):
    """Almost no armour. A thin band across the brow, one floating plate on the chest and one on the spine, a shoulder shard to each side, a shin plate to each leg and a sole under each foot,
    all of them wax white over a body that is only shade, with a hanging cape of loose threads of lamp light behind. Everything between the pieces is the wearer."""
    s.ramp('wax', ['FFFDF2', 'F0E8CE', 'CDBF9C', '8E8468'], 'WwVv')
    s.ramp('lamp', ['FFF6C0', 'F6D468', 'C49A30'], 'LlK')
    s.ramp('ink', ['3C3A56', '24223C', '14122A', '0A0818'], 'IiXx')

    def over(part, face, rows, y=0):
        part.map(face, [row.replace('.', '_') for row in rows], y=y)

    h = s.head
    for face in 'rflb':
        h.rect(face, 0, 3, 8, 4, 'W')
        h.rect(face, 0, 4, 8, 5, 'w')
    h.put('f', 3, 3, 'L')
    h.put('f', 4, 3, 'L')
    h.put('f', 3, 4, 'l')
    h.put('f', 4, 4, 'l')
    k = s.hat
    for x, y in ((1, 1), (6, 1), (3, 0)):
        k.put('t', x, y, 'W')
        k.put('t', x, y + 1, 'w')
    k.put('b', 3, 1, 'W')
    k.put('b', 3, 2, 'W')
    k.put('b', 3, 3, 'w')
    k.put('b', 4, 1, 'L')

    b = s.body
    b.shade('ink', tone=2)
    over(b, 'f', ['........', '.WWWWWW.', '.WwwwwV.', '.WwwwwV.', '..VvvV..', '...VV...', '........', '...LL...', '...LL...', '...L....', '...L....', '........'])
    over(b, 'b', ['........', '........', '...WW...', '...WV...', '...Wv...', '...Wv...', '...WV...', '...Wv...', '...Wv...', '...vv...', '........', '........'])
    a = s.arm
    a.shade('ink', tone=2)
    for face in 'frbl':
        over(a, face, ['WWWW', 'wwww', 'VVvv'] + ['....'] * 9)
    a.put('f', 0, 3, 'L')
    a.put('f', 3, 3, 'L')
    a.map('t', ['WWWW', 'WwwV', 'WwwV', 'VvvV'])
    w = s.waist
    w.shade('ink', tone=3)
    for face in 'frbl':
        fw = 8 if face in 'fb' else 4
        w.hline(face, 0, 0, fw - 1, 'L')
        w.hline(face, 1, 0, fw - 1, 'K')
    g = s.leg
    g.shade('ink', tone=2)
    over(g, 'f', ['....', '....', '....', '....', '.LL.', '.WW.', '.Ww.', '.Ww.', '.Wv.', '.vv.', '....', '....'])
    over(g, 'r', ['....', '....', '....', '....', '....', '....', '.WW.', '.Wv.', '.Wv.', '....', '....', '....'])
    f = s.foot
    f.shade('ink', tone=3)
    for face in 'frbl':
        over(f, face, ['....', '....', '....', '....', '....', 'wwww'], y=6)
    f.map('u', ['WwwV', 'WwwV', 'WwwV', 'VvvV'])

    # Behind the shoulders: a cape that is only some threads, long and short, each ending in a point of light.
    lengths = {0: 20, 2: 15, 4: 19, 6: 12, 8: 17, 9: 20}
    rows = []
    for y in range(20):
        rows.append(''.join('#' if y < 2 or (x in lengths and y < lengths[x]) else '.' for x in range(10)))
    copykit.armor_tool.WING_SHAPES['threads'] = rows
    wings(s, 'wax', 'threads', lining='lamp', edge='wax')
    q = s.wing
    for x, y in ((0, 19), (2, 14), (4, 18), (6, 11), (8, 16), (9, 19)):
        q.put('b', x, y, 'L')
        q.put('f', 9 - x, y, 'L')


# Who is still out there.

@humanoid('almost_dimmer')
def dimmer(s):
    """A long coat of folded grey cloth and a tall cone for a head that is a snuffer. It goes about with it down over the flame."""
    s.ramp('coat', ['A8A8B0', '808088', '5A5A64', '34343E'], 'CcdD')
    s.ramp('cloth', ['D8D4C8', 'A8A498', '787468'], 'PpQ')
    s.cover('coat')
    for y in (2, 5, 8):
        s.body.hline('f', y, 1, 6, 'D')
    s.body.vline('f', 3, 0, 12, 'Q').vline('f', 4, 0, 12, 'Q')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'dddd', '____', '____', '____', '____', 'dddd', '____', '____', '____', 'PPPP', 'pppp'])
    s.leg.shade('coat', tone=2)
    s.head.shade('cloth')
    s.head.rect('f', 1, 4, 3, 5, 'Q').rect('f', 5, 4, 7, 5, 'Q')
    k = s.kit
    k.at(0, 8.0, 0, 9.4, 1.4, 9.4, '787468')
    k.at(0, 9.2, 0, 7.2, 1.6, 7.2, '8A867A')
    k.at(0, 10.8, 0, 5.0, 1.6, 5.0, '9A968A')
    k.at(0, 12.4, 0, 2.8, 1.6, 2.8, 'A8A498')
    k.at(0, 13.8, 0, 1.0, 1.6, 1.0, 'D8D4C8')
    k.at(0, 8.0, 5.0, 1.0, 1.0, 0.4, 'FFE8A0', glow=True)


@humanoid('almost_glimmer')
def glimmer(s):
    """Thin and lit from the inside, the colour of a candle flame, with a small hanging lantern for a head and nothing in the lantern but light."""
    s.ramp('lit', ['FFF4C0', 'F0D880', 'C8A850', '8A7030'], 'LlmM')
    s.ramp('bone', ['E8E0C8', 'B8B098', '888068'], 'BbN')
    s.cover('lit')
    s.body.rect('f', 2, 1, 5, 9, 'B')
    s.body.vline('f', 3, 0, 12, 'L').vline('f', 4, 0, 12, 'L')
    s.arm.shade('bone', tone=1)
    s.leg.shade('lit', tone=1)
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'N').rect('f', 5, 3, 7, 4, 'N')
    k = s.kit
    k.at(0, 8.0, 0, 8.6, 0.8, 8.6, '8A7030')
    for x, z in ((-3.8, -3.8), (3.8, -3.8), (-3.8, 3.8), (3.8, 3.8)):
        k.at(x, 11.2, z, 0.8, 6.0, 0.8, '8A7030')
    k.at(0, 11.2, 0, 5.8, 5.2, 5.8, 'FFF0A8', glow=True)
    k.at(0, 14.4, 0, 8.6, 0.9, 8.6, '8A7030')


@humanoid('almost_gap')
def gap(s):
    """A tall dark figure with a doorway of light let into its chest: a bright frame, a paler door in it and a handle. Over its head stands an empty door frame."""
    s.ramp('coat', ['4A4860', '34324C', '22203A', '12102A'], 'CcdD')
    s.ramp('lamp', ['FFF6C0', 'F6D468', 'C49A30'], 'LlK')
    s.ramp('skin', ['9A98A8', '706E80', '4A485A'], 'HhJ')
    s.cover('coat')
    s.body.rect('f', 1, 1, 7, 12, 'L')
    s.body.rect('f', 2, 2, 6, 12, 'K')
    s.body.rect('f', 2, 2, 6, 11, 'l')
    s.body.put('f', 5, 7, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'dddd', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'L').rect('f', 5, 3, 7, 4, 'L')
    k = s.kit
    k.at(-4.6, 10.2, 0, 1.4, 5.8, 1.4, '34324C')
    k.at(4.6, 10.2, 0, 1.4, 5.8, 1.4, '34324C')
    k.at(0, 13.3, 0, 10.6, 1.2, 1.4, '34324C')
    k.at(0, 10.2, 0, 7.4, 5.0, 0.4, 'FFF0B0', glow=True)


# Where they were. The floor of each stands at 6 and people stand at 7: the six blocks under it are what is left of the floor it was cut from, with its root showing.

PAL = dict(back='cc:backing_stone', turf='cc:leftover_turf', dust='cc:dust_floor', step='cc:light_step',
           oak='oak_planks', spruce='spruce_planks', dark='dark_oak_planks', birch='birch_planks', log='stripped_spruce_log[axis=y]', logx='stripped_spruce_log[axis=x]',
           logz='stripped_spruce_log[axis=z]', dlog='dark_oak_log[axis=y]', dlogx='dark_oak_log[axis=x]', dlogz='dark_oak_log[axis=z]',
           slab='spruce_slab[type=bottom]', slabt='spruce_slab[type=top]', dslab='dark_oak_slab[type=bottom]', dslabt='dark_oak_slab[type=top]', fence='spruce_fence',
           plate='spruce_pressure_plate', stone='stone_bricks', cracked='cracked_stone_bricks', mossy='mossy_stone_bricks', swall='stone_brick_wall',
           sslab='smooth_stone_slab[type=bottom]', glass='glass', pane='glass_pane', bars='iron_bars', chain='iron_chain[axis=y]', lantern='lantern',
           hang='lantern[hanging=true]', soul='soul_lantern', on='candle[candles=4,lit=true]', off='candle[candles=4,lit=false]', c1='candle[candles=1,lit=false]',
           c2='candle[candles=2,lit=true]', c3='candle[candles=3,lit=false]', rod='end_rod[facing=up]', sea='sea_lantern', quartz='smooth_quartz',
           qpil='quartz_pillar[axis=y]', chisel='chiseled_quartz_block', gold='gold_block', white='white_concrete', lgray='light_gray_concrete', black='black_concrete',
           carpet='white_carpet', gcarpet='gray_carpet', red='red_carpet', blue='light_blue_carpet', wool='white_wool', rwool='red_wool', shelf='bookshelf',
           barrel='barrel[facing=up]', furnace='furnace[facing=south,lit=false]', smoker='smoker[facing=south,lit=false]', cauldron='cauldron', smith='smithing_table',
           bench='crafting_table', grind='grindstone[face=floor,facing=south]', hay='hay_block', pot='flower_pot',
           st_e='spruce_stairs[facing=east,half=bottom]', st_w='spruce_stairs[facing=west,half=bottom]', st_n='spruce_stairs[facing=north,half=bottom]',
           st_s='spruce_stairs[facing=south,half=bottom]', dst_n='dark_oak_stairs[facing=north,half=bottom]')


def plinth(b, cx, cz, radius):
    """The floor the building was cut from: six layers narrowing downward to a root, with a skin of turf on the top."""
    for y in range(0, 6):
        r = max(2.2, radius * (0.28 + 0.72 * y / 5.0))
        b.disc(cx, y, cz, r, ['back', 'back', 'dust', 'back'] if y % 2 else ['back', 'dust', 'back'])
    b.disc(cx, 5, cz, radius, ['turf', 'turf', 'back'])


def lamp(b, x, y, z, lit=True):
    """The floor's own lamp: a short post of stone with candles on it."""
    b.set(x, y, z, 'swall').set(x, y + 1, z, 'swall').set(x, y + 2, z, 'on' if lit else 'off')


# ---------------------------------------------------------------- the half kitchen

kit = c.build('almost_half_kitchen', (21, 15, 19), 'half a kitchen: stove and counter and table cut off clean down one line, the other half drawn in thin bars like a plan, with a kettle still on the part that is left', **PAL)
plinth(kit, 10, 9, 9)
kit.disc(10, 6, 9, 8.6, ['turf', 'turf', 'back'])
kit.fill(3, 6, 3, 10, 6, 15, ['oak', 'spruce', 'oak', 'birch'])
kit.fill(3, 7, 3, 10, 7, 3, ['stone', 'cracked', 'stone']).fill(3, 7, 3, 3, 7, 15, ['stone', 'mossy', 'stone'])
kit.fill(4, 8, 3, 10, 11, 3, ['spruce', 'oak', 'spruce']).fill(3, 8, 4, 3, 11, 15, ['spruce', 'oak', 'spruce'])
for x, z in ((3, 3), (3, 15), (10, 3), (10, 15)):
    kit.fill(x, 7, z, x, 12, z, 'log')
kit.fill(3, 12, 3, 10, 12, 3, 'logx').fill(3, 12, 15, 10, 12, 15, 'logx').fill(3, 12, 3, 3, 12, 15, 'logz').fill(10, 12, 3, 10, 12, 15, 'logz')
kit.fill(2, 13, 2, 11, 13, 16, ['dslabt', 'dslabt', 'dslab'])
kit.fill(4, 13, 4, 9, 13, 15, 'dslabt')
kit.fill(5, 13, 5, 5, 16, 5, 'stone')
kit.fill(6, 8, 3, 7, 10, 3, 'air').fill(6, 9, 3, 7, 10, 3, 'pane')
kit.fill(3, 9, 7, 3, 10, 8, 'pane').fill(3, 9, 11, 3, 10, 12, 'pane')
kit.fill(4, 7, 3, 4, 7, 3, 'stone')
# The counters: stove, smoker, a sink with a tap that runs into the floor, a barrel and a long run of top.
kit.set(4, 7, 4, 'furnace').set(5, 7, 4, 'smoker').set(6, 7, 4, 'dark').set(7, 7, 4, 'cauldron').set(8, 7, 4, 'barrel').set(9, 7, 4, 'dark')
kit.fill(4, 8, 4, 6, 8, 4, 'sslab').fill(8, 8, 4, 8, 8, 4, 'sslab').set(9, 8, 4, 'sslab')
kit.fill(4, 7, 5, 4, 7, 11, 'dark').fill(4, 8, 5, 4, 8, 11, 'sslab').set(4, 9, 8, 'pot')
kit.set(6, 8, 4, 'c2').set(5, 9, 4, 'c1')
# The table and its two chairs, a rug and a lamp hung from the roof on a chain.
for x, z in ((7, 9), (8, 9), (7, 10), (8, 10)):
    kit.set(x, 8, z, 'slabt')
kit.set(7, 7, 9, 'fence').set(8, 7, 10, 'fence').set(7, 9, 9, 'c2').set(8, 9, 10, 'pot')
kit.set(6, 7, 9, 'st_w').set(9, 7, 10, 'st_e')
kit.fill(5, 7, 11, 9, 7, 12, 'red')
kit.fill(6, 9, 6, 6, 11, 6, 'chain').set(6, 8, 6, 'hang').fill(8, 10, 11, 8, 11, 11, 'chain').set(8, 9, 11, 'cauldron')
kit.fill(4, 7, 13, 4, 8, 14, 'shelf').set(5, 8, 13, 'c3')
kit.set(9, 7, 14, 'barrel').set(8, 7, 14, 'hay')
# The cut: two bare posts and a beam stand at the line the kitchen stops at, and past them is only the plan of the rest, in bars.
for x, z in ((17, 3), (17, 15), (17, 9)):
    kit.fill(x, 7, z, x, 12, z, 'bars')
kit.fill(11, 12, 3, 17, 12, 3, 'bars').fill(11, 12, 15, 17, 12, 15, 'bars').fill(17, 12, 3, 17, 12, 15, 'bars')
kit.fill(11, 7, 3, 17, 7, 3, 'bars').fill(11, 7, 15, 17, 7, 15, 'bars').fill(17, 7, 3, 17, 7, 15, 'bars')
kit.fill(13, 7, 5, 16, 7, 5, 'bars').fill(13, 8, 5, 16, 8, 5, 'bars')
kit.fill(13, 7, 11, 14, 7, 12, 'bars').fill(13, 8, 11, 13, 8, 11, 'bars').fill(14, 8, 12, 14, 8, 12, 'bars')
kit.disc(15, 6, 9, 3.2, ['turf', 'turf', 'back'])
lamp(kit, 14, 7, 9)
kit.set(12, 7, 9, 'rod').set(12, 8, 9, 'c1')
kit.litter(4, 7, 10, 15, 'gcarpet', 0.04).decay(0.05, roles=['spruce', 'oak', 'glass', 'pane'])
kit.loot(4, 7, 15, 'east').loot(10, 7, 14, 'west', kind='barrel')
kit.stand(9, 7, 12, yaw=270, look='gleamhold')
kit.note(9, 8, 4, 'Tea', 'I make tea for one and pour a little extra. The extra goes cold. That is fine.',
         'The kettle still boils. The tap runs into the floor and the floor does not mind.', facing='south')
kit.note(6, 7, 14, 'The Other Half', 'The wall on this side is cut clean. I stood at the cut and could see the other half of my kitchen drawn in thin lines like a plan.',
         'I put the kettle on that side too. It stayed in the lines. I took it back.', facing='east')

# ---------------------------------------------------------------- the lamp store

store = c.build('almost_lamp_store', (17, 26, 17), 'a narrow shop that sold lamps, with rows of them on every shelf and a chandelier of candles over the middle, the lamps getting dimmer along the posts outside until the last has no light at all', **PAL)
plinth(store, 8, 8, 8)
store.disc(8, 6, 8, 7.6, ['dark', 'spruce', 'dark'])
store.fill(4, 6, 4, 12, 6, 12, ['dark', 'spruce', 'dark'])
store.fill(4, 7, 4, 12, 8, 4, ['stone', 'cracked', 'stone']).fill(4, 7, 12, 12, 8, 12, ['stone', 'cracked', 'stone'])
store.fill(4, 7, 4, 4, 8, 12, ['stone', 'mossy', 'stone']).fill(12, 7, 4, 12, 8, 12, ['stone', 'mossy', 'stone'])
store.fill(4, 9, 4, 12, 17, 4, ['dark', 'spruce', 'dark']).fill(4, 9, 12, 12, 17, 12, ['dark', 'spruce', 'dark'])
store.fill(4, 9, 4, 4, 17, 12, ['dark', 'spruce', 'dark']).fill(12, 9, 4, 12, 17, 12, ['dark', 'spruce', 'dark'])
for x, z in ((4, 4), (12, 4), (4, 12), (12, 12), (8, 4), (4, 8), (12, 8)):
    store.fill(x, 7, z, x, 17, z, 'dlog')
for y in (12, 17):
    store.fill(4, y, 4, 12, y, 4, 'dlogx').fill(4, y, 12, 12, y, 12, 'dlogx').fill(4, y, 4, 4, y, 12, 'dlogz').fill(12, y, 4, 12, y, 12, 'dlogz')
store.gable(4, 18, 4, 12, 12, 'dark_oak_stairs', ridge='dslab', overhang=1, end='dark', axis='x')
store.fill(7, 7, 12, 9, 9, 12, 'air').fill(6, 10, 12, 10, 10, 12, 'dlogx')
store.fill(5, 11, 12, 6, 14, 12, 'pane').fill(10, 11, 12, 11, 14, 12, 'pane')
store.fill(4, 10, 6, 4, 14, 7, 'pane').fill(12, 10, 6, 12, 14, 7, 'pane').fill(4, 10, 9, 4, 14, 10, 'pane').fill(12, 10, 9, 12, 14, 10, 'pane')
store.fill(8, 21, 7, 9, 22, 9, 'air')
# The mezzanine and the stair up to it.
store.fill(5, 12, 5, 11, 12, 8, ['dark', 'spruce', 'dark']).fill(5, 13, 5, 11, 13, 5, 'slabt')
for i in range(4):
    store.fill(11, 7, 11 - i, 11, 7 + i, 11 - i, 'dark')
    store.set(11, 8 + i, 11 - i, 'dst_n')
# Shelves of lamps, every one set out in its place, and the dim ones at the end.
for z in range(5, 12):
    store.set(5, 8, z, 'dslabt').set(5, 10, z, 'dslabt')
    store.set(5, 9, z, ['lantern', 'off', 'c3', 'lantern', 'soul', 'c2', 'off'][z - 5]).set(5, 11, z, ['off', 'lantern', 'c1', 'soul', 'off', 'lantern', 'c2'][z - 5])
for x in range(6, 11):
    store.set(x, 8, 5, 'dslabt').set(x, 10, 5, 'dslabt')
    store.set(x, 9, 5, ['lantern', 'c2', 'off', 'soul', 'lantern'][x - 6]).set(x, 11, 5, ['c3', 'off', 'lantern', 'c1', 'off'][x - 6])
# The chandelier: a ring of bars on a chain with candles all round it.
store.fill(8, 14, 10, 8, 16, 10, 'chain')
store.disc(8, 13, 10, 2.2, 'bars', inner=1.4)
for a in range(0, 360, 60):
    store.set(8 + 2.0 * math.cos(math.radians(a)), 14, 10 + 2.0 * math.sin(math.radians(a)), 'c2')
store.set(8, 13, 10, 'hang')
store.set(6, 7, 10, 'smith').set(5, 7, 10, 'bench').set(6, 7, 11, 'grind').set(5, 7, 9, 'barrel')
store.fill(10, 7, 6, 10, 8, 6, 'hay').set(10, 9, 6, 'c3')
store.fill(8, 7, 6, 9, 7, 6, 'dark').fill(8, 8, 6, 9, 8, 6, 'dslabt')
# The posts outside, going dim one by one along a walk out to the edge of the floor.
store.disc(15, 6, 8, 2.4, ['dark', 'spruce', 'dark']).disc(15, 5, 8, 2.0, ['back', 'dust'])
for x, z, kind in ((13, 6, 'lantern'), (15, 6, 'soul'), (13, 10, 'c3'), (15, 10, 'off')):
    store.set(x, 7, z, 'swall').set(x, 8, z, 'swall').set(x, 9, z, kind)
store.set(7, 11, 13, 'hang').set(9, 11, 13, 'hang')
store.fill(6, 12, 13, 10, 12, 13, 'dslabt')
lamp(store, 8, 7, 8, lit=True)
store.litter(5, 7, 11, 11, 'gcarpet', 0.04).decay(0.05, roles=['dark', 'spruce', 'glass', 'pane', 'stone'])
store.loot(5, 7, 11, 'east').loot(11, 7, 5, 'south', kind='barrel')
store.stand(10, 7, 9, yaw=180, look='gleamhold')
store.note(9, 8, 6, 'Stock', 'I have more lamps than floors. I light them one at a time and carry them out. Each one is a small yes.', facing='south')
store.note(7, 13, 6, 'Wicks', 'Wax I can make. Wicks I counted twice and then stopped counting.',
           'There is a pair of scissors in the drawer for them. They are very sharp. Be nice to them.', facing='south')

# ---------------------------------------------------------------- the window seat

win = c.build('almost_window_seat', (25, 20, 15), 'a great arched window with half its panes gone standing at the edge of a floor, a long bench under it with cushions put out for company, and nothing at all on the other side', **PAL)
for cx, r in ((7, 6.0), (12, 7.4), (17, 6.0)):
    plinth(win, cx, 8, r)
for cx, r in ((7, 5.6), (12, 7.0), (17, 5.6)):
    win.disc(cx, 6, 8, r, ['dark', 'spruce', 'dark'])
win.fill(5, 6, 5, 19, 6, 12, ['dark', 'spruce', 'dark'])
win.fill(4, 6, 4, 20, 6, 4, 'dark')
win.fill(4, 7, 5, 20, 7, 5, 'dark').fill(3, 7, 6, 21, 7, 6, 'dslab')
for x in (4, 20):
    win.fill(x, 8, 5, x, 11, 5, 'dlog')
win.arc(12, 11, 5, 8.5, 0, 180, 'dlog', axis='z', thick=0.5)
win.arc(12, 11, 5, 7.5, 0, 180, 'dlog', axis='z', thick=0.5)
for x in (8, 12, 16):
    win.fill(x, 8, 5, x, 17 if x == 12 else 16, 5, 'dlog')
win.fill(5, 12, 5, 19, 12, 5, 'dlogx')
panes = [(x, y) for x in range(5, 20) for y in range(8, 18) if (y <= 11 or ((x - 12) ** 2 + (y - 11) ** 2) <= 6.8 ** 2) and x not in (8, 12, 16) and y != 12]
for i, (x, y) in enumerate(panes):
    if (x * 7 + y * 13) % 11 < 6:
        win.set(x, y, 5, 'pane')
for x in (5, 19):
    win.fill(x, 8, 6, x, 14, 6, 'wool')
win.set(5, 11, 6, 'rwool').set(19, 11, 6, 'rwool')
# The bench under the window and the cushions put out on it.
win.fill(5, 7, 7, 19, 7, 7, 'slab')
for i, x in enumerate(range(5, 20)):
    win.set(x, 8, 7, ['blue', 'white', 'red', 'white'][i % 4])
win.fill(5, 7, 8, 19, 7, 8, 'slab')
# A low table, a tray and a rug.
win.fill(8, 7, 10, 16, 7, 13, 'red').fill(9, 7, 11, 15, 7, 12, 'carpet')
win.fill(11, 7, 11, 13, 7, 11, 'slab').set(12, 8, 11, 'c2').set(11, 8, 11, 'pot').set(13, 8, 11, 'c3')
win.set(6, 7, 11, 'swall').set(6, 8, 11, 'swall').set(6, 9, 11, 'on')
win.fill(4, 7, 10, 4, 9, 11, 'shelf')
win.set(20, 7, 11, 'smoker').set(20, 8, 11, 'sslab')
win.set(5, 7, 13, 'dark').set(19, 7, 13, 'dark')
win.set(17, 7, 12, 'barrel')
# Behind the window there is a ledge one block deep with a few lights on it, and then the dark.
win.set(6, 7, 4, 'rod').set(12, 7, 4, 'rod').set(18, 7, 4, 'rod')
win.fill(12, 19, 5, 12, 19, 5, 'chain')
win.fill(8, 9, 3, 8, 12, 3, 'chain').fill(16, 9, 3, 16, 12, 3, 'chain')
win.set(8, 8, 3, 'hang').set(16, 8, 3, 'hang')
win.litter(5, 8, 19, 13, 'gcarpet', 0.03).decay(0.05, roles=['dark', 'spruce', 'pane'])
win.loot(20, 7, 9, 'west').loot(4, 7, 9, 'east', kind='barrel')
win.stand(15, 7, 10, yaw=0, look='gleamhold')
win.note(6, 7, 13, 'The Window', 'I sat here a long time. The window shows what is out there, which is nothing, nicely framed. I have started to like it.', facing='north')
win.note(19, 8, 13, 'Cushions', 'I put out cushions in case somebody sat with me. Nobody has. The cushions stay warm anyway.', facing='north')

# ---------------------------------------------------------------- the wide floor

boss = c.build('almost_the_wide_floor', (55, 24, 55), 'the one floor wide enough for everybody: a thin disc of light with rings and spokes of white, lamps round the edge going out one by one, and an arch at the south end that somebody lit last', **PAL)
boss.disc(27, 2, 27, 26.5, 'step')
for ring in (25.6, 19.6, 13.6, 7.6):
    boss.disc(27, 2, 27, ring, 'quartz', inner=ring - 0.9)
for a in range(0, 360, 45):
    boss.line((27 + 4 * math.cos(math.radians(a)), 2, 27 + 4 * math.sin(math.radians(a))), (27 + 25 * math.cos(math.radians(a)), 2, 27 + 25 * math.sin(math.radians(a))), 'white')
boss.disc(27, 2, 27, 3.4, 'gold').disc(27, 2, 27, 1.4, 'sea')
boss.swap('step', 'air', 0.03, seed=3)
boss.disc(27, 1, 27, 15, ['back', 'back', 'dust'], inner=0)
boss.disc(27, 0, 27, 6, ['back', 'dust'])
for i in range(0, 360, 7):
    ex, ez = 27 + 26 * math.cos(math.radians(i)), 27 + 26 * math.sin(math.radians(i))
    if (i * 31) % 9 < 4:
        boss.set(ex, 2, ez, 'air')
for i in range(12):
    a = math.radians(i * 30 + 15)
    x, z = 27 + 23.4 * math.cos(a), 27 + 23.4 * math.sin(a)
    lamp(boss, round(x), 3, round(z), lit=(i % 3 != 2))
for a in (45, 135, 225, 315):
    x, z = 27 + 14 * math.cos(math.radians(a)), 27 + 14 * math.sin(math.radians(a))
    boss.fill(round(x), 14, round(z), round(x), 22, round(z), 'chain').set(round(x), 13, round(z), 'hang')
for fx, fy, fz in ((4, 4, 4), (50, 3, 4), (4, 6, 50), (50, 5, 50), (27, 4, 2)):
    boss.disc(fx, fy, fz, 2.4, 'step').disc(fx, fy - 1, fz, 1.2, 'step').set(fx, fy + 1, fz, 'rod')
# The gate: a plinth of the same grey rock the floors are made of, an arch of quartz and a ring of small lamps round the foot.
boss.disc(27, 2, 46, 4.6, ['back', 'dust', 'back']).disc(27, 3, 46, 3.4, ['quartz', 'quartz', 'white']).disc(27, 3, 46, 2.0, 'black')
boss.fill(24, 4, 46, 24, 10, 46, 'qpil').fill(30, 4, 46, 30, 10, 46, 'qpil').fill(24, 11, 46, 30, 11, 46, 'chisel')
boss.fill(25, 12, 46, 29, 12, 46, 'quartz').set(27, 13, 46, 'sea').set(24, 12, 46, 'sea').set(30, 12, 46, 'sea')
boss.arc(27, 10, 46, 3.0, 0, 180, 'gold', axis='z', thick=0.3)
for a in range(0, 360, 60):
    boss.set(27 + 4.2 * math.cos(math.radians(a)), 3, 46 + 4.2 * math.sin(math.radians(a)), 'rod')
boss.loot(22, 3, 41, 'north').loot(32, 3, 41, 'north')
boss.stand(34, 3, 40, yaw=270, look='gleamhold')
boss.note(27, 3, 41, 'The Wide Floor', 'There is one floor here wide enough for everybody. I made it with what light I had left. It is thin. Walk softly.',
          'Whatever collects the pieces comes here to sort them. I have left it a cup.', facing='north')
boss.note(30, 3, 43, 'The Gate', 'The way down is at the south end under the arch. I lit it last. I did not go through. Somebody has to keep the lamps.', facing='north')
boss.lair((27, 3, 27), (27, 3, 46))
