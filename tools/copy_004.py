"""Copy 4, Overgrowth: bark brown, sap gold and every green there is, under a light that has come through two crowns."""

from copykit import *  # noqa: F401,F403

c = Copy('4')
c.world(sky=0x9CCB84, fog=0x6E9E58, clouds=0xE4F4D4, cloud_height=262, sunlight=0xE8FFD0, light=0x0C160A, particle='spore_blossom_air', chance=0.002)
c.biome('overgrowth_canopy', grass=0x3E8A2A, foliage=0x2C7420, water=0x3A6A3A, fog=0x3E6A30, fog_end=110, particle='spore_blossom_air', chance=0.012)
c.biome('overgrowth_rootland', grass=0x6A8A34, foliage=0x56782A, water=0x4A6A4A, fog=0x86966A)
c.biome('overgrowth_tangle', grass=0x7CC83A, foliage=0x5EB82E, water=0x3F86C4, sky=0xA8DCF0, fog=0xC0E8B0)

c.ground('twicebark', 'bark', 0x5E4128, accent=0x2E2014, second=0x7A5634)
c.ground('seedloam', 'speckle', 0x5A4030, accent=0xE0C870, second=0x9A7A3A)
c.ground('ringwood', 'swirl', 0xC08A4A, accent=0x8A5226)
c.ore('sapstone', 0xD8A030, 'drop', 'lump', 'drop')
c.ore('rootiron', 0x8A7462, 'vein', 'crust', 'ingot')
c.ore('amberjack', 0xE88A20, 'eye', 'beads', 'gem')
c.ore('thornlight', 0xB8F060, 'shard', 'shards', 'rod', host='deepslate')
c.icon('double_acorn', 0xB07A3A, ['', '.......k', '......kk', '...cccccccccc', '..cdcdcdcdcdcc', '..cccccccccccc', '...2111..2111', '..211112211112', '..211112211112',
                                  '..221123221123', '..222233222233', '...2233..2233', '....33....33', '.....4....4'], k=0x4A3018, c=0x8A6A3A, d=0x6A4E28)
c.food('windfall_pie', 'loaf', 0xD8A060, a=0xC83C2A, b=0x8A5A30)
c.food('sap_tea', 'flask', 0xD8A030, a=0xE8B848, b=0x9A6A20)

bark = c.mat('c4_bark', 'wood', 0x6A4A2C)
heart = c.mat('c4_heartwood', 'wood', 0xC8904A)
sap = c.mat('c4_sapstone', 'crystal', 0xD8A030)
rootiron = c.mat('c4_rootiron', 'metal', 0x8A7462)
amber = c.mat('c4_amberjack', 'crystal', 0xE88A20)
thorn = c.mat('c4_thornlight', 'energy', 0xB8F060)
leaf = c.mat('c4_leaf', 'scales', 0x4E9A34)
moss = c.mat('c4_moss', 'cloth', 0x5A7A30)
sack = c.mat('c4_sack', 'cloth', 0xB09A64)


# Gear. Cut from the trees that would not stay cut, and still growing.

@model('clearing_axe', grip=(8, 0), motion='axe')
def clearing_axe(m):
    haft(m, -8, 22, 1.9, bark, moss, [(-7, -5), (5, 6)], cap=rootiron)
    m.box(6.2, 14, 6.4, 10.2, 24, 9.6, heart)
    m.box(10.2, 15, 7.2, 13, 23, 8.8, rootiron)
    m.box(13, 13.4, 7.3, 16, 24.6, 8.7, rootiron)
    m.box(16, 11.6, 7.4, 18.6, 26.4, 8.6, rootiron)
    m.ribbon([(18.4, 10.6), (20.2, 14.6), (20.8, 19), (20.2, 23.4), (18.4, 27.4)], 1.7, 1.7, 1.1, 'steel')
    m.box(12.6, 18.2, 6.9, 14.6, 19.8, 9.1, heart)
    # A second, smaller bit has grown out of the back of the first.
    m.box(2.6, 17, 7.4, 6.2, 22, 8.6, rootiron)
    m.spike(2.8, 19.5, -1.4, 19.5, 5.4, rootiron, depth=1.0)
    m.spike(9.6, 6, 14, 9.5, 1.6, leaf)
    m.spike(6.4, 0, 2.4, 2.6, 1.4, leaf)
    m.spike(9.6, -4, 12.6, -2, 1.1, leaf)
    m.box(7.2, 18.4, 9.5, 8.8, 20, 10, thorn, glow=True)


