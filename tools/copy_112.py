"""Copy 112, The Doors: a golden hour that never ends over fields of doors. Door green and worn red, iron hinges, verdigris knobs and the pale gold of light under a door."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('112')
c.world(sky=0xF1C98E, fog=0xF2D9AE, clouds=0xFFF1DC, cloud_height=300, fog_end=330, sun_at=74, daylight=0.9, stars=0.0, sunlight=0xFFD9A0, light=0x40342C,
        music='minecraft:music.game', particle='white_ash', chance=0.002)
c.biome('door_orchard', grass=0x9BC259, foliage=0x7FAE3E, water=0x5FA8B0, sky=0xF2D09A, fog=0xF6E4C0, particle='cherry_leaves', chance=0.004, temp=0.8)
c.biome('stacked_hills', grass=0xC8B24E, foliage=0xB09A3C, water=0x7A8E8A, sky=0xF0BE86, fog=0xF2D2A6, particle='white_ash', chance=0.004, temp=0.9)
c.biome('hatch_flats', grass=0x6FA89A, foliage=0x5C9484, water=0x58988E, sky=0xE8C8A0, fog=0xEED8B8, particle='smoke', chance=0.003, temp=0.7)
c.biome('frame_country', grass=0xA79ACB, foliage=0x9488B8, water=0x6A86B0, sky=0xE6B88E, fog=0xEBCBA8, fog_end=240, particle='end_rod', chance=0.003, temp=0.6)

c.ground('doormat_turf', 'weave', 0x6E9A44, accent=0x8FB85C, second=0x4C6E2E)
c.ground('jamb_timber', 'planks', 0x8C6B4A, accent=0x4A3622, second=0xB08C62)
c.ground('sill_stone', 'tile', 0xC9C0AE, accent=0x8E8574, second=0xE4DCCB)
c.ground('hatch_plate', 'plate', 0x5E6B66, accent=0x2F3835, second=0x8A9A92)
c.ore('hingeiron', 0x8A97A8, 'hook', 'twins', 'ingot', host='sill_stone')
c.ore('knobbrass', 0x5FAE8E, 'bead', 'beads', 'cube', host='hatch_plate')
c.ore('thresholdstone', 0xE6DCC2, 'vein', 'crust', 'plate', host='sill_stone')
c.ore('keylight', 0xFFE6A8, 'eye', 'shards', 'rod', host='hatch_plate')
c.icon('doorman_latch', 0x8A97A8, ['', '', '.....2222', '....211123', '....211123', '.....2223', '......2k', '..2222222222', '.21111111123', '.23333333344', '..444444444', '.2k........2k',
                                   '2k3k.......2k', '.2k3.......2113', '..33........33'], k=0x2A2622)
c.food('porch_tea', 'kettle', 0xD8C4A0, a=0xE8D8B8, b=0x9A7A52, c=0x5A4632)
c.food('pantry_cake', 'cake', 0xE8D4A0, a=0xFFF4DC, b=0xC0603A, c=0x7A4A2A)

paint = c.mat('c112_paint', 'enamel', 0x3F8A78)
panel = c.mat('c112_panel', 'enamel', 0x2C6B5C)
red = c.mat('c112_red', 'enamel', 0xA84A3A)
iron = c.mat('c112_iron', 'metal', 0x6A7682)
cream = c.mat('c112_cream', 'enamel', 0xE8DFC8)
verdi = c.mat('c112_verdi', 'metal', 0x5FAE8E)
rubber = c.mat('c112_rubber', 'satin', 0x2E2A28)
light = c.mat('c112_light', 'energy', 0xFFE6A8)
glassm = c.mat('c112_glass', 'crystal', 0xF4E2B0)


@model('skeleton_key', grip=(8, 1), motion='greatsword')
def skeleton_key(m):
    """A key as long as an arm. The bow is a trefoil, the shaft is plain and the bit at the tip has three teeth with the gaps cut clean."""
    m.ring(8, 5.2, 2.2, 1.0, 1.6, iron, segs=10)
    m.ring(5.4, 2.0, 2.0, 1.0, 1.6, iron, segs=10)
    m.ring(10.6, 2.0, 2.0, 1.0, 1.6, iron, segs=10)
    m.box(6.4, 5.6, 6.8, 9.6, 7.6, 9.2, iron)
    m.box(7.1, 7.6, 7.1, 8.9, 22, 8.9, 'steel')
    m.box(6.3, 9.4, 6.9, 9.7, 10.6, 9.1, verdi)
    m.box(6.3, 14.4, 6.9, 9.7, 15.6, 9.1, verdi)
    for y0, y1 in ((16, 18), (19.6, 21.6), (23.2, 25.2)):
        m.box(8.9, y0, 7.1, 12.6, y1, 8.9, 'steel')
    m.box(7.1, 22, 7.1, 9.0, 25.2, 8.9, 'steel')
    m.cone(8, 25.2, 30, 1.0, 0.25, 'steel', steps=3)
    m.box(7.7, 10.6, 6.6, 8.3, 14, 7.0, light, glow=True)


@model('peephole_lance', grip=(8, 6), motion='polearm')
def peephole_lance(m):
    """A long pole with a door viewer for a head: a barrel with a round lens in the front of it and a steel point past that."""
    m.box(7, -14, 7, 9, 18, 9, 'wood_dark_oak')
    for y in (-10, 0, 10, 16):
        m.box(6.6, y, 6.6, 9.4, y + 1, 9.4, iron)
    m.box(6.8, -4, 6.8, 9.2, 3, 9.2, rubber)
    m.cone(8, 18, 23.6, 2.8, 2.8, verdi, steps=1, facets=12)
    m.cone(8, 18.6, 23, 2.2, 2.2, iron, steps=1, facets=12)
    m.box(6.2, 19.2, 5.2, 9.8, 22.4, 6.0, light, glow=True)
    m.box(6.8, 19.8, 4.8, 9.2, 21.8, 5.3, glassm)
    m.cone(8, 23.6, 31.4, 1.4, 0.2, 'steel', steps=4)
    m.box(4.4, 18.6, 7.2, 6, 22.4, 8.8, iron)
    m.box(10, 18.6, 7.2, 11.6, 22.4, 8.8, iron)


bow('letterbox_bow', verdi, paint, iron, accent=cream, glow=light, length=36, style='recurve', string='white_wool')


@model('door_ram', grip=(8, 0), motion='hammer')
def door_ram(m):
    """A ram head on a short haft: an oak log with an iron cap and two rope loops, laid across the top like a hammer."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', rubber, [(-7, -5), (8, 10)], cap=iron)
    m.box(1.0, 14.2, 5.8, 13.4, 19.8, 10.2, 'wood_spruce')
    m.box(1.4, 18.2, 6.2, 13.0, 19.2, 9.8, 'wood_oak')
    for x in (3.6, 9.8):
        m.box(x, 13.8, 5.4, x + 1.2, 20.2, 10.6, cream)
    m.box(12.8, 13.6, 5.2, 15.6, 20.4, 10.8, iron)
    m.box(15.6, 15.2, 6.4, 17.6, 18.8, 9.6, iron)
    m.box(16.6, 16.2, 7.2, 18, 17.8, 8.8, verdi)
    m.box(0.2, 14.8, 6.6, 1.4, 19.2, 9.4, iron)
    m.box(7.6, 20.2, 7.4, 8.8, 22.4, 8.6, iron)


