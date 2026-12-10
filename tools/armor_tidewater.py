"""The tidewater batch: the Spinecoat."""

from armor import *  # noqa: F403


@armor('spinecoat')
def spinecoat(s):
    """A barrel cactus with a pufferfish's temper: ribs that run the length of every part, paddles stacked into pauldrons and knee guards,
    stars of cream spines, and a pink bloom on the crown. The face is left open inside a frame of spines."""
    # C cactus, P spine, H bloom
    s.ramp('cactus', ['A6E86C', '5FBA3E', '388A34', '1D5530'], 'CcgG')
    s.ramp('spine', ['FFFCE4', 'EADFAE', 'B4A574'], 'Ppq')
    s.ramp('bloom', ['FFC6E0', 'F2619F', 'B22A76', '681049'], 'HhjJ')

    # Helm: a ring of petals round the crown, ribs down the sides, an open face framed in spines.
    h = s.head
    h.shade('cactus')
    h.map('f', [
        'jHhHHhHj',
        'jhHhhHhj',
        'cPCPPCPc',
        'gC....Cg',
        'cP....Pc',
        'gC....Cg',
        'cg....gc',
        'Gc....cG',
    ])
    ribs = ['CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'GcgcGcgc']
    h.map('r', ribs).map('b', ribs).map('l', ribs)
    for face in 'rlb':
        h.map(face, ['jHhHHhHj', 'jhHhhHhj'])
        h.dots(face, 'P', (1, 3), (5, 5), (3, 7) if face != 'b' else (6, 3))
    h.notch('r', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    h.notch('l', 'b', [1, 0, 1, 0, 1, 0, 1, 0])
    h.notch('b', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    h.map('t', [
        'cjHhhHjc',
        'jHhHHhHj',
        'HhPppPhH',
        'hHpPPpHh',
        'hHpPPpHh',
        'HhPppPhH',
        'jHhHHhHj',
        'cjHhhHjc',
    ])

    # Cuirass: ribs, a bloom over the breastbone, rows of spines in the valleys, a petal belt, a spiked hem.
    b = s.body
    b.shade('cactus')
    rib = 'CcgcCcgc'
    b.map('f', [rib] * 12)
    b.map('f', [
        '_jhHHhj_',
        'jhHPPHhj',
        'jhHppHhj',
        '_jhHHhj_',
    ], y=2)
    b.dots('f', 'P', (2, 1), (6, 1), (1, 6), (7, 6), (2, 8), (6, 8), (0, 4), (7, 3))
    b.map('f', ['jHhHHhHj'], y=9)
    b.map('f', ['cgcGGcgc', 'GgGgGgGg'], y=10)
    b.notch('f', 'b', [1, 0, 1, 0, 1, 0, 1, 0])
    b.map('b', [rib] * 12)
    b.dots('b', 'P', (2, 1), (6, 1), (2, 4), (6, 4), (2, 7), (6, 7))
    b.map('b', ['jHhHHhHj'], y=9)
    b.map('b', ['cgcGGcgc', 'GgGgGgGg'], y=10)
    b.notch('b', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    b.map('r', ['CcgG'] * 9 + ['jHhj', 'cgGc', 'GgGg'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['CcgcCcgc', 'CcgcCcgc', 'CcgcCcgc', 'GgGgGgGg'])

    # A prickly pear paddle on each shoulder, a bare forearm, a bloom bracelet.
    a = s.arm
    pad = ['GCCG', 'CCcC', 'CPcC', 'CcCG', 'GcCG', '.GG.']
    a.map('r', pad)
    a.map('f', ['GCCG', 'CcCC', 'CcPC', 'CCcG', 'GcCG', '.GG.'])
    a.map('l', ['gccg', 'cccg', 'cgcg', 'gcgg', 'ggGg', '.GG.'])
    a.map('b', ['GCCG', 'CCcC', 'CcPC', 'CcCG', 'GcCG', '.GG.'])
    a.map('t', ['GCCG', 'CcCC', 'CCcC', 'GCcG'])
    for face in 'rflb':
        a.map(face, ['....'] * 4, y=6)
        a.map(face, ['jHhj', 'JjjJ'], y=10)

    # Leggings: a ribbed skirt, thighs with a paddle knee guard, ribbed shins.
    w = s.waist
    w.shade('cactus', rows=(7, 12), faces='rflb')
    w.map('f', ['jHhHHhHj'] + [rib] * 3, y=7)
    w.map('b', ['jHhHHhHj'] + [rib] * 3, y=7)
    w.dots('f', 'P', (2, 9), (6, 9), (4, 10)).dots('b', 'P', (2, 9), (6, 9), (4, 10))
    w.map('r', ['jHhj'] + ['CcgG'] * 3, y=7)
    w.copy('r', 'l', flip=True)
    w.notch('f', 'b', [0, 1, 0, 1, 1, 0, 1, 0])
    w.notch('b', 'b', [1, 0, 1, 0, 0, 1, 0, 1])
    g = s.leg
    g.shade('cactus')
    leg = ['CcgG'] * 4 + ['GCCG', 'CcPC', 'CcCG', 'GcCG'] + ['CcgG'] * 3 + ['GGGG']
    g.map('f', leg).map('b', ['CcgG'] * 11 + ['GGGG']).map('r', leg)
    g.map('l', ['gcgG'] * 4 + ['gccg', 'cgcg', 'gcgg', 'ggGg'] + ['gcgG'] * 4)
    g.dots('b', 'P', (1, 2), (3, 6), (1, 9))

    # Boots: a collar of petals over ribbed cactus, a dark sole.
    f = s.foot
    f.shade('cactus', rows=(6, 12), faces='rflbu')
    f.map('f', ['jHhj', 'CcgG', 'CcgG', 'CPgG', 'cgGc', 'GGGG'], y=6)
    f.map('r', ['jHhj', 'CcgG', 'CcgG', 'CcgG', 'cgGc', 'GGGG'], y=6)
    f.map('l', ['jhhj', 'gcgG', 'gcgG', 'gcgG', 'cgGg', 'GGGG'], y=6)
    f.map('b', ['jHhj', 'CcgG', 'CcgG', 'CcgG', 'cgGc', 'GGGG'], y=6)
