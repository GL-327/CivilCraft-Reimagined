"""Copy 3, Left Hand: surveyor's teal, chart paper and brass, with everything on the wrong side."""

from copykit import *  # noqa: F401,F403

c = Copy('3')
c.world(sky=0x9AC4D8, fog=0xC8DEE4, clouds=0xE8F4F8, cloud_height=230, sunlight=0xE8FBFF)

c.ground('counter_slate', 'strata', 0x7C8C94, accent=0x55646E, second=0x9FB0B6)
c.ground('chart_stone', 'grid', 0xE6E0C8, accent=0x8FBFC8)
c.ore('sinistrite', 0x4FB3BE, 'hook', 'shards', 'shard')
c.ore('mirrorlead', 0x9AA6B4, 'cube', 'block', 'plate')
c.ore('widdershin', 0xD08848, 'ring', 'curl', 'coil')
c.ore('backglass', 0xBFEFF6, 'star', 'flakes', 'gem')
c.icon('backwards_compass', 0xC8923C, ['', '.....222222', '...2211111223', '..21ppppppp223', '..1ppppppppp23', '.21pppprpppp33', '.21ppprpppppp3', '.21pprrrpppp34', '.22ppppkppppp4', '.22pppppkppp34', '..2pppppppp34', '..33pppppp344', '...333333444', '.....44444'], p=0xF2ECD6, r=0xC83C34, k=0x2A4C58)
c.food('pudding_first', 'cake', 0xF0DCB0, a=0xC83C5A, b=0x8A5A34)
c.food('yesterday_soup', 'bowl', 0x5FA8B4, a=0xE08A3C, b=0xF2C060, c=0x6A9A3A)

teal = c.mat('c3_sinistrite', 'crystal', 0x4FB3BE)
lead = c.mat('c3_mirrorlead', 'metal', 0xA4B0BE)
cop = c.mat('c3_widdershin', 'metal', 0xD08848)
glass = c.mat('c3_backglass', 'ice', 0xBFEFF6)
coat = c.mat('c3_coat', 'cloth', 0x356270)
chart = c.mat('c3_chart', 'satin', 0xE6E0C8)


@model('the_other_sabre', grip=(8, 1), motion='greatsword')
def sabre(m):
    haft(m, -4, 4, 2, coat, cop, [(-2, -1), (1, 2)])
    m.arc(5.4, 2, 3.6, 90, 270, 0.9, 1, cop)
    m.box(3, 4.6, 6.8, 11, 5.8, 9.2, cop)
    # The blade bends back over the hand instead of away from it.
    m.ribbon([(8, 5.5), (8.6, 12), (7.6, 19), (4.6, 25), (0.8, 29)], 3.2, 1.0, 0.9, lead, edge=teal, edge_width=0.8)
    m.box(7.3, 2, 6.7, 8.7, 3.4, 9.3, glass, glow=True)


@model('widdershins_axe', grip=(8, 0), motion='axe')
def widdershins(m):
    haft(m, -8, 22, 1.7, 'wood_birch', coat, [(-7, -5), (0, 1), (14, 15)], cap=cop)
    m.ribbon([(8, 22), (3, 25), (-2, 22), (-3.4, 16), (0, 12)], 4.4, 1.2, 1.4, lead, edge=teal, edge_width=0.9)
    m.ribbon([(8, 19), (12, 20.4), (14, 18), (13, 15)], 2.4, 0.8, 1.2, cop)
    m.box(6.6, 17.6, 6.4, 9.4, 23.4, 9.6, cop)


@model('backsight', grip=(8, 6), motion='polearm')
def backsight(m):
    m.box(7.3, -12, 7.3, 8.7, 28, 8.7, chart)
    for y in range(-11, 27, 4):
        m.box(7.1, y, 7.1, 8.9, y + 1, 8.9, 'cloth_red' if y % 8 else coat)
    m.crystal(8, 26.4, 31, 1.6, teal, tip=0.5)
    m.crystal(8, -15, -10.6, 1.6, teal, tip=0.5)
    m.ring(8, 20, 2.6, 0.7, 0.8, cop)
    m.box(7.5, 19.5, 7.2, 8.5, 20.5, 8.8, glass, glow=True)


