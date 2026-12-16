"""Copy 104, The Seam: a warm country right way up under a cold one hanging the other way. Clay red below, rime blue above, a thread of jade where they touch."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('104')
c.world(sky=0xD6DCE6, fog=0xE8D8C2, clouds=0xF8F0E6, cloud_height=340, fog_start=30, fog_end=300, ambient=0.28, sun_at=62, daylight=0.85, stars=0.1, sunlight=0xFFE2BC,
        light=0x4A4038, music='minecraft:music.game', mood='minecraft:ambient.cave', particle='ash', chance=0.002)
c.biome('pressed_plain', grass=0xC8B060, foliage=0xD8A038, water=0x8CB8C8, sky=0xDADDE4, fog=0xEBD8BC, particle='ash', chance=0.004, temp=0.8)
c.biome('grind_ridge', grass=0xB89868, foliage=0xC08838, water=0x7FA8BC, sky=0xCDD3DD, fog=0xDDCAB0, particle='white_ash', chance=0.004, temp=0.7)
c.biome('pillar_wood', grass=0xC8A44C, foliage=0xE0A030, water=0x88B0B8, sky=0xD4D9E2, fog=0xE2CEB2, fog_end=220, particle='white_ash', chance=0.005, temp=0.8)
c.biome('fault_basin', grass=0xA89068, foliage=0xB07830, water=0x6C98B8, sky=0xC6CEDB, fog=0xD6C4AC, fog_end=240, particle='snowflake', chance=0.004, temp=0.5)

c.ground('lower_loam', 'speckle', 0xC0663A, accent=0x8E3E24, second=0xE49A62)
c.ground('upper_rime', 'ice', 0xBCD8EC, accent=0xF2FBFF, second=0x7CA4C8)
c.ground('seam_gneiss', 'strata', 0x8E8A88, accent=0xC9A27C, second=0xA9BCC8)
c.ground('pressed_shale', 'lines', 0x5C5E66, accent=0x8A8E98, second=0x3E4048)
c.ore('seamstone', 0xE8DCC8, 'vein', 'crust', 'plate', host='seam_gneiss')
c.ore('lowerite', 0xE0703A, 'cube', 'block', 'ingot', host='pressed_shale')
c.ore('upperite', 0x8CD0F0, 'shard', 'shards', 'gem', host='upper_rime')
c.ore('pressure_jade', 0x48D898, 'star', 'twins', 'disc', host='seam_gneiss')

# The clasp: two links hooked through each other, the warm one over the cold at the top and the cold over the warm below.
rows = []
for y in range(15):
    row = ''
    for x in range(16):
        d1 = math.hypot(x - 5.6, y - 5.6)
        d2 = math.hypot(x - 9.8, y - 8.8)
        in1 = 2.1 <= d1 <= 4.3
        in2 = 2.1 <= d2 <= 4.3
        if in1 and in2:
            row += 'a' if y < 7.4 else 'b'
        elif in1:
            row += 'a' if d1 < 3.2 else 'A'
        elif in2:
            row += 'b' if d2 < 3.2 else 'B'
        else:
            row += '.'
    rows.append(row)
c.icon('gap_clasp', 0xB8C0C8, rows, a=0xF0A060, A=0xB8662E, b=0xB8E0F4, B=0x6C9CC0)
c.food('lower_flatbread', 'loaf', 0xD08A4A, a=0xF0C890, b=0x9A5A2C, c=0x5A3418)
c.food('rime_curd', 'bowl', 0xDCEAF4, a=0xFFFFFF, b=0x9CC4E0, c=0x5C86A8)

clay = c.mat('c104_clay', 'clay', 0xC8683C)
rimem = c.mat('c104_rime', 'ice', 0xBFDDF0)
iron = c.mat('c104_iron', 'metal', 0x7C8088)
shalem = c.mat('c104_shale', 'rock', 0x5C5E66)
jadem = c.mat('c104_jade', 'crystal', 0x48D898)
glow = c.mat('c104_glow', 'energy', 0xA8F0D0)
brass = c.mat('c104_brass', 'metal', 0xC8A060)
hide = c.mat('c104_hide', 'leather', 0x6A4A38)
linen = c.mat('c104_linen', 'cloth', 0xD8D0C4)


@model('shear_blade', grip=(8, 1), motion='greatsword')
def shear_blade(m):
    """Two blades on one hilt, a warm one and a cold one, with the cold one slid a hand's width past the other and a thread of jade between."""
    haft(m, -6, 4, 1.8, hide, brass, [(-5, -3), (0, 3)], cap=brass)
    m.box(3.6, 4, 7.0, 12.4, 5.4, 9.0, iron)
    m.box(6.6, 5.4, 6.8, 9.4, 6.6, 9.2, brass)
    m.spike(6.3, 5.6, 6.0, 25, 3.2, clay, depth=1.1, steps=6, zc=7.2)
    m.spike(9.7, 5.6, 10.0, 30, 3.2, rimem, depth=1.1, steps=6, zc=8.8)
    m.box(7.7, 7, 7.6, 8.3, 24, 8.4, glow, glow=True)
    for y in (10, 15, 20):
        m.box(5.0, y, 6.8, 6.2, y + 0.8, 7.7, shalem)
        m.box(9.8, y + 2, 8.3, 11.0, y + 2.8, 9.2, shalem)


