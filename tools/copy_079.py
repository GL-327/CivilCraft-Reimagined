"""Copy 79, Rust Sea: a dusk that never ends over iron flakes. Rust red and oxblood, the grey of bare steel and one red lamp that is still on."""

import math
import random

from copykit import *  # noqa: F401,F403

c = Copy('79')
c.world(sky=0x5A2E22, fog=0x7A4430, clouds=0x9A5A3C, cloud_height=300, fog_end=260, sun_at=84, daylight=0.72, stars=0.0, sunlight=0xFFB27A, light=0x2A1610,
        music='minecraft:music.game', particle='ash', chance=0.003)
c.biome('flake_dunes', grass=0x9A5030, water=0x6A3A2A, sky=0x6A3626, fog=0x8A5036, particle='ash', chance=0.006, temp=1.2)
c.biome('hull_fields', grass=0x7A4A38, water=0x5A3428, sky=0x56302A, fog=0x744434, particle='crimson_spore', chance=0.006, temp=1.0)
c.biome('plate_mesas', grass=0x8A5A3C, water=0x6A4A34, sky=0x683C2A, fog=0x88543A, particle='ash', chance=0.004, temp=1.1)
c.biome('the_drain', grass=0x6A3A2C, water=0x4A2A22, sky=0x4A2820, fog=0x683A2C, fog_end=140, particle='smoke', chance=0.004, temp=0.9)

c.ground('flake_sand', 'sand', 0x8A4A2C, accent=0xC4743C)
c.ground('rust_scale', 'scales', 0x7A3A24, accent=0xB46230)
c.ground('hull_plate', 'plate', 0x6A4A46, accent=0xA2594A, second=0x34262A)
c.ground('thin_plate', 'crackle', 0xA8643A, accent=0x3E2216)
c.ore('walkersteel', 0x9DB0BA, 'bar', 'block', 'ingot', host='rust_scale')
c.ore('oxblood', 0x8C1C20, 'vein', 'crust', 'gem', host='hull_plate')
c.ore('boltcore', 0xF0A838, 'cube', 'beads', 'disc', host='hull_plate')
c.ore('flake', 0xF4C8A8, 'flake', 'flakes', 'shard', host='flake_sand')
c.icon('walker_lamp', 0xE0402C, ['', '', '.....kkkkkk', '....k112233k', '...k11122334k', '...k11222334k', '...k12223344k', '...k22233444k', '...k22334444k', '....k334444k',
                                  '....kkkkkkkk', '...ksksksksk', '....kkmmmkk', '......kmk'], k=0x30343A, s=0x8A949C, m=0x555B62)
c.food('tinned_ration', 'jar', 0xB8A47C, a=0xC9442E, b=0xE8D8A0, c=0x6A6A70)
c.food('boiler_tea', 'kettle', 0x7C7C84, a=0x9A5A34, b=0xC09060, c=0x4A2A1A)

steel = c.mat('c79_steel', 'metal', 0x8C9AA2, pits=3)
rustm = c.mat('c79_rust', 'metal', 0x8A4A2C, pits=8)
hullm = c.mat('c79_hull', 'metal', 0x6E4A44, rivets=True)
darkm = c.mat('c79_dark', 'metal', 0x2A2A30)
brass = c.mat('c79_brass', 'metal', 0xB8883C)
oxm = c.mat('c79_ox', 'enamel', 0x7A1C1C)
leather = c.mat('c79_leather', 'leather', 0x4A3224)
lampg = c.mat('c79_lamp', 'energy', 0xFF3A2A)


@model('walker_cleaver', grip=(8, 1), motion='greatsword')
def walker_cleaver(m):
    """A slab cut off a thigh plate: square at the end, one edge ground and the rest left as it came, with the rivet holes still in it."""
    haft(m, -6, 4, 1.9, leather, brass, [(-5, -3), (0, 2)], cap=hullm)
    m.box(4.4, 4, 6.5, 11.6, 5.6, 9.5, darkm)
    m.slab(5.2, 5.6, 11.0, 27, 1.6, hullm)
    m.slab(11.0, 8, 12.1, 26, 1.0, steel)
    m.slab(4.6, 5.6, 5.3, 25, 1.2, rustm)
    m.slab(5.2, 27, 9.4, 29.4, 1.4, hullm)
    m.slab(4.8, 25, 5.6, 28.4, 1.0, rustm)
    for y in (8, 13, 18, 23):
        m.box(7.2, y, 7.1, 8.4, y + 1.1, 8.9, darkm)
        m.box(7.5, y + 0.2, 6.9, 8.1, y + 0.8, 9.1, steel)
    m.box(9.2, 6, 7.3, 9.9, 24, 8.7, lampg, glow=True)


@model('spotting_lance', grip=(8, 6), motion='polearm')
def spotting_lance(m):
    """A rod with a bracket at the top and a lens in it, for telling the big guns where to look, and a cap at the heel."""
    m.box(7.2, -12, 7.2, 8.8, 25, 8.8, 'wood_dark_oak')
    for y in (-8, 0, 8, 16):
        m.box(6.8, y, 6.8, 9.2, y + 1, 9.2, steel)
    m.box(6.6, -13.4, 6.6, 9.4, -11.6, 9.4, hullm)
    m.box(5.4, 25, 6.4, 10.6, 26.4, 9.6, darkm)
    m.box(5.4, 26.4, 6.4, 6.4, 31, 9.6, steel)
    m.box(9.6, 26.4, 6.4, 10.6, 31, 9.6, steel)
    m.box(5.4, 31, 6.4, 10.6, 32, 9.6, steel)
    m.box(6.6, 26.6, 6.6, 9.4, 30.4, 9.4, oxm)
    m.box(7.2, 27.4, 5.8, 8.8, 29.6, 6.6, lampg, glow=True)
    m.box(7.6, 8, 6.7, 8.4, 22, 7.2, lampg, glow=True)


