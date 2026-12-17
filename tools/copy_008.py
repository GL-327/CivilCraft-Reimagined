"""Copy 8, Every Season: almanac ochre, with the four seasons in strips. Blossom pink, high summer gold, leaf orange and snow."""

from copykit import *  # noqa: F401,F403

c = Copy('8')
c.world(sky=0x9CC0E8, fog=0xE6DCC8, clouds=0xFFFFFF, cloud_height=260, sunlight=0xFFF4DC)
c.biome('spring', grass=0x74D05A, foliage=0x8CE060, water=0x5AB4E0, sky=0x9CD4F4, fog=0xDCF4E4, particle='cherry_leaves', chance=0.004, rain=True, temp=0.6)
c.biome('summer', grass=0xB4B44C, foliage=0x5E9A2A, water=0x3A9AD8, sky=0x5AA8FF, fog=0xFFEEC4, particle='firefly', chance=0.003, temp=1.6)
c.biome('autumn', grass=0xC08A3A, foliage=0xD8661E, water=0x4A7090, sky=0xC8B49A, fog=0xE0B88C, fog_end=160, particle='orange_poplar_leaves', chance=0.006, temp=0.5)
c.biome('winter', grass=0x9CB8B0, foliage=0x7C9C9C, water=0x3C5A8C, sky=0xC4D0DC, fog=0xF4F8FC, fog_end=110, particle='snowflake', chance=0.02, rain=True, temp=-0.6)

c.ground('pressed_gale', 'strata', 0xB4BEC8, accent=0xE0C890, second=0xF4F8FC)
c.ground('rime_turf', 'moss', 0x86A89A, accent=0xE4F6FF)
c.ground('leafmould', 'scales', 0x8A4A22, accent=0xD8782A, second=0x5A3018)
c.ground('sunbaked_loam', 'crackle', 0xC89A60, accent=0x6A4428)
c.ore('hailstone', 0xE8F4FF, 'bead', 'beads', 'bead', host='pressed_gale')
c.ore('heatglass', 0xFF9A3A, 'shard', 'shards', 'gem')
c.ore('leaf_copper', 0xD07840, 'leaf', 'curl', 'leaf')
c.ore('thaw', 0x6FE0D4, 'drop', 'flakes', 'drop')
c.icon('almanac_leaf', 0xE8DCC0, ['', '..2222222222', '..21111111123', '..21pp1yy1123', '..21pp1yy1223', '..2111111112.3', '..21oo1ww112', '..21oo1ww1123', '..2111111112', '..21kkkkkk123', '..211111111.3', '..21kkkk1123', '..2111111123', '..3333..3333', '...3....33'],
       p=0xF4A8C8, y=0xFFD050, o=0xE07828, w=0x9CD0F0, k=0x5A4A3A)
c.food('harvest_pie', 'cake', 0xD89040, a=0xF2C878, b=0x8A4A20)
c.food('meltwater', 'flask', 0xCDEFFF, a=0x9AD8F0, b=0xFFFFFF, c=0x5A7A8C)

hail = c.mat('c8_hail', 'ice', 0xDCEEFF)
heat = c.mat('c8_heatglass', 'crystal', 0xFF9A3A)
leafcu = c.mat('c8_leaf_copper', 'metal', 0xD07840)
thaw = c.mat('c8_thaw', 'crystal', 0x6FE0D4)
oil = c.mat('c8_oilskin', 'leather', 0x2E4A44)
page = c.mat('c8_almanac', 'satin', 0xEAE0C4)


@model('equinox', grip=(8, 1), motion='greatsword')
def equinox(m):
    """Split down the middle: the left half is a winter blade and the right half a summer one."""
    haft(m, -5, 4, 2.2, oil, leafcu, [(-3, -2), (1, 2)])
    m.box(7.2, -7.4, 7.2, 8.8, -5.6, 8.8, heat, glow=True)
    m.arc(8, 5.2, 3.4, 90, 270, 1.1, 1.4, hail)
    m.arc(8, 5.2, 3.4, -90, 90, 1.1, 1.4, 'gold')
    m.box(4.6, 4.4, 7, 11.4, 6, 9, page)
    m.box(5.6, 6, 7.4, 8, 26, 8.6, 'ice_deep')
    m.box(8, 6, 7.4, 10.4, 26, 8.6, heat)
    m.box(4.8, 9, 7.6, 5.6, 23, 8.4, 'white_wool')
    m.box(10.4, 9, 7.6, 11.2, 23, 8.4, 'gold')
    m.box(7.7, 7, 7.2, 8.3, 25, 8.8, page)
    m.spike(8, 26, 8, 31, 4.8, hail, depth=1.2)
    m.box(7.3, 3.8, 6.6, 8.7, 6.4, 9.4, thaw, glow=True)