@model('vise_maul', grip=(8, 0), motion='hammer')
def vise_maul(m):
    """A head in two jaws on a threaded screw: a clay block below and a rime block above, a bar through the top to turn it by and jade between."""
    haft(m, -8, 12, 1.8, hide, brass, [(-7, -5), (6, 8)], cap=iron)
    m.box(4.4, 12, 4.4, 11.6, 16.4, 11.6, clay)
    m.box(4.0, 12, 4.0, 12.0, 13.2, 12.0, iron)
    m.box(4.4, 19.4, 4.4, 11.6, 23.8, 11.6, rimem)
    m.box(4.0, 22.6, 4.0, 12.0, 23.8, 12.0, iron)
    m.rod(8, 16.4, 28, 1.6, iron)
    for y in (17.2, 20.0, 25.0):
        m.box(7.0, y, 7.0, 9.0, y + 0.8, 9.0, brass)
    m.box(6.0, 16.4, 6.0, 10.0, 19.4, 10.0, glow, glow=True)
    m.box(3.0, 27.2, 7.2, 13.0, 28.4, 8.8, iron)
    m.box(2.4, 26.8, 6.8, 3.8, 28.8, 9.2, brass)
    m.box(12.2, 26.8, 6.8, 13.6, 28.8, 9.2, brass)


bow('counterbow', rimem, iron, hide, accent=clay, glow=glow, length=36, style='long', string='white_wool')


@model('slip_staff', grip=(8, 2), motion='staff')
def slip_staff(m):
    """A staff cut along its length and slid: the warm half stops short and the cold half goes on, each carrying a crystal the other's height."""
    m.rod(7.2, -10, 17, 1.7, clay)
    m.rod(8.8, -2, 24, 1.7, rimem)
    for y in (-6, 6):
        m.box(5.8, y, 6.4, 10.2, y + 1.2, 9.6, iron)
    m.box(5.6, 12.4, 6.4, 10.4, 13.6, 9.6, brass)
    m.box(5.6, 22.0, 6.4, 10.4, 23.2, 9.6, brass)
    m.crystal(6.0, 17, 26, 1.8, clay, tip=0.3, lean=3)
    m.crystal(10.4, 24, 31, 1.5, rimem, tip=0.3, lean=-3)
    m.box(7.2, 17.5, 7.2, 8.8, 20, 8.8, glow, glow=True)


@model('rivet_pin', grip=(8, 1), motion='dagger')
def rivet_pin(m):
    """A rivet turned into a blade: a flat round head for the pommel, a short wrapped grip, a collar and a square pin that ends in a point."""
    m.cone(8, -4, -1.2, 3.4, 3.4, iron, steps=2, facets=8)
    m.cone(8, -1.2, 0.2, 2.2, 2.2, brass, steps=1, facets=8)
    haft(m, 0.2, 6, 1.6, hide, brass, [(0.8, 5.4)])
    m.box(5.0, 6, 7.0, 11.0, 7.4, 9.0, iron)
    m.spike(8, 7.4, 8, 24, 2.6, rimem, depth=2.0, steps=6)
    m.box(7.6, 9, 7.6, 8.4, 17, 8.4, glow, glow=True)
    m.box(6.6, 13, 6.8, 9.4, 13.8, 9.2, clay)


pickaxe('faultfinder_pick', iron, 'wood_dark_oak', brass, accent=jadem, glow=glow, length=22, style='mattock')
toolaxe('wedge_axe', shalem, 'wood_spruce', brass, accent=rimem, length=21, style='felling')
shovel('plate_spade', shalem, 'wood_spruce', iron, length=24, style='square')
hoe('drag_hoe', iron, 'wood_spruce', clay, length=24, style='hoe')
fishing_rod('slack_line', 'wood_bamboo', hide, iron, accent=jadem, glow=glow, length=36, style='reel')

charm('weight_of_two', iron, hide, accent=clay, style='knot')
charm('gauge_glass', rimem, brass, accent=jadem, style='tag')


@model('overhead_hook', kind='block')
def overhead_hook(m):
    """A hook for the ceiling on a short chain: a flat eye, a shank and a point turned up instead of down."""
    m.ring(8, 12.4, 2.2, 0.9, 1.2, iron, segs=10)
    m.box(7.4, 3.4, 7.2, 8.6, 10.2, 8.8, iron)
    m.box(11.6, 3.4, 7.2, 12.8, 7.6, 8.8, iron)
    m.cone(12.2, 7.6, 10.2, 0.7, 0.2, iron, steps=2, facets=4)
    m.box(7.4, 1.4, 7.4, 8.6, 3.4, 8.6, brass)
    m.box(7.8, 4, 7.8, 8.2, 9, 8.2, glow, glow=True)


@model('parted_helmet', kind='worn', gui=ICON_VIEW)
def parted_helmet(m):
    """One head under two helmets. The cold half takes an icicle that hangs below the jaw and the warm half a crag that stands up from the crown, with a jade thread down the join."""
    m.box(0.8, 2.6, 0.8, 8.0, 12.4, 15.2, rimem)
    m.box(8.0, 2.6, 0.8, 15.2, 12.4, 15.2, clay)
    m.box(0.5, 10.6, 0.5, 8.0, 12.0, 15.5, iron)
    m.box(8.0, 10.6, 0.5, 15.5, 12.0, 15.5, brass)
    m.box(2.8, 7.2, 0.6, 13.2, 10.0, 1.0, shalem)
    m.box(7.6, 2.6, 0.3, 8.4, 12.4, 0.9, glow, glow=True)
    m.box(3.6, 7.6, 0.4, 5.6, 9.2, 0.8, glow, glow=True)
    m.box(10.4, 7.6, 0.4, 12.4, 9.2, 0.8, glow, glow=True)
    m.crystal(11.4, 12.4, 25, 2.2, clay, tip=0.3, lean=-5)
    m.crystal(13.6, 12.4, 19, 1.3, clay, tip=0.3, lean=8)
    m.crystal(3.8, -6, 3.6, 1.8, rimem, tip=0.35)
    m.crystal(1.6, -2, 3.6, 1.0, rimem, tip=0.35)
    m.box(0.4, 3.6, 5, 1.2, 9, 12, shalem)
    m.box(14.8, 3.6, 5, 15.6, 9, 12, shalem)


