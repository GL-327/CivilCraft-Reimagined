"""Copy 27, Hanging Sea: the ocean is the sky. Deep blue from above, the amber of a lure on a stalk, bone for teeth and tarred timber for the boats that went up."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('27')
c.world(sky=0x1B4C84, fog=0x1D5A92, fog_start=10, fog_end=240, sun_at=8, daylight=0.78, stars=0.0, sunlight=0x78C4FF, block_light=0xFFD08A, light=0x16283E,
        music='minecraft:music.game', mood='minecraft:ambient.underwater.loop.additions.rare', particle='underwater', chance=0.006)
c.biome('silt_shelf', grass=0x7C8CA0, water=0x2A6CA8, sky=0x1B4C84, fog=0x1D5A92, particle='underwater', chance=0.008, temp=0.5)
c.biome('lure_garden', grass=0x2E9CA8, foliage=0x2E9CA8, water=0x2FA0B8, sky=0x1A5C8E, fog=0x1C6A9A, fog_end=170, particle='glow', chance=0.006, temp=0.7)
c.biome('wrack_spurs', grass=0x5A6C88, water=0x1E4C88, sky=0x163F70, fog=0x184C80, fog_end=300, particle='underwater', chance=0.004, temp=0.3)
c.biome('trawl_flats', grass=0x8A8470, water=0x3A6A98, sky=0x1F5588, fog=0x226294, particle='white_ash', chance=0.003, temp=0.4)

c.ground('tide_silt', 'sand', 0x8C98A6, accent=0xB8C2CC)
c.ground('wrack_stone', 'strata', 0x3E4C62, accent=0x2A3648, second=0x5C6E88)
c.ground('glim_coral', 'bubbles', 0x2E8C9C, accent=0xFFC060, second=0x1C5C70)
c.ground('hull_timber', 'planks', 0x5A4632, accent=0x3A2C1E, second=0x7A6248)
c.ore('skybrine', 0x4FC8DC, 'flake', 'flakes', 'drop', host='wrack_stone')
c.ore('lurelight', 0xFFC060, 'bead', 'beads', 'star', host='tide_silt')
c.ore('drownstone', 0x5A6C8C, 'clump', 'block', 'cube', host='wrack_stone')
c.ore('upfall', 0xF4FAFF, 'vein', 'curl', 'disc', host='tide_silt')
c.icon('angler_lure', 0xFFC060, ['.......kk.......', '......k..k......', '.......k.k......', '........kk......', '........k.......', '.......111......', '.....1122211....',
                                 '....112333211...', '...11233444321..', '...12334555431..', '...12334555431..', '...11233444321..', '....112333211...', '.....1122211....',
                                 '......11111.....', '.......kkk......'], k=0x2A3448)
c.food('kipper', 'skewer', 0xC88A48, a=0xE8B070, b=0x8A5A30, c=0x6A4A30)
c.food('lure_jelly', 'jar', 0xFFC060, a=0xFFE8A0, b=0xE08A28, c=0x5A3A20)

scalem = c.mat('c27_scale', 'satin', 0x24407A)
deepm = c.mat('c27_deep', 'enamel', 0x0E2048)
finm = c.mat('c27_fin', 'crystal', 0x52B4C8)
bonem = c.mat('c27_bone', 'clay', 0xE8E2CC)
ropem = c.mat('c27_rope', 'wrapped', 0xB59A6A)
ironm = c.mat('c27_iron', 'metal', 0x4A5566)
brassm = c.mat('c27_brass', 'metal', 0xC8A058)
leadm = c.mat('c27_lead', 'metal', 0x6A7080)
redm = c.mat('c27_red', 'enamel', 0xC03A30)
corkm = c.mat('c27_cork', 'clay', 0xB08850)
lurem = c.mat('c27_lure', 'energy', 0xFFC040)
glowm = c.mat('c27_lit', 'energy', 0x8FE8F4)


@model('gaff_cutlass', grip=(8, 1), motion='greatsword')
def gaff_cutlass(m):
    """A short heavy cutlass whose point has been turned back into a gaff hook, with a basket guard and a lamp bead in the pommel."""
    haft(m, -6, 4, 1.8, ropem, brassm, [(-5, -3), (0, 2)])
    m.box(7, -8.4, 7, 9, -6.4, 9, lurem, glow=True)
    m.arc(8, 4.5, 3.6, 180, 360, 1.0, 1.6, brassm)
    m.box(4.6, 4.4, 7, 11.4, 5.6, 9, brassm)
    m.blade(5.6, 25, 3.4, 2.0, 1.4, 'steel', steps=7, lean=1.8, edge=bonem)
    m.arc(11.6, 26.4, 3.4, 150, -70, 1.3, 1.5, 'steel')
    m.box(9.2, 27.4, 7.4, 10.2, 28.4, 8.6, lurem, glow=True)


@model('tether_harpoon', grip=(8, 5), motion='polearm')
def tether_harpoon(m):
    """A long shaft with a barbed head, rope coiled round the middle and the end of the line trailing from the butt."""
    m.box(7.2, -8, 7.2, 8.8, 21, 8.8, 'wood_spruce')
    for y in (0, 1.6, 3.2, 4.8, 6.4, 8.0):
        m.box(6.6, y, 6.6, 9.4, y + 1.1, 9.4, ropem)
    m.box(6.8, 19.4, 6.8, 9.2, 21.6, 9.2, ironm)
    m.spike(8, 21.6, 8, 31, 2.4, ironm, depth=1.4, steps=6)
    m.spike(6.6, 27, 4.4, 24, 1.8, ironm, depth=1.2, steps=3)
    m.spike(9.4, 27, 11.6, 24, 1.8, ironm, depth=1.2, steps=3)
    m.box(7.5, 17.6, 7.5, 8.5, 18.8, 8.5, lurem, glow=True)
    m.path([(8, -8), (10.5, -10), (9.6, -12.6), (12, -15)], 0.8, 0.8, ropem)


@model('plumb_mace', grip=(8, 0), motion='hammer')
def plumb_mace(m):
    """A haft with a lead plumb bob set point down: wide and flat on top, narrowing to the point, with a brass eye for the line."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', brassm, [(-7, -5), (8, 10)], cap=brassm)
    m.cone(8, 14, 16, 1.0, 2.6, leadm, steps=2)
    m.cone(8, 16, 26, 2.6, 5.6, leadm, steps=6, facets=10)
    m.box(2.6, 26, 2.6, 13.4, 27.4, 13.4, leadm)
    m.ring(8, 29.2, 1.8, 0.7, 1.2, brassm)
    m.box(7.5, 27.4, 7.5, 8.5, 28.6, 8.5, brassm)
    m.box(7.5, 20, 2.1, 8.5, 22, 3, lurem, glow=True)


