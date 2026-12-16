"""Copy 19, Lung: a world that breathes. Pink skin over bone white, the dull red of marrow and a low warm light like the inside of an eyelid."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('19')
c.world(sky=0xE9B7C4, fog=0xF2CBD2, clouds=0xFFE9EE, cloud_height=300, fog_start=20, fog_end=240, sun_at=84, daylight=0.72, stars=0.0, sunlight=0xFFB4BE, light=0x4A2C36,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='spore_blossom_air', chance=0.003)
c.biome('alveoli', grass=0xE8A0B0, water=0xE090A8, sky=0xEDBDCB, fog=0xF5D0D8, particle='spore_blossom_air', chance=0.006, temp=0.9)
c.biome('bronchial_wood', grass=0xD890A4, foliage=0xF4B8CC, water=0xD8809C, sky=0xE6B0C0, fog=0xEBC0CA, fog_end=170, particle='cloud', chance=0.004, temp=0.8)
c.biome('pleural_sheet', grass=0xF0C8D2, water=0xF2B0C4, sky=0xF2CBD6, fog=0xF8DDE2, particle='bubble_pop', chance=0.004, temp=0.7)
c.biome('rib_arcade', grass=0xE4D0C0, water=0xD090A0, sky=0xE0B4BE, fog=0xE8C4CA, fog_end=200, particle='white_ash', chance=0.004, temp=0.8)

c.ground('spongestone', 'bubbles', 0xE49CAE, accent=0xBC6880, second=0xF6CCD6)
c.ground('rib_bone', 'ribs', 0xEBDCC6, accent=0xC4AC92, second=0xFAF1E4)
c.ground('pleura', 'swirl', 0xDE8CA2, accent=0xF6B6C6, second=0xA85A72)
c.ground('bronchial_bark', 'bark', 0xB87888, accent=0x8A4A5E, second=0xD8A2B2)
c.ore('bellowstone', 0xEE8CA2, 'ring', 'block', 'cube', host='spongestone')
c.ore('pleurite', 0xFAF2EA, 'flake', 'crust', 'disc', host='rib_bone')
c.ore('rosemarrow', 0xC4284C, 'drop', 'lump', 'gem', host='pleura')
c.ore('airlode', 0xBFE6FF, 'eye', 'twins', 'leaf', host='spongestone')
c.icon('bottled_breath', 0xF2B8CA, ['', '', '.....kkkk', '.....kkkk', '......33', '.....3113', '.....3113', '....311113', '...31122213', '..3112w2w213', '..312w2w2w13', '..312ww2ww13', '..3112w2w213', '...31122213', '....331113', '......333'],
       k=0x8A5A44, w=0xFFE8F0)
c.food('puff_loaf', 'loaf', 0xF2D2A0, a=0xFFF0D0, b=0xD8A870, c=0xB88A58)
c.food('marrow_broth', 'bowl', 0xE08CA0, a=0xF4B6C6, b=0xC4506E, c=0xFAE4EA)

rib = c.mat('c19_rib', 'enamel', 0xF0E4D2)
flesh = c.mat('c19_flesh', 'satin', 0xE890A6)
marrow = c.mat('c19_marrow', 'leather', 0xB04A68)
glassm = c.mat('c19_glass', 'crystal', 0xF8D4DE)
brass = c.mat('c19_brass', 'metal', 0xC49A86)
air = c.mat('c19_air', 'energy', 0xFFD6E4)
paper = c.mat('c19_paper', 'cloth', 0xC8A888)


@model('last_gasp', grip=(8, 1), motion='greatsword')
def last_gasp(m):
    """A drawn breath: a spine of pink flesh with bone ribs set across it like a fish, the blade narrowing as if the air were going in."""
    haft(m, -6, 4, 1.8, marrow, rib, [(-5, -3), (0, 2)], cap=rib)
    m.box(4.6, 4, 7, 11.4, 5.6, 9, rib)
    m.cone(8, 5.6, 9, 2.0, 3.2, flesh, steps=3, facets=8)
    m.ribbon([(8, 9), (8.3, 15), (8.9, 22), (9.4, 30)], 3.0, 0.5, 1.3, flesh, edge=air, edge_width=0.4)
    for i in range(6):
        y, w = 10.5 + i * 3.0, 3.4 - i * 0.5
        m.beam((8 - w, y, 8), (8, y + 1.7, 8), 0.9, 2.0, rib)
        m.beam((8 + w, y, 8), (8, y + 1.7, 8), 0.9, 2.0, rib)
    m.box(7.6, 9, 7.6, 8.4, 13, 8.4, air, glow=True)


@model('tidal_pike', grip=(8, 6), motion='polearm')
def tidal_pike(m):
    """A windpipe for a shaft, ringed in bone, with a fork of bronchi at the point and the sac at the heel where the breath is kept."""
    m.box(7, -10, 7, 9, 24, 9, flesh)
    for y in range(-8, 24, 3):
        m.box(6.5, y, 6.5, 9.5, y + 1.1, 9.5, rib)
    m.cone(8, -16, -9, 1.0, 3.6, marrow, steps=4, facets=8)
    m.box(7.5, -12, 7.5, 8.5, -10, 8.5, air, glow=True)
    m.crystal(8, 24, 31.5, 1.3, rib, tip=0.5)
    m.beam((8, 24, 8), (4.2, 29, 8), 1.1, 1.1, rib)
    m.beam((8, 24, 8), (11.8, 29, 8), 1.1, 1.1, rib)
    m.box(3.8, 29, 7.6, 4.6, 31, 8.4, air, glow=True)
    m.box(11.4, 29, 7.6, 12.2, 31, 8.4, air, glow=True)


bow('leak_bow', rib, flesh, marrow, accent=brass, glow=air, length=36, style='recurve', string='white_wool')


@model('diaphragm_maul', grip=(8, 0), motion='hammer')
def diaphragm_maul(m):
    """A handle with a joint in it and a flat dome for a head, stretched over a ring of bone with spokes under it like a drum."""
    haft(m, -8, 12, 1.8, marrow, rib, [(-7, -5), (6, 8)], cap=rib)
    m.cone(8, 7.4, 9.6, 1.6, 2.6, rib, steps=2, facets=8)
    m.box(3, 12, 5, 13, 13.4, 11, rib)
    m.cone(8, 13.4, 23, 5.8, 1.4, flesh, steps=6, facets=12)
    m.box(7.2, 23, 7.2, 8.8, 25, 8.8, brass)
    m.beam((2.4, 13.8, 8), (13.6, 13.8, 8), 0.8, 0.8, rib)
    m.beam((8, 13.8, 2.4), (8, 13.8, 13.6), 0.8, 0.8, rib, plane='xz')
    m.box(2.6, 12.4, 4.6, 3.6, 14, 11.4, air, glow=True)


@model('cupping_glass', grip=(8, 2), motion='staff')
def cupping_glass(m):
    """A glass cup on a pole with a rubber bulb at the other end. It is for pulling something out."""
    haft(m, -10, 14, 1.4, 'wood_cherry', brass, [(-9, -7), (5, 6)])
    m.cone(8, -16, -9, 1.0, 3.6, marrow, steps=4, facets=10)
    m.cone(8, 14, 30, 1.2, 6.6, glassm, steps=7, facets=12)
    m.cone(8, 29.4, 30.6, 6.8, 6.8, rib, steps=1, facets=12)
    m.cone(8, 18, 19, 3.0, 3.0, brass, steps=1, facets=10)
    m.crystal(8, 22, 28, 1.6, air, tip=0.3, glow=True)


pickaxe('spiro_pick', rib, 'wood_cherry', brass, accent=flesh, length=22, style='curved')
toolaxe('rib_axe', rib, 'wood_cherry', brass, accent=flesh, length=22, style='felling')
shovel('lobe_spade', flesh, 'wood_cherry', brass, length=24, style='spade')
hoe('cilia_rake', rib, 'wood_cherry', brass, length=24, style='sickle')
fishing_rod('trachea_rod', 'wood_cherry', rib, brass, accent=air, length=36, style='plain')

vial('spare_breath', glassm, brass, accent=flesh, glow=air, style='round')
charm('rib_splint', rib, marrow, accent=brass, style='tag')


@model('paper_bag', kind='block')
def paper_bag(m):
    m.box(4.2, 1, 5.2, 11.8, 9, 10.8, paper)
    m.box(4.8, 9, 5.8, 11.2, 11, 10.2, paper)
    m.box(5.6, 11, 6.4, 10.4, 12.4, 9.6, paper)
    m.box(7.2, 12.4, 7.2, 8.8, 13.4, 8.8, paper)
    m.box(4, 4, 5, 12, 4.8, 11, 'wrap_brown')
    m.box(7.2, 5, 4.8, 8.8, 7, 5.2, air, glow=True)


@model('bellowrib_helmet', kind='worn', gui=ICON_VIEW)
def bellowrib_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 12.4, 15.2, flesh)
    m.box(0.5, 10.6, 0.5, 15.5, 12.0, 15.5, rib)
    m.box(2.8, 7.2, 0.6, 13.2, 10.2, 1, marrow)
    m.box(3.6, 7.6, 0.4, 5.6, 9.2, 0.8, air, glow=True)
    m.box(10.4, 7.6, 0.4, 12.4, 9.2, 0.8, air, glow=True)
    # Two round filters on the cheeks and a valve between them.
    for x in (1.6, 12.4):
        m.box(x, 3.4, -1.4, x + 2.0, 7.0, 1.0, rib)
        m.box(x + 0.4, 3.8, -1.8, x + 1.6, 6.6, -1.4, marrow)
    m.box(5.8, 3.2, -0.6, 10.2, 6.4, 0.8, rib)
    for x in (6.6, 7.8, 9.0):
        m.box(x, 3.6, -1.0, x + 0.6, 6.0, -0.6, marrow)
    # A windpipe over the crown from brow to nape, ringed, with two lobes hanging off the back of it.
    for i in range(8):
        m.box(6.2, 12.0, 0.8 + i * 1.9, 9.8, 13.6, 2.4 + i * 1.9, rib if i % 2 == 0 else flesh)
    m.cone(4.0, 8, 15, 1.4, 3.0, flesh, zc=14.0, steps=4, facets=8)
    m.cone(12.0, 8, 15, 1.4, 3.0, flesh, zc=14.0, steps=4, facets=8)


@model('bellowrib_chestplate', kind='worn', gui=ICON_VIEW)
def bellowrib_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, flesh)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, rib)
    # The chest swells: two lobes pushed out in front, hooped in bone.
    m.cone(5.6, 4.4, 13, 3.2, 1.8, flesh, zc=5.2, steps=6, facets=10)
    m.cone(10.4, 4.4, 13, 3.2, 1.8, flesh, zc=5.2, steps=6, facets=10)
    for y in (5.2, 7.2, 9.2, 11.2):
        m.box(3.2, y, 3.0, 12.8, y + 0.9, 4.2, rib)
    m.box(7.3, 3.6, 2.6, 8.7, 12.8, 3.4, rib)
    m.box(7.4, 8, 2.2, 8.6, 9.2, 2.8, air, glow=True)
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        m.cone((x0 + x1) / 2, 9.6, 14.4, 2.4, 1.6, flesh, zc=8.0, steps=4, facets=8)
        m.box(x0, 9.2, 5.0, x1, 10.4, 11.0, rib)
    m.box(7.4, 2.6, 10.6, 8.6, 13, 11.4, rib)
    for y in (4, 6, 8, 10):
        m.box(4.6, y, 10.6, 11.4, y + 0.8, 11.2, rib)


@model('bellowrib_leggings', kind='worn', gui=ICON_VIEW)
def bellowrib_leggings(m):
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, rib)
    m.box(7, 11.6, 5, 9, 13.4, 5.5, marrow)
    for cx in (5.4, 10.6):
        for i in range(5):
            r = 2.3 if i % 2 == 0 else 1.7
            m.cone(cx, 1.0 + i * 2.0, 2.9 + i * 2.0, r, r, flesh if i % 2 == 0 else marrow, zc=8.0, steps=1, facets=8)
        m.box(cx - 2.4, 5.6, 5.4, cx + 2.4, 6.5, 10.6, rib)
        m.box(cx - 0.3, 3, 4.6, cx + 0.3, 11, 5.2, air, glow=True)


@model('bellowrib_boots', kind='worn', gui=ICON_VIEW)
def bellowrib_boots(m):
    for cx in (4.6, 11.4):
        m.box(cx - 2.6, 0.6, 2.2, cx + 2.6, 1.8, 12.3, rib)
        m.cone(cx, 1.8, 6.4, 2.6, 2.1, flesh, zc=5.0, steps=3, facets=10)
        for i in range(3):
            r = 2.5 if i % 2 == 0 else 1.9
            m.cone(cx, 6 + i * 2.2, 7.8 + i * 2.2, r, r, flesh if i % 2 == 0 else marrow, zc=9.0, steps=1, facets=8)
        m.box(cx - 2.2, 12.4, 6.6, cx + 2.2, 13.4, 11.4, rib)
        m.box(cx - 0.4, 2, 2.0, cx + 0.4, 3, 2.4, air, glow=True)


@armor('bellowrib')
def bellowrib(s):
    """A pink hood with a round filter on each cheek and a ringed windpipe over the crown, a chest hooped in bone that bulges in the middle
    and, folded out behind, two lungs with their branching vessels drawn on them."""
    s.ramp('pink', ['FFD0DC', 'F4A0B8', 'D0688A', '96385A'], 'PpqQ')
    s.ramp('bone', ['FAF0E2', 'E2D0B8', 'B49C84', '78604C'], 'RrsS')
    s.ramp('vein', ['E04060', 'A82040', '661028'], 'VvX')
    s.dot('L', 0xFFE8F0)
    s.dot('K', 0x3A1A24)

    h = s.head
    h.shade('pink')
    h.map('f', ['RrRRRRrS', 'PPPPPPPq', 'PpPPPPpq', 'PKLPPLKq', 'RRpRRpRR', 'RsKRRKsR', 'RrKSSKrR', 'qQqQQqQq'])
    h.map('r', ['RrRRRRrS', 'PPPPPPPq', 'PpPPPPqq', 'PPPpPPqq', 'RRRrPPqq', 'RsSrPPqq', 'RRRrPPqq', 'qQqQQqQq'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['RrRRRRrS', 'PPPPPPPq', 'PpPPPPqq', 'PPPVvPqq', 'PPpVPPqq', 'PPPVVPqq', 'PpPPvPqq', 'qQqQQqQq'])
    h.map('t', ['qqqqqqqq'] + ['PPPPPPPq'] * 6 + ['qQqQQqQq'])
    # The windpipe over the crown: rings of bone and pink in turn.
    for face in 'frbl':
        s.hat.map(face, ['RrRrRrRr', 'PpPpPpPq', 'RrRrRrRr', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['........', '..RRRR..', '..PPPP..', '..RRRR..', '..PPPP..', '..RRRR..', '..PPPP..', '..RRRR..'])

    b = s.body
    b.shade('pink')
    front = ['RrRRRRrS'] + ['PPPRRpPq'] * 10 + ['RrRRRRrS']
    b.map('f', front)
    for y in (2, 4, 6, 8):
        b.hline('f', y, 0, 7, 'R')
        b.hline('f', y + 1, 0, 7, 's')
    b.vline('f', 3, 1, 10, 'R')
    b.vline('f', 4, 1, 10, 'r')
    b.rect('f', 0, 1, 1, 1, 'P')
    b.rect('f', 6, 1, 7, 1, 'q')
    b.put('f', 3, 9, 'L')
    b.put('f', 4, 9, 'L')
    b.map('b', ['RrRRRRrS'] + ['PPPVvPPq', 'PPPVvPPq', 'RrRVvRrS', 'PPPVvPPq', 'PPVvVvPq', 'PPPVvPPq', 'RrRVvRrS', 'PPPVvPPq', 'PPPVvPPq', 'PPPVvPPq'] + ['RrRRRRrS'])
    for face in 'rl':
        b.map(face, ['RrrS'] + ['PppQ', 'RrsS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ'] + ['RrrS'])
    b.map('t', ['RrRRRRrS', 'PPPPPPPq', 'PPPPPPPq', 'qQqQQqQq'])
    a = s.arm
    a.shade('pink')
    for face in 'frbl':
        a.map(face, ['RrrS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'RrrS', 'qQqQ'])
    a.map('t', ['RrrS', 'RPPS', 'RPPS', 'sSSs'])
    w = s.waist
    w.shade('pink')
    for face in 'fb':
        w.map(face, ['RrRRRRrS', 'PPPRRPPq', 'PPPPPPPq', 'RRRRRRRr', 'PPPPPPqq', 'sSsSSsSs'], y=6)
    w.map('r', ['RrrS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'sSSs'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('pink')
    for face in 'frbl':
        g.map(face, ['RrrS', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'RrsS', 'PppQ', 'PppQ', 'sSSs'])
    f = s.foot
    f.shade('pink')
    for face in 'frbl':
        f.map(face, ['RrrS', 'PppQ', 'RrsS', 'PppQ', 'RrsS', 'sSSs'], y=6)
    f.map('f', ['RrrS', 'PLLq', 'RrsS', 'PppQ', 'RrsS', 'sSSs'], y=6)
    f.map('u', ['sSSs', 'sqqs', 'sqqs', 'sSSs'])

    # The lungs behind: two rounded lobes with a notch cut out of the inner edge, and a tree of vessels branching down each from the top.
    widths = [3, 5, 6, 7, 8, 9, 9, 10, 10, 10, 10, 10, 10, 9, 9, 8, 7, 6, 4, 2]
    copykit.armor_tool.WING_SHAPES['lobe'] = [''.join('#' if x < wd else '.' for x in range(10)) for wd in widths]
    wings(s, 'pink', 'lobe', lining='pink', edge='bone')
    k = s.wing
    for y in range(0, 16):
        k.put('b', 0, y, 'V')
        k.put('b', 1, y, 'v')
    for y, run in ((3, 4), (6, 6), (9, 7), (12, 6)):
        for x in range(1, run + 1):
            k.put('b', x, y + x // 3, 'v')
            k.put('b', x, y + x // 3 + 1, 'X') if x % 2 == 0 else None
    for y in range(2, 17, 4):
        for x in range(0, 9):
            if x < widths[y] - 1:
                k.put('f', 9 - x, y, 'R' if x % 2 == 0 else 'r')


# Who is still out there.

@humanoid('lung_tallyman')
def tallyman(s):
    """A foreman in a pink work smock with a count scratched down the front in fives, a flat cap and a horn on a cord held to the ear."""
    s.ramp('smock', ['E8B4C2', 'CC8C9E', 'A8647C', '7A4058'], 'CcdD')
    s.ramp('chalk', ['FFFFFF', 'E6DEDA', 'B8AEAC'], 'SsZ')
    s.ramp('skin', ['E6C8BC', 'C4A296', '9A7C72'], 'Hhj')
    s.cover('smock')
    for y in range(1, 11, 2):
        s.body.hline('f', y, 1, 7, 's')
    for x in (1, 3, 5):
        s.body.vline('f', x, 1, 9, 'S')
    s.body.rect('f', 0, 11, 8, 11, 'D')
    s.arm.shade('smock', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcdD', '____', 'SsSs', '____', '____', 'SsSs', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('smock', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    k = s.kit
    k.at(0, 5.2, 0, 9.4, 2.4, 9.4, 'A8647C')
    k.at(0, 4.2, -5.0, 9.4, 0.8, 2.6, '7A4058')
    k.at(-5.2, 0.4, 0, 1.2, 3.4, 3.4, 'E8B4C2')
    k.at(-6.8, 1.0, 0, 2.8, 2.6, 2.6, 'CC8C9E', rot=('z', 14))
    for i in range(5):
        k.at(5.2, 2.8 - i * 1.6, 0.4, 0.9, 0.9, 0.9, 'FFFFFF' if i % 2 == 0 else 'E6DEDA')


@humanoid('lung_wheezer')
def wheezer(s):
    """A thin figure whose ribs show through a split smock, with a hooped hose running from a canister on its mouth up over the crown."""
    s.ramp('bone', ['FAF0E2', 'E2D0B8', 'B49C84', '78604C'], 'RrsS')
    s.ramp('pink', ['F4A0B8', 'D0688A', '96385A', '5A2036'], 'PpqQ')
    s.cover('bone')
    for part in (s.body, s.arm, s.leg):
        part.shade('bone')
    for y in (1, 3, 5, 7, 9):
        s.body.hline('f', y, 1, 7, 'P').hline('f', y + 1, 1, 7, 'q')
    s.body.vline('f', 4, 0, 11, 'S')
    s.arm.shade('bone', tone=1)
    s.leg.shade('bone', tone=2)
    s.head.shade('bone')
    s.head.rect('f', 1, 3, 3, 4, 'Q').rect('f', 5, 3, 7, 4, 'Q').rect('f', 2, 6, 6, 7, 'q')
    k = s.kit
    k.at(0, -2.4, -4.4, 3.4, 3.4, 2.0, 'D0688A')
    k.at(0, -2.4, -5.6, 2.0, 2.0, 0.6, '96385A')
    for i in range(6):
        k.at(0, -1 + i * 1.1, -4.3 + (0.7 if i > 3 else 0), 1.0, 1.0, 1.0, 'F4A0B8' if i % 2 == 0 else 'FAF0E2')
    k.at(0, 4.7, -2.6, 1.6, 1.0, 5.0, 'F4A0B8')
    k.at(0, 4.7, 3.4, 1.6, 1.0, 4.0, 'D0688A')


@humanoid('lung_gulper')
def gulper(s):
    """The one that breathes in: a wide open mouth, a pouch hung under the chin and a cheek swollen out on either side of the head."""
    s.ramp('skin', ['F4B4C4', 'DC8CA2', 'B4607C', '803A56'], 'PpqQ')
    s.ramp('dark', ['8A3A52', '5A1E36', '2E0C1C'], 'DdX')
    s.ramp('bone', ['FAF0E2', 'E2D0B8', 'B49C84'], 'RrS')
    s.cover('skin')
    s.body.rect('f', 1, 0, 7, 2, 'R')
    for y in (4, 7):
        s.body.hline('f', y, 0, 7, 'q')
    s.body.rect('f', 3, 3, 5, 9, 'D')
    s.arm.shade('skin', tone=1)
    s.leg.shade('skin', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 2, 2, 3, 'X').rect('f', 5, 2, 6, 3, 'X')
    s.head.rect('f', 1, 4, 6, 7, 'D').rect('f', 2, 5, 5, 6, 'X')
    s.head.hline('f', 4, 1, 6, 'R').hline('f', 7, 1, 6, 'r')
    k = s.kit
    for sign in (-1, 1):
        k.at(sign * 6.0, -1.0, -0.4, 4.6, 5.4, 5.6, 'FFD6E0')
        k.at(sign * 7.4, -1.0, -0.4, 1.6, 3.8, 4.2, 'F4A0B8')
    k.at(0, -5.6, -1.4, 6.0, 3.8, 5.2, 'DC8CA2')
    k.at(0, -6.4, -1.6, 4.2, 2.4, 3.8, 'B4607C')
    k.at(0, 4.4, 0, 8.6, 0.8, 8.6, 'E2D0B8')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(sponge='cc:spongestone', rib='cc:rib_bone', skin='cc:pleura', bark='cc:bronchial_bark', pink='pink_wool', white='white_wool', pc='pink_concrete', wc='white_concrete',
           pt='pink_terracotta', bone='bone_block', glass='pink_stained_glass', pane='pink_stained_glass_pane', clear='glass', lamp='lantern', hang='lantern[hanging=true]',
           glow='shroomlight', lit='sea_lantern', iron='iron_block', bars='iron_bars', copper='waxed_exposed_cut_copper', copper2='waxed_oxidized_cut_copper', planks='cherry_planks',
           log='stripped_cherry_log[axis=y]', beam='stripped_cherry_log[axis=x]', beamz='stripped_cherry_log[axis=z]', fence='cherry_fence', slab='cherry_slab[type=bottom]',
           slabt='cherry_slab[type=top]', carpet='pink_carpet', carpet2='white_carpet', black='black_concrete', barrel='barrel[facing=up]', chain='iron_chain[axis=y]', chainx='iron_chain[axis=x]',
           vein='nether_wart_block', wart='red_nether_bricks', note='note_block', bell='bell[attachment=ceiling,facing=north]', ladder='ladder[facing=south]')

camp = c.build('lung_tally_camp', (31, 16, 31), 'the crews camp: tents in a ring round a count post, the ground marked in strips of in and out so nobody had to be told when to lift',
               stair='cherry_stairs[facing=east]', stairw='cherry_stairs[facing=west]', stairs='cherry_stairs[facing=north]', stairn='cherry_stairs[facing=south]',
               bedf='pink_bed[facing=north,part=foot]', bedh='pink_bed[facing=north,part=head]', **PAL)
camp.fill(0, 0, 0, 30, 0, 30, ['sponge', 'sponge', 'skin', 'rib'])
# The floor is marked in strips, one to a breath: pink for in, white for out, round the post.
for x in range(31):
    for z in range(31):
        d = math.hypot(x - 15, z - 15)
        if 4.5 <= d <= 14.2:
            sector = int(((math.atan2(z - 15, x - 15) + math.pi) / (math.pi / 8)))
            camp.set(x, 0, z, 'pc' if sector % 2 == 0 else 'wc')
camp.disc(15, 0, 15, 4.2, 'rib').disc(15, 0, 15, 2.2, 'skin')
# The count post: a rib standing up with hoops on it, a cross beam at the top and a board that keeps the tally.
camp.fill(15, 1, 15, 15, 11, 15, 'rib')
for y in (3, 6, 9):
    camp.disc(15, y, 15, 1.6, 'bone', inner=1.2)
camp.fill(10, 11, 15, 20, 11, 15, 'beam').set(10, 10, 15, 'hang').set(20, 10, 15, 'hang').set(15, 12, 15, 'lamp')
camp.fill(13, 4, 13, 17, 7, 13, 'black')
for x in (13, 14, 16, 17):
    camp.fill(x, 5, 13, x, 6, 13, 'white')
camp.fill(15, 1, 12, 15, 1, 12, 'barrel')
# Six tents in a ring. Each is a pink dome with its door to the post and two cots, because everything in this camp came in twos.
for k in range(6):
    ang = math.radians(k * 60 + 30)
    ux, uz = math.cos(ang), math.sin(ang)
    cx, cz = 15 + ux * 10, 15 + uz * 10
    for y in range(1, 8):
        camp.tower(cx, y, y, cz, 4.8 - 0.62 * (y - 1), 'pink' if y % 2 else 'white', inside='air')
    camp.fill(round(cx), 8, round(cz), round(cx), 10, round(cz), 'rib')
    camp.set(cx, 11, cz, 'lamp')
    for t in (3.6, 4.2, 4.8):
        for off in (-1, 0, 1):
            px, pz = cx - ux * t - uz * off, cz - uz * t + ux * off
            for dy in (1, 2, 3):
                camp.set(px, dy, pz, 'air')
    camp.set(cx - ux * 4.4, 4, cz - uz * 4.4, 'rib')
    for side in (-1.6, 1.6):
        camp.set(cx + ux * 1.4 - uz * side, 1, cz + uz * 1.4 + ux * side, 'slab')
        camp.set(cx + ux * 1.4 - uz * side, 2, cz + uz * 1.4 + ux * side, 'carpet')
    camp.set(cx + ux * 0.2, 1, cz + uz * 0.2, 'barrel').set(cx + ux * 0.2, 2, cz + uz * 0.2, 'lamp')
# Stakes round the edge, tall then short then tall: in, out, in.
for k in range(24):
    ang = math.radians(k * 15)
    px, pz = round(15 + 14.6 * math.cos(ang)), round(15 + 14.6 * math.sin(ang))
    camp.fill(px, 1, pz, px, 4 if k % 2 == 0 else 2, pz, 'rib')
    if k % 2 == 0:
        camp.set(px, 5, pz, 'lamp')
# The lift line: two benches facing across a table, set where the crews sat to wait for the turn of the count.
camp.fill(3, 1, 26, 11, 1, 26, 'slab').fill(3, 1, 28, 11, 1, 28, 'slab')
for x in range(3, 12):
    camp.set(x, 1, 25, 'stairs').set(x, 1, 29, 'stairn')
camp.fill(22, 1, 3, 27, 1, 3, 'barrel').fill(22, 1, 5, 27, 1, 5, 'barrel')
camp.litter(2, 2, 28, 28, 'carpet2', 0.04).decay(0.05, roles=['pink', 'white', 'pt'], keep=1)
camp.loot(12, 1, 6, 'south').loot(26, 1, 20, 'west', kind='barrel')
camp.stand(18, 1, 19, yaw=200, look='bellowrib')
camp.note(15, 1, 13, 'Tally Sheet', 'In: lift. Out: set down. Hold: nobody speaks.\nWe moved the camp to the count so we would not lose it.',
          'Day 200. Marked the floor so the new ones do not need telling.\nDay 380. Nobody has been told anything in some time.', facing='north')

works = c.build('lung_bellows_works', (25, 25, 25), 'the bellows that fed the crews hoists, pleated like a lung because a pump built from the work was the only pump they trusted',
                stair='cherry_stairs[facing=east]', stairs='cherry_stairs[facing=south]', **PAL)
works.fill(0, 0, 0, 24, 0, 24, ['sponge', 'skin', 'sponge', 'rib'])
works.disc(12, 0, 12, 9.2, 'rib').disc(12, 1, 12, 8.2, 'sponge')
# The pleated body: a fat band then a thin one, all the way up, ringed in bone at every fourth course.
for y in range(2, 18):
    wide = (y // 2) % 2 == 0
    works.tower(12, y, y, 12, 6.4 if wide else 5.0, ['pink', 'pink', 'pt'] if wide else ['skin', 'pink'], inside='air')
    if y % 4 == 0:
        works.disc(12, y, 12, 6.6, 'bone', inner=5.2)
works.disc(12, 1, 12, 5.2, 'skin').disc(12, 18, 12, 6.8, 'rib').disc(12, 19, 12, 4.4, 'rib')
works.fill(11, 20, 11, 13, 23, 13, 'iron').fill(12, 24, 12, 12, 24, 12, 'lit')
for k in range(4):
    ang = math.radians(k * 90 + 45)
    works.line((12, 21, 12), (12 + 9 * math.cos(ang), 3, 12 + 9 * math.sin(ang)), 'copper')
    works.disc(12 + 9 * math.cos(ang), 2, 12 + 9 * math.sin(ang), 1.6, 'copper2', inner=0.8)
works.fill(12, 2, 12, 12, 17, 12, 'iron').disc(12, 5, 12, 2.4, 'rib', inner=1).disc(12, 12, 12, 2.4, 'rib', inner=1)
works.fill(11, 1, 17, 13, 3, 19, 'air')
works.fill(10, 1, 17, 10, 4, 17, 'rib').fill(14, 1, 17, 14, 4, 17, 'rib').fill(10, 4, 17, 14, 4, 17, 'rib')
works.set(12, 3, 16, 'hang').set(10, 1, 14, 'barrel').set(14, 1, 14, 'barrel').set(12, 1, 8, 'lamp')
# The lever: a long beam on a pivot post, a rod down to the top of the bellows and a bag of rock on a chain at the far end to bring it back.
works.fill(21, 1, 12, 21, 11, 12, 'rib').fill(20, 11, 12, 22, 11, 12, 'bone')
works.line((24, 13, 12), (13, 18, 12), 'beam', thick=0)
works.line((24, 13, 11), (13, 18, 11), 'beam').line((24, 13, 13), (13, 18, 13), 'beam')
works.fill(24, 6, 12, 24, 12, 12, 'chain').ball(24, 4, 12, 2.2, ['sponge', 'rib'])
works.fill(13, 17, 12, 13, 17, 12, 'bars')
# A stair up the west side to a landing where the crew stood to read the count off the bellows.
for i in range(7):
    works.set(2 + i, 1 + i, 7, 'stair')
    works.fill(2 + i, 1, 7, 2 + i, i, 7, 'planks') if i else None
works.fill(8, 7, 5, 10, 7, 9, 'planks').fill(8, 8, 5, 8, 8, 9, 'fence').fill(8, 8, 5, 10, 8, 5, 'fence').fill(8, 8, 9, 10, 8, 9, 'fence')
works.set(9, 8, 7, 'lamp')
works.litter(1, 1, 23, 23, 'carpet2', 0.03).decay(0.05, roles=['pink', 'pt'], keep=2)
works.loot(16, 1, 6, 'south').loot(6, 1, 18, 'east', kind='barrel')
works.stand(17, 1, 17, yaw=135, look='bellowrib')
works.note(9, 8, 6, 'Pump Chart', 'One to a handle. One count to all of us. Down on the in. Up on the out.',
           'The count did not come from us. We checked. It was there when we got here and it will be there when we are done, which is the arrangement.', facing='east')

lift = c.build('lung_the_lift', (35, 26, 19), 'the hoist: a load went up on the in-breath and came down on the out, and nobody touched the rope on the hold, so the load is still hanging',
               stair='cherry_stairs[facing=east]', stairw='cherry_stairs[facing=west]', stairs='cherry_stairs[facing=south]', bedf='pink_bed[facing=north,part=foot]',
               bedh='pink_bed[facing=north,part=head]', **PAL)
lift.fill(0, 0, 0, 34, 0, 18, ['sponge', 'sponge', 'skin', 'rib'])
lift.fill(2, 0, 2, 32, 0, 16, ['rib', 'bone', 'sponge'])
# Two rib arches, one at each end, thick at the feet and thin at the top, braced against each other.
for z in (3, 15):
    lift.arc(17, 0, z, 14, 3, 177, 'rib', axis='z', thick=1.3)
    lift.arc(17, 0, z, 12.6, 3, 177, 'bone', axis='z', thick=0.6)
for a in range(15, 166, 15):
    r = math.radians(a)
    lift.line((17 + 14 * math.cos(r), 14 * math.sin(r), 3), (17 + 14 * math.cos(r), 14 * math.sin(r), 15), 'rib')
lift.fill(17, 14, 3, 17, 14, 15, 'beamz').fill(16, 14, 3, 18, 14, 15, 'beamz')
# The trolley on the beam, the chain and the load that came to a stop halfway down.
lift.fill(16, 13, 8, 18, 13, 10, 'iron').fill(17, 6, 9, 17, 12, 9, 'chain').fill(15, 3, 8, 19, 5, 10, 'barrel')
lift.fill(16, 5, 9, 18, 5, 9, 'bars').fill(16, 6, 9, 18, 6, 9, 'iron')
for y in range(1, 3):
    lift.fill(14, y, 6, 20, y, 12, 'barrel') if y == 1 and False else None
# The counterweight on the other chain: a bag of rock hung from the left arch.
lift.fill(5, 4, 9, 5, 12, 9, 'chain').ball(5, 2, 9, 2.4, ['sponge', 'rib', 'sponge'])
lift.line((17, 14, 9), (5, 12, 9), 'chainx')
# The bunkhouse under the right foot: low, flat roofed, two cots and a chair where the one who counted sat.
lift.walls(25, 1, 5, 31, 4, 13, ['planks', 'planks', 'pt'])
lift.fill(25, 5, 5, 31, 5, 13, 'beam').fill(26, 5, 6, 30, 5, 12, 'slab')
lift.fill(25, 1, 9, 25, 3, 9, 'air').fill(24, 1, 8, 24, 1, 10, 'rib')
lift.fill(27, 1, 6, 27, 1, 8, 'slab').fill(29, 1, 6, 29, 1, 8, 'slab').fill(27, 2, 6, 27, 2, 8, 'carpet').fill(29, 2, 6, 29, 2, 8, 'carpet')
lift.set(28, 1, 12, 'stairw').set(27, 1, 12, 'barrel').set(30, 1, 12, 'barrel').set(28, 3, 9, 'hang').set(27, 3, 13, 'pane').set(29, 3, 13, 'pane').set(31, 3, 9, 'pane')
lift.set(25, 4, 5, 'rib').set(25, 4, 13, 'rib').set(31, 4, 5, 'rib').set(31, 4, 13, 'rib')
# A stair and a platform on the left foot where the rope hand stood.
for i in range(6):
    lift.set(3 + i, 1 + i, 10, 'stair')
    lift.fill(3 + i, 1, 10, 3 + i, i, 10, 'planks') if i else None
lift.fill(8, 6, 8, 11, 6, 12, 'planks').fill(8, 7, 8, 8, 7, 12, 'fence').fill(8, 7, 8, 11, 7, 8, 'fence').fill(8, 7, 12, 11, 7, 12, 'fence')
lift.set(10, 7, 10, 'lamp')
lift.litter(2, 2, 32, 16, 'carpet2', 0.03).decay(0.05, roles=['planks', 'pt'], keep=2)
lift.loot(26, 1, 12, 'west').loot(12, 1, 3, 'south', kind='barrel')
lift.stand(18, 1, 5, yaw=180, look='bellowrib')
lift.note(10, 7, 9, 'Lift Rota', 'Hoist on the in. Lower on the out. On the hold, hands off the rope.\nThe load is the last thing we hoisted. It is hanging at the height we let go of it.',
          'It does not swing. We looked into that and it does not swing.', facing='east')

boss = c.build('lung_held_floor', (55, 38, 55), 'the pause: a dome the camp built round the place where the world stops breathing for two seconds, to see what it would do with more room',
               **PAL)
boss.fill(0, 0, 0, 54, 0, 54, ['sponge', 'skin', 'rib'])
for x in range(55):
    for z in range(55):
        d = math.hypot(x - 27, z - 27)
        if d <= 25:
            sector = int(((math.atan2(z - 27, x - 27) + math.pi) / (math.pi / 12)))
            boss.set(x, 0, z, 'pc' if sector % 2 == 0 else 'wc')
boss.disc(27, 0, 27, 6.4, 'rib').disc(27, 0, 27, 4.4, 'skin').disc(27, 0, 27, 2.2, 'rib')
boss.disc(27, 0, 27, 25.6, 'rib', inner=24.4)
# The shell: a dome of skin and sponge, with ribs inside it in hoops and windows of pink glass where the light comes in.
boss.ball(27, 0, 27, 26.5, ['skin', 'skin', 'sponge', 'pt'], hollow=1.4, squash=1.05)
for dz in (-18, -9, 0, 9, 18):
    r = math.sqrt(25.4 ** 2 - dz ** 2)
    boss.arc(27, 0, 27 + dz, r, 4, 176, 'rib', axis='z', thick=1.0)
for az in range(0, 360, 40):
    for el in (35, 62):
        r = math.radians(el)
        px, py, pz = 27 + 25.6 * math.cos(r) * math.cos(math.radians(az)), 25.6 * math.sin(r) * 1.05, 27 + 25.6 * math.cos(r) * math.sin(math.radians(az))
        boss.ball(px, py, pz, 2.0, 'glass')
# Arteries from the roof to the floor and marrow glowing where they meet it.
for az in range(20, 360, 45):
    r = math.radians(az)
    boss.line((27 + 22 * math.cos(r), 0, 27 + 22 * math.sin(r)), (27 + 8 * math.cos(r), 24, 27 + 8 * math.sin(r)), 'vein')
    boss.set(27 + 22 * math.cos(r), 1, 27 + 22 * math.sin(r), 'glow')
for az in range(10, 360, 30):
    r = math.radians(az)
    boss.set(27 + 18 * math.cos(r), 0, 27 + 18 * math.sin(r), 'glow')
    boss.ball(27 + 21 * math.cos(r), 1.5, 27 + 21 * math.sin(r), 1.4, 'glass')
# The throat: the way in and the way down, ringed like a windpipe and lit.
boss.fill(24, 1, 49, 30, 7, 54, 'rib').fill(25, 1, 49, 29, 5, 54, 'air').fill(26, 6, 49, 28, 6, 54, 'air')
for z in range(50, 55, 2):
    boss.fill(24, 1, z, 24, 7, z, 'bone').fill(30, 1, z, 30, 7, z, 'bone')
boss.fill(26, 1, 46, 28, 1, 48, 'rib').fill(25, 1, 48, 29, 1, 48, 'skin').set(27, 5, 50, 'hang').set(25, 1, 51, 'glow').set(29, 1, 51, 'glow')
boss.litter(3, 3, 51, 51, 'carpet2', 0.02)
boss.loot(27, 1, 41, 'north').loot(14, 1, 36, 'east')
boss.stand(38, 1, 18, yaw=225, look='bellowrib')
boss.note(27, 1, 38, 'Last Count', 'We made the room so the world would have somewhere to put the breath it was holding. It filled the room. It is still holding.',
          'Do not run in here. It checks.', facing='north')
boss.lair((27, 1, 27), (27, 1, 51))