@model('parted_chestplate', kind='worn', gui=ICON_VIEW)
def parted_chestplate(m):
    """A coat cut down the middle. The cold shoulder drops a point down the arm, the warm shoulder throws one up, and behind hang two capes of different length."""
    m.box(4, 2.6, 5.4, 8, 13, 10.6, rimem)
    m.box(8, 2.6, 5.4, 12, 13, 10.6, clay)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, iron)
    m.box(7.6, 3.6, 4.9, 8.4, 12.8, 5.3, glow, glow=True)
    for y in (5.6, 8.0, 10.4):
        m.box(4.4, y, 4.9, 7.2, y + 0.7, 5.5, shalem)
        m.box(8.8, y, 4.9, 11.6, y + 0.7, 5.5, brass)
    m.box(0.6, 9.2, 4.8, 4.2, 14, 11.2, rimem)
    m.box(0.4, 13.4, 4.6, 4.4, 14.4, 11.4, iron)
    m.crystal(2.4, 2.0, 10.4, 1.5, rimem, tip=0.35)
    m.box(11.8, 9.2, 4.8, 15.4, 14, 11.2, clay)
    m.box(11.6, 13.4, 4.6, 15.6, 14.4, 11.4, brass)
    m.crystal(13.6, 14, 23, 1.7, clay, tip=0.3)
    m.crystal(11.4, 14, 19, 1.0, clay, tip=0.3, lean=-6)
    m.box(4, -7, 10.6, 8, 13, 11.3, rimem)
    m.box(4, -8, 10.8, 5.2, -6, 11.3, iron)
    m.box(6.4, -9, 10.8, 7.6, -6, 11.3, iron)
    m.box(8, 4, 10.6, 12, 13, 11.3, clay)
    m.box(8, 3, 10.8, 9.2, 5, 11.3, brass)
    m.box(10.4, 2, 10.8, 11.6, 5, 11.3, brass)


@model('parted_leggings', kind='worn', gui=ICON_VIEW)
def parted_leggings(m):
    """The left leg is rime and the right is clay, with the knee of one drawn out into a spike that points the wrong way."""
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, iron)
    m.box(7.4, 11.6, 5.0, 8.6, 13.6, 5.5, glow, glow=True)
    m.box(3.4, 1, 5.6, 7.8, 11, 10.4, rimem)
    m.box(8.2, 1, 5.6, 12.6, 11, 10.4, clay)
    m.box(3.0, 5.6, 5.2, 8.0, 6.7, 10.8, iron)
    m.box(8.0, 5.6, 5.2, 13.0, 6.7, 10.8, brass)
    m.crystal(5.6, -3, 5, 1.4, rimem, zc=5.0, tip=0.35)
    m.crystal(10.4, 6.4, 13, 1.4, clay, zc=5.0, tip=0.3)
    m.box(5.2, 3, 5.0, 6.0, 10, 5.6, glow, glow=True)
    m.box(10.0, 3, 5.0, 10.8, 10, 5.6, glow, glow=True)


@model('parted_boots', kind='worn', gui=ICON_VIEW)
def parted_boots(m):
    """One boot rime with an icicle off the heel and one clay with a crag over the toe."""
    m.box(2.0, 0.6, 2.2, 7.2, 1.8, 12.3, iron)
    m.box(8.8, 0.6, 2.2, 14.0, 1.8, 12.3, iron)
    m.box(2.2, 1.8, 3.0, 7.0, 9.0, 11.0, rimem)
    m.box(9.0, 1.8, 3.0, 13.8, 9.0, 11.0, clay)
    m.crystal(4.6, -5, 3, 1.2, rimem, zc=11.6, tip=0.35)
    m.crystal(11.4, 1.8, 8, 1.3, clay, zc=3.6, tip=0.3)
    m.box(2.0, 8.4, 2.8, 7.2, 9.4, 11.4, brass)
    m.box(8.8, 8.4, 2.8, 14.0, 9.4, 11.4, shalem)
    m.box(4.2, 2, 2.8, 5.0, 3, 3.2, glow, glow=True)
    m.box(11.0, 2, 2.8, 11.8, 3, 3.2, glow, glow=True)


