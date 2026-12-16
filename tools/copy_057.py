"""Copy 57, Fairground: one postcard of a fair, grown. A low gold afternoon, canvas red and cream, brass, and a bulb at every edge."""

import math
import random

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('57')
c.world(sky=0xF6D5A4, fog=0xFAE4C2, clouds=0xFFE8E2, cloud_height=300, fog_end=280, sun_at=72, daylight=0.9, stars=0.0, sunlight=0xFFE0AE, light=0x3A2A32,
        music='minecraft:music.game', particle='end_rod', chance=0.0015)
c.biome('canvas_hills', grass=0xE6C890, water=0xE08A9A, sky=0xF8D0A0, fog=0xFBE2C0, particle='end_rod', chance=0.002, temp=0.8)
c.biome('bulb_grove', grass=0xA6DC62, water=0x7CC8B0, sky=0xF6DCA8, fog=0xFAE8C4, particle='end_rod', chance=0.004, temp=0.9)
c.biome('grown_midway', grass=0xDCB878, water=0x6CB8D8, sky=0xF8D4A0, fog=0xFCE4BC, particle='note', chance=0.002, temp=0.8)
c.biome('the_queue', grass=0xB8B2AC, water=0x8C98B0, sky=0xD4C8D0, fog=0xE4DCDC, fog_end=200, particle='ash', chance=0.003, temp=0.5)

c.ground('candy_rock', 'strata', 0xEBB8C8, accent=0xFFFFFF, second=0xC87896)
c.ground('canvas_red', 'weave', 0xC8383E, accent=0xE86A6A)
c.ground('canvas_cream', 'weave', 0xF2E8CC, accent=0xD8C9A0)
c.ground('sawdust', 'speckle', 0xD8B878, accent=0xB89050, second=0xEED8A0)
c.ore('candystone', 0xF48FB1, 'bead', 'beads', 'drop', host='candy_rock')
c.ore('bulbglass', 0xFFE27A, 'ring', 'lump', 'gem', host='candy_rock')
c.ore('ticket_tin', 0xCFD6E0, 'flake', 'flakes', 'plate', host='candy_rock')
c.ore('brassorgan', 0xD8A838, 'bar', 'twins', 'rod', host='candy_rock')
# A coat button: red, the size of a fist, with the thread still through it.
c.icon('ringmasters_button', 0xC8343C,
       ['', '', '.....222222', '...2211111123', '..211111111123', '.21111111111123', '.21111k11k11223', '.21111111111123', '.21111k11k11223', '.21111111111123',
        '..211111111123', '...22222222233', '....3333333344', '', ''], k=0x3A1A10)
c.food('toffee_apple', 'fruit', 0xB0481E, a=0xE8A838, b=0xFFE090, c=0x6A3A1E)
c.food('spun_sugar', 'sweet', 0xF4A0C0, a=0xFFD0E0, b=0xFFFFFF, c=0xC86890)

red = c.mat('c57_red', 'enamel', 0xC8343C)
cream = c.mat('c57_cream', 'enamel', 0xF4E8C8)
brass = c.mat('c57_brass', 'metal', 0xD8A838)
tin = c.mat('c57_tin', 'metal', 0xCFD6E0)
black = c.mat('c57_black', 'satin', 0x2A1A22)
wax = c.mat('c57_wax', 'clay', 0xF4E0B0)
bulbm = c.mat('c57_bulb', 'energy', 0xFFD878)
glassm = c.mat('c57_glass', 'crystal', 0xFFE8A8)
leather = c.mat('c57_leather', 'leather', 0x6A3A2A)
fish = c.mat('c57_fish', 'scales', 0xF08A28)
pink = c.mat('c57_pink', 'enamel', 0xF08AB0)


@model('barkers_cane', grip=(8, 1), motion='greatsword')
def barkers_cane(m):
    """A stick of rock with a blade drawn out of it: striped red and cream down the sheath, a brass crook for a handle and a bulb all the way up each edge."""
    m.box(7.2, -1, 7.2, 8.8, 5, 8.8, brass)
    m.arc(10.2, 5, 2.6, 0, 180, 1.6, 1.6, brass)
    m.box(5.5, 5, 7, 10.5, 6.2, 9, brass)
    for i in range(5):
        m.box(7, 6.2 + i * 1.8, 7, 9, 8.0 + i * 1.8, 9, red if i % 2 == 0 else cream)
    m.box(6.4, 15.2, 6.8, 9.6, 16.4, 9.2, brass)
    m.box(7.2, 16.4, 7.4, 8.8, 28, 8.6, 'steel')
    m.box(7.9, 17, 7.1, 8.1, 27, 7.4, cream)
    for y in (19, 22, 25):
        m.box(6.6, y, 7.6, 7.4, y + 1, 8.4, bulbm, glow=True)
        m.box(8.6, y, 7.6, 9.4, y + 1, 8.4, bulbm, glow=True)
    m.crystal(8, 28, 31.5, 1.2, 'steel', tip=0.3)


