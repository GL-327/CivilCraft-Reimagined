"""Late-issue powered armour scrapped from Division 13 and above: a heavy assault frame and a light recon rig."""

from armor import *  # noqa: F403


def limb(p, f, r, b=None, l=None, y=0):
    """Paints the four sides of an arm, leg or boot; the back and the inner side repeat the front and the outer side unless given."""
    p.map('f', f, y=y).map('r', r, y=y).map('b', b or f, y=y).map('l', l or r, y=y)


def over(p, face, rows, x=0, y=0):
    """Paints a picture only where the face is already solid, so a wing keeps its cut shape."""
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch not in '._' and p.solid(face, x + dx, y + dy):
                p.put(face, x + dx, y + dy, ch)


@armor('redoubt')
def redoubt(s):
    """The heavy frame: gunmetal plate stacked like a bunker, pauldrons the size of shields with hazard-striped edges, a chest that
    slopes to a keel, heat-sink slats down the back with the heat showing between them, amber lamps."""
    # G gunmetal, H hazard orange (alternating with N for the stripes), B brass, E and F lamps and heat, W stencil
    s.ramp('gun', ['A4ADB9', '6F7783', '484F5B', '23272F'], 'GgnN')
    s.ramp('haz', ['FFC048', 'EB8A1C', 'A8540E'], 'Hhz')
    s.ramp('brass', ['E8C072', 'AC7F34', '6C4A20'], 'Bbr')
    s.dot('E', 0xFFE27A).dot('F', 0xFF5A1C).dot('W', 0xE9E6DC)

    # Helm: a squat armet with a ridge on the crown, a heavy brow, one wide amber slot and a vented chin block.
    h = s.head
    h.shade('gun')
    h.map('f', [
        'GGGGggnN',
        'GgggggnN',
        'gNNNNNNn',
        'NNEEEEEN',
        'gNNNNNNn',
        'GgnNnNgn',
        '.gnNnNn.',
        '..nNNn..',
    ])
    h.map('r', [
        'GGGGggnN',
        'GgggggnN',
        'gNNNNNNN',
        'gggnnEEN',
        'gggnNNNN',
        'GgnnNnNn',
        '.gnnNnN.',
        '..nnNNn.',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'GGGGggnN',
        'GgggggnN',
        'gHNHNHNn',
        'GgggggnN',
        'GgggggnN',
        'gnNnNnNn',
        '.gnnnnn.',
        '..nNNn..',
    ])
    h.map('t', [
        'GGGGGGgN',
        'GggHhggN',
        'GggHhggN',
        'GggHhggN',
        'GggHhggN',
        'GggHhggN',
        'GggggggN',
        'nnnnnnnN',
    ])
    h.outline('gun', faces='rflb', borders='b')

    # Cuirass: a hazard collar, two plates that slope to a keel, a stencilled bar with two lamps, belly plates that step down.
    b = s.body
    b.shade('gun')
    b.map('f', [
        'HNHNHNHN',
        'GGgGGnnN',
        'GgggGnnN',
        'GEgWWgEN',
        'GgggGnnN',
        'GgggGnnN',
        'gnnnGnnn',
        'NHNHNHNH',
        'GgggggnN',
        'gnnnnnnN',
        '.gnnnnN.',
        '..NNNN..',
    ])
    b.map('b', [
        'HNHNHNHN',
        'GgFnnFgN',
        'GgEnnEgN',
        'GgFnnFgN',
        'GgFnnFgN',
        'GgEnnEgN',
        'GgFnnFgN',
        'NHNHNHNH',
        'GgFnnFgN',
        'gnFnnFnN',
        '.gnnnnN.',
        '..NNNN..',
    ])
    b.map('r', ['HNHN', 'GggN', 'GgnN', 'GgnN', 'gnnN', 'gnnN', 'gnnN', 'NHNH', 'GgnN', 'gnnN', '.gnN', '..NN'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['HNHNHNHN', 'GgggggnN', 'ggggggnN', 'nnnnnnnN'])
    b.notch('f', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.notch('b', 'b', [0, 1, 0, 2, 2, 0, 1, 0])
    b.outline('gun', faces='fb', borders='b', rows=(9, 12))

    # Pauldrons: stacked plates drooping over the shoulder with a hazard rim. The upper arm is bare, then a brass cuff and a heavy vambrace.
    a = s.arm
    limb(a, [
        'GGGg', 'GggN', 'gnnN', 'nnNN', 'HNHN', '.nN.', '....', '....', '....', 'BBbB', 'GggN', 'gnNN',
    ], [
        'GGGg', 'GggN', 'gnnN', 'nnNN', 'HNHN', '.nN.', '....', '....', '....', 'BBbB', 'GggN', 'gnNN',
    ])
    a.map('t', ['GGGG', 'GggN', 'gggN', 'nnnN'])
    a.dots('r', 'E', (1, 10)).dots('f', 'E', (2, 10))
    a.outline('gun', faces='rflb', borders='b', rows=(0, 6))

    # Tassets in two steps under a hazard belt, thighs with a lit knee dome, shins with chevron bands, a heavy sabaton.
    w = s.waist
    w.map('f', ['HNHNHNHN', 'GgggggnN', 'gnnnnnnN', '.GggggN.', '..nnnn..'], y=7)
    w.map('b', ['HNHNHNHN', 'GgggggnN', 'gnnnnnnN', '.GggggN.', '..nnnn..'], y=7)
    w.map('r', ['HNHN', 'GggN', 'gnnN', '.gnN', '..nN'], y=7)
    w.copy('r', 'l', flip=True)
    g = s.leg
    limb(g, [
        'GggN', 'gnnN', 'gnnN', 'nnNN', '.GG.', 'GEFn', 'gFnN', 'GgnN', 'nGgN', 'gnnN', 'nGgN', 'NNNN',
    ], [
        'GggN', 'gnnN', 'gnnN', 'nnNN', '.GG.', 'GEFn', 'gFnN', 'GgnN', 'nGgN', 'gnnN', 'nGgN', 'NNNN',
    ])
    f = s.foot
    limb(f, ['GGgn', 'GgnN', 'HNHN', 'GgnN', 'gnnN', 'NNNN'], ['GGgn', 'GgnN', 'HNHN', 'GgnN', 'gnnN', 'NNNN'], y=6)
    f.shade('gun', faces='u')


@armor('vane')
def vane(s):
    """The light rig: a dark skin-tight suit with pale shell panels cut on diagonals, blue circuit lines running along the seams, a lens
    visor, a core at the breastbone and two swept thruster fins on the back."""
    # S pale shell, D dark suit, B the blue light
    s.ramp('shell', ['FFFFFF', 'DDE4ED', 'A6B2C4', '6E7B91'], 'SsiI')
    s.ramp('dark', ['4C566A', '2D3444', '1C2130', '0E1119'], 'DdkK')
    s.ramp('blue', ['D2F7FF', '55C8FF', '2183DA', '124C96'], 'BbuU')

    # Helm: a smooth pale shell, one wraparound lens that glows from the left, a dark sharp chin mask, and a swept fin behind each ear.
    h = s.head
    h.shade('shell')
    h.map('f', [
        'SSSSSsiI',
        'SsssssiI',
        'SsKKKKiI',
        'KBBBbbuK',
        'KbbuuuUK',
        'SsKkkkKI',
        '.sKddkI.',
        '..sKKk..',
    ])
    h.map('r', [
        'SSSSSsiI',
        'SSssssiI',
        'SSSsKKKK',
        'SSSSKBbK',
        'SSssKbuK',
        'sSssKkkI',
        '.ssiKkI.',
        '..isKk..',
    ])
    h.copy('r', 'l', flip=True)
    h.map('b', [
        'SSSSSsiI',
        'SsssssiI',
        'SsKddKiI',
        'SsKBBKiI',
        'SsKddKiI',
        'SsKkkKiI',
        '.sKkkKI.',
        '..sKKk..',
    ])
    h.map('t', [
        'SSSSSSsi',
        'SsssssiI',
        'SsKKKKiI',
        'SsKBBKiI',
        'SsKBBKiI',
        'SsKKKKiI',
        'SssssiiI',
        'iiiiiiII',
    ])
    h.outline('shell', faces='rflb', borders='b')

    # Suit: a dark skin with a pale shell cut across the chest on a diagonal, a lit core in a diamond, blue seams, a flared collar and a deep waist.
    b = s.body
    b.shade('dark')
    b.map('f', [
        'SSSSsddD',
        'SSSsdddD',
        'SsdBBdDD',
        'sdBBBbdD',
        'dddbuddD',
        'ddddudDD',
        'dDddddDD',
        'DdddddDD',
        'KbbbbbbK',
        'dkSSSSkD',
        'dkSsssiD',
        '.kKkkKk.',
    ])
    b.map('b', [
        'SSSSsddD',
        'SSSsdddD',
        'SSdddddD',
        'dddbuddD',
        'dddbuddD',
        'dddbuddD',
        'dddbuddD',
        'dddbuddD',
        'KbbbbbbK',
        'dkSSSSkD',
        'dkSsssiD',
        '.kKkkKk.',
    ])
    b.map('r', ['SSsd', 'SssD', 'SsdD', 'sddD', 'ddDD', 'dbDD', 'dbDD', 'DbDD', 'KbbK', 'dkSk', 'dkSs', '.kKk'])
    b.copy('r', 'l', flip=True)
    b.map('t', ['SSSSSSSs', 'SsssssiI', 'ddddddDD', 'DDDDDDDD'])
    b.notch('f', 'b', [1, 0, 0, 2, 2, 0, 0, 1])
    b.notch('b', 'b', [1, 0, 0, 2, 2, 0, 0, 1])
    b.outline('shell', faces='fb', borders='b', rows=(9, 12))

    # Arms: a swept shoulder shell, then bare dark skin, a banded gauntlet with a lit seam. The skin shows between.
    a = s.arm
    limb(a, [
        'SSSs', 'SsiI', 'siII', '....', '....', '....', '....', '....', 'dDDd', 'SSSi', 'dbbD', 'KkkK',
    ], [
        'SSSs', 'SsiI', 'siII', '....', '....', '....', '....', '....', 'dDDd', 'SSsi', 'dbbD', 'KkkK',
    ])
    a.map('t', ['SSSS', 'SsiI', 'ssiI', 'iiII'])

    # Skirt: two slanted panels, so one hip is long and one short, thigh shells, a lit knee and sleek boots.
    w = s.waist
    w.map('f', ['KbbbbbbK', 'SSSSsdDD', 'SSsssdD.', 'Ssiid...', 'sii.....'], y=7)
    w.map('b', ['KbbbbbbK', 'DDdSSSSS', '.DdsssiS', '...diiis', '.....iis'], y=7)
    w.map('r', ['KbbK', 'SSsd', 'Ssdd', 'sidd', 'ii..'], y=7)
    w.map('l', ['KbbK', 'dSSS', 'dsSS', 'ddSs', '..si'], y=7)
    g = s.leg
    limb(g, [
        'SSsi', 'SssI', 'sdDD', '....', '....', 'dBBd', 'dbbD', 'dddD', 'dbbD', 'dddD', 'kddK', 'KKKK',
    ], [
        'SSsi', 'SssI', 'sdDD', '....', '....', 'dBBd', 'dbbD', 'dddD', 'dbbD', 'dddD', 'kddK', 'KKKK',
    ])
    f = s.foot
    limb(f, ['SSsi', 'dbbD', 'dddD', 'SsiI', 'kddK', 'KKKK'], ['SSsi', 'dbbD', 'dddD', 'SsiI', 'kddK', 'KKKK'], y=6)
    f.shade('dark', faces='u')

    # Fins: swept thruster blades, pale outside and dark inside, a lit vent row down the root and a lit edge.
    wings(s, 'shell', 'bat', 'dark', 'shell')
    over(s.wing, 'b', ['SsiI......', 'Ssbi......', 'SsbBbi....', 'SsiIbBi...', 'Ssi.IbBi..', 'SsiI.iIbi.'])
    for y in (8, 11, 14):
        over(s.wing, 'b', ['..BBBB....'], y=y)
    over(s.wing, 'f', ['DdDdDdDdDd'] * 20)
    over(s.wing, 'f', ['bB........', 'bB........', 'bB........', 'bB........'], x=8, y=1)
    s.wing.outline('shell', faces='b', borders='b')