@model('fanlight_staff', grip=(8, 2), motion='staff')
def fanlight_staff(m):
    """A pole with a fanlight on top: a half circle of glass in a frame, every spoke picked out in iron and a bar of light across the base."""
    haft(m, -10, 20, 1.5, 'wood_dark_oak', rubber, [(-9, -7), (4, 5)])
    m.box(-0.2, 19.8, 7.2, 16.2, 21.2, 8.8, iron)
    m.arc(8, 21, 8.0, 8, 172, 1.0, 1.4, iron)
    m.arc(8, 21, 5.4, 12, 168, 2.8, 0.8, glassm)
    m.arc(8, 21, 2.7, 16, 164, 2.4, 0.8, glassm)
    for ang in (30, 60, 90, 120, 150):
        m.bar(8, 21, 8 + math.cos(math.radians(ang)) * 7.6, 21 + math.sin(math.radians(ang)) * 7.6, 0.6, 0.9, iron)
    m.box(7.2, 21.2, 7.4, 8.8, 23.4, 8.6, light, glow=True)
    m.box(2, 21.2, 7.6, 3.2, 21.8, 8.4, light, glow=True)
    m.box(12.8, 21.2, 7.6, 14, 21.8, 8.4, light, glow=True)


pickaxe('jemmy_pick', iron, 'wood_dark_oak', verdi, accent=cream, length=22, style='curved')
toolaxe('panel_axe', iron, 'wood_spruce', verdi, accent=cream, length=21, style='broad')
shovel('threshold_spade', cream, 'wood_dark_oak', iron, length=24, style='square')
hoe('mat_rake', iron, 'wood_birch', verdi, length=24, style='hoe')
fishing_rod('bell_pull_rod', 'wood_bamboo', cream, verdi, accent=light, length=36, style='reel')


@model('safety_chain', kind='block')
def safety_chain(m):
    """A door chain: a strip of door edge with a track on it, a strip of frame with a stud, and the chain hanging slack between them."""
    m.box(12.6, 1, 4.6, 15.2, 15, 9.4, 'wood_dark_oak')
    m.box(0.8, 1, 4.6, 3.4, 15, 9.4, 'wood_spruce')
    m.box(7.6, 11.2, 4.0, 12.6, 12.8, 8.6, iron)
    m.box(8.2, 11.7, 3.6, 12, 12.3, 4.2, 'steel')
    m.box(10.6, 11.2, 3.6, 11.8, 12.8, 9, verdi)
    m.box(3.4, 11.2, 5.6, 5.4, 12.8, 7.4, verdi)
    m.cone(4.4, 12.8, 14.6, 1.2, 0.5, verdi, steps=2, facets=8)
    for i in range(9):
        t = i / 8
        x = 4.6 + t * 6.2
        y = 10.6 - 6.4 * math.sin(math.pi * t)
        if i % 2:
            m.box(x - 0.7, y - 1.3, 5.4, x + 0.7, y + 1.3, 7.6, iron)
        else:
            m.box(x - 1.3, y - 0.7, 4.8, x + 1.3, y + 0.7, 8.2, 'steel')
    m.box(7.0, 2.4, 5.0, 9.6, 3.6, 8.0, light, glow=True)


@model('rubber_wedge', kind='block')
def rubber_wedge(m):
    """A door wedge: black rubber in a long taper with ridges across its back and a pale worn edge where it takes the weight."""
    for i in range(7):
        m.box(2, 1 + i * 1.3, 4.6, 14 - i * 1.8, 2.3 + i * 1.3, 11.4, rubber)
    for i in range(1, 6):
        m.box(2 + i * 1.5, 1.2 + i * 0.1, 4.2, 2.4 + i * 1.5, 2.6 + (6 - i) * 0.3 + i * 0.1, 4.8, cream)
    m.box(2, 0.6, 4.4, 14.4, 1.2, 11.6, cream)


@model('home_key', kind='block')
def home_key(m):
    """The front door key: a round bow with a hole, a short shaft and two teeth, and a loop of tape round the bow with a light in it."""
    m.ring(8, 11.4, 3.3, 1.5, 1.8, 'steel', segs=14)
    m.box(7, 1.8, 7.1, 9, 8.2, 8.9, 'steel')
    m.box(9, 2.2, 7.1, 11.8, 3.8, 8.9, 'steel')
    m.box(9, 4.8, 7.1, 11, 6.2, 8.9, 'steel')
    m.box(6.4, 7.8, 6.8, 9.6, 8.8, 9.2, verdi)
    m.box(7.5, 10.6, 6.9, 8.5, 12.4, 7.2, light, glow=True)
    m.box(6.6, 7.2, 5.9, 9.4, 8.0, 6.4, cream)


@model('doorframe_helmet', kind='worn', gui=ICON_VIEW)
def doorframe_helmet(m):
    """The head is a painted door. A door viewer for the eye, a letterbox for a mouth and over the crown a fanlight, stood up in its frame."""
    m.box(0.8, 2.6, 0.8, 15.2, 12.4, 15.2, paint)
    m.box(0.5, 10.8, 0.5, 15.5, 12.0, 15.5, 'wood_dark_oak')
    m.box(2.2, 3.6, 0.4, 7.2, 9.4, 0.9, panel)
    m.box(8.8, 3.6, 0.4, 13.8, 9.4, 0.9, panel)
    m.box(6.4, 6.0, 0.1, 9.6, 9.2, 0.6, iron)
    m.box(7.1, 6.7, -0.1, 8.9, 8.5, 0.3, light, glow=True)
    m.box(4.0, 4.0, 0.2, 12.0, 5.4, 0.8, iron)
    m.box(4.5, 4.4, 0.0, 11.5, 4.9, 0.4, rubber)
    m.box(0.4, 5.2, 4.6, 0.9, 7.8, 7.4, verdi)
    m.box(15.1, 5.2, 4.6, 15.6, 7.8, 7.4, verdi)
    m.box(1.0, 12.0, 6.4, 15.0, 13.2, 9.6, 'wood_dark_oak')
    m.arc(8, 13.2, 6.8, 6, 174, 0.9, 1.6, iron)
    m.arc(8, 13.2, 4.6, 10, 170, 2.2, 1.0, light, glow=True)
    m.arc(8, 13.2, 2.4, 14, 166, 2.0, 1.0, light, glow=True)
    for ang in (35, 65, 90, 115, 145):
        m.bar(8, 13.2, 8 + math.cos(math.radians(ang)) * 6.4, 13.2 + math.sin(math.radians(ang)) * 6.4, 0.5, 1.2, iron)
    m.box(7.2, 13.2, 7.2, 8.8, 14.6, 8.8, light, glow=True)


