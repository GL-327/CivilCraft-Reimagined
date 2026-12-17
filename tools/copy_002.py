"""Copy 2, The Twin: a kept house the size of a world. Cream linen, black cloth, warm brass and mown lawns."""

from copykit import *  # noqa: F401,F403

c = Copy('2')
c.world(sky=0x78A7FF, fog=0xD6E2F2, clouds=0xFFF8EC)

c.ground('mown_turf', 'ribs', 0x6FA544, accent=0x8CC25A)
c.ground('swept_path', 'tile', 0xC9B58C, accent=0x9A8660)
c.ore('twinsilver', 0xC8D0DC, 'bar', 'twins', 'ingot')
c.ore('warmstone', 0xD8794A, 'clump', 'lump', 'cube')
c.ore('halfgold', 0xE2B23C, 'ring', 'curl', 'disc')
c.ore('keepsake', 0xB48AD8, 'eye', 'beads', 'gem')
c.icon('house_bell', 0xD9A441, ['.......33', '......3..3', '......3..3', '.......11', '.....221123', '....21112234', '....21122334', '....21122334', '...2111223344', '...2112223344', '..211122233445', '..222223334445', '..kkkkkkkkkkkk', '......kbbk', '.......bb'], k=0x5A3A18, b=0x7A5424)
c.food('sunday_roast', 'bowl', 0xE8E0D0, a=0x9A5A34, b=0xD8B04A, c=0x6A9A3A)
c.food('cold_tea', 'kettle', 0xDCE4E8, a=0xB07A3A)

silver = c.mat('c2_twinsilver', 'metal', 0xC8D0DC)
warm = c.mat('c2_warmstone', 'clay', 0xC86E44)
half = c.mat('c2_halfgold', 'metal', 0xE2B23C)
keep = c.mat('c2_keepsake', 'crystal', 0xB48AD8)
linen = c.mat('c2_linen', 'satin', 0xF0E8D8)
black = c.mat('c2_black', 'cloth', 0x2A2C36)

# Gear. The household's own things, at the size they would be if they had been drawn from memory.


@model('carver_for_twelve', grip=(8, 1))
def carver(m):
    haft(m, -5, 5, 2.4, black, half, [(-3, -2), (2, 3)])
    m.box(6.2, 5, 6.8, 9.8, 7, 9.2, half)
    m.box(6.8, 7, 7.6, 9.2, 26, 8.4, silver)
    m.box(9.2, 8, 7.7, 10.6, 22, 8.3, silver)
    m.box(10.6, 10, 7.8, 11.2, 18, 8.2, linen)
    m.spike(8, 26, 7.4, 30.5, 2.2, silver, depth=0.7)
    m.box(7.3, 3, 6.6, 8.7, 4.4, 9.4, keep, glow=True)


dagger('letter_knife', silver, black, half, accent=keep, length=13, width=1.8, style='leaf', guard='disc')


@model('iron_doorstop', grip=(8, 0), motion='hammer')
def doorstop(m):
    haft(m, -8, 14, 1.8, 'wood_dark_oak', half, [(-6, -5), (8, 9)])
    m.box(2, 14, 4.5, 14, 17, 11.5, 'dark_iron')
    m.box(3, 17, 5, 13, 21, 11, 'dark_iron')
    m.box(5, 21, 5.5, 11, 24, 10.5, 'dark_iron')
    m.box(1.4, 13.2, 4, 14.6, 14.2, 12, half)
    m.box(6.6, 18, 4.4, 9.4, 20.4, 11.6, warm, glow=True)
    m.ring(8, 25.6, 1.8, 0.8, 0.8, half)


bow('curtain_rail', half, black, 'wood_dark_oak', accent='cloth_red', length=36, style='long', string='white_wool')


@model('bell_pull', grip=(8, 4), motion='staff')
def bell_pull(m):
    haft(m, -8, 20, 1.5, 'wood_dark_oak', half, [(-7, -6), (4, 5), (14, 15)])
    m.arc(11, 20, 3, 60, 180, 1.0, 1.2, half)
    m.cone(12.6, 12, 19, 3.2, 1.4, half, steps=4)
    m.box(11.9, 10.4, 7.3, 13.3, 12, 8.7, warm, glow=True)
    m.box(12.2, 19, 7.6, 13, 22.6, 8.4, 'cloth_red')
    m.box(3.6, 2, 7.6, 4.4, 12, 8.4, 'cloth_red')
    m.box(3, -1, 7, 5, 2, 9, half)


