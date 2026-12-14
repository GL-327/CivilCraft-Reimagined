"""The End batch: worn textures for the three sets made from what the unpoured ground and its anchors shed.
"""

from armor import *  # noqa: F403


@armor('chorusgrown')
def chorusgrown(s):
    """Plum and cream cloth that grows back where it is cut. A hood with an open face and a crown of chorus buds, a cream sash across
    the vest, sleeves ending in a ruff, a kilt cut to petals and soft boots with a bud at each toe."""
    # P plum, C cream, B bud
    s.ramp('plum', ['B07AC8', '8A5AA0', '5E3A78', '36204A'], 'PpqQ')
    s.ramp('cream', ['F4EAF0', 'D8C4D8', 'A890A8'], 'CcN')
    s.ramp('bud', ['FFB0E8', 'FF60C8', 'C02890'], 'BbR')

    h = s.head
    h.shade('plum')
    h.map('f', [
        'PPBbBbPq',
        'PpbRBRpq',
        'Pp....pq',
        'pq....qq',
        'pq....qq',
        'pq....qq',
        'pcC..Ccq',
        '.pqCCqq.',
    ])
    h.map('r', [
        'PPPBbbpp',
        'PppbRRpp',
        'ppppqqqp',
        'pppqqqqp',
        'ppqqqqqp',
        'ppqqqqqp',
        'pqqppppq',
        '.pqqqqq.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPBbbBpq',
        'PpbRRbpq',
        'ppqqqqpq',
        'pqqCCqpq',
        'pqqcCqpq',
        'ppqqqqpq',
        'ppqqqqpq',
        'pQQQQQQQ',
    ])
    h.map('t', ['PPBbbBqq', 'PpbRRbqq', 'PpBbbBqq', 'Ppq..qqq', 'ppqqqqqq', 'ppqqqqqq', 'pqqqqQqq', 'qqqqQQQQ'])
    h.outline('plum', faces='rflb', borders='b')

    b = s.body
    b.shade('plum')
    b.checker('plum', 1)
    b.map('f', ['CCpqqpCC', 'cCCpqCCc', 'pcCCCCcq', 'pqcCCcqq', 'pqqcCqqq', 'ppqqcCqq', 'CCCCCCCC', 'cccccccc'], y=0)
    b.map('b', ['CCpqqpCC', 'cppBbppc', 'pqpbRpqq', 'pqqBbqqq', 'pqqbRqqq', 'ppqqqqqq', 'CCCCCCCC', 'cccccccc'], y=0)
    b.map('r', ['CCCC', 'cppp', 'pppq', 'ppqq', 'pqqq', 'pqqq', 'CCCC', 'cccc'], y=0)
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 2, 1, 1, 2, 1, 0])
    b.notch('b', 'b', [1, 2, 1, 0, 0, 1, 2, 1])
    b.outline('plum', faces='rflb', borders='b')

    a = s.arm
    a.shade('plum', rows=(0, 8))
    a.checker('plum', 1)
    a.trim('C', edges='b', rows=(0, 9))
    a.map('r', ['CCCC', 'cCCc'], y=9)
    a.map('f', ['CCCC', 'cCCc'], y=9)
    a.map('b', ['CCCC', 'cCCc'], y=9)
    a.map('l', ['cccc', 'ccNc'], y=9)

    w = s.waist
    w.shade('plum', rows=(7, 12), faces='rflb')
    w.map('f', ['CCCCCCCC', 'ppqqqqpp', 'pqqBbqqp', 'qqqbRqqq', 'qqqqqqqq'], y=7)
    w.map('b', ['CCCCCCCC', 'ppqqqqpp', 'pqqqqqqp', 'qqqqqqqq', 'qqqqqqqq'], y=7)
    w.map('r', ['CCCC', 'ppqq', 'pqqq', 'qqqq', 'qqqq'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 2, 0, 2, 0, 2, 0, 2])
    g = s.leg
    g.shade('plum')
    g.checker('plum', 1)
    g.map('f', ['PPPP', 'ppqq', 'pqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'CCCC', 'cccc', 'qqqq', 'QQQQ'])
    g.map('b', ['PPPP', 'ppqq', 'pqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'CCCC', 'cccc', 'qqqq', 'QQQQ'])
    g.map('r', ['PPpp', 'ppqq', 'pqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'CCCC', 'cccc', 'qqqq', 'QQQQ'])
    g.map('l', ['pppp', 'pqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'qqqq', 'cccc', 'cccc', 'qqqq', 'QQQQ'])

    f = s.foot
    f.map('f', ['CCCC', 'pppq', 'pqqq', 'BbbB', 'qqqq', 'QQQQ'], y=6)
    f.map('r', ['CCcc', 'pppq', 'pqqq', 'qBbq', 'qqqq', 'QQQQ'], y=6)
    f.map('l', ['cccc', 'pqqq', 'qqqq', 'qbBq', 'qQQq', 'QQQQ'], y=6)
    f.map('b', ['CCCC', 'pppq', 'pqqq', 'qqqq', 'qqqq', 'QQQQ'], y=6)
    f.shade('plum', faces='u')


@armor('voidcaller')
def voidcaller(s):
    """A black robe that leans toward open space. A wide hat with a slit of white light, an amethyst clasp round a bright core on the chest,
    straps across the arms and wraps down the legs. The light runs along every hem."""
    # V void cloth, A amethyst, X light
    s.ramp('void', ['4A4470', '2E2A5A', '1A1838', '0A0A1C'], 'VvwW')
    s.ramp('amethyst', ['E0B8FF', 'B070F0', '7A3CB0'], 'AaD')
    s.ramp('light', ['FFFFFF', 'C8F0FF', '80C0E0'], 'XxZ')

    h = s.head
    h.shade('void')
    h.map('f', [
        'AAAAAAAA',
        'VvvvvvvW',
        'vvvvvvvw',
        'vXXxxXXv',
        'vwwwwwww',
        'vwvAAvww',
        'vwvwwvww',
        '.vwwwww.',
    ])
    h.map('r', [
        'AAAAAAAA',
        'Vvvvvvvv',
        'vvvwwwww',
        'vvwwXxww',
        'vvwwwwww',
        'vvwwwwww',
        'vwwvvvvw',
        '.vwwwww.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'AAAAAAAA',
        'VvvvvvvW',
        'vvvAAvvw',
        'vvvaAvvw',
        'vvwwwwww',
        'vvwwwwww',
        'vvwwwwww',
        'vWWWWWWW',
    ])
    h.map('t', ['VVVVVVVv', 'VvvvvvvW', 'VvvAAvvW', 'VvvaaDvW', 'VvvvvvvW', 'VvvvvvvW', 'vvvvvvWW', 'vwwwwWWW'])
    h.outline('void', faces='rflb', borders='b')

    b = s.body
    b.shade('void')
    b.checker('void', 1)
    b.map('f', ['AAvwwvAA', 'aAvwwvAa', 'vvAXXAvv', 'vvAXxAvv', 'vvAaaAvv', 'vvvAAvvv', 'AAAAAAAA', 'aDaDaDaD'])
    b.map('b', ['AAvwwvAA', 'aAvvvvAa', 'vvvAAvvv', 'vvAaaAvv', 'vvvAAvvv', 'vvvwwvvv', 'AAAAAAAA', 'aDaDaDaD'])
    b.map('r', ['AAAA', 'aAvv', 'vvvw', 'vvww', 'vwww', 'vwww', 'AAAA', 'aDaD'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.outline('void', faces='rflb', borders='b')

    a = s.arm
    a.shade('void')
    a.checker('void', 1)
    for face in 'rfbl':
        a.map(face, ['vvvv', 'AAAA', 'vvvw', 'vvww', 'AAAA', 'vwww', 'vwww', 'AAAA', 'wwww', 'XxxX', 'wwww', 'WWWW'])

    w = s.waist
    w.shade('void', rows=(7, 12), faces='rflb')
    w.map('f', ['AAAAAAAA', 'vvwwwwvv', 'vwwAAwwv', 'wwwaDwww', 'wwwwwwww'], y=7)
    w.map('b', ['AAAAAAAA', 'vvwwwwvv', 'vwwwwwwv', 'wwwwwwww', 'wwwwwwww'], y=7)
    w.map('r', ['AAAA', 'vvww', 'vwww', 'wwww', 'wwww'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('void')
    g.checker('void', 1)
    for face in 'frbl':
        g.map(face, ['VVVV', 'vvvw', 'AAAA', 'vvww', 'vwww', 'AAAA', 'vwww', 'wwww', 'AAAA', 'wwww', 'XxxX', 'WWWW'])

    f = s.foot
    for face in 'frbl':
        f.map(face, ['AAAA', 'vvvw', 'vwww', 'XxxX', 'wwww', 'WWWW'], y=6)
    f.shade('void', faces='u')


@armor('plugwarden')
def plugwarden(s):
    """Black scale plate banded in brass with a violet seam down the middle, as if the plate were two halves held shut. The helm has a T of
    slit, two short horns and a brass brow. The seam runs down the spine and glows at every joint."""
    # S scale, G brass, M seam light
    s.ramp('scale', ['5A4A78', '3A2E52', '221A36', '110C1E'], 'SsrR')
    s.ramp('brass', ['F2D27A', 'C89A3C', '8A6420'], 'GgH')
    s.ramp('seam', ['FFB0FF', 'D060FF', '8020C0'], 'MmN')

    h = s.head
    h.shade('scale')
    h.map('f', [
        'SSGGGGSs',
        'SsGggGss',
        'sGGGGGGs',
        'srrmMrrs',
        'srrmMrrs',
        'srrmMrrs',
        'ssrmMrss',
        'srsGGsrs',
    ])
    h.map('r', [
        'SSSssssr',
        'SGGGGssr',
        'ssssrrrs',
        'sssrrMmr',
        'ssrrrrrs',
        'ssrrrrrs',
        'srrssssr',
        'ssrrrrrr',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSssmMss',
        'SsssmMss',
        'ssrrmMrs',
        'ssrrmMrs',
        'srrrmMrs',
        'srrrmMrs',
        'srrrmMrs',
        'sRRRmMRR',
    ])
    h.map('t', ['SSGGGGss', 'SsGggGss', 'SssmMsss', 'SssmMsss', 'sssmMsrs', 'sssmMsrs', 'ssrmMrrs', 'srrmMrrr'])
    h.outline('scale', faces='rflb', borders='b')
    # Horns: a few pixels on the hat layer.
    s.hat.map('f', ['M......M', 'Mm....mM'], y=0)

    b = s.body
    b.shade('scale')
    b.tile(['SsSs', 'sSsS'], 0, 12)
    b.map('f', ['GGsmMsGG', 'GgsmMsgG', 'ssrmMrss', 'sGGmMGGs', 'srrmMrrs', 'srrmMrrs', 'GGGGGGGG', 'gHgHgHgH'])
    b.map('b', ['GGsmMsGG', 'GgsmMsgG', 'ssrmMrss', 'ssrmMrss', 'srrmMrrs', 'srrmMrrs', 'GGGGGGGG', 'gHgHgHgH'])
    b.map('r', ['GGss', 'Gsss', 'ssrs', 'srrs', 'srrr', 'rrrr', 'GGGG', 'gHgH'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 1, 1, 0, 1, 0])
    b.outline('scale', faces='rflb', borders='b')

    a = s.arm
    plate = ['GGGG', 'SssS', 'ssrs', 'srrr', 'mMMm', 'rrrr', '....', 'GGGG', 'ssrs', 'mMMm', 'srsr', 'rRrR']
    for face in 'rfb':
        a.map(face, plate)
    a.map('l', ['gggg', 'srrs', 'rrrr', 'rRRr', 'MmmM', 'RRRR', '....', 'gggg', 'rrrR', 'MmmM', 'rRrR', 'RRRR'])
    a.map('t', ['GGGG', 'SssS', 'ssss', 'srrr'])

    w = s.waist
    w.shade('scale', rows=(7, 12), faces='rflb')
    w.map('f', ['GGGGGGGG', 'SSSmMsSS', 'sssmMsss', 'rrrmMrrr', 'rRrmMrRr'], y=7)
    w.map('b', ['GGGGGGGG', 'SSSmMsSS', 'sssmMsss', 'rrrmMrrr', 'rRrmMrRr'], y=7)
    w.map('r', ['GGGG', 'SSss', 'ssss', 'rrrr', 'rRrR'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    shin = ['SSSS', 'ssss', 'srrs', 'rrrr', 'mMMm', 'SssS', 'srrs', 'rRRr', 'GGGG', 'ssrs', 'rrrr', 'RRRR']
    for face in 'frb':
        g.map(face, shin)
    g.map('l', ['ssss', 'srrs', 'rrrr', 'rRRr', 'MmmM', 'srrs', 'rrrr', 'RRRR', 'gggg', 'srrr', 'rRRr', 'RRRR'])

    f = s.foot
    f.map('f', ['GGGG', 'ssrs', 'srrr', 'mMMm', 'rrrr', 'RRRR'], y=6)
    f.map('r', ['GGgg', 'ssrs', 'srrr', 'mMMm', 'rrrr', 'RRRR'], y=6)
    f.map('l', ['gggg', 'srrr', 'rrrr', 'MmmM', 'rRRr', 'RRRR'], y=6)
    f.map('b', ['GGGG', 'ssrs', 'srrr', 'MmmM', 'rrrr', 'RRRR'], y=6)
    f.shade('scale', faces='u')