@model('doorframe_chestplate', kind='worn', gui=ICON_VIEW)
def doorframe_chestplate(m):
    """A door leaf on the left arm like a shield, hinged down its outer edge and with a knob. The chest is a four panel door with the keyhole lit.
    A door frame stands behind the shoulders and a verdigris knob caps the right one."""
    m.box(4, 2.6, 5.4, 12, 13, 10.6, paint)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, 'wood_dark_oak')
    for x0, x1 in ((4.6, 7.6), (8.4, 11.4)):
        m.box(x0, 4.4, 5.0, x1, 7.4, 5.5, panel)
        m.box(x0, 8.4, 5.0, x1, 11.8, 5.5, panel)
    m.box(7.3, 7.0, 4.7, 8.7, 8.4, 5.2, rubber)
    m.box(7.6, 7.2, 4.5, 8.4, 8.0, 4.9, light, glow=True)
    m.box(11.8, 9.6, 4.8, 15, 14, 11.2, paint)
    m.box(11.6, 9.2, 4.6, 15.2, 10.4, 11.4, 'wood_dark_oak')
    m.cone(13.4, 14, 17.4, 1.5, 1.0, verdi, steps=3)
    m.box(1, 12.6, 4.8, 4.2, 14, 11.2, 'wood_dark_oak')
    m.box(-5.0, -2.0, 2.6, 3.0, 17.0, 4.2, paint)
    m.box(-4.4, -1.4, 2.2, 2.4, 3.0, 2.8, panel)
    m.box(-4.4, 4.0, 2.2, 2.4, 9.4, 2.8, panel)
    m.box(-4.4, 10.4, 2.2, 2.4, 16.4, 2.8, panel)
    m.box(-5.6, 1.0, 2.8, -4.6, 3.6, 4.4, iron)
    m.box(-5.6, 12.0, 2.8, -4.6, 14.6, 4.4, iron)
    m.cone(1.6, 7.2, 8.4, 0.8, 0.5, verdi, steps=1, facets=4)
    m.box(1.0, 6.4, 1.2, 2.2, 8.6, 2.6, verdi)
    m.box(-5.0, -2.0, 4.2, 3.0, -1.2, 5.0, 'wood_dark_oak')
    m.box(5, 9, 10.6, 11, 10.4, 12, iron)
    m.box(5, 4, 10.6, 11, 5.4, 12, iron)
    m.box(4.2, 2.8, 12, 5.4, 15, 13.4, 'wood_dark_oak')
    m.box(10.6, 2.8, 12, 11.8, 15, 13.4, 'wood_dark_oak')
    m.box(4.2, 15, 12, 11.8, 16.4, 13.4, 'wood_dark_oak')


icons('doorframe', pieces=('leggings', 'boots'), main=paint, trim=iron, dark=rubber, accent=cream, lit=light, legs='full', boots='tall')