@armor('parted')
def parted(s):
    """A suit cut down the middle and sewn to its other half. The wearer's right is cold rime blue with an icicle that hangs and the left is clay red with a crag that stands, and a thread of jade runs down the join. A cape behind it is long on one side and short on the other."""
    s.ramp('rime', ['F4FCFF', 'CFE6F4', '98BCD8', '5E86A6'], 'AaBb')
    s.ramp('clay', ['F4B88A', 'D88650', 'A8562E', '6C301A'], 'CcDd')
    s.ramp('jade', ['B8FCDC', '48D898', '1E8E5C'], 'JjK')
    s.ramp('iron', ['B0B4C0', '747884', '444852'], 'IiO')
    s.dot('L', 0xE8FFF4)

    def halves(left, right):
        return [a + b for a, b in zip(left, right)]

    def seam(rows, col=3):
        out = []
        for r in rows:
            out.append(r[:col] + 'j' + r[col + 1:] if len(r) == 8 else r)
        return out

    h = s.head
    h.shade('rime')
    left = ['AAaA', 'AaaA', 'ABBa', 'AJBa', 'AaBb', 'IaBb', 'IiBb', 'bBbb']
    right = ['CCcC', 'CccC', 'cDDC', 'cDJC', 'cCDd', 'cCDI', 'dDDI', 'dDdd']
    h.map('f', seam(halves(left, right)))
    h.map('r', ['AAaAaAAa', 'AaaAaaAa', 'ABBaBBaA', 'AaBbBaBb', 'AaBBBBBb', 'IaBBBBbb', 'IiBBbBbb', 'bBbbbbbb'])
    h.map('l', ['CCcCcCCc', 'CccCccCc', 'cDDcDDcC', 'cCDdDcDd', 'cCDDDDDd', 'IcDDDDdd', 'IiDDdDdd', 'dDddddd'.ljust(8, 'd')])
    h.map('b', seam(halves(['CCcC', 'CccC', 'cDDC', 'cCDd', 'cCDd', 'cCDD', 'dDDd', 'dDdd'], ['AAaA', 'AaaA', 'ABBa', 'AaBb', 'AaBb', 'AaBB', 'bBBb', 'bBbb'])))
    h.map('t', halves(['AAaA'] * 8, ['CCcC'] * 8))
    # The crag over the warm half and a hanging fringe under the cold one.
    for face in 'frbl':
        s.hat.map(face, ['..CC.CC.', '.CcC.CcC', '........', '........', '........', '........', '........', 'AAaA....'] if face == 'f' else ['........'] * 8)
    s.hat.map('t', ['........', '....CCC.', '....CCC.', '........', '........', '........', '........', '........'])

    b = s.body
    b.shade('rime')
    left = ['IiAA', 'AAaA', 'AaaB', 'AaBB', 'aaBB', 'AaBb', 'AaBb', 'aBBb', 'IiBB', 'AAaB', 'IiBb', 'bBbb']
    right = ['CcII', 'CCcC', 'CcCD', 'cCDD', 'cCDD', 'CcDd', 'CcDd', 'cDDd', 'CCDI', 'CcDD', 'DdDd', 'dDdd']
    front = seam(halves(left, right))
    front = ['IiIiIiIi'] + front[1:-1] + ['IiIiIiIi']
    b.map('f', front)
    for y in (3, 6, 9):
        b.hline('f', y, 0, 2, 'O')
        b.hline('f', y, 5, 7, 'D')
    b.put('f', 3, 8, 'L')
    b.put('f', 4, 8, 'L')
    b.map('b', halves(['CcCC', 'CCcC', 'cCDD', 'CcDD', 'cDDd', 'CcDd', 'cDDd', 'DdDD', 'cDDd', 'DdDd', 'dDdd', 'dDdd'], ['AaAA', 'AAaA', 'aAAB', 'AaBB', 'aBBb', 'AaBb', 'aBBb', 'BbBB', 'aBBb', 'BbBb', 'bBbb', 'bBbb']))
    b.map('r', ['IiAA'] + ['AAaA', 'AaaB', 'AaBB', 'aaBB', 'AaBb', 'AaBb', 'aBBb', 'IiBB', 'AAaB'] + ['IiBb', 'bBbb'])
    b.map('l', ['IiCC'] + ['CCcC', 'CcCD', 'cCDD', 'cCDD', 'CcDd', 'CcDd', 'cDDd', 'IiDD', 'CcDD'] + ['IiDd', 'dDdd'])
    b.map('t', ['IiIiIiIi', 'AAaACCcC', 'AaaACccC', 'bBbbdDdd'])
    a = s.arm
    a.shade('rime')
    for face in 'frbl':
        a.map(face, ['IiII', 'AAaA', 'AaaB', 'AaBB', 'IiIi', 'CcCC', 'CccD', 'cCDD', 'cDDd', 'IiIi', 'DdDd', 'dDdd'])
    a.map('t', ['IiII', 'AAaA', 'AaaB', 'bBbb'])
    w = s.waist
    w.shade('rime')
    for face in 'fb':
        w.map(face, seam(halves(['IiIi', 'AaAA', 'AAaB', 'aaBB', 'AaBb', 'bBbb'], ['IiIi', 'CcCC', 'CCcD', 'ccDD', 'CcDd', 'dDdd']), 3), y=6)
    w.map('r', ['IiIi', 'AaAA', 'AAaB', 'aaBB', 'AaBb', 'bBbb'], y=6)
    w.map('l', ['IiIi', 'CcCC', 'CCcD', 'ccDD', 'CcDd', 'dDdd'], y=6)
    g = s.leg
    g.shade('rime')
    for face in 'frbl':
        g.map(face, ['AAaC', 'AaaC', 'IiII', 'AaBD', 'AaBD', 'AaBD', 'IiII', 'aBBD', 'aBBd', 'IiII', 'bBdD', 'bbdd'])
    f = s.foot
    f.shade('rime')
    for face in 'frbl':
        f.map(face, ['IiII', 'AaCc', 'AaCc', 'IiII', 'bBdD', 'bbdd'], y=6)
    f.map('f', ['IiII', 'AaCc', 'JJJJ', 'IiII', 'bBdD', 'bbdd'], y=6)
    f.map('u', ['OOOO', 'OBDO', 'OBDO', 'OOOO'])


# Who is still out there.

@humanoid('seamline_squeezed')
def squeezed(s):
    """A crewman pressed flat: a smock of grey plates laid in courses, a head with a slab on each side and one on top, and a wide mouth drawn in a line."""
    s.ramp('plate', ['B8B4B0', '8C8884', '62605E', '3C3A3A'], 'PpqQ')
    s.ramp('skin', ['E0B8A0', 'BC9078', '8C6450'], 'HhK')
    s.ramp('rust', ['C8683C', '94441E', '5C2810'], 'RrX')
    s.cover('plate')
    for y in range(1, 11, 2):
        s.body.hline('f', y, 0, 7, 'p').hline('f', y + 1, 0, 7, 'q')
    s.body.rect('f', 3, 0, 4, 11, 'X')
    s.arm.shade('plate', tone=1)
    s.leg.shade('plate', tone=2)
    s.leg.rect('f', 0, 5, 3, 6, 'Q')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 2, 4, 'K').rect('f', 5, 3, 6, 4, 'K').hline('f', 6, 1, 6, 'K')
    k = s.kit
    k.at(0, 4.6, 0, 10.6, 1.2, 9.6, '8C8884')
    k.at(-5.4, 0, 0, 1.0, 8.8, 9.6, '62605E')
    k.at(5.4, 0, 0, 1.0, 8.8, 9.6, '62605E')
    k.at(0, 5.6, 0, 6.0, 0.8, 5.0, 'C8683C')
    k.at(-4.2, -2.4, 4.8, 2.0, 1.6, 0.8, 'C8683C')


