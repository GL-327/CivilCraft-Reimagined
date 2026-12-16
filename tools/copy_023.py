"""Copy 23, Kiln: a world that went through a firing. Celadon downs crazed all over, blue and white stacks of bowls, dunes of clay
dust with sherds in them, a black firebox crust over ovens that are still lit. The light is the long amber of a kiln cooling."""

from copykit import *  # noqa: F401,F403

c = Copy('23')
c.world(sky=0xE8C8A0, fog=0xF0D4B0, clouds=0xF4E0C8, cloud_height=260, sun_at=62, daylight=0.9, sunlight=0xFFD8A0, light=0x1A1008, block_light=0xFFB070,
        music='minecraft:music.game', particle='white_ash', chance=0.003)
c.biome('glazed_downs', grass=0x9CC8A8, foliage=0xA8D8B8, water=0x5A9A8A, sky=0xCDE4D4, fog=0xE4F0E8, particle='white_ash', chance=0.002, temp=0.8)
c.biome('cobalt_steeps', grass=0x6A8AC8, foliage=0x5A7AC0, water=0x2A4CA8, sky=0xB0C4EC, fog=0xDCE4F6, particle='white_ash', chance=0.002, temp=0.5)
c.biome('bisque_dunes', grass=0xC8A880, foliage=0xB89870, water=0x8A7A6A, sky=0xEECAA6, fog=0xF6DCC0, particle='white_ash', chance=0.01, temp=1.6)
c.biome('firebox', grass=0x6A4A3A, foliage=0x5A3A2A, water=0x8A4A2A, sky=0xC86A38, fog=0xA8502A, fog_end=110, particle='ash', chance=0.03, temp=2.0)
c.biome('slip_flats', grass=0xA8A898, foliage=0x989888, water=0xC8C4B8, sky=0xD4D0C8, fog=0xE6E2DA, fog_end=130, particle='dripping_water', chance=0.004, temp=0.6)

c.ground('celadon_glaze', 'crackle', 0x8CC8B0, accent=0x3A6A5E, second=0xC0E6D4)
c.ground('cobalt_glaze', 'swirl', 0x2E54B0, accent=0xE8EEF8, second=0x6A8ADA)
c.ground('bisque', 'speckle', 0xE2C2A0, accent=0xB08A68, second=0xF2DCC4)
c.ground('oven_brick', 'brick', 0x7A3A26, accent=0xFF9A40, second=0x4A2418)
c.ore('celadon', 0x7FC8A4, 'drop', 'lump', 'gem', host='bisque')
c.ore('biscuit', 0xE8B888, 'cube', 'block', 'plate', host='white_terracotta')
c.ore('cobalt_slip', 0x3A64D8, 'vein', 'crust', 'drop', host='terracotta')
c.ore('crazing', 0xF4FFF8, 'wire', 'shards', 'disc', host='brown_terracotta')
c.icon('waster_sherd', 0x8CC8B0, ['', '......222', '....2211122', '...211111k22', '..21k11111kg', '..2111111kg3', '.2111kk11g33', '.211111kg333', '.21111g13334', '..211g133344', '..2gg3333bbb', '..bbbbbbbbb', '...bbbbbbb', '....bbbbb'],
       k=0x3A6A5E, g=0xF0C040, b=0xE2C2A0)
c.food('ember_potato', 'egg', 0xC8904A, a=0xF0C070, b=0x6A3A1A)
c.food('crackle_tea', 'kettle', 0x8CC8B0, a=0xC0E6D4, b=0x3A6A5E, c=0xE2C2A0)

cel = c.mat('c23_celadon', 'enamel', 0x8CC8B0)
cob = c.mat('c23_cobalt', 'enamel', 0x2E54B0)
bis = c.mat('c23_bisque', 'clay', 0xE2C2A0)
gold = c.mat('c23_gold', 'metal', 0xF0C040)
brick = c.mat('c23_brick', 'rock', 0x7A3A26)
porc = c.mat('c23_porcelain', 'enamel', 0xEEF2F6)
ember = c.mat('c23_ember', 'energy', 0xFF8A30)


