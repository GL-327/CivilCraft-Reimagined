"""The survey kit: worn texture for the Chainman set.
"""

from armor import *  # noqa: F403


@armor('chainman')
def chainman(s):
    """Survey orange canvas with brass trim and dark leather straps. An open faced cap with a brass band, a vest with a brass collar
    and two rows of buttons, a belt with a plain buckle, breeches banded at the knee and leather gaiters. Nothing glows: it is workwear."""
    # O canvas, G brass, L leather
    s.ramp('canvas', ['F2A04A', 'E0701C', 'A8480F', '5E2A0A'], 'OoqQ')
    s.ramp('brass', ['F2D27A', 'C89A3C', '8A6420'], 'GgH')
    s.ramp('leather', ['6A4A30', '3E2A1A', '24160C'], 'LlK')

    # Cap: a brass band over an open face, a flap at the back of the neck.
    h = s.head
    h.shade('canvas')
    h.map('f', [
        'OOOOOOOO',
        'OooGGooQ',
        'GGGGGGGG',
        '........',
        '........',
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

    # Vest: a brass collar, two rows of buttons, a belt with a buckle, a hem cut in tabs.
    b = s.body
    b.shade('canvas')
    b.map('f', [
        'GGoOOoGG',
        'GgoGGogG',
        'GgoOOogG',
        'qqoGGoqq',
        'qqoOOoqq',
        'qqoGGoqq',
        'qqoOOoqq',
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

    # Rolled sleeves: a brass cuff at the elbow and a bare forearm.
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

    # Breeches with a brass band at the knee over leather gaiters.
    g = s.leg
    g.shade('canvas')
    front = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'GGGG', 'GggG', 'oqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    back = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'oqqq', 'qqqq', 'qqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    g.map('f', front)
    g.map('r', front)
    g.map('b', back)
    g.map('l', back)

    # Boots: a brass cuff, leather uppers, a dark sole.
    f = s.foot
    f.map('f', ['GGGG', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('r', ['GGgg', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('l', ['gggg', 'lLLl', 'llll', 'llll', 'lllK', 'KKKK'], y=6)
    f.map('b', ['GGGG', 'LlLL', 'LllL', 'llll', 'llll', 'KKKK'], y=6)
    f.shade('leather', faces='u')