bow('return_bow', 'wood_birch', coat, cop, accent=teal, glow=glass, length=34, style='recurve', string='light_blue_wool')


@model('looking_glass_rod', grip=(8, 2), motion='staff')
def looking_glass(m):
    haft(m, -8, 15, 1.5, 'wood_dark_oak', cop, [(-7, -6), (2, 3), (12, 13)])
    m.ring(8, 22, 5.4, 1.4, 1.6, cop, segs=14)
    m.box(4.4, 18.4, 7.5, 11.6, 25.6, 8.5, glass, glow=True)
    m.spike(8, 27.6, 8, 31, 1.6, cop)
    m.spike(2.4, 22, -0.4, 22, 1.4, cop)


pickaxe('left_pick', lead, 'wood_birch', cop, accent=teal, length=23, style='curved')
toolaxe('wrong_felling_axe', lead, 'wood_birch', coat, accent=cop, length=22, style='broad')
shovel('backfill_spade', cop, 'wood_birch', lead, length=25, style='scoop')
hoe('reverse_drill', teal, 'wood_birch', cop, length=25, style='scythe')
fishing_rod('upstream_rod', 'wood_birch', coat, cop, glow=glass, length=36, style='plain')


@model('plumb_twist', kind='block')
def plumb_twist(m):
    m.cone(8, 1, 6.5, 2.6, 0.3, cop, steps=5)
    m.box(7.7, 6, 7.7, 8.3, 13.6, 8.3, chart)
    m.ring(8, 14, 1.2, 0.5, 0.6, lead)


@model('second_north', kind='block')
def second_north(m):
    m.box(2.4, 2, 2.4, 13.6, 3.4, 13.6, cop)
    m.box(3.6, 3.4, 3.6, 12.4, 4, 12.4, chart)
    m.box(7.5, 4, 4, 8.5, 4.6, 8, 'cloth_red')
    m.box(7.5, 4, 8, 8.5, 4.6, 12, coat)
    m.box(4, 4, 7.5, 8, 4.5, 8.5, 'cloth_red')
    m.box(7.2, 4, 7.2, 8.8, 5.4, 8.8, glass, glow=True)


@model('undo', kind='block')
def undo(m):
    m.box(3, 1, 4.4, 13, 3, 11.6, lead)
    m.box(4, 3, 5.4, 12, 3.8, 10.6, coat)
    m.bar(8, 3.8, 5.2, 9.6, 1.4, 1.4, cop)
    m.box(3.9, 8.8, 6.9, 6.4, 11.2, 9.1, glass, glow=True)


icons('contrary', main=coat, trim=chart, dark='coal', accent=cop, lit=glass, helm='hood', face='open', top='lamp', arms='straps', front='buttons', legs='wraps', boots='tall')