@model('grafting_knife', grip=(8, 1), motion='dagger')
def grafting_knife(m):
    haft(m, -4, 5, 2.1, heart, bark, [(-3, -2), (2, 3)])
    m.box(6.2, 5, 6.8, 9.8, 6.4, 9.2, rootiron)
    # A hooked blade for taking cuttings, with a bud come out on its back.
    m.ribbon([(8, 6), (8.6, 11), (8.2, 15), (6.4, 18.6), (3.6, 19.8)], 3.0, 1.4, 1.1, rootiron, edge=sap, edge_width=0.7)
    m.spike(9.4, 10, 12.6, 12.6, 1.3, leaf)
    m.box(7.4, -4.8, 7.4, 8.6, -3.4, 8.6, thorn, glow=True)


@model('sprout_spear', grip=(8, 6), motion='polearm')
def sprout_spear(m):
    m.box(7.2, -12, 7.2, 8.8, 24, 8.8, bark)
    for i, y in enumerate((-8, -1, 6, 13)):
        side = 1 if i % 2 else -1
        m.spike(8 + side * 0.8, y, 8 + side * 4.6, y + 3.4, 1.3, leaf)
    m.ring(8, 22.4, 1.6, 0.9, 0.9, rootiron)
    m.spike(8, 23.4, 8, 31.6, 4.6, rootiron)
    m.spike(8, 25, 4.6, 27.6, 1.6, leaf)
    m.spike(8, 25, 11.4, 27.6, 1.6, leaf)
    m.box(7.6, 24.4, 7.0, 8.4, 29.4, 9.0, sap)
    # The point forked as it grew: a second, smaller point off one side.
    m.spike(8.6, 19, 13.4, 26.6, 2.0, rootiron)
    m.box(7.3, 17.6, 7.3, 8.7, 19, 8.7, thorn, glow=True)
    m.spike(8, -12, 8, -15.6, 1.8, heart)


bow('bramble_bow', bark, moss, rootiron, accent=leaf, glow=thorn, length=34, style='recurve', string='lime_wool')


@model('rootstaff', grip=(8, 2), motion='staff')
def rootstaff(m):
    haft(m, -8, 18, 1.7, bark, moss, [(-7, -6), (6, 7)])
    # Two roots twist up the shaft and close round an amber with a seed in it.
    m.ribbon([(8, 4), (5.6, 9), (6.2, 14), (5.0, 20), (6.4, 25), (8.4, 27)], 1.3, 0.9, 1.2, heart)
    m.ribbon([(8, 6), (10.4, 11), (9.8, 16), (11.0, 21), (9.6, 25.6), (8.0, 27.4)], 1.3, 0.9, 1.2, bark)
    m.crystal(8, 18.6, 25.6, 2.8, amber)
    m.box(7.3, 21.2, 7.3, 8.7, 22.8, 8.7, thorn, glow=True)
    m.spike(8, 27, 5.0, 31.4, 1.8, leaf)
    m.spike(8.4, 27, 11.6, 30.6, 1.6, leaf)
    m.spike(8, -8, 5.4, -12.6, 1.3, bark)
    m.spike(8, -8, 10.6, -11.8, 1.1, bark)


pickaxe('root_pick', rootiron, 'wood_dark_oak', bark, accent=amber, length=22, style='mattock')
toolaxe('sap_hatchet', rootiron, bark, moss, accent=sap, length=20, style='hatchet')
shovel('seed_trowel', rootiron, bark, heart, length=24, style='spade')
hoe('doubling_hoe', rootiron, bark, leaf, length=25, style='hoe')
fishing_rod('vine_rod', bark, leaf, rootiron, glow=thorn, length=36, style='reel')


@model('twin_leaf', kind='block')
def twin_leaf(m):
    m.box(7.6, 1, 3, 8.4, 1.8, 13, bark)
    m.rbox(5.2, 1.8, 7, 4.6, 0.6, 7.4, leaf, axis='y', angle=28)
    m.rbox(10.8, 1.8, 7, 4.6, 0.6, 7.4, leaf, axis='y', angle=-28)
    m.box(7.4, 1.8, 2.4, 8.6, 2.6, 3.6, thorn, glow=True)


@model('spilling_pouch', kind='block')
def spilling_pouch(m):
    m.cone(8, 1, 8, 5, 3, sack, steps=4)
    m.box(5.6, 8, 5.6, 10.4, 9, 10.4, bark)
    m.cone(8, 9, 11, 2.6, 3.4, sack, steps=2)
    m.spike(8, 11, 6, 14.4, 1.2, leaf)
    m.spike(8, 11, 10.6, 13.8, 1.0, leaf)
    for x, z in ((3, 12), (12.6, 4), (13, 12)):
        m.box(x, 1, z, x + 1.2, 1.8, z + 1.2, sap)
    m.box(7.4, 4, 2.9, 8.6, 5.4, 3.4, amber, glow=True)


@model('second_sapling', kind='block')
def second_sapling(m):
    m.box(3, 1, 3, 13, 3, 13, heart)
    m.box(4, 3, 4, 12, 3.6, 12, 'dirt')
    m.box(7.4, 3.6, 7.4, 8.6, 10, 8.6, bark)
    m.box(4.6, 8, 5, 8, 11.2, 9.6, leaf)
    m.box(8, 9.4, 6.4, 11.4, 12.6, 11, leaf)
    m.box(7, 12, 7, 9, 13.4, 9, thorn, glow=True)