@model('mended_sherd', grip=(8, 2))
def mended_sherd(m):
    """A curved sherd off the shoulder of a pot too big to have been made, ground to an edge. Glazed on the outside, bare clay
    at the break and a seam of gold zigzagging down it where it was mended once."""
    haft(m, -6, 5, 1.8, bis, 'wrap_brown', [(-5, -3), (0, 2)])
    m.cone(8, -9.5, -6, 2.4, 1.7, cob, steps=2)
    m.arc(8, 3.5, 5, 205, 335, 1.6, 2.8, cob, segs=7)
    m.arc(8, 3.5, 5.9, 215, 325, 0.6, 3.0, gold, segs=6)
    m.ribbon([(7.4, 5), (9.6, 12), (10.8, 19), (10.4, 25), (8.6, 31)], 5.6, 1.2, 1.4, cel, edge=bis, edge_width=0.7)
    m.ribbon([(7.2, 7), (9.8, 11), (8.0, 15), (10.8, 20), (9.2, 24), (10.0, 28)], 0.55, 0.45, 1.7, gold)
    for x, y in ((6.4, 9), (11.6, 16), (7.8, 21), (11.2, 23)):
        m.box(x - 0.25, y - 0.6, 7.1, x + 0.25, y + 0.6, 8.9, 'c23_bisque')
    m.box(7.6, 4.2, 6.9, 8.4, 5.0, 9.1, ember, glow=True)


@model('wheelhead', grip=(8, 0), motion='hammer')
def wheelhead(m):
    """The turning head of a potter's wheel on a handle, with a pot half thrown on it. The clay is still wet at the lip."""
    haft(m, -9, 13, 1.9, 'wood_dark_oak', 'wrap_black', [(-8, -5), (4, 6)], bands=(11.6,), band=gold)
    m.cone(8, 13, 15.6, 7.6, 7.6, brick, steps=1, facets=12)
    m.ring(8, 14.3, 7.6, 0.8, 0.8, gold, segs=16, plane='xz')
    m.cone(8, 15.6, 22, 4.6, 3.2, bis, steps=4, facets=10)
    m.cone(8, 22, 24, 3.2, 3.8, bis, steps=2, facets=10)
    for y in (17, 19, 21):
        m.ring(8, y, 4.3 - (y - 17) * 0.25, 0.35, 0.35, 'clay_brown', segs=12, plane='xz')
    m.box(5.2, 12.2, 5.2, 10.8, 13.0, 10.8, ember, glow=True)


@model('glaze_ladle', grip=(8, 2), motion='staff')
def glaze_ladle(m):
    """A long ladle with a deep blue bowl, still brimming with celadon glaze that runs down over the rim and down the handle."""
    haft(m, -10, 22, 1.6, 'wood_birch', cob, [(-9, -7), (4, 6)], bands=(12, 18), band=porc)
    m.cone(8, 21.6, 26, 2.6, 5.4, cob, steps=4, facets=10)
    m.ring(8, 26, 5.4, 0.7, 0.7, porc, segs=12, plane='xz')
    m.box(4.2, 24.6, 4.2, 11.8, 25.8, 11.8, cel, glow=True)
    m.ribbon([(12.8, 26), (13.2, 22), (12.6, 19), (13, 16)], 0.9, 0.5, 1.1, cel)
    m.ribbon([(3.2, 25.6), (3.4, 23), (5.4, 21.6), (7.0, 18), (6.9, 12)], 0.8, 0.45, 1.0, cel)
    m.box(7.1, 9, 6.9, 8.9, 10.2, 9.1, cel)


bow('updraught_bow', brick, 'wood_charred', gold, accent=cel, glow=ember, length=36, style='long', string='white_wool')
dagger('fettling_knife', 'steel', 'wood_birch', cel, accent=gold, length=12, style='leaf', guard='disc')

pickaxe('sherd_pick', cel, 'wood_oak', 'wrap_cord', accent=bis, length=22, style='mattock')
toolaxe('stoking_axe', 'dark_iron', 'wood_charred', brick, accent=ember, length=21, style='hatchet')
shovel('slip_spade', bis, 'wood_birch', cob, accent=porc, length=25, style='spade')
hoe('wedging_hoe', 'steel', 'wood_spruce', cel, accent=gold, length=24, style='hoe')
fishing_rod('slip_pit_rod', 'wood_bamboo', 'wrap_cord', cob, glow=cel, length=34, style='plain')


@model('firing_cone', kind='block')
def firing_cone(m):
    """Three firing cones in a pad of clay. The first stands, the second leans and the third has bent right over."""
    m.box(2, 1, 5, 14, 2.6, 11, bis)
    m.cone(4.5, 2.6, 10.5, 1.4, 0.3, porc, steps=3, facets=4)
    m.rbox(8, 6.2, 8, 2.2, 7.6, 2.2, porc, axis='z', angle=-22)
    m.rbox(11.8, 4.6, 8, 2.0, 5.6, 2.0, 'c23_celadon', axis='z', angle=-55)
    m.box(12.8, 2.6, 7.2, 14.6, 3.6, 8.8, 'c23_celadon')
    m.box(3.6, 2.6, 5.6, 5.4, 3.2, 6.2, ember, glow=True)