@model('ticket_punch', grip=(8, 2), motion='dagger')
def ticket_punch(m):
    """A conductor's punch with the jaws drawn out long: two enamel handles crossed on a brass rivet and one jaw running out into a blade, holes punched down it."""
    m.box(5.2, -2, 7.2, 7, 7, 8.8, red)
    m.box(9, -2, 7.2, 10.8, 7, 8.8, red)
    m.box(5.0, 6, 7, 11, 8, 9, brass)
    m.box(7.4, 6.2, 6.6, 8.6, 7.8, 9.4, 'steel')
    m.box(7, 8, 7.3, 9, 24, 8.7, 'steel')
    m.box(7.6, 24, 7.4, 8.4, 28, 8.6, 'steel')
    for i, y in enumerate((11, 15, 19)):
        m.box(7.3 + (i % 2) * 0.6, y, 7.0, 8.0 + (i % 2) * 0.6, y + 1.6, 7.4, black)
    m.box(9, 9, 6.8, 11, 13, 8.2, brass)
    m.box(9.6, 11, 6.6, 10.4, 12, 8.4, bulbm, glow=True)


@model('carousel_pole', grip=(8, 6), motion='polearm')
def carousel_pole(m):
    """A brass pole barber-striped in red, with the horse still on it: head, mane and one ear, all in cream, and a ring of brass at the very top."""
    m.box(7, -12, 7, 9, 26, 9, brass)
    for i in range(10):
        m.box(6.7, -10 + i * 3.8, 6.7, 9.3, -8.2 + i * 3.8, 9.3, red)
    m.box(5.4, -12, 5.4, 10.6, -10.8, 10.6, brass)
    m.box(9, 12, 7, 15, 16, 9, cream)
    m.box(12, 15, 7, 15.6, 22, 9, cream)
    m.box(11, 21, 7, 17, 25, 9, cream)
    m.box(17, 21.4, 7.2, 19, 23.4, 8.8, cream)
    m.box(12.4, 25, 7.4, 13.4, 27, 8.6, cream)
    m.box(11.4, 18, 8.8, 12, 25, 9.4, red)
    m.box(14.4, 22.4, 9, 15.4, 23.4, 9.2, black)
    m.ring(8, 26, 2.4, 1.0, 1.0, brass, segs=12)
    m.box(7.7, 18, 7.7, 8.3, 19.6, 8.3, bulbm, glow=True)


bow('gallery_bow', red, 'wood_dark_oak', brass, accent=cream, glow=bulbm, length=34, style='recurve', string='white_wool')


