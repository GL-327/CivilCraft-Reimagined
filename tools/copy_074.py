"""Copy 74, Nursery: a playroom seen from the height of a toy. Crayon green, painted wood, the red of an old rug and tin gone soft at the edges, under a lamp somebody keeps meaning to switch off."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('74')
c.world(sky=0xF3DEB8, fog=0xEED8AE, clouds=0xFFF3DC, cloud_height=300, fog_end=280, stars=0.85, sunlight=0xFFE7BE, light=0x4A3A30, block_light=0xFFB878,
        music='minecraft:music.game', particle='white_ash', chance=0.002)
c.biome('crayon_lawn', grass=0x6CC04A, foliage=0x8ED05A, water=0x57A8E0, sky=0xF4E4BC, fog=0xF0DDB4, particle='wax_on', chance=0.002, temp=0.8)
c.biome('block_ranges', grass=0xE8C04A, water=0x4A7FD8, sky=0xF1D8B0, fog=0xEDD2A4, fog_end=240, particle='wax_off', chance=0.002, temp=0.7)
c.biome('rug_road', grass=0xC25A4A, water=0x4A6EC8, sky=0xF5DDB2, fog=0xF0D4A6, particle='white_ash', chance=0.003, temp=0.9)
c.biome('floorboards', grass=0xB89060, water=0x6A8AB8, sky=0xE8D0A8, fog=0xE2C89C, fog_end=260, particle='white_ash', chance=0.005, temp=0.6)

c.ground('crayon_turf', 'lines', 0x6CC04A, accent=0x3E9A32, second=0xA4DC62)
c.ground('block_paint', 'tile', 0xE8B048, accent=0xC04030, second=0x3860B8)
c.ground('rug_weave', 'weave', 0xB8483C, accent=0xE8C070, second=0x7A2A2C)
c.ground('floorboard', 'planks', 0xB88858, accent=0x7A5634, second=0xD0A874)
c.ore('waxstone', 0xF2D86A, 'drop', 'lump', 'bead', host='floorboard')
c.ore('buttonite', 0x56A8E8, 'ring', 'flakes', 'disc', host='block_paint')
c.ore('tin_soldier', 0xC4D0D8, 'star', 'shards', 'ingot', host='rug_weave')


def button_rows():
    """A round button with four holes and a cross of thread through them."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            d = math.hypot(x - 7.5, y - 8.0)
            ch = '.'
            if d <= 6.2:
                ch = '3' if d > 5.0 else '1' if d < 3.8 else '2'
                if x > 8 and y > 9 and d > 4.6:
                    ch = '4'
            if (x, y) in ((6, 6), (9, 6), (6, 9), (9, 9)):
                ch = 'k'
            if (x, y) in ((7, 7), (8, 8), (7, 8), (8, 7)) or (x, y) in ((6, 7), (7, 6), (9, 8), (8, 9), (8, 6), (9, 7), (6, 8), (7, 9)):
                ch = 'w'
            row += ch
        rows.append(row.rstrip('.'))
    return rows


c.icon('button_eye', 0xE0CCA0, button_rows(), k=0x2A1E1A, w=0xB8402E)
c.food('crustless_square', 'loaf', 0xF6E4B8, a=0xFFF6DC, b=0xD8B878, c=0x8A6A3A)
c.food('warm_milk', 'flask', 0xF8F2E4, a=0xFFFFFF, b=0xE8DCC4, c=0xA89878)

tin = c.mat('c74_tin', 'metal', 0xB4C2CC)
lacq = c.mat('c74_lacquer', 'enamel', 0xC0382E)
brass = c.mat('c74_brass', 'metal', 0xD8A848)
pine = c.mat('c74_pine', 'wood', 0xD8A860)
waxred = c.mat('c74_wax', 'clay', 0xD8423A)
felt = c.mat('c74_felt', 'cloth', 0x2C3A68)
plush = c.mat('c74_plush', 'cloth', 0xB88858)
paper = c.mat('c74_paper', 'satin', 0xF2EAD4)
cream = c.mat('c74_cream', 'enamel', 0xF6E4C0)
cobalt = c.mat('c74_cobalt', 'enamel', 0x3A68B8)
ink = c.mat('c74_ink', 'satin', 0x24242E)
glow = c.mat('c74_glow', 'energy', 0xFFE3A0)


@model('tin_sabre', grip=(8, 1), motion='greatsword')
def tin_sabre(m):
    """A parade sabre of painted tin. The blade bends a little where it was bent back, there is a winding key on the pommel and a tassel."""
    haft(m, -6, 5, 1.8, pine, lacq, [(-5, -3), (0, 2)], cap=brass)
    m.ring(8, -9.4, 2.0, 0.9, 0.9, brass, segs=10)
    m.box(7.6, -11.6, 7.6, 8.4, -9, 8.4, brass)
    m.box(4.4, 4.6, 7, 11.6, 5.8, 9, brass)
    m.ring(8, 5.6, 3.8, 1.0, 1.2, brass, plane='xz', segs=10)
    m.box(7.0, 6, 7.2, 9.0, 16, 8.8, tin)
    m.box(7.3, 16, 7.2, 9.5, 23, 8.8, tin, turn=('z', -4, (8, 16, 8)))
    m.box(7.8, 23, 7.3, 10.0, 27, 8.7, tin, turn=('z', -9, (8, 23, 8)))
    m.spike(9.0, 26.2, 10.6, 30.4, 2.0, tin, steps=3)
    m.box(7.5, 7, 8.8, 8.5, 20, 9.0, lacq)
    m.box(11.0, -2, 7.5, 11.8, 4.6, 8.5, lacq)
    m.box(10.8, -4.4, 7.3, 12.0, -2, 8.7, brass)