@model('sagger', kind='block')
def sagger(m):
    """A squat clay box for firing a pot in, with a lid and three holes for the heat."""
    m.cone(8, 1, 9, 6, 6, 'clay_orange', steps=1, facets=12)
    m.cone(8, 9, 10.4, 6.6, 6.6, bis, steps=1, facets=12)
    m.cone(8, 10.4, 11.8, 1.6, 1.4, bis, steps=1)
    for x in (4.4, 8, 11.6):
        m.box(x - 0.8, 4, 1.8, x + 0.8, 5.6, 2.4, ember, glow=True)
    m.ring(8, 3, 6.2, 0.6, 0.6, 'clay_brown', segs=12, plane='xz')


@model('cracked_lid', kind='block')
def cracked_lid(m):
    """A pot lid in two pieces with the knob still on one of them and the break mended in gold."""
    m.cone(6.6, 1, 3.4, 5.6, 4.0, cel, steps=2, facets=10)
    m.cone(6.6, 3.4, 5.6, 1.4, 1.8, cob, steps=2)
    m.rbox(12.6, 2.2, 9, 3.2, 1.8, 5.2, cel, axis='y', angle=30)
    m.bar(9.6, 2, 13.6, 6, 0.5, 0.6, gold, zc=8)
    m.box(6.2, 5.6, 6.2, 7.0, 6.2, 7.0, gold)


icons('goldmend', main=cel, trim=gold, dark=bis, accent=cob, lit=ember, helm='cap', face='slit', top='stem', arms='pads', front='core', legs='kilt', boots='boots')


