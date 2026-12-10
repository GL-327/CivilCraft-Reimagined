"""Field issue: canvas patched with plate off the later Divisions.
"""

from armor import *  # noqa: F403


def cloth(part, rows=None, faces='rflbtu'):
    """Canvas: the shaded base and a sparse checker of the light tone so it reads as weave and not as noise."""
    part.shade('canvas', rows=rows, faces=faces)
    part.checker('canvas', 0, rows=rows, faces=''.join(f for f in faces if f in 'rflb'))


@armor('salvager')
def salvager(s):
    """A canvas poncho cut off at a slant and sewn up with whatever was lying around: angular plate patches riveted on, a bandolier and
    pouches across one shoulder, goggles over the hood. Nothing matches and nothing is symmetrical."""
    # C canvas, P plate, R rust, S strap, Y tape, L lens glow
    s.ramp('canvas', ['D9C68E', 'B09A62', '85734A', '554630'], 'CcnN')
    s.ramp('plate', ['D8DFE8', '98A1B1', '606878', '30353F'], 'PpqQ')
    s.ramp('rust', ['EDA55E', 'BA5F28', '77351A'], 'Rrx')
    s.ramp('strap', ['75594A', '48372B', '271D16'], 'Sst')
    s.ramp('tape', ['FFE74D', 'E0AA14', '936A0A'], 'Yyz')
    s.dot('L', 0xFFAA1F).dot('l', 0xFFF0A0)

    # Hood: goggles on a strap with two amber lenses, a pointed opening under them, a dented plate over the crown.
    h = s.head
    cloth(h)
    h.map('f', [
        '________',
        '________',
        'SPPSSPPS',
        'PLlPPlLP',
        'SPPSSPPS',
        '_n....n_',
        '_N....N_',
        '_N....N_',
    ])
    h.map('r', ['________', '________', '________', 'SSSSSSSP', '____PPp_', '____Ppq_', '________', '________'])
    h.map('l', ['________', '________', '________', 'SSSSSSSS', '________', '________', '________', '________'])
    h.map('b', ['________', '________', '_RRRRRR_', '_RrrrrR_', '_RrxxrR_', '_RRRRRR_'])
    h.dots('b', 'p', (1, 2), (6, 2), (1, 5), (6, 5))
    h.map('t', [
        '________',
        '_PPPPp__',
        '_PpppqQ_',
        '_pppqqQ_',
        '_Ppqqq__',
        '_pqQQQ__',
        '________',
        '________',
    ])
    h.dots('t', 'P', (2, 2), (5, 4))

    # Poncho: a bandolier across the chest, two pouches on the hip, a riveted plate on one shoulder, a slanted hem and a strap belt.
    b = s.body
    cloth(b)
    b.map('f', [
        '____PPPP',
        '____Pppq',
        '____PqqQ',
        '____Qqqq',
    ])
    b.dots('f', 'P', (4, 0), (7, 0), (4, 3), (7, 3))
    b.map('f', ['SS______', '_SS_____', '__SS____', '___SS___', '____SS__', '_____SS_', '______SS', '_______S'], y=1)
    b.map('f', ['_RR_____', '_Rr_____', '_rx_____'], y=6)
    b.dots('f', 'Y', (2, 7), (1, 6))
    b.map('f', ['SSSSPPSS', '________', 'tttttttt', 'tttttttt'], y=8)
    b.map('f', ['nnnnnnnn', 'NNNNNNNN'], y=10)
    b.notch('f', 'b', [0, 1, 1, 2, 3, 3, 4, 5])
    b.map('b', [
        '________',
        '________',
        '__RRRR__',
        '_RrrrrR_',
        '_Rrxxr__',
        '__RRRR__',
        '________',
        '________',
        'SSSSSSSS',
        '________',
        'nnnnnnnn',
        'NNNNNNNN',
    ])
    b.dots('b', 'p', (2, 2), (5, 2), (2, 5), (5, 5))
    b.dots('b', 'Y', (6, 3), (7, 4), (6, 5), (7, 3), (7, 5))
    b.notch('b', 'b', [3, 2, 2, 1, 1, 0, 1, 0])
    b.map('r', ['____', '____', '____', '____', '___S', '__S_', '_S__', 'S___', 'SSSS', '____', 'nnnn', 'NNNN'])
    b.map('l', ['____', '____', '____', '____', '____', '____', '____', '____', 'SSSS', '____', 'nnnn', 'NNNN'])
    b.rect('t', 0, 0, 8, 4, ('canvas', 1)).rect('t', 0, 3, 8, 4, ('canvas', 3))
    b.outline('canvas', faces='fb', borders='b', rows=(7, 12))

    # Sleeves: the plate patch sits on the outer face of the arm, tape at the elbow, a strap wrap on the bare forearm.
    a = s.arm
    cloth(a, rows=(0, 6), faces='rflbt')
    a.map('r', ['PPPP', 'PppP', 'Pppq', 'pqqQ', 'YyYy'])
    a.map('f', ['____', '____', '____', '____', 'YyYy'])
    a.map('b', ['____', '____', '____', '____', 'YyYy'])
    a.map('l', ['____', '____', '____', '____', 'zzzz'])
    a.map('t', ['PPPP', 'PppP', 'PpqP', 'pqqQ'])
    for face in 'rflb':
        a.map(face, ['nnnn'], y=5)
        a.map(face, ['SSSS', 'ssst'], y=9)
    a.outline('canvas', faces='rflb', borders='b', rows=(0, 6))

    # Trousers: a strap belt with a pouch on one hip, a knee plate on the outside, wraps at the shin, scuffed boots.
    w = s.waist
    cloth(w, rows=(7, 12), faces='rflb')
    w.map('f', ['SSSSPPSS', '__RR____', '__Rr____', '__rx____', 'nnnnnnnn'], y=7)
    w.map('b', ['SSSSSSSS', '________', '________', '________', 'nnnnnnnn'], y=7)
    w.map('r', ['SSSS', '____', '____', '____', 'nnnn'], y=7)
    w.map('l', ['SSSS', '____', '____', '____', 'nnnn'], y=7)
    w.notch('f', 'b', [0, 1, 1, 2, 2, 1, 1, 0])
    w.notch('b', 'b', [1, 0, 1, 0, 0, 1, 0, 1])
    g = s.leg
    cloth(g)
    for face in 'rf':
        g.map(face, ['SSSS'], y=3)
        g.map(face, ['PPPP', 'PppP', 'pqqQ', '.QQ.'], y=4)
    for face in 'lb':
        g.map(face, ['SSSS'], y=3)
    for face in 'rflb':
        g.map(face, ['SSSS', 'YyYy', 'nnnn'], y=9)
    g.dots('f', 'P', (0, 4), (3, 4))

    f = s.foot
    f.shade('strap', rows=(6, 12), faces='rflbu')
    f.map('f', ['SSSS', 'SsSs', 'RrRr', 'SssS', 'YyYy', 'tttt'], y=6)
    f.map('r', ['SSSS', 'SsSs', 'RrRr', 'SssS', 'YyYy', 'tttt'], y=6)
    f.map('l', ['sSSs', 'ssss', 'rxrx', 'ssst', 'yzyz', 'tttt'], y=6)
    f.map('b', ['SSSS', 'SsSs', 'RrRr', 'SssS', 'YyYy', 'tttt'], y=6)