@model('chum_lantern', grip=(8, 2), motion='staff')
def chum_lantern(m):
    """A boat hook with a ship's lantern hung from the curl, the cage open at the bottom so the bait can get out."""
    haft(m, -10, 22, 1.5, 'wood_dark_oak', ironm, [(-9, -7), (6, 7)])
    m.arc(11, 24, 3.4, 180, 40, 1.2, 1.4, ironm)
    m.box(12.6, 17.2, 7.2, 13.4, 22.4, 8.8, ironm)
    m.box(10.4, 11, 6.4, 15.6, 17, 9.6, ironm)
    m.box(11, 11.8, 7, 15, 16.2, 9, glowm, glow=True)
    m.box(11.8, 12.6, 7.8, 14.2, 15.2, 8.2, lurem, glow=True)
    m.box(10.2, 10.4, 6.2, 15.8, 11.2, 9.8, ironm)
    m.box(12.4, 6.6, 7.4, 13.6, 10.4, 8.6, finm)


bow('lure_bow', scalem, ironm, ropem, accent=bonem, glow=lurem, length=36, style='recurve', string='white_wool')

pickaxe('float_pick', ironm, 'wood_dark_oak', corkm, accent=bonem, length=22, style='mattock')
toolaxe('fillet_axe', 'steel', 'wood_spruce', ropem, accent=bonem, length=21, style='broad')
shovel('silt_spade', scalem, 'wood_dark_oak', ironm, length=24, style='square')
hoe('weed_hook', ironm, 'wood_spruce', ropem, length=24, style='sickle')
fishing_rod('long_line', 'wood_bamboo', ropem, brassm, glow=lurem, length=36, style='reel')


@model('cork_float', kind='block')
def cork_float(m):
    m.cone(8, 1, 4.5, 3.2, 4.8, redm, steps=3)
    m.cone(8, 4.5, 8, 4.8, 3.0, 'enamel_white', steps=3)
    m.cone(8, 8, 10.6, 3.0, 1.2, redm, steps=2)
    m.box(7.2, 10.6, 7.2, 8.8, 12, 8.8, brassm)
    m.path([(8, 12), (10, 13.4), (9, 15)], 0.5, 0.5, ropem)


@model('lead_weight', kind='block')
def lead_weight(m):
    m.cone(8, 1, 3, 4.6, 4.6, leadm, steps=1)
    m.cone(8, 3, 9, 4.6, 2.4, leadm, steps=4)
    m.box(7.2, 9, 7.2, 8.8, 11, 8.8, brassm)
    m.ring(8, 12.4, 1.6, 0.5, 0.8, ropem)
    m.box(5.6, 4, 4.2, 7.2, 5.2, 4.6, 'steel')


@model('swim_bladder', kind='block')
def swim_bladder(m):
    m.cone(8, 2, 6, 3.4, 5.6, 'enamel_light_blue', steps=3, facets=10)
    m.cone(8, 6, 11, 5.6, 2.6, 'enamel_light_blue', steps=4, facets=10)
    m.cone(8, 11, 13, 2.6, 1.0, ropem, steps=2)
    m.box(7.6, 4, 3.6, 8.4, 9, 4.2, finm)
    m.box(7.5, 13, 7.5, 8.5, 14, 8.5, brassm)


@model('lanternfish_helmet', kind='worn', gui=ICON_VIEW)
def lanternfish_helmet(m):
    """A fish skull over the head: scaled dome, big amber eyes, a jaw shoved out in front with teeth up and down and, off the brow, a
    stalk that goes up, over and down in front of the face with a lamp hanging on the end."""
    m.box(0.8, 3.2, 0.8, 15.2, 12.4, 15.2, scalem)
    m.box(2.0, 12.4, 3.0, 14.0, 13.6, 14.0, deepm)
    m.box(4.0, 13.6, 5.0, 12.0, 14.4, 13.0, scalem)
    m.box(0.4, 7.0, 0.8, 2.8, 10.6, 4.4, lurem, glow=True)
    m.box(13.2, 7.0, 0.8, 15.6, 10.6, 4.4, lurem, glow=True)
    m.box(0.6, 7.8, 0.4, 1.8, 9.8, 1.2, deepm)
    m.box(14.2, 7.8, 0.4, 15.4, 9.8, 1.2, deepm)
    m.box(1.0, 2.2, -2.6, 15.0, 4.6, 2.4, deepm)
    m.box(1.4, 4.6, -2.2, 14.6, 5.4, 0.6, bonem)
    for x in (2.6, 5.2, 8.0, 10.8, 13.4):
        m.box(x - 0.5, 4.4, -2.4, x + 0.5, 6.6, -1.6, bonem)
    for x in (3.8, 6.6, 9.4, 12.2):
        m.box(x - 0.45, 1.0, -2.4, x + 0.45, 3.0, -1.7, bonem)
    m.box(-1.6, 5.2, 7.0, 0.8, 9.4, 12.0, finm)
    m.box(15.2, 5.2, 7.0, 17.6, 9.4, 12.0, finm)
    m.beam((8, 13.6, 10.5), (8, 21.5, 9.5), 1.5, 1.5, deepm, plane='yz')
    m.beam((8, 21.5, 9.5), (8, 26.5, 4.5), 1.2, 1.2, deepm, plane='yz')
    m.beam((8, 26.5, 4.5), (8, 26.0, -2.5), 1.0, 1.0, deepm, plane='yz')
    m.beam((8, 26.0, -2.5), (8, 22.5, -7.0), 0.8, 0.8, deepm, plane='yz')
    m.box(7.5, 18.8, -7.4, 8.5, 22.2, -6.6, ropem)
    m.box(6.2, 15.4, -9.0, 9.8, 18.8, -5.4, lurem, glow=True)
    m.box(6.9, 16.1, -8.3, 9.1, 18.1, -6.1, 'sea_lantern', glow=True)


