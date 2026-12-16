"""Copy 46, The Faller: one cliff with no top and no bottom. Slate grey rock in sheets, hemp tan rope everywhere, tent orange on whatever a person wears and a thin pale haze that never lifts."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('46')
c.world(sky=0xB8C8D6, fog=0xCFDAE3, clouds=0xF4F8FB, cloud_height=300, fog_start=24, fog_end=170, sun_at=48, daylight=0.78, stars=0.0, sunlight=0xFFE8C8, light=0x2A323C,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='white_ash', chance=0.003)
c.biome('ledge_gardens', grass=0x86A66A, foliage=0x6E9460, water=0x6A8CB0, sky=0xB4C8D6, fog=0xCCDAD8, particle='falling_spore_blossom', chance=0.002, temp=0.6)
c.biome('hawser_reach', grass=0xB8A878, foliage=0x9C9468, water=0x7A88A0, sky=0xC8CCD4, fog=0xDAD6CC, particle='ash', chance=0.003, temp=0.7)
c.biome('slate_face', grass=0x7C8890, foliage=0x6C7C80, water=0x5A6C88, sky=0xA4B4C6, fog=0xBCC8D4, fog_end=140, particle='cloud', chance=0.004, temp=0.4)
c.biome('cloud_decks', grass=0xDCE6EC, foliage=0xC8D8E0, water=0x8CA8C8, sky=0xD8E4EE, fog=0xE8F0F6, fog_end=120, particle='snowflake', chance=0.004, temp=0.2)

c.ground('cliffrock', 'strata', 0x5A6270, accent=0x3C424E, second=0x7C8694)
c.ground('ledge_flag', 'tile', 0x8C9094, accent=0x686C72, second=0xAAAEB2)
c.ground('hawser_weave', 'weave', 0xC8A468, accent=0x8E6E3C, second=0xE2C88C)
c.ground('cloud_chalk', 'crackle', 0xEEF2F6, accent=0xC4D0DC)
c.ore('ledgestone', 0xD8C6A0, 'bar', 'block', 'plate', host='cliffrock')
c.ore('gravitite', 0x6A5C86, 'cube', 'lump', 'ingot', host='cliffrock')
c.ore('ropecoal', 0x3A2E24, 'wire', 'curl', 'coil', host='ledge_flag')
c.ore('windlass_iron', 0xC8643C, 'ring', 'crust', 'disc', host='cliffrock')


def _coil():
    """A ring of rope seen from the front with the loose end trailing off the bottom right and fraying."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            d = math.hypot(x - 7.0, y - 7.0)
            if 3.0 < d < 6.6:
                row += '3' if d < 3.7 or d > 5.9 else ('1' if x + y < 13 else '2')
            else:
                row += '.'
        rows.append(row)
    for x, y, ch in ((11, 11, '2'), (12, 12, '2'), (12, 13, '1'), (13, 13, '1'), (13, 14, 'w'), (14, 14, 'w'), (14, 13, 'w'), (12, 14, 'w'), (13, 15, 'w')):
        rows[y] = rows[y][:x] + ch + rows[y][x + 1:]
    return rows


c.icon('loose_end', 0xC8A468, _coil(), w=0xF2E6C4)
c.food('ledge_biscuit', 'tablet', 0xD8C298, a=0xF0E2BC, b=0xB89C68, c=0x7C6440)
c.food('billy_tea', 'kettle', 0x2E3236, a=0x555B62, b=0x8C5A38, c=0xB9BEC4)

rope = c.mat('c46_rope', 'cloth', 0xC8A060)
tar = c.mat('c46_tar', 'leather', 0x2E2820)
slate = c.mat('c46_slate', 'enamel', 0x5E6878)
steel = c.mat('c46_steel', 'metal', 0xB4BCC4)
orange = c.mat('c46_orange', 'satin', 0xE0702A)
cord = c.mat('c46_cord', 'cloth', 0xB83A2E)
chalk = c.mat('c46_chalk', 'clay', 0xEEF0F2)
lamp = c.mat('c46_lamp', 'energy', 0xFFE3A0)
glassm = c.mat('c46_glass', 'crystal', 0xCFE8F4)
sack = c.mat('c46_sack', 'cloth', 0x8C8068)


@model('fall_line', grip=(8, 1), motion='greatsword')
def fall_line(m):
    """A straight blade marked off in tens like a plumb rule, with a lead bob on a cord hanging from the guard and swinging below the grip."""
    haft(m, -6, 4, 1.8, tar, rope, [(-5, -3), (0, 2)], cap=steel)
    m.box(4.2, 4, 7, 11.8, 5.2, 9, steel)
    m.blade(5.2, 31, 3.4, 0.9, 1.3, slate, steps=6, edge=steel)
    for i in range(7):
        m.box(7.0, 8 + i * 3.4, 6.6, 9.0, 8.6 + i * 3.4, 6.9, chalk)
    m.box(7.6, 8, 7.6, 8.4, 28, 8.4, lamp, glow=True)
    m.beam((11.6, 4.4, 8), (11.6, -2, 8), 0.5, 0.5, cord)
    m.cone(11.6, -6.4, -1.8, 0.3, 1.5, steel, steps=4, facets=8)


