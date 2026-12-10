"""The groundwork batch: nine light sets cut from plain blocks of the first copy."""

from armor import *  # noqa: F403


def sides(p, rows, y=0, faces='rflb'):
    """Stamps the same small picture on each side face of an arm, leg or boot."""
    for face in faces:
        p.map(face, rows, y=y)
    return p


@armor('blackglass')
def blackglass(s):
    """Knapped obsidian worn as plates. Every edge is a flake scar with a violet glint, the helm is shut but for one slit and the hems
    are chipped to points."""
    # O glass, P glint
    s.ramp('glass', ['6E5A96', '3E3060', '241C3A', '0E0B18'], 'OoqQ')
    s.dot('P', 0xD6B8FF)

    h = s.head
    h.shade('glass')
    h.map('f', [
        'OOOOoooq',
        'OooPoooq',
        'oOooooqq',
        'oQQQQQQq',
        'oQQQQQQq',
        'ooqqqqqQ',
        'oPoqqoqQ',
        '.qqqqqQ.',
    ])
    h.map('r', [
        'OOOOoooq',
        'OoPoooqq',
        'ooooOoqq',
        'ooooqQQQ',
        'oooqqQQQ',
        'ooqqqqqQ',
        'oqqPqqQQ',
        '.qqqqQQ.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'OOOOoooq',
        'OoooooPq',
        'oooOoqqq',
        'ooOoqqqQ',
        'oOoqPqqQ',
        'ooqqqqQQ',
        'oqqqqqqQ',
        '.qQqQqQ.',
    ])
    h.map('t', ['OoOPPOoq'] + ['OooOOooq'] * 6 + ['qqqOOqqQ'])
    h.outline('glass', faces='rflb')

    # Cuirass: flaked plates, a chevron of glints down the breast, a ridge down the back, the hem chipped to points.
    b = s.body
    b.shade('glass')
    b.bands('glass', (0, 12), step=4)
    b.map('f', [
        'OP____PO',
        '_OP__PO_',
        '__OPPO__',
        '___OO___',
    ], y=2)
    b.map('b', ['___OP___'] * 3 + ['___Oq___'] * 3 + ['___OP___'] * 2, y=1)
    b.notch('f', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.notch('b', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('r', 'b', [1, 0, 1, 0])
    b.notch('l', 'b', [0, 1, 0, 1])
    b.outline('glass')

    # Pauldrons of two flakes and a chipped bracer; the elbow is left to the padding.
    a = s.arm
    a.shade('glass', rows=(0, 6), faces='rflbt')
    a.bands('glass', (0, 6), step=3)
    sides(a, ['oOOq', 'Pqq.', '.qQ.'], y=4)
    a.shade('glass', rows=(8, 12), faces='rflb')
    sides(a, ['OooP', 'oqqq', 'qqQQ', '.Q.Q'], y=8)
    a.outline('glass', rows=(0, 12))

    w = s.waist
    w.shade('glass', rows=(7, 12), faces='rflb')
    w.bands('glass', (7, 12), step=3)
    w.notch('f', 'b', [0, 2, 0, 1, 1, 0, 2, 0])
    w.notch('b', 'b', [2, 0, 1, 0, 0, 1, 0, 2])
    w.outline('glass', rows=(7, 12))

    g = s.leg
    g.shade('glass')
    g.bands('glass', (0, 12), step=4)
    sides(g, ['OOOq', 'oPoq', 'qqqQ'], y=4, faces='fr')
    g.outline('glass')

    f = s.foot
    f.shade('glass', rows=(6, 12), faces='rflbu')
    sides(f, ['OooP', 'oqqq', 'OOOq', 'oooq', 'qqqQ', 'QQQQ'], y=6, faces='f')
    sides(f, ['Oooq', 'oqqq', 'OOoq', 'oooq', 'qqqQ', 'QQQQ'], y=6, faces='rlb')
    f.outline('glass', rows=(6, 12))


@armor('dunecut')
def dunecut(s):
    """A desert headwrap with a veil, a vest of thin sandstone slats crossed by a red sash, a sun cut into the back and sandals."""
    # S sandstone, C cloth
    s.ramp('sand', ['F6E8BE', 'DEC68C', 'B69C60', '7C643A'], 'SsdD')
    s.ramp('cloth', ['F49456', 'C8582C', '82301A'], 'Ccx')

    h = s.head
    h.shade('cloth')
    h.checker('cloth', 2)
    h.map('f', [
        'CCCCCccx',
        'SSSSSSsd',
        'Cs....dx',
        'C......x',
        'CC....cx',
        'cCCCCCcx',
        'ccCcCccx',
        '.cxcxcx.',
    ])
    for face in 'rlb':
        h.map(face, ['________', 'SSSSSSsd'])
    h.map('b', ['__xCCx__', '__CccC__', '__xccx__', '___cx___', '___cx___'], y=2)
    h.map('t', ['CCCCCCCc', 'CcccccCx', 'CcSSSScx', 'CcSssScx', 'CcSssdcx', 'CcSddDcx', 'Ccccccxx', 'cxxxxxxx'])
    h.notch('r', 'b', [0, 0, 0, 0, 0, 1, 1, 2])
    h.notch('l', 'b', [2, 1, 1, 0, 0, 0, 0, 0])
    h.outline('cloth', faces='rflb')

    b = s.body
    b.shade('sand')
    b.bands('sand', (0, 12), step=3)
    b.map('f', [
        'Cc______',
        'xCc_____',
        '_xCc____',
        '__xCc___',
        '___xCc__',
        '____xCc_',
        '_____xCc',
        '______xC',
    ], y=1)
    b.map('b', [
        '__dSSd__',
        '_dSssSd_',
        '_SsDDsS_',
        '_SsDDsS_',
        '_dSssSd_',
        '__dSSd__',
    ], y=3)
    b.notch('f', 'b', [1, 1, 0, 0, 0, 0, 1, 1])
    b.notch('b', 'b', [1, 0, 0, 1, 1, 0, 0, 1])
    b.outline('sand')

    a = s.arm
    a.shade('sand', rows=(0, 5), faces='rflbt')
    a.bands('sand', (0, 5), step=2)
    sides(a, ['dDDd', '.dd.'], y=4)
    sides(a, ['CcCc', 'cxcx', 'CcCx'], y=8)

    w = s.waist
    w.shade('cloth', rows=(7, 12), faces='rflb')
    w.checker('cloth', 2, rows=(7, 12))
    w.map('f', ['SSSSSSsd'], y=7).map('b', ['SSSSSSsd'], y=7).map('r', ['SSsd'], y=7).map('l', ['Ssdd'], y=7)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    w.outline('cloth', rows=(7, 12))

    g = s.leg
    g.shade('cloth')
    g.tile(['CCcx', 'Ccxc', 'cxcC', 'xcCC'], 0, 12)
    g.outline('cloth')

    f = s.foot
    sides(f, ['C..C', 'xCCx', 'C..C', '.CC.', 'SSSs', 'dDDD'], y=6)
    f.fill('sand:3', faces='u')


@armor('kettleplate')
def kettleplate(s):
    """Beaten copper riveted like a kettle. A brimmed kettle hat over a tee face, a breastplate with a lid boss in the middle, a handle
    bent over the back and brass rivets at every seam."""
    # K copper, B brass
    s.ramp('copper', ['FFC896', 'E8884E', 'B0582E', '682E18'], 'KkcC')
    s.ramp('brass', ['FFEFA8', 'DDB454', '8C6A26'], 'Bbn')

    h = s.head
    h.shade('copper')
    h.streak('copper', (0,), period=6)
    h.map('f', [
        'KKKKkkkc',
        'Kkkkkkkc',
        'kkkkkkcc',
        'kc....cC',
        'kc....cC',
        'kkc..ccC',
        'Kkc..ccC',
        '.cc..cC.',
    ])
    h.map('t', ['KKKKKKKk', 'KkkkkkkC'] + ['KkkBbkkC', 'KkkbnkkC'] + ['KkkkkkkC'] * 3 + ['kCCCCCCC'])
    h.outline('copper', faces='rflb')
    hat = s.hat
    for face in 'rflb':
        hat.map(face, ['........', '........', 'BBBBBBBb', 'bnnnnnnn'])

    b = s.body
    b.shade('copper')
    b.bands('copper', (0, 12), step=4)
    b.streak('copper', (0,), period=6)
    b.map('f', [
        '__bBBb__',
        '_bBkkBn_',
        '_BkKkcB_',
        '_bBkcBn_',
        '__nbbn__',
    ], y=3)
    for y in (3, 7):
        b.dots('f', 'B', (0, y), (7, y)).dots('b', 'B', (0, y), (7, y))
    b.map('b', [
        '_bBBBBb_',
        '_B____n_',
        '_b____n_',
        '_n____n_',
    ], y=1)
    b.notch('f', 'b', [0, 0, 1, 2, 2, 1, 0, 0])
    b.notch('b', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.outline('copper')

    a = s.arm
    a.shade('copper', rows=(0, 6), faces='rflbt')
    a.bands('copper', (0, 6), step=3)
    a.dots('r', 'B', (1, 1), (1, 4)).dots('f', 'B', (2, 1))
    sides(a, ['cCCC', '.CC.'], y=5)
    a.shade('copper', rows=(8, 12), faces='rflb')
    sides(a, ['BbbB', 'kkkc', 'kkcc', 'cCCC'], y=8)
    a.outline('copper', rows=(0, 12))

    w = s.waist
    w.shade('copper', rows=(7, 12), faces='rflb')
    w.bands('copper', (7, 12), step=3)
    w.map('f', ['bBBBBBBn'], y=7).map('b', ['bBBBBBBn'], y=7).map('r', ['bBBn'], y=7).map('l', ['bBBn'], y=7)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    w.outline('copper', rows=(7, 12))

    g = s.leg
    g.shade('copper')
    g.bands('copper', (0, 12), step=4)
    sides(g, ['_bB_', 'bKkn', '_nn_'], y=4, faces='f')
    g.outline('copper')

    f = s.foot
    f.shade('copper', rows=(6, 12), faces='rflbu')
    sides(f, ['BbbB', 'kkkc', 'Kkkc', 'kkcc', 'BBbn', 'CCCC'], y=6)
    f.outline('copper', rows=(6, 12))


@armor('snowpack')
def snowpack(s):
    """A quilted parka of packed snow. The hood rims an open face in grey wool, toggles close the front, the hood hangs down the back and
    every hem ends in a fringe of short icicles."""
    # W snow, I ice, G wool
    s.ramp('snow', ['FFFFFF', 'E4EEF4', 'B6C8D6', '7A92AA'], 'WwvV')
    s.ramp('ice', ['DAF6FF', '92D2F0', '4C92C2'], 'Iij')
    s.ramp('wool', ['CEC8BE', '8E887E', '5A554E'], 'Ggh')

    h = s.head
    h.shade('snow')
    h.bands('snow', (0, 8), step=3)
    h.map('f', [
        'WWWWwwwv',
        'WGGGGGGv',
        'Gg....gh',
        'G......h',
        'G......h',
        'Gg....gh',
        'wGhhhhGv',
        '.vvvvvV.',
    ])
    for face in 'rl':
        h.map(face, ['________', '________', '________', '________', '________', '________', 'GghGghGg', 'hhhhhhhh'])
    h.map('b', ['________'] * 5 + ['wvwvwvwv', 'IiIjIiIj', 'i.j.i.j.'])
    h.map('t', ['WWWWWWWw', 'WwwwwwwV'] + ['WwwvvwwV'] * 4 + ['WwwwwwwV', 'wVVVVVVV'])
    h.outline('snow', faces='rlb')

    b = s.body
    b.shade('snow')
    b.bands('snow', (0, 12), step=3)
    b.map('f', ['GGGGGGGh', '_ghhhhg_'])
    for y in (3, 6, 9):
        b.map('f', ['hG', 'hh'], x=3, y=y)
    b.map('b', ['GGGGGGGh', 'wWWWWWWv', 'WwwwwwwV', 'WwwwwwwV', 'wWwwwwVv', '_wWwwVv_', '__wVVv__'])
    b.map('f', ['IiIjIiIj'], y=11).map('b', ['IiIjIiIj'], y=11).map('r', ['IiIj'], y=11).map('l', ['IiIj'], y=11)
    b.notch('f', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    b.notch('b', 'b', [1, 0, 1, 0, 1, 0, 1, 0])

    a = s.arm
    a.shade('snow')
    a.bands('snow', (0, 12), step=3)
    sides(a, ['GGGG', 'ghgh'], y=10)
    a.outline('snow', faces='rflb', rows=(0, 10))

    w = s.waist
    w.shade('snow', rows=(7, 12), faces='rflb')
    w.bands('snow', (7, 12), step=3)
    w.map('f', ['GGGhhGGG'], y=7).map('b', ['GGGGGGGh'], y=7).map('r', ['GGGh'], y=7).map('l', ['GGGh'], y=7)

    g = s.leg
    g.shade('snow')
    g.bands('snow', (0, 12), step=4)
    g.outline('snow')

    f = s.foot
    f.shade('snow', rows=(6, 12), faces='rflbu')
    sides(f, ['GGGG', 'GghG', 'Wwwv', 'wwvv', 'IiiI', 'jjjj'], y=6)


MOSS = ['mMMm', 'MMmn', 'mmnN', 'nNNn']


def moss(part, y0=0, y1=None, faces='rflb'):
    """Moss in clumps, each row of clumps shifted by two so it reads as growth and not as a grid."""
    y1 = part.h if y1 is None else y1
    for n, y in enumerate(range(y0, y1, 4)):
        top = min(y + 4, y1)
        part.tile(MOSS[:top - y], y, top, faces, x0=2 if n % 2 else 0)


@armor('mossback')
def mossback(s):
    """Moss grown over a hood and a mantle, with mossy stones set at the brow, the clasp and the shoulders and a few points of glowing
    lichen. The edges are clumps, so no hem is straight."""
    # M moss, T stone, L lichen
    s.ramp('moss', ['B4D468', '78A63C', '4E7A2C', '2A4A1E'], 'MmnN')
    s.ramp('stone', ['B0B0A8', '80807A', '52524C'], 'Ttu')
    s.dot('L', 0xDCFA8E)

    h = s.head
    h.shade('moss')
    moss(h, 0, 8)
    h.map('f', [
        '________',
        'TTtTTttu',
        'Mt....tn',
        'm......n',
        'M......N',
        'mn....nN',
        '_nL..Ln_',
        '__n..n__',
    ])
    h.map('t', ['mMMmmMMm', 'MMmnMMmn', 'mmnNmmnN', 'nNNnnNNn', 'mMMmmMMm', 'MMLnMMmn', 'mmnNmmnN', 'nNNnnNNn'])
    h.notch('b', 'b', [1, 0, 2, 1, 0, 1, 2, 0])
    h.notch('r', 'b', [0, 1, 0, 2, 1, 0, 1, 1])
    h.notch('l', 'b', [1, 1, 0, 1, 2, 0, 1, 0])
    h.outline('moss', faces='rflb')

    b = s.body
    b.shade('moss')
    moss(b, 0, 12)
    b.map('f', ['_TTu_', 'TtLtu', '_uuu_'], x=2, y=1)
    b.map('b', [
        '__TTTt__',
        '_TttTtu_',
        '_TtttTu_',
        '_tTtttu_',
        '__uuuu__',
    ], y=3)
    b.dots('b', 'L', (2, 9), (5, 10))
    b.notch('f', 'b', [1, 0, 0, 2, 1, 0, 1, 2])
    b.notch('b', 'b', [2, 1, 0, 1, 0, 0, 2, 1])
    b.notch('r', 'b', [1, 0, 2, 0])
    b.notch('l', 'b', [0, 2, 0, 1])
    b.outline('moss')

    a = s.arm
    a.shade('stone', rows=(0, 5), faces='rflbt')
    sides(a, ['MmMm', 'mTtn', 'TttT', 'tttu', 'uuuu'])
    a.map('t', ['MmMm', 'mMmn', 'MmnN', 'mnNN'])
    sides(a, ['mMmn', 'nNNn'], y=9)

    w = s.waist
    w.shade('moss', rows=(7, 12), faces='rflb')
    moss(w, 7, 12)
    w.notch('f', 'b', [0, 2, 1, 0, 1, 2, 0, 1])
    w.notch('b', 'b', [1, 0, 2, 0, 0, 1, 2, 0])
    w.outline('moss', rows=(7, 12))

    g = s.leg
    g.shade('moss')
    moss(g, 0, 12)
    g.dots('f', 'L', (1, 5))
    g.outline('moss')

    f = s.foot
    f.shade('stone', rows=(6, 12), faces='rflbu')
    sides(f, ['mMMm', 'MmnN', 'Tttu', 'tttu', 'TTtu', 'uuuu'], y=6)


@armor('sporecap')
def sporecap(s):
    """A red mushroom cap worn as a hat with its gills over the brow, a pale stem coat with gill lines down the front, red cap pauldrons
    and a big spotted cap over the back like a cape."""
    # R cap, H stem, G gills
    s.ramp('cap', ['FF7462', 'D2382E', '8E1C1E', '521016'], 'RrqQ')
    s.ramp('stem', ['F8F0DC', 'DCD0B4', 'AEA084', '6E644E'], 'HhyY')
    s.ramp('gill', ['A07C60', '6A4E3A'], 'Gg')

    h = s.head
    h.shade('cap', rows=(0, 4))
    h.map('f', [
        'rRHHrrrq',
        'RrHHrRHq',
        'rrrrrHHq',
        'qqqqqqqQ',
        'GgGgGgGg',
        'h......y',
        'h......y',
        '.hy..yh.',
    ])
    for face in 'rlb':
        h.map(face, [
            'rRrrHHrq',
            'RrrrHHrq',
            'rHHrrrqq',
            'qqqqqqqQ',
            'GgGgGgGg',
            'hhhhhyyy',
            'hhhyyyyY',
            '.hyyyyY.',
        ])
    h.map('t', ['RRRRRRRr', 'RrHHrrrq', 'RrHHrHHq', 'RrrrrHHq', 'RHHrrrrq', 'RHHrHHrq', 'RrrrHHrq', 'rqqqqqqQ'])
    h.outline('cap', faces='rflb', rows=(0, 4))
    hat = s.hat
    for face in 'rflb':
        hat.map(face, ['........', '........', 'rrrrrrrq', 'qqqqqqqQ'])

    b = s.body
    b.shade('stem')
    b.checker('stem', 2)
    for x in (1, 6):
        b.vline('f', x, 1, 11, 'G')
    b.map('f', ['Rr', 'qQ'], x=3, y=2).map('f', ['Rr', 'qQ'], x=3, y=6)
    b.map('b', [
        '_rRRRRr_',
        'rRHHRrRq',
        'RrHHrHHq',
        'RrrrrHHq',
        'RHHrrrrq',
        'qRHHrrqQ',
        '_qqqqqQ_',
        '__GgGg__',
    ])
    b.notch('f', 'b', [1, 0, 0, 0, 0, 0, 0, 1])
    b.outline('stem')

    a = s.arm
    a.shade('cap', rows=(0, 5), faces='rflbt')
    sides(a, ['RrHr', 'rHHq', 'rrrq', 'qqqQ', 'GgGg'])
    a.map('t', ['RRrr', 'RHHr', 'rHHq', 'rrqQ'])
    sides(a, ['hhhy', 'yyyY'], y=9)

    w = s.waist
    w.shade('stem', rows=(7, 12), faces='rflb')
    w.map('f', ['GgGgGgGg'], y=7).map('b', ['GgGgGgGg'], y=7).map('r', ['GgGg'], y=7).map('l', ['GgGg'], y=7)

    g = s.leg
    g.shade('stem')
    g.checker('stem', 2)
    sides(g, ['_G__', '_G__', '_G__'], y=1, faces='f')
    sides(g, ['_Rr_', 'RHrq', '_qq_'], y=5, faces='fr')
    g.outline('stem')

    f = s.foot
    f.shade('cap', rows=(6, 12), faces='rflbu')
    sides(f, ['hhhy', 'yyyY', 'Rrrq', 'rHrq', 'qqqQ', 'QQQQ'], y=6)


@armor('thatchwork')
def thatchwork(s):
    """Straw woven and tied. A wide straw hat with a red band over a stitched sacking face, a thatched smock tied at the waist with twine, a red kerchief at the
    throat, a ragged straw fringe at every hem and wooden clogs."""
    # Y straw, T twine, K kerchief
    s.ramp('straw', ['FFEFA6', 'EAC660', 'B88E36', '70541E'], 'YyoO')
    s.ramp('twine', ['A87444', '6C4628', '3C2616'], 'Ttk')
    s.ramp('red', ['F0604E', 'B02C26', '6E1A1A'], 'Kxz')
    thatch = ['YyoY', 'yYoy', 'YoyY', 'oYyo']

    h = s.head
    h.shade('straw', rows=(0, 4))
    h.tile(thatch, 0, 3)
    for face in 'rflb':
        h.map(face, ['KKKKKKKx'], y=3)
    # Under the brim a sacking face stitched in twine, like a scarecrow's: two cross-stitched eyes and a sewn mouth.
    h.map('f', ['oOOOOOOO', 'yTkyyTko', 'yyyooyyo', 'oyTtTtyO'], y=4)
    h.tile(thatch, 4, 8, 'rlb')
    h.notch('b', 'b', [0, 1, 0, 0, 1, 0, 0, 1])
    h.map('t', ['YYYYYYYy', 'YyyyyyyO', 'YyYYYYyO', 'YyYooYyO', 'YyYooYyO', 'YyYYYYyO', 'YyyyyyyO', 'yOOOOOOO'])
    h.outline('straw', faces='rflb', rows=(0, 4))
    hat = s.hat
    for face in 'rflb':
        hat.map(face, ['........', '........', '........', 'YyYyYyYo', 'oOoOoOoO'])

    b = s.body
    b.shade('straw')
    b.tile(thatch, 0, 12)
    b.bands('straw', (0, 12), step=4)
    b.map('f', ['.KKKKKx.', '__KKKx__', '___Kx___'])
    for face, row in (('f', 'TtTtTtTk'), ('b', 'TtTtTtTk'), ('r', 'TtTk'), ('l', 'TtTk')):
        b.map(face, [row], y=7)
    b.map('b', ['_TT_', 'Tkk_', '_kT_'], x=2, y=8)
    b.notch('f', 'b', [1, 0, 2, 1, 0, 1, 2, 0])
    b.notch('b', 'b', [0, 2, 1, 0, 2, 0, 1, 1])
    b.notch('r', 'b', [2, 0, 1, 0])
    b.notch('l', 'b', [0, 1, 0, 2])
    b.outline('straw')

    a = s.arm
    a.shade('straw', rows=(0, 6), faces='rflbt')
    a.tile(thatch, 0, 6)
    sides(a, ['oYyo', 'O.oO', '...O'], y=4)
    sides(a, ['TtTk'], y=9)

    w = s.waist
    w.shade('twine', rows=(7, 12), faces='rflb')
    w.checker('twine', 1, rows=(7, 12))
    w.map('f', ['TtTtTtTk'], y=7).map('b', ['TtTtTtTk'], y=7)

    g = s.leg
    g.shade('twine')
    g.checker('twine', 1)
    sides(g, ['Yyo_', 'yYo_', 'ooO_'], y=6, faces='f')
    g.outline('twine')

    f = s.foot
    f.shade('twine', rows=(6, 12), faces='rflbu')
    sides(f, ['YyYo', 'oOoO', 'Tttk', 'Tttk', 'tkkk', 'kkkk'], y=6)


@armor('dripspike')
def dripspike(s):
    """Dripstone grown point down. Pale tips hang over the eye slit, rows of downward points cover the hauberk, a bigger spine of
    them runs down the back and every hem ends in points. One tip is still wet."""
    # D dripstone, C calcite, W a bead of water
    s.ramp('drip', ['CDAE92', 'A2826A', '74584A', '42322A'], 'DdpP')
    s.ramp('calcite', ['F6F4EC', 'D4D2C8', 'A8A69C'], 'Ccb')
    s.dot('W', 0x9EE4FF)
    spikes = ['DDdp', 'dDpP', 'CdPb']

    h = s.head
    h.shade('drip')
    h.map('f', [
        'DDDDDddp',
        'DdddddpP',
        'ddddddpP',
        'dCddCdpP',
        'p.C..W.P',
        'pp.dd.pP',
        'Pp.dp.pP',
        '.Pp..pP.',
    ])
    h.map('r', ['DDDDDddp', 'DdddddpP', 'ddCdddpP', 'dCbdCdpP', 'pbdpbppP', 'ppdpppPP', 'PpppppPP', '.PpPpPP.'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['DDDDDddp', 'DdddddpP', 'dddCdppP', 'ddCbCdpP', 'pdbCbppP', 'ppdbdpPP', 'PppdppPP', '.PpPpPP.'])
    h.map('t', ['DDDDDDDd', 'DdddddpP', 'DdCddCpP', 'DddppdpP', 'DdpppdpP', 'DdCddCpP', 'DdddddpP', 'dPPPPPPP'])
    h.outline('drip', faces='rflb')

    b = s.body
    b.shade('drip')
    b.tile(spikes, 0, 12)
    b.map('b', ['___CC___', '___Cb___', '___Cb___', '__dCbp__', '___Cb___', '___Cb___', '__dCbp__', '___Cb___', '___bP___'], y=1)
    b.notch('f', 'b', [2, 1, 0, 1, 2, 1, 0, 1])
    b.notch('b', 'b', [1, 0, 1, 2, 1, 0, 1, 2])
    b.notch('r', 'b', [1, 0, 1, 2])
    b.notch('l', 'b', [2, 1, 0, 1])
    b.outline('drip')

    a = s.arm
    a.shade('drip', rows=(0, 7), faces='rflbt')
    a.tile(spikes, 0, 5)
    sides(a, ['pCbp', 'P.b.', '..P.'], y=4)
    a.shade('drip', rows=(8, 12), faces='rflb')
    sides(a, ['DddP', 'dppP', 'CbCb', '.b.b'], y=8)
    a.outline('drip', rows=(0, 12))

    w = s.waist
    w.shade('drip', rows=(7, 12), faces='rflb')
    w.tile(spikes, 7, 12)
    w.notch('f', 'b', [1, 0, 1, 2, 2, 1, 0, 1])
    w.notch('b', 'b', [0, 1, 2, 1, 0, 1, 2, 1])
    w.outline('drip', rows=(7, 12))

    g = s.leg
    g.shade('drip')
    g.bands('drip', (0, 12), step=4)
    sides(g, ['DCCp', 'dCbP', '_bP_'], y=4, faces='fr')
    g.outline('drip')

    f = s.foot
    f.shade('drip', rows=(6, 12), faces='rflbu')
    sides(f, ['DddP', 'dppP', 'DdpP', 'dppP', 'CCCb', 'bbbb'], y=6)
    f.outline('drip', rows=(6, 12))


@armor('chime')
def chime(s):
    """Amethyst cut in facets and held in copper. A circlet with a lit stone over an open face, copper straps crossing a crystal vest with
    a lit core, a kilt of hanging shards and copper shoes."""
    # A amethyst, K copper, L the lit stone
    s.ramp('ame', ['F2D8FF', 'C49AF6', '925ED2', '5A3092'], 'AamM')
    s.ramp('cop', ['FFC48E', 'D8844C', '8E4A26'], 'Kkc')
    s.dot('L', 0xFFF6FF)

    h = s.head
    h.shade('ame')
    h.streak('ame', (0,), period=5)
    h.map('f', [
        'AAaaAaam',
        'AaamaamM',
        'KkkLLkkc',
        'am....mM',
        'a......M',
        'a......M',
        'am....mM',
        '.mM..Mm.',
    ])
    for face in 'rlb':
        h.map(face, ['________', '________', 'KkkkkKkc'])
    h.map('t', ['AAAAAAAa', 'AaaAAaam', 'AaAaaAmm', 'AAaLLaAm', 'AaAaaAmM', 'AaamAamM', 'AammmmmM', 'amMMMMMM'])
    h.outline('ame', faces='rflb')

    b = s.body
    b.shade('ame')
    b.streak('ame', (0,), period=5)
    b.map('f', [
        'Kk____kK',
        '_Kk__kK_',
        '__KkkK__',
        '__kLLk__',
        '__kLAc__',
        '__KkkK__',
        '_Kk__kK_',
        'Kk____kK',
    ], y=1)
    b.map('b', [
        'Kk____kK',
        '_Kk__kK_',
        '__KkkK__',
        '__kAAc__',
        '__KamK__',
        '_Kk__kK_',
        'Kk____kK',
    ], y=1)
    b.map('f', ['KkKkKkKc'], y=10).map('b', ['KkKkKkKc'], y=10).map('r', ['KkKc'], y=10).map('l', ['KkKc'], y=10)
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.outline('ame')

    a = s.arm
    a.shade('ame', rows=(0, 4), faces='rflbt')
    sides(a, ['AaAm', 'aAmM', 'KkKc', '.mM.'])
    sides(a, ['KkKc'], y=7)
    sides(a, ['KkKc', 'kcKc'], y=10)

    w = s.waist
    w.shade('ame', rows=(7, 12), faces='rflb')
    w.streak('ame', (0,), period=5, rows=(7, 12))
    w.map('f', ['KkKkKkKc'], y=7).map('b', ['KkKkKkKc'], y=7).map('r', ['KkKc'], y=7).map('l', ['KkKc'], y=7)
    w.notch('f', 'b', [0, 2, 1, 0, 0, 1, 2, 0])
    w.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    w.notch('r', 'b', [2, 0, 1, 0])
    w.notch('l', 'b', [0, 1, 0, 2])
    w.outline('ame', rows=(7, 12))

    g = s.leg
    g.shade('ame')
    g.streak('ame', (0,), period=5)
    sides(g, ['KkKc', 'kLkc', 'KkKc'], y=4, faces='f')
    sides(g, ['KkKc', 'kkkc', 'KkKc'], y=4, faces='rlb')
    g.outline('ame')

    f = s.foot
    f.shade('cop', rows=(6, 12), faces='rflbu')
    sides(f, ['AamM', 'KkKc', 'kkkc', 'KkKc', 'kkcc', 'cccc'], y=6)