@model('high_striker', grip=(8, 0), motion='hammer')
def high_striker(m):
    """A fairground mallet: a long handle, a barrel head painted in bands and a brass bell on top of it that is hit by nothing and rings anyway."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', brass, [(-7, -5), (6, 8)], cap=brass)
    m.box(2.6, 14, 4.6, 13.4, 24, 11.4, red)
    for y in (14.4, 23):
        m.box(2.2, y, 4.2, 13.8, y + 1.2, 11.8, brass)
    m.box(2.4, 17.6, 4.4, 13.6, 19.4, 11.6, cream)
    m.box(2.4, 20.6, 4.4, 13.6, 21.4, 11.6, cream)
    m.cone(8, 24.2, 29.6, 3.4, 0.9, brass, steps=4, facets=10)
    m.box(7.5, 25.6, 7.5, 8.5, 28.6, 8.5, bulbm, glow=True)


pickaxe('takings_pick', tin, 'wood_dark_oak', brass, accent=red, length=22, style='mattock')
toolaxe('tent_axe', tin, 'wood_birch', brass, accent=cream, length=21, style='felling')
shovel('sawdust_spade', tin, 'wood_dark_oak', brass, length=24, style='square')
hoe('midway_rake', tin, 'wood_birch', red, length=24, style='sickle')
fishing_rod('duck_rod', 'wood_bamboo', red, brass, accent=bulbm, length=36, style='plain')


@model('torn_ticket', kind='block')
def torn_ticket(m):
    m.box(2, 5.4, 7.2, 9.4, 10.6, 8.8, cream, turn=('z', 6, (8, 8, 8)))
    m.box(2, 8.6, 7.1, 9.4, 9.4, 8.9, red, turn=('z', 6, (8, 8, 8)))
    m.box(10.2, 4.6, 7.2, 14, 9.6, 8.8, cream, turn=('z', -9, (8, 8, 8)))
    m.box(10.2, 7.2, 7.1, 14, 7.9, 8.9, red, turn=('z', -9, (8, 8, 8)))
    m.box(4.4, 6.6, 7.0, 5.6, 7.8, 7.3, black)
    m.box(6.4, 6.6, 7.0, 7.6, 7.8, 7.3, black)


@model('prize_goldfish', kind='block')
def prize_goldfish(m):
    m.box(4, 1.5, 5.6, 12, 7.5, 10.4, glassm)
    m.box(3.6, 7.5, 5.4, 12.4, 8.5, 10.6, wax)
    m.box(5, 9, 7.2, 10, 13, 8.8, fish)
    m.box(10, 10, 7.4, 12.6, 12.4, 8.6, fish)
    m.box(5.6, 11, 6.9, 6.6, 12, 7.2, black)
    m.box(7.6, 13, 7.6, 8.4, 15, 8.4, red)


@model('reentry_stamp', kind='block')
def reentry_stamp(m):
    m.cone(8, 7, 11.5, 2.4, 1.8, 'wood_dark_oak', steps=3)
    m.box(6.8, 11.5, 6.8, 9.2, 13.4, 9.2, 'wood_dark_oak')
    m.box(3.6, 3, 3.6, 12.4, 7, 12.4, brass)
    m.box(4.4, 1.6, 4.4, 11.6, 3, 11.6, red)
    m.box(5.2, 2, 5.2, 10.8, 2.4, 10.8, bulbm, glow=True)


@model('footlight_helmet', kind='worn', gui=ICON_VIEW)
def footlight_helmet(m):
    """A top hat on a head: black crown and a ring of bulbs round the band."""
    m.box(0.8, 2.6, 0.8, 15.2, 11.0, 15.2, red)
    m.cone(8, 11, 12, 9.4, 9.4, black, steps=1, facets=16)
    m.cone(8, 12, 25, 5.8, 5.8, black, steps=1, facets=14)
    m.cone(8, 12.4, 15, 6.1, 6.1, red, steps=1, facets=14)
    for i in range(10):
        a = math.radians(i * 36)
        x, z = 8 + math.cos(a) * 6.7, 8 + math.sin(a) * 6.7
        m.box(x - 0.6, 12.8, z - 0.6, x + 0.6, 14.2, z + 0.6, bulbm, glow=True)
    m.cone(8, 25, 26, 5.8, 5.8, brass, steps=1, facets=14)
    m.box(7.2, 26, 7.2, 8.8, 28, 8.8, bulbm, glow=True)


@model('footlight_chestplate', kind='worn', gui=ICON_VIEW)
def footlight_chestplate(m):
    """A tailcoat: lapels and a white front, a bulb up each front edge, epaulettes and two long tails behind, each bulbed down its outer edge."""
    m.box(4, 2.6, 5.4, 12, 13, 10.6, red)
    m.box(6.6, 3, 5.2, 9.4, 13, 5.5, cream)
    m.box(4.2, 8, 5.2, 6.6, 13, 5.5, black)
    m.box(9.4, 8, 5.2, 11.8, 13, 5.5, black)
    m.box(7.2, 11.6, 5.0, 8.8, 12.6, 5.4, black)
    for y in (4.4, 6.8, 9.2):
        m.box(7.6, y, 5.0, 8.4, y + 0.8, 5.3, brass)
    for i in range(6):
        y = 3.2 + i * 1.7
        m.box(3.7, y, 5.2, 4.3, y + 0.8, 5.8, bulbm, glow=True)
        m.box(11.7, y, 5.2, 12.3, y + 0.8, 5.8, bulbm, glow=True)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        m.box(x0, 9.6, 4.8, x1, 14, 11.2, red)
        m.box(x0 - 0.2, 9.2, 4.6, x1 + 0.2, 10.2, 11.4, brass)
        m.box((x0 + x1) / 2 - 0.5, 14, 7.5, (x0 + x1) / 2 + 0.5, 15.2, 8.5, bulbm, glow=True)
    for x0, x1 in ((4.4, 7.4), (8.6, 11.6)):
        m.box(x0, 0, 10.6, x1, 6.4, 11.4, red)
    for y in (0.4, 1.9, 3.4, 4.9):
        m.box(3.9, y, 10.8, 4.5, y + 0.7, 11.6, bulbm, glow=True)
        m.box(11.5, y, 10.8, 12.1, y + 0.7, 11.6, bulbm, glow=True)


icons('footlight', pieces=('leggings', 'boots'), main=red, trim=brass, dark=black, accent=cream, lit=bulbm, legs='full', boots='shoes')


@armor('footlight')
def footlight(s):
    """A top hat banded in bulbs, a red tailcoat with a white front and gold buttons, striped trousers, spats, and behind it a pair of long coat tails that come to a point
    and carry a bulb all down the outside edge."""
    s.ramp('coat', ['D8505E', 'B03848', '802438', '4E1424'], 'RrmM')
    s.ramp('shirt', ['FFF8E0', 'EBDDB8', 'C2B088'], 'IiJ')
    s.ramp('gold', ['FFE88A', 'F0B840', 'A87420'], 'BbN')
    s.ramp('night', ['4E3E48', '2E222A', '160E14'], 'KkQ')
    s.dot('L', 0xFFF6B0)
    s.dot('l', 0xFFC24A)

    h = s.head
    h.shade('night')
    h.map('f', ['KkKkKKkK', 'KKkKKkKK', 'RLRlRLRl', 'RrRrRrRr', 'KQKQKQKQ', '........', '........', '........'])
    h.map('r', ['KkKkKKkK', 'KKkKKkKK', 'RLRlRLRl', 'RrRrRrRr', 'KQKQKQKQ', '........', '........', '........'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['KkKkKKkK', 'KKkKKkKK', 'RLRlRLRl', 'RrRrRrRr', 'KQKQKQKQ', '........', '........', '........'])
    h.map('t', ['BKKKKKKB', 'KkKkkKkK', 'KkKKKKkK', 'KKkKKkKK', 'KKkKKkKK', 'KkKKKKkK', 'KkKkkKkK', 'BKKKKKKB'])
    s.hat.map('f', ['........', '........', '........', 'L.l.L.l.', 'BbBbBbBb', '........', '........', '........'])
    s.hat.map('r', ['........', '........', '........', 'L.l.L.l.', 'BbBbBbBb', '........', '........', '........'])
    s.hat.copy('r', 'l', flip=True)
    s.hat.map('b', ['........', '........', '........', 'L.l.L.l.', 'BbBbBbBb', '........', '........', '........'])

    b = s.body
    b.shade('coat')
    b.map('f', ['LRKIIKRL', 'rRKIIKRr', 'LRRKKRRL', 'rRmBBmRr', 'LRmIImRL', 'rRmIImRr', 'LRmBBmRL', 'rRmIImRr', 'LmmIIRRL', 'rmMIJMmr', 'LMMIJMMl', 'NBbIIbBN'])
    b.map('b', ['RrrRRrrR', 'RrrRRrrR', 'RLrRRrLR', 'RrrRRrrR', 'RlrRRrlR', 'RrrRRrrR', 'RLrRRrLR', 'RrrRRrrR', 'RlrRRrlR', 'RrrRRrrR', 'RLrRRrLR', 'NBbBBbBN'])
    for face in 'rl':
        b.map(face, ['BbbN', 'RrrM', 'LrrM', 'RrrM', 'lrrM', 'RrrM', 'LrrM', 'RrrM', 'lrrM', 'RrrM', 'LrrM', 'NBbN'])
    b.map('t', ['BbbbbbbN', 'RrrrrrrM', 'RrrrrrrM', 'NNNNNNNN'])
    a = s.arm
    a.shade('coat')
    for face in 'frbl':
        a.map(face, ['BbbN', 'RrrM', 'LrrM', 'RrrM', 'lrrM', 'RrrM', 'LrrM', 'IiiJ', 'IiiJ', 'BbbN', 'IiiJ', 'IiiJ'])
    a.map('t', ['BBBB', 'RrrM', 'RrrM', 'BbbN'])
    w = s.waist
    w.shade('night')
    for face in 'fb':
        w.map(face, ['NBbbBbBN', 'KkKkkKkK', 'IiKiIiKI', 'IiKiIiKI', 'IiKiIiKI', 'IiKiIiKI'], y=6)
    w.map('r', ['NBbN', 'KkkK', 'IiKI', 'IiKI', 'IiKI', 'IiKI'], y=6)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('shirt')
    for face in 'frbl':
        g.map(face, ['NBbN'] + ['IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI', 'IiKI'] + ['KkkQ'])
    f = s.foot
    f.shade('night')
    for face in 'frbl':
        f.map(face, ['IiiJ', 'IiiJ', 'IiiJ', 'BbbN', 'KkkQ', 'QQQQ'], y=6)
    f.map('f', ['IiiJ', 'IBBJ', 'IiiJ', 'BbbN', 'KkkQ', 'QQQQ'], y=6)
    f.map('u', ['QQQQ', 'QkkQ', 'QkkQ', 'QQQQ'])

    # The tails: two long coat tails, a bulb down the outside of each and a white seam on the inside.
    widths = [8] * 12 + [7, 6, 5, 4, 3, 2, 1, 1]
    copykit.armor_tool.WING_SHAPES['tails'] = [('#' * wd).ljust(10, '.') for wd in widths]
    wings(s, 'coat', 'tails', lining='shirt', edge='gold')
    k = s.wing
    for y, wd in enumerate(widths):
        if y % 2 == 0:
            k.put('b', wd - 1, y, 'L' if y % 4 == 0 else 'l')
            k.put('f', 9 - (wd - 1), y, 'L' if y % 4 == 0 else 'l')
        if y > 2 and y < 19:
            k.put('b', 0, y, 'M')


# Who is still in the queue.

@humanoid('fairground_queuer')
def queuer(s):
    """A visitor who joined the line and is still in it: a faded brown coat, a straw boater with a ticket in the band and a face with its mind elsewhere."""
    s.ramp('coat', ['A08A6E', '7C6A52', '574938', '362D22'], 'CcdD')
    s.ramp('paper', ['FFF4D8', 'E0D0A8', 'B09C74'], 'PpZ')
    s.ramp('skin', ['E0C8B0', 'B8A088', '8C7862'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 3, 3, 5, 5, 'P').hline('f', 4, 3, 5, 'Z').vline('f', 0, 0, 12, 'D')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['____', '____', '____', '____', '____', '____', '____', '____', '____', '____', 'HHHH', 'hhhh'])
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 5, 'j')
    k = s.kit
    k.at(0, 4.4, 0, 10.8, 0.6, 10.8, 'E8D8A8')
    k.at(0, 5.8, 0, 6.6, 2.2, 6.6, 'E8D8A8')
    k.at(0, 5.0, 0, 6.9, 0.7, 6.9, 'B02830')
    k.at(3.4, 5.4, 3.3, 0.2, 1.4, 1.8, 'FFF4D8', rot=('z', -10))


@humanoid('fairground_barker')
def barker(s):
    """A man who sold things by shouting: a striped waistcoat, a striped boater and a megaphone where the mouth was."""
    s.ramp('coat', ['C8404A', 'A02C3A', '741C2C', '480E1C'], 'CcdD')
    s.ramp('stripe', ['F6EBD0', 'D8C8A0', 'A89870'], 'SsZ')
    s.ramp('skin', ['E8C8B0', 'BCA088', '8C7660'], 'Hhj')
    s.cover('coat')
    for x in (1, 3, 5, 7):
        s.body.vline('f', x, 0, 12, 'S')
    s.arm.shade('coat', tone=1)
    for face in 'frbl':
        s.arm.map(face, ['____', '____', '____', '____', '____', '____', '____', '____', 'SSSS', 'SSSS', 'HHHH', 'hhhh'])
    s.leg.shade('stripe', tone=1)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D')
    s.head.rect('f', 2, 5, 6, 5, 'D')
    k = s.kit
    k.at(0, 4.4, 0, 10.4, 0.6, 10.4, 'F6EBD0')
    k.at(0, 5.8, 0, 6.4, 2.2, 6.4, 'C8404A')
    k.at(0, 5.0, 0, 6.7, 0.7, 6.7, 'F6EBD0')
    k.at(0, -1.2, 5.0, 2.0, 2.0, 2.6, 'A02C3A')
    k.at(0, -1.2, 6.6, 3.4, 3.4, 1.0, 'C8404A')
    k.at(0, -1.2, 7.4, 5.0, 5.0, 0.7, 'F6EBD0')
    k.at(0, -1.2, 7.8, 3.4, 3.4, 0.3, '2A1A22')


@humanoid('fairground_last_customer')
def last_customer(s):
    """The last one at the stall: a winner's rosette on a jacket too thin for the evening and a red balloon tied to the head by a string that has long since stopped going slack."""
    s.ramp('coat', ['7C8CA0', '5C6C80', '404E60', '262E3C'], 'CcdD')
    s.ramp('rosette', ['F8D868', 'E0A838', 'A8741C'], 'GgN')
    s.ramp('skin', ['D8C4B0', 'B09C88', '847462'], 'Hhj')
    s.cover('coat')
    s.body.rect('f', 5, 2, 7, 4, 'G').rect('f', 5, 5, 6, 7, 'g').hline('f', 3, 6, 6, 'N')
    s.arm.shade('coat', tone=1)
    s.leg.shade('coat', tone=2)
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'D').rect('f', 5, 3, 7, 4, 'D').hline('f', 6, 2, 5, 'j')
    k = s.kit
    k.at(0, 6.6, 0, 0.2, 5.2, 0.2, 'EEEEEE')
    k.at(0, 11.6, 0, 5.2, 4.2, 5.2, 'D8303A')
    k.at(0, 11.6, 0, 4.0, 5.6, 4.0, 'D8303A')
    k.at(0, 11.6, 0, 4.6, 4.8, 4.6, 'E8505A')
    k.at(0, 9.0, 0, 1.0, 0.8, 1.0, 'A02030')


