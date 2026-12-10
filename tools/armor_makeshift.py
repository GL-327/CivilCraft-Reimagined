"""The makeshift batch: what a survivor makes from what the copy grows.
"""

from armor import *  # noqa: F403

# One leaf is four wide and four tall: dark corners, a lit body, a dark tip. Every second row is shifted by two so the leaves overlap like tiles.
LEAVES = ['gLLg', 'LLlg', 'lllG', 'gGGg']


def leaves(part, y0=0, y1=None, faces='rflb'):
    """Lays the leaf tile on the strip in rows, the second row of leaves shifted half a leaf."""
    y1 = part.h if y1 is None else y1
    for n, y in enumerate(range(y0, y1, 4)):
        top = min(y + 4, y1)
        shift = 2 if n % 2 else 0
        part.tile(LEAVES[:top - y], y, top, faces, x0=shift)


@armor('leafwrap')
def leafwrap(s):
    """A hood, a mantle and a skirt of leaves laid like roof tiles, tied on with a vine. The edges are all leaf tips, so no hem is straight."""
    # L leaf, V vine, B berry
    s.ramp('leaf', ['BDEF55', '80CB3A', '469A3A', '1F5E2C'], 'LlgG')
    s.ramp('vine', ['B07A44', '6F4724', '3A2211'], 'Vvw')
    s.ramp('berry', ['FF7A66', 'D83A30', '88192A'], 'Bbq')

    # Hood: leaves in rows, a pointed opening framed in the palest leaf, a leaf over each ear.
    h = s.head
    h.shade('leaf')
    leaves(h, 0, 8)
    h.map('f', [
        '________',
        '________',
        '_LLLLLL_',
        'Ll....lL',
        'gL....Lg',
        'ggL..Lgg',
        '_gg..gg_',
        '__g..g__',
    ])
    h.map('r', ['________', '________', '________', '____LLll', '___LllgG', '___llgG_'])
    h.map('l', ['________', '________', '________', 'llLL____', 'GgllL___', '_Gggll__'])
    h.map('t', [
        'gGlLLlGg',
        'GlLLLLlG',
        'lLLllLLl',
        'LLlggllL',
        'LLlggllL',
        'lLLllLLl',
        'GlLLLLlG',
        'gGlLLlGg',
    ])
    h.notch('b', 'b', [1, 0, 1, 0, 1, 0, 1, 0])
    h.notch('r', 'b', [0, 1, 0, 1, 0, 1, 0, 1])
    h.notch('l', 'b', [1, 0, 1, 0, 1, 0, 1, 0])

    # Mantle: leaves in rows, a vine from each shoulder meeting in a knot with berries, a skirt of long leaf tips.
    b = s.body
    b.shade('leaf')
    leaves(b, 0, 12)
    b.rect('f', 3, 5, 5, 10, 'V').rect('f', 4, 6, 5, 10, 'v')
    b.map('f', ['_BB_', '_Bb_', '_bq_'], x=2, y=7)
    b.notch('f', 'b', [2, 1, 0, 1, 2, 1, 0, 1])
    b.map('b', [
        '___Vv___',
        '___Vv___',
        '___Vv___',
        '___Vv___',
        '___Vv___',
        '___Vv___',
        '___Vv___',
        '___Vv___',
    ], y=1)
    b.notch('b', 'b', [1, 2, 1, 0, 1, 2, 1, 0])
    b.notch('r', 'b', [2, 1, 0, 1])
    b.notch('l', 'b', [1, 2, 1, 0])
    b.map('t', ['gGGGGGGg', 'GllllllG', 'GlLLLLlG', 'gGGGGGGg'])

    # Shoulder leaves in three tiers over a bare arm with a vine at the wrist.
    a = s.arm
    a.shade('leaf', rows=(0, 7), faces='rflbt')
    leaves(a, 0, 7, 'rflb')
    a.notch('r', 'b', [2, 1, 0, 1])
    a.notch('f', 'b', [1, 0, 1, 2])
    a.notch('l', 'b', [2, 1, 0, 1])
    a.notch('b', 'b', [1, 2, 1, 0])
    for face in 'rflb':
        a.map(face, ['VvVv', 'vwvw'], y=9)
    a.dots('r', 'B', (1, 10)).dots('f', 'B', (2, 10))
    a.map('t', ['llll', 'lLLl', 'LLLl', 'lLll'])

    # Skirt of long leaves, leaf thighs, vine garters, leaf cuffs on the boots.
    w = s.waist
    w.shade('leaf', rows=(7, 12), faces='rflb')
    leaves(w, 7, 12)
    w.notch('f', 'b', [2, 1, 0, 1, 2, 1, 0, 1])
    w.notch('b', 'b', [1, 0, 1, 2, 1, 0, 1, 2])
    w.notch('r', 'b', [2, 1, 0, 1])
    w.notch('l', 'b', [0, 1, 2, 1])
    w.map('f', ['VvVvVvVv'], y=7)
    w.map('b', ['VvVvVvVv'], y=7)
    w.map('r', ['VvVv'], y=7)
    w.map('l', ['vwvw'], y=7)
    g = s.leg
    g.shade('leaf')
    leaves(g, 0, 12)
    for face in 'rflb':
        g.map(face, ['VvVv', 'vwvw'], y=4)
        g.map(face, ['VvVv', 'vwvw'], y=9)
    g.dots('f', 'B', (1, 5)).dots('r', 'B', (2, 5))
    f = s.foot
    f.shade('leaf', rows=(6, 12), faces='rflbu')
    leaves(f, 6, 9)
    for face in 'rflb':
        f.map(face, ['VvVv', 'vwvw', 'wwww'], y=9)
    f.dots('f', 'B', (1, 9))
