"""Copy 6, Dry Sea: salt white and bone under a white sky that does not move, with old brass, hull rust and the last of the blue."""

from copykit import *  # noqa: F401,F403

c = Copy('6')
c.world(sky=0xF4F2EA, fog=0xEEE8DA, clouds=0xFFFFFF, cloud_height=320, sun_at=12, daylight=1.0, sunlight=0xFFFFF4, light=0x121212, fog_end=280,
        mood='minecraft:ambient.underwater.loop.additions.rare')
c.biome('drysea_shelves', grass=0xB8B078, foliage=0xA8A070, water=0x8AA8B8)
c.biome('drysea_reef', grass=0x9A9A80, foliage=0x8A8A70, water=0x6A8A9A, fog=0xE4DED0)
c.biome('drysea_saltpan', grass=0xC8C0A0, foliage=0xB8B090, water=0x9AB8C8, sky=0xFFFFFF, fog=0xFFFFFA, particle='mycelium', chance=0.004)

c.ground('brine_crust', 'crackle', 0xEEEAE0, accent=0xC4BCAC)
c.ground('seabed_silt', 'sand', 0x8A8A84, accent=0x6A6A66)
c.ground('bleached_reef', 'bubbles', 0xE8E0D0, accent=0xC0B098)
c.ore('brinestone', 0xF0ECE2, 'clump', 'crust', 'cube', host='seabed_silt')
c.ore('hullrust', 0xA8542A, 'ring', 'lump', 'plate')
c.ore('pearlslate', 0xDCD2EC, 'bead', 'beads', 'bead')
c.ore('deepblue', 0x2A62C8, 'drop', 'shards', 'gem', host='deepslate')
c.icon('tideless_earbone', 0xE8E0CC, ['', '.....2222', '...221111222', '..2111111112', '.21112222112', '.2112kkkk213', '.212k....k23', '.212k....k23', '.2112kkk2233',
                                      '..21122223333', '..222111123334', '...233333334', '....3444443', '......444'], k=0x6A5E4A)
c.food('dried_fish', 'skewer', 0xB89A6A, a=0xD8C090, b=0x8A6A3A, c=0x5A4A3A)
c.food('bottled_sea', 'jar', 0x3A7AC8, a=0x8AC0E8, b=0xE8F4FF)

brass = c.mat('c6_brass', 'metal', 0xC89A4A)
canvas = c.mat('c6_canvas', 'cloth', 0x8A7E60)
rust = c.mat('c6_hullrust', 'metal', 0xA8542A)
pearl = c.mat('c6_pearl', 'crystal', 0xE0D8F0)
blue = c.mat('c6_deepblue', 'energy', 0x2A6AD8)
bone = c.mat('c6_bone', 'clay', 0xE8E0CC)
salt = c.mat('c6_salt', 'crystal', 0xF4F0E8)
rope = c.mat('c6_rope', 'wrap', 0xB8A070)


# Gear. What a ship carries, kept by people who never got to use it on water.

@model('tideless_harpoon', grip=(8, 6), motion='polearm')
def tideless_harpoon(m):
    m.box(7.2, -12, 7.2, 8.8, 22, 8.8, 'wood_dark_oak')
    for y in range(-4, 6, 2):
        m.box(6.9, y, 6.9, 9.1, y + 1, 9.1, rope)
    m.ring(8, -12.4, 1.8, 0.8, 0.8, brass)
    m.box(6.8, 21, 6.8, 9.2, 23.4, 9.2, brass)
    # A long head with two barbs turned back, for something that will not want to come.
    m.spike(8, 23.4, 8, 31.8, 3.2, rust)
    m.spike(8.6, 25.6, 12.4, 22.4, 1.6, rust)
    m.spike(7.4, 25.6, 3.6, 22.4, 1.6, rust)
    m.box(7.5, 26, 7.3, 8.5, 29, 8.7, salt)
    m.ribbon([(8.8, 21), (12, 16), (11, 9), (13.6, 2)], 0.7, 0.7, 0.7, rope)
    m.box(7.3, 21.8, 8.9, 8.7, 22.6, 9.4, blue, glow=True)