@armor('contrary')
def contrary(s):
    """A surveyor's coat cut back to front: buttoned down the wrong side, one great brass-edged plate over a single shoulder and a
    folded chart pinned across the back. The hood has a sighting glass over one eye only."""
    s.ramp('coat', ['5E98A8', '3A6C7C', '244854', '142C36'], 'CcdD')
    s.ramp('paper', ['FBF6E2', 'E6DFC4', 'BFB592'], 'Ppq')
    s.ramp('brass', ['FFD488', 'D08848', '8A5224'], 'GgO')
    s.dot('R', 0xC83C34)
    s.dot('Y', 0xD8FBFF)
    h = s.head
    h.shade('coat')
    h.map('f', ['CCccccdd', 'CcdddddD', 'cGGGd..d', 'gGYGg..D', 'gGYYg..D', 'cgGg...D', 'cd.....D', 'cdd...dD'])
    h.map('r', ['CCcccccd', 'Cccccccd', 'cccccddd', 'ccccddD.', 'cccddD..', 'cccddD..', 'ccdddD..', 'cddddDD.'])
    h.map('l', ['dccccccC', 'dGGGGccC', 'GgggggcC', 'gOOOOgdc', '..OOgddc', '...ddddc', '..Ddddcc', '.DDddddc'])
    h.map('t', ['CCCcccdd', 'CCcccddd', 'CcccGddd', 'ccccGddd', 'cccGdddd', 'ccGddddD', 'ccddddDD', 'cddddDDD'])
    s.hat.map('f', ['........', '.GGG....', 'G...G...', 'G...G...', 'G...G...', '.GGG....', '........', '........'])
    b = s.body
    b.shade('coat')
    # The big plate sits on one shoulder and runs across the chest; the buttons are on the side nobody puts them.
    b.map('f', ['dccPPGGG', 'dcPPGGgg', 'dcPcGggO', 'cGcdgggO', 'ccddcgOd', 'cGcddccd', 'ccddddcd', 'OOOOOORO', 'cGccdddd', 'cccccddd', 'cGccdddD', 'dccdddDD'])
    b.map('b', ['GGGcccdd', 'gGgcPPPd', 'OggPpRpq', 'dOcPRppq', 'dccPppRq', 'dccPpRpq', 'ddcPqqqq', 'OOOOOOOO', 'ddccccdd', 'ddcccddd', 'dccccddD', 'dDddddDD'])
    b.notch('f', 'b', [0, 0, 1, 2, 2, 1, 0, 0])
    b.notch('b', 'b', [0, 1, 1, 0, 0, 1, 1, 0])
    a = s.arm
    for face in 'frb':
        a.map(face, ['GGGG', 'gggg', 'OOOO', 'cccd', 'ccdd', 'cddd', 'PPPP', 'pqpq', 'ccdd', 'cddD', 'GggO', 'dDDD'])
    a.map('l', ['gggg', 'OOOO', 'dddd', 'cddd', 'cddd', 'dddD', 'pppp', 'qqqq', 'dddD', 'ddDD', 'gOOO', 'DDDD'])
    a.map('t', ['GGGG', 'GggG', 'gggO', 'gOOO'])
    w = s.waist
    w.shade('coat', rows=(6, 12), faces='rflb')
    w.map('f', ['OOOOOOGO', 'ccccdddd', 'ccPPdddd', 'ccPpdddD', 'cccddddD', 'ccdddDDD'], y=6)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['cccd', 'ccdd', 'ccdd', 'GccO', 'ccdd', 'cddd', 'PPPP', 'cddd', 'pppp', 'cddd', 'PqPq', 'dddD'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['GGGG', 'DdCD', 'DddD', 'DddD', 'GddO', 'DDDD'], y=6)
    f.shade('coat', faces='u')


@humanoid('left_hander')
def left_hander(s):
    """A map crew hand whose face has been put on the side of the head, so it looks at you when it is looking away."""
    s.ramp('vest', ['F0B45A', 'C88430', '8A561A', '54320E'], 'VvxX')
    s.ramp('shirt', ['8FBFC8', '5F909A', '3C626C', '203A42'], 'SstT')
    s.ramp('skin', ['D8C0A8', 'B89A80', '866A54'], 'Hhk')
    s.cover('shirt')
    s.body.shade('vest', rows=(0, 9))
    s.body.rect('f', 1, 2, 7, 4, 'V').rect('b', 1, 2, 7, 4, 'V').vline('f', 2, 0, 9, 'X')
    s.leg.shade('shirt', tone=2)
    s.head.shade('skin')
    for x in (1, 5):
        s.head.rect('r', x, 3, x + 2, 5, 'T')
    s.head.rect('r', 2, 6, 6, 7, 'k')
    k = s.kit
    k.at(0, 8.8, 0, 9.4, 2, 9.4, 'E8C060')
    k.at(5.2, 8.1, 0, 3, 0.7, 8, 'C88430')
    k.at(5, 9, 0, 1, 2, 2.4, 'F4FBFF', glow=True)