@model('datum_pole', grip=(8, 4), motion='staff')
def datum_pole(m):
    """A survey pole in bands of orange and white with a spike at the foot, and at the head a glass level with a bubble that glows."""
    m.box(7.2, -10, 7.2, 8.8, 26, 8.8, chalk)
    for y in range(-8, 26, 4):
        m.box(7.1, y, 7.1, 8.9, y + 2, 8.9, orange)
    m.cone(8, -16, -10, 0.2, 1.1, steel, steps=3, facets=8)
    m.box(5.4, 26, 6.6, 10.6, 28, 9.4, steel)
    m.box(4.6, 28, 7.0, 11.4, 30.6, 9.0, glassm)
    m.box(6.4, 28.6, 7.4, 8.4, 30, 8.6, lamp, glow=True)
    m.box(4.2, 28, 6.8, 5, 30.6, 9.2, steel)
    m.box(11, 28, 6.8, 11.8, 30.6, 9.2, steel)
    m.beam((8, 24, 8), (4, 18, 8), 0.8, 0.8, steel)
    m.beam((8, 24, 8), (12, 18, 8), 0.8, 0.8, steel)


@model('counterweight', grip=(8, 0), motion='hammer')
def counterweight(m):
    """A haft with a yoke on it and a sack of rock tied shut at the neck and corded round the belly, hanging like it was lowered and never raised."""
    haft(m, -8, 12, 1.8, 'wood_spruce', rope, [(-7, -5), (6, 8)], cap=steel)
    m.box(4, 12, 5, 12, 13.2, 11, steel)
    m.cone(8, 13.2, 24, 4.6, 5.8, sack, steps=6, facets=10)
    m.cone(8, 23, 27, 5.6, 1.5, sack, steps=3, facets=10)
    for y in (15.5, 19, 22.5):
        m.cone(8, y, y + 0.9, 5.9, 5.9, cord, steps=1, facets=10)
    m.cone(8, 26.4, 27.8, 2.0, 1.6, rope, steps=1, facets=8)
    m.box(7.2, 27.8, 7.2, 8.8, 30, 8.8, steel)
    m.box(10.6, 15, 5.6, 12.2, 17, 7, slate)
    m.box(3.8, 18, 9.6, 5.4, 20, 11, slate)


@model('piton', grip=(8, 1), motion='dagger')
def piton(m):
    """An iron spike with a ring in the head of it for a rope, a leather grip and a blade ridged like the thread of a screw."""
    haft(m, -4, 4, 1.6, tar, cord, [(-3, -1), (1, 3)], cap=steel)
    m.ring(8, -6.4, 2.0, 0.8, 1.2, steel, segs=10)
    m.box(5.6, 4, 7, 10.4, 5, 9, steel)
    m.blade(5, 18, 2.4, 0.3, 1.4, steel, steps=4, edge=chalk)
    for y in (7.5, 10, 12.5, 15):
        m.box(6.8, y, 6.6, 9.2, y + 0.5, 9.4, slate)


bow('grapple_bow', 'wood_spruce', tar, steel, accent=rope, glow=lamp, length=36, style='long', string='white_wool')

pickaxe('arrest_pick', steel, 'wood_spruce', rope, accent=orange, length=22, style='straight')
toolaxe('hawser_axe', steel, 'wood_spruce', rope, accent=cord, length=20, style='hatchet')
shovel('ledge_spade', steel, 'wood_spruce', rope, length=24, style='square')
hoe('terrace_hoe', steel, 'wood_spruce', rope, length=24, style='hoe')
fishing_rod('belay_line', 'wood_spruce', rope, steel, accent=orange, length=36, style='reel')

charm('spare_rope', rope, cord, accent=steel, style='knot')
charm('carabiner', steel, orange, accent=steel, style='disc')


@model('winch_handle', kind='block')
def winch_handle(m):
    """The crank from a windlass: a shaft with a square end, a bent arm and a wooden grip worn pale where thumbs go."""
    m.box(1.4, 4.6, 6.4, 3, 8.2, 9.6, steel)
    m.box(3, 5.6, 7, 13.6, 7.2, 9, steel)
    m.box(12.2, 7.2, 7, 14, 13.4, 9, steel)
    m.box(11.4, 13.4, 6.6, 15.2, 16.2, 9.4, 'wood_spruce')
    m.box(11.8, 14, 6.4, 14.8, 14.8, 9.6, rope)
    m.box(5, 4.6, 7.4, 6.4, 5.6, 8.6, lamp, glow=True)


@model('belayer_helmet', kind='worn', gui=ICON_VIEW)
def belayer_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 10.6, 15.2, orange)
    m.box(2.2, 10.6, 2.2, 13.8, 12.2, 13.8, orange)
    m.box(4.2, 12.2, 4.2, 11.8, 13.2, 11.8, orange)
    # A hank of rope coiled round the crown: three hoops of it.
    for y in (7.0, 9.0):
        m.box(0.4, y, 0.4, 15.6, y + 1.3, 15.6, rope)
    m.box(0.2, 7.9, 0.2, 15.8, 8.4, 15.8, cord)
    # A peak, and a lamp on the brow that is on whether anyone asked or not.
    m.box(1.6, 5.8, -1.8, 14.4, 6.8, 1.0, tar)
    m.box(5.2, 7.4, -0.8, 10.8, 10.6, 0.8, steel)
    m.box(6.0, 8.0, -1.6, 10.0, 9.8, -0.8, lamp, glow=True)
    # Chin straps down both cheeks and a buckle.
    for x in (1.0, 13.6):
        m.box(x, 0.2, 2.4, x + 1.4, 6.0, 3.6, cord)
    m.box(5, 0.4, 0.8, 11, 1.6, 2.0, cord)
    m.box(7, 0.2, 0.4, 9, 2.0, 1.2, steel)
    m.box(6.8, 12.8, 2.0, 9.2, 14.2, 3.4, steel)