# Where they queued. A floor is at y 0 and people stand at y 1.

PAL = dict(red='cc:canvas_red', cream='cc:canvas_cream', saw='cc:sawdust', candy='cc:candy_rock', plank='spruce_planks', log='stripped_spruce_log[axis=y]',
           rwool='red_wool', wwool='white_wool', bulb='shroomlight', glow='glowstone', gold='gold_block', copper='waxed_cut_copper', copper2='waxed_oxidized_cut_copper',
           bars='iron_bars', chain='iron_chain[axis=y]', lamp='lantern', hang='lantern[hanging=true]', slab='spruce_slab[type=top]', black='black_concrete', rope='crimson_slab[type=bottom]',
           carpet='red_carpet', wcarpet='white_carpet', pane='glass_pane', glass='glass', barrel='barrel[facing=up]', beam='stripped_spruce_log[axis=x]', beamz='stripped_spruce_log[axis=z]')

booth = c.build('fairground_ticket_booth', (27, 16, 27), 'the ticket office at the gate: six tickets came with the postcard, taped to the back, and the crew bought them from the window, which sold them back again',
                lectern='lectern[facing=south]', shelf='chiseled_bookshelf[facing=south]', till='note_block', bellb='bell[attachment=floor,facing=south]', stairs='spruce_stairs[facing=south]',
                wall='white_concrete', **PAL)
