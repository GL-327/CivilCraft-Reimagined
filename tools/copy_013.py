"""Copy 13, Blank: a page that is drawing itself. White paper, black ink, grey pencil and one red pencil under a lamp that never goes off."""

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('13')
c.world(sky=0xF6F4EE, fog=0xFFFFFF, clouds=0x2A2A30, cloud_height=262, sun_at=12, daylight=1.0, stars=0.0, sunlight=0xFFFFFF, light=0x1A1A1A,
        music='minecraft:music.game', particle='white_ash', chance=0.002)
c.biome('margin', grass=0xE8E8E4, water=0x101014, sky=0xF6F4EE, fog=0xFFFFFF, particle='white_ash', chance=0.002)
c.biome('half_drawn', grass=0xDCDEE4, water=0x101014, sky=0xE2E6EE, fog=0xEEF2F8, particle='ash', chance=0.004, temp=0.3)
c.biome('rubbed_out', grass=0xE4DCDA, water=0x101014, sky=0xEDE4E2, fog=0xF6ECEA, particle='white_ash', chance=0.014)
c.biome('scribble_wood', grass=0x9A9AA0, water=0x0A0A0C, sky=0xBEBEC4, fog=0xCACACE, fog_end=96, particle='ash', chance=0.024)
c.biome('dog_ears', grass=0xEEE4D8, water=0x141012, sky=0xF4EADE, fog=0xFAF0E4, particle='crimson_spore', chance=0.002, temp=0.9)

