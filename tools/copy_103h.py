"""103.5, the world nobody counted: lilac, petal pink, gold thread and the green of new grass. Its biomes are tools/heaven.py's."""

from copykit import *  # noqa: F401,F403

c = Copy('103.5')
c.world(sky=0xB8B0FF, fog=0xFFDCEC, clouds=0xFFF0E0, ambient=0.06, light=0x1A1020, sunlight=0xFFF2E0, music='minecraft:music.overworld.cherry_grove', particle='cherry_leaves', chance=0.0025)

c.ground('lilac_stone', 'swirl', 0xB9A4E0, accent=0x9A84C8, second=0xDCCBF8)
c.ground('dew_glass', 'bubbles', 0xA8ECE8, accent=0xE8FFFF, second=0xFFFFFF)
c.ore('lilacite', 0xC07CF0, 'leaf', 'shards', 'shard', host='lilac_stone')
c.ore('blossomgold', 0xF6C64A, 'star', 'curl', 'leaf', host='lilac_stone')
c.ore('dewstone', 0x5CE0D8, 'drop', 'beads', 'drop', host='lilac_stone')
c.ore('morninglass', 0xFFE2A8, 'ring', 'flakes', 'star', host='lilac_stone')
c.food('honey_toast', 'loaf', 0xE8B868, a=0xFFE08A, b=0xC8803A)
c.food('petal_tea', 'kettle', 0xF4D8EC, a=0xF29CC8)

lilac = c.mat('c103h_lilacite', 'crystal', 0xC07CF0)
gold = c.mat('c103h_blossomgold', 'metal', 0xF6C64A)
dew = c.mat('c103h_dewstone', 'ice', 0x7CE8E0)
morning = c.mat('c103h_morninglass', 'crystal', 0xFFE2A8)
petal = c.mat('c103h_petal', 'satin', 0xF6B4D8)
stem = c.mat('c103h_stem', 'wood', 0x7CC48C)
glow = c.mat('c103h_glow', 'energy', 0xFFE8C0)


def blossom(m, cx, cy, cz, r, tex, heart):
    """Five petals round a lit heart, facing the viewer."""
    for i in range(5):
        a = math.radians(90 + i * 72)
        m.rbox(cx + math.cos(a) * r, cy + math.sin(a) * r, cz, r * 1.25, r * 1.5, 0.9, tex, axis='z', angle=i * 72)
    m.box(cx - r * 0.5, cy - r * 0.5, cz - 0.8, cx + r * 0.5, cy + r * 0.5, cz + 0.8, heart, glow=True)


@model('kind_edge', grip=(8, 1), motion='greatsword')
def kind_edge(m):
    haft(m, -5, 4, 2, petal, gold, [(-3, -2), (1, 2)])
    blossom(m, 8, 5.4, 8, 2.4, petal, glow)
    # One long petal for a blade, veined with gold.
    m.ribbon([(8, 8), (7.4, 14), (8, 21), (9.6, 28)], 4.6, 1.4, 0.9, morning, edge=petal, edge_width=0.9)
    m.ribbon([(8, 8), (7.6, 14), (8.2, 21), (9.4, 26)], 0.9, 0.5, 1.3, gold)
    m.box(7.2, -6.4, 7.2, 8.8, -4.8, 8.8, glow, glow=True)


@model('long_stem', grip=(8, 6), motion='polearm')
def long_stem(m):
    m.ribbon([(8, -13), (8.6, -4), (7.4, 6), (8, 18), (8, 23)], 1.5, 1.2, 1.4, stem)
    for y, s in ((-6, 1), (1, -1), (11, 1), (16, -1)):
        m.fin(8 + s * 0.6, y, 8 + s * 4.6, y + 2.6, 2.4, stem, sweep=0.6, side=s)
    for i in range(5):
        a = math.radians(50 + i * 20)
        m.ribbon([(8, 22), (8 + math.cos(a) * 3.4, 25), (8 + math.cos(a) * 2.6, 29.6)], 2.2, 0.6, 1.0, petal if i % 2 else lilac)
    m.spike(8, 23, 8, 31, 1.6, gold)
    m.box(7.2, 22.4, 6.9, 8.8, 24, 9.1, glow, glow=True)