@humanoid('seamline_underhang')
def underhang(s):
    """Something that hangs from the roof side: pale and cold, with a long beard of icicles that points down and a collar of short ones."""
    s.ramp('rime', ['F6FCFF', 'D2E8F4', '9CC0DA', '5E88A8'], 'AaBb')
    s.ramp('skin', ['DCE8F0', 'AEC4D4', '7C98AE'], 'HhK')
    s.ramp('dark', ['3C4658', '262E3E', '161C28'], 'DdX')
    s.cover('rime')
    s.body.rect('f', 0, 0, 7, 2, 'D')
    for x in (1, 3, 5):
        s.body.vline('f', x, 3, 10, 'B')
    s.arm.shade('rime', tone=1)
    s.leg.shade('dark', tone=1)
    s.head.shade('skin')
    s.head.rect('f', 1, 2, 2, 3, 'X').rect('f', 5, 2, 6, 3, 'X').hline('f', 6, 2, 5, 'K')
    k = s.kit
    k.at(0, -5.4, -3.4, 4.0, 6.0, 1.6, 'D2E8F4')
    k.at(0, -9.6, -3.4, 2.0, 3.2, 1.2, 'F6FCFF')
    for i, x in enumerate((-3.6, -1.2, 1.2, 3.6)):
        k.at(x, -5.0, 3.4, 1.4, 2.4 + (i % 2) * 1.6, 1.4, '9CC0DA')
    k.at(0, 4.4, 0, 9.4, 1.8, 9.4, '9CC0DA')


@humanoid('seamline_shear')
def shear(s):
    """The one that cuts the ground: a red coat, a face split white and black down the middle and two long blades worn upright at the shoulders like a pair of open shears."""
    s.ramp('coat', ['E88858', 'C05C34', '8C3820', '5A200E'], 'CcdD')
    s.ramp('white', ['FFFFFF', 'E4E0DC', 'B4AEAA'], 'SsZ')
    s.ramp('dark', ['3A3A44', '22222A', '12121A'], 'NnX')
    s.cover('coat')
    s.body.vline('f', 3, 0, 11, 'S').vline('f', 4, 0, 11, 'N')
    s.body.rect('f', 0, 5, 7, 5, 'D')
    s.arm.shade('coat', tone=1)
    s.leg.shade('dark', tone=1)
    s.head.shade('white')
    s.head.rect('f', 4, 0, 7, 7, 'N').rect('f', 1, 3, 2, 4, 'X').rect('f', 5, 3, 6, 4, 'S').hline('f', 6, 1, 6, 'D')
    k = s.kit
    for sign, tone in ((-1, 'E4E0DC'), (1, '3A3A44')):
        k.at(sign * 5.4, 3.0, 1.0, 1.4, 11.0, 2.2, tone, rot=('z', sign * -12))
    k.at(0, 4.6, 0, 9.0, 1.2, 9.0, '8C3820')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(loam='cc:lower_loam', rime='cc:upper_rime', gneiss='cc:seam_gneiss', shale='cc:pressed_shale', jade='cc:pressure_jade_ore', packed='packed_ice', snow='snow_block',
           blue='blue_ice', terra='terracotta', red='red_terracotta', orange='orange_terracotta', white='white_terracotta', planks='spruce_planks', dplanks='dark_oak_planks',
           log='stripped_spruce_log[axis=y]', beamx='stripped_spruce_log[axis=x]', beamz='stripped_spruce_log[axis=z]', fence='spruce_fence', slab='spruce_slab[type=bottom]',
           slabt='spruce_slab[type=top]', lamp='lantern', hang='lantern[hanging=true]', sea='sea_lantern', iron='iron_block', bars='iron_bars', chain='iron_chain[axis=y]',
           barrel='barrel[facing=up]', glass='glass', pane='glass_pane', limeglass='lime_stained_glass', limepane='lime_stained_glass_pane', wool='orange_wool', wool2='white_wool',
           carpet='orange_carpet', shelf='bookshelf', copper='waxed_exposed_cut_copper', copper2='waxed_oxidized_cut_copper', ladder='ladder[facing=south]',
           stairN='spruce_stairs[facing=north,half=bottom]', stairS='spruce_stairs[facing=south,half=bottom]', tstairN='spruce_stairs[facing=north,half=top]',
           tstairS='spruce_stairs[facing=south,half=top]')


def tent(b, x0, x1, z0, door, main, alt, flip):
    """A tent pitched along x, nine wide and five high, closed at the back and open at the door, with a cot a barrel and a lamp in it.
    flip hangs the cot from the ridge instead of standing it on the floor, which is how the other crew sleeps."""
    for i in range(5):
        lo, hi = z0 + i, z0 + 8 - i
        role = main if i % 2 == 0 else alt
        b.fill(x0, 1 + i, lo, x1, 1 + i, min(lo + 1, hi), role)
        b.fill(x0, 1 + i, max(hi - 1, lo), x1, 1 + i, hi, role)
        b.fill(x0, 1 + i, lo, x0, 1 + i, hi, alt)
        b.fill(x1, 1 + i, lo, x1, 1 + i, hi, alt)
    front, back = (x1, x0) if door == 'east' else (x0, x1)
    b.fill(front, 1, z0 + 3, front, 2, z0 + 5, 'air')
    step = -1 if door == 'east' else 1
    cot = back - step * 2
    if flip:
        b.fill(cot, 4, z0 + 3, cot - step * 2, 4, z0 + 3, 'slabt').fill(cot, 3, z0 + 3, cot - step * 2, 3, z0 + 3, 'wool2')
        b.set(cot + step * 3, 1, z0 + 6, 'barrel')
    else:
        b.fill(cot, 1, z0 + 3, cot - step * 2, 1, z0 + 3, 'slab').fill(cot, 2, z0 + 3, cot - step * 2, 2, z0 + 3, 'carpet')
        b.set(cot + step * 3, 1, z0 + 6, 'barrel')
    b.set(front - step * 2, 4, z0 + 4, 'hang')


