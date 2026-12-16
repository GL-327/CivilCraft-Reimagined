"""Copy 124, The Bottom: Sigma-7 as the copies remember it. One site copied so often that its gatehouse stands a hundred times at a hundred sizes, its corridor
is a canyon and its cables are rivers. Cold grey light with no sun in it, white ceramic and graphite with one lit teal line on everything that was ever meant to run."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('124')
c.world(sky=0xAAB8C0, fog=0xC6D1D6, clouds=0xDCE4E7, cloud_height=300, fog_start=40, fog_end=360, sun_at=56, daylight=0.6, stars=0.0, sunlight=0xE4F2F0, light=0x1E2428,
        music='minecraft:music.game', mood='minecraft:ambient.cave', particle='electric_spark', chance=0.0006)
c.biome('gate_ranks', grass=0x8D9AA0, water=0x4A6670, sky=0xAEBCC4, fog=0xCAD5DA, particle='white_ash', chance=0.002, temp=0.5)
c.biome('corridor_canyon', grass=0x7C8890, water=0x3E5660, sky=0xA2B0B8, fog=0xB8C5CB, fog_end=300, particle='electric_spark', chance=0.001, temp=0.5)
c.biome('cable_run', grass=0x6E7A82, water=0x44606A, sky=0xA6B4BC, fog=0xBDC9CF, particle='electric_spark', chance=0.003, temp=0.5)
c.biome('gantry_hills', grass=0x9AA6AC, water=0x4E6C76, sky=0xB4C2CA, fog=0xCFDADF, fog_end=420, particle='cloud', chance=0.001, temp=0.4)
c.biome('the_spill', grass=0xA8A090, water=0x5A6E70, sky=0xB0B6B6, fog=0xC8CCC6, particle='ash', chance=0.003, temp=0.6)

c.ground('sigma_slab', 'grid', 0x8C949A, accent=0x6C747A, second=0xA6AEB2)
c.ground('formwork', 'lines', 0xB4B0A4, accent=0x8E8A7E, second=0xC9C6BA)
c.ground('gantry_plate', 'plate', 0x6E7882, accent=0x4A525A, second=0x8E99A4)
c.ground('cable_sheath', 'weave', 0x30363C, accent=0x1C2024, second=0x4A525A)
c.ore('sigmite', 0x8FB4D8, 'vein', 'block', 'ingot', host='sigma_slab')
c.ore('firstmetal', 0xD4AE5A, 'wire', 'curl', 'coil', host='gantry_plate')
c.ore('zero_glass', 0xC4F3F4, 'shard', 'shards', 'gem', host='formwork')
c.ore('origin', 0xFFF6D6, 'star', 'twins', 'star', host='cable_sheath')
c.icon('first_spool', 0xB8BEC4, ['', '', '.....kkkkkkk', '....k1111112k', '...k122222233k', '...kkkkkkkkkkk', '....k3wwwww3k', '....k3wwwww3k', '....k3wwwww4k', '....k3wwwww4k',
                                 '...kkkkkkkkkkk', '...k133333344k', '....k2444445k', '.....kkkkkkk', '.........kkkkkkk'], k=0x20262A, w=0x4A545C)
c.food('shift_roll', 'wrap', 0xD8B888, a=0xF0DDB8, b=0xA8885A, c=0x6E5A3C)
c.food('canteen_tea', 'flask', 0xB8C0C4, a=0xE8EEF0, b=0x8A949A, c=0xC8863A)

white = c.mat('c124_white', 'enamel', 0xECF0F1)
graphite = c.mat('c124_graphite', 'metal', 0x3A4148)
steel = c.mat('c124_steel', 'metal', 0x9AB6D0)
brass = c.mat('c124_brass', 'metal', 0xC8A450)
glassm = c.mat('c124_glass', 'crystal', 0xC4F3F4)
light = c.mat('c124_light', 'energy', 0x9EFFEE)
amber = c.mat('c124_amber', 'energy', 0xFFB03A)
cable = c.mat('c124_cable', 'leather', 0x2A2F34)
concrete = c.mat('c124_concrete', 'rock', 0x9AA0A4)
paper = c.mat('c124_paper', 'cloth', 0xDAD6C6)


@model('cold_start', grip=(8, 1), motion='greatsword')
def cold_start(m):
    """A rail for a blade with the three stage lamps of a start-up on the guard and a clamp every few hands where the blade was bolted to the sword it is copied from."""
    haft(m, -6, 4, 1.7, cable, graphite, [(-5, -3), (0, 2)], cap=graphite)
    m.box(4.2, 4, 7, 11.8, 6, 9, graphite)
    for x in (5.0, 7.4, 9.8):
        m.box(x, 4.6, 6.6, x + 1.2, 5.4, 7.0, amber, glow=True)
    m.ribbon([(8, 6), (8, 14), (8, 22), (8.2, 31)], 3.6, 0.6, 1.3, steel, edge=white, edge_width=0.5)
    m.box(7.5, 7, 7.5, 8.5, 28, 8.5, light, glow=True)
    for y in (11, 16, 21):
        m.box(6.2, y, 7.3, 9.8, y + 0.9, 8.7, graphite)


@model('gatepost_lance', grip=(8, 6), motion='polearm')
def gatepost_lance(m):
    """A shaft ringed in hazard stripes and, at the tip, a gate: two posts and a lintel with the point standing in the doorway."""
    m.box(7, -10, 7, 9, 22, 9, graphite)
    for i, y in enumerate(range(-8, 22, 4)):
        m.box(6.5, y, 6.5, 9.5, y + 1.8, 9.5, amber if i % 2 == 0 else cable)
    m.box(3.4, 22, 6.8, 5.8, 29, 9.2, white)
    m.box(10.2, 22, 6.8, 12.6, 29, 9.2, white)
    m.box(3.0, 29, 6.4, 13.0, 31, 9.6, white)
    m.box(3.4, 22, 6.4, 5.8, 23.6, 9.6, graphite)
    m.box(10.2, 22, 6.4, 12.6, 23.6, 9.6, graphite)
    m.crystal(8, 22, 30, 1.2, steel, tip=0.4)
    m.box(7.6, 26, 7.6, 8.4, 28, 8.4, light, glow=True)


bow('long_cable_bow', graphite, cable, steel, accent=amber, glow=light, length=38, style='long', string='white_wool')


@model('scale_maul', grip=(8, 0), motion='hammer')
def scale_maul(m):
    """One drum drawn three times at three sizes on a post, the small one at the bottom and the big one at the top, each hooped in brass."""
    haft(m, -8, 12, 1.8, cable, graphite, [(-7, -5), (5, 7)], cap=graphite)
    m.cone(8, 12, 14.4, 2.2, 2.2, steel, steps=1, facets=12)
    m.cone(8, 14.4, 17.6, 3.4, 3.4, white, steps=1, facets=12)
    m.cone(8, 17.6, 21.6, 4.8, 4.8, steel, steps=1, facets=12)
    m.cone(8, 21.6, 26.8, 6.2, 6.2, white, steps=1, facets=12)
    for y, r in ((14.0, 2.5), (17.2, 3.7), (21.2, 5.1), (26.4, 6.5)):
        m.cone(8, y, y + 0.9, r, r, brass, steps=1, facets=12)
    m.box(7.2, 26.8, 7.2, 8.8, 28.4, 8.8, light, glow=True)


@model('interlock_rod', grip=(8, 2), motion='staff')
def interlock_rod(m):
    """A padlock on a pole. The shackle is open a hand's width and the keyhole is lit."""
    haft(m, -10, 18, 1.4, cable, graphite, [(-9, -7), (4, 6)], cap=graphite)
    m.box(4.8, 18, 6.6, 11.2, 25, 9.4, brass)
    m.box(4.4, 24.4, 6.2, 11.6, 25.6, 9.8, white)
    m.box(7.4, 20.2, 6.2, 8.6, 22.4, 6.6, light, glow=True)
    m.box(7.6, 19.4, 6.2, 8.4, 20.2, 6.6, light, glow=True)
    m.box(5.4, 25.6, 7.2, 6.8, 31, 8.8, steel)
    m.box(9.2, 25.6, 7.2, 10.6, 28.4, 8.8, steel)
    m.box(5.4, 30, 7.2, 10.0, 31.4, 8.8, steel)


