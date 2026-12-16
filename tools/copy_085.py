"""Copy 85, Negative: the world as a photographic negative. A white sky and black cloud, magenta grass over blue earth, orange water, ore that glows
and armour that is black cloth with the light leaking out at every seam."""

import math

import copykit
from copykit import *  # noqa: F401,F403

c = Copy('85')
c.world(sky=0xF4F4F8, fog=0xEEEEF3, clouds=0x15151B, cloud_height=260, fog_end=280, sun_at=40, daylight=0.5, stars=0.0, sunlight=0x8A8CA8, light=0x2C2C36,
        music='minecraft:music.game', particle='ash', chance=0.002)
c.biome('contact_strips', grass=0xC0489E, foliage=0xC0489E, water=0xE8962A, sky=0xF6F6FA, fog=0xF0F0F4, particle='ash', chance=0.003, temp=0.7)
c.biome('double_exposure', grass=0xA8D0F0, foliage=0xD878C8, water=0xE8A04A, sky=0xEAE6F2, fog=0xE6E2EE, particle='smoke', chance=0.002, temp=0.6)
c.biome('burn_edge', grass=0x4A3A38, foliage=0x4A3A38, water=0xF06A1E, sky=0xFFF0E0, fog=0xF6E2CE, fog_end=170, particle='large_smoke', chance=0.004, temp=1.2)
c.biome('developing_trays', grass=0xB8C4D0, foliage=0xB8C4D0, water=0xF08A2A, sky=0xF0F4F4, fog=0xFFE9CE, particle='squid_ink', chance=0.003, temp=0.8)

c.ground('inverted_turf', 'moss', 0xB8409A, accent=0xE070C8, second=0x7A2A6A)
c.ground('blue_earth', 'speckle', 0x3E7AA6, accent=0x78B4D8, second=0x28506E)
c.ground('grain_stone', 'static', 0x6C6C78, accent=0xB0B0BC, second=0x2E2E38)
c.ground('ghost_print', 'lines', 0xEAEAF2, accent=0xBFC0D0, second=0xFFFFFF)
c.ore('silverhalide', 0xF4F6FF, 'flake', 'flakes', 'plate', host='grain_stone')
c.ore('fixer', 0xFF9A2E, 'vein', 'lump', 'drop', host='blue_earth')
c.ore('obverse', 0xE062C4, 'eye', 'twins', 'disc', host='ghost_print')
c.ore('darkslide', 0x3C3C58, 'bar', 'block', 'ingot', host='ghost_print')
c.icon('blank_plate', 0xF0F0F8, ['..kkkkkkkkkkkk..', '.kkkkkkkkkkkkkk.', 'kk111111111112kk', 'kk111111111122kk', 'kk111111111222kk', 'kk111111112222kk', 'kk111111122222kk',
                                  'kk111111222222kk', 'kk111112222222kk', 'kk111122222233kk', 'kk111222222333kk', 'kk112222223333kk', 'kk122222233333kk', '.kkkkkkkkkkkkkk.',
                                  '..kkkkkkkkkkkk..'], k=0x1A1A22)
c.food('stop_bath', 'jar', 0xD8E8F0, a=0xF8FCFF, b=0xFFFFFF, c=0x2A2A34)
c.food('proof_roll', 'wrap', 0xEEEAE0, a=0xFFFFFF, b=0x3A3A44, c=0x8A8A98)

black = c.mat('c85_black', 'enamel', 0x14141A)
white = c.mat('c85_white', 'enamel', 0xF2F2F8)
silver = c.mat('c85_silver', 'metal', 0xC4C8D4)
film = c.mat('c85_film', 'satin', 0x24201C)
cloth = c.mat('c85_cloth', 'cloth', 0x1A1A20)
leather = c.mat('c85_leather', 'leather', 0x2A2622)
lens = c.mat('c85_lens', 'crystal', 0xB8D8F0)
glow = c.mat('c85_glow', 'energy', 0xFFFFFF)


@model('splicing_blade', grip=(8, 1), motion='greatsword')
def splicing_blade(m):
    """A strip of film made into a sword: black base with a sprocket hole down each edge, three frames of white with a dark picture in each and a diamond point."""
    haft(m, -6, 5, 1.8, leather, silver, [(-5, -3), (0, 2)])
    m.box(4.6, 5, 7, 11.4, 6.6, 9, silver)
    m.cone(8, 6.6, 7.8, 2.6, 2.6, silver, steps=1, facets=12)
    m.box(6.0, 7.8, 7.2, 10.0, 28.6, 8.8, film)
    for i in range(9):
        y = 9 + i * 2.1
        m.box(5.8, y, 7.1, 6.4, y + 1.0, 8.9, white)
        m.box(9.6, y, 7.1, 10.2, y + 1.0, 8.9, white)
    for y0 in (9.6, 15.4, 21.2):
        m.box(6.9, y0, 6.9, 9.1, y0 + 5.0, 9.1, white)
        m.box(7.2, y0 + 0.7, 6.8, 8.8, y0 + 4.3, 9.2, black)
    m.box(6.0, 28.6, 7.2, 10.0, 29.6, 8.8, film)
    m.rbox(8, 30.4, 8, 2.4, 2.4, 1.6, film, axis='z', angle=45)
    m.box(5.5, 8, 7.3, 5.8, 28.6, 8.7, glow, glow=True)