bow('rivet_bow', hullm, 'wood_dark_oak', darkm, accent=steel, glow=lampg, length=34, style='recurve', string='white_wool')


@model('piston_maul', grip=(8, 0), motion='hammer')
def piston_maul(m):
    """A piston with its rod out: the cylinder is the head and the bright rod is what swings, with a flange where it was bolted."""
    haft(m, -8, 13, 1.8, 'wood_dark_oak', steel, [(-7, -5), (8, 10)], cap=hullm)
    m.box(4.2, 13, 5, 11.8, 14.6, 11, darkm)
    m.cone(8, 14.6, 25, 4.2, 4.2, hullm, steps=4, facets=8)
    for y in (16, 20, 24):
        m.cone(8, y, y + 1.2, 4.9, 4.9, steel, steps=1, facets=8)
    m.box(7, 25, 7, 9, 29, 9, steel)
    m.box(3.6, 29, 4.6, 12.4, 31.4, 11.4, rustm)
    m.box(5, 26, 4.2, 11, 28, 4.8, darkm)
    m.box(7.5, 15, 3.8, 8.5, 24, 4.4, lampg, glow=True)
    m.box(12.2, 16, 6.8, 13.6, 24, 9.2, steel)


@model('oxidiser', grip=(8, 2), motion='staff')
def oxidiser(m):
    """A staff with a cage at the top holding a lump of oxblood, flakes drifting off it and a gauge on the haft."""
    haft(m, -10, 14, 1.5, 'wood_dark_oak', steel, [(-9, -7), (4, 5)])
    m.box(5.2, 14, 5.2, 10.8, 15.2, 10.8, darkm)
    for x, z in ((5.2, 5.2), (9.8, 5.2), (5.2, 9.8), (9.8, 9.8)):
        m.box(x, 15.2, z, x + 1, 27, z + 1, steel)
    m.box(5.2, 27, 5.2, 10.8, 28.2, 10.8, darkm)
    m.crystal(8, 15.5, 26.5, 2.6, oxm, tip=0.25, facets=6)
    m.box(7.4, 18, 7.4, 8.6, 24, 8.6, lampg, glow=True)
    for x, y, z in ((3.4, 22, 7), (12.2, 24, 8), (2.4, 29, 9), (12.6, 19, 6.4)):
        m.box(x, y, z, x + 1.1, y + 0.5, z + 1.1, rustm)
    m.cone(8, 4, 8.4, 1.8, 1.8, brass, steps=1, facets=8)
    m.box(7.5, 5.2, 9.3, 8.5, 7, 10, lampg, glow=True)


pickaxe('prybar_pick', hullm, 'wood_dark_oak', steel, accent=rustm, length=22, style='mattock')
toolaxe('torch_axe', steel, 'wood_dark_oak', darkm, accent=rustm, glow=lampg, length=21, style='felling')
shovel('flake_scoop', rustm, 'wood_dark_oak', steel, length=24, style='square')
hoe('sift_rake', steel, 'wood_dark_oak', darkm, length=24, style='sickle')
fishing_rod('cable_rod', 'wood_dark_oak', darkm, steel, accent=lampg, length=36, style='plain')


@model('cockpit_tag', kind='block')
def cockpit_tag(m):
    m.box(4.4, 2, 7.4, 11.6, 3.2, 8.6, hullm)
    m.box(5.2, 3.2, 7.4, 10.8, 7.4, 8.6, hullm)
    m.box(6.8, 4.8, 7.2, 9.2, 6.6, 8.8, 'steel')
    m.ring(8, 10.2, 2.2, 0.7, 0.8, darkm, segs=10)
    m.box(7.4, 7.4, 7.6, 8.6, 8.2, 8.4, darkm)
    m.box(5.8, 3.4, 8.6, 7.4, 3.9, 9, rustm)


@model('spare_lamp', kind='block')
def spare_lamp(m):
    m.box(5.4, 1, 5.4, 10.6, 2.4, 10.6, darkm)
    m.box(6.4, 2.4, 6.4, 9.6, 4.4, 9.6, steel)
    m.cone(8, 4.4, 10.4, 2.8, 2.2, oxm, steps=3, facets=8)
    m.cone(8, 10.4, 12, 2.2, 0.6, oxm, steps=2, facets=8)
    m.box(7.2, 5, 7.2, 8.8, 10, 8.8, lampg, glow=True)
    m.box(7.6, 0.2, 3.4, 8.4, 1.6, 5.4, steel)


@model('stuck_valve', kind='block')
def stuck_valve(m):
    m.box(2, 3, 6.4, 14, 6, 9.6, hullm)
    m.box(1, 2.4, 6, 3, 6.6, 10, darkm)
    m.box(13, 2.4, 6, 15, 6.6, 10, darkm)
    m.box(6.6, 6, 6.6, 9.4, 9.6, 9.4, steel)
    m.ring(8, 10.4, 4.6, 0.8, 0.8, rustm, segs=12, zc=8, plane='xz')
    m.box(3.4, 10, 7.6, 12.6, 10.8, 8.4, rustm)
    m.box(7.6, 10, 3.4, 8.4, 10.8, 12.6, rustm)
    m.box(7.2, 9.6, 7.2, 8.8, 11.6, 8.8, lampg, glow=True)