@armor('goldmend')
def goldmend(s):
    """A suit thrown as one great vessel and fired: a jar lid for a helm with its knob on top and two holes for eyes, a round
    belly crazed all over and mended in gold where it broke, the foot ring flared into a skirt and glazed boots that ran in the
    firing. The back is the side that broke worst and has the most gold in it."""
    s.ramp('celadon', ['D4F0E2', '9CD2BA', '6AA890', '3E7464'], 'Cckq')
    s.ramp('gold', ['FFF0A0', 'F0C040', 'A87A18'], 'GgY')
    s.ramp('cobalt', ['6A8ADA', '2E54B0', '182C6A'], 'BbN')
    s.ramp('bisque', ['F6E0C8', 'E2C2A0', 'A8845E'], 'Ppm')
    s.dot('x', 0x2A4A44)
    s.dot('O', 0xFFB050)
    s.dot('Z', 0x1A1010)
    h = s.head
    h.shade('celadon')
    h.map('f', ['CCCCCCCC', 'qqqqqqqq', 'cCccccCc', 'cZOkkOZc', 'ccZccZcc', 'BbBbBbBb', 'cccGcccc', 'kkkGkkkk'])
    h.map('r', ['CCCCCCCC', 'qqqqqqqq', 'cCcccccc', 'ccccxccc', 'cccxcccc', 'bBbBbBbB', 'cccccGcc', 'kkkkkGkk'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['CCCCCCCC', 'qqqqqqqq', 'cGccccGc', 'ccGccGcc', 'cccGGccc', 'BbBGBbBb', 'cccGcccc', 'kkkYkkkk'])
    h.map('t', ['CCCCCCCC', 'CccccccC', 'CccGGccC', 'CcGggGcC', 'CcGggGcC', 'CccGGccC', 'CccccccC', 'CCCCCCCC'])
    # The lid sits proud of the jar all round, with the knob in gold on top.
    for face in 'frlb':
        s.hat.map(face, ['CcCcCcCc', 'kqkqkqkq'])
    s.hat.map('t', ['........', '........', '...GG...', '..GggG..', '..GggY..', '...YY...', '........', '........'])
    b = s.body
    b.shade('celadon')
    b.map('f', ['BbBbBbBb', 'NNNNNNNN', 'cCccccCc', 'Gcccccxc', 'cGccccxc', 'cGGcccck', 'cccGcccc', 'ccccGGcc', 'kccccxGc', 'BbBbBbBG', 'PpPpPpPp', 'mmmmmmmm'])
    b.map('b', ['BbBbBbBb', 'NNNNNNNN', 'cGccccGc', 'cGccccGc', 'ccGccGcc', 'cccGGccc', 'ccGccGcc', 'cGccccGc', 'Gccxcccg', 'BGBbBbGb', 'PpPpPpPp', 'mmmmmmmm'])
    b.map('r', ['bBbB', 'NNNN', 'cCcc', 'cccc', 'Gccc', 'cGcc', 'ccGc', 'cccc', 'kccc', 'BbBb', 'pPpP', 'mmmm'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    a = s.arm
    a.shade('celadon', rows=(0, 7))
    for face in 'frbl':
        a.map(face, ['GgGg', 'CcCc', 'cccc', 'cGGc', 'kccc', 'BbBb', 'NNNN'])
    a.map('t', ['GGGG', 'GccG', 'GccG', 'GGGG'])
    w = s.waist
    w.shade('bisque', rows=(6, 12))
    w.map('f', ['BbBbBbBb', 'PpPpPpPp', 'pPmPpGpP', 'PpPpmPgP', 'mPpPpPpm', 'mmmmmmmm'], y=6)
    w.map('b', ['BbBbBbBb', 'PGPpPpGP', 'pPgPpgPp', 'PpPGGpPp', 'mPpPpPpm', 'mmmmmmmm'], y=6)
    w.map('r', ['BbBb', 'PpPp', 'pPmP', 'PpPp', 'mPpm', 'mmmm'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('bisque')
    for face in 'frbl':
        g.map(face, ['PpPp', 'pPpP', 'PpGp', 'pPpP', 'BbBb', 'NNNN', 'PpPp', 'pPmP', 'PpPp', 'mPpm', 'PpPp', 'mmmm'])
    g.notch('f', 'b', [0, 1, 1, 0])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['CcCc', 'ckcC', 'kcck', 'cqkc', 'qkqk', 'qqqq'], y=6)
    f.map('f', ['CcCc', 'cGck', 'kcck', 'cqkc', 'qkqk', 'qqqq'], y=6)
    f.shade('celadon', faces='u')


@humanoid('kilnworld_greenware')
def kilnworld_greenware(s):
    """A figure of unfired clay, grey and wet, with thumbprints all over it and a face pressed in by somebody in a hurry."""
    s.ramp('wet', ['B4ACA0', '948A7E', '6E655A', '4A4239'], 'WwvV')
    s.ramp('slip', ['E8E2D8', 'C8C0B4'], 'Ss')
    s.cover('wet')
    for part in (s.body, s.leg):
        for face in 'frbl':
            part.dots(face, 'v', (1, 2), (2, 6), (1, 9), (3, 4))
    s.body.dots('f', 'S', (2, 3), (5, 5), (3, 8), (6, 10))
    s.head.shade('wet')
    s.head.rect('f', 1, 2, 3, 4, 'V').rect('f', 5, 2, 7, 4, 'V').hline('f', 6, 2, 6, 'V').dots('f', 'v', (4, 4), (4, 5))
    k = s.kit
    k.at(-3.6, 1, 4.2, 1.4, 4.6, 1.2, 'C8C0B4')
    k.at(2.4, -1.4, 4.2, 1.0, 3.4, 1.0, 'C8C0B4')
    k.at(0, 8.4, 0, 7.6, 1.0, 7.6, '6E655A')


@humanoid('kilnworld_stoker')
def kilnworld_stoker(s):
    """Black with soot from head to foot except the eyes. A bellows hangs on its back and its hands are red to the wrist."""
    s.ramp('soot', ['4A4440', '322E2C', '1E1C1A', '100E0E'], 'SsdD')
    s.ramp('hot', ['FFE080', 'FF8A30', 'C04A18'], 'HhR')
    s.ramp('hide', ['A07A50', '7A5634', '4E3420'], 'LlE')
    s.cover('soot')
    for face in 'frbl':
        s.arm.map(face, ['hhhh', 'HhHh', 'RhRh', 'RRRR'], y=8)
    s.head.shade('soot')
    s.head.rect('f', 1, 3, 3, 4, 'H').rect('f', 5, 3, 7, 4, 'H').hline('f', 6, 2, 6, 'D')
    s.body.rect('b', 1, 2, 7, 10, 'l').hline('b', 2, 1, 7, 'L').hline('b', 6, 1, 7, 'E').hline('b', 9, 1, 7, 'L')
    k = s.kit
    k.at(0, 2, -4.6, 5, 7, 1.4, '7A5634')
    k.at(0, -2.4, -5.6, 1.2, 3.4, 1.2, '322E2C')
    k.at(0, 8.4, 0, 8.4, 0.8, 8.4, '1E1C1A')


@humanoid('kilnworld_fireman')
def kilnworld_fireman(s):
    """He keeps the big kiln. A leather apron to the shins and gloves to the elbow. His hood has a round brick spyhole
    set in the face with the fire showing through it."""
    s.ramp('apron', ['A06A40', '7A4A28', '54301A', '341C0E'], 'AaeE')
    s.ramp('brick', ['B8644A', '8A4430', '5A2A1C'], 'BbK')
    s.ramp('fire', ['FFF0A0', 'FFB040', 'E06018'], 'FfX')
    s.cover('apron')
    s.body.vline('f', 1, 0, 12, 'E').vline('f', 6, 0, 12, 'E').hline('f', 4, 2, 6, 'a').hline('f', 8, 2, 6, 'e')
    s.head.shade('brick')
    s.head.map('f', ['BbBbBbBb', 'bKbbKbbK', 'BbKKKKbB', 'bKXffXKb', 'bKfFFfKb', 'BbKXXKbB', 'bKbbbbKb', 'KKKKKKKK'])
    s.leg.shade('apron', tone=2)
    k = s.kit
    k.at(0, 3.6, 4.6, 3.2, 3.2, 0.8, '5A2A1C')
    k.at(0, 3.6, 4.9, 1.8, 1.8, 0.4, 'FFB040', glow=True)
    k.at(0, 8.4, 0, 9, 1.2, 9, '8A4430')
    k.at(0, 9.6, 0, 4, 1.2, 4, '5A2A1C')


cp = c.build('kilnworld_clay_camp', (25, 12, 21), 'the clay party came for the clay and dug a pit; their tents are still up and the last of them are standing round the pit, fired where they stood',
             bisque='cc:bisque', cel='cc:celadon_glaze', terra='terracotta', white='white_terracotta', orange='orange_terracotta', clay='clay', mud='mud', canvas='white_wool', canvas2='light_gray_wool',
             pole='stripped_spruce_log[axis=y]', ridge='stripped_spruce_log[axis=x]', plank='spruce_planks', slab='spruce_slab[type=top]', cart='spruce_slab[type=bottom]', wheel='spruce_trapdoor[facing=north,open=true]',
             crate='barrel[facing=up]', fire='campfire[lit=false]', lamp='lantern', lamp2='lantern[hanging=true]', ladder='ladder[facing=north]', fence='spruce_fence', pot='decorated_pot', bed='white_bed[facing=east,part=foot]',
             bed2='white_bed[facing=east,part=head]', chain='chain[axis=y]', shovel='lightning_rod')
cp.fill(0, 0, 0, 24, 2, 20, ['bisque', 'bisque', 'white', 'clay']).fill(0, 3, 0, 24, 3, 20, ['bisque', 'bisque', 'cel'])
# The pit: dug in three steps, wet at the bottom, a ladder down one side.
for step, (x0, z0, x1, z1) in enumerate(((6, 6, 18, 15), (8, 7, 16, 14), (10, 8, 14, 13))):
    cp.fill(x0, 3 - step, z0, x1, 3, z1, 'air')
    cp.fill(x0, 2 - step, z0, x1, 2 - step, z1, ['clay', 'mud', 'terra'] if step == 2 else ['clay', 'bisque', 'orange'])
cp.fill(12, 1, 6, 12, 3, 6, 'ladder')
# Two tents, canvas over a ridge pole, one with its flap open.
for tx, flap in ((2, False), (19, True)):
    cp.fill(tx, 4, 2, tx, 7, 2, 'pole').fill(tx + 3, 4, 2, tx + 3, 7, 2, 'pole').fill(tx, 7, 1, tx + 3, 7, 1, 'ridge')
    for i in range(4):
        cp.fill(tx - 1 + i, 4 + i, 0, tx - 1 + i, 4 + i, 4, 'canvas' if i % 2 else 'canvas2').fill(tx + 4 - i, 4 + i, 0, tx + 4 - i, 4 + i, 4, 'canvas2' if i % 2 else 'canvas')
    if flap:
        cp.fill(tx, 4, 4, tx + 3, 5, 4, 'air')
cp.set(3, 4, 2, 'bed').set(4, 4, 2, 'bed2').set(20, 4, 2, 'crate').set(21, 4, 2, 'crate').set(21, 5, 2, 'pot')
# The cart of clay that never went home.
cp.fill(17, 4, 17, 21, 4, 19, 'cart').set(17, 4, 16, 'wheel').set(21, 4, 16, 'wheel').fill(18, 5, 17, 20, 5, 19, ['clay', 'clay', 'mud'])
cp.fill(2, 4, 16, 6, 4, 19, 'slab').set(2, 4, 15, 'fence').set(6, 4, 15, 'fence').set(4, 5, 17, 'lamp').set(3, 5, 18, 'pot').set(9, 4, 18, 'fire')
cp.set(12, 9, 4, 'lamp2').fill(12, 8, 4, 12, 8, 4, 'chain').fill(11, 4, 3, 13, 7, 3, 'fence').fill(11, 8, 3, 13, 8, 4, 'plank')
# The party, fired where they stood looking down into the pit.
for x, z, yaw in ((7, 5, 0), (17, 5, 20), (19, 11, 90), (5, 12, 270)):
    cp.set(x, 4, z, 'terra').set(x, 5, z, 'white').set(x, 6, z, 'bisque')
cp.set(18, 4, 5, 'shovel').set(8, 4, 16, 'shovel')
cp.loot(22, 4, 3, 'west').loot(11, 0, 10, 'north', kind='barrel')
cp.note(5, 4, 3, 'Clay Party Log', 'Day 3.\nThe clay is the best any of us have seen. It takes a shape and holds it.\n\nIt is warm in the pit.',
        'Day 9.\nDenny did not come up out of the pit for supper. He is standing at the edge and he will not turn round.\n\nHe is very hard to the touch.',
        'Day 11.\nIt is warm everywhere now. The tent has gone stiff.\n\nWe have enough clay. We have enough. Tell them we have enough.', facing='east')

ds = c.build('kilnworld_drying_shed', (23, 11, 15), 'a long shed for drying pots before the firing; the racks are full, and on the end rack the pots have faces',
             post='stripped_oak_log[axis=y]', beam='stripped_oak_log[axis=x]', beamz='stripped_oak_log[axis=z]', plank='oak_planks', floor='cc:bisque', floor2='white_terracotta', brick='cc:oven_brick',
             slat='oak_slab[type=top]', rack='oak_slab[type=bottom]', roof='terracotta', roof2='brown_terracotta', pot='decorated_pot', jar='flower_pot', cel='cc:celadon_glaze', cob='cc:cobalt_glaze',
             grey='mud', head='white_terracotta', lamp='lantern[hanging=true]', lamp2='lantern', crate='barrel[facing=up]', window='brown_stained_glass_pane[east=true,west=true]', vent='iron_bars')
ds.fill(0, 0, 0, 22, 0, 14, ['floor', 'floor', 'floor2'])
for x in (0, 7, 15, 22):
    for z in (0, 14):
        ds.fill(x, 1, z, x, 6, z, 'post')
ds.fill(0, 6, 0, 22, 6, 0, 'beam').fill(0, 6, 14, 22, 6, 14, 'beam').fill(0, 6, 0, 0, 6, 14, 'beamz').fill(22, 6, 0, 22, 6, 14, 'beamz')
# Slatted walls so the air goes through: every other course open.
for x in range(1, 22):
    for y in range(1, 6):
        if x not in (7, 15) and y % 2 == 1:
            ds.set(x, y, 0, 'plank').set(x, y, 14, 'plank')
for z in range(1, 14):
    for y in range(1, 6):
        if y % 2 == 1 and z not in (6, 7, 8):
            ds.set(0, y, z, 'plank').set(22, y, z, 'plank')
ds.fill(9, 2, 0, 13, 2, 0, 'window').fill(9, 4, 14, 13, 4, 14, 'vent')
ds.gable(0, 7, 0, 22, 14, 'brick_stairs', ridge='roof2', overhang=1, axis='x')
# Racks down both sides and pots on every shelf, glazed ones at the far end.
for z in (2, 12):
    for y in (1, 3, 5):
        ds.fill(2, y, z, 20, y, z, 'rack')
        for x in range(2, 21, 2):
            ds.set(x, y + 1, z, 'pot' if (x + y) % 3 else 'jar')
for x in range(17, 21):
    ds.set(x, 2, 12, 'cel' if x % 2 else 'cob')
# The end rack: heads of grey clay with their eyes shut.
for x in (3, 5, 7, 9):
    ds.set(x, 6, 2, 'grey').set(x, 6, 12, 'head')
ds.fill(19, 1, 6, 21, 3, 8, 'brick').set(20, 2, 7, 'air').set(20, 1, 7, 'lamp2')
ds.set(5, 5, 7, 'lamp').set(17, 5, 7, 'lamp').set(11, 1, 7, 'crate').set(11, 2, 7, 'jar')
ds.loot(4, 1, 7, 'east').loot(17, 1, 4, 'south', kind='barrel')
ds.note(11, 1, 9, 'Chalked on the Door', 'Turn the pots a quarter every morning so they dry even.\n\nDo not turn the ones on the end rack. They turn on their own.',
        'Counted 212 pots. Counted 215 this morning.\n\nThe new ones have our faces.', facing='north')

gm = c.build('kilnworld_glaze_mill', (21, 15, 21), 'where the glaze was ground and mixed; the vat is still full and the millstone still turns a little when nobody is looking',
             stone='polished_andesite', stone2='andesite', cel='cc:celadon_glaze', cob='cc:cobalt_glaze', bisque='cc:bisque', brick='cc:oven_brick', wood='stripped_spruce_log[axis=y]', beam='stripped_spruce_log[axis=x]',
             beamz='stripped_spruce_log[axis=z]', plank='spruce_planks', floor='white_terracotta', floor2='light_gray_terracotta', mill='smooth_stone', mill2='smooth_stone_slab[type=bottom]', sack='blue_wool', sack2='light_blue_wool',
             bucket='cauldron', ash='gray_concrete_powder', lapis='lapis_block', gold='gold_block', lamp='lantern', lamp2='lantern[hanging=true]', glow='shroomlight', crate='barrel[facing=up]', fence='spruce_fence', roof='spruce_stairs')
gm.fill(0, 0, 0, 20, 0, 20, ['floor', 'floor', 'floor2', 'bisque'])
# Three walls of stone to the height of a man, open on the vat side, timber above.
gm.fill(1, 1, 1, 19, 4, 1, ['stone', 'stone2', 'stone']).fill(1, 1, 1, 1, 4, 19, ['stone', 'stone2', 'stone']).fill(19, 1, 1, 19, 4, 19, ['stone', 'stone2', 'stone'])
for x in (1, 7, 13, 19):
    gm.fill(x, 5, 1, x, 9, 1, 'wood')
for z in (1, 7, 13, 19):
    gm.fill(1, 5, z, 1, 9, z, 'wood').fill(19, 5, z, 19, 9, z, 'wood')
gm.fill(1, 9, 1, 19, 9, 1, 'beam').fill(1, 9, 1, 1, 9, 19, 'beamz').fill(19, 9, 1, 19, 9, 19, 'beamz').fill(1, 9, 19, 19, 9, 19, 'beam')
gm.gable(1, 10, 1, 19, 19, 'spruce_stairs', ridge='plank', overhang=1, axis='x').fill(10, 10, 9, 10, 15, 11, 'brick')
gm.fill(8, 1, 1, 12, 3, 1, 'air')
# The millstone on its axle, under a turning beam.
gm.disc(6, 1, 13, 3.6, 'mill').disc(6, 2, 13, 3.2, 'mill2').fill(6, 3, 13, 6, 9, 13, 'wood').fill(2, 8, 13, 14, 8, 13, 'beam')
# The vat of celadon in a ring of brick, with a lip of blue.
gm.disc(13, 1, 12, 4.6, 'brick').disc(13, 2, 12, 4.6, 'brick', inner=4.0).disc(13, 3, 12, 4.6, 'cob', inner=4.0).disc(13, 2, 12, 3.6, 'cel')
gm.set(13, 3, 12, 'glow').set(12, 3, 11, 'cel').set(14, 3, 13, 'cel')
gm.fill(3, 1, 3, 5, 1, 5, ['sack', 'sack2', 'lapis']).fill(3, 2, 3, 4, 2, 4, ['sack', 'sack2']).fill(16, 1, 3, 18, 1, 5, ['ash', 'ash', 'bisque'])
gm.set(16, 1, 17, 'bucket').set(17, 1, 17, 'bucket').set(18, 1, 16, 'crate').set(18, 2, 16, 'crate').fill(16, 1, 9, 18, 1, 9, 'fence')
gm.set(10, 9, 10, 'lamp2').set(3, 1, 17, 'lamp').set(18, 1, 7, 'lamp').set(2, 2, 2, 'gold')
gm.loot(3, 1, 9, 'east').loot(17, 1, 13, 'west', kind='barrel')
gm.note(9, 1, 5, 'Glaze Book', 'Celadon:\nash of the hut, ten parts.\nfeldspar, eight.\na little iron.\nstarve the kiln of air.',
        'Cobalt:\nas above, and blue.\n\nWe ran out of ash on the ninth. Used the hut.\nWe ran out of hut.', 'Do not stir the vat after dark. It stirs back.', facing='south')

k = c.build('kilnworld_bottle_kiln', (51, 42, 51), 'the great bottle kiln at the middle of the world, where the Potter fired everything; the oven inside burst when the mistake came out of it, and the way down is through the firemouth it came out of',
            brick='cc:oven_brick', brick2='bricks', brick3='mud_bricks', band='terracotta', band2='orange_terracotta', bisque='cc:bisque', cel='cc:celadon_glaze', cob='cc:cobalt_glaze', floor='white_terracotta',
            floor2='cc:bisque', ash='gray_concrete_powder', magma='magma_block', glow='shroomlight', iron='iron_bars', gold='gold_block', crack='cyan_terracotta', lamp='lantern', door='air', soot='black_terracotta')
k.fill(0, 0, 0, 50, 0, 50, ['floor', 'floor2', 'floor', 'ash'])
# The hovel: a bottle of brick, straight to the shoulder, then drawn in to the neck. Courses of terracotta every fifth row.
for y in range(1, 42):
    # The shoulder is drawn in on a curve, so the hovel reads as a bottle from a long way off.
    r = 23 if y <= 12 else 6.5 + 16.5 * (1 - (y - 12) / 22) ** 2 if y <= 34 else 6.5
    role = ['band', 'band2'] if y % 5 == 0 else ['brick', 'brick', 'brick2', 'brick3'] if y < 30 else ['brick', 'soot', 'brick']
    k.disc(25, y, 25, r, role, inner=r - 1.2)
# Buttresses round the foot and iron hoops round the shoulder.
for a in range(0, 360, 30):
    x, z = 25 + 23.6 * math.cos(math.radians(a)), 25 + 23.6 * math.sin(math.radians(a))
    k.fill(round(x), 1, round(z), round(x), 9, round(z), 'brick')
for y in (14, 22, 30):
    r = 6.5 + 16.5 * (1 - (y - 12) / 22) ** 2
    k.disc(25, y, 25, r + 0.4, 'iron', inner=r + 0.2)
k.fill(22, 1, 1, 28, 7, 3, 'door').fill(23, 8, 1, 27, 8, 3, 'door')
# The oven inside, burst: the ring of its wall stands only in places, with the firemouths glowing round its foot.
for y in range(1, 9):
    for a in range(0, 360, 4):
        if (a // 40) % 3 != 1 and y < 9 - (a % 40) / 6:
            x, z = 25 + 13 * math.cos(math.radians(a)), 25 + 13 * math.sin(math.radians(a))
            k.set(x, y, z, 'brick' if y % 3 else 'band')
for a in range(15, 360, 45):
    x, z = 25 + 19 * math.cos(math.radians(a)), 25 + 19 * math.sin(math.radians(a))
    k.fill(round(x) - 1, 1, round(z) - 1, round(x) + 1, 3, round(z) + 1, 'brick').set(round(x), 1, round(z), 'magma').set(round(x), 2, round(z), 'glow')
# Stacks of saggers against the hovel wall with some of what was in them on the floor.
for a in range(0, 360, 24):
    x, z = 25 + 20.5 * math.cos(math.radians(a + 7)), 25 + 20.5 * math.sin(math.radians(a + 7))
    tall = 3 + (a // 24) % 4
    for y in range(1, tall + 1):
        k.set(x, y, z, 'bisque' if y % 2 else 'band')
k.litter(14, 14, 36, 36, 'cel', 0.03).litter(14, 14, 36, 36, 'cob', 0.02, seed=2).litter(10, 10, 40, 40, 'crack', 0.02, seed=3)
k.fill(25, 1, 25, 25, 1, 25, 'gold')
# The firemouth it came out of, at the back, with the way down in it.
k.fill(22, 1, 45, 28, 6, 48, 'brick').fill(23, 1, 45, 27, 5, 47, 'air').fill(23, 1, 47, 27, 1, 47, 'magma').set(25, 5, 44, 'glow')
k.fill(22, 6, 44, 28, 6, 44, 'cob')
for x, z in ((10, 10), (40, 10), (10, 40), (40, 40), (25, 6)):
    k.set(x, 1, z, 'lamp')
k.loot(21, 1, 44, 'east').loot(29, 1, 44, 'west')
k.note(25, 1, 9, 'The Potter\'s Firing Book', 'Fired: the downs, the steps, the dunes, the flats.\nAll came out true.\n\nFired: the clay party, eleven.\nAll came out true.',
       'One came out wrong. It slumped and it ran and its neck went over and it got up.\n\nI have tried to love it. It is the only thing here I did not mean.', facing='north')
k.lair((25, 1, 25), (25, 2, 46))