@model('tripod_spear', grip=(8, 6), motion='polearm')
def tripod_spear(m):
    """A black pole with a lens hood for a point, a ring of light round its foot, and three splayed legs at the heel with a hub on top of them."""
    m.box(7, -10, 7, 9, 24, 9, black)
    for y in (-6, 2, 10, 18):
        m.box(6.5, y, 6.5, 9.5, y + 1, 9.5, silver)
    m.cone(8, 24, 25.2, 3.4, 3.4, silver, steps=1, facets=10)
    m.cone(8, 25.2, 31.5, 2.6, 0.4, black, steps=6, facets=10)
    m.box(5.2, 25.4, 7.6, 10.8, 26.2, 8.4, glow, glow=True)
    m.box(7.6, 25.4, 5.2, 8.4, 26.2, 10.8, glow, glow=True)
    m.box(6.4, -10.6, 6.4, 9.6, -8.6, 9.6, silver)
    m.beam((8, -9.5, 8), (3, -13.5, 8), 1.4, 1.4, black, plane='xy')
    m.beam((8, -9.5, 8), (13, -13.5, 8), 1.4, 1.4, black, plane='xy')
    m.beam((8, -9.5, 8), (8, -13.5, 3.5), 1.4, 1.4, black, plane='yz')


bow('aperture_bow', black, silver, white, accent=silver, glow=glow, length=36, style='recurve', string='white_wool')


@model('shutter_maul', grip=(8, 0), motion='hammer')
def shutter_maul(m):
    """A lens barrel on a haft with rings of silver round it. The top is a six bladed shutter with the light showing through the middle."""
    haft(m, -8, 14, 1.8, 'wood_dark_oak', silver, [(-7, -5), (8, 10)], cap=silver)
    m.cone(8, 14, 27, 5.8, 5.8, black, steps=3, facets=12)
    for y in (15.2, 21.0, 25.6):
        m.cone(8, y, y + 1.2, 6.3, 6.3, silver, steps=1, facets=12)
    m.cone(8, 27, 28, 4.6, 4.6, silver, steps=1, facets=12)
    for i in range(6):
        a = math.radians(i * 60)
        m.rbox(8 + math.cos(a) * 2.5, 28.5, 8 + math.sin(a) * 2.5, 3.2, 0.8, 1.2, white, axis='y', angle=i * 60 + 90)
    m.box(7.0, 28, 7.0, 9.0, 29, 9.0, glow, glow=True)
    m.box(11.6, 12, 7, 14, 17, 9, black)


@model('flashgun', grip=(8, 2), motion='emitter')
def flashgun(m):
    """A square flash on a pistol grip: a black housing with silver fins down both sides, a lit diffuser on the face and a battery under the handle."""
    haft(m, -8, 6, 1.7, black, silver, [(-6, -4)], cap=silver)
    m.box(5.6, 6, 6.6, 10.4, 8, 9.4, silver)
    m.box(4.6, 8, 5, 11.4, 22, 11, black)
    m.box(4.2, 22, 4.6, 11.8, 23.2, 11.4, silver)
    m.box(5.4, 23.2, 5.8, 10.6, 24.2, 10.2, glow, glow=True)
    for y in (10, 13, 16, 19):
        m.box(3.4, y, 6, 4.6, y + 1, 10, silver)
        m.box(11.4, y, 6, 12.6, y + 1, 10, silver)
    m.box(8.8, 0, 5.2, 9.6, 3, 6.4, silver)
    m.box(10, -6, 6.4, 13, 2, 9.6, black)


pickaxe('loupe_pick', silver, 'wood_dark_oak', black, accent=lens, length=22, style='straight')
toolaxe('cropping_axe', silver, 'wood_dark_oak', black, accent=white, length=21, style='broad')
shovel('tray_spade', white, 'wood_dark_oak', black, length=24, style='spade')
hoe('clip_rake', 'steel', 'wood_dark_oak', black, length=24, style='hoe')
fishing_rod('film_rod', 'wood_bamboo', film, silver, accent=glow, length=36, style='reel')


@model('lens_cap', kind='block')
def lens_cap(m):
    m.cone(8, 1, 3.6, 5.8, 5.8, black, steps=2, facets=14)
    m.cone(8, 3.6, 4.4, 4.6, 4.6, silver, steps=1, facets=14)
    m.box(6.2, 4.4, 6.2, 9.8, 4.8, 9.8, black)
    m.box(13, 1, 7.4, 15, 1.8, 8.6, film)
    m.box(7.6, 3.4, 11.2, 8.4, 3.9, 11.9, glow, glow=True)


@model('grey_card', kind='block')
def grey_card(m):
    m.box(2.4, 1, 3.4, 13.6, 2, 12.6, 'enamel_light_gray')
    m.box(3.2, 2, 4.2, 12.8, 2.4, 11.8, 'enamel_gray')
    m.box(3.2, 2, 4.2, 5.4, 2.8, 5.8, white)
    m.box(10.6, 2, 10.2, 12.8, 2.8, 11.8, black)
    m.box(7.2, 2.4, 7.2, 8.8, 2.8, 8.8, glow, glow=True)


@model('umbra_lamp', kind='block')
def umbra_lamp(m):
    m.box(5, 1, 5, 11, 2.4, 11, black)
    m.cone(8, 2.4, 3.4, 3.6, 3.6, silver, steps=1, facets=10)
    m.cone(8, 3.4, 8.6, 3.0, 3.0, 'obsidian', steps=3, facets=10)
    m.cone(8, 5.4, 6.2, 3.7, 3.7, white, steps=1, facets=10)
    m.cone(8, 8.6, 9.6, 3.6, 3.6, silver, steps=1, facets=10)
    m.box(7.5, 9.6, 7.5, 8.5, 12, 8.5, silver)
    m.arc(8, 12.6, 1.9, 0, 180, 0.7, 0.7, silver)