@model('walker_frame_helmet', kind='worn', gui=ICON_VIEW)
def walker_frame_helmet(m):
    """A cockpit hood: a deep brow over one wide lamp, a dome behind it and two short exhaust stacks standing up either side."""
    m.box(0.6, 2.4, 0.6, 15.4, 12.2, 15.4, hullm)
    m.box(0.2, 9.6, 0.2, 15.8, 12.8, 15.8, rustm)
    m.cone(8, 12.4, 16.4, 7.2, 4.6, hullm, steps=3, facets=8)
    m.box(1.4, 6.0, -0.9, 14.6, 10.0, 0.7, darkm)
    m.box(3.0, 6.6, -1.3, 13.0, 9.4, -0.4, lampg, glow=True)
    m.box(0.6, 1.8, -0.3, 15.4, 4.4, 1.2, steel)
    for x in (2.2, 11.4):
        m.box(x, 12, 9, x + 2.4, 20.4, 11.4, steel)
        m.box(x - 0.3, 20.4, 8.7, x + 2.7, 21.4, 11.7, darkm)
    m.box(0.2, 4.2, 3, 1.4, 9.4, 12.4, rustm)
    m.box(14.6, 4.2, 3, 15.8, 9.4, 12.4, rustm)


@model('walker_frame_chestplate', kind='worn', gui=ICON_VIEW)
def walker_frame_chestplate(m):
    """A cage over the chest with the engine on the back, a hip joint at each shoulder as thick as the arm and a stack that clears the head."""
    m.box(3.6, 2.4, 5.0, 12.4, 13.4, 5.8, steel)
    for x in (4.6, 7.0, 9.4, 11.0):
        m.box(x, 2.4, 3.6, x + 0.9, 13.4, 5.4, hullm)
    for y in (3.6, 8.0, 12.2):
        m.box(3.4, y, 3.4, 12.6, y + 1.2, 5.6, rustm)
    m.box(4, 2.6, 10.4, 12, 13.2, 15.6, darkm)
    m.box(4.4, 3, 11, 11.6, 12.6, 15.2, hullm)
    m.box(5, 4.4, 15.2, 11, 7.2, 16.4, steel)
    for x in (5.2, 10.8):
        m.box(x - 0.9, 13.2, 11.4, x + 0.9, 21.6, 13.2, steel)
        m.box(x - 1.3, 21.6, 11, x + 1.3, 22.8, 13.6, darkm)
    for x0, x1, s in ((-1.6, 4.4, 1), (11.6, 17.6, 1)):
        m.box(x0, 9.0, 3.8, x1, 15.2, 11.6, hullm)
        m.box(x0 - 0.4, 14.2, 3.4, x1 + 0.4, 15.8, 12, rustm)
        m.box((x0 + x1) / 2 - 1.2, 3.6, 5.4, (x0 + x1) / 2 + 1.2, 9.4, 8.6, steel)
        m.box((x0 + x1) / 2 - 0.6, 10.4, 3.4, (x0 + x1) / 2 + 0.6, 11.8, 4, darkm)


@model('walker_frame_leggings', kind='worn', gui=ICON_VIEW)
def walker_frame_leggings(m):
    """Hip plates, then a strut down each outside edge with a knee joint that sticks out in front, and a skirt of plate between."""
    m.box(3.0, 9.6, 3.0, 13.0, 12.6, 13.0, hullm)
    m.box(2.6, 12.2, 2.6, 13.4, 13.4, 13.4, rustm)
    for x0, x1, side in ((3.0, 7.4, 1.0), (8.6, 13.0, 14.0)):
        m.box(x0 + 0.2, 4.4, 3.0, x1 - 0.2, 9.8, 4.0, hullm)
        m.box((x0 + x1) / 2 - 1.4, 5.6, 1.2, (x0 + x1) / 2 + 1.4, 8.4, 3.0, steel)
        m.box(side - 0.2, 1.0, 5.4, side + 1.4, 11, 7.8, darkm)
        m.box(side + 0.1, 1.4, 5.8, side + 1.1, 10.6, 7.4, steel)
        m.box(x0, 0.6, 3.2, x1, 4.2, 4.4, rustm)
        m.box(x0 + 0.4, 1.0, 11.6, x1 - 0.4, 6.4, 12.8, hullm)
    m.box(5.6, 9.8, 1.8, 10.4, 11.8, 3.0, darkm)


@model('walker_frame_boots', kind='worn', gui=ICON_VIEW)
def walker_frame_boots(m):
    """Foot plates a hand longer than the foot, toes up, with a pad at the heel to take the weight."""
    for x0, x1 in ((2.0, 7.0), (9.0, 14.0)):
        m.box(x0 - 0.8, -2.4, -0.6, x1 + 0.8, -1.0, 13.6, hullm)
        m.box(x0 - 0.4, -1.0, -1.4, x1 + 0.4, 0.8, 1.4, rustm)
        m.box(x0, -3.4, 2.4, x1, -2.4, 11.6, darkm)
        m.box(x0 + 0.6, 0.8, 1.6, x1 - 0.6, 7.6, 3.0, steel)
        m.box(x0 + 0.4, -1.0, 10.6, x1 - 0.4, 6.6, 12.6, hullm)
        m.box((x0 + x1) / 2 - 0.6, 7.6, 2.0, (x0 + x1) / 2 + 0.6, 10.4, 2.8, rustm)