pickaxe('pilot_pick', steel, cable, graphite, accent=amber, length=22, style='straight')
toolaxe('gantry_axe', steel, cable, graphite, accent=white, length=22, style='broad')
shovel('pour_spade', concrete, cable, graphite, length=24, style='square')
hoe('verge_hoe', steel, cable, graphite, length=24, style='scythe')
fishing_rod('umbilical_rod', cable, graphite, brass, accent=light, length=36, style='reel')

charm('site_badge', white, graphite, accent=amber, style='tag')
vial('spare_fuse', glassm, brass, accent=graphite, glow=light, style='tall')


@model('lamp_test', kind='block')
def lamp_test(m):
    m.box(2.6, 1, 5, 13.4, 3.4, 11, graphite)
    m.box(2.2, 3.4, 4.6, 13.8, 4.2, 11.4, white)
    for i, x in enumerate((3.4, 5.8, 8.2, 10.6)):
        m.box(x, 4.2, 6.2, x + 1.6, 5.6, 9.8, amber if i != 2 else light, glow=True)
    m.box(3, 1.4, 4.6, 5, 2.4, 5.0, light, glow=True)
    m.box(11, 1.4, 4.6, 13, 2.4, 5.0, light, glow=True)


@model('as_specified_helmet', kind='worn', gui=ICON_VIEW)
def as_specified_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 12.8, 15.2, white)
    m.box(1.4, 12.8, 2.0, 14.6, 13.8, 14.0, white)
    m.box(7.0, 13.8, 1.2, 9.0, 15.2, 14.8, graphite)
    m.box(7.2, 15.2, 8.0, 8.8, 17.6, 14.8, graphite)
    m.box(7.6, 14.2, 2.0, 8.4, 15.0, 7.0, light, glow=True)
    # The visor is one dark band with a lit slit across it.
    m.box(1.8, 6.0, 0.4, 14.2, 9.6, 1.0, graphite)
    m.box(2.6, 7.4, 0.2, 13.4, 8.4, 0.6, light, glow=True)
    # The jaw: a plate with four vents.
    m.box(3.2, 3.2, 0.4, 12.8, 5.8, 1.0, graphite)
    for x in (4.4, 6.6, 8.8, 11.0):
        m.box(x, 3.6, 0.2, x + 1.2, 5.4, 0.6, white)
    for x in (0.2, 14.8):
        m.box(x, 4.0, 4.6, x + 1.0, 9.6, 11.4, graphite)
        m.box(x + (-0.2 if x < 1 else 0.6), 6.0, 7.0, x + (0.4 if x < 1 else 1.2), 7.4, 9.0, amber, glow=True)
    m.box(5.8, 4.6, 15.2, 10.2, 11.6, 16.8, graphite)
    m.box(7.2, 6.0, 16.8, 8.8, 10.4, 17.4, light, glow=True)


@model('as_specified_chestplate', kind='worn', gui=ICON_VIEW)
def as_specified_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, white)
    m.box(3.6, 2.4, 5.0, 12.4, 4.0, 11.0, graphite)
    m.box(4.4, 6.4, 4.4, 11.6, 12.8, 5.6, white)
    m.box(4.8, 10.2, 4.1, 7.0, 12.2, 4.5, graphite)
    m.box(9.0, 10.2, 4.1, 11.2, 12.2, 4.5, graphite)
    m.box(6.8, 7.0, 4.0, 9.2, 10.0, 4.5, graphite)
    m.box(7.3, 7.6, 3.6, 8.7, 9.4, 4.1, light, glow=True)
    m.box(4.6, 4.2, 4.6, 11.4, 5.2, 5.4, white)
    for x0, x1 in ((0.2, 4.2), (11.8, 15.8)):
        m.box(x0, 9.4, 4.4, x1, 13.4, 11.6, white)
        m.box(x0 - 0.2, 13.4, 5.0, x1 + 0.2, 14.6, 11.0, graphite)
        m.box(x0 + 0.4, 10.6, 4.0, x1 - 0.4, 11.4, 4.5, amber, glow=True)
        m.box(x0 + 0.4, 9.4, 4.4, x1 - 0.4, 9.9, 11.6, graphite)
    m.box(6.2, 4.6, 10.6, 9.8, 12.0, 12.2, graphite)
    m.box(7.2, 5.6, 12.2, 8.8, 11.0, 12.8, light, glow=True)