pickaxe('coal_hammer', silver, 'wood_dark_oak', half, accent=warm, length=22, style='straight')
toolaxe('kindling_axe', silver, 'wood_oak', black, accent=half, length=19, style='hatchet')
shovel('ash_shovel', half, 'wood_dark_oak', silver, length=24, style='square')
hoe('border_edger', silver, 'wood_oak', half, length=26, style='sickle')
fishing_rod('pond_rod', 'wood_bamboo', black, half, length=36, style='reel')


@model('spare_key', kind='block')
def spare_key(m):
    m.ring(8, 11.6, 2.8, 1.2, 1.2, half)
    m.box(7.3, 2, 7.4, 8.7, 9.4, 8.6, half)
    m.box(8.7, 2.4, 7.5, 11, 3.6, 8.5, half)
    m.box(8.7, 4.6, 7.5, 10.2, 5.8, 8.5, half)
    m.box(7.4, 10.9, 7.4, 8.6, 12.1, 8.6, keep, glow=True)


@model('kettle_lid', kind='block')
def kettle_lid(m):
    m.cone(8, 4, 7, 5.6, 2, silver, steps=3)
    m.box(3, 3.4, 3, 13, 4.2, 13, half)
    m.cone(8, 7, 9.4, 0.9, 1.5, black, steps=2)


@model('place_setting', kind='block')
def place_setting(m):
    m.box(2, 1, 2, 14, 1.6, 14, linen)
    m.cone(8, 1.6, 2.6, 3.4, 4.4, silver, steps=2)
    m.box(3, 1.6, 4, 3.8, 2.2, 12, half)
    m.box(12.2, 1.6, 4, 13, 2.2, 12, half)
    m.box(6.6, 2.6, 7.6, 9.4, 5.6, 8.2, linen)
    m.box(7.2, 2.7, 9, 8.8, 3.3, 10.4, keep, glow=True)


icons('housekeep', main=black, trim=linen, dark='coal', accent=half, lit=keep, helm='cap', face='open', top='ridge', arms='sleeves', front='sash', legs='full', boots='shoes')


