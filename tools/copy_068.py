"""Copy 68, The Surface: ankle deep water to the horizon over a thin clear skin. Silver, steel blue and the warm yellow of a window that is lit
for nobody. Everything that matters hangs under the water."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('68')
c.world(sky=0xCAD9E6, fog=0xDCE7F0, clouds=0xF4F8FC, cloud_height=300, fog_end=380, sun_at=76, daylight=0.9, stars=0.0, sunlight=0xFFF3DC, light=0x2A3444,
        music='minecraft:music.game', mood='minecraft:ambient.underwater.loop', particle='end_rod', chance=0.0015)
c.biome('mirror_city', grass=0xB8C8D8, water=0xA8C8DC, sky=0xC6D8E8, fog=0xDAE6F0, particle='end_rod', chance=0.002, temp=0.5)
c.biome('hanging_wood', grass=0xB4CCC0, foliage=0xC8DAD0, water=0x9CC4D0, sky=0xC8DAE4, fog=0xD6E6EA, particle='white_ash', chance=0.003, temp=0.5)
c.biome('under_hills', grass=0xC8D4DC, water=0xB0CCE0, sky=0xCCDAEA, fog=0xDDE8F2, fog_end=300, particle='snowflake', chance=0.004, temp=0.2)
c.biome('colonnade', grass=0xD0D8E0, water=0xB8D0E4, sky=0xD0DEEA, fog=0xE2ECF4, particle='end_rod', chance=0.003, temp=0.5)

c.ground('hung_brick', 'brick', 0x56627A, accent=0x2E3646, second=0x9AA6BC)
c.ground('still_slate', 'strata', 0x6E7C90, accent=0x93A4B8, second=0x4A5568)
c.ground('window_lit', 'grid', 0xF0D488, accent=0x6A5A3A, second=0xFFF2C0)
c.ground('silver_floor', 'tile', 0xD6E0EA, accent=0xA4B4C6, second=0xF4F8FC)
c.ore('reflectite', 0xC8DCF0, 'flake', 'flakes', 'plate', host='still_slate')
c.ore('meniscus', 0x8ED4F0, 'ring', 'curl', 'disc', host='hung_brick')
c.ore('stillsilver', 0xEEF2F8, 'cube', 'block', 'ingot', host='still_slate')
c.ore('underlight', 0xFFE79A, 'eye', 'beads', 'gem', host='deepslate')
def _hand():
    """A raised open hand, palm out, the way you wave to somebody a long way off."""
    g = [['.'] * 16 for _ in range(15)]
    for x, top in ((3, 2), (5, 0), (7, 0), (9, 1)):
        for y in range(top, 8):
            g[y][x], g[y][x + 1] = '1', '2'
    for y in range(7, 13):
        for x in range(2, 12):
            g[y][x] = '1' if x < 5 else '2' if x < 8 else '3'
    for y in range(11, 15):
        for x in range(4, 10):
            g[y][x] = '3' if x > 6 else '2'
    for i in range(4):
        g[8 - i // 1][1 - i // 3] = '2'
        g[8 - i][2 - (i > 1)] = '1'
        g[7 - i // 2][0] = '2' if i > 1 else '.'
    return [''.join(r) for r in g]


c.icon('still_hand', 0xCCDCEC, _hand())
c.food('wading_bread', 'loaf', 0xC8A474, a=0xE4C898, b=0x8E6A44, c=0x5A4028)
c.food('meniscus_cordial', 'flask', 0x8ED4F0, a=0xCDEBFA, b=0x4E94B8, c=0xE8F4FA)

mirror = c.mat('c68_mirror', 'metal', 0xDCE6F0)
silver = c.mat('c68_silver', 'metal', 0xA2B2C6)
dusk = c.mat('c68_dusk', 'satin', 0x2C3856)
gold = c.mat('c68_gold', 'metal', 0xE2C472)
glass = c.mat('c68_glass', 'crystal', 0xB8DCF0)
glow = c.mat('c68_light', 'energy', 0xFFEBB0)


@model('waterline', grip=(8, 1), motion='greatsword')
def waterline(m):
    """One blade that is its own reflection: bright below the line and dark above it, with a lit gold seam where they meet."""
    haft(m, -6, 4, 1.8, dusk, silver, [(-5, -3), (0, 2)], cap=gold)
    m.box(4.6, 4, 7, 11.4, 5.4, 9, silver)
    m.box(6.6, 5.4, 7.2, 9.4, 17, 8.8, mirror)
    m.box(6.2, 17, 7.0, 9.8, 18.2, 9.0, gold, glow=True)
    m.box(6.6, 18.2, 7.2, 9.4, 28, 8.8, dusk)
    m.cone(8, 28, 31, 1.5, 0.2, dusk, steps=3)
    m.box(5.4, 4.6, 7.2, 6.6, 8.6, 8.8, mirror)
    m.box(9.4, 4.6, 7.2, 10.6, 8.6, 8.8, dusk)


@model('true_drop', grip=(8, 6), motion='polearm')
def true_drop(m):
    """A long shaft with a plumb bob hung off the heel and a point at the other end that is the bob upside down."""
    m.box(7.2, -10, 7.2, 8.8, 24, 8.8, dusk)
    for y in (-6, 2, 10, 18):
        m.box(6.8, y, 6.8, 9.2, y + 1, 9.2, silver)
    m.cone(8, -15, -10, 0.3, 2.2, mirror, steps=4)
    m.box(7.7, -12, 7.7, 8.3, -9, 8.3, gold)
    m.cone(8, 24, 25.4, 2.4, 2.4, silver, steps=1)
    m.crystal(8, 25.4, 31, 2.0, mirror, tip=0.4)
    m.box(7.6, 6, 7.6, 8.4, 22, 8.4, glow, glow=True)


bow('skipstone_bow', mirror, dusk, silver, accent=gold, glow=glow, length=36, style='recurve', string='white_wool')


@model('looking_glass', grip=(8, 2), motion='staff')
def looking_glass(m):
    """A staff that holds a round mirror up in a ring, set a little off the vertical so it always shows something else."""
    haft(m, -10, 14, 1.4, dusk, silver, [(-9, -7), (2, 4)], cap=silver)
    m.box(5.2, 14, 7, 10.8, 15.4, 9, silver)
    m.box(4.2, 16, 7.5, 11.8, 27, 8.5, mirror)
    m.box(3.2, 17.2, 7.5, 12.8, 25.8, 8.5, mirror)
    m.ring(8, 21.5, 5.8, 1.0, 1.4, silver, segs=14)
    m.box(7.2, 27, 7.2, 8.8, 29, 8.8, gold)
    m.box(7.5, 19.5, 7.8, 8.5, 23.5, 8.2, glow, glow=True)


@model('meniscus_maul', grip=(8, 0), motion='hammer')
def meniscus_maul(m):
    """A head cut like the curve water makes against glass: a lens, wide in the middle and drawn out to both ends."""
    haft(m, -8, 14, 1.8, dusk, silver, [(-7, -5), (8, 10)], cap=silver)
    m.cone(8, 14, 19.5, 1.6, 7.0, mirror, steps=8, facets=16)
    m.cone(8, 19.5, 25, 7.0, 1.6, mirror, steps=8, facets=16)
    m.cone(8, 19, 20, 7.5, 7.5, gold, steps=1, facets=16)
    m.box(7.2, 25, 7.2, 8.8, 27.6, 8.8, silver)
    m.box(7.5, 15, 7.5, 8.5, 24, 8.5, glow, glow=True)


pickaxe('dowsing_pick', mirror, 'wood_dark_oak', silver, accent=gold, glow=glow, length=22, style='mattock')
toolaxe('hanging_axe', mirror, 'wood_dark_oak', silver, accent=gold, length=22, style='felling')
shovel('skimming_spade', mirror, 'wood_dark_oak', silver, length=25, style='square')
hoe('still_hoe', silver, 'wood_dark_oak', gold, length=24, style='sickle')
fishing_rod('plumb_rod', 'wood_dark_oak', silver, gold, accent=glow, length=36, style='plain')


@model('pocket_puddle', kind='block')
def pocket_puddle(m):
    m.cone(8, 1, 3, 3.4, 4.6, glass, steps=2, facets=12)
    m.cone(8, 3, 9, 4.6, 3.2, glass, steps=3, facets=12)
    m.box(5, 3.4, 5, 11, 7, 11, glass)
    m.cone(8, 3.4, 6, 3.6, 3.6, mirror, steps=1, facets=12)
    m.box(6.8, 9, 6.8, 9.2, 10.4, 9.2, silver)
    m.box(7.4, 4, 7.4, 8.6, 5, 8.6, glow, glow=True)


@model('second_penny', kind='block')
def second_penny(m):
    m.cone(8, 1, 1.8, 4.6, 4.6, silver, steps=1, facets=14)
    m.cone(8, 1.8, 2.6, 4.2, 4.2, mirror, steps=1, facets=14)
    m.cone(8, 6, 6.8, 4.6, 4.6, dusk, steps=1, facets=14)
    m.cone(8, 6.8, 7.6, 4.2, 4.2, gold, steps=1, facets=14)
    m.box(7.6, 2.6, 7.6, 8.4, 6, 8.4, glow, glow=True)


@model('hand_mirror', kind='block')
def hand_mirror(m):
    m.box(7.2, 1, 7.2, 8.8, 7, 8.8, gold)
    m.box(7, 6.6, 7, 9, 7.8, 9, silver)
    m.box(3.4, 7.8, 7.4, 12.6, 15, 8.6, silver)
    m.box(4.2, 8.4, 7.6, 11.8, 14.4, 8.8, mirror)
    m.box(2.6, 9.2, 7.4, 13.4, 13.6, 8.6, silver)
    m.box(7.4, 10.4, 8.7, 8.6, 12, 9.0, glow, glow=True)


@model('mirrorplate_helmet', kind='worn', gui=ICON_VIEW)
def mirrorplate_helmet(m):
    """No face at all: a smooth oval of mirror with one fine gold line across it where the water would be."""
    m.box(2.0, 2.6, 2.0, 14.0, 13.6, 14.0, mirror)
    m.box(3.2, 13.6, 3.2, 12.8, 14.8, 12.8, mirror)
    m.box(1.6, 7.8, 1.6, 14.4, 8.8, 14.4, gold)
    m.box(1.8, 2.2, 1.8, 14.2, 3.6, 14.2, dusk)
    m.box(4.4, 3.6, 1.4, 11.6, 7.4, 1.8, dusk)
    m.box(6.4, 14.8, 6.4, 9.6, 15.6, 9.6, silver)


@model('mirrorplate_chestplate', kind='worn', gui=ICON_VIEW)
def mirrorplate_chestplate(m):
    """Overlapping plates above a gold line and the same plates upside down and dark below it, with a pauldron over and under on each side."""
    m.box(4, 2.6, 5.4, 12, 13, 10.6, dusk)
    for i in range(3):
        m.box(3.6 - i * 0.0, 8.8 + i * 1.4, 5.0, 12.4, 10.0 + i * 1.4, 11.0, mirror)
    m.box(3.4, 8.0, 4.8, 12.6, 8.8, 11.2, gold)
    for i in range(3):
        m.box(3.8, 6.8 - i * 1.4, 5.0, 12.2, 8.0 - i * 1.4, 11.0, silver)
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        m.box(x0, 9.6, 4.6, x1, 14.2, 11.4, mirror)
        m.box(x0, 4.8, 4.6, x1, 9.0, 11.4, dusk)
        m.box(x0 - 0.2, 8.6, 4.4, x1 + 0.2, 9.8, 11.6, gold)


icons('mirrorplate', pieces=('leggings', 'boots'), main=mirror, trim=silver, dark=dusk, accent=gold, lit=glow, legs='full', boots='tall')

# The cape: a long pane that narrows to a point, a reflection of a hill. Paint on the same 10 by 20 as the other wings.
copykit.armor_tool.WING_SHAPES['pane'] = [('#' * max(2, 10 - (y * 8) // 19)).ljust(10, '.') for y in range(20)]

UP = str.maketrans('MmnNL', 'DdeEL')


def reflected(up, width, line, height):
    """Rows for a face: the pattern above a gold line and the same pattern flipped over and darkened below it."""
    rows = []
    for y in range(height):
        if y == line:
            rows.append('L' * width)
        elif y < line:
            rows.append(up[y % len(up)])
        else:
            src = line - (y - line)
            rows.append(up[src].translate(UP) if src >= 0 else 'E' * width)
    return rows


@armor('mirrorplate')
def mirrorplate(s):
    """A smooth face with nothing on it, plates that overlap like scales above a gold line and the same plates upside down and dark below it,
    and a long pane of a cape behind that narrows to a point."""
    s.ramp('mir', ['FFFFFF', 'DCE8F2', '9EB6CC', '5E7894'], 'MmnN')
    s.ramp('dusk', ['4A5C80', '34425F', '222C46', '121A2E'], 'DdeE')
    s.ramp('gold', ['FFF0B8', 'E4C474', 'A8843C'], 'LlK')
    s.dot('X', 0xFFF2C8)

    h = s.head
    h.shade('mir')
    head_up = ['mMMMMMMm', 'MMMMMMMM', 'MMmMMmMM', 'MMMMMMMM', 'MmMMMMmM']
    for face in 'rlb':
        h.map(face, reflected(head_up, 8, 5, 8))
    h.map('t', ['mMMMMMMm'] + ['MMMMMMMM'] * 6 + ['mMMMMMMm'])
    h.map('f', reflected(head_up, 8, 5, 8))

    b = s.body
    b.shade('mir')
    plates = ['MMMMMMMM', 'MmmMMmmM', 'mnmmnmmn', 'MMMMMMMM', 'MmmMMmmM', 'mnnmmnnm']
    b.map('f', reflected(plates, 8, 6, 12))
    b.map('b', reflected(['MMMMMMMM', 'MmMMMMmM', 'MMMmmMMM', 'MmMMMMmM', 'MMMMMMMM', 'mMMMMMMm'], 8, 6, 12))
    for face in 'rl':
        b.map(face, reflected(['MMMM', 'MmmM', 'mnnm', 'MMMM', 'MmmM', 'mnnm'], 4, 6, 12))
    b.map('t', ['KlllllllK'[:8]] + ['MMMMMMMM'] * 3)
    a = s.arm
    a.shade('mir')
    for face in 'frbl':
        a.map(face, reflected(['MMMM', 'MmmM', 'mnnm', 'MMMM', 'MmmM'], 4, 5, 12))
    a.map('t', ['LlLl', 'MMMM', 'MMMM', 'DDDD'])
    w = s.waist
    w.shade('dusk')
    for face in 'fb':
        w.map(face, ['LLLLLLLL', 'dDDddDDd', 'DdXXdDdD', 'dDDddDDd', 'DDDDDDDD', 'EEEEEEEE'], y=6)
    for face in 'rl':
        w.map(face, ['LLLL', 'dDDd', 'DddD', 'dDDd', 'DDDD', 'EEEE'], y=6)
    g = s.leg
    g.shade('mir')
    for face in 'frbl':
        g.map(face, reflected(['MMMM', 'MmmM', 'mnnm', 'MmmM', 'mnnm'], 4, 5, 12))
    f = s.foot
    f.shade('dusk')
    for face in 'frbl':
        f.map(face, ['LLLL', 'dDDd', 'DddD', 'dDDd', 'DDDD', 'EEEE'], y=6)
    f.map('f', ['LLLL', 'dXXd', 'DddD', 'dDDd', 'DDDD', 'EEEE'], y=6)
    f.map('u', ['EEEE', 'EddE', 'EddE', 'EEEE'])

    wings(s, 'mir', 'pane', lining='dusk', edge='gold')
    k = s.wing
    for y in range(20):
        width = max(2, 10 - (y * 8) // 19)
        for x in range(width):
            if y < 9:
                ch = 'M' if (x + y) % 3 else 'm'
            elif y == 9:
                ch = 'L'
            else:
                ch = 'D' if (x + y) % 3 else 'd'
            k.put('b', x, y, ch)
            k.put('f', 9 - x, y, 'D' if y < 9 else 'M' if y > 9 else 'L')


# Who is in the water.

@humanoid('surface_wader')
def wader(s):
    """Somebody in a wet grey coat, standing still in water that does not move, one arm up in a wave that never comes down. The face is a smooth mirror."""
    s.ramp('coat', ['8A9AB0', '66768E', '465670', '2A3650'], 'CcdD')
    s.ramp('mir', ['FFFFFF', 'DCE8F2', '9EB6CC', '5E7894'], 'MmnN')
    s.ramp('skin', ['DCE4EC', 'B4C0CC', '8896A8'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 0, 8, 8, 11, 'N').hline('f', 8, 0, 7, 'M')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['____', '____', '____', '____', '____', '____', '____', '____', 'NNNN', 'nnnn', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('mir')
    s.head.rect('f', 0, 4, 7, 4, 'N')
    k = s.kit
    k.at(-5.9, 0.6, 0, 2.2, 9.4, 2.2, '8896A8', rot=('z', 5))
    k.at(-6.3, 6.6, 0, 3.2, 3.6, 1.6, 'DCE4EC', rot=('z', 5))
    k.at(0, -1.0, 0, 9, 0.5, 9, 'CDE0EC')


@humanoid('surface_glint')
def glint(s):
    """A long thin figure that stands on its own reflection, with a round mirror held out in front of it to catch the sun and put it in your eyes."""
    s.ramp('suit', ['C6D2E0', '9EAEC2', '6E7E96', '3C4A62'], 'SsuU')
    s.ramp('mir', ['FFFFFF', 'DCE8F2', '9EB6CC', '5E7894'], 'MmnN')
    s.ramp('gold', ['FFF0B8', 'E4C474', 'A8843C'], 'LlK')
    s.cover('suit')
    s.body.vline('f', 3, 0, 11, 'U').vline('f', 4, 0, 11, 'U').rect('f', 0, 5, 8, 5, 'L')
    s.arm.shade('suit', tone=1)
    s.leg.shade('suit', tone=2)
    s.head.shade('mir')
    s.head.rect('f', 0, 3, 7, 3, 'L')
    k = s.kit
    k.at(7.4, -3.2, 2.4, 6.0, 6.0, 0.7, 'DCE8F2', rot=('z', 12))
    k.at(7.4, -3.2, 2.0, 7.2, 7.2, 0.5, 'A8843C', rot=('z', 12))
    k.at(0, 6.0, 0, 11, 0.7, 11, '9EAEC2')
    k.at(0, 7.2, 0, 3, 1.6, 3, 'DCE8F2')


@humanoid('surface_underhand')
def underhand(s):
    """What stands behind a reflection: a dark upside-down coat with the colours reversed, and a hand too large for it raised over one shoulder."""
    s.ramp('coat', ['34425F', '222C46', '161E34', '0C1222'], 'CcdD')
    s.ramp('mir', ['FFFFFF', 'DCE8F2', '9EB6CC', '5E7894'], 'MmnN')
    s.ramp('gold', ['FFF0B8', 'E4C474', 'A8843C'], 'LlK')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 1, 'M').hline('f', 2, 0, 7, 'L').rect('f', 0, 9, 8, 11, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['MMMM', 'MmmM', 'LLLL', '____', '____', '____', '____', '____', '____', '____', 'MMMM', 'mmmm'])
    s.leg.shade('coat', tone=2)
    s.head.shade('mir')
    s.head.rect('f', 0, 4, 7, 4, 'L')
    k = s.kit
    k.at(-5.4, 1.0, 0, 2.4, 8.0, 2.4, '5E7894', rot=('z', 4))
    k.at(-5.6, 7.2, 0, 4.4, 4.6, 2.8, 'DCE8F2', rot=('z', 4))
    for i in range(4):
        k.at(-7.0 + i * 1.5, 11.2, 0, 0.9, 3.4, 1.2, 'DCE8F2')


# Where they stood. The skin is at the height written after each name. Above it is a little and below it is the rest.
# Roles are blocks, and 'floor' under the skin is the floor of the hanging part. The ladder spine carries people between the two.

def chequer(b, cx, y, cz, radius, one, two, inner=0):
    for x in range(int(cx - radius) - 1, int(cx + radius) + 2):
        for z in range(int(cz - radius) - 1, int(cz + radius) + 2):
            d = math.hypot(x - cx, z - cz)
            if d <= radius + 0.3 and (not inner or d > inner - 0.5):
                b.set(x, y, z, one if (x + z) % 2 == 0 else two)
    return b


def windows(b, y0, y1, every=2, sectors=14, cx=11, cz=11, role='brick', lit='win'):
    for (x, y, z), was in list(b.grid.items()):
        if was == role and y0 <= y <= y1:
            sector = int((math.atan2(z - cz, x - cx) + math.pi) / (math.tau / sectors))
            if sector % every == 0:
                b.set(x, y, z, lit)
    return b


def spine(b, x, z, y0, y1, wall, ladder):
    """A ladder up a pillar, with the pillar behind it."""
    for y in range(y0, y1 + 1):
        b.set(x, y, z, ladder)
        b.set(x, y, z + 1, wall)
    return b


def mirrored(b, x, y, z, low, high, base, top):
    """A thing and its image: the first on the floor at base and the second hung from the ceiling block at top, as far under it."""
    b.set(x, y, z, low)
    b.set(x, top - 1 - (y - base), z, high)
    return b


def raise_dais(b, sink):
    """Lifts everything over the skin by one block, so the dry floor stands level with the water and the water cannot run onto it. Where
    the skin is bare glass the water goes back over it as still water, as it is outside."""
    b.use(water='water')
    old = dict(b.grid)
    b.grid = {}
    for (x, y, z), role in old.items():
        if y < sink:
            b.grid[(x, y, z)] = role
        elif y == sink:
            b.grid[(x, y, z)] = role
            b.grid[(x, y + 1, z)] = 'water' if role == 'skin' else role
        else:
            b.grid[(x, y + 1, z)] = role
    b.size = (b.size[0], b.size[1] + 1, b.size[2])
    for mark in b.loots + b.notes + b.stands:
        if mark['pos'][1] > sink:
            mark['pos'][1] += 1
    for zone in b.zones.values():
        box = zone['box']
        if box[1] > sink:
            box[1] += 1
        if box[4] > sink:
            box[4] += 1
    return b


COMMON = dict(brick='cc:hung_brick', slate='cc:still_slate', win='cc:window_lit', floor='cc:silver_floor', skin='glass', tint='tinted_glass', pane='glass_pane',
              bars='iron_bars', end='end_rod[facing=up]', endd='end_rod[facing=down]', lamp='lantern', hang='lantern[hanging=true]', sea='sea_lantern',
              ladder='ladder[facing=north]', quartz='smooth_quartz', pillar='quartz_pillar[axis=y]', head='chiseled_quartz_block', chain='iron_chain[axis=y]',
              slab='quartz_slab[type=bottom]', slabt='quartz_slab[type=top]', shelf='chiseled_bookshelf[facing=south]', shelfn='chiseled_bookshelf[facing=north]',
              books='bookshelf', carpet='light_blue_carpet', carpet2='white_carpet', barrel='barrel[facing=up]')

post = c.build('surface_waving_post', (25, 32, 25), 'the signal post where the crew waved at the people in the water, and the room under it that the people in the water kept ready for them',
               **COMMON, wood='pale_oak_log[axis=y]', beam='pale_oak_log[axis=x]', plank='pale_oak_planks', roof='pale_oak_slab[type=bottom]', bell='bell[attachment=floor,facing=north]',
               lect='lectern[facing=north]', desk='pale_oak_slab[type=bottom]', deskt='pale_oak_slab[type=top]', chair='pale_oak_stairs[facing=east,half=bottom]',
               chairt='pale_oak_stairs[facing=east,half=top]', glow='shroomlight')
# Under the skin: a hanging hut, wide where it hangs and drawn down to a point, with its floor 8 up from the tip and its ceiling the skin itself.
for y in range(0, 7):
    post.disc(12, y, 12, 1 + y * 1.45, 'brick')
post.disc(12, 7, 12, 10.2, 'floor')
chequer(post, 12, 7, 12, 10.2, 'floor', 'slate')
post.tower(12, 8, 14, 12, 10, 'brick', inside='air')
windows(post, 9, 12, every=2, sectors=16, cx=12, cz=12)
post.disc(12, 15, 12, 10.2, 'brick')
post.fill(0, 16, 0, 24, 16, 24, 'skin')
for i in range(8):
    a = i * math.pi / 4 + 0.39
    post.set(12 + 9 * math.cos(a), 8, 12 + 9 * math.sin(a), 'lamp')
    post.set(12 + 9 * math.cos(a), 14, 12 + 9 * math.sin(a), 'hang')
# Furniture in pairs: the table on the floor and the same table on the ceiling above it, with its chairs on top of the chairs.
for x0 in (6, 17):
    for x in range(x0, x0 + 3):
        mirrored(post, x, 8, 8, 'desk', 'deskt', 8, 15)
        mirrored(post, x, 8, 16, 'desk', 'deskt', 8, 15)
    mirrored(post, x0 + 1, 8, 9, 'chair', 'chairt', 8, 15)
    mirrored(post, x0 + 1, 8, 15, 'chair', 'chairt', 8, 15)
post.fill(11, 8, 8, 13, 8, 8, 'carpet').fill(11, 8, 16, 13, 8, 16, 'carpet')
for x in (5, 19):
    post.fill(x, 8, 11, x, 10, 13, 'shelf' if x == 5 else 'shelfn')
post.fill(12, 8, 9, 12, 8, 11, 'carpet2')
post.set(11, 8, 12, 'lect')
# Over the skin: a wide dry floor, a shelter with a bell in it, a mast with its arm up and a ring of lamps.
chequer(post, 12, 16, 12, 11.3, 'floor', 'quartz')
post.disc(12, 16, 12, 11.3, 'brick', inner=10.3)
for sx, sz in ((4, 5), (8, 5), (4, 9), (8, 9)):
    post.fill(sx, 17, sz, sx, 20, sz, 'wood')
post.fill(3, 21, 4, 9, 21, 10, 'roof').fill(4, 22, 5, 8, 22, 9, 'roof').set(6, 17, 7, 'bell')
post.fill(6, 21, 7, 6, 21, 7, 'plank').set(6, 20, 7, 'chain')
post.fill(17, 17, 15, 17, 27, 15, 'wood').fill(18, 27, 15, 22, 27, 15, 'beam')
post.fill(18, 24, 15, 20, 24, 15, 'beam').fill(22, 28, 15, 22, 29, 15, 'bars').set(23, 29, 15, 'end')
post.set(17, 28, 15, 'head').set(17, 29, 15, 'end')
for a in range(0, 360, 60):
    post.set(12 + 10 * math.cos(math.radians(a)), 17, 12 + 10 * math.sin(math.radians(a)), 'end').set(12 + 10 * math.cos(math.radians(a)), 18, 12 + 10 * math.sin(math.radians(a)), 'sea')
spine(post, 12, 12, 8, 17, 'brick', 'ladder')
post.set(11, 17, 12, 'brick').set(13, 17, 12, 'brick').set(11, 17, 11, 'brick').set(13, 17, 11, 'brick')
post.litter(3, 3, 21, 21, 'carpet2', 0.02, y=8).decay(0.05, roles=['win', 'pane'])
post.loot(7, 8, 12, 'east').loot(18, 8, 12, 'west', kind='barrel')
post.stand(12, 8, 5, yaw=0, look='mirrorplate')
post.note(12, 9, 8, 'Signal Log, Post 2', 'Day 1. There are people in the water. They stand where our reflections should be. They wave. Hendry waved back to be polite.',
          'Day 6. Eleven of them now. They are better dressed than we are and always one wave behind. Hendry says that is manners.', facing='south')
raise_dais(post, 16)

count = c.build('surface_counting_house', (23, 46, 23), 'the tally room, a tower that was counted into the water from the top down until the count was one over',
                **COMMON, glow='shroomlight', desk='dark_oak_slab[type=bottom]', deskt='dark_oak_slab[type=top]', lect='lectern[facing=east]', copper='waxed_exposed_cut_copper',
                coppert='waxed_oxidized_cut_copper', chairs='dark_oak_stairs[facing=west,half=bottom]', chairst='dark_oak_stairs[facing=west,half=top]')
for y in range(0, 35):
    rad = 2.6 + 8.9 * y / 34.0
    count.disc(11, y, 11, rad, 'brick', inner=0 if y < 6 else max(1.0, rad - 1.3))
FLOORS = (6, 14, 22, 30)
for fy in FLOORS:
    rad = 2.6 + 8.9 * fy / 34.0 - 1.3
    chequer(count, 11, fy, 11, rad, 'floor', 'slate')
    windows(count, fy + 2, fy + 4, every=2, sectors=16)
    count.set(11, fy, 11, 'air')
    for a in range(0, 360, 45):
        r2 = rad - 1.2
        count.set(11 + r2 * math.cos(math.radians(a)), fy + 1, 11 + r2 * math.sin(math.radians(a)), 'lamp')
        count.set(11 + r2 * math.cos(math.radians(a + 22)), (fy + 7) if fy < 30 else 33, 11 + r2 * math.sin(math.radians(a + 22)), 'hang')
    for k in range(-3, 4):
        if abs(k) > 0 and fy < 30:
            count.set(11 + k * 1.0, fy + 1, 11 - 4, 'desk')
            count.set(11 + k * 1.0, (fy + 7) if fy < 30 else 33, 11 - 4, 'deskt')
    for a in (200, 240, 280, 320, 160):
        r2 = rad - 0.6
        count.set(11 + r2 * math.cos(math.radians(a)), fy + 1, 11 + r2 * math.sin(math.radians(a)), 'shelf')
        count.set(11 + r2 * math.cos(math.radians(a)), fy + 2, 11 + r2 * math.sin(math.radians(a)), 'shelf')
        count.set(11 + r2 * math.cos(math.radians(a)), (fy + 6) if fy < 30 else 32, 11 + r2 * math.sin(math.radians(a)), 'shelf')
spine(count, 11, 11, 7, 36, 'brick', 'ladder')
for fy in FLOORS:
    count.set(11, fy, 11, 'ladder').set(11, fy, 12, 'brick')
count.fill(0, 34, 0, 22, 34, 22, 'skin')
count.disc(11, 34, 11, 9.8, 'brick')
chequer(count, 11, 34, 11, 9.2, 'floor', 'quartz')
count.set(11, 34, 11, 'ladder').set(11, 35, 11, 'ladder').set(11, 34, 12, 'brick').set(11, 35, 12, 'brick').set(11, 36, 12, 'brick')
count.set(10, 35, 11, 'brick').set(12, 35, 11, 'brick').set(10, 35, 12, 'brick').set(12, 35, 12, 'brick')
# On top: a tally post with a notch for each of them, a plaque on a lectern and the lamps that stand over the lamps below.
count.fill(15, 35, 6, 15, 44, 6, 'bars').fill(14, 37, 6, 16, 37, 6, 'copper').fill(14, 40, 6, 16, 40, 6, 'copper').fill(14, 43, 6, 16, 43, 6, 'coppert')
count.set(15, 45, 6, 'end')
count.set(6, 35, 14, 'lect').set(5, 35, 14, 'slab').set(5, 36, 14, 'sea')
for a in range(0, 360, 45):
    count.set(11 + 8.4 * math.cos(math.radians(a)), 35, 11 + 8.4 * math.sin(math.radians(a)), 'end').set(11 + 8.4 * math.cos(math.radians(a)), 36, 11 + 8.4 * math.sin(math.radians(a)), 'sea')
count.decay(0.05, roles=['win', 'shelf'], keep=8)
count.loot(14, 15, 14, 'north').loot(15, 31, 11, 'west', kind='barrel')
count.stand(15, 23, 15, yaw=225, look='mirrorplate')
count.note(6, 35, 14, 'Plaque', 'COUNTED HERE: every person who came to the post. Below is the count of the people who came to the water.',
           'The two lines were meant to be the same. They have not been the same since the second week. Below is always longer.', facing='east')
count.note(11, 15, 7, 'Ledger, last page', 'Mara. Odell. Fitch. Ruiz. The ink goes on and writes a fifth name by itself, in somebody else\'s hand.',
           'We have stopped reading it aloud.', facing='south')
raise_dais(count, 34)

orchard = c.build('surface_root_orchard', (33, 24, 21), 'the planting beds, where every tree was put in twice, once the right way up and once the way it grows below',
                  **COMMON, soil='coarse_dirt', moss='moss_block', log='pale_oak_log[axis=y]', leaves='pale_oak_leaves[persistent=true]', flower='flowering_azalea_leaves[persistent=true]',
                  glowf='shroomlight', trough='water_cauldron[level=3]', rope='iron_chain[axis=y]', grind='grindstone[face=floor,facing=north]', stripped='stripped_pale_oak_log[axis=y]',
                  plank='pale_oak_planks', roof='pale_oak_slab[type=bottom]', wood='pale_oak_log[axis=y]')
for y in range(0, 4):
    orchard.fill(2 + y, y, 2 + y // 2, 30 - y, y, 18 - y // 2, 'brick')
orchard.fill(1, 3, 1, 31, 3, 19, ['slate', 'brick', 'slate'])
orchard.fill(2, 3, 2, 30, 3, 18, ['moss', 'moss', 'soil'])
orchard.walls(1, 4, 1, 31, 15, 19, 'skin')
for x in range(1, 32, 5):
    orchard.fill(x, 4, 1, x, 15, 1, 'pillar').fill(x, 4, 19, x, 15, 19, 'pillar')
for z in (1, 10, 19):
    orchard.fill(1, 4, z, 1, 15, z, 'pillar').fill(31, 4, z, 31, 15, z, 'pillar')
orchard.fill(1, 15, 1, 31, 15, 1, 'quartz').fill(1, 15, 19, 31, 15, 19, 'quartz').fill(1, 15, 1, 1, 15, 19, 'quartz').fill(31, 15, 1, 31, 15, 19, 'quartz')
windows(orchard, 4, 4, every=3, sectors=2, cx=16, cz=10, role='quartz', lit='quartz')
# The trees go in pairs: one grows up from the bed, and an arm's length away its image grows down from the skin, with the fruit where they nearly meet.
for i, x in enumerate(range(5, 30, 5)):
    for z in (6, 14):
        up = 5 + (i + z) % 2
        orchard.fill(x, 4, z, x, 4 + up, z, 'log')
        orchard.ball(x, 4 + up + 1, z, 2.7, ['leaves', 'leaves', 'flower'], squash=0.8)
        down = 5 + (i * 2 + z) % 2
        orchard.fill(x + 2, 15 - down, z, x + 2, 15, z, 'log')
        orchard.ball(x + 2, 15 - down - 1, z, 2.7, ['leaves', 'leaves', 'flower'], squash=0.8)
        orchard.set(x + 1, 4 + up, z, 'glowf').set(x + 1, 15 - down, z, 'glowf')
orchard.fill(2, 16, 2, 30, 16, 18, 'skin')
# On top: a shed, a row of stumps that are the tops of the trees below, and a trough.
orchard.fill(0, 16, 0, 32, 16, 20, 'skin')
chequer(orchard, 16, 16, 10, 15.5, 'floor', 'quartz')
for x in range(5, 30, 5):
    for z in (6, 14):
        orchard.set(x, 17, z, 'stripped').set(x + 2, 17, z, 'stripped')
orchard.fill(24, 17, 3, 29, 17, 8, 'plank')
orchard.walls(24, 17, 3, 29, 20, 8, 'wood').fill(24, 21, 3, 29, 21, 8, 'roof').fill(25, 22, 4, 28, 22, 7, 'roof')
orchard.fill(24, 18, 5, 24, 19, 6, 'air').fill(25, 18, 4, 28, 19, 4, 'air')
orchard.set(27, 18, 7, 'grind').set(28, 18, 6, 'barrel').set(25, 18, 7, 'trough')
orchard.fill(2, 17, 17, 6, 17, 17, 'slab')
spine(orchard, 15, 10, 4, 15, 'brick', 'ladder')
orchard.fill(14, 16, 11, 16, 16, 11, 'brick').fill(14, 17, 11, 16, 18, 11, 'brick').fill(14, 17, 9, 14, 17, 9, 'brick').fill(16, 17, 9, 16, 17, 9, 'brick')
orchard.set(15, 16, 10, 'ladder').set(15, 17, 10, 'ladder').set(15, 18, 10, 'ladder').set(15, 16, 11, 'brick')
for x in (3, 11, 21, 29):
    orchard.set(x, 17, 1, 'end').set(x, 17, 19, 'end')
orchard.decay(0.03, roles=['leaves', 'flower'], keep=6)
orchard.loot(4, 4, 17, 'north').loot(28, 4, 3, 'south', kind='barrel')
orchard.stand(16, 4, 4, yaw=180, look='mirrorplate')
orchard.note(27, 18, 4, 'Planting Order', 'Plant each tree twice. Once as it should stand. Once as it grows below. Do not ask which way up is below.',
             'The trees below have fruit. Ours do not. We think it is a matter of time. It has been four years.', facing='south')
raise_dais(orchard, 16)

pane = c.build('surface_far_pane', (57, 44, 57), 'the plaza of the far pane, where the crew stood in rows to wave and the one in the water at last stopped copying them',
               **COMMON, copper='waxed_exposed_cut_copper', coppert='waxed_oxidized_cut_copper', pillart='quartz_pillar[axis=y]', stairs='quartz_stairs[facing=north,half=bottom]',
               lect='lectern[facing=north]', glass2='light_blue_stained_glass')
# The hall under the glass: the plaza's own twin, with the pillars standing up from its floor and the same pillars hanging down to meet them.
for y in range(0, 3):
    pane.disc(28, y, 28, 6 + y * 8, 'brick')
chequer(pane, 28, 3, 28, 26.2, 'floor', 'slate')
pane.disc(28, 3, 28, 4, 'brick')
pane.tower(28, 4, 19, 28, 27, 'brick', inside='air')
windows(pane, 7, 11, every=2, sectors=36, cx=28, cz=28)
pane.disc(28, 20, 28, 27, 'brick')
pane.disc(28, 20, 28, 14.5, 'air')
for i in range(12):
    a = i * math.pi / 6 + 0.26
    px, pz = round(28 + 19 * math.cos(a)), round(28 + 19 * math.sin(a))
    pane.fill(px, 4, pz, px, 10, pz, 'pillar').set(px, 11, pz, 'sea')
    pane.fill(px, 14, pz, px, 19, pz, 'pillar').set(px, 13, pz, 'sea')
for i in range(6):
    a = i * math.pi / 3
    pane.set(28 + 8 * math.cos(a), 4, 28 + 8 * math.sin(a), 'lamp').set(28 + 8 * math.cos(a), 19, 28 + 8 * math.sin(a), 'hang')
# The plaza: a round dry floor, glass in the middle so the hall shows through, and the boss's twin hanging from the glass.
pane.fill(0, 21, 0, 56, 21, 56, 'skin')
pane.disc(28, 21, 28, 27.2, 'brick')
chequer(pane, 28, 21, 28, 26.2, 'floor', 'quartz')
pane.disc(28, 21, 28, 15, 'tint')
pane.disc(28, 21, 28, 14.5, 'skin')
for r in (9, 12):
    for i in range(24):
        a = i * math.pi / 12
        pane.set(28 + r * math.cos(a), 21, 28 + r * math.sin(a), 'quartz')
pane.disc(28, 21, 28, 1.6, 'quartz')
for i in range(12):
    a = i * math.pi / 6
    px, pz = round(28 + 24 * math.cos(a)), round(28 + 24 * math.sin(a))
    h = 4 if i % 3 else 7
    pane.fill(px, 22, pz, px, 21 + h, pz, 'pillart').set(px, 22 + h, pz, 'head').set(px, 23 + h, pz, 'end')
# The gate to the south with the way down in it, and two rows of lamps on the way to it.
for sx in (22, 34):
    pane.fill(sx, 22, 51, sx, 29, 51, 'pillar').fill(sx - 1, 22, 51, sx - 1, 24, 51, 'quartz').fill(sx + 1, 22, 51, sx + 1, 24, 51, 'quartz')
pane.fill(21, 30, 51, 35, 30, 51, 'quartz').fill(22, 31, 51, 34, 31, 51, 'slabt').fill(22, 29, 51, 34, 29, 51, 'quartz')
pane.fill(23, 22, 51, 33, 28, 51, 'air')
pane.fill(23, 21, 49, 33, 21, 53, 'brick')
pane.fill(24, 22, 52, 32, 24, 52, 'air')
for z in range(36, 49, 4):
    pane.set(26, 22, z, 'end').set(30, 22, z, 'end').set(26, 23, z, 'sea').set(30, 23, z, 'sea')
# The hatch to the hall: at the north edge, a ladder inside a little drum.
pane.fill(27, 21, 5, 29, 21, 7, 'brick').fill(28, 21, 6, 28, 21, 6, 'air')
spine(pane, 28, 6, 4, 23, 'brick', 'ladder')
pane.set(28, 21, 6, 'ladder').set(28, 22, 6, 'ladder').set(28, 23, 6, 'ladder').set(27, 22, 6, 'brick').set(29, 22, 6, 'brick').set(27, 23, 6, 'brick').set(29, 23, 6, 'brick')
pane.litter(4, 4, 52, 52, 'carpet2', 0.01, y=22)
pane.loot(28, 4, 12, 'south').loot(40, 4, 20, 'west', kind='barrel')
pane.stand(22, 4, 14, yaw=135, look='mirrorplate')
pane.note(28, 5, 8, 'Last Entry', 'The one in the water has stopped copying us. Now we copy it. It is much better at it.',
          'If you can read this, wave to the glass. It will wave a moment after you. Do not wait for it.', facing='south')
pane.lair((28, 22, 28), (28, 22, 51))
raise_dais(pane, 21)