c.ground('blank_paper', 'paper', 0xF2F0EA, accent=0xDCD8CE)
c.ground('drawn_ink', 'plain', 0x1C1C22, accent=0x2E2E36)
c.ground('pencil_mark', 'paper', 0xEEEDE8)
c.ground('cross_hatch', 'paper', 0xEAE8E2)
# Pencil: two soft grey strokes, not quite straight. Hatching: lines one way and then the other, the second pass lighter.
pencil, hatch = c.faces['pencil_mark'], c.faces['cross_hatch']
for i in range(16):
    for y, tone in ((4 + (i * 3 // 16), (124, 124, 132)), (11 - (i // 7), (150, 150, 158))):
        if (i + y) % 9 != 4:
            pencil.putpixel((i, y), tone + (255,))
    for j in range(16):
        if (i + j) % 4 == 0:
            hatch.putpixel((i, j), (40, 40, 46, 255))
        elif (i - j) % 4 == 2 and (i + j) % 4 != 0:
            hatch.putpixel((i, j), (96, 96, 104, 255))
c.icons['pencil_mark'] = copykit._cube_icon(pencil)
c.icons['cross_hatch'] = copykit._cube_icon(hatch)
c.ore('inkstone', 0x26262E, 'drop', 'lump', 'bead', host='blank_paper')
c.ore('graphene_shale', 0x5C606C, 'bar', 'crust', 'plate', host='blank_paper')
c.ore('chalkheart', 0xFFFDF2, 'clump', 'block', 'gem', host='cross_hatch')
c.ore('erasure', 0xC84848, 'flake', 'flakes', 'disc', host='cross_hatch')
c.icon('draft_corner', 0xF2F0EA, ['', '1111111111111k', '111111111111k', '11k1111111k1', '1k1k11111k3', '11k1111kk33', '111k11k1133', '11kkk11133', '111k111k3',
                                   '11k1k1k33', '1k111k33', '1111rr3', '111r33', '11333', '133', '3'],
       k=0x1C1C22, r=0xC8282C)
c.food('rice_paper_roll', 'wrap', 0xF0ECE0, a=0xF8F4EA, b=0xC8282C, c=0x2A2A30)
c.food('ink_noodles', 'bowl', 0x1C1C22, a=0x2E2E36, b=0xF0EEE8, c=0xC8282C)

paper = c.mat('c13_paper', 'enamel', 0xF2F0EA)
ink = c.mat('c13_ink', 'enamel', 0x1C1C22)
lead = c.mat('c13_graphite', 'metal', 0x5C606C)
red = c.mat('c13_red', 'enamel', 0xC8282C)
chalk = c.mat('c13_chalk', 'clay', 0xFFFDF2)
glow = c.mat('c13_erasure', 'energy', 0xE85A5A)


@model('ruling_edge', grip=(8, 2))
def ruling_edge(m):
    """A steel rule with an edge ground on one side and every millimetre marked. The guard is a small set square."""
    haft(m, -6, 5, 1.8, ink, red, [(-5, -3), (1, 3)])
    m.box(6.2, 5, 7.3, 9.8, 31, 8.7, 'steel')
    m.box(9.8, 6, 7.6, 10.8, 30.5, 8.4, lead)
    m.box(7.6, 29, 7.2, 8.4, 29.8, 8.8, ink)
    for i in range(23):
        y = 6.6 + i
        long = 1.8 if i % 5 == 0 else 0.9
        m.box(6.2, y, 7.1, 6.2 + long, y + 0.36, 7.3, ink)
        m.box(6.2, y, 8.7, 6.2 + long, y + 0.36, 8.9, ink)
    m.box(3, 4, 7.2, 13, 5, 8.8, paper)
    m.bar(3, 5, 8, 9.6, 0.7, 1.6, paper)
    m.box(3, 4.2, 7.1, 13, 4.6, 8.9, ink)
    m.box(7.4, -7, 7.4, 8.6, -6, 8.6, red, glow=True)


@model('scratching_knife', grip=(8, 2), motion='dagger')
def scratching_knife(m):
    """A craft knife with a slanted blade and an eraser for a pommel. The handle is ruled down one side in red."""
    m.box(7, -3, 7, 9, 8, 9, lead)
    m.box(8.8, -2, 7.4, 9.2, 7, 8.6, red)
    m.box(6.8, -6, 6.8, 9.2, -3, 9.2, chalk)
    m.box(6.7, -3.4, 6.7, 9.3, -2.8, 9.3, 'steel')
    m.box(6.6, 8, 6.6, 9.4, 10, 9.4, 'steel')
    m.ribbon([(8, 10), (8.4, 14), (9.2, 18), (10.2, 21)], 2.6, 0.5, 0.5, 'steel', edge=paper)
    m.box(7.6, 10.4, 7.5, 8.4, 11.2, 8.5, glow, glow=True)


@model('inkwell', grip=(8, 0), motion='hammer')
def inkwell(m):
    """A cut glass inkwell on a black handle, full of ink, with a pen still standing in it."""
    haft(m, -8, 12, 1.8, 'wood_charred', red, [(-7, -5), (3, 4)])
    m.box(2.6, 12, 2.6, 13.4, 13, 13.4, 'brass')
    m.box(3, 13, 3, 13, 21, 13, 'glass')
    m.box(4.2, 13.4, 4.2, 11.8, 19.6, 11.8, ink)
    for x, z in ((3, 3), (12.4, 3), (3, 12.4), (12.4, 12.4)):
        m.box(x, 13, z, x + 0.6, 21, z + 0.6, paper)
    m.cone(8, 21, 23.4, 4.4, 2.2, 'glass', steps=2)
    m.box(6.6, 23.4, 6.6, 9.4, 24.6, 9.4, 'brass')
    m.bar(8, 22, 10.6, 29, 0.5, 0.5, ink)
    m.ribbon([(10.2, 25), (12.2, 27.2), (12, 29.4), (10.8, 30.4)], 1.8, 0.4, 0.3, paper)
    m.box(7.6, 15, 7.6, 8.4, 17, 8.4, glow, glow=True)


@model('red_pencil', grip=(8, 2), motion='staff')
def red_pencil(m):
    """A red pencil as tall as you, sharpened to a long point, with the eraser worn down to the metal at the other end."""
    m.cone(8, -12, 22, 2.1, 2.1, red, steps=1, facets=6)
    for y in (-2, 6, 14):
        m.cone(8, y, y + 0.4, 2.2, 2.2, ink, steps=1, facets=6)
    m.cone(8, 22, 28.6, 2.1, 0.7, 'wood_birch', steps=3, facets=6)
    m.cone(8, 28.6, 31, 0.7, 0.1, lead, steps=2, facets=6)
    m.cone(8, -14, -12, 2.3, 2.3, 'steel', steps=1)
    m.cone(8, -15, -14, 2.0, 2.0, chalk, steps=1)
    m.box(7.5, 30, 7.5, 8.5, 31, 8.5, glow, glow=True)
    m.box(9.8, 0, 7.6, 10.4, 10, 8.4, 'gold')


bow('tracing_bow', paper, ink, lead, accent=red, glow=glow, length=34, style='recurve', string='black_wool')
pickaxe('graphite_pick', lead, 'wood_birch', red, accent=ink, length=22, style='straight')
toolaxe('guillotine_axe', 'steel', ink, red, accent=paper, length=21, style='broad')
shovel('blotting_spade', paper, ink, lead, length=24, style='square')
hoe('margin_hoe', 'steel', 'wood_birch', red, length=24, style='hoe')
fishing_rod('line_rod', 'wood_birch', ink, lead, accent=red, length=34, style='plain')


@model('rubber_crumb', kind='block')
def rubber_crumb(m):
    m.box(4, 1, 5, 11, 4, 10, chalk)
    m.box(4, 3.2, 5, 6, 4, 10, lead)
    m.box(11.4, 1, 6, 12.6, 2, 7, chalk)
    m.box(12.8, 1, 9, 13.6, 1.8, 9.8, chalk)
    m.box(7, 4, 7, 9, 4.4, 8, glow, glow=True)


@model('margin_note', kind='block')
def margin_note(m):
    m.box(3, 1, 3, 13, 1.6, 13, paper)
    m.box(5, 1.6, 3, 5.6, 1.8, 13, red)
    for z in (5, 7, 9, 11):
        m.box(6.4, 1.6, z, 12, 1.75, z + 0.4, ink)
    m.box(9, 1.6, 3, 13, 4.6, 3.6, paper)
    m.box(11, 1.8, 6, 12, 2.2, 7, glow, glow=True)


@model('last_eraser', kind='block')
def last_eraser(m):
    m.box(3, 1, 5, 12, 5, 11, chalk)
    m.box(6, 0.8, 4.8, 12.2, 5.2, 11.2, ink)
    m.box(6, 3, 4.6, 12.2, 3.6, 11.4, red)
    m.box(3, 1, 5, 4, 2, 11, lead)
    m.box(4, 5, 7, 5, 5.4, 9, glow, glow=True)


icons('linework', main=paper, trim=ink, dark='coal', accent=red, lit=glow, helm='helm', face='none', top='stem', arms='pads', front='plate', legs='full', boots='tall')


@armor('linework')
def linework(s):
    """White plates with every edge inked, a smooth blank helm with a face drawn on it, a red pencil behind the ear and on the back
    a pair of folded paper wings, creased where somebody made them into a plane."""
    s.ramp('paper', ['FFFFFF', 'F0EEE8', 'D8D6D0', 'B4B2AC'], 'WwvV')
    s.ramp('ink', ['3A3A42', '1C1C22', '08080C'], 'KkN')
    s.ramp('red', ['F06060', 'C8282C', '7A1418'], 'RrX')
    s.ramp('lead', ['A0A0AA', '6E6E78'], 'Gg')
    h = s.head
    h.map('f', ['kkkkkkkk', 'kWWWWWRk', 'kWkWWkRk', 'kWWWWWwk', 'kWWWkWwk', 'kWkkkWwk', 'kwwwwwvk', 'kkkkkkkk'])
    h.map('r', ['kkkkkkkk', 'kWWWWWwk', 'kWkWkWwk', 'kWWWWWwk', 'kWWkWWwk', 'kWWWWWwk', 'kwwwwwvk', 'kkkkkkkk'])
    h.map('l', ['kkkkkkkk', 'kWWWWWwk', 'kWwkWkWk', 'kWWWWWwk', 'kWWkWWwk', 'kWWWWWwk', 'kwwwwwvk', 'kkkkkkkk'])
    h.map('b', ['kkkkkkkk', 'kWkWkWkk', 'kkWkWkWk', 'kWkWkWkk', 'kkWkWkWk', 'kWkWkWkk', 'kkwkwkwk', 'kkkkkkkk'])
    h.map('t', ['kkkkkkkk', 'kWWWWWwk', 'kWWWWWwk', 'kWWGGWwk', 'kWWGGWwk', 'kWWWWWwk', 'kwwwwwvk', 'kkkkkkkk'])
    # The red pencil tucked behind the right ear and the tip of it showing on the left.
    s.hat.map('r', ['........', '........', 'XRRRRRGN', 'rrrrrrGg', '........', '........', '........', '........'])
    s.hat.map('l', ['........', '........', 'N.......', 'g.......', '........', '........', '........', '........'])
    b = s.body
    b.map('f', ['kkkkkkkk', 'kWWwkWWk', 'kWWwkWwk', 'kwwvkwvk', 'kkkkkkkk', 'kWWWWWwk', 'kWRRRWwk', 'kRWWWRwk', 'kWRRRwvk', 'kkkkkkkk', 'kWwkkWwk', 'kkkkkkkk'])
    b.map('b', ['kkkkkkkk', 'kWkWkWkk', 'kkWkWkWk', 'kWkWkWkk', 'kkkkkkkk', 'kWWWWWwk', 'kWWWWWwk', 'kwwwwwvk', 'kkkkkkkk', 'kWkWkWkk', 'kkWkWkWk', 'kkkkkkkk'])
    for face in 'rl':
        b.map(face, ['kkkk', 'kWwk', 'kWwk', 'kwvk', 'kkkk', 'kWwk', 'kWwk', 'kwvk', 'kkkk', 'kWwk', 'kwvk', 'kkkk'])
    b.map('t', ['kkkkkkkk', 'kWWWWWwk', 'kwwwwwvk', 'kkkkkkkk'])
    a = s.arm
    a.map('f', ['kkkk', 'kWWk', 'kWwk', 'kkkk', 'kWwk', 'kwvk', 'kkkk', 'kWwk', 'kWwk', 'kkkk', 'kGgk', 'kkkk'])
    a.map('r', ['kkkk', 'kWRk', 'kRWk', 'kkkk', 'kWwk', 'kwvk', 'kkkk', 'kWwk', 'kWwk', 'kkkk', 'kGgk', 'kkkk'])
    a.copy('f', 'b')
    a.copy('f', 'l')
    a.map('t', ['kkkk', 'kWwk', 'kwvk', 'kkkk'])
    w = s.waist
    for face, rows in (('f', ['kkkkkkkk', 'kWWwwWWk', 'kwwvvwwk', 'kkkkkkkk', 'kWwkkWwk', 'kkkkkkkk']), ('b', ['kkkkkkkk', 'kWkWkWkk', 'kkWkWkWk', 'kkkkkkkk', 'kWwkkWwk', 'kkkkkkkk'])):
        w.map(face, rows, y=6)
    w.map('r', ['kkkk', 'kWwk', 'kwvk', 'kkkk', 'kWwk', 'kkkk'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    for face in 'frbl':
        g.map(face, ['kkkk', 'kWwk', 'kWwk', 'kwvk', 'kkkk', 'kRrk', 'kkkk', 'kWwk', 'kWwk', 'kwvk', 'kkkk', '.kk.'])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['kkkk', 'kWwk', 'kRrk', 'kWwk', 'kkkk', 'NNNN'], y=6)
    f.map('u', ['NNNN', 'NkkN', 'NkkN', 'NNNN'])
    wings(s, 'paper', 'wing', lining='paper', edge='ink')
    k = s.wing
    shape = copykit.armor_tool.WING_SHAPES['wing']
    for face in 'bf':
        sheet = []
        for y in range(20):
            row = []
            for x in range(10):
                sx = x if face == 'b' else 9 - x
                if shape[y][sx] != '#':
                    row.append('_')
                elif y == 0 or sx == 0 or sx + 1 < 10 and shape[y][sx + 1] != '#' or sx == 9:
                    row.append('k')
                elif sx == min(8, y // 2 + 1) or y > 5 and sx == min(8, (y - 6) // 3 + 5):
                    row.append('N' if face == 'b' else 'v')
                else:
                    row.append('W' if (sx + y) % 6 else 'w')
            sheet.append(''.join(row))
        k.map(face, sheet)
    k.map('b', ['_RRRr_____'], y=3)


@humanoid('blank_scribbler')
def blank_scribbler(s):
    """Somebody drawn by going round and round until they looked done. Black scribble on white, with no face to speak of."""
    s.ramp('paper', ['FFFFFF', 'E8E6E0', 'C8C6C0'], 'WwV')
    s.ramp('ink', ['2A2A32', '0E0E12'], 'Kk')
    s.cover('paper')
    for part, wide in ((s.body, 8), (s.leg, 4), (s.arm, 4), (s.foot, 4), (s.waist, 8)):
        for face in 'frbl':
            w = wide if face in 'fb' else 4
            for y in range(6 if part is s.foot else 0, 12):
                for x in range(w):
                    if (x * 3 + y * 2) % 7 in (0, 1) or (x * 5 - y) % 9 == 0:
                        part.put(face, x, y, 'k' if (x + y) % 3 else 'K')
    s.head.shade('paper')
    for face in 'frbl':
        s.head.map(face, ['KkKkkKkK', 'kWWkkWWk', 'KkWWWWkK', 'WkkWWkkW', 'kKkkkkKk', 'WWkKKkWW', 'kkKWWKkk', 'KkkkkkkK'])
    s.head.rect('f', 2, 3, 3, 4, 'W').rect('f', 5, 3, 6, 4, 'W')
    k = s.kit
    for i, (x, y, a) in enumerate(((-2, 9, 20), (1.5, 9.4, -35), (0, 10.2, 70), (-1, 8.6, -10), (2.6, 8.8, 45))):
        k.at(x, y - 4, 0, 7, 0.6, 0.6, '16161C', rot=('z', a))
        k.at(0, y - 3.7, x * 0.6, 0.6, 0.6, 6.4, '2A2A32', rot=('x', a))
    k.at(0, -1.4, 4.3, 3, 0.5, 0.4, '0E0E12')


@humanoid('blank_outline')
def blank_outline(s):
    """A person who was only ever outlined. White inside every line, the lines in ink and a head that is just its edges."""
    s.ramp('paper', ['FFFFFF', 'F0EEE8', 'D8D6D0'], 'WwV')
    s.ramp('ink', ['1C1C22', '08080C'], 'Kk')
    s.cover('paper')
    for part, wide in ((s.body, 8), (s.arm, 4), (s.leg, 4), (s.foot, 4), (s.waist, 8)):
        for face in 'frbl':
            w = wide if face in 'fb' else 4
            for y in range(6 if part is s.foot else 0, 12):
                for x in range(w):
                    part.put(face, x, y, 'K' if x in (0, w - 1) or y in (0, 11) else 'W' if (x + y) % 5 else 'w')
    s.body.vline('f', 4, 2, 12, 'K').dots('f', 'K', (2, 4), (6, 4))
    s.head.shade('paper')
    for face in 'frbl':
        s.head.map(face, ['KKKKKKKK', 'K......K', 'K......K', 'K......K', 'K......K', 'K......K', 'K......K', 'KKKKKKKK'])
    s.head.map('t', ['KKKKKKKK'] + ['K......K'] * 6 + ['KKKKKKKK'])
    k = s.kit
    t, r = 0.5, 4.3
    for x in (-r, r):
        for z in (-r, r):
            k.at(x, 0, z, t, 8.6, t, '0C0C10')
    for y in (-4.3, 4.3):
        for x in (-r, r):
            k.at(x, y, 0, t, t, 8.6, '0C0C10')
        for z in (-r, r):
            k.at(0, y, z, 8.6, t, t, '0C0C10')
    k.at(0, 0, 0, 8.2, 8.2, 8.2, 'F4F2EC')
    k.at(-1.6, 1, r, 0.8, 0.8, 0.3, '0C0C10').at(1.6, 1, r, 0.8, 0.8, 0.3, '0C0C10').at(0, -1.6, r, 2.4, 0.4, 0.3, '0C0C10')


@humanoid('blank_corrector')
def blank_corrector(s):
    """The one who goes round with the red pencil. Grey coat, red sleeve guards, a red eyeshade and a pencil behind each ear."""
    s.ramp('coat', ['8A8A92', '60606A', '3E3E46', '24242A'], 'CcdD')
    s.ramp('red', ['F06060', 'C8282C', '7A1418'], 'RrX')
    s.ramp('skin', ['E8E2DA', 'C8C0B6', '9A9088'], 'Hhj')
    s.cover('coat')
    s.body.vline('f', 3, 0, 12, 'D').vline('f', 4, 0, 12, 'D').dots('f', 'R', (2, 2), (5, 2))
    s.body.rect('f', 1, 6, 2, 8, 'r')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['____', '____', '____', '____', 'RRRR', 'rrrr', 'rrrr', 'XXXX', '____', '____', 'HHHH', 'hhhh'])
    s.head.shade('skin')
    s.head.rect('f', 0, 0, 8, 2, 'D').rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 6, 'j')
    s.leg.shade('coat', tone=2)
    k = s.kit
    k.at(0, 4.2, 5.6, 9, 0.5, 3.6, 'C8282C', rot=('x', -12))
    k.at(0, 4.4, 0, 9, 0.8, 9, 'C8282C')
    for x in (-4.4, 4.4):
        k.at(x, 1, 0, 0.6, 0.6, 7, 'C8282C')
        k.at(x, 1, 3.8, 0.6, 0.6, 0.8, '3A3A42')


def ink_edges(t, x0, y0, z0, x1, y1, z1, role='ink'):
    """The twelve edges of a box, as somebody would draw it."""
    for y in (y0, y1):
        t.fill(x0, y, z0, x1, y, z0, role).fill(x0, y, z1, x1, y, z1, role).fill(x0, y, z0, x0, y, z1, role).fill(x1, y, z0, x1, y, z1, role)
    for x in (x0, x1):
        for z in (z0, z1):
            t.fill(x, y0, z, x, y1, z, role)
    return t


s = c.build('blank_sketch_house', (21, 15, 19), 'a house the page drew for itself and never finished; the walls are filled in only as high as the pencil got; the people it drew for it were never filled in at all',
            paper='cc:blank_paper', ink='cc:drawn_ink', pencil='cc:pencil_mark', hatch='cc:cross_hatch', red='red_concrete', redline='red_carpet', dot='black_carpet', sheet='white_carpet',
            quartz='smooth_quartz', pillar='quartz_pillar[axis=y]', rod='end_rod[facing=up]', candle='white_candle[candles=3,lit=true]', lamp='lantern[hanging=true]',
            bed='white_bed[facing=north,part=foot]', bed2='white_bed[facing=north,part=head]', shelf='bookshelf', crate='barrel[facing=up]', loom='cartography_table',
            stairs='quartz_stairs[facing=east]', slab='smooth_quartz_slab[type=top]', fence='nether_brick_fence', pane='glass_pane', stack='snow[layers=3]')
s.fill(0, 0, 0, 20, 0, 18, ['paper', 'paper', 'paper', 'pencil']).fill(3, 0, 3, 17, 0, 15, ['quartz', 'paper'])
# The walls are filled in from the ground up, each to the height the pencil reached on that side, the rest left as outline.
for x in range(3, 18):
    s.fill(x, 1, 3, x, 1 + (x * 7 % 4) + (2 if x < 9 else 0), 3, ['paper', 'paper', 'hatch'])
    s.fill(x, 1, 15, x, 1 + (x * 5 % 3), 15, 'paper')
for z in range(3, 16):
    s.fill(3, 1, z, 3, 5 - (z % 3 == 0), z, ['paper', 'hatch', 'paper'])
    s.fill(17, 1, z, 17, 1 + (z * 3 % 2), z, 'paper')
ink_edges(s, 3, 0, 3, 17, 7, 15)
s.fill(9, 1, 3, 11, 4, 3, 'air').fill(9, 5, 3, 11, 5, 3, 'ink').fill(8, 1, 3, 8, 5, 3, 'ink').fill(12, 1, 3, 12, 5, 3, 'ink')
s.fill(5, 3, 3, 6, 4, 3, 'pane').fill(14, 3, 3, 15, 4, 3, 'pane').fill(3, 3, 8, 3, 4, 10, 'pane')
# The roof is only its lines, and the ridge was drawn twice because the first one was crooked.
for i in range(7):
    s.set(3 + i, 8 + i, 3, 'ink').set(17 - i, 8 + i, 3, 'ink').set(3 + i, 8 + i, 15, 'ink').set(17 - i, 8 + i, 15, 'ink')
s.fill(10, 14, 3, 10, 14, 15, 'ink').fill(9, 14, 4, 9, 13, 14, 'pencil')
for z in (7, 11):
    for i in range(7):
        s.set(3 + i, 8 + i, z, 'pencil').set(17 - i, 8 + i, z, 'pencil')
s.fill(1, 1, 1, 1, 1, 17, 'dot').fill(19, 1, 1, 19, 1, 17, 'dot')
# Inside: furniture drawn as boxes, a bed made up in white and a red ring on the floor round the one thing that is finished.
ink_edges(s, 5, 1, 10, 8, 2, 12).fill(6, 2, 11, 7, 2, 11, 'slab')
s.set(5, 1, 13, 'bed').set(5, 1, 14, 'bed2').fill(13, 1, 14, 16, 2, 14, 'shelf').set(16, 1, 12, 'crate').set(16, 1, 11, 'loom')
s.set(9, 1, 11, 'stairs').set(10, 1, 8, 'candle').set(14, 1, 5, 'stack').set(15, 1, 5, 'stack').set(15, 1, 6, 'stack')
for x, z in ((12, 9), (13, 8), (14, 9), (13, 10), (12, 8), (14, 10), (12, 10), (14, 8)):
    s.set(x, 1, z, 'redline')
s.set(13, 1, 9, 'pillar').set(13, 2, 9, 'rod')
s.set(7, 6, 9, 'lamp').set(13, 6, 9, 'lamp').set(10, 1, 2, 'rod').set(2, 1, 9, 'rod')
s.litter(4, 4, 16, 14, 'sheet', 0.05)
# A tree out front, the way a child would put one in: a stick and a scribble.
s.fill(18, 1, 1, 18, 6, 1, 'ink').ball(18, 8, 1, 2.2, ['ink', 'pencil', 'ink'], hollow=0.9)
s.loot(15, 1, 13, 'west').stand(8, 1, 6, yaw=200, look='linework')
s.note(11, 1, 12, 'Pinned Over the Bed', 'Somebody drew this house and put me in it. I would like to say thank you.',
       'They did not draw a kitchen. I have looked.\n\nThey did not draw a face on me either. I have asked the mirror and it does not know.', facing='south')

r = c.build('blank_reading_room', (23, 14, 19), 'the listening post that went blank: the instruments ran on until there was nothing left to read and the clerks kept filing the empty pages',
            paper='cc:blank_paper', ink='cc:drawn_ink', pencil='cc:pencil_mark', hatch='cc:cross_hatch', red='red_concrete', redline='red_carpet', sheet='white_carpet', dot='black_carpet',
            stone='polished_blackstone', brick='polished_blackstone_bricks', calcite='calcite', quartz='smooth_quartz', frame='stripped_dark_oak_log[axis=y]', beam='stripped_dark_oak_log[axis=x]',
            drum='stripped_birch_log[axis=x]', desk='dark_oak_slab[type=top]', leg='dark_oak_fence', seat='dark_oak_stairs[facing=south]', crate='barrel[facing=up]', crate2='barrel[facing=east]',
            lamp='lantern', lamp2='lantern[hanging=true]', bars='iron_bars', stack='snow[layers=4]', stack2='snow[layers=2]', mast='lightning_rod', rod='end_rod[facing=up]', pane='glass_pane',
            roof='polished_blackstone_slab[type=bottom]')
r.fill(0, 0, 0, 22, 0, 18, ['paper', 'paper', 'pencil', 'hatch'])
r.fill(2, 0, 2, 16, 0, 16, ['quartz', 'calcite', 'quartz'])
r.walls(2, 1, 2, 16, 6, 16, ['paper', 'paper', 'hatch', 'calcite'])
r.fill(2, 1, 2, 16, 1, 2, 'brick').fill(2, 1, 16, 16, 1, 16, 'brick').fill(2, 1, 2, 2, 1, 16, 'brick').fill(16, 1, 2, 16, 1, 16, 'brick')
for x in (2, 9, 16):
    r.fill(x, 1, 2, x, 7, 2, 'frame').fill(x, 1, 16, x, 7, 16, 'frame')
for z in (2, 9, 16):
    r.fill(2, 1, z, 2, 7, z, 'frame').fill(16, 1, z, 16, 7, z, 'frame')
r.fill(2, 7, 2, 16, 7, 2, 'beam').fill(2, 7, 16, 16, 7, 16, 'beam').fill(2, 8, 2, 16, 8, 16, 'roof').fill(3, 8, 3, 15, 8, 15, 'stone')
for i in range(6):
    r.fill(2 + i, 9 + i, 2, 2 + i, 9 + i, 16, 'pencil' if i % 2 else 'ink').fill(16 - i, 9 + i, 2, 16 - i, 9 + i, 16, 'ink' if i < 3 else 'pencil')
r.fill(9, 14, 2, 9, 14, 16, 'ink')
for i in range(5):
    r.fill(3 + i, 9, 16, 15 - i, 9 + i, 16, 'hatch')
r.fill(12, 9, 3, 14, 13, 5, 'brick').fill(12, 14, 3, 14, 14, 5, 'roof')
r.fill(8, 1, 2, 10, 3, 2, 'air').fill(4, 3, 2, 6, 4, 2, 'pane').fill(12, 3, 2, 14, 4, 2, 'pane').fill(16, 3, 6, 16, 4, 12, 'pane')
# The chart recorder: a drum of paper with the pen still on it, and the trace it has drawn run out across the floor, flat.
r.fill(4, 2, 12, 8, 2, 12, 'drum').fill(4, 1, 11, 8, 1, 13, 'stone').set(6, 3, 12, 'bars').set(6, 4, 12, 'redline')
r.fill(9, 1, 12, 15, 1, 12, 'sheet').fill(3, 1, 13, 3, 1, 15, 'sheet')
r.fill(9, 0, 12, 21, 0, 12, 'ink').fill(17, 1, 12, 17, 1, 12, 'air').fill(17, 0, 11, 21, 0, 13, ['paper', 'pencil'])
r.fill(17, 0, 12, 21, 0, 12, 'ink')
# Files: every drawer full and every page in them the same.
for x in range(4, 9):
    r.set(x, 1, 3, 'crate2').set(x, 2, 3, 'crate2')
r.set(4, 3, 3, 'stack').set(5, 3, 3, 'stack2').set(14, 1, 3, 'crate').set(15, 1, 3, 'crate').set(15, 2, 3, 'crate')
r.fill(11, 1, 6, 14, 1, 7, 'desk').set(11, 0, 6, 'stone').set(12, 1, 8, 'seat').set(13, 2, 6, 'lamp').set(11, 2, 7, 'stack2')
r.litter(3, 4, 15, 15, 'sheet', 0.06).litter(3, 4, 15, 15, 'stack2', 0.02, seed=2)
r.set(9, 6, 9, 'lamp2').set(5, 6, 6, 'lamp2')
# The mast outside, drawn in pencil to the top, where the pencil gave up.
r.fill(19, 1, 4, 19, 12, 4, 'beam').fill(19, 1, 4, 19, 6, 4, 'frame').fill(19, 7, 4, 19, 12, 4, 'pencil').set(19, 13, 4, 'mast')
r.line((19, 10, 4), (21, 1, 1), 'ink').line((19, 10, 4), (17, 1, 1), 'pencil').set(21, 1, 8, 'rod').set(0, 1, 17, 'rod')
r.loot(14, 1, 15, 'west').loot(4, 1, 6, 'east', kind='barrel')
r.note(12, 1, 10, 'Reading Log', 'Day 1. Ground, sky, weather, signal. All normal.\nDay 6. Signal low.\nDay 9. Weather none. Sky white.',
       'Day 11. Ground none.\nDay 12. Filed the page as read. It was blank. They want everything filed.', 'Day 14. The page is drawing the hut. It has got the door wrong. We use its door now.', facing='north')

t = c.build('blank_pencil_tower', (17, 36, 17), 'a watch tower drawn from the ground up; the bottom is stone, the middle is only its lines and the top is pencil nobody has gone over yet',
            paper='cc:blank_paper', ink='cc:drawn_ink', pencil='cc:pencil_mark', hatch='cc:cross_hatch', red='red_concrete', calcite='calcite', quartz='smooth_quartz', brick='quartz_bricks',
            stair='quartz_stairs[facing=south]', stair2='quartz_stairs[facing=north]', stair3='quartz_stairs[facing=east]', stair4='quartz_stairs[facing=west]', ladder='ladder[facing=north]',
            lamp='lantern', rod='end_rod[facing=up]', crate='barrel[facing=up]', sheet='white_carpet', bars='iron_bars', pane='glass_pane', bell='bell[attachment=ceiling]')
t.fill(0, 0, 0, 16, 0, 16, ['paper', 'paper', 'pencil']).disc(8, 0, 8, 7, ['quartz', 'calcite'])
for y in range(1, 13):
    t.disc(8, y, 8, 6, ['brick', 'brick', 'calcite', 'hatch'], inner=6)
    if y % 4 == 0:
        t.disc(8, y, 8, 6, 'ink', inner=6)
t.disc(8, 12, 8, 5.4, 'quartz').fill(8, 12, 9, 8, 12, 13, 'air')
t.fill(7, 1, 2, 9, 3, 2, 'air').fill(7, 4, 2, 9, 4, 2, 'ink').fill(14, 6, 7, 14, 7, 9, 'pane').fill(2, 6, 7, 2, 7, 9, 'pane')
# A stair round the inside to the first floor.
for i, (x, z, role) in enumerate(((11, 4, 'stair3'), (12, 5, 'stair3'), (13, 7, 'stair'), (13, 9, 'stair'), (12, 11, 'stair4'), (11, 12, 'stair4'), (9, 13, 'stair2'), (8, 13, 'stair2'))):
    t.set(x, 1 + i, z, role).fill(x, 1, z, x, i, z, 'calcite')
t.fill(8, 9, 13, 8, 12, 13, 'ladder')
# Above the first floor only its outline: rings of ink every fourth course and posts between them.
for y in range(13, 26):
    if y % 4 == 0 or y == 25:
        t.disc(8, y, 8, 6, 'ink', inner=6)
    for a in range(0, 360, 45):
        t.set(8 + 6 * math.cos(math.radians(a)), y, 8 + 6 * math.sin(math.radians(a)), 'ink')
t.disc(8, 25, 8, 5.4, 'paper').fill(8, 13, 13, 8, 24, 13, 'ladder').fill(8, 25, 13, 8, 25, 13, 'air')
# The lamp room at the top, in pencil, the pencil getting fainter: lines stop part way round.
for y in range(26, 34):
    for a in range(0, 360 - (y - 26) * 30, 20):
        t.set(8 + 5 * math.cos(math.radians(a)), y, 8 + 5 * math.sin(math.radians(a)), 'pencil')
t.arc(8, 33, 8, 5, 0, 180, 'pencil', axis='z').arc(8, 33, 8, 5, 0, 140, 'pencil', axis='x').disc(8, 33, 8, 5, 'pencil', inner=5).set(8, 30, 8, 'bell').set(8, 29, 8, 'rod').set(8, 26, 8, 'lamp')
t.set(5, 13, 8, 'lamp').set(11, 1, 8, 'lamp').set(2, 1, 1, 'rod').set(14, 1, 15, 'rod').set(4, 1, 4, 'crate').litter(3, 3, 13, 13, 'sheet', 0.05)
t.loot(5, 1, 10, 'east').loot(10, 26, 6, 'north')
t.note(4, 1, 7, 'Watch Book', 'Kept watch from the top until the top was not there. Came down a floor.',
       'Kept watch from the middle until the middle was only lines. You can see a long way through lines. There is nothing out there to see.', 'Watching from the door now.', facing='east')

d = c.build('blank_drafting_table', (53, 24, 53), 'the drafting board where the First Draft was drawn; the instruments are still lying where they were put down and the way down is in the sharpener',
            paper='cc:blank_paper', ink='cc:drawn_ink', pencil='cc:pencil_mark', hatch='cc:cross_hatch', red='red_concrete', redwool='red_wool', steel='iron_block', steel2='heavy_core',
            wood='stripped_birch_log[axis=x]', woodz='stripped_birch_log[axis=z]', lead='polished_blackstone', crumb='white_concrete', smudge='light_gray_concrete', board='dark_oak_planks',
            boardedge='stripped_dark_oak_log[axis=x]', boardedgez='stripped_dark_oak_log[axis=z]', rod='end_rod[facing=up]', lamp='lantern', shaving='birch_trapdoor[half=bottom]', glow='sea_lantern')
d.fill(0, 0, 0, 52, 0, 52, 'board').fill(0, 0, 0, 52, 0, 0, 'boardedge').fill(0, 0, 52, 52, 0, 52, 'boardedge').fill(0, 0, 0, 0, 0, 52, 'boardedgez').fill(52, 0, 0, 52, 0, 52, 'boardedgez')
d.fill(3, 0, 3, 49, 0, 49, 'paper')
for i in range(3, 50, 6):
    d.fill(i, 0, 3, i, 0, 49, 'pencil').fill(3, 0, i, 49, 0, i, 'pencil')
d.fill(3, 0, 3, 49, 0, 3, 'ink').fill(3, 0, 49, 49, 0, 49, 'ink').fill(3, 0, 3, 3, 0, 49, 'ink').fill(49, 0, 3, 49, 0, 49, 'ink')
# The T-square along the left edge and its head hooked over the board.
d.fill(5, 1, 6, 7, 1, 46, 'steel').fill(5, 1, 6, 5, 1, 46, 'ink').fill(1, 1, 4, 4, 3, 10, 'steel').fill(1, 1, 4, 1, 3, 10, 'ink')
# The set square stood on its edge, a triangle of ink with paper in it.
for i in range(15):
    d.fill(34 + i, 1, 8, 34 + i, 15 - i, 8, 'paper' if 0 < i < 14 and i < 14 - 1 else 'ink')
    d.set(34 + i, 15 - i, 8, 'ink')
d.fill(34, 1, 8, 34, 15, 8, 'ink').fill(34, 1, 8, 48, 1, 8, 'ink').fill(38, 4, 8, 41, 7, 8, 'air')
# The compass, stood up like a pair of legs, one pointed and one with a stub of red lead.
d.line((12, 16, 36), (9, 1, 38), 'steel', thick=0.6).line((12, 16, 36), (16, 1, 33), 'steel', thick=0.6).set(16, 1, 33, 'red').set(16, 2, 33, 'red')
d.ball(12, 17, 36, 1.3, 'lead').set(12, 19, 36, 'rod')
d.arc(12, 1, 36, 6, 0, 280, 'pencil', axis='y')
# The pencil, laid down across the board, and the curls it shed when it was sharpened.
d.line((14, 2, 18), (40, 2, 30), 'redwool', thick=1.4).line((40, 2, 30), (44, 2, 32), 'wood', thick=1.0).line((44, 2, 32), (46, 2, 33), 'lead', thick=0.5)
d.line((10, 2, 16), (14, 2, 18), 'steel', thick=1.5).line((8, 2, 15), (10, 2, 16), 'crumb', thick=1.3)
for x, z in ((20, 40), (23, 42), (27, 39), (30, 43), (24, 37)):
    d.set(x, 1, z, 'shaving').set(x + 1, 1, z, 'shaving')
# The eraser, worn on one corner, and what came off it.
d.fill(36, 1, 36, 43, 4, 40, 'crumb').fill(36, 4, 36, 38, 4, 40, 'smudge').fill(36, 3, 36, 37, 4, 37, 'air')
d.litter(30, 30, 48, 48, 'smudge', 0.04).litter(30, 30, 48, 48, 'crumb', 0.03, seed=2)
# The sharpener over the way down: a block of steel with a hole in its side.
d.fill(22, 1, 44, 30, 7, 50, 'steel2').fill(22, 1, 44, 30, 7, 44, 'steel').fill(24, 2, 44, 28, 5, 48, 'air').fill(24, 1, 44, 28, 1, 48, 'ink').set(26, 6, 47, 'glow')
d.fill(23, 8, 45, 29, 8, 49, 'lead')
# Red marks: the corrections it was given.
for a in range(0, 360, 8):
    d.set(26 + 9 * math.cos(math.radians(a)), 0, 22 + 9 * math.sin(math.radians(a)), 'red')
d.line((20, 0, 16), (32, 0, 28), 'red').line((20, 0, 28), (32, 0, 16), 'red')
for x, z in ((4, 4), (48, 4), (4, 48), (48, 48), (26, 4)):
    d.set(x, 1, z, 'lamp')
d.loot(23, 1, 42, 'north').loot(29, 1, 42, 'north')
d.note(26, 1, 12, 'In the Margin, in Red', 'Too stiff. Arms wrong. Where is the face.\n\nAgain.', 'Better. Still no face.\n\nAgain.', 'Leave it. It is starting to draw back.', facing='south')
d.lair((26, 1, 26), (26, 2, 46))