@armor('walker_frame')
def walker_frame(s):
    """Hull plate gone red and brown with steel showing through at the joints. A hood with one wide lamp, a cage over the chest with slots
    for the engine to breathe, thick pauldrons that read as hip joints and pistons down every limb."""
    s.ramp('hull', ['C06C46', '8E4E30', '5E3220', '341A12'], 'HhrR')
    s.ramp('steel', ['B4C0C8', '8490A0', '5C6672', '363C46'], 'SsmM')
    s.ramp('dark', ['3C3C44', '24242A', '121216'], 'Kkj')
    s.dot('L', 0xFF4634)
    s.dot('E', 0xFF9C80)
    s.dot('l', 0xB02A20)

    h = s.head
    h.shade('hull')
    h.map('f', ['HhHHHHhH', 'HhhhhhhR', 'KKKKKKKK', 'KlLLLLlK', 'KlELLLlK', 'KKKKKKKK', 'sSsSsSsS', 'RrRrRrRr'])
    h.map('r', ['HhHHHHhH', 'HhhhhhhR', 'HhhhhhhR', 'KkhhhhhR', 'KkkhhhhR', 'HhhhhhhR', 'sSsSsSsS', 'RrRrRrRr'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['HhHHHHhH', 'HhhhhhhR', 'HhSSSShR', 'HhSKKShR', 'HhSKKShR', 'HhSSSShR', 'sSsSsSsS', 'RrRrRrRr'])
    h.map('t', ['SSSSSSSS', 'SHHHHHHs', 'SHhhhhHs', 'SHhssHhs', 'SHhssHhs', 'SHhhhhHs', 'SsHHHHss', 'ssssssss'])

    b = s.body
    b.shade('hull')
    b.map('f', ['SsSsSsSs', 'HhhhhhhR', 'HKHhhHKR', 'HKHhhHKR', 'SsSsSsSs', 'HhhhhhhR', 'HKHhhHKR', 'HKHhhHKR', 'SsSsSsSs', 'HhhhhhhR', 'RrRrRrRr', 'KKKKKKKK'])
    b.map('b', ['SsSsSsSs', 'HhhhhhhR', 'HhSSSShR', 'HhSkkShR', 'HhSkkShR', 'HhSSSShR', 'HhhhhhhR', 'HsHsHsHR', 'HhhhhhhR', 'HhhhhhhR', 'HhhhhhhR', 'RrRrRrRr'])
    for face in 'rl':
        b.map(face, ['SsSs', 'HhhR', 'HKhR', 'HhhR', 'SsSs', 'HhhR', 'HKhR', 'HhhR', 'SsSs', 'HhhR', 'HhhR', 'RrRr'])
    b.map('t', ['SsSsSsSs', 'HhhhhhhR', 'HhhhhhhR', 'RrRrRrRr'])
    a = s.arm
    a.shade('hull')
    for face in 'frbl':
        a.map(face, ['SsSs', 'HhhR', 'HshR', 'HhhR', 'RrRr', 'smsm', 'MmMm', 'smsm', 'MmMm', 'kkkk', 'SsSs', 'KKKK'])
    a.map('t', ['SsSs', 'SHHs', 'SHHs', 'sKKs'])
    w = s.waist
    w.shade('hull')
    for face in 'fb':
        w.map(face, ['SsSsSsSs', 'HhhhhhhR', 'HsHhhHsR', 'RrRrRrRr', 'KkKkKkKk', 'sSsSsSsS'], y=6)
    w.map('r', ['SsSs', 'HhhR', 'HshR', 'RrRr', 'KkKk', 'sSsS'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('hull')
    for face in 'frbl':
        g.map(face, ['SsSs', 'HhhR', 'HhhR', 'smsm', 'MmMm', 'smsm', 'MmMm', 'HhhR', 'HshR', 'RrRr', 'smsm', 'sSsS'])
    f = s.foot
    f.shade('hull')
    for face in 'frbl':
        f.map(face, ['HhhR', 'HhhR', 'HshR', 'RrRr', 'KKKK', 'sSsS'], y=6)
    f.map('u', ['KKKK', 'KkkK', 'KkkK', 'KKKK'])


# Who is still out there.

@humanoid('rustsea_pilot')
def pilot(s):
    """A man who sat down in his frame and never got up: plate gone red on him, a hood on his head with one small lamp and the rest of him
    the grey of something left out."""
    s.ramp('hull', ['C06C46', '8E4E30', '5E3220', '341A12'], 'HhrR')
    s.ramp('steel', ['B4C0C8', '8490A0', '5C6672', '363C46'], 'SsmM')
    s.ramp('skin', ['B8A898', '908070', '6A5C50'], 'Dej')
    s.ramp('dark', ['3C3C44', '24242A', '121216'], 'Kkq')
    s.cover('hull')
    s.body.rect('f', 0, 0, 8, 1, 'S').rect('f', 0, 5, 8, 5, 'S').rect('f', 3, 6, 4, 11, 'K').rect('f', 0, 9, 8, 9, 'S')
    s.arm.shade('hull', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['SsSs', 'HhhR', 'HhhR', 'RrRr', 'smsm', 'MmMm', 'smsm', 'MmMm', 'HhhR', 'RrRr', 'DDDD', 'eeee'])
    s.leg.shade('hull', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'j').rect('f', 5, 3, 7, 4, 'j').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 1.2, -0.4, 9.6, 6.6, 9.4, '5E3220')
    k.at(0, 4.8, 0, 10.2, 0.9, 10.2, '8E4E30')
    k.at(0, 2.6, 4.6, 9.6, 2.2, 0.8, '24242A')
    k.at(0, 2.6, 5.1, 3.6, 1.2, 0.4, 'FF4634', glow=True)
    k.at(-3.4, 5.6, -2.4, 1.2, 3.4, 1.2, '8490A0')


@humanoid('rustsea_spotter')
def spotter(s):
    """A watcher with the long tube of a sighting scope where his eyes were, two lenses and a strap over the skull, in a coat gone orange."""
    s.ramp('coat', ['A8683C', '844C2C', '5C3420', '36200F'], 'CcdD')
    s.ramp('bone', ['D8D0C0', 'B0A898', '847E72'], 'Hhj')
    s.ramp('steel', ['B4C0C8', '8490A0', '5C6672', '363C46'], 'SsmM')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 1, 'S').vline('f', 3, 1, 11, 'D').vline('f', 4, 1, 11, 'D').rect('f', 1, 7, 2, 8, 'S')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('bone')
    s.head.rect('f', 0, 0, 8, 2, 'm')
    k = s.kit
    k.at(0, 0.6, 0, 8.4, 2.8, 8.4, '363C46')
    for x in (-1.9, 1.9):
        k.at(x, 0.6, 5.4, 2.6, 2.6, 3.6, '5C6672')
        k.at(x, 0.6, 7.4, 3.2, 3.2, 0.8, '8490A0')
        k.at(x, 0.6, 7.9, 1.8, 1.8, 0.4, 'FF4634', glow=True)
    k.at(0, 4.4, 0, 9, 0.8, 9, '8E4E30')


@humanoid('rustsea_strider')
def strider(s):
    """The man welded into a leg frame that knows one step. Plate over every limb, a cage over his face with the bars bent out and a stack
    on his back that does not seem to be doing anything."""
    s.ramp('hull', ['C06C46', '8E4E30', '5E3220', '341A12'], 'HhrR')
    s.ramp('steel', ['B4C0C8', '8490A0', '5C6672', '363C46'], 'SsmM')
    s.ramp('skin', ['C8B8A8', '9E8E7E', '766858'], 'Dej')
    s.ramp('dark', ['3C3C44', '24242A', '121216'], 'Kkq')
    s.cover('hull')
    s.body.rect('f', 0, 0, 8, 11, 'h').rect('f', 0, 0, 8, 1, 'S').rect('f', 0, 5, 8, 5, 'S').rect('f', 0, 10, 8, 10, 'S').vline('f', 2, 1, 9, 'K').vline('f', 5, 1, 9, 'K')
    s.arm.shade('hull', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['SsSs', 'HhhR', 'HshR', 'smsm', 'MmMm', 'smsm', 'MmMm', 'smsm', 'HhhR', 'RrRr', 'SsSs', 'KKKK'])
    s.leg.shade('hull', tone=1)
    for face in 'frbl':
        s.leg.map(face, ['SsSs', 'HhhR', 'HhhR', 'smsm', 'MmMm', 'smsm', 'MmMm', 'HhhR', 'HshR', 'RrRr', 'smsm', 'sSsS'])
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'j').rect('f', 5, 3, 7, 4, 'j')
    k = s.kit
    for x in (-3.0, -1.0, 1.0, 3.0):
        k.at(x, 0, 4.4, 0.7, 8.4, 0.7, '5C6672')
    k.at(0, -3.6, 4.4, 8.4, 0.8, 0.8, '8490A0')
    k.at(0, 3.4, 4.4, 8.4, 0.8, 0.8, '8490A0')
    k.at(0, 4.8, 0, 9.4, 1.4, 9.4, '5E3220')
    k.at(2.4, 7.8, -2.6, 1.6, 6.6, 1.6, '5C6672')