@model('petalfall', kind='bow', grip=(3.2, 8))
def petalfall(m):
    for s in (1, -1):
        m.ribbon([(3.2, 8 + s * 2), (5.6, 8 + s * 9), (9.4, 8 + s * 15), (13.4, 8 + s * 17.4)], 2.2, 0.8, 1.2, stem, edge=gold, edge_width=0.5)
        blossom(m, 12.6, 8 + s * 16.4, 8, 1.5, petal, glow)
        m.rbox(7, 8 + s * 10.4, 8, 2.4, 1.6, 0.8, petal, axis='z', angle=40 * s)
    m.box(2, 4.6, 7, 4.4, 11.4, 9, petal)
    m.box(1.8, 7, 6.8, 4.6, 9, 9.2, gold)
    m.box(13.3, -8.6, 7.8, 13.7, 24.6, 8.2, 'white_wool')


@model('first_light', grip=(8, 2), motion='staff')
def first_light(m):
    haft(m, -10, 15, 1.4, stem, gold, [(-9, -8), (3, 4), (13, 14)])
    m.arc(8, 21, 6, -200, 20, 1.3, 1.4, gold)
    for i in range(7):
        a = math.radians(180 - i * 30)
        m.spike(8 + math.cos(a) * 6.4, 21 + math.sin(a) * 6.4, 8 + math.cos(a) * 9.4, 21 + math.sin(a) * 9.4, 1.2, morning)
    m.box(5.2, 18.2, 6, 10.8, 23.8, 10, glow, glow=True)
    m.rbox(8, 21, 8, 5.6, 5.6, 3.6, morning, axis='z', angle=45)


@model('dewfall', grip=(8, 0), motion='hammer')
def dewfall(m):
    haft(m, -9, 14, 1.8, stem, petal, [(-8, -6), (2, 3)], cap=gold)
    m.cone(8, 13, 18, 2.4, 5.4, dew, steps=4)
    m.cone(8, 18, 22, 5.4, 5.0, dew, steps=2)
    m.cone(8, 22, 30, 5.0, 0.6, dew, steps=6)
    m.ring(8, 14.4, 3.2, 0.9, 1.0, gold)
    m.box(6.6, 18.6, 6.6, 9.4, 22.6, 9.4, glow, glow=True)


pickaxe('gentle_pick', morning, stem, gold, accent=petal, glow=glow, length=24, style='curved')
toolaxe('pruning_axe', gold, stem, petal, accent=lilac, length=21, style='felling')
shovel('planting_spade', dew, stem, gold, accent=petal, length=25, style='spade')
hoe('row_maker', lilac, stem, gold, accent=petal, length=25, style='hoe')
fishing_rod('lazy_rod', stem, petal, gold, glow=glow, length=37, style='plain')


@model('four_leaf_sky', kind='block')
def four_leaf_sky(m):
    for x, z in ((5, 5), (11, 5), (5, 11), (11, 11)):
        m.box(x - 2.4, 5, z - 2.4, x + 2.4, 6.4, z + 2.4, lilac if x == z else dew)
        m.box(x - 1.2, 6.4, z - 1.2, x + 1.2, 6.8, z + 1.2, 'feather_white')
    m.box(7, 4.6, 7, 9, 7.2, 9, glow, glow=True)
    m.bar(8, 1, 9.4, 5, 0.8, 0.8, stem)


@model('pocket_morning', kind='block')
def pocket_morning(m):
    m.box(3, 2, 3, 13, 4.4, 13, gold)
    m.box(4, 4.4, 4, 12, 5, 12, morning, glow=True)
    m.rbox(8, 9, 13, 10, 8.6, 1.6, gold, axis='x', angle=-14)
    m.rbox(8, 9, 12, 7.6, 6.4, 0.6, petal, axis='x', angle=-14)
    m.box(6.4, 5, 6.4, 9.6, 8, 9.6, glow, glow=True)


@model('good_afternoon', kind='block')
def good_afternoon(m):
    m.box(3, 2, 4, 13, 3.4, 12, petal)
    m.box(3.6, 3.4, 4.6, 12.4, 4.6, 11.4, 'cloth_white')
    m.box(4.2, 4.6, 5.2, 11.8, 5.6, 10.8, petal)
    m.box(7.2, 1.8, 3.8, 8.8, 5.9, 12.2, gold)
    blossom(m, 8, 8.4, 8, 1.7, petal, glow)