@humanoid('left_backwalker')
def left_backwalker(s):
    """It wears its coat, pack and hood the wrong way round, so from in front all you see is its back."""
    s.ramp('coat', ['7FA0A8', '557680', '365058', '1C3036'], 'CcdD')
    s.ramp('pack', ['C8B080', '9A8050', '665230'], 'Ppq')
    s.cover('coat')
    s.body.rect('f', 1, 1, 7, 9, 'p').rect('f', 1, 1, 7, 2, 'P').rect('f', 2, 5, 6, 8, 'q').vline('f', 0, 0, 10, 'q').vline('f', 7, 0, 10, 'q')
    s.head.shade('coat')
    k = s.kit
    k.at(0, 4, 0.4, 9.4, 9.2, 9.4, '557680')
    k.at(0, 8.8, 1.4, 7.6, 1.6, 7, '365058')
    k.at(0, 3, 5.6, 7, 7.4, 1.2, '7FA0A8')
    k.at(0, 4.4, -4.6, 5, 4.6, 0.8, '0E1A1E')
    for x in (-1.3, 1.3):
        k.at(x, 4.8, -5.1, 0.9, 0.9, 0.4, 'D8FBFF', glow=True)


r = c.build('left_map_room', (19, 10, 15), 'the survey crew\'s drawing office in the mirrored copy, where every sheet is right and none of them agree',
            canvas='white_wool', canvas2='light_gray_wool', pole='stripped_birch_log[axis=y]', beam='stripped_birch_log[axis=x]', floor='birch_planks', stone='cc:chart_stone', slate='cc:counter_slate', table='birch_slab[type=top]', leg='birch_fence',
            map='light_blue_carpet', paper='white_carpet', carto='cartography_table', crate='barrel[facing=up]', lamp='lantern[hanging=true]', lamp2='lantern', shelf='bookshelf', ink='black_candle', copper='waxed_cut_copper', glass='light_blue_stained_glass', stair='birch_stairs[facing=east]')
r.fill(0, 0, 0, 18, 0, 14, ['stone', 'slate', 'stone']).fill(2, 0, 2, 16, 0, 12, 'floor')
for x in (2, 9, 16):
    for z in (2, 12):
        r.fill(x, 1, z, x, 5, z, 'pole')