# Where they were. A floor is at y 0 and people stand at y 1.

def shell(b, cx, cy, cz, rx, ry, rz, role, wall=1.5, yaw=0, pitch=0, roll=0, inner='air', clip=1, special=None):
    """A hollow ellipsoid with its long axis turned, so a machine can lie at an angle. Nothing is set under clip. special(lx, ly, lz) may
    answer a role to put in a place, or 'air' to cut a hole through the wall."""
    cyw, syw = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    cr, sr = math.cos(math.radians(roll)), math.sin(math.radians(roll))
    reach = int(max(rx, ry, rz) * 1.1) + 2
    rnd = random.Random(hash((b.name, cx, cy, cz)) & 0xFFFF)
    frac = wall / min(rx, ry, rz)
    for x in range(int(cx) - reach, int(cx) + reach + 1):
        for y in range(max(clip, int(cy) - reach), int(cy) + reach + 1):
            for z in range(int(cz) - reach, int(cz) + reach + 1):
                px, py, pz = x - cx, y - cy, z - cz
                px, py = px * cr + py * sr, -px * sr + py * cr
                py, pz = py * cp + pz * sp, -py * sp + pz * cp
                px, pz = px * cyw + pz * syw, -px * syw + pz * cyw
                d = math.sqrt((px / rx) ** 2 + (py / ry) ** 2 + (pz / rz) ** 2)
                if d > 1:
                    continue
                put = special(px, py, pz) if special else None
                if d >= 1 - frac:
                    if put == 'air':
                        b.set(x, y, z, 'air')
                    else:
                        b.set(x, y, z, put or (role if isinstance(role, str) else rnd.choice(role)))
                elif inner:
                    b.set(x, y, z, inner)


def paint(b, **more):
    b.use(**more)
    return b


COMMON = dict(flake='cc:flake_sand', scale='cc:rust_scale', plate='cc:hull_plate', thin='cc:thin_plate', raw='raw_copper_block', rawi='raw_iron_block', ironb='iron_block',
              bars='iron_bars', glass='red_stained_glass', pane='red_stained_glass_pane', lamp='redstone_lamp[lit=true]', lampoff='redstone_lamp', dark='black_concrete',
              brown='brown_concrete', ter='red_terracotta', ter2='brown_terracotta', chain='iron_chain[axis=y]', lantern='lantern[hanging=true]', barrel='barrel[facing=up]',
              ladder='ladder[facing=south]', hopper='hopper', cauldron='cauldron', anvil='anvil[facing=east]', smith='smithing_table', redblock='redstone_block', lever='lever',
              seat='polished_blackstone_stairs[facing=south]', blackstone='polished_blackstone', coal='coal_block', door='iron_door[facing=south,half=lower,hinge=left]',
              door2='iron_door[facing=south,half=upper,hinge=left]', trap='iron_trapdoor', scaffold='scaffolding', piston='piston[facing=up]', sticky='sticky_piston[facing=up]',
              obs='observer[facing=south]', blast='blast_furnace[facing=south]', grind='grindstone', rail='rail', slab='smooth_red_sandstone_slab[type=bottom]')