@model('crayon_lance', grip=(8, 6), motion='polearm')
def crayon_lance(m):
    """A crayon the length of a person, still in its paper, with the paper peeled back from a worn point and a heel gone flat from use."""
    m.box(6.6, -12, 6.6, 9.4, 21, 9.4, waxred)
    m.box(6.2, -6, 6.2, 9.8, 12, 9.8, paper)
    m.box(6.0, -2, 6.0, 10.0, 0, 10.0, lacq)
    m.box(6.0, 8, 6.0, 10.0, 10, 10.0, lacq)
    m.box(6.3, 12, 6.3, 9.7, 13, 9.7, paper, turn=('y', 14, (8, 12.5, 8)))
    m.box(6.2, 20, 6.2, 9.8, 21.4, 9.8, paper, turn=('y', 40, (8, 20.5, 8)))
    m.cone(8, 21, 31.6, 2.1, 0.25, waxred, steps=5, facets=8)
    m.box(7.6, 29, 7.6, 8.4, 31, 8.4, glow, glow=True)
    m.box(6.8, -13, 6.8, 9.2, -12, 9.2, waxred)
    m.box(9.6, 14, 7.2, 10.4, 15.4, 8.8, waxred)


bow('popgun_bow', lacq, pine, brass, accent=cobalt, glow=glow, length=34, style='curved', string='white_wool')


@model('bench_mallet', grip=(8, 0), motion='hammer')
def bench_mallet(m):
    """The mallet from a pound-the-pegs bench: a plain head with a painted cap on each end and a stripe, on a handle too short for the head."""
    haft(m, -8, 14, 1.7, pine, lacq, [(-7, -4)], cap=brass)
    m.box(1.6, 14, 5.2, 14.4, 21, 10.8, pine)
    m.box(0.6, 13.6, 4.8, 3.2, 21.4, 11.2, lacq)
    m.box(12.8, 13.6, 4.8, 15.4, 21.4, 11.2, cobalt)
    m.box(1.8, 16.6, 4.9, 14.2, 18.4, 11.1, brass)
    m.box(7.2, 21, 7.2, 8.8, 22.4, 8.8, brass)
    m.box(7.4, 11.6, 7.4, 8.6, 14, 8.6, ink)
    m.box(4.6, 21, 6.4, 6.4, 23, 9.6, lacq)
    m.box(9.8, 21, 6.4, 11.6, 23, 9.6, cobalt)


@model('music_box_wand', grip=(8, 2), motion='staff')
def music_box_wand(m):
    """A music box on a stick: the lid is open, a brass drum with its comb of teeth shows inside, and a tin dancer turns on the lid."""
    haft(m, -10, 12, 1.5, pine, brass, [(-9, -7), (3, 5)])
    m.box(2.6, 12, 4.6, 13.4, 19, 11.4, pine)
    m.box(2.2, 11.6, 4.2, 13.8, 12.8, 11.8, brass)
    m.box(3.6, 19, 5.4, 12.4, 19.8, 10.6, lacq)
    m.cone(8, 19.8, 24, 2.6, 2.6, brass, steps=3, facets=10, )
    m.box(4.6, 19.8, 9.4, 11.4, 21, 10.2, tin)
    m.box(3.0, 19, 4.4, 13.0, 27, 4.9, pine, turn=('x', -28, (8, 19, 4.6)))
    m.box(7.2, 24, 7.4, 8.8, 28, 8.6, tin)
    m.box(7.0, 28, 7.2, 9.0, 30, 8.8, paper)
    m.box(5.2, 24, 7.4, 10.8, 25, 8.6, paper)
    m.box(12.6, 13, 7.2, 15.2, 14.2, 8.8, brass)
    m.ring(16.2, 13.6, 1.6, 0.7, 0.7, brass, segs=8)
    m.box(7.4, 20.4, 7.4, 8.6, 23, 8.6, glow, glow=True)


pickaxe('winding_pick', tin, pine, brass, accent=lacq, length=22, style='straight')
toolaxe('plastic_axe', cobalt, 'wood_birch', brass, accent=paper, length=21, style='hatchet')
shovel('pail_spade', lacq, pine, brass, length=24, style='scoop')
hoe('sandbox_hoe', tin, 'wood_birch', brass, length=24, style='hoe')
fishing_rod('thread_rod', 'wood_bamboo', paper, brass, accent=glow, length=36, style='reel')


@model('night_light', kind='block')
def night_light(m):
    """A night-light with the plug still on it: a frosted shell, a warm bulb and two brass pins."""
    m.box(4.4, 1.6, 5.6, 11.6, 3.4, 10.4, cream)
    m.cone(8, 3.4, 12, 3.6, 2.2, cream, steps=5, facets=10)
    m.cone(8, 12, 13.4, 2.2, 1.0, brass, steps=2, facets=10)
    m.box(7.0, 4, 7.0, 9.0, 10, 9.0, glow, glow=True)
    m.box(6.2, 0, 7.6, 6.8, 1.6, 8.4, brass)
    m.box(9.2, 0, 7.6, 9.8, 1.6, 8.4, brass)


@model('loose_button', kind='block')
def loose_button(m):
    """A button that came off, with its thread still through it."""
    m.ring(8, 8, 4.6, 3.4, 1.4, cobalt, segs=14)
    for x, y in ((6.4, 6.4), (9.6, 6.4), (6.4, 9.6), (9.6, 9.6)):
        m.box(x - 0.5, y - 0.5, 8.5, x + 0.5, y + 0.5, 9.0, ink)
    m.box(6.2, 6.8, 9.0, 9.8, 7.2, 9.3, paper, turn=('z', 40, (8, 8, 9)))
    m.box(6.2, 6.8, 9.0, 9.8, 7.2, 9.3, paper, turn=('z', -40, (8, 8, 9)))
    m.box(10.4, 2, 7.6, 11.0, 6, 8.4, paper, turn=('z', 20, (10.6, 4, 8)))


@model('jack_in_the_box', kind='block')
def jack_in_the_box(m):
    """A box with a crank, the lid thrown back and a clown on a spring that has not finished swinging."""
    m.box(3, 1, 3, 13, 8, 13, lacq)
    m.box(2.6, 4, 2.6, 13.4, 5.4, 13.4, brass)
    m.box(3.4, 7.6, 3.4, 12.6, 8.4, 12.6, cobalt)
    m.box(2.8, 8, 2.8, 13.2, 9, 3.6, pine, turn=('x', -70, (8, 8, 3)))
    m.box(13, 3, 7, 15.4, 4.2, 9, brass)
    m.box(14.6, 3, 7, 15.4, 6.4, 9, ink)
    for i in range(5):
        m.box(6.6 + (i % 2) * 1.2, 8.4 + i * 1.5, 7, 8.6 + (i % 2) * 1.2, 9.4 + i * 1.5, 9, tin)
    m.box(5.6, 16, 5.6, 10.4, 20.8, 10.4, paper)
    m.cone(8, 20.8, 26, 2.6, 0.2, lacq, steps=3)
    m.box(7.2, 17.2, 4.8, 8.8, 18.6, 5.6, lacq)
    m.box(6.2, 18.8, 5.4, 6.8, 19.6, 5.7, ink)
    m.box(9.2, 18.8, 5.4, 9.8, 19.6, 5.7, ink)