@model('lanternfish_chestplate', kind='worn', gui=ICON_VIEW)
def lanternfish_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, scalem)
    m.box(5.6, 2.8, 5.0, 10.4, 12.6, 5.6, bonem)
    for y in (4.4, 6.6, 8.8, 11.0):
        m.box(5.6, y, 4.8, 10.4, y + 0.5, 5.3, deepm)
    for x, y in ((4.4, 5), (11.0, 5), (4.4, 9.4), (11.0, 9.4)):
        m.box(x, y, 4.6, x + 0.6, y + 1.2, 5.4, lurem, glow=True)
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        m.box(x0, 9.4, 4.6, x1, 13.6, 11.4, scalem)
        m.box(x0 - 0.4, 9.0, 4.4, x1 + 0.4, 10.0, 11.6, finm)
    m.crystal(8, 12.8, 20, 0.9, finm, zc=10.4, tip=0.2, lean=0, facets=4)
    m.crystal(5.6, 12.8, 17, 0.7, finm, zc=10.2, tip=0.2, lean=-0.4, facets=4)
    m.crystal(10.4, 12.8, 17, 0.7, finm, zc=10.2, tip=0.2, lean=0.4, facets=4)


icons('lanternfish', pieces=('leggings', 'boots'), main=scalem, trim=finm, dark=deepm, accent=bonem, lit=lurem, legs='full', boots='tall')