cock = c.build('rustsea_cockpit', (31, 24, 27), 'the head of a walker that went in to the shoulder: the pilot sat down to wait for the sand to stop and the sand took this as a yes', **COMMON)
cock.fill(0, 0, 0, 30, 0, 26, ['flake', 'flake', 'scale', 'flake'])
cock.fill(1, 0, 1, 29, 0, 25, ['flake', 'plate', 'thin', 'flake'])


def cockpit_cut(lx, ly, lz):
    if lz < -8.0 and 0.5 < ly < 6.2 and abs(lx) < 8.5:
        return 'glass' if (int(lx + 20) % 3) else 'plate'
    if lx > 10.2 and -2 < ly < 4 and abs(lz) < 3.2:
        return 'air'
    if lz > 10.5 and abs(lx) < 3.5 and ly < 2:
        return 'air'
    return None


shell(cock, 15, 7.5, 13, 13.6, 10.2, 12.4, ['plate', 'scale', 'plate', 'raw'], wall=1.7, yaw=0, pitch=-16, roll=11, special=cockpit_cut)
cock.fill(2, 0, 2, 28, 0, 24, ['plate', 'plate', 'scale', 'thin'])
# The seat, the console and the single lamp that nobody turned off.
cock.fill(11, 1, 6, 19, 1, 6, 'ironb').fill(11, 2, 6, 19, 2, 6, ['blackstone', 'lampoff', 'blackstone', 'obs', 'blackstone', 'lampoff', 'blackstone', 'obs', 'blackstone'])
cock.fill(11, 3, 6, 19, 3, 6, ['lever', 'air', 'lever', 'air', 'lever', 'air', 'lever', 'air', 'lever'])
cock.set(15, 2, 6, 'lamp').set(15, 3, 6, 'redblock').set(15, 4, 6, 'lamp')
cock.set(15, 1, 11, 'seat').set(14, 1, 11, 'blackstone').set(16, 1, 11, 'blackstone').fill(14, 2, 12, 16, 3, 12, 'blackstone')
cock.fill(12, 1, 15, 12, 4, 20, 'bars').fill(18, 1, 15, 18, 4, 20, 'bars')
cock.set(13, 1, 18, 'barrel').set(17, 1, 18, 'barrel').set(24, 1, 13, 'hopper').fill(22, 1, 8, 24, 1, 10, 'coal')
# Flakes that came in through the hatch and stayed.
cock.line((23, 8, 22), (29, 2, 25), 'plate', 2.0).ball(23, 8, 22, 2.6, 'rawi').ball(19, 16, 20, 1.6, 'plate')
cock.ball(24, 1, 13, 4.6, 'flake', squash=0.5).ball(21, 1, 15, 3, 'flake', squash=0.45).ball(6, 1, 20, 3.2, 'flake', squash=0.5)
# A leg that stuck out of the neck, snapped, going into the ground, and a mast with nothing on it.
cock.line((3, 7, 6), (0, 5, 1), 'plate', 1.9).line((27, 5, 4), (30, 3, 1), 'scale', 1.7).ball(3, 7, 6, 2.2, 'rawi')
cock.line((7, 14, 20), (4, 22, 22), 'bars').line((4, 22, 22), (4, 23, 22), 'ironb')
cock.litter(3, 3, 27, 23, 'thin', 0.05).swap('plate', 'scale', 0.2, seed=3).decay(0.05, roles=['plate', 'scale', 'raw'], keep=2)
cock.set(10, 7, 12, 'lamp').set(20, 6, 10, 'lamp').set(15, 1, 20, 'lantern')
cock.loot(13, 1, 19, 'east').loot(22, 1, 16, 'west', kind='barrel')
cock.stand(20, 1, 20, yaw=135, look='walker_frame')
cock.note(15, 2, 8, "Pilot's Log", 'Day 2. The frame walks better than I do. Drius calls the steps out and all I have to do is agree.\nDay 11. Nothing to report. The sand is the report.',
          'Day 30. The paint is coming off the legs in sheets. The lamp is fine. The lamp is always fine.\nDay 31. I tested the latches. The latches are green. I am still in it.', facing='south')