@model('lightproof_helmet', kind='worn', gui=ICON_VIEW)
def lightproof_helmet(m):
    m.box(0.8, 4.0, 0.8, 15.2, 14.0, 15.2, cloth)
    m.box(-0.4, -1.5, -0.4, 16.4, 5.0, 16.4, cloth)
    m.cone(8, 14, 23, 7.4, 1.2, cloth, steps=5, facets=4)
    m.box(1.6, -2.4, 12.4, 14.4, 8, 15.8, cloth)
    m.box(2.6, 7.6, 0.4, 13.4, 9.0, 1.0, glow, glow=True)
    m.box(2.2, 9.0, 0.4, 13.8, 9.6, 1.0, silver)
    m.box(2.2, 7.0, 0.4, 13.8, 7.6, 1.0, silver)
    for x in (4.0, 8.0, 12.0):
        m.box(x - 0.4, 14, 0.6, x + 0.4, 20, 15.4, cloth)
    m.box(-0.2, 0.2, 0.2, 0.4, 0.8, 15.8, glow, glow=True)
    m.box(15.6, 0.2, 0.2, 16.2, 0.8, 15.8, glow, glow=True)


@model('lightproof_chestplate', kind='worn', gui=ICON_VIEW)
def lightproof_chestplate(m):
    m.box(4, 2.6, 5.4, 12, 13, 10.6, cloth)
    m.box(3.8, 2.4, 5.2, 12.2, 3.0, 10.8, glow, glow=True)
    for x0, x1 in ((1, 4.2), (11.8, 15)):
        for i in range(4):
            m.box(x0 - i * 0.3 * (1 if x0 < 8 else -1), 9.6 + i * 1.5, 4.8 - i * 0.2, x1 + i * 0.3 * (1 if x0 > 8 else -1), 10.8 + i * 1.5, 11.2 + i * 0.2, cloth if i % 2 == 0 else silver)
        m.box(x0, 8.6, 4.8, x1, 9.2, 11.2, glow, glow=True)
    for i in range(8):
        a = math.radians(i * 45)
        m.rbox(8 + math.cos(a) * 2.6, 8.0 + math.sin(a) * 2.6, 4.9, 2.4, 0.9, 0.5, white, axis='z', angle=i * 45 + 90)
    m.box(7.2, 7.2, 4.7, 8.8, 8.8, 5.0, glow, glow=True)
    m.beam((4.2, 12.6, 4.8), (11.8, 4.0, 4.8), 1.8, 0.5, film, plane='xy')
    m.box(3.8, 2.4, 5.2, 12.2, 3.0, 10.8, glow, glow=True)


icons('lightproof', pieces=('leggings', 'boots'), main=cloth, trim=silver, dark=black, accent=white, lit=glow, legs='full', boots='tall')