@armor('housekeep')
def housekeep(s):
    """A housekeeper's blacks under a starched apron: a frilled cap, a high collar, a ring of keys at the hip, and shoes that make no noise."""
    s.ramp('black', ['4E5262', '343744', '232531', '15161F'], 'BbnN')
    s.ramp('linen', ['FFFCF2', 'F0E8D8', 'CFC3AC', '9E9078'], 'WwlL')
    s.ramp('gold', ['FFE08A', 'D9A441', '8F6420'], 'GgO')
    s.dot('K', 0xC9A0F0)
    h = s.head
    h.map('t', ['WWWWWWWW', 'WwwwwwwW', 'WwWWWWwW', 'WwWllWwW', 'WwWllWwW', 'WwWWWWwW', 'WwwwwwwW', 'WWWWWWWW'])
    h.map('f', ['WwWwWwWw', 'lWlWlWlW', '........', '........', '........', '........', '........', '........'])
    h.map('r', ['WwWwWwWw', 'lWlWlWlW', 'nnn.....', 'nn......', 'nn......', 'n.......', '........', '........'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['WwWwWwWw', 'lWlWlWlW', 'nbbnnbbn', 'nbnnnnbn', 'nnbnnbnn', '.nnbbnn.', '........', '........'])
    s.hat.map('f', ['.WwWWwW.', 'W.W..W.W'] + ['........'] * 6)
    s.hat.map('r', ['.WwWwWw.', 'W.W.W.W.'] + ['........'] * 6)
    s.hat.copy('r', 'l', flip=True)
    b = s.body
    b.shade('black')
    b.map('f', ['nWWKKWWn', 'bWwWWwWb', 'bnWwwWnb', 'bwWwwWwb', 'bwwwwwwb', 'bwwllwwb', 'GGGGGGGG', 'bwwwwwwb', 'bwWwwWwb', 'bwwwwwwb', 'bwlwwlwb', 'bllllllb'])
    b.map('b', ['nbWWWWbn', 'bWwbbwWb', 'bbWwwWbb', 'bbbWWbbb', 'bbnWWnbb', 'bbnwwnbb', 'GGGWWGGG', 'bbWWWWbb', 'bWwbbwWb', 'bWbbbbWb', 'bnbbbbnb', 'nNnnnnNn'])
    b.notch('f', 'b', [1, 0, 0, 0, 0, 0, 0, 1])
    a = s.arm
    sleeve = ['bBBb', 'BbbB', 'bbbn', 'bbnn', 'bnnb', 'bbbn', 'bbnn', 'bnnn', 'WWWW', 'wllw', 'GwwG', '....']
    for face in 'frbl':
        a.map(face, sleeve)
    a.map('t', ['BBBB', 'BbbB', 'bbbn', 'bnnn'])
    w = s.waist
    w.shade('black', rows=(6, 12), faces='rflb')
    w.map('f', ['GGGGGGGG', 'wwWwwWww', 'wwwwwwww', 'wlwwwwlw', 'wllwwllw', 'llllllll'], y=6)
    w.map('r', ['GGGG', 'bGgb', 'bgOb', 'GbGb', 'gbgb', 'nObn'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['bbBb', 'bbBn', 'bbBn', 'nbBn', 'nbBn', 'nbBn', 'nbBn', 'nnbn', 'nnbn', 'NnbN', '....', '....'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['BbbB', 'bGGb', 'bnnb', 'NNNN'], y=8)
    f.shade('black', faces='u')


# Who keeps it.

@humanoid('twin_guest')
def twin_guest(s):
    """A guest in a striped dressing gown with a sheet pulled over the face and a nightcap on top of that."""
    s.ramp('gown', ['B87A8A', '8A4A5E', '5E2E40', '3A1A28'], 'RrdD')
    s.ramp('sheet', ['FFFDF4', 'E8E0D0', 'BDB29C', '867B68'], 'WwlL')
    s.cover('gown')
    s.body.tile(['Rrrr', 'Rrrr'], faces='rflb')
    s.arm.tile(['Rrrd', 'Rrrd'], faces='rflb')
    s.leg.tile(['Rrrd', 'Rrrd'], faces='rflb')
    s.body.rect('f', 3, 0, 5, 12, 'W').rect('f', 0, 7, 8, 9, 'd')
    s.head.shade('sheet')
    s.foot.shade('sheet', rows=(9, 12))
    k = s.kit
    k.at(0, 4, 0, 9, 9, 9, 'E8E0D0')
    k.at(0, 0, 0, 9.8, 2, 9.8, 'D2C8B4')
    k.at(-1.8, 4.6, 4.6, 1.2, 0.6, 0.4, '6E6454')
    k.at(1.8, 4.6, 4.6, 1.2, 0.6, 0.4, '6E6454')
    k.cone(0, 8.4, 13, -1, 4.6, 1.2, '8A4A5E', steps=4)
    k.at(2.4, 12.6, -1.4, 2, 2, 2, 'FFFDF4')


@humanoid('twin_footman')
def twin_footman(s):
    """A footman in livery: a powdered wig, a green tailcoat with brass buttons and white stockings."""
    s.ramp('coat', ['5E9A78', '3A6E54', '244A3A', '142C24'], 'CcdD')
    s.ramp('white', ['FFFFF6', 'E6E2D4', 'B8B2A0'], 'Wwl')
    s.dot('G', 0xE8B84A)
    s.cover('coat')
    s.body.rect('f', 2, 0, 6, 8, 'W').rect('f', 3, 0, 5, 3, 'w').dots('f', 'G', (1, 3), (1, 5), (1, 7), mirror=True)
    s.arm.trim('W', edges='b', rows=(0, 10))
    s.leg.shade('white', rows=(5, 12))
    s.foot.shade('coat', tone=3, rows=(9, 12))
    s.head.shade('white')
    s.head.rect('f', 1, 3, 3, 5, 'D').rect('f', 5, 3, 7, 5, 'D')
    k = s.kit
    k.at(0, 8, -0.4, 9.6, 2.6, 9.4, 'F2EEE0')
    for x in (-5, 5):
        for y in (6, 4, 2):
            k.at(x, y, 0.6, 1.8, 1.7, 3.4, 'E6E2D4')
    k.at(0, 3, -5.2, 3, 6, 1.6, 'E6E2D4')
    k.at(0, 0, -5.4, 3.6, 1.4, 1.2, '1E2A26')


@humanoid('twin_valet')
def twin_valet(s):
    """The Valet: a long black coat, white gloves, and where the face should be a silver tray held up to look into."""
    s.ramp('coat', ['3E4050', '262834', '171822', '0C0D14'], 'CcdD')
    s.ramp('white', ['FFFFFF', 'E2E6EC', 'A8B0BC'], 'Wwl')
    s.cover('coat')
    s.body.rect('f', 3, 0, 5, 6, 'W').rect('f', 2, 1, 3, 2, 'w').rect('f', 5, 1, 6, 2, 'w')
    s.body.vline('b', 4, 4, 12, 'D')
    s.arm.shade('white', rows=(9, 12))
    k = s.kit
    k.at(0, 4, 0, 8.6, 8.6, 8.6, '171822')
    k.at(0, 4.2, 5, 8.4, 10, 0.7, 'C8D0DC')
    k.at(0, 4.2, 5.4, 6.6, 8.2, 0.3, 'EEF4FA', glow=True)
    k.at(0, 9, 0, 9.4, 1, 9.4, '0C0D14')
    k.at(0, 11.4, 0, 6.6, 4, 6.6, '171822')
    k.at(0, 9.9, 0, 6.9, 0.8, 6.9, '8A2438')


# Where they keep it. A floor is at y 0 and people stand at y 1.

h = c.build('twin_kept_house', (15, 13, 13), 'copy 2 is the server world with nobody in it, and somebody keeps it ready',
            plank='spruce_planks', log='stripped_spruce_log[axis=y]', beam='stripped_spruce_log[axis=x]', wall='white_terracotta', wall2='white_concrete', stone='stone_bricks', path='cc:swept_path',
            pane='glass_pane', lamp='lantern[hanging=true]', carpet='red_carpet', shelf='bookshelf', table='spruce_slab[type=top]', candle='candle[lit=true,candles=3]',
            seat='spruce_stairs[facing=north]', seat2='spruce_stairs[facing=south]', door='spruce_door[facing=north,half=lower]', door2='spruce_door[facing=north,half=upper]',
            bedf='white_bed[facing=west,part=foot]', bedh='white_bed[facing=west,part=head]', pot='flower_pot', plate='white_carpet', smoke='campfire[lit=true]', brick='bricks', ladder='ladder[facing=west]')
h.fill(0, 0, 0, 14, 0, 12, 'path').fill(1, 0, 1, 13, 0, 11, 'plank')
h.walls(1, 1, 1, 13, 4, 11, ['wall', 'wall', 'wall2']).fill(1, 5, 1, 13, 5, 11, 'plank')
for x in (1, 5, 9, 13):
    for z in (1, 11):
        h.fill(x, 1, z, x, 5, z, 'log')
h.fill(1, 1, 1, 13, 1, 1, 'stone').fill(1, 1, 11, 13, 1, 11, 'stone')
h.fill(1, 1, 2, 1, 1, 10, 'stone').fill(13, 1, 2, 13, 1, 10, 'stone')
for x in (3, 7, 11):
    h.fill(x - (x != 7), 2, 11, x + (x != 7), 3, 11, 'pane')
for z in (4, 8):
    h.fill(1, 2, z, 1, 3, z, 'pane').fill(13, 2, z, 13, 3, z, 'pane')
h.fill(3, 2, 1, 4, 3, 1, 'pane').fill(10, 2, 1, 11, 3, 1, 'pane')
h.set(7, 1, 1, 'door').set(7, 2, 1, 'door2')
h.gable(1, 6, 1, 13, 11, 'deepslate_tile_stairs', ridge='stone', end='wall')
# The table, laid for everyone who has not come.
for x in range(4, 10):
    h.set(x, 1, 6, 'table').set(x, 2, 6, 'plate')
    h.set(x, 1, 5, 'seat').set(x, 1, 7, 'seat2')
h.set(5, 2, 6, 'candle').set(8, 2, 6, 'candle')
h.fill(3, 1, 9, 10, 1, 9, 'carpet').fill(12, 1, 2, 12, 3, 3, 'shelf')
h.set(12, 1, 9, 'bedh').set(11, 1, 9, 'bedh').set(12, 1, 9, 'bedf')
h.set(11, 1, 9, 'bedh').set(6, 4, 6, 'lamp').set(3, 4, 9, 'lamp').set(11, 4, 4, 'lamp')
h.fill(2, 1, 5, 2, 1, 7, 'brick').fill(2, 2, 5, 2, 4, 5, 'brick').fill(2, 2, 7, 2, 4, 7, 'brick').set(2, 4, 6, 'brick').set(2, 2, 6, 'smoke').fill(2, 5, 5, 2, 11, 7, 'brick').fill(2, 6, 6, 2, 11, 6, 'air')
h.loot(10, 1, 10, 'north').note(3, 1, 3, 'Menu', 'Sunday.\n\nSoup.\nThe joint.\nPudding.\n\nCovers: twelve.', 'Sunday.\n\nSoup.\nThe joint.\nPudding.\n\nCovers: twelve.\n\nNobody came down again.', facing='south')

p = c.build('twin_fete', (25, 8, 21), 'a garden party laid out in copy 2 for people who exist only in the original',
            turf='cc:mown_turf', path='cc:swept_path', pole='stripped_birch_log[axis=y]', white='white_wool', red='red_wool', table='birch_slab[type=top]', cloth='white_carpet', cake='cake', candle='candle[lit=true,candles=2]',
            lamp='lantern', chain='iron_chain[axis=y]', fence='birch_fence', seat='birch_stairs[facing=north]', seat2='birch_stairs[facing=south]', flower='potted_red_tulip', hay='hay_block', bush='flowering_azalea_leaves[persistent=true]', note='note_block', wood='birch_planks')
p.fill(0, 0, 0, 24, 0, 20, 'turf').fill(11, 0, 0, 13, 0, 20, 'path').fill(0, 0, 9, 24, 0, 11, 'path')
# The marquee, striped.
for x, z in ((2, 2), (9, 2), (2, 7), (9, 7)):
    p.fill(x, 1, z, x, 4, z, 'pole')
for i in range(4):
    for x in range(2 - 1 + i, 10 - i + 1):
        for z in range(1 + i, 9 - i):
            if x in (1 + i, 10 - i) or z in (1 + i, 8 - i) or i == 3:
                p.set(x, 4 + i, z, 'white' if x % 2 else 'red')
for x in range(3, 9):
    p.set(x, 1, 4, 'table').set(x, 2, 4, 'cloth').set(x, 1, 3, 'seat').set(x, 1, 5, 'seat2')
p.set(4, 2, 4, 'cake').set(7, 2, 4, 'candle')
for x0, z0 in ((15, 2), (19, 5), (15, 14), (20, 16), (3, 14), (7, 17)):
    p.set(x0, 1, z0, 'table').set(x0 + 1, 1, z0, 'table').set(x0, 2, z0, 'candle').set(x0 + 1, 2, z0, 'flower')
    p.set(x0, 1, z0 - 1, 'seat').set(x0 + 1, 1, z0 - 1, 'seat').set(x0, 1, z0 + 1, 'seat2').set(x0 + 1, 1, z0 + 1, 'seat2')
# The bandstand, with nobody on it.
p.disc(12, 1, 10, 3.4, 'wood').fill(12, 1, 10, 12, 1, 10, 'note')
for x, z in ((10, 8), (14, 8), (10, 12), (14, 12)):
    p.fill(x, 2, z, x, 4, z, 'fence')
p.disc(12, 5, 10, 3.4, 'white').disc(12, 6, 10, 2, 'red').disc(12, 7, 10, 0.6, 'white').set(12, 4, 10, 'lamp')
for x in range(0, 25, 2):
    for z in (0, 20):
        if not 10 <= x <= 14:
            p.set(x, 1, z, 'bush')
for x in (0, 24):
    for z in range(2, 20, 3):
        p.fill(x, 1, z, x, 2, z, 'fence').set(x, 3, z, 'lamp')
p.loot(8, 1, 7, 'north').note(13, 2, 12, 'Order of the Day', '2 o\'clock\nThe band plays.\n\n3 o\'clock\nThe band plays.\n\n4 o\'clock\nGuests arrive.', 'We have asked them to be patient.\n\nThe guests are coming from the other one.', facing='north')

d = c.build('twin_division_one', (19, 9, 15), 'Division 1 moved into the Twin and took years to notice it was the wrong world; this is the house they counted the differences in',
            cob='cobblestone', mossy='mossy_cobblestone', plank='oak_planks', log='oak_log[axis=y]', dirt='coarse_dirt', tent='green_wool', tent2='green_terracotta', rail='oak_fence', crate='barrel[facing=up]', table='oak_slab[type=top]',
            board='birch_planks', tally='polished_deepslate', chalk='quartz_pillar[axis=y]', lamp='lantern', glass='glass_pane', map='cartography_table', bed='gray_bed[facing=north,part=foot]', bed2='gray_bed[facing=north,part=head]', cob2='cobweb', bars='iron_bars', door='oak_door[facing=south,half=lower]', door2='oak_door[facing=south,half=upper]')
d.fill(0, 0, 0, 18, 0, 14, ['dirt', 'dirt', 'cob'])
d.walls(2, 1, 2, 12, 4, 10, ['cob', 'cob', 'mossy']).fill(3, 0, 3, 11, 0, 9, 'plank')
for x in (2, 7, 12):
    for z in (2, 10):
        d.fill(x, 1, z, x, 4, z, 'log')
d.fill(4, 2, 10, 5, 3, 10, 'glass').fill(9, 2, 10, 10, 3, 10, 'glass').fill(2, 2, 5, 2, 3, 7, 'glass')
d.set(7, 1, 2, 'air').set(7, 2, 2, 'air').set(6, 1, 2, 'door').set(6, 2, 2, 'door2')
d.gable(2, 5, 2, 12, 10, 'spruce_stairs', ridge='board', end='plank')
# The wall they counted on.
for x in range(3, 12):
    for y in range(1, 5):
        d.set(x, y, 9, 'chalk' if (x * 3 + y * 5) % 4 else 'tally')
for x in (3, 5, 9):
    d.set(x, 1, 6, 'bed').set(x, 1, 5, 'bed2')
d.set(11, 1, 5, 'map').set(11, 1, 6, 'crate').set(11, 2, 6, 'crate').set(7, 4, 6, 'lamp').set(10, 1, 3, 'table')
d.fill(14, 1, 3, 17, 1, 8, 'tent2')
for i in range(3):
    d.fill(14, 1 + i, 3 + i, 17, 1 + i, 3 + i, 'tent').fill(14, 1 + i, 8 - i, 17, 1 + i, 8 - i, 'tent')
d.fill(14, 1, 4, 17, 1, 7, 'air').fill(14, 2, 5, 17, 2, 6, 'air')
d.fill(1, 1, 12, 17, 1, 12, 'rail').set(1, 2, 12, 'lamp').set(17, 2, 12, 'lamp').fill(8, 1, 12, 9, 1, 12, 'air')
d.decay(0.05, keep=3).stand(4, 1, 3, yaw=0, look='housekeep').stand(15, 1, 5, yaw=90, look='plate')
d.loot(9, 1, 3, 'south').loot(16, 1, 6, 'west', kind='barrel')
d.note(8, 1, 8, 'Differences', 'DIVISION 1\nDifferences found, year 1.\n\nNone.', 'Year 2.\n\nThe kettle is warm when we come in.', 'Year 4.\n\nAltmann counted the stairs at home from memory. Thirteen. There are thirteen here.\n\nHe says that is what is wrong.', 'Year 6.\n\nWe are not at home.\n\nWe have not been at home for six years. The beds were made the whole time and none of us made them.', facing='north')

m = c.build('twin_manor', (45, 18, 45), 'the Housekeeper\'s hall, at the middle of a world she keeps ready; the way down is under her stairs',
            black='polished_blackstone', white='smooth_quartz', floor='calcite', wall='white_terracotta', stone='stone_bricks', crack='cracked_stone_bricks', dark='dark_oak_planks', log='stripped_dark_oak_log[axis=y]', gold='gold_block', pane='glass_pane',
            chain='iron_chain[axis=y]', lamp='lantern[hanging=true]', candle='candle[lit=true,candles=4]', table='dark_oak_slab[type=top]', seat='dark_oak_stairs[facing=south]', seat2='dark_oak_stairs[facing=north]', cloth='white_carpet', red='red_carpet',
            shelf='bookshelf', path='cc:swept_path', turf='cc:mown_turf', hedge='azalea_leaves[persistent=true]', bell='bell[attachment=ceiling]', step='quartz_stairs[facing=south]', rail='dark_oak_fence', pot='potted_fern', obs='obsidian')
m.fill(0, 0, 0, 44, 0, 44, 'turf').fill(20, 0, 0, 24, 0, 44, 'path')
m.fill(5, 0, 5, 39, 0, 39, 'stone')
for x in range(6, 39):
    for z in range(6, 39):
        m.set(x, 0, z, 'black' if (x // 2 + z // 2) % 2 else 'floor')
m.walls(5, 1, 5, 39, 9, 39, 'wall').fill(5, 1, 5, 39, 2, 5, 'stone').fill(5, 1, 39, 39, 2, 39, 'stone').fill(5, 1, 5, 5, 2, 39, 'stone').fill(39, 1, 5, 39, 2, 39, 'stone')
for i in range(5, 40, 5):
    for j in (5, 39):
        m.fill(i, 1, j, i, 10, j, 'log').fill(j, 1, i, j, 10, i, 'log')
for i in range(7, 38, 5):
    for j in (5, 39):
        m.fill(i, 3, j, i + 1, 7, j, 'pane').fill(j, 3, i, j, 7, i + 1, 'pane')
m.fill(21, 1, 5, 23, 5, 5, 'air').fill(21, 1, 39, 23, 5, 39, 'air').fill(20, 6, 5, 24, 6, 5, 'gold').fill(20, 6, 39, 24, 6, 39, 'gold')
m.walls(5, 10, 5, 39, 10, 39, 'dark')
# The gallery round the hall and the open roof over the middle.
for ring, y in ((0, 8),):
    m.fill(6, y, 6, 38, y, 9, 'dark').fill(6, y, 35, 38, y, 38, 'dark').fill(6, y, 6, 9, y, 38, 'dark').fill(35, y, 6, 38, y, 38, 'dark')
    m.fill(10, y + 1, 10, 34, y + 1, 10, 'rail').fill(10, y + 1, 34, 34, y + 1, 34, 'rail').fill(10, y + 1, 10, 10, y + 1, 34, 'rail').fill(34, y + 1, 10, 34, y + 1, 34, 'rail')
for i in range(6):
    m.walls(5 + i, 11 + i, 5 + i, 39 - i, 11 + i, 39 - i, 'dark' if i % 2 else 'black')
for x, z in ((12, 12), (32, 12), (12, 32), (32, 32)):
    m.fill(x, 1, z, x + 1, 7, z + 1, 'white').fill(x, 8, z, x + 1, 8, z + 1, 'gold').fill(x - 1, 1, z - 1, x + 2, 1, z + 2, 'white')
for x, z in ((16, 10), (28, 10), (16, 34), (28, 34)):
    m.fill(x, 5, z, x, 7, z, 'chain').set(x, 4, z, 'lamp')
# Places laid along both walls.
for z in range(15, 30):
    for x, role in ((8, None), (36, None)):
        m.set(x, 1, z, 'table').set(x, 2, z, 'cloth' if z % 3 else 'candle')
m.fill(7, 1, 36, 12, 4, 37, 'shelf').fill(32, 1, 36, 37, 4, 37, 'shelf')
for i in range(3):
    m.fill(19 + i, 1 + i, 33 + i, 25 - i, 1 + i, 33 + i, 'step')
m.fill(19, 1, 36, 25, 3, 38, 'white').fill(21, 1, 36, 23, 3, 37, 'air')
m.set(22, 7, 8, 'bell').fill(8, 1, 8, 8, 1, 8, 'pot').set(36, 1, 8, 'pot')
for x in (2, 42):
    for z in range(2, 43, 1):
        if z % 9:
            m.fill(x, 1, z, x, 2, z, 'hedge')
m.loot(9, 1, 7, 'south').loot(35, 1, 7, 'south')
m.note(36, 1, 12, 'House Rules', '1. The beds are to be made before they are slept in.', '2. The table is to be laid before they arrive.', '3. They are going to arrive.', facing='west')
m.lair((22, 1, 22), (22, 1, 29))