@model('hail_lance', grip=(8, 4), motion='polearm')
def hail_lance(m):
    haft(m, -14, 20, 1.6, 'wood_spruce', oil, [(-13, -11), (2, 4), (16, 17)], cap=leafcu)
    m.crystal(8, 20, 31, 2.0, hail, tip=0.4)
    # Hail froze to the neck in a bunch, and more of it on the way down.
    for x, y, s in ((6.4, 19.4, 1.4), (9.6, 19, 1.6), (8, 18, 1.5), (5.8, 17.2, 1.1), (10.2, 16.8, 1.2), (8.6, 16, 1.0), (7, 15.2, 0.9)):
        m.box(x - s / 2, y - s / 2, 8 - s / 2, x + s / 2, y + s / 2, 8 + s / 2, hail)
    m.box(8.8, 9, 7.8, 13, 14.4, 8.2, page)
    m.box(12.4, 9, 7.7, 13.2, 14.4, 8.3, 'cloth_blue')
    m.box(7.4, 21.4, 7.4, 8.6, 23, 8.6, thaw, glow=True)


@model('windfall_axe', grip=(8, 0), motion='axe')
def windfall_axe(m):
    """The head is one great copper leaf with its veins standing out."""
    haft(m, -8, 21, 1.8, 'wood_oak', oil, [(-7, -5), (6, 7)], cap=leafcu)
    m.ribbon([(8.6, 23), (12, 24.4), (16, 22), (17.4, 17), (15, 12.4), (9.2, 13)], 5.2, 1.4, 1.2, leafcu, edge=heat, edge_width=0.7)
    m.bar(9, 14, 15.4, 22.4, 0.6, 1.5, 'copper_patina')
    for a, b in (((11, 16.6), (13.4, 14.6)), ((12.2, 19), (15.6, 18)), ((13, 21), (14.2, 23.2))):
        m.bar(a[0], a[1], b[0], b[1], 0.45, 1.5, 'copper_patina')
    m.ribbon([(7.4, 22), (4.6, 21.4), (3, 19), (4.4, 17.4)], 2.0, 0.6, 1.0, leafcu)
    m.box(6.8, 18, 6.8, 9.2, 22, 9.2, leafcu)
    m.box(7.4, 19.2, 6.6, 8.6, 20.4, 9.4, thaw, glow=True)


bow('turning_bow', 'wood_cherry', oil, leafcu, accent=hail, glow=thaw, length=34, style='curved', string='white_wool')


@model('weathervane', grip=(8, 2), motion='staff')
def weathervane(m):
    haft(m, -9, 22, 1.5, 'dark_iron', leafcu, [(-8, -7), (3, 4), (14, 15)])
    # The four arms, each with its season on the end.
    for x0, x1, tip in ((1.4, 8, heat), (8, 14.6, hail)):
        m.box(x0, 19.4, 7.5, x1, 20.4, 8.5, 'dark_iron')
    m.box(7.5, 19.4, 1.6, 8.5, 20.4, 14.4, 'dark_iron')
    m.box(0.6, 18.8, 7, 2.2, 21, 9, heat, glow=True)
    m.box(13.8, 18.8, 7, 15.4, 21, 9, hail)
    m.box(7, 18.8, 0.8, 9, 21, 2.4, 'cloth_pink')
    m.box(7, 18.8, 13.6, 9, 21, 15.2, leafcu)
    # The arrow on top, with its tail cut like a flag.
    m.box(1, 25.4, 7.6, 15, 26.4, 8.4, leafcu)
    m.spike(15, 25.9, 19, 25.9, 2.6, leafcu, depth=0.9)
    m.box(-1, 23.6, 7.7, 2.6, 28.2, 8.3, page)
    m.box(-2, 23.6, 7.7, -1, 25.4, 8.3, page)
    m.box(-2, 26.4, 7.7, -1, 28.2, 8.3, page)
    m.box(7.2, 22, 7.2, 8.8, 25.4, 8.8, 'dark_iron')
    m.box(6.8, 22.6, 6.8, 9.2, 24.4, 9.2, thaw, glow=True)


pickaxe('rime_pick', hail, 'wood_spruce', leafcu, accent=thaw, length=22, style='straight')
toolaxe('leafsplitter', leafcu, 'wood_oak', oil, accent=heat, length=21, style='felling')
shovel('snowline_spade', hail, 'wood_spruce', heat, length=25, style='spade')
hoe('harvest_hook', leafcu, 'wood_oak', 'cloth_yellow', length=24, style='hoe')
fishing_rod('ice_hole_rod', 'wood_spruce', oil, hail, glow=thaw, length=34, style='reel')


