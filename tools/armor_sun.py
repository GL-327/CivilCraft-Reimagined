"""The sun kit: worn texture for the Gnomon set.
"""

from armor import *  # noqa: F403


@armor('gnomon')
def gnomon(s):
    """Brass plate over dark leather with a smoked visor. A helm with a dark slit, a cuirass with a raised sun disc, pauldrons,
    a kilt of brass tassets and open sandals. The disc is the only thing that shines."""
    # O brass plate, G gold, L dark leather
    s.ramp('canvas', ['F2D27A', 'C89A3C', '8A6420', '4A3410'], 'OoqQ')
    s.ramp('brass', ['FFF0A8', 'F2C848', 'B8860B'], 'GgH')
    s.ramp('leather', ['4A4048', '2A2430', '14101A'], 'LlK')

    # Visor: a smoked slit under a gold brow.
    h = s.head
    h.shade('canvas')
    h.map('f', [
        'OOOOOOOO',
        'OooGGooQ',
        'GGGGGGGG',
        'LLLLLLLL',
        'LKKLLKKL',
        '........',
        '........',
        '........',
    ])
    h.map('r', [
        'OOOOoooo',
        'OooooooQ',
        'GGGGGGGG',
        'qq......',
        'qq......',
        'Q.......',
        '........',
        '........',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'OOOOOOOO',
        'OooooooQ',
        'GGGGGGGG',
        'qqqqqqqq',
        'qqqqqqqq',
        'QqqqqqqQ',
        '........',
        '........',
    ])
    h.map('t', ['GGGGGGGG', 'OOOOOOOO', 'OooooooQ', 'qqqqqqqq', 'qqqqqqqq', 'qqqqqqqq', 'qqqqqqqq', 'QQQQQQQQ'])
    h.outline('canvas', faces='rflb', borders='b')

    # Cuirass: a gold collar, a raised disc on the chest, a belt, a hem cut in tabs.
    b = s.body
    b.shade('canvas')
    b.map('f', [
        'GGoOOoGG',
        'GgoGGogG',
        'GgoOOogG',
        'qqGGGGqq',
        'qoGggGoq',
        'qoGggGoq',
        'qqGGGGqq',
        'LLLLLLLL',
        'LGGLLGGL',
        'qqqqqqqq',
        'qQqQqQqQ',
        'QQQQQQQQ',
    ])
    b.map('b', [
        'GGoOOoGG',
        'GgooooGg',
        'ggooooGg',
        'qqGGGGqq',
        'qqGggGqq',
        'qqGGGGqq',
        'qqooooqq',
        'LLLLLLLL',
        'LLLLLLLL',
        'qqqqqqqq',
        'qQqQqQqQ',
        'QQQQQQQQ',
    ])
    b.map('r', ['GGgg', 'Ooqq', 'Ooqq', 'ooqq', 'oqqq', 'qqqq', 'LLLL', 'LGGL', 'qqqq', 'qqQq', 'qQQq', 'QQQQ'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['GGGGGGGG', 'OOOOOOOO', 'OooooooQ', 'qqqqqqqq'])
    b.notch('f', 'b', [0, 1, 0, 1, 1, 0, 1, 0])
    b.notch('b', 'b', [1, 0, 1, 0, 0, 1, 0, 1])
    b.outline('canvas', faces='rflb', borders='b')

    # Pauldron sleeves: a gold cuff at the elbow and a bare forearm.
    a = s.arm
    a.shade('canvas', rows=(0, 9))
    sleeve = ['GGgg', 'Ooqq', 'Ooqq', 'ooqq', 'oqqq', 'qqqq', 'qqqq', 'qqQq', 'GGGG', '....', '....', '....']
    a.map('r', sleeve)
    a.map('f', sleeve)
    a.map('b', sleeve)
    a.map('l', ['gggg', 'oqqq', 'oqqq', 'qqqq', 'qqqq', 'qqQq', 'qqQq', 'qQQQ', 'gggg', '....', '....', '....'])
    a.map('t', ['GGGG', 'OOOO', 'Ooqq', 'qqqq'])

    # Belt and tassets over the hips.
    w = s.waist
    w.shade('canvas', rows=(7, 12), faces='rflb')
    w.map('f', ['LLLLLLLL', 'LGGLLGGL', 'ooqqqqoo', 'qqqqqqqq', 'qqQqqQqq'], y=7)
    w.map('b', ['LLLLLLLL', 'LLLLLLLL', 'ooqqqqoo', 'qqqqqqqq', 'qqQqqQqq'], y=7)
    w.map('r', ['LLLL', 'LGGL', 'qqqq', 'qqqq', 'qQqQ'], y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 0, 0, 0, 1, 0])

    # Greaves with a gold band at the knee over dark leather.
    g = s.leg
    g.shade('canvas')
    front = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'GGGG', 'GggG', 'oqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    back = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'oqqq', 'qqqq', 'qqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    g.map('f', front)
    g.map('r', front)
    g.map('b', back)
    g.map('l', back)

    # Sandals: a gold cuff, dark straps, a dark sole.
    f = s.foot
    f.map('f', ['GGGG', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('r', ['GGgg', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('l', ['gggg', 'lLLl', 'llll', 'llll', 'lllK', 'KKKK'], y=6)
    f.map('b', ['GGGG', 'LlLL', 'LllL', 'llll', 'llll', 'KKKK'], y=6)
    f.shade('leather', faces='u')