@armor('lanternfish')
def lanternfish(s):
    """Navy scales with a pale belly plate and gill slits, a fish skull with the jaw out front and a lit lure on a stalk over the brow, and
    for the back a pair of long trailing fins that run out into streamers of different lengths, each tipped with a light."""
    s.ramp('scale', ['5C86C4', '3C64A4', '24407A', '10244E'], 'SsdD')
    s.ramp('belly', ['F6F2DC', 'D2CDB2', '9E9C84'], 'PpQ')
    s.ramp('fin', ['A6EEF4', '5CC0D4', '2E88A6', '1A5270'], 'FfgG')
    s.ramp('lure', ['FFF4B4', 'FFC448', 'E07818'], 'LlM')
    s.dot('W', 0xF4F0E0)
    s.dot('K', 0x08101E)

    h = s.head
    h.shade('scale')
    h.map('f', ['SSsSSsSS', 'SsSSSsSS', 'SLKSSLKS', 'sLLsSLLs', 'SsSsSsSs', 'KKKKKKKK', 'WKWKKWKW', 'sdDsSdDs'])
    h.map('r', ['SSsSSsSS', 'SsSSSsSS', 'SsLLSsSs', 'sSLKsSsS', 'SsSsSsSs', 'KKKssSsS', 'WKWsSsDs', 'sdDsSdDs'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['SSsSSsSS', 'SsSSSsSS', 'sSsSSsSs', 'SsSsSsSS', 'sSsSsSsS', 'SsSsSsSs', 'sdsdsdsd', 'DdDdDdDd'])
    h.map('t', ['DdDdDdDd', 'DSsSsSsD', 'DsSLLSsD', 'DSsLLsSD', 'DsSsSsSD', 'DSsSsSsD', 'DsSsSsSD', 'DdDdDdDd'])
    s.hat.map('f', ['........', '........', '........', '........', '........', '........', '........', '........'])
    s.hat.map('r', ['..F.....', '.Ff.....', 'FfgG....', '........', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['..FF.FF.', '.FfgFfgF', 'FfgGGfgG', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['........', '...LL...', '...LL...', '...Ff...', '...Ff...', '...Ff...', '...FF...', '........'])

    b = s.body
    b.shade('scale')
    b.map('f', ['dDdDDdDd'] + ['SsPpPpSs', 'SKPPppKs', 'sSPpQpSS', 'SKPPppKs', 'sLPpQpLs', 'SsPpQpSs', 'sSPpQpSS', 'SsPpppSs', 'sLPpQpLs', 'SsPpQpSs'] + ['DdDDdDdD'])
    b.map('b', ['dDdDDdDd', 'FfSsSsSf', 'FgSsSsSf', 'FfsSSsSf', 'FgSsSsSf', 'FfSsSsSf', 'FgsSSsSf', 'FfSsSsSf', 'FgSsSsSf', 'sSsSSsSs', 'SsSsSsSs', 'dDdDDdDd'])
    for face in 'rl':
        b.map(face, ['dDdD', 'SsSs', 'KSsS', 'KSsS', 'KSsS', 'SsSs', 'SsSs', 'sSsS', 'SsSs', 'SsSs', 'SsSs', 'dDdD'])
    b.map('t', ['dDdDDdDd', 'DSsFfSsD', 'DSsFfSsD', 'dDdDDdDd'])
    a = s.arm
    a.shade('scale')
    for face in 'frbl':
        a.map(face, ['dDDd', 'SsSs', 'SsSs', 'SFfs', 'SgFs', 'SFfs', 'SgFs', 'SFfs', 'SgFs', 'sSsS', 'dDdD', 'DDDD'])
    a.map('t', ['FfgF', 'FDDg', 'FDDg', 'FggF'])
    w = s.waist
    w.shade('scale')
    for face in 'fb':
        w.map(face, ['dDdDDdDd', 'SsSsSsSs', 'SLsSSsLS', 'SsSsSsSs', 'sSsSSsSs', 'DdDdDdDd'], y=6)
    w.map('r', ['dDdD', 'SsSs', 'SLsS', 'SsSs', 'sSsS', 'DdDd'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('scale')
    for face in 'frbl':
        g.map(face, ['dDDd'] + ['SsSs', 'SFfs', 'SgFs', 'SFfs', 'SgFs', 'SFfs', 'sgFs', 'sFfs', 'SgFs', 'sSsS'] + ['FfgF'])
    g.map('f', ['dDDd'] + ['SsSs', 'SsPs', 'SsPs', 'SsPs', 'SsPs', 'SsPs', 'sSPs', 'SsPs', 'SsPs', 'sSsS'] + ['FfgF'])
    f = s.foot
    f.shade('scale')
    for face in 'frbl':
        f.map(face, ['dDDd', 'SsSs', 'SgFs', 'SFfs', 'FfgF', 'GGGG'], y=6)
    f.map('f', ['dDDd', 'SLLs', 'SsSs', 'SssS', 'FfgF', 'GGGG'], y=6)
    f.map('u', ['GGGG', 'GffG', 'GffG', 'GGGG'])

    # The trailing fins: ten rays of different lengths, thin and wavering, each ending in a small lamp.
    lens = [11, 15, 19, 16, 12, 14, 18, 20, 17, 13]
    copykit.armor_tool.WING_SHAPES['trailing'] = [''.join('#' if y < lens[x] else '.' for x in range(10)) for y in range(20)]
    wings(s, 'fin', 'trailing', lining='scale', edge='fin')
    k = s.wing
    for x, ln in enumerate(lens):
        for y in range(ln):
            if y < 2:
                ch = 'G'
            elif y == ln - 1:
                ch = 'L'
            elif y == ln - 2:
                ch = 'l'
            elif x % 2 == 0:
                ch = 'F' if y < ln // 2 else 'f'
            else:
                ch = 'g' if y < ln // 2 else 'G'
            k.put('b', x, y, ch)
            k.put('f', 9 - x, y, 'S' if y < 3 else 's' if x % 2 == 0 else 'd')


# Who is still out there.

@humanoid('hangingsea_drifter')
def drifter(s):
    """A sailor who was tied to a cork float and let go of the ground with it: a yellow oilskin gone green, ropes at the wrists and a float on a line over his head."""
    s.ramp('coat', ['B8A850', '8C8238', '645E28', '3C3818'], 'CcdD')
    s.ramp('skin', ['9CB0B8', '7690A0', '506878'], 'Hhj')
    s.ramp('rope', ['D2B880', 'B59A6A', '8A724A'], 'RrX')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 1, 'R').rect('f', 3, 2, 4, 11, 'd').rect('f', 0, 6, 8, 6, 'R')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'cCcC', 'CcCc', 'cCcC', 'CcCc', 'cCcC', 'CcCc', 'RrRr', 'RrRr', 'HHHH', 'HhHh', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    s.head.rect('f', 0, 0, 8, 1, 'd')
    k = s.kit
    k.at(0, 8.4, 0, 0.5, 8.0, 0.5, 'B59A6A')
    k.at(0, 13.2, 0, 3.6, 2.8, 3.6, 'C03A30')
    k.at(0, 13.2, 0, 3.8, 0.8, 3.8, 'F0F0F0')
    k.at(-5.1, -5.8, 0, 0.4, 5.0, 0.4, 'B59A6A')
    k.at(5.1, -5.8, 0, 0.4, 5.0, 0.4, 'B59A6A')
    k.at(0, 3.6, -3.6, 8.6, 1.2, 1.6, '645E28')


@humanoid('hangingsea_glimmer')
def glimmer(s):
    """A thin pale thing in the shape of a person with a lamp on a stalk growing out of its forehead and a wet fin along each arm."""
    s.ramp('skin', ['C8DCE8', '9CBCCC', '6C92A8', '42667C'], 'HhjJ')
    s.ramp('fin', ['A6EEF4', '5CC0D4', '2E88A6'], 'Fgf')
    s.cover('skin')
    for part in (s.body, s.arm, s.leg):
        part.shade('skin')
    s.body.vline('f', 4, 2, 10, 'J').rect('f', 1, 3, 2, 3, 'j').rect('f', 5, 3, 6, 3, 'j').rect('f', 1, 5, 2, 5, 'j').rect('f', 5, 5, 6, 5, 'j')
    for face in 'frbl':
        s.arm.map(face, ['HhjJ', 'FHhj', 'FHhj', 'FgHj', 'FHhj', 'FgHj', 'FHhj', 'FgHj', 'FHhj', 'HhjJ', 'HhjJ', 'jjJJ'])
    s.leg.shade('skin', tone=1)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'J').rect('f', 5, 3, 7, 4, 'J').hline('f', 6, 2, 6, 'J')
    k = s.kit
    k.at(0, 6.0, 0.4, 0.6, 4.4, 0.6, '6C92A8')
    k.at(0, 8.4, 2.8, 0.6, 0.6, 5.6, '6C92A8')
    k.at(0, 7.0, 5.4, 0.4, 2.0, 0.4, '6C92A8')
    k.at(0, 4.6, 5.4, 3.2, 3.2, 3.2, 'FFC448')
    k.at(0, 4.6, 5.4, 1.8, 1.8, 1.8, 'FFF4B4')


@humanoid('hangingsea_hookjaw')
def hookjaw(s):
    """A big man in black oilskin whose lower jaw has come forward like a pike's, full of teeth, with an iron hook where the right hand was."""
    s.ramp('coat', ['4A5870', '34425A', '222E44', '121A2C'], 'CcdD')
    s.ramp('skin', ['A8B4B8', '7E8E98', '566672'], 'Hhj')
    s.ramp('iron', ['A8B2C0', '6C7684', '3E4654'], 'IiN')
    s.cover('coat')
    s.body.vline('f', 3, 0, 11, 'D').vline('f', 4, 0, 11, 'D').rect('f', 0, 7, 8, 7, 'N').rect('f', 1, 2, 2, 4, 'I')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['CcCc', 'cCcC', 'CcCc', 'cCcC', 'CcCc', 'cCcC', 'CcCc', 'cCcC', 'CcCc', 'iIiI', 'NNNN', 'NNNN'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'N').rect('f', 5, 3, 7, 4, 'N')
    s.head.rect('f', 0, 0, 8, 1, 'd')
    k = s.kit
    k.at(0, -2.4, 3.6, 7.4, 2.0, 4.4, '566672')
    for x in (-2.8, -1.0, 1.0, 2.8):
        k.at(x, -0.9, 5.6, 0.8, 1.6, 0.7, 'F4F0E0')
    for x in (-1.9, 0.0, 1.9):
        k.at(x, -3.6, 5.6, 0.7, 1.2, 0.7, 'F4F0E0')
    k.at(-3.4, -4.6, 4.6, 0.6, 3.6, 0.6, 'A8B2C0')
    k.at(-2.4, -6.2, 4.6, 2.0, 0.6, 0.6, 'A8B2C0')
    k.at(-1.5, -5.4, 4.6, 0.6, 1.6, 0.6, 'A8B2C0')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(silt='cc:tide_silt', wrack='cc:wrack_stone', coral='cc:glim_coral', hull='cc:hull_timber', planks='dark_oak_planks', plank2='spruce_planks', slab='dark_oak_slab[type=bottom]',
           slabt='dark_oak_slab[type=top]', logx='stripped_dark_oak_log[axis=x]', logz='stripped_dark_oak_log[axis=z]', logy='stripped_dark_oak_log[axis=y]', spruce='stripped_spruce_log[axis=y]',
           bars='iron_bars', chain='iron_chain[axis=y]', chainx='iron_chain[axis=x]', lamp='lantern', hang='lantern[hanging=true]', lantern='sea_lantern', ochre='ochre_froglight',
           green='verdant_froglight', prism='dark_prismarine', bricks='prismarine_bricks', pane='glass_pane', glass='light_blue_stained_glass', steel='polished_deepslate', iron='iron_block',
           bone='bone_block', wool='white_wool', wool2='light_gray_wool', carpet='blue_carpet', carpet2='white_carpet', barrel='barrel[facing=up]', red='red_concrete', white='white_concrete',
           shelf='chiseled_bookshelf[facing=south]', shelfw='chiseled_bookshelf[facing=east]', books='bookshelf', chair='dark_oak_stairs[facing=east]', chairw='dark_oak_stairs[facing=west]',
           stairn='dark_oak_stairs[facing=north]', stairs='dark_oak_stairs[facing=south]', door='spruce_door[facing=south,half=lower,hinge=left]', door2='spruce_door[facing=south,half=upper,hinge=left]',
           trap='spruce_trapdoor[facing=south,half=top,open=true]', net='cobweb', rodrest='lightning_rod[facing=up]', bell='bell[attachment=ceiling,facing=north]', sand='gravel', kelp='dried_kelp_block',
           table='dark_oak_pressure_plate', fence='dark_oak_fence', rail='dark_oak_fence_gate[facing=north]', end='end_rod[facing=up]', crate='barrel[facing=north]', hook='tripwire_hook[facing=south]',
           lectern='lectern[facing=north]', bed='blue_bed[facing=east,part=foot]', bed2='blue_bed[facing=east,part=head]', ice='blue_ice', black='black_concrete')

# The Fallen Hull: a ship that came down keel first and lies on its side of the bed, ribs showing, with the crew's quarters under the deck.
hull = c.build('hangingsea_fallen_hull', (39, 24, 23), 'a ship that went up with its crew and came down in the bed without them: the mast went through the deck on the way, the cargo is where the ceiling was, and the log says nobody minded the weather',
               **PAL)
hull.fill(0, 0, 0, 38, 0, 22, ['silt', 'silt', 'wrack', 'sand'])
LEN, MID = 35, 19.0
shell = {}
for x in range(2, 2 + LEN):
    t = abs(x - 19.5) / 17.5
    prof = math.sqrt(max(0.0, 1 - t ** 2.2))
    wid = 6.2 * prof
    dep = 10.0 * prof ** 0.5
    for z in range(11 - 7, 11 + 8):
        o = abs(z - 11)
        if o > wid + 0.4:
            continue
        f = min(1.0, o / wid) if wid > 0.5 else 0.0
        y = 1 + round(dep * f ** 2.4)
        shell[(x, z)] = y
for (x, z), y in shell.items():
    nxt = max([shell.get((x, z + dz), y) for dz in (-1, 1)] + [y])
    top = max(y, nxt - 1) if abs(z - 11) > 0 else y
    hull.fill(x, y, z, x, top, z, ['hull', 'hull', 'planks', 'hull'])
    if (x - 2) % 3 == 0 or z in (4, 18):
        hull.set(x, y, z, 'logx' if z in (4, 18) else 'hull')
# Deck, hold and cabin.
for x in range(4, 2 + LEN - 2):
    t = abs(x - 19.5) / 17.5
    wid = 6.2 * math.sqrt(max(0.0, 1 - t ** 2.2))
    for z in range(5, 18):
        if abs(z - 11) <= wid - 0.5 and shell.get((x, z), 99) < 6:
            hull.set(x, 6, z, 'plank2' if (x + z) % 5 else 'planks')
hull.fill(26, 7, 6, 34, 11, 16, 'air')
hull.walls(26, 7, 6, 34, 10, 16, ['planks', 'planks', 'plank2', 'hull'])
hull.fill(26, 11, 6, 34, 11, 16, 'slab')
hull.gable(26, 12, 6, 34, 16, 'dark_oak_stairs', ridge='logx', end='planks', axis='x')
for x in (28, 31):
    hull.fill(x, 8, 6, x + 1, 9, 6, 'pane').fill(x, 8, 16, x + 1, 9, 16, 'pane')
hull.fill(26, 7, 10, 26, 9, 12, 'air').fill(25, 7, 10, 25, 7, 12, 'planks')
hull.fill(10, 7, 7, 10, 22, 7, 'logy').fill(9, 7, 7, 9, 7, 7, 'hull')
hull.fill(11, 18, 7, 11, 18, 15, 'logz')
for z in range(8, 16):
    hull.set(12, 16 + (z % 2), z, 'wool' if z % 3 else 'wool2')
    hull.set(12, 15 - abs(z - 11) // 2, z, 'wool')
hull.set(10, 23, 7, 'lamp')
hull.line((3, 8, 11), (0, 12, 11), 'logx').set(0, 13, 11, 'ochre').set(1, 11, 11, 'chain')
# Below: the hold, with the cargo that rose to the ceiling.
hull.fill(6, 2, 8, 24, 5, 14, 'air')
for x in range(6, 24, 3):
    hull.fill(x, 2, 8, x, 4, 8, 'logy').fill(x, 2, 14, x, 4, 14, 'logy').fill(x, 4, 8, x, 4, 14, 'logz')
for x, z in ((8, 10), (8, 12), (11, 9), (14, 12), (14, 10), (17, 13), (20, 9), (21, 12)):
    hull.set(x, 6, z, 'barrel')
    hull.set(x, 2, z, 'crate') if x % 2 else None
hull.fill(16, 6, 6, 20, 7, 6, 'wool2')
hull.set(7, 2, 11, 'coral').set(8, 2, 11, 'coral')
# Crew quarters in the stern cabin.
hull.set(28, 7, 7, 'bed').set(29, 7, 7, 'bed2').set(28, 7, 15, 'bed').set(29, 7, 15, 'bed2')
hull.fill(32, 7, 8, 33, 7, 8, 'table').fill(32, 7, 14, 33, 7, 14, 'table')
hull.set(33, 7, 11, 'shelf').set(33, 8, 11, 'shelf').set(30, 7, 11, 'chair').set(31, 7, 11, 'table')
hull.set(30, 10, 11, 'hang').set(32, 10, 9, 'hang').set(27, 7, 14, 'lamp')
hull.set(2, 3, 11, 'ochre').set(3, 3, 11, 'ochre')
hull.fill(2, 2, 10, 2, 5, 12, 'air')
hull.litter(6, 6, 33, 16, 'carpet', 0.06, y=7, seed=3).decay(0.1, roles=['hull', 'planks', 'plank2', 'logx'], keep=3)
hull.loot(32, 7, 13, 'west').loot(8, 2, 9, 'east', kind='barrel')
hull.stand(33, 7, 9, yaw=180, look='lanternfish')
hull.note(31, 8, 11, 'Log, last page', 'Day 1. We had been told the sea was above us. We took it as a figure of speech and then we took the ship up to see.',
          'Day 4. The keel touches it. It is like pushing a spoon into a pond from underneath. The captain says one more day. The captain has said that for a while.',
          facing='west')

# The Launch Quay: a ring of stone round a rain shaft, with a half built hull on a cradle and a crane over it.
quay = c.build('hangingsea_launch_quay', (37, 30, 37), 'where the boats were put into the rain: a cradle in the mouth of a shaft, a crane, a rope store and a board that lists the sailings and has no column for coming back',
               **PAL)
quay.fill(0, 0, 0, 36, 0, 36, ['silt', 'silt', 'wrack', 'sand'])
quay.disc(18, 0, 18, 17, ['wrack', 'wrack', 'steel'])
quay.disc(18, 0, 18, 11, ['bricks', 'wrack', 'bricks'])
quay.disc(18, 0, 18, 7, 'silt')
quay.tower(18, 1, 5, 18, 8, 'bricks', inside=None)
for a in range(0, 360, 30):
    cx, cz = 18 + 8 * math.cos(math.radians(a)), 18 + 8 * math.sin(math.radians(a))
    if a % 90:
        quay.set(cx, 6, cz, 'prism')
    else:
        quay.fill(round(cx), 1, round(cz), round(cx), 9, round(cz), 'prism')
        quay.set(round(cx), 10, round(cz), 'lantern')
for a in range(15, 360, 30):
    quay.set(18 + 7.2 * math.cos(math.radians(a)), 1, 18 + 7.2 * math.sin(math.radians(a)), 'coral')
quay.disc(18, 1, 18, 3.4, 'glass')
quay.disc(18, 1, 18, 1.8, 'ice')
# A hull being built, keel and ribs only, set on a cradle of logs across the mouth.
for z in range(11, 26):
    quay.set(18, 7, z, 'logz')
    t = abs(z - 18.5) / 7.5
    if z % 3 == 0 and t < 1:
        w = round(4 * math.sqrt(1 - t ** 2))
        for o in range(-w, w + 1):
            quay.set(18 + o, 7 + round(3 * (abs(o) / max(1, w)) ** 1.5), z, 'planks' if abs(o) == w else 'logx')
for z in (12, 24):
    quay.fill(14, 6, z, 22, 6, z, 'logx')
    quay.fill(14, 1, z, 14, 5, z, 'logy').fill(22, 1, z, 22, 5, z, 'logy')
# The crane: a post, a jib over the shaft and a hook on a chain.
quay.fill(30, 1, 6, 30, 22, 6, 'iron').fill(29, 1, 5, 31, 1, 7, 'steel')
quay.line((30, 21, 6), (18, 21, 14), 'logx', thick=0)
quay.line((30, 22, 6), (18, 22, 14), 'logx')
quay.line((30, 22, 6), (30, 26, 6), 'logy')
quay.line((30, 26, 6), (18, 22, 14), 'chain')
quay.fill(19, 14, 14, 19, 20, 14, 'chain').set(19, 13, 14, 'hook').set(19, 12, 14, 'bars')
# The rope store, with its back to the wind there is not.
quay.walls(3, 1, 22, 11, 5, 33, ['hull', 'planks', 'plank2', 'hull'])
quay.fill(3, 6, 22, 11, 6, 33, 'slab')
quay.gable(3, 6, 22, 11, 33, 'dark_oak_stairs', ridge='logz', end='planks', axis='z')
quay.fill(6, 1, 22, 8, 3, 22, 'air').fill(6, 1, 22, 6, 1, 22, 'door').fill(6, 2, 22, 6, 2, 22, 'door2')
for z in (25, 29):
    quay.fill(3, 3, z, 3, 4, z + 1, 'pane')
for x in (4, 6, 8, 10):
    quay.set(x, 1, 33 - 1, 'barrel').set(x, 2, 32, 'barrel')
    quay.fill(x, 1, 25, x, 1, 25, 'wool2').fill(x, 2, 25, x, 2, 25, 'wool')
quay.fill(4, 1, 28, 10, 1, 28, 'carpet2').set(7, 1, 30, 'table')
quay.set(6, 5, 27, 'hang').set(8, 5, 31, 'hang').set(10, 1, 24, 'lamp')
quay.fill(22, 1, 30, 31, 1, 30, 'logx').fill(22, 4, 30, 31, 4, 30, 'logx').fill(22, 1, 30, 22, 4, 30, 'logy').fill(31, 1, 30, 31, 4, 30, 'logy')
quay.fill(24, 2, 30, 29, 3, 30, 'books')
quay.litter(2, 2, 34, 34, 'wool2', 0.012, y=1, seed=2).decay(0.08, roles=['hull', 'planks', 'plank2'], keep=2)
quay.loot(5, 1, 32, 'south').loot(26, 1, 31, 'south', kind='barrel')
quay.note(27, 4, 29, 'Sailings', 'Marguerite. Up, with eleven. Fair.\nThe Long Patience. Up, with nine. Fair.\nIn Good Time. Up, with thirty. Fair.',
          'There is no column for coming back. We asked. We were told it was not that sort of board.', facing='south')

# The Tackle House: a narrow tall shop on stilts, every lure that ever worked hung from the ceiling on a line of its own length.
shop = c.build('hangingsea_tackle_house', (25, 27, 25), 'the shop that sold line and lures to the people who were going up: the stock is hung from the rafters by weight, heaviest lowest, and it is all on sale, and none of it was ever the right size',
               **PAL)
shop.fill(0, 0, 0, 24, 0, 24, ['silt', 'silt', 'wrack', 'sand'])
for x, z in ((4, 4), (4, 20), (20, 4), (20, 20), (12, 4), (12, 20), (4, 12), (20, 12)):
    shop.fill(x, 1, z, x, 6, z, 'logy')
shop.fill(3, 7, 3, 21, 7, 21, ['planks', 'hull', 'plank2'])
shop.walls(3, 8, 3, 21, 18, 21, ['planks', 'plank2', 'planks', 'hull'])
for y in (8, 13, 18):
    shop.fill(3, y, 3, 21, y, 3, 'logx').fill(3, y, 21, 21, y, 21, 'logx').fill(3, y, 3, 3, y, 21, 'logz').fill(21, y, 3, 21, y, 21, 'logz')
for x in range(5, 21, 4):
    shop.fill(x, 10, 3, x + 1, 11, 3, 'pane').fill(x, 10, 21, x + 1, 11, 21, 'glass').fill(x, 15, 3, x + 1, 16, 3, 'glass').fill(x, 15, 21, x + 1, 16, 21, 'pane')
shop.fill(3, 10, 5, 3, 11, 6, 'pane').fill(21, 10, 18, 21, 11, 19, 'pane').fill(3, 15, 17, 3, 16, 18, 'pane')
shop.fill(4, 19, 4, 20, 19, 20, 'slab')
shop.gable(3, 19, 3, 21, 21, 'dark_oak_stairs', ridge='logx', end='planks', axis='x')
shop.fill(10, 1, 3, 14, 6, 3, 'air')
shop.fill(11, 1, 3, 13, 1, 3, 'planks')
shop.fill(11, 2, 3, 13, 6, 3, 'air')
shop.fill(10, 1, 2, 14, 1, 2, 'planks').fill(9, 1, 1, 15, 1, 1, 'planks')
# Stairs up from the stilts, a trapdoor in the floor.
for k in range(6):
    shop.set(12, 1 + k, 4 + k, 'stairs')
shop.fill(11, 7, 8, 13, 7, 10, 'air')
# Ground floor above the stilts: the counter, scales, shelves of spools and a wall of rods.
shop.fill(5, 8, 5, 19, 8, 5, 'shelf').fill(5, 9, 5, 19, 9, 5, 'books').fill(5, 8, 19, 19, 8, 19, 'shelf')
shop.fill(7, 8, 9, 17, 8, 9, 'slabt').fill(7, 9, 9, 17, 9, 9, 'table')
shop.fill(7, 8, 12, 7, 8, 14, 'barrel').fill(17, 8, 12, 17, 8, 14, 'barrel')
for x in range(5, 20, 2):
    shop.set(x, 11, 4, 'rodrest')
shop.set(12, 8, 7, 'chair').set(10, 8, 15, 'bell').set(14, 8, 15, 'lamp')
shop.fill(5, 8, 17, 9, 8, 17, 'carpet').fill(15, 8, 17, 19, 8, 17, 'carpet2')
# The stock, hung by weight from the rafters of the loft: lines of chain of every length ending in a lit lure.
for i, (x, z) in enumerate([(5, 6), (7, 12), (9, 17), (11, 6), (13, 14), (15, 8), (17, 18), (19, 12), (6, 15), (10, 10), (14, 18), (18, 6), (8, 7), (16, 14), (12, 18), (5, 10)]):
    ln = 3 + (i * 5) % 9
    shop.fill(x, 18 - ln, z, x, 17, z, 'chain')
    shop.set(x, 17 - ln, z, 'ochre' if i % 4 else 'green')
    shop.set(x, 16 - ln, z, 'bars')
shop.fill(4, 12, 4, 20, 12, 4, 'net').fill(4, 12, 20, 20, 12, 20, 'net')
shop.fill(4, 13, 6, 4, 17, 18, 'net')
shop.fill(21, 8, 11, 21, 10, 13, 'air').fill(22, 8, 11, 23, 8, 13, 'planks')
shop.fill(4, 8, 8, 4, 8, 10, 'books')
for x in range(5, 21, 4):
    shop.fill(x, 5, 2, x, 6, 2, 'chain').set(x, 4, 2, 'ochre')
    shop.fill(x, 5, 22, x, 6, 22, 'chain').set(x, 4, 22, 'green' if x % 8 else 'ochre')
shop.line((22, 20, 12), (22, 10, 12), 'chain').arc(24, 9, 12, 2, 180, 330, 'steel', axis='z').set(22, 8, 12, 'bars')
shop.fill(12, 22, 12, 12, 26, 12, 'iron').line((12, 26, 12), (16, 25, 12), 'bars').set(17, 25, 12, 'ochre').set(11, 25, 12, 'bars')
shop.litter(5, 5, 19, 19, 'carpet', 0.03, y=8, seed=4).decay(0.07, roles=['planks', 'plank2', 'pane', 'glass'], keep=7)
shop.loot(18, 8, 18, 'north').loot(6, 8, 12, 'east', kind='barrel')
shop.stand(7, 8, 18, yaw=90, look='lanternfish')
shop.note(12, 9, 9, 'Price List', 'Lure, small, 2. Lure, large, 5. Line, by the length, 1 a length. A very long length, ask.',
          'We stock nothing under forty feet. Customers say they are not going far. Customers are always wrong about that.', facing='south')

# The Angler's Mouth: a bowl of silt ringed with ribs, a cage of giant bone arches, and at the far side the jaw with the way down in it.
boss = c.build('hangingsea_angler_mouth', (59, 40, 59), 'where the lamp hangs lowest: a ring of bone and silt that the Angler keeps clear so it can see what bites, with the way down in the jaws at the south end and the line it fishes on running up out of the middle',
               **PAL)
boss.fill(0, 0, 0, 58, 0, 58, ['silt', 'wrack', 'sand'])
for ring in range(28, 0, -1):
    role = ['silt', 'wrack', 'bricks', 'sand'][(ring // 3) % 4]
    boss.disc(29, 0, 29, ring, role)
boss.disc(29, 0, 29, 7, 'prism').disc(29, 0, 29, 5.6, 'steel').disc(29, 0, 29, 3, 'coral')
boss.disc(29, 0, 29, 27.6, 'bone', inner=27.6)
for a in range(0, 360, 24):
    boss.line((29 + 8 * math.cos(math.radians(a)), 0, 29 + 8 * math.sin(math.radians(a))), (29 + 26 * math.cos(math.radians(a)), 0, 29 + 26 * math.sin(math.radians(a))), 'wrack')
# The ribs: arches of bone standing round the edge of the floor, leaning in.
for a in range(0, 360, 30):
    if 70 <= a <= 110:
        continue
    px, pz = 29 + 28 * math.cos(math.radians(a)), 29 + 28 * math.sin(math.radians(a))
    qx, qz = 29 + 21 * math.cos(math.radians(a)), 29 + 21 * math.sin(math.radians(a))
    boss.line((px, 1, pz), (qx, 22 + (a // 30) % 3 * 2, qz), 'bone', thick=0.8)
    boss.set(px, 2, pz, 'lamp')
# The jaws at the south: an upper row and a lower row of teeth round the way down.
boss.fill(24, 1, 54, 34, 12, 56, 'wrack')
boss.fill(26, 1, 54, 32, 8, 56, 'air')
for x in range(23, 36):
    boss.fill(x, 13, 53, x, 15, 57, ['bone', 'bone', 'wrack'])
    if x % 2:
        boss.fill(x, 9, 54, x, 12, 54, 'bone')
        boss.set(x, 8, 54, 'bone')
for x in range(24, 35, 2):
    boss.fill(x, 1, 52, x, 2 + (x % 3), 52, 'bone')
boss.fill(26, 0, 52, 32, 0, 57, 'black')
boss.fill(27, 1, 52, 31, 1, 52, 'black')
boss.set(26, 6, 53, 'ochre').set(32, 6, 53, 'ochre')
# The line it fishes on, running up out of the middle: a post, a chain and a hook that does not reach the floor.
boss.fill(29, 1, 29, 29, 3, 29, 'iron')
boss.fill(29, 4, 29, 29, 38, 29, 'chain')
boss.set(29, 39, 29, 'bars')
for a in range(0, 360, 90):
    boss.fill(round(29 + 3 * math.cos(math.radians(a))), 1, round(29 + 3 * math.sin(math.radians(a))), round(29 + 3 * math.cos(math.radians(a))), 4, round(29 + 3 * math.sin(math.radians(a))), 'prism')
    boss.set(29 + 3 * math.cos(math.radians(a)), 5, 29 + 3 * math.sin(math.radians(a)), 'lantern')
# Wreckage: a hull on its side, nets slung over bones, buoys, and lamps in the silt.
for z in range(8, 22):
    t = abs(z - 15) / 7.0
    if t < 1:
        w = round(3 * math.sqrt(1 - t ** 2))
        for o in range(-w, w + 1):
            boss.set(5 + abs(o), 1 + abs(o) // 1, z, 'hull')
            if z % 3 == 0:
                boss.set(5 + abs(o), 2 + abs(o), z, 'planks')
boss.set(5, 1, 15, 'hull')
boss.fill(5, 2, 15, 5, 9, 15, 'spruce')
for x, z in ((12, 50), (46, 48), (50, 12), (10, 40), (48, 30)):
    boss.ball(x, 2, z, 1.6, 'red').disc(x, 2, z, 1.8, 'white')
for x, z in ((14, 20), (44, 16), (16, 44), (46, 42), (29, 12), (29, 46)):
    boss.set(x, 1, z, 'end').set(x, 0, z, 'coral')
boss.litter(2, 2, 56, 56, 'net', 0.02, y=1, seed=5)
boss.loot(29, 1, 40, 'north').loot(18, 1, 32, 'east')
boss.stand(44, 1, 40, yaw=270, look='lanternfish')
boss.note(29, 1, 45, 'The Last Line', 'We have never seen it. We have only seen what it did to the line. The line goes up and stops being a line.',
          'It does not hunt. It waits for something to take the bait. The bait is us and it has been very patient.', facing='north')
boss.lair((29, 1, 29), (29, 1, 55))
