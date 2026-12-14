"""The tide kit: worn texture for the Slackwater set.
"""

from armor import *  # noqa: F403


@armor('slackwater')
def slackwater(s):
    """Oilskin yellow over dark blue. A sou'wester with a wide brim that droops over the brow and down the neck, a plain oilskin coat with a blue yoke and a rope belt, waders
    banded at the knee and tall sea boots. Nothing glows: it is wet weather gear."""
    # O oilskin, G blue trim, L dark blue boot
    s.ramp('canvas', ['F8DE5A', 'E8B820', 'B08410', '5E4408'], 'OoqQ')
    s.ramp('brass', ['4E78AE', '2E5088', '1A3058'], 'GgH')
    s.ramp('leather', ['2C466E', '1C2E4E', '0E1A30'], 'LlK')

    # Sou'wester: a blue band and a brim that drops at the back of the neck.
    h = s.head
    h.shade('canvas')
    h.map('f', [
        'OOOOOOOO',
        'OooooooQ',
        'GGGGGGGG',
        'qqqqqqqq',
        'QQQQQQQQ',
        '........',
        '........',
        '........',
    ])
    h.map('r', [
        'OOOOoooo',
        'OooooooQ',
        'GGGGGGGG',
        'qqqqqqqq',
        'qqqqQ...',
        'qqq.....',
        'Qqq.....',
        'QQ......',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'OOOOOOOO',
        'OooooooQ',
        'GGGGGGGG',
        'qqqqqqqq',
        'qqqqqqqq',
        'qqqqqqqq',
        'QqqqqqqQ',
        'QQQQQQQQ',
    ])
    h.map('t', ['GGGGGGGG', 'OOOOOOOO', 'OooooooQ', 'qqqqqqqq', 'qqqqqqqq', 'qqqqqqqq', 'qqqqqqqq', 'QQQQQQQQ'])
    h.outline('canvas', faces='rflb', borders='b')

    # Coat: a blue yoke, a plain front with one fold, a rope belt, a hem cut in tabs.
    b = s.body
    b.shade('canvas')
    b.map('f', [
        'GGoOOoGG',
        'GgoGGogG',
        'GgoOOogG',
        'qqooooqq',
        'qqoOOoqq',
        'qqooooqq',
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

    # Rolled sleeves: a blue cuff at the elbow and a bare forearm.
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

    # Waders with a blue band at the knee.
    g = s.leg
    g.shade('canvas')
    front = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'GGGG', 'GggG', 'oqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    back = ['OooO', 'Ooqq', 'Ooqq', 'ooqq', 'oqqq', 'qqqq', 'qqqq', 'qqqq', 'LLLL', 'LlLL', 'lLLl', 'llll']
    g.map('f', front)
    g.map('r', front)
    g.map('b', back)
    g.map('l', back)

    # Boots: a blue cuff, tall dark uppers, a dark sole.
    f = s.foot
    f.map('f', ['GGGG', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('r', ['GGgg', 'LlLL', 'LllL', 'llll', 'lLLl', 'KKKK'], y=6)
    f.map('l', ['gggg', 'lLLl', 'llll', 'llll', 'lllK', 'KKKK'], y=6)
    f.map('b', ['GGGG', 'LlLL', 'LllL', 'llll', 'llll', 'KKKK'], y=6)
    f.shade('leather', faces='u')