eng = c.build('rustsea_engine_room', (33, 22, 25), 'the engine hall of a walker that stopped needing fuel a while ago and went on running; the hall is a shell of ribs with the sand on one side of it', **COMMON)
eng.fill(0, 0, 0, 32, 0, 24, ['flake', 'flake', 'scale'])
eng.fill(3, 0, 2, 29, 0, 22, ['plate', 'plate', 'scale', 'plate'])
for z in range(0, 25):
    rib = z % 6 < 2
    seg = (z // 6)
    sealed = seg % 3 != 1
    for x in range(0, 33):
        dx = (x - 16) / 16.5
        if abs(dx) >= 1:
            continue
        top = 17.0 * math.sqrt(1 - dx * dx)
        for y in range(1, 19):
            if y > top + 0.4:
                break
            on = y >= top - (1.9 if rib else 1.2)
            if on and (rib or (sealed and not (5 < y < 11 and abs(dx) > 0.55 and z % 6 in (3, 4)))):
                eng.set(x, y, z, 'plate' if (rib or seg % 2) else 'scale')
            elif y < 3 and abs(dx) > 0.93:
                eng.set(x, y, z, 'plate')
# The engine: a flywheel standing on its rim, a boiler behind it and the pistons down both sides.
eng.arc(16, 8, 9, 7.2, 0, 360, 'ironb', axis='z', thick=1)
eng.arc(16, 8, 9, 3.4, 0, 360, 'raw', axis='z')
for a in range(0, 360, 45):
    eng.line((16 + 2 * math.cos(math.radians(a)), 8 + 2 * math.sin(math.radians(a)), 9), (16 + 6.4 * math.cos(math.radians(a)), 8 + 6.4 * math.sin(math.radians(a)), 9), 'rawi')
eng.ball(16, 8, 9, 2.0, 'raw').fill(16, 1, 9, 16, 4, 9, 'ironb').fill(10, 1, 9, 22, 1, 9, 'ironb')
eng.tower(16, 1, 13, 18, 3.6, 'ironb', inside='air')
for y in (3, 7, 11):
    eng.disc(16, y, 18, 3.9, 'raw', inner=3.0)
eng.set(16, 14, 18, 'lamp').fill(15, 14, 18, 17, 14, 18, 'lamp')
for x in (7, 25):
    for z in (6, 12):
        eng.fill(x, 1, z, x, 3, z, 'sticky').set(x, 4, z, 'ironb').fill(x, 5, z, x, 6, z, 'piston')
        eng.line((x, 6, z), (16 + (x - 16) * 0.5, 8, 9), 'bars')
eng.fill(4, 1, 20, 6, 3, 22, 'ironb').fill(5, 2, 21, 5, 3, 21, 'air').set(5, 4, 21, 'cauldron')
eng.fill(27, 1, 19, 28, 1, 22, 'coal').fill(26, 1, 20, 26, 1, 21, 'barrel')
# The catwalk on one side: plates that look like floor and are not all of them, with a rail, a ladder and chains to the ribs.
for z in range(2, 23):
    eng.set(4, 6, z, 'thin' if z % 3 else 'plate').set(5, 6, z, 'plate' if z % 4 else 'thin').set(3, 7, z, 'bars')
for z in (5, 12, 19):
    eng.fill(4, 7, z, 4, 12, z, 'chain')
eng.fill(3, 1, 3, 3, 6, 3, 'ladder').fill(2, 1, 3, 2, 6, 3, 'plate')
eng.fill(27, 6, 3, 29, 6, 21, ['thin', 'plate', 'plate']).fill(30, 7, 3, 30, 7, 21, 'bars')
# Lit lamps down the ridge and a hole at each end.
for z in (3, 9, 15, 21):
    eng.set(16, 17, z, 'lamp').set(16, 16, z, 'lamp')
eng.fill(13, 1, 0, 19, 8, 1, 'air').fill(13, 1, 23, 19, 7, 24, 'air').fill(12, 9, 0, 20, 9, 1, 'plate')
eng.fill(13, 0, 0, 19, 0, 1, 'flake')
eng.ball(16, 1, 1, 4.6, 'flake', squash=0.45)
eng.litter(3, 3, 29, 22, 'thin', 0.04).decay(0.05, roles=['plate', 'scale'], keep=4)
eng.loot(28, 1, 6, 'west').loot(5, 1, 14, 'east', kind='barrel')
eng.stand(26, 1, 11, yaw=90, look='walker_frame')
eng.note(5, 7, 4, 'Coolant Board', 'Coolant low. Coolant is always low. I have written it on the board so that it is somebody\'s problem.',
         'Entry 40. The engine stopped needing fuel a while ago. It still runs. Nobody wants to be the one who asks what on.', facing='east')

gantry = c.build('rustsea_leg_gantry', (29, 27, 29), 'a gantry built to get them out of their legs: the legs are the part that would not open, and the gantry is a very good gantry', **COMMON)
gantry.fill(0, 0, 0, 28, 0, 28, ['flake', 'flake', 'scale', 'plate'])


def leg_cut(lx, ly, lz):
    if lx > 12.2 and abs(ly) < 2.4 and abs(lz) < 2.4:
        return 'air'
    if abs(lx) < 6 and ly > 2.8 and abs(lz) < 1.4:
        return 'air'
    return None


shell(gantry, 14, 11, 14, 17, 6, 6, ['plate', 'scale', 'raw', 'plate'], wall=1.6, yaw=35, pitch=0, roll=24, special=leg_cut)
gantry.ball(8, 9, 9, 3.6, 'rawi', hollow=1.5)
# The knee: a joint of iron with a bolt on every side, and the foot plate lying where it was dropped.
gantry.ball(23, 5, 21, 3.4, 'raw').ball(23, 5, 21, 1.6, 'ironb').disc(24, 1, 24, 4, 'plate').disc(24, 1, 24, 2.4, 'scale')
# Four towers of scaffold with a crane across, chains with nothing on them, platforms with ladders and a rail round them.
for tx, tz in ((3, 3), (3, 24), (24, 3), (24, 24)):
    gantry.fill(tx, 1, tz, tx + 1, 20, tz + 1, 'bars')
    for y in (6, 12, 18):
        gantry.fill(tx - 1, y, tz - 1, tx + 2, y, tz + 2, ['thin', 'plate'])
gantry.fill(3, 21, 3, 25, 21, 4, 'ironb').fill(3, 21, 24, 25, 21, 25, 'ironb').fill(3, 21, 3, 4, 21, 25, 'ironb').fill(24, 21, 3, 25, 21, 25, 'ironb')
gantry.fill(4, 22, 14, 24, 22, 15, 'ironb').fill(14, 22, 4, 15, 22, 24, 'ironb')
for x, z in ((8, 14), (14, 8), (14, 20), (20, 14)):
    gantry.fill(x, 15, z, x, 21, z, 'chain')
    gantry.set(x, 14, z, 'ironb')
gantry.fill(3, 1, 5, 3, 6, 5, 'ladder').fill(25, 1, 22, 25, 12, 22, 'ladder')
# A workshop in the lee of the nearest tower: a tin shed with a bench, a grindstone, an anvil and a lamp.
gantry.walls(18, 1, 1, 27, 4, 8, ['rawi', 'plate', 'rawi', 'scale']).fill(18, 5, 1, 27, 5, 8, ['plate', 'scale']).fill(19, 0, 2, 26, 0, 7, ['plate', 'thin'])
gantry.fill(21, 1, 8, 23, 3, 8, 'air').set(22, 1, 8, 'door').set(22, 2, 8, 'door2')
gantry.fill(19, 1, 2, 25, 1, 2, 'barrel').set(21, 1, 5, 'anvil').set(24, 1, 5, 'grind').set(19, 1, 6, 'smith').fill(19, 3, 3, 19, 3, 6, 'bars')
gantry.set(22, 4, 4, 'lantern').set(26, 3, 7, 'lamp')
gantry.litter(1, 1, 27, 27, 'thin', 0.04).decay(0.05, roles=['plate', 'scale', 'rawi'], keep=3)
gantry.loot(19, 1, 4, 'east').loot(26, 1, 6, 'west', kind='barrel')
gantry.stand(24, 1, 3, yaw=180, look='walker_frame')
gantry.note(23, 2, 2, 'Fitting List', 'Leg 1 fitted. Leg 2 fitted. Leg 3 was a mistake. It is the one that is still walking.',
            'We built the gantry to get them out of the legs. The legs are the part that would not open. We built it anyway. It is a very good gantry.', facing='south')

boss = c.build('rustsea_thirteenth_hull', (55, 34, 55), 'the cradle where Division 13 left twelve frames in a row; the thirteenth was never put down and stands at the back with the way down behind it', **COMMON)
boss.fill(0, 0, 0, 54, 0, 54, ['flake', 'flake', 'scale'])
for ring in range(26, 0, -1):
    boss.disc(27, 0, 27, ring, ['plate', 'scale', 'plate', 'thin'][(ring // 4) % 4])
boss.disc(27, 0, 27, 25.6, 'raw', inner=24.6).disc(27, 0, 27, 12, 'ironb', inner=11).disc(27, 0, 27, 3, 'ironb')
for a in range(0, 360, 45):
    boss.line((27 + 4 * math.cos(math.radians(a)), 0, 27 + 4 * math.sin(math.radians(a))), (27 + 11 * math.cos(math.radians(a)), 0, 27 + 11 * math.sin(math.radians(a))), 'rawi')
# A cage of twelve ribs standing round the edge and leaning in, open at the top, each with its lamp at the crown.
for i in range(12):
    a = math.radians(i * 30 + 15)
    ux, uz = math.cos(a), math.sin(a)
    for k in range(0, 30):
        t = k / 29
        y = 1 + 27 * math.sin(t * math.pi / 2 * 0.95)
        r = 25.5 - 8 * t * t - 6 * t
        if i % 3 == 0 and t > 0.55:
            continue
        boss.ball(27 + ux * r, y, 27 + uz * r, 1.3, 'plate' if k % 5 else 'rawi')
    if i % 3 != 0:
        r = 25.5 - 8 - 6
        boss.set(27 + ux * r, 29, 27 + uz * r, 'lamp')
    else:
        boss.set(27 + ux * 25.5, 14, 27 + uz * 25.5, 'lamp')
# The row of twelve frames along the north wall, each standing in a bay with a slab of plate behind it.
for i in range(12):
    x = 5 + i * 4
    boss.fill(x - 1, 1, 2, x + 1, 6, 2, 'plate').fill(x - 1, 1, 1, x + 1, 1, 3, 'rawi').set(x, 7, 2, 'lampoff')
    boss.stand(x, 2, 4, yaw=0, look='walker_frame')
boss.fill(2, 7, 1, 52, 7, 2, 'ironb')
# The way down: a squat plated bunker at the south edge with a hatch in the side that faces the floor. The way is the shaft inside.
boss.tower(27, 1, 9, 47, 5.2, 'plate', inside='air')
boss.disc(27, 10, 47, 5.2, 'ironb').disc(27, 10, 47, 3, 'raw')
boss.fill(25, 1, 41, 29, 5, 42, 'air').fill(24, 6, 42, 30, 6, 42, 'rawi').fill(24, 1, 41, 24, 5, 41, 'plate').fill(30, 1, 41, 30, 5, 41, 'plate')
boss.disc(27, 0, 47, 4.2, 'ironb').set(25, 5, 41, 'lamp').set(29, 5, 41, 'lamp')
boss.fill(26, 1, 40, 28, 1, 40, 'thin').fill(26, 1, 39, 28, 1, 39, 'dark')
boss.ball(10, 1, 40, 5, 'flake', squash=0.4).ball(44, 1, 20, 4.4, 'flake', squash=0.4)
boss.litter(3, 8, 51, 51, 'thin', 0.03)
boss.loot(27, 1, 36, 'north').loot(12, 1, 30, 'east')
boss.note(27, 1, 33, 'Last Entry', 'Division 13, last entry. We came down thirteen. We had twelve frames. The thirteenth was walked down by whoever was nearest and it would not come off him.',
          'DRIUS: Mission continues. Frame integrity full. Occupant status: occupied.\nWe asked it to open the hatch. It opened every hatch there was. The walker was not one of them.', facing='north')
boss.lair((27, 1, 20), (27, 1, 47))