camp = c.build('seamline_shear_camp', (31, 20, 31), 'a crews camp straddling the join: two rows of tents back to back, one in rust wool and one in white, a dial in the middle that reads both countries and a bit still sunk in the ground',
               **PAL)
camp.fill(0, 0, 0, 30, 0, 30, ['loam', 'loam', 'gneiss', 'terra'])
camp.fill(15, 0, 0, 15, 0, 30, 'jade')
for z in range(0, 31, 3):
    camp.set(14, 0, z, 'shale').set(16, 0, z, 'shale')
for k in range(3):
    tent(camp, 2, 12, 1 + k * 10, 'east', 'wool', 'red', False)
    tent(camp, 18, 28, 1 + k * 10, 'west', 'wool2', 'packed', True)
# The dial: a post with a ring on it, red on the left half and white on the right, a needle of jade and a lamp at its heart.
camp.fill(15, 1, 15, 15, 9, 15, 'log').fill(14, 1, 14, 16, 1, 16, 'gneiss')
camp.arc(15, 11, 15, 4.4, 90, 270, 'red', axis='z').arc(15, 11, 15, 4.4, -90, 90, 'packed', axis='z')
camp.arc(15, 11, 15, 3.4, 90, 270, 'orange', axis='z').arc(15, 11, 15, 3.4, -90, 90, 'blue', axis='z')
camp.line((15, 11, 15), (15, 14.2, 15), 'jade').set(15, 11, 15, 'sea').fill(15, 10, 15, 15, 10, 15, 'iron')
camp.set(15, 16, 15, 'lamp').fill(15, 15, 15, 15, 15, 15, 'iron')
# The bit: a drill on the cold side with its frame of four posts, set into the ground over a vein of jade.
for dx, dz in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
    camp.fill(24 + dx, 1, 23 + dz, 24 + dx, 8, 23 + dz, 'log')
camp.fill(22, 8, 21, 26, 8, 25, 'planks').fill(24, 1, 23, 24, 8, 23, 'iron').fill(23, 1, 22, 25, 1, 24, 'shale').set(24, 0, 23, 'jade')
camp.fill(22, 9, 23, 26, 9, 23, 'beamx').fill(24, 9, 21, 24, 9, 25, 'beamz').set(24, 10, 23, 'lamp')
camp.ball(27.5, 1, 28, 2.4, ['gneiss', 'loam', 'shale'], squash=0.6)
# Cores: lengths of rock stood up in racks, one row from each country with the line between them.
for i in range(8):
    camp.fill(3 + i, 1, 27, 3 + i, 2 + (i % 3), 27, 'gneiss' if i % 2 == 0 else 'shale')
    camp.fill(3 + i, 1, 29, 3 + i, 2 + ((i + 1) % 3), 29, 'rime' if i % 2 == 0 else 'packed')
camp.fill(2, 1, 28, 11, 1, 28, 'slab')
camp.litter(1, 1, 29, 29, 'carpet', 0.02).decay(0.04, roles=['wool', 'wool2', 'red'], keep=1)
camp.loot(12, 1, 20, 'west').loot(18, 1, 10, 'east', kind='barrel')
camp.stand(14, 1, 25, yaw=180, look='parted')
camp.note(16, 1, 13, 'Crew Board', 'Two crews and one camp. The line down the middle is the line the maps agreed on. The maps did not agree on which side of it is up.',
          'The other crew has the same names as ours. They have the same handwriting. We checked the roll. Both rolls are in my hand.', facing='north')

hall = c.build('seamline_meeting_hall', (35, 19, 21), 'the room two tunnel crews broke into from opposite ends, each writing room is empty on its own door: furniture on the floor for one crew and the same furniture on the ceiling for the other',
               **PAL)
hall.fill(0, 0, 0, 34, 0, 20, ['loam', 'terra', 'orange'])
for x0, z0, x1, z1 in ((0, 0, 34, 0), (0, 20, 34, 20), (0, 0, 0, 20), (34, 0, 34, 20)):
    hall.fill(x0, 1, z0, x1, 5, z1, ['orange', 'orange', 'red']).fill(x0, 6, z0, x1, 6, z1, 'jade').fill(x0, 7, z0, x1, 11, z1, ['packed', 'packed', 'rime'])
hall.fill(0, 12, 0, 34, 12, 20, 'shale').fill(1, 12, 1, 33, 12, 19, ['rime', 'packed', 'rime', 'shale']).fill(0, 13, 0, 34, 13, 20, ['shale', 'gneiss'])
hall.fill(2, 14, 2, 32, 14, 18, 'snow')
# A clerestory along the ridge, white over rust, with a window between every post and a lamp at each end.
for z in (6, 14):
    hall.fill(3, 14, z, 31, 16, z, ['rime', 'packed']).fill(3, 15, z, 31, 15, z, 'limepane')
    for x in range(3, 32, 4):
        hall.fill(x, 14, z, x, 16, z, 'gneiss')