@model('falling_glass', kind='block')
def falling_glass(m):
    m.cone(8, 1, 3, 6, 6.4, leafcu, steps=2)
    m.cone(8, 3, 3.6, 5.2, 5.2, page, steps=1)
    for a in range(0, 360, 90):
        x, z = 8 + 4.2 * math.cos(math.radians(a)), 8 + 4.2 * math.sin(math.radians(a))
        m.box(x - 0.6, 3.6, z - 0.6, x + 0.6, 4, z + 0.6, ('cloth_pink', 'gold', 'cloth_orange', 'white_wool')[a // 90])
    m.box(7.6, 3.6, 4, 8.4, 4.2, 8.4, 'dark_iron')
    m.box(7.4, 3.6, 7.4, 8.6, 4.6, 8.6, thaw, glow=True)
    m.cone(8, 4, 6, 5, 3, 'glass_blue', steps=2)


@model('pressed_flower', kind='block')
def pressed_flower(m):
    m.box(2.6, 1, 3, 13.4, 1.8, 13, page)
    m.box(3.2, 1.8, 3.6, 12.8, 2.1, 12.4, page)
    for a in range(0, 360, 60):
        x, z = 8 + 2.4 * math.cos(math.radians(a)), 8 + 2.4 * math.sin(math.radians(a))
        m.box(x - 1.1, 2.1, z - 1.1, x + 1.1, 2.4, z + 1.1, 'cloth_pink')
    m.box(7.2, 2.1, 7.2, 8.8, 2.6, 8.8, heat, glow=True)
    m.box(7.7, 2.1, 9.6, 8.3, 2.4, 13.4, 'leaf')
    m.box(8.3, 2.1, 11, 10.4, 2.4, 11.8, 'leaf')


@model('weathercock', kind='block')
def weathercock(m):
    m.box(7.5, 0, 7.5, 8.5, 6, 8.5, 'dark_iron')
    m.box(5, 6, 7.4, 11, 9, 8.6, leafcu)
    m.box(10, 8.6, 7.5, 12, 11.6, 8.5, leafcu)
    m.spike(12, 10.4, 14.2, 10.4, 1.0, heat, depth=0.6)
    m.box(10.4, 11.6, 7.7, 11.6, 13, 8.3, 'cloth_red')
    m.fin(5.4, 8.6, 2, 11, 5.2, leafcu, depth=0.8, sweep=0.8, side=1)
    m.box(4.4, 2.4, 7.6, 11.6, 3, 8.4, 'dark_iron')
    m.box(7.6, 2.4, 4.4, 8.4, 3, 11.6, 'dark_iron')
    m.box(10.6, 9.6, 7.3, 11.2, 10.2, 8.7, thaw, glow=True)


icons('four_quarters', main=leafcu, trim=page, dark='coal', accent=heat, lit=thaw, helm='hood', face='open', top='tuft', arms='short', front='core', legs='kilt', boots='tall')


@armor('four_quarters')
def four_quarters(s):
    """Each piece made in a different season. A spring hood in buds and blossom, a midsummer coat with the sun on it, breeches
    hemmed in falling leaves and snow boots, under a cloak dyed in four bands with the year running from shoulder to hem."""
    s.ramp('bud', ['B4EC78', '74BC48', '3E8030', '1E4A20'], 'GgvV')
    s.ramp('blossom', ['FFE6F0', 'F4A8C8', 'C46A90'], 'PpQ')
    s.ramp('sun', ['FFF4A8', 'FFD050', 'D8962A', '8A5414'], 'SsoO')
    s.ramp('fall', ['F4A848', 'D8661E', 'A03C18', '5A2010'], 'LlrR')
    s.ramp('snow', ['FFFFFF', 'DCE8F2', 'A8BCCC', '687A8A'], 'WwiI')
    s.dot('B', 0x6FE0D4)
    s.dot('Y', 0xFFFBE0)
    h = s.head
    h.shade('bud')
    h.tile(['GgvG', 'gvVg'], 0, 8)
    h.map('f', ['GgGggGgG', 'gvVvvVvg', 'gV....Vg', 'v......v', 'v......v', 'V......V', 'gV....Vg', 'vVV..VVv'])
    h.map('b', ['GgGggGgG', 'gvgvvgvg', 'vgvVVvgv', 'gvVvvVvg', 'vVvVVvVv', 'VvVVVVvV', 'vVVVVVVv', '.VVVVVV.'])
    h.outline('bud', faces='rflb')
    s.hat.map('t', ['..PP..p.', '.PppP.pP', 'Pp.QPPpQ', '.QPPpQ..', '..PpQ.Pp', '.Pp..PpQ', '..Q.PpQ.', '....Q...'])
    s.hat.map('f', ['.PpQ.Pp.', '..Q...Q.'] + ['........'] * 6)
    s.hat.map('r', ['.Pp..PQ.', 'Q.....p.'] + ['........'] * 6)
    s.hat.copy('r', 'l', flip=True)
    b = s.body
    b.shade('sun')
    # The sun on the chest, its rays out to the edges.
    b.map('f', ['sOsOOsOs', 'OSoSSoSO', 'soSYYSos', 'OSYssYSO', 'OSYssYSO', 'soSYYSos', 'OSoSSoSO', 'OOOOOOOO', 'soLlLLos', 'sollllos', 'soLrrLos', 'OoooooOO'])
    b.map('b', ['OsSSSSsO', 'ssoooOss', 'soSSSSos', 'sSoooOSs', 'soSSSSos', 'ssoooOss', 'osSSSSso', 'OOOOOOOO', 'ssssssss', 'sossosso', 'oooooooo', 'OoOoOoOO'])
    b.notch('f', 'b', [0, 0, 1, 0, 0, 1, 0, 0])
    a = s.arm
    for face in 'frb':
        a.map(face, ['SSsS', 'ssos', 'soos', 'oooO', 'LLLL', 'lrlr', '....', '....', '....', '....', '....', '....'])
    a.map('l', ['ssss', 'sooo', 'oooO', 'oOOO', 'llll', 'rrrr'] + ['....'] * 6)
    a.map('t', ['SSSS', 'SssS', 'ssos', 'sooO'])
    w = s.waist
    w.shade('fall', rows=(6, 12), faces='rflb')
    w.map('f', ['RRRRRRRR', 'LlLlLlLl', 'lrLllLrl', 'LlrLLrlL', 'lLlrrlLl', 'rLlLLlLr'], y=6)
    w.map('b', ['RRRRRRRR', 'lLlLlLlL', 'LrlLLlrL', 'lLrllrLl', 'LlLrrLlL', 'LrLllLrL'], y=6)
    g = s.leg
    g.shade('fall')
    g.tile(['Ll', 'lr'], 0, 12)
    for face in 'frbl':
        g.map(face, ['LllL', 'lrrl', 'LlLl', 'lrlr', 'LLll', 'lrrl', 'LlLl', 'rlrl', 'RLlR', 'lrLl', 'RlrR', 'R..R'])
    g.notch('f', 'b', [0, 1, 1, 0])
    g.notch('r', 'b', [1, 0, 0, 1])
    f = s.foot
    for face in 'frbl':
        f.map(face, ['WWWW', 'WwWw', 'BBBB', 'wiwi', 'wwiw', 'iIIi'], y=6)
    f.map('f', ['WWWW', 'wWWw', 'BBBB', 'wiwi', 'WwwW', 'IiiI'], y=6)
    f.shade('snow', faces='u')
    wings(s, 'sun', 'cape', lining='snow', edge='fall')
    k = s.wing
    for y, ramp in ((0, 'PpQ'), (5, 'SsO'), (10, 'LlR'), (15, 'WwI')):
        light, mid, dark = ramp
        k.map('b', [light * 10, mid * 3 + light + mid * 6, mid * 6 + light + mid * 3, mid * 10, dark * 10], y=y)
    k.map('b', ['_Gg__gG___', 'GgvgGgvG_g'], y=1)
    k.map('b', ['____YY____', '___YSSY___'], y=6)
    k.map('b', ['_Ll_____lL', 'lrL___Llr_'], y=11)
    k.map('b', ['__B____B__', '_BBB__BBB_'], y=16)
    k.notch('b', 'b', [0, 2, 0, 1, 3, 0, 2, 0, 1, 0])


@humanoid('season_snowcomer')
def season_snowcomer(s):
    """It walks about under its own snow. There is a drift on its head and frost in its beard."""
    s.ramp('fur', ['F4F8FC', 'CCD8E2', '98A8B8', '5C6C7C'], 'FfdD')
    s.ramp('blue', ['CFF0FF', '8AC4E8', '4C86B0'], 'IiJ')
    s.cover('fur')
    s.body.rect('f', 2, 0, 6, 12, 'f').vline('f', 4, 0, 12, 'd')
    s.head.shade('fur')
    s.head.rect('f', 1, 2, 7, 4, 'J').rect('f', 2, 3, 3, 4, 'I').rect('f', 5, 3, 6, 4, 'I').rect('f', 1, 5, 7, 8, 'F')
    s.leg.shade('blue', tone=1)
    k = s.kit
    k.at(0, 9.4, 0, 9.6, 2.8, 9.6, 'F4F8FC')
    k.at(1.2, 11.4, 0.6, 6, 1.6, 6, 'FFFFFF')
    for x in (-2.6, -0.8, 1.2, 2.8):
        k.at(x, 1.4, 4.4, 0.8, 2.8 - abs(x) * 0.3, 0.8, 'CFF0FF')
    for x in (-5.6, 5.6):
        k.at(x, 0.6, 0, 3.4, 2.2, 4.4, 'F4F8FC')


@humanoid('season_sunstruck')
def season_sunstruck(s):
    """A harvest hand who stayed out on the long day. A hat as wide as a cartwheel and skin like a brick."""
    s.ramp('skin', ['E8906A', 'C0603C', '8A3A22'], 'HhK')
    s.ramp('smock', ['F4E4B0', 'D8C080', 'A08850', '6A5630'], 'SsoO')
    s.cover('smock')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'O').rect('f', 5, 3, 7, 4, 'O').rect('f', 2, 6, 6, 7, 'K')
    s.body.rect('f', 0, 8, 8, 12, 'o').vline('f', 3, 0, 8, 'O').vline('f', 4, 0, 8, 'O')
    s.leg.shade('smock', tone=2)
    k = s.kit
    k.at(0, 8.6, 0, 15, 0.8, 15, 'E8C860')
    k.at(0, 9.8, 0, 8.6, 1.8, 8.6, 'D8B048')
    k.at(0, 9.1, 0, 9, 0.4, 9, 'A03C18')
    k.at(5.6, 9.4, 4.2, 1.6, 1.6, 0.6, 'F4D84A')


@humanoid('season_leaf_heap')
def season_leaf_heap(s):
    """A pile of leaves that stood up. It has a pumpkin for a head and it is not very sure of it."""
    s.ramp('leaf', ['F4A848', 'D8661E', 'A03C18', '5A2010'], 'LlrR')
    s.ramp('gold', ['FFE070', 'E8B030', 'A87818'], 'YyO')
    s.cover('leaf')
    for face in 'frbl':
        s.body.map(face, ['LlYl', 'lrLy', 'YlRl', 'lLlr', 'rYLl', 'LlrY', 'lRlL', 'YLlr', 'lrYl', 'RlLr', 'LrRl', 'r.lR'] if face in 'rl' else
                   ['LlYlLrlY', 'lrLylYLl', 'YlRlrLlr', 'lLlrYlRl', 'rYLlLlYL', 'LlrYlrLl', 'lRlLRlYr', 'YLlrLylL', 'lrYlrLlR', 'RlLrYlrl', 'LrRlLRlr', 'r.lR.rL.'])
        s.leg.map(face, ['LlYl', 'lrLy', 'YlRl', 'lLlr', 'rYLl', 'LlrY', 'lRlL', 'YLlr', 'lrYl', 'RlLr', 'L.Rl', '.r..'])
    s.head.shade('leaf')
    s.head.rect('f', 1, 2, 3, 4, 'R').rect('f', 5, 2, 7, 4, 'R').rect('f', 2, 5, 6, 6, 'R').rect('f', 3, 6, 5, 7, 'R')
    k = s.kit
    k.at(0, 8.8, 0, 2, 1.6, 2, '4A6A20')
    k.at(1.6, 9.4, 0, 2.4, 0.6, 1.2, '6A8A30')
    for x, y, z, sz, col in ((-6, 0.4, 0, 4, 'D8661E'), (6, 0.8, 0.4, 3.6, 'A03C18'), (-5.4, 3, 1, 2.6, 'E8B030'), (5.2, 3.4, -1, 2.4, 'F4A848'), (0, 0.6, -4.6, 5, 'A03C18')):
        k.at(x, y, z, sz, sz * 0.6, sz, col)


@humanoid('season_observer')
def season_observer(s):
    """The duty observer of the weather post. An oilskin, a peaked cap with a little wind cup turning on it and a pencil behind each ear."""
    s.ramp('oil', ['5E8A80', '3C6058', '24403A', '142420'], 'CcdD')
    s.ramp('brass', ['FFD488', 'C88A3A', '7A5020'], 'GgO')
    s.ramp('skin', ['D8C0A8', 'B89A80', '866A54'], 'Hhk')
    s.cover('oil')
    s.body.rect('f', 3, 0, 5, 12, 'd').dots('f', 'G', (2, 2), (2, 5), (2, 8)).rect('f', 0, 9, 8, 10, 'O')
    s.head.shade('skin')
    s.head.rect('f', 1, 3, 3, 4, 'k').rect('f', 5, 3, 7, 4, 'k').rect('f', 3, 6, 5, 7, 'k')
    s.leg.shade('oil', tone=2)
    k = s.kit
    k.at(0, 9, 0, 9, 2, 9, '24403A')
    k.at(0, 8.4, 5, 9, 0.6, 3, '142420')
    k.at(0, 8.8, 4.7, 2, 1.2, 0.4, 'C88A3A')
    k.at(0, 11.4, 0, 0.6, 3, 0.6, '7A5020')
    for a in range(0, 360, 120):
        k.at(2 * math.cos(math.radians(a)), 12.8, 2 * math.sin(math.radians(a)), 1.2, 0.8, 1.2, 'FFD488')
    for x in (-4.4, 4.4):
        k.at(x, 4.6, 0, 0.5, 0.5, 4, 'F4D84A')


p = c.build('season_weather_post', (19, 15, 17), 'the weather post that logged four years in one week; the screen, the mast and the gauge are full of four kinds of weather at once',
            stone='stone_bricks', mossy='mossy_stone_bricks', cobble='cobblestone', plank='spruce_planks', plank2='stripped_spruce_log[axis=x]', post='stripped_spruce_log[axis=y]', white='white_terracotta',
            gale='cc:pressed_gale', loam='cc:sunbaked_loam', mould='cc:leafmould', rime='cc:rime_turf', grass='grass_block', snow='snow_block', layer='snow[layers=3]', leaves='orange_poplar_leaves[persistent=true]',
            litter='leaf_litter', pane='glass_pane', frost='packed_ice', desk='spruce_slab[type=top]', shelf='bookshelf', books='chiseled_bookshelf[facing=east]', crate='barrel[facing=up]', stove='smoker[facing=south]',
            lamp='lantern[hanging=true]', lamp2='lantern', bars='iron_bars', rod='lightning_rod', cup='waxed_cut_copper_slab[type=bottom]', copper='waxed_cut_copper', box='birch_planks',
            louvre='birch_trapdoor[facing=north,half=top,open=true]', louvre2='birch_trapdoor[facing=south,half=top,open=true]', leg='birch_fence', gauge='powder_snow_cauldron[level=3]', gauge2='cauldron', petals='pink_petals', fence='spruce_fence')
# Ground in four quarters, one season to each corner of the yard.
p.fill(0, 0, 0, 9, 0, 8, ['rime', 'snow', 'rime']).fill(10, 0, 0, 18, 0, 8, ['grass', 'grass', 'mould'])
p.fill(0, 0, 9, 9, 0, 16, ['mould', 'mould', 'cobble']).fill(10, 0, 9, 18, 0, 16, ['loam', 'loam', 'cobble'])
p.litter(0, 0, 9, 8, 'layer', 0.4).litter(10, 0, 18, 8, 'petals', 0.2).litter(0, 9, 9, 16, 'litter', 0.5)
# The hut.
p.fill(3, 1, 3, 12, 1, 11, ['stone', 'mossy', 'cobble']).fill(4, 1, 4, 11, 1, 10, 'plank')
p.walls(3, 2, 3, 12, 5, 11, 'plank')
for x, z in ((3, 3), (12, 3), (3, 11), (12, 11)):
    p.fill(x, 1, z, x, 6, z, 'post')
p.fill(3, 4, 3, 12, 4, 11, 'plank2').fill(4, 2, 4, 11, 5, 10, 'air').fill(4, 2, 4, 11, 4, 10, 'air')
p.fill(6, 3, 3, 9, 4, 3, 'pane').fill(3, 3, 6, 3, 4, 8, 'pane').fill(12, 3, 6, 12, 4, 8, 'frost').fill(7, 2, 11, 8, 4, 11, 'air')
p.gable(3, 6, 3, 12, 11, 'spruce_stairs', ridge='white', overhang=1, end='white', axis='x')
# Inside, the north-west corner has had a winter and the south-east one an autumn.
p.fill(4, 2, 4, 6, 2, 5, 'snow').fill(4, 3, 4, 5, 3, 4, 'layer').fill(9, 2, 9, 11, 2, 10, 'leaves').set(11, 3, 10, 'leaves')
p.fill(8, 2, 4, 11, 2, 4, 'desk').set(9, 3, 4, 'lamp2').fill(11, 2, 5, 11, 4, 7, 'shelf').fill(4, 2, 8, 4, 4, 10, 'books').set(4, 2, 7, 'stove').set(10, 2, 10, 'crate')
p.set(7, 4, 7, 'lamp')
# The screen on its legs, the mast and the gauge.
for x, z in ((14, 3), (16, 3), (14, 5), (16, 5)):
    p.fill(x, 1, z, x, 2, z, 'leg')
p.fill(14, 3, 3, 16, 4, 5, 'box').fill(15, 3, 2, 15, 4, 2, 'louvre').fill(15, 3, 6, 15, 4, 6, 'louvre2').fill(14, 5, 3, 16, 5, 5, 'white')
p.fill(15, 1, 13, 15, 10, 13, 'bars').set(15, 11, 13, 'rod')
for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
    p.set(15 + dx, 10, 13 + dz, 'cup')
p.set(13, 1, 13, 'gauge').set(12, 1, 14, 'gauge2').set(14, 1, 15, 'gauge2')
p.fill(0, 1, 16, 18, 1, 16, 'fence').fill(0, 1, 0, 0, 1, 16, 'fence')
# A heap of the weather has come over the fence at one corner.
p.ball(1, 1, 1, 3.2, ['gale', 'snow', 'gale'], squash=0.8)
p.loot(10, 2, 7, 'west').loot(14, 1, 7, 'north', kind='barrel').stand(5, 2, 9, yaw=200, look='four_quarters')
p.note(6, 2, 6, 'Log Book 212', 'Monday.\n\n06:00 Light snow.\n06:20 Heavy snow.\n07:00 Sun. Bees.\n07:40 Leaves down. All of them.',
       'Monday, still.\n\nThat is book 212. The calendar on the wall has not been turned once. I have ordered more books. I have ordered more ink.',
       'Hollis says the walls of weather are moving towards us. I have measured them twice.\n\nThey are not moving. We are.', facing='east')

o = c.build('season_orchard', (27, 13, 19), 'an orchard planted in four rows, each row stuck in its own season; the pickers kept the rota going long after it made sense',
            grass='grass_block', moss='moss_block', loam='cc:sunbaked_loam', mould='cc:leafmould', snow='snow_block', rime='cc:rime_turf', path='dirt_path', fence='oak_fence', gate='oak_fence_gate[facing=south]',
            log='oak_log[axis=y]', bark='poplar_log[axis=y]', blossom='cherry_leaves[persistent=true]', bloom='flowering_azalea_leaves[persistent=true]', green='oak_leaves[persistent=true]', orange='orange_poplar_leaves[persistent=true]',
            red='red_poplar_leaves[persistent=true]', yellow='yellow_poplar_leaves[persistent=true]', bare='stripped_spruce_log[axis=y]', branch='stripped_spruce_log[axis=x]', layer='snow[layers=2]', petals='pink_petals',
            litter='leaf_litter', ladder='ladder[facing=north]', crate='barrel[facing=up]', hay='hay_block[axis=y]', pumpkin='pumpkin', lantern='jack_o_lantern[facing=south]', composter='composter', slab='oak_slab[type=bottom]', post='oak_fence', ice='packed_ice', lamp='lantern')
seasons = (('grass', 'blossom', 'bloom', 'petals'), ('loam', 'green', 'green', None), ('mould', 'orange', 'red', 'litter'), ('snow', None, None, 'layer'))
for row, (ground, crown, crown2, cover) in enumerate(seasons):
    z0 = 1 + row * 4
    o.fill(0, 0, z0, 26, 0, z0 + 3, [ground, ground, 'rime' if row == 3 else ground])
    if cover:
        o.litter(1, z0, 25, z0 + 3, cover, 0.35, seed=row)
    for i, x in enumerate((4, 11, 18, 24)):
        trunk = 'bare' if row == 3 else 'bark' if row == 2 else 'log'
        o.fill(x, 1, z0 + 2, x, 4, z0 + 2, trunk)
        if crown:
            o.ball(x, 6, z0 + 2, 2.4, [crown, crown2, crown], squash=0.8)
            if row == 1:
                o.set(x + 1, 5, z0 + 1, 'hay' if i % 2 else 'pumpkin')
        else:
            o.fill(x - 2, 4, z0 + 2, x + 2, 4, z0 + 2, 'branch').fill(x, 5, z0 + 2, x, 6, z0 + 2, 'bare').set(x - 1, 6, z0 + 2, 'ice')
o.fill(0, 0, 0, 26, 0, 0, 'path').fill(0, 0, 17, 26, 0, 18, 'path')
o.fill(0, 1, 0, 26, 1, 0, 'fence').fill(0, 1, 0, 0, 1, 17, 'fence').fill(26, 1, 0, 26, 1, 17, 'fence').set(13, 1, 0, 'gate')
# The pickers' corner: a cart of crates, ladders against a trunk and the lantern they light at the end of every row.
o.fill(19, 1, 17, 23, 1, 18, 'slab').fill(20, 2, 17, 22, 2, 18, ['crate', 'hay', 'crate']).set(18, 1, 17, 'composter')
o.set(11, 1, 6, 'ladder').set(11, 2, 6, 'ladder').set(11, 3, 6, 'ladder')
for z in (4, 8, 12, 16):
    o.set(1, 1, z, 'post').set(1, 2, z, 'lantern' if z == 12 else 'lamp')
o.ball(25, 1, 15, 2.2, ['snow', 'snow', 'ice'], squash=0.7)
o.loot(22, 1, 16, 'north').stand(7, 1, 11, yaw=30, look='plate')
o.note(14, 1, 17, 'Picking Rota', 'Row one: blossom. Do not pick.\nRow two: ripe. Pick.\nRow three: falling. Sweep.\nRow four: bare. Wait.',
       'The rota has not changed in four years and nor have the rows.\n\nNobody has got a full basket to the end of row four. It is too cold to carry.', facing='north')

h = c.build('season_drift_house', (21, 17, 17), 'a cottage the wall of weather came through in the night; winter sits on one half of it and summer on the other',
            stone='cobblestone', mossy='mossy_cobblestone', wall='white_terracotta', wall2='light_gray_terracotta', log='stripped_oak_log[axis=y]', beam='stripped_oak_log[axis=x]', floor='oak_planks', roof='dark_oak_planks',
            gale='cc:pressed_gale', snow='snow_block', layer='snow[layers=4]', ice='packed_ice', sand='smooth_sandstone', loam='cc:sunbaked_loam', grass='grass_block', table='oak_slab[type=top]', leg='oak_fence', chair='oak_stairs[facing=west]',
            chair2='oak_stairs[facing=east]', pane='glass_pane', frost='ice', crate='barrel[facing=up]', stove='furnace[facing=south]', lamp='lantern', hang='lantern[hanging=true]', shelf='bookshelf', dead='dead_bush', icicle='ice', cloud='white_wool', carpet='yellow_carpet')
h.fill(0, 0, 0, 20, 0, 16, ['grass', 'grass', 'loam'])
h.fill(3, 0, 3, 17, 0, 13, ['stone', 'mossy']).fill(4, 1, 4, 16, 1, 12, 'floor')
h.walls(3, 1, 3, 17, 6, 13, ['wall', 'wall', 'wall2'])
for x, z in ((3, 3), (17, 3), (3, 13), (17, 13), (10, 3), (10, 13)):
    h.fill(x, 0, z, x, 7, z, 'log')
h.fill(3, 7, 3, 17, 7, 13, 'beam').fill(4, 2, 4, 16, 6, 12, 'air')
for i in range(5):
    h.fill(2, 8 + i, 2 + i, 18, 8 + i, 2 + i, 'roof').fill(2, 8 + i, 14 - i, 18, 8 + i, 14 - i, 'roof')
h.fill(2, 13, 7, 18, 13, 9, 'roof')
h.fill(6, 3, 3, 7, 4, 3, 'pane').fill(13, 3, 3, 14, 4, 3, 'pane').fill(3, 3, 7, 3, 4, 9, 'frost').fill(17, 3, 7, 17, 4, 9, 'pane').fill(9, 1, 13, 11, 4, 13, 'air')
# The wall of weather stands through the middle of the house, leaning over the summer side like a wave.
for y in range(0, 17):
    lean = int((y / 16) ** 2 * 7)
    width = max(1, 3 - y // 6)
    for z in range(0, 17):
        for x in range(9 + lean - width, 10 + lean + width):
            if (y < 3 or (x + z * 3 + y) % 7 != 0) and not (y > 10 and z in (0, 16)):
                h.set(x, y, z, 'gale' if (y + z // 3) % 5 else 'ice')
h.fill(14, 16, 2, 20, 16, 14, 'cloud')
# The winter half: snow to the sills, a frozen table laid for breakfast.
h.fill(4, 1, 4, 8, 2, 12, 'snow').litter(4, 4, 8, 12, 'layer', 0.8, y=3).ball(0, 0, 0, 4.5, ['snow', 'ice', 'snow'], squash=0.9)
h.fill(5, 3, 7, 7, 3, 9, 'table').set(4, 3, 8, 'chair')
h.fill(0, 1, 9, 2, 3, 16, 'snow').fill(0, 1, 12, 1, 4, 16, 'snow')
# The summer half: bleached boards, sand blown in and the curtains burnt to nothing.
h.litter(12, 4, 16, 12, 'carpet', 0.25, y=2).fill(15, 2, 10, 16, 2, 12, 'sand').set(16, 3, 12, 'dead')
h.fill(13, 2, 6, 14, 2, 7, 'table').set(12, 2, 6, 'chair').set(15, 2, 7, 'chair2').set(16, 2, 4, 'stove').fill(16, 2, 5, 16, 4, 5, 'shelf').set(12, 2, 11, 'crate')
h.set(14, 6, 8, 'hang').set(6, 6, 8, 'hang').fill(18, 0, 0, 20, 2, 16, ['sand', 'loam', 'sand'])
h.loot(15, 2, 11, 'west').loot(5, 3, 11, 'east', kind='barrel')
h.note(13, 2, 9, 'A Letter, Not Sent', 'Dear Mother,\n\nIt snowed in the kitchen this morning and by lunch it was too hot to sit in the parlour.',
       'I have stopped taking my coat off. I have stopped putting it on. I just carry it about.\n\nThe garden is doing very well. All of it at once.', facing='west')

w = c.build('season_almanac_wheel', (53, 16, 53), 'the Almanac keeps the year on a wheel of ground cut in four; the months stand round the rim and the way down is under the last of them',
            gale='cc:pressed_gale', moss='moss_block', grass='grass_block', petals='pink_petals', sand='smooth_sandstone', yellow='yellow_terracotta', loam='cc:sunbaked_loam', mould='cc:leafmould', orange='orange_terracotta',
            snow='snow_block', ice='packed_ice', rime='cc:rime_turf', rim='polished_andesite', rim2='andesite', stone='stone_bricks', blossom='cherry_leaves[persistent=true]', hay='hay_block[axis=y]', pumpkin='carved_pumpkin[facing=north]',
            lamp='jack_o_lantern[facing=north]', frost='blue_ice', gold='gold_block', gnomon='stripped_dark_oak_log[axis=y]', plate='smooth_quartz', lant='lantern', bars='iron_bars', steps='stone_brick_stairs[facing=north]', glow='shroomlight')
w.disc(26, 0, 26, 26, 'rim2').disc(26, 0, 26, 24.4, 'rim', inner=24.4)
quarter = {0: ['moss', 'grass', 'moss'], 1: ['sand', 'yellow', 'loam'], 2: ['mould', 'orange', 'mould'], 3: ['snow', 'ice', 'rime']}
for x in range(53):
    for z in range(53):
        dx, dz = x - 26, z - 26
        r = math.hypot(dx, dz)
        if r < 23.6:
            a = math.degrees(math.atan2(dz, dx)) % 360
            q = int(a // 90)
            if min(a % 90, 90 - a % 90) * math.pi / 180 * r < 0.8:
                w.set(x, 0, z, 'gale')
            else:
                w.set(x, 0, z, quarter[q][(x * 7 + z * 3) % 3])
w.litter(27, 27, 48, 48, 'petals', 0.06)
# Twelve months round the rim, each a stone topped with what it is known for.
tops = ['blossom', 'blossom', 'moss', 'hay', 'hay', 'loam', 'pumpkin', 'mould', 'lamp', 'snow', 'ice', 'frost']
for i in range(12):
    a = math.radians(i * 30 + 15)
    x, z = 26 + 22 * math.cos(a), 26 + 22 * math.sin(a)
    height = 4 + (i % 3)
    w.fill(int(round(x)), 1, int(round(z)), int(round(x)), height, int(round(z)), 'stone').set(x, height + 1, z, tops[i])
    w.set(x + math.cos(a) * 1.2, 1, z + math.sin(a) * 1.2, 'lant')
# The gnomon of a sundial in the middle, leaning to where noon would be.
w.disc(26, 0, 26, 3.2, 'plate').disc(26, 0, 26, 1.2, 'gold')
for y in range(1, 11):
    w.set(26, y, 26 - y // 3, 'gnomon')
w.set(26, 11, 22, 'glow')
# The way down, under the stone for the last month, with steps up to it.
w.fill(20, 1, 47, 32, 1, 51, 'stone').fill(21, 2, 49, 31, 2, 51, 'stone').fill(21, 1, 46, 31, 1, 46, 'steps')
w.arc(26, 2, 51, 5, 0, 180, 'ice', thick=0.8).set(26, 8, 51, 'frost')
w.loot(22, 3, 50, 'north').loot(30, 3, 50, 'north')
w.note(26, 1, 30, 'The Almanac, Page One', 'Tomorrow: as today.\n\nThe day after: as today.\n\nThe day after that: see tomorrow.', facing='north')
w.lair((26, 1, 26), (26, 3, 49))