@model('windup_guard_helmet', kind='worn', gui=ICON_VIEW)
def windup_guard_helmet(m):
    m.box(0.8, 2.6, 0.8, 15.2, 9.4, 15.2, tin)
    m.box(1.8, 9.0, 1.8, 14.2, 21.0, 14.2, ink)
    m.box(1.2, 20.6, 1.2, 14.8, 22.0, 14.8, ink)
    m.box(1.4, 11.2, 1.4, 14.6, 12.6, 14.6, brass)
    m.box(1.0, 8.2, -2.0, 15.0, 9.6, 1.0, ink)
    m.box(5.0, 13.4, 1.0, 11.0, 19.0, 1.7, brass)
    m.box(6.6, 15.0, 0.8, 9.4, 17.4, 1.2, lacq)
    m.box(7.2, 21.6, 7.2, 8.8, 23.4, 8.8, brass)
    m.crystal(8, 22.6, 30, 1.7, lacq, tip=0.4)
    m.box(1.0, 3.0, 4, 1.8, 8.4, 5.2, brass)
    m.box(14.2, 3.0, 4, 15.0, 8.4, 5.2, brass)


@model('windup_guard_chestplate', kind='worn', gui=ICON_VIEW)
def windup_guard_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, lacq)
    m.box(3.8, 2.4, 5.2, 12.2, 3.9, 10.8, brass)
    m.box(4.1, 3.6, 5.0, 5.3, 13.2, 5.5, paper, turn=('z', 38, (4.1, 3.6, 5)))
    m.box(10.7, 3.6, 5.0, 11.9, 13.2, 5.5, paper, turn=('z', -38, (11.9, 3.6, 5)))
    for y in (11.4, 9.4, 7.4, 5.4):
        m.box(7.4, y, 4.9, 8.6, y + 1.0, 5.4, brass)
    m.box(4, 3.0, 5.2, 12, 4.6, 5.6, ink)
    for x0, x1 in ((0.6, 4.2), (11.8, 15.4)):
        m.box(x0, 9.6, 4.8, x1, 14, 11.2, lacq)
        m.box(x0 - 0.2, 12.6, 4.6, x1 + 0.2, 14.4, 11.4, brass)
        m.box(x0, 8.4, 4.8, x1, 9.6, 11.2, paper)
    m.box(7.2, 6, 10.6, 8.8, 17, 11.6, brass)
    m.ring(8, 19.6, 3.0, 1.2, 1.0, brass, segs=12, zc=11.2)
    m.box(8.6, 6.2, 10.6, 10.6, 7.4, 11.6, brass)
    m.box(8.6, 8.8, 10.6, 10.6, 10.0, 11.6, brass)


icons('windup_guard', pieces=('leggings', 'boots'), main=cobalt, trim=brass, dark=ink, accent=paper, lit=glow, legs='full', boots='tall')