hall.fill(3, 14, 6, 3, 16, 14, 'rime').fill(31, 14, 6, 31, 16, 14, 'rime').fill(3, 17, 6, 31, 17, 14, ['shale', 'gneiss']).fill(4, 18, 7, 30, 18, 13, 'snow')
hall.set(3, 18, 6, 'sea').set(31, 18, 6, 'sea').set(3, 18, 14, 'sea').set(31, 18, 14, 'sea')
for x in (0, 34):
    for z in (0, 20):
        hall.fill(x, 1, z, x, 6, z, 'gneiss').fill(x, 7, z, x, 15, z, 'rime').set(x, 16, z, 'sea')
for x in (6, 12, 22, 28):
    for z in (0, 20):
        hall.fill(x, 2, z, x + 1, 4, z, 'limepane').fill(x, 8, z, x + 1, 10, z, 'limepane')
hall.fill(0, 1, 10, 0, 3, 11, 'air').fill(34, 1, 10, 34, 3, 11, 'air').fill(0, 4, 10, 0, 4, 11, 'beamz').fill(34, 4, 10, 34, 4, 11, 'beamz')
# Rugs: orange on the floor and, because carpet will not hang, a layer of wool the same shape on the roof.
hall.fill(6, 1, 5, 28, 1, 15, 'carpet').fill(6, 11, 5, 28, 11, 15, 'wool2')
# The long table and its chairs, once on the floor and once with the same measurements hanging from the roof.
for ceil in (False, True):
    a, b2, top = (11, 10, 9) if ceil else (1, 2, 3)
    for x, z in ((9, 9), (9, 11), (25, 9), (25, 11)):
        hall.fill(x, a, z, x, b2, z, 'fence')
    hall.fill(9, top, 9, 25, top, 11, 'slabt' if ceil else 'slab')
    for x in range(11, 25, 3):
        hall.set(x, 11 if ceil else 1, 8, 'tstairN' if ceil else 'stairN').set(x, 11 if ceil else 1, 12, 'tstairS' if ceil else 'stairS')
        hall.set(x, 8 if ceil else 4, 10, 'hang' if ceil else 'lamp')
# Shelves along both long walls, the same shelf on the floor and on the roof.
for x0, x1, z in ((3, 14, 1), (20, 31, 19)):
    hall.fill(x0, 1, z, x1, 3, z, 'shelf').fill(x0, 9, z, x1, 11, z, 'shelf')
# A loft in the north east corner, with a ladder up to it, from where the roof's table can be reached.
hall.fill(26, 6, 1, 33, 6, 5, 'planks').fill(33, 1, 5, 33, 5, 5, 'planks').fill(33, 1, 6, 33, 6, 6, 'ladder')
hall.fill(26, 7, 1, 26, 7, 5, 'fence').fill(26, 7, 5, 32, 7, 5, 'fence')
hall.set(30, 7, 2, 'lamp').fill(26, 1, 1, 26, 5, 1, 'log').fill(26, 1, 5, 26, 5, 5, 'log')
hall.litter(1, 1, 33, 19, 'carpet', 0.015).decay(0.04, roles=['wool', 'wool2'], keep=1)
hall.loot(32, 7, 3, 'west').loot(4, 1, 17, 'east')
hall.stand(16, 1, 5, yaw=180, look='parted')
hall.note(17, 4, 10, 'Door Sign', 'ROOM IS EMPTY. Signed by both crews on both doors, in the same hand, on the same day, an hour apart.',
          'We each left a lamp on in case. They each left a lamp on in case. There are two lamps on the table and they do not touch.', facing='north')

works = c.build('seamline_press_works', (29, 24, 25), 'the press that flattened ore into lining plates for the tunnel, caught with its head halfway down on a block of jade that would not go flat',
                **PAL)
works.fill(0, 0, 0, 28, 0, 24, ['loam', 'gneiss', 'terra', 'shale'])
works.fill(5, 0, 5, 23, 1, 19, ['shale', 'iron', 'shale']).fill(8, 2, 8, 20, 3, 16, 'iron')
# Four posts with a crosshead on them, and the ram down from it, stopping a long way short of what it was meant to reach.
for x, z in ((6, 6), (22, 6), (6, 18), (22, 18)):
    works.fill(x - 1, 2, z - 1, x + 1, 19, z + 1, 'gneiss').fill(x, 2, z, x, 19, z, 'iron').set(x, 20, z, 'sea')
