"""Deep gathering: the two worn sets. Seamwarden is the survey rig of a miner who listens to the rock, Lampwright is the coat of a
farmer who carries the sun."""

from armor import *  # noqa: F403


def recut(s, shape):
    """Clears whatever was painted outside the wing shape, on both faces."""
    for y, row in enumerate(WING_SHAPES[shape]):
        for x, ch in enumerate(row):
            if ch != '#':
                s.wing.put('b', x, y, None)
                s.wing.put('f', 9 - x, y, None)


@armor('seamwarden')
def seamwarden(s):
    """Blued steel plate in the stack of a rock face. A brass band and three lamps at the brow, a seismograph trace that jumps across the
    chest in green light, and a tabard cut in layers of earth with every hem a step. The survey cape ends in the same steps."""
    # P plate, B brass, E strata, C canvas, A lamp, G trace (lightest tone first in every ramp)
    s.ramp('plate', ['A4C0F0', '5E88C8', '38598E', '1C2C50'], 'PpqQ')
    s.ramp('brass', ['FFE292', 'D8A844', '9C6C26', '5C3A14'], 'BbrR')
    s.ramp('strata', ['DDB680', 'B0844E', '7C5630', '4A321C'], 'EenN')
    s.ramp('canvas', ['B4B084', '82805A', '525038'], 'CcT')
    s.dot('A', 0xFFB52E).dot('a', 0xFFE8A0).dot('G', 0x7FFFD0).dot('g', 0x2A9A78)

    # Helm: blued steel, a brass band with three lamps, a dark brow with two green eyes, listening cheek plates and an open mouth.
    h = s.head
    h.shade('plate')
    h.streak('plate', (0,), period=7)
    h.map('f', [
        'PPPPPPpq',
        'PpppppqQ',
        'BAaBBaAB',
        'pQQQQQQq',
        'pQGGQGGq',
        'Ppq..qpQ',
        'pq....qQ',
        'qQ....QQ',
    ])
    h.map('r', [
        'PPPPPPpp',
        'PpppppqQ',
        'BBBBBBBA',
        'pQQQQQQQ',
        'pqqqqqGG',
        'pqQqQqqQ',
        'pqqqqqQQ',
        'qQQQQQ..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'PPPPPPpq',
        'PpppppqQ',
        'BBBBBBBr',
        'pqqqqqqQ',
        'pqqqqqqQ',
        'Ppqqqqpq',
        'pqqQQqqQ',
        'qQQQQQQQ',
    ])
    h.map('t', [
        'PPPPPPPq',
        'PppBBppq',
        'PpBAaBpq',
        'PpBaABpq',
        'PppBBppq',
        'ppppppqQ',
        'ppqqqqQQ',
        'qqQQQQQQ',
    ])
    h.outline('plate', faces='rflb', borders='', rows=(5, 8))

    # Cuirass: a brass collar, a dark panel with a seismograph trace in green light, a brass belt, a tabard of earth layers with stepped hems.
    b = s.body
    b.shade('plate')
    b.streak('plate', (0,), period=7)
    b.map('f', [
        'PPPBBPPq',
        'BBBbbBBB',
        'QQGQQQQQ',
        'QQGQQQGQ',
        'GGGGgGGG',
        'QQQQQGQQ',
        'QQQQQGQQ',
        'BBBbbBBB',
        'EEEEEEEe',
        'eeeeeeen',
        'nnnnnnNN',
        'NNNNNNNN',
    ])
    b.map('b', [
        'PPPPPPPq',
        'PpppppqQ',
        'PpqQQqqQ',
        'PqQ..QqQ',
        'PqQ..QqQ',
        'PpqQQqqQ',
        'pqqqqqQQ',
        'BBBbbBBB',
        'EEEEEEEe',
        'eeeeeeen',
        'nnnnnnNN',
        'NNNNNNNN',
    ])
    b.notch('f', 'b', [3, 3, 2, 1, 1, 2, 3, 3])
    b.notch('b', 'b', [3, 3, 2, 1, 1, 2, 3, 3])
    b.map('r', ['PPPp', 'BBbb', 'QQGQ', 'QQGQ', 'GGGG', 'QQQQ', 'QQQQ', 'BBbb', 'EEEe', 'eeen', 'nnNN', 'NNNN'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['PPPPPPPP', 'PpppppqQ', 'BBBBBBBB', 'qqqqqQQQ'])
    b.outline('strata', faces='fb', borders='b', rows=(8, 12))

    # Arm: a stacked pauldron with brass lips, a bare upper arm, a long canvas bracer with a strata cuff.
    a = s.arm
    a.map('r', ['PPPP', 'Bbbb', 'Pppq', 'Bbbr', 'pqqQ', '....', '....', '....', 'CCCc', 'EEEe', 'eeen', 'NNNN'])
    a.map('f', ['PPPP', 'Bbbb', 'Pppq', 'Bbbr', 'pqqQ', '....', '....', '....', 'CCCc', 'EEEe', 'eeen', 'NNNN'])
    a.map('l', ['pppq', 'brrr', 'ppqq', 'brrr', 'qqQQ', '....', '....', '....', 'cccT', 'eeen', 'nnNN', 'NNNN'])
    a.map('b', ['PPPP', 'Bbbb', 'Pppq', 'Bbbr', 'pqqQ', '....', '....', '....', 'CCCc', 'EEEe', 'eeen', 'NNNN'])
    a.map('t', ['PPPP', 'BbbB', 'Pppq', 'pqqQ'])
    a.outline('plate', faces='rflb', borders='', rows=(0, 5))

    # Leggings: a brass belt, strata thighs in three steps, brass knee caps, blued shins.
    w = s.waist
    w.shade('plate', rows=(7, 12), faces='rflb')
    w.map('f', ['BBBbbBBB', 'EEEEEEEe', 'eeeeeeen', 'nnnnnnNN', 'NNNNNNNN'], y=7)
    w.map('b', ['BBBbbBBB', 'EEEEEEEe', 'eeeeeeen', 'nnnnnnNN', 'NNNNNNNN'], y=7)
    w.map('r', ['BBbb', 'EEEe', 'eeen', 'nnNN', 'NNNN'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 2, 0, 0, 2, 1, 0])
    w.notch('b', 'b', [1, 0, 2, 0, 0, 2, 0, 1])
    g = s.leg
    g.map('f', ['EEEe', 'eeen', 'nnNN', 'NNNN', 'BBBb', 'BAAb', 'rrrR', 'PPPp', 'Pppq', 'pqqQ', 'qQQQ', 'BBbr'])
    g.map('r', ['EEee', 'eeen', 'nnNN', 'NNNN', 'BBBb', 'BAAb', 'rrrR', 'PPPp', 'Pppq', 'pqqQ', 'qQQQ', 'BBbr'])
    g.map('l', ['eeen', 'eenN', 'nNNN', 'NNNN', 'bbbr', 'baar', 'rrRR', 'pppq', 'ppqq', 'qqQQ', 'QQQQ', 'brrR'])
    g.map('b', ['EEEe', 'eeen', 'nnNN', 'NNNN', 'BBBb', 'BbbB', 'rrrR', 'PPPp', 'Pppq', 'pqqQ', 'qQQQ', 'BBbr'])
    g.map('t', ['EEEE', 'EeeE', 'nnnn', 'NNNN'])

    # Boots: blued plate with a brass toe.
    f = s.foot
    f.map('f', ['BBBb', 'PPPp', 'Pppq', 'BBBb', 'qqQQ', 'QQQQ'], y=6)
    f.map('r', ['BBBb', 'PPPp', 'Pppq', 'BBBb', 'qqQQ', 'QQQQ'], y=6)
    f.map('l', ['bbbr', 'pppq', 'ppqq', 'brrr', 'QQQQ', 'QQQQ'], y=6)
    f.map('b', ['BBBb', 'PPPp', 'Pppq', 'pqqQ', 'qQQQ', 'QQQQ'], y=6)
    f.shade('plate', faces='u')

    # Survey cape: canvas in horizontal strata, a green trace across it, a brass collar line and a hem in steps.
    wings(s, 'canvas', 'cape', 'strata', 'brass')
    c = s.wing
    c.map('b', ['BBBBBBBBBB', 'bbbbbbbbbb'], y=0)
    for y in (6, 11, 15):
        c.hline('b', y, 0, 10, ('canvas', 2))
        c.hline('b', y + 1, 0, 10, ('canvas', 0))
    c.line('b', 0, 9, 2, 9, 'G')
    c.line('b', 2, 9, 3, 7, 'G')
    c.line('b', 3, 7, 4, 11, 'G')
    c.line('b', 4, 11, 6, 9, 'G')
    c.line('b', 6, 9, 8, 9, 'G')
    c.hline('f', 4, 0, 10, ('strata', 2))
    c.hline('f', 9, 0, 10, ('strata', 2))
    c.hline('f', 14, 0, 10, ('strata', 2))
    c.notch('b', 'b', [6, 6, 4, 4, 2, 2, 0, 0, 0, 0])
    c.notch('f', 'b', [0, 0, 0, 0, 2, 2, 4, 4, 6, 6])
    c.outline('canvas', faces='b', borders='b')
    c.outline('strata', faces='f', borders='b')


@armor('lampwright')
def lampwright(s):
    """A straw hat over a long leather duster the colour of a ripe field, sleeves rolled to the elbow, a grow lamp on the breast that burns
    magenta with petals of light spread out from it, a bandolier of seed pockets, mud on the boots and petal shaped vanes on the back."""
    # L leather, S straw, P petal, F leaf, D soil, B lamp brass, I lining, X lamp glow (lightest tone first in every ramp)
    s.ramp('leather', ['EAB874', 'C08E50', '8E6434', '55391C'], 'LlmM')
    s.ramp('straw', ['FFF0A8', 'E8C862', 'B8943E', '7A5C20'], 'SsTt')
    s.ramp('petal', ['FFC4EE', 'F462C4', 'B8308E', '6E1C58'], 'PpqQ')
    s.ramp('leaf', ['A4E878', '519C3A', '2C5A28'], 'FfN')
    s.ramp('soil', ['80593A', '4E3524', '2A1C12'], 'DdZ')
    s.ramp('lamp', ['F8DC7C', 'C8A24A', '8A6828'], 'BbR')
    s.ramp('lining', ['FFEAF8', 'F8CCEA', 'DA9CC4'], 'IiJ')
    s.dot('X', 0xFF5AD8).dot('x', 0xFFF0FA)

    # Helm: a straw hat with a woven crown, a soil coloured band with a pink flower in it and a wide brim; the face stays open under it.
    h = s.head
    h.map('f', [
        'SSSsSSst',
        'SsSsSsSt',
        'ddddpxdd',
        'SSSSSSSs',
        '........',
        '........',
        '........',
        'lLlLlLlM',
    ])
    h.map('r', [
        'SSSsSSst',
        'SsSsSsSt',
        'dddddddd',
        'SSSSSSSs',
        '........',
        '........',
        '........',
        'lLlLlLlM',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSSsSSst',
        'SsSsSsSt',
        'dddddddd',
        'SSSSSSSs',
        '.TTTTTT.',
        '........',
        '........',
        'lLlLlLlM',
    ])
    h.map('t', [
        'SSSSSSSs',
        'SssssssT',
        'SsTTTTsT',
        'SsTSSTsT',
        'SsTSSTsT',
        'SsTTTTsT',
        'SssssssT',
        'sTTTTTTt',
    ])

    # Duster: a leather coat the colour of a ripe field, a grow lamp on the breast with petals of light, a bandolier of seed pockets, a ragged hem.
    b = s.body
    b.shade('leather')
    b.map('f', [
        'LlLlLlLl',
        'LlmmmmlM',
        'LlmmmmlM',
        'LlmmmmlM',
        'LlmmmmlM',
        'LlmmmmlM',
        'LlmmmmlM',
        'MMMMMMMM',
        'LlLlLlLl',
        'LlmmmmlM',
        'lmmmmmmM',
        'mmMMMMMM',
    ])
    b.map('f', ['d', '_d', '__d', '___d', '____d', '_____d', '______d'], x=0, y=1)
    b.map('f', [
        '___pp___',
        '_p_PP_p_',
        'pPPxXPPp',
        'pPXXqPPp',
        '_p_PP_p_',
        '___pp___',
    ], y=1)
    b.map('f', ['BbBb'], x=2, y=7)
    b.map('b', [
        'LlLlLlLl',
        'LlmmMmlM',
        'LlmmMmlM',
        'LlmmMmlM',
        'LlmmMmlM',
        'LlmmMmlM',
        'LlmmMmlM',
        'MMMMMMMM',
        'LlLlLlLl',
        'LlmmMmlM',
        'lmmmMmmM',
        'mmMMMMMM',
    ])
    b.map('b', ['_fF_', '_FfN'], x=4, y=3)
    b.notch('f', 'b', [0, 1, 0, 2, 0, 1, 2, 0])
    b.notch('b', 'b', [1, 0, 2, 0, 1, 0, 2, 1])
    b.map('r', ['LlLl', 'Lmmm', 'Lmmm', 'Lmmm', 'Lmmm', 'Lmmm', 'Lmmm', 'MMMM', 'LlLl', 'Lmmm', 'lmmM', 'mMMM'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['LLLLLLLL', 'LlllllmM', 'LlmmmmlM', 'mmmmMMMM'])

    # Arm: a leather sleeve rolled to the elbow, a bare forearm and a soil dark glove.
    a = s.arm
    a.map('r', ['LLLl', 'Llmm', 'Llmm', 'lmmM', 'LlLl', 'SsSs', '....', '....', '....', '....', 'DDdd', 'dZZd'])
    a.map('f', ['LLLl', 'Llmm', 'Llmm', 'lmmM', 'LlLl', 'SsSs', '....', '....', '....', '....', 'DDdd', 'dZZd'])
    a.map('l', ['llml', 'lmmM', 'lmmM', 'mmMM', 'lLlL', 'sTsT', '....', '....', '....', '....', 'dddZ', 'ZZZZ'])
    a.map('b', ['LLLl', 'Llmm', 'Llmm', 'lmmM', 'LlLl', 'SsSs', '....', '....', '....', '....', 'DDdd', 'dZZd'])
    a.map('t', ['LLLL', 'Llll', 'lmmm', 'mmMM'])

    # Leggings: the duster skirt parted down the middle over soil trousers, a belt with a brass buckle.
    w = s.waist
    w.shade('soil', rows=(7, 12), faces='rflb')
    w.map('f', ['MMBbbBMM', 'LlLl..lL', 'LlmM..Mm', 'lmmM..MM', 'mmMM..MM'], y=7)
    w.map('b', ['MMMMMMMM', 'LlLlLllL', 'LlmmMmMm', 'lmmmMmMM', 'mmMMMMMM'], y=7)
    w.map('r', ['MMBb', 'LlLl', 'LlmM', 'lmmM', 'mmMM'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.map('f', ['DDdd', 'Dddd', 'dddZ', 'ddZZ', 'dZZZ', 'ZZZZ', 'LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'DdDd', 'ZZZZ'])
    g.map('r', ['DDdd', 'Dddd', 'dddZ', 'ddZZ', 'dZZZ', 'ZZZZ', 'LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'DdDd', 'ZZZZ'])
    g.map('l', ['dddd', 'dddZ', 'ddZZ', 'dZZZ', 'ZZZZ', 'ZZZZ', 'lllm', 'dZdZ', 'ZddZ', 'ZZZd', 'ZdZZ', 'ZZZZ'])
    g.map('b', ['DDdd', 'Dddd', 'dddZ', 'ddZZ', 'dZZZ', 'ZZZZ', 'LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'DdDd', 'ZZZZ'])
    g.map('t', ['DDDD', 'Dddd', 'dddZ', 'ZZZZ'])

    # Boots: mud to the shin, a leather cuff, a tuft of green at the toe.
    f = s.foot
    f.map('f', ['LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'FfFf', 'ZZZZ'], y=6)
    f.map('r', ['LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'FfFf', 'ZZZZ'], y=6)
    f.map('l', ['lllm', 'dDdZ', 'ddZZ', 'ZZZd', 'ZZZZ', 'ZZZZ'], y=6)
    f.map('b', ['LLLl', 'DdDd', 'dDDd', 'ZDdZ', 'dZZd', 'ZZZZ'], y=6)
    f.shade('soil', faces='u')

    # Petal vanes: a fan of veins from the hinge, deep rose at the root and bright at the tips, lined in pale pink.
    wings(s, 'petal', 'bat', 'lining', 'lamp')
    v = s.wing
    for (x1, y1) in ((9, 2), (9, 6), (8, 10), (6, 14), (3, 18)):
        v.line('b', 0, 1, x1, y1, 'Q')
        v.line('b', 0, 0, x1, y1 - 1, 'P')
    v.map('b', ['BBR'], x=0, y=0)
    for (x1, y1) in ((9, 3), (9, 8), (7, 12), (4, 17)):
        v.line('f', 9, 1, 9 - x1, y1, 'J')
    recut(s, 'bat')
    v.outline('petal', faces='b', borders='b')
    v.outline('lining', faces='f', borders='b')