@armor('windup_guard')
def windup_guard(s):
    """A tin soldier who was painted in a hurry: a black shako with a red plume and a brass plate, a red tunic with two white belts crossed over it, blue trousers
    with a white stripe, and in the back a brass winding key as long as the body, set with its bow at the shoulders."""
    s.ramp('tin', ['F4F8FA', 'C8D2D8', '8E9CA8', '566470'], 'TtnN')
    s.ramp('red', ['E8584A', 'C0382E', '8A2220', '561414'], 'RrqQ')
    s.ramp('blue', ['4C7CC8', '3358A0', '223C78', '14264E'], 'UuyY')
    s.ramp('brass', ['FFE690', 'E4B84C', 'A87A24'], 'Bbm')
    s.ramp('white', ['FFFFFF', 'E6E4DC', 'BDBAB0'], 'WwZ')
    s.ramp('black', ['5A5A68', '3A3A46', '24242E', '14141A'], 'KkjJ')
    s.dot('P', 0xE88070)
    s.dot('E', 0xFFFFFF)

    h = s.head
    h.shade('tin')
    h.map('f', ['KkKKKKkK', 'KBbbbbBK', 'TTTTTTTT', 'TEJTTJET', 'TPTTTTPT', 'TKkkkkKT', 'tTTrrTTt', 'nBttttBn'])
    h.map('r', ['KkKkKkKk', 'KBbBbBbK', 'TTTTTTtn', 'TTTTTTtn', 'TTBBTTtn', 'TTTBTttn', 'TTTTTttn', 'nnnnnnnn'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['KkKkKkKk', 'KBbBbBbK', 'TTTTTTTT', 'TTTnnTTT', 'TTTnnTTT', 'TTTTTTTT', 'tttttttt', 'nnnnnnnn'])
    h.map('t', ['KKKKKKKK', 'KjjjjjjK', 'KjjRRjjK', 'KjRrrRjK', 'KjRrrRjK', 'KjjRRjjK', 'KjjjjjjK', 'KKKKKKKK'])
    s.hat.map('f', ['KkKKKKkK', 'KBbbbbBK', '........', '........', '........', '........', '........', '........'])
    s.hat.map('r', ['KkKkKkKk', 'KBbBbBbK', '........', '........', '........', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['KkKkKkKk', 'KBbBbBbK', '........', '........', '........', '........', '........', '........'])
    s.hat.map('t', ['KKKKKKKK', 'KjjjjjjK', 'KjjRRjjK', 'KjRrrRjK', 'KjRrrRjK', 'KjjRRjjK', 'KjjjjjjK', 'KKKKKKKK'])

    b = s.body
    b.shade('red')
    b.map('f', ['BmrrrrmB', 'rWrBBrWr', 'rrWBBWrr', 'rrrWWrrr', 'rrWrrWrr', 'rWrrrrWr', 'WrrrrrrW', 'KKKBBKKK', 'rrrrrrrr', 'rRrrrrRr', 'rrrrrrrr', 'qqqqqqqq'])
    b.map('b', ['BmrrrrmB', 'rWrrrrWr', 'rrWrrWrr', 'rrrWWrrr', 'rrrnTTnr', 'rrrTnnTr', 'rWrnTTnr', 'KKKKKKKK', 'rrrqqrrr', 'rrrqqrrr', 'rrrqqrrr', 'qqqqqqqq'])
    for face in 'rl':
        b.map(face, ['BmrB', 'rrrq', 'rrrq', 'rrrq', 'rrrq', 'rrrq', 'rrrq', 'KKKK', 'rrrq', 'rrrq', 'rrrq', 'qqqq'])
    b.map('t', ['BmBmBmBm', 'rrrrrrrr', 'rrrrrrrr', 'qqqqqqqq'])
    a = s.arm
    a.shade('red')
    for face in 'frbl':
        a.map(face, ['BbBm', 'RrrQ', 'RrrQ', 'RrrQ', 'rrrq', 'rrrq', 'WWWW', 'wwww', 'TTtt', 'TTtt', 'ttnn', 'nnnn'])
    a.map('t', ['BbBm', 'BmmB', 'BmmB', 'BbBm'])
    w = s.waist
    w.shade('red')
    for face in 'fb':
        w.map(face, ['KkkkkkkK', 'KKKBBKKK', 'KkkBBkkK', 'rrrrrrrr', 'rrrrrrrr', 'QQQQQQQQ'], y=6)
    w.map('r', ['KkkK', 'KKKK', 'KkkK', 'rrrq', 'rrrq', 'QQQQ'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('blue')
    for face in 'fb':
        g.map(face, ['KkkK'] + ['UuuY'] * 10 + ['yyYY'])
    for face in 'rl':
        g.map(face, ['KkkK'] + ['uWWy'] * 10 + ['yyYY'])
    f = s.foot
    f.shade('black')
    for face in 'frbl':
        f.map(face, ['WwwW', 'KkkK', 'KkkK', 'KkjK', 'jjjj', 'JJJJ'], y=6)
    f.map('f', ['WwwW', 'KBBK', 'KkkK', 'KkjK', 'jjjj', 'JJJJ'], y=6)
    f.map('u', ['JJJJ', 'JjjJ', 'JjjJ', 'JJJJ'])

    # The key: a brass ring at the shoulders, a long shaft and two teeth at the bottom, hinged on the left edge of the plate.
    shape = ['..######..', '.########.', '##########', '##########', '##########', '##########', '.########.', '..######..']
    shape += ['....##....'] * 6 + ['....####..', '....####..', '....##....', '....####..', '....####..', '....##....']
    copykit.armor_tool.WING_SHAPES['key'] = shape
    wings(s, 'brass', 'key', lining='brass', edge='brass')
    k = s.wing
    for x, y in ((3, 3), (4, 3), (5, 3), (6, 3), (3, 4), (4, 4), (5, 4), (6, 4), (4, 2), (5, 2), (4, 5), (5, 5)):
        k.put('b', x, y, None)
        k.put('f', 9 - x, y, None)
    for x, y in ((1, 2), (8, 2), (2, 1), (7, 1), (1, 5), (8, 5)):
        k.put('b', x, y, 'm')
    for y in range(8, 20, 2):
        k.put('b', 4, y, 'B')
        k.put('b', 5, y, 'm')
    k.put('b', 4, 6, 'T')
    k.put('b', 5, 6, 'T')


# Who is still out there.

@humanoid('nursery_stuffed')
def stuffed(s):
    """Something stuffed and soft that has been sewn up so often it has more patches than plush. One button eye, one stitched cross for the other."""
    s.ramp('plush', ['DDB47C', 'B88C56', '8E6A3C', '5E4626'], 'PpbB')
    s.ramp('cloth', ['E8584A', 'C0382E', '8A2220'], 'RrQ')
    s.ramp('sky', ['6A9AE0', '4474BC', '2C508C'], 'UuY')
    s.dot('K', 0x1A1210)
    s.dot('W', 0xF0E8D0)
    s.dot('L', 0x8CC850)
    s.cover('plush')
    s.body.rect('f', 1, 1, 3, 3, 'R').rect('f', 5, 5, 7, 8, 'U').rect('f', 2, 7, 4, 9, 'L').vline('f', 4, 0, 11, 'K').rect('f', 0, 4, 7, 4, 'W')
    for i in range(0, 8):
        s.body.put('f', i, 3 + (i % 2) * 2, 'K')
    s.arm.shade('plush', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['pppp', 'RRrr', 'RRrr', '____', '____', '____', 'KWKW', '____', '____', '____', '____', 'bbbb'])
    s.leg.shade('plush', tone=2)
    s.head.shade('plush')
    s.head.rect('f', 1, 3, 2, 4, 'K').dots('f', 'K', (5, 3), (6, 4), (5, 4), (6, 3)).rect('f', 3, 5, 4, 6, 'W').rect('f', 3, 5, 4, 5, 'K')
    k = s.kit
    for x in (-3.4, 3.4):
        k.at(x, 4.2, 0, 2.8, 2.8, 1.6, 'B88C56')
    k.at(-3.4, 4.2, 0.9, 1.6, 1.6, 0.4, 'E8584A')
    k.at(1.6, 1.0, 4.1, 0.8, 0.8, 0.3, 'F0E8D0')
    k.at(2.8, 4.1, 1.8, 1.8, 1.4, 1.6, 'FFFFFF')
    k.at(0, -1.4, 4.4, 3.6, 2.4, 1.6, 'E8D0A8')
    k.at(0, -0.4, 5.3, 1.2, 0.8, 0.6, '2A1E1A')


@humanoid('nursery_drummer')
def drummer(s):
    """A tin soldier with a drum slung on the front of him and a shako a size too tall. He keeps the beat for whatever is behind him."""
    s.ramp('tin', ['F4F8FA', 'C8D2D8', '8E9CA8', '566470'], 'TtnN')
    s.ramp('red', ['E8584A', 'C0382E', '8A2220'], 'RrQ')
    s.ramp('white', ['FFFFFF', 'E6E4DC', 'BDBAB0'], 'WwZ')
    s.ramp('blue', ['4C7CC8', '3358A0', '223C78'], 'UuY')
    s.cover('tin')
    s.body.shade('red')
    s.body.rect('f', 0, 3, 8, 9, 'W').rect('f', 0, 3, 8, 3, 'R').rect('f', 0, 9, 8, 9, 'R')
    for i in range(0, 8, 2):
        s.body.put('f', i, 4 + (i // 2) % 2 * 3, 'r')
        s.body.put('f', i + 1, 5 + (i // 2) % 2 * 3, 'r')
    s.arm.shade('tin', tone=1)
    s.arm.rect('f', 0, 0, 3, 5, 'r')
    s.leg.shade('blue', tone=0)
    s.leg.vline('f', 3, 0, 11, 'W')
    s.head.shade('tin')
    s.head.rect('f', 1, 3, 2, 4, 'N').rect('f', 5, 3, 6, 4, 'N').rect('f', 2, 6, 5, 6, 'r')
    k = s.kit
    k.at(0, 8.0, 0, 8.4, 7, 8.4, '2A2A34')
    k.at(0, 4.6, 0, 9.2, 0.9, 9.2, 'E4B84C')
    k.at(0, 7.6, 4.3, 3.4, 3.4, 0.4, 'E4B84C')
    k.at(0, 12.4, 0, 1.6, 4.6, 1.6, 'C0382E')
    k.at(0, 4.2, 4.3, 7.0, 0.7, 0.4, '2A2A34', rot=('x', -10))


@humanoid('nursery_tidier')
def tidier(s):
    """What puts things away. A long grey overall, yellow rubber gloves up to the elbow and a cardboard box in place of a head with its flaps standing open."""
    s.ramp('coat', ['A8ACB4', '868A94', '60646E', '3C404A'], 'CcdD')
    s.ramp('glove', ['FFE56A', 'E8C038', 'B8901C'], 'YyG')
    s.ramp('card', ['D8B07A', 'B8905A', '8C6A3C', '5E4626'], 'XxzZ')
    s.dot('L', 0xF0EAD8)
    s.dot('K', 0x2A1E1A)
    s.cover('coat')
    s.body.rect('f', 1, 0, 6, 11, 'L').rect('f', 2, 1, 5, 11, 'c')
    s.body.rect('f', 2, 3, 5, 3, 'K')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['____', '____', '____', '____', 'YYYY', 'yyyy', 'yYYy', 'yyyy', 'yYYy', 'yyyy', 'GGGG', 'GGGG'])
    s.leg.shade('coat', tone=2)
    s.head.shade('card')
    s.head.rect('f', 0, 0, 7, 0, 'z').rect('f', 2, 3, 2, 4, 'K').rect('f', 5, 3, 5, 4, 'K').rect('f', 2, 6, 5, 6, 'K')
    k = s.kit
    k.at(0, 0.4, 0, 10.4, 9.4, 10.4, 'B8905A')
    k.at(0, 0.6, 5.3, 6.4, 3.6, 0.3, 'F0EAD8')
    k.at(0, 0.6, 5.5, 4.4, 0.4, 0.2, '2A1E1A')
    k.at(-5.4, 5.6, 0, 1.2, 4.6, 10.4, 'D8B07A', rot=('z', 24))
    k.at(5.4, 5.6, 0, 1.2, 4.6, 10.4, 'D8B07A', rot=('z', -24))
    k.at(0, 5.6, -5.4, 10.4, 4.6, 1.2, 'C09C64', rot=('x', 20))


# Where they were. A floor is at y 0 and people stand at y 1.

P = dict(board='cc:floorboard', rug='cc:rug_weave', paint='cc:block_paint', turf='cc:crayon_turf', plank='birch_planks', dark='spruce_planks', oak='oak_planks',
         slab='birch_slab[type=bottom]', slabt='birch_slab[type=top]', dslab='spruce_slab[type=top]', red='red_concrete', yellow='yellow_concrete', blue='blue_concrete',
         lime='lime_concrete', orange='orange_concrete', pink='pink_concrete', white='white_concrete', black='black_concrete', wred='red_wool', wyel='yellow_wool',
         wblue='blue_wool', wlime='lime_wool', wwhite='white_wool', wpink='pink_wool', wgray='light_gray_wool', wbrown='brown_wool', worange='orange_wool',
         iron='iron_block', bars='iron_bars', lamp='lantern', hang='lantern[hanging=true]', candle='candle[candles=3,lit=true]', pane='glass_pane', glass='glass',
         barrel='barrel[facing=up]', carpet='red_carpet', carpet2='yellow_carpet', carpet3='light_gray_carpet', ladw='ladder[facing=west]', ladn='ladder[facing=north]',
         bedr='red_bed[facing=north,part=foot]', bedr2='red_bed[facing=north,part=head]', bedb='blue_bed[facing=north,part=foot]', bedb2='blue_bed[facing=north,part=head]',
         glow='sea_lantern', fence='birch_fence', lectern='lectern[facing=north]', book='bookshelf', cbook='chiseled_bookshelf[facing=south]', cbook2='chiseled_bookshelf[facing=north]',
         stairs='birch_stairs[facing=south]', stairsn='birch_stairs[facing=north]', stairse='birch_stairs[facing=east]', brickb='bricks', dcarpet='black_carpet')

GLYPHS = {'T': ['####', '.#..', '.#..', '.#..', '.#..'], 'O': ['####', '#..#', '#..#', '#..#', '####'], 'Y': ['#..#', '#..#', '.##.', '.#..', '.#..'],
          'S': ['.###', '#...', '.##.', '...#', '###.'], 'A': ['.##.', '#..#', '####', '#..#', '#..#'], 'B': ['###.', '#..#', '###.', '#..#', '###.'],
          'C': ['.###', '#...', '#...', '#...', '.###'], 'D': ['###.', '#..#', '#..#', '#..#', '###.']}


def glyph(b, letter, x, y, z, role, axis='x', flip=False):
    """Paints a 4 by 5 letter on a wall facing along z (axis x runs across it) with its top row at y."""
    for r, row in enumerate(GLYPHS[letter]):
        for i, ch in enumerate(row):
            if ch == '#':
                if axis == 'x':
                    b.set(x + i, y - r, z, role)
                else:
                    b.set(x, y - r, z + i, role)


def doll(b, x, y, z, body, hair='black'):
    """A doll three blocks and a head tall."""
    b.set(x, y, z, body).set(x, y + 1, z, body).set(x, y + 2, z, 'white').set(x, y + 3, z, hair)


def figure(b, x, y, z, role):
    """A tin soldier a block wide and three tall in a red coat and a black hat."""
    b.set(x, y, z, 'blue').set(x, y + 1, z, role).set(x, y + 2, z, 'white').set(x, y + 3, z, 'black')


box = c.build('nursery_toy_box', (27, 17, 21), 'the camp hid in a toy box with the lid slid across, because the box is the one thing in the room that is never put away while it is shut', **P)
box.fill(0, 0, 0, 26, 0, 20, ['board', 'board', 'rug']).fill(4, 0, 4, 22, 0, 16, 'plank')
box.walls(3, 1, 3, 23, 8, 17, ['plank', 'plank', 'oak'])
for x in range(3, 24):
    for z in (3, 17):
        box.set(x, 1, z, 'red' if (x // 3) % 2 == 0 else 'blue').set(x, 8, z, 'red' if (x // 3) % 2 else 'blue')
for z in range(3, 18):
    for x in (3, 23):
        box.set(x, 1, z, 'yellow' if (z // 3) % 2 == 0 else 'lime').set(x, 8, z, 'yellow' if (z // 3) % 2 else 'lime')
for i, (letter, role) in enumerate((('T', 'red'), ('O', 'blue'), ('Y', 'yellow'), ('S', 'lime'))):
    glyph(box, letter, 4 + i * 5, 7, 3, role)
for x, z in ((3, 3), (23, 3), (3, 17), (23, 17)):
    box.fill(x, 1, z, x, 2, z, 'iron').fill(x, 7, z, x, 8, z, 'iron')
box.fill(3, 9, 9, 23, 10, 17, ['plank', 'plank', 'dark']).fill(3, 10, 9, 23, 10, 9, 'yellow').fill(3, 9, 3, 23, 9, 3, 'dark').fill(3, 9, 3, 3, 9, 8, 'dark').fill(23, 9, 3, 23, 9, 8, 'dark')
box.set(13, 11, 13, 'iron').set(12, 11, 13, 'iron').set(14, 11, 13, 'iron')
box.fill(12, 1, 3, 14, 3, 3, 'air').fill(11, 1, 3, 11, 4, 3, 'dark').fill(15, 1, 3, 15, 4, 3, 'dark').fill(11, 4, 3, 15, 4, 3, 'dark').fill(12, 1, 1, 14, 1, 2, 'plank')
for y in range(1, 11):
    box.set(22, y, 10, 'ladw').set(2, y, 10, 'ladw')
for tx, wall in ((7, 'wwhite'), (13, 'wyel'), (19, 'wpink')):
    for layer, half in enumerate((2, 1, 0)):
        box.fill(tx - half, 1 + layer, 11, tx - half, 1 + layer, 16, wall).fill(tx + half, 1 + layer, 11, tx + half, 1 + layer, 16, wall)
    box.set(tx, 1, 14, 'bedr').set(tx, 1, 13, 'bedr2')
box.set(13, 1, 7, 'barrel').set(13, 2, 7, 'candle').set(11, 1, 7, 'stairse').set(15, 1, 7, 'stairs')
box.fill(5, 1, 5, 7, 3, 7, 'wred').fill(6, 4, 5, 7, 5, 6, 'wblue').fill(6, 6, 6, 6, 6, 6, 'wyel')
box.fill(19, 1, 5, 21, 2, 7, 'wlime').fill(20, 3, 6, 21, 4, 7, 'wyel').set(21, 5, 7, 'wred')
box.set(8, 8, 12, 'hang').set(13, 8, 12, 'hang').set(18, 8, 12, 'hang').set(5, 1, 4, 'lamp').set(21, 1, 16, 'lamp')
box.litter(4, 4, 22, 16, 'carpet', 0.04).litter(4, 4, 22, 16, 'carpet2', 0.03, seed=2).decay(0.05, roles=['plank', 'oak'], keep=2)
box.loot(21, 1, 9, 'west').loot(4, 1, 6, 'east', kind='barrel')
box.set(13, 1, 5, 'barrel')
box.stand(18, 1, 4, yaw=180, look='windup_guard')
box.note(13, 2, 5, 'Night Orders', 'Rule one. Be in the box when the lamp goes out. Rule two. Do not sit near the edge. Things near the edge get tidied.',
         'Garrick sat near the edge on Tuesday. We kept his bed made. It is the one thing in here the hand has not touched, and we have started to take that personally.', facing='south')

shelf = c.build('nursery_shelf', (33, 21, 13), 'the camp filed its records on the low shelf, since nothing on a shelf is ever picked up, only dusted', **P)
shelf.fill(0, 0, 0, 32, 0, 12, ['board', 'board', 'rug']).fill(1, 0, 1, 31, 0, 11, 'plank')
shelf.fill(0, 1, 12, 32, 19, 12, ['plank', 'oak', 'plank'])
for x in (0, 8, 16, 24, 32):
    shelf.fill(x, 1, 1, x, 19, 11, 'dark')
for y in (7, 14, 20):
    shelf.fill(0, y, 1, 32, y, 11, ['plank', 'plank', 'oak']).fill(0, y, 0, 32, y, 0, 'dark')
for y in range(1, 20):
    shelf.set(4, y, 11, 'ladn')
    shelf.set(28, y, 11, 'ladn')
shelf.fill(0, 15, 0, 32, 20, 0, 'dark')
for i, role in enumerate(('red', 'yellow', 'blue', 'lime')):
    glyph(shelf, 'ABCD'[i], 2 + i * 8, 19, 0, role)
# Bottom row: letter blocks, an audience of dolls and the camp office.
shelf.fill(9, 1, 2, 11, 3, 4, 'wred').fill(10, 4, 2, 11, 5, 3, 'wblue').fill(13, 1, 2, 14, 2, 3, 'wyel').fill(9, 1, 8, 10, 2, 9, 'wlime')
for i in range(5):
    doll(shelf, 18 + i, 1, 3, ['wpink', 'wred', 'wblue', 'wlime', 'wyel'][i])
    doll(shelf, 18 + i, 1, 6, ['wblue', 'wyel', 'wpink', 'wred', 'wlime'][i], hair='wbrown')
shelf.fill(26, 1, 8, 30, 1, 9, 'dslab').set(26, 2, 8, 'candle').set(30, 1, 5, 'barrel').set(30, 2, 5, 'barrel').set(26, 1, 4, 'bedb').set(26, 1, 3, 'bedb2')
# Middle row: the desk by the ladder, a library, a parade and the hidden bunks.
shelf.set(6, 8, 5, 'barrel')
shelf.fill(9, 8, 11, 15, 11, 11, 'book').fill(11, 8, 7, 13, 8, 7, 'dslab').set(12, 9, 7, 'candle').fill(9, 8, 3, 9, 10, 8, 'cbook')
for i in range(6):
    figure(shelf, 17 + i, 8, 3, 'red')
    figure(shelf, 17 + i, 8, 5, 'red')
for x in (26, 27, 30, 31):
    shelf.set(x, 8, 9, 'bedr').set(x, 8, 8, 'bedr2')
shelf.fill(25, 8, 2, 31, 8, 2, 'carpet').fill(25, 9, 12, 31, 12, 12, 'wblue').fill(25, 8, 5, 31, 8, 5, 'wwhite')
# Top row: the records, in barrels and on the floor.
for x in range(1, 32):
    if x % 8 not in (0, 4):
        shelf.set(x, 15, 11, 'barrel').set(x, 15, 10, 'barrel')
shelf.fill(9, 15, 2, 15, 15, 4, 'carpet3').fill(17, 15, 2, 23, 18, 2, 'cbook').fill(25, 15, 4, 31, 18, 4, 'book')
for x in (2, 10, 18, 26):
    shelf.set(x, 13, 5, 'hang').set(x, 6, 5, 'hang')
shelf.set(14, 19, 6, 'hang').set(22, 19, 6, 'hang')
shelf.litter(1, 1, 31, 11, 'carpet', 0.03).decay(0.04, roles=['plank', 'oak'], keep=3)
shelf.loot(14, 8, 6, 'east').loot(5, 1, 10, 'north', kind='barrel').loot(30, 15, 8, 'west')
shelf.stand(14, 1, 9, yaw=180, look='windup_guard')
shelf.note(6, 9, 5, 'Filing', 'We were told shelf things are safe. They are safe. They are also dusted, and a dusted thing is moved an inch to the left and put back facing a different way.',
           'Order of the shelf. Dolls on the bottom row for company. Records on top where we cannot reach them. Soldiers in the middle. Nobody has asked who the middle is for.', facing='south')

house = c.build('nursery_dolls_house', (25, 24, 21), 'the second shift moved into the doll house because the door shuts, and found out later that it shuts from the outside too', **P,
                bed='pink_bed[facing=north,part=foot]', bed2='pink_bed[facing=north,part=head]', roofs='brick_stairs[facing=south]')
house.fill(0, 0, 0, 24, 0, 20, ['board', 'board', 'rug']).fill(3, 0, 4, 21, 0, 18, 'plank')
house.walls(3, 1, 4, 21, 14, 18, ['pink', 'pink', 'white'])
house.fill(4, 7, 5, 20, 7, 17, ['plank', 'plank', 'oak']).fill(4, 14, 5, 20, 14, 17, ['plank', 'oak'])
house.fill(3, 1, 4, 21, 14, 4, 'air')
for x in (3, 12, 21):
    house.fill(x, 1, 4, x, 14, 4, 'white')
house.fill(3, 7, 4, 21, 7, 4, 'white').fill(3, 14, 4, 21, 14, 4, 'white')
house.fill(12, 1, 4, 12, 14, 18, 'pink')
house.fill(12, 1, 6, 12, 3, 8, 'air').fill(12, 8, 6, 12, 10, 8, 'air').fill(12, 1, 6, 12, 1, 8, 'plank')
for y in (2, 9):
    for z in (9, 14):
        house.fill(3, y, z, 3, y + 2, z + 1, 'pane').fill(21, y, z, 21, y + 2, z + 1, 'pane')
        house.fill(3, y, z - 1, 3, y + 2, z - 1, 'wred').fill(3, y, z + 2, 3, y + 2, z + 2, 'wred').fill(21, y, z - 1, 21, y + 2, z - 1, 'wblue').fill(21, y, z + 2, 21, y + 2, z + 2, 'wblue')
# Stairs painted on the back wall in grey, going up to a door that is only a rectangle.
for i in range(6):
    house.fill(5 + i, 1 + i, 18, 5 + i, 1 + i, 18, 'wgray').fill(5 + i, 2 + i, 18, 5 + i, 2 + i, 18, 'black')
house.fill(11, 7, 18, 11, 12, 18, 'wgray')
for x in range(5, 8):
    house.set(x, 4, 18, 'wbrown')
# The ground floor: a table with the plates glued down, a sofa, and the camp's barricade across the left room.
house.fill(6, 1, 10, 9, 1, 11, 'dslab').fill(6, 2, 10, 9, 2, 11, 'carpet3').set(7, 3, 10, 'candle').set(6, 3, 10, 'candle')
house.set(14, 1, 7, 'stairse').set(15, 1, 7, 'stairs').set(16, 1, 7, 'stairs').fill(14, 1, 8, 16, 1, 8, 'wred')
house.fill(5, 1, 5, 11, 1, 5, 'wbrown').fill(5, 2, 5, 7, 2, 5, 'wbrown').set(8, 1, 15, 'barrel').set(9, 1, 15, 'barrel').set(9, 2, 15, 'barrel')
for y in range(1, 20):
    house.set(20, y, 10, 'ladw')
# The upper floor: a bed made for something smaller, a map table for the camp and a loft over it all.
house.set(6, 8, 14, 'bed').set(6, 8, 13, 'bed2').set(8, 8, 14, 'bed').set(8, 8, 13, 'bed2')
house.fill(14, 8, 8, 17, 8, 9, 'dslab').set(15, 9, 8, 'lectern').set(17, 9, 9, 'barrel')
house.fill(5, 8, 16, 8, 10, 16, 'wgray').fill(14, 8, 14, 17, 9, 16, 'wbrown')
house.gable(3, 15, 4, 21, 18, 'brick_stairs', ridge='brickb', end='pink', axis='x')
house.fill(4, 15, 5, 20, 15, 17, 'plank')
house.tower(17, 19, 22, 14, 1.4, 'brickb', inside='air')
house.set(8, 6, 8, 'hang').set(8, 6, 14, 'hang').set(16, 6, 12, 'hang').set(7, 13, 11, 'hang').set(16, 13, 12, 'hang')
house.fill(1, 1, 1, 23, 1, 1, 'fence')
for x in range(1, 24, 2):
    house.set(x, 2, 1, 'fence')
house.fill(22, 1, 2, 22, 7, 2, 'wbrown').ball(22, 9, 2, 2.4, 'wpink')
house.litter(4, 5, 20, 17, 'carpet', 0.04).litter(4, 5, 20, 17, 'carpet2', 0.03, seed=3).decay(0.04, roles=['pink', 'white', 'pane'], keep=3)
house.loot(19, 1, 6, 'west').loot(5, 8, 6, 'east', kind='barrel').loot(10, 15, 12, 'south')
house.stand(10, 8, 11, yaw=90, look='windup_guard')
house.note(15, 9, 8, 'House Rules', 'The stairs are painted on. We found this out on the first night, in the dark, at speed.',
           'The door shuts. Last week it shut with someone on the porch. We think it is still shut and that the someone is fine. The someone does not think so.', facing='south')

rug = c.build('nursery_playroom_rug', (55, 36, 55), 'where the Favourite sits: on the rug nearest the skirting board, in front of the hole the camp dug in, with everything it has kept around it', **P,
              stripe='orange_terracotta', gray='gray_concrete', lgray='light_gray_concrete', skirt='spruce_planks', wallp='yellow_terracotta', tunnelf='black_concrete')
rug.fill(0, 0, 0, 54, 0, 54, ['board', 'board', 'plank'])
for ring in range(27, 0, -1):
    role = ['wred', 'worange', 'wwhite', 'wblue'][(ring // 3) % 4]
    rug.disc(27, 0, 27, ring, role)
rug.disc(27, 0, 27, 28.2, 'wwhite', inner=27.4)
rug.disc(27, 0, 27, 3, 'wyel').disc(27, 0, 27, 1.4, 'wred')
for a in range(0, 360, 45):
    rug.line((27 + 4 * math.cos(math.radians(a)), 0, 27 + 4 * math.sin(math.radians(a))), (27 + 25 * math.cos(math.radians(a)), 0, 27 + 25 * math.sin(math.radians(a))), 'wyel')
# The skirting board, with a hole at the foot of it.
rug.fill(0, 1, 49, 54, 1, 54, 'skirt').fill(0, 2, 50, 54, 15, 54, 'wallp').fill(0, 2, 49, 54, 4, 49, 'skirt').fill(0, 5, 49, 54, 5, 49, 'plank')
rug.fill(23, 1, 49, 31, 7, 52, 'air')
for x in range(22, 33):
    rug.fill(x, 8, 49, x, 8, 50, 'dark')
rug.fill(22, 1, 49, 22, 8, 50, 'dark').fill(32, 1, 49, 32, 8, 50, 'dark')
rug.fill(23, 0, 49, 31, 0, 52, 'tunnelf').fill(23, 8, 49, 31, 8, 49, 'dark')
for x in range(0, 55):
    if x % 6 < 2 and not 22 <= x <= 32:
        rug.fill(x, 6, 50, x, 13, 50, 'stripe')
rug.fill(0, 14, 50, 54, 14, 50, 'dark').fill(0, 5, 50, 21, 5, 50, 'dark').fill(33, 5, 50, 54, 5, 50, 'dark')
rug.set(24, 1, 50, 'candle').set(30, 1, 50, 'candle')
rug.fill(33, 2, 48, 36, 5, 48, 'glow').fill(33, 2, 49, 36, 5, 49, 'iron')
# Alphabet blocks at the corners, their faces turned in, and a pile of everything it was given.
for bx, bz, letter, role, face in ((6, 6, 'A', 'red', 6), (44, 6, 'B', 'blue', 6), (7, 38, 'C', 'yellow', -1), (44, 38, 'D', 'lime', -1)):
    rug.fill(bx, 1, bz, bx + 6, 7, bz + 6, role).fill(bx + 1, 8, bz + 1, bx + 5, 12, bz + 5, 'yellow' if role != 'yellow' else 'blue')
    z = bz + 7 if face > 0 else bz - 1
    glyph(rug, letter, bx + 1, 6, z, 'white')
    glyph(rug, letter, bx + 2, 12, bz + 5 if face > 0 else bz + 1, 'black')
rug.fill(34, 1, 40, 41, 2, 46, 'wwhite').fill(36, 3, 41, 40, 3, 45, 'wpink').fill(37, 4, 42, 39, 4, 44, 'wblue')
for i in range(8):
    a = math.radians(i * 45 + 20)
    doll(rug, round(27 + 21 * math.cos(a)), 1, round(27 + 21 * math.sin(a)), ['wpink', 'wred', 'wblue', 'wlime', 'wyel', 'worange', 'wpink', 'wblue'][i], hair=['black', 'wbrown'][i % 2])
rug.set(27, 1, 40, 'barrel')
for x, z in ((14, 14), (40, 14), (14, 40), (40, 40)):
    rug.set(x, 1, z, 'lamp')
rug.litter(2, 2, 52, 48, 'carpet', 0.03).litter(2, 2, 52, 48, 'carpet2', 0.03, seed=4)
rug.loot(27, 1, 42, 'north').loot(19, 1, 33, 'east')
rug.stand(36, 1, 33, yaw=270, look='windup_guard')
rug.note(27, 2, 40, 'Last Entry', 'It does not mean harm. That is the part we cannot get past. It holds on because it was held on to. It has been mended so many times that none of it is the first of it.',
         'If you go through the hole, go quietly. It is only trying to keep what it has left. It would like to keep you too and it will say so with both arms.', facing='north')
rug.lair((27, 1, 27), (27, 1, 51))