works.fill(5, 17, 5, 23, 19, 19, 'iron').fill(7, 17, 7, 21, 19, 17, 'shale')
works.fill(12, 9, 10, 16, 16, 14, 'iron').fill(13, 9, 11, 15, 16, 13, 'shale')
works.fill(11, 8, 9, 17, 9, 15, 'iron').fill(12, 7, 10, 16, 8, 14, 'rime')
# Plates stacked on the bed, and the jade between the platen and the bed with a glow in it.
for i in range(6):
    works.fill(9 + i % 2, 4 + i // 2, 9, 19 - i % 2, 4 + i // 2, 15, ['shale', 'gneiss', 'iron'][i % 3])
works.fill(12, 5, 11, 16, 6, 13, ['jade', 'jade', 'sea'])
# A catwalk round the press at waist height with a rail, and a stair up the east side.
works.fill(3, 9, 3, 25, 9, 21, 'planks').fill(5, 9, 5, 23, 9, 19, 'air')
works.fill(3, 10, 3, 25, 10, 3, 'fence').fill(3, 10, 21, 25, 10, 21, 'fence').fill(3, 10, 3, 3, 10, 21, 'fence').fill(25, 10, 3, 25, 10, 21, 'fence')
for i in range(8):
    works.set(27, 1 + i, 4 + i, 'stairS')
    if i:
        works.fill(27, 1, 4 + i, 27, i, 4 + i, 'planks')
works.fill(26, 9, 12, 27, 9, 12, 'planks').fill(25, 10, 12, 25, 10, 12, 'air')
# The pump house: a low shed with copper pipes running to the ram and a pressure ring on the post.
works.walls(1, 1, 12, 5, 4, 20, 'terra').fill(1, 5, 12, 5, 5, 20, 'planks').fill(2, 1, 13, 4, 4, 19, 'air')
works.fill(5, 1, 15, 5, 3, 16, 'air').set(2, 1, 14, 'barrel').set(2, 1, 18, 'barrel').set(3, 4, 16, 'hang')
works.line((5, 3, 16), (12, 13, 12), 'copper').line((5, 3, 15), (12, 12, 12), 'copper2')
works.arc(6, 14, 4, 2.2, 0, 360, 'iron', axis='x').arc(6, 14, 4, 1.4, 90, 270, 'red', axis='x').arc(6, 14, 4, 1.4, -90, 90, 'packed', axis='x')
works.set(6, 14, 4, 'sea')
works.litter(1, 1, 27, 23, 'carpet', 0.02).decay(0.04, roles=['planks', 'terra'], keep=1)
works.loot(10, 1, 3, 'south').loot(24, 10, 20, 'north', kind='barrel')
works.stand(20, 1, 20, yaw=225, look='parted')
works.note(15, 1, 4, 'Press Log', 'Plates, ten to the hour, each a finger thick and flat as a table. Then the ram came down on a lump of jade that was not on the sheet.',
           'It went flat to here and no further. It is still going. We took turns holding the lever in case it was waiting to be told.', facing='south')

boss = c.build('seamline_both_of_it', (55, 46, 55), 'the room the crews made to see what the two floors would do given a stage: a drum with a floor and a ceiling that are the same floor and a gap between them that neither will close',
               **PAL)
boss.fill(0, 0, 0, 54, 0, 54, ['gneiss', 'shale', 'terra'])
for x in range(55):
    for z in range(55):
        d = math.hypot(x - 27, z - 27)
        if d <= 26.4:
            ring = int(d // 3)
            boss.set(x, 0, z, 'loam' if ring % 2 == 0 else 'terra')
            boss.set(x, 41, z, 'shale').set(x, 40, z, 'shale').set(x, 39, z, 'shale')
            boss.set(x, 38, z, 'rime' if ring % 2 == 0 else 'packed')
boss.disc(27, 0, 27, 9.4, 'gneiss', inner=8.4).disc(27, 38, 27, 9.4, 'gneiss', inner=8.4)
boss.disc(27, 0, 27, 22.6, 'jade', inner=21.6).disc(27, 38, 27, 22.6, 'jade', inner=21.6)
boss.disc(27, 0, 27, 3.6, 'orange').disc(27, 38, 27, 3.6, 'wool2')
# The drum: posts between floor and ceiling with gaps, red below and white above, a lamp at each end of the stretch, and slits of jade glass.
for k in range(28):
    a = math.radians(k * 360 / 28)
    px, pz = round(27 + 26 * math.cos(a)), round(27 + 26 * math.sin(a))
    boss.fill(px, 1, pz, px, 37, pz, 'gneiss' if k % 2 == 0 else 'shale')
    boss.fill(px, 1, pz, px, 8, pz, 'orange' if k % 2 == 0 else 'red')
    boss.fill(px, 30, pz, px, 37, pz, 'packed' if k % 2 == 0 else 'rime')
    boss.set(px, 9, pz, 'sea').set(px, 29, pz, 'sea')
    b2 = math.radians(k * 360 / 28 + 6.4)
    qx, qz = round(27 + 26 * math.cos(b2)), round(27 + 26 * math.sin(b2))
    boss.fill(qx, 1, qz, qx, 5, qz, 'limeglass').fill(qx, 33, qz, qx, 37, qz, 'limeglass')
boss.disc(27, 6, 27, 26.4, 'gneiss', inner=25.4).disc(27, 32, 27, 26.4, 'gneiss', inner=25.4)
# Teeth: rock standing on the floor and the same rock hanging from the roof, tip to tip and never quite touching.
for k in range(10):
    a = math.radians(k * 36 + 12)
    for r in (14.5, 20.5):
        px, pz = 27 + r * math.cos(a), 27 + r * math.sin(a)
        n = 8 + (k % 3) * 2
        boss.line((px, 1, pz), (px + math.cos(a) * 0.8, n, pz + math.sin(a) * 0.8), 'gneiss' if r < 18 else 'shale', thick=0.7 if r < 18 else 0.5)
        boss.line((px, 37, pz), (px - math.cos(a) * 0.8, 37 - n, pz - math.sin(a) * 0.8), 'rime' if r < 18 else 'packed', thick=0.7 if r < 18 else 0.5)
# The throat: the way in and the way down, a passage through the drum on the south side.
boss.fill(24, 1, 49, 30, 7, 54, 'gneiss').fill(25, 1, 49, 29, 5, 54, 'air').fill(26, 6, 49, 28, 6, 54, 'air')
boss.fill(25, 0, 49, 29, 0, 54, 'shale').fill(24, 8, 49, 30, 8, 54, 'rime').set(27, 5, 50, 'hang').set(25, 1, 51, 'sea').set(29, 1, 51, 'sea')
boss.fill(26, 1, 46, 28, 1, 48, 'jade').fill(25, 1, 48, 29, 1, 48, 'shale')
boss.litter(3, 3, 51, 51, 'carpet', 0.01)
boss.loot(27, 1, 41, 'north').loot(14, 1, 38, 'east')
boss.stand(40, 1, 18, yaw=225, look='parted')
boss.note(27, 1, 38, 'Last Entry', 'We built the room so they would have somewhere to disagree. They agreed to use it. Neither will say which floor it belongs to.',
          'Do not stand in the middle when they are talking. One of them is always about to be right.', facing='north')
boss.lair((27, 1, 27), (27, 1, 50))