@model('belayer_chestplate', kind='worn', gui=ICON_VIEW)
def belayer_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, tar)
    m.box(3.8, 2.4, 5.2, 12.2, 3.8, 10.8, orange)
    # The harness: two straps crossing the chest and a plate where they meet.
    m.beam((4.6, 12.6, 4.8), (11.2, 4.0, 4.8), 1.5, 0.9, orange)
    m.beam((11.4, 12.6, 4.8), (4.8, 4.0, 4.8), 1.5, 0.9, orange)
    m.box(6.6, 7.6, 3.8, 9.4, 9.8, 4.6, steel)
    m.box(7.4, 8.2, 3.4, 8.6, 9.2, 3.8, lamp, glow=True)
    # Shoulders: padded loops with a clip each.
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        m.box(x0, 9.2, 5.0, x1, 10.8, 11.0, orange)
        m.box(x0 + 0.4, 10.8, 5.6, x1 - 0.4, 12.0, 10.4, tar)
    m.box(0.8, 7.6, 6.4, 1.8, 9.4, 7.6, steel)
    # Rope worn as a bandolier: coils laid across the body from one shoulder to the opposite hip.
    for i in range(7):
        t = i / 6.0
        m.box(3.8 + t * 7.6, 11.6 - t * 8.4, 3.4 + (i % 2) * 0.5, 5.6 + t * 7.6, 13.0 - t * 8.4, 5.2, rope)
    # The back: a webbing frame, a kit bag and the cape's hinge.
    m.box(4.4, 3, 10.6, 11.6, 12.6, 11.4, orange)
    m.box(5.4, 4, 11.4, 10.6, 8.6, 13.0, sack)
    m.box(5.2, 8.4, 11.2, 10.8, 9.4, 13.2, cord)
    m.box(7.2, 12.6, 10.6, 8.8, 14, 11.8, steel)


@model('belayer_leggings', kind='worn', gui=ICON_VIEW)
def belayer_leggings(m):
    m.box(3.2, 11, 5.4, 12.8, 13.6, 10.6, orange)
    m.box(3.0, 10.2, 5.2, 13.0, 11.2, 10.8, tar)
    m.box(7, 10.4, 4.6, 9, 12.6, 5.4, steel)
    # Gear loops along the belt with a clip hanging from each.
    for x in (4.2, 6.4, 9.2, 11.4):
        m.box(x, 9.2, 4.8, x + 0.8, 11, 5.4, cord)
    for cx in (5.4, 10.6):
        m.box(cx - 2.4, 6.2, 5.0, cx + 2.4, 7.8, 11.0, orange)
        m.box(cx - 2.2, 0.6, 5.4, cx + 2.2, 6.2, 10.6, tar)
        for i in range(4):
            m.cone(cx, 1.2 + i * 1.3, 2.2 + i * 1.3, 2.4, 2.4, rope if i % 2 == 0 else cord, zc=8.0, steps=1, facets=8)
        m.box(cx - 0.4, 3.0, 4.2, cx + 0.4, 6.0, 5.0, steel)
    # A coil of rope hung off the left hip in a loop, with the loose end dangling to the knee.
    m.ring(2.4, 8.0, 2.4, 0.8, 1.0, rope, segs=10, plane='yz', zc=8.0)
    m.box(1.8, 3.4, 7.4, 2.6, 7.0, 8.2, rope)


@model('belayer_boots', kind='worn', gui=ICON_VIEW)
def belayer_boots(m):
    for cx in (4.6, 11.4):
        m.box(cx - 2.6, 0.6, 2.2, cx + 2.6, 1.8, 12.3, tar)
        m.cone(cx, 1.8, 6.4, 2.6, 2.1, orange, zc=5.0, steps=3, facets=10)
        # Rope laced up the shin in a cross.
        for i in range(3):
            m.box(cx - 2.4, 6.2 + i * 2.2, 6.4, cx + 2.4, 6.8 + i * 2.2, 11.4, rope if i % 2 == 0 else cord)
        m.box(cx - 2.4, 12.4, 6.4, cx + 2.4, 13.4, 11.4, tar)
        # Crampons under the sole: six steel spikes, and one at the toe.
        for dx, dz in ((-1.4, 3.4), (1.4, 3.4), (-1.4, 6.0), (1.4, 6.0), (-1.4, 9.0), (1.4, 9.0)):
            m.cone(cx + dx, -1.2, 0.6, 0.15, 0.55, steel, zc=dz, steps=2, facets=6)
        m.box(cx - 0.5, 0.8, 1.0, cx + 0.5, 2.4, 2.4, steel)