@model('last_watch_cutlass', grip=(8, 1), motion='greatsword')
def cutlass(m):
    haft(m, -4, 4, 2.0, 'leather_dark', brass, [(-3, -2), (1, 2)])
    # A basket of brass round the hand, and a short heavy blade with a curve to it.
    m.arc(8, 1, 4.6, 180, 360, 0.9, 1.0, brass)
    m.box(3.2, 3.6, 7, 12.8, 5, 9, brass)
    m.ribbon([(8, 5), (7.4, 12), (6.9, 18), (7.8, 23), (10.4, 27.6)], 3.6, 1.6, 1.0, rust, edge=salt, edge_width=0.8)
    m.box(7.4, 6, 7.6, 8.6, 14, 8.4, 'steel')
    m.box(7.4, -4.6, 7.4, 8.6, -3.4, 8.6, pearl, glow=True)


@model('sounding_lead', grip=(8, 0), motion='hammer')
def sounding_lead(m):
    haft(m, -8, 14, 1.8, rope, brass, [(-6, -5), (4, 5), (10, 11)])
    # The lead: a long weight with a cup in its foot for the tallow that brings up the bottom.
    m.cone(8, 14, 16, 3.2, 4.6, 'dark_iron', steps=2)
    m.box(3.4, 16, 3.4, 12.6, 26, 12.6, 'dark_iron')
    m.cone(8, 26, 29, 4.6, 2.0, 'dark_iron', steps=3)
    m.ring(8, 29.6, 1.4, 0.6, 0.6, brass)
    for y in (18, 21, 24):
        m.box(3.1, y, 3.1, 12.9, y + 0.7, 12.9, 'cloth_white' if y != 21 else 'cloth_red')
    m.box(5.6, 15.4, 5.6, 10.4, 16.2, 10.4, blue, glow=True)


bow('salted_bow', bone, rope, rust, accent=pearl, glow=blue, length=34, style='curved', string='white_wool')


@model('ghost_tide_staff', grip=(8, 2), motion='staff')
def ghost_tide_staff(m):
    haft(m, -8, 18, 1.7, 'wood_birch', rope, [(-7, -6), (8, 9)])
    # A glass float in a net, with the last of the blue still inside it.
    m.crystal(8, 18, 27.6, 4.2, 'glass_blue', facets=8)
    m.crystal(8, 20, 25.6, 2.2, blue, facets=8, glow=True)
    m.ring(8, 22.8, 4.4, 0.5, 4.4, rope, segs=10)
    m.box(7.6, 17, 3.6, 8.4, 28, 4.2, rope)
    m.box(7.6, 17, 11.8, 8.4, 28, 12.4, rope)
    m.box(7.2, 27.6, 7.2, 8.8, 29.2, 8.8, brass)
    m.spike(8, -8, 8, -12, 1.8, bone)


pickaxe('brine_pick', rust, 'wood_dark_oak', brass, accent=salt, length=22, style='curved')
toolaxe('hull_axe', rust, 'wood_dark_oak', rope, accent=brass, length=21, style='felling')
shovel('silt_scoop', brass, 'wood_birch', rust, length=24, style='scoop')
hoe('kelp_rake', rust, 'wood_birch', rope, length=26, style='sickle')
fishing_rod('dry_line', 'wood_bamboo', rope, brass, glow=blue, length=36, style='reel')


@model('deep_weight', kind='block')
def deep_weight(m):
    m.box(3, 1, 4, 13, 6, 12, 'dark_iron')
    m.box(2.6, 5.6, 3.6, 13.4, 6.4, 12.4, brass)
    m.arc(8, 6.4, 3, 0, 180, 1.0, 1.0, brass)
    m.box(6, 2, 3.6, 10, 4.4, 4.2, blue, glow=True)