@model('as_specified_leggings', kind='worn', gui=ICON_VIEW)
def as_specified_leggings(m):
    m.box(3.2, 11, 5.4, 12.8, 14, 10.6, graphite)
    m.box(7, 11.4, 5, 9, 13.4, 5.4, light, glow=True)
    for cx in (5.4, 10.6):
        m.box(cx - 2.5, 4.4, 5.0, cx + 2.5, 11.0, 11.0, white)
        m.box(cx - 2.7, 7.0, 4.6, cx + 2.7, 8.4, 11.4, graphite)
        m.box(cx - 2.3, 1.2, 5.2, cx + 2.3, 4.4, 10.8, white)
        m.box(cx - 0.4, 8.6, 4.6, cx + 0.4, 10.8, 5.0, light, glow=True)
        m.box(cx - 2.2, 4.0, 4.8, cx + 2.2, 4.8, 11.2, graphite)


@model('as_specified_boots', kind='worn', gui=ICON_VIEW)
def as_specified_boots(m):
    for cx in (4.6, 11.4):
        m.box(cx - 2.6, 0.6, 2.0, cx + 2.6, 2.2, 12.3, graphite)
        m.box(cx - 2.3, 2.2, 3.0, cx + 2.3, 6.0, 11.4, white)
        m.box(cx - 2.2, 6.0, 5.4, cx + 2.2, 13.4, 11.0, white)
        m.box(cx - 2.4, 9.4, 5.2, cx + 2.4, 10.4, 11.2, graphite)
        m.box(cx - 0.4, 2.4, 2.8, cx + 0.4, 5.2, 3.2, light, glow=True)