@armor('belayer')
def belayer(s):
    """A hard orange cap with a rope hank round its crown and a lamp on the brow, a chest strapped across in webbing with coils worn as a bandolier,
    rope-skirted legs and boots laced up in a cross. Behind, a wing cut from tent cloth in stripes, laced down the edge, the way a windsock is."""
    s.ramp('web', ['FFB878', 'EE843C', 'B8521E', '7A3414'], 'OoqQ')
    s.ramp('rope', ['F4DEA8', 'D4B070', 'A88444', '6E5224'], 'RrsS')
    s.ramp('steel', ['EDF1F4', 'B4BCC4', '7C858E', '4A5058'], 'MmnN')
    s.ramp('tar', ['5A4E44', '3A322A', '221C16'], 'TtX')
    s.dot('L', 0xFFE3A0)
    s.dot('C', 0xB83A2E)
    s.dot('K', 0x161412)

    h = s.head
    h.shade('web')
    h.map('f', ['OOOOOOOo', 'RrRrRrRr', 'OoLLLLoq', 'TTTTTTTT', 'MLLMMLLM', 'rRrRRrRr', 'rRrCCrRr', 'sSsMMsSs'])
    h.map('r', ['OOOOOOoq', 'RrRrRrRr', 'OoOOOOoq', 'TTTTTTqq', 'rRrTTRrr', 'rRrCRrRr', 'rRrCRrRr', 'sSsCSsSs'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['OOOOOOOo', 'RrRrRrRr', 'OoOOOOoq', 'TTTTTTTT', 'rRrRRrRr', 'rRrRRrRr', 'rRsRRsRr', 'sSsSSsSs'])
    h.map('t', ['OOOOOOOo', 'OoooooOq', 'OoRRRRoq', 'OoRrrRoq', 'OoRrrRoq', 'OoRRRRoq', 'OoooooOq', 'qQqQQqQq'])
    for face in 'frbl':
        s.hat.map(face, ['OoOoOoOo', 'RrRrRrRr', 'OoOoOoOq', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['........', '..OOOO..', '..OqqO..', '..OqqO..', '..OqqO..', '..OOOO..', '........', '........'])

    b = s.body
    b.shade('web')
    b.map('f', ['OooOOooQ', 'TOoMMoOT', 'ToOOOOoT', 'TOoLLoOT', 'ToOMMOoT', 'TOoORoOT', 'ToORrOoT', 'TOoRrOoT', 'TooOOooT', 'OoCCCCoQ', 'TOoOOoOT', 'sSTTTTSs'])
    for y in range(1, 11):
        b.put('f', 1 + (y // 2) % 5, y, 'R' if y % 2 else 'r')
    b.map('b', ['OooOOooQ', 'TOoOOoOT', 'TOoRRoOT', 'TOoRrRoT', 'ToOCCOoT', 'TOoSsOoT', 'ToORRoOT', 'TOoOOoOT', 'TooOOooT', 'OoCCCCoQ', 'TOoOOoOT', 'sSTTTTSs'])
    for face in 'rl':
        b.map(face, ['OooQ', 'TOoT', 'ToOT', 'TOoT', 'RrRr', 'ToOT', 'TOoT', 'RrRr', 'ToOT', 'TOoT', 'OooQ', 'sTTs'])
    b.map('t', ['OooOOooQ', 'RrRRRrRr', 'OooOOooQ', 'qQqQQqQq'])
    a = s.arm
    a.shade('web')
    for face in 'frbl':
        a.map(face, ['OooQ', 'TOoT', 'ToOT', 'RrRr', 'sSsS', 'TOoT', 'ToOT', 'TOoT', 'RrRr', 'sSsS', 'TOoT', 'sTTs'])
    a.map('t', ['OooQ', 'ORRQ', 'ORRQ', 'sSSs'])
    w = s.waist
    w.shade('web')
    for face in 'fb':
        w.map(face, ['TTTTTTTT', 'OoCoCoOq', 'ToOMMOoT', 'RrRrRrRr', 'ToOOOOoT', 'sSsSSsSs'], y=6)
    w.map('r', ['TTTT', 'OoCq', 'ToOT', 'RrRr', 'ToOT', 'sSSs'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('web')
    for face in 'frbl':
        g.map(face, ['TTTT', 'ToOT', 'TOoT', 'RrRr', 'sSsS', 'TOoT', 'ToOT', 'RrRr', 'sSsS', 'TOoT', 'ToOT', 'sTTs'])
    g.map('f', ['TTTT', 'ToOT', 'MmoT', 'RrRr', 'sSsS', 'TOoT', 'ToOT', 'RrRr', 'sSsS', 'TOoT', 'ToOT', 'sTTs'])
    f = s.foot
    f.shade('web')
    for face in 'frbl':
        f.map(face, ['TTTT', 'RrRr', 'CCCC', 'RrRr', 'ToOT', 'sSSs'], y=6)
    f.map('f', ['TTTT', 'RrRr', 'CCCC', 'RrRr', 'ToOT', 'MmmM'], y=6)
    f.map('u', ['MmmM', 'KnnK', 'MmmM', 'KnnK'])

    # The wing: tent cloth in stripes, laced down the leading edge with rope, with a patch sewn on and a lamp lit in the corner of it.
    wings(s, 'web', 'wing', lining='rope', edge='steel')
    k = s.wing
    rows = copykit.armor_tool.WING_SHAPES['wing']
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '#':
                continue
            if y % 5 in (1, 2):
                k.put('b', x, y, 'R' if y % 5 == 1 else 'r')
            if x == 0 or (x % 3 == 0 and y % 2 == 0):
                k.put('f', 9 - x, y, 'C' if y % 4 == 0 else 'O')
    for y in range(5, 9):
        for x in range(3, 6):
            k.put('b', x, y, 'S' if (x + y) % 2 else 's')
    k.put('b', 4, 4, 'L')


# Who is still out there.

@humanoid('faller_ropehand')
def ropehand(s):
    """A rope hand in a tarred coat with an orange sleeve band, a flat cap, a hank of rope across one shoulder and a hook on the belt."""
    s.ramp('coat', ['6A5E50', '4E443A', '362E26', '221C16'], 'CcdD')
    s.ramp('band', ['FFB878', 'EE843C', 'B8521E'], 'OoX')
    s.ramp('skin', ['E6C8BC', 'C4A296', '9A7C72'], 'Hhj')
    s.ramp('rope', ['F4DEA8', 'D4B070', 'A88444'], 'RrS')
    s.cover('coat')
    s.body.rect('f', 0, 5, 7, 5, 'D')
    s.body.vline('f', 4, 0, 11, 'd')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcdD', 'OOOO', 'OoOo', 'CcdD', 'CcdD', 'CcdD', 'CcdD', 'CcdD', 'CcdD', 'CcdD', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 5.4, 0, 9.6, 1.4, 9.6, '362E26')
    k.at(0, 5.0, -5.6, 9.6, 0.8, 3.0, '221C16')
    for i in range(5):
        k.at(-0.8 + i * 0.6, 2.8 - i * 1.5, -0.2, 2.4, 1.2, 5.6, 'D4B070' if i % 2 else 'A88444')
    k.at(4.6, -2.2, 3.2, 0.8, 3.6, 0.8, 'B4BCC4')
    k.at(4.6, -4.2, 3.2, 1.6, 0.8, 0.8, 'B4BCC4')


@humanoid('faller_spotter')
def spotter(s):
    """A thin watcher in a pale hooded coat with a pair of long glasses at the eyes and a pennant on a pole down the back."""
    s.ramp('coat', ['F4F6F8', 'D4DAE0', 'A4ACB6', '6C7480'], 'WwvV')
    s.ramp('band', ['FFB878', 'EE843C', 'B8521E'], 'OoX')
    s.ramp('steel', ['EDF1F4', 'B4BCC4', '7C858E'], 'MmN')
    s.cover('coat')
    for part in (s.body, s.arm, s.leg):
        part.shade('coat')
    s.body.rect('f', 3, 0, 4, 11, 'O')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('coat')
    s.head.rect('f', 1, 3, 6, 4, 'V').rect('f', 2, 5, 5, 7, 'v')
    k = s.kit
    k.at(-1.6, -0.4, -4.6, 1.8, 1.8, 4.4, 'B4BCC4')
    k.at(1.6, -0.4, -4.6, 1.8, 1.8, 4.4, 'B4BCC4')
    k.at(0, -0.4, -3.2, 5.0, 0.8, 0.8, '7C858E')
    k.at(0, 6.0, 3.6, 0.6, 14.0, 0.6, '6C7480')
    k.at(0, 11.6, 4.8, 0.4, 3.2, 4.4, 'EE843C')


@humanoid('faller_cutter')
def cutter(s):
    """The one who drops. Broad in a red wool cap and a harness of black straps with hooks on every one, and a loop of rope round the axe haft."""
    s.ramp('wool', ['D85A4A', 'B83A2E', '8A2820', '5A1810'], 'CcdD')
    s.ramp('strap', ['4A4038', '2E2820', '1A1612'], 'TtX')
    s.ramp('skin', ['E6C8BC', 'C4A296', '9A7C72'], 'Hhj')
    s.ramp('steel', ['EDF1F4', 'B4BCC4', '7C858E'], 'MmN')
    s.cover('strap')
    s.body.shade('strap')
    s.body.rect('f', 0, 0, 7, 1, 'M')
    for x in (1, 6):
        s.body.vline('f', x, 0, 11, 'C')
    s.body.hline('f', 5, 0, 7, 'C')
    s.arm.shade('strap', tone=1)
    s.leg.shade('strap', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 7, 2, 'C').rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    for face in 'rbl':
        s.head.rect(face, 0, 0, 7, 2, 'c')
    k = s.kit
    k.at(0, 5.6, 0, 9.8, 1.8, 9.8, 'B83A2E')
    for sign in (-1, 1):
        k.at(sign * 4.4, 1.4, -2.0, 1.0, 1.0, 1.0, 'B4BCC4')
        k.at(sign * 4.4, 0.0, -2.0, 0.6, 1.8, 0.6, 'B4BCC4')
    k.at(0, 0.4, 3.8, 6.4, 5.4, 1.6, '5A1810')


@humanoid('faller_passer')
def passer(s):
    """A man in an orange jacket and a red helmet with the lamp still on, a trailing line of cut rope behind him and an expression of polite regret."""
    s.ramp('jacket', ['FFB878', 'EE843C', 'B8521E', '7A3414'], 'OoqQ')
    s.ramp('trouser', ['6A88B8', '486894', '2E4670'], 'BbX')
    s.ramp('skin', ['E6C8BC', 'C4A296', '9A7C72'], 'Hhj')
    s.cover('jacket')
    s.body.rect('f', 0, 9, 7, 11, 'b')
    s.body.vline('f', 4, 0, 8, 'q')
    s.arm.shade('jacket', tone=1)
    s.leg.shade('trouser')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 2, 4, 'X').rect('f', 5, 3, 6, 4, 'X').hline('f', 6, 2, 5, 'h').hline('f', 7, 3, 4, 'j')
    k = s.kit
    k.at(0, 5.4, 0, 9.4, 2.4, 9.4, 'B83A2E')
    k.at(0, 6.4, -4.8, 2.4, 1.6, 0.8, 'FFE3A0', glow=True)
    for i in range(5):
        k.at(0.4 * (i % 2), 1 + i * 2.4, 4.6, 0.7, 2.4, 0.7, 'D4B070' if i % 2 else 'A88444')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(rock='cc:cliffrock', flag='cc:ledge_flag', weave='cc:hawser_weave', chalk='cc:cloud_chalk', spr='spruce_planks', sprlog='spruce_log[axis=y]',
           beamx='stripped_spruce_log[axis=x]', beamz='stripped_spruce_log[axis=z]', beamy='stripped_spruce_log[axis=y]', fence='spruce_fence', slab='spruce_slab[type=bottom]',
           slabt='spruce_slab[type=top]', hay='hay_block[axis=y]', web='cobweb', chain='iron_chain[axis=y]', chainx='iron_chain[axis=x]', chainz='iron_chain[axis=z]',
           lamp='lantern', hang='lantern[hanging=true]', barrel='barrel[facing=up]', ladder='ladder[facing=south]', ladn='ladder[facing=north]', bars='iron_bars', iron='iron_block',
           white='white_concrete', orange='orange_wool', wool='white_wool', carpet='orange_carpet', carpetw='white_carpet', loom='loom[facing=south]', camp='campfire[lit=true]',
           bamboo='stripped_bamboo_block[axis=y]', black='black_concrete', stairs='spruce_stairs[facing=south]', stairn='spruce_stairs[facing=north]', staire='spruce_stairs[facing=east]',
           stairw='spruce_stairs[facing=west]', stool='spruce_slab[type=top]', table='spruce_pressure_plate', cauldron='cauldron', grind='grindstone[face=floor,facing=north]',
           bedf='orange_bed[facing=north,part=foot]', bedh='orange_bed[facing=north,part=head]')

net = c.build('faller_net_station', (31, 22, 31), 'the catch post: a net hung between four posts for a man who goes past about every four minutes, built to be quicker than him', **PAL)
net.fill(0, 0, 0, 30, 0, 30, ['flag', 'flag', 'weave', 'rock'])
net.fill(3, 0, 3, 27, 0, 27, ['weave', 'weave', 'flag'])
# Four posts, a frame at the height of the net and a second frame above it that the lamps hang from.
for px, pz in ((6, 6), (24, 6), (6, 24), (24, 24)):
    net.fill(px, 1, pz, px, 15, pz, 'sprlog').fill(px - 1, 1, pz - 1, px + 1, 1, pz + 1, 'flag').set(px, 16, pz, 'lamp')
net.fill(6, 7, 6, 24, 7, 6, 'beamx').fill(6, 7, 24, 24, 7, 24, 'beamx').fill(6, 7, 6, 6, 7, 24, 'beamz').fill(24, 7, 6, 24, 7, 24, 'beamz')
net.fill(6, 15, 6, 24, 15, 6, 'beamx').fill(6, 15, 24, 24, 15, 24, 'beamx').fill(6, 15, 6, 6, 15, 24, 'beamz').fill(24, 15, 6, 24, 15, 24, 'beamz')
# The net itself: a sheet of web with ropes laced across it every third block.
net.fill(7, 7, 7, 23, 7, 23, 'web')
for i in range(9, 23, 3):
    net.fill(i, 7, 7, i, 7, 23, 'chainz').fill(7, 7, i, 23, 7, i, 'chainx')
# A ladder up two of the posts and a hook for the lamps on the high frame.
net.fill(6, 1, 7, 6, 8, 7, 'ladder').fill(24, 1, 23, 24, 8, 23, 'ladn')
for x in (12, 18):
    net.fill(x, 12, 6, x, 14, 6, 'chain').set(x, 11, 6, 'hang').fill(x, 12, 24, x, 14, 24, 'chain').set(x, 11, 24, 'hang')
# Under the net: a fire, benches in a ring and the stacks of what the crew kept to hand.
net.set(15, 1, 15, 'camp')
for x, z, st in ((13, 15, 'staire'), (17, 15, 'stairw'), (15, 13, 'stairs'), (15, 17, 'stairn')):
    net.set(x, 1, z, st)
net.fill(10, 1, 20, 13, 1, 20, 'hay').fill(10, 2, 20, 12, 2, 20, 'hay').fill(10, 3, 20, 10, 3, 20, 'hay')
net.fill(19, 1, 10, 19, 2, 12, 'barrel').fill(20, 1, 10, 20, 1, 12, 'barrel')
# The tally board: a black sheet with white marks in fives, and a rope hung off a post to show how many times the net held.
net.fill(2, 2, 14, 2, 6, 20, 'black')
for z in (14, 15, 17, 18, 20):
    net.fill(2, 3, z, 2, 5, z, 'white')
net.fill(2, 2, 13, 2, 7, 13, 'beamy').fill(2, 2, 21, 2, 7, 21, 'beamy').fill(2, 7, 13, 2, 7, 21, 'beamz')
# The bunkhouse in the far corner: low, planked, a roof of slabs and a lamp.
net.walls(20, 1, 20, 29, 4, 29, 'spr')
net.fill(20, 5, 20, 29, 5, 29, 'beamx').fill(21, 5, 21, 28, 5, 28, 'slab')
net.fill(20, 1, 24, 20, 3, 25, 'air').fill(24, 1, 20, 25, 3, 20, 'air')
net.set(21, 1, 28, 'bedf').set(21, 1, 27, 'bedh').set(25, 1, 28, 'bedf').set(25, 1, 27, 'bedh')
net.set(28, 1, 28, 'barrel').set(28, 1, 27, 'barrel').set(23, 4, 23, 'hang').set(27, 3, 20, 'bars')
# A rail of posts all the way round with lamps on every other one, and a chain between.
for i in range(0, 31, 3):
    for px, pz in ((i, 0), (i, 30), (0, i), (30, i)):
        net.fill(px, 1, pz, px, 2, pz, 'fence')
        if i % 6 == 0:
            net.set(px, 3, pz, 'lamp')
net.litter(2, 2, 28, 28, 'carpetw', 0.03).decay(0.05, roles=['spr', 'beamx'], keep=2)
net.loot(26, 1, 26, 'west').loot(12, 1, 3, 'south', kind='barrel')
net.stand(16, 1, 4, yaw=180, look='belayer')
net.note(15, 1, 12, 'Catch Book', 'Day 1. Caught him. The net held and so did he. He thanked it and asked which way was down.\nDay 1. We said down. He said that was what he had thought.',
         'Catch 14. We have stopped asking if he is all right. He says he is. He says sorry about the net.\nThe net is the fourth we have strung. The first three were fine. They were in the wrong place, which was every place he was not.', facing='north')

winch = c.build('faller_winch_house', (25, 26, 25), 'the capstan house: a drum and four spokes that took in line from a bucket on the face, and a cage that still waits at the top of its rope', **PAL)
winch.fill(0, 0, 0, 24, 0, 24, ['flag', 'weave', 'rock'])
winch.disc(12, 0, 12, 11.4, 'flag').disc(12, 0, 12, 9.4, 'weave')
winch.tower(12, 1, 8, 12, 10.4, ['spr', 'spr', 'sprlog', 'rock'], inside='air')
for y in range(9, 19):
    winch.disc(12, y, 12, 11.2 - 1.05 * (y - 9), 'spr' if y % 2 else 'slab')
winch.disc(12, 19, 12, 1.5, 'beamy')
winch.fill(12, 20, 12, 12, 24, 12, 'sprlog').set(12, 25, 12, 'lamp')
for x, z in ((12, 1), (12, 23), (1, 12), (23, 12)):
    winch.fill(x - 1, 1, z - 1, x + 1, 3, z + 1, 'air')
    winch.fill(x - 2, 1, z - 1, x - 2, 4, z - 1, 'sprlog') if x == 12 else winch.fill(x - 1, 1, z - 2, x - 1, 4, z - 2, 'sprlog')
for x, z in ((12, 2), (12, 22), (2, 12), (22, 12)):
    winch.set(x, 4, z, 'air')
for a in range(20, 360, 40):
    r = math.radians(a)
    winch.set(12 + 10.4 * math.cos(r), 5, 12 + 10.4 * math.sin(r), 'bars')
# The drum, hooped in rope and bamboo in turn, and its cap, and four spokes with a barrel on the end of each for a handhold.
for y in range(1, 8):
    winch.disc(12, y, 12, 2.6, 'hay' if y % 2 else 'bamboo')
winch.disc(12, 8, 12, 3.2, 'beamy')
for dx, dz, st in ((1, 0, 'beamx'), (-1, 0, 'beamx'), (0, 1, 'beamz'), (0, -1, 'beamz')):
    winch.line((12 + dx * 3, 4, 12 + dz * 3), (12 + dx * 8, 4, 12 + dz * 8), st)
    winch.set(12 + dx * 8, 3, 12 + dz * 8, 'barrel')
winch.set(12, 9, 12, 'iron')
# The cage in the north end: iron bars hung from a chain up to the beam, a floor of slabs and the load still in it.
winch.fill(10, 6, 5, 14, 6, 9, 'slabt').fill(10, 6, 5, 10, 9, 5, 'bars').fill(14, 6, 5, 14, 9, 5, 'bars').fill(10, 6, 9, 10, 9, 9, 'bars').fill(14, 6, 9, 14, 9, 9, 'bars')
winch.fill(12, 10, 7, 12, 16, 7, 'chain').fill(11, 7, 7, 13, 7, 7, 'barrel')
winch.fill(5, 1, 18, 8, 1, 21, 'slab').fill(5, 2, 18, 5, 2, 21, 'fence').set(7, 2, 19, 'lamp').set(18, 1, 18, 'bedf').set(18, 1, 17, 'bedh').set(20, 1, 18, 'barrel').set(20, 1, 19, 'barrel')
winch.fill(19, 1, 6, 21, 1, 6, 'barrel').set(8, 6, 12, 'hang').set(16, 6, 12, 'hang').set(12, 7, 16, 'hang')
winch.litter(2, 2, 22, 22, 'carpetw', 0.03).decay(0.05, roles=['spr'], keep=3)
winch.loot(5, 1, 12, 'east').loot(19, 1, 12, 'west', kind='barrel')
winch.stand(12, 1, 18, yaw=180, look='belayer')
winch.note(12, 1, 16, 'Winch Rota', 'Two turns up. One turn down. Never on the quarter hour: he comes past about then.\nNobody has timed it. We all know it is a little under four minutes. The handle is worn on that side.',
           'The cage is the last thing we hoisted. It is at the height we let go of it. It does not come down and it does not go up.', facing='north')

walk = c.build('faller_rope_walk', (41, 14, 15), 'the long shed where line was laid: forty paces of it, because that is how long rope has to be before it is any use to anyone', **PAL)
walk.fill(0, 0, 0, 40, 0, 14, ['flag', 'weave', 'rock'])
walk.fill(1, 0, 4, 39, 0, 10, ['weave', 'weave', 'flag'])
walk.walls(0, 1, 0, 40, 5, 14, 'spr')
for x in range(0, 41, 5):
    walk.fill(x, 1, 0, x, 5, 0, 'sprlog').fill(x, 1, 14, x, 5, 14, 'sprlog')
for x in range(3, 40, 5):
    walk.fill(x, 2, 0, x + 1, 4, 0, 'bars').fill(x, 2, 14, x + 1, 4, 14, 'bars')
walk.fill(0, 1, 6, 0, 4, 8, 'air').fill(40, 1, 6, 40, 4, 8, 'air')
walk.fill(0, 5, 0, 40, 5, 0, 'beamx').fill(0, 5, 14, 40, 5, 14, 'beamx')
walk.gable(0, 6, 0, 40, 14, 'spruce_stairs', ridge='slab', overhang=0, end='spr', axis='x')
# Three strands laid down the middle of the floor, hung from posts every eight blocks, and the walk's frames along both sides with a bench between.
for z in (5, 7, 9):
    walk.fill(3, 3, z, 37, 3, z, 'chainx')
    for x in range(3, 38, 8):
        walk.fill(x, 1, z, x, 3, z, 'fence')
for x in range(5, 37, 6):
    walk.set(x, 1, 2, 'loom').set(x, 1, 12, 'loom')
walk.fill(6, 1, 1, 36, 1, 1, 'slab').fill(6, 1, 13, 36, 1, 13, 'slab')
for x in (10, 20, 30):
    walk.set(x, 5, 7, 'hang')
walk.fill(36, 1, 4, 39, 3, 5, 'hay').fill(36, 1, 9, 39, 2, 10, 'hay').fill(2, 1, 4, 3, 2, 5, 'barrel')
walk.set(2, 1, 10, 'grind').set(3, 1, 10, 'barrel').set(2, 1, 12, 'cauldron')
# Two stone flues through the roof, and a lamp hung under the eave at every post.
for x in (8, 32):
    walk.fill(x, 6, 3, x + 1, 12, 4, 'rock').fill(x, 13, 3, x + 1, 13, 4, 'flag')
for x in range(0, 41, 5):
    walk.set(x, 4, -1, 'hang') if False else None
walk.fill(2, 6, 7, 2, 9, 7, 'sprlog').fill(2, 9, 7, 6, 9, 7, 'beamx').fill(6, 6, 7, 6, 8, 7, 'chain').fill(5, 4, 7, 7, 5, 7, 'hay')
walk.litter(2, 2, 38, 12, 'carpetw', 0.03).decay(0.05, roles=['spr', 'slab'], keep=2)
walk.loot(38, 1, 7, 'west').loot(2, 1, 2, 'south', kind='barrel')
walk.stand(20, 1, 7, yaw=90, look='belayer')
walk.note(21, 1, 3, 'Order Book', 'Four hundred fathom. Delivered. Four hundred more. Delivered. Four hundred more.\nThe foreman asked what the rope was for. The answer was "down". He has not asked again.',
          'We have laid a great deal of line. A great deal of it went over the edge and did not come back. Some of it came up with nobody on the end. Some of it came up with somebody.', facing='north')

boss = c.build('faller_last_ledge', (55, 40, 55), 'the landing: a round deck the crews built below the place he goes past, big enough that he could not miss it, and he has not missed it yet', **PAL)
boss.fill(0, 0, 0, 54, 0, 54, ['flag', 'weave', 'rock'])
boss.disc(27, 0, 27, 26.4, 'flag').disc(27, 0, 27, 24.4, 'weave').disc(27, 0, 27, 19.4, 'flag').disc(27, 0, 27, 17.4, 'weave')
boss.disc(27, 0, 27, 6.4, 'rock').disc(27, 0, 27, 4.4, 'flag').disc(27, 0, 27, 2.4, 'weave')
# Eight rings of marks laid as a target: white then orange, so that anyone can see the middle from above.
for x in range(55):
    for z in range(55):
        d = math.hypot(x - 27, z - 27)
        if 8.6 <= d <= 16.4:
            boss.set(x, 0, z, 'white' if int((d - 8.6) / 2) % 2 == 0 else 'orange')
# A wall round the edge, a man high, with a rail of chain on top, a lamp every eight blocks and a gap at each point of the compass.
for a in range(0, 360, 3):
    r = math.radians(a)
    px, pz = round(27 + 26.2 * math.cos(r)), round(27 + 26.2 * math.sin(r))
    gap = any(abs(((a - g + 180) % 360) - 180) < 9 for g in (0, 90, 270))
    if not gap:
        boss.fill(px, 1, pz, px, 3, pz, ['rock', 'flag', 'rock'])
        if a % 24 == 0:
            boss.set(px, 4, pz, 'lamp')
# Six masts on the deck, each a tall log stepped in flag, each hung with a chain and a lamp, and an arch of rope between pairs.
for k in range(6):
    r = math.radians(k * 60 + 30)
    mx, mz = round(27 + 21 * math.cos(r)), round(27 + 21 * math.sin(r))
    boss.fill(mx - 1, 1, mz - 1, mx + 1, 1, mz + 1, 'flag').fill(mx, 2, mz, mx, 16, mz, 'sprlog').set(mx, 17, mz, 'lamp')
    boss.fill(mx + 1, 12, mz, mx + 1, 15, mz, 'chain').set(mx + 1, 11, mz, 'hang')
for k in range(6):
    a0, a1 = math.radians(k * 60 + 30), math.radians(k * 60 + 90)
    boss.line((27 + 21 * math.cos(a0), 14, 27 + 21 * math.sin(a0)), (27 + 21 * math.cos(a1), 14, 27 + 21 * math.sin(a1)), 'chainx')
# Crates and coils against the wall for somewhere to stand behind, kept clear of the middle.
for a in range(10, 360, 40):
    r = math.radians(a)
    boss.set(27 + 23 * math.cos(r), 1, 27 + 23 * math.sin(r), 'barrel').set(27 + 22.4 * math.cos(r + 0.07), 1, 27 + 22.4 * math.sin(r + 0.07), 'hay')
# The way down: a shaft house at the south edge, a doorway, a stair going nowhere visible and a lamp over it.
boss.fill(23, 1, 47, 31, 7, 53, 'spr').fill(24, 1, 47, 30, 6, 52, 'air').fill(27, 1, 47, 27, 4, 47, 'air').fill(26, 1, 47, 28, 3, 47, 'air')
boss.fill(23, 8, 47, 31, 8, 53, 'beamx').fill(24, 8, 48, 30, 8, 52, 'slab')
for x in (23, 31):
    boss.fill(x, 1, 47, x, 7, 47, 'sprlog').fill(x, 1, 53, x, 7, 53, 'sprlog')
boss.fill(25, 1, 50, 29, 1, 52, 'rock').set(27, 1, 51, 'weave').fill(26, 2, 50, 28, 2, 50, 'bars').set(27, 6, 49, 'hang').set(25, 1, 48, 'lamp').set(29, 1, 48, 'lamp')
boss.gable(23, 9, 47, 31, 53, 'spruce_stairs', ridge='slab', overhang=1, end='spr', axis='x')
boss.litter(3, 3, 51, 51, 'carpetw', 0.015)
boss.loot(27, 1, 41, 'north').loot(12, 1, 36, 'east')
boss.stand(40, 1, 18, yaw=225, look='belayer')
boss.note(27, 1, 38, 'Last Page', 'We built the last ledge under the one he goes past. If he hits it, he stops. It is very wide. He is very good at missing it.',
          'Hold on to something. He has been falling since 1998 and has never once touched down. Whatever he lands on will not be glad.', facing='north')
boss.lair((27, 1, 27), (27, 1, 51))