r.fill(2, 5, 2, 16, 5, 2, 'beam').fill(2, 5, 12, 16, 5, 12, 'beam')
for i in range(6):
    r.fill(1, 5 + i // 1 * 0 + min(i, 4), 1 + i, 17, 5 + min(i, 4), 1 + i, 'canvas' if i % 2 else 'canvas2')
    r.fill(1, 5 + min(i, 4), 13 - i, 17, 5 + min(i, 4), 13 - i, 'canvas' if i % 2 else 'canvas2')
r.fill(1, 9, 7, 17, 9, 7, 'canvas')
r.fill(2, 1, 3, 2, 4, 5, 'canvas').fill(2, 1, 9, 2, 4, 11, 'canvas').fill(16, 1, 3, 16, 4, 11, 'canvas2').fill(16, 2, 6, 16, 3, 8, 'glass')
r.fill(5, 1, 6, 12, 1, 8, 'table').fill(5, 2, 6, 12, 2, 8, 'paper').fill(6, 2, 7, 10, 2, 7, 'map').set(5, 2, 6, 'ink').set(12, 2, 8, 'ink')
r.set(14, 1, 4, 'carto').set(14, 1, 10, 'carto').fill(4, 1, 11, 7, 3, 11, 'shelf').set(12, 1, 3, 'crate').set(13, 1, 3, 'crate').set(13, 2, 3, 'crate')
r.set(9, 4, 5, 'lamp').set(9, 4, 9, 'lamp').set(1, 1, 1, 'lamp2').set(17, 1, 13, 'lamp2')
# A theodolite out on the step, looking at the tent.
r.set(9, 1, 0, 'leg').set(9, 2, 0, 'copper')
r.loot(13, 1, 11, 'north').loot(4, 1, 3, 'south', kind='barrel').stand(15, 1, 6, yaw=90, look='contrary')
r.note(11, 1, 4, 'Sheet 44', 'Sheet 44 agrees with sheet 43.\n\nSheet 43 agrees with sheet 1.\n\nThe ground agrees with none of them.', 'Pell says to hold sheet 44 up to a mirror.\n\nNobody is to do that again.', facing='south')

t = c.build('left_turned_house', (13, 14, 13), 'a house that came through the mirror upside down, with the fire still lit on what is now its ceiling',
            wall='white_terracotta', log='stripped_spruce_log[axis=y]', floor='spruce_planks', stone='cobblestone', roof='deepslate_tiles', pane='glass_pane', dirt='coarse_dirt', table='spruce_slab[type=bottom]', seat='spruce_stairs[facing=south,half=top]', seat2='spruce_stairs[facing=north,half=top]',
            carpet='cyan_wool', lamp='lantern', brick='bricks', shelf='bookshelf', fire='shroomlight', slate='cc:counter_slate', step='oak_stairs[facing=south,half=top]', grass='grass_block', root='dirt', tuft='hanging_roots', ladder='ladder[facing=west]')
# The roof is in the ground and the garden is on top.
for i in range(5):
    t.fill(1 + (4 - i), i, 1, 11 - (4 - i), i, 11, 'roof').fill(2 + (4 - i), i, 2, 10 - (4 - i), i, 10, 'air')
t.fill(5, 0, 2, 7, 0, 10, 'slate')
t.walls(1, 5, 1, 11, 9, 11, 'wall').fill(2, 5, 2, 10, 9, 10, 'air')
for x in (1, 11):
    for z in (1, 11):
        t.fill(x, 4, z, x, 10, z, 'log')
for z in (4, 8):
    t.fill(1, 6, z, 1, 7, z, 'pane').fill(11, 6, z, 11, 7, z, 'pane')
t.fill(4, 6, 1, 5, 7, 1, 'pane').fill(6, 5, 11, 7, 8, 11, 'air')
t.fill(1, 10, 1, 11, 10, 11, 'floor').fill(0, 11, 0, 12, 11, 12, 'root').fill(0, 12, 0, 12, 12, 12, 'grass')
for x, z in ((2, 3), (9, 5), (5, 11), (11, 9), (3, 8)):
    t.set(x, 13, z, 'air')
# What was on the floor hangs over your head.
t.fill(4, 9, 5, 8, 9, 7, 'carpet').fill(5, 8, 6, 7, 8, 6, 'table').set(5, 8, 5, 'seat').set(7, 8, 7, 'seat2').fill(9, 7, 9, 9, 9, 10, 'shelf')
t.fill(2, 5, 5, 2, 9, 7, 'brick').set(2, 8, 6, 'fire').fill(3, 4, 3, 3, 4, 3, 'slate')
t.set(6, 1, 4, 'lamp').set(6, 1, 9, 'lamp').fill(5, 1, 11, 7, 4, 11, 'air').fill(8, 1, 10, 8, 5, 10, 'ladder').decay(0.04, keep=9)
t.loot(6, 1, 2, 'south').note(5, 1, 8, 'On the Door', 'IF YOU CAN READ THIS\n\nyou are the wrong way up.', facing='south')

o = c.build('left_circle', (23, 6, 23), 'the map crew followed compasses that pointed both ways and walked this ring until they stopped',
            track='packed_mud', slate='cc:counter_slate', chart='cc:chart_stone', grass='grass_block', dirt='coarse_dirt', pack='brown_wool', bed='gray_carpet', fire='campfire[lit=false]', log='stripped_birch_log[axis=x]', post='stripped_birch_log[axis=y]', lamp='lantern', bone='bone_block[axis=x]', copper='waxed_cut_copper', crate='barrel[facing=up]')
o.disc(11, 0, 11, 11, ['grass', 'grass', 'dirt']).disc(11, 0, 11, 9, 'track', inner=7).disc(11, 0, 11, 6, ['grass', 'chart']).disc(11, 0, 11, 2, 'slate')
for a in range(0, 360, 45):
    x, z = 11 + 8 * math.cos(math.radians(a)), 11 + 8 * math.sin(math.radians(a))
    if a % 90:
        o.set(x, 1, z, 'pack')
    else:
        o.set(x, 1, z, 'bed').set(x + 0.8, 1, z + 0.8, 'bed')
o.fill(11, 1, 11, 11, 3, 11, 'post').set(11, 4, 11, 'copper').set(11, 5, 11, 'lamp')
for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
    o.set(11 + dx, 4, 11 + dz, 'log')
o.set(8, 1, 8, 'fire').set(7, 1, 9, 'log').set(9, 1, 7, 'log').set(14, 1, 13, 'crate')
for a, look in ((0, 'plate'), (120, 'contrary'), (240, 'plate')):
    o.stand(int(round(11 + 8 * math.cos(math.radians(a + 20)))), 1, int(round(11 + 8 * math.sin(math.radians(a + 20)))), yaw=a, look=look)
o.loot(13, 1, 14, 'north').note(12, 1, 9, 'Log, last page', 'We passed the fire again.\n\nOrla says it is a different fire.', 'We passed the fire again.\n\nI have put a mark on it.', 'We passed the fire again. It has no mark on it.\n\nWe are going to sit down for a bit.', facing='south')

m = c.build('left_meridian', (47, 14, 47), 'the Meridian, a compass floor big enough to stand a crew on; the needle is the thing that fights, and the way down is behind where south should be',
            slate='cc:counter_slate', chart='cc:chart_stone', dark='polished_blackstone', brass='waxed_cut_copper', brass2='waxed_copper_block', red='red_terracotta', teal='cyan_terracotta', glass='light_blue_stained_glass', post='stripped_dark_oak_log[axis=y]', beam='stripped_dark_oak_log[axis=x]',
            lamp='sea_lantern', white='smooth_quartz', stair='waxed_cut_copper_stairs[facing=south]', tower='polished_diorite', lant='lantern', crate='barrel[facing=up]', grass='grass_block')
m.disc(23, 0, 23, 23, 'slate').disc(23, 0, 23, 20, 'chart').disc(23, 0, 23, 20, 'dark', inner=20).disc(23, 0, 23, 13, 'brass2', inner=13).disc(23, 0, 23, 6, 'dark', inner=6)
# The rose, with its long point to the south because that is where it thinks north is.
for a, length, role in ((90, 18, 'red'), (270, 15, 'teal'), (0, 13, 'teal'), (180, 13, 'teal'), (45, 9, 'brass'), (135, 9, 'brass'), (225, 9, 'brass'), (315, 9, 'brass')):
    for i in range(length * 2):
        r0 = i / 2
        half = max(0.2, 2.6 * (1 - r0 / length)) if a % 90 == 0 else max(0.2, 1.6 * (1 - r0 / length))
        for w in range(-3, 4):
            if abs(w) <= half:
                ang = math.radians(a)
                m.set(23 + math.cos(ang) * r0 - math.sin(ang) * w, 0, 23 + math.sin(ang) * r0 + math.cos(ang) * w, role)
m.disc(23, 0, 23, 1.4, 'lamp')
# Four sighting towers, each with its glass turned to the middle, and a broken ring of brass between them.
for a in range(0, 360, 90):
    x, z = int(round(23 + 20 * math.cos(math.radians(a + 45)))), int(round(23 + 20 * math.sin(math.radians(a + 45))))
    m.fill(x - 1, 0, z - 1, x + 1, 7, z + 1, 'tower').fill(x - 1, 3, z - 1, x + 1, 3, z + 1, 'slate').fill(x - 2, 8, z - 2, x + 2, 8, z + 2, 'brass')
    m.fill(x - 1, 9, z - 1, x + 1, 10, z + 1, 'glass').set(x, 9, z, 'lamp').fill(x - 1, 11, z - 1, x + 1, 11, z + 1, 'brass').set(x, 12, z, 'post').set(x, 13, z, 'lant')
for a in range(0, 360, 3):
    if a % 45 not in (0, 3, 42):
        x, z = 23 + 21.4 * math.cos(math.radians(a)), 23 + 21.4 * math.sin(math.radians(a))
        m.set(x, 1, z, 'brass')
        if a % 9 == 0:
            m.set(x, 2, z, 'lant')
m.fill(17, 1, 41, 29, 1, 45, 'white').fill(18, 2, 43, 28, 2, 45, 'white').fill(19, 1, 40, 27, 1, 40, 'stair')
m.arc(23, 2, 45, 5, 0, 180, 'brass', thick=0.8)
m.loot(19, 2, 42, 'north').loot(27, 2, 42, 'north').note(23, 1, 4, 'Bearing Plate', 'NORTH\n\n(the other one)', facing='north')
m.lair((23, 1, 23), (23, 2, 43))