icons('second_growth', main=bark, trim=rootiron, dark='coal', accent=leaf, lit=thorn, helm='helm', face='carved', top='horns', arms='pads', front='plate', legs='kilt', boots='boots')


@armor('second_growth')
def second_growth(s):
    """Bark plates over a body that is turning into a tree: a burl on the breast with sap shining in it, a ring of roots for a belt, a
    wreath of living twigs round the helm and a ragged mantle of leaves down the back."""
    s.ramp('bark', ['8A6440', '6A4A2C', '4A321C', '2E1E10'], 'BbnN')
    s.ramp('heart', ['E8B878', 'C8904A', '9A6430'], 'HhO')
    s.ramp('leaf', ['9ED86A', '5EA83A', '3E7A26', '24501A'], 'LlgG')
    s.dot('T', 0xE0FF80)
    s.dot('A', 0xFFB040)
    h = s.head
    h.shade('bark')
    h.map('f', ['BbBbbBbN', 'bnbHHbnN', 'nnnnnnnN', 'bnTnnTnN', 'bnnnnnnN', 'bn....nN', 'bbn..nbN', 'NnNnnNnN'])
    h.map('r', ['BbBbbBbn', 'bbnbbnbN', 'bnbbnbnN', 'bbnbHhnN', 'bnbbhOnN', 'bbnbbnbN', 'bnbbnbnN', 'NnNNnNNN'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['BbBbbBbN', 'bnbbnbnN', 'bbnbbnbN', 'bnbHHbnN', 'bbnhObnN', 'bnbbnbnN', 'bbnbbnbN', 'NnNNNNnN'])
    h.map('t', ['BbbbbbbN', 'bHhhhhOn', 'bhBbbnOn', 'bhbHhnOn', 'bhbhOnOn', 'bhnnnnOn', 'bOOOOOOn', 'NnnnnnnN'])
    # The wreath: twigs and leaves round the brow, thick at the temples.
    s.hat.map('f', ['L.l..l.L', 'LlgLLglL', 'g.G..G.g'] + ['........'] * 5)
    s.hat.map('r', ['LlL.lL.l', 'lgLlgLlL', 'GgGgg.Gg', '.G...G..'] + ['........'] * 4)
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['lL.LlL.L', 'gLlgLlgL', 'GgG.gGgG'] + ['........'] * 5)
    s.hat.map('t', ['LlLlLlLl', 'l......L', 'L......l', 'g......L', 'L......g', 'l......L', 'L......l', 'lLgLlLgL'])
    b = s.body
    b.shade('bark')
    b.map('f', ['LlbbbbLl', 'gBbnbbBg', 'bBnHHnBn', 'bbHhOhbn', 'bbHATObn', 'bnhOOhnN', 'bBnnnnBn', 'OOhOOhOO', 'bBnbbnBn', 'bbnbBnbn', 'bBnbbnbN', 'nNbnnbNN'])
    b.map('b', ['LlLllLlL', 'gLlgLlgL', 'bgbbnGbn', 'bBnbbnBn', 'bBnbbnBn', 'bbnHhnbn', 'bBnhOnBn', 'OOhOOhOO', 'bBnbbnBn', 'bBnbbnBn', 'bbnbbnbN', 'NnNnnNnN'])
    b.notch('f', 'b', [0, 1, 0, 2, 1, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.outline('bark', faces='fb', borders='b')
    a = s.arm
    for face in 'frb':
        a.map(face, ['LlLg', 'lgLG', 'gGgG', 'BbbN', 'bbnN', 'bnnN', 'bbnN', 'HhhO', 'bbnN', 'bnbN', 'bbnN', 'NNNN'])
    a.map('l', ['lLgl', 'gGgG', 'bnnN', 'bnnN', 'nnnN', 'nnnN', 'nnnN', 'hhhO', 'nnnN', 'nnnN', 'nnnN', 'NNNN'])
    a.map('t', ['LlLl', 'lLgL', 'gLlG', 'GgGg'])
    w = s.waist
    w.shade('bark', rows=(6, 12), faces='rflb')
    for face in 'fb':
        w.map(face, ['OOhOOhOO', 'bBnbbBnb', 'bBnbbBnb', 'bBnbbBnb', 'bbnbbnbb', 'nNnNnNnN'], y=6)
        w.notch(face, 'b', [0, 2, 0, 1, 2, 0, 1, 0])
    w.map('r', ['OhhO', 'bBnb', 'bBnb', 'bbnb', 'bnnb', 'nNnN'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['bbnN', 'HbnN', 'bHnN', 'bnHN', 'bnnH', 'bbnN', 'HbnN', 'bHnN', 'bnHN', 'bnnH', 'bbnN', 'NNNN'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['BbbN', 'HhhO', 'bBnN', 'bHhN', 'bnnN', 'NNNN'], y=6)
    f.shade('bark', faces='u')
    # The mantle: a ragged fall of leaves from the shoulders, the bark showing on the inside.
    wings(s, 'leaf', 'bat', lining='bark', edge='bark')
    mask = WING_SHAPES['bat']
    tile = ['LlgL', 'lgLG', 'gLlg', 'GgLl']
    s.wing.map('b', [''.join(tile[(y + x // 4) % 4][x % 4] if mask[y][x] == '#' else '_' for x in range(10)) for y in range(20)])


# Who is still out there.

@humanoid('overgrowth_seedcarrier')
def seedcarrier(s):
    """A store hand in a sacking apron with moss up to the shoulders and seedlings coming out of the top of the head."""
    s.ramp('sack', ['D8C08A', 'B09A64', '806C40', '54462A'], 'SsdD')
    s.ramp('moss', ['9ACC5A', '6A9A3A', '44702A'], 'Mmn')
    s.ramp('skin', ['B8A888', '8A7A60', '5E523E'], 'Hhk')
    s.cover('sack')
    s.body.rect('f', 0, 0, 8, 3, 'm').rect('b', 0, 0, 8, 5, 'm').rect('f', 1, 3, 7, 11, 'S').vline('f', 4, 3, 11, 'd')
    s.arm.shade('moss', rows=(0, 5))
    s.leg.shade('sack', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 0, 0, 8, 2, 'm').rect('f', 2, 6, 6, 7, 'n')
    k = s.kit
    k.spike(-1.4, 8, 0, 6, 1.4, '6A9A3A')
    k.spike(1.8, 8, 0.6, 4.6, 1.2, '6A9A3A')
    k.at(-3.2, 13, 0, 3.4, 0.6, 1.8, '9ACC5A', rot=('z', 28))
    k.at(0.4, 13.4, 0, 3.0, 0.6, 1.6, '9ACC5A', rot=('z', -24))
    k.at(3.6, 11.8, 0.6, 2.6, 0.6, 1.4, '6A9A3A', rot=('z', -30))
    k.at(0, 8.6, 0, 9.2, 1.2, 9.2, '6A9A3A')


@humanoid('overgrowth_twicegrown')
def twicegrown(s):
    """Two saplings grown into one body. The second has a head of its own, smaller, beside the first."""
    s.ramp('wood', ['A88A5A', '7A5E38', '54401E', '342410'], 'WwdD')
    s.ramp('leaf', ['8ED05A', '5EA83A', '3E7A26'], 'Llg')
    s.cover('wood')
    s.body.shade('wood')
    s.body.map('f', ['LlgLLglL', 'WwdWDwgD', 'WwdwDWwd', 'wWdwDwWd', 'WwdwDwWd', 'wwdWDwwd', 'WwdwDWwd', 'wWdwDwWd', 'WwdWDwwd', 'wwdwDWwd', 'WwdwDwWd', 'DdDdDdDd'])
    s.body.copy('f', 'b')
    s.arm.map('f', ['LlgL', 'WwdD', 'wWdD', 'WwdD', 'wwdD', 'WwdD', 'wWdD', 'WwdD', 'wwdD', 'WwdD', 'wWdD', 'DdDd'])
    s.arm.copy('f', 'r').copy('f', 'b').copy('f', 'l')
    s.head.shade('wood')
    s.head.rect('f', 1, 3, 3, 5, 'g').rect('f', 5, 3, 7, 5, 'g').rect('f', 2, 6, 6, 7, 'D')
    k = s.kit
    k.at(5.8, 6.4, 0, 4.6, 4.6, 4.6, '7A5E38')
    k.at(5.8, 6.6, 2.35, 1.0, 1.0, 0.2, '3E7A26', glow=True)
    k.at(7.2, 6.6, 2.35, 0.8, 0.8, 0.2, '3E7A26', glow=True)
    k.at(5.8, 9.4, 0, 5.6, 1.6, 5.6, '5EA83A')
    k.at(0, 9, 0, 9.6, 2.2, 9.6, '5EA83A')
    k.at(-1.4, 10.6, 0.6, 5, 1.6, 5, '8ED05A')


@humanoid('overgrowth_pruner')
def pruner(s):
    """The Pruner: a gardener in an oilskin with a clipped hedge for a hat and a face like a knot in wood."""
    s.ramp('coat', ['6A7A5A', '4A5A3E', '2E3A26', '1A2216'], 'CcdD')
    s.ramp('wood', ['B8905A', '8A6438', '5A3E20'], 'Wwk')
    s.dot('S', 0xC8D0D4)
    s.cover('coat')
    s.body.rect('f', 3, 0, 5, 12, 'd').dots('f', 'S', (2, 3), (2, 6), (5, 3), (5, 6))
    s.body.rect('f', 0, 8, 8, 9, 'k')
    s.leg.shade('coat', tone=2)
    s.head.shade('wood')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 3, 4, 5, 6, 'w').rect('f', 2, 6, 6, 7, 'k')
    k = s.kit
    k.at(0, 8.6, 0, 10.6, 1.0, 10.6, '2E3A26')
    k.at(0, 11.0, 0, 9.6, 4.4, 9.6, '3E7A26')
    k.at(0, 13.5, 0, 7.6, 0.8, 7.6, '5EA83A')
    k.at(0, 14.3, 0, 0.8, 0.8, 0.8, '5A3E20')


# Where they were. A floor is at y 0 and people stand at y 1.

s = c.build('overgrowth_seed_store', (21, 17, 17), 'the seed store that burst: every sack was counted twice coming through, and an oak grew out of the oak seed and out through the roof',
            cob='cobblestone', mossy='mossy_cobblestone', loam='cc:seedloam', plank='spruce_planks', post='stripped_spruce_log[axis=y]', beam='stripped_spruce_log[axis=x]',
            bark='cc:twicebark', heart='cc:ringwood', crown='dark_oak_leaves[persistent=true]', bloom='flowering_azalea_leaves[persistent=true]', moss='moss_carpet',
            sack='brown_wool', sack2='light_gray_wool', hay='hay_block', pot='decorated_pot', shelf='spruce_slab[type=top]', barrel='barrel[facing=up]', lamp='lantern', hang='lantern[hanging=true]',
            pane='glass_pane', vine='cave_vines_plant[berries=true]', door='spruce_door[facing=south,half=lower]', door2='spruce_door[facing=south,half=upper]', root='rooted_dirt', scale='composter', hroot='hanging_roots')
s.fill(0, 0, 0, 20, 0, 16, ['loam', 'loam', 'cob']).fill(2, 0, 2, 18, 0, 14, 'plank')
s.walls(2, 1, 2, 18, 1, 14, ['cob', 'mossy', 'cob'])
s.walls(2, 2, 2, 18, 6, 14, ['plank', 'plank', 'beam'])
for x in (2, 6, 10, 14, 18):
    for z in (2, 14):
        s.fill(x, 1, z, x, 7, z, 'post')
for z in (6, 10):
    s.fill(2, 1, z, 2, 7, z, 'post').fill(18, 1, z, 18, 7, z, 'post')
s.fill(2, 7, 2, 18, 7, 14, 'plank')
s.gable(2, 8, 2, 18, 14, 'spruce_stairs', ridge='beam', end='plank')
for x in (4, 8, 12, 16):
    s.fill(x, 3, 2, x, 4, 2, 'pane')
s.set(10, 1, 2, 'door').set(10, 2, 2, 'door2')
# The racks: sacks to the beams and jars in rows, all of it twice what the book says.
for x in range(3, 18):
    s.set(x, 3, 13, 'shelf').set(x, 5, 13, 'shelf')
    if x % 2:
        s.set(x, 4, 13, 'pot').set(x, 6, 13, 'pot')
for z in range(3, 14):
    s.fill(3, 1, z, 3, 2 + z % 3, z, ['sack', 'sack2', 'hay'])
s.fill(15, 1, 3, 17, 2, 5, ['barrel', 'sack']).set(16, 1, 8, 'scale')
# The oak came up out of the floor, broke the roof and kept going.
s.ball(10, 0, 8, 2.6, 'root', squash=0.5)
for y in range(1, 15):
    s.disc(10, y, 8, 1.6 if y < 11 else 1.0, 'bark')
s.fill(10, 1, 8, 10, 3, 8, 'heart')
s.fill(7, 7, 5, 13, 12, 11, 'air').fill(8, 6, 6, 12, 6, 10, 'air')
s.disc(10, 7, 8, 1.6, 'bark').disc(10, 8, 8, 1.6, 'bark')
for end in ((17, 11, 3), (3, 12, 12), (15, 13, 14), (5, 10, 4)):
    s.line((10, 9, 8), end, 'bark', thick=0.6)
s.ball(10, 15, 8, 4.6, 'crown', squash=0.55).ball(16, 12, 4, 2.4, 'crown').ball(4, 13, 12, 2.6, 'bloom').ball(15, 14, 13, 2.2, 'crown')
for x, z in ((6, 6), (13, 11), (8, 12), (12, 4)):
    s.fill(x, 3, z, x, 5, z, 'vine')
s.line((10, 1, 8), (3, 1, 3), 'bark').line((10, 1, 8), (17, 1, 12), 'bark')
# The east wall went out with the sacks.
s.fill(18, 1, 6, 18, 5, 10, 'air').fill(19, 1, 5, 20, 1, 11, ['loam', 'sack', 'loam', 'sack2']).fill(19, 2, 7, 19, 2, 9, 'loam')
s.litter(4, 4, 17, 12, 'moss', 0.25).set(6, 6, 8, 'hang').set(14, 6, 6, 'hang').set(12, 1, 12, 'lamp')
s.decay(0.05, keep=7, roles=['plank', 'spruce_s', 'spruce_n'])
s.loot(4, 1, 4, 'east').loot(16, 1, 12, 'north', kind='barrel')
s.note(13, 1, 4, 'Stock Book', 'Wheat, forty sacks.\nBarley, forty sacks.\nOak, twelve jars.\n\nChecked. Fenn.', 'Recount.\n\nWheat, eighty sacks.\nBarley, eighty sacks.\nOak, twenty four jars.\n\nNobody has been in.',
       'Recount.\n\nI have stopped counting the oak.\n\nIt is not in the jars now.', facing='south')

k = c.build('overgrowth_cutters_camp', (25, 12, 25), 'the cutting crew\'s last camp; every stump they left has grown back, and the path they cut in ends in a wall of leaves',
            grass='grass_block', path='dirt_path', loam='cc:seedloam', heart='cc:ringwood', bark='cc:twicebark', log='oak_log[axis=y]', logx='stripped_oak_log[axis=x]', logz='stripped_oak_log[axis=z]',
            leaves='oak_leaves[persistent=true]', dark='dark_oak_leaves[persistent=true]', tent='green_wool', tent2='lime_terracotta', canvas='white_wool', fire='campfire[lit=false]', crate='barrel[facing=up]',
            grind='grindstone[face=floor,facing=north]', lamp='lantern', table='oak_slab[type=top]', bed='green_bed[facing=east,part=foot]', bed2='green_bed[facing=east,part=head]', sap='oak_sapling', fern='fern', moss='moss_carpet', chain='iron_chain[axis=y]')
k.disc(12, 0, 12, 12, ['grass', 'grass', 'loam']).fill(11, 0, 0, 13, 0, 12, 'path')
# The ring of stumps, each one a tree again.
for i, a in enumerate(range(0, 360, 36)):
    x, z = round(12 + 9 * math.cos(math.radians(a))), round(12 + 9 * math.sin(math.radians(a)))
    k.set(x, 1, z, 'heart')
    if i % 3 == 0:
        k.fill(x, 2, z, x, 5, z, 'log').ball(x, 6, z, 2, 'leaves')
    elif i % 3 == 1:
        k.set(x, 2, z, 'sap')
    else:
        k.fill(x, 2, z, x, 3, z, 'log').ball(x, 4, z, 1.2, 'leaves')
# Tents, with the hedge coming in at the flaps.
for x0 in (4, 15):
    for i in range(3):
        k.fill(x0, 1 + i, 15 + i, x0 + 5, 1 + i, 15 + i, 'tent' if i % 2 else 'tent2').fill(x0, 1 + i, 21 - i, x0 + 5, 1 + i, 21 - i, 'tent' if i % 2 else 'tent2')
    k.fill(x0, 4, 18, x0 + 5, 4, 18, 'canvas').fill(x0 + 1, 1, 16, x0 + 4, 3, 20, 'air').fill(x0 + 1, 2, 17, x0 + 4, 2, 19, 'air')
    k.set(x0 + 2, 1, 18, 'bed').set(x0 + 3, 1, 18, 'bed2')
k.ball(20, 3, 20, 3.2, 'dark').ball(17, 2, 21, 2.2, 'leaves')
k.fill(10, 1, 9, 10, 1, 13, 'logz').fill(14, 1, 9, 14, 1, 13, 'logz').set(12, 1, 11, 'fire').set(12, 1, 8, 'grind')
k.set(8, 1, 6, 'table').set(9, 1, 6, 'table').set(8, 2, 6, 'lamp').set(16, 1, 6, 'crate').set(17, 1, 6, 'crate').set(16, 2, 6, 'crate')
# The path in. It used to go a long way.
k.fill(10, 1, 0, 14, 6, 1, 'dark').fill(9, 1, 2, 15, 4, 2, 'leaves').fill(11, 1, 2, 13, 2, 2, 'air')
k.fill(12, 1, 6, 12, 3, 6, 'chain').set(12, 4, 6, 'lamp').litter(2, 2, 22, 22, 'fern', 0.06).litter(2, 2, 22, 22, 'moss', 0.08)
k.stand(6, 1, 10, yaw=90, look='plate').ball(6, 2, 10, 1.4, 'leaves').set(6, 1, 10, 'air').set(6, 2, 10, 'air')
k.loot(5, 1, 19, 'south').loot(20, 1, 17, 'west', kind='barrel')
k.note(9, 2, 6, 'Cutting Log', 'Day 1. Cut in four hundred paces.\n\nGood day.', 'Day 2. Cut in three hundred paces. The first hundred had grown back.', 'Day 6. Cut in twenty paces.\n\nWe are camping here now. The stumps are company.',
       'Day 9. Marsh says the stumps are taller than he is.\n\nThat is not what a stump is.', facing='north')

g = c.build('overgrowth_glasshouse', (23, 15, 23), 'a botanist kept a forest under glass to study it; the glasshouse came through twice, one inside the other, and the forest with it',
            frame='stripped_oak_log[axis=y]', framex='stripped_oak_log[axis=x]', framez='stripped_oak_log[axis=z]', glass='glass', pane='glass_pane', green='green_stained_glass', stone='stone_bricks', moss='mossy_stone_bricks',
            soil='cc:seedloam', grass='grass_block', path='gravel', log='oak_log[axis=y]', leaves='oak_leaves[persistent=true]', birch='birch_log[axis=y]', bleaves='birch_leaves[persistent=true]',
            bloom='flowering_azalea_leaves[persistent=true]', azalea='azalea', bush='flowering_azalea', pot='potted_oak_sapling', table='oak_slab[type=top]', lamp='lantern', hang='lantern[hanging=true]',
            chain='iron_chain[axis=y]', fern='fern', flower='blue_orchid', door='oak_door[facing=south,half=lower]', door2='oak_door[facing=south,half=upper]', bell='bell[attachment=ceiling]', heart='cc:ringwood')
g.fill(0, 0, 0, 22, 0, 22, ['stone', 'moss']).fill(1, 0, 1, 21, 0, 21, 'grass').disc(11, 0, 11, 7.5, 'path').disc(11, 0, 11, 5, 'grass')
g.walls(1, 1, 1, 21, 1, 21, ['stone', 'moss']).walls(1, 2, 1, 21, 7, 21, 'glass')
for i in range(1, 22, 5):
    for j in (1, 21):
        g.fill(i, 1, j, i, 8, j, 'frame').fill(j, 1, i, j, 8, i, 'frame')
g.walls(1, 8, 1, 21, 8, 21, 'framex')
for i in range(1, 7):
    g.walls(1 + i, 8 + i, 1 + i, 21 - i, 8 + i, 21 - i, 'green' if i % 2 else 'glass')
g.fill(10, 1, 1, 12, 3, 1, 'air').set(11, 1, 1, 'door').set(11, 2, 1, 'door2')
# The outer forest: four trees in a ring of beds.
for x, z in ((5, 5), (17, 5), (5, 17), (17, 17)):
    g.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, 'soil').fill(x, 2, z, x, 6, z, 'log' if x == z else 'birch').ball(x, 7, z, 2.6, 'leaves' if x == z else 'bleaves')
g.litter(2, 2, 20, 20, 'fern', 0.1).litter(2, 2, 20, 20, 'flower', 0.03)
# The glasshouse inside, and inside that the forest again, smaller.
g.walls(7, 1, 7, 15, 1, 15, 'stone').walls(7, 2, 7, 15, 5, 15, 'glass')
for x in (7, 11, 15):
    for z in (7, 15):
        g.fill(x, 1, z, x, 6, z, 'frame').fill(z, 1, x, z, 6, x, 'frame')
g.walls(7, 6, 7, 15, 6, 15, 'framez')
for i in range(1, 4):
    g.walls(7 + i, 6 + i, 7 + i, 15 - i, 6 + i, 15 - i, 'glass')
g.fill(11, 1, 7, 11, 2, 7, 'air').fill(8, 1, 8, 14, 1, 14, 'soil')
for x, z in ((9, 9), (13, 9), (9, 13), (13, 13)):
    g.set(x, 2, z, 'bush' if x == z else 'azalea')
# And in the middle of that, a bell jar over one oak seedling: the third time round.
g.set(11, 2, 11, 'heart').set(11, 3, 11, 'pot').fill(10, 3, 10, 12, 5, 12, 'pane').set(11, 3, 11, 'pot').set(11, 4, 11, 'air').set(11, 5, 11, 'glass')
g.fill(10, 3, 11, 12, 4, 11, 'pane').set(11, 3, 10, 'pane').set(11, 3, 12, 'pane').set(11, 4, 10, 'pane').set(11, 4, 12, 'pane')
g.fill(11, 11, 11, 11, 13, 11, 'chain').set(11, 10, 11, 'hang').set(4, 7, 11, 'hang').set(18, 7, 11, 'hang')
g.set(19, 1, 3, 'table').set(19, 2, 3, 'lamp')
# The outer forest has found the roof and gone through it at one corner.
g.fill(17, 7, 17, 17, 12, 17, 'log').ball(17, 13, 17, 3.2, 'leaves').ball(15, 12, 19, 2.2, 'bloom').fill(16, 8, 16, 18, 10, 18, 'leaves').set(17, 9, 17, 'log')
g.loot(3, 1, 11, 'east').loot(19, 1, 11, 'west')
g.note(19, 1, 5, 'Gardener\'s Card', 'Specimen house. One forest, small.\n\nWater on Tuesdays.', 'There is a specimen house in the specimen house.\n\nI did not build it.',
       'There is a seedling in the middle of that one under glass.\n\nI have not lifted the glass. I do not want to know what is under the seedling.', facing='south')

grove = c.build('overgrowth_double_grove', (51, 30, 51), 'the clearing where two oaks grew into one; it takes its roots out of the floor to fight, and the way down is under the last arch of them',
                loam='cc:seedloam', moss='moss_block', carpet='moss_carpet', bark='cc:twicebark', heart='cc:ringwood', root='rooted_dirt', crown='dark_oak_leaves[persistent=true]',
                leaves='oak_leaves[persistent=true]', bloom='flowering_azalea_leaves[persistent=true]', light='shroomlight', vine='cave_vines_plant[berries=true]', hroot='hanging_roots',
                fern='fern', stone='mossy_stone_bricks', stone2='stone_bricks', post='stripped_oak_log[axis=y]', lamp='lantern', grass='grass_block', fence='oak_fence')
grove.disc(25, 0, 25, 25, ['loam', 'moss', 'grass']).disc(25, 0, 25, 19, ['moss', 'moss', 'loam'])
# The roots it fights with, running out from the middle under the moss.
for a in range(0, 360, 30):
    for r in range(3, 20):
        grove.set(25 + r * math.cos(math.radians(a + r * 2)), 0, 25 + r * math.sin(math.radians(a + r * 2)), 'root' if r % 4 else 'heart')
grove.disc(25, 0, 25, 2.2, 'heart')
# A ring of great trunks round the clearing, their crowns run together into one roof with a hole in it.
for i, a in enumerate(range(0, 360, 30)):
    x, z = 25 + 21.5 * math.cos(math.radians(a)), 25 + 21.5 * math.sin(math.radians(a))
    if 80 <= a <= 100:
        continue
    for y in range(1, 22):
        grove.disc(x, y, z, 3.2 if y < 2 else 2.4 if y < 4 else 1.6, 'bark')
    grove.set(x, 3, z, 'heart')
    grove.line((x, 14, z), (25 + 15 * math.cos(math.radians(a)), 19, 25 + 15 * math.sin(math.radians(a))), 'bark', thick=0.7)
for a in range(0, 360, 15):
    r = 18 + 3 * math.sin(math.radians(a * 3))
    x, z = 25 + r * math.cos(math.radians(a)), 25 + r * math.sin(math.radians(a))
    grove.ball(x, 20 + (a // 15) % 3, z, 4.2 + (a // 15) % 2, 'crown' if a % 45 else 'bloom', squash=0.6)
    grove.ball(x * 0.9 + 2.5, 23 + (a // 15) % 2, z * 0.9 + 2.5, 2.6, 'leaves', squash=0.7)
for a in range(0, 360, 24):
    for r in (15, 18, 21):
        x, z = round(25 + r * math.cos(math.radians(a + r))), round(25 + r * math.sin(math.radians(a + r)))
        grove.fill(x, 16 + r % 3, z, x, 19, z, 'vine' if (a // 24) % 2 else 'hroot')
    grove.set(25 + 17 * math.cos(math.radians(a + 12)), 19, 25 + 17 * math.sin(math.radians(a + 12)), 'light')
# Two roots arch over the clearing and cross above the middle.
grove.arc(25, 0, 25, 22, 20, 160, 'bark', axis='z', thick=1.2)
grove.arc(25, 0, 25, 22, 20, 160, 'bark', axis='x', thick=1.2)
grove.fill(23, 1, 0, 27, 1, 3, 'air')
# The way down, under the last arch at the back, with a little walled garden kept round it.
grove.arc(25, 0, 46, 5, 0, 180, 'bark', axis='z', thick=0.9)
grove.walls(19, 1, 43, 31, 1, 49, ['stone', 'stone2']).fill(22, 1, 43, 28, 1, 43, 'air').fill(20, 0, 44, 30, 0, 48, 'moss')
for x in (19, 31):
    grove.fill(x, 2, 43, x, 3, 43, 'post').set(x, 4, 43, 'lamp')
grove.litter(6, 6, 44, 44, 'fern', 0.04).litter(6, 6, 44, 44, 'carpet', 0.08)
grove.loot(21, 1, 47, 'east').loot(29, 1, 47, 'west')
grove.note(25, 1, 6, 'Felling Order', 'Fell the big oak in the clearing.\n\nIt is the source.', 'Second order.\n\nFell the other big oak in the clearing.', 'Third order.\n\nThere is only one oak. Fell it twice.', facing='north')
grove.lair((25, 1, 25), (25, 1, 46))