@armor('lightproof')
def lightproof(s):
    """Black cloth from the head down with nothing on it but light: a white slit for the eyes, a peaked hood, a ring of white blades on the chest and a white line at every joint.
    Behind it a long black cape lined with white."""
    s.ramp('cloth', ['4C4C5C', '34343F', '202029', '0E0E14'], 'KkdD')
    s.ramp('seam', ['FFFFFF', 'E2E8F8', 'A8B4D8'], 'WwY')
    s.ramp('steel', ['D8DCE8', '9CA2B4', '5A6074'], 'SsN')
    s.dot('L', 0xFFFFFF)

    h = s.head
    h.shade('cloth')
    h.map('f', ['KKkkkkKK', 'KkddddkD', 'kdddddDD', 'NWWWWWWN', 'kdddddDD', 'KkddddkD', 'kkdDDdkD', 'DDDDDDDD'])
    h.map('r', ['KKkkkkKK', 'KkdkkdkD', 'kkdkkdkD', 'kdkddkdD', 'kkdkkdkD', 'kdkddkdD', 'kkdDDdkD', 'DDDDDDDD'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['KKkkkkKK', 'KkdkkdkD', 'kkdkkdkD', 'kdkddkdD', 'kkdkkdkD', 'kdkddkdD', 'kkdDDdkD', 'DDDDDDDD'])
    h.map('t', ['KKKKKKKK', 'KkkddkkD', 'KkdddkkD', 'KkdDDdkD', 'KkdDDdkD', 'KkdddkkD', 'KkkddkkD', 'DDDDDDDD'])
    s.hat.map('f', ['kKKKKKKk', 'KkkkkkkD', '........', '........', '........', '........', '........', '........'])
    for face in 'rlb':
        s.hat.map(face, ['kKKKKKKk', 'KkkdkkdD', 'kkdkkdkD', 'KkdkkdkD', 'kdkkdkkD', 'KkdkkdkD', 'kdDkDdkD', 'DDDDDDDD'])
    s.hat.notch('b', 'b', [0, 1, 0, 2, 1, 0, 2, 0])
    s.hat.map('t', ['.KKKKKK.', 'KkkkkkkD', 'KkkddkkD', 'KkkddkkD', 'KkkddkkD', 'KkkddkkD', 'KkkkkkkD', '.DDDDDD.'])

    b = s.body
    b.shade('cloth')
    b.bands('cloth', (3, 12), step=4)
    b.map('f', ['WwwwwwwW'])
    b.map('f', ['_wWWw_', 'W____W', 'W_LL_W', 'W_LL_W', 'W____W', '_wWWw_'], x=1, y=2)
    b.map('f', ['wwwwwwww'], y=10)
    b.map('b', ['WwwwwwwW'])
    b.vline('b', 3, 1, 10, 'W')
    b.vline('b', 4, 1, 10, 'w')
    b.map('b', ['wwwwwwww'], y=10)
    for face in 'rl':
        b.map(face, ['WwwW'], y=0)
        b.map(face, ['wwww'], y=10)
    a = s.arm
    a.shade('cloth')
    for face in 'frbl':
        a.map(face, ['WwwW'], y=0)
        a.map(face, ['wWWw'], y=4)
        a.map(face, ['wwww'], y=8)
        a.map(face, ['NssN'], y=10)
    a.map('t', ['KkkD', 'kddk', 'kddk', 'DDDD'])
    w = s.waist
    w.shade('cloth')
    for face in 'fb':
        w.map(face, ['wwwwwwww'], y=6)
    for face in 'rl':
        w.map(face, ['wwww'], y=6)
    g = s.leg
    g.shade('cloth')
    for face in 'frbl':
        g.map(face, ['wwww'], y=0)
        g.map(face, ['wWWw'], y=5)
        g.map(face, ['wwww'], y=10)
    f = s.foot
    f.shade('cloth')
    for face in 'frbl':
        f.map(face, ['WwwW', 'KkkD', 'KkkD', 'kdDd', 'NssN', 'NNNN'], y=6)
    f.map('f', ['WwwW', 'KkkD', 'KkkD', 'SssN', 'SssN', 'NNNN'], y=6)
    f.map('u', ['NNNN', 'NddN', 'NddN', 'NNNN'])

    wings(s, 'cloth', 'cape', lining='seam', edge='cloth')
    k = s.wing
    for x in range(10):
        k.put('b', x, 17, 'W')
        k.put('b', x, 0, 'w')
    for y in range(2, 17, 3):
        k.put('b', 8, y, 'w')
        k.put('f', 1, y, 'K')
        k.put('f', 8, y, 'K')


# Who is out there.

@humanoid('negative_afterimage')
def afterimage(s):
    """What is left on the eye after a light goes out: a black figure with a white edge to everything, white eyes and a square halo standing behind the head."""
    s.ramp('shade', ['3A3A46', '24242E', '14141C', '08080C'], 'SsdD')
    s.ramp('rim', ['FFFFFF', 'E4E8F8', 'B4BCD8'], 'RrY')
    s.cover('shade')
    for part in (s.body, s.arm, s.leg):
        part.shade('shade')
    s.body.vline('f', 0, 0, 12, 'R').vline('f', 7, 0, 12, 'r').rect('f', 0, 0, 8, 1, 'R')
    s.arm.shade('shade', tone=1)
    for face in 'frbl':
        s.arm.vline(face, 0, 0, 12, 'R')
        s.arm.rect(face, 0, 5, 4, 6, 'r')
    s.leg.shade('shade', tone=2)
    for face in 'frbl':
        s.leg.vline(face, 3, 0, 12, 'r')
    s.head.shade('shade')
    s.head.rect('f', 0, 0, 8, 8, 'd')
    s.head.rect('f', 1, 3, 3, 4, 'R').rect('f', 5, 3, 7, 4, 'R')
    s.head.vline('f', 0, 0, 8, 'r').vline('f', 7, 0, 8, 'r').rect('f', 0, 0, 8, 1, 'r')
    k = s.kit
    k.at(0, 5.8, -5.2, 12, 0.8, 0.6, 'FFFFFF')
    k.at(0, -5.8, -5.2, 12, 0.8, 0.6, 'FFFFFF')
    k.at(-5.8, 0, -5.2, 0.8, 12, 0.6, 'E4E8F8')
    k.at(5.8, 0, -5.2, 0.8, 12, 0.6, 'E4E8F8')


@humanoid('negative_strobe')
def strobe(s):
    """A thin black body with a flash gun for a head: a silver reflector of stepped squares, a white bulb at the middle of it, and ribs of light down the chest."""
    s.ramp('shade', ['3A3A46', '24242E', '14141C', '08080C'], 'SsdD')
    s.ramp('rim', ['FFFFFF', 'E4E8F8', 'B4BCD8'], 'RrY')
    s.cover('shade')
    for part in (s.body, s.arm, s.leg, s.head):
        part.shade('shade')
    for x in (1, 3, 5, 7):
        s.body.vline('f', x, 1, 11, 'R' if x % 4 == 3 else 'r')
    s.body.rect('f', 0, 0, 8, 1, 'R')
    for face in 'frbl':
        s.arm.rect(face, 0, 5, 4, 6, 'R')
        s.leg.rect(face, 0, 5, 4, 6, 'r')
    k = s.kit
    for i, r in enumerate((10.4, 8.6, 6.8, 5.0)):
        k.at(0, 0, 4.4 + i * 0.8, r, r, 0.8, 'F0F4FF' if i % 2 == 0 else '5A6074')
    k.at(0, 0, 7.4, 2.6, 2.6, 1.2, 'FFFFFF')
    k.at(0, 6.4, 0, 2, 2.4, 2, '9CA2B4')


@humanoid('negative_sitter')
def sitter(s):
    """The one who stayed to take the picture: a coat that is a strip of film with the holes down both sides, a camera for a head with a lens in the front and a spool on each side of the top."""
    s.ramp('film', ['4A4238', '342E26', '221E18', '100E0A'], 'FfoO')
    s.ramp('rim', ['FFFFFF', 'E4E8F8', 'B4BCD8'], 'RrY')
    s.cover('film')
    s.body.shade('film')
    for y in (1, 4, 7, 10):
        s.body.dots('f', 'R', (0, y), (7, y))
        s.body.dots('b', 'r', (0, y), (7, y))
    s.body.rect('f', 2, 1, 6, 5, 'o').rect('f', 2, 6, 6, 10, 'R')
    s.arm.shade('film', tone=1)
    s.leg.shade('film', tone=2)
    s.head.shade('film')
    s.head.rect('f', 0, 0, 8, 8, 'O')
    k = s.kit
    k.at(0, 0, 4.6, 5.4, 5.4, 3.2, '221E18')
    k.at(0, 0, 6.4, 4.0, 4.0, 1.0, 'B4BCD8')
    k.at(0, 0, 7.0, 2.4, 2.4, 0.5, 'B8D8F0')
    k.at(0, 4.6, 0.0, 3.0, 1.6, 2.4, '342E26')
    for x in (-3.2, 3.2):
        k.at(x, 5.4, 1.4, 5.0, 1.2, 5.0, 'B0B6C4')
        k.at(x, 5.4, 1.4, 2.0, 1.4, 2.0, '14141A')


# Where they were. A floor is at y 0 and people stand at y 1.

dark = c.build('negative_darkroom', (27, 17, 23), 'the developing room at the edge of the strips: the lock on the door was built to keep the light out and it keeps everything else out too',
               grain='cc:grain_stone', ghost='cc:ghost_print', earth='cc:blue_earth', black='black_concrete', gray='gray_concrete', pale='light_gray_concrete', white='white_concrete',
               plank='dark_oak_planks', slab='dark_oak_slab[type=top]', stool='dark_oak_slab[type=bottom]', bars='iron_bars', chain='iron_chain[axis=y]', iron='iron_block',
               bath1='yellow_stained_glass', bath2='white_stained_glass', bath3='orange_stained_glass', safe='red_candle[candles=2,lit=true]', redglass='red_stained_glass',
               shelf='chiseled_bookshelf[facing=west]', carto='cartography_table', barrel='barrel[facing=up]', door='iron_door[facing=south,half=lower,hinge=left]',
               door2='iron_door[facing=south,half=upper,hinge=left]', fence='dark_oak_fence', carpet='white_carpet', gcarpet='gray_carpet', lens='observer[facing=down]',
               cone='white_stained_glass', quartz='quartz_block', pillar='quartz_pillar[axis=y]')
dark.fill(0, 0, 0, 26, 0, 22, ['grain', 'grain', 'ghost', 'earth'])
dark.fill(2, 0, 2, 24, 0, 20, ['black', 'black', 'gray'])
dark.walls(2, 1, 2, 24, 6, 20, ['black', 'black', 'gray'])
dark.fill(2, 7, 2, 24, 7, 20, ['black', 'gray'])
for x, z in ((2, 2), (24, 2), (2, 20), (24, 20), (13, 2), (2, 11), (24, 11)):
    dark.fill(x, 1, z, x, 7, z, 'gray')
dark.walls(2, 6, 2, 24, 6, 20, 'pale')
dark.fill(4, 8, 4, 22, 8, 18, ['black', 'gray']).fill(7, 9, 7, 19, 9, 15, 'black').fill(10, 10, 9, 16, 10, 13, 'gray')
for cx, cz in ((20, 15), (6, 6)):
    dark.tower(cx, 8, 14, cz, 1.5, 'gray', inside='black')
    dark.disc(cx, 15, cz, 2.2, 'pale')
for z in (6, 10, 14):
    dark.fill(2, 3, z, 2, 5, z + 1, 'redglass').fill(24, 3, z, 24, 5, z + 1, 'redglass')
dark.fill(8, 0, 21, 18, 0, 22, 'white').fill(8, 1, 21, 8, 5, 22, 'black').fill(18, 1, 21, 18, 5, 22, 'black').fill(8, 6, 21, 18, 6, 22, 'pale').fill(9, 5, 21, 17, 5, 22, 'black')
dark.fill(11, 1, 20, 11, 5, 20, 'white').fill(15, 1, 20, 15, 5, 20, 'white').fill(11, 5, 20, 15, 5, 20, 'white')
dark.fill(13, 1, 20, 13, 2, 20, 'air').set(13, 1, 20, 'door').set(13, 2, 20, 'door2')
# The light lock: a baffle and two returns so there is no line from the door to the room.
dark.fill(10, 1, 17, 16, 5, 17, 'black').fill(10, 1, 18, 10, 5, 19, 'black').fill(16, 1, 18, 16, 5, 19, 'black').fill(11, 1, 17, 11, 3, 17, 'air')
dark.fill(11, 1, 19, 15, 1, 19, 'gcarpet').fill(11, 1, 16, 11, 1, 17, 'gcarpet')
# The west bench with the three baths in a row, a safelight over each.
dark.fill(3, 1, 4, 5, 1, 14, 'plank')
for z0, bath in ((4, 'bath1'), (8, 'bath2'), (12, 'bath3')):
    dark.fill(3, 2, z0, 5, 2, z0 + 2, 'black').set(4, 2, z0 + 1, bath).set(4, 3, z0 + 1, 'safe')
dark.fill(3, 2, 7, 5, 2, 7, 'slab').fill(3, 2, 11, 5, 2, 11, 'slab')
# The enlarger on the east side: a column, an arm, a head and the cone of light it would throw on the easel.
dark.fill(20, 1, 4, 22, 1, 7, 'plank').set(21, 2, 6, 'quartz').fill(21, 2, 5, 21, 2, 5, 'white')
dark.fill(21, 2, 4, 21, 6, 4, 'iron').fill(21, 6, 5, 21, 6, 6, 'iron').fill(20, 7, 5, 22, 8, 7, 'black').set(21, 6, 6, 'lens').fill(21, 3, 6, 21, 5, 6, 'cone')
# The drying cord with its sheets, white one way and black the other.
dark.fill(5, 1, 10, 5, 5, 10, 'gray').fill(21, 1, 10, 21, 5, 10, 'gray').fill(6, 5, 10, 20, 5, 10, 'bars')
for i, x in enumerate(range(7, 20, 3)):
    for y in range(3, 5):
        dark.fill(x, y, 10, x + 1, y, 10, 'white' if i % 2 == 0 else 'black')
    dark.set(x, 5, 10, 'fence').set(x + 1, 5, 10, 'fence')
# Shelves of paper, the map table, the sink and stools.
dark.fill(23, 1, 12, 23, 3, 17, 'shelf').set(20, 1, 15, 'carto').fill(17, 1, 16, 18, 1, 16, 'barrel').set(23, 4, 14, 'safe').set(16, 2, 15, 'safe')
dark.fill(15, 1, 8, 18, 1, 8, 'plank').fill(15, 2, 8, 18, 2, 8, 'slab').set(8, 1, 6, 'stool').set(8, 1, 12, 'stool')
dark.fill(12, 1, 2, 14, 4, 2, 'redglass')
dark.litter(3, 3, 23, 16, 'carpet', 0.04).decay(0.04, roles=['black', 'gray'], keep=2)
dark.loot(22, 1, 15, 'west').loot(4, 1, 16, 'east', kind='barrel')
dark.stand(19, 1, 17, yaw=180, look='lightproof')
dark.note(16, 3, 8, 'Developing Log', 'Frame 1. Nothing came up in the tray. Left it the full time.\nFrame 2. Left it twice as long. Nothing.',
          'Frame 9. It came up all at once and it was this room with me in it, seen from the wrong side.\nI have stopped looking at the prints. I am not sure who started.', facing='south')

line = c.build('negative_drying_line', (45, 23, 15), 'the line where the big prints were hung to dry: nobody took them down, and a print that stays up long enough stops being a copy of anything',
               grain='cc:grain_stone', ghost='cc:ghost_print', earth='cc:blue_earth', black='black_concrete', gray='gray_concrete', white='white_concrete', iron='iron_block', bars='iron_bars',
               chain='iron_chain[axis=y]', fence='dark_oak_fence', rod='lightning_rod', plank='dark_oak_planks', slab='dark_oak_slab[type=top]', barrel='barrel[facing=up]',
               door='iron_door[facing=south,half=lower,hinge=left]', door2='iron_door[facing=south,half=upper,hinge=left]', glass='black_stained_glass', carpet='white_carpet',
               safe='red_candle[candles=2,lit=true]', pale='light_gray_concrete')
line.fill(0, 0, 0, 44, 0, 14, ['grain', 'grain', 'ghost', 'earth'])
line.fill(0, 0, 7, 44, 0, 7, ['pale', 'gray'])
# Four pylons, a cable on each pair that sags in the middle and the pegs and chains the sheets hang from.
for px in (3, 41):
    for pz in (3, 12):
        line.fill(px, 1, pz, px, 21, pz, 'iron').fill(px - 1, 1, pz, px - 1, 3, pz, 'gray').fill(px + 1, 1, pz, px + 1, 3, pz, 'gray').set(px, 22, pz, 'rod')
        line.fill(px, 19, pz - 1, px, 19, pz + 1, 'iron')
cable = {x: 21 - round(2 * math.sin(math.pi * (x - 3) / 38)) for x in range(3, 42)}
for pz in (3, 12):
    for x in range(3, 42):
        line.set(x, cable[x], pz, 'bars')


def sheet(x0, z, tall, kind):
    """One print, seven wide: a white margin and a picture of hills that is the negative of the one beside it."""
    top = 17
    line.fill(x0, top - tall + 1, z, x0 + 6, top, z, 'white')
    heights = [[3, 6, 8, 5, 3], [2, 4, 3, 7, 9], [5, 8, 6, 3, 2], [4, 3, 6, 9, 5]][kind % 4]
    for i, ht in enumerate(heights):
        for y in range(1, tall - 1):
            ground = y <= ht
            line.set(x0 + 1 + i, top - tall + 1 + y, z, ('black' if ground else 'white') if kind < 4 else ('white' if ground else 'black'))
    for px in (x0 + 1, x0 + 5):
        line.set(px, top + 1, z, 'fence')
        line.fill(px, top + 2, z, px, cable[px] - 1, z, 'chain') if cable[px] > top + 2 else None


for i, x0 in enumerate((6, 14, 22, 30)):
    sheet(x0, 3, 11, i + (0 if i % 2 == 0 else 4))
for i, x0 in enumerate((10, 18, 26, 34)):
    sheet(x0, 12, 11, i + (4 if i % 2 == 0 else 0))
# The booth between the rows, where the keeper sat.
line.walls(19, 1, 6, 25, 4, 10, ['gray', 'gray', 'black']).fill(19, 5, 6, 25, 5, 10, 'black').fill(22, 1, 6, 22, 2, 6, 'air').set(22, 1, 6, 'door').set(22, 2, 6, 'door2')
line.fill(20, 1, 7, 24, 1, 9, 'carpet').fill(24, 1, 8, 24, 1, 8, 'plank').fill(24, 2, 8, 24, 2, 8, 'slab').set(24, 3, 7, 'safe').fill(20, 1, 9, 21, 1, 9, 'barrel')
line.fill(20, 2, 6, 21, 3, 6, 'glass').fill(23, 2, 10, 24, 3, 10, 'glass')
line.litter(2, 2, 42, 12, 'carpet', 0.03).decay(0.03, roles=['white'], keep=6)
line.loot(20, 1, 8, 'east').loot(23, 1, 9, 'north', kind='barrel')
line.stand(30, 1, 8, yaw=90, look='lightproof')
line.note(24, 3, 8, 'Line Keeper', 'The prints were hung to dry. They are still drying. They are not getting drier. They are getting larger.',
          'I measured one in spring and one in autumn. I did not write down which. The hills in the picture have been moving. They were not hills I took.', facing='west')

studio = c.build('negative_studio', (31, 22, 27), 'the portrait studio: there is one chair and a backdrop and a great deal of light, and the light is why the rest of it is so quiet',
                 grain='cc:grain_stone', ghost='cc:ghost_print', earth='cc:blue_earth', black='black_concrete', gray='gray_concrete', white='white_concrete', pale='light_gray_concrete',
                 iron='iron_block', bars='iron_bars', lamp='sea_lantern', glass='white_stained_glass', tint='tinted_glass', cloth='black_wool', chair='dark_oak_stairs[facing=south]',
                 plank='dark_oak_planks', slab='dark_oak_slab[type=top]', barrel='barrel[facing=up]', door='iron_door[facing=east,half=lower,hinge=left]',
                 door2='iron_door[facing=east,half=upper,hinge=left]', lens='observer[facing=south]', rod='lightning_rod', carpet='white_carpet', gcarpet='gray_carpet',
                 shelf='chiseled_bookshelf[facing=south]', pane='glass_pane', chain='iron_chain[axis=y]', smoke='gray_stained_glass')
studio.fill(0, 0, 0, 30, 0, 26, ['grain', 'grain', 'ghost', 'earth'])
studio.fill(2, 0, 1, 28, 0, 24, ['white', 'white', 'pale'])
studio.walls(1, 1, 1, 29, 14, 25, ['black', 'black', 'gray'])
studio.fill(1, 15, 1, 29, 15, 25, 'black')
studio.fill(3, 16, 3, 27, 16, 23, ['black', 'gray']).fill(9, 16, 8, 21, 16, 18, 'tint').walls(8, 17, 7, 22, 18, 19, 'gray').fill(8, 19, 7, 22, 19, 19, 'black').fill(11, 19, 10, 19, 19, 16, 'tint')
studio.fill(9, 15, 8, 21, 15, 18, 'tint')
studio.arc(15, 10, 25, 5, 0, 360, 'white', axis='z').arc(15, 10, 25, 3.4, 0, 360, 'white', axis='z').fill(14, 9, 25, 16, 11, 25, 'glass')
for x in range(1, 30, 4):
    studio.fill(x, 1, 1, x, 15, 1, 'gray').fill(x, 1, 25, x, 15, 25, 'gray')
studio.fill(13, 1, 25, 17, 6, 25, 'air').fill(12, 7, 25, 18, 7, 25, 'gray')
# The cyclorama: a white wall that curves down into the floor, so there is no corner for the eye to find.
for z in range(2, 8):
    h = round(5 - math.sqrt(max(0, 25 - (7 - z) ** 2)))
    studio.fill(2, 1, z, 28, h, z, 'white')
studio.fill(2, 1, 2, 28, 13, 2, 'white')
# The camera on its tripod, the chair it is pointed at and the lights either side.
cx, cz = 15, 19
for dx, dz in ((-3, 2), (3, 2), (0, -3)):
    studio.line((cx, 7, cz), (cx + dx, 1, cz + dz), 'iron')
studio.fill(cx - 1, 8, cz - 1, cx + 1, 9, cz + 1, 'black').set(cx, 8, cz - 2, 'lens').fill(cx, 9, cz - 2, cx, 9, cz - 2, 'iron').fill(cx - 1, 10, cz - 1, cx + 1, 10, cz + 1, 'cloth')
studio.set(15, 1, 8, 'chair').fill(14, 1, 7, 16, 1, 7, 'gcarpet')
for sx in (6, 24):
    studio.fill(sx, 1, 12, sx, 8, 12, 'iron').fill(sx - 2, 9, 11, sx + 2, 13, 13, 'white').fill(sx - 1, 10, 11, sx + 1, 12, 11, 'lamp').fill(sx - 1, 10, 12, sx + 1, 12, 12, 'lamp')
# The reflector: an umbrella of white turned to the light, on a pole.
for i in range(5):
    studio.disc(10, 8 + i, 20, 4 - i * 0.8, 'white', inner=max(0, 3.4 - i * 0.8) if i < 4 else 0)
studio.fill(10, 1, 20, 10, 8, 20, 'iron')
# The dressing room in the south east corner: the one dark part of the building.
studio.walls(23, 1, 17, 28, 5, 24, 'black').fill(23, 6, 17, 28, 6, 24, 'black').fill(23, 1, 20, 23, 2, 20, 'air').set(23, 1, 20, 'door').set(23, 2, 20, 'door2')
studio.fill(24, 1, 18, 27, 1, 23, 'gcarpet').fill(27, 1, 22, 27, 3, 23, 'shelf').fill(25, 1, 18, 26, 1, 18, 'barrel').set(24, 3, 18, 'pane')
studio.set(3, 14, 3, 'chain').fill(3, 8, 3, 3, 13, 3, 'chain')
for x in (5, 8, 11, 14, 17, 20, 23):
    studio.fill(x, 8 + (x % 3), 3, x + 1, 13, 3, 'cloth' if x % 2 else 'gray')
studio.litter(3, 8, 28, 24, 'carpet', 0.03).decay(0.03, roles=['white'], keep=4)
studio.loot(25, 1, 22, 'west').loot(4, 1, 20, 'east', kind='barrel')
studio.stand(15, 1, 10, yaw=0, look='lightproof')
studio.note(15, 2, 12, 'Sitting Notes', 'One chair, one sitter, one hundred and forty shots. In none of them is anyone in the chair.',
            'The sitter on the last shot is the chair. I checked. I then turned the lights off and the chair was still there, lit.', facing='south')

boss = c.build('negative_light_table', (55, 34, 55), 'the table under the enlarger, where the last plate was set down to be exposed: the lamp is on and the plate is still waiting to find out what it is',
               grain='cc:grain_stone', ghost='cc:ghost_print', earth='cc:blue_earth', black='black_concrete', gray='gray_concrete', white='white_concrete', pale='light_gray_concrete',
               iron='iron_block', lamp='sea_lantern', glass='white_stained_glass', cloth='black_wool', bars='iron_bars', chain='iron_chain[axis=y]', rod='lightning_rod',
               safe='red_candle[candles=2,lit=true]', lectern='lectern[facing=north]', carpet='white_carpet', obs='observer[facing=down]')
boss.fill(0, 0, 0, 54, 0, 54, ['grain', 'earth', 'ghost'])
boss.disc(27, 0, 27, 26, 'black').disc(27, 0, 27, 25.6, 'gray', inner=24.4)
for i in range(7, 48):
    boss.set(i, 0, 7, 'white').set(i, 0, 47, 'white').set(7, 0, i, 'white').set(47, 0, i, 'white')
boss.disc(27, 0, 27, 9, 'pale').disc(27, 0, 27, 7, 'white').disc(27, 0, 27, 6.4, 'lamp', inner=5.4).disc(27, 0, 27, 4.6, 'white')
# Sprocket pillars at the four corners, each with square holes cut through it.
for px, pz in ((5, 5), (46, 5), (5, 46), (46, 46)):
    boss.fill(px - 2, 1, pz - 2, px + 2, 18, pz + 2, 'gray')
    for y0 in (4, 9, 14):
        boss.fill(px - 1, y0, pz - 3, px + 1, y0 + 1, pz + 3, 'air').fill(px - 3, y0, pz - 1, px + 3, y0 + 1, pz + 1, 'air')
        boss.fill(px - 1, y0, pz - 2, px + 1, y0 + 1, pz + 2, 'air').fill(px - 2, y0, pz - 1, px + 2, y0 + 1, pz + 1, 'air')
    boss.fill(px - 2, 19, pz - 2, px + 2, 19, pz + 2, 'black')
# The enlarger: a column at the back, an arm over the middle and a head on it with a cone of white coming down onto the plate.
boss.tower(27, 1, 26, 6, 2, 'iron', inside='gray')
boss.line((27, 26, 6), (27, 26, 27), 'iron', thick=1)
boss.ball(27, 24, 27, 3.2, 'black', squash=0.7)
boss.disc(27, 21, 27, 2.4, 'glass')
for y in range(20, 1, -1):
    r = 1.4 + (21 - y) * 4.6 / 19
    boss.disc(27, y, 27, r, 'glass', inner=r - 0.9)
# Black cloth hung down the west and east edges, and cables run in over the floor.
for z in range(14, 40, 3):
    boss.fill(1, 14 - (z % 4), z, 1, 14, z, 'cloth').fill(53, 14 - (z % 5), z, 53, 14, z, 'cloth')
boss.fill(0, 14, 14, 0, 14, 38, 'bars').fill(54, 14, 14, 54, 14, 38, 'bars')
for a in range(0, 360, 90):
    boss.line((27 + 7 * math.cos(math.radians(a + 45)), 0, 27 + 7 * math.sin(math.radians(a + 45))), (27 + 20 * math.cos(math.radians(a + 45)), 0, 27 + 20 * math.sin(math.radians(a + 45))), 'gray')
# The film canister to the south, wide enough to walk into. The way down is inside it.
boss.tower(27, 1, 13, 48, 4.2, 'iron', inside='air')
boss.fill(26, 1, 52, 28, 5, 52, 'air').fill(25, 6, 52, 29, 6, 52, 'black').disc(27, 14, 48, 4.2, 'black')
boss.set(25, 1, 50, 'safe').set(29, 1, 50, 'safe').fill(26, 1, 46, 28, 1, 46, 'black').fill(27, 1, 47, 27, 1, 49, 'black')
boss.litter(3, 3, 51, 51, 'carpet', 0.03)
boss.loot(27, 1, 41, 'north').loot(14, 1, 30, 'east')
boss.stand(36, 1, 33, yaw=270, look='lightproof')
boss.note(27, 1, 38, 'Last Exposure', 'The plate was set down in the light and left for the full time. It was left for a longer time than that.',
          'It should have come up by now. Whatever is on it has not decided. We stopped asking what it would be. We started asking it to hurry.', facing='north')
boss.lair((27, 1, 27), (27, 1, 48))