@model('last_bubble', kind='block')
def last_bubble(m):
    m.cone(8, 1, 9, 4.4, 4.0, 'glass', steps=3)
    m.cone(8, 9, 12, 2.0, 1.4, 'glass', steps=2)
    m.box(6.6, 12, 6.6, 9.4, 14, 9.4, 'wood_oak')
    m.box(6.4, 4, 6.4, 9.6, 7.2, 9.6, pearl, glow=True)


@model('listening_shell', kind='block')
def listening_shell(m):
    # A conch lying on its side: a long whorled cone, the lip flared open and the blue inside it.
    m.cone(9, 2, 15, 5.4, 0.6, bone, steps=6, facets=8, lean=68)
    for i, x in enumerate((6.5, 9.5, 12.5)):
        m.rbox(x, 5.2 - i * 0.3, 8, 0.8, 5.6 - i * 1.4, 6.6 - i * 1.6, salt, axis='z', angle=-20)
    m.rbox(3.2, 4.6, 8, 1.4, 6.8, 7.2, pearl, axis='z', angle=-22)
    m.rbox(3.0, 4.6, 8, 0.8, 4.4, 4.6, blue, axis='z', angle=-22, glow=True)


icons('diving_dress', main=canvas, trim=brass, dark='coal', accent=rust, lit=blue, helm='helm', face='open', top='ridge', arms='sleeves', front='core', legs='full', boots='tall')


