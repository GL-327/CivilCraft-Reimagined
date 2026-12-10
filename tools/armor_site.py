"""The sets that were in the game before they had textures of their own: issue kit, the gathering details,
containment gear, boss and dragon sets and the powered armour.
"""

from armor import *  # noqa: F401,F403


@armor('division_plate')
def division_plate(s):
    """Containment issue plate: cold steel slabs bolted over a black undersuit. A narrow lit visor under a hazard striped crown, a hex lamp
    on the sternum, a hazard belt and a warning lamp on the back."""
    # P plate, U undersuit, H hazard, L lamp, k black
    s.ramp('plate', ['CBD4E4', '8F9AB4', '5B6580', '2E3548'], 'PpqQ')
    s.ramp('suit', ['4B516A', '2A2E43', '14161F'], 'uUv')
    s.ramp('haz', ['FFE65E', 'E8A817', '8E560C'], 'HhJ')
    s.ramp('lamp', ['E8FFFF', '5FE3FF', '1C86CC'], 'Lln')
    s.dot('k', 0x14161E)

    h = s.head
    h.shade('plate')
    h.streak('plate', (0, 1), period=7)
    h.map('f', [
        'PPpppppq',
        'PpppppqQ',
        'pQQQQQQq',
        'kLLLLLnk',
        'pkkkkkkq',
        'pqkpkpkq',
        '.pqkkkQ.',
        '..qQQQ..',
    ])
    h.map('r', [
        'PPPPpppp',
        'Ppppppqq',
        'pQQQQQQq',
        'pqqqkLLn',
        'pqppppkQ',
        'pkqkqkqQ',
        'PpqkkqqQ',
        '.qqQQQQ.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPpppqq',
        'PpppppqQ',
        'pQQQQQQq',
        'pqqHHhqQ',
        'pqpJJppQ',
        'pkqkqkqQ',
        'PpqkkqqQ',
        '.qqQQQQ.',
    ])
    h.map('t', [
        'PPPHhPpq',
        'PPpkkppq',
        'PPPHhPpq',
        'PPpkkppq',
        'PPPHhPpq',
        'PPpkkppq',
        'PpPHhppq',
        'pppkkpqq',
    ])
    h.outline('plate', faces='rflb', borders='b')

    b = s.body
    b.shade('plate')
    b.bands('plate', (6, 9), step=3)
    b.streak('plate', (0, 1), period=7, rows=(0, 6))
    b.map('f', [
        'PPPPppqq',
        'PpPPppqQ',
        'PpqkkkqQ',
        'pqkLLnkQ',
        'pqknnnkQ',
        'PpqkkkqQ',
        'PPPPpppq',
        'pqqqqqqQ',
        'qQQQQQQQ',
        'HHkkHHkk',
        'kkHHkkHH',
        'qQqQqQqQ',
    ])
    b.map('b', [
        'PPPPppqq',
        'PpPPppqQ',
        'PpqkkkqQ',
        'pqkHHhkQ',
        'pqkJJJkQ',
        'PpqkkkqQ',
        'PPPPpppq',
        'pqqqqqqQ',
        'qQQQQQQQ',
        'HHkkHHkk',
        'kkHHkkHH',
        'qQqQqQqQ',
    ])
    b.map('r', ['PPpq', 'Ppqq', 'pqqQ', 'pqkQ', 'pqkQ', 'pqqQ', 'PPpq', 'pqqQ', 'qQQQ', 'HHkk', 'kkHH', 'qQqQ'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 0, 1, 1, 1, 1, 0, 0])
    b.notch('b', 'b', [0, 1, 1, 0, 0, 1, 1, 0])
    b.outline('plate', faces='fb', borders='b', rows=(10, 12))

    a = s.arm
    a.shade('suit')
    a.map('f', [
        'PPPp',
        'PpqQ',
        'HkHk',
        'pqqQ',
        'qQQQ',
        'uUUv',
        'uUUv',
        'PPpq',
        'PpqQ',
        'pqqQ',
        'qQQQ',
        'UUvv',
    ])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['pppq', 'pqqQ', 'kHkH', 'qqQQ', 'QQQQ', 'UUvv', 'UUvv', 'ppqq', 'pqqQ', 'qqQQ', 'QQQQ', 'Uvvv'])
    a.map('t', ['PPPp', 'PpHq', 'pqkQ', 'qQQQ'])

    w = s.waist
    w.shade('plate', rows=(7, 12), faces='rflb')
    w.map('f', [
        'HHkkHHkk',
        'PPPPpppp',
        'pqqqqqqQ',
        'qQQQQQQQ',
        'qQ.qq.QQ',
    ], y=7)
    w.copy('f', 'b')
    w.map('r', ['HkHk', 'PPpq', 'pqqQ', 'qQQQ', 'qQqQ'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('suit')
    g.map('f', ['PPPp', 'Ppqq', 'pqqQ', 'qQQQ', 'uUUv', 'uUUv', 'uUUv', 'PPPp', 'PpqQ', 'pqkQ', 'qQQQ', 'QQQQ'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['pppq', 'pqqQ', 'qqQQ', 'QQQQ', 'UUvv', 'UUvv', 'UUvv', 'ppqq', 'pqqQ', 'qkkQ', 'QQQQ', 'QQQQ'])

    f = s.foot
    f.map('f', ['PPpp', 'pqqQ', 'HkHk', 'qQQQ', 'qQQQ', 'QQQQ'], y=6)
    f.map('r', ['PPpq', 'pqqQ', 'HkHk', 'qQQQ', 'qQQQ', 'QQQQ'], y=6)
    f.copy('f', 'b')
    f.map('l', ['pppq', 'pqqQ', 'kHkH', 'QQQQ', 'QQQQ', 'QQQQ'], y=6)
    f.shade('plate', faces='u')


@armor('drius_helm')
def drius_helm(s):
    """The Drius helm: black plate under a crown of swept steel spikes. One long ice lit visor dips to a point between cut away cheeks and
    a cold blue core burns in the chest."""
    # K black, S steel, I ice
    s.ramp('black', ['5B647A', '353B4E', '1D2131', '0C0E17'], 'KkjJ')
    s.ramp('steel', ['E1ECF8', 'A4B5CD', '6A7A93'], 'SsT')
    s.ramp('ice', ['EAFBFF', '8FD0FF', '3C8CE0'], 'IiX')

    h = s.head
    h.shade('black')
    h.streak('black', (0,), period=6)
    h.map('f', [
        'KKkkkkjj',
        'KkkkkkjJ',
        'kJJJJJJj',
        'kIIiiiXj',
        'kjIiiXjj',
        '.kjJiJj.',
        '..kjIj..',
        '...jj...',
    ])
    h.map('r', [
        'KKKkkkkk',
        'Kkkkkkkj',
        'kkjJJJJj',
        'kkjjIiIX',
        'kkkjJjiX',
        '.kkjjJXj',
        '..kkjjj.',
        '...kjj..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'KKkkkkjj',
        'KkkkkkjJ',
        'kkkjjkkj',
        'kkjIIjkj',
        'kkjiXjkj',
        'kkkjjkjj',
        '.kkjjkj.',
        '..kjjj..',
    ])
    h.map('t', [
        'KKkkkkjj',
        'KkkSSkjj',
        'KkSssSjj',
        'kkSTTSjj',
        'kkkTTkjj',
        'kkkkkkjj',
        'kkkkkjjj',
        'kkkkjjjj',
    ])
    h.outline('black', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['.S.SS.S.', '.SsSSsS.', 'SssSSssS'])
    t.map('r', ['...S.S..', '..SsSsS.', '.SssSssS'])
    t.map('l', ['..S.S...', '.SsSsS..', 'SssSssS.'])
    t.map('b', ['.S.SS.S.', '.SsSSsS.', 'SssSSssS'])

    b = s.body
    b.shade('black')
    b.streak('black', (0,), period=7)
    b.map('f', [
        'KkSSSSkj',
        'KSsiiTSj',
        'kSkiIiSj',
        'kkSIIXkj',
        'kkkSXSjj',
        'kkkkTjjj',
        'KKKKkkjj',
        'SSSSSSSS',
        'kkkkkkjj',
        'SsSsSsSs',
        'kjkjkjkj',
        'jjjjjjjj',
    ])
    b.map('b', [
        'KkkkkkjJ',
        'KkkSSkjJ',
        'kkSsTSkj',
        'kSsIIsSj',
        'kSsiXTSj',
        'kkSsTSkj',
        'KKKKkkjj',
        'SSSSSSSS',
        'kkkkkkjj',
        'SsSsSsSs',
        'kjkjkjkj',
        'jjjjjjjj',
    ])
    b.map('r', ['Kkkj', 'KkSj', 'kSsj', 'kkSj', 'kkkj', 'kkjj', 'KKkj', 'SSSS', 'kkjj', 'SsSs', 'kjkj', 'jjjj'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    b.notch('b', 'b', [1, 2, 1, 0, 0, 1, 2, 1])
    b.outline('black', faces='fb', borders='b', rows=(8, 12))

    a = s.arm
    a.shade('black')
    a.map('f', ['SSSS', 'SsSj', 'kSsj', 'kkTj', 'kjjj', '....', '....', 'KkkK', 'SSSS', 'kIik', 'kjjj', 'jjjj'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['sssT', 'sTTj', 'kkjj', 'kjjj', 'jjjj', '....', '....', 'kkkj', 'SsSs', 'kXij', 'jjjj', 'jjjj'])
    a.map('t', ['SSSS', 'SsSj', 'kSsj', 'kkTj'])

    w = s.waist
    w.shade('black', rows=(7, 12), faces='rflb')
    w.map('f', ['SSSSSSSS', 'KkkKKkkK', 'kkjjjjkk', 'jjSIIsjj', 'jj.jj.jj'], y=7)
    w.map('b', ['SSSSSSSS', 'KkkKKkkK', 'kkjjjjkk', 'jjkkkkjj', 'jjj..jjj'], y=7)
    w.map('r', ['SSSS', 'Kkkj', 'kkjj', 'jjjj', 'jj..'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('black')
    g.map('f', ['KkkK', 'kkjj', 'kSTj', 'kSsj', 'kkjj', '....', '....', 'KkkK', 'SssS', 'kjjk', 'jjjj', 'JJJJ'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['kkkj', 'kjjj', 'jjjj', 'jjjj', 'jjjj', '....', '....', 'kkjj', 'SsTs', 'jjjj', 'jjjj', 'JJJJ'])

    f = s.foot
    f.map('f', ['KkkK', 'kSSj', 'kkjj', 'kIij', 'jjjj', 'JJJJ'], y=6)
    f.map('r', ['KkkK', 'kSTj', 'kkjj', 'kiXj', 'jjjj', 'JJJJ'], y=6)
    f.copy('f', 'b')
    f.map('l', ['kkkj', 'kjjj', 'jjjj', 'jjjj', 'jjjj', 'JJJJ'], y=6)
    f.shade('black', faces='u')


@armor('wildstalker')
def wildstalker(s):
    """A hunter in hide with the skin left bare. A fur mantle falls over the shoulders, a mane of tufts crowns the hood, a baldric of red
    claws crosses the chest, the forearms are bare, a fringed hide kilt hangs below."""
    # H hide, F fur, C claw, D cord
    s.ramp('hide', ['B88A52', '8C6338', '5F4125', '382416'], 'HhdD')
    s.ramp('fur', ['FFF2CF', 'E1C894', 'B38E5A', '77583A'], 'FfgG')
    s.ramp('claw', ['FFB7A0', 'E8452E', '9B1F1A'], 'Ccr')

    h = s.head
    h.shade('hide')
    h.map('f', [
        'F.F.FF.F',
        'FfFfFfFf',
        'FGGGGGGF',
        'Fg....gF',
        'Fg....gF',
        'fg....gf',
        '.gf..fg.',
        '..gGGg..',
    ])
    h.map('r', [
        'FfFfFfFf',
        'FfFFfFff',
        'fGGGGGfg',
        'FHhhhh..',
        'FhhdhG..',
        'fhdddG..',
        'FhddGG..',
        '.gGGG...',
    ])
    h.map('l', [
        'fFfFfFfF',
        'ffFfFFfF',
        'gfGGGGGf',
        '..hhhhHF',
        '..GhdhhF',
        '..Gdddhf',
        '..GGddhF',
        '...GGGg.',
    ])
    h.map('b', [
        'FfFfFfFf',
        'FFfFFfFf',
        'FfhhhhfF',
        'fhHhHhhf',
        'fhhdhhdf',
        'ghdhhdhg',
        'GghhdhgG',
        '.GGggGG.',
    ])
    h.map('t', ['FfFFfFFf', 'FfFfFfFf', 'fFfFFfFf', 'FfFfFfFf', 'fFfFFfFf', 'FfFfFfFf', 'fFfFFfFf', 'FfgGgGgg'])
    h.outline('hide', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['F.FF.FF.', 'F.F..F.F'])
    t.map('r', ['.F.F.FF.', '..F....F'])
    t.map('l', ['.FF.F.F.', 'F....F..'])
    t.map('b', ['F.FF.FF.', 'F.F..F.F'])

    b = s.body
    b.shade('hide')
    b.map('f', [
        'FfFFFFfF',
        'fgFfFFgf',
        'GgCchhhd',
        'hhGCchhd',
        'hhhGCrhd',
        'hhhhGCcd',
        'hhhhhGCr',
        'DDDDDDDD',
        'HhHhHhHh',
        'hhhhhhhd',
        'H.h.h.H.',
        'h.d.h.d.',
    ])
    b.map('b', [
        'FfFFFFfF',
        'fFfFfFFf',
        'fgFfFFgf',
        'hhgGggdh',
        'hhhgfghd',
        'hhhgfgdd',
        'hhhhgdhd',
        'DDDDDDDD',
        'HhHhHhHh',
        'hhhhhhhd',
        'H.h.h.H.',
        'h.d.h.d.',
    ])
    b.map('r', ['FfFf', 'fgFf', 'gGhh', 'hhhd', 'hdhd', 'hhdd', 'hddd', 'DDDD', 'HhHh', 'hdhd', 'H.h.', 'h.d.'])
    b.copy('r', 'l', flip=True)
    b.outline('hide', faces='fb', borders='b', rows=(10, 12))

    a = s.arm
    a.shade('hide')
    a.map('f', ['FfFF', 'FfFf', 'fgFg', 'gGgG', 'hdhd', '....', '....', '....', 'DDDD', 'HhHh', 'hdhd', 'FfFf'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['ffff', 'ggfg', 'gGgG', 'GGGG', 'dddd', '....', '....', '....', 'DDDD', 'hdhd', 'dddd', 'fgfg'])
    a.map('t', ['FfFF', 'FfFf', 'fgFg', 'gGgG'])

    w = s.waist
    w.shade('hide', rows=(7, 12), faces='rflb')
    w.map('f', ['DDDDDDDD', 'HhCchhHh', 'hdhhhhdh', 'hd.hh.dh', 'd..dd..d'], y=7)
    w.map('b', ['DDDDDDDD', 'HhHhhHhH', 'hdhdhhdh', 'hd.hh.dh', 'd..dd..d'], y=7)
    w.map('r', ['DDDD', 'HhHh', 'hdhd', 'h.d.', '.d..'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('hide', rows=(0, 4))
    g.map('f', ['HhHh', 'hdhd', 'hddd', '....', '....', '....', '....', 'FfFf', 'FfFg', 'hdhd', 'hddd', 'DDDD'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['hhhd', 'hddd', 'dddd', '....', '....', '....', '....', 'ffgg', 'fggg', 'hddd', 'dddd', 'DDDD'])

    f = s.foot
    f.map('f', ['FfFf', 'FfFg', 'hdhd', 'hhdd', 'dddd', 'DDDD'], y=6)
    f.map('r', ['FfFf', 'FfGg', 'hdhd', 'hhdd', 'dddd', 'DDDD'], y=6)
    f.copy('f', 'b')
    f.map('l', ['ffgg', 'fggg', 'hddd', 'dddd', 'dddd', 'DDDD'], y=6)
    f.shade('hide', faces='u')


@armor('ironbark')
def ironbark(s):
    """Iron plate over a core of old oak. Bark seams run between the plates, rings of old growth mark the chest and the back, the rivets
    are copper and the helm has a bark brow over an open face."""
    # I iron, B bark, W heartwood, R copper
    s.ramp('iron', ['D5DBE3', '9AA3B1', '656E80', '363C4C'], 'IiaA')
    s.ramp('bark', ['A8794A', '7C5230', '55361F', '2F1D11'], 'BbnN')
    s.ramp('heart', ['E9C48A', 'C8955A', '8F6234'], 'WwY')
    s.ramp('copper', ['FFC58A', 'E08A45', '9C4F22'], 'Rrz')

    h = s.head
    h.shade('iron')
    h.streak('iron', (0, 1), period=7)
    h.map('f', [
        'IIiiiiaA',
        'IiRiiRaA',
        'BbbbbbbN',
        'iBi..iBa',
        'ia....aA',
        'ia....aA',
        'ia....aA',
        '........',
    ])
    h.map('r', [
        'IIiiiiaa',
        'IiiRiiaA',
        'BbbbbbnN',
        'iiiaaiBa',
        'iiaaaa..',
        'iiaaaa..',
        'iiaaA...',
        '........',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'IIiiiiaA',
        'IiRiiRaA',
        'BbbbbbbN',
        'iWwwwwYa',
        'iwWYWwYa',
        'iawWWwaA',
        'iiawwaaA',
        'iaaaaaAA',
    ])
    h.map('t', [
        'IIIiiiaa',
        'IiBbbbaa',
        'IiBWWbaa',
        'iiBWwbaa',
        'iiBWwbaa',
        'iiBbbbaa',
        'iiiBbaaa',
        'iiiiaaaa',
    ])
    h.outline('iron', faces='rflb', borders='b')

    b = s.body
    b.shade('iron')
    b.streak('iron', (0, 1), period=7, rows=(0, 7))
    b.map('f', [
        'IIiiiiaA',
        'IiBbbBaA',
        'IBWWWWBA',
        'iBWbbWBa',
        'iBWbWwBa',
        'iaBWwBaA',
        'iaaBBaaA',
        'RbRbbRbR',
        'BbBbBbBb',
        'nBnBnBnB',
        'RrbRbRrb',
        'nNnNnNnN',
    ])
    b.map('b', [
        'IIiiiiaA',
        'IiBbbBaA',
        'IBwWWwBA',
        'iBWwwWBa',
        'iBwWYwBa',
        'iBWwwWBa',
        'iaBwwBaA',
        'RbRbbRbR',
        'BbBbBbBb',
        'nBnBnBnB',
        'RrbRbRrb',
        'nNnNnNnN',
    ])
    b.map('r', ['IIia', 'IBba', 'iBba', 'iBba', 'iBba', 'iBba', 'iaaA', 'RbbR', 'BbBb', 'nBnB', 'RbRb', 'nNnN'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    b.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.outline('bark', faces='fb', borders='b', rows=(11, 12))

    a = s.arm
    a.shade('iron')
    a.map('f', ['IIIi', 'IiRi', 'iiia', 'BbbN', 'baaA', '....', '....', 'BbbN', 'IiiA', 'iRaA', 'BbbN', 'nNNn'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['iiia', 'iiaa', 'iaaA', 'bnnN', 'aaAA', '....', '....', 'bnnN', 'iaaA', 'iaaA', 'bnnN', 'nNNn'])
    a.map('t', ['IIIi', 'IiRi', 'iiia', 'iaaA'])

    w = s.waist
    w.shade('bark', rows=(7, 12), faces='rflb')
    w.map('f', ['IIiiiiaA', 'BbBbbBbN', 'ibnIIanb', 'ia.nn.aA', 'a..bb..A'], y=7)
    w.map('b', ['IIiiiiaA', 'BbBbbBbN', 'bnbnnbnb', 'nb.nn.bn', 'n..bb..n'], y=7)
    w.map('r', ['IIia', 'BbbN', 'ibaA', 'ia..', 'a...'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('bark', rows=(0, 5))
    g.map('f', ['BbBb', 'bnbn', 'nbRn', 'nnnN', '....', '....', '....', 'IIii', 'IiiA', 'iaaA', 'aAAA', 'AAAA'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['bbbn', 'bnnn', 'nnnN', 'nnNN', '....', '....', '....', 'iiia', 'iiaA', 'iaAA', 'aAAA', 'AAAA'])

    f = s.foot
    f.map('f', ['IIii', 'iBba', 'BbbN', 'RbbR', 'aaAA', 'AAAA'], y=6)
    f.map('r', ['IIii', 'iBba', 'BbbN', 'RbbR', 'aaAA', 'AAAA'], y=6)
    f.copy('f', 'b')
    f.map('l', ['iiia', 'ibaa', 'bnnN', 'bnnN', 'aAAA', 'AAAA'], y=6)
    f.shade('iron', faces='u')


@armor('prospector')
def prospector(s):
    """A prospector in a long canvas duster: a hard cap with a brass lamp, leather lapels and a bandolier of tool pouches over a cream
    shirt, sleeves rolled to bare forearms, a pickaxe lashed across the back and coat tails split at the hem."""
    # C canvas, L leather, W shirt, Y brass, S steel, G lamp glow
    s.ramp('canvas', ['EBD095', 'C9A164', '906C3C', '5B4024'], 'CcmM')
    s.ramp('leather', ['A06836', '633C1C', '2E1B0C'], 'LlJ')
    s.ramp('shirt', ['FBF1D6', 'DCCB9C', 'A8956A'], 'WwV')
    s.ramp('brass', ['FFE58C', 'E2A52C', '94601A'], 'YyB')
    s.ramp('steel', ['E1E6EC', '9AA3B0', '5C6574'], 'SsT')
    s.dot('G', 0xFFFBD0)

    h = s.head
    h.shade('canvas')
    h.map('f', [
        'CCcccccm',
        'CcyGGycm',
        'LLLLLLll',
        'L......l',
        'L......l',
        'L......l',
        '.L....l.',
        '........',
    ])
    h.map('r', [
        'CCccccmm',
        'Ccccccym',
        'LLLLLLLl',
        '...L....',
        '...L....',
        '...L....',
        '...LL...',
        '........',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'CCccccmm',
        'Cccccccm',
        'LLLLLLll',
        'CcccccmM',
        'cmmmmmMM',
        '........',
        '........',
        '........',
    ])
    h.map('t', ['CCCCccmm', 'CCCccmmm', 'CCccLLmm', 'CcLLccmm', 'CcLLccmm', 'CCccccmm', 'cccccmmm', 'ccmmmmMM'])
    h.outline('canvas', faces='rflb', borders='b')

    b = s.body
    b.shade('canvas')
    b.map('f', [
        'CJWWWwJm',
        'cJJWWwJm',
        'cmJWwJmM',
        'cmcJJcmM',
        'CCCcmmMM',
        'CCCcmmMM',
        'CCCcmmMM',
        'JJJYyJJJ',
        'CCCcmmMM',
        'CCCcmmMM',
        'CCc..cmM',
        'Cc...mmM',
    ])
    b.line('f', 0, 1, 6, 7, ('leather', 2))
    b.line('f', 1, 1, 7, 7, ('leather', 2))
    b.dots('f', ('brass', 1), (3, 4), (5, 6)).dots('f', ('brass', 0), (2, 3), (4, 5))
    b.map('b', [
        'CCcccccm',
        'CcccSssm',
        'CcccLSsm',
        'CcclLcsm',
        'CclLcccm',
        'CclLcccm',
        'ClLcccmM',
        'LLLLlLLL',
        'CcCcmmMM',
        'CcCcmmMM',
        'Ccm..cmM',
        'Cm...mmM',
    ])
    b.line('b', 1, 11, 6, 3, ('leather', 2))
    b.line('b', 0, 11, 5, 3, ('leather', 1))
    b.hline('b', 2, 3, 8, ('steel', 0)).hline('b', 1, 4, 7, ('steel', 1))
    b.dots('b', ('steel', 2), (3, 3), (7, 3))
    b.map('r', ['CcLc', 'CcLc', 'cmLm', 'cmcm', 'cmcm', 'cmcm', 'cmcm', 'LLLL', 'CcmM', 'CcmM', 'Ccm.', 'Cm..'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 1, 0, 0, 1, 1, 0])
    b.notch('b', 'b', [0, 1, 1, 0, 0, 1, 1, 0])
    b.outline('canvas', faces='fb', borders='b', rows=(9, 12))

    a = s.arm
    a.shade('shirt', rows=(0, 7))
    a.map('f', ['CCcm', 'CcmM', 'WwVV', 'wwVV', 'wwVV', 'WWww', 'LLll', '....', '....', '....', 'LLll', 'lllJ'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['cmmM', 'cmMM', 'wVVV', 'VVVV', 'VVVV', 'wwVV', 'lllJ', '....', '....', '....', 'llJJ', 'lJJJ'])
    a.map('t', ['CCcc', 'CcmM', 'cmmM', 'mmMM'])

    w = s.waist
    w.shade('canvas', rows=(7, 12), faces='rflb')
    w.map('f', ['LLLYyLLL', 'CcCcmmMM', 'CcCcmmMM', 'Ccm..cmM', 'Cm...mmM'], y=7)
    w.map('b', ['LLLLlLLL', 'CcCcmmMM', 'CcCcmmMM', 'Ccm..cmM', 'Cm...mmM'], y=7)
    w.map('r', ['LLLL', 'CcmM', 'CcmM', 'Ccm.', 'Cm..'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('canvas', rows=(0, 6))
    g.map('f', ['CcCc', 'cmcm', 'cmLL', 'mmLL', 'mmMM', 'mMMM', '....', '....', 'WWww', 'wwVV', 'LlLl', 'lllJ'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['cmmM', 'mmMM', 'mMMM', 'MMMM', 'MMMM', 'MMMM', '....', '....', 'wwVV', 'wVVV', 'llJJ', 'lJJJ'])

    f = s.foot
    f.map('f', ['WWww', 'wwVV', 'LlLl', 'lLlJ', 'llJJ', 'JJJJ'], y=6)
    f.map('r', ['WWww', 'wwVV', 'LlLl', 'lLlJ', 'llJJ', 'JJJJ'], y=6)
    f.copy('f', 'b')
    f.map('l', ['wwVV', 'wVVV', 'llJJ', 'lJJJ', 'JJJJ', 'JJJJ'], y=6)
    f.dots('f', ('brass', 1), (0, 9), (2, 9)).dots('r', ('brass', 1), (1, 9))
    f.shade('leather', faces='u')


@armor('deepdelver')
def deepdelver(s):
    """A deep dive suit that listens: a round steel helm with one great lens off centre, a lapis collar, sonar rings that spread from a
    lapis core across the chest, ribbed rubber below and twin tanks with a looped hose on the back."""
    # S steel, U rubber, L lapis, W lens
    s.ramp('steel', ['E6ECF4', 'A7B3C6', '6A778C', '38404F'], 'SsaA')
    s.ramp('rubber', ['566074', '2F3544', '171A22'], 'uUv')
    s.ramp('lapis', ['A9CBFF', '4A82EA', '2A52AC', '16306E'], 'LlnN')
    s.ramp('lens', ['EAFCFF', '86CCF8', '2F6CBE', '12306A'], 'WGgh')
    s.dot('Y', 0xFFE48A)

    h = s.head
    h.shade('steel')
    h.streak('steel', (0, 1), period=7)
    h.map('f', [
        'SSssssaA',
        'SSSSSSaA',
        'SWWGgSaA',
        'SWGGgSaA',
        'SGgghSaA',
        'SgghhSaA',
        'sSSSSSaA',
        'uUUUUUUv',
    ])
    h.map('r', [
        'SSssssaa',
        'SssssSSS',
        'sssYYsSg',
        'sssYYsSG',
        'sssssSSg',
        'ssssssaA',
        'sasaaaaA',
        'uUUUUUUv',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSssssaA',
        'SssssssA',
        'ssaaaaaA',
        'saaSSaaA',
        'saaSsaaA',
        'saaaaaaA',
        'sasssaaA',
        'uUUUUUUv',
    ])
    h.map('t', ['SSSSssaa', 'SSssssaa', 'SsSSSsaa', 'SsSWWsaa', 'ssSWGsaa', 'sssSSsaa', 'ssssssaa', 'sssaaaaa'])
    h.outline('steel', faces='rflb', borders='b')

    b = s.body
    b.shade('steel')
    b.streak('steel', (0, 1), period=7, rows=(0, 8))
    b.map('f', [
        'lLLLLLnN',
        'SsannsaA',
        'SnnaannA',
        'SnaLLanA',
        'nalLLlan',
        'nalnLlan',
        'SnnaannA',
        'SsannsaA',
        'uuuuuuuU',
        'UUUUUUUU',
        'uuuuuuuU',
        'UUUUUUUv',
    ])
    b.map('b', [
        'lLLLLLnN',
        'uuLlnLlN',
        'uSsASsAu',
        'uSsASsAu',
        'uLlnLlnu',
        'uSsASsAu',
        'uSsASsAu',
        'uSsASsAu',
        'uLlnLlnu',
        'uSsASsAu',
        'uaAaaAAu',
        'UUUUUUUv',
    ])
    b.map('r', ['lLln', 'SsaA', 'SsaA', 'SsaA', 'nlLn', 'SsaA', 'SsaA', 'SsaA', 'uuuU', 'UUUU', 'uuuU', 'UUUv'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.notch('b', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.map('t', ['lLLLLLLn', 'SSssssaA', 'SssssssA', 'ssssaaaA'])

    a = s.arm
    a.shade('rubber')
    a.map('f', ['SSsa', 'SssA', 'ssaA', 'saaA', 'uuuU', 'UUUU', 'uuuU', 'UUUU', 'lLln', 'uuuU', 'UUUU', 'UUUv'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['sssa', 'ssaA', 'saAA', 'aAAA', 'UUUU', 'UUUv', 'UUUU', 'UUvv', 'nlLn', 'UUUU', 'UUvv', 'Uvvv'])
    a.map('t', ['SSsa', 'SssA', 'ssaA', 'saaA'])

    w = s.waist
    w.shade('steel', rows=(7, 12), faces='rflb')
    w.map('f', ['lLLLLLnN', 'SSsssaaA', 'uuuuuuuU', 'UUUUUUUU', 'uUuUuUuU'], y=7)
    w.map('b', ['lLLLLLnN', 'SSsssaaA', 'uuuuuuuU', 'UUUUUUUU', 'uUuUuUuU'], y=7)
    w.map('r', ['lLln', 'SsaA', 'uuuU', 'UUUU', 'uUuU'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('rubber')
    g.map('f', ['uuuU', 'UUUU', 'uuuU', 'SsaA', 'SsaA', 'UUUU', 'uuuU', 'UUUU', 'lLln', 'uuuU', 'UUUU', 'UUUv'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['UUUU', 'UUUv', 'UUUU', 'saaA', 'aaAA', 'UUvv', 'UUUU', 'UUvv', 'nlLn', 'UUUU', 'UUvv', 'Uvvv'])

    f = s.foot
    f.map('f', ['SsaA', 'sSSa', 'ssaA', 'aaAA', 'AAAA', 'NNNN'], y=6)
    f.map('r', ['SsaA', 'sSSa', 'ssaA', 'aaAA', 'AAAA', 'NNNN'], y=6)
    f.copy('f', 'b')
    f.map('l', ['ssaa', 'saaA', 'aaAA', 'aAAA', 'AAAA', 'NNNN'], y=6)
    f.dots('f', ('lapis', 1), (1, 8), (2, 8)).dots('b', ('lapis', 1), (1, 8), (2, 8))
    f.shade('rubber', faces='u')


@armor('tiller')
def tiller(s):
    """Field clothes: a straw hat with a red band and a wheat ear tucked in it, an untucked linen shirt with rolled sleeves over bare
    forearms, a pocketed apron full of seedlings, patched trousers and wooden clogs, a wheat sheaf tied across the back."""
    # S straw, L linen, B band, A apron, G seedling, W wheat, T trousers, C clog
    s.ramp('straw', ['FFEFA6', 'E8CB6E', 'BA9340', '7C5F25'], 'SsdD')
    s.ramp('linen', ['F8EFDA', 'DDCFAB', 'AD9C7E'], 'LlK')
    s.ramp('band', ['EC6644', 'A93524', '651E1A'], 'BbZ')
    s.ramp('apron', ['C3925C', '8F643B', '5C3D22'], 'AaX')
    s.ramp('green', ['9ED46E', '62984A', '3A6232'], 'GgJ')
    s.ramp('wheat', ['FFDF6A', 'DDAC2E', '8E651C'], 'WwY')
    s.ramp('trouser', ['A0B8D0', '7892AC', '566E8A', '384A66'], 'TtuU')
    s.ramp('clog', ['CF9D60', '93673A', '593A21'], 'CcN')

    h = s.head
    h.shade('straw')
    h.map('f', [
        'SSssssdd',
        'SsSssSsd',
        'BBBBBBWb',
        'dDDDDDDD',
        '........',
        '........',
        '........',
        '........',
    ])
    h.map('r', ['SSssssdd', 'SsSssSsd', 'BBBBBBbb', 'dDDDDDDD', '........', '........', '........', '........'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['SSssssdd', 'SsSssSsd', 'BBBBBBbb', 'dDDDDDDD', '........', '........', '........', '........'])
    h.map('t', ['SSSSssdd', 'SsssssdD', 'SssSSsdD', 'SssSdsdD', 'SssSssdD', 'SsssssdD', 'sssssddD', 'sddddDDD'])
    h.outline('straw', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['........', '........', '........', 'sddddddD'])
    t.map('r', ['........', '........', '........', 'sddddddD'])
    t.map('l', ['........', '........', '........', 'sddddddD'])
    t.map('b', ['........', '........', '........', 'sddddddD'])

    b = s.body
    b.shade('linen')
    b.checker('linen', 1, rows=(0, 12))
    b.map('f', [
        'LLl..lLK',
        'LlAA.AlK',
        'LlAAAAlK',
        'LlAaaAlK',
        'LlAaaAlK',
        'LlAGgAGK',
        'LlaAAalK',
        'LlAaaAlK',
        'LlAAAAlK',
        'LlLlLlLl',
        'lLlLlLlK',
        'lKlKlKlK',
    ])
    b.map('b', [
        'LLlllllK',
        'LwWwWwwK',
        'LWwWWwWK',
        'lLWwWwlK',
        'lLlWWllK',
        'lLBbbBlK',
        'lLWWwwlK',
        'LlWwWwlK',
        'LlWwwWlK',
        'LlLlLlLl',
        'lLlLlLlK',
        'lKlKlKlK',
    ])
    b.dots('f', ('green', 0), (6, 8))
    b.map('r', ['LLlK', 'LlAK', 'LlAK', 'LlAK', 'LlAK', 'LlAK', 'LlAK', 'LlAK', 'LlAK', 'LlLl', 'lLlK', 'lKlK'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [1, 0, 1, 0, 0, 1, 0, 1])
    b.notch('b', 'b', [0, 1, 0, 1, 1, 0, 1, 0])
    b.outline('linen', faces='fb', borders='b', rows=(10, 12))

    a = s.arm
    a.shade('linen', rows=(0, 6))
    a.map('f', ['LLll', 'LGgl', 'Llll', 'lllK', 'lKKK', 'LLll', '....', '....', '....', '....', '....', '....'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['llll', 'lllK', 'llKK', 'lKKK', 'KKKK', 'lllK', '....', '....', '....', '....', '....', '....'])
    a.map('t', ['LLll', 'LlLl', 'lllK', 'lKKK'])

    w = s.waist
    w.shade('trouser', rows=(7, 12), faces='rflb')
    w.map('f', ['AaAaAaAa', 'TTttttuU', 'TtttGGtU', 'TttGgGtU', 'ttttttuU'], y=7)
    w.map('b', ['AaAaAaAa', 'TTttttuU', 'Ttt..ttU', 'ttttttuU', 'ttttttuU'], y=7)
    w.map('r', ['AaAa', 'TTtt', 'Tttt', 'Tttt', 'ttuu'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('trouser', rows=(0, 7))
    g.map('f', ['TTtt', 'Tttt', 'ttGg', 'ttgG', 'tttu', 'LLll', 'lKKK', '....', '....', '....', '....', '....'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['tttu', 'ttuu', 'tuuU', 'uuUU', 'uUUU', 'lllK', 'lKKK', '....', '....', '....', '....', '....'])

    f = s.foot
    f.map('f', ['....', '....', '....', 'CCcc', 'ccNN', 'NNNN'], y=6)
    f.map('r', ['....', '....', '....', 'CCcc', 'ccNN', 'NNNN'], y=6)
    f.copy('f', 'b')
    f.map('l', ['....', '....', '....', 'cccN', 'cNNN', 'NNNN'], y=6)
    f.shade('clog', faces='u')


@armor('harvestwarden')
def harvestwarden(s):
    """The moon over the harvest: a long green robe, a hood with a gold crescent circlet and an emerald, bell sleeves with gold cuffs,
    wheat in gold thread up both sides of the skirt, a crescent over the heart and one large gold moon on the back."""
    # G robe, Y gold, M emerald
    s.ramp('robe', ['7CCB8A', '43A05E', '2C7045', '174330'], 'GgnN')
    s.ramp('gold', ['FFF2A6', 'F4CB4E', 'C78C24', '7A4E14'], 'YyoO')
    s.dot('M', 0xB8FFD6).dot('e', 0x20B070)

    h = s.head
    h.shade('robe')
    h.map('f', [
        'GGggggnn',
        'GgYMeYgn',
        'GgyYYygn',
        'Gn....nN',
        'Gg....gn',
        'Gg....gn',
        '.Gg..gn.',
        '..gGGg..',
    ])
    h.map('r', [
        'GGggggnn',
        'GgggggYn',
        'GggggyYn',
        'Gggng...',
        'Gggn....',
        'Gggn....',
        'GGgng...',
        '.GGgg...',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'GGggggnn',
        'Ggggggnn',
        'GgyyyyNn',
        'GgggggnN',
        'GggggnnN',
        'GgggggnN',
        'GGgggnnN',
        '.GgggnN.',
    ])
    h.map('t', ['GGggggnn', 'GggYYgnn', 'GgYyyYnn', 'GgYyyYnn', 'GggYYgnn', 'Ggggggnn', 'GgggggnN', 'ggggnnNN'])
    h.outline('robe', faces='rflb', borders='b')

    b = s.body
    b.shade('robe')
    b.map('f', [
        'GgyYYyNn',
        'GgyMeygn',
        'GYggggYN',
        'GyYggYyN',
        'GgyYYygN',
        'YyYggggN',
        'GyggggyN',
        'YYyyyyoo',
        'yyoooooO',
        'YyYggYyY',
        'GyggggyN',
        'GyggggyN',
    ])
    b.map('b', [
        'GgyYYyNn',
        'GggYYyyn',
        'GgYyggnN',
        'GYyggggN',
        'GYyggggN',
        'GgYyggnN',
        'GggYYyyn',
        'YYyyyyoo',
        'yyoooooO',
        'GgyYYygn',
        'GgggggnN',
        'GggggnnN',
    ])
    b.map('r', ['GgyY', 'Gggn', 'Gggn', 'Gggn', 'GggN', 'GgYn', 'Ggyn', 'YYyo', 'yooO', 'Gggn', 'GgnN', 'GnnN'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    b.notch('b', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    b.map('t', ['GGggggnn', 'GgyYYynn', 'Gggggnnn', 'gggnnnNN'])

    a = s.arm
    a.shade('robe', rows=(0, 10))
    a.map('f', ['GGgg', 'Gggn', 'Gggn', 'Ggnn', 'Gggn', 'Ggnn', 'gnnN', 'gnnN', 'YyyO', 'yyoO', '....', '....'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['gggn', 'ggnn', 'ggnn', 'gnnN', 'gnnN', 'nnNN', 'nnNN', 'nNNN', 'yooO', 'ooOO', '....', '....'])
    a.map('t', ['GGgg', 'Gggn', 'Gggn', 'Ggnn'])

    w = s.waist
    w.shade('robe', rows=(7, 12), faces='rflb')
    w.map('f', ['YYyyyyoo', 'yyoooooO', 'YyYggYyY', 'GyggggyN', 'GyggggyN'], y=7)
    w.map('b', ['YYyyyyoo', 'yyoooooO', 'GgyYYygn', 'GgggggnN', 'GggggnnN'], y=7)
    w.map('r', ['YYyo', 'yooO', 'Gggn', 'GgnN', 'GnnN'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    w.notch('b', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    g = s.leg
    g.shade('robe', rows=(0, 6))
    g.map('r', ['GGgn', 'Gggn', 'gnnN', 'gnnN', '....', '....', '....', '....', '....', '....', '....', '....'])
    g.copy('r', 'f')
    g.copy('r', 'b')
    g.map('l', ['gggn', 'ggnn', 'nnNN', 'nNNN', '....', '....', '....', '....', '....', '....', '....', '....'])

    f = s.foot
    f.map('f', ['....', '....', 'GGgg', 'YyYg', 'ggnn', 'NNNN'], y=6)
    f.map('r', ['....', '....', 'GGgg', 'ggyY', 'gnnY', 'NNnY'], y=6)
    f.copy('f', 'b')
    f.map('l', ['....', '....', 'gggn', 'gYyn', 'ynnN', 'YnNN'], y=6)
    f.shade('robe', faces='u')


@armor('garden_heart_overalls')
def garden_heart_overalls(s):
    """Denim overalls grown over by a garden: a pillowed bib with a stitched heart pocket and a leaf sprig, brass buttoned straps that
    cross on the back, a patched knee, cuffs rolled into a thick band and a vine with red blossoms winding up one leg."""
    # D denim, S stitch, H heart, L leaf, B blossom
    s.ramp('denim', ['A2CCF2', '5F97DA', '3A6CAD', '234675'], 'DdnN')
    s.ramp('stitch', ['FFEE98', 'E8BC3E', '9A7218'], 'SsY')
    s.ramp('heart', ['FF92A4', 'E4465E', '9E2042'], 'HhR')
    s.ramp('leaf', ['B2EA7A', '63B24E', '387C32'], 'LlJ')
    s.dot('B', 0xFF4A5C).dot('b', 0xFFC0C8)

    w = s.waist
    w.shade('denim')
    w.map('f', [
        '.Dd..dN.',
        '.Sd..dS.',
        'DDDDDDdN',
        'DHHddHHn',
        'DHHHHHHn',
        'DdHHHHdn',
        'DddHHddn',
        'DDDDDDDn',
        'dddddddn',
        'DdddddnN',
        'DdddddnN',
        'DdddddnN',
    ])
    w.dots('f', 'L', (5, 2)).dots('f', 'l', (6, 2))
    w.hline('f', 2, 0, 5, ('denim', 0))
    w.map('b', [
        '.Dd..dN.',
        '..Dd.dN.',
        '...SS...',
        '..dDDd..',
        '.dd..DD.',
        'DdddddnN',
        'DdddddnN',
        'DDDDDDDn',
        'DSSSSSdN',
        'DSdddSdN',
        'DSSSSSdN',
        'DdddddnN',
    ])
    w.map('r', ['DDdn', 'DDdn', 'DSdn', 'DDdn', 'Dddn', 'Dddn', 'Dddn', 'DDDn', 'dddn', 'Dddn', 'Dddn', 'Dddn'])
    w.copy('r', 'l', flip=True)
    w.map('t', ['DDDDDDDD', 'DddddddN', 'DddddddN', 'nnnnnnNN'])
    g = s.leg
    g.shade('denim')
    g.map('f', ['DDdn', 'Dddn', 'Dddn', 'Dddn', 'DSSn', 'DSdn', 'DSSn', 'DDdn', 'DDDd', 'dddn', 'nnnN', '....'])
    g.line('f', 0, 9, 3, 1, ('leaf', 1))
    g.dots('f', 'B', (1, 6)).dots('f', 'b', (1, 5))
    g.dots('f', 'L', (0, 8), (3, 3))
    g.copy('f', 'b')
    g.map('b', ['DDdn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'DDdn', 'DDDd', 'dddn', 'nnnN', '....'])
    g.copy('f', 'r')
    g.map('r', ['DDdn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'Dddn', 'DDdn', 'DDDd', 'dddn', 'nnnN', '....'])
    g.dots('r', 'L', (1, 6), (2, 4)).dots('r', 'B', (2, 5)).dots('r', 'l', (1, 7))
    g.map('l', ['ddnn', 'ddnn', 'dnnN', 'dnnN', 'dnnN', 'dnnN', 'dnnN', 'ddnN', 'ddnn', 'dnnN', 'nnNN', '....'])
    g.map('t', ['DDDD', 'Dddd', 'Dddn', 'dnnN'])


@armor('angler')
def angler(s):
    """A trawlerman's oilskins: a yellow sou'wester with a long tail flap, a blue slicker with rope toggles, a rope bandolier hung with
    floats, a silver catch in the hip pocket, bare forearms above rubber gloves, waders and folded yellow sea boots."""
    # Y oilskin yellow, B slicker, R rope, F fish, C float, W wader
    s.ramp('yellow', ['FFF08C', 'F4CC34', 'C48F1A', '7C5410'], 'YyoO')
    s.ramp('slicker', ['7EC0E4', '3F82B0', '2A5A82', '173654'], 'BbnN')
    s.ramp('rope', ['F0DCAA', 'BE9E6C', '7E6242'], 'Rrq')
    s.ramp('fish', ['FFFFFF', 'C8D8E4', '8AA0B4', '55687C'], 'FfgG')
    s.ramp('float', ['FF8E70', 'D8412C', '8E1E18'], 'Cce')
    s.ramp('wader', ['4E7C98', '2E5470', '183448'], 'Wwx')

    h = s.head
    h.shade('yellow')
    h.map('f', [
        'YYyyyyoo',
        'YyyyyCoO',
        'YYYYYYyo',
        'oOOOOOOO',
        '........',
        '........',
        '........',
        '........',
    ])
    h.map('r', [
        'YYyyyyoo',
        'Yyyyyyoo',
        'YYYYYYYo',
        'oOOOOOOO',
        'yoO.....',
        'yoO.....',
        'yoO.....',
        'ooO.....',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'YYyyyyoo',
        'Yyyyyyoo',
        'YYYYYYyo',
        'oOOOOOOO',
        'YyyyyyoO',
        'yyyyyyoO',
        'yyyyyooO',
        '.yooooO.',
    ])
    h.map('t', ['YYYYyyoo', 'YyyyyyoO', 'Yyyyyyoo', 'Yyyyyyoo', 'Yyyyyyoo', 'yyyyyooO', 'yyyyooOO', 'yyooooOO'])
    h.outline('yellow', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['........', '........', '........', 'yooooooO'])
    t.map('r', ['........', '........', '........', 'yooooooO'])
    t.map('l', ['........', '........', '........', 'yooooooO'])
    t.map('b', ['........', '........', '........', 'yooooooO'])

    b = s.body
    b.shade('slicker')
    b.map('f', [
        'BBBBBBbn',
        'BbBBBBnN',
        'RrbbbbnN',
        'bRrRbbnN',
        'bbRCbbnN',
        'bbbRrFbN',
        'bbbbRrCN',
        'bbbbbRrN',
        'rRrRrRrR',
        'bnnnnnbN',
        'bnFfgGnN',
        'bbnnnnnN',
    ])
    b.map('b', [
        'BBBBBBbn',
        'BbBBBBnN',
        'bbRRRRnN',
        'bRrbbrRN',
        'bRrbbrRN',
        'bbrrrrnN',
        'YYYYYYyo',
        'yyyyyyoo',
        'rRrRrRrR',
        'bnnnnnbN',
        'bbnnnnnN',
        'bbnnnnnN',
    ])
    b.map('r', ['BBbn', 'BbbN', 'bbnN', 'bbnN', 'bbnN', 'bbnN', 'YyyO', 'yyoO', 'rRrR', 'bnbN', 'bnbN', 'bnnN'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [0, 0, 1, 1, 1, 1, 0, 0])
    b.notch('b', 'b', [1, 0, 0, 1, 1, 0, 0, 1])
    b.outline('slicker', faces='fb', borders='b', rows=(10, 12))

    a = s.arm
    a.shade('slicker', rows=(0, 8))
    a.map('f', ['BBBb', 'BbbN', 'bbnN', 'bbnN', 'bnnN', 'bnnN', 'YYyy', 'yyoO', '....', '....', 'WwwW', 'wxxw'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['bbbn', 'bbnN', 'bnnN', 'nnNN', 'nnNN', 'nnNN', 'yyoo', 'yooO', '....', '....', 'wwxx', 'wxxx'])
    a.map('t', ['BBBb', 'BbbN', 'bbnN', 'bnnN'])

    w = s.waist
    w.shade('wader', rows=(7, 12), faces='rflb')
    w.map('f', ['WwWwwWwx', 'WWwwwwxx', 'Wwwwwwwx', 'wwwwwwxx', 'wwwwwxxx'], y=7)
    w.map('b', ['WwWwwWwx', 'WWwwwwxx', 'Wwwwwwwx', 'wwwwwwxx', 'wwwwwxxx'], y=7)
    w.map('r', ['WwWw', 'WWww', 'Wwwx', 'wwxx', 'wxxx'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('wader', rows=(0, 7))
    g.map('f', ['WWww', 'Wwww', 'wwwx', 'wwxx', 'WwwW', 'wxxw', 'xxxx', '....', '....', '....', '....', '....'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['wwwx', 'wwxx', 'wxxx', 'xxxx', 'wwxx', 'wxxx', 'xxxx', '....', '....', '....', '....', '....'])

    f = s.foot
    f.map('f', ['YYyy', 'yyoO', 'WWww', 'wwxx', 'xxxx', 'xxxx'], y=6)
    f.map('r', ['YYyy', 'yyoO', 'WWww', 'wwxx', 'xxxx', 'xxxx'], y=6)
    f.copy('f', 'b')
    f.map('l', ['yyoo', 'yooO', 'wwxx', 'wxxx', 'xxxx', 'xxxx'], y=6)
    f.shade('wader', faces='u')


@armor('tideborn')
def tideborn(s):
    """A suit grown from a deep fish: teal scales that pale to a silver belly, a frilled fin crest over the crown, gill slits on the cheeks
    and ribs, two yellow slit eyes, a scallop shell breastplate holding a pearl, fin blades on the forearms and a dorsal fin down the back."""
    # T scale, F fin, B belly, S shell, E eye
    s.ramp('scale', ['7EE8F0', '2FB5C4', '1F8394', '0F4C5C'], 'TtuU')
    s.ramp('fin', ['D2FFFF', '62DCEC', '3AA0C8'], 'FfV')
    s.ramp('belly', ['F6FFFA', 'B6E6D8', '7CC2C6'], 'BbN')
    s.ramp('shell', ['FFE6F0', 'F0A8C8', 'B8689A'], 'SsP')
    s.dot('E', 0xFFF27A).dot('e', 0x0A1E26).dot('Q', 0xFFFFFF).dot('q', 0xC4E6EE)

    h = s.head
    h.shade('scale')
    h.tile(['TtTt', 'uTtu'], 0, 8, faces='rlb')
    h.map('f', [
        'TTttttuu',
        'TtTttTuu',
        'tuuuuuuU',
        'tEeuueEU',
        'tUtttttu',
        'tU....Uu',
        '.tu..ut.',
        '..FbbF..',
    ])
    h.map('r', [
        'TTttttuu',
        'TtTttTuu',
        'tuuuuuuU',
        'ttuuuueE',
        'tUtUtUtu',
        'tUtUtU..',
        'ttttu...',
        '..Fbb...',
    ])
    h.copy('r', 'l', flip=True)
    h.map('t', ['TTttttuu', 'TtFFFFtu', 'TtFVVFtu', 'TtFVVFtu', 'TtFVVFtu', 'TtFVVFtu', 'TtFFFFtu', 'ttttttuu'])
    h.outline('scale', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['...FF...', '..FfFV..', '.FFfffV.'])
    t.map('r', ['.F.FF.F.', 'FfFFfFfF', 'fVfVfVfV'])
    t.map('l', ['.F.FF.F.', 'FfFFfFfF', 'fVfVfVfV'])
    t.map('b', ['...FF...', '..FfFV..', '.FFfffV.'])

    b = s.body
    b.shade('scale')
    b.tile(['TtTt', 'uTtu'], 0, 8, faces='rlb')
    b.map('f', [
        'TTttttuu',
        'TtTttTuu',
        'tPSSSSPt',
        'PSPSsPsP',
        'PSPQQPsP',
        'PSPqQPsP',
        'ttPSsPtt',
        'ttuuUuuu',
        'UUbBBbUU',
        'tUbBBbUt',
        'UUbBbbUU',
        'tubbbbut',
    ])
    b.map('b', [
        'TTttFFuu',
        'TtTtFfuu',
        'ttTtFfuu',
        'tuTtFfuu',
        'ttutFVtu',
        'tTutFVtt',
        'ttutFVuu',
        'tTutFVut',
        'ttutfVuu',
        'tTtufVtu',
        'ttuuVVuu',
        'ttuuuuuu',
    ])
    b.map('r', ['TTtt', 'TtTt', 'tUtu', 'tutu', 'tUtu', 'tutu', 'tUtu', 'tuuU', 'UUbb', 'tUbb', 'UUbb', 'tubb'])
    b.copy('r', 'l', flip=True)
    b.notch('f', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.notch('b', 'b', [1, 2, 0, 3, 3, 0, 2, 1])
    b.outline('scale', faces='fb', borders='b', rows=(9, 12))

    a = s.arm
    a.shade('scale', rows=(0, 5))
    a.map('f', ['FFfF', 'TtTt', 'tTtu', 'tuuu', 'uuUU', '....', 'FFfV', 'fffV', 'fVVV', 'fVVV', '.VV.', '....'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['ffVV', 'ttuu', 'tuuu', 'uuuU', 'uUUU', '....', 'ffVV', 'fVVV', 'VVVV', 'VVVV', '.VV.', '....'])
    a.map('t', ['FFfF', 'TtTt', 'tTtu', 'tuuu'])

    w = s.waist
    w.shade('scale', rows=(7, 12), faces='rflb')
    w.tile(['tTtT', 'uTtu'], 7, 12, faces='rlb')
    w.map('f', ['UUuuuuUU', 'tuTtuTtu', 'ttbBBbtt', 'tTtbbtTt', 'tutuutut'], y=7)
    w.map('b', ['UUuuuuUU', 'tuTtFfuT', 'ttutFVtt', 'tTtufVtT', 'tutuVVtu'], y=7)
    w.notch('f', 'b', [0, 1, 2, 1, 1, 2, 1, 0])
    g = s.leg
    g.shade('scale', rows=(0, 4))
    g.map('f', ['TtTt', 'tTtu', 'tutu', 'uuUU', '....', '....', '....', 'FfFV', 'tTtu', 'tutu', 'uuUU', 'FfFV'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['tutu', 'tuuU', 'uuUU', 'uUUU', '....', '....', '....', 'ffVV', 'tuuu', 'uuuU', 'uUUU', 'fVVV'])

    f = s.foot
    f.map('f', ['FfFV', 'tTtu', 'tutu', 'uuUU', 'FFfV', 'fVVV'], y=6)
    f.map('r', ['FfFV', 'tTtu', 'tutu', 'uuUU', 'FFfV', 'fVVV'], y=6)
    f.copy('f', 'b')
    f.map('l', ['ffVV', 'tuuu', 'uuuU', 'uUUU', 'fVVV', 'VVVV'], y=6)
    f.shade('scale', faces='u')


@armor('canopy')
def canopy(s):
    """A hood of living leaves under a crown of bare branches that fork over the brow and hold a green gem, a cuirass of leaves in three
    tiers from light collar to dark hem, a vine belt, bark bracers wound with vine and a skirt of long leaf tips."""
    # L leaf, O moss, B bark, V vine, G gem
    s.ramp('leaf', ['D4F08A', '9ED45A', '5F9C38', '2F6428'], 'LlmM')
    s.ramp('moss', ['93B455', '5F8438', '3A5724'], 'OoP')
    s.ramp('bark', ['A27A48', '6E4D26', '3E2A14'], 'Bbn')
    s.ramp('vine', ['7FD04F', '3F962F'], 'Vv')
    s.dot('G', 0x6BFFC0).dot('g', 0x12A66E)

    h = s.head
    h.shade('leaf')
    h.tile(['LlLm', 'lLmL', 'LmLl', 'mLlL'], 0, 8, faces='rlb')
    h.map('f', [
        'LlLmLlmM',
        'lLmLlmLM',
        'MlLmmLlM',
        'Ll....mM',
        'Lm....lM',
        'mM....Mm',
        '.mM..Mm.',
        '..mMMm..',
    ])
    h.map('r', [
        'LlLmLlmm',
        'lLmLlmLm',
        'MlLmmLlM',
        'LlmLm...',
        'LmlLm...',
        'mMlm....',
        '.mMm....',
        '..mM....',
    ])
    h.copy('r', 'l', flip=True)
    h.map('t', ['LLlLlLmm', 'LlLlmLmm', 'lLlLlLmm', 'LlLlLmmM', 'lLlLmLmM', 'LlLmLmmM', 'lLmLmmMM', 'mmmMmMMM'])
    h.outline('leaf', faces='rflb', borders='b')
    t = s.hat
    t.map('f', ['B.B..B.B', '.BB..BB.', '..bGgb..'])
    t.map('r', ['.B.B..B.', '..BBBB..', '...bb...'])
    t.map('l', ['.B..B.B.', '..BBBB..', '...bb...'])
    t.map('b', ['B.B..B.B', '.BBBBBB.', '..bbbb..'])

    b = s.body
    b.shade('leaf')
    b.tile(['LlLm', 'lLmL', 'LmLl'], 0, 12, faces='rlb')
    b.map('f', ['oOLLLLOo'], y=0)
    b.tile(['LLlL', 'LllM', 'lmMm'], 1, 4, faces='f')
    b.tile(['lLlm', 'llmM', 'mMmM'], 4, 7, faces='f', x0=2)
    b.tile(['lmlm', 'mmMm', 'MmMM'], 7, 10, faces='f')
    b.map('f', ['VvVGgVvV', 'mMmMmMmM'], y=10)
    b.map('b', ['oOLLLLOo'], y=0)
    b.tile(['LLlL', 'LllM', 'lmMm'], 1, 4, faces='b')
    b.tile(['lLlm', 'llmM', 'mMmM'], 4, 7, faces='b', x0=2)
    b.tile(['lmlm', 'mmMm', 'MmMM'], 7, 10, faces='b')
    b.vline('b', 3, 1, 10, ('vine', 0)).vline('b', 4, 1, 10, ('vine', 1))
    b.map('b', ['VvVvVvVv', 'mMmMmMmM'], y=10)
    b.vline('r', 1, 1, 10, ('bark', 1)).vline('l', 2, 1, 10, ('bark', 1))
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    b.outline('leaf', faces='fb', borders='b', rows=(9, 12))

    a = s.arm
    a.shade('moss', rows=(0, 5))
    a.map('f', ['LLlL', 'LllM', 'lmMm', 'mMmM', 'OoPo', '....', '....', 'BbbB', 'bVnb', 'BvbB', 'bVnb', '....'])
    a.copy('f', 'b')
    a.copy('f', 'r')
    a.map('l', ['llmM', 'lmMM', 'mMMM', 'MMMM', 'oPPP', '....', '....', 'bbnn', 'nVnb', 'bvnn', 'nVnn', '....'])
    a.map('t', ['LLlL', 'LllM', 'lmMm', 'mMmM'])

    w = s.waist
    w.shade('leaf', rows=(7, 12), faces='rflb')
    w.map('f', ['VvVvVvVv', 'LLlLLllm', 'LllmlmMm', 'lmMm.mM.', 'mM..M...'], y=7)
    w.map('b', ['VvVvVvVv', 'LLlLLllm', 'LllmlmMm', 'lmMm.mM.', 'mM..M...'], y=7)
    w.map('r', ['VvVv', 'LLlm', 'lmMm', 'mM..', 'M...'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [2, 0, 3, 1, 1, 3, 0, 2])
    w.notch('b', 'b', [0, 3, 1, 2, 2, 1, 3, 0])
    g = s.leg
    g.shade('moss', rows=(0, 4))
    g.map('f', ['OoPo', 'oPPP', 'PPPP', 'PPPP', '....', '....', '....', 'OoOo', 'oPoP', 'PoPP', 'BbbB', 'bbnn'])
    g.copy('f', 'b')
    g.copy('f', 'r')
    g.map('l', ['ooPP', 'oPPP', 'PPPP', 'PPPP', '....', '....', '....', 'oPoP', 'PoPP', 'PPPP', 'bbnn', 'bnnn'])

    f = s.foot
    f.map('f', ['OoOo', 'BbbB', 'BVvB', 'bbnn', 'bnnn', 'nnnn'], y=6)
    f.map('r', ['OoOo', 'BbbB', 'BVvB', 'bbnn', 'bnnn', 'nnnn'], y=6)
    f.copy('f', 'b')
    f.map('l', ['ooPP', 'bbnn', 'bvvn', 'bnnn', 'nnnn', 'nnnn'], y=6)
    f.shade('bark', faces='u')


# end of the issue and gathering sets


from armor import *  # noqa: F403,E402


def _b_limb(p, f, r=None, b=None, t=None):
    p.map('f', f)
    p.map('r', r or f)
    p.map('b', b or f)
    p.copy('r', 'l', flip=True)
    if t:
        p.map('t', t)


@armor('gravecaller')
def gravecaller(s):
    """Grave iron cut to a coffin: the helm, the breastplate and the back plate are six sided lids, wide at the shoulder and narrow to the
    foot, rimmed in bone and nailed shut. A burial shroud hangs from the hip, and the rot shows green through the eyes and the nailed cross."""
    # I iron, B bone, R rust, G rot glow, S shroud, P the pit behind the face
    s.ramp('iron', ['9AA9B4', '66767F', '3E4A57', '1F2832'], 'IiaA')
    s.ramp('bone', ['F4EDD2', 'D6CDAA', '9F9678', '5F5945'], 'BbnN')
    s.ramp('rust', ['D08A46', '93502A', '5A2C1A'], 'RrX')
    s.ramp('rot', ['EAFFA8', '9DEB40', '4A9A1E'], 'GgQ')
    s.ramp('shroud', ['D8D2B4', 'A8A184', '6E6954'], 'SsU')
    s.dot('P', 0x090D0E)

    h = s.head
    h.shade('iron')
    h.map('f', [
        'IIiiiiia',
        'RRRrrrrX',
        'iiBBBBba',
        'iBGGPGGb',
        'iBPgPPgb',
        'iBPPPPPb',
        'iaBPBBPa',
        'aiaaaaAa',
    ])
    h.map('r', ['IIIiiiia', 'RRRRrrrX', 'IIiiiiiB', 'IiiBiiaB', 'IiiiiiaB', 'iiiiiaaB', 'iiiiaaaB', 'iaaaaaAA'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['IIiiiiia', 'RRRrrrrX', 'IiiBbiaA', 'IiBGgBaA', 'IiiBbiaA', 'IiiBbiaA', 'iiiBbiaA', 'iaaBbaAA'])
    h.map('t', ['IIIIIIII', 'IiiBbiia', 'IiiBbiia', 'IiBBBBia', 'IiBBBBia', 'IiiBbiia', 'iiiBbiaa', 'iaaaaaaA'])
    h.outline('iron', faces='rlb', borders='b')

    b = s.body
    b.shade('iron')
    b.map('f', [
        'BBBBBBBb',
        'BIiiaaaB',
        'BBBGgBBb',
        'BiiBbaaB',
        'BiiBbaaB',
        'ABiBbaBA',
        'ABiBbaBA',
        'AABiaBAA',
        'SSBiaBAA',
        'SSsBBAAA',
        'SsUBBAAA',
        'sUUaaAAA',
    ])
    b.map('b', [
        'BBBBBBBb',
        'BIiiaaaB',
        'BiiBbaaB',
        'BBBGgBBb',
        'BiiBbaaB',
        'ABiBbaBA',
        'ABiBbaBA',
        'AABiaBAA',
        'AABiaBAA',
        'AAABBAAA',
        'AAABBAAA',
        'AAAaaAAA',
    ])
    b.map('r', ['BBBb', 'IiiA', 'Iiia', 'iiaA', 'iiaA', 'iiaA', 'aaaA', 'aAAA', 'RRrX', 'rrXX', 'aaAA', 'AAAA'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['BBBBBBBb', 'IiiiiaaA', 'iiiiaaAA', 'aaaaaAAA'])
    b.notch('f', 'b', [3, 2, 1, 0, 0, 1, 2, 3])
    b.notch('b', 'b', [3, 2, 1, 0, 0, 1, 2, 3])
    b.outline('iron', faces='fb', borders='b', rows=(8, 12))

    a = s.arm
    a.shade('iron')
    a.map('f', ['BBBb', 'BIiA', 'BiaA', 'iaAA', 'RRrX', 'Iiia', 'iiaA', 'iaaA', 'iaaA', 'aaAA', 'BBBb', 'BbbN'])
    a.map('r', ['BBBb', 'BIGA', 'BiaA', 'iaAA', 'RRrX', 'Iiia', 'iiaA', 'iaaA', 'iaaA', 'aaAA', 'BBBb', 'BbbN'])
    a.map('b', ['BBBb', 'BIiA', 'BiaA', 'iaAA', 'RRrX', 'Iiia', 'iiaA', 'iaaA', 'iaaA', 'aaAA', 'BBBb', 'BbbN'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['BBBB', 'BIiA', 'iiaA', 'aaAA'])

    w = s.waist
    w.shade('iron', rows=(7, 12), faces='rflb')
    w.map('f', ['RBRrrBXX', 'IIiiaaaA', 'IiiaaaaA', 'iaaaaaAA', 'aaAAAAAA'], y=7)
    w.map('b', ['RBRrrBXX', 'IIiiaaaA', 'IiiaaaaA', 'iaaaaaAA', 'aaAAAAAA'], y=7)
    w.map('r', ['RBrX', 'IiiA', 'iiaA', 'iaaA', 'aaAA'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [3, 2, 1, 0, 0, 1, 2, 3])
    w.notch('b', 'b', [3, 2, 1, 0, 0, 1, 2, 3])
    w.outline('iron', faces='fb', borders='b', rows=(9, 12))
    g = s.leg
    _b_limb(g, ['SSSs', 'SssU', '.sU.', '....', 'BBBb', 'BGgb', 'iBbA', 'IiaA', 'IiaA', 'BBBb', 'iiaA', 'AAAA'],
          r=['....', '....', '....', '....', 'BBBb', 'BbbN', 'iBbA', 'IiaA', 'IiaA', 'BBBb', 'iiaA', 'AAAA'],
          b=['....', '....', '....', '....', '....', '....', 'iBbA', 'IiaA', 'IiaA', 'BBBb', 'iiaA', 'AAAA'])

    f = s.foot
    f.shade('iron', rows=(6, 12), faces='rflbu')
    f.map('f', ['BBBb', 'IiiA', 'iaaA', 'iGgA', 'aaAA', 'AAAA'], y=6)
    f.map('r', ['BBBb', 'IiiA', 'iaaA', 'iaGg', 'aaAA', 'AAAA'], y=6)
    f.map('b', ['BBBb', 'IiiA', 'iaaA', 'aaaA', 'aaAA', 'AAAA'], y=6)
    f.copy('r', 'l', flip=True)


@armor('broodsilk')
def broodsilk(s):
    """A widow's cocoon: the cloth is wound in bands and hangs in webs, eight eyes sit in a pointed hood and fangs curl in at the cheeks.
    The back is a spun orb web with a spider at its heart and a red hourglass glows on the belly."""
    # S silk, W web, F fang, H hourglass, E the eyes
    s.ramp('silk', ['9272C4', '6A4C9A', '47306C', '261A40'], 'SsvV')
    s.ramp('web', ['F4ECFF', 'C8B6E6', '8F7CB8'], 'WwU')
    s.ramp('fang', ['FFF8E0', 'D6CCA8'], 'Ff')
    s.ramp('hg', ['FF6A58', 'C8202E', '78101E'], 'HhJ')
    s.dot('E', 0xFF3A3A)

    h = s.head
    h.shade('silk')
    h.map('f', [
        'SSSsssvV',
        'SsVVVVvV',
        'sVEVVEVv',
        'VEEVVEEV',
        'VEVEEVEV',
        'vFVVVVFv',
        'sVFVVFVs',
        'svVFFVvs',
    ])
    h.map('r', ['SSSSssvV', 'SSssssvv', 'SsssvvVV', 'ssssvvVE', 'sssvvVVV', 'sssvvVFV', 'ssvvvVFv', 'vvvvvvVv'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['SSSsssvV', 'SsSWwsvV', 'sSWsVWsv', 'sWWWWWWv', 'sSWsVWsv', 'ssSWwsvv', 'vsvWwvvv', 'vvvvvvvv'])
    h.map('t', ['SSSSSSsv', 'SSsWWsvv', 'SsWssWsv', 'sWsWWsWv', 'sWsWWsWv', 'sSWssWsv', 'vsSWWsvv', 'vvvvvvvv'])

    b = s.body
    b.shade('silk')
    b.bands('silk', (0, 12), step=3)
    b.checker('silk', 0)
    b.map('f', [
        'wW_VV_Ww',
        '_wWVVWw_',
        '__wWWw__',
        '________',
        '________',
        '________',
        '__HHHH__',
        '___Hh___',
        '___hJ___',
        '__hhJJ__',
    ])
    b.map('b', [
        'W__ww__W',
        '_W_ww_W_',
        '__WwwW__',
        'ww_WW_ww',
        'WWWHHWWW',
        'ww_HH_ww',
        '__WwwW__',
        '_W_ww_W_',
        'W__ww__W',
        '___WW___',
        '___ww___',
        '___ww___',
    ])
    b.map('r', ['SSsv', 'WwWw', 'SsSv', 'svsv', 'WwWw', 'SsSv', 'svsv', 'WwWw', 'SsSv', 'svsv', 'WwWw', 'svsv'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSsv', 'SsWWWWsv', 'sSsssvVv', 'vvvvvvVV'])
    b.notch('f', 'b', [1, 3, 1, 2, 2, 1, 3, 1])
    b.notch('b', 'b', [2, 1, 3, 1, 1, 3, 1, 2])

    a = s.arm
    a.shade('silk', rows=(0, 9), faces='rflbt')
    a.bands('silk', (0, 9), step=3)
    for face in 'rfb':
        a.map(face, ['.FF.', 'F..F', 'f..f'])
    a.copy('r', 'l', flip=True)

    w = s.waist
    w.shade('silk', rows=(7, 12), faces='rflb')
    w.bands('silk', (7, 12), step=3)
    w.map('f', ['WwWwWwWw'], y=7)
    w.map('b', ['WwWwWwWw'], y=7)
    w.notch('f', 'b', [1, 3, 2, 0, 0, 2, 3, 1])
    w.notch('b', 'b', [2, 0, 3, 1, 1, 3, 0, 2])
    w.notch('r', 'b', [3, 1, 2, 0])
    w.notch('l', 'b', [0, 2, 1, 3])
    g = s.leg
    g.shade('silk', rows=(0, 7), faces='rflbt')
    g.bands('silk', (0, 7), step=3)
    for face in 'rflb':
        g.map(face, ['_' * 4] * 5 + ['WwWw', 'sssv'])
    g.notch('f', 'b', [0, 0, 0, 0])

    f = s.foot
    f.shade('silk', rows=(6, 12), faces='rflbu')
    f.map('f', ['WwWw', 'SssV', 'SssV', 'sssv', 'sFFv', 'vvvv'], y=6)
    f.map('r', ['WwWw', 'SssV', 'SssF', 'ssvf', 'sssv', 'vvvv'], y=6)
    f.map('b', ['WwWw', 'SssV', 'SssV', 'sssv', 'sssv', 'vvvv'], y=6)
    f.copy('r', 'l', flip=True)


@armor('ossuary')
def ossuary(s):
    """A skeleton worn open: ribs, spine, pelvis and shin bones laid over black cloth with the bare arms and thighs left to show.
    A skull cap with red pinpoints in the sockets, a skull on each shoulder and bone toes finish it."""
    # B bone, C cloth, R blood
    s.ramp('bone', ['FBF4DC', 'E3D9B8', 'B2A584', '6E6552'], 'BbnN')
    s.ramp('cloth', ['4C4268', '31294A', '1B1530'], 'CcK')
    s.dot('P', 0x0B0710).dot('R', 0xE0343C).dot('r', 0x8A1824)

    h = s.head
    h.shade('bone')
    h.map('f', ['BBBBbbbn', 'BbbbbNbN', 'bPPbbPPb', 'bPRbbRPb', 'bbbPPbbn', 'Bbnbbnbn', 'nBPBBPBn', 'nPbPPbPn'])
    h.map('r', ['BBBBbbbn', 'Bbbbbbbn', 'bbbbbbPP', 'bbbbbbPb', 'bbnbbbbn', 'bbnbbPbn', 'nnbbbBBn', 'nbbbbPPn'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['BBBBbbbn', 'BbbbbbbN', 'bbbBBbbn', 'bbbBbbbn', 'bbnBbnbn', 'nbnBbnbn', 'nnnBBnnn', 'nPnPPnPn'])
    h.map('t', ['BBBBBbbn', 'BbbbbbbN', 'BbbNNbbN', 'bbNbbNbN', 'bbNbbNbN', 'bbbNNbbN', 'nbbbbbnN', 'nnnnnnNN'])
    h.outline('bone', faces='rlb', borders='b')

    b = s.body
    b.shade('cloth')
    b.map('f', [
        'CCCcccKK',
        'cBBBbbbK',
        'cBBBbbnK',
        'CcKBbKcC',
        'cBBBbbnK',
        'CcKBbKcC',
        'cBnBbnbK',
        'CCcBbcKK',
        'CCCcccKK',
        'BbBbBbBn',
        'CCcccKRK',
        'cCcKcrRK',
    ])
    b.map('b', [
        'CCCcccKK',
        'cBBBbbnK',
        'CcKBbKcC',
        'cBBBBbnK',
        'CcKBbKcC',
        'cBBBBbnK',
        'CcKBbKcC',
        'cBBBBbnK',
        'CCcBbcKK',
        'BbBbBbBn',
        'CCcccKKK',
        'cCcKcKcK',
    ])
    b.map('r', ['CCcK', 'cBnK', 'CcKK', 'cBnK', 'CcKK', 'cBnK', 'CcKK', 'cKKK', 'CcKK', 'BbBn', 'cKKK', 'cKcK'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['CCCCCCcK', 'CcccccKK', 'CccccKKK', 'cKKKKKKK'])
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])

    a = s.arm
    a.map('f', ['BBBb', 'BPPb', 'bPPn', 'nBBn', '.nn.', '....', '....', '....', '....', 'BBBb', 'BbbN', 'bnnN'])
    a.map('r', ['BBBb', 'BPPb', 'bPPn', 'nBBn', '.nn.', '....', '....', '....', '....', 'BBBb', 'BbbN', 'bnnN'])
    a.map('b', ['BBbn', 'BbnN', 'bnnN', 'nnNN', '.NN.', '....', '....', '....', '....', 'BBBb', 'BbbN', 'bnnN'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['BBBB', 'BbbN', 'bbnN', 'nnNN'])
    a.dots('f', 'R', (1, 2)).dots('r', 'R', (2, 2))

    w = s.waist
    w.shade('cloth', rows=(7, 12), faces='rflb')
    w.map('f', ['CCCcccKK', 'cBBnnBbK', 'cCBBbbCK', 'cKCCcKKK', 'cKCrRcKK'], y=7)
    w.map('b', ['CCCcccKK', 'cBBBbbbK', 'ccBBbbcK', 'cKcBbcKK', 'cKcKbcKK'], y=7)
    w.map('r', ['CCcK', 'cBnK', 'cCKK', 'cKKK', 'cKKK'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [3, 2, 0, 0, 0, 0, 2, 3])
    w.notch('b', 'b', [3, 2, 0, 0, 0, 0, 2, 3])
    g = s.leg
    _b_limb(g, ['....'] * 6 + ['BBBb', 'BbbN', '.Bb.', '.Bb.', '.Bb.', 'BbbN'],
          r=['....'] * 6 + ['BBBb', 'BbbN', '.Bb.', '.Bb.', '.Bb.', 'BbbN'],
          b=['....'] * 8 + ['.Bb.', '.Bb.', '.Bb.', 'BbbN'])

    f = s.foot
    f.map('f', ['KKKK', 'cKcK', '....', '....', 'BbBb', 'nNnN'], y=6)
    f.map('r', ['KKKK', 'cKcK', '....', '....', '..Bb', '.nNN'], y=6)
    f.map('b', ['KKKK', 'cKcK', '....', '....', '....', '....'], y=6)
    f.copy('r', 'l', flip=True)
    f.shade('bone', faces='u')


@armor('bogmantle')
def bogmantle(s):
    """A swamp coat of living slime: a hood that sags, a body of bubbles and a hem that drips in long round tongues. Everything shines wet,
    with a nucleus glowing in the belly and bubbles floating up the left side."""
    # L slime, Y nucleus, K the murk, W a wet glint
    s.ramp('slime', ['B8F07A', '7FC24A', '4A8530', '2A4F22'], 'LlmM')
    s.ramp('core', ['FFF6A0', 'FFC840', 'E07A1E'], 'YyO')
    s.dot('K', 0x16260F).dot('W', 0xEFFFD0)

    h = s.head
    h.shade('slime')
    h.map('f', [
        'LLLllmmM',
        'LlWlmmmM',
        'lLlllmmm',
        'lmKKKKmM',
        'lKYyKYym',
        'lmKKKKmm',
        'lmmKKmmM',
        'mlmmmlmM',
    ])
    h.map('r', ['LLLllmmm', 'Llllmmmm', 'lllmmmKK', 'llmmmKKm', 'lmmmmKYm', 'lmmmmmKm', 'lmmmmmmM', 'mmmmmmMM'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['LLLllmmM', 'LlWlmmmM', 'lLlmWmmM', 'lmmmmmmM', 'lmlmmmlM', 'lmmmmmmM', 'mmmlmmmM', 'mmmmmmMM'])
    h.map('t', ['LLLLLllm', 'LWllllmm', 'LllllmmM', 'lllllmmM', 'llllmmmM', 'lllmmmMM', 'llmmmmMM', 'lmmmmMMM'])
    h.notch('f', 'b', [0, 1, 0, 1, 0, 2, 0, 0])
    h.notch('b', 'b', [1, 0, 2, 0, 1, 0, 2, 1])
    h.outline('slime', faces='rlb', borders='b')

    b = s.body
    b.shade('slime')
    b.map('f', [
        'LLLllmmm',
        'LWLllmmM',
        'LLllKmmM',
        'lllmKmmM',
        'lmlmmmmM',
        'lmKKKKmM',
        'lKYYyyKM',
        'lKyyOOKM',
        'lmKKKKmM',
        'lmmmlmmM',
        'mlmmmmMM',
        'mmmMmmMM',
    ])
    b.map('b', [
        'LLLllmmm',
        'LlLlmmmM',
        'lllmmWmM',
        'lmlmmmmM',
        'lmmmlmmM',
        'lmWmmmmM',
        'lmmmmlmM',
        'mlmmmmmM',
        'mmmlmmMM',
        'mlmmmmMM',
        'mmmMmmMM',
        'mmMMMmMM',
    ])
    b.map('r', ['LLlm', 'LlmM', 'llmM', 'lmmM', 'lmmM', 'lmlM', 'mmmM', 'lmmM', 'mmmM', 'mlmM', 'mmMM', 'mMMM'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['LLLLLllm', 'LlllllmM', 'llllllmM', 'lmmmmmMM'])
    b.notch('f', 'b', [3, 1, 0, 2, 2, 0, 1, 3])
    b.notch('b', 'b', [2, 0, 1, 3, 3, 1, 0, 2])

    a = s.arm
    a.shade('slime', rows=(0, 6), faces='rflbt')
    a.map('f', ['LLLl', 'LWlm', 'llmm', 'lmmM', 'mmMM', '.mM.', '....', '....', '....', 'LLlm', 'lmmM', '.mM.'])
    a.map('r', ['LLLl', 'LWlm', 'llmm', 'lmmM', 'mmMM', '.mM.', '....', '....', '....', 'LLlm', 'lmmM', '.mM.'])
    a.map('b', ['LLLl', 'LlWm', 'llmm', 'lmmM', 'mmMM', '.mM.', '....', '....', '....', 'LLlm', 'lmmM', '.mM.'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['LLLl', 'LlWm', 'llmm', 'lmmM'])

    w = s.waist
    w.shade('slime', rows=(7, 12), faces='rflb')
    w.map('f', ['LLlmmmMM', 'LWllmmmM', 'llmmmmmM', 'lmmmmMmM', 'mmmMmmMM'], y=7)
    w.map('b', ['LLlmmmMM', 'LlllmWmM', 'llmmmmmM', 'lmmmmMmM', 'mmmMmmMM'], y=7)
    w.notch('f', 'b', [2, 0, 3, 1, 1, 3, 0, 2])
    w.notch('b', 'b', [0, 2, 1, 3, 3, 1, 2, 0])
    g = s.leg
    _b_limb(g, ['LLLl', 'LWlm', 'llmm', 'lmmM', 'lmmM', 'lmlM', 'mmmM', 'mmmM', 'mmMM', 'mMMM', '....', '....'])
    g.notch('f', 'b', [2, 0, 1, 2])
    g.notch('b', 'b', [1, 2, 0, 2])

    f = s.foot
    f.shade('slime', rows=(6, 12), faces='rflbu')
    f.map('f', ['LLLl', 'LWlm', 'llmM', 'lmmM', 'mmMM', 'MMMM'], y=6)
    f.map('r', ['LLLl', 'LWlm', 'llmM', 'lmmM', 'mmMM', 'MMMM'], y=6)
    f.map('b', ['LLLl', 'LlWm', 'llmM', 'lmmM', 'mmMM', 'MMMM'], y=6)
    f.copy('r', 'l', flip=True)


def _b_slab(p, face, x0, y0, x1, y1, hi, mid, lo, dk=None):
    """A faceted block: a lit top and left edge, a shaded bottom and right edge, so stacked blocks read as cut stone."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if y == y0 or x == x0:
                ch = hi
            elif y == y1 - 1 or x == x1 - 1:
                ch = lo if dk is None else dk
            else:
                ch = mid
            p.put(face, x, y, ch)
    p.put(face, x1 - 1, y0, mid)
    p.put(face, x0, y1 - 1, mid)


@armor('nullweave')
def nullweave(s):
    """A robe cut from the dark between stars. It hangs to a slanted, torn hem, one shoulder is bound in a lit band, a constellation is
    stitched across the chest and a pale eclipse hangs on the back. The mask is split: half void, half woven, with the eyes cut in the seam."""
    # V void, W weave, R the lit band, E the eclipse, s a star
    s.ramp('void', ['6A3FA8', '3F2270', '231243', '110722'], 'VvuU')
    s.ramp('weave', ['B78CF0', '8458CC', '5A369E', '361C6C'], 'WwxX')
    s.ramp('rim', ['F6E8FF', 'CCA0FF', '8A4CD8'], 'RrQ')
    s.ramp('moon', ['FFFFFF', 'DCD4F4', '9C8CC8'], 'EeF')
    s.dot('s', 0xFFFFFF).dot('Y', 0xF6F0FF)

    h = s.head
    h.shade('void')
    h.map('f', [
        'WWWwvVVu',
        'WWwwvvVu',
        'WwwxvvuU',
        'wwYYUYYv',
        'WwwxvvuU',
        'wwxxvuUU',
        'wxxXuuUU',
        'xxXXvuUU',
    ])
    h.map('r', ['WWWwwvVu', 'WWwwwvvu', 'WwwwxvuU', 'wwwxxvYY', 'WwwxxvuU', 'wwxxxvuU', 'wxxXXuuU', 'xxXXXuUU'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['WWWwvVVu', 'WWwwvvVu', 'WwwxvvuU', 'WwwxvvuU', 'WwwxvvuU', 'wwxxvuUU', 'wxxXuuUU', 'xxXXvuUU'])
    h.map('t', ['WWWWvVVV', 'WWwwwvvV', 'WwwwxvvV', 'WwwxxvvV', 'wwwxxvvu', 'wwxxxvuu', 'wxxxXuuu', 'xxxXXuuU'])
    t = s.hat
    t.map('f', ['R.rR.rR.', 'RRrRRrRR'])
    t.map('r', ['.R.rR.r.', 'RRrRRrRR'])
    t.map('l', ['.r.Rr.R.', 'RRrRRrRR'])
    t.map('b', ['R.rR.rR.', 'RRrRRrRR'])
    t.map('t', ['RRrRRrRR'] + ['________'] * 7)

    b = s.body
    b.shade('void')
    b.map('f', [
        'RrQ_____',
        '_RrQ____',
        '__RrQ___',
        '___RrQ__',
        '____RrQ_',
        '_____RrQ',
        '______Rr',
        '_______R',
        '________',
        '________',
        '________',
        '________',
    ])
    b.dots('f', 's', (5, 0), (7, 2), (0, 4), (2, 6), (1, 8), (3, 9), (5, 10)).dots('f', ('weave', 1), (1, 5), (2, 7), (2, 9), (4, 10))
    b.map('b', [
        '________',
        '________',
        '________',
        '__EEEE__',
        '_EUUUUe_',
        '_EUUUUe_',
        '_EUUUUe_',
        '_EUUUUe_',
        '__eeee__',
    ])
    b.dots('b', ('void', 3), (2, 4), (3, 4), (4, 4), (5, 4), (2, 5), (3, 5), (4, 5), (5, 5), (2, 6), (3, 6), (4, 6), (5, 6), (2, 7), (3, 7), (4, 7), (5, 7))
    b.map('r', ['RRrQ', 'vvvu', 'vvuU', 'vuuU', 'vuuU', 'vuUU', 'vuUU', 'vuUU', 'vuUU', 'vuUU', 'uUUU', 'uUUU'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['RRrRRrQQ', 'VvvvvuuU', 'vvvuuuUU', 'uuuuUUUU'])
    b.notch('f', 'b', [3, 2, 1, 2, 0, 1, 3, 2])
    b.notch('b', 'b', [2, 0, 2, 1, 3, 1, 2, 1])
    b.outline('void', faces='fb', borders='b', rows=(8, 12))

    a = s.arm
    a.shade('weave', tone=2)
    a.map('f', ['RRRR', 'RrrQ'])
    a.map('r', ['RRRR', 'RrrQ'])
    a.map('b', ['RRRR', 'RrrQ'])
    a.map('t', ['RRrR', 'RrrQ', 'wwxx', 'wxxX'])
    a.notch('f', 'b', [3, 1, 1, 3])
    a.notch('b', 'b', [2, 0, 0, 2])
    a.notch('r', 'b', [3, 1, 0, 2])
    a.notch('l', 'b', [2, 0, 1, 3])

    w = s.waist
    w.shade('void', rows=(7, 12), faces='rflb')
    w.map('f', ['RrRrRrRr', 'vvvuuuUU', 'vvuuuUUU', 'vuuUUUUU', 'uUUUUUUU'], y=7)
    w.map('b', ['RrRrRrRr', 'vvvuuuUU', 'vvuuuUUU', 'vuuUUUUU', 'uUUUUUUU'], y=7)
    w.notch('f', 'b', [0, 1, 2, 3, 4, 3, 2, 1])
    w.notch('b', 'b', [1, 3, 0, 2, 4, 1, 3, 0])
    w.notch('r', 'b', [1, 3, 2, 4])
    w.notch('l', 'b', [4, 2, 3, 1])
    g = s.leg
    g.shade('void', rows=(0, 6), faces='rflbt')
    g.map('f', ['....'] * 3 + ['vvuU', 'vuuU', 'uUUU'])
    g.copy('f', 'r').copy('f', 'b').copy('f', 'l')
    g.map('f', ['....'] * 3 + ['vvuU', 'vuuU', 'uUUU'])

    f = s.foot
    f.shade('void', rows=(6, 9), faces='rflb')
    f.map('f', ['WWwx', 'vuuU', 'uUUU', '.UU.', '....', '....'], y=6)
    f.map('r', ['WWwx', 'vuuU', 'uUUU', '.UU.', '....', '....'], y=6)
    f.map('b', ['WWwx', 'vuuU', 'uUUU', '.UU.', '....', '....'], y=6)
    f.copy('r', 'l', flip=True)


@armor('warplate')
def warplate(s):
    """A bruiser in gilt plate: a boar mask with two curved tusks and a red crest, pauldrons like beaten bells, a deep belly plate under a long
    red tabard, black hide at every joint."""
    # G gold, K black hide, R red, T tusk, Y the small eyes
    s.ramp('gold', ['FFF0A0', 'F5C23A', 'C28A1E', '7A4C12'], 'GgdD')
    s.ramp('hide', ['6A6274', '453F52', '2A2433', '120E16'], 'KkjJ')
    s.ramp('red', ['F0584A', 'B82A24', '741614'], 'RrX')
    s.ramp('tusk', ['FFFBEA', 'DCD0AE', '9C8E6E'], 'TtU')
    s.dot('Y', 0xFFF4A0)

    h = s.head
    h.shade('gold')
    h.map('f', [
        'GGGRrgdD',
        'GGgRrggd',
        'KYYkkYYj',
        'GgKKkkjd',
        'TgKKkkjt',
        'TgKJKJkt',
        'gTKKKKTd',
        'GgddddDD',
    ])
    h.map('r', ['GGGRrgdd', 'GGgRrggd', 'GGgggdKY', 'GgdddgKk', 'GgddddKT', 'GdddddKT', 'ddddddgt', 'dDDDDDdD'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['GGRRrrdD', 'GgRRRrgD', 'gdRRRrdD', 'gdRRrrdD', 'gdRrrXdD', 'gdRrXXdD', 'ddDXXDDD', 'dDDDDDDD'])
    h.map('t', ['GGGRrgdD'] * 8)
    h.outline('gold', faces='rlb', borders='b')

    b = s.body
    b.shade('gold')
    b.streak('gold', (0,), period=7)
    b.map('f', [
        'GGGGGGgd',
        'GGgRrgdD',
        'GggRrgdD',
        'GgdRrddD',
        'dddRrdDD',
        'GGGRrGgd',
        'gggRrgdd',
        'dddRrdDD',
        'KkKGGKkj',
        'gdRRrrdD',
        'gdRRrrdD',
        'dDXrrXDD',
    ])
    b.map('b', ['GGGGGGgd', 'GGgRrgdD', 'GggRrgdD', 'GgdRrddD', 'dddRrdDD', 'GGGGGGgd', 'GGgRrggd', 'gddRrddD', 'KKKRrKKj', 'gdRRrrdD', 'gdRRrrdD', 'dDXrrXDD'])
    b.map('r', ['GGGg', 'GgdD', 'dddD', 'dDDD', 'GGGg', 'Gggd', 'dddD', 'KkKj', 'gdRr', 'gdRr', 'gdRr', 'dDXr'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['GGGGGGGg', 'Ggggggdd', 'ggddddDD', 'ddDDDDDD'])
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.outline('gold', faces='fb', borders='b', rows=(11, 12))

    a = s.arm
    a.shade('gold')
    a.map('f', ['GGGg', 'Gggd', 'ggdD', 'gddD', 'dDDD', 'dDDD', 'KkKj', 'kKjJ', 'GGgd', 'Ggdd', 'gddD', '....'])
    a.map('r', ['GGGg', 'Gggd', 'ggdD', 'gddD', 'dDDD', 'dDDD', 'KkKj', 'kKjJ', 'GGgd', 'Ggdd', 'gddD', '....'])
    a.map('b', ['GGGg', 'Gggd', 'ggdD', 'gddD', 'dDDD', 'dDDD', 'KkKj', 'kKjJ', 'GGgd', 'Ggdd', 'gddD', '....'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['GGGG', 'Gggd', 'ggdD', 'dDDD'])

    w = s.waist
    w.shade('gold', rows=(7, 12), faces='rflb')
    w.map('f', ['KkKGGKkj', 'GGRRrrgd', 'GgRRrrdD', 'gdRRrrdD', 'dDXrrXDD'], y=7)
    w.map('b', ['KkKGGKkj', 'GGgggggd', 'GggggddD', 'gdddddDD', 'dDDDDDDD'], y=7)
    w.map('r', ['KkKj', 'GGgd', 'Ggdd', 'gddD', 'dDDD'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [1, 0, 0, 0, 0, 0, 0, 1])
    w.notch('b', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    g = s.leg
    _b_limb(g, ['....'] * 4 + ['KkKj', 'KGgj', 'GGGg', 'Gggd', 'ggdD', 'GGgd', 'gddD', 'dDDD'],
          r=['....'] * 4 + ['KkKj', 'KGgj', 'GGGg', 'Gggd', 'ggdD', 'GGgd', 'gddD', 'dDDD'],
          b=['....'] * 4 + ['KkKj', 'kKjJ', 'GGGg', 'Gggd', 'ggdD', 'GGgd', 'gddD', 'dDDD'])

    f = s.foot
    f.shade('gold', rows=(6, 12), faces='rflbu')
    f.map('f', ['GGGg', 'Ggdd', 'KkKj', 'gddD', 'dDDD', 'JJJJ'], y=6)
    f.map('r', ['GGGg', 'Ggdd', 'KkKj', 'gddD', 'dDDD', 'JJJJ'], y=6)
    f.map('b', ['GGGg', 'Ggdd', 'KkKj', 'gddD', 'dDDD', 'JJJJ'], y=6)
    f.copy('r', 'l', flip=True)


@armor('echoplate')
def echoplate(s):
    """A warden's plate in drowned teal. Rings of light spread from the sensor at the heart of the chest like a call that has not come back,
    antler horns fan from the crown, and every seam holds a thin vein of soul light."""
    # P plate, H horn, S soul light, D the dark behind the plates
    s.ramp('plate', ['4A8E96', '2A6068', '173F48', '0A222A'], 'PpqQ')
    s.ramp('horn', ['F2EBCC', 'CFC6A0', '8F8668', '5A5342'], 'HhjJ')
    s.ramp('soul', ['E8FFFF', '5EF2E6', '1FA3A8'], 'SsZ')
    s.dot('D', 0x04121A)

    h = s.head
    h.shade('plate')
    h.map('f', [
        'PPpppqqQ',
        'PpppppqQ',
        'pDDDDDDq',
        'PDHHDHHq',
        'pDhhDhhq',
        'ppDDDDqq',
        'pDSDSDSq',
        'qqDDDDqQ',
    ])
    h.map('r', ['PPPpppqQ', 'PpppppqQ', 'pppqDDDD', 'ppqqDDHH', 'ppqqDDhh', 'pqqQDDDq', 'pqqQDDSq', 'qqQQDDqQ'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['PPpppqqQ', 'PppZsqqQ', 'PppZsqqQ', 'pppZsqqQ', 'pppZsqqQ', 'ppqZsqQQ', 'pqqZsqQQ', 'qqQQQQQQ'])
    h.map('t', ['PPPPPPpq', 'PpppppqQ', 'PppZZpqQ', 'PpZppZqQ', 'PpZppZqQ', 'PppZZpqQ', 'pppppqqQ', 'pqqqqqQQ'])
    h.streak('plate', (0,), period=7, faces='rflb')
    h.outline('plate', faces='rlb', borders='b')
    t = s.hat
    t.map('f', ['H.h..h.H', 'HHhjjhHH'])
    t.map('r', ['..H.hH..', '.HHhhHH.'])
    t.copy('r', 'l', flip=True)
    t.map('b', ['H.h..h.H', 'HHhjjhHH'])

    b = s.body
    b.shade('plate')
    b.streak('plate', (0,), period=7)
    b.map('f', [
        '________',
        '__ZZZZ__',
        '_Z____Z_',
        'Z__SS__Z',
        'Z__sZ__Z',
        '_Z____Z_',
        '__ZZZZ__',
        '________',
        'ZZZZZZZZ',
    ])
    b.map('b', ['___Zs___'] * 11)
    b.map('b', ['__ZSsZ__'], y=2)
    b.map('b', ['__ZSsZ__'], y=6)
    b.map('r', ['PPpq', 'Ppqq', 'pqqQ', 'pqqQ', 'pqqQ', 'pqqQ', 'qqQQ', 'qQQQ', 'ZZZZ', 'qqQQ', 'qQQQ', 'QQQQ'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['PPPPPPPp', 'Ppppppqq', 'pppppqqQ', 'qqqqqQQQ'])
    b.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])
    b.outline('plate', faces='fb', borders='b', rows=(11, 12))

    a = s.arm
    a.shade('plate')
    a.map('f', ['PPpq', 'PHhq', 'PpHq', 'pqqQ', 'qqQQ', 'DZZD', 'DDsD', 'PPpq', 'pqQQ', 'PPpq', 'pqQQ', 'qQQD'])
    a.map('r', ['HHhj', 'PHhj', 'PpHj', 'pqqQ', 'qqQQ', 'DZZD', 'DDsD', 'PPpq', 'pqQQ', 'PPpq', 'pqQQ', 'qQQD'])
    a.map('b', ['PPpq', 'Ppqq', 'pqqQ', 'pqqQ', 'qqQQ', 'DZZD', 'DDsD', 'PPpq', 'pqQQ', 'PPpq', 'pqQQ', 'qQQD'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['PHhP', 'PpHq', 'pqqQ', 'qqQQ'])

    w = s.waist
    w.shade('plate', rows=(7, 12), faces='rflb')
    w.map('f', ['qPPZZPPq', 'PPpqqpQQ', 'PpqqqqQQ', 'pqQqqQQQ', 'qQQQQQQQ'], y=7)
    w.map('b', ['qPPZZPPq', 'PPpqqpQQ', 'PpqqqqQQ', 'pqQqqQQQ', 'qQQQQQQQ'], y=7)
    w.map('r', ['qPPq', 'PpqQ', 'pqqQ', 'pqQQ', 'qQQQ'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    w.notch('b', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    g = s.leg
    _b_limb(g, ['....'] * 3 + ['pqqQ', 'HhhH', 'PPpq', 'pqqQ', 'pZsQ', 'pqqQ', 'PPpq', 'pqQQ', 'qQQD'],
          r=['....'] * 3 + ['pqqQ', 'jHHj', 'PPpq', 'pqqQ', 'pZsQ', 'pqqQ', 'PPpq', 'pqQQ', 'qQQD'],
          b=['....'] * 3 + ['pqqQ', 'pqqQ', 'PPpq', 'pqqQ', 'pZsQ', 'pqqQ', 'PPpq', 'pqQQ', 'qQQD'])

    f = s.foot
    f.shade('plate', rows=(6, 12), faces='rflbu')
    f.map('f', ['PPpq', 'pqQQ', 'pZsQ', 'qQQD', 'QQQD', 'DDDD'], y=6)
    f.map('r', ['PPpq', 'pqQQ', 'pZsQ', 'qQQD', 'QQQD', 'DDDD'], y=6)
    f.map('b', ['PPpq', 'pqQQ', 'pZsQ', 'qQQD', 'QQQD', 'DDDD'], y=6)
    f.copy('r', 'l', flip=True)


@armor('colossus')
def colossus(s):
    """A suit of cut stone: faceted slabs lie over each other, so nothing is round. Boulders sit on the shoulders with moss on top, a cracked
    slab on the chest holds the heartrock lit from inside, and the crumbling hem breaks off in chunks."""
    # S, s, d, D the stone from lit to dark, M moss, H the heartrock
    s.ramp('stone', ['C4C8CE', '8E929A', '5C606A', '30333C'], 'SsdD')
    s.ramp('moss', ['A6D45A', '6FA23A', '3F6B28'], 'MmN')
    s.ramp('heart', ['FFF0B0', 'FFB03A', 'D4601E'], 'HhR')

    def sl(p, face, x0, y0, x1, y1):
        _b_slab(p, face, x0, y0, x1, y1, 'S', 's', 'd', 'D')

    h = s.head
    h.shade('stone', tone=2)
    for face in 'f':
        sl(h, face, 0, 0, 8, 2)
        sl(h, face, 0, 2, 8, 4)
        h.rect(face, 0, 4, 8, 6, 'D')
        sl(h, face, 0, 6, 8, 8)
    h.map('f', ['_MMm____'], y=0)
    h.map('f', ['__HH_HH_', '_dDDDDDd'], y=4)
    for face in 'rl':
        sl(h, face, 0, 0, 8, 2)
        sl(h, face, 0, 2, 8, 4)
        sl(h, face, 0, 4, 8, 8)
    h.map('r', ['_____DDD', '_____DD_'], y=4)
    h.map('l', ['DDD_____', '_DD_____'], y=4)
    sl(h, 'b', 0, 0, 8, 3)
    sl(h, 'b', 0, 3, 4, 6)
    sl(h, 'b', 4, 3, 8, 6)
    sl(h, 'b', 0, 6, 8, 8)
    sl(h, 't', 0, 0, 8, 8)
    h.map('t', ['________', '__MMm___', '_MMmmN__', '_mmNNN__', '__mNN___'])
    h.map('f', ['_MMm____'], y=0)

    b = s.body
    b.shade('stone', tone=2)
    sl(b, 'f', 0, 0, 8, 2)
    sl(b, 'f', 0, 2, 3, 7)
    sl(b, 'f', 5, 2, 8, 7)
    b.rect('f', 3, 2, 5, 7, 'D')
    b.map('f', ['__hh____', '__HH____', '__hR____'], y=3)
    b.map('f', ['__hh____', '__HH____', '__hR____'], y=3)
    b.dots('f', 'D', (6, 3), (6, 4), (7, 5))
    b.map('f', ['___hh___', '___HH___', '___hR___'], y=3)
    sl(b, 'f', 0, 7, 5, 9)
    sl(b, 'f', 5, 7, 8, 9)
    sl(b, 'f', 0, 9, 3, 12)
    sl(b, 'f', 3, 9, 8, 12)
    b.dots('f', 'D', (1, 10), (2, 11))
    b.rect('b', 0, 0, 8, 12, ('stone', 2))
    sl(b, 'b', 0, 0, 8, 2)
    sl(b, 'b', 3, 2, 5, 4)
    sl(b, 'b', 2, 4, 6, 6)
    sl(b, 'b', 1, 6, 7, 9)
    sl(b, 'b', 0, 9, 8, 12)
    b.map('b', ['_MMm____', '___Mm___'], y=2)
    for face in 'rl':
        sl(b, face, 0, 0, 4, 4)
        sl(b, face, 0, 4, 4, 8)
        sl(b, face, 0, 8, 4, 12)
    sl(b, 't', 0, 0, 8, 4)
    b.notch('f', 'b', [0, 2, 1, 0, 2, 0, 1, 2])
    b.notch('b', 'b', [1, 0, 2, 0, 1, 2, 0, 1])

    a = s.arm
    a.shade('stone', tone=2)
    for face in 'rflb':
        sl(a, face, 0, 0, 4, 6)
        a.clear(face, 0, 6, 4, 8)
        sl(a, face, 0, 8, 4, 10)
        sl(a, face, 0, 10, 4, 12)
        a.dots(face, 'D', (1, 11))
    a.map('r', ['MMm.', '.Mm.'])
    a.map('f', ['MMm.', '.Mm.'])
    a.map('b', ['.MMm'])
    sl(a, 't', 0, 0, 4, 4)
    a.map('t', ['MMm.', 'Mmm.'])

    w = s.waist
    w.shade('stone', tone=2, rows=(7, 12), faces='rflb')
    for face in 'fb':
        sl(w, face, 0, 7, 4, 9)
        sl(w, face, 4, 7, 8, 9)
        sl(w, face, 0, 9, 3, 12)
        sl(w, face, 3, 9, 8, 12)
    for face in 'rl':
        sl(w, face, 0, 7, 4, 9)
        sl(w, face, 0, 9, 4, 12)
    w.notch('f', 'b', [0, 2, 1, 0, 0, 2, 0, 1])
    w.notch('b', 'b', [1, 0, 2, 0, 1, 0, 2, 0])
    g = s.leg
    g.shade('stone', tone=2, rows=(0, 12), faces='rflb')
    for face in 'rflb':
        g.clear(face, 0, 0, 4, 3)
        sl(g, face, 0, 3, 4, 7)
        sl(g, face, 0, 7, 4, 10)
        sl(g, face, 0, 10, 4, 12)
    g.map('f', ['MMm.'], y=3)

    f = s.foot
    f.shade('stone', tone=2, rows=(6, 12), faces='rflbu')
    for face in 'rflb':
        sl(f, face, 0, 6, 4, 9)
        sl(f, face, 0, 9, 4, 12)
    f.notch('f', 'b', [0, 1, 0, 1])


@armor('cinderscale')
def cinderscale(s):
    """A dragon in charred scale. Every scale edge holds a coal seam, a horned brow rakes back from the helm, dorsal spines run down the back
    and the hem trails in a long pointed tail. The belly plates glow orange where the fire sits."""
    # S scale, H horn, B claw bone, Y y r R the coal glow (R is the dim seam)
    s.ramp('scale', ['8E3C2C', '542220', '2E1214', '180A0C'], 'SsdD')
    s.ramp('horn', ['9C7A70', '523B3E', '271A1F'], 'HhJ')
    s.ramp('coal', ['FFE066', 'FF9A1E', 'E04A10', '8A200A'], 'YyrR')
    s.ramp('bone', ['EAD8B8', 'B09A78'], 'Bb')
    scales = ['SSsRSSsR', 'SsdRSsdR', 'sddRsddR', 'RRRRRRRR', 'SsRSSsRS', 'sdRSsdRS', 'ddRsddRs', 'RRRRRRRR']

    h = s.head
    h.shade('scale')
    h.map('f', [
        'JHSSSSHJ',
        'HhSSsshH',
        'hJJJJJJh',
        'dDYyDYyd',
        'SsssssdD',
        'sSDsDSdd',
        'sBbBBbBd',
        'dsdddddD',
    ])
    h.map('r', ['JHSSSSsd', 'HhSSsssd', 'hJJJsssJ', 'sdsssdYy', 'ssssssdD', 'sSsssdDD', 'sdsssBBd', 'dddddddD'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['JJSSSSJJ', 'JSSHhSsJ', 'SSsHhsdd', 'SsSHhsdd', 'sSsHhsdd', 'ssdHhddd', 'sdsHhddd', 'dsdJJddD'])
    h.map('t', ['JHSSSSHJ', 'HhSHhsdH', 'SSSHhsss', 'sSsHhsds', 'sssHhsdd', 'sdsHhddd', 'dsdHhddJ', 'ddJJJJJJ'])
    t = s.hat
    t.map('f', ['H......H', 'HH....HH'])
    t.map('r', ['.Jh.....', '...hH...', '.....HH.'])
    t.copy('r', 'l', flip=True)

    b = s.body
    b.shade('scale')
    b.tile(scales)
    b.map('f', [
        'SSSSSSsd',
        '________',
        '________',
        '________',
        '_RRRRRR_',
        '_YYyyrr_',
        '_yyrrRR_',
        '_RRRRRR_',
        '_YYyyrr_',
        '_yyrrRR_',
        '_RRRRRR_',
        '________',
    ])
    b.map('b', ['___Hh___'] * 8 + ['___Jh___'] * 4)
    b.map('b', ['__HHhh__'], y=0)
    b.map('b', ['__HHhh__'], y=4)
    b.map('b', ['__HHhh__'], y=8)
    b.map('r', ['SSsR', 'SsdR', 'sddR', 'RRRR', 'SsRS', 'sdRS', 'ddRs', 'RRRR', 'SSsR', 'SsdR', 'sddR', 'RRRR'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSsd', 'SsssssdD', 'sdddddDD', 'DDDDDDDD'])
    b.notch('f', 'b', [0, 1, 2, 3, 3, 2, 1, 0])
    b.notch('b', 'b', [2, 3, 4, 4, 4, 4, 3, 2])

    a = s.arm
    a.shade('scale')
    a.tile(scales)
    for face in 'rflb':
        a.clear(face, 0, 6, 4, 9)
    a.map('f', ['SHHs', 'SSsd'])
    a.map('r', ['SHHs', 'SSsd', 'sdRd', 'RRRR', '.hH.'], y=0)
    a.map('b', ['SHHs', 'SSsd'])
    a.map('f', ['BbBb'], y=11)
    a.map('r', ['BbBb'], y=11)
    a.map('b', ['BbBb'], y=11)
    a.map('l', ['BbBb'], y=11)
    a.map('t', ['SHHs', 'SsRs', 'sdRd', 'RRRR'])

    w = s.waist
    w.shade('scale', rows=(7, 12), faces='rflb')
    w.tile(scales, y0=7, y1=12)
    w.map('f', ['RRYyyYRR'], y=7)
    w.map('b', ['RRRRRRRR'], y=7)
    w.notch('f', 'b', [2, 1, 3, 0, 0, 3, 1, 2])
    w.notch('b', 'b', [2, 1, 0, 0, 0, 0, 1, 2])
    w.notch('r', 'b', [2, 1, 0, 2])
    w.notch('l', 'b', [2, 0, 1, 2])
    g = s.leg
    g.shade('scale', rows=(3, 12), faces='rflbt')
    g.tile(scales, y0=3, y1=12)
    g.map('f', ['SHHs'], y=3)
    g.map('r', ['SHHs', 'hH..'], y=3)
    g.map('b', ['SSsd'], y=3)

    f = s.foot
    f.shade('scale', rows=(6, 12), faces='rflbu')
    f.tile(scales, y0=6, y1=11)
    f.map('f', ['BbBb'], y=11)
    f.map('r', ['..Bb'], y=11)
    f.map('b', ['dddD'], y=11)
    f.map('l', ['Bb..'], y=11)


@armor('stormwing')
def stormwing(s):
    """The pale dragon of the high weather: sleek, finned and half bare. Pale scale over slate, a crest swept back like a thunderhead,
    long feathered mantles on the shoulders, side fins at the flanks and a great amethyst crystal split by a bolt from shoulder to hip."""
    # W pale scale, S slate, A amethyst, Y the bolt and the lit slits
    s.ramp('pale', ['F4FCFF', 'C4E4F2', '88B6D2', '5586AA'], 'WwvV')
    s.ramp('slate', ['7288A8', '4C6384', '2F4062', '1A253F'], 'SsdD')
    s.ramp('gem', ['EBD6FF', 'B88AF0', '8350D0', '4E2890'], 'AaeE')
    s.dot('Y', 0xFFE850).dot('y', 0xFFA820)

    h = s.head
    h.shade('pale')
    h.map('f', [
        'WWWwwwvV',
        'WwwAavvV',
        'WwweEvvV',
        'sSSSSSSd',
        'dYYddYYd',
        'sdddddds',
        'WwwwwvvV',
        '.vwwwwv.',
    ])
    h.map('r', ['WWWwwwvV', 'WwwwwvvV', 'Wwwwwvvv', 'sSSSSSdd', 'ssssdYYd', 'sdddddds', 'Wwwwwvvv', '.vwwwvv.'])
    h.copy('r', 'l', flip=True)
    h.map('b', ['WWWwwwvV', 'WwwwwvvV', 'WwwAavvV', 'WwweEvvV', 'WwwwwvvV', 'WwwwvvvV', 'vwwwwvvV', '.vvvvvv.'])
    h.map('t', ['WWWwwwvV', 'WwwwwvvV', 'WwwAavvV', 'WwweEvvV', 'WwwwwvvV', 'Wwwwwvvv', 'wwwwwvvv', 'wwwvvvvV'])
    h.streak('pale', (0,), period=7, faces='rlb')
    t = s.hat
    t.map('r', ['vWWWwww.', '..WWwwv.', '....wvv.'])
    t.copy('r', 'l', flip=True)
    t.map('b', ['.WW..WW.', 'WWW..WWW', 'WwW..WwW'])

    b = s.body
    b.shade('pale')
    b.tile(['WwWwWwWw', 'wvwvwvwv'], y0=0, y1=9)
    b.map('f', [
        '________',
        '________',
        '___Aa___',
        '__AAae__',
        '_AAaaee_',
        '_AaaeeE_',
        '__aeeE__',
        '___eE___',
        'sSdddSsd',
        'WwwwwvvV',
        'WwwwwvvV',
        'WwwwwvvV',
    ])
    b.dots('f', 'Y', (1, 1), (2, 2), (3, 3), (3, 4), (4, 5), (4, 6), (5, 7), (6, 8))
    b.dots('f', 'y', (2, 1), (3, 2), (4, 3), (4, 4), (5, 5), (5, 6), (6, 7), (7, 8))
    b.map('b', ['________'] * 2 + ['___Aa___', '__AAae__', '_AAaaee_', '_AaaeeE_', '__aeeE__', '___eE___', 'sSdddSsd'])
    b.map('r', ['SSsd', 'SssD', 'sssD', '....', '....', '....', '....', '....', 'SSsd', 'WwwV', 'WwvV', 'wvvV'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSsd', 'SssssssD', 'sssddddD', 'ddddDDDD'])
    b.notch('f', 'b', [3, 1, 0, 2, 2, 0, 1, 3])
    b.notch('b', 'b', [0, 2, 3, 1, 1, 3, 2, 0])

    a = s.arm
    a.shade('pale')
    a.map('f', ['WWWw', 'WwwW', 'wWwv', 'wwvv', 'wvvV', 'ssdd', 'sddD', '....', '....', 'sSSd', 'ssYd', 'ddDD'])
    a.map('r', ['WWWw', 'WwwW', 'wWwv', 'wwvv', 'wvvV', 'ssdd', 'sddD', '....', '....', 'sSSd', 'ssYd', 'ddDD'])
    a.map('b', ['WWWw', 'WwwW', 'wWwv', 'wwvv', 'wvvV', 'ssdd', 'sddD', '....', '....', 'sSSd', 'ssdd', 'ddDD'])
    a.copy('r', 'l', flip=True)
    a.map('t', ['WWWW', 'WwwW', 'wwvv', 'wvvV'])
    a.notch('f', 'b', [0, 0, 0, 0])
    a.outline('pale', faces='rflb', borders='b', rows=(0, 5))

    w = s.waist
    w.shade('slate', rows=(7, 12), faces='rflb')
    w.map('f', ['sSSSSSSd', 'WWwwwwvv', 'WwwwwvvV', 'wwwwvvvV', 'wvvvvvVV'], y=7)
    w.map('b', ['sSSSSSSd', 'WWwwwwvv', 'WwwwwvvV', 'wwwwvvvV', 'wvvvvvVV'], y=7)
    w.notch('f', 'b', [4, 2, 0, 0, 0, 0, 2, 4])
    w.notch('b', 'b', [4, 3, 1, 0, 0, 1, 3, 4])
    w.notch('r', 'b', [0, 2, 3, 4])
    w.notch('l', 'b', [4, 3, 2, 0])
    g = s.leg
    _b_limb(g, ['....'] * 4 + ['sSSd', 'ssdd', 'sdYd', 'sddD', 'sSSd', 'ssdd', 'sddD', 'dDDD'],
          r=['....'] * 4 + ['sSSd', 'ssdd', 'sdYd', 'WwdD', 'sSSd', 'ssdd', 'sddD', 'dDDD'],
          b=['....'] * 4 + ['sSSd', 'ssdd', 'ssdd', 'sddD', 'sSSd', 'ssdd', 'sddD', 'dDDD'])

    f = s.foot
    f.shade('slate', rows=(6, 12), faces='rflbu')
    f.map('f', ['WWww', 'sSSd', 'ssdd', 'sddD', 'dddD', 'DDDD'], y=6)
    f.map('r', ['WWww', 'sSSd', 'ssdd', 'sddD', 'dddD', 'DDDD'], y=6)
    f.map('b', ['WWww', 'sSSd', 'ssdd', 'sddD', 'dddD', 'DDDD'], y=6)
    f.copy('r', 'l', flip=True)


@armor('hermes_shoes')
def hermes_shoes(s):
    """White boots with a gold cuff and a flat gold sole, and a wing at each ankle: a gold root plate and four long feathers fanned back
    and up, so the wings break the line of the calf above the boot."""
    # W white, G gold, F feather, Y sky shadow
    s.ramp('white', ['FFFFF4', 'F0E8D2', 'C8BEA6', '8C826C'], 'WwcC')
    s.ramp('gold', ['FFF0A0', 'F2C23A', 'C18A1E', '7A4C12'], 'GgdD')
    s.ramp('wing', ['FFFFFF', 'D4EAF6', '98BEDA'], 'FfY')

    f = s.foot
    f.shade('white', rows=(6, 12), faces='rflbu')
    f.map('f', ['GGGg', 'WWwc', 'WwcC', 'GGgc', 'wwcC', 'GGgd'], y=6)
    f.map('r', ['GGGg', 'DGGw', 'DGgd', 'wDgd', 'wwDd', 'GGgd'], y=6)
    f.map('b', ['GGGg', 'DGGw', 'DGgd', 'wDgd', 'wwDd', 'GGgd'], y=6)
    f.copy('r', 'l', flip=True)
    f.shade('gold', faces='u')