booth.fill(0, 0, 0, 26, 0, 26, 'saw')
for z in range(2, 25):
    booth.fill(2, 0, z, 24, 0, z, 'red' if (z // 2) % 2 == 0 else 'cream')
booth.fill(1, 0, 1, 25, 0, 1, 'candy').fill(1, 0, 25, 25, 0, 25, 'candy').fill(1, 0, 1, 1, 0, 25, 'candy').fill(25, 0, 1, 25, 0, 25, 'candy')
# The office: canvas walls striped by the seam, a counter window facing the plaza and a pitched awning with a valance of bulbs.
for x in range(9, 18):
    for y in range(1, 5):
        for z in (2, 8):
            booth.set(x, y, z, 'red' if x % 2 == 0 else 'cream')
for z in range(2, 9):
    for y in range(1, 5):
        for x in (9, 17):
            booth.set(x, y, z, 'red' if z % 2 == 0 else 'cream')
booth.fill(10, 1, 3, 16, 1, 7, 'plank').fill(10, 5, 2, 16, 5, 8, 'plank')
booth.fill(11, 2, 8, 15, 3, 8, 'air').fill(10, 2, 9, 16, 2, 9, 'slab')
for x in range(9, 18):
    booth.set(x, 6, 2, 'rwool' if x % 2 == 0 else 'wwool').set(x, 6, 3, 'rwool' if x % 2 == 0 else 'wwool').set(x, 6, 4, 'rwool' if x % 2 == 0 else 'wwool')
    for z, y in ((5, 6), (6, 6), (7, 5), (8, 5), (9, 5), (10, 4), (11, 4)):
        booth.set(x, y, z, 'rwool' if x % 2 == 0 else 'wwool')
for x in range(9, 18, 2):
    booth.set(x, 3, 11, 'bulb')
booth.fill(9, 1, 11, 9, 3, 11, 'log').fill(17, 1, 11, 17, 3, 11, 'log')
booth.fill(9, 1, 9, 9, 3, 9, 'log').fill(17, 1, 9, 17, 3, 9, 'log')
# Inside: shelves of rolls, the till, a lectern, a lamp and a bell for service.
booth.fill(10, 2, 3, 16, 3, 3, 'shelf').set(13, 2, 5, 'till').set(11, 2, 5, 'till').set(15, 2, 5, 'till').set(10, 2, 7, 'bellb').set(14, 4, 4, 'hang')
booth.set(16, 1, 3, 'barrel')
# The rope pen: three lines of posts and rope with gaps at alternate ends, so the queue doubles back on itself and ends at the window.
for i, z in enumerate((14, 17, 20)):
    for x in range(4, 23):
        if i % 2 == 0 and x >= 21 or i % 2 == 1 and x <= 5:
            continue
        if x % 3 == 0:
            booth.set(x, 1, z, 'copper').set(x, 2, z, 'copper').set(x, 3, z, 'bulb')
        else:
            booth.set(x, 2, z, 'rope')
# The gate that opens on nothing, on the south edge, and the strings of pennants over the plaza.
booth.fill(20, 1, 25, 20, 4, 25, 'copper2').fill(24, 1, 25, 24, 4, 25, 'copper2').fill(20, 5, 25, 24, 5, 25, 'copper2').fill(21, 1, 25, 23, 3, 25, 'bars')
booth.set(22, 6, 25, 'bulb').set(21, 6, 25, 'bulb').set(23, 6, 25, 'bulb')
for px, pz in ((1, 1), (25, 1), (1, 25), (25, 25)):
    booth.fill(px, 1, pz, px, 10, pz, 'log').set(px, 11, pz, 'bulb')
for z in (1, 25):
    for x in range(2, 25):
        booth.set(x, 10 - int(round(1.6 * math.sin((x - 1) * math.pi / 24))), z, 'rwool' if x % 2 == 0 else 'wwool')
for x in (1, 25):
    for z in range(2, 25):
        booth.set(x, 10 - int(round(1.6 * math.sin((z - 1) * math.pi / 24))), z, 'rwool' if z % 2 == 0 else 'wwool')
booth.litter(3, 10, 23, 24, 'carpet', 0.05).decay(0.05, roles=['rwool', 'wwool'], keep=4)
booth.loot(16, 2, 4, 'west', kind='barrel').loot(12, 1, 4, 'south')
booth.stand(14, 1, 6, yaw=180, look='footlight')
booth.note(13, 3, 4, 'Till Roll', 'Six tickets in the postcard. One each. They were taped to the back, which seemed rude to leave. We bought them from the window and the window sold them back.',
           'Six stubs now. The count is right. Nobody has said what the sixth is for, and we keep on being six.', facing='south')

gallery = c.build('fairground_shooting_gallery', (33, 15, 23), 'the shooting gallery: nobody runs it, the ducks go round anyway and anything you hit pays out into the tray',
                  lectern='lectern[facing=south]', target='target', brick='red_terracotta', sky='light_blue_concrete', duck='yellow_concrete', beak='orange_concrete', rod='end_rod[facing=north]',
                  bellb='bell[attachment=floor,facing=south]', jar='flower_pot', pinkw='pink_wool', limew='lime_wool', bluew='light_blue_wool', yelw='yellow_wool', door='iron_bars',
                  **PAL)
gallery.fill(0, 0, 0, 32, 0, 22, 'saw').fill(2, 0, 2, 30, 0, 18, ['red', 'cream'])
# The back wall: a painted sky, three rails of ducks and targets on shelves, and a row of prizes across the top.
gallery.fill(2, 1, 2, 30, 11, 2, 'sky')
for x in range(2, 31):
    gallery.set(x, 1, 2, 'brick').set(x, 2, 2, 'brick')
for row, y in enumerate((3, 5, 7)):
    gallery.fill(3, y, 3, 29, y, 3, 'bars' if row % 2 == 0 else 'slab')
    for x in range(4 + row, 29, 4):
        if row % 2 == 0:
            gallery.set(x, y + 1, 3, 'duck').set(x + 1, y + 1, 3, 'duck').set(x, y + 2, 3, 'duck').set(x + 2, y + 1, 3, 'beak')
        else:
            gallery.set(x, y + 1, 3, 'target').set(x + 1, y + 1, 3, 'target')
for i, x in enumerate(range(3, 30, 2)):
    gallery.set(x, 9, 3, ['pinkw', 'limew', 'bluew', 'yelw'][i % 4]).set(x, 10, 3, ['pinkw', 'limew', 'bluew', 'yelw'][i % 4])
gallery.set(16, 11, 3, 'bulb').set(6, 11, 3, 'bulb').set(26, 11, 3, 'bulb')
# The stall: a long counter with the rifles chained on, posts, canvas side walls and a sloped awning striped red and cream.
for x in range(3, 30):
    gallery.set(x, 2, 14, 'slab')
    if x % 2 == 0:
        gallery.set(x, 3, 14, 'rod')
    gallery.set(x, 1, 14, 'plank')
for x in (3, 29):
    gallery.fill(x, 1, 3, x, 10, 3, 'log').fill(x, 1, 14, x, 6, 14, 'log')
    gallery.fill(x, 1, 4, x, 5, 13, ['red', 'cream'])
for x in range(2, 31):
    for z, y in ((3, 11), (4, 11), (5, 10), (6, 10), (7, 9), (8, 9), (9, 8), (10, 8), (11, 7), (12, 7), (13, 6), (14, 6), (15, 5), (16, 5)):
        if z >= 3:
            gallery.set(x, y, z, 'rwool' if x % 2 == 0 else 'wwool')
for x in range(3, 30, 2):
    gallery.set(x, 4, 17, 'bulb')
gallery.set(16, 3, 13, 'bellb')
gallery.fill(25, 1, 10, 27, 2, 12, 'barrel')
for x, z in ((1, 18), (31, 18), (1, 4), (31, 4)):
    gallery.fill(x, 1, z, x, 8, z, 'log').set(x, 9, z, 'glow')
gallery.litter(3, 5, 29, 17, 'carpet', 0.04).decay(0.05, roles=['rwool', 'wwool'], keep=3)
gallery.loot(27, 3, 11, 'west', kind='barrel').loot(5, 1, 12, 'south')
gallery.stand(16, 1, 10, yaw=0, look='footlight')
gallery.note(16, 3, 13, 'High Score', 'Nobody runs this stall. The ducks go round anyway. We hit eleven. A bell went and something dropped into the tray. We have not found out what it was paying for.',
             'Day 4. Hit all twelve. The tray was full. The ducks looked up.', facing='south')

mirror = c.build('fairground_mirror_house', (25, 15, 27), 'the house of mirrors: the maze is the same size every time you look and is a different shape, and the way out is always where you came in',
                 lectern='lectern[facing=south]', tint='light_gray_stained_glass', white='white_concrete', blackc='black_concrete', **PAL)
mirror.fill(0, 0, 0, 24, 0, 26, 'saw')
for x in range(2, 23):
    for z in range(3, 25):
        mirror.set(x, 0, z, 'black' if (x + z) % 2 == 0 else 'wwool')
# The shell: a canvas front with a lit arch, glass roof and a maze of glass inside, made once by a fixed walk.
mirror.walls(2, 1, 3, 22, 5, 24, ['red', 'cream'])
for x in range(2, 23):
    mirror.set(x, 6, 3, 'bulb' if x % 2 == 0 else 'gold').set(x, 6, 24, 'bulb' if x % 2 == 0 else 'gold')
for y in range(1, 4):
    mirror.fill(11, y, 24, 13, y, 24, 'air')
mirror.fill(10, 1, 24, 10, 4, 24, 'copper').fill(14, 1, 24, 14, 4, 24, 'copper').fill(10, 5, 24, 14, 5, 24, 'copper')
mirror.set(12, 6, 24, 'bulb').set(11, 6, 24, 'glow').set(13, 6, 24, 'glow')
mirror.fill(3, 5, 4, 21, 5, 23, 'tint')
cells = 8
walls = {}
rand = random.Random(57)
seen = {(0, 0)}
stack = [(0, 0)]
open_ = set()
while stack:
    cx, cz = stack[-1]
    options = [(cx + dx, cz + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= cx + dx < cells and 0 <= cz + dz < cells and (cx + dx, cz + dz) not in seen]
    if not options:
        stack.pop()
        continue
    nx, nz = rand.choice(options)
    open_.add(((cx, cz), (nx, nz)))
    open_.add(((nx, nz), (cx, cz)))
    seen.add((nx, nz))
    stack.append((nx, nz))
# Cells are two wide with a wall between them; the maze is eight by eight inside the shell, entered at the south end.
ox, oz = 4, 5
size = cells * 2 + 1
for gx in range(size):
    for gz in range(size):
        wall = gx % 2 == 0 or gz % 2 == 0
        if wall:
            cx1, cz1 = (gx - 1) // 2, (gz - 1) // 2
            if gx % 2 == 0 and gz % 2 == 1 and 0 < gx < size - 1:
                if (((gx // 2) - 1, cz1), (gx // 2, cz1)) in open_:
                    wall = False
            if gz % 2 == 0 and gx % 2 == 1 and 0 < gz < size - 1:
                if ((cx1, (gz // 2) - 1), (cx1, gz // 2)) in open_:
                    wall = False
            if gx % 2 == 0 and gz % 2 == 0:
                wall = True
        if wall:
            for y in range(1, 5):
                mirror.set(ox + gx, y, oz + gz, 'glass' if (gx + gz + y) % 5 else 'bars')
mirror.fill(ox + 7, 1, oz + 7, ox + 9, 1, oz + 9, 'candy').set(ox + 8, 2, oz + 8, 'lectern')
mirror.fill(ox + 8, 1, oz + size - 1, ox + 8, 4, oz + size - 1, 'air')
mirror.fill(12, 1, 21, 12, 4, 24, 'air')
for x, z in ((3, 4), (21, 4), (3, 23), (21, 23)):
    mirror.fill(x, 1, z, x, 4, z, 'copper').set(x, 5, z, 'glow')
mirror.set(12, 4, 22, 'hang').set(8, 4, 9, 'hang').set(16, 4, 15, 'hang').set(8, 4, 17, 'hang')
mirror.decay(0.04, roles=['glass'], keep=1)
mirror.loot(ox + 9, 1, oz + 8, 'west').loot(ox + 7, 1, oz + 8, 'east', kind='barrel')
mirror.stand(ox + 8, 1, oz + 9, yaw=0, look='footlight')
mirror.note(ox + 8, 2, oz + 8, 'Way Out', 'Everyone found the middle. Nobody found the same middle. Maps do not help. The walls move when you look away, but only a little, and only to be polite.',
            'Left a ticket on the floor at the turn so we would know it. Found it again. It was torn. It was not our tear.', facing='south')

big = c.build('fairground_big_top', (55, 36, 55), 'the big top, a ring of sawdust under striped canvas with a stage at the far end: the programme says eight acts and the coat has been waiting for an audience since the first',
              lectern='lectern[facing=north]', wall2='spruce_planks', **PAL)
big.fill(0, 0, 0, 54, 0, 54, 'saw')
mx, mz = 27, 27
for x in range(55):
    for z in range(55):
        d = math.hypot(x - mx, z - mz)
        if d > 27.4:
            continue
        a = math.atan2(z - mz, x - mx)
        sector = int(math.floor((a + math.pi) / (math.pi * 2 / 16)))
        stripe = 'red' if sector % 2 == 0 else 'cream'
        # The floor: sawdust in the ring, a red band and the pale centre.
        if d <= 23.6:
            big.set(x, 0, z, 'saw' if d > 3 else 'candy')
            if 9.5 < d <= 10.6 or 18.5 < d <= 19.4:
                big.set(x, 0, z, 'red')
        # Bleachers round the back, stepping up.
        if 20.2 < d <= 25.4:
            rise = int(d - 20)
            for y in range(1, rise + 1):
                big.set(x, y, z, 'plank' if y == rise else 'red')
        # The wall and the roof, one cone of canvas laid in sixteen seams.
        if 25.4 < d <= 27.4:
            for y in range(1, 8):
                big.set(x, y, z, stripe)
        if d <= 27.4:
            ry = 8 + int(round((27.4 - d) * 25 / 27.4))
            big.set(x, ry, z, stripe)
            if d > 4:
                big.set(x, ry - 1, z, stripe)
# Bulbs round the eave, and four masts holding the canvas up with a rope across.
for deg in range(0, 360, 10):
    a = math.radians(deg)
    big.set(mx + 26 * math.cos(a), 8, mz + 26 * math.sin(a), 'bulb' if deg % 20 == 0 else 'glow')
for deg in range(45, 360, 90):
    a = math.radians(deg)
    px, pz = mx + 17.5 * math.cos(a), mz + 17.5 * math.sin(a)
    big.fill(round(px), 1, round(pz), round(px), 26, round(pz), 'log')
    big.set(px, 27, pz, 'bulb')
    big.line((px, 24, pz), (mx, 31, mz), 'chain')
big.set(mx, 34, mz, 'bulb').fill(mx, 31, mz, mx, 33, mz, 'chain').set(mx, 35, mz, 'glow')
# A trapeze over the ring.
for sx in (-6, 6):
    big.fill(mx + sx, 22, mz, mx + sx, 29, mz, 'chain')
big.fill(mx - 6, 21, mz, mx + 6, 21, mz, 'beam')
# The way in, at the north, and the stage at the south with a red proscenium and a curtain.
big.fill(mx - 2, 1, 0, mx + 2, 6, 3, 'air')
for z in range(1, 3):
    big.fill(mx - 3, 1, z, mx - 3, 6, z, 'copper').fill(mx + 3, 1, z, mx + 3, 6, z, 'copper')
big.fill(mx - 3, 7, 1, mx + 3, 7, 2, 'copper').set(mx, 8, 1, 'bulb')
big.fill(mx - 8, 1, 46, mx + 8, 2, 52, 'plank').fill(mx - 8, 3, 46, mx + 8, 3, 52, 'air')
big.fill(mx - 9, 1, 45, mx - 9, 12, 45, 'red').fill(mx + 9, 1, 45, mx + 9, 12, 45, 'red').fill(mx - 9, 13, 45, mx + 9, 13, 45, 'red')
for x in range(mx - 8, mx + 9):
    big.set(x, 13, 44, 'bulb' if x % 2 == 0 else 'gold')
for x in range(mx - 8, mx + 9):
    for y in range(8, 13):
        if abs(x - mx) > 2 or y > 9:
            big.set(x, y, 46, 'rwool')
big.fill(mx - 3, 3, 50, mx + 3, 3, 50, 'air')
big.set(mx - 6, 3, 48, 'lamp').set(mx + 6, 3, 48, 'lamp')
big.litter(5, 5, 49, 49, 'carpet', 0.03).decay(0.03, roles=['red', 'cream'], keep=9)
big.loot(mx - 12, 1, 44, 'south').loot(mx + 12, 1, 44, 'south')
big.stand(mx - 7, 3, 48, yaw=180, look='footlight')
big.note(mx, 3, 49, 'Programme', 'TONIGHT: Eight Acts. Doors at six. No re-entry. The ringmaster will be in the ring.',
         'We looked for him. His coat was in the ring and it was warm. It had a bulb along every seam. Nobody was in it. It bowed anyway. We clapped. We did not know what else to do.', facing='north')
big.lair((mx, 1, mz), (mx, 4, 49))