@armor('as_specified')
def as_specified(s):
    """A full closed helm in white with a dark visor and one lit slit, a crest like a fin along the crown, a white cuirass with a teal cell in it and an amber stripe on each
    shoulder, and behind it all one great hoop hung off the back like a tunnel ring."""
    s.ramp('white', ['FFFFFF', 'E9EEEF', 'C4CDD1', '8E9BA3'], 'WwxX')
    s.ramp('graphite', ['59626B', '3D454D', '282D33', '15181C'], 'GgjJ')
    s.ramp('teal', ['EDFFFC', '8DF3E3', '35B8A6'], 'Ttu')
    s.ramp('amber', ['FFD27A', 'F09A22', 'A85F0C'], 'Aab')

    h = s.head
    h.shade('white')
    h.map('f', ['wWWWWWWw', 'WWWWWWWx', 'WWWWWWWx', 'GgggggGG', 'GTttttTG', 'WWGgGGWW', 'WxGWWGxW', 'xXxGGxXx'])
    h.map('r', ['wWWWWWWx', 'WWWWWWWx', 'WWWWWWxx', 'GgjWWWxx', 'GGgWWWxx', 'WAaWWWxx', 'WWWWWWxx', 'xXxXXxXx'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['wWWWWWWx', 'WWWWWWWx', 'WWGGGGWx', 'WWGTtGWx', 'WWGTtGWx', 'WWGGGGWx', 'WWWWWWWx', 'xXxXXxXx'])
    h.map('t', ['wwwwwwww', 'WWWGGWWW', 'WWWGGWWW', 'WWWGGWWW', 'WWWGGWWW', 'WWWGGWWW', 'WWWGGWWW', 'xxxGGxxx'])
    for face in 'frbl':
        s.hat.map(face, ['........', '........', '........', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['........', '...GG...', '...GG...', '...GG...', '...GG...', '...GG...', '...GG...', '........'])
    s.hat.map('r', ['........', '...gg...', '..GGGG..', '........', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['........', '...GG...', '..GGGG..', '........', '........', '........', '........', '........'])

    b = s.body
    b.shade('white')
    b.map('f', ['wWWWWWWx', 'WGGWWGGx', 'WGgWWgGx', 'WWWTtWWx', 'WWTTttWx', 'WWWTtWWx', 'GGGGGGGG', 'WWWWWWWx', 'WWWWWWWx', 'GgGTtGgG', 'WWWWWWWx', 'xXxXXxXx'])
    b.map('b', ['wWWWWWWx', 'WWWWWWWx', 'WWGGGGWx', 'WWGTtGWx', 'WWGTtGWx', 'WWGGGGWx', 'GGGGGGGG', 'WWWWWWWx', 'WWWWWWWx', 'GgGGGGgG', 'WWWWWWWx', 'xXxXXxXx'])
    for face in 'rl':
        b.map(face, ['wWWx', 'WWWx', 'WGGx', 'WWWx', 'WWWx', 'WWWx', 'GGGG', 'WWWx', 'WWWx', 'GgGG', 'WWWx', 'xXXx'])
    b.map('t', ['wWWWWWWx', 'WWWWWWWx', 'WWWWWWWx', 'xXxXXxXx'])
    a = s.arm
    a.shade('white')
    for face in 'frbl':
        a.map(face, ['GggG', 'AaaA', 'WWWx', 'WWWx', 'TttT', 'WWWx', 'WWWx', 'GggG', 'WWWx', 'WWWx', 'GggG', 'xXXx'])
    a.map('t', ['GggG', 'GWWG', 'GWWG', 'xXXx'])
    w = s.waist
    w.shade('white')
    for face in 'fb':
        w.map(face, ['GGGGGGGG', 'WWWTtWWx', 'WWWWWWWx', 'GGGGGGGG', 'WWWWWWxx', 'xXxXXxXx'], y=6)
    w.map('r', ['GGGG', 'WWWx', 'WWWx', 'GGGG', 'WWWx', 'xXXx'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('white')
    for face in 'frbl':
        g.map(face, ['GggG', 'WWWx', 'WTtx', 'WWWx', 'GGGG', 'WWWx', 'WTtx', 'WWWx', 'GggG', 'WWWx', 'WWWx', 'xXXx'])
    f = s.foot
    f.shade('white')
    for face in 'frbl':
        f.map(face, ['GggG', 'WWWx', 'GGGG', 'WWWx', 'WWWx', 'xXXx'], y=6)
    f.map('f', ['GggG', 'WTtx', 'GGGG', 'WWWx', 'WWWx', 'xXXx'], y=6)
    f.map('u', ['jJJj', 'jggj', 'jggj', 'jJJj'])

    # The hoop. Each half is a ring of white with graphite clamps and a lit seam on its outer edge.
    rows = []
    for y in range(20):
        dy = y - 9.5
        outer = int(round(math.sqrt(max(0.0, 100 - dy * dy))))
        inner = max(0, outer - 3)
        rows.append(''.join('#' if inner <= x < outer else '.' for x in range(10)))
    copykit.armor_tool.WING_SHAPES['ring'] = rows
    wings(s, 'white', 'ring', lining='graphite', edge='graphite')
    k = s.wing
    for y, row in enumerate(rows):
        run = [x for x, ch in enumerate(row) if ch == '#']
        if not run:
            continue
        k.put('b', run[-1], y, 'A' if y in (2, 17) else 'T')
        k.put('b', run[0], y, 'x')
        if y % 5 == 2:
            for x in run[1:-1]:
                k.put('b', x, y, 'G')


# Who is still out there.

@humanoid('bottom_porter')
def porter(s):
    """A gate porter in a long grey coat with a white cap and a board on a strap, standing a little too straight."""
    s.ramp('coat', ['9AA4AA', '7A858C', '566067', '363E44'], 'CcdD')
    s.ramp('white', ['FFFFFF', 'E4EAEC', 'AEB8BC'], 'SsZ')
    s.ramp('skin', ['E0C8B8', 'BCA090', '927A6C'], 'Hhj')
    s.ramp('hazard', ['FFD84A', 'D9A21A'], 'Yy')
    s.cover('coat')
    s.body.rect('f', 0, 5, 8, 6, 'Y')
    for x in (0, 2, 4, 6):
        s.body.rect('f', x, 7, x + 1, 7, 'D')
    s.body.rect('f', 3, 0, 4, 11, 'd')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 2, 4, 'D').rect('f', 5, 3, 6, 4, 'D').hline('f', 6, 2, 5, 'j')
    k = s.kit
    k.at(0, 4.6, 0, 9.6, 2.4, 9.6, 'E4EAEC')
    k.at(0, 4.0, -5.0, 9.6, 0.8, 2.6, '9AA4AA')
    k.at(0, 3.6, 0, 9.8, 0.8, 9.8, 'D9A21A')
    k.at(-4.2, 1.0, -4.6, 2.8, 3.6, 0.8, 'E4EAEC')
    k.at(-4.2, 2.4, -4.9, 2.0, 0.5, 0.4, '363E44')


@humanoid('bottom_cable_hand')
def cable_hand(s):
    """A rigger with a hard hat and a coil of black cable over one shoulder as thick as his arm, orange at the ends."""
    s.ramp('suit', ['6E7A82', '525C63', '38424A', '242B31'], 'FfgG')
    s.ramp('orange', ['FFB04A', 'E0821E', 'A8560C'], 'OoP')
    s.ramp('cable', ['4A545C', '2A3036', '15191C'], 'LlM')
    s.ramp('skin', ['E4CBB8', 'BFA38F', '94796A'], 'Hhj')
    s.cover('suit')
    s.body.rect('f', 0, 9, 8, 9, 'O')
    s.body.vline('f', 1, 0, 11, 'g')
    s.body.vline('f', 6, 0, 11, 'g')
    s.arm.shade('suit', tone=1)
    s.arm.rect('f', 0, 10, 3, 11, 'H')
    s.leg.shade('suit', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 2, 4, 'G').rect('f', 5, 3, 6, 4, 'G').hline('f', 6, 2, 5, 'j')
    k = s.kit
    k.at(0, 4.4, 0, 9.4, 2.8, 9.4, 'FFB04A')
    k.at(0, 3.6, 0, 9.8, 0.8, 9.8, 'E0821E')
    k.at(0, 6.0, 0, 1.4, 1.0, 5.0, 'A8560C')
    for i in range(5):
        k.at(-5.4, 0.6 - i * 1.6, 0.4, 2.2, 1.6, 6.4 - (i % 2) * 0.6, '2A3036' if i % 2 == 0 else '4A545C')
    k.at(-5.4, 3.0, 0.4, 2.4, 1.0, 3.0, 'E0821E')


@humanoid('bottom_inspector')
def inspector(s):
    """The one who walks the line: a tall white coat to the ankle, a closed visor and a lamp on a pole held out in front, so everything you stand in is lit."""
    s.ramp('coat', ['F4F7F8', 'D4DCDF', 'A4AFB4', '6C787E'], 'WwxX')
    s.ramp('dark', ['3C444A', '24292E', '121518'], 'GgJ')
    s.ramp('teal', ['EDFFFC', '8DF3E3', '35B8A6'], 'Ttu')
    s.cover('coat')
    s.body.rect('f', 0, 0, 8, 0, 'G')
    s.body.vline('f', 3, 1, 11, 'g')
    s.body.rect('f', 5, 3, 6, 4, 'T')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.rect(face, 0, 10, 3, 10, 'G')
    s.leg.shade('coat', tone=2)
    s.head.shade('coat')
    s.head.rect('f', 0, 3, 7, 5, 'G').hline('f', 4, 1, 6, 'T')
    k = s.kit
    k.at(0, 5.0, 0, 9.0, 2.0, 9.0, 'F4F7F8')
    k.at(0, 1.0, -5.4, 8.6, 5.0, 1.2, '24292E')
    k.at(5.6, -1.0, -7.0, 0.8, 10.0, 0.8, '3C444A')
    k.at(5.6, 4.6, -7.0, 3.4, 3.0, 3.4, '8DF3E3')
    k.at(5.6, 4.6, -7.0, 2.0, 1.8, 2.0, 'EDFFFC')


# Where they were. A floor is at y 0 and people stand at y 1.

PAL = dict(slab='cc:sigma_slab', form='cc:formwork', plate='cc:gantry_plate', sheath='cc:cable_sheath', gray='gray_concrete', lgray='light_gray_concrete', black='black_concrete',
           white='white_concrete', yellow='yellow_concrete', orange='orange_concrete', cyan='cyan_concrete', lime='lime_concrete', red='red_concrete', iron='iron_block', bars='iron_bars',
           chain='iron_chain[axis=y]', lamp='sea_lantern', lant='lantern', hang='lantern[hanging=true]', glass='light_blue_stained_glass', pane='light_gray_stained_glass_pane',
           tint='tinted_glass', clear='glass', copper='waxed_exposed_cut_copper', deep='polished_deepslate', tile='deepslate_tiles', brick='chiseled_deepslate',
           quartz='quartz_block', pillar='quartz_pillar[axis=y]', barrel='barrel[facing=up]', desk='dark_oak_planks', rlamp='redstone_lamp', rail='rail[shape=north_south]',
           slabh='smooth_stone_slab[type=bottom]', slabt='smooth_stone_slab[type=top]', stairn='stone_brick_stairs[facing=north]', stairs='stone_brick_stairs[facing=south]',
           staire='stone_brick_stairs[facing=east]', stairw='stone_brick_stairs[facing=west]', carpet='gray_carpet', carpetw='white_carpet', rod='lightning_rod[facing=up]',
           bedf='gray_bed[facing=north,part=foot]', bedh='gray_bed[facing=north,part=head]', glow='shroomlight', target='target', coal='coal_block', pipe='copper_block')

SEVEN = ['#####', '#####', '....#', '...#.', '..#..', '..#..', '.#...', '.#...']


def seven(b, cx, y_top, z, role, flip=False):
    """The number seven, set into a wall face at z, five wide and eight tall, with its top row at y_top."""
    for r, row in enumerate(SEVEN):
        for i, ch in enumerate(row):
            if ch == '#':
                b.set(cx - 2 + i, y_top - r, z, role)


def gate(b, cx, zc, S, edge=0):
    """One gatehouse at size S: two towers either side of an opening S wide, a lintel with a thick middle over it and a low curtain wall each side to the edge.
    The same drawing is made again at every size, which is the only thing about it that changes."""
    half = S // 2
    tw = max(2, int(S * 0.35) + 1)
    dd = int(S * 0.4) + 2
    top = int(S * 1.5)
    front = zc - dd // 2
    back = zc + dd // 2
    for side in (-1, 1):
        x0 = cx + half if side == 1 else cx - half - tw + 1
        x1 = x0 + tw - 1
        b.fill(x0, 0, front, x1, top, back, 'plate')
        b.fill(x0, top + 1, front, x1, top + 1, back, 'form')
        for x in range(x0, x1 + 1):
            if (x - x0) % 2 == 0:
                b.set(x, top + 2, front, 'plate')
                b.set(x, top + 2, back, 'plate')
        # Slits down the face, a lamp behind each.
        for y in range(3, top - 2, max(4, S // 3)):
            mid = (x0 + x1) // 2
            b.fill(mid, y, front, mid, y + 2, front, 'air')
            b.set(mid, y + 1, front + 1, 'lamp')
        # A hazard band round the foot.
        for x in range(x0, x1 + 1):
            tone = 'yellow' if (x // 2) % 2 == 0 else 'black'
            b.fill(x, 0, front, x, 1, front, tone)
            b.fill(x, 0, back, x, 1, back, tone)
        # The curtain wall.
        lo, hi = (0, x0 - 1) if side == -1 else (x1 + 1, b.size[0] - 1)
        wall_t = int(S * 0.1) + 1
        for x in range(lo, hi + 1):
            h = int(S * 0.55) + 1
            if (x // (wall_t + 1)) % 2 == 0:
                h += max(1, int(S * 0.05))
            b.fill(x, 0, zc - wall_t, x, h, zc + wall_t, 'form')
            b.fill(x, 0, zc - wall_t, x, 0, zc + wall_t, 'plate')
    for x in range(cx - half, cx + half):
        t = abs(x + 0.5 - cx) / half
        lo = int(S * (0.9 + 0.2 * t * t))
        hi = int(S * 1.3)
        z0 = zc - int(S * 0.3)
        z1 = zc + int(S * 0.3)
        b.fill(x, lo, z0, x, hi, z1, 'plate')
        b.fill(x, hi + 1, z0, x, hi + 1, z1, 'form')
        if x % 3 == 0 and S >= 8:
            b.set(x, lo - 1, zc, 'hang')
    # The floor of the opening is a road of plate with a yellow line down it.
    b.fill(cx - half, 0, zc - dd // 2 - 1, cx + half - 1, 0, zc + dd // 2 + 1, 'plate')
    if S >= 6:
        b.fill(cx, 0, zc - dd // 2 - 1, cx, 0, zc + dd // 2 + 1, 'yellow')


nest = c.build('bottom_gatehouse_nest', (49, 38, 63), 'the gate book: the same gatehouse was drawn five times, each one smaller and standing behind the last, so that a delivery could be sent to the one it fitted',
               **PAL)
nest.fill(0, 0, 0, 48, 0, 62, ['slab', 'slab', 'form', 'plate'])
for cx, zc, size in ((24, 6, 22), (24, 20, 16), (24, 32, 11), (24, 42, 7), (24, 49, 4)):
    gate(nest, cx, zc, size)
# The outermost gate carries the number of the site over its door, lit.
seven(nest, 24, 27, 6 - int(22 * 0.3), 'lamp')
nest.fill(0, 0, 0, 48, 0, 0, 'yellow')
# Between the gates: a line of painted squares on the road, cones and a low rail down each side.
for z in range(1, 56):
    if z % 4 == 0:
        nest.set(16, 0, z, 'white').set(32, 0, z, 'white')
for z in (12, 26, 38):
    nest.fill(30, 1, z, 30, 3, z, 'plate').set(30, 4, z, 'lant')
# The porter's hut behind the last gate: low, roofed with slabs, a window and a desk with the book on it.
nest.walls(15, 1, 54, 33, 4, 62, 'form')
nest.fill(15, 5, 54, 33, 5, 62, 'plate')
nest.fill(16, 1, 55, 32, 4, 61, 'air')
nest.fill(22, 1, 54, 26, 3, 54, 'air')
nest.fill(18, 3, 54, 20, 4, 54, 'pane').fill(28, 3, 54, 30, 4, 54, 'pane')
nest.fill(18, 1, 60, 30, 1, 60, 'desk').fill(18, 2, 60, 18, 2, 60, 'lant').fill(30, 2, 60, 30, 2, 60, 'lant')
nest.set(24, 1, 58, 'staire').set(24, 4, 58, 'hang').set(17, 1, 56, 'barrel').set(31, 1, 56, 'barrel')
nest.fill(16, 1, 55, 32, 1, 55, 'carpet')
nest.litter(1, 1, 47, 53, 'carpetw', 0.01).decay(0.04, roles=['form', 'plate'], keep=2)
nest.loot(24, 1, 61, 'south').loot(17, 1, 61, 'east', kind='barrel')
nest.stand(21, 1, 57, yaw=0, look='as_specified')
nest.note(24, 2, 60, 'Gate Book', 'Gate 1 of 1. Sign in at the gate. The gate is inside the gate. Sign in again.',
          'Told the new one the gatehouse was bigger last week. He says it is the same size. I measured it. It is the same size. It is bigger.')


def hall(b, z0, z1, w, h, cx, doors=True, lamps=True):
    """One run of the corridor, w wide and h high, with a door every few blocks on each side and a light strip down the ceiling."""
    xl, xr = cx - w // 2, cx + w // 2
    b.fill(xl, 0, z0, xr, 0, z1, 'plate')
    b.fill(xl, h, z0, xr, h, z1, 'slab')
    b.fill(xl, 1, z0, xl, h - 1, z1, 'form').fill(xr, 1, z0, xr, h - 1, z1, 'form')
    b.fill(cx, 0, z0, cx, 0, z1, 'yellow')
    if lamps:
        b.fill(cx - 1 if w > 6 else cx, h, z0, cx + 1 if w > 6 else cx, h, z1, 'lamp')
    if doors:
        step = max(4, h // 2 + 1)
        dw = max(1, w // 6)
        for z in range(z0 + 2, z1 - 1, step):
            for x in (xl, xr):
                b.fill(x, 1, z, x, max(2, h * 2 // 3), z + dw, 'iron')
                b.fill(x, 1, z + dw // 2, x, 1, z + dw // 2, 'bars') if dw > 1 else None
                b.set(x, max(2, h * 2 // 3) + 1, z, 'black')
    # Cable tray along the top of each wall.
    b.fill(xl + 1, h - 1, z0, xl + 1, h - 1, z1, 'sheath').fill(xr - 1, h - 1, z0, xr - 1, h - 1, z1, 'sheath')


corridor = c.build('bottom_corridor_b', (45, 26, 65), 'corridor B and the two copies of it that were made to fit through its end: the plan drew the passage at three sizes so the doors would line up',
                   **PAL)
corridor.fill(0, 0, 0, 44, 0, 64, 'slab')
hall(corridor, 0, 26, 33, 24, 22)
hall(corridor, 27, 44, 17, 12, 22)
hall(corridor, 45, 58, 9, 6, 22, doors=False)
corridor.fill(22 - 6, 0, 59, 22 + 6, 12, 64, 'form')
corridor.fill(22 - 4, 1, 59, 22 + 4, 5, 63, 'air').fill(22 - 4, 0, 59, 22 + 4, 0, 63, 'plate').fill(22 - 5, 6, 59, 22 + 5, 6, 63, 'plate')
# The steps between sizes: each hall is cut through the wall that ends the last, with a frame the size of the hall behind it.
for z, w, h in ((26, 17, 12), (44, 9, 6)):
    corridor.fill(22 - w // 2, 0, z, 22 + w // 2, h, z + 1, 'plate')
    corridor.fill(22 - w // 2 + 1, 1, z, 22 + w // 2 - 1, h - 1, z + 1, 'air')
    corridor.fill(22 - w // 2, h, z, 22 + w // 2, h + 2, z + 1, 'form')
corridor.fill(22 - 4, 1, 26, 22 + 4, 11, 27, 'air')
# A door that was never cut: a painted one, with a number on it.
for z in (6, 14, 20):
    for x in (22 - 16, 22 + 16):
        corridor.fill(x, 1, z, x, 12, z + 4, 'black')
        corridor.fill(x, 2, z + 1, x, 11, z + 3, 'orange')
corridor.fill(22 - 8, 1, 5, 22 - 8, 4, 5, 'plate').fill(22 + 8, 1, 5, 22 + 8, 4, 5, 'plate')
corridor.fill(22 - 8, 5, 5, 22 + 8, 5, 5, 'plate')
for z in range(3, 26, 6):
    corridor.fill(22, 20, z, 22, 23, z, 'chain').set(22, 19, z, 'hang')
for z in range(29, 43, 5):
    corridor.fill(22, 10, z, 22, 11, z, 'chain').set(22, 9, z, 'hang')
for x in (10, 34):
    corridor.fill(x, 1, 40, x, 2, 42, 'barrel')
corridor.litter(8, 2, 36, 25, 'carpetw', 0.02).decay(0.04, roles=['form', 'plate'], keep=3)
corridor.loot(22, 1, 61, 'south').loot(18, 1, 46, 'east', kind='barrel')
corridor.stand(26, 1, 30, yaw=180, look='as_specified')
corridor.note(24, 1, 62, 'Corridor Sheet', 'Corridor B, door 40 of 40. The doors on the left are the same doors as the ones on the right. Someone has been repainting the numbers. They are all 7.',
              'If the corridor is longer than the plan, walk. It ends. It has always ended. Today it ended later.', facing='north')

desk = c.build('bottom_control_desk', (47, 30, 47), 'the control desk: the only desk anybody was given, drawn at the size of a town because that was how the room felt to the one who sat at it',
               **PAL)
desk.fill(0, 0, 0, 46, 0, 46, ['slab', 'slab', 'plate', 'form'])
# The desk: two pedestals, a top and a back panel, the whole thing at a scale nobody was meant to stand on.
for x0, x1 in ((3, 14), (32, 43)):
    desk.fill(x0, 1, 4, x1, 12, 42, 'desk')
    desk.fill(x0, 1, 4, x1, 1, 42, 'plate')
    desk.fill(x0, 12, 4, x1, 12, 42, 'plate')
desk.fill(3, 13, 4, 43, 14, 42, 'plate')
desk.fill(3, 15, 4, 43, 15, 42, 'form')
desk.fill(15, 1, 40, 31, 12, 42, 'plate')
desk.fill(15, 1, 4, 31, 1, 42, 'carpet')
desk.fill(15, 2, 4, 31, 12, 39, 'air')
# The footwell: where the shift slept when the shift was long.
desk.fill(17, 2, 8, 19, 2, 12, 'carpet')
desk.set(17, 2, 9, 'bedf').set(17, 2, 8, 'bedh')
desk.set(29, 2, 9, 'bedf').set(29, 2, 8, 'bedh')
desk.fill(22, 2, 40, 24, 3, 40, 'barrel').set(23, 4, 40, 'lant')
desk.fill(16, 11, 5, 30, 11, 5, 'sheath')
for z in range(8, 40, 6):
    desk.fill(15, 11, z, 31, 11, z, 'sheath')
    desk.set(23, 10, z, 'hang')
desk.fill(14, 4, 20, 14, 7, 24, 'air').fill(32, 4, 20, 32, 7, 24, 'air')
# The way up: a ramp along the front, four wide, from the floor at the west to the desktop.
for i in range(14):
    x0 = 4 + i * 2
    desk.fill(x0, 1, 0 + 0, x0 + 1, 1 + i, 3, 'plate')
desk.fill(32, 15, 0, 33, 15, 3, 'plate')
# On the desktop: a keyboard at the front, a monitor wall at the back, a big green button, two levers, a cup and a pencil, all of it much too large.
for row in range(3):
    for i in range(10):
        x = 6 + i * 3 + (row % 2)
        z = 6 + row * 4
        desk.fill(x, 16, z, x + 1, 16, z + 2, 'white' if (i + row) % 2 == 0 else 'lgray')
        desk.fill(x, 16, z, x, 16, z, 'black')
desk.fill(10, 16, 18, 14, 17, 22, 'lgray')
desk.disc(23, 16, 24, 5.4, 'black').disc(23, 17, 24, 4.2, 'lime').disc(23, 18, 24, 3.2, 'lime').disc(23, 19, 24, 2.0, 'lamp')
desk.disc(23, 16, 24, 6.4, 'yellow', inner=5.4)
desk.fill(35, 16, 18, 35, 24, 18, 'iron').ball(35, 25, 18, 1.8, 'red')
desk.fill(39, 16, 24, 39, 22, 24, 'iron').ball(39, 23, 24, 1.8, 'red')
desk.fill(34, 16, 17, 36, 16, 19, 'black').fill(38, 16, 23, 40, 16, 25, 'black')
for x in range(7, 41, 1):
    desk.fill(x, 16, 36, x, 17 + (x // 3) % 3, 38, 'black')
desk.fill(7, 18, 37, 40, 28, 38, 'tint')
desk.fill(8, 19, 37, 39, 27, 37, 'tint')
for x in range(9, 39, 6):
    for y in range(20, 27, 2):
        desk.fill(x, y, 38, x + 3, y, 38, 'lamp' if (x + y) % 4 == 0 else 'glass')
desk.fill(7, 16, 36, 40, 16, 39, 'black').fill(7, 29, 36, 40, 29, 39, 'plate')
desk.fill(7, 17, 36, 7, 28, 39, 'plate').fill(40, 17, 36, 40, 28, 39, 'plate')
desk.tower(8, 16, 22, 10, 3.6, 'white', inside='air')
desk.disc(8, 22, 10, 2.8, 'desk')
desk.line((14, 16, 30), (28, 16, 32), 'yellow', thick=1)
desk.set(8, 23, 10, 'hang')
desk.set(5, 16, 35, 'rod')
for x in range(41, 47):
    desk.set(x, 0, 20, 'yellow')
desk.litter(4, 1, 42, 42, 'carpetw', 0.01, y=16)
desk.decay(0.03, roles=['plate', 'desk'], keep=12)
desk.loot(16, 2, 38, 'north').loot(30, 2, 20, 'west', kind='barrel').loot(23, 16, 30, 'south')
desk.stand(26, 2, 14, yaw=180, look='as_specified')
desk.note(23, 2, 38, 'Desk Log', 'Start-up ran at 06:00. Start-up ran at 06:00. I was there. I was also there. Please do not lean on the big green one.',
          'The desk was made for one person. It has grown. We have not, and we have checked.', facing='north')

hall_b = c.build('bottom_start_up_hall', (63, 52, 63), 'the start-up hall: the first machine, which every copy remembers a little larger than the one before, standing on a dais in the middle of a room that was never meant to hold it',
                 **PAL)
hall_b.fill(0, 0, 0, 62, 0, 62, ['plate', 'slab', 'plate', 'form'])
for x in range(63):
    for z in range(63):
        d = math.hypot(x - 31, z - 31)
        if 10 <= d <= 28 and int(d) % 6 in (0, 1):
            hall_b.set(x, 0, z, 'black' if int(d) % 12 < 6 else 'yellow')
for x in range(63):
    for z in range(63):
        if (x // 8 + z // 8) % 2 == 0 and math.hypot(x - 31, z - 31) > 28.5:
            hall_b.set(x, 0, z, 'slab')
# The dais: three steps up, a ring of hazard round the edge and a deck of plate.
hall_b.disc(31, 0, 31, 11.8, 'plate').disc(31, 1, 31, 10.4, 'slab').disc(31, 2, 31, 9.0, 'plate').disc(31, 3, 31, 7.4, 'form')
hall_b.disc(31, 1, 31, 11.8, 'yellow', inner=10.6).disc(31, 4, 31, 3.2, 'iron')
for k in range(12):
    ang = math.radians(k * 30)
    hall_b.set(31 + 9.8 * math.cos(ang), 3, 31 + 9.8 * math.sin(ang), 'lamp')
# Four legs, one in each corner of the middle of the room, each one a stack of plate with an iron brace across it and a cable wound round.
legs = [(15, 15), (47, 15), (15, 47), (47, 47)]
for lx, lz in legs:
    hall_b.fill(lx - 2, 1, lz - 2, lx + 2, 38, lz + 2, 'plate')
    hall_b.fill(lx - 1, 1, lz - 1, lx + 1, 38, lz + 1, 'iron')
    for y in range(4, 38, 8):
        hall_b.fill(lx - 3, y, lz - 3, lx + 3, y + 1, lz + 3, 'form')
        hall_b.fill(lx - 3, y + 2, lz - 3, lx + 3, y + 2, lz + 3, 'yellow') if y % 16 == 4 else None
    for y in range(2, 38):
        a = y * 0.9
        hall_b.set(lx + 3 * math.cos(a), y, lz + 3 * math.sin(a), 'sheath')
        hall_b.set(lx + 3 * math.cos(a + math.pi), y, lz + 3 * math.sin(a + math.pi), 'sheath')
    hall_b.fill(lx - 2, 39, lz - 2, lx + 2, 41, lz + 2, 'iron')
    hall_b.set(lx, 42, lz, 'lamp')
# The top frame: a square of beams tying the legs, with a crossing of lighter ones and the hub where the machine's head used to be.
hall_b.fill(13, 38, 13, 49, 40, 17, 'plate').fill(13, 38, 45, 49, 40, 49, 'plate').fill(13, 38, 13, 17, 40, 49, 'plate').fill(45, 38, 13, 49, 40, 49, 'plate')
hall_b.fill(14, 41, 14, 48, 41, 16, 'form').fill(14, 41, 46, 48, 41, 48, 'form').fill(14, 41, 14, 16, 41, 48, 'form').fill(46, 41, 14, 48, 41, 48, 'form')
for i in range(-14, 15):
    hall_b.set(31 + i, 39, 31 + i, 'plate').set(31 + i, 39, 31 - i, 'plate')
    hall_b.set(31 + i, 40, 31 + i, 'iron').set(31 + i, 40, 31 - i, 'iron')
hall_b.disc(31, 39, 31, 3.4, 'iron').disc(31, 40, 31, 2.4, 'lamp')
hall_b.fill(31, 36, 31, 31, 39, 31, 'chain')
# Cable bundles: from the corners of the frame out to the walls, three strands each, sagging.
for lx, lz in legs:
    for off in (-1, 0, 1):
        tx = 0 if lx < 31 else 62
        tz = lz + off * 2
        hall_b.line((lx + (1 if lx > 31 else -1) * 2, 37, lz + off * 2), (tx, 20, tz), 'sheath', thick=1)
# The walls: tall, with a gantry round the inside at half height, and slots of glass.
hall_b.walls(0, 1, 0, 62, 26, 62, 'form')
hall_b.fill(0, 27, 0, 62, 27, 62, 'plate')
hall_b.fill(1, 27, 1, 61, 27, 61, 'air')
hall_b.fill(1, 14, 1, 3, 14, 61, 'plate').fill(59, 14, 1, 61, 14, 61, 'plate').fill(1, 14, 1, 61, 14, 3, 'plate').fill(1, 14, 59, 61, 14, 61, 'plate')
for y in (15,):
    hall_b.fill(4, y, 4, 58, y, 4, 'bars').fill(4, y, 58, 58, y, 58, 'bars').fill(4, y, 4, 4, y, 58, 'bars').fill(58, y, 4, 58, y, 58, 'bars')
for t in range(6, 58, 6):
    for w in (0, 62):
        hall_b.fill(w, 18, t, w, 24, t + 2, 'glass')
        hall_b.fill(t, 18, w, t + 2, 24, w, 'glass')
for t in range(4, 60, 6):
    hall_b.set(3, 13, t, 'hang').set(59, 13, t, 'hang').set(t, 13, 3, 'hang').set(t, 13, 59, 'hang')
# Way in: a gap in the north wall, nine wide, with a hazard sill.
hall_b.fill(27, 1, 0, 35, 12, 0, 'air').fill(27, 0, 0, 35, 0, 0, 'yellow')
# The tunnel: a ring set in the south wall, lit all the way round, with nothing in the middle of it but black.
hall_b.fill(18, 1, 58, 44, 26, 62, 'form')
hall_b.fill(19, 1, 58, 43, 25, 58, 'plate')
hall_b.disc(31, 0, 54, 6.2, 'yellow', inner=5.2)
for yy in range(-8, 9):
    for xx in range(-8, 9):
        d = math.hypot(xx, yy)
        if 6.2 <= d <= 8.4:
            hall_b.set(31 + xx, 9 + yy, 58, 'lamp' if 6.8 <= d <= 7.6 and (xx + yy) % 2 == 0 else 'iron')
        elif d < 6.2:
            for z in (58, 59, 60):
                hall_b.set(31 + xx, 9 + yy, z, 'black')
hall_b.fill(25, 1, 55, 25, 8, 55, 'iron').fill(37, 1, 55, 37, 8, 55, 'iron')
hall_b.set(25, 9, 55, 'lamp').set(37, 9, 55, 'lamp')
# Consoles along the walls and the signs of a long morning.
for t in (8, 20, 42, 54):
    hall_b.fill(5, 1, t, 7, 3, t + 3, 'black').fill(5, 4, t, 7, 4, t + 3, 'tint').set(6, 5, t + 1, 'lamp')
    hall_b.fill(55, 1, t, 57, 3, t + 3, 'black').fill(55, 4, t, 57, 4, t + 3, 'tint').set(56, 5, t + 1, 'lamp')
hall_b.fill(9, 1, 9, 9, 3, 9, 'barrel').fill(53, 1, 53, 53, 3, 53, 'barrel')
hall_b.litter(3, 3, 59, 59, 'carpetw', 0.01).decay(0.03, roles=['plate', 'form'], keep=14)
hall_b.loot(8, 1, 54, 'east').loot(54, 1, 8, 'west')
hall_b.stand(31, 4, 24, yaw=0, look='as_specified')
hall_b.note(31, 1, 52, 'Start-Up Sheet', '1 Coolant. 2 Pressure. 3 Spin. 4 Ignite. 5 Load. 6 Open the door. There is no step 7. Someone has pencilled "then what" and rubbed it out. It has been written again.',
            'Nobody checks the door now. It was open when I got here and it is lit. Lit is all it was ever asked to be.', facing='north')
hall_b.lair((31, 5, 31), (31, 1, 56))