@armor('doorframe')
def doorframe(s):
    """A painted door worn whole: a fanlight over a door helm, a four panel front with the keyhole lit, slatted legs with a kick plate and a mat
    for each boot. The left arm carries the door leaf and a frame stands up behind the shoulders, two posts and a lintel."""
    s.ramp('paint', ['9ADBC4', '5FB59C', '3F8A78', '235A4C'], 'PpqQ')
    s.ramp('wood', ['D8C09A', 'A98A60', '7A5E3C', '4A3622'], 'WwoO')
    s.ramp('iron', ['B6C0CA', '84909C', '566470', '2A343C'], 'IiyY')
    s.ramp('verdi', ['BFEFD8', '7FCBAA', '4F9C80', '2C6454'], 'VvuU')
    s.dot('L', 0xFFE9B0)
    s.dot('K', 0x14110F)
    s.dot('C', 0xE8DFC8)

    h = s.head
    h.shade('paint')
    h.map('f', ['WwwwwwwO', 'PpPPPPpq', 'PpIiiIpq', 'PpiLLiPq', 'PpIiiIpq', 'PpPPPPpq', 'IyKKKKyI', 'qQQQQQQQ'])
    h.map('r', ['WwwwwwwO', 'PpPPPPpq', 'PpqqPqpq', 'PVuPPqpq', 'PpqqPqpq', 'PpPPPPpq', 'PqqqqqqQ', 'qQQQQQQQ'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['WwwwwwwO', 'PpPPPPpq', 'PqqPPqqp', 'PqpPPpqp', 'PqqPPqqp', 'PpPPPPpq', 'PqqqqqqQ', 'qQQQQQQQ'])
    h.map('t', ['WwwwwwwO'] + ['PpqPPqpq'] * 6 + ['OoooooOO'])
    s.hat.map('f', ['WLwLLwLO', '........', '........', '........', '........', '........', '........', '........'])
    s.hat.map('r', ['WwwwwwwO', '........', '........', '........', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['WwwwwwwO', '........', '........', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO', 'WwwwwwwO'])

    b = s.body
    b.shade('paint')
    panels = ['PQQPPQQP', 'PqpPPpqP', 'PqpPPpqP', 'PQQPPQQP']
    b.map('f', ['WwwwwwwO'] + panels + ['WwwKKwwO', 'WwwLKwwO'] + panels + ['WwwwwwwO'])
    b.map('b', ['WwwwwwwO', 'PqpPPqpP', 'IIiiyyYY', 'IIiiyyYY', 'PqpPPqpP', 'PqpPPqpP', 'PqpPPqpP', 'PqpPPqpP', 'IIiiyyYY', 'IIiiyyYY', 'PqpPPqpP', 'WwwwwwwO'])
    for face in 'rl':
        b.map(face, ['WwwO', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'WwwO'])
    b.map('t', ['WwwwwwwO', 'PpqPPqpP', 'PpqPPqpP', 'OoooooOO'])
    a = s.arm
    a.shade('paint')
    for face in 'frbl':
        a.map(face, ['WwwO', 'PqpP', 'IiyY', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'IiyY', 'PqpP', 'OooO'])
    a.map('f', ['WwwO', 'PQQP', 'IiyY', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'PqpP', 'IiyY', 'PQQP', 'OooO'])
    a.map('t', ['WwwO', 'VvuU', 'VvuU', 'OooO'])
    w = s.waist
    w.shade('paint')
    for face in 'fb':
        w.map(face, ['WwwwwwwO', 'IiyyiyiY', 'IiyLLyiY', 'PqpPPqpP', 'PqpPPqpP', 'WwwwwwwO'], y=6)
    w.map('r', ['WwwO', 'IiyY', 'IiyY', 'PqpP', 'PqpP', 'WwwO'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('paint')
    for face in 'frbl':
        g.map(face, ['WwwO'] + ['PqpP'] * 8 + ['IiyY', 'IiyY', 'YyyY'])
    g.map('f', ['WwwO', 'PQQP'] + ['PqpP'] * 6 + ['PQQP', 'IiyY', 'IiyY', 'YyyY'])
    f = s.foot
    f.shade('wood')
    for face in 'frbl':
        f.map(face, ['WwwO', 'wowo', 'owow', 'wowo', 'OooO', 'OOOO'], y=6)
    f.map('f', ['WwwO', 'wowo', 'owow', 'VvuU', 'OooO', 'OOOO'], y=6)
    f.map('u', ['OOOO', 'OwwO', 'OwwO', 'OOOO'])

    # The frame behind: two posts and a lintel, each wing a frame of its own so the two together are the frame of a double door.
    copykit.armor_tool.WING_SHAPES['frame'] = ['##########'] * 3 + ['##......##'] * 17
    wings(s, 'wood', 'frame', lining='wood', edge='iron')
    k = s.wing
    for y in (4, 5, 14, 15):
        for x in (0, 1):
            k.put('b', x, y, 'I' if y % 2 else 'i')
    for y in range(3, 20):
        k.put('b', 8, y, 'o')
    for x in range(0, 10):
        k.put('b', x, 2, 'o')
    for x in (3, 4, 5, 6):
        k.put('b', x, 0, 'L' if x % 2 else 'C')


# Who is still in here.

@humanoid('doors_lodger')
def lodger(s):
    """A tenant who never left: a dressing gown gone grey, a flat cap and a door leaf held against one side like a shield."""
    s.ramp('gown', ['9A8478', '74605A', '4E3E3A', '2C2222'], 'GgmM')
    s.ramp('skin', ['D0C8B8', 'A8A090', '807868'], 'Hhj')
    s.ramp('paint', ['7DCDB4', '4F9E86', '2F6E5E', '1C4438'], 'PpqQ')
    s.cover('gown')
    s.body.vline('f', 3, 0, 12, 'M').vline('f', 4, 0, 12, 'M').rect('f', 0, 5, 8, 6, 'm')
    s.arm.shade('gown', tone=1)
    s.leg.shade('gown', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'M').rect('f', 5, 3, 7, 4, 'M').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 4.4, 0, 9.0, 1.4, 9.0, '4E3E3A')
    k.at(0, 4.4, 2.6, 9.0, 0.8, 5.0, '2C2222')
    k.at(-8.4, -5.6, 1.2, 1.4, 15, 8.4, '2F6E5E')
    k.at(-8.9, -5.6, 1.2, 0.5, 12.4, 6.4, '1C4438')
    k.at(-8.4, -9.6, 1.0, 1.8, 1.6, 1.6, '5FAE8E')
    k.at(-9.2, -3.0, 4.6, 1.2, 1.4, 1.2, '84909C')
    k.at(-9.2, -12.0, 4.6, 1.2, 1.4, 1.2, '84909C')


@humanoid('doors_caller')
def caller(s):
    """Somebody who calls at doors: a thin coat, a bowler and a door knocker hung round the neck on a chain, as big as the head."""
    s.ramp('coat', ['A89E96', '7C726C', '564E4A', '322C2A'], 'CcdD')
    s.ramp('bone', ['F0EBDF', 'D2CCBC', 'A8A290'], 'BbN')
    s.ramp('verdi', ['BFEFD8', '7FCBAA', '4F9C80', '2C6454'], 'VvuU')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').rect('f', 0, 8, 8, 9, 'd')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 5, 'D').rect('f', 5, 3, 7, 5, 'D').rect('f', 3, 6, 5, 7, 'N')
    k = s.kit
    k.at(0, 4.2, 0, 8.8, 3.4, 8.8, '322C2A')
    k.at(0, 2.7, 0, 11.4, 0.8, 11.4, '322C2A')
    k.at(0, -5.6, 3.4, 1.0, 5.0, 0.6, '84909C')
    k.at(0, -9.4, 3.6, 5.6, 5.6, 0.8, '5FAE8E')
    k.at(0, -9.4, 4.1, 3.0, 3.0, 0.6, '2C6454')
    k.at(0, -13.0, 3.8, 3.4, 1.6, 1.4, '7FCBAA')
    k.at(0, -9.4, 4.5, 0.9, 0.9, 0.5, 'FFE9B0', glow=True)


@humanoid('doors_steward')
def steward(s):
    """The one who stayed on the step: a long black tailcoat, white gloves and a door for a head, panelled and shut, with a letterbox where the mouth was."""
    s.ramp('coat', ['6E6A72', '4A464E', '2E2A32', '1A171C'], 'CcdD')
    s.ramp('shirt', ['FFFFFF', 'E4E0D8', 'B8B2A6'], 'SsZ')
    s.ramp('paint', ['9ADBC4', '5FB59C', '3F8A78', '235A4C'], 'PpqQ')
    s.cover('coat')
    s.body.rect('f', 2, 0, 6, 5, 'S').vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcdC', 'CcdC', 'cdcd', 'cdcd', 'cdcd', 'cdcd', 'cdcd', 'cdcd', 'cdcd', 'cdcd', 'SSSS', 'ssss'])
    s.leg.shade('coat', tone=2)
    s.head.shade('paint')
    s.head.rect('f', 0, 0, 8, 8, 'p')
    k = s.kit
    k.at(0, 0.2, 3.6, 8.8, 11.0, 1.6, '4C9E86')
    for x in (-2.0, 2.0):
        k.at(x, 2.8, 4.9, 3.2, 3.8, 1.0, '2A6454')
        k.at(x, -2.6, 4.9, 3.2, 3.8, 1.0, '2A6454')
    k.at(0, 0.6, 5.3, 2.0, 2.0, 0.8, '84909C')
    k.at(0, 0.6, 5.8, 0.9, 0.9, 0.6, 'FFE9B0', glow=True)
    k.at(0, -5.0, 5.1, 5.0, 1.0, 1.2, '1A2024')
    k.at(3.4, -0.6, 5.3, 1.1, 1.1, 1.1, '5FAE8E')
    k.at(0, 6.4, 3.6, 10.4, 1.2, 2.4, '4A3622')
    for i, (w, y) in enumerate(((7.4, 7.5), (5.2, 8.4), (3.0, 9.2))):
        k.at(0, y, 3.6, w, 0.9, 1.6, 'FFE9B0', glow=True)


# Where they were. A floor is at y 0 and people stand at y 1.

def doorset(**roles):
    """The roles for a door of one wood: closed and open, lower and upper, facing each of the four ways, named <name>_<n/e/s/w><c/o><l/u>."""
    out = {}
    for name, wood in roles.items():
        for f, face in zip('nesw', ('north', 'east', 'south', 'west')):
            for o, op in (('c', 'false'), ('o', 'true')):
                for u, half in (('l', 'lower'), ('u', 'upper')):
                    out['%s_%s%s%s' % (name, f, o, u)] = '%s_door[facing=%s,half=%s,hinge=left,open=%s]' % (wood, face, half, op)
    return out


def door(b, x, y, z, name, face='n', open=False):
    """Hangs a door of one of the doorset woods: lower half at y and upper half above it."""
    key = '%s_%s%s' % (name, face, 'o' if open else 'c')
    b.set(x, y, z, key + 'l').set(x, y + 1, z, key + 'u')
    return b


def frame(b, x, y, z, width, height, along='x', post='post', lintel='lintel'):
    """A door frame: two posts and a lintel with the doorway left open between. width is the opening."""
    if along == 'x':
        b.fill(x - 1, y, z, x - 1, y + height, z, post).fill(x + width, y, z, x + width, y + height, z, post).fill(x - 1, y + height, z, x + width, y + height, z, lintel)
    else:
        b.fill(x, y, z - 1, x, y + height, z - 1, post).fill(x, y, z + width, x, y + height, z + width, post).fill(x, y + height, z - 1, x, y + height, z + width, lintel)
    return b


WOODS = dict(a='dark_oak', b='spruce', c='birch', d='crimson', e='warped', f='jungle', g='oak', h='acacia')

wardrobe = c.build('doors_wardrobe', (23, 27, 16), 'the issue cabinet for field coats: one more coat on the rail than there were people. Every coat has been out through the door in the back',
                   sill='cc:sill_stone', turf='cc:doormat_turf', timber='cc:jamb_timber', plate='cc:hatch_plate', dp='dark_oak_planks', sp='spruce_planks', op='oak_planks', log='stripped_dark_oak_log[axis=y]',
                   logx='stripped_dark_oak_log[axis=x]', logz='stripped_dark_oak_log[axis=z]', slab='dark_oak_slab[type=top]', slabb='dark_oak_slab[type=bottom]', stair_s='dark_oak_stairs[facing=south]',
                   stair_n='dark_oak_stairs[facing=north]', rug='red_carpet', rug2='black_carpet', glass='light_blue_stained_glass', pane='glass_pane', bars='iron_bars', iron='iron_block',
                   knob='waxed_oxidized_copper', lamp='lantern', hang='lantern[hanging=true]', ladder='ladder[facing=east]', shelf='chiseled_bookshelf[facing=east]', shelf2='bookshelf',
                   barrel='barrel[facing=up]', wool1='gray_wool', wool2='brown_wool', wool3='black_wool', wool4='red_wool', wool5='light_gray_wool', wool6='blue_wool', wool7='white_wool',
                   hook='tripwire_hook[facing=south,attached=false]', candle='candle[candles=3,lit=true]', frame_s='stripped_dark_oak_log[axis=y]', end='end_rod[facing=up]',
                   **doorset(w='dark_oak'))
wardrobe.fill(0, 0, 0, 22, 0, 15, ['sill', 'sill', 'turf', 'plate'])
wardrobe.fill(1, 0, 1, 21, 0, 14, ['dp', 'sp', 'dp'])
wardrobe.walls(1, 1, 1, 21, 22, 14, 'dp')
# Raised panels on the sides and the back, two rows of them, each a rectangle of spruce with a rail of dark oak round it.
for z0, z1 in ((3, 6), (9, 12)):
    for y0, y1 in ((3, 9), (12, 20)):
        wardrobe.fill(0, y0, z0, 0, y1, z1, 'sp').fill(22, y0, z0, 22, y1, z1, 'sp')
for x0, x1 in ((3, 8), (14, 19)):
    for y0, y1 in ((3, 9), (12, 20)):
        wardrobe.fill(x0, y0, 15, x1, y1, 15, 'sp')
wardrobe.fill(2, 1, 2, 20, 21, 13, 'air')
wardrobe.fill(1, 23, 1, 21, 23, 14, 'slab').fill(0, 22, 0, 22, 22, 15, 'dp').fill(1, 22, 1, 21, 22, 14, 'dp')
for x in range(0, 23):
    wardrobe.set(x, 23, 0, 'stair_s').set(x, 23, 15, 'stair_n')
wardrobe.fill(6, 24, 4, 16, 24, 11, 'dp').fill(8, 25, 5, 14, 25, 10, 'sp').fill(10, 26, 6, 12, 26, 9, 'dp')
for x in (1, 21):
    for z in (1, 14):
        wardrobe.fill(x, 1, z, x, 22, z, 'log')
wardrobe.fill(0, 1, 1, 0, 3, 14, 'plate').fill(22, 1, 1, 22, 3, 14, 'plate')
wardrobe.fill(1, 1, 0, 21, 2, 0, 'plate')
# The front: an opening seven wide, a lintel over it and the two leaves swung back flat against the front, panelled and hung on iron.
wardrobe.fill(8, 1, 1, 14, 10, 1, 'air').fill(7, 11, 1, 15, 11, 1, 'logx').fill(7, 1, 1, 7, 10, 1, 'log').fill(15, 1, 1, 15, 10, 1, 'log')
for x0, x1 in ((2, 6), (16, 20)):
    wardrobe.fill(x0, 3, 0, x1, 21, 0, 'dp').fill(x0 + 1, 5, 0, x1 - 1, 9, 0, 'sp').fill(x0 + 1, 11, 0, x1 - 1, 20, 0, 'sp').fill(x0 + 1, 11, 0, x1 - 1, 20, 0, 'timber')
    wardrobe.fill(x0 + 1, 11, 0, x1 - 1, 20, 0, ['timber', 'sp'])
wardrobe.fill(3, 12, 0, 5, 19, 0, 'glass')
wardrobe.set(6, 8, 0, 'knob').set(16, 8, 0, 'knob').fill(1, 6, 0, 1, 7, 0, 'iron').fill(21, 6, 0, 21, 7, 0, 'iron').fill(1, 16, 0, 1, 17, 0, 'iron').fill(21, 16, 0, 21, 17, 0, 'iron')
wardrobe.fill(8, 13, 0, 14, 20, 0, 'sp').fill(9, 14, 0, 13, 19, 0, 'timber').set(11, 17, 0, 'hang')
# Inside: a rail of coats the whole width, a ladder up to a loft and a rug down the middle.
wardrobe.fill(2, 8, 6, 20, 8, 6, 'bars')
for x in range(2, 21):
    if x % 5 != 3:
        tone = ['wool1', 'wool2', 'wool3', 'wool4', 'wool5', 'wool6', 'wool1', 'wool7'][x % 8]
        wardrobe.fill(x, 3, 6, x, 7, 6, tone).fill(x, 4, 7, x, 7, 7, tone)
wardrobe.fill(2, 11, 2, 20, 11, 13, 'dp').fill(2, 11, 2, 3, 11, 4, 'air')
wardrobe.fill(2, 1, 3, 2, 10, 3, 'ladder')
wardrobe.fill(8, 1, 2, 14, 1, 12, 'rug').fill(9, 1, 2, 13, 1, 12, 'rug2').fill(10, 1, 2, 12, 1, 12, 'rug')
for z in (3, 10, 12):
    wardrobe.set(5, 2, z, 'lamp')
wardrobe.set(4, 10, 8, 'hang').set(18, 10, 8, 'hang').set(11, 10, 4, 'hang').set(11, 10, 11, 'hang')
for x in range(4, 20):
    wardrobe.fill(x, 12, 13, x, 14, 13, 'shelf2' if x % 2 else 'shelf')
wardrobe.fill(4, 12, 3, 8, 13, 5, 'barrel').fill(16, 12, 3, 19, 13, 5, 'barrel').set(10, 12, 8, 'candle').set(12, 12, 8, 'candle')
wardrobe.fill(19, 12, 8, 19, 12, 10, 'slabb')
# The back: a door in the back wall, open, with a frame of its own. It gives onto the field and is the way every coat went.
wardrobe.fill(10, 1, 14, 12, 4, 14, 'air').fill(9, 1, 14, 9, 5, 14, 'log').fill(13, 1, 14, 13, 5, 14, 'log').fill(9, 5, 14, 13, 5, 14, 'logx')
door(wardrobe, 11, 1, 14, 'w', 's', open=True)
wardrobe.fill(10, 1, 15, 12, 1, 15, 'sill')
wardrobe.fill(2, 1, 13, 4, 1, 13, 'barrel').set(2, 2, 13, 'lamp')
wardrobe.decay(0.03, roles=['sp', 'glass'], keep=4)
wardrobe.loot(20, 1, 12, 'west').loot(19, 12, 10, 'west', kind='barrel')
wardrobe.stand(16, 1, 3, yaw=180, look='doorframe')
wardrobe.note(11, 1, 8, 'Coat Check', 'The cabinet is for field coats. Every coat is accounted for. There is one more coat than there were people.',
              'I hung mine on the rail and went out by the back. It was the same room. I came in and hung my coat up again. The window was on the other side.', facing='south')

corridor = c.build('doors_corridor', (45, 10, 33), 'a corridor somebody drew and never put a house round: forty doors on both sides and every one opens on the same field',
                   sill='cc:sill_stone', turf='cc:doormat_turf', timber='cc:jamb_timber', plate='cc:hatch_plate', dp='dark_oak_planks', sp='spruce_planks', wall='smooth_quartz', wall2='calcite', rail='stripped_dark_oak_log[axis=x]',
                   railz='stripped_dark_oak_log[axis=z]', post='stripped_dark_oak_log[axis=y]', rug='red_carpet', rug2='black_carpet', rug3='gray_carpet', pane='glass_pane', bars='iron_bars', iron='iron_block',
                   lamp='lantern', hang='lantern[hanging=true]', slab='dark_oak_slab[type=top]', slabb='smooth_quartz_slab[type=bottom]', stair_s='dark_oak_stairs[facing=south]',
                   stair_n='dark_oak_stairs[facing=north]', sign_n='oak_wall_sign[facing=south]', sign_s='oak_wall_sign[facing=north]', glass='light_blue_stained_glass', barrel='barrel[facing=up]',
                   chain='iron_chain[axis=y]', ironbar='iron_door[facing=east,half=lower,hinge=left,open=false]', ironbar2='iron_door[facing=east,half=upper,hinge=left,open=false]', bench='dark_oak_stairs[facing=east]',
                   plant='potted_fern', end='end_rod[facing=up]', **doorset(a='dark_oak', b='spruce', c='birch', d='crimson', e='warped', f='jungle'))
corridor.fill(0, 0, 0, 44, 0, 32, ['turf', 'turf', 'sill', 'plate'])


def hall(b, x0, z0, x1, z1, along):
    """A hall with no building round it: a floor, a wainscot, a plastered upper wall, a flat ceiling and nothing else."""
    b.fill(x0, 0, z0, x1, 0, z1, ['dp', 'sp', 'dp'])
    if along == 'x':
        b.fill(x0, 1, z0, x1, 3, z0, ['dp', 'sp']).fill(x0, 1, z1, x1, 3, z1, ['dp', 'sp']).fill(x0, 4, z0, x1, 6, z0, ['wall', 'wall2']).fill(x0, 4, z1, x1, 6, z1, ['wall', 'wall2'])
        b.fill(x0, 7, z0, x1, 7, z1, 'dp').fill(x0, 7, z0, x1, 7, z0, 'rail').fill(x0, 7, z1, x1, 7, z1, 'rail')
        for x in range(x0, x1 + 1, 5):
            b.fill(x, 1, z0, x, 6, z0, 'post').fill(x, 1, z1, x, 6, z1, 'post').fill(x, 7, z0 + 1, x, 7, z1 - 1, 'railz').set(x, 6, (z0 + z1) // 2, 'hang')
        b.fill(x0, 1, (z0 + z1) // 2, x1, 1, (z0 + z1) // 2, 'rug').fill(x0, 1, (z0 + z1) // 2 - 1, x1, 1, (z0 + z1) // 2 - 1, 'rug2').fill(x0, 1, (z0 + z1) // 2 + 1, x1, 1, (z0 + z1) // 2 + 1, 'rug2')
    else:
        b.fill(x0, 1, z0, x0, 3, z1, ['dp', 'sp']).fill(x1, 1, z0, x1, 3, z1, ['dp', 'sp']).fill(x0, 4, z0, x0, 6, z1, ['wall', 'wall2']).fill(x1, 4, z0, x1, 6, z1, ['wall', 'wall2'])
        b.fill(x0, 7, z0, x1, 7, z1, 'dp').fill(x0, 7, z0, x0, 7, z1, 'railz').fill(x1, 7, z0, x1, 7, z1, 'railz')
        for z in range(z0, z1 + 1, 5):
            b.fill(x0, 1, z, x0, 6, z, 'post').fill(x1, 1, z, x1, 6, z, 'post').fill(x0 + 1, 7, z, x1 - 1, 7, z, 'rail').set((x0 + x1) // 2, 6, z, 'hang')
        b.fill((x0 + x1) // 2, 1, z0, (x0 + x1) // 2, 1, z1, 'rug').fill((x0 + x1) // 2 - 1, 1, z0, (x0 + x1) // 2 - 1, 1, z1, 'rug2').fill((x0 + x1) // 2 + 1, 1, z0, (x0 + x1) // 2 + 1, 1, z1, 'rug2')


# The main hall runs along x, nine wide. A branch runs off it to the south.
hall(corridor, 0, 0, 44, 8, 'x')
hall(corridor, 18, 9, 26, 32, 'z')
corridor.fill(19, 1, 8, 25, 6, 8, 'air').fill(19, 7, 8, 25, 7, 8, 'dp')
corridor.fill(18, 1, 8, 18, 6, 8, 'post').fill(26, 1, 8, 26, 6, 8, 'post')
corridor.fill(18, 1, 7, 18, 3, 9, ['dp', 'sp']).fill(26, 1, 7, 26, 3, 9, ['dp', 'sp'])
# Doors both sides, every six blocks, each a different wood and about one in three open. They open straight onto the field.
for i, x in enumerate(range(3, 43, 6)):
    name = 'abcdef'[i % 6]
    if abs(x - 22) < 5:
        continue
    for side, z, face in (('n', 0, 's'), ('s', 8, 'n')):
        corridor.fill(x, 1, z, x, 5, z, 'air')
        door(corridor, x, 1, z, name, face, open=(i + (z > 0)) % 3 == 0)
        corridor.fill(x - 1, 1, z, x - 1, 5, z, 'post').fill(x + 1, 1, z, x + 1, 5, z, 'post').fill(x - 1, 5, z, x + 1, 5, z, 'rail')
        corridor.set(x + 2, 3, z, 'sign_n' if z == 0 else 'sign_s')
for i, z in enumerate(range(13, 31, 6)):
    name = 'abcdef'[(i + 2) % 6]
    corridor.fill(18, 1, z, 18, 5, z, 'air').fill(26, 1, z, 26, 5, z, 'air')
    corridor.fill(18, 1, z - 1, 18, 5, z - 1, 'post').fill(18, 1, z + 1, 18, 5, z + 1, 'post').fill(18, 5, z - 1, 18, 5, z + 1, 'railz')
    corridor.fill(26, 1, z - 1, 26, 5, z - 1, 'post').fill(26, 1, z + 1, 26, 5, z + 1, 'post').fill(26, 5, z - 1, 26, 5, z + 1, 'railz')
# At the head of the branch, an iron door that nobody has opened; at the west end of the hall the corridor just stops.
corridor.fill(20, 1, 32, 24, 6, 32, ['wall', 'wall2']).fill(21, 1, 32, 23, 5, 32, 'air').fill(21, 5, 32, 23, 5, 32, 'rail')
corridor.set(22, 1, 32, 'ironbar').set(22, 2, 32, 'ironbar2')
corridor.set(2, 1, 1, 'bench').set(2, 1, 7, 'bench').set(42, 1, 1, 'barrel').set(42, 2, 1, 'plant').set(41, 1, 7, 'barrel')
corridor.fill(19, 1, 20, 19, 1, 22, 'bench').fill(25, 1, 14, 25, 2, 14, 'barrel')
for x in range(1, 44, 2):
    corridor.set(x, 1, 4, 'rug3') if x % 6 == 1 else None
corridor.litter(1, 1, 43, 7, 'rug3', 0.02).decay(0.03, roles=['wall', 'wall2'], keep=3)
corridor.loot(43, 1, 7, 'west').loot(25, 1, 30, 'west', kind='barrel')
corridor.stand(21, 1, 28, yaw=270, look='doorframe')
corridor.note(22, 1, 4, 'Corridor Log', 'We numbered the doors on the left. Then we numbered the doors on the right. The numbers meet in the middle and disagree.',
              'The doors all open on the grass. We checked each one. Nobody has come in by the grass. The corridor is getting longer on the side where we are not looking.', facing='south')

onewall = c.build('doors_one_wall', (27, 16, 23), 'a room that was written up as a room: a bed, a lamp and a wall, with the other three walls left for later',
                  sill='cc:sill_stone', turf='cc:doormat_turf', timber='cc:jamb_timber', plate='cc:hatch_plate', op='oak_planks', sp='spruce_planks', dp='dark_oak_planks', paper='pink_terracotta', paper2='white_terracotta',
                  paper3='bone_block', rail='stripped_dark_oak_log[axis=x]', post='stripped_dark_oak_log[axis=y]', pane='glass_pane', glass='light_blue_stained_glass', bed='red_bed[facing=south,part=foot]',
                  bed2='red_bed[facing=south,part=head]', rug='red_carpet', rug2='white_carpet', rug3='black_carpet', lamp='lantern', hang='lantern[hanging=true]', fence='oak_fence', desk='dark_oak_slab[type=top]',
                  chair='dark_oak_stairs[facing=south]', shelf='bookshelf', shelf2='chiseled_bookshelf[facing=south]', plant='potted_fern', plant2='potted_poppy', candle='candle[candles=2,lit=true]',
                  lever='lever[face=wall,facing=south,powered=false]', ceil='white_concrete', chain='iron_chain[axis=y]', frame_post='stripped_dark_oak_log[axis=y]', frame_beam='stripped_dark_oak_log[axis=x]',
                  barrel='barrel[facing=up]', bell='bell[attachment=ceiling,facing=north]', end='end_rod[facing=up]', **doorset(w='oak', x='warped'))
onewall.fill(0, 0, 0, 26, 0, 22, ['turf', 'turf', 'sill'])
onewall.fill(1, 0, 1, 25, 0, 21, ['op', 'sp', 'op'])
onewall.fill(1, 1, 0, 25, 1, 0, ['dp', 'sp']).fill(1, 2, 0, 25, 3, 0, ['dp', 'sp']).fill(1, 4, 0, 25, 11, 0, ['paper', 'paper2', 'paper', 'paper3'])
onewall.fill(1, 12, 0, 25, 12, 0, 'rail').fill(0, 1, 0, 0, 12, 0, 'post').fill(26, 1, 0, 26, 12, 0, 'post')
for x in range(3, 25, 4):
    onewall.fill(x, 4, 0, x, 11, 0, 'paper2')
# A window and a door in the wall. The door stands open on the grass behind, which is the whole outside there is.
onewall.fill(17, 5, 0, 21, 9, 0, 'air').fill(17, 5, 0, 21, 5, 0, 'dp').fill(17, 9, 0, 21, 9, 0, 'dp').fill(18, 6, 0, 20, 8, 0, 'pane').fill(19, 6, 0, 19, 8, 0, 'dp').fill(18, 7, 0, 20, 7, 0, 'dp')
onewall.fill(5, 1, 0, 8, 7, 0, 'air').fill(4, 1, 0, 4, 8, 0, 'frame_post').fill(9, 1, 0, 9, 8, 0, 'frame_post').fill(4, 8, 0, 9, 8, 0, 'frame_beam')
door(onewall, 6, 1, 0, 'w', 's', open=False)
onewall.fill(7, 1, 0, 8, 7, 0, 'air')
door(onewall, 7, 1, 0, 'x', 's', open=True)
onewall.fill(10, 1, 1, 11, 1, 1, 'barrel').set(10, 2, 1, 'plant2').set(11, 2, 1, 'plant')
# The furniture, standing in front of nothing.
onewall.set(14, 1, 3, 'bed').set(14, 1, 2, 'bed2').fill(14, 1, 1, 15, 1, 1, 'dp')
onewall.fill(12, 1, 2, 12, 2, 2, 'fence').set(12, 3, 2, 'lamp').fill(16, 1, 2, 16, 1, 2, 'dp').set(16, 2, 2, 'candle')
onewall.fill(1, 1, 2, 3, 4, 3, 'shelf').fill(1, 1, 4, 1, 4, 6, 'shelf2').fill(2, 5, 2, 3, 5, 3, 'dp')
onewall.fill(8, 1, 10, 18, 1, 16, 'rug2').fill(9, 1, 11, 17, 1, 15, 'rug').fill(11, 1, 12, 15, 1, 14, 'rug3')
onewall.fill(20, 1, 14, 24, 1, 14, 'desk').fill(20, 0, 14, 20, 0, 14, 'dp').fill(24, 1, 15, 24, 1, 15, 'dp').set(22, 1, 15, 'chair').set(21, 2, 14, 'candle').set(23, 2, 14, 'plant')
onewall.fill(2, 1, 12, 4, 3, 12, 'shelf').fill(2, 1, 14, 4, 1, 14, 'barrel')
onewall.set(13, 2, 1, 'lever')
# A frame in the middle of the floor with a door in it and no wall to speak of: open, and it gives onto the same grass as the rest.
onewall.fill(13, 1, 17, 13, 6, 17, 'frame_post').fill(17, 1, 17, 17, 6, 17, 'frame_post').fill(13, 7, 17, 17, 7, 17, 'frame_beam')
door(onewall, 14, 1, 17, 'x', 's', open=True)
onewall.fill(15, 1, 17, 16, 5, 17, 'air')
# The ceiling, which is a piece of ceiling: a patch of white, a lamp on a chain and no roof for it to belong to.
onewall.fill(8, 13, 8, 18, 13, 14, 'ceil')
onewall.fill(13, 8, 11, 13, 12, 11, 'chain').set(13, 7, 11, 'hang').set(13, 12, 11, 'hang')
onewall.line((8, 13, 8), (8, 15, 8), 'post').line((18, 13, 14), (18, 15, 14), 'post')
onewall.litter(1, 1, 25, 21, 'rug2', 0.012).decay(0.04, roles=['paper', 'paper2', 'pane'], keep=3)
onewall.loot(3, 1, 7, 'east').loot(24, 1, 17, 'west', kind='barrel')
onewall.stand(22, 1, 4, yaw=180, look='doorframe')
onewall.note(21, 2, 15, 'Room 1 of 1', 'We were told this was a room. It has a bed and a lamp and a wall. We are not complaining about the other three walls.',
             'They were never specified. Somebody has put a door in the middle of the floor for the people who would rather leave without going round.', facing='south')

hall_b = c.build('doors_threshold_hall', (57, 36, 57), 'the landing the Doorman keeps: a floor of hatches, twelve frames round the rim and one big door at the south with the way down behind it',
                 sill='cc:sill_stone', turf='cc:doormat_turf', timber='cc:jamb_timber', plate='cc:hatch_plate', dp='dark_oak_planks', sp='spruce_planks', slab='smooth_stone_slab[type=bottom]', hatch='iron_trapdoor[facing=north,half=bottom,open=false]',
                 hatch2='dark_oak_trapdoor[facing=north,half=bottom,open=false]', hatch3='warped_trapdoor[facing=east,half=bottom,open=false]', hatchop='dark_oak_trapdoor[facing=north,half=bottom,open=true]',
                 post='stripped_dark_oak_log[axis=y]', beamx='stripped_dark_oak_log[axis=x]', beamz='stripped_dark_oak_log[axis=z]', black='black_concrete', glow='shroomlight', lamp='lantern', hang='lantern[hanging=true]',
                 iron='iron_block', bars='iron_bars', rug='red_carpet', rug2='black_carpet', glass='yellow_stained_glass', verdi='waxed_oxidized_copper', verdi2='waxed_weathered_copper', end='end_rod[facing=up]',
                 sea='sea_lantern', panel='stripped_warped_stem[axis=y]', warped='warped_planks', **doorset(w='warped', x='crimson', y='dark_oak'))
hall_b.fill(0, 0, 0, 56, 0, 56, ['sill', 'plate', 'turf', 'sill'])
for ring in range(27, 0, -1):
    hall_b.disc(28, 0, 28, ring, ['sill', 'timber', 'plate', 'dp'][(ring // 3) % 4])
hall_b.disc(28, 0, 28, 7, 'iron').disc(28, 0, 28, 6, 'black').disc(28, 0, 28, 3, 'iron').disc(28, 0, 28, 26.6, 'verdi', inner=26.4)
# Hatches laid flat across the floor in a lattice, some of them open on a dark pit.
for gx in range(-4, 5):
    for gz in range(-4, 5):
        x, z = 28 + gx * 5, 28 + gz * 5
        if math.hypot(x - 28, z - 28) < 11 or math.hypot(x - 28, z - 28) > 23:
            continue
        role = ['hatch', 'hatch2', 'hatch3'][(gx * 3 + gz * 5) % 3]
        for dx in (0, 1):
            for dz in (0, 1):
                hall_b.set(x + dx, 1, z + dz, role)
        if (gx + gz) % 4 == 0:
            hall_b.set(x, 0, z, 'black').set(x + 1, 0, z, 'black').set(x, 1, z, 'hatchop').set(x + 1, 1, z, 'hatchop')
# Twelve frames round the rim, each with a door in it that faces the middle, and between them a post with a lamp.
for k in range(12):
    a = math.radians(k * 30)
    x, z = round(28 + 24.5 * math.cos(a)), round(28 + 24.5 * math.sin(a))
    along_x = abs(math.sin(a)) > abs(math.cos(a))
    for dy in range(0, 10):
        if along_x:
            hall_b.set(x - 1, 1 + dy, z, 'post').set(x + 1, 1 + dy, z, 'post')
        else:
            hall_b.set(x, 1 + dy, z - 1, 'post').set(x, 1 + dy, z + 1, 'post')
    if along_x:
        hall_b.fill(x - 1, 10, z, x + 1, 10, z, 'beamx').fill(x - 2, 11, z, x + 2, 11, z, 'beamx')
        face = 'n' if z > 28 else 's'
    else:
        hall_b.fill(x, 10, z - 1, x, 10, z + 1, 'beamz').fill(x, 11, z - 2, x, 11, z + 2, 'beamz')
        face = 'w' if x > 28 else 'e'
    hall_b.set(x, 12, z, 'lamp')
    door(hall_b, x, 1, z, 'wxy'[k % 3], face, open=k % 2 == 0)
    pa = math.radians(k * 30 + 15)
    px, pz = round(28 + 25.5 * math.cos(pa)), round(28 + 25.5 * math.sin(pa))
    hall_b.fill(px, 1, pz, px, 5, pz, 'post').set(px, 6, pz, 'hang')
# Doors left in the air over the hall, each a frame with a door in it and no wall to hold it.
for k, (ax, ay, az) in enumerate(((14, 18, 14), (42, 22, 14), (14, 24, 42), (42, 16, 42), (28, 27, 10), (10, 20, 28), (46, 25, 28))):
    hall_b.fill(ax - 1, ay, az, ax - 1, ay + 4, az, 'post').fill(ax + 2, ay, az, ax + 2, ay + 4, az, 'post').fill(ax - 1, ay + 5, az, ax + 2, ay + 5, az, 'beamx')
    hall_b.set(ax, ay, az, 'w_n' + ('o' if k % 2 else 'c') + 'l').set(ax, ay + 1, az, 'w_n' + ('o' if k % 2 else 'c') + 'u')
# The big door, to the south: the frame is twelve across and the way down stands in front of it.
hall_b.fill(22, 1, 52, 34, 14, 52, 'dp').fill(23, 1, 52, 33, 12, 52, 'air')
hall_b.fill(21, 1, 52, 21, 15, 52, 'post').fill(35, 1, 52, 35, 15, 52, 'post').fill(21, 15, 52, 35, 15, 52, 'beamx').fill(22, 14, 52, 34, 14, 52, 'timber')
hall_b.fill(24, 13, 52, 32, 13, 52, 'glass').fill(26, 14, 52, 30, 14, 52, 'glass').fill(28, 14, 52, 28, 14, 52, 'glow').fill(23, 1, 53, 33, 12, 55, 'air')
hall_b.fill(22, 1, 53, 22, 12, 55, 'dp').fill(34, 1, 53, 34, 12, 55, 'dp').fill(22, 13, 53, 34, 13, 55, 'dp')
hall_b.fill(26, 1, 54, 30, 1, 54, 'black').fill(27, 1, 52, 29, 11, 52, 'glow').fill(27, 1, 48, 29, 1, 51, 'rug2').fill(28, 1, 46, 28, 1, 51, 'rug')
hall_b.set(24, 1, 49, 'end').set(32, 1, 49, 'end').set(24, 1, 53, 'lamp').set(32, 1, 53, 'lamp')
hall_b.litter(3, 3, 53, 53, 'rug2', 0.015)
hall_b.loot(28, 1, 44, 'north').loot(18, 1, 34, 'east')
hall_b.stand(38, 1, 36, yaw=270, look='doorframe')
hall_b.note(28, 1, 41, 'Reception', 'The Doorman was hired to keep the door. Nobody said which one. He is very thorough. He has kept all of them.',
            'If he asks whether you are expected, say yes. Everybody is. That is what the floor is for.', facing='north')
hall_b.lair((28, 1, 28), (28, 1, 49))