@armor('diving_dress')
def diving_dress(s):
    """A standard diving dress for a sea that is not there: a round brass helmet with three portholes and a grille, a brass corselet
    bolted at the collar, lead weights on the chest, the air hose down the back and boots soled with lead."""
    s.ramp('brass', ['FFE09A', 'D8A848', 'A07028', '5E400E'], 'GgQq')
    s.ramp('glass', ['7AC8D8', '2A6878', '143844'], 'WwV')
    s.ramp('canvas', ['C8B890', '9A8A64', '6A5E40', '3E3624'], 'CcdD')
    s.ramp('lead', ['8A8E96', '5E626A', '3A3E46'], 'LlN')
    s.dot('B', 0xFFF0C0)
    s.dot('H', 0xE8FFFF)
    h = s.head
    h.shade('brass')
    h.map('f', ['gQqqqqQg', 'QqWWWWqQ', 'qWHwwwWq', 'qWwwwwWq', 'qWwwwVWq', 'QqWWWWqQ', 'gQBqqBQg', 'GgGgGgGg'])
    h.map('r', ['GgggggQq', 'gQqqqQgq', 'gqWHwqgq', 'gqwwVqgq', 'gQqqqQgq', 'GggggggQ', 'gBggBggq', 'GgGgGgGq'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['GgggggQq', 'gggggggq', 'ggQQQQgq', 'ggQLLQgq', 'ggQLLQgq', 'ggQQQQgq', 'gBggggBq', 'GgGgGgGq'])
    h.map('t', ['GGggggQq', 'GggggggQ', 'gggQQggq', 'ggQLLQgq', 'ggQLLQgq', 'gggQQggq', 'QggggggQ', 'qQqqqqQq'])
    s.hat.map('f', ['........', '........', '..q..q..', '..q..q..', '..q..q..', '........', '........', '........'])
    b = s.body
    b.shade('canvas')
    b.map('f', ['GgGGGGgQ', 'gBgggBgq', 'QqgggqQq', 'CcLLLLcd', 'CcLNNLcd', 'CcLLLLcd', 'CccccccD', 'NNNNNNNN', 'CcccdccD', 'CcdccdcD', 'CccdcccD', 'DdDDdDDD'])
    b.map('b', ['GgGGGGgQ', 'gBggggBq', 'QqgLLgqQ', 'CcdLLdcD', 'CcdLlLcD', 'CccLLccD', 'CcdLLdcD', 'NNNNNNNN', 'CccdccdD', 'CcdcccdD', 'CccccdcD', 'DdDdDdDD'])
    b.checker('canvas', 2)
    a = s.arm
    for face in 'frbl':
        a.map(face, ['GgGQ', 'gBgq', 'CccD', 'CcdD', 'CccD', 'CcdD', 'dccD', 'CcdD', 'CccD', 'LlLN', 'NNNN', 'CcdD'])
    a.map('t', ['GGGg', 'GggQ', 'gggQ', 'gQQQ'])
    w = s.waist
    w.shade('canvas', rows=(6, 12), faces='rflb')
    for face in 'fb':
        w.map(face, ['NNNNNNNN', 'CcccdccD', 'CcdcccdD', 'CccccccD', 'CcdccdcD', 'DdDdDdDd'], y=6)
    w.map('r', ['NNNN', 'CccD', 'CcdD', 'CccD', 'CcdD', 'DdDd'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['CccD', 'CcdD', 'CccD', 'dccD', 'LllN', 'LllN', 'CcdD', 'CccD', 'CcdD', 'dccD', 'CccD', 'DdDd'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['LllN', 'LllN', 'LlNN', 'GgGQ', 'LlLN', 'NNNN'], y=6)
    f.map('f', ['LllN', 'LllN', 'GGgQ', 'GgGQ', 'LlLN', 'NNNN'], y=6)
    f.shade('lead', faces='u')


# The crew of the Patience, and what came down out of the dry with them.

@humanoid('drysea_beached_hand')
def beached_hand(s):
    """A deckhand in a striped jersey gone stiff with salt, a woollen cap and a crust of white over one side of the face."""
    s.ramp('jersey', ['D8D8E0', 'A8AAB8', '6A6E80'], 'JjK')
    s.ramp('stripe', ['3A4A78', '24304E'], 'Ss')
    s.ramp('skin', ['B8A890', '8A7A64', '5A4E40'], 'Hhk')
    s.cover('jersey')
    for y in (1, 3, 5, 7, 9):
        s.body.rect('f', 0, y, 8, y + 1, 'S').rect('b', 0, y, 8, y + 1, 's')
    s.arm.tile(['JJJJ', 'SSSS'], faces='rflb')
    s.leg.shade('stripe', tone=1)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 2, 6, 6, 7, 'k').rect('f', 4, 0, 8, 8, 'J').rect('f', 5, 3, 7, 4, 'K')
    k = s.kit
    k.at(0, 8.6, 0, 9.2, 2.4, 9.2, '6A2A2A')
    k.at(0, 10.2, 0, 5, 1.2, 5, '8A3A3A')
    k.at(2.4, 4, 4.4, 4, 6, 1.2, 'F0ECE2')
    k.at(3.2, 1.4, 3.6, 3, 2, 2, 'E0DCD0')


@humanoid('drysea_shellback')
def shellback(s):
    """Something living in a dented diving helmet the way a crab lives in a shell. One porthole is lit from inside."""
    s.ramp('body', ['C8B8A0', '9A8A70', '6A5E48', '3E3626'], 'BbdD')
    s.ramp('rust', ['D88A50', 'A8542A', '6A3014'], 'Rrx')
    s.cover('body')
    s.body.tile(['Bbdb', 'bdbD'], faces='rflb')
    s.body.rect('f', 0, 0, 8, 2, 'r').rect('b', 0, 0, 8, 2, 'r')
    s.head.shade('rust')
    k = s.kit
    k.at(0, 4.4, 0, 10.4, 10, 10.4, 'C89A4A')
    k.at(0, 10.2, 0, 7, 1.6, 7, 'D8A848')
    k.at(0, 0, 0, 11, 1.4, 11, 'A07028')
    k.at(0, 5, 5.3, 4.4, 4.4, 0.6, '5E400E')
    k.at(0, 5, 5.5, 3.2, 3.2, 0.4, '7AE8F8', glow=True)
    k.at(5.3, 5, 0, 0.6, 3.6, 3.6, '5E400E')
    k.at(5.5, 5, 0, 0.4, 2.4, 2.4, '2A6878')
    k.at(-3, 9.4, 3, 2, 1, 2, 'E8E0D0')


@humanoid('drysea_netman')
def netman(s):
    """The Netman: a fisherman in oilskins with a sou'wester and a net hung over his head and shoulders, still catching."""
    s.ramp('oil', ['F8D858', 'D8A830', '9A7418', '5A420A'], 'OoyY')
    s.ramp('net', ['D8C898', 'A8986A'], 'Nn')
    s.cover('oil')
    s.body.rect('f', 3, 0, 5, 12, 'y').rect('f', 0, 8, 8, 9, 'Y')
    for x in range(0, 8, 2):
        s.body.vline('f', x, 0, 6, 'N').vline('b', x, 0, 7, 'N')
    s.body.rect('f', 0, 2, 8, 3, 'n').rect('f', 0, 5, 8, 6, 'n')
    s.head.shade('oil', tone=2)
    s.head.rect('f', 1, 3, 3, 4, 'Y').rect('f', 5, 3, 7, 4, 'Y')
    k = s.kit
    k.at(0, 8.8, 0.6, 11, 0.8, 12, 'D8A830')
    k.at(0, 10, -0.4, 8.6, 2.4, 8.6, 'F8D858')
    k.at(0, 6, -5.2, 10.4, 6, 0.6, 'D8A830')
    for x in (-4.6, -1.6, 1.6, 4.6):
        k.at(x, 4.6, 5.0, 0.4, 7, 0.4, 'D8C898')
    k.at(0, 7.6, 5.0, 9.6, 0.4, 0.4, 'D8C898')
    k.at(0, 3.0, 5.0, 9.6, 0.4, 0.4, 'D8C898')


# Where it ran aground. A floor is at y 0 and people stand at y 1.

ship = c.build('drysea_wreck', (13, 18, 33), 'the Patience, a Division ship that anchored in forty fathoms one evening and woke on the floor of a dry sea, still upright',
               plank='spruce_planks', dark='dark_oak_planks', keel='stripped_dark_oak_log[axis=z]', prop='stripped_spruce_log[axis=y]', deck='spruce_slab[type=top]', mast='stripped_spruce_log[axis=y]',
               yard='stripped_spruce_log[axis=x]', sail='white_wool', sail2='white_carpet', crust='cc:brine_crust', silt='cc:seabed_silt', reef='cc:bleached_reef', coral='dead_tube_coral_block',
               coral2='dead_brain_coral_block', rail='spruce_fence', pane='glass_pane', lamp='lantern', hang='lantern[hanging=true]', door='spruce_door[facing=south,half=lower]',
               door2='spruce_door[facing=south,half=upper]', crate='barrel[facing=up]', chain='iron_chain[axis=y]', anchor='anvil[facing=north]', rope='brown_wool', bell='bell[attachment=floor,facing=north]',
               table='spruce_slab[type=bottom]', wheel='spruce_trapdoor[facing=south,half=top,open=true]')
ship.fill(0, 0, 0, 12, 0, 32, ['crust', 'crust', 'silt'])
# The hull: a round section that narrows to the bow and stern, planked, with a keel down the middle.
for z in range(1, 32):
    t = (z - 1) / 30
    half = 5.2 * math.sin(math.pi * min(1, t * 1.15)) ** 0.6
    for y in range(1, 9):
        w = half * ((y / 8) ** 0.45)
        for x in range(0, 13):
            d = abs(x - 6)
            if w - 1 <= d <= w + 0.3 and half > 0.6:
                ship.set(x, y, z, 'dark' if y < 3 else 'plank')
    if half > 1.4:
        ship.fill(6 - int(half) + 1, 8, z, 6 + int(half) - 1, 8, z, 'deck')
    ship.set(6, 1, z, 'keel')
ship.fill(4, 1, 6, 8, 2, 26, 'air').fill(6, 1, 1, 6, 1, 31, 'keel')
for z in range(4, 29, 6):
    ship.line((1, 1, z - 1), (3, 5, z), 'prop').line((11, 1, z - 1), (9, 5, z), 'prop')
ship.litter(0, 0, 12, 32, 'coral', 0.04, y=1).swap('dark', 'reef', 0.12).swap('dark', 'coral2', 0.05)
# The stern cabin, raised over the deck, with the captain's table.
ship.walls(3, 9, 24, 9, 12, 29, 'plank').fill(3, 13, 23, 9, 13, 30, 'deck').fill(4, 9, 25, 8, 11, 28, 'air')
ship.set(6, 9, 24, 'door').set(6, 10, 24, 'door2').fill(3, 10, 26, 3, 11, 27, 'pane').fill(9, 10, 26, 9, 11, 27, 'pane').fill(5, 10, 29, 7, 11, 29, 'pane')
ship.set(6, 9, 27, 'table').set(7, 9, 27, 'table').set(6, 11, 26, 'hang').set(6, 14, 27, 'wheel')
# The main mast broken off, the fore mast down across the deck with its sail.
ship.fill(6, 9, 14, 6, 17, 14, 'mast').fill(3, 15, 14, 9, 15, 14, 'yard').fill(3, 12, 14, 3, 14, 14, 'sail').fill(9, 11, 14, 9, 14, 14, 'sail')
ship.line((6, 9, 6), (11, 13, 11), 'mast').fill(7, 10, 7, 10, 10, 10, 'sail2')
for z in range(3, 23):
    ship.set(1 if z % 2 else 11, 9, z, 'rail')
ship.set(6, 9, 4, 'bell').fill(9, 9, 18, 10, 9, 20, 'crate')
# The anchor, lying on the salt beside the ship it was meant to hold.
ship.fill(12, 1, 4, 12, 6, 4, 'chain').set(12, 1, 3, 'anchor').line((12, 6, 4), (10, 8, 5), 'rope')
ship.loot(4, 9, 28, 'east').loot(8, 9, 28, 'west').loot(5, 1, 16, 'north', kind='barrel')
ship.note(7, 9, 26, 'Log of the Patience', 'Anchored at dusk. Forty fathoms. Calm.', 'Morning. The anchor is lying on the ground beside us.\n\nSo are we.',
          'Third day. Mate walked to where the sea should be. Two days out and back. He says it goes on down.', 'We are keeping watches. Somebody should see it come back.', facing='south')

lt = c.build('drysea_lighthouse', (17, 27, 17), 'the lighthouse at the old shore; it stands at the edge of the first shelf and lights a sea a hundred blocks down that is not there',
             white='white_terracotta', red='red_terracotta', stone='stone_bricks', crust='cc:brine_crust', sand='sand', glass='glass', light='sea_lantern', rod='lightning_rod', rail='iron_bars',
             floor='spruce_planks', stair='spruce_stairs[facing=east]', roof='deepslate_tile_slab[type=bottom]', wall='white_concrete', door='spruce_door[facing=west,half=lower]',
             door2='spruce_door[facing=west,half=upper]', post='stripped_spruce_log[axis=y]', gauge='black_wool', gauge2='white_wool', lamp='lantern', bed='blue_bed[facing=north,part=foot]',
             bed2='blue_bed[facing=north,part=head]', crate='barrel[facing=up]', copper='waxed_cut_copper', reef='cc:bleached_reef', plank='spruce_planks', slab='spruce_slab[type=bottom]')
lt.fill(0, 0, 0, 16, 0, 16, ['sand', 'crust']).disc(6, 0, 6, 5, 'stone')
for y in range(1, 20):
    lt.tower(6, y, y, 6, 3.6 if y < 8 else 3.2, 'white' if (y // 3) % 2 == 0 else 'red', inside='air')
for y in range(2, 19, 2):
    a = math.radians(y * 40)
    lt.set(6 + 1.6 * math.cos(a), y, 6 + 1.6 * math.sin(a), 'slab')
lt.set(2, 1, 6, 'air').set(2, 2, 6, 'air').set(2, 1, 6, 'door').set(2, 2, 6, 'door2')
lt.disc(6, 20, 6, 4.4, 'stone').tower(6, 21, 21, 6, 4.4, 'rail', inside=None).tower(6, 21, 23, 6, 2.6, 'glass', inside='air').disc(6, 22, 6, 1, 'light').set(6, 21, 6, 'copper')
lt.disc(6, 24, 6, 3.2, 'copper').disc(6, 25, 6, 1.6, 'copper').set(6, 26, 6, 'rod')
# The keeper's cottage against the tower.
lt.walls(10, 1, 3, 15, 4, 9, 'wall').fill(10, 5, 3, 15, 5, 9, 'roof').fill(11, 0, 4, 14, 0, 8, 'floor')
lt.fill(10, 2, 5, 10, 3, 6, 'air').set(13, 1, 8, 'bed2').set(13, 1, 7, 'bed').set(14, 1, 4, 'crate').set(11, 3, 4, 'lamp').fill(15, 2, 5, 15, 3, 6, 'glass')
# The tide gauge, marked in feet down to a bottom it never reached.
lt.fill(3, 1, 13, 3, 14, 13, 'post')
for y in range(1, 15):
    lt.set(4, y, 13, 'gauge' if y % 2 else 'gauge2')
lt.litter(0, 0, 16, 16, 'reef', 0.03)
lt.loot(13, 1, 5, 'west').loot(7, 1, 7, 'north')
lt.note(11, 1, 8, 'Keeper\'s Book', 'Light lit at dusk. Sea calm.', 'Light lit. No ships.', 'Light lit. The sea is out. It is further out than out.',
        'Light lit anyway. Somebody might be coming the long way.', facing='east')

st = c.build('drysea_diving_station', (23, 13, 21), 'a Division diving station: the diver went down at six, found the bottom at half past and came up to say it was dry; the bell is still on its side where they left it',
             raft='spruce_planks', float='barrel[facing=up]', rail='spruce_fence', copper='copper_block', cut='cut_copper', grate='copper_grate', glass='light_blue_stained_glass',
             pump='grindstone[face=floor,facing=east]', wheel='spruce_trapdoor[facing=east,half=bottom,open=true]', hose='black_wool', hose2='black_carpet', lead='polished_blackstone',
             weight='anvil[facing=east]', crust='cc:brine_crust', silt='cc:seabed_silt', reef='cc:bleached_reef', lamp='lantern', post='stripped_spruce_log[axis=y]', beam='stripped_spruce_log[axis=x]',
             chain='iron_chain[axis=y]', ladder='ladder[facing=south]', crate='barrel[facing=north]', table='spruce_slab[type=top]', cloth='white_carpet', canvas='brown_wool', glow='sea_lantern')
st.fill(0, 0, 0, 22, 0, 20, ['crust', 'silt', 'crust'])
# The raft, sitting on its floats on dry ground.
st.fill(2, 1, 2, 12, 1, 14, 'float').fill(2, 2, 2, 12, 2, 14, 'raft').walls(2, 3, 2, 12, 3, 14, 'rail').fill(7, 3, 2, 7, 3, 2, 'air')
st.fill(4, 3, 4, 5, 3, 5, 'pump').set(4, 4, 4, 'wheel').set(5, 3, 7, 'weight').set(5, 3, 8, 'weight').fill(9, 3, 11, 11, 3, 13, 'crate')
st.fill(9, 3, 4, 10, 3, 4, 'table').set(9, 4, 4, 'lamp')
# The gantry the bell hung from, and the line that held it, cut.
st.fill(12, 3, 7, 12, 9, 7, 'post').line((12, 9, 7), (16, 9, 7), 'beam').fill(16, 6, 7, 16, 8, 7, 'chain')
st.fill(13, 2, 9, 13, 2, 9, 'ladder')
# The bell on its side in the salt, ports and all, with a light still on inside.
st.ball(17, 3, 13, 3.4, 'copper', hollow=1)
st.fill(15, 1, 10, 19, 5, 10, 'cut').fill(16, 2, 10, 18, 4, 10, 'air').set(17, 3, 10, 'glow')
st.set(20, 3, 13, 'glass').set(17, 6, 13, 'grate').set(14, 3, 13, 'glass').set(17, 3, 16, 'glass')
st.line((5, 3, 5), (9, 3, 8), 'hose2').line((9, 3, 8), (13, 2, 9), 'hose').line((13, 1, 9), (15, 1, 11), 'hose')
st.litter(0, 0, 22, 20, 'reef', 0.02)
st.stand(8, 3, 6, yaw=180, look='diving_dress').stand(10, 3, 8, yaw=90, look='plate')
st.loot(3, 3, 12, 'east').loot(18, 1, 12, 'north')
st.note(8, 3, 12, 'Diver\'s Card', 'Down at six.\n\nBottom at half past six.', 'Bottom was dry.\n\nNot wet and then dry. Dry.', 'Came up. Told them. They sent me down again to look.', facing='north')

f = c.build('drysea_whale_fall', (57, 26, 55), 'the whale fall: where the Tideless lay down once, under the ribs of the whale that came before it; it rose again, and the way down is in the mouth of the old skull',
            crust='cc:brine_crust', silt='cc:seabed_silt', reef='cc:bleached_reef', bone='bone_block[axis=y]', bonex='bone_block[axis=x]', bonez='bone_block[axis=z]', coral='dead_brain_coral_block',
            coral2='dead_tube_coral_block', coral3='dead_horn_coral_block', fan='dead_fire_coral_fan', glow='sea_lantern', blue='blue_concrete_powder', calcite='calcite', kelp='dried_kelp_block')
f.fill(0, 0, 0, 56, 0, 54, ['crust', 'crust', 'calcite'])
# Where it lay: its shape pressed into the salt, darker.
for x in range(8, 46):
    t = (x - 8) / 38
    half = 7.5 * math.sin(math.pi * min(1, t * 1.1)) ** 0.7 + (3 * (1 - t) if x > 40 else 0)
    f.fill(x, 0, int(27 - half), x, 0, int(27 + half), 'silt')
f.fill(6, 0, 20, 9, 0, 34, 'silt').fill(3, 0, 18, 6, 0, 22, 'blue').fill(3, 0, 32, 6, 0, 36, 'blue')
# The old whale's ribs, a vault over the fall with its spine along one side.
for x in range(6, 47, 5):
    f.arc(x, 0, 27, 22, 18, 162, 'bone', axis='x', thick=0.8)
f.fill(4, 1, 5, 47, 2, 6, 'bonex').fill(4, 1, 48, 47, 2, 49, 'bonex')
for x in range(6, 47, 5):
    f.set(x, 1, 5, 'glow').set(x, 1, 49, 'glow')
# The skull at the far end, with the jaw open and the way down inside it.
f.ball(51, 7, 27, 7, 'bone', hollow=1.5, squash=0.8)
f.fill(46, 1, 22, 56, 6, 32, 'air').fill(46, 0, 22, 56, 0, 32, 'crust')
f.line((46, 1, 21), (56, 1, 21), 'bonex', thick=0.7).line((46, 1, 33), (56, 1, 33), 'bonex', thick=0.7)
f.line((46, 6, 21), (55, 9, 24), 'bone', thick=0.8).line((46, 6, 33), (55, 9, 30), 'bone', thick=0.8)
f.set(52, 9, 22, 'glow').set(52, 9, 32, 'glow')
for x, z, role in ((10, 14, 'coral'), (18, 40, 'coral2'), (30, 12, 'coral3'), (38, 42, 'coral'), (14, 30, 'coral2'), (40, 20, 'coral3')):
    f.fill(x, 1, z, x, 2 + (x + z) % 5, z, role).set(x + 1, 1, z, 'fan')
f.litter(1, 1, 55, 53, 'kelp', 0.015, y=0)
f.loot(48, 1, 24, 'east').loot(48, 1, 30, 'east')
f.note(27, 1, 47, 'Chart Note', 'Whale fall, forty fathoms.\n\nGood fishing round it for a year after.', 'Whale fall, no fathoms.\n\nThe whale is gone. The bones are here. Both of those are true.', facing='north')
f.lair((27, 1, 27), (51, 1, 27))
