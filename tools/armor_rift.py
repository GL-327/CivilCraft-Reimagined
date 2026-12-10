"""Rift gear: a sealed suit from further down.
"""

from armor import *  # noqa: F403


@armor('farwalker')
def farwalker(s):
    """A pressure suit built in rings, so every limb bulges between its seams. The seams are on the outside, a bubble visor holds a purple
    reflection, a bandolier of sample vials crosses the chest and the rift core glows on the back."""
    # C suit, P seal, G glass, U rift glow, 1 to 5 the vials
    s.ramp('suit', ['F8F2DE', 'DAD1B5', 'AAA085', '6D6655'], 'CcmM')
    s.ramp('seal', ['9D9AB0', '6A6684', '444159', '262237'], 'PpqQ')
    s.ramp('glass', ['6B49AD', '34235F', '170F2E'], 'GgH')
    s.ramp('rift', ['F8DCFF', 'C86BFF', '8B2BD8'], 'Uuv')
    for ch, colour in zip('12345', (0xBFEFFF, 0x6BE06B, 0xF5D56A, 0xFF8A3D, 0xB04ACF)):
        s.dot(ch, colour)

    # Helm: a dome, a bubble visor with a curved purple reflection, a collar ring and a core vent on each side.
    h = s.head
    h.shade('suit')
    h.map('f', [
        'cCCCCCCc',
        'qPPPPPPq',
        'PGGUGGgP',
        'PGUGGgGP',
        'PGGGGgGP',
        'PGgGGGuP',
        'qPPPPPPq',
        'mMmMMmMm',
    ])
    h.map('r', [
        'cCCCCCCC',
        'cCCPPPPP',
        'CCPGGGGG',
        'CcPpUGgg',
        'CcPpPGgG',
        'CcPpPGGg',
        'cCqPPPPP',
        'mMmMMmMm',
    ])
    h.map('l', [
        'CCCCCCCc',
        'PPPPPCCc',
        'GGGGGPCC',
        'ggGUpPcC',
        'GgGPpPcC',
        'gGGPpPcC',
        'PPPPPqCc',
        'mMmMMmMm',
    ])
    h.dots('r', 'U', (2, 4)).dots('l', 'U', (5, 4))
    h.map('b', [
        'cCCCCCCc',
        'CCCPPCCC',
        'cCPqqPCc',
        'cCPuvPCc',
        'cCPqqPCc',
        'cCmPPmCc',
        'cmmMMmmc',
        'mMmMMmMm',
    ])
    h.map('t', [
        'cCCCCCCc',
        'CCCCCCCC',
        'CCCcPcCC',
        'CCcPpPcC',
        'CCcPpPcC',
        'CCCcPcCC',
        'CcCCCCcC',
        'mcccccCm',
    ])

    # Torso: puffed rings between seams, a control panel, a bandolier of five sample vials, a belt of seals.
    b = s.body
    b.shade('suit')
    b.bands('suit', (2, 9), step=3, offsets=(-1, 0, 0))
    for face in 'rlb':
        b.hline(face, 5, 0, b.size(face)[0], ('seal', 1)).hline(face, 8, 0, b.size(face)[0], ('seal', 1))
    b.map('f', ['qPPPPPPq'], y=0)
    for n, (x, y) in enumerate([(7, 2), (6, 3), (5, 4), (4, 5), (3, 6)]):
        b.dots('f', '12345'[n], (x, y)).dots('f', ('seal', 3), (x, y + 1))
    b.map('f', ['PPPPPPPP', 'pqpqpqpq', 'QQQQQQQQ'], y=9)
    b.map('b', [
        'qPPPPPPq',
        '_PqqqqP_',
        '_qvuuvq_',
        '_quUUuq_',
        '_quUUuq_',
        '_qvuuvq_',
        '_PqqqqP_',
    ], y=0)
    b.map('b', ['PPPPPPPP', 'pqpqpqpq', 'QQQQQQQQ'], y=9)
    b.map('r', ['qPPq', 'CCCC', 'cccc', 'mmmm', 'CCCC', 'cccc', 'mmmm', 'CCCC', 'cccc', 'PPPP', 'pqpq', 'QQQQ'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['PPPPPPPP', 'PppppppP', 'PppppppP', 'qqqqqqqq'])

    # Arms in rings: a seal at the shoulder, two bulges, a cuff and a glove.
    a = s.arm
    a.shade('suit')
    for face in 'rflb':
        a.map(face, ['PPPP', 'pppp', 'CCCC', 'cccc', 'cccc', 'pqpq', 'CCCC', 'cccc', 'cccc', 'PPPP', 'pqpq', 'QQQQ'])
    a.map('l', ['pppp', 'qqqq', 'cccc', 'mmmm', 'MMMM', 'cccc', 'mmmm', 'MMMM', 'pppp', 'qqqq', 'QQQQ', 'QQQQ'])
    a.dots('r', 'U', (1, 10)).dots('f', 'U', (2, 10))
    a.map('t', ['PPPP', 'PppP', 'PppP', 'qqqq'])

    # Leggings: belted hips, ringed thighs, a seal at each knee, boots with a glowing sole line.
    w = s.waist
    w.shade('suit', rows=(7, 12), faces='rflb')
    w.map('f', ['PPPPPPPP', 'pqpUUpqp', 'CCCCCCCC', 'cccccccc', 'mmmmmmmm'], y=7)
    w.map('b', ['PPPPPPPP', 'pqpqqpqp', 'CCCCCCCC', 'cccccccc', 'mmmmmmmm'], y=7)
    w.map('r', ['PPPP', 'pqpq', 'CCCC', 'cccc', 'mmmm'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    g.shade('suit')
    for face in 'rflb':
        g.map(face, ['CCCC', 'cccc', 'cccc', 'pqpq', 'PPPP', 'pqqp', 'PPPP', 'pqpq', 'CCCC', 'cccc', 'cccc', 'pqpq'])
    g.map('l', ['cccc', 'mmmm', 'MMMM', 'cccc', 'pppp', 'qqqq', 'pppp', 'mmmm', 'MMMM', 'cccc', 'mmmm', 'MMMM'])
    f = s.foot
    f.shade('seal', rows=(6, 12), faces='rflbu')
    f.map('f', ['PPPP', 'PppP', 'pqqp', 'qqqq', 'uUUu', 'QQQQ'], y=6)
    f.map('r', ['PPPP', 'PppP', 'pqqp', 'qqqq', 'uUUu', 'QQQQ'], y=6)
    f.map('l', ['pppp', 'pqqp', 'qqqq', 'QQQQ', 'vuuv', 'QQQQ'], y=6)
    f.map('b', ['PPPP', 'PppP', 'pqqp', 'qqqq', 'uUUu', 'QQQQ'], y=6)