icons('petalwake', main=petal, trim=gold, dark=stem, accent=lilac, lit=glow, helm='cap', face='open', top='tuft', arms='short', front='sash', back='pack', legs='kilt', boots='sandals')


@armor('petalwake')
def petalwake(s):
    """No plate and hardly any cloth: a ring of open flowers worn as a halo, a mantle laid in petals over bare arms, a skirt in three
    tiers hemmed with gold and two long petals down the back for a cape."""
    s.ramp('petal', ['FFF0F8', 'F8C4E0', 'E08CBC', 'A85C92'], 'PpqQ')
    s.ramp('gold', ['FFF0B0', 'F4C548', 'B07C20'], 'GgO')
    s.ramp('lilac', ['E6D4FF', 'BC98EC', '8460BC'], 'LlV')
    s.ramp('leaf', ['B8F0C0', '70C088', '3C8060'], 'MmN')
    s.dot('Y', 0xFFFBE0)
    h = s.head
    h.map('t', ['pPgPpgPp', 'P......P', 'g......g', 'P......p', 'p......P', 'g......g', 'P......P', 'pPgpPgPp'])
    for face in 'frbl':
        h.map(face, ['mPYPmLYL', 'M.P..ML.'] + ['........'] * 6)
    hat = s.hat
    hat.map('f', ['PYP..LYL', '.P.PP.L.', '...YY...'] + ['........'] * 5)
    hat.map('b', ['LYL..PYP', '.L.PP.P.', '...YY...'] + ['........'] * 5)
    hat.map('r', ['.PYP.LYL', '..P...L.'] + ['........'] * 6)
    hat.copy('r', 'l', flip=True)
    hat.map('t', ['PYPggLYL', 'Y......Y', 'P......L', 'g......g', 'g......g', 'L......P', 'Y......Y', 'LYLggPYP'])
    b = s.body
    b.map('f', ['pPPggPPp', 'PpPPPPpP', 'qPpPPpPq', 'PqpYYpqP', '.PqppqP.', '..LPPL..', '.gGggGg.', 'pPpPPpPp', 'PqPppPqP', 'qPqPPqPq', '.qPqqPq.', '..q..q..'])
    b.map('b', ['pPPggPPp', 'PpPPPPpP', 'qPpPPpPq', 'PqpPPpqP', 'qPqppqPq', '.PqPPqP.', '.gGggGg.', 'pPpPPpPp', 'PqPppPqP', 'qPqPPqPq', '.qPqqPq.', '..q..q..'])
    b.map('r', ['pPPp', 'PpPq', 'qPpP', '.qPq', '....', '....', 'gGgO', 'pPpP', 'PqPq', 'qPqP', '.q.q', '....'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['ppggggpp', 'pPPPPPPp', 'pPPPPPPp', 'ppggggpp'])
    a = s.arm
    for face in 'frbl':
        a.map(face, ['pPPp', 'PpqP', 'qPPq', '.qp.', '....', '....', '....', '....', 'gGgO', 'mMmN', '.m..', '....'])
    a.map('t', ['PPPP', 'PppP', 'PppP', 'pqqp'])
    w = s.waist
    w.map('f', ['gGGGGGGg', 'PpPPPPpP', 'qPqPPqPq', 'gGgGGgGg', 'lLlLLlLl'], y=7)
    w.map('b', ['gGGGGGGg', 'PpPPPPpP', 'qPqPPqPq', 'gGgGGgGg', 'lLlLLlLl'], y=7)
    w.map('r', ['gGGg', 'PpPp', 'qPqP', 'gGgG', 'lLlL'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['PpPp', 'pqpq', 'GgGg', 'LlLl', 'lVlV', 'GgGg', 'pPpP', '.q.q', '....', '....', '....', '....'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['.M..', 'mMmN', 'NmNm'], y=9)
    f.map('f', ['.PP.', 'mYYN', 'NmNm'], y=9)
    f.map('u', ['mmmm', 'mNNm', 'mNNm', 'mmmm'])
    wings(s, 'petal', shape='wing', lining='lilac', edge='gold')


o = c.build('between_orangery', (25, 15, 19), 'somebody in the uncounted world grew oranges under glass because the light was good',
            floor='cherry_planks', tile='cc:lilac_stone', dew='cc:dew_glass', glass='pink_stained_glass', glass2='white_stained_glass', post='stripped_cherry_log[axis=y]', beam='stripped_cherry_log[axis=x]', rib='stripped_cherry_log[axis=z]', gold='gold_block', soil='rooted_dirt', box='cherry_trapdoor[facing=north,open=true]',
            trunk='jungle_log[axis=y]', leaf='azalea_leaves[persistent=true]', bloom='flowering_azalea_leaves[persistent=true]', fruit='orange_glazed_terracotta', lamp='ochre_froglight[axis=y]', water='water', table='cherry_slab[type=top]', seat='cherry_stairs[facing=north]', seat2='cherry_stairs[facing=south]', cup='potted_pink_tulip', grass='grass_block', petals='pink_petals[flower_amount=4]')
o.fill(0, 0, 0, 24, 0, 18, 'grass').fill(2, 0, 2, 22, 0, 16, ['tile', 'tile', 'dew']).fill(4, 0, 8, 20, 0, 10, 'floor')
for x in (2, 7, 12, 17, 22):
    o.fill(x, 1, 2, x, 6, 2, 'post').fill(x, 1, 16, x, 6, 16, 'post')
    o.arc(x, 6, 9, 7, 0, 180, 'rib', axis='x')
for x in range(3, 22):
    if x % 5 != 2:
        for z in (2, 16):
            o.fill(x, 1, z, x, 1, z, 'tile').fill(x, 2, z, x, 6, z, 'glass' if (x + z) % 3 else 'glass2')
        for a in range(0, 181, 4):
            y, z = 6 + 7 * math.sin(math.radians(a)), 9 + 7 * math.cos(math.radians(a))
            if o.empty(x, int(round(y)), int(round(z))):
                o.set(x, y, z, 'glass2' if a % 12 else 'glass')
for x in (2, 22):
    for z in range(3, 16):
        top = 6 + int(math.sqrt(max(0, 49 - (z - 9) ** 2)))
        o.fill(x, 1, z, x, top - 1, z, 'glass' if z % 3 else 'glass2')
    o.fill(x, 1, 8, x, 4, 10, 'air').fill(x, 5, 8, x, 5, 10, 'gold')
for x, z in ((5, 5), (10, 5), (15, 5), (19, 5), (5, 13), (10, 13), (15, 13), (19, 13)):
    o.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, 'soil').fill(x, 2, z, x, 4, z, 'trunk').ball(x, 6, z, 2, ['leaf', 'bloom', 'leaf'])
    for dx, dy, dz in ((1, 5, 1), (-1, 6, -1), (1, 7, -1)):
        o.set(x + dx, dy, z + dz, 'fruit')
o.fill(11, 0, 8, 13, 0, 10, 'water').set(12, 0, 9, 'lamp')
o.set(8, 1, 9, 'table').set(8, 2, 9, 'cup').set(8, 1, 8, 'seat').set(8, 1, 10, 'seat2').set(16, 1, 9, 'table').set(16, 1, 8, 'seat').set(16, 1, 10, 'seat2')
o.litter(0, 0, 24, 18, 'petals', 0.16).loot(16, 2, 9, 'east', kind='barrel').loot(4, 1, 9, 'east')

m = c.build('between_moon_bridge', (33, 14, 15), 'a bridge in the uncounted world that goes over water it did not need to cross',
            plank='cherry_planks', rail='cherry_fence', rib='stripped_cherry_log[axis=x]', stone='cc:lilac_stone', dew='cc:dew_glass', water='water', grass='grass_block', moss='moss_block', lily='lily_pad', lamp='pearlescent_froglight[axis=y]', lant='soul_lantern[hanging=true]', post='stripped_cherry_log[axis=y]', roof='pink_wool', roof2='magenta_wool', gold='gold_block', petals='pink_petals[flower_amount=3]', leaf='cherry_leaves[persistent=true]', slab='cherry_slab[type=bottom]')
for x in range(33):
    for z in range(15):
        d = ((x - 16) / 14.5) ** 2 + ((z - 7) / 6.4) ** 2
        if d < 1:
            m.set(x, 0, z, 'water')
            if (x * 7 + z * 3) % 17 == 0 and abs(z - 7) > 2:
                m.set(x, 1, z, 'lily')
        elif d < 1.35:
            m.set(x, 0, z, 'stone' if (x + z) % 4 else 'dew')
        else:
            m.set(x, 0, z, 'grass' if (x + z) % 5 else 'moss')
for x in range(2, 31):
    y = 1 + 7 * math.sin(math.pi * (x - 2) / 28)
    for z in range(5, 10):
        m.set(x, y, z, 'plank')
    m.set(x, y + 1, 5, 'rail').set(x, y + 1, 9, 'rail').set(x, y - 1, 5, 'rib').set(x, y - 1, 9, 'rib')
    if x % 7 == 2:
        m.set(x, y + 2, 5, 'lamp').set(x, y + 2, 9, 'lamp')
m.fill(13, 8, 5, 13, 11, 5, 'post').fill(19, 8, 5, 19, 11, 5, 'post').fill(13, 8, 9, 13, 11, 9, 'post').fill(19, 8, 9, 19, 11, 9, 'post')
m.fill(11, 12, 3, 21, 12, 11, 'roof').fill(13, 13, 5, 19, 13, 9, 'roof2').set(16, 13, 7, 'gold').set(16, 11, 7, 'lant')
m.litter(0, 0, 32, 14, 'petals', 0.2).loot(16, 9, 9, 'north', kind='barrel')

g = c.build('between_bandstand', (27, 12, 27), 'a garden in the uncounted world laid out for hearing the wind in, with one chair',
            stone='cc:lilac_stone', dew='cc:dew_glass', grass='grass_block', path='cherry_planks', post='stripped_cherry_log[axis=y]', chime='amethyst_cluster[facing=down]', block='amethyst_block', hedge='flowering_azalea_leaves[persistent=true]', hedge2='cherry_leaves[persistent=true]', water='water', lamp='pearlescent_froglight[axis=y]', gold='gold_block', roof='pink_wool', roof2='white_wool', chair='cherry_stairs[facing=south]', petals='pink_petals[flower_amount=4]', tulip='pink_tulip', tulip2='white_tulip', bell='allium', chain='iron_chain[axis=y]')
g.disc(13, 0, 13, 13, 'grass').disc(13, 0, 13, 11, 'stone', inner=10).disc(13, 0, 13, 7, 'water', inner=6).disc(13, 0, 13, 4.4, 'path').fill(12, 0, 0, 14, 0, 26, 'path').fill(0, 0, 12, 26, 0, 14, 'path')
for a in range(0, 360, 10):
    x, z = 13 + 12 * math.cos(math.radians(a)), 13 + 12 * math.sin(math.radians(a))
    if a % 90 > 10 and a % 90 < 80:
        g.set(x, 1, z, 'hedge' if a % 20 else 'hedge2').set(x, 2, z, 'hedge2' if a % 30 else 'hedge')
for a in range(0, 360, 45):
    x, z = 13 + 4 * math.cos(math.radians(a)), 13 + 4 * math.sin(math.radians(a))
    g.fill(int(round(x)), 1, int(round(z)), int(round(x)), 6, int(round(z)), 'post')
for i, role in enumerate(('roof', 'roof2', 'roof', 'roof2')):
    g.disc(13, 7 + i, 13, 5.4 - i * 1.5, role)
g.set(13, 11, 13, 'gold').fill(13, 5, 13, 13, 6, 13, 'chain').set(13, 4, 13, 'lamp')
for x, z in ((11, 11), (15, 11), (11, 15), (15, 15)):
    g.set(x, 6, z, 'block').set(x, 5, z, 'chime')
g.set(13, 1, 14, 'chair')
for role, share, seed in (('tulip', 0.1, 3), ('tulip2', 0.1, 4), ('bell', 0.08, 5), ('petals', 0.2, 6)):
    g.litter(2, 2, 24, 24, role, share, seed=seed)
g.fill(12, 1, 0, 14, 1, 10, 'air').fill(12, 1, 16, 14, 1, 26, 'air').fill(0, 1, 12, 9, 1, 14, 'air').fill(17, 1, 12, 26, 1, 14, 'air')
g.note(13, 1, 11, 'A Page', ' ', 'It is blank.\n\nIt is a very good page.', facing='south').loot(16, 1, 13, 'west')
